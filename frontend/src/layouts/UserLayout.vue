<template>
  <div class="app-frame">
    <header class="topbar">
      <div class="brand-block">
        <span class="brand-mark" aria-hidden="true">图审</span>
        <strong>图纸快查与文档智能审核系统</strong>
      </div>
      <div class="topbar-actions">
        <el-button :icon="User" link>{{ userInfo?.realName || userInfo?.username }}</el-button>
        <el-tag v-if="userInfo?.roleName" effect="plain" size="small">{{ userInfo.roleName }}</el-tag>
        <el-button :icon="Refresh" link @click="goHome">返回首页</el-button>
        <el-button :icon="CircleClose" link @click="$emit('logout')">退出登录</el-button>
      </div>
    </header>

    <div class="main-frame">
      <aside class="sidebar">
        <el-input v-model="menuKeyword" :prefix-icon="Search" clearable placeholder="搜索菜单" class="menu-search" />
        <el-menu :default-active="activePath" router class="side-menu">
          <template v-for="item in visibleMenus" :key="item.index">
            <el-sub-menu v-if="item.children?.length" :index="item.index">
              <template #title>
                <el-icon><component :is="item.icon" /></el-icon>
                <span>{{ item.label }}</span>
              </template>
              <el-menu-item v-for="child in item.children" :key="child.index" :index="child.index">
                {{ child.label }}
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="item.index">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </el-menu-item>
          </template>
        </el-menu>
      </aside>

      <main class="content-shell">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  CircleClose,
  Connection,
  DataAnalysis,
  DocumentChecked,
  FolderOpened,
  House,
  Refresh,
  Search,
  User
} from '@element-plus/icons-vue'

const props = defineProps({
  userInfo: {
    type: Object,
    default: () => ({})
  }
})

defineEmits(['logout'])

const route = useRoute()
const router = useRouter()
const menuKeyword = ref('')
const activePath = computed(() => route.path)

const menuConfig = [
  { index: '/welcome', label: '欢迎', permission: 'home:view', icon: House },
  { index: '/drawingSearch', label: '图纸智能快查', permission: 'drawing:search:use', icon: Search },
  { index: '/documentReview', label: '文档智能审查', permission: 'document:review:use', icon: DocumentChecked },
  {
    index: '/knowledgeBase',
    label: '知识库管理',
    permission: 'knowledge:view',
    icon: FolderOpened,
    children: [
      { index: '/knowledgeBase/items', label: '知识条目管理', permission: 'knowledge:item:manage' }
    ]
  },
  {
    index: '/statistics',
    label: '统计分析与报表',
    permission: 'statistics:view',
    icon: DataAnalysis,
    children: [
      { index: '/statistics/dict-rules', label: '字典与规则管理', permission: 'rule:manage' }
    ]
  },
  { index: '/workflow', label: '流程管理', permission: 'workflow:view', icon: Connection }
]

const permissionCodes = computed(() => new Set(props.userInfo?.permissionCodes || []))
const isAdmin = computed(() => props.userInfo?.roleCode === 'admin')

const visibleMenus = computed(() => {
  const keyword = menuKeyword.value.trim().toLowerCase()
  return menuConfig
    .map((item) => {
      const children = (item.children || []).filter((child) => canUse(child.permission) && matchesKeyword(child, keyword))
      const selfVisible = canUse(item.permission) && matchesKeyword(item, keyword)
      if (item.children?.length) {
        if (children.length || (canUse(item.permission) && (!keyword || item.label.toLowerCase().includes(keyword)))) {
          return { ...item, children }
        }
        return null
      }
      return selfVisible ? item : null
    })
    .filter(Boolean)
})

function canUse(permission) {
  return isAdmin.value || !permission || permissionCodes.value.has(permission)
}

function matchesKeyword(item, keyword) {
  return !keyword || item.label.toLowerCase().includes(keyword) || item.index.toLowerCase().includes(keyword)
}

function goHome() {
  router.push('/welcome')
}
</script>

<style scoped>
.app-frame {
  min-height: 100dvh;
  background: #f4f8fe;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 48px;
  padding: 0 18px;
  color: #fff;
  background: #087bd8;
}

.brand-block {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 16px;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 70px;
  height: 28px;
  border-radius: 4px;
  background: #ffffff;
  color: #087bd8;
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.65), 0 1px 2px rgba(0, 46, 94, 0.12);
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.topbar-actions :deep(.el-button) {
  color: #fff;
}

.main-frame {
  display: grid;
  grid-template-columns: 196px minmax(0, 1fr);
  min-height: calc(100dvh - 48px);
}

.sidebar {
  border-right: 1px solid #d7e2f0;
  background: #fff;
}

.menu-search {
  padding: 10px 12px 8px;
}

.side-menu {
  border-right: 0;
}

.content-shell {
  min-width: 0;
  padding: 12px;
}

@media (max-width: 900px) {
  .topbar {
    align-items: flex-start;
    flex-direction: column;
    height: auto;
    gap: 8px;
    padding: 10px 12px;
  }

  .main-frame {
    grid-template-columns: 1fr;
  }

  .sidebar {
    border-right: 0;
    border-bottom: 1px solid #d7e2f0;
  }
}
</style>
