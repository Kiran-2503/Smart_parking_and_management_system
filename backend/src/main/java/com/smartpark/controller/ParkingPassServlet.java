package com.smartpark.controller;

import com.smartpark.dto.ParkingPassDto;
import com.smartpark.model.Profile;
import com.smartpark.service.PaymentService;
import com.smartpark.util.JsonResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

/**
 * Digital parking pass servlet:
 *   GET /api/passes/{reservationId}
 */
@WebServlet(name = "ParkingPassServlet", urlPatterns = {"/api/passes/*"})
public class ParkingPassServlet extends HttpServlet {

    private transient PaymentService paymentService;

    @Override
    public void init() {
        this.paymentService = new PaymentService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Profile actor = OwnerServletHelper.requireActor(request, response);
        if (actor == null) return;

        String[] parts = OwnerServletHelper.splitPath(request.getPathInfo());
        if (parts.length != 1) {
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                    "{\"error\":\"Pass endpoint not found.\"}");
            return;
        }

        try {
            UUID reservationId = OwnerServletHelper.parseUuid(parts[0], "reservationId");
            ParkingPassDto pass = paymentService.getDigitalPass(actor, reservationId);
            String json = "{" +
                    "\"reservationId\":\"" + pass.getReservationId() + "\"," +
                    "\"bookingReference\":\"" + JsonResponseUtil.escapeJson(pass.getBookingReference()) + "\"," +
                    "\"passCode\":\"" + JsonResponseUtil.escapeJson(pass.getPassCode()) + "\"," +
                    "\"facilityName\":\"" + JsonResponseUtil.escapeJson(pass.getFacilityName()) + "\"," +
                    "\"buildingName\":\"" + JsonResponseUtil.escapeJson(pass.getBuildingName()) + "\"," +
                    "\"floorName\":\"" + JsonResponseUtil.escapeJson(pass.getFloorName()) + "\"," +
                    "\"slotNumber\":\"" + JsonResponseUtil.escapeJson(pass.getSlotNumber()) + "\"," +
                    "\"vehicleRegistration\":\"" + JsonResponseUtil.escapeJson(pass.getVehicleRegistration()) + "\"," +
                    "\"startTime\":\"" + pass.getStartTime() + "\"," +
                    "\"endTime\":\"" + pass.getEndTime() + "\"," +
                    "\"paymentStatus\":\"" + JsonResponseUtil.escapeJson(pass.getPaymentStatus()) + "\"," +
                    "\"isConsumed\":" + pass.isConsumed() + "," +
                    "\"expiresAt\":\"" + pass.getExpiresAt() + "\"" +
                    "}";
            JsonResponseUtil.writeJson(response, HttpServletResponse.SC_OK, json);
        } catch (Exception ex) {
            OwnerServletHelper.handleException(response, ex);
        }
    }
}
