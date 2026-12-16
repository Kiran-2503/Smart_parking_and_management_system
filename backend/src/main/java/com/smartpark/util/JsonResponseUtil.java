package com.smartpark.util;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * Utility class for writing standardized JSON HTTP responses.
 */
public final class JsonResponseUtil {

    private JsonResponseUtil() {
        // Utility class; prevent instantiation.
    }

    public static void writeJson(HttpServletResponse response, int statusCode, String jsonBody)
            throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            writer.write(jsonBody);
        }
    }

    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
