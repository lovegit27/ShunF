# 顺路带个饭 · 计划台账（plan.md）

> **唯一计划台账。** 每次开始一项多步骤工作前，先在这里登记计划（目标、任务、验收方式），执行中更新任务勾选，结束后更新计划状态。
> 执行结果与项目现状写在 [state.md](state.md)；本文件只记录**计划与进度**。

## 0. 使用规则

| 规则 | 要求 |
| --- | --- |
| 先计划后执行 | 涉及 2 个及以上步骤/文件的工作，先登记计划再动手 |
| 计划 ID | `PLAN-YYYYMMDD-NN`（同日序号递增，不复用） |
| 任务 ID | 计划内 `T1`、`T2`…，完成后勾选 `- [x]` |
| 计划状态 | `草案` / `执行中` / `已完成` / `已取消`（保留记录，不删除） |
| 验收方式 | 每个计划必须写明可执行的验证命令或可复查证据 |
| 变更 | 计划调整时在计划内追加「变更记录」，不静默改写目标 |
| 同步 | 计划状态变化后，同步在 `state.md` 执行日志追加一条 |

计划模板：

```markdown
## PLAN-YYYYMMDD-NN · <标题>

- 状态：`草案`
- 关联：state.md 执行日志条目
- 目标：<一句话>
- 范围外：<明确不做什么>

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | <动作> | <命令/证据> | 待开始 |

### 变更记录
- YYYY-MM-DD：<调整内容与原因>
```

## 1. 计划索引

| 计划 ID | 日期 | 标题 | 状态 | 完成度 |
| --- | --- | --- | --- | --- |
| PLAN-20261122-01 | 2026-11-22 | 建立 state.md / plan.md 台账机制 | `已完成` | 4/4 |
| PLAN-20261122-02 | 2026-11-22 | 未登录首屏精简为「品牌名 + 登录」独立登录页 | `已完成` | 6/6 |
| PLAN-20261215-01 | 2026-12-15 | 重建干净 Git 历史，排除已忽略文件 | `已完成` | 4/4 |
| PLAN-20261215-02 | 2026-12-15 | 删除项目内全部 skill，降低模型上下文干扰 | `已完成` | 2/2 |
| PLAN-20261215-03 | 2026-12-15 | 工程阶段 0 + 阶段 1：仓库收敛、数据一致性与测试 CI | `已完成` | 8/8 |
| PLAN-20261215-04 | 2026-12-15 | 工程阶段 2：认证安全、HTTP 语义、分页/N+1、调度锁与部署配置 | `已完成` | 6/6 |
| PLAN-20261215-05 | 2026-12-15 | 校园端体验与工程优化 | 已完成 | 3/3 |
| PLAN-20261215-06 | 2026-12-15 | 微信校园推广体验 | 已完成 | 3/3 |
| PLAN-20261215-07 | 2026-12-15 | H5 上线与楼栋选择 | 已完成 | 3/3 |
| PLAN-20261215-08 | 2026-12-15 | H5 注册填写宿舍楼 | 已完成 | 3/3 |

### PLAN-20261215-08 · H5 注册填写宿舍楼

目标：按用户纠正，楼栋只在注册时必填，登录沿用账户资料。验收见 state.md 同编号。
- [x] 核对上次楼栋改动
- [x] 恢复昵称密码登录，注册填写宿舍楼
- [x] 构建及浏览器验证

#### 变更记录
- 2026-12-15：初版。

### PLAN-20261215-07 · H5 上线与楼栋选择

目标：MVP 优先 Web/H5，补齐楼栋选择和上线准备，暂停小程序开发至需求与企业资质就绪。验收见 state.md 同编号。
- [x] 核对 H5 登录、楼栋与部署配置
- [x] 补齐 H5 登录注册楼栋流程和上线配置
- [x] 验证构建、楼栋交互和上线条件

#### 变更记录
- 2026-12-15：初版。

### PLAN-20261215-06 · 微信校园推广体验

目标：仅优化微信小程序的校园获客与履约体验，保持 H5 与后端不变。验收见 state.md 同编号。
- [x] 核对小程序入口、订单流程与隐私边界
- [x] 实现微信端界面、分享与高频操作优化
- [x] 构建微信端，检查交互逻辑及平台隔离

#### 变更记录
- 2026-12-15：初版。

### PLAN-20261215-05 · 校园端体验与工程优化

状态：已完成。目标：提升学生端视觉、操作效率与可靠性，保持接口兼容。验收见 state.md 同编号 T2、T3。
- [x] T1 梳理入口、流程和性能问题，记录文件依据
- [x] T2 改进界面和关键流程，核对改动与用例
- [x] T3 运行前端构建、测试及可用的界面检查，记录结果

#### 变更记录
- 2026-12-15：初版。

## 2. 当前计划

无进行中的计划。

## 3. 计划归档

### PLAN-20261215-04 · 工程阶段 2：认证安全、HTTP 语义、分页/N+1、调度锁与部署配置

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-12-15 · T-010
- 目标：完成阶段 2：登录失败限流/锁定、JWT 服务端失效、登出接口、WS 短期 ticket、统一 HTTP 状态码、列表分页与 N+1 修复、调度分布式锁、Actuator 健康检查、生产前端构建约束、部署/备份配置。
- 范围外：P1/P2 新功能（支付、学籍审核、轻社区）；不引入 Redis/消息队列；不做 UI 整体改版。

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | 认证安全：Flyway V3 `login_attempts`/`token_version`；登录失败限流锁定；JWT 含 version、默认有效期缩短；`POST /api/auth/logout` 失效旧 token；WS 改用 `/api/auth/ws-ticket` 短期 ticket | 集成测试覆盖错误 5 次后 429、登出后旧 token 401、WS ticket 与 access token 隔离；脚本同步 | `已完成` |
| T2 | 补齐 HTTP 状态码语义与日志：`GlobalExceptionHandler` 返回对应 HTTP 状态；`request.ts` 适配；PowerShell 脚本兼容非 2xx；日志走 slf4j | 集成测试断言 HTTP 400/409/429/401；验收脚本通过 | `已完成` |
| T3 | 分页与 N+1：`PageResp` 统一订单/邀约/消息列表分页（page/size 上限），列表批量填充用户/档口；`findFriendship` 改点查；前端与脚本适配 | 分页集成测试（total/hasMore/边界）、`mvn test`、验收脚本通过 | `已完成` |
| T4 | 调度分布式锁：引入 ShedLock + `shedlock` 表，覆盖超时下架/邀约过期/通知清理 | 集成测试验证锁被占用时不会重复执行；多实例语义说明 | `已完成` |
| T5 | 生产与运维：Actuator health；生产构建强制 `VITE_API_BASE`（CI 注入）；Dockerfile/compose、Nginx HTTPS/wss 模板、MySQL 备份脚本与文档 | `npm run build:h5` 无 env 失败/有 env 成功；`docker compose config` 通过；文档/配置检查 | `已完成` |
| T6 | 回归与台账：`mvn test`、前端 type-check/build、启动后端跑 acceptance/ws 脚本、prod 配置检查、更新 `state.md`/文档并提交推送确认 CI | 全量验证留证；CI 成功（run #4 `49496117280`） | `已完成` |

#### 落地内容

| 领域 | 变更 |
| --- | --- |
| 认证安全 | Flyway V3；`LoginGuard`（5 次/15 分钟锁 15 分钟）；JWT `purpose/ver` + 默认 1 天；`/api/auth/logout` 递增 `token_version`；`/api/auth/ws-ticket` 60 秒 ticket；握手校验 ticket 类型与版本 |
| HTTP/日志 | `GlobalExceptionHandler` 返回真实 HTTP 状态；`request.ts` 与 PowerShell 脚本兼容非 2xx；日志走 slf4j |
| 分页/N+1 | `PageResp` + 订单/邀约/消息分页（size≤50）；`fillAll`/`fillInvites`/`fillThanksList` 批量填充；`findFriendship` 点查 |
| 调度与运维 | ShedLock + `shedlock` 表覆盖超时下架/邀约过期/通知清理；Actuator health；生产前端构建强制 `VITE_API_BASE` |
| 部署 | `backend/Dockerfile`、`shunlu-frontend/Dockerfile`、`docker-compose.yml`、`deploy/nginx.conf`、`.env.example`、`scripts/check-prod-env.sh`、`scripts/backup-mysql.sh`、README §九 |
| 测试 | 集成测试扩至 13 个；验收/WS/破冰脚本与文档同步 |

#### 验证

- `mvn test`：13/13 通过（删除 `shunlu_test` 后空库 Flyway V1–V3 成功）；本地连续 3 次全绿。
- 既有 `shunlu` 库 Flyway：V2 → V3 成功。
- `bash scripts/acceptance.sh`：93/93；`node scripts/ws-acceptance.mjs`：22/22（ticket 握手，access token 拒绝）；`smoke-social.ps1`：ALL PASSED。
- 前端：`type-check` 通过；无 `VITE_API_BASE` 构建退出 1，注入后 `DONE Build complete.`。
- 运维：`check-prod-env.sh` 合法通过/非法 7 项失败；`docker compose config -q` 通过；`/actuator/health` 返回 `{"status":"UP"}`。
- 远程 CI：run #4 `49496117280`（`8ca278b`）backend/frontend 均 success；Docker 镜像实际构建/启动 `[未验证]`（本机 daemon 未运行）。

#### 变更记录

- 2026-12-15：登记并开始执行。
- 2026-12-15：T1–T6 完成；阶段 2 提交 `8ca278b` 已推送，CI run #4 成功。

### PLAN-20261215-03 · 工程阶段 0 + 阶段 1：仓库收敛、数据一致性与测试 CI

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-12-15 · T-007
- 目标：完成阶段 0（单一前端源码、清理跟踪产物、补 Maven Wrapper 与文档）与阶段 1（Flyway 迁移与约束、事务与条件更新、唯一冲突 409、输入校验、集成测试、CI），不改变 P0 业务语义。
- 范围外：阶段 2（登录限流、JWT 吊销、WS ticket、列表分页、部署流水线）；P1/P2 新功能；支付/学籍审核。

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | 收敛前端唯一源码（删除 `frontend/` 重复目录，README 迁到 `shunlu-frontend/README.md`） | `git ls-files frontend` 无输出；`shunlu-frontend/README.md` 存在 | `已完成` |
| T2 | 清理跟踪产物、补 Maven Wrapper、更新根 README/实现说明 | `git ls-files -ci --exclude-standard` 无输出；`backend/mvnw`/`mvnw.cmd` 存在且 `mvnw.cmd -v` 输出 Maven 3.9.9；文档无旧 schema 步骤 | `已完成` |
| T3 | 引入 Flyway：`V1__baseline.sql` + `V2__constraints.sql`（昵称唯一、待回应邀约唯一、索引/外键），移除手写 schema/migration 脚本 | `mvn test` 空库迁移 V1+V2 成功；既有 `shunlu` 库 baseline 1 → V2 成功；20 个外键存在 | `已完成` |
| T4 | 后端一致性：服务层 `@Transactional`、状态机条件更新、唯一键冲突转 409、推送提交后发送、异常处理日志化 | 集成测试覆盖并发/冲突/状态机；`GlobalExceptionHandler` 无 `printStackTrace` | `已完成` |
| T5 | 输入校验：Bean Validation 依赖 + DTO/Controller 校验、密码 ≥ 8、业务不变量（金额/宿舍号/档口/长度） | 非法请求返回 400/409 而非 500；前端注册 ≥ 8 且脚本同步 | `已完成` |
| T6 | 集成测试：`@SpringBootTest` + 本地/CI MySQL 测试库，覆盖校验、唯一冲突、并发抢单、状态机、隐私遮罩 | `mvn test` 通过，测试不污染 `shunlu` 库 | `已完成` |
| T7 | CI：GitHub Actions 后端测试（MySQL service）+ 前端 type-check/build | `.github/workflows/ci.yml` 存在；本地执行等价命令通过（远程 Actions 首次运行 `[未验证]`） | `已完成` |
| T8 | 全量验证与台账：`mvn test`、前端 type-check/build、Flyway 迁移、启动后端跑 acceptance/ws 脚本合理子集或全量，更新 `state.md` | 验证命令输出留证；`plan.md`/`state.md` 同步 | `已完成` |

#### 落地内容

| 领域 | 变更 |
| --- | --- |
| 仓库收敛 | 删除 `frontend/` 重复源码；新增 `shunlu-frontend/README.md`；`scripts/screenshots/` 取消跟踪并忽略；补 `backend/mvnw`、`mvnw.cmd`、`.mvn/wrapper/` |
| 数据库迁移 | 新增 `db/migration/V1__baseline.sql`、`V2__constraints.sql`；删除 `schema.sql`、`migration-v2.sql`、`migration-v3.sql`；`application.yml` 启用 Flyway（兼容旧库 baseline） |
| 后端一致性 | `OrderService`/`SocialService`/`AuthService` 加 `@Transactional`；状态流转改条件 UPDATE；唯一键冲突映射 409；`PushService` 事务提交后发 WebSocket；`GlobalExceptionHandler` 处理校验/冲突异常并日志化 |
| 输入校验 | 引入 `spring-boot-starter-validation`；DTO 增补 `@NotBlank/@NotNull/@Size/@Pattern/@DecimalMin/@Digits`；Controller `@Valid`；密码 8–72 位；前端注册/发单校验与验收脚本同步 |
| 测试与 CI | 新增 `BackendIntegrationTest`（9 个集成测试）；`src/test/resources/application-test.yml` 使用 `shunlu_test`；新增 `.github/workflows/ci.yml` |

#### 验证

- 后端集成测试：`mvn test` → `Tests run: 9, Failures: 0, Errors: 0`；空库 Flyway V1 + V2 成功。
- 既有库迁移：启动后端 → `Successfully baselined schema with version: 1` → `Migrating schema shunlu to version "2 - constraints"` → `Successfully applied 1 migration`。
- 验收脚本：`bash scripts/acceptance.sh` → `93 passed, 0 failed`。
- 推送验收：`node scripts/ws-acceptance.mjs` → `21 passed, 0 failed`。
- 前端：`npm run type-check` 通过；`npm run build:h5` → `DONE Build complete.`；`npm ci --dry-run` 通过。
- Maven Wrapper：`mvnw.cmd -v` → Apache Maven 3.9.9；`git ls-files -ci --exclude-standard` 无输出；`frontend/`、`scripts/screenshots/` 跟踪数均为 0。
- 远程 CI 首次运行：`[未验证]`（尚未推送触发 GitHub Actions）。

#### 变更记录

- 2026-12-15：登记并开始执行。
- 2026-12-15：T1–T8 完成；补充本地既有库迁移与全量验收证据。

### PLAN-20261215-02 · 删除项目内全部 skill，降低模型上下文干扰

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-12-15 · T-006
- 目标：移除 `.omp/skills/` 下全部 76 个项目内 skill 文件并提交推送。
- 范围外：不删除 `项目Skill使用说明.md` 文档；不改运行时全局 skill。

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | 删除 `.omp/skills/` 全部文件 | `git ls-files .omp` 无输出 | `已完成` |
| T2 | 提交并推送至 `origin/main` | `git push` 成功，工作区干净 | `已完成` |

#### 变更记录

- 2026-12-15：按用户要求删除全部项目内 skill。

### PLAN-20261215-01 · 重建干净 Git 历史，排除已忽略文件

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-12-15 · T-004
- 目标：新建无历史包袱的初始提交，移除 `.idea/` 与 `backend/target/` 等被忽略的受跟踪文件。
- 范围外：不改业务代码与文档内容；不推送新远端（新仓库地址待提供）。

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | 创建孤立分支并清空索引 | `git checkout --orphan clean-main` | `已完成` |
| T2 | 重新暂存，确认无被忽略文件 | `git ls-files -ci --exclude-standard` 无输出 | `已完成` |
| T3 | 提交并重置 `main` | `git log --oneline --all` 仅 1 条 | `已完成` |
| T4 | 清理旧历史对象与旧远端引用 | `git count-objects -v`；`git log --oneline --all` 仅 1 条 | `已完成` |

#### 变更记录

- 2026-12-15：按用户确认的方案 A 执行。
- 2026-12-15：新增后续操作，绑定并推送至 `git@github.com:lovegit27/ShunF.git`（`origin/main`）。

### PLAN-20261122-02 · 未登录首屏精简为「品牌名 + 登录」独立登录页

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-11-22 · T-002 / T-003
- 目标：未登录首屏只呈现产品名「顺路带个饭」+ 登录表单，移除分段切换、「未登录」、相邻楼栋开关与「去登录」跳转提示。
- 范围外：不改登录/注册接口与后端校验；不改已登录后的业务功能；不做视觉整体换肤。

**已确认决策**：方案 A 独立登录页（无 tabBar）；注册独立成页；默认落在登录表单，注册为文字链。

**落地内容**

| 文件 | 变更 |
| --- | --- |
| `pages.json` | `pages/login/login` 置首 + `navigationStyle: custom`；新增 `pages/register/register` |
| `pages/login/login.vue` | 新建：品牌名、昵称、密码、登录、注册文字链；已登录进入直接 `switchTab` 首页 |
| `pages/register/register.vue` | 新建：迁入性别/楼栋自动匹配、宿舍号、兴趣标签、可见性 |
| `pages/index/index.vue` | 删除未登录提示；`onShow` 未登录跳登录页 |
| `pages/post/post.vue`、`pages/message/message.vue` | 删除重复「去登录」；加 `onShow` 守卫 |
| `pages/profile/profile.vue` | 删除注册/登录分支与相关状态；未登录守卫；退出后回登录页 |
| `pages/order/order.vue` | `onLoad` 未登录守卫 |
| `api/request.ts` | 401 清 token 后 `reLaunch` 登录页 |
| `frontend/src` | 同步以上文件 |

**任务**

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | `pages.json` 增加 login/register，login 置首、自定义导航 | H5 根路径进入登录页，无 tabBar | `已完成` |
| T2 | 新建 `pages/login/login.vue` | 639×1015 仅品牌 + 2 输入 + 登录 + 注册链，无分段/未登录/楼栋开关 | `已完成` |
| T3 | 新建 `pages/register/register.vue` | 实测注册成功进入首页，标签 `["健身"]`、可见性 `after` 落库 | `已完成` |
| T4 | 移除未登录分支、加守卫、401/退出回登录 | 未登录直达 index/message 均跳登录；退出与坏 token 均回登录 | `已完成` |
| T5 | 同步 `frontend/src` | `diff -r` 仅剩 `App.vue`、`main.ts` 等原有框架文件差异 | `已完成` |
| T6 | 构建与浏览器验收 | `type-check` 通过；`build:h5` DONE；真实 Chrome 全流程通过 | `已完成` |

**验证**

- `npm run type-check` → 无输出错误，2.28s。
- `npm run build:h5` → `DONE Build complete.`，10.10s。
- 真实 Chrome 639×1015：登录页文案仅「顺路带个饭 / 昵称 / 密码 / 登录 / 还没有账号？去注册」；`.uni-tabbar` 不可见。
- 注册 `verify52854699` → 首页 tabBar 恢复；退出 → 登录页；未登录直达首页/消息 → 登录页；坏 token 打开首页 → 401 清 token → 登录页。测试账号已从数据库删除。

#### 变更记录

- 2026-11-22：登记草案，等待方案确认。
- 2026-11-22：确认 A / 独立注册页 / 默认登录后执行，T1–T6 完成。

### PLAN-20261122-01 · 建立 state.md / plan.md 台账机制

- 状态：`已完成`
- 关联：`state.md` §5 · 2026-11-22 · T-001
- 目标：让每次任务执行与计划都有固定落点，后续会话可据此恢复上下文。
- 范围外：不改动业务代码、不重跑验收脚本、不调整功能范围。

| # | 任务 | 验收方式 | 状态 |
| --- | --- | --- | --- |
| T1 | 新建 `state.md`：快照/里程碑/验证/问题/执行日志 + 更新协议 | 文件存在，五个章节齐全 | `已完成` |
| T2 | 新建 `plan.md`：使用规则/索引/模板/本计划 | 文件存在，规则与模板可套用 | `已完成` |
| T3 | 新建 `AGENTS.md`：强制后续执行先写计划、后同步状态 | 文件存在且指向两份台账 | `已完成` |
| T4 | `README.md` 文档导航补充两个入口 | 链接路径存在且可跳转 | `已完成` |

#### 变更记录

- 2026-11-22：初版。台账落点定为仓库根目录，与现有中文文档同级，便于直接打开与检索。
