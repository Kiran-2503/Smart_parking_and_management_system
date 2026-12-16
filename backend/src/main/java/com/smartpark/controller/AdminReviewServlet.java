package com.smartpark.controller;

import com.smartpark.dto.ReviewDto;
import com.smartpark.model.Profile;
import com.smartpark.service.ReviewService;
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
 * Admin review moderation servlet:
 *   GET  /api/admin/reviews
 *   POST /api/admin/reviews/{id}/hide
 *   POST /api/admin/reviews/{id}/restore
 */
@WebServlet(name = "AdminReviewServlet", urlPatterns = {"/api/admin/reviews", "/api/admin/reviews/*"})
public class AdminReviewServlet extends HttpServlet {

    private transient ReviewService reviewService;

    @Override
    public void init() {
        this.reviewService = new ReviewService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            List<ReviewDto> list = reviewService.listAllForAdmin(actor);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, ReviewServlet.serializeList(list));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 2) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            return;
        }
        try {
            UUID reviewId = OwnerServletHelper.parseUuid(parts[0], "reviewId");
            String action = parts[1];
            ReviewDto updated;
            if ("hide".equals(action)) {
                String body = JsonRequestUtil.readBody(request);
                Map<String, Object> map = body.isBlank() ? Map.of() : JsonRequestUtil.parseJsonObject(body);
                updated = reviewService.moderateReview(actor, reviewId, true, JsonRequestUtil.getString(map, "reason"));
            } else if ("restore".equals(action)) {
                updated = reviewService.moderateReview(actor, reviewId, false, null);
            } else {
                throw new IllegalArgumentException("Unsupported moderation action: " + action);
            }
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, ReviewServlet.serializeOne(updated));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
