# 基于深度学习的安检管制物品识别系统

本工程根据用户上传的《基于深度学习的安检管制物品识别系统项目说明文档（含数据库设计与字段说明）》整理并实现，覆盖如下交付内容：

- Vue 3 前端
- Spring Boot 后端
- Python 推理服务（支持 Mock / ONNX Runtime 双模式）
- MySQL 数据库脚本
- 视频抽帧检测（上传视频 → 抽帧 → 批量帧任务 → 批量推理 → 聚合结果）
- 模型训练与导出脚本模板
- 测试用例文档、设计说明、部署脚本

## 1. 已实现功能

### 1.1 前端
- 登录页
- 首页统计看板
- 在线图片检测中心
- 在线视频抽帧检测中心
- 历史任务列表与详情
- 视频父任务详情（帧列表、每帧原图、结果图、结果明细）
- 模型版本管理
- 危险品类别管理
- 用户管理
- 人工复核
- 审计日志查看

### 1.2 后端
- JWT 登录认证
- RBAC 基础角色控制
- 用户、类别、模型版本 CRUD
- 文件上传与资源登记
- 图片检测任务创建、推理调用、结果落库
- 视频抽帧检测：
  - 上传视频文件
  - ffmpeg 自动抽帧
  - 写入 `video_frame` 表
  - 为每一帧创建子任务（`FRAME`）
  - 批量调用推理服务
  - 聚合更新父任务（`VIDEO`）
- 任务历史查询与分页
- 人工复核与处置闭环
- 审计日志记录
- 统计分析接口

### 1.3 推理服务
- `/predict` 图片推理接口
- Mock 模式：无模型文件时可直接演示
- ONNX Runtime 模式：有模型文件时可切换到真实推理
- 支持阈值参数、模型路径、返回检测框与类别分数


## 1.4 本次新增：模型与训练集
- 已补充 `datasets/` 合成训练集（train / val / test + labels + data.yaml）
- 已补充 `models/demo-rule/security_demo_rule_model.json` 可直接联调的示例模型
- 已补充 `model-training/train_yolov8.py`、`evaluate.py`、`model-export/export_to_onnx.py`
- 已把数据库种子里的默认模型路径改成新补充的示例模型路径

## 2. 数据库新增说明（视频检测）

### 2.1 `detection_task` 扩展字段
- `batch_no`：视频批次号
- `parent_task_id`：父视频任务 ID
- `frame_no`：第几帧
- `frame_time_ms`：帧对应视频时间点（毫秒）

### 2.2 新增 `video_frame`
用于保存视频文件、抽帧图片、父任务、子任务之间的关系，并记录帧号、时间点、处理状态。

## 3. 快速启动

### 3.1 推荐方式：Docker Compose
```bash
cd deploy
docker-compose up -d --build
```

说明：
- MySQL 会自动执行 `sql/schema.sql` 和 `sql/seed.sql`
- 后端镜像已内置 `ffmpeg`
- 上传文件和抽帧结果会落到 `runtime_uploads/`

### 3.2 本地开发方式

#### 推理服务
```bash
cd inference-service
pip install -r requirements.txt
py -m uvicorn app:app --reload --port 5001
```

#### 后端
本地启动后端前，请先安装：
- JDK 8
- Maven
- MySQL 5.7+/8.0
- ffmpeg

```bash
cd backend
mvn clean spring-boot:run
```

#### 前端
```bash
cd frontend
npm install
npm run dev
```


### 3.3 模型与训练集使用
```bash
# 1) 直接使用内置示例模型联调
# 数据库默认模型路径：../models/demo-rule/security_demo_rule_model.json

# 2) 如需训练 YOLOv8
pip install -r model-training/requirements.txt
python model-training/train_yolov8.py
python model-export/export_to_onnx.py
```

## 4. 默认账号
- 管理员：admin / 123456
- 安检员：inspector / 123456

## 5. 视频抽帧检测接口
- `POST /api/tasks/detect-video`
  - 入参：`file`、`threshold`、`modelVersionId`、`frameIntervalSeconds`、`maxFrames`
  - 处理流程：上传视频 → 抽帧 → 批量建子任务 → 批量推理 → 聚合父任务

## 6. 说明
1. 这套工程已具备完整原型链路，可直接作为毕业设计系统基础版本。
2. 当前推理服务默认使用 Mock 结果，保证前后端与数据库链路可直接跑通。
3. 若后续需要真实视频检测效果，可在当前基础上把 ONNX 模型接入推理服务，并调优抽帧策略与批量并发参数。
