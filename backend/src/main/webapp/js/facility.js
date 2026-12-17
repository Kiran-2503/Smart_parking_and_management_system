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
            '<section class="hero-card sp-hero-dark">' +
            '  <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:16px;flex-wrap:wrap;">' +
            '    <div>' +
            '      <div class="sp-eyebrow">Approved Parking Facility</div>' +
            '      <h1 class="sp-display-title">' + escapeHtml(f.name) + '</h1>' +
            '      <p class="subtitle">' + escapeHtml(f.address) + (f.locality ? ', ' + escapeHtml(f.locality) : '') + '</p>' +
                   (f.description ? '<p style="margin:12px 0 0;">' + escapeHtml(f.description) + '</p>' : '') +
            '    </div>' +
            '    <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;">' +
            '      <span class="badge badge-green" style="font-size:0.9rem;padding:6px 12px;">' +
                     f.availableSlots + ' / ' + f.totalSlots + ' slots available' +
            '      </span>' +
            '      <button id="fav-toggle-btn" type="button" class="btn btn-outline" style="display:none;">Save Facility</button>' +
            '    </div>' +
            '  </div>' +
            '  <div class="grid-3" style="margin-top:24px;">' +
            '    <div class="card"><div class="stat-label">Total Slots</div><div class="stat-value">' + f.totalSlots + '</div></div>' +
            '    <div class="card"><div class="stat-label">EV Charging Slots</div><div class="stat-value">' + f.evSlots + '</div></div>' +
            '    <div class="card"><div class="stat-label">Accessible Slots</div><div class="stat-value">' + f.accessibleSlots + '</div></div>' +
            '  </div>' +
            '</section>' +
            '<section class="card nl-tile-secondary" style="margin-bottom:24px;">' +
            '  <h2 style="margin-top:0;font-size:1.25rem;">3D Parking Explorer</h2>' +
               (buildings.length === 0
                   ? '<div class="empty-state">No buildings or floors are configured for this facility yet.</div>'
                   : '<p class="subtitle" style="margin-bottom:16px;">Select a building and floor to inspect individual slots in 3D.</p>' +
                     '<div class="search-bar" style="margin-top:0;">' +
                     '  <select id="building-select" class="select">' + buildingOptions + '</select>' +
                     '  <select id="floor-select" class="select"></select>' +
                     '  <a id="launch-3d-btn" href="#" class="btn btn-primary">Launch 3D Explorer</a>' +
                     '</div>') +
            '</section>' +
            '<section class="card" id="facility-reviews-section">' +
            '  <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;margin-bottom:16px;">' +
            '    <div>' +
            '      <h2 style="margin:0;font-size:1.25rem;">Reviews &amp; Ratings</h2>' +
            '      <p id="reviews-summary" class="subtitle" style="font-size:0.88rem;margin-top:4px;">Loading reviews...</p>' +
            '    </div>' +
            '  </div>' +
            '  <form id="review-form" class="filters-bar" style="display:none;margin-top:0;">' +
            '    <select id="review-rating" class="select" aria-label="Rating">' +
            '      <option value="5">5 Stars</option>' +
            '      <option value="4">4 Stars</option>' +
            '      <option value="3">3 Stars</option>' +
            '      <option value="2">2 Stars</option>' +
            '      <option value="1">1 Star</option>' +
            '    </select>' +
            '    <input id="review-comment" class="input" type="text" placeholder="Share your parking experience (requires a completed reservation)..." required>' +
            '    <button type="submit" class="btn btn-primary">Post Review</button>' +
            '    <span id="review-feedback" class="subtitle" style="font-size:0.85rem;"></span>' +
            '  </form>' +
            '  <div id="reviews-list" class="facility-list"><div class="loading-state">Loading reviews...</div></div>' +
            '</section>';

        setupFavouriteAndReviews(f.id);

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

    async function setupFavouriteAndReviews(facilityId) {
        let authState = null;
        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (e) {
            authState = null;
        }

        const favBtn = document.getElementById("fav-toggle-btn");
        if (authState && favBtn) {
            favBtn.style.display = "inline-flex";
            let isSaved = false;
            try {
                const favData = await window.SmartParkApi.listFavourites(authState.session.access_token);
                isSaved = (favData.items || []).some(function (item) {
                    return (item.id || item.facilityId) === facilityId;
                });
            } catch (e) {
                isSaved = false;
            }
            const syncFavLabel = function () {
                favBtn.textContent = isSaved ? "Saved ✓" : "Save Facility";
                favBtn.className = isSaved ? "btn btn-accent" : "btn btn-outline";
            };
            syncFavLabel();
            favBtn.addEventListener("click", async function () {
                favBtn.disabled = true;
                try {
                    if (isSaved) {
                        await window.SmartParkApi.removeFavourite(authState.session.access_token, facilityId);
                        isSaved = false;
                    } else {
                        await window.SmartParkApi.addFavourite(authState.session.access_token, facilityId);
                        isSaved = true;
                    }
                    syncFavLabel();
                } catch (err) {
                    console.error("[Facility] Favourite toggle failed:", err);
                } finally {
                    favBtn.disabled = false;
                }
            });

            const reviewForm = document.getElementById("review-form");
            if (reviewForm) {
                reviewForm.style.display = "flex";
                reviewForm.addEventListener("submit", async function (e) {
                    e.preventDefault();
                    const feedback = document.getElementById("review-feedback");
                    try {
                        await window.SmartParkApi.createReview(authState.session.access_token, {
                            facilityId: facilityId,
                            rating: Number(document.getElementById("review-rating").value),
                            comment: document.getElementById("review-comment").value.trim()
                        });
                        feedback.textContent = "Review submitted!";
                        feedback.style.color = "var(--accent)";
                        document.getElementById("review-comment").value = "";
                        loadFacilityReviews(facilityId);
                    } catch (err) {
                        feedback.textContent = err.message || "Unable to submit review.";
                        feedback.style.color = "var(--red)";
                    }
                });
            }
        }

        loadFacilityReviews(facilityId);
    }

    async function loadFacilityReviews(facilityId) {
        const listEl = document.getElementById("reviews-list");
        const summaryEl = document.getElementById("reviews-summary");
        if (!listEl || !summaryEl) return;
        try {
            const data = await window.SmartParkApi.getFacilityReviews(facilityId);
            const items = data.items || [];
            const avg = data.averageRating != null ? Number(data.averageRating).toFixed(1) : "0.0";
            summaryEl.textContent = items.length === 0
                ? "No reviews yet."
                : "Average Rating: " + avg + " / 5 (" + items.length + " reviews)";

            if (items.length === 0) {
                listEl.innerHTML = '<div class="empty-state">Be the first customer to review this facility after completing a reservation.</div>';
                return;
            }
            listEl.innerHTML = items.map(function (r) {
                return (
                    '<div class="facility-card" style="padding:14px 16px;">' +
                    '  <div class="facility-card-header">' +
                    '    <strong>' + escapeHtml(r.customerName || "Verified Driver") + '</strong>' +
                    '    <span class="badge badge-green">' + escapeHtml(String(r.rating)) + ' / 5 ★</span>' +
                    '  </div>' +
                    '  <p style="margin:6px 0 0;">' + escapeHtml(r.comment || "") + '</p>' +
                         (r.ownerReply
                             ? '<div style="margin-top:8px;padding:8px 10px;background:var(--surface-muted);border-left:3px solid var(--accent);font-size:0.86rem;"><strong>Owner Reply:</strong> ' + escapeHtml(r.ownerReply) + '</div>'
                             : '') +
                    '</div>'
                );
            }).join("");
        } catch (err) {
            summaryEl.textContent = "Reviews unavailable.";
            listEl.innerHTML = '<div class="error-state">Unable to load reviews.</div>';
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
