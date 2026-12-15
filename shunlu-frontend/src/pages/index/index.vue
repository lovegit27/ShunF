<template>
  <view class="page">
    <view class="seg">
      <view :class="['seg-item', viewMode === 'ask' ? 'active' : '']" @click="viewMode = 'ask'">我想带饭</view>
      <view :class="['seg-item', viewMode === 'run' ? 'active' : '']" @click="viewMode = 'run'">顺路带饭</view>
    </view>

    <view class="bar">
      <text class="muted">{{ userStore.user ? userStore.user.building : '未登录' }}</text>
      <view class="row-right">
        <switch :checked="expand" color="#2f9e6f" style="transform: scale(0.8)" @change="onExpandChange" />
        <text class="muted small">相邻楼栋</text>
      </view>
    </view>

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
            <text>📍 {{ o.building }} · {{ floor(o.room) }}</text>
            <text>⏰ {{ o.expectTime }} 前</text>
            <text v-if="o.runnerName" class="buyer">{{ o.runnerName }} 已接单</text>
          </view>
        </view>
        <view class="divider"></view>
      </view>

      <view v-if="viewMode === 'run'" class="hint">顺路视角：按期望送达时间排序，捎一单就好</view>

      <view class="section-title">
        {{ viewMode === 'ask' ? '待接单' : '顺路 · 待接单' }} · {{ board.length }}
      </view>
      <view v-if="board.length === 0" class="empty">暂时没有待接的单</view>
      <view v-for="o in board" :key="o.id" class="card" @click="openOrder(o.id)">
        <view class="card-head">
          <text class="stall">{{ o.canteen }} · {{ o.stallName }}</text>
          <text class="badge">{{ o.tip > 0 ? '小费 ¥' + o.tip : '0 元跑腿' }}</text>
        </view>
        <view class="muted">{{ o.items }}</view>
        <view class="meta">
          <text>📍 {{ o.building }} · {{ floor(o.room) }}</text>
          <text>⏰ {{ o.expectTime }} 前</text>
          <text class="buyer">{{ o.buyerName }} 求带</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { getNearby, getMyOrders, fetchAllPages } from '../../api/index'
import { userStore, adjacentBuilding } from '../../stores/user'
import type { PushEvent } from '../../stores/push'

const viewMode = ref<'ask' | 'run'>('ask')
const expand = ref(false)
const list = ref<any[]>([])
const mine = ref<any[]>([])
const ACTIVE_STATUS = ['待接单', '已接单', '已送达']

/** 顺路视角按期望送达时间排，越早越靠前 */
const board = computed(() => {
  if (viewMode.value !== 'run') {
    return list.value
  }
  return [...list.value].sort((a, b) =>
    (a.expectTime || '99:99').localeCompare(b.expectTime || '99:99')
  )
})

function floor(room: string) {
  return room ? room[0] + '楼' : ''
}

function statusClass(status: string) {
  if (status === '待接单') return 'wait'
  if (status === '已接单') return 'run'
  return 'deliver'
}

async function loadList() {
  if (!userStore.isLogin() || !userStore.user) {
    list.value = []
    mine.value = []
    return
  }
  const user = userStore.user
  try {
    list.value = await fetchAllPages<any>((page, size) =>
      getNearby({
        building: user.building,
        adjacent: adjacentBuilding(user.building),
        expand: expand.value,
        page,
        size,
      }) as any
    )
  } catch (e) {
    list.value = []
  }
  try {
    const allMine = await fetchAllPages<any>((page, size) => getMyOrders(page, size) as any)
    mine.value = allMine.filter(
      (o) => o.buyerId === user.id && ACTIVE_STATUS.includes(o.status)
    )
  } catch (e) {
    mine.value = []
  }
}

function onPush(evt: PushEvent) {
  if (evt.type.startsWith('order.')) {
    loadList()
  }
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
  loadList()
})

function onExpandChange(e: any) {
  expand.value = !!e.detail.value
  loadList()
}

function openOrder(id: number) {
  uni.navigateTo({ url: '/pages/order/order?id=' + id })
}
</script>

<style scoped>
.page { padding: 16rpx; background: #f6f4ef; min-height: 100vh; }
.seg { display: flex; background: #eae5db; border-radius: 24rpx; padding: 6rpx; margin-bottom: 24rpx; }
.seg-item { flex: 1; text-align: center; padding: 16rpx; border-radius: 20rpx; font-weight: 600; color: #8a8378; }
.seg-item.active { background: #fff; color: #2b2620; }
.bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20rpx; }
.row-right { display: flex; align-items: center; gap: 8rpx; }
.section-title { font-size: 26rpx; color: #8a8378; margin: 24rpx 4rpx 16rpx; }
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 22rpx; }
.card-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10rpx; }
.stall { font-weight: 700; font-size: 30rpx; }
.badge { font-size: 22rpx; background: #fff0e6; color: #d0601c; padding: 4rpx 14rpx; border-radius: 10rpx; }
.badge.wait { background: #fff0e6; color: #d0601c; }
.badge.run { background: #eaf1fb; color: #2f5fa8; }
.badge.deliver { background: #e6f6ee; color: #2f9e6f; }
.divider { height: 1rpx; background: #e8e2d8; margin: 8rpx 4rpx 0; }
.hint { font-size: 23rpx; color: #b6aea0; background: #fff7ef; border-radius: 14rpx; padding: 14rpx 20rpx; margin-bottom: 4rpx; }
.muted { color: #8a8378; font-size: 26rpx; }
.small { font-size: 22rpx; }
.meta { display: flex; flex-wrap: wrap; gap: 8rpx 24rpx; margin-top: 12rpx; color: #8a8378; font-size: 24rpx; }
.buyer { color: #b6aea0; margin-left: auto; }
.empty { text-align: center; color: #b6aea0; padding: 120rpx 0; }
.btn { margin-top: 40rpx; background: #ff7a2f; color: #fff; border-radius: 20rpx; font-weight: 600; }
</style>
