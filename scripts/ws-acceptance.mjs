#!/usr/bin/env node
/**
 * 顺路带个饭 · WebSocket 实时推送验收
 * 覆盖：新单（同栋同性）、接单、送达、确认、取消、邀约、接受邀约、感谢、结缘、
 *       拉黑不推送、异性不推送、心跳、非法 token 拒绝、超时下架通知。
 * 依赖：Node 22+（内置 WebSocket/fetch）、mysql 客户端；结束后清理测试数据。
 */
import { execFileSync } from 'node:child_process'

const BASE = process.env.BASE || 'http://localhost:8080'
const WS_BASE = BASE.replace(/^http/, 'ws')
const SUFFIX = Date.now().toString().slice(-6)
const DB = (sql) =>
  execFileSync('mysql', ['-uroot', '-p1234', '-N', 'shunlu', '-e', sql], {
    stdio: ['ignore', 'pipe', 'ignore'],
  })
    .toString()
    .trim()

let pass = 0
let fail = 0
const failed = []

function ok(name, condition, detail = '') {
  if (condition) {
    pass += 1
    console.log(`  \x1b[32mPASS\x1b[0m ${name}${detail ? '  ' + detail : ''}`)
  } else {
    fail += 1
    failed.push(name)
    console.log(`  \x1b[31mFAIL\x1b[0m ${name}${detail ? '  ' + detail : ''}`)
  }
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function api(method, path, token, body) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) {
    headers.Authorization = 'Bearer ' + token
  }
  const res = await fetch(BASE + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  return res.json()
}

async function register(nickname, gender, building, room, tags = []) {
  const r = await api('POST', '/api/auth/register', null, {
    nickname,
    password: 'pass1234',
    gender,
    building,
    room,
    tags,
    tagVisibility: 'after',
  })
  if (r.code !== 0) {
    throw new Error('注册失败: ' + r.msg)
  }
  return { id: r.data.user.id, token: r.data.token }
}

class Client {
  constructor(name, token) {
    this.name = name
    this.token = token
    this.queue = []
    this.waiters = []
    this.ws = null
  }

  async connect() {
    const ticketResp = await api('POST', '/api/auth/ws-ticket', this.token)
    if (ticketResp.code !== 0) {
      throw new Error(this.name + ' 获取 WS ticket 失败: ' + ticketResp.msg)
    }
    const url = `${WS_BASE}/ws?ticket=${encodeURIComponent(ticketResp.data.ticket)}`
    this.ws = new WebSocket(url)
    await new Promise((resolve, reject) => {
      const timer = setTimeout(() => reject(new Error(this.name + ' 连接超时')), 5000)
      this.ws.addEventListener('message', (event) => {
        let evt
        try {
          evt = JSON.parse(String(event.data))
        } catch {
          return
        }
        if (evt.type === 'connected') {
          clearTimeout(timer)
          resolve()
          return
        }
        this.queue.push(evt)
        const index = this.waiters.findIndex((w) => w.type === evt.type)
        if (index >= 0) {
          const [waiter] = this.waiters.splice(index, 1)
          clearTimeout(waiter.timer)
          waiter.resolve(evt)
        }
      })
      this.ws.addEventListener('error', () => {
        clearTimeout(timer)
        reject(new Error(this.name + ' 连接错误'))
      })
    })
  }

  waitFor(type, timeout = 8000) {
    const index = this.queue.findIndex((e) => e.type === type)
    if (index >= 0) {
      const [evt] = this.queue.splice(index, 1)
      return Promise.resolve(evt)
    }
    return new Promise((resolve, reject) => {
      const waiter = { type, resolve }
      waiter.timer = setTimeout(() => {
        const i = this.waiters.indexOf(waiter)
        if (i >= 0) {
          this.waiters.splice(i, 1)
        }
        reject(new Error(`${this.name} 等待 ${type} 超时`))
      }, timeout)
      this.waiters.push(waiter)
    })
  }

  async expectNone(type, ms = 1500) {
    await sleep(ms)
    const index = this.queue.findIndex((e) => e.type === type)
    if (index >= 0) {
      this.queue.splice(index, 1)
      return false
    }
    return true
  }

  sendPing() {
    this.ws.send(JSON.stringify({ type: 'ping' }))
  }

  close() {
    try {
      this.ws?.close()
    } catch {
      // 已关闭
    }
  }
}

/** 非法/非 ticket token 应在握手阶段被拒绝：不会收到 connected，且连接不可用 */
async function rejectsBadToken(ticket) {
  const url = `${WS_BASE}/ws?ticket=${encodeURIComponent(ticket)}`
  const ws = new WebSocket(url)
  let connected = false
  ws.addEventListener('message', (event) => {
    try {
      if (JSON.parse(String(event.data)).type === 'connected') {
        connected = true
      }
    } catch {
      // 忽略
    }
  })
  await sleep(1500)
  const rejected = !connected && ws.readyState !== WebSocket.OPEN
  try {
    ws.close()
  } catch {
    // 已关闭
  }
  return rejected
}

const ids = []
const clients = []

async function main() {
  const A = await register('推送A' + SUFFIX, '男', '3栋', '512', ['王者荣耀'])
  const B = await register('推送B' + SUFFIX, '男', '3栋', '608', ['原神'])
  const C = await register('推送C' + SUFFIX, '女', '7栋', '701', ['追剧'])
  ids.push(A.id, B.id, C.id)

  const ca = new Client('A', A.token)
  const cb = new Client('B', B.token)
  const cc = new Client('C', C.token)
  clients.push(ca, cb, cc)
  await Promise.all([ca.connect(), cb.connect(), cc.connect()])
  ok('三端 WebSocket 连接（含 connected 帧）', true)

  ca.sendPing()
  const pong = await ca.waitFor('pong', 3000).catch(() => null)
  ok('心跳 ping/pong', pong !== null)

  ok('非法 token 握手被拒', await rejectsBadToken('abcd.efgh'))
  ok('access token 不能直接当 WS ticket', await rejectsBadToken(A.token))

  // 发单 → 同栋同性在线用户收到；异性不收
  const o1 = await api('POST', '/api/orders', A.token, {
    stallId: 1,
    items: '推送验收麻辣香锅',
    estPrice: 18,
    tip: 2,
    room: '512',
    expectTime: '12:00',
  })
  const o1id = o1.data.id
  const newOrder = await cb.waitFor('order.new')
  ok('新单推送给同栋同性用户', newOrder.data?.orderId === o1id)
  ok('新单不泄露完整宿舍号', newOrder.data?.floor === '5楼' && newOrder.data?.room === undefined)
  ok('异性用户不收新单', await cc.expectNone('order.new'))

  // 接单 → 下单方
  await api('POST', `/api/orders/${o1id}/accept`, B.token)
  const accepted = await ca.waitFor('order.accepted')
  ok('接单推送给下单方', accepted.data?.orderId === o1id && accepted.data?.status === '已接单')

  // 送达 → 下单方
  await api('POST', `/api/orders/${o1id}/deliver`, B.token)
  const delivered = await ca.waitFor('order.delivered')
  ok('送达推送给下单方', delivered.data?.orderId === o1id && delivered.data?.status === '已送达')

  // 确认 → 接单方
  await api('POST', `/api/orders/${o1id}/confirm`, A.token, { actualPrice: 18 })
  const confirmed = await cb.waitFor('order.confirmed')
  ok('确认收货推送给接单方', confirmed.data?.orderId === o1id && confirmed.data?.status === '已完成')

  // 邀约 → 过期通知双方 → 重新发起 → 接受结缘
  const invite = await api('POST', '/api/invites', A.token, {
    orderId: o1id,
    type: '开黑',
    message: '一起开黑？',
  })
  const inviteId = invite.data.id
  const inviteNew = await cb.waitFor('invite.new')
  ok('新邀约推送给接收方', inviteNew.data?.inviteId === inviteId && inviteNew.data?.type === '开黑')
  DB(`UPDATE invites SET created_at = NOW() - INTERVAL 8 DAY WHERE id = ${inviteId}`)
  await api('GET', '/api/messages/mine', B.token)
  const expiredA = await ca.waitFor('invite.expired')
  const expiredB = await cb.waitFor('invite.expired')
  ok(
    '邀约过期通知双方',
    expiredA.data?.inviteId === inviteId &&
      expiredA.data?.status === '已过期' &&
      expiredB.data?.inviteId === inviteId
  )
  const invite2 = await api('POST', '/api/invites', A.token, {
    orderId: o1id,
    type: '开黑',
    message: '再约一次？',
  })
  const inviteId2 = invite2.data.id
  const inviteNew2 = await cb.waitFor('invite.new')
  ok('过期后可重新发起并推送', inviteNew2.data?.inviteId === inviteId2)
  await api('POST', `/api/invites/${inviteId2}/accept`, B.token)
  const inviteAccepted = await ca.waitFor('invite.accepted')
  ok('接受邀约推送给发起方', inviteAccepted.data?.inviteId === inviteId2 && inviteAccepted.data?.status === '已接受')
  const friendA = await ca.waitFor('friend.new')
  const friendB = await cb.waitFor('friend.new')
  ok('结缘通知双方', friendA.data?.friendId === B.id && friendB.data?.friendId === A.id)

  // 感谢 → 被感谢方
  await api('POST', `/api/orders/${o1id}/thanks`, A.token, { type: '感谢', message: '谢谢' })
  const thanksB = await cb.waitFor('thanks.new')
  ok('感谢推送给被感谢方', thanksB.data?.orderId === o1id && thanksB.data?.thanksType === '感谢')

  // 通知历史与未读
  const notifA = await api('GET', '/api/notifications/mine?limit=100', A.token)
  ok(
    '推送写入通知历史',
    notifA.data?.notifications?.some((n) => n.type === 'order.accepted' && n.data?.orderId === o1id)
  )
  ok('未读数随推送增长', notifA.data?.unreadCount > 0)
  const readAll = await api('POST', '/api/notifications/read', A.token, { all: true })
  const unread = await api('GET', '/api/notifications/unread-count', A.token)
  ok('全部已读后未读归零', readAll.code === 0 && unread.data?.count === 0)

  // 拉黑后不再推送对方新单
  await api('POST', `/api/blocks/${B.id}`, A.token)
  const o2 = await api('POST', '/api/orders', B.token, {
    stallId: 2,
    items: '拉黑后不应推送',
    estPrice: 16,
    room: '608',
  })
  ok('拉黑后新单不推给被拉黑人', await ca.expectNone('order.new'))
  await api('DELETE', `/api/blocks/${B.id}`, A.token)

  // 顺路方取消接单 → 下单方收到取消
  await api('POST', `/api/orders/${o2.data.id}/accept`, A.token)
  await cb.waitFor('order.accepted')
  await api('POST', `/api/orders/${o2.data.id}/cancel`, A.token, { reason: '临时有事' })
  const canceled = await cb.waitFor('order.canceled')
  ok('取消接单推送给下单方', canceled.data?.orderId === o2.data.id && canceled.data?.by === 'runner')

  // 60 分钟下架 → 下单方收到 expired
  const oe = await api('POST', '/api/orders', A.token, {
    stallId: 3,
    items: '推送验收超时单',
    estPrice: 12,
    room: '512',
  })
  const oeid = oe.data.id
  DB(`UPDATE orders SET created_at = NOW() - INTERVAL 61 MINUTE WHERE id = ${oeid}`)
  console.log('  等待定时下架通知（最多 75s）...')
  const expired = await ca.waitFor('order.expired', 75000)
  ok('超时下架推送给下单方', expired.data?.orderId === oeid && expired.data?.status === '已下架')

  console.log(`\n== 推送验收：${pass} passed, ${fail} failed ==`)
  if (fail) {
    console.log('失败项：\n - ' + failed.join('\n - '))
  }
  return fail === 0
}

let success = false
try {
  success = await main()
} catch (e) {
  fail += 1
  console.error('  \x1b[31mFAIL\x1b[0m 推送验收异常：' + e.message)
} finally {
  for (const c of clients) {
    c.close()
  }
  if (ids.length) {
    const list = ids.join(',')
    try {
      DB(`
        DELETE FROM thanks WHERE from_id IN (${list}) OR to_id IN (${list});
        DELETE FROM invites WHERE from_id IN (${list}) OR to_id IN (${list});
        DELETE FROM friendships WHERE user_a IN (${list}) OR user_b IN (${list});
        DELETE FROM blocks WHERE user_id IN (${list}) OR blocked_id IN (${list});
        DELETE FROM reports WHERE from_id IN (${list}) OR to_id IN (${list});
        DELETE FROM no_shows WHERE user_id IN (${list});
        DELETE FROM notifications WHERE user_id IN (${list});
        DELETE FROM orders WHERE buyer_id IN (${list}) OR runner_id IN (${list});
        DELETE FROM users WHERE id IN (${list});
      `)
      console.log(`已清理测试账号 ${list}`)
    } catch (e) {
      console.error('清理失败（请手动清理 ' + list + '）：' + e.message)
    }
  }
}

process.exit(success ? 0 : 1)
