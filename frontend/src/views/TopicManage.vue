<template>
  <div class="topic-manage">
    <section class="topic-hero">
      <div>
        <p class="eyebrow">Step 02 / Topic Pool</p>
        <h2>确认待采集话题</h2>
        <p>把热搜或手动话题沉淀为可追踪对象，然后批量或单个启动采集。</p>
        <div class="hero-stats">
          <span><strong>{{ topics.length }}</strong> 已加入</span>
          <span><strong>{{ selectedTopics.length }}</strong> 已选择</span>
          <span><strong>{{ isAdmin ? '全局' : '个人' }}</strong> 数据范围</span>
        </div>
      </div>
      <div class="hero-actions">
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          手动加入话题
        </el-button>
      </div>
    </section>

    <section class="topic-pool" v-loading="loading">
      <div class="pool-toolbar">
        <div>
          <span>Topic Pool Canvas</span>
          <strong>一个话题，一块可追踪浮板</strong>
        </div>
        <el-button text type="primary" @click="router.push('/dashboard')">
          从热搜选择
        </el-button>
      </div>

      <el-empty v-if="!loading && topics.length === 0" description="暂无话题，请先从热搜选择或手动加入" />

      <div v-else class="pool-canvas">
        <article
          v-for="topic in topics"
          :key="topic.id"
          class="topic-float-card"
          :class="{ expanded: expandedTopicId === topic.id, selected: isTopicSelected(topic) }"
          @click="toggleExpand(topic)"
        >
          <el-checkbox
            class="topic-check"
            :model-value="isTopicSelected(topic)"
            @click.stop
            @change="checked => toggleTopicSelection(topic, checked)"
          />
          <button class="topic-remove" type="button" @click.stop="handleDelete(topic)" aria-label="删除话题">
            ×
          </button>

          <div class="topic-card-main">
            <span class="topic-id">#{{ topic.id }}</span>
            <h3>{{ topic.topicName }}</h3>
            <p>{{ topic.keyword || '暂无关键词' }}</p>
          </div>

          <div class="topic-detail" v-if="expandedTopicId === topic.id">
            <dl>
              <div>
                <dt>创建时间</dt>
                <dd>{{ topic.createTime || '暂无' }}</dd>
              </div>
              <div v-if="isAdmin">
                <dt>所属账号</dt>
                <dd>
                  {{ topic.creatorUsername || '未知' }}
                  <el-tag size="small" :type="topic.creatorRole === 'ADMIN' ? 'danger' : 'success'">
                    {{ topic.creatorRole }}
                  </el-tag>
                </dd>
              </div>
              <div>
                <dt>微博链接</dt>
                <dd>
                  <el-button link type="primary" :disabled="!topic.topicUrl" @click.stop="openWeibo(topic)">
                    {{ topic.topicUrl ? '打开微博话题' : '暂无链接' }}
                  </el-button>
                </dd>
              </div>
            </dl>
            <div class="topic-card-actions">
              <el-button size="small" type="success" @click.stop="createTaskForTopic(topic)" :loading="taskLoading === topic.id">
                开始采集
              </el-button>
              <el-button size="small" @click.stop="goToTasks(topic.id)">
                查看任务
              </el-button>
              <el-button size="small" type="info" @click.stop="goToAnalysis(topic.id)">
                分析
              </el-button>
              <el-button size="small" type="warning" @click.stop="goToSummary(topic.id)">
                总结
              </el-button>
            </div>
          </div>
        </article>
      </div>

      <transition name="batch-float">
        <div v-if="selectedTopics.length > 0" class="floating-batch-bar">
          <span>已选 {{ selectedTopics.length }} 个话题</span>
          <div>
            <el-button
              type="primary"
              :loading="batchTaskLoading"
              @click="handleBatchCreateTasks"
            >
              批量采集
            </el-button>
            <el-button @click="selectedTopicIds = []">取消选择</el-button>
          </div>
        </div>
      </transition>
    </section>

    <!-- 新建话题对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="手动加入话题"
      width="500px"
    >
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
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTopics, createTopic, deleteTopic, createTask } from '../api'

const router = useRouter()
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const taskLoading = ref(null)
const batchTaskLoading = ref(false)
const formRef = ref(null)
const topics = ref([])
const selectedTopicIds = ref([])
const expandedTopicId = ref(null)
const isAdmin = localStorage.getItem('role') === 'ADMIN'

const selectedTopics = computed(() => {
  return topics.value.filter(topic => selectedTopicIds.value.includes(topic.id))
})

const topicForm = reactive({
  topicName: '',
  topicUrl: '',
  keyword: ''
})

const rules = {
  topicName: [
    { required: true, message: '请输入话题名称', trigger: 'blur' }
  ]
}

// 加载话题列表
const loadTopics = async () => {
  loading.value = true
  try {
    const res = await getTopics()
    topics.value = res || []
  } catch (error) {
    ElMessage.error('加载话题列表失败')
  } finally {
    loading.value = false
  }
}

// 显示新建对话框
const showCreateDialog = () => {
  dialogVisible.value = true
  topicForm.topicName = ''
  topicForm.topicUrl = ''
  topicForm.keyword = ''
}

// 提交新建话题
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        await createTopic(topicForm)
        ElMessage.success('创建成功')
        dialogVisible.value = false
        loadTopics()
      } catch (error) {
        ElMessage.error('创建失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

// 删除话题
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定要删除话题"${row.topicName}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deleteTopic(row.id)
      ElMessage.success('删除成功')
      loadTopics()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  })
}

const isTopicSelected = (topic) => selectedTopicIds.value.includes(topic.id)

const toggleTopicSelection = (topic, checked) => {
  if (checked) {
    selectedTopicIds.value = Array.from(new Set([...selectedTopicIds.value, topic.id]))
    return
  }
  selectedTopicIds.value = selectedTopicIds.value.filter(id => id !== topic.id)
}

const toggleExpand = (topic) => {
  expandedTopicId.value = expandedTopicId.value === topic.id ? null : topic.id
}

const handleBatchDelete = async () => {
  if (selectedTopics.value.length === 0) {
    ElMessage.warning('请先选择话题')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedTopics.value.length} 个话题吗？`, '批量删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await Promise.all(selectedTopics.value.map(topic => deleteTopic(topic.id)))
    ElMessage.success('批量删除成功')
    selectedTopicIds.value = []
    loadTopics()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('批量删除失败')
    }
  }
}

// 跳转到采集任务页
const goToTasks = (topicId) => {
  router.push({ path: '/tasks', query: { topicId } })
}

const goToAnalysis = (topicId) => {
  router.push({ path: '/analysis', query: { topicId } })
}

const goToSummary = (topicId) => {
  router.push({ path: '/summary', query: { topicId } })
}

const openWeibo = (row) => {
  if (row.topicUrl) {
    window.open(row.topicUrl, '_blank')
  }
}

const createTaskForTopic = async (row) => {
  taskLoading.value = row.id
  try {
    await createTask({ topicId: row.id })
    ElMessage.success('采集任务已创建')
    router.push({ path: '/tasks', query: { topicId: row.id } })
  } catch (error) {
    ElMessage.error('创建采集任务失败')
  } finally {
    taskLoading.value = null
  }
}

const handleBatchCreateTasks = async () => {
  if (selectedTopics.value.length === 0) {
    ElMessage.warning('请先选择话题')
    return
  }
  batchTaskLoading.value = true
  try {
    await Promise.all(selectedTopics.value.map(topic => createTask({ topicId: topic.id })))
    ElMessage.success(`已创建 ${selectedTopics.value.length} 个采集任务`)
    selectedTopicIds.value = []
    router.push('/tasks')
  } catch (error) {
    ElMessage.error('批量创建采集任务失败')
  } finally {
    batchTaskLoading.value = false
  }
}

onMounted(() => {
  loadTopics()
})
</script>

<style scoped>
.topic-hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  gap: 18px;
  padding: 30px;
  border-radius: 24px;
  background: #fff;
  border: 1px solid rgba(17, 24, 39, 0.1);
  box-shadow: 8px 10px 0 rgba(27, 196, 125, 0.09);
}

.eyebrow {
  margin: 0 0 6px;
  color: #409eff;
  font-weight: 600;
}

.topic-hero h2 {
  margin: 0;
  color: #111827;
  font-size: clamp(30px, 4vw, 48px);
}

.topic-hero p:last-child {
  margin-bottom: 0;
  color: #606266;
}

.hero-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.hero-stats span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 10px;
  border: 1px dashed rgba(17, 24, 39, 0.16);
  border-radius: 999px;
  background: #f8fbff;
  color: #6b7280;
  font-size: 13px;
}

.hero-stats strong {
  color: #111827;
  font-size: 16px;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.topic-pool {
  position: relative;
  min-height: 520px;
  overflow: hidden;
  padding: 22px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 28px;
  background:
    linear-gradient(rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(17, 24, 39, 0.045) 1px, transparent 1px),
    rgba(255, 255, 255, 0.92);
  background-size: 28px 28px;
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.05);
}

.pool-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.pool-toolbar span,
.pool-toolbar strong {
  display: block;
}

.pool-toolbar span {
  color: #1bc47d;
  font-size: 12px;
  font-weight: 900;
}

.pool-toolbar strong {
  margin-top: 4px;
  color: #111827;
  font-size: 20px;
}

.pool-canvas {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 18px;
  align-items: start;
}

.topic-float-card {
  position: relative;
  min-height: 170px;
  padding: 48px 18px 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  cursor: pointer;
  box-shadow: 5px 7px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.topic-float-card:hover,
.topic-float-card.expanded {
  border-color: rgba(27, 196, 125, 0.38);
  box-shadow: 8px 10px 0 rgba(27, 196, 125, 0.1);
  transform: translateY(-3px);
}

.topic-float-card.selected {
  border-color: rgba(24, 160, 251, 0.48);
}

.topic-check {
  position: absolute;
  top: 15px;
  left: 16px;
}

.topic-remove {
  position: absolute;
  top: 12px;
  right: 14px;
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border: 1px solid rgba(242, 78, 30, 0.22);
  border-radius: 50%;
  background: #fff;
  color: #f24e1e;
  cursor: pointer;
  font-size: 22px;
  line-height: 1;
}

.topic-id {
  color: #1bc47d;
  font-weight: 900;
}

.topic-card-main h3 {
  margin: 10px 0 0;
  color: #111827;
  font-size: 22px;
  line-height: 1.25;
}

.topic-card-main p {
  margin: 10px 0 0;
  color: #6b7280;
}

.topic-detail {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed rgba(17, 24, 39, 0.16);
}

.topic-detail dl,
.topic-detail dd {
  margin: 0;
}

.topic-detail dl {
  display: grid;
  gap: 10px;
}

.topic-detail dt {
  color: #9ca3af;
  font-size: 12px;
  font-weight: 900;
}

.topic-detail dd {
  margin-top: 3px;
  color: #374151;
}

.topic-card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.floating-batch-bar {
  position: sticky;
  right: 20px;
  bottom: 18px;
  left: 20px;
  z-index: 4;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
  margin: 24px auto 0;
  padding: 12px 14px;
  border: 1px solid rgba(17, 24, 39, 0.12);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 8px 10px 0 rgba(24, 160, 251, 0.1);
  backdrop-filter: blur(16px);
}

.floating-batch-bar span {
  color: #111827;
  font-weight: 900;
}

.batch-float-enter-active,
.batch-float-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.batch-float-enter-from,
.batch-float-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

@media (max-width: 900px) {
  .topic-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .pool-toolbar,
  .floating-batch-bar {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
