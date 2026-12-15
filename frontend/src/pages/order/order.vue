<template>
  <view class="page">
    <view v-if="!order" class="empty">加载中…</view>

    <view v-else>
      <view class="banner" :class="bannerClass">{{ bannerText }}</view>

      <view class="card">
        <view class="card-head">
          <text class="stall">{{ order.canteen }} · {{ order.stallName }}</text>
          <text class="badge">{{ order.tip > 0 ? '小费 ¥' + order.tip : '0 元跑腿' }}</text>
        </view>
        <view class="muted">{{ order.items }}</view>
        <view v-if="order.remark" class="muted small">📝 {{ order.remark }}</view>
        <view class="meta">
          <text>⏰ {{ order.expectTime }} 前</text>
          <text class="price">预估 ¥{{ order.estPrice }}</text>
        </view>
        <view v-if="order.actualPrice != null" class="muted small">实付 ¥{{ order.actualPrice }}</view>
      </view>

      <view class="card">
        <view class="label">下单方</view>
        <view class="person">{{ order.buyerName }} · {{ order.building }} {{ order.room }}</view>
        <view v-if="order.runnerName">
          <view class="label">顺路方</view>
          <view class="person">{{ order.runnerName }}</view>
        </view>
      </view>

      <view class="actions">
        <button
          v-if="role === 'buyer' && (order.status === '待接单' || order.status === '已接单')"
          class="btn danger"
          @click="doCancel"
        >取消订单</button>

        <view v-if="role === 'buyer' && order.status === '已送达'" class="pay-box">
          <view class="label">实付饭钱（¥）</view>
          <input class="field" type="digit" v-model="actualPrice" placeholder="按实际支付填写" />
          <view class="muted small">线下结算，多退少补；默认按预估金额</view>
        </view>

        <button
          v-if="role === 'buyer' && order.status === '已送达'"
          class="btn green"
          @click="doConfirm"
        >确认收货</button>

        <button
          v-if="role !== 'buyer' && order.status === '待接单'"
          class="btn"
          @click="doAccept"
        >顺路，我接单 🙋</button>

        <button
          v-if="role === 'runner' && order.status === '已接单'"
          class="btn green"
          @click="doDeliver"
        >我已送达</button>

        <button
          v-if="role === 'runner' && order.status === '已接单'"
          class="btn ghost danger"
          @click="doCancel"
        >取消接单</button>
      </view>

      <view v-if="role !== 'viewer' && partnerId" class="card safety-card">
        <view class="label">安全与隐私</view>
        <view class="safety-row">
          <button class="btn ghost safety-btn" @click="doReport">举报对方</button>
          <button class="btn ghost danger safety-btn" @click="doBlock">拉黑对方</button>
        </view>
        <view class="muted small">拉黑后互相看不到对方的单，也不能互相接单 / 邀约</view>
      </view>

      <!-- ============ 破冰：完成后才有 ============ -->
      <view v-if="order.status === '已完成'" class="icebreak">
        <view class="section-title">🙏 表达感谢（无评分，只有温暖）</view>
        <view class="card">
          <input
            v-if="social && social.canThanks"
            class="field"
            v-model="thanksMessage"
            placeholder="留一句想说的话（可选）"
          />
          <view v-if="social && social.canThanks" class="chip-row">
            <view v-for="t in THANK_TYPES" :key="t.value" class="chip" @click="doThanks(t.value)">
              {{ t.label }}
            </view>
          </view>
          <view v-else-if="social" class="muted small">你已经表达过心意了，谢谢这次相遇 🌿</view>

          <view v-if="social && social.thanks && social.thanks.length" class="thanks-list">
            <view v-for="t in social.thanks" :key="t.id" class="thanks-item">
              <text class="thanks-who">{{ t.fromName }} → {{ t.toName }}</text>
              <text class="thanks-type">{{ t.type }}</text>
              <view v-if="t.message" class="muted small">「{{ t.message }}」</view>
            </view>
          </view>
        </view>

        <view class="section-title">🤝 破冰 · 结缘</view>
        <view class="card">
          <!-- 已是好友 -->
          <view v-if="social && social.areFriends" class="friend-box">
            <view class="friend-title">🎉 你们已经是好朋友了</view>
            <view class="muted small">第一次因为「{{ social.friendSource || '带饭' }}」相遇</view>
          </view>

          <!-- 对方发来待回应的邀约 -->
          <view v-else-if="social && social.receivedInvite" class="invite-box">
            <view class="friend-title">💌 对方邀你一起「{{ social.receivedInvite.type }}」</view>
            <view v-if="social.receivedInvite.message" class="muted small">「{{ social.receivedInvite.message }}」</view>
            <view class="chip-row" style="margin-top: 16rpx">
              <view class="chip" @click="doRespond(true)">接受 🤝</view>
              <view class="chip ghost" @click="doRespond(false)">婉拒</view>
            </view>
          </view>

          <!-- 我已发出，等回应 -->
          <view v-else-if="social && social.pendingInvite" class="muted">
            已发出「{{ social.pendingInvite.type }}」邀约，等对方回应…
          </view>

          <!-- 可以发起邀约 -->
          <view v-else-if="social">
            <view v-if="visibleTags.length" class="tag-block">
              <view v-if="social.sharedTags.length" class="shared">
                你们都喜欢
                <text class="tag" v-for="t in social.sharedTags" :key="t">{{ t }}</text>
              </view>
              <view v-else class="muted small">看看对方的爱好：</view>
              <view class="tag-line">
                <text class="who">我</text>
                <text class="tag" v-for="t in myTags" :key="'m' + t">{{ t }}</text>
                <text v-if="!myTags.length" class="muted small">（隐藏）</text>
              </view>
              <view class="tag-line">
                <text class="who">对方</text>
                <text class="tag" v-for="t in social.partnerTags" :key="'p' + t">{{ t }}</text>
                <text v-if="!social.partnerTags.length" class="muted small">（隐藏）</text>
              </view>
            </view>
            <view v-else class="muted small">双方都没有公开爱好，那就只留下这份感谢吧 🌿</view>

            <button class="btn green" style="margin-top: 24rpx" @click="doInvite">
              发起邀约 🤝
            </button>
            <view class="muted small" style="margin-top: 12rpx">婉拒不显示负面、不追问，之后照样可以带饭</view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import {
  getOrder,
  acceptOrder,
  deliverOrder,
  confirmOrder,
  cancelOrder,
  getOrderSocial,
  sendThanks,
  sendInvite,
  respondInvite,
  reportOrder,
  blockUser,
} from '../../api/index'
import { userStore } from '../../stores/user'
import type { PushEvent } from '../../stores/push'
import { THANK_TYPES, INVITE_TYPES } from '../../constants/tags'

const order = ref<any>(null)
const social = ref<any>(null)
const id = ref('')
const thanksMessage = ref('')
const actualPrice = ref('')

const CANCEL_REASONS_BUYER = ['临时有事', '不想吃了', '和对方协商取消', '其他']
const CANCEL_REASONS_RUNNER = ['临时有事', '路线不方便', '和对方协商取消', '其他']
const REPORT_REASONS = ['爽约', '骚扰', '虚假信息', '其他']

const role = computed(() => {
  if (!order.value || !userStore.user) {
    return ''
  }
  if (order.value.buyerId === userStore.user.id) {
    return 'buyer'
  }
  if (order.value.runnerId === userStore.user.id) {
    return 'runner'
  }
  return 'viewer'
})

/** 这一单里的另一方；没有接单方或自己不是参与者时为空 */
const partnerId = computed(() => {
  if (!order.value) {
    return null
  }
  if (role.value === 'buyer') {
    return order.value.runnerId || null
  }
  if (role.value === 'runner') {
    return order.value.buyerId || null
  }
  return null
})

/** 我看到的「我的标签」：买家看 social.myTags，跑腿方看 social.partnerTags 之前需区分 */
const myTags = computed(() => (social.value ? social.value.myTags || [] : []))
const visibleTags = computed(() => {
  if (!social.value) {
    return []
  }
  return [...(social.value.myTags || []), ...(social.value.partnerTags || [])]
})

const bannerText = computed(() => {
  const s = order.value ? order.value.status : ''
  if (s === '待接单') return '⏳ 等待顺路伙伴接单'
  if (s === '已接单') return '🚴 已接单，配送中'
  if (s === '已送达') return '📍 已送达，等待确认'
  if (s === '已完成') return '✅ 已完成，感谢这次相遇'
  if (s === '已取消') return '⛔ 订单已取消'
  if (s === '已下架') return '⌛ 超时无人接单，已自动下架'
  return ''
})

const bannerClass = computed(() => {
  const s = order.value ? order.value.status : ''
  if (s === '已完成') return 'done'
  if (s === '已接单' || s === '已送达') return 'run'
  if (s === '已取消' || s === '已下架') return 'cancel'
  return 'wait'
})

async function load() {
  try {
    order.value = await getOrder(id.value)
    if (order.value && order.value.status === '已送达' && !actualPrice.value) {
      actualPrice.value = String(order.value.estPrice ?? '')
    }
    if (order.value && order.value.status === '已完成') {
      await loadSocial()
    }
  } catch (e) {
    // request 已统一提示
  }
}

async function loadSocial() {
  try {
    social.value = await getOrderSocial(id.value)
  } catch (e) {}
}

function onPush(evt: PushEvent) {
  if (evt.data && String(evt.data.orderId ?? '') === String(id.value)) {
    load()
  }
}

onLoad((options: any) => {
  if (!userStore.isLogin()) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  id.value = options.id
  uni.$on('push:event', onPush)
  load()
})

onUnload(() => {
  uni.$off('push:event', onPush)
})

async function doAccept() {
  try {
    order.value = await acceptOrder(id.value)
    uni.showToast({ title: '接单成功', icon: 'success' })
  } catch (e) {}
}

async function doDeliver() {
  try {
    order.value = await deliverOrder(id.value)
    uni.showToast({ title: '已送达', icon: 'success' })
  } catch (e) {}
}

async function doConfirm() {
  const price = Number(actualPrice.value)
  if (actualPrice.value === '' || Number.isNaN(price) || price < 0) {
    uni.showToast({ title: '请填写正确的实付饭钱', icon: 'none' })
    return
  }
  try {
    order.value = await confirmOrder(id.value, price)
    uni.showToast({ title: '已完成', icon: 'success' })
    await loadSocial()
  } catch (e) {}
}

async function doCancel() {
  const reasons = role.value === 'runner' ? CANCEL_REASONS_RUNNER : CANCEL_REASONS_BUYER
  uni.showActionSheet({
    itemList: reasons,
    success: async (res) => {
      try {
        order.value = await cancelOrder(id.value, reasons[res.tapIndex])
        uni.showToast({ title: role.value === 'runner' ? '已取消接单' : '已取消', icon: 'none' })
        await load()
      } catch (e) {}
    },
  })
}

function doReport() {
  uni.showActionSheet({
    itemList: REPORT_REASONS,
    success: async (res) => {
      try {
        await reportOrder({ orderId: id.value, reason: REPORT_REASONS[res.tapIndex] })
        uni.showToast({ title: '已提交，我们会核实', icon: 'none' })
      } catch (e) {}
    },
  })
}

function doBlock() {
  uni.showModal({
    title: '拉黑对方？',
    content: '拉黑后你们互相看不到对方的单，也不能互相接单 / 邀约。',
    success: async (res) => {
      if (!res.confirm || !partnerId.value) {
        return
      }
      try {
        await blockUser(partnerId.value)
        uni.showToast({ title: '已拉黑', icon: 'none' })
      } catch (e) {}
    },
  })
}

async function doThanks(type: string) {
  try {
    await sendThanks(id.value, { type, message: thanksMessage.value.trim() })
    thanksMessage.value = ''
    uni.showToast({ title: '心意已送达', icon: 'success' })
    await loadSocial()
  } catch (e) {}
}

function doInvite() {
  uni.showActionSheet({
    itemList: INVITE_TYPES,
    success: async (res) => {
      const type = INVITE_TYPES[res.tapIndex]
      try {
        await sendInvite({
          orderId: id.value,
          type,
          message: '带饭认识的，一起' + type + '？',
        })
        uni.showToast({ title: '邀约已发出', icon: 'success' })
        await loadSocial()
      } catch (e) {}
    },
  })
}

async function doRespond(accept: boolean) {
  try {
    await respondInvite(social.value.receivedInvite.id, accept)
    uni.showToast({ title: accept ? '成为好友 🎉' : '已婉拒', icon: 'none' })
    await loadSocial()
  } catch (e) {}
}
</script>

<style scoped>
.page { padding: 16rpx; background: #f6f4ef; min-height: 100vh; }
.banner { border-radius: 22rpx; padding: 24rpx 28rpx; margin-bottom: 22rpx; font-size: 27rpx; }
.banner.wait { background: #fff0e6; color: #d0601c; }
.banner.run { background: #eaf1fb; color: #2f5fa8; }
.banner.done { background: #e6f6ee; color: #2f9e6f; }
.banner.cancel { background: #f6e9ea; color: #e5484d; }
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 22rpx; }
.card-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10rpx; }
.stall { font-weight: 700; font-size: 30rpx; }
.badge { font-size: 22rpx; background: #fff0e6; color: #d0601c; padding: 4rpx 14rpx; border-radius: 10rpx; }
.muted { color: #8a8378; font-size: 26rpx; }
.small { font-size: 22rpx; }
.meta { display: flex; justify-content: space-between; margin-top: 14rpx; color: #8a8378; font-size: 24rpx; }
.price { color: #d0601c; font-weight: 700; }
.label { font-size: 26rpx; color: #8a8378; margin: 16rpx 4rpx 8rpx; }
.person { font-size: 28rpx; color: #2b2620; }
.actions { margin-top: 10rpx; }
.pay-box { margin-top: 20rpx; }
.btn { margin-top: 20rpx; border-radius: 20rpx; font-weight: 600; }
.btn.danger { background: #fff; color: #e5484d; border: 1rpx solid #f3c6c8; }
.btn.green { background: #2f9e6f; color: #fff; }
.btn.ghost { background: #fff; color: #2b2620; }
.empty { text-align: center; color: #b6aea0; padding: 160rpx 0; }

/* 破冰区 */
.icebreak { margin-top: 30rpx; }
.section-title { font-size: 27rpx; font-weight: 700; color: #2b2620; margin: 26rpx 6rpx 14rpx; }
.field { background: #faf8f4; border: 1rpx solid #ece7dd; border-radius: 18rpx; padding: 20rpx 24rpx; font-size: 26rpx; }
.chip-row { display: flex; flex-wrap: wrap; gap: 16rpx; margin-top: 20rpx; }
.chip { background: #fff0e6; color: #d0601c; border-radius: 999rpx; padding: 16rpx 32rpx; font-size: 26rpx; font-weight: 600; }
.chip.ghost { background: #f4f0e8; color: #8a8378; }
.thanks-list { margin-top: 20rpx; }
.thanks-item { padding: 14rpx 0; border-top: 1rpx solid #f1ece2; }
.thanks-who { font-size: 25rpx; color: #2b2620; }
.thanks-type { font-size: 23rpx; color: #2f9e6f; margin-left: 12rpx; }
.friend-box { background: #e6f6ee; border-radius: 20rpx; padding: 24rpx; }
.friend-title { font-size: 28rpx; font-weight: 700; color: #2f9e6f; }
.invite-box { background: #fff0e6; border-radius: 20rpx; padding: 24rpx; }
.tag-block { margin-top: 6rpx; }
.shared { font-size: 27rpx; color: #2b2620; font-weight: 600; margin-bottom: 16rpx; }
.tag-line { margin-top: 12rpx; font-size: 25rpx; color: #8a8378; }
.who { margin-right: 12rpx; color: #2b2620; }
.tag { display: inline-block; background: #eef4ff; color: #2f5fa8; border-radius: 10rpx; padding: 4rpx 16rpx; font-size: 23rpx; margin: 4rpx 8rpx 4rpx 0; }
.safety-card { margin-top: 22rpx; }
.safety-row { display: flex; gap: 16rpx; margin: 12rpx 0; }
.safety-btn { flex: 1; margin-top: 0; font-size: 26rpx; padding: 0 12rpx; height: 68rpx; line-height: 68rpx; }
.safety-btn.danger { color: #e5484d; border-color: #f3c6c8; }
</style>
