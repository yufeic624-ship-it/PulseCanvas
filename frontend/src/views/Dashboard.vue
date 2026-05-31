<template>
  <div class="dashboard">
    <section class="hero-panel">
      <div>
        <p class="eyebrow">Step 01 / Topic Discovery</p>
        <h1>选择一个值得追踪的热点</h1>
        <p class="hero-desc">从微博热搜选择话题，或手动添加一个需要持续观察的舆情对象。</p>
      </div>
      <div class="hero-actions">
        <el-button type="primary" @click="loadHotTopics" :loading="hotLoading">
          <el-icon><Refresh /></el-icon>
          刷新热搜
        </el-button>
        <el-button @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          手动添加话题
        </el-button>
      </div>
    </section>

    <el-card class="hot-section">
      <template #header>
        <div class="card-header">
          <div>
            <span>微博热搜候选</span>
            <p>选择一个话题，把它放入 PulseCanvas 的后续采集链路。</p>
          </div>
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
          <div class="rank">
            <span>#{{ topic.rank }}</span>
          </div>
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

    <el-dialog v-model="dialogVisible" title="手动添加话题" width="500px">
      <el-form :model="topicForm" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="话题名称" prop="topicName">
          <el-input v-model="topicForm.topicName" placeholder="请输入话题名称" />
        </el-form-item>
        <el-form-item label="关键词" prop="keyword">
          <el-input v-model="topicForm.keyword" placeholder="多个关键词用逗号分隔" />
        </el-form-item>
        <el-collapse>
          <el-collapse-item title="高级选项：微博链接（可选）" name="url">
            <el-form-item label="话题URL" prop="topicUrl">
              <el-input v-model="topicForm.topicUrl" placeholder="可粘贴微博话题或搜索链接" />
            </el-form-item>
          </el-collapse-item>
        </el-collapse>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleManualSubmit" :loading="submitting">
          添加到话题池
        </el-button>
      </template>
    </el-dialog>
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
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const topicForm = ref({
  topicName: '',
  topicUrl: '',
  keyword: ''
})

const rules = {
  topicName: [
    { required: true, message: '请输入话题名称', trigger: 'blur' }
  ]
}

const showCreateDialog = () => {
  topicForm.value = {
    topicName: '',
    topicUrl: '',
    keyword: ''
  }
  dialogVisible.value = true
}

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

const handleManualSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const created = await createTopic(topicForm.value)
      existingTopics.value.unshift(created)
      ElMessage.success('已加入话题池')
      dialogVisible.value = false
    } catch (error) {
      ElMessage.error('创建失败')
    } finally {
      submitting.value = false
    }
  })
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
  min-height: calc(100vh - 112px);
}

.hero-panel {
  min-height: 210px;
  padding: 32px;
  border-radius: 24px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 1px solid rgba(17, 24, 39, 0.1);
  box-shadow: 8px 10px 0 rgba(24, 160, 251, 0.09);
  position: relative;
  overflow: hidden;
}

.hero-panel::after {
  content: "";
  position: absolute;
  right: 32px;
  bottom: 22px;
  width: 220px;
  height: 74px;
  border-bottom: 6px solid rgba(162, 89, 255, 0.34);
  border-right: 6px solid rgba(255, 176, 32, 0.34);
  border-radius: 55% 42% 45% 55%;
  transform: rotate(-8deg);
  pointer-events: none;
}

.eyebrow {
  margin: 0 0 8px;
  color: #409eff;
  font-weight: 600;
}

h1 {
  margin: 0;
  max-width: 720px;
  font-size: clamp(34px, 5vw, 58px);
  line-height: 1.06;
  color: #111827;
}

.hero-desc {
  margin: 12px 0 0;
  color: #606266;
}

.hero-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.card-header,
.hot-card,
.hot-actions,
.hot-meta {
  display: flex;
  align-items: center;
}

.card-header {
  justify-content: space-between;
  gap: 16px;
}

.card-header p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 13px;
}

.mb-16 {
  margin-bottom: 16px;
}

.hot-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 120px;
}

.hot-card {
  gap: 18px;
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 20px;
  background: #fff;
  box-shadow: 3px 4px 0 rgba(17, 24, 39, 0.04);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.hot-card:hover {
  transform: translateY(-2px);
  box-shadow: 6px 8px 0 rgba(24, 160, 251, 0.08);
}

.rank {
  flex: 0 0 auto;
}

.rank span {
  display: grid;
  place-items: center;
  width: 54px;
  height: 54px;
  border: 2px solid rgba(242, 78, 30, 0.22);
  border-radius: 50%;
  background: rgba(242, 78, 30, 0.08);
  color: #f24e1e;
  font-weight: 900;
  transform: rotate(-4deg);
}

.hot-main {
  flex: 1;
  min-width: 0;
}

.hot-title {
  color: #111827;
  font-size: 18px;
  font-weight: 800;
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
