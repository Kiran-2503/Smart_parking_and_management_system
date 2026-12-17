(function () {
    "use strict";

    function getBasePath() {
        const path = window.location.pathname;
        const idx = path.lastIndexOf("/");
        return idx > 0 ? path.substring(0, idx) : "";
    }

    async function requestJson(method, relativePath, accessToken, bodyObj) {
        const headers = {};
        if (accessToken) {
            headers["Authorization"] = "Bearer " + accessToken;
        }
        const options = { method: method, headers: headers };
        if (bodyObj !== undefined) {
            headers["Content-Type"] = "application/json";
            options.body = JSON.stringify(bodyObj);
        }
        const res = await fetch(getBasePath() + relativePath, options);
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            const err = new Error(data.error || ("Request failed with HTTP " + res.status));
            err.status = res.status;
            throw err;
        }
        return data;
    }

    async function getJson(relativePath, accessToken) {
        return requestJson("GET", relativePath, accessToken);
    }

    let cachedSupabaseClient = null;

    async function getSupabaseClient() {
        if (cachedSupabaseClient) {
            return cachedSupabaseClient;
        }
        if (!window.supabase || typeof window.supabase.createClient !== "function") {
            throw new Error("Supabase client library failed to load.");
        }
        const cfg = await getJson("/api/auth/config");
        if (!cfg.configured || !cfg.supabaseUrl || !cfg.supabaseAnonKey) {
            throw new Error("Authentication service is not configured.");
        }
        cachedSupabaseClient = window.supabase.createClient(cfg.supabaseUrl, cfg.supabaseAnonKey);
        return cachedSupabaseClient;
    }

    async function getCurrentSessionUser() {
        const client = await getSupabaseClient();
        const { data, error } = await client.auth.getSession();
        if (error || !data || !data.session || !data.session.access_token) {
            return null;
        }
        try {
            const profile = await getJson("/api/auth/me", data.session.access_token);
            return { client: client, session: data.session, profile: profile };
        } catch (err) {
            if (err.status === 401) {
                const refreshed = await client.auth.refreshSession();
                if (refreshed.data && refreshed.data.session && refreshed.data.session.access_token) {
                    const profile = await getJson("/api/auth/me", refreshed.data.session.access_token);
                    return { client: client, session: refreshed.data.session, profile: profile };
                }
                return null;
            }
            if (err.status === 403) {
                return null;
            }
            throw err;
        }
    }

    window.SmartParkApi = {
        getBasePath: getBasePath,
        getJson: getJson,
        getSupabaseClient: getSupabaseClient,
        getCurrentSessionUser: getCurrentSessionUser,

        searchFacilities(params) {
            const qs = new URLSearchParams();
            if (params.q) qs.set("q", params.q);
            if (params.lat != null && params.lng != null) {
                qs.set("lat", String(params.lat));
                qs.set("lng", String(params.lng));
            }
            if (params.radiusKm != null) qs.set("radiusKm", String(params.radiusKm));
            if (params.evOnly) qs.set("evOnly", "true");
            if (params.accessibleOnly) qs.set("accessibleOnly", "true");
            if (params.availableOnly) qs.set("availableOnly", "true");
            if (params.page) qs.set("page", String(params.page));
            if (params.pageSize) qs.set("pageSize", String(params.pageSize));
            return getJson("/api/facilities?" + qs.toString());
        },

        getFacilityDetail(facilityId) {
            return getJson("/api/facilities/" + encodeURIComponent(facilityId));
        },

        getFloorLayout(floorId) {
            return getJson("/api/floors/" + encodeURIComponent(floorId) + "/layout");
        },

        // Owner APIs
        getOwnerDashboard(token) {
            return getJson("/api/owner/dashboard", token);
        },
        getOwnerFacility(token, id) {
            return getJson("/api/owner/facilities/" + encodeURIComponent(id), token);
        },
        createOwnerFacility(token, payload) {
            return requestJson("POST", "/api/owner/facilities", token, payload);
        },
        updateOwnerFacility(token, id, payload) {
            return requestJson("PUT", "/api/owner/facilities/" + encodeURIComponent(id), token, payload);
        },
        resubmitOwnerFacility(token, id) {
            return requestJson("POST", "/api/owner/facilities/" + encodeURIComponent(id) + "/resubmit", token);
        },
        deleteOwnerFacility(token, id) {
            return requestJson("DELETE", "/api/owner/facilities/" + encodeURIComponent(id), token);
        },
        listOwnerBuildings(token, facilityId) {
            return getJson("/api/owner/facilities/" + encodeURIComponent(facilityId) + "/buildings", token);
        },
        createOwnerBuilding(token, facilityId, payload) {
            return requestJson("POST", "/api/owner/facilities/" + encodeURIComponent(facilityId) + "/buildings", token, payload);
        },
        deleteOwnerBuilding(token, buildingId) {
            return requestJson("DELETE", "/api/owner/buildings/" + encodeURIComponent(buildingId), token);
        },
        listOwnerFloors(token, buildingId) {
            return getJson("/api/owner/buildings/" + encodeURIComponent(buildingId) + "/floors", token);
        },
        createOwnerFloor(token, buildingId, payload) {
            return requestJson("POST", "/api/owner/buildings/" + encodeURIComponent(buildingId) + "/floors", token, payload);
        },
        deleteOwnerFloor(token, floorId) {
            return requestJson("DELETE", "/api/owner/floors/" + encodeURIComponent(floorId), token);
        },
        listOwnerSections(token, floorId) {
            return getJson("/api/owner/floors/" + encodeURIComponent(floorId) + "/sections", token);
        },
        createOwnerSection(token, floorId, payload) {
            return requestJson("POST", "/api/owner/floors/" + encodeURIComponent(floorId) + "/sections", token, payload);
        },
        deleteOwnerSection(token, sectionId) {
            return requestJson("DELETE", "/api/owner/sections/" + encodeURIComponent(sectionId), token);
        },
        listOwnerSlots(token, sectionId) {
            return getJson("/api/owner/sections/" + encodeURIComponent(sectionId) + "/slots", token);
        },
        createOwnerSlot(token, sectionId, payload) {
            return requestJson("POST", "/api/owner/sections/" + encodeURIComponent(sectionId) + "/slots", token, payload);
        },
        updateOwnerSlot(token, slotId, payload) {
            return requestJson("PUT", "/api/owner/slots/" + encodeURIComponent(slotId), token, payload);
        },
        updateOwnerSlotStatus(token, slotId, status) {
            return requestJson("PATCH", "/api/owner/slots/" + encodeURIComponent(slotId), token, { status: status });
        },
        deleteOwnerSlot(token, slotId) {
            return requestJson("DELETE", "/api/owner/slots/" + encodeURIComponent(slotId), token);
        },

        // Admin APIs
        listAdminFacilities(token) {
            return getJson("/api/admin/facilities", token);
        },
        adminFacilityAction(token, id, action, reason) {
            const payload = reason ? { reason: reason } : undefined;
            return requestJson("POST", "/api/admin/facilities/" + encodeURIComponent(id) + "/" + action, token, payload);
        },

        // Customer Vehicle APIs
        listVehicles(token) {
            return getJson("/api/vehicles", token);
        },
        createVehicle(token, payload) {
            return requestJson("POST", "/api/vehicles", token, payload);
        },
        updateVehicle(token, id, payload) {
            return requestJson("PUT", "/api/vehicles/" + encodeURIComponent(id), token, payload);
        },
        setDefaultVehicle(token, id) {
            return requestJson("POST", "/api/vehicles/" + encodeURIComponent(id) + "/default", token);
        },
        deleteVehicle(token, id) {
            return requestJson("DELETE", "/api/vehicles/" + encodeURIComponent(id), token);
        },

        // Reservation APIs
        createReservation(token, payload) {
            return requestJson("POST", "/api/reservations", token, payload);
        },
        listMyReservations(token) {
            return getJson("/api/reservations", token);
        },
        getSlotBookedWindows(token, slotId) {
            return getJson("/api/reservations/slot/" + encodeURIComponent(slotId), token);
        },
        cancelReservation(token, id) {
            return requestJson("POST", "/api/reservations/" + encodeURIComponent(id) + "/cancel", token);
        },
        listOwnerReservations(token) {
            return getJson("/api/owner/reservations", token);
        },

        // Payment & Digital Pass APIs
        createPaymentOrder(token, reservationId) {
            return requestJson("POST", "/api/payments/create-order", token, { reservationId: reservationId });
        },
        verifyPayment(token, payload) {
            return requestJson("POST", "/api/payments/verify", token, payload);
        },
        listMyPayments(token) {
            return getJson("/api/payments", token);
        },
        listOwnerPayments(token) {
            return getJson("/api/owner/payments", token);
        },
        getParkingPass(token, reservationId) {
            return getJson("/api/passes/" + encodeURIComponent(reservationId), token);
        },

        // Owner Scanner APIs
        scannerLookup(token, code) {
            return getJson("/api/owner/scanner/lookup?code=" + encodeURIComponent(code), token);
        },
        scannerEntry(token, code) {
            return requestJson("POST", "/api/owner/scanner/entry", token, { code: code });
        },
        scannerExit(token, code) {
            return requestJson("POST", "/api/owner/scanner/exit", token, { code: code });
        },
        scannerHistory(token) {
            return getJson("/api/owner/scanner/history", token);
        },

        // Owner Analytics APIs
        getOwnerAnalytics(token, params) {
            const qs = new URLSearchParams();
            if (params.facilityId) qs.set("facilityId", params.facilityId);
            if (params.startDate) qs.set("startDate", params.startDate);
            if (params.endDate) qs.set("endDate", params.endDate);
            return getJson("/api/owner/analytics?" + qs.toString(), token);
        },

        // Reviews & Favourites APIs
        getFacilityReviews(facilityId) {
            return getJson("/api/reviews?facilityId=" + encodeURIComponent(facilityId));
        },
        createReview(token, payload) {
            return requestJson("POST", "/api/reviews", token, payload);
        },
        listOwnerReviews(token, rating) {
            const qs = rating ? "?rating=" + encodeURIComponent(String(rating)) : "";
            return getJson("/api/owner/reviews" + qs, token);
        },
        replyToReview(token, reviewId, reply) {
            return requestJson("POST", "/api/owner/reviews/" + encodeURIComponent(reviewId) + "/reply", token, { reply: reply });
        },
        listAdminReviews(token) {
            return getJson("/api/admin/reviews", token);
        },
        moderateAdminReview(token, reviewId, action, reason) {
            return requestJson("POST", "/api/admin/reviews/" + encodeURIComponent(reviewId) + "/" + encodeURIComponent(action), token, reason ? { reason: reason } : {});
        },
        listFavourites(token) {
            return getJson("/api/favourites", token);
        },
        addFavourite(token, facilityId) {
            return requestJson("POST", "/api/favourites/" + encodeURIComponent(facilityId), token);
        },
        removeFavourite(token, facilityId) {
            return requestJson("DELETE", "/api/favourites/" + encodeURIComponent(facilityId), token);
        },

        // Notifications APIs
        listNotifications(token, category) {
            const qs = category ? "?category=" + encodeURIComponent(category) : "";
            return getJson("/api/notifications" + qs, token);
        },
        markNotificationRead(token, id) {
            return requestJson("POST", "/api/notifications/" + encodeURIComponent(id) + "/read", token);
        },
        markAllNotificationsRead(token) {
            return requestJson("POST", "/api/notifications/read-all", token);
        },
        deleteNotification(token, id) {
            return requestJson("DELETE", "/api/notifications/" + encodeURIComponent(id), token);
        },

        // Recommendations API
        getRecommendations(params) {
            const qs = new URLSearchParams();
            if (params && params.lat != null && params.lng != null) {
                qs.set("lat", String(params.lat));
                qs.set("lng", String(params.lng));
            }
            if (params && params.evOnly) qs.set("evOnly", "true");
            if (params && params.accessibleOnly) qs.set("accessibleOnly", "true");
            if (params && params.limit) qs.set("limit", String(params.limit));
            return getJson("/api/recommendations?" + qs.toString());
        },

        // Indoor Navigation API
        getNavigationRoute(slotId, accessibleOnly) {
            const qs = new URLSearchParams({ slotId: slotId });
            if (accessibleOnly) qs.set("accessible", "true");
            return getJson("/api/navigation/route?" + qs.toString());
        },

        // Admin Analytics & Governance APIs
        getAdminAnalytics(token, params) {
            const qs = new URLSearchParams();
            if (params && params.startDate) qs.set("startDate", params.startDate);
            if (params && params.endDate) qs.set("endDate", params.endDate);
            return getJson("/api/admin/analytics?" + qs.toString(), token);
        },
        listAdminUsers(token, query) {
            const qs = query ? "?q=" + encodeURIComponent(query) : "";
            return getJson("/api/admin/analytics/users" + qs, token);
        },
        listAdminAuditLogs(token) {
            return getJson("/api/admin/analytics/audit-logs", token);
        },

        async applyRoleNavigation() {
            const brandEl = document.querySelector(".site-header .brand");
            const navLinksEl = document.querySelector(".site-header .nav-links");
            if (!brandEl && !navLinksEl) {
                return;
            }
            try {
                const authState = await getCurrentSessionUser();
                if (!authState || !authState.profile) {
                    if (brandEl) brandEl.setAttribute("href", "discover.html");
                    return;
                }
                const role = (authState.profile.role || "").toLowerCase();
                let dashboardUrl = "customer-dashboard.html";
                if (role === "admin") {
                    dashboardUrl = "admin-dashboard.html";
                } else if (role === "owner") {
                    dashboardUrl = "owner-dashboard.html";
                }

                if (brandEl) {
                    brandEl.setAttribute("href", dashboardUrl);
                }

                if (navLinksEl && (role === "owner" || role === "admin")) {
                    const targetLabel = role === "admin" ? "Admin Dashboard" : "Owner Dashboard";
                    const custLink = navLinksEl.querySelector('a[href="customer-dashboard.html"]');
                    if (custLink) {
                        custLink.setAttribute("href", dashboardUrl);
                        custLink.textContent = targetLabel;
                    } else if (!navLinksEl.querySelector('a[href="' + dashboardUrl + '"]')) {
                        const roleLink = document.createElement("a");
                        roleLink.href = dashboardUrl;
                        roleLink.textContent = targetLabel;
                        navLinksEl.prepend(roleLink);
                    }
                }
            } catch (err) {
                // Keep default links if session check fails on public pages
            }
        }
    };

    document.addEventListener("DOMContentLoaded", function () {
        if (window.SmartParkApi) {
            window.SmartParkApi.applyRoleNavigation();
        }
    });
})();
