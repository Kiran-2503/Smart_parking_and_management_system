package com.smartpark.service;

import com.smartpark.config.AppConfig;
import com.smartpark.config.DatabaseConfig;
import com.smartpark.dto.HealthStatusDto;
import com.smartpark.repository.DatabaseConnectionProvider;
import com.smartpark.repository.HikariConnectionProvider;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;

/**
 * Service responsible for reporting application health.
 * Keeps business logic decoupled from HTTP servlets.
 */
public class HealthService {

    private final AppConfig appConfig;
    private final DatabaseConnectionProvider connectionProvider;

    public HealthService(AppConfig appConfig) {
        this(appConfig, new HikariConnectionProvider());
    }

    public HealthService(AppConfig appConfig, DatabaseConnectionProvider connectionProvider) {
        this.appConfig = appConfig;
        this.connectionProvider = connectionProvider;
    }

    public HealthStatusDto checkHealth() {
        return new HealthStatusDto(
                "UP",
                appConfig.getAppName(),
                appConfig.getEnvironment(),
                Instant.now()
        );
    }

    /**
     * Checks database connectivity safely.
     * Returns "NOT_CONFIGURED", "UP", or "DOWN" without exposing credentials or internal errors.
     */
    public String checkDatabaseHealth() {
        if (!DatabaseConfig.isConfigured()) {
            return "NOT_CONFIGURED";
        }
        try (Connection connection = connectionProvider.getConnection()) {
            return connection.isValid(2) ? "UP" : "DOWN";
        } catch (SQLException ex) {
            return "DOWN";
        }
    }
}
