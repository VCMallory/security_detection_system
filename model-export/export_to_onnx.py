"""YOLOv8 导出 ONNX 示例"""
from pathlib import Path


def main():
    try:
        from ultralytics import YOLO
    except Exception as e:
        raise SystemExit('请先安装 ultralytics：pip install ultralytics') from e

    root = Path(__file__).resolve().parents[1]
    weights = root / 'model-training' / 'runs' / 'yolov8_security_demo' / 'weights' / 'best.pt'
    if not weights.exists():
        raise SystemExit(f'未找到权重文件：{weights}')

    model = YOLO(str(weights))
    out = model.export(format='onnx')
    print('已导出 ONNX：', out)


if __name__ == '__main__':
    main()
