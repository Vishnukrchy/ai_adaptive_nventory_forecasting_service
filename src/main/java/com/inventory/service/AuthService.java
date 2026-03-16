package com.inventory.service;

import com.inventory.model.dto.LoginRequest;
import com.inventory.model.dto.RegisterRequest;
import com.inventory.model.entity.User;
import com.inventory.model.response.JwtResponse;
import com.inventory.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;

/**
 * Service responsible for handling authentication-related operations
 * including user registration, login, and logout.
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class 7AuthService {

    // API Paths
    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String LOGOUT_PATH = "/api/auth/logout";
    private static final String REGISTER_PATH = "/api/auth/register";
    
    // Event types
    private static final String EVENT_USER_LOGIN = "USER_LOGIN";
    private static final String EVENT_USER_LOGOUT = "USER_LOGOUT";
    private static final String EVENT_LOGIN_FAILED = "USER_LOGIN_FAILED";
    private static final String EVENT_USER_REGISTER = "USER_REGISTER";
    
    // Log messages
    private static final String MSG_LOGIN_SUCCESS = "User logged in successfully: {}";
    private static final String MSG_LOGIN_FAILED = "Login failed for user: {}";
    private static final String MSG_LOGOUT_SUCCESS = "User logged out successfully: {}";
    private static final String MSG_ACCOUNT_DISABLED = "Account is disabled";
    private static final String MSG_USER_NOT_FOUND = "User not found";
    private static final String MSG_INVALID_CREDENTIALS = "Invalid username/email or password";
    private static final String MSG_LOGOUT_ERROR = "Error during logout for user: {}";
    private static final String MSG_REGISTRATION_ERROR = "Registration failed for user: {}";

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final JwtBlacklistService jwtBlacklistService;
    private final AuditLogService auditLogService;

    /**
     * Registers a new user and returns authentication details.
     *
     * @param registerRequest The registration request containing user details
     * @return JwtResponse containing the authentication token and user details
     * @throws IllegalArgumentException if the registration request is invalid
     * @throws BadCredentialsException if the user cannot be registered
     */
    public JwtResponse register(RegisterRequest registerRequest) {
        Objects.requireNonNull(registerRequest, "Registration request cannot be null");
        final String correlationId = MDC.get("correlationId");

        try {
            log.debug("Attempting to register new user: {}", registerRequest.getUsername());
            
            // Register the user
            User user = userService.registerUser(registerRequest);
            
            // Generate JWT token
            String jwt = jwtUtil.generateTokenFromUser(user);
            
            // Update last login
            userService.updateLastLogin(user.getId());

            // Log successful registration
            log.info("User registered and logged in successfully: {}", user.getUsername());
            auditLogService.logEvent(
                user.getId(),
                EVENT_USER_REGISTER,
                REGISTER_PATH,
                "User registered successfully: " + user.getUsername(),
                correlationId
            );

            return new JwtResponse(
                jwt,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                correlationId
            );

        } catch (Exception e) {
            log.error(MSG_REGISTRATION_ERROR, registerRequest.getUsername(), e);
            throw new BadCredentialsException("Registration failed: " + e.getMessage(), e);
        }
    }

    /**
     * Authenticates a user and generates a JWT token upon successful authentication.
     *
     * @param loginRequest The login request containing user credentials
     * @return JwtResponse containing the authentication token and user details
     * @throws BadCredentialsException if authentication fails
     * @throws IllegalArgumentException if the login request is invalid
     */
    public JwtResponse login(LoginRequest loginRequest) {
        Objects.requireNonNull(loginRequest, "Login request cannot be null");
        final String correlationId = MDC.get("correlationId");
        final String usernameOrEmail = loginRequest.getUsernameOrEmail();
        
        if (!StringUtils.hasText(usernameOrEmail) || !StringUtils.hasText(loginRequest.getPassword())) {
            log.warn("Login attempt with empty username/email or password");
            throw new BadCredentialsException(MSG_INVALID_CREDENTIALS);
        }

        try {
            log.debug("Attempting to authenticate user: {}", usernameOrEmail);
            
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    usernameOrEmail,
                    loginRequest.getPassword()
                )
            );

            // Get user details
            User user = userService.findByUsernameOrEmail(usernameOrEmail)
                .orElseThrow(() -> new BadCredentialsException(MSG_USER_NOT_FOUND));

            // Check if user is active
            if (!user.isEnabled()) {
                log.warn("Login attempt for inactive user: {}", user.getUsername());
                auditLogFailedLogin(user, "Account is disabled", correlationId);
                throw new BadCredentialsException(MSG_ACCOUNT_DISABLED);
            }

            // Generate JWT token
            String jwt = jwtUtil.generateTokenFromUser(user);

            // Update last login
            userService.updateLastLogin(user.getId());

            // Log successful login
            log.info(MSG_LOGIN_SUCCESS, user.getUsername());
            auditLogService.logEvent(
                user.getId(),
                EVENT_USER_LOGIN,
                LOGIN_PATH,
                "User logged in successfully: " + user.getUsername(),
                correlationId
            );

            return new JwtResponse(
                jwt,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                correlationId
            );

        } catch (AuthenticationException e) {
            log.warn(MSG_LOGIN_FAILED, usernameOrEmail);
            auditLogFailedLogin(null, e.getMessage(), correlationId);
            throw new BadCredentialsException(MSG_INVALID_CREDENTIALS, e);
        }
    }
    
    /**
     * Logs a failed login attempt
     */
    private void auditLogFailedLogin(User user, String reason, String correlationId) {
        String username = user != null ? user.getUsername() : "unknown";
        String message = String.format("Login failed for user: %s - %s", username, reason);
        
        auditLogService.logEvent(
            user != null ? user.getId() : null,
            EVENT_LOGIN_FAILED,
            LOGIN_PATH,
            message,
            correlationId
        );
    }

    /**
     * Logs out a user by blacklisting their JWT token.
     *
     * @param token The JWT token to blacklist
     * @param username The username of the user logging out
     * @throws IllegalArgumentException if token or username is invalid
     * @throws IllegalStateException if logout process fails
     */
    public void logout(String token, String username) {
        if (!StringUtils.hasText(token) || !StringUtils.hasText(username)) {
            throw new IllegalArgumentException("Token and username are required for logout");
        }
        
        final String correlationId = MDC.get("correlationId");
        log.debug("Attempting to logout user: {}", username);

        try {
            // Find user to get ID for audit logging
            Optional<User> userOpt = userService.findByUsername(username);
            final Long userId = userOpt.map(User::getId).orElse(null);
            
            // Extract expiry date from token as LocalDateTime
            LocalDateTime expiryDateTime = jwtUtil.getExpirationDateTimeFromToken(token);
            
            // Blacklist the token
            jwtBlacklistService.blacklistToken(token, "User logout", expiryDateTime);

            // Log successful logout
            log.info(MSG_LOGOUT_SUCCESS, username);
            auditLogService.logEvent(
                userId,
                EVENT_USER_LOGOUT,
                LOGOUT_PATH,
                "User logged out successfully: " + username,
                correlationId
            );

        } catch (Exception e) {
            String errorMsg = String.format("Logout failed for user %s: %s", username, e.getMessage());
            log.error(MSG_LOGOUT_ERROR, errorMsg, e);
            throw new IllegalStateException("Logout failed: " + e.getMessage(), e);
        }
    }
}