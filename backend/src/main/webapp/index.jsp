<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>SmartPark — Discover. Explore. Park.</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;600&family=Plus+Jakarta+Sans:wght@400;500;600;700&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/app.css">
    <script src="https://unpkg.com/lucide@latest"></script>
    <script src="js/ui-motion.js" defer></script>
</head>
<body>
    <header class="site-header">
        <div class="header-inner">
            <a href="discover.html" class="brand">
                <span class="brand-mark"><i data-lucide="square-parking" size="18"></i></span>
                <span>SmartPark</span>
            </a>
            <nav class="nav-links" aria-label="Primary">
                <a href="discover.html">Discover Parking</a>
                <a href="login.html">Sign In</a>
                <a href="register.html">Create Account</a>
            </nav>
            <div class="nav-actions">
                <a href="discover.html" class="btn btn-primary">Explore Facilities</a>
            </div>
        </div>
    </header>

    <main class="container">
        <section class="hero-card sp-hero-dark sp-reveal">
            <div class="sp-eyebrow">Interactive 3D Location-Based Parking</div>
            <h1 class="sp-display-title sp-interactive-title">
                Architecture Meets <span class="sp-title-accent">Intelligent</span> Parking
            </h1>
            <p class="subtitle" style="max-width:60ch;font-size:1.05rem;">
                Discover approved parking facilities on a live map, inspect multi-storey 3D floor layouts with Three.js, reserve compatible slots, and navigate seamlessly with QR digital passes.
            </p>
            <div style="display:flex;gap:12px;flex-wrap:wrap;margin-top:26px;">
                <a href="discover.html" class="btn btn-accent">
                    <i data-lucide="compass" size="17"></i>
                    <span>Discover Parking</span>
                </a>
                <a href="login.html" class="btn btn-primary">
                    <i data-lucide="log-in" size="17"></i>
                    <span>Sign In to Portal</span>
                </a>
                <a href="register.html" class="btn btn-outline">
                    <i data-lucide="user-plus" size="17"></i>
                    <span>Register Account</span>
                </a>
            </div>
        </section>

        <section class="grid-3 sp-reveal">
            <article class="card nl-tile-primary">
                <span class="badge" style="margin-bottom:12px;">Customer Experience</span>
                <h2 class="sp-section-title" style="font-size:1.35rem;margin-bottom:8px;">3D Discovery &amp; Booking</h2>
                <p class="subtitle">Filter by EV charging, accessibility, and distance. Inspect real-time slot geometry in 3D and receive a verifiable QR pass.</p>
                <div style="margin-top:16px;">
                    <a href="discover.html" class="btn btn-primary">Browse Map</a>
                </div>
            </article>

            <article class="card nl-tile-secondary">
                <span class="badge" style="margin-bottom:12px;">Facility Owners</span>
                <h2 class="sp-section-title" style="font-size:1.35rem;margin-bottom:8px;">Structure &amp; QR Gate Control</h2>
                <p class="subtitle">Manage buildings, floors, sections, and 3D slot coordinates, scan customer QR passes at entry/exit, and track revenue analytics.</p>
                <div style="margin-top:16px;">
                    <a href="login.html" class="btn btn-outline">Owner Sign In</a>
                </div>
            </article>

            <article class="card nl-tile-accent">
                <span class="badge" style="margin-bottom:12px;">Platform Status</span>
                <h2 class="sp-section-title" style="font-size:1.35rem;margin-bottom:8px;">Live Backend Telemetry</h2>
                <p class="subtitle">Powered by Java 21 Servlets, HikariCP, Supabase PostgreSQL, and Three.js spatial rendering.</p>
                <div style="margin-top:16px;">
                    <a href="<%= request.getContextPath() %>/api/health" class="btn btn-outline sp-mono">/api/health</a>
                </div>
            </article>
        </section>

        <section class="sp-reveal" style="margin-top:34px;">
            <div style="display:flex;justify-content:space-between;align-items:baseline;flex-wrap:wrap;gap:10px;margin-bottom:16px;">
                <h2 class="sp-section-title sp-interactive-title">How <span class="sp-title-accent">SmartPark</span> Works</h2>
                <span class="subtitle">Three steps from street search to automated gate entry</span>
            </div>
            <div class="grid-3">
                <article class="card nl-tile-blue">
                    <div class="sp-step-num">01</div>
                    <h3 style="margin:0 0 8px;">Discover on Live Map</h3>
                    <p class="subtitle">Filter approved facilities by distance, EV chargers, accessibility, and real-time slot counts.</p>
                </article>
                <article class="card nl-tile-secondary">
                    <div class="sp-step-num">02</div>
                    <h3 style="margin:0 0 8px;">Explore Floor in 3D</h3>
                    <p class="subtitle">Switch floors in our Three.js cutaway viewer, inspect parked cars, and check upcoming reserved times.</p>
                </article>
                <article class="card nl-tile-primary">
                    <div class="sp-step-num">03</div>
                    <h3 style="margin:0 0 8px;">Book &amp; Scan QR Pass</h3>
                    <p class="subtitle">Reserve your compatible slot, pay securely, and scan your digital QR pass at the facility gate.</p>
                </article>
            </div>
        </section>
    </main>

    <script>
        document.addEventListener("DOMContentLoaded", function () {
            if (window.lucide) lucide.createIcons();
        });
    </script>
</body>
</html>
