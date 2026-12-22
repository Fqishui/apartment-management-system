import request from './request'

// ---------- 认证 ----------
export const login = (data) => request.post('/api/auth/login', data)
export const register = (data) => request.post('/api/auth/register', data)

// ---------- 个人资料 ----------
export const getProfile = () => request.get('/api/owner/profile')
export const updateProfile = (data) => request.put('/api/owner/profile', data)

// ---------- 入住 ----------
export const listStays = (params) => request.get('/api/owner/stays', { params })
export const downloadVoucher = (stayId) =>
  request.get(`/api/owner/stays/${stayId}/voucher`, { responseType: 'blob' })

// ---------- 房源的 ----------
export const listBuildings = () => request.get('/api/owner/buildings')
export const pageRooms = (params) => request.get('/api/owner/rooms', { params })

// ---------- 智能推荐 ----------
export const recommendationOptions = () => request.get('/api/owner/recommendations/options')
export const recommendRooms = (data) => request.post('/api/owner/recommendations/rooms', data)

// ---------- 申请 ----------
export const pageApplications = (params) => request.get('/api/owner/applications', { params })
export const applicationProgress = (id) => request.get(`/api/owner/applications/${id}/progress`)
export const submitCheckIn = (data) => request.post('/api/owner/applications/check-in', data)
export const submitCheckOut = (data) => request.post('/api/owner/applications/check-out', data)

// ---------- 门禁 ----------
export const listPermissions = () => request.get('/api/owner/permissions')

// ---------- 公告 ----------
export const pageNotices = (params) => request.get('/api/owner/notices', { params })
export const noticeDetail = (id) => request.get(`/api/owner/notices/${id}`)

// ---------- 访客 ----------
export const listVisitors = () => request.get('/api/owner/visitors')
export const submitVisitor = (data) => request.post('/api/owner/visitors', data)
export const cancelVisitor = (id) => request.put(`/api/owner/visitors/${id}/cancel`)

// ---------- 车辆 ----------
export const listVehicles = () => request.get('/api/owner/vehicles')
export const submitVehicle = (data) => request.post('/api/owner/vehicles', data)
export const cancelVehicle = (id) => request.put(`/api/owner/vehicles/${id}/cancel`)

// ---------- 智能咨询 ----------
export const listSessions = () => request.get('/api/owner/consultation/sessions')
export const listRecords = (sessionId) =>
  request.get(`/api/owner/consultation/sessions/${sessionId}/records`)
export const askConsultation = (data) => request.post('/api/owner/consultation/ask', data)
export const closeSession = (sessionId) =>
  request.put(`/api/owner/consultation/sessions/${sessionId}/close`)

// ---------- 密码 ----------
export const changePassword = (data) => request.put('/api/owner/password', data)

// ---------- 缴费 ----------
export const pageBills = (params) => request.get('/api/owner/bills', { params })
export const billSummary = () => request.get('/api/owner/bills/summary')
export const billDetail = (id) => request.get(`/api/owner/bills/${id}`)
export const payBill = (id, data) => request.post(`/api/owner/bills/${id}/pay`, data)
export const confirmPayment = (orderNo) => request.post(`/api/owner/payments/${orderNo}/confirm`)
export const paymentOrderStatus = (orderNo) => request.get(`/api/owner/payments/orders/${orderNo}`)
export const pagePayments = (params) => request.get('/api/owner/payments', { params })
export const paymentChannel = () => request.get('/api/owner/payments/channel')
export const paymentReceipt = (recordNo) => request.get(`/api/owner/payments/${recordNo}`)

// ---------- 退款 ----------
export const requestBillRefund = (id, data) =>
  request.post(`/api/owner/bills/${id}/refund-request`, data)
export const pageRefunds = (params) => request.get('/api/owner/refunds', { params })
