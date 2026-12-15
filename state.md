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
| 仓库 | `E:/ShunFood`，分支 `main`，单一初始提交（历史已重建），远端 `git@github.com:lovegit27/ShunF.git` | `git log --oneline --all`、`git remote -v` |
| 后端 | Spring Boot 3.2.5 / Java 17 目标 / MyBatis-Plus 3.5.7 | `backend/pom.xml` |
| 后端构建产物 | `backend/target/shunlu-backend-0.0.1-SNAPSHOT.jar` 本地存在，已被 `.gitignore` 排除、不再跟踪 | `git ls-files -ci --exclude-standard` |
| 数据库 | MySQL 8，10 张表；`schema.sql` + `migration-v2.sql` + `migration-v3.sql` | `backend/src/main/resources/` |
| 前端 | uni-app（Vue 3 + Vite + TS），7 个页面目录：login / register / index / order / post / message / profile | `shunlu-frontend/src/pages/` |
| 前端构建 | `shunlu-frontend/dist` 存在（历史构建产物） | `ls shunlu-frontend/` |
| 单元测试 | **无**（`backend/src/test` 不存在，无 CI） | `find backend/src/test` 为空 |
| 自动化验收 | `scripts/acceptance.sh`、`scripts/ws-acceptance.mjs`、`scripts/smoke-social.ps1`、`scripts/ui-check.ps1` | `scripts/` |
| 验收基线 | 93/93 业务断言、21/21 推送断言、H5 构建、prod CORS/WS 校验通过 | 来源：`项目Skill使用说明.md` §3.8（2026-11-22 记录），**本轮未重跑**；本轮登录页改动验证见 §3 |
| 工作区 | 干净；`.idea/`、`backend/.idea/`、`backend/target/` 等已忽略文件不再受跟踪 | `git status --short`、`git ls-files -ci --exclude-standard` |
| 文档 | `产品方案.md`、`项目实现说明.md`、`项目Skill使用说明.md`、`state.md`、`plan.md`、`AGENTS.md` | 仓库根目录 |
| 项目内 Skills | 无（原 `.omp/skills/` 76 个文件已删除，仅保留使用说明文档） | `git ls-files .omp` 无输出 |

## 2. 里程碑

| 里程碑 | 内容 | 状态 | 说明 |
| --- | --- | --- | --- |
| P0 | 发单→抢单→送达→确认→感谢/标签→邀约→结缘好友；隐私、下架、举报/拉黑、爽约限制、实时推送、通知 | `已完成` | 见 `README.md` §六；验收基线 93/93 + 21/21 |
| P1 | 线上支付（需资质，本期线下结算） | `待开始` | 未排期 |
| P1 | 学籍核验改运营人工审核 | `待开始` | 未排期 |
| P2 | 同好话题轻社区、感谢/结缘月度回顾 | `待开始` | 未排期 |
| 工程化 | 单元测试与 CI | `待开始` | 当前无 `src/test`、无流水线 |

## 3. 验证状态

| 检查 | 最近一次执行 | 结果 | 复跑前置条件 |
| --- | --- | --- | --- |
| `bash scripts/acceptance.sh` | 2026-11-22（历史记录） | 93/93 | MySQL 8 已建库；后端在 `:8080` 启动 |
| `node scripts/ws-acceptance.mjs` | 2026-11-22（历史记录） | 21/21 | 同上 |
| `npm run build:h5`（shunlu-frontend） | 2026-11-22 | `DONE Build complete.`（10.10s） | `node_modules` 已安装 |
| prod profile CORS/WS/密钥 fail-fast | 2026-11-22（历史记录） | 通过 | 需 prod 环境变量 |
| `npm run type-check`（shunlu-frontend） | 2026-11-22 | 通过（2.28s） | 无 |
| 登录页真机尺寸验收（Chrome 639×1015） | 2026-11-22 | 通过：仅品牌+登录，无 tabBar；注册/登录/退出/401/守卫全链路 | 后端 `:8080`、H5 `:5173` |
| 本轮文档变更 | 2026-11-22 | 文件创建成功、链接可达 | 无 |

## 4. 已知问题与待办

| # | 类型 | 内容 | 影响 | 状态 |
| --- | --- | --- | --- | --- |
| K-1 | 测试 | 后端无单元测试、无 CI，回归依赖手工脚本 | 重构风险靠验收脚本兜底 | `待开始` |
| K-2 | 流程 | `frontend/src` 与 `shunlu-frontend/src` 靠手工复制同步，仅框架文件存在差异 | 双份源码可能漂移 | 观察 |
| K-3 | 环境 | 验收脚本硬依赖本机 MySQL 与已启动后端 | 无法在纯前端环境复跑 | 已知 |
| K-4 | 仓库 | 已重建历史并排除 `.idea/`、`backend/target/`；已绑定并推送至 `lovegit27/ShunF.git` | 无 | 已完成 |
| K-5 | 文档 | `项目Skill使用说明.md` 自述“本轮未显式加载技能文件”，与实际执行方式需保持一致 | 说明性偏差 | 已知 |

## 5. 执行日志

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
