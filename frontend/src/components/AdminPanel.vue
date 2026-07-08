<!-- AdminPanel.vue -->
<template>
  <main class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <p class="brand-name">SmartReview</p>
        <div class="brand-meta">System Admin</div>
      </div>
      <nav class="nav">
        <el-button
            v-for="item in navItems"
            :key="item.key"
            :icon="item.icon"
            :plain="activeModule !== item.key"
            class="nav-button"
            type="primary"
            @click="activeModule = item.key"
        >
          {{ item.label }}
        </el-button>
      </nav>
    </aside>

    <section class="main">
      <header class="topbar">
        <div>
          <h2 class="page-title">{{ currentModule.title }}</h2>
          <p class="page-desc">{{ currentModule.desc }}</p>
        </div>
        <div class="topbar-actions">
          <span class="user-info">{{ userInfo?.realName || userInfo?.username }}</span>
          <el-button :icon="SwitchButton" @click="emit('logout')">退出登录</el-button>
        </div>
      </header>

      <!-- 用户管理 -->
      <section v-if="activeModule === 'users'" class="content-panel">
        <div class="toolbar">
          <el-input v-model="users.keyword" clearable placeholder="搜索用户" style="max-width: 260px" @keyup.enter="loadUsers" />
          <el-button :icon="Plus" type="primary" @click="openUserDialog()">新增用户</el-button>
        </div>
        <el-table v-loading="users.loading" :data="users.records" border>
          <el-table-column prop="id" label="ID" width="90" />
          <el-table-column prop="username" label="用户名" min-width="140" />
          <el-table-column prop="realName" label="姓名" min-width="140" />
          <el-table-column prop="roleCode" label="角色" min-width="120" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <span class="table-actions">
                <el-button :icon="Edit" size="small" @click="openUserDialog(row)" />
                <el-button :icon="Delete" size="small" type="danger" @click="removeUser(row)" />
              </span>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
            v-model:current-page="users.pageNo"
            v-model:page-size="users.pageSize"
            :total="users.total"
            layout="total, prev, pager, next"
            style="margin-top: 14px"
            @current-change="loadUsers"
        />
      </section>

      <!-- 角色管理 -->
      <section v-if="activeModule === 'roles'" class="content-panel">
        <div class="toolbar">
          <el-input v-model="roles.keyword" clearable placeholder="搜索角色" style="max-width: 260px" @keyup.enter="loadRoles" />
          <el-button :icon="Plus" type="primary" @click="openRoleDialog()">新增角色</el-button>
        </div>
        <el-table v-loading="roles.loading" :data="roles.records" border>
          <el-table-column prop="id" label="ID" width="90" />
          <el-table-column prop="roleCode" label="角色编码" min-width="150" />
          <el-table-column prop="roleName" label="角色名称" min-width="160" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="250" fixed="right">
            <template #default="{ row }">
              <span class="table-actions">
                <el-button :icon="Edit" size="small" @click="openRoleDialog(row)" />
                <el-button size="small" type="primary" @click="openMenuAssignDialog(row)">分配菜单</el-button>
                <el-button :icon="Delete" size="small" type="danger" @click="removeRole(row)" />
              </span>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <!-- 菜单管理 -->
      <section v-if="activeModule === 'menus'" class="content-panel">
        <div class="toolbar">
          <span />
          <el-button :icon="Plus" type="primary" @click="openMenuDialog()">新增菜单</el-button>
        </div>
        <el-table v-loading="menus.loading" :data="menus.records" border row-key="id">
          <el-table-column prop="id" label="ID" width="90" />
          <el-table-column prop="menuCode" label="菜单编码" min-width="160" />
          <el-table-column prop="menuName" label="菜单名称" min-width="160" />
          <el-table-column prop="permissionCode" label="权限标识" min-width="180" />
          <el-table-column prop="sortNo" label="排序" width="90" />
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <span class="table-actions">
                <el-button :icon="Edit" size="small" @click="openMenuDialog(row)" />
                <el-button :icon="Delete" size="small" type="danger" @click="removeMenu(row)" />
              </span>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <!-- 字典管理 -->
      <section v-if="activeModule === 'dicts'" class="dict-layout">
        <div class="content-panel">
          <div class="toolbar">
            <el-input v-model="dicts.keyword" clearable placeholder="搜索字典" style="max-width: 240px" @keyup.enter="loadDictTypes" />
            <el-button :icon="Plus" type="primary" @click="openDictTypeDialog()">新增类型</el-button>
          </div>
          <el-table v-loading="dicts.loading" :data="dicts.types" border highlight-current-row @current-change="selectDictType">
            <el-table-column prop="dictCode" label="类型编码" min-width="140" />
            <el-table-column prop="dictName" label="类型名称" min-width="140" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <span class="table-actions">
                  <el-button :icon="Edit" size="small" @click.stop="openDictTypeDialog(row)" />
                  <el-button :icon="Delete" size="small" type="danger" @click.stop="removeDictType(row)" />
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="content-panel">
          <div class="toolbar">
            <strong>{{ selectedDictType?.dictName || '字典项' }}</strong>
            <el-button :disabled="!selectedDictType" :icon="Plus" type="primary" @click="openDictItemDialog()">新增字典项</el-button>
          </div>
          <el-table v-loading="dictItems.loading" :data="dictItems.records" border>
            <el-table-column prop="itemCode" label="项编码" min-width="130" />
            <el-table-column prop="itemName" label="项名称" min-width="130" />
            <el-table-column prop="itemValue" label="值" min-width="120" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <span class="table-actions">
                  <el-button :icon="Edit" size="small" @click="openDictItemDialog(row)" />
                  <el-button :icon="Delete" size="small" type="danger" @click="removeDictItem(row)" />
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>
    </section>
  </main>

  <!-- 对话框 -->
  <el-dialog v-model="userDialog.visible" :title="userDialog.form.id ? '编辑用户' : '新增用户'" width="460px">
    <el-form :model="userDialog.form" label-position="top">
      <el-form-item label="用户名"><el-input v-model="userDialog.form.username" /></el-form-item>
      <el-form-item label="密码"><el-input v-model="userDialog.form.password" show-password type="password" /></el-form-item>
      <el-form-item label="姓名"><el-input v-model="userDialog.form.realName" /></el-form-item>
      <el-form-item label="角色">
        <el-select
          v-model="userDialog.form.roleCode"
          :loading="roleOptions.loading"
          clearable
          filterable
          placeholder="请选择角色"
          style="width: 100%"
        >
          <el-option
            v-for="role in roleOptions.records"
            :key="role.roleCode"
            :label="role.roleName ? `${role.roleName}（${role.roleCode}）` : role.roleCode"
            :value="role.roleCode"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态"><el-switch v-model="userDialog.enabled" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="userDialog.visible = false">取消</el-button>
      <el-button :loading="userDialog.saving" type="primary" @click="saveUser">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="roleDialog.visible" :title="roleDialog.form.id ? '编辑角色' : '新增角色'" width="440px">
    <el-form :model="roleDialog.form" label-position="top">
      <el-form-item label="角色编码"><el-input v-model="roleDialog.form.roleCode" /></el-form-item>
      <el-form-item label="角色名称"><el-input v-model="roleDialog.form.roleName" /></el-form-item>
      <el-form-item label="状态"><el-switch v-model="roleDialog.enabled" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="roleDialog.visible = false">取消</el-button>
      <el-button :loading="roleDialog.saving" type="primary" @click="saveRole">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="menuAssignDialog.visible" :title="menuAssignDialogTitle" width="520px">
    <el-tree
      ref="menuAssignTreeRef"
      :data="menuTree"
      :props="menuTreeProps"
      show-checkbox
      node-key="id"
      default-expand-all
      class="menu-tree"
    />
    <template #footer>
      <el-button @click="menuAssignDialog.visible = false">取消</el-button>
      <el-button :loading="menuAssignDialog.saving" type="primary" @click="saveRoleMenus">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="menuDialog.visible" :title="menuDialog.form.id ? '编辑菜单' : '新增菜单'" width="460px">
    <el-form :model="menuDialog.form" label-position="top">
      <el-form-item label="父级 ID"><el-input-number v-model="menuDialog.form.parentId" :min="0" style="width: 100%" /></el-form-item>
      <el-form-item label="菜单编码"><el-input v-model="menuDialog.form.menuCode" /></el-form-item>
      <el-form-item label="菜单名称"><el-input v-model="menuDialog.form.menuName" /></el-form-item>
      <el-form-item label="权限标识"><el-input v-model="menuDialog.form.permissionCode" /></el-form-item>
      <el-form-item label="排序"><el-input-number v-model="menuDialog.form.sortNo" :min="0" style="width: 100%" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="menuDialog.visible = false">取消</el-button>
      <el-button :loading="menuDialog.saving" type="primary" @click="saveMenu">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="dictTypeDialog.visible" :title="dictTypeDialog.form.id ? '编辑字典类型' : '新增字典类型'" width="460px">
    <el-form :model="dictTypeDialog.form" label-position="top">
      <el-form-item label="类型编码"><el-input v-model="dictTypeDialog.form.dictCode" /></el-form-item>
      <el-form-item label="类型名称"><el-input v-model="dictTypeDialog.form.dictName" /></el-form-item>
      <el-form-item label="备注"><el-input v-model="dictTypeDialog.form.remark" /></el-form-item>
      <el-form-item label="状态"><el-switch v-model="dictTypeDialog.enabled" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dictTypeDialog.visible = false">取消</el-button>
      <el-button :loading="dictTypeDialog.saving" type="primary" @click="saveDictType">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="dictItemDialog.visible" :title="dictItemDialog.form.id ? '编辑字典项' : '新增字典项'" width="460px">
    <el-form :model="dictItemDialog.form" label-position="top">
      <el-form-item label="项编码"><el-input v-model="dictItemDialog.form.itemCode" /></el-form-item>
      <el-form-item label="项名称"><el-input v-model="dictItemDialog.form.itemName" /></el-form-item>
      <el-form-item label="项值"><el-input v-model="dictItemDialog.form.itemValue" /></el-form-item>
      <el-form-item label="排序"><el-input-number v-model="dictItemDialog.form.sortNo" :min="0" style="width: 100%" /></el-form-item>
      <el-form-item label="备注"><el-input v-model="dictItemDialog.form.remark" /></el-form-item>
      <el-form-item label="状态"><el-switch v-model="dictItemDialog.enabled" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dictItemDialog.visible = false">取消</el-button>
      <el-button :loading="dictItemDialog.saving" type="primary" @click="saveDictItem">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { Delete, Edit, Menu, Plus, Setting, SwitchButton, Tickets, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dictApi, menuApi, roleApi, userApi } from '../api'

const props = defineProps({
  userInfo: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['logout'])

const navItems = [
  { key: 'users', label: '用户管理', icon: User, title: '用户管理', desc: '维护登录账号、姓名、角色和启停状态' },
  { key: 'roles', label: '角色管理', icon: Setting, title: '角色管理', desc: '维护系统角色编码、名称和启停状态' },
  { key: 'menus', label: '菜单管理', icon: Menu, title: '菜单管理', desc: '维护菜单编码、权限标识和展示顺序' },
  { key: 'dicts', label: '字典管理', icon: Tickets, title: '字典管理', desc: '维护业务字典类型和字典项' }
]

const activeModule = ref('users')
const currentModule = computed(() => navItems.find((item) => item.key === activeModule.value) || navItems[0])

const users = reactive({ loading: false, keyword: '', pageNo: 1, pageSize: 10, total: 0, records: [] })
const roles = reactive({ loading: false, keyword: '', pageNo: 1, pageSize: 10, total: 0, records: [] })
const roleOptions = reactive({ loading: false, loaded: false, records: [] })
const menus = reactive({ loading: false, records: [] })
const dicts = reactive({ loading: false, keyword: '', pageNo: 1, pageSize: 10, total: 0, types: [] })
const dictItems = reactive({ loading: false, records: [] })
const selectedDictType = ref(null)

const userDialog = reactive({ visible: false, saving: false, enabled: true, form: blankUser() })
const roleDialog = reactive({ visible: false, saving: false, enabled: true, form: blankRole() })
const menuDialog = reactive({ visible: false, saving: false, form: blankMenu() })
const menuAssignDialog = reactive({ visible: false, loading: false, saving: false, role: null })
const menuAssignTreeRef = ref(null)
const dictTypeDialog = reactive({ visible: false, saving: false, enabled: true, form: blankDictType() })
const dictItemDialog = reactive({ visible: false, saving: false, enabled: true, form: blankDictItem() })
const menuTreeProps = { label: 'menuName', children: 'children' }
const menuAssignDialogTitle = computed(() => {
  const roleName = menuAssignDialog.role?.roleName || menuAssignDialog.role?.roleCode || ''
  return roleName ? `分配菜单 - ${roleName}` : '分配菜单'
})
const menuTree = computed(() => buildMenuTree(menus.records))

watch(activeModule, () => {
  loadActiveModule()
})

loadActiveModule()

function loadActiveModule() {
  if (activeModule.value === 'users') return loadUsers()
  if (activeModule.value === 'roles') return loadRoles()
  if (activeModule.value === 'menus') return loadMenus()
  if (activeModule.value === 'dicts') return loadDictTypes()
  return Promise.resolve()
}

async function loadUsers() {
  users.loading = true
  try {
    const response = await userApi.list({ keyword: users.keyword, pageNo: users.pageNo, pageSize: users.pageSize })
    users.records = response.data?.records || []
    users.total = response.data?.total || 0
  } finally {
    users.loading = false
  }
}

async function loadRoles() {
  roles.loading = true
  try {
    const response = await roleApi.list({ keyword: roles.keyword, pageNo: roles.pageNo, pageSize: roles.pageSize })
    roles.records = response.data?.records || []
    roles.total = response.data?.total || 0
  } finally {
    roles.loading = false
  }
}

async function loadMenus() {
  menus.loading = true
  try {
    const response = await menuApi.list()
    menus.records = response.data || []
  } finally {
    menus.loading = false
  }
}

async function loadDictTypes() {
  dicts.loading = true
  try {
    const response = await dictApi.listTypes({ keyword: dicts.keyword, pageNo: dicts.pageNo, pageSize: dicts.pageSize })
    dicts.types = response.data?.records || []
    dicts.total = response.data?.total || 0
    if (!selectedDictType.value && dicts.types.length) {
      selectDictType(dicts.types[0])
    }
  } finally {
    dicts.loading = false
  }
}

async function loadDictItems() {
  if (!selectedDictType.value) {
    dictItems.records = []
    return
  }
  dictItems.loading = true
  try {
    const response = await dictApi.listItems(selectedDictType.value.id)
    dictItems.records = response.data || []
  } finally {
    dictItems.loading = false
  }
}

function selectDictType(row) {
  selectedDictType.value = row
  loadDictItems()
}

async function openUserDialog(row) {
  await ensureRoleOptions()
  userDialog.form = row ? { ...row, password: '' } : blankUser()
  userDialog.enabled = userDialog.form.status !== 0
  userDialog.visible = true
}

async function ensureRoleOptions() {
  if (roleOptions.loaded || roleOptions.loading) return
  roleOptions.loading = true
  try {
    const response = await roleApi.list({ pageNo: 1, pageSize: 100 })
    roleOptions.records = response.data?.records || []
    roleOptions.loaded = true
  } catch (error) {
    ElMessage.error('加载角色列表失败')
  } finally {
    roleOptions.loading = false
  }
}

async function saveUser() {
  userDialog.saving = true
  try {
    const payload = { ...userDialog.form, status: userDialog.enabled ? 1 : 0 }
    if (!payload.password) delete payload.password
    if (payload.id) await userApi.update(payload.id, payload)
    else await userApi.create(payload)
    userDialog.visible = false
    ElMessage.success('保存成功')
    loadUsers()
  } finally {
    userDialog.saving = false
  }
}

async function removeUser(row) {
  await confirmRemove(`删除用户 ${row.username}`)
  await userApi.remove(row.id)
  ElMessage.success('删除成功')
  loadUsers()
}

function openRoleDialog(row) {
  roleDialog.form = row ? { ...row } : blankRole()
  roleDialog.enabled = roleDialog.form.status !== 0
  roleDialog.visible = true
}

async function saveRole() {
  roleDialog.saving = true
  try {
    const payload = { ...roleDialog.form, status: roleDialog.enabled ? 1 : 0 }
    if (payload.id) await roleApi.update(payload.id, payload)
    else await roleApi.create(payload)
    roleDialog.visible = false
    ElMessage.success('保存成功')
    loadRoles()
  } finally {
    roleDialog.saving = false
  }
}

async function removeRole(row) {
  await confirmRemove(`删除角色 ${row.roleName}`)
  await roleApi.remove(row.id)
  ElMessage.success('删除成功')
  loadRoles()
}

async function openMenuAssignDialog(row) {
  menuAssignDialog.role = row
  menuAssignDialog.visible = true
  menuAssignDialog.loading = true
  try {
    await ensureMenusLoaded()
    const response = await roleApi.menuIds(row.id)
    const checkedMenuIds = response.data || []
    setTimeout(() => {
      menuAssignTreeRef.value?.setCheckedKeys(checkedMenuIds)
    }, 0)
  } catch (error) {
    ElMessage.error('加载角色菜单失败')
  } finally {
    menuAssignDialog.loading = false
  }
}

async function ensureMenusLoaded() {
  if (menus.records.length) return
  await loadMenus()
}

async function saveRoleMenus() {
  if (!menuAssignDialog.role) return
  menuAssignDialog.saving = true
  try {
    const checkedKeys = menuAssignTreeRef.value?.getCheckedKeys(false) || []
    const halfCheckedKeys = menuAssignTreeRef.value?.getHalfCheckedKeys() || []
    const selectedMenuIds = Array.from(new Set([...checkedKeys, ...halfCheckedKeys]))
    await roleApi.assignMenus(menuAssignDialog.role.id, selectedMenuIds)
    menuAssignDialog.visible = false
    ElMessage.success('菜单分配成功')
  } finally {
    menuAssignDialog.saving = false
  }
}

function openMenuDialog(row) {
  menuDialog.form = row ? { ...row, parentId: row.parentId || 0 } : blankMenu()
  menuDialog.visible = true
}

async function saveMenu() {
  menuDialog.saving = true
  try {
    const payload = { ...menuDialog.form }
    if (payload.id) await menuApi.update(payload.id, payload)
    else await menuApi.create(payload)
    menuDialog.visible = false
    ElMessage.success('保存成功')
    loadMenus()
  } finally {
    menuDialog.saving = false
  }
}

async function removeMenu(row) {
  await confirmRemove(`删除菜单 ${row.menuName}`)
  await menuApi.remove(row.id)
  ElMessage.success('删除成功')
  loadMenus()
}

function openDictTypeDialog(row) {
  dictTypeDialog.form = row ? { ...row } : blankDictType()
  dictTypeDialog.enabled = dictTypeDialog.form.status !== 0
  dictTypeDialog.visible = true
}

async function saveDictType() {
  dictTypeDialog.saving = true
  try {
    const payload = { ...dictTypeDialog.form, status: dictTypeDialog.enabled ? 1 : 0 }
    if (payload.id) await dictApi.updateType(payload.id, payload)
    else await dictApi.createType(payload)
    dictTypeDialog.visible = false
    ElMessage.success('保存成功')
    loadDictTypes()
  } finally {
    dictTypeDialog.saving = false
  }
}

async function removeDictType(row) {
  await confirmRemove(`删除字典类型 ${row.dictName}`)
  await dictApi.removeType(row.id)
  if (selectedDictType.value?.id === row.id) selectedDictType.value = null
  ElMessage.success('删除成功')
  loadDictTypes()
}

function openDictItemDialog(row) {
  dictItemDialog.form = row ? { ...row } : blankDictItem()
  dictItemDialog.form.dictTypeId = selectedDictType.value?.id
  dictItemDialog.enabled = dictItemDialog.form.status !== 0
  dictItemDialog.visible = true
}

async function saveDictItem() {
  dictItemDialog.saving = true
  try {
    const payload = { ...dictItemDialog.form, status: dictItemDialog.enabled ? 1 : 0 }
    if (payload.id) await dictApi.updateItem(payload.id, payload)
    else await dictApi.createItem(payload)
    dictItemDialog.visible = false
    ElMessage.success('保存成功')
    loadDictItems()
  } finally {
    dictItemDialog.saving = false
  }
}

async function removeDictItem(row) {
  await confirmRemove(`删除字典项 ${row.itemName}`)
  await dictApi.removeItem(row.id)
  ElMessage.success('删除成功')
  loadDictItems()
}

function confirmRemove(message) {
  return ElMessageBox.confirm(message, '确认操作', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
}

function blankUser() {
  return { username: '', password: '', realName: '', roleCode: '', status: 1 }
}

function blankRole() {
  return { roleCode: '', roleName: '', status: 1 }
}

function blankMenu() {
  return { parentId: 0, menuCode: '', menuName: '', permissionCode: '', sortNo: 0 }
}

function blankDictType() {
  return { dictCode: '', dictName: '', status: 1, remark: '' }
}

function blankDictItem() {
  return { dictTypeId: null, itemCode: '', itemName: '', itemValue: '', sortNo: 0, status: 1, remark: '' }
}

function buildMenuTree(records) {
  const nodeMap = new Map()
  records.forEach((record) => {
    nodeMap.set(record.id, { ...record, children: [] })
  })
  const roots = []
  nodeMap.forEach((node) => {
    if (node.parentId && nodeMap.has(node.parentId)) {
      nodeMap.get(node.parentId).children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}
</script>

<style scoped>
.app-shell {
  display: grid;
  min-height: 100dvh;
  grid-template-columns: 236px minmax(0, 1fr);
}

.sidebar {
  padding: 20px 14px;
  color: #eaf0f7;
  background: #172033;
}

.brand {
  padding: 0 10px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
}

.brand-name {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
}

.brand-meta {
  margin-top: 4px;
  color: #a8b3c4;
  font-size: 12px;
}

.nav {
  display: grid;
  gap: 6px;
  margin-top: 18px;
}

.nav-button {
  justify-content: flex-start;
  width: 100%;
}

.main {
  min-width: 0;
  padding: 20px 24px 32px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-info {
  color: #667085;
  font-size: 14px;
}

.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
}

.page-desc {
  margin: 4px 0 0;
  color: #667085;
  font-size: 13px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.content-panel {
  min-width: 0;
  padding: 16px;
  border: 1px solid #d8e0ec;
  border-radius: 8px;
  background: #ffffff;
}

.dict-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
}

.table-actions {
  display: inline-flex;
  flex-wrap: nowrap;
  gap: 6px;
}

.menu-tree {
  max-height: 420px;
  overflow: auto;
  padding: 4px 0;
}

@media (max-width: 860px) {
  .app-shell {
    grid-template-columns: 1fr;
  }
  .sidebar {
    position: static;
  }
  .nav {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .main {
    padding: 16px;
  }
  .topbar {
    align-items: flex-start;
    flex-direction: column;
  }
  .dict-layout {
    grid-template-columns: 1fr;
  }
}
</style>
