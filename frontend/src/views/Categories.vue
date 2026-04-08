<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center">
        <span>危险品类别管理</span>
        <el-button type="primary" @click="open()">新增类别</el-button>
      </div>
    </template>

    <el-table :data="rows" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="categoryCode" label="编码" width="160" />
      <el-table-column prop="categoryName" label="名称" width="160" />
      <el-table-column prop="riskLevel" label="风险" width="80" />
      <el-table-column prop="status" label="启用" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status===1?'success':'info'">{{ row.status===1?'启用':'禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="说明" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" title="类别" width="520px">
      <el-form label-position="top">
        <el-form-item label="编码"><el-input v-model="form.categoryCode" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.categoryName" /></el-form-item>
        <el-form-item label="风险等级(1-5)"><el-input-number v-model="form.riskLevel" :min="1" :max="5" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="activeSwitch" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" /></el-form-item>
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
  categoryCode: '',
  categoryName: '',
  riskLevel: 3,
  description: '',
  status: 1,
  sortNo: 1
})
const activeSwitch = ref(true)

async function load() {
  const res = await api.categories()
  if (res.success) rows.value = res.data || []
}

function open(row) {
  editingId.value = row?.id || null
  Object.assign(form, {
    categoryCode: row?.categoryCode || '',
    categoryName: row?.categoryName || '',
    riskLevel: row?.riskLevel ?? 3,
    description: row?.description || '',
    status: row?.status ?? 1,
    sortNo: row?.sortNo ?? 1
  })
  activeSwitch.value = (form.status === 1)
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    form.status = activeSwitch.value ? 1 : 0
    let res
    if (editingId.value) res = await api.updateCategory(editingId.value, form)
    else res = await api.createCategory(form)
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

async function remove(row) {
  await ElMessageBox.confirm('确认删除该类别？', '提示', { type: 'warning' })
  const res = await api.deleteCategory(row.id)
  if (res.success) { ElMessage.success('已删除'); load() }
  else ElMessage.error(res.message || '失败')
}

onMounted(load)
</script>
