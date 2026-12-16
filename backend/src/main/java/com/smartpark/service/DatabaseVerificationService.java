package com.smartpark.service;

import com.smartpark.config.DatabaseConfig;
import com.smartpark.dto.SchemaVerificationDto;
import com.smartpark.repository.DatabaseConnectionProvider;
import com.smartpark.repository.HikariConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Verifies JDBC connectivity and presence of core SmartPark tables in the public schema.
 * Uses read-only prepared statements and never exposes credentials or internal errors.
 */
public class DatabaseVerificationService {

    private static final List<String> REQUIRED_TABLES = List.of(
            "profiles",
            "parking_facilities",
            "parking_buildings",
            "parking_floors",
            "parking_sections",
            "parking_slots"
    );

    private static final String SQL_SELECT_ONE = "SELECT 1";
    private static final String SQL_CHECK_TABLE =
            "SELECT EXISTS (" +
            "  SELECT 1 FROM information_schema.tables " +
            "  WHERE table_schema = 'public' AND table_name = ?" +
            ")";

    private final DatabaseConnectionProvider connectionProvider;

    public DatabaseVerificationService() {
        this(new HikariConnectionProvider());
    }

    public DatabaseVerificationService(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public SchemaVerificationDto verifySchema() {
        Map<String, Boolean> tableStatus = new LinkedHashMap<>();
        for (String table : REQUIRED_TABLES) {
            tableStatus.put(table, false);
        }

        if (!DatabaseConfig.isConfigured()) {
            return new SchemaVerificationDto("NOT_CONFIGURED", false, tableStatus);
        }

        try (Connection conn = connectionProvider.getConnection()) {
            if (!executeSelectOne(conn)) {
                return new SchemaVerificationDto("DOWN", false, tableStatus);
            }

            boolean allPresent = true;
            try (PreparedStatement ps = conn.prepareStatement(SQL_CHECK_TABLE)) {
                for (String table : REQUIRED_TABLES) {
                    ps.setString(1, table);
                    try (ResultSet rs = ps.executeQuery()) {
                        boolean exists = rs.next() && rs.getBoolean(1);
                        tableStatus.put(table, exists);
                        if (!exists) {
                            allPresent = false;
                        }
                    }
                }
            }

            return new SchemaVerificationDto(
                    allPresent ? "VERIFIED" : "INCOMPLETE",
                    true,
                    tableStatus
            );
        } catch (SQLException ex) {
            return new SchemaVerificationDto("DOWN", false, tableStatus);
        }
    }

    private boolean executeSelectOne(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ONE);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 1;
        }
    }
}
