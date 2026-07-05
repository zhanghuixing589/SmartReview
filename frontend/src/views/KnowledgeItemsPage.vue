<template>
  <section class="page-panel">
    <div class="breadcrumb">知识库管理 / <strong>知识条目管理</strong></div>

    <div class="query-grid">
      <el-form-item label="知识条目类型">
        <el-select v-model="query.knowledgeType" clearable placeholder="请选择">
          <el-option
            v-for="option in knowledgeTypeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="文件名">
        <el-input v-model="query.keyword" clearable placeholder="请输入" @keyup.enter="loadItems" />
      </el-form-item>
      <el-form-item label="开始时间">
        <el-date-picker v-model="query.startDate" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="结束时间">
        <el-date-picker v-model="query.endDate" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <div class="query-actions">
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
        <el-button :icon="Search" type="primary" @click="loadItems">查询</el-button>
      </div>
    </div>

    <div class="toolbar">
      <el-button :icon="Plus" type="primary" @click="openItemDialog()">新增</el-button>
      <el-button :icon="Delete" type="danger" :disabled="!selectedRows.length" @click="removeSelected">删除</el-button>
      <el-button :icon="Download" @click="exportItems">导出</el-button>
      <el-button :icon="Upload" @click="chooseMetadataImportFile">批量导入条目信息</el-button>
      <el-button :icon="Upload" @click="openBatchTypeDialog">批量导入文件</el-button>
    </div>

    <input ref="metadataImportInput" accept=".xlsx" class="hidden-input" type="file" @change="handleMetadataImportFile" />
    <input
      ref="batchFileInput"
      multiple
      accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.jpg,.png,.dwg"
      class="hidden-input"
      type="file"
      @change="handleBatchFileSelection"
    />

    <el-table
      v-loading="items.loading"
      :data="items.records"
      border
      class="data-table"
      @selection-change="selectedRows = $event"
    >
      <el-table-column type="selection" width="42" />
      <el-table-column type="index" label="序号" width="70" />
      <el-table-column prop="knowledgeType" label="知识条目类型" min-width="120">
        <template #default="{ row }">{{ typeLabel(row.knowledgeType) }}</template>
      </el-table-column>
      <el-table-column prop="drawingCode" label="图纸编码" min-width="120" />
      <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
      <el-table-column prop="securityLevel" label="密级" width="90" />
      <el-table-column prop="version" label="版本" width="100" />
      <el-table-column prop="publishDate" label="发版日期" width="120" />
      <el-table-column prop="fileExt" label="文件类型" width="100">
        <template #default="{ row }">{{ row.fileExt || fileExt(row.fileName) || '-' }}</template>
      </el-table-column>
      <el-table-column prop="professionalCode" label="专业代码" width="120" />
      <el-table-column prop="author" label="编写人" width="130" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="previewItem(row)">预览</el-button>
          <el-button link type="primary" @click="openItemDialog(row)">条目信息</el-button>
          <el-button link type="primary" @click="removeItem(row)">删除</el-button>
          <el-button link type="primary" @click="downloadItem(row)">下载</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="items.pageNo"
      v-model:page-size="items.pageSize"
      :page-sizes="[10, 20, 50]"
      :total="items.total"
      layout="total, sizes, prev, pager, next, jumper"
      class="pager"
      @current-change="loadItems"
      @size-change="handlePageSizeChange"
    />
  </section>

  <el-dialog v-model="itemDialog.visible" :title="itemDialog.form.id ? '编辑条目信息' : '新增知识条目'" width="760px">
    <el-form :model="itemDialog.form" label-position="top">
      <div class="form-grid">
        <el-form-item label="知识条目类型" required>
          <el-select v-model="itemDialog.form.knowledgeType" placeholder="请选择">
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
        <el-form-item label="图纸编码" required>
          <el-input v-model="itemDialog.form.drawingCode" maxlength="100" />
        </el-form-item>
        <el-form-item label="图纸名称">
          <el-input v-model="itemDialog.form.drawingName" maxlength="255" />
        </el-form-item>
        <el-form-item label="项目名称">
          <el-input v-model="itemDialog.form.projectName" maxlength="255" />
        </el-form-item>
        <el-form-item label="版本" required>
          <el-input v-model="itemDialog.form.version" maxlength="50" />
        </el-form-item>
        <el-form-item label="发版日期">
          <el-date-picker v-model="itemDialog.form.publishDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="专业代码">
          <el-input v-model="itemDialog.form.professionalCode" maxlength="100" />
        </el-form-item>
        <el-form-item label="编写人">
          <el-input v-model="itemDialog.form.author" maxlength="100" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="itemDialog.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </div>
      <el-form-item label="关键词" required>
        <el-input v-model="itemDialog.form.keywords" maxlength="500" placeholder="请用英文逗号隔开"/>
      </el-form-item>
      <el-form-item label="摘要">
        <el-input v-model="itemDialog.form.summary" :rows="3" type="textarea" />
      </el-form-item>
      <el-form-item label="当前文件">
        <el-upload
          v-model:file-list="fileList"
          :auto-upload="false"
          :limit="1"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          drag
          class="file-upload"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        </el-upload>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="itemDialog.visible = false">返回</el-button>
      <el-button :loading="itemDialog.saving" type="primary" @click="saveItem">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="batchTypeDialog.visible" title="选择知识条目类型" width="420px">
    <el-select v-model="batchTypeDialog.knowledgeType" placeholder="请选择类型" class="full-width">
      <el-option
        v-for="option in knowledgeTypeOptions"
        :key="option.value"
        :label="option.label"
        :value="option.value"
      />
    </el-select>
    <template #footer>
      <el-button @click="batchTypeDialog.visible = false">取消</el-button>
      <el-button type="primary" :disabled="!batchTypeDialog.knowledgeType" @click="chooseBatchFiles">上传文件</el-button>
    </template>
  </el-dialog>

  <el-dialog
    v-model="batchUploadDialog.visible"
    title="上传文件"
    width="860px"
    :close-on-click-modal="!batchUploadDialog.uploading"
    @closed="handleBatchUploadClosed"
  >
    <el-table :data="batchUploadDialog.files" border class="upload-table">
      <el-table-column prop="fileName" label="文件名" min-width="190" show-overflow-tooltip />
      <el-table-column prop="fileExt" label="文件格式" width="90" />
      <el-table-column prop="uploadTime" label="上传时间" width="175">
        <template #default="{ row }">{{ row.uploadTime || (row.status === '上传中' ? '上传中' : '-') }}</template>
      </el-table-column>
      <el-table-column label="上传进度" width="150">
        <template #default="{ row }">
          <el-progress :percentage="row.progress || 0" :status="progressStatus(row)" />
        </template>
      </el-table-column>
      <el-table-column label="上传状态" width="110">
        <template #default="{ row }">
          <span :class="statusClass(row.status)">{{ row.status }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="失败原因" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作" width="80">
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            :disabled="row.status === '上传中'"
            @click="removeUploadRow(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <el-button :disabled="batchUploadDialog.uploading" @click="cancelBatchUpload">取消</el-button>
      <el-button
        type="primary"
        :loading="batchUploadDialog.saving"
        :disabled="!canSaveBatchUpload"
        @click="saveBatchUploadedFiles"
      >
        保存
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="previewDialog.visible" :title="previewDialog.title" width="860px" @closed="releasePreviewUrl">
    <div v-loading="previewDialog.loading" class="preview-body">
      <iframe v-if="previewDialog.kind === 'pdf'" :src="previewDialog.url" class="preview-frame" />
      <img v-else-if="previewDialog.kind === 'image'" :src="previewDialog.url" class="preview-image" alt="文件预览" />
      <pre v-else-if="previewDialog.kind === 'text'" class="preview-text">{{ previewDialog.text }}</pre>
      <el-empty v-else :description="previewDialog.message" />
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { Delete, Download, Plus, Refresh, Search, Upload, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { knowledgeApi } from '../api'

const knowledgeTypeOptions = [
  { value: 'drawing', label: '图纸库' },
  { value: 'procedure_rule', label: '程序生效准则' },
  { value: 'law_rule', label: '法律法规' },
  { value: 'conflict_case', label: '冲突案例' }
]

const query = reactive({ knowledgeType: '', keyword: '', startDate: '', endDate: '' })
const items = reactive({ loading: false, exporting: false, pageNo: 1, pageSize: 10, total: 0, records: [] })
const itemDialog = reactive({ visible: false, saving: false, enabled: true, form: blankItem() })
const batchTypeDialog = reactive({ visible: false, knowledgeType: '' })
const batchUploadDialog = reactive({ visible: false, uploading: false, saving: false, knowledgeType: '', files: [] })
const previewDialog = reactive({ visible: false, loading: false, title: '文件预览', kind: '', url: '', text: '', message: '' })
const selectedRows = ref([])
const fileList = ref([])
const selectedFile = ref(null)
const metadataImportInput = ref(null)
const batchFileInput = ref(null)
const allowedBatchExts = new Set(['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'jpg', 'png', 'dwg'])
const maxBatchFileSize = 200 * 1024 * 1024
const maxBatchFiles = 50

const canSaveBatchUpload = computed(() => {
  return batchUploadDialog.files.length > 0
    && !batchUploadDialog.saving
    && !batchUploadDialog.files.some((row) => row.status === '待上传' || row.status === '上传中')
    && batchUploadDialog.files.some((row) => row.status === '上传成功')
})

loadItems()

async function loadItems() {
  items.loading = true
  try {
    const result = await knowledgeApi.list({
      knowledgeType: query.knowledgeType || undefined,
      keyword: query.keyword || undefined,
      startDate: query.startDate || undefined,
      endDate: query.endDate || undefined,
      pageNo: items.pageNo,
      pageSize: items.pageSize
    })
    items.records = result.data?.records || []
    items.total = result.data?.total || 0
  } catch (error) {
    console.error('加载知识条目失败', error)
    ElMessage.error('加载知识条目失败')
  } finally {
    items.loading = false
  }
}

function resetQuery() {
  query.knowledgeType = ''
  query.keyword = ''
  query.startDate = ''
  query.endDate = ''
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
    const saved = payload.id ? await knowledgeApi.update(payload.id, payload) : await knowledgeApi.create(payload)
    const savedItemId = saved?.data?.id || payload.id
    if (selectedFile.value && savedItemId) {
      const formData = new FormData()
      formData.append('file', selectedFile.value)
      await knowledgeApi.uploadFile(savedItemId, formData)
    }
    itemDialog.visible = false
    ElMessage.success('保存成功')
    loadItems()
  } catch (error) {
    console.error('保存知识条目失败', error)
    ElMessage.error('保存失败')
  } finally {
    itemDialog.saving = false
  }
}

async function removeSelected() {
  await ElMessageBox.confirm(`确认删除已选择的 ${selectedRows.value.length} 条记录？`, '确认操作', { type: 'warning' })
  for (const row of selectedRows.value) {
    await knowledgeApi.remove(row.id)
  }
  ElMessage.success('删除成功')
  loadItems()
}

async function removeItem(row) {
  await ElMessageBox.confirm(`是否删除已选条目：${row.title}？`, '确认操作', { type: 'warning' })
  await knowledgeApi.remove(row.id)
  ElMessage.success('删除成功')
  loadItems()
}

async function exportItems() {
  try {
    const blob = await knowledgeApi.exportItems({
      knowledgeType: query.knowledgeType || undefined,
      keyword: query.keyword || undefined,
      startDate: query.startDate || undefined,
      endDate: query.endDate || undefined
    })
    downloadBlob(blob, `knowledge-items-${new Date().toISOString().slice(0, 10)}.xlsx`)
  } catch (error) {
    console.error('导出失败', error)
    ElMessage.error('导出失败')
  }
}

function chooseMetadataImportFile() {
  metadataImportInput.value.value = ''
  metadataImportInput.value.click()
}

async function handleMetadataImportFile(event) {
  const file = event.target.files?.[0]
  if (!file) return
  try {
    const formData = new FormData()
    formData.append('file', file)
    const response = await knowledgeApi.importItems(formData)
    const data = response.data || {}
    ElMessage.success(`导入完成：成功 ${data.successCount || 0} 条，失败 ${data.failureCount || 0} 条`)
    loadItems()
  } catch (error) {
    console.error('批量导入失败', error)
    ElMessage.error('批量导入失败，请检查 Excel 文件')
  } finally {
    event.target.value = ''
  }
}

function openBatchTypeDialog() {
  batchTypeDialog.knowledgeType = query.knowledgeType || 'drawing'
  batchTypeDialog.visible = true
}

function chooseBatchFiles() {
  if (!batchTypeDialog.knowledgeType) {
    ElMessage.warning('请选择知识条目类型')
    return
  }
  batchFileInput.value.value = ''
  batchFileInput.value.click()
}

async function handleBatchFileSelection(event) {
  const files = Array.from(event.target.files || [])
  if (!files.length) return
  batchTypeDialog.visible = false
  batchUploadDialog.knowledgeType = batchTypeDialog.knowledgeType
  batchUploadDialog.files = buildUploadRows(files)
  batchUploadDialog.visible = true
  event.target.value = ''
  uploadBatchRows()
}

function buildUploadRows(files) {
  const rows = []
  files.slice(0, maxBatchFiles).forEach((file) => {
    const ext = fileExt(file.name).replace('.', '').toLowerCase()
    const row = {
      uid: `${file.name}-${file.size}-${file.lastModified}-${Math.random()}`,
      raw: file,
      fileName: file.name,
      fileExt: ext,
      fileSize: file.size,
      fileId: null,
      knowledgeItemId: null,
      uploadTime: '',
      progress: 0,
      status: '待上传',
      message: ''
    }
    if (!allowedBatchExts.has(ext)) {
      row.status = '上传失败'
      row.message = '文件格式不支持'
    } else if (file.size > maxBatchFileSize) {
      row.status = '上传失败'
      row.message = '文件大小超过 200MB'
    }
    rows.push(row)
  })
  if (files.length > maxBatchFiles) {
    ElMessage.warning(`单次最多上传 ${maxBatchFiles} 个文件，超出部分未加入上传列表`)
  }
  return rows
}

async function uploadBatchRows() {
  batchUploadDialog.uploading = true
  for (const row of batchUploadDialog.files) {
    if (row.status !== '待上传') continue
    row.status = '上传中'
    row.progress = 0
    const formData = new FormData()
    formData.append('knowledgeType', batchUploadDialog.knowledgeType)
    formData.append('files', row.raw)
    try {
      const response = await knowledgeApi.batchUploadFiles(formData, (event) => {
        if (event.total) {
          row.progress = Math.min(99, Math.round((event.loaded / event.total) * 100))
        }
      })
      const result = response.data?.[0]
      Object.assign(row, {
        fileId: result?.fileId || null,
        knowledgeItemId: result?.knowledgeItemId || null,
        uploadTime: formatUploadTime(result?.uploadTime),
        progress: result?.progress ?? 100,
        status: result?.status || '上传成功',
        message: result?.message === '上传成功' ? '' : result?.message || ''
      })
    } catch (error) {
      row.status = '上传失败'
      row.progress = 0
      row.uploadTime = formatUploadTime()
      row.message = error.message || '上传失败'
    }
  }
  batchUploadDialog.uploading = false
}

function removeUploadRow(row) {
  row.status = '已删除'
  row.message = ''
}

function cancelBatchUpload() {
  batchUploadDialog.visible = false
}

function handleBatchUploadClosed() {
  if (!batchUploadDialog.saving) {
    batchUploadDialog.uploading = false
  }
}

async function saveBatchUploadedFiles() {
  batchUploadDialog.saving = true
  try {
    const payload = {
      knowledgeType: batchUploadDialog.knowledgeType,
      files: batchUploadDialog.files
        .filter((row) => row.status !== '已删除')
        .map(({ fileName, fileExt, fileSize, fileId, knowledgeItemId, progress, status, message }) => ({
          fileName,
          fileExt,
          fileSize,
          fileId,
          knowledgeItemId,
          progress,
          status,
          message
        }))
    }
    const response = await knowledgeApi.saveBatchUploadedFiles(payload)
    const data = response.data || {}
    if ((data.successCount || 0) > 0 && (data.failureCount || 0) === 0) {
      ElMessage.success('文件导入成功！')
    } else if ((data.successCount || 0) > 0) {
      ElMessage.warning('部分文件导入成功，失败文件请查看上传结果。')
    } else {
      ElMessage.error('文件导入失败，请查看失败原因。')
    }
    if ((data.successCount || 0) > 0) {
      batchUploadDialog.visible = false
      loadItems()
    }
  } catch (error) {
    console.error('文件保存失败', error)
    ElMessage.error(error.message || '文件导入失败，请查看失败原因。')
  } finally {
    batchUploadDialog.saving = false
  }
}

async function previewItem(row) {
  if (!row.fileId) {
    ElMessage.warning('当前条目未绑定文件')
    return
  }
  releasePreviewUrl()
  previewDialog.visible = true
  previewDialog.loading = true
  previewDialog.title = row.title || '文件预览'
  previewDialog.kind = ''
  previewDialog.text = ''
  try {
    const blob = await knowledgeApi.previewFile(row.id)
    previewDialog.url = URL.createObjectURL(blob)
    if (blob.type.includes('pdf')) {
      previewDialog.kind = 'pdf'
    } else if (blob.type.startsWith('image/')) {
      previewDialog.kind = 'image'
    } else if (blob.type.startsWith('text/')) {
      previewDialog.kind = 'text'
      previewDialog.text = await blob.text()
    } else {
      previewDialog.kind = 'unsupported'
      previewDialog.message = '暂不支持该文件格式在线预览'
    }
  } catch (error) {
    console.error('预览失败', error)
    previewDialog.kind = 'unsupported'
    previewDialog.message = '暂不支持该文件格式在线预览，或文件不存在'
  } finally {
    previewDialog.loading = false
  }
}

async function downloadItem(row) {
  try {
    const response = await knowledgeApi.downloadFile(row.id)
    const blob = response.data
    const fileName = responseFileName(response) || withKnownExtension(row.title || `knowledge-item-${row.id}`, 'xlsx')
    downloadBlob(blob, fileName)
  } catch (error) {
    console.error('下载知识条目文件失败', error)
    ElMessage.error(error.message || '下载失败')
  }
}

function handleFileChange(file) {
  selectedFile.value = file.raw
  fileList.value = [file]
}

function handleFileRemove() {
  selectedFile.value = null
  fileList.value = []
}

function typeLabel(value) {
  return knowledgeTypeOptions.find((option) => option.value === value)?.label || value || '-'
}

function blankItem() {
  return {
    fileId: null,
    knowledgeType: '',
    title: '',
    drawingCode: '',
    drawingName: '',
    projectName: '',
    version: '',
    publishDate: '',
    professionalCode: '',
    author: '',
    keywords: '',
    summary: '',
    status: 1
  }
}

function fileExt(fileName) {
  if (!fileName) return ''
  const index = fileName.lastIndexOf('.')
  return index === -1 ? '' : fileName.slice(index)
}

function formatUploadTime(value) {
  const date = value ? new Date(value) : new Date()
  if (Number.isNaN(date.getTime())) return ''
  const pad = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function statusClass(status) {
  return {
    'status-success': status === '上传成功',
    'status-error': status === '上传失败'
  }
}

function progressStatus(row) {
  if (row.status === '上传成功') return 'success'
  if (row.status === '上传失败') return 'exception'
  return undefined
}

function downloadBlob(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

function responseFileName(response) {
  const disposition = response.headers?.['content-disposition']
  if (!disposition) return ''
  const encodedMatch = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (encodedMatch) {
    return decodeURIComponent(encodedMatch[1])
  }
  const match = disposition.match(/filename="?([^";]+)"?/i)
  return match?.[1] || ''
}

function withKnownExtension(name, ext) {
  if (!name) return ''
  if (!ext) return name
  const suffix = ext.startsWith('.') ? ext : `.${ext}`
  return name.toLowerCase().endsWith(suffix.toLowerCase()) ? name : `${name}${suffix}`
}

function releasePreviewUrl() {
  if (previewDialog.url) {
    URL.revokeObjectURL(previewDialog.url)
    previewDialog.url = ''
  }
}
</script>

<style scoped>
.page-panel {
  min-height: calc(100dvh - 72px);
  padding: 14px;
  border: 1px solid #dbe7f6;
  background: #fff;
}

.breadcrumb {
  margin-bottom: 14px;
  color: #50627a;
  font-size: 14px;
}

.query-grid {
  display: grid;
  grid-template-columns: minmax(180px, 280px) minmax(200px, 1fr) minmax(170px, 260px) minmax(170px, 260px) auto;
  gap: 12px 24px;
  align-items: end;
  margin-bottom: 10px;
}

.query-grid :deep(.el-form-item) {
  margin-bottom: 0;
}

.query-actions,
.toolbar {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.toolbar {
  justify-content: flex-start;
  margin: 8px 0;
}

.data-table {
  width: 100%;
}

.upload-table {
  width: 100%;
}

.status-success {
  color: #1f9d55;
  font-weight: 600;
}

.status-error {
  color: #d93025;
  font-weight: 600;
}

.pager {
  justify-content: flex-end;
  margin-top: 16px;
}

.hidden-input {
  display: none;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 14px;
}

.file-upload {
  width: 100%;
}

.file-upload :deep(.el-upload),
.file-upload :deep(.el-upload-dragger),
.full-width {
  width: 100%;
}

.preview-body {
  min-height: 420px;
}

.preview-frame {
  width: 100%;
  height: 620px;
  border: 1px solid #d8e0ec;
}

.preview-image {
  display: block;
  max-width: 100%;
  max-height: 620px;
  margin: 0 auto;
}

.preview-text {
  min-height: 420px;
  max-height: 620px;
  overflow: auto;
  padding: 14px;
  border: 1px solid #d8e0ec;
  background: #f8fafc;
  white-space: pre-wrap;
}

@media (max-width: 1100px) {
  .query-grid {
    grid-template-columns: 1fr 1fr;
  }

  .query-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 760px) {
  .query-grid,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
