<template>
  <div class="admin-page">
    <section class="admin-hero">
      <div>
        <p class="eyebrow">System Settings</p>
        <h2>系统设置</h2>
        <p>维护账号和微博 Cookie 池。Cookie 由后端统一调度，供热搜与采集任务使用。</p>
      </div>
    </section>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="10">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>账号管理</span>
              <el-button type="primary" @click="userDialogVisible = true">
                <el-icon><Plus /></el-icon>
                新增账号
              </el-button>
            </div>
          </template>
          <el-table :data="users" v-loading="loadingUsers" border stripe>
            <el-table-column prop="username" label="账号" />
            <el-table-column prop="password" label="密码" />
            <el-table-column prop="role" label="身份" width="100">
              <template #default="{ row }">
                <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'success'">{{ row.role }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button link type="danger" :disabled="row.username === 'admin'" @click="removeUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="14">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>微博 Cookie 池</span>
              <el-button type="primary" @click="cookieDialogVisible = true">
                <el-icon><Plus /></el-icon>
                新增 Cookie
              </el-button>
            </div>
          </template>
          <el-alert
            title="Cookie 由后端统一调度，普通用户不需要在工作台输入。列表只展示脱敏摘要。"
            type="info"
            show-icon
            :closable="false"
            class="mb-16"
          />
          <el-table :data="cookies" v-loading="loadingCookies" border stripe>
            <el-table-column prop="name" label="名称" width="140" />
            <el-table-column prop="summary" label="摘要" min-width="180" />
            <el-table-column prop="enabled" label="启用" width="90">
              <template #default="{ row }">
                <el-switch v-model="row.enabled" @change="toggleCookie(row)" />
              </template>
            </el-table-column>
            <el-table-column prop="lastStatus" label="最近状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.lastStatus === 'success' ? 'success' : row.lastStatus === 'failed' ? 'danger' : 'info'">
                  {{ row.lastStatus || '未使用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="lastMessage" label="最近信息" min-width="180" show-overflow-tooltip />
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button link type="primary" @click="testCookie(row)" :loading="testingCookieId === row.id">测试</el-button>
                <el-button link type="danger" @click="removeCookie(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="userDialogVisible" title="新增账号" width="420px">
      <el-form :model="userForm" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="userForm.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="userForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="身份">
          <el-select v-model="userForm.role" style="width: 100%">
            <el-option label="普通用户" value="USER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUser">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="cookieDialogVisible" title="新增微博 Cookie" width="560px">
      <el-form :model="cookieForm" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="cookieForm.name" placeholder="例如：账号1" />
        </el-form-item>
        <el-form-item label="Cookie">
          <el-input v-model="cookieForm.cookieValue" type="textarea" :rows="6" placeholder="粘贴 cookie 后面的整行内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cookieDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCookie">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminUser,
  createWeiboCookie,
  deleteAdminUser,
  deleteWeiboCookie,
  getAdminUsers,
  getWeiboCookies,
  testWeiboCookie,
  updateWeiboCookieEnabled
} from '../api'

const users = ref([])
const cookies = ref([])
const loadingUsers = ref(false)
const loadingCookies = ref(false)
const testingCookieId = ref(null)
const userDialogVisible = ref(false)
const cookieDialogVisible = ref(false)

const userForm = reactive({
  username: '',
  password: '',
  role: 'USER'
})

const cookieForm = reactive({
  name: '',
  cookieValue: '',
  enabled: true
})

const loadUsers = async () => {
  loadingUsers.value = true
  try {
    users.value = await getAdminUsers() || []
  } finally {
    loadingUsers.value = false
  }
}

const loadCookies = async () => {
  loadingCookies.value = true
  try {
    cookies.value = await getWeiboCookies() || []
  } finally {
    loadingCookies.value = false
  }
}

const submitUser = async () => {
  if (!userForm.username || !userForm.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  await createAdminUser(userForm)
  ElMessage.success('账号已创建')
  userDialogVisible.value = false
  userForm.username = ''
  userForm.password = ''
  userForm.role = 'USER'
  loadUsers()
}

const submitCookie = async () => {
  if (!cookieForm.cookieValue.trim()) {
    ElMessage.warning('请粘贴 Cookie')
    return
  }
  await createWeiboCookie(cookieForm)
  ElMessage.success('Cookie 已加入池')
  cookieDialogVisible.value = false
  cookieForm.name = ''
  cookieForm.cookieValue = ''
  loadCookies()
}

const removeUser = (row) => {
  ElMessageBox.confirm(`确定删除账号 ${row.username} 吗？`, '提示').then(async () => {
    await deleteAdminUser(row.id)
    ElMessage.success('已删除')
    loadUsers()
  })
}

const removeCookie = (row) => {
  ElMessageBox.confirm(`确定删除 Cookie ${row.name || row.id} 吗？`, '提示').then(async () => {
    await deleteWeiboCookie(row.id)
    ElMessage.success('已删除')
    loadCookies()
  })
}

const toggleCookie = async (row) => {
  await updateWeiboCookieEnabled(row.id, row.enabled)
  ElMessage.success(row.enabled ? '已启用' : '已停用')
  loadCookies()
}

const testCookie = async (row) => {
  testingCookieId.value = row.id
  try {
    const res = await testWeiboCookie(row.id)
    if (res.success) {
      ElMessage.success(res.message || 'Cookie 可用')
    } else {
      ElMessage.warning(res.message || 'Cookie 不可用')
    }
    loadCookies()
  } finally {
    testingCookieId.value = null
  }
}

onMounted(() => {
  loadUsers()
  loadCookies()
})
</script>

<style scoped>
.admin-hero {
  margin-bottom: 20px;
  padding: 30px;
  border: 1px solid rgba(17, 24, 39, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 8px 10px 0 rgba(242, 78, 30, 0.08);
}

.eyebrow {
  margin: 0 0 6px;
  color: #f24e1e;
  font-weight: 800;
}

.admin-hero h2 {
  margin: 0;
  font-size: clamp(30px, 4vw, 48px);
  color: #111827;
}

.admin-hero p:last-child {
  margin: 8px 0 0;
  color: #6b7280;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.mb-16 {
  margin-bottom: 16px;
}
</style>
