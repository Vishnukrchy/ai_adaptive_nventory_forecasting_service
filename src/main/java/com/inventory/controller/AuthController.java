package com.inventory.controller;

import com.inventory.model.dto.LoginRequest;
import com.inventory.model.dto.RegisterRequest;
import com.inventory.model.response.ApiResponse;
import com.inventory.model.response.JwtResponse;
import com.inventory.security.JwtUtil;
import com.inventory.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * Register a new user
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<JwtResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        String correlationId = MDC.get("correlationId");

        try {
            JwtResponse jwtResponse = authService.register(registerRequest);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(
                            "User registered successfully",
                            jwtResponse,
                            correlationId
                    ));

        } catch (RuntimeException e) {
            logger.error("Registration failed: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error(e.getMessage(), correlationId));

        } catch (Exception e) {
            logger.error("Unexpected error during registration: {}", e.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Registration failed. Please try again.", correlationId));
        }
    }

    /**
     * Authenticate user and return JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<JwtResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        String correlationId = MDC.get("correlationId");

        try {
            JwtResponse jwtResponse = authService.login(loginRequest);

            return ResponseEntity.ok(ApiResponse.success(
                    "Login successful",
                    jwtResponse,
                    correlationId
            ));

        } catch (RuntimeException e) {
            logger.error("Login failed: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error(e.getMessage(), correlationId));

        } catch (Exception e) {
            logger.error("Unexpected error during login: {}", e.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Login failed. Please try again.", correlationId));
        }
    }

    /**
     * Logout user by blacklisting JWT token
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(HttpServletRequest request, Authentication authentication) {
        String correlationId = MDC.get("correlationId");

        try {
            // Extract JWT token from request
            String authToken = jwtUtil.getTokenFromRequest(request);

            if (authToken == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(ApiResponse.error("No token provided", correlationId));
            }

            // Get username from authentication
            String username = authentication.getName();

            // Logout user
            authService.logout(authToken, username);

            return ResponseEntity.ok(ApiResponse.success(
                    "Logout successful",
                    "User logged out successfully",
                    correlationId
            ));

        } catch (Exception e) {
            logger.error("Logout failed: {}", e.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Logout failed. Please try again.", correlationId));
        }
    }

    /**
     * Get current user info (requires authentication)
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Object>> getCurrentUser(Authentication authentication) {
        String correlationId = MDC.get("correlationId");

        try {
            String username = authentication.getName();

            // Create user info response (without sensitive data)
            var userInfo = new Object() {
                public final String username = authentication.getName();
                public final String role = authentication.getAuthorities().iterator().next().getAuthority();
                public final String correlationId = MDC.get("correlationId");
            };

            return ResponseEntity.ok(ApiResponse.success(
                    "User info retrieved successfully",
                    userInfo,
                    correlationId
            ));

        } catch (Exception e) {
            logger.error("Error retrieving user info: {}", e.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve user info", correlationId));
        }
    }
}