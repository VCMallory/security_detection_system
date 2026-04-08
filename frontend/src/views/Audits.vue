<template>
  <el-card>
    <template #header>审计日志（管理员）</template>

    <el-table :data="records" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="operatorName" label="操作人" width="140" />
      <el-table-column prop="operationType" label="类型" width="160" />
      <el-table-column prop="bizType" label="对象" width="120" />
      <el-table-column prop="bizId" label="对象ID" width="110" />
      <el-table-column prop="operationResult" label="结果" width="110" />
      <el-table-column prop="createdAt" label="时间" width="180" />
      <el-table-column prop="detail" label="详情" />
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
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { ElMessage } from 'element-plus'

const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

async function load() {
  try {
    const res = await api.audits({ page: page.value, size: size.value, mine: 0 })
    if (!res.success) throw new Error(res.message)
    total.value = res.data.total
    records.value = res.data.records
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载失败')
  }
}

onMounted(load)
</script>
