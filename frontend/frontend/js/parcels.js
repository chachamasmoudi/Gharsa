
document.addEventListener("DOMContentLoaded", () => {
    const API = window.GharsaAPI;

    if (!API || !API.getToken()) {
        window.location.href = "index.html";
        return;
    }

    const elements = {
        totalPlots: document.getElementById("totalPlots"),
        totalArea: document.getElementById("totalArea"),
        cropTypes: document.getElementById("cropTypes"),

        pageMessage: document.getElementById("pageMessage"),
        loadingState: document.getElementById("loadingState"),
        emptyState: document.getElementById("emptyState"),
        noResultsState: document.getElementById("noResultsState"),
        parcelsGrid: document.getElementById("parcelsGrid"),

        searchInput: document.getElementById("searchInput"),

        openCreateModal: document.getElementById("openCreateModal"),
        parcelModal: document.getElementById("parcelModal"),
        parcelForm: document.getElementById("parcelForm"),
        modalTitle: document.getElementById("modalTitle"),

        plotId: document.getElementById("plotId"),
        plotName: document.getElementById("plotName"),
        plotArea: document.getElementById("plotArea"),
        cropType: document.getElementById("cropType"),
        soilType: document.getElementById("soilType"),
        growthStage: document.getElementById("growthStage"),
        plantingDate: document.getElementById("plantingDate"),
        latitude: document.getElementById("latitude"),
        longitude: document.getElementById("longitude"),

        nameError: document.getElementById("nameError"),
        formMessage: document.getElementById("formMessage"),
        saveButton: document.getElementById("savePlotButton"),

        closeModal: document.getElementById("closeModal"),
        cancelModal: document.getElementById("cancelModal"),

        deleteModal: document.getElementById("deleteModal"),
        cancelDelete: document.getElementById("cancelDelete"),
        confirmDelete: document.getElementById("confirmDelete"),

        logoutButton: document.getElementById("logoutButton")
    };

    let plots = [];
    let plotToDelete = null;

    // Utilities

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[character]);
    }

    function showPageMessage(message, type = "error") {
        if (!elements.pageMessage) return;

        elements.pageMessage.textContent = message;
        elements.pageMessage.className = `page-message ${type}`;
        elements.pageMessage.hidden = false;
    }

    function hidePageMessage() {
        if (!elements.pageMessage) return;

        elements.pageMessage.hidden = true;
        elements.pageMessage.textContent = "";
    }

    function showFormMessage(message) {
        if (!elements.formMessage) return;

        elements.formMessage.textContent = message;
        elements.formMessage.hidden = false;
    }

    function hideFormMessage() {
        if (!elements.formMessage) return;

        elements.formMessage.textContent = "";
        elements.formMessage.hidden = true;
    }

    function formatNumber(value, decimals = 2) {
        const number = Number(value);

        if (!Number.isFinite(number)) {
            return "—";
        }

        return number.toLocaleString("fr-FR", {
            maximumFractionDigits: decimals
        });
    }

    function formatDate(value) {
        if (!value) return "—";

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return escapeHTML(value);
        }

        return date.toLocaleDateString("fr-FR");
    }

    function getErrorMessage(error, fallback) {
        return error?.message || fallback;
    }

    function showLoading(show) {
        if (elements.loadingState) {
            elements.loadingState.hidden = !show;
        }
    }

    // Statistics

    function updateStatistics() {
        const totalArea = plots.reduce((sum, plot) => {
            const area = Number(plot.area);
            return sum + (Number.isFinite(area) ? area : 0);
        }, 0);

        const cropList = new Set(
            plots
                .map(plot => plot.cropType)
                .filter(Boolean)
        );

        if (elements.totalPlots) {
            elements.totalPlots.textContent = plots.length;
        }

        if (elements.totalArea) {
            elements.totalArea.textContent =
                `${formatNumber(totalArea)} ha`;
        }

        if (elements.cropTypes) {
            elements.cropTypes.textContent = cropList.size;
        }
    }

    // Rendering

    function renderPlots() {
        if (!elements.parcelsGrid) return;

        const searchTerm = (
            elements.searchInput?.value || ""
        ).trim().toLowerCase();

        const filteredPlots = plots.filter(plot => {
            const searchableText = [
                plot.name,
                plot.cropType,
                plot.soilType,
                plot.growthStage
            ].filter(Boolean).join(" ").toLowerCase();

            return searchableText.includes(searchTerm);
        });

        elements.parcelsGrid.innerHTML = "";

        if (plots.length === 0) {
            if (elements.emptyState) {
                elements.emptyState.hidden = false;
            }

            if (elements.noResultsState) {
                elements.noResultsState.hidden = true;
            }

            return;
        }

        if (elements.emptyState) {
            elements.emptyState.hidden = true;
        }

        if (filteredPlots.length === 0) {
            if (elements.noResultsState) {
                elements.noResultsState.hidden = false;
            }

            return;
        }

        if (elements.noResultsState) {
            elements.noResultsState.hidden = true;
        }

        elements.parcelsGrid.innerHTML = filteredPlots.map(plot => {
            const hasCoordinates =
                plot.latitude != null &&
                plot.longitude != null &&
                plot.latitude !== "" &&
                plot.longitude !== "";

            return `
                <article class="parcel-card">
                    <div class="parcel-card-header">
                        <div>
                            <h3>${escapeHTML(plot.name || "Sans nom")}</h3>
                            <span class="parcel-crop">
                                ${escapeHTML(plot.cropType || "Culture non définie")}
                            </span>
                        </div>
                    </div>

                    <div class="parcel-card-details">
                        <div class="parcel-detail">
                            <span>Superficie</span>
                            <strong>${formatNumber(plot.area)} ha</strong>
                        </div>

                        <div class="parcel-detail">
                            <span>Type de sol</span>
                            <strong>${escapeHTML(plot.soilType || "—")}</strong>
                        </div>

                        <div class="parcel-detail">
                            <span>Stade de croissance</span>
                            <strong>${escapeHTML(plot.growthStage || "—")}</strong>
                        </div>

                        <div class="parcel-detail">
                            <span>Date de plantation</span>
                            <strong>${formatDate(plot.plantingDate)}</strong>
                        </div>

                        <div class="parcel-detail">
                            <span>Localisation</span>
                            <strong>
                                ${hasCoordinates
                                    ? `${formatNumber(plot.latitude, 4)}, ${formatNumber(plot.longitude, 4)}`
                                    : "Non définie"}
                            </strong>
                        </div>
                    </div>

                    <div class="parcel-card-footer">
                        <button
                            type="button"
                            class="edit-plot"
                            data-id="${escapeHTML(plot.id)}">
                            Modifier
                        </button>

                        <button
                            type="button"
                            class="delete-plot"
                            data-id="${escapeHTML(plot.id)}">
                            Supprimer
                        </button>
                    </div>
                </article>
            `;
        }).join("");
    }

    // Load plots from backend

    async function loadPlots() {
        hidePageMessage();
        showLoading(true);

        if (elements.parcelsGrid) {
            elements.parcelsGrid.innerHTML = "";
        }

        try {
            const result = await API.getPlots();

            if (!Array.isArray(result)) {
                throw new Error("Invalid plots response from server.");
            }

            plots = result;

            updateStatistics();
            renderPlots();

        } catch (error) {
            console.error("Loading plots failed:", error);

            plots = [];
            updateStatistics();
            renderPlots();

            showPageMessage(
                getErrorMessage(
                    error,
                    "Impossible de charger les parcelles."
                )
            );

        } finally {
            showLoading(false);
        }
    }

    // Modal management

    function openModal() {
        if (elements.parcelModal) {
            elements.parcelModal.hidden = false;
            elements.parcelModal.classList.add("active");
        }
    }

    function closeModal() {
        if (elements.parcelModal) {
            elements.parcelModal.classList.remove("active");
            elements.parcelModal.hidden = true;
        }

        elements.parcelForm?.reset();

        if (elements.plotId) {
            elements.plotId.value = "";
        }

        if (elements.modalTitle) {
            elements.modalTitle.textContent = "Ajouter une parcelle";
        }

        hideFormMessage();

        if (elements.nameError) {
            elements.nameError.textContent = "";
        }
    }

    function openCreateModal() {
        elements.parcelForm?.reset();

        if (elements.plotId) {
            elements.plotId.value = "";
        }

        if (elements.modalTitle) {
            elements.modalTitle.textContent = "Ajouter une parcelle";
        }

        hideFormMessage();

        if (elements.nameError) {
            elements.nameError.textContent = "";
        }

        openModal();
    }

    function openEditModal(plot) {
        elements.plotId.value = plot.id ?? "";
        elements.plotName.value = plot.name ?? "";
        elements.plotArea.value = plot.area ?? "";
        elements.cropType.value = plot.cropType ?? "";
        elements.soilType.value = plot.soilType ?? "";
        elements.growthStage.value = plot.growthStage ?? "";
        elements.plantingDate.value = plot.plantingDate ?? "";
        elements.latitude.value = plot.latitude ?? "";
        elements.longitude.value = plot.longitude ?? "";

        if (elements.modalTitle) {
            elements.modalTitle.textContent = "Modifier la parcelle";
        }

        hideFormMessage();

        if (elements.nameError) {
            elements.nameError.textContent = "";
        }

        openModal();
    }

    // Form validation

    function readOptionalNumber(value) {
        if (value === "" || value == null) {
            return null;
        }

        const number = Number(value);

        return Number.isFinite(number) ? number : NaN;
    }

    function buildPlotPayload() {
        return {
            name: elements.plotName.value.trim(),

            area: readOptionalNumber(
                elements.plotArea.value
            ),

            cropType: elements.cropType.value || null,
            soilType: elements.soilType.value || null,
            growthStage: elements.growthStage.value || null,
            plantingDate: elements.plantingDate.value || null,

            latitude: readOptionalNumber(
                elements.latitude.value
            ),

            longitude: readOptionalNumber(
                elements.longitude.value
            )
        };
    }

    function validatePayload(payload) {
        if (!payload.name) {
            if (elements.nameError) {
                elements.nameError.textContent =
                    "Le nom de la parcelle est obligatoire.";
            }

            return false;
        }

        if (elements.nameError) {
            elements.nameError.textContent = "";
        }

        if (
            payload.area !== null &&
            (!Number.isFinite(payload.area) || payload.area < 0)
        ) {
            showFormMessage(
                "La superficie doit être un nombre positif."
            );

            return false;
        }

        if (
            payload.latitude !== null &&
            (
                !Number.isFinite(payload.latitude) ||
                payload.latitude < -90 ||
                payload.latitude > 90
            )
        ) {
            showFormMessage("Latitude invalide.");
            return false;
        }

        if (
            payload.longitude !== null &&
            (
                !Number.isFinite(payload.longitude) ||
                payload.longitude < -180 ||
                payload.longitude > 180
            )
        ) {
            showFormMessage("Longitude invalide.");
            return false;
        }

        if (
            (payload.latitude === null) !==
            (payload.longitude === null)
        ) {
            showFormMessage(
                "Veuillez saisir la latitude et la longitude ensemble."
            );

            return false;
        }

        return true;
    }

    // Create and update

    async function handleFormSubmit(event) {
        event.preventDefault();

        hideFormMessage();

        const plotId = elements.plotId.value;
        const isEditing = Boolean(plotId);

        const payload = buildPlotPayload();

        if (!validatePayload(payload)) {
            return;
        }

        elements.saveButton.disabled = true;
        elements.saveButton.textContent = "Enregistrement...";

        try {
            if (isEditing) {
                await API.updatePlot(plotId, payload);
            } else {
                await API.createPlot(payload);
            }

            closeModal();

            if (elements.searchInput) {
                elements.searchInput.value = "";
            }

            await loadPlots();

            showPageMessage(
                isEditing
                    ? "La parcelle a été modifiée avec succès."
                    : "La parcelle a été ajoutée avec succès.",
                "success"
            );

        } catch (error) {
            console.error("Saving plot failed:", error);

            showFormMessage(
                error.message || "Impossible d'enregistrer la parcelle."
            );

        } finally {
            elements.saveButton.disabled = false;
            elements.saveButton.textContent = isEditing
                ? "Enregistrer les modifications"
                : "Enregistrer la parcelle";
        }
    }

    // Delete management

    function openDeleteModal(id) {
        plotToDelete = id;

        if (elements.deleteModal) {
            elements.deleteModal.hidden = false;
            elements.deleteModal.classList.add("active");
        }
    }

    function closeDeleteModal() {
        if (elements.deleteModal) {
            elements.deleteModal.classList.remove("active");
            elements.deleteModal.hidden = true;
        }

        plotToDelete = null;
    }

    async function handleDelete() {
        if (plotToDelete === null) return;

        const id = plotToDelete;

        elements.confirmDelete.disabled = true;
        elements.confirmDelete.textContent = "Suppression...";

        try {
            await API.deletePlot(id);

            closeDeleteModal();

            await loadPlots();

            showPageMessage(
                "La parcelle a été supprimée avec succès.",
                "success"
            );

        } catch (error) {
            console.error("Deleting plot failed:", error);

            showPageMessage(
                error.message || "Impossible de supprimer la parcelle."
            );

        } finally {
            elements.confirmDelete.disabled = false;
            elements.confirmDelete.textContent = "Supprimer";
        }
    }

    // Event listeners

    elements.openCreateModal?.addEventListener(
        "click",
        openCreateModal
    );

    elements.closeModal?.addEventListener(
        "click",
        closeModal
    );

    elements.cancelModal?.addEventListener(
        "click",
        closeModal
    );

    elements.parcelForm?.addEventListener(
        "submit",
        handleFormSubmit
    );

    elements.searchInput?.addEventListener(
        "input",
        renderPlots
    );

    elements.parcelsGrid?.addEventListener("click", event => {
        const editButton = event.target.closest(".edit-plot");
        const deleteButton = event.target.closest(".delete-plot");

        if (editButton) {
            const plot = plots.find(
                item => String(item.id) === editButton.dataset.id
            );

            if (plot) {
                openEditModal(plot);
            }
        }

        if (deleteButton) {
            openDeleteModal(deleteButton.dataset.id);
        }
    });

    elements.cancelDelete?.addEventListener(
        "click",
        closeDeleteModal
    );

    elements.confirmDelete?.addEventListener(
        "click",
        handleDelete
    );

    elements.logoutButton?.addEventListener(
        "click",
        API.logout
    );

    // Initial loading

    loadPlots();
});
