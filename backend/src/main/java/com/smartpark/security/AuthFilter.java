package com.smartpark.security;

import com.smartpark.config.AppConfig;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.service.AuthService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * Enforces JWT authentication and authoritative role-based authorization
 * on protected API routes.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {"/api/*"})
public class AuthFilter implements Filter {

    public static final String ATTR_AUTH_PROFILE = "smartpark.auth.profile";

    private TokenValidator tokenValidator;
    private AuthService authService;

    public AuthFilter() {
    }

    public AuthFilter(TokenValidator tokenValidator, AuthService authService) {
        this.tokenValidator = tokenValidator;
        this.authService = authService;
    }

    @Override
    public void init(FilterConfig filterConfig) {
        AppConfig appConfig = new AppConfig();
        if (appConfig.getSupabaseUrl().isPresent()) {
            this.tokenValidator = new SupabaseJwtValidator(appConfig);
        }
        this.authService = new AuthService();
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (isPublicEndpoint(request.getMethod(), path)) {
            chain.doFilter(request, response);
            return;
        }

        if (tokenValidator == null) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Authentication service is not configured.\"}");
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Missing or invalid Authorization header.\"}");
            return;
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        Optional<UUID> userIdOpt = tokenValidator.validateAndExtractUserId(token);
        if (userIdOpt.isEmpty()) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Invalid or expired access token.\"}");
            return;
        }

        Profile profile;
        try {
            Optional<Profile> profileOpt = authService.getProfileById(userIdOpt.get());
            if (profileOpt.isEmpty()) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                        "{\"error\":\"User profile not found.\"}");
                return;
            }
            profile = profileOpt.get();
        } catch (SQLException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Unable to verify user permissions.\"}");
            return;
        }

        if (path.startsWith("/api/admin/") && profile.getRole() != UserRole.ADMIN) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"error\":\"Administrator access required.\"}");
            return;
        }

        if (path.startsWith("/api/owner/")
                && profile.getRole() != UserRole.OWNER
                && profile.getRole() != UserRole.ADMIN) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"error\":\"Owner access required.\"}");
            return;
        }

        request.setAttribute(ATTR_AUTH_PROFILE, profile);
        chain.doFilter(request, response);
    }

    private static boolean isPublicEndpoint(String method, String path) {
        if ("/api/health".equals(path)
                || path.startsWith("/api/health/")
                || "/api/auth/config".equals(path)) {
            return true;
        }
        return "GET".equalsIgnoreCase(method)
                && ("/api/facilities".equals(path)
                || path.startsWith("/api/facilities/")
                || path.startsWith("/api/floors/")
                || "/api/reviews".equals(path)
                || "/api/recommendations".equals(path)
                || "/api/navigation/route".equals(path));
    }
}
