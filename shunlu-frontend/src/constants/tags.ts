/** 兴趣标签与破冰相关常量：标签只展示、不筛选，负责「哦你也喜欢 X」这一句话 */

export interface TagGroup {
  name: string
  tags: string[]
}

export const TAG_GROUPS: TagGroup[] = [
  { name: '游戏', tags: ['王者荣耀', '和平精英', '原神', '英雄联盟', '云顶之弈'] },
  { name: '运动', tags: ['健身', '篮球', '羽毛球', '跑步', '游泳'] },
  { name: '学习', tags: ['考研', '四六级', '考证', '自习'] },
  { name: '生活', tags: ['追剧', '动漫', '音乐', '撸猫', '摄影'] },
]

/** 每人最多选 5 个：少而真诚，避免标签泛滥 */
export const MAX_TAGS = 5

export const VISIBILITY_OPTIONS = [
  { value: 'always', label: '全程展示', hint: '主页、订单卡片都能看到你的爱好' },
  { value: 'after', label: '完成后展示', hint: '带饭完成后才亮出，作为结缘惊喜' },
  { value: 'never', label: '不展示', hint: '仅自己可见，不参与破冰' },
]

export const INVITE_TYPES = ['开黑', '健身', '约饭', '自习', '其他']

export const THANK_TYPES = [
  { value: '感谢', label: '🙏 感谢' },
  { value: '点赞', label: '👍 点赞' },
  { value: '请喝奶茶', label: '🧋 请喝奶茶' },
]

export function visibilityLabel(value?: string): string {
  const hit = VISIBILITY_OPTIONS.find((v) => v.value === value)
  return hit ? hit.label : '完成后展示'
}

/** 后端 user.tags 是 JSON 数组字符串，兼容已是数组的情况 */
export function parseTags(tags?: string | string[]): string[] {
  if (!tags) {
    return []
  }
  if (Array.isArray(tags)) {
    return tags
  }
  try {
    const parsed = JSON.parse(tags)
    return Array.isArray(parsed) ? parsed : []
  } catch (e) {
    return []
  }
}
