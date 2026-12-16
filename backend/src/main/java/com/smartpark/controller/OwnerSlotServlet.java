package com.smartpark.controller;

import com.smartpark.dto.SlotRequestDto;
import com.smartpark.model.ParkingSlot;
import com.smartpark.model.Profile;
import com.smartpark.service.OwnerStructureService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

/**
 * Owner-scoped individual parking slot servlet:
 *   GET    /api/owner/slots/{slotId}
 *   PUT    /api/owner/slots/{slotId}
 *   PATCH  /api/owner/slots/{slotId}
 *   DELETE /api/owner/slots/{slotId}
 */
@WebServlet(name = "OwnerSlotServlet", urlPatterns = {"/api/owner/slots/*"})
public class OwnerSlotServlet extends HttpServlet {

    private transient OwnerStructureService structureService;

    @Override
    public void init() {
        this.structureService = new OwnerStructureService();
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(request.getMethod())) {
            doPatch(request, response);
            return;
        }
        super.service(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length != 1) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
                return;
            }
            UUID slotId = OwnerServletHelper.parseUuid(parts[0], "slot ID");
            ParkingSlot slot = structureService.getSlot(actor, slotId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeSlot(slot));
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
            UUID slotId = OwnerServletHelper.parseUuid(parts[0], "slot ID");
            SlotRequestDto reqDto = OwnerSectionServlet.parseSlotRequest(request);
            ParkingSlot updated = structureService.updateSlot(actor, slotId, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeSlot(updated));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    protected void doPatch(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length != 1) {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
                return;
            }
            UUID slotId = OwnerServletHelper.parseUuid(parts[0], "slot ID");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            String status = JsonRequestUtil.getString(map, "status");
            ParkingSlot updated = structureService.updateSlotStatus(actor, slotId, status);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    OwnerServletHelper.serializeSlot(updated));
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
            UUID slotId = OwnerServletHelper.parseUuid(parts[0], "slot ID");
            structureService.deleteSlot(actor, slotId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
