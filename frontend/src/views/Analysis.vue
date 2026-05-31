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

        <div class="stat-strip">
          <div class="stat-card">
            <div class="stat-title">总评论数</div>
            <div class="stat-value">{{ summary.total || 0 }}</div>
          </div>
          <div class="stat-card positive">
            <div class="stat-title">正面评论</div>
            <div class="stat-value">{{ summary.positive || 0 }}</div>
            <div class="stat-percent">{{ getPercent(summary.positive, summary.total) }}%</div>
          </div>
          <div class="stat-card neutral">
            <div class="stat-title">中性评论</div>
            <div class="stat-value">{{ summary.neutral || 0 }}</div>
            <div class="stat-percent">{{ getPercent(summary.neutral, summary.total) }}%</div>
          </div>
          <div class="stat-card negative">
            <div class="stat-title">负面评论</div>
            <div class="stat-value">{{ summary.negative || 0 }}</div>
            <div class="stat-percent">{{ getPercent(summary.negative, summary.total) }}%</div>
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
            <span>评论列表</span>
            <el-radio-group v-model="sentimentFilter" @change="loadComments">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="正面">正面</el-radio-button>
              <el-radio-button label="中性">中性</el-radio-button>
              <el-radio-button label="负面">负面</el-radio-button>
              <el-radio-button label="risk">风险评论</el-radio-button>
            </el-radio-group>
          </div>

            <el-table :data="comments" v-loading="commentLoading" border stripe>
          <el-table-column prop="cleanContent" label="评论内容" min-width="400" show-overflow-tooltip />
          <el-table-column prop="publishTime" label="发布时间" width="180" />
          <el-table-column prop="likeCount" label="点赞" width="90">
            <template #default="{ row }">
              {{ row.likeCount || 0 }}
            </template>
          </el-table-column>
          <el-table-column prop="sentimentLabel" label="情感标签" width="120">
            <template #default="{ row }">
              <el-tag :type="getSentimentType(row.sentimentLabel)">
                {{ row.sentimentLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="帖子链接" width="110">
            <template #default="{ row }">
              <el-button link type="primary" :disabled="!row.postUrl" @click="openPost(row)">
                打开帖子
              </el-button>
            </template>
          </el-table-column>
        </el-table>

            <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="commentTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadComments"
          @current-change="loadComments"
          style="margin-top: 20px; justify-content: flex-end"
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

.stat-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-card {
  min-height: 118px;
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 20px;
  background: #fff;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.05);
}

.stat-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
}

.stat-percent {
  font-size: 14px;
  color: #606266;
  margin-top: 5px;
}

.positive .stat-value {
  color: #67c23a;
}

.neutral .stat-value {
  color: #909399;
}

.negative .stat-value {
  color: #f56c6c;
}

.canvas-grid {
  display: grid;
  grid-template-columns: minmax(260px, 0.82fr) minmax(320px, 1.18fr);
  gap: 18px;
}

.canvas-panel {
  min-width: 0;
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 5px 7px 0 rgba(17, 24, 39, 0.05);
}

.canvas-panel.wide {
  grid-column: auto;
}

.comment-panel {
  grid-column: 1 / -1;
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
  height: 320px;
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

@keyframes topic-scroll {
  from {
    transform: translateX(0);
  }
  to {
    transform: translateX(-120px);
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

  .stat-strip,
  .canvas-grid {
    grid-template-columns: 1fr;
  }

  .topic-chip {
    flex-basis: 210px;
  }
}
</style>
