<template>
  <view class="page">
    <view class="card">
      <view class="form-title">今天想吃什么？</view>
      <view class="label">选档口</view>
      <picker :range="stallNames" :value="stallIndex" @change="onStallChange">
        <view class="field">{{ stallNames[stallIndex] || '请选择档口' }}</view>
      </picker>

      <view class="label">菜品与口味</view>
      <input class="field" v-model="form.items" placeholder="如：麻辣香锅（微辣）+ 米饭" />

      <view class="label">预估饭钱（¥）</view>
      <input class="field" type="digit" v-model="form.estPrice" placeholder="15" />

      <view class="label">跑腿费（默认 0 元，纯顺路帮忙）</view>
      <picker :range="tipNames" :value="tipIndex" @change="onTipChange">
        <view class="field">{{ tipNames[tipIndex] }}</view>
      </picker>

      <view class="label">送达宿舍号（同栋）</view>
      <input class="field" v-model="form.room" :placeholder="userStore.user ? userStore.user.room : '512'" />

      <view class="label">期望送达时间</view>
      <picker mode="time" :value="form.expectTime" @change="onTimeChange">
        <view class="field">{{ form.expectTime }}　›</view>
      </picker>

      <view class="label">备注</view>
      <input class="field" v-model="form.remark" placeholder="不要香菜 / 多加辣…" />

      <view class="switch-row">
        <text class="grow">本单完成后向对方展示我的爱好</text>
        <switch :checked="form.showTagsAfter" color="#e94716" style="transform: scale(0.8)" @change="onShowTagsChange" />
      </view>

      <button class="btn" :disabled="submitting" @click="submit">{{ submitting ? '发布中…' : '发布带饭 · 预计 ¥' + total }}</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getStalls, createOrder } from '../../api/index'
import { userStore } from '../../stores/user'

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
  form.value.expectTime = e.detail.value
}

const stallNames = computed(() =>
  stalls.value.map((s) => s.canteen + ' · ' + s.name + '（约¥' + s.avgPrice + '）')
)

onLoad(() => {
  getStalls()
    .then((data: any) => {
      stalls.value = (data as any[]) || []
    })
    .catch(() => {})
})

onShow(() => {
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
    form.value = { ...initialForm(), showTagsAfter: form.value.showTagsAfter }
    tipIndex.value = 0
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
</style>
