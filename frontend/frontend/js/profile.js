document.addEventListener("DOMContentLoaded", async () => {
    const API = window.GharsaAPI;

    if (!API || !API.request || !API.getToken()) {
        window.location.href = "index.html";
        return;
    }

    const $ = id => document.getElementById(id);

    $("logoutButton").addEventListener("click", () => API.logout());
    $("profileLogoutBtn").addEventListener("click", () => API.logout());

    function showMessage(text) {
        $("profileMessage").textContent = text;
        $("profileMessage").hidden = false;
    }

    function translateRole(role) {
        switch (String(role || "").trim().toUpperCase()) {
            case "FARMER":
                return "Agriculteur";
            case "ADMIN":
                return "Administrateur";
            default:
                return "Utilisateur";
        }
    }

    let storedUser = {};

    try {
        storedUser = JSON.parse(sessionStorage.getItem("gharsa_user") || "{}");
    } catch {
        storedUser = {};
    }

    const initialName = storedUser.fullName || storedUser.name || "Utilisateur Gharsa";
    const initialEmail = storedUser.email || "Non renseigné";
    const initialRole = translateRole(storedUser.role);

    $("profileName").textContent = initialName;
    $("profileEmail").textContent = initialEmail;
    $("profileAvatar").textContent = initialName.trim().charAt(0).toUpperCase() || "G";
    $("profileRoleBadge").textContent = initialRole;
    $("detailRole").textContent = initialRole;

    try {
        const user = await API.request("/me");
        const translatedRole = translateRole(user.role || storedUser.role);

        $("profileRoleBadge").textContent = translatedRole;
        $("detailRole").textContent = translatedRole;
        $("profileActiveSession").hidden = false;
        $("detailSessionState").textContent = "Connectée";
        $("detailSessionState").classList.add("is-connected");
        $("detailSessionState").classList.remove("is-unverified");

        if (user.fullName) {
            $("profileName").textContent = user.fullName;
            $("profileAvatar").textContent = user.fullName.trim().charAt(0).toUpperCase() || "G";
        }

        if (user.email) {
            $("profileEmail").textContent = user.email;
        }
    } catch (error) {
        $("profileActiveSession").hidden = true;
        $("detailSessionState").textContent = "Non vérifiée";
        $("detailSessionState").classList.add("is-unverified");
        $("detailSessionState").classList.remove("is-connected");
        showMessage(error.message || "Impossible de récupérer les informations du compte.");
    }
});
