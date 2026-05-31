<template>
  <div class="summary-page" v-loading="loading">
    <el-card v-if="report.topic">
      <template #header>
        <div class="card-header">
          <div>
            <p class="eyebrow">舆情研判报告</p>
            <h2>{{ report.topic.topicName }}</h2>
            <p>{{ report.topic.keyword || '暂无关键词' }}</p>
          </div>
          <div class="actions">
            <el-button :disabled="!report.topic.topicUrl" @click="openUrl(report.topic.topicUrl)">
              打开微博话题
            </el-button>
            <el-button type="primary" @click="router.push({ path: '/analysis', query: { topicId } })">
              查看分析
            </el-button>
          </div>
        </div>
      </template>

      <section class="conclusion-panel">
        <el-tag :type="riskTagType(report.riskLevel)" size="large">风险等级：{{ report.riskLevel }}</el-tag>
        <el-tag type="info" size="large">阶段：{{ report.stage }}</el-tag>
        <p>{{ report.conclusion }}</p>
      </section>

      <el-row :gutter="16" class="mb-20">
        <el-col :xs="12" :md="6">
          <div class="metric">
            <span>总评论数</span>
            <strong>{{ report.total || 0 }}</strong>
          </div>
        </el-col>
        <el-col :xs="12" :md="6">
          <div class="metric positive">
            <span>正面</span>
            <strong>{{ report.positive || 0 }}</strong>
            <em>{{ report.positiveRate || 0 }}%</em>
          </div>
        </el-col>
        <el-col :xs="12" :md="6">
          <div class="metric neutral">
            <span>中性</span>
            <strong>{{ report.neutral || 0 }}</strong>
            <em>{{ report.neutralRate || 0 }}%</em>
          </div>
        </el-col>
        <el-col :xs="12" :md="6">
          <div class="metric negative">
            <span>负面</span>
            <strong>{{ report.negative || 0 }}</strong>
            <em>{{ report.negativeRate || 0 }}%</em>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="16" class="mb-20">
        <el-col :xs="24" :md="12">
          <el-card shadow="never">
            <template #header>舆情概况</template>
            <div class="info-list">
              <span>数据范围：{{ report.dateRange?.start || '暂无' }} 至 {{ report.dateRange?.end || '暂无' }}</span>
              <span>覆盖天数：{{ report.dateRange?.days || 0 }} 天</span>
              <span>峰值日期：{{ report.peak?.date || '暂无' }}，{{ report.peak?.count || 0 }} 条</span>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-card shadow="never">
            <template #header>高频关键词</template>
            <div class="tag-list">
              <el-tag v-for="item in report.keywords" :key="item.word" effect="plain">
                {{ item.word }} {{ item.count }}
              </el-tag>
              <el-empty v-if="!report.keywords?.length" description="暂无关键词" :image-size="60" />
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-card class="mb-20" shadow="never">
        <template #header>主要观点聚类</template>
        <el-row :gutter="12">
          <el-col v-for="cluster in report.clusters" :key="cluster.name" :xs="24" :md="8">
            <div class="cluster-card">
              <div class="cluster-title">
                <strong>{{ cluster.name }}</strong>
                <el-tag size="small">{{ cluster.count }} 条 / {{ cluster.rate }}%</el-tag>
              </div>
              <div class="tag-list compact">
                <el-tag v-for="word in cluster.keywords" :key="word.word" size="small" effect="plain">
                  {{ word.word }}
                </el-tag>
              </div>
              <p v-for="comment in cluster.representativeComments" :key="comment.id" class="comment-snippet">
                {{ comment.content }}
              </p>
            </div>
          </el-col>
        </el-row>
        <el-empty v-if="!report.clusters?.length" description="暂无观点聚类" />
      </el-card>

      <el-row :gutter="16" class="mb-20">
        <el-col :xs="24" :md="12">
          <el-card shadow="never">
            <template #header>风险点</template>
            <div class="tag-list danger">
              <el-tag v-for="item in report.riskWords" :key="item.word" type="danger" effect="plain">
                {{ item.word }} {{ item.count }}
              </el-tag>
              <el-empty v-if="!report.riskWords?.length" description="暂无明显风险词" :image-size="60" />
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-card shadow="never">
            <template #header>证据链</template>
            <div class="link-list">
              <el-button
                v-for="link in report.evidenceLinks"
                :key="link.url"
                link
                type="primary"
                @click="openUrl(link.url)"
              >
                {{ link.type }}：{{ truncate(link.title, 28) }}
              </el-button>
              <el-empty v-if="!report.evidenceLinks?.length" description="暂无可打开链接" :image-size="60" />
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never">
        <template #header>代表评论与风险评论</template>
        <el-tabs>
          <el-tab-pane label="代表评论">
            <comment-table :rows="report.representativeComments" @open="openUrl" />
          </el-tab-pane>
          <el-tab-pane label="风险评论">
            <comment-table :rows="report.riskComments" @open="openUrl" />
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </el-card>

    <el-empty v-else description="请选择一个话题查看总结">
      <el-button type="primary" @click="router.push('/topics')">返回话题池</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { computed, defineComponent, h, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElMessage, ElTable, ElTableColumn, ElTag } from 'element-plus'
import { getAnalysisReport } from '../api'

const route = useRoute()
const router = useRouter()
const topicId = computed(() => Number(route.query.topicId))
const loading = ref(false)
const report = ref({})

const CommentTable = defineComponent({
  props: {
    rows: {
      type: Array,
      default: () => []
    }
  },
  emits: ['open'],
  setup(props, { emit }) {
    return () => h(ElTable, { data: props.rows, border: true, stripe: true }, {
      default: () => [
        h(ElTableColumn, { prop: 'content', label: '内容', minWidth: 360, showOverflowTooltip: true }),
        h(ElTableColumn, { prop: 'publishTime', label: '发布时间', width: 180 }),
        h(ElTableColumn, { label: '情感', width: 100 }, {
          default: ({ row }) => h(ElTag, { type: sentimentType(row.sentimentLabel) }, () => row.sentimentLabel || '未知')
        }),
        h(ElTableColumn, { prop: 'likeCount', label: '点赞', width: 80 }),
        h(ElTableColumn, { label: '链接', width: 110 }, {
          default: ({ row }) => h(ElButton, {
            link: true,
            type: 'primary',
            disabled: !row.postUrl,
            onClick: () => emit('open', row.postUrl)
          }, () => '打开帖子')
        })
      ]
    })
  }
})

const loadReport = async () => {
  if (!topicId.value) return
  loading.value = true
  try {
    report.value = await getAnalysisReport(topicId.value) || {}
  } catch (error) {
    ElMessage.error('加载总结报告失败')
  } finally {
    loading.value = false
  }
}

const riskTagType = (level) => {
  if (level === '高') return 'danger'
  if (level === '中') return 'warning'
  return 'success'
}

const sentimentType = (label) => {
  const map = { 正面: 'success', 中性: 'info', 负面: 'danger' }
  return map[label] || 'info'
}

const truncate = (value, length) => {
  if (!value) return '未命名链接'
  return value.length > length ? `${value.slice(0, length)}...` : value
}

const openUrl = (url) => {
  if (url) {
    window.open(url, '_blank')
  }
}

onMounted(loadReport)
</script>

<style scoped>
.summary-page {
  color: #303133;
}

.card-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.eyebrow {
  margin: 0 0 6px;
  color: #409eff;
  font-weight: 600;
}

h2 {
  margin: 0;
}

.card-header p {
  margin: 8px 0 0;
  color: #909399;
}

.actions,
.tag-list,
.batch-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.conclusion-panel {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  border: 1px solid #e6edf5;
  border-radius: 8px;
  background: #f8fbff;
}

.conclusion-panel p {
  margin: 0;
  line-height: 1.7;
}

.mb-20 {
  margin-bottom: 20px;
}

.metric {
  padding: 18px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  background: #fafafa;
}

.metric span,
.metric em {
  display: block;
  color: #909399;
  font-style: normal;
}

.metric strong {
  display: block;
  margin: 6px 0;
  font-size: 28px;
}

.metric.positive strong {
  color: #67c23a;
}

.metric.neutral strong {
  color: #909399;
}

.metric.negative strong {
  color: #f56c6c;
}

.info-list,
.link-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  color: #606266;
}

.cluster-card {
  min-height: 180px;
  margin-bottom: 12px;
  padding: 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
}

.cluster-title {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.compact {
  margin-bottom: 8px;
}

.comment-snippet {
  margin: 6px 0;
  color: #606266;
  line-height: 1.6;
}
</style>
