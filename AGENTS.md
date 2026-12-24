# Project working instructions

> **【任务分类与顺序澄清｜防止任务跑偏】** 项目始终按用户定义的五大类分类。本文列出的六项是**第三类（Legado 运行时）的六项既定任务顺序**，不是独立于五大类之外的“Legado 核心六阶段”，也不是另一套全项目阶段体系；不得把六项顺序误说成新的分类。第三类具体工作以这六项顺序、`03-LEGADO-RUNTIME-INDEX.md` 的第三类专属记录及当前任务指令共同确定。旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前数字任务记录号**。不得因看到这些词就切换到旧门禁或要求先取得旧架构 GO/NO-GO。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

These instructions are persistent requirements for all future work on this repository. Read this file before making changes.

## <span style="color:red">【醒目必读｜第一层自动验证，不要让用户手动操作】</span>

**默认自动路径：真实代码/回归测试改动 → 一次性原子提交并推送 main（命中 workflow 的 push.paths，提交信息不含 [skip ci]/[ci skip]）→ GitHub Actions 自动启动第一层验证 → 按该提交 SHA 自动查询并跟踪结果。** 用户已经明确授权本轮验证时，按此路径直接执行，不再要求用户手动点击 Actions、重复发送“开始验证”或再次授权同一轮验证。

- 唯一第一层工作流：`.github/workflows/legado-stage1-tests.yml`（ID `448736911`）；当前 mainline workflow 的 push filter 是自动触发入口。优先使用可用的 workflow_dispatch；若没有 dispatch 写入能力，必须使用上述**真实且必要的代码/回归测试改动**作为自动 push 触发，不得把“没有 dispatch 工具”直接当成最终阻塞。
- 提交前必须先读本文件、quick-start、对应类别索引、当前任务记录及固定上游；完成代码审查后，将必要代码/测试与同步文档放进**同一个原子 main 提交**。不要分文件连续提交。
- 只有真实改动命中 `on.push.paths` 才会启动。文档单独修改、空提交、dummy 文件、无关改动都不会触发；严禁为触发 CI 人为制造改动。若当前没有真实必要代码/测试变更，且没有可用 dispatch，才报告客观阻塞，不得伪造运行。
- 推送后立即按**精确提交 SHA + event=push**查询 Actions，核对 workflow ID/path；再持续跟踪 jobs、结论和报告 artifact。旧 SHA 的 run 不能代替当前 SHA。
- 第一层运行的 App JVM 测试可能覆盖第二类阅读器测试；用户明确授权本轮包含第二类测试时，按授权范围执行现有第一层工作流，不要把第二类测试误记为第三类实现成果。第一层与第二层八大类完整验收仍然分开，不能顺带启动第二层。
- 不得取消运行、不得重复触发；若发现额外 run，先查明触发来源并记录，不要自动取消。

## Fast-start / bounded reading (mandatory)
- At the start of every task, read this file and `docs/LEGADO-CORE-QUICK-START.md`.
- Read `docs/project-completion-checklist.md` only at its quick status summary and latest dated update; do not load the full historical document by default.
- Read `docs/PROJECT-TASK-CATEGORIES.md` for authoritative five-category boundaries; read `02-READER-INDEX.md` for second-category reader work; read `03-LEGADO-RUNTIME-INDEX.md` for third-category Legado runtime work and `03-LEGADO-CI-SUMMARY.md` for its concise purpose/current status. Do not open old per-CI ledgers; they have been removed from the working tree. Use Git history or native Actions records only when a specific historical fact is necessary.
- For Legado nested AJAX/PoC-3 work, consult only the relevant sections (§21.4–§24) of `docs/audits/legado-runtime-poc3-service-contract-map.md` before touching related code.
- For Phase 2 compatibility audits, read `docs/audits/legado-core-exclusions.md` and reopen an excluded area only when its recorded reopen condition is met; keep new exclusions in that index rather than duplicating audits.
- Record each Phase 2 area excluded after upstream comparison in that index with the pinned scope, current implementation, evidence/tests, validation status, and reopen condition; do not repeat an exclusion audit without a recorded reopen trigger.
- The quick-start document is the compact current-state source; after a task, update it and the full checklist's dated log. Keep only concise third-category scope/purpose/status in `03-LEGADO-CI-SUMMARY.md`; do not recreate verbose per-CI ledgers or duplicate run logs.

## 五大类唯一归属规则

- 项目分类权威定义见 `docs/PROJECT-TASK-CATEGORIES.md`；任何阶段清单、索引、架构图均不得覆盖该定义。
- 第一类：Badcat UI 的非阅读器页面外观、导航和交互。
- 第二类：原生阅读器、分页、Canvas、章节排版、阅读器图片/字体/高亮及阅读状态。
- 第三类：Legado 运行时与书源/规则/请求/章节数据获取及引擎持久化。
- 第四类：AdBlock / AdMark。
- 第五类：PPRule（小说、漫画、视频）。
- 第三类第 4 项中的分页是多页搜索/目录/正文数据抓取；第二类分页是正文屏幕分页。严禁混淆。

## User requirements
- Second-category native pagination renderer implementation: a measured-page Canvas host must consume the immutable chapter/page model directly; it must be connected through a request-fenced live Activity pipeline before replacing the existing WebView. Keep WebView fallback until the native chapter is complete and all UI/progress/bookmark/read-aloud/image/link behaviors are wired.
- **旧阅读器退役顺序（用户明确要求）：** 必须先把旧 WebView renderer 实际承担的所有正文、CSS/HTML、资源、交互、阅读状态、DOM 位置/书签/朗读和兼容用途迁移到新 Canvas/统一原生管线；同时处理实验段落 RecyclerView 与 WebView 净化跨类依赖。先将 WebView 降为按需 fallback，再以真实书源/章节 fixture、API 28/35、完整阅读状态与交互回归证明功能等价；只有所有退役门槛通过后才可删除 WebView 及仅供旧 renderer 使用的代码。审计记录见 `docs/task-registers/02-READER-418.md`。不得因 Canvas 已成为主 renderer 就提前删除 fallback。
## 第二类必读路线｜先迁移旧阅读器，再建设多阅读器平台，最后做界面

这是用户明确指定的第二类长期主路线，优先级高于任何先搭空壳架构、先做新阅读器 UI 或先删除旧实现的建议。每次第二类任务开始前必须先读本节，并以 `02-READER-INDEX.md` 与当前专属任务记录追踪执行。

### 总目标
把当前旧 Badcat 阅读器实际承担的能力完整迁移到新的 Canvas/统一原生阅读器管线，使新实现真正接替旧实现；随后建立可扩展的多阅读器平台，让不同阅读器外观、布局、操作和功能能够独立组合与定制；最终再开发各阅读器的界面和交互。番茄、起点仅是风格示例，不构成数量或类型上限。

### 严格执行顺序

1. **第一步：先完成旧 Badcat 阅读器迁移。**
   - 以旧 Badcat 阅读器的真实行为、代码调用链、APK/界面证据和固定上游 Legado 契约为迁移基准，不凭类名或文档宣称功能已接管。
   - 逐项迁移旧实现承担的正文与章节显示、分页/滚动、CSS/HTML/净化、图片/字体/SVG/其它资源、链接/按钮/评论等交互、无障碍、阅读进度与位置、书签及 DOM 锚点兼容、朗读控制/跟随/高亮、选择/手势/翻页动画、阅读设置和生命周期行为。
   - 追踪旧 WebView、Canvas、Activity、阅读状态存储、净化脚本和资源加载之间的真实调用链；发现缺口必须继续追到根因和上游语义，能修复的直接补齐代码与回归，不把问题清单当作完成成果。
   - 保留必要的 WebView 按需 fallback，直到所有旧功能已迁移或有明确、经过验证的原生替代；用真实书源/章节 fixture、完整状态与交互回归及 API 28/35 等适用验证证明等价。未达到等价门槛前不得删除 WebView fallback、旧兼容代码或旧数据迁移路径。
   - 本阶段只聚焦迁移和功能等价，不提前建设多阅读器空壳，不先做番茄/起点等新外观，也不以重做 UI 代替功能迁移。

2. **第二步：旧阅读器迁移闭环后，再建设多阅读器平台地基。**
   - 第一款正式阅读器模块必须是迁移完成的原版 Badcat 阅读器；公共引擎/数据能力与阅读器表现层分离，避免把 Badcat 专属逻辑写死在公共层。
   - 建立统一章节/正文/资源/分页/阅读位置/进度/书签/朗读/缓存等公共能力，以及稳定的 Reader API、适配器和扩展点；各阅读器模块可独立定义页面结构、布局、工具栏、菜单、手势、翻页方式/动画、主题和交互策略。
   - 支持持续增加任意数量的阅读器方案，而非只为番茄或起点做双选；支持从零创建自定义阅读器、复制现有阅读器后修改、组合可复用模块，并对每个方案独立保存、切换、版本升级和回滚。
   - 规划阅读器模块的 manifest、版本、依赖、冲突检测、迁移与回滚；支持方案导入/导出/分享。配置包优先采用受约束的声明式描述和安全扩展 API，不因定制能力而默认执行任意不可信代码。
   - 公共能力不得抹平阅读器差异；模块缺少能力时应明确声明并安全降级。第三方专有账号/服务不得在没有授权接口时声称可完整复制。

3. **第三步：平台地基稳定后，才开始各阅读器 UI/交互实现。**
   - 先把原版 Badcat 作为第一个模块接入并保持原有视觉与操作体验，再逐个开发其它官方/自定义阅读器方案。
   - 每个方案的布局、页面、按钮、菜单、手势、翻页动画、主题与功能均由其自身模块定义；允许用户随时调整布局和 UI，不要求修改公共阅读内核。
   - UI 工作不得倒置前两步顺序，也不得以某个示例风格限制未来阅读器的数量和定制范围。

### 阶段退出条件与禁止事项
- 迁移阶段未完成前，不得宣称新阅读器已完全替代旧阅读器，不得删除旧 renderer/WebView fallback。
- 平台地基阶段未完成前，不得把单一阅读器的专属 UI 直接固化为公共架构。
- 不得跳过旧功能盘点、真实调用链、回归覆盖和兼容数据处理；不得只新增接口/空类/架构文档就称为迁移或平台完成。
- 每个阶段均须有可追溯的任务记录、代码与回归证据；验证、构建、APK、CI 和完整验收仍遵守各自独立授权边界。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；唯一开发主线为 `main`。不访问服务器，不修改原始 APK/原始数据。

---
- Work directly from the repository and source URLs the user provides. Inspect source data and code yourself; do not ask the user to download or upload files that can be fetched from the supplied URL.
- **代码操作统一授权（用户明确授权，持久规则）：** 用户已统一授权本仓库全部代码相关操作，包括读取/检索源码与上游、差异分析、创建/修改/删除/重构代码及回归测试、同步必要的项目文档，以及按单主线规则在 `main` 上提交和推送；后续不得对这些代码操作逐项重复索取授权。该授权不自动扩大到验证/构建/打包 APK、启动或取消 CI、修改工作流、服务器访问、原始 APK/原始数据操作或第二层八大类完整验收；这些仍按各自既有边界执行。任何验证结果若要写入本总必读清单，必须先取得用户对该次清单写入的明确授权；未获授权时可在任务回复和允许更新的任务状态文档中如实记录，但不得改写本文件的验证记录。用户可随时收窄或撤销授权，以最新明确指令为准。
- Prioritize fixing reported defects with code changes and regression tests. Do not stop at explanations or merely list likely causes.
- **发现缺口/阻塞必须追到闭环（用户明确要求，强制执行）：** 后续工作中一旦发现缺口、失败或阻塞，必须继续追踪到实际源码、调用链、数据/状态流和对应上游契约；能在当前授权范围内修复的，直接完成最小完整修复并补回归测试、同步必要文档，再做针对性复查。不得把“发现问题”“列出待办”“说明原因”当作阶段成果或提前汇报；不得把可修问题留给用户催促或下一轮。若确有客观阻塞、缺少必要权限/外部条件或超出授权边界，先穷尽当前可执行的排查与替代路径，明确具体阻塞证据、已完成的闭环工作和唯一所需条件；不得越权执行 CI、构建/APK、工作流或服务器操作。只有完成当前可修范围并复核后，才汇报结果与仍无法消除的客观阻塞。
- 第三类六项顺序是默认推进顺序；用户明确授权跨项修复时，不得仅因某个兼容性缺陷属于后续项就延后处理。 Fix the smallest complete cross-stage dependency using the pinned upstream contract and regression tests; document the phase boundary crossed and keep phase-completion claims separate. Existing CI/workflow/APK authorization limits remain unchanged.
- Preserve the existing app UI and visual design unless the user explicitly requests UI changes.
- Do not repeatedly ask for project background or information already present in issues, commits, chats, or repository files.
- Be concise and action-oriented in user updates.
- Never claim a fix, test, build, source, or APK is successful unless it has actually been verified. Clearly separate app-side defects from upstream website/network failures (403/404/429/5xx, TLS, timeouts).
- After each meaningful change, run the narrowest relevant tests, then the full available test/build workflow when practical. Inspect CI results and artifacts before sharing them.
- Keep source compatibility broad: implement Legado-compatible JavaScript bridge APIs and rule semantics with regression tests; do not patch one source with brittle special cases when a shared compatibility fix is appropriate.
- Treat search, book detail, TOC extraction, chapter opening, and chapter content as one end-to-end reading flow. Verify each stage independently.
- Keep this file updated when the user gives new durable project requirements.
- Do not retain cancelled historical CI runs in any required-reading checklist or concise CI summary. Keep only important CI evidence that affects current decisions (meaningful pass/fail results, unresolved failures, or an active run); consult raw Actions history only when a specific cancelled run must be investigated.

## Single-mainline and checklist synchronization guard (mandatory)

- The current required-reading baseline declares `main` as the only development branch. Resolve the live `refs/heads/main` HEAD at task start and again immediately before writing. All work must be based on that exact SHA.
- Treat `integration/legado-upstream-runtime` and other historical/work/audit branches as reference-only unless the current mainline checklist is deliberately revised first. Never switch to, merge wholesale from, or write implementation to a branch that the current checklist does not authorize. If branch and checklist disagree, stop; reconcile the checklist and branch policy before code changes.
- Prepare production code, regression sources, third-category index entry, quick-start state, CI summary and affected audits together. Keep validation-result writes to `docs/project-completion-checklist.md` gated by the user's explicit authorization for that specific write; other synchronized project records may be updated as needed. Land one atomic fast-forward commit on `main` (Git tree/commit update, not sequential per-file Contents commits). Use `[skip ci]` for ordinary source/documentation synchronization when no validation run is intended. If the user has explicitly authorized the first-layer validation and this push is the required real-code fallback trigger, omit `[skip ci]` / `[ci skip]` as required by the first-layer startup procedure; never use a no-skip commit for documentation-only or artificial changes.
- Move `refs/heads/main` only with the previously observed expected SHA. Afterward, re-fetch `main` and every changed required-reading file; verify the new HEAD, latest record number, pinned upstream SHA and branch declarations all agree before continuing. If the lease fails or any pointer differs, stop and re-read; never force-reset or silently reconcile.
- This branch guard does not authorize CI, workflow edits, APK builds, server access, or changes to the original APK/data.

## 第三类六项任务顺序（用户定义，权威）

用户明确规定了第三类内部的以下六项顺序；它覆盖任何把 UI 重建或纵向切片集成提前的旧建议。每一项都应以固定上游版本的契约、夹具、回归测试和证据闭环后再推进；不能仅凭源码存在或编译通过就宣称完成。

1. Official upstream models and lossless serialization: reproduce pinned upstream data models, defaults, nullable/unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data.
2. Full AnalyzeRule / AnalyzeUrl execution: implement upstream rule dispatch and semantics, selector engines, collection/scalar behavior, variables, URL construction/options, scripts and rule replacement.
3. Rhino extension APIs, BaseSource and JS lifecycle: complete Java helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested scopes, source isolation, lifecycle, cancellation and bounded execution.
4. Unified search, detail, TOC and chapter-content execution chain: connect the same source/runtime/request context through search -> detail -> TOC -> content, including pagination and stage-specific errors.
5. Batch chapter content, cache tokens and persistence: implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage.
6. Legado runtime host integration and end-to-end engine acceptance only. This closes the engine-to-host contract; it does not include first-category Badcat UI reconstruction or second-category native reader/pagination work.

不得为图方便调换这六项顺序。六项全部属于第三类任务顺序，不是独立的大类或另一套全项目阶段体系。第六项只验收 Legado 引擎在 Android 宿主中的接入和端到端数据链，不包含第一类 UI 重建，也不包含第二类原生阅读器分页。 Existing CI authorization boundaries remain unchanged: do not start/cancel CI, modify workflows, build APKs, or enter the separate second-layer eight-category acceptance without explicit authorization.


## First-layer validation startup procedure (mandatory)

- The first-layer workflow is `.github/workflows/legado-stage1-tests.yml` (workflow ID 448736911). Its supported triggers are `workflow_dispatch` and a **push to `main`** that changes at least one path listed under that workflow's `on.push.paths` filter.
- When a direct workflow-dispatch action is available, prefer dispatching this workflow on the reviewed current `main` HEAD. Otherwise use the proven historical fallback: make one real, necessary code or regression-test change in a path matched by the first-layer workflow, include the required synchronized documentation in the same atomic mainline commit, and push `main` once. The commit message must not contain `[skip ci]` or `[ci skip]` when this push is intended to start validation.
- Never create an empty commit, dummy file, unrelated edit, or artificial test solely to trigger CI. If no genuine change is needed and no dispatch action is available, report the exact blocker; do not claim a run started. A documentation-only commit does not satisfy the workflow path filter.
- Confirm startup by querying workflow runs for the exact pushed commit SHA with event `push`, then verify the run's workflow ID/path is 448736911 / `.github/workflows/legado-stage1-tests.yml`. Track its jobs, conclusion and uploaded evidence. A historical run or a run for another SHA is not evidence for the current source.
- Keep the first layer limited to `:integration-contract:test`, pinned Rhino artifact/source integrity checks and `:app:testDebugUnitTest`. Never trigger the separate second-layer workflow as part of this procedure. Do not modify workflow definitions, access servers, build APKs, or touch the original APK/data to obtain a run.

- **用户确认的两层验证边界（2026-12-22）：** 第三类六项作为一个整体完成源码审查与修复后，只执行一次第一层验证。第一层仅包括 implemented-function/contract tests、固定版本 Rhino dependency verification、restricted Rhino host tests 和第三类 app unit tests（`:integration-contract:test`、Rhino artifact/source 校验、`:app:testDebugUnitTest`）。Room KSP/schema export、API 35 Room instrumentation 及其他额外验收全部归第二层，不得作为第一层阻塞条件。第一层与第二层必须使用分离的工作流；第二层不得随第一层自动启动。

## 五大类边界与第三类六项顺序的强制消歧（优先级高于聊天上下文）

- 用户说“第三类第三阶段”“第三类第 3 项”或“按第三类六项顺序的第三阶段”时，唯一含义是上方六项顺序中的**第 3 项：Rhino 扩展 API、BaseSource 与 JS 生命周期**。不得解释为分页迁移，不得因为最近聊天曾讨论阅读器/分页、索引中出现“第三阶段”字样或存在 1637+ 历史记录而改道。
- 第三类六项顺序的编号是任务主序号：1 官方模型/无损序列化；2 AnalyzeRule/AnalyzeUrl；3 Rhino 扩展 API/BaseSource/JS 生命周期；4 搜索-详情-目录-正文统一执行链；5 批量正文/缓存 token/持久化；6 坏坏猫 UI 集成与完整验收。
- 原生分页/Canvas 阅读器/阅读器排版是**第二类任务**，不是第三类内部的独立工作流，也不是第三类第 3 项。用户明确说“原生分页/阅读器分页”时，归入第二类并查阅 `02-READER-INDEX.md`。
- 不得用“当前聊天上下文”“最近一次碰过的代码”“索引里最新的分页记录”推断用户的“第三类第三阶段”指分页。必须先映射到第三类六项顺序，再核对前置项状态、当前任务记录和固定上游。
- 六项严格按顺序推进。若前置项未闭合，继续补齐前置项的未完成内容；不得以第三项的名称为由跳过第一、二项，也不得把分页迁移的工作量算作第三项完成。
- 第三类索引不得继续登记第二类阅读器记录；已识别的历史分页/阅读器记录已按原编号迁入 `02-READER-INDEX.md`。不得把第二类记录计入第三类六项完成状态。

## Compatibility workstreams (third-category runtime only)
Track these as separate workstreams and verify each with fixtures and tests:
1. Rhino/Legado JavaScript: `java.*` helpers, `java.ajax`, URL scripts, per-card scripts, `jsLib` and `mainJs`, source isolation and execution limits.
2. Rule engine: CSS, XPath, JSONPath, regex, selector collection-vs-scalar semantics, combined selectors, variables and replacement rules.
3. HTTP and URL: URI/fragment handling, encoding helpers, redirects, headers, cookies, TLS diagnostics, status codes, retries and timeouts.
4. Search and discovery: GET/POST search, bookList extraction, field rules and pagination.
5. Book detail: metadata extraction, detail scripts and TOC URL resolution.
6. Table of contents: multi-page TOCs, chapter URL resolution, ordering, deduplication and incremental updates.
7. Chapter content: body extraction, content scripts, next/previous navigation, decoding and replacement.
8. Import and diagnostics: source import/export compatibility, stage-specific actionable errors and reusable regression fixtures.
9. Android integration: end-to-end search -> detail -> TOC -> chapter content while preserving the existing UI.

Do not mark a workstream complete based only on compilation. Require focused tests and, where possible, an end-to-end fixture. Keep upstream site failures (403/404/429/5xx, TLS validation, timeouts) separate from engine compatibility defects.
## User-directed upstream parity rule
- For Legado compatibility work, the user explicitly requires behavior to match the pinned upstream commit `330e606c4d57e08adc056ff8ab7a4132c784da9` even where upstream behavior is less restrictive or has weaker security/isolation. Do not silently substitute local hardening, source isolation, or safer defaults for upstream semantics. Implement the pinned upstream behavior, add focused regression coverage, and document the concrete security/privacy trade-off plainly. This applies to redirects, cookies, proxy behavior, TLS and request handling. It does not authorize changing unrelated project safety controls or the CI/APK/server authorization boundary.


## Historical Task reconciliation and precedence
- Current `main` source, tests, architecture, and the pinned upstream contract are authoritative for current behavior. Historical Task descriptions, branches, commits, and old plans are evidence/reference only; they do not override current implementation.
- For every useful historical Task item, classify it as: **already covered by current main** (record as covered; no duplicate implementation), **partially covered** (retain only the precise missing edge), **not covered and still relevant** (keep as a candidate task), or **obsolete/conflicting/not required** (do not carry forward).
- If current main covers or supersedes an old Task requirement, current main wins. Do not preserve an older implementation merely for parity with that Task, do not create a second path, and do not describe covered behavior as missing.
- Historical implementation details are not automatically requirements. Promote a candidate gap into implementation only after checking current code/tests, fixed upstream semantics, current architecture, and the user's stated product goal. Keep useful rationale and regression cases, not stale implementation mechanics.
- Report the result as a delta: what is already covered, what is partially covered, what is truly missing, and what is intentionally dropped. Avoid duplicating large historical Task inventories in active checklists.

## User-directed single-mainline integration rule
- Task 4.27.484 (chapter-cache owner/lifecycle fencing) and Third-category 0973+ (AnalyzeRule SourceRule execution) are one coordinated Legado-core completion workstream on `main`; do not alternate between competing implementations, branches, or execution entry points.
- Keep one authoritative implementation on `main`. The historical `integration/legado-upstream-runtime` branch is not a development base and must not be merged wholesale: it has materially diverged from `main`. Port only individually reviewed changes that are still required, reconciling them with current `main` source and tests.
- Task 4.27.484's historical source commit `e66a5414be44ba2020421e438d55af721caee651` is reference material, not a mandatory patch list or accepted completion; its recorded Android debug CI failed in the app unit-suite step, and later focused validation was not evidenced. Compare each useful behavior against current `main`: if current code already covers it, keep current `main` as authoritative and record it as covered (do not reimplement or preserve the old variant); retain only genuinely missing, still-relevant behavior as a candidate gap; discard obsolete, conflicting, duplicated, or unsupported historical details. Never downgrade current behavior to match an older Task implementation.
- Preserve the authoritative third-category six-item order and the user's latest explicit task selection. The latest explicit selection is third-category item 6 (Legado Android host integration and end-to-end engine acceptance), following the user's explicit 2026-12-22 instruction to continue item 6; continue item 6 even though earlier-item regression evidence remains unverified, and do not revert solely because validation is absent. Keep earlier validation states honestly marked unverified, and reopen an earlier item only when a current-main source audit finds a concrete missing implementation dependency or the user explicitly reopens it. Continue reconciling Task 4.27.484's genuinely missing cache-token/persistence requirements into this single mainline; do not duplicate behavior already covered. This is sequencing within one workstream, not a switch to a second approach.
- One public rule-execution entry point and one lifecycle invalidation coordinator are the target architecture. Runtime-type adapters may preserve pinned upstream NativeObject/LinkedTreeMap shortcut semantics, but must not create competing rule pipelines or duplicate parser/cache/error-handling logic.
- Do not claim the two tasks are merged or accepted until the current `main` contains the reconciled implementation and the required focused tests and authorized validation have passed.

## 工具调用次数的节省与执行安排（必读）

为减少一次工具执行中因调用次数达到上限而中断的风险，执行仓库任务时必须：

1. **先规划调用顺序**：阅读必读清单、任务记录和相关源码时，先确定本轮所需文件与信息，避免查完又重复查、反复探测相同接口。
2. **减少重复读取**：同一文件在内容未变化时复用本轮已读取结果；需要复核时只读取相关范围，必要时再读取完整文件。
3. **合并独立读取**：多个互不依赖的文件读取可在一次工具编排中并行完成；先收集完必要信息，再进入修改，不要读取一份就零散调用一次工具。
4. **批量完成相关写入**：多个文件的同步修改应尽量集中准备，并通过一个原子 Git tree/commit 更新完成，避免逐文件提交和重复更新分支。
5. **把关键核对留出调用空间**：写入前确认 main 基线 SHA；提交后重新读取 main、提交和变更文件，核实实际结果。不得为了节省调用次数而省略必读清单、基线检查、必要审查或提交后复核。
6. **遇到工具上限如实收尾**：若工具执行中断，先在可用范围内核实已完成步骤与 main 是否变化；明确报告停止位置和未完成事项，不得把计划或部分操作说成成功，也不得猜测上限数值或重置时间。

上述安排只用于提高工具调用效率，不改变代码操作、验证、构建、APK、CI、workflow、服务器及原始 APK/数据操作的既有授权边界。
# Project working instructions

> **【任务分类与顺序澄清｜防止任务跑偏】** 项目始终按用户定义的五大类分类。本文列出的六项是**第三类（Legado 运行时）的六项既定任务顺序**，不是独立于五大类之外的“Legado 核心六阶段”，也不是另一套全项目阶段体系；不得把六项顺序误说成新的分类。第三类具体工作以这六项顺序、`03-LEGADO-RUNTIME-INDEX.md` 的第三类专属记录及当前任务指令共同确定。旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前数字任务记录号**。不得因看到这些词就切换到旧门禁或要求先取得旧架构 GO/NO-GO。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

These instructions are persistent requirements for all future work on this repository. Read this file before making changes.

## <span style="color:red">【醒目必读｜第一层自动验证，不要让用户手动操作】</span>

**默认自动路径：真实代码/回归测试改动 → 一次性原子提交并推送 main（命中 workflow 的 push.paths，提交信息不含 [skip ci]/[ci skip]）→ GitHub Actions 自动启动第一层验证 → 按该提交 SHA 自动查询并跟踪结果。** 用户已经明确授权本轮验证时，按此路径直接执行，不再要求用户手动点击 Actions、重复发送“开始验证”或再次授权同一轮验证。

- 唯一第一层工作流：`.github/workflows/legado-stage1-tests.yml`（ID `448736911`）；当前 mainline workflow 的 push filter 是自动触发入口。优先使用可用的 workflow_dispatch；若没有 dispatch 写入能力，必须使用上述**真实且必要的代码/回归测试改动**作为自动 push 触发，不得把“没有 dispatch 工具”直接当成最终阻塞。
- 提交前必须先读本文件、quick-start、对应类别索引、当前任务记录及固定上游；完成代码审查后，将必要代码/测试与同步文档放进**同一个原子 main 提交**。不要分文件连续提交。
- 只有真实改动命中 `on.push.paths` 才会启动。文档单独修改、空提交、dummy 文件、无关改动都不会触发；严禁为触发 CI 人为制造改动。若当前没有真实必要代码/测试变更，且没有可用 dispatch，才报告客观阻塞，不得伪造运行。
- 推送后立即按**精确提交 SHA + event=push**查询 Actions，核对 workflow ID/path；再持续跟踪 jobs、结论和报告 artifact。旧 SHA 的 run 不能代替当前 SHA。
- 第一层运行的 App JVM 测试可能覆盖第二类阅读器测试；用户明确授权本轮包含第二类测试时，按授权范围执行现有第一层工作流，不要把第二类测试误记为第三类实现成果。第一层与第二层八大类完整验收仍然分开，不能顺带启动第二层。
- 不得取消运行、不得重复触发；若发现额外 run，先查明触发来源并记录，不要自动取消。

## Fast-start / bounded reading (mandatory)
- At the start of every task, read this file and `docs/LEGADO-CORE-QUICK-START.md`.
- Read `docs/project-completion-checklist.md` only at its quick status summary and latest dated update; do not load the full historical document by default.
- Read `docs/PROJECT-TASK-CATEGORIES.md` for authoritative five-category boundaries; read `02-READER-INDEX.md` for second-category reader work; read `03-LEGADO-RUNTIME-INDEX.md` for third-category Legado runtime work and `03-LEGADO-CI-SUMMARY.md` for its concise purpose/current status. Do not open old per-CI ledgers; they have been removed from the working tree. Use Git history or native Actions records only when a specific historical fact is necessary.
- For Legado nested AJAX/PoC-3 work, consult only the relevant sections (§21.4–§24) of `docs/audits/legado-runtime-poc3-service-contract-map.md` before touching related code.
- For Phase 2 compatibility audits, read `docs/audits/legado-core-exclusions.md` and reopen an excluded area only when its recorded reopen condition is met; keep new exclusions in that index rather than duplicating audits.
- Record each Phase 2 area excluded after upstream comparison in that index with the pinned scope, current implementation, evidence/tests, validation status, and reopen condition; do not repeat an exclusion audit without a recorded reopen trigger.
- The quick-start document is the compact current-state source; after a task, update it and the full checklist's dated log. Keep only concise third-category scope/purpose/status in `03-LEGADO-CI-SUMMARY.md`; do not recreate verbose per-CI ledgers or duplicate run logs.

## 五大类唯一归属规则

- 项目分类权威定义见 `docs/PROJECT-TASK-CATEGORIES.md`；任何阶段清单、索引、架构图均不得覆盖该定义。
- 第一类：Badcat UI 的非阅读器页面外观、导航和交互。
- 第二类：原生阅读器、分页、Canvas、章节排版、阅读器图片/字体/高亮及阅读状态。
- 第三类：Legado 运行时与书源/规则/请求/章节数据获取及引擎持久化。
- 第四类：AdBlock / AdMark。
- 第五类：PPRule（小说、漫画、视频）。
- 第三类第 4 项中的分页是多页搜索/目录/正文数据抓取；第二类分页是正文屏幕分页。严禁混淆。

## User requirements
- Second-category native pagination renderer implementation: a measured-page Canvas host must consume the immutable chapter/page model directly; it must be connected through a request-fenced live Activity pipeline before replacing the existing WebView. Keep WebView fallback until the native chapter is complete and all UI/progress/bookmark/read-aloud/image/link behaviors are wired.
- **旧阅读器退役顺序（用户明确要求）：** 必须先把旧 WebView renderer 实际承担的所有正文、CSS/HTML、资源、交互、阅读状态、DOM 位置/书签/朗读和兼容用途迁移到新 Canvas/统一原生管线；同时处理实验段落 RecyclerView 与 WebView 净化跨类依赖。先将 WebView 降为按需 fallback，再以真实书源/章节 fixture、API 28/35、完整阅读状态与交互回归证明功能等价；只有所有退役门槛通过后才可删除 WebView 及仅供旧 renderer 使用的代码。审计记录见 `docs/task-registers/02-READER-418.md`。不得因 Canvas 已成为主 renderer 就提前删除 fallback。
## 第二类必读路线｜先迁移旧阅读器，再建设多阅读器平台，最后做界面

这是用户明确指定的第二类长期主路线，优先级高于任何先搭空壳架构、先做新阅读器 UI 或先删除旧实现的建议。每次第二类任务开始前必须先读本节，并以 `02-READER-INDEX.md` 与当前专属任务记录追踪执行。

### 总目标
把当前旧 Badcat 阅读器实际承担的能力完整迁移到新的 Canvas/统一原生阅读器管线，使新实现真正接替旧实现；随后建立可扩展的多阅读器平台，让不同阅读器外观、布局、操作和功能能够独立组合与定制；最终再开发各阅读器的界面和交互。番茄、起点仅是风格示例，不构成数量或类型上限。

### 严格执行顺序

1. **第一步：先完成旧 Badcat 阅读器迁移。**
   - 以旧 Badcat 阅读器的真实行为、代码调用链、APK/界面证据和固定上游 Legado 契约为迁移基准，不凭类名或文档宣称功能已接管。
   - 逐项迁移旧实现承担的正文与章节显示、分页/滚动、CSS/HTML/净化、图片/字体/SVG/其它资源、链接/按钮/评论等交互、无障碍、阅读进度与位置、书签及 DOM 锚点兼容、朗读控制/跟随/高亮、选择/手势/翻页动画、阅读设置和生命周期行为。
   - 追踪旧 WebView、Canvas、Activity、阅读状态存储、净化脚本和资源加载之间的真实调用链；发现缺口必须继续追到根因和上游语义，能修复的直接补齐代码与回归，不把问题清单当作完成成果。
   - 保留必要的 WebView 按需 fallback，直到所有旧功能已迁移或有明确、经过验证的原生替代；用真实书源/章节 fixture、完整状态与交互回归及 API 28/35 等适用验证证明等价。未达到等价门槛前不得删除 WebView fallback、旧兼容代码或旧数据迁移路径。
   - 本阶段只聚焦迁移和功能等价，不提前建设多阅读器空壳，不先做番茄/起点等新外观，也不以重做 UI 代替功能迁移。

2. **第二步：旧阅读器迁移闭环后，再建设多阅读器平台地基。**
   - 第一款正式阅读器模块必须是迁移完成的原版 Badcat 阅读器；公共引擎/数据能力与阅读器表现层分离，避免把 Badcat 专属逻辑写死在公共层。
   - 建立统一章节/正文/资源/分页/阅读位置/进度/书签/朗读/缓存等公共能力，以及稳定的 Reader API、适配器和扩展点；各阅读器模块可独立定义页面结构、布局、工具栏、菜单、手势、翻页方式/动画、主题和交互策略。
   - 支持持续增加任意数量的阅读器方案，而非只为番茄或起点做双选；支持从零创建自定义阅读器、复制现有阅读器后修改、组合可复用模块，并对每个方案独立保存、切换、版本升级和回滚。
   - 规划阅读器模块的 manifest、版本、依赖、冲突检测、迁移与回滚；支持方案导入/导出/分享。配置包优先采用受约束的声明式描述和安全扩展 API，不因定制能力而默认执行任意不可信代码。
   - 公共能力不得抹平阅读器差异；模块缺少能力时应明确声明并安全降级。第三方专有账号/服务不得在没有授权接口时声称可完整复制。

3. **第三步：平台地基稳定后，才开始各阅读器 UI/交互实现。**
   - 先把原版 Badcat 作为第一个模块接入并保持原有视觉与操作体验，再逐个开发其它官方/自定义阅读器方案。
   - 每个方案的布局、页面、按钮、菜单、手势、翻页动画、主题与功能均由其自身模块定义；允许用户随时调整布局和 UI，不要求修改公共阅读内核。
   - UI 工作不得倒置前两步顺序，也不得以某个示例风格限制未来阅读器的数量和定制范围。

### 阶段退出条件与禁止事项
- 迁移阶段未完成前，不得宣称新阅读器已完全替代旧阅读器，不得删除旧 renderer/WebView fallback。
- 平台地基阶段未完成前，不得把单一阅读器的专属 UI 直接固化为公共架构。
- 不得跳过旧功能盘点、真实调用链、回归覆盖和兼容数据处理；不得只新增接口/空类/架构文档就称为迁移或平台完成。
- 每个阶段均须有可追溯的任务记录、代码与回归证据；验证、构建、APK、CI 和完整验收仍遵守各自独立授权边界。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；唯一开发主线为 `main`。不访问服务器，不修改原始 APK/原始数据。

---
- Work directly from the repository and source URLs the user provides. Inspect source data and code yourself; do not ask the user to download or upload files that can be fetched from the supplied URL.
- **代码操作统一授权（用户明确授权，持久规则）：** 用户已统一授权本仓库全部代码相关操作，包括读取/检索源码与上游、差异分析、创建/修改/删除/重构代码及回归测试、同步必要的项目文档，以及按单主线规则在 `main` 上提交和推送；后续不得对这些代码操作逐项重复索取授权。该授权不自动扩大到验证/构建/打包 APK、启动或取消 CI、修改工作流、服务器访问、原始 APK/原始数据操作或第二层八大类完整验收；这些仍按各自既有边界执行。任何验证结果若要写入本总必读清单，必须先取得用户对该次清单写入的明确授权；未获授权时可在任务回复和允许更新的任务状态文档中如实记录，但不得改写本文件的验证记录。用户可随时收窄或撤销授权，以最新明确指令为准。
- Prioritize fixing reported defects with code changes and regression tests. Do not stop at explanations or merely list likely causes.
- **发现缺口/阻塞必须追到闭环（用户明确要求，强制执行）：** 后续工作中一旦发现缺口、失败或阻塞，必须继续追踪到实际源码、调用链、数据/状态流和对应上游契约；能在当前授权范围内修复的，直接完成最小完整修复并补回归测试、同步必要文档，再做针对性复查。不得把“发现问题”“列出待办”“说明原因”当作阶段成果或提前汇报；不得把可修问题留给用户催促或下一轮。若确有客观阻塞、缺少必要权限/外部条件或超出授权边界，先穷尽当前可执行的排查与替代路径，明确具体阻塞证据、已完成的闭环工作和唯一所需条件；不得越权执行 CI、构建/APK、工作流或服务器操作。只有完成当前可修范围并复核后，才汇报结果与仍无法消除的客观阻塞。
- 第三类六项顺序是默认推进顺序；用户明确授权跨项修复时，不得仅因某个兼容性缺陷属于后续项就延后处理。 Fix the smallest complete cross-stage dependency using the pinned upstream contract and regression tests; document the phase boundary crossed and keep phase-completion claims separate. Existing CI/workflow/APK authorization limits remain unchanged.
- Preserve the existing app UI and visual design unless the user explicitly requests UI changes.
- Do not repeatedly ask for project background or information already present in issues, commits, chats, or repository files.
- Be concise and action-oriented in user updates.
- Never claim a fix, test, build, source, or APK is successful unless it has actually been verified. Clearly separate app-side defects from upstream website/network failures (403/404/429/5xx, TLS, timeouts).
- After each meaningful change, run the narrowest relevant tests, then the full available test/build workflow when practical. Inspect CI results and artifacts before sharing them.
- Keep source compatibility broad: implement Legado-compatible JavaScript bridge APIs and rule semantics with regression tests; do not patch one source with brittle special cases when a shared compatibility fix is appropriate.
- Treat search, book detail, TOC extraction, chapter opening, and chapter content as one end-to-end reading flow. Verify each stage independently.
- Keep this file updated when the user gives new durable project requirements.
- Do not retain cancelled historical CI runs in any required-reading checklist or concise CI summary. Keep only important CI evidence that affects current decisions (meaningful pass/fail results, unresolved failures, or an active run); consult raw Actions history only when a specific cancelled run must be investigated.

## Single-mainline and checklist synchronization guard (mandatory)

- The current required-reading baseline declares `main` as the only development branch. Resolve the live `refs/heads/main` HEAD at task start and again immediately before writing. All work must be based on that exact SHA.
- Treat `integration/legado-upstream-runtime` and other historical/work/audit branches as reference-only unless the current mainline checklist is deliberately revised first. Never switch to, merge wholesale from, or write implementation to a branch that the current checklist does not authorize. If branch and checklist disagree, stop; reconcile the checklist and branch policy before code changes.
- Prepare production code, regression sources, third-category index entry, quick-start state, CI summary and affected audits together. Keep validation-result writes to `docs/project-completion-checklist.md` gated by the user's explicit authorization for that specific write; other synchronized project records may be updated as needed. Land one atomic fast-forward commit on `main` (Git tree/commit update, not sequential per-file Contents commits). Use `[skip ci]` for ordinary source/documentation synchronization when no validation run is intended. If the user has explicitly authorized the first-layer validation and this push is the required real-code fallback trigger, omit `[skip ci]` / `[ci skip]` as required by the first-layer startup procedure; never use a no-skip commit for documentation-only or artificial changes.
- Move `refs/heads/main` only with the previously observed expected SHA. Afterward, re-fetch `main` and every changed required-reading file; verify the new HEAD, latest record number, pinned upstream SHA and branch declarations all agree before continuing. If the lease fails or any pointer differs, stop and re-read; never force-reset or silently reconcile.
- This branch guard does not authorize CI, workflow edits, APK builds, server access, or changes to the original APK/data.

## 第三类六项任务顺序（用户定义，权威）

用户明确规定了第三类内部的以下六项顺序；它覆盖任何把 UI 重建或纵向切片集成提前的旧建议。每一项都应以固定上游版本的契约、夹具、回归测试和证据闭环后再推进；不能仅凭源码存在或编译通过就宣称完成。

1. Official upstream models and lossless serialization: reproduce pinned upstream data models, defaults, nullable/unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data.
2. Full AnalyzeRule / AnalyzeUrl execution: implement upstream rule dispatch and semantics, selector engines, collection/scalar behavior, variables, URL construction/options, scripts and rule replacement.
3. Rhino extension APIs, BaseSource and JS lifecycle: complete Java helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested scopes, source isolation, lifecycle, cancellation and bounded execution.
4. Unified search, detail, TOC and chapter-content execution chain: connect the same source/runtime/request context through search -> detail -> TOC -> content, including pagination and stage-specific errors.
5. Batch chapter content, cache tokens and persistence: implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage.
6. Legado runtime host integration and end-to-end engine acceptance only. This closes the engine-to-host contract; it does not include first-category Badcat UI reconstruction or second-category native reader/pagination work.

不得为图方便调换这六项顺序。六项全部属于第三类任务顺序，不是独立的大类或另一套全项目阶段体系。第六项只验收 Legado 引擎在 Android 宿主中的接入和端到端数据链，不包含第一类 UI 重建，也不包含第二类原生阅读器分页。 Existing CI authorization boundaries remain unchanged: do not start/cancel CI, modify workflows, build APKs, or enter the separate second-layer eight-category acceptance without explicit authorization.


## First-layer validation startup procedure (mandatory)

- The first-layer workflow is `.github/workflows/legado-stage1-tests.yml` (workflow ID 448736911). Its supported triggers are `workflow_dispatch` and a **push to `main`** that changes at least one path listed under that workflow's `on.push.paths` filter.
- When a direct workflow-dispatch action is available, prefer dispatching this workflow on the reviewed current `main` HEAD. Otherwise use the proven historical fallback: make one real, necessary code or regression-test change in a path matched by the first-layer workflow, include the required synchronized documentation in the same atomic mainline commit, and push `main` once. The commit message must not contain `[skip ci]` or `[ci skip]` when this push is intended to start validation.
- Never create an empty commit, dummy file, unrelated edit, or artificial test solely to trigger CI. If no genuine change is needed and no dispatch action is available, report the exact blocker; do not claim a run started. A documentation-only commit does not satisfy the workflow path filter.
- Confirm startup by querying workflow runs for the exact pushed commit SHA with event `push`, then verify the run's workflow ID/path is 448736911 / `.github/workflows/legado-stage1-tests.yml`. Track its jobs, conclusion and uploaded evidence. A historical run or a run for another SHA is not evidence for the current source.
- Keep the first layer limited to `:integration-contract:test`, pinned Rhino artifact/source integrity checks and `:app:testDebugUnitTest`. Never trigger the separate second-layer workflow as part of this procedure. Do not modify workflow definitions, access servers, build APKs, or touch the original APK/data to obtain a run.

- **用户确认的两层验证边界（2026-12-22）：** 第三类六项作为一个整体完成源码审查与修复后，只执行一次第一层验证。第一层仅包括 implemented-function/contract tests、固定版本 Rhino dependency verification、restricted Rhino host tests 和第三类 app unit tests（`:integration-contract:test`、Rhino artifact/source 校验、`:app:testDebugUnitTest`）。Room KSP/schema export、API 35 Room instrumentation 及其他额外验收全部归第二层，不得作为第一层阻塞条件。第一层与第二层必须使用分离的工作流；第二层不得随第一层自动启动。

## 五大类边界与第三类六项顺序的强制消歧（优先级高于聊天上下文）

- 用户说“第三类第三阶段”“第三类第 3 项”或“按第三类六项顺序的第三阶段”时，唯一含义是上方六项顺序中的**第 3 项：Rhino 扩展 API、BaseSource 与 JS 生命周期**。不得解释为分页迁移，不得因为最近聊天曾讨论阅读器/分页、索引中出现“第三阶段”字样或存在 1637+ 历史记录而改道。
- 第三类六项顺序的编号是任务主序号：1 官方模型/无损序列化；2 AnalyzeRule/AnalyzeUrl；3 Rhino 扩展 API/BaseSource/JS 生命周期；4 搜索-详情-目录-正文统一执行链；5 批量正文/缓存 token/持久化；6 坏坏猫 UI 集成与完整验收。
- 原生分页/Canvas 阅读器/阅读器排版是**第二类任务**，不是第三类内部的独立工作流，也不是第三类第 3 项。用户明确说“原生分页/阅读器分页”时，归入第二类并查阅 `02-READER-INDEX.md`。
- 不得用“当前聊天上下文”“最近一次碰过的代码”“索引里最新的分页记录”推断用户的“第三类第三阶段”指分页。必须先映射到第三类六项顺序，再核对前置项状态、当前任务记录和固定上游。
- 六项严格按顺序推进。若前置项未闭合，继续补齐前置项的未完成内容；不得以第三项的名称为由跳过第一、二项，也不得把分页迁移的工作量算作第三项完成。
- 第三类索引不得继续登记第二类阅读器记录；已识别的历史分页/阅读器记录已按原编号迁入 `02-READER-INDEX.md`。不得把第二类记录计入第三类六项完成状态。

## Compatibility workstreams (third-category runtime only)
Track these as separate workstreams and verify each with fixtures and tests:
1. Rhino/Legado JavaScript: `java.*` helpers, `java.ajax`, URL scripts, per-card scripts, `jsLib` and `mainJs`, source isolation and execution limits.
2. Rule engine: CSS, XPath, JSONPath, regex, selector collection-vs-scalar semantics, combined selectors, variables and replacement rules.
3. HTTP and URL: URI/fragment handling, encoding helpers, redirects, headers, cookies, TLS diagnostics, status codes, retries and timeouts.
4. Search and discovery: GET/POST search, bookList extraction, field rules and pagination.
5. Book detail: metadata extraction, detail scripts and TOC URL resolution.
6. Table of contents: multi-page TOCs, chapter URL resolution, ordering, deduplication and incremental updates.
7. Chapter content: body extraction, content scripts, next/previous navigation, decoding and replacement.
8. Import and diagnostics: source import/export compatibility, stage-specific actionable errors and reusable regression fixtures.
9. Android integration: end-to-end search -> detail -> TOC -> chapter content while preserving the existing UI.

Do not mark a workstream complete based only on compilation. Require focused tests and, where possible, an end-to-end fixture. Keep upstream site failures (403/404/429/5xx, TLS validation, timeouts) separate from engine compatibility defects.
## User-directed upstream parity rule
- For Legado compatibility work, the user explicitly requires behavior to match the pinned upstream commit `330e606c4d57e08adc056ff8ab7a4132c784da9` even where upstream behavior is less restrictive or has weaker security/isolation. Do not silently substitute local hardening, source isolation, or safer defaults for upstream semantics. Implement the pinned upstream behavior, add focused regression coverage, and document the concrete security/privacy trade-off plainly. This applies to redirects, cookies, proxy behavior, TLS and request handling. It does not authorize changing unrelated project safety controls or the CI/APK/server authorization boundary.


## Historical Task reconciliation and precedence
- Current `main` source, tests, architecture, and the pinned upstream contract are authoritative for current behavior. Historical Task descriptions, branches, commits, and old plans are evidence/reference only; they do not override current implementation.
- For every useful historical Task item, classify it as: **already covered by current main** (record as covered; no duplicate implementation), **partially covered** (retain only the precise missing edge), **not covered and still relevant** (keep as a candidate task), or **obsolete/conflicting/not required** (do not carry forward).
- If current main covers or supersedes an old Task requirement, current main wins. Do not preserve an older implementation merely for parity with that Task, do not create a second path, and do not describe covered behavior as missing.
- Historical implementation details are not automatically requirements. Promote a candidate gap into implementation only after checking current code/tests, fixed upstream semantics, current architecture, and the user's stated product goal. Keep useful rationale and regression cases, not stale implementation mechanics.
- Report the result as a delta: what is already covered, what is partially covered, what is truly missing, and what is intentionally dropped. Avoid duplicating large historical Task inventories in active checklists.

## User-directed single-mainline integration rule
- Task 4.27.484 (chapter-cache owner/lifecycle fencing) and Third-category 0973+ (AnalyzeRule SourceRule execution) are one coordinated Legado-core completion workstream on `main`; do not alternate between competing implementations, branches, or execution entry points.
- Keep one authoritative implementation on `main`. The historical `integration/legado-upstream-runtime` branch is not a development base and must not be merged wholesale: it has materially diverged from `main`. Port only individually reviewed changes that are still required, reconciling them with current `main` source and tests.
- Task 4.27.484's historical source commit `e66a5414be44ba2020421e438d55af721caee651` is reference material, not a mandatory patch list or accepted completion; its recorded Android debug CI failed in the app unit-suite step, and later focused validation was not evidenced. Compare each useful behavior against current `main`: if current code already covers it, keep current `main` as authoritative and record it as covered (do not reimplement or preserve the old variant); retain only genuinely missing, still-relevant behavior as a candidate gap; discard obsolete, conflicting, duplicated, or unsupported historical details. Never downgrade current behavior to match an older Task implementation.
- Preserve the authoritative third-category six-item order and the user's latest explicit task selection. The latest explicit selection is third-category item 6 (Legado Android host integration and end-to-end engine acceptance), following the user's explicit 2026-12-22 instruction to continue item 6; continue item 6 even though earlier-item regression evidence remains unverified, and do not revert solely because validation is absent. Keep earlier validation states honestly marked unverified, and reopen an earlier item only when a current-main source audit finds a concrete missing implementation dependency or the user explicitly reopens it. Continue reconciling Task 4.27.484's genuinely missing cache-token/persistence requirements into this single mainline; do not duplicate behavior already covered. This is sequencing within one workstream, not a switch to a second approach.
- One public rule-execution entry point and one lifecycle invalidation coordinator are the target architecture. Runtime-type adapters may preserve pinned upstream NativeObject/LinkedTreeMap shortcut semantics, but must not create competing rule pipelines or duplicate parser/cache/error-handling logic.
- Do not claim the two tasks are merged or accepted until the current `main` contains the reconciled implementation and the required focused tests and authorized validation have passed.

## ChatGPT 工具执行限制与 GitHub 限制的区分（必读）

- 遇到 `Code Mode exceeded the maximum number of tool calls`，应准确表述为：**当前 ChatGPT Code Mode 工具执行环境达到本次执行允许的工具调用次数上限**。这不等于 GitHub API rate limit、GitHub 账号额度、GitHub Actions 分钟数耗尽、仓库权限不足，也不能据此推断这些 GitHub 限制已触发。
- 不得编造或猜测该上限的具体数值、重置时间/窗口或账号剩余额度；除非工具明确返回可核实的数据，否则说明当前无法读取准确数值及重置规则。
- 必须区分：① Code Mode 单次执行/工具编排的调用次数限制；② ChatGPT 产品或模型的使用额度/速率限制；③ GitHub API 请求速率、权限与 Actions 使用额度。只有对应平台的明确错误或可核实状态，才可判定哪一种限制触发。
- Code Mode 调用上限触发后，脚本可能在中途停止。必须核实每一步的实际结果：文件是否写入、blob/tree/commit 是否创建、main ref 是否移动；不得把计划执行或部分成功描述为完整提交。未核实前不得声称修改/提交成功。
- 应通过减少重复读取、批量读取和原子 Git tree/commit 更新来降低调用次数；但不得承诺批量操作不消耗调用次数，也不得为规避上限而跳过必读清单、基线核对、写入前检查或提交后复核。
- 如果触发上限，明确报告停止位置、已完成与未完成的操作、当前 main SHA 是否变化，以及是否有遗留的未引用 Git 对象；不把它归因于 GitHub 额度，不要求用户为此购买 GitHub 额度或更改 GitHub 设置。
- 本限制说明不扩大任何授权：代码读写与文档同步按既有统一授权；测试、验证、构建 APK、启动/取消 CI、修改 workflow、服务器及原始 APK/数据操作仍遵守各自独立授权边界。
