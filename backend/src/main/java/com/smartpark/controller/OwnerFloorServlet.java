package com.smartpark.controller;

import com.smartpark.dto.FloorRequestDto;
import com.smartpark.dto.SectionRequestDto;
import com.smartpark.model.ParkingFloor;
import com.smartpark.model.ParkingSection;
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
 * Owner-scoped floor and nested section servlet:
 *   PUT    /api/owner/floors/{floorId}
 *   DELETE /api/owner/floors/{floorId}
 *   GET    /api/owner/floors/{floorId}/sections
 *   POST   /api/owner/floors/{floorId}/sections
 */
@WebServlet(name = "OwnerFloorServlet", urlPatterns = {"/api/owner/floors/*"})
public class OwnerFloorServlet extends HttpServlet {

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
            if (parts.length == 2 && "sections".equals(parts[1])) {
                UUID floorId = OwnerServletHelper.parseUuid(parts[0], "floor ID");
                List<ParkingSection> sections = structureService.listSections(actor, floorId);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                        OwnerServletHelper.serializeSections(sections));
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
            if (parts.length == 2 && "sections".equals(parts[1])) {
                UUID floorId = OwnerServletHelper.parseUuid(parts[0], "floor ID");
                Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
                Object infoObj = map.get("layoutInfo");
                Integer order = JsonRequestUtil.getInteger(map, "displayOrder");
                SectionRequestDto reqDto = new SectionRequestDto(
                        JsonRequestUtil.getString(map, "name"),
                        infoObj != null ? infoObj.toString() : "{}",
                        order != null ? order : 0
                );
                ParkingSection created = structureService.createSection(actor, floorId, reqDto);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                        OwnerServletHelper.serializeSection(created));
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
            UUID floorId = OwnerServletHelper.parseUuid(parts[0], "floor ID");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            Object metaObj = map.get("layoutMetadata");
            FloorRequestDto reqDto = new FloorRequestDto(
                    JsonRequestUtil.getInteger(map, "floorNumber"),
                    JsonRequestUtil.getString(map, "name"),
                    JsonRequestUtil.getString(map, "layoutReference"),
                    metaObj != null ? metaObj.toString() : "{}"
            );
            ParkingFloor updated = structureService.updateFloor(actor, floorId, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeFloor(updated));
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
            UUID floorId = OwnerServletHelper.parseUuid(parts[0], "floor ID");
            structureService.deleteFloor(actor, floorId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
