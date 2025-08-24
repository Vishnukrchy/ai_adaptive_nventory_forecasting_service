package com.inventory.security;

import com.inventory.service.JwtBlacklistService;
import com.inventory.service.UserDetailsServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsServiceImpl userDetailsService;
    private final JwtBlacklistService jwtBlacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Generate correlation ID for request tracing
        String correlationId = UUID.randomUUID().toString();
        MDC.put("correlationId", correlationId);

        try {
            String jwt = parseJwt(request);

            if (jwt != null && jwtUtil.validateToken(jwt)) {
                // Check if token is blacklisted
                if (jwtBlacklistService.isTokenBlacklisted(jwt)) {
                    log.warn("Attempt to use blacklisted token: {}", jwt.substring(0, Math.min(20, jwt.length())) + "...");
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Token is blacklisted\"}");
                    return;
                }

                String username = jwtUtil.getUsernameFromToken(jwt);
                Long userId = jwtUtil.getUserIdFromToken(jwt);

                // Add user context to MDC for logging
                MDC.put("userId", String.valueOf(userId));
                MDC.put("username", username);

                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (userDetails != null) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    log.debug("Set Authentication in SecurityContext for user: {}", username);
                } else {
                    log.warn("UserDetails not found for username: {}", username);
                }
            }
        } catch (Exception e) {
            log.error("Cannot set user authentication: {}", e.getMessage(), e);
            // Clear any partial authentication
            SecurityContextHolder.clearContext();
        } finally {
            // Ensure we continue the filter chain
            try {
                filterChain.doFilter(request, response);
            } finally {
                // Clear MDC after request processing to prevent memory leaks
                MDC.clear();
            }
        }
    }

    /**
     * Extracts JWT token from the Authorization header
     *
     * @param request The HTTP request
     * @return The JWT token if found, null otherwise
     */
    private String parseJwt(HttpServletRequest request) {
        // First try to get from Authorization header
        String headerAuth = request.getHeader("Authorization");
        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
            String token = headerAuth.substring(7).trim();
            return StringUtils.hasText(token) ? token : null;
        }

        // Alternative: try to get from request parameter (for websocket connections, etc.)
        String paramToken = request.getParameter("token");
        if (StringUtils.hasText(paramToken)) {
            return paramToken;
        }

        return null;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        // Skip JWT validation for authentication endpoints
        boolean skipAuth = path.startsWith("/api/auth/") ||
                path.startsWith("/api/public/") ||
                path.equals("/api/health") ||
                path.equals("/api/info") ||
                path.startsWith("/actuator/") ||
                path.startsWith("/swagger-ui/") ||
                path.startsWith("/v3/api-docs") ||
                path.equals("/favicon.ico") ||
                path.startsWith("/static/") ||
                path.startsWith("/css/") ||
                path.startsWith("/js/") ||
                path.startsWith("/images/");

        // Allow OPTIONS requests (CORS preflight)
        if ("OPTIONS".equals(method)) {
            skipAuth = true;
        }

        if (skipAuth) {
            log.debug("Skipping JWT authentication for path: {} [{}]", path, method);
        }

        return skipAuth;
    }

    /**
     * Additional method to handle filter errors gracefully
     */
    private void handleFilterError(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(String.format("{\"error\":\"%s\",\"timestamp\":\"%s\"}",
                message, java.time.Instant.now().toString()));
    }
}