<template>
  <div class="topic-manage">
    <section class="topic-hero">
      <div>
        <p class="eyebrow">Step 02 / Topic Pool</p>
        <h2>确认待采集话题</h2>
        <p>把热搜或手动话题沉淀为可追踪对象，然后批量或单个启动采集。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="router.push('/dashboard')">
          <el-icon><Back /></el-icon>
          返回选题
        </el-button>
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          手动加入话题
        </el-button>
        <el-button type="success" @click="router.push('/tasks')">
          <el-icon><Right /></el-icon>
          进入采集
        </el-button>
      </div>
    </section>

    <div class="topic-stats">
      <div>
        <strong>{{ topics.length }}</strong>
        <span>已加入话题</span>
      </div>
      <div>
        <strong>{{ selectedTopics.length }}</strong>
        <span>当前选择</span>
      </div>
      <div>
        <strong>{{ isAdmin ? '全局' : '个人' }}</strong>
        <span>数据范围</span>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>已加入话题</span>
          <el-button @click="router.push('/dashboard')">
            <el-icon><Monitor /></el-icon>
            从热搜选择
          </el-button>
        </div>
      </template>

      <div class="batch-bar">
        <span>已选择 {{ selectedTopics.length }} 个话题</span>
        <div class="batch-actions">
          <el-button
            type="primary"
            :disabled="selectedTopics.length === 0"
            :loading="batchTaskLoading"
            @click="handleBatchCreateTasks"
          >
            批量开始采集
          </el-button>
          <el-button
            type="danger"
            :disabled="selectedTopics.length === 0"
            @click="handleBatchDelete"
          >
            批量删除
          </el-button>
        </div>
      </div>

      <el-table :data="topics" v-loading="loading" border stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="topicName" label="话题名称" min-width="200" />
        <el-table-column prop="keyword" label="关键词" min-width="150" />
        <el-table-column v-if="isAdmin" label="所属账号" width="160">
          <template #default="{ row }">
            {{ row.creatorUsername }}
            <el-tag size="small" :type="row.creatorRole === 'ADMIN' ? 'danger' : 'success'">
              {{ row.creatorRole }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="360" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="goToTasks(row.id)">
              查看任务
            </el-button>
            <el-button type="success" size="small" @click="createTaskForTopic(row)" :loading="taskLoading === row.id">
              开始采集
            </el-button>
            <el-button type="info" size="small" @click="goToAnalysis(row.id)">
              分析
            </el-button>
            <el-button type="warning" size="small" @click="goToSummary(row.id)">
              总结
            </el-button>
            <el-tooltip
              :content="row.topicUrl ? '在新窗口打开微博话题原页面' : '该话题没有微博原页面链接'"
              placement="top"
            >
              <el-button size="small" :disabled="!row.topicUrl" @click="openWeibo(row)">
                打开微博话题
              </el-button>
            </el-tooltip>
            <el-button type="danger" size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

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
import { ref, reactive, onMounted } from 'vue'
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
const selectedTopics = ref([])
const isAdmin = localStorage.getItem('role') === 'ADMIN'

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

const handleSelectionChange = (selection) => {
  selectedTopics.value = selection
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
    selectedTopics.value = []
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
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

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

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.topic-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.topic-stats div {
  padding: 18px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 18px;
  background: #fff;
  box-shadow: 4px 5px 0 rgba(17, 24, 39, 0.05);
}

.topic-stats strong,
.topic-stats span {
  display: block;
}

.topic-stats strong {
  font-size: 28px;
  color: #111827;
}

.topic-stats span {
  margin-top: 4px;
  color: #6b7280;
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

@media (max-width: 900px) {
  .topic-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .topic-stats {
    grid-template-columns: 1fr;
  }
}
</style>
