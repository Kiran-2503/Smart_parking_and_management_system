package com.smartpark.controller;

import com.smartpark.dto.NavigationNodeDto;
import com.smartpark.dto.NavigationRouteDto;
import com.smartpark.service.IndoorNavigationService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Public indoor navigation routing endpoint:
 *   GET /api/navigation/route?slotId=...&accessible=true|false
 */
@WebServlet(name = "NavigationServlet", urlPatterns = {"/api/navigation/route"})
public class NavigationServlet extends HttpServlet {

    private transient IndoorNavigationService navigationService;

    @Override
    public void init() {
        this.navigationService = new IndoorNavigationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            UUID slotId = OwnerServletHelper.parseUuid(request.getParameter("slotId"), "slotId");
            boolean accessibleOnly = Boolean.parseBoolean(request.getParameter("accessible"));
            NavigationRouteDto route = navigationService.findRouteToSlot(slotId, accessibleOnly);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeRoute(route));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String serializeRoute(NavigationRouteDto r) {
        StringBuilder waypoints = new StringBuilder("[");
        List<NavigationNodeDto> nodes = r.getWaypoints();
        for (int i = 0; i < nodes.size(); i++) {
            if (i > 0) waypoints.append(',');
            NavigationNodeDto n = nodes.get(i);
            waypoints.append("{")
                     .append("\"id\":\"").append(n.getId()).append("\",")
                     .append("\"floorId\":\"").append(n.getFloorId()).append("\",")
                     .append("\"floorNumber\":").append(n.getFloorNumber()).append(",")
                     .append("\"floorName\":\"").append(JsonResponseUtil.escapeJson(n.getFloorName())).append("\",")
                     .append("\"nodeType\":\"").append(JsonResponseUtil.escapeJson(n.getNodeType())).append("\",")
                     .append("\"label\":\"").append(JsonResponseUtil.escapeJson(n.getLabel())).append("\",")
                     .append("\"posX\":").append(n.getPosX().toPlainString()).append(",")
                     .append("\"posY\":").append(n.getPosY().toPlainString()).append(",")
                     .append("\"posZ\":").append(n.getPosZ().toPlainString()).append(",")
                     .append("\"isAccessible\":").append(n.isAccessible())
                     .append("}");
        }
        waypoints.append(']');

        StringBuilder instr = new StringBuilder("[");
        List<String> lines = r.getInstructions();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) instr.append(',');
            instr.append('"').append(JsonResponseUtil.escapeJson(lines.get(i))).append('"');
        }
        instr.append(']');

        return "{" +
                "\"available\":" + r.isAvailable() + "," +
                "\"message\":\"" + JsonResponseUtil.escapeJson(r.getMessage()) + "\"," +
                "\"destinationSlotId\":\"" + r.getDestinationSlotId() + "\"," +
                "\"destinationFloorId\":" + (r.getDestinationFloorId() == null ? "null" : "\"" + r.getDestinationFloorId() + "\"") + "," +
                "\"totalDistance\":" + r.getTotalDistance() + "," +
                "\"waypoints\":" + waypoints + "," +
                "\"instructions\":" + instr +
                "}";
    }
}
