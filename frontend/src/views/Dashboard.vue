<template>
  <el-row :gutter="12">
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">任务总数</div>
          <div class="kpi-value">{{ d.task_total ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">命中危险品</div>
          <div class="kpi-value">{{ d.hit_total ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">成功任务</div>
          <div class="kpi-value">{{ d.task_success ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">失败任务</div>
          <div class="kpi-value">{{ d.task_failed ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
  </el-row>

  <el-row :gutter="12" style="margin-top: 12px">
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">视频任务</div>
          <div class="kpi-value">{{ d.task_video ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card>
        <div class="kpi">
          <div class="kpi-title">帧子任务</div>
          <div class="kpi-value">{{ d.task_frame ?? '-' }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card>
        <template #header>近 7 天任务量</template>
        <div ref="chart1" style="height: 320px" />
      </el-card>
    </el-col>
  </el-row>

  <el-row :gutter="12" style="margin-top: 12px">
    <el-col :span="24">
      <el-card>
        <template #header>按类别统计（目标框数量）</template>
        <div ref="chart2" style="height: 320px" />
      </el-card>
    </el-col>
  </el-row>

  <el-row :gutter="12" style="margin-top: 12px">
    <el-col :span="12">
      <el-card>
        <template #header>简版 PR（基于复核）</template>
        <el-descriptions :column="4" border>
          <el-descriptions-item label="TP">{{ pr.tp }}</el-descriptions-item>
          <el-descriptions-item label="FP">{{ pr.fp }}</el-descriptions-item>
          <el-descriptions-item label="FN">{{ pr.fn }}</el-descriptions-item>
          <el-descriptions-item label="Precision">{{ (pr.precision * 100).toFixed(1) }}%</el-descriptions-item>
          <el-descriptions-item label="Recall">{{ (pr.recall * 100).toFixed(1) }}%</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card>
        <template #header>简版混淆（pred→actual）</template>
        <el-table :data="conf" height="240">
          <el-table-column prop="pred" label="预测" />
          <el-table-column prop="actual" label="实际" />
          <el-table-column prop="cnt" label="次数" width="90" />
        </el-table>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { api } from '../api'
import { ElMessage } from 'element-plus'

const chart1 = ref(null)
const chart2 = ref(null)
const d = ref({})
const pr = ref({ tp: 0, fp: 0, fn: 0, precision: 0, recall: 0 })
const conf = ref([])

function render() {
  if (chart1.value) {
    const c = echarts.init(chart1.value)
    const rows = d.value.last_7_days || []
    c.setOption({
      xAxis: { type: 'category', data: rows.map(r => r.day) },
      yAxis: { type: 'value' },
      tooltip: { trigger: 'axis' },
      series: [{ type: 'line', data: rows.map(r => r.cnt) }]
    })
  }
  if (chart2.value) {
    const c = echarts.init(chart2.value)
    const rows = d.value.by_category || []
    c.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: '60%',
        data: rows.map(r => ({ name: r.name, value: r.cnt }))
      }]
    })
  }
}

onMounted(async () => {
  try {
    const res = await api.dashboard()
    if (!res.success) throw new Error(res.message)
    d.value = res.data || {}
    render()

    const prRes = await api.__pr()
    if (prRes.success) pr.value = prRes.data || pr.value

    const cRes = await api.__confusion()
    if (cRes.success) conf.value = cRes.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载失败')
  }
})
</script>

<style scoped>
.kpi { display:flex; flex-direction: column; gap: 6px; }
.kpi-title { color:#666; font-size: 12px; }
.kpi-value { font-size: 28px; font-weight: 700; }
</style>
