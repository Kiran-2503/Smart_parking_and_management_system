package com.smartpark.controller;

import com.smartpark.dto.NotificationDto;
import com.smartpark.model.Profile;
import com.smartpark.service.NotificationService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * In-app Notification Center servlet:
 *   GET    /api/notifications?category=...
 *   POST   /api/notifications/read-all
 *   POST   /api/notifications/{id}/read
 *   DELETE /api/notifications/{id}
 */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/api/notifications", "/api/notifications/*"})
public class NotificationServlet extends HttpServlet {

    private transient NotificationService notificationService;

    @Override
    public void init() {
        this.notificationService = new NotificationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            String category = request.getParameter("category");
            List<NotificationDto> items = notificationService.listMyNotifications(actor, category);
            int unreadCount = notificationService.getUnreadCount(actor);

            StringBuilder sb = new StringBuilder();
            sb.append("{\"unreadCount\":").append(unreadCount).append(",\"items\":[");
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) sb.append(',');
                NotificationDto n = items.get(i);
                sb.append("{")
                  .append("\"id\":\"").append(n.getId()).append("\",")
                  .append("\"category\":\"").append(JsonResponseUtil.escapeJson(n.getCategory())).append("\",")
                  .append("\"title\":\"").append(JsonResponseUtil.escapeJson(n.getTitle())).append("\",")
                  .append("\"message\":\"").append(JsonResponseUtil.escapeJson(n.getMessage())).append("\",")
                  .append("\"targetUrl\":").append(jsonStringOrNull(n.getTargetUrl())).append(",")
                  .append("\"isRead\":").append(n.isRead()).append(",")
                  .append("\"createdAt\":\"").append(n.getCreatedAt()).append("\"")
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
        try {
            if (parts.length == 1 && "read-all".equals(parts[0])) {
                notificationService.markAllAsRead(actor);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"updated\":true}");
            } else if (parts.length == 2 && "read".equals(parts[1])) {
                UUID id = OwnerServletHelper.parseUuid(parts[0], "notificationId");
                notificationService.markAsRead(actor, id);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"updated\":true}");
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
        if (parts.length != 1) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"notificationId required.\"}");
            return;
        }
        try {
            UUID id = OwnerServletHelper.parseUuid(parts[0], "notificationId");
            notificationService.deleteNotification(actor, id);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, "{\"deleted\":true}");
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
