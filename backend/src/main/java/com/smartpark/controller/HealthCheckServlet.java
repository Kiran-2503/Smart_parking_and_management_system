package com.smartpark.controller;

import com.smartpark.config.AppConfig;
import com.smartpark.dto.HealthStatusDto;
import com.smartpark.service.HealthService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Health-check servlet mapped to /api/health.
 * Delegates business logic to HealthService.
 */
@WebServlet(name = "HealthCheckServlet", urlPatterns = {"/api/health"})
public class HealthCheckServlet extends HttpServlet {

    private transient HealthService healthService;

    @Override
    public void init() {
        this.healthService = new HealthService(new AppConfig());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HealthStatusDto health = healthService.checkHealth();
        String json = String.format(
                "{\"status\":\"%s\",\"application\":\"%s\",\"environment\":\"%s\",\"timestamp\":\"%s\"}",
                JsonResponseUtil.escapeJson(health.getStatus()),
                JsonResponseUtil.escapeJson(health.getApplication()),
                JsonResponseUtil.escapeJson(health.getEnvironment()),
                JsonResponseUtil.escapeJson(health.getTimestamp().toString())
        );
        JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, json);
    }
}
