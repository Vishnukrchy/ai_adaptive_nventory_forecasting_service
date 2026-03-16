package com.inventory.service;

import com.inventory.model.dto.RegisterRequest;
import com.inventory.model.entity.User;
import com.inventory.model.entity.User.Role;
import com.inventory.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class 1UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuditLogService auditLogService;

    /**
     * Register a new user
     */
    public User registerUser(RegisterRequest registerRequest) {
        String correlationId = MDC.get("correlationId");

        try {
            // Check if username already exists
            if (userRepository.existsByUsername(registerRequest.getUsername())) {
                logger.warn("Registration attempt with existing username: {}", registerRequest.getUsername());
                throw new RuntimeException("Username is already taken!");
            }

            // Check if email already exists
            if (userRepository.existsByEmail(registerRequest.getEmail())) {
                logger.warn("Registration attempt with existing email: {}", registerRequest.getEmail());
                throw new RuntimeException("Email is already in use!");
            }

            // Create new user
            User user = new User();
            user.setUsername(registerRequest.getUsername());
            user.setEmail(registerRequest.getEmail());
            user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
            user.setFirstName(registerRequest.getFirstName());
            user.setLastName(registerRequest.getLastName());
            user.setRole(Role.USER); // Default role
            user.setActive(true);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());

            User savedUser = userRepository.save(user);

            // Log the registration event
            auditLogService.logEvent(
                    savedUser.getId(),
                    "USER_REGISTRATION",
                    "/api/auth/register",
                    "User registered successfully: " + savedUser.getUsername(),
                    correlationId
            );

            logger.info("User registered successfully: {}", savedUser.getUsername());
            return savedUser;

        } catch (Exception e) {
            logger.error("Error during user registration: {}", e.getMessage(), e);

            // Log the failed registration attempt
            auditLogService.logEvent(
                    null,
                    "USER_REGISTRATION_FAILED",
                    "/api/auth/register",
                    "Registration failed: " + e.getMessage(),
                    correlationId
            );

            throw e;
        }
    }

    /**
     * Find user by username or email
     */
    @Transactional(readOnly = true)
    public Optional<User> findByUsernameOrEmail(String usernameOrEmail) {
        try {
            return userRepository.findByUsernameOrEmail(usernameOrEmail, usernameOrEmail);
        } catch (Exception e) {
            logger.error("Error finding user by username or email: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    /**
     * Find user by username
     */
    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        try {
            return userRepository.findByUsername(username);
        } catch (Exception e) {
            logger.error("Error finding user by username: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    /**
     * Find user by ID
     */
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        try {
            return userRepository.findById(id);
        } catch (Exception e) {
            logger.error("Error finding user by ID: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    /**
     * Update user's last login time
     */
    public void updateLastLogin(Long userId) {
        try {
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                user.setLastLogin(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                userRepository.save(user);

                logger.debug("Updated last login for user: {}", user.getUsername());
            }
        } catch (Exception e) {
            logger.error("Error updating last login for user ID {}: {}", userId, e.getMessage(), e);
        }
    }
}