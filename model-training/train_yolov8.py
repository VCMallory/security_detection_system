from __future__ import annotations

import argparse
import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
CATALOG_PATH = ROOT / "backend" / "src" / "main" / "resources" / "bootstrap" / "model-catalog.json"
DEFAULT_DATASET = ROOT / "datasets" / "data.yaml"
DEFAULT_RUNS_DIR = ROOT / "model-training" / "runs"


def load_catalog():
    if not CATALOG_PATH.exists():
        return []
    return json.loads(CATALOG_PATH.read_text(encoding="utf-8"))


def list_catalog_ids():
    return [item["catalogId"] for item in load_catalog()]


def resolve_weights(args) -> str:
    if args.catalog_model:
        for item in load_catalog():
            if item["catalogId"] == args.catalog_model:
                return item["modelPath"]
        raise SystemExit(f"Unknown catalog model: {args.catalog_model}")
    return args.weights


def build_parser():
    parser = argparse.ArgumentParser(description="Train or fine-tune a YOLOv8 security model.")
    parser.add_argument("--weights", default="yolov8m.pt", help="Base weights or model alias.")
    parser.add_argument(
        "--catalog-model",
        choices=list_catalog_ids(),
        help="Start from one of the curated public X-ray checkpoints.",
    )
    parser.add_argument("--data", default=str(DEFAULT_DATASET), help="Path to data.yaml.")
    parser.add_argument("--epochs", type=int, default=50)
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--batch", type=int, default=8)
    parser.add_argument("--device", default="", help="CUDA device like 0 or cpu. Leave empty for auto.")
    parser.add_argument("--workers", type=int, default=8)
    parser.add_argument("--project", default=str(DEFAULT_RUNS_DIR))
    parser.add_argument("--name", default="yolov8_security_finetune")
    parser.add_argument("--cache", action="store_true", help="Enable dataset caching.")
    parser.add_argument("--resume", action="store_true", help="Resume the named run if supported.")
    return parser


def main():
    try:
        from ultralytics import YOLO
    except Exception as exc:
        raise SystemExit("Please install ultralytics first: pip install -r model-training/requirements.txt") from exc

    args = build_parser().parse_args()
    data_yaml = Path(args.data).resolve()
    if not data_yaml.exists():
        raise SystemExit(f"Dataset config not found: {data_yaml}")

    DEFAULT_RUNS_DIR.mkdir(parents=True, exist_ok=True)
    weights = resolve_weights(args)
    model = YOLO(weights)

    train_kwargs = {
        "data": str(data_yaml),
        "epochs": args.epochs,
        "imgsz": args.imgsz,
        "batch": args.batch,
        "workers": args.workers,
        "project": args.project,
        "name": args.name,
        "exist_ok": True,
        "resume": args.resume,
    }
    if args.device:
        train_kwargs["device"] = args.device
    if args.cache:
        train_kwargs["cache"] = True

    print(f"Using weights: {weights}")
    result = model.train(**train_kwargs)
    print("Training finished:", result)
    print(f"Best checkpoint is usually under: {Path(args.project) / args.name / 'weights' / 'best.pt'}")


if __name__ == "__main__":
    main()
