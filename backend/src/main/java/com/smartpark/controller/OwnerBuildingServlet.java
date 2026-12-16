package com.smartpark.controller;

import com.smartpark.dto.BuildingRequestDto;
import com.smartpark.dto.FloorRequestDto;
import com.smartpark.model.ParkingBuilding;
import com.smartpark.model.ParkingFloor;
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
 * Owner-scoped building and nested floor servlet:
 *   GET    /api/owner/buildings/{buildingId}
 *   PUT    /api/owner/buildings/{buildingId}
 *   DELETE /api/owner/buildings/{buildingId}
 *   GET    /api/owner/buildings/{buildingId}/floors
 *   POST   /api/owner/buildings/{buildingId}/floors
 */
@WebServlet(name = "OwnerBuildingServlet", urlPatterns = {"/api/owner/buildings/*"})
public class OwnerBuildingServlet extends HttpServlet {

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
            if (parts.length == 1) {
                UUID buildingId = OwnerServletHelper.parseUuid(parts[0], "building ID");
                ParkingBuilding b = structureService.getBuilding(actor, buildingId);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                        OwnerServletHelper.serializeBuilding(b));
            } else if (parts.length == 2 && "floors".equals(parts[1])) {
                UUID buildingId = OwnerServletHelper.parseUuid(parts[0], "building ID");
                List<ParkingFloor> floors = structureService.listFloors(actor, buildingId);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                        OwnerServletHelper.serializeFloors(floors));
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
            if (parts.length == 2 && "floors".equals(parts[1])) {
                UUID buildingId = OwnerServletHelper.parseUuid(parts[0], "building ID");
                Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
                Object metaObj = map.get("layoutMetadata");
                FloorRequestDto reqDto = new FloorRequestDto(
                        JsonRequestUtil.getInteger(map, "floorNumber"),
                        JsonRequestUtil.getString(map, "name"),
                        JsonRequestUtil.getString(map, "layoutReference"),
                        metaObj != null ? metaObj.toString() : "{}"
                );
                ParkingFloor created = structureService.createFloor(actor, buildingId, reqDto);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                        OwnerServletHelper.serializeFloor(created));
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
            UUID buildingId = OwnerServletHelper.parseUuid(parts[0], "building ID");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            Integer version = JsonRequestUtil.getInteger(map, "assetVersion");
            BuildingRequestDto reqDto = new BuildingRequestDto(
                    JsonRequestUtil.getString(map, "name"),
                    JsonRequestUtil.getString(map, "assetReference"),
                    JsonRequestUtil.getString(map, "templateKey"),
                    version != null ? version : 1
            );
            ParkingBuilding updated = structureService.updateBuilding(actor, buildingId, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeBuilding(updated));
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
            UUID buildingId = OwnerServletHelper.parseUuid(parts[0], "building ID");
            structureService.deleteBuilding(actor, buildingId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
