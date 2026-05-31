<template>
  <div class="analysis">
    <!-- 话题选择 -->
    <el-card class="mb-20">
      <el-form :inline="true">
        <el-form-item label="选择话题">
          <el-select
            v-model="selectedTopicId"
            placeholder="请选择话题"
            style="width: 300px"
            @change="loadData"
          >
            <el-option
              v-for="topic in topics"
              :key="topic.id"
              :label="topic.topicName"
              :value="topic.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
    </el-card>

    <template v-if="selectedTopicId">
      <!-- 情感统计卡片 -->
      <el-row :gutter="20" class="mb-20">
        <el-col :span="6">
          <el-card shadow="hover">
            <div class="stat-card">
              <div class="stat-title">总评论数</div>
              <div class="stat-value">{{ summary.total || 0 }}</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover">
            <div class="stat-card positive">
              <div class="stat-title">正面评论</div>
              <div class="stat-value">{{ summary.positive || 0 }}</div>
              <div class="stat-percent">
                {{ getPercent(summary.positive, summary.total) }}%
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover">
            <div class="stat-card neutral">
              <div class="stat-title">中性评论</div>
              <div class="stat-value">{{ summary.neutral || 0 }}</div>
              <div class="stat-percent">
                {{ getPercent(summary.neutral, summary.total) }}%
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover">
            <div class="stat-card negative">
              <div class="stat-title">负面评论</div>
              <div class="stat-value">{{ summary.negative || 0 }}</div>
              <div class="stat-percent">
                {{ getPercent(summary.negative, summary.total) }}%
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 饼图 -->
      <el-row :gutter="20" class="mb-20">
        <el-col :span="12">
          <el-card>
            <template #header>
              <span>情感分布</span>
            </template>
            <v-chart :option="pieOption" style="height: 350px" autoresize />
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card>
            <template #header>
              <span>评论趋势（按天）</span>
            </template>
            <v-chart :option="lineOption" style="height: 350px" autoresize />
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="20" class="mb-20">
        <el-col :span="12">
          <el-card>
            <template #header>
              <span>关键词 Top</span>
            </template>
            <div class="keyword-list">
              <el-tag v-for="item in report.keywords" :key="item.word" effect="plain">
                {{ item.word }} {{ item.count }}
              </el-tag>
              <el-empty v-if="!report.keywords?.length" description="暂无关键词" :image-size="60" />
            </div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card>
            <template #header>
              <span>趋势峰值说明</span>
            </template>
            <div class="peak-box">
              <el-tag :type="riskTagType(report.riskLevel)">风险等级：{{ report.riskLevel || '低' }}</el-tag>
              <el-tag type="info">阶段：{{ report.stage || '暂无数据' }}</el-tag>
              <p>{{ report.conclusion || '暂无分析结论。' }}</p>
              <p>峰值日期：{{ report.peak?.date || '暂无' }}，评论量 {{ report.peak?.count || 0 }} 条。</p>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 评论列表 -->
      <el-card>
        <template #header>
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
        </template>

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
      </el-card>
    </template>

    <el-empty v-else description="请选择话题查看数据" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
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
      data: [
        { value: summary.positive || 0, name: '正面' },
        { value: summary.neutral || 0, name: '中性' },
        { value: summary.negative || 0, name: '负面' }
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
      markPoint: {
        data: report.value?.peak?.date ? [
          { name: '峰值', coord: [report.value.peak.date, report.value.peak.count], value: report.value.peak.count }
        ] : []
      }
    }
  ]
}))

onMounted(async () => {
  await loadTopics()
  if (route.query.topicId) {
    selectedTopicId.value = parseInt(route.query.topicId)
    await loadData()
  }
})
</script>

<style scoped>
.mb-20 {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-card {
  text-align: center;
  padding: 10px 0;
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
</style>
