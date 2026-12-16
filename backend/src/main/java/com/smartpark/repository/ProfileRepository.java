package com.smartpark.repository;

import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository for loading authoritative user profiles from public.profiles.
 */
public class ProfileRepository {

    private static final String SQL_FIND_BY_ID =
            "SELECT id, role::text AS role, full_name, phone, avatar_url, created_at, updated_at " +
            "FROM public.profiles WHERE id = ?";

    private final DatabaseConnectionProvider connectionProvider;

    public ProfileRepository() {
        this(new HikariConnectionProvider());
    }

    public ProfileRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<Profile> findById(UUID userId) throws SQLException {
        if (userId == null) {
            return Optional.empty();
        }
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setObject(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Profile profile = new Profile(
                        rs.getObject("id", UUID.class),
                        UserRole.fromDbValue(rs.getString("role")),
                        rs.getString("full_name"),
                        rs.getString("phone"),
                        rs.getString("avatar_url"),
                        rs.getObject("created_at", OffsetDateTime.class),
                        rs.getObject("updated_at", OffsetDateTime.class)
                );
                return Optional.of(profile);
            }
        }
    }
}
