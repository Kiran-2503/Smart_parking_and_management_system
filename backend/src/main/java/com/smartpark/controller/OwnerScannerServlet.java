package com.smartpark.controller;

import com.smartpark.dto.ParkingSessionDto;
import com.smartpark.model.Profile;
import com.smartpark.service.ParkingSessionService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Owner/operator QR entry & exit scanner servlet:
 *   GET  /api/owner/scanner/lookup?code=...
 *   GET  /api/owner/scanner/history
 *   POST /api/owner/scanner/entry
 *   POST /api/owner/scanner/exit
 */
@WebServlet(name = "OwnerScannerServlet", urlPatterns = {"/api/owner/scanner/*"})
public class OwnerScannerServlet extends HttpServlet {

    private transient ParkingSessionService sessionService;

    @Override
    public void init() {
        this.sessionService = new ParkingSessionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 1 && "lookup".equals(parts[0])) {
                String code = request.getParameter("code");
                ParkingSessionDto dto = sessionService.lookup(actor, code);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(dto));
            } else if (parts.length == 1 && "history".equals(parts[0])) {
                List<ParkingSessionDto> list = sessionService.getScanHistory(actor);
                StringBuilder sb = new StringBuilder("{\"items\":[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(serializeOne(list.get(i)));
                }
                sb.append("]}");
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Scanner endpoint not found.\"}");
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
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            String code = JsonRequestUtil.getString(map, "code");

            if (parts.length == 1 && "entry".equals(parts[0])) {
                ParkingSessionDto dto = sessionService.recordEntry(actor, code);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(dto));
            } else if (parts.length == 1 && "exit".equals(parts[0])) {
                ParkingSessionDto dto = sessionService.recordExit(actor, code);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(dto));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Scanner endpoint not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String serializeOne(ParkingSessionDto s) {
        return "{" +
                "\"id\":" + jsonStringOrNull(s.getId() != null ? s.getId().toString() : null) + "," +
                "\"reservationId\":\"" + s.getReservationId() + "\"," +
                "\"bookingReference\":\"" + JsonResponseUtil.escapeJson(s.getBookingReference()) + "\"," +
                "\"facilityName\":\"" + JsonResponseUtil.escapeJson(s.getFacilityName()) + "\"," +
                "\"slotNumber\":\"" + JsonResponseUtil.escapeJson(s.getSlotNumber()) + "\"," +
                "\"vehicleRegistration\":\"" + JsonResponseUtil.escapeJson(s.getVehicleRegistration()) + "\"," +
                "\"entryTime\":" + jsonStringOrNull(s.getEntryTime() != null ? s.getEntryTime().toString() : null) + "," +
                "\"exitTime\":" + jsonStringOrNull(s.getExitTime() != null ? s.getExitTime().toString() : null) + "," +
                "\"status\":" + jsonStringOrNull(s.getStatus()) + "," +
                "\"reservationStatus\":\"" + JsonResponseUtil.escapeJson(s.getReservationStatus()) + "\"," +
                "\"passCode\":" + jsonStringOrNull(s.getPassCode()) +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
