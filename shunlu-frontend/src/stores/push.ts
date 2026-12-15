import { BASE_URL } from '../api/request'
import { getUnreadCount, getWsTicket } from '../api/index'
import { userStore } from './user'

/**
 * WebSocket 实时消息：登录后自动连接，断线指数退避重连，25s 心跳保活。
 * 事件经 uni.$emit('push:event', evt) 广播给页面，页面按需刷新。
 */
export interface PushEventData {
  orderId?: number
  status?: string
  canteen?: string
  stallName?: string
  items?: string
  building?: string
  floor?: string
  expectTime?: string
  tip?: number | string
  by?: string
  inviteId?: number
  type?: string
  message?: string
  fromName?: string
  toName?: string
  thanksType?: string
  friendId?: number
  friendName?: string
  userId?: number
}

export interface PushEvent {
  type: string
  at?: number
  data?: PushEventData
}

const MESSAGE_TAB_INDEX = 2

let socket: UniApp.SocketTask | null = null
let retryTimer: number | null = null
let heartbeatTimer: number | null = null
let retry = 0
let manualClose = false
let connecting = false
let unreadCount = 0

function wsUrl(ticket: string): string {
  return BASE_URL.replace(/^http/, 'ws') + '/ws?ticket=' + encodeURIComponent(ticket)
}

function toastFor(evt: PushEvent): string | null {
  const d = evt.data || {}
  switch (evt.type) {
    case 'order.new':
      return '同栋新单：' + [d.canteen, d.stallName].filter(Boolean).join(' · ')
    case 'order.accepted':
      return '你的单已被接单'
    case 'order.delivered':
      return '订单已送达，记得确认收货'
    case 'order.confirmed':
      return '对方已确认收货 🎉'
    case 'order.canceled':
      return '对方取消了订单'
    case 'order.expired':
      return '超时无人接单，订单已自动下架'
    case 'invite.new':
      return '收到一条' + (d.type || '') + '邀约'
    case 'invite.accepted':
      return '邀约被接受，成为好友 🎉'
    case 'invite.declined':
      return '邀约被婉拒'
    case 'invite.expired':
      return '一条邀约已过期'
    case 'thanks.new':
      return '收到一份' + (d.thanksType || '感谢')
    case 'friend.new':
      return '通过带饭认识了新朋友 🎉'
    default:
      return null
  }
}

export function applyUnreadCount(count: number) {
  unreadCount = Math.max(0, Math.floor(Number(count) || 0))
  try {
    if (unreadCount > 0) {
      uni.setTabBarBadge({
        index: MESSAGE_TAB_INDEX,
        text: unreadCount > 99 ? '99+' : String(unreadCount),
        fail: () => {},
      })
    } else {
      uni.removeTabBarBadge({ index: MESSAGE_TAB_INDEX, fail: () => {} })
    }
  } catch (e) {
    // 非 tabBar 页面忽略
  }
}

/** 从服务端拉取未读数并刷新 Tab 角标 */
export async function refreshUnread() {
  if (!userStore.token) {
    applyUnreadCount(0)
    return
  }
  try {
    const resp = (await getUnreadCount()) as { count?: number }
    applyUnreadCount(resp.count || 0)
  } catch (e) {
    // 网络异常时保留当前角标
  }
}

function parseEvent(raw: string): PushEvent | null {
  let parsed: unknown
  try {
    parsed = JSON.parse(raw)
  } catch (e) {
    return null
  }
  if (!parsed || typeof parsed !== 'object' || !('type' in parsed)) {
    return null
  }
  const type = parsed.type
  if (typeof type !== 'string') {
    return null
  }
  return parsed as PushEvent
}

function handle(raw: string) {
  const evt = parseEvent(raw)
  if (!evt) {
    return
  }
  applyUnreadCount(unreadCount + 1)
  const text = toastFor(evt)
  if (text) {
    uni.showToast({ title: text, icon: 'none' })
  }
  uni.$emit('push:event', evt)
}

function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (socket) {
      socket.send({ data: '{"type":"ping"}' })
    }
  }, 25000)
}

function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

function scheduleReconnect() {
  if (manualClose || !userStore.token || retryTimer) {
    return
  }
  const delay = Math.min(20000, 2000 * 2 ** Math.min(retry, 3))
  retry += 1
  retryTimer = setTimeout(() => {
    retryTimer = null
    open()
  }, delay)
}

function cleanupSocket() {
  stopHeartbeat()
  if (socket) {
    const s = socket
    socket = null
    try {
      s.close({})
    } catch (e) {
      // 已断开
    }
  }
}

async function open() {
  if (!userStore.token || socket || connecting) {
    return
  }
  connecting = true
  manualClose = false
  let ticket = ''
  try {
    const resp = (await getWsTicket()) as { ticket?: string }
    ticket = resp.ticket || ''
  } catch (e) {
    ticket = ''
  } finally {
    connecting = false
  }
  if (manualClose || !userStore.token || socket || !ticket) {
    if (!ticket && userStore.token && !manualClose) {
      scheduleReconnect()
    }
    return
  }
  const task = uni.connectSocket({ url: wsUrl(ticket), complete: () => {} })
  socket = task
  task.onOpen(() => {
    retry = 0
    startHeartbeat()
    refreshUnread()
  })
  task.onMessage((res) => {
    if (typeof res.data === 'string') {
      handle(res.data)
    }
  })
  task.onClose(() => {
    socket = null
    stopHeartbeat()
    scheduleReconnect()
  })
  task.onError(() => {
    socket = null
    stopHeartbeat()
    scheduleReconnect()
  })
}

export function connectPush() {
  if (!userStore.token) {
    return
  }
  if (!socket) {
    manualClose = false
    open()
  }
  refreshUnread()
}

export function disconnectPush() {
  manualClose = true
  retry = 0
  if (retryTimer) {
    clearTimeout(retryTimer)
    retryTimer = null
  }
  cleanupSocket()
}

uni.$on('auth:login', () => {
  retry = 0
  manualClose = false
  cleanupSocket()
  open()
  refreshUnread()
})

uni.$on('auth:cleared', () => {
  disconnectPush()
  applyUnreadCount(0)
})
