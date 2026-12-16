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
 * Owner review management servlet:
 *   GET  /api/owner/reviews?rating=...
 *   POST /api/owner/reviews/{id}/reply
 */
@WebServlet(name = "OwnerReviewServlet", urlPatterns = {"/api/owner/reviews", "/api/owner/reviews/*"})
public class OwnerReviewServlet extends HttpServlet {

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
            String rawRating = request.getParameter("rating");
            Integer rating = (rawRating == null || rawRating.isBlank()) ? null : Integer.parseInt(rawRating.trim());
            List<ReviewDto> list = reviewService.listOwnerReviews(actor, rating);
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
        if (parts.length != 2 || !"reply".equals(parts[1])) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            return;
        }
        try {
            UUID reviewId = OwnerServletHelper.parseUuid(parts[0], "reviewId");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            ReviewDto updated = reviewService.replyToReview(actor, reviewId, JsonRequestUtil.getString(map, "reply"));
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, ReviewServlet.serializeOne(updated));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
