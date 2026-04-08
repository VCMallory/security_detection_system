# 模型训练说明

本次已经补充：
- `datasets/`：可直接训练的合成数据集
- `model-training/train_yolov8.py`：YOLOv8 训练脚本
- `model-training/evaluate.py`：评估脚本
- `model-export/export_to_onnx.py`：导出 ONNX 脚本
- `models/demo-rule/security_demo_rule_model.json`：可直接联调的示例模型

## 推荐流程
1. 先用 `models/demo-rule/security_demo_rule_model.json` 跑通前后端接口和数据库联调
2. 再执行 YOLOv8 训练脚本训练真正的深度学习模型
3. 训练完成后，把 `best.pt` 或导出的 `onnx` 路径写入数据库 `model_version.model_path`
4. 将推理服务切换到真实模型接入方式
