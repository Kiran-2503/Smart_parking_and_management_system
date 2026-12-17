package com.smartpark.controller;

import com.smartpark.dto.ReservationDto;
import com.smartpark.dto.ReservationRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.service.ReservationService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Customer reservation servlet:
 *   GET  /api/reservations
 *   POST /api/reservations
 *   GET  /api/reservations/{id}
 *   POST /api/reservations/{id}/cancel
 */
@WebServlet(name = "ReservationServlet", urlPatterns = {"/api/reservations", "/api/reservations/*"})
public class ReservationServlet extends HttpServlet {

    private transient ReservationService reservationService;

    @Override
    public void init() {
        this.reservationService = new ReservationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 0) {
                List<ReservationDto> list = reservationService.listMyReservations(actor);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeList(list));
            } else if (parts.length == 2 && "slot".equals(parts[0])) {
                UUID slotId = OwnerServletHelper.parseUuid(parts[1], "slot ID");
                List<OffsetDateTime[]> windows = reservationService.listSlotBookedWindows(slotId);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeBookedWindows(windows));
            } else if (parts.length == 1) {
                UUID id = OwnerServletHelper.parseUuid(parts[0], "reservation ID");
                ReservationDto dto = reservationService.getReservation(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(dto));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 0) {
                Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
                UUID slotId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "slotId"), "slotId");
                UUID vehicleId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "vehicleId"), "vehicleId");
                OffsetDateTime start = parseIsoDateTime(JsonRequestUtil.getString(map, "startTime"), "startTime");
                OffsetDateTime end = parseIsoDateTime(JsonRequestUtil.getString(map, "endTime"), "endTime");
                String notes = JsonRequestUtil.getString(map, "notes");

                ReservationDto created = reservationService.createReservation(
                        actor, new ReservationRequestDto(slotId, vehicleId, start, end, notes));
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeOne(created));
            } else if (parts.length == 2 && "cancel".equals(parts[1])) {
                UUID id = OwnerServletHelper.parseUuid(parts[0], "reservation ID");
                ReservationDto cancelled = reservationService.cancelReservation(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(cancelled));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static OffsetDateTime parseIsoDateTime(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        try {
            return OffsetDateTime.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid ISO-8601 timestamp for " + field + ".");
        }
    }

    private static String serializeBookedWindows(List<OffsetDateTime[]> windows) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < windows.size(); i++) {
            if (i > 0) sb.append(',');
            OffsetDateTime[] w = windows.get(i);
            sb.append("{\"startTime\":\"").append(JsonResponseUtil.escapeJson(w[0].toString())).append('"')
              .append(",\"endTime\":\"").append(JsonResponseUtil.escapeJson(w[1].toString())).append('"')
              .append(",\"status\":\"RESERVED\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    static String serializeList(List<ReservationDto> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeOne(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    static String serializeOne(ReservationDto r) {
        return "{" +
                "\"id\":\"" + r.getId() + "\"," +
                "\"customerId\":\"" + r.getCustomerId() + "\"," +
                "\"facilityId\":\"" + r.getFacilityId() + "\"," +
                "\"facilityName\":\"" + JsonResponseUtil.escapeJson(r.getFacilityName()) + "\"," +
                "\"slotId\":\"" + r.getSlotId() + "\"," +
                "\"slotNumber\":\"" + JsonResponseUtil.escapeJson(r.getSlotNumber()) + "\"," +
                "\"floorName\":\"" + JsonResponseUtil.escapeJson(r.getFloorName()) + "\"," +
                "\"vehicleId\":\"" + r.getVehicleId() + "\"," +
                "\"vehicleRegistration\":\"" + JsonResponseUtil.escapeJson(r.getVehicleRegistration()) + "\"," +
                "\"vehicleType\":\"" + JsonResponseUtil.escapeJson(r.getVehicleType()) + "\"," +
                "\"startTime\":\"" + r.getStartTime() + "\"," +
                "\"endTime\":\"" + r.getEndTime() + "\"," +
                "\"status\":\"" + JsonResponseUtil.escapeJson(r.getStatus()) + "\"," +
                "\"bookingReference\":\"" + JsonResponseUtil.escapeJson(r.getBookingReference()) + "\"," +
                "\"notes\":" + (r.getNotes() == null ? "null" : "\"" + JsonResponseUtil.escapeJson(r.getNotes()) + "\"") + "," +
                "\"createdAt\":\"" + r.getCreatedAt() + "\"" +
                "}";
    }
}
