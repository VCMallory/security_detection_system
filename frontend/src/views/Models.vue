<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center">
        <span>模型版本管理</span>
        <el-button type="primary" @click="open()">新增模型</el-button>
      </div>
    </template>

    <el-table :data="rows" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="modelName" label="模型" width="140" />
      <el-table-column prop="versionNo" label="版本" width="120" />
      <el-table-column prop="frameworkType" label="方式" width="140" />
      <el-table-column prop="modelPath" label="路径" />
      <el-table-column prop="thresholdDefault" label="默认阈值" width="120" />
      <el-table-column prop="isActive" label="启用" width="90">
        <template #default="{ row }">
          <el-tag :type="row.isActive===1?'success':'info'">{{ row.isActive===1?'是':'否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button size="small" type="success" :disabled="row.isActive===1" @click="activate(row)">启用</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" title="模型版本" width="600px">
      <el-form label-position="top">
        <el-form-item label="模型名称"><el-input v-model="form.modelName" /></el-form-item>
        <el-form-item label="版本号"><el-input v-model="form.versionNo" /></el-form-item>
        <el-form-item label="推理方式（python_service/onnx）"><el-input v-model="form.frameworkType" /></el-form-item>
        <el-form-item label="模型路径"><el-input v-model="form.modelPath" /></el-form-item>
        <el-form-item label="输入尺寸"><el-input v-model="form.inputSize" /></el-form-item>
        <el-form-item label="默认阈值"><el-input-number v-model="form.thresholdDefault" :min="0" :max="1" :step="0.05" /></el-form-item>
        <el-form-item label="是否启用"><el-switch v-model="activeSwitch" active-text="启用" inactive-text="不启用" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const rows = ref([])
const visible = ref(false)
const saving = ref(false)
const editingId = ref(null)

const form = reactive({
  modelName: '',
  versionNo: '',
  frameworkType: 'python_service',
  modelPath: 'models/yolov5.onnx',
  inputSize: '640x640',
  thresholdDefault: 0.25,
  isActive: 0,
  remark: ''
})
const activeSwitch = ref(false)

async function load() {
  const res = await api.models()
  if (res.success) rows.value = res.data || []
}

function open(row) {
  editingId.value = row?.id || null
  Object.assign(form, {
    modelName: row?.modelName || '',
    versionNo: row?.versionNo || '',
    frameworkType: row?.frameworkType || 'python_service',
    modelPath: row?.modelPath || '',
    inputSize: row?.inputSize || '640x640',
    thresholdDefault: row?.thresholdDefault ?? 0.25,
    isActive: row?.isActive ?? 0,
    remark: row?.remark || ''
  })
  activeSwitch.value = (form.isActive === 1)
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    form.isActive = activeSwitch.value ? 1 : 0
    let res
    if (editingId.value) res = await api.updateModel(editingId.value, form)
    else res = await api.createModel(form)
    if (!res.success) throw new Error(res.message)
    ElMessage.success('保存成功')
    visible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function activate(row) {
  const res = await api.activateModel(row.id)
  if (res.success) { ElMessage.success('已启用'); load() }
  else ElMessage.error(res.message || '失败')
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该模型？', '提示', { type: 'warning' })
  const res = await api.deleteModel(row.id)
  if (res.success) { ElMessage.success('已删除'); load() }
  else ElMessage.error(res.message || '失败')
}

onMounted(load)
</script>
