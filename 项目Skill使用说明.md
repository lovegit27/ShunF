# 项目 Skill 使用说明

> 文档日期：2026-11-22  
> 范围：本项目开发过程中运用到的技能（Skill）及其作用、实际使用方式与产物。  
> 说明：本轮对话**未通过 `skill://` 显式加载技能文件**；下表按实际采用的工作方法与运行环境提供的技能清单对应，使用程度如实标注。

---

## 1. Skill 是什么

Skill 是面向特定领域的工作方法说明书，规定：

- 何时适用；
- 标准步骤与检查项；
- 常见坑与取舍；
- 完成标准。

它本身不是代码，也不直接改仓库；实际执行仍通过文件读写、Shell、浏览器、数据库等工具完成。

---

## 2. 本项目使用的 Skill 一览

| Skill | 作用 | 使用程度 | 本项目中的具体用法 |
| --- | --- | --- | --- |
| `writing-plans` | 多步骤任务开工前先拆分阶段、依赖与验收点，避免边写边改 | 核心 | 每轮需求先列 todo（后端 → 前端 → 验收），按依赖排序后逐项完成 |
| `spring-boot-engineer` | Spring Boot 3 的 REST、服务分层、异常、调度、WebSocket 实践 | 核心 | 订单/社交/安全/通知服务，构造器注入，`@Scheduled` 下架与邀约过期，统一异常与响应 |
| `api-designer` | 资源建模、URL/状态码、错误标准、分页与兼容性 | 核心 | `/api/orders/{id}/accept` 等资源动作；统一 `{code,msg,data}`；400/401/403/404/409 语义；通知 `limit` 上限 |
| `sql-pro` | 表结构、索引、唯一约束、查询与并发更新 | 核心 | 10 张表设计；`thanks(order_id,from_id)`、`friendships(user_a,user_b)` 等唯一键；通知 `(user_id,read_at)` 索引；抢单原子 UPDATE |
| `secure-code-guardian` | 认证、授权、输入校验、隐私、CORS/CSP、会话安全 | 核心 | BCrypt、JWT、密钥环境变量、CORS/WS Origin 白名单、同性过滤、宿舍号遮罩、拉黑隔离、登录竞态修复 |
| `vue-expert` | Vue 3 Composition API、状态管理、生命周期与构建 | 核心 | uni-app 页面 `ref/computed`、`onLoad/onShow/onUnload`；用户与推送 store；页面按推送事件自动刷新 |
| `webapp-testing` | 浏览器中验证真实 UI、截图、读取日志与网络 | 核心 | 无头 Chromium 完成注册/登录/发单/接单/确认/邀约/拉黑/通知实测；发现接单按钮与角标隐藏问题 |
| `systematic-debugging` | 先定位根因再修复，避免症状补丁 | 核心 | 首页看不到订单（后端排除本人）、viewer 角色导致无法接单、`hideTabBarBadge` API 错误、迟到 401 清 token |
| `verification-before-completion` | 宣称完成前必须跑对应验证，以输出为准 | 核心 | 每轮执行 `acceptance.sh`、`ws-acceptance.mjs`、H5 构建、prod 模式 CORS/WS/启动验证 |
| `test-driven-development` | 先写失败测试再实现 | 辅助 | 未严格全量 TDD；关键规则补充验收断言后回归（邀约过期、通知未读、实付金额） |
| `frontend-design` | 视觉与交互设计规范 | 辅助 | 沿用既有米白/橙色体系；仅补通知、历史、状态标签等局部样式，未做整体改版 |
| `brainstorming` | 需求发散与方案对比 | 未使用 | 需求来自 `产品方案.md`，无需重新发散 |
| `skill-creator` | 创建/评估自定义 Skill | 未使用 | 本项目未新增自定义 Skill |
| `lark-*` 系列 | 飞书文档、消息、日历、审批等 | 不适用 | 本项目为本地业务系统，不涉及飞书能力 |

---

## 3. 关键 Skill 的实际作用

### 3.1 writing-plans：先把范围锁死

- 把“全自动实现项目”拆成：P0 后端 → 前端 → 验收；
- 后续每轮（实付/历史、推送、邀约、通知、生产配置）均先列阶段与验收项；
- 避免在未验证上一阶段时继续叠加功能。

### 3.2 spring-boot-engineer：后端骨架与并发

- Controller / Service / Mapper / DTO 分层；
- 构造器注入，避免字段注入；
- 抢单使用条件 UPDATE，保证先到先得；
- `@Scheduled` 处理 60 分钟下架、邀约过期、通知清理；
- WebSocket 会话管理、握手鉴权、串行发送；
- 统一 `BizException` + 全局异常处理。

### 3.3 api-designer：接口契约稳定

- 资源动作使用子路径：`accept/deliver/confirm/cancel/thanks/social`；
- 失败统一返回业务码，客户端只认 `code`；
- 401 触发重新登录，403 表示无权/拉黑，409 表示冲突（已接、重复感谢、已婉拒）；
- 列表接口设置 `limit` 上限，避免一次拉全量。

### 3.4 sql-pro：数据一致性与索引

- 订单固化 `gender`，避免联表过滤；
- 感谢、好友、举报、拉黑使用唯一键防重复；
- 通知按 `(user_id, read_at)` 支撑未读统计；
- 邀约/订单过期使用时间条件更新；
- 提供 Flyway 迁移：`db/migration/V1__baseline.sql` + `V2__constraints.sql`。

### 3.5 secure-code-guardian：安全与隐私

- 密码 BCrypt（成本 12、随机盐），旧 SHA-256 登录时自动升级；
- JWT HS256，密钥/有效期配置化，prod 缺密钥 fail-fast；
- WebSocket 握手校验 JWT，CORS/Origin 白名单；
- 仅同性可见、非参与者宿舍号遮罩、拉黑双向隔离；
- 修复“迟到 401 清掉刚登录 token”的竞态。

### 3.6 vue-expert：前端状态与联动

- `reactive` 用户 store 与推送 store；
- `onShow` 拉取 + `push:event` 自动刷新；
- 首页双视角、我的订单双 Tab、消息通知未读；
- 表单校验、ActionSheet、Modal 与 Tab 角标。

### 3.7 webapp-testing + systematic-debugging：真实 UI 验收

通过浏览器实测发现并修复：

1. 首页看不到自己发布的订单（后端 `nearby` 排除本人，前端无入口）→ 增加“我发布的”；
2. 非参与者角色改为 `viewer` 后无法接单 → 放宽接单按钮条件；
3. 全部已读后角标不消失 → `hideTabBarBadge` 不存在，改用 `removeTabBarBadge`；
4. 登录后 token 被迟到 401 清除 → 按请求 token 比对后再清理。

### 3.8 verification-before-completion：以输出为准

最终验证结果：

- `acceptance.sh`：93/93；
- `ws-acceptance.mjs`：21/21；
- 前端 `build:h5` 通过；
- prod 模式：CORS 允许 200 / 拒绝 403，WS Origin 允许 OPEN / 拒绝 403，缺密钥启动失败。

---

## 4. 项目内自动化能力

除 Agent Skill 外，项目自带可复用的验收能力：

| 文件 | 作用 |
| --- | --- |
| `scripts/acceptance.sh` | 93 项业务验收：认证、隐私、状态机、实付、历史、邀约、通知、安全、下架 |
| `scripts/ws-acceptance.mjs` | 21 项推送验收：连接、心跳、全部事件、通知落库、未读、Origin |
| `scripts/smoke-social.ps1` | 破冰链路冒烟 |
| `scripts/ui-check.ps1` | 注入登录态并截图关键页面 |

---

## 5. 使用建议

| 场景 | 推荐 Skill |
| --- | --- |
| 新需求拆解、跨多文件改造 | `writing-plans` |
| 新增/调整 REST 接口 | `api-designer` |
| Spring Boot 业务、调度、WebSocket | `spring-boot-engineer` |
| 表结构、索引、复杂查询 | `sql-pro` |
| 登录、权限、隐私、CORS | `secure-code-guardian` |
| Vue/uni-app 页面与状态 | `vue-expert` |
| 真实浏览器验证/复现 UI 问题 | `webapp-testing` |
| 报错、回归、行为异常 | `systematic-debugging` |
| 宣称完成、提交前 | `verification-before-completion` |

---

## 6. 局限

- Skill 提供方法，不替代业务决策；如“是否做催单/学籍自动化”由产品决定；
- 本轮未显式加载技能文件，属于“按方法执行”，而非“按 Skill 文档逐步执行”；
- 自动化验收覆盖 API/WS/关键 UI 路径，但不等于完整回归测试体系（无单元测试与 CI）。
