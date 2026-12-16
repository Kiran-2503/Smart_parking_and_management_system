package com.smartpark.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.util.Optional;

/**
 * Manages the HikariCP PostgreSQL connection pool using environment variables.
 * Never hardcodes, logs, or exposes database credentials or connection strings.
 */
public final class DatabaseConfig {

    private static final String ENV_DB_URL = "SMARTPARK_DB_URL";
    private static final String ENV_DB_USER = "SMARTPARK_DB_USER";
    private static final String ENV_DB_PASSWORD = "SMARTPARK_DB_PASSWORD";

    private static volatile HikariDataSource dataSource;

    private DatabaseConfig() {
    }

    /**
     * Returns true only when all required database environment variables are present and non-blank.
     */
    public static boolean isConfigured() {
        return isPresent(ENV_DB_URL) && isPresent(ENV_DB_USER) && isPresent(ENV_DB_PASSWORD);
    }

    /**
     * Lazily initializes and returns the shared HikariDataSource if configured.
     */
    public static Optional<DataSource> getDataSource() {
        if (!isConfigured()) {
            return Optional.empty();
        }
        if (dataSource == null) {
            synchronized (DatabaseConfig.class) {
                if (dataSource == null) {
                    dataSource = createDataSource();
                }
            }
        }
        return Optional.of(dataSource);
    }

    /**
     * Closes the HikariCP connection pool cleanly during application shutdown.
     */
    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv(ENV_DB_URL).trim());
        config.setUsername(System.getenv(ENV_DB_USER).trim());
        config.setPassword(System.getenv(ENV_DB_PASSWORD));
        config.setDriverClassName("org.postgresql.Driver");
        config.setPoolName("SmartParkHikariPool");
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(5000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);
        return new HikariDataSource(config);
    }

    private static boolean isPresent(String envVar) {
        String value = System.getenv(envVar);
        return value != null && !value.isBlank();
    }
}
