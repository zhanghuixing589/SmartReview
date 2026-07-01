<template>
  <LoginPage v-if="!isAuthed" @login-success="handleLoginSuccess" />

  <template v-else>
    <AdminPanel v-if="isAdmin" :user-info="userInfo" @logout="handleLogout" />
    <HomePage v-else :user-info="userInfo" @logout="handleLogout" />
  </template>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import LoginPage from './components/LoginPage.vue'
import HomePage from './components/HomePage.vue'
import AdminPanel from './components/AdminPanel.vue'
import { authApi, tokenStore } from './api'

const isAuthed = ref(false)
const userInfo = ref(null)

const isAdmin = computed(() => userInfo.value?.roleCode === 'admin')

onMounted(async () => {
  if (!tokenStore.get()) return

  try {
    await loadCurrentUser()
  } catch (error) {
    tokenStore.clear()
    isAuthed.value = false
    userInfo.value = null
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
</style>
