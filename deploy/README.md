# 部署说明

## 方式一：Docker Compose（推荐）
```bash
cd deploy
docker-compose up -d --build
```

端口：
- MySQL: 3306
- 后端: 8080
- 推理服务: 5001

说明：
- 后端镜像已安装 `ffmpeg`，可直接执行视频抽帧检测
- 上传文件与抽帧图片保存在 `runtime_uploads/`
- 前端建议本地 `npm run dev`，并通过 Vite 代理访问后端接口

## 方式二：本地开发
本地运行视频抽帧功能前，请先安装：
- JDK 8+
- Maven
- MySQL 5.7+/8.0
- Python 3.10+
- ffmpeg

### 推理服务
```bash
cd inference-service
pip install -r requirements.txt
uvicorn app:app --reload --port 5001
```

### 后端
```bash
cd backend
mvn clean spring-boot:run
```

### 前端
```bash
cd frontend
npm install
npm run dev
```
