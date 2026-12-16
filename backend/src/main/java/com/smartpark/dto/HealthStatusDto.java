package com.smartpark.dto;

import java.time.Instant;

/**
 * Immutable Data Transfer Object representing application health status.
 */
public final class HealthStatusDto {

    private final String status;
    private final String application;
    private final String environment;
    private final Instant timestamp;

    public HealthStatusDto(String status, String application, String environment, Instant timestamp) {
        this.status = status;
        this.application = application;
        this.environment = environment;
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getApplication() {
        return application;
    }

    public String getEnvironment() {
        return environment;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
