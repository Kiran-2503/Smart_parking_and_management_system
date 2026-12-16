package com.smartpark.controller;

import com.smartpark.dto.NavigationEdgeDto;
import com.smartpark.dto.NavigationNodeDto;
import com.smartpark.model.Profile;
import com.smartpark.service.IndoorNavigationService;
import com.smartpark.util.JsonRequestUtil;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Owner-scoped indoor navigation graph configuration servlet:
 *   GET    /api/owner/navigation/nodes?buildingId=...
 *   POST   /api/owner/navigation/nodes
 *   DELETE /api/owner/navigation/nodes/{id}
 *   GET    /api/owner/navigation/edges?buildingId=...
 *   POST   /api/owner/navigation/edges
 *   DELETE /api/owner/navigation/edges/{id}
 */
@WebServlet(name = "OwnerNavigationServlet", urlPatterns = {"/api/owner/navigation/*"})
public class OwnerNavigationServlet extends HttpServlet {

    private transient IndoorNavigationService navigationService;

    @Override
    public void init() {
        this.navigationService = new IndoorNavigationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            UUID buildingId = OwnerServletHelper.parseUuid(request.getParameter("buildingId"), "buildingId");
            if (parts.length == 1 && "nodes".equals(parts[0])) {
                List<NavigationNodeDto> nodes = navigationService.listNodes(actor, buildingId);
                StringBuilder sb = new StringBuilder("{\"items\":[");
                for (int i = 0; i < nodes.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(serializeNode(nodes.get(i)));
                }
                sb.append("]}");
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
            } else if (parts.length == 1 && "edges".equals(parts[0])) {
                List<NavigationEdgeDto> edges = navigationService.listEdges(actor, buildingId);
                StringBuilder sb = new StringBuilder("{\"items\":[");
                for (int i = 0; i < edges.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(serializeEdge(edges.get(i)));
                }
                sb.append("]}");
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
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
            UUID buildingId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "buildingId"), "buildingId");

            if (parts.length == 1 && "nodes".equals(parts[0])) {
                UUID floorId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "floorId"), "floorId");
                String rawSlot = JsonRequestUtil.getString(map, "slotId");
                UUID slotId = (rawSlot == null || rawSlot.isBlank()) ? null : OwnerServletHelper.parseUuid(rawSlot, "slotId");
                Boolean acc = JsonRequestUtil.getBoolean(map, "isAccessible");

                NavigationNodeDto created = navigationService.createNode(
                        actor, buildingId, floorId,
                        JsonRequestUtil.getString(map, "nodeType"),
                        JsonRequestUtil.getString(map, "label"),
                        JsonRequestUtil.getBigDecimal(map, "posX"),
                        JsonRequestUtil.getBigDecimal(map, "posY"),
                        JsonRequestUtil.getBigDecimal(map, "posZ"),
                        acc == null || acc,
                        slotId
                );
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeNode(created));
            } else if (parts.length == 1 && "edges".equals(parts[0])) {
                UUID fromId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "fromNodeId"), "fromNodeId");
                UUID toId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "toNodeId"), "toNodeId");
                BigDecimal weight = JsonRequestUtil.getBigDecimal(map, "weight");
                Boolean acc = JsonRequestUtil.getBoolean(map, "isAccessible");
                Boolean bidir = JsonRequestUtil.getBoolean(map, "bidirectional");

                NavigationEdgeDto created = navigationService.createEdge(
                        actor, buildingId, fromId, toId, weight,
                        acc == null || acc,
                        JsonRequestUtil.getString(map, "instruction"),
                        bidir == null || bidir
                );
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeEdge(created));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 2) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"Invalid path.\"}");
            return;
        }
        try {
            UUID id = OwnerServletHelper.parseUuid(parts[1], "id");
            if ("nodes".equals(parts[0])) {
                navigationService.deleteNode(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
            } else if ("edges".equals(parts[0])) {
                navigationService.deleteEdge(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String serializeNode(NavigationNodeDto n) {
        return "{" +
                "\"id\":\"" + n.getId() + "\"," +
                "\"buildingId\":\"" + n.getBuildingId() + "\"," +
                "\"floorId\":\"" + n.getFloorId() + "\"," +
                "\"floorNumber\":" + n.getFloorNumber() + "," +
                "\"nodeType\":\"" + JsonResponseUtil.escapeJson(n.getNodeType()) + "\"," +
                "\"label\":\"" + JsonResponseUtil.escapeJson(n.getLabel()) + "\"," +
                "\"posX\":" + n.getPosX().toPlainString() + "," +
                "\"posY\":" + n.getPosY().toPlainString() + "," +
                "\"posZ\":" + n.getPosZ().toPlainString() + "," +
                "\"isAccessible\":" + n.isAccessible() +
                "}";
    }

    private static String serializeEdge(NavigationEdgeDto e) {
        return "{" +
                "\"id\":\"" + e.getId() + "\"," +
                "\"buildingId\":\"" + e.getBuildingId() + "\"," +
                "\"fromNodeId\":\"" + e.getFromNodeId() + "\"," +
                "\"toNodeId\":\"" + e.getToNodeId() + "\"," +
                "\"weight\":" + e.getWeight().toPlainString() + "," +
                "\"isAccessible\":" + e.isAccessible() + "," +
                "\"bidirectional\":" + e.isBidirectional() +
                "}";
    }
}
