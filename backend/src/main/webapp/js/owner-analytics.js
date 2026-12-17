(function () {
    "use strict";

    let authState = null;
    const charts = {};

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Analytics] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        applyPresetDates(30);
        await loadFacilityDropdown();

        document.getElementById("ana-preset").addEventListener("change", function () {
            const val = this.value;
            if (val === "today") applyPresetDates(0);
            else if (val !== "custom") applyPresetDates(Number(val));
        });

        document.getElementById("ana-apply-btn").addEventListener("click", loadAnalytics);
        document.getElementById("export-csv-btn").addEventListener("click", exportCsv);

        await loadAnalytics();
    });

    function applyPresetDates(daysBack) {
        const end = new Date();
        const start = new Date();
        start.setDate(end.getDate() - daysBack);
        document.getElementById("ana-start").value = start.toISOString().slice(0, 10);
        document.getElementById("ana-end").value = end.toISOString().slice(0, 10);
    }

    async function loadFacilityDropdown() {
        try {
            const dash = await window.SmartParkApi.getOwnerDashboard(authState.session.access_token);
            const sel = document.getElementById("ana-facility");
            (dash.facilities || []).forEach(function (f) {
                const opt = document.createElement("option");
                opt.value = f.id;
                opt.textContent = f.name;
                sel.appendChild(opt);
            });
        } catch (err) {
            console.error("[Analytics] Failed to load facilities:", err);
        }
    }

    async function loadAnalytics() {
        const params = {
            facilityId: document.getElementById("ana-facility").value || null,
            startDate: document.getElementById("ana-start").value,
            endDate: document.getElementById("ana-end").value
        };
        try {
            const d = await window.SmartParkApi.getOwnerAnalytics(authState.session.access_token, params);
            document.getElementById("kpi-total-rev").textContent = "INR " + Number(d.totalRevenue).toFixed(2);
            document.getElementById("kpi-today-rev").textContent = "INR " + Number(d.todayRevenue).toFixed(2);
            document.getElementById("kpi-month-rev").textContent = "INR " + Number(d.monthlyRevenue).toFixed(2);
            document.getElementById("kpi-total-res").textContent = d.totalReservations + " (" + d.cancelledReservations + " cancelled)";
            document.getElementById("kpi-active-sess").textContent = d.activeSessions;
            document.getElementById("kpi-occupancy").textContent = d.occupancyRatePercent + "% (" + d.availableSlots + "/" + d.totalSlots + " free)";

            renderChart("chart-revenue", "line", "Revenue (INR)", d.dailyRevenue, "#0f6b5e");
            renderChart("chart-reservations", "bar", "Reservations", d.dailyReservations, "#c83e1b");
            renderChart("chart-peak-hours", "bar", "Entries", d.peakHours, "#e69f00");
            renderChart("chart-payment-methods", "doughnut", "Payments", d.paymentMethods, ["#0f6b5e", "#c83e1b", "#e69f00", "#1b1917"]);
            renderFacilityTable(d.facilityPerformance || []);
        } catch (err) {
            console.error("[Analytics] Load failed:", err);
        }
    }

    function renderChart(canvasId, type, label, series, color) {
        if (charts[canvasId]) {
            charts[canvasId].destroy();
        }
        const ctx = document.getElementById(canvasId).getContext("2d");
        charts[canvasId] = new window.Chart(ctx, {
            type: type,
            data: {
                labels: (series || []).map(function (i) { return i.label; }),
                datasets: [{
                    label: label,
                    data: (series || []).map(function (i) { return Number(i.value); }),
                    backgroundColor: color,
                    borderColor: typeof color === "string" ? color : "#0f6b5e",
                    tension: 0.25
                }]
            },
            options: { responsive: true }
        });
    }

    function renderFacilityTable(rows) {
        const el = document.getElementById("facility-perf-table");
        if (rows.length === 0) {
            el.innerHTML = '<div class="empty-state">No facility performance data for this period.</div>';
            return;
        }
        el.innerHTML =
            '<table style="width:100%;border-collapse:collapse;font-size:0.92rem;">' +
            '  <thead><tr style="text-align:left;border-bottom:1px solid var(--border);">' +
            '    <th style="padding:8px;">Facility</th><th style="padding:8px;">Total Slots</th>' +
            '    <th style="padding:8px;">Available</th><th style="padding:8px;">Reservations</th><th style="padding:8px;">Revenue (INR)</th>' +
            '  </tr></thead><tbody>' +
            rows.map(function (r) {
                return '<tr style="border-bottom:1px solid var(--border);">' +
                    '<td style="padding:8px;">' + escapeHtml(r.facilityName) + '</td>' +
                    '<td style="padding:8px;">' + r.totalSlots + '</td>' +
                    '<td style="padding:8px;">' + r.availableSlots + '</td>' +
                    '<td style="padding:8px;">' + r.reservationsCount + '</td>' +
                    '<td style="padding:8px;">' + Number(r.revenueInr).toFixed(2) + '</td>' +
                    '</tr>';
            }).join("") +
            '</tbody></table>';
    }

    async function exportCsv() {
        const qs = new URLSearchParams();
        const fId = document.getElementById("ana-facility").value;
        if (fId) qs.set("facilityId", fId);
        qs.set("startDate", document.getElementById("ana-start").value);
        qs.set("endDate", document.getElementById("ana-end").value);

        const res = await fetch(window.SmartParkApi.getBasePath() + "/api/owner/analytics/export?" + qs.toString(), {
            headers: { "Authorization": "Bearer " + authState.session.access_token }
        });
        if (!res.ok) {
            alert("Unable to export CSV.");
            return;
        }
        const blob = await res.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "smartpark-analytics.csv";
        a.click();
        URL.revokeObjectURL(url);
    }

    function escapeHtml(str) {
        if (str == null) return "";
        return String(str).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
    }
})();
