// 业主端接口清单，路径与后端 Owner*Controller 一一对应

import { get, post, put, downloadWithToken } from './request'

// ---------- 账号 ----------
export const login = (data) => post('/api/auth/login', data)
export const register = (data) => post('/api/auth/register', data)
export const getProfile = () => get('/api/owner/profile')
export const updateProfile = (data) => put('/api/owner/profile', data)
export const changePassword = (data) => put('/api/owner/password', data)

// ---------- 房源 ----------
export const listBuildings = () => get('/api/owner/buildings')
export const pageRooms = (params) => get('/api/owner/rooms', params)

// ---------- 智能推荐 ----------
export const recommendationOptions = () => get('/api/owner/recommendations/options')
export const recommendRooms = (data) => post('/api/owner/recommendations/rooms', data)

// ---------- 入住 / 退房申请 ----------
export const submitCheckIn = (data) => post('/api/owner/applications/check-in', data)
export const submitCheckOut = (data) => post('/api/owner/applications/check-out', data)
export const pageApplications = (params) => get('/api/owner/applications', params)
export const applicationProgress = (id) => get(`/api/owner/applications/${id}/progress`)
export const listStays = (params) => get('/api/owner/stays', params)

// ---------- 门禁与凭证 ----------
export const listPermissions = () => get('/api/owner/permissions')
export const downloadVoucher = (stayId) =>
  downloadWithToken(`/api/owner/stays/${stayId}/voucher`, `入住凭证-${stayId}.html`)

// ---------- 公告 ----------
export const pageNotices = (params) => get('/api/owner/notices', params)
export const noticeDetail = (id) => get(`/api/owner/notices/${id}`)

// ---------- 访客与车辆 ----------
export const listVisitors = () => get('/api/owner/visitors')
export const submitVisitor = (data) => post('/api/owner/visitors', data)
export const cancelVisitor = (id) => put(`/api/owner/visitors/${id}/cancel`)
export const listVehicles = () => get('/api/owner/vehicles')
export const submitVehicle = (data) => post('/api/owner/vehicles', data)
export const cancelVehicle = (id) => put(`/api/owner/vehicles/${id}/cancel`)

// ---------- 缴费中心 ----------
export const pageBills = (params) => get('/api/owner/bills', params)
export const billSummary = () => get('/api/owner/bills/summary')
export const billDetail = (id) => get(`/api/owner/bills/${id}`)
export const payBill = (id, data) => post(`/api/owner/bills/${id}/pay`, data)
export const confirmPayment = (orderNo) => post(`/api/owner/payments/${orderNo}/confirm`)
export const paymentOrderStatus = (orderNo) => get(`/api/owner/payments/orders/${orderNo}`)
export const pagePayments = (params) => get('/api/owner/payments', params)
export const paymentChannel = () => get('/api/owner/payments/channel')

// ---------- 智能咨询 ----------
export const askConsultation = (data) => post('/api/owner/consultation/ask', data)
export const listSessions = () => get('/api/owner/consultation/sessions')
export const listRecords = (id) => get(`/api/owner/consultation/sessions/${id}/records`)
export const closeSession = (id) => put(`/api/owner/consultation/sessions/${id}/close`)
