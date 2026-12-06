
const API_BASE_URL = window.GHARSA_API_BASE_URL || "http://localhost:7070/api/v1";
const loginTab = document.getElementById("loginTab");
const registerTab = document.getElementById("registerTab");

const loginSection = document.getElementById("loginSection");
const registerSection = document.getElementById("registerSection");

const loginForm = document.getElementById("loginForm");
const registerForm = document.getElementById("registerForm");

function showAuthSection(section) {
    const isLogin = section === "login";

    loginSection.hidden = !isLogin;
    registerSection.hidden = isLogin;

    loginTab.classList.toggle("active", isLogin);
    registerTab.classList.toggle("active", !isLogin);

    loginTab.setAttribute("aria-selected", String(isLogin));
    registerTab.setAttribute("aria-selected", String(!isLogin));

    clearMessages();
}

function clearMessages() {
    document.querySelectorAll(".field-error").forEach((element) => {
        element.textContent = "";
    });

    document.querySelectorAll(".form-message").forEach((element) => {
        element.textContent = "";
        element.classList.remove("success");
    });
}

function showMessage(element, message, isSuccess = false) {
    element.textContent = message;
    element.classList.toggle("success", isSuccess);
}

function setFormLoading(form, isLoading) {
    const button = form.querySelector('button[type="submit"]');

    button.disabled = isLoading;
    button.style.opacity = isLoading ? "0.7" : "";
    button.style.cursor = isLoading ? "wait" : "";
}

async function sendRequest(endpoint, data) {
    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(data)
    });

    const result = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(
            result.error || `Erreur serveur (${response.status})`
        );
    }

    return result;
}

loginTab.addEventListener("click", () => {
    showAuthSection("login");
});

registerTab.addEventListener("click", () => {
    showAuthSection("register");
});

document.querySelectorAll("[data-show-register]").forEach((button) => {
    button.addEventListener("click", () => {
        showAuthSection("register");
    });
});

document.querySelectorAll("[data-show-login]").forEach((button) => {
    button.addEventListener("click", () => {
        showAuthSection("login");
    });
});

document.querySelectorAll(".password-toggle").forEach((button) => {
    button.addEventListener("click", () => {
        const passwordInput = document.getElementById(
            button.dataset.passwordTarget
        );

        const isHidden = passwordInput.type === "password";

        passwordInput.type = isHidden ? "text" : "password";

        button.setAttribute(
            "aria-label",
            isHidden ? "Masquer le mot de passe" : "Afficher le mot de passe"
        );

        button.setAttribute("aria-pressed", String(isHidden));
    });
});

function validateEmail(input, errorElement) {
    const email = input.value.trim();

    if (!email) {
        errorElement.textContent = "Veuillez saisir votre adresse e-mail.";
        return false;
    }

    if (!input.validity.valid) {
        errorElement.textContent = "Veuillez saisir une adresse e-mail valide.";
        return false;
    }

    errorElement.textContent = "";
    return true;
}

function validatePassword(input, errorElement) {
    if (!input.value.trim()) {
        errorElement.textContent = "Veuillez saisir votre mot de passe.";
        return false;
    }

    errorElement.textContent = "";
    return true;
}

// Login
loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    const emailInput = document.getElementById("loginEmail");
    const passwordInput = document.getElementById("loginPassword");

    const emailError = document.getElementById("loginEmailError");
    const passwordError = document.getElementById("loginPasswordError");
    const message = document.getElementById("loginMessage");

    message.textContent = "";
    message.classList.remove("success");

    const isEmailValid = validateEmail(emailInput, emailError);
    const isPasswordValid = validatePassword(passwordInput, passwordError);

    if (!isEmailValid || !isPasswordValid) {
        return;
    }

    setFormLoading(loginForm, true);

    try {
        const result = await sendRequest("/auth/login", {
            email: emailInput.value.trim(),
            password: passwordInput.value
        });

        if (!result.token) {
            throw new Error("Le serveur n'a pas retourné de token.");
        }

        const { token, ...user } = result;

        sessionStorage.setItem("gharsa_token", token);
        sessionStorage.setItem("gharsa_user", JSON.stringify(user));
window.location.href = "dashboard.html";
        showMessage(
            message,
            "Connexion réussie ! Votre session est prête.",
            true
        );

        loginForm.reset();

    } catch (error) {
        showMessage(
            message,
            error.message === "Failed to fetch"
                ? "Impossible de contacter le serveur. Vérifiez que le Backend est démarré."
                : error.message
        );
    } finally {
        setFormLoading(loginForm, false);
    }
});

// Register
registerForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    const nameInput = document.getElementById("registerName");
    const emailInput = document.getElementById("registerEmail");
    const passwordInput = document.getElementById("registerPassword");

    const nameError = document.getElementById("registerNameError");
    const emailError = document.getElementById("registerEmailError");
    const passwordError = document.getElementById("registerPasswordError");
    const message = document.getElementById("registerMessage");

    message.textContent = "";
    message.classList.remove("success");

    const fullName = nameInput.value.trim();

    if (!fullName) {
        nameError.textContent = "Veuillez saisir votre nom complet.";
    } else {
        nameError.textContent = "";
    }

    const isEmailValid = validateEmail(emailInput, emailError);
    const isPasswordValid = validatePassword(passwordInput, passwordError);

    if (!fullName || !isEmailValid || !isPasswordValid) {
        return;
    }

    setFormLoading(registerForm, true);

    try {
        await sendRequest("/auth/register", {
            fullName: fullName,
            email: emailInput.value.trim(),
            password: passwordInput.value
        });

        const registeredEmail = emailInput.value.trim();

        registerForm.reset();
        showAuthSection("login");

        document.getElementById("loginEmail").value = registeredEmail;

        showMessage(
            document.getElementById("loginMessage"),
            "Votre compte a été créé avec succès. Connectez-vous maintenant.",
            true
        );

    } catch (error) {
        showMessage(
            message,
            error.message === "Failed to fetch"
                ? "Impossible de contacter le serveur. Vérifiez que le Backend est démarré."
                : error.message
        );
    } finally {
        setFormLoading(registerForm, false);
    }
});
