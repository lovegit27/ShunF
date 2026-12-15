<template>
  <view class="page">
    <view class="brand">
      <text class="brand-name">顺路带个饭</text>
    </view>

    <view class="card">
      <input class="field" v-model="nickname" placeholder="昵称" />
      <input class="field" type="password" v-model="password" placeholder="密码" @confirm="submit" />
      <button class="btn" :disabled="loading" @click="submit">{{ loading ? '登录中…' : '登录' }}</button>
      <view class="link" @click="goRegister">还没有账号？去注册</view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { login } from '../../api/index'
import { userStore } from '../../stores/user'

const nickname = ref('')
const password = ref('')
const loading = ref(false)

onLoad(() => {
  if (userStore.isLogin()) {
    uni.switchTab({ url: '/pages/index/index' })
  }
})

async function submit() {
  if (!nickname.value.trim()) {
    uni.showToast({ title: '请填写昵称', icon: 'none' })
    return
  }
  if (password.value.length < 4) {
    uni.showToast({ title: '密码至少 4 位', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const data: any = await login({ nickname: nickname.value.trim(), password: password.value })
    userStore.setAuth(data.token, data.user)
    uni.showToast({ title: '欢迎回来', icon: 'success' })
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    // request 已统一提示
  } finally {
    loading.value = false
  }
}

function goRegister() {
  uni.navigateTo({ url: '/pages/register/register' })
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: calc(env(safe-area-inset-top) + 160rpx) 48rpx 80rpx;
  background: #f6f4ef;
}
.brand { text-align: center; margin-bottom: 72rpx; }
.brand-name { font-size: 52rpx; font-weight: 800; color: #2b2620; letter-spacing: 2rpx; }
.card { background: #fff; border-radius: 32rpx; padding: 40rpx 36rpx 32rpx; }
.field {
  background: #faf8f4;
  border: 1rpx solid #ece7dd;
  border-radius: 18rpx;
  padding: 26rpx 24rpx;
  font-size: 28rpx;
  margin-bottom: 20rpx;
}
.btn { margin-top: 12rpx; background: #ff7a2f; color: #fff; border-radius: 20rpx; font-weight: 600; }
.link { text-align: center; color: #ff7a2f; font-size: 26rpx; margin-top: 32rpx; }
</style>
