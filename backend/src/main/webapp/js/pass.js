(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        let authState = null;
        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Pass] Session check failed:", err);
        }
        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const params = new URLSearchParams(window.location.search);
        const reservationId = params.get("reservationId");
        const cardEl = document.getElementById("pass-card");
        if (!reservationId) {
            cardEl.innerHTML = '<div class="error-state">Missing reservationId.</div>';
            return;
        }

        try {
            const p = await window.SmartParkApi.getParkingPass(authState.session.access_token, reservationId);
            cardEl.innerHTML =
                '<span class="badge badge-green" style="margin-bottom:8px;">' + escapeHtml(p.paymentStatus) + '</span>' +
                '<h1 style="margin:0 0 4px;font-size:1.4rem;">' + escapeHtml(p.facilityName) + '</h1>' +
                '<p class="subtitle" style="margin-bottom:18px;">Pass Code: <strong>' + escapeHtml(p.passCode) + '</strong></p>' +
                '<div id="qr-container" style="display:inline-block;padding:12px;background:#fff;border:1px solid var(--border);border-radius:8px;margin-bottom:18px;"></div>' +
                '<div style="text-align:left;">' +
                '  <p><strong>Booking Ref:</strong> ' + escapeHtml(p.bookingReference) + '</p>' +
                '  <p><strong>Location:</strong> ' + escapeHtml(p.buildingName) + ' · ' + escapeHtml(p.floorName) + ' · Slot ' + escapeHtml(p.slotNumber) + '</p>' +
                '  <p><strong>Vehicle:</strong> ' + escapeHtml(p.vehicleRegistration) + '</p>' +
                '  <p><strong>Valid:</strong> ' + new Date(p.startTime).toLocaleString() + ' – ' + new Date(p.endTime).toLocaleString() + '</p>' +
                '</div>';

            if (window.QRCode) {
                new window.QRCode(document.getElementById("qr-container"), {
                    text: p.passCode + "|" + p.bookingReference,
                    width: 160,
                    height: 160
                });
            }
        } catch (err) {
            cardEl.innerHTML = '<div class="error-state">' + escapeHtml(err.message || "Digital pass not available.") + '</div>';
        }
    });

    function escapeHtml(str) {
        if (str == null) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }
})();
