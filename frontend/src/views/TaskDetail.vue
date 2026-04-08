<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center">
        <span>任务详情</span>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </template>

    <el-descriptions :column="4" border v-if="task">
      <el-descriptions-item label="任务号">{{ task.taskNo }}</el-descriptions-item>
      <el-descriptions-item label="任务类型">{{ task.taskType }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ task.status }}</el-descriptions-item>
      <el-descriptions-item label="阈值">{{ task.confidenceThreshold }}</el-descriptions-item>
      <el-descriptions-item label="批次号">{{ task.batchNo || '-' }}</el-descriptions-item>
      <el-descriptions-item label="父任务ID">{{ task.parentTaskId || '-' }}</el-descriptions-item>
      <el-descriptions-item label="帧号">{{ task.frameNo || '-' }}</el-descriptions-item>
      <el-descriptions-item label="帧时间(ms)">{{ task.frameTimeMs || '-' }}</el-descriptions-item>
      <el-descriptions-item label="命中">{{ task.hitFlag === 1 ? '是' : '否' }}</el-descriptions-item>
      <el-descriptions-item label="目标数">{{ task.totalObjects }}</el-descriptions-item>
      <el-descriptions-item label="耗时(ms)">{{ task.costMs }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ task.createdAt }}</el-descriptions-item>
      <el-descriptions-item label="错误信息" :span="4">{{ task.errorMessage || '-' }}</el-descriptions-item>
    </el-descriptions>

    <template v-if="task?.taskType === 'VIDEO'">
      <el-divider />
      <el-descriptions :column="4" border v-if="videoSummary">
        <el-descriptions-item label="总帧数">{{ videoSummary.totalFrames }}</el-descriptions-item>
        <el-descriptions-item label="成功帧">{{ videoSummary.successFrames }}</el-descriptions-item>
        <el-descriptions-item label="失败帧">{{ videoSummary.failedFrames }}</el-descriptions-item>
        <el-descriptions-item label="命中帧">{{ videoSummary.hitFrames }}</el-descriptions-item>
      </el-descriptions>

      <div v-if="sourceFile?.fileUrl" style="margin-top: 12px">
        <el-alert title="原始视频文件" type="info" :closable="false" />
        <video :src="sourceFile.fileUrl" controls style="width: 100%; max-height: 360px; margin-top: 8px; background:#000" />
      </div>

      <el-divider />
      <el-table :data="frames" style="width: 100%" height="520">
        <el-table-column prop="frame.frameNo" label="帧号" width="80" />
        <el-table-column prop="frame.frameTimeMs" label="时间(ms)" width="110" />
        <el-table-column prop="task.status" label="状态" width="120" />
        <el-table-column prop="task.totalObjects" label="目标数" width="90" />
        <el-table-column label="原始帧" width="180">
          <template #default="{ row }">
            <img v-if="row.frame_file?.fileUrl" :src="row.frame_file.fileUrl" class="thumb" />
          </template>
        </el-table-column>
        <el-table-column label="结果图" width="180">
          <template #default="{ row }">
            <img v-if="row.result_image?.fileUrl" :src="row.result_image.fileUrl" class="thumb" />
          </template>
        </el-table-column>
        <el-table-column label="识别结果">
          <template #default="{ row }">
            <div v-if="row.results?.length">
              <el-tag v-for="(r, idx) in row.results" :key="idx" size="small" style="margin-right: 6px; margin-bottom: 6px">
                {{ r.labelName }} {{ r.confidenceScore }}
              </el-tag>
            </div>
            <span v-else style="color:#999">无目标</span>
          </template>
        </el-table-column>
        <el-table-column label="子任务" width="120">
          <template #default="{ row }">
            <el-button v-if="row.task?.id" size="small" @click="openChild(row.task.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <template v-else>
      <el-divider />
      <div v-if="sourceFile?.fileUrl" style="margin: 12px 0">
        <el-alert :title="task?.taskType === 'FRAME' ? '原始帧图片' : '原始图片'" type="info" :closable="false" />
        <img :src="sourceFile.fileUrl" style="max-width: 100%; margin-top: 8px; border: 1px solid #eee" />
      </div>

      <div v-if="resultImageUrl" style="margin: 12px 0">
        <el-alert title="结果图（后端生成）" type="success" :closable="false" />
        <img :src="resultImageUrl" style="max-width: 100%; margin-top: 8px; border: 1px solid #eee" />
      </div>

      <el-table :data="results" style="width: 100%">
        <el-table-column prop="labelName" label="类别" width="160" />
        <el-table-column prop="confidenceScore" label="置信度" width="110" />
        <el-table-column label="bbox">
          <template #default="{ row }">
            [{{ row.bboxXmin }},{{ row.bboxYmin }},{{ row.bboxXmax }},{{ row.bboxYmax }}]
          </template>
        </el-table-column>
      </el-table>

      <el-divider />

      <el-row :gutter="12">
        <el-col :span="12">
          <el-card>
            <template #header>提交复核</template>
            <el-form label-position="top">
              <el-form-item label="复核结果">
                <el-select v-model="review.reviewResult" style="width: 100%">
                  <el-option label="确认命中（CONFIRMED）" value="CONFIRMED" />
                  <el-option label="误报（FALSE_POSITIVE）" value="FALSE_POSITIVE" />
                  <el-option label="漏报（MISSED）" value="MISSED" />
                </el-select>
              </el-form-item>
              <el-form-item label="处置状态">
                <el-switch v-model="processed" active-text="已处置" inactive-text="未处置" />
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="review.reviewComment" type="textarea" rows="3" />
              </el-form-item>
              <el-button type="primary" :loading="submitting" @click="submit">提交</el-button>
            </el-form>
          </el-card>
        </el-col>

        <el-col :span="12">
          <el-card>
            <template #header>复核记录</template>
            <el-table :data="reviews" height="260">
              <el-table-column prop="reviewResult" label="结果" width="140" />
              <el-table-column prop="processedFlag" label="处置" width="90">
                <template #default="{ row }">{{ row.processedFlag === 1 ? '已处置' : '未处置' }}</template>
              </el-table-column>
              <el-table-column prop="createdAt" label="时间" width="180" />
              <el-table-column prop="reviewComment" label="备注" />
            </el-table>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </el-card>
</template>

<script setup>
import { onMounted, ref, reactive, watch } from 'vue'
import { api } from '../api'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const id = ref(route.params.id)

const task = ref(null)
const sourceFile = ref(null)
const results = ref([])
const reviews = ref([])
const resultImageUrl = ref('')
const frames = ref([])
const videoSummary = ref(null)

const processed = ref(true)
const review = reactive({
  taskId: Number(id.value),
  reviewResult: 'CONFIRMED',
  reviewComment: '',
  correctedCategoryId: null,
  processedFlag: 1
})

const submitting = ref(false)

async function load() {
  try {
    const res = await api.taskDetail(id.value)
    if (!res.success) throw new Error(res.message)
    task.value = res.data.task
    sourceFile.value = res.data.source_file || null
    results.value = res.data.results || []
    frames.value = res.data.frames || []
    videoSummary.value = res.data.video_summary || null
    resultImageUrl.value = res.data.result_image?.fileUrl || ''
    if (task.value?.taskType !== 'VIDEO') {
      await loadReviews()
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载失败')
  }
}

async function loadReviews() {
  const res = await api.reviews({ taskId: id.value })
  if (res.success) reviews.value = res.data || []
}

async function submit() {
  submitting.value = true
  try {
    review.processedFlag = processed.value ? 1 : 0
    const res = await api.createReview(review)
    if (!res.success) throw new Error(res.message)
    ElMessage.success('提交成功')
    review.reviewComment = ''
    await loadReviews()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

function openChild(childId) {
  router.push(`/tasks/${childId}`)
}

watch(() => route.params.id, (val) => {
  id.value = val
  review.taskId = Number(val)
  load()
})

onMounted(load)
</script>

<style scoped>
.thumb {
  width: 140px;
  height: 88px;
  object-fit: cover;
  border: 1px solid #eee;
}
</style>
