# 安检管制物品识别系统

这是一个基于 `Vue 3 + Spring Boot + FastAPI` 的安检识别系统，当前已经支持：

- 图片检测
- 视频抽帧检测
- 模型版本管理
- 公开预训练模型目录
- YOLOv8 继续训练、评估与 ONNX 导出
- 任务留痕、人工复核、审计日志

## 1. 这次已经补上的能力

### 1.1 真实模型推理

`inference-service` 现在不再只是 `mock` 演示：

- 支持本地 `*.pt` / `*.onnx` 权重
- 支持 Hugging Face 直链权重
- 支持 Ultralytics 官方模型别名
- 图片和视频共用同一套检测链路

### 1.2 内置公开安检模型

系统已经内置一组公开预训练模型目录，启动后会自动同步到数据库：

- `YOLOv8-PIDray`
- `YOLOv8-SIXray`
- `YOLOv8-OPIXray`
- `YOLOv8-HiXray`

其中：

- `PIDray` 适合 12 类违禁品检测
- `SIXray` 适合常见违禁品通用检测
- `OPIXray` 更偏刀具专项和遮挡场景
- `HiXray` 更偏液体、打火机、充电宝、电子设备等细粒度识别

这些模型都可以直接用于图片，也可以直接用于视频逐帧检测。

### 1.3 类目兼容

后端已经补齐公开数据集常见类别，并加入标签别名映射，例如：

- `folding_knife` / `straight_knife` -> `knife`
- `portable_charger_1` / `portable_charger_2` -> `powerbank`
- `nonmetallic_lighter` -> `lighter`

这样公开模型输出的标签不会再大量落到 `UNKNOWN`。

## 2. 快速启动

### 2.1 推理服务

```bash
cd inference-service
pip install -r requirements.txt
py -m uvicorn app:app --reload --port 5001
```

### 2.2 后端

```bash
cd backend
mvn clean spring-boot:run
```

### 2.3 前端

```bash
cd frontend
npm install
npm run dev
```

## 3. 模型使用方式

### 3.1 直接使用公开预训练模型

启动后进入“模型版本管理”页面，可以看到公开模型库，支持：

- 查看数据集、适用场景、指标
- 一键导入到系统
- 一键设为启用模型

首次使用远程 Hugging Face 权重时，推理服务会自动下载并缓存模型。

### 3.2 使用本地训练好的模型

在模型管理页新增模型时，`modelPath` 支持：

- 本地路径，例如 `../models/pretrained/yolov8_pidray_public/best.pt`
- Hugging Face 直链
- Ultralytics 模型别名，例如 `yolov8m.pt`

## 4. 训练与导出

### 4.1 下载公开权重

```bash
python model-training/download_pretrained.py --model yolov8_pidray_public
```

### 4.2 基于公开模型继续训练

```bash
python model-training/train_yolov8.py --catalog-model yolov8_pidray_public --epochs 80 --name pidray_finetune
```

### 4.3 评估

```bash
python model-training/evaluate.py --weights model-training/runs/pidray_finetune/weights/best.pt
```

### 4.4 导出 ONNX

```bash
python model-export/export_to_onnx.py --weights model-training/runs/pidray_finetune/weights/best.pt --simplify
```

## 5. 默认账号

- 管理员：`admin / 123456`
- 安检员：`inspector / 123456`

## 6. 说明

1. 当前内置公开模型主要来自公开研究数据集与公开权重仓库，适合原型验证、课程设计和研究实验。
2. 如果你要在真实业务里追求更高精度，建议在你自己的安检机图像、视频抽帧数据上继续微调。
3. 某些公开数据集与权重仅限学术研究使用，正式商用前请务必核对许可范围。
