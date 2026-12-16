package com.smartpark.controller;

import com.smartpark.dto.SectionRequestDto;
import com.smartpark.dto.SlotRequestDto;
import com.smartpark.model.ParkingSection;
import com.smartpark.model.ParkingSlot;
import com.smartpark.model.Profile;
import com.smartpark.service.OwnerStructureService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Owner-scoped section and nested slot servlet:
 *   PUT    /api/owner/sections/{sectionId}
 *   DELETE /api/owner/sections/{sectionId}
 *   GET    /api/owner/sections/{sectionId}/slots
 *   POST   /api/owner/sections/{sectionId}/slots
 */
@WebServlet(name = "OwnerSectionServlet", urlPatterns = {"/api/owner/sections/*"})
public class OwnerSectionServlet extends HttpServlet {

    private transient OwnerStructureService structureService;

    @Override
    public void init() {
        this.structureService = new OwnerStructureService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 2 && "slots".equals(parts[1])) {
                UUID sectionId = OwnerServletHelper.parseUuid(parts[0], "section ID");
                List<ParkingSlot> slots = structureService.listSlots(actor, sectionId);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                        OwnerServletHelper.serializeSlots(slots));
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
            if (parts.length == 2 && "slots".equals(parts[1])) {
                UUID sectionId = OwnerServletHelper.parseUuid(parts[0], "section ID");
                SlotRequestDto reqDto = parseSlotRequest(request);
                ParkingSlot created = structureService.createSlot(actor, sectionId, reqDto);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                        OwnerServletHelper.serializeSlot(created));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length != 1) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
                return;
            }
            UUID sectionId = OwnerServletHelper.parseUuid(parts[0], "section ID");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            Object infoObj = map.get("layoutInfo");
            Integer order = JsonRequestUtil.getInteger(map, "displayOrder");
            SectionRequestDto reqDto = new SectionRequestDto(
                    JsonRequestUtil.getString(map, "name"),
                    infoObj != null ? infoObj.toString() : "{}",
                    order != null ? order : 0
            );
            ParkingSection updated = structureService.updateSection(actor, sectionId, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeSection(updated));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length != 1) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
                return;
            }
            UUID sectionId = OwnerServletHelper.parseUuid(parts[0], "section ID");
            structureService.deleteSection(actor, sectionId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    static SlotRequestDto parseSlotRequest(HttpServletRequest request) throws IOException {
        Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
        SlotRequestDto dto = new SlotRequestDto(
                JsonRequestUtil.getString(map, "slotNumber"),
                JsonRequestUtil.getString(map, "slotType"),
                JsonRequestUtil.getStringList(map, "compatibleVehicleTypes"),
                JsonRequestUtil.getString(map, "status"),
                JsonRequestUtil.getBigDecimal(map, "posX"),
                JsonRequestUtil.getBigDecimal(map, "posY"),
                JsonRequestUtil.getBigDecimal(map, "posZ"),
                JsonRequestUtil.getBigDecimal(map, "rotationY"),
                JsonRequestUtil.getBigDecimal(map, "width"),
                JsonRequestUtil.getBigDecimal(map, "length")
        );
        dto.setHasEvCharger(Boolean.TRUE.equals(JsonRequestUtil.getBoolean(map, "hasEvCharger")));
        dto.setChargerConnectorType(JsonRequestUtil.getString(map, "chargerConnectorType"));
        dto.setChargingPowerKw(JsonRequestUtil.getBigDecimal(map, "chargingPowerKw"));
        dto.setChargingRatePerKwh(JsonRequestUtil.getBigDecimal(map, "chargingRatePerKwh"));
        dto.setChargerStatus(JsonRequestUtil.getString(map, "chargerStatus"));
        dto.setAccessible(Boolean.TRUE.equals(JsonRequestUtil.getBoolean(map, "isAccessible")));
        dto.setAccessibilityNotes(JsonRequestUtil.getString(map, "accessibilityNotes"));
        return dto;
    }
}
