package com.smartpark.controller;

import com.smartpark.dto.FloorLayoutDto;
import com.smartpark.dto.SlotDto;
import com.smartpark.service.ParkingLayoutService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Public read-only servlet for retrieving 3D floor layouts:
 * GET /api/floors/{floorId}/layout
 */
@WebServlet(name = "FloorLayoutServlet", urlPatterns = {"/api/floors/*"})
public class FloorLayoutServlet extends HttpServlet {

    private transient ParkingLayoutService layoutService;

    @Override
    public void init() {
        this.layoutService = new ParkingLayoutService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || !pathInfo.endsWith("/layout")) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Floor layout endpoint not found.\"}");
            return;
        }

        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        String[] parts = trimmed.split("/");
        if (parts.length != 2 || !"layout".equals(parts[1])) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Floor layout endpoint not found.\"}");
            return;
        }

        UUID floorId;
        try {
            floorId = UUID.fromString(parts[0]);
        } catch (IllegalArgumentException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"Invalid floor ID format.\"}");
            return;
        }

        try {
            Optional<FloorLayoutDto> layoutOpt = layoutService.getFloorLayout(floorId);
            if (layoutOpt.isEmpty()) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Floor layout not found.\"}");
                return;
            }
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeLayout(layoutOpt.get()));
        } catch (SQLException ex) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\":\"Unable to load floor layout.\"}");
        }
    }

    private static String serializeLayout(FloorLayoutDto layout) {
        StringBuilder sb = new StringBuilder();
        sb.append("{")
          .append("\"facilityId\":\"").append(layout.getFacilityId()).append("\",")
          .append("\"facilityName\":\"").append(JsonResponseUtil.escapeJson(layout.getFacilityName())).append("\",")
          .append("\"buildingId\":\"").append(layout.getBuildingId()).append("\",")
          .append("\"buildingName\":\"").append(JsonResponseUtil.escapeJson(layout.getBuildingName())).append("\",")
          .append("\"floorId\":\"").append(layout.getFloorId()).append("\",")
          .append("\"floorNumber\":").append(layout.getFloorNumber()).append(",")
          .append("\"floorName\":\"").append(JsonResponseUtil.escapeJson(layout.getFloorName())).append("\",")
          .append("\"layoutReference\":").append(jsonStringOrNull(layout.getLayoutReference())).append(",")
          .append("\"layoutMetadata\":").append(layout.getLayoutMetadataJson() != null ? layout.getLayoutMetadataJson() : "{}").append(",")
          .append("\"sections\":[");

        List<FloorLayoutDto.SectionLayout> sections = layout.getSections();
        for (int i = 0; i < sections.size(); i++) {
            if (i > 0) sb.append(',');
            FloorLayoutDto.SectionLayout sec = sections.get(i);
            sb.append("{")
              .append("\"id\":\"").append(sec.getId()).append("\",")
              .append("\"name\":\"").append(JsonResponseUtil.escapeJson(sec.getName())).append("\",")
              .append("\"layoutInfo\":").append(sec.getLayoutInfoJson() != null ? sec.getLayoutInfoJson() : "{}").append(",")
              .append("\"displayOrder\":").append(sec.getDisplayOrder()).append(",")
              .append("\"slots\":[");

            List<SlotDto> slots = sec.getSlots();
            for (int j = 0; j < slots.size(); j++) {
                if (j > 0) sb.append(',');
                SlotDto slot = slots.get(j);
                sb.append("{")
                  .append("\"id\":\"").append(slot.getId()).append("\",")
                  .append("\"sectionId\":\"").append(slot.getSectionId()).append("\",")
                  .append("\"slotNumber\":\"").append(JsonResponseUtil.escapeJson(slot.getSlotNumber())).append("\",")
                  .append("\"slotType\":\"").append(JsonResponseUtil.escapeJson(slot.getSlotType())).append("\",")
                  .append("\"compatibleVehicleTypes\":").append(serializeStringList(slot.getCompatibleVehicleTypes())).append(",")
                  .append("\"status\":\"").append(JsonResponseUtil.escapeJson(slot.getStatus())).append("\",")
                  .append("\"posX\":").append(slot.getPosX().toPlainString()).append(",")
                  .append("\"posY\":").append(slot.getPosY().toPlainString()).append(",")
                  .append("\"posZ\":").append(slot.getPosZ().toPlainString()).append(",")
                  .append("\"rotationY\":").append(slot.getRotationY().toPlainString()).append(",")
                  .append("\"width\":").append(slot.getWidth().toPlainString()).append(",")
                  .append("\"length\":").append(slot.getLength().toPlainString()).append(",")
                  .append("\"hasEvCharger\":").append(slot.isHasEvCharger()).append(",")
                  .append("\"chargerConnectorType\":").append(jsonStringOrNull(slot.getChargerConnectorType())).append(",")
                  .append("\"chargingPowerKw\":").append(slot.getChargingPowerKw() != null ? slot.getChargingPowerKw().toPlainString() : "null").append(",")
                  .append("\"chargingRatePerKwh\":").append(slot.getChargingRatePerKwh() != null ? slot.getChargingRatePerKwh().toPlainString() : "null").append(",")
                  .append("\"chargerStatus\":").append(jsonStringOrNull(slot.getChargerStatus())).append(",")
                  .append("\"isAccessible\":").append(slot.isAccessible()).append(",")
                  .append("\"accessibilityNotes\":").append(jsonStringOrNull(slot.getAccessibilityNotes())).append(",")
                  .append("\"activeVehicleType\":").append(jsonStringOrNull(slot.getActiveVehicleType()))
                  .append("}");
            }
            sb.append("]}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String serializeStringList(List<String> values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(JsonResponseUtil.escapeJson(values.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
