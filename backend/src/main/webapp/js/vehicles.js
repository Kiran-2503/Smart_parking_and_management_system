(function () {
    "use strict";

    let authState = null;
    let editingId = null;
    let vehicles = [];

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Vehicles] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        document.getElementById("logout-btn").addEventListener("click", async function () {
            try {
                await authState.client.auth.signOut();
            } catch (err) {
                console.error("[Vehicles] Sign out error:", err);
            }
            window.location.href = "login.html";
        });

        bindForm();
        await loadVehicles();
    });

    function syncPreviewFromForm() {
        if (!window.SmartParkVehicle3D) return;
        const reg = document.getElementById("veh-reg").value.trim();
        const type = document.getElementById("veh-type").value;
        const color = document.getElementById("veh-color").value.trim();
        const isEv = document.getElementById("veh-ev").checked;
        window.SmartParkVehicle3D.update({
            vehicleType: type,
            color: color || "Teal",
            isEv: isEv,
            label: reg || type
        });
    }

    function bindForm() {
        document.getElementById("cancel-vehicle-edit-btn").addEventListener("click", resetForm);

        ["veh-reg", "veh-type", "veh-color", "veh-ev"].forEach(function (id) {
            const el = document.getElementById(id);
            if (!el) return;
            el.addEventListener("input", syncPreviewFromForm);
            el.addEventListener("change", syncPreviewFromForm);
        });

        document.getElementById("vehicle-form").addEventListener("submit", async function (e) {
            e.preventDefault();
            const payload = {
                registrationNumber: document.getElementById("veh-reg").value.trim(),
                vehicleType: document.getElementById("veh-type").value,
                make: document.getElementById("veh-make").value.trim() || null,
                model: document.getElementById("veh-model").value.trim() || null,
                color: document.getElementById("veh-color").value.trim() || null,
                isEv: document.getElementById("veh-ev").checked,
                isDefault: document.getElementById("veh-default").checked
            };

            const btn = document.getElementById("save-vehicle-btn");
            btn.disabled = true;
            try {
                if (editingId) {
                    await window.SmartParkApi.updateVehicle(authState.session.access_token, editingId, payload);
                    setFeedback("Vehicle updated.", false);
                } else {
                    await window.SmartParkApi.createVehicle(authState.session.access_token, payload);
                    setFeedback("Vehicle added.", false);
                }
                resetForm();
                await loadVehicles();
            } catch (err) {
                setFeedback(err.message || "Unable to save vehicle.", true);
            } finally {
                btn.disabled = false;
            }
        });
    }

    async function loadVehicles() {
        const listEl = document.getElementById("vehicles-list");
        try {
            const data = await window.SmartParkApi.listVehicles(authState.session.access_token);
            vehicles = data.items || [];
            renderVehicles();
            if (vehicles.length > 0 && window.SmartParkVehicle3D) {
                const featured = vehicles.find(function (item) { return item.isDefault; }) || vehicles[0];
                window.SmartParkVehicle3D.update({
                    vehicleType: featured.vehicleType,
                    color: featured.color || "Teal",
                    isEv: Boolean(featured.isEv),
                    label: featured.registrationNumber
                });
            }
        } catch (err) {
            console.error("[Vehicles] Load failed:", err);
            listEl.innerHTML = '<div class="error-state" style="grid-column:1 / -1;">Unable to load vehicles.</div>';
        }
    }

    function renderVehicles() {
        const listEl = document.getElementById("vehicles-list");
        if (vehicles.length === 0) {
            listEl.innerHTML = '<div class="empty-state" style="grid-column:1 / -1;">No vehicles registered yet. Add your first vehicle above.</div>';
            return;
        }

        listEl.innerHTML = vehicles.map(function (v) {
            const iconName = v.vehicleType === "TWO_WHEELER" ? "bike" : "car";
            const details = [v.make, v.model, v.color].filter(Boolean).join(" · ");
            return (
                '<article class="facility-card">' +
                '  <div class="facility-card-header">' +
                '    <div style="display:flex;align-items:center;gap:10px;">' +
                '      <span class="brand-mark" style="background:var(--surface-muted);color:var(--text);">' +
                '        <i data-lucide="' + iconName + '" size="18"></i>' +
                '      </span>' +
                '      <div>' +
                '        <h3 style="letter-spacing:0.04em;">' + escapeHtml(v.registrationNumber) + '</h3>' +
                '        <p class="subtitle" style="font-size:0.88rem;">' + escapeHtml(details || v.vehicleType) + '</p>' +
                '      </div>' +
                '    </div>' +
                '    <div style="display:flex;gap:6px;flex-wrap:wrap;">' +
                       (v.isDefault ? '<span class="badge badge-green">Default</span>' : '') +
                       (v.isEv ? '<span class="badge">EV</span>' : '') +
                '      <span class="badge">' + escapeHtml(v.vehicleType) + '</span>' +
                '    </div>' +
                '  </div>' +
                '  <div style="margin-top:14px;display:flex;gap:8px;flex-wrap:wrap;">' +
                '    <button type="button" class="btn btn-accent preview-veh-btn" data-id="' + escapeHtml(v.id) + '">View in 3D</button>' +
                     (!v.isDefault
                         ? '<button type="button" class="btn btn-outline def-veh-btn" data-id="' + escapeHtml(v.id) + '">Set Default</button>'
                         : '') +
                '    <button type="button" class="btn btn-outline edit-veh-btn" data-id="' + escapeHtml(v.id) + '">Edit</button>' +
                '    <button type="button" class="btn btn-outline del-veh-btn" data-id="' + escapeHtml(v.id) + '" style="color:var(--red);">Delete</button>' +
                '  </div>' +
                '</article>'
            );
        }).join("");

        if (window.lucide) window.lucide.createIcons();

        listEl.querySelectorAll(".preview-veh-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                const v = vehicles.find(function (item) { return item.id === btn.getAttribute("data-id"); });
                if (v && window.SmartParkVehicle3D) {
                    window.SmartParkVehicle3D.update({
                        vehicleType: v.vehicleType,
                        color: v.color || "Teal",
                        isEv: Boolean(v.isEv),
                        label: v.registrationNumber
                    });
                }
            });
        });

        listEl.querySelectorAll(".def-veh-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                try {
                    await window.SmartParkApi.setDefaultVehicle(authState.session.access_token, btn.getAttribute("data-id"));
                    await loadVehicles();
                } catch (err) {
                    setFeedback(err.message || "Unable to set default vehicle.", true);
                }
            });
        });

        listEl.querySelectorAll(".edit-veh-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                const v = vehicles.find(function (item) { return item.id === btn.getAttribute("data-id"); });
                if (v) populateForm(v);
            });
        });

        listEl.querySelectorAll(".del-veh-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                if (!window.confirm("Delete this vehicle?")) return;
                try {
                    await window.SmartParkApi.deleteVehicle(authState.session.access_token, btn.getAttribute("data-id"));
                    setFeedback("Vehicle deleted.", false);
                    await loadVehicles();
                } catch (err) {
                    setFeedback(err.message || "Unable to delete vehicle.", true);
                }
            });
        });
    }

    function populateForm(v) {
        editingId = v.id;
        document.getElementById("vehicle-form-title").textContent = "Edit Vehicle: " + v.registrationNumber;
        document.getElementById("cancel-vehicle-edit-btn").style.display = "inline-flex";
        document.getElementById("veh-reg").value = v.registrationNumber;
        document.getElementById("veh-type").value = v.vehicleType;
        document.getElementById("veh-make").value = v.make || "";
        document.getElementById("veh-model").value = v.model || "";
        document.getElementById("veh-color").value = v.color || "";
        document.getElementById("veh-ev").checked = Boolean(v.isEv);
        document.getElementById("veh-default").checked = Boolean(v.isDefault);
        syncPreviewFromForm();
    }

    function resetForm() {
        editingId = null;
        document.getElementById("vehicle-form-title").textContent = "Add Vehicle";
        document.getElementById("cancel-vehicle-edit-btn").style.display = "none";
        document.getElementById("vehicle-form").reset();
    }

    function setFeedback(text, isError) {
        const el = document.getElementById("vehicle-feedback");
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
