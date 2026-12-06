"""Gharsa AI service: real inference for the supplied olive specialist checkpoints."""
from __future__ import annotations

import os
from pathlib import Path
from typing import Any

import torch
import timm
from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, UnidentifiedImageError
from torchvision import transforms

ROOT = Path(__file__).resolve().parent
MODEL_DIR = ROOT / "models"
MAX_BYTES = int(os.getenv("GHARSA_AI_MAX_IMAGE_BYTES", str(10 * 1024 * 1024)))

MODEL_CONFIG: dict[str, dict[str, Any]] = {
    "leaf": {
        "file": MODEL_DIR / "leaf_specialist_best.pth",
        "model_name": "olive_leaf_model",
        "classes": ["Fumagina", "Healthy_Leaf", "Mite_Damage", "Nutritional_Deficiency", "Peacock_Spot", "Virosis"],
    },
    "branch": {
        "file": MODEL_DIR / "branch_specialist_best.pth",
        "model_name": "olive_branch_model",
        "classes": ["Black_Scale", "Fumagina", "Healthy_Branch", "Knot_Disease"],
    },
}

app = FastAPI(title="Gharsa Olive AI", version="1.0.0")
_models: dict[str, tuple[torch.nn.Module, list[str], int]] = {}
_load_errors: dict[str, str] = {}


def load_specialist(kind: str) -> None:
    cfg = MODEL_CONFIG[kind]
    if not cfg["file"].is_file():
        raise RuntimeError(f"Checkpoint absent: {cfg['file']}")
    checkpoint = torch.load(cfg["file"], map_location="cpu", weights_only=False)
    if checkpoint.get("model_name") != "convnextv2_tiny.fcmae_ft_in22k_in1k_384":
        raise RuntimeError("Architecture du checkpoint inattendue")
    if checkpoint.get("img_size") != 384:
        raise RuntimeError("Taille d'image du checkpoint inattendue")
    classes = checkpoint.get("class_names")
    if classes != cfg["classes"]:
        raise RuntimeError("Les classes du checkpoint ne correspondent pas au manifeste")
    model = timm.create_model(checkpoint["model_name"], pretrained=False, num_classes=len(classes))
    model.load_state_dict(checkpoint["model_state_dict"], strict=True)
    model.eval()
    _models[kind] = (model, classes, int(checkpoint["img_size"]))


for _kind in MODEL_CONFIG:
    try:
        load_specialist(_kind)
    except Exception as exc:  # service health stays available so the UI can show a useful error
        _load_errors[_kind] = str(exc)


def predict(kind: str, image: Image.Image) -> dict[str, Any]:
    if kind in _load_errors:
        raise HTTPException(status_code=503, detail=f"Le modèle {kind} est indisponible: {_load_errors[kind]}")
    model, classes, size = _models[kind]
    image = image.convert("RGB")
    pipeline = transforms.Compose([
        transforms.Resize((size, size)),
        transforms.ToTensor(),
        transforms.Normalize(mean=(0.485, 0.456, 0.406), std=(0.229, 0.224, 0.225)),
    ])
    with torch.inference_mode():
        logits = model(pipeline(image).unsqueeze(0))
        probabilities = torch.softmax(logits, dim=1)[0]
        confidence, index = torch.max(probabilities, dim=0)
    return {
        "model": MODEL_CONFIG[kind]["model_name"],
        "specialist": kind,
        "predicted_class": classes[int(index)],
        "confidence": round(float(confidence), 6),
        "classes": classes,
    }


@app.get("/health")
def health() -> dict[str, Any]:
    return {"status": "ok" if not _load_errors else "degraded", "models": {k: ("loaded" if k in _models else f"error: {_load_errors[k]}") for k in MODEL_CONFIG}}


async def run_prediction(kind: str, image: UploadFile) -> dict[str, Any]:
    if image.content_type not in {"image/jpeg", "image/png", "image/webp"}:
        raise HTTPException(status_code=415, detail="Format accepté: JPEG, PNG ou WebP")
    raw = await image.read(MAX_BYTES + 1)
    if len(raw) > MAX_BYTES:
        raise HTTPException(status_code=413, detail="Image trop volumineuse (10 Mo maximum)")
    try:
        with Image.open(__import__("io").BytesIO(raw)) as opened:
            opened.load()
            return predict(kind, opened)
    except UnidentifiedImageError as exc:
        raise HTTPException(status_code=400, detail="Le fichier n'est pas une image valide") from exc
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(status_code=500, detail="Échec de l'inférence du modèle") from exc


@app.post("/api/v1/ai/olive-leaf/predict")
async def predict_leaf(image: UploadFile = File(...)) -> dict[str, Any]:
    return await run_prediction("leaf", image)


@app.post("/api/v1/ai/olive-branch/predict")
async def predict_branch(image: UploadFile = File(...)) -> dict[str, Any]:
    return await run_prediction("branch", image)
