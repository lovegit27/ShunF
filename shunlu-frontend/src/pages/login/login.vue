<template>
  <view class="login">
<!-- #ifdef MP-WEIXIN -->
    <image class="welcome-art" :style="{ marginTop: capsuleBottom + 'px' }" src="/static/mp-weixin/invite.png" mode="widthFix" />
    <!-- #endif -->
<!-- #ifndef MP-WEIXIN -->
    <view class="poster">
      <view class="brand">
        <view class="name">顺路带个饭</view>
        <view class="slogan">从食堂到宿舍，顺路捎一份！</view>
      </view>
      <image class="campus" src="/static/campus.svg" mode="widthFix" />
    </view>

    <!-- #endif -->
    <view class="panel">
      <view class="form">
        <!-- #ifdef MP-WEIXIN -->
<view class="intro"><text class="welcome">同楼互助</text><button class="link" @click="guide">怎么玩？</button></view>
        <view class="subtitle">找同学捎饭，或顺路接一单。饭钱线下结算。</view>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<view class="welcome">欢迎回来<text class="dot">.</text></view>
        <view class="subtitle">登录你的校园带饭账号</view>
    <!-- #endif -->
        <label for="nickname">昵称</label>
        <view class="entry">
          <!-- #ifndef MP-WEIXIN -->
<image src="/static/user.svg" />
    <!-- #endif -->
          <input id="nickname" v-model="nickname" placeholder="请输入昵称" confirm-type="next" />
        </view>
        <label for="password">密码</label>
        <view class="entry">
          <!-- #ifndef MP-WEIXIN -->
<image src="/static/lock.svg" />
    <!-- #endif -->
          <input id="password" v-model="password" :password="!visible" placeholder="请输入密码" @confirm="submit" />
          <button class="eye" :aria-label="visible ? '隐藏密码' : '显示密码'" @click="visible = !visible">
            <!-- #ifdef MP-WEIXIN -->
<text>{{ visible ? '隐藏' : '显示' }}</text>
    <!-- #endif -->
    <!-- #ifndef MP-WEIXIN -->
<image :src="visible ? '/static/eye.svg' : '/static/hidden.svg'" />
    <!-- #endif -->
          </button>
        </view>
        <button class="submit" :disabled="loading" @click="submit">{{ loading ? '登录中…' : '登录' }}<text v-if="!loading" class="arrow">→</text></button>
        <view class="signup">还没有账号？<button class="link" @click="goRegister">立即注册</button></view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
// #ifdef MP-WEIXIN
import { onShareAppMessage } from '@dcloudio/uni-app'
import { campusShare } from '../../weixin/campus'
onShareAppMessage(campusShare)
// #endif

import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { login } from '../../api/index'
import { userStore } from '../../stores/user'

// #ifdef MP-WEIXIN
const capsuleBottom = uni.getMenuButtonBoundingClientRect().bottom || 72
function guide() {
  uni.showModal({
    title: '一顿饭，两种参与方式',
    content: '想吃饭：选档口，写好菜品和送达时间，等同学接单。\n\n正好顺路：看看食堂到宿舍的路线，接单后带回，见面核对餐费。\n\n目前支持男生 3、4 栋和女生 7、8 栋。请勿提前转账。',
    showCancel: false, confirmText: '明白了',
  })
}
// #endif
const nickname = ref('')
const password = ref('')
const visible = ref(false)
const loading = ref(false)

onLoad(() => {
  if (userStore.isLogin()) {
    uni.switchTab({ url: '/pages/index/index' })
  }
})

async function submit() {
  if (loading.value) return
  if (!nickname.value.trim()) {
    uni.showToast({ title: '请填写昵称', icon: 'none' })
    return
  }
  if (!password.value) {
    uni.showToast({ title: '请填写密码', icon: 'none' })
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
.login { display:flex; min-height:100vh; background:#fffefa; color:#29241f; }
.poster { width:51%; background:#ffda60; position:relative; overflow:hidden; display:flex; flex-direction:column; align-items:center; justify-content:space-between; }
.brand { text-align:center; padding: max(52px, 11vh) 0 26px; position:relative; z-index:1; }
.name { font-weight:1000; font-size:clamp(42px,5vw,86px); letter-spacing:-.045em; line-height:1.3; }
.name::after { content:""; display:block; width:46%; height:.11em; background:#ff602b; border-radius:100%; transform:rotate(-3deg); margin:-.06em 0 0 auto; }
.slogan { margin-top:20px; font-size:clamp(16px,1.45vw,24px); font-weight:600; letter-spacing:.08em; }
.campus { width:100%; display:block; }
.panel { flex:1; display:flex; align-items:center; justify-content:center; padding:52px 32px; }
.form { width:100%; max-width:386px; }
.welcome { font-weight:900; font-size:36px; line-height:1.25; }
.dot { color:#f65324; font-size:1.25em; margin-left:3px; }
.subtitle,.signup { color:#736e68; font-size:15px; }
.subtitle { margin:8px 0 36px; }
label { font-size:15px; font-weight:600; }
.entry { background:white; display:flex; align-items:center; gap:12px; padding:0 12px 0 17px; height:54px; border:1px solid #dedbd5; border-radius:15px; margin:9px 0 23px; }
.entry:focus-within { border-color:#e85423; box-shadow:0 0 0 3px #ffebd8; }
.entry image { width:21px; height:21px; }
.entry input { flex:1; min-width:0; font-size:16px; }
.eye,.link { display:inline-flex; align-items:center; justify-content:center; background:transparent; padding:0; margin:0; height:44px; vertical-align:middle; }
.eye { width:44px; margin-right:-8px; }
.submit { background:#ef5020; color:white; height:54px; line-height:54px; font-weight:700; font-size:18px; border-radius:15px; margin:32px 0 14px; box-shadow:0 5px 0 #bc3810; }
.submit:active { transform:translateY(3px); box-shadow:0 2px 0 #bc3810; }
.arrow { position:absolute; right:22px; font-size:24px; }
.signup { text-align:center; }
.link { color:#c5390b; font-size:15px; font-weight:700; }
@media (max-width:760px) {
  .login { flex-direction:column; background:#ffda60; }
  .poster { width:100%; height:clamp(242px, 78vw, 340px); }
  .brand { padding:calc(24px + env(safe-area-inset-top)) 0 0; }
  .name { font-size:34px; }
  .slogan { display:none; }
  .campus { position:absolute; bottom:-10%; width:100%; height:84% !important; }
  .panel { border-radius:26px 26px 0 0; background:#fffefa; padding:24px 26px calc(18px + env(safe-area-inset-bottom)); align-items:flex-start; }
  .welcome { font-size:26px; }
  .subtitle { margin:4px 0 20px; }
  .entry { margin:6px 0 15px; height:48px; }
  .submit { margin:22px 0 10px; height:49px; line-height:49px; }
}
/* #ifdef MP-WEIXIN */
.login { flex-direction:column; background:#ffda60; }
.welcome-art { width:74%; margin:0 auto; display:block; }
.panel { padding:32rpx 48rpx calc(32rpx + env(safe-area-inset-bottom)); border-radius:52rpx 52rpx 0 0; background:#fffefa; align-items:flex-start; }
.intro { display:flex; align-items:center; justify-content:space-between; }
.welcome { font-size:42rpx; }
.subtitle { font-size:26rpx; line-height:1.6; margin:0 0 30rpx; }
.entry { height:92rpx; }
.submit { height:92rpx; line-height:92rpx; }
/* #endif */
/* #ifdef MP-WEIXIN */
.eye { font-size:26rpx; color:#8b3918; width:96rpx; }
/* #endif */
</style>
