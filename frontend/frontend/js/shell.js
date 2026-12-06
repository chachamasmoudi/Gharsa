(() => {
    const STORAGE_KEY = "gharsa_sidebar_collapsed";
    const root = document.documentElement;

    const readCollapsed = () => {
        try {
            return localStorage.getItem(STORAGE_KEY) === "true";
        } catch {
            return false;
        }
    };

    const writeCollapsed = (collapsed) => {
        try {
            localStorage.setItem(STORAGE_KEY, collapsed ? "true" : "false");
        } catch {
            // ignore storage errors
        }
    };

    // Apply immediately to prevent layout flicker
    if (readCollapsed()) {
        root.classList.add("sidebar-collapsed");
    }

    const translateUserRole = (role) => {
        switch (String(role || "").trim().toUpperCase()) {
            case "FARMER":
                return "Agriculteur";
            case "ADMIN":
                return "Administrateur";
            default:
                return "Utilisateur";
        }
    };

    const hydrateTopbar = () => {
        const dateEl = document.getElementById("currentDate");
        if (dateEl) {
            dateEl.textContent = new Intl.DateTimeFormat("fr-FR", {
                weekday: "short",
                day: "numeric",
                month: "short",
                year: "numeric"
            }).format(new Date());
        }

        let user = {};
        try {
            user = JSON.parse(sessionStorage.getItem("gharsa_user") || "{}") || {};
        } catch {
            user = {};
        }

        const displayName = user.fullName || user.name || user.email || "Utilisateur";
        const firstName = String(displayName).trim().split(/\s+/)[0] || "G";
        const initial = firstName.charAt(0).toUpperCase() || "G";

        const avatarEl = document.getElementById("userAvatar");
        const nameEl = document.getElementById("userName");
        const roleEl = document.getElementById("userRole");

        if (avatarEl) avatarEl.textContent = initial;
        if (nameEl) nameEl.textContent = displayName;
        if (roleEl) roleEl.textContent = translateUserRole(user.role);
    };

    const initShell = () => {
        hydrateTopbar();
        const sidebar = document.getElementById("sidebar");
        if (!sidebar) return;

        const toggleButton = document.getElementById("sidebarToggle");
        const menuButton = document.getElementById("mobileMenu");

        let backdrop = document.getElementById("sidebarBackdrop");
        if (!backdrop) {
            backdrop = document.createElement("div");
            backdrop.id = "sidebarBackdrop";
            backdrop.className = "sidebar-backdrop";
            backdrop.setAttribute("aria-hidden", "true");
            sidebar.insertAdjacentElement("afterend", backdrop);
        }

        // Ensure accessible tooltips when collapsed
        sidebar.querySelectorAll(".nav-link").forEach((link) => {
            if (!link.getAttribute("title")) {
                const labelSpan = link.querySelector("span:not(.nav-icon)");
                const labelText = labelSpan ? labelSpan.textContent.trim() : link.textContent.trim();
                if (labelText) link.setAttribute("title", labelText);
            }
        });

        const syncToggleMeta = () => {
            const collapsed = root.classList.contains("sidebar-collapsed");
            if (toggleButton) {
                toggleButton.setAttribute("aria-expanded", String(!collapsed));
                toggleButton.setAttribute(
                    "aria-label",
                    collapsed ? "Déplier la barre latérale" : "Réduire la barre latérale"
                );
                toggleButton.setAttribute(
                    "title",
                    collapsed ? "Déplier le menu" : "Réduire le menu"
                );
            }
        };

        syncToggleMeta();

        if (toggleButton) {
            toggleButton.addEventListener("click", () => {
                const nextCollapsed = !root.classList.contains("sidebar-collapsed");
                root.classList.toggle("sidebar-collapsed", nextCollapsed);
                writeCollapsed(nextCollapsed);
                syncToggleMeta();
            });
        }

        const closeMobileDrawer = () => {
            sidebar.classList.remove("open");
            backdrop.classList.remove("is-visible");
            if (menuButton) menuButton.setAttribute("aria-expanded", "false");
        };

        if (menuButton) {
            menuButton.addEventListener("click", (event) => {
                event.stopPropagation();
                const isOpen = sidebar.classList.toggle("open");
                backdrop.classList.toggle("is-visible", isOpen);
                menuButton.setAttribute("aria-expanded", String(isOpen));
            });
        }

        backdrop.addEventListener("click", closeMobileDrawer);

        document.addEventListener("click", (event) => {
            if (
                window.innerWidth <= 800 &&
                sidebar.classList.contains("open") &&
                !sidebar.contains(event.target) &&
                (!menuButton || !menuButton.contains(event.target))
            ) {
                closeMobileDrawer();
            }
        });

        document.addEventListener("keydown", (event) => {
            if (event.key === "Escape" && sidebar.classList.contains("open")) {
                closeMobileDrawer();
            }
        });

        sidebar.querySelectorAll("a.nav-link").forEach((link) => {
            link.addEventListener("click", closeMobileDrawer);
        });

        window.addEventListener("resize", () => {
            if (window.innerWidth > 800) closeMobileDrawer();
        });
    };

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", initShell);
    } else {
        initShell();
    }
})();
