<template>
  <div class="home-page">
    <header class="home-nav">
      <button class="home-brand" type="button" @click="router.push('/')">
        <span class="logo-mark">
          <span class="logo-dot dot-blue" />
          <span class="logo-dot dot-green" />
          <span class="logo-dot dot-red" />
          <span class="logo-line" />
        </span>
        <span>舆情画布</span>
      </button>
      <el-button type="primary" @click="router.push('/login')">登录</el-button>
    </header>

    <section class="hero-section">
      <div class="hero-media" aria-hidden="true">
        <div class="media-window interactive-panel">
          <div class="mock-toolbar">
            <span />
            <span />
            <span />
          </div>
          <div class="mock-canvas">
            <div class="trend-line" />
            <div class="floating-card card-one interactive-float">
              <em>Hot Topic</em>
              <strong># 热点正在升温</strong>
            </div>
            <div class="floating-card card-two interactive-float">
              <em>Sentiment</em>
              <strong>正面 48%</strong>
            </div>
            <div class="floating-card card-three interactive-float">
              <em>Risk</em>
              <strong>风险等级：中</strong>
            </div>
          </div>
        </div>
      </div>

      <div class="hero-content">
        <div class="hero-glass interactive-panel">
          <p class="eyebrow">PulseCanvas Public Opinion Workflow</p>
          <h1>舆情画布，让热点发现、采集、情感研判与报告生成自然流转</h1>
          <p>
            从微博热点到风险洞察，用一个可视化工作流完成舆情画像构建，
            让品牌监测、公共事件研判和风险预警更清晰。
          </p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push('/login')">
              进入舆情画布
            </el-button>
            <el-button size="large" @click="scrollToProcess">查看流程</el-button>
          </div>
        </div>
      </div>
    </section>

    <section ref="processRef" class="process-section">
      <div class="curtain-heading">
        <p class="eyebrow">Workflow</p>
        <h2>四步实现舆情画像</h2>
        <p>每一步都是连续工作流中的一个画布节点，降低操作成本，也保留完整研判链路。</p>
      </div>

      <div class="process-steps">
        <article v-for="step in processSteps" :key="step.title" class="process-card interactive-panel">
          <div class="step-copy">
            <span :style="{ background: step.color }">{{ step.index }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.desc }}</p>
            <strong>{{ step.innovation }}</strong>
          </div>
          <div class="demo-panel" :class="step.tone">
            <div class="demo-top">
              <i />
              <i />
              <i />
            </div>
            <div class="demo-body">
              <div class="demo-title">{{ step.demoTitle }}</div>
              <div class="demo-bars">
                <b v-for="height in step.bars" :key="height" :style="{ height: height + '%' }" />
              </div>
              <div class="demo-tags">
                <em v-for="tag in step.tags" :key="tag">{{ tag }}</em>
              </div>
            </div>
          </div>
        </article>
      </div>

      <div class="final-cta">
        <p>准备开始构建你的舆情画像了吗？</p>
        <el-button type="primary" size="large" @click="router.push('/login')">
          登录并开始
        </el-button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const processRef = ref(null)

const processSteps = [
  {
    index: '01',
    title: '热点发现',
    desc: '从微博热搜中快速捕捉高关注事件，将候选话题沉淀到可追踪的话题池。',
    innovation: '创新点：把选题入口前置，让分析从“发现问题”开始。',
    demoTitle: '微博热搜候选',
    color: '#18a0fb',
    tone: 'blue',
    bars: [28, 48, 66, 82, 58],
    tags: ['热搜', '话题池', '一键加入']
  },
  {
    index: '02',
    title: '智能采集',
    desc: '通过 Cookie 池和异步任务追踪采集进度，让采集状态、异常和重试过程可视化。',
    innovation: '创新点：把后台任务变成可感知的进度看板。',
    demoTitle: '采集任务运行中',
    color: '#1bc47d',
    tone: 'green',
    bars: [20, 34, 52, 74, 92],
    tags: ['异步', '进度', '重试']
  },
  {
    index: '03',
    title: '情感研判',
    desc: '将评论内容转化为情感分布、趋势曲线、关键词和风险评论，形成结构化洞察。',
    innovation: '创新点：用画布式分析承载多维度舆情信号。',
    demoTitle: '情感趋势画布',
    color: '#a259ff',
    tone: 'purple',
    bars: [46, 32, 68, 56, 84],
    tags: ['情感', '趋势', '风险']
  },
  {
    index: '04',
    title: '报告生成',
    desc: '汇总风险等级、观点聚类、证据链和代表评论，形成可读、可追溯的研判报告。',
    innovation: '创新点：让报告不只是结论，也能回看证据来源。',
    demoTitle: '智能研判报告',
    color: '#ffb020',
    tone: 'orange',
    bars: [30, 42, 54, 72, 88],
    tags: ['结论', '证据链', '聚类']
  }
]

const scrollToProcess = () => {
  processRef.value?.scrollIntoView({ behavior: 'smooth' })
}
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  color: #111827;
  background:
    linear-gradient(rgba(24, 160, 251, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(24, 160, 251, 0.045) 1px, transparent 1px),
    #f7f8fb;
  background-size: 30px 30px;
}

.home-nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 38px;
  background: rgba(255, 255, 255, 0.78);
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
  backdrop-filter: blur(18px);
}

.home-brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  border: 0;
  background: transparent;
  color: #111827;
  cursor: pointer;
  font: inherit;
  font-size: 18px;
  font-weight: 900;
  transition: transform 0.2s ease;
}

.home-brand:hover {
  transform: translateY(-2px);
}

.home-brand:hover .logo-mark {
  box-shadow: 7px 8px 0 rgba(24, 160, 251, 0.15);
  transform: rotate(2deg) scale(1.04);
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
  transition: transform 0.24s ease, box-shadow 0.24s ease;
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

.hero-section {
  position: relative;
  display: grid;
  min-height: 100vh;
  place-items: center;
  overflow: hidden;
  padding: 120px 32px 80px;
}

.hero-media {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  overflow: hidden;
}

.hero-media::after {
  content: "";
  position: absolute;
  inset: auto 0 0;
  height: 38vh;
  background: linear-gradient(transparent, #f7f8fb 74%);
}

.media-window {
  width: min(1020px, 82vw);
  height: min(560px, 62vh);
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 32px;
  background:
    radial-gradient(circle at 20% 28%, rgba(24, 160, 251, 0.2), transparent 22%),
    radial-gradient(circle at 80% 36%, rgba(162, 89, 255, 0.18), transparent 26%),
    rgba(255, 255, 255, 0.72);
  box-shadow: 18px 24px 0 rgba(17, 24, 39, 0.05);
  transform: perspective(1100px) rotateX(8deg) scale(1.08);
  animation: stage-float 9s ease-in-out infinite;
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.media-window:hover {
  box-shadow: 24px 30px 0 rgba(24, 160, 251, 0.08);
  transform: perspective(1100px) rotateX(6deg) scale(1.1) translateY(-8px);
}

.mock-toolbar {
  display: flex;
  gap: 8px;
  padding: 20px 24px;
}

.mock-toolbar span,
.demo-top i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #18a0fb;
}

.mock-toolbar span:nth-child(2),
.demo-top i:nth-child(2) {
  background: #1bc47d;
}

.mock-toolbar span:nth-child(3),
.demo-top i:nth-child(3) {
  background: #f24e1e;
}

.mock-canvas {
  position: relative;
  height: calc(100% - 50px);
}

.trend-line {
  position: absolute;
  left: 16%;
  top: 38%;
  width: 68%;
  height: 28%;
  border-top: 8px solid rgba(24, 160, 251, 0.56);
  border-right: 8px solid rgba(162, 89, 255, 0.42);
  border-radius: 55% 38% 45% 40%;
  transform: rotate(-8deg);
  animation: line-pulse 4.8s ease-in-out infinite;
}

.floating-card {
  position: absolute;
  width: 220px;
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 22px;
  background: #fff;
  box-shadow: 6px 8px 0 rgba(17, 24, 39, 0.06);
  transition: transform 0.28s ease, box-shadow 0.28s ease;
}

.floating-card:hover {
  animation-play-state: paused;
  box-shadow: 10px 12px 0 rgba(17, 24, 39, 0.08);
  transform: translateY(-6px) rotate(1deg);
}

.floating-card em,
.floating-card strong {
  display: block;
}

.floating-card em {
  color: #6b7280;
  font-style: normal;
  font-weight: 800;
}

.floating-card strong {
  margin-top: 8px;
  font-size: 20px;
}

.card-one {
  left: 10%;
  top: 18%;
  animation: card-drift-a 7s ease-in-out infinite;
}

.card-two {
  right: 12%;
  top: 28%;
  animation: card-drift-b 7.5s ease-in-out infinite;
}

.card-three {
  left: 40%;
  bottom: 15%;
  animation: card-drift-c 8s ease-in-out infinite;
}

.hero-content {
  position: relative;
  z-index: 2;
  max-width: 1080px;
  text-align: center;
}

.hero-glass {
  padding: clamp(28px, 5vw, 56px);
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 34px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: 18px 22px 0 rgba(17, 24, 39, 0.06);
  backdrop-filter: blur(18px);
  transition: transform 0.28s ease, box-shadow 0.28s ease, background 0.28s ease;
}

.hero-glass:hover {
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 22px 26px 0 rgba(162, 89, 255, 0.08);
  transform: translateY(-4px);
}

.eyebrow {
  margin: 0 0 14px;
  color: #18a0fb;
  font-weight: 900;
}

.hero-content h1 {
  margin: 0;
  font-size: clamp(42px, 6vw, 84px);
  line-height: 1.03;
  letter-spacing: 0;
}

.hero-content p:last-of-type {
  max-width: 760px;
  margin: 22px auto 0;
  color: #4b5563;
  font-size: 19px;
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  justify-content: center;
  gap: 14px;
  margin-top: 34px;
  flex-wrap: wrap;
}

.process-section {
  position: relative;
  z-index: 3;
  padding: 96px 32px 120px;
  background: #fff;
  clip-path: ellipse(130% 100% at 50% 100%);
}

.curtain-heading {
  max-width: 760px;
  margin: 0 auto 48px;
  text-align: center;
}

.curtain-heading h2 {
  margin: 0;
  font-size: clamp(36px, 5vw, 64px);
}

.curtain-heading p:last-child {
  margin: 16px 0 0;
  color: #6b7280;
  line-height: 1.8;
}

.process-steps {
  display: flex;
  flex-direction: column;
  gap: 34px;
  max-width: 1120px;
  margin: 0 auto;
}

.process-card {
  display: grid;
  grid-template-columns: minmax(0, 0.92fr) minmax(360px, 1.08fr);
  gap: 34px;
  align-items: center;
  min-height: 430px;
  padding: 34px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 32px;
  background: #f9fafc;
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.28s ease, box-shadow 0.28s ease, border-color 0.28s ease;
}

.process-card:hover {
  border-color: rgba(24, 160, 251, 0.28);
  box-shadow: 13px 15px 0 rgba(17, 24, 39, 0.07);
  transform: translateY(-8px);
}

.process-card:hover .step-copy span {
  transform: rotate(-5deg) scale(1.06);
}

.step-copy span {
  display: inline-grid;
  place-items: center;
  width: 54px;
  height: 54px;
  border-radius: 50%;
  color: #fff;
  font-weight: 900;
  transition: transform 0.24s ease;
}

.step-copy h3 {
  margin: 24px 0 0;
  font-size: clamp(30px, 4vw, 52px);
}

.step-copy p {
  margin: 18px 0 0;
  color: #4b5563;
  font-size: 17px;
  line-height: 1.8;
}

.step-copy strong {
  display: block;
  margin-top: 18px;
  color: #111827;
  line-height: 1.7;
}

.demo-panel {
  overflow: hidden;
  min-height: 300px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 26px;
  background: #fff;
  box-shadow: 6px 8px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.28s ease;
}

.process-card:hover .demo-panel {
  transform: rotate(1deg);
}

.demo-top {
  display: flex;
  gap: 7px;
  padding: 18px;
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
}

.demo-body {
  padding: 24px;
}

.demo-title {
  font-size: 22px;
  font-weight: 900;
}

.demo-bars {
  display: flex;
  align-items: flex-end;
  gap: 13px;
  height: 150px;
  margin-top: 28px;
  padding: 18px;
  border-left: 2px solid rgba(17, 24, 39, 0.12);
  border-bottom: 2px solid rgba(17, 24, 39, 0.12);
}

.demo-bars b {
  display: block;
  width: 32px;
  min-height: 24px;
  border-radius: 999px 999px 6px 6px;
  background: rgba(24, 160, 251, 0.72);
  transform-origin: bottom;
  animation: bar-breathe 3.6s ease-in-out infinite;
}

.demo-bars b:nth-child(2) {
  animation-delay: 0.15s;
}

.demo-bars b:nth-child(3) {
  animation-delay: 0.3s;
}

.demo-bars b:nth-child(4) {
  animation-delay: 0.45s;
}

.demo-bars b:nth-child(5) {
  animation-delay: 0.6s;
}

.demo-panel.green .demo-bars b {
  background: rgba(27, 196, 125, 0.72);
}

.demo-panel.purple .demo-bars b {
  background: rgba(162, 89, 255, 0.72);
}

.demo-panel.orange .demo-bars b {
  background: rgba(255, 176, 32, 0.8);
}

.demo-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 24px;
}

.demo-tags em {
  padding: 8px 12px;
  border: 1px dashed rgba(17, 24, 39, 0.2);
  border-radius: 999px;
  color: #4b5563;
  font-style: normal;
  font-weight: 800;
  transition: transform 0.2s ease, background 0.2s ease;
}

.demo-tags em:hover {
  background: #fff;
  transform: translateY(-2px);
}

.final-cta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  max-width: 1120px;
  margin: 44px auto 0;
  padding: 32px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 30px;
  background: #111827;
  color: #fff;
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.12);
}

.final-cta p {
  margin: 0;
  font-size: clamp(24px, 4vw, 40px);
  font-weight: 900;
}

@keyframes stage-float {
  0%,
  100% {
    transform: perspective(1100px) rotateX(8deg) scale(1.08) translateY(0);
  }
  50% {
    transform: perspective(1100px) rotateX(8deg) scale(1.08) translateY(-18px);
  }
}

@keyframes line-pulse {
  0%,
  100% {
    opacity: 0.62;
    transform: rotate(-8deg) scaleX(1);
  }
  50% {
    opacity: 0.95;
    transform: rotate(-8deg) scaleX(1.04);
  }
}

@keyframes card-drift-a {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(-1deg);
  }
  50% {
    transform: translate3d(8px, -10px, 0) rotate(1deg);
  }
}

@keyframes card-drift-b {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(1deg);
  }
  50% {
    transform: translate3d(-10px, 8px, 0) rotate(-1deg);
  }
}

@keyframes card-drift-c {
  0%,
  100% {
    transform: translate3d(0, 0, 0);
  }
  50% {
    transform: translate3d(0, -12px, 0);
  }
}

@keyframes bar-breathe {
  0%,
  100% {
    transform: scaleY(0.96);
  }
  50% {
    transform: scaleY(1.04);
  }
}

@media (max-width: 920px) {
  .home-nav {
    padding: 14px 18px;
  }

  .hero-content h1 {
    font-size: clamp(38px, 10vw, 68px);
  }

  .process-card {
    grid-template-columns: 1fr;
  }

  .final-cta {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 640px) {
  .hero-section {
    padding: 104px 18px 70px;
  }

  .media-window {
    width: 96vw;
    height: 56vh;
  }

  .floating-card {
    width: 180px;
  }

  .card-two {
    right: 3%;
  }

  .card-three {
    left: 22%;
  }

  .process-section {
    padding: 72px 16px 90px;
  }

  .process-card {
    min-height: auto;
    padding: 22px;
  }
}
</style>
