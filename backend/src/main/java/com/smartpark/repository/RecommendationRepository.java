package com.smartpark.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JDBC repository loading APPROVED facility metrics for recommendation scoring.
 */
public class RecommendationRepository {

    public static final class CandidateFacility {
        public final UUID id;
        public final String name;
        public final String address;
        public final String locality;
        public final BigDecimal latitude;
        public final BigDecimal longitude;
        public final int totalSlots;
        public final int availableSlots;
        public final int evSlots;
        public final int accessibleSlots;
        public final double averageRating;
        public final int reviewCount;
        public final Double distanceKm;

        public CandidateFacility(UUID id, String name, String address, String locality,
                                 BigDecimal latitude, BigDecimal longitude,
                                 int totalSlots, int availableSlots, int evSlots, int accessibleSlots,
                                 double averageRating, int reviewCount, Double distanceKm) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.locality = locality;
            this.latitude = latitude;
            this.longitude = longitude;
            this.totalSlots = totalSlots;
            this.availableSlots = availableSlots;
            this.evSlots = evSlots;
            this.accessibleSlots = accessibleSlots;
            this.averageRating = averageRating;
            this.reviewCount = reviewCount;
            this.distanceKm = distanceKm;
        }
    }

    private final DatabaseConnectionProvider connectionProvider;

    public RecommendationRepository() {
        this(new HikariConnectionProvider());
    }

    public RecommendationRepository(DatabaseConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<CandidateFacility> findCandidates(Double lat, Double lng, String vehicleType) throws SQLException {
        boolean hasLoc = lat != null && lng != null;
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT pf.id, pf.name, pf.address, pf.locality, pf.latitude, pf.longitude, ");
        sql.append("  COUNT(psl.id)::int AS total_slots, ");
        sql.append("  COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE'");
        if (vehicleType != null && !vehicleType.isBlank()) {
            sql.append(" AND ? = ANY(psl.compatible_vehicle_types)");
        }
        sql.append(")::int AS available_slots, ");
        sql.append("  COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE' AND (psl.slot_type = 'EV' OR psl.has_ev_charger = true))::int AS ev_slots, ");
        sql.append("  COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE' AND (psl.slot_type = 'ACCESSIBLE' OR psl.is_accessible = true))::int AS acc_slots, ");
        sql.append("  COALESCE((SELECT AVG(r.rating)::double precision FROM public.reviews r WHERE r.facility_id = pf.id AND r.is_hidden = false), 0.0) AS avg_rating, ");
        sql.append("  (SELECT COUNT(r.id)::int FROM public.reviews r WHERE r.facility_id = pf.id AND r.is_hidden = false) AS rev_cnt, ");
        if (hasLoc) {
            sql.append("  CASE WHEN pf.latitude IS NOT NULL AND pf.longitude IS NOT NULL THEN ");
            sql.append("    6371.0 * acos(LEAST(1.0, GREATEST(-1.0, ");
            sql.append("      cos(radians(?)) * cos(radians(pf.latitude)) * cos(radians(pf.longitude) - radians(?)) + ");
            sql.append("      sin(radians(?)) * sin(radians(pf.latitude)) ");
            sql.append("    ))) ");
            sql.append("  ELSE NULL END AS distance_km ");
        } else {
            sql.append("  NULL::double precision AS distance_km ");
        }
        sql.append("FROM public.parking_facilities pf ");
        sql.append("LEFT JOIN public.parking_buildings pb ON pb.facility_id = pf.id ");
        sql.append("LEFT JOIN public.parking_floors pfl ON pfl.building_id = pb.id ");
        sql.append("LEFT JOIN public.parking_sections psec ON psec.floor_id = pfl.id ");
        sql.append("LEFT JOIN public.parking_slots psl ON psl.section_id = psec.id ");
        sql.append("WHERE pf.approval_status = 'APPROVED' ");
        sql.append("GROUP BY pf.id ");
        sql.append("HAVING COUNT(psl.id) FILTER (WHERE psl.status = 'AVAILABLE') > 0");

        List<CandidateFacility> list = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (vehicleType != null && !vehicleType.isBlank()) {
                ps.setString(idx++, vehicleType.trim().toUpperCase());
            }
            if (hasLoc) {
                ps.setDouble(idx++, lat);
                ps.setDouble(idx++, lng);
                ps.setDouble(idx++, lat);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Double dist = rs.getObject("distance_km") != null ? rs.getDouble("distance_km") : null;
                    list.add(new CandidateFacility(
                            rs.getObject("id", UUID.class),
                            rs.getString("name"),
                            rs.getString("address"),
                            rs.getString("locality"),
                            rs.getBigDecimal("latitude"),
                            rs.getBigDecimal("longitude"),
                            rs.getInt("total_slots"),
                            rs.getInt("available_slots"),
                            rs.getInt("ev_slots"),
                            rs.getInt("acc_slots"),
                            rs.getDouble("avg_rating"),
                            rs.getInt("rev_cnt"),
                            dist
                    ));
                }
            }
        }
        return list;
    }
}
