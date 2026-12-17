package com.smartpark.service;

import com.smartpark.dto.ParkingSessionDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.ParkingSessionRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Business service for QR-based entry/exit scanning and session management.
 */
public class ParkingSessionService {

    private final ParkingSessionRepository repository;
    private final NotificationService notificationService;

    public ParkingSessionService() {
        this(new ParkingSessionRepository(), new NotificationService());
    }

    public ParkingSessionService(ParkingSessionRepository repository) {
        this(repository, new NotificationService());
    }

    public ParkingSessionService(ParkingSessionRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    public ParkingSessionDto lookup(Profile actor, String rawCode) throws SQLException {
        requireOperator(actor);
        String code = normalizeCode(rawCode);
        return repository.lookupByCode(code)
                .orElseThrow(() -> new NoSuchElementException("Invalid QR code or booking reference."));
    }

    public ParkingSessionDto recordEntry(Profile actor, String rawCode) throws SQLException {
        requireOperator(actor);
        String code = normalizeCode(rawCode);
        ParkingSessionDto session = repository.processEntry(code, actor.getId(), actor.getRole() == UserRole.ADMIN);
        String facility = session.getFacilityName() != null ? session.getFacilityName() : "Parking Facility";
        String slot = session.getSlotNumber() != null ? session.getSlotNumber() : "-";
        notificationService.notifySafely(
                session.getCustomerId(),
                "RESERVATION",
                "Parking Session Started",
                "You have checked in at " + facility + " (Slot " + slot + ").",
                "reservations.html",
                "session-entry-" + session.getId()
        );
        return session;
    }

    public ParkingSessionDto recordExit(Profile actor, String rawCode) throws SQLException {
        requireOperator(actor);
        String code = normalizeCode(rawCode);
        ParkingSessionDto session = repository.processExit(code, actor.getId(), actor.getRole() == UserRole.ADMIN);
        String facility = session.getFacilityName() != null ? session.getFacilityName() : "Parking Facility";
        String slot = session.getSlotNumber() != null ? session.getSlotNumber() : "-";
        notificationService.notifySafely(
                session.getCustomerId(),
                "RESERVATION",
                "Parking Session Completed",
                "You have exited " + facility + " (Slot " + slot + "). Thank you for parking with us!",
                "reservations.html",
                "session-exit-" + session.getId()
        );
        return session;
    }

    public List<ParkingSessionDto> getScanHistory(Profile actor) throws SQLException {
        requireOperator(actor);
        return repository.findRecentByOwnerId(actor.getId());
    }

    private static void requireOperator(Profile actor) {
        if (actor == null || (actor.getRole() != UserRole.OWNER && actor.getRole() != UserRole.ADMIN)) {
            throw new SecurityException("Authorized operator (Owner or Admin) access required.");
        }
    }

    static String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("QR code or booking reference is required.");
        }
        String trimmed = rawCode.trim();
        int pipeIdx = trimmed.indexOf('|');
        if (pipeIdx > 0) {
            trimmed = trimmed.substring(0, pipeIdx).trim();
        }
        return trimmed.toUpperCase();
    }
}
