(function () {
    "use strict";

    function getBasePath() {
        const path = window.location.pathname;
        const idx = path.lastIndexOf("/");
        return idx > 0 ? path.substring(0, idx) : "";
    }

    async function getJson(relativePath, accessToken) {
        const headers = {};
        if (accessToken) {
            headers["Authorization"] = "Bearer " + accessToken;
        }
        const res = await fetch(getBasePath() + relativePath, { headers: headers });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            const err = new Error(data.error || ("Request failed with HTTP " + res.status));
            err.status = res.status;
            throw err;
        }
        return data;
    }

    async function getSupabaseClient() {
        if (!window.supabase || typeof window.supabase.createClient !== "function") {
            throw new Error("Supabase client library failed to load.");
        }
        const cfg = await getJson("/api/auth/config");
        if (!cfg.configured || !cfg.supabaseUrl || !cfg.supabaseAnonKey) {
            throw new Error("Authentication service is not configured.");
        }
        return window.supabase.createClient(cfg.supabaseUrl, cfg.supabaseAnonKey);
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
            if (err.status === 401 || err.status === 403) {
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
        }
    };
})();
