<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center">
        <span>人工复核记录</span>
        <el-input v-model="taskId" placeholder="按任务ID筛选（可选）" style="width: 220px" />
      </div>
    </template>

    <el-button size="small" @click="load">查询</el-button>

    <el-table :data="rows" style="width: 100%; margin-top: 12px">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="taskId" label="任务ID" width="110" />
      <el-table-column prop="reviewerId" label="复核人ID" width="110" />
      <el-table-column prop="reviewResult" label="结果" width="160" />
      <el-table-column prop="processedFlag" label="处置" width="90">
        <template #default="{ row }">{{ row.processedFlag===1?'已处置':'未处置' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="时间" width="180" />
      <el-table-column prop="reviewComment" label="备注" />
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { ElMessage } from 'element-plus'

const rows = ref([])
const taskId = ref('')

async function load() {
  try {
    const res = await api.reviews(taskId.value ? { taskId: taskId.value } : {})
    if (!res.success) throw new Error(res.message)
    rows.value = res.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载失败')
  }
}

onMounted(load)
</script>
