import axios from 'axios'

const TOKEN_KEY = 'smart-review-token'

export const tokenStore = {
  get() {
    return localStorage.getItem(TOKEN_KEY)
  },
  set(token) {
    localStorage.setItem(TOKEN_KEY, token)
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
  }
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  async (response) => {
    const payload = response.data
    if (payload instanceof Blob && payload.type.includes('application/json')) {
      let errorPayload = null
      try {
        errorPayload = JSON.parse(await payload.text())
      } catch (parseError) {
        const error = new Error('文件下载失败')
        error.response = response
        return Promise.reject(error)
      }
      const error = new Error(errorPayload?.message || '文件下载失败')
      error.response = response
      error.payload = errorPayload
      return Promise.reject(error)
    }
    if (payload && typeof payload === 'object' && 'code' in payload && payload.code !== 200) {
      const error = new Error(payload.message || '请求失败')
      error.response = response
      error.payload = payload
      return Promise.reject(error)
    }
    if (response.config?.rawResponse) {
      return response
    }
    return payload
  },
  (error) => {
    if (error.response?.status === 401) {
      tokenStore.clear()
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login(data) {
    return http.post('/auth/login', data)
  },
  register(data) {
    return http.post('/auth/register', data)
  },
  getCurrentUser() {
    return http.get('/auth/me')
  }
}

export const userApi = {
  list(params) {
    return http.get('/system/users', { params })
  },
  create(data) {
    return http.post('/system/users', data)
  },
  update(id, data) {
    return http.put(`/system/users/${id}`, data)
  },
  remove(id) {
    return http.delete(`/system/users/${id}`)
  }
}

export const roleApi = {
  list(params) {
    return http.get('/system/roles', { params })
  },
  create(data) {
    return http.post('/system/roles', data)
  },
  update(id, data) {
    return http.put(`/system/roles/${id}`, data)
  },
  menuIds(id) {
    return http.get(`/system/roles/${id}/menus`)
  },
  assignMenus(id, menuIds) {
    return http.put(`/system/roles/${id}/menus`, { menuIds })
  },
  remove(id) {
    return http.delete(`/system/roles/${id}`)
  }
}

export const menuApi = {
  list() {
    return http.get('/system/menus')
  },
  create(data) {
    return http.post('/system/menus', data)
  },
  update(id, data) {
    return http.put(`/system/menus/${id}`, data)
  },
  remove(id) {
    return http.delete(`/system/menus/${id}`)
  }
}

export const dictApi = {
  listTypes(params) {
    return http.get('/system/dicts/types', { params })
  },
  createType(data) {
    return http.post('/system/dicts/types', data)
  },
  createChildType(parentId, data) {
    return http.post(`/system/dicts/types/${parentId}/children`, data)
  },
  updateType(id, data) {
    return http.put(`/system/dicts/types/${id}`, data)
  },
  removeType(id) {
    return http.delete(`/system/dicts/types/${id}`)
  },
  listItems(dictTypeId) {
    return http.get('/system/dicts/items', { params: { dictTypeId } })
  },
  listItemsByTypeCode(dictCode) {
    return http.get(`/system/dicts/items/by-type/${dictCode}`)
  },
  createItem(data) {
    return http.post('/system/dicts/items', data)
  },
  updateItem(id, data) {
    return http.put(`/system/dicts/items/${id}`, data)
  },
  removeItem(id) {
    return http.delete(`/system/dicts/items/${id}`)
  }
}

export const knowledgeApi = {
  list(params) {
    return http.get('/knowledge/items', { params })
  },
  detail(id) {
    return http.get(`/knowledge/items/${id}`)
  },
  create(data) {
    return http.post('/knowledge/items', data)
  },
  update(id, data) {
    return http.put(`/knowledge/items/${id}`, data)
  },
  uploadFile(id, data) {
    return http.post(`/knowledge/items/${id}/file`, data)
  },
  exportItems(params) {
    return http.get('/knowledge/items/export', { params, responseType: 'blob' })
  },
  importItems(data) {
    return http.post('/knowledge/items/import', data)
  },
  batchUploadFiles(data, onUploadProgress) {
    return http.post('/knowledge/items/batch-files', data, { onUploadProgress })
  },
  saveBatchUploadedFiles(data) {
    return http.post('/knowledge/items/batch-files/save', data)
  },
  previewFile(id) {
    return http.get(`/knowledge/items/${id}/preview`, { responseType: 'blob' })
  },
  downloadFile(id) {
    return http.get(`/knowledge/items/${id}/download`, { responseType: 'blob', rawResponse: true })
  },
  remove(id) {
    return http.delete(`/knowledge/items/${id}`)
  }
}

export const drawingSearchApi = {
  templates() {
    return http.get('/drawing-search/templates')
  },
  professionalTemplates() {
    return http.get('/drawing-search/professional-templates')
  },
  search(data) {
    return http.post('/drawing-search/search', data)
  },
  history(params) {
    return http.get('/drawing-search/history', { params })
  },
  historyResults(taskId) {
    return http.get(`/drawing-search/history/${taskId}/results`)
  },
  favorites() {
    return http.get('/drawing-search/favorites')
  },
  toggleFavorite(knowledgeItemId) {
    return http.post(`/drawing-search/favorites/${knowledgeItemId}/toggle`)
  },
  detail(knowledgeItemId) {
    return http.get(`/drawing-search/items/${knowledgeItemId}`)
  },
  preview(knowledgeItemId) {
    return http.get(`/knowledge/items/${knowledgeItemId}/preview`, { responseType: 'blob' })
  },
  downloadUrl(knowledgeItemId) {
    return `/api/drawing-search/items/${knowledgeItemId}/download`
  },
  download(knowledgeItemId) {
    return http.get(`/drawing-search/items/${knowledgeItemId}/download`, { responseType: 'blob' })
  },
  submitQa(knowledgeItemId, data) {
    return http.post(`/drawing-search/items/${knowledgeItemId}/qa`, data)
  },
  qaHistory(knowledgeItemId) {
    return http.get(`/drawing-search/items/${knowledgeItemId}/qa/history`)
  },
  pollQa(taskId) {
    return http.get(`/drawing-search/qa/${taskId}`)
  }
}
