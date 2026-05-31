import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../views/Layout.vue'
import Dashboard from '../views/Dashboard.vue'
import TopicManage from '../views/TopicManage.vue'
import TaskManage from '../views/TaskManage.vue'
import Analysis from '../views/Analysis.vue'
import Summary from '../views/Summary.vue'
import AdminManage from '../views/AdminManage.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: Login
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: Dashboard
      },
      {
        path: 'topics',
        name: 'TopicManage',
        component: TopicManage
      },
      {
        path: 'tasks',
        name: 'TaskManage',
        component: TaskManage
      },
      {
        path: 'analysis',
        name: 'Analysis',
        component: Analysis
      },
      {
        path: 'summary',
        name: 'Summary',
        component: Summary
      },
      {
        path: 'admin',
        name: 'AdminManage',
        component: AdminManage
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const role = localStorage.getItem('role')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else if (to.path === '/admin' && role !== 'ADMIN') {
    next('/dashboard')
  } else {
    next()
  }
})

export default router
