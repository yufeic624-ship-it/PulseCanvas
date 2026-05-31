<template>
  <div class="task-manage">
    <section class="task-hero">
      <div>
        <p class="eyebrow">Step 03 / Collection Board</p>
        <h2>采集进度看板</h2>
        <p>查看任务状态、实时进度和异常信息。采集完成后进入舆情分析画布。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="router.push('/topics')">
          <el-icon><Back /></el-icon>
          返回话题池
        </el-button>
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          创建任务
        </el-button>
        <el-button type="success" @click="router.push('/analysis')">
          <el-icon><Right /></el-icon>
          进入分析
        </el-button>
      </div>
    </section>

    <div class="task-board">
      <div v-for="item in boardStats" :key="item.label" class="board-card" :class="item.tone">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <em>{{ item.desc }}</em>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>任务明细</span>
          <el-button type="primary" @click="showCreateDialog">
            <el-icon><Plus /></el-icon>
            创建任务
          </el-button>
        </div>
      </template>

      <!-- 筛选栏 -->
      <el-form :inline="true" class="filter-form">
        <el-form-item label="话题">
          <el-select v-model="filterTopicId" placeholder="全部话题" clearable @change="loadTasks">
            <el-option label="全部" :value="null" />
            <el-option
              v-for="topic in topics"
              :key="topic.id"
              :label="topic.topicName"
              :value="topic.id"
            />
          </el-select>
        </el-form-item>
      </el-form>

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

      <!-- 任务列表 -->
      <el-table :data="tasks" v-loading="loading" border stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="id" label="任务ID" width="100" />
        <el-table-column prop="topicName" label="所属话题" min-width="200" />
        <el-table-column v-if="isAdmin" label="所属账号" width="160">
          <template #default="{ row }">
            {{ row.creatorUsername }}
            <el-tag size="small" :type="row.creatorRole === 'ADMIN' ? 'danger' : 'success'">
              {{ row.creatorRole }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="采集进度" min-width="260">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress
                :percentage="normalizeProgress(row.progressPercent, row.status)"
                :status="getProgressStatus(row.status)"
                :stroke-width="10"
              />
              <div class="progress-meta">
                <span>已解析 {{ row.crawledCount || 0 }} 条</span>
                <span v-if="row.progressMessage">{{ row.progressMessage }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="180" />
        <el-table-column prop="endTime" label="结束时间" width="180" />
        <el-table-column prop="errorMsg" label="失败原因" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="['pending', 'running', 'stopping'].includes(row.status)"
              type="danger"
              size="small"
              plain
              @click="handleStop(row)"
            >
              停止
            </el-button>
            <el-button
              v-if="row.status === 'failed'"
              type="warning"
              size="small"
              @click="handleRetry(row)"
            >
              重试
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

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
    </el-card>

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
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTopics, getTasks, createTask, retryTask, stopTask, deleteTask } from '../api'

const route = useRoute()
const router = useRouter()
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
const selectedTasks = ref([])
let refreshTimer = null

const boardStats = computed(() => {
  const count = (statusList) => tasks.value.filter(task => statusList.includes(task.status)).length
  return [
    { label: '全部任务', value: tasks.value.length, desc: '当前筛选范围', tone: 'blue' },
    { label: '运行中', value: count(['pending', 'running', 'stopping']), desc: '自动轮询刷新', tone: 'green' },
    { label: '已完成', value: count(['completed']), desc: '可进入分析', tone: 'purple' },
    { label: '异常/停止', value: count(['failed', 'stopped']), desc: '可重试或删除', tone: 'orange' }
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

const handleSelectionChange = (selection) => {
  selectedTasks.value = selection
}

const hasSelectedActiveTasks = computed(() => {
  return selectedTasks.value.some(task => ['pending', 'running', 'stopping'].includes(task.status))
})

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
    selectedTasks.value = []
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

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10px;
}

.task-board {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.board-card {
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 18px;
  background: #fff;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.05);
}

.board-card span,
.board-card strong,
.board-card em {
  display: block;
}

.board-card span {
  color: #6b7280;
  font-weight: 700;
}

.board-card strong {
  margin-top: 8px;
  font-size: 34px;
}

.board-card em {
  margin-top: 4px;
  color: #6b7280;
  font-size: 13px;
  font-style: normal;
}

.board-card.blue {
  border-color: rgba(24, 160, 251, 0.32);
}

.board-card.green {
  border-color: rgba(27, 196, 125, 0.32);
}

.board-card.purple {
  border-color: rgba(162, 89, 255, 0.32);
}

.board-card.orange {
  border-color: rgba(255, 176, 32, 0.38);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.filter-form {
  margin-bottom: 20px;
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

@media (max-width: 1100px) {
  .task-board {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .task-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .task-board {
    grid-template-columns: 1fr;
  }
}
</style>
