(function () {
    "use strict";

    let authState = null;
    let facilityId = null;

    document.addEventListener("DOMContentLoaded", async function () {
        if (window.lucide) window.lucide.createIcons();

        try {
            authState = await window.SmartParkApi.getCurrentSessionUser();
        } catch (err) {
            console.error("[OwnerFacility] Session check failed:", err);
        }

        if (!authState) {
            window.location.href = "login.html";
            return;
        }

        const role = (authState.profile.role || "").toLowerCase();
        if (role !== "owner" && role !== "admin") {
            document.getElementById("facility-form-section").style.display = "none";
            document.getElementById("auth-guard-msg").innerHTML =
                '<div class="error-state">Owner access required.</div>';
            return;
        }

        const params = new URLSearchParams(window.location.search);
        facilityId = params.get("id");

        bindFacilityForm();
        bindBuildingForm();

        if (facilityId) {
            await loadExistingFacility();
        }
    });

    async function loadExistingFacility() {
        const token = authState.session.access_token;
        try {
            const f = await window.SmartParkApi.getOwnerFacility(token, facilityId);
            document.getElementById("form-heading").textContent = "Edit Facility: " + f.name;
            document.getElementById("fac-name").value = f.name || "";
            document.getElementById("fac-locality").value = f.locality || "";
            document.getElementById("fac-address").value = f.address || "";
            document.getElementById("fac-description").value = f.description || "";
            document.getElementById("fac-lat").value = f.latitude != null ? f.latitude : "";
            document.getElementById("fac-lng").value = f.longitude != null ? f.longitude : "";
            document.getElementById("fac-24h").checked = Boolean(f.is24Hours);

            const badge = document.getElementById("status-badge");
            badge.textContent = f.approvalStatus;
            badge.style.display = "inline-flex";

            const resubmitBtn = document.getElementById("resubmit-btn");
            if (f.approvalStatus === "REJECTED" || f.approvalStatus === "CHANGES_REQUESTED") {
                resubmitBtn.style.display = "inline-flex";
                resubmitBtn.onclick = async function () {
                    resubmitBtn.disabled = true;
                    try {
                        await window.SmartParkApi.resubmitOwnerFacility(token, facilityId);
                        setFeedback("Facility resubmitted for approval.", false);
                        await loadExistingFacility();
                    } catch (err) {
                        setFeedback(err.message, true);
                        resubmitBtn.disabled = false;
                    }
                };
            } else {
                resubmitBtn.style.display = "none";
            }

            document.getElementById("structure-section").style.display = "block";
            await loadStructure();
        } catch (err) {
            console.error("[OwnerFacility] Load failed:", err);
            setFeedback(err.message || "Unable to load facility.", true);
        }
    }

    function bindFacilityForm() {
        document.getElementById("facility-form").addEventListener("submit", async function (e) {
            e.preventDefault();
            const token = authState.session.access_token;
            const latRaw = document.getElementById("fac-lat").value.trim();
            const lngRaw = document.getElementById("fac-lng").value.trim();

            const payload = {
                name: document.getElementById("fac-name").value.trim(),
                locality: document.getElementById("fac-locality").value.trim() || null,
                address: document.getElementById("fac-address").value.trim(),
                description: document.getElementById("fac-description").value.trim() || null,
                latitude: latRaw ? Number(latRaw) : null,
                longitude: lngRaw ? Number(lngRaw) : null,
                is24Hours: document.getElementById("fac-24h").checked,
                operatingHours: {}
            };

            const btn = document.getElementById("save-facility-btn");
            btn.disabled = true;
            try {
                if (facilityId) {
                    const updated = await window.SmartParkApi.updateOwnerFacility(token, facilityId, payload);
                    setFeedback("Facility updated. Current status: " + updated.approvalStatus, false);
                    await loadExistingFacility();
                } else {
                    const created = await window.SmartParkApi.createOwnerFacility(token, payload);
                    window.location.href = "owner-facility.html?id=" + encodeURIComponent(created.id);
                }
            } catch (err) {
                setFeedback(err.message || "Failed to save facility.", true);
            } finally {
                btn.disabled = false;
            }
        });
    }

    function bindBuildingForm() {
        document.getElementById("add-building-form").addEventListener("submit", async function (e) {
            e.preventDefault();
            if (!facilityId) return;
            const input = document.getElementById("new-building-name");
            const name = input.value.trim();
            if (!name) return;
            try {
                await window.SmartParkApi.createOwnerBuilding(authState.session.access_token, facilityId, {
                    name: name,
                    assetVersion: 1
                });
                input.value = "";
                await loadStructure();
            } catch (err) {
                alert(err.message || "Unable to add building.");
            }
        });
    }

    async function loadStructure() {
        const treeEl = document.getElementById("structure-tree");
        const token = authState.session.access_token;
        try {
            const bData = await window.SmartParkApi.listOwnerBuildings(token, facilityId);
            const buildings = bData.items || [];
            if (buildings.length === 0) {
                treeEl.innerHTML = '<div class="empty-state">No buildings added yet.</div>';
                return;
            }

            const htmlParts = [];
            for (const b of buildings) {
                const fData = await window.SmartParkApi.listOwnerFloors(token, b.id);
                const floors = fData.items || [];

                let floorsHtml = "";
                for (const fl of floors) {
                    const sData = await window.SmartParkApi.listOwnerSections(token, fl.id);
                    const sections = sData.items || [];
                    const sectionsHtml = sections.map(function (sec) {
                        return (
                            '<span class="badge" style="margin-right:6px;">' +
                            escapeHtml(sec.name) +
                            ' <button type="button" class="del-sec-btn" data-id="' + escapeHtml(sec.id) + '" ' +
                            'style="border:none;background:none;cursor:pointer;color:var(--red);font-weight:700;">&times;</button>' +
                            '</span>'
                        );
                    }).join("");

                    floorsHtml +=
                        '<div class="card" style="margin-top:10px;padding:14px;">' +
                        '  <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">' +
                        '    <strong>Floor ' + fl.floorNumber + ' — ' + escapeHtml(fl.name) + '</strong>' +
                        '    <button type="button" class="btn btn-outline del-floor-btn" data-id="' + escapeHtml(fl.id) + '">Delete Floor</button>' +
                        '  </div>' +
                        '  <div style="margin-top:10px;">' + (sectionsHtml || '<span class="subtitle">No sections yet.</span>') + '</div>' +
                        '  <form class="search-bar add-sec-form" data-floor-id="' + escapeHtml(fl.id) + '" style="margin-top:10px;">' +
                        '    <input class="input" type="text" placeholder="New section name (e.g., Zone A)" required>' +
                        '    <button type="submit" class="btn btn-outline">Add Section</button>' +
                        '  </form>' +
                        '</div>';
                }

                htmlParts.push(
                    '<article class="facility-card">' +
                    '  <div class="facility-card-header">' +
                    '    <h3>' + escapeHtml(b.name) + '</h3>' +
                    '    <button type="button" class="btn btn-outline del-bldg-btn" data-id="' + escapeHtml(b.id) + '">Delete Building</button>' +
                    '  </div>' +
                       floorsHtml +
                    '  <form class="search-bar add-floor-form" data-building-id="' + escapeHtml(b.id) + '" style="margin-top:12px;">' +
                    '    <input class="input" type="number" name="floorNumber" placeholder="Floor #" style="max-width:110px;" required>' +
                    '    <input class="input" type="text" name="floorName" placeholder="Floor name (e.g., Level 1)" required>' +
                    '    <button type="submit" class="btn btn-outline">Add Floor</button>' +
                    '  </form>' +
                    '</article>'
                );
            }

            treeEl.innerHTML = htmlParts.join("");
            bindStructureActions();
        } catch (err) {
            console.error("[OwnerFacility] Structure load failed:", err);
            treeEl.innerHTML = '<div class="error-state">Unable to load buildings and floors.</div>';
        }
    }

    function bindStructureActions() {
        const token = authState.session.access_token;

        document.querySelectorAll(".add-floor-form").forEach(function (form) {
            form.addEventListener("submit", async function (e) {
                e.preventDefault();
                const bId = form.getAttribute("data-building-id");
                const floorNumber = Number(form.querySelector('[name="floorNumber"]').value);
                const name = form.querySelector('[name="floorName"]').value.trim();
                try {
                    await window.SmartParkApi.createOwnerFloor(token, bId, {
                        floorNumber: floorNumber,
                        name: name,
                        layoutMetadata: {}
                    });
                    await loadStructure();
                } catch (err) {
                    alert(err.message || "Unable to add floor.");
                }
            });
        });

        document.querySelectorAll(".add-sec-form").forEach(function (form) {
            form.addEventListener("submit", async function (e) {
                e.preventDefault();
                const flId = form.getAttribute("data-floor-id");
                const name = form.querySelector("input").value.trim();
                try {
                    await window.SmartParkApi.createOwnerSection(token, flId, {
                        name: name,
                        layoutInfo: {},
                        displayOrder: 0
                    });
                    await loadStructure();
                } catch (err) {
                    alert(err.message || "Unable to add section.");
                }
            });
        });

        document.querySelectorAll(".del-bldg-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                try {
                    await window.SmartParkApi.deleteOwnerBuilding(token, btn.getAttribute("data-id"));
                    await loadStructure();
                } catch (err) {
                    alert(err.message || "Cannot delete building.");
                }
            });
        });

        document.querySelectorAll(".del-floor-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                try {
                    await window.SmartParkApi.deleteOwnerFloor(token, btn.getAttribute("data-id"));
                    await loadStructure();
                } catch (err) {
                    alert(err.message || "Cannot delete floor.");
                }
            });
        });

        document.querySelectorAll(".del-sec-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                try {
                    await window.SmartParkApi.deleteOwnerSection(token, btn.getAttribute("data-id"));
                    await loadStructure();
                } catch (err) {
                    alert(err.message || "Cannot delete section.");
                }
            });
        });
    }

    function setFeedback(text, isError) {
        const el = document.getElementById("form-feedback");
        el.textContent = text;
        el.style.color = isError ? "var(--red)" : "var(--accent)";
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
