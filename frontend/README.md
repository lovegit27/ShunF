# 前端：Uni-app（Vue3 + Vite + TS）

本目录是**源码包**，需要放进官方模板里运行。这样避免手工猜依赖版本导致 `npm install` 失败。

## 步骤

### 1. 创建官方 Uni-app 模板

在任意空目录执行（本机需装 Node 18+）：

```bash
npx degit dcloudio/uni-preset-vue#vite-ts shunlu-frontend
```

> 如果 `degit` 慢，也可以直接用 HBuilderX 新建「Vue3 + Vite」项目，效果等同。

### 2. 用本目录源码覆盖模板

把本仓库 `frontend/src` 下的这些内容**复制覆盖**到 `shunlu-frontend/src`：

- `src/pages.json`
- `src/manifest.json`
- `src/api/`
- `src/stores/`
- `src/pages/`

> 保留模板自带的 `src/main.ts`、`src/App.vue`、`src/shime-uni.d.ts`、`src/static/` **不要动**。

### 3. 安装并启动

```bash
cd shunlu-frontend
npm install
npm run dev:h5
```

浏览器打开终端里给出的地址（默认 http://localhost:5173）。

### 4. 后端地址

`src/api/request.ts` 优先读取构建变量 `VITE_API_BASE`，未设置时回退 `http://localhost:8080`：

- H5 本地开发：默认即可；
- 真机 / 手机调试：`VITE_API_BASE=http://192.168.1.10:8080 npm run dev:h5`；
- 生产构建：`VITE_API_BASE=https://api.example.com npm run build:h5`（或复制 `.env.production.example` 为 `.env.production`）。WebSocket 地址由它自动推导为 `ws://` / `wss://`。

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
