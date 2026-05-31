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
    component: Login,
    meta: { public: true }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: Dashboard,
        meta: { step: 1, order: 1, title: '话题发现' }
      },
      {
        path: 'topics',
        name: 'TopicManage',
        component: TopicManage,
        meta: { step: 2, order: 2, title: '话题池' }
      },
      {
        path: 'tasks',
        name: 'TaskManage',
        component: TaskManage,
        meta: { step: 3, order: 3, title: '采集进度' }
      },
      {
        path: 'analysis',
        name: 'Analysis',
        component: Analysis,
        meta: { step: 4, order: 4, title: '舆情分析' }
      },
      {
        path: 'summary',
        name: 'Summary',
        component: Summary,
        meta: { step: 5, order: 5, title: 'AI 智能总结' }
      },
      {
        path: 'admin',
        name: 'AdminManage',
        component: AdminManage,
        meta: { adminOnly: true, order: 6, title: '系统设置' }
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
  const toOrder = Number(to.meta.order || 0)
  const fromOrder = Number(from.meta.order || 0)
  to.meta.transitionName = toOrder >= fromOrder ? 'page-forward' : 'page-back'

  if (to.path !== '/login' && !token) {
    next('/login')
  } else if (to.path === '/admin' && role !== 'ADMIN') {
    next('/dashboard')
  } else {
    next()
  }
})

export default router
