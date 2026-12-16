(function () {
    "use strict";

    const PAGE_SIZE = 10;
    let currentPage = 1;
    let userLat = null;
    let userLng = null;
    let map = null;
    let markersLayer = null;

    document.addEventListener("DOMContentLoaded", function () {
        if (window.lucide) lucide.createIcons();

        initMap();
        readInitialParams();
        bindEvents();
        loadFacilities();
    });

    function initMap() {
        map = L.map("discover-map").setView([12.9716, 77.5946], 12);
        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: "&copy; OpenStreetMap contributors"
        }).addTo(map);
        markersLayer = L.layerGroup().addTo(map);
    }

    function readInitialParams() {
        const params = new URLSearchParams(window.location.search);
        const q = params.get("q");
        if (q) {
            document.getElementById("search-query").value = q;
        }
        if (params.get("nearby") === "1") {
            requestGeolocation();
        }
    }

    function bindEvents() {
        document.getElementById("discover-search-form").addEventListener("submit", function (e) {
            e.preventDefault();
            currentPage = 1;
            loadFacilities();
        });

        document.getElementById("use-location-btn").addEventListener("click", function () {
            requestGeolocation();
        });

        ["filter-available", "filter-ev", "filter-accessible", "filter-radius"].forEach(function (id) {
            document.getElementById(id).addEventListener("change", function () {
                currentPage = 1;
                loadFacilities();
            });
        });

        document.getElementById("prev-page-btn").addEventListener("click", function () {
            if (currentPage > 1) {
                currentPage--;
                loadFacilities();
            }
        });

        document.getElementById("next-page-btn").addEventListener("click", function () {
            currentPage++;
            loadFacilities();
        });
    }

    function requestGeolocation() {
        const statusEl = document.getElementById("location-status");
        if (!navigator.geolocation) {
            statusEl.textContent = "Geolocation is not supported by your browser. Use manual search.";
            return;
        }
        statusEl.textContent = "Requesting location...";
        navigator.geolocation.getCurrentPosition(
            function (pos) {
                userLat = pos.coords.latitude;
                userLng = pos.coords.longitude;
                statusEl.textContent = "Location active.";
                map.setView([userLat, userLng], 13);
                currentPage = 1;
                loadFacilities();
            },
            function () {
                userLat = null;
                userLng = null;
                statusEl.textContent = "Location permission denied. Showing manual search results.";
            },
            { timeout: 8000 }
        );
    }

    async function loadFacilities() {
        const resultsEl = document.getElementById("facility-results");
        resultsEl.innerHTML = '<div class="loading-state">Loading parking facilities...</div>';

        const radiusVal = document.getElementById("filter-radius").value;
        const params = {
            q: document.getElementById("search-query").value.trim(),
            lat: userLat,
            lng: userLng,
            radiusKm: userLat != null && radiusVal ? Number(radiusVal) : null,
            availableOnly: document.getElementById("filter-available").checked,
            evOnly: document.getElementById("filter-ev").checked,
            accessibleOnly: document.getElementById("filter-accessible").checked,
            page: currentPage,
            pageSize: PAGE_SIZE
        };

        try {
            const data = await window.SmartParkApi.searchFacilities(params);
            const items = data.items || [];
            renderList(items);
            renderMapMarkers(items);
            updatePagination(items.length);
        } catch (err) {
            console.error("[SmartPark] Failed to load facilities:", err);
            resultsEl.innerHTML = '<div class="error-state">Unable to load parking facilities. Please try again.</div>';
        }
    }

    function renderList(items) {
        const resultsEl = document.getElementById("facility-results");
        if (items.length === 0) {
            resultsEl.innerHTML =
                '<div class="empty-state">No approved parking facilities match your search criteria.</div>';
            return;
        }

        resultsEl.innerHTML = items.map(function (f) {
            const distanceBadge = f.distanceKm != null
                ? '<span class="badge">' + f.distanceKm.toFixed(2) + ' km away</span>'
                : "";
            const evBadge = f.evSlots > 0
                ? '<span class="badge">' + f.evSlots + ' EV</span>'
                : "";
            const accBadge = f.accessibleSlots > 0
                ? '<span class="badge">' + f.accessibleSlots + ' Accessible</span>'
                : "";

            return (
                '<article class="facility-card">' +
                '  <div class="facility-card-header">' +
                '    <div>' +
                '      <h3>' + escapeHtml(f.name) + '</h3>' +
                '      <p class="subtitle" style="font-size:0.9rem;">' + escapeHtml(f.address) +
                         (f.locality ? ', ' + escapeHtml(f.locality) : '') + '</p>' +
                '    </div>' +
                '    <span class="badge badge-green">' + f.availableSlots + ' / ' + f.totalSlots + ' available</span>' +
                '  </div>' +
                '  <div class="facility-meta">' +
                     distanceBadge + evBadge + accBadge +
                '    <span class="badge">' + (f.is24Hours ? 'Open 24h' : 'Scheduled hours') + '</span>' +
                '  </div>' +
                '  <div style="margin-top:14px;">' +
                '    <a class="btn btn-primary" href="facility.html?id=' + encodeURIComponent(f.id) + '">View Facility &amp; Floors</a>' +
                '  </div>' +
                '</article>'
            );
        }).join("");
    }

    function renderMapMarkers(items) {
        markersLayer.clearLayers();
        const coords = [];
        items.forEach(function (f) {
            if (f.latitude != null && f.longitude != null) {
                const latLng = [Number(f.latitude), Number(f.longitude)];
                coords.push(latLng);
                L.marker(latLng)
                    .bindPopup(
                        '<strong>' + escapeHtml(f.name) + '</strong><br>' +
                        f.availableSlots + ' / ' + f.totalSlots + ' slots available<br>' +
                        '<a href="facility.html?id=' + encodeURIComponent(f.id) + '">View Details</a>'
                    )
                    .addTo(markersLayer);
            }
        });
        if (coords.length > 0 && userLat == null) {
            map.fitBounds(coords, { padding: [32, 32], maxZoom: 15 });
        }
    }

    function updatePagination(count) {
        document.getElementById("page-indicator").textContent = "Page " + currentPage;
        document.getElementById("prev-page-btn").disabled = currentPage <= 1;
        document.getElementById("next-page-btn").disabled = count < PAGE_SIZE;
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
