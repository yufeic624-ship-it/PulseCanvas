<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 class="login-title">微博舆情分析系统</h2>
      <el-segmented v-model="loginForm.role" :options="loginOptions" class="login-role" />
      <el-form :model="loginForm" :rules="rules" ref="formRef">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            prefix-icon="User"
            size="large"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            style="width: 100%"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: '',
  role: 'USER'
})

const loginOptions = [
  { label: '用户登录', value: 'USER' },
  { label: '管理员登录', value: 'ADMIN' }
]

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await login(loginForm)
        if (res.code !== 200 || !res.token) {
          throw new Error(res.message || '用户名或密码错误')
        }
        // 假设返回的数据中包含 token
        localStorage.setItem('token', res.token)
        localStorage.setItem('role', res.user.role)
        localStorage.setItem('username', res.user.username)
        ElMessage.success('登录成功')
        router.push(res.user.role === 'ADMIN' ? '/admin' : '/dashboard')
      } catch (error) {
        ElMessage.error('用户名或密码错误')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 400px;
  padding: 20px;
}

.login-title {
  text-align: center;
  margin-bottom: 18px;
  color: #333;
  font-size: 24px;
}

.login-role {
  width: 100%;
  margin-bottom: 20px;
}
</style>
