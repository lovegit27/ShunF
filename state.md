# 顺路带个饭 · 项目状态（state.md）

> **唯一执行台账。** 每次任务执行（改代码、跑验收、改配置、写文档）结束后，必须在本文件同步更新：
> 更新「当前快照」中受影响的项，并在「执行日志」末尾**追加**一条记录。
> 只改代码不记状态 = 任务未完成。
>
> 计划本身写在 [plan.md](plan.md)，本文件只记录**执行结果与现状**。

## 0. 更新协议

| 规则 | 要求 |
| --- | --- |
| 更新时机 | 每个任务/阶段结束、验收命令跑完、发现阻塞或风险时 |
| 执行日志 | **只追加**，不改写历史；新条目写在「执行日志」最上方 |
| 状态词 | `待开始` / `进行中` / `已完成` / `阻塞` / `已弃用`，不得自造 |
| 证据 | 状态为「已完成」必须附可复查证据（命令 + 结果 / 文件路径 / 提交号） |
| 未验证 | 未实际运行的检查标 `[未验证]`，禁止写成通过 |
| 日期 | 使用 `YYYY-MM-DD`，时间为本机时区 |

执行日志条目模板：

```markdown
### YYYY-MM-DD · <任务/计划 ID> <标题>
- 变更：<文件/行为，逐条>
- 验证：`<命令>` → <结果>；未跑则写明 `[未验证]` 及原因
- 状态：`已完成` / `进行中` / `阻塞`
- 后续：<遗留事项，没有则写「无」>
```

## 1. 当前快照

| 维度 | 当前值 | 证据 |
| --- | --- | --- |
| 校园端优化 | 已完成 3/3 | PLAN-20261215-05 T3 |
| 微信校园推广体验 | 已完成 3/3 | PLAN-20261215-06 |
| H5 上线与楼栋选择 | 已完成 3/3 | PLAN-20261215-07 |
| H5 注册填写宿舍楼 | 已完成 3/3 | PLAN-20261215-08 |
| 仓库 | `E:/ShunFood`，分支 `main`，阶段 0+1 提交 `be3843b`、阶段 2 提交 `8ca278b` 已推送；远端公开；CI 成功 run #1/#2/#4（阶段 2 run #4 `49496117280`），run #3（docs-only）在测试步骤异常秒退，已记录待观察后续 docs 提交 CI | `git log --oneline -5`、`git push origin main`、Actions 页面 |
| 后端 | Spring Boot 3.2.5 / Java 17 目标 / MyBatis-Plus 3.5.7 / Flyway 9.22.3 / Bean Validation / Actuator / ShedLock 5.13 | `backend/pom.xml`、`backend/src/main/resources/application.yml` |
| 后端构建产物 | `backend/target/` 本地存在，已被 `.gitignore` 排除、不再跟踪 | `git ls-files -ci --exclude-standard` |
| 数据库 | MySQL 8，Flyway 版本 3：`V1` 建表+种子、`V2` 唯一约束/索引/20 外键、`V3` `users.token_version` + `login_attempts` + `shedlock` | `backend/src/main/resources/db/migration/`、`flyway_schema_history` 版本 3 |
| 前端 | `shunlu-frontend/` 唯一源码；接入 WS ticket、登出吊销、列表分页适配、生产构建强制 `VITE_API_BASE`；原 `frontend/` 已删除 | `shunlu-frontend/src/`、`shunlu-frontend/vite.config.ts` |
| 前端构建 | `npm run build:h5` 有 `VITE_API_BASE` 时通过；未设置时按预期失败 | `npm run build:h5` |
| 单元/集成测试 | `BackendIntegrationTest` 13 个集成测试（`shunlu_test` 库）；CI `.github/workflows/ci.yml` | `mvn test` → 13/13 |
| 自动化验收 | `scripts/acceptance.sh`、`scripts/ws-acceptance.mjs`、`scripts/smoke-social.ps1`、`scripts/ui-check.ps1`；`check-prod-env.sh`、`backup-mysql.sh`；Maven Wrapper | `scripts/`、`backend/mvnw*` |
| 验收基线 | 2026-12-15 实测：`mvn test` 13/13、业务断言 93/93、推送断言 22/22、破冰冒烟 ALL PASSED、H5 type-check/build 通过、既有库 Flyway V3、compose config/生产配置检查通过、远程 CI run #4 成功 | 见 §3、§5 |
| 工作区 | 阶段 2 与台账已提交推送（最新 docs 台账提交见 `git log -1`）；`git ls-files -ci --exclude-standard` 无输出 | `git status --short`、`git log --oneline -5` |
| 文档 | `产品方案.md`、`项目实现说明.md`、`项目Skill使用说明.md`、`shunlu-frontend/README.md`、`state.md`、`plan.md`、`AGENTS.md` | 仓库根目录、`shunlu-frontend/` |
| 项目内 Skills | 无（原 `.omp/skills/` 76 个文件已删除，仅保留使用说明文档） | `git ls-files .omp` 无输出 |

## 2. 里程碑

| 里程碑 | 内容 | 状态 | 说明 |
| --- | --- | --- | --- |
| P0 | 发单→抢单→送达→确认→感谢/标签→邀约→结缘好友；隐私、下架、举报/拉黑、爽约限制、实时推送、通知 | `已完成` | 见 `README.md` §六；验收基线 93/93 + 21/21 |
| P1 | 线上支付（需资质，本期线下结算） | `待开始` | 未排期 |
| P1 | 学籍核验改运营人工审核 | `待开始` | 未排期 |
| P2 | 同好话题轻社区、感谢/结缘月度回顾 | `待开始` | 未排期 |
| 工程化 | 单元测试与 CI | `已完成` | 阶段 0+1：Flyway 迁移、事务/条件更新、输入校验、9 个集成测试、GitHub Actions CI（2026-12-15） |

## 3. 验证状态

| 检查 | 最近一次执行 | 结果 | 复跑前置条件 |
| --- | --- | --- | --- |
| `mvn test`（backend） | 2026-12-15 | 13/13 通过；覆盖限流/登出吊销/WS ticket/分页/ShedLock/HTTP 状态/health | 本地 MySQL（自动创建 `shunlu_test`）或 `TEST_DB_URL` |
| 既有库 Flyway 迁移（`shunlu`） | 2026-12-15 | V2 → V3（`token_version`、`login_attempts`、`shedlock`）成功 | 迁移前备份数据库 |
| `bash scripts/acceptance.sh` | 2026-12-15 | 93 passed, 0 failed | 后端 `:8080`、MySQL `shunlu` |
| `node scripts/ws-acceptance.mjs` | 2026-12-15 | 22 passed, 0 failed（ticket 握手 + access token 拒绝） | 同上 |
| `powershell -NoProfile -File scripts/smoke-social.ps1` | 2026-12-15 | ALL PASSED（非 2xx 响应处理生效） | 同上 |
| `npm run type-check`（shunlu-frontend） | 2026-12-15 | 通过 | `node_modules` 已安装 |
| `npm run build:h5`（shunlu-frontend） | 2026-12-15 | 无 `VITE_API_BASE` 退出码 1；注入后 `DONE Build complete.` | 环境变量 `VITE_API_BASE` |
| `bash scripts/check-prod-env.sh` | 2026-12-15 | 合法配置通过（exit 0）；非法配置 7 项失败（exit 1） | 无 |
| `docker compose config -q` | 2026-12-15 | 通过（镜像实际构建/启动 `[未验证]`，Docker daemon 未运行） | Docker daemon |
| `curl /actuator/health` | 2026-12-15 | `{"status":"UP"}` HTTP 200 | 后端启动 |
| GitHub Actions `.github/workflows/ci.yml` | 2026-12-15 | 阶段 2 run #4 `49496117280`（`8ca278b`）：backend/frontend 均 success；run #3 `49493450393`（docs-only `a1a8ca5`）在 `Run integration tests` 步骤 <1s 失败退出 1（完整日志需 GitHub 登录，未能读取；本地与 #1/#2/#4 均通过） | 公开仓库 Actions 页面/API（未认证 API 60 次/小时限额） |
| `scripts/ui-check.ps1` | 2026-11-22（历史记录） | 通过（本轮未重跑） | 后端 `:8080`、H5 `:5173`、Chrome |
| prod profile CORS/WS/密钥 fail-fast | 2026-11-22（历史记录） | 通过（prod yml 仅增管理/票据配置） | 需 prod 环境变量 |

## 4. 已知问题与待办

| # | 类型 | 内容 | 影响 | 状态 |
| --- | --- | --- | --- | --- |
| K-1 | 测试 | 已补 9 个后端集成测试与 GitHub Actions CI；远程 Actions 首次运行尚未触发 | 并发/校验/状态机/隐私有自动回归；远程流水线待首次验证 | `已完成` |
| K-2 | 流程 | 已删除 `frontend/` 重复源码，`shunlu-frontend/` 为唯一前端源码 | 无 | `已完成` |
| K-3 | 环境 | 验收脚本硬依赖本机 MySQL 与已启动后端；集成测试依赖 MySQL（测试库连接可配置） | 纯前端环境仍无法复跑验收脚本 | `已知` |
| K-4 | 仓库 | 已重建历史并排除 `.idea/`、`backend/target/`、`scripts/screenshots/`；已绑定并推送至 `lovegit27/ShunF.git` | 无 | `已完成` |
| K-5 | 文档 | `项目Skill使用说明.md` 自述“本轮未显式加载技能文件”，与实际执行方式需保持一致 | 说明性偏差 | `已知` |
| K-6 | 工程 | 阶段 2 认证安全、HTTP 语义、分页/N+1、ShedLock、健康检查、生产构建约束、部署/备份模板 | 已完成（13 集成测试 + 验收脚本通过） | `已完成` |
| K-7 | 运维 | Docker 镜像实际构建/启动、`ui-check.ps1`、多实例 WebSocket 广播（需 Redis pub/sub 或粘性会话）未在本机验证/实现 | 当前按单实例后端部署；上线前需在预发环境验证镜像与证书 | `待开始` |

## 5. 执行日志

### 2026-12-15 · PLAN-20261215-08 T3 已完成
- vue-tsc --noEmit、uni build H5 通过。Chrome 在本机 4279 联调测试库：注册输入 4、507，退出后仅昵称密码登录，资料保留 4栋 507。截图 shunlu-frontend/dist/1190,920.png；临时测试页已移除。

### 2026-12-15 · PLAN-20261215-08 T2 已完成
- login.vue 和 api/request.ts 恢复原始登录流程，去掉临时 token；register.vue 接受 4 或 4栋等写法，README 已同步。

### 2026-12-15 · PLAN-20261215-08 T1 已完成
- 核对 git diff：登录新增的楼栋拦截、临时 token 和换楼弹窗均由上一轮引入，注册和个人资料可独立使用。

### 2026-12-15 · PLAN-20261215-08 T0 进行中
- 按用户纠正调整 H5 认证入口。验证 [未验证]。

### 2026-12-15 · PLAN-20261215-07 T3 已完成
- mvn.cmd -o test -q 15/15 通过，mvn.cmd -o -q -DskipTests package 成功。vue-tsc --noEmit 和 uni build（H5，API 127.0.0.1:18080）通过。本机 Chrome 390×844 使用 shunlu_test 验证注册 4 栋、资料改 3 栋、未选拦截、登录改 4 栋 511、刷新持久化，见 shunlu-frontend/dist/1190,935.png（本机忽略文件）。临时测试页已清理。4279 返回 HTTP 200，18080 健康 UP。bash -n 与临时参数 --compose、docker compose config -q 通过，示例值和混入 HTTP 来源被拒。生产域名、证书与公网部署 [未验证]，按用户选择不发布。

### 2026-12-15 · PLAN-20261215-07 T2 已完成
- H5 登录、注册与个人页共用 DormPicker。增加已认证 POST /api/auth/dorm 与集成用例。README 明确发布顺序，check-prod-env.sh --compose 对齐 MySQL 配置，保留独立数据源模式。

### 2026-12-15 · PLAN-20261215-07 T1 已完成
- H5 login.vue 未选择楼栋，register.vue 仅自动匹配 3/7 栋，AuthService 实际支持 3/4/7/8 栋。生产 .env 与 deploy/certs 缺失。

### 2026-12-15 · PLAN-20261215-07 T0 进行中
- MVP 转向 Web/H5，小程序后续以需求验证、企业主体备案及类目资质为前提。验收 [未验证]。

### 2026-12-15 · PLAN-20261215-06 T3 已完成
- shunlu-frontend 中 vue-tsc --noEmit、VITE_API_BASE=http://localhost:8080 下 uni build -p mp-weixin 与 uni build 均通过。node --test tests/weixin.cjs 7/7 通过（模拟交互、时间边界、楼层、分享与平台隔离）。检查 dist/build/mp-weixin/pages/index/index.json 与 WXML，git diff --check 通过。AppID 为空，真机、真实转发与生产联调 [未验证]。

### 2026-12-15 · PLAN-20261215-06 T2 已完成
- 微信条件编译覆盖 7 个页面，新增 src/weixin/campus.ts 与 static/mp-weixin 两张本地 PNG。检查编译后 WXML 和 WXSS，首页支持下拉刷新，分享路径固定到登录页。

### 2026-12-15 · PLAN-20261215-06 T1 已完成
- 核对 src/pages/{register,post,index,order,profile}、RegisterReq 和 OrderService。默认 12:00、接单直接提交、注册选填区过长。分享需独立封面，订单列表只展示楼层。

### 2026-12-15 · PLAN-20261215-06 T0 进行中
- 计划已登记，微信构建与流程检查 [未验证]。

### 2026-12-15 · PLAN-20261215-05 T3 已完成
- shunlu-frontend 运行 node node_modules/vue-tsc/bin/vue-tsc.js --noEmit、VITE_API_BASE=http://localhost:8080 下 uni build 和 uni build -p mp-weixin 均通过。Chrome 1200×800 和 390×844 截图见 dist/1200,800.png、dist/1576,890.png（本机忽略文件）。模拟订单检查密码显隐、搜索及清除、费用合计通过，见 dist/result.png。重建 H5 已移除模拟页。真机、真实服务全链路和性能倍数 [未验证]。

### 2026-12-15 · PLAN-20261215-05 T2 已完成
- 登录插画、列表搜索、并发及过期响应保护、发单费用和时间选择已写入 shunlu-frontend/src。后端新增 activeBuyerOnly，mvn.cmd -o test -q 通过 14 项，见 backend/target/surefire-reports。vue-tsc --noEmit 无报错。

### 2026-12-15 · PLAN-20261215-05 T1 已完成
- src/pages/index/index.vue 串行请求、异常清空列表，register/register.vue 密码提示与校验冲突，post/post.vue 发布后未清表单。运行验收 [未验证]。

### 2026-12-15 · PLAN-20261215-05 进行中
- 已登记 plan.md 三项任务，验收 [未验证]。

### 2026-12-15 · T-010 工程阶段 2（PLAN-20261215-04）

- 变更：
  - 数据库：新增 Flyway `V3__auth_security_and_locks.sql`（`users.token_version`、`login_attempts`、`shedlock`）。
  - 认证安全：`LoginGuard` 登录失败限流（15 分钟 5 次锁定 15 分钟，429）；`TokenService` 带 `purpose/ver`、access 默认 1 天、WS ticket 60 秒；`AuthInterceptor`/`WebSocketHandshakeInterceptor` 校验版本；新增 `POST /api/auth/logout`、`POST /api/auth/ws-ticket`；前端退出调用登出、推送连接先取 ticket。
  - HTTP 语义：`GlobalExceptionHandler` 返回真实 HTTP 状态码；`request.ts` 与 PowerShell 脚本适配非 2xx；日志走 slf4j。
  - 分页/N+1：新增 `PageResp`；订单/邀约/消息列表支持 page/size（上限 50）；订单/邀约/感谢批量填充；`findFriendship` 点查；前端页面顺序拉取分页。
  - 调度/运维：ShedLock + `shedlock` 表保护超时下架/邀约过期/通知清理；`SchedulingActivation` 测试可关闭调度；新增 Actuator health；生产构建强制 `VITE_API_BASE`（CI 注入）。
  - 部署：新增 `backend/Dockerfile`、`shunlu-frontend/Dockerfile`、`docker-compose.yml`、`deploy/nginx.conf`、`.env.example`、`scripts/check-prod-env.sh`、`scripts/backup-mysql.sh`；更新 README/实现说明/前端 README。
  - 测试：`BackendIntegrationTest` 扩至 13 个（限流/登出吊销/WS ticket/分页/ShedLock/HTTP 状态/健康检查）；脚本同步。
- 验证：
  - `mvn test`：13/13 通过；`DROP DATABASE shunlu_test` 后空库 Flyway V1–V3 成功；本地连续 3 次全绿。
  - 既有 `shunlu` 库启动：Flyway V2 → V3 成功。
  - `bash scripts/acceptance.sh`：93 passed, 0 failed；`node scripts/ws-acceptance.mjs`：22 passed, 0 failed；`smoke-social.ps1`：ALL PASSED。
  - 前端：`npm run type-check` 通过；无 `VITE_API_BASE` 构建退出 1；注入后 `DONE Build complete.`。
  - 运维：`check-prod-env.sh` 合法通过/非法 7 项失败；`docker compose config -q` 通过；`/actuator/health` → `{"status":"UP"}`；`bash -n` 脚本通过。
  - 提交推送：`8ca278b feat: 完成工程阶段 2（认证安全、分页、调度锁与部署配置）` 已推送 `origin/main`。
  - 远程 CI：run #4 `49496117280`（`8ca278b`，https://github.com/lovegit27/ShunF/actions/runs/49496117280）：backend success、frontend success。另：docs-only `a1a8ca5` 的 run #3 失败于 `Run integration tests`（步骤 <1s 退出 1；完整日志需登录，未能读取）；Docker 镜像构建/启动 `[未验证]`（daemon 未运行）；`ui-check.ps1` 本轮未跑。
- 状态：`已完成`
- 后续：阶段 2 完成；上线前在预发环境验证 Docker 镜像/Nginx 证书、补跑 `ui-check.ps1`；多实例部署需补 Redis pub/sub 或粘性会话；下一阶段可开始 P1（学籍人工审核、支付需资质）或按产品优先级推进。

### 2026-12-15 · T-009 确认远程 CI 首次运行

- 变更：仓库设为公开后，核验 GitHub Actions 运行结果；更新 `state.md` 快照与验证状态。
- 验证：
  - `curl https://api.github.com/repos/lovegit27/ShunF/actions/runs?per_page=10` → `total_count: 2`，两次均 `status: completed`、`conclusion: success`。
  - run #1 `49492737034`（`be3843b`，https://github.com/lovegit27/ShunF/actions/runs/49492737034）：`backend` success、`frontend` success。
  - run #2 `49492930944`（`efcc80d`，https://github.com/lovegit27/ShunF/actions/runs/49492930944）：`backend` success、`frontend` success。
- 状态：`已完成`
- 后续：无；可进入阶段 2（登录限流、JWT 吊销/刷新、WS ticket、分页与 N+1、多实例调度锁、部署与监控）。

### 2026-12-15 · T-008 提交推送阶段 0+1 并确认 CI

- 变更：
  - 提交阶段 0+1 全部 68 个文件：`be3843b build: 完成工程阶段 0+1（仓库收敛、Flyway、一致性校验与 CI）`。
  - 追加本台账条目（当前提交另计）。
- 验证：
  - `git push origin main` → `f7cffef..be3843b  main -> main` 成功；`git ls-remote --heads origin main` 返回 `be3843b2880ad11330f84a4b70c1d4581268d733`。
  - 远程 CI 结果：`[未验证]`。`gh` 未安装；`curl https://api.github.com/repos/lovegit27/ShunF` 与网页 Actions 地址均返回 404（私有仓库、无可用 API Token）；`browser` relay 报扩展未连接。
- 状态：`阻塞`
- 后续：需要 GitHub 登录态/Token 或人工查看 Actions 页面，确认 `be3843b` 对应 CI 运行结果。

### 2026-12-15 · T-007 工程阶段 0 + 阶段 1（PLAN-20261215-03）

- 变更：
  - 仓库：删除 `frontend/` 重复源码；新增 `shunlu-frontend/README.md`；`scripts/screenshots/` 取消跟踪并写入 `.gitignore`；生成 `backend/mvnw`、`mvnw.cmd`、`.mvn/wrapper/maven-wrapper.properties`；更新 `.gitignore`（截图与 `.env.production/development`）。
  - 文档：更新 `README.md`（Flyway 建库、唯一前端源码、集成测试/CI）、`项目实现说明.md`（Flyway、密码策略、测试/CI、本地启动）、`项目Skill使用说明.md`（迁移文件引用）。
  - 数据库：新增 `backend/src/main/resources/db/migration/V1__baseline.sql`、`V2__constraints.sql`（昵称唯一、双向待回应邀约唯一生成列、查询索引、20 个外键）；删除 `schema.sql`、`migration-v2.sql`、`migration-v3.sql`；`application.yml` 启用 Flyway 与旧库 baseline。
  - 后端一致性：`OrderService`/`SocialService`/`AuthService` 加 `@Transactional`；订单/邀约状态流转改为带状态条件的原子 UPDATE；唯一键竞态转 409；`PushService` 改为事务提交后发送 WebSocket；`GlobalExceptionHandler` 映射校验/唯一/完整性异常并日志化。
  - 输入校验：`pom.xml` 加 `spring-boot-starter-validation`、Flyway、`spring-boot-starter-test`；全部请求 DTO 加 Bean Validation 约束并在 Controller 使用 `@Valid`；`OrderService.create` 校验档口存在、金额非负、宿舍号格式与长度；注册密码改为 8–72 位；同步 `login/register/post` 前端校验与 4 个验收脚本的测试密码。
  - 测试/CI：新增 `backend/src/test/resources/application-test.yml`（`shunlu_test`、关闭 SQL 日志）与 `BackendIntegrationTest`（9 个用例：校验、并发昵称/抢单/感谢/邀约、送达取消竞争、状态机与隐私、取消/爽约、过期邀约持久化、超时下架）；新增 `.github/workflows/ci.yml`（MySQL 8 service + 后端测试 + 前端 type-check/build）。
- 验证：
  - `mvn test`（backend）→ `Tests run: 9, Failures: 0, Errors: 0`；空库 Flyway 成功应用 V1+V2。
  - 启动后端（本地 `shunlu` 库）→ Flyway `Successfully baselined schema with version: 1`，`Migrating schema shunlu to version "2 - constraints"`，`Successfully applied 1 migration`；`flyway_schema_history` 当前版本 2，外键计数 20。
  - `bash scripts/acceptance.sh` → `93 passed, 0 failed`。
  - `node scripts/ws-acceptance.mjs` → `21 passed, 0 failed`。
  - `npm run type-check` → 通过；`npm run build:h5` → `DONE Build complete.`；`npm ci --dry-run` → 通过。
  - `mvnw.cmd -v` → Apache Maven 3.9.9；`git ls-files -ci --exclude-standard` 无输出；`git ls-files frontend`、`git ls-files scripts/screenshots` 均为空。
  - 远程 GitHub Actions：`[未验证]`（尚未推送触发）。
- 状态：`已完成`
- 后续：阶段 2（登录限流、JWT 吊销/刷新、WS ticket、列表分页与 N+1、多实例调度锁、部署与监控）；推送本次提交后确认 CI 首次运行。

### 2026-12-15 · T-006 删除项目内全部 skill（PLAN-20261215-02）

- 变更：
  - 执行 `git rm -r .omp/skills`，删除 `.omp/skills/` 下 76 个 skill 文件并移除空目录 `.omp/`。
- 验证：
  - `git ls-files | grep -i '\\.omp\\|SKILL\\.md'` → 无输出。
  - 提交并推送 `origin/main` 成功，工作区干净。
- 状态：`已完成`
- 后续：无。

### 2026-12-15 · T-005 推送干净历史至新远程仓库

- 变更：
  - `git remote add origin git@github.com:lovegit27/ShunF.git`。
  - `git push -u origin main` 推送单一初始提交。
- 验证：
  - `git push` 输出 `* [new branch] main -> main`，已设置上游 `origin/main`。
- 状态：`已完成`
- 后续：无。

### 2026-12-15 · T-004 重建干净 Git 历史（PLAN-20261215-01）

- 变更：
  - 以 `git checkout --orphan` 创建无父提交历史，`git rm -r --cached .` 后重新 `git add -A`。
  - 排除 `.idea/`、`backend/.idea/`、`backend/target/`（共移除 83 个被忽略的受跟踪文件），保留 204 个项目文件（含 `.omp/`）。
  - 提交 `init: 顺路带饭项目` 并将分支重命名为 `main`；移除旧 `origin`（`SF.git`）与远端跟踪引用，执行 `git reflog expire` + `git gc --prune=now`。
- 验证：
  - `git ls-files -ci --exclude-standard` → 无输出。
  - `git log --oneline --all` → 仅 1 条提交。
  - `git status --short` → 干净。
- 状态：`已完成`
- 后续：提供新仓库地址后执行 `git remote add origin <url>` 与 `git push -u origin main`。

### 2026-11-22 · T-003 登录首屏精简落地（PLAN-20261122-02）

- 变更：
  - `pages.json`：`pages/login/login` 置首且自定义导航，新增 `pages/register/register`。
  - 新增 `pages/login/login.vue`：仅品牌名 + 昵称/密码/登录 + 注册文字链；`login` 页无 tabBar。
  - 新增 `pages/register/register.vue`：迁入原注册字段（性别、楼栋自动、宿舍号、标签、可见性）。
  - `index/post/message/profile`：删除未登录提示与「去登录」；未登录进入时 `reLaunch` 登录页。
  - `profile`：移除注册/登录表单与相关状态；退出登录后回登录页。
  - `order`：`onLoad` 未登录守卫。
  - `api/request.ts`：401 清 token 后回登录页。
  - `frontend/src`：同步以上全部文件；`项目实现说明.md`、`frontend/README.md` 页面表更新。
- 验证：
  - `npm run type-check` → 通过。
  - `npm run build:h5` → `DONE Build complete.`
  - 真实 Chrome 639×1015：登录页文案仅「顺路带个饭 / 昵称 / 密码 / 登录 / 还没有账号？去注册」，tabBar 不可见。
  - 注册新账号 → 首页且 tabBar 恢复，标签 `["健身"]`、可见性 `after` 落库；退出 → 登录页；未登录直达首页/消息 → 登录页；坏 token → 401 清 token → 登录页。
  - 测试账号 `verify52854699` 已从 `users` 删除。
- 状态：`已完成`
- 后续：可重跑 `scripts/acceptance.sh` / `ws-acceptance.mjs` 做整体回归（需要后端与 MySQL，当前均已启动）。

### 2026-11-22 · T-002 登录首屏精简方案（待确认）

- 变更：在 `plan.md` 登记 `PLAN-20261122-02`（草案）；本文件快照未变；**未修改任何代码**。
- 核对：`index.vue` 顶部分段/未登录/相邻楼栋常驻，未登录仅提示去「我的」；`profile.vue` 承载注册/登录表单；`post/message` 重复同款提示；`request.ts` 401 回「我的」。
- 验证：仅静态阅读现有源码与 `pages.json`；未构建、未跑浏览器（方案未确认）。
- 状态：`进行中`
- 后续：确认方案 A/B/C 与注册入口归属后执行 T1–T6。

### 2026-11-22 · T-001 建立计划与状态台账机制

- 变更：
  - 新建 `state.md`（本文件）：快照、里程碑、验证状态、已知问题、执行日志。
  - 新建 `plan.md`：计划索引 + 计划模板 + PLAN-20261122-01 记录。
  - 新建 `AGENTS.md`：规定后续每次执行先写计划、后同步状态。
  - `README.md`：文档导航补充 `state.md` / `plan.md` 入口。
- 验证：文件已写入并回读确认结构完整；`README.md` 导航链接路径存在。未运行代码/验收脚本（本次无代码改动）。
- 状态：`已完成`
- 后续：后续每个任务按 §0 协议追加日志。
