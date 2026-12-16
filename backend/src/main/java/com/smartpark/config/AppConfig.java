package com.smartpark.config;

import java.util.Optional;

/**
 * Centralized application configuration reader.
 * Reads non-secret metadata and environment-backed settings without hardcoding credentials.
 */
public final class AppConfig {

    private final String appName;
    private final String environment;

    public AppConfig() {
        this.appName = getEnvOrDefault("SMARTPARK_APP_NAME", "SmartPark");
        this.environment = getEnvOrDefault("SMARTPARK_ENV", "development");
    }

    public String getAppName() {
        return appName;
    }

    public String getEnvironment() {
        return environment;
    }

    public Optional<String> getDatabaseUrl() {
        return Optional.ofNullable(System.getenv("SMARTPARK_DB_URL"));
    }

    public Optional<String> getSupabaseUrl() {
        String value = System.getenv("SMARTPARK_SUPABASE_URL");
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return Optional.of(trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed);
    }

    public Optional<String> getSupabaseAnonKey() {
        String value = System.getenv("SMARTPARK_SUPABASE_ANON_KEY");
        return (value == null || value.isBlank()) ? Optional.empty() : Optional.of(value.trim());
    }

    public String getSupabaseJwtAlgorithms() {
        return getEnvOrDefault("SMARTPARK_SUPABASE_JWT_ALGORITHMS", "ES256,RS256,EdDSA");
    }

    private static String getEnvOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }
}
