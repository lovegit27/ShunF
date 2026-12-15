# 前端：Uni-app（Vue3 + Vite + TS）

本目录是**唯一前端源码**，直接可安装、运行、构建，不再从其他目录复制同步。

## 环境

- Node 18+（推荐 20+）
- 后端已按根目录 [README.md](../README.md) 启动

## 启动

```bash
cd shunlu-frontend
npm install
npm run dev:h5
```

浏览器打开终端里给出的地址（默认 http://localhost:5173）。

## 后端地址

`src/api/request.ts` 优先读取构建变量 `VITE_API_BASE`，未设置时回退 `http://localhost:8080`：

- H5 本地开发：默认即可；
- 真机 / 手机调试：`VITE_API_BASE=http://192.168.1.10:8080 npm run dev:h5`；
- 生产构建：`VITE_API_BASE=https://api.example.com npm run build:h5`（或复制 `.env.production.example` 为 `.env.production`）。**生产构建必须提供 `VITE_API_BASE`，否则构建失败**。WebSocket 地址由它自动推导为 `ws://` / `wss://`，连接前会自动调用 `/api/auth/ws-ticket` 获取短期 ticket。

## 检查与构建

```bash
npm run type-check   # vue-tsc --noEmit
npm run build:h5     # 输出到 dist/build/h5
```

## 编译成微信小程序

```bash
npm run dev:mp-weixin
```

然后用微信开发者工具导入 `dist/dev/mp-weixin`。

## 页面

| 页面 | 路径 | 说明 |
| --- | --- | --- |
| 登录 | `pages/login/login` | 未登录首屏：品牌名 + 昵称 / 密码 / 登录，无 tabBar |
| 注册 | `pages/register/register` | 昵称、密码、性别与楼栋、宿舍号、兴趣标签、可见性 |
| 首页 | `pages/index/index` | 公告板：同栋（可扩相邻楼栋）待接单 |
| 发单 | `pages/post/post` | 选档口/菜品/饭钱/跑腿费/送达宿舍、「完成后展示爱好」开关 |
| 消息 | `pages/message/message` | 待我回应的邀约（接受/婉拒）、收到的感谢、我发出的邀约 |
| 订单详情 | `pages/order/order` | 状态 + 抢单/送达/确认/取消；**完成后**出现破冰区：感谢/点赞、双方标签、共同爱好、发起邀约 |
| 我的 | `pages/profile/profile` | 兴趣标签与可见性设置、好友统计、结缘卡片、退出登录 |

底部 Tab：**首页 / 发单 / 消息 / 我的**。未登录访问任一 Tab 页会跳登录页。

消息与订单状态通过 WebSocket 实时刷新；收到邀约/感谢/结缘时「消息」Tab 显示红点，断线自动重连。

造账号时在注册页勾选兴趣标签（最多 5 个）并选可见性，破冰环节就靠它。
