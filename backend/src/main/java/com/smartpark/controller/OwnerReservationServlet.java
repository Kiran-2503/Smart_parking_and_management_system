package com.smartpark.controller;

import com.smartpark.dto.ReservationDto;
import com.smartpark.model.Profile;
import com.smartpark.service.ReservationService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Owner-scoped reservation listing servlet:
 *   GET /api/owner/reservations
 */
@WebServlet(name = "OwnerReservationServlet", urlPatterns = {"/api/owner/reservations"})
public class OwnerReservationServlet extends HttpServlet {

    private transient ReservationService reservationService;

    @Override
    public void init() {
        this.reservationService = new ReservationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        try {
            List<ReservationDto> list = reservationService.listOwnerReservations(actor);
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ReservationServlet.serializeList(list));
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
