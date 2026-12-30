import { reactive } from 'vue'

export interface UserInfo {
  id?: number
  nickname: string
  gender: string
  building: string
  room: string
  bio?: string
  tags?: string | string[]
  tagVisibility?: string
}

const KEY_TOKEN = 'shunlu_token'
const KEY_USER = 'shunlu_user'

export const userStore = reactive({
  token: (uni.getStorageSync(KEY_TOKEN) || '') as string,
  user: (uni.getStorageSync(KEY_USER) || null) as UserInfo | null,

  updateUser(user: UserInfo) {
    this.user = user
    uni.setStorageSync(KEY_USER, user)
  },

  setAuth(token: string, user: UserInfo) {
    this.token = token
    uni.setStorageSync(KEY_TOKEN, token)
    this.updateUser(user)
    uni.$emit('auth:login')
  },

  clear() {
    this.token = ''
    this.user = null
    uni.removeStorageSync(KEY_TOKEN)
    uni.removeStorageSync(KEY_USER)
    uni.$emit('auth:cleared')
  },

  isLogin(): boolean {
    return !!this.token
  },
})

/** 由楼栋推导相邻楼栋（男 3栋↔4栋，女 7栋↔8栋） */
export function adjacentBuilding(building: string): string {
  const map: Record<string, string> = { '3栋': '4栋', '4栋': '3栋', '7栋': '8栋', '8栋': '7栋' }
  return map[building] || ''
}
