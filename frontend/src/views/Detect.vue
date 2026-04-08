<template>
  <el-card>
    <template #header>上传图片并在线检测</template>

    <el-form inline>
      <el-form-item label="检测模型">
        <el-select v-model="modelVersionId" clearable filterable placeholder="留空则使用当前启用模型" style="width: 320px">
          <el-option v-for="item in models" :key="item.id" :label="formatModel(item)" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="置信度阈值">
        <el-input-number v-model="threshold" :min="0" :max="1" :step="0.05" />
      </el-form-item>
    </el-form>

    <el-alert
      v-if="activeModel"
      :title="`当前启用模型：${formatModel(activeModel)}`"
      type="info"
      :closable="false"
      style="margin-bottom: 12px"
    />

    <el-upload
      drag
      :auto-upload="false"
      :limit="1"
      accept="image/*"
      :on-change="onFileChange"
      style="margin-top: 12px"
    >
      <el-icon><UploadFilled /></el-icon>
      <div class="el-upload__text">拖拽图片到此处或点击选择</div>
    </el-upload>

    <el-button type="primary" style="margin-top: 12px" :loading="loading" @click="onDetect" :disabled="!file">
      开始检测
    </el-button>

    <el-divider />

    <div v-if="previewUrl" class="preview-wrap">
      <div class="img-wrap">
        <img :src="previewUrl" ref="imgEl" @load="syncSize" />
        <div
          v-for="(r, idx) in results"
          :key="idx"
          class="bbox"
          :style="bboxStyle(r)"
        >
          <div class="tag">{{ r.labelName }} {{ r.confidenceScore }}</div>
        </div>
      </div>

      <el-table :data="results" style="width: 560px" height="420">
        <el-table-column prop="labelName" label="类别" width="160" />
        <el-table-column prop="confidenceScore" label="置信度" width="100" />
        <el-table-column label="bbox">
          <template #default="{ row }">
            [{{ row.bboxXmin }}, {{ row.bboxYmin }}, {{ row.bboxXmax }}, {{ row.bboxYmax }}]
          </template>
        </el-table-column>
      </el-table>
    </div>
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'

const threshold = ref(0.25)
const modelVersionId = ref(null)
const loading = ref(false)
const file = ref(null)
const previewUrl = ref('')
const taskId = ref(null)
const results = ref([])
const models = ref([])

const imgEl = ref(null)
const imgNatural = ref({ w: 1, h: 1 })
const imgDisplayed = ref({ w: 1, h: 1 })

const activeModel = computed(() => models.value.find(item => item.isActive === 1) || null)

async function loadModels() {
  const res = await api.models()
  if (res.success) models.value = res.data || []
}

function onFileChange(uploadFile) {
  file.value = uploadFile.raw
  previewUrl.value = URL.createObjectURL(uploadFile.raw)
  results.value = []
  taskId.value = null
}

function syncSize() {
  if (!imgEl.value) return
  imgNatural.value = { w: imgEl.value.naturalWidth, h: imgEl.value.naturalHeight }
  imgDisplayed.value = { w: imgEl.value.clientWidth, h: imgEl.value.clientHeight }
}

function bboxStyle(r) {
  const sx = imgDisplayed.value.w / imgNatural.value.w
  const sy = imgDisplayed.value.h / imgNatural.value.h
  return {
    left: `${r.bboxXmin * sx}px`,
    top: `${r.bboxYmin * sy}px`,
    width: `${(r.bboxXmax - r.bboxXmin) * sx}px`,
    height: `${(r.bboxYmax - r.bboxYmin) * sy}px`,
  }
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
    if (modelVersionId.value !== null && modelVersionId.value !== undefined) {
      fd.append('modelVersionId', modelVersionId.value)
    }

    const res = await api.detect(fd)
    if (!res.success) throw new Error(res.message)
    taskId.value = res.data.taskId

    const detail = await api.taskDetail(taskId.value)
    if (!detail.success) throw new Error(detail.message)
    results.value = detail.data.results || []
    ElMessage.success(`检测完成：命中 ${results.value.length} 个目标`)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '检测失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadModels)
</script>

<style scoped>
.preview-wrap {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.img-wrap {
  position: relative;
  width: 520px;
  height: 420px;
  background: #00000008;
  overflow: hidden;
}

.img-wrap img {
  max-width: 520px;
  max-height: 420px;
  display: block;
  margin: 0 auto;
}

.bbox {
  position: absolute;
  border: 2px solid #f56c6c;
  box-sizing: border-box;
}

.tag {
  position: absolute;
  top: -18px;
  left: 0;
  background: #f56c6c;
  color: white;
  font-size: 12px;
  padding: 0 4px;
}
</style>
