package com.smartpark.controller;

import com.smartpark.model.ParkingBuilding;
import com.smartpark.model.ParkingFloor;
import com.smartpark.model.ParkingSection;
import com.smartpark.model.ParkingSlot;
import com.smartpark.model.Profile;
import com.smartpark.security.AuthFilter;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Shared HTTP helper and JSON serializers for owner structure servlets.
 */
final class OwnerServletHelper {

    private OwnerServletHelper() {
    }

    static Profile requireActor(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = (Profile) request.getAttribute(AuthFilter.ATTR_AUTH_PROFILE);
        if (actor == null) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"Unauthorized\"}");
            return null;
        }
        return actor;
    }

    static String[] splitPath(String pathInfo) {
        if (pathInfo == null || "/".equals(pathInfo)) {
            return new String[0];
        }
        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }

    static UUID parseUuid(String raw, String label) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid " + label + " format.");
        }
    }

    static void handleException(HttpServletResponse response, Exception ex) throws IOException {
        if (ex instanceof IllegalArgumentException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof SecurityException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof NoSuchElementException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof IllegalStateException) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                    "{\"error\":\"" + JsonResponseUtil.escapeJson(ex.getMessage()) + "\"}");
        } else if (ex instanceof SQLException sqlEx) {
            if ("23505".equals(sqlEx.getSQLState())) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        "{\"error\":\"A record with that unique identifier already exists.\"}");
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                        "{\"error\":\"Database operation failed.\"}");
            }
        } else {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"error\":\"Unexpected server error.\"}");
        }
    }

    static String serializeBuilding(ParkingBuilding b) {
        return "{" +
                "\"id\":\"" + b.getId() + "\"," +
                "\"facilityId\":\"" + b.getFacilityId() + "\"," +
                "\"name\":\"" + JsonResponseUtil.escapeJson(b.getName()) + "\"," +
                "\"assetReference\":" + jsonStringOrNull(b.getAssetReference()) + "," +
                "\"templateKey\":" + jsonStringOrNull(b.getTemplateKey()) + "," +
                "\"assetVersion\":" + b.getAssetVersion() +
                "}";
    }

    static String serializeBuildings(List<ParkingBuilding> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeBuilding(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    static String serializeFloor(ParkingFloor f) {
        return "{" +
                "\"id\":\"" + f.getId() + "\"," +
                "\"buildingId\":\"" + f.getBuildingId() + "\"," +
                "\"floorNumber\":" + f.getFloorNumber() + "," +
                "\"name\":\"" + JsonResponseUtil.escapeJson(f.getName()) + "\"," +
                "\"layoutReference\":" + jsonStringOrNull(f.getLayoutReference()) + "," +
                "\"layoutMetadata\":" + (f.getLayoutMetadataJson() != null ? f.getLayoutMetadataJson() : "{}") +
                "}";
    }

    static String serializeFloors(List<ParkingFloor> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeFloor(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    static String serializeSection(ParkingSection s) {
        return "{" +
                "\"id\":\"" + s.getId() + "\"," +
                "\"floorId\":\"" + s.getFloorId() + "\"," +
                "\"name\":\"" + JsonResponseUtil.escapeJson(s.getName()) + "\"," +
                "\"layoutInfo\":" + (s.getLayoutInfoJson() != null ? s.getLayoutInfoJson() : "{}") + "," +
                "\"displayOrder\":" + s.getDisplayOrder() +
                "}";
    }

    static String serializeSections(List<ParkingSection> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeSection(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    static String serializeSlot(ParkingSlot s) {
        StringBuilder vehicles = new StringBuilder("[");
        List<String> list = s.getCompatibleVehicleTypes();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) vehicles.append(',');
            vehicles.append('"').append(JsonResponseUtil.escapeJson(list.get(i))).append('"');
        }
        vehicles.append(']');

        return "{" +
                "\"id\":\"" + s.getId() + "\"," +
                "\"sectionId\":\"" + s.getSectionId() + "\"," +
                "\"slotNumber\":\"" + JsonResponseUtil.escapeJson(s.getSlotNumber()) + "\"," +
                "\"slotType\":\"" + JsonResponseUtil.escapeJson(s.getSlotType()) + "\"," +
                "\"compatibleVehicleTypes\":" + vehicles + "," +
                "\"status\":\"" + JsonResponseUtil.escapeJson(s.getStatus()) + "\"," +
                "\"posX\":" + s.getPosX().toPlainString() + "," +
                "\"posY\":" + s.getPosY().toPlainString() + "," +
                "\"posZ\":" + s.getPosZ().toPlainString() + "," +
                "\"rotationY\":" + s.getRotationY().toPlainString() + "," +
                "\"width\":" + s.getWidth().toPlainString() + "," +
                "\"length\":" + s.getLength().toPlainString() + "," +
                "\"hasEvCharger\":" + s.isHasEvCharger() + "," +
                "\"chargerConnectorType\":" + jsonStringOrNull(s.getChargerConnectorType()) + "," +
                "\"chargingPowerKw\":" + (s.getChargingPowerKw() != null ? s.getChargingPowerKw().toPlainString() : "null") + "," +
                "\"chargingRatePerKwh\":" + (s.getChargingRatePerKwh() != null ? s.getChargingRatePerKwh().toPlainString() : "null") + "," +
                "\"chargerStatus\":" + jsonStringOrNull(s.getChargerStatus()) + "," +
                "\"isAccessible\":" + s.isAccessible() + "," +
                "\"accessibilityNotes\":" + jsonStringOrNull(s.getAccessibilityNotes()) +
                "}";
    }

    static String serializeSlots(List<ParkingSlot> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeSlot(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
