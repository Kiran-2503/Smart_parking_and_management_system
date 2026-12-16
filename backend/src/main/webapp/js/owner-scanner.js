(function () {
    "use strict";

    let authState = null;
    let html5Qr = null;

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Scanner] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const role = (authState.profile.role || "").toLowerCase();
        if (role !== "owner" && role !== "admin") {
            document.getElementById("scan-result").innerHTML =
                '<div class="error-state">Authorized operator access required.</div>';
            return;
        }

        document.getElementById("start-camera-btn").addEventListener("click", startCamera);
        document.getElementById("manual-lookup-form").addEventListener("submit", async function (e) {
            e.preventDefault();
            const code = document.getElementById("manual-code-input").value.trim();
            if (code) await lookupCode(code);
        });

        await loadHistory();
    });

    async function startCamera() {
        const statusEl = document.getElementById("camera-status");
        if (!window.Html5Qrcode) {
            statusEl.textContent = "Camera QR library unavailable. Use manual lookup.";
            return;
        }
        try {
            html5Qr = new window.Html5Qrcode("qr-reader");
            await html5Qr.start(
                { facingMode: "environment" },
                { fps: 10, qrbox: { width: 220, height: 220 } },
                async function (decodedText) {
                    await html5Qr.stop().catch(() => {});
                    document.getElementById("manual-code-input").value = decodedText;
                    await lookupCode(decodedText);
                }
            );
            statusEl.textContent = "Camera active. Point at customer QR pass.";
        } catch (err) {
            statusEl.textContent = "Camera permission denied or unavailable. Use manual lookup below.";
        }
    }

    async function lookupCode(code) {
        const resultEl = document.getElementById("scan-result");
        resultEl.innerHTML = '<div class="loading-state">Verifying...</div>';
        try {
            const s = await window.SmartParkApi.scannerLookup(authState.session.access_token, code);
            const canEnter = !s.status && s.reservationStatus === "CONFIRMED";
            const canExit = s.status === "ACTIVE";

            resultEl.innerHTML =
                '<div>' +
                '  <p><strong>Facility:</strong> ' + escapeHtml(s.facilityName) + '</p>' +
                '  <p><strong>Booking Ref:</strong> ' + escapeHtml(s.bookingReference) + ' (' + escapeHtml(s.reservationStatus) + ')</p>' +
                '  <p><strong>Slot:</strong> ' + escapeHtml(s.slotNumber) + ' · <strong>Vehicle:</strong> ' + escapeHtml(s.vehicleRegistration) + '</p>' +
                '  <p><strong>Session Status:</strong> ' + escapeHtml(s.status || "NOT_ENTERED") + '</p>' +
                '  <div style="display:flex;gap:10px;margin-top:14px;flex-wrap:wrap;">' +
                     (canEnter
                         ? '<button id="approve-entry-btn" type="button" class="btn btn-primary">Approve Entry</button>'
                         : '') +
                     (canExit
                         ? '<button id="process-exit-btn" type="button" class="btn btn-primary">Process Exit</button>'
                         : '') +
                '  </div>' +
                '</div>';

            const entryBtn = document.getElementById("approve-entry-btn");
            if (entryBtn) {
                entryBtn.addEventListener("click", async function () {
                    entryBtn.disabled = true;
                    try {
                        await window.SmartParkApi.scannerEntry(authState.session.access_token, code);
                        await lookupCode(code);
                        await loadHistory();
                    } catch (err) {
                        alert(err.message || "Entry failed.");
                        entryBtn.disabled = false;
                    }
                });
            }

            const exitBtn = document.getElementById("process-exit-btn");
            if (exitBtn) {
                exitBtn.addEventListener("click", async function () {
                    exitBtn.disabled = true;
                    try {
                        await window.SmartParkApi.scannerExit(authState.session.access_token, code);
                        await lookupCode(code);
                        await loadHistory();
                    } catch (err) {
                        alert(err.message || "Exit failed.");
                        exitBtn.disabled = false;
                    }
                });
            }
        } catch (err) {
            resultEl.innerHTML = '<div class="error-state">' + escapeHtml(err.message || "Invalid QR or booking reference.") + '</div>';
        }
    }

    async function loadHistory() {
        const histEl = document.getElementById("scan-history");
        try {
            const data = await window.SmartParkApi.scannerHistory(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                histEl.innerHTML = '<div class="empty-state">No entry/exit sessions recorded yet.</div>';
                return;
            }
            histEl.innerHTML = items.map(function (s) {
                return (
                    '<article class="facility-card" style="padding:12px 16px;">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <strong>' + escapeHtml(s.bookingReference) + '</strong> — Slot ' + escapeHtml(s.slotNumber) +
                    '      <p class="subtitle" style="font-size:0.84rem;">' +
                             escapeHtml(s.facilityName) + ' · Vehicle: ' + escapeHtml(s.vehicleRegistration) +
                    '      </p>' +
                    '    </div>' +
                    '    <span class="badge">' + escapeHtml(s.status) + '</span>' +
                    '  </div>' +
                    '</article>'
                );
            }).join("");
        } catch (err) {
            histEl.innerHTML = '<div class="error-state">Unable to load scan history.</div>';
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
