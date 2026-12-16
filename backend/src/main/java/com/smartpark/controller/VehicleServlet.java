package com.smartpark.controller;

import com.smartpark.dto.VehicleRequestDto;
import com.smartpark.model.Profile;
import com.smartpark.model.Vehicle;
import com.smartpark.service.VehicleService;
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
 * Customer-scoped vehicle management servlet:
 *   GET    /api/vehicles
 *   POST   /api/vehicles
 *   GET    /api/vehicles/{id}
 *   PUT    /api/vehicles/{id}
 *   DELETE /api/vehicles/{id}
 *   POST   /api/vehicles/{id}/default
 */
@WebServlet(name = "VehicleServlet", urlPatterns = {"/api/vehicles", "/api/vehicles/*"})
public class VehicleServlet extends HttpServlet {

    private transient VehicleService vehicleService;

    @Override
    public void init() {
        this.vehicleService = new VehicleService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        try {
            if (parts.length == 0) {
                List<Vehicle> list = vehicleService.listVehicles(actor);
                StringBuilder sb = new StringBuilder("{\"items\":[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(serializeVehicle(list.get(i)));
                }
                sb.append("]}");
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
            } else if (parts.length == 1) {
                UUID id = OwnerServletHelper.parseUuid(parts[0], "vehicle ID");
                Vehicle v = vehicleService.getVehicle(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeVehicle(v));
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
                VehicleRequestDto reqDto = parseBody(request);
                Vehicle created = vehicleService.createVehicle(actor, reqDto);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeVehicle(created));
            } else if (parts.length == 2 && "default".equals(parts[1])) {
                UUID id = OwnerServletHelper.parseUuid(parts[0], "vehicle ID");
                Vehicle updated = vehicleService.setDefaultVehicle(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeVehicle(updated));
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
            UUID id = OwnerServletHelper.parseUuid(parts[0], "vehicle ID");
            VehicleRequestDto reqDto = parseBody(request);
            Vehicle updated = vehicleService.updateVehicle(actor, id, reqDto);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeVehicle(updated));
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
            UUID id = OwnerServletHelper.parseUuid(parts[0], "vehicle ID");
            vehicleService.deleteVehicle(actor, id);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static VehicleRequestDto parseBody(HttpServletRequest request) throws IOException {
        Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
        return new VehicleRequestDto(
                JsonRequestUtil.getString(map, "registrationNumber"),
                JsonRequestUtil.getString(map, "vehicleType"),
                JsonRequestUtil.getString(map, "make"),
                JsonRequestUtil.getString(map, "model"),
                JsonRequestUtil.getString(map, "color"),
                Boolean.TRUE.equals(JsonRequestUtil.getBoolean(map, "isEv")),
                Boolean.TRUE.equals(JsonRequestUtil.getBoolean(map, "isDefault"))
        );
    }

    private static String serializeVehicle(Vehicle v) {
        return "{" +
                "\"id\":\"" + v.getId() + "\"," +
                "\"customerId\":\"" + v.getCustomerId() + "\"," +
                "\"registrationNumber\":\"" + JsonResponseUtil.escapeJson(v.getRegistrationNumber()) + "\"," +
                "\"vehicleType\":\"" + JsonResponseUtil.escapeJson(v.getVehicleType()) + "\"," +
                "\"make\":" + jsonStringOrNull(v.getMake()) + "," +
                "\"model\":" + jsonStringOrNull(v.getModel()) + "," +
                "\"color\":" + jsonStringOrNull(v.getColor()) + "," +
                "\"isEv\":" + v.isEv() + "," +
                "\"isDefault\":" + v.isDefault() +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
