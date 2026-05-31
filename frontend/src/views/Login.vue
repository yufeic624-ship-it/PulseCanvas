<template>
  <div class="login-page">
    <button class="home-return" type="button" @click="router.push('/')">
      <span>←</span>
      返回首页
    </button>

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
        <h2>登录后进入从热点到报告的线性舆情工作流</h2>
        <p>
          用一张画布串起选题、采集、分析和总结，让每次研判都有清晰路径和可追踪证据。
        </p>
      </div>

      <div class="login-demo-canvas" aria-label="舆情画布登录页演示">
        <div class="demo-toolbar">
          <span />
          <span />
          <span />
          <strong>Live Workflow Preview</strong>
        </div>

        <svg class="demo-trend" viewBox="0 0 720 320" aria-hidden="true">
          <path
            d="M48 216 C142 92 228 252 330 146 C430 44 548 174 672 76"
            fill="none"
            stroke="#f24e1e"
            stroke-linecap="round"
            stroke-width="9"
          />
        </svg>

        <article class="demo-card topic-card">
          <em>Hot Topic</em>
          <strong># 热点正在升温</strong>
          <small>加入话题池</small>
        </article>

        <article class="demo-card sentiment-card">
          <em>Sentiment</em>
          <div class="sentiment-pills">
            <span>正面 48%</span>
            <span>负面 18%</span>
          </div>
        </article>

        <article class="demo-note risk-note">
          <strong>风险预警</strong>
          <p>争议评论集中出现，建议进入分析。</p>
        </article>

        <div class="demo-node node-one"><span />采集</div>
        <div class="demo-node node-two"><span />分析</div>
        <div class="demo-node node-three"><span />报告</div>
      </div>
    </section>

    <section class="login-panel">
      <el-card class="login-card">
        <template #header>
          <div class="login-header">
            <div>
              <span>登录舆情画布</span>
              <p>进入你的舆情监测工作流</p>
            </div>
            <el-tag effect="plain">Demo</el-tag>
          </div>
        </template>

        <el-segmented v-model="loginForm.role" :options="loginOptions" class="login-role" />
        <el-form :model="loginForm" :rules="rules" ref="formRef" class="login-form">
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
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(380px, 0.92fr);
  min-height: 100vh;
  padding: 32px;
  gap: 30px;
  background:
    radial-gradient(circle at 15% 20%, rgba(24, 160, 251, 0.16), transparent 27%),
    radial-gradient(circle at 82% 26%, rgba(162, 89, 255, 0.14), transparent 26%),
    radial-gradient(circle at 44% 82%, rgba(27, 196, 125, 0.12), transparent 24%),
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    #f7f8fb;
  background-size: auto, auto, auto, 30px 30px, 30px 30px;
  overflow-x: hidden;
}

.home-return {
  position: fixed;
  top: 24px;
  right: 28px;
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  color: #111827;
  cursor: pointer;
  font: inherit;
  font-weight: 800;
  box-shadow: 5px 6px 0 rgba(17, 24, 39, 0.06);
  backdrop-filter: blur(16px);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.home-return span {
  color: #18a0fb;
  font-size: 18px;
  line-height: 1;
}

.home-return:hover {
  border-color: rgba(24, 160, 251, 0.32);
  box-shadow: 8px 8px 0 rgba(24, 160, 251, 0.12);
  transform: translateY(-2px);
}

.product-panel,
.login-panel {
  min-height: calc(100vh - 64px);
}

.product-panel {
  display: grid;
  min-width: 0;
  grid-template-rows: auto auto minmax(330px, 1fr);
  align-content: space-between;
  overflow: hidden;
  padding: 34px;
  border: 1px solid rgba(17, 24, 39, 0.08);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 10px 12px 0 rgba(17, 24, 39, 0.05);
  animation: panel-rise 0.7s ease both;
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
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.brand-lockup:hover .logo-mark {
  box-shadow: 8px 9px 0 rgba(24, 160, 251, 0.14);
  transform: rotate(3deg) scale(1.04);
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
  max-width: 720px;
  margin-top: 52px;
}

.eyebrow {
  color: #18a0fb;
  font-weight: 900;
}

.hero-copy h2 {
  max-width: 100%;
  margin-top: 12px;
  font-size: clamp(38px, 5vw, 62px);
  line-height: 1.04;
  letter-spacing: 0;
  overflow-wrap: anywhere;
}

.hero-copy p:last-child {
  max-width: 580px;
  margin-top: 18px;
  color: #4b5563;
  font-size: 17px;
  line-height: 1.8;
}

.login-demo-canvas {
  position: relative;
  align-self: end;
  min-height: 340px;
  margin-top: 42px;
  overflow: hidden;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 28px;
  background:
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    rgba(255, 255, 255, 0.9);
  background-size: 26px 26px;
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.05);
}

.demo-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 20px;
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
}

.demo-toolbar span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #18a0fb;
}

.demo-toolbar span:nth-child(2) {
  background: #1bc47d;
}

.demo-toolbar span:nth-child(3) {
  background: #f24e1e;
}

.demo-toolbar strong {
  margin-left: 8px;
  color: #6b7280;
  font-size: 13px;
}

.demo-trend {
  position: absolute;
  inset: 54px 14px 16px;
  width: calc(100% - 28px);
  height: calc(100% - 70px);
  pointer-events: none;
}

.demo-trend path {
  stroke-dasharray: 860;
  stroke-dashoffset: 860;
  animation: draw-line 4.8s ease-in-out infinite;
}

.demo-card,
.demo-note,
.demo-node {
  position: absolute;
  border: 1px solid rgba(17, 24, 39, 0.12);
  background: #fff;
  box-shadow: 5px 7px 0 rgba(17, 24, 39, 0.06);
}

.demo-card {
  width: 196px;
  padding: 15px;
  border-radius: 20px;
  animation: float-a 6.5s ease-in-out infinite;
}

.demo-card em,
.demo-card strong,
.demo-card small {
  display: block;
}

.demo-card em {
  color: #6b7280;
  font-style: normal;
  font-weight: 900;
}

.demo-card strong {
  margin-top: 8px;
}

.demo-card small {
  margin-top: 9px;
  color: #18a0fb;
  font-weight: 900;
}

.topic-card {
  left: 8%;
  top: 26%;
  transform: rotate(-2deg);
}

.sentiment-card {
  right: 8%;
  top: 24%;
  width: 214px;
  transform: rotate(2deg);
  animation-name: float-b;
}

.sentiment-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 12px;
}

.sentiment-pills span {
  padding: 7px 9px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #374151;
  font-size: 12px;
  font-weight: 900;
}

.risk-note {
  right: 18%;
  bottom: 10%;
  width: 220px;
  padding: 16px;
  border-radius: 18px 18px 26px 18px;
  background: #fff7d6;
  transform: rotate(-3deg);
  animation: note-pop 4.2s ease-in-out infinite;
}

.risk-note strong,
.risk-note p {
  margin: 0;
}

.risk-note p {
  margin-top: 8px;
  color: #5f4b12;
  line-height: 1.6;
}

.demo-node {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 10px;
  border-radius: 999px;
  color: #374151;
  font-size: 12px;
  font-weight: 900;
}

.demo-node span {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #a259ff;
}

.node-one {
  left: 42%;
  top: 23%;
}

.node-two {
  left: 38%;
  bottom: 28%;
}

.node-three {
  right: 34%;
  top: 50%;
}

.login-panel {
  display: grid;
  place-items: center;
}

.login-card {
  width: min(448px, 100%);
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 12px 14px 0 rgba(17, 24, 39, 0.06);
  animation: login-rise 0.7s 0.12s ease both;
}

.login-card :deep(.el-card__header) {
  padding: 26px 28px 20px;
  border-bottom: 0;
}

.login-card :deep(.el-card__body) {
  padding: 0 28px 28px;
}

.login-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 18px;
}

.login-header span {
  display: block;
  font-size: 24px;
  font-weight: 900;
}

.login-header p {
  margin: 8px 0 0;
  color: #6b7280;
  font-size: 14px;
}

.login-role {
  width: 100%;
  margin-bottom: 24px;
  padding: 4px;
  border: 1px solid rgba(17, 24, 39, 0.08);
  border-radius: 16px;
  background: #f7f8fb;
}

.login-role :deep(.el-segmented__item) {
  border-radius: 12px;
  font-weight: 900;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 48px;
  border: 1px solid rgba(17, 24, 39, 0.08);
  border-radius: 16px;
  box-shadow: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.login-form :deep(.el-input__wrapper:hover),
.login-form :deep(.el-input__wrapper.is-focus) {
  border-color: rgba(24, 160, 251, 0.42);
  box-shadow: 4px 5px 0 rgba(24, 160, 251, 0.1);
  transform: translateY(-1px);
}

.login-button {
  width: 100%;
  min-height: 48px;
  border-radius: 16px;
  font-weight: 900;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.login-button:hover {
  box-shadow: 6px 7px 0 rgba(24, 160, 251, 0.14);
  transform: translateY(-2px);
}

.account-hints {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}

.account-hints span {
  padding: 7px 10px;
  border: 1px dashed rgba(17, 24, 39, 0.18);
  border-radius: 999px;
  background: #fff;
  color: #6b7280;
  font-size: 12px;
  font-weight: 800;
}

@keyframes panel-rise {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes login-rise {
  from {
    opacity: 0;
    transform: translateY(18px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes draw-line {
  0% {
    stroke-dashoffset: 860;
  }
  52%,
  100% {
    stroke-dashoffset: 0;
  }
}

@keyframes float-a {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(-2deg);
  }
  50% {
    transform: translate3d(8px, -10px, 0) rotate(1deg);
  }
}

@keyframes float-b {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(2deg);
  }
  50% {
    transform: translate3d(-8px, 10px, 0) rotate(-1deg);
  }
}

@keyframes note-pop {
  0%,
  100% {
    transform: translateY(0) rotate(-3deg);
  }
  50% {
    transform: translateY(-8px) rotate(-1deg);
  }
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .product-panel,
  .login-panel {
    min-height: auto;
  }

  .hero-copy {
    margin-top: 36px;
  }
}

@media (max-width: 640px) {
  .login-page {
    padding: 72px 14px 14px;
  }

  .home-return {
    top: 16px;
    right: 16px;
    padding: 9px 13px;
  }

  .product-panel {
    grid-template-rows: auto auto auto;
    padding: 22px;
  }

  .hero-copy h2 {
    font-size: clamp(34px, 12vw, 48px);
  }

  .login-demo-canvas {
    min-height: 430px;
  }

  .topic-card,
  .sentiment-card,
  .risk-note {
    left: 18px;
    right: auto;
    width: calc(100% - 36px);
  }

  .topic-card {
    top: 76px;
  }

  .sentiment-card {
    top: 184px;
  }

  .risk-note {
    bottom: 20px;
  }

  .demo-node {
    display: none;
  }
}
</style>
