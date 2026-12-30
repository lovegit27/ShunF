<template>
  <view class="page">
    <view v-if="userStore.isLogin()">
      <view class="card">
        <view class="nick">{{ userStore.user?.nickname }}</view>
        <view class="muted">{{ userStore.user?.gender }}生 · {{ userStore.user?.building }} · {{ userStore.user?.room }}</view>
        <!-- #ifdef H5 -->
        <button v-if="!editingDorm" class="edit-dorm" @click="startDormEdit">修改宿舍</button>
        <view v-else class="address">
          <DormPicker v-model="building" :gender="userStore.user?.gender" :disabled="savingDorm" />
          <view class="label">宿舍号</view>
          <input class="field" v-model="room" type="number" maxlength="5" placeholder="3 至 5 位数字" />
          <view class="muted">仅影响之后的发单和匹配，已有订单地址不变。</view>
          <view class="dorm-actions">
            <button :disabled="savingDorm" @click="editingDorm = false">取消</button>
            <button :disabled="savingDorm" @click="saveDorm">保存宿舍</button>
          </view>
        </view>
        <!-- #endif -->
        <view class="tag-line">
          <text v-if="myTags.length === 0" class="muted small">还没选兴趣标签</text>
          <text class="tag" v-for="t in myTags" :key="t">{{ t }}</text>
        </view>
        <view class="muted small">当前可见性：{{ visibilityLabel(userStore.user?.tagVisibility) }}</view>
      </view>

<!-- #ifdef MP-WEIXIN -->
      <view class="my-run" v-if="activeOrders.length">
        <view class="title">进行中 · {{ activeOrders.length }}</view>
        <view class="route" v-for="o in activeOrders" :key="o.id" @click="openOrder(o.id)">
          <view>
            <view>{{ o.canteen }} → {{ o.building }}</view>
            <view class="muted">{{ o.runnerId === userStore.user?.id ? '我来带' : '我发布' }} · {{ o.expectTime || '时间不限' }}</view>
          </view>
          <text>{{ o.status }} ›</text>
        </view>
      </view>
      <button open-type="share" class="roommates">邀请室友一起用　↗</button>
    <!-- #endif -->
      <!-- 好友统计（私密、故事化） -->
      <view class="card friend-card">
        <view class="friend-count">通过带饭认识了 {{ friends.count }} 个朋友</view>
        <view class="muted small">不做排行、不做对比，只有你自己能看到</view>
      </view>

      <template v-if="friends.friends && friends.friends.length">
        <view class="section-title">🎉 结缘卡片</view>
        <view v-for="f in friends.friends" :key="f.id" class="yuan-card">
          <view class="yuan-big">🎉</view>
          <view class="yuan-title">和 {{ f.partnerName }} 结缘</view>
          <view class="muted small">第一次因为「{{ f.stallName || '带饭' }}」相遇</view>
        </view>
      </template>

      <!-- 我的订单 -->
      <view class="section-title">📦 我的订单</view>
      <view class="order-tabs">
        <view :class="['order-tab', orderTab === 'published' ? 'on' : '']" @click="orderTab = 'published'">
          我发布的 {{ published.length }}
        </view>
        <view :class="['order-tab', orderTab === 'taken' ? 'on' : '']" @click="orderTab = 'taken'">
          我接的单 {{ taken.length }}
        </view>
      </view>
      <view v-if="currentOrders.length === 0" class="card muted">
        {{ orderTab === 'published' ? '还没有发布过订单' : '还没有接过单' }}
      </view>
      <view
        v-for="o in currentOrders"
        :key="'o' + o.id"
        class="card order-card"
        @click="openOrder(o.id)"
      >
        <view class="row">
          <text class="order-stall">{{ o.canteen }} · {{ o.stallName }}</text>
          <text :class="['badge', statusClass(o.status)]">{{ o.status }}</text>
        </view>
        <view class="muted">{{ o.items }}</view>
        <view class="order-meta">
          <text v-if="orderTab === 'published'">{{ o.runnerName ? o.runnerName + ' 顺路' : '等待顺路' }}</text>
          <text v-else>{{ o.buyerName }} 求带</text>
          <text>⏰ {{ o.expectTime || '--' }} 前</text>
          <text v-if="o.actualPrice != null">实付 ¥{{ o.actualPrice }}</text>
        </view>
      </view>

      <!-- 拉黑名单 -->
      <view class="section-title">🚫 拉黑名单</view>
      <view v-if="blocks.length === 0" class="card muted">还没有拉黑任何人</view>
      <view v-else class="card">
        <view v-for="b in blocks" :key="b.id" class="block-row">
          <text class="who">{{ b.blockedName }} · {{ b.blockedBuilding }}</text>
          <view class="chip ghost" @click="doUnblock(b)">解除</view>
        </view>
      </view>

      <!-- 设置：兴趣标签与可见性 -->
      <view class="section-title">⚙️ 设置</view>
      <view class="card">
        <view class="label">兴趣标签（{{ picked.length }}/{{ MAX_TAGS }}）</view>
        <view v-for="g in TAG_GROUPS" :key="'s' + g.name" class="tag-group">
          <view class="tag-group-name">{{ g.name }}</view>
          <view class="chip-row">
            <view
              v-for="t in g.tags"
              :key="'s' + t"
              :class="['chip', picked.includes(t) ? 'on' : '']"
              @click="toggleTag(t)"
            >{{ t }}</view>
          </view>
        </view>

        <view class="label">爱好什么时候给对方看？</view>
        <view
          v-for="v in VISIBILITY_OPTIONS"
          :key="'s' + v.value"
          :class="['option', tagVisibility === v.value ? 'on' : '']"
          @click="tagVisibility = v.value"
        >
          <view class="option-title">{{ v.label }}</view>
          <view class="muted small">{{ v.hint }}</view>
        </view>

        <button class="btn" :disabled="saving" @click="saveProfile">保存设置</button>
      </view>

      <button class="btn ghost" @click="logout">退出登录</button>
    </view>
  </view>
</template>

<script setup lang="ts">
// #ifdef MP-WEIXIN
import { onShareAppMessage } from '@dcloudio/uni-app'
import { campusShare } from '../../weixin/campus'
onShareAppMessage(campusShare)
// #endif

import { ref, computed, watch } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import {
  getMe,
  getMyFriends,
  updateProfile,
  getMyBlocks,
  unblockUser,
  getMyOrders,
  fetchAllPages,
  logout as logoutRequest,
} from '../../api/index'
import { userStore } from '../../stores/user'
import type { PushEvent } from '../../stores/push'
import {
  TAG_GROUPS,
  MAX_TAGS,
  VISIBILITY_OPTIONS,
  visibilityLabel,
  parseTags,
} from '../../constants/tags'

// #ifdef H5
import DormPicker from '../../components/DormPicker.vue'
import { updateDorm } from '../../api/index'
const editingDorm = ref(false)
const building = ref('')
const room = ref('')
const savingDorm = ref(false)
function startDormEdit() {
  building.value = userStore.user?.building || ''
  room.value = userStore.user?.room || ''
  editingDorm.value = true
}
async function saveDorm() {
  if (savingDorm.value) return
  if (!/^\d{3,5}$/.test(room.value)) {
    uni.showToast({ title: '宿舍号应为 3 至 5 位数字', icon: 'none' })
    return
  }
  const token = userStore.token
  savingDorm.value = true
  try {
    const user = await updateDorm(building.value, room.value)
    if (userStore.token !== token) return
    userStore.updateUser(user)
    editingDorm.value = false
    uni.showToast({ title: '宿舍已更新', icon: 'success' })
  } catch {
    // 请求层已提示，保留编辑状态。
  } finally {
    savingDorm.value = false
  }
}
// #endif

const saving = ref(false)

const picked = ref<string[]>([])
const tagVisibility = ref('after')

const friends = ref<any>({ count: 0, friends: [] })
const blocks = ref<any[]>([])
const orders = ref<any[]>([])
const orderTab = ref<'published' | 'taken'>('published')

// #ifdef MP-WEIXIN
const activeOrders = computed(() => orders.value.filter(o =>
  ['待接单', '已接单', '已送达'].includes(o.status)
))
// #endif
const published = computed(() => orders.value.filter((o) => o.buyerId === userStore.user?.id))
const taken = computed(() => orders.value.filter((o) => o.runnerId === userStore.user?.id))
const currentOrders = computed(() =>
  orderTab.value === 'published' ? published.value : taken.value
)

function statusClass(status: string) {
  if (status === '待接单') return 'wait'
  if (status === '已接单') return 'run'
  if (status === '已送达' || status === '已完成') return 'deliver'
  return 'cancel'
}

function openOrder(id: number) {
  uni.navigateTo({ url: '/pages/order/order?id=' + id })
}

const myTags = computed(() => parseTags(userStore.user?.tags as any))

function syncFromUser() {
  picked.value = parseTags(userStore.user?.tags as any)
  tagVisibility.value = userStore.user?.tagVisibility || 'after'
}

watch(() => userStore.user, syncFromUser, { immediate: true })

function toggleTag(t: string) {
  const i = picked.value.indexOf(t)
  if (i >= 0) {
    picked.value.splice(i, 1)
    return
  }
  if (picked.value.length >= MAX_TAGS) {
    uni.showToast({ title: '最多选 ' + MAX_TAGS + ' 个标签', icon: 'none' })
    return
  }
  picked.value.push(t)
}

async function loadOrders() {
  if (!userStore.isLogin()) {
    orders.value = []
    return
  }
  try {
    orders.value = await fetchAllPages<any>((page, size) => getMyOrders(page, size) as any)
  } catch (e) {
    orders.value = []
  }
}

function onPush(evt: PushEvent) {
  if (evt.type.startsWith('order.')) {
    loadOrders()
  }
}

async function loadMine() {
  if (!userStore.isLogin()) {
    return
  }
  try {
    const me: any = await getMe()
    userStore.user = me
  } catch (e) {}
  try {
    friends.value = await getMyFriends()
  } catch (e) {}
  try {
    blocks.value = (await getMyBlocks()) as any[]
  } catch (e) {}
  // #ifndef MP-WEIXIN
  await loadOrders()
  // #endif
}

async function doUnblock(b: any) {
  try {
    await unblockUser(b.blockedId)
    uni.showToast({ title: '已解除', icon: 'none' })
    blocks.value = (await getMyBlocks()) as any[]
  } catch (e) {}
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
  // #ifdef MP-WEIXIN
  loadOrders()
  // #endif
  loadMine()
})

async function saveProfile() {
  saving.value = true
  try {
    const me: any = await updateProfile({
      tags: picked.value,
      tagVisibility: tagVisibility.value,
    })
    userStore.user = me
    syncFromUser()
    uni.showToast({ title: '已保存', icon: 'success' })
  } catch (e) {
  } finally {
    saving.value = false
  }
}

async function logout() {
  try {
    await logoutRequest()
  } catch (e) {
    // 网络失败也清理本地登录态；服务端 token 会在有效期后失效
  }
  userStore.clear()
  friends.value = { count: 0, friends: [] }
  blocks.value = []
  orders.value = []
  uni.showToast({ title: '已退出', icon: 'none' })
  uni.reLaunch({ url: '/pages/login/login' })
}
</script>

<style scoped>
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 20rpx; }
.label { font-size: 26rpx; color: #696359; margin: 24rpx 4rpx 12rpx; display: block; }
.muted { color: #696359; font-size: 26rpx; }
.small { font-size: 22rpx; }
.btn { margin-top: 40rpx; background: #e94716; color: #fff; border-radius: 20rpx; font-weight: 600; }
.btn.ghost { background: #fff; color: #2b2620; border: 1rpx solid #ece7dd; }
.nick { font-size: 36rpx; font-weight: 800; }

.tag-group { margin-bottom: 8rpx; }
.tag-group-name { font-size: 23rpx; color: #777066; margin: 14rpx 0 2rpx; }
.chip-row { display: flex; flex-wrap: wrap; gap: 12rpx; }
.chip { background: #f4f0e8; color: #696359; border-radius: 999rpx; padding: 12rpx 26rpx; font-size: 25rpx; }
.chip.on { background: #e94716; color: #fff; font-weight: 600; }
.chip.ghost { background: #f4f0e8; color: #696359; }
.block-row { display: flex; align-items: center; justify-content: space-between; padding: 14rpx 0; border-top: 1rpx solid #f1ece2; }
.block-row:first-child { border-top: none; }
.who { font-size: 28rpx; color: #2b2620; }
.order-tabs { display: flex; gap: 12rpx; margin: 0 6rpx 16rpx; }
.order-tab { flex: 1; text-align: center; padding: 14rpx; border-radius: 16rpx; background: #fff; color: #696359; font-size: 26rpx; }
.order-tab.on { background: #e94716; color: #fff; font-weight: 600; }
.order-card { padding: 24rpx 28rpx; }
.order-stall { font-weight: 700; font-size: 28rpx; color: #2b2620; }
.row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8rpx; }
.badge { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: 10rpx; background: #f1ece2; color: #696359; }
.badge.wait { background: #fff0e6; color: #b74311; }
.badge.run { background: #eaf1fb; color: #2f5fa8; }
.badge.deliver { background: #e6f6ee; color: #2f9e6f; }
.badge.cancel { background: #f6e9ea; color: #e5484d; }
.order-meta { display: flex; flex-wrap: wrap; gap: 8rpx 20rpx; margin-top: 10rpx; font-size: 23rpx; color: #696359; }

.option { background: #faf8f4; border: 1rpx solid #ece7dd; border-radius: 18rpx; padding: 20rpx 24rpx; margin-bottom: 14rpx; }
.option.on { border-color: #e94716; background: #fff7ef; }
.option-title { font-size: 27rpx; font-weight: 600; color: #2b2620; }

.friend-card { background: linear-gradient(135deg, #fff7ef, #eef7f2); }
.friend-count { font-size: 32rpx; font-weight: 800; color: #2b2620; margin-bottom: 6rpx; }
.section-title { font-size: 26rpx; color: #696359; margin: 26rpx 6rpx 14rpx; }
.yuan-card { background: linear-gradient(135deg, #fff7ef, #e6f6ee); border-radius: 26rpx; padding: 26rpx; margin-bottom: 18rpx; text-align: center; }
.yuan-big { font-size: 46rpx; }
.yuan-title { font-size: 29rpx; font-weight: 700; color: #2b2620; margin: 6rpx 0; }
.tag-line { margin: 12rpx 0 6rpx; }
.tag { display: inline-block; background: #eef4ff; color: #2f5fa8; border-radius: 10rpx; padding: 4rpx 16rpx; font-size: 23rpx; margin: 4rpx 8rpx 4rpx 0; }
/* #ifdef MP-WEIXIN */
.my-run { background:white; border-radius:30rpx; padding:28rpx; margin-bottom:24rpx; }
.title { font-size:34rpx; font-weight:800; }
.route { display:flex; align-items:center; justify-content:space-between; font-size:28rpx; font-weight:600; padding:24rpx 0 8rpx; margin-top:18rpx; border-top:2rpx dashed #dedbd4; line-height:1.6; }
.route text { color:#ae360c; }
.roommates { font-size:29rpx; background:#ffda60; border-radius:24rpx; margin-bottom:24rpx; line-height:86rpx; }
/* #endif */
/* #ifdef H5 */
.edit-dorm { font-size:14px; background:#ffda60; width:108px; margin:12px 0; border-radius:22px; }
.address { margin:18px 0; }
.address .muted { margin-top:10px; }
.dorm-actions { display:flex; gap:12px; margin-top:14px; }
.dorm-actions button { flex:1; font-size:15px; }
.dorm-actions button:last-child { background:#ffda60; }
/* #endif */
</style>
