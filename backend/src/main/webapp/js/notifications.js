(function () {
    "use strict";

    let authState = null;

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[Notifications] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        document.getElementById("notif-category").addEventListener("change", loadNotifications);
        document.getElementById("mark-all-read-btn").addEventListener("click", async function () {
            await window.SmartParkApi.markAllNotificationsRead(authState.session.access_token);
            await loadNotifications();
        });

        await loadNotifications();
    });

    async function loadNotifications() {
        const listEl = document.getElementById("notifications-list");
        const category = document.getElementById("notif-category").value;
        try {
            const data = await window.SmartParkApi.listNotifications(authState.session.access_token, category);
            document.getElementById("unread-badge").textContent = data.unreadCount + " unread";

            const items = data.items || [];
            if (items.length === 0) {
                listEl.innerHTML = '<div class="empty-state">No notifications in this category.</div>';
                return;
            }

            listEl.innerHTML = items.map(function (n) {
                return (
                    '<article class="facility-card" style="' + (n.isRead ? 'opacity:0.78;' : 'border-left:4px solid var(--accent);') + '">' +
                    '  <div class="facility-card-header">' +
                    '    <div>' +
                    '      <span class="badge">' + escapeHtml(n.category) + '</span> ' +
                    '      <strong style="margin-left:6px;">' + escapeHtml(n.title) + '</strong>' +
                    '      <p class="subtitle" style="margin-top:6px;">' + escapeHtml(n.message) + '</p>' +
                    '    </div>' +
                    '    <div style="display:flex;gap:8px;flex-wrap:wrap;">' +
                           (n.targetUrl ? '<a class="btn btn-outline" href="' + escapeHtml(n.targetUrl) + '">Open</a>' : '') +
                           (!n.isRead ? '<button type="button" class="btn btn-outline read-btn" data-id="' + escapeHtml(n.id) + '">Mark Read</button>' : '') +
                    '      <button type="button" class="btn btn-outline del-btn" data-id="' + escapeHtml(n.id) + '" style="color:var(--red);">Delete</button>' +
                    '    </div>' +
                    '  </div>' +
                    '</article>'
                );
            }).join("");

            listEl.querySelectorAll(".read-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    await window.SmartParkApi.markNotificationRead(authState.session.access_token, btn.getAttribute("data-id"));
                    await loadNotifications();
                });
            });

            listEl.querySelectorAll(".del-btn").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    await window.SmartParkApi.deleteNotification(authState.session.access_token, btn.getAttribute("data-id"));
                    await loadNotifications();
                });
            });
        } catch (err) {
            listEl.innerHTML = '<div class="error-state">Unable to load notifications.</div>';
        }
    }

    function escapeHtml(str) {
        if (str == null) return "";
        return String(str).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
    }
})();
