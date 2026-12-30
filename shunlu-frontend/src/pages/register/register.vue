<template>
  <view class="page">
    <view class="card">
      <view class="form-title">加入顺路带个饭</view>
      <view class="label">昵称</view>
      <input class="field" v-model="nickname" placeholder="昵称" />

      <view class="label">密码</view>
      <input class="field" :password="true" v-model="password" placeholder="密码（8 至 72 位）" />

<!-- #ifdef MP-WEIXIN -->
      <view class="label">宿舍楼 · 选择实际所在楼栋</view>
      <view class="dorms">
        <view v-for="d in dorms" :key="d.name" :class="['dorm',building === d.name ? 'selected' : '']" @click="chooseDorm(d)">
          <view>{{ d.name }}</view>{{ d.gender }}生
        </view>
      </view>
      <view class="label">宿舍号</view>
      <input class="field" type="number" maxlength="5" v-model="room" placeholder="3 至 5 位数字，如 512" />
      <view class="note">仅开放以上楼栋。同楼优先，可查看相邻楼栋的订单。</view>
      <view class="optional" @click="expanded = !expanded">兴趣与可见范围（选填）<text>{{ expanded ? '收起' : '展开' }}</text></view>
      <view v-if="expanded">
    <!-- #endif -->
    <!-- #ifdef H5 -->
      <label class="label" for="building">宿舍楼</label>
      <input id="building" class="field" v-model="chosenDorm" placeholder="例如 4 或 4栋" maxlength="8" />
      <view class="dorm-hint">男生 3、4 栋 · 女生 7、8 栋</view>
      <view class="label">宿舍号</view>
      <input class="field" type="number" maxlength="5" v-model="room" placeholder="3 至 5 位数字，如 512" />
      <view class="optional" @click="expanded = !expanded">兴趣与可见范围（选填）<text>{{ expanded ? '收起' : '展开' }}</text></view>
      <view v-if="expanded">
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN || H5 -->
      <view class="label">性别</view>
      <picker :range="['男', '女']" @change="onGenderChange">
        <view class="field">{{ gender }}</view>
      </picker>
      <view class="muted small">楼栋自动匹配：{{ building }}</view>

      <view class="label">宿舍号</view>
      <input class="field" v-model="room" placeholder="512" />


    <!-- #endif -->
      <view class="label">兴趣标签（最多 5 个，用于破冰）</view>
      <view class="muted small">标签只「展示」不「筛选」，负责那句「哦你也喜欢 X」</view>
      <view v-for="g in TAG_GROUPS" :key="g.name" class="tag-group">
        <view class="tag-group-name">{{ g.name }}</view>
        <view class="chip-row">
          <view
            v-for="t in g.tags"
            :key="t"
            :class="['chip', picked.includes(t) ? 'on' : '']"
            @click="toggleTag(t)"
          >{{ t }}</view>
        </view>
      </view>

      <view class="label">爱好什么时候给对方看？</view>
      <view
        v-for="v in VISIBILITY_OPTIONS"
        :key="v.value"
        :class="['option', tagVisibility === v.value ? 'on' : '']"
        @click="tagVisibility = v.value"
      >
        <view class="option-title">{{ v.label }}</view>
        <view class="muted small">{{ v.hint }}</view>
      </view>

<!-- #ifdef MP-WEIXIN || H5 -->
      </view>
    <!-- #endif -->
      <button class="btn" :disabled="loading" @click="submit">
        {{ loading ? '注册中…' : '注册并进入' }}
      </button>
      <view class="link" @click="backToLogin">已有账号？去登录</view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { register } from '../../api/index'
import { userStore } from '../../stores/user'
import { TAG_GROUPS, MAX_TAGS, VISIBILITY_OPTIONS } from '../../constants/tags'

// #ifdef H5
import { dorms as h5Dorms } from '../../constants/dorms'
// #endif
const nickname = ref('')
const password = ref('')
const gender = ref('男')
const room = ref('')
const loading = ref(false)
const picked = ref<string[]>([])
const tagVisibility = ref('after')

// #ifdef MP-WEIXIN || H5
const expanded = ref(false)
const chosenDorm = ref('')
// #endif
// #ifdef MP-WEIXIN
const dorms = [3, 4, 7, 8].map(n => ({ name: n + '栋', gender: n < 5 ? '男' : '女' }))
function chooseDorm(d: typeof dorms[number]) {
  chosenDorm.value = d.name
  gender.value = d.gender
}
// #endif
const building = computed(() => {
  // #ifdef H5
  const value = chosenDorm.value.replace(/\s/g, '')
  return /^\d+$/.test(value) ? value + '栋' : value
  // #endif
  // #ifdef MP-WEIXIN
  return chosenDorm.value
  // #endif
  // #ifndef MP-WEIXIN || H5
  return gender.value === '男' ? '3栋' : '7栋'
  // #endif
})
function onGenderChange(e: any) {
  gender.value = Number(e.detail.value) === 1 ? '女' : '男'
}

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

async function submit() {
  if (loading.value) return
  if (!nickname.value.trim()) {
    uni.showToast({ title: '请填写昵称', icon: 'none' })
    return
  }
  if (password.value.length < 8) {
    uni.showToast({ title: '密码至少 8 位', icon: 'none' })
    return
  }
  if (password.value.length > 72) {
    uni.showToast({ title: '密码最多 72 位', icon: 'none' })
    return
  }
// #ifdef MP-WEIXIN || H5
  if (!building.value || !/^\d{3,5}$/.test(room.value.trim())) {
    uni.showToast({ title: !building.value ? '请填写宿舍楼' : '宿舍号应为 3 至 5 位数字', icon: 'none' })
    return
  }
// #endif
  if (!room.value.trim()) {
    uni.showToast({ title: '请填写宿舍号', icon: 'none' })
    return
  }
  // #ifdef H5
  const selected = h5Dorms.find(d => d.name === building.value)
  if (!selected) {
    uni.showToast({ title: '目前开放 3、4、7、8 栋', icon: 'none' })
    return
  }
  gender.value = selected.gender
  // #endif
  loading.value = true
  try {
    const data: any = await register({
      nickname: nickname.value.trim(),
      password: password.value,
      gender: gender.value,
      building: building.value,
      room: room.value.trim(),
      tags: picked.value,
      tagVisibility: tagVisibility.value,
    })
    userStore.setAuth(data.token, data.user)
    uni.showToast({ title: '欢迎加入', icon: 'success' })
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    // request 已统一提示
  } finally {
    loading.value = false
  }
}

function backToLogin() {
  uni.navigateBack({
    fail: () => {
      uni.reLaunch({ url: '/pages/login/login' })
    },
  })
}
</script>

<style scoped>
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 20rpx; }
.muted { color: #696359; font-size: 26rpx; }
.small { font-size: 22rpx; }
.btn { margin-top: 40rpx; background: #e94716; color: #fff; border-radius: 20rpx; font-weight: 600; }
.link { text-align: center; color: #e94716; font-size: 26rpx; margin-top: 24rpx; }

.tag-group { margin-bottom: 8rpx; }
.tag-group-name { font-size: 23rpx; color: #777066; margin: 14rpx 0 2rpx; }
.chip-row { display: flex; flex-wrap: wrap; gap: 12rpx; }
.chip { background: #f4f0e8; color: #696359; border-radius: 999rpx; padding: 12rpx 26rpx; font-size: 25rpx; }
.chip.on { background: #e94716; color: #fff; font-weight: 600; }

.option { background: #faf8f4; border: 1rpx solid #ece7dd; border-radius: 18rpx; padding: 20rpx 24rpx; margin-bottom: 14rpx; }
.option.on { border-color: #e94716; background: #fff7ef; }
.option-title { font-size: 27rpx; font-weight: 600; color: #2b2620; }
/* #ifdef MP-WEIXIN || H5 */
.dorms,.optional { display:flex; gap:12rpx; justify-content:space-between; }
.dorm { flex:1; background:#f6f4ee; border-radius:24rpx; text-align:center; font-size:24rpx; padding:18rpx 0; }
.dorm view { font-weight:bold; font-size:32rpx; }
.selected { background:#ffda60; box-shadow:inset 0 0 0 3rpx #33271b; }
.note { margin-top:16rpx; font-size:24rpx; color:#655e56; }
.optional { padding:36rpx 0 0; font-size:28rpx; font-weight:600; }
.optional text { color:#b43810; }
/* #endif */
/* #ifdef H5 */
.dorm-hint { margin-top:6px; font-size:13px; color:#696359; }
/* #endif */
</style>
