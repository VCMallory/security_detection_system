<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center; gap: 12px; flex-wrap: wrap;">
        <span>历史任务</span>
        <div style="display:flex; gap: 12px; align-items:center; flex-wrap: wrap;">
          <el-switch v-model="mine" active-text="只看我的" inactive-text="看全部（管理员）" />
          <el-switch v-model="rootOnly" active-text="只看父任务/单图任务" inactive-text="包含视频子帧任务" />
        </div>
      </div>
    </template>

    <el-table :data="records" style="width: 100%">
      <el-table-column prop="taskNo" label="任务号" width="220" />
      <el-table-column prop="taskType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.taskType === 'VIDEO' ? 'warning' : (row.taskType === 'FRAME' ? 'info' : 'success')">{{ row.taskType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="batchNo" label="批次号" width="170" />
      <el-table-column prop="frameNo" label="帧号" width="80" />
      <el-table-column prop="status" label="状态" width="140" />
      <el-table-column prop="hitFlag" label="命中" width="80">
        <template #default="{ row }">
          <el-tag :type="row.hitFlag === 1 ? 'danger' : 'success'">{{ row.hitFlag === 1 ? '是' : '否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="totalObjects" label="目标数" width="90" />
      <el-table-column prop="costMs" label="耗时(ms)" width="110" />
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" @click="go(row.id)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="display:flex; justify-content:flex-end; margin-top:12px">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="size"
        @current-change="(p)=>{page=p;load()}"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { api } from '../api'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const mine = ref(true)
const rootOnly = ref(true)

async function load() {
  try {
    const res = await api.tasks({ page: page.value, size: size.value, mine: mine.value ? 1 : 0, rootOnly: rootOnly.value ? 1 : 0 })
    if (!res.success) throw new Error(res.message)
    total.value = res.data.total
    records.value = res.data.records
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载失败')
  }
}

function go(id) {
  router.push(`/tasks/${id}`)
}

watch([mine, rootOnly], () => { page.value = 1; load() })
onMounted(load)
</script>
