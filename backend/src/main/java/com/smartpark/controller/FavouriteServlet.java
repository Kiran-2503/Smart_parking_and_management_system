package com.smartpark.controller;

import com.smartpark.dto.FavouriteDto;
import com.smartpark.model.Profile;
import com.smartpark.service.FavouriteService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Customer favourites servlet:
 *   GET    /api/favourites
 *   POST   /api/favourites/{facilityId}
 *   DELETE /api/favourites/{facilityId}
 */
@WebServlet(name = "FavouriteServlet", urlPatterns = {"/api/favourites", "/api/favourites/*"})
public class FavouriteServlet extends HttpServlet {

    private transient FavouriteService favouriteService;

    @Override
    public void init() {
        this.favouriteService = new FavouriteService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            List<FavouriteDto> list = favouriteService.listFavourites(actor);
            StringBuilder sb = new StringBuilder("{\"items\":[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                FavouriteDto f = list.get(i);
                sb.append("{")
                  .append("\"id\":\"").append(f.getId()).append("\",")
                  .append("\"facilityId\":\"").append(f.getFacilityId()).append("\",")
                  .append("\"facilityName\":\"").append(JsonResponseUtil.escapeJson(f.getFacilityName())).append("\",")
                  .append("\"address\":\"").append(JsonResponseUtil.escapeJson(f.getAddress())).append("\",")
                  .append("\"locality\":").append(f.getLocality() == null ? "null" : "\"" + JsonResponseUtil.escapeJson(f.getLocality()) + "\"").append(",")
                  .append("\"availableSlots\":").append(f.getAvailableSlots()).append(",")
                  .append("\"totalSlots\":").append(f.getTotalSlots())
                  .append("}");
            }
            sb.append("]}");
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, sb.toString());
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 1) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"facilityId required.\"}");
            return;
        }
        try {
            UUID facilityId = OwnerServletHelper.parseUuid(parts[0], "facilityId");
            favouriteService.addFavourite(actor, facilityId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"saved\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 1) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"facilityId required.\"}");
            return;
        }
        try {
            UUID facilityId = OwnerServletHelper.parseUuid(parts[0], "facilityId");
            favouriteService.removeFavourite(actor, facilityId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"removed\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
