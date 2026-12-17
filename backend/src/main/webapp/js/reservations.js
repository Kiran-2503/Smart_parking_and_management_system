(function () {
    "use strict";

    let authState = null;

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Reservations] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        document.getElementById("logout-btn").addEventListener("click", async function () {
            try {
                await authState.client.auth.signOut();
            } catch (err) {
                console.error("[Reservations] Sign out error:", err);
            }
            window.location.href = "login.html";
        });

        await Promise.all([loadReservations(), loadPayments()]);
    });

    async function loadReservations() {
        const listEl = document.getElementById("reservations-list");
        try {
            const data = await window.SmartParkApi.listMyReservations(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                listEl.innerHTML =
                    '<div class="empty-state">' +
                    '  <p style="margin:0 0 10px;">You have no reservations yet.</p>' +
                    '  <a href="discover.html" class="btn btn-primary">Discover Parking</a>' +
                    '</div>';
                return;
            }

            listEl.innerHTML = items.map(function (r) {
                const canCancel = r.status === "CONFIRMED" || r.status === "PENDING";
                return (
                    '<article class="facility-card">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <h3>' + escapeHtml(r.facilityName) + ' — Slot ' + escapeHtml(r.slotNumber) + '</h3>' +
                    '      <p class="subtitle" style="font-size:0.9rem;">' +
                    '        Ref: <strong>' + escapeHtml(r.bookingReference) + '</strong> · ' +
                             escapeHtml(r.floorName) + ' · Vehicle: ' + escapeHtml(r.vehicleRegistration) +
                    '      </p>' +
                    '      <p class="subtitle" style="font-size:0.86rem;margin-top:4px;">' +
                             new Date(r.startTime).toLocaleString() + ' – ' + new Date(r.endTime).toLocaleString() +
                    '      </p>' +
                    '    </div>' +
                    '    <span class="badge">' + escapeHtml(r.status) + '</span>' +
                    '  </div>' +
                    '  <div style="margin-top:12px;display:flex;gap:8px;flex-wrap:wrap;">' +
                         (canCancel
                             ? '<button type="button" class="btn btn-primary pay-res-btn" data-id="' + escapeHtml(r.id) + '">Pay &amp; Get Pass</button>' +
                               '<a class="btn btn-outline" href="pass.html?reservationId=' + encodeURIComponent(r.id) + '">View Pass</a>' +
                               '<a class="btn btn-outline" href="explorer-3d.html?facilityId=' + encodeURIComponent(r.facilityId) + '&slotId=' + encodeURIComponent(r.slotId) + '&navigate=1">Navigate to My Slot</a>' +
                               '<button type="button" class="btn btn-outline cancel-res-btn" data-id="' + escapeHtml(r.id) + '" style="color:var(--red);">Cancel</button>'
                             : '') +
                    '  </div>' +
                    '</article>'
                );
            }).join("");

            listEl.querySelectorAll(".pay-res-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const resId = btn.getAttribute("data-id");
                    btn.disabled = true;
                    try {
                        const order = await window.SmartParkApi.createPaymentOrder(authState.session.access_token, resId);
                        const payId = "pay_sb_" + order.id.substring(0, 8);
                        await window.SmartParkApi.verifyPayment(authState.session.access_token, {
                            paymentId: order.id,
                            providerOrderId: order.providerOrderId,
                            providerPaymentId: payId,
                            signature: order.sandboxSignature,
                            method: "RAZORPAY_SANDBOX"
                        });
                        window.location.href = "pass.html?reservationId=" + encodeURIComponent(resId);
                    } catch (err) {
                        alert(err.message || "Payment failed.");
                        btn.disabled = false;
                    }
                });
            });

            listEl.querySelectorAll(".cancel-res-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    if (!window.confirm("Cancel this reservation?")) return;
                    btn.disabled = true;
                    try {
                        await window.SmartParkApi.cancelReservation(authState.session.access_token, btn.getAttribute("data-id"));
                        await loadReservations();
                    } catch (err) {
                        alert(err.message || "Unable to cancel reservation.");
                        btn.disabled = false;
                    }
                });
            });
        } catch (err) {
            console.error("[Reservations] Load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load reservations.</div>';
        }
    }

    async function loadPayments() {
        const listEl = document.getElementById("payments-history-list");
        if (!listEl) return;
        try {
            const data = await window.SmartParkApi.listMyPayments(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                listEl.innerHTML = '<div class="empty-state">No payment transactions recorded yet.</div>';
                return;
            }
            listEl.innerHTML = items.map(function (p) {
                const amt = p.amount != null ? "INR " + Number(p.amount).toFixed(2) : "INR 0.00";
                const dt = p.createdAt ? new Date(p.createdAt).toLocaleString("en-IN", { timeZone: "Asia/Kolkata" }) : "";
                return (
                    '<article class="facility-card">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <h3>' + escapeHtml(amt) + '</h3>' +
                    '      <p class="subtitle" style="font-size:0.86rem;">Ref: ' + escapeHtml(p.providerPaymentId || p.providerOrderId || p.id) + (dt ? ' · ' + escapeHtml(dt) : '') + '</p>' +
                    '    </div>' +
                    '    <span class="badge ' + (p.status === "PAID" ? "badge-green" : "") + '">' + escapeHtml(p.status || "PENDING") + '</span>' +
                    '  </div>' +
                    '  <div class="facility-meta">' +
                         (p.paymentMethod ? '<span class="badge">Method: ' + escapeHtml(p.paymentMethod) + '</span>' : '') +
                         (p.provider ? '<span class="badge">' + escapeHtml(p.provider) + '</span>' : '') +
                    '  </div>' +
                    '</article>'
                );
            }).join("");
        } catch (err) {
            console.error("[Reservations] Payments load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load payment history.</div>';
        }
    }

    function escapeHtml(str) {
        if (str == null) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }
})();
