import * as THREE from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";

(function () {
    "use strict";

    let scene = null;
    let camera = null;
    let renderer = null;
    let controls = null;
    let vehicleGroup = null;
    let evRing = null;
    let autoRotate = true;
    let currentState = {
        vehicleType: "CAR",
        color: "Teal",
        isEv: false,
        label: "SMARTPARK GARAGE"
    };

    const COLOR_MAP = {
        white: 0xf4f4f6,
        silver: 0xcbd5e1,
        grey: 0x64748b,
        gray: 0x64748b,
        black: 0x1e293b,
        red: 0xc83e1b,
        crimson: 0xb91c1c,
        maroon: 0x7f1d1d,
        blue: 0x2563eb,
        navy: 0x1e3a8a,
        teal: 0x0f6b5e,
        green: 0x15803d,
        yellow: 0xe69f00,
        amber: 0xe69f00,
        gold: 0xd97706,
        orange: 0xea580c,
        brown: 0x78350f
    };

    document.addEventListener("DOMContentLoaded", function () {
        const canvas = document.getElementById("vehicle-3d-canvas");
        if (!canvas) return;
        initScene(canvas);

        const toggleBtn = document.getElementById("vehicle-3d-rotate-btn");
        if (toggleBtn) {
            toggleBtn.addEventListener("click", function () {
                autoRotate = !autoRotate;
                if (controls) controls.autoRotate = autoRotate;
                toggleBtn.textContent = autoRotate ? "Pause Spin" : "Spin 3D";
            });
        }
    });

    function parsePaintColor(colorStr) {
        if (!colorStr) return 0x0f6b5e;
        const clean = String(colorStr).trim().toLowerCase();
        if (/^#[0-9a-f]{6}$/i.test(clean)) {
            return parseInt(clean.slice(1), 16);
        }
        for (const key of Object.keys(COLOR_MAP)) {
            if (clean.includes(key)) {
                return COLOR_MAP[key];
            }
        }
        return 0xc83e1b;
    }

    function initScene(canvas) {
        try {
            renderer = new THREE.WebGLRenderer({ canvas: canvas, antialias: true, alpha: true });
        } catch (err) {
            console.warn("[Vehicle3D] WebGL unavailable:", err);
            return;
        }

        const width = canvas.clientWidth || 420;
        const height = canvas.clientHeight || 300;
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
        renderer.setSize(width, height, false);

        scene = new THREE.Scene();

        camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
        camera.position.set(4.2, 2.5, 4.6);

        controls = new OrbitControls(camera, renderer.domElement);
        controls.enableDamping = true;
        controls.dampingFactor = 0.08;
        controls.enablePan = false;
        controls.minDistance = 2.8;
        controls.maxDistance = 9;
        controls.maxPolarAngle = Math.PI / 2 - 0.06;
        controls.autoRotate = autoRotate;
        controls.autoRotateSpeed = 1.6;
        controls.target.set(0, 0.55, 0);

        scene.add(new THREE.AmbientLight(0xffffff, 0.95));
        const keyLight = new THREE.DirectionalLight(0xfff7e6, 1.3);
        keyLight.position.set(5, 8, 5);
        scene.add(keyLight);
        const rimLight = new THREE.DirectionalLight(0x5eead4, 0.55);
        rimLight.position.set(-5, 4, -5);
        scene.add(rimLight);

        // Turntable platform
        const padGeo = new THREE.CylinderGeometry(2.45, 2.55, 0.14, 48);
        const padMat = new THREE.MeshStandardMaterial({ color: 0x1e242c, roughness: 0.5, metalness: 0.35 });
        const pad = new THREE.Mesh(padGeo, padMat);
        pad.position.y = -0.07;
        scene.add(pad);

        const ringGeo = new THREE.RingGeometry(2.2, 2.32, 48);
        ringGeo.rotateX(-Math.PI / 2);
        const ringMat = new THREE.MeshBasicMaterial({ color: 0xe69f00, side: THREE.DoubleSide });
        evRing = new THREE.Mesh(ringGeo, ringMat);
        evRing.position.y = 0.01;
        scene.add(evRing);

        vehicleGroup = new THREE.Group();
        scene.add(vehicleGroup);

        rebuildVehicleMesh();
        window.addEventListener("resize", handleResize);
        animate();
    }

    function handleResize() {
        if (!renderer || !camera) return;
        const canvas = renderer.domElement;
        const parent = canvas.parentElement;
        if (!parent) return;
        const w = parent.clientWidth;
        const h = parent.clientHeight;
        if (w <= 0 || h <= 0) return;
        camera.aspect = w / h;
        camera.updateProjectionMatrix();
        renderer.setSize(w, h, false);
    }

    function clearGroup(group) {
        while (group.children.length > 0) {
            const child = group.children[0];
            group.remove(child);
            if (child.geometry) child.geometry.dispose();
            if (child.material) {
                if (Array.isArray(child.material)) {
                    child.material.forEach(function (m) { m.dispose(); });
                } else {
                    child.material.dispose();
                }
            }
        }
    }

    function rebuildVehicleMesh() {
        if (!vehicleGroup) return;
        clearGroup(vehicleGroup);

        const type = String(currentState.vehicleType || "CAR").toUpperCase();
        const paint = parsePaintColor(currentState.color);
        const isEv = Boolean(currentState.isEv) || type === "EV";

        if (evRing) {
            evRing.material.color.setHex(isEv ? 0x159b91 : 0xe69f00);
        }

        const bodyMat = new THREE.MeshStandardMaterial({ color: paint, roughness: 0.28, metalness: 0.45 });
        const glassMat = new THREE.MeshStandardMaterial({ color: 0x111827, roughness: 0.12, metalness: 0.85 });
        const wheelMat = new THREE.MeshStandardMaterial({ color: 0x111317, roughness: 0.85, metalness: 0.2 });
        const rimMat = new THREE.MeshStandardMaterial({ color: 0xe2e8f0, roughness: 0.25, metalness: 0.8 });
        const hlMat = new THREE.MeshStandardMaterial({ color: 0xfffbeb, emissive: 0xfef08a, emissiveIntensity: 0.8 });
        const tlMat = new THREE.MeshStandardMaterial({ color: 0xef4444, emissive: 0xdc2626, emissiveIntensity: 0.8 });

        if (type === "TWO_WHEELER") {
            const frame = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.42, 1.75), bodyMat);
            frame.position.set(0, 0.48, 0);
            vehicleGroup.add(frame);

            const seat = new THREE.Mesh(new THREE.BoxGeometry(0.36, 0.14, 0.72), glassMat);
            seat.position.set(0, 0.74, -0.15);
            vehicleGroup.add(seat);

            const visor = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.34, 0.26), glassMat);
            visor.position.set(0, 0.85, 0.56);
            vehicleGroup.add(visor);

            const wGeo = new THREE.CylinderGeometry(0.28, 0.28, 0.14, 20);
            wGeo.rotateZ(Math.PI / 2);
            [0.62, -0.62].forEach(function (wz) {
                const w = new THREE.Mesh(wGeo, wheelMat);
                w.position.set(0, 0.28, wz);
                vehicleGroup.add(w);
            });
        } else {
            const isTall = type === "SUV" || type === "VAN" || type === "TRUCK";
            const w = type === "TRUCK" ? 1.85 : 1.68;
            const len = type === "TRUCK" || type === "VAN" ? 3.55 : (type === "SUV" ? 3.35 : 3.15);
            const bodyH = isTall ? 0.62 : 0.48;
            const cabinH = isTall ? 0.54 : 0.42;

            const chassis = new THREE.Mesh(new THREE.BoxGeometry(w, bodyH, len), bodyMat);
            chassis.position.set(0, 0.26 + bodyH / 2, 0);
            vehicleGroup.add(chassis);

            const cabinLen = type === "TRUCK" ? len * 0.4 : (type === "VAN" ? len * 0.74 : len * 0.54);
            const cabinZ = type === "TRUCK" ? len * 0.2 : -len * 0.04;
            const cabin = new THREE.Mesh(new THREE.BoxGeometry(w * 0.84, cabinH, cabinLen), glassMat);
            cabin.position.set(0, 0.26 + bodyH + cabinH / 2 - 0.02, cabinZ);
            vehicleGroup.add(cabin);

            const roof = new THREE.Mesh(new THREE.BoxGeometry(w * 0.78, 0.06, cabinLen * 0.84), bodyMat);
            roof.position.set(0, 0.26 + bodyH + cabinH, cabinZ);
            vehicleGroup.add(roof);

            if (type === "TRUCK") {
                const bed = new THREE.Mesh(new THREE.BoxGeometry(w * 0.9, 0.36, len * 0.44), glassMat);
                bed.position.set(0, 0.26 + bodyH + 0.16, -len * 0.24);
                vehicleGroup.add(bed);
            }

            const wheelGeo = new THREE.CylinderGeometry(0.28, 0.28, 0.18, 20);
            wheelGeo.rotateZ(Math.PI / 2);
            const rimGeo = new THREE.CylinderGeometry(0.15, 0.15, 0.19, 14);
            rimGeo.rotateZ(Math.PI / 2);
            const wx = w * 0.48;
            const wz = len * 0.32;
            [[-wx, wz], [wx, wz], [-wx, -wz], [wx, -wz]].forEach(function (pos) {
                const wheel = new THREE.Mesh(wheelGeo, wheelMat);
                wheel.position.set(pos[0], 0.28, pos[1]);
                vehicleGroup.add(wheel);

                const rim = new THREE.Mesh(rimGeo, rimMat);
                rim.position.set(pos[0], 0.28, pos[1]);
                vehicleGroup.add(rim);
            });

            const lGeo = new THREE.BoxGeometry(w * 0.22, 0.11, 0.06);
            [-w * 0.3, w * 0.3].forEach(function (lx) {
                const hl = new THREE.Mesh(lGeo, hlMat);
                hl.position.set(lx, 0.26 + bodyH * 0.55, len * 0.5 + 0.01);
                vehicleGroup.add(hl);

                const tl = new THREE.Mesh(lGeo, tlMat);
                tl.position.set(lx, 0.26 + bodyH * 0.55, -len * 0.5 - 0.01);
                vehicleGroup.add(tl);
            });
        }

        const badge = document.getElementById("vehicle-3d-badge");
        if (badge) {
            badge.textContent = (currentState.label || type) + (isEv ? " • EV" : "");
        }
    }

    function animate() {
        requestAnimationFrame(animate);
        if (controls) controls.update();
        if (renderer && scene && camera) {
            renderer.render(scene, camera);
        }
    }

    window.SmartParkVehicle3D = {
        update(state) {
            currentState = Object.assign({}, currentState, state || {});
            rebuildVehicleMesh();
        }
    };
})();
