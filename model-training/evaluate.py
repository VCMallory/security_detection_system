from __future__ import annotations

import argparse
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_WEIGHTS = ROOT / "model-training" / "runs" / "yolov8_security_finetune" / "weights" / "best.pt"
DEFAULT_DATASET = ROOT / "datasets" / "data.yaml"


def build_parser():
    parser = argparse.ArgumentParser(description="Evaluate a YOLOv8 security checkpoint.")
    parser.add_argument("--weights", default=str(DEFAULT_WEIGHTS), help="Path to a .pt/.onnx checkpoint.")
    parser.add_argument("--data", default=str(DEFAULT_DATASET), help="Path to data.yaml.")
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--device", default="", help="CUDA device like 0 or cpu. Leave empty for auto.")
    return parser


def main():
    try:
        from ultralytics import YOLO
    except Exception as exc:
        raise SystemExit("Please install ultralytics first: pip install -r model-training/requirements.txt") from exc

    args = build_parser().parse_args()
    weights = Path(args.weights).resolve()
    if not weights.exists():
        raise SystemExit(f"Checkpoint not found: {weights}")

    data_yaml = Path(args.data).resolve()
    if not data_yaml.exists():
        raise SystemExit(f"Dataset config not found: {data_yaml}")

    model = YOLO(str(weights))
    val_kwargs = {"data": str(data_yaml), "imgsz": args.imgsz}
    if args.device:
        val_kwargs["device"] = args.device
    metrics = model.val(**val_kwargs)
    print(metrics)


if __name__ == "__main__":
    main()
