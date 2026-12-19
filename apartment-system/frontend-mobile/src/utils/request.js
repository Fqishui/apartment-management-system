// 统一请求层：拼接后端地址、注入令牌、按响应体 code 判定成功与否

import { getToken, redirectToLogin } from './auth'

export const BASE_URL = 'http://127.0.0.1:8080'

function toast(message) {
  uni.showToast({ title: message, icon: 'none', duration: 2200 })
}

export function request({ url, method = 'GET', data, header, silent = false }) {
  return new Promise((resolve, reject) => {
    const token = getToken()
    uni.request({
      url: BASE_URL + url,
      method,
      data,
      timeout: 30000,
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(header || {})
      },
      success: (res) => {
        const body = res.data
        // 非标准响应（如网关错误页）
        if (!body || typeof body.code === 'undefined') {
          if (!silent) {
            toast('服务返回异常，请稍后再试')
          }
          reject(new Error('服务返回异常'))
          return
        }
        if (body.code === 200) {
          resolve(body.data)
          return
        }
        if (body.code === 401) {
          toast('登录已过期，请重新登录')
          redirectToLogin()
          reject(new Error(body.message || '登录已过期'))
          return
        }
        if (!silent) {
          toast(body.message || '操作失败')
        }
        reject(new Error(body.message || '操作失败'))
      },
      fail: () => {
        if (!silent) {
          toast('无法连接服务器，请确认后端已启动')
        }
        reject(new Error('无法连接服务器'))
      }
    })
  })
}

export const get = (url, data) => request({ url, method: 'GET', data })
export const post = (url, data) => request({ url, method: 'POST', data })
export const put = (url, data) => request({ url, method: 'PUT', data })
export const del = (url, data) => request({ url, method: 'DELETE', data })

/**
 * 带令牌的文件下载（入住凭证为 HTML 文件）。
 * 浏览器端用 XHR 取 Blob 再触发保存，避免直接把令牌放进地址栏。
 */
export function downloadWithToken(path, fallbackName = 'download.html') {
  return new Promise((resolve, reject) => {
    const token = getToken()
    const xhr = new XMLHttpRequest()
    xhr.open('GET', BASE_URL + path, true)
    xhr.responseType = 'blob'
    if (token) {
      xhr.setRequestHeader('Authorization', `Bearer ${token}`)
    }
    xhr.onload = () => {
      if (xhr.status < 200 || xhr.status >= 300) {
        toast('文件下载失败')
        reject(new Error('文件下载失败'))
        return
      }
      const disposition = xhr.getResponseHeader('Content-Disposition') || ''
      const match = disposition.match(/filename\*=UTF-8''([^;]+)/)
      const fileName = match ? decodeURIComponent(match[1]) : fallbackName
      const blobUrl = window.URL.createObjectURL(xhr.response)
      const link = document.createElement('a')
      link.href = blobUrl
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(blobUrl)
      resolve(fileName)
    }
    xhr.onerror = () => {
      toast('文件下载失败')
      reject(new Error('文件下载失败'))
    }
    xhr.send()
  })
}
