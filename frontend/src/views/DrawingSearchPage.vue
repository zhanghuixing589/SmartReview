<template>
  <section class="search-page">
    <div class="breadcrumb">图纸智能快查</div>

    <el-input
      v-model="queryText"
      :rows="5"
      maxlength="1000"
      show-word-limit
      type="textarea"
      placeholder="请输入图纸查询问题，例如：主泵冷却系统布置图"
      class="query-input"
      @keyup.ctrl.enter="searchDrawings"
    />

    <div class="action-row">
      <div class="left-actions">
        <el-button :icon="Tickets" @click="openTemplateDialog">查询语言模板</el-button>
        <el-button :icon="Search" :loading="searchState.loading" type="primary" @click="searchDrawings">查询</el-button>
        <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
        <el-button :icon="Star" @click="openFavoritesDialog">我的收藏</el-button>
        <el-button :icon="Clock" @click="openHistoryDialog">历史记录</el-button>
      </div>
      <div v-if="hasSearched" class="summary">
        一共找到 {{ searchState.total }} 份图纸，耗时：{{ formatDuration(searchState.durationMs) }}
      </div>
    </div>

    <el-empty v-if="hasSearched && !searchState.records.length && !searchState.loading" description="未找到相关图纸" />

    <div v-if="searchState.records.length" class="result-grid">
      <article
        v-for="item in searchState.records"
        :key="item.resultId || item.knowledgeItemId"
        class="result-card"
        tabindex="0"
        @click="openDetail(item)"
        @keyup.enter="openDetail(item)"
      >
        <button class="favorite-btn" type="button" :title="item.favorite ? '取消收藏' : '收藏'" @click.stop="toggleFavorite(item)">
          <el-icon :class="{ active: item.favorite }"><StarFilled /></el-icon>
        </button>
        <div class="score-line">
          <el-progress :percentage="scoreNumber(item.relevanceScore)" :show-text="false" />
          <span>{{ scoreNumber(item.relevanceScore).toFixed(2) }}%</span>
        </div>
        <h3>{{ item.title || item.drawingName || item.drawingCode || '未命名图纸' }}</h3>
        <p>{{ [item.drawingCode, item.projectName, item.version, item.professionalCode].filter(Boolean).join(' / ') }}</p>
        <div v-if="item.locations?.length" class="location-actions">
          <button
            v-for="(location, index) in item.locations"
            :key="index"
            type="button"
            @click.stop="openDetail(item, location)"
          >
            {{ location.label || `第 ${location.pageNo} 页相关区域` }}
          </button>
        </div>
      </article>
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

  <el-dialog v-model="historyDialog.visible" title="历史记录" width="760px" class="lookup-dialog">
    <div class="history-filter">
      <el-input v-model="historyDialog.keyword" clearable placeholder="历史查询文本" @keyup.enter="loadHistory" />
      <div class="period-tabs">
        <el-button
          v-for="option in periodOptions"
          :key="option.value"
          :type="historyDialog.period === option.value ? 'primary' : 'default'"
          @click="setHistoryPeriod(option.value)"
        >
          {{ option.label }}
        </el-button>
      </div>
      <el-button :icon="Search" type="primary" @click="loadHistory">搜索</el-button>
    </div>
    <el-table
      ref="historyTableRef"
      v-loading="historyDialog.loading"
      :data="historyDialog.records"
      class="lookup-table"
      @selection-change="handleHistorySelectionChange"
    >
      <el-table-column type="selection" width="52" />
      <el-table-column prop="createdAt" label="历史查询时间" width="210">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="queryText" label="历史查询文本" min-width="250" show-overflow-tooltip />
      <el-table-column prop="resultCount" label="结果数量" width="130" align="center" />
    </el-table>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="historyDialog.visible = false">返回</el-button>
        <el-button type="primary" :disabled="!historyDialog.selected" @click="reuseSelectedHistory">引用</el-button>
      </div>
    </template>
  </el-dialog>

  <el-dialog v-model="favoriteDialog.visible" title="我的收藏" width="980px" class="lookup-dialog favorite-dialog">
    <div class="favorite-filter">
      <el-input v-model="favoriteDialog.filters.drawingCode" clearable placeholder="图纸编号" />
      <el-input v-model="favoriteDialog.filters.drawingName" clearable placeholder="图纸名称" />
      <el-input v-model="favoriteDialog.filters.drawingType" clearable placeholder="图纸类型" />
      <el-input v-model="favoriteDialog.filters.creator" clearable placeholder="创建者" />
      <el-button :icon="Search" type="primary" @click="filterFavorites">搜索</el-button>
    </div>
    <el-table v-loading="favoriteDialog.loading" :data="favoriteDialog.filteredRecords" class="lookup-table">
      <el-table-column type="selection" width="42" />
      <el-table-column prop="drawingCode" label="图纸编号" width="130" show-overflow-tooltip />
      <el-table-column label="图纸名称" min-width="170" show-overflow-tooltip>
        <template #default="{ row }">{{ row.drawingName || row.title || '-' }}</template>
      </el-table-column>
      <el-table-column label="图纸类型" width="110">
        <template #default="{ row }">{{ row.professionalCode || row.version || '-' }}</template>
      </el-table-column>
      <el-table-column prop="projectName" label="项目名" min-width="130" show-overflow-tooltip />
      <el-table-column label="创建者" width="100">
        <template #default="{ row }">{{ row.author || '-' }}</template>
      </el-table-column>
      <el-table-column label="文件大小" width="95" align="center">
        <template #default="{ row }">{{ row.fileSize || '-' }}</template>
      </el-table-column>
      <el-table-column label="页数" width="72" align="center">
        <template #default="{ row }">{{ row.pageCount || '-' }}</template>
      </el-table-column>
      <el-table-column label="关键词标签" width="120">
        <template #default="{ row }">
          <el-tag v-if="firstKeyword(row)" size="small" type="primary">{{ firstKeyword(row) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">预览</el-button>
          <el-button link type="primary" @click="downloadFavorite(row)">下载</el-button>
          <el-button link type="danger" @click="toggleFavorite(row)">取消收藏</el-button>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="favoriteDialog.visible = false">返回</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { nextTick, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, Refresh, Search, Star, StarFilled, Tickets } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { drawingSearchApi } from '../api'

const router = useRouter()
const queryText = ref('')
const hasSearched = ref(false)
const searchState = reactive({ loading: false, taskId: null, total: 0, durationMs: 0, records: [] })
const templateDialog = reactive({ visible: false, loading: false, records: [] })
const historyTableRef = ref(null)
const historySelectionChanging = ref(false)
const periodOptions = [
  { label: '周', value: 'week' },
  { label: '月', value: 'month' },
  { label: '季', value: 'quarter' },
  { label: '年', value: 'year' }
]
const historyDialog = reactive({ visible: false, loading: false, keyword: '', period: 'year', records: [], selected: null })
const favoriteDialog = reactive({
  visible: false,
  loading: false,
  records: [],
  filteredRecords: [],
  filters: {
    drawingCode: '',
    drawingName: '',
    drawingType: '',
    creator: ''
  }
})

async function searchDrawings() {
  if (!queryText.value.trim()) {
    ElMessage.warning('请输入查询语言')
    return
  }
  searchState.loading = true
  hasSearched.value = true
  try {
    const response = await drawingSearchApi.search({ queryText: queryText.value.trim() })
    applySearchResponse(response.data)
  } catch (error) {
    console.error('图纸查询失败', error)
    ElMessage.error('图纸查询失败')
  } finally {
    searchState.loading = false
  }
}

function resetSearch() {
  queryText.value = ''
  hasSearched.value = false
  applySearchResponse({ taskId: null, total: 0, durationMs: 0, records: [] })
}

async function openTemplateDialog() {
  templateDialog.visible = true
  templateDialog.loading = true
  try {
    const response = await drawingSearchApi.templates()
    templateDialog.records = response.data || []
  } catch (error) {
    console.error('加载查询语言模板失败', error)
    ElMessage.error('加载查询语言模板失败')
  } finally {
    templateDialog.loading = false
  }
}

function useTemplate(row) {
  queryText.value = row.itemValue || row.itemName || ''
  templateDialog.visible = false
}

async function openHistoryDialog() {
  historyDialog.visible = true
  await loadHistory()
}

function setHistoryPeriod(period) {
  historyDialog.period = period
  loadHistory()
}

async function loadHistory() {
  historyDialog.loading = true
  try {
    const response = await drawingSearchApi.history({
      keyword: historyDialog.keyword || undefined,
      period: historyDialog.period || undefined
    })
    historyDialog.records = response.data || []
    historyDialog.selected = null
  } catch (error) {
    console.error('加载历史记录失败', error)
    ElMessage.error('加载历史记录失败')
  } finally {
    historyDialog.loading = false
  }
}

function handleHistorySelectionChange(selection) {
  if (historySelectionChanging.value) return
  const selected = selection[selection.length - 1] || null
  historyDialog.selected = selected
  if (selection.length > 1) {
    historySelectionChanging.value = true
    nextTick(() => {
      historyTableRef.value?.clearSelection()
      if (selected) {
        historyTableRef.value?.toggleRowSelection(selected, true)
      }
      historySelectionChanging.value = false
    })
  }
}

function reuseSelectedHistory() {
  if (!historyDialog.selected) {
    ElMessage.warning('请选择一条历史记录')
    return
  }
  reuseHistory(historyDialog.selected)
}

async function reuseHistory(row) {
  try {
    const response = await drawingSearchApi.historyResults(row.taskId)
    queryText.value = response.data?.queryText || row.queryText || ''
    applySearchResponse(response.data)
    hasSearched.value = true
    historyDialog.visible = false
  } catch (error) {
    console.error('引用历史记录失败', error)
    ElMessage.error('引用历史记录失败')
  }
}

async function openFavoritesDialog() {
  favoriteDialog.visible = true
  favoriteDialog.loading = true
  try {
    const response = await drawingSearchApi.favorites()
    favoriteDialog.records = response.data || []
    filterFavorites()
  } catch (error) {
    console.error('加载收藏失败', error)
    ElMessage.error('加载收藏失败')
  } finally {
    favoriteDialog.loading = false
  }
}

function filterFavorites() {
  const filters = favoriteDialog.filters
  favoriteDialog.filteredRecords = favoriteDialog.records.filter((row) => {
    return includesText(row.drawingCode, filters.drawingCode)
      && includesText(`${row.drawingName || ''} ${row.title || ''}`, filters.drawingName)
      && includesText(`${row.professionalCode || ''} ${row.version || ''}`, filters.drawingType)
      && includesText(row.author, filters.creator)
  })
}

async function toggleFavorite(item) {
  try {
    const response = await drawingSearchApi.toggleFavorite(item.knowledgeItemId)
    const favorited = Boolean(response.data)
    item.favorite = favorited
    searchState.records.forEach((record) => {
      if (record.knowledgeItemId === item.knowledgeItemId) {
        record.favorite = favorited
      }
    })
    favoriteDialog.records = favoriteDialog.records.filter((record) => record.knowledgeItemId !== item.knowledgeItemId || favorited)
    filterFavorites()
  } catch (error) {
    console.error('收藏操作失败', error)
    ElMessage.error('收藏操作失败')
  }
}

async function downloadFavorite(row) {
  try {
    const blob = await drawingSearchApi.download(row.knowledgeItemId)
    downloadBlob(blob, `${row.drawingCode || row.drawingName || row.title || row.knowledgeItemId}`)
  } catch (error) {
    console.error('下载收藏图纸失败', error)
    ElMessage.error(error.message || '下载失败')
  }
}

function openDetail(item, location = null) {
  if (item?.knowledgeItemId) {
    router.push({
      path: `/drawingSearch/detail/${item.knowledgeItemId}`,
      query: location ? locationQuery(location) : {}
    })
  }
}

function locationQuery(location) {
  return {
    pageNo: location.pageNo,
    x: location.x,
    y: location.y,
    width: location.width,
    height: location.height,
    label: location.label,
    locateText: location.locateText
  }
}

function applySearchResponse(data) {
  searchState.taskId = data?.taskId || null
  searchState.total = data?.total || 0
  searchState.durationMs = data?.durationMs || 0
  searchState.records = (data?.records || []).map((item) => ({ ...item }))
}

function scoreNumber(score) {
  const value = Number(score || 0)
  return Number.isFinite(value) ? Math.max(0, Math.min(100, value)) : 0
}

function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function includesText(value, keyword) {
  if (!keyword) return true
  return String(value || '').toLowerCase().includes(String(keyword).trim().toLowerCase())
}

function firstKeyword(row) {
  const raw = row.keywords || row.professionalCode || ''
  return String(raw).split(/[,，\s]+/).find(Boolean) || ''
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

function formatDuration(durationMs) {
  const ms = Number(durationMs || 0)
  const seconds = Math.floor(ms / 1000)
  const millis = String(ms % 1000).padStart(3, '0')
  return `00:00:${String(seconds).padStart(2, '0')}.${millis}`
}
</script>

<style scoped>
.search-page {
  min-height: calc(100dvh - 72px);
  padding: 14px;
  border: 1px solid #dbe7f6;
  background: #fff;
}

.breadcrumb {
  margin-bottom: 10px;
  color: #1677c9;
  font-size: 14px;
}

.query-input {
  margin-bottom: 8px;
}

.action-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.left-actions,
.dialog-filter {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.summary {
  color: #52637a;
  font-size: 14px;
  white-space: nowrap;
}

.result-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(180px, 1fr));
  gap: 10px;
}

.result-card {
  min-height: 136px;
  padding: 14px;
  border-radius: 6px;
  background: #f3f6fb;
  cursor: pointer;
  outline: none;
}

.result-card:hover,
.result-card:focus-visible {
  box-shadow: 0 0 0 2px #1677c9 inset;
}

.favorite-btn {
  width: 28px;
  height: 28px;
  padding: 0;
  border: 0;
  color: #8a939e;
  background: transparent;
  cursor: pointer;
  font-size: 22px;
}

.favorite-btn .active {
  color: #f5a623;
}

.score-line {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 64px;
  align-items: center;
  gap: 12px;
  margin: 8px 0 12px;
  color: #5f6b7a;
}

.result-card h3 {
  margin: 0 0 8px;
  color: #52637a;
  font-size: 16px;
  font-weight: 600;
}

.result-card p {
  margin: 0;
  color: #7a8796;
  font-size: 13px;
  line-height: 1.4;
}

.location-actions {
  display: grid;
  gap: 6px;
  margin-top: 10px;
}

.location-actions button {
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #b8d4f0;
  border-radius: 6px;
  color: #1677c9;
  background: #f8fbff;
  cursor: pointer;
  text-align: left;
  line-height: 1.4;
}

.location-actions button:hover,
.location-actions button:focus-visible {
  border-color: #1677c9;
  outline: none;
}

.dialog-filter {
  margin-bottom: 10px;
}

.dialog-filter .el-input {
  width: 260px;
}

.dialog-filter .el-select {
  width: 150px;
}

.lookup-dialog :deep(.el-dialog__header) {
  margin-right: 0;
  padding: 16px 18px 14px;
  border-bottom: 1px solid #edf1f6;
}

.lookup-dialog :deep(.el-dialog__title) {
  color: #172033;
  font-size: 16px;
  font-weight: 700;
}

.lookup-dialog :deep(.el-dialog__body) {
  padding: 16px 16px 0;
}

.lookup-dialog :deep(.el-dialog__footer) {
  padding: 14px 16px 16px;
  border-top: 1px solid #edf1f6;
}

.history-filter,
.favorite-filter {
  display: grid;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
}

.history-filter {
  grid-template-columns: minmax(260px, 1fr) auto auto;
}

.favorite-filter {
  grid-template-columns: repeat(4, minmax(120px, 1fr)) auto;
}

.period-tabs {
  display: inline-flex;
  gap: 8px;
}

.period-tabs :deep(.el-button) {
  min-width: 38px;
  margin-left: 0;
}

.lookup-table {
  width: 100%;
  --el-table-header-bg-color: #f6f8fb;
  --el-table-header-text-color: #4f5f74;
  --el-table-row-hover-bg-color: #f7fbff;
}

.lookup-table :deep(.el-table__header th) {
  height: 40px;
  font-weight: 700;
}

.lookup-table :deep(.el-table__row) {
  height: 38px;
}

.lookup-table :deep(.el-table__cell) {
  padding: 7px 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 1500px) {
  .result-grid {
    grid-template-columns: repeat(4, minmax(180px, 1fr));
  }
}

@media (max-width: 1160px) {
  .result-grid {
    grid-template-columns: repeat(3, minmax(180px, 1fr));
  }
}

@media (max-width: 860px) {
  .action-row {
    align-items: stretch;
    flex-direction: column;
  }

  .summary {
    white-space: normal;
  }

  .result-grid {
    grid-template-columns: 1fr;
  }

  .history-filter,
  .favorite-filter {
    grid-template-columns: 1fr;
  }

  .period-tabs {
    flex-wrap: wrap;
  }
}
</style>
