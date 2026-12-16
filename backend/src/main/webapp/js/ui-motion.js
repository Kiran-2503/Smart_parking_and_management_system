(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        initHeaderScroll();
        initMobileNav();
        initInteractiveTitles();
        initScrollReveals();
    });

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
})();
