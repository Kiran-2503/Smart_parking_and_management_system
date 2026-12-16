package com.smartpark.controller;

import com.smartpark.dto.PaymentDto;
import com.smartpark.model.Profile;
import com.smartpark.service.PaymentService;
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
 * Customer payment servlet:
 *   GET  /api/payments
 *   POST /api/payments/create-order
 *   POST /api/payments/verify
 *   POST /api/payments/{id}/fail
 */
@WebServlet(name = "PaymentServlet", urlPatterns = {"/api/payments", "/api/payments/*"})
public class PaymentServlet extends HttpServlet {

    private transient PaymentService paymentService;

    @Override
    public void init() {
        this.paymentService = new PaymentService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            List<PaymentDto> list = paymentService.listMyPayments(actor);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeList(list));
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
            if (parts.length == 1 && "create-order".equals(parts[0])) {
                UUID reservationId = OwnerServletHelper.parseUuid(
                        JsonRequestUtil.getString(map, "reservationId"), "reservationId");
                PaymentDto order = paymentService.createOrder(actor, reservationId);
                String sandboxSig = paymentService.computeSandboxSignature(
                        order.getProviderOrderId(), "pay_sb_" + order.getId().toString().substring(0, 8));
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                        serializeWithSandboxHint(order, sandboxSig));
            } else if (parts.length == 1 && "verify".equals(parts[0])) {
                UUID paymentId = OwnerServletHelper.parseUuid(
                        JsonRequestUtil.getString(map, "paymentId"), "paymentId");
                String orderId = JsonRequestUtil.getString(map, "providerOrderId");
                String payId = JsonRequestUtil.getString(map, "providerPaymentId");
                String sig = JsonRequestUtil.getString(map, "signature");
                String method = JsonRequestUtil.getString(map, "method");

                PaymentDto paid = paymentService.verifyAndCompletePayment(
                        actor, paymentId, orderId, payId, sig, method);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(paid));
            } else if (parts.length == 2 && "fail".equals(parts[1])) {
                UUID paymentId = OwnerServletHelper.parseUuid(parts[0], "paymentId");
                String reason = JsonRequestUtil.getString(map, "reason");
                PaymentDto failed = paymentService.markPaymentFailed(actor, paymentId, reason);
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, serializeOne(failed));
            } else {
                JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        "{\"error\":\"Endpoint not found.\"}");
            }
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }

    static String serializeList(List<PaymentDto> list) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(serializeOne(list.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String serializeWithSandboxHint(PaymentDto p, String sandboxSig) {
        String base = serializeOne(p);
        return base.substring(0, base.length() - 1)
                + ",\"sandboxSignature\":\"" + JsonResponseUtil.escapeJson(sandboxSig) + "\"}";
    }

    static String serializeOne(PaymentDto p) {
        return "{" +
                "\"id\":\"" + p.getId() + "\"," +
                "\"reservationId\":\"" + p.getReservationId() + "\"," +
                "\"facilityName\":\"" + JsonResponseUtil.escapeJson(p.getFacilityName()) + "\"," +
                "\"bookingReference\":\"" + JsonResponseUtil.escapeJson(p.getBookingReference()) + "\"," +
                "\"amountInr\":" + p.getAmountInr().toPlainString() + "," +
                "\"currency\":\"" + JsonResponseUtil.escapeJson(p.getCurrency()) + "\"," +
                "\"provider\":\"" + JsonResponseUtil.escapeJson(p.getProvider()) + "\"," +
                "\"providerOrderId\":" + jsonStringOrNull(p.getProviderOrderId()) + "," +
                "\"providerPaymentId\":" + jsonStringOrNull(p.getProviderPaymentId()) + "," +
                "\"paymentMethod\":" + jsonStringOrNull(p.getPaymentMethod()) + "," +
                "\"status\":\"" + JsonResponseUtil.escapeJson(p.getStatus()) + "\"," +
                "\"receiptNumber\":" + jsonStringOrNull(p.getReceiptNumber()) + "," +
                "\"failureReason\":" + jsonStringOrNull(p.getFailureReason()) + "," +
                "\"paidAt\":" + jsonStringOrNull(p.getPaidAt() != null ? p.getPaidAt().toString() : null) +
                "}";
    }

    private static String jsonStringOrNull(String value) {
        return value == null ? "null" : "\"" + JsonResponseUtil.escapeJson(value) + "\"";
    }
}
