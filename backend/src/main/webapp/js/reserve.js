(function () {
    "use strict";

    let authState = null;
    let slotId = null;

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Reserve] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const params = new URLSearchParams(window.location.search);
        const facilityId = params.get("facilityId");
        const floorId = params.get("floorId");
        slotId = params.get("slotId");
        const slotNumber = params.get("slotNumber") || "Selected Slot";

        if (!slotId) {
            document.getElementById("reserve-slot-summary").textContent = "No slot selected.";
            document.getElementById("confirm-reserve-btn").disabled = true;
            return;
        }

        if (facilityId && floorId) {
            document.getElementById("back-explorer-link").href =
                "explorer-3d.html?facilityId=" + encodeURIComponent(facilityId) +
                "&floorId=" + encodeURIComponent(floorId);
        }

        document.getElementById("reserve-slot-summary").textContent =
            "Reserving Slot " + slotNumber;

        // Default date & time (next hour)
        const now = new Date();
        now.setMinutes(0, 0, 0);
        now.setHours(now.getHours() + 1);
        document.getElementById("res-date").value = now.toISOString().slice(0, 10);
        document.getElementById("res-start-time").value = now.toTimeString().slice(0, 5);

        await loadVehicles();
        bindQuickVehicle();
        bindForm();
    });

    async function loadVehicles() {
        const selectEl = document.getElementById("res-vehicle");
        try {
            const data = await window.SmartParkApi.listVehicles(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                selectEl.innerHTML = '<option value="">No registered vehicles</option>';
                document.getElementById("confirm-reserve-btn").disabled = true;
                setFeedback("Please register a vehicle in My Vehicles before reserving.", true);
                return;
            }
            selectEl.innerHTML = items.map(function (v) {
                return '<option value="' + escapeHtml(v.id) + '"' + (v.isDefault ? ' selected' : '') + '>' +
                    escapeHtml(v.registrationNumber) + ' (' + escapeHtml(v.vehicleType) + ')' +
                    '</option>';
            }).join("");
        } catch (err) {
            setFeedback("Unable to load your vehicles.", true);
        }
    }

    function bindQuickVehicle() {
        const toggleBtn = document.getElementById("toggle-quick-vehicle-btn");
        const box = document.getElementById("quick-vehicle-box");
        const saveBtn = document.getElementById("qv-save-btn");

        toggleBtn.addEventListener("click", function () {
            box.style.display = box.style.display === "none" ? "block" : "none";
        });

        saveBtn.addEventListener("click", async function () {
            const reg = document.getElementById("qv-reg").value.trim();
            const type = document.getElementById("qv-type").value;
            if (reg.length < 2) {
                setFeedback("Registration number must be at least 2 characters.", true);
                return;
            }
            saveBtn.disabled = true;
            try {
                const created = await window.SmartParkApi.createVehicle(authState.session.access_token, {
                    registrationNumber: reg,
                    vehicleType: type,
                    isDefault: true
                });
                box.style.display = "none";
                document.getElementById("qv-reg").value = "";
                document.getElementById("confirm-reserve-btn").disabled = false;
                setFeedback("Vehicle added.", false);
                await loadVehicles();
                document.getElementById("res-vehicle").value = created.id;
            } catch (err) {
                setFeedback(err.message || "Unable to add vehicle.", true);
            } finally {
                saveBtn.disabled = false;
            }
        });
    }

    function bindForm() {
        document.getElementById("reserve-form").addEventListener("submit", async function (e) {
            e.preventDefault();
            const vehicleId = document.getElementById("res-vehicle").value;
            const dateStr = document.getElementById("res-date").value;
            const timeStr = document.getElementById("res-start-time").value;
            const durationMin = Number(document.getElementById("res-duration").value);
            const notes = document.getElementById("res-notes").value.trim() || null;

            const startDate = new Date(dateStr + "T" + timeStr + ":00");
            const endDate = new Date(startDate.getTime() + durationMin * 60000);

            const btn = document.getElementById("confirm-reserve-btn");
            btn.disabled = true;
            try {
                const created = await window.SmartParkApi.createReservation(authState.session.access_token, {
                    slotId: slotId,
                    vehicleId: vehicleId,
                    startTime: startDate.toISOString(),
                    endTime: endDate.toISOString(),
                    notes: notes
                });
                showConfirmation(created);
            } catch (err) {
                setFeedback(err.message || "Unable to complete reservation.", true);
                btn.disabled = false;
            }
        });
    }

    function showConfirmation(r) {
        document.getElementById("reserve-card").style.display = "none";
        document.getElementById("confirmation-card").style.display = "block";
        document.getElementById("confirmation-details").innerHTML =
            '<p><strong>Booking Reference:</strong> ' + escapeHtml(r.bookingReference) + '</p>' +
            '<p><strong>Facility:</strong> ' + escapeHtml(r.facilityName) + '</p>' +
            '<p><strong>Slot:</strong> ' + escapeHtml(r.slotNumber) + ' (' + escapeHtml(r.floorName) + ')</p>' +
            '<p><strong>Vehicle:</strong> ' + escapeHtml(r.vehicleRegistration) + '</p>' +
            '<p><strong>Window:</strong> ' + new Date(r.startTime).toLocaleString() + ' – ' + new Date(r.endTime).toLocaleString() + '</p>';
    }

    function setFeedback(text, isError) {
        const el = document.getElementById("reserve-feedback");
        el.textContent = text;
        el.style.color = isError ? "var(--red)" : "var(--accent)";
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
