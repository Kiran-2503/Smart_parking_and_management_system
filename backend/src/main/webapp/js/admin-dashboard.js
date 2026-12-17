(function () {
    "use strict";

    let authState = null;
    let allFacilities = [];
    let activeStatus = "PENDING";

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[AdminDashboard] Session check failed:", err);
            document.getElementById("admin-facilities-list").innerHTML =
                '<div class="error-state">' + escapeHtml(err.message || "Unable to verify session.") + '</div>';
            return;
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const role = (authState.profile.role || "").toLowerCase();
        if (role !== "admin") {
            document.getElementById("admin-facilities-list").innerHTML =
                '<div class="error-state">Administrator access required.</div>';
            return;
        }

        document.getElementById("admin-welcome").textContent = "Welcome, " + authState.profile.fullName;
        document.getElementById("admin-badge").textContent = "ADMIN";

        document.getElementById("logout-btn").addEventListener("click", async function () {
            try {
                await authState.client.auth.signOut();
            } catch (err) {
                console.error("[AdminDashboard] Sign out error:", err);
            }
            window.location.href = "login.html";
        });

        document.querySelectorAll(".admin-tab-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                activeStatus = btn.getAttribute("data-status");
                document.querySelectorAll(".admin-tab-btn").forEach(function (b) {
                    b.className = b === btn ? "btn btn-primary admin-tab-btn" : "btn btn-outline admin-tab-btn";
                });
                renderFacilities();
            });
        });

        await Promise.all([loadFacilities(), loadAdminReviews()]);
    });

    async function loadFacilities() {
        const listEl = document.getElementById("admin-facilities-list");
        try {
            const data = await window.SmartParkApi.listAdminFacilities(authState.session.access_token);
            allFacilities = data.items || [];
            updateCounts();
            renderFacilities();
        } catch (err) {
            console.error("[AdminDashboard] Failed to load facilities:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load facilities.</div>';
        }
    }

    function updateCounts() {
        const counts = { PENDING: 0, APPROVED: 0, REJECTED: 0, CHANGES_REQUESTED: 0, SUSPENDED: 0 };
        allFacilities.forEach(function (f) {
            if (counts[f.approvalStatus] !== undefined) {
                counts[f.approvalStatus]++;
            }
        });
        Object.keys(counts).forEach(function (key) {
            const el = document.getElementById("cnt-" + key);
            if (el) el.textContent = String(counts[key]);
        });
    }

    function renderFacilities() {
        const listEl = document.getElementById("admin-facilities-list");
        const filtered = allFacilities.filter(function (f) {
            return f.approvalStatus === activeStatus;
        });

        if (filtered.length === 0) {
            listEl.innerHTML = '<div class="empty-state">No facilities with status ' + escapeHtml(activeStatus) + '.</div>';
            return;
        }

        listEl.innerHTML = filtered.map(function (f) {
            const submitted = f.createdAt ? new Date(f.createdAt).toLocaleDateString() : "N/A";
            return (
                '<article class="facility-card">' +
                '  <div class="facility-card-header">' +
                '    <div>' +
                '      <h3>' + escapeHtml(f.name) + '</h3>' +
                '      <p class="subtitle" style="font-size:0.9rem;">' + escapeHtml(f.address) +
                         (f.locality ? ', ' + escapeHtml(f.locality) : '') + '</p>' +
                '      <p class="subtitle" style="font-size:0.84rem;margin-top:4px;">' +
                '        Owner: <strong>' + escapeHtml(f.ownerName) + '</strong>' +
                         (f.ownerPhone ? ' (' + escapeHtml(f.ownerPhone) + ')' : '') +
                '        · Submitted: ' + escapeHtml(submitted) +
                '      </p>' +
                '    </div>' +
                '    <span class="badge">' + escapeHtml(f.approvalStatus) + '</span>' +
                '  </div>' +
                '  <div style="margin-top:14px;display:flex;gap:8px;flex-wrap:wrap;">' +
                     (f.approvalStatus !== "APPROVED"
                         ? '<button type="button" class="btn btn-primary action-btn" data-id="' + escapeHtml(f.id) + '" data-action="approve">Approve</button>'
                         : '') +
                     (f.approvalStatus !== "REJECTED"
                         ? '<button type="button" class="btn btn-outline action-btn" data-id="' + escapeHtml(f.id) + '" data-action="reject" style="color:var(--red);">Reject</button>'
                         : '') +
                     (f.approvalStatus !== "CHANGES_REQUESTED"
                         ? '<button type="button" class="btn btn-outline action-btn" data-id="' + escapeHtml(f.id) + '" data-action="request-changes">Request Changes</button>'
                         : '') +
                     (f.approvalStatus !== "SUSPENDED"
                         ? '<button type="button" class="btn btn-outline action-btn" data-id="' + escapeHtml(f.id) + '" data-action="suspend">Suspend</button>'
                         : '') +
                '  </div>' +
                '</article>'
            );
        }).join("");

        listEl.querySelectorAll(".action-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const id = btn.getAttribute("data-id");
                const action = btn.getAttribute("data-action");
                let reason = null;
                if (action !== "approve") {
                    reason = window.prompt("Enter reason/explanation for " + action + ":");
                    if (!reason || !reason.trim()) {
                        return;
                    }
                }
                btn.disabled = true;
                try {
                    await window.SmartParkApi.adminFacilityAction(authState.session.access_token, id, action, reason);
                    await Promise.all([loadFacilities(), loadAdminReviews()]);
                } catch (err) {
                    alert(err.message || "Action failed.");
                    btn.disabled = false;
                }
            });
        });
    }

    async function loadAdminReviews() {
        const listEl = document.getElementById("admin-reviews-list");
        if (!listEl) return;
        try {
            const data = await window.SmartParkApi.listAdminReviews(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                listEl.innerHTML = '<div class="empty-state">No customer reviews submitted on the platform yet.</div>';
                return;
            }
            listEl.innerHTML = items.map(function (r) {
                const isHidden = Boolean(r.isHidden || r.hidden);
                return (
                    '<article class="facility-card">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <h3>' + escapeHtml(r.facilityName || "Facility") + '</h3>' +
                    '      <p class="subtitle" style="font-size:0.86rem;">By ' + escapeHtml(r.customerName || "Customer") + ' · ' + escapeHtml(String(r.rating)) + ' / 5 ★</p>' +
                    '    </div>' +
                    '    <span class="badge">' + (isHidden ? "HIDDEN" : "VISIBLE") + '</span>' +
                    '  </div>' +
                    '  <p style="margin:8px 0 10px;">' + escapeHtml(r.comment || "") + '</p>' +
                    '  <div style="display:flex;gap:8px;flex-wrap:wrap;">' +
                         (isHidden
                             ? '<button type="button" class="btn btn-primary mod-review-btn" data-id="' + escapeHtml(r.id) + '" data-action="restore">Restore Review</button>'
                             : '<button type="button" class="btn btn-outline mod-review-btn" data-id="' + escapeHtml(r.id) + '" data-action="hide" style="color:var(--red);">Hide Review</button>') +
                    '  </div>' +
                    '</article>'
                );
            }).join("");

            listEl.querySelectorAll(".mod-review-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const id = btn.getAttribute("data-id");
                    const action = btn.getAttribute("data-action");
                    let reason = null;
                    if (action === "hide") {
                        reason = window.prompt("Enter moderation reason for hiding this review:");
                        if (!reason || !reason.trim()) return;
                    }
                    btn.disabled = true;
                    try {
                        await window.SmartParkApi.moderateAdminReview(authState.session.access_token, id, action, reason);
                        await loadAdminReviews();
                    } catch (err) {
                        alert(err.message || "Moderation failed.");
                        btn.disabled = false;
                    }
                });
            });
        } catch (err) {
            console.error("[AdminDashboard] Reviews load failed:", err);
            listEl.innerHTML = '<div class="error-state">Unable to load platform reviews.</div>';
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
