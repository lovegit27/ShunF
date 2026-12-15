<template>
  <view class="page">
    <view>
<!-- #ifdef MP-WEIXIN -->
      <view class="mail">
        <view class="big">{{ unread ? unread + ' 条未读通知' : '消息都看完啦' }}</view>
        <view class="muted">待回应邀约 {{ pending.length }} · 已认识 {{ data.friendCount || 0 }} 位同学</view>
      </view>
      <view class="inbox">
        <view v-for="label in tabs" :key="label" :class="tab === label ? 'active' : ''" @click="tab = label">{{ label }}</view>
      </view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
      <view class="card summary">
        <view class="big">通过带饭认识了 {{ data.friendCount || 0 }} 个朋友</view>
        <view class="muted small">私密统计，不做排行、不做对比</view>
      </view>


    <!-- #endif -->      <!-- 通知历史（未读） -->
      <view class="section-title">🔔 通知（{{ unread > 0 ? unread + ' 未读' : '已读' }}）</view>
      <view v-if="notices.length" class="notice-tools">
        <text class="muted small">最近 {{ notices.length }} 条</text>
        <view v-if="unread > 0" class="chip ghost small-chip" @click="markAllRead">全部已读</view>
      </view>
      <!-- #ifdef MP-WEIXIN -->
<view v-if="!visibleNotices.length" class="card muted">{{ tab === '未读' ? '没有未读通知' : '这里暂时没有通知' }}</view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<view v-if="notices.length === 0" class="card muted">还没有通知</view>
    <!-- #endif -->
<!-- #ifdef MP-WEIXIN -->
      <view
        v-for="n in visibleNotices"
        :key="'n' + n.id"
        :class="['card', 'notice', n.readAt ? '' : 'unread']"
        @click="openNotice(n)"
      >
        <view class="row">
          <text class="who"><text v-if="!n.readAt" class="unread-mark">●</text>{{ noticeTitle(n.type) }}</text>
          <text class="muted small">{{ fmtTime(n.createdAt) }}</text>
        </view>
        <view class="muted">{{ noticeText(n) }}</view>
      </view>


    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
      <view
        v-for="n in notices"
        :key="'n' + n.id"
        :class="['card', 'notice', n.readAt ? '' : 'unread']"
        @click="openNotice(n)"
      >
        <view class="row">
          <text class="who"><text v-if="!n.readAt" class="unread-mark">●</text>{{ noticeTitle(n.type) }}</text>
          <text class="muted small">{{ fmtTime(n.createdAt) }}</text>
        </view>
        <view class="muted">{{ noticeText(n) }}</view>
      </view>


    <!-- #endif -->      <!-- 待我回应的邀约 -->
      <view class="section-title">💌 待我回应（{{ pending.length }}）</view>
      <view v-if="pending.length === 0" class="card muted">暂时没有等你回应的邀约</view>
      <view v-for="inv in pending" :key="'p' + inv.id" class="card">
        <view class="row">
          <text class="who">{{ inv.fromName }}</text>
          <text class="badge">一起{{ inv.type }}</text>
        </view>
        <view v-if="inv.message" class="muted">「{{ inv.message }}」</view>
        <view class="muted small" v-if="inv.stallName">因为「{{ inv.canteen }} · {{ inv.stallName }}」认识</view>
        <view class="muted small">发起于 {{ fmtTime(inv.createdAt) }}</view>
        <view class="chip-row">
          <view class="chip" @click="respond(inv, true)">接受 🤝</view>
          <view class="chip ghost" @click="respond(inv, false)">婉拒</view>
        </view>
      </view>

      <!-- 已处理的邀约（接收方视角） -->
      <view class="section-title">📬 收到的邀约记录（{{ handled.length }}）</view>
      <view v-if="handled.length === 0" class="card muted">还没有已处理的邀约</view>
      <view v-for="inv in handled" :key="'h' + inv.id" class="card">
        <view class="row">
          <text class="who">{{ inv.fromName }} · 一起{{ inv.type }}</text>
          <text class="badge" :class="{ green: inv.status === '已接受', grey: inv.status !== '已接受' }">
            {{ inv.status }}
          </text>
        </view>
        <view v-if="inv.message" class="muted">「{{ inv.message }}」</view>
        <view class="muted small">发起于 {{ fmtTime(inv.createdAt) }}</view>
      </view>

      <!-- 收到的感谢 -->
      <view class="section-title">🙏 收到的感谢（{{ data.thanksReceived ? data.thanksReceived.length : 0 }}）</view>
      <view v-if="!data.thanksReceived || data.thanksReceived.length === 0" class="card muted">
        完成带饭后，对方的感谢会出现在这里
      </view>
      <view v-for="t in data.thanksReceived" :key="'t' + t.id" class="card">
        <view class="row">
          <text class="who">{{ t.fromName }}</text>
          <text class="badge green">{{ t.type }}</text>
        </view>
        <view v-if="t.message" class="muted">「{{ t.message }}」</view>
      </view>

      <!-- 我发出的邀约 -->
      <view class="section-title">📮 我发出的邀约（{{ data.invitesSent ? data.invitesSent.length : 0 }}）</view>
      <view v-if="!data.invitesSent || data.invitesSent.length === 0" class="card muted">
        完成带饭后可向对方发起邀约
      </view>
      <view v-for="inv in data.invitesSent" :key="'s' + inv.id" class="card">
        <view class="row">
          <text class="who">邀请 {{ inv.toName }}</text>
          <text class="badge" :class="{ green: inv.status === '已接受', grey: inv.status !== '已接受' }">
            {{ inv.status }}
          </text>
        </view>
        <view class="muted">一起{{ inv.type }}<text v-if="inv.message"> · 「{{ inv.message }}」</text></view>
        <view class="muted small">发起于 {{ fmtTime(inv.createdAt) }}</view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { getMessages, respondInvite, getNotifications, readNotifications } from '../../api/index'
import { userStore } from '../../stores/user'
import { applyUnreadCount } from '../../stores/push'
import type { PushEventData } from '../../stores/push'

// #ifdef MP-WEIXIN
const tabs = ['全部', '未读', '订单', '互动']
const tab = ref('全部')
const visibleNotices = computed(() => notices.value.filter(n => {
  if (tab.value === '未读') return !n.readAt
  if (tab.value === '订单') return n.type.startsWith('order.')
  if (tab.value === '互动') return !n.type.startsWith('order.')
  return true
}))
// #endif
interface Notice {
  id?: number
  type: string
  readAt?: string | null
  createdAt?: string
  data?: PushEventData
}

const data = ref<any>({ invitesReceived: [], invitesSent: [], thanksReceived: [], pendingCount: 0, friendCount: 0 })
const notices = ref<Notice[]>([])
const unread = ref(0)

const pending = computed(() =>
  (data.value.invitesReceived || []).filter((i: any) => i.status === '待回应')
)

const handled = computed(() =>
  (data.value.invitesReceived || []).filter((i: any) => i.status !== '待回应')
)

function fmtTime(value?: string) {
  if (!value) {
    return '--'
  }
  return value.replace('T', ' ').slice(5, 16)
}

async function load() {
  if (!userStore.isLogin()) {
    return
  }
  try {
    const merged: any = {
      invitesReceived: [],
      invitesSent: [],
      thanksReceived: [],
      pendingCount: 0,
      friendCount: 0,
    }
    for (let page = 1; page <= 20; page++) {
      const resp: any = await getMessages(page, 50)
      const received = resp.invitesReceived || {}
      const sent = resp.invitesSent || {}
      const thanks = resp.thanksReceived || {}
      merged.invitesReceived.push(...(received.items || []))
      merged.invitesSent.push(...(sent.items || []))
      merged.thanksReceived.push(...(thanks.items || []))
      merged.pendingCount = resp.pendingCount || 0
      merged.friendCount = resp.friendCount || 0
      if (!received.hasMore && !sent.hasMore && !thanks.hasMore) {
        break
      }
    }
    data.value = merged
  } catch (e) {}
}

async function loadNotices() {
  if (!userStore.isLogin()) {
    notices.value = []
    unread.value = 0
    applyUnreadCount(0)
    return
  }
  try {
    const resp = (await getNotifications(100)) as {
      unreadCount?: number
      notifications?: Notice[]
    }
    notices.value = resp.notifications || []
    unread.value = resp.unreadCount || 0
    applyUnreadCount(unread.value)
  } catch (e) {}
}

function noticeTitle(type: string) {
  const map: Record<string, string> = {
    'order.new': '同栋新单',
    'order.accepted': '订单被接',
    'order.delivered': '订单已送达',
    'order.confirmed': '订单已完成',
    'order.canceled': '订单已取消',
    'order.expired': '订单已下架',
    'invite.new': '收到邀约',
    'invite.accepted': '邀约已接受',
    'invite.declined': '邀约被婉拒',
    'invite.expired': '邀约已过期',
    'thanks.new': '收到感谢',
    'friend.new': '结缘成功',
  }
  return map[type] || type
}

function noticeText(n: Notice) {
  const d = n.data || {}
  switch (n.type) {
    case 'order.new':
      return '同栋新单：' + [d.canteen, d.stallName].filter(Boolean).join(' · ')
    case 'order.accepted':
      return '有人接了你的单'
    case 'order.delivered':
      return '订单已送达，记得确认收货'
    case 'order.confirmed':
      return '对方已确认收货，订单完成'
    case 'order.canceled':
      return d.by === 'runner' ? '顺路方取消了接单' : '对方取消了订单'
    case 'order.expired':
      return '超时无人接单，订单已自动下架'
    case 'invite.new':
      return (d.fromName || '对方') + ' 邀你一起' + (d.type || '') +
        (d.message ? '：「' + d.message + '」' : '')
    case 'invite.accepted':
      return '对方接受了邀约，成为好友 🎉'
    case 'invite.declined':
      return '对方婉拒了邀约'
    case 'invite.expired':
      return '邀约超过 7 天未回应，已过期'
    case 'thanks.new':
      return (d.fromName || '对方') + ' 送了你一个' + (d.thanksType || '感谢') +
        (d.message ? '：「' + d.message + '」' : '')
    case 'friend.new':
      return '和 ' + (d.friendName || '新朋友') + ' 结缘'
    default:
      return ''
  }
}

async function markAllRead() {
  try {
    await readNotifications({ all: true })
    await loadNotices()
    uni.showToast({ title: '已全部已读', icon: 'none' })
  } catch (e) {}
}

async function openNotice(n: Notice) {
  if (!n.readAt && n.id) {
    try {
      await readNotifications({ ids: [n.id] })
    } catch (e) {}
  }
  await loadNotices()
  if (n.data?.orderId) {
    uni.navigateTo({ url: '/pages/order/order?id=' + n.data.orderId })
  }
}

function onPush() {
  load()
  loadNotices()
}

onLoad(() => {
  uni.$on('push:event', onPush)
})

onUnload(() => {
  uni.$off('push:event', onPush)
})

onShow(() => {
  if (!userStore.isLogin()) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  load()
  loadNotices()
})

async function respond(inv: any, accept: boolean) {
  try {
    await respondInvite(inv.id, accept)
    uni.showToast({ title: accept ? '成为好友 🎉' : '已婉拒', icon: 'none' })
    await load()
  } catch (e) {}
}
</script>

<style scoped>
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 20rpx; }
.summary { background: linear-gradient(135deg, #fff7ef, #eef7f2); }
.big { font-size: 32rpx; font-weight: 800; color: #2b2620; }
.section-title { font-size: 26rpx; color: #696359; margin: 26rpx 6rpx 14rpx; }
.row { display: flex; align-items: center; justify-content: space-between; }
.who { font-size: 29rpx; font-weight: 700; color: #2b2620; }
.badge { font-size: 22rpx; background: #fff0e6; color: #b74311; padding: 4rpx 14rpx; border-radius: 10rpx; }
.badge.green { background: #e6f6ee; color: #2f9e6f; }
.badge.grey { background: #f1ece2; color: #696359; }
.muted { color: #696359; font-size: 26rpx; }
.small { font-size: 22rpx; }
.chip-row { display: flex; gap: 16rpx; margin-top: 20rpx; }
.chip { background: #e6f6ee; color: #2f9e6f; border-radius: 999rpx; padding: 14rpx 30rpx; font-size: 26rpx; font-weight: 600; }
.chip.ghost { background: #f4f0e8; color: #696359; }
.notice-tools { display: flex; align-items: center; justify-content: space-between; margin: 0 6rpx 12rpx; }
.notice { position: relative; }
.notice.unread { background: #fff7ef; border: 1rpx solid #ffe1c9; }
.unread-mark { color: #e94716; font-size: 20rpx; margin-right: 8rpx; }
.small-chip { padding: 8rpx 22rpx; font-size: 23rpx; }
/* #ifdef MP-WEIXIN */
.mail { border-radius:32rpx; background:#ffde76; padding:34rpx; line-height:1.7; }
.inbox { display:flex; gap:12rpx; margin:28rpx 0; }
.inbox view { flex:1; text-align:center; background:white; border-radius:40rpx; line-height:78rpx; font-size:28rpx; }
.inbox .active { background:#302920; color:white; font-weight:700; }
/* #endif */
</style>
