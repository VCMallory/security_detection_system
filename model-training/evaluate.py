"""YOLOv8 评估脚本示例"""
from pathlib import Path


def main():
    try:
        from ultralytics import YOLO
    except Exception as e:
        raise SystemExit('请先安装 ultralytics：pip install ultralytics') from e

    root = Path(__file__).resolve().parents[1]
    weights = root / 'model-training' / 'runs' / 'yolov8_security_demo' / 'weights' / 'best.pt'
    data_yaml = root / 'datasets' / 'data.yaml'
    if not weights.exists():
        raise SystemExit(f'未找到权重文件：{weights}')

    model = YOLO(str(weights))
    metrics = model.val(data=str(data_yaml))
    print(metrics)


if __name__ == '__main__':
    main()
