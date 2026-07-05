<template>
  <section class="drawing-detail-page">
    <div class="detail-toolbar">
      <el-button :icon="ArrowLeft" @click="router.push('/drawingSearch')">返回</el-button>
      <div class="detail-title">
        <h2>{{ detail.title || detail.drawingName || detail.drawingCode || '图纸详情' }}</h2>
        <p>{{ [detail.drawingCode, detail.projectName, detail.version].filter(Boolean).join(' / ') }}</p>
      </div>
    </div>

    <div class="detail-shell">
      <section class="pdf-pane">
        <div class="pdf-toolbar">
          <el-button :icon="Minus" circle @click="zoom(-0.1)" />
          <span>{{ Math.round(pdf.scale * 100) }}%</span>
          <el-button :icon="Plus" circle @click="zoom(0.1)" />
          <span v-if="pdf.pageCount">共 {{ pdf.pageCount }} 页</span>
        </div>

        <div ref="pdfScroller" v-loading="pdf.loading" class="pdf-scroller">
          <el-empty v-if="!detail.previewAvailable && !pdf.loading" description="暂无可预览图纸文件" />
          <el-empty v-else-if="pdf.error && !pdf.loading" :description="pdf.error" />
          <div
            v-for="page in pdf.pages"
            :key="page.pageNo"
            :ref="(el) => setPageRef(page.pageNo, el)"
            class="pdf-page"
          >
            <canvas :ref="(el) => setCanvasRef(page.pageNo, el)" />
            <div class="highlight-layer">
              <span
                v-for="(location, index) in highlightsForPage(page.pageNo)"
                :key="`${page.pageNo}-${index}`"
                class="highlight-box"
                :style="highlightStyle(location, page)"
              />
            </div>
          </div>
        </div>
      </section>

      <aside class="info-pane">
        <el-tabs v-model="activeTab" stretch>
          <el-tab-pane label="图纸详情" name="detail">
            <div class="detail-actions">
              <el-button :icon="Download" :disabled="!detail.previewAvailable" type="primary" @click="downloadOriginal">下载</el-button>
            </div>
            <dl class="field-grid">
              <template v-for="field in detailFields" :key="field.label">
                <dt>{{ field.label }}</dt>
                <dd>{{ field.value || '-' }}</dd>
              </template>
            </dl>
            <div v-if="detail.locations?.length" class="location-list">
              <button v-for="(location, index) in detail.locations" :key="index" type="button" @click="jumpToLocation(location)">
                {{ location.label || `第 ${location.pageNo} 页定位` }}
              </button>
            </div>
          </el-tab-pane>

          <el-tab-pane label="专业问答" name="qa">
            <div class="qa-panel">
              <el-button :icon="Tickets" @click="openTemplateDialog">查询语言模板</el-button>
              <el-input
                v-model="qa.question"
                :rows="5"
                maxlength="2000"
                show-word-limit
                type="textarea"
                placeholder="请输入针对当前图纸的专业问题"
              />
              <el-button :icon="Promotion" :loading="qa.submitting" type="primary" @click="submitQa">发送</el-button>

              <div v-if="qa.messages.length" class="qa-messages">
                <article v-for="message in qa.messages" :key="message.id" :class="['qa-message', message.role]">
                  <p>{{ message.content }}</p>
                  <div v-if="message.locations?.length" class="answer-links">
                    <button v-for="(location, index) in message.locations" :key="index" type="button" @click="jumpToLocation(location)">
                      {{ location.label || `查看第 ${location.pageNo} 页相关区域` }}
                    </button>
                  </div>
                </article>
              </div>

              <section class="qa-history">
                <div class="qa-history-heading">
                  <h3>问答历史</h3>
                  <el-button :icon="Refresh" text type="primary" :loading="qa.historyLoading" @click="loadQaHistory">刷新</el-button>
                </div>
                <div v-loading="qa.historyLoading" class="qa-history-list">
                  <el-empty v-if="!qa.historyLoading && !qa.history.length" description="暂无当前图纸问答历史" />
                  <article v-for="item in qa.history" :key="item.qaRecordId" class="qa-history-item">
                    <header>
                      <strong>{{ item.question }}</strong>
                      <span>{{ formatQaTime(item.createdAt) }}</span>
                    </header>
                    <p :class="{ muted: item.status !== 'success' }">
                      {{ item.status === 'success' ? item.answer || '未返回专业解答' : professionalQaErrorMessage(item.errorMessage) }}
                    </p>
                    <div class="qa-history-actions">
                      <el-button link type="primary" @click="reuseHistoryQuestion(item)">再次提问</el-button>
                      <button
                        v-for="(location, index) in item.locations || []"
                        :key="index"
                        type="button"
                        @click="jumpToLocation(location)"
                      >
                        {{ location.label || `查看第 ${location.pageNo} 页相关区域` }}
                      </button>
                    </div>
                  </article>
                </div>
              </section>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </div>
  </section>

  <el-dialog v-model="templateDialog.visible" title="查询语言模板" width="620px">
    <el-table v-loading="templateDialog.loading" :data="templateDialog.records" border>
      <el-table-column prop="itemName" label="模板名称" width="180" />
      <el-table-column prop="itemValue" label="模板内容" min-width="260" show-overflow-tooltip />
      <el-table-column label="操作" width="90">
        <template #default="{ row }">
          <el-button link type="primary" @click="useTemplate(row)">引用</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as pdfjsLib from 'pdfjs-dist'
import pdfjsWorker from 'pdfjs-dist/build/pdf.worker.mjs?url'
import { ArrowLeft, Download, Minus, Plus, Promotion, Refresh, Tickets } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { drawingSearchApi } from '../api'
import { createPdfDocumentSource, keepPdfDocumentRaw } from '../pdfPreview'
import { professionalQaErrorMessage } from '../qaErrorMessage'

pdfjsLib.GlobalWorkerOptions.workerSrc = pdfjsWorker

const route = useRoute()
const router = useRouter()
const knowledgeItemId = computed(() => route.params.knowledgeItemId)
const activeTab = ref('detail')
const detail = reactive({})
const pdfScroller = ref(null)
const pdf = reactive({ loading: false, error: '', doc: null, pageCount: 0, scale: 1.2, pages: [] })
const pageRefs = new Map()
const canvasRefs = new Map()
const activeHighlights = ref([])
const templateDialog = reactive({ visible: false, loading: false, records: [] })
const qa = reactive({ question: '', submitting: false, messages: [], history: [], historyLoading: false })
let pollTimer = null

const detailFields = computed(() => [
  { label: '所属系统', value: detail.systemCode },
  { label: '来源库', value: detail.systemSource },
  { label: '图纸标题', value: detail.title },
  { label: '图纸编码', value: detail.drawingCode },
  { label: '图纸名称', value: detail.drawingName },
  { label: '项目名称', value: detail.projectName },
  { label: '合同编号', value: detail.contractNo },
  { label: '专业编码', value: detail.professionalCode },
  { label: '专业名称', value: detail.disciplineName },
  { label: '版本', value: detail.version },
  { label: '发布日期', value: detail.publishDate },
  { label: '有效状态', value: detail.effectiveStatus },
  { label: '审核状态', value: detail.reviewStatus },
  { label: '作者', value: detail.author },
  { label: '关键词', value: detail.keywords },
  { label: '摘要', value: detail.summary }
])

onMounted(async () => {
  if (!isValidKnowledgeItemId()) {
    ElMessage.error('图纸标识无效，请从图纸快查结果重新进入')
    router.replace('/drawingSearch')
    return
  }
  await loadDetail()
  await loadQaHistory()
  await jumpToRouteLocation()
})

onBeforeUnmount(() => {
  if (pollTimer) window.clearTimeout(pollTimer)
})

async function loadDetail() {
  try {
    const response = await drawingSearchApi.detail(knowledgeItemId.value)
    Object.assign(detail, response.data || {})
    if (detail.previewAvailable) {
      await loadPdf()
    }
  } catch (error) {
    console.error('加载图纸详情失败', error)
    ElMessage.error('加载图纸详情失败')
  }
}

async function loadPdf() {
  pdf.loading = true
  pdf.error = ''
  try {
    const response = await drawingSearchApi.preview(knowledgeItemId.value)
    pdf.doc = keepPdfDocumentRaw(await pdfjsLib.getDocument(await createPdfDocumentSource(response)).promise)
    pdf.pageCount = pdf.doc.numPages
    pdf.pages = Array.from({ length: pdf.pageCount }, (_, index) => ({ pageNo: index + 1, width: 0, height: 0 }))
    await nextTick()
    await renderPages()
  } catch (error) {
    console.error('加载 PDF 失败', error)
    pdf.error = 'PDF 预览加载失败'
  } finally {
    pdf.loading = false
  }
}

async function renderPages() {
  if (!pdf.doc) return
  for (const pageState of pdf.pages) {
    const page = await pdf.doc.getPage(pageState.pageNo)
    const viewport = page.getViewport({ scale: pdf.scale })
    const canvas = canvasRefs.get(pageState.pageNo)
    if (!canvas) continue
    const context = canvas.getContext('2d')
    canvas.width = viewport.width
    canvas.height = viewport.height
    pageState.width = viewport.width
    pageState.height = viewport.height
    pageState.baseWidth = viewport.width / pdf.scale
    pageState.baseHeight = viewport.height / pdf.scale
    await page.render({ canvasContext: context, viewport }).promise
  }
}

function setPageRef(pageNo, el) {
  if (el) pageRefs.set(pageNo, el)
}

function setCanvasRef(pageNo, el) {
  if (el) canvasRefs.set(pageNo, el)
}

function highlightsForPage(pageNo) {
  return activeHighlights.value.filter((location) => Number(location.pageNo) === Number(pageNo))
}

function highlightStyle(location, page) {
  const sx = page.width / (Number(page.baseWidth) || page.width || 1)
  const sy = page.height / (Number(page.baseHeight) || page.height || 1)
  return {
    left: `${Number(location.x || 0) * sx}px`,
    top: `${Number(location.y || 0) * sy}px`,
    width: `${Number(location.width || 0) * sx}px`,
    height: `${Number(location.height || 0) * sy}px`
  }
}

async function zoom(delta) {
  pdf.scale = Math.max(0.7, Math.min(2, Number((pdf.scale + delta).toFixed(1))))
  await renderPages()
}

function jumpToLocation(location) {
  activeHighlights.value = [location]
  const page = pageRefs.get(Number(location.pageNo))
  page?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function jumpToRouteLocation() {
  const location = routeLocation()
  if (!location) return
  activeTab.value = 'detail'
  await nextTick()
  jumpToLocation(location)
}

function routeLocation() {
  if (!route.query.pageNo) return null
  return {
    label: textQuery(route.query.label),
    pageNo: Number(route.query.pageNo),
    x: textQuery(route.query.x) || '0',
    y: textQuery(route.query.y) || '0',
    width: textQuery(route.query.width) || '0',
    height: textQuery(route.query.height) || '0',
    locateText: textQuery(route.query.locateText)
  }
}

function textQuery(value) {
  return Array.isArray(value) ? value[0] : value
}

async function openTemplateDialog() {
  templateDialog.visible = true
  templateDialog.loading = true
  try {
    const response = await drawingSearchApi.professionalTemplates()
    templateDialog.records = response.data || []
  } catch (error) {
    console.error('加载专业问答模板失败', error)
    ElMessage.error('加载专业问答模板失败')
  } finally {
    templateDialog.loading = false
  }
}

function useTemplate(row) {
  qa.question = row.itemValue || row.itemName || ''
  templateDialog.visible = false
}

async function loadQaHistory() {
  if (!isValidKnowledgeItemId()) {
    qa.history = []
    return
  }
  qa.historyLoading = true
  try {
    const response = await drawingSearchApi.qaHistory(knowledgeItemId.value)
    qa.history = response.data || []
  } catch (error) {
    console.error('加载专业问答历史失败', error)
    ElMessage.error('加载专业问答历史失败')
  } finally {
    qa.historyLoading = false
  }
}

function isValidKnowledgeItemId() {
  const value = Array.isArray(knowledgeItemId.value) ? knowledgeItemId.value[0] : knowledgeItemId.value
  return /^\d+$/.test(String(value || ''))
}

function reuseHistoryQuestion(item) {
  qa.question = item.question || ''
}

function formatQaTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

async function submitQa() {
  if (!qa.question.trim()) {
    ElMessage.warning('请输入专业问题')
    return
  }
  qa.submitting = true
  const question = qa.question.trim()
  qa.messages.push({ id: `q-${Date.now()}`, role: 'question', content: question })
  qa.messages.push({ id: `thinking-${Date.now()}`, role: 'answer', content: '正在思考中', pending: true })
  try {
    const response = await drawingSearchApi.submitQa(knowledgeItemId.value, { question })
    qa.question = ''
    pollQa(response.data.taskId)
  } catch (error) {
    console.error('提交专业问答失败', error)
    replacePendingAnswer('专业问答生成失败，请稍后重试。')
    qa.submitting = false
  }
}

async function pollQa(taskId) {
  try {
    const response = await drawingSearchApi.pollQa(taskId)
    const data = response.data || {}
    if (data.status === 'processing') {
      pollTimer = window.setTimeout(() => pollQa(taskId), 2000)
      return
    }
    if (data.status === 'success') {
      replacePendingAnswer(data.answer || '未返回专业解答', data.locations || [])
    } else {
      replacePendingAnswer(professionalQaErrorMessage(data.errorMessage))
    }
    await loadQaHistory()
    qa.submitting = false
  } catch (error) {
    console.error('轮询专业问答失败', error)
    replacePendingAnswer('专业问答生成失败，请稍后重试。')
    qa.submitting = false
  }
}

function replacePendingAnswer(content, locations = []) {
  const pending = [...qa.messages].reverse().find((message) => message.pending)
  if (pending) {
    pending.content = content
    pending.locations = locations
    pending.pending = false
  } else {
    qa.messages.push({ id: `a-${Date.now()}`, role: 'answer', content, locations })
  }
}

async function downloadOriginal() {
  try {
    const blob = await drawingSearchApi.download(knowledgeItemId.value)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${detail.drawingCode || detail.title || 'drawing'}.pdf`
    link.click()
    URL.revokeObjectURL(url)
  } catch (error) {
    console.error('下载图纸失败', error)
    ElMessage.error('下载图纸失败')
  }
}
</script>

<style scoped>
.drawing-detail-page {
  min-height: calc(100dvh - 72px);
}

.detail-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.detail-title h2 {
  margin: 0;
  font-size: 18px;
}

.detail-title p {
  margin: 3px 0 0;
  color: #667085;
  font-size: 13px;
}

.detail-shell {
  display: grid;
  min-height: calc(100dvh - 140px);
  grid-template-columns: minmax(0, 1fr) 420px;
  gap: 12px;
}

.pdf-pane,
.info-pane {
  min-width: 0;
  border: 1px solid #dbe7f6;
  background: #fff;
}

.pdf-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 44px;
  padding: 0 12px;
  border-bottom: 1px solid #dbe7f6;
  color: #52637a;
}

.pdf-scroller {
  height: calc(100dvh - 184px);
  overflow: auto;
  padding: 16px;
  background: #eef2f7;
}

.pdf-page {
  position: relative;
  width: fit-content;
  margin: 0 auto 16px;
  background: #fff;
  box-shadow: 0 2px 10px rgba(23, 32, 51, 0.14);
}

.pdf-page canvas {
  display: block;
}

.highlight-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.highlight-box {
  position: absolute;
  border: 2px solid #f59e0b;
  background: rgba(245, 158, 11, 0.18);
}

.info-pane {
  padding: 0 14px 14px;
  overflow: auto;
}

.detail-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 10px;
}

.field-grid {
  display: grid;
  grid-template-columns: 92px minmax(0, 1fr);
  gap: 8px 10px;
  margin: 0;
  font-size: 14px;
}

.field-grid dt {
  color: #667085;
}

.field-grid dd {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
}

.location-list,
.answer-links {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.location-list button,
.answer-links button {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid #b8d4f0;
  border-radius: 6px;
  color: #1677c9;
  background: #f5faff;
  cursor: pointer;
  text-align: left;
}

.qa-panel {
  display: grid;
  gap: 10px;
}

.qa-messages {
  display: grid;
  gap: 10px;
}

.qa-message {
  padding: 10px;
  border-radius: 6px;
  line-height: 1.6;
}

.qa-message p {
  margin: 0;
  white-space: pre-wrap;
}

.qa-message.question {
  background: #eef6ff;
}

.qa-message.answer {
  background: #f7f8fb;
}

.qa-history {
  display: grid;
  gap: 8px;
  padding-top: 6px;
  border-top: 1px solid #edf2f7;
}

.qa-history-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.qa-history-heading h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}

.qa-history-list {
  display: grid;
  min-height: 90px;
  gap: 10px;
}

.qa-history-item {
  display: grid;
  gap: 8px;
  padding: 10px;
  border: 1px solid #e1eaf5;
  border-radius: 6px;
  background: #fbfdff;
}

.qa-history-item header {
  display: grid;
  gap: 4px;
}

.qa-history-item strong {
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
}

.qa-history-item span {
  color: #8a98aa;
  font-size: 12px;
}

.qa-history-item p {
  margin: 0;
  color: #344054;
  line-height: 1.6;
  white-space: pre-wrap;
}

.qa-history-item p.muted {
  color: #8a98aa;
}

.qa-history-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.qa-history-actions button:not(.el-button) {
  padding: 0;
  border: 0;
  color: #1677c9;
  background: transparent;
  cursor: pointer;
}

@media (max-width: 1100px) {
  .detail-shell {
    grid-template-columns: 1fr;
  }

  .pdf-scroller {
    height: 62dvh;
  }
}
</style>
