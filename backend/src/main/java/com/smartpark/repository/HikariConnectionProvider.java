package com.smartpark.repository;

import com.smartpark.config.DatabaseConfig;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * HikariCP-backed implementation of DatabaseConnectionProvider.
 */
public class HikariConnectionProvider implements DatabaseConnectionProvider {

    @Override
    public Connection getConnection() throws SQLException {
        DataSource ds = DatabaseConfig.getDataSource()
                .orElseThrow(() -> new SQLException("Database is not configured."));
        return ds.getConnection();
    }
}
