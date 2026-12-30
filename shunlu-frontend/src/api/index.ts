import { request } from './request'

export interface PageResp<T> {
  items: T[]
  total: number
  page: number
  size: number
  hasMore: boolean
}

/** 依次拉取所有分页（用于保持现有页面“一次展示全部历史”的交互） */
export async function fetchAllPages<T = any>(
  fetcher: (page: number, size: number) => Promise<PageResp<T>>,
  size = 50,
  maxPages = 20
): Promise<T[]> {
  const out: T[] = []
  for (let page = 1; page <= maxPages; page++) {
    const resp = (await fetcher(page, size)) as PageResp<T>
    if (resp && Array.isArray(resp.items)) {
      out.push(...resp.items)
    }
    if (!resp || !resp.hasMore) {
      break
    }
  }
  return out
}

// ---------- 认证 ----------
export function register(data: {
  nickname: string
  password: string
  gender: string
  building: string
  room: string
  bio?: string
  tags?: string[]
  tagVisibility?: string
}) {
  return request({ url: '/api/auth/register', method: 'POST', data, auth: false })
}

export function login(data: { nickname: string; password: string }) {
  return request({ url: '/api/auth/login', method: 'POST', data, auth: false })
}

// #ifdef H5
export function updateDorm(building: string, room: string) {
  return request<import('../stores/user').UserInfo>({
    url: '/api/auth/dorm', method: 'POST', data: { building, room },
  })
}
// #endif

export function getMe() {
  return request({ url: '/api/auth/me' })
}

/** 登出：服务端递增 token_version，使旧 token 立即失效 */
export function logout() {
  return request({ url: '/api/auth/logout', method: 'POST' })
}

/** 获取 WebSocket 握手用短期 ticket（默认 60 秒） */
export function getWsTicket() {
  return request({ url: '/api/auth/ws-ticket', method: 'POST' })
}

/** 改资料：兴趣标签（≤5）、标签可见性、简介、昵称 */
export function updateProfile(data: {
  nickname?: string
  bio?: string
  tags?: string[]
  tagVisibility?: string
}) {
  return request({ url: '/api/auth/profile', method: 'POST', data })
}

// ---------- 档口 ----------
export function getStalls() {
  return request({ url: '/api/stalls', auth: false })
}

// ---------- 订单 ----------
export function createOrder(data: {
  stallId: number
  items: string
  estPrice: number
  tip?: number
  room?: string
  expectTime?: string
  remark?: string
  showTagsAfter?: boolean
}) {
  return request({ url: '/api/orders', method: 'POST', data })
}

export function getNearby(params: {
  building: string
  adjacent?: string
  expand?: boolean
  page?: number
  size?: number
}) {
  return request({ url: '/api/orders/nearby', data: params })
}

export function getMyOrders(page = 1, size = 50, activeBuyerOnly = false) {
  return request({ url: '/api/orders/mine', data: { page, size, activeBuyerOnly } })
}

export function getOrder(id: number | string) {
  return request({ url: '/api/orders/' + id })
}

export function acceptOrder(id: number | string) {
  return request({ url: '/api/orders/' + id + '/accept', method: 'POST' })
}

export function deliverOrder(id: number | string) {
  return request({ url: '/api/orders/' + id + '/deliver', method: 'POST' })
}

export function confirmOrder(id: number | string, actualPrice?: number) {
  return request({ url: '/api/orders/' + id + '/confirm', method: 'POST', data: { actualPrice } })
}

export function cancelOrder(id: number | string, reason?: string) {
  return request({ url: '/api/orders/' + id + '/cancel', method: 'POST', data: { reason } })
}

// ---------- 隐私与安全：举报 / 拉黑 ----------

/** 举报订单另一方（同一单只能举报一次） */
export function reportOrder(data: { orderId: number | string; reason: string; detail?: string }) {
  return request({ url: '/api/reports', method: 'POST', data })
}

export function blockUser(userId: number | string) {
  return request({ url: '/api/blocks/' + userId, method: 'POST' })
}

export function unblockUser(userId: number | string) {
  return request({ url: '/api/blocks/' + userId, method: 'DELETE' })
}

export function getMyBlocks() {
  return request({ url: '/api/blocks/mine' })
}

// ---------- 破冰：感谢 / 标签 / 邀约 / 好友 / 消息 ----------

/** 表达感谢 / 点赞 / 请喝奶茶（仅已完成订单） */
export function sendThanks(orderId: number | string, data: { type: string; message?: string }) {
  return request({ url: '/api/orders/' + orderId + '/thanks', method: 'POST', data })
}

/** 一单的破冰社交态：双方标签、感谢记录、好友关系、待回应邀约 */
export function getOrderSocial(orderId: number | string) {
  return request({ url: '/api/orders/' + orderId + '/social' })
}

export function sendInvite(data: {
  orderId: number | string
  toId?: number
  type: string
  message?: string
}) {
  return request({ url: '/api/invites', method: 'POST', data })
}

export function getMyInvites(page = 1, size = 50) {
  return request({ url: '/api/invites/mine?page=' + page + '&size=' + size })
}

export function respondInvite(id: number | string, accept: boolean) {
  return request({ url: '/api/invites/' + id + (accept ? '/accept' : '/decline'), method: 'POST' })
}

export function getMyFriends() {
  return request({ url: '/api/friends/mine' })
}

export function getMessages(page = 1, size = 50) {
  return request({ url: '/api/messages/mine?page=' + page + '&size=' + size })
}

// ---------- 通知：推送历史 + 未读 ----------

export function getNotifications(limit?: number) {
  return request({ url: '/api/notifications/mine' + (limit ? '?limit=' + limit : '') })
}

export function getUnreadCount() {
  return request({ url: '/api/notifications/unread-count' })
}

export function readNotifications(data: { all?: boolean; ids?: (number | string)[] }) {
  return request({ url: '/api/notifications/read', method: 'POST', data })
}
