package com.smartpark.controller;

import com.smartpark.dto.FacilityReviewsSummaryDto;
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
 * Facility reviews servlet:
 *   GET    /api/reviews?facilityId=... (public)
 *   POST   /api/reviews (authenticated)
 *   PUT    /api/reviews/{id} (authenticated)
 *   DELETE /api/reviews/{id} (authenticated)
 */
@WebServlet(name = "ReviewServlet", urlPatterns = {"/api/reviews", "/api/reviews/*"})
public class ReviewServlet extends HttpServlet {

    private transient ReviewService reviewService;

    @Override
    public void init() {
        this.reviewService = new ReviewService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            UUID facilityId = OwnerServletHelper.parseUuid(request.getParameter("facilityId"), "facilityId");
            FacilityReviewsSummaryDto summary = reviewService.getFacilityReviews(facilityId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeSummary(summary));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            UUID facilityId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "facilityId"), "facilityId");
            UUID reservationId = OwnerServletHelper.parseUuid(JsonRequestUtil.getString(map, "reservationId"), "reservationId");
            Integer rating = JsonRequestUtil.getInteger(map, "rating");
            String comment = JsonRequestUtil.getString(map, "comment");

            ReviewDto created = reviewService.createReview(
                    actor, facilityId, reservationId, rating != null ? rating : 0, comment);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED, serializeOne(created));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 1) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            return;
        }
        try {
            UUID reviewId = OwnerServletHelper.parseUuid(parts[0], "reviewId");
            Map<String, Object> map = JsonRequestUtil.parseJsonObject(JsonRequestUtil.readBody(request));
            Integer rating = JsonRequestUtil.getInteger(map, "rating");
            String comment = JsonRequestUtil.getString(map, "comment");

            ReviewDto updated = reviewService.updateReview(actor, reviewId, rating != null ? rating : 0, comment);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(updated));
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
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"Not found.\"}");
            return;
        }
        try {
            UUID reviewId = OwnerServletHelper.parseUuid(parts[0], "reviewId");
            reviewService.deleteReview(actor, reviewId);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String serializeSummary(FacilityReviewsSummaryDto s) {
        StringBuilder dist = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<Integer, Integer> e : s.getDistribution().entrySet()) {
            if (!first) dist.append(',');
            first = false;
            dist.append('"').append(e.getKey()).append("\":").append(e.getValue());
        }
        dist.append('}');

        return "{" +
                "\"averageRating\":" + s.getAverageRating() + "," +
                "\"totalReviews\":" + s.getTotalReviews() + "," +
                "\"distribution\":" + dist + "," +
                "\"reviews\":" + serializeListArray(s.getReviews()) +
                "}";
    }

    static String serializeList(List<ReviewDto> list) {
        return "{\"items\":" + serializeListArray(list) + "}";
    }

    private static String serializeListArray(List<ReviewDto> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeOne(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    static String serializeOne(ReviewDto r) {
        return "{" +
                "\"id\":\"" + r.getId() + "\"," +
                "\"facilityId\":\"" + r.getFacilityId() + "\"," +
                "\"facilityName\":\"" + JsonResponseUtil.escapeJson(r.getFacilityName()) + "\"," +
                "\"customerId\":\"" + r.getCustomerId() + "\"," +
                "\"customerName\":\"" + JsonResponseUtil.escapeJson(r.getCustomerName()) + "\"," +
                "\"reservationId\":\"" + r.getReservationId() + "\"," +
                "\"verifiedBooking\":true," +
                "\"rating\":" + r.getRating() + "," +
                "\"comment\":" + jsonStringOrNull(r.getComment()) + "," +
                "\"ownerReply\":" + jsonStringOrNull(r.getOwnerReply()) + "," +
                "\"isHidden\":" + r.isHidden() + "," +
                "\"moderationReason\":" + jsonStringOrNull(r.getModerationReason()) + "," +
                "\"createdAt\":\"" + r.getCreatedAt() + "\"" +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
