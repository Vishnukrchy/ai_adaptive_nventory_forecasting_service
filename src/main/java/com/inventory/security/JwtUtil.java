package com.inventory.security;

import com.inventory.model.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility class for handling JWT (JSON Web Token) operations including generation, validation,
 * and extraction of token information.
 */
@Component
@Slf4j
public class JwtUtil {

    // Token type constants
    private static final String TOKEN_TYPE_CLAIM = "tokenType";
    private static final String USER_ID_CLAIM = "userId";
    private static final String USERNAME_CLAIM = "username";
    private static final String EMAIL_CLAIM = "email";
    private static final String ROLE_CLAIM = "role";
    private static final String ENABLED_CLAIM = "enabled";
    private static final String TOKEN_PREFIX = "Bearer ";
    private static final String ALGORITHM_HS512 = "HS512";
    private static final String HASH_ALGORITHM = "SHA-256";

    @Value("${app.jwt.secret:myDefaultSecretKeyThatIsAtLeast32CharactersLong!}")
    private String jwtSecret;

    @Value("${app.jwt.expiration:3600000}") // Default: 1 hour
    private int jwtExpirationMs;

    @Value("${app.jwt.refresh-expiration:2592000000}") // Default: 30 days
    private int jwtRefreshExpirationMs;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generates a JWT token for the authenticated user
     *
     * @param authentication The authentication object containing user details
     * @return A JWT token as a String
     * @throws IllegalArgumentException if authentication or principal is null
     */
    public String generateToken(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalArgumentException("Authentication and principal cannot be null");
        }

        User userPrincipal = (User) authentication.getPrincipal();
        return generateTokenFromUser(userPrincipal);
    }

    /**
     * Generates a JWT token for the given user
     *
     * @param user The user entity for which to generate the token
     * @return A JWT token as a String
     * @throws IllegalArgumentException if user is null or missing required fields
     */
    public String generateTokenFromUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        validateUserForTokenGeneration(user);

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put(USER_ID_CLAIM, user.getId());
        claims.put(USERNAME_CLAIM, user.getUsername());
        claims.put(EMAIL_CLAIM, user.getEmail());
        claims.put(ROLE_CLAIM, user.getRole().name());
        claims.put(ENABLED_CLAIM, user.isEnabled());

        return buildToken(claims, user.getUsername(), expiryDate);
    }

    /**
     * Builds a JWT token with the provided claims and subject
     */
    private String buildToken(Map<String, Object> claims, String subject, Date expiryDate) {
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(expiryDate)
                .signWith(signingKey, SignatureAlgorithm.forName(ALGORITHM_HS512))
                .compact();
    }

    /**
     * Validates that the user has all required fields for token generation
     */
    private void validateUserForTokenGeneration(User user) {
        if (user.getId() == null ||
                !StringUtils.hasText(user.getUsername()) ||
                !StringUtils.hasText(user.getEmail()) ||
                user.getRole() == null) {
            throw new IllegalArgumentException("User is missing required fields for token generation");
        }
    }

    /**
     * Generates a refresh token for the given user
     *
     * @param user The user entity for which to generate the refresh token
     * @return A refresh token as a String
     * @throws IllegalArgumentException if user is null or missing required fields
     */
    public String generateRefreshToken(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        validateUserForTokenGeneration(user);

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtRefreshExpirationMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put(USER_ID_CLAIM, user.getId());
        claims.put(TOKEN_TYPE_CLAIM, "refresh");

        return buildToken(claims, user.getUsername(), expiryDate);
    }

    /**
     * Extracts the username from the given JWT token
     *
     * @param token The JWT token
     * @return The username as a String
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public String getUsernameFromToken(String token) {
        validateTokenString(token);
        return getClaimsFromToken(token).getSubject();
    }

    /**
     * Extracts the user ID from the given JWT token
     *
     * @param token The JWT token
     * @return The user ID as a Long
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public Long getUserIdFromToken(String token) {
        validateTokenString(token);
        return getClaimsFromToken(token).get(USER_ID_CLAIM, Long.class);
    }

    /**
     * Extracts the user role from the given JWT token
     *
     * @param token The JWT token
     * @return The user role as a String
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public String getRoleFromToken(String token) {
        validateTokenString(token);
        return getClaimsFromToken(token).get(ROLE_CLAIM, String.class);
    }

    /**
     * Extracts the expiration date from the given JWT token
     *
     * @param token The JWT token
     * @return The expiration date as a Date object
     * @throws JwtException             if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public Date getExpirationDateFromToken(String token) {
        validateTokenString(token);
        return getClaimsFromToken(token).getExpiration();
    }

    /**
     * Extracts the expiration date from the given JWT token as a LocalDateTime
     *
     * @param token The JWT token
     * @return The expiration date as a LocalDateTime
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public LocalDateTime getExpirationDateTimeFromToken(String token) {
        Date expirationDate = getExpirationDateFromToken(token);
        return expirationDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /**
     * Validates the JWT token
     *
     * @param authToken The JWT token to validate
     * @return true if the token is valid, false otherwise
     */
    public boolean validateToken(String authToken) {
        if (!StringUtils.hasText(authToken)) {
            log.warn("JWT token is null or empty");
            return false;
        }

        try {
            getClaimsFromToken(authToken);
            return true;
        } catch (MalformedJwtException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.warn("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("JWT claims string is empty: {}", e.getMessage());
        } catch (SignatureException e) {
            log.warn("JWT signature does not match: {}", e.getMessage());
        } catch (JwtException e) {
            log.warn("JWT token validation failed: {}", e.getMessage());
        }

        return false;
    }

    /**
     * Checks if the JWT token is expired
     *
     * @param token The JWT token to check
     * @return true if the token is expired, false otherwise
     * @throws IllegalArgumentException if the token is null or empty
     */
    public boolean isTokenExpired(String token) {
        if (!StringUtils.hasText(token)) {
            return true;
        }

        try {
            Date expiration = getExpirationDateFromToken(token);
            return expiration.before(new Date());
        } catch (JwtException e) {
            log.debug("Token is invalid or malformed: {}", e.getMessage());
            return true;
        }
    }

    /**
     * Generates a SHA-256 hash of the token for secure storage
     *
     * @param token The token to hash
     * @return The hashed token as a hex string, or null if hashing fails
     * @throws IllegalArgumentException if the token is null or empty
     */
    public String getTokenHash(String token) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("Token cannot be null or empty");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);

            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            // This should never happen as SHA-256 is a standard algorithm
            log.error("Error generating token hash: {}", e.getMessage(), e);
            throw new IllegalStateException("Failed to generate token hash", e);
        }
    }

    /**
     * Extracts all claims from the JWT token
     *
     * @param token The JWT token
     * @return The claims from the token
     * @throws JwtException if the token is invalid or expired
     */
    public Claims getAllClaimsFromToken(String token) {
        return getClaimsFromToken(token);
    }

    /**
     * Internal method to extract claims from the JWT token
     */
    private Claims getClaimsFromToken(String token) {
        validateTokenString(token);
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Checks if the given token is a refresh token
     *
     * @param token The JWT token to check
     * @return true if the token is a refresh token, false otherwise
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if the token is null or empty
     */
    public boolean isRefreshToken(String token) {
        validateTokenString(token);
        try {
            Claims claims = getClaimsFromToken(token);
            return "refresh".equals(claims.get(TOKEN_TYPE_CLAIM));
        } catch (JwtException e) {
            log.debug("Failed to check if token is refresh token: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Gets the token expiration time in milliseconds
     *
     * @return The token expiration time in milliseconds
     */
    public long getTokenExpirationMs() {
        return jwtExpirationMs;
    }

    /**
     * Gets the refresh token expiration time in milliseconds
     *
     * @return The refresh token expiration time in milliseconds
     */
    public long getRefreshTokenExpirationMs() {
        return jwtRefreshExpirationMs;
    }

    /**
     * Extracts the JWT token from the Authorization header
     *
     * @param authorizationHeader The Authorization header value
     * @return The extracted token, or null if not found or invalid format
     */
    public String getTokenFromAuthorizationHeader(String authorizationHeader) {
        if (StringUtils.hasText(authorizationHeader) && authorizationHeader.startsWith(TOKEN_PREFIX)) {
            return authorizationHeader.substring(TOKEN_PREFIX.length()).trim();
        }
        return null;
    }

    /**
     * Extracts the JWT token from the HTTP request
     *
     * @param request The HTTP request
     * @return The extracted token, or null if not found
     */
    public String getTokenFromRequest(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        // 1. Try to get from Authorization header
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authHeader) && authHeader.startsWith(TOKEN_PREFIX)) {
            return authHeader.substring(TOKEN_PREFIX.length()).trim();
        }

        // 2. Try to get from request parameter
        String token = request.getParameter("token");
        if (StringUtils.hasText(token)) {
            return token;
        }

        // 3. Try to get from cookie
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("token".equals(cookie.getName()) && StringUtils.hasText(cookie.getValue())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }

    /**
     * Validates that the token string is not null or empty
     *
     * @param token The token to validate
     * @throws IllegalArgumentException if the token is null or empty
     */
    private void validateTokenString(String token) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("Token cannot be null or empty");
        }
    }

    /**
     * Checks if the token will expire within the specified number of milliseconds
     *
     * @param token The token to check
     * @param milliseconds The time in milliseconds to check against
     * @return true if the token will expire within the specified time, false otherwise
     */
    public boolean willTokenExpireWithin(String token, long milliseconds) {
        if (!StringUtils.hasText(token) || milliseconds < 0) {
            return true;
        }

        try {
            Date expiration = getExpirationDateFromToken(token);
            Date now = new Date();
            Date threshold = new Date(now.getTime() + milliseconds);
            return expiration.before(threshold);
        } catch (JwtException e) {
            log.debug("Failed to check token expiration: {}", e.getMessage());
            return true;
        }
    }

    /**
     * Method to check if token will expire soon (within next 5 minutes)
     */
    public boolean isTokenExpiringSoon(String token) {
        try {
            Date expiration = getExpirationDateFromToken(token);
            Date fiveMinutesFromNow = new Date(System.currentTimeMillis() + (5 * 60 * 1000));
            return expiration.before(fiveMinutesFromNow);
        } catch (JwtException e) {
            return true;
        }
    }
}