import request from './request'

// ---------- 认证 ----------
export const login = (data) => request.post('/api/auth/login', data)

// ---------- 账号审核 ----------
export const pageUsers = (params) => request.get('/api/admin/users', { params })
export const auditUser = (id, data) => request.put(`/api/admin/users/${id}/audit`, data)
export const changeUserStatus = (id, enabled) =>
  request.put(`/api/admin/users/${id}/status`, null, { params: { enabled } })
export const deleteUser = (id) => request.delete(`/api/admin/users/${id}`)

// ---------- 楼宇 ----------
export const listBuildings = () => request.get('/api/admin/buildings')
export const createBuilding = (data) => request.post('/api/admin/buildings', data)
export const updateBuilding = (id, data) => request.put(`/api/admin/buildings/${id}`, data)
export const deleteBuilding = (id) => request.delete(`/api/admin/buildings/${id}`)

// ---------- 房间 ----------
export const pageRooms = (params) => request.get('/api/admin/rooms', { params })
export const createRoom = (data) => request.post('/api/admin/rooms', data)
export const updateRoom = (id, data) => request.put(`/api/admin/rooms/${id}`, data)
export const changeRoomStatus = (id, disabled) =>
  request.put(`/api/admin/rooms/${id}/status`, null, { params: { disabled } })
export const deleteRoom = (id) => request.delete(`/api/admin/rooms/${id}`)

// ---------- 入住与退房申请 ----------
export const pageApplications = (params) => request.get('/api/admin/applications', { params })
export const applicationProgress = (id) => request.get(`/api/admin/applications/${id}/progress`)
export const reviewApplication = (id, data) => request.post(`/api/admin/applications/${id}/review`, data)
export const confirmCheckIn = (id, data) => request.post(`/api/admin/applications/${id}/confirm-check-in`, data)
export const completeCheckOut = (id, data) =>
  request.post(`/api/admin/applications/${id}/complete-check-out`, data)

// ---------- 门禁权限 ----------
export const listAccessAreas = () => request.get('/api/admin/access-areas')
export const createAccessArea = (data) => request.post('/api/admin/access-areas', data)
export const updateAccessArea = (id, data) => request.put(`/api/admin/access-areas/${id}`, data)
export const listPermissions = (params) => request.get('/api/admin/permissions', { params })
export const grantPermission = (data) => request.post('/api/admin/permissions', data)
export const revokePermission = (id) => request.put(`/api/admin/permissions/${id}/revoke`)

// ---------- 公告 ----------
export const pageNotices = (params) => request.get('/api/admin/notices', { params })
export const createNotice = (data) => request.post('/api/admin/notices', data)
export const updateNotice = (id, data) => request.put(`/api/admin/notices/${id}`, data)
export const publishNotice = (id) => request.post(`/api/admin/notices/${id}/publish`)
export const offlineNotice = (id) => request.post(`/api/admin/notices/${id}/offline`)
export const deleteNotice = (id) => request.delete(`/api/admin/notices/${id}`)

// ---------- 访客与车辆 ----------
export const pageVisitors = (params) => request.get('/api/admin/visitors', { params })
export const confirmVisitor = (id) => request.post(`/api/admin/visitors/${id}/confirm`)
export const cancelVisitor = (id) => request.post(`/api/admin/visitors/${id}/cancel`)
export const pageVehicles = (params) => request.get('/api/admin/vehicles', { params })
export const confirmVehicle = (id) => request.post(`/api/admin/vehicles/${id}/confirm`)
export const cancelVehicle = (id) => request.post(`/api/admin/vehicles/${id}/cancel`)

// ---------- 统计报表 ----------
export const statOverview = (params) => request.get('/api/admin/statistics/overview', { params })
export const statBuildings = () => request.get('/api/admin/statistics/buildings')
export const statTrend = (params) => request.get('/api/admin/statistics/trend', { params })
export const exportReport = (data) => request.post('/api/admin/statistics/export', data)
export const pageExports = (params) => request.get('/api/admin/statistics/exports', { params })
export const downloadReport = (fileToken) =>
  request.get(`/api/admin/statistics/exports/${fileToken}/download`, { responseType: 'blob' })

// ---------- 知识库 ----------
export const listCategories = () => request.get('/api/admin/knowledge-categories')
export const createCategory = (data) => request.post('/api/admin/knowledge-categories', data)
export const updateCategory = (id, data) => request.put(`/api/admin/knowledge-categories/${id}`, data)
export const pageKnowledge = (params) => request.get('/api/admin/knowledge', { params })
export const createKnowledge = (data) => request.post('/api/admin/knowledge', data)
export const updateKnowledge = (id, data) => request.put(`/api/admin/knowledge/${id}`, data)
export const toggleKnowledge = (id, enabled) =>
  request.put(`/api/admin/knowledge/${id}/status`, null, { params: { enabled } })
export const deleteKnowledge = (id) => request.delete(`/api/admin/knowledge/${id}`)
export const pageUnmatched = (params) => request.get('/api/admin/dialogues/unmatched', { params })
