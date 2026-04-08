"""YOLOv8 训练脚本
用法：
  pip install -r model-training/requirements.txt
  python model-training/train_yolov8.py
"""

from pathlib import Path


def main():
    try:
        from ultralytics import YOLO
    except Exception as e:
        raise SystemExit('请先安装 ultralytics：pip install ultralytics') from e

    root = Path(__file__).resolve().parents[1]
    data_yaml = root / 'datasets' / 'data.yaml'
    runs_dir = root / 'model-training' / 'runs'
    runs_dir.mkdir(parents=True, exist_ok=True)

    model = YOLO('yolov8n.pt')
    result = model.train(
        data=str(data_yaml),
        epochs=30,
        imgsz=640,
        batch=8,
        project=str(runs_dir),
        name='yolov8_security_demo',
        exist_ok=True,
    )
    print('训练完成:', result)
    print('最佳权重通常位于: model-training/runs/yolov8_security_demo/weights/best.pt')


if __name__ == '__main__':
    main()
