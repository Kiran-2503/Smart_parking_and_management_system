package com.smartpark.repository;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Abstraction for obtaining JDBC connections to PostgreSQL.
 * Implementations will be wired when database connectivity is enabled.
 */
public interface DatabaseConnectionProvider {

    Connection getConnection() throws SQLException;
}
