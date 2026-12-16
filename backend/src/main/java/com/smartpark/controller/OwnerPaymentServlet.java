package com.smartpark.controller;

import com.smartpark.dto.PaymentDto;
import com.smartpark.model.Profile;
import com.smartpark.service.PaymentService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Owner-scoped payment listing servlet:
 *   GET /api/owner/payments
 */
@WebServlet(name = "OwnerPaymentServlet", urlPatterns = {"/api/owner/payments"})
public class OwnerPaymentServlet extends HttpServlet {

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
            List<PaymentDto> list = paymentService.listOwnerPayments(actor);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    PaymentServlet.serializeList(list));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
