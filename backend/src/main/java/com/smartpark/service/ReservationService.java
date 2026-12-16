package com.smartpark.service;

import com.smartpark.dto.ReservationDto;
import com.smartpark.dto.ReservationRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ReservationRepository;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Business service for parking reservations, time-window validation, and cancellation.
 */
public class ReservationService {

    private static final long MIN_DURATION_MINUTES = 15;
    private static final long MAX_DURATION_HOURS = 24;
    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReservationRepository repository;

    public ReservationService() {
        this(new ReservationRepository());
    }

    public ReservationService(ReservationRepository repository) {
        this.repository = repository;
    }

    public ReservationDto createReservation(Profile actor, ReservationRequestDto req) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        if (req == null || req.getSlotId() == null || req.getVehicleId() == null) {
            throw new IllegalArgumentException("slotId and vehicleId are required.");
        }
        if (req.getStartTime() == null || req.getEndTime() == null) {
            throw new IllegalArgumentException("startTime and endTime are required.");
        }
        if (req.getStartTime().isBefore(OffsetDateTime.now().minusMinutes(5))) {
            throw new IllegalArgumentException("Reservation startTime cannot be in the past.");
        }
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new IllegalArgumentException("endTime must be after startTime.");
        }
        long minutes = Duration.between(req.getStartTime(), req.getEndTime()).toMinutes();
        if (minutes < MIN_DURATION_MINUTES || minutes > MAX_DURATION_HOURS * 60) {
            throw new IllegalArgumentException("Reservation duration must be between 15 minutes and 24 hours.");
        }

        String bookingRef = generateBookingReference();
        return repository.createReservation(actor.getId(), req, bookingRef);
    }

    public List<ReservationDto> listMyReservations(Profile actor) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        return repository.findByCustomerId(actor.getId());
    }

    public ReservationDto getReservation(Profile actor, UUID reservationId) throws SQLException {
        if (actor == null) {
            throw new SecurityException("Authentication required.");
        }
        if (reservationId == null) {
            throw new IllegalArgumentException("Reservation ID is required.");
        }
        ReservationDto dto = repository.findById(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation not found."));
        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(dto.getCustomerId())) {
            throw new SecurityException("You do not have permission to view this reservation.");
        }
        return dto;
    }

    public ReservationDto cancelReservation(Profile actor, UUID reservationId) throws SQLException {
        ReservationDto existing = getReservation(actor, reservationId);
        if (!"CONFIRMED".equals(existing.getStatus()) && !"PENDING".equals(existing.getStatus())) {
            throw new IllegalStateException("Only PENDING or CONFIRMED reservations can be cancelled.");
        }
        return repository.cancelReservation(reservationId);
    }

    public List<ReservationDto> listOwnerReservations(Profile actor) throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
        return repository.findByOwnerId(actor.getId());
    }

    private static String generateBookingReference() {
        StringBuilder sb = new StringBuilder("SP-");
        for (int i = 0; i < 8; i++) {
            sb.append(REF_CHARS.charAt(RANDOM.nextInt(REF_CHARS.length())));
        }
        return sb.toString();
    }
}
