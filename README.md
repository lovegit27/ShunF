# 顺路带个饭 · 前后端分离项目骨架

同性 · 同栋的楼栋互助公告板。P0 全链路：**发单 → 抢单 → 送达 → 确认 → 感谢/标签 → 邀约 → 结缘好友**，并含同性可见、宿舍号隐私、60 分钟自动下架、举报/拉黑与爽约限制。

> 完整功能、技术栈与实现细节见 [项目实现说明.md](项目实现说明.md)。  
> 开发中使用的 Skill 及作用见 [项目Skill使用说明.md](项目Skill使用说明.md)。  
> 计划与执行记录见 [plan.md](plan.md)、[state.md](state.md)（后续工作必须同步维护）。

## MVP 发布范围

优先上线 Web/H5。先验证同楼发单、接单与履约需求。微信小程序暂停迭代，待需求验证、企业主体备案及类目资质就绪后再推进。

H5 仅在注册时要求填写宿舍楼和宿舍号（男生 3、4 栋，女生 7、8 栋），楼栋可输入数字或带「栋」的名称。登录只需昵称和密码，直接使用账号中保存的地址。已登录用户可在「我的 → 修改宿舍」调整。已有订单地址保持不变。前端和后端须一起更新，宿舍修改通过已登录接口 `POST /api/auth/dorm` 保存。

## 目录结构

```
顺路带个饭/
├── 产品方案.md            # 产品方案
├── prototype/             # 纯前端可交互原型（HTML/CSS/JS，双击 index.html）
├── backend/               # Spring Boot 3 + MyBatis-Plus + MySQL 后端（Flyway 迁移）
├── shunlu-frontend/       # 唯一前端源码：Uni-app (Vue3 + Vite + TS)
└── scripts/               # 自动化验收 / 冒烟 / UI 截图脚本
```

## 技术栈

| 层 | 选型 |
| --- | --- |
| 前端 | Uni-app（Vue3 + Vite + TypeScript），一套代码可出 H5 / 微信小程序 |
| 后端 | Spring Boot 3.2 + MyBatis-Plus 3.5 |
| 数据库 | MySQL 8 |
| 实时推送 | 原生 WebSocket（短期 ticket 握手鉴权、心跳保活、断线重连） |
| 鉴权 | BCrypt 密码哈希 + 标准 JWT（HS256，过期时间可配） |

## 一、启动后端

### 1. 创建数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS shunlu DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
```

建表、种子数据与后续升级全部由 Flyway 自动执行（`backend/src/main/resources/db/migration/`）：

- `V1__baseline.sql`：10 张表 + 8 个档口种子；
- `V2__constraints.sql`：昵称唯一、待回应邀约唯一、索引与外键。

> 已有旧库升级：本地已有 `shunlu` 库时无需手工跑 SQL；`spring.flyway.baseline-on-migrate=true` 且基线版本为 1，启动后端后只会补执行 V2 及后续迁移（先备份数据库）。

### 2. 改数据库账号

编辑 `backend/src/main/resources/application.yml` 里的 `username` / `password`（或注入 `SPRING_DATASOURCE_*` 环境变量）。

### 3. 启动

```bash
cd backend
./mvnw spring-boot:run
```

Windows 使用 `mvnw.cmd spring-boot:run`。

服务的 `http://localhost:8080`。

生产 / 共享环境请注入 JWT 密钥（至少 32 字节）：

```bash
export SHUNLU_TOKEN_SECRET='<随机 32+ 字节字符串>'
```

不设置时使用仓库内的开发默认值，仅限本机调试。

### 4. 生产配置（pro profile）

`application-prod.yml` 中所有敏感项均无默认值，**缺失即启动失败**：

```bash
export SPRING_PROFILES_ACTIVE=prod
export SHUNLU_TOKEN_SECRET="$(openssl rand -base64 48)"   # ≥32 字节
export SHUNLU_TOKEN_EXPIRE_DAYS=1                          # access token 有效期（默认 1 天）
export SHUNLU_WS_TICKET_SECONDS=60                         # WS 握手 ticket 有效期（默认 60 秒）
export SHUNLU_WS_ORIGINS="https://shunlu.example.com"     # WS 白名单，逗号分隔
export SHUNLU_CORS_ORIGINS="https://shunlu.example.com"   # HTTP CORS 白名单
export SPRING_DATASOURCE_URL='jdbc:mysql://db:3306/shunlu?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
export SPRING_DATASOURCE_USERNAME='shunlu'
export SPRING_DATASOURCE_PASSWORD='<强密码>'
export SERVER_PORT=8080
export LOGGING_LEVEL_COM_SHUNLU=info
java -jar backend/target/shunlu-backend-0.0.1-SNAPSHOT.jar
```

prod profile 额外启用：MyBatis SQL 日志切到 slf4j（INFO 下不打印参数）、graceful shutdown、反代头识别、Hikari 连接池上限/超时。生产必须置于 HTTPS/wss 反代之后，并转发 WebSocket `Upgrade`/`Connection` 头。

## 二、启动前端

见 [shunlu-frontend/README.md](shunlu-frontend/README.md)。`shunlu-frontend/` 是唯一前端源码，无需从模板复制：

```bash
cd shunlu-frontend && npm install && npm run dev:h5
```

生产构建必须通过 `VITE_API_BASE` 注入 API 地址；**未设置时构建直接失败**（开发模式仍回退 `http://localhost:8080`）：

```bash
VITE_API_BASE=https://api.example.com npm run build:h5
# 或复制 .env.production.example 为 .env.production 后构建
```

## 三、接口一览

| 方法 | 路径 | 说明 | 需登录 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 注册，返回 token + user | 否 |
| POST | `/api/auth/login` | 登录；15 分钟内失败 5 次锁定 15 分钟（429） | 否 |
| GET | `/api/auth/me` | 当前用户 | 是 |
| POST | `/api/auth/logout` | 登出；递增 `token_version`，旧 access token / WS ticket 立即失效 | 是 |
| POST | `/api/auth/ws-ticket` | 签发 WebSocket 握手用短期 ticket（默认 60 秒） | 是 |
| POST | `/api/auth/profile` | 改资料：兴趣标签（≤5）、标签可见性 | 是 |
| GET | `/api/stalls` | 档口列表 | 否 |
| POST | `/api/orders` | 发单 | 是 |
| GET | `/api/orders/nearby?expand=false&page=1&size=20` | 公告板：同栋同性、60 分钟内、排除拉黑；楼栋由服务端推导；分页 | 是 |
| GET | `/api/orders/mine?page=1&size=20` | 我的单；分页 | 是 |
| GET | `/api/orders/{id}` | 订单详情 | 是 |
| POST | `/api/orders/{id}/accept` | 抢单（先到先得） | 是 |
| POST | `/api/orders/{id}/deliver` | 标记送达 | 是 |
| POST | `/api/orders/{id}/confirm` | 确认收货（可传 actualPrice） | 是 |
| POST | `/api/orders/{id}/cancel` | 取消订单 / 取消接单 | 是 |

**破冰链路（P0）**

| 方法 | 路径 | 说明 | 需登录 |
| --- | --- | --- | --- |
| POST | `/api/orders/{id}/thanks` | 感谢 / 点赞 / 请喝奶茶（仅已完成，每人对每单一次） | 是 |
| GET | `/api/orders/{id}/social` | 一单的破冰态：双方标签、感谢记录、好友关系、待回应邀约 | 是 |
| POST | `/api/invites` | 发起邀约（开黑/健身/约饭/自习/其他） | 是 |
| GET | `/api/invites/mine` | 我收到 / 我发出的邀约 | 是 |
| POST | `/api/invites/{id}/accept` | 接受邀约（即结缘） | 是 |
| POST | `/api/invites/{id}/decline` | 婉拒邀约（不显示负面） | 是 |
| GET | `/api/friends/mine` | 通过带饭认识的朋友 + 结缘来源 | 是 |
| GET | `/api/messages/mine` | 消息中心：待回应邀约、收到感谢、我发出的邀约 | 是 |
| GET | `/api/notifications/mine?limit=50` | 推送历史（含解析后的 payload）+ 未读数 | 是 |
| GET | `/api/notifications/unread-count` | 当前未读数（Tab 角标） | 是 |
| POST | `/api/notifications/read` | `{all:true}` 全部已读，或 `{ids:[...]}` 指定已读 | 是 |

**隐私与安全（P0）**

| 方法 | 路径 | 说明 | 需登录 |
| --- | --- | --- | --- |
| POST | `/api/reports` | 举报订单另一方（爽约/骚扰/虚假信息/其他，同单一次） | 是 |
| GET | `/api/reports/mine` | 我发出的举报记录 | 是 |
| POST | `/api/blocks/{userId}` | 拉黑：双向不可见、不可接单/邀约 | 是 |
| DELETE | `/api/blocks/{userId}` | 解除拉黑 | 是 |
| GET | `/api/blocks/mine` | 我的拉黑名单 | 是 |
| GET | `/api/no-shows/mine` | 我的爽约记录（仅本人可见） | 是 |

响应统一为 `{ "code": 0, "msg": "ok", "data": ... }`；`code != 0` 为失败，HTTP 状态码与业务码一致（400/401/403/404/409/429/500）。

**分页**：`/api/orders/nearby`、`/api/orders/mine`、`/api/invites/mine`（`received`/`sent`）、`/api/messages/mine`（`invitesReceived`/`invitesSent`/`thanksReceived`）支持 `page`（从 1 开始）与 `size`（默认 20，上限 50），单项结构为 `{items, total, page, size, hasMore}`。前端页面会顺序拉取分页保持“展示全部历史”的现有交互。

健康检查：`GET /actuator/health`（公开，返回 `{"status":"UP"}`）。

**实时推送（WebSocket）**

连接：先调用 `POST /api/auth/ws-ticket` 获取短期 ticket（默认 60 秒），再连接 `ws://localhost:8080/ws?ticket=<ticket>`（生产用 `wss://`）。普通 access token 不能直接当 ticket 使用。事件信封 `{type, at, data}`。
生产建议设置 `SHUNLU_WS_ORIGINS`（逗号分隔的前端域名）限制跨站握手；默认 `*` 仅用于本机调试。

| type | 接收方 | 触发 |
| --- | --- | --- |
| `connected` / `pong` | 当前连接 | 建连 / 心跳 |
| `order.new` | 同楼栋、同性、未拉黑的在线用户 | 发单（data 只含楼层） |
| `order.accepted` | 下单方 | 有人接单 |
| `order.delivered` | 下单方 | 标记送达 |
| `order.confirmed` | 接单方 | 确认收货 |
| `order.canceled` | 订单另一方 | 取消（`data.by` = buyer/runner） |
| `order.expired` | 下单方 | 60 分钟无人接单自动下架 |
| `invite.new` / `invite.accepted` / `invite.declined` / `invite.expired` | 接收方 / 发起方 / 双方 | 邀约、回应与 7 天未回应自动过期 |
| `thanks.new` | 被感谢方 | 感谢/点赞 |
| `friend.new` | 结缘双方 | 邀约接受或互谢 |

推送只对在线连接生效；**每条定向推送会先写入 `notifications` 再发送**，离线用户回来后在「消息-通知」中可见，保留最近 30 天。未读状态由 `read_at` 记录，「消息」Tab 显示未读数字角标。

## 四、演示完整链路（需要两个账号）

因为抢单需要「另一个人」来接，本机测试用两个浏览器窗口：

1. **窗口 A**：注册「小明 / 男 / 3栋 / 512」→ 首页 → 发单（如 一食堂·麻辣香锅，¥18）。
2. **窗口 B**：注册「小刚 / 男 / 3栋 / 608」→ 首页公告板看到小明那单 → 点进去 → 「顺路，我接单」。
3. 窗口 B：点「我已送达」。
4. 窗口 A：点「确认收货」→ 订单完成。

> 也可以只用 curl 测：先调注册拿 token，再带 `Authorization: Bearer <token>` 调订单接口。

## 五、关键实现说明

- **认证**：注册密码至少 8 位、最多 72 位；密码使用 BCrypt（成本 12、随机盐）；access token 为标准 JWT（HS256，`iss=shunlu`，含 `purpose=access` 与用户 `token_version`，默认 1 天）。`POST /api/auth/logout` 递增 `token_version` 使旧 token 与 WS ticket 立即失效；连续 5 次登录失败锁定 15 分钟（429）。历史 SHA-256 密码在成功登录时无感升级为 BCrypt。
- **WebSocket 鉴权**：`POST /api/auth/ws-ticket` 签发 60 秒期、`purpose=ws` 的短期 ticket，握手时校验 ticket 类型与用户 `token_version`，不再在 URL 中放长期 JWT。
- **数据一致性**：服务层事务 + 状态条件 UPDATE；Flyway V3 新增昵称唯一、待回应邀约唯一、外键、`login_attempts`、`shedlock`；定时任务用 ShedLock 防多实例重复执行。
- **列表分页与 N+1**：订单/邀约/消息统一 `PageResp`（page/size 上限 50），列表填充用户/档口批量查询；`findFriendship` 点查。
- **抢单并发**：`accept` 用 `UPDATE ... WHERE runner_id IS NULL AND status='待接单'` 原子更新，受影响行数 ≠ 1 即判定「被抢先」，天然保证先到先得；同时拦截自接、异性、拉黑、超时。
- **仅同性可见**：订单落库时固化下单方 `gender`，公告板/详情/接单都按当前用户性别过滤；楼栋与相邻楼栋（3栋↔4栋、7栋↔8栋）由服务端推导，不信任客户端参数。
- **宿舍号隐私**：非订单参与者只看到「X楼」，接单后也只对买卖双方展示完整宿舍号；`room` 在详情接口按视角遮罩。
- **60 分钟下架**：公告板查询即时过滤超时单，另有 `@Scheduled` 每分钟把超时 `待接单` 置为「已下架」。
- **状态机**：`待接单 → 已接单 → 已送达 → 已完成`，另有「已取消」「已下架」与「取消接单退回待接单」。
- **爽约与限制**：接单后取消（任意一方）写入 `no_shows` 并记录原因；近 30 天爽约 3 次或被举报 3 次，暂停发单/接单/邀约。
- **举报/拉黑**：举报每单每人一次；拉黑双向生效，对方订单从公告板消失且不能接单/邀约。

## 六、本阶段范围与后续

**已完成（P0 全部）**：注册/登录与身份校验、发单、公告板（同性/同栋/相邻）、隐私遮罩、抢单与完整状态流转、确认收货填写实付饭钱（多退少补）、60 分钟自动下架、感谢/点赞、兴趣标签与三档可见性（含每单覆盖）、邀约（含 7 天过期）、好友与结缘卡片、消息中心、通知历史与未读角标、我的订单历史（我发布的 / 我接的单）、举报/拉黑、爽约记录与资格限制。

**破冰规则速查**（实现见 `SocialService`）：
- 感谢只在订单**已完成**后开放，每人对每单一次，无评分、无差评、无排行；
- 标签按 `always / after / never` 对另一方披露：`after` 要等完成，且下单方可用「本单完成后展示」开关单独关闭；
- 邀约只能从已完成订单发起，婉拒不显示负面、不追问；已成为好友后不能再发；
- 邀约 **7 天未回应自动过期**（定时 + 查询时惰性扫描，双方收到 `invite.expired`）；过期后可重新发起；被婉拒后不允许对同一人继续追问；
- 好友由「邀约被接受」**或**「双方互点感谢」达成，记录结缘档口，统计私密。

**后续（P1/P2）**：
- 线上支付（需资质，本期线下结算）。
- 学籍核验改为运营侧人工审核（暂不做自动化认证）。
- 同好话题轻社区、感谢/结缘月度回顾。

## 七、代码位置速查

- 抢单并发 / 隐私遮罩 / 下架：`backend/src/main/java/com/shunlu/service/OrderService.java`
- 订单状态机：同文件 `deliver()` / `confirm()` / `cancel()`
- 破冰逻辑（感谢 / 标签可见性 / 邀约 / 好友）：`backend/src/main/java/com/shunlu/service/SocialService.java`
- 举报 / 拉黑 / 爽约限制：`backend/src/main/java/com/shunlu/service/SafetyService.java`
- 实时推送：`backend/src/main/java/com/shunlu/service/PushService.java`、`PushWebSocketHandler.java`、`config/WebSocketConfig.java`
- 通知历史与未读：`backend/src/main/java/com/shunlu/service/NotificationService.java`
- 登录限流 / Token 版本 / WS ticket：`service/LoginGuard.java`、`common/TokenService.java`、`config/AuthInterceptor.java`、`config/WebSocketHandshakeInterceptor.java`
- 调度锁：`config/SchedulingConfig.java`、`config/SchedulingActivation.java`
- 统一分页：`dto/PageResp.java`
- 前端推送：`shunlu-frontend/src/stores/push.ts`（ticket 获取/重连/心跳/未读角标/事件分发）
- 登录拦截：`backend/src/main/java/com/shunlu/config/AuthInterceptor.java`
- 前端请求封装：`shunlu-frontend/src/api/request.ts`
- 前端页面：`shunlu-frontend/src/pages/`
- 标签常量与可见性选项：`shunlu-frontend/src/constants/tags.ts`
- 部署与运维：`docker-compose.yml`、`deploy/nginx.conf`、`.env.example`、`scripts/check-prod-env.sh`、`scripts/backup-mysql.sh`

## 八、验证脚本

全部脚本都要求后端已在 `8080` 启动：

```bash
bash scripts/acceptance.sh             # P0 全量验收：93 项断言（认证/同性/隐私/状态机/实付/历史/邀约生命周期/破冰/安全/下架）
node scripts/ws-acceptance.mjs         # 实时推送：22 项断言（ticket 握手/心跳/非法 ticket/拉黑隔离/邀约过期/全部事件）
powershell -NoProfile -File scripts/smoke-social.ps1    # 破冰链路冒烟：完成→感谢→互谢结缘→邀约→接受→可见性
powershell -NoProfile -File scripts/ui-check.ps1        # 造数据 + 注入登录态，无头 Chrome 截图三个页面
```

`acceptance.sh` 使用带时间戳的测试账号，结束后自动清理数据库；`ui-check.ps1` 截图输出到 `scripts/screenshots/`（已忽略，不纳入版本库）。

后端集成测试（不需要先启动后端；需要本地 MySQL，会自动创建 `shunlu_test` 库并执行 Flyway，共 13 个用例）：

```bash
cd backend && ./mvnw test
```

也可用 `TEST_DB_URL` / `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` 覆盖测试库连接。CI 配置见 `.github/workflows/ci.yml`（MySQL 8 service + 后端测试 + 前端 type-check/build）。

## 九、部署与运维（生产）

生产环境使用 Docker Compose（MySQL 8 + 后端 prod profile + 前端静态构建 + Nginx HTTPS/WSS 反代）：

```bash
# 1. 准备证书与配置
#    证书放到 deploy/certs/fullchain.pem 与 deploy/certs/privkey.pem
cp .env.example .env
# 编辑 .env：数据库密码、SHUNLU_TOKEN_SECRET（openssl rand -base64 48）、域名白名单、VITE_API_BASE

# 2. 部署前检查生产配置（必填项、密钥长度、https 白名单/API 地址）
set -a; . ./.env; set +a
bash scripts/check-prod-env.sh --compose
docker compose config -q
test -s deploy/certs/fullchain.pem && test -s deploy/certs/privkey.pem

# 3. 构建并启动
docker compose up -d --build

# 4. 验证
curl -fsS https://你的域名/actuator/health
```

- Nginx 配置见 `deploy/nginx.conf`：80 → 443 跳转、TLS、静态前端、`/api` 反代、`/ws` Upgrade 反代；`SHUNLU_*_ORIGINS` 必须为真实 `https://` 域名，不能是 `*`。
- 后端 prod profile 缺失密钥/数据库/白名单配置时启动失败；容器通过 `/actuator/health` 做健康检查。
- 多实例：调度任务已用 ShedLock + `shedlock` 表互斥；WebSocket 在线会话仍在单机内存，多实例推送需要 Redis pub/sub 或粘性会话（当前按单实例后端部署）。
- 备份（建议每日 cron）：

```bash
MYSQL_HOST=127.0.0.1 MYSQL_USER=root MYSQL_PASSWORD='***' MYSQL_DATABASE=shunlu \
  bash scripts/backup-mysql.sh backups

# 恢复
gunzip -c backups/shunlu-YYYYMMDD-HHMMSS.sql.gz | mysql -uroot -p
```
