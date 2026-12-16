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

    public ParkingSessionService() {
        this(new ParkingSessionRepository());
    }

    public ParkingSessionService(ParkingSessionRepository repository) {
        this.repository = repository;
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
        return repository.processEntry(code, actor.getId(), actor.getRole() == UserRole.ADMIN);
    }

    public ParkingSessionDto recordExit(Profile actor, String rawCode) throws SQLException {
        requireOperator(actor);
        String code = normalizeCode(rawCode);
        return repository.processExit(code, actor.getId(), actor.getRole() == UserRole.ADMIN);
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
