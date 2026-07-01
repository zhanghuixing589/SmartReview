<template>
  <main class="home-shell">
    <header class="home-header">
      <div>
        <p class="brand-kicker">SmartReview</p>
        <h1>图纸快查与文档智能审查系统</h1>
      </div>
      <div class="header-actions">
        <span class="user-badge">{{ userInfo?.realName || userInfo?.username }}</span>
        <el-button :icon="SwitchButton" @click="handleLogout">退出登录</el-button>
      </div>
    </header>

    <section class="module-tabs">
      <button
          v-for="module in modules"
          :key="module.key"
          class="module-tab"
          :class="{ active: activeModule === module.key }"
          type="button"
          @click="selectModule(module.key)"
      >
        <el-icon><component :is="module.icon" /></el-icon>
        <span>{{ module.label }}</span>
      </button>
    </section>

    <section v-if="activeModule === 'knowledge'" class="workspace">
      <div class="workspace-head">
        <div>
          <h2>知识条目管理</h2>
          <p>维护图纸库、程序生效准则、法律法规等知识条目的基础信息。</p>
        </div>
        <div class="head-actions">
          <el-button :icon="Download" @click="showPending('导出当前查询结果')">导出</el-button>
          <el-button :icon="Upload" @click="showPending('批量导入条目信息')">批量导入条目信息</el-button>
          <el-button :icon="Upload" @click="showPending('批量导入文件')">批量导入文件</el-button>
          <el-button :icon="Plus" type="primary" @click="openItemDialog()">新增条目</el-button>
        </div>
      </div>

      <div class="filter-bar">
        <el-select v-model="query.knowledgeType" clearable placeholder="知识条目类型" style="width: 180px">
          <el-option
              v-for="option in knowledgeTypeOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
          />
        </el-select>
        <el-input
            v-model="query.keyword"
            clearable
            placeholder="标题、图纸编码、文件名、编写人"
            style="min-width: 260px; max-width: 360px"
            @keyup.enter="loadItems"
        />
        <el-date-picker
            v-model="query.dateRange"
            end-placeholder="结束日期"
            range-separator="至"
            start-placeholder="开始日期"
            type="daterange"
            value-format="YYYY-MM-DD"
        />
        <div class="filter-actions">
          <el-button :icon="Search" type="primary" @click="loadItems">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="items.loading" :data="items.records" border class="item-table">
        <el-table-column prop="knowledgeType" label="知识条目类型" min-width="130">
          <template #default="{ row }">{{ typeLabel(row.knowledgeType) }}</template>
        </el-table-column>
        <el-table-column prop="drawingCode" label="图纸编码" min-width="120" />
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="projectName" label="项目名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="version" label="版本" width="90" />
        <el-table-column prop="publishDate" label="发版日期" width="120" />
        <el-table-column prop="professionalCode" label="专业代码" width="120" />
        <el-table-column prop="author" label="编写人" width="110" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <span class="table-actions">
              <el-button :icon="View" size="small" @click="showPending('预览文件')">预览</el-button>
              <el-button :icon="Edit" size="small" type="primary" @click="openItemDialog(row)">条目信息</el-button>
              <el-button :icon="Delete" size="small" type="danger" @click="removeItem(row)" />
            </span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
          v-model:current-page="items.pageNo"
          v-model:page-size="items.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="items.total"
          layout="total, sizes, prev, pager, next"
          class="pager"
          @current-change="loadItems"
          @size-change="handlePageSizeChange"
      />
    </section>

    <section v-else class="workspace quick-search-placeholder">
      <div class="placeholder-main">
        <el-icon><Search /></el-icon>
        <div>
          <h2>图纸智能快查</h2>
          <p>自然语言检索、收藏、历史记录、图纸详情和专业问答将在下一阶段接入。</p>
        </div>
      </div>
      <el-button type="primary" disabled>待接入智能快查任务流</el-button>
    </section>
  </main>

  <el-dialog v-model="itemDialog.visible" :title="itemDialog.form.id ? '编辑条目信息' : '新增知识条目'" width="760px">
    <el-form :model="itemDialog.form" label-position="top">
      <div class="form-grid">
        <el-form-item label="知识条目类型" required>
          <el-select v-model="itemDialog.form.knowledgeType" placeholder="请选择类型">
            <el-option
                v-for="option in knowledgeTypeOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" required>
          <el-input v-model="itemDialog.form.title" maxlength="255" />
        </el-form-item>
        <el-form-item label="图纸编码">
          <el-input v-model="itemDialog.form.drawingCode" maxlength="100" />
        </el-form-item>
        <el-form-item label="图纸名称">
          <el-input v-model="itemDialog.form.drawingName" maxlength="255" />
        </el-form-item>
        <el-form-item label="项目名称">
          <el-input v-model="itemDialog.form.projectName" maxlength="255" />
        </el-form-item>
        <el-form-item label="合同号">
          <el-input v-model="itemDialog.form.contractNo" maxlength="100" />
        </el-form-item>
        <el-form-item label="版本">
          <el-input v-model="itemDialog.form.version" maxlength="50" />
        </el-form-item>
        <el-form-item label="发版日期">
          <el-date-picker v-model="itemDialog.form.publishDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="专业代码">
          <el-input v-model="itemDialog.form.professionalCode" maxlength="100" />
        </el-form-item>
        <el-form-item label="专业名称">
          <el-input v-model="itemDialog.form.disciplineName" maxlength="100" />
        </el-form-item>
        <el-form-item label="系统编码">
          <el-input v-model="itemDialog.form.systemCode" maxlength="100" />
        </el-form-item>
        <el-form-item label="来源库">
          <el-input v-model="itemDialog.form.systemSource" maxlength="255" />
        </el-form-item>
        <el-form-item label="编写人">
          <el-input v-model="itemDialog.form.author" maxlength="100" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="itemDialog.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </div>
      <el-form-item label="关键词">
        <el-input v-model="itemDialog.form.keywords" maxlength="500" />
      </el-form-item>
      <el-form-item label="摘要">
        <el-input v-model="itemDialog.form.summary" :rows="3" type="textarea" />
      </el-form-item>

      <el-form-item label="当前文件">
        <div class="file-upload-wrapper">
          <el-upload
            v-model:file-list="fileList"
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            class="file-upload"
            drag
            >
            <el-icon class="el-icon--upload"><upload-filled/></el-icon>
            <div class="el-upload__text">
              将文件拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持格式：PDF、DOC、DOCX、XLS、XLSX、DWG、DWF、DGN，最大 50MB
              </div>
            </template>
          </el-upload>
          <div v-if="itemDialog.form.fileName" class="file-info">
            <el-icon><View /></el-icon>
            <span>{{ itemDialog.form.fileName }}</span>
            <el-button type="danger" size="small" @click="removeFile">移除</el-button>
          </div>
        </div>
      </el-form-item>

    </el-form>
    <template #footer>
      <el-button @click="itemDialog.visible = false">返回</el-button>
      <el-button :loading="itemDialog.saving" type="primary" @click="saveItem">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import {
  Delete,
  Download,
  Edit,
  FolderOpened,
  Plus,
  Refresh,
  Search,
  SwitchButton,
  Upload, UploadFilled,
  View
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { knowledgeApi, tokenStore } from '../api'

defineProps({
  userInfo: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['logout'])

const modules = [
  { key: 'knowledge', label: '知识库管理', icon: FolderOpened },
  { key: 'drawingSearch', label: '图纸智能快查', icon: Search }
]

const knowledgeTypeOptions = [
  { value: 'drawing', label: '图纸库' },
  { value: 'procedure_rule', label: '程序生效准则' },
  { value: 'law_rule', label: '法律法规' },
  { value: 'conflict_case', label: '冲突案例' }
]

const activeModule = ref('knowledge')
const query = reactive({ knowledgeType: '', keyword: '', dateRange: [] })
const items = reactive({ loading: false, pageNo: 1, pageSize: 10, total: 0, records: [] })
const itemDialog = reactive({ visible: false, saving: false, enabled: true, form: blankItem() })
const fileList = ref([])
const selectedFile = ref(null)

loadItems()

function selectModule(key) {
  activeModule.value = key
  if (key === 'knowledge') {
    loadItems()
  }
}

async function loadItems() {
  items.loading = true
  try {
    const response = await knowledgeApi.list({
      knowledgeType: query.knowledgeType || undefined,
      keyword: query.keyword || undefined,
      startDate: query.dateRange?.[0],
      endDate: query.dateRange?.[1],
      pageNo: items.pageNo,
      pageSize: items.pageSize
    })
    items.records = response.data?.records || []
    items.total = response.data?.total || 0
  } finally {
    items.loading = false
  }
}

function resetQuery() {
  query.knowledgeType = ''
  query.keyword = ''
  query.dateRange = []
  items.pageNo = 1
  loadItems()
}

function handlePageSizeChange() {
  items.pageNo = 1
  loadItems()
}

function openItemDialog(row) {
  itemDialog.form = row ? { ...blankItem(), ...row } : blankItem()
  itemDialog.enabled = itemDialog.form.status !== 0
  itemDialog.visible = true

  //已经有文件，显示文件信息
  if (row?.fileName){
    itemDialog.form.fileName = row.fileName
    itemDialog.form.fileId = row.fileId
  }else {
    itemDialog.form.fileName = ''
    itemDialog.form.fileId = null
  }

  //清空文件列表和选中文件
  fileList.value = []
  selectedFile.value = null
}

function resetDialog() {
  fileList.value = []
  selectedFile.value = null
}

function handleFileChange(file) {
  selectedFile.value = file.raw
  fileList.value = [file]
}

function handleFileRemove() {
  selectedFile.value = null
  fileList.value = []
}

function removeFile() {
  itemDialog.form.fileName = ''
  itemDialog.form.fileId = null
  fileList.value = []
  selectedFile.value = null
}


async function saveItem() {
  if (!itemDialog.form.knowledgeType || !itemDialog.form.title) {
    ElMessage.warning('请填写知识条目类型和标题')
    return
  }

  itemDialog.saving = true
  try {
    const payload = { ...itemDialog.form, status: itemDialog.enabled ? 1 : 0 }
    let savedItem
    if (payload.id) {
      savedItem = await knowledgeApi.update(payload.id, payload)
    } else {
      savedItem = await knowledgeApi.create(payload)
    }
    const savedItemId = savedItem?.data?.id || payload.id

    //如果有选中文件，上传文件
    if (selectedFile.value && savedItemId) {
      try {
        const formData = new FormData()
        formData.append('file', selectedFile.value)
        const uploadResponse = await knowledgeApi.uploadFile(savedItemId, formData)
        ElMessage.success('文件上传成功')
        // 更新文件信息
        itemDialog.form.fileName = uploadResponse.data?.originalName || selectedFile.value.name
        itemDialog.form.fileId = uploadResponse.data?.id || itemDialog.form.fileId
      }catch (uploadError) {
        console.error('上传文件失败', uploadError)
        ElMessage.error('文件上传失败，请稍后重试')
        ElMessage.warning('条目保存成功，但文件上传失败，请稍后重试')
        return
      }

    }

    itemDialog.visible = false
    ElMessage.success('保存成功')
    loadItems()
  }catch (error) {
    console.error('保存条目失败', error)
    ElMessage.error('保存失败，请稍后重试')
  }
  finally {
    itemDialog.saving = false
  }
}

async function removeItem(row) {
  await ElMessageBox.confirm(`是否删除已选条目：${row.title}？`, '确认操作', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  })
  await knowledgeApi.remove(row.id)
  ElMessage.success('删除成功')
  loadItems()
}

function typeLabel(value) {
  return knowledgeTypeOptions.find((option) => option.value === value)?.label || value || '-'
}

function showPending(action) {
  ElMessage.info(`${action}将在文件与任务模块接入后启用`)
}

function handleLogout() {
  tokenStore.clear()
  ElMessage.success('已退出登录')
  emit('logout')
}

function blankItem() {
  return {
    fileId: null,
    knowledgeType: '',
    title: '',
    drawingCode: '',
    drawingName: '',
    projectName: '',
    contractNo: '',
    version: '',
    publishDate: '',
    professionalCode: '',
    disciplineName: '',
    systemCode: '',
    systemSource: '',
    author: '',
    keywords: '',
    summary: '',
    effectiveStatus: '',
    effectiveDate: '',
    expireDate: '',
    reviewStatus: '',
    status: 1
  }
}
</script>

<style scoped>
.home-shell {
  min-height: 100dvh;
  padding: 20px 24px 32px;
  background: #eef2f7;
}

.home-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin: 0 auto 18px;
  max-width: 1440px;
}

.brand-kicker {
  margin: 0 0 4px;
  color: #667085;
  font-size: 13px;
  font-weight: 700;
}

.home-header h1 {
  margin: 0;
  font-size: 24px;
  line-height: 1.3;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-badge {
  color: #475467;
  font-size: 14px;
}

.module-tabs {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 240px));
  gap: 12px;
  max-width: 1440px;
  margin: 0 auto 16px;
}

.module-tab {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 48px;
  padding: 0 16px;
  border: 1px solid #cfd8e6;
  border-radius: 8px;
  color: #344054;
  background: #ffffff;
  cursor: pointer;
}

.module-tab.active {
  border-color: #2563eb;
  color: #ffffff;
  background: #2563eb;
}

.workspace {
  max-width: 1440px;
  margin: 0 auto;
  padding: 16px;
  border: 1px solid #d8e0ec;
  border-radius: 8px;
  background: #ffffff;
}

.workspace-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.workspace-head h2 {
  margin: 0;
  font-size: 20px;
}

.workspace-head p {
  margin: 4px 0 0;
  color: #667085;
  font-size: 13px;
}

.head-actions,
.filter-bar,
.filter-actions,
.table-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.filter-bar {
  margin-bottom: 14px;
}

.filter-actions {
  margin-left: auto;
}

.item-table {
  width: 100%;
}

.pager {
  margin-top: 14px;
}

.quick-search-placeholder {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.placeholder-main {
  display: flex;
  align-items: center;
  gap: 14px;
}

.placeholder-main .el-icon {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  color: #2563eb;
  background: #eff6ff;
  font-size: 24px;
}

.placeholder-main h2 {
  margin: 0;
  font-size: 20px;
}

.placeholder-main p {
  margin: 4px 0 0;
  color: #667085;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 14px;
}

.file-upload-wrapper{
  width: 100%;
}

.file-upload :deep(.el-upload) {
  width: 100%;
}

.file-upload :deep(.el-upload-dragger){
  width: 100%;
  padding:30px 20px;
}

.file-upload_tip{
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
}

.file-info{
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  padding: 10px 14px;
  background: #f5f7fa;
  border-radius: 6px;
}

.file-info .el-icon{
  font-size: 20px;
  color: #2563eb;
}

.file-info span{
  flex: 1;
  color: #333;
  font-size: 14px;
}

@media (max-width: 860px) {
  .home-shell {
    padding: 16px;
  }

  .home-header,
  .workspace-head,
  .quick-search-placeholder {
    align-items: stretch;
    flex-direction: column;
  }

  .module-tabs {
    grid-template-columns: 1fr;
  }

  .filter-actions {
    width: 100%;
    margin-left: 0;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
