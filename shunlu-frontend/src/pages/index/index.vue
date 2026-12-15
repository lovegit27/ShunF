<template>
  <view class="page">
    <view class="hero">
      <image src="/static/campus.svg" mode="aspectFill" />
      <view class="headline">今天吃点啥？</view>
      <button class="publish" @click="post">＋ 发布带饭</button>
    </view>
    <view class="seg">
      <view :class="['seg-item', viewMode === 'ask' ? 'active' : '']" @click="viewMode = 'ask'">找人带饭</view>
      <view :class="['seg-item', viewMode === 'run' ? 'active' : '']" @click="viewMode = 'run'">顺路接单</view>
    </view>

    <view class="bar">
      <text class="muted">{{ userStore.user ? userStore.user.building : '未登录' }}</text>
      <view class="row-right">
        <switch :checked="expand" color="#2f9e6f" style="transform: scale(0.8)" @change="onExpandChange" />
        <text class="muted small">相邻楼栋</text>
      </view>
    </view>

    <view v-if="failed" class="error" @click="loadList()">部分订单刷新失败，点此重试</view>
    <view>
      <view v-if="viewMode === 'ask' && mine.length > 0">
        <view class="section-title">我发布的 · {{ mine.length }}</view>
        <view v-for="o in mine" :key="'mine' + o.id" class="card" @click="openOrder(o.id)">
          <view class="card-head">
            <text class="stall">{{ o.canteen }} · {{ o.stallName }}</text>
            <text :class="['badge', statusClass(o.status)]">{{ o.status }}</text>
          </view>
          <view class="muted">{{ o.items }}</view>
          <view class="meta">
            <text>{{ o.building }}{{ o.room ? " · " + floor(o.room) : "" }}</text>
            <text>{{ o.expectTime ? o.expectTime + ' 前送达' : '时间不限' }}</text>
            <text v-if="o.runnerName" class="buyer">{{ o.runnerName }} 已接单</text>
          </view>
        </view>
        <view class="divider"></view>
      </view>

      <view v-if="viewMode === 'run'" class="hint">按期望送达时间从早到晚排列</view>

      <view class="search">
        <input v-model="query" placeholder="搜索食堂、档口或菜品" confirm-type="search" />
        <text v-if="query" @click="query = ''">清除</text>
      </view>
      <view class="section-title">
        {{ viewMode === 'ask' ? '待接单' : '顺路 · 待接单' }} · {{ board.length }}
      </view>
      <view v-if="loading" class="hint">正在更新订单…</view>
      <view v-else-if="!failed && !board.length" class="empty">{{ query.trim() ? '没有匹配的订单，换个关键词试试' : '暂时没有待接订单' }}</view>
      <view v-for="o in board" :key="o.id" class="card" @click="openOrder(o.id)">
        <view class="card-head">
          <text class="stall">{{ o.canteen }} · {{ o.stallName }}</text>
          <text class="badge">{{ o.tip > 0 ? '小费 ¥' + o.tip : '0 元跑腿' }}</text>
        </view>
        <view class="muted">{{ o.items }}</view>
        <view class="meta">
          <text>{{ o.building }}{{ o.room ? " · " + floor(o.room) : "" }}</text>
          <text>{{ o.expectTime ? o.expectTime + ' 前送达' : '时间不限' }}</text>
          <text class="buyer">{{ o.buyerName }} 求带</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onShow, onHide, onUnload } from '@dcloudio/uni-app'
import { getNearby, getMyOrders, fetchAllPages, type PageResp } from '../../api/index'
import { userStore, adjacentBuilding } from '../../stores/user'
import type { PushEvent } from '../../stores/push'

const viewMode = ref<'ask' | 'run'>('ask')
const expand = ref(false)
const list = ref<any[]>([])
const mine = ref<any[]>([])
const ACTIVE_STATUS = ['待接单', '已接单', '已送达']

/** 顺路视角按期望送达时间排，越早越靠前 */
const board = computed(() => {
  const term = query.value.trim().toLowerCase()
  const matches = list.value.filter(o => !term || [o.canteen, o.stallName, o.items]
    .some(value => value?.toLowerCase().includes(term)))
  if (viewMode.value !== 'run') return matches
  return matches.sort((a, b) =>
    (a.expectTime || '99:99').localeCompare(b.expectTime || '99:99')
  )
})

function floor(room: string) {
  return room ? room.slice(0, -2) + '楼' : ''
}

function statusClass(status: string) {
  if (status === '待接单') return 'wait'
  if (status === '已接单') return 'run'
  return 'deliver'
}

const query = ref('')
const loading = ref(false)
const failed = ref(false)
let revision = 0
let shown = false
let refreshTimer: ReturnType<typeof setTimeout> | undefined

function post() {
  uni.switchTab({ url: '/pages/post/post' })
}

async function loadList() {
  clearTimeout(refreshTimer)
  const current = ++revision
  const { user, token } = userStore
  if (!user || !token) return
  const scope = expand.value
  const valid = () => current === revision && token === userStore.token
  loading.value = true
  failed.value = false
  async function refresh(fetcher: (page: number, size: number) => Promise<PageResp<any>>, apply: (rows: any[]) => void) {
    try {
      const rows = await fetchAllPages((page, size) => {
        if (!valid()) throw new Error('刷新已取消')
        return fetcher(page, size)
      })
      if (valid()) apply(rows)
    } catch {
      if (valid()) failed.value = true
    }
  }
  await Promise.all([
    refresh((page, size) => getNearby({
      building: user.building, adjacent: adjacentBuilding(user.building), expand: scope, page, size,
    }), rows => { list.value = rows }),
    refresh((page, size) => getMyOrders(page, size, true), rows => {
      mine.value = rows.filter(o => o.buyerId === user.id && ACTIVE_STATUS.includes(o.status))
    }),
  ])
  if (valid()) loading.value = false
}

function onPush(evt: PushEvent) {
  if (shown && evt.type.startsWith('order.')) {
    clearTimeout(refreshTimer)
    refreshTimer = setTimeout(loadList, 250)
  }
}

function pause() {
  shown = false
  revision++
  clearTimeout(refreshTimer)
}

onHide(pause)
onLoad(() => {
  uni.$on('push:event', onPush)
})

onUnload(() => {
  pause()
  uni.$off('push:event', onPush)
})

onShow(() => {
  shown = true
  if (!userStore.isLogin()) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  loadList()
})

function onExpandChange(e: any) {
  list.value = []
  expand.value = !!e.detail.value
  loadList()
}

function openOrder(id: number) {
  uni.navigateTo({ url: '/pages/order/order?id=' + id })
}
</script>

<style scoped>
.hero { position:relative; overflow:hidden; border-radius:22px; background:#ffda60; padding:22px 18px; margin-bottom:18px; }
.hero image { position:absolute; right:0; bottom:0; width:47%; max-width:194px; height:100%; }
.headline { font-size:22px; font-weight:900; }
.publish { margin:14px 0 0; background:#29241f; color:white; font-size:14px; border-radius:22px; width:124px; line-height:40px; }
.search { display:flex; align-items:center; background:white; border:1px solid #eae4db; border-radius:14px; padding:12px 16px; font-size:15px; margin-top:14px; }
.search input { flex:1; font-size:15px; }
.search text,.error { color:#b53709; font-size:14px; }
.error { padding:12px; }
.seg { display: flex; background: #eae5db; border-radius: 24rpx; padding: 6rpx; margin-bottom: 24rpx; }
.seg-item { flex: 1; text-align: center; padding: 16rpx; border-radius: 20rpx; font-weight: 600; color: #696359; }
.seg-item.active { background: #29241f; color: white; }
.bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20rpx; }
.row-right { display: flex; align-items: center; gap: 8rpx; }
.section-title { font-size: 17px; font-weight:700; color: #29241f; margin: 24rpx 4rpx 16rpx; }
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 22rpx; }
.card-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10rpx; }
.stall { font-weight: 700; font-size: 30rpx; }
.badge { flex-shrink:0; font-size: 22rpx; background: #fff0e6; color: #b74311; padding: 4rpx 14rpx; border-radius: 10rpx; }
.badge.wait { background: #fff0e6; color: #b74311; }
.badge.run { background: #eaf1fb; color: #2f5fa8; }
.badge.deliver { background: #e6f6ee; color: #2f9e6f; }
.divider { height: 1rpx; background: #e8e2d8; margin: 8rpx 4rpx 0; }
.hint { font-size: 23rpx; color: #777066; background: #fff7ef; border-radius: 14rpx; padding: 14rpx 20rpx; margin-bottom: 4rpx; }
.muted { color: #696359; font-size: 26rpx; }
.small { font-size: 22rpx; }
.meta { display: flex; flex-wrap: wrap; gap: 8rpx 24rpx; margin-top: 12rpx; color: #696359; font-size: 24rpx; }
.buyer { color: #777066; margin-left: auto; }
.empty { text-align: center; color: #777066; padding: 120rpx 0; }
.btn { margin-top: 40rpx; background: #e94716; color: #fff; border-radius: 20rpx; font-weight: 600; }
</style>
