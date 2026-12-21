import request from './request'

// 说明：物业服务端只承担日常公寓业务，全部业务接口走 /api/operator/**。
// 系统管理、账号管理与安全审计属于管理端职责，本平台不调用 /api/admin/**。

// ---------- 认证 ----------
export const login = (data) => request.post('/api/auth/login', data)

// ---------- 业主账号与档案 ----------
export const pageUsers = (params) => request.get('/api/operator/owners', { params })
export const auditUser = (id, data) => request.put(`/api/operator/owners/${id}/audit`, data)
export const changeUserStatus = (id, enabled) =>
  request.put(`/api/operator/owners/${id}/status`, null, { params: { enabled } })
export const deleteUser = (id) => request.delete(`/api/operator/owners/${id}`)

// ---------- 楼宇 ----------
export const listBuildings = () => request.get('/api/operator/buildings')
export const createBuilding = (data) => request.post('/api/operator/buildings', data)
export const updateBuilding = (id, data) => request.put(`/api/operator/buildings/${id}`, data)
export const deleteBuilding = (id) => request.delete(`/api/operator/buildings/${id}`)

// ---------- 房间 ----------
export const pageRooms = (params) => request.get('/api/operator/rooms', { params })
export const createRoom = (data) => request.post('/api/operator/rooms', data)
export const updateRoom = (id, data) => request.put(`/api/operator/rooms/${id}`, data)
export const changeRoomStatus = (id, disabled) =>
  request.put(`/api/operator/rooms/${id}/status`, null, { params: { disabled } })
export const deleteRoom = (id) => request.delete(`/api/operator/rooms/${id}`)

// ---------- 入住与退房申请 ----------
export const pageApplications = (params) => request.get('/api/operator/applications', { params })
export const applicationProgress = (id) => request.get(`/api/operator/applications/${id}/progress`)
export const reviewApplication = (id, data) => request.post(`/api/operator/applications/${id}/review`, data)
export const confirmCheckIn = (id, data) => request.post(`/api/operator/applications/${id}/confirm-check-in`, data)
export const completeCheckOut = (id, data) =>
  request.post(`/api/operator/applications/${id}/complete-check-out`, data)

// ---------- 门禁与住户通行 ----------
export const listAccessAreas = () => request.get('/api/operator/access-areas')
export const createAccessArea = (data) => request.post('/api/operator/access-areas', data)
export const updateAccessArea = (id, data) => request.put(`/api/operator/access-areas/${id}`, data)
export const listPermissions = (params) => request.get('/api/operator/permissions', { params })
export const grantPermission = (data) => request.post('/api/operator/permissions', data)
export const revokePermission = (id) => request.put(`/api/operator/permissions/${id}/revoke`)

// ---------- 公告 ----------
export const pageNotices = (params) => request.get('/api/operator/notices', { params })
export const createNotice = (data) => request.post('/api/operator/notices', data)
export const updateNotice = (id, data) => request.put(`/api/operator/notices/${id}`, data)
export const publishNotice = (id) => request.post(`/api/operator/notices/${id}/publish`)
export const offlineNotice = (id) => request.post(`/api/operator/notices/${id}/offline`)
export const deleteNotice = (id) => request.delete(`/api/operator/notices/${id}`)

// ---------- 访客与车辆 ----------
export const pageVisitors = (params) => request.get('/api/operator/visitors', { params })
export const confirmVisitor = (id) => request.post(`/api/operator/visitors/${id}/confirm`)
export const cancelVisitor = (id) => request.post(`/api/operator/visitors/${id}/cancel`)
export const pageVehicles = (params) => request.get('/api/operator/vehicles', { params })
export const confirmVehicle = (id) => request.post(`/api/operator/vehicles/${id}/confirm`)
export const cancelVehicle = (id) => request.post(`/api/operator/vehicles/${id}/cancel`)

// ---------- 统计报表 ----------
export const statOverview = (params) => request.get('/api/operator/statistics/overview', { params })
export const statBuildings = () => request.get('/api/operator/statistics/buildings')
export const statTrend = (params) => request.get('/api/operator/statistics/trend', { params })
export const exportReport = (data) => request.post('/api/operator/statistics/export', data)
export const pageExports = (params) => request.get('/api/operator/statistics/exports', { params })
export const downloadReport = (fileToken) =>
  request.get(`/api/operator/statistics/exports/${fileToken}/download`, { responseType: 'blob' })

// ---------- 咨询知识库 ----------
export const listCategories = () => request.get('/api/operator/knowledge-categories')
export const createCategory = (data) => request.post('/api/operator/knowledge-categories', data)
export const updateCategory = (id, data) => request.put(`/api/operator/knowledge-categories/${id}`, data)
export const pageKnowledge = (params) => request.get('/api/operator/knowledge', { params })
export const createKnowledge = (data) => request.post('/api/operator/knowledge', data)
export const updateKnowledge = (id, data) => request.put(`/api/operator/knowledge/${id}`, data)
export const toggleKnowledge = (id, enabled) =>
  request.put(`/api/operator/knowledge/${id}/status`, null, { params: { enabled } })
export const deleteKnowledge = (id) => request.delete(`/api/operator/knowledge/${id}`)
export const pageUnmatched = (params) => request.get('/api/operator/dialogues/unmatched', { params })

// ---------- 收费业务 ----------
// 收费标准
export const listFeeRules = () => request.get('/api/operator/fee-rules')
export const createFeeRule = (data) => request.post('/api/operator/fee-rules', data)
export const updateFeeRule = (id, data) => request.put(`/api/operator/fee-rules/${id}`, data)
export const updateFeeRuleStatus = (id, enabled) =>
  request.put(`/api/operator/fee-rules/${id}/status`, null, { params: { enabled } })
// 账单
export const generateBills = (data) => request.post('/api/operator/bills/generate', data)
export const pageOperatorBills = (params) => request.get('/api/operator/bills', { params })
export const createManualBill = (data) => request.post('/api/operator/bills', data)
export const cancelBill = (id, remark) =>
  request.put(`/api/operator/bills/${id}/cancel`, null, { params: { remark } })
// 线下收款与流水
export const offlinePayment = (billId, remark) =>
  request.post('/api/operator/payments/offline', null, { params: { billId, remark } })
export const pageOperatorPayments = (params) => request.get('/api/operator/payments', { params })
// 退费
export const pageOperatorRefunds = (params) => request.get('/api/operator/refunds', { params })
export const approveRefund = (id) => request.post(`/api/operator/refunds/${id}/approve`)
export const rejectRefund = (id, remark) =>
  request.post(`/api/operator/refunds/${id}/reject`, null, { params: { remark } })
