import { createRouter, createWebHashHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../views/Layout.vue'
import Dashboard from '../views/Dashboard.vue'
import Detect from '../views/Detect.vue'
import VideoDetect from '../views/VideoDetect.vue'
import Tasks from '../views/Tasks.vue'
import TaskDetail from '../views/TaskDetail.vue'
import Models from '../views/Models.vue'
import Categories from '../views/Categories.vue'
import Users from '../views/Users.vue'
import Reviews from '../views/Reviews.vue'
import Audits from '../views/Audits.vue'

const routes = [
  { path: '/login', component: Login },
  {
    path: '/',
    component: Layout,
    children: [
      { path: '', component: Dashboard },
      { path: 'detect', component: Detect },
      { path: 'video-detect', component: VideoDetect },
      { path: 'tasks', component: Tasks },
      { path: 'tasks/:id', component: TaskDetail, props: true },
      { path: 'models', component: Models },
      { path: 'categories', component: Categories },
      { path: 'users', component: Users },
      { path: 'reviews', component: Reviews },
      { path: 'audits', component: Audits }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.path !== '/login') {
    const token = localStorage.getItem('token')
    if (!token) return '/login'
  }
})

export default router
