package com.smartpark.controller;

import com.smartpark.dto.SchemaVerificationDto;
import com.smartpark.service.DatabaseVerificationService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * Temporary schema verification servlet mapped to /api/health/schema.
 * Delegates verification to DatabaseVerificationService.
 */
@WebServlet(name = "SchemaHealthServlet", urlPatterns = {"/api/health/schema"})
public class SchemaHealthServlet extends HttpServlet {

    private transient DatabaseVerificationService verificationService;

    @Override
    public void init() {
        this.verificationService = new DatabaseVerificationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        SchemaVerificationDto result = verificationService.verifySchema();
        int httpStatus = "VERIFIED".equals(result.getStatus())
                ? HttpServletResponse.SC_OK
                : HttpServletResponse.SC_SERVICE_UNAVAILABLE;

        StringBuilder tablesJson = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Boolean> entry : result.getTables().entrySet()) {
            if (!first) {
                tablesJson.append(',');
            }
            first = false;
            tablesJson.append('"')
                    .append(JsonResponseUtil.escapeJson(entry.getKey()))
                    .append("\":")
                    .append(entry.getValue());
        }
        tablesJson.append('}');

        String json = String.format(
                "{\"status\":\"%s\",\"connectivityOk\":%s,\"tables\":%s}",
                JsonResponseUtil.escapeJson(result.getStatus()),
                result.isConnectivityOk(),
                tablesJson
        );
        JsonResponseUtil.writeJson(response, httpStatus, json);
    }
}
