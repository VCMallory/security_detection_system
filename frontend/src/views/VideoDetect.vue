<template>
  <el-card>
    <template #header>上传视频并自动逐帧检测</template>

    <el-alert
      type="info"
      :closable="false"
      style="margin-bottom: 12px"
      title="流程：上传视频 -> 后端抽帧 -> 每帧调用同一模型推理 -> 汇总整段视频的检测结果"
    />

    <el-form inline>
      <el-form-item label="检测模型">
        <el-select v-model="modelVersionId" clearable filterable placeholder="留空则使用当前启用模型" style="width: 320px">
          <el-option v-for="item in models" :key="item.id" :label="formatModel(item)" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="置信度阈值">
        <el-input-number v-model="threshold" :min="0" :max="1" :step="0.05" />
      </el-form-item>
      <el-form-item label="抽帧间隔(秒)">
        <el-input-number v-model="frameIntervalSeconds" :min="1" :max="60" />
      </el-form-item>
      <el-form-item label="最大帧数">
        <el-input-number v-model="maxFrames" :min="1" :max="200" />
      </el-form-item>
    </el-form>

    <el-alert
      v-if="activeModel"
      :title="`当前启用模型：${formatModel(activeModel)}`"
      type="success"
      :closable="false"
      style="margin-bottom: 12px"
    />

    <el-upload
      drag
      :auto-upload="false"
      :limit="1"
      accept="video/*"
      :on-change="onFileChange"
      style="margin-top: 12px"
    >
      <el-icon><UploadFilled /></el-icon>
      <div class="el-upload__text">拖拽视频到此处或点击选择</div>
    </el-upload>

    <div style="margin-top: 12px; display:flex; gap: 12px; align-items:center">
      <el-button type="primary" :loading="loading" @click="onDetect" :disabled="!file">开始视频检测</el-button>
      <span v-if="file" style="color:#666">当前文件：{{ file.name }}</span>
    </div>

    <template v-if="result">
      <el-divider />
      <el-descriptions :column="4" border>
        <el-descriptions-item label="任务号">{{ result.taskNo }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ result.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ result.status }}</el-descriptions-item>
        <el-descriptions-item label="耗时(ms)">{{ result.costMs }}</el-descriptions-item>
        <el-descriptions-item label="抽帧数量">{{ result.frameCount }}</el-descriptions-item>
        <el-descriptions-item label="成功帧">{{ result.successFrames }}</el-descriptions-item>
        <el-descriptions-item label="失败帧">{{ result.failedFrames }}</el-descriptions-item>
        <el-descriptions-item label="命中帧">{{ result.hitFrames }}</el-descriptions-item>
        <el-descriptions-item label="目标总数" :span="2">{{ result.totalObjects }}</el-descriptions-item>
      </el-descriptions>
      <div style="margin-top: 12px">
        <el-button type="success" @click="goDetail">查看任务详情</el-button>
      </div>
    </template>
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const threshold = ref(0.25)
const modelVersionId = ref(null)
const frameIntervalSeconds = ref(1)
const maxFrames = ref(12)
const loading = ref(false)
const file = ref(null)
const result = ref(null)
const models = ref([])

const activeModel = computed(() => models.value.find(item => item.isActive === 1) || null)

async function loadModels() {
  const res = await api.models()
  if (res.success) models.value = res.data || []
}

function onFileChange(uploadFile) {
  file.value = uploadFile.raw
  result.value = null
}

function formatModel(item) {
  const suffix = item.isActive === 1 ? '（当前启用）' : ''
  return `${item.modelName} ${item.versionNo} ${suffix}`.trim()
}

async function onDetect() {
  if (!file.value) return
  loading.value = true
  try {
    const fd = new FormData()
    fd.append('file', file.value)
    fd.append('threshold', threshold.value)
    fd.append('frameIntervalSeconds', frameIntervalSeconds.value)
    fd.append('maxFrames', maxFrames.value)
    if (modelVersionId.value !== null && modelVersionId.value !== undefined) {
      fd.append('modelVersionId', modelVersionId.value)
    }

    const res = await api.detectVideo(fd)
    if (!res.success) throw new Error(res.message)
    result.value = res.data
    ElMessage.success(`视频检测完成：抽取 ${res.data.frameCount} 帧`)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '视频检测失败')
  } finally {
    loading.value = false
  }
}

function goDetail() {
  if (result.value?.taskId) router.push(`/tasks/${result.value.taskId}`)
}

onMounted(loadModels)
</script>
