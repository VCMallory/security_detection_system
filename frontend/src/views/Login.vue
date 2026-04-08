<template>
  <div class="login-wrap">
    <el-card class="card">
      <h2 style="margin: 0 0 16px 0">安检管制物品识别系统</h2>
      <el-form :model="form" label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="admin / inspector" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="123456" />
        </el-form-item>
        <el-button type="primary" style="width: 100%" @click="onLogin" :loading="loading">登录</el-button>
      </el-form>
      <div style="margin-top: 12px; color: #999; font-size: 12px">
        默认账号：admin / 123456，inspector / 123456
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '../api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })

async function onLogin() {
  loading.value = true
  try {
    const res = await api.login(form)
    if (!res.success) throw new Error(res.message || '登录失败')
    localStorage.setItem('token', res.data.token)
    localStorage.setItem('roles', JSON.stringify(res.data.roles || []))
    localStorage.setItem('user', JSON.stringify(res.data.user || {}))
    ElMessage.success('登录成功')
    router.replace('/')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f6f7fb;
}
.card {
  width: 380px;
}
</style>
