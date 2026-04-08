# models/demo-rule

这里放的是本次补充进去的**可直接联调示例模型**。

- `security_demo_rule_model.json`：演示模型配置文件
- 这个模型适配 `datasets/` 目录下的合成训练集图片
- 优点：不依赖大模型权重，拿到项目就能联调图片检测接口
- 限制：这是演示模型，不是生产级深度学习模型

如果你后续要换成真实模型：
1. 用 `model-training/` 里的脚本训练自己的 YOLO 模型
2. 把训练后的模型路径写到数据库 `model_version.model_path`
3. 推理服务按真实模型方式接入即可
