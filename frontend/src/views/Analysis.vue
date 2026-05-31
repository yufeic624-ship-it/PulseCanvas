<template>
  <div class="analysis">
    <section class="analysis-hero">
      <div>
        <p class="eyebrow">Step 04 / Analysis Canvas</p>
        <h2>舆情分析画布</h2>
        <p>滚动浏览话题，查看情感分布、评论趋势、关键词和风险评论。</p>
      </div>
      <div class="topic-rail" v-if="topics.length">
        <div class="topic-rail-track">
          <button
            v-for="topic in topics"
            :key="topic.id"
            type="button"
            class="topic-chip"
            :class="{ active: selectedTopicId === topic.id }"
            @click="selectTopic(topic.id)"
          >
            <strong>{{ topic.topicName }}</strong>
            <span>{{ topic.keyword || '暂无关键词' }}</span>
          </button>
        </div>
      </div>
      <div class="hero-actions">
        <el-button type="primary" :disabled="!selectedTopicId" @click="goSummary">
          <el-icon><Right /></el-icon>
          AI 智能总结
        </el-button>
      </div>
    </section>

    <template v-if="selectedTopicId">
      <section class="analysis-canvas">
        <div class="canvas-toolbar">
          <span>Canvas Metrics</span>
          <strong>{{ topics.find(item => item.id === selectedTopicId)?.topicName || '当前话题' }}</strong>
        </div>

        <div class="summary-bars">
          <div
            v-for="item in summaryBars"
            :key="item.label"
            class="summary-bar"
            :class="item.tone"
          >
            <div class="summary-bar-meta">
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
              <em v-if="item.percent !== null">{{ item.percent }}%</em>
            </div>
            <div class="summary-bar-track">
              <i :style="{ width: item.width }" />
            </div>
          </div>
        </div>

        <div class="canvas-grid">
          <section class="canvas-panel chart-panel">
            <div class="panel-header">
              <span>情感分布</span>
            </div>
            <v-chart :option="pieOption" class="chart-box" autoresize />
          </section>

          <section class="canvas-panel chart-panel wide">
            <div class="panel-header">
              <span>评论趋势（按天）</span>
            </div>
            <v-chart :option="lineOption" class="chart-box" autoresize />
          </section>

          <section class="canvas-panel">
            <div class="panel-header">
              <span>关键词 Top</span>
            </div>
            <div class="keyword-list">
              <el-tag v-for="item in report.keywords" :key="item.word" effect="plain">
                {{ item.word }} {{ item.count }}
              </el-tag>
              <el-empty v-if="!report.keywords?.length" description="暂无关键词" :image-size="60" />
            </div>
          </section>

          <section class="canvas-panel">
            <div class="panel-header">
              <span>趋势峰值说明</span>
            </div>
            <div class="peak-box">
              <el-tag :type="riskTagType(report.riskLevel)">风险等级：{{ report.riskLevel || '低' }}</el-tag>
              <el-tag type="info">阶段：{{ report.stage || '暂无数据' }}</el-tag>
              <p>{{ report.conclusion || '暂无分析结论。' }}</p>
              <p>峰值日期：{{ report.peak?.date || '暂无' }}，评论量 {{ report.peak?.count || 0 }} 条。</p>
            </div>
          </section>

          <section class="canvas-panel comment-panel">
            <div class="card-header">
              <span>评论弹幕</span>
              <el-radio-group v-model="sentimentFilter" @change="loadComments">
                <el-radio-button label="">全部</el-radio-button>
                <el-radio-button label="正面">正面</el-radio-button>
                <el-radio-button label="中性">中性</el-radio-button>
                <el-radio-button label="负面">负面</el-radio-button>
                <el-radio-button label="risk">风险评论</el-radio-button>
              </el-radio-group>
            </div>

            <div class="barrage-stage" v-loading="commentLoading">
              <button
                v-for="(comment, index) in comments"
                :key="comment.id || `${index}-${comment.cleanContent}`"
                type="button"
                class="barrage-item"
                :class="[getSentimentClass(comment.sentimentLabel), { disabled: !comment.postUrl }]"
                :disabled="!comment.postUrl"
                :style="getBarrageStyle(index)"
                :title="comment.cleanContent"
                @click="openPost(comment)"
              >
                {{ getBarrageText(comment.cleanContent) }}
              </button>
              <el-empty
                v-if="!commentLoading && comments.length === 0"
                description="暂无评论弹幕"
                :image-size="60"
              />
            </div>

            <el-pagination
              v-model:current-page="currentPage"
              v-model:page-size="pageSize"
              :total="commentTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="loadComments"
              @current-change="loadComments"
              style="margin-top: 16px; justify-content: flex-end"
            />
          </section>
        </div>
      </section>
    </template>

    <el-empty v-else description="请选择话题查看数据" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, LineChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import { getTopics, getComments, getSentimentSummary, getTrend, getAnalysisReport } from '../api'

use([CanvasRenderer, PieChart, LineChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent])

const topics = ref([])
const route = useRoute()
const router = useRouter()
const selectedTopicId = ref(null)
const summary = reactive({
  total: 0,
  positive: 0,
  neutral: 0,
  negative: 0
})

const commentLoading = ref(false)
const comments = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const commentTotal = ref(0)
const sentimentFilter = ref('')
const trendData = ref([])
const report = ref({})

const summaryBars = computed(() => {
  const total = Number(summary.total || 0)
  const maxValue = Math.max(total, summary.positive || 0, summary.neutral || 0, summary.negative || 0, 1)
  const buildItem = (label, value, tone, showPercent = true) => {
    const safeValue = Number(value || 0)
    return {
      label,
      value: safeValue,
      tone,
      percent: showPercent && total ? getPercent(safeValue, total) : null,
      width: `${Math.max(4, Math.min(100, (safeValue / maxValue) * 100))}%`
    }
  }
  return [
    buildItem('总评论数', total, 'total', false),
    buildItem('正面评论', summary.positive, 'positive'),
    buildItem('中性评论', summary.neutral, 'neutral'),
    buildItem('负面评论', summary.negative, 'negative')
  ]
})

// 加载话题列表
const loadTopics = async () => {
  try {
    const res = await getTopics()
    topics.value = res || []
    if (!selectedTopicId.value && topics.value.length > 0) {
      selectedTopicId.value = topics.value[0].id
      await loadData()
    }
  } catch (error) {
    ElMessage.error('加载话题列表失败')
  }
}

// 加载数据
const loadData = async () => {
  if (!selectedTopicId.value) return
  
  await loadSummary()
  await loadTrend()
  await loadReport()
  await loadComments()
}

// 加载情感统计
const loadSummary = async () => {
  try {
    const res = await getSentimentSummary(selectedTopicId.value)
    Object.assign(summary, res)
  } catch (error) {
    ElMessage.error('加载统计数据失败')
  }
}

const loadReport = async () => {
  try {
    report.value = await getAnalysisReport(selectedTopicId.value) || {}
  } catch (error) {
    report.value = {}
    ElMessage.error('加载报告数据失败')
  }
}

const loadTrend = async () => {
  try {
    trendData.value = await getTrend(selectedTopicId.value) || []
  } catch (error) {
    trendData.value = []
    ElMessage.error('加载趋势数据失败')
  }
}

// 加载评论列表
const loadComments = async () => {
  commentLoading.value = true
  try {
    const params = {
      topicId: selectedTopicId.value,
      page: currentPage.value,
      size: pageSize.value
    }
    if (sentimentFilter.value === 'risk') {
      params.riskOnly = true
    } else if (sentimentFilter.value) {
      params.sentiment = sentimentFilter.value
    }
    const res = await getComments(params)
    comments.value = res.records || []
    commentTotal.value = res.total || 0
  } catch (error) {
    ElMessage.error('加载评论列表失败')
  } finally {
    commentLoading.value = false
  }
}

const riskTagType = (level) => {
  if (level === '高') return 'danger'
  if (level === '中') return 'warning'
  return 'success'
}

const openPost = (row) => {
  if (row.postUrl) {
    window.open(row.postUrl, '_blank')
  }
}

const getBarrageText = (text = '') => {
  return String(text || '暂无内容').trim().slice(0, 10)
}

const getBarrageStyle = (index) => {
  const lane = index % 5
  return {
    top: `${18 + lane * 34}px`,
    animationDelay: `${index * 0.9}s`,
    animationDuration: `${16 + (index % 4) * 2}s`
  }
}

const getSentimentClass = (label) => {
  const map = {
    '正面': 'positive',
    '中性': 'neutral',
    '负面': 'negative'
  }
  return map[label] || 'neutral'
}

const selectTopic = async (topicId) => {
  selectedTopicId.value = topicId
  currentPage.value = 1
  sentimentFilter.value = ''
  await loadData()
}

const goSummary = () => {
  if (selectedTopicId.value) {
    router.push({ path: '/summary', query: { topicId: selectedTopicId.value } })
  }
}

// 计算百分比
const getPercent = (value, total) => {
  if (!total) return 0
  return ((value / total) * 100).toFixed(1)
}

// 获取情感类型
const getSentimentType = (label) => {
  const map = {
    '正面': 'success',
    '中性': 'info',
    '负面': 'danger'
  }
  return map[label] || 'info'
}

// 饼图配置
const pieOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    formatter: '{b}: {c} ({d}%)'
  },
  legend: {
    orient: 'vertical',
    left: 'left'
  },
  series: [
    {
      type: 'pie',
      radius: '60%',
      itemStyle: {
        borderWidth: 3,
        borderColor: '#fff'
      },
      data: [
        { value: summary.positive || 0, name: '正面', itemStyle: { color: '#1bc47d' } },
        { value: summary.neutral || 0, name: '中性', itemStyle: { color: '#a3aab8' } },
        { value: summary.negative || 0, name: '负面', itemStyle: { color: '#f24e1e' } }
      ],
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.5)'
        }
      }
    }
  ]
}))

const lineOption = computed(() => ({
  tooltip: {
    trigger: 'axis'
  },
  xAxis: {
    type: 'category',
    data: trendData.value.map(item => item.date)
  },
  yAxis: {
    type: 'value'
  },
  series: [
    {
      data: trendData.value.map(item => item.count),
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 9,
      lineStyle: {
        width: 5,
        color: '#18a0fb',
        shadowBlur: 8,
        shadowColor: 'rgba(24, 160, 251, 0.22)'
      },
      itemStyle: {
        color: '#fff',
        borderColor: '#18a0fb',
        borderWidth: 3
      },
      areaStyle: {
        color: 'rgba(24, 160, 251, 0.08)'
      },
      markPoint: {
        data: report.value?.peak?.date ? [
          { name: '峰值', coord: [report.value.peak.date, report.value.peak.count], value: report.value.peak.count }
        ] : []
      }
    }
  ]
}))

onMounted(async () => {
  if (route.query.topicId) {
    selectedTopicId.value = parseInt(route.query.topicId)
  }
  await loadTopics()
  if (selectedTopicId.value) {
    await loadData()
  }
})
</script>

<style scoped>
.analysis-hero {
  display: grid;
  grid-template-columns: minmax(240px, 0.82fr) minmax(320px, 1fr) auto;
  gap: 18px;
  align-items: center;
  margin-bottom: 20px;
  padding: 30px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 8px 10px 0 rgba(24, 160, 251, 0.09);
}

.eyebrow {
  margin: 0 0 6px;
  color: #18a0fb;
  font-weight: 800;
}

.analysis-hero h2 {
  margin: 0;
  font-size: clamp(30px, 4vw, 48px);
  color: #111827;
}

.analysis-hero p:last-child {
  margin: 8px 0 0;
  color: #6b7280;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10px;
}

.topic-rail {
  min-width: 0;
  overflow-x: auto;
  padding: 2px 4px 10px;
}

.topic-rail-track {
  display: flex;
  width: max-content;
  gap: 12px;
  animation: topic-scroll 28s ease-in-out infinite alternate;
}

.topic-rail:hover .topic-rail-track {
  animation-play-state: paused;
}

.topic-chip {
  flex: 0 0 230px;
  padding: 12px 14px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 16px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.topic-chip:hover,
.topic-chip.active {
  transform: translateY(-2px);
  border-color: rgba(162, 89, 255, 0.5);
  box-shadow: 6px 8px 0 rgba(162, 89, 255, 0.1);
}

.topic-chip strong,
.topic-chip span {
  display: block;
}

.topic-chip strong {
  overflow: hidden;
  color: #111827;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.topic-chip span {
  margin-top: 6px;
  overflow: hidden;
  color: #6b7280;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.analysis-canvas {
  overflow: hidden;
  padding: 22px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 30px;
  background:
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    rgba(255, 255, 255, 0.94);
  background-size: 28px 28px;
  box-shadow: 8px 10px 0 rgba(24, 160, 251, 0.06);
}

.canvas-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
}

.canvas-toolbar span,
.canvas-toolbar strong {
  display: block;
}

.canvas-toolbar span {
  color: #18a0fb;
  font-size: 12px;
  font-weight: 900;
}

.canvas-toolbar strong {
  color: #111827;
  font-size: 22px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
}

.summary-bars {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.summary-bar {
  min-width: 0;
  padding: 10px 12px;
  border-left: 4px solid #18a0fb;
  background: rgba(255, 255, 255, 0.55);
}

.summary-bar.positive {
  border-left-color: #1bc47d;
}

.summary-bar.neutral {
  border-left-color: #a3aab8;
}

.summary-bar.negative {
  border-left-color: #f24e1e;
}

.summary-bar-meta {
  display: grid;
  grid-template-columns: 1fr auto auto;
  align-items: baseline;
  gap: 8px;
}

.summary-bar-meta span {
  overflow: hidden;
  color: #6b7280;
  font-size: 12px;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-bar-meta strong {
  color: #111827;
  font-size: 18px;
  line-height: 1;
}

.summary-bar-meta em {
  color: #909399;
  font-size: 12px;
  font-style: normal;
}

.summary-bar-track {
  overflow: hidden;
  height: 7px;
  margin-top: 8px;
  border-radius: 999px;
  background: rgba(17, 24, 39, 0.08);
}

.summary-bar-track i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #18a0fb;
}

.summary-bar.positive .summary-bar-track i {
  background: #1bc47d;
}

.summary-bar.neutral .summary-bar-track i {
  background: #a3aab8;
}

.summary-bar.negative .summary-bar-track i {
  background: #f24e1e;
}

.canvas-grid {
  display: grid;
  grid-template-columns: minmax(260px, 0.82fr) minmax(320px, 1.18fr);
  gap: 18px;
}

.canvas-panel {
  min-width: 0;
  padding: 6px 4px 18px;
  border: 0;
  background: transparent;
  box-shadow: none;
}

.canvas-panel.wide {
  grid-column: auto;
}

.comment-panel {
  grid-column: 1 / -1;
  min-height: 260px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  color: #111827;
  font-size: 18px;
  font-weight: 900;
}

.chart-box {
  height: 300px;
}

.keyword-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-height: 80px;
}

.peak-box {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: #606266;
  line-height: 1.7;
}

.peak-box p {
  width: 100%;
  margin: 0;
}

.barrage-stage {
  position: relative;
  overflow: hidden;
  min-height: 210px;
  border-top: 1px dashed rgba(17, 24, 39, 0.14);
  border-bottom: 1px dashed rgba(17, 24, 39, 0.14);
}

.barrage-stage:hover .barrage-item {
  animation-play-state: paused;
}

.barrage-item {
  position: absolute;
  left: 0;
  max-width: 160px;
  padding: 6px 12px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 999px;
  background: #fff;
  color: #111827;
  font-size: 13px;
  font-weight: 800;
  white-space: nowrap;
  cursor: pointer;
  box-shadow: 3px 4px 0 rgba(17, 24, 39, 0.05);
  animation-name: barrage-flow;
  animation-timing-function: linear;
  animation-iteration-count: infinite;
}

.barrage-item.positive {
  border-color: rgba(27, 196, 125, 0.45);
  color: #128a5a;
}

.barrage-item.neutral {
  border-color: rgba(163, 170, 184, 0.55);
  color: #606266;
}

.barrage-item.negative {
  border-color: rgba(242, 78, 30, 0.45);
  color: #c93612;
}

.barrage-item.disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.barrage-item:hover:not(.disabled) {
  transform: translateY(-2px);
}

@keyframes topic-scroll {
  from {
    transform: translateX(0);
  }
  to {
    transform: translateX(-120px);
  }
}

@keyframes barrage-flow {
  from {
    transform: translateX(-180px);
  }
  to {
    transform: translateX(calc(100vw - 120px));
  }
}

@media (max-width: 760px) {
  .analysis-hero {
    align-items: flex-start;
    grid-template-columns: 1fr;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .summary-bars,
  .canvas-grid {
    grid-template-columns: 1fr;
  }

  .card-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .topic-chip {
    flex-basis: 210px;
  }
}
</style>
