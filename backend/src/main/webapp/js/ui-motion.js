(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        initHeaderScroll();
        initMobileNav();
        initInteractiveTitles();
        initScrollReveals();
        initInteractiveCards();
        initButtonPop();
        initNotificationBell();
        initDynamicAnimations();
        initScrollProgress();
        initSiteFooter();
    });

    function initScrollProgress() {
        if (!document.querySelector(".site-header") || document.body.classList.contains("explorer-body")) return;
        var bar = document.createElement("div");
        bar.className = "sp-scroll-progress";
        bar.setAttribute("aria-hidden", "true");
        document.body.appendChild(bar);
        var update = function () {
            var doc = document.documentElement;
            var max = doc.scrollHeight - window.innerHeight;
            bar.style.width = max > 0 ? Math.min(100, (window.scrollY / max) * 100).toFixed(1) + "%" : "0%";
        };
        update();
        window.addEventListener("scroll", update, { passive: true });
    }

    function initSiteFooter() {
        if (document.body.classList.contains("explorer-body") || document.querySelector(".sp-footer") || !document.querySelector(".site-header")) return;
        var footer = document.createElement("footer");
        footer.className = "sp-footer";
        footer.innerHTML =
            '<div class="sp-footer-inner">' +
            '  <div><strong>SmartPark</strong> · Interactive 3D Location-Based Smart Parking Management System</div>' +
            '  <div class="sp-footer-links">' +
            '    <a href="discover.html">Discover Parking</a>' +
            '    <a href="notifications.html">Notifications</a>' +
            '    <a href="login.html">Portal Sign In</a>' +
            '  </div>' +
            '</div>';
        document.body.appendChild(footer);
    }

    window.SmartParkToast = {
        show: function (message, type) {
            var container = document.querySelector(".sp-toast-container");
            if (!container) {
                container = document.createElement("div");
                container.className = "sp-toast-container";
                document.body.appendChild(container);
            }
            var toast = document.createElement("div");
            toast.className = "sp-toast " + (type || "success");
            toast.textContent = message;
            container.appendChild(toast);
            setTimeout(function () {
                toast.remove();
            }, 3200);
        }
    };

    function initDynamicAnimations() {
        var reduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        if (reduced || typeof MutationObserver === "undefined" || !document.body) return;

        var observer = new MutationObserver(function (mutations) {
            mutations.forEach(function (m) {
                m.addedNodes.forEach(function (node) {
                    if (node.nodeType !== 1) return;
                    if (node.classList && (node.classList.contains("facility-card") || node.classList.contains("card") || node.classList.contains("slot-detail-card"))) {
                        node.classList.add("sp-dynamic-in");
                    }
                    if (node.querySelectorAll) {
                        var cards = node.querySelectorAll(".facility-card, .card, .slot-detail-card");
                        cards.forEach(function (c, idx) {
                            c.style.animationDelay = Math.min(idx * 45, 270) + "ms";
                            c.classList.add("sp-dynamic-in");
                        });
                    }
                });

                if (m.type === "characterData" || (m.target && m.target.classList && m.target.classList.contains("stat-value"))) {
                    var statEl = m.target.nodeType === 3 ? m.target.parentElement : m.target;
                    if (statEl && statEl.classList && statEl.classList.contains("stat-value") && !statEl.dataset.spCounted) {
                        var raw = (statEl.textContent || "").trim();
                        if (/^\d+$/.test(raw)) {
                            var targetNum = parseInt(raw, 10);
                            if (targetNum > 0 && targetNum <= 99999) {
                                statEl.dataset.spCounted = "1";
                                animateCount(statEl, targetNum);
                            }
                        }
                    }
                }
            });
        });

        observer.observe(document.body, { childList: true, subtree: true, characterData: true });
    }

    function animateCount(el, target) {
        var duration = 420;
        var start = performance.now();
        function step(now) {
            var p = Math.min(1, (now - start) / duration);
            var eased = 1 - Math.pow(1 - p, 3);
            el.textContent = String(Math.round(target * eased));
            if (p < 1) {
                requestAnimationFrame(step);
            } else {
                el.textContent = String(target);
            }
        }
        requestAnimationFrame(step);
    }

    async function initNotificationBell() {
        var actions = document.querySelector(".site-header .nav-actions");
        if (!actions || !window.SmartParkApi || typeof window.SmartParkApi.getCurrentSessionUser !== "function") return;
        if (actions.querySelector(".sp-notif-bell")) return;
        try {
            var authState = await window.SmartParkApi.getCurrentSessionUser();
            if (!authState || !authState.session) return;
            var data = await window.SmartParkApi.listNotifications(authState.session.access_token);
            var unread = Number(data && data.unreadCount) || 0;
            var bell = document.createElement("a");
            bell.href = "notifications.html";
            bell.className = "btn btn-outline sp-notif-bell";
            bell.style.padding = "7px 12px";
            bell.setAttribute("aria-label", "Notifications (" + unread + " unread)");
            bell.innerHTML =
                '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
                '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"></path>' +
                '<path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"></path>' +
                '</svg>' +
                (unread > 0 ? '<span class="badge" style="background:var(--color-accent);padding:1px 6px;font-size:0.72rem;">' + unread + '</span>' : '');
            actions.insertBefore(bell, actions.firstChild);
        } catch (err) {
            // Silently ignore if notifications unavailable
        }
    }

    function initHeaderScroll() {
        var header = document.querySelector(".site-header");
        if (!header) return;
        var onScroll = function () {
            if (window.scrollY > 8) {
                header.classList.add("is-scrolled");
            } else {
                header.classList.remove("is-scrolled");
            }
        };
        onScroll();
        window.addEventListener("scroll", onScroll, { passive: true });
    }

    function initMobileNav() {
        var headerInner = document.querySelector(".site-header .header-inner");
        var navLinks = headerInner ? headerInner.querySelector(".nav-links") : null;
        if (!headerInner || !navLinks) return;
        if (headerInner.querySelector(".sp-mobile-nav-toggle")) return;

        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "sp-mobile-nav-toggle";
        btn.setAttribute("aria-label", "Toggle navigation menu");
        btn.setAttribute("aria-expanded", "false");
        btn.innerHTML =
            '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
            '<line x1="3" y1="6" x2="21" y2="6"></line>' +
            '<line x1="3" y1="12" x2="21" y2="12"></line>' +
            '<line x1="3" y1="18" x2="21" y2="18"></line>' +
            "</svg>";

        btn.addEventListener("click", function () {
            var isOpen = navLinks.classList.toggle("is-open");
            btn.setAttribute("aria-expanded", isOpen ? "true" : "false");
        });

        var actions = headerInner.querySelector(".nav-actions");
        if (actions) {
            headerInner.insertBefore(btn, actions);
        } else {
            headerInner.appendChild(btn);
        }
    }

    function initInteractiveTitles() {
        var titles = document.querySelectorAll(".sp-interactive-title");
        titles.forEach(function (el) {
            if (el.dataset.spInitialized === "1") return;
            el.dataset.spInitialized = "1";

            var nodes = Array.prototype.slice.call(el.childNodes);
            nodes.forEach(function (node) {
                if (node.nodeType === Node.TEXT_NODE) {
                    var text = node.textContent;
                    if (!text || !text.trim()) return;
                    var frag = document.createDocumentFragment();
                    var parts = text.split(/(\s+)/);
                    parts.forEach(function (part) {
                        if (!part) return;
                        if (/^\s+$/.test(part)) {
                            frag.appendChild(document.createTextNode(part));
                        } else {
                            var span = document.createElement("span");
                            span.className = "sp-title-word";
                            span.textContent = part;
                            frag.appendChild(span);
                        }
                    });
                    el.replaceChild(frag, node);
                }
            });
        });
    }

    function initScrollReveals() {
        var targets = document.querySelectorAll(".sp-reveal");
        if (!targets.length) return;

        var reduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        if (reduced || typeof IntersectionObserver === "undefined") {
            targets.forEach(function (el) {
                el.classList.add("is-visible");
            });
            return;
        }

        var observer = new IntersectionObserver(
            function (entries) {
                entries.forEach(function (entry) {
                    if (entry.isIntersecting) {
                        entry.target.classList.add("is-visible");
                        observer.unobserve(entry.target);
                    }
                });
            },
            { threshold: 0.08, rootMargin: "0px 0px -24px 0px" }
        );

        targets.forEach(function (el) {
            observer.observe(el);
        });
    }

    function initInteractiveCards() {
        var reduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        if (reduced) return;

        document.querySelectorAll(".hero-card").forEach(function (hero) {
            hero.addEventListener("pointermove", function (e) {
                var rect = hero.getBoundingClientRect();
                var x = ((e.clientX - rect.left) / rect.width - 0.5) * 2;
                var y = ((e.clientY - rect.top) / rect.height - 0.5) * 2;
                hero.style.transform = "perspective(1200px) rotateX(" + (-y * 0.8).toFixed(2) + "deg) rotateY(" + (x * 0.8).toFixed(2) + "deg)";
            });
            hero.addEventListener("pointerleave", function () {
                hero.style.transform = "";
            });
        });
    }

    function initButtonPop() {
        document.addEventListener("click", function (e) {
            var btn = e.target.closest(".btn");
            if (!btn || btn.disabled) return;
            var icon = btn.querySelector("svg, i");
            if (icon && typeof icon.animate === "function") {
                icon.animate(
                    [{ transform: "scale(1)" }, { transform: "scale(1.22) rotate(-6deg)" }, { transform: "scale(1)" }],
                    { duration: 240, easing: "ease-out" }
                );
            }
        });
    }
})();
