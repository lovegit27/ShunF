<template>
  <view class="page">
    <view class="card">
      <view class="form-title">今天想吃什么？</view>
<!-- #ifdef MP-WEIXIN -->
      <view class="caption">同楼优先 · 60 分钟无人接单自动下架</view>
      <view v-if="stallError" class="retry" @click="loadStalls">档口加载失败，点此重试</view>
      <view v-else-if="!stalls.length" class="caption">{{ fetching ? '正在找档口…' : '暂时没有可选档口' }}</view>
      <view v-if="recent" class="again" @click="repeatMeal">再吃一次 · {{ recent.items }}　＋</view>
    <!-- #endif -->
      <view class="label">选档口</view>
      <picker :range="stallNames" :value="stallIndex" @change="onStallChange">
        <view class="field">{{ stallNames[stallIndex] || '请选择档口' }}</view>
      </picker>

      <view class="label">菜品与口味</view>
      <input class="field" v-model="form.items" placeholder="如：麻辣香锅（微辣）+ 米饭" />

      <view class="label">预估饭钱（¥）</view>
      <input class="field" type="digit" v-model="form.estPrice" placeholder="15" />

<!-- #ifdef MP-WEIXIN -->
      <view class="label">跑腿费 · 可选</view>
      <view class="quick">
        <view v-for="(fee,i) in tipValues" :key="fee" :class="tipIndex === i ? 'pick' : ''" @click="tipIndex = i">{{ fee ? '¥' + fee : '互助' }}</view>
      </view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
      <view class="label">跑腿费（默认 0 元，纯顺路帮忙）</view>
      <picker :range="tipNames" :value="tipIndex" @change="onTipChange">
        <view class="field">{{ tipNames[tipIndex] }}</view>
      </picker>


    <!-- #endif -->      <view class="label">送达宿舍号（同栋）</view>
      <input class="field" v-model="form.room" :placeholder="userStore.user ? userStore.user.room : '512'" />

      <view class="label">期望送达时间</view>
      <picker mode="time" :value="form.expectTime" @change="onTimeChange">
        <!-- #ifdef MP-WEIXIN -->
<view class="field">{{ form.expectTime || '选择今天的时间' }}　›</view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<view class="field">{{ form.expectTime }}　›</view>
    <!-- #endif -->
      </picker>

<!-- #ifdef MP-WEIXIN -->
      <view class="quick times">
        <view v-for="m in [20,30,45]" :key="m" @click="setTime(m)">{{ m }} 分钟后</view>
      </view>
    <!-- #endif -->
      <view class="label">备注</view>
      <input class="field" v-model="form.remark" placeholder="不要香菜 / 多加辣…" />

      <view class="switch-row">
        <text class="grow">本单完成后向对方展示我的爱好</text>
        <switch :checked="form.showTagsAfter" color="#e94716" style="transform: scale(0.8)" @change="onShowTagsChange" />
      </view>

<!-- #ifdef MP-WEIXIN -->
      <view class="checkout">
        <view><view class="amount">预计 ¥{{ total }}</view><view class="caption">含跑腿费 ¥{{ tipValues[tipIndex] }} · 线下结算</view></view>
        <button :disabled="submitting || !stalls.length" @click="submit">{{ submitting ? '发布中…' : '确认发单' }}</button>
      </view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
      <button class="btn" :disabled="submitting" @click="submit">{{ submitting ? '发布中…' : '发布带饭 · 预计 ¥' + total }}</button>
    <!-- #endif -->
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getStalls, createOrder } from '../../api/index'
import { userStore } from '../../stores/user'

// #ifdef MP-WEIXIN
import { deliveryTime, confirmStep } from '../../weixin/campus'
let timeChosen = false
const fetching = ref(false)
const stallError = ref(false)
const recent = ref<{ stallId: number; items: string; price: string } | null>(null)
function repeatMeal() {
  const meal = recent.value
  if (!meal) return
  const i = stalls.value.findIndex(s => s.id === meal.stallId)
  if (i < 0) return
  stallIndex.value = i
  form.value.items = meal.items
  form.value.estPrice = meal.price
  if (!timeChosen) form.value.expectTime = deliveryTime(30)
}
function setTime(minutes: number) {
  const next = deliveryTime(minutes)
  if (!next) {
    uni.showToast({ title: '请选择今天内的时间', icon: 'none' })
    return
  }
  timeChosen = true
  form.value.expectTime = next
}
async function loadStalls() {
  if (fetching.value) return
  fetching.value = true
  stallError.value = false
  try {
    stalls.value = await getStalls()
  } catch {
    stallError.value = true
  } finally {
    fetching.value = false
  }
}
onLoad(loadStalls)
// #endif
const stalls = ref<any[]>([])
const stallIndex = ref(0)
const tipIndex = ref(0)
const tipNames = ['0 元', '1 元', '2 元', '3 元', '5 元']
const tipValues = [0, 1, 2, 3, 5]
const submitting = ref(false)

const initialForm = () => ({
  items: '',
  estPrice: '15',
  room: '',
  expectTime: '12:00',
  remark: '',
  showTagsAfter: true,
})

const form = ref(initialForm())
const total = computed(() => ((Number(form.value.estPrice) || 0) + tipValues[tipIndex.value]).toFixed(2))

function onTimeChange(e: any) {
  // #ifdef MP-WEIXIN
  timeChosen = true
  // #endif
  form.value.expectTime = e.detail.value
}

const stallNames = computed(() =>
  stalls.value.map((s) => s.canteen + ' · ' + s.name + '（约¥' + s.avgPrice + '）')
)

// #ifndef MP-WEIXIN
onLoad(() => {
  getStalls()
    .then((data: any) => {
      stalls.value = (data as any[]) || []
    })
    .catch(() => {})
})

// #endif
onShow(() => {
  // #ifdef MP-WEIXIN
  if (!timeChosen) {
    form.value.expectTime = deliveryTime(30)
  }
  // #endif
  if (!userStore.isLogin()) {
    uni.reLaunch({ url: '/pages/login/login' })
  }
})

function onStallChange(e: any) {
  stallIndex.value = Number(e.detail.value)
}
function onTipChange(e: any) {
  tipIndex.value = Number(e.detail.value)
}
function onShowTagsChange(e: any) {
  form.value.showTagsAfter = !!e.detail.value
}

async function submit() {
  if (submitting.value) return
  if (form.value.room.trim() && !/^\d{3,5}$/.test(form.value.room.trim())) {
    uni.showToast({ title: '宿舍号应为 3 至 5 位数字', icon: 'none' })
    return
  }
  if (!form.value.items.trim()) {
    uni.showToast({ title: '请填写菜品', icon: 'none' })
    return
  }
  const stall = stalls.value[stallIndex.value]
  if (!stall) {
    uni.showToast({ title: '请选择档口', icon: 'none' })
    return
  }
  const estPrice = Number(form.value.estPrice)
  if (!/^\d{1,8}(\.\d{1,2})?$/.test(form.value.estPrice.trim())) {
    uni.showToast({ title: '请填写正确的预估饭钱', icon: 'none' })
    return
  }
  submitting.value = true
  try {
// #ifdef MP-WEIXIN
    if (!form.value.expectTime || form.value.expectTime <= deliveryTime(0)) {
      uni.showToast({ title: '请选择今天稍晚的送达时间', icon: 'none' })
      return
    }
    const room = form.value.room.trim() || userStore.user?.room
    const ok = await confirmStep('核对这份饭单',
      [stall.canteen + ' · ' + stall.name, form.value.items.trim(),
        form.value.expectTime + ' 前送到 ' + userStore.user?.building + ' ' + room,
        '预计 ¥' + total.value + '（含跑腿费 ¥' + tipValues[tipIndex.value] + '），线下结算。'].join('\n'), '发布')
    if (!ok) return
    if (form.value.expectTime <= deliveryTime(0)) {
      uni.showToast({ title: '送达时间已过，请重新选择', icon: 'none' })
      return
    }
// #endif
    const order: any = await createOrder({
      stallId: stall.id,
      items: form.value.items.trim(),
      estPrice,
      tip: tipValues[tipIndex.value],
      room: form.value.room.trim(),
      expectTime: form.value.expectTime.trim(),
      remark: form.value.remark.trim(),
      showTagsAfter: form.value.showTagsAfter,
    })
// #ifdef MP-WEIXIN
    recent.value = { stallId: stall.id, items: form.value.items.trim(), price: String(estPrice) }
// #endif
    form.value = { ...initialForm(), showTagsAfter: form.value.showTagsAfter }
    tipIndex.value = 0
    // #ifdef MP-WEIXIN
    timeChosen = false
    stallIndex.value = 0
    form.value.expectTime = deliveryTime(30)
    // #endif
    uni.showToast({ title: '发布成功', icon: 'success' })
    uni.navigateTo({ url: '/pages/order/order?id=' + order.id })
  } catch (e) {
    // request 已统一提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; }
.switch-row { display: flex; align-items: center; margin-top: 28rpx; }
.grow { flex: 1; font-size: 26rpx; color: #2b2620; }
.btn { margin-top: 40rpx; background: #e94716; color: #fff; border-radius: 20rpx; font-weight: 600; }
/* #ifdef MP-WEIXIN */
.page { padding-bottom:calc(176rpx + env(safe-area-inset-bottom)); }
.form-title { margin-bottom:10rpx; }
.caption { color:#6f6354; font-size:24rpx; line-height:1.6; }
.retry,.again { margin-top:22rpx; padding:24rpx; background:#fff3cd; border-radius:20rpx; font-size:27rpx; color:#903617; overflow:hidden; white-space:nowrap; text-overflow:ellipsis; }
.quick,.checkout { display:flex; align-items:center; gap:12rpx; }
.quick view { flex:1; padding:20rpx 0; text-align:center; border-radius:22rpx; font-size:27rpx; background:#f4f2ec; }
.quick .pick { background:#ffda60; font-weight:bold; }
.times { margin-top:14rpx; }
.checkout { position:fixed; bottom:0; left:0; right:0; z-index:5; padding:22rpx 32rpx calc(22rpx + env(safe-area-inset-bottom)); background:white; box-shadow:0 -6rpx 30rpx #3823000d; justify-content:space-between; }
.amount { font-size:36rpx; font-weight:800; }
.checkout button { background:#dc4314; color:white; margin:0; border-radius:48rpx; line-height:92rpx; width:264rpx; font-size:32rpx; }
.checkout button[disabled] { background:#ded9cf; color:#655c4f; }
/* #endif */
</style>
