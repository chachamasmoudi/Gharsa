document.addEventListener("DOMContentLoaded", async () => {
    const API = window.GharsaAPI;
    if (!API?.getToken()) {
        window.location.href = "index.html";
        return;
    }

    const $ = id => document.getElementById(id);
    const ALLOWED_TYPES = ["image/jpeg", "image/png", "image/webp"];
    const MAX_SIZE_BYTES = 10 * 1024 * 1024;
    const TYPE_LABELS = {
        "image/jpeg": "JPEG",
        "image/png": "PNG",
        "image/webp": "WebP"
    };

    let selectedFile = null;
    let previewObjectUrl = null;
    let isDiagnosing = false;

    const message = (text, error = true) => {
        $("diagnosisMessage").textContent = text;
        $("diagnosisMessage").hidden = false;
        $("diagnosisMessage").className = `module-message ${error ? "error" : "success"}`;
    };

    const clearMessage = () => {
        $("diagnosisMessage").hidden = true;
    };

    const formatFileSize = bytes => {
        if (bytes < 1024) return `${bytes} o`;
        if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} Ko`;
        return `${(bytes / (1024 * 1024)).toFixed(2)} Mo`;
    };

    const getSelectedSpecialist = () => {
        const checked = document.querySelector('input[name="specialist"]:checked');
        return checked ? checked.value : "leaf";
    };

    const updateSubmitState = () => {
        const button = $("diagnoseButton");
        const hasPlot = Boolean($("plotSelect").value);
        const hasImage = Boolean(selectedFile || $("image").files[0]);
        button.disabled = isDiagnosing || !hasPlot || !hasImage;
    };

    $("logoutButton").addEventListener("click", API.logout);

    // Step 01: Semantic radio card selection
    const specialistInputs = Array.from(document.querySelectorAll('input[name="specialist"]'));
    const syncSpecialistCards = () => {
        specialistInputs.forEach(input => {
            const card = input.closest(".specialist-card");
            if (card) card.classList.toggle("is-selected", input.checked);
        });
    };

    specialistInputs.forEach(input => {
        input.addEventListener("change", syncSpecialistCards);
    });
    syncSpecialistCards();

    // Load olive plots (existing API behavior preserved)
    $("plotSelect").addEventListener("change", updateSubmitState);
    try {
        const plots = await API.getPlots();
        const olives = plots.filter(p => String(p.cropType || "").toLowerCase().includes("oliv"));
        $("plotSelect").innerHTML = olives.length
            ? olives.map(p => `<option value="${p.id}">${String(p.name).replace(/[<>&\"']/g, "")}</option>`).join("")
            : '<option value="">Aucune parcelle d\'oliviers</option>';
        if (!olives.length) message("Créez d'abord une parcelle dont la culture contient « olivier ».");
    } catch (e) {
        message(e.message);
    }
    updateSubmitState();

    // Step 02: Large rectangular upload area (browse, drag & drop, preview, replace, remove)
    const resetSelectedImage = () => {
        selectedFile = null;
        if (previewObjectUrl) {
            URL.revokeObjectURL(previewObjectUrl);
            previewObjectUrl = null;
        }
        $("image").value = "";
        $("preview").removeAttribute("src");
        $("previewWrap").hidden = true;
        $("dropZone").hidden = false;
        updateSubmitState();
    };

    const applySelectedFile = file => {
        $("resultPanel").hidden = true;
        if (!file) {
            resetSelectedImage();
            return;
        }
        if (!ALLOWED_TYPES.includes(file.type) || file.size > MAX_SIZE_BYTES) {
            resetSelectedImage();
            message("Choisissez une image JPEG, PNG ou WebP de 10 Mo maximum.");
            return;
        }
        if (previewObjectUrl) URL.revokeObjectURL(previewObjectUrl);
        selectedFile = file;
        previewObjectUrl = URL.createObjectURL(file);
        $("preview").src = previewObjectUrl;
        $("previewFileName").textContent = file.name || "image";
        $("previewFileType").textContent = TYPE_LABELS[file.type] || file.type;
        $("previewFileSize").textContent = formatFileSize(file.size);
        $("dropZone").hidden = true;
        $("previewWrap").hidden = false;
        clearMessage();
        updateSubmitState();
    };

    $("image").addEventListener("change", () => {
        applySelectedFile($("image").files[0]);
    });

    $("removeImageButton").addEventListener("click", () => {
        resetSelectedImage();
        $("resultPanel").hidden = true;
        clearMessage();
    });

    const dropZone = $("dropZone");
    dropZone.addEventListener("keydown", e => {
        if (e.key === "Enter" || e.key === " ") {
            e.preventDefault();
            $("image").click();
        }
    });

    ["dragenter", "dragover"].forEach(evtName => {
        dropZone.addEventListener(evtName, e => {
            e.preventDefault();
            e.stopPropagation();
            dropZone.classList.add("is-dragover");
        });
    });

    ["dragleave", "dragend"].forEach(evtName => {
        dropZone.addEventListener(evtName, e => {
            e.preventDefault();
            e.stopPropagation();
            if (!dropZone.contains(e.relatedTarget)) {
                dropZone.classList.remove("is-dragover");
            }
        });
    });

    dropZone.addEventListener("drop", e => {
        e.preventDefault();
        e.stopPropagation();
        dropZone.classList.remove("is-dragover");
        const droppedFile = e.dataTransfer?.files?.[0];
        if (!droppedFile) return;
        try {
            const dt = new DataTransfer();
            dt.items.add(droppedFile);
            $("image").files = dt.files;
        } catch {
            // Fallback: selectedFile holds the dropped file for submission
        }
        applySelectedFile(droppedFile);
    });

    // Step 03: Class probability list using only API-provided values
    const renderProbabilities = (classes, predictedClass, percent) => {
        const list = $("classProbabilitiesList");
        list.innerHTML = "";
        const items = Array.isArray(classes) ? classes : [];
        $("probabilitiesCountBadge").textContent = items.length
            ? `${items.length} CLASSE${items.length > 1 ? "S" : ""}`
            : "—";

        items.forEach(cls => {
            const isPredicted = cls === predictedClass;
            const li = document.createElement("li");
            li.className = `prob-row${isPredicted ? " is-predicted" : ""}`;

            const top = document.createElement("div");
            top.className = "prob-row-top";

            const labelWrap = document.createElement("span");
            labelWrap.className = "prob-class-label";
            const nameSpan = document.createElement("span");
            nameSpan.textContent = cls;
            labelWrap.appendChild(nameSpan);

            if (isPredicted) {
                const tag = document.createElement("span");
                tag.className = "prob-predicted-tag";
                tag.textContent = "Classe prédite";
                labelWrap.appendChild(tag);
            }

            const valueSpan = document.createElement("span");
            valueSpan.className = `prob-value${isPredicted ? "" : " is-unavailable"}`;
            valueSpan.textContent = isPredicted ? `${percent}%` : "Non fourni";

            top.appendChild(labelWrap);
            top.appendChild(valueSpan);

            const track = document.createElement("div");
            track.className = `prob-bar-track${isPredicted ? "" : " is-unavailable"}`;
            if (isPredicted) {
                const fill = document.createElement("span");
                fill.className = "prob-bar-fill";
                fill.style.width = `${Math.max(0, Math.min(100, percent))}%`;
                track.appendChild(fill);
            }

            li.appendChild(top);
            li.appendChild(track);
            list.appendChild(li);
        });
    };

    // Submit diagnosis (existing API call & response parsing preserved)
    $("diagnosisForm").addEventListener("submit", async e => {
        e.preventDefault();
        const file = selectedFile || $("image").files[0];
        if (!$("plotSelect").value || !file) {
            message("Sélectionnez une parcelle et une image.");
            return;
        }

        const specialist = getSelectedSpecialist();
        const button = $("diagnoseButton");
        const buttonLabel = button.querySelector(".btn-label");
        isDiagnosing = true;
        button.classList.add("is-loading");
        if (buttonLabel) buttonLabel.textContent = "Analyse en cours…";
        updateSubmitState();
        clearMessage();

        try {
            const result = await API.diagnose($("plotSelect").value, specialist, file);
            const activeSpecialist = result.specialist || specialist;
            $("resultSpecialist").textContent = activeSpecialist === "leaf"
                ? "Spécialiste feuille"
                : "Spécialiste branche";
            $("resultModelName").textContent = result.model || "Inférence terminée";
            $("resultClass").textContent = result.predicted_class;

            const percent = Math.round(Number(result.confidence) * 100);
            const clampedPercent = Math.max(0, Math.min(100, percent));
            $("resultConfidence").textContent = `${percent}%`;
            $("confidenceBar").style.width = `${clampedPercent}%`;
            $("confidenceTrack").setAttribute("aria-valuenow", String(clampedPercent));

            if (previewObjectUrl) {
                $("resultThumb").src = previewObjectUrl;
                $("resultImageName").textContent = file.name || "Image analysée";
                $("resultImageRef").hidden = false;
            } else {
                $("resultImageRef").hidden = true;
            }

            renderProbabilities(result.classes, result.predicted_class, clampedPercent);
            $("resultPanel").hidden = false;
            $("resultPanel").scrollIntoView({ behavior: "smooth", block: "nearest" });
        } catch (err) {
            message(err.message || "Le diagnostic a échoué.");
        } finally {
            isDiagnosing = false;
            button.classList.remove("is-loading");
            if (buttonLabel) buttonLabel.textContent = "Lancer le diagnostic";
            updateSubmitState();
        }
    });
});
