<template>
  <div class="task-manage">
    <section class="task-hero">
      <div>
        <p class="eyebrow">Step 03 / Collection Board</p>
        <h2>采集进度看板</h2>
        <p>查看任务状态、实时进度和异常信息。采集完成后进入舆情分析画布。</p>
        <div class="compact-stats">
          <span v-for="item in boardStats" :key="item.label" :class="item.tone">
            <strong>{{ item.value }}</strong>
            {{ item.label }}
          </span>
        </div>
      </div>
    </section>

    <section class="task-pool" v-loading="loading">
      <div class="pool-toolbar">
        <div>
          <span>Collection Pool Canvas</span>
          <strong>每个采集任务都是一块可追踪浮板</strong>
        </div>
        <div class="pool-actions">
          <el-select v-model="filterTopicId" placeholder="全部话题" clearable @change="loadTasks">
            <el-option label="全部" :value="null" />
            <el-option
              v-for="topic in topics"
              :key="topic.id"
              :label="topic.topicName"
              :value="topic.id"
            />
          </el-select>
          <el-button type="primary" @click="showCreateDialog">
            <el-icon><Plus /></el-icon>
            创建任务
          </el-button>
        </div>
      </div>

      <div class="batch-bar">
        <span>已选择 {{ selectedTasks.length }} 个任务</span>
        <div class="batch-actions">
          <el-button
            type="warning"
            :disabled="!hasSelectedActiveTasks"
            @click="handleBatchStop"
          >
            批量停止
          </el-button>
          <el-button
            type="danger"
            :disabled="selectedTasks.length === 0"
            @click="handleBatchDelete"
          >
            批量删除
          </el-button>
        </div>
      </div>

      <el-empty v-if="!loading && tasks.length === 0" description="暂无采集任务" />

      <div v-else class="task-pool-canvas">
        <article
          v-for="task in tasks"
          :key="task.id"
          class="task-float-card"
          :class="{ expanded: expandedTaskId === task.id, selected: isTaskSelected(task) }"
          @click="toggleExpand(task)"
        >
          <el-checkbox
            class="task-check"
            :model-value="isTaskSelected(task)"
            @click.stop
            @change="checked => toggleTaskSelection(task, checked)"
          />

          <div class="task-card-head">
            <span class="task-id">Task #{{ task.id }}</span>
            <button
              type="button"
              class="status-pill"
              :class="getStatusClass(task.status)"
              @click.stop="toggleExpand(task)"
            >
              {{ getStatusText(task.status) }}
            </button>
          </div>

          <div class="task-card-main">
            <h3>{{ task.topicName || '未命名话题' }}</h3>
            <div class="task-progress">
              <el-progress
                :percentage="normalizeProgress(task.progressPercent, task.status)"
                :status="getProgressStatus(task.status)"
                :stroke-width="10"
              />
              <div class="progress-meta">
                <span>已解析 {{ task.crawledCount || 0 }} 条</span>
                <span>{{ task.progressMessage || '等待进度更新' }}</span>
              </div>
            </div>
          </div>

          <div class="task-detail" v-if="expandedTaskId === task.id">
            <dl>
              <div v-if="isAdmin">
                <dt>所属账号</dt>
                <dd>
                  {{ task.creatorUsername || '未知' }}
                  <el-tag size="small" :type="task.creatorRole === 'ADMIN' ? 'danger' : 'success'">
                    {{ task.creatorRole }}
                  </el-tag>
                </dd>
              </div>
              <div>
                <dt>开始时间</dt>
                <dd>{{ task.startTime || '暂无' }}</dd>
              </div>
              <div>
                <dt>结束时间</dt>
                <dd>{{ task.endTime || '暂无' }}</dd>
              </div>
              <div v-if="task.errorMsg">
                <dt>失败原因</dt>
                <dd>{{ task.errorMsg }}</dd>
              </div>
            </dl>
            <div class="task-card-actions">
              <el-button
                v-if="['pending', 'running', 'stopping'].includes(task.status)"
                type="danger"
                size="small"
                plain
                @click.stop="handleStop(task)"
              >
                停止
              </el-button>
              <el-button
                v-if="task.status === 'failed'"
                type="warning"
                size="small"
                @click.stop="handleRetry(task)"
              >
                重试
              </el-button>
              <el-button
                type="danger"
                size="small"
                @click.stop="handleDelete(task)"
              >
                删除
              </el-button>
            </div>
          </div>
        </article>
      </div>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadTasks"
        @current-change="loadTasks"
        style="margin-top: 20px; justify-content: flex-end"
      />
    </section>

    <!-- 创建任务对话框 -->
    <el-dialog v-model="dialogVisible" title="创建任务" width="400px">
      <el-form :model="taskForm" ref="formRef">
        <el-form-item label="选择话题">
          <el-select v-model="taskForm.topicId" placeholder="请选择话题" style="width: 100%">
            <el-option
              v-for="topic in topics"
              :key="topic.id"
              :label="topic.topicName"
              :value="topic.id"
            />
          </el-select>
        </el-form-item>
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
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTopics, getTasks, createTask, retryTask, stopTask, deleteTask } from '../api'

const route = useRoute()
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const topics = ref([])
const tasks = ref([])
const filterTopicId = ref(null)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const isAdmin = localStorage.getItem('role') === 'ADMIN'
const selectedTaskIds = ref([])
const expandedTaskId = ref(null)
let refreshTimer = null

const selectedTasks = computed(() => {
  return tasks.value.filter(task => selectedTaskIds.value.includes(task.id))
})

const boardStats = computed(() => {
  const count = (statusList) => tasks.value.filter(task => statusList.includes(task.status)).length
  return [
    { label: '全部任务', value: tasks.value.length, tone: 'blue' },
    { label: '运行中', value: count(['pending', 'running', 'stopping']), tone: 'green' },
    { label: '已完成', value: count(['completed']), tone: 'purple' },
    { label: '异常/停止', value: count(['failed', 'stopped']), tone: 'orange' }
  ]
})

const taskForm = reactive({
  topicId: null
})

// 加载话题列表
const loadTopics = async () => {
  try {
    const res = await getTopics()
    topics.value = res || []
  } catch (error) {
    ElMessage.error('加载话题列表失败')
  }
}

// 加载任务列表
const loadTasks = async (silent = false) => {
  if (!silent) {
    loading.value = true
  }
  try {
    const params = {
      page: currentPage.value,
      size: pageSize.value
    }
    if (filterTopicId.value) {
      params.topicId = filterTopicId.value
    }
    const res = await getTasks(params)
    tasks.value = res.records || []
    total.value = res.total || 0
    const visibleIds = new Set(tasks.value.map(task => task.id))
    selectedTaskIds.value = selectedTaskIds.value.filter(id => visibleIds.has(id))
    setupAutoRefresh()
  } catch (error) {
    if (!silent) {
      ElMessage.error('加载任务列表失败')
    }
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

const setupAutoRefresh = () => {
  const hasActiveTask = tasks.value.some(task => ['pending', 'running', 'stopping'].includes(task.status))
  if (hasActiveTask && !refreshTimer) {
    refreshTimer = window.setInterval(() => loadTasks(true), 3000)
  }
  if (!hasActiveTask && refreshTimer) {
    window.clearInterval(refreshTimer)
    refreshTimer = null
  }
}

const hasSelectedActiveTasks = computed(() => {
  return selectedTasks.value.some(task => ['pending', 'running', 'stopping'].includes(task.status))
})

const isTaskSelected = (task) => selectedTaskIds.value.includes(task.id)

const toggleTaskSelection = (task, checked) => {
  if (checked) {
    selectedTaskIds.value = Array.from(new Set([...selectedTaskIds.value, task.id]))
    return
  }
  selectedTaskIds.value = selectedTaskIds.value.filter(id => id !== task.id)
}

const toggleExpand = (task) => {
  expandedTaskId.value = expandedTaskId.value === task.id ? null : task.id
}

// 显示创建对话框
const showCreateDialog = () => {
  dialogVisible.value = true
  taskForm.topicId = null
}

// 提交创建任务
const handleSubmit = async () => {
  if (!taskForm.topicId) {
    ElMessage.warning('请选择话题')
    return
  }
  
  submitting.value = true
  try {
    await createTask(taskForm)
    ElMessage.success('创建成功')
    dialogVisible.value = false
    loadTasks()
  } catch (error) {
    ElMessage.error('创建失败')
  } finally {
    submitting.value = false
  }
}

// 重试任务
const handleRetry = async (row) => {
  try {
    await retryTask(row.id)
    ElMessage.success('重试成功')
    loadTasks()
  } catch (error) {
    ElMessage.error('重试失败')
  }
}

const handleStop = async (row) => {
  try {
    await ElMessageBox.confirm(`确定停止任务 ${row.id} 吗？`, '停止任务', {
      confirmButtonText: '停止',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await stopTask(row.id)
    ElMessage.success('已发送停止指令')
    loadTasks()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('停止失败')
    }
  }
}

const handleBatchStop = async () => {
  const activeTasks = selectedTasks.value.filter(task => ['pending', 'running', 'stopping'].includes(task.status))
  if (activeTasks.length === 0) {
    ElMessage.warning('请选择正在运行或等待中的任务')
    return
  }
  try {
    await ElMessageBox.confirm(`确定停止选中的 ${activeTasks.length} 个任务吗？`, '批量停止', {
      confirmButtonText: '停止',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await Promise.all(activeTasks.map(task => stopTask(task.id)))
    ElMessage.success('已发送批量停止指令')
    loadTasks()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('批量停止失败')
    }
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除任务 ${row.id} 吗？`, '删除任务', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteTask(row.id)
    ElMessage.success('删除成功')
    loadTasks()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleBatchDelete = async () => {
  if (selectedTasks.value.length === 0) {
    ElMessage.warning('请先选择任务')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedTasks.value.length} 个任务吗？`, '批量删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await Promise.all(selectedTasks.value.map(task => deleteTask(task.id)))
    ElMessage.success('批量删除成功')
    selectedTaskIds.value = []
    loadTasks()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('批量删除失败')
    }
  }
}

const normalizeProgress = (progress, status) => {
  if (status === 'completed' || status === 'failed') {
    return 100
  }
  const value = Number(progress || 0)
  return Math.max(0, Math.min(99, value))
}

const getProgressStatus = (status) => {
  if (status === 'completed') {
    return 'success'
  }
  if (status === 'failed') {
    return 'exception'
  }
  if (status === 'stopped') {
    return 'warning'
  }
  return ''
}

// 获取状态类型
const getStatusType = (status) => {
  const map = {
    pending: 'warning',
    running: 'primary',
    stopping: 'warning',
    stopped: 'info',
    completed: 'success',
    failed: 'danger'
  }
  return map[status] || 'info'
}

const getStatusClass = (status) => {
  if (status === 'completed') return 'success'
  if (status === 'failed') return 'failed'
  if (['pending', 'running', 'stopping'].includes(status)) return 'running'
  return 'stopped'
}

// 获取状态文本
const getStatusText = (status) => {
  const map = {
    pending: '进行中',
    running: '运行中',
    stopping: '停止中',
    stopped: '已停止',
    completed: '成功',
    failed: '失败'
  }
  return map[status] || status
}

onMounted(() => {
  loadTopics()
  
  // 如果URL中有topicId参数，自动筛选
  if (route.query.topicId) {
    filterTopicId.value = parseInt(route.query.topicId)
  }
  
  loadTasks()
})

onUnmounted(() => {
  if (refreshTimer) {
    window.clearInterval(refreshTimer)
  }
})
</script>

<style scoped>
.task-hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
  margin-bottom: 20px;
  padding: 30px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 8px 10px 0 rgba(162, 89, 255, 0.09);
}

.eyebrow {
  margin: 0 0 6px;
  color: #a259ff;
  font-weight: 800;
}

.task-hero h2 {
  margin: 0;
  font-size: clamp(30px, 4vw, 48px);
  color: #111827;
}

.task-hero p:last-child {
  margin: 8px 0 0;
  color: #6b7280;
}

.compact-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.compact-stats span {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 10px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 999px;
  background: #f8fbff;
  color: #6b7280;
  font-size: 13px;
  font-weight: 800;
}

.compact-stats strong {
  color: #111827;
  font-size: 17px;
}

.compact-stats .blue {
  border-color: rgba(24, 160, 251, 0.34);
}

.compact-stats .green {
  border-color: rgba(27, 196, 125, 0.34);
}

.compact-stats .purple {
  border-color: rgba(162, 89, 255, 0.34);
}

.compact-stats .orange {
  border-color: rgba(255, 176, 32, 0.4);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10px;
}

.task-pool {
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
  margin-bottom: 16px;
}

.pool-toolbar span,
.pool-toolbar strong {
  display: block;
}

.pool-toolbar span {
  color: #18a0fb;
  font-size: 12px;
  font-weight: 900;
}

.pool-toolbar strong {
  margin-top: 4px;
  color: #111827;
  font-size: 20px;
}

.pool-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10px;
}

.pool-actions .el-select {
  width: 220px;
}

.batch-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 14px;
  padding: 10px 12px;
  border: 1px dashed rgba(17, 24, 39, 0.16);
  border-radius: 14px;
  background: #f8fbff;
  color: #606266;
}

.batch-actions {
  display: flex;
  gap: 8px;
}

.progress-cell {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.progress-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  color: #606266;
  font-size: 12px;
  line-height: 1.4;
}

.task-pool-canvas {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 18px;
  align-items: start;
}

.task-float-card {
  position: relative;
  min-height: 210px;
  padding: 48px 18px 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  cursor: pointer;
  box-shadow: 5px 7px 0 rgba(17, 24, 39, 0.05);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.task-float-card:hover,
.task-float-card.expanded {
  border-color: rgba(24, 160, 251, 0.38);
  box-shadow: 8px 10px 0 rgba(24, 160, 251, 0.1);
  transform: translateY(-3px);
}

.task-float-card.selected {
  border-color: rgba(27, 196, 125, 0.48);
}

.task-check {
  position: absolute;
  top: 15px;
  left: 16px;
}

.task-card-head {
  position: absolute;
  top: 12px;
  right: 14px;
  left: 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.task-id {
  color: #18a0fb;
  font-size: 13px;
  font-weight: 900;
}

.status-pill {
  flex: 0 0 auto;
  min-width: 74px;
  padding: 5px 10px;
  border-radius: 999px;
  background: #fff;
  font-size: 12px;
  font-weight: 900;
  cursor: pointer;
}

.status-pill.success {
  border: 1px solid #1bc47d;
  color: #128a5a;
}

.status-pill.failed {
  border: 1px solid #f24e1e;
  color: #c93612;
}

.status-pill.running {
  border: 1px solid #18a0fb;
  color: #0b75bf;
}

.status-pill.stopped {
  border: 1px solid #a3aab8;
  color: #606266;
}

.task-card-main h3 {
  margin: 10px 0 18px;
  color: #111827;
  font-size: 22px;
  line-height: 1.25;
}

.task-progress {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.task-detail {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed rgba(17, 24, 39, 0.16);
}

.task-detail dl,
.task-detail dd {
  margin: 0;
}

.task-detail dl {
  display: grid;
  gap: 10px;
}

.task-detail dt {
  color: #9ca3af;
  font-size: 12px;
  font-weight: 900;
}

.task-detail dd {
  margin-top: 3px;
  color: #374151;
}

.task-card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

@media (max-width: 760px) {
  .task-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .pool-toolbar,
  .batch-bar {
    align-items: flex-start;
    flex-direction: column;
  }

  .pool-actions {
    justify-content: flex-start;
    width: 100%;
  }

  .pool-actions .el-select {
    width: 100%;
  }
}
</style>
