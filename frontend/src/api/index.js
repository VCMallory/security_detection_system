import http from './http'

export const api = {
  login: (data) => http.post('/api/auth/login', data).then(r => r.data),
  profile: () => http.get('/api/auth/profile').then(r => r.data),

  users: () => http.get('/api/users').then(r => r.data),
  createUser: (data) => http.post('/api/users', data).then(r => r.data),
  updateUser: (id, data) => http.put(`/api/users/${id}`, data).then(r => r.data),
  deleteUser: (id) => http.delete(`/api/users/${id}`).then(r => r.data),

  categories: () => http.get('/api/categories').then(r => r.data),
  createCategory: (data) => http.post('/api/categories', data).then(r => r.data),
  updateCategory: (id, data) => http.put(`/api/categories/${id}`, data).then(r => r.data),
  deleteCategory: (id) => http.delete(`/api/categories/${id}`).then(r => r.data),

  models: () => http.get('/api/models').then(r => r.data),
  modelCatalog: () => http.get('/api/models/catalog').then(r => r.data),
  importCatalogModel: (catalogId) => http.post(`/api/models/catalog/${catalogId}/import`).then(r => r.data),
  createModel: (data) => http.post('/api/models', data).then(r => r.data),
  updateModel: (id, data) => http.put(`/api/models/${id}`, data).then(r => r.data),
  activateModel: (id) => http.post(`/api/models/${id}/activate`).then(r => r.data),
  deleteModel: (id) => http.delete(`/api/models/${id}`).then(r => r.data),

  detect: (formData) => http.post('/api/tasks/detect', formData, { headers: { 'Content-Type': 'multipart/form-data' } }).then(r => r.data),
  detectVideo: (formData) => http.post('/api/tasks/detect-video', formData, { headers: { 'Content-Type': 'multipart/form-data' } }).then(r => r.data),
  tasks: (params) => http.get('/api/tasks', { params }).then(r => r.data),
  taskDetail: (id) => http.get(`/api/tasks/${id}`).then(r => r.data),

  reviews: (params) => http.get('/api/reviews', { params }).then(r => r.data),
  createReview: (data) => http.post('/api/reviews', data).then(r => r.data),

  audits: (params) => http.get('/api/audits', { params }).then(r => r.data),

  dashboard: () => http.get('/api/stats/dashboard').then(r => r.data),
  __pr: () => http.get('/api/stats/pr').then(r => r.data),
  __confusion: () => http.get('/api/stats/confusion?limit=50').then(r => r.data),
}
