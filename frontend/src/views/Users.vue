<template>
  <el-card>
    <template #header>
      <div style="display:flex; justify-content: space-between; align-items:center">
        <span>用户管理（管理员）</span>
        <el-button type="primary" @click="open()">新增用户</el-button>
      </div>
    </template>

    <el-table :data="rows" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="160" />
      <el-table-column prop="realName" label="姓名" width="160" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status===1?'success':'info'">{{ row.status===1?'启用':'禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginTime" label="最近登录" width="180" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" title="用户" width="560px">
      <el-form label-position="top">
        <el-form-item label="用户名"><el-input v-model="form.username" :disabled="!!editingId" /></el-form-item>
        <el-form-item label="密码（不填则保持不变/创建默认 123456）"><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="activeSwitch" /></el-form-item>
        <el-form-item label="角色（ADMIN/INSPECTOR）">
          <el-select v-model="form.roleCodes" multiple style="width:100%">
            <el-option label="ADMIN" value="ADMIN" />
            <el-option label="INSPECTOR" value="INSPECTOR" />
          </el-select>
        </el-form-item>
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
  username: '',
  password: '',
  realName: '',
  phone: '',
  email: '',
  status: 1,
  roleCodes: ['INSPECTOR']
})
const activeSwitch = ref(true)

async function load() {
  const res = await api.users()
  if (res.success) rows.value = res.data || []
}

function open(row) {
  editingId.value = row?.id || null
  Object.assign(form, {
    username: row?.username || '',
    password: '',
    realName: row?.realName || '',
    phone: row?.phone || '',
    email: row?.email || '',
    status: row?.status ?? 1,
    roleCodes: row?.roleCodes || ['INSPECTOR']
  })
  activeSwitch.value = (form.status === 1)
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    form.status = activeSwitch.value ? 1 : 0
    let res
    if (editingId.value) res = await api.updateUser(editingId.value, form)
    else res = await api.createUser(form)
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
  await ElMessageBox.confirm('确认删除该用户？', '提示', { type: 'warning' })
  const res = await api.deleteUser(row.id)
  if (res.success) { ElMessage.success('已删除'); load() }
  else ElMessage.error(res.message || '失败')
}

onMounted(load)
</script>
