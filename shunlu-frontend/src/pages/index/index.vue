<template>
  <view class="page">
<!-- #ifdef MP-WEIXIN -->
    <view class="location">
      <text>{{ userStore.user?.building }} · 同楼互助</text>
      <button open-type="share" class="invite">邀请室友 ↗</button>
    </view>
    <view class="cover">
      <image src="/static/mp-weixin/campus.png" mode="widthFix" />
      <view class="headline">{{ meal }}吃点啥？</view>
      <view class="lead">食堂到宿舍，顺手捎一份</view>
      <button class="publish" @click="post">＋ 找人带饭</button>
    </view>
    <view class="location">
      <text class="heading">带饭广场</text>
      <view class="row-right">
        <text class="muted">含{{ adjacentBuilding(userStore.user?.building || '') }}</text>
        <switch :checked="expand" color="#25815d" style="transform:scale(.82)" @change="onExpandChange" />
      </view>
    </view>
    <view class="sorts">
      <view :class="viewMode === 'ask' ? 'chosen' : ''" @click="viewMode = 'ask'">综合</view>
      <view :class="viewMode === 'run' ? 'chosen' : ''" @click="viewMode = 'run'">最早送达</view>
      <picker :range="canteens" :value="canteens.indexOf(canteen)" @change="pickCanteen">
        <view :class="canteen !== '全部食堂' ? 'chosen' : ''">{{ canteen }} ▾</view>
      </picker>
    </view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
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


    <!-- #endif -->    <view v-if="failed" class="error" @click="loadList()">部分订单刷新失败，点此重试</view>
    <view>
      <!-- #ifdef MP-WEIXIN -->
<view v-if="mine.length > 0">
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<view v-if="viewMode === 'ask' && mine.length > 0">
    <!-- #endif -->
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

      <!-- #ifdef MP-WEIXIN -->
<view v-if="mine.length" class="subhead">附近同学的需求</view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<view v-if="viewMode === 'run'" class="hint">按期望送达时间从早到晚排列</view>
    <!-- #endif -->

      <view class="search">
        <input v-model="query" placeholder="搜索食堂、档口或菜品" confirm-type="search" />
        <text v-if="query" @click="query = ''">清除</text>
      </view>
      <view class="section-title">
        {{ viewMode === 'ask' ? '待接单' : '顺路 · 待接单' }} · {{ board.length }}
      </view>
      <view v-if="loading" class="hint">正在更新订单…</view>
<!-- #ifdef MP-WEIXIN -->
      <view v-else-if="!failed && !board.length" class="blank">
        <view class="heading">{{ filtered ? '没找到匹配的饭单' : '这会儿还没人求带' }}</view>
        <view class="muted">{{ filtered ? '试试其他食堂或关键词' : '下拉刷新，或邀请室友来发第一单' }}</view>
        <button v-if="filtered" class="reset" @click="resetFilters">清空筛选</button>
        <button v-else-if="!expand" class="reset" @click="includeNext">看看相邻楼栋</button>
        <button v-else open-type="share" class="reset">发给室友</button>
      </view>
      <view v-for="o in board" :key="o.id" class="ticket" hover-class="pressed" @click="openOrder(o.id)">
        <view class="split">
          <text class="deadline">{{ o.expectTime ? o.expectTime + ' 前送达' : '时间不限' }}</text>
          <text class="fee">{{ Number(o.tip) > 0 ? '跑腿费 +¥' + o.tip : '顺路互助' }}</text>
        </view>
        <view class="stop"><text class="from">取</text>{{ o.canteen }} · {{ o.stallName }}</view>
        <view class="dish">{{ o.items }}</view>
        <view class="stop"><text class="to">送</text>{{ o.building }}　{{ floor(o.room) }}</view>
        <view class="split tear">
          <text class="muted">预计饭钱 ¥{{ o.estPrice }}</text>
          <text class="see">查看路线 ›</text>
        </view>
      </view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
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

    <!-- #endif -->    </view>
  </view>
</template>

<script setup lang="ts">
// #ifdef MP-WEIXIN
import { onShareAppMessage } from '@dcloudio/uni-app'
import { campusShare } from '../../weixin/campus'
onShareAppMessage(campusShare)
// #endif

import { ref, computed } from 'vue'
import { onLoad, onShow, onHide, onUnload } from '@dcloudio/uni-app'
import { getNearby, getMyOrders, fetchAllPages, type PageResp } from '../../api/index'
import { userStore, adjacentBuilding } from '../../stores/user'
import type { PushEvent } from '../../stores/push'

// #ifdef MP-WEIXIN
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { mealName, dormFloor } from '../../weixin/campus'
const meal = ref(mealName(new Date().getHours()))
const canteen = ref('全部食堂')
const canteens = computed(() => Array.from(new Set(['全部食堂', ...list.value.map(o => o.canteen).filter(Boolean)])))
const filtered = computed(() => !!query.value.trim() || canteen.value !== '全部食堂')
function pickCanteen(e: any) {
  canteen.value = canteens.value[Number(e.detail.value)] || '全部食堂'
}
function resetFilters() {
  query.value = ''
  canteen.value = '全部食堂'
}
function includeNext() {
  expand.value = true
  loadList()
}
onPullDownRefresh(async () => {
  try { await loadList() } finally { uni.stopPullDownRefresh() }
})
// #endif
const viewMode = ref<'ask' | 'run'>('ask')
const expand = ref(false)
const list = ref<any[]>([])
const mine = ref<any[]>([])
const ACTIVE_STATUS = ['待接单', '已接单', '已送达']

/** 顺路视角按期望送达时间排，越早越靠前 */
const board = computed(() => {
  const term = query.value.trim().toLowerCase()
  const matches = list.value
    // #ifdef MP-WEIXIN
    .filter(o => canteen.value === '全部食堂' || o.canteen === canteen.value)
    // #endif
    .filter(o => !term || [o.canteen, o.stallName, o.items]
    .some(value => value?.toLowerCase().includes(term)))
  if (viewMode.value !== 'run') return matches
  return matches.sort((a, b) =>
    (a.expectTime || '99:99').localeCompare(b.expectTime || '99:99')
  )
})

function floor(room: string) {
  // #ifdef MP-WEIXIN
  return dormFloor(room)
  // #endif
  // #ifndef MP-WEIXIN
  return room ? room.slice(0, -2) + '楼' : ''
  // #endif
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
    }), rows => {
      list.value = rows
      // #ifdef MP-WEIXIN
      if (!canteens.value.includes(canteen.value)) canteen.value = '全部食堂'
      // #endif
    }),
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
// #ifdef MP-WEIXIN
  meal.value = mealName(new Date().getHours())
// #endif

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
/* #ifdef MP-WEIXIN */
.location,.split,.sorts { display:flex; justify-content:space-between; align-items:center; }
.location { font-size:28rpx; font-weight:700; margin-bottom:18rpx; }
.invite,.reset { margin:0; background:#fff1d0; color:#903917; line-height:68rpx; padding:0 26rpx; border-radius:44rpx; font-size:26rpx; }
.cover { position:relative; overflow:hidden; border-radius:40rpx; padding:36rpx 30rpx; background:#ffda60; margin-bottom:32rpx; }
.cover image { position:absolute; bottom:0; right:-52rpx; width:380rpx; }
.headline { font-size:40rpx; }
.lead { margin:10rpx 0 24rpx; font-size:25rpx; }
.publish { width:240rpx; font-size:29rpx; line-height:82rpx; margin:0; }
.heading { font-size:36rpx; font-weight:800; }
.sorts { justify-content:flex-start; gap:14rpx; }
.sorts view { background:#efece4; padding:18rpx 26rpx; border-radius:44rpx; font-size:26rpx; }
.sorts .chosen,.reset { color:white; background:#29241f; }
.subhead { margin-top:28rpx; font-weight:bold; }
.ticket,.blank { padding:30rpx; background:white; border:2rpx solid #efeade; border-radius:32rpx; margin:20rpx 0; }
.deadline { color:#9d3611; font-weight:700; font-size:28rpx; }
.fee { background:#fff1c5; padding:8rpx 18rpx; border-radius:16rpx; font-size:25rpx; font-weight:700; }
.stop { display:flex; align-items:center; margin-top:22rpx; font-weight:700; font-size:31rpx; }
.from,.to { background:#ffda60; font-size:22rpx; line-height:42rpx; width:42rpx; border-radius:14rpx; text-align:center; margin-right:18rpx; }
.to { background:#c9f0d6; }
.dish { margin:8rpx 0 0 20rpx; padding-left:38rpx; border-left:3rpx dashed #d2cec4; font-size:27rpx; color:#655e56; }
.tear { border-top:2rpx dashed #e8e1d7; padding-top:22rpx; margin-top:26rpx; }
.see { font-size:28rpx; font-weight:bold; color:#b63309; }
.blank { text-align:center; line-height:1.9; padding:56rpx 20rpx; }
.reset { margin:24rpx auto 0; width:300rpx; }
.pressed { opacity:.7; }
/* #endif */
</style>
