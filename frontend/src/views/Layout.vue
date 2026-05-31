<template>
  <div class="workflow-shell">
    <header class="topbar">
      <button class="brand" type="button" @click="go('/dashboard')">
        <span class="logo-mark">
          <span class="logo-dot dot-blue" />
          <span class="logo-dot dot-green" />
          <span class="logo-dot dot-red" />
          <span class="logo-line" />
        </span>
        <span>
          <strong>PulseCanvas</strong>
          <em>舆情画布</em>
        </span>
      </button>

      <nav class="workflow-progress" aria-label="工作流进度">
        <button
          v-for="step in workflowSteps"
          :key="step.path"
          class="step-pill"
          :class="{ active: currentStep === step.step, done: currentStep > step.step }"
          type="button"
          @click="go(step.path)"
        >
          <span class="step-index">{{ currentStep > step.step ? '✓' : step.step }}</span>
          <span class="step-label">{{ step.label }}</span>
        </button>
      </nav>

      <el-dropdown trigger="click" @command="handleCommand">
        <button class="avatar-button" type="button">
          <span class="avatar">{{ username.slice(0, 1).toUpperCase() }}</span>
          <span class="avatar-meta">
            <strong>{{ username }}</strong>
            <em>{{ role === 'ADMIN' ? '管理员' : '用户' }}</em>
          </span>
          <el-icon><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <template v-if="role !== 'ADMIN'">
              <el-dropdown-item
                v-for="step in workflowSteps"
                :key="step.path"
                :command="step.path"
              >
                {{ step.step }}. {{ step.label }}
              </el-dropdown-item>
            </template>
            <el-dropdown-item v-if="role === 'ADMIN'" command="/admin">
              系统设置
            </el-dropdown-item>
            <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>

    <button
      v-if="isWorkflowPage"
      class="workflow-arrow arrow-left"
      type="button"
      :disabled="!previousStep"
      aria-label="上一步"
      @click="goStep(previousStep)"
    >
      ←
    </button>
    <button
      v-if="isWorkflowPage"
      class="workflow-arrow arrow-right"
      type="button"
      :aria-label="nextStep ? '下一步' : '回到选题'"
      @click="goStep(nextStep || workflowSteps[0])"
    >
      →
    </button>

    <main class="workflow-main">
      <div class="workflow-frame">
        <router-view v-slot="{ Component, route }">
          <transition :name="route.meta.transitionName || 'page-forward'" mode="out-in">
            <component :is="Component" :key="route.fullPath" />
          </transition>
        </router-view>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

const workflowSteps = [
  { step: 1, label: '选题', path: '/dashboard' },
  { step: 2, label: '话题池', path: '/topics' },
  { step: 3, label: '采集', path: '/tasks' },
  { step: 4, label: '分析', path: '/analysis' },
  { step: 5, label: '总结', path: '/summary' }
]

const currentStep = computed(() => Number(route.meta.step || 0))
const username = computed(() => localStorage.getItem('username') || '用户')
const role = computed(() => localStorage.getItem('role') || 'USER')
const isWorkflowPage = computed(() => currentStep.value > 0)
const previousStep = computed(() => workflowSteps.find(step => step.step === currentStep.value - 1))
const nextStep = computed(() => workflowSteps.find(step => step.step === currentStep.value + 1))

const go = (path) => {
  router.push(path)
}

const goStep = (step) => {
  if (step?.path) {
    router.push(step.path)
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('username')
      router.push('/login')
    })
    return
  }
  router.push(command)
}
</script>

<style scoped>
.workflow-shell {
  position: relative;
  min-height: 100vh;
  background:
    linear-gradient(rgba(24, 160, 251, 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgba(24, 160, 251, 0.055) 1px, transparent 1px),
    #f7f8fb;
  background-size: 28px 28px;
  overflow-x: hidden;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: grid;
  grid-template-columns: minmax(210px, 280px) 1fr minmax(190px, 240px);
  gap: 18px;
  align-items: center;
  padding: 14px 24px;
  border-bottom: 1px solid rgba(31, 41, 55, 0.08);
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(18px);
}

.brand,
.avatar-button,
.step-pill {
  border: 0;
  background: transparent;
  font: inherit;
  cursor: pointer;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: #111827;
  text-align: left;
}

.brand strong,
.avatar-meta strong {
  display: block;
  font-weight: 800;
}

.brand em,
.avatar-meta em {
  display: block;
  color: #6b7280;
  font-size: 12px;
  font-style: normal;
}

.logo-mark {
  position: relative;
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border: 2px solid #111827;
  border-radius: 46% 54% 48% 52%;
  background: #fff;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.08);
  transform: rotate(-2deg);
}

.logo-line {
  position: absolute;
  width: 27px;
  height: 13px;
  border-top: 3px solid #a259ff;
  border-right: 3px solid #ffb020;
  border-radius: 60% 35% 50% 40%;
  transform: rotate(-16deg);
}

.logo-dot {
  position: absolute;
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.dot-blue {
  left: 10px;
  bottom: 11px;
  background: #18a0fb;
}

.dot-green {
  left: 20px;
  top: 12px;
  background: #1bc47d;
}

.dot-red {
  right: 9px;
  bottom: 13px;
  background: #f24e1e;
}

.workflow-progress {
  display: flex;
  justify-content: center;
  gap: 8px;
  min-width: 0;
}

.step-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 88px;
  padding: 8px 10px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  color: #6b7280;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.step-pill:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(17, 24, 39, 0.08);
}

.step-pill.active {
  border-color: #111827;
  color: #111827;
  box-shadow: 3px 4px 0 rgba(162, 89, 255, 0.18);
}

.step-pill.done {
  color: #1f8f5b;
  border-color: rgba(27, 196, 125, 0.34);
}

.step-index {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #111827;
  color: #fff;
  font-size: 12px;
  font-weight: 800;
}

.step-pill.done .step-index {
  background: #1bc47d;
}

.avatar-button {
  justify-self: end;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 7px 10px 7px 7px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 999px;
  background: #fff;
  color: #111827;
  box-shadow: 0 10px 26px rgba(17, 24, 39, 0.06);
}

.avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: #18a0fb;
  color: #fff;
  font-weight: 800;
}

.avatar-meta {
  text-align: left;
}

.workflow-main {
  position: relative;
  overflow: hidden;
  padding: 28px 0 44px;
}

.workflow-frame {
  position: relative;
  z-index: 2;
  width: min(1120px, 70vw);
  min-height: calc(100vh - 132px);
  margin: 0 auto;
}

.workflow-arrow {
  position: fixed;
  top: 50%;
  z-index: 30;
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  border: 2px solid #111827;
  border-radius: 48% 52% 46% 54%;
  background: rgba(255, 255, 255, 0.9);
  color: #111827;
  cursor: pointer;
  font-size: 28px;
  font-weight: 900;
  box-shadow: 5px 6px 0 rgba(17, 24, 39, 0.08);
  transform: translateY(-50%);
  transition: transform 0.2s ease, box-shadow 0.2s ease, opacity 0.2s ease;
}

.workflow-arrow:disabled {
  cursor: not-allowed;
  opacity: 0.32;
}

.arrow-left {
  left: max(28px, calc((100vw - min(1120px, 70vw)) / 2 - 92px));
}

.arrow-right {
  right: max(28px, calc((100vw - min(1120px, 70vw)) / 2 - 92px));
}

.arrow-left:not(:disabled):hover {
  transform: translate(-3px, -50%);
  box-shadow: 8px 8px 0 rgba(24, 160, 251, 0.16);
}

.arrow-right:not(:disabled):hover {
  transform: translate(3px, -50%);
  box-shadow: 8px 8px 0 rgba(162, 89, 255, 0.16);
}

.page-forward-enter-active,
.page-forward-leave-active,
.page-back-enter-active,
.page-back-leave-active {
  transition: opacity 0.26s ease, transform 0.32s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.page-forward-enter-from {
  opacity: 0;
  transform: translateX(36px) scale(0.985);
}

.page-forward-leave-to {
  opacity: 0;
  transform: translateX(-36px) scale(0.985);
}

.page-back-enter-from {
  opacity: 0;
  transform: translateX(-36px) scale(0.985);
}

.page-back-leave-to {
  opacity: 0;
  transform: translateX(36px) scale(0.985);
}

@media (max-width: 980px) {
  .topbar {
    grid-template-columns: 1fr auto;
  }

  .workflow-progress {
    grid-column: 1 / -1;
    justify-content: flex-start;
    overflow-x: auto;
    padding-bottom: 2px;
  }

  .step-pill {
    flex: 0 0 auto;
  }

  .workflow-frame {
    width: calc(100vw - 28px);
  }

  .workflow-arrow {
    display: none;
  }
}

@media (max-width: 640px) {
  .topbar {
    padding: 12px;
  }

  .workflow-main {
    padding: 14px 0 28px;
  }

  .avatar-meta,
  .step-label {
    display: none;
  }

  .step-pill {
    min-width: auto;
  }
}
</style>
