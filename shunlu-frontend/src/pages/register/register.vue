<template>
  <view class="page">
    <view class="card">
      <view class="label">昵称</view>
      <input class="field" v-model="nickname" placeholder="昵称" />

      <view class="label">密码</view>
      <input class="field" type="password" v-model="password" placeholder="密码（至少 4 位）" />

      <view class="label">性别</view>
      <picker :range="['男', '女']" @change="onGenderChange">
        <view class="field">{{ gender }}</view>
      </picker>
      <view class="muted small">楼栋自动匹配：{{ building }}</view>

      <view class="label">宿舍号</view>
      <input class="field" v-model="room" placeholder="512" />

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

const nickname = ref('')
const password = ref('')
const gender = ref('男')
const room = ref('')
const loading = ref(false)
const picked = ref<string[]>([])
const tagVisibility = ref('after')

const building = computed(() => (gender.value === '男' ? '3栋' : '7栋'))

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
  if (!room.value.trim()) {
    uni.showToast({ title: '请填写宿舍号', icon: 'none' })
    return
  }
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
.page { padding: 16rpx; background: #f6f4ef; min-height: 100vh; }
.card { background: #fff; border-radius: 28rpx; padding: 28rpx; margin-bottom: 20rpx; }
.label { font-size: 26rpx; color: #8a8378; margin: 24rpx 4rpx 12rpx; display: block; }
.field {
  background: #faf8f4;
  border: 1rpx solid #ece7dd;
  border-radius: 18rpx;
  padding: 22rpx 24rpx;
  font-size: 28rpx;
  margin-bottom: 6rpx;
}
.muted { color: #8a8378; font-size: 26rpx; }
.small { font-size: 22rpx; }
.btn { margin-top: 40rpx; background: #ff7a2f; color: #fff; border-radius: 20rpx; font-weight: 600; }
.link { text-align: center; color: #ff7a2f; font-size: 26rpx; margin-top: 24rpx; }

.tag-group { margin-bottom: 8rpx; }
.tag-group-name { font-size: 23rpx; color: #b6aea0; margin: 14rpx 0 2rpx; }
.chip-row { display: flex; flex-wrap: wrap; gap: 12rpx; }
.chip { background: #f4f0e8; color: #8a8378; border-radius: 999rpx; padding: 12rpx 26rpx; font-size: 25rpx; }
.chip.on { background: #ff7a2f; color: #fff; font-weight: 600; }

.option { background: #faf8f4; border: 1rpx solid #ece7dd; border-radius: 18rpx; padding: 20rpx 24rpx; margin-bottom: 14rpx; }
.option.on { border-color: #ff7a2f; background: #fff7ef; }
.option-title { font-size: 27rpx; font-weight: 600; color: #2b2620; }
</style>
