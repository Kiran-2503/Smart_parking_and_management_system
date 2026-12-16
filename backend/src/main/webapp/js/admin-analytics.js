(function () {
    "use strict";

    let authState = null;
    const charts = {};

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[AdminAnalytics] Session check failed:", err);
        }

        if (!authState || (authState.profile.role || "").toLowerCase() !== "admin") {
            window.location.href = "login.html";
            return;
        }

        applyPreset(30);
        document.getElementById("adm-preset").addEventListener("change", function () {
            if (this.value === "today") applyPreset(0);
            else if (this.value !== "custom") applyPreset(Number(this.value));
        });
        document.getElementById("adm-apply-btn").addEventListener("click", loadAll);
        document.getElementById("user-search-btn").addEventListener("click", loadUsers);
        document.getElementById("export-csv-btn").addEventListener("click", exportCsv);

        await loadAll();
    });

    function applyPreset(daysBack) {
        const end = new Date();
        const start = new Date();
        start.setDate(end.getDate() - daysBack);
        document.getElementById("adm-start").value = start.toISOString().slice(0, 10);
        document.getElementById("adm-end").value = end.toISOString().slice(0, 10);
    }

    async function loadAll() {
        await Promise.all([loadAnalytics(), loadHealth(), loadUsers(), loadAuditLogs()]);
    }

    async function loadAnalytics() {
        const params = {
            startDate: document.getElementById("adm-start").value,
            endDate: document.getElementById("adm-end").value
        };
        try {
            const d = await window.SmartParkApi.getAdminAnalytics(authState.session.access_token, params);
            document.getElementById("kpi-users").textContent =
                d.totalUsers + " (" + d.customerCount + "C / " + d.ownerCount + "O / " + d.adminCount + "A)";
            document.getElementById("kpi-facilities").textContent =
                d.totalFacilities + " (" + d.approvedFacilities + " / " + d.pendingFacilities + ")";
            document.getElementById("kpi-slots").textContent =
                d.totalSlots + " (" + d.availableSlots + " free)";
            document.getElementById("kpi-res").textContent =
                d.totalReservations + " (" + d.activeSessions + " active)";
            document.getElementById("kpi-pay").textContent =
                "INR " + Number(d.totalPaymentVolume).toFixed(2) + " (" + d.paidTransactions + " tx)";

            renderChart("adm-chart-res", "bar", "Reservations", d.reservationTrends, "#2e3440");
            renderChart("adm-chart-rev", "line", "Revenue (INR)", d.revenueTrends, "#1b6b4a");
        } catch (err) {
            console.error("[AdminAnalytics] Load failed:", err);
        }
    }

    async function loadHealth() {
        try {
            const [app, db] = await Promise.all([
                window.SmartParkApi.getJson("/api/health"),
                window.SmartParkApi.getJson("/api/health/database").catch(() => ({ status: "DOWN" }))
            ]);
            document.getElementById("kpi-health").textContent = "API: " + app.status + " · DB: " + db.status;
        } catch (err) {
            document.getElementById("kpi-health").textContent = "API: DOWN";
        }
    }

    async function loadUsers() {
        const el = document.getElementById("users-table");
        try {
            const q = document.getElementById("user-search-input").value.trim();
            const data = await window.SmartParkApi.listAdminUsers(authState.session.access_token, q);
            const items = data.items || [];
            if (items.length === 0) {
                el.innerHTML = '<div class="empty-state">No users found.</div>';
                return;
            }
            el.innerHTML =
                '<table style="width:100%;border-collapse:collapse;font-size:0.9rem;">' +
                '<thead><tr style="text-align:left;border-bottom:1px solid var(--border);">' +
                '<th style="padding:8px;">Name</th><th style="padding:8px;">Role</th><th style="padding:8px;">Joined</th>' +
                '</tr></thead><tbody>' +
                items.map(function (u) {
                    return '<tr style="border-bottom:1px solid var(--border);">' +
                        '<td style="padding:8px;">' + escapeHtml(u.fullName) + '</td>' +
                        '<td style="padding:8px;"><span class="badge">' + escapeHtml(u.role) + '</span></td>' +
                        '<td style="padding:8px;">' + new Date(u.createdAt).toLocaleDateString() + '</td>' +
                        '</tr>';
                }).join("") +
                '</tbody></table>';
        } catch (err) {
            el.innerHTML = '<div class="error-state">Unable to load users.</div>';
        }
    }

    async function loadAuditLogs() {
        const el = document.getElementById("audit-logs-table");
        try {
            const data = await window.SmartParkApi.listAdminAuditLogs(authState.session.access_token);
            const items = data.items || [];
            if (items.length === 0) {
                el.innerHTML = '<div class="empty-state">No audit log entries recorded yet.</div>';
                return;
            }
            el.innerHTML = items.map(function (l) {
                return '<div style="padding:8px 0;border-bottom:1px solid var(--border);font-size:0.88rem;">' +
                    '<strong>' + escapeHtml(l.adminName) + '</strong> · ' + escapeHtml(l.action) +
                    ' (' + escapeHtml(l.targetType) + ') · ' + new Date(l.createdAt).toLocaleString() +
                    '</div>';
            }).join("");
        } catch (err) {
            el.innerHTML = '<div class="empty-state">Audit log unavailable.</div>';
        }
    }

    function renderChart(canvasId, type, label, series, color) {
        if (charts[canvasId]) charts[canvasId].destroy();
        const ctx = document.getElementById(canvasId).getContext("2d");
        charts[canvasId] = new window.Chart(ctx, {
            type: type,
            data: {
                labels: (series || []).map(function (i) { return i.label; }),
                datasets: [{ label: label, data: (series || []).map(function (i) { return Number(i.value); }), backgroundColor: color, borderColor: color }]
            },
            options: { responsive: true }
        });
    }

    async function exportCsv() {
        const qs = new URLSearchParams({
            startDate: document.getElementById("adm-start").value,
            endDate: document.getElementById("adm-end").value
        });
        const res = await fetch(window.SmartParkApi.getBasePath() + "/api/admin/analytics/export?" + qs.toString(), {
            headers: { "Authorization": "Bearer " + authState.session.access_token }
        });
        if (!res.ok) return;
        const blob = await res.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "smartpark-platform-report.csv";
        a.click();
        URL.revokeObjectURL(url);
    }

    function escapeHtml(str) {
        if (str == null) return "";
        return String(str).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
    }
})();
