from __future__ import annotations

import argparse
import json
import shutil
import urllib.request
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
CATALOG_PATH = ROOT / "backend" / "src" / "main" / "resources" / "bootstrap" / "model-catalog.json"
DEFAULT_OUTPUT_ROOT = ROOT / "models" / "pretrained"


def load_catalog():
    if not CATALOG_PATH.exists():
        raise SystemExit(f"Catalog file not found: {CATALOG_PATH}")
    return json.loads(CATALOG_PATH.read_text(encoding="utf-8"))


def build_parser():
    parser = argparse.ArgumentParser(description="Download curated public X-ray checkpoints.")
    parser.add_argument("--model", action="append", help="Catalog id to download. Repeat for multiple entries.")
    parser.add_argument("--all", action="store_true", help="Download every model in the catalog.")
    parser.add_argument("--output-root", default=str(DEFAULT_OUTPUT_ROOT))
    parser.add_argument("--force", action="store_true", help="Overwrite existing files.")
    return parser


def download(url: str, destination: Path):
    destination.parent.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(url) as response, destination.open("wb") as output:
        shutil.copyfileobj(response, output)


def main():
    args = build_parser().parse_args()
    catalog = load_catalog()
    by_id = {item["catalogId"]: item for item in catalog}

    if args.all:
        selected = catalog
    elif args.model:
        missing = [model_id for model_id in args.model if model_id not in by_id]
        if missing:
            raise SystemExit(f"Unknown catalog ids: {', '.join(missing)}")
        selected = [by_id[model_id] for model_id in args.model]
    else:
        raise SystemExit("Use --model <catalogId> or --all.")

    output_root = Path(args.output_root).resolve()
    for item in selected:
        destination = output_root / item["catalogId"] / "best.pt"
        if destination.exists() and not args.force:
            print(f"Skip existing file: {destination}")
            continue
        print(f"Downloading {item['catalogId']} -> {destination}")
        download(item["modelPath"], destination)
        print(f"Done. Local model path: {destination}")


if __name__ == "__main__":
    main()
