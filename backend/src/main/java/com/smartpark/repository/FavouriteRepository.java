package com.smartpark.repository;

import com.smartpark.dto.FavouriteDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JDBC repository for customer favourite facilities.
 */
public class FavouriteRepository {

    private final DatabaseConnectionProvider connectionProvider;

    public FavouriteRepository() {
        this(new HikariConnectionProvider());
    }

    public FavouriteRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<FavouriteDto> listByCustomerId(UUID customerId) throws SQLException {
        String sql =
                "SELECT fav.id, pf.id AS facility_id, pf.name AS facility_name, pf.address, pf.locality, " +
                "       COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE')::int AS available_slots, " +
                "       COUNT(psl.id)::int AS total_slots " +
                "FROM public.favourites fav " +
                "JOIN public.parking_facilities pf ON pf.id = fav.facility_id " +
                "LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id " +
                "LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id " +
                "LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id " +
                "LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id " +
                "WHERE fav.customer_id = ? AND pf.approval_status = 'APPROVED' " +
                "GROUP BY fav.id, pf.id " +
                "ORDER BY fav.created_at DESC";

        List<FavouriteDto> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new FavouriteDto(
                            rs.getObject("id", UUID.class),
                            rs.getObject("facility_id", UUID.class),
                            rs.getString("facility_name"),
                            rs.getString("address"),
                            rs.getString("locality"),
                            rs.getInt("available_slots"),
                            rs.getInt("total_slots")
                    ));
                }
            }
        }
        return list;
    }

    public void addFavourite(UUID customerId, UUID facilityId) throws SQLException {
        String sql =
                "INSERT INTO public.favourites (customer_id, facility_id) " +
                "VALUES (?, ?) ON CONFLICT (customer_id, facility_id) DO NOTHING";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, customerId);
            ps.setObject(2, facilityId);
            ps.executeUpdate();
        }
    }

    public void removeFavourite(UUID customerId, UUID facilityId) throws SQLException {
        String sql = "DELETE FROM public.favourites WHERE customer_id = ? AND facility_id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, customerId);
            ps.setObject(2, facilityId);
            ps.executeUpdate();
        }
    }
}
