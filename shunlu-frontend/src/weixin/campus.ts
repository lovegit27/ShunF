export function campusShare() {
  return {
    title: '下课去食堂？帮同楼同学顺路带个饭吧！',
    path: '/pages/login/login',
    imageUrl: '/static/mp-weixin/invite.png',
  }
}

export function dormFloor(room?: string) {
  if (!room) return ''
  if (/^\d+楼$/.test(room)) return room
  return /^\d{3,5}$/.test(room) ? room.slice(0, -2) + '楼' : ''
}

// 接口只接收 HH:mm，不将跨午夜的时间误作今天。
export function deliveryTime(minutes: number, now = new Date()) {
  const end = now.getHours() * 60 + now.getMinutes() + minutes
  if (end >= 1440) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return pad(Math.floor(end / 60)) + ':' + pad(end % 60)
}

export function mealName(hour: number) {
  if (hour < 5 || hour >= 21) return '夜宵'
  if (hour < 10) return '早饭'
  if (hour < 14) return '午饭'
  if (hour < 17) return '下午茶'
  return '晚饭'
}

export function confirmStep(title: string, content: string, confirmText: string) {
  return new Promise<boolean>(resolve => uni.showModal({
    title, content, confirmText, confirmColor: '#c93c12',
    success: res => resolve(res.confirm),
    fail: () => resolve(false),
  }))
}
