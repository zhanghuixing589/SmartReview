<template>
  <section class="dict-rule-page">
    <div class="breadcrumb">统计分析与报表 / <strong>字典与规则管理</strong></div>

    <div class="management-grid">
      <section class="panel">
        <header class="panel-title">业务字典类型</header>
        <div class="query-bar">
          <el-form-item label="类型代码">
            <el-input v-model="typeQuery.dictCode" clearable placeholder="请输入" @keyup.enter="loadTypes" />
          </el-form-item>
          <el-form-item label="类型名称">
            <el-input v-model="typeQuery.dictName" clearable placeholder="请输入" @keyup.enter="loadTypes" />
          </el-form-item>
          <div class="query-actions">
            <el-button :icon="Search" type="primary" @click="loadTypes">查询</el-button>
            <el-button :icon="Refresh" @click="resetTypeQuery">重置</el-button>
          </div>
        </div>

        <div class="toolbar">
          <el-button :icon="Plus" type="primary" @click="openTypeDialog()">添加</el-button>
          <el-button :disabled="!selectedType" :icon="FolderAdd" @click="openTypeDialog(null, selectedType)">添加子类型</el-button>
          <el-button :disabled="!selectedType" :icon="Edit" @click="openTypeDialog(selectedType)">修改</el-button>
          <el-button :disabled="!selectedType" :icon="Delete" type="danger" @click="removeType">删除</el-button>
        </div>

        <el-table
          v-loading="typeState.loading"
          :data="typeTree"
          :tree-props="{ children: 'children' }"
          border
          row-key="id"
          highlight-current-row
          class="data-table type-table"
          @current-change="selectType"
        >
          <el-table-column type="selection" width="42" />
          <el-table-column prop="dictCode" label="类型代码" min-width="180" show-overflow-tooltip />
          <el-table-column prop="dictName" label="类型名称" min-width="180" show-overflow-tooltip />
        </el-table>

        <el-pagination
          v-model:current-page="typeState.pageNo"
          v-model:page-size="typeState.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="typeState.total"
          layout="total, sizes, prev, pager, next, jumper"
          class="pager"
          @current-change="loadTypes"
          @size-change="handleTypePageSizeChange"
        />
      </section>

      <section class="panel">
        <header class="panel-title">业务字典项</header>
        <div class="toolbar">
          <el-button :disabled="!selectedType" :icon="Plus" type="primary" @click="openItemDialog()">添加</el-button>
          <el-button :disabled="!selectedItem" :icon="Edit" @click="openItemDialog(selectedItem)">修改</el-button>
          <el-button :disabled="!selectedItem" :icon="Delete" type="danger" @click="removeItem">删除</el-button>
        </div>

        <el-table
          v-loading="itemState.loading"
          :data="itemState.records"
          border
          highlight-current-row
          class="data-table item-table"
          empty-text="暂无数据"
          @current-change="selectedItem = $event"
        >
          <el-table-column type="selection" width="42" />
          <el-table-column prop="itemCode" label="字典项代码" min-width="180" show-overflow-tooltip />
          <el-table-column prop="itemName" label="字典项名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="sortNo" label="排序" width="100" />
        </el-table>
      </section>
    </div>
  </section>

  <el-dialog v-model="typeDialog.visible" :title="typeDialogTitle" width="460px">
    <el-form :model="typeDialog.form" label-position="top">
      <el-form-item label="类型代码" required>
        <el-input v-model="typeDialog.form.dictCode" maxlength="100" />
      </el-form-item>
      <el-form-item label="类型名称" required>
        <el-input v-model="typeDialog.form.dictName" maxlength="100" />
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="typeDialog.enabled" active-text="启用" inactive-text="停用" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="typeDialog.form.remark" maxlength="500" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="typeDialog.visible = false">取消</el-button>
      <el-button :loading="typeDialog.saving" type="primary" @click="saveType">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="itemDialog.visible" :title="itemDialog.form.id ? '修改业务字典项' : '添加业务字典项'" width="460px">
    <el-form :model="itemDialog.form" label-position="top">
      <el-form-item label="字典项代码" required>
        <el-input v-model="itemDialog.form.itemCode" maxlength="100" />
      </el-form-item>
      <el-form-item label="字典项名称" required>
        <el-input v-model="itemDialog.form.itemName" maxlength="255" />
      </el-form-item>
      <el-form-item label="字典项值">
        <el-input v-model="itemDialog.form.itemValue" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="itemDialog.form.sortNo" :min="0" class="full-width" />
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="itemDialog.enabled" active-text="启用" inactive-text="停用" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="itemDialog.visible = false">取消</el-button>
      <el-button :loading="itemDialog.saving" type="primary" @click="saveItem">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { Delete, Edit, FolderAdd, Plus, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dictApi } from '../api'

const typeQuery = reactive({ dictCode: '', dictName: '' })
const typeState = reactive({ loading: false, pageNo: 1, pageSize: 10, total: 0, records: [] })
const itemState = reactive({ loading: false, records: [] })
const selectedType = ref(null)
const selectedItem = ref(null)
const typeDialog = reactive({ visible: false, saving: false, mode: 'create', parent: null, enabled: true, form: blankType() })
const itemDialog = reactive({ visible: false, saving: false, enabled: true, form: blankItem() })

const typeTree = computed(() => buildTypeTree(typeState.records))
const typeDialogTitle = computed(() => {
  if (typeDialog.mode === 'child') return '添加子类型'
  return typeDialog.form.id ? '修改业务字典' : '添加业务字典'
})

loadTypes()

async function loadTypes() {
  typeState.loading = true
  try {
    const response = await dictApi.listTypes({
      dictCode: typeQuery.dictCode || undefined,
      dictName: typeQuery.dictName || undefined,
      pageNo: typeState.pageNo,
      pageSize: typeState.pageSize
    })
    typeState.records = response.data?.records || []
    typeState.total = response.data?.total || 0
    if (selectedType.value && !typeState.records.some((record) => record.id === selectedType.value.id)) {
      selectedType.value = null
      selectedItem.value = null
      itemState.records = []
    }
  } catch (error) {
    console.error('加载业务字典失败', error)
    ElMessage.error('加载业务字典失败')
  } finally {
    typeState.loading = false
  }
}

function resetTypeQuery() {
  typeQuery.dictCode = ''
  typeQuery.dictName = ''
  typeState.pageNo = 1
  loadTypes()
}

function handleTypePageSizeChange() {
  typeState.pageNo = 1
  loadTypes()
}

async function selectType(row) {
  selectedType.value = row || null
  selectedItem.value = null
  await loadItems()
}

async function loadItems() {
  if (!selectedType.value) {
    itemState.records = []
    return
  }
  itemState.loading = true
  try {
    const response = await dictApi.listItems(selectedType.value.id)
    itemState.records = response.data || []
  } catch (error) {
    console.error('加载业务字典项失败', error)
    ElMessage.error('加载业务字典项失败')
  } finally {
    itemState.loading = false
  }
}

function openTypeDialog(row, parent) {
  typeDialog.mode = parent ? 'child' : row ? 'edit' : 'create'
  typeDialog.parent = parent || null
  typeDialog.form = row ? { ...row } : blankType(parent?.id || null)
  typeDialog.enabled = typeDialog.form.status !== 0
  typeDialog.visible = true
}

async function saveType() {
  if (!typeDialog.form.dictCode?.trim() || !typeDialog.form.dictName?.trim()) {
    ElMessage.warning('请填写类型代码和类型名称')
    return
  }
  typeDialog.saving = true
  try {
    const payload = { ...typeDialog.form, status: typeDialog.enabled ? 1 : 0 }
    if (typeDialog.mode === 'child' && typeDialog.parent?.id) {
      await dictApi.createChildType(typeDialog.parent.id, payload)
    } else if (payload.id) {
      await dictApi.updateType(payload.id, payload)
    } else {
      await dictApi.createType(payload)
    }
    typeDialog.visible = false
    ElMessage.success('保存成功')
    await loadTypes()
  } catch (error) {
    console.error('保存业务字典失败', error)
    ElMessage.error('保存业务字典失败')
  } finally {
    typeDialog.saving = false
  }
}

async function removeType() {
  if (!selectedType.value) return
  await ElMessageBox.confirm(`确认删除业务字典 ${selectedType.value.dictName}？`, '删除确认', { type: 'warning' })
  try {
    await dictApi.removeType(selectedType.value.id)
    selectedType.value = null
    selectedItem.value = null
    itemState.records = []
    ElMessage.success('删除成功')
    await loadTypes()
  } catch (error) {
    console.error('删除业务字典失败', error)
    ElMessage.error('删除业务字典失败')
  }
}

function openItemDialog(row) {
  if (!selectedType.value) return
  itemDialog.form = row ? { ...row } : blankItem(selectedType.value.id)
  itemDialog.enabled = itemDialog.form.status !== 0
  itemDialog.visible = true
}

async function saveItem() {
  if (!itemDialog.form.itemCode?.trim() || !itemDialog.form.itemName?.trim()) {
    ElMessage.warning('请填写字典项代码和字典项名称')
    return
  }
  itemDialog.saving = true
  try {
    const payload = { ...itemDialog.form, dictTypeId: selectedType.value.id, status: itemDialog.enabled ? 1 : 0 }
    if (payload.id) {
      await dictApi.updateItem(payload.id, payload)
    } else {
      await dictApi.createItem(payload)
    }
    itemDialog.visible = false
    ElMessage.success('保存成功')
    await loadItems()
  } catch (error) {
    console.error('保存业务字典项失败', error)
    ElMessage.error('保存业务字典项失败')
  } finally {
    itemDialog.saving = false
  }
}

async function removeItem() {
  if (!selectedItem.value) return
  await ElMessageBox.confirm(`确认删除业务字典项 ${selectedItem.value.itemName}？`, '删除确认', { type: 'warning' })
  try {
    await dictApi.removeItem(selectedItem.value.id)
    selectedItem.value = null
    ElMessage.success('删除成功')
    await loadItems()
  } catch (error) {
    console.error('删除业务字典项失败', error)
    ElMessage.error('删除业务字典项失败')
  }
}

function buildTypeTree(records) {
  const nodeMap = new Map()
  records.forEach((record) => nodeMap.set(record.id, { ...record, children: [] }))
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

function blankType(parentId = null) {
  return { parentId, dictCode: '', dictName: '', status: 1, remark: '' }
}

function blankItem(dictTypeId = null) {
  return { dictTypeId, itemCode: '', itemName: '', itemValue: '', sortNo: 0, status: 1, remark: '' }
}
</script>

<style scoped>
.dict-rule-page {
  min-height: calc(100dvh - 72px);
}

.breadcrumb {
  margin-bottom: 10px;
  color: #1677c9;
  font-size: 14px;
}

.management-grid {
  display: grid;
  grid-template-columns: minmax(480px, 1.08fr) minmax(420px, 0.92fr);
  gap: 12px;
}

.panel {
  min-width: 0;
  min-height: calc(100dvh - 108px);
  padding: 12px;
  border: 1px solid #dbe7f6;
  background: #fff;
}

.panel-title {
  margin-bottom: 10px;
  color: #1f2f46;
  font-weight: 700;
}

.query-bar {
  display: grid;
  grid-template-columns: minmax(150px, 1fr) minmax(150px, 1fr) auto;
  gap: 10px;
  align-items: end;
}

.query-bar :deep(.el-form-item) {
  margin-bottom: 8px;
}

.query-actions,
.toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.toolbar {
  margin: 2px 0 10px;
  flex-wrap: wrap;
}

.data-table {
  width: 100%;
}

.type-table {
  min-height: 420px;
}

.item-table {
  min-height: 500px;
}

.pager {
  margin-top: 10px;
  justify-content: flex-end;
}

.full-width {
  width: 100%;
}

@media (max-width: 1160px) {
  .management-grid {
    grid-template-columns: 1fr;
  }

  .panel {
    min-height: auto;
  }
}

@media (max-width: 760px) {
  .query-bar {
    grid-template-columns: 1fr;
  }
}
</style>
