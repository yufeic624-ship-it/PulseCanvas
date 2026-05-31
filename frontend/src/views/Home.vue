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
      <div class="hero-title">
        <p class="eyebrow">PulseCanvas Public Opinion Workflow</p>
        <h1><span>舆情画布</span>，让热点发现自然流转</h1>
      </div>

      <div class="hero-grid">
        <div class="hero-copy-panel">
          <span class="hero-kicker">微博舆情全流程画布</span>
          <h2>从微博热搜进入分析工作流，把评论、趋势、风险和结论收束到同一张可追踪画布。</h2>
          <p>
            面向品牌监测、公共事件研判和风险预警，将选题、采集、分析、洞察和报告串成清晰路径。
          </p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push('/login')">
              进入舆情画布
            </el-button>
            <el-button size="large" @click="scrollToProcess">查看流程</el-button>
          </div>
        </div>

        <div class="analysis-stage" aria-label="Figma 风格舆情分析画布演示">
          <div class="analysis-canvas">
            <div class="canvas-toolbar">
              <span />
              <span />
              <span />
              <strong>Opinion Canvas</strong>
            </div>

            <svg class="red-route" viewBox="0 0 760 420" aria-hidden="true">
              <path
                d="M54 265 C154 96 275 330 392 188 C500 58 596 158 708 86"
                fill="none"
                stroke="#f24e1e"
                stroke-linecap="round"
                stroke-width="10"
              />
            </svg>

            <article class="canvas-card topic-card">
              <em>微博话题</em>
              <strong># 城市活动热度升温</strong>
              <small>讨论量 +38%</small>
            </article>

            <article class="canvas-card sentiment-card">
              <em>情感标签</em>
              <div class="sentiment-tags">
                <span>正面 48%</span>
                <span>中性 34%</span>
                <span>负面 18%</span>
              </div>
            </article>

            <article class="canvas-note risk-note">
              <strong>风险预警</strong>
              <p>争议评论开始聚集，需要跟进代表观点。</p>
            </article>

            <article class="canvas-card comment-card">
              <em>评论节点</em>
              <strong>“现场体验很好，但排队时间偏长。”</strong>
            </article>

            <div class="comment-node node-one"><span />用户评论</div>
            <div class="comment-node node-two"><span />风险词</div>
            <div class="comment-node node-three"><span />观点聚类</div>

            <div class="figma-handle handle-one" />
            <div class="figma-handle handle-two" />
            <div class="figma-handle handle-three" />
          </div>
        </div>
      </div>
    </section>

    <section ref="processRef" class="process-section">
      <div class="curtain-heading">
        <p class="eyebrow">Workflow Map</p>
        <h2>四步实现舆情画像</h2>
        <p>像旅行地图一样推进工作流，每个节点都对应一次从操作到洞察的产品演示。</p>
      </div>

      <div class="route-map">
        <svg class="map-line" viewBox="0 0 1100 420" aria-hidden="true">
          <path
            d="M94 230 C230 80 360 340 510 190 C670 35 790 330 1002 152"
            fill="none"
            stroke="#111827"
            stroke-dasharray="12 15"
            stroke-linecap="round"
            stroke-width="3"
          />
        </svg>

        <article
          v-for="(step, index) in processSteps"
          :key="step.title"
          class="map-stop"
          :class="[`stop-${index + 1}`, step.tone]"
        >
          <div class="pin" :style="{ background: step.color }">
            <span>{{ step.short }}</span>
          </div>

          <div class="route-card">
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
                <strong>{{ activeDemo(step).label }}</strong>
              </div>
              <div class="demo-body">
                <div class="demo-title">{{ activeDemo(step).title }}</div>
                <p>{{ activeDemo(step).text }}</p>
                <div class="demo-bars">
                  <b
                    v-for="(height, barIndex) in activeDemo(step).bars"
                    :key="`${step.title}-${demoFrame}-${barIndex}`"
                    :style="{ height: height + '%' }"
                  />
                </div>
                <div class="demo-tags">
                  <em v-for="tag in activeDemo(step).tags" :key="tag">{{ tag }}</em>
                </div>
              </div>
              <div class="demo-controls">
                <button
                  v-for="(_, demoIndex) in step.demos"
                  :key="demoIndex"
                  type="button"
                  :class="{ active: demoFrame % step.demos.length === demoIndex }"
                  @click="setDemoFrame(demoIndex)"
                >
                  {{ demoIndex + 1 }}
                </button>
                <button type="button" class="play-button" @click="resumeDemo">
                  {{ autoPlay ? '播放中' : '自动播放' }}
                </button>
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
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const processRef = ref(null)
const demoFrame = ref(0)
const autoPlay = ref(true)
let demoTimer = null

const processSteps = [
  {
    index: '01',
    short: '热点',
    title: '热点发现',
    desc: '从微博热搜中快速捕捉高关注事件，将候选话题沉淀到可追踪的话题池。',
    innovation: '创新点：把选题入口前置，让分析从发现问题开始。',
    color: '#18a0fb',
    tone: 'blue',
    demos: [
      { label: 'Step 1', title: '刷新热搜候选', text: '模拟拉取微博热搜，识别热度变化和潜在讨论入口。', bars: [28, 44, 72, 58, 86], tags: ['刷新热搜', '热度排序', '候选话题'] },
      { label: 'Step 2', title: '加入话题池', text: '将目标话题放入待采集池，保留来源和热度线索。', bars: [36, 52, 66, 78, 64], tags: ['加入话题', '话题池', '待采集'] },
      { label: 'Step 3', title: '进入采集链路', text: '选题完成后自动流转到采集阶段，减少页面跳转感。', bars: [24, 42, 58, 76, 92], tags: ['继续流程', '一键流转', '工作台'] }
    ]
  },
  {
    index: '02',
    short: '分析',
    title: '采集分析',
    desc: '通过 Cookie 池和异步任务追踪采集进度，再把评论转化为可分析的数据画布。',
    innovation: '创新点：把后台任务变成可感知的进度看板。',
    color: '#1bc47d',
    tone: 'green',
    demos: [
      { label: 'Step 1', title: '批量启动采集', text: '模拟多个话题进入任务队列，展示运行、等待和完成状态。', bars: [20, 34, 52, 74, 92], tags: ['批量采集', '队列', '运行中'] },
      { label: 'Step 2', title: '评论入库', text: '采集结果持续进入分析池，异常任务保留重试入口。', bars: [30, 48, 64, 82, 70], tags: ['评论数据', '异常重试', '任务详情'] },
      { label: 'Step 3', title: '生成初始图表', text: '把基础评论数量、时间分布和关键词快速变成图表。', bars: [38, 56, 72, 62, 88], tags: ['关键词', '趋势', '图表'] }
    ]
  },
  {
    index: '03',
    short: '洞察',
    title: '洞察研判',
    desc: '将情感分布、趋势曲线、关键词和风险评论组合成结构化舆情洞察。',
    innovation: '创新点：用画布式分析承载多维度舆情信号。',
    color: '#a259ff',
    tone: 'purple',
    demos: [
      { label: 'Step 1', title: '情感标签聚合', text: '模拟正向、中性、负向评论自动聚合成可读标签。', bars: [46, 32, 68, 56, 84], tags: ['正面', '中性', '负面'] },
      { label: 'Step 2', title: '风险评论定位', text: '把高风险评论和争议词连接到趋势变化位置。', bars: [24, 40, 76, 68, 52], tags: ['风险词', '代表评论', '预警'] },
      { label: 'Step 3', title: '观点簇归纳', text: '模拟把相似评论归为观点簇，辅助后续报告生成。', bars: [36, 64, 48, 78, 90], tags: ['观点聚类', '证据', '洞察'] }
    ]
  },
  {
    index: '04',
    short: '报告',
    title: '报告生成',
    desc: '汇总风险等级、观点聚类、证据链和代表评论，形成可读、可追溯的研判报告。',
    innovation: '创新点：让报告不只是结论，也能回看证据来源。',
    color: '#ffb020',
    tone: 'orange',
    demos: [
      { label: 'Step 1', title: '生成结论卡', text: '模拟输出风险等级、总体判断和当前处置建议。', bars: [30, 42, 54, 72, 88], tags: ['风险等级', '总体判断', '建议'] },
      { label: 'Step 2', title: '串联证据链', text: '将结论回连到关键词、代表评论和趋势节点。', bars: [26, 58, 66, 76, 84], tags: ['证据链', '评论来源', '可追溯'] },
      { label: 'Step 3', title: '形成报告页', text: '把分析结果整理成适合汇报和复盘的结构化页面。', bars: [40, 52, 68, 82, 94], tags: ['报告', '复盘', '导出预留'] }
    ]
  }
]

const activeDemo = (step) => step.demos[demoFrame.value % step.demos.length]

const setDemoFrame = (index) => {
  demoFrame.value = index
  autoPlay.value = false
}

const resumeDemo = () => {
  autoPlay.value = true
}

const scrollToProcess = () => {
  processRef.value?.scrollIntoView({ behavior: 'smooth' })
}

onMounted(() => {
  demoTimer = window.setInterval(() => {
    if (autoPlay.value) {
      demoFrame.value = (demoFrame.value + 1) % 3
    }
  }, 2400)
})

onBeforeUnmount(() => {
  if (demoTimer) {
    window.clearInterval(demoTimer)
  }
})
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
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
  background: rgba(255, 255, 255, 0.78);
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

.home-brand:hover .logo-mark {
  box-shadow: 7px 8px 0 rgba(24, 160, 251, 0.15);
  transform: rotate(2deg) scale(1.04);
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
  overflow: hidden;
  min-height: 100vh;
  padding: 118px 38px 86px;
}

.hero-section::before {
  content: "";
  position: absolute;
  inset: 72px auto auto 50%;
  width: min(860px, 80vw);
  height: min(560px, 58vw);
  border-radius: 50%;
  background:
    radial-gradient(circle at 28% 34%, rgba(24, 160, 251, 0.22), transparent 28%),
    radial-gradient(circle at 74% 45%, rgba(162, 89, 255, 0.18), transparent 30%),
    radial-gradient(circle at 50% 76%, rgba(27, 196, 125, 0.16), transparent 28%);
  filter: blur(6px);
  transform: translateX(-50%);
}

.hero-title,
.hero-grid {
  position: relative;
  z-index: 1;
  max-width: 1180px;
  margin: 0 auto;
}

.hero-title {
  margin-bottom: 34px;
  text-align: center;
}

.eyebrow {
  margin: 0 0 14px;
  color: #18a0fb;
  font-weight: 900;
}

.hero-title h1 {
  max-width: 920px;
  margin: 0 auto;
  color: #111827;
  font-family: Inter, 'HarmonyOS Sans SC', MiSans, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  font-size: clamp(42px, 6vw, 76px);
  font-weight: 800;
  line-height: 1.08;
  letter-spacing: 0;
}

.hero-title h1 span {
  color: #18a0fb;
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(280px, 0.78fr) minmax(520px, 1.22fr);
  gap: 36px;
  align-items: center;
}

.hero-copy-panel {
  padding: 30px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 10px 12px 0 rgba(17, 24, 39, 0.06);
  backdrop-filter: blur(18px);
}

.hero-kicker {
  display: inline-flex;
  padding: 8px 12px;
  border: 1px dashed rgba(24, 160, 251, 0.42);
  border-radius: 999px;
  color: #18a0fb;
  font-size: 13px;
  font-weight: 900;
}

.hero-copy-panel h2 {
  margin: 20px 0 0;
  color: #374151;
  font-family: Inter, 'HarmonyOS Sans SC', MiSans, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  font-size: clamp(22px, 2.8vw, 34px);
  font-weight: 600;
  line-height: 1.28;
  letter-spacing: 0;
}

.hero-copy-panel p {
  margin: 20px 0 0;
  color: #4b5563;
  font-size: 17px;
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 28px;
}

.analysis-stage {
  perspective: 1400px;
}

.analysis-canvas {
  position: relative;
  min-height: 520px;
  overflow: hidden;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 36px;
  background:
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    rgba(255, 255, 255, 0.9);
  background-size: 26px 26px;
  box-shadow: 20px 26px 0 rgba(17, 24, 39, 0.06);
  cursor: grab;
  transform: rotateX(4deg) rotateY(-6deg);
  animation: canvas-float 8s ease-in-out infinite;
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.analysis-canvas:hover {
  box-shadow: 24px 30px 0 rgba(162, 89, 255, 0.1);
  transform: rotateX(2deg) rotateY(-3deg) translateY(-6px);
}

.canvas-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 22px;
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
}

.canvas-toolbar span,
.demo-top i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #18a0fb;
}

.canvas-toolbar span:nth-child(2),
.demo-top i:nth-child(2) {
  background: #1bc47d;
}

.canvas-toolbar span:nth-child(3),
.demo-top i:nth-child(3) {
  background: #f24e1e;
}

.canvas-toolbar strong {
  margin-left: 8px;
  color: #6b7280;
  font-size: 13px;
}

.red-route {
  position: absolute;
  inset: 72px 18px 20px;
  width: calc(100% - 36px);
  height: calc(100% - 92px);
  pointer-events: none;
}

.red-route path {
  stroke-dasharray: 920;
  stroke-dashoffset: 920;
  animation: draw-route 4.2s ease-in-out infinite;
}

.canvas-card,
.canvas-note,
.comment-node {
  position: absolute;
  border: 1px solid rgba(17, 24, 39, 0.12);
  background: #fff;
  box-shadow: 6px 8px 0 rgba(17, 24, 39, 0.06);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.canvas-card:hover,
.canvas-note:hover,
.comment-node:hover {
  box-shadow: 10px 12px 0 rgba(24, 160, 251, 0.12);
  transform: translateY(-5px) rotate(1deg);
}

.canvas-card {
  width: 210px;
  padding: 16px;
  border-radius: 22px;
}

.canvas-card em,
.canvas-card strong,
.canvas-card small {
  display: block;
}

.canvas-card em {
  color: #6b7280;
  font-style: normal;
  font-weight: 900;
}

.canvas-card strong {
  margin-top: 8px;
  line-height: 1.45;
}

.canvas-card small {
  margin-top: 10px;
  color: #18a0fb;
  font-weight: 900;
}

.topic-card {
  left: 8%;
  top: 23%;
  transform: rotate(-2deg);
}

.sentiment-card {
  right: 9%;
  top: 21%;
  width: 230px;
  transform: rotate(2deg);
}

.sentiment-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 12px;
}

.sentiment-tags span {
  padding: 7px 9px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #374151;
  font-size: 12px;
  font-weight: 900;
}

.risk-note {
  right: 18%;
  bottom: 18%;
  width: 220px;
  padding: 18px;
  border-radius: 18px 18px 28px 18px;
  background: #fff7d6;
  transform: rotate(-3deg);
}

.risk-note strong,
.risk-note p {
  margin: 0;
}

.risk-note p {
  margin-top: 10px;
  color: #5f4b12;
  line-height: 1.6;
}

.comment-card {
  left: 14%;
  bottom: 13%;
  width: 250px;
  transform: rotate(2deg);
}

.comment-node {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 11px;
  border-radius: 999px;
  color: #374151;
  font-size: 13px;
  font-weight: 900;
}

.comment-node span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #a259ff;
}

.node-one {
  left: 41%;
  top: 19%;
}

.node-two {
  left: 47%;
  bottom: 24%;
}

.node-three {
  right: 33%;
  top: 47%;
}

.figma-handle {
  position: absolute;
  width: 13px;
  height: 13px;
  border: 2px solid #18a0fb;
  border-radius: 50%;
  background: #fff;
}

.handle-one {
  left: 7%;
  top: 21%;
}

.handle-two {
  right: 8%;
  top: 19%;
}

.handle-three {
  right: 17%;
  bottom: 16%;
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
  margin: 0 auto 58px;
  text-align: center;
}

.curtain-heading h2 {
  margin: 0;
  font-size: clamp(36px, 5vw, 64px);
  letter-spacing: 0;
}

.curtain-heading p:last-child {
  margin: 16px 0 0;
  color: #6b7280;
  line-height: 1.8;
}

.route-map {
  position: relative;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 22px;
  max-width: 1180px;
  min-height: 760px;
  margin: 0 auto;
}

.map-line {
  position: absolute;
  top: 68px;
  left: 0;
  width: 100%;
  height: 420px;
  pointer-events: none;
}

.map-stop {
  position: relative;
  z-index: 1;
  align-self: start;
}

.stop-1 {
  margin-top: 140px;
}

.stop-2 {
  margin-top: 32px;
}

.stop-3 {
  margin-top: 196px;
}

.stop-4 {
  margin-top: 82px;
}

.pin {
  position: relative;
  display: grid;
  place-items: center;
  width: 76px;
  height: 76px;
  margin: 0 auto 18px;
  border: 3px solid #111827;
  border-radius: 50% 50% 50% 12px;
  color: #fff;
  box-shadow: 7px 8px 0 rgba(17, 24, 39, 0.08);
  transform: rotate(-45deg);
}

.pin span {
  display: block;
  font-size: 15px;
  font-weight: 900;
  transform: rotate(45deg);
}

.route-card {
  overflow: hidden;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 28px;
  background: #f9fafc;
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.28s ease, box-shadow 0.28s ease;
}

.route-card:hover {
  box-shadow: 13px 15px 0 rgba(17, 24, 39, 0.07);
  transform: translateY(-8px);
}

.step-copy {
  padding: 22px 22px 16px;
}

.step-copy span {
  display: inline-grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  color: #fff;
  font-size: 13px;
  font-weight: 900;
}

.step-copy h3 {
  margin: 18px 0 0;
  font-size: 28px;
  letter-spacing: 0;
}

.step-copy p {
  margin: 12px 0 0;
  color: #4b5563;
  line-height: 1.7;
}

.step-copy strong {
  display: block;
  margin-top: 12px;
  color: #111827;
  line-height: 1.65;
}

.demo-panel {
  overflow: hidden;
  margin: 0 14px 14px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 22px;
  background: #fff;
}

.demo-top {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 14px;
  border-bottom: 1px solid rgba(17, 24, 39, 0.08);
}

.demo-top strong {
  margin-left: auto;
  color: #6b7280;
  font-size: 12px;
}

.demo-body {
  padding: 18px;
}

.demo-title {
  font-size: 20px;
  font-weight: 900;
}

.demo-body p {
  min-height: 48px;
  margin: 10px 0 0;
  color: #4b5563;
  line-height: 1.6;
}

.demo-bars {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  height: 112px;
  margin-top: 18px;
  padding: 14px;
  border-left: 2px solid rgba(17, 24, 39, 0.12);
  border-bottom: 2px solid rgba(17, 24, 39, 0.12);
}

.demo-bars b {
  display: block;
  width: 24px;
  min-height: 18px;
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
  gap: 8px;
  margin-top: 18px;
}

.demo-tags em {
  padding: 7px 10px;
  border: 1px dashed rgba(17, 24, 39, 0.2);
  border-radius: 999px;
  color: #4b5563;
  font-size: 12px;
  font-style: normal;
  font-weight: 900;
}

.demo-controls {
  display: flex;
  gap: 8px;
  padding: 0 18px 18px;
}

.demo-controls button {
  display: grid;
  place-items: center;
  min-width: 30px;
  height: 30px;
  border: 1px solid rgba(17, 24, 39, 0.14);
  border-radius: 999px;
  background: #fff;
  color: #374151;
  cursor: pointer;
  font: inherit;
  font-size: 12px;
  font-weight: 900;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.demo-controls button:hover,
.demo-controls button.active {
  border-color: #111827;
  box-shadow: 3px 4px 0 rgba(17, 24, 39, 0.08);
  transform: translateY(-2px);
}

.demo-controls .play-button {
  margin-left: auto;
  padding: 0 12px;
  color: #18a0fb;
}

.final-cta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  max-width: 1120px;
  margin: 54px auto 0;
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

@keyframes canvas-float {
  0%,
  100% {
    transform: rotateX(4deg) rotateY(-6deg) translateY(0);
  }
  50% {
    transform: rotateX(4deg) rotateY(-6deg) translateY(-16px);
  }
}

@keyframes draw-route {
  0% {
    stroke-dashoffset: 920;
  }
  48%,
  100% {
    stroke-dashoffset: 0;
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

@media (max-width: 1120px) {
  .hero-grid {
    grid-template-columns: 1fr;
  }

  .analysis-canvas {
    min-height: 500px;
  }

  .route-map {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    min-height: auto;
  }

  .map-line {
    display: none;
  }

  .stop-1,
  .stop-2,
  .stop-3,
  .stop-4 {
    margin-top: 0;
  }
}

@media (max-width: 720px) {
  .home-nav {
    padding: 14px 18px;
  }

  .hero-section {
    padding: 104px 18px 70px;
  }

  .hero-title h1 {
    font-size: clamp(36px, 10vw, 56px);
    line-height: 1.1;
  }

  .hero-copy-panel {
    padding: 22px;
  }

  .hero-copy-panel h2 {
    font-size: clamp(22px, 7vw, 30px);
  }

  .analysis-canvas {
    min-height: 560px;
    transform: none;
  }

  .analysis-canvas:hover {
    transform: translateY(-4px);
  }

  .topic-card,
  .sentiment-card,
  .comment-card,
  .risk-note {
    left: 22px;
    right: auto;
    width: calc(100% - 44px);
  }

  .topic-card {
    top: 82px;
  }

  .sentiment-card {
    top: 190px;
  }

  .comment-card {
    bottom: 126px;
  }

  .risk-note {
    bottom: 22px;
  }

  .comment-node,
  .figma-handle {
    display: none;
  }

  .process-section {
    padding: 72px 16px 90px;
  }

  .route-map {
    grid-template-columns: 1fr;
  }

  .final-cta {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
