import * as THREE from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";

(function () {
    "use strict";

    const STATUS_COLORS = {
        AVAILABLE: 0x2ea064,
        OCCUPIED: 0xd14343,
        RESERVED: 0xd99b26,
        MAINTENANCE: 0x6b7280,
        OUT_OF_SERVICE: 0x3f4650
    };

    let facilityData = null;
    let currentBuilding = null;
    let currentFloorId = null;
    let currentLayout = null;
    let viewMode = "floor"; // "overview" | "floor"
    let force2D = false;
    let webglSupported = false;

    // Three.js core objects
    let renderer = null;
    let scene = null;
    let camera = null;
    let controls = null;
    let contentGroup = null;
    let animFrameId = null;

    // Interaction state
    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let interactiveMeshes = [];
    let hoveredMesh = null;
    let selectedMesh = null;
    let defaultCameraPos = new THREE.Vector3(18, 16, 22);
    let defaultTarget = new THREE.Vector3(0, 0, 0);

    // DOM elements
    const canvasEl = document.getElementById("three-canvas");
    const viewportEl = document.querySelector(".exp-viewport");
    const overlayEl = document.getElementById("exp-overlay");
    const overlayTextEl = document.getElementById("exp-overlay-text");
    const tooltipEl = document.getElementById("exp-tooltip");
    const fallback2DEl = document.getElementById("fallback-2d");
    const buildingSelectEl = document.getElementById("building-select");
    const floorListEl = document.getElementById("floor-list");
    const slotDetailPanelEl = document.getElementById("slot-detail-panel");
    const modeOverviewBtn = document.getElementById("mode-overview-btn");
    const modeFloorBtn = document.getElementById("mode-floor-btn");
    const resetCameraBtn = document.getElementById("reset-camera-btn");
    const toggle2DBtn = document.getElementById("toggle-2d-btn");

    document.addEventListener("DOMContentLoaded", init);

    async function init() {
        if (window.lucide) {
            window.lucide.createIcons();
        }

        const params = new URLSearchParams(window.location.search);
        const facilityId = params.get("facilityId");
        const initialFloorId = params.get("floorId");
        const navSlotId = params.get("slotId");
        const autoNavigate = params.get("navigate") === "1";

        if (!facilityId) {
            showOverlay("Missing facilityId parameter. Return to Discover Parking and select a facility.");
            return;
        }

        document.getElementById("back-to-facility").href =
            "facility.html?id=" + encodeURIComponent(facilityId);

        webglSupported = detectWebGL();
        if (webglSupported) {
            initThreeScene();
        } else {
            force2D = true;
            toggle2DBtn.classList.add("active");
            toggle2DBtn.disabled = true;
        }

        bindUIEvents();

        try {
            showOverlay("Loading facility data...");
            facilityData = await window.SmartParkApi.getFacilityDetail(facilityId);
            document.getElementById("exp-facility-name").textContent = facilityData.name;

            const buildings = facilityData.buildings || [];
            if (buildings.length === 0) {
                showOverlay("No buildings or floors are configured for this facility.");
                floorListEl.innerHTML = '<span class="exp-subtitle">No floors available.</span>';
                return;
            }

            populateBuildingSelector(buildings, initialFloorId);

            if (initialFloorId) {
                currentFloorId = initialFloorId;
                viewMode = "floor";
                await loadAndRenderFloor(initialFloorId);
            } else if (autoNavigate && navSlotId) {
                await loadNavigationRoute(navSlotId, false);
            } else {
                viewMode = "overview";
                renderBuildingOverview();
            }
        } catch (err) {
            console.error("[SmartPark3D] Initialization error:", err);
            showOverlay(err.status === 404
                ? "Facility not found or not yet approved."
                : "Unable to load facility layout.");
        }
    }

    function detectWebGL() {
        try {
            const testCanvas = document.createElement("canvas");
            return !!(
                window.WebGLRenderingContext &&
                (testCanvas.getContext("webgl2") || testCanvas.getContext("webgl"))
            );
        } catch (e) {
            return false;
        }
    }

    function initThreeScene() {
        scene = new THREE.Scene();
        scene.background = new THREE.Color(0x14171c);

        const width = viewportEl.clientWidth || 800;
        const height = viewportEl.clientHeight || 600;

        camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 500);
        camera.position.copy(defaultCameraPos);

        renderer = new THREE.WebGLRenderer({ canvas: canvasEl, antialias: true });
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
        renderer.setSize(width, height, false);

        controls = new OrbitControls(camera, renderer.domElement);
        controls.enableDamping = true;
        controls.dampingFactor = 0.08;
        controls.maxPolarAngle = Math.PI / 2 - 0.04;
        controls.minDistance = 6;
        controls.maxDistance = 120;

        const ambientLight = new THREE.AmbientLight(0xffffff, 0.72);
        scene.add(ambientLight);

        const dirLight = new THREE.DirectionalLight(0xffffff, 0.85);
        dirLight.position.set(22, 36, 18);
        scene.add(dirLight);

        const fillLight = new THREE.DirectionalLight(0x9fb3c8, 0.35);
        fillLight.position.set(-18, 14, -20);
        scene.add(fillLight);

        contentGroup = new THREE.Group();
        scene.add(contentGroup);

        window.addEventListener("resize", onWindowResize);
        canvasEl.addEventListener("pointermove", onPointerMove);
        canvasEl.addEventListener("pointerleave", hideTooltip);
        canvasEl.addEventListener("click", onCanvasClick);
        window.addEventListener("beforeunload", disposeAll);

        animate();
    }

    function bindUIEvents() {
        buildingSelectEl.addEventListener("change", async function () {
            const idx = Number(buildingSelectEl.value);
            currentBuilding = (facilityData.buildings || [])[idx] || null;
            renderFloorSidebar();
            if (viewMode === "overview") {
                renderBuildingOverview();
            } else if (currentBuilding && currentBuilding.floors && currentBuilding.floors.length > 0) {
                await loadAndRenderFloor(currentBuilding.floors[0].id);
            }
        });

        modeOverviewBtn.addEventListener("click", function () {
            if (!facilityData) return;
            viewMode = "overview";
            updateModeButtons();
            renderBuildingOverview();
        });

        modeFloorBtn.addEventListener("click", async function () {
            if (!currentBuilding) return;
            viewMode = "floor";
            updateModeButtons();
            if (currentFloorId) {
                await loadAndRenderFloor(currentFloorId);
            } else if (currentBuilding.floors && currentBuilding.floors.length > 0) {
                await loadAndRenderFloor(currentBuilding.floors[0].id);
            }
        });

        resetCameraBtn.addEventListener("click", resetCamera);

        toggle2DBtn.addEventListener("click", function () {
            if (!webglSupported) return;
            force2D = !force2D;
            toggle2DBtn.classList.toggle("active", force2D);
            if (force2D) {
                render2DFallback();
            } else {
                fallback2DEl.classList.add("hidden");
                if (viewMode === "overview") {
                    renderBuildingOverview();
                } else if (currentLayout) {
                    renderFloor3D(currentLayout);
                }
            }
        });
    }

    function populateBuildingSelector(buildings, initialFloorId) {
        let selectedIdx = 0;
        if (initialFloorId) {
            buildings.forEach(function (b, bIdx) {
                (b.floors || []).forEach(function (fl) {
                    if (fl.id === initialFloorId) {
                        selectedIdx = bIdx;
                    }
                });
            });
        }

        buildingSelectEl.innerHTML = buildings.map(function (b, idx) {
            return '<option value="' + idx + '">' + escapeHtml(b.name) + '</option>';
        }).join("");
        buildingSelectEl.value = String(selectedIdx);
        currentBuilding = buildings[selectedIdx];
        renderFloorSidebar();
    }

    function renderFloorSidebar() {
        const floors = (currentBuilding && currentBuilding.floors) || [];
        if (floors.length === 0) {
            floorListEl.innerHTML = '<span class="exp-subtitle">No floors in this building.</span>';
            return;
        }

        floorListEl.innerHTML = floors.map(function (fl) {
            const activeClass = fl.id === currentFloorId ? " active" : "";
            return (
                '<button type="button" class="floor-item-btn' + activeClass + '" data-floor-id="' + escapeHtml(fl.id) + '">' +
                '  <span>Floor ' + fl.floorNumber + ' — ' + escapeHtml(fl.name) + '</span>' +
                '</button>'
            );
        }).join("");

        floorListEl.querySelectorAll(".floor-item-btn").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const targetFloorId = btn.getAttribute("data-floor-id");
                viewMode = "floor";
                updateModeButtons();
                await loadAndRenderFloor(targetFloorId);
            });
        });
    }

    function updateModeButtons() {
        modeOverviewBtn.classList.toggle("active", viewMode === "overview");
        modeFloorBtn.classList.toggle("active", viewMode === "floor");
    }

    function renderBuildingOverview() {
        updateModeButtons();
        hideOverlay();
        hoveredMesh = null;
        selectedMesh = null;
        interactiveMeshes = [];

        if (!currentBuilding) {
            showOverlay("No building selected.");
            return;
        }

        const floors = currentBuilding.floors || [];
        document.getElementById("exp-view-subtitle").textContent =
            currentBuilding.name + " • Building Overview (" + floors.length + " floors)";

        if (force2D || !webglSupported) {
            render2DOverview(floors);
            return;
        }

        fallback2DEl.classList.add("hidden");
        clearGroup(contentGroup);

        if (floors.length === 0) {
            showOverlay("No floors configured for this building.");
            return;
        }

        const slabWidth = 18;
        const slabDepth = 12;
        const slabHeight = 0.55;
        const floorSpacing = 3.2;

        // Architectural corner columns
        const totalHeight = Math.max(1, floors.length - 1) * floorSpacing + slabHeight;
        const pillarGeo = new THREE.CylinderGeometry(0.22, 0.22, totalHeight + 0.6, 12);
        const pillarMat = new THREE.MeshStandardMaterial({ color: 0x3b4252, roughness: 0.7, metalness: 0.2 });
        const offsets = [
            [-slabWidth / 2 + 0.6, -slabDepth / 2 + 0.6],
            [slabWidth / 2 - 0.6, -slabDepth / 2 + 0.6],
            [-slabWidth / 2 + 0.6, slabDepth / 2 - 0.6],
            [slabWidth / 2 - 0.6, slabDepth / 2 - 0.6]
        ];
        offsets.forEach(function (pair) {
            const pillar = new THREE.Mesh(pillarGeo, pillarMat);
            pillar.position.set(pair[0], totalHeight / 2 - 0.2, pair[1]);
            contentGroup.add(pillar);
        });

        floors.forEach(function (fl, idx) {
            const y = idx * floorSpacing;
            const slabGeo = new THREE.BoxGeometry(slabWidth, slabHeight, slabDepth);
            const isSelectedFloor = fl.id === currentFloorId;
            const slabMat = new THREE.MeshStandardMaterial({
                color: isSelectedFloor ? 0x265c42 : 0x252b34,
                emissive: 0x000000,
                roughness: 0.65,
                metalness: 0.15
            });
            const slabMesh = new THREE.Mesh(slabGeo, slabMat);
            slabMesh.position.set(0, y, 0);
            slabMesh.userData = {
                kind: "floor",
                floor: fl,
                baseColor: slabMat.color.getHex()
            };

            const edges = new THREE.EdgesGeometry(slabGeo);
            const lineMat = new THREE.LineBasicMaterial({ color: isSelectedFloor ? 0x2ea064 : 0x4c566a });
            const wireframe = new THREE.LineSegments(edges, lineMat);
            slabMesh.add(wireframe);

            const labelSprite = createLabelSprite("F" + fl.floorNumber + " • " + fl.name, "#eef1f4", "rgba(28,32,38,0.85)");
            labelSprite.position.set(-slabWidth / 2 + 3.0, slabHeight / 2 + 0.9, slabDepth / 2 + 0.4);
            labelSprite.scale.set(5.2, 1.3, 1);
            slabMesh.add(labelSprite);

            contentGroup.add(slabMesh);
            interactiveMeshes.push(slabMesh);
        });

        const midY = ((floors.length - 1) * floorSpacing) / 2;
        defaultTarget.set(0, midY, 0);
        defaultCameraPos.set(22, midY + 12, 24);
        resetCamera();
    }

    async function loadAndRenderFloor(floorId) {
        currentFloorId = floorId;
        renderFloorSidebar();
        updateModeButtons();
        updateUrlFloorParam(floorId);

        showOverlay("Loading floor layout...");
        try {
            currentLayout = await window.SmartParkApi.getFloorLayout(floorId);
            document.getElementById("exp-view-subtitle").textContent =
                currentLayout.buildingName + " • Floor " + currentLayout.floorNumber + " — " + currentLayout.floorName;

            if (force2D || !webglSupported) {
                render2DFallback();
            } else {
                fallback2DEl.classList.add("hidden");
                renderFloor3D(currentLayout);
            }
        } catch (err) {
            console.error("[SmartPark3D] Failed to load floor layout:", err);
            showOverlay(err.status === 404 || err.status === 400
                ? "Floor layout not found or unavailable."
                : "Unable to load floor layout.");
        }
    }

    function renderFloor3D(layout) {
        hideOverlay();
        hoveredMesh = null;
        selectedMesh = null;
        interactiveMeshes = [];
        clearGroup(contentGroup);

        const sections = layout.sections || [];
        const allSlots = [];
        sections.forEach(function (sec) {
            (sec.slots || []).forEach(function (slot) {
                allSlots.push({ slot: slot, sectionName: sec.name });
            });
        });

        if (allSlots.length === 0) {
            showOverlay("No parking slots are configured on this floor yet.");
            return;
        }

        // Compute bounding box from real database coordinates
        let minX = Infinity, maxX = -Infinity;
        let minZ = Infinity, maxZ = -Infinity;
        allSlots.forEach(function (item) {
            const s = item.slot;
            const halfW = (Number(s.width) || 2.5) / 2;
            const halfL = (Number(s.length) || 5.0) / 2;
            const x = Number(s.posX) || 0;
            const z = Number(s.posZ) || 0;
            minX = Math.min(minX, x - halfW);
            maxX = Math.max(maxX, x + halfW);
            minZ = Math.min(minZ, z - halfL);
            maxZ = Math.max(maxZ, z + halfL);
        });

        const centerX = (minX + maxX) / 2;
        const centerZ = (minZ + maxZ) / 2;
        const spanX = Math.max(16, (maxX - minX) + 8);
        const spanZ = Math.max(12, (maxZ - minZ) + 8);

        // Floor slab
        const floorGeo = new THREE.BoxGeometry(spanX, 0.35, spanZ);
        const floorMat = new THREE.MeshStandardMaterial({ color: 0x20252d, roughness: 0.85, metalness: 0.1 });
        const floorMesh = new THREE.Mesh(floorGeo, floorMat);
        floorMesh.position.set(centerX, -0.2, centerZ);
        contentGroup.add(floorMesh);

        const gridSize = Math.ceil(Math.max(spanX, spanZ));
        const grid = new THREE.GridHelper(gridSize, Math.max(8, Math.round(gridSize / 2)), 0x3b4252, 0x2a303c);
        grid.position.set(centerX, -0.01, centerZ);
        contentGroup.add(grid);

        // Render each slot from database coordinates
        allSlots.forEach(function (item) {
            const s = item.slot;
            const width = Number(s.width) || 2.5;
            const length = Number(s.length) || 5.0;
            const posX = Number(s.posX) || 0;
            const posY = Number(s.posY) || 0;
            const posZ = Number(s.posZ) || 0;
            const rotY = Number(s.rotationY) || 0;

            const statusColor = STATUS_COLORS[s.status] || STATUS_COLORS.OUT_OF_SERVICE;

            const slotGeo = new THREE.BoxGeometry(width, 0.16, length);
            const slotMat = new THREE.MeshStandardMaterial({
                color: statusColor,
                emissive: 0x000000,
                roughness: 0.55,
                metalness: 0.1
            });
            const slotMesh = new THREE.Mesh(slotGeo, slotMat);
            slotMesh.position.set(posX, posY + 0.08, posZ);
            slotMesh.rotation.y = rotY;
            slotMesh.userData = {
                kind: "slot",
                slot: s,
                sectionName: item.sectionName,
                baseColor: statusColor
            };

            const edges = new THREE.EdgesGeometry(slotGeo);
            const edgeMat = new THREE.LineBasicMaterial({ color: 0xd8dee9, transparent: true, opacity: 0.55 });
            slotMesh.add(new THREE.LineSegments(edges, edgeMat));

            // Detailed 3D vehicle for OCCUPIED (parked) and RESERVED slots
            const hasCar = s.status === "OCCUPIED" || s.status === "RESERVED";
            if (hasCar) {
                const vehicleType = resolveSlotVehicleType(s);
                const carGroup = createStylizedVehicle(width * 0.74, length * 0.76, s.status, s.slotNumber, vehicleType);
                carGroup.position.set(0, 0.08, 0);
                slotMesh.add(carGroup);
            }

            // Crisp label showing slotNumber and slotType
            const labelText = s.slotNumber + " • " + s.slotType;
            const labelSprite = createLabelSprite(labelText, "#eef1f4", "rgba(20,23,28,0.86)");
            labelSprite.position.set(0, hasCar ? 1.75 : 0.65, 0);
            labelSprite.scale.set(2.4, 0.6, 1);
            slotMesh.add(labelSprite);

            contentGroup.add(slotMesh);
            interactiveMeshes.push(slotMesh);
        });

        const dist = Math.max(16, Math.max(spanX, spanZ) * 0.95);
        defaultTarget.set(centerX, 0, centerZ);
        defaultCameraPos.set(centerX + dist * 0.6, dist * 0.65, centerZ + dist * 0.75);
        resetCamera();
    }

    function resolveSlotVehicleType(slot) {
        if (slot && slot.activeVehicleType) {
            return String(slot.activeVehicleType).toUpperCase();
        }
        if (slot && Array.isArray(slot.compatibleVehicleTypes) && slot.compatibleVehicleTypes.length === 1) {
            return String(slot.compatibleVehicleTypes[0]).toUpperCase();
        }
        if (slot && String(slot.slotType || "").toUpperCase() === "TWO_WHEELER") {
            return "TWO_WHEELER";
        }
        return "CAR";
    }

    function createStylizedVehicle(carWidth, carLength, status, slotLabel, vehicleType) {
        const type = String(vehicleType || "CAR").toUpperCase();
        const group = new THREE.Group();
        const carPalette = [0xc83e1b, 0x0f6b5e, 0x2563eb, 0xe69f00, 0xe5e7eb, 0xd97706];
        let hash = 0;
        const seed = String(slotLabel || "A1");
        for (let i = 0; i < seed.length; i++) {
            hash = (hash * 31 + seed.charCodeAt(i)) >>> 0;
        }
        const paintColor = status === "RESERVED" ? 0xe69f00 : carPalette[hash % carPalette.length];
        const isReserved = status === "RESERVED";

        const bodyMat = new THREE.MeshStandardMaterial({
            color: paintColor,
            roughness: 0.32,
            metalness: 0.45,
            transparent: isReserved,
            opacity: isReserved ? 0.78 : 1.0
        });
        const glassMat = new THREE.MeshStandardMaterial({
            color: 0x16202a,
            roughness: 0.15,
            metalness: 0.8,
            transparent: isReserved,
            opacity: isReserved ? 0.78 : 1.0
        });
        const wheelMat = new THREE.MeshStandardMaterial({ color: 0x111317, roughness: 0.85, metalness: 0.2 });
        const rimMat = new THREE.MeshStandardMaterial({ color: 0xd1d5db, roughness: 0.3, metalness: 0.75 });
        const headlightMat = new THREE.MeshStandardMaterial({ color: 0xfff7cc, emissive: 0xffe484, emissiveIntensity: 0.75 });
        const taillightMat = new THREE.MeshStandardMaterial({ color: 0xef4444, emissive: 0xdc2626, emissiveIntensity: 0.75 });

        if (type === "TWO_WHEELER") {
            const bikeLen = Math.min(carLength, 1.85);
            const wheelGeo = new THREE.CylinderGeometry(0.24, 0.24, 0.11, 16);
            wheelGeo.rotateZ(Math.PI / 2);
            const rimGeo = new THREE.CylinderGeometry(0.13, 0.13, 0.12, 12);
            rimGeo.rotateZ(Math.PI / 2);

            [bikeLen * 0.34, -bikeLen * 0.34].forEach(function (wz) {
                const wheel = new THREE.Mesh(wheelGeo, wheelMat);
                wheel.position.set(0, 0.24, wz);
                group.add(wheel);
                const rim = new THREE.Mesh(rimGeo, rimMat);
                rim.position.set(0, 0.24, wz);
                group.add(rim);
            });

            const frame = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.24, bikeLen * 0.62), bodyMat);
            frame.position.set(0, 0.44, 0);
            group.add(frame);

            const tank = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.16, bikeLen * 0.24), bodyMat);
            tank.position.set(0, 0.62, bikeLen * 0.08);
            group.add(tank);

            const seat = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.1, bikeLen * 0.3), wheelMat);
            seat.position.set(0, 0.58, -bikeLen * 0.16);
            group.add(seat);

            const handlebar = new THREE.Mesh(new THREE.BoxGeometry(0.54, 0.05, 0.06), rimMat);
            handlebar.position.set(0, 0.74, bikeLen * 0.26);
            group.add(handlebar);

            const hl = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.1, 0.06), headlightMat);
            hl.position.set(0, 0.62, bikeLen * 0.34);
            group.add(hl);

            const tl = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.08, 0.05), taillightMat);
            tl.position.set(0, 0.52, -bikeLen * 0.34);
            group.add(tl);

            return group;
        }

        if (type === "THREE_WHEELER") {
            const trikeW = Math.min(carWidth, 1.35);
            const trikeLen = Math.min(carLength, 2.35);
            const wheelGeo = new THREE.CylinderGeometry(0.2, 0.2, 0.12, 16);
            wheelGeo.rotateZ(Math.PI / 2);
            const rimGeo = new THREE.CylinderGeometry(0.11, 0.11, 0.13, 12);
            rimGeo.rotateZ(Math.PI / 2);

            [[0, trikeLen * 0.35], [-trikeW * 0.44, -trikeLen * 0.3], [trikeW * 0.44, -trikeLen * 0.3]].forEach(function (pos) {
                const wheel = new THREE.Mesh(wheelGeo, wheelMat);
                wheel.position.set(pos[0], 0.2, pos[1]);
                group.add(wheel);
                const rim = new THREE.Mesh(rimGeo, rimMat);
                rim.position.set(pos[0], 0.2, pos[1]);
                group.add(rim);
            });

            const base = new THREE.Mesh(new THREE.BoxGeometry(trikeW, 0.34, trikeLen * 0.85), bodyMat);
            base.position.set(0, 0.36, -trikeLen * 0.04);
            group.add(base);

            const canopy = new THREE.Mesh(new THREE.BoxGeometry(trikeW * 0.9, 0.56, trikeLen * 0.62), glassMat);
            canopy.position.set(0, 0.8, -trikeLen * 0.08);
            group.add(canopy);

            const roof = new THREE.Mesh(new THREE.BoxGeometry(trikeW * 0.92, 0.07, trikeLen * 0.64), bodyMat);
            roof.position.set(0, 1.1, -trikeLen * 0.08);
            group.add(roof);

            const hl = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.1, 0.05), headlightMat);
            hl.position.set(0, 0.44, trikeLen * 0.39);
            group.add(hl);

            return group;
        }

        const isTall = type === "SUV" || type === "VAN" || type === "TRUCK" || type === "BUS";
        const bodyH = type === "BUS" ? 0.85 : (isTall ? 0.52 : 0.46);
        const cabinH = type === "BUS" ? 0.55 : (isTall ? 0.48 : 0.4);
        const cabinLen = type === "TRUCK" ? carLength * 0.38 : (type === "VAN" || type === "BUS" ? carLength * 0.78 : carLength * 0.52);
        const cabinZ = type === "TRUCK" ? carLength * 0.22 : -carLength * 0.04;

        // Lower chassis
        const bodyGeo = new THREE.BoxGeometry(carWidth, bodyH, carLength);
        const bodyMesh = new THREE.Mesh(bodyGeo, bodyMat);
        bodyMesh.position.y = 0.22 + bodyH * 0.5;
        group.add(bodyMesh);

        // Upper cabin
        const cabinGeo = new THREE.BoxGeometry(carWidth * 0.82, cabinH, cabinLen);
        const cabinMesh = new THREE.Mesh(cabinGeo, glassMat);
        cabinMesh.position.set(0, 0.22 + bodyH + cabinH * 0.42, cabinZ);
        group.add(cabinMesh);

        // Roof cap
        const roofGeo = new THREE.BoxGeometry(carWidth * 0.76, 0.06, cabinLen * 0.84);
        const roofMesh = new THREE.Mesh(roofGeo, bodyMat);
        roofMesh.position.set(0, 0.22 + bodyH + cabinH * 0.86, cabinZ);
        group.add(roofMesh);

        if (type === "TRUCK") {
            const cargoGeo = new THREE.BoxGeometry(carWidth * 0.9, 0.56, carLength * 0.48);
            const cargoMesh = new THREE.Mesh(cargoGeo, rimMat);
            cargoMesh.position.set(0, 0.22 + bodyH + 0.26, -carLength * 0.24);
            group.add(cargoMesh);
        }

        // 4 Wheels + Rims
        const wheelGeo = new THREE.CylinderGeometry(0.22, 0.22, 0.14, 16);
        wheelGeo.rotateZ(Math.PI / 2);
        const rimGeo = new THREE.CylinderGeometry(0.12, 0.12, 0.15, 12);
        rimGeo.rotateZ(Math.PI / 2);
        const wx = carWidth * 0.48;
        const wz = carLength * 0.31;
        [[-wx, wz], [wx, wz], [-wx, -wz], [wx, -wz]].forEach(function (pos) {
            const wheel = new THREE.Mesh(wheelGeo, wheelMat);
            wheel.position.set(pos[0], 0.22, pos[1]);
            group.add(wheel);

            const rim = new THREE.Mesh(rimGeo, rimMat);
            rim.position.set(pos[0], 0.22, pos[1]);
            group.add(rim);
        });

        // Headlights (front +Z) & Taillights (rear -Z)
        const lightGeo = new THREE.BoxGeometry(carWidth * 0.22, 0.1, 0.05);
        [-carWidth * 0.3, carWidth * 0.3].forEach(function (lx) {
            const hl = new THREE.Mesh(lightGeo, headlightMat);
            hl.position.set(lx, 0.38, carLength * 0.5 + 0.01);
            group.add(hl);

            const tl = new THREE.Mesh(lightGeo, taillightMat);
            tl.position.set(lx, 0.38, -carLength * 0.5 - 0.01);
            group.add(tl);
        });

        return group;
    }

    function createLabelSprite(text, fgColor, bgColor) {
        const canvas = document.createElement("canvas");
        canvas.width = 256;
        canvas.height = 64;
        const ctx = canvas.getContext("2d");

        ctx.fillStyle = bgColor;
        ctx.fillRect(0, 0, canvas.width, canvas.height);

        ctx.strokeStyle = "rgba(255,255,255,0.18)";
        ctx.lineWidth = 2;
        ctx.strokeRect(1, 1, canvas.width - 2, canvas.height - 2);

        ctx.fillStyle = fgColor;
        ctx.font = "600 22px system-ui, -apple-system, sans-serif";
        ctx.textAlign = "center";
        ctx.textBaseline = "middle";
        ctx.fillText(text, canvas.width / 2, canvas.height / 2);

        const texture = new THREE.CanvasTexture(canvas);
        texture.needsUpdate = true;
        const material = new THREE.SpriteMaterial({ map: texture, transparent: true });
        return new THREE.Sprite(material);
    }

    function onPointerMove(event) {
        if (force2D || !renderer || interactiveMeshes.length === 0) return;

        const rect = canvasEl.getBoundingClientRect();
        pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
        pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;

        raycaster.setFromCamera(pointer, camera);
        const hits = raycaster.intersectObjects(interactiveMeshes, false);

        const hitMesh = hits.length > 0 ? hits[0].object : null;
        if (hoveredMesh && hoveredMesh !== hitMesh && hoveredMesh !== selectedMesh) {
            hoveredMesh.material.emissive.setHex(0x000000);
        }

        hoveredMesh = hitMesh;
        if (hoveredMesh) {
            if (hoveredMesh !== selectedMesh) {
                hoveredMesh.material.emissive.setHex(0x28323e);
            }
            canvasEl.style.cursor = "pointer";
            showTooltip(event.clientX, event.clientY, hoveredMesh.userData);
        } else {
            canvasEl.style.cursor = "grab";
            hideTooltip();
        }
    }

    function onCanvasClick() {
        if (force2D || !hoveredMesh) return;
        const data = hoveredMesh.userData;
        if (!data) return;

        if (data.kind === "floor" && data.floor) {
            viewMode = "floor";
            loadAndRenderFloor(data.floor.id);
            return;
        }

        if (data.kind === "slot" && data.slot) {
            if (selectedMesh && selectedMesh !== hoveredMesh) {
                selectedMesh.material.emissive.setHex(0x000000);
            }
            selectedMesh = hoveredMesh;
            selectedMesh.material.emissive.setHex(0x3a4a5e);
            renderSlotDetails(data.slot, data.sectionName);
        }
    }

    function renderSlotDetails(slot, sectionName) {
        const compatible = (slot.compatibleVehicleTypes || []).join(", ") || "None";
        const facilityId = facilityData ? facilityData.id : "";
        const canBookFuture = (slot.status === "AVAILABLE" || slot.status === "RESERVED") && facilityId;
        const reserveCta = canBookFuture
            ? '<div style="margin-top:14px;">' +
              '  <a href="reserve.html?facilityId=' + encodeURIComponent(facilityId) +
              '&floorId=' + encodeURIComponent(currentFloorId || "") +
              '&slotId=' + encodeURIComponent(slot.id) +
              '&slotNumber=' + encodeURIComponent(slot.slotNumber) +
              '" class="exp-btn active" style="width:100%;justify-content:center;text-decoration:none;">' +
              (slot.status === "RESERVED" ? "Reserve Different Time" : "Reserve This Slot") +
              '</a>' +
              '</div>'
            : "";

        const evRow = slot.hasEvCharger
            ? '<div class="slot-detail-row"><span class="slot-detail-key">EV Charger</span><span>' +
              escapeHtml(slot.chargerConnectorType || "TYPE_2") + ' · ' +
              (slot.chargingPowerKw || 7.4) + ' kW (' + escapeHtml(slot.chargerStatus || "OPERATIONAL") + ')</span></div>'
            : "";
        const accRow = slot.isAccessible
            ? '<div class="slot-detail-row"><span class="slot-detail-key">Accessibility</span><span>' +
              escapeHtml(slot.accessibilityNotes || "Accessible slot") + '</span></div>'
            : "";

        slotDetailPanelEl.innerHTML =
            '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">' +
            '  <strong style="font-size:1.15rem;">Slot ' + escapeHtml(slot.slotNumber) + '</strong>' +
            '  <span class="status-pill status-' + escapeHtml(slot.status) + '">' + escapeHtml(slot.status) + '</span>' +
            '</div>' +
            '<div class="slot-detail-row"><span class="slot-detail-key">Section</span><span>' + escapeHtml(sectionName) + '</span></div>' +
            '<div class="slot-detail-row"><span class="slot-detail-key">Slot Type</span><span>' + escapeHtml(slot.slotType) + '</span></div>' +
            '<div class="slot-detail-row"><span class="slot-detail-key">Compatible Vehicles</span><span>' + escapeHtml(compatible) + '</span></div>' +
            '<div class="slot-detail-row"><span class="slot-detail-key">Dimensions</span><span>' + slot.width + 'm × ' + slot.length + 'm</span></div>' +
            evRow +
            accRow +
            '<div id="exp-slot-schedule" style="margin-top:12px;padding:10px;border-radius:6px;background:rgba(255,255,255,0.04);font-size:0.8rem;">' +
            '  <div style="font-weight:700;color:var(--exp-amber);margin-bottom:4px;">Upcoming Reserved Times (IST)</div>' +
            '  <div id="exp-slot-schedule-body" class="exp-subtitle">Checking schedule...</div>' +
            '</div>' +
            reserveCta;

        loadExplorerSlotSchedule(slot.id);
    }

    async function loadExplorerSlotSchedule(slotId) {
        const bodyEl = document.getElementById("exp-slot-schedule-body");
        if (!bodyEl || !window.SmartParkApi) return;
        try {
            const authState = await window.SmartParkApi.getCurrentSessionUser();
            if (!authState) {
                bodyEl.textContent = "Sign in to view reserved time windows.";
                return;
            }
            const data = await window.SmartParkApi.getSlotBookedWindows(authState.session.access_token, slotId);
            const items = data.items || [];
            if (items.length === 0) {
                bodyEl.textContent = "No upcoming reservations.";
                return;
            }
            bodyEl.innerHTML = items.map(function (w) {
                const startStr = new Date(w.startTime).toLocaleString("en-IN", {
                    timeZone: "Asia/Kolkata", day: "numeric", month: "short", hour: "numeric", minute: "2-digit", hour12: true
                });
                const endStr = new Date(w.endTime).toLocaleTimeString("en-IN", {
                    timeZone: "Asia/Kolkata", hour: "numeric", minute: "2-digit", hour12: true
                });
                return '<div style="padding:2px 0;">' + escapeHtml(startStr + " – " + endStr + " IST") + '</div>';
            }).join("");
        } catch (err) {
            bodyEl.textContent = "Schedule unavailable.";
        }
    }

    function render2DOverview(floors) {
        hideOverlay();
        fallback2DEl.classList.remove("hidden");
        fallback2DEl.innerHTML =
            '<p class="exp-subtitle">2D Fallback View — Select a floor to inspect its slots.</p>' +
            '<div class="fallback-grid">' +
            floors.map(function (fl) {
                return (
                    '<button type="button" class="fallback-slot-btn" data-floor-id="' + escapeHtml(fl.id) + '">' +
                    '  <strong>Floor ' + fl.floorNumber + '</strong><br>' +
                    '  <span class="exp-subtitle">' + escapeHtml(fl.name) + '</span>' +
                    '</button>'
                );
            }).join("") +
            '</div>';

        fallback2DEl.querySelectorAll(".fallback-slot-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                viewMode = "floor";
                loadAndRenderFloor(btn.getAttribute("data-floor-id"));
            });
        });
    }

    function render2DFallback() {
        hideOverlay();
        fallback2DEl.classList.remove("hidden");
        if (!currentLayout) {
            fallback2DEl.innerHTML = '<p class="exp-subtitle">Select a floor to view its 2D layout.</p>';
            return;
        }

        const sections = currentLayout.sections || [];
        if (sections.length === 0) {
            fallback2DEl.innerHTML = '<p class="exp-subtitle">No sections or slots configured on this floor.</p>';
            return;
        }

        const notice = webglSupported
            ? "2D Layout View"
            : "WebGL is unavailable on this device. Showing 2D fallback layout.";

        fallback2DEl.innerHTML =
            '<p class="exp-subtitle" style="margin-top:0;">' + escapeHtml(notice) + '</p>' +
            sections.map(function (sec) {
                const slots = sec.slots || [];
                return (
                    '<div style="margin-bottom:20px;">' +
                    '  <h3 class="exp-section-label">' + escapeHtml(sec.name) + ' (' + slots.length + ' slots)</h3>' +
                    '  <div class="fallback-grid">' +
                    slots.map(function (s) {
                        return (
                            '<button type="button" class="fallback-slot-btn" data-slot-id="' + escapeHtml(s.id) + '">' +
                            '  <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">' +
                            '    <strong>' + escapeHtml(s.slotNumber) + '</strong>' +
                            '    <span class="status-pill status-' + escapeHtml(s.status) + '">' + escapeHtml(s.status) + '</span>' +
                            '  </div>' +
                            '  <span class="exp-subtitle">' + escapeHtml(s.slotType) + '</span>' +
                            '</button>'
                        );
                    }).join("") +
                    '  </div>' +
                    '</div>'
                );
            }).join("");

        fallback2DEl.querySelectorAll(".fallback-slot-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                const slotId = btn.getAttribute("data-slot-id");
                sections.forEach(function (sec) {
                    (sec.slots || []).forEach(function (s) {
                        if (s.id === slotId) {
                            renderSlotDetails(s, sec.name);
                        }
                    });
                });
            });
        });
    }

    function showTooltip(clientX, clientY, data) {
        if (!data) return;
        if (data.kind === "floor" && data.floor) {
            tooltipEl.textContent = "Floor " + data.floor.floorNumber + " — " + data.floor.name + " (Click to open)";
        } else if (data.kind === "slot" && data.slot) {
            tooltipEl.textContent = "Slot " + data.slot.slotNumber + " • " + data.slot.slotType + " • " + data.slot.status;
        } else {
            return;
        }
        tooltipEl.style.left = (clientX + 14) + "px";
        tooltipEl.style.top = (clientY + 14) + "px";
        tooltipEl.classList.remove("hidden");
    }

    function hideTooltip() {
        tooltipEl.classList.add("hidden");
    }

    function showOverlay(message) {
        overlayTextEl.textContent = message;
        overlayEl.classList.remove("hidden");
    }

    function hideOverlay() {
        overlayEl.classList.add("hidden");
    }

    function resetCamera() {
        if (!camera || !controls) return;
        camera.position.copy(defaultCameraPos);
        controls.target.copy(defaultTarget);
        controls.update();
    }

    function onWindowResize() {
        if (!renderer || !camera || !viewportEl) return;
        const width = viewportEl.clientWidth || 800;
        const height = viewportEl.clientHeight || 600;
        camera.aspect = width / height;
        camera.updateProjectionMatrix();
        renderer.setSize(width, height, false);
    }

    function animate() {
        animFrameId = requestAnimationFrame(animate);
        if (controls) {
            controls.update();
        }
        if (renderer && scene && camera) {
            renderer.render(scene, camera);
        }
    }

    function clearGroup(group) {
        if (!group) return;
        while (group.children.length > 0) {
            const child = group.children[0];
            group.remove(child);
            disposeObject(child);
        }
    }

    function disposeObject(obj) {
        if (obj.children) {
            for (let i = obj.children.length - 1; i >= 0; i--) {
                disposeObject(obj.children[i]);
            }
        }
        if (obj.geometry) {
            obj.geometry.dispose();
        }
        if (obj.material) {
            const materials = Array.isArray(obj.material) ? obj.material : [obj.material];
            materials.forEach(function (mat) {
                if (mat.map) {
                    mat.map.dispose();
                }
                mat.dispose();
            });
        }
    }

    function disposeAll() {
        if (animFrameId != null) {
            cancelAnimationFrame(animFrameId);
        }
        window.removeEventListener("resize", onWindowResize);
        canvasEl.removeEventListener("pointermove", onPointerMove);
        canvasEl.removeEventListener("pointerleave", hideTooltip);
        canvasEl.removeEventListener("click", onCanvasClick);
        clearGroup(contentGroup);
        if (controls) controls.dispose();
        if (renderer) renderer.dispose();
    }

    function updateUrlFloorParam(floorId) {
        const url = new URL(window.location.href);
        url.searchParams.set("floorId", floorId);
        window.history.replaceState({}, "", url.toString());
    }

    async function loadNavigationRoute(slotId, accessibleOnly) {
        try {
            const route = await window.SmartParkApi.getNavigationRoute(slotId, accessibleOnly);
            if (!route.available) {
                viewMode = "overview";
                renderBuildingOverview();
                slotDetailPanelEl.innerHTML =
                    '<p class="exp-subtitle" style="margin:0;">' + escapeHtml(route.message) + '</p>';
                return;
            }
            if (route.destinationFloorId) {
                viewMode = "floor";
                await loadAndRenderFloor(route.destinationFloorId);
            }
            renderNavigationPath3D(route);
        } catch (err) {
            console.error("[SmartPark3D] Navigation error:", err);
        }
    }

    function renderNavigationPath3D(route) {
        const floorWaypoints = (route.waypoints || []).filter(function (w) {
            return w.floorId === currentFloorId;
        });
        if (floorWaypoints.length >= 2 && contentGroup && !force2D && webglSupported) {
            const points = floorWaypoints.map(function (w) {
                return new THREE.Vector3(Number(w.posX), Number(w.posY) + 0.35, Number(w.posZ));
            });
            const lineGeo = new THREE.BufferGeometry().setFromPoints(points);
            const lineMat = new THREE.LineBasicMaterial({ color: 0x38bdf8 });
            contentGroup.add(new THREE.Line(lineGeo, lineMat));

            points.forEach(function (pt, idx) {
                const markerGeo = new THREE.SphereGeometry(idx === points.length - 1 ? 0.35 : 0.2, 12, 12);
                const markerMat = new THREE.MeshBasicMaterial({
                    color: idx === points.length - 1 ? 0x2ea064 : 0x38bdf8
                });
                const marker = new THREE.Mesh(markerGeo, markerMat);
                marker.position.copy(pt);
                contentGroup.add(marker);
            });
        }

        const stepsHtml = (route.instructions || []).map(function (step) {
            return '<li style="margin-bottom:6px;">' + escapeHtml(step) + '</li>';
        }).join("");

        slotDetailPanelEl.innerHTML =
            '<div style="margin-bottom:10px;"><strong>Indoor Navigation</strong>' +
            ' <span class="badge">' + route.totalDistance + ' m</span></div>' +
            '<ol style="padding-left:18px;margin:0 0 12px;font-size:0.86rem;">' + stepsHtml + '</ol>' +
            '<button id="reset-nav-btn" type="button" class="exp-btn" style="width:100%;justify-content:center;">Reset Navigation</button>';

        const resetBtn = document.getElementById("reset-nav-btn");
        if (resetBtn) {
            resetBtn.addEventListener("click", function () {
                if (currentFloorId) loadAndRenderFloor(currentFloorId);
            });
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
