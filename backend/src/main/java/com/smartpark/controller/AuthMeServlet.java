package com.smartpark.controller;

import com.smartpark.dto.AuthUserDto;
import com.smartpark.model.Profile;
import com.smartpark.security.AuthFilter;
import com.smartpark.service.AuthService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Returns the authenticated user's authoritative profile and role.
 * Protected by AuthFilter.
 */
@WebServlet(name = "AuthMeServlet", urlPatterns = {"/api/auth/me"})
public class AuthMeServlet extends HttpServlet {

    private transient AuthService authService;

    @Override
    public void init() {
        this.authService = new AuthService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Profile profile = (Profile) request.getAttribute(AuthFilter.ATTR_AUTH_PROFILE);
        if (profile == null) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Unauthorized\"}");
            return;
        }

        AuthUserDto dto = authService.toDto(profile);
        String json = String.format(
                "{\"id\":\"%s\",\"role\":\"%s\",\"fullName\":\"%s\",\"phone\":\"%s\",\"avatarUrl\":\"%s\"}",
                JsonResponseUtil.escapeJson(dto.getId().toString()),
                JsonResponseUtil.escapeJson(dto.getRole()),
                JsonResponseUtil.escapeJson(dto.getFullName()),
                JsonResponseUtil.escapeJson(dto.getPhone()),
                JsonResponseUtil.escapeJson(dto.getAvatarUrl())
        );
        JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, json);
    }
}
