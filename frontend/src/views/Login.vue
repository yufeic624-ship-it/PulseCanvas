<template>
  <div class="login-page">
    <section class="product-panel">
      <div class="brand-lockup">
        <span class="logo-mark">
          <span class="logo-dot dot-blue" />
          <span class="logo-dot dot-green" />
          <span class="logo-dot dot-red" />
          <span class="logo-line" />
        </span>
        <div>
          <p>PulseCanvas</p>
          <h1>舆情画布</h1>
        </div>
      </div>

      <div class="hero-copy">
        <p class="eyebrow">微博舆情工作流平台</p>
        <h2>从热点发现、采集、情感研判到报告生成</h2>
        <p>
          用画布式流程串起选题、采集、分析和总结，让舆情监测从零散操作变成连续、可追踪的研判路径。
        </p>
      </div>

      <div class="workflow-strip">
        <div v-for="item in workflow" :key="item.title" class="workflow-item">
          <span :style="{ background: item.color }">{{ item.index }}</span>
          <strong>{{ item.title }}</strong>
          <em>{{ item.desc }}</em>
        </div>
      </div>

      <div class="scene-grid">
        <div>品牌监测</div>
        <div>公共事件研判</div>
        <div>风险预警</div>
      </div>
    </section>

    <section class="login-panel">
      <el-card class="login-card">
        <template #header>
          <div class="login-header">
            <span>开始分析</span>
            <el-tag effect="plain">Demo</el-tag>
          </div>
        </template>

        <el-segmented v-model="loginForm.role" :options="loginOptions" class="login-role" />
        <el-form :model="loginForm" :rules="rules" ref="formRef">
          <el-form-item prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="请输入用户名"
              prefix-icon="User"
              size="large"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              prefix-icon="Lock"
              size="large"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-button"
              :loading="loading"
              @click="handleLogin"
            >
              进入工作流
            </el-button>
          </el-form-item>
        </el-form>

        <div class="account-hints">
          <span>管理员：admin / 12345</span>
          <span>用户：user / 12345</span>
        </div>
      </el-card>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const workflow = [
  { index: '01', title: '选题', desc: '热搜发现与手动加入', color: '#18a0fb' },
  { index: '02', title: '采集', desc: 'Cookie 池异步抓取', color: '#1bc47d' },
  { index: '03', title: '分析', desc: '情感、趋势、风险', color: '#a259ff' },
  { index: '04', title: '报告', desc: '结论与证据链', color: '#ffb020' }
]

const loginForm = reactive({
  username: '',
  password: '',
  role: 'USER'
})

const loginOptions = [
  { label: '用户登录', value: 'USER' },
  { label: '管理员登录', value: 'ADMIN' }
]

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await login(loginForm)
        if (res.code !== 200 || !res.token) {
          throw new Error(res.message || '用户名或密码错误')
        }
        localStorage.setItem('token', res.token)
        localStorage.setItem('role', res.user.role)
        localStorage.setItem('username', res.user.username)
        ElMessage.success('登录成功')
        router.push(res.user.role === 'ADMIN' ? '/admin' : '/dashboard')
      } catch (error) {
        ElMessage.error('用户名或密码错误')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(380px, 0.85fr);
  min-height: 100vh;
  padding: 32px;
  gap: 28px;
  background:
    radial-gradient(circle at 12% 18%, rgba(24, 160, 251, 0.18), transparent 28%),
    radial-gradient(circle at 78% 26%, rgba(162, 89, 255, 0.16), transparent 26%),
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    #f7f8fb;
  background-size: auto, auto, 30px 30px, 30px 30px;
}

.product-panel,
.login-panel {
  min-height: calc(100vh - 64px);
}

.product-panel {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 34px;
  border: 1px solid rgba(17, 24, 39, 0.08);
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.05);
}

.brand-lockup {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-lockup p,
.brand-lockup h1,
.hero-copy h2,
.hero-copy p {
  margin: 0;
}

.brand-lockup p {
  color: #6b7280;
  font-weight: 800;
}

.brand-lockup h1 {
  font-size: 32px;
}

.logo-mark {
  position: relative;
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border: 2px solid #111827;
  border-radius: 46% 54% 48% 52%;
  background: #fff;
  box-shadow: 5px 7px 0 rgba(17, 24, 39, 0.08);
  transform: rotate(-2deg);
}

.logo-line {
  position: absolute;
  width: 38px;
  height: 18px;
  border-top: 4px solid #a259ff;
  border-right: 4px solid #ffb020;
  border-radius: 60% 35% 50% 40%;
  transform: rotate(-16deg);
}

.logo-dot {
  position: absolute;
  width: 9px;
  height: 9px;
  border-radius: 50%;
}

.dot-blue {
  left: 13px;
  bottom: 14px;
  background: #18a0fb;
}

.dot-green {
  left: 27px;
  top: 15px;
  background: #1bc47d;
}

.dot-red {
  right: 12px;
  bottom: 16px;
  background: #f24e1e;
}

.hero-copy {
  max-width: 760px;
}

.eyebrow {
  color: #18a0fb;
  font-weight: 800;
}

.hero-copy h2 {
  max-width: 760px;
  margin-top: 12px;
  font-size: clamp(42px, 6vw, 78px);
  line-height: 1.02;
  letter-spacing: 0;
}

.hero-copy p:last-child {
  max-width: 620px;
  margin-top: 20px;
  color: #4b5563;
  font-size: 18px;
  line-height: 1.8;
}

.workflow-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.workflow-item {
  padding: 16px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 18px;
  background: #fff;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.05);
}

.workflow-item span {
  display: inline-grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  color: #fff;
  font-size: 12px;
  font-weight: 900;
}

.workflow-item strong,
.workflow-item em {
  display: block;
}

.workflow-item strong {
  margin-top: 12px;
}

.workflow-item em {
  margin-top: 4px;
  color: #6b7280;
  font-size: 13px;
  font-style: normal;
}

.scene-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.scene-grid div {
  padding: 8px 13px;
  border: 1px dashed rgba(17, 24, 39, 0.22);
  border-radius: 999px;
  background: #fff;
  color: #374151;
  font-weight: 700;
}

.login-panel {
  display: grid;
  place-items: center;
}

.login-card {
  width: min(440px, 100%);
}

.login-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 20px;
  font-weight: 900;
}

.login-role {
  width: 100%;
  margin-bottom: 22px;
}

.login-button {
  width: 100%;
}

.account-hints {
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #6b7280;
  font-size: 13px;
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .product-panel,
  .login-panel {
    min-height: auto;
  }
}

@media (max-width: 640px) {
  .login-page {
    padding: 14px;
  }

  .product-panel {
    padding: 22px;
  }

  .workflow-strip {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
