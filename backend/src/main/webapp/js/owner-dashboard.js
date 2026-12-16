(function () {
    "use strict";

    let authState = null;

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

        await loadDashboard();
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
                    await loadDashboard();
                } catch (err) {
                    alert(err.message || "Unable to resubmit facility.");
                    btn.disabled = false;
                }
            });
        });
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
