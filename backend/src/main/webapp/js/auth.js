(function () {
    "use strict";

    let supabaseClient = null;

    function getBasePath() {
        const path = window.location.pathname;
        const idx = path.lastIndexOf("/");
        return idx > 0 ? path.substring(0, idx) : "";
    }

    async function initSupabase() {
        if (supabaseClient) {
            return supabaseClient;
        }
        if (!window.supabase || typeof window.supabase.createClient !== "function") {
            console.error("[SmartParkAuth] @supabase/supabase-js library is not loaded.");
            throw new Error("Supabase client library failed to load.");
        }
        const configUrl = getBasePath() + "/api/auth/config";
        const res = await fetch(configUrl);
        if (!res.ok) {
            console.error("[SmartParkAuth] Config request failed:", res.status, configUrl);
            throw new Error("Authentication service is not configured (HTTP " + res.status + ").");
        }
        const cfg = await res.json();
        if (!cfg.configured || !cfg.supabaseUrl || !cfg.supabaseAnonKey) {
            console.error("[SmartParkAuth] Incomplete config payload received.");
            throw new Error("Supabase client configuration is missing.");
        }
        supabaseClient = window.supabase.createClient(cfg.supabaseUrl, cfg.supabaseAnonKey);
        return supabaseClient;
    }

    function setMessage(el, text, isError) {
        if (!el) return;
        el.textContent = text;
        el.className = "status-message " + (isError ? "error" : "success");
    }

    async function fetchBackendProfile(accessToken) {
        const res = await fetch(getBasePath() + "/api/auth/me", {
            headers: {
                "Authorization": "Bearer " + accessToken
            }
        });
        if (!res.ok) {
            throw new Error("Failed to verify session with backend.");
        }
        return res.json();
    }

    window.SmartParkAuth = {
        async register(email, password, fullName, role) {
            const safeRole = role === "owner" ? "owner" : "customer";
            const client = await initSupabase();
            const { data, error } = await client.auth.signUp({
                email: email,
                password: password,
                options: {
                    data: {
                        full_name: fullName,
                        role: safeRole
                    }
                }
            });
            if (error) {
                throw new Error(error.message);
            }
            return data;
        },

        async login(email, password) {
            const client = await initSupabase();
            const { data, error } = await client.auth.signInWithPassword({
                email: email,
                password: password
            });
            if (error) {
                throw new Error(error.message);
            }
            if (!data.session || !data.session.access_token) {
                throw new Error("No active session returned.");
            }
            const profile = await fetchBackendProfile(data.session.access_token);
            return { session: data.session, profile: profile };
        },

        async logout() {
            const client = await initSupabase();
            const { error } = await client.auth.signOut();
            if (error) {
                throw new Error(error.message);
            }
        },

        setMessage: setMessage
    };
})();
