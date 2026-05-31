<template>
  <div class="dashboard">
    <section class="hero-panel">
      <div>
        <p class="eyebrow">微博舆情监测</p>
        <h1>舆情监测工作台</h1>
        <p class="hero-desc">从微博热搜选择话题，加入话题池后启动采集，并进入分析与总结流程。</p>
      </div>
      <div class="hero-actions">
        <el-button type="primary" @click="loadHotTopics" :loading="hotLoading">
          <el-icon><Refresh /></el-icon>
          刷新热搜
        </el-button>
        <el-button @click="router.push('/topics')">
          <el-icon><FolderOpened /></el-icon>
          话题池
        </el-button>
      </div>
    </section>

    <el-card class="workflow-card">
      <el-steps :active="1" finish-status="success" simple>
        <el-step title="选择热搜" />
        <el-step title="加入话题" />
        <el-step title="启动采集" />
        <el-step title="查看分析" />
      </el-steps>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>微博热搜候选</span>
              <el-tag v-if="hotResponse" :type="hotResponse.success ? 'success' : 'warning'">
                {{ hotResponse.success ? '已获取' : '获取失败' }}
              </el-tag>
            </div>
          </template>

          <el-alert
            v-if="hotResponse && !hotResponse.success"
            :title="hotResponse.message || '微博热搜暂不可用'"
            type="warning"
            show-icon
            :closable="false"
            class="mb-16"
          />

          <el-empty v-if="!hotLoading && hotTopics.length === 0" description="暂无热搜数据，请联系管理员检查 Cookie 池" />

          <div v-else class="hot-list" v-loading="hotLoading">
            <div v-for="topic in hotTopics" :key="topic.keyword" class="hot-card">
              <div class="rank">#{{ topic.rank }}</div>
              <div class="hot-main">
                <div class="hot-title">{{ topic.title }}</div>
                <div class="hot-meta">
                  <span>{{ topic.heat || '热度未知' }}</span>
                  <span>{{ topic.source || 'weibo' }}</span>
                </div>
              </div>
              <div class="hot-actions">
                <el-button size="small" @click="openTopic(topic)">
                  <el-icon><Link /></el-icon>
                  微博
                </el-button>
                <el-button size="small" type="primary" @click="addTopic(topic)" :loading="actionLoading === topic.keyword">
                  加入话题
                </el-button>
                <el-button size="small" type="success" @click="addAndCrawl(topic)" :loading="actionLoading === topic.keyword">
                  加入并采集
                </el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card class="quick-card">
          <template #header>
            <span>快捷入口</span>
          </template>
          <div class="quick-links">
            <el-button @click="router.push('/topics')">管理话题池</el-button>
            <el-button @click="router.push('/tasks')">查看采集任务</el-button>
            <el-button @click="router.push('/analysis')">进入舆情分析</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTask, createTopic, getTopics, getWeiboHotTopics } from '../api'

const router = useRouter()
const hotLoading = ref(false)
const actionLoading = ref('')
const hotTopics = ref([])
const hotResponse = ref(null)
const existingTopics = ref([])

const loadExistingTopics = async () => {
  try {
    existingTopics.value = await getTopics() || []
  } catch (error) {
    existingTopics.value = []
  }
}

const loadHotTopics = async () => {
  hotLoading.value = true
  try {
    const res = await getWeiboHotTopics()
    hotResponse.value = res
    hotTopics.value = res.topics || []
    if (!res.success) {
      ElMessage.warning(res.message || '微博热搜获取失败')
    }
  } catch (error) {
    hotTopics.value = []
    hotResponse.value = { success: false, message: '微博热搜获取失败' }
  } finally {
    hotLoading.value = false
  }
}

const findExistingTopic = (topic) => {
  return existingTopics.value.find(item => item.topicName === topic.title || item.keyword === topic.keyword)
}

const addTopic = async (topic) => {
  actionLoading.value = topic.keyword
  try {
    await loadExistingTopics()
    const existed = findExistingTopic(topic)
    if (existed) {
      ElMessage.info('该话题已在话题池中')
      return existed
    }

    const created = await createTopic({
      topicName: topic.title,
      topicUrl: topic.url,
      keyword: topic.keyword
    })
    existingTopics.value.unshift(created)
    ElMessage.success('已加入话题池')
    return created
  } catch (error) {
    ElMessage.error('加入话题失败')
    return null
  } finally {
    actionLoading.value = ''
  }
}

const addAndCrawl = async (topic) => {
  actionLoading.value = topic.keyword
  try {
    const savedTopic = await addTopic(topic)
    if (!savedTopic) return
    await createTask({ topicId: savedTopic.id })
    ElMessage.success('已创建采集任务')
    router.push({ path: '/tasks', query: { topicId: savedTopic.id } })
  } catch (error) {
    ElMessage.error('创建采集任务失败')
  } finally {
    actionLoading.value = ''
  }
}

const openTopic = (topic) => {
  if (topic.url) {
    window.open(topic.url, '_blank')
  }
}

onMounted(async () => {
  await loadExistingTopics()
  loadHotTopics()
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-panel {
  min-height: 170px;
  padding: 28px;
  border-radius: 8px;
  background: linear-gradient(135deg, #ffffff 0%, #eef6ff 55%, #fff3f3 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 1px solid #e6edf5;
}

.eyebrow {
  margin: 0 0 8px;
  color: #409eff;
  font-weight: 600;
}

h1 {
  margin: 0;
  font-size: 30px;
  color: #1f2d3d;
}

.hero-desc {
  margin: 12px 0 0;
  color: #606266;
}

.hero-actions {
  display: flex;
  gap: 12px;
}

.workflow-card,
.quick-card {
  margin-top: 20px;
}

.card-header,
.hot-card,
.hot-actions,
.hot-meta,
.quick-links {
  display: flex;
  align-items: center;
}

.card-header {
  justify-content: space-between;
}

.mb-16 {
  margin-bottom: 16px;
}

.hot-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}

.hot-card {
  gap: 14px;
  padding: 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
}

.rank {
  width: 46px;
  color: #f56c6c;
  font-weight: 700;
}

.hot-main {
  flex: 1;
  min-width: 0;
}

.hot-title {
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hot-meta {
  gap: 12px;
  margin-top: 6px;
  color: #909399;
  font-size: 13px;
}

.hot-actions {
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.tip {
  margin-top: 0;
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}

.quick-links {
  flex-direction: column;
  gap: 10px;
  align-items: stretch;
}

.quick-links .el-button {
  margin-left: 0;
}

@media (max-width: 900px) {
  .hero-panel {
    flex-direction: column;
    align-items: flex-start;
    gap: 20px;
  }

  .hot-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .hot-actions {
    justify-content: flex-start;
  }
}
</style>
