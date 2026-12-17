(function () {
    "use strict";

    let authState = null;
    let cachedReservations = [];

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[OwnerDashboard] Session check failed:", err);
            document.getElementById("owner-facilities-list").innerHTML =
                '<div class="error-state">' + escapeHtml(err.message || "Unable to verify session.") + '</div>';
            return;
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const role = (authState.profile.role || "").toLowerCase();
        if (role !== "owner" && role !== "admin") {
            document.getElementById("owner-facilities-list").innerHTML =
                '<div class="error-state">Owner access required. <a href="customer-dashboard.html" style="text-decoration:underline;">Go to Customer Dashboard</a></div>';
            return;
        }

        document.getElementById("owner-welcome").textContent = "Welcome, " + authState.profile.fullName;
        document.getElementById("owner-badge").textContent = role.toUpperCase();

        document.getElementById("logout-btn").addEventListener("click", async function () {
            try {
                await authState.client.auth.signOut();
            } catch (err) {
                console.error("[OwnerDashboard] Sign out error:", err);
            }
            window.location.href = "login.html";
        });

        await Promise.all([loadDashboard(), loadReservations(), loadOwnerReviews()]);

        const resFilter = document.getElementById("owner-res-filter");
        if (resFilter) {
            resFilter.addEventListener("change", function () {
                renderReservations(cachedReservations);
            });
        }

        const reviewFilter = document.getElementById("owner-review-filter");
        if (reviewFilter) {
            reviewFilter.addEventListener("change", function () {
                loadOwnerReviews(reviewFilter.value || null);
            });
        }
    });

    async function loadDashboard() {
        const listEl = document.getElementById("owner-facilities-list");
        try {
            const data = await window.SmartParkApi.getOwnerDashboard(authState.session.access_token);
            document.getElementById("stat-total").textContent = data.totalFacilities;
            document.getElementById("stat-approved").textContent = data.approvedCount;
            document.getElementById("stat-pending").textContent = data.pendingCount;
            document.getElementById("stat-rejected").textContent = data.rejectedCount;
            document.getElementById("stat-changes").textContent = data.changesRequestedCount;
            document.getElementById("stat-suspended").textContent = data.suspendedCount;

            renderFacilities(data.facilities || []);
        } catch (err) {
            console.error("[OwnerDashboard] Load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load your facilities. Please try again.</div>';
        }
    }

    function renderFacilities(items) {
        const listEl = document.getElementById("owner-facilities-list");
        if (items.length === 0) {
            listEl.innerHTML =
                '<div class="empty-state">' +
                '  <p style="margin:0 0 12px;">You have not registered any parking facilities yet.</p>' +
                '  <a href="owner-facility.html" class="btn btn-primary">Register Your First Facility</a>' +
                '</div>';
            return;
        }

        listEl.innerHTML = items.map(function (f) {
            const canResubmit = f.approvalStatus === "REJECTED" || f.approvalStatus === "CHANGES_REQUESTED";
            return (
                '<article class="facility-card">' +
                '  <div class="facility-card-header">' +
                '    <div>' +
                '      <h3>' + escapeHtml(f.name) + '</h3>' +
                '      <p class="subtitle" style="font-size:0.9rem;">' + escapeHtml(f.address) +
                         (f.locality ? ', ' + escapeHtml(f.locality) : '') + '</p>' +
                '    </div>' +
                '    <span class="badge">' + escapeHtml(f.approvalStatus) + '</span>' +
                '  </div>' +
                '  <div class="facility-meta">' +
                '    <span class="badge">' + f.buildingCount + ' buildings</span>' +
                '    <span class="badge">' + f.availableSlots + ' / ' + f.totalSlots + ' slots available</span>' +
                '    <span class="badge">' + (f.is24Hours ? 'Open 24h' : 'Scheduled hours') + '</span>' +
                '  </div>' +
                '  <div style="margin-top:14px;display:flex;gap:10px;flex-wrap:wrap;">' +
                '    <a class="btn btn-primary" href="owner-facility.html?id=' + encodeURIComponent(f.id) + '">Manage Facility &amp; Structure</a>' +
                     (canResubmit
                         ? '<button type="button" class="btn btn-outline resubmit-btn" data-id="' + escapeHtml(f.id) + '">Resubmit for Approval</button>'
                         : '') +
                '  </div>' +
                '</article>'
            );
        }).join("");

        listEl.querySelectorAll(".resubmit-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const id = btn.getAttribute("data-id");
                btn.disabled = true;
                try {
                    await window.SmartParkApi.resubmitOwnerFacility(authState.session.access_token, id);
                    await Promise.all([loadDashboard(), loadReservations(), loadOwnerReviews()]);

        const resFilter = document.getElementById("owner-res-filter");
        if (resFilter) {
            resFilter.addEventListener("change", function () {
                renderReservations(cachedReservations);
            });
        }

        const reviewFilter = document.getElementById("owner-review-filter");
        if (reviewFilter) {
            reviewFilter.addEventListener("change", function () {
                loadOwnerReviews(reviewFilter.value || null);
            });
        }
                } catch (err) {
                    alert(err.message || "Unable to resubmit facility.");
                    btn.disabled = false;
                }
            });
        });
    }

    async function loadReservations() {
        const listEl = document.getElementById("owner-reservations-list");
        if (!listEl) return;
        try {
            const data = await window.SmartParkApi.listOwnerReservations(authState.session.access_token);
            const items = Array.isArray(data)
                ? data
                : (data && Array.isArray(data.items)
                    ? data.items
                    : (data && Array.isArray(data.reservations) ? data.reservations : []));
            cachedReservations = items;
            renderReservations(items);
        } catch (err) {
            console.error("[OwnerDashboard] Reservations load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load reservations. Please try again.</div>';
        }
    }

    function renderReservations(items) {
        const listEl = document.getElementById("owner-reservations-list");
        if (!listEl) return;
        const filterVal = (document.getElementById("owner-res-filter") || {}).value || "ALL";
        const now = new Date();
        const filtered = items.filter(function (r) {
            if (filterVal === "ALL") return true;
            if (filterVal === "UPCOMING") {
                const start = r.startTime ? new Date(r.startTime) : null;
                return r.status === "CONFIRMED" && start && start.getTime() > now.getTime();
            }
            return r.status === filterVal;
        });

        if (filtered.length === 0) {
            listEl.innerHTML =
                '<div class="empty-state">' +
                '  <p style="margin:0;">No reservations match the selected filter.</p>' +
                '</div>';
            return;
        }

        listEl.innerHTML = filtered.map(function (r) {
            const start = r.startTime ? new Date(r.startTime) : null;
            const isUpcoming = r.status === "CONFIRMED" && start && start.getTime() > now.getTime();
            const vehicleParts = [];
            if (r.vehicleRegistration) vehicleParts.push(r.vehicleRegistration);
            if (r.vehicleType) vehicleParts.push(r.vehicleType);
            const vehicleText = vehicleParts.length > 0 ? vehicleParts.join(" · ") : "Vehicle not specified";

            const slotText = "Slot " + (r.slotNumber || "-") + (r.floorName ? " (" + r.floorName + ")" : "");
            const timeText = formatIstRange(r.startTime, r.endTime);

            return (
                '<article class="facility-card">' +
                '  <div class="facility-card-header">' +
                '    <div>' +
                '      <h3>' + escapeHtml(r.facilityName || "Parking Facility") + '</h3>' +
                '      <p class="subtitle" style="font-size:0.9rem;">' + escapeHtml(slotText) + ' · ' + escapeHtml(vehicleText) + '</p>' +
                '    </div>' +
                '    <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">' +
                     (isUpcoming
                         ? '<span class="badge" style="color:var(--accent);border-color:var(--accent);">UPCOMING</span>'
                         : '') +
                '      <span class="badge">' + escapeHtml(r.status || "UNKNOWN") + '</span>' +
                '    </div>' +
                '  </div>' +
                '  <div class="facility-meta">' +
                '    <span class="badge">' + escapeHtml(timeText) + '</span>' +
                     (r.bookingReference
                         ? '<span class="badge">Ref: ' + escapeHtml(r.bookingReference) + '</span>'
                         : '') +
                     (r.status === "CONFIRMED"
                         ? '<a class="btn btn-outline" style="padding:3px 10px;font-size:0.78rem;min-height:auto;" href="owner-scanner.html">Scan at Gate</a>'
                         : '') +
                '  </div>' +
                '</article>'
            );
        }).join("");
    }

    function formatIstRange(startIso, endIso) {
        if (!startIso) return "Time not available";
        const opts = {
            timeZone: "Asia/Kolkata",
            day: "numeric",
            month: "short",
            year: "numeric",
            hour: "numeric",
            minute: "2-digit",
            hour12: true
        };
        const timeOpts = {
            timeZone: "Asia/Kolkata",
            hour: "numeric",
            minute: "2-digit",
            hour12: true
        };
        const startDate = new Date(startIso);
        const startStr = startDate.toLocaleString("en-IN", opts);
        if (!endIso) return startStr + " IST";
        const endDate = new Date(endIso);
        const endStr = endDate.toLocaleTimeString("en-IN", timeOpts);
        return startStr + " – " + endStr + " IST";
    }

    async function loadOwnerReviews(rating) {
        const listEl = document.getElementById("owner-reviews-list");
        if (!listEl) return;
        try {
            const data = await window.SmartParkApi.listOwnerReviews(authState.session.access_token, rating);
            const items = data.items || [];
            if (items.length === 0) {
                listEl.innerHTML = '<div class="empty-state">No customer reviews for your facilities yet.</div>';
                return;
            }
            listEl.innerHTML = items.map(function (r) {
                return (
                    '<article class="facility-card">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <h3>' + escapeHtml(r.facilityName || "Facility") + '</h3>' +
                    '      <p class="subtitle" style="font-size:0.85rem;">By ' + escapeHtml(r.customerName || "Customer") + '</p>' +
                    '    </div>' +
                    '    <span class="badge badge-green">' + escapeHtml(String(r.rating)) + ' / 5 ★</span>' +
                    '  </div>' +
                    '  <p style="margin:8px 0 10px;">' + escapeHtml(r.comment || "") + '</p>' +
                         (r.ownerReply
                             ? '<div style="padding:8px 12px;background:var(--surface-muted);border-left:3px solid var(--accent);font-size:0.86rem;"><strong>Your Reply:</strong> ' + escapeHtml(r.ownerReply) + '</div>'
                             : '<div class="search-bar" style="margin-top:8px;">' +
                               '  <input type="text" class="input owner-reply-input" data-id="' + escapeHtml(r.id) + '" placeholder="Write an owner reply...">' +
                               '  <button type="button" class="btn btn-outline owner-reply-btn" data-id="' + escapeHtml(r.id) + '">Reply</button>' +
                               '</div>') +
                    '</article>'
                );
            }).join("");

            listEl.querySelectorAll(".owner-reply-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const id = btn.getAttribute("data-id");
                    const input = listEl.querySelector('.owner-reply-input[data-id="' + id + '"]');
                    const reply = input ? input.value.trim() : "";
                    if (!reply) return;
                    btn.disabled = true;
                    try {
                        await window.SmartParkApi.replyToReview(authState.session.access_token, id, reply);
                        await loadOwnerReviews(document.getElementById("owner-review-filter").value || null);
                    } catch (err) {
                        alert(err.message || "Unable to post reply.");
                        btn.disabled = false;
                    }
                });
            });
        } catch (err) {
            console.error("[OwnerDashboard] Reviews load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load customer reviews.</div>';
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
