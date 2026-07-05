<template>
  <div v-if="isCheckingAuth" class="auth-loading">
    <div class="auth-loading-panel">
      <strong>SmartReview</strong>
      <span>正在恢复登录状态...</span>
    </div>
  </div>

  <LoginPage v-else-if="!isAuthed" @login-success="handleLoginSuccess" />

  <template v-else>
    <AdminPanel v-if="isAdmin" :user-info="userInfo" @logout="handleLogout" />
    <UserLayout v-else :user-info="userInfo" @logout="handleLogout" />
  </template>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LoginPage from './components/LoginPage.vue'
import AdminPanel from './components/AdminPanel.vue'
import UserLayout from './layouts/UserLayout.vue'
import { authApi, tokenStore } from './api'

const isAuthed = ref(false)
const isCheckingAuth = ref(Boolean(tokenStore.get()))
const userInfo = ref(null)

const isAdmin = computed(() => userInfo.value?.roleCode === 'admin')

onMounted(async () => {
  if (!tokenStore.get()) {
    isCheckingAuth.value = false
    return
  }

  try {
    await loadCurrentUser()
  } catch (error) {
    tokenStore.clear()
    isAuthed.value = false
    userInfo.value = null
  } finally {
    isCheckingAuth.value = false
  }
})

async function handleLoginSuccess(loginUser) {
  try {
    await loadCurrentUser()
    ElMessage.success(`Welcome, ${userInfo.value.realName || userInfo.value.username}`)
  } catch (error) {
    if (loginUser?.username && loginUser?.roleCode) {
      userInfo.value = loginUser
      isAuthed.value = true
      ElMessage.success(`Welcome, ${loginUser.realName || loginUser.username}`)
      return
    }

    tokenStore.clear()
    isAuthed.value = false
    userInfo.value = null
    ElMessage.error('Failed to load current user, please log in again')
  }
}

async function loadCurrentUser() {
  const response = await authApi.getCurrentUser()
  if (response.code !== 200 || !response.data) {
    throw new Error(response.message || 'Failed to load current user')
  }
  userInfo.value = response.data
  isAuthed.value = true
}

function handleLogout() {
  tokenStore.clear()
  isAuthed.value = false
  isCheckingAuth.value = false
  userInfo.value = null
}
</script>

<style>
* {
  box-sizing: border-box;
}

body {
  margin: 0;
  min-width: 320px;
  min-height: 100dvh;
  color: #172033;
  background: #eef2f7;
  font-family: "Microsoft YaHei", "PingFang SC", Arial, sans-serif;
}

button,
input {
  font: inherit;
}

.auth-loading {
  display: grid;
  min-height: 100dvh;
  place-items: center;
  background: #eef2f7;
}

.auth-loading-panel {
  display: grid;
  gap: 10px;
  min-width: 240px;
  padding: 22px 26px;
  color: #172033;
  text-align: center;
  background: #fff;
  border: 1px solid #d8e0eb;
  border-radius: 8px;
  box-shadow: 0 12px 34px rgba(23, 32, 51, 0.08);
}

.auth-loading-panel strong {
  font-size: 20px;
}

.auth-loading-panel span {
  color: #66758a;
  font-size: 14px;
}
</style>
