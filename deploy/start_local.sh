#!/usr/bin/env bash
set -e

echo "请先确保本机已安装 MySQL、Maven、Node.js 与 ffmpeg"
echo "1) 启动推理服务..."
cd ../inference-service
python -m venv .venv || true
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app:app --reload --port 5001
