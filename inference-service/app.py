import io
import json
import os
import random
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
from fastapi import FastAPI, File, Form, UploadFile
from PIL import Image

app = FastAPI(title='Security Detection Inference Service', version='1.1.0')

LABELS = ['knife', 'gun_part', 'explosive', 'lighter', 'flammable_liquid', 'blunt_weapon']
APP_DIR = Path(__file__).resolve().parent


def _resolve_model_path(model_path: str) -> Path | None:
    if not model_path:
        return None
    p = Path(model_path)
    if p.is_absolute() and p.exists():
        return p
    p2 = (APP_DIR / model_path).resolve()
    if p2.exists():
        return p2
    p3 = (APP_DIR.parent / model_path).resolve()
    if p3.exists():
        return p3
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
        dets.append({'label': label, 'score': score, 'xmin': int(xmin), 'ymin': int(ymin), 'xmax': int(xmin + w), 'ymax': int(ymin + h)})
    dets = [d for d in dets if d['score'] >= threshold]
    dets.sort(key=lambda x: x['score'], reverse=True)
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
    arr = np.array(img.convert('RGB'))
    h, w, _ = arr.shape
    dets = []
    for item in model_meta.get('classes', []):
        label = item['label']
        masks = []
        for rule in item.get('ranges', []):
            masks.append(_mask_from_rule(arr, rule['lower'], rule['upper']))
        if not masks:
            continue
        mask = masks[0]
        for m in masks[1:]:
            mask = mask | m
        comps = _connected_components(mask, int(item.get('min_pixels', 20)))
        for x1, y1, x2, y2, area in comps:
            bw = x2 - x1 + 1
            bh = y2 - y1 + 1
            aspect = bw / float(max(bh, 1))
            if bw < int(item.get('min_width', 1)) or bh < int(item.get('min_height', 1)):
                continue
            if bw > int(item.get('max_width', 10**9)) or bh > int(item.get('max_height', 10**9)):
                continue
            if aspect < float(item.get('min_aspect', 0.0)) or aspect > float(item.get('max_aspect', 1e9)):
                continue
            score = min(0.99, 0.6 + area / float(w * h))
            if score < threshold:
                continue
            dets.append({'label': label, 'score': round(float(score), 4), 'xmin': int(x1), 'ymin': int(y1), 'xmax': int(x2), 'ymax': int(y2)})
    dets.sort(key=lambda x: x['score'], reverse=True)
    return dets


@app.get('/health')
def health():
    return {'status': 'ok'}


@app.post('/predict')
async def predict(file: UploadFile = File(...), model_path: str = Form(''), threshold: float = Form(0.25)):
    data = await file.read()
    img = Image.open(io.BytesIO(data)).convert('RGB')
    width, height = img.size

    resolved = _resolve_model_path(model_path)
    mode = os.getenv('MODEL_MODE', 'auto').lower()

    if resolved and resolved.suffix.lower() == '.json':
        try:
            meta = json.loads(resolved.read_text(encoding='utf-8'))
            if meta.get('type') == 'demo_rule_security_v1':
                dets = _demo_rule_detect(img, meta, float(threshold))
                return {'model': str(resolved), 'mode': 'demo_rule', 'width': width, 'height': height, 'detections': dets}
        except Exception:
            pass

    dets = _mock_detect(width, height, float(threshold))
    return {'model': str(resolved) if resolved else (model_path or 'mock'), 'mode': mode if mode else 'mock', 'width': width, 'height': height, 'detections': dets}


if __name__ == '__main__':
    import uvicorn
    uvicorn.run(app, host='0.0.0.0', port=5001)
