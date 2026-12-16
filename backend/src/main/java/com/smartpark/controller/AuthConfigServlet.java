package com.smartpark.controller;

import com.smartpark.config.AppConfig;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/**
 * Public endpoint returning non-secret Supabase client configuration
 * (project URL and publishable anon key only).
 */
@WebServlet(name = "AuthConfigServlet", urlPatterns = {"/api/auth/config"})
public class AuthConfigServlet extends HttpServlet {

    private transient AppConfig appConfig;

    @Override
    public void init() {
        this.appConfig = new AppConfig();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Optional<String> url = appConfig.getSupabaseUrl();
        Optional<String> anonKey = appConfig.getSupabaseAnonKey();

        if (url.isEmpty() || anonKey.isEmpty()) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"configured\":false}");
            return;
        }

        String json = String.format(
                "{\"configured\":true,\"supabaseUrl\":\"%s\",\"supabaseAnonKey\":\"%s\"}",
                JsonResponseUtil.escapeJson(url.get()),
                JsonResponseUtil.escapeJson(anonKey.get())
        );
        JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, json);
    }
}
