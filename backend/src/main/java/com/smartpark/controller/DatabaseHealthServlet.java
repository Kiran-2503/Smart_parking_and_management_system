package com.smartpark.controller;

import com.smartpark.config.AppConfig;
import com.smartpark.service.HealthService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Database connectivity health-check servlet mapped to /api/health/database.
 * Returns only connection status without exposing credentials or internal errors.
 */
@WebServlet(name = "DatabaseHealthServlet", urlPatterns = {"/api/health/database"})
public class DatabaseHealthServlet extends HttpServlet {

    private transient HealthService healthService;

    @Override
    public void init() {
        this.healthService = new HealthService(new AppConfig());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String dbStatus = healthService.checkDatabaseHealth();
        int httpStatus = "UP".equals(dbStatus)
                ? HttpServletResponse.SC_OK
                : HttpServletResponse.SC_SERVICE_UNAVAILABLE;

        String json = String.format("{\"status\":\"%s\"}", JsonResponseUtil.escapeJson(dbStatus));
        JsonResponseUtil.writeJson(response, httpStatus, json);
    }
}
