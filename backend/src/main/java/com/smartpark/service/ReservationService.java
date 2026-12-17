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
    private final NotificationService notificationService;

    public ReservationService() {
        this(new ReservationRepository(), new NotificationService());
    }

    public ReservationService(ReservationRepository repository) {
        this(repository, new NotificationService());
    }

    public ReservationService(ReservationRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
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
        ReservationDto created = repository.createReservation(actor.getId(), req, bookingRef);
        String facility = created.getFacilityName() != null ? created.getFacilityName() : "Parking Facility";
        String slot = created.getSlotNumber() != null ? created.getSlotNumber() : "-";
        notificationService.notifySafely(
                actor.getId(),
                "RESERVATION",
                "Reservation Confirmed",
                "Your reservation (" + created.getBookingReference() + ") at " + facility + " (Slot " + slot + ") is confirmed.",
                "pass.html?reservationId=" + created.getId(),
                "res-created-" + created.getId()
        );
        return created;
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
        ReservationDto cancelled = repository.cancelReservation(reservationId);
        String facility = cancelled.getFacilityName() != null ? cancelled.getFacilityName() : "Parking Facility";
        notificationService.notifySafely(
                existing.getCustomerId(),
                "RESERVATION",
                "Reservation Cancelled",
                "Your reservation (" + cancelled.getBookingReference() + ") at " + facility + " has been cancelled.",
                "reservations.html",
                "res-cancelled-" + cancelled.getId()
        );
        return cancelled;
    }

    public List<ReservationDto> listOwnerReservations(Profile actor) throws SQLException {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Owner or administrator access required.");
        }
        return repository.findByOwnerId(actor.getId());
    }

    public List<OffsetDateTime[]> listSlotBookedWindows(UUID slotId) throws SQLException {
        if (slotId == null) {
            throw new IllegalArgumentException("slotId is required.");
        }
        return repository.findUpcomingBookedWindowsBySlotId(slotId);
    }

    private static String generateBookingReference() {
        StringBuilder sb = new StringBuilder("SP-");
        for (int i = 0; i < 8; i++) {
            sb.append(REF_CHARS.charAt(RANDOM.nextInt(REF_CHARS.length())));
        }
        return sb.toString();
    }
}
