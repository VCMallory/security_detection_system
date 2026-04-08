from __future__ import annotations

import io
import json
import logging
import os
import random
import threading
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from PIL import Image

app = FastAPI(title="Security Detection Inference Service", version="2.0.0")

LOGGER = logging.getLogger("security_detection.inference")
LABELS = ["knife", "gun_part", "explosive", "lighter", "flammable_liquid", "blunt_weapon"]
APP_DIR = Path(__file__).resolve().parent
SUPPORTED_MODEL_SUFFIXES = (".pt", ".onnx", ".engine", ".torchscript", ".mlpackage", ".tflite", ".pb")
REMOTE_MODEL_PREFIXES = ("http://", "https://")
MODEL_CACHE: Dict[str, object] = {}
MODEL_LOCK = threading.Lock()


def _parse_int_env(name: str, default: int | None = None) -> int | None:
    raw = os.getenv(name, "").strip()
    if not raw:
        return default
    try:
        return int(raw)
    except ValueError:
        return default


def _parse_float_env(name: str, default: float | None = None) -> float | None:
    raw = os.getenv(name, "").strip()
    if not raw:
        return default
    try:
        return float(raw)
    except ValueError:
        return default


def _ultralytics_available() -> bool:
    try:
        from ultralytics import YOLO  # noqa: F401
        return True
    except Exception:
        return False


def _import_yolo():
    try:
        from ultralytics import YOLO
        return YOLO
    except Exception as exc:
        raise RuntimeError(
            "Ultralytics not installed. Run `pip install -r inference-service/requirements.txt` first."
        ) from exc


def _looks_like_remote_model(model_path: str) -> bool:
    lowered = model_path.strip().lower()
    return any(lowered.startswith(prefix) for prefix in REMOTE_MODEL_PREFIXES)


def _looks_like_model_alias(model_path: str) -> bool:
    lowered = model_path.strip().lower()
    if any(lowered.endswith(suffix) for suffix in SUPPORTED_MODEL_SUFFIXES):
        return True
    return lowered.startswith("yolo")


def _resolve_model_ref(model_path: str) -> str | None:
    if not model_path:
        return None

    candidate = model_path.strip()
    if not candidate:
        return None

    if _looks_like_remote_model(candidate):
        return candidate

    path = Path(candidate)
    if path.is_absolute() and path.exists():
        return str(path)

    candidate_paths = [
        (APP_DIR / candidate).resolve(),
        (APP_DIR.parent / candidate).resolve(),
    ]
    for resolved in candidate_paths:
        if resolved.exists():
            return str(resolved)

    if _looks_like_model_alias(candidate):
        return candidate
    return None


def _mock_detect(width: int, height: int, threshold: float):
    n = random.randint(0, 5)
    dets = []
    for _ in range(n):
        label = random.choice(LABELS)
        score = round(random.uniform(threshold, 0.99), 4)
        w = random.randint(int(width * 0.08), int(width * 0.35))
        h = random.randint(int(height * 0.08), int(height * 0.35))
        xmin = random.randint(0, max(0, width - w))
        ymin = random.randint(0, max(0, height - h))
        dets.append(
            {
                "label": label,
                "score": score,
                "xmin": int(xmin),
                "ymin": int(ymin),
                "xmax": int(xmin + w),
                "ymax": int(ymin + h),
            }
        )
    dets = [d for d in dets if d["score"] >= threshold]
    dets.sort(key=lambda x: x["score"], reverse=True)
    return dets


def _connected_components(mask: np.ndarray, min_pixels: int = 20) -> List[Tuple[int, int, int, int, int]]:
    h, w = mask.shape
    visited = np.zeros_like(mask, dtype=bool)
    comps = []
    for y in range(h):
        for x in range(w):
            if not mask[y, x] or visited[y, x]:
                continue
            stack = [(x, y)]
            visited[y, x] = True
            pixels = []
            while stack:
                cx, cy = stack.pop()
                pixels.append((cx, cy))
                for nx, ny in ((cx - 1, cy), (cx + 1, cy), (cx, cy - 1), (cx, cy + 1)):
                    if 0 <= nx < w and 0 <= ny < h and mask[ny, nx] and not visited[ny, nx]:
                        visited[ny, nx] = True
                        stack.append((nx, ny))
            if len(pixels) < min_pixels:
                continue
            xs = [p[0] for p in pixels]
            ys = [p[1] for p in pixels]
            comps.append((min(xs), min(ys), max(xs), max(ys), len(pixels)))
    return comps


def _mask_from_rule(arr: np.ndarray, lower: List[int], upper: List[int]) -> np.ndarray:
    lo = np.array(lower, dtype=np.uint8)
    hi = np.array(upper, dtype=np.uint8)
    return np.all((arr >= lo) & (arr <= hi), axis=2)


def _demo_rule_detect(img: Image.Image, model_meta: Dict, threshold: float):
    arr = np.array(img.convert("RGB"))
    h, w, _ = arr.shape
    dets = []
    for item in model_meta.get("classes", []):
        label = item["label"]
        masks = []
        for rule in item.get("ranges", []):
            masks.append(_mask_from_rule(arr, rule["lower"], rule["upper"]))
        if not masks:
            continue
        mask = masks[0]
        for extra_mask in masks[1:]:
            mask = mask | extra_mask
        comps = _connected_components(mask, int(item.get("min_pixels", 20)))
        for x1, y1, x2, y2, area in comps:
            bw = x2 - x1 + 1
            bh = y2 - y1 + 1
            aspect = bw / float(max(bh, 1))
            if bw < int(item.get("min_width", 1)) or bh < int(item.get("min_height", 1)):
                continue
            if bw > int(item.get("max_width", 10**9)) or bh > int(item.get("max_height", 10**9)):
                continue
            if aspect < float(item.get("min_aspect", 0.0)) or aspect > float(item.get("max_aspect", 1e9)):
                continue
            score = min(0.99, 0.6 + area / float(w * h))
            if score < threshold:
                continue
            dets.append(
                {
                    "label": label,
                    "score": round(float(score), 4),
                    "xmin": int(x1),
                    "ymin": int(y1),
                    "xmax": int(x2),
                    "ymax": int(y2),
                }
            )
    dets.sort(key=lambda x: x["score"], reverse=True)
    return dets


def _load_yolo_model(model_ref: str):
    with MODEL_LOCK:
        cached = MODEL_CACHE.get(model_ref)
        if cached is not None:
            return cached
        YOLO = _import_yolo()
        model = YOLO(model_ref)
        MODEL_CACHE[model_ref] = model
        return model


def _resolve_label(names, class_id: int) -> str:
    if isinstance(names, dict):
        return str(names.get(class_id, class_id))
    if isinstance(names, list) and 0 <= class_id < len(names):
        return str(names[class_id])
    return str(class_id)


def _ultralytics_detect(img: Image.Image, model_ref: str, threshold: float):
    model = _load_yolo_model(model_ref)
    kwargs = {"conf": max(0.0, min(1.0, float(threshold))), "verbose": False}

    imgsz = _parse_int_env("MODEL_IMGSZ")
    if imgsz:
        kwargs["imgsz"] = imgsz

    device = os.getenv("MODEL_DEVICE", "").strip()
    if device:
        kwargs["device"] = device

    max_det = _parse_int_env("MODEL_MAX_DET", 200)
    if max_det:
        kwargs["max_det"] = max_det

    iou = _parse_float_env("MODEL_IOU")
    if iou is not None:
        kwargs["iou"] = iou

    result = model.predict(img, **kwargs)[0]
    boxes = getattr(result, "boxes", None)
    if boxes is None or len(boxes) == 0:
        return []

    xyxy = boxes.xyxy.cpu().tolist()
    confs = boxes.conf.cpu().tolist()
    classes = boxes.cls.cpu().tolist()
    names = getattr(result, "names", {})

    dets = []
    for coords, score, class_idx in zip(xyxy, confs, classes):
        x1, y1, x2, y2 = [max(0, int(round(v))) for v in coords]
        dets.append(
            {
                "label": _resolve_label(names, int(class_idx)),
                "score": round(float(score), 4),
                "xmin": x1,
                "ymin": y1,
                "xmax": x2,
                "ymax": y2,
            }
        )

    dets.sort(key=lambda x: x["score"], reverse=True)
    return dets


@app.get("/health")
def health():
    return {
        "status": "ok",
        "mode": os.getenv("MODEL_MODE", "auto").lower(),
        "ultralytics_installed": _ultralytics_available(),
    }


@app.post("/predict")
async def predict(file: UploadFile = File(...), model_path: str = Form(""), threshold: float = Form(0.25)):
    data = await file.read()
    try:
        img = Image.open(io.BytesIO(data)).convert("RGB")
    except Exception as exc:
        raise HTTPException(status_code=400, detail="Unable to parse the uploaded image.") from exc

    width, height = img.size
    mode = os.getenv("MODEL_MODE", "auto").strip().lower() or "auto"
    resolved = _resolve_model_ref(model_path)

    if model_path and not resolved and mode != "mock":
        raise HTTPException(status_code=400, detail=f"Unsupported model reference or file not found: {model_path}")

    if mode == "mock":
        dets = _mock_detect(width, height, float(threshold))
        return {"model": model_path or "mock", "mode": "mock", "width": width, "height": height, "detections": dets}

    if resolved and str(resolved).lower().endswith(".json"):
        try:
            meta = json.loads(Path(resolved).read_text(encoding="utf-8"))
            if meta.get("type") == "demo_rule_security_v1":
                dets = _demo_rule_detect(img, meta, float(threshold))
                return {
                    "model": str(resolved),
                    "mode": "demo_rule",
                    "width": width,
                    "height": height,
                    "detections": dets,
                }
        except Exception as exc:
            raise HTTPException(status_code=500, detail=f"Failed to load demo rule model: {exc}") from exc

    if resolved:
        try:
            dets = _ultralytics_detect(img, str(resolved), float(threshold))
            return {"model": str(resolved), "mode": "ultralytics", "width": width, "height": height, "detections": dets}
        except Exception as exc:
            LOGGER.exception("Ultralytics inference failed for model %s", resolved)
            raise HTTPException(status_code=500, detail=f"Ultralytics inference failed: {exc}") from exc

    if mode in {"yolo", "ultralytics"}:
        raise HTTPException(status_code=500, detail="MODEL_MODE requires a valid YOLO model path or alias.")

    dets = _mock_detect(width, height, float(threshold))
    return {"model": model_path or "mock", "mode": "mock", "width": width, "height": height, "detections": dets}


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host="0.0.0.0", port=5001)
