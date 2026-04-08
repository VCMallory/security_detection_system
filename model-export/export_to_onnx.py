from __future__ import annotations

import argparse
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_WEIGHTS = ROOT / "model-training" / "runs" / "yolov8_security_finetune" / "weights" / "best.pt"


def build_parser():
    parser = argparse.ArgumentParser(description="Export a trained YOLO checkpoint to ONNX.")
    parser.add_argument("--weights", default=str(DEFAULT_WEIGHTS), help="Path to the checkpoint to export.")
    parser.add_argument("--imgsz", type=int, default=640)
    parser.add_argument("--dynamic", action="store_true", help="Export with dynamic axes.")
    parser.add_argument("--simplify", action="store_true", help="Try to simplify the ONNX graph.")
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

    model = YOLO(str(weights))
    out = model.export(format="onnx", imgsz=args.imgsz, dynamic=args.dynamic, simplify=args.simplify)
    print("Exported ONNX:", out)


if __name__ == "__main__":
    main()
