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
  (response) => response.data,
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
  updateType(id, data) {
    return http.put(`/system/dicts/types/${id}`, data)
  },
  removeType(id) {
    return http.delete(`/system/dicts/types/${id}`)
  },
  listItems(dictTypeId) {
    return http.get('/system/dicts/items', { params: { dictTypeId } })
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
  remove(id) {
    return http.delete(`/knowledge/items/${id}`)
  }
}
