<template>
  <el-container style="height: 100%">
    <el-aside width="220px" class="aside">
      <div class="brand">安检识别系统</div>
      <el-menu :default-active="active" router>
        <el-menu-item index="/">统计看板</el-menu-item>
        <el-menu-item index="/detect">图片检测</el-menu-item>
        <el-menu-item index="/video-detect">视频帧检测</el-menu-item>
        <el-menu-item index="/tasks">历史任务</el-menu-item>

        <el-divider />

        <el-menu-item index="/reviews">人工复核</el-menu-item>

        <el-sub-menu index="admin" v-if="isAdmin">
          <template #title>系统管理</template>
          <el-menu-item index="/models">模型版本</el-menu-item>
          <el-menu-item index="/categories">危险品类别</el-menu-item>
          <el-menu-item index="/users">用户管理</el-menu-item>
          <el-menu-item index="/audits">审计日志</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div style="font-weight: 600">{{ title }}</div>
        <div style="display:flex; align-items:center; gap: 10px">
          <span style="color:#666">{{ user?.username }}</span>
          <el-button size="small" @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const active = computed(() => route.path)
const roles = JSON.parse(localStorage.getItem('roles') || '[]')
const user = JSON.parse(localStorage.getItem('user') || '{}')
const isAdmin = roles.includes('ADMIN')

const titleMap = {
  '/': '统计看板',
  '/detect': '图片检测',
  '/video-detect': '视频帧检测',
  '/tasks': '历史任务',
  '/reviews': '人工复核',
  '/models': '模型版本管理',
  '/categories': '危险品类别管理',
  '/users': '用户管理',
  '/audits': '审计日志'
}
const title = computed(() => titleMap[route.path] || '安检识别系统')

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('roles')
  localStorage.removeItem('user')
  router.replace('/login')
}
</script>

<style scoped>
.aside {
  background: #1f2937;
  color: white;
}
.brand {
  padding: 16px;
  font-size: 16px;
  font-weight: 700;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #eee;
}
.main {
  background: #f6f7fb;
}
.el-menu {
  border-right: none;
}
</style>
