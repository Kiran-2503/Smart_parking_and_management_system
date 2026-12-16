(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        if (window.lucide) lucide.createIcons();

        const params = new URLSearchParams(window.location.search);
        const facilityId = params.get("id");
        if (!facilityId) {
            renderError("No facility ID specified.");
            return;
        }
        loadFacility(facilityId);
    });

    async function loadFacility(facilityId) {
        try {
            const facility = await window.SmartParkApi.getFacilityDetail(facilityId);
            renderFacility(facility);
        } catch (err) {
            console.error("[SmartPark] Failed to load facility:", err);
            renderError(err.status === 404 ? "Parking facility not found." : "Unable to load facility details.");
        }
    }

    function renderFacility(f) {
        const container = document.getElementById("facility-content");
        const buildings = f.buildings || [];

        let buildingOptions = "";
        buildings.forEach(function (b, idx) {
            buildingOptions += '<option value="' + idx + '">' + escapeHtml(b.name) + '</option>';
        });

        container.innerHTML =
            '<section class="hero-card">' +
            '  <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:16px;flex-wrap:wrap;">' +
            '    <div>' +
            '      <h1>' + escapeHtml(f.name) + '</h1>' +
            '      <p class="subtitle">' + escapeHtml(f.address) + (f.locality ? ', ' + escapeHtml(f.locality) : '') + '</p>' +
                   (f.description ? '<p style="margin:12px 0 0;color:var(--text);">' + escapeHtml(f.description) + '</p>' : '') +
            '    </div>' +
            '    <span class="badge badge-green" style="font-size:0.9rem;padding:6px 12px;">' +
                   f.availableSlots + ' / ' + f.totalSlots + ' slots available' +
            '    </span>' +
            '  </div>' +
            '  <div class="grid-3" style="margin-top:24px;">' +
            '    <div class="card"><div class="stat-label">Total Slots</div><div class="stat-value">' + f.totalSlots + '</div></div>' +
            '    <div class="card"><div class="stat-label">EV Charging Slots</div><div class="stat-value">' + f.evSlots + '</div></div>' +
            '    <div class="card"><div class="stat-label">Accessible Slots</div><div class="stat-value">' + f.accessibleSlots + '</div></div>' +
            '  </div>' +
            '</section>' +
            '<section class="card">' +
            '  <h2 style="margin-top:0;font-size:1.2rem;">3D Parking Explorer</h2>' +
               (buildings.length === 0
                   ? '<div class="empty-state">No buildings or floors are configured for this facility yet.</div>'
                   : '<p class="subtitle" style="margin-bottom:16px;">Select a building and floor to inspect individual slots in 3D.</p>' +
                     '<div class="search-bar" style="margin-top:0;">' +
                     '  <select id="building-select" class="select">' + buildingOptions + '</select>' +
                     '  <select id="floor-select" class="select"></select>' +
                     '  <a id="launch-3d-btn" href="#" class="btn btn-primary">Launch 3D Explorer</a>' +
                     '</div>') +
            '</section>';

        if (buildings.length > 0) {
            const buildingSelect = document.getElementById("building-select");
            const floorSelect = document.getElementById("floor-select");
            const launchBtn = document.getElementById("launch-3d-btn");

            function updateFloors() {
                const b = buildings[Number(buildingSelect.value)] || buildings[0];
                const floors = b.floors || [];
                floorSelect.innerHTML = floors.map(function (fl) {
                    return '<option value="' + escapeHtml(fl.id) + '">Floor ' + fl.floorNumber + ' — ' + escapeHtml(fl.name) + '</option>';
                }).join("");
                updateLaunchLink();
            }

            function updateLaunchLink() {
                const floorId = floorSelect.value;
                if (floorId) {
                    launchBtn.href = "explorer-3d.html?facilityId=" + encodeURIComponent(f.id) + "&floorId=" + encodeURIComponent(floorId);
                    launchBtn.style.pointerEvents = "auto";
                    launchBtn.style.opacity = "1";
                } else {
                    launchBtn.href = "#";
                    launchBtn.style.pointerEvents = "none";
                    launchBtn.style.opacity = "0.55";
                }
            }

            buildingSelect.addEventListener("change", updateFloors);
            floorSelect.addEventListener("change", updateLaunchLink);
            updateFloors();
        }
    }

    function renderError(message) {
        document.getElementById("facility-content").innerHTML =
            '<div class="error-state">' + escapeHtml(message) + '</div>';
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
