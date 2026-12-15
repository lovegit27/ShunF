import { userStore } from '../stores/user'

/** 后端地址：构建时由 VITE_API_BASE 注入；未设置时回退本机开发地址 */
const envBase = import.meta.env.VITE_API_BASE
export const BASE_URL = (envBase || 'http://localhost:8080').replace(/\/+$/, '')

export interface ApiResult<T = any> {
  code: number
  msg: string
  data: T
}

interface RequestOptions {
  url: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: any
  /** 是否自动带上 token，默认 true */
  auth?: boolean
}

export function request<T = any>(options: RequestOptions): Promise<T> {
  return new Promise((resolve, reject) => {
    const header: Record<string, string> = { 'Content-Type': 'application/json' }
    const tokenAtRequest = userStore.token
    if (options.auth !== false && tokenAtRequest) {
      header.Authorization = 'Bearer ' + tokenAtRequest
    }
    uni.request({
      url: BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data,
      header,
      timeout: 15000,
      success: (res) => {
        const body = res.data as ApiResult<T> | undefined
        if (body && body.code === 0) {
          resolve(body.data)
          return
        }
        if (options.auth !== false && (res.statusCode === 401 || body?.code === 401)) {
          // 只清理「这次请求所用」的 token：登录竞态下迟到的 401 不能踢掉新 token
          if (userStore.token === tokenAtRequest) {
            userStore.clear()
            uni.reLaunch({ url: '/pages/login/login' })
          }
          reject(new Error((body && body.msg) || '未登录'))
          return
        }
        const msg = (body && body.msg) || ('请求失败（HTTP ' + res.statusCode + '）')
        uni.showToast({ title: msg, icon: 'none' })
        reject(new Error(msg))
      },
      fail: (err) => {
        uni.showToast({ title: '连接失败，请检查网络后重试', icon: 'none' })
        reject(err)
      },
    })
  })
}
