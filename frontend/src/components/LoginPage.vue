<!-- LoginPage.vue -->
<template>
  <div class="login-page">
    <div class="login-panel">
      <h1 class="login-title">SmartReview</h1>
      <p class="login-subtitle">{{ isLogin ? '系统管理后台' : '创建新账号' }}</p>

      <!-- 登录表单 -->
      <el-form v-if="isLogin" :model="loginForm" label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="loginForm.username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
              v-model="loginForm.password"
              autocomplete="current-password"
              show-password
              type="password"
              @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button :loading="loading" type="primary" style="width: 100%" @click="handleLogin">
          登录
        </el-button>
        <div class="form-footer">
          <span>还没有账号？</span>
          <el-button link type="primary" @click="switchToRegister">立即注册</el-button>
        </div>
      </el-form>

      <!-- 注册表单 -->
      <el-form v-else :model="registerForm" label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="registerForm.username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
              v-model="registerForm.password"
              autocomplete="new-password"
              show-password
              type="password"
          />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input
              v-model="registerForm.confirmPassword"
              autocomplete="new-password"
              show-password
              type="password"
              @keyup.enter="handleRegister"
          />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="registerForm.realName" />
        </el-form-item>
        <el-button :loading="loading" type="primary" style="width: 100%" @click="handleRegister">
          注册
        </el-button>
        <div class="form-footer">
          <span>已有账号？</span>
          <el-button link type="primary" @click="switchToLogin">返回登录</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi, tokenStore } from '../api'

const emit = defineEmits(['login-success'])

const isLogin = ref(true)
const loading = ref(false)

const loginForm = reactive({
  username: 'admin',
  password: 'admin123'
})

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: ''
})

function switchToRegister() {
  isLogin.value = false
  // 清空登录表单
  loginForm.username = ''
  loginForm.password = ''
}

function switchToLogin() {
  isLogin.value = true
  // 清空注册表单
  registerForm.username = ''
  registerForm.password = ''
  registerForm.confirmPassword = ''
  registerForm.realName = ''
}

async function handleLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请填写用户名和密码')
    return
  }

  loading.value = true
  try {
    const response = await authApi.login(loginForm)
    if (response.code !== 200 || !response.data?.token) {
      throw new Error(response.message || '登录失败')
    }
    tokenStore.set(response.data.token)
    ElMessage.success('登录成功')
    emit('login-success', response.data)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '登录失败')
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  // 表单验证
  if (!registerForm.username || !registerForm.password || !registerForm.realName) {
    ElMessage.warning('请填写完整信息')
    return
  }
  if (registerForm.password !== registerForm.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  if (registerForm.password.length < 6) {
    ElMessage.warning('密码长度不能少于6位')
    return
  }

  loading.value = true
  try {
    // 调用注册API（需要后端支持）
    const response = await authApi.register({
      username: registerForm.username,
      password: registerForm.password,
      realName: registerForm.realName
    })
    if (response.code !== 200) {
      throw new Error(response.message || '注册失败')
    }
    ElMessage.success('注册成功，请登录')
    switchToLogin()
    // 自动填充用户名
    loginForm.username = registerForm.username
    loginForm.password = ''
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: grid;
  min-height: 100dvh;
  place-items: center;
  padding: 24px;
  background: linear-gradient(135deg, #f4f7fb 0%, #e6edf5 100%);
}

.login-panel {
  width: min(420px, 100%);
  padding: 28px;
  border: 1px solid #d8e0ec;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 18px 50px rgba(23, 32, 51, 0.12);
}

.login-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
}

.login-subtitle {
  margin: 0 0 24px;
  color: #667085;
  font-size: 14px;
}

.form-footer {
  display: flex;
  justify-content: center;
  gap: 4px;
  margin-top: 16px;
  font-size: 14px;
  color: #667085;
}
</style>
