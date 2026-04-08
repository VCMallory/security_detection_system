# 模型训练说明

这个目录现在支持两类起点：

- 通用官方 YOLO 权重，例如 `yolov8m.pt`
- 公开安检/X-Ray 预训练权重，例如 `PIDray / SIXray / OPIXray / HiXray`

## 1. 安装依赖

```bash
pip install -r model-training/requirements.txt
```

## 2. 下载公开预训练权重

下载单个模型：

```bash
python model-training/download_pretrained.py --model yolov8_pidray_public
```

下载全部公开模型：

```bash
python model-training/download_pretrained.py --all
```

默认会下载到 `models/pretrained/<catalogId>/best.pt`。

## 3. 基于公开模型继续训练

直接从模型目录里挑一个公开权重做微调：

```bash
python model-training/train_yolov8.py --catalog-model yolov8_pidray_public --epochs 80 --name pidray_finetune
```

也可以手动指定权重：

```bash
python model-training/train_yolov8.py --weights models/pretrained/yolov8_pidray_public/best.pt --epochs 80 --name pidray_finetune
```

如果只想从官方 YOLO 通用权重开始训练：

```bash
python model-training/train_yolov8.py --weights yolov8m.pt --epochs 80 --name yolo8m_from_scratch
```

## 4. 评估

```bash
python model-training/evaluate.py --weights model-training/runs/pidray_finetune/weights/best.pt
```

## 5. 导出 ONNX

```bash
python model-export/export_to_onnx.py --weights model-training/runs/pidray_finetune/weights/best.pt --simplify
```

## 6. 推荐流程

1. 先用公开预训练模型直接跑通图片和视频检测。
2. 再用你自己的安检数据或公开数据集继续微调。
3. 最后把导出的 `best.pt` 或 `best.onnx` 注册到系统模型管理里并启用。

## 7. 公开权重来源说明

当前内置目录中的公开模型来自公开研究仓库与 Hugging Face 权重仓库，主要用于学术研究或原型验证。正式商用前，请务必检查各数据集和权重的许可范围。
