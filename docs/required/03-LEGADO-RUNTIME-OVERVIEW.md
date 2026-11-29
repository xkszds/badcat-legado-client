# 第三类总进度与 CI 分册索引：Legado Runtime

> **第三类唯一总入口。** 每次第三类任务必须先读 `docs/required/00-MASTER-WORKFLOW.md`，再读本文件；随后只读当前任务需要的 CI 分册或技术历史段。所有工作只在 `integration/legado-upstream-runtime`，禁止写入 main。
> 固定行为基准：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；许可证 GPL-3.0。

## 1. 第三类总目标与不可降低的要求

交付独立运行的坏坏猫增强客户端：坏坏猫始终是唯一产品外壳，保留原版搜索 UI、页面、导航、收藏/书架、净化、书签、阅读器、CSS/排版和交互；Legado 只提供完整书源运行能力，不搬入 Legado UI、书架产品流程或 Reader UI。

完整书源兼容必须以固定 SHA 为唯一行为基准，逐项覆盖并差分验证：

1. BookSource/Book/BookChapter/ReadConfig 等模型字段、默认值、null/missing、序列化和未知字段。
2. 全部书源规则类型及 AnalyzeRule、AnalyzeUrl、CSS、XPath、JSONPath、正则、替换、上下文和错误语义。
3. Rhino、全部书源相关 JsExtensions 声明/参数/返回值/overload、jsLib、Java/JS Bridge、SharedJsScope。
4. HTTP/GET/POST/HEAD、请求配置、响应对象、header/cookie、多值 header、重定向、超时、取消和错误传播。
5. Cookie、登录/loginUi/loginInfo、源变量、会话隔离、BaseSource 完整生命周期、WebView/浏览器/验证码等源脚本实际使用的回调。
6. 导入/导出、搜索/发现/分页、详情、目录/目录分页、正文/多页正文、批量正文、章节身份与 URL alias。
7. 章节缓存、SaveToken/Fence、CacheManager、缓存失效、数据持久化和重启恢复。
8. 多类型真实书源 E2E、脱敏录制回放、Android 集成、坏坏猫原 UI 回归、exact HEAD APK/报告/哈希和许可证验收。

**禁止：** selector-only、shadow DTO 冒充官方模型、同名简化 API、no-op、空返回、假数据/假成功、测试替身进入生产路径；不得用单条 Search→Detail→TOC→Content 成功、外部 Python 抓取、Debug APK 构建或 CI workflow success 宣称完整兼容。缺少证据的能力必须标为未实现/待验证/阻断。

## 2. 固定实施顺序

0. 固定上游、API/依赖差异盘点与 Runtime-3.0 架构门禁。
1. 数据模型、身份与序列化。
2. AnalyzeRule/AnalyzeUrl 和全部解析/替换语义。
3. Rhino、JsExtensions、BaseSource、JS 上下文和生命周期。
4. HTTP、Cookie、登录、请求/响应和安全边界。
5. 书源导入、搜索/发现、详情、目录、正文及统一编排。
6. 章节身份、URL alias、BatchContentContext 和多页/批量正文。
7. 章节缓存、token fence、CacheManager、失效和原子性。
8. 阅读进度、书签、历史、ReadConfig/ParagraphAnchor 与 Badcat 数据映射。
9. 五域事实源、单写者、事务、迁移、回滚、重启恢复。
10. 契约/架构测试、脱敏回放、多类型真实源、真机、APK 和发布验收。
11. 与第一、二类集成并完成最终发布验收。

不得越过前置门禁；架构选择服务于完整兼容性，不得为了维持旧 B′ 或 Android-free 边界而缩减上游语义。不得未经单写者、备份、dry-run、幂等、回滚和恢复验证就冻结 schema v1 或切换 Room/数据事实源。

## 3. 任务树与逐项验收要求

| 大类 | 必须覆盖的具体要求 | 核心验收 |
|---|---|---|
| 0 架构/治理 | 固定 SHA、GPL 来源、模块边界、API/依赖差异、退出方案 | 每项可追溯；架构 GO/NO-GO 有证据 |
| 1 模型/序列化 | BookSource、Book、BookChapter、Rule、ReadConfig、身份映射 | 字段/默认/null/未知字段/双形态序列化差分 |
| 2 规则/内容 | AnalyzeRule、AnalyzeUrl、CSS/XPath/JSON/正则、变量、替换、分页 | 固定上游逐项差分，无静默空结果 |
| 3 JS/生命周期 | Rhino、JsExtensions 全 API/overload、Bridge、BaseSource、jsLib、上下文 | API/ABI/行为/回调/取消/释放差分 |
| 4 网络/会话 | HTTP、请求/响应、重定向、Cookie、登录、源变量、安全 | header/cookie/错误/超时/取消/源隔离一致 |
| 5 业务链 | 导入导出、搜索/发现/分页、详情、目录、正文、统一编排 | 多类型书源真实链路和回放通过 |
| 6 章节身份 | (bookUrl, chapterIndex)、URL alias、旧链接、批量正文、排序 | 重复 URL 不混淆；歧义 fail closed |
| 7 缓存/持久化 | 正文缓存、SaveToken/Fence、CacheManager、失效、原子性、旧数据迁移 | 旧异步写不能覆盖新内容；重启/并发正确 |
| 8 阅读状态 | 进度、书签、历史、ReadConfig、ParagraphAnchor、收藏映射 | 单一权威状态、重启恢复、旧链接兼容 |
| 9 五域 PoC | BookSource/Book/BookChapter/Progress/Cache、事务、架构守卫、迁移回滚 | 每域唯一事实源/写入者；迁移可回滚 |
| 10 验收交付 | 单元/契约、架构、回放、真实源、真机、CI/APK/manifest/GPL | exact HEAD 对应完整证据，所有关键门禁通过 |

## 4. 当前总体进度（2026-11-24，依据原第三类清单与最新记录）

<badge>总体：部分实现 / 未验收</badge>

- **完整 Legado 书源兼容：未完成。** Stage-0 架构/依赖闭包审查仍 in_progress/not accepted；Stage-1 仍 NO-GO。
- **模型/序列化：部分实现且存在运行时字段损失。** 六类规则类与 Gson adapter 声明已对齐固定上游并有局部测试；但 host BookSource 仍是 JSON 字符串 DTO，RuleResolver 丢弃 ContentRule.maxBatchSize / ReviewRule.enabled 等非字符串字段，官方 BookSource/Book/BookChapter/ReadConfig 完整模型闭包未完成（§24.51–§24.52 已补充实体证据，运行时与数据所有权仍未闭合）。详见 §24.50。
- **规则/JS API：未完成。** 104-name JsExtensions/JsEncodeUtils 盘点已建立，但签名、返回对象、caller、动态分派和行为差分尚未全部闭合；已发现多项真实 ABI/行为缺口。
- **HTTP/响应：部分实现且有阻断。** Rhino response facade 与 pinned Jsoup Response 在 bodyAsBytes、header/multiHeaders、cookie、response lifecycle 等方面仍有差异。
- **浏览器/验证码：未完成。** webView、startBrowser、startBrowserAwait、getVerificationCode、showBrowser、openUrl 等有真实书源 caller；Badcat 原生 typed callback 方案需独立登记实施。
- **Stage-0 最新证据：** 详细审计 §24.42–§24.53 已补充导航/浏览器、WebView、书源状态清理、jsLib 共享库、AnalyzeRule/AnalyzeUrl 四条业务链、RuleDataInterface 变量作用域、规则/BookSource/Book/BookChapter 模型，以及 Cache/CacheManager/ACache/BookCacheInfo 存储和清理语义；完整上游运行闭包、类型化数据所有权、缓存差分和动态验证仍待闭合。详见 `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`。
- **业务链：局部实现。** Badcat host search/detail/TOC/content 编排存在，但不等于完整 BaseSource/session/规则执行生命周期。
- **章节身份：局部实现。** PoC-0.8/0.9 已将 index 带入主要内容边界并让旧 URL-only 只在唯一匹配时继续；完整 alias 候选与 BatchContentContext 未完成。
- **缓存：局部实现，未达兼容。** pinned Cache/CacheDao/CacheManager/ACache 的 Room + 50 MiB memory LRU + 文件 TTL 语义已审计（§24.53）；host 只有分离的 source KV/file cache 与 parsed chapter AtomicFile cache，generic CacheManager/ACache parity、完整 source/book mutation invalidation、跨实例 save-fence 与持久化差分仍未完成。
- **阅读状态/五域数据：未验收。** ReadConfig/ParagraphAnchor、单一事实源、单写者、跨域事务、迁移回滚和五域重启恢复未通过。
- **真实源/真机/发布：未验收。** 外部 Python 书源冒烟不算 Android + Legado Runtime E2E；真机、最终 APK 和发布门禁未完成。

## 4.1 Runtime-3.0 Stage-0 technical task registration — BookSource six rule models

- **Task ID:** R3-S0-MODEL-BOOKSOURCE-RULES-001
- **Status:** source-audit slice complete; runtime/model closure remains open.
- **Start HEAD:** e67add9c1c8bc4a031ef7a60e131c275c183fca2; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** audit the six BookSource rule models (SearchRule, ExploreRule, BookInfoRule, TocRule, ContentRule, ReviewRule) and their JSON/Gson/serialization path against the pinned upstream; determine fields, nested objects, defaults, nullable/missing behavior, aliases, raw JSON retention and host codec loss.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Upstream and host source reads are evidence gathering; no source edits.
- **Callers / evidence:** locate all six upstream declarations, BookSource serialization/import/export and runtime accessors/callers; inspect host codec, source DTOs, rule resolver, fixtures and tests without changing them.
- **Acceptance:** source-path/line-backed field matrix for all six models; upstream-vs-host type/default/null/unknown-field/nested-value comparison; JSON string-vs-object handling and round-trip evidence; explicit confirmed facts vs static risks vs dynamic unverified items; duplicate check against existing audit sections.
- **Exclusions:** no production code, tests, Gradle, workflow, database/schema, UI or CI changes/runs; no claim of full model compatibility from raw JSON retention alone.
- **Result:** §24.50 records the six model field matrix, Gson/converter semantics, rawJson retention boundary, non-string field loss and Review caller gap. Next technical slice: inspect the outer pinned BookSource entity fields/defaults/identity/Room converter lifecycle against host catalog/DTO, without repeating six-rule findings.
 
## 4.2 Runtime-3.0 Stage-0 technical task registration — outer BookSource entity and persistence contract

- **Task ID:** R3-S0-MODEL-BOOKSOURCE-ENTITY-002
- **Status:** source-audit slice complete; runtime/entity/data-owner closure remains open.
- **Start HEAD:** 5566f49cdbad0be9a38016164e2b0fa897d8d71a; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** inspect the complete pinned upstream BookSource entity outside the six nested rule models: every top-level property/type/default/nullability/identity/index, BaseSource inheritance and methods, Room converters/schema/migrations, import/export normalization, and actual caller/data-owner lifecycle; compare host DTO/codec/catalog/persistence without repeating §24.50 rule-model inventory.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Read source/test/Gradle/schema files for evidence, but do not edit them.
- **Dependencies:** §24.50 six-rule model audit; existing §24.37/§24.45/§24.46 source identity/catalog invalidation findings.
- **Acceptance:** line-backed full outer-field matrix; identity and uniqueness comparison; Room converter/schema/migration/import/export path; host DTO/rawJson/catalog persistence path; actual production callers and write order; explicit source facts vs static risks vs dynamic unverified; dedup with prior sections.
- **Exclusions:** no production code, tests, Gradle, workflow, database/schema, UI or CI changes/runs; no approval of Stage-1 and no claim that raw JSON persistence equals upstream entity semantics.
- **Result:** §24.51 records the 33-field outer entity, URL primary-key/Room schema and DAO transactions, Kotlin-vs-SQL enabledCookieJar defaults, host file-catalog boundary, strict coercion/duplicate-ID deltas and missing manifest/raw-JS import workflows. Next technical slice: audit pinned Book and BookChapter entity fields, identity/relations, variable persistence and host book/chapter DTO/storage closure; do not repeat §24.49's RuleData variable precedence.
 
## 4.3 Runtime-3.0 Stage-0 technical task registration — Book and BookChapter entity/data contract

- **Task ID:** R3-S0-MODEL-BOOK-CHAPTER-003
- **Status:** source-audit slice complete; Book/BookChapter/ReadConfig runtime and data-owner closure remains open.
- **Start HEAD:** c38367bcea78402c43bf836967a8908c632580d2; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** audit pinned Book and BookChapter entity fields/defaults/nullability/identity/relations/indexes, Room converters and migrations, serialization/import paths, variable persistence, and compare Badcat's Book/BookChapter DTOs, storage and caller lifecycle.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only; inspect but do not edit production/test/schema files.
- **Dependencies:** §24.49 typed RuleData variable precedence; §24.51 BookSource source identity/Room ownership; existing chapter identity/cache findings.
- **Acceptance:** line-backed field/type/default/null matrix, Book and chapter composite identity/FK/index comparison, variable JSON + large-variable storage and write transaction path, host DTO/storage mapping, caller/data-owner lifecycle, explicit dynamic-unverified boundaries and dedup.
- **Exclusions:** no production code/tests/Gradle/workflow/database/schema/UI/CI changes or runs; no Stage-1 authorization.
- **Result:** §24.52 records the 34-field Book, 17-field BookChapter, nested 21-field ReadConfig, schema-113 identity/index/FK constraints, DAO preservation transactions and host's reduced DTO/SharedPreferences/cache ownership gaps. Next technical slice: inspect pinned Cache/BookCacheInfo/CacheManager storage and lifecycle against host FileChapterContentCache and cache invalidation callers; deduplicate existing §24.37/§24.48 cache findings.
 
## 4.4 Runtime-3.0 Stage-0 technical task registration — Cache / BookCacheInfo / CacheManager closure

- **Task ID:** R3-S0-CACHE-MODEL-004
- **Status:** source-audit slice complete; generic CacheManager/ACache compatibility and host cache invalidation remain NOT MET.
- **Start HEAD:** f6c1faafcf433a4f3a86a5d9faab1956584e0715; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** inspect pinned Cache/BookCacheInfo entities, CacheManager/DAO/storage keys, expiry/eviction/clear semantics, source/book/chapter cache namespaces and all book-source caller lifecycles; compare host FileChapterContentCache and runtime invalidation without duplicating §24.37/§24.48/§24.52.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only; inspect but do not edit production/test/schema files.
- **Dependencies:** §24.37 BaseSource scope/cache lifecycle; §24.48 AnalyzeUrl/CacheManager caller coverage; §24.52 Book/BookChapter owner and host cache boundary.
- **Acceptance:** exact pinned key/owner/TTL/eviction/clear/write semantics; entity/DAO/schema fields; all book-source callers; host key and persistence mapping; stale-write/cancellation/invalidation comparison; source facts vs static inference vs dynamic unverified.
- **Exclusions:** no production code/tests/Gradle/workflow/database/schema/UI/CI changes or runs; no Stage-1 authorization.
- **Result:** §24.53 records the pinned Cache Room schema/DAO, CacheManager memory/disk/ACache TTL and delete semantics, BookCacheInfo cleanup projection/folder naming, startup expiry and BookHelp cleanup callers, plus host cache separation. No source/tests/Gradle/CI were changed or run. Stage-0 remains in_progress/not accepted; Stage-1 remains NO-GO.
 
## 5. 当前 CI 位置与分册规则

CI 审计按连续编号区间建立分册，每册最多 200 个 CI 编号，编号首尾包含且不得跨册重复。历史追溯已确认第三类 Legado Runtime 的 CI 至少从 #5 开始；#1–#4 暂无第三类关联证据。历史分册按以下顺序补建：
- 历史第 1 册：`docs/required/CI-0001-0199-AUDIT.md`（#0001–#0199；151/151 条第三类候选 CI 已逐项核验；#5–#29 的 22 条在主账本，#30–#99 的 53 条、#100–#131 的 24 条、#133–#199 的 52 条分别见 `CI-0030-0099-DETAIL-AUDIT.md`、`CI-0100-0131-DETAIL-AUDIT.md`、`CI-0133-0199-DETAIL-AUDIT.md`；151 次 workflow 均因旧 runner Android SDK Step 4 缺少 `tools` package 失败，Gradle/测试/APK/书源步骤未执行）。
- 历史第 2 册：`docs/required/CI-0200-0399-AUDIT.md`（#0200–#0399；待建立）。
- 后续历史册：#0400–#0599、#0600–#0799、#0800–#0999、#1000–#1199、#1200–#1399、#1400–#1599、#1600–#1799、#1800–#1999、#2000–#2199、#2200–#2399、#2400–#2599、#2600–#2799、#2800–#2999、#3000–#3199，均待按第三类边界核查后建立。
- 第 17 册：`docs/required/CI-3200-3399-AUDIT.md`（#3200–#3399；198/200 实际 run 已逐项登记，165 success / 33 failure；#3398–#3399 无真实 run）。
- 第 18 册：`docs/required/CI-3400-3599-AUDIT.md`（#3400–#3599；已创建，当前 19 次实际 run，16 success / 3 failure / 0 pending）。
- 第 19 册：`docs/required/CI-3600-3799-AUDIT.md`（#3600–#3799；已建立，当前 81 次实际 run，69 success / 12 failure / 0 pending；#3600–#3680 连续无缺号，#3681–#3799 当前未发现实际 run；整册保持开放，后续出现新 run 再追加）。
- 每册只收第三类相关 CI；混合类别要标注交叉边界，纯其他类别 CI 不得计入第三类。历史初筛/元数据登记不等于逐 CI 详细审计完成。
- 原始分段审计文件暂时保留为证据来源：`CI-3200-3299-AUDIT.md`、`CI-3300-3349-AUDIT.md`。新 200 册已吸收现有逐 CI 详细记录；旧账本保留作来源副本，不删除。
- 技术实施历史与详细架构审计仍保留在本文件后续的技术历史文档：`03-LEGADO-RUNTIME.md`（旧版长档案，作为历史证据；日常入口以本总进度文件为准）。CI 功能流水以 200 册为准。

### 每一个 CI 必须逐项填写（不得只写 success/failure）

1. **身份与快照：** CI 编号、attempt、workflow/event、Run ID、分支、完整 exact HEAD SHA、触发时间、conclusion。
2. **Job/Step 矩阵：** 每个 Job/Step 名称、状态、是否实际执行、日志/报告是否存在。
3. **功能覆盖：** 每个成功执行的步骤具体跑通的模块/API/行为/产品功能；测试类型与覆盖边界；功能说明须由断言、日志或报告支持。
4. **失败/跳过：** 每项失败、跳过、取消、pending、未执行步骤；日志证据、直接失败点、已证实根因分类和未验证的下游范围。
5. **书源 E2E：** 源名称/类型、环境/时间、真实请求、搜索/发现/分页/详情/目录/正文/多页/登录/Cookie 实际到达环节；区分 App Runtime E2E、录制回放、外部 Python/HTTP 冒烟。
6. **分层结论：** 分别写 workflow、Job/Step、自动化测试、功能覆盖、真实书源、产品验收结论；禁止用 workflow success 代替功能完成。
7. **证据与复核：** 日志/报告/JUnit/产物链接或路径、Job ID、关键摘要、审计日期、复核状态；写完重新读取账本逐项复核。

**CI 状态纪律：** 不跨 SHA 借用结果；不把 skipped/pending 写通过；不把 continue-on-error 的脚本失败隐藏在 workflow success 下；不把 mock/fixture 当真实网站；不把外部 Python 解析当 Android Runtime；缺日志/报告必须标“证据不可得/未验证”，禁止推测。

## 5.2 历史第 2 册 #0200–#0399 审计检查点（2026-11-24）

- 分册已创建：`docs/required/CI-0200-0399-AUDIT.md`，状态 `in_progress`。
- #200–#249 五十条已按七组标准逐项核验并登记；五十条均为第三类 Legado URL/Rhino 相关 CI，attempt 1，唯一 Run ID/exact SHA 已写入第二册索引。
- 五十条共同结论：Job `assemble-debug` 在 Step 4 `Set up Android SDK` 失败，日志 `sdkmanager tools` / `Failed to find package 'tools'`；Step 5–9 skipped；无 Gradle、测试、JUnit、APK、artifact 或真实源 E2E 证据。
- #200 为 unsupported static URL method 错误码测试断言修改；#201 为 URL method/charset 边界文档；#202 为 pinned Rhino integration source audit；#203 为该 audit 的文档状态登记；#204 为 Rhino 依赖和 18-file source inventory；#205 为 inventory 文档状态登记；#206–#209 依次增加 CompiledScript 抽象接口、隔离 ScriptBindings/共享 source global、bindings 构造 helper、ScriptException 错误类型。以上 CI 均未证明所述功能运行通过。
- 下一条续查：#250；不得重复抓取 #200–#249。后续候选先确认第三类边界，再逐项取 Run/Job/Step/log/diff/artifact 证据。
- #210–#225 逐项审计：16/16；新增 Rhino Java wrapper/class shutter/context/script engine/Gradle module/license files；16 条均在 SDK setup Step 4 阻断，不能视为代码编译或功能通过。
- 本册 #0250–#0399 尚未完成筛查和逐项审计；不得提前标记整册完成。

## 5.1 CI 去重检查点与续查规则（2026-11-24）

**第 1 册 #0001–#0199：151/151 条已登记第三类实际 CI 完成逐项历史审计，编号唯一。** 已审计 CI 编号范围为：#5；#7–#18；#20–#24；#26–#49；#51–#53；#55–#57；#60–#62；#65–#66；#68–#69；#78–#94；#97–#102；#104；#107–#115；#117；#122–#131；#133–#135；#137–#148；#150–#156；#158–#177；#180–#181；#184；#188–#191；#196–#197；#199。

- 唯一详细档案：#5–#29 → `CI-0001-0199-AUDIT.md`；#30–#99 → `CI-0030-0099-DETAIL-AUDIT.md`（53/53）；#100–#131 → `CI-0100-0131-DETAIL-AUDIT.md`（24/24）；#133–#199 → `CI-0133-0199-DETAIL-AUDIT.md`（52/52）。
- 这些已审计 CI 不再重新抓取 workflow、Job、logs、commit diff 或 artifacts；后续只读取其已登记结论。只有新 attempt、新 Run ID/exact SHA、证据冲突或明确复核要求才新增取证。
- 本轮 #43–#94 的重复调取不产生新的审计项，按既有档案为准。
- 下一步进入 #0200–#0399 的历史候选发现；每次检查前必须先对照第 1 册及后续分册的唯一 CI/Run/Attempt/SHA 索引，跳过已登记项，只处理真正新增的第三类 CI。

## 6. 当前 CI 分册进度

### 第 1 册：#3200–#3399

- #3200–#3225：旧账本有 26 个逐次条目；22 success、4 failure、0 pending。失败 #3213–#3216 为 Login UI v2 测试 ClassCastException；#3217 后修复该特定问题并通过 335/335 测试。功能边界和外部 Python 冒烟限制见旧账本。
- #3226–#3249：24/24 已逐次审计并写入 CI 分册附录 C；12 workflow success / 12 failure。#3239–#3247 暴露 RuleAnalyzer APK DEX 缺类，#3249 已证明类定义进入 APK 并通过 API28/35 设备端 class-load/split smoke；但 #3249 workflow 仍因 Maven Central 429 失败，Android 四源 E2E 仍为 0/4。
- #3250–#3278：29/29 已逐项审计并写入 CI 分册附录 D；19 workflow success / 10 failure。#3250–#3253 Android 四源 E2E 为 0/4；#3254–#3261 仍运行 Python corpus 1/4，#3262 删除该步骤，#3273 首次验证暂停 host filter 自检通过。#3263–#3272 的 DEX failure 已证实为 verifier 正则 false-negative：10 份 DEX 报告均含 RuleAnalyzer，API28/API35 instrumentation 均 5/5；#3273 修复脚本后 workflow 恢复 success。
- #3279–#3299：21/21 已逐项审计并写入补充档案 `CI-3279-3299-DETAIL-AUDIT.md`；21 workflow success、21 Job success、每个 Job 的 53 个返回 Step 全部 success。21 个 commit 均为 docs-only；第三类 app 单测、API28/35 instrumentation、JVM ABI、Debug APK/DEX 检查均完成。Bixiange/Pinshuzhai 为外部 Python smoke，不是 Android Runtime E2E。
- #3300–#3349：50/50 已建立逐项功能覆盖档案，并已按每个 CI 独立条目迁入本 200 册附录 B；45 workflow success、5 failure、0 in_progress。#3315/#3343/#3345 为 Parcelize 插件解析失败；#3317/#3319 为 Maven Central HTTP 429 导致 Robolectric 依赖失败；#3323 workflow success 但 Bixiange 外部脚本实际 HTTP 503。所有这些均不构成完整 Legado E2E。
- #3350–#3357：8/8 已逐项审计并写入 `CI-3350-3357-DETAIL-AUDIT.md`；8 workflow/Job success、每个 Job 53/53 returned steps success；均为 docs-only/bookkeeping CI，真实书源部分仅外部 Python smoke。
- #3358–#3397：40/40 已逐项审计并写入 `CI-3358-3397-DETAIL-AUDIT.md`；38 success、2 failure。#3361 为 Kotlin Parcelize 插件解析失败；#3389 为 Robolectric 依赖 HTTP 429。#3398–#3399 未发现实际 run，不造记录。

**当前可确认统计：** #3200–#3399 第 17 册记录 198/200 个实际 CI（#3200–#3397），165 success / 33 failure / 0 pending；#3398–#3399 无真实 run。#3400–#3599 第 18 册记录 19 次实际 run（#3400–#3422 的 14 次 + #3463–#3467 的 5 次），16 success / 3 failure / 0 pending。#3600–#3799 第 19 册已登记 #3600–#3680 共 81 次实际 run，69 success / 12 failure / 0 pending；#3681–#3799 当前无实际 run。三册 workflow 统计仅表示 CI 终态，不等于产品功能通过数。

## 7. 关联文件与读取顺序

1. `00-MASTER-WORKFLOW.md` — 全项目总门禁、分支/HEAD、任务登记、测试/CI/结果回写制度。
2. `03-LEGADO-RUNTIME-OVERVIEW.md` — 第三类总进度、硬要求、任务树、CI 分册位置（本文件）。
3. 当前 200 CI 分册 — 当前编号区间的逐 CI 功能证据。
4. 原始 CI 分段账本 — 仅在迁移/核查对应历史条目时读取。
5. 旧第三类长档案 — 仅在技术任务需要恢复某项历史实施/架构审计证据时按章节读取，不作为每次 CI 任务的整份必读材料。

## 8. 下一步唯一顺序

1. 历史第 1 册 #0001–#0199 已完成 151/151 候选审计；下一步建立/核验历史第 2 册 #0200–#0399，先检索真实 run 和第三类边界，不预造编号。
2. 第 17 册 #3200–#3399 已登记 198/200 实际 run：165 success / 33 failure；#3398–#3399 无真实 run。
3. 第 18 册 #3400–#3599 已建立，当前 19 次实际 run：16 success / 3 failure；完整状态见 CI-3400-3599-AUDIT.md。
4. 第 19 册 #3600–#3799 已建立，当前 #3600–#3680 共 81 次实际 run：69 success / 12 failure；完整索引见 CI-3600-3799-AUDIT.md。该册保持开放，继续只登记后续真实 run。
4. #3463–#3467 已完成终态核验：5/5 success、每个 Job 53/53 steps success；详细证据见 CI-3463-3467-DETAIL-AUDIT.md。
5. 每次新发现真实第三类 CI，按对应 200 编号册登记 exact SHA、Run/Job/Step、日志/报告/产物及实际功能覆盖；无真实 run 的编号不造记录。
6. CI 审计与 Runtime 技术任务分开登记；Stage-0 仍 in_progress/not accepted，Stage-1 仍 NO-GO。

### Runtime-CI-HIST-3200-3299 progress checkpoint — #3226–#3278（2026-11-24）

- **状态：** `in_progress`；本 200 册现有逐 CI 记录 100/200。附录 C 已记录 24 个独立 run：12 success、12 failure、0 pending。
- **关键功能证据：** #3226–#3238 的标准 47-step workflow、335/335 JUnit、API28 CookieManager/API35 WebView callback、Rhino/JS ABI/依赖闭包/G2d 探针和 Debug APK 均按各自 SHA 通过；外部 Python Bixiange/Pinshuzhai 脚本通过但上传的四源样本仅 1/4。
- **关键失败与修复进展：** #3239–#3247 证明 contract JAR / Android runtime classpath 通过仍不足以将 RuleAnalyzer 放入 APK DEX；#3249 通过 classesDirs 的 ConfigurableFileCollection 发布修正，在 14 个 DEX 的 classes5.dex 找到 RuleAnalyzer 定义，并通过 API28/35 Class.forName + split smoke。#3249 workflow 仍因 Maven Central HTTP429 失败；Android 四源 E2E 0/4（两源网络超时、一源安全阻断、一源 source_rule_failure）。
- **历史快照（已被本页当前状态覆盖）：** 当时 #3250–#3299 仍在审计；现 #3200–#3397 已完成 198/200 实际 run 核查。Stage-0 仍 in_progress/not accepted，Stage-1 仍 NO-GO。


### Runtime-CI-HIST-3200-3299 progress checkpoint — #3250–#3278（2026-11-24）

- **状态：** in_progress；本 200 册现有逐 CI 记录 129/200。附录 D 已记录 29 个独立 run：19 success、10 failure、0 pending。
- **真实书源暂停边界：** #3250–#3253 的 API35 四源 Android E2E 为 0/4；#3254–#3261 虽排除了 Android E2E，却仍执行 Python uploaded-corpus 1/4；#3262 才移除上传 corpus step。#3265/#3266 的 host filter 与 self-test 因 DEX gate failure 未执行；#3273 首次真实执行并通过，之后四个暂停 host 均被跳过。本轮没有重新请求四个暂停书源。
- **DEX 验证纠正：** #3263–#3272 失败是 verifier 对 tab-separated apkanalyzer 输出的 false-negative；10 份 DEX report 均含 RuleAnalyzer，API28/API35 instrumentation 各 5/5。#3273 的 literal class-name matcher 修复 verifier，随后 53/53 steps success。
- **临时 Scriptable 实验：** #3257–#3259 337/337 测试通过，但 #3260 已撤销 broad normalization 及两项新增测试；不计入当前功能。
- **历史快照（已被本页当前状态覆盖）：** 当时 #3279–#3299 已补齐，#3350–#3357 待审计；现 #3200–#3397 已完成 198/200 实际 run 核查。Stage-0 仍 in_progress/not accepted，Stage-1 仍 NO-GO。


### Runtime-CI-HIST-0001-0199 progress checkpoint — #0005–#0160（2026-11-24）

- **状态：** 第一册已登记的 151/151 条第三类实际 CI 均已完成逐项历史审计；#5–#29 为 22 条，#30–#99 为 53 条，#100–#131 为 24 条，#133–#199 为 52 条。当前转为去重后的历史候选发现/补漏阶段，不再复查已登记 CI。
- **本轮审计范围：** #30–#49、#51–#53、#55–#57、#60–#62、#65–#66、#68–#69、#78–#94、#97–#102、#104、#107–#117、#122–#160（仅对存在真实 CI Run 的候选登记；编号缺口不虚构）。
- **共同证据结论：** 本批历史 Android debug workflow 的 Job 均在 Step 4 `Set up Android SDK` 失败，日志为 `sdkmanager tools` 找不到旧 `tools` package；Gradle、contract tests、APK assemble、artifact upload 均 skipped，故本批没有单测、APK 或真实功能通过证据。提交 diff 仅能证明代码变更意图/范围，不能代替执行验证。
- **功能边界发现：** 历史快照逐步形成 source metadata、selector 子集、HTTP transport、static URL resolver、CSS-only search/detail/TOC/content、SourceReadingEngine 和临时 source catalog UI；这些均非完整 Legado Runtime，且未完成 Badcat 原版 UI 集成。#109/#113/#124/#128/#137/#144 的 tests 为 fake/synthetic 或仅局部契约，不能记作真实书源 E2E。
- **下一步：** 第一册已登记 CI 不再重查；先查重，再从 #0200–#0399 发现尚未登记的第三类历史 CI。Stage-0 仍 in_progress/not accepted，Stage-1 仍 NO-GO。


## 4.5 Runtime-3.0 Stage-0 technical task registration — Badcat production caller and adapter closure

- **Task ID:** R3-S0-BADCAT-CALLER-CLOSURE-005
- **Status:** source-audit slice complete; shared runtime lifetime and host state ownership remain NOT MET.
- **Start HEAD:** `001a792475b15cc1de98255c26505d716098239e`; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the remaining Badcat-side production call graph identified in audit §15.2(1): trace every production entry point from Badcat activities/view models into source-reading services, runtime factories, adapters and persistence/session/cache stores; identify alternate construction paths and legacy-store readers/writers; distinguish reachable production code from temporary/demo/test-only paths; map each call to the pinned upstream capability it intends to represent and flag signature/return/default/error/cancellation/lifecycle substitutions.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Source, test and build files may be read as evidence; do not edit them.
- **Dependencies:** audit §15/§15.1/§15.2, §16 and §24.37–§24.53; do not repeat already established per-symbol upstream semantics or cache/model inventories.
- **Inspection boundary:** enumerate app production Kotlin/Java entry points and constructor/factory call sites; follow reachable service and adapter edges through catalog, request, Rhino, login/Cookie, variables/files and chapter cache; inspect alternate/test/temporary UI wiring only to classify reachability. Record exact paths and line ranges plus exact HEAD.
- **Acceptance:** a path-backed entrypoint→factory→service→adapter→store graph; all discovered production construction sites and alternate paths; read/write owner map for stores actually reachable from those paths; explicit dead/temporary/test-only classification; mapping to already audited upstream contracts; separate confirmed facts, static risks and dynamic-unverified behavior; deduplicate against prior audit sections.
- **Exclusions:** no production/test/Gradle/workflow/database/schema/UI changes; no CI runs or CI history work; no Stage-1 authorization; no claim of runtime behavior without execution evidence.
- **Result:** §24.54 records launcher/search/catalog/book/chapter/login entrypoints, factory/service wiring, independent per-screen/per-action Rhino runtime construction, host persistence/navigation owners, and static-vs-dynamic boundaries. No source/tests/Gradle/CI changed or run. Stage-0 remains in_progress/not accepted; Stage-1 remains NO-GO.

## 4.6 Runtime-3.0 Stage-0 technical task registration — semantic parity matrix closure

- **Task ID:** R3-S0-SEMANTIC-PARITY-CLOSURE-006
- **Status:** static consolidation slice complete; Stage-0 architecture/dependency/ABI/provenance closure remains open.
- **Start HEAD:** `9961357eec4a8667a88f69e0397b6618a97f6195`; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** turn the existing first-pass matrix (§16) and pinned source/host evidence (§24.37–§24.54) into a capability-by-capability semantic status matrix; separate authentic source, exact parity, typed adapter candidate, host-only behavior, missing behavior, unknowns and dynamic test requirements.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only; source/test/Gradle/schema reads solely to resolve cited uncertainty. No source edits.
- **Dependencies:** §16; §24.37–§24.54; overview §4.5; Stage-0 blockers §8–§9.
- **Acceptance:** each major inventoried capability has pinned evidence, reachable Badcat caller/adapter where established, honest parity state, contract deltas, unresolved dependencies and required differential tests; duplicate claims reconciled; A/B/C compared against same matrix; explicit Stage-0 exit checklist and GO/NO-GO rationale.
- **Result:** §24.55 records 20 capability rows, separates authentic source presence from behavior parity, compares A dedicated Android Runtime / B controlled upstream core extraction / C hybrid against common evidence, and enumerates residual Stage-0 exit artifacts. No row has exact parity evidence. No source/test/Gradle/schema/UI/workflow/CI was changed or run.
- **Exclusions:** no CI history/runs; no production/test/Gradle/workflow/database/schema/UI changes; no Stage-1 authorization; no complete-compatibility claim from static evidence.
- **Next:** register a separate Gradle dependency/packaging closure task before additional source/build inspection or any implementation decision.

## 4.7 Runtime-3.0 Stage-0 technical task registration — Gradle dependency and packaging closure

- **Task ID:** R3-S0-GRADLE-PACKAGING-CLOSURE-007
- **Status:** static inventory complete; exact-SHA runner restored and partial Gradle resolution/compile evidence obtained; final `:app:assembleDebug` result and packaging closure remain unconfirmed (see §4.7.1).
- **Start HEAD:** `b42d38bf20c28a2d191c5809fa70048e190e3bdb`; branch `integration/legado-upstream-runtime`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** establish the exact pinned upstream Gradle runtime/build closure and evaluate whether Runtime-3.0 controlled upstream-core extraction can exclude Legado product UI/Reader without severing source-runtime behavior.
- **Allowed files:** audit and overview documentation only. Read upstream/Badcat Gradle/settings/catalog/build scripts, manifests, source/resource inventories and prior closure evidence; no source/build/test/workflow/schema/UI edits.
- **Dependencies:** audit §8–§9, §16, §18, §24.24, §24.55; overview §2.2–§2.4 and §4.6.
- **Result:** §24.56 records exact module/plugin topology, static source/resource/asset/manifest inventories, direct dependency families, Cronet JAR/native download and ASM transformation, the current Badcat selected-source module boundaries, and historical 658-node / 661-file graph snapshots plus the 211-line narrow-probe failure. No resolved Gradle variant/artifact graph was generated. No CI was started and no Gradle/source/test/workflow/schema/UI file was changed.
- **Blocker:** verified in audit §24.60: OpenJDK 21 exists, but Gradle and its wrapper cache are absent; Android SDK/SDK manager/adb are absent; GitHub checkout fails DNS resolution (`Could not resolve host: github.com`). Therefore exact resolved configurations, generated outputs, manifest/resource merge and packaging evidence cannot be produced in this container. This is an environment blocker, not an upstream compiler failure. Do not infer resolved graph from version declarations.
- **Exclusions:** no CI history/runs; no production/test/Gradle/workflow/database/schema/UI changes; no dependency upgrades; no source import or module-boundary edits; no Stage-1 authorization.
- **Runner check:** audit §24.60 records OpenJDK 21 present; no Gradle executable/wrapper cache, no Android SDK/sdkmanager/adb/android.jar, and GitHub DNS unavailable. No build or CI was run. Resolved dependency/variant graph, generated outputs, manifest/resource merge and APK/DEX packaging remain NOT MET. **Next:** use a network-enabled exact-SHA Gradle + Android SDK runner; until then dependency closure stays blocked.


### 4.7.1 Task 007 — exact-SHA runner recovery and partial build evidence (2026-11-25)

- **Runner:** Ubuntu device `VM-0-5-ubuntu`; JDK 21.0.13; Gradle 8.14.4; Android SDK API 36 and Build Tools 36.0.0 installed. SDK licenses were accepted under the user's explicit authorization. Build Tools 35.0.0 and Platform-Tools 37.0.3 were also installed by SDK/AGP tooling during setup.
- **Checkout identity:** a fresh Git checkout of `integration/legado-upstream-runtime` resolved to exact HEAD `b644bef2bac68401804c5807a1ca79ae53a683a6`; the `upstream/legado` submodule resolved to `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The checkout was clean when identity was checked.
- **Gradle evidence:** `gradle help` and `gradle projects` completed successfully; the project graph reported five projects. `:app:dependencies --configuration debugRuntimeClasspath` completed successfully, giving a real resolved debug runtime dependency configuration for this exact checkout.
- **Packaging/compile attempt:** the first `:app:assembleDebug` attempt stopped at a missing local Maven artifact, `org.htmlunit:htmlunit-core-js:5.3.0-legado.4`. The exact upstream submodule JAR was checked against its upstream `SOURCE.md` SHA-256 (`d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`). A temporary copy was then used for a second `:app:assembleDebug` attempt, with shell-exit cleanup configured. The observed task output passed `:legado-rhino:compileDebugKotlin`, `:legado-runtime:compileDebugKotlin`, and entered `:app:compileDebugKotlin`.
- **Unresolved result:** the remote process-output request timed out while the second assemble was running. No final Gradle exit code, completed `:app:compileDebugKotlin`, APK, manifest/package result, DEX, R8, or ABI evidence has been recovered. Temporary JAR cleanup has not yet been verified. Do not call the build successful or failed until the process/log and filesystem are checked.
- **Scope:** no CI was triggered; no production source, test, Gradle, workflow, schema, or UI file was changed. This runner activity is evidence gathering only and does not authorize source migration or Stage-1.
- **Next:** recover the existing process/log state without starting a duplicate build; verify temporary JAR cleanup and any APK/DEX/manifest outputs; then complete the resolved variant/packaging and compiled ABI evidence. Keep Stage-0 not accepted until all remaining caller/data-owner, provenance/license SBOM, and reproducible acceptance requirements are met.

## 4.8 Runtime-3.0 Stage-0 technical task registration — reflection/JVM/Rhino ABI and source provenance inventory

- **Task ID:** R3-S0-REFLECTION-ABI-PROVENANCE-008
- **Status:** static source/provenance inventory complete for inspected slices; compiled ABI and full distribution-license acceptance remain NOT MET.
- **Start HEAD:** `e7f242273a00c1b050ce86dcaeb5c265207db1ee`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** add non-duplicative static evidence for reflection/string-based class loading, Rhino-visible Java bridge surface and JVM ABI-sensitive declarations in the pinned source-runtime closure; inventory exact upstream/local file provenance, hashes and license notices for already reused runtime/parser/Rhino source slices.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Read pinned upstream source/tree and Badcat source/build files as evidence; no source edits.
- **Dependencies:** audit §3, §8–§9, §16, §24.37–§24.56; overview §4.5–§4.7. Reuse prior caller/Gradle findings; do not repeat them.
- **Inspection boundary:** statically trace Class.forName/classloader/reflection/member lookup/annotation-driven registries/service loading/JNI/native declarations and JS-to-Java wrapper entrypoints in the identified source-runtime candidates; record public/protected declarations, overload/default-argument/bridge/synthetic/annotation risks only where source evidence supports them. Compare selected local copied/injected files to exact pinned upstream paths using content hashes and diff classification; inventory applicable license headers and repository license/notice files.
- **Acceptance:** path/line-backed reflection and bridge inventory; exact pinned/local provenance table with hash/equality or modification status; license/notice inventory with unresolved redistribution questions; separate source-level facts from compiled ABI and runtime behavior that cannot be established without the blocked exact-SHA Gradle runner; deduplicate prior audit sections.
- **Exclusions:** no production/test/Gradle/workflow/database/schema/UI changes; no CI runs or CI history work; no source copying or module-boundary edits; no Stage-1 authorization; no claim that static signatures prove compiled ABI or Rhino runtime parity.
- **Result:** audit §24.57 records source/blob provenance for the seven rule models + Gson, additional rule files, Rhino Kotlin/Java sources, HtmlUnit notices, parser adaptations, exact upstream submodule pin, JavaScript bridge annotations, Rhino wrapper/class-shutter security surface and license inventory. 17/18 copied Rhino Kotlin files and all 12 copied HtmlUnit Java files are exact blobs; local RhinoScriptEngine has a local-only callback method; AnalyzeByXPath is adapted. No compiled ABI/R8/DEX proof or legal review was produced. No source/test/Gradle/workflow/schema/UI/CI was changed or run. Audit commit: `ca69e26d6b0c75715bb3642d2eccd51e53b688de`.


## 4.9 Runtime-3.0 Stage-0 — core execution closure and typed host-port boundary

- **Task ID:** R3-S0-CORE-EXECUTION-CLOSURE-009
- **Status:** major source-level boundary map complete for inspected roots; transitive compiler/Gradle closure and all-port differential proof remain NOT MET.
- **Start HEAD:** `46ebc565a4ec8e81241e4c96b6417881b813edd5`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **User priority:** prioritize full source-runtime compatibility and defer minor/isolated edge defects; do not spend this task on CI history or duplicate prior findings.
- **Goal:** establish a major-capability, source-backed boundary map for the pinned execution path from BookSource/BaseSource through AnalyzeRule/AnalyzeUrl, Rhino/JsExtensions/jsLib, HTTP/Cookie/login/WebView/browser/verification, cache and source lifecycle. Classify each dependency as authentic runtime core, typed Android host port, Legado product UI/Reader-only, or unresolved; identify where the existing Badcat modules are structurally insufficient and what minimum authentic closure must be preserved.
- **Allowed files:** audit and overview documentation only. Read exact pinned upstream and Badcat source/build files as evidence. No production/test/Gradle/workflow/schema/UI edits; no CI.
- **Dependencies:** overview §§1–2, §§4.5–4.8; audit §§8–9, §16, §§24.37–24.57. Reuse existing model, cache, ABI, Gradle and caller findings; do not re-audit minor per-method differences.
- **Inspection boundary:** trace the critical upstream roots and their direct/transitive service calls; map corresponding Badcat production paths and module boundaries; capture exact source paths and caller edges for missing behavior; determine whether the current :legado-runtime, :integration-contract, :legado-rhino, and :legado-runtime-poc boundaries can contain the authentic closure without fake/shadow/no-op implementations or importing Legado product UI/Reader.
- **Acceptance:** one capability-level dependency/boundary matrix; a minimum authentic runtime source/service closure with unresolved transitive edges explicitly listed; typed host-port contract inventory including callbacks, threading/cancellation, identity, persistence and lifecycle semantics; evidence-backed architecture disposition and Stage-0 remaining GO/NO-GO items.
- **Exclusions:** no small defect sweep; no individual book-source site debugging; no CI runs/history; no implementation or module-boundary changes; no Stage-1 authorization; no claim of full compatibility from static graph evidence.
- **Result:** audit §24.58 maps BaseSource/BookSource, AnalyzeRule/AnalyzeUrl, JsExtensions, SharedJsScope/JsSourceEngine, CookieStore/CacheManager and browser/verification/navigation service edges against the current Badcat modules and typed ports. Confirms the production runtime source sets still lack the authentic BaseSource/AnalyzeRule/AnalyzeUrl/JsExtensions closure; parser modules and host selector/Map orchestration are not full execution parity. Formal direction remains authentic upstream core + typed host ports + Badcat-only UI; buildability remains unproven. No source/test/Gradle/workflow/schema/UI/CI changed or run. Audit commit: `38a7662f44fc8835e261abf7a1576330a297da34`.
- **Next:** use the closure map to resolve remaining Stage-0 architecture questions; only after Stage-0 acceptance register the Stage-1 runtime-boundary PoC and begin actual compatibility implementation.


## 4.10 Runtime-3.0 Stage-0 — behavior-bearing source closure decomposition and product-boundary proof

- **Task ID:** R3-S0-SOURCE-CLOSURE-DECOMPOSITION-010
- **Status:** root provenance 17/17 exact; root/caller/product-boundary decomposition complete for inspected G1 roots; full compiler/Gradle closure and differential port acceptance remain NOT MET.
- **Start HEAD:** `0935239977a736633e99236c7cb672d204cef30c`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Priority:** mainline closure work only. Defer isolated API edge cases, individual source/site issues and CI history. Do not repeat the already established 661-file/6,303-import or 1,085-file/9,983-import graph totals.
- **Goal:** decompose the 17 behavior-bearing roots in the pinned G1 manifest into (a) mandatory source-runtime core, (b) typed host-port implementations, (c) Badcat product/UI-only dependencies that must be replaced at the platform boundary, and (d) conditional/unrelated features requiring caller proof. Determine whether the complete book-source execution path can be preserved without importing Legado UI/Reader or a second authoritative database.
- **Allowed files:** audit and overview documentation only. Read the exact pinned upstream source and current Badcat modules/callers/build files as evidence; no source edits.
- **Dependencies:** overview §§1–2, §§4.5–4.9; audit §§24.55–24.58; G1 manifest and G2 graph historical reports. Treat old graph outputs as lower-bound/lexical navigation evidence, not compiler truth.
- **Inspection boundary:** inspected the 17 pinned roots, direct imports/declarations and real production caller anchors; traced search/explore/detail/TOC/content/batch/login/verification/HTTP/Cookie/cache/jsLib and classified Room/reader/media/UI edges as authentic model semantics or replaceable host services. Cross-checked current Badcat typed ports and production source sets.
- **Acceptance:** root-by-root classification with exact source paths/caller evidence; mandatory authentic source groups; explicit typed port contracts; product-only exclusion candidates with proof and unresolved dependencies; one evidence-backed minimum closure proposal and GO/NO-GO conditions. No dependency edge may be removed merely because its package name looks UI-related.
- **Exclusions:** no production/test/Gradle/workflow/database/schema/UI changes; no CI; no small-defect sweep; no source import or implementation; no Stage-1 authorization; no claim of complete compiler closure from import graphs.
- **Result:** audit §24.59 confirms all 17 G1 behavior-bearing roots still match exact pinned upstream blobs; maps their runtime/core vs typed host-port roles; traces WebBook→JsSourceBook/AnalyzeRule/AnalyzeUrl→BaseSource/JsExtensions/Rhino→HTTP/Cookie/Cache/WebView/verification→typed Book/BookChapter context; identifies RssJsExtensions as a transitive source-visible callback API without requiring RSS Reader UI; proposes controlled upstream core + typed Badcat host adapter + compatibility facade + Badcat-only UI. Current :legado-runtime/:integration-contract/:legado-rhino source sets remain structurally incomplete. No production/test/Gradle/workflow/schema/UI/CI changed or run. Audit commit: `655176b6aba78eb7f6034ea6f64c0cf3261f17e6`.

## 4.11 Runtime-3.0 Stage-0 — exit-evidence reconciliation and gate matrix

- **Task ID:** `R3-S0-EXIT-EVIDENCE-RECONCILIATION-011`
- **Status:** completed as a documentation/evidence-reconciliation slice; Stage-0 itself remains NOT accepted.
- **Start HEAD:** `6a1afb466db254979f69b0b8a6f1075ec06edc0f`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile Stage-0 exit criteria in audit §24.55 against the newer evidence in §24.56–§24.60 and tasks 006–010; distinguish completed static slices, partial inventories, environment-blocked evidence and prerequisites for Stage-1. Produce one non-contradictory GO/NO-GO matrix and a single next mainline task.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Read existing audit evidence; do not repeat completed source/CI inventories.
- **Dependencies:** overview §§1–2 and §§4.6–4.10; audit §§24.55–§24.60; pinned upstream SHA above.
- **Acceptance:** every Stage-0 exit row has a current evidence-backed status, exact evidence section/task, remaining artifact/proof and blocker owner/type; reconcile stale wording without rewriting historical findings; separate Stage-0 prerequisites from Stage-1 dynamic acceptance; preserve Stage-1 NO-GO until all Stage-0 gates are met.
- **Result:** audit §24.61 reconciles all nine Stage-0 exit rows against tasks 006–010 and evidence §§24.55–§24.60. It separates static inventory completion from missing resolved Gradle/compiled ABI/full caller closure/license SBOM/reproducible bundle. No exact-parity capability is established. The Gradle blocker is environmental, not a source compile failure. No source/test/Gradle/workflow/database/schema/UI/CI changed or run.
- **Disposition:** reconciliation task complete; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**. Next mainline task is the complete JsExtensions public API/overload/inherited-caller-to-host-port closure, not a minor defect sweep or CI audit.
- **Exclusions:** no production/test/Gradle/workflow/database/schema/UI changes; no CI; no new build claims; no Stage-1 authorization; no full-compatibility claim.

## 4.12 Runtime-3.0 Stage-0 — complete JsExtensions public API and caller closure

- **Task ID:** `R3-S0-JS-EXTENSIONS-API-CALLER-CLOSURE-012`
- **Status:** in_progress; pinned declaration/inheritance inventory is mapped, but complete source caller coverage and one-to-one host-port acceptance remain open.
- **Start HEAD:** `2f5bc46f4a69314b74b174e084d59f18a362f4f4`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the full pinned script-visible runtime API, not another isolated method fix: reconcile the existing 104-name inventory against exact declarations, overloads, parameter/return types, nullability/default/suspend semantics, inherited RssJsExtensions/WebJsExtensions/SourceLoginJsExtensions methods, real source-runtime callers and the current Badcat typed host-port mapping. Scope amendment: also include the pinned JsHelp.md object namespaces (`java`, `source`/`sourceApi`, `cookie`, `cache`, `book`, `chapter`, and `config`) because they are part of the script-visible binding contract even though they are not all JsExtensions methods.
- **Allowed files:** audit and overview documentation only. Inspect pinned upstream declarations/callers and current Badcat contracts as evidence; do not modify production/test/Gradle/workflow/schema/UI files.
- **Dependencies:** audit §§24.37–24.46, §§24.57–24.61; overview §§4.8–4.11; pinned upstream SHA above.
- **Acceptance:** complete declaration/overload and binding-namespace matrix with exact upstream path/line; inherited surface and caller classification; host-port disposition for every source-visible method/object; reconcile JsHelp.md contracts with source declarations; deduplicate already-recorded behavior deltas by linking prior audit sections; distinguish source facts, static risks and dynamic-unverified ABI/behavior; list remaining compiler/Gradle and differential requirements.
- **Exclusions:** no minor per-method defect sweep where prior evidence exists; no CI; no source implementation/module-boundary changes; no Stage-1 authorization; no claim of exact parity from static signatures.
- **Current result:** audit §§24.62–24.68 maps the base/inherited JS API, actual scope injection, JS-source dispatch/marshalling, 87 same-name base signatures (67 same-shape, 20 non-exact, 17 absent) and the 13 additional inherited Rss/Web/login names against current host objects/ports. Typed action, RPC, fluent AnalyzeRule and login callback gaps remain. This is static evidence, not runtime ABI or behavior proof. No code/test/build/CI changed or run.
- **Next:** consolidate the Stage-0 exit evidence matrix from tasks 006–012, marking each gate met/partial/not met/environment-blocked and linking unique audit evidence. Do not repeat completed API/method audits or run CI.


## 4.13 Runtime-3.0 Stage-0 — exit-evidence reconciliation after JS API closure

- **Task ID:** `R3-S0-EXIT-EVIDENCE-RECONCILIATION-013`
- **Status:** completed as a documentation/evidence-reconciliation slice; Stage-0 itself remains NOT accepted.
- **Start HEAD:** `af4e47ff575c63462388278aef2473e5691dad09`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** update the Stage-0 exit matrix from §24.61 using tasks 006–012 and audit §§24.55–24.68; add explicit typed Host Port and data-owner statuses without repeating prior technical inventories.
- **Allowed files:** audit and overview documentation only. No source, test, Gradle, workflow, schema or UI changes.
- **Dependencies:** overview §§4.6–4.12; audit §§24.50–24.68.
- **Acceptance:** every Stage-0 gate has one current status, unique evidence links, remaining proof and blocker classification; separate static completion, environment-blocked evidence and dynamic-unverified behavior; preserve Stage-0 NOT ACCEPTED and Stage-1 NO-GO.
- **Result:** audit §24.69 reconciles the Stage-0 matrix after the complete base/inherited JS API static slices. It retains partial status for source declarations/callers, transitive caller graph, compiled ABI, typed Host Port wiring and data ownership; confirms Gradle resolution is environment-blocked; keeps provenance/SBOM and reproducible acceptance bundle NOT MET; and marks dynamic behavior as not run/downstream of Stage-0. No exact parity row is established.
- **Disposition:** task 013 complete as a documentation-only reconciliation; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; complete Legado compatibility remains **NOT ESTABLISHED**. No source/test/Gradle/build/CI was changed or run. Commit uses `[skip ci]`; no CI was intentionally triggered.
- **Next:** register a documentation-only source invocation-context and typed Host Port wiring contract slice covering ordinary BookSource rules, payAction, image-click, callBackJs, loginUrl/loginUi and WebView bridge. Reconcile live Book/BookChapter identity, object namespace ownership, callback/result/error/cancellation/threading/lifecycle semantics. Do not repeat the completed 87-name signature or 13-name inherited API inventories; do not begin production implementation, Stage-1 or CI.


## 4.14 Runtime-3.0 Stage-0 — source invocation-context and typed Host Port contract closure

- **Task ID:** `R3-S0-SOURCE-INVOCATION-PORT-CONTRACT-014`
- **Status:** registered; not started.
- **Start HEAD:** `9bc9070d06942288371192427f6127a9bc714a8d`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the remaining caller-context and typed host-port contract gaps identified by task 012 and audit §24.69, without repeating the completed base method-signature or 13-name inherited API inventories.
- **Allowed files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and this overview only. Exact pinned upstream and Badcat production/test source may be read for evidence; no source/test/Gradle/workflow/schema/UI edits.
- **Dependencies:** audit §§24.63–24.69; overview §§4.12–4.13; pinned upstream SHA above.
- **Inspection boundary:** distinguish ordinary BookSource rule evaluation, payAction, image-click, callBackJs, loginUrl/loginUi, and WebView page bridge. For each context record exact caller, script source, bindings, bridge object identity, data owner, typed result/error contract, callback lifecycle, cancellation/threading and host-port routing. Trace live Book/BookChapter binding and source/cookie/cache ownership; classify Rss/WebView product UI-only actions separately from source-visible callbacks.
- **Acceptance:** one context-by-context matrix with exact pinned/host path+line evidence; explicit typed Book/BookChapter and callback payload contract; one-to-one required Host Port mapping with production injection status; source/cookie/cache owner and namespace boundaries; explicit exclusions/conditional APIs; remaining dynamic proof and Stage-0/Stage-1 gates. No no-op or same-name Map substitute may be treated as parity.
- **Exclusions:** no source implementation, no schema freeze/migration, no module-boundary change, no CI or build/test/device execution, no repeated API inventory, no Stage-1 authorization, no complete-compatibility claim.
- **Next:** read the registered sources at the pinned SHA and current Badcat HEAD, then append a documentation-only result to audit §24.70 and update this task's disposition. Do not start implementation or CI.


### 4.14.1 Task 014 result

- **Status:** completed as a documentation-only invocation-context/host-port contract slice.
- **Result:** audit §24.70 distinguishes BaseSource.evalJS, AnalyzeRule.evalJS, payAction, image-click, callBackJs, legacy login/Login UI v2 and WebView page RPC. It confirms that upstream `java` is caller-specific (BaseSource, AnalyzeRule or SourceLoginJsExtensions), `source/sourceApi` share BaseSource identity in BaseSource.evalJS, and Book/BookChapter are passed as live typed objects by reading/login callbacks. Current Badcat accepts only string bindings, injects a universal java bridge plus distinct source/cookie/cache wrappers, lacks sourceApi and typed Book, and does not pass SourceExecutionContext into SourceScriptRuntime. Host Ports remain declarations without production factory/runtime dispatch.
- **Disposition:** task 014 complete as static contract evidence; task 012 remains partial; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**. No production/test/Gradle/workflow/schema/UI change, build/test/device execution or CI.
- **Next:** task 015 registered below before further architecture/source inspection.

## 4.15 Runtime-3.0 Stage-0 — minimum authentic typed invocation facade and bridge ownership decision

- **Task ID:** `R3-S0-TYPED-INVOCATION-FACADE-DECISION-015`
- **Status:** registered; not started.
- **Start HEAD:** `72a8c304501648d040e3fad87442a4f56f5694d9`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** turn audit §24.70's invocation matrix into one minimal, non-contradictory architecture contract for a controlled authentic upstream source runtime plus typed Badcat host adapters. Decide which script objects are authentic runtime core, which are per-context compatibility facades, which are Android host ports, and which Legado product UI surfaces are excluded. This is a Stage-0 architecture decision, not implementation authorization.
- **Allowed files:** audit and overview documentation only. Read existing pinned/host source and module/build declarations as evidence; no production/test/Gradle/workflow/schema/UI edits.
- **Dependencies:** audit §§24.55–24.70; overview §§4.6–4.14; exact pinned upstream SHA.
- **Inspection boundary:** reconcile BaseSource/AnalyzeRule/SourceLoginJsExtensions caller-specific `java` ownership; `source/sourceApi/cookie/cache/config` namespace owners; typed Book/BookChapter facade and ScriptBindings values; SourceExecutionContext/HostPort result and cancellation contracts; production factory wiring; authentic upstream core vs Badcat-only UI/Room ownership. Compare A dedicated runtime module, B controlled upstream core extraction and C hybrid using the same source/caller/ABI/Gradle evidence. Treat unavailable resolved Gradle graph as a blocker, not a guess.
- **Acceptance:** one minimal target module/ownership map; per-context bridge object matrix; typed invocation and Host Port responsibilities; explicit no-shadow/no-no-op/no-second-database rules; A/B/C decision with buildability status; exact remaining Stage-0 GO/NO-GO artifacts. No source code changes and no claim of buildability without resolved Gradle evidence.
- **Exclusions:** no implementation, source copy, dependency upgrade, schema freeze/migration, UI work, build/test/device/CI execution, Stage-1 authorization or full-compatibility claim.
- **Next:** read the existing architecture and build-boundary evidence only, then append a documentation-only result to audit §24.71 and update this task's disposition. Do not modify production code or run CI.


### 4.15.1 Task 015 result

- **Status:** completed as a static architecture/ownership decision slice.
- **Decision:** controlled authentic upstream core extraction (B) remains the formal Runtime-3.0 direction; A is a possible physical module layout for B; C is rejected as the main runtime because shadow models/string-map adapters cannot preserve the upstream execution contract.
- **Minimum logical ownership:** authentic source models/orchestration/bridge in the runtime core; pinned Rhino/security/wrapper in :legado-rhino; platform-neutral typed contracts in :integration-contract; Badcat Android ports, catalog/progress persistence and product UI in :app; :legado-runtime-poc remains probe-only. This is a logical target, not a proven exact Gradle source graph.
- **Bridge contract:** per-context BaseSource/AnalyzeRule/SourceLogin java facade; source/sourceApi identity; typed Book/BookChapter; separate cookie/cache owner adapters; separate WebView page RPC; typed Host Port dispatch with caller identity, result/error/cancel/thread/lifecycle semantics.
- **Evidence:** audit §24.71 reconciles current module build declarations with pinned upstream topology and Stage-0 gates. Exact Gradle resolution remains environment-blocked; compiled ABI/R8/DEX, full caller/data-owner closure, license SBOM and reproducible acceptance bundle remain NOT MET.
- **Disposition:** task 015 complete as documentation-only; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; complete Legado compatibility remains **NOT ESTABLISHED**. No production/test/Gradle/workflow/schema/UI changes; no build/test/device execution or CI.
- **Next:** do not duplicate task 007 or trigger CI. Resume its exact-SHA Gradle dependency/variant/packaging closure only when a network-enabled runner with Gradle wrapper and Android SDK is available. Until then, do not freeze module boundaries, begin production source migration or authorize Stage-1.


### 4.7.2 Task 007 — recovery of the original assemble process state (2026-11-25)

- **Recovery:** the Ubuntu runner `VM-0-5-ubuntu` became responsive; no build was relaunched.
- **Identity:** the inspected checkout remains Badcat `b644bef2bac68401804c5807a1ca79ae53a683a6`, with upstream submodule `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Original log:** `/tmp/r3-assembleDebug-with-pinned-jar.log` is 8,034 bytes / 92 lines. Its last Gradle task is `:app:compileDebugKotlin`, followed by Kotlin/Java warnings. There is no `BUILD SUCCESSFUL`, `BUILD FAILED`, failure block, or final exit status. No Gradle assemble/daemon process remained at inspection time.
- **Artifacts/cleanup:** no APK, AAB or DEX was found under `app/build`; only `app/build/outputs/logs/manifest-merger-debug-report.txt` (16,229 bytes) was present. The temporary local HtmlUnit Maven JAR is ABSENT. Git working tree is clean.
- **Disposition:** the second assemble result remains UNKNOWN, not success or failure. Temporary-JAR cleanup is verified; final packaging, APK/DEX, R8 and compiled ABI remain NOT ESTABLISHED. No CI, build retry or source/configuration change was made. Stage-0 remains not accepted; Stage-1 remains NO-GO.
- **Next:** do not rerun merely to replace missing historical exit evidence. Any new exact-SHA packaging/ABI evidence task must be separately registered; no production migration or Stage-1.


### 4.7.3 Task 007 — exact-SHA debug compile-classpath resolution (2026-11-25)

- **Command:** `:app:dependencies --configuration debugCompileClasspath --console=plain` on the exact tested checkout `b644bef2bac68401804c5807a1ca79ae53a683a6` and pinned upstream submodule `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Result:** exit code 0; `BUILD SUCCESSFUL in 19s`. The `/debug` compile classpath report resolved successfully.
- **Evidence boundary:** together with the earlier successful `debugRuntimeClasspath` report, two debug dependency configurations are now resolved. This does not establish all variants, final APK packaging, R8/DEX or compiled ABI. No build retry, source/configuration change, test or CI was performed. Task 007 remains partial; Stage-0 not accepted; Stage-1 NO-GO.


## 4.16 Runtime-3.0 Stage-0 — existing compiled output and ABI evidence inventory

- **Task ID:** `R3-S0-COMPILED-OUTPUT-ABI-INVENTORY-016`
- **Status:** completed as a read-only inventory; see §4.16.1.
- **Start HEAD:** `432a5e8cadc5cb250460cb1d980c64636f22447e`; branch `integration/legado-upstream-runtime`; evidence checkout Badcat `b644bef2bac68401804c5807a1ca79ae53a683a6`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** inspect existing compiled outputs from the earlier exact-SHA runner attempt and extract bounded compiled ABI/signature evidence without rebuilding.
- **Allowed files:** audit and overview documentation only; runner access read-only.
- **Acceptance:** per-module class/JAR inventory, selected `javap` signature evidence and artifact hashes where available, explicit distinction from AAR/APK/DEX/R8/final build success, and a list of unmet gates.
- **Exclusions:** no build/assemble/test/CI rerun; no production/Gradle/configuration changes; no Stage-1 or complete-compatibility claim.
- **Next:** inspect existing artifacts read-only and record the result in audit §24.75 and this section's result entry.


### 4.7.4 Task 016 result — existing compiled output and JVM signature inventory

- **Identity:** read-only inspection of Badcat `b644bef2bac68401804c5807a1ca79ae53a683a6` and upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Outputs:** `:app` 314 class files; `:legado-runtime` 29; `:legado-rhino` 67; `:integration-contract` 265. Compile JARs exist for `:legado-runtime`, `:legado-rhino` and `:integration-contract`; no AAR/APK/DEX was found. App has only an R resource JAR, not a packaged app artifact.
- **Hashes:** runtime classes JAR `9994ba1487a733f4ba6eb0c5bdca572b0d964cab07e8e284e3fe01982e69cabc`; Rhino classes JAR `99b1a8bf65d8b7c3deba359f08f740237185aaf45da81a4376e1fc311b012d24`; integration-contract JAR `6ffcd72123c7f8de01947d1a9cb1f406e08f0c33a2f8c9dbfd4838f5fcdbd17c`.
- **JVM signatures:** `javap -public` confirmed representative compiled signatures for upstream `SearchRule`, `RhinoScriptEngine` and Badcat `SourceScriptRuntime`. The latter still exposes `evaluate(BookSource, String, Map<String,String>)`, evidence of the narrow string-map facade rather than the full typed upstream invocation contract. Full signatures and hashes are in audit §24.75.1.
- **Boundary:** class outputs and selected signatures are not equivalent to successful app compile task, AAR/APK packaging, R8/DEX, upstream ABI parity or runtime compatibility. Existing class timestamps correlate with the earlier build attempt, but the missing terminal Gradle status prevents declaring that task successful.
- **Disposition:** Task 016 complete as a read-only inventory. Task 007 partial; Stage-0 not accepted; Stage-1 NO-GO. No build/test/CI rerun or source/configuration change.
- **Next:** use the evidence to close the remaining authentic upstream source/dependency and typed host-port gaps; do not start Stage-1 or production migration.


## 4.17 Runtime-3.0 Stage-0 — fresh exact-HEAD Debug packaging verification

- **Task ID:** `R3-S0-EXACT-HEAD-DEBUG-PACKAGING-017`
- **Status:** cancelled before successful packaging; see §4.17.4.
- **Start HEAD:** `519d6c9d74401a1072d97457475d79cd2c59684c`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** run one fresh `:app:assembleDebug` against the exact registered HEAD and capture terminal status plus APK/manifest/DEX/R8 evidence.
- **Allowed files:** audit and overview documentation only; runner build outputs and ephemeral exact-SHA Maven artifact are permitted.
- **Acceptance:** exact checkout identity, complete build log and exit code, APK hash/size if created, packaging/DEX evidence, temporary artifact cleanup and clean Git status.
- **Exclusions:** no CI, source/test/Gradle/workflow/schema/UI edits, dependency upgrade, Stage-1 or complete-compatibility claim.
- **Next:** verify runner fast-forward and upstream pin, then execute one logged assemble attempt.


### 4.17.1 Task 017 execution checkpoint — Debug assemble pending

- **Exact test HEAD:** 1855cd77cb01efc13e59e119d3392027906d179e; upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Toolchain:** JDK 21.0.13.1 / Gradle 8.14.4 / Android API 36 / Build Tools 36.0.0.
- **Execution:** :app:assembleDebug --no-daemon --console=plain; log /tmp/r3-task017-assembleDebug.log. Pinned upstream HtmlUnit JAR copied temporarily and its expected SHA-256 verified; shell EXIT cleanup trap is active.
- **Last observed tasks:** app Kotlin compile, duplicate-class check and :app:mergeExtDexDebug. Gradle process PID 432816 remained pending; no APK was present at last inspection. Final exit, packaging and cleanup are not yet known.
- **Disposition:** task 017 remains in progress. No duplicate build, CI, or source/configuration edit.


### 4.17.2 Task 017 recovery checkpoint — runner calls timed out

- GitHub branch HEAD verified as `eddd93fc70ff9ee628b432fb285ab01eba2a2ea9`; required workflow, overview and audit reread.
- Runner `VM-0-5-ubuntu` reported Online, but heartbeat was 2 minutes old. All six outstanding Task 017 process/log/marker/process-list calls subsequently returned terminal device timeouts.
- These timeouts do not reveal the Gradle process's final state. Task 017 remains in progress with exit code, APK/manifest/DEX/R8 and temp-JAR cleanup unknown.
- No duplicate build, process termination, CI, or source/configuration change. Next action is read-only recovery after the runner responds.


### 4.17.3 Task 017 recovery result — bounded evidence, terminal status unknown

- Runner recovered. Exact checkout: Badcat `1855cd77cb01efc13e59e119d3392027906d179e`; upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`; Git working tree clean.
- Original log: 4,597 bytes / 87 lines; last task `:app:mergeExtDexDebug`; no terminal Gradle status or exit code. Original assemble shell/CLI/daemon PIDs are absent; a separate Gradle daemon remains but is not evidence of Task 017 completion.
- No APK/AAB/DEX/R8 mapping under `app/build`. Merged manifest intermediates (3 × 3,774 bytes) and the 16,229-byte manifest merger report exist; these do not prove APK packaging.
- Cleanup marker reads `ABSENT`, and the temporary HtmlUnit JAR is absent. Cleanup is verified.
- Task 017 remains partial / result unknown. No duplicate build, CI, process termination, or source/configuration edit. Stage-0 not accepted; Stage-1 NO-GO.


## 4.17.4 Task 017 daemon cancellation evidence

- The original Gradle daemon log confirms: client disconnection was detected and the build was cancelled; the daemon then stopped. The Gradle client exit code remains unavailable.
- The packaged manifest intermediate identifies `app.badcat.client`, version `0.1.0-integration`, minSdk 28 and targetSdk 36. This is not a packaged APK.
- No APK/AAB/DEX/R8 mapping exists in the inspected `app/build` tree. Temporary JAR cleanup remains verified (`ABSENT`).
- Task 017 remains cancelled before successful packaging / partial evidence. No retry or CI. Stage-0 not accepted; Stage-1 **NO-GO**.


## 4.18 Runtime-3.0 Stage-0 — resilient exact-HEAD Debug packaging verification

- **Task ID:** `R3-S0-RESILIENT-DEBUG-PACKAGING-018`
- **Status:** completed as bounded exact-HEAD Debug packaging evidence; see §4.18.1.
- **Registration start HEAD:** `424207fb4b441eb7a0e416ded180425fe434574c`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Execution snapshot:** the exact branch HEAD after both Task 018 registration entries are committed; record and verify that SHA, branch ref and upstream submodule before launching any process.
- **Goal:** obtain one terminally observable `:app:assembleDebug` result on that immutable execution snapshot. Run the launcher fully detached from the Remote Desktop Commander request so a tool-session/client disconnect cannot cancel the Gradle build; capture the complete log, final Gradle exit code, cleanup status and any APK/manifest/DEX/R8 evidence.
- **Allowed repository files:** this overview and the Stage-0 architecture audit only. On the runner, use the existing exact-SHA checkout after a verified fast-forward/fetch; ephemeral launcher/log/result files under `/tmp`, Gradle outputs and one temporary exact-upstream Maven JAR are allowed. No persistent build-environment or system configuration edits.
- **Dependencies:** Task 007 §§24.72–24.74; Task 016 §24.75.1; Task 017 §24.76.3–§24.76.4; fixed upstream SHA.
- **Preflight:** verify clean checkout and exact execution SHA, exact upstream submodule, Gradle/JDK/Android SDK/Build Tools, available disk/RAM/swap, and absence of another active assemble CLI. Do not kill the idle Gradle daemon or change system packages/network settings. If any prerequisite is not met, stop before launch.
- **Execution boundary:** use a detached `nohup`/new-session launcher with stdin disconnected and stdout/stderr redirected to stable files; the launcher itself must write an EXIT result marker containing exit code and timestamps after removing the temporary JAR and writing an explicit cleanup marker. Use a bounded Gradle worker count; run exactly one assemble attempt. Poll only the detached PID, log and markers; never start a duplicate while its state is pending.
- **Pinned temporary input:** copy the HtmlUnit CoreJS JAR only from the exact upstream submodule and verify SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`; EXIT cleanup must remove it on both success and failure.
- **Acceptance:** record execution SHA and clean Git status; toolchain versions; exact command; detached launcher PID; complete terminal log hash/size; explicit Gradle exit code and terminal outcome; APK hash/size if present; merged manifest identity; DEX/R8 outputs if present; temporary-JAR cleanup marker and absent path; post-run Git status. A successful assemble is only bounded packaging evidence, not full compatibility or Stage-0 acceptance.
- **Exclusions:** no CI/GitHub Actions; no production/test/Gradle/workflow/schema/UI/source changes; no dependency upgrades; no system apt/sudo/network changes; no Stage-1 authorization, module-boundary freeze or complete-compatibility claim.
- **Stop conditions:** wrong branch/SHA/submodule, dirty checkout, missing SDK/toolchain, insufficient runner capacity, active competing build, missing/hash-mismatched pinned JAR, inability to create a detached launcher/result marker, or unverified cleanup. Stop without launching or duplicating work.
- **Next:** do not repeat the assemble under Task 018. Use §4.18.1's bounded APK/DEX evidence while continuing only the still-open Stage-0 caller/data-owner, license/SBOM, reproducibility and behavioral gates; Stage-0 remains not accepted and Stage-1 NO-GO.


### 4.18.1 Task 018 result — detached exact-HEAD Debug packaging succeeded (2026-11-25)

- **Identity:** runner `VM-0-5-ubuntu`; checkout `/root/stage0-runner/repo-git`, detached at Badcat `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`; upstream submodule `330e606c4d57e08adc056ff8ab7a4132c784da9a`; clean before and after.
- **Toolchain:** Microsoft OpenJDK `21.0.13.1`; Gradle `8.14.4`; Android platform API `36`; Build Tools `36.0.0`.
- **Detached execution:** launcher PID `442062`, new session `442062`; Gradle CLI PID `442145`; single-use daemon PID `442181`. The build ran independently of the remote tool request and reached its own terminal marker. Start `2026-11-25T07:05:15+08:00`; finish `2026-11-25T07:08:33+08:00`.
- **Command:** `gradle -Dorg.gradle.jvmargs="-Xmx1g -Dfile.encoding=UTF-8" --no-daemon --max-workers=1 --no-parallel :app:assembleDebug --console=plain`.
- **Pinned input:** temporary HtmlUnit CoreJS JAR copied from the exact upstream submodule; source and copy both matched SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`. EXIT cleanup marker reports `ABSENT`; temporary path is absent.
- **Terminal result:** explicit result marker records Gradle exit code `0`; log ends with `BUILD SUCCESSFUL in 3m 16s`, `82 actionable tasks: 23 executed, 59 up-to-date`. Complete log: 157 lines / 11,031 bytes; SHA-256 `bc6e773718ef3b19b3620961278cd6dc3c412e1ad6bc7509820a52b43acc8d4f`.
- **APK:** `app/build/outputs/apk/debug/app-debug.apk`; 32,073,886 bytes; SHA-256 `c0b5227165944da96db2c592dff3fc0543f82da01cdd72d7cb3121d573ead7d2`. `aapt dump badging` reports package `app.badcat.client`, versionCode `1`, versionName `0.1.0-integration`, minSdk `28`, targetSdk/compileSdk `36`, application label `坏坏猫`, launch activity `app.badcat.client.MainActivity`, and debuggable=true. `apksigner verify --verbose` succeeds with APK Signature Scheme v2 (v1/v3/v3.1/v4 not present).
- **DEX/native packaging:** APK contains 14 DEX entries (`classes.dex` through `classes14.dex`) and `libarchive-jni.so` for `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64`. Intermediate DEX files are present under `app/build/intermediates/dex/debug`.
- **Manifest/report hashes:** packaged manifest intermediate SHA-256 `815823deb697a5bdb26e42ea3267dc0e1a3de3b13bf45609a6dfa04e77e4d9be`; manifest merger report SHA-256 `d7462a5dcd6e9da5f35f0a2f8382382d3bffce5a226606915701b9a73fb62e92`; output metadata SHA-256 `c6a944fb73f38dc0bd33cbf3728bbd047cb839fc82d66dc5c70ca5dca49454a3`.
- **Boundaries:** Gradle reused 59 UP-TO-DATE tasks, so this was an incremental exact-HEAD assemble, not a clean-build/reproducibility proof. No AAB or R8 mapping file was produced/found; this build did not run unit/instrumentation tests, install the APK, exercise a device, or prove runtime/ABI/full Legado behavior. `libarchive-jni.so` could not be stripped and was packaged unchanged (Gradle warning). Peak observed memory pressure was high (available RAM briefly ~96 MiB; swap use peaked around 1.7 GiB), but the process completed; no OOM-killer entry was observed in the bounded check.
- **Disposition:** Task 018 complete as a successful, exact-SHA Debug packaging evidence task only. The result proves the current snapshot can produce a signed debug APK and DEX packaging; it does not satisfy full Stage-0 architecture, caller/data-owner, license/SBOM, reproducibility or behavioral gates. Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full Legado compatibility remains **NOT ESTABLISHED**. No CI, tests, production source, Gradle/configuration, workflow, schema or UI changes occurred.


## 4.19 Runtime-3.0 Stage-0 — pinned source provenance, license and SBOM closure

- **Task ID:** `R3-S0-LICENSE-SBOM-PROVENANCE-019`
- **Status:** registered; not started.
- **Registration start HEAD:** `780fdce7b7a58539aec5f51846a6b2b40d678283`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** establish a traceable source/dependency provenance and license inventory for the Badcat snapshot and the pinned Legado runtime closure; identify whether the current project can produce a complete, accurate SBOM and required notices for a future distributable build.
- **Execution snapshot:** exact branch HEAD after both Task 019 registration entries are committed; record and verify the immutable SHA, branch ref and upstream submodule before inspection.
- **Allowed repository files:** this overview and `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` only. Source/build/license files may be read but not edited. Ephemeral reports/logs under `/tmp` are allowed.
- **Dependencies:** fixed Legado SHA; Task 015 module/ownership decision (§24.71); Task 018 exact-SHA APK/DEX evidence (§24.77.1).
- **Inspection scope:** upstream and Badcat LICENSE/COPYING/NOTICE headers and file-level source origins; Gradle module/plugin/repository/dependency declarations; direct and transitive dependency graphs for Debug compile/runtime configurations; local Maven artifacts and hashes; native libraries packaged in Task 018 APK; available POM/module license metadata, notices and attribution files; GPL-3.0 source/distribution obligations and gaps. Record dependency coordinates, resolved versions, origin, scope, license evidence and whether the item is actually packaged or merely declared.
- **Execution boundary:** read-only source/configuration inspection; Gradle built-in dependency-report queries may be run on the registered exact snapshot with offline mode and bounded workers. Do not invoke CI, build/assemble, tests, plugin/license generation, network installation, dependency updates or source edits. Do not infer a license from artifact name alone; mark missing/ambiguous evidence explicitly.
- **Acceptance:** exact snapshot identity; source provenance map; direct/transitive dependency inventory by configuration; local artifact/native-library provenance and hashes; license evidence links/paths with confidence; notices/attribution inventory; GPL-3.0 obligations and unresolved legal/technical questions; a machine-readable SBOM status (available / partial / absent) without claiming a complete SBOM unless every packaged component is covered; clear blockers and next action.
- **Exclusions:** no legal opinion; no claim of license compliance solely from a declared SPDX identifier; no release APK/AAB, no packaging rerun, no CI/Actions, no source/test/Gradle/workflow/schema/UI changes, no dependency upgrades or new tooling installs; no Stage-1 authorization.
- **Stop conditions:** branch/SHA/submodule mismatch, dirty checkout, dependency report requiring unavailable network artifacts, missing source provenance that cannot be resolved from pinned materials, or any need to change production/build configuration. Stop and record the blocker rather than guessing.
- **Next:** fast-forward the clean runner checkout to the registered exact HEAD, verify the upstream pin, inspect source/license files and Gradle declarations, then capture offline Debug compile/runtime dependency reports and reconcile the Task 018 packaged native/DEX evidence. Stage-0 remains not accepted and Stage-1 NO-GO.


### 4.19.1 Task 019 result — bounded source provenance, license and dependency inventory (2026-11-25)

- **Snapshot boundary:** registered branch snapshot `4eef7da9a566e34f3a43e41e26dcaf63b841ff97`; runner inspection checkout `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`; upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. GitHub compare reports the ten commits between the inspection checkout and registered snapshot changed only the two registered documentation files, so source/build inputs are identical; the runner itself was not checked out to the documentation-only tip because its fetch request stalled. Runner working tree remained clean.
- **Dependency reports:** offline `:app:dependencies` reports for `debugCompileClasspath` and `debugRuntimeClasspath` both completed with exit code 0 (20s and 16s respectively), using JDK 21.0.13.1, Gradle 8.14.4, one worker and a 512 MiB single-use daemon. Combined log: 205 lines / 11,683 bytes; SHA-256 `724daacd532e28e2f805f7018f5799d6a8724fea2d297b133107a9887ab9e5e1`. Terminal result marker SHA-256 `d96234cda73723a5b3a5815994e155713236152d59e77ed7f7d0ef8ca3d49167`. These are dependency graph reports only, not artifact-file resolution or an SBOM.
- **Resolved runtime graph:** includes the three project modules `:integration-contract`, `:legado-runtime`, `:legado-rhino`; Gson, Flexbox, Hutool crypto/core, Bouncy Castle provider/PKIX/util, Jsoup, JsoupXpath, JsonPath/json-smart/accessors-smart/ASM, AndroidX annotation/collection/startup/tracing, Kotlin/annotations, coroutines, OkHttp/Okio, ANTLR, Commons Lang, SLF4J, quick-transfer-core, libarchive AAR and the custom HtmlUnit CoreJS fork. Gradle selected newer versions for several transitive requests (e.g. Jsoup 1.15.3 → 1.23.2, SLF4J 1.7.36 → 2.0.17, Kotlin stdlib 1.4.x/2.1.x/2.2.x → 2.4.20, AndroidX annotation requests → 1.10.0).
- **License evidence from POMs/parent metadata:** AndroidX, Flexbox, Gson, Error Prone annotations, JsonPath, JSON-smart/accessors-smart, Kotlin, coroutines, OkHttp/Okio, JSpecify and related modules declare Apache-2.0; Jsoup is MIT; JsoupXpath is Apache-2.0; Hutool 5.8.22 inherits Mulan Permissive Software License 2.0; quick-transfer-core 0.2.17 inherits Apache-2.0; Commons Lang 3.12.0 inherits Apache-2.0; ANTLR 4.7.2 inherits BSD; SLF4J 2.0.17 inherits MIT; ASM 9.7.1 declares BSD-3-Clause. Bouncy Castle POMs name the Bouncy Castle Licence and the packaged JAR contains an MIT-style `META-INF/LICENSE.md`; retain both records for reconciliation. These findings are metadata/source evidence, not a legal opinion.
- **Legado/Rhino provenance:** upstream Legado is GPL-3.0; `third_party/legado/LICENSE` and `third_party/legado-rhino/LICENSE` match the upstream GPL text. All 11 app rule-model/Gson source files listed in `THIRD_PARTY_NOTICES.md` compare byte-for-byte with the pinned upstream. Local Rhino contains the 30 upstream module files plus local `LegadoRhinoSandbox.kt`; only upstream `RhinoScriptEngine.kt` differs. The crypto files `AsymmetricCrypto.kt`, `SymmetricCryptoAndroid.kt`, `Sign.kt` and `EncoderUtils.kt` differ from upstream; the extracted local `String.isHex()` helper retains the upstream predicate. In `integration-contract/src/pinnedLegado`, `AnalyzeByJSonPath.kt` matches upstream, `AnalyzeByXPath.kt` differs, `PrintOnDebug.kt` has no same-path upstream file, and the three `PinnedLegado*Bridge.kt` files are local adapters. `THIRD_PARTY_NOTICES.md` does not currently enumerate these analyzer sources or enumerate the changed-file list, so source modification attribution is incomplete.
- **HtmlUnit custom fork:** exact upstream JAR remains in the pinned submodule only (1,900,654 bytes; SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`); the Badcat local Maven directory contains only POM/README, not the JAR. Its source record identifies packaging revision `3eb5071cdca4a357119d1063a53d5f2d47984ed2` and Rhino fork `76460c0312bfd351df6f2bb11168102cdb54170a`; engine MPL-2.0, packaging Apache-2.0 and additional V8/Sun notices are retained in `third_party/htmlunit-core-js-5.3.0-legado.4/`. Task 018's temporary copy was cleaned, so a fresh checkout cannot reproduce that assemble without an explicit artifact-staging mechanism.
- **Native library:** `me.zhanghai.android.libarchive:library:1.1.6` AAR is 3,980,193 bytes, SHA-256 `06d97a37872a9574ceb2bf94a3ad8dc38fcc89a60f2424067b20eb5efaa62189`; its POM declares Apache-2.0, but the AAR contains four `libarchive-jni.so` binaries and no license/notice file. The underlying native libarchive source/license has not been verified and must not be inferred from the wrapper POM. APK native hashes: arm64-v8a `92332de41e661c2a5ce05df65c8a0a6367a99a2cb201e3b3eec7039c9cbc669e`; armeabi-v7a `d8168c8e2e82fd7795ba8e0631fd3ca6a7614dec36e9e168c77eac0e38628cb9`; x86 `dd296b72e008aa9821a9bdb30627246fcf8d795016ec871b64404d5829fb6258`; x86_64 `b7ba663212c52c05f725e715dc635305dd641c526d770c2bf405aa289e377910`.
- **APK notice coverage:** Task 018 APK SHA-256 remains `c0b5227165944da96db2c592dff3fc0543f82da01cdd72d7cb3121d573ead7d2`. It contains exactly four license/notice paths: Bouncy Castle `META-INF/LICENSE.md`, AndroidX Annotation and Collection Apache license files, and Jsoup `META-INF/jsoup/LICENSE`. No Legado GPL license, `THIRD_PARTY_NOTICES.md`, HtmlUnit MPL/Apache/V8/Sun notices, or upstream `assets/licenses/` tree is present in the APK. The upstream submodule does contain those asset files, but app asset configuration does not include that tree. The repository root has no `LICENSE`, `COPYING` or `NOTICE` file declaring the Badcat project's own license.
- **SBOM disposition:** no SPDX/CycloneDX/SBOM file or generator/plugin was found. The manual notice index is partial; dependency POMs cover many artifacts, but native libarchive source licensing, some file-level provenance/modification notices, packaged GPL/HtmlUnit notices, and the Badcat project's own license remain unresolved. **SBOM status: ABSENT as a complete machine-readable artifact; manual provenance inventory: PARTIAL.**
- **Task disposition:** Task 019 is complete as a bounded read-only inventory only. No source/build configuration, notice, asset, test or CI files were changed; no build/assemble/test/CI was run. The APK license gaps and missing custom JAR in the Badcat Maven directory are release/reproducibility blockers, not a legal-compliance conclusion. Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** register a separate, bounded remediation task before changing notice files or packaging configuration; separately continue the remaining Stage-0 caller/data-owner, reproducibility and behavioral evidence. Do not begin Stage-1 or claim release readiness.


## 4.20 Runtime-3.0 Stage-0 — exact Task 018 APK DEX and compiled runtime class inventory

- **Task ID:** `R3-S0-APK-DEX-ABI-CLOSURE-020`
- **Status:** registered; not started.
- **Registration start branch HEAD:** `db0afc0b6c10ec146cbceb303b25dd6b1d531dd6`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Artifact under inspection:** existing Task 018 APK from Badcat exact execution HEAD `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`, SHA-256 `c0b5227165944da96db2c592dff3fc0543f82da01cdd72d7cb3121d573ead7d2`; upstream submodule `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** inspect the 14 DEX files already packaged in the Task 018 APK and compare actual defined class descriptors against the behavior-bearing pinned Legado source/runtime declarations. Establish which upstream model, analyzer, BaseSource, JsExtensions and bridge classes are truly packaged versus absent; distinguish DEX presence from ABI parity and runtime behavior.
- **Allowed repository files:** this overview and the Stage-0 architecture audit only. APK/DEX/source reads are read-only; temporary extraction and reports under `/tmp` are allowed. The APK hash must be verified before inspection.
- **Dependencies:** Task 016 selected JVM class/JAR inventory (§24.75.1); Task 018 exact APK/14-DEX packaging evidence (§24.77.1); Task 019 source provenance inventory (§24.78.1); pinned upstream SHA.
- **Inspection plan:** (1) verify APK hash and 14 DEX entry names; (2) use only tools already installed on the runner (e.g. `apkanalyzer`, `dexdump`, `baksmali` if present) to inventory class definitions/descriptors; (3) derive the comparison target class set from exact pinned upstream source declarations/callers, not guessed names; (4) check presence/absence and package origin for representative models, BaseSource, AnalyzeRule/AnalyzeUrl, JsExtensions/inherited extension groups, SharedJsScope/JsSourceEngine, host adapters and Rhino; (5) inspect whether minification/obfuscation is evidenced and whether R8 mapping exists; (6) hash the extracted DEX and final reports; (7) reconcile with Task 016 JVM outputs and the Stage-0 gate matrix.
- **Acceptance:** exact APK/Badcat/upstream identities; per-DEX entry list and class counts; reproducible class-descriptor inventory; pinned source declaration → DEX class mapping for each selected behavior-bearing group; explicit absent/unmatched classes; R8/mapping status; tool versions and report hashes; limitations (class presence is not semantic or dynamic compatibility).
- **Execution boundary:** read-only inspection of the existing APK and pinned source only. No assemble/build/test, APK installation, device execution, CI/Actions, dependency resolution, tool installation, source/configuration/notice/asset/schema/UI edits or process termination.
- **Stop conditions:** APK hash mismatch, unavailable installed DEX inspection tools, corrupted/missing DEX entry, source snapshot mismatch, or need to install tools/rebuild the APK. Stop and record NOT ESTABLISHED rather than substituting guesses.
- **Exclusions:** no new APK; no R8 or release build; no Stage-1 authorization; no full ABI/behavior parity claim; no changes to the Task 018 APK.
- **Next:** verify the registered documentation HEAD and immutable Task 018 APK hash, inspect the DEX files read-only, then append the exact inventory and gate disposition. Stage-0 remains not accepted and Stage-1 NO-GO.


### 4.20.1 Task 020 result — exact APK DEX inventory and missing runtime closure (2026-11-25)

- **Artifact identity:** Task 018 APK SHA-256 `c0b5227165944da96db2c592dff3fc0543f82da01cdd72d7cb3121d573ead7d2`, size 32,073,886 bytes; Badcat artifact source commit `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. GitHub compare from the artifact source commit to registered Task 020 branch tip `86fae25009afb2971b21c705ca7a01621c6190d9` shows only the two documentation files changed; the APK was not rebuilt or modified.
- **Tooling:** Android SDK Build Tools 36.0.0 `dexdump`; installed `apkanalyzer`; `baksmali 2.5.2`. No tool installation. All 14 extracted DEX files passed `dexdump -c` checksum verification.
- **DEX totals:** 14 entries (`classes.dex` through `classes14.dex`); 16,531 unique defined class names in the merged APK inventory. Per-DEX class-definition counts sum to 16,569 because 38 class names are each defined twice across separate DEX files. Package report: 168,207 lines / 17,423,719 bytes; SHA-256 `b792971a4cc6b40f6c13a2e12afc26a09e88605474fe580adabd736b4c22f379`. Unique class list SHA-256 `b7c22e70dd65afa363af4ec8a4118428f538431e842285cd9705598d9284ba02`. Per-DEX inventory SHA-256 `2cd590df155aff699cdb3c5dd4f4cbb54de4d6437f3e01596d282ea2d5916447`. Duplicate class list: 38 entries; SHA-256 `fcaea3380162290d0b2a960e261798f6f46f321546fa4051bc75e77350f9cb65`.
- **Per-DEX class counts:** `classes.dex` 7,244; `classes2.dex` 14; `classes3.dex` 3; `classes4.dex` 327; `classes5.dex` 50; `classes6.dex` 46; `classes7.dex` 104; `classes8.dex` 12; `classes9.dex` 15; `classes10.dex` 46; `classes11.dex` 284; `classes12.dex` 513; `classes13.dex` 8; `classes14.dex` 7,903. Every DEX's byte size and SHA-256 are preserved in the Task 020 temporary report `/tmp/r3-task020/per-dex.txt`.
- **Present source slices:** seven upstream rule-model types under `io.legado.app.data.entities.rule`; selected parser/evaluator types under `io.legado.app.model.analyzeRule` (including AnalyzeByJSoup/Regex/XPath/JSonPath, RuleAnalyzer, SourceHtmlParser and local PinnedLegado/UpstreamLegado adapters); Rhino `com.script.rhino.RhinoScriptEngine` and `LegadoRhinoSandbox`; Badcat `app.badcat.engine.BookSource`, `BookChapter`, `SourceScriptRuntime`; and Badcat `RhinoSourceScriptRuntime` / `RhinoSafeSourceJavaExtensions`.
- **Absent exact upstream behavior-bearing declarations:** `io.legado.app.data.entities.BaseSource`, `io.legado.app.data.entities.BookSource`, `io.legado.app.data.entities.BookChapter`, `io.legado.app.model.analyzeRule.AnalyzeRule`, `io.legado.app.model.analyzeRule.AnalyzeUrl`, `io.legado.app.help.JsExtensions`, `io.legado.app.ui.rss.read.RssJsExtensions`, `io.legado.app.help.webView.WebJsExtensions`, `io.legado.app.ui.login.SourceLoginJsExtensions`, `io.legado.app.model.SharedJsScope` and `io.legado.app.model.jsSource.JsSourceEngine`. The similarly named `app.badcat.engine.BookSource/BookChapter` are host-owned DTOs, not those upstream types. Parser presence does not supply the missing authentic source execution sequence.
- **Confirmed duplicate DEX definitions:** 38 class names occur exactly twice. They comprise seven rule-model class families (including synthetic/Companion/Creator classes) and eight `GsonExtensionsKt` helper classes. `baksmali list classes` and `dexdump` independently confirm, for example, `SearchRule`/related classes in both `classes5.dex` and `classes10.dex`, and `GsonExtensionsKt`/related classes in both `classes2.dex` and `classes9.dex`. The source/build boundary explains the overlap: app default sources contain copies under `app/src/main/java/io/legado/app/data/entities/rule/` and `app/src/main/java/io/legado/app/utils/GsonExtensions.kt`, while `:legado-runtime` separately adds the same seven upstream rule model files and GsonExtensions from the pinned submodule. Both modules produce class files. Representative `javap -p -s` text for SearchRule, BookListRule and GsonExtensionsKt is identical across app/runtime outputs, but their class-file hashes differ. This is a confirmed duplicate-definition packaging anomaly; its runtime class-loader effect was not tested and is not asserted.
- **R8:** no `mapping.txt`, `seeds.txt` or `usage.txt` found under app outputs. DEX class names remain readable, but absence of mapping output alone does not prove all release/minification configuration.
- **Task disposition:** Task 020 is complete as a read-only DEX/class inventory. It confirms that Task 018's successful assemble packages only a partial Legado source slice, omits the authentic BaseSource/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine core, and contains duplicate DEX class definitions caused by overlapping app/runtime source ownership. No source/build/test/CI/APK changes, installation or device execution occurred. Compiled ABI and runtime semantic parity remain NOT ESTABLISHED; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full compatibility remains **NOT ESTABLISHED**.
- **Next:** register a separate source-ownership/duplicate-class resolution task before changing module source sets or production code. Do not treat the existing APK as a Stage-0 or release acceptance artifact.


### 4.20.2 Stage-0 gate delta after Tasks 018–020

| Gate | Current evidence | Disposition |
|---|---|---|
| Architecture direction | Task 015 selected fixed-SHA authentic Legado core plus typed Badcat Host Ports; preserve Badcat product shell | **Decision closed; implementation gate still separate** |
| Debug build/packaging | Task 018 `:app:assembleDebug` exit 0, but Task 020 found 38 duplicate class definitions across DEX and absent upstream runtime core classes | **Partial; not accepted** |
| Dependency graph | Task 019 offline Debug compile/runtime reports both exit 0 | **Partial; artifact-file and full build closure not established** |
| Source/runtime closure | Task 020 confirms parser/rule-model/Rhino slice, but BaseSource, upstream BookSource/BookChapter, AnalyzeRule/AnalyzeUrl, JsExtensions, SharedJsScope and JsSourceEngine are absent from APK | **Not met** |
| DEX/ABI | 14 DEX checksum-valid; 16,531 unique classes; 38 duplicate definitions; no R8 mapping; no full ABI inventory | **Partial; not accepted** |
| Caller/data ownership | Static maps and selected adapters exist; authentic upstream caller lifecycle and data-owner wiring are not present/verified in DEX | **Partial / not met** |
| License/SBOM | Task 019 manual inventory partial; APK lacks GPL/HtmlUnit notices; native libarchive license unresolved; machine-readable SBOM absent | **Not met** |
| Reproducibility | Task 018 required temporary manual staging of the pinned HtmlUnit JAR; no clean reproducible build or stable artifact bundle | **Not met** |
| Behavioral parity | No end-to-end upstream source execution or differential behavior suite established | **Not established** |

**Decision:** Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**. A successful assemble is now explicitly bounded by the duplicate DEX definitions and missing authentic upstream runtime classes. The next technical blocker is to define one canonical source owner for the duplicated rule/Gson classes and a reviewed path for the missing authentic runtime closure; no source-set or production changes are authorized by this reconciliation.


## 4.21 Runtime-3.0 Stage-0 — canonical source ownership and authentic runtime closure plan

- **Task ID:** `R3-S0-SOURCE-OWNERSHIP-CLOSURE-PLAN-021`
- **Status:** registered; not started.
- **Start branch HEAD:** `534e18a6cb95f5f98b0806039a15a1057a469c9f`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** resolve the next Stage-0 architecture blocker exposed by Task 020: identify one canonical owner for all 38 duplicated DEX class definitions (seven upstream rule-model families and eight Gson helper families, including generated/nested classes), and produce a reviewed source/dependency/caller closure plan for the absent authentic Legado runtime declarations. This is a read-only design/evidence task; it does not authorize source-set or production changes.
- **Allowed repository files:** this overview and `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` only. Source/build declarations and callers may be inspected read-only at the current Badcat source tree and pinned upstream SHA. Temporary analysis output may be kept under `/tmp`.
- **Dependencies:** Task 015 architecture decision (audit §24.71); Task 016 compiled class/JVM ABI inventory (audit §24.75.1); Task 018 APK packaging evidence (audit §24.77.1); Task 019 provenance/license inventory (audit §24.78.1); Task 020 DEX duplicate/missing-class evidence (audit §24.79.1–§24.79.2); fixed upstream SHA.
- **Inspection boundary:**
  1. Enumerate the exact 38 duplicated DEX class names and map each to its source file(s), Gradle source-set inclusion(s), producing module(s), and class-file hashes. Distinguish top-level declarations from generated Companion/Creator/synthetic classes.
  2. Trace every production/test/build reference to the duplicated rule-model and Gson helper families; identify which module currently consumes each family and whether app-local copies are required by app-only callers.
  3. Compare candidate canonical ownership options against the selected Runtime-3.0 direction (authentic core in `:legado-runtime`, Badcat UI/platform adapters in `:app`); document compile-time dependency implications and any required facade direction without assuming a source-set edit is safe.
  4. Build a pinned-upstream source-closure plan for the absent authentic `BaseSource`, `BookSource`, `BookChapter`, `AnalyzeRule`, `AnalyzeUrl`, `JsExtensions`/inherited extensions, `SharedJsScope` and `JsSourceEngine` declarations. For each, record direct/transitive imports, real BookSource callers, Android/Room/UI dependencies, required typed Host Ports, and whether the dependency is core, platform adapter, or excluded product UI.
  5. Identify source groups that must remain single-owner and those requiring typed adapters; record unresolved dependency/Gradle evidence as unknown rather than guessing.
- **Acceptance:** complete duplicate-name-to-source/module matrix covering all 38 DEX definitions; caller/reference map for each top-level family; one recommended canonical owner with explicit rationale and migration sequencing; authentic runtime class/source-closure matrix with pinned paths and dependency classes; typed Host Port and Badcat shell boundary; risks, unknowns, validation tasks, and stop conditions. Recommendation must preserve upstream behavior and avoid shadow DTOs, string-map substitutes, no-op stubs, duplicate class definitions, and Legado UI/Reader migration.
- **Exclusions:** no source, test, Gradle, source-set, manifest, dependency, workflow, license/notice, schema, database, UI or Reader changes; no build/assemble/test/device/CI/Actions; no tool installation or system/network changes; no Stage-1 authorization; no claim of complete compatibility or runtime behavior.
- **Next:** after this read-only plan is reviewed, register a separate implementation/remediation task with exact files, callers, focused duplicate-class/ABI tests, source-closure acceptance and reproducible build requirements. Do not modify production files under Task 021.


### 4.21.1 Task 021 result — canonical source ownership and runtime closure plan

- **Status:** complete as a bounded read-only design/evidence task; no production remediation authorized.
- **Identity:** registered at `534e18a6cb95f5f98b0806039a15a1057a469c9f`; source inspection used Badcat `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343` and pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`. Compare confirms only the two allowed docs paths changed between the source snapshot and registered branch state.
- **Duplicate ownership:** all 38 DEX duplicate names map to seven rule-model source files plus `GsonExtensions.kt`, each compiled from both `:app` default sources and `:legado-runtime`'s injected pinned source set. The eight source files are byte-identical to upstream. All 29 paired pre-D8 class files have identical `javap -p -s` output; nine additional names are D8-generated synthetic lambdas. This is a confirmed duplicate packaging/source-ownership anomaly, not a proven runtime crash.
- **Caller finding:** bounded search found no app production caller to the seven duplicated model types/Gson helpers outside those source files; app tests use them and app already depends on `:legado-runtime`. `:integration-contract`'s pinned parser source set has no direct imports of these model classes.
- **Recommendation:** `:legado-runtime` should be the single canonical owner of the seven rule models and Gson extensions. Add exact upstream `RowUi`, `ExploreKind` and `FlexChildStyle` to the same ownership review because BaseSource/LoginUiV2/BookSourceExtensions use them; keep Badcat screens and UI controllers in `:app`.
- **Authentic closure:** BaseSource, BookSource, Book, BookChapter, AnalyzeRule, AnalyzeUrl, JsExtensions/inherited APIs, SharedJsScope and JsSourceEngine form a coupled source/runtime closure. They cross Room/Parcelable, DB helpers, HTTP/Cookie, WebView/browser, cache, crypto, file/archive, coroutine and product callback boundaries. These require typed Host Ports; parser presence alone is not caller parity. See audit §24.80.1 for the source/caller/dependency matrix.
- **Boundary:** `:legado-runtime` must not depend on `:app`; Badcat UI/platform implementations stay in app, typed contracts in `:integration-contract`, Rhino in `:legado-rhino`, and the probe module remains non-production. The proposed owner/direction is a plan only; no source-set or module-boundary change was made.
- **Validation:** read-only grep/source/build inspection, SHA-256 of source/class files, and `javap -p -s` comparison. No build, test, CI, device run, source/configuration/notice/schema/UI change or process termination.
- **Disposition:** Task 021 complete as a design slice; actual duplicate removal, full authentic source closure, production Host Port wiring, exact Gradle dependency closure, ABI/runtime parity and reproducible packaging remain open. Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full compatibility remains **NOT ESTABLISHED**.
- **Next:** register a separate implementation/remediation task before changing app/runtime source sets. Include all eight duplicate sources, the three adjacent models, app tests/callers, dependency-cycle proof, duplicate-class/ABI checks and a reproducible APK/DEX verification. Continue the full runtime closure as a separate explicit Stage-0 gate; do not start Stage-1.

### 4.22 Runtime-3.0 Stage-0 technical task registration — authentic model-to-storage dependency boundary

- **Task ID:** `R3-S0-MODEL-STORAGE-CLOSURE-022`
- **Status:** registered; not started.
- **Start branch HEAD:** `eb648ab0dff8880014dfd24e96b2dedfc6b47ce6`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Goal:** extend, not repeat, the existing BookSource and Book/BookChapter field/schema inventories (§§24.51–24.52) by tracing the exact pinned source dependency boundary from authentic BookSource/BaseSource, Book/BaseBook, BookChapter and RuleDataInterface into Room annotations/converters/DAOs/database registration, large-variable persistence and app/config/UI helpers. Separate the behavior-bearing model contract from storage implementations and unrelated Legado product database/UI dependencies. Identify the minimum typed Host Ports required to preserve upstream behavior without importing the whole Legado AppDatabase or creating a second Badcat data authority.
- **Allowed repository files:** this overview and `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` only. Pinned upstream and current Badcat source/build declarations may be read-only inspected; temporary reports under `/tmp` are allowed.
- **Dependencies:** Task 021 and audit §24.80.1; prior BookSource model/schema inventory §24.51; Book/BookChapter/ReadConfig and variable contract §§24.49/24.52; Cache storage semantics §24.53; core caller and module boundary §§24.58–24.71. Do not re-inventory fields already recorded in §§24.51–24.52.
- **Inspection boundary:**
  1. Starting from the authentic pinned BookSource/BaseSource, Book/BaseBook, BookChapter and RuleDataInterface declarations, enumerate direct imports and methods that cross persistence/config/file/network/UI boundaries.
  2. Trace every Room annotation, TypeConverter, DAO, database entity/view registration and migration/schema reference required by these models. Distinguish entity compile-time dependencies from runtime DAO/service calls; do not infer that Room requires the entire upstream AppDatabase.
  3. Trace BookChapter/RuleData variable reads/writes and large-variable storage to exact upstream helper/DAO/cache owners; map source/book/chapter keys, cleanup, transaction and coroutine semantics already known only where they affect this boundary.
  4. Inspect model-only, persistence-only, Android platform and Legado product-UI dependencies separately; identify which can be kept authentic, which require typed Badcat Host Ports, and which are not justified by actual BookSource callers.
  5. Compare the pinned dependency boundary with current Badcat modules and existing Host Port declarations. State any module-cycle/Gradle/variant question as unresolved unless directly proven from declarations or existing reports.
- **Acceptance:** path-backed dependency/caller matrix for the four model roots; exact Room entity/converter/DAO/database registration closure; explicit model-vs-storage-vs-platform-vs-product-UI classification; typed Host Port inventory for every required storage/config/file/UI effect; clear decision whether the authentic model sources can be reused without the whole AppDatabase; open questions and validation plan. Preserve exact upstream identity, field/default/null/serialization, RuleData scopes, `(bookUrl,index)`/chapter URL semantics, cleanup and transaction behavior. No shadow DTO or generic Map bridge.
- **Exclusions:** no source/test/Gradle/source-set/manifest/dependency/workflow/license/notice/schema/database/UI/Reader changes; no build/assemble/test/device/CI/Actions or dependency resolution; no tool installation, system/network change or process termination; no schema freeze, data migration, Stage-1 authorization or complete compatibility claim.
- **Stop conditions:** source snapshot or upstream pin mismatch; inability to inspect a required declaration; evidence requiring a build/dependency resolution; ambiguous caller reachability. Record the unresolved edge instead of guessing or expanding scope.
- **Next:** use the resulting closure matrix to define a separately registered architecture gate/remediation plan. Do not change source ownership, import AppDatabase or migrate data under Task 022.

### 4.22.1 Task 022 result — authentic model and storage dependency boundary

- **Status:** complete as a bounded read-only source/dependency audit; no production remediation authorized.
- **Identity:** Task 022 registered at `eb648ab0dff8880014dfd24e96b2dedfc6b47ce6`; registration commit `8256475d79beb87180bc687a932b664362e7633e`. Read-only runner Badcat snapshot `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`; upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Compare to current branch shows only the two allowed docs paths changed; runner checkout clean.
- **New closure evidence:** BookSource has six rule converter pairs and no direct `appDb` call; BaseSource is coupled to Rhino/HTTP/Cookie/cache/crypto/login/shared scope/coroutines; Book and BookChapter have direct DAO/global reader/config/replacement side effects; BaseBook/BookChapter big variables use RuleBigDataHelp with the exact 10,000-character inline threshold and MD5 file namespace.
- **Room boundary:** BookSource/Book/BookChapter entities and converters do not by themselves require the entire upstream AppDatabase. BookChapter FK requires Book; authentic SearchBook is used by WebBook/BookList/JsSourceBook/JsSourceMarshaller and has a BookSource FK; BookSourceCheckState and BookSourcePart support source check-state/catalog projection. Upstream AppDatabase v113 registers 26 entities plus one view, including unrelated product domains; no evidence justifies importing all of them.
- **Host Port gap:** existing RuntimeHostPort declares browser/WebView/verification/UI/product-event ports but no typed BookSource/Book/SearchBook/BookChapter repository, transaction, ReadConfig or large-variable storage port. Existing SourceExecutionContext is identity-only for source data, not the authentic mutable model caller context.
- **Recommendation:** keep authentic model identities/serialization/rule semantics under one runtime owner, and adapt persistence/config/file/replacement/UI side effects through typed Badcat Host Ports. Do not import whole AppDatabase or create a second authoritative store. Exact minimum Room subset, DAO replacement, module graph, transaction parity and runtime behavior remain NOT ESTABLISHED.
- **Validation:** source/build declaration and caller inspection with `find`/`grep`/`sed`/Python; no build, test, dependency resolution, device run, CI, source/build/schema/database/UI/notice change or tool installation.
- **Disposition:** Task 022 complete as a source-only evidence slice; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** register a separate typed model/storage Host Port contract task before editing model side effects or choosing persistence. Include BookSource/SearchBook/Book/BookChapter identity, check-state revisions, transaction/cascade/cleanup, RuleData large values and ReadConfig while preserving Badcat data ownership and excluding Legado product UI.

### 4.23 Runtime-3.0 Stage-0 technical task registration — typed model and storage Host Port contract

- **Task ID:** `R3-S0-TYPED-MODEL-STORAGE-PORT-CONTRACT-023`
- **Status:** registered; not started.
- **Start HEAD:** `b43bcba6b9f7735d2d1989d96c1d8b3a327434a9`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Goal:** convert Task 022's model/storage dependency evidence into a concrete, typed, caller-oriented Host Port contract proposal. Specify exact model identity and lifecycle crossing points for BookSource, SearchBook, Book/BaseBook, BookChapter, ReadConfig and RuleData large variables; define source-check state, transaction/batch, cascade/cleanup and UI/config/replacement effects without choosing a database or implementing adapters.
- **Allowed repository files:** this overview and `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` only. Existing Badcat and pinned upstream source/build declarations may be read-only inspected; temporary reports under `/tmp` are allowed.
- **Dependencies:** Task 021/audit §24.80.1 and Task 022/audit §24.81.1; invocation context §24.70; Host Port and module boundary evidence §§24.71 and 24.80; prior model/schema inventories §§24.49–24.53. Do not repeat those inventories.
- **Inspection boundary:**
  1. Trace all existing Badcat BookSource/Book/BookChapter/ReadConfig/repository/database/cache/config/replacement interfaces and their production callers. Record whether each is a canonical owner, read projection, cache or UI-only helper.
  2. Trace upstream method/caller crossing points for source import/update/delete/check, SearchBook result merge, Book save/delete, BookChapter update/list/lookup, RuleData inline/big storage, ReadConfig, replacement rule and user notifications. Preserve exact types, null/default/error, coroutine/cancellation, ordering, transaction and identity semantics where evidenced.
  3. Propose narrow typed ports grouped by domain, including method signatures or Kotlin-like contract sketches, explicit input/output/result/error types and ownership. Avoid generic Map/Any bridges and avoid moving UI or database implementation into the runtime.
  4. Map each port to existing Badcat owner/candidate adapter and identify missing implementations, module direction/cycle risks, and whether an authentic upstream method requires a fork/adapter rather than direct reuse.
  5. Explicitly distinguish a contract proposal from a production implementation; do not assert that declarations are wired or that a data-owner decision/schema has been accepted.
- **Acceptance:** caller-to-port matrix with exact source paths; typed Kotlin contract sketch for every required operation; explicit single-owner/read/write/transaction/cache invalidation responsibilities; identity and lifecycle guarantees; exact unresolved decisions and focused contract/architecture/differential tests required before implementation. The result must be sufficient to register a separately scoped implementation task without guessing.
- **Exclusions:** no source/test/Gradle/source-set/manifest/dependency/workflow/license/notice/schema/database/UI/Reader changes; no build/assemble/test/device/CI/Actions or dependency resolution; no database choice, schema freeze, data migration, dual-write, Stage-1 authorization or complete compatibility claim; no import of Legado AppDatabase or product UI.
- **Stop conditions:** pinned source or branch snapshot mismatch; incomplete caller evidence; inability to identify the current Badcat data owner; any requirement for build/dependency resolution. Record unresolved edges rather than guessing.
- **Next:** after contract review, register a separate implementation/PoC task with explicit data-owner choice and no-cycle module proof. Do not implement ports or modify source ownership under Task 023.

### 4.23.1 Task 023 result — typed model/storage Host Port contract proposal

- **Status:** complete as documentation-only contract proposal; no implementation authorization.
- **Identity:** registration HEAD `b43bcba6b9f7735d2d1989d96c1d8b3a327434a9`; registration commit `eddc76878579bdab762a2dc247854801acf9950e`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Current owner findings:** `FileBookSourceCatalog` is an AtomicFile JSON source catalog but returns host DTOs; `BadcatReadingStateRepository` owns progress/bookmarks/history; `FileChapterContentCache` owns parsed content cache and fenced writes; `FileReplaceRuleCatalog` owns replacement JSON. No current Badcat Book/BookChapter repository, authentic SearchBook bridge or RuleData big-variable store was found in inspected production source.
- **Contract proposal:** typed BookSourceStore, BookStore, BookChapterStore, RuleVariableStore, RuntimeConfigPort, ReplacementRulePort and RuntimeNotificationPort using pinned upstream model types; SearchBook stays a transient authentic result projected to Badcat UI DTOs. Keep RuleDataInterface's inline threshold in upstream code; do not conflate RuleBigDataHelp with parsed chapter cache.
- **Module placement:** model-typed interfaces should live beside authentic model types in `:legado-runtime` (or a future Android-compatible runtime-contract module); `:app` implements them; `:legado-runtime` never depends on `:app`. Keep `integration-contract` model-neutral to avoid a runtime↔contract dependency cycle. This is a proposal, not a proven buildable graph.
- **Single owner:** preserve current Badcat progress and parsed chapter cache owners; source catalog requires an explicit parity/migration decision; Book/Chapter durable owner remains undecided; replacement JSON is a candidate but scope parity is unproven; large RuleData storage requires a new typed adapter.
- **Evidence:** audit §24.82.1 contains path-backed caller/owner matrix, proposed Kotlin-like signatures, transaction/identity semantics, module graph constraints and required focused tests.
- **Validation:** read-only inspection of existing source/contracts/callers; no build/test/device/CI/dependency resolution; no source/build/schema/database/UI changes.
- **Disposition:** Task 023 complete as contract design only. Book/Chapter storage owner, minimum persistence strategy, transaction/delete semantics, global config ownership, production wiring and build/module-cycle proof remain NOT ESTABLISHED. Stage-0 remains `in_progress / not accepted`; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** register Task 024 architecture decision/implementation-plan review before any production source or Gradle changes.


## 4.24 Runtime-3.0 Stage-0 — architecture decision and implementation-plan review

- **Task ID:** `R3-S0-ARCHITECTURE-DECISION-REVIEW-024`
- **Status:** registered; not started.
- **Start branch HEAD:** `802ceb9afcc7fc2afeea07721774a766a58ba0fb`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Goal:** reconcile the Task 020 DEX/source-ownership blocker with Tasks 021–023's authentic runtime closure, model/storage boundary and typed Host Port proposal. Produce a bounded architecture decision and implementation plan: one canonical source owner for each model/data domain, runtime-owned location for model-typed ports, module dependency direction, Book/BookChapter transaction and deletion lifecycle, and the minimum storage boundary. Distinguish logical ownership decisions from physical schema/API decisions that remain unproven.
- **Allowed repository files:** this overview and `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` only. Use existing Task 020–023 evidence; read-only source/build declarations only if a specific decision cannot be resolved from those records. No local stale checkout may be treated as the current branch snapshot.
- **Dependencies:** overview §§4.20.1–4.23.1; audit §§24.79.1–24.82.1; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Review questions:** (1) resolve the eight duplicate source files and adjacent model ownership; (2) separate authentic runtime model identity from Badcat UI DTO projections; (3) assign one logical owner to BookSource, SearchBook, Book, BookChapter, progress, parsed content cache, RuleData big values, replacement rules and config; (4) define the runtime/app/integration-contract/Rhino module graph without cycles; (5) specify transaction, cascade, active-reader detach and progress snapshot/restore semantics; (6) identify the minimum justified storage set without importing the full upstream AppDatabase or freezing an unproven schema; (7) keep missing BaseSource/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine closure as an explicit Stage-0 gate.
- **Acceptance:** evidence-backed ownership matrix; module graph with permitted dependency arrows; explicit Book/Chapter write/delete transaction sequence and rollback boundary; minimum storage recommendation and exclusions; duplicate-class remediation path; list of unresolved questions and separately scoped implementation tasks; explicit Stage-0/Stage-1 GO/NO-GO. Do not label a proposal as implemented or runtime-validated.
- **Exclusions:** no production source, test, Gradle/source-set, dependency, manifest, schema/database, UI/Reader, notice/license, workflow/CI, APK or device changes/runs; no database/schema freeze, data migration, dual-write, source-set remediation or Stage-1 authorization.
- **Stop conditions:** conflicting evidence, missing caller/owner proof, or a decision requiring new builds/dependency resolution. Record a conditional recommendation and blocker rather than guessing.
- **Next:** if the review yields a viable boundary, register separately scoped source-ownership and storage/Host Port implementation PoCs with exact files, callers, contract tests and rollback criteria. Do not implement under Task 024.

### 4.24.1 Task 024 result — Runtime-3.0 ownership and minimum-boundary decision

**Identity and evidence boundary**

- Task 024 registered at start HEAD `802ceb9afcc7fc2afeea07721774a766a58ba0fb`; overview registration commit `c4cc281b5fc338fce4c0e97e3bcc416e3d80299e`; audit registration commit/current start for this review `062c07e85658b950d49dcd2f3229981265b6883d`. Branch: `integration/legado-upstream-runtime`.
- Pinned behavior baseline: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- This review used the already-recorded bounded evidence in §§4.20.1–4.23.1 and audit §§24.79.1–24.82.1. The old runner checkout remains detached at source snapshot `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343`; it was not treated as the current branch HEAD and no runner operation, source/build inspection, build, test, dependency resolution, CI or device execution was needed.
- Documentation-only result. No production/test/Gradle/source-set/dependency/manifest/schema/database/UI/Reader/license/notice/workflow/APK changes.

**Architecture decision — logical ownership**

| Model/data domain | Single logical owner decision | Runtime and Badcat boundary | Evidence / remaining condition |
|---|---|---|---|
| Pinned rule models (seven rule families) and Gson extensions | `:legado-runtime` is the sole canonical source/compile owner | `:app` consumes the authentic upstream types through its existing runtime dependency; no app-local duplicate declarations | Task 020/021 maps all 38 duplicate DEX names to the seven rule files plus GsonExtensions; no app production caller requires a second copy. Removal is a separate implementation task with app-test and DEX checks. |
| Adjacent source-contract models `RowUi`, `ExploreKind`, `FlexChildStyle` | `:legado-runtime` | Preserve exact pinned types; Badcat owns rendering/forms/screens in `:app` | Task 021 found exact upstream copies and real BaseSource/LoginUiV2/BookSourceExtensions callers. Flexbox/Android dependencies require explicit dependency closure; do not import Legado screens. |
| Authentic `BaseSource`, `BookSource`, `BaseBook`, `Book`, `BookChapter`, `SearchBook`, `AnalyzeRule`, `AnalyzeUrl`, `JsExtensions`, `SharedJsScope`, `JsSourceEngine` | `:legado-runtime` owns the authentic declarations and their source-visible behavior | Runtime passes authentic objects; Badcat DTOs are one-way UI projections only. Android/Room/HTTP/Cookie/WebView/cache/config/crypto/file/coroutine/UI effects cross typed ports | This is the target ownership, not current implementation. Full transitive closure, reflection/script reachability and buildable module closure remain NOT ESTABLISHED. |
| BookSource catalog and check state | One Badcat SourceRepository aggregate is the sole durable owner after migration | Runtime uses authentic BookSource through typed store; catalog UI/import/export remains Badcat | Current FileBookSourceCatalog is the only evidenced catalog owner, but it lacks authentic typed models and check-state transactions. Recommended target storage is a minimal Room-backed repository; migration and parity are not implemented. |
| SearchBook results | Runtime invocation scope; transient by default | Preserve authentic SearchBook and origin while projecting to Badcat search/detail DTOs | No durable SearchBook owner is justified by current caller evidence. If a real pinned caller requires durable search-result storage, register a separate evidence-backed extension; do not persist/merge into Book implicitly. |
| Book and BookChapter metadata/TOC | One Badcat BookRepository/ChapterRepository backed by the same minimal runtime-data store | Runtime owns model semantics; Badcat owns repository implementation and UI projection | No current durable Book/Chapter repository exists. Recommend Room tables for Book and BookChapter with pinned keys/index/FK; exact schema, converters and caller semantics remain open. |
| Reader progress, bookmarks, history | Existing BadcatReadingStateRepository remains sole owner | Runtime accesses through a typed adapter; no second upstream progress writer | Existing SharedPreferences authority remains. Do not move it into Room or duplicate it during this architecture task. |
| Parsed chapter content cache | Existing FileChapterContentCache remains sole owner | Runtime consumes a separate cache port | It is not RuleBigDataHelp and must not be reused for RuleData variables. Preserve its current version-fenced AtomicFile semantics. |
| RuleData large values | One new Badcat RuleVariableStore adapter, filesystem-backed initially | Authentic RuleDataInterface keeps inline/10,000-character/null semantics; typed port supplies only big-value backing | Preserve MD5 namespaces, bookUrl marker, synchronized access, null deletion and cleanup. RSS storage remains outside this book-runtime boundary unless a real BookSource caller proves otherwise. |
| Replacement rules | Existing FileReplaceRuleCatalog remains the sole current owner pending parity | Runtime uses a typed replacement port; Badcat owns editor/import/export UI | Exact pinned scope/order/target/timeout-disable and BookChapter title-normalization parity is unproven; do not claim it is a final compatible owner until differential tests pass. |
| Config | Split ownership: Book.readConfig belongs to the Book record; global source/runtime config belongs to one Badcat host config repository; Reader presentation preferences remain Badcat UI-owned | Runtime receives separate typed per-book and global-config ports | Never conflate Book.readConfig, global ReadBookConfig and Badcat reader preferences. Exact global config field list/serialization owner remains open. |
| Runtime notifications and product actions | Badcat host UI/event services | Typed callback ports only; no Activity/View retained by runtime | Notification failure is distinct from repository commit; preserve cancellation and failure outcomes. |

**Minimum justified storage boundary**

Recommend a dedicated, Badcat-owned Room database boundary for authentic runtime model metadata, not the upstream 26-entity AppDatabase and not an unproven schema freeze. The smallest currently justified relational set is:

1. `book_sources` — authentic BookSource identity and complete rule/config payload, keyed by `bookSourceUrl`.
2. `book_source_check_states` — source check-state keyed/related to BookSource with cascade and transactional begin/complete semantics.
3. `books` — authentic Book identity keyed by `bookUrl`, preserving the pinned unique `(name, author)` contract and typed ReadConfig converter.
4. `chapters` — authentic BookChapter with composite PK `(url, bookUrl)`, unique `(bookUrl, index)`, and FK cascade to Book.

A small host deletion-journal/outbox record is recommended if Book deletion spans Room plus SharedPreferences/filesystem cleanup, so post-commit cleanup can be retried after process death. Its exact representation is a PoC decision, not an approved schema. Room is recommended because the pinned model contracts already expose Room identity/index/FK semantics and chapter/book atomicity; this recommendation does not authorize adding Room now.

Explicitly exclude the upstream AppDatabase registration, unrelated bookshelf groups/memos/highlights/RSS/TTS/audio/video/server entities and product views/DAOs unless a traced BookSource execution caller proves a dependency. Do not include parsed body cache, progress, bookmarks/history, RuleData files or replacement rules in these four model tables. No database migration, schema version or table DDL is frozen by Task 024.

**Module graph and ownership direction**

```text
:app
 ├──> :legado-runtime
 ├──> :integration-contract
 └──> :legado-rhino (direct only where app platform wiring needs it)

:legado-runtime
 ├──> :integration-contract   (model-neutral invocation/platform contracts only)
 └──> :legado-rhino           (authentic Rhino engine/security implementation)

:integration-contract  -X-> :legado-runtime model types
:legado-runtime        -X-> :app
:legado-rhino          -X-> :app / product UI
:legado-runtime-poc    -X-> production dependency graph
```

Model-typed persistence/config/replacement/notification interfaces must live beside the authentic model declarations in `:legado-runtime` (or a future Android-compatible runtime-contract submodule that does not create a cycle). The existing `:integration-contract` remains Kotlin/JVM and model-neutral; it may carry invocation identity, cancellation and generic browser/UI ports but must not import runtime Android/Room/Parcelable model types if Runtime consumes it. `:app` implements runtime-owned typed ports. The graph is a logical recommendation only; exact Gradle variants, transitive dependencies and no-cycle compilation remain unproven.

**Book / BookChapter transaction and deletion protocol**

- **Book write:** load/retain the authentic Book object; validate `bookUrl` and the pinned unique `(name,author)` constraint; write Book and its typed ReadConfig in one repository transaction. Do not create a second Book DTO authority. A failed transaction leaves the previous Book/readConfig unchanged.
- **Chapter batch write:** acquire a per-book write fence; validate every row belongs to the requested `bookUrl`; perform the batch in one Room transaction while preserving PK `(url,bookUrl)`, unique `(bookUrl,index)`, ordering and FK. Apply the exact pinned conflict/replace policy only after the source caller audit; do not invent URL-only matching. Publish cache content only after the corresponding chapter/version fence is current.
- **Book delete prepare:** acquire the per-book lifecycle lock; stop accepting new chapter writes and cancel/quiesce active source/reader jobs; ask the Badcat reader lifecycle port to detach or pause and capture the current progress/bookmark/history snapshot. Do not clear the existing progress owner before the durable delete transaction commits.
- **Book delete commit:** in one Room transaction, record a pending cleanup journal (including the identity and the captured progress snapshot/reference) and delete the Book; the BookChapter FK cascade removes its chapter rows. Any failure before commit rolls back the database mutation and leaves progress/cache/variables available; the reader can be resumed from the snapshot.
- **Post-commit cleanup:** idempotently finalize reader detach, clear only the deleted book's Badcat progress/bookmark/history entries, invalidate its parsed chapter cache, and remove its RuleData big-value namespace. Mark the journal complete only after all cleanup steps succeed. A crash/failure after DB commit is a pending cleanup, not a database rollback; replay the journal on next startup. Keep the record until cleanup succeeds.
- **Source delete/check:** delete BookSource and its check-state in one repository transaction; after commit invalidate live runtime instances and source-scoped caches. Stale check completions must be rejected by a host revision/lease if required by the caller contract; do not claim the lease is an existing upstream token.
- This protocol is a target contract to validate with failure injection and restart tests. It does not claim current behavior or authorize implementation. Exact progress snapshot format and whether reader detach can be safely resumed are open PoC questions.

**Duplicate-class remediation path**

1. In a separately registered source-ownership task, make the seven rule files and GsonExtensions compile only from `:legado-runtime`; remove the redundant app source copies only after verifying all app production/test imports and test compile behavior.
2. Bring exact `RowUi`, `ExploreKind`, `FlexChildStyle` declarations under the same runtime owner when the authentic caller closure is integrated; keep Badcat rendering in app.
3. Add a static duplicate-FQCN guard at module/DEX boundary; require zero duplicate class definitions in the rebuilt APK and compare public JVM descriptors/serialized model fixtures before and after. Do not infer safety from the 29 matching `javap` reports alone.
4. Treat this as a packaging ownership fix only. It does not supply the missing BaseSource/BookSource/BookChapter/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine source closure.

**Separate implementation/verification tasks required**

- **Task 025 — canonical rule/model source ownership PoC:** exact eight duplicate source removals from app ownership; adjacent three model ownership review; app test/caller migration; Gradle no-cycle and duplicate-FQCN guard; exact APK/DEX zero-duplicate check. No broader runtime source closure bundled into this task.
- **Task 026 — authentic runtime source-closure PoC:** bring in the minimal real BookSource/BaseSource/Book/BaseBook/BookChapter/SearchBook/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine caller closure from the pinned SHA; typed ports for every platform side effect; no shadow DTO/no-op; exact symbol/caller/API and dependency closure; compile/runtime boundary proof. Keep Legado UI/Reader excluded.
- **Task 027 — minimum storage and typed Host Port PoC:** only after authentic model closure is buildable, implement the minimal Room repository and RuleVariableStore/config/replacement adapters, progress/cache single-owner bridges, transaction/delete journal and migration dry-run/rollback/restart tests. Do not dual-write or migrate user data before a separately accepted migration plan.
- These are proposed task boundaries, not registered implementation authorization. No implementation starts under Task 024.

**Unresolved blockers and gate decision**

- Authentic source closure and caller parity for BaseSource/BookSource/Book/BookChapter/SearchBook/AnalyzeRule/AnalyzeUrl/JsExtensions/inherited groups/SharedJsScope/JsSourceEngine remain NOT ESTABLISHED.
- Exact Gradle dependency/variant closure, Android/Room converters and Flexbox dependency closure, reflection/script-visible reachability, no-cycle compile proof and reproducible packaging remain NOT ESTABLISHED.
- SearchBook durable use, global ReadBookConfig field ownership, replacement-rule parity, BookChapter batch conflict policy, progress snapshot/restore semantics, deletion-journal schema and BookSource file-to-Room migration/rollback require focused PoCs.
- License/SBOM, reproducibility and behavioral differential gates remain open per §4.20.2. The old successful assemble remains bounded evidence only; the 38 duplicate DEX definitions and missing authentic runtime classes are not repaired.
- **Task 024 disposition:** complete as a bounded logical architecture decision and implementation plan. No source/build/test/schema/database/UI changes; no build/test/CI/device/dependency resolution performed.
- **Stage-0:** `in_progress / not accepted`. **Stage-1:** **NO-GO**. Complete Legado compatibility: **NOT ESTABLISHED**. No release readiness claim.
- **Next:** separately preregister Task 025 source ownership remediation and Task 026 authentic source-closure PoC; do not begin storage implementation or Stage-1 until authentic closure and its module boundary are proven.


## 4.25 Runtime-3.0 Stage-0 — canonical rule/model source ownership remediation PoC

- **Task ID:** `R3-S0-CANONICAL-MODEL-SOURCE-OWNERSHIP-025`
- **Status:** completed; implementation committed and focused build/test/duplicate-class verification passed on 2026-11-25. CI/Actions were intentionally not run per task exclusion.
- **Registration branch / start HEAD:** `926afed48e1f0a41f1a4722065e795a905aac75f`; branch `integration/legado-upstream-runtime`.
- **Pinned upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Goal:** implement the narrow Task 024 ownership decision for the duplicate rule-model/Gson source family. Establish one compiler owner for the seven pinned rule models and `GsonExtensions.kt`, retain app callers through the existing `:app -> :legado-runtime` dependency, and verify no module cycle or duplicate FQCN remains. Review the adjacent `RowUi.kt`, `ExploreKind.kt`, and `FlexChildStyle.kt` contracts and move them only if their exact pinned dependencies are already satisfied without importing Legado product UI or adding an unreviewed dependency.
- **Primary allowed source changes:** delete only these eight redundant app-owned source copies after caller review:
  - `app/src/main/java/io/legado/app/data/entities/rule/BookListRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/BookInfoRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/ContentRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/ExploreRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/ReviewRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/SearchRule.kt`
  - `app/src/main/java/io/legado/app/data/entities/rule/TocRule.kt`
  - `app/src/main/java/io/legado/app/utils/GsonExtensions.kt`
- **Conditional adjacent-model scope:** `app/src/main/java/io/legado/app/data/entities/rule/RowUi.kt`, `ExploreKind.kt`, and `FlexChildStyle.kt` may be moved to the runtime owner only after source/caller/dependency inspection proves the existing runtime module can compile them without a new unreviewed dependency or any Badcat UI migration. If not, leave them untouched and record the exact blocker.
- **Build/test/guard scope:** inspect existing app tests and build scripts; only edit exact test/build files after their paths and reason are recorded in a Task 025 registration addendum before modification. Add a focused duplicate-FQCN guard if it can be implemented without CI/workflow changes. No workflow/Actions/CI edits or executions.
- **Dependencies:** Task 020 DEX duplicate inventory (§24.79.1); Task 021 source/caller ownership map (§24.80.1); Task 024 canonical ownership and module-direction decision (§24.83.1); fixed upstream SHA.
- **Required inspection:** verify branch/HEAD and clean worktree; confirm exact file hashes against the pinned upstream; trace app production and test imports; confirm `:app` already consumes `:legado-runtime`; inspect runtime source-set declarations and adjacent model dependencies; do not use the stale detached runner snapshot as current branch evidence.
- **Acceptance:** all eight duplicate app source copies removed or a path-specific stop reason recorded; app production/test references resolve to the runtime-owned declarations; runtime/app dependency graph has no cycle; focused compile/test evidence recorded; a duplicate-FQCN check exists and reports zero duplicate definitions, with exact APK/DEX evidence if a build can be run safely on an exact-HEAD checkout. A build or test not executed must remain NOT ESTABLISHED.
- **Exclusions:** no Task 026 authentic runtime source closure; no BaseSource/BookSource/Book/BookChapter/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine migration; no Room/schema/database/data migration; no dual-write; no product UI/Reader changes; no dependency upgrade; no CI/Actions/workflow changes or runs; no release/compatibility claim; no Stage-1 authorization.
- **Stop conditions:** missing/ambiguous caller evidence; adjacent model requiring unreviewed Android/Flexbox dependency; app test failure requiring broader product changes; Gradle cycle; inability to obtain exact current-HEAD checkout; or build-runner instability. Stop and record rather than widening the task.
- **Next:** after Task 025 is complete, register Task 026 for the authentic runtime source/caller closure. Task 027 storage implementation remains blocked until that closure is buildable.


**Task 025 inspection addendum (before any source/build edit)**

- Exact current-HEAD app source copies were fetched and compared byte-for-byte with `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: all seven rule files and `GsonExtensions.kt` are identical (same Git blob SHA for each pair). No local-only behavior will be lost by deleting these app copies.
- Existing app test caller: `app/src/test/kotlin/io/legado/app/utils/LegadoGsonCompatibilityTest.kt`. It imports all six concrete rule types and exercises `GSON`/`INITIAL_GSON`; it will remain unchanged and serve as a focused compatibility test. The app already declares `implementation(project(":legado-runtime"))`, and runtime already compiles the eight pinned upstream files.
- Task 021's path-backed caller audit found no app production caller to these duplicate declarations outside their own files; app tests are the identified consumers. This is cross-checked against the current branch's unchanged source/build tree (the current branch differs from source snapshot `4c9cf8ca41a29fcfacdb17fb3ec1d66d4b451343` only in the two registered documentation files).
- **Additional exact allowed build path:** `app/build.gradle.kts`, solely to add a standalone `verifyNoDuplicatePinnedLegadoRuleClasses` task. It will inspect the Android `debugRuntimeClasspath` class-JAR view plus app Debug class outputs, require exactly one definition for the seven rule model classes and the five top-level Gson helper classes, and fail on missing or duplicate definitions. It will not be wired into CI/workflows or run automatically as part of unrelated tasks.
- The adjacent `RowUi.kt`, `ExploreKind.kt`, and `FlexChildStyle.kt` are **not moved in Task 025**: `FlexChildStyle` imports Android View/Flexbox and `:legado-runtime` does not currently declare the app's Flexbox dependency. They remain in app until Task 026 source-closure dependency review; no dependency is added here.
- No test source edit is currently required. If compilation reveals one, stop and add the exact test path and rationale to this registration before editing it.


## 4.26 Runtime-3.0 Stage-0 — Task 025 result and verification (2026-11-25)

- **Task ID:** `R3-S0-CANONICAL-MODEL-SOURCE-OWNERSHIP-025`
- **Status:** `completed` (bounded source-ownership PoC only; not full Runtime compatibility).
- **Implementation commit:** `996f60d79ca6a84c02b5b06b3357dc3487ac5fb3` on `integration/legado-upstream-runtime`.
- **Exact tree verification:** GitHub commit tree `8b0019b295bb5a944b72065782bff1740811f7ae`; reconstructed validation worktree `git write-tree` returned the identical tree SHA. The runner's original detached base was not treated as current branch evidence; the two intervening documentation files were refreshed from the current branch before matching the full tree.
- **Implementation:** removed the eight duplicate app-owned rule/Gson source files registered in Task 025; added standalone Gradle task `verifyNoDuplicatePinnedLegadoRuleClasses` in `app/build.gradle.kts`. Adjacent `RowUi`, `ExploreKind`, and `FlexChildStyle` were not moved. No CI/workflow, dependency version, UI, schema, or database changes.
- **Focused verification command:** `gradle --no-daemon :app:verifyNoDuplicatePinnedLegadoRuleClasses :app:testDebugUnitTest --tests io.legado.app.utils.LegadoGsonCompatibilityTest --stacktrace`.
  - `:app:compileDebugKotlin`: success.
  - `:app:verifyNoDuplicatePinnedLegadoRuleClasses`: PASS; all 12 registered classes have exactly one compiler owner, each in `:legado-runtime`'s Debug runtime classes JAR.
  - `LegadoGsonCompatibilityTest`: 6 tests, 0 skipped, 0 failures, 0 errors. JUnit: `app/build/test-results/testDebugUnitTest/TEST-io.legado.app.utils.LegadoGsonCompatibilityTest.xml`.
- **Dependency environment note:** the first attempt stopped before compilation because the root local Maven mirror lacked `htmlunit-core-js-5.3.0-legado.4.jar`. The identical pinned artifact already present under `upstream/legado/third_party/maven` was temporarily symlinked into the expected local mirror path for verification, then the symlink was removed. This was a local-only runner adjustment; no repository source or dependency metadata was changed.
- **APK build:** `gradle --no-daemon :app:assembleDebug` — BUILD SUCCESSFUL. Debug APK: `app/build/outputs/apk/debug/app-debug.apk`; SHA-256 `ed2a5d1abe4b4dd62553176a7c450167df49027909c1e53c3b639d432a3644d5`.
- **DEX verification:** APK contains 14 DEX files. `apkanalyzer dex packages --defined-only` found each of the 12 Task-025 target base classes exactly once across all DEX files (12/12 unique); `DEX_CLASS_DEFINITION_CHECK=PASS`.
- **CI:** not run, as explicitly excluded by Task 025. No CI pass is claimed. The Debug APK is verification evidence, not a release artifact.
- **Disposition:** Task 025 acceptance is met. No duplicate app source remains in the eight registered paths; runtime ownership, focused compatibility test, Gradle guard, Debug assembly and target DEX uniqueness are verified on the exact commit tree.
- **Next gate:** separately preregister Task 026 (authentic Runtime source/caller closure) before any implementation. Task 027 storage work remains blocked until Task 026 proves the authentic source closure and buildable module boundary. **Stage-0 remains in_progress/not accepted; Stage-1 remains NO-GO; full Legado compatibility remains NOT ESTABLISHED.**


## 4.27 Runtime-3.0 Stage-0 — Task 026 registered: authentic Runtime source/caller closure

- **Task ID:** `R3-S0-AUTHENTIC-RUNTIME-SOURCE-CLOSURE-026`.
- **Status:** `registered`; Phase A read-only inventory is authorized; production source edits are not yet authorized.
- **Start HEAD:** `088f7eb3935ecf508c3228f652a01debe4062731`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Registration commit:** `b0860c7f51561777d6ebff3785c0f4c39bdbd64d`; full task boundary is in audit §24.85.0.
- **Goal:** prove a buildable, behavior-preserving authentic Legado source/caller closure inside `:legado-runtime`, with typed Host Ports for platform effects and no Legado product UI/Reader migration.
- **Inventory targets:** BaseSource, BookSource, BaseBook, Book, BookChapter, SearchBook, AnalyzeRule, AnalyzeUrl, JsExtensions and actually reachable inherited extension groups, SharedJsScope, JsSourceEngine, RowUi, ExploreKind, FlexChildStyle; trace search/list, detail, TOC, content, explore, login, JS marshalling and lifecycle callers.
- **Execution gate:** first complete the read-only declaration/API/overload/caller/reflection and transitive dependency/Gradle-variant inventory. Then write and commit a path-exact source/Host-Port/test/build addendum and reread both required lists. Only that addendum may authorize Phase B source/build/test edits.
- **Hard exclusions:** no schema/Room/data migration, no dual-write, no Task 027 storage work, no Badcat UI/Reader changes, no Legado UI/Reader/product screens, no unproven broad AppDatabase/RSS/TTS/media dependencies, no CI/workflow run, no Stage-1.
- **Next action:** perform Phase A against the fixed upstream and current integration branch, then preregister the exact implementation file boundary before changing code. Stage-0 remains in_progress/not accepted; Stage-1 remains NO-GO; complete Legado compatibility remains NOT ESTABLISHED.


## 4.27.1 Task 026 Phase A checkpoint — read-only inventory in progress

- **Review HEAD:** `81e6d851f0ed7c3f372ba4f0700d71fc411d5d4a`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Pinned source inventory confirms that `BookSource`, `Book`, `BookChapter`, `SearchBook`, `BaseSource`, `AnalyzeRule`, `AnalyzeUrl`, `JsExtensions`, `SharedJsScope` and JS-source engine classes are deeply coupled to Room, Android, cache/files, HTTP/Cookie, WebView/browser, crypto, config, lifecycle and product callbacks.
- The 12-core-seed conservative resolved import closure reaches 484 upstream files (overlapping tags: 211 activity/UI, 101 database, 53 Room, 69 network, 28 WebView, 46 Rhino/JS, among others). This is an import-graph warning, not a proven runtime call graph; unused imports and product-only paths still need caller-level adjudication.
- `JsExtensions` has 119 non-private function declarations / 78 names / 41 additional overloads in the source scan; derived `RssJsExtensions`, `WebJsExtensions` and `SourceLoginJsExtensions` add further JS-visible/callback surfaces. Exact compiled ABI/reflection closure is not yet complete.
- Current `:legado-runtime` still owns only the eight Task-025 rule/Gson files and has no complete authentic source/runtime dependency closure. Existing Badcat model-neutral `:integration-contract` contracts and Map/Any JS adapters are not substitutes for authentic Legado model types.
- The runner checkout is stale and dirty relative to this review HEAD; no build/test evidence was produced. No production source, Gradle, test, workflow or CI files were changed.
- **Status:** Task 026 Phase A remains in progress/not closed; Phase B is not authorized. Next: close exact callers/reflection, dependency variants and typed-port semantics, then commit the path-exact implementation/test/build addendum and stop for review. Task 027 remains blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.


## 4.27.2 Task 026 Phase A continuation — JS/caller/Gradle closure checkpoint (read-only; not closed)

- Review branch `integration/legado-upstream-runtime` at HEAD `792837d8713099babc3927770b72302a82e8c6d6`; upstream is fixed at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- The authentic JS surface is inherited: `JsExtensions` extends `JsEncodeUtils`; `WebJsExtensions` and `SourceLoginJsExtensions` extend `RssJsExtensions`. The source-level scan finds 119 non-private `JsExtensions` functions / 78 names / 41 additional overloads / 48 JS-interface annotations; `JsEncodeUtils` adds 30 / 27 / 3 and 20 annotations. The derived bridge annotations, `@JvmOverloads`, callbacks and inherited methods are separate contract surfaces. `SourceLoginJsExtensions` methods are Rhino-visible public methods, not Android `@JavascriptInterface` methods.
- `JsSourceEngine` binds `java`, `source`, `sourceApi`, `baseUrl`, `cookie` and `cache`. `WebJsExtensions.request` is lifecycle-scoped asynchronous JS callback dispatch. Login callbacks update UI on the main thread and preserve null-reset / delta-render behavior. `SourceNavigationBridge` carries the original coroutine context and applies per-operation navigation suppression. `SourceVerificationHelp` has single-flight, lock, timeout, cancellation and UI-release semantics.
- BookSource paths require the shared `login/search/explore`, add-book, photo, DOM-analysis and login/browser APIs as typed Badcat host actions. The `rss/sort` branches of `RssJsExtensions.open`, RSS read records/screens and RSS-specific caller graph are product-only and must not be imported. The nested review API bridge is also an app-side callback seam.
- A further real content-runtime path is confirmed: `BookChapter.getDisplayTitle` calls `utils/RegexExtensions.kt`; its `@js:` replacement path injects `RegexJsExtensions` into Rhino. Keep the replacement execution, timeout/cancellation and error semantics; exclude ReplacePreview/editor UI.
- The 484-file static import closure remains an upper-bound warning, not a runtime call graph. The concrete ExploreAdapter/InfoMap/ACache references are host seams. Media3/Glide callers exist, but their BookSource runtime reachability is not established; do not add media libraries to Runtime without a source caller and a port contract.
- Upstream Gradle has one app flavor and Debug/Release variants with common implementation dependencies. Offline dependency reports found 71 root entries / 90 unresolved entries for each runtime variant, 75 / 92 for each unit-test variant, and 8 / 4 for Debug AndroidTest. Release AndroidTest configuration is absent. These reports are partial: BUILD SUCCESSFUL from the dependency-report task does not mean the FAILED offline modules resolved. Online resolution stalled; no compile/test/build was run.
- A path-exact Phase B candidate list, typed Host Port families, bridge adapters and test paths are recorded in audit §24.85.2. It is a proposal for review only; no production, Gradle or test edit is authorized.
- **Status:** Task 026 Phase A remains in progress/not closed. Compiled ABI/reflection descriptors, complete transitive dependency resolution, media/image and explore-catalog boundaries, and exact Host Port signatures remain open. Task 027 remains blocked; Stage-0 not accepted; Stage-1 NO-GO; complete Legado compatibility NOT ESTABLISHED.

### 4.27.3 Phase A continuation — shrinker, module variants, image and Explore boundaries (2026-11-25)

- **Review HEAD:** 18d83aac4b1b50e27f88754829850e250ff3f38b; pinned upstream remains 330e606c4d57e08adc056ff8ab7a4132c784da9a. The branch advanced two documentation-only commits from checkpoint 792837d...
- **Release/R8:** pinned upstream Release enables minification/resource shrinking and has a ProGuard keep rule for classes extending JsExtensions, plus data-entity and annotation/signature retention. Badcat app currently declares no buildTypes/minify/proguardFiles; runtime consumer rules are empty and Rhino consumer rules contain only a comment. No Badcat Release R8 or upstream optimized DEX proof exists.
- **Variant closure:** direct declarations are mapped for pinned :modules:book/:modules:rhino and Badcat :legado-runtime/:legado-rhino/:app; full Debug/Release/unit/AndroidTest transitive resolution remains unverified because the prior offline report contained unresolved artifacts and online resolution did not complete.
- **Model boundary:** RowUi, ExploreKind and FlexChildStyle remain byte-identical to the pinned source. FlexChildStyle.apply(View) directly requires Android View/Flexbox; any Runtime move must preserve the exact model/API and declare the dependency, without importing Legado product screens.
- **Image/Explore:** BookSource cover/chapter image processing uses AnalyzeUrl.getGlideUrl and source-specific coverDecodeJs/imageDecode; keep Glide presentation in the host but expose a typed source-image capability. Explore execution depends on source-keyed InfoMap, per-source locking, ACache/LRU and invalidation; preserve these behind ExploreCatalogPort, not Explore UI.
- **Gate:** this is source/declaration evidence only. No source/build/test/Gradle/CI edits or execution. Phase A remains open; compiled ABI/R8, complete variant dependency closure and exact image/Explore Host Port signatures remain blockers. Phase B is not authorized; Stage-0 is not accepted; Stage-1 remains NO-GO.

See audit §24.86 for path-backed evidence and exact remaining proof.


### 4.27.4 Task 026 Phase A continuation — source-image and Explore typed-port refinement (2026-11-25)

- **Review HEAD before this documentation update:** `3ae580f6ee9e9c983a8fcf1d1f23ff14bc8b2b8c`; comparison against the branch ref was identical (0 ahead/behind). Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **New source evidence:** `OkHttpStreamFetcher` resolves the active BaseSource from the image request's source origin, uses `AnalyzeUrl.getGlideUrl()` for URL analysis and Cookie/login headers, performs the host OkHttp fetch, then invokes `ImageUtils.decode` with source/book context. BookSource cover images use `coverDecodeJs`; chapter/manga images use `ContentRule.imageDecode`. Fetcher cancel/cleanup closes/cancels the call, coroutine, stream and response body. Glide presentation remains host-only; source-aware request preparation and decode remain Runtime capabilities.
- **Explore evidence:** `BookSource.exploreKinds()` uses result key MD5(source URL + explore URL), per-source Mutex, in-memory result map, persistent `ACache("explore")`, and a source-keyed `InfoMap` LRU (capacity 99). `WebBook.exploreBookAwait()` passes the same InfoMap into AnalyzeUrl, so this mutable object is shared source execution context, not just UI state. ExploreAdapter rendering/Flexbox/navigation stays host-side. Current mutex registry is a plain HashMap; thread-safety must not be assumed from the per-source Mutex alone.
- **Port proposal refinement:** source-image port must preserve analyzed URL, headers/cookies, source identity, Book binding, byte/stream decode, cancellation and close/error semantics without leaking Glide types. ExploreCatalogPort must separately preserve InfoMap identity, source-scoped serialization, result cache keying, persistent/memory cache and invalidation; result-cache clear does not currently clear InfoMap.
- **Audit record:** details, paths, behavior boundaries and required differential cases are in audit §24.87. This is source evidence and a contract proposal only; exact typed signatures and dynamic parity remain open.
- **Changes:** audit-only commit `df2a4ff6128f961ac4f33ef58d23f4ae272c64f3` adds §24.87. No production source, Gradle, tests, workflow, schema, UI or product files changed. No build/test/dependency resolution/DEX/R8/CI/device run.
- **Disposition:** Task 026 Phase A remains in progress/not closed; Phase B is not authorized; Task 027 remains blocked; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; complete Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** continue Phase A only for compiled JVM/Rhino ABI/reflection descriptors and complete exact-HEAD Gradle variant resolution where an authorized clean runner is available. Then consolidate the path-exact Phase B proposal and stop for review; do not start source migration.


### 4.27.5 Task 026 Phase A continuation — Explore invalidation and source lifecycle callers (2026-11-25)

- **Review HEAD:** `31f439c4e0a5604c0f6698b2eee88a2a961aad36`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The branch was unchanged from the prior checkpoint before this documentation-only update.
- **New caller evidence:** `BaseSource.refreshExplore()` is a source-visible API that clears Explore result caches and rejects main-thread calls. `BookSourceEditViewModel.save`, `JsSourceUpsert.save` and `McpSourceStore.saveDeclarative` have distinct same-URL/changed-URL update sequences; they invalidate Explore results, SharedJsScope/jsLib, SourceConfig and concurrent-rate state in different combinations. `SourceHelp.deleteBookSourceKeys` wraps source-row + persisted source-variable deletion in a Room transaction, then removes SourceConfig and clears in-memory source variables; its helper clears source-keyed shared JS global state but does not explicitly evict Explore InfoMap or call Explore result invalidation.
- **Cache-state correction:** Explore result cache (keyed by source URL + explore URL), source-scoped InfoMap LRU, SharedJsScope/jsLib, SourceConfig, persisted/in-memory source variables and concurrent-rate state are distinct domains. `clearExploreKindsCache()` removes only the result cache entries. Do not merge them into one cache-clear port or claim source deletion currently evicts InfoMap.
- **Port proposal:** keep explicit operations for result invalidation, stable InfoMap acquisition, source execution state invalidation, source catalog transaction, SourceConfig/variable cleanup and concurrency-state reset. Source URL change is an old-key deletion plus new-key insert with target-conflict checks, not an unqualified rename.
- **Audit record:** path-backed caller details and remaining races/cleanup gaps are in audit §24.88. This is static source evidence only; exact typed signatures and dynamic parity remain open.
- **Changes:** audit-only commit `e5996d7458e2d777866a02becab2621f0492550d` adds §24.88. No production source, Gradle, tests, workflow, schema, UI or product files changed. No build/test/dependency resolution/DEX/R8/CI/device run.
- **Disposition:** Task 026 Phase A remains in progress/not closed; Phase B is not authorized; Task 027 remains blocked; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; complete Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** continue Phase A only for remaining source lifecycle/SharedJsScope callers, compiled ABI/reflection evidence and exact Gradle variant resolution. Then consolidate path-exact Host Port signatures and a Phase B proposal and stop for review; do not start source migration.


### 4.27.6 Task 026 Phase A continuation — SharedJsScope and source mutation entry-point closure (2026-11-25)

- **Review HEAD:** `929a3053937e19216ebbee851e3d5a6ad513fb25`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Audit details are in §24.89.
- **Shared global invalidation:** source-key deletion calls `ScriptBindings.removeSharedGlobalStatesBySource(sourceClass, MD5(sourceUrl))`, removing source-specific global objects/generation state. `SharedJsScope.remove(jsLib)` is different: it removes the weak cached library scope, URL-backed jsLib file cache entries, and all shared global states under that jsLib hash prefix (potentially affecting multiple sources sharing the library). The former does not remove the library scope; neither operation cancels already-running source scripts by itself.
- **Explore InfoMap:** three layers are now explicit: persistent `CacheManager("infoMap_<sourceUrl>")`, generic cache memory LRU, and `ExploreAdapter.exploreInfoMapList` object LRU (99). Source deletion removes the persisted source-variable/cache rows and generic memory cache prefixes, but no production caller evicts the separate InfoMap object LRU. Exact explicit LRU removal appears only in ExploreRefresh instrumentation teardown. Delete/recreate under the same URL therefore has a static stale-object risk; dynamic manifestation remains unverified.
- **Source mutation callers:** in addition to edit UI, JS upsert and MCP declarative save, pinned production paths include direct `SourceHelp.insertBookSource` imports, HTTP `BookSourceController.saveSource/saveSources`, `RuleUpdate.cacheSource`, legacy import and backup restore direct DAO inserts, and generic BookSource DAO update/metadata paths. Direct DAO insert uses Room REPLACE and does not invoke the same invalidation sequence as the explicit upsert/delete orchestrators. Deletion callers from management, Explore, change-source, HTTP API and MCP converge on SourceHelp cleanup.
- **Host Port refinement:** preserve distinct source-key shared-global invalidation, jsLib-hash-wide scope/file/global invalidation, Explore result invalidation, InfoMap object identity/persistence, and caller-specific direct-insert versus orchestrated-upsert semantics. A centralized lifecycle service would be a deliberate compatibility change requiring differential proof.
- **No dynamic evidence:** no race, stale InfoMap, in-flight Rhino, or multi-source shared-jsLib behavior tests were run. No source/build/test/Gradle/workflow/schema/UI/CI changes or executions.
- **Status:** Task 026 Phase A remains open/not closed; Phase B is not authorized; Task 027 remains blocked; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** close remaining generic update/restore/API caller semantics and exact Host Port signatures, consolidate the path-exact Phase B proposal, then stop for review. No source migration.


### 4.27.7 Task 026 Phase A continuation — DAO update and import/restore/API lifecycle closure (2026-11-25)

- **Review HEAD before this documentation update:** `c5e8d99b910e5af9f0e33e34af5344f0bc30b5d6`; branch unchanged from the previous checkpoint. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **DAO update semantics:** Room `BookSourceDao.insert()` is transactional REPLACE + check-state reset; `update()` updates an existing full row and resets check state only when `BookSource.checkContent()` changes. That projection normalizes order/enabled/explore-enabled/update-time/respond-time/weight. Narrow SQL methods handle enabled/explore/order. Group updates go through full update and group is part of checkContent, so group-only changes may reset source-check state without invalidating JS/Explore caches.
- **Caller closure:** BookSource management group operations, reader disable-source and change-source disable/reorder paths were classified. The generic ViewModel update wrapper has no direct production caller found in the searched tree. Direct write routes include manual import and RuleUpdate subscription through `SourceHelp.insertBookSource`, HTTP `saveSource/saveSources` direct DAO inserts, legacy `ImportOldData`, and backup `Restore`; these are distinct from edit UI, JS Upsert and MCP declarative orchestrators.
- **Import/API behavior:** SourceHelp import applies the 18+ filter and asynchronous order normalization; HTTP JSON save validates nonblank name/URL and batch save can accept only a subset of entries; legacy and backup restore directly REPLACE. These direct paths do not automatically run the same jsLib/Explore/SourceConfig/concurrent-rate cleanup as explicit upsert/edit/MCP.
- **Host Port decomposition:** audit §24.90 proposes separate contracts for catalog transaction/mutation origin, source-key shared-global invalidation, jsLib-wide scope/file/global invalidation, Explore result cache, stable InfoMap context, persisted+memory source variable/config cleanup, and concurrent-rate reset. Signatures remain provisional; preserve partial batch, transaction, cancellation and in-flight execution semantics.
- **No dynamic evidence:** same-URL direct REPLACE during active Rhino/Explore execution, state cleanup races, backup restore sequencing and API partial batch behavior were not run. No production/build/test/Gradle/workflow/schema/UI/CI changes or execution.
- **Status:** Task 026 Phase A remains open/not closed; Phase B is not authorized; Task 027 remains blocked; Stage-0 remains `in_progress / not accepted`; Stage-1 remains **NO-GO**; full Legado compatibility remains **NOT ESTABLISHED**.
- **Next:** consolidate path-exact Host Port signatures and the Phase B proposal using §§24.85–24.90, with compiled ABI/reflection and resolved Gradle variant blockers explicitly retained; then stop for review. No source migration.

### 4.27.8 Task 026 Phase A — path-exact Host Port signatures and conditional Phase B proposal (2026-11-25)

- **Review HEAD:** `a692f2e57ef70001bc3ef4fced1d66e1667b02f7`; comparison from the previous checkpoint is identical. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Contract placement:** current `RuntimeHostPort.kt` carries model-neutral `SourceIdentity`/`SourceExecutionContext` and browser/UI/verification ports; `SourceRuntime.evaluate()` remains string-map input/string output. Proposed model-typed ports belong under `:legado-runtime/src/main/kotlin/io/legado/runtime/host/`; `:integration-contract` remains model-neutral, `:legado-runtime` may depend on `:integration-contract` and `:legado-rhino` but never `:app`, and `:app` implements the adapters.
- **Proposed families:** source catalog mutation with origin/batch policy; source-key shared-global invalidation; separate jsLib-hash scope/file/global invalidation; Explore result cache vs stable mutable InfoMap; source variables vs RuleData big-value backing; login session vs CookieStore; CacheManager text/file/memory/TTL; HTTP stream/cancellation; source-image transport/decode; UI/login callbacks; replacement timeout/disable/restart. Signatures remain sketches, not frozen APIs.
- **Mutation policy:** manual import and RuleUpdate use SourceHelp's 18+ filter plus transactional REPLACE/check-state reset; HTTP JSON batch is per-item and may partially accept; legacy/backup restore directly REPLACE; edit/JS-upsert/MCP have distinct invalidation sequences. Preserve caller origin, old/new keys, transaction boundaries, cancellation and partial results; do not invent a universal upsert.
- **Phase B path proposal:** exact source candidates and exclusions are in audit §24.91.4. Candidate paths include `legado-runtime/build.gradle.kts`, `legado-runtime/src/main/**`, `legado-runtime/src/test/**`, `legado-runtime/consumer-rules.pro` after ABI review, `BadcatReadingEngineFactory.kt`, new app runtime-host adapters and narrowly necessary app tests/build wiring. Pinned upstream remains read-only; no Legado product UI/Reader, Glide or Media3 is imported by default.
- **Blockers:** compiled JVM/Rhino ABI/reflection and Release R8 proof; exact Debug/Release/unit/AndroidTest dependency variants; dynamic mutation/cache/in-flight/image/Explore lifecycle tests remain NOT MET. Prior dependency reports contain unresolved modules and the attached runner is stale/dirty.
- **Changes:** documentation-only. No source, Gradle, test, workflow, schema, UI or product file changed; no dependency resolution, build, test, DEX/R8, CI or device run.
- **Gate:** Task 026 Phase A remains open/not closed; Phase B is not authorized; Task 027 remains blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Stop:** proposal is ready for review. Do not start migration until remaining Phase A evidence is closed and explicit authorization is given. See audit §24.91.


### 4.27.9 Task 026 Phase A continuation — exact-HEAD variant graph and bounded compile/ABI slice (2026-11-25)

- **Review HEAD:** `55b8f102e8b0b2e1c27a3d44530accf06d5a07e4`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Fresh runner checkout and upstream submodule were clean at these exact identities.
- **Variant reports:** 44 unique current-Badcat resolvable configurations completed successfully with zero unresolved `FAILED` entries: `:app`, `:legado-runtime`, `:legado-rhino`, and `:legado-runtime-poc` each have 10 (Debug/Release main, Debug/Release UnitTest, Debug AndroidTest compile/runtime); `:integration-contract` has 4 (main + test compile/runtime). No resolvable Release AndroidTest compile/runtime configuration was exposed. The three early “configuration not found” results came from incorrect app configuration names and are not dependency failures; the correct six app test configurations all passed.
- **Evidence:** 44-report manifest SHA-256 `211b033ba3efb592b862c6a90d404b45c5558e80491567ba6cd4bcd4e537aba9`; exact configuration inventory `configurations.log` SHA-256 `a2412fb8d092fcdee0d274b8c58b0f3116d02dca903e72a99b9fc69166835ce3`. One pinned upstream `:app:dependencies --configuration appDebugRuntimeClasspath` report also completed successfully with zero unresolved entries. These are dependency graph reports, not proof that every artifact file is staged or that the not-yet-imported authentic Runtime closure is resolved.
- **Bounded compile:** `:legado-runtime:compileDebugKotlin`, `:legado-runtime:compileReleaseKotlin` and `:app:compileDebugKotlin` completed with exit code 0; `BUILD SUCCESSFUL in 40s` (53 actionable tasks: 10 executed, 43 from cache). The HtmlUnit CoreJS JAR was temporarily symlinked from the exact upstream pin and removed by the exit cleanup; both paths matched the pinned SHA. No repository source/build file changed.
- **Compiled ABI boundary:** selected public JVM descriptors were captured for the existing rule models and Rhino `RhinoScriptEngine` / `ScriptBindings`. The current `:legado-runtime` JAR still lacks authentic upstream BaseSource/BookSource/BaseBook/Book/BookChapter/SearchBook/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine classes. Thus this is partial current-module ABI evidence, not proof of the missing upstream caller/reflection surface or Release R8 retention.
- **No behavior claim:** no tests, dynamic mutation/cache/in-flight/image/Explore lifecycle checks, APK/DEX/R8, CI or device run occurred. Badcat still has no app Release minification configuration from which to prove optimized bridge retention.
- **Gate:** current existing module variant graph is resolved; proposed authentic Runtime closure and compiled upstream ABI/reflection remain open. Phase A remains `in_progress / not closed`; user authorization for Phase B is acknowledged but the required path-exact addendum and Phase A gate must be completed before source/build/test edits. Task 027 remains blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** continue the non-production compiled ABI/reflection and caller-closure proof for the fixed upstream, then reconcile the exact path/port/test/build addendum. Do not start source migration or Task 027.


### 4.27.10 Pinned upstream Rhino ABI probe — app-level compile remains pending (2026-11-25)

- The exact pinned upstream `:modules:rhino` Debug module compiled; `:modules:book` Java compile/bundle tasks also completed. Upstream Rhino class JAR SHA-256: `54b988056172a61c3a5590dc2f463f4b6028db09b16d38566d6f87e6ca5b98f6`. Public descriptors for upstream `RhinoScriptEngine` and `ScriptBindings` are captured and hashed in audit §24.93.
- The full upstream app compile uses `:app:compileAppDebugKotlin` (the unqualified `:app:compileDebugKotlin` task name is ambiguous). The corrected command reached `:app:kspAppDebugKotlin` but stalled for over seven minutes while a Gradle included-build thread waited in an HTTPS artifact download. No app-level KSP outputs or target JS/BaseSource classes were produced. The run was stopped with SIGTERM; exit code 143 means **cancelled/incomplete**, not a source compile failure or pass.
- Upstream source remains clean at the pinned SHA. No production source/build/test changes, tests, APK, DEX/R8 or device validation occurred.
- **Gate:** compiled upstream Rhino module ABI is partially evidenced; app-level BaseSource/AnalyzeRule/AnalyzeUrl/JsExtensions ABI, inherited reflection and Release R8/DEX retention remain NOT MET. Phase A remains open; Phase B migration and Task 027 remain blocked; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** identify the exact stalled Gradle artifact transfer or use a narrower non-production compile probe, then complete caller-specific ABI/reflection and R8 retention evidence. Do not begin source migration.


### 4.27.11 Task 026 Phase A continuation — compiled Rhino ABI comparison and runner recovery (2026-11-25)

- **Review HEAD before this documentation update:** `ebe8674c6c1529ca7aa17f5702c335586e1289c3`; compared with the previous source checkpoint `55b8f102e8b0b2e1c27a3d44530accf06d5a07e4`, four intervening commits changed only the two audit/overview documents. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Runner recovery:** clean Task-026 checkout remains at source HEAD `55b8f102...`; upstream submodule exact pin and clean status verified. The cancelled upstream App compile exited 143 at 17:56:01 +08:00; no active Gradle client remains. A Gradle daemon/Kotlin daemon are resident. The saved thread dump confirms a Gradle included-build worker blocked reading an HTTPS artifact transfer, but the exact artifact coordinate/URL is not present in available logs. No process was killed and no build was retried.
- **Compiled ABI comparison:** pinned upstream Rhino Debug module compiled; Badcat and upstream `ScriptBindings` descriptor blocks match exactly. The common public RhinoScriptEngine method descriptors match, but Badcat's local engine adds `callSourceFunction(Function, VarScope)` and changes `topLevelThis` to resolve JS-visible `globalThis` before fallback. The added method is called by `RhinoSourceScriptRuntime.kt:455`; this local extension/semantic delta is now explicitly recorded in audit §24.94. Internal Kotlin helper names carry different module-mangled suffixes. This does not close upstream app-level ABI/reflection.
- **Limits:** no upstream App KSP output, BaseSource/AnalyzeRule/AnalyzeUrl/JsExtensions compiled classes, inherited reflection proof, Release R8/DEX, tests, APK, CI or device validation. Exact HTTPS artifact remains unidentified.
- **Changes:** audit-only evidence record §24.94 and this overview checkpoint. No production source, Gradle, test, workflow, schema or UI files changed.
- **Disposition:** Task 026 Phase A remains in_progress/not closed; Phase B has not started; user authorization intent is acknowledged but does not waive the Phase A gate; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue a bounded non-production method/reflection probe using the already compiled upstream Rhino artifacts and source caller maps; do not repeat the full upstream App compile until the HTTPS artifact transfer is identified or a bounded reproducible path is available.


### 4.27.12 Task 026 Phase A continuation — Rhino class-file visibility and synthetic method evidence (2026-11-25)

- **Inspection:** read-only `javap -p -v` on the already compiled Badcat and pinned upstream Debug Rhino JARs; no new build or dependency resolution.
- **Result:** Badcat `RhinoScriptEngine` has 15 declared methods vs upstream 14. Both have four ACC_SYNTHETIC entries; Kotlin default helpers/accessors are public static synthetic, while Kotlin `internal` `createScriptException$<module>` and `topLevelThis$<module>` compile as public final non-synthetic methods with module-specific names. Badcat's additional `callSourceFunction(Function, VarScope)` is public final, non-synthetic and has no upstream counterpart. Both `ScriptBindings` classes have 11 declared methods/five synthetic entries; their public descriptor blocks match, and source files are byte-identical. Details and dump hashes are in audit §24.95.
- **Boundary:** this is Debug class-file visibility evidence only; it does not prove runtime reflection, app-level inherited JsExtensions/BaseSource ABI or Release R8/DEX retention.
- **Changes:** audit-only §24.95 plus this checkpoint; no production/build/test/workflow/schema/UI edits and no build/test/CI/DEX/R8/device execution.
- **Disposition:** Task 026 Phase A remains open/not closed; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue the remaining pinned app-level caller/reflection closure without retrying the stalled full App compile until the external artifact transfer is identified or a reproducible bounded route is established.


### 4.27.13 Task 026 Phase A continuation — KSP transfer candidate narrowing (2026-11-25)

- **Finding:** pinned upstream app uses KSP 2.3.12 with Room compiler 2.8.4 and Glide KSP 5.0.7. The KSP plugin's compiled `KspAATask` constructs a detached compiler classpath containing `symbol-processing-aa-embeddable:2.3.12` and `kotlinx-coroutines-core-jvm:1.10.2` as well as KSP API/common dependencies.
- **Cache check:** API/common-deps and Kotlin stdlib JARs are cached; the AA-embeddable and coroutines entries have metadata only and no JAR; Room compiler 2.8.4 and Glide KSP 5.0.7 cache paths are empty. Four artifact candidates are therefore not locally staged for the KSP task.
- **Limit:** the earlier TLS thread dump did not record which of these artifacts was being downloaded. This narrows likely transfer candidates but does not identify the exact stalled artifact. No Gradle command or build was run in this diagnostic slice. Details and bytecode evidence are in audit §24.96.
- **Next:** use a separately registered, bounded diagnostic with explicit transfer logging or controlled artifact staging to identify the actual failed transfer before retrying the full upstream app compile. Keep exit 143 as cancelled/incomplete, not build failure or pass.
- **Disposition:** Phase A remains open/not closed; no Phase B source migration; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.


### 4.27.14 Task 026 Phase A — bounded KSP transfer diagnostic registered (2026-11-25)

- **Task ID:** `R3-S0-T026-KSP-TRANSFER-DIAGNOSTIC-026A`; status registered/not started; full scope and stop conditions in audit §24.97.
- **Snapshot:** branch HEAD before registration `83726efc09575bd7a58693bb6f8034dcf4597287`; runner source checkout `55b8f102...` remains clean and differs only by documentation-only commits; pinned upstream `330e606c...`.
- **Scope:** one HTTPS GET per four uncached KSP artifact candidates (KSP AA-embeddable 2.3.12, coroutines 1.10.2, Room compiler 2.8.4, Glide KSP 5.0.7) into `/tmp`, 10-second connect / 30-second total timeout, no retries. No Gradle/build/KSP/test/source edits or cache injection.
- **Next:** execute only this bounded artifact-transfer check; record status/size/hash/time and clean temporary downloads. It does not prove which artifact was stalled in the prior cancelled build. Keep Phase A open and Stage-1 NO-GO.


### 4.27.15 Task 026 Phase A continuation — KSP AA-embeddable transfer bottleneck reproduced (2026-11-25)

- **Diagnostic result:** one bounded HTTPS GET per four KSP artifact candidates. `symbol-processing-aa-embeddable:2.3.12` returned HTTP 200 but timed out at 30 seconds after 6,360,065 of 80,992,357 bytes; curl exit 28. Coroutines 1.10.2 (1,479,317 bytes), Room compiler 2.8.4 (1,670,310 bytes) and Glide KSP 5.0.7 (59,630 bytes) all downloaded successfully in under two seconds.
- **Assessment:** KSP AA-embeddable is the high-confidence likely cause of the previous App KSP stall: it is an exact KSP task dependency, was absent from cache, is ~81 MB, and its transfer is independently slow. The original thread dump still does not prove that this was the exact historical URL.
- **Cleanup:** all downloaded/partial JAR files were deleted after recording transfer metadata and hashes; no Gradle cache or repository source/build files were modified. Results file SHA-256 and per-artifact hashes are in audit §24.98.
- **Next:** preregister and perform a checksum-verified full JAR transfer/staging step before retrying App KSP. Do not treat the cancelled exit-143 app compile as a pass or source failure.
- **Disposition:** Phase A remains open/not closed; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.


### 4.27.16 Task 026 Phase A — verified KSP AA-embeddable staging preregistered (2026-11-25)

- **Task ID:** `R3-S0-T026-KSP-AA-ARTIFACT-STAGING-026B`; registered/not started; scope and stop conditions in audit §24.99.
- **Goal:** obtain the exact 80,992,357-byte `symbol-processing-aa-embeddable:2.3.12` JAR via bounded HTTPS range requests, using Maven module metadata as the authoritative size/SHA-256 source.
- **Boundaries:** download only to `/tmp`; verify each 5 MiB range and final checksum; no Gradle cache injection, local repo injection, build/KSP/test/source edit, or app compile retry. Stop on unsupported Range, non-206, timeout, wrong size or checksum mismatch.
- **Next:** execute the metadata + range staging probe only. If verified, separately preregister any Gradle staging/compile action; Phase A remains open and Stage-1 NO-GO.


### 4.27.17 Task 026 Phase A continuation — KSP range probe passes, checksum metadata missing (2026-11-25)

- **Result:** the Maven `.module` endpoint for KSP AA-embeddable returned HTTP 404, so the authoritative SHA-256 condition for full staging was not met. A single 1 MiB range request returned HTTP 206 with `Content-Range: bytes 0-1048575/80992357` in 1.87 seconds; byte-range retrieval is supported and total JAR size is confirmed as 80,992,357 bytes.
- **Cleanup:** the probe and 404 response were deleted after recording; only the small result record remains under `/tmp`. No repository or Gradle cache changed. See audit §24.100.
- **Next:** preregister a same-repository checksum-sidecar check (`.sha256`, then `.sha1` if necessary) before any full range download. Do not assemble or stage the JAR without a verifiable published checksum.
- **Disposition:** Phase A remains open/not closed; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.


### 4.27.18 Task 026 Phase A — KSP checksum-sidecar lookup registered (2026-11-25)

- **Task ID:** `R3-S0-T026-KSP-AA-CHECKSUM-SIDECAR-026C`; registered/not started; scope in audit §24.101.
- **Goal:** query only same-repository `.jar.sha256`, `.jar.sha512`, then `.jar.sha1` sidecars for the exact KSP AA-embeddable 2.3.12 artifact, one request each, bounded 10s connect/15s total, no retries.
- **Gate:** accept SHA-256/SHA-512 as integrity anchor; if only SHA-1 exists, stop for a separate decision; if none exists, stop without downloading the full JAR.
- **Next:** perform only this checksum-sidecar lookup. No full download, Gradle cache mutation, build or source edit.


### 4.27.19 Task 026 Phase A — KSP AA-embeddable checksum verified; chunk transfer registered (2026-11-25)

- **Checksum:** the exact Maven Central `.jar.sha256` sidecar returned HTTP 200 and authoritative SHA-256 `862f0042fc2467cdcf7752e15880f97396a29e2469741dc6453f37584f1b4c69` for `symbol-processing-aa-embeddable:2.3.12`. Expected artifact size remains 80,992,357 bytes.
- **Task ID:** `R3-S0-T026-KSP-AA-CHUNKED-TRANSFER-026D`; registered/not started. It permits 16 sequential 5 MiB HTTPS range requests, each bounded at 60 seconds, with exact HTTP 206/Content-Range/size validation and final SHA-256 verification. Full details in audit §24.103.
- **Boundary:** only `/tmp` artifact staging; no Gradle cache/local repo injection and no compile retry. If any chunk fails or final size/hash differs, delete partial data and stop.
- **Disposition:** Phase A remains open/not closed; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.


### 4.27.20 Task 026 Phase A — 5 MiB KSP AA transfer chunk failed safely (2026-11-25)

- **Result:** first 5 MiB range completed in 21.17s; second range timed out at 60s after 4,848,598/5,242,880 bytes. The transfer script stopped and deleted all chunks/headers/assembled output; no partial JAR remains. Failure manifest SHA-256 and exact ranges are in audit §24.104.
- **Next:** 2 MiB sequential range plan registered as R3-S0-T026-KSP-AA-CHUNKED-TRANSFER-026E, 45s per chunk, same verified Maven SHA-256. Full scope in audit §24.105.
- **Boundary:** no cache injection or compile retry; only a fully verified artifact may be retained in /tmp. Phase A remains open and Stage-1 NO-GO.


### 4.27.21 Task 026 Phase A — KSP AA-embeddable JAR fully verified (2026-11-25)

- **Result:** 39 sequential range chunks completed; exact 80,992,357-byte JAR SHA-256 matches Maven Central sidecar: 862f0042fc2467cdcf7752e15880f97396a29e2469741dc6453f37584f1b4c69. ZIP integrity passed. Chunk manifest SHA-256: 5ceb175a4a8bba47954a266cc8bc31447b94ca831c6f986337765449d3c37a74.
- **Location:** verified JAR retained only at /tmp/task026-ksp-aa-full/symbol-processing-aa-embeddable-2.3.12.jar; chunk files/headers removed; no repository or Gradle cache manually modified.
- **Next task:** R3-S0-T026-KSP-AA-LOCAL-STAGING-026F registered to prepend a temporary Maven repo via a one-run init script and execute only upstream :app:kspAppDebugKotlin. No full App compile retry. Full details in audit §24.107.
- **Disposition:** Phase A remains open/not closed; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.22 Task 026F preflight amendment — central repository policy preserved (2026-11-25)

- Pinned upstream `settings.gradle` uses `FAIL_ON_PROJECT_REPOS`; a project-level repository injection would violate the build's repository policy.
- Task 026F is amended to add the temporary local Maven repository through the one-run init script at `settings.dependencyResolutionManagement.repositories`, first in order and filtered to exactly `com.google.devtools.ksp:symbol-processing-aa-embeddable`. No tracked settings/build file or Gradle cache is edited. Details in audit §24.108.
- The verified 80,992,357-byte JAR is present under `/tmp` with the expected Maven Central SHA-256 and passes ZIP integrity. Runner source checkout is clean at `55b8f102...`; upstream is clean at `330e606c...`. The stale `/root/stage0-runner/repo-git` checkout is dirty and must not be used.
- Next: copy exact cached POM + verified JAR + SHA sidecar to the temporary repository, then execute only `:app:kspAppDebugKotlin` with the amended filtered settings-level repository. No App compile/build/test/CI. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO.
### 4.27.23 Task 026F execution amendment — avoid wrapper bootstrap transfer (2026-11-25)

- First launch exited 143 before Gradle startup because `./gradlew` began downloading the Gradle 8.14.4 distribution; only 482,772 bytes arrived in 43 seconds and no KSP task ran. The temporary local Maven repo and init script were cleaned. This is a cancelled wrapper bootstrap, not a KSP failure.
- The runner already has Gradle 8.14.4 at `/root/stage0-runner/gradle-8.14.4/bin/gradle`; with `JAVA_HOME=/root/stage0-runner/jdk21` it reports Microsoft OpenJDK 21.0.13.1. Task 026F is amended to use this exact installed Gradle binary, preserving the same one-task `:app:kspAppDebugKotlin` boundary and filtered settings-level local Maven repository. Details in audit §24.109.
- Next: repeat only the KSP task with the installed toolchain. No `:app:compileAppDebugKotlin`, assemble, tests, CI, DEX/R8/APK/device or source migration. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO.
### 4.27.24 Task 026F result — filtered local repository works; JDK 21 was not passed to Gradle (2026-11-25)

- The single `:app:kspAppDebugKotlin` invocation added the exact filtered settings-level local Maven repository (marker present once) and made zero remote AA JAR fetches, but exited 1 before KSP task execution because Gradle daemon launched on Java 17 and could not find required Java 21.
- This is an invocation/toolchain selection failure, not an artifact, KSP processor or source failure. The 89 files found under `app/build/generated/ksp` pre-existed and are not credited as generated by this run. Log/result hashes and cleanup are in audit §24.110.
- Temporary local Maven repository/init script were removed; tracked source worktrees remain clean. The verified JAR remains in `/tmp`.
- Next: rerun only `:app:kspAppDebugKotlin` with `JAVA_HOME=/root/stage0-runner/jdk21` and matching PATH exported in the same process, using installed Gradle 8.14.4. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO.
### 4.27.25 Task 026F result — JDK 21 is selected; Android SDK variables missing (2026-11-25)

- The KSP-only invocation selected Gradle 8.14.4 under Microsoft OpenJDK 21.0.13.1 and resolved the exact task path, but exited 1 before task dependency resolution because `ANDROID_HOME`/`ANDROID_SDK_ROOT` were unset and no upstream `local.properties` exists.
- Existing SDK root is `/root/stage0-runner/android-sdk`; set both environment variables to that existing directory in the next invocation. Do not edit `local.properties` or install SDK components. This is an environment blocker, not a KSP/source failure. See audit §24.111.
- Temporary Maven repo/init script were removed; tracked worktrees clean; verified KSP JAR remains in `/tmp`. No KSP action or generated-output pass is claimed.
- Next: rerun only `:app:kspAppDebugKotlin` with JDK21 and both Android SDK environment variables set. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO.

### 4.27.25 Task 026F attempt 2 — Java 21 selected; Android SDK 36 missing (2026-11-25)

- Attempt 2 used the preinstalled Gradle 8.14.4 binary with Microsoft OpenJDK 21.0.13.1. It stopped before KSP task execution/dependency resolution with `SDK location not found`; exit 1. This is an environment prerequisite failure, not a KSP source/processor failure or pass. Log SHA-256: `ef9ed8acd223297d51a46c13b59e5c01bb64947c826ed05a56ec769881ed1039`.
- Pinned upstream requires compile SDK 36 and Java 21. Runner has no ANDROID_HOME/ANDROID_SDK_ROOT; `/usr/lib/android-sdk` contains only Debian build-tools 29.0.3, no platform 36/android.jar and no sdkmanager. No Android SDK package was installed.
- **Next prerequisite:** obtain explicit acceptance of the Android SDK license, then preregister an isolated temporary SDK 36 setup (platform + required build-tools) before rerunning only `:app:kspAppDebugKotlin`. Official command-line tools package/checksum and the exact environment evidence are in audit §24.111.
- **Disposition:** Task 026F blocked pending SDK prerequisite; Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.


### 4.27.26 Task 026F correction — runner SDK 36 already exists; export its environment (2026-11-25)

- Correction to §4.27.25: a runner-specific Android SDK was present at `/root/stage0-runner/android-sdk`; the earlier preflight inspected only the Debian SDK path. It contains API 36 platform (revision 2), build-tools 35.0.0 and 36.0.0, command-line tools 19.0 and SDK license files. No installation or license acceptance is needed or was run.
- Attempt 2 failed because `ANDROID_HOME`/`ANDROID_SDK_ROOT` were unset, not because SDK 36 was absent. Verified `android.jar` SHA-256 and component details are in audit §24.112.
- **Next:** same Task 026F, attempt 3; export `JAVA_HOME=/root/stage0-runner/jdk21`, both Android SDK variables to `/root/stage0-runner/android-sdk`, and matching PATH. Use the preinstalled Gradle 8.14.4 and exact filtered temporary Maven repo; execute only `:app:kspAppDebugKotlin`. No SDK install/license command, other task, App compile, test, CI or source migration.
- **Disposition:** Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.27 Task 026F result — pinned upstream App KSP task passed (2026-11-25)

- **Status:** Task 026F complete as a bounded upstream KSP-generation probe; it does not close Task 026 Phase A.
- **Identity:** current integration branch HEAD 288d14f178bc807f7729711a77dad0611f487b07; runner source snapshot 55b8f102e8b0b2e1c27a3d44530accf06d5a07e4; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a. GitHub compare shows the 40 commits between runner source snapshot and current branch changed only docs/audits/legado-runtime-3.0-stage0-architecture-audit.md and this overview; production/build/test inputs are identical. Runner and upstream tracked worktrees were clean.
- **Attempt 3:** exited 1 before task execution because the temporary init script was absent when Gradle finally processed the invocation; log records a 10-minute daemon-start delay. This is an invocation/launcher lifecycle failure, not a KSP or source failure. No KSP action is credited.
- **Attempt 4:** used Microsoft OpenJDK 21.0.13.1, existing Android SDK 36, installed Gradle 8.14.4, one worker, no parallelism, and -Xmx1g. The settings-level init script placed a temporary Maven repository first and filtered it to exactly com.google.devtools.ksp:symbol-processing-aa-embeddable. Only :app:kspAppDebugKotlin was invoked.
- **Result:** exit code 0; BUILD SUCCESSFUL in 1m 41s; 45 actionable tasks (7 executed, 38 up-to-date). The exact staging marker appeared once and the log contained zero remote AA JAR fetch lines. Both Room and Glide KSP providers loaded; KSP generated 89 files (88 Java, 1 Kotlin), including AppDatabase_Impl, DAO implementations, Room migration implementations and GeneratedAppGlideModuleImpl.kt.
- **Evidence:** log /root/stage0-runner/task026-clean/task026f-attempt4/ksp-only-attempt4.log, SHA-256 92c792fb20362198ed35bff1b42389b9abd7071c14acf0f812bc30d244873e03; result SHA-256 d3ee7ea75ff7d832b0b7668c00d61ce4a14786e5e8797f0797518e89dface8ca; 89-file inventory SHA-256 4ec12171896375cd5842778b06ab02f04ad5e491273867d6e585aa0bebb84597. Verified AA JAR SHA-256 remains 862f0042fc2467cdcf7752e15880f97396a29e2469741dc6453f37584f1b4c69.
- **Cleanup:** temporary Maven repository and init script were removed after verification. The verified JAR remains in /tmp/task026-ksp-aa-full/; generated KSP outputs and logs remain as runner evidence. Both tracked worktrees report clean.
- **Boundary:** this proves upstream App KSP task execution and generated Room/Glide sources only. It does not prove app Kotlin/Java compilation, compiled BaseSource/AnalyzeRule/JsExtensions ABI, reflection, Release R8/DEX, tests, APK, runtime behavior or full Legado compatibility.
- **Disposition:** Task 026F acceptance met. Task 026 Phase A remains in_progress / not closed; Phase B remains blocked by the remaining Phase A gates; Task 027 remains blocked; Stage-0 remains not accepted; Stage-1 remains NO-GO; complete Legado compatibility remains NOT ESTABLISHED.
- **Next:** Task 026G is separately preregistered below for the exact pinned upstream app-level Kotlin compile probe. Do not widen it to assemble, tests, DEX/R8 or source migration.


### 4.27.28 Task 026G — pinned upstream app-level Kotlin compile probe registered (2026-11-25)

- **Task ID:** R3-S0-T026-APP-KOTLIN-COMPILE-PROBE-026G; **status:** registered / not started.
- **Start branch HEAD:** 288d14f178bc807f7729711a77dad0611f487b07; runner checkout is fast-forwarded to this exact branch head and clean; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** use the now-working KSP dependency staging to execute the pinned upstream :app:compileAppDebugKotlin task and capture the actual app-level Kotlin compile outputs for the authentic source/caller closure. This is a read-only compile probe, not production migration authorization.
- **Allowed changes:** no tracked repository files. Temporary filtered Maven repository, one-run init script, launcher, logs, result marker and output inventories may be created outside the worktree; generated Gradle build outputs are evidence.
- **Dependencies:** Task 026F KSP pass above; verified 80,992,357-byte KSP AA-embeddable JAR and its SHA-256; pinned upstream and current branch identity.
- **Execution boundary:** Microsoft OpenJDK 21.0.13.1; existing Android SDK at /root/stage0-runner/android-sdk; installed Gradle 8.14.4; one worker, no parallelism, bounded JVM heap; temporary settings-level Maven repository filtered to only com.google.devtools.ksp:symbol-processing-aa-embeddable; execute only :app:compileAppDebugKotlin (its declared dependencies may run, including KSP). Preserve exact artifact hash and ensure no remote AA JAR transfer is required.
- **Acceptance:** exact identities and clean tracked worktrees; Gradle exit 0 and BUILD SUCCESSFUL; record all executed task names, compile outputs and hashes; verify whether the pinned BaseSource/BookSource/Book/BookChapter/AnalyzeRule/AnalyzeUrl/JsExtensions/SharedJsScope/JsSourceEngine class outputs are actually emitted. Any absent class or unexecuted task remains explicitly unverified.
- **Stop conditions:** source/upstream mismatch, dirty tracked worktree, missing/mismatched JAR or SDK, unresolved dependency transfer, memory/process instability, or timeout. Stop and record the precise blocker; do not kill unrelated processes or silently retry.
- **Exclusions:** no full assemble, unit/instrumentation tests, DEX/R8, APK, CI/Actions, device, dependency upgrades, Gradle/source-set edits, production source migration, schema/database/Room work, UI/Reader changes, Phase B authorization or complete-compatibility claim.
- **Next:** execute only the registered compile probe, then record and reread its evidence before registering any ABI/reflection or broader validation task. Task 027 and Stage-1 remain blocked.

### 4.27.29 Task 026G result — App Kotlin compile stopped by memory-pressure gate (2026-11-25)

- **Status:** incomplete / acceptance not met; not a source compile failure and not a pass.
- The exact pinned `:app:compileAppDebugKotlin` task reached Kotlin compilation, but Gradle `-Xmx1g` plus a separately launched Kotlin daemon `-Xmx1g` exhausted the small runner's practical memory headroom. Kotlin daemon RSS reached about 1.19 GiB; available memory fell to about 99 MiB and swap use rose to about 1.3 GiB. No target App Kotlin `.class` output was produced. The process was stopped under the preregistered memory-pressure condition; exit code 143. Full evidence and hashes are in audit §24.115.
- Temporary filtered Maven repository and init script were removed; verified KSP JAR retained under `/tmp/task026-ksp-aa-full/`; tracked Badcat and upstream worktrees remain clean.
- **Next:** Task 026H is separately preregistered in audit §24.116 to run only `:app:compileAppDebugKotlin` with `-Pkotlin.compiler.execution.strategy=in-process` and a single Gradle JVM capped at 1 GiB, reusing the verified local KSP artifact. No tests/assemble/DEX/R8/APK/CI/device or source migration.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.30 Task 026H result — in-process App compile reached Kotlin task but stopped on memory pressure (2026-11-25)

- **Status:** incomplete / acceptance not met; not a source compile failure and not a pass. The exact `:app:compileAppDebugKotlin` task was reached after `:app:kspAppDebugKotlin` loaded the Room and Glide providers.
- **Strategy:** in-process Kotlin compiler, single Gradle JVM `-Xmx1g`; no separate Kotlin daemon. The Gradle process reached about 1.26 GiB RSS; available RAM fell to about 115 MiB and swap use rose to about 400 MiB. It was stopped under the registered memory-pressure gate, exit 143. No App Kotlin `.class` outputs were produced. See audit §24.117 for hashes and complete evidence.
- Temporary filtered Maven repository and init script removed; verified KSP JAR retained under `/tmp/task026-ksp-aa-full/`; tracked Badcat and upstream worktrees remain clean.
- **Next:** Task 026I is preregistered in audit §24.118 to run only `:app:compileAppDebugKotlin` with the compiler in-process and Gradle heap capped at 768 MiB. This is the last bounded App compile resource experiment; no further compile retry after it.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.31 Task 026I result — lower-heap in-process App compile stopped at memory threshold (2026-11-25)

- **Status:** incomplete / acceptance not met; not a source compile failure and not a pass. With `-Xmx768m` and in-process Kotlin compilation, Gradle reached `:app:compileAppDebugKotlin`; KSP was up-to-date and no remote AA JAR fetch occurred.
- Available memory crossed the registered 150 MiB stop threshold (sampled about 138 MiB); Gradle RSS reached about 1.31 GiB. The task was stopped at 22:12:10 +08:00, exit 143. No App Kotlin `.class` outputs were produced. Full evidence and hashes: audit §24.119.
- Temporary filtered Maven repository and init script removed; verified KSP JAR retained under `/tmp/task026-ksp-aa-full/`; tracked worktrees remain clean.
- **No further App compile retry is authorized.** Task 026J is preregistered in audit §24.120 for read-only extraction of existing class/JAR/AAR/DEX artifacts and JVM ABI metadata; no Gradle/compiler/build task.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.32 Task 026J result — read-only existing artifact/ABI inventory (2026-11-25)

- **Status:** completed for the existing-artifact scope only. Six existing archives and 159 loose `.class` files were inventoried; all loose classes are in `modules/book` (96) or `modules/rhino` (63), none in `app/build`. No `.aar` or `.dex` was found. App build contains only Cronet native and generated R archives, not an App class archive.
- No requested App Runtime symbol was found in any archive or loose class file. `BaseSource`, `BookSource`, `BaseBook`, `Book`, `BookChapter`, `SearchBook`, `AnalyzeRule`, `AnalyzeUrl`, `JsExtensions`/inherited `JsEncodeUtils`, `SharedJsScope` and `JsSourceEngine` are all `COMPILED ABI NOT AVAILABLE`; exact source declaration owners are recorded in audit §24.121.
- Existing Rhino module bytecode remains available: `RhinoScriptEngine`, `ScriptBindings`, `SharedGlobalStateHandle` and `CompiledScript` were found in the Rhino classes JAR and `javap` evidence retained. This does not establish App Runtime ABI. Full hashes and inventories are in `/root/stage0-runner/task026-clean/task026j-attempt1/` and audit §24.121.
- **Next:** continue Phase A source/caller/Host-Port closure only. No further App compile retry is authorized.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.33 Task 026 Phase A supplemental result — pinned upstream App dependency variants recovered (2026-11-25)

- **Status:** existing report evidence recovered and integrity-checked; no Gradle rerun. All ten available pinned upstream App configurations have `BUILD SUCCESSFUL`, exit 0 and zero `FAILED` dependency entries: Debug/Release compile + runtime, Debug/Release UnitTest compile + runtime, and Debug AndroidTest compile + runtime. No Release AndroidTest variant is exposed.
- The nine additional reports are under `/tmp/task026-55b8/upstream/`; the Debug runtime report is already recorded in audit §24.92. The report snapshot's superproject tree pins upstream exactly to `330e606c4d57e08adc056ff8ab7a4132c784da9a`; all report hashes were rechecked. Full matrix and hashes: audit §24.122.
- **Limit:** this verifies the full upstream App dependency metadata graph, not the minimal `:legado-runtime` source closure or compiled ABI. Do not conflate it with the separate Badcat 44-configuration graph.
- **Next:** reconcile exact Runtime source imports and typed Host Port ownership against these existing variant graphs; no repeated dependency report or App compile.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.34 Task 026K preregistration — Runtime source/import dependency ownership matrix (2026-11-25)

- **Status:** registered; not yet executed. Read-only Phase A work only.
- **Goal:** reconcile the path-exact candidate Runtime sources and actual BookSource callers against their direct imports, pinned source owners, exact external Gradle coordinates and Debug/Release/test variants; classify each dependency as Runtime core, typed Host Port, product UI/Reader or conditional/excluded.
- **Scope:** candidates in audit §24.91.4 and actual callers in §§24.85–24.90. Upstream source/build files remain read-only; outputs stay outside the repository under `/root/stage0-runner/task026-clean/task026k-attempt1/`.
- **Evidence:** existing pinned upstream variant reports (§24.122), prior 1,085-node import graph (§24.85.1), and caller/Host-Port evidence (§§24.85–24.91). Do not rerun dependency reports or App compilation.
- **Exclusions:** no Gradle/compiler/build/test/CI/device, no source/build/test/UI/Reader/schema edits, no dependency upgrades, no Phase B or Task 027.
- **Next:** complete the import/coordinate/Host-Port matrix, then reconcile the path-exact implementation addendum and blockers. No further App compile retry is authorized.

- **Task 026K preflight correction:** the pinned upstream uses Groovy `app/build.gradle`, `modules/rhino/build.gradle`, `modules/book/build.gradle`, root `build.gradle`/`settings.gradle`, and `gradle/libs.versions.toml`; no `.gradle.kts` variants exist. Exact correction is recorded in audit §24.123.1. The initial preflight stopped before any build or source mutation.

### 4.27.35 Task 026K result — Runtime source/import and Host Port dependency closure (2026-11-25)

- **Status:** completed read-only. All 33 path-exact candidate source files exist. Their 703 direct imports were indexed against 1,186 pinned source files: 489 internal owners resolved, 23 external package groups mapped to exact upstream coordinates/versions, zero unresolved imports, and five overload sites resolved by actual call receiver. 88 upstream Gradle dependency declarations and 10 plugin declarations were recorded. Full evidence and hashes: audit §24.124 and `/root/stage0-runner/task026-clean/task026k-attempt1/`.
- The reused 16-seed recursive source graph contains 1,085 nodes/9,983 import edges, 1,055 App + 30 Rhino nodes, and no `modules/book` nodes. It is a broad upper bound, not a minimal Runtime closure; exclude `:modules:book` from `:legado-runtime`.
- Core DTO boundary: `RowUi` and `ExploreKind` remain Runtime models; `FlexChildStyle` fields/defaults remain Runtime while `apply(View)` moves to an app host adapter. Glide/Media3, RSS screens, login UI, generated R resources and appCtx remain host-owned. ExploreInfoMap LRU/dirty-save behavior must be preserved through `ExploreCatalogPort`.
- **Open ports:** AppContextPort, ResourcePort, FileStoragePort, BookRepositoryPort, ChapterRepositoryPort, SearchResultRepositoryPort, SharedJsScopePort, LoginCallbackPort and FlexStyleLayoutAdapter are missing/incomplete. Existing/proposed ports are not yet fully wired. Room/Parcelable models require Room 2.8.4 and Parcelize 2.4.20; DB/schema stays app-owned.
- **Next:** finalize the path-exact Phase B addendum and test/acceptance matrix. No App compile retry under §24.119; no production source edit before addendum commit and required-list reread.
- **Disposition:** Task 026 Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.36 Task 026L preregistration — path-exact Phase B addendum freeze (2026-11-25)

- **Status:** registered; read-only. Re-read master and this category overview before registration.
- **Goal:** compare the exact current `:legado-runtime`, `:legado-rhino`, `:integration-contract` and relevant App Host Port implementations/build files with the 33-file upstream source/import/caller/dependency map, then freeze one path-exact Phase B addendum: file dispositions, typed Host Port signatures, dependency graph, test paths and acceptance gates.
- **Allowed:** current module build files and source/tests in `legado-runtime`, `legado-rhino`, `integration-contract`, root settings/build/version catalog, and only App source files that implement or inject the Runtime Host Ports/facade. Upstream remains read-only; reuse Task 026K evidence rather than repeat scans.
- **Outputs:** standalone implementation addendum under `docs/audits/`, plus audit/overview result records. Every candidate file must be COPY/ADAPT/SPLIT/HOST_ONLY/CONDITIONAL/EXCLUDE with evidence. Missing port signatures remain explicit blockers.
- **Hard constraints:** no Runtime→app cycle; no `:modules:book`; use `:legado-rhino`; Room database/schema stays in app; Glide/Media3/RSS/login UI and Flexbox View mutation stay host-side; preserve RowUi/ExploreKind/FlexChildStyle data and ExploreInfoMap LRU/dirty-save semantics.
- **No code/build/test action in 026L.** The user previously authorized Phase B, but the path-exact addendum must be committed and both required lists reread before any production edit. No App compile retry under §24.119.
- **Disposition:** Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

- **026L scope correction:** the current production composition root is `app/.../runtime/BadcatReadingEngineFactory.kt` + `BadcatSourceHttpGatewayFactory.kt` + `RhinoSourceScriptRuntime.kt`, called by SourceSearch/SourceBook/SourceCatalog and login UI activities. These are included in the read-only addendum audit; `SourceRuntime`/`RuntimeHostPort` in `integration-contract` are not the only runtime surface. See audit §24.125.1.

### 4.27.37 Task 026L result — Phase B path-exact implementation addendum frozen (2026-11-25)

- **Status:** completed as read-only design work. New addendum: `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md` (33 pinned candidate paths each have one explicit disposition; exact current App Runtime file destinations, target module graph, Host Port signature/blocker matrix, pinned dependency plan, test paths and acceptance gates are recorded).
- Current reality: App still composes the production source engine; `:integration-contract` contains most engine/parser implementation; `:legado-runtime` currently injects only seven upstream rule model classes plus `GsonExtensions.kt`; `:legado-rhino` is the isolated Rhino module. The five declared UI/WebView/browser/verification/product Host Ports have no production implementers/wiring in the inspected tree.
- Target: migrate the real pinned source/rule/JS/workflow implementation to `:legado-runtime`, preserve `:legado-rhino`, and keep HTTP/Cookie/Session/WebView/browser/verification/context/resources/files/database/UI/Reader adapters in App. Do not keep duplicate/shadow Legado models or a second production implementation in `:integration-contract`.
- Missing typed ports remain explicit blockers: source execution state, Cookie/Session, full HTTP, Cache/Variable, SharedJsScope, AppContext/Resource, FileStorage, Book/Chapter/SearchResult repositories, ExploreCatalog, LoginCallback, replacement/config/notification and FlexStyle adapter. No guessed signatures were added.
- No production source/build/test/schema/UI/Reader edits, Gradle/build/test/CI/device action or App compile retry occurred. This task is a design freeze, not Phase B implementation or compatibility proof.
- **Next mandatory gate:** commit addendum and records, reread master + this category overview, then register the first bounded Phase B implementation task before any production edit.
- **Disposition:** Phase A remains open; Phase B not started; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.38 Task 026M preregistration — first bounded Phase B source-model ownership slice (2026-11-25)

- **Task ID:** `R3-S0-T026-PHASE-B-CORE-UI-MODEL-026M`; status registered / not started. Start HEAD `088e8c5369d09f9e3d9e5bc4408a5d0cbd5315a0`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** move exact pinned `RowUi`, `ExploreKind` and `FlexChildStyle` data contracts to `:legado-runtime`, remove duplicate App model definitions, and split `FlexChildStyle.apply(View)` into an App-only adapter. Preserve every JSON field/default, Type constant, equality/hashCode, style fallback and layout mapping.
- **Exact files:** add the three models under `legado-runtime/src/main/java/io/legado/app/data/entities/rule/`; remove the three App duplicates under `app/src/main/java/io/legado/app/data/entities/rule/`; add `app/src/main/java/app/badcat/client/runtime/FlexStyleLayoutAdapter.kt`; add `legado-runtime/src/test/kotlin/io/legado/runtime/PinnedLegadoUiModelContractTest.kt`. Existing App test `PinnedLegadoRuleModelsTest.kt` remains unchanged.
- **Evidence:** the three current App files are byte-identical to pinned upstream (hashes and source caller evidence in audit §24.127). No current Badcat App production caller exists beyond the model declarations; upstream UI callsites are not imported as product UI.
- **Validation:** focused `:legado-runtime:testDebugUnitTest` only; source hashes, unique FQCN ownership, no App production model copy, no Runtime View/Flexbox import, model JSON/default/equality and adapter mapping review. **No App compile/test/assemble retry** under §24.119; host adapter compilation remains unverified.
- **Exclusions:** no other Runtime source migration, no Room/schema/database, no UI/Reader changes, no dependency upgrade, no CI, no Task 027 or Stage-1.
- **Next:** complete this isolated model ownership slice and its Runtime-only tests, write exact results, reread required lists, then register the next Phase B task. Stage-0 remains not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.39 Task 026M result — canonical UI-model Runtime ownership slice (2026-11-25)

- **Status:** completed for the bounded model ownership scope. Exact pinned `RowUi.kt` and `ExploreKind.kt` moved to `:legado-runtime`; duplicate App definitions removed. `FlexChildStyle` data fields/defaults/equality/align mapping moved to Runtime; `apply(View)` moved to App-only `FlexStyleLayoutAdapter`. Runtime has no View/Flexbox imports. Exact source hashes and caller scope are in audit §24.128.
- Added `PinnedLegadoUiModelContractTest.kt`; `:legado-runtime:testDebugUnitTest` passed: 6 tests, 0 failures, 0 errors, 0 skipped. Gradle 8.14.4, JDK 21.0.13.1, offline, only Runtime tasks. Exact log/JUnit/classes JAR hashes are in audit §24.128.
- **Limit:** App test, App compile and adapter compilation/runtime were not run because §24.119 forbids any further App compile retry. The adapter is not wired to a current Badcat production caller; no Legado UI was imported. No CI, Room/schema, UI/Reader or data migration changes.
- **Next:** preregister a BookSource canonical-model/file-catalog/Room-annotation decision slice before moving BookSource or changing persistence. BaseSource lifecycle and remaining Host Ports stay blocked.
- **Disposition:** Phase A remains open; Phase B has begun with this one bounded slice; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.40 Task 026N preregistration — canonical BookSource model/file-catalog boundary (2026-11-25)

- **Task ID:** `R3-S0-T026-PHASE-B-BOOKSOURCE-CANONICAL-MODEL-026N`; registered / not started. Start HEAD `373e2440e5f1cfbc68472e773ce0cb9f9adb04f5`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** decide how the exact upstream `BookSource`/`BaseSource` model becomes the one Runtime source model while preserving the current App AtomicFile catalog, full JSON/import/export, source identity, flags, cookies/login state and all production callers.
- **Scope:** read-only upstream BaseSource/BookSource/BaseBook declarations and directly required persistence evidence; current `ReadingEngine`/`SourceRuntime`/`SourceReadingEngine`/`LegadoBookSourceCodec` plus App `FileBookSourceCatalog`, factory, Rhino runtime, cookie/session adapters and corresponding tests. Reuse audit §§24.51, 24.70, 24.82, 24.91–24.92, 24.124–24.128.
- **Outputs:** exact upstream field/default/null/Room/Parcelable/serialization matrix; current DTO/raw JSON codec comparison; import/export/enable/remove/replace/order and caller map; lossless canonical-model/file-adapter decision; BookSourceCatalog/SourceExecutionState/Cookie/Session port requirements; Room annotation dependency separated from schema/compiler decision; exact migration tests and blockers.
- **Hard constraints:** no shadow BookSource DTO, no lost unknown fields, no App DAO/Context/R/UI in Runtime, no Room schema v1, no database/data migration or dual-write. `BaseSource` cannot move without lifecycle Host Ports. No App compile retry under §24.119.
- **Exclusions:** no source/build/test/schema/UI/Reader edits, no Gradle/build/test/CI/device/network, no Task 027 or full-compatibility claim.
- **Next:** complete this read-only model/data-owner decision, then register a bounded model/catalog adapter migration only if the lossless mapping and mandatory Host Ports are proven. Stage-0 remains not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.41 Task 026N result — canonical BookSource model/file-catalog boundary (2026-11-25)

- **Status:** completed read-only. Canonical Runtime source model must be pinned upstream `io.legado.app.data.entities.BookSource` (33 fields, six typed rule objects, URL-key identity and exact helper semantics). Current `app.badcat.engine.BookSource` and `LegadoBookSource` are shadow DTOs; six rules are raw JSON strings and defaults/equality/identity differ. Full field and 29-method BaseSource matrix: `docs/audits/legado-runtime-3.0-booksource-model-boundary.md`.
- **Blocker:** upstream BookSource is a final data class implementing BaseSource, whose 29 methods own JS/login/header/Cookie/AES/session/cache/shared-scope/HTTP/rate-limit/Explore side effects. A wrapper cannot subclass it; BaseSource cannot move as-is into Runtime. A typed per-source delegate preserving JS API and self identity must be frozen first.
- **Data owner:** keep App AtomicFile catalog and raw JSON preservation. Do not introduce Room schema v1, Room DB/compiler/KSP, AppDatabase or dual-write. `room-common:2.8.4` may satisfy annotations only; Parcelize 2.4.20 already exists in Runtime. The current catalog rejects sourceUrls manifests in its actual import path and has fewer management operations than upstream DAO.
- **Lifecycle:** factory catalog currently uses default no-op invalidation callback; SourceCatalogActivity separately wires `clearSourceState`. Centralize through SourceExecutionStatePort.
- **Next:** register a dedicated BaseSource typed Host Port/delegate contract closure task before moving BookSource/BaseSource. No source/build/test action in 026N.
- **Disposition:** Phase A remains open; Phase B has begun only with Task 026M; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.42 Task 026O preregistration — BaseSource typed Host Port/delegate closure (2026-11-25)

- **Task ID:** `R3-S0-T026-PHASE-B-BASESOURCE-HOST-PORT-CLOSURE-026O`; registered / not started. Start HEAD `3eea177532d100d0846349741fdc21e06524d576`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** resolve the 29 BaseSource methods plus inherited JsExtensions surface and all actual callsites; decide whether a per-source typed Host Services attachment preserves `BookSource : BaseSource`, `getSource() === this`, JS method ABI and concurrency without a global service locator.
- **Scope:** read-only pinned BaseSource/BookSource/JsExtensions/SharedJsScope/JsSourceEngine/AnalyzeRule/AnalyzeUrl/source workflow/login bridge files; current Badcat Runtime Host Port/Rhino/cookie/session/cache/file/catalog adapters and matching tests. Reuse 026K–026N evidence; search-only BaseSource implementer/reference index allowed.
- **Outputs:** exact JS/JVM API/overload/annotation/callsite matrix; typed Host Port method signatures with null/error/thread/cancel/callback/lifecycle semantics; per-source attachment design comparison including Gson/Room/Parcelable/copy restoration; all implementers; exact tests and BookSource migration GO/NO-GO.
- **Hard constraints:** no `Map<String,Any?>`, reflection bag, global service locator, ThreadLocal shortcut, no-op or shadow DTO. Preserve source identity and all JS-visible behavior. No App compile retry under §24.119.
- **Exclusions:** no source/build/test/schema/UI/Reader changes, no Gradle/build/test/CI/device/network, no Room schema/data migration, no Task 027.
- **Next:** register BaseSource/BookSource implementation only if the per-source host bridge is proven; otherwise stop and reopen architecture decision. Stage-0 remains not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

- **026O scope amendment:** search-only implementer inventory found additional shared `BaseSource` implementations in upstream `RssSource`, `HttpTTS`, anonymous `BookCover` and `SourceNavigationBridge` delegation, plus Review/Reader/Login/Verification/WebView callsites. Exact files are listed in audit §24.131.1 and are read only at BaseSource boundaries; these product features remain App-side and are not imported into Runtime.

- **026O scope amendment 2:** added exact read-only imported owner files for CacheManager, CookieStore/CookieManager, ConcurrentRateLimiter, AppConfig/Theme/ReadBookConfig, Android-ID/AES, SourceHelp, AppLog/EventBus, File/Archive/LibArchive, BackstageWebView/SSL, BatchContentContext and VideoPlay. Exact paths and ownership boundary are audit §24.131.2; read only methods used by BaseSource/JsExtensions.

### 4.27.43 Task 026O result — BaseSource JS ABI and per-source Host Port closure (2026-11-25)

- **Status:** completed read-only. Pinned upstream API has 175 unique method signatures across `BaseSource`/`JsExtensions`/`JsEncodeUtils`, including 77 `@JavascriptInterface` annotations. Exact method tables: `task026o-attempt1/`.
- Current Badcat source object is login-only (11 methods); 14 BaseSource methods and 17 JsExtensions names are missing. `java.getSource()` returns a Map, not BaseSource; `sourceApi` and `baseUrl` bindings are absent; current tests codify this reduced ABI. Current SourceScriptRuntime is DTO/String-only.
- **Selected design:** preserve the exact BookSource object and attach a typed per-instance Host Services sidecar, ignored by Room/Gson/Parcelable and hidden from Rhino. No wrapper/global service locator/ThreadLocal/Map bridge. Concrete BookSource casts in AnalyzeRule make wrapper substitution unsafe.
- **Still blocked:** five Host Port declarations have zero App implementations; HTTP options, WebView/browser/verification single-flight, CookieStore sync, cache LRU/TTL, dynamic rate update and batch-content save-token path remain incomplete. Full matrix and evidence: `docs/audits/legado-runtime-3.0-basesource-host-port-contract.md`.
- **Next:** execute Task 026L read-only Phase B addendum freeze using 026K–026O evidence; no more source edits until the addendum is committed and both required lists are reread.
- **Disposition:** Phase A remains open; Phase B limited to Task 026M DTO slice; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

- **026L snapshot refresh:** current documentation HEAD is `8c95fed9728f88d2610755fd597e10eeb17c42c1`; upstream pin unchanged. Task 026L must consume 026K–026O evidence and freeze the full path-exact Phase B addendum read-only. No code/build/test edit is authorized in 026L.

- **026L scope amendment 3:** inspect `legado-runtime-poc` build, source-closure evidence and manifest read-only. It is included in settings but not depended on by App; final addendum must classify it as quarantined/excluded from production graph, without editing it.


### 4.27.44 Task 026L snapshot refresh result — Phase B addendum and POC quarantine (2026-11-25)

- **Status:** completed read-only at Badcat refresh start HEAD `4e51c9c210c33e3784070e8a557b8c3f4ab54b9c`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Both tracked worktrees were clean.
- Refreshed `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md` (SHA-256 `be29cfe61ea2646e06bab8f74f5c34b5a4de0b7eae290d45c4028e95b16f256b`) to consume 026M–026O evidence and the POC scope amendment. Current `:legado-runtime` owns RowUi/ExploreKind/FlexChildStyle plus eight injected rule/serialization sources; the App FlexStyle adapter remains uncompiled under §24.119.
- `:legado-runtime-poc` remains a quarantined historical probe: included in settings, no App dependency edge, 12 injected pinned sources, no Kotlin `src/main` source. Excluded from production dependencies; no cleanup/edit.
- BaseSource ABI inventory: 175 unique signatures and 77 JS annotations. Current Badcat source/java bridge remains incomplete. Per-source Host Services is only a selected design direction; public cross-module owner visibility, all BaseSource implementers, source-type mapping, attachment lifecycle and typed port semantics remain unproven. No BookSource/BaseSource migration authorization.
- Corrected Host Port matrix and 64-source hash evidence are under `/root/stage0-runner/task026-clean/task026l-refresh-attempt1/`. Exact result and hashes: audit §24.125.4.
- **No** production source/build/test/manifest/schema/UI/Reader edit, Gradle/build/test/CI/device/network action or App compile retry. Phase B has begun only with Task 026M's bounded UI-model slice (Runtime tests 6/6); Phase A remains open, Task 027 blocked, Stage-0 not accepted, Stage-1 **NO-GO**, full compatibility **NOT ESTABLISHED**.
- **Next:** after this documentation commit, reread the master and third-category required lists, then register Task 026P for read-only exact typed Host Port signature closure. Do not begin BookSource/BaseSource migration before the signature freeze and separate owner proof.


### 4.27.45 Task 026P preregistration — exact typed BaseSource Host Port signature freeze (2026-11-25)

- **Task ID:** `R3-S0-T026-PHASE-B-HOST-PORT-SIGNATURE-FREEZE-026P`; registered / not started. Start HEAD `facdb5f8e7c636680a3047daa5abefddf71d79a3`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** freeze exact method-level Host Port signatures and semantics for BaseSource/JsExtensions before implementing the public per-source owner. Map all 175 API signatures to Runtime core, typed host owner or App-only product behavior; do not repeat completed inventories.
- **Scope:** exact pinned BaseSource/BookSource/RssSource/HttpTTS/BookCover/SourceNavigationBridge, JsExtensions/JsEncodeUtils, SharedJsScope/JsSourceEngine, AnalyzeRule/AnalyzeUrl and source workflow; CacheManager/CookieStore/CookieManager/rate limiter/config/identity/crypto/file/archive/WebView/browser/verification/EventBus/batch-content owners; current Badcat RuntimeHostPort/Rhino/session/cookie/cache/file/catalog adapters and exact callers/tests already registered in audit §§24.131–24.132.
- **Outputs:** method-level typed port matrix with exact owner/caller references, nullable/default/result/error, thread/CoroutineContext/cancel/timeout/callback/lifecycle semantics, all BaseSource implementers, cross-module owner visibility, source type and reattachment requirements, focused tests and GO/NO-GO. Candidate signatures without source evidence remain open.
- **Constraints:** read-only; no source/build/test/Gradle/CI/device/network/App compile changes, no BookSource/BaseSource migration, no Room/schema, no no-op/Map/global locator/ThreadLocal/wrapper shortcut, no POC cleanup, no Task 027/Stage-1. Preserve original Badcat product UI and pinned upstream behavior.
- **Dependency:** Task 026L addendum refresh committed at predecessor HEAD `b39a540c8d8f8854b5e2141177b7cd590b35d93d`; both required lists were reread from that committed HEAD before this registration.
- **Scope amendment:** include only `ui/rss/read/RssJsExtensions.kt` and `ui/login/SourceLoginJsExtensions.kt` as the shared App-side `JsExtensions` implementation and its Login UI subclass; read exact bridge/context methods only. See audit §24.125.6.
- **Next:** after this registration commit, reread both required lists from the new HEAD, then execute 026P read-only. A separate owner implementation/proof task must follow before BookSource/BaseSource migration.

### 4.27.46 Task 026P result — exact BaseSource Host Port signature freeze (2026-11-26)

- **Status:** completed as a bounded read-only source/API-to-owner mapping. Full method-level table: docs/audits/legado-runtime-3.0-basesource-host-port-signature-matrix.tsv (177 declaration rows / 175 unique signatures; 77 @JavascriptInterface annotations). Typed contract and exact semantics: docs/audits/legado-runtime-3.0-basesource-host-port-signature-freeze.md.
- **Key decision:** preserve exact BaseSource identity and a typed per-instance Host Services sidecar; no wrapper/global locator/ThreadLocal/Map. Keep ConcurrentRateLimiter, SourceLock and SharedJsScope in Runtime core. Keep Cookie/Session/Cache/Variable/HTTP/WebView/Browser/Verification/File/Archive/AppContext/Config/Notification/UI/ProductEvent/BatchContent/Explore as distinct typed capabilities.
- **Critical blocker:** the 026O internal sidecar owner cannot be called by App as a normal cross-module Kotlin API. A public Kotlin-visible/JVM-synthetic typed attachment API is only a candidate; Rhino reflection, cross-module compile, Gson/Room/Parcelize exclusion and copy/import/restore reattachment must be proven before BookSource migration. RssSource, HttpTTS and BookCover.CoverRule are additional App-side BaseSource implementers; SourceNavigationBridge delegates to the original instance.
- **Context correction:** current model-neutral SourceExecutionContext loses the full CoroutineContext/navigation-suppression element, requires a non-null Job and nonblank source name, and uses sourceId where upstream requires generic getKey(). The replacement must preserve nullable tag, source type, caller and the full active CoroutineContext.
- **App-side bridge separation:** RssJsExtensions, SourceLoginJsExtensions and WebJsExtensions remain App-only; WebView page RPC is not normal Rhino source execution. Login UI v2 remains App UI but calls typed BaseSource methods with Book/BookChapter.
- **No execution claim:** no source/build/test/Gradle/workflow/schema/UI/Reader edit, no App compile retry, build/test, dependency resolution, DEX/R8, CI or device run. No dynamic behavior parity is claimed.
- **Gate:** 026P static inventory complete; Host Port implementation, public sidecar ABI, compiled App ABI/reflection, Release R8 and dynamic HTTP/Cookie/cache/Explore/WebView/browser/image/login/batch tests remain NOT MET. BookSource/BaseSource migration remains NO-GO; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** register the public typed sidecar visibility/serialization/reattachment proof as a separate bounded task before any BookSource/BaseSource migration. No further App compile retry under §24.119.

### 4.27.47 Task 026Q preregistration — public sidecar visibility and serialization mechanism probe (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-BASESOURCE-SIDECAR-ABI-PROBE-026Q; registered / not started. Start HEAD 51e7a9a0994d2b42b9b34a39eb0f29a647394db5; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** prove or reject the candidate public Kotlin-visible/JVM-synthetic per-source Host Services attachment mechanism across a separate Runtime/App Kotlin module boundary, and inspect whether Rhino exposes it to JavaScript. Verify the body-property transient/Room-ignore/Parcelize-ignore and copy/reattachment mechanism with a minimal scratch model.
- **Allowed:** docs-only repository changes; temporary scratch source/classes/JARs/dumps/reports under /tmp/task026q-sidecar-probe/. Use only compiler/runtime/Gson/Room/Parcelize/Rhino artifacts already cached on the runner.
- **Probe:** compile separate Runtime and App consumer Kotlin modules; javap -p -v; Java reflection; pinned Rhino wrapper + JS visibility if its exact runtime JAR is already available; Gson serialization and body-property copy; Room Ignore and Parcelize IgnoredOnParcel metadata. Distinguish source-level Kotlin visibility, JVM synthetic flags, Java reflection and actual Rhino script visibility.
- **Hard stops:** no network/download/tool install/Gradle cache injection; no App compile retry, no production/test/build/Gradle/schema/UI/Reader edit, no full APK/DEX/R8, no CI/device, no BookSource/BaseSource migration or Task 027. Missing cached artifacts stop only the corresponding sub-check as NOT ESTABLISHED.
- **Acceptance:** exact scratch source and artifact hashes; cross-module compile, JVM descriptor/ACC_SYNTHETIC, Java reflection and Rhino JS visibility results; Gson/Room/Parcelize metadata; copy/reattachment finding; explicit remaining gap between minimal mechanism and real BookSource/all BaseSource implementers.
- **Dependency:** 026P static signature/owner freeze at commit 51e7a9a0994d2b42b9b34a39eb0f29a647394db5. 026P remains complete as static inventory; actual Host Port implementation and compiled App ABI/R8/dynamic parity remain NOT MET.
- **Next:** after this registration commit and required-list reread, execute only the bounded scratch probe. The result does not itself authorize production migration. Stage-0 remains in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.48 Task 026Q result — public @JvmSynthetic sidecar owner rejected by pinned Rhino (2026-11-26)

- **Status:** bounded scratch mechanism probe complete. Result and exact artifact hashes: /tmp/task026q-sidecar-probe/RESULT.md and RESULT.sha256. Pinned upstream remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Cross-module:** Kotlin 2.4.20 Runtime and App consumer compile succeeded; the App consumer called public @JvmSynthetic attach/read methods. Java reflection returns them as public synthetic methods. A separate internal-member consumer fails with “cannot access”; internal compiles to a public mangled non-synthetic JVM method.
- **Rhino:** actual pinned HtmlUnit CoreJS + pinned upstream RhinoWrapFactory/CatchableNativeJavaObject path returns JS types function|function|function for attachHostServices, requireHostServices and an ordinary method. Pinned JavaMembers has no Method.isSynthetic filtering; RhinoClassShutter only filters classes. **@JvmSynthetic is not sufficient to hide an owner API from source scripts; reject this design as-is.**
- **Sidecar annotations:** minimal private body property marked transient + Room Ignore + Parcelize IgnoredOnParcel is omitted from Gson and generated writeToParcel; Room Ignore appears in classfile metadata (BINARY retention, so Java reflection returns false). Data-class copy does not carry the sidecar, while equality/hash ignore it; explicit reattachment after copy is mandatory. Actual Android Parcel roundtrip, Room processor and real BookSource behavior were not run.
- **Scope:** minimal probe only, not real BookSource or all BaseSource implementers. No tracked source/build/test/Gradle/workflow/schema/UI/Reader change, no App compile/build/test/Room KSP/DEX/R8/CI/device/network.
- **Gate:** 026Q complete for the bounded probe; public synthetic attachment methods rejected with current Rhino. Sidecar body property remains a candidate only with real BookSource reattachment proof. Phase A remains open; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** register a read-only Rhino member-filter feasibility probe using a scratch wrapper/marker to determine whether host-only attachment methods can be hidden while all existing non-synthetic JS APIs remain visible. No production Rhino/Runtime edit in that probe.

### 4.27.49 Task 026R preregistration — Rhino host-member filter feasibility probe (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-RHINO-MEMBER-FILTER-PROBE-026R; registered / not started. Start HEAD a7d5b71ba798687355a0a1bf975536c7836c33e4; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** 026Q showed public @JvmSynthetic owner methods are visible as JavaScript functions through the exact pinned Rhino wrapper.
- **Goal:** test a method-level marker and scratch CatchableNativeJavaObject/WrapFactory filter that hides only host-only attachment methods while preserving ordinary/inherited source-visible methods and overload behavior.
- **Allowed:** docs-only repository registration; all scratch source/classes/JARs/dumps/logs under /tmp/task026r-rhino-filter-probe/. Use only already-cached pinned Rhino/HtmlUnit/compiler artifacts.
- **Probe:** inspect pinned wrapper method lookup; compile a scratch object with ordinary methods plus marker-annotated @JvmSynthetic owner methods; wrap through a scratch filter based on the pinned CatchableNativeJavaObject; evaluate JS visibility and host-side Kotlin/Java invocation; test inherited and mixed-overload names.
- **Acceptance:** exact artifact hashes, filter interception point, JS output showing host methods hidden and ordinary APIs visible, inherited/overload behavior, and explicit real-BookSource limitations.
- **Hard stops:** no network/install/cache injection, no App compile retry, no production Rhino/Runtime/test/build/Gradle/schema/UI/Reader edits, no App/Runtime build, no APK/DEX/R8/CI/device, no migration or Task 027. If mixed overloads or existing script APIs cannot be preserved, reject the design.
- **Dependency:** Task 026Q result at commit a7d5b71ba798687355a0a1bf975536c7836c33e4: public @JvmSynthetic methods are Rhino-visible; minimal transient/Room Ignore/Parcelize body sidecar is not copied by data-class copy().
- **Next:** after registration commit and required-list reread, run only the scratch filter feasibility probe. No production code changes are authorized by a positive scratch result. Phase A remains open; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.50 Task 026R result — method-level Rhino host-member filter feasibility (2026-11-26)

- **Status:** bounded scratch feasibility probe complete. Result and hashes: /tmp/task026r-rhino-filter-probe/RESULT.md and RESULT.sha256. Pinned upstream remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Positive:** pinned CatchableNativeJavaObject is open; a scratch subclass can filter runtime-retained marked methods in get/has/getIds while delegating visible methods to super and retaining CatchableJavaMethodCache behavior. Actual pinned Rhino JS hides unique marked methods (undefined, not in, not own property, absent from Object.keys); marked superclass and interface-default methods are also hidden. Ordinary getKey/getTag/ordinaryMethod remain callable. Separate App Kotlin consumer can still call the public @JvmSynthetic methods.
- **Required constraint:** a name with mixed marked/unmarked overloads fails open; both overloads remain callable. Host-only attachment/accessor names must be reserved, unique and non-overloaded. No collision with existing script-visible API names.
- **Marker placement:** define a runtime-retained function annotation in :legado-rhino (or neutral shared module); Runtime depends on Rhino, but Rhino must not depend on Runtime. Mark concrete implementation/override methods. Filter get, has and getIds. Preserve RhinoWrapFactory special factories and list/map/array paths.
- **Limit:** ordinary Java-object path only; not all 77 upstream JS methods, real BookSource/BaseSource implementers, Release R8 retention, marker retention under R8, performance or dynamic App behavior. No production changes/build/test/App compile/DEX/R8/CI/device/network.
- **Gate:** 026R complete as bounded scratch feasibility; candidate marker filter is viable only with unique method names and no overloads. No production Rhino/Runtime edit is authorized by this result. Phase A remains open; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** register a read-only BookSource creation/copy/Room/Parcelable/Gson/import/restore and BaseSource implementer attachment-site inventory before any sidecar implementation.

### 4.27.51 Task 026S preregistration — BookSource sidecar lifecycle and BaseSource attachment-site inventory (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-BOOKSOURCE-SIDECAR-LIFECYCLE-INVENTORY-026S; registered / not started. Start HEAD 8642e06b8e56f2a220eef34fad000170ba342a5b; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** map every BookSource creation/copy/Room/Gson/Parcelable/import/export/backup/restore/update/delete route and every BaseSource implementer/delegate; determine exact same-object Host Services attach/reattach/invalidation sites before implementation.
- **Allowed:** docs-only repository updates; read pinned upstream/current Badcat source and caller/build/test declarations. Temporary inventories under /tmp/task026s-sidecar-lifecycle/. No tracked source/test/build edit.
- **Probe:** constructors/factories; BookSource.copy and copy-like reconstruction; JSON/Gson adapters; Room DAO materialization/read/write callsites; Parcelable/Intent transport; import/export/API/MCP/legacy/backup restore; current Badcat shadow DTO/catalog/runtime factories; all BaseSource implementers and SourceNavigationBridge delegation.
- **Acceptance:** line-backed lifecycle matrix, DAO bypass/materialization analysis, BaseSource implementer matrix, attach/reattach/invalidate points, same-object java/source/sourceApi identity requirements, source key/tag/type/full CoroutineContext and focused dynamic tests still required.
- **Hard stops:** no production/test/Gradle/schema/UI/Reader changes; no build/test/Room processor/DEX/R8/CI/device/network; no App compile retry; no sidecar/filter implementation; no Task 027 or Stage-1.
- **Dependency:** 026P–026R results: 175 unique BaseSource/JsExtensions/JsEncodeUtils signatures; @JvmSynthetic alone is Rhino-visible; method-level marker filtering is a scratch candidate only with unique non-overloaded host names; data-class body sidecar is not copied and requires reattachment.
- **Next:** after registration commit and required-list reread, execute the read-only lifecycle inventory. A later implementation task must be separately registered and remain subject to Phase A gate. Stage-0 remains in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.52 Task 026S result — BookSource sidecar lifecycle inventory (2026-11-26)

- **Task:** R3-S0-T026-PHASE-A-BOOKSOURCE-SIDECAR-LIFECYCLE-INVENTORY-026S; bounded static inventory complete. Preregistered at HEAD 8685e759207b00d4f52a28425a056bf5b724eead; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** /tmp/task026s-sidecar-lifecycle/RESULT.md (SHA-256 3ce8bab2f860c8817400128234aed9139c39717baa7f9fb3c36abe7d445c6db2); complete direct BookSource DAO caller list and constructor/copy/deserialization/BaseSource inventories are stored alongside it.
- **Key finding:** BookSource is an @Entity/@Parcelize BaseSource; source instances are created by direct constructors, Gson/JSON import and JS config, Room materialization, backup restore, legacy conversion, replacement roundtrip and synthetic AutoTask/MCP paths. A body sidecar is not copied by data-class copy (026Q only proved this on a minimal scratch model). BookSource implements BaseSource alongside RssSource, HttpTTS and BookCover.CoverRule; SourceNavigationBridge creates an anonymous BaseSource delegation proxy.
- **DAO closure:** 175 direct bookSourceDao references across 62 main-source files; 79 full BookSource entity-returning read references, 43 BookSourcePart/projection reads, remaining writes/aggregates/flows/checks. Room has no discovered sidecar attachment callback; SourceHelp.getSource alone is not a complete attach point. ReadBook/ReadManga/AudioPlay/VideoPlay hold active source references.
- **Rhino:** App.initRhino registers NativeBaseSource.factory for BookSource/RssSource/HttpTTS. NativeBaseSource already filters setter accessors and restricts variable writes; any 026R marker filter must compose with that factory and cover the navigation proxy. CoverRule follows a different wrapper path.
- **Parcelable:** BookSource is Parcelable, but no direct BookSource Intent/bundle parcel transport was found; routes pass keys/URLs/types and reload from Room.
- **Design candidates:** bind after runtime-bound Room reads, JSON/legacy/JS config/import/replacement/restore parses, edit copies and synthetic construction; invalidate active owners on delete/URL change/replacement with existing mutation-origin order; resolve SourceNavigationBridge to original owner. This is not implementation or dynamic proof.
- **Still NOT MET:** real BookSource Room/Gson/Parcelize/copy behavior, every Runtime entrypoint bind, active holder/script invalidation, NativeBaseSource filter integration, SourceNavigationBridge/java-source-sourceApi identity and product-specific RSS/TTS/CoverRule adapters. No build/test/Room processor/DEX/R8/CI/device/network was run.
- **Gate:** Phase A open; broad BookSource/BaseSource Phase B migration blocked (bounded Task 026M UI-model slice already completed); Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** register a separately scoped design/proof task for the BookSource-only Host Services binding and NativeBaseSource marker-filter integration; do not start production implementation under 026S.

### 4.27.53 Task 026T preregistration — NativeBaseSource marker-filter/delegation proof (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-NATIVEBASESOURCE-MARKER-DELEGATION-PROOF-026T; bounded scratch probe complete, production integration not authorized. Registration start HEAD fce2948464f0492f895609b06fecb1a1e36f5100; execution repository HEAD 221a2219ca8b2e054a519309d9f708e099e0b99f; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** test the 026R marker filter composed with the actual pinned NativeBaseSource special wrapper and a Kotlin BaseSource delegation proxy; preserve Rhino visibility, setter/variable semantics and original source/Host Services identity.
- **Allowed:** docs-only repository changes; scratch under /tmp/task026t-nativebase-filter-probe/; use only already-cached pinned Rhino/HtmlUnit/compiler artifacts. No network/download/cache injection.
- **Probe:** compose marker filtering into a scratch NativeBaseSource copy while preserving existing has/get/put; verify unique hidden host accessors, ordinary APIs, inherited methods, getIds/enumeration, setter hiding except setVariable, variable property write and mixed-overload fail-open; compile a Kotlin BaseSource by original proxy, inspect delegated method annotations/flags and prove it resolves the original source owner; compare registered special factory paths for BookSource/RssSource/HttpTTS with generic SourceNavigationBridge/CoverRule paths.
- **Acceptance:** exact hashes, pinned Rhino JS visibility output, NativeBaseSource setter/variable behavior, Kotlin delegation/JVM annotation evidence, original-source identity, and explicit limits versus real BookSource/Room/Parcelize/Release R8.
- **Exclusions:** no production Rhino/Runtime/App edits, App compile retry, Gradle/build/test, Room/KSP/Parcelize, DEX/R8/APK, CI/device/network, BookSource/BaseSource migration or Task 027. Positive scratch evidence does not authorize production integration.
- **Status correction:** Phase A remains open. The broad BookSource/BaseSource Phase B migration remains blocked; the only bounded Phase B implementation slice already completed is Task 026M's UI-model ownership work. Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Result:** /tmp/task026t-nativebase-filter-probe/RESULT.md SHA-256 93ae91f75592c5d6647712fc71214433a3e8109a2d86fc4dd0334f5c6707cdc3; scratch hash manifest HASHES.txt SHA-256 57bae7e0483c54fbd19736bdf581e94d0a69440a3686f99ffc11833f009be6c3; Rhino output SHA-256 58720a5884985488f36fb07cee1b8d96bfa118e1228dc43891bfb1debb6ce089. Exact NativeBaseSource copy and pinned Rhino/HtmlUnit artifacts were used; all scratch compiles and Rhino execution exited 0. Unique marked Host Services names were hidden from read/has/own-property/enumeration; ordinary source methods remained callable; mixed overloads failed open; Kotlin delegation proxy retained marker+ACC_SYNTHETIC and resolved the original source/Host Services owner. setVariable and variable writes remained functional.
- **Caveat:** generated setKey/setTag reads are undefined but those names still appear in Object.keys(source), because pinned NativeBaseSource does not override getIds. Scratch BookSource/RssSource/HttpTTS/CoverRule types and navigation proxy are stand-ins; real model/SourceNavigationBridge/JsSourceEngine execution, Room/Gson/Parcelize, Release R8, and dynamic lifecycle are not proved. The java/source/sourceApi identity was explicitly assigned by the scratch runner, not verified through real production injection.
- **Gate:** Task 026T is complete only as bounded scratch feasibility evidence. Phase A remains open; broad BookSource/BaseSource Phase B migration remains blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** after the result commit and rereading both required lists, register a narrowly scoped production design/compatibility task for marker-filter integration across NativeBaseSource and generic/delegated BaseSource paths, including an explicit decision on setter enumeration. Do not modify production code or start Task 027 under Task 026T.


### 4.27.54 Task 026T result — NativeBaseSource marker filter and delegated-source identity (2026-11-26)

- **Status:** bounded scratch feasibility probe complete; no production integration. Registration start HEAD fce2948464f0492f895609b06fecb1a1e36f5100; execution HEAD 221a2219ca8b2e054a519309d9f708e099e0b99f; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** /tmp/task026t-nativebase-filter-probe/RESULT.md SHA-256 93ae91f75592c5d6647712fc71214433a3e8109a2d86fc4dd0334f5c6707cdc3; HASHES.txt SHA-256 57bae7e0483c54fbd19736bdf581e94d0a69440a3686f99ffc11833f009be6c3; Rhino output SHA-256 58720a5884985488f36fb07cee1b8d96bfa118e1228dc43891bfb1debb6ce089.
- Exact copied NativeBaseSource source matched the pinned file byte-for-byte. App.initRhino registers NativeBaseSource.factory for BookSource/RssSource/HttpTTS. Scratch Kotlin 2.4.20/JDK 21 compilation and pinned Rhino/HtmlUnit execution succeeded; this was not a Gradle build or project test.
- Positive: unique marked Host Services methods are hidden from Rhino get/has/own-property/enumeration; ordinary getKey/getTag/ordinaryMethod remain callable. Kotlin BaseSource delegation emits marked ACC_PUBLIC|ACC_SYNTHETIC methods; Rhino hides them; proxy getSource() and Host Services lookup resolve to the original object/owner. setVariable and variable writes work; unrelated tag assignment is ignored. Mixed marked/unmarked overloads fail open, so host-only names must be unique and non-overloaded.
- **Setter enumeration nuance:** generated setKey/setTag property reads are undefined but Object.keys(source) still lists these names. NativeBaseSource overrides has/get/put, not getIds. Do not claim setter names are completely absent from enumeration.
- Limit: model classes and delegation proxy are scratch stand-ins, not real BookSource/RssSource/HttpTTS/CoverRule/SourceNavigationBridge. The java/source/sourceApi alias was explicitly assigned by the scratch runner, not proven through real JsSourceEngine injection. No real Room/Gson/Parcelize/copy/reattachment, active lifecycle, Release R8/DEX, all JS API/overload, product or device validation.
- No tracked production/test/build/Gradle/workflow/schema/UI/Reader changes; no App compile retry, Gradle build/test, Room/KSP/Parcelize, APK/DEX/R8, CI, device or network.
- **Disposition:** Task 026T complete as bounded scratch feasibility only. Phase A remains open; broad BookSource/BaseSource Phase B migration remains blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** register a separately scoped production design/compatibility task for NativeBaseSource and generic/delegated BaseSource filter integration, including setter enumeration behavior. No production edits or Task 027 under this result.

### 4.27.55 Task 026U preregistration — production Rhino host-member filter integration contract (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-RHINO-HOST-MEMBER-FILTER-INTEGRATION-CONTRACT-026U; completed as a bounded read-only design/compatibility audit, no production implementation. Registration start HEAD 5bb800baca4de2e59ebf4d7a8f9901ac9261efad; audit execution HEAD 851bdc0c16f55a6deb4c542fb1d51e39cab855da; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** turn 026R/026T scratch feasibility into a path-exact, read-only production integration contract for a runtime-retained host-only marker across NativeBaseSource, generic BaseSource wrappers and Kotlin delegation proxies, without changing code or weakening upstream JS compatibility.
- **Scope:** enumerate all BaseSource implementers and actual wrapper/factory routes; cross-check 026P's 175 unique signatures and inherited JS extensions for unique/non-overloaded host-only names; inspect Rhino get/has/getIds/own-property/enumeration behavior; decide whether NativeBaseSource setter enumeration is preserved or separately changed; define marker placement across interfaces/overrides/delegation; inspect ProGuard/R8 marker retention; trace actual JsSourceEngine java/source/sourceApi and SourceNavigationBridge owner identity; define production tests for BookSource/RssSource/HttpTTS/CoverRule/navigation paths.
- **Allowed:** docs-only audit/overview updates; read-only pinned/Badcat source and build-rule inspection; temporary inventory under /tmp/task026u-rhino-filter-contract/. No tracked source/test/build/configuration edits.
- **Acceptance:** line-backed implementer/factory matrix, method-name collision/overload table, exact Rhino filtering/enumeration contract, marker/R8 retention status, caller identity contract, production test matrix, exact candidate file paths and remaining Phase A GO/NO-GO.
- **Exclusions:** no production Rhino/Runtime/App edits, tests/build/Gradle/dependency resolution/KSP/Room/Parcelize/DEX/R8/APK/CI/device/network, BookSource/BaseSource migration, Task 027, schema/UI/Reader changes. Positive design evidence does not authorize implementation.
- **Dependencies:** 026P signature matrix/freeze; 026Q synthetic sidecar rejection; 026R marker-filter scratch; 026S BookSource lifecycle; 026T NativeBaseSource/delegation scratch result (§24.141).
- **Result:** /tmp/task026u-rhino-filter-contract/RESULT.md SHA-256 442137e97e4d6bc075794e8065aa5aeb8799f4da4d92fca6cb5b2de4af5f7b03; hash manifest HASHES.txt SHA-256 1db042e09ee208cf30a822f2f722842fa417979827d1262288f99771006c59e2; source hash manifest SOURCE-HASHES.txt SHA-256 23d475f0eb84b1adcc76929d2c2202ba51742a10a0c6f2204e27e98432089f06.
- **Key findings:** four concrete implementers (BookSource, RssSource, HttpTTS, BookCover.CoverRule); NativeBaseSource special factory for the first three; CoverRule uses generic CatchableNativeJavaObject. SourceNavigationBridge is actually an Android WebView bridge, not a Rhino wrapper; BaseSource.evalJS, JsSourceEngine and BackstageWebView have distinct java/source/sourceApi identities. Candidate attachHostServices/requireHostServices names are collision-free in the 026P matrix.
- **Critical design constraints:** filter only the CatchableNativeJavaObject object path (do not copy 026T's accidental List/Map/Array filter scope); preserve NativeBaseSource setter enumeration; test property descriptors; use runtime marker with recursive interface lookup and exact JVM descriptors; keep marker-bearing names safe from Release R8 collision; never annotate sidecar methods with Android @JavascriptInterface.
- **Gate:** Task 026U complete as read-only design evidence. Phase A remains open; broad BookSource/BaseSource Phase B migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** continue independent Phase A compiled ABI/Release R8, exact dependency-variant and dynamic lifecycle gates. No production filter/sidecar implementation or Task 027 until those gates and a path-exact implementation addendum are reviewed.


### 4.27.56 Task 026U result — production Rhino host-member filter integration contract (2026-11-26)

- **Status:** bounded read-only design/compatibility audit complete; no implementation. Registration start HEAD 5bb800baca4de2e59ebf4d7a8f9901ac9261efad; execution HEAD 851bdc0c16f55a6deb4c542fb1d51e39cab855da; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** /tmp/task026u-rhino-filter-contract/RESULT.md SHA-256 442137e97e4d6bc075794e8065aa5aeb8799f4da4d92fca6cb5b2de4af5f7b03; HASHES.txt SHA-256 1db042e09ee208cf30a822f2f722842fa417979827d1262288f99771006c59e2; SOURCE-HASHES.txt SHA-256 23d475f0eb84b1adcc76929d2c2202ba51742a10a0c6f2204e27e98432089f06.
- Four concrete BaseSource implementers: BookSource, RssSource, HttpTTS and BookCover.CoverRule. SourceNavigationBridge is one anonymous delegation proxy, not a persistent source model. App registers NativeBaseSource.factory for BookSource/RssSource/HttpTTS only; CoverRule uses generic CatchableNativeJavaObject.
- Correction: SourceNavigationBridge is used by BackstageWebView as Android WebView.addJavascriptInterface; WebJsExtensions is separately constructed with the original source. It is not a Rhino wrapper in the inspected production route. Host-only sidecar methods must not be annotated @JavascriptInterface.
- Identity: BaseSource.evalJS uses java/source/sourceApi = same BaseSource; JsSourceEngine uses java = JsSourceEngine and source/sourceApi = BookSource; BackstageWebView uses separate source proxy and WebJsExtensions objects.
- 026P matrix: 177 declaration rows / 175 unique signatures / 77 @JavascriptInterface declarations / 130 names / 37 overloaded names. Candidate attachHostServices and requireHostServices have no current declarations or source collisions. Mixed marked/unmarked overloads fail open; production host-only names must be unique/non-overloaded and match exact JVM descriptors.
- Filter belongs in CatchableNativeJavaObject get/has/getIds while preserving CatchableJavaMethodCache. NativeBaseSource inherits it and keeps its current setter/variable rules. NativeJavaObject.getIds delegates to JavaMembers member keys. Preserve pinned setter enumeration: setKey/setTag are hidden on get/has but still appear in Object.keys. Do not silently change it.
- ScriptableObject.getOwnPropertyDescriptor is inherited and uses querySlot; exact Java-member descriptor behavior is not dynamically tested. Add descriptor tests.
- 026T scratch filter was copied into Java Object, List, Map and Array wrappers due broad replacement; production should narrowly filter BaseSource object wrappers, not all collection wrappers.
- RUNTIME marker should live in :legado-rhino or neutral module; recursively inspect interface declarations because Java reflection does not inherit method annotations. Kotlin delegation methods carried marker and ACC_PUBLIC|ACC_SYNTHETIC in scratch. Badcat has no Release minification configuration or marker-retention proof; marker attributes, method retention and name-collision safety under R8 remain NOT ESTABLISHED.
- No tracked source/test/build/Gradle/configuration/schema/UI/workflow changes; no build/test/dependency resolution/DEX/R8/APK/CI/device/network execution. No production implementation or Task 027.
- **Disposition:** Task 026U complete as read-only design evidence. Phase A remains open; broad BookSource/BaseSource Phase B migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue Phase A compiled ABI/Release R8, exact dependency-variant and dynamic lifecycle gates. No production filter/sidecar implementation until those gates and a path-exact implementation addendum are reviewed.

### 4.27.57 Task 026V preregistration — Rhino Java-wrapper descriptor/enumeration probe (2026-11-26)

- Task ID: R3-S0-T026-PHASE-A-RHINO-JAVA-WRAPPER-DESCRIPTOR-ENUMERATION-PROBE-026V; completed as bounded scratch dynamic Rhino evidence, no production integration. Registration start HEAD 97d0b963d72ede60d6596da8d15c890300fc4b2b; execution HEAD d4e85d84e4da7d33d00ffc6242a74cd60f7f2922; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Goal: dynamically inspect pinned HtmlUnit Rhino Java wrapper behavior for property descriptors, own-property checks and enumeration after marker filtering, beyond the get/has/Object.keys cases already recorded in 026T.
- Allowed: scratch-only runner/source under /tmp/task026v-rhino-descriptor-probe/; reuse existing compiled pinned Rhino Debug classes, HtmlUnit CoreJS and 026T scratch wrapper/classes. Repository changes limited to this audit and this overview.
- Cases: NativeBaseSource special wrapper and generic CatchableNativeJavaObject; marked Host Services methods, ordinary getKey/getTag, setKey/setTag, setVariable, variable and unrelated tag. Probe get/has/getIds, Object.getOwnPropertyDescriptor, Object.getOwnPropertyNames, Reflect.ownKeys, Object.keys, for..in and hasOwnProperty.
- Acceptance: exact outputs/errors, source/JAR hashes, whether JavaMembers descriptors are slot-backed, and whether own-property/enumeration APIs share getIds/has/get paths; distinguish Rhino engine facts from stand-in model limitations.
- Exclusions: no production source/test/build/Gradle/dependency/DEX/R8/APK/CI/device/network actions; no Room/KSP/Parcelize; no App compile retry; no SourceNavigationBridge/WebView claim; no Task 027.
- Gate: scratch evidence only; Phase A remains open and broad BookSource/BaseSource migration remains blocked pending compiled App ABI/R8, exact dependency and dynamic lifecycle gates.
- Result: /tmp/task026v-rhino-descriptor-probe/RESULT.md SHA-256 07d1bb1a2f8187f0f92fb1995cf5cca47ad8395d36256a819aba94e6fd37d482; HASHES.txt SHA-256 0deab0cb9bbb504e3ea1acc88ac69e9eeeb6f9de628c95969769adc85fba4760; Rhino output SHA-256 76929916e0c7516f5dd09e8612dccddcaa9f6c6559ab7f555b0bf79b11c18ed1.
- NativeBaseSource: marked methods absent from reads, membership, own-property, propertyIsEnumerable, Object.keys and for..in. Setter names setKey/setTag are hidden from reads/hasOwn/propertyIsEnumerable; Object.keys lists them but for..in omits them. Preserve this existing distinction.
- Generic wrapper: marked methods remain hidden; generated setters remain visible in Object.keys and for..in. Object.getOwnPropertyDescriptor, Object.getOwnPropertyNames and Reflect.ownKeys throw the same TypeError for visible and hidden Java members; exact output is retained in RESULT.md.
- Gate: scratch evidence only; Phase A remains open, production implementation and Task 027 remain blocked.
- Next: continue independent Phase A compiled App ABI/Release R8 and real Android lifecycle gates. No production code or Task 027.


### 4.27.58 Task 026V result — Rhino Java-wrapper descriptor/enumeration behavior (2026-11-26)

- **Status:** bounded scratch dynamic Rhino probe complete; no production integration. Registration start HEAD 97d0b963d72ede60d6596da8d15c890300fc4b2b; execution HEAD d4e85d84e4da7d33d00ffc6242a74cd60f7f2922; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** /tmp/task026v-rhino-descriptor-probe/RESULT.md SHA-256 07d1bb1a2f8187f0f92fb1995cf5cca47ad8395d36256a819aba94e6fd37d482; HASHES.txt SHA-256 0deab0cb9bbb504e3ea1acc88ac69e9eeeb6f9de628c95969769adc85fba4760; Rhino log SHA-256 76929916e0c7516f5dd09e8612dccddcaa9f6c6559ab7f555b0bf79b11c18ed1.
- NativeBaseSource special wrapper: marked methods absent from reads, membership, hasOwnProperty, propertyIsEnumerable, Object.keys and for..in. Ordinary methods remain visible. Setter names setKey/setTag are hidden on reads/membership/own-property/propertyIsEnumerable; Object.keys lists them but for..in omits them. Preserve this upstream distinction.
- Generic CatchableNativeJavaObject: marked methods hidden; generated setters remain visible in Object.keys and for..in. This matches the distinct factory paths for NativeBaseSource and generic CoverRule.
- Object.getOwnPropertyDescriptor, Object.getOwnPropertyNames and Reflect.ownKeys throw the exact TypeError for visible and hidden Java wrapper members; no descriptor/key list is returned. Do not claim they return null.
- Reused 026T scratch classes and pinned Rhino/HtmlUnit artifacts; only a Java runner was compiled and executed. No project build/test or production changes.
- Limits: scratch stand-ins only; no real Android models, Room/Gson/Parcelize, WebView, Release R8/DEX, real caller injection or source E2E.
- **Disposition:** Task 026V complete as bounded Rhino behavior evidence. Phase A remains open; broad BookSource/BaseSource Phase B migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue independently registered Phase A compiled ABI/Release R8 and real Android lifecycle gates. No production implementation until gates and path-exact addendum review.

### 4.27.59 Task 026W preregistration — scratch R8 host-marker retention probe (2026-11-26)

- Task ID: R3-S0-T026-PHASE-A-R8-HOST-MARKER-RETENTION-PROBE-026W; completed as bounded scratch R8 feasibility evidence, no production integration. Registration start HEAD 6141b1f7ffb55246468d81b6247ef88ae77c3aaa; execution HEAD 055cad276279c3b0eaa165b64dcf9c9297285caa; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Goal: test marker annotation retention and host-only method-name preservation with an already-cached R8 executable against 026T scratch classes only.
- Allowed: scratch-only inputs/outputs under /tmp/task026w-r8-marker-probe/; no downloads, Gradle or cache mutation; repository changes only this audit and overview.
- Cases: baseline minification; annotation-attribute retention; annotated method retention with obfuscation allowed; annotated method-name retention; mixed overload/name collision. Inspect mapping, classfile marker annotations, descriptors, synthetic flags and runtime reflection where possible.
- Acceptance: exact cached R8 version/hash, rules/command, output/mapping hashes, annotation survival and method-name collision result, candidate rule set and limitations versus actual Badcat Release.
- Exclusions: stop if R8 is not already cached; no network/download/cache injection, App compile/build, Gradle, project tests, APK/DEX/device/CI, production source/build/shrinker edits, Room/KSP/Parcelize or Task 027.
- Gate: scratch-only; cannot close actual Badcat Release R8 or compiled App ABI. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- Result: /tmp/task026w-r8-marker-probe/RESULT.md SHA-256 95939c1f1f2fa874e1be8e3a02bd60dfb087d2ce7a415dbafebafab533444515; HASHES.txt SHA-256 966bbfb80b2c321655a0cc7bd3789fcb8c2153b6609ff6b68af28755702a9976; cached R8 9.1.29 JAR SHA-256 9a7d1e9e4c2d3ee05482b9695df5f4d8f92c22ebb74603d6be4eab0505467f1a.
- Case A: without annotation attributes, runtime marker annotations were stripped.
- Case B: with annotation attributes but marker method obfuscation allowed, host-only and ordinary methods collided under the same obfuscated name; a dedicated class mapped one marked and nine unmarked methods to a. The current fail-open filter would expose the marked method.
- Case C: marker-specific keepclassmembers preserved marked method names and annotations on interface, concrete and Kotlin delegation methods while ordinary methods remained obfuscatable.
- Candidate rules require both annotation-attribute retention and preserving marker-annotated method names; actual Badcat Release R8 remains unproved.
- Gate: scratch feasibility only; Phase A remains open; broad migration and Task 027 blocked.
- Next: continue actual App ABI/Release R8 and real Android lifecycle gates. No production changes.


### 4.27.60 Task 026W result — R8 host-marker annotation/name retention (2026-11-26)

- **Status:** bounded scratch R8 feasibility probe complete; no production integration. Registration start HEAD 6141b1f7ffb55246468d81b6247ef88ae77c3aaa; execution HEAD 055cad276279c3b0eaa165b64dcf9c9297285caa; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** /tmp/task026w-r8-marker-probe/RESULT.md SHA-256 95939c1f1f2fa874e1be8e3a02bd60dfb087d2ce7a415dbafebafab533444515; HASHES.txt SHA-256 966bbfb80b2c321655a0cc7bd3789fcb8c2153b6609ff6b68af28755702a9976; cached R8 9.1.29 JAR SHA-256 9a7d1e9e4c2d3ee05482b9695df5f4d8f92c22ebb74603d6be4eab0505467f1a.
- Case A: annotation type retained but no annotation attributes caused RuntimeVisibleAnnotations to be stripped; reflection no longer detected the marker.
- Case B: annotation attributes preserved marker metadata, but allowing method obfuscation caused host-only and ordinary methods to share obfuscated names. A collision class mapped one marked method plus nine unmarked methods to the same name a. Name-based fail-open filtering would expose the marked method.
- Case C: marker-specific keepclassmembers preserved marker method names and annotations across BaseSource interface, concrete class and Kotlin delegation proxy; ordinary methods remained obfuscatable and no collision occurred.
- Candidate rule set needs annotation attribute retention, marker annotation class retention, and name-preserving keepclassmembers for marker methods. It remains a candidate only; actual Badcat Release rules/variants have not been built or validated.
- R8 emitted informational duplicate program/library definition notices for the scratch-modified Rhino wrapper classes; all scratch runs exited 0. This was classfile scratch R8, not Android Gradle Release R8.
- No tracked source/build/shrinker/test changes; no App compile/build, Gradle, APK/DEX, CI/device/network or Room/KSP/Parcelize.
- **Disposition:** Task 026W complete as bounded R8 feasibility evidence. Actual Badcat Release marker retention and App ABI remain NOT ESTABLISHED. Phase A open; broad BookSource/BaseSource Phase B migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue actual App ABI/Release R8 and real Android lifecycle gates; no production marker/sidecar implementation until all Phase A gates and path-exact implementation addendum are reviewed.


### 4.27.61 Task 026X preregistration — exact-pinned upstream Release APK / DEX ABI artifact recovery

- Task ID: `R3-S0-T026-PHASE-A-UPSTREAM-RELEASE-APK-DEX-ABI-RECOVERY-026X`; read-only external CI artifact provenance/DEX inspection in progress. No build or R8 execution.
- Snapshot: Badcat HEAD `818f967e0d3d34e14f6b559258e90dbaaeeee950`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Purpose: determine whether an existing official Release APK from the exact upstream pin can supply real compiled App ABI/R8 evidence without violating §24.119's no-more-App-compile restriction.
- Allowed: existing public GitHub Actions artifact/job logs, SHA-256, ZIP inventory and read-only Android SDK `apkanalyzer` inspection; temporary files under `/tmp/task026x-upstream-release-artifact/`. Tracked changes only this overview and the architecture audit.
- Required: exact run/commit/artifact provenance; Release/R8 task result; APK/Dex hashes; target class/method/annotation retention; class-name obfuscation and mapping-file availability; explicit separation of upstream baseline from Badcat integration.
- Excluded: Gradle/compiler/build/test/dependency resolution/R8 execution/CI re-run/device and all production changes. No Task 027.
- Gate: may close only pinned-upstream compiled Release ABI/R8 baseline; Badcat integrated ABI, host marker retention and Android lifecycle remain separate.


### 4.27.62 Task 026X result — exact-pinned upstream Release APK / DEX ABI recovery (2026-11-26)

- **Status:** complete for the exact pinned-upstream Release ABI/R8 reference slice only. Registration/execution Badcat HEAD: `1d5f9b2911789840ef936cabaab446962672318c`; pinned upstream: `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full evidence: audit §24.149 and `/tmp/task026x-upstream-release-artifact/RESULT.md`.
- Official upstream GitHub Actions run [41291314673](https://github.com/LegadoTeam/legado/actions/runs/41291314673) built the exact pinned SHA. Release job 124803029014 checked out that exact ref, ran `:app:minifyAppReleaseWithR8` and `:app:assembleRelease`, and ended `BUILD SUCCESSFUL in 7m 6s`. Artifact ID 13077223975; ZIP SHA-256 `1c12b50cb5229afb78e5b26c7ac6ff07943bc976d3e1f37e3ad0d76280b611d4`.
- ARM APK SHA-256 `e5cfb391939d1f68ae846527503d115a10ed5cb94ba83ccf1ec58e1ab6566f3d`; universal APK SHA-256 `31e5a1db1ea47508a1c8193e8e9c1b5aeb49b585317e1e8466d2851e7038e0b3`. Both package `com.legado.app.release` version `3.26110117`; their 3-DEX class listings are byte-identical (211,032 lines, SHA-256 `63c00eaf89f3c29117d3fa55b0b703d55d90adc1fc32cb52285bf2537fad0067`).
- Release DEX preserves source-name classes BaseSource (71 methods), BookSource (306), RssSource (330), HttpTTS (223), JsExtensions (148), JsSourceEngine (161). BaseSource/BookSource/JsSourceEngine expose the expected key/tag/source/evalJS/variable members; BookSource.getSource() returns the same object (DEX returns p0), getKey reads bookSourceUrl, getTag reads bookSourceName. Runtime @JavascriptInterface annotations survive: BaseSource 29, JsExtensions 68, BookSource 77, RssSource 79, HttpTTS 77, JsSourceEngine 68. This reconciles the 026P 77-annotation source matrix with real upstream Release DEX.
- SharedJsScope, ScriptBindings and NativeBaseSource original class names are not found; no R8 mapping file was uploaded, so their obfuscated names cannot be mapped. Proposed RhinoHostOnly marker is absent from upstream and its Badcat Release retention remains unproved.
- **Gate delta:** pinned-upstream compiled ABI/Release R8 reference slice is now evidenced. Current Badcat integrated App ABI, Badcat Release R8/host-marker retention, sidecar serialization/reattachment and real Android lifecycle tests remain open. This artifact is not a Badcat APK and cannot close those gates.
- No local Gradle/compiler/build/test/R8/CI/device execution or production changes occurred. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**. Phase B remains limited to the already completed Task 026M model slice.
- **Next:** use the upstream Release DEX as the pinned ABI baseline while continuing low-memory static/scratch proof for Badcat's sidecar/filter/lifecycle contracts. Do not retry App compilation under §24.119.


### 4.27.63 Task 026Y preregistration — existing Badcat Debug DEX integration-gap audit

- Task ID: `R3-S0-T026-PHASE-A-BADCAT-DEBUG-DEX-INTEGRATION-GAP-026Y`; registered / not started. Start HEAD `bb2c969db641408a17371ca9dd8aa39f1933c90f`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Goal: inspect existing Badcat CI Debug APK/DEX and host JVM ABI artifacts from run `45600808333` (head `288d14f178bc807f7729711a77dad0611f487b07`) and compare source changes since that snapshot to current HEAD. Determine whether authentic upstream BaseSource/BookSource ABI is already integrated or the app still exposes only the custom/shadow host facade.
- Existing artifact IDs: Debug APK `15015902961`; DEX definitions `15016925348`; host JVM ABI `15016830848`; JS ABI inventory `15015078332`; Rhino surface `15015413030`.
- Allowed: existing artifact retrieval, hash verification and read-only `apkanalyzer` inspection; source diff/FQCN inspection; temporary files under `/tmp/task026y-badcat-debug-dex/`. No new build/CI/test/device action.
- Acceptance: exact historical run/artifact provenance, APK/DEX identities, class presence/absence, host facade ABI and current-source delta; explicitly mark the artifact as historical Debug evidence, not current HEAD or Release R8 proof.
- Excluded: Gradle/compiler/build/test/dependency resolution/CI re-run/device and all production changes; no App compile retry; no Task 027.
- Gate: this task can confirm the integration gap only; current Badcat App ABI/R8 and Android lifecycle remain open.


### 4.27.64 Task 026Y result — existing Badcat Debug DEX confirms the upstream integration gap (2026-11-26)

- **Status:** complete for the historical Debug artifact and current source-gap reconciliation only. Registration/current source HEAD `515fe8a6bb1db3faa58a9ecd6f23a7d605c960c1`; historical Badcat CI HEAD `288d14f178bc807f7729711a77dad0611f487b07`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full evidence: audit §24.151 and `/tmp/task026y-badcat-debug-dex/RESULT.md`.
- Existing Badcat CI run [45600808333](https://github.com/xkszds/badcat-legado-client/actions/runs/45600808333), job `assemble-debug` 139158905915, succeeded at its exact historical SHA. It built a 14-DEX Debug APK, ran third-category/model contract tests, CookieManager API 28 and WebView API 35 instrumentation, captured host JVM ABI and verified RuleAnalyzer DEX. Live-source best-effort steps remain external Python probes, not Runtime E2E.
- APK SHA-256 `23fe1e5731d6f448abeccbcfe56ce8c87946e22e6d1fd33103f0fa1bc3a21241`; package `app.badcat.client` version `0.1.0-integration`. Its DEX has zero definitions for upstream BaseSource, BookSource, RssSource, HttpTTS, JsExtensions and JsSourceEngine. It instead contains custom `app.badcat.engine.BookSource`, `LegadoBookSource`, `SourceScriptRuntime`, `RhinoSafeSourceJavaExtensions` and related custom adapters.
- Existing JS ABI inventory: 148 upstream declarations/104 names vs 150 host declarations/110 names; 17 missing names, 22 overload-count differences, 38 same-name signature differences and 23 host-only names. Actual Rhino surface binds separate custom java/cookie/source/cache objects; scope.java is not BaseSource.
- Source diff from 288d14 to current HEAD adds only FlexStyleLayoutAdapter and moves the three UI/rule models; it adds no authentic BaseSource/BookSource/JsExtensions/JsSourceEngine or sidecar/filter implementation. The old APK is not an exact-current-HEAD build, and the new adapter remains uncompiled, but the current source tree still has the same core integration gap.
- **Gate:** this confirms the current integration gap; it does not close current Badcat ABI/R8, marker retention or Android lifecycle. The historical CookieManager/WebView tests do not cover BookSource sidecar, Room/Gson/copy/restore, active script cancellation, cache/Explore/InfoMap or resource lifecycle.
- No new build/test/CI/device run or production changes. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** continue the path-exact BaseSource/BookSource sidecar/filter implementation design and low-memory module/scratch verification; do not retry App compilation under §24.119 or claim Android lifecycle proof.


### 4.27.65 Task 026X supplementary result — compiled JS scope identity in upstream Release DEX

- Exact pinned upstream Release APK DEX now proves the BaseSource invocation contract: the compiled `BookSource.evalJS` bridge passes the same source instance to the R8-renamed BaseSource default helper; that helper binds the same `BaseSource` object as `java`, `source` and `sourceApi`. `baseUrl` is `getKey()`; CookieStore and CacheManager are bound.
- The compiled `JsSourceEngine.buildScope` contract differs intentionally: `java` is the JsSourceEngine instance; `source` and `sourceApi` are the same BookSource instance. This is now backed by DEX, not only source inspection. Full dump/hash: `/tmp/task026x-upstream-release-artifact/BaseSourceDefaultImpls.smali.txt`, SHA-256 `4210cb0df081902ca9dc47207a8d217e4df35d37ad236bfc00223fedacf8bed4`; updated RESULT.md § Compiled JS scope identity proof.
- Existing Badcat inventory has separate custom java/cookie/source/cache objects and no sourceApi binding, confirming a concrete identity/API mismatch that must be resolved by the future typed per-source Host Port integration.
- This closes only the pinned-upstream Release DEX binding-identity reference slice. Badcat integration, sidecar lifecycle, Release marker retention and Android lifecycle remain open; no build/test/CI/device or production changes.


### 4.27.66 Task 026Z preregistration — SharedJsScope / execution-state Host Port caller closure

- Task ID: `R3-S0-T026-PHASE-A-SHARED-JS-SCOPE-EXECUTION-STATE-PORT-CLOSURE-026Z`; registered / not started. Start HEAD `2578baba73e3386a204a117148bdd4ce92f68681`; upstream pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Goal: reconcile exact upstream SharedJsScope/BaseSource.evalJS/JsSourceEngine scope ownership, cache/hash/lock/invalidation and callers with Badcat's current RhinoSourceScriptRuntime. Determine whether SharedJsScope should remain Runtime-owned and whether a separate SharedJsScopePort is necessary; define only minimal typed execution-state/Host Port contracts supported by exact callers.
- Allowed: read-only pinned source/current Badcat source/caller and existing upstream Release DEX inspection; output under `/tmp/task026z-shared-scope-port/`; tracked changes only this overview and audit.
- Required: line-backed method/caller/owner matrix; same-source serialization/cross-source concurrency; scope/hash/cache invalidation; process/per-source cleanup; typed host side effects; exact DEX corroboration; dynamic tests still missing.
- Excluded: all production changes, build/compiler/test/dependency resolution/DEX/R8/CI/device/network and App compile retry; no Task 027.
- Gate: design refinement only; Phase A remains open; no production sidecar/filter or broad migration.


### 4.27.67 Task 026Z result — SharedJsScope is Runtime-owned; source execution is not globally serialized (2026-11-26)

- Task 026Z complete for static source/caller/ownership and existing Release DEX reconciliation only. Registration HEAD `2578baba73e3386a204a117148bdd4ce92f68681`; execution source HEAD `2a2f6eb64fa8473bc15be07651c9cc7d6d4999df`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full result: `/tmp/task026z-shared-scope-port/RESULT.md` SHA-256 `1e92a7b73cbc4e6a4118435359f8e05af2c65ba8827e9b35dee38ea84e5b33f4`.
- **SharedJsScopePort decision:** do not create an App-facing port. Keep shared library scopes, weak/LRU caches, creation locks, CryptoJS owner/thread scopes and ScriptBindings shared-global generations in Runtime/Rhino. Inject only narrow App-owned CryptoJS asset, shared-library fetch, shared-library cache and diagnostics adapters; exact signatures remain open because upstream uses appCtx assets, source-less global OkHttp, ACache and Debug/AppLog.
- **SourceExecutionStatePort correction:** upstream does not globally serialize same-source scripts. BaseSource.evalJS, JsSourceEngine, AnalyzeRule and AnalyzeUrl each create a fresh ScriptBindings/VarScope; the shared jsLib scope is a parent and source globalThis is a separate generation-keyed ConcurrentNativeObject. SourceLock is explicit per-name JS locking; ConcurrentRateLimiter gates requests. Do not introduce a per-source mutex as an assumed upstream behavior.
- **Badcat mismatch:** current RhinoSourceScriptRuntime keeps one persistent ScriptBindings per sourceId and serializes evaluate/getString/putString/clear through a process-static Mutex. It initializes jsLib/mainJs once in that persistent lexical scope and resets on either hash change. This differs from upstream fresh invocation scopes and separate shared library/global state. Current SourceScriptRuntime has no SourceExecutionStatePort or SharedJsScopePort; clearSourceState is a concrete runtime method and catalog invalidation is split between a no-op default and SourceCatalogActivity's separate runtime callback.
- **JS identities:** BaseSource.evalJS binds java/source/sourceApi to the same BaseSource; JsSourceEngine binds java to itself and source/sourceApi to the same BookSource; AnalyzeRule/AnalyzeUrl have their own java objects. One attached BaseSource sidecar can serve source-bound host effects, but each call path must preserve its own bindings/context. JsSourceConfig has no source instance.
- **DEX:** existing upstream Release DEX corroborates fresh JsSourceEngine ScriptBindings allocation/mainJs evaluation and BaseSource identity; no SharedJsScope R8 mapping exists. Source test declarations cover concurrent global writes, library-scope initialization and invalidation but were not executed in this task.
- No build/compiler/test/dependency resolution/DEX/R8/CI/device/network run and no production changes. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** freeze exact App asset/fetch/cache/diagnostic adapters and separate same-object sidecar attachment from source/library invalidation before implementation; preserve fresh per-call scopes and upstream concurrency semantics. No App compile retry under §24.119.


### 4.27.68 Task 026AA preregistration — SharedJsScope host adapters and BaseSource lifecycle contract

- **Task ID:** R3-S0-T026-PHASE-A-SHARED-LIBRARY-HOST-ADAPTER-AND-SOURCE-LIFECYCLE-CONTRACT-026AA; registered / not started. Start HEAD 71e35bb35c7c72e2db1798f620bac06e2cbd9a52; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** freeze exact typed App adapter contracts for SharedJsScope's CryptoJS asset, source-less shared-library HTTP fetch, ACache storage and diagnostics; separately freeze same-object BaseSource sidecar attachment and source-key/jsLib invalidation lifecycle. Determine whether existing typed ports suffice without creating SharedJsScopePort or a same-source execution mutex.
- **Allowed:** read-only pinned/Badcat source and caller/build/test inspection; temporary evidence under /tmp/task026aa-shared-library-host-adapters/; tracked changes only audit and overview.
- **Required:** exact HTTP client/default/retry/redirect/cookie/header/charset/cancel semantics; ACache namespace/key/size/TTL/remove; resource/logging effects; existing port implementation comparison; sidecar identity/reattachment and all mutation-origin invalidation ordering; dynamic tests and unknowns.
- **Excluded:** all production/test/Gradle/dependency/shrinker/schema/UI changes and all build/test/DEX/R8/CI/device/network actions; no App compile retry; no adapter/sidecar implementation or Task 027.
- **Gate:** design-only; Phase A remains open, broad BookSource/BaseSource migration blocked, Task 027 blocked, Stage-0 not accepted, Stage-1 NO-GO, full compatibility NOT ESTABLISHED.


### 4.27.69 Task 026AA result — SharedJsScope host dependencies and BaseSource lifecycle boundary (2026-11-26)

- Task 026AA complete for static adapter/lifecycle contract closure only. Registration/execution HEAD 13bec4238d282adc7760441fa8b069662d515f37; upstream pin 330e606c4d57e08adc056ff8ab7a4132c784da9a. Full result: /tmp/task026aa-shared-library-host-adapters/RESULT.md SHA-256 f46094aa6976b540a06056c43f04e12ed3aedd6c752e2a6fd5b245bd55217c40.
- **No SharedJsScopePort:** keep scope/cache/lock/generation behavior Runtime-owned. Four App effects need narrow typed adapters: CryptoJS asset text, source-less shared-library HTTP, global shared-library cache and diagnostics. No such production ports exist today.
- **HTTP mismatch/security:** upstream fetch is URL-only GET, no source cookies/headers, status body consumed without status validation, charset/BOM decoding, 60s call timeout and cancellation-aware OkHttp await wrapped in runBlocking without caller context. Its global client follows HTTPS redirects and trusts all TLS certificates/hostnames. Badcat SourceRequestClient is source-scoped, cookie-aware, validates URLs and refuses HTTPS downgrade. Do not reuse as-is or weaken globally; explicit isolated TLS policy decision remains open.
- **Cache:** ACache path cacheDir/shareJs, MD5(URL) logical key, 50,000,000-byte decimal LRU budget, no TTL for these calls. This corrects §24.154/overview §4.27.67 shorthand of 50 MiB. Existing source file cache is sourceId-keyed SHA-256/AtomicFile with a 50 MiB budget and is not a direct substitute.
- **Diagnostics:** Debug.log and AppLog.putDebug are separate channels; AppLog is recordLog-gated and in-memory/event-based; HttpLogInterceptor is separately recordHttpLog-gated and redacted. No diagnostics port exists.
- **Sidecar:** four concrete BaseSource implementers remain BookSource/RssSource/HttpTTS/CoverRule; SourceNavigationBridge is a WebView delegation proxy, not Rhino. There is no production sidecar owner or attach/require method. 026S found 175 direct BookSource DAO references across 62 files, 79 full-entity reads and no central repository/materialization callback. Attach to original runtime-bound objects before execution and reattach after Room/Gson/import/restore/copy; exact central binder remains unproven.
- **Invalidation:** source class+key shared-global invalidation, jsLib-wide scope/cache/global invalidation and product cookie/session/variable/file cleanup are distinct. Existing mutation paths differ: SourceHelp delete clears source state before DAO; same-key edits can direct-delete/insert without source-key clear; jsLib changes remove old library; API/import/restore paths may bypass common cleanup. Active scripts are not cancelled by SharedJsScope invalidation.
- No build/compiler/test/dependency resolution/DEX/R8/CI/device/network run and no production changes. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** resolve isolated shared-library TLS policy and prove a central runtime-entry sidecar binder (or enumerate all entry points) before updating the implementation addendum. No App compile retry under §24.119.


### 4.27.70 Task 026AB preregistration — BaseSource runtime-entry binding closure

- Task ID: R3-S0-T026-PHASE-A-BASESOURCE-RUNTIME-ENTRY-BINDING-CLOSURE-026AB; registered / not started. Start HEAD 53fc7df485414746b65b5b9877bf7d1dc408b9db; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Goal: prove whether one Runtime/App boundary can attach typed Host Services before every BaseSource host-effect path, or enumerate the exact per-entry binder calls required. Distinguish Room/Gson materialization from runtime-bound object entry; preserve BaseSource identity and per-entry JS bindings.
- Required: direct/indirect BaseSource.evalJS callers; JsSourceEngine and AnalyzeRule/AnalyzeUrl constructors/callers; null-source/config paths; BackstageWebView separation; current Badcat composition roots; attachment after copy/import/restore only for Runtime-bound instances; closed binder callsite matrix.
- Allowed: read-only pinned/Badcat source and caller inspection, reusing 026K–026P and 026S–026AA evidence; temporary output under /tmp/task026ab-source-runtime-entry-binding/; tracked changes only audit and overview.
- Excluded: all production/test/build/Gradle/dependency/DEX/R8/CI/device/network work; no App compile retry; no sidecar/binder implementation, Task 027 or TLS policy decision.
- Gate: design-only; Phase A remains open, broad BookSource/BaseSource migration blocked, Task 027 blocked, Stage-0 not accepted, Stage-1 NO-GO, full compatibility NOT ESTABLISHED.


### 4.27.71 Task 026AB result — BaseSource runtime-entry binding closure (2026-11-26)

- Task 026AB complete for static source/caller closure. Registration/execution HEAD 53fc7df485414746b65b5b9877bf7d1dc408b9db; upstream pin 330e606c4d57e08adc056ff8ab7a4132c784da9a. Full result: /tmp/task026ab-source-runtime-entry-binding/RESULT.md SHA-256 6ce472b6ad3d9ffebf53688990074f1f8d4c4ff43debe681a4b82dc0e37e6f6d.
- No existing universal binder callsite exists. Upstream has 70 evalJS references across 24 files and 19 direct host-effect references across 10 files; 175 direct BookSource DAO references across 62 files and no central repository/materialization callback. A reusable typed binder is feasible, but it must be invoked at each outer runtime/host boundary.
- AnalyzeUrl init calls source.getHeaderMap synchronously before its constructor returns, so attach before constructing source-bound AnalyzeUrl. AnalyzeRule's web-JS path also calls source.getHeaderMap before BackstageWebView. BaseSource.evalJS, JsSourceEngine, AnalyzeRule and AnalyzeUrl have different java/source/sourceApi bindings; null-source AnalyzeRule/AnalyzeUrl and JsSourceConfig do not need a BaseSource sidecar.
- BackstageWebView re-queries BookSource by key from Room and constructs a new SourceNavigationBridge proxy plus WebJsExtensions with that new original object. Bind that exact re-queried instance before registering either bridge. SourceNavigationBridge is WebView plumbing, not Rhino.
- Current Badcat factory is one composition root for its custom DTO runtime, but SourceLoginUiV2Activity and SourceCatalogActivity create separate runtime instances; service/evaluator/gateway defaults can also create independent runtimes. No BaseSource binder exists in Badcat production code.
- Future shape: one BaseSourceRuntimeFacade for all source-bound operations, explicit binder before retained direct BaseSource calls, before SourceLogin/WebJsExtensions dispatch, before source-bound AnalyzeUrl construction, and after BackstageWebView's own DAO re-query. Do not bind every DAO read or only inside RhinoScriptEngine/SourceHelp.getSource.
- No build/compiler/test/dependency resolution/DEX/R8/CI/device/network run and no production changes. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** update the implementation addendum only after resolving the isolated shared-library TLS policy; no sidecar implementation or App compile retry under §24.119.

### 4.27.72 Task 026AC preregistration — isolated SharedJsScope TLS policy and addendum refresh (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-SHARED-LIBRARY-TLS-POLICY-AND-ADENDUM-REFRESH-026AC`; registered / documentation-only at start HEAD `18ee9dbb70e16419a4a5dd038d8e21ae3ba26d13`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Decision:** the user selected option 1 for SharedJsScope shared-library downloads only: trust all TLS certificates and hostnames and allow HTTPS-to-HTTP redirects, matching pinned upstream. This deliberately accepts interception/hostname-spoofing and downgrade risk for this narrow request class.
- **Required isolation:** implement later as a dedicated URL-only shared-library HTTP client with no source cookies/headers/source identity. Do not reuse or weaken SourceRequestClient, ordinary source HTTP, login, TTS, image or other network clients; no global TLS policy change.
- **Scope:** document-only refresh of the path-exact Phase B addendum, reconciling Task 026AA §24.156 and Task 026AB §24.158. No production client, sidecar, marker filter or Host Port implementation.
- **Exclusions:** no source/test/Gradle/build/dependency/DEX/R8/CI/device/network action; no App compile retry under §24.119; no Task 027.
- **Next:** after this registration commit and required-list reread, record the selected TLS policy and explicit runtime-entry binding points in the addendum. Phase A remains open; broad BookSource/BaseSource migration blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.73 Task 026AC result — isolated SharedJsScope TLS policy recorded (2026-11-26)

- **Status:** complete as a documentation-only decision/addendum refresh. Registration HEAD 18ee9dbb70e16419a4a5dd038d8e21ae3ba26d13; registration commit aa71295779b2ce0a0645cf42a5428dd7ee47f580; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Decision:** option 1 selected for SharedJsScope shared-library downloads only: trust all TLS certificates and hostnames and allow HTTPS-to-HTTP redirects, matching pinned upstream. This deliberately accepts interception/hostname-spoofing and downgrade risk for that narrow path.
- **Isolation:** future dedicated URL-only shared-library HTTP client; no source ID, source CookieJar/cookies, source headers or login/session context. Do not reuse or weaken SourceRequestClient, ordinary source HTTP, login, TTS, image or WebView networking. Ordinary source HTTP retains strict TLS and HTTPS downgrade refusal. No global TLS policy change.
- **Addendum:** docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md §10.7 now records the TLS request contract, exact preserved upstream timeouts/retry/redirect/charset/cancellation behavior, security risk, required positive/isolation tests, and Task 026AB's explicit BaseSource runtime-entry bind points.
- **Validation boundary:** docs/diff review only. No production HTTP client, Host Port, sidecar, marker filter or facade was implemented. No build/test/Gradle/dependency resolution/DEX/R8/CI/device/network action; no App compile retry under §24.119.
- **Disposition:** Task 026AC complete for decision/addendum documentation. Phase A remains open; broad BookSource/BaseSource migration remains blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** register a separate bounded Phase A task for an unmet non-build proof; do not start production HTTP/sidecar/filter implementation or retry App compilation under §24.119.
### 4.27.74 Task 026AD preregistration — existing Runtime dependency evidence reconciliation (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-EXISTING-DEPENDENCY-EVIDENCE-RECONCILIATION-026AD`; registered/read-only at start HEAD `f45344cb7a4845dd97fc148457813445a07f2c29`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AC §24.160 identifies the next Phase A action as a bounded non-build proof. Task 026K mapped the 33 candidate source files/703 direct imports/23 external package groups; Task 026L froze source dispositions; existing Badcat 44-configuration and pinned-upstream 10 App-configuration reports do not establish the proposed minimal authentic Runtime source-set dependency closure.
- **Goal:** reconcile only already-existing immutable reports, source/import matrices and Gradle declarations into a path-exact dependency-evidence matrix for the proposed authentic `:legado-runtime` closure. No Gradle or dependency-resolution rerun.
- **Allowed:** read-only audit/overview updates; inspect current Gradle declarations and existing Task 026K/026L/026.9/026.33 evidence. Temporary reconciliation output under `/tmp/task026ad-dependency-evidence/`.
- **Required:** map each candidate source/import and external coordinate to existing Badcat Runtime/App Debug/Release and pinned-upstream App Debug/Release/test metadata evidence; distinguish Runtime core from App Host Port dependencies; retain requested/selected versions and absent variants; identify missing reports, unresolved transitive edges and exact future checks.
- **Exclusions:** no Gradle/dependency resolution, build/compiler/test, artifact staging/download, DEX/R8/APK/CI/device/network, production/source/test/Gradle/shrinker/schema/UI/Reader edits, App compile retry under §24.119, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance boundary:** a report-backed candidate dependency graph only. Metadata reports are not artifact-file resolution, compilation, ABI, R8 or build proof. Missing evidence must remain NOT ESTABLISHED.
- **Next:** record results in audit §24.162 and this overview, reread both required lists and result, then select the next unmet Phase A gate. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.75 Task 026AD result — existing dependency evidence reconciled (2026-11-26)

- **Status:** complete for read-only report/source/declaration reconciliation only. Registration start HEAD f45344cb7a4845dd97fc148457813445a07f2c29; registration correction commit 04fce035893ee896bfb6445794d3bd1ab25cca0a; execution source HEAD 04fce035893ee896bfb6445794d3bd1ab25cca0a; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Evidence:** Task 026K provides 33 candidate paths, 703 direct imports, 489 internal owners, 23 external package groups, zero unresolved imports, five overload sites, 37 Host Port rows, 88 upstream dependency declarations and 10 plugin declarations. Full matrix and input hashes: /tmp/task026ad-dependency-evidence/RESULT.md, dependency-reconciliation.tsv, INPUT-HASHES.sha256 and CHECKSUMS.sha256.
- **Existing report integrity:** all 44 Badcat dependency reports (manifest SHA-256 211b033ba3efb592b862c6a90d404b45c5558e80491567ba6cd4bcd4e537aba9) and all ten pinned-upstream full-App dependency reports were hash-verified; every report contains BUILD SUCCESSFUL and zero FAILED markers. These are dependency metadata reports, not project builds or test executions. Badcat reports are from 55b8f102; current Gradle declaration files are unchanged since that snapshot. Upstream reports pin the exact upstream SHA.
- **Key gap:** current :legado-runtime graph has only Kotlin stdlib, Parcelize runtime, Gson and AndroidX annotation, and only eight reviewed rule/Gson files. It has no :legado-rhino project edge and lacks Room common, Commons Text, coroutines-core, AndroidX collection, Hutool and Jsoup on its own compile graph. App or Rhino implementation dependencies do not automatically flow backwards into Runtime.
- **Host split:** AppCompat/Lifecycle callbacks, Glide, Media3, Flexbox View mutation, Splitties appCtx, Android Context/resources and Room runtime/DAO/schema remain host-side or conditional. Preserve source-visible APIs through typed ports; do not import product UI/Reader modules.
- **Unresolved mismatch:** pinned upstream quick-transfer coordinate is com.github.liuyueyi.quick-chinese-transfer:quick-transfer-core:0.2.17; current Badcat declares com.github.liuyueyi:quick-transfer-core:0.2.17. Do not assume they are equivalent.
- **Disposition:** Task 026AD complete as a metadata/source evidence reconciliation; minimal authentic Runtime dependency closure remains NOT ESTABLISHED. No Gradle/dependency resolution, build/compiler/test/DEX/R8/CI/device/network action and no production changes. No App compile retry under §24.119.
- **Next:** a clean adequately provisioned runner and separately registered narrow Runtime variant-resolution/compile task are required to prove the actual source closure. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.76 Task 026AE preregistration — clean runner readiness for Runtime-only gate (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-ONLY-RUNNER-READINESS-026AE; registered/read-only at start HEAD bc3c0487a09a0e8e0a8a5034628247466de2fdb8; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** Task 026AD completed existing dependency-report reconciliation but the authentic Runtime closure remains unproved. Its next step calls for a clean, adequately provisioned runner and a separately registered narrow Runtime-only variant-resolution/compile task. §24.119 permanently prohibits another App compile retry.
- **Goal:** read-only runner/toolchain/worktree/artifact preflight to decide whether a Runtime-only dependency/compile probe can be safely registered. No build or dependency resolution in this task.
- **Allowed:** device resource/toolchain/SDK/process inspection; Git branch/HEAD/status/submodule inspection; existing 026AD report/hash and cached-artifact inspection; temporary output under /tmp/task026ae-runner-readiness/. Tracked changes limited to audit and this overview.
- **Required:** memory/swap/disk/CPU, JDK/Gradle/SDK, active compiler/Gradle process state, exact Badcat/upstream identities and clean worktrees, candidate source/report availability, resource-based GO/NO-GO and exact next action.
- **Exclusions:** no Gradle invocation/dependency resolution/build/compiler/test/cache mutation/download/process termination/DEX/R8/APK/CI/device/network; no App compile retry; no production/source/test/Gradle/schema/UI/Reader change; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Next:** after registration commit and required-list reread, execute only the read-only preflight. If runner capacity is inadequate, stop and request a clean higher-memory runner; if adequate, separately preregister the Runtime-only probe. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.77 Task 026AE result — connected runner is under-provisioned (2026-11-26)

- **Status:** read-only readiness preflight complete with a disclosed command-scope deviation. Registration start HEAD bc3c0487a09a0e8e0a8a5034628247466de2fdb8; registration commit/execution HEAD 3d9d53a7ac02d472234d14b8cecf14a8885f65cb; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Result documentation commit:** 10a855c9e1384f33425ffd230e0a37f6e0d13158.
- **Resources:** VM-0-5-ubuntu has 2 vCPU, 1.89 GiB RAM (~1.26 GiB available), 1.94 GiB swap (~274 MiB used), and 23 GiB free disk. No competing Gradle/Kotlin process. Only one connected runner is online.
- **Toolchain:** JDK 21.0.13.1, Gradle distribution 8.14.4 and Android SDK 36/Build Tools 35.0.0 + 36.0.0 are present. A read-only gradle --version probe selected system Java 17 because JAVA_HOME was not exported; direct JDK 21 was verified. This was a procedural deviation from the task's no-Gradle-invocation exclusion, disclosed in audit §24.164 and RESULT.md; no project task or dependency resolution ran.
- **Identity/evidence:** Badcat HEAD 3d9d53a7ac02d472234d14b8cecf14a8885f65cb and upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a are both clean. Task 026AD report checksums reverify. Full preflight report: /tmp/task026ae-runner-readiness/RESULT.md SHA-256 c7a700d6bc2737a9a5c79ba104e31c3ed1a33cf787540debfdc6ab8df4bba432.
- **Decision: NO-GO.** 1.89 GiB RAM / 2 vCPU is too close to the prior 1.19–1.31 GiB Gradle RSS and memory-stop envelope to call this a safe clean runner for the 33-path Runtime closure. Swap is not a substitute. No alternative higher-memory runner is connected.
- **Minimum next runner:** clean Ubuntu x86_64, 8 GiB RAM minimum (16 GiB preferred), 4 vCPU, 20 GiB free disk, JDK 21, Gradle 8.14.4, Android SDK 36/Build Tools 36.0.0, exact clean source identities, no competing daemons and network or verified immutable artifacts; explicitly export JAVA_HOME/PATH.
- No project Gradle task, dependency resolution, compiler/build/test, cache mutation, artifact staging/download, process termination, DEX/R8/APK/CI/device/network action; no production changes; no App compile retry under §24.119.
- **Disposition:** Task 026AE complete as readiness assessment with the disclosed deviation; Runtime-only dependency/compile gate is blocked by runner capacity. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** connect a clean higher-memory runner, then separately preregister the Runtime-only dependency/compile probe. No App compile retry.

### 4.27.78 Task 026AF preregistration — crypto/transliteration dependency caller closure

- **Task ID:** R3-S0-T026-PHASE-A-CRYPTO-AND-TRANSLITERATION-DEPENDENCY-CLOSURE-026AF; start HEAD f89bb62cb43b9988301aa2c5d5cf0bc37b603a82; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger/goal:** 026AD left Hutool crypto, BouncyCastle and quick-transfer recursive caller/dependency disposition open. With no safe Gradle runner, perform a bounded read-only source/API/caller audit to classify Runtime-visible requirements versus App/product-only use; do not claim a resolved Gradle graph.
- **Allowed:** exact pinned source/import/caller reads; Gradle/catalog declaration reads; existing metadata and already-cached artifact metadata only; temporary report under /tmp/task026af-crypto-transliteration/; documentation-only tracked changes.
- **Required:** exact source identities, method-level callsites, public API types, Runtime-vs-App classification, coordinates and unresolved items with report hashes.
- **Excluded:** Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device/network/download/cache mutation; App compile retry under §24.119; production/source/test/Gradle/shrinker/schema/UI/Reader changes; BaseSource migration or Task 027.
- **Procedure note:** preliminary grep/source scoping occurred before this registration commit while selecting the next bounded task; this ordering deviation is disclosed in audit §24.165. Substantive evidence collection follows registration and required-list reread.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.79 Task 026AF result — crypto and transliteration dependency caller closure (2026-11-26)

- **Status:** bounded read-only source/API/caller and cached artifact audit complete. Registration start HEAD f89bb62cb43b9988301aa2c5d5cf0bc37b603a82; registration commit/evidence HEAD f319edcf7c384d853f0a6060276547039001c4c3; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Procedure note:** preliminary grep/source scoping occurred before preregistration while selecting this task; the ordering deviation is disclosed in audit §24.165. Both required lists were reread after registration before the substantive evidence pass.
- **Hutool:** BaseSource login AES, JsEncodeUtils public crypto API/return types, AnalyzeUrl PercentCodec/RFC3986/HexUtil and MD5Utils runtime callers prove `hutool-crypto:5.8.22` + `hutool-core:5.8.22` are mandatory candidate Runtime dependencies unless an exact ABI-preserving facade is separately proven. App-only StringExtensions.encodeURI/EpubFile and mixed NetworkUtils are not reasons to move their whole host files.
- **BouncyCastle:** no direct candidate-source imports, but pinned App declares bcprov/bcpkix 1.86 for source-book crypto and Hutool bytecode contains BC provider/ASN.1/EC/OpenSSL/PKCS references. Keep both as provisional Runtime dependencies pending algorithm-level proof; exact PKIX-only use remains unresolved.
- **Quick transfer:** source-visible JsExtensions/RegexJsExtensions, ContentProcessor and BookChapter call the Chinese transliteration wrapper and its project-specific exclusion dictionary. The pinned coordinate `com.github.liuyueyi.quick-chinese-transfer:quick-transfer-core:0.2.17` is a Runtime dependency. Both cached coordinate JARs contain identical 10 class files; only Maven/manifest metadata differs, so binary code is equivalent for these cached artifacts but coordinate identity remains different. Prefer the pinned coordinate.
- **Evidence:** `/tmp/task026af-crypto-transliteration/RESULT.md` SHA-256 `eed1e45230a1c727665cf342249c3ecd47608bf4573f82d3f315884bbf6c7897`; input and per-class manifests are adjacent and checksum-verified.
- **Limits:** no Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device/network action; no production changes; no App compile retry. Exact Runtime variants, crypto algorithm parity and transliteration differential tests remain unverified.
- **Disposition:** Task 026AF complete for source/API/caller classification. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** separately register a documentation-only addendum reconciliation for the newly classified dependencies, then continue independent non-build source/host dependency boundaries. Runtime variant resolution/compile waits for a higher-capacity clean runner.

### 4.27.80 Task 026AG preregistration — Phase B dependency addendum reconciliation (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-PHASE-B-DEPENDENCY-ADDENDUM-RECONCILIATION-026AG`; registered / not started. Start HEAD `8fc4b5f47a9fded78d126f2b6b24b6d8a317eecf`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AF §24.166 closed source/API/caller classification for Hutool, BouncyCastle and Quick Chinese Transfer, but the existing Phase B addendum §6.1 still has incomplete/ambiguous dependency dispositions. Task 026AC already records the user's isolated SharedJsScope TLS choice in §10.7; this task must preserve it without reinterpreting or implementing it.
- **Goal:** update only the existing Phase B implementation addendum's dependency requirements so it reflects 026AF evidence and clearly separates mandatory Runtime candidates, provisional dependencies, pinned coordinate identity, and App-only host boundaries. This is documentation reconciliation, not dependency resolution or implementation authorization.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md`, `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`, and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No other tracked path may change.
- **Required reconciliation:** (1) list `hutool-crypto:5.8.22` and `hutool-core:5.8.22` as mandatory Runtime dependency candidates because of BaseSource/JsEncodeUtils/AnalyzeUrl/MD5Utils callers and public Hutool return types; (2) retain `bcprov-jdk18on:1.86` and `bcpkix-jdk18on:1.86` as provisional pending algorithm-level source-script/provider proof, explicitly noting no direct imports and unresolved PKIX-specific use; (3) add the exact pinned Quick Chinese Transfer coordinate `com.github.liuyueyi.quick-chinese-transfer:quick-transfer-core:0.2.17`, preserve `ChineseUtils` wrapper and custom Traditional-to-Simplified exclusion dictionary, and record cached class-byte equivalence—but not Maven coordinate identity—with Badcat's differently named coordinate; (4) keep `NetworkUtils` and `StringExtensions`/EpubFile mixed or product-side, and keep App preload/UI lifecycle callsites in App; (5) preserve the existing §10.7 isolated shared-jsLib trust-all/hostname-accepting/HTTPS-downgrade policy and strict ordinary-source HTTP boundary without broadening it.
- **Acceptance:** update addendum §6.1 with explicit status/rationale/owner notes; reconcile the obsolete quick-transfer uncertainty from §4.27.75/§24.162 without deleting history; link 026AF evidence/hash; explicitly state that these are source-backed candidate requirements, not resolved Runtime variants or artifact-file/compile proof; verify no contradiction with §10.7 or existing host-only boundaries; inspect diff and `git diff --check`; commit and reread changed sections plus both required lists at the result HEAD.
- **Hard exclusions:** no source/test/Gradle/version-catalog/dependency declaration/shrinker/manifest/schema/UI/Reader/workflow/CI changes; no Gradle invocation, dependency resolution, download, artifact staging, build/compiler/test/DEX/R8/APK/device/network action; no App compile retry under audit §24.119; no BookSource/BaseSource migration, Task 027 or Stage-1 authorization.
- **Dependencies:** Task 026AF result §24.166 / overview §4.27.79; existing addendum §§6.1–6.2 and §10.7; Task 026AD §24.162; pinned upstream SHA above.
- **Next:** after registration commit, reread both required lists from the new HEAD, perform only the documentation reconciliation, then record the result and reread it. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
### 4.27.81 Task 026AG result — Phase B dependency addendum reconciled (2026-11-26)

- **Status:** completed as a documentation-only dependency disposition update. Registration start HEAD `8fc4b5f47a9fded78d126f2b6b24b6d8a317eecf`; registration commit `b93e53e938313ead4e05c1c85ed28996f7fa915d`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Changed addendum:** `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md` §6.1.1 now records caller-backed dependency dispositions: Hutool Crypto/Core 5.8.22 as mandatory Runtime candidates; BouncyCastle provider/PKIX 1.86 as provisional; exact pinned Quick Chinese Transfer coordinate and required custom exclusion dictionary; cached JAR class-byte equivalence limits; and the App-only NetworkUtils, EpubFile/StringExtensions and preload/UI lifecycle boundaries.
- **Coordinate correction:** Task 026AD's earlier unresolved quick-transfer note is reconciled, not erased. The cached JARs' ten class files are byte-identical, but Maven coordinates, POM parents and embedded metadata differ. The addendum prefers the exact pinned upstream coordinate and does not claim reproducible variant equivalence.
- **TLS preservation:** existing addendum §10.7 remains unchanged. The selected trust-all certificate/hostname and HTTPS-to-HTTP redirect policy is confined to the dedicated URL-only SharedJsScope shared-library fetch client; ordinary source HTTP, login, TTS, image and other clients remain strict. This task neither reopens nor implements that decision.
- **Validation:** documentation diff reviewed; `git diff --check` passed. No source/test/Gradle/dependency declaration/version catalog/shrinker/manifest/schema/UI/Reader/workflow/CI change; no Gradle invocation, dependency resolution, artifact download/staging, build/compiler/test/DEX/R8/APK/device/network action; no App compile retry under §24.119.
- **Evidence:** Task 026AF report `/tmp/task026af-crypto-transliteration/RESULT.md` SHA-256 `eed1e45230a1c727665cf342249c3ecd47608bf4573f82d3f315884bbf6c7897`; input and per-class manifests remain checksum-verified. The addendum is a source-backed candidate plan only: exact Runtime variants/artifact resolution, crypto algorithm parity and transliteration differential tests remain NOT ESTABLISHED.
- **Disposition:** Task 026AG complete for documentation reconciliation. Phase A remains open; broad BookSource/BaseSource migration remains blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue a separate non-build Phase A dependency/host-boundary audit; obtain a clean higher-capacity runner before registering Runtime-only variant resolution/compile. No App compile retry.
### 4.27.82 Task 026AH preregistration — remaining Runtime dependency and Host Port caller closure

- **Task ID:** `R3-S0-T026-PHASE-A-REMAINING-DEPENDENCY-HOST-PORT-CALLER-CLOSURE-026AH`; registered / not started. Start HEAD `1e36f609ed819d6f200120e2336eee06ea2f0203`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Tasks 026AD/026AF and addendum §6.1.1 establish a candidate dependency list, but several parser/model/platform packages still lack a caller-exact Runtime-vs-Host disposition. The current runner is NO-GO for Gradle resolution/compile; source/API/owner closure remains possible without a build.
- **Goal:** close exact source imports, caller paths, public API type leakage and host ownership for Commons Text, Room common annotations, AndroidX Collection, Jsoup/JsoupXpath/JsonPath, and OkHttp/Okio. Distinguish true Runtime engine/model dependencies from typed App Host Port dependencies; do not infer a resolved Gradle graph.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026ah-dependency-host-port/`. Read-only source/build declarations only.
- **Required:** exact pinned source paths/imports/callers; method and public signature exposure; direct vs transitive artifact ownership; whether each package is needed by Runtime source compilation or should remain behind a typed host seam; Room annotations vs Room database/compiler/KSP ownership; exact OkHttp/Okio request/response/cancellation/body types vs App HTTP adapter semantics; exact parser package/API use; version/coordinate evidence and unresolved variant/transitive questions.
- **Scope discipline:** reuse Task 026K import matrix and Task 026AD existing metadata reports; do not rerun broad imports or dependency reports. Reconcile only the unresolved package families listed above. Do not repeat the completed Hutool/BC/quick-transfer caller audit.
- **Exclusions:** no Gradle invocation/dependency resolution/variant resolution; no downloads/cache mutation/artifact staging; no build/compiler/test/CI/DEX/R8/APK/device/network action; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow edits; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance:** a path-backed dependency/owner table with exact versions and public API exposure; explicit Runtime-candidate / Host-Port / conditional / unresolved dispositions; Room schema/compiler and Android UI/product boundaries preserved; report/input hashes; no claims of resolved variants or compatibility; result recorded in audit and overview and reread at the result HEAD.
- **Procedure:** commit this registration first, then reread both required lists from that new HEAD before collecting substantive source/caller evidence.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.83 Task 026AH result — remaining dependency and Host Port callers classified (2026-11-26)

- **Status:** completed for bounded read-only source/API/caller and existing-metadata reconciliation. Registration start HEAD `1e36f609ed819d6f200120e2336eee06ea2f0203`; registration commit/execution HEAD `3bacfaa94437fd881c62db4c9ef1539ba26e55d6`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Runtime candidates:** Commons Text 1.13.1 is mandatory from AnalyzeRule and BookContent HTML unescape callers; AndroidX Collection 1.6.0 is directly imported by Runtime-owned SharedJsScope and JsSourceEngine LruCache implementations; Jsoup 1.23.2, JsoupXpath 2.5.3 and JsonPath 3.0.0 are parser-engine dependencies, with ReadContext and Jsoup Connection.Response in source/JVM-visible signatures.
- **Room boundary:** `androidx.room:room-common:2.8.4` is the conditional compile requirement when retaining authentic Room-annotated BookSource/Book/BookChapter/SearchBook/ReplaceRule model sources. Room runtime/ktx, AppDatabase/DAO, schema/migrations and KSP remain App-owned. Whether App KSP can process entities compiled in the Runtime module is still unverified.
- **HTTP/Okio boundary:** AnalyzeUrl exposes `okhttp3.Response` in public methods and uses OkHttpClient internally; therefore OkHttp 5.4.0 remains a Runtime API dependency candidate unless an exact Response-compatible facade is proven. Actual client construction, source cookies/headers, retries, redirects, timeout and cancellation remain typed App Host Port responsibilities. JsExtensions imports `okio.use`; Okio 3.17.0 is recorded as OkHttp-transitive in 026AD metadata and must be available to the Runtime source compile if that import remains.
- **Module gap:** current Badcat App declares Jsoup, JsoupXpath, JsonPath and OkHttp, but current `:legado-runtime` declares none of this task's dependencies. `:legado-rhino` has OkHttp and AndroidX Collection as `implementation`, not exported API; that does not satisfy Runtime-owned direct imports. Commons Text and Room common are absent from the inspected Badcat graphs.
- **Evidence:** `/tmp/task026ah-dependency-host-port/RESULT.md` SHA-256 `6d8ffb70c47253b3b51ad2ac782a4680273086df06f781598b945fa74557d8a5`; `callsite-lines.txt` SHA-256 `9c406ddcd369193ffa30efabb8f38a1de710135673ec9f4059710079d9d2580e`; `INPUT-HASHES.sha256` SHA-256 `fedbd8147121633f55cda38f957affce45a8b584bb2d1c23edcdb09b61299a06`; all entries in `CHECKSUMS.sha256` passed.
- **Limits:** no Gradle invocation/dependency or variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action and no source/test/Gradle/shrinker/schema/UI/Reader/workflow change. No App compile retry under §24.119. This closes caller classification only; exact Runtime variants/transitives, Room KSP cross-module behavior, parser differential tests and HTTP/response/cancellation parity remain NOT ESTABLISHED.
- **Disposition:** Task 026AH complete for the bounded dependency/Host Port caller slice. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue a separate non-build closure for the remaining unclassified candidate package families/host effects; Runtime variant resolution/compile still requires a clean runner meeting Task 026AE minimums. No App compile retry.
### 4.27.84 Task 026AI preregistration — coroutine core and Android dispatcher boundary closure

- **Task ID:** `R3-S0-T026-PHASE-A-COROUTINE-CORE-ANDROID-DISPATCHER-CLOSURE-026AI`; registered / not started. Start HEAD `d8410f1c207ced590c28a192c81bb2bc9767fe27`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AD identified 44 direct coroutine import rows and a missing direct `kotlinx-coroutines-core` dependency on `:legado-runtime`; App's Android coroutine dependency and Rhino's implementation dependency do not prove Runtime ownership. Task 026Z also established that fresh per-invocation bindings and cancellation/concurrency semantics must be preserved.
- **Goal:** classify exact pinned coroutine imports, callers, signatures, scopes, dispatchers, cancellation/timeout/locking/Flow behavior and dependency ownership. Determine the minimum Runtime core dependency versus App-only Android Main/UI dispatcher adapters; do not claim dependency or variant resolution.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026ai-coroutine-host-boundary/`. Reuse Task 026K/026AD matrices; inspect exact pinned source and existing Badcat declarations.
- **Required:** exact source paths/import rows and callers; `kotlinx-coroutines-core` API use and public signature leakage; use of `Dispatchers.IO/Default/Main`, Android Handler/Main dispatcher and Android-specific coroutine APIs; structured scope/job ownership, cancellation propagation, timeout, mutex/locks, Flow/continuation bridges and `runBlocking` boundaries; pinned version/declaration ownership; current Badcat Runtime/Rhino/App graph gap; typed host dispatcher/lifecycle recommendations.
- **Scope discipline:** no repeat of Task 026Z shared-scope ownership or Task 026AB source binder work; only map coroutine mechanics and their dependency/host boundaries needed by the authentic source closure.
- **Exclusions:** no Gradle invocation/dependency or variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no Task 027, BookSource/BaseSource migration or Stage-1.
- **Acceptance:** path-backed coroutine API/caller/dispatcher matrix; explicit Runtime-core / App-Android / conditional / unresolved dispositions; exact cancellation/threading constraints and unknowns; report/input hashes; result committed and reread at result HEAD.
- **Procedure:** commit this registration first, then reread both required lists from the new HEAD before substantive source/caller inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.85 Task 026AI result — coroutine core and Android dispatcher boundary classified (2026-11-26)

- **Status:** completed for bounded read-only coroutine import/caller and dispatcher ownership classification. Registration start HEAD `d8410f1c207ced590c28a192c81bb2bc9767fe27`; registration/execution HEAD `c23a507714f6667adcc304d3f938ed1021507c4c`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Runtime dependency:** `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0` is a mandatory direct Runtime compile/API candidate. The reused Task 026K candidate matrix contains 44 coroutine import rows across 17 candidate files, including BaseSource, AnalyzeRule/AnalyzeUrl, JsExtensions, SharedJsScope, JsSourceEngine/JsSourceBook, WebBook and content pipeline helpers.
- **Android dispatcher:** `kotlinx-coroutines-android:1.11.0` is an Android host runtime provider, not a replacement for Runtime's direct core dependency. Upstream WebBook and the required `Coroutine.kt` helper default callback execution to `Dispatchers.Main` and use `MainScope`; the final Android App must provide a working Main dispatcher or an exactly equivalent typed dispatcher port. The current Badcat App already declares the Android artifact, but packaging/discovery is not verified.
- **Host lifecycle boundary:** SourceLoginJsExtensions and RssJsExtensions use Activity `lifecycleScope`; RSS navigation switches to Main. Keep these lifecycle/UI owners in App and expose typed callbacks. Do not migrate RSS UI or Activity lifecycle scope into Runtime.
- **Compatibility constraints:** preserve Coroutine<T> callbacks, Main callback defaults, caller CoroutineScope, IO context, optional Semaphore acquire/release, timeout, Flow, Mutex, Job and cancellation propagation. Upstream cancellation handling is not uniform: BaseSource and JsSourceEngine rethrow cancellation; BookChapter returns from its replacement loop; ContentProcessor swallows it in its replacement loop. Do not normalize these behaviors without differential review.
- **Module gap:** `:legado-runtime` declares no coroutine dependency; `:legado-rhino` and `:integration-contract` have core as `implementation` but do not export a Runtime compile contract. App declares `kotlinx-coroutines-android:1.11.0`. No dependency resolution or variant proof was performed.
- **Evidence:** `/tmp/task026ai-coroutine-host-boundary/RESULT.md` SHA-256 `29c19f3589278ea22a94f22a2fa7cdc594bb5175eb452e111f4cd0cc067fd02a`; `coroutine-imports.tsv` SHA-256 `68c02a4a9d0ed9cf5a62098ed03553a93d606cffca82063bb3e696b2991bc16e`; `callsite-evidence.txt` SHA-256 `789ac9b7e3abc907a136968d3e812927ba7e189a603cf4cee76214ace348b5a5`; `INPUT-HASHES.sha256` SHA-256 `2bfc0cfa522f9c2589384512f563d256f459a69712859344cde8881d14e6c732`; all entries in `CHECKSUMS.sha256` passed.
- **Limits:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action and no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change. No App compile retry under §24.119. Runtime coroutine variants, Main dispatcher provider discovery and cancellation/callback parity remain NOT ESTABLISHED.
- **Disposition:** Task 026AI complete for coroutine core/Android dispatcher caller classification. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue a separate non-build dependency/Host Port closure for the remaining Android/platform, AppContext/resource and media/image/utility source owners; Runtime variant resolution/compile still requires a clean higher-capacity runner. No App compile retry.
### 4.27.86 Task 026AJ preregistration — Android Context/Resources/AppContext and Core URI caller closure

- **Task ID:** `R3-S0-T026-PHASE-A-ANDROID-CONTEXT-RESOURCE-APPCONTEXT-CLOSURE-026AJ`; registered / not started. Start HEAD `d0b0d481a3a3b84d5e6afec5037c9ca76012f193`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Tasks 026AA/026AB and 026AD identify static `appCtx`, AppConfig, Android resources, AndroidX URI helpers and Activity/WebView host boundaries, but the remaining candidate source callsites need exact owner classification. Task 026AI closed coroutine core/dispatcher ownership and must not be repeated.
- **Goal:** classify exact pinned source imports/callers for Android Context/Resources, Splitties `appCtx`, AppConfig values, generated App `R` resources, file/cache directories and AndroidX Core URI helpers. Separate Android SDK compile needs, direct AndroidX Core dependency, Runtime-owned config semantics and App-owned Context/Resource/UI services.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026aj-appcontext-resource/`. Reuse Task 026K candidate/import/Host Port matrices and Task 026AA/026AB findings.
- **Required:** exact source paths/imports/callers and property/resource IDs; distinguish Android SDK types from Maven dependencies; identify direct `androidx.core:core-ktx` ownership if source imports it; enumerate only source-runtime AppConfig settings and their defaults; locate static appCtx and Context/Resources/file operations; classify `R`/string/drawable/UI resources; recommend typed AppContext/Resource/Config ports with lifecycle/threading semantics; preserve URI parse/encode behavior.
- **Scope discipline:** do not repeat Task 026AA SharedJsScope fetch/cache/log adapter work, Task 026AB BaseSource binder lifecycle closure, Task 026AF NetworkUtils/StringExtensions classification or Task 026AI coroutine analysis. Reconcile only Context/Resource/AppConfig/URI accessors.
- **Exclusions:** no Gradle invocation/dependency or variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no source/test/Gradle/shrinker/schema/UI/Reader/workflow edits; no broad migration, Task 027 or Stage-1.
- **Acceptance:** path-backed Context/resource/config/URI callsite matrix; direct Runtime dependency vs Android Host Port disposition; exact AppConfig defaults and generated-resource boundary; report/input hashes; result committed and reread at result HEAD.
- **Procedure:** commit registration first, then reread both required lists from that new HEAD before substantive source/caller inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress/not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.87 Task 026AJ result — AppContext, Resources and RuntimeConfig callers classified (2026-11-26)

- **Status:** completed for bounded read-only Context/resource/config/URI caller closure. Registration start HEAD `d0b0d481a3a3b84d5e6afec5037c9ca76012f193`; registration/execution HEAD `2c4c985f48d1bb79ec4d244b8ae118606cd42fae`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Exact imports:** reused Task 026K matrix shows 10 `splitties.init.appCtx` imports, 9 AppConfig imports, one `androidx.core.net.toUri` import and one direct Android `Context` import across the candidate slice. No direct `android.content.res.Resources` import; resources are reached through Context/AppConfig/ThemeConfig and generated App R.
- **RuntimeConfigPort settings:** preserve `userAgent` (blank preference falls back to Chrome/<Cronet_Main_Version> UA and updates on preference change), `threadCount` (default 32), `blockSourceNavigation` (false), `chineseConverterType` (0), `tocCountWords` (true), `replaceEnableDefault` (true), `adaptSpecialStyle` (true, listener-updated) and `themeMode` ("0", listener-updated). Do not move all of AppConfig or its audio/RSS/Reader settings into Runtime.
- **AppContext/Resource host boundary:** replace static appCtx with typed file/cache/asset/resource/feedback/navigation/WebView/theme services. Preserve SharedJsScope cache/assets per Task 026AA; JsExtensions externalCache safe-path checks, default WebView UA, toast/longToast, openUrl route and source metadata; localized `R.string` errors; and ThemeConfig JSON/map shape. App-generated `io.legado.app.R` cannot be imported from the independent Runtime module.
- **URI dependency:** `androidx.core.net.toUri` in JsExtensions requires `androidx.core:core-ktx:1.18.0` if retained verbatim; platform `Uri.parse` is an alternative only after encoded/opaque URI parity proof. Android Context/WebSettings/Uri are SDK API 36 platform types, not Maven dependencies.
- **App-only methods:** SearchBook.trimIntro(context) is display formatting; SourceLoginJsExtensions clear-cache message and Activity cache path are login UI; RssJsExtensions RSS record preference remains RSS UI. Keep these in App or an exact presentation adapter.
- **Evidence:** `/tmp/task026aj-appcontext-resource/RESULT.md` SHA-256 `d1026f88ce89191dc65660ff76a3a5c0c903f82b15891d84cf1405d33166929a`; `callsite-lines.txt` SHA-256 `05149fc9068fd43de33b4dc0f31077973b64ab75d5ab629a1e635349060a7afa`; `INPUT-HASHES.sha256` SHA-256 `aba3f18134059edcc0c22300fadacac2d56a29de7da9af32273ca4b7533f3be1`; all entries in `CHECKSUMS.sha256` passed.
- **Limits:** no Gradle/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no App compile retry under §24.119. Exact Runtime port contracts, resource localization, appCtx replacement lifecycle, path security and ThemeConfig parity remain NOT ESTABLISHED.
- **Disposition:** Task 026AJ complete for Context/Resource/AppConfig/Core URI caller classification. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue a separate non-build closure for remaining image/media/utility and AppCompat/lifecycle source owners without pulling Reader/RSS product UI into Runtime; Runtime variant resolution/compile still waits for a clean higher-capacity runner. No App compile retry.
### 4.27.88 Task 026AK preregistration — source image decode, Glide/Media3 and AppCompat lifecycle host boundary

- **Task ID:** `R3-S0-T026-PHASE-A-IMAGE-MEDIA-APPCOMPAT-LIFECYCLE-CLOSURE-026AK`; registered / not started. Start HEAD `b3da915da7fa81e950e0c3e796fd3acd437cb4d6`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AJ next-step recommendation and Task 026K matrices identify `AnalyzeUrl.getGlideUrl()` / `getMediaItem()`, source image decoding, Glide fetcher, Media3 playback, and AppCompat/lifecycle bridge owners. These have not been closed by the Context/Resource or coroutine tasks.
- **Goal:** classify exact source/runtime behavior versus Android product adapter ownership for image URL resolution/decryption, Glide/OkHttp image loading, Media3 playback helpers, and AppCompat/lifecycle-backed JS bridges. Preserve source image decode semantics while keeping Glide, Media3 playback and RSS/login UI out of the Runtime module.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026ak-image-media-lifecycle/`. Reuse Task 026K import/Host Port matrices, Task 026AB BaseSource binding closure and Task 026AJ Context/AppConfig findings.
- **Required:** exact callers/signatures for AnalyzeUrl GlideUrl/MediaItem methods; Glide custom loader/fetcher lifecycle, cancellation, source origin, cookies/headers, Wi-Fi/manga options and decode path; ImageUtils coverDecodeJs/contentRule.imageDecode semantics and all callers; distinguish source-runtime decryption from display/loading adapters; Media3 callers and playback-only scope; AppCompatActivity/lifecycleScope references in JsExtensions, SourceLoginJsExtensions and RssJsExtensions; superclass/API inheritance and callback lifetime; exact pinned dependency declarations and current Badcat module ownership; typed image request/decode/navigation/UI host seams.
- **Scope discipline:** do not repeat general AnalyzeUrl HTTP/OkHttp response semantics (Task 026AH), BaseSource runtime-entry binder closure (Task 026AB), Context/appCtx/Resource/AppConfig (Task 026AJ), or coroutine core/cancellation analysis (Task 026AI). Reuse their findings and only inspect the image/media/lifecycle-specific crossings.
- **Exclusions:** no Gradle invocation/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no moving Reader, RSS, login, TTS, audio/video playback or Glide UI into Runtime; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance:** path-backed source-vs-host table; all image decode and Glide/Media3 callers accounted for; exact method/public type leakage; AppCompat/lifecycle bridge ownership and callback semantics; dependency candidate vs host-only disposition; evidence/input hashes; result recorded and reread at result HEAD. No build/compatibility claim.
- **Procedure note:** initial task scoping used the existing matrices and a bounded preliminary grep/caller inspection after the required lists were read but before this registration. This ordering deviation will be retained explicitly; substantive closure and evidence collection continue only after registration and a fresh full reread of both required lists.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.89 Task 026AK result — source image decode, Glide/Media3 and AppCompat lifecycle classified (2026-11-26)

- **Status:** completed for bounded read-only source-vs-host classification. Registration start HEAD `b3da915da7fa81e950e0c3e796fd3acd437cb4d6`; registration/execution HEAD `8bd48539fb52d55990a9b6a2535d62902b55a547`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Source image decode:** `ImageUtils` executes BookSource `coverDecodeJs` for covers and `ContentRule.imageDecode` for content/manga images via `BaseSource.evalJS`, binding `book`, `result` and `src`. Blank rule passes through bytes/stream; script failure logs and returns null. This is source-runtime behavior, not merely Glide UI. `RssSource.coverDecodeJs` is the RSS-specific host branch.
- **Glide boundary:** `AnalyzeUrl.getGlideUrl(): GlideUrl` has one caller (`OkHttpStreamFetcher`) and calls `setCookie()` first. That merges CookieStore cookies and updates the cookie-jar marker header; preserve this source/session side effect. GlideUrl/GlideHeaders, model loader/fetcher, Wi-Fi/manga options, OkHttp callbacks, cancellation and image UI are App adapters. Use a typed resolved-image-request seam; do not make Glide a Runtime dependency.
- **Media3 boundary:** `AnalyzeUrl.getMediaItem(): MediaItem` has only two direct callers, AudioPlayService and ReviewDetailDialog, both playback paths. It calls `setCookie()` and packages URL/headers for ExoPlayer. Keep Media3 1.10.1 and playback helper in App; do not leak MediaItem into Runtime.
- **AppCompat/lifecycle:** JsExtensions.showBrowser uses top AppCompatActivity, UI thread, Activity/FragmentManager lifecycle checks and BottomWebViewDialog. RssJsExtensions/SourceLoginJsExtensions/WebJsExtensions are App bridge classes; SourceLogin inherits the Rss superclass method surface. Their Activity `lifecycleScope`, IO/Main switching, weak references, callback order, clipboard/dialog and RSS/login navigation remain host-owned. `ReviewController.LegacyReviewJsExtensions` also subclasses RssJsExtensions with null Activity and a callback-only browser implementation, so the entire superclass cannot be dismissed as RSS UI.
- **Dependency versions:** pinned App uses Glide 5.0.7 + Glide OkHttp integration/KSP; Media3 1.10.1; AppCompat 1.7.1; Lifecycle 2.10.0. These are App host/playback dependencies, not Runtime dependencies. Inspected current Badcat App/Runtime/Rhino/contract Gradle declarations contain no direct declaration for these four families; no variant/transitive resolution was performed.
- **Evidence:** `/tmp/task026ak-image-media-lifecycle/RESULT.md` SHA-256 `e5e0bf8073001590f912b311e3dc6adaf451a474d87b71364e45091fa0e916d1`; `callsite-evidence.txt` SHA-256 `37aa7e6fecd2e9849c308aff0a5c1846b4692c366f1eede557282657417a3c8d`; `INPUT-HASHES.sha256` SHA-256 `6557f226df412ae84551aeeae0541504405bba4dae7545ce4144ab3942b369c6`; all entries in `CHECKSUMS.sha256` passed.
- **Procedure deviation:** the task registration disclosed preliminary matrix/grep/caller scoping before registration. The registered evidence collection began after commit `8bd48539...` and a full reread of both required lists. No source/build/test changes were made.
- **Limits:** no Gradle/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no App compile retry under §24.119. Runtime image decoder parity, resolved dependency variants, Glide cookie/header/cancellation parity, and lifecycle callback parity remain NOT ESTABLISHED.
- **Disposition:** Task 026AK complete for image/media/AppCompat/lifecycle caller classification. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue only the remaining unclassified non-build host utility/platform edges or consolidate the dependency/Host Port closure into a source-backed matrix; wait for a clean higher-capacity runner for Runtime variant resolution/compile. No App compile retry.
### 4.27.90 Task 026AL preregistration — archive extraction and charset utility JS API closure

- **Task ID:** `R3-S0-T026-PHASE-A-ARCHIVE-CHARSET-JS-UTILITY-CLOSURE-026AL`; registered / not started. Start HEAD `0b12f499e013da0643733bff06999a1157f5a5b6`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026K import matrix shows JsExtensions directly calls `ArchiveUtils`, `LibArchiveUtils`, `EncodingDetect` and `FileUtils`; JS-visible archive methods include ZIP/RAR/7z extraction and byte/string entry reads. Existing dependency evidence lists Android libarchive, but Runtime-vs-host ownership and exact behavior are not closed.
- **Goal:** classify source-visible archive utility semantics and exact dependency/Host Port boundary for ZIP/RAR/7z extraction and archive-entry reads, including charset detection, file path constraints, network fetch and error/empty-result behavior. Preserve JS API names/overloads and do not pull unrelated file-manager UI into Runtime.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. Temporary evidence under `/tmp/task026al-archive-charset/`. Reuse Task 026K matrices, Task 026AH HTTP/OkHttp caller closure and Task 026AJ file/cache/context boundary.
- **Required:** exact JsExtensions archive API signatures/overloads/callers; ArchiveUtils vs LibArchiveUtils format coverage and native/JNI dependency; archive entry matching/path sanitization/stream closure/size handling; EncodingDetect charset detection and defaults; AnalyzeUrl fetch and source cookies/headers/context; FileUtils path/root/relative path semantics only where archive methods depend on them; pinned dependency declarations and current Badcat module ownership; error/empty/null/exception and lifecycle semantics.
- **Scope discipline:** do not repeat general HTTP/OkHttp semantics (026AH), Context/cache-root path audit (026AJ), image/media adapter work (026AK), or unrelated FileUtils APIs. Reuse existing reports and inspect only archive/charset callers needed by source-visible JS methods.
- **Exclusions:** no Gradle invocation/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no broad file-system migration, no moving archive browser UI, Reader or unrelated import/export UI into Runtime; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance:** path-backed JS method and archive-format matrix; exact dependency/native/JNI disposition; path/charset/error/cancellation semantics; direct Runtime candidate vs typed ArchivePort decision; report/input hashes; result committed and reread. No resolved graph or runtime parity claim.
- **Procedure note:** preliminary task scoping used only the existing Task 026K import matrix and a grep of the JS archive method names before registration. This ordering deviation is disclosed; substantive source and caller inspection begins after registration and a fresh full reread of both required lists.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.91 Task 026AL result — archive/charset JS utility closure classified (2026-11-26)

- **Status:** completed for bounded read-only source/API/dependency classification. Registration start HEAD `0b12f499e013da0643733bff06999a1157f5a5b6`; registration/execution HEAD `fddd9a66318784cb34bf09fc7e38a749aca454b9`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **JS API:** `unzipFile`, `un7zFile`, `unrarFile` all alias `unArchiveFile`; the method returns `ArchiveTemp/MD5-16(filename)` and ignores the extracted-file list. ZIP/RAR/7z string methods expose default/explicit charset overloads; public byte-array readers fetch absolute URLs through AnalyzeUrl with source/context or HexUtil-decode local hex input.
- **Archive behavior/security:** ArchiveUtils accepts zip/rar/7z, lazily creates `externalCache/ArchiveTemp` by deleting/replacing an existing temp directory, and extracts to an MD5 filename child. LibArchiveUtils uses native libarchive; ArchivePathUtils rejects absolute/drive/traversal paths and checks canonical containment. Preserve this path security and native handle/stream cleanup.
- **Important source quirks:** JsExtensions.getFile prefixes externalCache but checks containment against `externalCache.parentFile`, so this is not strict cache-root confinement; a `../` path may escape the cache directory while remaining under its parent. ZIP byte extraction appears to advance `nextEntry` twice after nonmatches, potentially skipping alternate entries. EncodingDetect.getEncode(File) increments its sample position only for negative bytes, so ASCII bytes overwrite the current slot. `getTxtInFolder` can call deleteCharAt(-1) for an empty but listable directory. These are static observations, not runtime-tested; do not silently normalize them without differential evidence.
- **Charset/dependencies:** eight vendored ICU Java files in Badcat App are byte-identical to pinned upstream, but remain App-owned; `EncodingDetect.kt` is absent. Pinned App declares libarchive 1.1.6 (Badcat App also declares it), DocumentFile 1.1.0, Core KTX 1.18.0 and Splitties 3.0.0. `LibArchiveUtils` imports Okio Buffer, requiring direct Okio compile ownership if moved verbatim; Runtime has no direct Okio/libarchive edge. Keep RAR/7z capability via a verified Runtime dependency or typed ArchivePort; do not omit it.
- **Product boundary:** generic ArchiveUtils/FileDoc SAF, DownloadManager, local/remote import/export and file-manager callers are product App responsibilities. Only the JS archive surface and required decode semantics belong in the Runtime compatibility contract.
- **Evidence:** `/tmp/task026al-archive-charset/RESULT.md` SHA-256 `b5221a04501976d5cd0ec7ad5b833bf668320f0eca0387b2584fa901ea3f6617`; `callsite-evidence.txt` SHA-256 `0c899436170fe3d5e2f8ed99e6fbe51b5acdd78b4853337492bd592fef050971`; `INPUT-HASHES.sha256` SHA-256 `ff9e3ed522432d7542426621ba0bc069fe61297521413c6fdd78302b97719ce1`; `BADCAT-ICU-HASHES.sha256` SHA-256 `7b8eaa73074e738e5ede08aff9f276fb6ae8702429cf5bcfb8dc27e2e7dd62b6`; all entries in `CHECKSUMS.sha256` passed.
- **Procedure deviation:** registration disclosed limited pre-registration scope discovery using the Task 026K import matrix and JS method-name grep. Substantive source inspection began after registration commit and a full reread of both required lists.
- **Limits:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no App compile retry under §24.119. ZIP/charset quirks, native JNI ABI/packaging and Host Port behavior remain NOT ESTABLISHED.
- **Disposition:** Task 026AL complete for bounded archive/charset caller classification. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** consolidate the outstanding source-visible JsExtensions and dependency/Host Port matrix against the 026K inventory, then identify the smallest remaining static closure gap. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.
### 4.27.92 Task 026AM preregistration — consolidated Runtime dependency and Host Port matrix refresh (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-DEPENDENCY-HOST-PORT-MATRIX-CONSOLIDATION-026AM`; registered / not started. Start HEAD `ad931f70b76ee584938cf47ac36985ff123b85b6`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Tasks 026AH–026AL closed source/caller boundaries for parser dependencies, coroutine core/dispatcher, AppContext/resources/config, image/media/AppCompat lifecycle and archive/charset JS APIs. The existing Phase B addendum §6.1.1 contains only the earlier Hutool/BC/quick-transfer disposition; §5.2 and §6.1 still understate later evidence. The 026K 33-path/703-import inventory and 026L path-exact addendum provide the baseline.
- **Goal:** consolidate existing source-backed evidence into the Phase B addendum's dependency and Host Port matrices without changing implementation authorization. Reconcile Runtime compile/API candidates, App-only adapters, conditional Room/native dependencies, source-visible JsExtensions semantics, and explicit unresolved variant/ABI/differential gates.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md`, `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`, and this overview only. Temporary reconciliation output under `/tmp/task026am-dependency-host-port-matrix/`. Source/build declarations may be read-only inspected; reuse 026K/026AD–026AL reports.
- **Required reconciliation:** (1) Commons Text, Room common, AndroidX Collection, Jsoup/JsoupXpath/JsonPath, OkHttp/Okio and coroutines; (2) Hutool/BC/quick-transfer; (3) Android Context/Core URI/AppConfig/resources and coroutine Main dispatcher; (4) image decode vs Glide/Media3/AppCompat/lifecycle; (5) ZIP/RAR/7z, libarchive JNI, ICU charset detection, FileDoc/SAF/file roots; (6) exact Host Port responsibilities and missing implementation status; (7) retain the selected SharedJsScope trust-all/HTTPS-downgrade policy only for the dedicated shared-library client and preserve strict ordinary source HTTP.
- **Scope discipline:** no broad re-scan of 1,186 source files or rerun of 703-import indexing; no duplicate of completed method-level BaseSource/JsExtensions signature freeze (026P) or per-context source invocation analysis. Add only new source-backed dependency/port rows and cross-links to existing reports.
- **Exclusions:** no Gradle invocation/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network action; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance:** addendum contains one non-contradictory consolidated dependency disposition table and Host Port status matrix; each row cites the exact audit task/evidence and distinguishes mandatory Runtime candidate / provisional / conditional / App-only / unresolved; source-visible archive/image/coroutine semantics remain explicit; no dependency is described as resolved; all report hashes and `git diff --check` verified; addendum and audit result reread at result HEAD.
- **Procedure:** registration commit first, then reread both required lists from the new HEAD before substantive reconciliation. No Phase A gate is waived; this is documentation-only preparation for eventual Phase B review.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.93 Task 026AM result — dependency and Host Port matrix consolidated (2026-11-26)

- **Status:** completed for documentation-only reconciliation. Registration start HEAD `ad931f70b76ee584938cf47ac36985ff123b85b6`; registration/execution HEAD `b276b81384bcb4179bdfcb44cc20927109078f26`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Updated `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md` §5.2/§6.1.2 with the consolidated dependency table and Host Port status corrections. Addendum SHA-256 `ebd79204233babe4b679f276605519e45c4e91e024af8542e46b0b0d170081b4`.
- The table classifies mandatory Runtime candidates (Commons Text, AndroidX Collection, Jsoup/JsoupXpath/JsonPath, coroutine core, Hutool, pinned quick-transfer), Runtime API candidates (OkHttp), conditional candidates (Okio, Room common, Core KTX, libarchive, ICU), provisional BC, and App-only providers/UI/playback/file services. None is described as a resolved variant graph.
- Host Port updates correct the no-global-same-source-mutex semantics; keep SharedJsScope Runtime-owned; distinguish Runtime image decoding from App Glide transport; add archive/charset/dispatcher/binder responsibilities; keep generic SAF, Media3, Glide, AppCompat and lifecycle UI on the App side.
- Preserved the selected isolated SharedJsScope TLS policy: dedicated URL-only shared-library client only; ordinary source HTTP/login/TTS/image remain strict.
- **Evidence:** `/tmp/task026am-dependency-host-port-matrix/RESULT.md` SHA-256 `1609340fc18da44581f768c345538bd7d11d5f7abee8e3230b719d49ecffe9d6`; `INPUT-HASHES.txt` SHA-256 `dc1337351a7d7897e5e5c08f0c822018b6dffb0a0e71a224e423de7b9f10ee4a`; all entries in `CHECKSUMS.sha256` verified.
- **Validation boundary:** `git diff --check` passed. No source/Gradle/test/CI/build/DEX/R8/APK/device/network action; no App compile retry. Runtime variant resolution, ABI/R8, JNI/Room KSP and behavior parity remain NOT ESTABLISHED.
- **Disposition:** Task 026AM complete for docs only; Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** identify the smallest remaining non-build source/caller closure gap from the consolidated matrix; use a clean higher-capacity runner for Runtime-only variant resolution/compile when available. Do not retry App compilation.
### 4.27.94 Task 026AN preregistration — source JS file-storage utility API and Host Port closure (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-JS-FILE-STORAGE-UTILITY-CLOSURE-026AN`; registered / not started. Start HEAD `91c26506cc774f8f4d7e4a6d6b378a3ba511e2df`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AL closed archive/charset-specific JS methods but explicitly excluded unrelated FileUtils APIs. Task 026AJ identified AppContext/cache/file roots, and Task 026AM now records a general FileStoragePort without a method-level JS file API contract. The full source-visible file utility surface and its path/error/stream behavior therefore remain open.
- **Goal:** close the remaining pinned JsExtensions file/storage utility surface and exact Runtime-vs-App boundary. Preserve all JS-visible names/overloads/return/null/error behavior, path normalization and root policy, text/byte encoding, stream lifetime and cancellation. Do not repeat archive/charset semantics or migrate generic product file-import UI.
- **Allowed tracked files:** `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`, `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` and, only if the resulting method/port matrix requires it, `docs/audits/legado-runtime-3.0-phase-b-implementation-addendum.md`. Temporary evidence under `/tmp/task026an-js-file-storage/`. Read-only pinned upstream and current Badcat source/build/test declarations.
- **Required:** (1) enumerate all JsExtensions and inherited JS-visible file/path/stream methods and overloads using 026P matrix as baseline; (2) trace exact FileUtils/FileDoc/Uri/File/stream helper declarations and real callers; (3) classify local file, externalCache, cacheDir, asset, URI/content-provider and SAF behavior; (4) preserve canonical-root checks, relative/absolute path rules, traversal/symlink handling, directory listing order, overwrite/delete/create semantics, charset/BOM/byte conversion, empty/missing/error behavior, resource closure and size limits; (5) distinguish source-runtime file API from archive/charset helpers already covered in 026AL, SharedJsScope cache covered in 026AA, and generic import/export/SAF product paths; (6) define exact FileStoragePort/AppContext/Resource port operations and attachment owner without leaking Context/DocumentFile/Activity into Runtime.
- **Scope discipline:** reuse Task 026P signatures, 026AJ AppContext/root findings, 026AL archive/charset, 026AA shared-library cache and 026AB binder evidence. Do not repeat those tasks or scan all 1,186 sources. Inspect only the remaining file-related JsExtensions methods and their direct helpers/callers.
- **Exclusions:** no Gradle/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change; no broad filesystem migration, no SAF/file-manager/import/export UI migration, no archive/charset re-audit, no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Acceptance:** path/line-backed JS method and overload matrix; exact helper/caller and path-root/encoding/error/stream semantics; Runtime behavior vs App FileStorage Host Port disposition; focused security/compatibility differential test list; report/input hashes; result recorded and reread. No runtime parity or resolved dependency claim.
- **Procedure:** commit registration first, then reread both required lists from that new HEAD before substantive source/caller inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.95 Task 026AN result — source JS file-storage API and Host Port classified (2026-11-26)

- **Status:** completed for bounded read-only source/API/caller closure. Registration start HEAD `91c26506cc774f8f4d7e4a6d6b378a3ba511e2df`; registration commit/execution HEAD `938af6da748705bfe59db1687cb7f275fb0fc93f`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Closed the pinned JsExtensions file surface: importScript, cacheFile overloads, downloadFile overloads, getFile/readFile, readTxtFile overloads, deleteFile and getTxtInFolder. Reconciled the 026P signature matrix rows and exact FileUtils/AnalyzeUrl/CacheManager/WebJsExtensions callers.
- **Security:** upstream UrlOption.type is unvalidated and interpolated into a FileUtils.getPath output filename; parent segments can escape externalCache and create app-private files. Do not reproduce this path traversal. Canonical per-source root validation and strict extension validation are mandatory, with the compatibility behavior change explicitly reviewed.
- **Port split:** SourceFilePort, SourceDownload composition over SourceHttpPort + SourceFilePort, SourceCachePort, SourceScriptFileCacheStore, ArchivePort and WebJsExtensions App bridge remain separate. cacheFile URL metadata, java/cache key-value, cache.putFile/getFile ACache, SharedJsScope shareJs cache and physical files are not interchangeable.
- **Current Badcat differences:** per-source SHA-256 physical roots and RhinoSourceFileHandle are stricter than upstream's shared externalCache/java.io.File behavior; current download path is opaque token, has size/status checks and only parses type from AnalyzeUrl options; file charset/folder/delete semantics are not yet exact parity. Existing test source was inspected but not executed.
- **Addendum:** §5.2 port matrix split and §5.3 source JS file/storage compatibility contract added. SHA-256 `ade8eb3846e9ab70f0118bd62298a9bb037400a6a795b202de9bb80ae3deace1`.
- **Evidence:** `/tmp/task026an-js-file-storage/RESULT.md` SHA-256 `d69862e8e975f500395d6667db48fd7f5a9285ccff1c0ed9deae1d4ba8bcb0ce`; `INPUT-HASHES.txt` SHA-256 `b100f73c6d7c90392dba882a5eb83147a7995a44a5bc9c8cd40082fb5c38c27a`; checksum file verified.
- **Boundary:** no tests/build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/UI/Reader changes. Runtime path/AnalyzeUrl/cache/charset parity remains NOT ESTABLISHED.
- **Disposition:** Task 026AN complete for static file/storage classification only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** security-review the upstream URL-option type traversal and record the approved compatibility policy before any file/download implementation. Then continue remaining non-build source/caller closure; do not retry App compilation.
### 4.27.96 Task 026AO preregistration — AnalyzeUrl.type path traversal security review (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-ANALYZEURL-TYPE-PATH-SECURITY-REVIEW-026AO`; registered / not started. Start HEAD `31633820118b6a8ef786f53e762a6e8c1aaa7a7d`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AN found that upstream AnalyzeUrl.UrlOption.type is accepted without a path-safe validation and is interpolated into FileUtils.getPath output names by both downloadFile overloads. This can escape externalCache. A future implementation must not reproduce this path traversal, but a strict extension filter changes source-visible behavior and requires a compatibility/security decision.
- **Goal:** read-only threat-scope review of every source of UrlOption.type, parser/setter validation, downloadFile callsites and all path consumers; identify legitimate extension values, precise path traversal reachability, affected API overloads and safe compatibility alternatives. Recommend a secure deterministic policy, but do not mark it user-approved or implement it.
- **Allowed tracked files:** Stage-0 audit, Runtime overview and Phase B addendum only. Temporary evidence `/tmp/task026ao-analyzeurl-type-security/`. Pinned upstream and current Badcat source/tests are read-only.
- **Required:** trace URL-option JSON parsing, UrlOption.type property/setter/UI/import/export callsites, downloadFile(url) and downloadFile(hex,url) path construction, other uses of type/suffix, file root/canonical helper behavior; classify valid/common type strings and path segments; show normalized path examples; propose exact extension allowlist/fallback behavior, canonical per-source-root validation, symlink/TOCTOU and atomic-write requirements; list compatibility/security differential fixtures.
- **Scope discipline:** reuse Task 026AN path/caller evidence and Task 026AJ/026AL root/charset findings. Do not repeat the full file API audit, generic HTTP analysis or archive/charset closure. Do not inspect unrelated source scripts or run payloads that write files.
- **Exclusions:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change; no actual exploit write/delete; no extension-policy implementation or claim of user approval.
- **Acceptance:** exact URL-option type input/caller matrix; validated path traversal proof by lexical/canonical normalization only; legitimate extension inventory; safe policy recommendation with explicit behavior changes and open user decision; report/input hashes; reread and commit.
- **Procedure:** commit registration first, then reread both required lists from that new HEAD before substantive inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.97 Task 026AO result — AnalyzeUrl.type path traversal security review (2026-11-26)

- **Status:** bounded read-only threat-scope/path-construction review complete. Registration start HEAD `31633820118b6a8ef786f53e762a6e8c1aaa7a7d`; registration/execution HEAD `3461fa870eb865ce3e6dfffc23b7a64f07e61652`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- AnalyzeUrl parses URL-option JSON and assigns type without validation; setType only drops null/blank. UrlOptionDialog inserts raw editType text into BookSource/RSS rule editors. Source JS can supply arbitrary URL option suffixes to both JS-visible downloadFile overloads. CurlAnalyzeUrlConverter excludes type.
- Both pinned downloadFile overloads append raw type to the MD5-16 filename via non-canonicalizing FileUtils.getPath. File.createFileReplace can delete an existing target and mkdirs parent directories. Primary download deletes target before network; deprecated hex overload replaces target before decode. The separate getFile canonical check is not called.
- Lexical normalization demonstrates escape from internal cache fallback to sibling files/shared_prefs/databases paths using type=../../../...; from an illustrative external-cache root, nine parent segments can normalize to an internal app-private path. No device path was queried and no filesystem operation/exploit was performed.
- No closed extension enum exists. Confirmed book/archive extensions fit the existing UrlUtil 1–5 ASCII-alphanumeric suffix grammar. Explicit type bypasses that helper. BookInfo uses a separate display-name suffix grammar and should not force a global UrlOption parser change.
- Current Badcat implementation applies a 1–5 alphanumeric suffix filter, safe URL suffix fallback and source-private opaque file token. Existing tests include benign epub/dat and path-argument traversal/symlink cases but no malicious downloadFile type fixture; tests were not executed.
- **Recommendation only:** validate at both download sinks; keep primary missing-type suffix fallback and deprecated missing-type empty result; reject invalid explicit nonblank suffix before network or filesystem mutation; enforce canonical per-source root, symlink defenses and temp-file atomic replacement; never delete old target before success. This changes behavior for unusual explicit type strings. Whether invalid values reject or fall back remains a user decision; policy is NOT approved or implemented.
- Phase B addendum §5.3.1 records the recommendation and decision-pending boundary. Addendum SHA-256 `5c04602d238a897432c806d85af4ed7d9854d055837ba719cdce076dc1806b11`.
- **Evidence:** `/tmp/task026ao-analyzeurl-type-security/RESULT.md` SHA-256 `068eb8dcd56769ea8e0d9f298abafe815e5320c27931dac685a4d9367c3673f6`; `type-ingress.tsv` SHA-256 `b6cdba9b042f8535cf4f543e1e767e3a4fbced05c2fd17f52f19076f38518179`; `path-normalization.txt` SHA-256 `bbe5d0d50c88c476b55cef5de6bf666805b194ee08def23eda00076e123b2e63`; `INPUT-HASHES.txt` SHA-256 `d594db104ef1d1bde4b39b8033999265880779e5cc469a0b826326a39b77ecb0`; all checksums passed.
- No build/test/CI/Gradle/dependency resolution/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes. `git diff --check` passed. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** obtain explicit user approval for the invalid explicit type behavior before any file/download implementation. Continue remaining read-only Phase A closure only; do not retry App compilation.
### 4.27.98 Task 026AP preregistration — Hidden WebView API and host lifecycle closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-HIDDEN-WEBVIEW-API-HOST-LIFECYCLE-CLOSURE-026AP; registered / not started. Start HEAD `1a2e42a161441045f58a33359877e5177e5219f2`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** 026P matrix assigns eight JsExtensions declarations to HiddenWebViewPort: webView (2 overloads), webViewGetSource (3), webViewGetOverrideUrl (3). These are unannotated Rhino-facing methods backed by BackstageWebView/WebViewPool and are distinct from WebJsExtensions' Android JavaScript-interface bridge and the SourceNavigationBridge already audited in 026AB.
- **Goal:** read-only exact source/caller/lifecycle/cache/cookie/header/timeout/threading/cancellation closure for the Hidden WebView surface; classify Runtime orchestration versus App Android WebView ownership and define required port semantics without implementing them.
- **Allowed tracked files:** Stage-0 architecture audit, Runtime overview and Phase B addendum only. Temporary evidence `/tmp/task026ap-hidden-webview/`. Pinned upstream and current Badcat source/tests are read-only.
- **Required:** exact 8 declaration signatures/nullability/default overload delegation; all JS docs/completion and source callsites; Rhino Java binding exposure versus Android @JavascriptInterface; main-thread rejection and runBlocking/coroutine context behavior; BackstageWebView request, load, JS evaluation, regex capture, delay, timeout, response/error semantics; source headers/cookies/tag; cacheFirst behavior and cache owner/key/expiry; WebViewPool capacity/acquire/release/recycle/cleanup/initialization and cancellation; Android Context/Looper/Handler/WebView/VisibleWebView dependencies; compare current Badcat method surface and existing test source without executing tests.
- **Scope discipline:** reuse 026AB SourceNavigationBridge and 026AK visible-browser/lifecycle findings; do not repeat WebJsExtensions async file bridge, SourceHttpPort general OkHttp closure or VisibleBrowserPort. Distinguish hidden pooled WebView from user-visible browser, BackstageWebView from Android bridge proxy, and WebView request path from AnalyzeUrl/SourceHttpPort.
- **Exclusions:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change; no WebView execution, page fetch or dynamic network test.
- **Acceptance:** method/overload matrix; exact source callsite and App dependency closure; lifecycle/thread/cancellation/cache/cookie/header/error contract; current Badcat gap classification; evidence/input hashes; report reread and result commit. Phase A and Stage gates unchanged.
- **Procedure:** preregister first; reread Master Workflow and Runtime Overview in full from the registration commit before substantive inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.99 Task 026AP result — Hidden WebView API and host lifecycle classified (2026-11-26)

- **Status:** bounded read-only source/caller/host lifecycle closure complete. Registration start HEAD `1a2e42a161441045f58a33359877e5177e5219f2`; registration/execution HEAD `4eaa21a1d568edc9bb124d2dc580d12e1998a7b7`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Closed the eight unannotated Rhino JsExtensions declarations: webView (2), webViewGetSource (3), webViewGetOverrideUrl (3). They are synchronous String? methods with main-thread rejection and runBlocking of the Rhino/source navigation context, not Android @JavascriptInterface methods.
- BackstageWebView callers include JsExtensions, AnalyzeUrl WebView GET/POST, AnalyzeRule webJs and App-only CodeEditViewModel. AnalyzeUrl needs StrResponse metadata; AnalyzeRule needs isRule/result injection and a 10s timeout; code preview uses HTML-only url=null and 5s timeout. WebJsExtensions webViewAwait/webViewGetSourceAwait are a separate Activity lifecycleScope RPC bridge.
- BackstageWebView preserves HTML-only loading, null-JS outerHTML default, WebView cacheFirst, 60s default timeout, capture regex and delay/retry semantics, redirect StrResponse, source cookie sync and optional rule bridge. CookieManager -> CookieStore sync is asynchronous and keyed through source tag. WebView cache is distinct from CacheManager.
- WebViewPool is a global pool shared with visible browser/RSS/BookInfo/video/login/dialog surfaces. Hidden calls use forBackground=true and only reuse views never attached to a window. Pool release resets selected settings and known interfaces but does not explicitly clear cookies/cache/DOM storage/history. Owned WebView SSL errors proceed; mixed content/content access are enabled. These security semantics are separate from SharedJsScope TLS and SourceHttpClient.
- Current Badcat has only a model-neutral HiddenWebViewPort contract and data-shape tests; no production adapter, Runtime wiring or Rhino method surface. The request is more restrictive than upstream and lacks result/isRule/sourceKey/full context/StrResponse metadata.
- Addendum §5.2 and §5.4 updated. Addendum SHA-256 `7c2573f80013e35efb3619a082b15ccee60b47fd931e397307ec37f6101cfdf2`.
- **Evidence:** `/tmp/task026ap-hidden-webview/RESULT.md` SHA-256 `af2080d2023ef1fe75b7c6146cf2a69c8c08e924e4c86df6182af60074c59d68`; `api-caller-matrix.tsv` SHA-256 `a20d4468db641bc9c80f47296b54b6ecd94b9c52533aece0f529af87a67c6e16`; `callsite-matrix.tsv` SHA-256 `9cbbfd380c677431b14f058c4fa1b2a5d68d35c872546828973934ede0a82ab4`; `port-contract-gaps.tsv` SHA-256 `41c6878ae9fe913789141f544ae18ccdde09c01f3b708e803f288ed8992f21cf`; `INPUT-HASHES.txt` SHA-256 `e04a1b4a27927fdacd9a5168601e5c5d0695a764d5765496e7a234244e3c5132`; checksums passed.
- No WebView execution or tests/build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/UI/Reader changes. Phase A remains open; broad migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** reconcile HiddenWebViewPort request/response shape with the already frozen source caller matrix before any implementation preregistration; separately obtain explicit security policy approval for upstream WebView SSL proceed/mixed-content behavior.
### 4.27.100 Task 026AQ preregistration — Source Cookie Store identity and lifecycle closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-SOURCE-COOKIE-STORE-IDENTITY-CLOSURE-026AQ; registered / not started. Start HEAD `cffae606d6b64a929b955a3ecb38c83bc0e353c5`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** the consolidated Host Port matrix marks SourceCookiePort MISSING because current cookie APIs differ in sourceId/sourceKey/URL identity. Prior 026AH covered source HTTP caller/dependency boundaries; 026AP covered BackstageWebView CookieManager -> CookieStore synchronization. Neither closed the complete upstream CookieStore persistence, identity, lifecycle and caller contract.
- **Goal:** read-only exact upstream cookie model/store/manager/DAO/caller closure and current Badcat cookie adapter comparison; determine whether cookies are source-key, domain, URL or sourceId scoped, and define the required Host Port semantics without implementing them.
- **Allowed tracked files:** Stage-0 architecture audit, Runtime overview and Phase B addendum only. Temporary evidence `/tmp/task026aq-source-cookie-port/`. Pinned upstream and current Badcat source/tests are read-only.
- **Required:** full CookieStore and CookieManager interfaces/implementations; cookie entity/DAO schema and persistence; BaseSource getHeaderMap/getCookie/setCookie and enabledCookieJar semantics; AnalyzeUrl request/cookie update; JsExtensions cookie API; BackstageWebView readback already classified in 026AP; login/source edit/import/export/delete/clear callsites; source key vs getKey vs sourceId vs domain identity; cookie parsing/merge/expiry/session/persistence/cache semantics; OkHttp CookieJar callback timing; current Badcat SourceCookiePort/SourceRequestClient/store/Room/App adapters and tests; source method/annotation/signature exposure.
- **Scope discipline:** reuse 026AH HTTP request and cookie-header evidence, 026AP WebView cookie sync, 026AA source-less SharedJsScope fetch and 026AB source binding identity. Do not repeat general OkHttp, WebView pool, login UI lifecycle or SharedJsScope TLS. Distinguish global Android CookieManager, persisted CookieStore, source cookie header map and OkHttp CookieJar.
- **Exclusions:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change; no live cookie access, account login or remote request.
- **Acceptance:** exact cookie API/signature/caller matrix; identity/key/domain/persistence/lifecycle contract; HTTP and WebView synchronization paths; current Badcat gap matrix; input/report hashes; result reread and commit. Phase A and Stage gates unchanged.
- **Procedure:** commit registration first; then reread Master Workflow and Runtime Overview in full from the registration HEAD before substantive source inspection.
- **Disposition at registration:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
### 4.27.101 Task 026AQ result — Source Cookie Store identity and lifecycle classified (2026-11-26)

- **Status:** bounded read-only source/API/caller/host persistence closure complete. Registration start HEAD `cffae606d6b64a929b955a3ecb38c83bc0e353c5`; registration/evidence HEAD `f56e542afe561e9d1d445c60cd2524fe66ea7a12`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Identity:** upstream CookieStore is keyed by effective registrable domain (eTLD+1/IP/raw-input fallback), not sourceId. Room Cookie.url is the domain bucket. All sources on the same domain share persistent and session cookie values. BookSource.getKey()/Badcat sourceId is the source URL; getTag() is display metadata. BackstageWebView tag callers pass getKey(). Login header/info are separately source-URL-keyed.
- **Persistence:** persistent cookie values use Room CookieDao plus CacheManager memory; session values use process memory only and override persistent names. Optional encrypted backup covers CookieDao rows but not session cookies; restore merges ordinary domain rows and raw-inserts legacy pipe-key rows. CookieStore.clear() only removes legacy pipe-key rows.
- **JS/API:** CookieStore is bound as cookie in BaseSource.evalJS, JsSourceEngine, AnalyzeUrl and AnalyzeRule; preserve set/replace/get/remove/map conversion and public setWebCookie/getKey/clear, plus separate java.getCookie(tag[,key]) overload. CookieStore.getKey contains a raw-URL session lookup inconsistency; the current Badcat cookie object omits setWebCookie/map converters/clear and adds removeCookie(url,key), which upstream only exposes on CookieManager's internal helper.
- **HTTP:** AnalyzeUrl keys by target request domain and uses enabledCookieJar marker. OkHttp/Cronet load/save through CookieManager on marked exchanges/redirects. Set-Cookie attributes flatten to name/value persistent/session maps; internal marker must not reach origin.
- **WebView:** BackstageWebView asynchronously writes CookieManager values back under source.getKey(); Login/RSS/browser WebViews have separate App paths. Upstream setWebCookie/applyToWebView clears all WebView session cookies globally before setting URL cookies. removeCookie expires visible names for host/eTLD+1 without explicit path/domain. This host behavior needs explicit isolation review.
- **Badcat:** SharedPreferencesSourceCookieJar is shared across sourceId clients and stores values by domain, directionally matching upstream identity. It is not a Runtime port and lacks Room/backup wiring; parser/limits/empty/null/expiry/header-trim semantics differ. DefaultProcessCookieBridge has callback/readback-aware WebView operations but no production callsite; current jar clear does not itself clear WebView cookies. No SourceCookiePort or production Runtime injection exists.
- **Tests:** inspected only: Badcat cookie jar 16, WebView bridge 9, login session 12, Android WebView invalidation 3; pinned upstream backup compatibility 5. None executed.
- **Addendum:** §5.2 SourceCookiePort row and §5.4 cookie compatibility contract updated; SHA-256 `fb48798a1666b8a79de3a5bb96560a5f673d64e74bcadfdf9315a5cc5482120c`.
- **Evidence:** `/tmp/task026aq-source-cookie-port/RESULT.md` SHA-256 `9183c22f3a905b423428b65e9ce2c9c96caef6dd9555de8534a8a02cdec5c88a`; callsite matrix `f1a04396433938e8f7ea1c4a4c46dc67c25fc35eef17a2c18e94ad520f588db9`; identity matrix `09909ec7a2a6802d9fa7ef770dbdd23c88c24aa710e53afaf8cc3e6b3e5a7fe8`; port-gap matrix `ac461979177feedb86370d61690e6fd66e1d24c6ff77328a36387faaf4b81db7`; input manifest `155455009d57b048d19dfd0d9a2e43d4d5146509b13a1e961c2f4b89eea38ee9`; 53 hash entries; checksums passed.
- No Gradle/dependency/variant resolution, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry; no production changes. Phase A remains open; broad migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** reconcile the CookieStore facade and WebView invalidation contract before implementation preregistration; separately resolve the global WebView session-cookie clearing policy. No App compile retry under §24.119.
### 4.27.102 Task 026AR preregistration — CookieStore JS facade and WebView invalidation contract

- **Task ID:** `R3-S0-T026-PHASE-A-COOKIE-FACADE-WEBVIEW-INVALIDATION-CONTRACT-026AR`; registered / not started. Start HEAD `ec569c071338ff5fd5b172e80ef944498196a87f`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AQ §24.188 closed domain-bucket identity and persistence/caller semantics, but left the exact CookieStore object API/facade mismatch and the global Android WebView session-cookie clearing policy unresolved.
- **Goal:** read-only reconciliation of every CookieStore JS-visible member against 026P and current Badcat Rhino bindings, plus exact WebView cookie sync/invalidation call order, scope and callback lifecycle. Produce policy alternatives for global session-cookie clearing; do not decide for the user.
- **Allowed:** this overview and Stage-0 audit only; read-only upstream/Badcat source and test inspection; temporary evidence under `/tmp/task026ar-cookie-facade-webview/`. Phase B addendum is read-only.
- **Reuse:** 026P signature matrix; 026AA shared-library adapters; 026AB runtime-entry binding; 026AP Hidden WebView; 026AQ cookie identity/persistence. Do not repeat domain identity, general HTTP, WebView pool or SharedJsScope TLS.
- **Required:** exact CookieStore members/signatures/null/error semantics; distinguish CookieStore from CookieManager helpers and `java.getCookie`; compare Rhino facade construction and all production callers; trace setWebCookie/applyToWebView/removeCookie/clear, Android CookieManager global/session effects, asynchronous readback and logout/source/domain invalidation; compare the test-only DefaultProcessCookieBridge; present global-clear policy alternatives with compatibility/security consequences and required tests.
- **Hard exclusions:** no source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device/network/live-cookie actions; no App compile retry under §24.119; no production bridge/facade implementation, no user-policy assumption, no Task 027 or Stage-1.
- **Acceptance:** path-backed API/caller and WebView scope/order matrices, explicit Badcat gaps and production-wiring status, policy decision brief, report/input hashes, result reread and clean worktree. Static evidence only.
- **Procedure:** preregister first, then reread both required lists fully from this registration HEAD before substantive inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.103 Task 026AR result — CookieStore facade and WebView invalidation contract classified

- **Status:** bounded read-only API/caller/WebView invalidation review complete. Registration start HEAD ec569c071338ff5fd5b172e80ef944498196a87f; registration commit / substantive inspection HEAD dae68458278cc479c60f9d17335034227307f5ce; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **CookieStore API:** 026P did not inventory the separately bound CookieStore object. Its source contract is six CookieManagerInterface methods (setCookie, replaceCookie, getCookie, removeCookie, cookieToMap, mapToCookie) plus three public CookieStore methods (setWebCookie, getKey, clear). This is distinct from java.getCookie(tag[,key]) and from CookieManager.removeCookie(url,key).
- **Badcat facade:** RhinoSourceCookieExtensions exposes six methods but omits cookieToMap/mapToCookie/setWebCookie/clear; narrows setCookie nullability; and adds the wrong-namespace removeCookie(url,key) overload. Existing RhinoSourceScriptRuntimeTest explicitly asserts that extra overload. CookieStore.clear only deletes legacy CookieDao OkHttp rows; it must not be mapped to Badcat's full clearDomain.
- **WebView:** upstream setWebCookie/applyToWebView call removeSessionCookies(null) globally before setting one URL's pairs. This can remove unrelated WebView session cookies across all origins in the process; the source does not await callbacks, flush or read back. CookieStore.removeCookie(url) is a separate domain-store clear plus host/eTLD+1 visible-name expiry. BackstageWebView separately imports page-finish cookies asynchronously under source.getKey().
- **Badcat wiring:** DefaultProcessCookieBridge has callback-aware URL sync and bounded domain/path invalidation, but repository search found no production construction/callsite. No SourceCookiePort declaration exists. SharedPreferencesSourceCookieJar has no Android CookieManager operations; the primary factory wires only the domain store callbacks. SourceCatalogActivity's separate runtime has only read/remove/clear callbacks.
- **Policy:** exact global upstream purge, narrower URL/domain expiry, and no implicit purge/explicit blocked operation were compared. CookieManager.getCookie does not expose original cookie attributes, so scoped expiry cannot reliably isolate session-only cookies or guarantee complete path coverage. No policy was selected; user decision remains required.
- **Evidence:** /tmp/task026ar-cookie-facade-webview/RESULT.md SHA-256 9de427f1fa8f5ac0931e93a330116f0f11964b1e9189e46d669d7f1a16e3fc1a; cookie API matrix 264c3e83d6a3b0f033acf7dd091883aea98e0f5e3e215c35317b8148964b1716; invalidation matrix 7ee68a82e32ecc22c6b93e84a865a5756b4316e558f36bd9b7f111d501bb255d; Badcat gap matrix 38c08616900b096687d262ad68cd6feac10463e3e07e1c90521fe8bb99ba014a; input manifest 845b1407d0520072ab331c811934c12f3f8a0f045b11f374cd61a83d473fcba2; 18 source/document/test inputs; checksums passed.
- **Validation boundary:** tests inspected only; none executed. No Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device/network action; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change; no App compile retry. Phase B addendum was read-only and unchanged; git diff --check passed.
- **Disposition:** Task 026AR complete for static CookieStore/WebView contract only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** obtain an explicit user decision on global WebView session-cookie clearing before registering production facade/bridge implementation. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.

### 4.27.104 Task 026AS preregistration — Hidden WebView SSL/mixed-content security policy review (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-WEBVIEW-SSL-MIXED-CONTENT-SECURITY-REVIEW-026AS; registered / not started. Start HEAD 4225694d321fc181829e866feb2dfb32924831f9; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** 026AP §24.186 records permissive SSL-error handling, mixed-content and file/content access settings in pooled BackstageWebView, shared by multiple product surfaces. 026AR §24.190 separately records global WebView session-cookie clearing. TLS/mixed-content and cookie-clearing decisions must remain separate.
- **Goal:** read-only security/caller review of WebView SSL certificate errors, mixed content, file/content access, pooled view reuse/release and all affected source/product paths. Prepare explicit compatibility/security policy alternatives; do not select for the user.
- **Required:** exact pinned WebViewClient/WebChromeClient settings and callback behavior; proceed/cancel reachability; API-level mixed-content behavior; JavaScript/file/content access; WebViewPool acquisition/release/reset and callers (hidden source, visible browser, RSS, BookInfo, video, login/dialog/code preview); shared state/cookie/cache isolation; current Badcat defaults/adapters.
- **Alternatives:** upstream permissive behavior; strict certificate/mixed-content/file-access defaults; or isolated WebView profiles/pools by trust boundary. Record compatibility, attack surface and required tests for each.
- **Boundary:** docs-only registration/result; no production WebView settings, source/test/Gradle/manifest/UI/Reader/workflow edits, build/test/CI/device/network, or App compile retry under §24.119. Reuse 026AP/026AR; do not conflate WebView TLS with the already selected SharedJsScope-only trust-all policy or ordinary source HTTP TLS.
- **Next:** after registration commit and full required-list reread, complete the bounded source/caller review, record exact evidence and leave policy unselected for explicit user decision. Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.105 Task 026AS result — Hidden WebView SSL/mixed-content trust boundary classified (2026-11-26)

- **Status:** bounded read-only source/caller/security review complete. Registration start HEAD `4225694d321fc181829e866feb2dfb32924831f9`; registration/execution HEAD `bb90bf905ed6adcaa6d2a902dfb6def76ff6b007`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Pooled policy:** pinned WebViewPool globally enables JavaScript, DOM storage, `MIXED_CONTENT_ALWAYS_ALLOW`, media playback without gesture and content URI access. It is shared by hidden source execution, visible browser, RSS, BookInfo, video, login and dialog surfaces. Release resets selected JS/UI/cache-mode/viewport fields but does not explicitly clear cookies, DOM storage, WebView cache/history or reset mixed-content/content/file-access settings. Cross-feature state leakage is a static risk, not dynamically demonstrated.
- **SSL:** BackstageWebView Html/Sniffer clients proceed on any SSL error while the view remains owned by the active context, otherwise cancel. Browser, RSS, login and BottomWebViewDialog clients unconditionally proceed regardless of the error. No certificate-error classification or user confirmation exists. This accepts invalid server identity and creates MITM exposure for page content, source scripts, cookies and login credentials.
- **Mixed content/content access:** pooled views allow HTTP subresources inside HTTPS pages and content URI access. File access is not explicitly assigned by WebViewPool; effective value needs API-level runtime verification. CodeEditActivity has a separate stricter WebView with file/content access disabled.
- **Manifest distinction:** upstream targetSdk 36 has a network-security base config allowing cleartext and debug-only user/system trust anchors. Badcat targetSdk 36 sets `usesCleartextTraffic=true` and has no networkSecurityConfig reference. Cleartext permission is separate from accepting SSL certificate errors.
- **Badcat gap:** no production BackstageWebView/WebViewPool/SSL override/mixed-content implementation found. SourceBook and ReaderCss WebViews disable JavaScript and file/content access; they are not the source hidden WebView or visible browser/login/RSS integration.
- **Options:** A reproduce upstream permissive behavior (best compatibility, highest security risk); B strict SSL/mixed-content/file/content defaults (safer, may break legacy sources); C separate WebView profiles by trust boundary with strict TLS baseline and narrowly scoped mixed-content capability (more work, better isolation). No policy was selected. Recommendation for review: do not retain unconditional SSL proceed as default; prefer strict certificate validation and assess mixed-content exceptions per source.
- **Separation:** Task 026AR global session-cookie clearing remains a distinct unresolved choice. The already selected SharedJsScope-only trust-all/HTTPS-downgrade client does not authorize permissive WebView TLS.
- **Evidence:** `/tmp/task026as-webview-security/RESULT.md` SHA-256 `6d93f49e373d1d8b1597774671769f079e31a3c5f8ad954e60cd658e283f1bb6`; input manifest `d5c098eb12d05e449c0819fd18ffb74e9e11e24bac7695025f40b66e841b21d5` (18 files); security matrix `d875180c63eb0fd67062eafcb0874371127690b65f6c964b32cf125326172217`; pool caller matrix `df397118e64e3fe014f8eb3094d6503b1da474684bea29e8c142ff00b21c1ee3`; checksums passed.
- **Validation boundary:** no tests/build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network/WebView execution; no App compile retry; no production/source/test/Gradle/manifest/schema/UI/Reader/workflow changes. `git diff --check` passed.
- **Disposition:** Task 026AS complete for static policy review only. WebView SSL/mixed-content policy remains not approved/not implemented. Phase A open; broad migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Next:** obtain explicit user approval before registering production WebView security/profile changes. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.

### 4.27.106 User decision — WebView security policy Option A approved

- The user explicitly selected **Option A** from Task 026AS: reproduce the pinned upstream permissive WebView behavior for the hidden BackstageWebView and visible browser/RSS/login/dialog surfaces.
- Approved parity includes unconditional SSL-error `proceed()` behavior, pooled `MIXED_CONTENT_ALWAYS_ALLOW`, JavaScript/DOM storage enabled, `allowContentAccess=true`, and the existing shared WebViewPool reuse/release behavior.
- `allowFileAccess` was not explicitly set by upstream WebViewPool; this decision does not newly enable it. It also does not authorize universal file-URL access, new JavaScript interfaces, third-party cookies, new cleartext exceptions, or any broader weakening.
- This is an acknowledged compatibility-over-security tradeoff: invalid TLS identity can be accepted, HTTPS pages may load modifiable HTTP subresources, and pooled state may persist across trust contexts. It does not alter ordinary source HTTP TLS, the separately approved SharedJsScope client boundary, or current isolated Reader/CSS preview WebViews.
- Decision recording is not implementation and does not close Phase A. Any production change needs a separately preregistered task and validation. Task 026AR's session-cookie clearing decision remains independent and unresolved.

### 4.27.107 Task 026AT preregistration — AnalyzeUrl request-option and SourceHttpPort caller closure (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-ANALYZEURL-REQUEST-OPTION-HOST-PORT-CLOSURE-026AT`; registered / not started. Start HEAD `fe7d895fb480bce2d6d3c45a369cbf89653af3ed`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026AH classified general OkHttp/Response ownership but the addendum still records missing `dnsIp`, `serverID`, `bodyJs`, `webView` and `webViewDelayTime` in current SourceHttpRequest. Task 026AP separately classified HiddenWebView. Exact URL-option parsing, merge precedence and caller routing remain open.
- **Goal:** read-only audit of pinned AnalyzeUrl.UrlOption/request construction/dispatch and every real caller, compared field-by-field with Badcat SourceHttpRequest/SourceHttpClient. Define the typed contract gap without repeating general HTTP, cookie, HiddenWebView or path-security audits.
- **Required:** exact UrlOption fields/default/null/parse precedence; CurlAnalyzeUrlConverter support; method/body/charset/header/multi-header/cookie/redirect/retry/timeout/cache/dnsIp/serverID/bodyJs/webView/webViewDelayTime semantics; JS overloads/callers; source identity and CoroutineContext; response/error/body lifecycle; current Badcat mapping; strict SourceHttpPort vs HiddenWebViewPort vs dedicated SharedJsScope client separation.
- **Reuse:** 026AH HTTP/OkHttp, 026AP HiddenWebView, 026AQ/026AR cookie, 026AN/026AO file/download, 026AA SharedJsScope TLS. Do not repeat those inventories or decide the pending UrlOption.type security policy.
- **Allowed:** docs-only audit/overview and, if necessary, Phase B addendum correction; temporary evidence under `/tmp/task026at-analyzeurl-request-options/`. Pinned/Badcat source is read-only.
- **Excluded:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network request; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no TLS expansion, no type policy selection, no migration/Task 027/Stage-1.
- **Acceptance:** exact option/ingress/caller matrix, request dispatch map, field-by-field host gap, typed port boundary, cancellation/error/response lifecycle constraints, hashes and reread. Phase A remains open; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.
- **Procedure:** registration commit first; reread both required lists from that HEAD before substantive inspection.

### 4.27.108 Task 026AT result — AnalyzeUrl option/caller and HTTP transport gap closed statically (2026-11-26)

- **Status:** bounded read-only source/API/caller review complete. Registration start HEAD `fe7d895fb480bce2d6d3c45a369cbf89653af3ed`; registration/execution HEAD `3c66ecef706f7241f6ad54a839deba6faf94d769`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Pinned UrlOption:** 16 fields: method, charset, headers, body, origin, retry, type, webView, webJs, timeout, followRedirects, dnsIp/resolveIp, js, bodyJs, serverID, webViewDelayTime. URL JS/template/page expansion occurs before comma-JSON parsing; source headers are loaded first, source `proxy` is extracted from source header config, then URL-option headers overlay.
- **Material mismatches:** upstream maps only POST/HEAD specially and defaults all other methods to GET; Badcat executes additional PUT/PATCH/PROPPATCH/REPORT methods. Upstream charset controls query/form encoding and `escape`, not response decoding; Badcat rejects `escape` and applies named charset to response. Upstream source proxy and same-site login-header semantics are absent. Upstream retry retries all non-success/non-3xx responses regardless of method, while Badcat retries selected transient failures only for GET/HEAD. Upstream timeout changes read + derived call timeout; Badcat sets connect/read/write/call equally. Upstream `dnsIp`, WebView, type, origin/serverID and delay behaviors are missing or separately product-owned. `js`/`bodyJs` are not equivalent; production `java.ajax` direct lambdas bypass gateway stages.
- **Request/response contract:** current SourceHttpRequest/Response cannot represent proxy/DNS, raw OkHttp Response, StrResponse metadata, live InputStream, multipart upload, data URI, or complete WebView/result flow. Upstream has separate string/raw response/byte/stream/upload paths and data-URI handling. Glide/Media3 remain App adapters per 026AK.
- **Caller inventory:** 60 direct AnalyzeUrl constructor references in 32 pinned source files. Source search/explore/detail/TOC/content/rule/JS/image/dictionary paths are Runtime candidates; browser/RSS/review/audio/video/Glide/WebDAV/config/import/local-book and other product callers remain App-owned unless proven otherwise. `UrlOptionDialog` and `CurlAnalyzeUrlConverter` are partial App editing helpers, not full runtime parser coverage.
- **TLS correction:** upstream `HttpHelper.okHttpClient` is globally configured with unsafe trust manager/hostname verifier and SSL downgrade redirects enabled. `getProxyClient(null)` returns it, and `AnalyzeUrl.getClient()` uses `getProxyClient(proxy)`. Therefore normal upstream AnalyzeUrl requests and SharedJsScope library downloads share the permissive global client. The user-selected Badcat policy remains intentionally narrower: trust-all/HTTPS downgrade only for the dedicated SharedJsScope client; ordinary Badcat source HTTP stays strict. This is an explicit security/compatibility divergence from pinned upstream, not exact parity. Do not broaden ordinary source HTTP without a separate user decision. This is distinct from the WebView Option A decision in 026AS.
- **Evidence:** `/tmp/task026at-analyzeurl-request-options/RESULT.md` SHA-256 `0cf5527184d564d8c5ab7fc4343eb1bed8a5eaf624b5787d432eba81c3245c25`; option matrix `957369a83fcc9ba5f116065f8849fbdd4a61f8b28811bb3d949cfbf413cd282e`; caller matrix `b8866aa83ced51c930aa90bb5c9101b6a245796bee551e23c9bf76c849017b02`; callsite inventory `7a229a834045f924d641d28174e503093151f3114d15db0731628f09e0f6064f`; input manifest `0a262523191fd2f666a51caaea5bd3de6b3be20ef9c4fcc1aee5903448d6cb03` (51 source/test files).
- **Validation:** no tests/build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network/live request; no App compile retry; no production/source/test/Gradle/manifest/schema/UI/Reader/workflow changes. `git diff --check` passed.
- **Disposition:** Task 026AT complete for this static slice. Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**. The source HTTP request/response API remains partial.
- **Next:** continue remaining independent non-build source/Host Port closure. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.

### 4.27.109 Task 026AU preregistration — source-visible text/encoding/URL utility closure (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-JS-TEXT-ENCODING-URL-UTILITY-CLOSURE-026AU`; registered / not started. Start HEAD `f0ccb1cbe08310657c268aabdb079402d0622ca6`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Trigger:** 026AT closed AnalyzeUrl transport, 026AF Hutool/transliteration, 026AH parser dependencies and 026AJ Context/URI ownership. The remaining source-visible JsExtensions text/encoding/time/URL helpers are not yet reconciled method-by-method with current Badcat Runtime APIs and script-facing callers/docs.
- **Scope:** read-only closure of `strToBytes`, `bytesToStr`, `base64Decode`, `base64DecodeToByteArray`, `base64Encode`, `hexDecodeToByteArray`, `hexDecodeToString`, `hexEncodeToString`, `timeFormatUTC`, `timeFormat`, `encodeURI`, `htmlFormat`, `toNumChapter` and `toURL`. Include overloads, Rhino visibility, input/default/null/error semantics, charset/Base64 flags, URL encoding/resolution, HTML formatting, locale/timezone and chapter-number normalization.
- **Allowed:** audit and overview documentation only; pinned/Badcat source/test/build declarations read-only; temporary evidence `/tmp/task026au-js-text-encoding-url/`.
- **Reuse/exclusions:** reuse 026P signature matrix, 026AF Hutool/transliteration, 026AH Jsoup, 026AJ Context/URI/config and 026AT AnalyzeUrl. Exclude font APIs, toast/logging, Android ID, navigation/browser, file/archive and WebView. No Gradle/dependency resolution/build/test/CI/DEX/R8/APK/device/network, no App compile retry under §24.119, no production changes, no Task 027/Stage-1.
- **Procedure:** only the 026P matrix and named method declarations/caller grep were inspected for pre-registration scoping; substantive helper and behavior analysis begins after this registration commit and a fresh full reread of both required lists.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.

### 4.27.110 Task 026AU result — source-visible text/encoding/time/HTML/URL utilities classified (2026-11-26)

- **Status:** bounded static source/API/helper/caller review complete. Registration start HEAD f0ccb1cbe08310657c268aabdb079402d0622ca6; registration commit / substantive inspection HEAD 86e0f14261d042b724e1ab2a87d5e6fc627ae186; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Surface:** 23 upstream declaration rows / 14 names / 14 @JavascriptInterface / 9 unannotated from the 026P matrix. All remain Rhino source APIs regardless of WebView annotation. Badcat's current java object is App-owned RhinoSafeSourceJavaExtensions, not authentic BaseSource/JsExtensions and not a canonical Runtime implementation.
- **Compatibility gaps:** Hutool Base64 skips non-alphabet bytes; Badcat Java Base64 is stricter and adds size caps. Upstream Android Base64 decoder and Badcat Java decoder are not yet proven equivalent across flags. Hutool HexUtil strips whitespace, left-pads odd-length input and returns null for empty byte input; Badcat rejects whitespace/odd input and returns empty bytes. Badcat tests codify the mismatch. timeFormatUTC/timeFormat expose extra Number/String overloads; timeFormat uses per-call SimpleDateFormat instead of upstream lazy FastDateFormat. encodeURI's form-style URLEncoder semantics match. toNumChapter's pure algorithm matches. toURL's JS property shape is similar but the JVM return class is RhinoLegadoUrl instead of upstream @Keep JsURL. htmlFormat copies upstream processing but its noPrintRegex has one extra escaping layer, so U+2009/U+200C/U+200D are not removed; nullable signatures and missing AppLog diagnostics also differ.
- **Caller evidence:** script-doc-callers.tsv has 32 path/line references across six JS help/default-data files: htmlFormat examples, HTTP TTS encodeURI/timeFormatUTC, cover/dictionary/RSS base64Encode, and shipped cover/dictionary hexDecodeToString. toNumChapter has no direct script/doc caller in the inspected tree but remains a public annotated method; strToBytes/bytesToStr are documented. Font-query internals call byte/base64 helpers but remain excluded for a separate font task.
- **Dependency boundary:** Hutool Base64/HexUtil rely on the 026AF candidate hutool-core 5.8.22; EncoderUtils uses Android SDK Base64; JsURL uses AndroidX Keep; HtmlFormatter crosses AnalyzeUrl/NetworkUtils/AppLog; toNumChapter crosses mixed StringUtils/AppPattern; timeFormat crosses AppConst. Do not move those whole mixed App helpers into Runtime.
- **Evidence:** /tmp/task026au-js-text-encoding-url/RESULT.md SHA-256 b07f9686c34246949ebf0e44a464f89830d58a789bba72f1229011f5ce10207b; declaration matrix e1085c25c4608b9ee1416aa44e46cb5725deb055e4c1f01a33dae019c889d279; script caller matrix a86b19f1eb95727a80f1a5bf12413ff90778d8d5f73a783bdeedbcf8cd5bc5b5; Hutool bytecode notes dff1bdf7caa03c73d92a160792205fc6a244cdf5e5cd0a1d1ff19208d3a4a03e; input manifest 1ef210fedf5db50b6f127fca5ad8aad38bdd274275412d71f75a7eb98db7f21a; all checksums passed.
- **Validation:** tests/source declarations were inspected only; no tests executed. No build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes.
- **Disposition:** Task 026AU complete for static utility classification only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue separate font utility closure (queryTTF/replaceFont) and remaining JS API surface. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.

### 4.27.111 Task 026AV preregistration — source-visible font parser/cache/remapping utility closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-FONT-UTILITY-PARSER-CACHE-CLOSURE-026AV; registered / not started. Start HEAD bf4391cd847f6a68a4ac970a718330622c36409a; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Trigger/scope:** 026AU explicitly excluded the source-visible font methods that consume byte/base64 helpers. This bounded read-only task covers queryBase64TTF, both queryTTF overloads, both replaceFont overloads, QueryTTF parser/model, input dispatch, remote font fetching, cache identity/TTL/eviction/invalidation, diagnostics/errors, glyph mapping/filter and script-facing ABI.
- **Required:** reconcile five 026P declarations; inspect parser/model/helper imports; classify String/base64/ByteArray/URL input and source-bound AnalyzeUrl request context; inspect cache and glyph mapping; inventory source scripts/docs/default data and Kotlin callsites; compare current Badcat font bridge/cache/parser and identify dependency plus SourceHttpPort/SourceFontCachePort/diagnostics ownership.
- **Reuse/exclusions:** reuse 026P, 026AF/026AU byte/base64 and Hutool, and 026AT AnalyzeUrl/HTTP evidence. Exclude unrelated image/Media3/UI, WebView, general file/archive and other JS helpers.
- **Allowed:** audit and overview documentation only; source/test/build declarations read-only; temporary evidence /tmp/task026av-font-utility/.
- **Prohibited:** no Gradle/dependency resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/live font fetch, no App compile retry under §24.119, no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes, no Task 027/Stage-1.
- **Procedure:** preregistration used only the 026P method rows and 026AU's font exclusion; no parser implementation or Badcat font behavior was inspected before registration. Both required lists must be reread fully from the registration HEAD before substantive work.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.\n
### 4.27.112 Task 026AV result — source-visible font parser/cache/remapping classified (2026-11-26)

- **Status:** bounded static source/API/caller/cache/parser review complete. Registration start HEAD bf4391cd847f6a68a4ac970a718330622c36409a; registration / substantive inspection HEAD 2a7d53ac4ada15fbdbded6c50fa9d0e5deb5c869; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **API/callers:** five 026P declarations, all unannotated Android JavascriptInterface but Rhino-visible: queryBase64TTF, queryTTF with/without useCache, replaceFont with/without filter. ruleHelp.md demonstrates base64 and URL font parsing and replaceFont(..., true). No Kotlin production caller was found; this is a source-script API.
- **Parser:** QueryTTF.java in upstream and Badcat App is byte-identical (SHA-256 09be94396c2ac0ad85c8a8619cb7220f56156c8fcc0ea0f6ce3607c536961709). It parses name/head/cmap/loca/maxp/glyf, cmap formats 0/4/6, and builds mutable Unicode/glyph maps. No fontbox dependency. It lacks format 12/CFF/TTC support and robust table-offset/bounds validation; parser itself has no size limit.
- **Upstream cache/input:** String URL fetch uses AnalyzeUrl with same BaseSource and active CoroutineContext; non-URL String uses Android Base64 decoder; ByteArray accepted; actual code has no local File branch despite KDoc. String cache key hashes original input string and is checked before fetch/decode; ByteArray key hashes bytes. Global AppCacheManager LruCache capacity 4, no TTL/font invalidation. queryTTF logs exceptions and rethrows; deprecated queryBase64TTF logs a warning then delegates.
- **Badcat differences:** accepts extra source-file/token input; caps font bytes at 8 MiB; content-hash/sourceId cache of eight entries is checked only after fetch/decode, so cache hits still make network requests; source-scopes mutable parser objects; no explicit invalidation. URL fetch uses the injected sourceGet path with WebUrlResolver/SourceRequestFactory, 15s timeout, retry >=1, redirects and non-2xx rejection, runBlocking(IO) without script CoroutineContext cancellation; only BadcatReadingEngineFactory wires this callback. Upstream uses AnalyzeUrl/full context and returns raw response bytes without 2xx-only filtering. Badcat queryTTF omits upstream exception logging; queryBase64TTF omits deprecation marker/log.
- **replaceFont mismatch:** when an error-font glyph exists but the correct font has no reverse glyph mapping, upstream preserves the original character even with filter=true; Badcat drops it. Missing error-font glyph filtering and blank-codepoint preservation otherwise match the reviewed logic.
- **Owner boundary:** QueryTTF parser/remapping/cache semantics are Runtime behavior; source HTTP and diagnostics are typed App ports; optional local file support uses SourceFilePort. AndroidX Collection LruCache is a dependency candidate already classified in 026AH/026AM. No SourceFontCachePort is currently implemented; Runtime can own the LRU unless host-managed cache policy is explicitly selected.
- **Evidence:** /tmp/task026av-font-utility/RESULT.md SHA-256 4e5289391225743d25ce0e750cb251c8bc92b8e831cbde57f679ad44c0444c95; declaration matrix 57a00445917bb090c115fb703c37d91ebd2bac90221ac0460711e3a007d3596e; script caller matrix 3058525808ff00a8a15c0293611f82098fa9d53905b4fd7be83c2f412e49200c; input manifest 03c9867b16ff6fd3f0366b49f4b681c27b2e46e73dfccd133c3875ee68fdc85a; checksums passed.
- **Validation:** tests and parser source were inspected only; no test/font parse/live request executed. No build/CI/Gradle/dependency resolution/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes.
- **Disposition:** Task 026AV complete for static font classification only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** continue remaining source-visible JS API/Host Port closure; Runtime variant resolution/compile still requires a clean higher-capacity runner. No App compile retry.

### 4.27.113 Task 026AW preregistration — source-visible notification/device/product-action Host Port closure (2026-11-26)

- **Task ID:** `R3-S0-T026-PHASE-A-JS-NOTIFICATION-DEVICE-AND-PRODUCT-ACTION-CLOSURE-026AW`; registered / not started. Start HEAD `763079dd8709b2399376ff83bff3882f886380ca`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Trigger:** 026P/026AM identify remaining source-visible `toast`, `longToast`, `log`, `logType`, `androidId`, `getWebViewUA`, `openUrl`, `showBrowser`, `openVideoPlayer`, `refreshBookInfo`, `refreshBookToc` and `refreshContent` APIs. Prior work covered generic Context/resources (026AJ), AppCompat/lifecycle/browser ownership (026AK), and the full signature matrix (026P), but the named method caller/result/error/lifecycle contracts and current production injection status need one bounded reconciliation.
- **Goal/scope:** read-only exact API/overload/caller and typed Host Port closure for notification/logging, Android device identity, WebView UA, browser/navigation and product refresh/playback callbacks. Separate BookSource script runtime capabilities from App-only RSS/TTS/audio/video/review/UI surfaces.
- **Required:** pinned declarations and real callers; logging channel/gating; toast dispatch/thread/error semantics; Android ID source and null/privacy behavior; UA source/default; openUrl/showBrowser callback lifecycle; product-action payload/order/cancellation; current Badcat implementations and production factory injection; exact Runtime/App/product-only owner classification.
- **Reuse:** 026P signatures; 026AJ AppContext/RuntimeConfig; 026AK AppCompat/lifecycle and media ownership; 026AM consolidated Host Port matrix. Do not repeat general browser, WebView, media or Context inventories.
- **Allowed:** audit and overview docs only; source/test/build declarations read-only; temporary evidence `/tmp/task026aw-js-notification-device-product-action/`.
- **Excluded:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no product UI migration, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists fully from this HEAD before substantive inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; full Legado compatibility **NOT ESTABLISHED**.

### 4.27.114 Task 026AW result — notification/device/browser/product-action JS APIs classified (2026-11-26)

- **Status:** bounded static API/caller/Host Port review complete. Registration start HEAD 763079dd8709b2399376ff83bff3882f886380ca; registration/substantive inspection HEAD abed0872962591880a4c261a86fcc5299c7f8c89; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **API:** 17 declarations across toast, longToast, log, logType, androidId, getWebViewUA, openUrl (2), showBrowser (4), openVideoPlayer (2), refreshBookInfo, refreshBookToc and refreshContent. All are Rhino-visible regardless of JavascriptInterface. The annotation is additionally used for some Android WebView bridge declarations.
- **Callers:** jsHelp documents the full API; ruleHelp demonstrates toast/log; rssRuleHelp demonstrates toast; dictRules uses getWebViewUA; httpTTS default scripts use toast/log in TTS login. No shipped default-data call to androidId, openUrl, openVideoPlayer, showBrowser or refresh events was found beyond help/docs. Context.openUrl UI callers and SourceNavigationBridge are not Rhino JsExtensions callsites.
- **Notifications/logs:** upstream toast/longToast call ensureActive, prefix source tag and stringify null as "null"; the host posts a themed short/long toast on UI, cancels the previous shared toast and catches UI errors. log calls Debug.log with source key/global channel, AppLog.putDebug with recordLog gating and returns the original Any? object. logType delegates to log and returns Unit. Debug and AppLog are separate channels.
- **AppContext:** androidId uses Settings.Secure.ANDROID_ID and returns literal "null" if absent. getWebViewUA returns WebSettings.getDefaultUserAgent(appCtx), used in shipped dictionary request headers.
- **Navigation:** openUrl validates <64 KiB, checks source navigation policy, routes legado/yuedu imports to OnLineImportActivity, otherwise requires a source and opens OpenUrlConfirmActivity with URI/MIME/source key/name/type. showBrowser has four overloads, requires a current AppCompatActivity/source, posts to UI, rechecks Activity/FragmentManager lifecycle and opens BottomWebViewDialog with HTML/preload/config. openVideoPlayer defaults floating mode from VideoPlay.defaultFloatWindow or uses explicit Boolean, then launches foreground VideoPlayService or VideoPlayerActivity with source key/type. These are App host/product actions; selected WebView Option A remains unchanged.
- **Refresh events:** the three methods post distinct Boolean true LiveEventBus tags. BookInfo observes info/TOC, ReadBook observes TOC/content; observers act only when lifecycle is STARTED. Events are global/fire-and-forget with no source/book identity in the payload.
- **Badcat gaps:** current bridge implements injected androidId/toast/UA and pure string-return log/logType only. log has no Debug/AppLog side effects, maps null to empty and returns String instead of original Any?; logType returns String instead of Unit. Main reading factory injects providers but uses Toast.makeText and Settings.Secure.getString(..., Settings.Secure.ANDROID_ID).orEmpty(); upstream uses Settings.System.getString(..., Settings.Secure.ANDROID_ID) ?: "null", so both API namespace and fallback differ. Login/catalog/default gateway runtime roots omit providers and use throwing defaults plus hardcoded Android 12/Chrome 120 UA. No current openUrl/showBrowser/openVideoPlayer/refresh methods.
- **Host contracts:** RuntimeNotificationPort and AppContextPort are absent. HostUiPort/ProductEventPort/VisibleBrowserPort and HostUiAction/ProductRefreshEvent are declarations only; no production implementers/wiring were found. Existing SourceExecutionContext has source identity and Job but not full upstream CoroutineContext/navigation suppression state. Product UI/player/event observers remain App-owned.
- **Evidence:** /tmp/task026aw-js-notification-device-product-action/RESULT.md SHA-256 0d7e4788c6c01e726d02d6a91febf287f9c5e3da854e34d30512eeebfecd5045; declaration matrix 26dfc0c0721a495bec62a8d297cf705b4cc3784b6113d73ffca50983597df393; script caller matrix 38df4ef4dd22c63fc3c53446eb46b14533697c350bb28681dc0fc7d0cb8cc816; input manifest 5d50fc336d29ce8441d2813e168db43176a059db48bb739415f3725265af1736; checksums passed.
- **Validation:** tests inspected only; no tests, UI dispatch, device ID read, WebView UA query, product event, player action, build or CI executed. No App compile retry or production/source/test/Gradle/schema/UI/Reader/workflow changes.
- **Disposition:** Task 026AW complete for static classification only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** complete any remaining source-visible JS API closure, then separately reconcile method-level Host Port contracts into the Phase B addendum. No App compile retry.

### 4.27.115 Task 026AX preregistration — source-visible reading/theme config snapshot API closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JS-READING-THEME-CONFIG-SNAPSHOT-CLOSURE-026AX; registered / not started. Start HEAD b994f556fb0cbb60885440b3d7b0b368bdb5a660; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Trigger:** 026P/026AM identify five remaining JS-visible methods: getReadBookConfig, getReadBookConfigMap, getThemeMode, getThemeConfig and getThemeConfigMap. 026AJ already classified generic AppConfig/ThemeConfig/ReadBookConfig and Context/resource ownership, but exact method-level serialized payload, null/default/mutability behavior and current Badcat bridge wiring remain open.
- **Goal/scope:** read-only source/API/caller closure for the five methods only. Freeze exact JSON String/Map result shape, snapshot/mutability/default semantics and RuntimeConfigPort/ResourcePort owner split.
- **Required:** exact 026P declarations/annotations/generic types; ReadBookConfig durable map/JSON helpers; ThemeConfig durable config map/JSON helpers; themeMode fallback/update; shipped script/docs callers; current Badcat bridge and all production runtime injection roots; focused differential test matrix.
- **Reuse:** 026AJ AppConfig defaults/resource/context boundary; 026AM Host Port matrix; 026P ABI declaration rows. Do not repeat general preference/config inventory or theme UI/resource framework review.
- **Allowed:** audit/overview docs only; source/test/build declarations read-only; temporary evidence /tmp/task026ax-js-reading-theme-config/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network, App compile retry under §24.119, production/source/test/Gradle/shrinker/schema/UI/Reader/workflow change, product settings/theme screen migration, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists fully from this HEAD before substantive inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
### 4.27.116 Task 026AX result — reading/theme configuration JS snapshots classified (2026-11-26)

- **Status:** bounded static API/payload/caller/Host Port review complete. Registration start HEAD b994f556fb0cbb60885440b3d7b0b368bdb5a660; registration/substantive inspection HEAD de3747bee4920bbd144ab3f63b5d137ede4671c7; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Declarations:** five methods: getReadBookConfig String (annotated), getReadBookConfigMap Map<String,Any> (unannotated), getThemeMode String (annotated), getThemeConfig String (annotated), getThemeConfigMap Map<String,Any?> (unannotated). All are Rhino-visible; no overloads.
- **Read config selection:** durConfig selects comicStyleSelect when isComic, otherwise readStyleSelect; getConfig resets when fewer than five configs remain and falls back to configList[0] for invalid index. Even with shareLayout true, these JS methods expose durConfig, not the shared-layout config property.
- **Read config payloads differ:** JSON serializes the 82-property Config object, excludes @Transient derived color caches and omits null template fields by Gson default. Map creates a fresh 82-key projection, omits six nullable tip templates but includes six transient textColorInt/textAccentColorInt cache values (possibly -1), and reuses the reviewIconSvgTemplates list reference. Kotlin Map is read-only by declaration; Rhino mutability is untested.
- **Theme mode:** preference default "0"; AppConfig listener updates cached themeMode, isEInkMode and ResourceThemeGeneration. Values 1/2/3 mean light/dark/e-ink; unknown values are returned unchanged while isNightTheme falls back to system mode. The JS Elvis fallback is redundant for non-null String.
- **Theme config:** each getDurConfig call creates a fresh nine-field snapshot from current day/night preferences and Android resource defaults. E-ink is non-night and uses the day branch. Theme Map retains null backgroundImgPath; Gson JSON omits it. getDurConfig reads active preferences/resources, not the saved theme preset list.
- **Callers:** exact-name search found only declarations, jsHelp documentation and code-completion entries; no shipped default-data script invocation. Badcat bridge has none of the five methods.
- **Badcat Host Port gap:** RuntimeHostPort declares neither RuntimeConfigPort nor ResourcePort. No production config/resource adapter or wiring exists. Main reading, catalog, login, gateway, login-service and URL-evaluator runtime construction roots must all be considered; several can construct default runtimes that do not receive host callbacks.
- **Owner split:** Runtime owns JS API/snapshot orchestration; App owns ReadBookConfig selected state/files/transient caches, AppConfig preference/listener state, ThemeConfig preference resolution and Android resource defaults. Keep Reader/theme UI and full AppConfig/ThemeConfig out of Runtime. RuntimeConfigPort remains a proposal, not an implementation or frozen signature. Other ResourcePort needs elsewhere remain separate.
- **Evidence:** /tmp/task026ax-js-reading-theme-config/RESULT.md SHA-256 1894e118c9ed032b7b4bdc92de44eb256ac92a6764d89ac375cc6168960c402a; declaration matrix 16fd080e6066316feaf21bcf226afb65d89ceca8ef6eab11510ffb154de343a2; payload matrix 765f1d6e726fe50a58d141f7811d2bd39f5712d63283b67384c921fab037ff73; caller/root matrix 63df36c5a183edda41f50e09529a4f116bc5e666a5cf56f49cf5f3b027726370; input manifest a24ba697bae930740f86d152daafc7a4a5984a714814a7b373343a907962ae3c; checksums passed.
- **Validation:** tests inspected only; no tests, serialization/Rhino execution, Android preference/resource access, build or CI. No App compile retry or production/source/test/Gradle/schema/UI/Reader/workflow changes.
- **Disposition:** Task 026AX complete for static classification only. Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** continue remaining source-visible JS API/Host Port closure; reconcile method-level contracts in a separately registered docs-only task. Runtime variant resolution/compile still requires a clean higher-capacity runner; no App compile retry.

### 4.27.117 Task 026AY preregistration — source-visible browser-await and verification callback closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JS-VISIBLE-BROWSER-AND-VERIFICATION-CALLER-CLOSURE-026AY; registered / not started. Start HEAD 742dd6e643d01c4b22cfa20c49dccd180d58ee9b; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger/scope:** 026P identifies startBrowser (2 declarations), startBrowserAwait (3) and getVerificationCode (1) as source-visible browser/verification methods. 026AK/026AW cover showBrowser and product browser ownership; 026AP covers pooled HiddenWebView; 026AS covers WebView SSL/mixed-content. Exact source-script callers, callback correlation, refetch/result, cancellation and lifecycle semantics for these three APIs remain open.
- **Goal:** read-only exact declaration/caller/Host Port closure for visible browser launch, browser-await/refetch and verification-code input. Browser Activity/dialog and UI remain Badcat App responsibilities.
- **Required:** exact overloads/annotations/defaults/return types; source scripts/help/default-data callers; SourceHelp/SourceVerificationHelp and browser/verification activity flow; correlation/source identity/single-flight/timeout/cancel/UI-thread/Activity lifecycle/error/result semantics; current Badcat VisibleBrowserPort/VerificationCodePort/VerificationCoordinator/HostUiAction and production wiring; focused differential test matrix.
- **Reuse:** 026P, 026AB, 026AK, 026AP, 026AS, 026AW, 026AQ/026AR. Do not repeat showBrowser, HiddenWebView, SSL/mixed-content, CookieStore, general HTTP or AppCompat inventories.
- **Allowed:** audit/overview docs only; pinned/Badcat source, test and build declarations read-only; temporary evidence /tmp/task026ay-visible-browser-verification/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/live browser or verification action; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no cookie-clearing decision, security policy expansion, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from this HEAD before substantive source/caller inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
### 4.27.118 Task 026AY result — source-visible browser-await and verification callback closure (2026-11-26)

- **Status:** complete for bounded read-only source/API/caller/Host Port closure. Registration start HEAD 742dd6e643d01c4b22cfa20c49dccd180d58ee9b; registration/execution HEAD f6ef9dd23db3dfdd0f9ab3c7db742a41086152b7; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **API:** six unannotated Rhino-visible declarations: startBrowser (2), startBrowserAwait (3), getVerificationCode (1). startBrowser is launch-only; startBrowserAwait returns StrResponse; getVerificationCode returns String. jsHelp's documented two-argument refetch default is false, but the actual two-argument overload delegates with true.
- **Coordinator:** SourceVerificationHelp serializes verification UI globally, assigns UUID per attempt, keeps one-shot URL/body results, and attaches a close callback. Cancellation/interruption removes the attempt and closes the Activity on main; close waits at most five seconds. The owner wait has no absolute timeout.
- **Single-flight:** only browser + refetch=true + html=null calls coalesce. Key is source type/source key/scheme/host/port, excluding path/query. Followers wait up to five minutes and then refetch their own URL; abandoned owners allow retry/election. Supplied HTML, image-code and capture-only paths do not coalesce.
- **Results:** refetch mode reuses supplied initial html or performs a source/context-aware AnalyzeUrl fetch; capture-only mode returns documentElement.outerHTML and current WebView URL. Image-code OK returns entered text; cancel/empty becomes NoStackTraceException.
- **Badcat:** BrowserVerificationRequest/Result, VerificationCodeRequest and VisibleBrowserPort/VerificationCodePort declarations exist but have no production implementers or injection. No VerificationCoordinator or Rhino bridge methods exist. ShowBrowserDialog is the separate 026AW showBrowser surface. Current DTO timeout/validation/default/result shape differs from upstream; SourceExecutionContext has Job and navigation enum but not full CoroutineContext/SuppressSourceNavigation and requires nonblank sourceName.
- **Scripts/tests:** no shipped default script invocation found. ruleHelp's getVerificationCode() is a Login UI callback, not java.getVerificationCode. Six upstream unit tests and one blocked-navigation instrumentation test were inspected only, not executed.
- **Evidence:** /tmp/task026ay-visible-browser-verification/RESULT.md SHA-256 e91dd214e1e940ce082508b5b3a6a2d614aa3e1d03e559e64881aca9a82c2ab9; declaration matrix 88065dc6c9f083bd9f4e929f022dfcb193e28f4753379a7431c4f68d22feeb69; caller matrix d7fbd4c14e753a76f38bff4a648abeb77a4a626f661de57511d1d6a3e1fcd48f; callback/lifecycle matrix 5bc7605f4f30f8bba8b2b2bb3bb813bfd966f3d35ebc800a32309084558d48b0; port gap matrix 254aef4bfd4ec618483e919bde535e6d69efd0ac9fc39cc6dd6cfd61388c68a3; test matrix 9c8caeaa2c649c1a84b42f2ccdc61a6a06776a2f3f0d45a98f234fa9efafda71; input manifest ce498aaabe58bd5f7e630a61b6ab85cc2c9ed763ba295edb65fa9f962a1490c4; checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/live browser/verification/network action; no App compile retry; no production source/test/Gradle/schema/UI/Reader/workflow changes. Browser and image-code UI remain App-owned. Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** continue remaining source-visible JS/Host Port closure and separately reconcile method-level contracts; wait for a clean higher-capacity runner for Runtime variant resolution/compile.

### 4.27.119 Task 026AZ preregistration — direct JsExtensions HTTP API and caller closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JS-DIRECT-HTTP-API-AND-CALLER-CLOSURE-026AZ; registered / not started. Start HEAD c8f9c1131e58540f18a9b7fe794c107c65cf95c6; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Scope:** read-only direct JsExtensions HTTP methods: ajax (2 declarations), ajaxAll (2), ajaxTestAll (2), connect (3), get (2), head (2), post (2). This is distinct from AnalyzeUrl URL-option handling and HiddenWebView.
- **Required:** exact overload/default/nullability/JVM surface; implementation and source-script/help/test callers; source URL/header/login-header/cookie semantics; redirects/timeouts/body/status/transport errors; rate limiter skip semantics; parallelism/order/cancellation; ajaxTestAll callTime codes; Jsoup Connection.Response behavior for get/head/post; current Badcat bridge, DTO, SourceHttpPort and production injection; focused differential test matrix.
- **Reuse:** 026P, §24.41, 026AH, 026AT, 026AQ/026AR, 026AI and 026AJ. Do not repeat their dependency, AnalyzeUrl, cookie identity, batch-input or dispatcher inventories.
- **Allowed:** audit/overview docs only; pinned/Badcat source, tests and build declarations read-only; temporary evidence /tmp/task026az-direct-http-api/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/live HTTP request; no App compile retry under §24.119; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no TLS policy expansion, cookie-clearing decision, UrlOption.type path-policy change, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from this HEAD before substantive source/caller inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.120 Task 026AZ result — direct JsExtensions HTTP API and caller closure (2026-11-26)

- **Status:** complete for bounded read-only source/API/caller/Host Port closure. Registration start HEAD c8f9c1131e58540f18a9b7fe794c107c65cf95c6; registration/execution HEAD ed31e0b4c08d5990a652c8ce287857aa1d1978a6; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **API:** 15 unannotated Rhino-visible declarations: ajax (2), ajaxAll (2), ajaxTestAll (2), connect (3), get (2), head (2), post (2). ajax/connect/batch methods use AnalyzeUrl; get/head/post use Jsoup directly. ajax/connect actual timeout type is Long? despite jsHelp documenting Int?.
- **ajax:** current bridge has no callTimeout overload, partial URL-option handling only, a 15s default/30s cap, 2xx-only acceptance and 8 MiB body cap; upstream returns body for non-2xx by default, logs errors and rethrows cancellation after ensureActive.
- **Batch:** upstream uses AppConfig.threadCount (default 32), active CoroutineContext, mapAsync and ordered results; Badcat uses fixed max concurrency 4 and sourceGet/GET callbacks without per-URL AnalyzeUrl options. ajaxTestAll's production adapter loses the original exception cause before the bridge maps -1..-7.
- **connect:** upstream uses AnalyzeUrl URL-option method/body and optional header JSON; Badcat always sends GET. The shipped bookSources.json login example uses connect with URL-option POST/body.
- **get/head/post:** upstream Jsoup returns Connection.Response, no redirects, 30s default, explicit headers and CookieJar marker; Badcat returns RhinoSourceHttpResponse, resolves relative URLs, merges source/login headers, retries GET/HEAD and returns non-2xx status values rather than Jsoup's default error exception behavior. Badcat POST content type is inferred by its request encoder.
- **Security:** upstream AnalyzeUrl inherits global unsafe TLS from 026AT; Jsoup get/head/post use SSLHelper's trust-all certificate socket factory. Badcat ordinary SourceRequestClient remains strict TLS as explicitly chosen; do not broaden TLS.
- **Callers:** source template uses ajax; coverRule uses ajaxAll; httpTTS uses ajaxTestAll; bookSources uses connect URL-option POST; help docs cover get/head/post. No Kotlin production helper caller found. Existing Badcat tests were inspected only, not run.
- **Host boundary:** no SourceHttpPort named interface exists; SourceRequestClient with SourceHttpRequest/SourceHttpResponse is the actual transport abstraction. Main factory wires direct HTTP callbacks; alternate runtime roots have partial/default callback wiring. Method-specific response adapters and request semantics remain non-equivalent.
- **Evidence:** RESULT.md SHA-256 5bc577eab1b47f230d308187f30c7fa52f73b6239c17a5628bb071c669894a58; declaration matrix a437d345f08a2ca42453510a9fa6e822bfae77ba67be75162bbca87ea07770e7; request/response matrix 99a7840d386c1c5038d72a4ca6fa5730517cd94ab105fd4f2a0cffeaa17da59b; caller matrix a8c6a8623a9fbe77befb11715bdc7ea96b137dfcd6efed4558e047bd03f2be88; port gap matrix e913658dd7f17cdbfbb32ceac42d3dd3d8d3bc4cd0ed5a21bf60ce539ba67448; test matrix d4bbb725eaedef65f08266dd0ed639dd7c19a4ea1a041db7de5efc90d6a71d21; input manifest 21a4575ed1eece2be87e77b7cb154fde4e2eb4213b2068f7d2e7ff7bce9b38da; checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/live HTTP/network action; no App compile retry; no production source/test/Gradle/schema/UI/Reader/workflow changes. Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** continue remaining independent source-visible JS/Host Port closure; Runtime variant resolution/compile awaits a clean higher-capacity runner.

### 4.27.121 Task 026BA preregistration — source-visible randomUUID caller closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JS-RANDOM-UUID-API-CALLER-CLOSURE-026BA; registered / not started. Start HEAD bdd0a6b33e07bf40c644171942a98443bdaa1b19; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger/scope:** 026P's 77-name JsExtensions matrix has one remaining caller-scan-pending entry: randomUUID (one declaration, @JavascriptInterface, Runtime core). Other method groups have bounded audit records through 026AZ.
- **Goal:** exact read-only declaration/annotation/return/implementation/caller/test comparison for randomUUID only, and update the 026P caller-scan disposition.
- **Required:** pinned declaration and UUID semantics; source assets/help/completion/test caller scan; current Rhino bridge method and production roots; ABI/behavior test coverage; pure Runtime-core vs Host Port disposition.
- **Reuse:** 026P, 026AU, 026AW and completed 026AX/AY/AZ. Do not repeat other 76 API investigations or generic Java UUID internals.
- **Allowed:** audit/overview docs and the 026P signature matrix solely for the randomUUID row update; source/assets/tests/build declarations read-only; temporary evidence /tmp/task026ba-random-uuid/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network, App compile retry, production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes, new Host Port, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from this HEAD before substantive source/caller inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 in_progress / not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.122 Task 026BA result — randomUUID source API and caller closure (2026-11-26)

- **Status:** complete for bounded static declaration/caller/bridge closure. Registration start HEAD bdd0a6b33e07bf40c644171942a98443bdaa1b19; registration/substantive inspection HEAD 87756d63f9898cb716814858a7d94f34ae879ce7; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **API:** upstream randomUUID(): String is annotated @JavascriptInterface and calls UUID.randomUUID().toString(). Badcat RhinoSafeSourceJavaExtensions has the same zero-argument String implementation. The annotation difference is WebView metadata and does not affect Rhino visibility.
- **Caller:** defaultData/httpTTS.json uses java.randomUUID() for Aliyun NLS SignatureNonce; jsHelp documents it; completion metadata lists it. No other shipped script caller or direct Kotlin caller was found.
- **Tests:** existing Badcat Rhino runtime test checks only length 36; no dedicated upstream or ABI reflection test found. Inspected only, not run.
- **Owner:** pure Runtime core; no Host Port. The 026P matrix randomUUID row was updated from caller-scan-pending to closed. The matrix was added to allowed tracked outputs solely for that one documentation-row update.
- **Evidence:** RESULT.md SHA-256 cfc783587333a242a7544fa3cfb186d0e29ca977a236dd624eccf595203acb8d; declaration/caller matrix bdf3c2bee8d3fc1eec17b5f7304974c54c1396d3cc9a4f476e0bc4ae1cb4474c; caller scan bd586cb1cdc1ba73495d9ae57823575274c5e7dcabe23011baa670d781643286; test matrix 839710958503c9a6887caa516330705fe82128a52720627a9f1b014a0d1a999d; input manifest ed90488f614e6636fef302a2c7dfd94596854be9b1686be90f909c912adaa82c; checksums passed. Matrix SHA changed from 2d1ff13fb9c3db5ebe474a731818993ca1102ac86743bb2cafb4aa2b967f748d to ecbc4a13ebc8ba1a9bcfafd85b96e66f9712a40ebe48b4292a554bd69e859634.
- **Boundary:** no tests/build/Gradle/dependency/CI/DEX/R8/APK/device/network action; no production code changes. Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.123 Task 026BB preregistration — JavaImporter JCE and byte-array API closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JAVAIMPORTER-JCE-AND-BYTE-API-CLOSURE-026BB; registered / not started. Start HEAD a67c25fed5f1ec45a9f67418f8fbd87dcdd19ef7; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger/scope:** §§24.24–24.28 record external JavaImporter/Packages use of HmacSHA1, AES/DES/DESede, SecretKeyFactory, MessageDigest, Android/Java Base64 and byte-array operations; pinned AndroidJsTest provides HMAC/Base64 proof. Badcat's current shim only covers a narrow AES/CBC path.
- **Goal:** read-only exact class/member/constructor/overload/return/byte[] contract for the JCE/digest/Base64 subset, with upstream ClassShutter and Badcat Packages shim comparison.
- **Required:** JavaImporter syntax/call shapes; Cipher/Mac/SecretKeyFactory/MessageDigest/key specs/Base64/Arrays/String/URLEncoder/DatatypeConverter surface; exact corpus callers and algorithms; AndroidJsTest and Rhino visibility/conversion; current shim and byte-array wrapper; allowed/denied algorithms, resource bounds and differential test matrix.
- **Reuse:** §§24.24–24.28, 026AF, 026W, 026AB and 026BA. Do not repeat general corpus scan, Hutool APIs, Java IO/ZIP/URL/OkHttp or arbitrary reflection policy.
- **Allowed:** audit/overview docs only; pinned source/tests and recorded corpus snapshots read-only; temporary evidence /tmp/task026bb-jce-packages/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no unrestricted JavaImporter bridge or new crypto policy; no BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from this HEAD before substantive source/caller inspection.
- **Disposition:** JavaImporter/Packages parity remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.124 Task 026BB result — JavaImporter JCE, digest and byte-array API closure (2026-11-26)

- **Status:** complete for bounded static JCE/digest/Base64/byte-array closure. Registration start HEAD a67c25fed5f1ec45a9f67418f8fbd87dcdd19ef7; registration/execution HEAD 75f5507613a9070216b2001eed1d4baa96cdd1bb; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Upstream boundary:** Badcat's RhinoClassShutter, RhinoWrapFactory and CatchableNativeJavaObject are byte-identical to pinned upstream. ClassShutter does not block JCE, MessageDigest, Android/Java Base64, URLEncoder or String; it blocks sensitive file/reflection APIs and cn.hutool.core.io.
- **Demand:** pinned AndroidJsTest exercises JavaImporter class arguments, HmacSHA1 Mac, SecretKeySpec, String.getBytes("UTF-8"), Android Base64.NO_WRAP and URLEncoder; DatatypeConverter is imported only. External sources require AES/DES/DESede, DESKeySpec/SecretKeyFactory, MessageDigest MD5, Java/Android Base64, Arrays copy methods and String byte constructors.
- **Badcat gap:** the shim only exposes AES/CBC/PKCS5Padding, AES SecretKeySpec/IvParameterSpec, limited Java Base64/Arrays and Jsoup.parse. JavaImporter class arguments and instance importClass are not compatible. Mac, SecretKeyFactory, DESKeySpec, MessageDigest, Android Base64, URLEncoder and Java String byte constructors are absent.
- **Byte arrays:** current Cipher.doFinal returns a UTF-8 toString wrapper, not byte[]; Java Base64 encoder converts arbitrary bytes through UTF-8 and can corrupt them; Arrays.copyOfRange rejects Java's zero-padding case; String.getBytes ignores charset. Current input/output cap is 2 MiB.
- **Security/owner:** no Host Port is needed; use typed Runtime JCE facades only. DES/DESede/MD5/HmacSHA1 are source-demanded legacy algorithms, not blanket security approval. Do not expose generic reflection. IoUtil remains denied by upstream ClassShutter; ArrayUtil is separate scope.
- **Tests:** current Badcat tests cover only AES and rejection boundaries; no JCE parity tests. Inspected only, not run.
- **Evidence:** RESULT.md SHA-256 28bae0a6c7474001ed035e992d486898e28f51a608b0d0f6ce03a234aecb3a17; class API matrix ac4630d5e3c7c9201af8286a7dd424b42366af15a76010b4eb4767685f7ee64d; import-shape matrix 1a95704542bf8a87021d30a5792c300814bc34a2d27a37073c273bbc0f350475; byte-array matrix e255e8d45f0ab7328e870c46b1240688fa054e9f779274632eeeeb71717ca1f8; test matrix 7e52b507c6dccc9c72a7ee1a98b10a4447a6a6dbcc18bd84b4d9224364d10e59; input manifest 074276a7633ea93c0de341aea7e41c27b1f68d53360a65278d6dc34333ff7ac5; checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/network action; no production changes. JavaImporter/Packages overall remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** bounded Java IO/ZIP stream API closure, then source network Java classes through the strict host transport boundary.

### 4.27.125 Task 026BC preregistration — JavaImporter memory stream and DEFLATE API closure (2026-11-26)

- **Task ID:** R3-S0-T026-PHASE-A-JAVAIMPORTER-MEMORY-STREAM-DEFLATE-API-CLOSURE-026BC; registered / not started. Start HEAD feb3c326bc02c2f938bfcc2a983bf6004df3107d; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger/scope:** §§24.24–24.28 contain real source callers for ByteArrayInputStream, ByteArrayOutputStream, InflaterInputStream, raw Inflater and InputStream/BufferedReader APIs. 026AL archive JS helpers do not replace direct Java stream APIs.
- **Goal:** read-only exact API/caller/byte-array/lifecycle closure for the observed in-memory stream and DEFLATE classes only; preserve file-system denial and define decompression bounds.
- **Required:** exact package imports, constructors, methods/overloads/return values, ClassShutter and WrapFactory behavior, current Badcat Packages shim, raw-vs-zlib distinction, close semantics, memory/CPU/cancellation bounds and differential test matrix.
- **Reuse:** §§24.24–24.28, 026AL, 026BB and 026W. Do not repeat general JavaImporter, JCE, archive helper or broad corpus audits.
- **Allowed:** audit/overview docs only; pinned source/tests and recorded corpus snapshots read-only; temporary evidence /tmp/task026bc-java-streams/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network, App compile retry, production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes, file-system APIs, URL/URLConnection/OkHttp/Jsoup Connection, ZipInputStream/GZIP or arbitrary reflection, BookSource/BaseSource migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from this HEAD before substantive source/caller inspection.
- **Disposition:** JavaImporter/Packages parity remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.

### 4.27.126 Task 026BC result — JavaImporter in-memory stream and DEFLATE API closure (2026-11-27)

- **Status:** complete for bounded read-only class/API/caller/visibility closure. Registration start HEAD feb3c326bc02c2f938bfcc2a983bf6004df3107d; registration/execution HEAD c0ac2d259587a9523c52d1b585840ef023160b12; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Required lists:** Master Workflow (365 lines) and Runtime Overview (2,274 lines) were fully reread from registration HEAD c0ac2d259587a9523c52d1b585840ef023160b12 before substantive inspection.
- **Corpus:** MyLegadoSource uses ByteArrayInputStream + InflaterInputStream + ByteArrayOutputStream; jing332/file uses InflaterInputStream; qucomic uses Inflater(true) raw DEFLATE with setInput/inflate/finished/end; h11128 and mumuceo use InputStream/ByteArrayOutputStream read-write loops; MajoSissi wraps a returned network InputStream in InputStreamReader/BufferedReader and calls readLine/close. Exact immutable source/blob identities and line references are in audit §24.213 and the earlier corpus sections.
- **API:** source-observed constructors/methods are ByteArrayInputStream(byte[]), ByteArrayOutputStream()/(int), write(int)/byte-array write, toByteArray(): byte[], toString(), InflaterInputStream(InputStream), Inflater(true), setInput/inflate/finished/end, InputStreamReader(InputStream), BufferedReader(Reader), readLine and close. Additional SDK 36 overloads are inventoried but not treated as mandatory without caller evidence.
- **Mode distinction:** default InflaterInputStream is zlib-wrapped; Inflater(true) is raw DEFLATE. They require separate fixtures. Preserve inflate's integer bytes-written return and byte[] identity.
- **Rhino:** pinned ClassShutter does not deny the in-memory stream/Inflater classes, but explicitly denies filesystem and object-serialization classes. WrapFactory uses CatchableNativeJavaArray for Java arrays and CatchableNativeJavaObject for stream objects. Badcat replaces Packages with a JS object lacking java.io/java.util.zip; existing tests assert java.io is undefined and cover only AES, not stream construction.
- **Ownership:** pure in-memory streams/DEFLATE/readers are Runtime/JDK behavior with no Host Port. The MajoSissi sample's network stream acquisition is a separate strict Host HTTP responsibility; this task does not authorize URL/URLConnection/OkHttp. FileInputStream/FileOutputStream and filesystem classes remain denied.
- **Safety:** upstream direct stream APIs do not provide the needed decompression/output/time/cancellation budget. A future typed bridge must preserve Java byte[] semantics while applying reviewed per-invocation limits, ratio/time bounds, cancellation and deterministic close behavior. Do not silently reuse AES/download/archive caps.
- **Evidence:** /tmp/task026bc-java-streams/RESULT.md SHA-256 386b71b3ef479fb14d91d5bc5747218965d59a7592a3423d4d6bc4877e1500fd; declaration matrix f87261942df584998e61a14b86c8363ce9c26746f81dc0efc579b7834a059972; visibility matrix 245d43bc9235c5a2212feb933b5ee8dd90e6d4cacebfe6ea950f96c75e915812; test matrix 1493def66b5187c6921c598b8226c57b87cf7e4e4533f0afb50ad7fcf23b27d6; input manifest 23267c9a5b54d74ace62283eb110f07ad16877330ec178053c10bcd9cf924fd9; all checksums passed.
- **Boundary:** no tests/build/Gradle/dependency/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/schema/UI/Reader/workflow changes.
- **Disposition:** Task 026BC complete for this static slice only. JavaImporter/Packages parity remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** register a separate source-network Java API/strict transport boundary closure for URL/URLConnection/HttpURLConnection, OkHttp and Jsoup Connection; do not broaden TLS or expose generic Java packages.

### 4.27.127 Task 026BD preregistration — source Java network class and strict transport closure (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-JAVA-NETWORK-CLASS-AND-STRICT-TRANSPORT-CLOSURE-026BD; registered / not started. Start HEAD a55e33b3805867c68d04a4bdced86c9ebc67a0e2; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Scope:** read-only source-observed Java network APIs: URL/URLConnection/HttpURLConnection, OkHttpClient/Request/RequestBody/MediaType/Call/Response, and Jsoup Connection. Exact FQCN/import syntax, constructors, methods, overloads, return/body/stream lifecycle, errors, timeouts, redirects, headers, request bodies and cancellation.
- **Reuse:** 026AT AnalyzeUrl UrlOption and source HTTP; 026AZ direct JsExtensions ajax/connect/get/head/post; 026AQ/026AR cookie identity; 026AH/026AD dependency and request caller matrix; 026BC stream/reader/byte[] lifecycle; §§24.24–24.28 immutable public source corpus. Do not repeat those inventories.
- **Security:** ordinary source HTTP remains strict TLS and disallows HTTPS downgrade. Trust-all TLS/SSL redirect remains limited to dedicated SharedJsScope fetch. No raw sockets, unrestricted URLConnection/OkHttp, generic Packages reflection or ClassShutter widening.
- **Allowed:** audit and overview docs only; pinned/Badcat source, tests and build declarations read-only; temporary evidence /tmp/task026bd-java-network/.
- **Required:** exact class/caller matrix; transport method semantics; typed adapter and SourceHttpRequest/Response mapping; strict Host policy; Badcat wiring gaps; differential tests.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/live HTTP; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no TLS/cookie policy change, no broad migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists fully from that HEAD before substantive source/caller inspection.
- **Disposition:** JavaImporter/Packages parity remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.128 Task 026BD result — source Java network classes and strict transport closure (2026-11-27)

- **Status:** complete for bounded read-only corpus/class/API/transport closure. Registration start HEAD a55e33b3805867c68d04a4bdced86c9ebc67a0e2; registration/execution HEAD 9a238364a7acc1e94a6e51538cf7ede795dcdbd3; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Required lists:** Master Workflow (365 lines) and Runtime Overview (2,301 lines) were fully reread from registration HEAD 9a238364a7acc1e94a6e51538cf7ede795dcdbd3 before substantive inspection.
- **Corpus:** public sources use URL/URLConnection GET and POST, timeouts, headers, streams, response code and disconnect; OkHttpClient/Request.Builder/RequestBody/MediaType/Call/Response; Jsoup Connection HEAD/PUT/headers/requestBody/timeout/ignoreContentType/followRedirects/execute/body; HttpUrl.parse/topPrivateDomain. Distinct syntax includes constructor class arguments, importPackage, JavaImporter instance importClass, global importClass and direct Packages references.
- **Badcat:** current Packages shim has no java.net or okhttp3; org.jsoup only exposes parse, not connect/Connection. JavaImporter only copies package-object properties and does not implement instance importClass/native class argument semantics. Current RhinoSourceHttpResponse is a bounded DTO, not OkHttp/Jsoup Response.
- **Transport gap:** current SourceRequestClient/SourceHttpRequest/SourceHttpResponse is the only general transport seam; it has bounded string/byte DTOs, no raw URLConnection, OkHttp Call/Response, Jsoup Connection or live stream. SourceRequestClient applies strict HTTP(S), body/header limits, source cookie injection, timeout/retry/cancellation and no HTTPS downgrade.
- **Security:** raw URLConnection, OkHttpClient.Builder and Jsoup Connection expose protocol, proxy, cookies, redirect and SSL controls that could bypass SourceRequestClient. Ordinary source HTTP remains strict TLS; trust-all/HTTPS downgrade remains only on the dedicated SharedJsScope fetch client. WebView Option A is unrelated.
- **Disposition:** use narrow Java-style facades over SourceRequestClient if implementing compatibility; do not expose raw network clients, filesystem body factories, sockets or unrestricted Packages. Exact RequestBody overload and some response/error-stream branches remain unresolved. No tests/build/network actions or production changes. Phase A remains open; JavaImporter/Packages parity NO-GO; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Evidence:** /tmp/task026bd-java-network/RESULT.md SHA-256 ac2593628052a74f877d5fe424c4bbf45ef7405e6308c918128d5ac92483df8a; declaration matrix 8a475eedbb91a800d3024d8e908629fb6c15b6f8cc8708456e83d6475722b798; transport matrix eb58173d4c9973f4aa3345c2992e9744da2ac5ec8348114b90fdc74185a446f3; host-gap matrix 51ae8626682e26087a28cb00d4963e10593fe5273668ee98d2d48c0a93eeab1d; test matrix a2d7171029c238bcf93fed982c32aeeb8b7e9915e88516f83edf991886ee36ee; input manifest 817a7eb07b27851266d890ea8e53b9d50f3031845403ae6adddb3055d52bd9f1; all checksums passed.
- **Boundary:** no tests/build/Gradle/dependency/CI/DEX/R8/APK/device/network/live HTTP/source execution; no App compile retry; no production/source/test/Gradle/schema/UI/Reader/workflow changes.
- **Next:** register a separate docs-only Java facade signature consolidation after reconciling 026BB/026BC/026BD; do not widen TLS or expose native network APIs.

### 4.27.129 Task 026BE preregistration — consolidated JavaImporter source API contract and safe facade architecture (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-JAVAIMPORTER-CONSOLIDATED-SOURCE-API-CONTRACT-026BE; registered / not started. Start HEAD 23797617f9435619515af96ff7e37aace220629e; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Scope:** read-only consolidation of 026BB JCE/crypto, 026BC byte streams/DEFLATE/readers and 026BD URL/URLConnection/OkHttp/Jsoup into one source-observed JavaImporter/Packages API contract.
- **Required:** exact source-observed class/constructor/method/overload/return/error matrix; distinguish JavaImporter constructor class args, importPackage, instance importClass, global importClass and direct Packages; package allow/deny; Runtime/JDK vs Host network/filesystem/UI ownership; typed safe facade; current Badcat shim/gap/wiring; differential test matrix and unresolved evidence.
- **Reuse:** 026BB, 026BC, 026BD, AndroidJsTest, RhinoClassShutter/RhinoWrapFactory, 026AZ, 026AT, 026AQ/026AR and 026AD. Do not repeat source corpus, javap, request DTO, cookie or TLS inventories.
- **Security:** no generic Packages/reflection/classloader, filesystem classes, raw sockets/URLConnection/OkHttp/Jsoup clients, SSL/global TLS mutators, proxy/DNS/interceptor/cookie overrides or file-backed RequestBody. Ordinary source HTTP stays strict TLS/no downgrade; SharedJsScope-only trust-all remains unchanged.
- **Allowed:** audit and overview docs only; previous source/test/SDK/JAR/corpus evidence read-only; temporary evidence /tmp/task026be-javaimporter-contract/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/schema/UI/Reader/workflow changes; no implementation, broad migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists fully from that HEAD before substantive consolidation.
- **Disposition:** JavaImporter/Packages parity remains NO-GO; Phase A remains open; broad migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.130 Task 026BE result — consolidated JavaImporter / Packages source API contract (2026-11-27)

- **Status:** complete for bounded documentation-only consolidation. Registration start HEAD 23797617f9435619515af96ff7e37aace220629e; registration/execution HEAD aac1a040f7ac4e843541d536f250c73641a0f059; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Required lists:** Master Workflow (365 lines) and Runtime Overview (2,326 lines) were fully reread from registration HEAD aac1a040f7ac4e843541d536f250c73641a0f059 before substantive consolidation.
- **Deliverables:** /tmp/task026be-javaimporter-contract/RESULT.md, Java API matrix, import-form matrix, package allow/deny policy, Runtime root matrix, method-gap matrix, safe facade contract, differential test matrix, input manifest and checksums. All current checksums pass; 026BB/026BC/026BD prior manifests were reverified.
- **Five import forms remain distinct:** JavaImporter constructor class args; JavaImporter.importPackage(package); JavaImporter instance importClass(class); global importClass(class); direct Packages lookup. with(importer) name lookup is also required. Current shim only supports copying properties from plain JS package objects; constructor class tokens and instance importClass are absent, and global importClass with facade objects is unproved.
- **Consolidated APIs:** source-observed JCE/digest/Base64/Arrays/String byte conversion; in-memory byte streams/readers; zlib InflaterInputStream and raw Inflater(true); URL/URLConnection/HttpURLConnection; OkHttp client/request/body/call/response; HttpUrl parser; Jsoup.parse/connect/Connection. Exact source methods and unresolved overloads are in the matrices.
- **Current gaps:** AES-only JCE, non-binary-safe Base64 encoding, incomplete Arrays/String byte APIs, no java.io/java.util.zip/java.net/okhttp3 packages, Jsoup.parse-only, no JavaImporter class-argument or instance importClass semantics. Current RhinoSourceHttpResponse remains a buffered DTO rather than OkHttp/Jsoup Response.
- **Safe facade contract:** explicit immutable package/class registry; no generic reflection/classloader/native Packages tree. Runtime owns pure JCE, byte arrays, memory streams/readers, DEFLATE, URLEncoder and parser-only HttpUrl. App Host owns filesystem/SAF/Context/resources/WebView/browser/UI/lifecycle. Network facades must remain backed by the source-scoped transport policy owner.
- **Important transport gap:** current SourceRequestClient request DTO is String-body-only, single-value-header and single-timeout. It cannot yet preserve binary output-stream requests, multi-value headers or separate connect/read timeout. A typed extension is required before implementation; raw OkHttp/URLConnection/Jsoup clients are not an acceptable bypass.
- **Security:** ordinary source HTTP stays strict TLS/no HTTPS downgrade. SharedJsScope-only trust-all remains isolated. Deny filesystem classes, sockets, reflection/classloaders, SSL/global TLS mutators, raw OkHttp/Jsoup transport controls and file-backed RequestBody factories. WebView Option A is separate.
- **Evidence:** RESULT.md SHA-256 720a97c76bfdd720fcde0422fb75219b82e52edeaf98d31589ed2bf9736c06f5; Java API matrix 08830a4ad1120dcbe32463c0fddc059b428079044c963aa7e13bb6f32441e450; import-form matrix 8d767944799379cd7a2bca124b2443df8df4c6279563a7795b3e09a25959110f; package policy 8057f69740291c2c577ecc9bafcb04c14fa95d574990552dc0d6f079cea0e784; Runtime root matrix f60009523aeea81a399af6e2b15faac1adebdefb7dd0628f258e66fb4eb2c70e; method-gap matrix 1960d6908caa9371f0ae595ad3e57c7822a1bc57d20b2d4de6eaa28cee0e4082; facade contract c625ea435b86bdd1eb0742b13d794a2e3dda6d44abc62ef478aed410cd81fa9c; differential test matrix 250f5c478f8f24665b70031c6996a4303c8a6b5992232c8bbb6fc121fd021a15; input manifest 321dcf4ff756f242a9cce22e9a12795dec1c19b7c632e0dba315150956717264; all checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/schema/UI/Reader/workflow changes. This is not compatibility proof.
- **Disposition:** Phase A remains open; JavaImporter/Packages parity NO-GO; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** separately register any path-exact implementation design only after remaining Phase A gates are reviewed. Do not expose raw network clients or weaken strict source TLS.

### 4.27.131 Task 026BF preregistration — remaining Java utility and Hutool core-util caller closure (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-JAVAIMPORTER-REMAINING-UTILITY-API-CLOSURE-026BF; registered / not started. Start HEAD c6fe7d316a015a7952d49f6a58b431fc8da73d3a; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Scope:** read-only exact source caller/API closure for the remaining corpus-observed StringBuilder/Integer, System.currentTimeMillis, Collections.reverse, Thread.sleep and Hutool core.util ArrayUtil/RandomUtil methods.
- **Required:** exact immutable source/blob/line evidence; constructors/methods/overloads/returns; ClassShutter vs classpath/dependency distinction; current Packages shim gap; pure Runtime vs bounded Host scheduling vs Hutool dependency ownership; mutation/blocking/cancellation/resource semantics; focused differential fixtures.
- **Reuse:** §§24.24–24.28; 026AF Hutool dependency/caller audit; 026BB ClassShutter and JavaImporter evidence; 026BE consolidated contract. Do not repeat corpus scans, javap families already closed, JCE, stream, network or general Hutool crypto analysis. Keep cn.hutool.core.io denied.
- **Allowed:** audit and overview docs only; source/corpus reports/dependency evidence read-only; temporary evidence /tmp/task026bf-java-utility-closure/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/shrinker/schema/UI/Reader/workflow changes; no generic Java/Thread/Hutool package exposure; no implementation, broad migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists completely from that HEAD before substantive inspection.
- **Disposition:** JavaImporter/Packages parity remains NO-GO; Phase A open; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.132 Task 026BF result — remaining Java utility and Hutool core-util callers classified (2026-11-27)

- **Status:** complete for bounded read-only caller/API/ClassShutter/dependency-candidate closure. Registration start HEAD c6fe7d316a015a7952d49f6a58b431fc8da73d3a; registration/execution HEAD caddcb4d1fc9299f39554d1116cd452f6f4e76e0; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Required lists:** Master Workflow (365 lines) and Runtime Overview (2,353 lines) were fully reread from registration HEAD caddcb4d1fc9299f39554d1116cd452f6f4e76e0 before substantive inspection.
- **Remaining source evidence:** published Java rule docs use StringBuilder constructor/append/toString and Integer.toHexString(int); a public URL.openConnection sample uses System.currentTimeMillis(); a public Jsoup/stream source uses Collections.reverse and Thread.sleep; two more public sources use Thread.sleep; jing332 source uses Hutool ArrayUtil.resize; yolo52 references Hutool RandomUtil. Exact blob identities and known/unresolved call detail are in source-evidence-matrix.tsv.
- **JDK signatures:** StringBuilder has multiple constructors/append overloads; only no-arg/append/toString are source-observed, but exact append argument type is not retained. Integer.toHexString(int) returns String. System.currentTimeMillis() returns long; pinned ProtectedNativeJavaClass blocks System load/loadLibrary/exit. Collections.reverse(List<?>) mutates the list and returns void, but corpus receiver type is unknown. Thread.sleep(long) and sleep(long,int) exist and throw InterruptedException; corpus overload/arguments are not retained, with repeated 1–10 second waits and some waits spanning minutes.
- **Hutool:** cached Hutool Core 5.8.22 ArrayUtil has resize(Object,int), generic resize(T[],int) and resize(T[],int,Class) overloads. Exact caller argument type/selected overload is unresolved. RandomUtil class exposes many methods but source scan only retained the class reference, not the member name or purpose. Cached JAR presence is not Runtime dependency resolution.
- **ClassShutter:** StringBuilder/Integer/System/Thread/Collections and cn.hutool.core.util ArrayUtil/RandomUtil are not denied by the listed matcher. System has a protected wrapper for load/loadLibrary/exit. Thread is not filtered, so do not expose the raw class. cn.hutool.core.io remains explicitly denied; IoUtil stays unavailable even if bytes are in the same artifact.
- **Current Badcat:** Packages.java.lang is empty; java.util exposes only Base64/Arrays; no Collections/StringBuilder/Integer/System/Thread or cn.hutool namespace. JavaImporter remains the package-object property copier. Runtime module has no direct Hutool Core dependency; 026AF candidate dependency evidence is not variant resolution.
- **Disposition:** only narrow StringBuilder, Integer.toHexString and System.currentTimeMillis facades are candidates now; Collections.reverse is conditional on proving a Java List receiver; Thread must not be exposed raw and any sleep facade needs cancellation, interruption and total-budget policy; ArrayUtil.resize awaits exact overload/argument recovery; RandomUtil has no approved callable member; IoUtil remains denied.
- **Evidence:** RESULT.md SHA-256 0bb6740a9a0f3a614af62a360b10aa0eba346ef3e2d09ba29ddb8d2d549ba45d; source evidence matrix 28c6389c62d6cc0617a10f1076da522523954dd841659be7e370ebf2c1563db6; utility API matrix 5047e62c8d8dcb1198f616dcf8537008199f42484a19e78bca9431f0e4559f04; ClassShutter/classpath matrix 9e62f6445070216177c5ced14761269c707a9eff6abbb45d6fb9cfe7d3e28b14; policy test matrix 5e2b8813c0095375cd51f915727902b3a0a13e76ea443f61fd7a79809e0e9467; input manifest e6dd004691c6526ec49e51f897413d790ff72af005218591f350464e2ea59e60; all checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/schema/UI/Reader/workflow changes.
- **Disposition:** Phase A remains open; JavaImporter/Packages parity NO-GO; broad BookSource/BaseSource migration blocked; Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.
- **Next:** preserve unresolved call-site details unless immutable source bytes are available without network; continue remaining independent Phase A gates. Do not expose raw Thread or generic Hutool packages.

### 4.27.133 Task 026BG preregistration — batch-content and source-navigation context Host Port contract closure (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-BATCH-CONTENT-SOURCE-NAVIGATION-CONTEXT-PORT-CLOSURE-026BG; registered / not started. Start HEAD e55f1458a48fdd6b786763b1544b6431bfd61025; pinned upstream 330e606c4d57e08adc056ff8b7a4132c784da9.
- **Scope:** read-only consolidation of getBatchContext/cacheContent and contentBatch batch-save lifecycle, plus getSourceNavigationContext/withSourceNavigationContext propagation and suppression.
- **Reuse:** 026P; §21.2; §§24.20, 24.29, 24.49, 24.63–24.65; 026AB BaseSource entry binding; 026AI coroutine/dispatcher/cancellation; 026AX config; 026AY browser-await. Do not repeat DAO-wide lifecycle, coroutine import, HTTP/Cookie/HiddenWebView or JavaImporter audits.
- **Required:** exact upstream method signatures/return/errors; batch entry/exit and BatchContentContext save-token/close semantics; chapter identity and duplicate URL matching; contentBatch/maxBatchSize eligibility; coroutine/navigation context element composition and propagation through BaseSource, AnalyzeRule, AnalyzeUrl, JsSourceEngine and BackstageWebView; current Badcat SourceExecutionContext, single-chapter engine/cache generation fence, runtime roots and typed Host Port gaps; candidate BatchContentPort/SourceNavigationContextPort; differential tests.
- **Allowed:** audit and overview docs only; source/tests/build declarations read-only; temporary evidence /tmp/task026bg-batch-navigation-context/.
- **Excluded:** no Gradle/dependency/variant resolution, download/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/shrinker/schema/database/UI/Reader/workflow changes; no implementation, migration, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists fully from that HEAD before substantive inspection.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.134 Task 026BG result — batch-content and source-navigation context Host Port closure (2026-11-27)

- **Status:** complete for bounded read-only contract closure. Registration start HEAD e55f1458a48fdd6b786763b1544b6431bfd61025; registration/execution HEAD ad1a3a98bdb4b60d65a0df1b8d6bb6a5b7b3f4a1; pinned upstream 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Required lists:** Master Workflow (365 lines) and Runtime Overview (2,379 lines) were fully reread from registration HEAD ad1a3a98bdb4b60d65a0df1b8d6bb6a5b7b3f4a1 before substantive inspection.
- **Batch behavior:** standard BookContent and JS JsSourceBook paths each create a BatchContentContext with a CoroutineContext and per-chapter save tokens, execute contentBatch/getContentBatch, close in finally and return missing chapters. Batches require at least two chapters and max size is capped at 50. Chapter identity is index; unique original/absolute/normalized URLs are aliases; duplicate URLs are ambiguous; numeric identifiers are rejected.
- **Save lifecycle:** cacheContent is synchronous and Boolean-returning; it applies per-chapter replacement, validates a save token and writes through BookHelp. Partial successes survive script failure; missing chapters fall back to single fetch; CacheBook later saves images and posts success. Late callbacks after close fail. Outer CacheBook tokens and inner BatchContentContext tokens are captured separately; current tests do not cover edits in the gap, so future Host design should share one token snapshot or prove safety.
- **Navigation behavior:** suppression is operation-local CoroutineContext marker AND live blockSourceNavigation preference. AnalyzeRule/JsSourceEngine/AnalyzeUrl preserve context with dispatcher handling; WebView carries block.context into a DAO-reloaded source proxy. openUrl/openVideoPlayer/browser UI are gated; login and HTTP remain functional.
- **Badcat gaps:** no batch engine or BatchContentPort; contentBatch rejected by CSS parser; BookSource only retains raw rule JSON and maxBatchSize is only integer-validated; current cache is single-chapter. RhinoSafeSourceJavaExtensions returns null for getBatchContext, throws from cacheContent and returns EmptyCoroutineContext for navigation. SourceExecutionContext is Job plus enum only and has no production constructor; HostUiPort is declaration-only.
- **Candidate contract:** App Host owns Book/BookChapter/Room/BookHelp/tickets/images; a one-use BatchContentSession exposes only synchronous cacheContent, missing indexes and close. Its sync callback vs suspend cache requires an explicit cancellable bridge. SourceNavigationContextPort carries per-operation marker and parent Job; HostUiPort checks current preference at dispatch. Do not expose full BatchContentContext entities or raw Activity/View.
- **Evidence:** RESULT.md SHA-256 64e3bcc3ab550419261d21ded5b141fe1bfd5f2f29a103993e12f68f52327e0c; batch method/caller matrix 30cb3563f7997fac12d12e16e193bc473134057dc1d8e6f2af1e2e96f4945f46; batch lifecycle matrix 3a3f3d9e4bc09fce4d07586416ca9831c50b2328b6e837654d41da108b610fc9; navigation flow matrix 06d803982ffbcd8b138a707b0e14e443323ac8bab2f0babd1c6c345f61a4359a; Host Port gap matrix 94443738371c37a43a2d42cc8901fc9bd9a3c3f4a86efc160cfc9a41a86f002a; Host Port contract 93eaea4d0b5cdf2727ac59a364f4b04ad932a450f00e0f0a4a6eb3512b7d24fe; policy tests 2e4311b66ceeb940f638d46ba164b9f3dccd4244adafc3f1ecab187a044e5996; input manifest a27f1cebf8aebb404d11327426d54e5cb8a84a2d68cfbbb55400fcfaf2f2831f; all checksums passed.
- **Boundary:** no build/test/Gradle/dependency/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/schema/database/UI/Reader/workflow changes.
- **Disposition:** Phase A remains open; batch-content/navigation parity NOT IMPLEMENTED; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.135 Task 026BH preregistration — Phase A Host Port and source-visible API closure reconciliation (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-HOST-PORT-AND-SOURCE-API-CLOSURE-RECONCILIATION-026BH; registered / not started. Start HEAD 48eb6cb07a84b5f61c350f1e850d5fdaec8984db; pinned upstream 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Scope:** documentation-only reconciliation of existing 026P/026AW/026AX/026AY/026AZ/026BA–026BG and earlier Phase A evidence into one source-visible API → Runtime owner → Host Port → production implementation → composition-root wiring → verification crosswalk.
- **Required:** deduplicate completed scans; classify each API/port as closed, contract-only, declaration-only, unimplemented, unresolved or blocked; distinguish source/scratch/historical-artifact/declaration/current-production evidence; map all known Runtime roots and concrete adapters; produce a prioritized residual Phase A gate list and determine whether mandatory gates are actually met.
- **Reuse:** 026P; 026AW/AX/AY/AZ; 026AA/AB/AD/AF/AI/AK/AM; 026BB–BG; §§24.119 and 24.140 onward. Do not repeat source corpus, caller, ABI, dependency, TLS, WebView, Room, coroutine or CI inventories.
- **Allowed:** audit and overview docs only; existing source/reports/artifacts read-only; temporary evidence /tmp/task026bh-phase-a-reconciliation/.
- **Excluded:** no Gradle/dependency/variant resolution, downloads/cache mutation, build/compiler/test/CI/DEX/R8/APK/device/network/source execution; no App compile retry; no production/source/test/Gradle/shrinker/schema/database/UI/Reader/workflow changes; no implementation, migration, Task 027 or Stage-1; no TLS policy changes.
- **Procedure:** after registration commit, reread both required lists completely from the new HEAD before substantive reconciliation.
- **Disposition:** Phase A remains open; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED.

### 4.27.136 Task 026BH result — Phase A Host Port / source-visible API closure reconciled (2026-11-27)

- **Status:** completed as documentation-only crosswalk; Phase A remains OPEN / NOT CLOSED. Registration HEAD 908ed06009e007e655336f7f15db32e8fd93f703; pinned upstream 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Required lists:** Master Workflow and Runtime Overview were fully reread from registration HEAD after task registration; Runtime Overview was 2,403 lines, including final lines 2400–2402.
- **Crosswalk:** /tmp/task026bh-phase-a-reconciliation/RESULT.md; API-domain matrix source-api-domain-crosswalk.tsv; Host Port/implementer matrix host-port-crosswalk.tsv. Input manifest covers 15 source/document files; all report/input checksums passed. Hashes are in audit §24.223.
- **Key result:** 026P's 177 declaration rows / 175 unique signatures / 77 JS-interface annotations and 026AW–026BG source API families are reconciled against current Runtime owners, Host Port declarations, concrete App implementations, composition roots and evidence class. No source/caller scan was repeated.
- **Five existing RuntimeHostPort interfaces** (HiddenWebViewPort, VisibleBrowserPort, VerificationCodePort, HostUiPort, ProductEventPort) remain declarations with zero production App implementers. Source HTTP is the only substantial implemented host transport but remains semantically partial. Cookie/session/KV/file stores and callbacks are partial App implementations without complete typed Runtime ports. Batch/navigation/Explore/model storage/image/archive/config/resource/notification and BaseSource binder boundaries remain missing or proposal-only.
- **Composition roots:** main BadcatReadingEngineFactory injects the most complete custom runtime callbacks; gateway/evaluator can create fallback runtimes; SourceCatalogActivity and SourceLoginUiV2Activity each create independent partial runtimes. Full all-root Host Port injection is not established.
- **Residual gates:** authentic source/model/runtime closure; Runtime-only exact variant resolution/compile on a higher-memory runner; Badcat integrated ABI/Release R8; production sidecar/filter/reattachment; concrete Host Port implementation/all-root wiring; dynamic lifecycle parity; JavaImporter/Packages; SBOM/notices/reproducible packaging. No further App compile retry under §24.119.
- **Policy:** ordinary source HTTP remains strict TLS; SharedJsScope-only trust-all/downgrade stays isolated; WebView Option A is separate; global WebView session-cookie clearing remains undecided.
- **Next:** stop repeating broad source API scans. Obtain a clean, adequately provisioned runner and separately register a Runtime-only variant-resolution/compile proof. Do not start broad BookSource/BaseSource migration or Task 027 until Phase A mandatory gates pass.
- **Disposition:** Phase A open; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. No production/test/Gradle/schema/UI/Reader/workflow changes, builds/tests/CI/DEX/R8/APK/device/network actions occurred.


### 4.27.137 Task 026BI preregistration — local-only recovery of unresolved Java utility callsites (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-LOCAL-CORPUS-CALLSITE-RECOVERY-026BI; registered / not started. Start HEAD 0e3e0b2ae0e226b2e2b3c8181c721a5dcf03b7cd; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** Task 026BF left exact StringBuilder.append, Collections.reverse, Thread.sleep, ArrayUtil.resize and RandomUtil call details unresolved because the immutable corpus summaries did not retain the exact invocation. 026BF permits recovery only from exact local immutable bytes without network access.
- **Goal:** search existing local runner/repository/evidence directories for the five already-identified exact blob targets; verify Git blob identity before reading; extract only the named callsites. If unavailable, record that and retain the unknowns.
- **Targets:** yuyuan-cc/shuyuan blob a0274bc6930ae2ecbe1b072652cbb12b02bcf0dc; mumuceo/file01 blob 9d19ba42a267e2092465bf8265a291c7f7e9a5b9; shidahuilang/shuyuan-bak blob c6ae2d6b1eb649ca1a485537459daf43fe8abecd; yolo52/Yuedu blob 63a4c986bd5e3b8fa01c02d49e64aa18000ece2e; jing332/file blob b0f80d3fb7f7f8d5dc167fc74d8ca6a3f169006d.
- **Allowed:** docs-only audit/overview updates; local read-only filesystem/evidence inspection; temporary outputs under /tmp/task026bi-local-corpus-recovery/.
- **Excluded:** no web/GitHub/API/network, git fetch/clone or download; no source execution, build/test/CI/Gradle/dependency resolution, App compile retry, production changes, JavaImporter implementation, generic package exposure, raw Thread/Hutool exposure, Task 027 or Stage-1.
- **Procedure:** after this registration commit, reread both required lists completely from the new HEAD before substantive local inspection.
- **Disposition:** Phase A remains open; JavaImporter/Packages parity NO-GO; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.


- **026BI scope amendment:** include the omitted 026BF StringBuilder evidence target: ljun223/legado2xsgg commit 2cb6e6ec04c29738fd64c54981b1b31ab9888c1a, docs/legado-书源规则.md, blob 6538c3d1a66f43d8883269827d0877072292906e. It is a documentation example, not an executing source fixture. Local-only search and blob verification rules are unchanged.


### 4.27.138 Task 026BI result — local-only recovery of unresolved Java utility callsites (2026-11-27)

- **Status:** complete as a negative local-only availability check. Registration/result HEAD 6447ee6745b8f9b095abe95bf09daafa5982a82e; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- All six exact source blobs listed in 026BF (StringBuilder docs, yuyuan System.currentTimeMillis, mumuceo Collections.reverse/Thread.sleep, shidahuilang Thread.sleep, yolo52 Thread.sleep/RandomUtil, jing332 ArrayUtil.resize) are NOT FOUND in any of five local Git object databases. Exact target basenames and distinctive source-text calls were also absent from /root/.gradle/caches, /root/.cache, /root/.m2, /root/stage0-runner and /tmp local roots.
- Three local 13.json matches are pinned AppDatabase schema files, not the yuyuan corpus source: Git blob 3226a6f0566952b2bfc64d2e0eda0cd313f987f8, not expected a0274bc6930ae2ecbe1b072652cbb12b02bcf0dc.
- No source bytes were opened and no call shape was inferred. Preserve the exact 026BF unknowns: StringBuilder.append argument/overload; Collections.reverse receiver/list; Thread.sleep overload/argument/interruption/total wait; ArrayUtil.resize argument/overload/result use; RandomUtil member/arguments/security purpose. No network retrieval is authorized by this negative result.
- Evidence: /tmp/task026bi-local-corpus-recovery/RESULT.md SHA-256 3c134bb888c939f90c2504c2ef4f7613fdd9ad53ee27bd2bc0f2831b9d4432ec; search manifests and checksums are recorded in audit §24.225. 026BF source matrix SHA-256 28c6389c62d6cc0617a10f1076da522523954dd841659be7e370ebf2c1563db6.
- No web/GitHub/API/network/fetch/clone/download, build/compiler/test/CI/DEX/R8/APK/device or production change. No App compile retry under §24.119.
- **Disposition:** JavaImporter/Packages remains NO-GO; Phase A open; broad BookSource/BaseSource migration and Task 027 blocked; Stage-0 not accepted; Stage-1 NO-GO; full compatibility NOT ESTABLISHED.
- **Next:** keep 026BF unresolved details explicit; continue independent Phase A gates only. Runtime-only variant resolution/compile awaits a clean higher-capacity runner.


### 4.27.139 Task 026BJ preregistration — existing-evidence SPDX partial SBOM (2026-11-27)

- **Task ID:** `R3-S0-T026-PHASE-A-EXISTING-EVIDENCE-SPDX-PARTIAL-SBOM-026BJ`; registered / not started. Start HEAD `fa189ff751faadaa0afc27102506061372d496e3`; pinned upstream `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Trigger:** Task 019 §24.78.1 and Task 026BH §24.223 leave machine-readable SBOM absent and source/license/notice coverage partial. Existing Task 026AD Badcat/upstream dependency reports and Task 018/020 APK/DEX evidence are available; no new Gradle resolution or build is permitted.
- **Goal:** produce a checksum-verified SPDX 2.3 JSON *partial evidence artifact* using only existing immutable dependency reports, source/license metadata, notices and historical Task 018 APK evidence. Distinguish declared/resolved dependencies, historically packaged components and source-only vendored components; use `NOASSERTION` for missing licenses/provenance and never infer native libarchive licensing from the wrapper POM.
- **Allowed tracked files:** Stage-0 audit and this overview only. Existing source/build/license/notice/report files are read-only. Generated SPDX, manifests, validation output and hashes remain under `/tmp/task026bj-spdx-partial-sbom/`.
- **Required:** verify input hashes; parse existing 44 Badcat and ten upstream dependency reports; preserve exact coordinates/versions and evidence-backed license expressions; separately represent Legado, Rhino, HtmlUnit fork/packaging and native libarchive where supported; record GPL/HtmlUnit/native notices, source attribution and root-license gaps; validate SPDX JSON with local tools; hash inputs/outputs and state exact coverage limits.
- **Exclusions:** no Gradle/dependency/variant resolution, build/compiler/test/CI/DEX/R8/APK/device/network/download/cache mutation; no App compile retry under §24.119; no source/dependency/version-catalog/shrinker/manifest/notice/license/asset/schema/database/UI/Reader/workflow edits; no tooling install, legal opinion, complete-SBOM claim, production implementation, Task 027 or Stage-1.
- **Next:** after registration commit, reread both required lists from the new HEAD, then execute only the existing-evidence SPDX construction. Stage-0 remains `in_progress / not accepted`; Stage-1 **NO-GO**; full compatibility **NOT ESTABLISHED**.


### 4.27.140 Task 026BJ result — SPDX partial SBOM evidence artifact (2026-11-27)

- **Status:** completed for a temporary partial evidence artifact only; full SBOM and license/notice acceptance remain open. Registration HEAD `fa189ff751faadaa0afc27102506061372d496e3`; result HEAD `f7fa73aa27bca3b3729f94f2f975c4abfcfa7e3c`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **SPDX:** `/tmp/task026bj-spdx-partial-sbom/badcat-partial.spdx.json`, SPDX 2.3, 95 package nodes / 208 relationships, SHA-256 `6201c15273c7bfcc19e8315656f1844b0926a80d90ae68702c1b9023844af171`. Result SHA-256 `36268011a117e65c7ae080487d26cdab59bbaf73629903c76cdc201c7f24c316`; all 12 generated output files pass `CHECKSUMS.sha256` (manifest SHA-256 `9feda29911b8134fe8daa11f6b00790a06f18e01bd203084203bf230859495be`).
- **Dependency evidence:** 44 Badcat reports / ten upstream reference reports passed manifest hash verification; no `FAILED` dependency node. The 44 Badcat reports cover App (10), Runtime (10), Rhino (10), quarantined POC (10) and integration-contract (4). They yield 82 distinct Maven package/version pairs across all module/config/test reports; App Debug and Release runtime each have 28. Ten upstream reports yield 247 unique package/version pairs (32 in common, 215 upstream-only, 50 Badcat-only); upstream is reference-only, not part of the Badcat package graph.
- **License status:** among 82 Maven entries, 30 Apache-2.0, 3 MIT, 2 MulanPSL-2.0, 1 BSD-3-Clause and 46 `NOASSERTION`. All `licenseConcluded` fields remain `NOASSERTION`. Legado source reference is GPL-3.0-only; combined/modified Badcat and Rhino packages are not assigned a guessed package-level license.
- **Important unresolveds:** no Badcat root LICENSE/COPYING/NOTICE; incomplete source modification/analyzer attribution in the root third-party notice index; HtmlUnit JAR absent from Badcat local Maven repo (historical build needed temporary staging); native libarchive AAR has no license/notice and its native license is unknown; historical Task 018 APK lacks Legado GPL/HtmlUnit/third-party notices. The historical APK is not current HEAD. Exact evidence and hashes are in audit §24.226.1 and `/tmp/task026bj-spdx-partial-sbom/EVIDENCE-INPUTS.txt`.
- **Validation:** JSON syntax and custom structural checks passed; no official SPDX schema validator is installed. Partial evidence only; not a legal opinion, complete SBOM, current-HEAD APK inventory or release artifact.
- **No execution:** no Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/network, no production/source/build/notice/license/asset edits, no App compile retry under §24.119.
- **Disposition:** Task 026BJ complete for partial SBOM construction only. Phase A remains open; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full compatibility **NOT ESTABLISHED**. Next: separately register license/notice/native-libarchive remediation and reproducible packaging; obtain a clean higher-capacity runner for Runtime-only variant/compile proof.


### 4.27.141 Task 026BK preregistration — reproducible packaging and build-input provenance (2026-11-27)

- **Task ID:** `R3-S0-T026-PHASE-A-REPRODUCIBLE-PACKAGING-INPUT-PROVENANCE-026BK`; registered / not started. Start HEAD `1b539a051ad407e6e304f058889ce30a738cf377`; pinned upstream `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Goal:** read-only, hash-backed audit of current build inputs, toolchain pins, local/submodule Maven repositories, artifact availability, dependency locking/verification, APK packagingOptions, native ABI and workflow artifact provenance. Produce a future clean-runner preflight and exact reproducibility blockers; no build or dependency resolution.
- **Reuse:** Task 019 §24.78.1; Task 026AD §24.162; Task 026AE §24.164; Task 026X §24.149; Task 026Y §24.151; Task 026BJ §24.226.1. Do not repeat full dependency graph/license/source API/DEX scans.
- **Allowed:** read-only current Gradle/wrapper/version-catalog/settings/submodule/manifest/packaging/workflow files, local Maven repositories, cached artifact metadata and existing historical reports/APKs; tracked changes limited to this audit and overview; temporary evidence `/tmp/task026bk-repro-packaging/`.
- **Required:** exact hashes and submodule pin; wrapper/JDK/SDK pins; repository order and local artifact availability; HtmlUnit and libarchive exact artifact hashes and clean-checkout staging; dependency lock/verification metadata; Debug/Release/R8/packagingOptions/native ABI/META-INF notice behavior; workflow task/artifact identity; Task 018 vs current source snapshot delta; classify reproducible/cached-only/manual/absent inputs; produce a future clean high-memory runner checklist.
- **Exclusions:** no Gradle invocation/dependency resolution/variant resolution, wrapper or artifact download, network/fetch/clone, cache mutation, build/compiler/test/CI/DEX/R8/APK/device action; no App compile retry under §24.119; no source/build/manifest/packaging/shrinker/notice/license/asset/schema/UI/Reader/workflow edits; no lock/verification file creation, legal decision, Task 027 or Stage-1.
- **Procedure:** commit registration first, then reread Master Workflow and Runtime Overview fully from this HEAD before substantive inspection.
- **Disposition:** Phase A remains open; Runtime-only variant/compile gate awaits a clean higher-capacity runner; Stage-0 not accepted; Stage-1 **NO-GO**; Task 027 blocked; full compatibility **NOT ESTABLISHED**.


### 4.27.142 Task 026BK result — reproducible packaging/build-input provenance (2026-11-27)

- **Status:** completed for static inventory only; reproducible packaging acceptance remains open. Registration HEAD `24b16099f556d4fc50b5d976fdda707be0610517`; pinned upstream `330e606c4d57e08adc056ff8b7a4132c784da9a`; report `/tmp/task026bk-repro-packaging/RESULT.md` SHA-256 `abf8822c36ede68caf2705e3ab06c302e556e89ce9fc583ae4ff9e12324a1a7b`; output checksum manifest SHA-256 `2607bbc5f42a03446816d73971e0cddf1f7d3dbd6cbdcbce5d49fd4104b1ff8e`.
- **Toolchain gaps:** no Gradle wrapper, version catalog, dependency lockfiles or verification metadata. CI installs Gradle 8.14.4, AGP 8.13.2, Kotlin 2.4.20, Temurin JDK 21 (patch unspecified), Android 36 / Build Tools 36.0.0 on mutable `ubuntu-latest`; action references are mutable version tags. Current host remains 1.9 GiB RAM / 2 CPUs, unsafe for App compilation (`-Xmx3g`).
- **Artifact provenance:** pinned recursive upstream submodule exact SHA `330e606c4d57e08adc056ff8b7a4132c784da9a`. Root local Maven lacks HtmlUnit JAR; pinned submodule contains it (SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`), and CI downloads it from pinned raw commit and verifies size + Git blob SHA-1. Twelve Rhino extension files redundantly downloaded by CI are already tracked and all byte-identical to pinned upstream; the workflow does not post-fetch hash-check them. Libarchive AAR is cache-only in this host, not tracked, and contains four native ABI entries (arm64-v8a, armeabi-v7a, x86, x86_64); exact hashes in audit §24.228 and report.
- **Dependency/packaging:** no Gradle lock/verification metadata. Six core Task 026AD build/dependency declarations retain identical hashes; dependency reports are historical, not current-head resolution. App has compileSdk 36/minSdk 28/targetSdk 36 and Java/Kotlin 21. No explicit buildTypes, release minification, ABI filters or splits. Packaging excludes `META-INF/INDEX.LIST`, pickFirsts `META-INF/LICENSE.md`; other notice issues remain from 026BJ.
- **CI scope:** only workflow `.github/workflows/android-build.yml`; push branches main/fix/integration plus manual dispatch. Runs tests, POC compile probe, conditional API 28/35 emulators, `:app:assembleDebug`, APK DEX verification and uploads debug APK for 14 days. It does not build Release APK/AAB or sign/publish a release; no APK checksum/provenance attestation is uploaded. Best-effort live smoke checks use external endpoints.
- **GitHub sync:** required docs synced to `sync/required-docs-24b1609` commit `328cc72800869d51534927569614c85f777b79a1`; exact server/GitHub Blob SHA matched at sync time. Integration branch not updated; no CI workflow dispatched.
- **Boundary:** no Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/emulator/device/source execution. No production/build/workflow/manifest/packaging/license/notice/asset/schema/UI/Reader changes. Only audit and overview documentation updated.
- **Disposition:** current-head APK reproducibility, dependency locking, native/license packaging and Release behavior remain NOT ESTABLISHED. Phase A open; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**. Next permitted gate needs a clean high-capacity runner and separate Runtime-only variant/compile authorization; do not retry App compilation on current host.


### 4.27.143 Task 026BL preregistration — cached native libarchive artifact provenance closure

- **Task ID:** `R3-S0-T026-PHASE-A-NATIVE-LIBARCHIVE-ARTIFACT-PROVENANCE-026BL`; registered / not started. Start HEAD `ea3f5e2b817b0d274f688f24100badf7793ca177`; pinned upstream `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Trigger:** 026BJ/026BK show that the libarchive AAR is cache-only, includes four native ABI payloads and has no verified native license/notice; wrapper POM metadata cannot establish the native payload's license.
- **Goal:** read-only local evidence audit of cached AAR origin, Maven/Gradle metadata, AAR manifest, native ELF identity, hashes, symbols/strings and any matching local source/license/notice evidence. Do not infer project identity or license from the wrapper coordinate.
- **Allowed:** this overview and Stage-0 audit only; local cache/artifact/source/notice reads; temporary evidence under `/tmp/task026bl-libarchive-provenance/`.
- **Required:** exact artifact/AAR and per-ABI hashes; cache origin/descriptor metadata; ELF SONAME/NEEDED/build-id/symbol/version/strings inventory; locally found source/version/license matches; separate wrapper/JNI/native licensing status; checksum manifest and explicit proven/candidate/unknown classifications.
- **Excluded:** no network/GitHub/package repository/fetch/clone/download; no Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device; no cache mutation or staging; no source/build/manifest/notice/license/asset/schema/UI/Reader/workflow edits; no legal opinion, guessed license, App compile retry, Task 027 or Stage-1.
- **Procedure:** after registration commit, reread both required lists from the new HEAD before substantive inspection.
- **Disposition:** Phase A open; native license/notice and clean-checkout reproducibility NOT ESTABLISHED; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.144 Task 026BL result — cached libarchive AAR/native payload provenance (2026-11-27)

- **Status:** completed for bounded local evidence inspection only. Registration HEAD 9f2ef443920d551fd57ccfd08cfb307d14af65f4; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Cached coordinate me.zhanghai.android.libarchive:library:1.1.6; AAR size 3,980,193 bytes; SHA-256 06d97a37872a9574ceb2bf94a3ad8dc38fcc89a60f2424067b20eb5efaa62189, matching 026BK. POM SHA-256 0dff81146a55cf3cafeb2dba7c75ac4e1addf42b500b613f524fceaf180982d8; Gradle module metadata SHA-256 daee93ccfc998c5b521a35b2935856d6d5409d66486fd58d10a79b74c3ab05a4. Cached Gradle origin metadata records Maven Central via the Google storage mirror and repo.maven.apache.org.
- POM declares Apache-2.0 at published module level and points to zhanghai/libarchive-android. The AAR manifest contains a Google LLC Apache-2.0 header, but that is not a license statement for every archive member or the native ELF files. AAR has 18 Java wrapper classes and four JNI libraries, but no LICENSE/COPYING/NOTICE, native source, source JAR or SBOM.
- The Gradle module advertises a 7,092-byte source JAR with SHA-256 fc9875cc3d82f17b1e1423d60eeb1c8bbcdd8070876da96b2d324fde24b71872; no local copy/source tree/build recipe was found.
- Four native payloads inspected: arm64-v8a (SHA-256 92332de41e661c2a5ce05df65c8a0a6367a99a2cb201e3b3eec7039c9cbc669e), armeabi-v7a (d8168c8e2e82fd7795ba8e0631fd3ca6a7614dec36e9e168c77eac0e38628cb9), x86_64 (b7ba663212c52c05f725e715dc635305dd641c526d770c2bf405aa289e377910), x86 (dd296b72e008aa9821a9bdb30627246fcf8d795016ec871b64404d5829fb6258). All use SONAME libarchive-jni.so and depend dynamically only on Android system libraries. Symbol families show libarchive 3.8.1, bzip2, LZ4, LZMA/XZ, zlib, Zstandard, mbedTLS and PPMd/7zip. Exact component versions, source revisions and license obligations remain unknown.
- Eight cached Gradle transformed .so copies match their AAR entries byte-for-byte. ELF .comment records clang 19.0.0, clang 20.0.0 and LLD 19.0.0; the mixed compiler evidence does not reveal exact NDK/build inputs or reproducibility.
- **License:** Apache-2.0 is corroborated only as the wrapper module's POM declaration; native payload and embedded component licenses/notices remain NOASSERTION / NOT ESTABLISHED. No legal conclusion or license change.
- Evidence: /tmp/task026bl-libarchive-provenance/RESULT.md SHA-256 e1037018fd0405c1fc7b0497f3b061b4051ec5720326721e35032ec3eda51ed0; INPUT-HASHES manifest b4aa7beeddf072614737981cf6bdb4b06d89cacac8c21641704e1335adf0efa4; output CHECKSUMS manifest 6b0c40e7aad1571b5f64887617075317555de0869066596a1b14e179a736824a; 12 input and 31 output checks passed.
- No network/GitHub/package repository/fetch/clone/download, Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device action, cache mutation or tracked source/build/manifest/notice/license changes.
- **Disposition:** 026BL complete as a local evidence inventory; native source provenance, per-component licensing/notice, clean-checkout staging and reproducible native rebuild remain NOT ESTABLISHED. Phase A open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** source JAR/native dependency provenance retrieval needs a separately registered explicit network authorization. Runtime-only variant/compile remains blocked on a clean higher-capacity runner; no App compile retry.


### 4.27.145 Task 026BM preregistration — authorized libarchive source/license provenance retrieval (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-LIBARCHIVE-SOURCE-AND-LICENSE-PROVENANCE-RETRIEVAL-026BM; registered / not started. Registration start HEAD 3099e9adade076f5a09f4f7b1e06ea0e88e7f53d; pinned upstream 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Authorization:** user explicitly authorized access to GitHub and Maven Central to retrieve source JAR/source commit and license evidence; downloads/extractions/reports only under /tmp/task026bm-libarchive-source-provenance/.
- **Trigger:** 026BL found the cached 1.1.6 AAR contains four native ELF payloads and multiple embedded component symbol families, but no native source, build recipe or component license/notice. POM Apache-2.0 describes the published wrapper module only.
- **Goal:** verify the exact advertised Maven source JAR; pin the GitHub v1.1.6 release commit and recursive native submodule gitlinks; retrieve exact component source/version/build/license/NOTICE evidence for libarchive, bzip2, xz, lz4, zstd and mbedtls; trace zlib and PPMd/7zip origins through source/build files; compare provenance evidence to the four cached ELF identities without assuming symbols prove source revision.
- **Anchors:** coordinate me.zhanghai.android.libarchive:library:1.1.6; source JAR expected 7,092 bytes / SHA-256 fc9875cc3d82f17b1e1423d60eeb1c8bbcdd8070876da96b2d324fde24b71872; repository zhanghai/libarchive-android; release v1.1.6 / commit prefix d3ee9c4 (resolve full SHA); embedded libarchive 3.8.1.
- **Allowed network:** repo.maven.apache.org for exact Maven source JAR/POM/module metadata; github.com, api.github.com and raw.githubusercontent.com for immutable release commit/tree/submodules/source/license/build files only. Inspect redirects and reject unrelated hosts. No other package mirrors/registries/search-based bulk retrieval.
- **Procedure:** verify start HEAD and 026BL hashes; download source JAR and verify size/hash before extraction; resolve immutable release commit; read .gitmodules and recursive gitlink SHAs; retrieve source/version/license/NOTICE/build files at each exact commit; establish zlib/PPMd attribution from source/build references; hash every download and output; compare source provenance with AAR ELF symbol/compiler/ABI evidence; record NOASSERTION for unresolved components.
- **Allowed tracked changes:** audit and this overview only. All source archives, extracted files and reports stay under /tmp; no Gradle cache or repository source/license/notice/build files are modified.
- **Exclusions:** no Gradle/dependency/variant resolution, build/compiler/test/CI/DEX/R8/APK/device action, cache mutation, native rebuild, production/build/manifest/packaging/shrinker/notice/license/asset/schema/database/UI/Reader/workflow edits, legal opinion, App compile retry under §24.119, Task 027 or Stage-1.
- **Acceptance:** exact source JAR hash verified; immutable release and native submodule commit IDs recorded; per-component source/license/notice mapping supported by files at exact commits or marked unknown; source-to-binary correspondence honestly classified; input/output checksums pass; result recorded and reread. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 blocked; full compatibility NOT ESTABLISHED.


### 4.27.146 Task 026BM result — libarchive source JAR, native gitlinks and component license provenance (2026-11-27)

- **Status:** complete for bounded retrieval; registration HEAD 7f8be1fab286271550f844ae8a2a3da82db1ac32; pinned Legado 330e606c4d57e08adc056ff8b7a4132c784da9a. User explicitly authorized GitHub/Maven Central retrieval; all artifacts remain under /tmp/task026bm-libarchive-source-provenance/.
- Maven source JAR me.zhanghai.android.libarchive:library:1.1.6 is 7,092 bytes and SHA-256 fc9875cc3d82f17b1e1423d60eeb1c8bbcdd8070876da96b2d324fde24b71872, matching Gradle module metadata. POM SHA-256 0dff81146a55cf3cafeb2dba7c75ac4e1addf42b500b613f524fceaf180982d8; module SHA-256 daee93ccfc998c5b521a35b2935856d6d5409d66486fd58d10a79b74c3ab05a4. POM/module are byte-identical to cached copies. The source JAR contains only three Java wrapper files; all three match the v1.1.6 tag source byte-for-byte and carry Apache-2.0 headers.
- GitHub v1.1.6 tag resolves to immutable root commit d3ee9c472173fcaf28e737f59dd34ef6cf3d1c88 (tree 4974fc0d85cc659610d4e326c0e7ecc0ebebf403), dated 2025-06-02; root commit unsigned. The root tree verifies six exact native gitlinks.
- Native submodule versions/commits: libarchive 3.8.1 / 9525f90ca4bd14c7b335e2f8c84a4607b0af6bdf; bzip2 1.0.8 / 6a8690fc8d26c815e798c588f796eabe9d684cf0; XZ/liblzma 5.8.1 / a522a226545730551f7e7c2685fab27cf567746c; LZ4 1.10.0 / ebb370ca83af193212df4dcbadcc5d87bc0de2f0; Zstandard 1.5.7 / f8745da6ff1ad1e7bab384bd1f9d742439278e99; Mbed TLS 2.28.10 / 2fc8413bfcb51354c8e679141b17b3f1a5942561. bzip2's original remote is GitLab, but the exact commit object was found in a GitHub mirror with identical SHA; Zstandard's old facebook/zstd URL now resolves to meta/zstd repository ID 29759715. Four component commits (XZ/LZ4/Zstd/Mbed TLS) are verified signatures; root/libarchive/bzip2 are unsigned.
- License evidence: wrapper Java/JNI Apache-2.0; libarchive BSD-style two-condition baseline with file-level exceptions; bzip2 custom four-condition permissive license; liblzma 0BSD; LZ4 lib/ BSD-2-Clause; Zstandard library BSD License; Mbed TLS Apache-2.0 OR GPL-2.0-or-later. CMake-selected libarchive sources also include UC Regents file-specific notices, BLAKE2 sources dual/triple licensing (CC0/OpenSSL/Apache), and public-domain PPMd7/PPMd8 code. See LICENSE-MATRIX.tsv.
- Root native build recipe pins Gradle 8.11.1, AGP 8.10.0, NDK 28.1.13356709, Build Tools 36.0.0 and compileSdk 36; CMake minimum 3.22.1; Android STL none. CMake statically builds bz/lzma/lz4/zstd/mbedcrypto/libarchive then archive-jni. zlib comes from Android NDK libz.a, not a pinned submodule; exact NDK libz source/license remains NOT ESTABLISHED.
- The four AAR ABI payloads and hashes are in AAR-ABI-HASHES.tsv. Source/build graph and symbol/version evidence align, but no native build log, signed build attestation or byte-for-byte rebuild proves these exact source commits produced the published ELF. ELF .comment still contains clang 19 and clang 20 plus LLD 19; mixed compiler evidence is unexplained.
- AAR has no LICENSE/COPYING/NOTICE; no separate NOTICE was found in inspected component trees. POM Apache-2.0 applies as a wrapper module declaration only, not to embedded native components. Complete per-file libarchive review, exact NDK zlib provenance and AAR/APK notice packaging remain NOT ESTABLISHED. No legal opinion or guessed license.
- Evidence: RESULT.md SHA-256 b76993d084f7efa72c14f8eada464e4fc320d54b4bb9e6a74e78417dca3c05a8; INPUT-HASHES 98ed29be9be244bebc554fa603f87eaf1ca0f78a20df2bd04277c14054d42213; CHECKSUMS 77367b9df8452051171180b0151a9be750163c5990f993c3dc5040a0755403bd. 37 source blob IDs and three source-JAR file comparisons passed; 7 commit/tree identities, 6 gitlinks, 67 input hashes and 65 output checksums passed.
- No Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/native rebuild or cache mutation. No production or license/notice change. Phase A open; Stage-0 not accepted; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**.


### 4.27.147 Task 026BN preregistration — complete selected libarchive source-license coverage (2026-11-27)

- **Task ID:** R3-S0-T026-PHASE-A-LIBARCHIVE-SELECTED-SOURCE-LICENSE-COVERAGE-026BN; registered / not started. Start HEAD e4087ae5b1f420d98aaed2d8f032de7a79f5aa65; branch integration/legado-upstream-runtime; pinned Legado 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Trigger:** Task 026BM identifies the exact libarchive 3.8.1 gitlink/build graph, but only selected file-level exceptions were reviewed. Complete per-file license review of all CMake-selected libarchive translation units remains NOT ESTABLISHED; exact Android NDK libz source/license also remains unresolved.
- **Goal:** enumerate every translation unit compiled into the exact libarchive static target at commit 9525f90ca4bd14c7b335e2f8c84a4607b0af6bdf, verify its Git blob identity, inspect its own copyright/license header and applicable repository license, and classify exceptions. Separately check whether immutable public GitHub metadata can establish NDK 28.1.13356709 libz provenance without downloading the NDK.
- **Allowed network:** GitHub public repo/API/raw endpoints only for exact immutable libarchive source/license/build files and directly relevant Android NDK source metadata. No NDK binary package, no googlesource/android.googlesource, no general search, no unrelated mirrors/repositories. If exact NDK source provenance is not available, preserve NOT ESTABLISHED.
- **Allowed tracked files:** Stage-0 architecture audit and this overview only. All downloaded source excerpts, matrices, hashes and reports stay under /tmp/task026bn-libarchive-license-coverage/; no source/license copied into repository or Gradle cache.
- **Required:** parse exact CMake target source list; distinguish libarchive files, codec submodule sources, generated sources and NDK/system libraries; verify each source against immutable Git blob SHA and record SHA-256; inspect every selected translation unit's own leading notice; reconcile root COPYING and file-specific/third-party exceptions; inventory generated config and vendored attribution; assess NDK zlib only from exact immutable GitHub evidence; hash all inputs/outputs and record coverage percentage.
- **Reuse/exclusions:** reuse 026BM source JAR, release/submodule commit and license matrix; do not repeat Maven retrieval, submodule version or codec licensing. No Gradle/dependency resolution/build/test/CI/DEX/R8/APK/device/native rebuild; no NDK package download/cache mutation; no non-GitHub network; no production/build/manifest/packaging/notice/license edits; no legal opinion, guessed SPDX, App compile retry, Task 027 or Stage-1.
- **Acceptance:** 100% CMake-selected libarchive translation-unit license/header coverage or explicitly listed unavailable rows; exact immutable Git blob verification; per-file exception matrix; evidence-backed or explicitly unresolved NDK libz disposition; checksum-verified report; result committed and reread. This is not legal advice or proof of binary reproducibility.
- **Disposition:** Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.


### 4.27.148 Task 026BN result — selected libarchive translation-unit license coverage (2026-11-27)

- **Status:** complete for the bounded CMake-selected source-license review. Registration commit 87c00e7cb457a7645ee5e43d610738331b72f737; start HEAD e4087ae5b1f420d98aaed2d8f032de7a79f5aa65; pinned Legado 330e606c4d57e08adc056ff8b7a4132c784da9a.
- Exact v1.1.6 CMake source list has 158 copy/patch inputs: 123 C translation units and 35 headers. All 123 source files were verified against immutable libarchive commit 9525f90ca4bd14c7b335e2f8c84a4607b0af6bdf and recursive tree b124948fb773476d5ed33e61697e9e5bfff5d68d; 123/123 blob SHA matches.
- License classification covers all 123 translation units: 112 libarchive two-condition BSD-style notices; 2 NetBSD two-condition notices; 1 xxHash BSD-2-Clause; 2 combined libarchive + UC Regents notices; 3 public-domain sources; 2 BLAKE2 files with CC0/OpenSSL/Apache choice; 1 source with no file header covered by root COPYING fallback and flagged for notice hygiene. Eight directly relevant included headers were separately tree-verified.
- Root COPYING exception inventory reconciles the UC Regents files, public-domain date parser and BLAKE2 sources/headers. PPMd sources and helper headers explicitly identify public-domain code.
- **Correction:** archive_read_support_filter_compress.c says UC Regents clause 3 was dropped and retains clauses 1, 2 and 4; archive_write_add_filter_compress.c retains clause 3 non-endorsement. Both also have a separate libarchive two-condition notice. This corrects 026BM's earlier shorthand.
- CMake applies libarchive.patch to three translation units and three headers; it adds no translation unit. This task does not independently adjudicate the patch additions.
- **NDK zlib remains NOT ESTABLISHED:** CMake links NDK libz.a and the wrapper pins NDK 28.1.13356709. Official GitHub android/ndk metadata/tree and targeted searches provided no exact zlib source manifest/revision. No NDK package or non-GitHub source was downloaded. Exact zlib source/license/notice remains unresolved.
- Evidence under /tmp/task026bn-libarchive-license-coverage/: RESULT.md SHA-256 50406801c37d314c8d1a7caab2da6bd0e49d4c5463fd40f8338767ecb85d9fc6; translation-unit matrix afc8cf58e496eca8782aa85aba4faaea5dae9284d2c3068a43da22c53a44c9b9; relevant-header matrix 1998315476af98816f6a9c72ffaa5f76135e0dd707bcbcb6ac35975e97c639f3; input manifest b557374fcd10c5c4ebf5675c690770648e1c32385518cb79f3456590827b1057; output checksum manifest 442aefe070799fc6a22109cc8601aa58f1356c4973cb8e2579a670e4ad853adb. All 18 input and 20 output checks passed.
- No build/compiler/test/CI/DEX/R8/APK/device/native rebuild, Gradle/dependency resolution, cache mutation, production change, license/notice packaging change or legal opinion. No App compile retry under §24.119.
- Phase A remains open; Stage-0 in_progress / not accepted; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**. Native reproducibility, NDK libz provenance and AAR/APK notice acceptance remain open.


### 4.27.149 Task 026BO preregistration — SPDX partial SBOM reconciliation with exact libarchive source-license evidence

- **Task ID:** R3-S0-T026-PHASE-A-SPDX-LIBARCHIVE-SOURCE-LICENSE-RECONCILIATION-026BO; registered / not started. Start HEAD 7095471ba3190531bd102ad7e1becd77e477a521; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** 026BJ's temporary SPDX 2.3 partial artifact predates the exact native source/license evidence from 026BM/026BN. Reconcile it so file-level libarchive notices and exact codec source revisions are represented without claiming that the cached AAR ELF binaries were built from those commits.
- **Goal:** produce a new checksum-verified SPDX partial artifact under /tmp/task026bo-spdx-libarchive-reconciliation/, using only existing 026BJ/026BM/026BN evidence. Preserve the old 026BJ artifact unchanged.
- **Required:** reverify all input manifests; retain 82 Maven coordinate/version evidence and limitations; add source-only libarchive 3.8.1 package/file records for all 123 selected C translation units and eight relevant headers; preserve libarchive, NetBSD, xxHash, UC Regents clause variants, public-domain and BLAKE2 alternatives; add exact bzip2/XZ/LZ4/Zstandard/Mbed TLS source revisions and evidence-backed license declarations; represent wrapper AAR Apache-2.0 separately from native payloads; retain four .so hashes/build IDs with unknown source/license relationship; keep NDK libz.a and final notice packaging unresolved.
- **SPDX rules:** use standard identifiers only when exact text supports them; otherwise use supported LicenseRef entries or NOASSERTION. Do not invent binary-to-source relationships or package-wide license conclusions. Distinguish source snapshots, file-level notices, cached native binaries and historical APK evidence.
- **Allowed:** audit/overview documentation and temporary SPDX/report/checksum outputs only. All prior source, build, license and binary evidence is read-only.
- **Excluded:** no network/download/NDK retrieval, Gradle/dependency resolution/build/test/CI/DEX/R8/APK/device/native rebuild, cache mutation, production or packaging/notice/license changes, legal opinion, complete-SBOM claim or App compile retry under §24.119.
- **Next:** after registration commit, reread both required lists from this HEAD, then execute the bounded local SPDX reconciliation. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.150 Task 026BO scope amendment — do not invent raw-source SPDX checksums

- 026BN stores Git blob SHA-1 values and SHA-256 hashes of first-100-line header excerpts, not complete raw source files. A Git blob object ID is not a raw-file checksum; an excerpt hash is not a whole-file checksum. Do not place either in an SPDX File checksum field.
- The file-level source/license deliverable is therefore a separate checksum-verified FILE-LICENSE-EVIDENCE.tsv sidecar with 123 C translation-unit rows and eight relevant-header rows. It must label Git blob object IDs and header-excerpt hashes accurately, include exact license classifications/exceptions and source commit/tree, and reconcile one-to-one with the 026BN matrices.
- Add source-only SPDX package nodes with filesAnalyzed=false where full source bytes are unavailable; keep libarchive aggregate license NOASSERTION because of per-file exceptions. Use extracted LicenseRef text only where exact custom notice text is present. Do not fabricate SPDX File objects or raw-source checksums.
- Keep the four AAR ELF payloads separate, with exact AAR member paths, sizes, SHA-256 and Build IDs, but NOASSERTION for native license/source relationship. Do not assert a binary-to-source relationship.
- Validate SPDX package/relationship/custom-license structure and sidecar coverage; explicitly report the unavailable raw-source checksums. All other 026BO boundaries and exclusions remain unchanged.


### 4.27.151 Task 026BO result — SPDX partial SBOM reconciled with libarchive source/license evidence

- **Status:** complete for a bounded temporary evidence artifact only. Registration HEAD 7095471ba3190531bd102ad7e1becd77e477a521; registration commit 5a7e51fe6aac56b0a832fbe8d926cb2d38f9fd09; scope amendment a3aa0edbe2bf3289513e573d0420362d32cc265e; pinned upstream 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **SPDX:** /tmp/task026bo-spdx-libarchive-reconciliation/badcat-partial-reconciled-026bo.spdx.json; SPDX 2.3; 104 packages, 4 binary files, 229 relationships; SHA-256 0ce5c4a707a825f2fd874f17dad85702c9b6c2a97243979c6c9a5054054db9b6. Existing 82 Maven PURLs are preserved.
- **Source license sidecar:** FILE-LICENSE-EVIDENCE.tsv has 131 unique rows (123 C translation units + 8 relevant headers). All Git blob object IDs match the pinned libarchive recursive tree. Git object IDs and header-excerpt hashes are explicitly not represented as full source-file checksums; no source SPDX File nodes/checksums were fabricated.
- **License treatment:** preserves libarchive BSD-2-Clause, NetBSD and xxHash BSD-2-Clause, both distinct UC Regents notice variants, public-domain declarations, BLAKE2 CC0/OpenSSL/Apache alternatives and the root-COPYING fallback. Five custom LicenseRef texts are included. Libarchive aggregate license remains NOASSERTION.
- **Component source revisions:** nine source/build evidence rows cover libarchive, bzip2, liblzma, LZ4, Zstandard, Mbed TLS, Java wrapper source, native CMake build graph and NDK libz. Evidence-backed component license scopes are recorded; NDK libz remains NOASSERTION.
- **AAR binaries:** four exact jni ABI member files are recorded with SHA-256, size and ELF Build ID. Their source relationship and license remain NOASSERTION. No binary-to-source or GENERATED_FROM relationship was created.
- **Integrity:** 026BJ's 12 output checks, 026BM's 67 input hashes / 65 output checks, 026BN's 18 input hashes / 20 output checks, the new 64-entry input manifest and all seven output checksums passed. Custom SPDX structural checks passed. No official SPDX schema validator is installed, so official schema validation is not claimed.
- **Remaining:** NDK 28.1.13356709 zlib source/license/notice; native binary reproducibility; AAR/APK LICENSE/COPYING/NOTICE packaging; complete SBOM/current-HEAD package closure remain NOT ESTABLISHED.
- **Boundary:** no build, test, CI, Gradle/dependency resolution, APK/device/native rebuild, network or NDK download; no production or packaging/license/notice changes; no App compile retry.
- **Disposition:** Phase A remains open; Stage-0 not accepted; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**. Next, obtain a separate authorization for exact Android NDK zlib source provenance. The historical §24.119 stop is prospectively superseded only for the one-time GitHub Actions CI retry registered in §4.27.152; local server retries remain prohibited.


### 4.27.152 Task 026BP preregistration — one-time GitHub-hosted Android CI retry (2026-11-28)

- **Task ID:** `R3-S0-T026-GITHUB-ACTIONS-ANDROID-CI-RETRY-026BP`; registered / not yet executed. Start HEAD `8ba1f6bf23fdbf1c778a03791496dc1ade88df1f`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Authorization and policy change:** the user explicitly asked to remove the §24.119 no-retry restriction and retry GitHub CI. The historical 026I memory-stop result remains intact, but its prospective prohibition is superseded for exactly one GitHub-hosted run. No local App compile retry is authorized.
- **Goal:** fast-forward-sync the current server integration branch to GitHub and run the existing `.github/workflows/android-build.yml` once on GitHub-hosted `ubuntu-latest`, bound to the resulting exact commit SHA.
- **Workflow scope:** run the workflow without edits: pinned-source verification, Gradle contract/runtime/unit tasks, existing diagnostics, conditional API 28/35 emulator instrumentation, `:app:assembleDebug`, APK DEX verification and configured artifacts. This is Debug CI only, not Release/signing/publishing.
- **Push safety:** first verify GitHub's integration ref is an ancestor of the server HEAD; normal fast-forward push only. Never force-push, reset, rebase, rewrite history or update `main`.
- **Retry policy:** one run only; no second dispatch or automatic retry. On failure, capture run/job/step and logs/artifacts, record the exact failure, then stop pending a new explicit decision.
- **Acceptance evidence:** exact push/HEAD, run ID/URL and `head_sha`; job/step conclusions; unit-test reports; emulator results; Debug APK artifact and SHA-256; APK DEX verification output. A successful CI is not Phase A closure, Stage-0/Stage-1 acceptance, Task 027 authorization or proof of full compatibility.
- **Exclusions:** no production/source/build/test/workflow edits, no local compile, no Release signing/publishing, no additional CI run, no Phase B migration or Task 027.
- **Next:** after committing this registration, fully reread both required lists from the new HEAD, then fast-forward-push and observe the one push-triggered GitHub run.


### 4.27.153 Task 026BP result — one-time GitHub-hosted Android CI retry (2026-11-28)

- **Status:** the single authorized GitHub Actions run completed successfully. Run #3680 / ID `46040803723`, attempt 1, event `push`, branch `integration/legado-upstream-runtime`, workflow `.github/workflows/android-build.yml`; run URL: https://github.com/xkszds/badcat-legado-client/actions/runs/46040803723. Exact run commit SHA: `16468b277a9638b58be09caa5e9c7328806f9ea8`; GitHub commit tree SHA: `f5416451a5d81e3cec69f56492d4279350bc9172`. Run-level status/conclusion: `completed / success`; Job `assemble-debug` ID `140647754309`: `completed / success`; all 53 returned steps completed successfully, no skipped steps and no step conclusion failures.
- **Server/GitHub snapshot identity:** server integration branch immediately before this result-only documentation edit was clean at `891429210c29e34f016123c36fa460b6780b91e4`, tree `f5416451a5d81e3cec69f56492d4279350bc9172`, clean worktree. GitHub run commit `16468b277a9638b58be09caa5e9c7328806f9ea8` has the same exact tree, but is a separate Git commit (`sync integration snapshot 8914292`, parent `288d14f178bc807f7729711a77dad0611f487b07`); do not conflate the two commit SHAs or claim identical ancestry. No force-push/reset/rebase or second CI run was performed.
- **Pinned source / build:** fixed Legado SHA verification passed; JDK 21, Android SDK/platform/build-tools setup and Gradle setup passed. Runtime model contract tests, JS API inventory/dependency closure generation, Rhino artifact verification, Android runtime classpath RuleAnalyzer verification, G2d stage-1 compiler probe and transient Maven 429 classification all completed successfully.
- **Unit tests:** uploaded JUnit reports contain 42 suites / 338 tests, 0 failures, 0 errors and 0 skipped. This is the exact uploaded report set, not proof of complete upstream behavior parity.
- **Android instrumentation:** API 28 and API 35 each uploaded RuleAnalyzer instrumentation reports with 5 tests, 0 failures/errors/skips. Both WebView provider reports recorded successful String/Number/Null/Undefined overload observations selecting `INT`; API 28 provider Chrome 69.0.3497.100, API 35 provider Android WebView 124.0.6367.219. API 28/35 CookieManager/WebView instrumentation steps completed successfully.
- **APK / DEX:** `:app:assembleDebug` passed and Debug APK artifact ID `15221176066` (`badcat-legado-debug`) was downloaded and independently hashed. APK size 31,991,966 bytes; SHA-256 `65507bdfc3d12bebffb03d07e93ed4f40835a5be1125b20581b89b1c6b7db0d9`. DEX evidence artifact ID `15221196016`; report status `pass`, 14 DEX files inspected, defined class `io.legado.app.model.analyzeRule.RuleAnalyzer`, extracted smali 61,707 bytes. This establishes the class definition in this Debug APK and the workflow's defined-only check, not complete Legado compatibility or Release/R8 retention.
- **Real-source smoke — distinguish best-effort layers:** imported Nyasama collection probe reported 3/5 named sources with usable search results. Its script exited 1 due to two empty-result cases, but the workflow step is explicitly `continue-on-error: true`; the job's green conclusion must not hide this partial result. Five additional enabled endpoints were sampled: two returned non-empty HTTP 200 bodies, while other attempts included 404, redirect-loop and invalid-URL errors; non-empty bodies were not treated as parsed book results. Public repository probe self-test for multi-class CSS passed; four curated collections contained 267, 714, 48 and 22 entries; bounded endpoint sweep attempted 14 GETs and got 8 non-empty HTTP 200 responses. Static POST-source probe attempted 0 requests because all candidate hosts were in the pre-existing four-source user pause set; the pause was respected.
- **Real-source E2E — external Python smoke only, not Android Runtime E2E:** workflow step labelled imported Feisuzhong executed `.github/scripts/live-bixiange-reading-smoke.py`; Bixiange GBK POST search → detail → TOC AJAX page → chapter content passed (114 TOC pages, 2,884 content characters). Maintained Pinshuzhai search → detail → TOC → content passed (1,650 chapters; first chapter 3,116 characters). Both reports are external Python/HTTP smoke evidence and must not be described as Android-app execution or complete source compatibility.
- **Artifacts:** Debug APK artifact `15221176066`; DEX class-definition evidence `15221196016`; unit reports `15220746567`; API28 RuleAnalyzer `15221045834`; API35 RuleAnalyzer `15220886455`; API28 WebView provider report `15220596286`; API35 WebView provider report `15220551839`; JVM ABI `15220751507`; Nyasama/public-source smoke report `15220677151`; Pinshuzhai E2E report `15220921833`. Downloaded APK SHA-256 is recorded above; supporting report artifacts were downloaded and inspected.
- **Limits / disposition:** this is a successful one-time Debug CI snapshot only. No Release build/signing/publishing, no Android physical-device install/acceptance, no full fixed-SHA API/behavior differential closure, no complete multi-type Android Runtime E2E, no UI parity review, no five-domain single-source-of-truth/migration acceptance, and no full license/notice/SBOM/reproducible-native-build acceptance. Phase A remains open; Stage-0 remains `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**.
- **Boundary:** no local App compile retry, no production/source/build/test/workflow edits, no Release signing/publishing and no second GitHub CI run. This result record changes only this overview.
- **Next:** preserve the exact APK/report evidence; continue only independently preregistered Phase-A closure work. Do not treat this green CI or the two external Python source smokes as permission to start Stage-1/Task 027 or declare compatibility complete.

### 4.27.154 Task 026BQ preregistration — create next CI volume and audit run #3680 (2026-11-28)

- **Task ID:** `R3-S0-T026-CI-3600-3799-RUN-3680-AUDIT-026BQ`; registered / not started. Start HEAD `a6f944022ec3ac03ba7ba6a9110ee2938fef1c58`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026BP produced the first newly confirmed integration-branch CI after the prior volume's #3467. Run #3680 is outside `CI-3400-3599-AUDIT.md`; the existing 200-number volume rule requires the next non-overlapping volume `CI-3600-3799-AUDIT.md`.
- **Goal:** create the 19th 200-number CI ledger and audit the already completed run #3680 using the exact run/job/step/log/JUnit/emulator/APK/DEX/source-smoke evidence already retrieved for Task 026BP. This is bookkeeping and evidence reconciliation only; do not repeat network retrieval unless a specific evidence gap is found.
- **Allowed tracked files:** `docs/required/CI-3600-3799-AUDIT.md` (new) and this overview only. No source, workflow, test, build, manifest, product or historical ledger edits.
- **Required:** register #3680 exactly once with Run ID `46040803723`, Job ID `140647754309`, exact run SHA `16468b277a9638b58be09caa5e9c7328806f9ea8`, event/branch/time/conclusion; enumerate all 53 returned steps and conclusions; distinguish successful JUnit/API28/API35/Debug APK/DEX gates from best-effort source probes; explicitly record the Nyasama script's exit 1 hidden by `continue-on-error`, 3/5 named-source result, public-source endpoint counts and four paused hosts; classify Bixiange/Pinshuzhai as external Python smoke rather than Android Runtime E2E; list artifact IDs and APK SHA-256; preserve same-tree/different-commit distinction between server `891429...` and GitHub run `16468...`.
- **Reuse:** Task 026BP result §4.27.153, exact downloaded APK/DEX/JUnit/WebView/RuleAnalyzer/smoke artifacts and run logs. Do not repeat CI polling, dispatch, rerun, local compile or artifact download unless a hash/report gap blocks the ledger.
- **Exclusions:** no new CI run/dispatch/rerun, no integration-branch push, no local build/test, no Stage-1/Task 027, no claim of full Legado compatibility, no Release acceptance. A separate docs-only sync branch may mirror the final ledger and overview without triggering the integration workflow.
- **Acceptance:** a non-overlapping #3600–#3799 volume with #3680 recorded once, every step and partial smoke limitation accurately classified, run/job/exact SHA and artifact evidence cross-checked, totals updated, and final files reread. The run is one terminal success in the new volume; do not invent missing CI numbers.
- **Next:** after this registration commit, reread Master Workflow and Runtime Overview from the new HEAD, then create the #3600–#3799 ledger and write back its index/state.

### 4.27.155 Task 026BQ scope amendment — 81 actual runs found in #3600–#3680 (2026-11-28)

- **Amendment HEAD:** `4885c8f7ec6f27cc9413f79b986340100f48d0cb`; same integration branch and fixed Legado SHA as Task 026BQ.
- **Discovery correction:** a branch-filtered GitHub Actions listing (`per_page=100`) returned 81 actual runs across the full contiguous range #3600–#3680, not only #3680. There are no missing run numbers in this interval: 69 completed/success and 12 completed/failure; no pending/in-progress/cancelled runs were returned. Run #3680 is the newest and is already detailed in Task 026BP.
- **Amended goal:** Task 026BQ must audit all 81 actual integration-branch runs #3600–#3680 exactly once, not just #3680. Build the 200-number index with every Run ID, Job ID, exact SHA, created time, event, status/conclusion and detail reference; inspect each run's job/steps, and inspect failure logs for all 12 failed runs. Reuse already verified run #3680 evidence from §4.27.153; do not repeat its CI/artifact downloads.
- **Allowed files / exclusions:** unchanged from §4.27.154. Only the new `CI-3600-3799-AUDIT.md` and this overview may change; no CI rerun/dispatch, no build/test, no integration push, no source/workflow edits.
- **Acceptance:** all 81 rows have unique Run IDs and exact SHA; job/step evidence is reconciled for all runs; all 12 failure causes are supported by logs and their downstream skipped/unexecuted scope is explicit; totals are 81 actual / 69 success / 12 failure / 0 pending; no missing numbers are invented.


### 4.27.156 Task 026BQ result — 200-number CI volume #3600–#3799 established (2026-11-28)

- **Status:** completed for the currently discoverable run set; the 200-number volume remains open for future runs. Registration HEAD `4885c8f7ec6f27cc9413f79b986340100f48d0cb`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Deliverable:** `docs/required/CI-3600-3799-AUDIT.md`, SHA-256 `38344ba12c6354b4798c2a1991f2c2f299557820db1db0d7f034727cc816f4ae`.
- **Discovery:** the branch-filtered GitHub Actions listing returned 81 actual runs #3600–#3680, contiguous with no missing run numbers. 69 run conclusions are `success`; 12 are `failure`; 0 queued/in-progress/cancelled. No #3681–#3799 run was returned at audit time.
- **Identity coverage:** all 81 rows include Run ID, Job ID, full exact workflow HEAD SHA, UTC creation timestamp and run conclusion. Each run's job endpoint was queried; all have one `assemble-debug` job and 53 returned steps. The ledger records the successful-run 53/53 outcome and each failed run's exact failed/skipped step set.
- **Failure-step coverage:** #3613/#3653/#3674 have 22 success, 9 failure and 22 skipped steps; #3617/#3624/#3628/#3633/#3634/#3635/#3657/#3662/#3671 have 48 success, one failure and four skipped steps. Failed-run logs were retrieved and inspected.
- **Run #3680:** reuses the exact CI/APK/DEX/JUnit/API28/API35/WebView/source-smoke evidence already recorded in §4.27.153; no CI rerun, dispatch, local compile or artifact redownload was performed. The #3680 artifact IDs and APK SHA-256 are copied into the new ledger for lookup.
- **Boundaries:** ledger creation is documentation-only. No product source, tests, workflow, build files, APK, CI, or integration branch push were changed/performed. Successful Debug CI is not Release/device/product acceptance; external Python source smokes are not Android Runtime E2E.
- **Disposition:** Stage-0 remains `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**.
- **Next:** when a new real integration-branch workflow appears in #3681–#3799, add its exact Run/Job/Step/log/artifact evidence to this volume without rerunning existing entries. Do not close the 200-number volume until the range is checked again.

### 4.27.157 Task 026BR preregistration — exact Android NDK 28.1.13356709 zlib source provenance (2026-11-28)

- **Task ID:** `R3-S0-T026-PHASE-A-NDK-ZLIB-SOURCE-PROVENANCE-026BR`; registered / not started. Start HEAD `ae4ec2c746eedcd00a62c424cb346ee8bac53075`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Authorization:** the user's explicit instruction to proceed with Phase A authorizes this next open Phase-A provenance gate. This registration expands the earlier GitHub-only 026BN evidence boundary solely to official Android NDK/AOSP source and release metadata; it does not authorize downloading the NDK binary package.
- **Trigger:** 026BN/026BO establish that the native wrapper links Android NDK `libz.a` and pins NDK `28.1.13356709`, but exact zlib source revision, license and notice remain `NOASSERTION` / `NOT ESTABLISHED`.
- **Goal:** establish a defensible immutable evidence chain from the exact NDK package revision `28.1.13356709` to the zlib source revision actually used to build its `libz.a`, then classify the exact license/notice. If official release metadata cannot establish that chain, preserve the unresolved result; do not substitute the current AOSP zlib head or infer provenance from ABI/symbols.
- **Allowed source endpoints:** official Android NDK release/package metadata and official Android Open Source Project manifest/source repositories only (including `android.googlesource.com` and official `android/ndk` GitHub metadata where directly relevant). No general web search, third-party mirrors, unrelated repositories, or unofficial package indexes.
- **Allowed tracked files:** this overview only. Downloaded source/manifest excerpts, evidence matrices, input manifests, reports and checksums stay under `/tmp/task026br-ndk-zlib-provenance/`. Existing source, build and license evidence is read-only.
- **Required:** identify the exact NDK release/package metadata and immutable package build/manifest identity; trace the NDK build manifest or release recipe to the exact `external/zlib` source commit/tree; verify source blob/tree identities; inspect the exact zlib LICENSE/COPYING and file-level notices; record the source-to-NDK relationship confidence and all missing links; hash every input/output and produce a concise evidence report.
- **Stop conditions:** if official metadata does not map NDK `28.1.13356709` to an immutable zlib source revision, stop and record `NOT ESTABLISHED`; do not guess based on date proximity, current AOSP HEAD, symbols, or a different NDK release. Do not download the NDK binary package to reverse-engineer it under this task.
- **Exclusions:** no NDK package/binary download or installation; no Gradle/dependency resolution/build/compiler/test/CI/DEX/R8/APK/device/native rebuild; no cache mutation; no production/source/build/manifest/packaging/notice/license edits; no legal opinion; no complete-SBOM or binary-reproducibility claim; no App compile retry; no Phase B migration, Task 027 or Stage-1.
- **Acceptance:** an immutable NDK-release-to-zlib-source evidence chain with exact source/license/notice and checksum-verifiable inputs/outputs, or an evidence-backed explicit `NOT ESTABLISHED` result with the exact missing provenance link. Commit and reread the result. Phase A remains open unless all independent mandatory gates are also met; Stage-0 remains not accepted and Stage-1 NO-GO.

### 4.27.158 Task 026BR result — NDK r28b zlib provenance remains NOT ESTABLISHED (2026-11-28)

- **Status:** completed for the bounded official-metadata/source-notice investigation; exact NDK `28.1.13356709` zlib source revision remains **NOT ESTABLISHED**. Registration HEAD `9246918e6a8010578d6c29ec1a3e902c72adebab`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Official NDK release:** `android/ndk` tag `r28b`; tag object `ada48d7aba1aa2c383bfc46578fc1ce7b4a0f0f1`, target commit `126df29c00ab5612a1d7745b80f7610183ad45ea`, tag timestamp `2025-04-17T23:39:18Z`; release ID `213738237`, published `2025-04-21T18:21:27Z`. Release metadata specifies `ndkVersion 28.1.13356709`; Linux archive metadata is 722,264,879 bytes with SHA-1 `f574d3165405bd59ffc5edaadac02689075a729f`. The release notes state `libz.a` and `libdl.a` are no longer built with LTO. No NDK archive was downloaded.
- **Release-branch manifest:** official `aosp-mirror/platform_manifest` commit `c6a4c05ce6a4f06773ecd6597144eb4145f184f3`, timestamp `2025-04-14T22:41:51Z`, pins branch `ndk-r28-release`; it pins `platform/ndk` to `f1c87f4ca16e672587f64fe186efc9b8224370ec` and `platform/prebuilts/ndk` to `35fbbcd449f03cbb515538d0572d564e9984ef13`. It has no `external/zlib` project. `platform/external/zlib` at `refs/heads/ndk-r28-release` returned 404. This manifest predates the r28b tag by three days but no official attestation links that manifest snapshot to the published r28b binary archive.
- **Prebuilt sysroot:** at `platform/prebuilts/ndk@35fbbcd449f03cbb515538d0572d564e9984ef13`, the four `libz.a` Git blob IDs are recorded in `/tmp/task026br-ndk-zlib-provenance/RESULT.md` (aarch64, arm, i686, x86_64). These are Git object IDs, not raw binary SHA-256 values; no binary was downloaded. `sysroot/usr/include/zlib.h` blob `7f7c26cffb4b5b4a70da29fd40a7a3e7b20c7020` was byte-verified and declares `ZLIB_VERSION "1.3.0.1-motley"` (1995–2023 copyright). `sysroot/NOTICE` blob `89dee48fde6bab71918b145ebd1f2a130d12a5e8` was byte-verified and contains an aggregate zlib notice labelled `1.2.12, March 27th, 2022` (1995–2022 copyright). The header/NOTICE version mismatch means the aggregate notice cannot be assigned to the exact compiled `libz.a` revision.
- **Disposition:** release metadata establishes NDK package version and the LTO note; the release-branch manifest identifies a prebuilt sysroot commit and its `libz.a` blobs; the manifest does not pin zlib source and does not attest the r28b package build relationship. Exact source commit, source-to-binary relationship and per-binary notice mapping remain `NOASSERTION / NOT ESTABLISHED`. Do not substitute current AOSP zlib HEAD or an approximate 1.2.12/1.3.0.1 commit.
- **Evidence:** `/tmp/task026br-ndk-zlib-provenance/RESULT.md` SHA-256 `db58f06419fd87cbc0cbd5c390e2de88c7466835534be89f7c7731038275ab3b`; `INPUTS.sha256` SHA-256 `81eaab2cbb8736a56c488c4eb3ad0e5a8e7aa7a8a717f0534e065c17ba69225b`; `OUTPUT.sha256` covers both result and input manifest. All 23 input file checks and both output checks passed. The exact zlib.h and NOTICE Git blob IDs were independently reproduced with `git hash-object`.
- **Boundary:** read-only official GitHub API/Gitiles metadata and text retrieval; no NDK package/binary download/install, no build/Gradle/dependency resolution/test/CI/DEX/R8/APK/device/native rebuild, no cache mutation, no production/source/build/manifest/packaging/notice/license changes, no App compile retry, no Phase B migration/Task 027/Stage-1.
- **Disposition:** Phase A remains open; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**. Next independent Phase-A gates remain AAR/APK notice/package closure and the Runtime-only exact-variant/compile proof on a clean higher-capacity runner; each requires its own preregistration and must not reuse this provenance result as binary-source proof.

### 4.27.159 Task 026BS preregistration — existing AAR/Debug APK license-notice packaging closure (2026-11-28)

- **Task ID:** `R3-S0-T026-PHASE-A-AAR-APK-LICENSE-NOTICE-PACKAGING-CLOSURE-026BS`; registered / not started. Start HEAD `6c19361f9f044b1d781c21036349083f3f4a1713`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** 026BO records AAR/APK LICENSE/COPYING/NOTICE packaging as `NOT ESTABLISHED`; 026BP/#3680 provides an already-downloaded Debug APK artifact ID `15221176066`, size 31,991,966 bytes, SHA-256 `65507bdfc3d12bebffb03d07e93ed4f40835a5be1125b20581b89b1c6b7db0d9`. 026BK/026BL/026BM/026BN/026BO contain prior AAR/native-source/license inventories.
- **Goal:** establish, using only existing local artifacts and prior checksum-verified evidence, which LICENSE/COPYING/NOTICE/third-party notice files are physically present in the exact cached AAR and #3680 Debug APK; record archive paths, byte sizes, SHA-256 values, component attribution where evidence supports it, and whether the AAR notices survive into the APK. Distinguish source license declarations from files actually packaged for redistribution.
- **Reuse:** read existing `/tmp/task026bk-repro-packaging/`, `/tmp/task026bl-libarchive-provenance/`, `/tmp/task026bm-libarchive-source-provenance/`, `/tmp/task026bn-libarchive-license-coverage/`, `/tmp/task026bo-spdx-libarchive-reconciliation/`, `/tmp/task026bj-spdx-partial-sbom/` and prior #3680 artifact evidence where present. Preserve all prior evidence unchanged; do not repeat source scans or native license analysis already closed in those tasks.
- **Allowed tracked files:** this overview only. New inventory, extraction manifests, per-entry hashes and result/checksum reports stay under `/tmp/task026bs-license-packaging/`. Existing AAR/APK bytes and prior evidence are read-only.
- **Required:** verify exact artifact identity before inspecting; enumerate notice/license files in the AAR and APK (including case/path variants and nested archives where already present); hash extracted notice files; map each notice to source/component only when prior evidence supports it; report missing, dropped, aggregate, duplicated or mismatched notices; reconcile the outcome against the existing SPDX partial without inventing binary/source links.
- **Stop conditions:** if the exact cached AAR or already-downloaded #3680 APK bytes are unavailable, stop for that artifact and record `NOT AVAILABLE FROM EXISTING EVIDENCE`; do not re-download from GitHub, resolve dependencies, or substitute a different build. If a notice cannot be attributed, keep attribution `NOASSERTION`.
- **Exclusions:** no network/download/artifact redownload, no Gradle/dependency/variant resolution, build/compiler/test/CI/DEX/R8/APK/device/native rebuild, no cache mutation, no production/source/test/build/manifest/packaging/notice/license changes, no legal opinion, no complete-SBOM claim, no App compile retry under §24.119, no Phase B migration/Task 027/Stage-1.
- **Acceptance:** a checksum-verified inventory of existing AAR and APK notice payloads, or explicit per-artifact `NOT AVAILABLE FROM EXISTING EVIDENCE`; clearly state whether package notice closure is accepted. Phase A remains open until every independent mandatory gate is met; Stage-0 remains not accepted and Stage-1 NO-GO.

### 4.27.160 Task 026BS result — AAR notice absent; #3680 APK bytes unavailable locally (2026-11-28)

- **Status:** complete for the exact cached AAR and local APK availability check; overall AAR/APK notice package closure remains **NOT ESTABLISHED**. Registration HEAD `b5c1f1895ed55d363806dabae936759e8a1e1918`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Exact AAR:** `me.zhanghai.android.libarchive:library:1.1.6`, cached size 3,980,193 bytes, SHA-256 `06d97a37872a9574ceb2bf94a3ad8dc38fcc89a60f2424067b20eb5efaa62189`, SHA-1 `cccf06cbecc843fd0553e82178c7c443a1128ff6`; exact SHA matches 026BK/026BL. `unzip -t` passed. All 14 AAR entries and nested `classes.jar` entries were scanned for case-insensitive LICENSE/LICENCE/COPYING/COPYRIGHT/NOTICE/third-party/legal names: zero matches. `classes.jar` contains wrapper classes only and no META-INF license/notice. The AAR physically contains no LICENSE/COPYING/NOTICE/third-party notice payload.
- **License declaration boundary:** the external POM declares Apache-2.0 (POM SHA-256 `0dff81146a55cf3cafeb2dba7c75ac4e1addf42b500b613f524fceaf180982d8`); module metadata SHA-256 `daee93ccfc998c5b521a35b2935856d6d5409d66486fd58d10a79b74c3ab05a4`. The generated AndroidManifest's Google LLC Apache header applies only to that file. Neither is a packaged third-party notice or proof that the four embedded native ELF payloads are Apache-2.0. Source-side 026BN/026BO notices remain distinct from actual archive contents. AAR notice packaging is **NOT ACCEPTED**.
- **#3680 APK:** known CI identity remains Run ID `46040803723`, artifact ID `15221176066`, size 31,991,966 bytes, SHA-256 `65507bdfc3d12bebffb03d07e93ed4f40835a5be1125b20581b89b1c6b7db0d9`. No local APK under `/tmp` or `/root/stage0-runner` matches that SHA. The only same-size local APK is SHA-256 `23fe1e5731d6f448abeccbcfe56ce8c87946e22e6d1fd33103f0fa1bc3a21241`, from historical Run ID `45600808333` / HEAD `288d14f178bc807f7729711a77dad0611f487b07`; it is not #3680 and was not substituted. Other local APKs also have different hashes. No artifact was re-downloaded. Therefore #3680 APK notice contents and AAR-to-APK notice propagation are **NOT AVAILABLE FROM EXISTING EVIDENCE**.
- **Historical evidence caution:** 026BJ's older Task 018 APK notice inventory belongs to another source commit and is not transferred to #3680. Do not infer current APK packaging from it.
- **Evidence:** `/tmp/task026bs-license-packaging/RESULT.md` SHA-256 `6f7a179e110b8e0a6cf285115a17ddf037cbd5bc703e259a79f47bf9c2aca8a6`; `INPUTS.sha256` SHA-256 `f76d8d441d4c3a9f4db438a83171b70e9e82c72614ab39ad7e676cf7fbb9f2e8`; `OUTPUT.sha256` covers both. All 14 input checks and both output checks passed. AAR identity was independently re-hashed; nested archive notice scan returned zero matches.
- **Boundary:** read-only existing AAR, prior AAR evidence and local APK identity checks only. No network/download/artifact redownload, Gradle/dependency resolution, build/compiler/test/CI/DEX/R8/APK/device/native rebuild, cache mutation, production/source/test/build/manifest/packaging/notice/license edits or legal opinion. No App compile retry under §24.119.
- **Disposition:** AAR notice package **NOT ACCEPTED**; #3680 APK notice package **NOT AVAILABLE FROM EXISTING EVIDENCE**; overall AAR/APK notice closure **NOT ESTABLISHED**. Phase A remains open; Stage-0 `in_progress / not accepted`; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full Legado compatibility **NOT ESTABLISHED**. The remaining exact-variant/Runtime-only compile proof still requires a clean higher-capacity runner and its own authorization; no new CI or local compile is implied by this result.

### 4.27.161 Task 026BT preregistration — isolated Runtime-only exact-variant compile proof (2026-11-28)

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME-ONLY-EXACT-VARIANT-COMPILE-PROOF-026BT`; registered / not started. Start HEAD `df74e6669cd42f2f6e9017a43a6cef5479ccc41f`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Authorization:** the user's “继续” response to the direct request for one additional GitHub Actions validation authorizes exactly one isolated Runtime-only hosted-runner run; it does not authorize another App compile, broad Android CI, Release/APK build or second run.
- **Branch plan:** integration branch is diverged from GitHub (server 149 unique commits, GitHub 1 unique commit). Leave both refs untouched. Create and push only a new branch `runtime-proof/026BT` from the exact registered server snapshot; verify the remote branch is absent first; never force-push or rewrite history.
- **Allowed tracked files:** this overview, `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`, and one dedicated workflow `.github/workflows/runtime-variant-compile-proof.yml`.
- **Goal / scope:** resolve exact `:legado-runtime` Debug and Release compile classpaths and compile its Debug and Release variants plus Debug unit-test compile task on GitHub-hosted Linux. Before Gradle, require measured runner capacity of at least 8 GiB RAM and 4 vCPU; otherwise stop without Gradle. Verify fixed Legado SHA `330e606c4d57e08adc056ff8b7a4132c784da9a`; capture exact toolchain, compile logs and dependency reports; hash outputs.
- **Exclusions:** no integration-branch push; no App, integration-contract or legado-runtime-poc compile unless a direct dependency makes it unavoidable (then stop); no `:app:assembleDebug`, existing broad `android-build.yml`, APK/DEX/R8/emulator/device/live-source tasks, product/Gradle/source/test/manifest/packaging/license/notice/UI/Reader/schema/database edits, Phase B migration, Task 027 or Stage-1.
- **Retry limit / acceptance:** exactly one push-triggered run, no rerun or failed-job retry. Accept only if runner threshold is met, exact pinned source is verified, all registered Runtime-only variants/test compile tasks and classpath resolutions pass, and logs/reports are checksum-verified. This does not establish App integration or full Legado compatibility.
- **Next:** after this registration commit, reread both required lists; inspect exact module tasks and action pins; create/review the dedicated workflow; push only the new branch. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED.

### 4.27.162 Task 026BT scope amendment — Runtime-only task graph and dedicated workflow

- Static module inspection confirms `:legado-runtime` is an Android library with compileSdk 36, minSdk 26 and Java/Kotlin 21. Direct dependencies are Gson 2.14.0, AndroidX Annotation 1.10.0 and JUnit 4.13.2; there is no direct project dependency on App, integration-contract or legado-runtime-poc. Three host UI model source files plus eight explicitly selected pinned upstream rule/Gson source files compile in Debug/Release; two unit-test source files cover those model contracts.
- New workflow `.github/workflows/runtime-variant-compile-proof.yml` is dedicated to push on `runtime-proof/026BT`. It measures effective/cgroup/available RAM and vCPU before Gradle, requires >=8 GiB effective and available RAM plus >=4 vCPU, verifies exact source/submodule, uses JDK 21 / Gradle 8.14.4 / Android 36, disables Gradle cache restore/write, resolves Debug/Release/DebugUnitTest compile classpaths, compiles only `:legado-runtime:compileDebugKotlin`, `:legado-runtime:compileReleaseKotlin`, `:legado-runtime:compileDebugUnitTestKotlin`, checks no out-of-scope module task executed, hashes class outputs and uploads logs even on failure.
- Immutable action pins verified from v4 tags: checkout `11d5960a326750d5838078e36cf38b85af677262`; setup-java `cf277c60eb25467037889841efdb72551f06f6c3`; setup-gradle `ed408507eac070d1f99cc633dbcf757c94c7933a`; upload-artifact `ea165f8d65b6e75b540449e92b4886f43607fa02`. setup-gradle metadata confirms `cache-disabled` support.
- Registration commit: `ed5ddb1661fde90aea6c67edd64df041b66fecd0`. Final workflow commit SHA, after this allowed workflow/docs-only update, will be the exact CI identity. Verify no product/source/Gradle/test files or upstream gitlink changed from registration before pushing.
- **Status:** workflow authored and statically validated (YAML parse, seven embedded Bash blocks, all action pins); no Gradle, dependency resolution, compile, tests or CI have run. Local host is undersized and remains untouched. New branch absence must be checked before normal non-force push. Integration/main refs remain unchanged.

### 4.27.163 Task 026BT result — GitHub workflow failed before runner/job creation

- **GitHub validation ref:** `runtime-proof/026BT`, created from GitHub integration base `16468b277a9638b58be09caa5e9c7328806f9ea8`. Workflow commit `12ad4a1c13b2a4719ad81676ec9d6eba5e29dc19`; GitHub tree `c2d10aff45fc7b929ec41a2f5798fa1b620fb66a`; workflow blob SHA `c41bfe1ad9786c22ed8c1c19513319e1b98675f0`, matching the server file. The server normal Git HTTPS push stalled and was terminated; the validation ref/file were created via the GitHub connection.
- **Source snapshot parity:** server task commit `ba6da76150277d444432b4baa4b7706cf597bfcd` differs from GitHub integration base only in four documentation/workflow paths. A local read-only diff check over product/source modules, Gradle build/settings, tests and upstream submodule passed; both trees pin Legado gitlink `330e606c4d57e08adc056ff8b7a4132c784da9a`. Product/source/build/test/submodule inputs used by the run are identical, but the complete Git tree/commit is not.
- **Run:** #1 / ID `46061209130`, attempt 1, push event, branch `runtime-proof/026BT`, exact SHA `12ad4a1c13b2a4719ad81676ec9d6eba5e29dc19`, completed / failure. URL: https://github.com/xkszds/badcat-legado-client/actions/runs/46061209130.
- **Evidence:** jobs endpoint `total_count=0`; no Job ID or Step; check-runs `total_count=0`; logs endpoint HTTP 404; no billable runner time; no capacity report, Gradle/dependency resolution, compiler log or artifact. Failure is classified **workflow-level before job creation; cause UNKNOWN / NOT ESTABLISHED**. It is not a source compile failure or a runner-capacity failure.
- **Retry:** the single Task 026BT run authorization is consumed. No rerun or second dispatch. Any correction followed by another run needs a new preregistered task and new explicit authorization.
- **Disposition:** Runtime Debug/Release/Debug-unit-test compile proof **NOT ESTABLISHED**. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.164 Task 026BU preregistration — fix invalid runner context in dedicated workflow

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME-WORKFLOW-CONTEXT-FIX-026BU`; registered / not started. Start HEAD `5d63641a10101877ad7f84f9d67c4a8708255b5e`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Trigger:** Task 026BT run #46061209130 failed before job creation. GitHub's context table excludes `runner` from `jobs.<job_id>.env`, but the workflow used `${{ runner.temp }}` there; `github` is allowed. This is a confirmed workflow configuration defect and likely pre-job failure cause; the run has no job logs, so no direct GitHub diagnostic is available.
- **Goal:** change only job-level `GRADLE_USER_HOME` to `${{ github.workspace }}/.gradle-user-home`, preserving isolated Gradle cache behavior.
- **Allowed files:** dedicated workflow, audit and this overview only. No source/product/build/test changes.
- **Validation:** GitHub context-table verification, YAML parse, seven embedded Bash syntax checks, immutable action-pin checks, `git diff --check`, exact upstream SHA and unchanged product/source/Gradle/test/submodule paths.
- **Exclusions:** no push/update to validation/integration/main refs, no CI dispatch/rerun/second run, no Gradle/dependency resolution/compile/test/APK/DEX/R8/device work.
- **Next:** commit and reread both lists, then stop. Another run requires a separate preregistered task and new explicit authorization. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED.

### 4.27.165 Task 026BU result — invalid runner context corrected locally; no CI retriggered

- Changed only job-level `GRADLE_USER_HOME` from `${{ runner.temp }}` (not allowed in `jobs.<job_id>.env`) to `${{ github.workspace }}/.gradle-user-home` (allowed there by GitHub's context availability table).
- Static checks: YAML parse PASS; 7/7 embedded Bash blocks pass `bash -n`; all four immutable action pins remain valid; branch trigger unchanged; `runner.temp` absent; `git diff --check` PASS.
- Only changed path is `.github/workflows/runtime-variant-compile-proof.yml`; product/source/Gradle/test paths and Legado submodule unchanged. Fixed Legado SHA remains `330e606c4d57e08adc056ff8b7a4132c784da9a`. Corrected workflow blob SHA-1: `4f82f36fe8772f97819785c212286e1d8903fd59`.
- No GitHub push/update, dispatch, rerun, Gradle, dependency resolution, compile, test, artifact or runner execution. GitHub branch still has the previous workflow; its single run #46061209130 remains failed before job creation.
- **Status:** local static fix complete; Runtime compile proof **NOT ESTABLISHED**. A new preregistered task and explicit authorization are required before syncing this correction to the validation branch and triggering another run. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED.


### 4.27.166 Task 026BV preregistration — one corrected Runtime-only GitHub validation attempt

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME-WORKFLOW-RETRY-026BV`; registered / not started. Start HEAD `3fbbef4156f238eda5b5fd62024fe9f2facac49b`; branch `integration/legado-upstream-runtime`; fixed Legado SHA `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Authorization:** the user's “继续” response to the direct request to synchronize the corrected workflow and start one more GitHub Actions run authorizes exactly one update/run on `runtime-proof/026BT`. No rerun or second run is authorized.
- **Remote scope:** update only `.github/workflows/runtime-variant-compile-proof.yml` on the existing GitHub validation branch, using the fetched current blob SHA; do not modify integration/main or push the diverged server integration history. Exactly one Contents update/push event; no manual dispatch.
- **Workflow gate/scope:** corrected `github.workspace` job env; before Gradle require >=8 GiB effective and available RAM plus >=4 vCPU. If capacity is insufficient, stop before Gradle. Otherwise resolve the three Runtime compile classpaths and execute only `:legado-runtime:compileDebugKotlin`, `:legado-runtime:compileReleaseKotlin`, `:legado-runtime:compileDebugUnitTestKotlin`; never compile App or unrelated modules.
- **Allowed server files:** this overview and the architecture audit for registration/result only. Remote update touches only the dedicated workflow. No production/source/Gradle/dependency/test/UI/Reader/schema/packaging/license changes.
- **Acceptance/evidence:** exactly one new run, exact SHA, job/step, capacity report, Gradle logs, dependency reports, artifact ID and hashes recorded. If workflow fails before job creation or capacity gate fails, capture evidence and stop.
- **Exclusions/retry:** no App/broad CI/APK/DEX/R8/device/live-source, no integration/main update, no force-push/reset/rebase, no rerun/failed-job retry/second dispatch or update. Any further attempt requires a new preregistered task and explicit authorization.
- **Status:** Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. This Runtime-only compile proof cannot independently close license/provenance/dependency/ABI/data-owner gates.


### 4.27.167 Task 026BV result — one failed pre-job run; no Runtime compile evidence

- Registration commit: `5193b5b072e4dff67746c40dd4230efe1fbfde96`; Master and Runtime Overview reread from that HEAD before the remote action.
- Updated only the dedicated workflow on GitHub branch `runtime-proof/026BT`; remote commit `cd56213eb1fb50dc68a7a5f0d514ce93db71cd3a`, parent `12ad4a1c13b2a4719ad81676ec9d6eba5e29dc19`; blob `147593e6de7358ac73d5f5af7f9c9b020714d591`.
- **Payload defect:** file-read response wrapper text was accidentally included in the remote workflow content: a `[Reading 195 lines ...]` line near the top and an `[executed on device: ...]` footer at the end. The remote YAML is contaminated. The server-local corrected workflow remains clean; no source/build files were changed.
- Run #2 / ID `46062075055`, push event, exact SHA `cd56213eb1fb50dc68a7a5f0d514ce93db71cd3a`, completed/failure, attempt 1. Jobs empty, artifacts empty, logs endpoint HTTP 404, check-runs total_count 0. No runner/capacity/Gradle/dependency/compile evidence. Failure before job creation; no exact GitHub diagnostic available.
- Exactly one remote update and one run occurred. No repair update, rerun, dispatch, failed-job retry or additional CI was attempted; further work needs new explicit authorization and a new preregistered task.
- **Disposition:** Runtime variant compile proof NOT ESTABLISHED. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. The independent license/notice, NDK provenance, dependency closure, ABI/reflection and data-owner gates also remain open.


### 4.27.168 Task 026BW preregistration — retrieve exact existing #3680 APK notice evidence

- **Task ID:** `R3-S0-T026-PHASE-A-EXISTING-CI-APK-NOTICE-ARTIFACT-RETRIEVAL-026BW`; registered / not started. Start HEAD `b2c6bb06dfe3f9a3ec889f936a91b5938407d6c6`; branch `integration/legado-upstream-runtime`; fixed Legado SHA `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Trigger/target:** Task 026BS could not inspect exact #3680 APK bytes. Existing immutable target is run `46040803723`, artifact `15221176066`, APK size 31,991,966 bytes and SHA-256 `65507bdfc3d12bebffb03d07e93ed4f40835a5be1125b20581b89b1c6b7db0d9`. Do not substitute a historical same-size APK with a different hash.
- **Scope:** download only that existing artifact from GitHub; verify ZIP/APK hashes and inspect APK license/notice paths/content and AAR-to-APK notice propagation. No workflow or CI execution.
- **Allowed writes:** temporary evidence under `/tmp/task026bw-apk-notice-retrieval/`; tracked edits limited to this audit and this overview. No repository payload additions.
- **Procedure/acceptance:** reconfirm artifact/run identity, download exact artifact ID, verify embedded APK byte size/SHA, inventory every APK path and nested notice payload, hash/compare notices against existing source evidence, classify package coverage honestly, and checksum all reports. If artifact unavailable or hash mismatch, stop.
- **Exclusions:** no build, Gradle, source/product/manifest/packaging/license/notice changes, APK modification/repackaging, device work, GitHub branch mutation, workflow dispatch, CI/rerun/retry. This does not by itself accept the AAR notice package.
- **Status:** Phase A open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.


### 4.27.169 Task 026BW result — #3680 APK notice inventory and AAR native propagation

- Exact GitHub run #3680 ID `46040803723`, exact head `16468b277a9638b58be09caa5e9c7328806f9ea8`; artifact ID `15221176066`, ZIP 13,426,693 bytes, SHA-256 `c936800696e757d6b9957511a2da3af014bb0d85ef37d0efec141092e7cf677a` (matches GitHub digest). ZIP contains only `app-debug.apk`.
- Extracted APK: 31,991,966 bytes, SHA-256 `65507bdfc3d12bebffb03d07e93ed4f40835a5be1125b20581b89b1c6b7db0d9`, exact Task 026BS expected hash.
- 54 APK entries; exactly four license/notice paths: Bouncy Castle MIT `META-INF/LICENSE.md` (SHA-256 `0e01f1549c9022f406392ac2947d32223b7c2e977d21ea2f8c182fdeb4dae5fd`); AndroidX Annotation and Collection Apache-2.0 entries (both SHA-256 `809fa1ed21450f59827d1e9aec720bbc4b687434fa22283c6cb5dd82a47ab9c0`); jsoup MIT `META-INF/jsoup/LICENSE` (SHA-256 `f5d724c5818010c61bff2e177f5b6452434bc054807522bf241940bca8b1d6b1`).
- No NOTICE/COPYING/third-party path, Legado GPL license/NOTICE, HtmlUnit license/notice, or libarchive/codec/crypto/zlib notice was present. Root third-party notices and upstream license/notice files were not packaged.
- All four APK `libarchive-jni.so` payload hashes exactly match the AAR hashes from 026BL/026BO (4/4 ABI). This proves AAR native binary propagation into this APK, but not the native source/build provenance.
- **Evidence report:** `/tmp/task026bw-apk-notice-retrieval/RESULT.md`, SHA-256 `c584831c74418d0f7c99db7fd02966c3612e5d63048ec96c0d88f4abac8b3a2e`; checksum manifest `/tmp/task026bw-apk-notice-retrieval/RESULT.sha256`.
- **Result:** exact artifact and APK hashes verified; archive inventory complete; AAR native payload propagated byte-for-byte; APK notice coverage **NOT ACCEPTED / INCOMPLETE**; AAR notice package remains **NOT ACCEPTED**. The missing notices remain a Phase-A release blocker. This evidence is only for GitHub SHA `16468b277a9638b58be09caa5e9c7328806f9ea8`, not current server HEAD. No CI/build/branch update or product change.

### 4.27.170 Task 026BX preregistration — repair contaminated workflow and exactly one Runtime-only validation attempt

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME-WORKFLOW-PAYLOAD-REPAIR-026BX`; registered / not started. Start HEAD `dd71ed92a1837f0a90f7ea6b959fec18189ee6bd`; branch `integration/legado-upstream-runtime`; fixed Legado SHA `330e606c4d57e08adc056ff8b7a4132c784da9a`.
- **Authorization:** user replied with the required “先看必读清单再做继续” directly after the explicit request to authorize a new task, remote workflow repair and exactly one more Runtime-only GitHub Actions run. Scope is exactly one workflow Contents update and its one push-triggered run; no retry/rerun/second update.
- **Cause to repair:** GitHub validation branch `runtime-proof/026BT` currently contains contaminated workflow commit `cd56213eb1fb50dc68a7a5f0d514ce93db71cd3a`; its YAML payload includes the read-file wrapper prefix and device footer. Clean authoritative workflow remains on the server at this registration snapshot.
- **Allowed changes:** this overview and the Stage-0 audit for registration/result only; one remote path `.github/workflows/runtime-variant-compile-proof.yml` on `runtime-proof/026BT`. No integration/main update or server push.
- **Procedure:** freshly fetch and compare validation branch HEAD/file blob; extract the clean server file as raw bytes (e.g. base64 payload only, decoded and hash-checked); statically validate YAML, seven embedded Bash blocks, four immutable action pins, push filter, capacity preflight and scope; update via exact current blob SHA only if identities match; find the resulting run by exact commit SHA and inspect jobs/logs/artifacts. Do not trigger a separate dispatch.
- **Compile boundary:** if the job is created and runner meets >=8 GiB effective and available RAM plus >=4 vCPU, execute only `:legado-runtime:compileDebugKotlin`, `:legado-runtime:compileReleaseKotlin`, `:legado-runtime:compileDebugUnitTestKotlin` and their registered Runtime compile-classpath reports. No App compile or APK build.
- **Stop/retry:** exactly one Contents update and one push-triggered run. If remote identity differs, stop before update. If no job, undersized runner, or failure, record exact evidence and stop. No rerun, failed-job retry, second update/push/dispatch, force-push/reset/rebase. Another attempt requires a new preregistered task and explicit authorization.
- **Exclusions:** no source/product/Gradle/dependency/test/manifest/packaging/license/notice/UI/Reader/schema/database changes; no server build, broad CI, APK/DEX/R8/device/live-source, integration/main ref update, Phase B, Task 027 or Stage-1.
- **Status:** Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. Runtime-only compile evidence, if successful, does not close other Phase-A gates.

### 4.27.171 Task 026BX result — remote workflow payload repaired; one hosted run stopped at source identity verification

- **Remote update:** existing validation branch `runtime-proof/026BT` was confirmed at `cd56213eb1fb50dc68a7a5f0d514ce93db71cd3a`; contaminated workflow blob `147593e6de7358ac73d5f5af7f9c9b020714d591`. Extracted only the raw server file body, excluding Desktop Commander wrapper prefix/footer. One Contents update changed only the dedicated workflow. New commit `af0b9ae4e009f9a9d283d94abc8d1cab02e2eb5d`; parent `cd56213eb1fb50dc68a7a5f0d514ce93db71cd3a`; new blob `f61030f957e23385a39ca4c02f5df60cec412006`. Remote file reread confirms clean YAML without wrapper markers or `runner.temp`.
- **Static validation:** YAML parse PASS; 7/7 embedded Bash syntax PASS; 4/4 immutable action pins PASS; branch push filter unchanged; `github.workspace` job env; all 3 Runtime task names and 8 GiB/4 vCPU gate present; `git diff --check` PASS.
- **Run identity:** GitHub Actions #3 / ID `46063076479`, attempt 1, push event, branch `runtime-proof/026BT`, exact SHA `af0b9ae4e009f9a9d283d94abc8d1cab02e2eb5d`, completed/failure. Job ID `140721768385`; run URL https://github.com/xkszds/badcat-legado-client/actions/runs/46063076479.
- **Capacity:** preflight **PASS**: total RAM 16,759,431,168 bytes; available RAM 15,689,674,752 bytes; effective limit 16,759,431,168 bytes; cgroup limit unlimited; 4 vCPU.
- **Execution matrix:** checkout and capacity gate success; exact source/submodule verification step failed; JDK/SDK/Gradle setup, classpath resolution, Runtime Debug/Release/DebugUnitTest compile and class hashing all skipped. No Gradle invocation, dependency resolution or compile was executed.
- **Failure boundary:** step 4 log exits 1 but does not reveal which assertion failed (HEAD, pin, LICENSE path/text or clean submodule status). Same source/pin/license/clean-status checks pass on the server, which does not establish the runner's exact failing assertion. Root cause remains UNKNOWN / NOT ESTABLISHED.
- **Artifact:** ID `15229372382`, ZIP size 336 bytes, SHA-256 `967460bb9d881050c404268d2ff4deea3a017f03d7ec710123b40c28c7d4daaa`; independently downloaded hash matches GitHub digest. Contains only 252-byte `runner-capacity.txt`; no compile output or source-identity report.
- **Authorization:** exactly one remote update and one push-triggered run consumed. No rerun, retry, dispatch or second update. Any further CI attempt requires a new task and explicit authorization.
- **Status:** workflow repair/static checks PASS; runner capacity PASS; source identity verification FAIL / exact assertion unknown; Runtime compile proof NOT ESTABLISHED. Phase A remains open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. No product/source/build/test changes and no integration/main ref update.

### 4.27.172 Task 026BY preregistration — read-only source-identity failure forensics

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-CI-SOURCE-IDENTITY-FORENSICS-026BY; registered / in progress. Start HEAD 7e5c09023fa08feb2e80646a6c7a42bae6ba81af; fixed Legado 330e606c4d57e08adc056ff8b7a4132c784da9a.
- **Trigger:** Task 026BX Run #3 / ID 46063076479 passed capacity preflight but its source identity verification step failed with exit code 1 and no assertion-specific output. Compile tasks never ran. The single-run authorization is exhausted.
- **Scope:** read-only analysis of the exact workflow block and already captured Run #3 logs/artifact; test each assertion locally against the server checkout and exact pinned submodule; evaluate whether the existing evidence uniquely identifies the failed condition.
- **Allowed writes:** this overview and architecture audit for registration/result; temporary diagnostics in /tmp/task026by-source-identity/. No product/source/workflow/build/test/dependency/manifest/packaging changes; no upstream gitlink change.
- **Prohibited:** any GitHub Contents update, push, dispatch, rerun, CI, Gradle or compile; no network retrieval. Further CI requires a new task and explicit authorization.
- **Acceptance:** assertion-by-assertion evidence with exact output and a conservative conclusion. If remote root cause remains ambiguous, explicitly close as inconclusive and keep Runtime compile proof NOT ESTABLISHED.

### 4.27.173 Task 026BY result — confirmed malformed expected upstream SHA

- **Root cause confirmed:** workflow line 77 expected literal is 330e606c4d57e08adc056ff8b7a4132c784da9a (39 hex characters), but exact submodule HEAD and parent gitlink are 330e606c4d57e08adc056ff8ab7a4132c784da9a (40 hex characters). The expected value omitted the a after ...ff8; therefore the pin assertion necessarily fails.
- **Other local assertions:** LICENSE exists PASS; GPL marker grep PASS; submodule worktree clean PASS. Badcat HEAD vs hosted GITHUB_SHA cannot be reproduced from the later server checkout, but does not explain away the independently deterministic pin assertion failure.
- **Evidence:** /tmp/task026by-source-identity/local-assertions.txt, SHA-256 67faf745d06531b2a6951a0d440d848d8ce0d3b982ab4bd3c9aad1678cb45ca5. Parent gitlink and submodule HEAD agree exactly on the 40-character pin.
- **Correction:** expected workflow literal must be exactly 330e606c4d57e08adc056ff8ab7a4132c784da9a. No workflow change or CI action was made in this read-only task. Any correction requires a separate task; remote update/CI needs fresh explicit authorization.
- **Status:** Task 026BY closed / root cause confirmed. Runtime compile proof remains NOT ESTABLISHED because Gradle never ran. Phase A open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.174 Task 026BZ preregistration — local workflow pin-literal correction only

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-WORKFLOW-PIN-LITERAL-FIX-026BZ; registered / not started. Start HEAD f50a02349f6f1ef458951b636c639d28f8e7d42c; fixed gitlink/submodule SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Cause:** Task 026BY established the workflow's expected Legado SHA has only 39 characters and differs from the exact 40-character gitlink by one omitted a.
- **Scope:** correct only the expected SHA literal in the server-local dedicated Runtime compile proof workflow; preserve all other workflow logic and scope.
- **Allowed files:** workflow, this overview and Stage-0 audit. No remote GitHub update/ref mutation.
- **Checks:** exact gitlink/submodule SHA equality; YAML and embedded Bash syntax; immutable Action pins; trigger and Runtime-only task list; memory/CPU preflight; wrapper marker absence; diff check; no product/source/build/test/dependency/manifest/packaging/upstream changes.
- **Prohibited:** GitHub Contents update, push, dispatch, rerun, CI, Gradle, dependency resolution, compile, APK or submodule changes. New hosted validation requires fresh explicit authorization.
- **Acceptance:** corrected local workflow and static checks pass; no claim of compile success.

### 4.27.175 Task 026BZ result — fixed 40-character Legado pin restored locally

- Corrected both malformed workflow constants (source assertion and emitted evidence manifest) from the 39-character value to the exact 40-character pinned SHA: 330e606c4d57e08adc056ff8ab7a4132c784da9a. Both match parent gitlink and checked-out submodule HEAD.
- Static checks: YAML parse PASS; 7/7 embedded Bash blocks pass bash -n; 4/4 immutable Action pins PASS; branch push filter remains runtime-proof/026BT; Gradle home uses github.workspace; 8 GiB/4 vCPU preflight retained; three Runtime-only tasks retained; no wrapper markers or runner.temp.
- git diff --check PASS. Only workflow source changed; no product/source/build/test/dependency/manifest/packaging/upstream gitlink changes. Corrected workflow blob SHA-1: c1817f733a55d7da835dd06ab7ae03c09f266f84.
- No GitHub remote update, push, dispatch, CI, Gradle, dependency resolution, compile or APK. Existing remote validation branch is not repaired by this local commit; Run #3 remains failed. Runtime compile proof NOT ESTABLISHED.
- Task 026BZ closed. Phase A open; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. A new hosted run needs fresh explicit authorization and a new preregistered task.

### 4.27.176 Task 026CA preregistration — corrected Runtime-only workflow sync and one authorized run (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-WORKFLOW-PIN-REPAIR-AND-ONE-RUN-026CA; registered / in progress. Start HEAD 4b5cdc59d979bf189eee9fdd332bfc5eb9323cc0; branch integration/legado-upstream-runtime; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Authorization:** the user's direct instruction “修改错误并且继续任务” responds to the immediately preceding authorization request. Exactly one GitHub Contents update to .github/workflows/runtime-variant-compile-proof.yml on runtime-proof/026BT and its one push-triggered run are authorized. No manual dispatch, rerun, retry, second update or second run.
- **Goal:** verify expected remote ref/blob and corrected local workflow blob, repeat static validation, update only the dedicated workflow using the fetched blob SHA precondition, then inspect the one resulting run's exact SHA, job, steps, logs and artifact.
- **Expected identities:** remote ref af0b9ae4e009f9a9d283d94abc8d1cab02e2eb5d; remote workflow blob f61030f957e23385a39ca4c02f5df60cec412006; local corrected workflow blob c1817f733a55d7da835dd06ab7ae03c09f266f84; exact Legado gitlink/submodule 330e606c4d57e08adc056ff8ab7a4132c784da9a. Stop if any differs.
- **Static gates:** YAML parse, all 7 Bash blocks bash -n, 4 immutable action pins, push-only branch filter, valid github.workspace Gradle home, 8 GiB effective+available RAM and 4 vCPU gate, three Runtime Kotlin compile tasks, no wrapper markers/runner.temp, git diff --check.
- **Run scope:** only :legado-runtime:compileDebugKotlin, :legado-runtime:compileReleaseKotlin, :legado-runtime:compileDebugUnitTestKotlin and registered prerequisite/classpath evidence. Require all three tasks to execute and pass before calling compile proof accepted. If the one run fails, collect evidence and stop without retry.
- **Exclusions:** no integration/main ref update or server Git push; no broad App CI/build, APK/DEX/R8/emulator/device/live-source, source/build/test/dependency/manifest/packaging/license/notice/UI/Reader/schema/database changes, no Release signing/publishing, no Stage-1, Phase B or Task 027.
- **Disposition:** Runtime compile proof remains NOT ESTABLISHED pending the one run. Phase A remains open; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. A successful compile run cannot close the independent provenance, notice, dependency, ABI/reflection and data-owner gates.

### 4.27.177 Task 026CA result — Runtime-only Debug/Release/unit-test compilation passed once (2026-11-28)

- **Remote workflow correction:** one update to only .github/workflows/runtime-variant-compile-proof.yml on runtime-proof/026BT; prior branch head af0b9ae4e009f9a9d283d94abc8d1cab02e2eb5d, prior blob f61030f957e23385a39ca4c02f5df60cec412006; new commit d97a1aab803f3b03a7718ba7d34fa06ec0ef3b20, workflow blob c1817f733a55d7da835dd06ab7ae03c09f266f84. Fresh fetch confirms two correct 40-character fixed-pin literals and no malformed literal. Commit changed only the dedicated workflow.
- **CI:** Run #4 ID 46064212504, exact SHA d97a1aab803f3b03a7718ba7d34fa06ec0ef3b20, push event, completed / success; job runtime-variant-compile ID 140725490278, success; all 12 main steps and cleanup succeeded. Run URL https://github.com/xkszds/badcat-legado-client/actions/runs/46064212504.
- **Runner/source/toolchain:** capacity PASS, 16759431168 bytes total RAM, 15731073024 available, 4 vCPU; exact pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a and clean submodule PASS; Temurin JDK 21.0.13.1, Gradle 8.14.4, Android SDK 36 / Build Tools 36.0.0 setup PASS.
- **Resolved configurations:** debugCompileClasspath, releaseCompileClasspath, debugUnitTestCompileClasspath all completed successfully without FAILED markers.
- **Compile results:** :legado-runtime:compileDebugKotlin PASS (22s); :legado-runtime:compileReleaseKotlin PASS (15s); :legado-runtime:compileDebugUnitTestKotlin PASS (16s). The last is test-source compilation only, not test execution. No out-of-scope App/integration-contract/runtime-poc task executed.
- **Artifact:** ID 15230726047, runtime-variant-compile-proof, 104631 bytes; SHA-256 8e089fe16266f40129c542c07cff72419db5fbdc4bed75c565fb39ce8a2044f0. Independently checked all 14 manifest entries; 78 unique class files / 78 class hashes (Debug 35, Release 35, Debug unit-test 8). Evidence result RESULT=PASS; APP_COMPILE=NOT_RUN; APK_DEX_R8_DEVICE=NOT_RUN.
- **Scope/limits:** one Contents update and one push-triggered run only; no retry/rerun/manual dispatch; no integration/main ref update or server push. This is exact-SHA proof for the existing :legado-runtime module's three compile tasks only. It does not establish full pinned-upstream source closure/behavior parity, unit-test execution, App build, APK/DEX/R8, device, Release packaging, license/notice, native provenance or data migration.
- **Disposition:** Runtime compile gate PASS for this exact run SHA. Phase A remains OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. NDK zlib provenance, AAR/APK notice closure, full authentic dependency/source closure, compiled ABI/reflection and data ownership/transaction/recovery remain open. No further CI attempt is authorized by Task 026CA.

### 4.27.178 Task 026CB preregistration — fixed-upstream JVM ABI/reflection closure audit (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-UPSTREAM-JVM-ABI-REFLECTION-CLOSURE-026CB; registered / in progress. Start HEAD 3736485b07da0e1dfb29735473bac83564d3b72a; branch integration/legado-upstream-runtime; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Trigger:** Task 026CA proves only the three existing :legado-runtime compile tasks. Full upstream public JVM ABI, inherited members, overloads, reflection/JS lookup strings and optimized R8 retention remain unproven.
- **Goal:** read-only inventory of fixed-upstream source declarations and actual production caller/reflection sites; reconcile them against exact compiled classes already present in Badcat artifacts. Classify symbols as compiled, source-only, adapted, intentionally excluded with boundary evidence, or unresolved.
- **Allowed writes:** only this overview and the Stage-0 architecture audit; temporary inventories under /tmp/task026cb-abi-reflection/. Read-only pinned upstream and Badcat source/compiled-output inspection.
- **Checks:** public/protected constructors and methods, inherited members, JVM descriptors only from compiled artifacts, overloads, annotations/serialization names, reflection/class-name strings, Rhino/JS extension lookups, and existing keep-rule coverage. Record exact paths/lines, exact upstream SHA and Badcat HEAD. Source presence must never be reported as compiled presence; do not claim R8 retention without optimized output and mapping evidence.
- **Prohibited:** no source/build/test/workflow/manifest/dependency/schema/UI/packaging/notice edits; no GitHub update/push/dispatch/rerun/CI; no Gradle/dependency resolution/compile/test; no APK/DEX/R8, signing, emulator/device/live-source, no source migration, Phase B or Task 027.
- **Acceptance:** path-exact declaration/caller/reflection/compiled-evidence reconciliation, coverage counts, and explicit unresolved/NOT MET list. This static task does not itself close dynamic ABI/reflection or R8 retention.
- **Disposition at registration:** Phase A remains OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.179 Task 026CB result — fixed-upstream ABI/reflection gate remains NOT MET (2026-11-28)

- **Review identity:** Badcat HEAD d1e6e3a25a2e8b05b0cefb5836b258f18f9ca5f8; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Detailed path/hash/method inventory: /tmp/task026cb-abi-reflection/inventory.txt, SHA-256 b7429031d87b1f56a1813dcba056d6ec385e39b3d0413b41fc0e9e53ef55626c; method coverage list: method-coverage.txt, SHA-256 47fe6d25e0f108a03d860a53c8d5a3841430614606e30eb531e0ad276f00763f. Full audit §24.247.1.
- **Compiled inclusion:** :legado-runtime includes only seven pinned rule models + GsonExtensions.kt; Task 026CA's 78 classes are 35 Debug, 35 Release, 8 Debug-unit-test classes from this module. :integration-contract selects a limited parser slice (RuleAnalyzer, AnalyzeByJSoup/Regex, SourceHtmlParser, adapted JSONPath/XPath); its current local class output is not exact-HEAD CI evidence, and AnalyzeRule's app-coupled lifecycle is explicitly left separate.
- **Missing upstream classes:** no exact-FQCN compiled classes found for BaseSource, BookSource, BookChapter, SearchBook, AnalyzeRule, AnalyzeUrl, RuleData/RuleDataInterface, JsSourceEngine, SharedJsScope, NativeBaseSource or JsExtensions. The BookSource/BookChapter bytecode found belongs to app.badcat.engine, not upstream model packages.
- **JS surface screen:** pinned JsExtensions has 77 unique names; Badcat java bridge has 60 by-name matches and 17 absent names (full list §24.247.1). JsEncodeUtils's 27 unique names all appear by name, but exact descriptors/overloads/annotations and behavior remain unverified. Fourteen BaseSource method names are absent across java/source objects; AnalyzeRule has 8 and AnalyzeUrl 16 names absent from java bridge. Method-name matching is not ABI parity.
- **Type mismatch:** existing app ABI test explicitly documents upstream JsExtensions/BaseSource not compiled; Badcat getSource returns Map and getBatchContext returns Any, not upstream BaseSource?/BatchContentContext?. Runtime binding uses custom java/cookie/source/cache objects rather than upstream NativeBaseSource/RhinoWrapFactory registrations.
- **R8:** Badcat app has no minify/proguard configuration; Runtime consumer rules empty; Rhino consumer rules cover HtmlUnit only. No optimized APK/DEX/mapping proof.
- **CI scope:** successful Run #4 at d97a1aab803f3b03a7718ba7d34fa06ec0ef3b20 ran only three :legado-runtime compile tasks, not :app or :integration-contract. No new Gradle/test/CI/build/device work in this audit.
- **Disposition:** Task 026CB inventory completed, but upstream JVM ABI/reflection/R8 gate remains NOT MET. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. No Phase B migration authorization implied.
\n### 4.27.180 Task 026CC preregistration — data single-writer, transaction and recovery audit (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-DATA-OWNERSHIP-TRANSACTION-RECOVERY-CLOSURE-026CC; registered / in progress. Start HEAD efaa4b91f6b1278930d92e9659388e2ff0827bef; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** close the remaining Phase-A data gate by tracing per-domain authoritative owners, all production writers/read projections, durable versus cache state, transaction boundaries, import/backup/restore/migration semantics, rollback and restart recovery. Domains include BookSource, Book, BookChapter, progress, chapter cache, Cookie/login, source variables/config and related user state where actually used.
- **De-duplication:** reuse existing BookSource caller/invalidation findings in audit §§24.88–24.90; first inspect all earlier data/transaction/migration records and scope this task only to missing evidence. Do not repeat old findings as new proof.
- **Allowed:** read-only source/database/build-artifact inspection; temporary reports under /tmp/task026cc-data-ownership/; documentation registration/result only in this overview and Stage-0 audit.
- **Required result:** per-domain owner/writer/read matrix; transaction and crash-window map; backup/restore/migration/rollback/restart evidence; exact unresolved risks and explicit static-vs-dynamic proof limits.
- **Forbidden:** source/build/test/workflow/schema/database/dependency/UI changes; database mutation; Gradle/build/test/CI/GitHub; migration execution, device/live-source; Phase B and Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.181 Task 026CC result — data ownership / transaction / recovery gate NOT MET (2026-11-28)

- **Review HEAD:** `a57681841a2f875e10e2e37a84076d1e617515e1`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full static matrix: `/tmp/task026cc-data-ownership/RESULT.md`, SHA-256 `ddca521fe3bcf53f9654011a6a9b237b7447eb5945d72d364a5836e3b3e0c6d8`; audit details §24.248.1.
- **Confirmed host topology:** there is no Badcat Room DB/entity/DAO/migration chain in the inspected app/build sources. BookSource JSON, progress/bookmarks, history, favorites/folders, Cookie/session, login, source variables, source-file cache and chapter-content cache are independent stores. No persisted host Book/BookChapter/ReadConfig model is present. Upstream Room v113 schema/DAO/migration semantics remain a compatibility requirement, not a currently integrated host database.
- **Concrete defect:** `FileBookSourceCatalog.readSources()` checks base-file existence and returns empty before `AtomicFile.openRead()` can restore `.bak` after interrupted write. Existing lifecycle tests do not cover this crash window. No runtime fault injection was run.
- **Transaction gaps:** catalog mutation commits before cleanup; tests explicitly show cleanup failure after committed deletion. Runtime cleanup traverses independent stores sequentially with aggregated exceptions, not rollback. Reading progress/history and favorite folders/books also span separate writes; favorite v1 backup is not a whole-app/runtime backup. Cookie/login projections are not atomically joined.
- **Verification boundary:** tests were read but not run; no Gradle, DB, migration, CI, process-death or device execution. No production source/build/test/schema/database change.
- **Disposition:** Task 026CC static inventory complete, data ownership/transaction/migration/rollback/restart gate **NOT MET**. Phase A OPEN; Stage-0 `in_progress / not accepted`; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. No Phase B or migration authorization implied.
- **Next:** keep Phase A open; next reconcile the remaining independent dependency/NDK provenance and notice-closure blockers, then consolidate all Stage-0 gates. Do not start production migration or Task 027.

### 4.27.182 Task 026CD preregistration — dependency closure and license/NOTICE reconciliation (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-DEPENDENCY-LICENSE-NOTICE-CLOSURE-026CD; registered / in progress. Start HEAD `9c4db2298bc06e4712601ab199a6bb1b80451733`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** consolidate existing dependency-coordinate/variant reports, exact AAR/APK artifact hashes and native payload evidence into one dependency → provenance → license → packaged NOTICE matrix. Distinguish source candidate closure from resolved binary closure and actual shipped payload.
- **De-duplication:** reuse existing dependency closure work §§24.162–24.168 and packaging audits 026BS/026BW; no repeated broad resolution or artifact download.
- **Allowed:** read-only tracked source, Gradle reports, local artifacts and existing temporary reports; temporary reconciliation under `/tmp/task026cd-dependency-notice/`; documentation result only in this overview and Stage-0 audit.
- **Required result:** exact coordinates/versions/variants, provenance/license mapping, complete packaged NOTICE inventory, unresolved transitive/native provenance, and clear PASS/NOT MET.
- **Forbidden:** source/build/test/workflow/dependency/manifest/packaging/license-file changes; Gradle, dependency resolution, build, test, CI or GitHub; external NDK source/archive retrieval; database/device/Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.183 Task 026CD result — dependency closure and license/NOTICE gates NOT MET (2026-11-28)

- **Review HEAD:** `2f79d7c2441a9b90e6b10c18990b88623d697cae`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full reconciliation `/tmp/task026cd-dependency-notice/RESULT.md`, SHA-256 `c56cf0223ff84a3d1b5df7a1195c78e598f29160259dcba5d19aed0c7dd5fa50`; detailed audit §24.249.1.
- **Dependency reports:** all 44 Badcat metadata reports and ten upstream reference reports hash-verified. The 44 Badcat reports cover App/Runtime/Rhino/POC/integration-contract configurations and resolve 82 Maven package/version pairs with no FAILED markers; App Debug/Release runtime each show 28. These are dependency metadata, not an exact APK package inventory or full 33-path authentic Runtime closure. Only eight pinned rule/Gson source files are currently in `:legado-runtime`; candidate direct dependencies and Host Port decisions remain open. Upstream quick-transfer coordinate differs from the current Badcat declaration.
- **SBOM:** Task 026BJ remains partial (95 packages; 46/82 Maven package versions have `NOASSERTION` license declarations). Task 026BO native reconciliation remains partial (104 packages, four binary files, 131 source/header rows; custom structural checks only). Aggregate native license and source-to-binary relationships remain `NOASSERTION` / NOT ESTABLISHED.
- **AAR/APK:** cached libarchive AAR 1.1.6 exact SHA `06d97a...62189` has 14 entries and no license/notice payload. Exact historical #3680 APK SHA `65507b...b7db0d9` has only Bouncy Castle MIT, AndroidX Annotation/Collection Apache-2.0 and Jsoup MIT notice paths. Its four native libarchive ABI payload hashes exactly match the AAR, but no corresponding native notices are packaged. APK belongs to historical head `16468b...`, not current server HEAD.
- **Native/license gaps:** selected libarchive/codec source files are individually classified (123 C translation units + 8 headers), but no build attestation/reproducible rebuild ties them to the AAR binaries. NDK r28b zlib source revision remains unknown; header/NOTICE version labels differ. Root `THIRD_PARTY_NOTICES.md` exists but is incomplete; root LICENSE/COPYING/NOTICE absent. Legado GPL and HtmlUnit notices are not present in #3680 APK.
- **Verification boundary:** checksums and exact AAR bytes verified; no Gradle, build, test, CI, GitHub update, network, download, APK edit, native rebuild or device install.
- **Disposition:** Task 026CD completed as a read-only evidence reconciliation; dependency closure, complete SBOM, native provenance and notice gates remain **NOT MET**. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. No legal or release approval implied.
- **Next:** consolidate all Stage-0 gates into a single remaining-blocker and acceptance matrix before any implementation work. Do not start Phase B or Task 027.

### 4.27.184 Task 026CE preregistration — consolidate Phase-A Stage-0 gates (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-STAGE0-GATE-CONSOLIDATION-026CE; registered / in progress. Start HEAD `014f6bfe2ebd432f589ceb66439a055f139586fa`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** one evidence-indexed matrix for every Phase-A Stage-0 acceptance gate, including source/API coverage, dependency/source closure, exact compile/test scope, ABI/reflection/R8, data ownership/recovery, native and NDK provenance, license/NOTICE/SBOM, reproducibility and dynamic app integration.
- **Allowed:** read-only reconciliation of prior audit records and reports; temporary matrix `/tmp/task026ce-stage0-gates/`; audit and overview documentation only.
- **Required:** status PASS/PARTIAL/NOT MET/NOT AVAILABLE, exact evidence SHA/task/report, limitations, blockers, smallest next action and dependency order for every gate. A Runtime-only compile pass must not be promoted to app/compatibility pass.
- **Forbidden:** production/build/test/workflow/dependency/license/notice/packaging/schema/database/UI edits; Gradle/build/test/CI/GitHub/network/NDK retrieval; database migration, device/live-source, Phase B or Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.185 Task 026CE result — Phase-A Stage-0 consolidated gate matrix (2026-11-28)

- **Review HEAD:** `23507bb393024a564458d5515cd2ef2eedd8f66c`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Matrix `/tmp/task026ce-stage0-gates/RESULT.md`, SHA-256 `36e351ccb1a4fbcc60f0d6b087aa40c30c50f3beaf34e9367d1c3409388d4741`; full gate detail in audit §24.250.1.
- **Twelve gates reconciled:** source/model/caller closure PARTIAL; full Runtime dependency closure NOT MET; exact compile/test PARTIAL (three compile tasks for the current narrow module only); ABI/reflection/R8 NOT MET; production Host Port wiring PARTIAL; data ownership/transaction/recovery NOT MET; native libarchive/zlib provenance NOT MET; license/NOTICE/SBOM NOT MET; reproducible current-HEAD packaging NOT MET; semantic/security parity PARTIAL; dynamic Android/real-source/UI integration NOT RUN (downstream); reproducible Stage-0 bundle NOT DONE.
- **Do not conflate evidence:** successful metadata reports do not prove full source closure; Runtime-only compilation does not prove App or test execution; static APIs do not prove compiled ABI; source license files do not prove packaged notices; historical #3680 APK does not represent current HEAD; native symbols do not attest source builds.
- **Next order:** (1) separately register the narrow BookSource AtomicFile `.bak` recovery fix and regression test; (2) close exact source/Host Port contract; (3) obtain fresh explicit authorization before any hosted full Runtime dependency/compile run; (4) close ABI/R8 and data ownership/migration design; (5) close native provenance and packaged notices; (6) assemble Stage-0 acceptance bundle and request independent review. No migration execution before ownership/schema approval.
- **Disposition:** Stage-0 `in_progress / NOT ACCEPTED`; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. No implementation/build/test/CI/network/database/device work occurred.

### 4.27.186 Task 026CF preregistration — BookSource AtomicFile backup recovery fix (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-BOOKSOURCE-ATOMICFILE-RECOVERY-FIX-026CF; registered / in progress. Start HEAD `d37ef9265f2afac27df71a24e39d862269c80e91`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** correct the BookSource `AtomicFile` read order so `.bak` recovery runs before any absent-base fallback, and add a regression test for backup-present recovery plus genuinely absent catalog behavior.
- **Allowed:** only `FileBookSourceCatalog.kt`, `FileBookSourceCatalogLifecycleTest.kt`, audit and overview; temporary diagnostics `/tmp/task026cf-atomicfile-recovery/`.
- **Required:** preserve JSON and catalog semantics; deterministic interrupted-write fixture; test absent, recovered and malformed cases; diff check and exact scope review. Do not report test PASS unless the focused test actually executes.
- **Forbidden:** Room/schema/database migration, multi-store transaction redesign, UI/product changes, broad build/test/CI/GitHub, external retrieval, device/live-source, Phase B or Task 027. No App compile retry on the constrained server.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.187 Task 026CF result — BookSource AtomicFile backup recovery correction (2026-11-28)

- **Final code HEAD:** `dc3a7652a6d86aff4b47e99f3aa9ccb9c73a9817`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Full report `/tmp/task026cf-atomicfile-recovery/RESULT.md`, SHA-256 `9132e98581c0221bd008d0c8622a2dd3754293b8a7692bacc2482a94745a4a97`; audit §24.251.1.
- **Change:** `FileBookSourceCatalog.readSources()` now calls `AtomicFile.openRead()` before absent-file fallback, preserving `.bak` restoration. Only a FileNotFoundException with neither base nor `.bak` present yields the empty catalog. Malformed or otherwise unreadable persisted data remains a failure. JSON and catalog semantics unchanged.
- **Tests added:** genuinely absent catalog; interrupted AtomicFile write restores prior committed source ID and consumes `.bak`; malformed persisted catalog remains failure. Source SHA `db86e48fe4725cb7271995a4c20fd1f907553b8d1a64740c67beaf4c28092a5f`; test SHA `f57fe4d8f394fd4a672056342265aab3f3d7dd77797efe0088cd972d0ad57334`. Static checks 5/5 PASS and diff check PASS.
- **Verification:** focused Robolectric test NOT RUN because the server has 2 GB RAM and prior App compile attempts are prohibited; no fresh hosted CI authorization. No Gradle/build/test/CI execution.
- **Disposition:** source fix and regression test source added; runtime test proof remains pending. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next validation needs separately authorized adequate runner.

### 4.27.188 Task 026CG preregistration — reconcile 33 candidate Runtime source paths with actual module inclusion (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-33PATH-RUNTIME-SOURCE-INCLUSION-RECONCILIATION-026CG; registered / in progress. Start HEAD `ed1bdc867faa9af33a90198ffb1657aed04de4ae`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** map each of the existing 33 candidate Runtime paths to exact pinned source identity, current Badcat path, Gradle inclusion, actual module owner, compiled evidence and production caller/Host Port dependencies.
- **De-duplication:** reuse Task 026K candidate/import matrix, 026AD dependency reports, 026BH source-visible API crosswalk and 026CB ABI findings; no repeated method inventory.
- **Allowed:** read-only repository/source/build declaration inspection; temporary matrix `/tmp/task026cg-source-inclusion/`; audit and overview docs only.
- **Required:** 33-row path-exact matrix; label file presence, Gradle inclusion, exact-SHA compilation and runtime proof separately; state missing roots and bounded next closure.
- **Forbidden:** source/build/test/Gradle/dependency/workflow/manifest/license/notice/packaging/schema/database/UI edits; build/test/CI/GitHub/network/NDK/device; Phase B/Task 027. No App compile retry or new CI authorization.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.189 Task 026CG result — 33-path authentic Runtime source inclusion remains NOT MET (2026-11-28)

- **Review HEAD:** `383f80f1c94e5245cbf48eb1c775cd1c97418c9d`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Matrix `/tmp/task026cg-source-inclusion/33-path-matrix.tsv`, SHA-256 `55736ba855b1bb557086cdf5818ee7328d1e629d9ca3ccb8aeecf6ca792bd1a9`; report `/tmp/task026cg-source-inclusion/RESULT.md`, SHA-256 `4ecb6fca8e31ee37a5c55a3c2ba9bad2470e0d5857c896f400b382d4d8b1802e`; audit §24.252.1.
- **33 candidate paths:** only three local production copies exist: `RowUi` and `ExploreKind` byte-identical; `FlexChildStyle` adapted with App-only `FlexStyleLayoutAdapter`. 30 absent: 27 Runtime core candidates, two App bridge classes, and one LoginUiV2 model/host contract. Exact hashes and per-path owner/inclusion status are in the matrix.
- **Actual modules:** `:legado-runtime` includes the three models via main source set plus eight additional rule/Gson files; Run #4 compiled only this narrow module. `:integration-contract` compiles a different four-file parser slice plus six adapters; not the 33 candidate sources and not compiled by Run #4. `:legado-rhino` provides Rhino dependency, not upstream JsSourceEngine/SharedJsScope. `:legado-runtime-poc` is quarantined and its separate 12-file source experiment does not include these 33 candidates.
- **Disposition:** full authentic source inclusion and Host Port closure NOT MET. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. No source/build/test/Gradle/CI/network/device changes.
- **Next:** use this 33-path matrix and Task 026K Host Port map to define a minimum source-by-source extraction and dependency plan; keep App-only login/RSS UI and Room database ownership in the host. Do not bulk-copy upstream app source or start Phase B.

### 4.27.190 Task 026CH preregistration — minimum Runtime extraction DAG and Host Port plan (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-MINIMAL-RUNTIME-EXTRACTION-DAG-026CH; registered / in progress. Start HEAD `73b092224c88b2b73d7570088bebaa86c2f18ab4`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile the existing 490-row import-owner map, 38-row Host Port matrix, 33-path source matrix and dependency candidates into a minimal, dependency-ordered extraction DAG.
- **Allowed:** read-only evidence reconciliation; temporary plan `/tmp/task026ch-extraction-plan/`; audit and overview docs only.
- **Required:** exact source roots, import owners, module destination, Host Port dependencies, dependency prerequisites, tests/rollback and stop conditions per wave. Preserve App-only UI/Room/Android boundaries and no Runtime→App cycle.
- **Forbidden:** source/build/test/Gradle/dependency/workflow/manifest/license/notice/packaging/schema/database/UI changes; build/test/CI/GitHub/network/NDK/device; Phase B/Task 027. No new CI authorization.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.191 Task 026CH result — minimum Runtime extraction DAG and Host Port boundaries (2026-11-28)

- **Review HEAD:** `fb4d34e7723169c023ed319b859ed7e09a570874`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Plan `/tmp/task026ch-extraction-plan/RESULT.md`, SHA-256 `d0a09157064d2190c7944560601aa37c0e90b2dd438b65d2ab875895f36af1ac`; audit §24.253.1.
- **Evidence normalized:** 489 import edges across 29 roots; 37 Host Port rows. Only five typed port interfaces currently exist, in `integration-contract/RuntimeHostPort.kt`; they are declarations only, not production-wired. Most data, repository, HTTP, Cookie, cache, config, resource, Explore, replacement and notification ports remain proposed or missing.
- **Module decision:** App currently consumes integration-contract, legado-runtime and legado-rhino; Runtime has no project dependency to Rhino or host ports. Do not blindly make Runtime depend on integration-contract because it also contains App DTO/parser dependencies. Decide a small runtime-host-contract module or Runtime-owned port API before implementation; never Runtime→App.
- **DAG:** freeze ownership/ports first; then data/rule models with Room/KSP proof; Rhino/JS foundation; source/analyzer core; WebBook/reading pipeline; finally App-only UI/login/RSS/WebView/browser/image/Media3/Flexbox/Room adapters. Required dependency and acceptance gates are in the report.
- **Disposition:** this is a static proposal, not implementation approval. Room/KSP, direct Runtime dependency closure, Host Port production wiring, ABI/R8, data recovery, notices and dynamic proof remain open. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. No source/build/test/CI/network/device action.
- **Next:** convert Wave 0 into a concrete Host Port ownership decision, then register only the smallest foundation implementation slice. Do not copy the 27 missing candidate files as one batch or begin schema migration.

### 4.27.192 Task 026CI preregistration — Host Port ownership and module-edge decision (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-HOST-PORT-OWNERSHIP-MODULE-EDGE-DECISION-026CI; registered / in progress. Start HEAD `68e47a3dc9b04852770c14bede0e8827fbf63f7f`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** choose between Runtime-owned ports, a small pure Kotlin/JVM host-contract module, and reuse of `:integration-contract`, with explicit arrows and typed data identity.
- **Allowed:** read-only module/API/source inspection; temporary report `/tmp/task026ci-host-port-decision/`; audit and overview only.
- **Required:** option comparison, target module graph, execution-context/error/cancellation ownership, DTO facade boundary, dependencies, rollback and next implementation task.
- **Forbidden:** source/build/test/Gradle/module settings/dependency/workflow/manifest/license/notice/packaging/schema/database/UI changes; build/test/CI/GitHub/network/device; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.193 Task 026CI result — Runtime-owned Host Port API selected (2026-11-28)

- **Review HEAD:** `4e99435daffc5fb0368156539e2d2872e7706247`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Report `/tmp/task026ci-host-port-decision/RESULT.md`, SHA-256 `42b33dcbb1ae206401473f3352b49a5086126c1c1b8bbc318b8a4bf6195fa780`; audit §24.254.1.
- **Decision:** `:legado-runtime` owns Host Port interfaces and execution/error/cancellation contracts; `:app` implements Android ports. Keep `:integration-contract` for App-facing `ReadingEngine` DTO/parser facade; do not make Runtime depend on it. A separate pure JVM contract module is unnecessary unless an independent consumer appears. No Runtime→App edge.
- **Target graph:** App → integration-contract + legado-runtime + legado-rhino; legado-runtime → legado-rhino when exact public JsSourceEngine API requires it; Runtime POC remains quarantined. Public `SourceExecutionContext.Job` requires Runtime `api(kotlinx-coroutines-core:1.11.0)`.
- **Current state:** five port interfaces are declarations only; no production implementation/factory injection. Moving them and wiring the complete port set is a separate implementation task; ReadingEngine DTOs remain an App facade and must not replace authentic upstream models.
- **Disposition:** architecture decision complete, Host Port wiring NOT MET. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. No source/module/Gradle changes or build/test/CI/network/device operation.
- **Next:** register the smallest implementation slice to relocate the five existing contracts into Runtime, expose coroutine API, and add contract tests before expanding the missing port families.

### 4.27.194 Task 026CJ preregistration — move Host Port API to Runtime owner (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-OWNED-HOST-PORT-API-FOUNDATION-026CJ; registered / in progress. Start HEAD `45a1de05fdc074e074ddd702b08b74c150615ba0`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** relocate the five platform-neutral Host Port interfaces and their typed request/result/context/error/cancellation models into `:legado-runtime`; export coroutines-core 1.11.0 because the public context exposes `Job`; add focused JUnit contract tests.
- **Allowed:** only move `RuntimeHostPort.kt` to `legado-runtime/src/main/java/io/legado/runtime/port/`, change its package, add Runtime `api(kotlinx-coroutines-core:1.11.0)`, add focused Runtime unit tests, and update audit/overview.
- **Required:** preserve all signatures/validation semantics; prove no old FQCN consumers; tests cover context, error/cancellation, SSL metadata and WebView request validation. No test pass claim unless executed.
- **Forbidden:** App adapter/factory wiring, additional port families, source engine migration, database/schema/UI changes, broad build/test/CI/GitHub, network/NDK/device, Phase B/Task 027. No App compile retry or new CI authorization.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.195 Task 026CJ result — Host Port API now owned by Runtime (2026-11-28)

- **Final code HEAD:** `b84334dd1b98ac6dd16d0a7a0e6d19d8a39b5e4c`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Report `/tmp/task026cj-host-port-foundation/RESULT.md`, SHA-256 `5f02cf0d7964982298b2938746933cc06534093fbb00a33ac12b7977e52159da`; audit §24.255.1.
- **Change:** moved `RuntimeHostPort.kt` into `:legado-runtime` package `io.legado.runtime.port`; preserved all five existing interfaces and payload/result/error/cancellation types. Added exported coroutines-core 1.11.0 API dependency because public context exposes `Job`. `ReadingEngine` DTO facade remains in integration-contract; no Runtime→integration-contract/App edge.
- **Tests:** five JUnit contract test methods added; static assertions 7/7 PASS; no old FQCN source references. Test SHA `04d9b056405c1bb7aecad0bce7b36ad3cfe5f87210ccd77dba29b0143e65a277`. Gradle/JUnit NOT RUN due server memory and no new CI authorization.
- **Disposition:** Runtime owns the API, but no App implementation/factory or runtime consumer is wired yet. Host Port production wiring NOT MET; test execution pending. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.196 Task 026CK preregistration — Runtime-owned Host Port caller/contract coverage audit (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME-HOST-PORT-CALLER-CONTRACT-COVERAGE-026CK; registered / in progress. Start HEAD `1decbeede7293bf5561ef29e7a427bd5bc66f5f0`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** reconcile every method in the five Runtime-owned Host Port interfaces against pinned upstream callers, Badcat production implementations/factories, and cancellation/thread/timeout/error semantics. Determine whether an App composition root can safely be wired before authentic Runtime consumers exist.
- **De-duplication:** reuse 026CH's 37-row Host Port matrix/DAG, 026CI ownership decision, 026CJ relocation/API/test work, and prior lifecycle caller audits; add only path-exact post-relocation evidence.
- **Allowed:** read-only source/build declaration inspection; temporary report under `/tmp/task026ck-host-port-coverage/`; audit and overview docs only.
- **Required:** method-level matrix for all five interfaces, exact caller and implementation paths/lines, declared-only vs production-wired counts, contract gaps and bounded next task. Tests are not production wiring.
- **Forbidden:** source/build/test/workflow/dependency/manifest/license/notice/packaging/schema/database/UI changes; Gradle/build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Authorization note:** user's standing authorization for remote CI is acknowledged for future exact-SHA tasks; it does not authorize server push/ref synchronization or bypass task registration.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.

### 4.27.197 Task 026CK result — Host Port wiring NOT MET; stale integration test is a likely blocker (2026-11-28)

- **Review HEAD:** f10b71e4b3a88fd5ae3a224041bb70f8d9d864e1; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026ck-host-port-coverage/RESULT.md, SHA-256 e54621851d47e9db3a283d9858cb306db9d4051062b32c00910ac14b1cdeb8ea; raw scan SHA-256 a488953e50e7beeaba23b999f185693febd0443055a1eed75adb21a2a55b7f3c; audit §24.256.1.
- **Caller coverage:** five interfaces / six methods mapped to pinned upstream JsExtensions, BackstageWebView, SourceVerificationHelp, EventBus and page listeners. No App production adapter/factory or Runtime consumer found; declaration-only API does not satisfy production wiring.
- **New compile-risk finding:** old integration-contract/src/test/kotlin/app/badcat/engine/RuntimeHostPortContractTest.kt remains after the move, refers to 25 old-package API symbols and has no import of the new Runtime package. Kotlin JVM default test source set includes it; module has no Runtime project dependency and no exclusion. Likely unresolved-reference test compile blocker; compiler not run.
- **Contract gaps:** hidden WebView request omits upstream encode/result/isRule inputs; SSL behavior differs in risk (upstream active WebView proceeds on certificate errors); browser verification uses UUID attempts, a five-minute flight wait, same-source/host coalescing, UI serialization and cancellation/cleanup; refresh event payload true is not explicit in ProductEventPort; required Job availability is not proven.
- **Verification:** static only; no Gradle/JUnit/CI. Existing Runtime workflow does not compile integration-contract tests or execute JUnit, and its trigger branch does not contain the current server commit chain. No push/ref synchronization.
- **Disposition:** Host Port production wiring NOT MET; stale test likely blocks :integration-contract test compilation; Stage-0 remains in_progress / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** narrowly remove or deliberately relocate the stale test, then separately register remote exact-HEAD sync plus both module test compilation and Runtime JUnit execution. No App adapter wiring before authentic Runtime consumers and remaining port closure.

### 4.27.198 Task 026CL preregistration — consolidate Host Port tests under Runtime owner (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-CONSOLIDATE-HOST-PORT-CONTRACT-TESTS-026CL; registered / in progress. Start HEAD 87375b1c1846c30eb61db7a6e34d58d82355d998; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** move unique assertions from the obsolete :integration-contract Host Port test into the :legado-runtime-owned suite and delete the stale old-package test; do not add a Runtime→integration-contract dependency.
- **Allowed:** update only RuntimeHostPortContractTest.kt, delete integration-contract/src/test/kotlin/app/badcat/engine/RuntimeHostPortContractTest.kt, and update audit/overview.
- **Required:** preserve all old unique assertions plus current Runtime tests; static inventory, exact paths/hashes, diff check; distinguish test source from executed tests.
- **Forbidden:** production source, Gradle/workflow/dependency/UI/schema/database changes; local Gradle on 2-GB host; server push/ref update; Phase B/Task 027.
- **CI note:** standing remote-CI authorization acknowledged, but exact commit must first be available to the authorized remote workflow; no push is implied.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.199 Task 026CL result — Host Port tests consolidated under Runtime; execution pending (2026-11-28)

- **Code/review HEAD:** 4b46fc168f9cee1d8c0211b6c36fdb4eb70202d1; registration HEAD 172b1ae6e38e1a63fe4d69c29f29e48170100c90; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cl-host-port-tests/RESULT.md.
- **Change:** deleted the stale integration-contract Host Port test and consolidated its unique assertions into the Runtime-owned contract suite. Runtime suite now has 12 JUnit test methods; added result/nullability, browser delivery, verification-code validation, Job cancellation, UI outcomes, product refresh enum and reflection no-Android-leak checks. No production/Gradle/workflow/dependency change.
- **Static verification:** old test path absent; no Host Port references remain in integration-contract tests; diff check PASS. Runtime test source SHA-256 d48ba0fdfd0bfb7beba5cfb2cdb548cde6098ebc29185bfdbcd3936c1cbc3aed.
- **Test status:** no Gradle/JUnit execution. Standing remote-CI authorization is active, but the current exact server commit is not yet available to the existing workflow branch; no server push/ref update.
- **Disposition:** source/test consolidation complete; JUnit pending; Host Port production wiring NOT MET. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register exact-HEAD remote CI for Runtime JUnit and integration-contract test compilation/execution after a safe, separately preregistered source synchronization path is established.

### 4.27.200 Task 026CM preregistration — hidden WebView request-field reachability audit (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-HIDDEN-WEBVIEW-REQUEST-FIELD-REACHABILITY-026CM; registered / in progress. Start HEAD b93032ca600cc7f3c46052eb294de04d8c987cdd; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** trace all fixed-upstream BackstageWebView construction sites and reachable JsExtensions methods to decide whether encode/result/isRule are actually source-reachable and required by HiddenWebViewRequest.
- **De-duplication:** reuse 026CK's method matrix and existing WebView/JsExtensions audits; add only constructor-site and per-field dataflow closure.
- **Allowed:** read-only source inspection; temporary report /tmp/task026cm-hidden-webview-fields/; audit and overview docs only.
- **Required:** complete constructor-site list, exact field/caller lines, request-to-runtime mapping, WebView lifecycle/cookie/cache/SSL/cancellation behavior, and precise gaps.
- **Forbidden:** source/test/build/Gradle/workflow/dependency/UI/schema/database changes; build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.201 Task 026CM result — WebView request contract blocks WebJs rule parity (2026-11-28)

- **Review HEAD:** f2df8ddf817ed09614295fb7eccd8ecb698ffddf; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cm-hidden-webview-fields/RESULT.md, SHA-256 b10732a039c61b26a6ccd9a613483ed0de5a111e5b0a1d61a0128f91eedc6271; raw scan SHA-256 2c0b646cf4a719836755658952b13e21c0a8fe3c8af18bdacd6a684a0384e934.
- **Callsite closure:** seven production and four instrumentation constructor sites inventoried. AnalyzeRule.getWebJsResult has five actual rule callsites and uses result JSON plus isRule=true; BackstageWebView then attaches WebCacheManager/BaseSource/WebJsExtensions, initializes window.result and injects rule JS helpers. This is a source-runtime path, not only editor UI.
- **Contract gaps:** current HiddenWebViewRequest cannot represent nullable URL, nullable/default JS, 60-second default timeout, initial result JSON or WebJs rule/bridge bootstrap. Current UTF-8 default covers all observed callsites; no production callsite overrides encode. AnalyzeUrl POST also requires HTTP-response-then-WebView semantics.
- **Disposition:** request type is insufficient; no App adapter should be wired yet. Static-only audit; no build/test/CI. Host Port wiring NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register a bounded Host Port contract amendment plus bridge bootstrap design, preserving source identity, WebCacheManager, BaseSource/WebJsExtensions exposure, result seeding, nullable/default behavior and AnalyzeUrl POST semantics. Add differential tests before any production adapter.

### 4.27.202 Task 026CN preregistration — WebJs rule bridge surface/closure audit (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-WEBJS-RULE-BRIDGE-SURFACE-CLOSURE-026CN; registered / in progress. Start HEAD 55d109f8c670e1c1a62aaddb24a6c2fdd6f4a162; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** inventory all JS bridge objects and methods attached when AnalyzeRule runs WebJs, including WebJsExtensions, BaseSource, WebCacheManager and injected helper scripts; map their service/data dependencies and Badcat source inclusion.
- **De-duplication:** reuse 026CM, 026CB ABI/reflection inventory and 026CH Host Port DAG; add only WebView-specific bridge method/dependency closure.
- **Allowed:** read-only source inspection; temporary report /tmp/task026cn-webjs-bridge-closure/; audit and overview docs only.
- **Required:** JS object names, all annotated methods/signatures, injection entrypoints, backing services/data/cache/network, lifecycle/context semantics, Badcat source-inclusion status, missing Host Port families.
- **Forbidden:** production/test/build/Gradle/workflow/dependency/UI/schema/database changes; build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.203 Task 026CN result — WebJs bridge closure absent from Badcat Runtime (2026-11-28)

- **Review HEAD:** 2ae545e2669e32f0db43624b8737bb1ed6e9c5c3; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cn-webjs-bridge-closure/RESULT.md, SHA-256 798bc9ee9ed6908d9480e79a5ce653ea6c0693e2f681714526540e8c397155c7; raw scan SHA-256 4249a4a270cea3d98313a2d0f09665211f20ddcd68dff1933a834bb7246bca3a.
- **Bridge graph:** WebJs rule mode attaches WebCacheManager, BaseSource and WebJsExtensions, then aliases them as cache/source/java. There are 40 @JavascriptInterface declarations: WebJsExtensions 12, inherited RssJsExtensions 10, BaseSource 9, WebCacheManager 9.
- **Important semantics:** BackstageWebView passes activity=null and no upConfig callback. WebJsExtensions.request and activity-dependent Rss UI methods cannot launch their activity/lifecycle behavior in this path. BackstageWebView injects getInjectionString only; JS_INJECTION/JS_INJECTION2/basicJs are for other visible UI surfaces.
- **Closure:** all five bridge/engine classes are absent from Badcat production source roots. Required dependencies include source DAO/entity, AnalyzeRule/JsExtensions, cache disk/memory/file stores, CookieStore/login encryption, HTTP/crypto/file operations, WebView bridge registration and coroutine lifecycle.
- **Disposition:** WebJs bridge/source closure NOT PRESENT; no plain WebView adapter. Static-only; no build/test/CI. Host Port wiring NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register the bridge ownership/Host Port architecture decision and source extraction boundary before production implementation; preserve the activity-null behavior and every exposed JS method/overload.

### 4.27.204 Task 026CO preregistration — typed WebJs bridge ownership architecture (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-WEBJS-BRIDGE-OWNERSHIP-ARCHITECTURE-DECISION-026CO; registered / in progress. Start HEAD 37722942a65ea0aa337f55e171a225356d0dd510; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** define a typed Runtime↔App architecture for WebJs rule bridge: preserve 40 JS declarations, three bridge objects, rule bootstrap, nullable/default semantics, source/cache/cookie/login/network/files/UI lifecycle and cancellation.
- **De-duplication:** reuse 026CI, 026CK, 026CM, 026CN, 026CH and 026CB; add only the WebJs-specific ownership and typed Host Port design.
- **Allowed:** audit/overview docs and temporary report /tmp/task026co-webjs-bridge-architecture/ only.
- **Required:** ownership matrix, typed port family proposals, object/method binding design, data owners, lifecycle, dependency DAG, module edges and implementation order.
- **Forbidden:** source/test/Gradle/workflow/dependency/manifest/license/notice/packaging/schema/database/UI changes; build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.205 Task 026CO result — typed WebJs bridge ownership decision recorded (2026-11-28)

- **Review HEAD:** f8e46bbff009b34d4e60a859c4ce3078d9a1d4b9; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9. Report /tmp/task026co-webjs-bridge-architecture/RESULT.md, SHA-256 d85094afdf38c4f513b7481f88349e05c96c7d7414da48f0067d9528e3d7137e.
- **Decision:** Runtime owns source/AnalyzeRule/WebJs behavior and typed Host Ports; App owns Android wrappers and service adapters. No Runtime→App or Runtime→integration-contract edge. integration-contract stays App-facing.
- **Typed bridge:** three typed interfaces (java 22 methods, source 9, cache 9) bundled in WebJsRuleBridgeBindings; App provides exact @JavascriptInterface wrappers. Any/Map/generic method dispatch prohibited.
- **Request changes needed:** nullable URL/JS, UTF-8 default, 60-second timeout, initial result JSON, WebJs rule bootstrap and typed bridge binding. Keep activity=null/callback=null behavior explicit.
- **Ownership:** App source DAO, Cookie/login/encryption, cache disk/memory/file, HTTP/crypto/files, WebViewPool and UI; Runtime owns rule/bridge semantics. SourceExecutionContext Job-vs-CoroutineContext mismatch must be resolved without fabricating a Job.
- **Disposition:** decision only, no source implementation/build/test/CI. Host Port wiring NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register a narrow contract-amendment implementation for HiddenWebViewRequest and the typed bridge binding models, with tests for defaults/null/result/rule mode and cancellation context before implementing App adapters.

### 4.27.205 Task 026CO result — typed WebJs bridge ownership decision recorded (2026-11-28)

- **Review HEAD:** f8e46bbff009b34d4e60a859c4ce3078d9a1d4b9; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9. Report /tmp/task026co-webjs-bridge-architecture/RESULT.md, SHA-256 d85094afdf38c4f513b7481f88349e05c96c7d7414da48f0067d9528e3d7137e.
- **Decision:** Runtime owns source/AnalyzeRule/WebJs behavior and typed Host Ports; App owns Android wrappers and service adapters. No Runtime→App or Runtime→integration-contract edge. integration-contract stays App-facing.
- **Typed bridge:** three typed interfaces (java 22 methods, source 9, cache 9) bundled in WebJsRuleBridgeBindings; App provides exact @JavascriptInterface wrappers. Any/Map/generic method dispatch prohibited.
- **Request changes needed:** nullable URL/JS, UTF-8 default, 60-second timeout, initial result JSON, WebJs rule bootstrap and typed bridge binding. Keep activity=null/callback=null behavior explicit.
- **Ownership:** App source DAO, Cookie/login/encryption, cache disk/memory/file, HTTP/crypto/files, WebViewPool and UI; Runtime owns rule/bridge semantics. SourceExecutionContext Job-vs-CoroutineContext mismatch must be resolved without fabricating a Job.
- **Disposition:** decision only, no source implementation/build/test/CI. Host Port wiring NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register a narrow contract-amendment implementation for HiddenWebViewRequest and the typed bridge binding models, with tests for defaults/null/result/rule mode and cancellation context before implementing App adapters.

### 4.27.206 Task 026CP preregistration — Hidden WebView request contract amendment (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-HIDDEN-WEBVIEW-REQUEST-CONTRACT-AMENDMENT-026CP; registered / in progress. Start HEAD 2f87df0b865427e2d2c518dfe33ff11af7003fe3; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** align HiddenWebViewRequest and SourceExecutionContext with pinned nullable/default/result/rule/cancellation semantics; no App implementation.
- **Allowed:** RuntimeHostPort.kt, RuntimeHostPortContractTest.kt, audit and overview only.
- **Required:** nullable URL/JS; HTML/URL validation; 60-second timeout default; UTF-8 default; optional initial result JSON; explicit plain/WebJs rule mode; optional Job; regression tests for null vs empty and cancellation.
- **Deferred:** typed 40-method JavaScript bridge binding interfaces are not part of this task; register after exact source/AnalyzeRule type closure.
- **Forbidden:** App adapters, WebView/DAO/cache/login/network implementations, Gradle/workflow/dependency/UI/schema/database changes; local Gradle; server push; Phase B/Task 027.
- **CI:** standing remote-CI authorization acknowledged; exact current commit still requires a separately registered safe synchronization route before remote execution.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.207 Task 026CP result — Hidden WebView request contract amended; bridge remains open (2026-11-28)

- **Review HEAD:** 2541d2f313e279f3b9feed926f27fee80e57c5f3; registration HEAD c92aa7c20848a8e2a694ff7df1e400530058573e. Report /tmp/task026cp-hidden-webview-request-contract/RESULT.md.
- **Change:** optional Job; nullable URL/JS; HTML-vs-URL validation; null-vs-empty JS and 900 ms default delay; 60-second timeout; UTF-8 default; initial result JSON; PLAIN/WEBJS_RULE mode. Test suite has 18 methods. RuntimeHostPort SHA-256 71667c9469dbffd6455b14e5543420e4da2f5fd1ffa5bd9b868276a30f76e710; test SHA-256 06ed378b772b4b3ca78d73bf27c5905f9ae28d9462d737bb8bd3ca1658d85aff.
- **Verification:** static checks PASS; no Gradle/JUnit. Remote-CI authorization is active but exact server commit is not synced to the workflow branch; no push/ref update.
- **Remaining:** typed WebJs bridge bindings, arbitrary CoroutineContext preservation, App adapters and production consumers absent. WEBJS_RULE flag does not itself implement the bridge.
- **Disposition:** contract partial step complete; Host Port wiring NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** register typed WebJs bridge binding contract for 22 java, 9 source and 9 cache declarations and exact overload descriptors; then App wrappers/ports in separate tasks.

### 4.27.208 Task 026CQ preregistration — exact WebJs bridge signatures/overloads (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-WEBJS-BRIDGE-EXACT-DESCRIPTOR-INVENTORY-026CQ; registered / in progress. Start HEAD 69485ca072028932be17b7d38986ae382cee008c; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** resolve exact signatures, nullability, defaults, annotations, inherited methods, @JvmOverloads-generated JVM descriptors and return-type source closure for all 40 WebJs bridge declarations.
- **De-duplication:** reuse 026CN object/method inventory and 026CB ABI scan; add exact descriptor/return-type proof only.
- **Allowed:** read-only source inspection; temporary report /tmp/task026cq-webjs-descriptors/; audit and overview only.
- **Required:** full per-method signature matrix, overload counts, JS call route, return-type dependency, current Runtime availability and typed interface design recommendation.
- **Forbidden:** source/test/build/Gradle/workflow/dependency/UI/schema/database changes; build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.209 Task 026CQ result and inherited-interface correction (2026-11-28)

- **Task 026CQ review HEAD:** 69485ca072028932be17b7d38986ae382cee008c; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cq-webjs-descriptors/RESULT.md, SHA-256 7b461a74ae35685079fe031481f8e8a3a2e978eb79934fa0daa1c6656cced1da.
- **Corrected bridge counts:** 136 source-level object.method declarations: java 70 (48 inherited JsExtensions +12 WebJs +10 Rss), source 57 (48 inherited JsExtensions +9 BaseSource), cache 9. SourceNavigationBridge conditionally overrides five existing signatures. Thirteen expected @JvmOverloads additions produce 149 expected JVM descriptors before compiler/annotation filtering.
- **This supersedes the earlier 40 count** in Task 026CN: 40 was only the direct class declarations and omitted 48 JsExtensions annotations inherited by both java and source objects.
- **Exact methods:** report contains all 48 JsExtensions signatures and all direct WebJs/Rss/BaseSource/Cache signatures, nullability/defaults, JVM erasures and overload counts. AnalyzeRule return types are absent from Badcat Runtime. Actual Kotlin interface/delegation annotation propagation and final DEX exposure are unverified.
- **Source navigation:** wrapper is conditional on SuppressSourceNavigation in CoroutineContext and the AppConfig flag; the five overrides preserve login execution context and suppress source navigation. Current context snapshot does not carry arbitrary context elements.
- **Related corrections:** updated Task 026CN report /tmp/task026cn-webjs-bridge-closure/RESULT.md SHA-256 802d314afd9611eb87c33403483437858ddc96fe7149f5e843d50100918178c6; updated 026CO architecture report SHA-256 648fd7a0123a2e9dd5db82f3535c7824558c93405d226141e76cd1aa1037a528; updated 026CP report SHA-256 5e8cd67dc0637222efe1e5fd771e242f6ced4654a11467dc2f961f8a0fc276c0.
- **Verification:** static only; no compile/DEX/APK/JUnit/CI/device. Standing remote-CI authorization active; exact server HEAD not synchronized to workflow branch, no push/ref update.
- **Disposition:** source descriptor inventory complete; runtime exposure unverified; WebJs bridge source closure and Host Port wiring NOT MET. Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.210 Task 026CR preregistration — inherited JsExtensions dependency closure (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-INHERITED-JSEXTENSIONS-DEPENDENCY-CLOSURE-026CR; registered / in progress. Start HEAD 326e29105dda56411f94d339e7f6f468030b0e42; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** trace all 48 annotated JsExtensions methods inherited by java and source objects through their direct/transitive upstream helpers, host services, native dependencies and Badcat source inclusion.
- **De-duplication:** reuse 026CB ABI inventory, 026CN/026CQ bridge inventory, 026CH Host Port DAG and 026CD license/native audit; add method-level dependency closure.
- **Allowed:** read-only source inspection; temporary report /tmp/task026cr-js-extensions-dependencies/; audit and overview only.
- **Required:** per-method dependency/caller table, file/network/cookie/archive/crypto/UI/config/device services, exact source inclusion and missing Host Ports.
- **Forbidden:** source/test/build/Gradle/workflow/dependency/UI/schema/database changes; build/test/CI/GitHub/network/NDK/device; server push; Phase B/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.210.1 Task 026CR scope expansion — include JsEncodeUtils parent interface (2026-11-28)

- Task 026CR initially targeted 48 JsExtensions methods. JsExtensions extends JsEncodeUtils, which adds 20 more @JavascriptInterface declarations. Both are inherited by the java and source objects.
- Updated scope: 68 inherited methods (48 JsExtensions +20 JsEncodeUtils), plus direct bridge methods; corrected object counts java 90, source 77, cache 9 =176; 189 expected JVM descriptors before annotation filtering.
- Add MD5/AES/DES/3DES/digest/HMAC and their cryptographic dependency closure. Read-only scope remains unchanged; no code or CI.

### 4.27.211 Task 026CR result — inherited source/crypto bridge dependencies traced (2026-11-28)

- **Task 026CR report:** /tmp/task026cr-js-extensions-dependencies/RESULT.md, SHA-256 25edc011850dd828dc83af4cf5095e5382249a0542455345c25d9ee0bd5065d9; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **68 inherited methods:** 48 JsExtensions +20 JsEncodeUtils are inherited by both java and source objects. Correct bridge counts are java 90, source 77, cache 9 =176 source-level declarations; 189 expected descriptors after 13 @JvmOverloads additions.
- **Dependencies:** batch content/save fencing; CookieStore persistent/session/WebView cookies; HTTP/download/file cache; safe filesystem and archive extraction; MD5/AES/DES/3DES/digest/HMAC; text conversion; WebView UA/device ID; navigation/media UI; reader/theme config.
- **Important gaps:** BatchContentContext/BookHelp, CookieStore/CacheManager, ArchiveUtils/LibArchiveUtils/ArchivePathUtils/FileDoc, SourceHelp/VideoPlay, AppConfig/AppConst, ReadBookConfig/ThemeConfig and crypto helpers are absent from Badcat Runtime. CharsetDetector is exact; EncoderUtils differs and misses upstream byte-array overloads. App-level dependencies do not satisfy Runtime compile classpath. QuickTransfer coordinate mismatch; libarchive license and NDK zlib provenance remain open.
- **Data/security:** batch save uses chapter index and ContentSaveToken; cookie stores must remain separate and merge correctly; file reads enforce canonical path bounds; folder text read deletes folder; archive extraction rejects path traversal.
- **Verification:** static only, no dependency resolution/build/test/CI/APK/NDK/device. Standing remote-CI authorization active; exact server HEAD still not synchronized to workflow branch, no push/ref update.
- **Disposition:** dependency map complete; Host Port implementation and Stage-0 gates remain NOT MET; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.212 Task 026CS preregistration — inherited JS service Host Port contracts (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-INHERITED-JS-SERVICE-HOST-PORT-CONTRACT-DESIGN-026CS; registered / in progress. Start HEAD ad2ece2ca1f3a36fa216fb2f003526e9b0f58d9d; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** design the minimum authentic typed Host Port contracts for 68 inherited JsExtensions/JsEncodeUtils declarations, based on Task 026CR's method-level dependency evidence.
- **Allowed:** audit/overview documentation and /tmp/task026cs-host-port-contracts/ only. Read pinned source, Runtime ports and App callers.
- **Required:** method-to-port map; typed request/result/error/cancel/thread/lifecycle contracts; data/platform ownership; source navigation context preservation; staged implementation order; exact consumers/factory requirements.
- **Forbidden:** production/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/UI changes; build/test/CI/GitHub/push/ref update/network/NDK/device. Standing remote-CI authorization applies to separately registered validation tasks only.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.213 Task 026CS result — inherited JS Host Port contract design (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-INHERITED-JS-SERVICE-HOST-PORT-CONTRACT-DESIGN-026CS; completed as documentation-only architecture evidence.
- **Registration HEAD:** a9a9c05cc475e0197beff6eba9fac7a7bd1fd19; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cs-host-port-contracts/RESULT.md, SHA-256 2795c1d88fa3cfd07d34c23752da1841f9a0b1b6fb0f65973c99a11ec6ba48bb.
- **Coverage:** explicit method-to-contract mapping for 48 JsExtensions +20 JsEncodeUtils declarations, inherited by both java and source (68 unique methods / 136 object.method entries). Crypto/codec/text helpers remain Runtime-owned implementations; Android/data/network/UI effects are App-owned ports.
- **Required services:** BatchContentPort, SourceCookiePort, SourceHttpPort, SourceFilePort, archive stream/operation contract, DeviceEnvironmentPort, ReaderThemeConfigPort and arbitrary CoroutineContext preservation. Reuse HostUiPort for OpenUrl/OpenVideoPlayer.
- **Current status:** five Runtime Host Ports remain declaration-only; no production consumers/factory/adapters. App runtime directly constructs RhinoSafeSourceJavaExtensions and injects lambdas. Batch save is unsupported; reader/theme config JS methods are absent. Existing App file/cookie/archive/crypto helpers are partial, not proof of Runtime integration.
- **Verification:** static only; no source/test/build/Gradle/CI/device changes. Standing remote-CI authorization was not used in this docs-only task.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next mainline:** preregister an exact pinned source dependency closure for authentic Book/BookChapter/AnalyzeUrl/ContentSaveToken/BatchContentContext/BookHelp before defining BatchContentPort or changing source bridge implementation.

### 4.27.214 Task 026CT preregistration — authentic batch-content/request model closure (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-BATCH-CONTENT-AUTHENTIC-MODEL-CLOSURE-026CT; registered / in progress. Start HEAD a850ffe75112b2cd11883cd2a4da8589bc2505ab; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** trace pinned Book, BookChapter, AnalyzeUrl, ContentSaveToken, BatchContentContext and BookHelp models/callers/transactions before defining BatchContentPort or changing bridge code.
- **Allowed:** audit/overview docs and /tmp/task026ct-batch-model-closure/ only; inspect exact upstream and Badcat sources/callers/tests/DAO/Gradle.
- **Required:** per-type field/API matrix, complete callers, chapter identity/index and duplicate URL semantics, token fence, replacement/cancel/close, persistence transaction, AnalyzeUrl request semantics, current Badcat gap and minimum authentic source/dependency closure.
- **Forbidden:** production/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/UI edits; build/test/CI/GitHub/push/ref update/network/NDK/device; no shadow DTO, Stage-1 or Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.215 Task 026CT result — authentic batch model and AnalyzeUrl closure (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-BATCH-CONTENT-AUTHENTIC-MODEL-CLOSURE-026CT; complete as static audit only.
- **Registration HEAD:** 3df7aa8cc05c934110d35ea074d7581da2c3befb; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026ct-batch-model-closure/RESULT.md, SHA-256 8c43b9644b11ebac857d9520e06b3a29b73172cf5e125c146f47454a4df81edd.
- **Required transitive types:** Book, BookChapter, BookSource, BaseSource, BaseBook, RuleDataInterface, ContentRule, AnalyzeUrl, BatchContentContext, ContentSaveToken and BookHelp. Book has 33 constructor fields; BookChapter 17. Host BookChapter is a separate seven-field DTO.
- **Batch semantics:** chapter index is the save identity; URL aliases can be ambiguous; tokens fence stale writes; batch contexts preserve CoroutineContext, source replacement, lock/cancellation/close and missing-chapter fallback. JS source and ordinary contentBatch paths both capture tokens and close in finally.
- **AnalyzeUrl:** 32 direct caller files; it is a 1,052-line URL/JS/HTTP execution object, not a request DTO. Full live object bindings, UrlOption, CookieStore/CacheManager, shared scope, WebView, HTTP, proxy/Cronet, upload and response lifecycles are not covered by SourceRequestFactory/SourceHttpGateway.
- **Decision:** BatchContentPort implementation NO-GO until authentic model ownership, token/fence, BookHelp storage and CoroutineContext boundaries are solved. Copying upstream entities/helpers as-is into Runtime would pull Room/AppDb/Reader/UI/WebView/SAF/EventBus/Glide/Media3/HTTP dependencies across the module boundary. No shadow DTO is acceptable.
- **Verification:** static only; no source/test/build/Gradle/CI/device changes. Standing remote-CI authorization was not used in this read-only audit.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next mainline:** make a registered architecture decision on authentic model placement and App-owned storage boundary for Book/BookChapter/BookSource/BaseSource and AnalyzeUrl before writing any BatchContent or HTTP Host Port code.

### 4.27.216 Task 026CU preregistration — authentic model ownership architecture decision (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-AUTHENTIC-MODEL-OWNERSHIP-ARCHITECTURE-DECISION-026CU; registered / in progress. Start HEAD 8707d4186b95bae62d801b414c81a5c49474d69a; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** compare module placement and dependency ownership for authentic Book/BookChapter/BookSource/BaseSource/AnalyzeUrl/BatchContentContext/BookHelp, including typed host-port boundaries, persistence and no Runtime→App/DAO edge.
- **Options:** current Runtime absorbs exact sources; separate authentic model/API module; models remain App-owned; broader controlled upstream App-core module; reject DTO/shadow facade.
- **Allowed:** docs and /tmp/task026cu-model-ownership-decision/ only; inspect Gradle/settings/source/callers/dependency graph.
- **Required:** module DAG, dependency/port ownership, data single-writer, source compatibility, exact migration waves, GO/NO-GO.
- **Forbidden:** production/test/Gradle/settings/dependency/workflow/manifest/license/packaging/schema/database/UI changes; build/test/CI/GitHub/push/ref update/network/NDK/device; no Stage-1/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.217 Task 026CU result — Runtime-owned model/core architecture direction selected (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-AUTHENTIC-MODEL-OWNERSHIP-ARCHITECTURE-DECISION-026CU; complete as static architecture decision.
- **Registration HEAD:** b48327659f68c94b2781855f79bb1e8d14d5db5e; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cu-model-ownership-decision/RESULT.md, SHA-256 79887c7357f4722db3fefed4c84cc31f8e7d958de93b8525080d8f5d9ee6a0b1.
- **Selected direction:** existing :legado-runtime owns authentic model/source-runtime core; App owns concrete data/platform/UI adapters; :legado-rhino stays low-level; :integration-contract stays App-facing with no Runtime edge. No new model module for now.
- **Why:** Runtime is already an Android library with Parcelize; a new model module would split internal ContentSaveToken/fence and BaseSource/JsExtensions/HostPort ownership, requiring another shared API module. App-owned models would invert dependencies or force forbidden DTO/Any bridges.
- **Hard caveat:** no Room DB or full Book/BookChapter store exists in App. File catalog, SharedPreferences reading state and parsed chapter cache are separate existing owners; they are not equivalent to upstream BookHelp raw content storage. Data owner/transaction/recovery remains unresolved; do not add Room or duplicate caches.
- **Extraction rule:** adapt direct AppDb/AppConfig/UI/WebView/network/cookie calls behind typed Runtime Host Ports; retain authentic FQCN, fields, JS-visible object identity, CoroutineContext, token/fence and lifecycle. Do not wholesale copy BookHelp or import Reader UI.
- **Implementation remains NO-GO:** wait for 026CC data ownership, 026CS HostPort acceptance, full model/API/caller/dependency/license closure and an explicit safe per-object/per-execution host binding mechanism. BatchContentPort not approved yet.
- **Verification:** static only; no source/build/test/CI/device changes. Standing remote-CI authorization not used.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next mainline:** detailed source extraction inventory for Book/BookChapter/BookSource/BaseSource/AnalyzeUrl and safe per-object Host Port binding, followed by data ownership PoC. Do not implement source classes before the remaining gates.

### 4.27.218 Task 026CV preregistration — per-object Host Binding and CoroutineContext design (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-MODEL-HOST-BINDING-CONTEXT-DESIGN-026CV; registered / in progress. Start HEAD adc84ce704a9a2fd8a5bcd150882d6c9ca620ac7; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** design safe typed App Host Port binding for authentic BookSource/BaseSource/Book/BookChapter and full CoroutineContext propagation through AnalyzeRule/AnalyzeUrl/BatchContentContext.
- **Compare:** transient per-object binding, explicit execution context, wrappers, weak identity registry, app-scoped service locator.
- **Required:** identity/equality/copy/parcel/Gson/Room lifecycle, attach/rebind, concurrency/isolation/cancel, no Activity retention, SourceNavigation marker preservation, test matrix and GO/NO-GO.
- **Allowed:** audit/overview docs and /tmp/task026cv-model-host-binding/ only.
- **Forbidden:** production/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/UI edits; build/test/CI/GitHub/push/ref update/network/NDK/device; no Stage-1/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.219 Task 026CV result — safe per-object Host Binding and context design (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-MODEL-HOST-BINDING-CONTEXT-DESIGN-026CV; complete as static design evidence.
- **Registration HEAD:** 2ef1808e3594340f1dd23e0b1759598e02d2a965; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9. Report /tmp/task026cv-model-host-binding/RESULT.md, SHA-256 15fdf7892fd9b296e2d6a1341bba1a1a07f1920fa1847261140fd018f5db8871.
- **Preferred design:** immutable App-scoped Host Port bundle + transient body-property binding on authentic BookSource/Book/BookChapter + explicit full RuntimeExecutionContext per invocation. No Activity/View/UI state in model binding.
- **Avoid:** ordinary WeakHashMap (model equals/hashCode collisions), ThreadLocal (coroutine/WebView thread hops), global mutable context/service locator, general wrappers/decorators (identity/type change), DTO/Any/Map.
- **Lifecycle:** exclude binding from constructor/component/copy/equality, Room, Parcelable and Gson; reattach after copy/parcel/reload/materialization; validate source/book/chapter identity. BaseSource gets no new abstract property because RssSource/HttpTTS also implement it.
- **Context:** preserve the original full CoroutineContext including SuppressSourceNavigation through AnalyzeRule/AnalyzeUrl/Rhino/WebView callbacks; SourceExecutionContext remains host projection, not a replacement.
- **Verification:** static only; no source/test/build/CI/device changes. Standing remote-CI authorization not used.
- **Disposition:** design recommended, implementation NO-GO pending callsite/rebind inventory and 026CC data-owner decision. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next mainline:** inventory every construction/copy/parcel/reload path for BookSource/Book/BookChapter and exact direct App imports before implementing transient binding; reconcile with 026CC single-writer data owner.

### 4.27.220 Task 026CW preregistration — authentic model rebind callsite inventory (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-MODEL-CONSTRUCTION-REBIND-INVENTORY-026CW; registered / in progress. Start HEAD 645ed0df0c47c9a2b7c2a4c286b17f6e9cd1b0d2; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** inventory every BookSource/Book/BookChapter construction, copy, Parcelable, Room and Gson/source JSON rehydrate path; define rebind factory points for transient model Host Binding.
- **Required:** path/line-backed caller matrix, BaseSource implementors, equality/copy hazards, rebind lifecycle and GO/NO-GO.
- **Allowed:** audit/overview docs and /tmp/task026cw-model-rebind-inventory/ only. Reuse 026CC data-owner evidence.
- **Forbidden:** production/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/UI edits; build/test/CI/GitHub/push/ref update/network/NDK/device; no Stage-1/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.221 Task 026CW result — model construction/copy/rebind inventory (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-MODEL-CONSTRUCTION-REBIND-INVENTORY-026CW; complete as static evidence.
- **Registration HEAD:** 082c02c1f3285c88f2624f4de15540ee4623ab90; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9. Report /tmp/task026cw-model-rebind-inventory/RESULT.md, SHA-256 8351fd430931c4dba3ba2eacbaeb51bd999df6a86ba4aec421f49659688a8fa1.
- **Inventory:** 8 BookSource declaration/construction occurrences (one declaration + seven constructors), 10 Book constructor/declaration occurrences, 22 BookChapter constructor calls; explicit copy() and Parcelable/Room/Gson paths recorded.
- **Attach points:** BookSource after final import/save/DAO/catalog lookup; Book after accepted data-owner materialization and before source rules; BookChapter immediately after TOC parser construction (before AnalyzeRule.setChapter) and after DAO reload; preserve same bound instances through BatchContentContext and JS. Copies re-entering Runtime require explicit copy-and-bind.
- **Parcelable:** all three are Parcelable/Room entities, but targeted search found no direct Parcelable transfer of these exact models; navigation generally passes stable keys and reloads through DAO. Badcat has no Room database.
- **Current gap:** Badcat uses host BookSource/BookDetail/BookChapter DTOs and raw JSON Map conversion; no authentic model factory or binding. 026CC full data owner remains unaccepted.
- **Decision:** transient binding design still preferred, but factory implementation NO-GO until full data owner and source model extraction gates pass. No DTO binding.
- **Verification:** static only; no source/build/test/CI/device changes. Standing remote-CI authorization not used.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next mainline:** reconcile 026CC data ownership and 026CS port design; then design the minimal App repository adapters for authentic model fields/variables/content persistence before implementing model factories.

### 4.27.222 Task 026CX preregistration — App runtime data owner strategy decision (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-APP-RUNTIME-DATA-OWNER-STRATEGY-026CX; registered / in progress. Start HEAD dcefcecdc46e5c47f5580e05a27f60d9d1039076; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** reconcile 026CC data gaps with 026CS–026CW Runtime-owned models/Host Ports and select logical single-writer owner and physical storage PoC strategy.
- **Compare:** current AtomicFile/SharedPreferences, unified file repository + journal, minimal Room schema, full upstream AppDatabase migration.
- **Required:** per-domain owner/writer/identity/transaction/recovery, cross-domain journal, migration/backup/dry-run/idempotence/rollback, content fence and no-data-loss PoC.
- **Allowed:** docs and /tmp/task026cx-data-owner-strategy/ only. Reuse 026CC/026CF and pinned schema evidence.
- **Forbidden:** source/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/UI changes; build/test/CI/GitHub/push/ref update/network/NDK/device; no Room/schema freeze/data migration/dual-write/Stage-1/Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.222.1 Task 026CX result — logical AppRuntimeDataOwner selected, physical store deferred (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-APP-RUNTIME-DATA-OWNER-STRATEGY-026CX; complete as static architecture decision.
- **Registration HEAD:** 8f4215dffed122a0243ab7282dc8a0fec0583ecc; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Report /tmp/task026cx-data-owner-strategy/RESULT.md, SHA-256 1cd03f96b507b068dd0e593ee729be57502719d926167ed0e01bce663489347b.
- **Logical owner:** AppRuntimeDataOwner in App is the only writer authority for Runtime data; all typed Runtime Host Ports and Badcat UI route through its domain repositories/coordinators.
- **Physical storage:** retain current per-domain stores temporarily. No Room/schema v1/data migration/dual-write. Minimal Room is a candidate for a throwaway Book/BookChapter metadata PoC; unified file snapshot is another candidate. Full upstream AppDatabase v113 is rejected for current scope.
- **Missing domains:** no full Book/BookChapter/ReadConfig repository and no upstream raw BookHelp content store. Existing chapter cache is parsed/purified offline data and is not equivalent.
- **Cross-store gaps:** source cleanup after catalog commit, no durable replay journal, login/cookie split, progress/history split, favorite book/folder two-step writes, raw content/metadata/cache fence separation.
- **026CF:** AtomicFile read-before-absent-fallback source fix is present; test source added but Robolectric execution NOT RUN.
- **PoC:** compare per-domain stores + journal, unified AtomicFile metadata, and minimal throwaway Room using copied data, fault injection, migration dry-run/idempotence/rollback and restart recovery. No production data mutation.
- **Verification:** static only; no code/build/test/CI/device changes. Standing remote-CI authorization remains active.
- **Disposition:** logical owner GO; physical backend and Book/Chapter persistence NO-GO until no-data-loss PoC. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.223 Task 026CY preregistration — quarantined Book/BookChapter storage no-loss PoC (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-BOOK-CHAPTER-STORAGE-NO-LOSS-POC-026CY; registered / in progress. Start HEAD `6ebdc0f98133c7ab4bc93b0e55572c3fc2db0af0`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** compare a disposable file-backed metadata + durable journal/atomic blob prototype with a minimal throwaway Room Book/BookChapter store using identical synthetic fixtures and failure injection. Prove identity, duplicate semantics, idempotent recovery, dry-run/rollback and bounded resource behavior before selecting any production backend.
- **Allowed:** quarantined `:legado-runtime-poc` build/test/source files only, audit/overview and `/tmp/task026cy-storage-poc/`. No App/Runtime production source, user data, production schema or migration.
- **Required:** same-URL/different-index chapter identity; Book `bookUrl`; null/missing/unknown fields; large TOC; raw-vs-parsed content separation; stale save fence; crash at each journal/publication step; restart/replay; duplicate replay; dry-run/idempotence/rollback with counts and hashes; concurrent and bounded-size cases; file-vs-Room comparison.
- **Acceptance:** deterministic executable tests/harness, exact commands/results and fixture hashes, no lost/crossed records, replay/rollback proven. If Room arm cannot run, explicitly NOT RUN and no backend selection.
- **Forbidden:** production schema/Room dependency/migration/dual-write/data mutation, Runtime model migration, BatchContentPort/Host Port wiring, UI, Stage-1/Task 027, push/ref update. Remote CI only on exact synchronized commit.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.224 Task 026CY implementation checkpoint — storage PoC harness staged, execution pending (2026-11-28)

- **Commit:** `23b925c2f07404cd20943620c3d88040006b05ce`; registration `c448940bf3278b737d38903934ecf3d8da523c53`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Added quarantined `:legado-runtime-poc` test-only file+journal and Room comparison harness. File arm covers PREPARED/COMMITTED replay, two crash windows, identity conflicts, dry-run, backup/rollback of snapshot+journal, 1,000-chapter TOC, raw/parsed content separation, stale save fence, 512 KiB payload and 12 concurrent book writes. Room arm uses test-only Java fixtures matching `(url,bookUrl)` PK and `(bookUrl,index)` unique index; includes transaction rollback, idempotence and 1,000-chapter ordered query.
- All PoC entity/test files live under `src/test`; no POC production Java/Kotlin sources and no production module depends on `:legado-runtime-poc`. No user data or production schema touched.
- Fixture manifest: 13 cases; SHA-256 `ff52681cb45fc241825514737e753ae5fbcd73066d809b6eb6402b088fcda533`. Static report `/tmp/task026cy-storage-poc/STATIC-RESULT.md`, SHA-256 `6ee161219ff934eb9ee582d33f44fa669caf0a24c29a83b4431846d0fb72a3be`.
- Static checks PASS (manifest/identity, source isolation, production dependency boundary, diff whitespace); 5 Room + 7 file/journal tests authored. **No Gradle executable/wrapper is available on server; compilation, Room processor, SQLite/Robolectric and all runtime tests remain NOT RUN / NOT VERIFIED.**
- No CI: exact HEAD is not synchronized to GitHub; server branch remains ahead 225 / behind 1 and no push/ref update was performed. Standing remote-CI authorization does not imply push authorization.
- **Disposition:** harness staged only; storage candidate comparison not accepted; no backend selected; production Room/schema/migration/dual-write and BatchContentPort remain NO-GO. Task 026CY `in_progress / blocked on exact-HEAD remote test execution`; Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- **Next:** safely synchronize exact commit to authorized workflow branch, run `:legado-runtime-poc:testDebugUnitTest` remotely and inspect JUnit/logs at exact SHA before any backend decision.

### 4.27.225 Task 026CZ preregistration — GitHub-hosted storage PoC test execution (2026-11-28)

- Task `R3-S0-T026-PHASE-A-STORAGE-POC-REMOTE-TEST-EXECUTION-026CZ` registered at base HEAD `ba295685412a414bf0e4f6801552f1eea261f252`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- User granted permanent authorization for routine project operations, including Git synchronization/push, branch creation, GitHub Actions, remote build/test, logs/artifact retrieval and evidence recording; do not ask for these authorizations again.
- Goal: run `:legado-runtime-poc:testDebugUnitTest` at exact SHA on GitHub-hosted runner; capture Gradle log, JUnit XML/HTML, Room processor outputs and hashes. Dedicated workflow `.github/workflows/storage-poc-test.yml` triggers only on `storage-poc/026CZ`, uses JDK 21, SDK 36/build tools 36.0.0, Gradle 8.14.4, and gates >=8 GiB effective+available RAM / >=4 vCPU before Gradle.
- Only workflow + audit + overview may change for setup. No production app/runtime source, schema, migration, data or test assertion changes. No APK/Release/emulator/signing/publishing in this task.
- Existing integration remote commit `16468b277a9638b58be09caa5e9c7328806f9ea8` has been incorporated into local history with merge commit `ba295685412a414bf0e4f6801552f1eea261f252`; preserve branch safety and never force-push/rewrite history. Integration Android CI and dedicated PoC CI are separate evidence and must be attributed to exact SHA/run.
- Task 026CY remains dynamically unverified; no storage backend selected. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.226 Task 026DA preregistration — stage pinned HtmlUnit artifact for storage PoC CI (2026-11-28)

- Task `R3-S0-T026-PHASE-A-STORAGE-POC-CI-PINNED-ARTIFACT-STAGING-026DA` registered at start HEAD `65b75744fffc807a8936837e20f8c9d28cdc8926`, branch `storage-poc/026CZ`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Run #3 `46075715169`, job `140762833905`, exact SHA `27981073a2be52f81c329b794dab09a30eeb2a4e`, failed at Gradle dependency resolution because `org.htmlunit:htmlunit-core-js:5.3.0-legado.4` JAR was absent from root `third_party/maven`; the exact JAR is present in the pinned upstream submodule. No JUnit XML: 0 tests ran. Artifact ID `15234738341`, SHA-256 `fb27fbe28359c076d98e32360cc8e2b28492a4f953fce65b6351658b49bf07f7`.
- Run #4 `46075860117` at exact SHA `65b75744fffc807a8936837e20f8c9d28cdc8926` was in progress at checkpoint; job `140763301837`.
- Scope only `.github/workflows/storage-poc-test.yml` + audit/overview. Copy the pinned JAR from `upstream/legado/third_party/maven/...` to the corresponding root `third_party/maven/...` workspace path before Gradle, verify SHA before/after, retain root POM and license; do not change tracked dependency metadata or test assertions.
- Acceptance requires a new exact-SHA run to reach Gradle tests and emit JUnit cases. This fix does not establish storage parity or production backend acceptance. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.226 Task 026CZ remote result and Task 026DA preregistration (2026-11-28)

- Dedicated PoC workflow runs #1–#4 (`46075617806`, `46075658599`, `46075715169`, `46075860117`) all failed at `Run isolated storage PoC unit tests`; job IDs `140762525061`, `140762657600`, `140762833905`, `140763301837`. All shared the same missing local Maven artifact root cause: `org.htmlunit:htmlunit-core-js:5.3.0-legado.4`. No JUnit XML; 0 suites / 0 tests; no PoC assertions executed.
- #4 evidence artifact ID `15234364981`, 7,199 bytes, SHA-256 `d416f1278a6ac1c3f840db4a1636c9b94af761b29e4a8f03112e95e270199b69`. Runner passed capacity: 16,758,394,880 total bytes, 15,655,301,120 available, 4 vCPU. Pinned Legado exact and clean.
- Verified pinned submodule jar SHA-1 `d240cdd66f5269ed33da53cde7e4e690cee6e162`, size 1,900,654 bytes; all 12 required Rhino extension source files exist at pinned SHA. Existing Android workflow already documents these inputs.
- Task 026DA registered to restore and hash-check this jar and all 12 source files from the pinned submodule before rerunning only `:legado-runtime-poc:testDebugUnitTest`. Workflow-only fix; no production/test assertions/data/schema changes. Standing permanent authorization applies; no repeated permission request.
- Storage backend remains undecided; Task 026CY dynamic proof pending; Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.227 Task 026DA implementation checkpoint — pinned Rhino bootstrap fix staged (2026-11-28)

- Implementation commit `bd8cbafa45e37c7cb7b17137f753f4a3ab68a816`; registration `b920dcd4302d6b65bf9c164275f81f296aacc4fc`; branch `storage-poc/026CZ`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Reused the committed pinned HtmlUnit CoreJS JAR/POM/license staging step and added restore+per-file Git blob SHA checks for all 12 Rhino extension source files from the pinned submodule. No external unpinned download.
- Static workflow checks PASS. Server-side dry-run: jar 1,900,654 bytes, SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`, Git blob `d240cdd66f5269ed33da53cde7e4e690cee6e162`; POM SHA-256 `7d81c799e9835596330f00f9d197f85b27c134de929d980a6f06c4f5e6b84fbe`; license SHA-256 `3f991eff87a6212affed07c2d2cc0a8bb681a72ecefeff54f4915de7b5aa5a52`; all 12 source hashes matched pinned Git blobs.
- Corrected workflow not yet remotely executed. Next: fast-forward push branch and inspect new exact-SHA run. Prior #1–#4 remain dependency-bootstrap failures, 0 JUnit tests. No production changes; storage decision remains open; Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.228 Task 026CZ / 026DA result — storage PoC remote suite passed (2026-11-28)

- GitHub Actions run #5 / ID `46076380451`, branch `storage-poc/026CZ`, exact SHA `7be343fe65bf7b47e5e1cafbdf318d3ad89a060d`, job `140764953893`; `completed / success`. [Run](https://github.com/xkszds/badcat-legado-client/actions/runs/46076380451).
- Pinned Legado SHA exact/clean; Runner 16.76 GB total / 15.68 GB available / 4 vCPU; JDK 21.0.13, Gradle 8.14.4, Android SDK 36. Pinned HtmlUnit CoreJS jar 1,900,654 bytes SHA-256 `d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`; POM/license hashes verified; all 12 Rhino extension source Git blob hashes verified.
- Gradle `BUILD SUCCESSFUL` (1m48s, 50 actionable tasks); exact `:legado-runtime-poc:testDebugUnitTest` executed. No App or integration-contract task executed. JUnit: 2 suites / 12 tests / 0 failures / 0 errors / 0 skipped (File+journal 7, Room 5). All identity, uniqueness, transaction rollback, crash-window replay, AtomicFile backup recovery, dry-run/rollback, large TOC, concurrency and raw/parsed content separation assertions passed.
- Artifact ID `15235021302`, 17,532 bytes, SHA-256 `38a3bb562cab2ce83954b806c2822ef2e7e34405f5ad9e9162a51261026fb203`; downloaded and inspected with JUnit XML/HTML, logs and bootstrap hashes.
- **Limit:** only disposable fixtures and candidate implementations; no production data/migration, no upstream BookHelp token parity, no no-loss acceptance, and no backend selected. Task 026CY dynamic suite gate and Task 026DA workflow fix are satisfied. Further production data-owner comparison remains open. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.229 Task 026DB preregistration — generated Room implementation review (2026-11-28)

- Task `R3-S0-T026-PHASE-A-ROOM-GENERATED-IMPLEMENTATION-REVIEW-026DB` registered at start HEAD `b2d95fe`, branch `storage-poc/026CZ`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Task 026CZ run #5 `46076380451`, exact SHA `7be343fe65bf7b47e5e1cafbdf318d3ad89a060d`, passed 12/12 tests (file/journal 7, Room 5). Artifact `15235021302`, SHA-256 `38a3bb562cab2ce83954b806c2822ef2e7e34405f5ad9e9162a51261026fb203`. It contains JUnit XML/HTML and logs but not generated Room Java implementation.
- Goal: workflow-only evidence collection of generated `StoragePoCDatabase_Impl.java` and `StoragePoCDao_Impl.java` after successful tests; archive under `build/storage-poc-proof/room-generated/` with SHA-256. Inspect schema DDL, PK/index, DAO SQL and transaction wrapper. Keep tests and production sources unchanged.
- Acceptance is exact-SHA run + both generated files and checksums + reviewed DDL/DAO transaction behavior. No production Room/schema or data migration decision follows from this fixture review. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.230 Task 026DB result — Room generated code and exact-SHA test evidence (2026-11-28)

- GitHub Actions #7 / 46077006484, exact source SHA becf72968f7daa73ad19ed80829bfed8d2ea2286, job 140766991304, completed successfully. Pinned Legado SHA exact and clean.
- :legado-runtime-poc:testDebugUnitTest: Gradle BUILD SUCCESSFUL, 50 actionable tasks; JUnit 2 suites / 12 tests / 0 failures / 0 errors / 0 skipped (file+journal 7, Room 5). No :app or :integration-contract task ran.
- Artifact 15235192069, 22,025 bytes, SHA-256 21e3a8f3d9eee40666955619dbf11fed4d6b481eaa5b9d715835c18d6df2a355; includes generated Room database and DAO Java. Database SHA-256 3c023c2ca7cc04fa8e244b1a1a6c2e8d69343f4741501885e72a199a35998a7b; DAO SHA-256 3ed4c3acc41a1e55129c4bbc27600efe73b45b5ad1631c6fd1b022e9e34b6bf5.
- Generated fixture DDL: Book PK book_url; Chapter composite PK (url,book_url); unique index (book_url,chapter_index); all fixture columns NOT NULL. Generated DAO uses INSERT OR ABORT, identity-specific SELECTs and ordered TOC query. insertToc / applyBundle are wrapped in Room write transactions by generated DBUtil.performBlocking(__db,false,true,...); rollback test passed.
- Four non-fatal Room constructor warnings were observed because both Java fixtures expose no-arg and parameterized constructors; Room chooses the no-arg constructor. No warning cleanup was allowed in Task 026DB.
- Boundary: this is generated code from disposable test fixtures only; it does not select production Room, establish upstream Book/BookChapter parity, validate migration/no-loss against user data, or prove BookHelp raw-content token semantics. No production schema or data changed. Task 026DB accepted. Task 026CY remains candidate comparison only; no backend selected. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- Next: continue real data-owner parity, raw content/token and recovery comparison under a separately registered task. Do not enter Stage-1 or Task 027.


### 4.27.231 Task 026DE preregistration — BookHelp raw-content token/data-owner trace

- Task R3-S0-T026-PHASE-A-BOOKHELP-RAW-CONTENT-TOKEN-DATA-OWNER-TRACE-026DE registered at HEAD 3d83c4668be335bf61f2fa5c62542dee5d49f7b4; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Goal: read-only, evidence-indexed trace of authentic ContentSaveToken / BatchContentContext / BookHelp raw-content persistence, cacheContent lifecycle, stale-save fencing and callers; compare with Badcat's existing FileChapterContentCache and App-owned metadata/progress/history stores.
- Required outputs: exact pinned paths/line ranges, token fields and lifecycle, raw vs parsed content key/serialization, write/atomicity/partial-success/cancellation/recovery semantics, caller/data-owner matrix, proven gaps and next bounded task.
- Allowed changes: audit + this overview only; temporary notes in /tmp/task026de-bookhelp-owner/. No production/test/build/workflow/schema/data/UI changes.
- Acceptance is static source evidence only. No DTO fabrication, production backend choice, Room schema/migration/dual-write, ContentSaveToken implementation, BatchContentPort wiring, Stage-1 or Task 027.
- Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.232 Task 026DE result — BookHelp raw body / ContentSaveToken ownership trace

- Pinned upstream Book is Room table books keyed by bookUrl; BookChapter is chapters keyed by (url,bookUrl), unique (bookUrl,index), FK CASCADE to Book. BookChapter stores extensive metadata; DAO updates metadata independently.
- BookHelp raw body lives in appCtx.externalFiles/book_cache/<Book folder>/<zero-padded chapter index>-<MD5(title)>.nb. The body is written using File.writeText; optional metadata DAO update follows inside the in-process save-fence callback, not a cross-store transaction. BookHelp.saveContent defaults saveChapterMetadata=false.
- ContentSaveToken contains ContentSaveKey(bookUrl,chapterIndex), folderName and version. ContentSaveFence is a synchronized process-local ConcurrentHashMap; stale tokens are rejected, and replace increments version even on write failure. Fence generations are not persisted across process restart.
- Batch callers capture one token per chapter index before execution. BatchContentContext accepts chapter objects by index or unique URL only, rejects ambiguous duplicate URL strings, applies source content replacement, requires the captured token, records partial successes, closes in finally and returns missing chapters for fallback. JsExtensions.cacheContent unwraps Rhino objects and delegates to the active context.
- BookHelp.delContent advances the chapter fence before deletion; clearCache() / clearCache(book) delete directories without per-chapter token invalidation. A stale in-flight callback may therefore be able to repopulate a cleared folder unless another lifecycle guard intervenes; add a regression before asserting invalidation parity.
- Badcat FileChapterContentCache is a different owner and payload: filesDir/legado_chapter_cache, key sourceId + bookUrl + chapterIndex, JSON containing already parsed/purified ChapterContent and savedAt, AtomicFile, process-wide fence, 4 MiB entry / 64 MiB LRU bounds. SourceChapterContentService captures before network, parses/replaces and caches final ChapterContent; cache write errors do not discard loaded text. It is an offline cache, not BookHelp raw body persistence.
- BadcatReadingStateRepository separates progress/bookmarks SharedPreferences from history JSON SharedPreferences. The App module currently has no authentic persistent Book/BookChapter repository or raw BookHelp body store. Existing engine BookChapter is a facade DTO.
- Upstream source tests found: ContentSaveFenceTest 5 cases and BatchContentContextTest 10 cases; not run in this task and do not prove process-restart or cross-store crash recovery. Current Badcat cacheContent bridge explicitly throws because batch persistence is not wired.
- Task 026DE static trace accepted. No production changes, schema, data migration or backend selection. Raw-content parity remains NO-GO; Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.
- Next: preregister a disposable test-only raw-body + metadata + fence failure/restart/clear-cache race comparison. Do not promote the existing parsed cache or Room fixture to production.


### 4.27.233 Task 026DF preregistration — raw-body / metadata / fence recovery PoC

- Task R3-S0-T026-PHASE-A-RAW-BODY-METADATA-FENCE-RECOVERY-POC-026DF registered at HEAD 6276d626bceb8be19fbcadb83f14deba19436809; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Build a disposable test-only comparison between the pinned BookHelp behavior model (plain body file write, separately updated metadata, process-local fence) and a candidate recoverable body+metadata journal protocol.
- Deterministic cases: partial overwrite, crash between body and metadata, process restart/version reset, clear-cache with stale request in flight, replay/idempotence, body/metadata identity mismatch and rollback/no-loss hashes/counts.
- Allowed: POC test sources/resources, audit/overview, narrowly required evidence workflow output only. No production code/schema/dependency/data/UI changes.
- The legacy arm is a model based on source evidence, not execution of upstream Android BookHelp. Candidate is test-only. Exact-SHA GitHub runner evidence required.
- No backend selection, migration, dual-write, BatchContentPort, Stage-1 or Task 027. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.234 Task 026DF first remote result and corrected validation (2026-11-28)

- First exact-SHA GitHub Actions run #10 / `46078285794`, job `140771066871`, branch `storage-poc/026CZ`, SHA `c4d2172b24881002b513dd01378ae8521a062e81`: completed success. Pinned Legado SHA exact/clean; capacity gate PASS (16.76 GB total, 15.71 GB available, 4 vCPU); JDK 21 / Gradle 8.14.4 / SDK 36; `:legado-runtime-poc:testDebugUnitTest` BUILD SUCCESSFUL, 50 actionable tasks.
- JUnit 3 suites / 20 tests / 0 failures / 0 errors / 0 skipped: raw-body recovery 8, file+journal 7, Room fixture 5. Generated Room DB/DAO collection succeeded. Evidence artifact `15235938554`, 24,777 bytes, SHA-256 `ab5c4ad02709fee370120eb9a13066cf10b7524ce2db1b90e8831bfdbd80ece5`; downloaded and inspected; three JUnit XML files and generated Java/checksums verified.
- Review found the registered acceptance criteria explicitly required metadata/body identity mismatch and hash mismatch rejection, but the first 8 raw-body cases did not test these. Thus run #10 is accepted only as evidence for its exact SHA; 026DF is not yet complete.
- Correction commit `d74dfa6e04955793e191bd114e9e3bedf7756c02` updates only the disposable `RawBodyRecoveryPoCTest.kt`: journal stores expected `(bookUrl,chapterIndex)`; pre-write and replay validation reject mismatched identity or SHA-256; ninth raw-body test proves both rejections leave body/metadata/journal untouched. Static contract and `git diff --check` PASS. Pushed fast-forward to both integration and storage PoC branches.
- **Current disposition:** 026DF `in_progress`, waiting for exact-SHA remote CI on the corrected test source. No production code/schema/migration/user data/UI changes; no storage backend selected. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.


### 4.27.235 Task 026DF candidate fence comparison correction (2026-11-28)

- Review of run #12 (`46079097292`, SHA `da362216d1c3d97e7170ce36e1568179823bf8a2`, 21/21 passed) found the legacy arm tested clear-cache stale-writer resurrection, but the candidate recovery store did not yet model its own token/fence. The registered task requires generation/token comparison, so 026DF remains in progress.
- Test-only candidate correction adds synchronized `RecoveryToken(bookUrl,chapterIndex,version)` capture/advance/clear, rejects stale writes before journal/body mutation, persists token generation in the pending journal and revalidates it on replay. Clear advances generation and deletes the chapter's body/metadata/journal; fresh token writes remain allowed.
- Added tenth raw-body test covering stale writer after replacement, stale writer after clear, no resurrection, and fresh post-clear write. Only `RawBodyRecoveryPoCTest.kt` changed; static contract and `git diff --check` PASS. Exact-SHA remote CI pending.
- No production source/schema/dependency/migration/data/UI changes; no storage backend selected. Phase A OPEN; Stage-0 not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.236 Task 026DF result — raw-body recovery and candidate fence PoC accepted (2026-11-28)

- GitHub Actions run #13 / `46079480195`, job `140774864591`, branch `storage-poc/026CZ`, exact SHA `e77baf186d8e09b6948308993eade527f1054a83`: completed success. Pinned Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a` exact/clean; capacity gate PASS; JDK 21 / Gradle 8.14.4 / SDK 36; `:legado-runtime-poc:testDebugUnitTest` BUILD SUCCESSFUL in 2m, 50 actionable tasks.
- JUnit 3 suites / 22 tests / 0 failures / 0 errors / 0 skipped: raw-body recovery 10, file+journal 7, Room fixture 5. Generated Room implementation collected. Evidence artifact `15236281071`, 25,005 bytes, SHA-256 `cd9af5dab7b0675b04f3db609dbe45f2c2cf536670162aea104e1d7b78a77905`; downloaded and inspected, all three JUnit XML files independently verified.
- Raw-body coverage includes pinned BookHelp behavior model's partial overwrite, body/metadata split crash, clear-cache stale-writer resurrection, authoritative replacement fence, process-local generation reset; candidate crash replay/idempotence, body/metadata identity and hash rejection, AtomicFile old-body retention, and candidate stale-writer rejection after replace/clear with fresh post-clear write.
- Task 026DF is accepted as a **test-only** behavioral/recovery comparison. The legacy arm is a source-derived behavioral model, not execution of upstream Android BookHelp; candidate is not wired to production. Candidate token fence is process-local; this does not select a production storage owner or prove production transaction/migration/no-loss or full upstream parity.
- No production source/schema/dependency/migration/data/UI changes. No backend selected. Phase A OPEN; Stage-0 in_progress / not accepted; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED. Next mainline: continue Phase A data-owner/runtime closure review; no Stage-1 or Task 027.


### 4.27.237 Task 026DG preregistration — refresh Stage-0 gate matrix after 026CF–026DF evidence (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-STAGE0-GATE-DELTA-RECONCILIATION-026DG; registered / in progress. Start HEAD `ffdad8d65ead3004a2c8dc9701d813dc5c48efc6`; branch `integration/legado-upstream-runtime`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** the prior consolidated Stage-0 matrix (Task 026CE, review HEAD `23507bb...`) predates later evidence for AtomicFile recovery source correction (026CF), source inclusion/Host Port closure (026CG–026CS), authentic model/data ownership decisions (026CT–026CX), quarantined storage fixture (026CY/026CZ/026DF). The latest matrix is therefore stale for current Stage-0 decision-making.
- **Goal:** read-only refresh of the Stage-0 evidence matrix, preserving the original gate taxonomy while reconciling every later result and its exact SHA/scope. Explicitly separate static decisions, source changes without test execution, isolated test-only PoC, exact Runtime compile evidence, and actual production integration evidence. Identify the smallest next task(s) and ordering dependencies.
- **Allowed:** read-only current source/build/workflow/report inspection; temporary report under `/tmp/task026dg-stage0-gate-delta/`; documentation updates only to `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Required matrix:** gate; acceptance criterion; strongest exact evidence and SHA; status PASS/PARTIAL/NOT MET/NOT RUN; limits; dependency; next bounded action. Include Runtime source/API/Host Ports, ABI/R8, dependency/provenance/notices, compile/tests, data ownership/transaction/migration/recovery, AtomicFile backup recovery, Room/raw-body PoCs, UI/lifecycle/dynamic source, reproducible Stage-0 bundle.
- **De-duplication:** reuse Task 026CE matrix and existing reports for 026CC–026DF; do not rerun tests, CI, old source inventories, artifact downloads or build. Do not upgrade test fixture evidence to production acceptance.
- **Forbidden:** source/test/Gradle/dependency/workflow/manifest/license/notice/packaging/schema/database/UI/product changes; Gradle/build/test/CI/GitHub/ref update/network/NDK retrieval/database mutation/migration/device/live-source; no Phase B, Stage-1, Task 027 or backend selection.
- **Acceptance:** all current gates reconciled with immutable evidence and honest limits; explicit order of next actions; Stage-0 remains NOT ACCEPTED while any required gate is open. `git diff --check`, documentation-only diff review and mandatory reread/reconciliation.
- **Disposition:** Phase A OPEN; Stage-0 `in_progress / not accepted`; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.


### 4.27.238 Task 026DG result — refreshed Stage-0 matrix; gates remain open (2026-11-28)

- **Task:** R3-S0-T026-PHASE-A-STAGE0-GATE-DELTA-RECONCILIATION-026DG; review started at HEAD `ffdad8d65ead3004a2c8dc9701d813dc5c48efc6`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9`.
- **Report:** `/tmp/task026dg-stage0-gate-delta/RESULT.md`, 40 lines, SHA-256 `43bd6a086009f25e025797fa3dd8e60fb07fab4a14f6f8d63f61c841fae87b55`. Reconciles the 12 Stage-0 gates against Tasks 026CC–026DF and prior evidence without repeating tests, CI, source inventories or artifact downloads.
- **Current result:** source/API closure PARTIAL/NOT MET; Runtime source/dependency closure NOT MET; compile/test PARTIAL; ABI/reflection/R8 NOT MET; Host Port production wiring PARTIAL/NOT MET; logical AppRuntimeDataOwner selected but physical repositories unresolved; transaction/migration/recovery NOT MET; Book/Chapter/raw-body fixture comparison PARTIAL/NOT MET; dependency/native/SBOM PARTIAL/NOT MET; license/NOTICE NOT MET; dynamic Android/real-source/UI parity NOT RUN; reproducible Stage-0 bundle NOT DONE.
- **New evidence incorporated:** 026CF source-level AtomicFile `.bak` recovery correction, but focused Robolectric test remains NOT RUN; 026CG–026CW source/Host Port/model design inventories, still no production wiring; 026CX logical data-owner decision, physical backend deferred; 026CY/026DB/026DF disposable fixtures only; 026DF Run #13 exact SHA `e77baf186d8e09b6948308993eade527f1054a83`, 22/22 isolated tests, not production evidence.
- **Next bounded action:** separately register a focused hosted Robolectric test for `FileBookSourceCatalogLifecycleTest` (absent file, `.bak` recovery, malformed persisted catalog). Use a dedicated workflow that executes only this test; do not trigger broad `android-build.yml` for this one correction. Then reconcile source/Host Port extraction DAG and continue remaining Phase-A gates.
- **Execution boundary:** docs/report only; `git diff --check` PASS; only the two preregistered docs files modified. No Gradle/build/test/CI/GitHub/network/NDK/database/device operation; no production source or data change.
- **Disposition:** Task 026DG completed as a documentation-only evidence reconciliation. Phase A OPEN; Stage-0 `in_progress / NOT ACCEPTED`; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED; no backend/schema/migration/dual-write/Room promotion/BatchContentPort/Stage-1.


### 4.27.239 Task 026DH registration — focused hosted BookSource catalog lifecycle test (2026-11-28)

- **Task ID:** R3-S0-T026-PHASE-A-BOOKSOURCE-CATALOG-LIFECYCLE-ROBOLECTRIC-026DH; registered / in progress at HEAD `d178c1a7804c5baf4ed9091ae5b25a920c00e0cb`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Reason:** 026CF AtomicFile recovery source correction and test class exist, but focused Robolectric execution remains NOT RUN after 026DG matrix review.
- **Existing target:** `app.badcat.client.FileBookSourceCatalogLifecycleTest`, seven existing tests; includes absent base+backup, interrupted AtomicFile write with `.bak` recovery, malformed persisted JSON, and four catalog lifecycle/invalidation cases. No test source edit is authorized.
- **Goal/command:** exact hosted run of `:app:testDebugUnitTest --tests app.badcat.client.FileBookSourceCatalogLifecycleTest`; verify all seven tests, zero failures/errors/skips, exact source SHA and pinned submodule; archive JUnit/log/toolchain/capacity/hash evidence.
- **Allowed:** new `.github/workflows/catalog-lifecycle-test.yml`, audit and this overview only; temporary CI evidence under `build/catalog-lifecycle-proof/`. Dedicated branch `catalog-lifecycle/026DH` only, avoiding integration-branch broad Android workflow trigger.
- **Workflow:** capacity preflight >=8 GiB effective+available RAM and >=4 vCPU; JDK 21 / Android SDK 36 / Gradle 8.14.4; restore and hash-check pinned HtmlUnit CoreJS artifact and 12 Rhino extension sources; run only the filtered test class; upload exact-SHA JUnit XML/HTML, logs, identity and toolchain evidence.
- **Forbidden:** test/production source, Gradle dependency declarations, schema/data/UI, APK/Release/R8, broad Android build, device/live-source, Stage-1 and Task 027.
- **Disposition:** Phase A OPEN; Stage-0 in_progress / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. See audit §24.284 for complete task contract.


### 4.27.240 Task 026DH CI stall review and bounded evidence correction (2026-11-28)

- **Prior run:** GitHub Actions run `46080745396`, job `140778887055`, branch `catalog-lifecycle/026DH`, exact Badcat SHA `5463965ddd6d4ec163a02265cfbbc6380b39d664`, pinned Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Observed:** all pre-test steps pass (capacity, source/submodule, HtmlUnit and 12 Rhino hashes, JDK 21, SDK 36, Gradle 8.14.4). The single focused Gradle test step remains in_progress since `2026-11-27T23:08:34Z`; run `updated_at` is unchanged at `23:08:12Z`; job-log endpoint returned BlobNotFound while still active. No JUnit or artifact is available. Mark as stalled/unresolved, not test failure/pass; root cause unknown.
- **Workflow correction:** job timeout 50 minutes; Gradle bounded to 35 minutes with captured exit code, `--info` log and two workers. The `if: always()` evidence step now copies whatever JUnit XML/HTML exists before evaluating acceptance, records missing/zero tests and PASS/FAIL reason, hashes all evidence and then returns failure if acceptance is unmet. Upload remains unconditional.
- **Scope:** workflow + audit + overview only. Existing seven-test class and production sources remain read-only. No local test/build or production change.
- **Next:** static validate, push correction only to `catalog-lifecycle/026DH`, inspect the new exact-SHA run and artifact. Old run is not evidence. Accept only seven tests, zero failures/errors/skips, correct filtered task, and complete evidence.
- **Disposition:** 026DH in_progress; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.285.


### 4.27.241 Task 026DH result — focused hosted Robolectric test accepted (2026-11-28)

- GitHub Actions run `46080745396`, job `140778887055`, exact Badcat SHA `5463965ddd6d4ec163a02265cfbbc6380b39d664`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`: completed success. The earlier in-progress status snapshot was stale; terminal API confirms completion.
- Exact command: `:app:testDebugUnitTest --tests app.badcat.client.FileBookSourceCatalogLifecycleTest`; Gradle BUILD SUCCESSFUL in 2m33s, 59 actionable tasks. Only this filtered App test task ran; no other test task, broad build, APK or instrumentation.
- JUnit: 1 suite / 7 tests / 0 failures / 0 errors / 0 skipped. All seven case names and outcomes are recorded in audit §24.286.
- Runner gate PASS: 16.76 GB total, 15.68 GB available, 4 vCPU; pinned Legado clean; HtmlUnit JAR hash exact; 12 Rhino source blob hashes exact; JDK 21.0.13.1 / Gradle 8.14.4 / Android SDK 36.
- Artifact `15237092561`, 14,288 bytes, ZIP SHA-256 `514f9d310934183426572abaf6b2b09b6d19cedc62ca64d12f51ab96f09a09de`; independently downloaded, inspected, and all 15 internal SHA256SUMS entries verified. JUnit XML and HTML, Gradle log and identity/toolchain evidence included.
- Task 026DH focused test gap is ACCEPTED for the exact SHA above. This is only focused AtomicFile/catalog lifecycle test evidence; it does not promote Stage-0 or prove complete Runtime/catalog compatibility. Workflow hardening commit `13b71eb2ca93785652738d1f0ad9be529d4cac4b` has a separate exact-SHA validation run `46081058522` whose status was still in progress at the last poll.
- **Disposition:** Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete Legado compatibility NOT ESTABLISHED. See audit §24.286.


### 4.27.242 Task 026DH bounded workflow correction validated (2026-11-28)

- GitHub Actions run `46081058522`, job `140779876308`, exact Badcat SHA `13b71eb2ca93785652738d1f0ad9be529d4cac4b`, pinned Legado exact/clean: completed success.
- The 35-minute Gradle timeout wrapper returned exit code 0. The always-run evidence step recorded `RESULT=PASS`; JUnit 1 suite / 7 tests / 0 failures / 0 errors / 0 skipped; only `:app:testDebugUnitTest` test task. No other test target.
- Artifact `15236718860`, 76,113 bytes, SHA-256 `52c71d651b2a99e1f5e7968d96efa93494fb6bbeaf2851a9e1caee0f675a2502`; downloaded and independently verified all 16 internal hash entries. Evidence includes exit code, Gradle `--info` log, JUnit XML/HTML, source/capacity/toolchain/provenance.
- Capacity PASS: 16.76 GB total / 15.76 GB available / 4 vCPU. JDK 21 / Gradle 8.14.4 / SDK 36.
- Workflow correction accepted. Commit `408beae6429816e07c515950df1605135f7d3d1f` adds path filters to avoid docs-only reruns; exact-SHA run `46081271543` was pending at the last poll. See audit §24.287.
- Task 026DH accepted; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED.


### 4.27.243 Task 026DI preregistration — exact source / caller / Host Port / dependency extraction DAG (2026-11-28)

- Start branch `integration/legado-upstream-runtime`, HEAD `b93cf723cc6a982b7231981060ebf787ce12d63d`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Consolidates 026CG/026CH source-path and extraction-wave work with 026CS–026CW method/port/model/ownership/construction evidence into a single path-exact, deduplicated DAG. Reuse prior reports and hashes; do not repeat broad scans.
- Outputs: exact upstream file/SHA/FQCN/declaration descriptors and callers; local equivalents/deltas; dependency roots by category; Host Port operation semantics and actual implementation status; module/source-set closure; dependency-ordered waves; tests/rollback/stop gates; explicit unknowns.
- Allowed tracked files: this overview + Stage-0 audit only; temp output `/tmp/task026di-extraction-dag/`. No source/test/Gradle/dependency/workflow/manifest/license/packaging/schema/database/data/UI changes; no build/test/CI/GitHub/ref update/push/network/NDK/device/live source; no backend selection or Stage-1/Task 027.
- Acceptance requires no unowned edge silently assigned to Runtime, no Runtime→App/DAO/cycle, exact authentic-source vs DTO/fixture distinction, all known callers/dependencies traced or explicitly blocked, and declaration-only ports not misreported as implemented.
- **Disposition:** documentation-only Phase-A DAG task completed; accepted as static DAG only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.288.


### 4.27.244 Task 026DI result — exact source/port/dependency DAG consolidated (2026-11-28)

- Review branch `integration/legado-upstream-runtime`, exact Badcat HEAD at review `b93cf723cc6a982b7231981060ebf787ce12d63d`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`; pinned submodule clean and all 33 candidate source hashes match.
- Consolidated 33 candidate files: 3 present locally (2 byte-identical, 1 adapted), 30 absent (27 Runtime candidates, 2 App bridges, 1 LoginUiV2 owner open); 489 import edges across 29 roots; 37 Host Port rows; 22 dependency prefixes. Existing evidence reused; no broad scan repeated.
- Extraction waves: W1 models/rules 11; W2 Rhino/JS 7; W3 source/analyzer 5; W4 WebBook/search/TOC/content 7; W5 App-only/selective host 3. Exact file/hash/declaration/source-set/import-edge table: `/tmp/task026di-extraction-dag/source-port-dependency-dag.tsv`; transitive closure: `transitive-source-closure.tsv`.
- 32 lexical AnalyzeUrl reference entries and 8 batch/save/token caller files retained. 026DJ refines the former to 29 actual constructor-caller files / 57 callsites, with declaration/type-only/false-positive entries separately identified. 68 annotated JS declarations (48 JsExtensions + 20 JsEncodeUtils) were joined by exact overload arity to method/Host Port dispositions, zero unmapped; source-level only, not compiled JVM/DEX ABI.
- Only five RuntimeHostPort interfaces are declared; none has a production adapter/factory/consumer. Missing families include model repositories, variables, content save/fence, cookies/session, HTTP, file/archive, shared JS scope, resources/config, device environment and login/action callbacks. Full CoroutineContext/SuppressSourceNavigation is not carried by current SourceExecutionContext.
- Current graph remains App -> integration-contract/runtime/rhino and POC -> Rhino. Runtime has no Rhino project edge and no Runtime -> App/DAO/contract edge. Runtime direct dependencies: coroutines-core 1.11.0, Gson 2.14.0, AndroidX annotation 1.10.0; remaining candidate dependencies and native/license provenance are unresolved.
- 026DH path-filter validation Run `46081271543` at exact SHA `408beae6429816e07c515950df1605135f7d3d1f` completed success: JUnit 7/7, 0 failures/errors/skips; artifact `15237387022`, ZIP SHA-256 `05a8687cc5c33ce12f5e9bb6d94ee55459b6ac50bd867d971e2d4829b61aa128`; all 16 internal hashes verified. Catalog-only evidence.
- Report hashes: RESULT `6b6dea4efaf49e9df561699eb9f94b5bde501eb099ab71b931b22f8db29b16dc`; source DAG `bcc1873ddebfe111e1b0b80507e0785cebeba63058ca2cb5bb8005ab2ada9fb2`; transitive closure `732d31f1214839378a9d28f389cdd3b22737f345f41a76f40dddf7128cf2992b`; JS method map `08f18dedb3cfaa080ac70272c42644497b9a5f7812d4869e4d94c8da01049183`; output hash manifest `abb81b1398a1f35fb94dcee6cf6792ffea0b46f08df5d327b99fc3edba852c1e`.
- Static documentation-only task; no source/build/test/CI. **Task 026DI accepted as static DAG only**. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.289.


### 4.27.245 Task 026DJ preregistration — AnalyzeUrl method-level caller partition (2026-11-28)

- Start branch `integration/legado-upstream-runtime`, HEAD `263ee8cbf9a1ecb9d8aec31128a1040e6b1d769c`; fixed Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Trigger: 026DI retains 32 AnalyzeUrl caller files but source-runtime vs product-only usage remains unresolved. The class combines authentic source request/JS behavior with Glide, Media3, WebView, Activity, RSS/audio/video and product consumers.
- Output: exact callsite/line/argument inventory; method/property/result use matrix; per-caller classification; minimal source API; App-only adapters; unresolved dynamic/reflection paths.
- Reuse only the pinned 32-file inventory and 026CS/026DI artifacts; no broad repository scan or 703-row import scan.
- Allowed tracked files: audit + this overview only; temp directory `/tmp/task026dj-analyzeurl-partition/`. No source/test/Gradle/dependency/workflow/manifest/license/schema/database/data/UI changes; no build/test/CI/GitHub/ref update/push/network/NDK/device/live-source.
- **Disposition:** documentation-only Phase-A caller-boundary task registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.290.


### 4.27.246 Task 026DJ result — AnalyzeUrl caller and product boundary partition (2026-11-28)

- Pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`; AnalyzeUrl.kt SHA-256 `f7ba074137c8e3a847dc7bbf9465c7fd9318646c5670c144300e7959fb931a9b`; all 32 original lexical reference paths exist.
- **Count correction:** the 32-file list is not 32 constructor-caller files. Strict matching finds 29 actual caller files / 57 constructor callsites. One entry is the class declaration; one is CurlAnalyzeUrlConverter type-only (UrlOption/paramPattern); one is CurlAnalyzeUrlDialog false positive. This corrects the earlier 026CT/026DI wording.
- Partition: source-runtime 5 files / 23 calls; App host adapters 8 files / 9 calls; App product-only 16 files / 25 calls; three non-caller entries. Exact line/function/argument/member/file-hash evidence: `/tmp/task026dj-analyzeurl-partition/callsite-member-uses.tsv`; 32-file classification: `caller-partition.tsv`.
- Runtime-required: AnalyzeRule, JsExtensions, BookChapterList, BookContent, WebBook. App host: BookHelp image fetch, DirectLinkUpload, Glide loaders/fetcher, LocalBook file access, WebViewModel and BottomWebViewDialog. App product: review, dictionary, RSS, audio/video, cover, theme, background, WebDAV and UI.
- AnalyzeUrl retains authentic 16-parameter model binding, full CoroutineContext, URL/JS semantics, response/stream behavior and UrlOption JSON contract. HTTP/cookie/cache/file/archive/JS scope/WebView/verification/device/rate-limit operations require typed Host Ports. upload/File, GlideUrl, Media3 getMediaItem, WebDAV serverID and UI urlNoQuery remain App-side.
- Artifacts: callsite matrix SHA `64ba8e872517b5eafd22a60a45dc356fcb24a6ca42dc969784f34277377da05b`; caller partition SHA `0d66c0d81b7e1e577320becf74d9bd995d62f281fb80669444f364a2926843c5`; API boundary SHA `dbad74b7a5598a8bff459d0167b277fd235ebd33db9910df1d0f646cf7924850`; report SHA `71fea58f55b66fe6f495b434a0862371c06464180d549ccd0c0c1c38fa612855`; output hash manifest SHA `b8258e48afb58265aeecac9dc82aa9cf2da60881f2f5f787ceaef7d3b6481f44`.
- Static source inspection only; no production/test/build/CI/ref update. One read-only poll of the prior integration run was used only for monitoring. Task 026DJ accepted as a static partition; dynamic JS/reflection and compiled ABI remain open. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.291.

### 4.27.247 Task 026DK preregistration — BaseSource / JsExtensions lifecycle call graph (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD f3d60faf7b5454d6c0a6978f16d46eedac882d50; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Scope: exact BaseSource declaration/parent interfaces/annotations; all direct implementors and overrides; book-source lifecycle callers; inherited JsExtensions/JsEncodeUtils operation reachability; typed Host Port owner and actual adapter status; source-vs-RSS/HttpTTS/product split; full CoroutineContext/shared-scope/variables/login/close propagation.
- Reuse 026CS 68-method mapping, 026DI source/port DAG, 026DJ AnalyzeUrl partition and 026CT–026CW model/ownership/rebind evidence. No broad scan or repeated method inventory.
- Outputs: line-exact BaseSource API and implementor matrix; method/caller/receiver graph; host-operation reachability; lifecycle sequence; minimal book-source Runtime inheritance set; explicit dynamic/ABI blockers.
- Allowed tracked files: audit + this overview only; temporary evidence /tmp/task026dk-basesource-js-callgraph/. No source/test/Gradle/dependency/workflow/manifest/license/schema/database/data/UI change; no build/test/CI/GitHub/ref update/push/network/NDK/device/live-source.
- **Disposition:** documentation-only Phase-A call-graph task registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.292.

### 4.27.248 Task 026DK scope amendment — Rhino public Java surface exceeds the 68 annotated methods (2026-11-28)

- The 68-row 026CS/026DI inventory is the annotated WebView bridge subset, not the full Rhino-visible API. BaseSource.evalJS binds the source object as java/source/sourceApi; NativeBaseSource wraps BookSource/RssSource/HttpTTS through NativeJavaObject and only filters property-style setters. It does not filter methods by @JavascriptInterface.
- JsExtensions/JsEncodeUtils expose additional public unannotated methods, and JS-source execution binds JsSourceEngine itself as java plus BookSource as source/sourceApi. These are distinct public surfaces.
- 026DK now adds exact public-method/overload inventory and wrapper path reconciliation while reusing the existing 68 annotated rows; no broad scan. Runtime reflection/R8/DEX proof remains a separate gate. See audit §24.292.1.


### 4.27.249 Task 026DK result — BaseSource/JsExtensions and complete source-declared JS surface (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; submodule clean. Start Badcat HEAD f3d60faf7b5454d6c0a6978f16d46eedac882d50.
- **Important correction:** 026CS/026DI's 68 methods are only 48 annotated JsExtensions + 20 annotated JsEncodeUtils methods. Rhino NativeJavaObject exposes public-method candidates; NativeBaseSource does not filter by @JavascriptInterface, only setter aliases/property writes. The annotated map is not the full Rhino API.
- Bounded inventory: 275 source-declared public/internal methods across BaseSource (29), BookSource (25), JsExtensions (118), JsEncodeUtils (30), JsSourceEngine (7), AnalyzeRule (23), AnalyzeUrl (20), RssJsExtensions (17), RegexJsExtensions (6); 87 annotated / 188 unannotated. BaseSource has six properties; BookSource 33 (six inherited overrides + 27 own); AnalyzeUrl six public properties. 25 extra App bridge methods are separately inventoried.
- All 118 JsExtensions methods have exact implementation/port mapping; zero unmapped. All 30 JsEncodeUtils methods have crypto dependency/behavior mapping. 139 BaseSource-name callsite candidates across 50 files are retained with source hashes; generic getVariable/putVariable/evalJS hits are explicitly not treated as fully receiver-type-resolved.
- BaseSource production implementors: BookSource (primary model), RssSource (RSS product), HttpTTS (TTS product), BookCover nested adapter (image helper); SourceNavigationBridge is an ephemeral delegate. JsExtensions implementors: BaseSource, AnalyzeRule, AnalyzeUrl, JsSourceEngine, RssJsExtensions. JsEncodeUtils implementors: JsExtensions and RegexJsExtensions.
- JS bindings differ: BaseSource.evalJS defaults java/source/sourceApi to the same source but bindingsConfig can replace java; JsSourceEngine, AnalyzeRule and AnalyzeUrl each bind a different java object. RssJsExtensions/SourceLoginJsExtensions/LegacyReviewJsExtensions are App-only script bridges; WebJsExtensions/SourceNavigationBridge are WebView bridges. ReadOnlyJavaObject protects rule models/BookChapter; cacheContent unwraps wrappers to preserve chapter identity.
- Lifecycle includes SharedJsScope identity/invalidation, BookSource upsert/delete, login reentry guard, callback execution, batch context set/clear and navigation context restoration. BaseSource.evalJS relies on ambient RhinoContext; SharedJsScope remote jsLib fetch uses runBlocking without caller context, leaving a cancellation blocker.
- ProGuard keeps classes implementing JsExtensions and data.entities members; Release minification is enabled, but no exact Release DEX/reflection proof was run. Existing HostPort declarations remain declaration-only; no production adapter was proven.
- Artifacts live on the server at /tmp/task026dk-basesource-js-callgraph/. Key hashes: public API 5393239cd9283e7e7a2bf5e2de4b3d827424c981984d57d4487a2143bec5c229; exact JsExtensions map 4aa76f0b3898000e3a05f9f4b3982be; crypto map 999a6687ff4a5216bec3bee6d2d32afb456eedea44999f705b6b1b1b02bf7f40; result 3247f03c255ccc9e5d695fad66e9939dccc22912a3bd26209cc27b4c1da66ebe; output hash manifest 25134a6c98f89eb1ae7ba92c94821f532dc1a50c04fb5bd721a3518ba0e8644a.
- Static validation passed: 36 source hashes, five reused input hashes, all output hashes; 275 methods/87 annotations; 118 JsExtensions mapped/zero unmapped; 30 crypto methods; 78 properties; 139 caller candidates/50 files; 15 implementors; 11 binding surfaces; 25 App bridge methods.
- Task 026DK accepted as static audit only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.293.

### 4.27.250 Task 026DL preregistration — RuntimeHostPort/App adapter wiring (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD b94d27aa85a1d24408bab1861a2d17ad3be69c7f; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Audit actual wiring of RuntimeHostPort interfaces and existing App adapters: RhinoSourceScriptRuntime, RhinoSafeSourceJavaExtensions, DefaultProcessCookieBridge, BadcatWebViewPurificationAdapter, UpstreamLegadoCssRuleAdapter and FlexStyleLayoutAdapter.
- Distinguish production callsites from test-only use, helper-only classes, declaration-only interfaces and default unsupported lambdas. Compare each actual implementation with 026DI/026DK's exact method/port inventory.
- Outputs: interface/method/reference matrix; runtime construction/caller graph; adapter and lambda wiring; cookie lifecycle; 118 JsExtensions + 30 JsEncodeUtils operation-to-adapter matrix; explicit gaps for authentic BookSource identity, batch content, shared scope, login/state, HTTP, file/archive, UI/verification and cancellation.
- Allowed tracked files: audit + overview only; temp evidence /tmp/task026dl-hostport-adapter-wiring/. No source/test/Gradle/dependency/workflow/manifest/license/schema/database/data/UI change; no build/test/CI/ref update/push/network/NDK/device.
- **Disposition:** documentation-only Phase-A adapter-wiring audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.294.


### 4.27.251 Task 026DL result — RuntimeHostPort versus App adapter wiring (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start Badcat HEAD b94d27aa85a1d24408bab1861a2d17ad3be69c7f.
- legado-runtime declares five RuntimeHostPort interfaces / six methods, but app/src/main has zero references and no production implementation. Its contract test has 18 tests only.
- The actual App path uses a separate integration-contract SourceScriptRuntime and RhinoSourceScriptRuntime. It consumes custom app.badcat.engine.BookSource/rawJson, not upstream BookSource/BaseSource. java is an allowlisted RhinoSafeSourceJavaExtensions; source is a login-only wrapper; java.getSource returns a Map; cache/cookie are custom helpers.
- RhinoSafeSourceJavaExtensions has 150 public / 38 private declarations. Upstream JsExtensions coverage by name/source arity is 84 matches, four arity mismatches and 30 missing declarations (17 unique names). JsEncodeUtils is 28 matches/two mismatches; BaseSource login wrapper is 11 matches/18 missing. cacheContent throws, getBatchContext is null, navigation context is empty.
- Real App HTTP/cookie/login/key-value/file-cache adapters already exist and should be reused behind typed Host Ports. SharedPreferencesSourceCookieJar is used by OkHttp, but DefaultProcessCookieBridge is test-only; WebView CookieManager sync is unproven. Login UI runtime has no HTTP/cookie write injection; catalog runtime is partial; reading factory is richer but still custom.
- BadcatWebViewPurificationAdapter is visible-page AdMark injection, not HiddenWebViewPort. UpstreamLegadoCssRuleAdapter is test-only; FlexStyleLayoutAdapter unreferenced.
- No RuntimeHostPort HTTP/cookie/cache/file/state/batch/device/concurrency/archive/font/reader-theme ports or production UI/WebView/browser/CAPTCHA/event adapters are wired. SourceExecutionContext has Job only; WEBJS_RULE bootstrap factory is missing. HTTP closures use runBlocking, breaking caller cancellation.
- Artifacts: /tmp/task026dl-hostport-adapter-wiring/. Key hashes: bridge coverage a56263f472b6ec99e70fd08f4037a9bea378d202415c0b153429e323dac70dee; adapter ownership a67c3dc575b69971385b12282430b7a68effe26d856cd86b91eaaa4e10b4b37c; source manifest 0a53a32141489f59a2cc50cafb256656c6e0cd04d58ce1439a68aa2100cd683f; result 61422a7b8cc9a5b0316b20d2c0d735c8da110fe1008e2b77077ebfc8ceee61a3; output manifest 54ffc6aa767373cf9d25f296316522513801022f0fb66de21e16c40adc2b738f.
- Validation: 39 source hashes, six reused input hashes and all output hashes pass; five interfaces/six methods/zero App main refs; 18 contract tests inspected, not run; 150 public/38 private bridge methods; method coverage 84/4/30, 28/2/0, 11/0/18; six runtime construction/default sites; 22 constructor defaults; 15 adapter rows.
- Task 026DL accepted as static wiring audit only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.295.

### 4.27.252 Task 026DM preregistration — Runtime convergence route decision (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 14a579b71a331375e394adcb8325eb93602a08ab; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Compare expanding the custom Rhino runtime, integrating the pinned upstream runtime behind App Host Ports, and a DTO/facade hybrid.
- Preserve Badcat UI and App single-writer data ownership; require authentic BookSource/BaseSource identity at the script boundary; reuse existing App HTTP/cookie/login/file/cache adapters rather than duplicate them.
- Reconcile module topology: legado-runtime Android library, legado-rhino Android library, integration-contract Kotlin/JVM custom contracts, and isolated legado-runtime-poc not consumed by App.
- Deliver module/option matrix, selected route, model identity contract, adapter reuse map, rejected options and staged acceptance gates. Documentation only; no build/test/CI/source/dependency/UI changes.
- **Disposition:** documentation-only Phase-A route decision registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.296.


### 4.27.253 Task 026DM result — Runtime convergence route selected (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start Badcat HEAD 14a579b71a331375e394adcb8325eb93602a08ab.
- Module topology: :app consumes :integration-contract, :legado-runtime and :legado-rhino; not :legado-runtime-poc. :legado-runtime is an Android library but currently compiles only seven upstream rule models + GsonExtensions, not the core BaseSource/BookSource/Book/Chapter/AnalyzeRule/AnalyzeUrl/JS runtime. :integration-contract is JVM/custom DTO contract. :legado-runtime-poc is quarantined and not an App dependency.
- Upstream BookSource is Parcelable + Room @Entity and implements BaseSource. BaseSource extends JsExtensions but directly depends on AppConfig, CookieStore, CacheManager, ConcurrentRateLimiter and SharedJsScope. Exact source placement requires typed ports and Room/helper closure.
- **Selected route:** direct pinned upstream runtime source closure behind typed App Host Ports in :legado-runtime (or an equally acyclic Android runtime source set). Reject expanding the custom Rhino runtime, DTO/facade as core source object, or importing the entire upstream app.
- App remains sole persistence writer and UI owner. One live upstream BookSource/BaseSource/Book/BookChapter graph must reach Rhino; no Map/custom DTO at the script boundary. Existing OkHttp/cookie/login/key-value/file-cache/rate-limit/device adapters should be reused behind ports. Room KSP consumption of a library-defined BookSource is an explicit compile gate.
- Next stages: exact module/source manifest; HostPort contract; source closure compile; App adapter wiring; JVM/Rhino/R8 ABI; batch/content transactions; semantic/security/cancellation/UI parity; native provenance/SBOM/licenses; exact-head Stage-0 bundle.
- Artifacts: /tmp/task026dm-runtime-convergence/. Key hashes: module topology 4837c454ab45c7dffeec4d18732ecb4959e40bc225a01ae86a3487ca01b83bfd; route decision 2dc9bb054067646bd773c689a81903edcde100d8c715e17dbbc25730360e9caf; model identity fb06dc5e7d84dbf0fdff7763e36f8f33fa57d55559ce9c6659a49c4ead76b1cb; source manifest da97953bc62d433c7e55d322daa84cff68e052edc69be1463ff25a9de4690ef0; result 1e1ced178f00e3381d156ac2a7f1d374b203a6d3dd6784f08d5864f3bb1d32e2; output manifest ad40b671eb1f81600184d84c5fd512ed74511519e0a437076f64cfc6ce55e76d.
- Validation: 27 source hashes, nine reused input hashes and all output hashes pass; pinned SHA/clean status pass.
- Task 026DM accepted as a static route decision only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.297.

### 4.27.254 Task 026DN preregistration — BookSource/BaseSource exact model placement (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 5ad5729312332216d67d775ae686cf517ed3ccfe; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Resolve exact source/import/dependency DAG for pinned BaseSource, BookSource, Book, BookChapter and rule/constant/converter classes; classify Android/Room/Parcelable/Gson and App-host dependencies.
- Determine acyclic module placement across app, integration-contract, legado-runtime, legado-rhino and isolated legado-runtime-poc. Preserve one authoritative BookSource object and App single-writer persistence; no runtime -> app dependency or script-visible DTO substitution.
- Reuse 026DI/026DK/026DL/026DM artifacts; no repeat of method/adapter inventories. Documentation only; no source/build/dependency/test/CI/data/UI changes.
- **Disposition:** documentation-only Phase-A model placement audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.298.


### 4.27.255 Task 026DN result — App-hosted pinned source set and data-owner gaps (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start Badcat HEAD 5ad5729312332216d67d775ae686cf517ed3ccfe.
- Ten pinned core files contain 386 direct imports; 170 are App host/product imports. BaseSource, BookSource, Book, BookChapter, AnalyzeRule, AnalyzeUrl, JsExtensions, JsEncodeUtils, JsSourceEngine and SharedJsScope are too App-coupled to move as-is into :legado-runtime.
- **Placement:** compile exact pinned upstream classes in an App-hosted source set under original FQCNs. :legado-runtime supplies typed HostPorts + existing rule models/GsonExtensions; :legado-rhino supplies Rhino; integration-contract remains transitional; legado-runtime-poc remains quarantined. No runtime -> app dependency.
- App currently lacks kotlin-parcelize and Room runtime; upstream BookSource/Book/BookChapter require Parcelize/Room annotations. No appDb/RoomDatabase exists, but upstream Book/Chapter call appDb; replace with App repository ports. Room KSP only if an App Room database is selected.
- Current App writers: FileBookSourceCatalog for source JSON (AtomicFile, preserves unknown fields) and FileChapterContentCache for raw content (AtomicFile, process lock, save fence, 4 MiB entry / 64 MiB cache). Both currently use custom DTOs/tokens, not upstream object identity.
- **Blocker:** no durable Book metadata or TOC metadata owner exists in app/src/main; BookCandidate/BookDetail are transient and SourceBookActivity chapter lists are in memory. Book/BookChapter single-writer ownership is NOT ESTABLISHED.
- Require one live upstream BookSource/BaseSource/Book/BookChapter graph at the script boundary; custom DTOs only at import/export/UI edges. Next task 026DO defines Book/Chapter persistence and ContentSaveToken/BatchContentContext transaction.
- Artifacts: /tmp/task026dn-booksource-model-placement/. Key hashes: source import matrix e3ac7c80a42ba1d89de53613e8c85c172e3ccdacaf33c0fc1434fa14afe70176; module placement 5f72b5fd625d20ba7e633a5c91020289623620f9b7ae144f04ffaa4cf798bdba; source manifest 38701614378f03120e730438e367aa1eea48f86ff356d8d3305ed15e6567c28e; result dd6b68e6230214e84edb3fdf42827b022644baf2ef1cead3e99648bdfe9f42ef; output manifest f8bdcbee2dd366ef358497128074755bdba84b89df41773ce52ac3f9f315bed5.
- Validation: 27 source hashes, nine reused inputs and all output hashes pass; 386 imports accounted; 15-entry source allowlist.
- Task 026DN accepted as static placement audit with Book/Chapter metadata owner blocked. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.299.


### 4.27.255 Task 026DN result — App-hosted pinned source set and data-owner gaps (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start Badcat HEAD 5ad5729312332216d67d775ae686cf517ed3ccfe.
- Ten pinned core files contain 386 direct imports; 170 are App host/product imports. BaseSource, BookSource, Book, BookChapter, AnalyzeRule, AnalyzeUrl, JsExtensions, JsEncodeUtils, JsSourceEngine and SharedJsScope are too App-coupled to move as-is into :legado-runtime.
- **Placement:** compile exact pinned upstream classes in an App-hosted source set under original FQCNs. :legado-runtime supplies typed HostPorts + existing rule models/GsonExtensions; :legado-rhino supplies Rhino; integration-contract remains transitional; legado-runtime-poc remains quarantined. No runtime -> app dependency.
- App currently lacks kotlin-parcelize and Room runtime; upstream BookSource/Book/BookChapter require Parcelize/Room annotations. No appDb/RoomDatabase exists, but upstream Book/Chapter call appDb; replace with App repository ports. Room KSP only if an App Room database is selected.
- Current App writers: FileBookSourceCatalog for source JSON (AtomicFile, preserves unknown fields) and FileChapterContentCache for raw content (AtomicFile, process lock, save fence, 4 MiB entry / 64 MiB cache). Both currently use custom DTOs/tokens, not upstream object identity.
- **Blocker:** no durable Book metadata or TOC metadata owner exists in app/src/main; BookCandidate/BookDetail are transient and SourceBookActivity chapter lists are in memory. Book/BookChapter single-writer ownership is NOT ESTABLISHED.
- Require one live upstream BookSource/BaseSource/Book/BookChapter graph at the script boundary; custom DTOs only at import/export/UI edges. Next task 026DO defines Book/Chapter persistence and ContentSaveToken/BatchContentContext transaction.
- Artifacts: /tmp/task026dn-booksource-model-placement/. Key hashes: source import matrix e3ac7c80a42ba1d89de53613e8c85c172e3ccdacaf33c0fc1434fa14afe70176; module placement 5f72b5fd625d20ba7e633a5c91020289623620f9b7ae144f04ffaa4cf798bdba; source manifest 38701614378f03120e730438e367aa1eea48f86ff356d8d3305ed15e6567c28e; result dd6b68e6230214e84edb3fdf42827b022644baf2ef1cead3e99648bdfe9f42ef; output manifest f8bdcbee2dd366ef358497128074755bdba84b89df41773ce52ac3f9f315bed5.
- Validation: 27 source hashes, nine reused inputs and all output hashes pass; 386 imports accounted; 15-entry source allowlist.
- Task 026DN accepted as static placement audit with Book/Chapter metadata owner blocked. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.299.

### 4.27.256 Task 026DO preregistration — Book/Chapter persistence and batch content transaction (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 101370d748bebceba83fec38b71e56f90caf852b; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Define App-owned Book/BookChapter metadata and TOC repository plus raw-content commit/recovery protocol. Reconcile upstream ContentSaveToken/ContentSaveFence/BatchContentContext/BookHelp.saveContent with custom ChapterContentSaveToken/FileChapterContentCache.
- Preserve exact chapter identity/index, duplicate URL ambiguity rejection, token snapshots, CoroutineContext cancellation, missing-chapter fallback and event order; reuse FileChapterContentCache only if atomic file+metadata semantics are safe.
- Reuse 026DN/026DL/026DI evidence and existing focused cache tests. Documentation only; no source/schema/database/test/build/CI/data/UI changes.
- **Disposition:** documentation-only Phase-A persistence transaction design registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.300.


### 4.27.257 Task 026DO result — Book/Chapter metadata and content commit protocol (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start Badcat HEAD 101370d748bebceba83fec38b71e56f90caf852b.
- Upstream ContentSaveToken captures bookUrl/index/folderName/version; ContentSaveFence is process-local. BatchContentContext carries exact BookSource/Book/BookChapter objects, full CoroutineContext and per-chapter token snapshots; duplicate URL is rejected unless unique, numeric IDs rejected, content replacement applied, missing chapters returned for single-chapter fallback.
- Current FileChapterContentCache uses AtomicFile, process-wide Mutex/fence, private filesDir, 4 MiB entry/64 MiB total limits; its custom token includes sourceId but lacks folderName/durable generation. SourceChapterContentService is single-chapter only; cacheContent/getBatchContext are unsupported in the custom runtime.
- **Design:** one App Room DB/DAO owner for Book/BookChapter metadata and TOC; FileBookSourceCatalog remains source writer; FileChapterContentCache remains private raw-content adapter. Add ContentCommitJournal + ChapterContentRecord keyed by sourceId/bookUrl/index; generation-specific immutable AtomicFile files; one ContentCommitCoordinator; update DB pointer and journal in one transaction; emit events only after commit; clean old files idempotently.
- Crash recovery: PREPARED/staged/COMMITTED states; stale generation rejected; old file remains until DB pointer commit; interrupted file or metadata writes recover without deleting the last committed content.
- Preserve full BatchContentContext identity, duplicate URL rules, token snapshots, cancellation, close/late callback rejection, missing-chapter fallback and event order. Migrate old URL/index cache entries idempotently; no old cache deletion before new pointer commit.
- Existing tests inspected, not run: save fence 7; FileChapterContentCache 7; AtomicFile cache 4. No upstream BatchContentContext tests found. 17 failure-injection cases specified.
- Artifacts: /tmp/task026do-book-chapter-transaction/. Key hashes: upstream contract 49a7d1499856c4493620586d49bcdf18a525703d18124ac5205ee92a5685cba6; token diff aaf5a6b7e5e4debfb08e93cd9b90cc4847b5043b626078442542506cda4426be; commit protocol 4ee94da0e793b399c62b1b983fc7e0001494029989da1a4451d7e30ff7af02f8; source manifest 78700ac79f145db3577f5adb0ad12202e477c6e801678d3bb69b696ee0ed38d2; result 022d7450be3364f6498497b6b3a6e7558747de3e25c57507c4fdbe69239a414d; output manifest ee0d19adab47758cc26f98d6f86ff88d4b113a2e3a8a8c7bce88615e9faddb69.
- Validation: 16 source hashes, six reused inputs and all output hashes pass; pinned SHA/clean status pass; no build/test/CI.
- Task 026DO accepted as a static persistence/transaction design only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.301.


### 4.27.258 Task 026DP preregistration — exact Book/Chapter metadata and content commit contracts (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD e2dbccc37010cd53c1124c33a5cf8e07a2bef410; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Specify exact typed App-owned Book/BookChapter metadata and TOC DAO/repository contracts, generation-specific content file store, journal state machine/recovery, ContentCommitCoordinator, upstream token/batch HostPort bridge and deterministic failure-injection seams.
- Preserve exact upstream Book/BookChapter identity, chapter index and duplicate-URL ambiguity rules, folderName/version token behavior, full CoroutineContext cancellation, per-chapter token snapshots, missing-chapter fallback and event-after-commit ordering.
- Reconcile 026DN/026DO/026DL evidence with pinned upstream callers and existing FileBookSourceCatalog/FileChapterContentCache implementations/tests. Do not repeat source/JS API inventories.
- Allowed tracked files: audit + this overview only; temporary evidence /tmp/task026dp-book-chapter-commit-contracts/.
- Exclusions: no production/test source, schema/database/data, Gradle/dependency/workflow, manifest/license/packaging, UI, build/test/CI/GitHub/push/ref update, device/live-source or persistence implementation; no schema freeze, Stage-1 or Task 027.
- **Disposition:** documentation-only Phase-A contract specification registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.302.


### 4.27.259 Task 026DP result — typed Book/Chapter persistence and content-commit contracts (2026-11-28)

- Pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD e2dbccc37010cd53c1124c33a5cf8e07a2bef410; registration commit cec51dc5a598554f0010d0e61891b925716db097.
- Exact Book (34 fields) and BookChapter (17 fields) remain the model types. Proposed minimal App Room DB + narrow typed appDb facade; do not import upstream 26-entity AppDatabase. App currently has no Room runtime/database/KSP wiring.
- Defined Book/Chapter DAO facade, ContentCommitCoordinator API, journal/generation state machine, recovery rules, migration constraints and 25 failure-injection tests. Existing 49 upstream/App tests inspected, not run.
- Corrected content key to upstream (bookUrl,index); sourceId is only provenance. Durable fence semantics preserve repeated writeIfCurrent and failed authoritative replacement invalidation.
- Blockers: BookMemo/ReadRecord owners absent; BookChapter persisted duplicate-URL constraint conflicts with in-memory batch URL twins; direct BookHelp file paths and sourceId migration are not closed. No schema freeze or implementation.
- Artifacts /tmp/task026dp-book-chapter-commit-contracts/; 26 source hashes + 14 input hashes + output manifest validated. Docs-only commit; no build/test/CI.
- **Disposition:** Task 026DP accepted as static contract design only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DQ source/Gradle closure and compile-only proof plan; no Room implementation yet. See audit §24.303.


### 4.27.260 Task 026DQ preregistration — Book/Chapter AppDb facade compile closure (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 550fa0d9dbeb4313af27ed0bdb6c06f43412f16d; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Audit exact source/import/symbol closure for pinned Book, BookChapter, BookSource, BatchContentContext and BookHelp plus the minimal typed appDb facade. Determine Room/Parcelize/KSP/Android dependencies, excluded full upstream AppDatabase/DAO/product surface and acyclic source-set placement.
- Deliver symbol/import DAG, appDb signature/caller matrix, Gradle dependency delta proposal, compile-only task plan and unresolved compile/runtime/data blockers. Static audit only.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dq-book-chapter-compile-closure/.
- Exclusions: no source/test/Gradle/dependency/workflow/schema/database/data/manifest/license/UI changes; no build/test/CI/GitHub/push/ref update/device/live-source; no Room installation or persistence implementation; no Stage-1/Task 027.
- **Disposition:** documentation-only Phase-A compile-closure audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. See audit §24.304.


### 4.27.261 Task 026DQ result — Book/Chapter AppDb compile closure (2026-11-28)

- Pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD 550fa0d9dbeb4313af27ed0bdb6c06f43412f16d; registration commit 30baecccd46b2e77188fe99f3f2372db4386d82f.
- 124 import edges across six owners; 40 source hashes and 18 prior-task input hashes. Current acyclic model owner is :app; :legado-runtime stays App-independent, :integration-contract JVM-only, :legado-rhino engine-only.
- Narrow typed appDb facade needs BookDao/BookChapterDao/ReplaceRule/content ports plus reader/history/variable/config/log/UI adapters. Full upstream AppDatabase, DAO files and BookHelp are excluded.
- App already has Parcelize, Kotlin 2.4.20 and AGP 8.13.2; Room/KSP are absent. Pinned upstream candidates: KSP 2.3.12, Room 2.8.4, commons-text 1.13.1, Splitties 3.0.0. No Gradle changes or compile executed.
- BookHelp source slice is method-level only; extract pure chapter-index matching and delegate raw-content methods to PinnedContentCommitPort. BookSource's AudioPlay import is unused; avoid its large UI service.
- Artifacts `/tmp/task026dq-book-chapter-compile-closure/`; all 40 source, 18 input and output hashes verified. Docs-only result.
- **Disposition:** Task 026DQ accepted as static compile-closure/proof-plan audit. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete compatibility NOT ESTABLISHED. Next: 026DR host facade symbol/callsite bridge design, no Room installation yet. See audit §24.305.


### 4.27.262 Task 026DR preregistration — typed Book/Chapter App host facade (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 282c80a6c44c2f71336f9ba2dc9e915c8f328347; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Define typed host-port signatures and narrow callsite bridge design for Book, BookChapter, BaseBook, BookSource and BatchContentContext: Book DAO, Chapter DAO, PPRule, rule variables, reader/history, config, UI/log and content commit.
- Preserve exact model object identity, public JVM ABI/Rhino method descriptors, token/fence behavior and cancellation; define App startup injection and fail-closed behavior. No-op shims prohibited.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dr-book-model-host-facade/.
- Exclusions: no source/test/Gradle/dependency/workflow/schema/database/data/manifest/license/UI changes; no build/test/CI/GitHub/push/ref update/device/live-source; no Room install or persistence implementation; no Stage-1/Task 027.
- **Disposition:** documentation-only Phase-A typed host-facade design registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.306.


### 4.27.263 Task 026DR result — typed Book model host facade (2026-11-28)

- Pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD 282c80a6c44c2f71336f9ba2dc9e915c8f328347; registration commit 31c034cbc2f97122db24859b51cd307abc137b11.
- Defined 12 typed host contracts and 12 internal callsite bridge rules for Book/BookChapter/BaseBook/BookSource/BatchContentContext. Book.save/delete order, BookChapter.update() internal deferUpdates, exact getDisplayTitle parameters, token identity and batch context are preserved.
- Correctly pinned BookHelp.getDurChapter overloads, both getContent overloads, nullable RuleBigDataHelp key, AppLog toast flag and toast duration. ReadRecord snapshot uses androidId/name/author and cover retention; Badcat history is not equivalent.
- Current Badcat has partial progress state and replace-rule catalog only; no full ReadRecord, BookMemo, Book/Chapter variable, settings or AppLog owner. No custom Application exists; new Application installation/readiness gate required.
- 30 source hashes + 12 input hashes + output manifest verified. Docs-only; no source/Gradle/build/test/CI changes.
- **Disposition:** Task 026DR accepted as static typed facade design. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DS owner/migration decision closure; no Room install yet. See audit §24.307.


### 4.27.264 Task 026DS preregistration — Book model data-owner and migration decisions (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 3d1898ad8dcf4bf8d37e8db09137b06a555ba7e0; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Compare pinned BookMemo, ReadRecord, RuleBigData, ReplaceRule and AppConfig/ReadBookConfig owners against Badcat's existing progress/history, FileReplaceRuleCatalog, reader settings, source KV/catalog and content cache.
- Decide exact reuse/adaptation/new-owner/block status, identity keys, delete/conflict semantics, source/book mapping, backup/restore, migration/rollback and failure tests. No storage implementation.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026ds-book-model-data-owners/.
- Exclusions: no source/test/Gradle/dependency/workflow/schema/database/data/manifest/license/UI changes; no build/test/CI/GitHub/push/ref update/device/live-source; no Room install or migration; no Stage-1/Task 027.
- **Disposition:** documentation-only Phase-A data-owner/migration audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.308.


### 4.27.265 Task 026DS result — Book model data owners and migration decisions (2026-11-28)

- Pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD 3d1898ad8dcf4bf8d37e8db09137b06a555ba7e0; registration commit 050e4329c75a80c60c2a6d586e1287c0cb84dd1d.
- BookMemo, ReadRecord, RuleBigData variables and BookRuntimeConfig have no Badcat-equivalent owner; each requires a new owner. Badcat progress/history/bookmarks and source KV remain separate.
- PPRule can conditionally reuse FileReplaceRuleCatalog as the single AtomicFile writer: 14 persisted fields map, raw JSON unknown fields survive and scope selection mirrors pinned SQL. Still needs typed ReplaceRule conversion and synchronous durable adapter; no Room PPRule table.
- Source identity uncertainty is resolved: sourceId == bookSourceUrl == Book.origin. But FileChapterContentCache stores already parsed/purified final text, not raw BookHelp content; keep cache domains separate and do not migrate it into raw content records.
- 27 source hashes + 12 input hashes + 25 failure-injection cases; all output hashes validated. Docs-only, no build/test/CI.
- **Disposition:** Task 026DS accepted as static owner/migration audit. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DT owner implementation contracts; no Room install yet. See audit §24.309.


### 4.27.266 Task 026DT preregistration — minimal data-owner contracts and PPRule adapter (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 0347b1be01e66cb93f72523bcbf25126a14e6935; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Specify minimal typed owner contracts for BookMemo, ReadRecord/cover cache, RuleBigData book/chapter variables, BookRuntimeConfig and the FileReplaceRuleCatalog-to-pinned-ReplaceRule adapter.
- Define Book replacement/delete transactions, backup/restore ordering, config defaults, file lock/cleanup semantics, synchronous durable rule updates, error propagation and failure-injection tests. Keep all existing single-writer domains distinct.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dt-book-data-owner-contracts/.
- Exclusions: no source/test/Gradle/dependency/workflow/schema/database/data/manifest/license/UI changes; no build/test/CI/GitHub/push/ref update/device/live-source; no Room install or migration; no Stage-1/Task 027.
- **Disposition:** documentation-only Phase-A data-owner contract design registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.310.


### 4.27.267 Task 026DT result — minimal data-owner contracts and PPRule adapter (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD 0347b1be01e66cb93f72523bcbf25126a14e6935; registration commit 24d3e7348060dbceab8b839ce546f40e68682390.
- Defined BookMemo/ReadRecord/cover/RuleBigData/config/PPRule owner contracts and exact BookMemo/ReadRecord backup/restore ordering. RuleBigData remains local file data and is not in upstream standard backup.
- PPRule can reuse FileReplaceRuleCatalog as the sole AtomicFile writer through a synchronous worker-thread DAO adapter; no parallel Room table. It must wait for finishWrite and propagate failures.
- 33 failure-injection tests specified, not run; 31 source hashes and 12 prior-task input hashes verified. No source/schema/build/test/CI changes.
- **Disposition:** Task 026DT accepted as static design only. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DU schema/backup/ABI closure; no Room install yet. See audit §24.311.


### 4.27.268 Task 026DU preregistration — minimal App schema and ABI/compile ownership (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD b48805f3c84bc3391871ca03660eb60ea76c347f; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Freeze a minimal Room schema candidate, exact keys/indexes/FKs/converters, dependency/plugin ownership, module direction, backup/restore manifest and public/JVM/Rhino ABI assertions before storage code.
- Keep PPRule on FileReplaceRuleCatalog, RuleBigData file-backed, BookRuntimeConfig preferences-backed, and Badcat progress/parsed cache separate. No Room/KSP installation or implementation.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026du-minimal-app-schema/.
- Exclusions: no source/test/Gradle/dependency/plugin/workflow/schema/database/data/manifest/license/UI changes; no build/test/CI/GitHub/push/ref update/device/live-source; no Room/KSP install or migration; no Stage-1/Task 027.
- **Disposition:** documentation-only schema/ABI ownership audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.312.


### 4.27.269 Task 026DU result — minimal App schema and ABI/compile ownership (2026-11-28)

- Pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; start HEAD b48805f3c84bc3391871ca03660eb60ea76c347f; registration commit c98f5d96de4dccfb555de9124440ee6444b5d266.
- Six-table Room schema candidate: Book, BookChapter, BookMemo, ReadRecord, ChapterContentRecord, ContentCommitJournal. Exact PK/index/FK/converter semantics recorded; Book 34 fields, Chapter 17, Memo 3, ReadRecord 13. No full upstream AppDatabase copy.
- AGP/Kotlin already match upstream; KSP 2.3.12 and Room 2.8.4 are pinned upstream but absent from current root/App. Root Gradle wrapper and wrapper properties are also absent; upstream wrapper 8.14.4. App source models and Application bootstrap are not present/compiled.
- Backup manifest has 13 entries; 12 ABI/Rhino assertions and 11 install gates. RuleBigData and content journal/cache are local-only; PPRule stays FileReplaceRuleCatalog.
- 34 source hashes + 14 input hashes verified. No build/compile/test or source changes.
- **Disposition:** Task 026DU accepted as static schema candidate only; Room implementation NO-GO pending recovery, startup, backup and ABI proof. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. Next: 026DV source inclusion/AppDb facade plan. See audit §24.313.


### 4.27.270 Clarification — 026DU is not schema-v1 approval

Runtime-3.0 master workflow §2.3 prohibits schema-v1 freeze, Room installation, data migration and dual-write before real upstream execution closure/build-boundary proof. 026DU's six-table list and hypothetical database filename/version are provisional inventory only; no schema is frozen and no KSP/Room prototype is authorized. The earlier preregistration wording “freeze” and suggestion of a Room prototype after 026DP are superseded by this clarification. Next task must resolve Runtime-3.0 module/core boundary and full upstream source/caller/dependency/ABI closure first. See audit §24.314.


### 4.27.271 Task 026DV preregistration — Runtime-3.0 Android core module-boundary decision (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD f08f054cba5f5d59f2fa94e1a8e4777a8f51cbc8; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Compare App-hosted exact upstream sources, new Android library controlled core, existing pure-JVM runtime and hybrid App-model/runtime options. Choose an acyclic DAG preserving real upstream FQCN/ABI/object identity and full source/dependency closure with typed Host Ports.
- Explicitly no schema freeze, Room/KSP install, source/Gradle changes, build/test/CI, persistence implementation, migration or dual-write. 026DU schema inventory remains provisional only.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dv-runtime-core-module-decision/.
- **Disposition:** documentation-only Runtime-3.0 architecture decision registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.315.


### 4.27.272 Task 026DV result — Runtime-3.0 Android core module-boundary decision (2026-11-28)

- Recommended Option B: new Android library :legado-core; :legado-runtime remains model-neutral typed HostPort contracts; :legado-rhino remains interpreter; :app remains Badcat UI + Android adapters; :integration-contract is temporary legacy-only; :legado-runtime-poc stays quarantined.
- This avoids a pure-JVM/Android model mismatch, App dependency cycles and Map/Any? shadow DTOs. Proposed DAG forbids all lower-module -> App edges.
- 32 source hashes and 22 prior-task inputs verified; 13 DAG edges, 10 port families and five module options validated. No source/module/Gradle/Room/build/test/CI changes.
- **Disposition:** architecture direction only; implementation NO-GO pending Stage-0 source/caller/dependency/ABI/host-port closure. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. Next: 026DW exact source/import closure. See audit §24.316.


### 4.27.273 Clarification — :legado-runtime module type

Correction to the 026DV preregistration wording: :legado-runtime is an Android library module with a model-neutral HostPort API surface, not a pure-JVM module. :integration-contract is the JVM module. The recommended module boundary in audit §24.316 already reflects this exact distinction.


### 4.27.274 Task 026DW preregistration — exact core source/import closure and global-to-port mapping (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 06ca3d40e27705b3f6fbec46a59f8096aa9324a0; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Map every pinned source import and global service reference (appCtx, appDb, AppConfig, AppLog, network, CookieStore, files/cache/archive, WebView/browser/CAPTCHA, UI/events, device/font/concurrency, JS scope/batch/token) to one core utility or typed HostPort with exact callers and unresolved blockers.
- Preserve :legado-core -> :legado-runtime/:legado-rhino DAG; no core -> App, no Map/Any?, no no-op. No schema freeze, Room/KSP, module creation, source changes, build/test/CI, migration or dual-write.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dw-core-source-port-closure/.
- **Disposition:** documentation-only Runtime-3.0 source/import/port closure registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.318.


### 4.27.275 Task 026DW result — core source/import and global-to-port assignment (2026-11-28)

- 33 pinned upstream source DAG rows mapped; 287 exact global reference hits across 29 symbol families. appDb -> core data facade; appCtx/Context -> AndroidContextPort; AppConfig/ReadBookConfig -> typed config; AppLog/toast -> log/UI ports; OkHttp/CookieStore/WebView/browser/CAPTCHA/files/archive/device/font -> typed host ports; SharedJsScope/BatchContentContext/ContentSaveToken remain core-owned.
- 12 port layers and 14 blockers recorded. Current :legado-runtime has five interfaces/six methods and zero App production implementors; no exact upstream source compile/ABI/R8 proof.
- 42 source hashes + 23 prior-task inputs verified. No source/module/Gradle/Room/schema/build/test/CI changes.
- **Disposition:** static mapping only; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. Next: 026DX transitive dependency closure and exact adapter signatures. See audit §24.319.


### 4.27.276 Task 026DX preregistration — transitive dependency and typed adapter ABI (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 633899a6d334f165a41d3739dd9ecbc72b4e1b00; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Close exact upstream source imports and third-party dependency roots; align pinned versions with current modules; specify model-neutral HostPort and model-aware CorePort method signatures with typed inputs/outputs/errors/cancellation/lifecycle.
- No source/module/Gradle/dependency/plugin/Room/KSP/schema/database/data changes; no build/test/CI, migration, dual runtime or dual-write. No schema freeze.
- Allowed tracked files: audit + overview; temporary evidence /tmp/task026dx-core-dependency-adapter-abi/.
- **Disposition:** documentation-only dependency/adapter ABI audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.320.


### 4.27.277 Task 026DX result — dependency closure and typed adapter ABI (2026-11-28)

- Reconciled 22 pinned upstream direct import roots with current Badcat module dependencies and version catalog; recorded 17 version-alignment rows, 15 model-neutral HostPorts, 13 model-aware CorePorts and 10 NO-GO gates.
- Core must directly own its imported dependencies; :legado-rhino implementation-only OkHttp/Collection edges are not exported. Root Gradle wrapper is absent (upstream pins 8.14.4); KSP 2.3.12/Room 2.8.4 remain prohibited until Stage-0 acceptance.
- Full CoroutineContext/cancellation, HTTP Response close/cancel, Cookie/WebView synchronization and typed HiddenWebView JS bootstrap remain open. No build/compile/test/CI proof; static design only.
- 49 source files + 15 prior-task inputs SHA-256 verified. No source/module/Gradle/dependency/schema/data changes.
- **Disposition:** Task 026DX accepted as static dependency/ABI catalog only; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DY exact transitive import and ABI proof closure. See audit §24.321.


### 4.27.278 Task 026DY preregistration — exact import and ABI proof closure (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD a75daf79e776cf3ccb2e2cfb14495c9553f48873; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Resolve every import edge from the 33 pinned source DAG entries, transitive module/dependency visibility, exact public JVM/Rhino descriptors, overloads/defaults/nullability/serialization/reflection and caller entry points.
- Produce exact import, dependency graph, unresolved roots, Gradle visibility, ABI inventory, reproducible proof commands and GO/NO-GO gates. Static only.
- No source/test/module/Gradle/dependency/plugin/workflow/Room/KSP/schema/database/data/manifest/license/notice/packaging/UI changes; no build/compile/test/CI/GitHub/push/ref update/network/device/live-source.
- **Disposition:** documentation-only Stage-0 import/ABI proof audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.322.


### 4.27.279 Task 026DY result — exact imports and ABI proof status (2026-11-28)

- Parsed 703 raw import directives from 33 pinned source roots; all imports assigned to pinned source, platform, plugin/generated ABI, project API or named dependency owners. Recursive closure: 132 source files / 374 edges / two source-level SCCs (8 + 4 files). The cycles are file-level, not proven Gradle module cycles.
- Corrected 026DI count interpretation: 489 rows were internal-owner-map records, while 703 is the raw import-directive count; different measures. 26 non-source owner buckets and 13 App UI/bridge, 29 utility-split, 22 model/rule and 11 HTTP/Cookie/WebView source owners recorded.
- 275 public method source declarations, 87 JavascriptInterface annotations and 204 selected annotation occurrences inventoried. No compiled javap/reflection/Rhino/R8/DEX proof was run; ABI parity remains unproven.
- 132 source + 13 prior inputs SHA-256 verified. Documentation/evidence only; no production/build/CI changes or execution.
- **Disposition:** Task 026DY PARTIAL / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026DZ method-level ownership and cycle treatment, then separately authorized compiled ABI/variant proof. See audit §24.323.


### 4.27.280 Task 026DZ preregistration — method-level ownership and cycle decomposition (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD a77c477ee656557b5a9ad7482ce564eb56879a0e; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Inventory declarations/callers across the 132-file transitive closure; assign authentic runtime, host adapter, product UI, product-only and unresolved ownership. Map exact edges and seams in the 8-file and 4-file source SCCs.
- Include generated Room/Parcelable/resource/plugin obligations and core/App source closure. Static only.
- No source/test/module/Gradle/dependency/plugin/Room/KSP/schema/database/data/manifest/license/notice/packaging/UI changes; no build/compile/test/CI/GitHub/push/network/device/live-source.
- **Disposition:** documentation-only ownership/cycle audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.324.


### 4.27.281 Task 026DZ result — method ownership and cycle decomposition (2026-11-28)

- Parsed 132 pinned source files and 3,337 top-level/first-level declarations; mapped 512 import-based declaration callers and all 374 source edges. Two source SCCs contain 8 and 4 files; co-locate within candidate :legado-core initially, keep :legado-runtime model-neutral.
- Provisional ownership: 886 Runtime candidates, 55 typed-port methods, 1,085 App host adapter candidates, 27 database adapter declarations, 751 product/UI declarations, 29 login bridge declarations, 57 conditional RssSource declarations; 524 declarations remain review-required.
- Recorded 17 generated/reflection obligations including Room, Parcelize, generated resources, appCtx and Rhino API. No source/build/test/CI changes.
- 132 source + 11 prior inputs hash-verified. Lexical inventory only; nested declarations, exact method callers and compiled ABI not proven.
- **Disposition:** Task 026DZ PARTIAL / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026EA exact callsite and method-body review of the 524 open declarations. See audit §24.325.


### 4.27.282 Task 026EA preregistration — exact caller/method-body review (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 5baa82700e652f387305e77b9bf57c3033042a31; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Review 524 declarations left open by 026DZ, using method bodies, exact callsites, inheritance, reflection/Rhino reachability and lifecycle semantics. Separate pure core, typed host ports, App adapters and product-only features.
- Required ledgers: 524 method review rows, exact caller matrix, utility/host split, source model decisions, product exclusion and revised core/App closure.
- No source/test/module/Gradle/dependency/plugin/Room/KSP/schema/database/data/manifest/license/notice/packaging/UI changes; no build/test/CI/GitHub/push/network/device/live-source.
- **Disposition:** documentation-only method ownership audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.326.


### 4.27.283 Task 026EA result — method body and caller review (2026-11-28)

- Reviewed 524 open declarations with body excerpts; provisional split: 469 pure-core candidates, 27 typed-host-port methods, 28 product/UI candidates. Captured 20,587 lexical call candidates (239 declarations) and 276 receiver-qualified helper references; lexical matches are not overload/receiver proof.
- Made 24 focused ownership decisions for BookHelp/BookExtensions/RuleBigDataHelp/CacheManager/SourceHelp/SourceVerificationHelp/InfoMap/ConcurrentRateLimiter/SourceNavigationPolicy. Preserved distinctions between source variable storage, cache, InfoMap identity, verification flights, catalog lifecycle and product-only RSS/video.
- 132 source + eight prior inputs SHA-256 verified. No production/build/test/CI changes.
- **Disposition:** Task 026EA PARTIAL / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: 026EB exact method split for core JS/BaseSource/AnalyzeRule surfaces. See audit §24.327.


### 4.27.284 Task 026EB preregistration — BaseSource/AnalyzeRule/JS method ownership (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 5ca9a3b024760a445bb043a5f059393af4f6f3e5; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Method-level ownership for BaseSource, AnalyzeRule/AnalyzeUrl, JsExtensions/JsEncodeUtils/RegexJsExtensions and JsSourceEngine; include subclass/override, direct callers, Rhino/JS binding, overload/default/null and host-port boundaries.
- No source/test/module/Gradle/dependency/plugin/Room/KSP/schema/database/data/manifest/license/notice/packaging/UI changes; no build/test/CI/GitHub/push/network/device/live-source.
- **Disposition:** documentation-only core JS API ownership audit registered. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.328.


### 4.27.285 Task 026EB result — BaseSource/JS API method ownership (2026-11-28)

- Mapped 233 public source methods: BaseSource 29, AnalyzeRule 23, AnalyzeUrl 20, JsExtensions 118, JsEncodeUtils 30, RegexJsExtensions 6, JsSourceEngine 7. 77 JavascriptInterface methods; 118 JsExtensions port mappings; 30 crypto mappings; 139 BaseSource callers and 15 implementors.
- Resolved getWebViewUA to DeviceEnvironmentPort. Documented BaseSource inheritance, BookSource/RssSource/HttpTTS implementors, NativeBaseSource and ReadOnlyJavaObject wrapping, JS scope identity and separate WebView/App login/RSS bridges. RegexJsExtensions is ReplacePreview-only and stays App-side.
- 18 source + nine prior inputs hash-verified. Static evidence only; no compile/javap/reflection/Rhino runtime/R8 proof.
- **Disposition:** Task 026EB PARTIAL / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next: separately register a resource-bounded pinned upstream compiled ABI/variant proof task. See audit §24.329.


### 4.27.286 Task 026EC preregistration — capped upstream Debug compile (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD a3c869ac4efb487a550fd9666c3b74300f32728b; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Server has 1.9 GiB RAM total / 1.2 GiB available, 1.9 GiB swap and 22 GiB disk free. No upstream App class outputs exist. One bounded offline :app Debug compile only, one worker, no daemon, Kotlin in-process, 768 MiB heap / 384 MiB metaspace; stop if preflight or resource limits fail.
- If compile succeeds, capture class hashes and javap descriptors for seven exact core JS classes. No source/Gradle/dependency changes, tests, CI, network or push.
- **Disposition:** resource-capped ABI baseline attempt registered; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.330.


### 4.27.287 Task 026EC result — compile baseline blocked (2026-11-28)

- Server: 1.9 GiB RAM / 1.2 GiB available, 22 GiB disk free, JDK 17.0.21.0.3. Gradle 8.14.4 distribution is not cached; no system Gradle. Android SDK has only build-tools/debian and no platforms; SDK env/tools absent.
- Wrapper-only offline preflight attempted; Gradle wrapper bootstrap tried to fetch distribution before Gradle starts. No bytes downloaded; stopped immediately and removed zero-byte partial/lock. No Gradle task/build/compile/javap/Rhino/R8/CI ran.
- Source/input/output hashes PASS; repository and upstream clean; fixed SHA unchanged. No tracked production/config changes.
- **Disposition:** Task 026EC NO-GO / BLOCKED before compile. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next prerequisite: approved offline Gradle 8.14.4 distribution and Android SDK platform packages. See audit §24.331.


### 4.27.288 Task 026ED preregistration — GitHub-hosted upstream App compile and ABI proof (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD `7d87aacd1b46afc98333d21011f8e8b10b84f696`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Server is 1.9 GiB RAM / 1.2 GiB available / 2 vCPU; direct Gradle download was slow, but Huawei Cloud mirror downloaded Gradle 8.14.4 (137,388,246 bytes) at about 12 MiB/s. SHA-256 `f1771298a70f6db5a29daf62378c4e18a17fc33c9ba6b14362e0cdf40610380d` matches the official checksum; installed at `/opt/toolcache/gradle-8.14.4`. Use GitHub-hosted Ubuntu for compilation; do not compile on server.
- Dedicated workflow will install JDK 21, Android SDK 36/build-tools 36.0.0 and Gradle 8.14.4; capacity gate >=7 GiB effective RAM, >=6 GiB available and >=2 vCPU; Gradle heap 4 GiB, metaspace 1 GiB, in-process Kotlin, <=2 workers.
- Exact pinned upstream `:app:compileAppDebugKotlin` only; capture seven class files' SHA-256 and `javap -p -s -v` descriptors; upload logs and exact-SHA evidence even on failure. No production or Gradle build-file changes; no APK/R8/DEX/device/behavior proof.
- Local branch is 45 commits ahead of remote `b93cf723cc6a982b7231981060ebf787ce12d63d`; push dry-run passed as fast-forward. Existing Android debug workflow will also be triggered by the eventual integration-branch push and is tracked separately.
- **Disposition:** Task 026ED registered / in_progress; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.332.


### 4.27.289 Task 026ED result — GitHub-hosted pinned upstream App compile and JVM ABI capture (2026-11-28)

- Exact HEAD e44f2d67138559e17e600c310f43f86c1c34245f; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- GitHub Actions run 46124489018 / Job 140915954188: 12/12 work steps success; runner 16 GB RAM / 4 vCPU; JDK 21.0.13, Gradle 8.14.4, Android SDK 36 / build-tools 36.0.0.
- Upstream :app:compileAppDebugKotlin PASS, exit 0, 46 actionable tasks, 3m49s. Captured exact .class hashes and javap -p -s -v descriptors for BaseSource, AnalyzeRule, AnalyzeUrl, JsExtensions, JsEncodeUtils, RegexJsExtensions and JsSourceEngine.
- Artifact 15255580667, SHA-256 0b2c95d78d387ea664aebfe243ff0238ffb4f5c5f0de9fc706ac61f4643fb95c; all 17 internal checksum entries independently verified. First source/bytecode name+arity comparison exposed Kotlin suspend Continuation, internal name mangling and seven incorrect arity cells in the earlier 026EB TSV; exact reconciliation is registered as 026EE.
- Server downloaded Gradle 8.14.4 to /opt/toolcache/gradle-8.14.4; archive SHA-256 f1771298a70f6db5a29daf62378c4e18a17fc33c9ba6b14362e0cdf40610380d matches official checksum. Server did not compile; GitHub supplied SDK packages.
- No Java reflection/Rhino JavaMembers/R8/DEX/APK/device or runtime behavior proof. Existing Android debug run 46124488921 / #3699 was still in progress at last check; separate from this ABI task.
- Disposition: 026ED bounded compile/descriptor objective complete, but compiled ABI closure PARTIAL / NOT ACCEPTED. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.333.

### 4.27.290 Task 026EE preregistration — source-to-bytecode ABI reconciliation and Rhino reflection probe (2026-11-28)

- Start HEAD e44f2d67138559e17e600c310f43f86c1c34245f; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Reconcile the 233 source method declarations against exact compiled JVM owner/name/descriptors, including Kotlin default/overload, suspend Continuation, internal module suffix and generated members. Correct the seven overstated source arity cells in the derived 026EB ledger without rewriting its historical result.
- Run bounded Java reflection for the seven compiled classes and pinned Rhino JavaMembers property/overload checks for BaseSource/JsExtensions/JsEncodeUtils; preserve actual object/API identity and distinguish Java reflection from JS exposure.
- Allowed: audit, required overview, .github/workflows/pinned-upstream-abi-compile.yml, one focused .github/scripts/pinned-upstream-abi-reflection-probe.sh; no upstream source or production source changes.
- Preserve GitHub capacity gate, fixed upstream SHA, exact-HEAD artifact and fail-closed classpath/probe handling. No R8/DEX/APK/device, source migration, Stage-1 or Task 027.
- Disposition at registration: Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.334.


### 4.27.291 Task 026EE interim result — 233 source-to-bytecode mappings and GitHub probe diagnosis

- Static reconciliation of all 233 026EB source method rows against pinned 026ED javap output now yields 233 unique compiled JVM descriptors, 0 ambiguous and 0 unresolved. Seven historical source arity cells were corrected in a separate derived ledger; five suspend Continuation expansions, three Kotlin internal-name manglings and ten parameter-type overload disambiguations are explicit. Also recorded: three @JvmOverloads additions and 16 Kotlin $default helpers. Original historical ledger unchanged.
- Server evidence directory: /tmp/task026ee-compiled-abi-reconciliation/. Reconciliation TSV SHA-256 897b2feb868ce639414fa29288420de68fa603df0660aa16fbc28acd96c1a237; corrected ledger SHA-256 009d1d438a2dda88582109e286bb1da16f11338e423dee7a035d880542088ea5.
- GitHub run 46125701798 / #2, exact HEAD f65972d2d202a885978fb9a4fd1a7839dd44c10d: pinned upstream App compile PASS (3m46s), seven class descriptor capture PASS; Java/Rhino step failed before reflection because direct appDebugCompileClasspath resolution hit AGP artifact variant ambiguity for modules:book and modules:rhino. Artifact 15255826644 SHA-256 3e46d32619828076a321d8e7eee52636e5397a86fa8226056b86786316b4fce3 contains failure log and successful compile evidence.
- Corrective retry uses artifactView with artifactType android-classes-jar and exposes the Gradle log on failure. No production source changes. Task 026EE remains in progress; Stage-0 not accepted. See audit §24.335.


### 4.27.292 Task 026EE attempt 2 — artifact-view fixed; Java compile output missing

- GitHub run 46126188190, exact HEAD 74b87102c74792a62973e61593e35242dfc63069, fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Upstream App Kotlin compile and seven-class javap capture PASS; android-classes-jar artifact view PASS (224 entries; 228 assembled classpath entries).
- Probe then failed before reflection: `NoClassDefFoundError: io/legado/app/model/analyzeRule/QueryTTF`. The class is an App Java source at `app/src/main/java/io/legado/app/model/analyzeRule/QueryTTF.java`; Kotlin-only compilation does not produce it.
- Corrective change adds `:app:compileAppDebugJavaWithJavac`, includes the exact App javac classes output directory, and requires/hashes `QueryTTF.class` before running reflection. Workflow YAML parse, helper `bash -n`, and `git diff --check` pass. No production/upstream source or local build change.
- Task 026EE remains IN_PROGRESS / NOT ACCEPTED pending the next exact-SHA GitHub Java reflection + Rhino JavaMembers run. Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.335.1.


### 4.27.293 Task 026EE attempt 3 — Java reflection passed; Rhino wrapper unwrapping required

- GitHub run `46126883833` (#4), exact Badcat SHA `964047a7007566d6ef1bcc0102777a994b4b9c09`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream App Kotlin and Java compile PASS; seven class hashes/javap descriptors PASS; `QueryTTF.class` present; classpath artifact view 224 entries / assembled runtime 228 entries. Java reflection PASS for seven target classes: 1,163 declared methods, 1,110 public declared, 382 synthetic, 301 `@JavascriptInterface`.
- Rhino probe failed because `CatchableJavaFunction` delegates to a private `NativeJavaMethod function`, but the probe searched the wrapper for `MemberBox[]`. This is a probe defect, not a proven Rhino compatibility failure. Artifact 15256088190, archive SHA-256 `c93ec34790fa5f67453361a69a8d19ced9909229d27c915cd9df6bb256783267`.
- Task 026EF registers a bounded probe-only correction to unwrap the delegate and inspect its overload table; both Kotlin and Java compile tasks will be recorded. No production/upstream source changes. Task 026EE remains IN_PROGRESS / NOT ACCEPTED pending successful Rhino verification. Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. See audit §§24.336–24.337.


### 4.27.294 Task 026EG — Rhino NativeJavaMethod field-layout diagnosis (2026-11-28)

- Registered at Badcat HEAD 47de5a585f909c03161bc09d28518df980e3ca69; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- 026EF run 46128004958: Kotlin+Java compile and seven class descriptor capture passed; Java reflection output completed (1,163 declared rows, 1,110 public, 382 synthetic, 301 JavascriptInterface). Rhino unwrapping reached org.htmlunit.corejs.javascript.NativeJavaMethod but the helper's assumed MemberBox[] field was not found. This is a probe representation assumption failure, not a proven upstream ABI defect.
- Separate Android Debug run 46128004959: APK assemble and RuleAnalyzer DEX class-definition verification passed; :app:testDebugUnitTest failed because Maven Central returned HTTP 429 for org.robolectric:nativeruntime-dist-compat:1.0.16 on all three bounded attempts. Unit tests are blocked/uncompleted, not test assertion failures.
- 026EG is limited to Rhino field-layout introspection, verified overload extraction and independent Java/Rhino result recording. No production/upstream changes or Stage-1.
- Disposition: 026EG IN_PROGRESS; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.295 Task 026EG / 026EH — HtmlUnit Rhino overload representation (2026-11-28)

- On Badcat SHA 4928d9e129ce169c4463b937ddcd5ca8167a7526 / pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a, ABI run 46129103362 passed exact source identity, Kotlin+Java compile, seven target class descriptor/hash capture and Java reflection (1,163 declared methods; 1,110 public; 382 synthetic; 301 JavascriptInterface), but the Rhino probe failed while assuming MemberBox[].
- Runtime reflection showed the actual HtmlUnit fork representation: org.htmlunit.corejs.javascript.NativeJavaMethod.methods is org.htmlunit.corejs.javascript.lc.member.ExecutableBox[] (length 2 in the first checked method). The failure was the probe's stale Rhino class-layout assumption, not an upstream API mismatch. 026EG closed as diagnostic; 026EH registered to verify exact entries and expected overload counts.
- Android Debug run 46129103399 passed on the same exact SHA. Report artifact 15256854299: 43 suites, 359 tests, 0 failures/errors/skips. API 28 CookieManager/WebView and API 35 WebView instrumentation passed; Debug APK and RuleAnalyzer DEX class verification passed. APK artifact 15257297929 SHA-256 277c08c8aeaeae98f22984ddac1081e5daa26f1b550554f98d6458d38c17067e. These results do not establish full Stage-0 acceptance. G2d compile probe is not Stage-1 authorization.
- Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.296 Task 026EH result — pinned Rhino ExecutableBox overload extraction (2026-11-28)

- ABI run 46130757575 / job 140935155933, exact Badcat SHA 4aa09f35e9fbdfe6fd433e8386940120114ca373, fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a: SUCCESS. Both pinned upstream App Kotlin and Java compile tasks passed; seven class hashes/javap captures passed.
- Java reflection PASS: 1,163 declared methods, 1,110 public declared, 382 synthetic, 301 JavascriptInterface. Rhino JavaMembers PASS: verified NativeJavaMethod.methods as ExecutableBox[], validated every entry's exact runtime type/field metadata, and matched overload counts ajax=2, connect=3, webView=2, getZipStringContent=2, digestHex=1. Required JS functions and NativeBaseSource visibility checks passed.
- ABI artifact 15257826011, 380,901 bytes, SHA-256 72bcd95565d2267e8e2f929f79cf0a0d997fd231838e6183130d85799c49ba65; all 28 internal checksum entries verified.
- Independent Android Debug run 46130757603 / #3705 on the same exact SHA: SUCCESS. 43 suites / 359 tests / 0 failures / 0 errors / 0 skipped. API 28 CookieManager/WebView and API 35 WebView provider instrumentation passed. Debug APK artifact 15257902674, extracted APK SHA-256 6b07aebcf448746677369c85b6711a661170a440974864118cc29991726d5909. DEX artifact 15258540968 verified the pinned RuleAnalyzer class definition only. Bixiange/Feisuzhong and maintained Pinshuzhai live search→detail→TOC→content smoke paths passed; this is a small sample, not complete compatibility.
- No production/upstream source or product/build configuration changes. 026EH is complete for its bounded ABI/Rhino probe. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.341.

### 4.27.297 Task 026EI preregistration — pinned model/content-context JVM ABI proof (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 4aa09f35e9fbdfe6fd433e8386940120114ca373; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Extend exact compiled JVM ABI/reflection proof to the pinned BookSource, Book, BookChapter, RuleData, RuleDataInterface, BatchContentContext, ContentSaveToken and BookHelp types. Capture class hashes, javap -p -s -v, fields/constructors/methods/annotations/generated members and Java reflection; reconcile exact FQCN and source-visible descriptors.
- GitHub-hosted runner only; preserve capacity/toolchain gates and exact source identity. No server compile, upstream/Badcat production source, tests, Gradle build definitions, dependencies/plugins/modules, Room/KSP/schema/data, manifest/license/notice/packaging/UI, source migration, APK/R8/DEX/device work, Stage-1 or Task 027. Missing/ambiguous classes fail closed; no stubs or shadow DTOs.
- Disposition: registered / in progress. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.342.


### 4.27.298 Task 026EI result — pinned model/content-context compiled ABI and reflection (2026-11-28)

- Exact Badcat SHA 53cd4a19cb04cb9d6922f2dc8e0e82036994a2b7, branch integration/legado-upstream-runtime; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- ABI run 46132259008 / #8 / job 140939790238: SUCCESS. Kotlin and Java App compile passed. 15 class files (seven JS bridge classes plus BookSource, Book, BookChapter, RuleData, RuleDataInterface, BatchContentContext, ContentSaveToken, BookHelp) were captured with SHA-256 and complete javap -p -s -v; all exact classes present.
- Java reflection across 15 classes: 1,840 declared method rows, 1,758 public declared, 408 synthetic, 378 JavascriptInterface. The eight model/context additions account for 677 declared methods, 648 public, 26 synthetic, 77 JavascriptInterface. Full field and constructor descriptors are in javap evidence; reflection rows specifically enumerate methods and annotations. Rhino JavaMembers overload/property checks remained PASS. ABI artifact 15257937809, 611,825 bytes, SHA-256 4abc0d4addfa0d8d4e65e03094c3d1e41764e4df0f1d92aae889e023be706c23; 36/36 internal checksum entries verified.
- Identity-critical findings: BookSource implements Parcelable + BaseSource; Book implements Parcelable + BaseBook; BookChapter implements Parcelable + RuleDataInterface. BatchContentContext retains exact BookSource/Book/List<BookChapter>/CoroutineContext/Map<Integer, ContentSaveToken> types and chapter-index save state. ContentSaveToken retains ContentSaveKey/folderName/version; BookHelp has token-aware save/current-token/content APIs.
- Android Debug run 46132259004 / #3706 / job 140939790065, same exact SHA: SUCCESS. Unit tests 43 suites / 359 tests / 0 failures / 0 errors / 0 skipped (artifact 15257838141, SHA-256 abdc631b84a329d6b21dcf510da0041b8e1b77505e81a8815030ad30037b2a70). API 28 and API 35 instrumentations each passed 5 tests covering RuleAnalyzer packaging, WebView cookie invalidation and overload behavior. WebView provider reports for String/number/null/undefined all passed on API 28 Chrome WebView 69 and API 35 Google WebView 124.
- Existing workflow collateral also built a bounded G2d source group (not full runtime/Stage-1), assembled a Debug APK and verified the pinned RuleAnalyzer class in DEX. APK report: 32,008,409 bytes, SHA-256 89883133f0836374d9c8e73217ee9b52f0e608279d9979adc9a91a959207efb5. This does not establish Release R8 retention or inclusion of all 15 ABI classes.
- Existing best-effort live source steps used external Python HTTP/HTML scripts, not Badcat Android/Legado runtime. Bixiange report reached search/detail/114-page AJAX TOC/chapter; Pinshuzhai reached search/detail/1,650 chapters/chapter. The step label “Feisuzhong” did not match its Bixiange report. These are external site smoke only, not Runtime E2E.
- 026EI changed only ABI probe/workflow metadata and audit documentation; no production/upstream source or product UI changes. Complete for bounded compiled ABI/reflection objective only. Model serialization/default/null semantics and dependency closure remain open. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.343.
### 4.27.299 Task 026EJ preregistration — pinned model serialization/default/null/persistence matrix (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD c3415a3c3a9c13bb9e7166d2b0085799481aa102; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Read-only source-to-bytecode audit of BookSource, Book, Book.ReadConfig/ParagraphAnchor, BookChapter, BaseBook, RuleData/RuleDataInterface, six nested rule models, GsonExtensions/adapters, Room converters, BatchContentContext and BookHelp content-save key/token/fence.
- Build a traceable matrix for field order/types/nullability/Kotlin defaults, Room entity/index/PK/FK/SQL defaults/converters, Gson object/string JSON shapes, missing/null/unknown-field behavior, Parcelable/transient/ignored fields, and exact identity/version semantics. Explicitly preserve differences such as BookSource.enabledCookieJar Kotlin default true vs Room SQL default 0; BookChapter composite identity and unique chapter index; BatchContentContext and ContentSaveToken keyed by (bookUrl, chapterIndex).
- Source-only findings are not behavioral test passes. Record unresolved runtime semantics and the differential fixtures required for a separately preregistered test task.
- Allowed changes: audit and this overview only. No production/test source, scripts/workflows, Gradle/dependency/module, Room/KSP/schema/data, APK/R8/DEX/device, Stage-1 or Task 027 changes.
- Android Debug run 46135219100 / #3707 on SHA c3415a3c3a9c13bb9e7166d2b0085799481aa102 is in progress and bookkeeping-only, not acceptance evidence for 026EJ.
- Disposition at registration: in progress. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.344.

### 4.27.300 Task 026EJ result — pinned model serialization/default/null/persistence contract inventory (2026-11-28)

- Exact pin 330e606c4d57e08adc056ff8ab7a4132c784da9a; read-only source crosswalk reconciled to 026EI compiled ABI evidence at Badcat SHA 53cd4a19cb04cb9d6922f2dc8e0e82036994a2b7.
- BookSource: 33 properties, Room book_sources / PK bookSourceUrl; Book: 34 properties, Room books / PK bookUrl / unique (name,author), nested 21-property ReadConfig and 3-field ParagraphAnchor; BookChapter: 17 properties, Room chapters / composite PK (url,bookUrl) / unique (bookUrl,index) / cascading FK. Book and BookChapter equality semantics differ from their database keys and chapter batch/cache identity.
- BookSource enabledCookieJar Kotlin default true differs from Room SQL default 0. Book latestChapterTime/lastCheckTime/durChapterTime use current-time Kotlin defaults but SQL default 0. Preserve these differences pending executable differential tests.
- Six nested rule models use object-or-primitive-string JSON deserializers; ContentRule.toString is compatibility-sensitive. Gson stack uses custom String/Int/map/LocalDate adapters, LONG_OR_DOUBLE, pretty printing, no HTML escaping and a strict variant. BookSource and Book Room converters use GSON.
- RuleDataInterface has a 10,000-character big-variable threshold; BaseBook persists variableMap JSON and big values via RuleBigDataHelp. BatchContentContext uses BookChapter.index, rejects ambiguous URL and numeric identifiers; ContentSaveKey is (bookUrl,chapterIndex), token carries version/folder, and ContentSaveFence blocks stale writes.
- Important unresolved tension: BatchContentContext supports duplicate URLs in memory, but Room BookChapter primary key (url,bookUrl) disallows duplicate rows for that same pair. Need a DAO persistence test; source reading alone cannot resolve it.
- Missing ABI captures: BaseBook, nested ReadConfig/ParagraphAnchor, six rule models, Room converters, ContentSaveKey/State/Fence and Gson adapters. No serialization behavior tests were run in 026EJ. Differential fixture backlog is recorded in audit §24.345.
- 026EJ complete for source-level contract inventory only. No code/UI/DB/schema change. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Next candidate: 026EK compiled ABI coverage for the missing dependency classes, then separate executable differential fixtures.
### 4.27.301 Documentation-only Android CI result — run 3707 (2026-11-28)

- Android Debug run 46135219100 / #3707 / job 140948886980 on documentation-only SHA c3415a3c3a9c13bb9e7166d2b0085799481aa102: SUCCESS, 53/53 steps completed.
- Unit tests: 43 suites / 359 tests / 0 failures / 0 errors / 0 skipped. API 28 instrumentation: 5 tests, zero failures/errors/skips; API 35: 5 tests, zero failures/errors/skips.
- Bookkeeping/integration evidence only; no new product or ABI source change in this commit. See audit §24.346.

### 4.27.302 Task 026EK preregistration — nested model/rule/Gson/content-save compiled ABI (2026-11-28)

- Start branch integration/legado-upstream-runtime, HEAD 2826a346b5f1f46980605875f0f1c055ff2a5b20; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Extend the exact compiled ABI/reflection set from 15 to 40 classes, adding BaseBook, Book nested ReadConfig/ParagraphAnchor and converters, BookSource converters, BookListRule and six nested rule models, ContentSaveKey/State/ChapterSourceMatch and its three variants/ContentSaveFence/PendingResourceChapter, GsonExtensionsKt and four Gson adapters.
- Nested JVM class names containing '$' must be correctly quoted in shell arrays. ChapterSourceMatch may be a zero-method marker interface; allow that exact class record only. All 40 class files must still be present exactly once and have SHA-256 + complete javap output. Java reflection/Rhino checks remain fail-closed for all other targets.
- GitHub runner only. No production/upstream/test/Gradle/dependency/module/Room/schema/database/data/UI changes, no serialization fixture tests in this task, no Stage-1 or Task 027. Existing Android workflow collateral is not 026EK acceptance.
- Android Debug run 46135893948 / #3708 on start SHA 2826a346b5f1f46980605875f0f1c055ff2a5b20 is in progress as a separate baseline integration run.
- Registered / in progress. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.347.
### 4.27.303 Task 026EK result — 40-class pinned model/rule/Gson/content-save compiled ABI (2026-11-28)

- ABI run 46136267997 / job 140952154289 on exact Badcat SHA 6ab3674cec3639a6542b2cd1089d7b8686cfe4c3 and pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a: SUCCESS, 17/17 steps. Kotlin + Java App compile passed; all 40 classes found exactly once, with 40 SHA-256 hashes, 40 complete javap outputs and 40 Java reflection class records.
- Java reflection: 2,382 declared method rows / 2,285 public / 444 synthetic / 378 JavascriptInterface. Rhino JavaMembers PASS; verified ExecutableBox[] entries and overloads ajax=2, connect=3, webView=2, getZipStringContent=2, digestHex=1. Required JS function and NativeBaseSource visibility checks passed. ChapterSourceMatch marker interface has zero methods as expected.
- ABI artifact 15260146496, 801,641 bytes, SHA-256 b91439a3a6cbb02c4d91f0b7db3d89cc618babd59e7a99243acb04db4a10ee87; downloaded archive matched artifact digest and all 61 internal checksums passed.
- Android Debug run 46136267991 / #3709 on the same SHA: SUCCESS, 359/359 unit tests, API 28 instrumentation 5/5, API 35 instrumentation 5/5. Debug APK assembled; DEX evidence confirms only the pinned RuleAnalyzer class definition. Baseline run 46135893948 / #3708 on start SHA 2826a346b5f1f46980605875f0f1c055ff2a5b20 also passed 359 unit tests and 5/5 instrumentation on both APIs.
- Bixiange and Pinshuzhai external Python HTTP/HTML smoke reached search/detail/TOC/chapter, but neither ran inside Badcat/Legado Runtime; not E2E. 026EK is complete only for compiled ABI/reflection. See audit §24.348.

### 4.27.304 Task 026EL preregistration — focused tests from exact pinned upstream App model/lifecycle suite (2026-11-28)

- Start HEAD 6ab3674cec3639a6542b2cd1089d7b8686cfe4c3; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Add a separate GitHub Actions workflow to run eight existing upstream App unit-test classes against the pinned submodule: ContentRuleCompatibilityTest, ContentSaveFenceTest, BookHelpChapterIndexContractTest, BookHelpChapterMatchTest, BookSourceMainJsTest, BookSourcePartBatchResolveTest, BookSourcePartHasJsTest and BookSourcePartLoginEntryTest.
- Execute :app:testAppDebugUnitTest from upstream/legado with exact class filters; verify all eight JUnit suites, aggregate counts and zero failures/errors/skips. Capture exact source identity, runner capacity/toolchain, logs, reports and checksums.
- No upstream or Badcat test/production source changes, no Gradle/dependency/module/schema/database/data/UI changes, no device/APK/R8/DEX, no Stage-1 or Task 027. This is an upstream behavior baseline, not proof that Badcat host adapters are equivalent.
- 026EL registered / in progress. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.349.

### 4.27.305 Task 026EL result — focused pinned upstream model/lifecycle tests (2026-11-28)

- Exact Badcat SHA de4934b9770a72984ced3ec331c93e2ec977699a; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a, clean submodule. GitHub run 46142711434 / job 140971989403: SUCCESS; 11 primary steps passed. Runner 16.76 GB effective RAM / 15.76 GB available / 4 CPUs; JDK 21.0.13.1, Gradle 8.14.4, Android SDK 36.
- Exact upstream :app:testAppDebugUnitTest with eight filters: 8/8 JUnit suites, 30 tests, 0 failures, 0 errors, 0 skipped; Gradle BUILD SUCCESSFUL (6m21s). Artifact 15261939557, 11,312 bytes, SHA-256 c2f1dbe50bdc04f7bed78cbe369dfe7b0e7d517c99bb56824dad24804ce09076; downloaded archive matched GitHub digest and all 14 internal SHA256SUMS entries passed.
- Independent Android Debug run 46142711361 / #3710 on the same SHA: SUCCESS. Unit artifact 15263006691 SHA-256 6c4bc3ecda3e22d6c37e772cbaadc249d5d00edf1c7fd392bdf1e041965b7ed6: 43 suites / 359 tests / 0 failures/errors/skips. API 28/35 instrumentation steps, Debug APK assembly/upload and pinned RuleAnalyzer DEX class-definition check completed successfully. This is collateral integration evidence, not full Runtime or release acceptance.
- No upstream/Badcat production or test source, Gradle/dependency/module, Room/schema/database/data/UI or packaging changes. 026EL complete for its exact eight-suite upstream test objective only. Remaining SQL defaults, Room duplicate chapter persistence, ReadConfig legacy missing/null fields and RuleData threshold/persistent storage remain untested. See audit §24.350.

### 4.27.306 Task 026EM preregistration — pinned chapter-identity and ReadConfig tests (2026-11-28)

- Start HEAD de4934b9770a72984ced3ec331c93e2ec977699a; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Run exactly three existing upstream App test classes without changing the submodule or test sources: io.legado.app.model.BatchContentContextTest, io.legado.app.data.entities.SimulatedReadingConfigTest, and io.legado.app.help.storage.ReadConfigRestoreOrderingTest.
- GitHub-hosted runner only; verify exact Badcat/pinned-submodule identity, clean submodule, >=7 GiB effective RAM / >=6 GiB available / >=2 vCPU, JDK 21, Gradle 8.14.4 and Android SDK 36. Execute :app:testAppDebugUnitTest from upstream/legado with exactly three --tests filters; archive the complete log, three JUnit suites, aggregate totals, identity/capacity/toolchain and checksums.
- Allowed changes: new .github/workflows/pinned-upstream-chapter-readconfig-contract.yml, audit and this overview only. No source/test, Gradle/dependency/module, Room/schema/database/data/UI, APK/R8/DEX/device, Stage-1 or Task 027 changes.
- This task covers in-memory chapter identity and existing ReadConfig/restore behavior only; it does not close SQL-default, Room duplicate-persistence, missing/null ParagraphAnchor/manualReplaceRuleIds, or RuleData big-variable persistence gaps. Registered / in progress; see audit §24.351.

### 4.27.307 Task 026EM result — pinned chapter identity and ReadConfig tests (2026-11-28)

- Exact Badcat SHA 5fcecb97a861d6baa5625d2514259e04fe433346; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. GitHub run 46146520897 / job 140983672933: SUCCESS; 11/11 primary steps. Runner 16.76 GB effective RAM / 15.70 GB available / 4 CPUs; JDK 21.0.13.1, Gradle 8.14.4, Android SDK 36.
- Exact pinned upstream :app:testAppDebugUnitTest with three filters: 3/3 JUnit suites, 16 tests, 0 failures/errors/skips; Gradle BUILD SUCCESSFUL in 4m43s. Artifact 15264236251, 8,085 bytes, SHA-256 9a08a690978e7204c5bba4e22c3f642e8478d38235c2e6b3c8162b83914facdf; downloaded archive matched GitHub digest and all 9 internal SHA256SUMS entries passed.
- Independent Android Debug run 46146520157 / #3711 on the same SHA: SUCCESS, 43 suites / 359 tests / 0 failures/errors/skips; API 28/35 instrumentation, Debug APK assembly, RuleAnalyzer DEX check and upload all completed. This is collateral integration evidence, not full Runtime/release acceptance. See audit §24.352.

### 4.27.308 Task 026EN preregistration — Room defaults, chapter DAO identity and RuleData persistence (2026-11-28)

- Start HEAD 5fcecb97a861d6baa5625d2514259e04fe433346; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Generate a transient Android instrumentation probe in the GitHub Actions checkout only; test actual pinned AppDatabase/Room DAOs and BookChapter/RuleBigDataHelp behavior. Probe class io.legado.app.data.RuntimeModelPersistenceProbeTest has three tests: BookSource.enabledCookieJar and Book timestamp Kotlin-versus-SQL defaults (including raw SQL omission and DAO insertion); BookChapter composite primary key and unique (bookUrl,index) REPLACE behavior; 9,999/10,000-character variable transition, file-backed read from a newly constructed BookChapter, sub-threshold replacement and null deletion.
- GitHub-hosted runner only, >=7 GiB effective RAM / >=6 GiB available / >=2 vCPU; JDK 21, Gradle 8.14.4, Android SDK 36, Google APIs x86_64 emulator API 35. Execute exact :app:connectedAppDebugAndroidTest class filter; retain Gradle/JUnit/source/capacity/toolchain/emulator evidence and checksums. Delete generated source after run and require clean pinned submodule before job completion.
- Only tracked changes allowed: new .github/workflows/pinned-upstream-room-model-persistence-contract.yml, audit and this overview. No upstream or Badcat tracked source/test, Gradle/dependency/module, schema/migration/database/data/UI or production changes; no Stage-1 or Task 027.
- Object recreation is not an OS process restart test; other Room defaults, ReadConfig missing/null JSON variants, all RuleData subtypes, crash atomicity and concurrency remain outside scope. Registered / in progress; see audit §24.353.

### 4.27.309 Task 026EN attempt 1 — emulator shell script defect (2026-11-28)

- Run 46148834600 / job 140990699557 on exact Badcat SHA 9fbc1058632b4ffdb8fd36f301c2f2b5f2412ace and pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a: failed before Gradle instrumentation. Source/pin, runner capacity, JDK/Gradle/SDK and API 35 emulator boot all passed. The emulator action executes script lines separately with /usr/bin/sh -c; a standalone opening brace from a brace group caused a shell syntax error. No test assertion ran and no JUnit XML exists.
- The transient generated probe was removed and submodule cleanliness passed. Failure evidence artifact 15264951907 (4,187 bytes; SHA-256 f9b41f59e6c24e8c5a1be548ee9434a7dec26223e26f92a8b6cde076fd43afa5) uploaded.
- Corrected only the workflow command: one bash -c invocation with separate echo-to-tee writes; tests and acceptance unchanged. YAML parse, embedded Bash syntax and git diff --check pass. 026EN remains in progress / not accepted pending a new exact-SHA execution. See audit §24.354.

### 4.27.310 Task 026EN attempt 2 — D8 minSdk blocker and API-35 test-only override plan (2026-11-28)

- Run 46150180455 / job 140994890640 on exact Badcat SHA 436ec5dfd0753954fdb274ec76352704f69c6bba and pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a passed source/pin, clean submodule, capacity/toolchain and API 35 emulator setup, but failed at :app:mergeExtDexAppDebug before JUnit discovery. D8 rejected MethodHandle.invoke/invokeExact in pinned htmlunit-core-js 5.3.0-legado.4 because the app declares minSdk 23 and D8 requires API 26. This is a build/dependency compatibility failure, not a test assertion. No tests ran.
- Artifact 15264984504 (6,675 bytes), archive SHA-256 1653db7789fdd41ab46156d7fd4013217d7fa8d104cdb5e7f05e3e6da7c25625; all 9 internal checksums passed. Generated probe SHA-256 c02e4927797aef83e0534c544ff830a4c1095d2ff00c9b28bd34a8f2f44b424e; probe cleanup and pinned submodule clean verification passed.
- Bounded next run uses an ephemeral CI Gradle init script: assert source minSdk=23, override only the API-35 test build to minSdk=26 via Android Components finalizeDsl, and run the same three tests unchanged. No tracked Gradle or product/upstream source changes. Any pass establishes persistence behavior on API 35 only; it does not resolve production minSdk23/D8 compatibility. See audit §24.355.

### 4.27.311 Task 026EN attempt 3 — Gradle init-script minSdk DSL correction (2026-11-28)

- Run 46151254519 / job 140998172516 on exact Badcat SHA 40f98977812a71ff3b74b93500942dc6412c9ba2 and fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a passed source/pin, runner capacity, toolchain and API35 emulator setup. Gradle init script failed at project configuration because defaultConfig.minSdk is an Integer in the pinned AGP, not an object with apiLevel; no test compile or assertion ran.
- Artifact 15265537511, 6,522 bytes, archive SHA-256 4f6043bd4dfba1096886bd5bc39b5c2a867b03dcf45e79baf6ea01adabb2d4a7; all 12 internal checksums pass after removing artifact-root prefixes. Transient probe cleanup and submodule clean passed.
- Corrected only the ephemeral init script to read defaultConfig.minSdk directly, still asserting source value 23 before test-only override to 26. Test assertions and production files unchanged. 026EN remains in progress / not accepted pending a new run. See audit §24.356.


### 4.27.312 Task 026EN attempt 4 result and attempt 5 correction (2026-11-28)

- Run 46151901873 / job 141000144651 on exact Badcat SHA d679dc5993862493a917c1ea0c10c112939ac1c9 and pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a passed source/pin, capacity, JDK/Gradle/SDK, API 35 emulator and CI-only minSdk override gates. Connected instrumentation task reported 3 tests started and finished; Gradle BUILD SUCCESSFUL / exit 0 in 7m57s.
- Finalizer failed because it searched the Android connected-test XML filename for the test class name. Android's connected-test XML output is device-oriented; the class name is recorded inside testcase elements, not guaranteed in the filename. Artifact 15265404438 (10,340 bytes), ZIP SHA-256 e76e8911db989fa7c92236aeefea1b30480fc13c81543331dde534d4689854d2; all 12 internal checksums passed. However, no XML or parsed test summary was included, so assertion-level PASS is not claimed.
- Transient probe deletion and pinned submodule clean verification passed. Attempt 5 changes only finalizer discovery to inspect all XML files in the connected-test result directory, then validate the exact three testcase names and aggregate zero-failure totals. See audit §§24.357–24.358.
- 026EN remains IN_PROGRESS / NOT ACCEPTED. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.313 Task 026EN attempt 5 result — Room/DAO/RuleData persistence contracts PASS (2026-11-28)

- GitHub run 46153012788 / job 141003513672 SUCCESS, all 20 steps; exact Badcat SHA f35cc4da5a8545ce8046c36096ea03705faf12b1 and fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Runner 16,759,431,168 bytes effective RAM / 15,699,116,032 available / 4 CPUs; Temurin JDK 21.0.13+2, Gradle 8.14.4, Android SDK35/36, API35 Google APIs x86_64 emulator.
- API35 instrumentation ran the exact generated RuntimeModelPersistenceProbeTest. Gradle BUILD SUCCESSFUL / exit 0 in 7m27s; JUnit XML exactly 3 tests / 0 failures / 0 errors / 0 skipped, all three preregistered testcase names match. Room SQL-vs-Kotlin/DAO defaults, BookChapter composite/unique identity REPLACE behavior, and RuleData 9,999/10,000 file persistence/object recreation/replacement/null deletion passed.
- Test-only ephemeral minSdk override explicitly recorded source minSdk23 -> instrumentation minSdk26; product build files unchanged. This does not resolve production minSdk23 D8/MethodHandle compatibility.
- Generated probe SHA-256 c02e4927797aef83e0534c544ff830a4c1095d2ff00c9b28bd34a8f2f44b424e; probe removed and pinned submodule clean after run. Artifact 15266896894, 11,367 bytes, ZIP SHA-256 81562dbf87ed7c2a83e7479fbcaa9a83b290bce51d3366bcfd91e2764ff7bd84; all 14 internal checksum entries independently verified.
- 026EN COMPLETE for its registered three persistence contracts only. Full process restart, broader serialization/default/null contracts, minSdk23 build and complete Runtime compatibility remain open. Phase A OPEN; Stage-0 in_progress / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. See audit §24.359.

### 4.27.314 Task 026EO preregistration — production minSdk23 / HtmlUnit D8 blocker diagnosis (2026-11-28)

- Start HEAD c7163d778cb76d4008767c453565cd22338451f7; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Diagnose the D8 failure from pinned HtmlUnit core-js MethodHandle.invoke/invokeExact use under product minSdk23, exposed while 026EN used a CI-only API35 test minSdk26 override.
- Read-only investigation of exact dependency coordinates/hash, resolved dependency path, affected bytecode/class/method/opcode, D8/AGP diagnostics and supported desugaring/toolchain behavior. Compare options without changing source, dependency, product minSdk, Gradle, D8/R8, desugaring or upstream pin.
- Only audit and this overview may change. Any reproducibility workflow or production/dependency/build modification requires a separate preregistration. Acceptance requires exact artifact/hash and affected bytecode/API requirement, toolchain-supported remediation analysis and semantic-risk assessment. Do not claim resolution absent a production-configuration minSdk23 D8/DEX pass and API23 runtime verification.
- Registered / in progress. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.360.

### 4.27.315 Task 026EO diagnosis — HtmlUnit VarHandle explains D8 failure, API33 runtime caveat (2026-11-28)

- Exact dependency chain: org.htmlunit:htmlunit-core-js:5.3.0-legado.4 from pinned local Maven repo -> :modules:rhino api dependency -> app. Jar SHA-256 d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7; source metadata pins packaging 3eb5071cdca4a357119d1063a53d5f2d47984ed2 and Rhino fork 76460c0312bfd351df6f2bb11168102cdb54170a.
- Exact D8 failure on minSdk23 names SlotMapOwner$ThreadedAccess.checkAndReplaceMap and says MethodHandle.invoke/invokeExact require min API26. javap shows this method invokes signature-polymorphic VarHandle.compareAndExchange; Android documents VarHandle access-mode invocation as equivalent to MethodHandle.invoke. Exact artifact bytecode uses VarHandle and Lookup.findVarHandle, both Android API33 APIs. Hence API26 is only the D8 instruction floor, not a safe runtime floor for the VarHandle path.
- Pinned upstream already has .github/scripts/source-browser-test.init.gradle documenting unshrunk HtmlUnit MethodHandle calls, setting test variant minSdk26, and running tests on API36. Existing app already enables core-library desugaring with desugar_jdk_libs_nio 2.1.5; documented desugaring API tables do not list VarHandle support. Simply toggling/upgrading desugaring is not a supported fix.
- Options: minSdk26 alone is not safe for API26–32 VarHandle execution; minSdk33 is technically conservative for this path but drops API23–32 support and needs product approval; removing Rhino is incompatible; preferred API23-preserving investigation is a reproducible fork-source replacement of this VarHandle compareAndExchange with an API23-compatible atomic primitive, subject to exact memory-ordering/witness/concurrency/serialization/JS regression proof. No code/dependency/build/minSdk changes made. Task 026EO remains PARTIAL / remediation unresolved. See audit §24.361.
- Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.316 Task 026EP preregistration — HtmlUnit SlotMap API23 atomic-update source PoC (2026-11-28)

- Start HEAD 5286c76039cbbf9f82b69c1d34862d4bfd453cbb; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Investigate a CI-only source fork patch for SlotMapOwner.ThreadedAccess: replace API33 VarHandle compareAndExchange with an API23-compatible AtomicReferenceFieldUpdater strategy while preserving exact witness-return and atomic/volatile ordering semantics.
- Source pins from exact jar metadata: packaging commit 3eb5071cdca4a357119d1063a53d5f2d47984ed2; Rhino fork commit 76460c0312bfd351df6f2bb11168102cdb54170a. Any source/patch/rebuilt jar/app substitution remains ephemeral in GitHub CI. Only a dedicated workflow and audit/overview docs may be tracked; no production dependency/build/source or submodule changes.
- Acceptance requires exact source identity, patch diff and rebuilt artifact hash, bytecode proof that VarHandle/signature-polymorphic calls are removed, exact product minSdk23 D8/DEX pass without override, atomic witness/concurrency/memory-ordering tests, relevant Rhino/Badcat JS regression tests, API23 runtime plus API33+ parity, reproducible evidence hashes and clean pinned submodule. Fail closed if volatile-field/updater constraints or semantics cannot be proven.
- Registered / in progress. No production integration is authorized by this PoC. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.362.

### 4.27.317 Task 026EP amendment — Badcat product minimum API 28 (2026-11-28)

- User authorized Android API 28 as the lowest supported product API. Verified root `app/build.gradle.kts` already has `minSdk = 28`; `legado-rhino` library has minSdk 26. The upstream Legado test app minSdk 23 is not the Badcat product floor. No product minSdk edit is required.
- Important: API 28 clears D8's API 26 signature-polymorphic threshold but does not provide `VarHandle` / `findVarHandle`, introduced in API 33. The unmodified pinned HtmlUnit `SlotMapOwner.ThreadedAccess` is therefore still not runtime-safe on API 28–32.
- Amend 026EP to validate the actual root Badcat app (`minSdk=28`) using an ephemeral rebuilt pinned Rhino/HtmlUnit source artifact: reproduce the original-jar API28 VarHandle blocker at D8 or runtime; patch only the `ThreadedAccess` compare-and-exchange implementation with an API28-available atomic updater while preserving witness and memory-ordering semantics; run source concurrency tests, root D8/DEX, real API28 instrumentation, and API33+ regression. CI-only dependency substitution and test source must be removed; no tracked production or upstream submodule changes.
- API23 runtime is no longer required. API28 is the minimum target, not proof that the original VarHandle implementation works there. See audit §24.363; all Stage-0 gates remain unchanged.
- Active CI workflow: .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml; the API23-only workflow is superseded and removed from the current tree.
- Probe reaches the actual ThreadedAccess path directly: the pinned Rhino source disables thread-safe default SlotMaps, so ordinary NativeObject property writes would not prove VarHandle execution. A CI-only same-package helper calls ThreadedAccess with THREAD_SAFE_EMPTY_SLOT_MAP and checks compare-exchange witness and contention behavior.

### 4.27.316 Task 026EP attempt 1 — fork test fixture generic correction (2026-11-28)

- Exact SHA e628d37c6f9901f4887a1db4a3ce95c912855ea2; run 46156440115 / job 141014023297: failed at :rhino:compileTestJava. The patch was applied and main Rhino source compiled, but 22 fixture errors came from using SlotMap<ScriptableObject> where the F-bounded generic requires PropHolder<T>; ScriptableObject is SlotMapOwner<Scriptable>, so the fixture must use SlotMap<Scriptable>.
- Source checkout, runner/toolchain/SDK, patch application and cleanup/submodule-clean checks passed. Focused tests, packaging, root D8, API28/API35 device checks and root unit tests were skipped. Artifact 15267922481, ZIP digest 00ee42d14466bc464a384304389b4d6bf69553866f81b1c971bc7451e2df3dd7; partial evidence only.
- Corrected the generated fork fixture's generic type to Scriptable; Android helper already used that type. No product or pinned upstream files changed. 026EP remains in progress / not accepted. Next: rerun source tests on a new exact SHA, then proceed through the full fail-closed API28/API35 proof only if source tests pass.

### 4.27.318 Task 026EN exact-SHA revalidation — Room/DAO/RuleData persistence contracts PASS (2026-11-28)

- GitHub run `46157967758` / job `141018696054` SUCCESS on exact Badcat SHA `7f508841d88387790b53379b798f882de18ee537`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`; all 20 steps passed.
- API35 instrumentation JUnit XML confirms exactly 3/3 preregistered tests, 0 failures/errors/skips: Room SQL/Kotlin/DAO defaults; BookChapter composite PK + unique-index REPLACE semantics; RuleData 9,999/10,000 file persistence, object recreation, replacement and deletion. Gradle BUILD SUCCESSFUL / exit 0.
- Test harness only: upstream reference App source minSdk 23 was asserted and CI-only instrumentation minSdk overridden to 26; API35 emulator. This is not Badcat product minSdk or API28 runtime evidence. Product build files unchanged; generated probe removed; Legado submodule clean.
- Artifact `15269225814`, 11,361 bytes, ZIP SHA-256 `6ded076105b42a12e68d3d428843f9b673d1ee6d6a2c20f14beb24572286e876`; downloaded archive hash and all 14 internal checksums verified. Full details in audit §24.365.
- 026EN registered three persistence contracts revalidated PASS on this exact SHA only. Broader model serialization/default/null, process restart and full Runtime gates remain open. Phase A OPEN; Stage-0 in_progress / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.319 Task 026EP attempt 2 — API28 emulator infrastructure failure; source patch gates partial (2026-11-28)

- Run `46157967775` / job `141018695823`, exact Badcat SHA `7f508841d88387790b53379b798f882de18ee537`, Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`: FAILURE. Fork SlotMap tests passed, patched HtmlUnit package rebuilt, and original artifact D8 passed at actual product minSdk28. Patched jar SHA-256 `67355bf0da65dc4132237f8a8e5ba4831c143b23756bffa4bdd23c074f63180e`; javap shows volatile slotMap + AtomicReferenceFieldUpdater CAS and no VarHandle/MethodHandle call in ThreadedAccess.
- API28 emulator never appeared in ADB; action timed out with `device 'emulator-5554' not found`. Original API28 runtime reproduction and patched API28 runtime tests did not run; API35 parity and root unit tests were skipped. Finalizer failed closed due missing downstream evidence. This is an emulator infrastructure failure, not evidence of patch runtime failure or success.
- Cleanup passed; temporary source/dependency/probe state removed and Legado submodule clean. Partial artifact `15269246513`, ZIP SHA-256 `0e091f23a7a4b6fca76d5630b142e5402effaa462d624fd96f14498ecfa3068c`.
- Attempt 3: align API28 emulator setup with proven Android build workflow: `disable-animations: false` plus prelaunch `emulator -accel-check`; preserve all tests and acceptance gates. See audit §24.366.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.320 Exact-SHA revalidation and active CI checkpoint (2026-11-28)

- 026EN Room/DAO/RuleData contracts revalidated PASS on Badcat SHA `f089e2e3e0985395b4f91771375cbf2ebd24f1ab`, Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`: run `46159525230` / job `141023477046`, SUCCESS. API35 JUnit XML: exactly 3/3 preregistered tests, 0 failures/errors/skips. Artifact `15268324623`, ZIP SHA-256 `9098372eca290ce6e093b8e7e2f44fed232101c5467c5e39750e99f8206071e8`; all 14 internal checksums passed. Upstream reference App test harness only, source minSdk23 with CI-only test override26; no Badcat product build change. Details audit §24.367.
- 026EP attempt 3 is active on the same exact SHA: run `46159525124` / job `141023476979`. Steps 1–12 passed through exact source setup, fork source/concurrency tests, patched package rebuild and original-jar D8 classification at product minSdk28. API28 original/patched runtime step 13 remains in progress; API35, root unit tests, cleanup and evidence are pending. No runtime acceptance yet. Details audit §24.368.
- Android Debug collateral run `46159525181` / job `141023477325` remains in progress only on best-effort live source smoke at this checkpoint. Completed: 43 suites / 359 unit tests, 0 failures/errors/skips; API28 instrumentation 5/5; API35 instrumentation 5/5; Debug APK artifact uploaded. Pinshuzhai live reading is in progress; final live-source report and final run conclusion remain pending. Details audit §24.369.
- Gate unchanged: Phase A OPEN; Stage-0 in_progress / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.321 Task 026EP attempt 3 — KVM permission root cause and correction preregistered (2026-11-28)

- Run `46159525124` / job `141023476979`, exact Badcat SHA `f089e2e3e0985395b4f91771375cbf2ebd24f1ab`: failed at API28 emulator launch. The prelaunch `emulator -accel-check` conclusively reports `/dev/kvm` permission denied (`accel: 11`); ADB cannot see `emulator-5554`. This is runner infrastructure, before API28 test script/assertions; API35/root tests skipped; cleanup passed and finalizer correctly failed closed.
- Source tests/concurrency tests, patched jar build and original D8 at product minSdk28 passed. Partial artifact `15269785934`, ZIP SHA-256 `bdf607f9fb5295996da8176badd1f6a15dc922352237d709f08ce64bdcba12f8`; patch SHA `0d1c7f59d6390d007b52f2b28cb47dad01624f58a0798fb90de054a280eab9db`; rebuilt jar SHA `876002e9d45c770a66afcb2c52b93664d900a0fede8d09bef102035ffd01de04`. Legado submodule cleanup passed; no runtime pass claimed.
- Next correction preregistered: copy the exact proven `Enable KVM access for Android emulator` step from `.github/workflows/android-build.yml` into the SlotMap workflow before API28 emulator launch, retaining the accel check and all existing acceptance tests. No product or upstream changes. Details audit §24.370.
- Android Debug run `46159525181` completed SUCCESS on the same SHA. In addition to 43 suites/359 unit tests and API28/API35 5/5 instrumentation, independent live-source smoke reports now confirm Bixiange and Pinshuzhai search→detail→TOC→chapter content. These are bounded Python HTTP/HTML source probes, not execution through Badcat's Legado JS/rule runtime; see audit §24.369 and subsequent evidence update.
- Gate unchanged: Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.320 Exact-SHA f089e2e collateral CI — persistence PASS, Android Debug PASS, SlotMap emulator blocker (2026-11-28)

- Room/RuleData run `46159525230` / job `141023477046` SUCCESS: API35 instrumentation 3/3 exact tests, 0 failures/errors/skips; artifact `15268324623`, ZIP SHA-256 `9098372eca290ce6e093b8e7e2f44fed232101c5467c5e39750e99f8206071e8`; all 14 internal checksums verified. Test-only upstream minSdk 23->26 override, not Badcat product/API28 evidence.
- Android Debug run `46159525181` / job `141023477325` SUCCESS, all 53 steps. Unit reports: 43 suites / 359 tests / 0 failures/errors/skips. API28 and API35 instrumentation each 5/5. Debug APK 32,008,409 bytes; SHA-256 `71709197ef1b9135962a9cd3a368db32ab6c532f1628dd39ed1134c3d5393647`. DEX proof limited to pinned RuleAnalyzer class definition. Bixiange and Pinshuzhai search→detail→TOC→chapter scripts passed via direct Python HTTP/HTML, not Badcat Runtime E2E; Nyasama endpoints 3/5 usable.
- SlotMap run `46159525124` / job `141023476979` FAILURE: source concurrency tests, patched jar rebuild and original minSdk28 D8 passed; API28 emulator never appeared in ADB and timed out after 600 seconds. No API28 runtime, API35 parity or root Rhino tests executed. Root cause investigation found the SlotMap workflow omitted the KVM permission step present in the known-good Android Debug workflow and required by emulator-runner on Linux. Artifact `15269785934`, ZIP SHA-256 `bdf607f9fb5295996da8176badd1f6a15dc922352237d709f08ce64bdcba12f8`, partial evidence; cleanup/submodule clean passed.
- Attempt 4 will add the proven KVM setup and gate the emulator step on it; all compatibility assertions remain unchanged. Full details in audit §§24.367–24.369.
- Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.322 Android Debug final result and SlotMap KVM correction (2026-11-28)

- Android Debug run `46159525181` / job `141023477325`, exact SHA `f089e2e3e0985395b4f91771375cbf2ebd24f1ab`: SUCCESS. Unit report: 43 suites / 359 tests / 0 failures/errors/skips; API28 and API35 instrumentation each 5/5. Debug APK artifact `15268709026`, ZIP SHA-256 `db0c21cd28031845e026f2f64a5b8db03dff840c04882c22b5187a835ab965e3`; extracted APK SHA-256 `71709197ef1b9135962a9cd3a368db32ab6c532f1628dd39ed1134c3d5393647`.
- Bounded external smoke: Bixiange and Pinshuzhai each passed standalone Python search→detail→TOC→chapter probes (114-page AJAX TOC / 2,884 chars; 1,650 chapters / 3,116 chars). Nyasama search endpoints 3/5 usable; public source sweep 8/14 GETs non-empty HTTP200; static POST sweep was paused. These are not app/Legado JS pipeline E2E and do not imply broad source compatibility. Details audit §24.371.
- 026EP attempt 3's exact root cause was `/dev/kvm` permission denied (`emulator -accel-check`, `accel: 11`), not an unknown emulator failure. Attempt 4 implemented the exact KVM permission setup from the successful Android Debug workflow in commit `58d6d66fc571b33daee15b9b48a2edc97793e3f8`; YAML parse and 12 embedded Bash scripts passed. New SlotMap run `46161056812` on that exact SHA is in progress, still at SDK install; KVM and API28 steps are pending. No compatibility pass claimed. Details audit §24.372.
- Gate unchanged: Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.323 Task 026EP attempt 4 live checkpoint — KVM enabled, API28 runtime step active (2026-11-28)

- Run `46161056812` / job `141028245634` validates exact Badcat SHA `58d6d66fc571b33daee15b9b48a2edc97793e3f8` and fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Steps 1–12 passed; step 13 KVM permission setup now passed; step 14 API28 original/patched runtime proof is in progress. API35 parity, root Rhino tests, cleanup and final evidence remain pending.
- This is only confirmation that `/dev/kvm` setup step passed; no API28 test result/log/JUnit has been received yet. Do not claim runtime compatibility. See audit §24.373.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.324 Task 026EP attempt 4 result — KVM/API28 boot passed; emulator script wrapper failed (2026-11-28)

- Run `46161056812` / job `141028245634`, exact Badcat SHA `58d6d66fc571b33daee15b9b48a2edc97793e3f8`: FAILURE. KVM permission step passed; `emulator -accel-check` returned 0 and confirmed KVM usable. API28 Android 9 emulator booted successfully (`boot_completed=1`, fingerprint captured). Source concurrency tests, patched jar rebuild and original pinned jar D8 at product minSdk28 passed.
- API28 runtime step failed before any original/patched assertions: android-emulator-runner executes script content as separate `/usr/bin/sh -c` lines, splitting multiline `if/fi` and embedded Python heredoc; shell reports `expecting "fi"`. API35/root tests skipped; cleanup succeeded; finalizer correctly failed closed. Partial artifact `15269837050`, ZIP SHA-256 `a7faed07cbb1127bf960602acbad139a9fc12267ffca7b95737c00b49aa32310`; no API28 JUnit. Patch SHA `0d1c7f59d6390d007b52f2b28cb47dad01624f58a0798fb90de054a280eab9db`; rebuilt jar SHA `0b92335dff210e1545478b23fd7e85f6058b2774147ce3b3b5c5694fea1dcdaf`.
- Next correction preregistered: write full API28/API35 scripts to files in an ordinary workflow run step, `bash -n` them and call each from emulator-runner as one line (`bash path/to/script.sh`). Preserve all acceptance assertions. Details audit §24.374.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; no production integration. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.325 Task 026EP attempt 5 implementation — single-shell emulator scripts; CI pending (2026-11-28)

- Workflow-only commit `3157969c79255eea027ada5456a2d1cb62c73ba6`: materializes complete API28/API35 emulator script bodies as files in an ordinary run step, validates each with `bash -n`, records their hashes, and calls each emulator action script as one command (`bash path/to/script.sh`). This addresses attempt 4's `expecting fi` shell-splitting failure without changing test assertions.
- YAML parse, 13 embedded normal-run Bash scripts, generated API28/API35 script syntax, step ordering and single-line action commands all passed local checks; `git diff --check` passed.
- New exact-SHA SlotMap run `46161849003` / job `141030683739` is in progress on `3157969c...`; currently SDK package install step 6 active. No API28 result yet. Details audit §24.375.
- Gate unchanged: 026EP IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.326 Task 026EP attempt 6 — exact-SHA CI blocked by Maven Central 429; failed job retry (2026-11-28)

- Exact Badcat SHA `3460032b440faf04fa09299a351565430bde821e`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`; run `46162021160` / job `141031213048`: FAILURE at fork SlotMap test dependency resolution. Gradle could not resolve Kotlin Gradle Plugin 2.3.20 BOM from Maven Central, HTTP 429 Too Many Requests. This is dependency rate limiting before test execution, not a SlotMap assertion or product failure.
- Source identity/API28/toolchain/SDK setup and patch application passed; patch SHA `0d1c7f59d6390d007b52f2b28cb47dad01624f58a0798fb90de054a280eab9db`. KVM setup passed. Fork tests and later package/D8/API28/API35/root tests did not run. Cleanup passed and pinned Legado worktree was clean; finalizer correctly failed closed. Partial artifact `15269577536`, 4,844 bytes, ZIP SHA-256 `bf43ab644d4c4549f5e69d867f9ce12ecd871200cd16ecce1e0a18a8df3dba89`.
- Separate run `46161849003` on SHA `3157969c...` has passed fork concurrency tests, package rebuild and probe preparation; original jar D8 classification is currently active. Its results do not transfer to SHA `3460032`.
- Rerun only failed job `141031213048` from run `46162021160` to retry transient Maven Central 429. Collateral Android Debug `46162021214` / job `141031213271` and Room/RuleData `46162021133` / job `141031212829` remain pending on the same exact SHA.
- No product/upstream changes. 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. See audit §24.376.

### 4.27.327 Task 026EP attempt 5 live checkpoint — API28 emulator runtime probe active (2026-11-28)

- Run `46161849003` / job `141030683739`, exact Badcat SHA `3157969c79255eea027ada5456a2d1cb62c73ba6`, fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`: source concurrency tests, patched HtmlUnit package rebuild, ephemeral probe preparation, original pinned jar minSdk28 D8 classification, KVM setup and generated API28/API35 script materialization all passed. Step 15 API28 original/patched runtime proof is now in progress; API35 parity, root Rhino/runtime tests and cleanup are pending. Job logs are not yet available while the emulator step runs; no runtime result claimed.
- Newer run `46162021160` on exact SHA `3460032b...` failed before source tests because Maven Central returned HTTP 429 for Kotlin Gradle Plugin 2.3.20 BOM. Failed job `141031213048` has been rerun (attempt 2; new job `141032165873`, currently SDK install). Separate exact SHA/attempt; no result transfer.
- Collateral same-SHA Android Debug `46162021214` / job `141031213271` is active at API28 instrumentation; Room/RuleData `46162021133` / job `141031212829` is active at API35 instrumentation.
- Branch HEAD `78b60cecd6be95436d5790cb9d7e3f905f75499d` matches remote; worktree clean; Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a` clean. Details audit §24.377.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.328 Task 026EP attempt 5 result — API28 generated test fixture type mismatch; correction preregistered (2026-11-28)

- Run `46161849003` / job `141030683739`, exact Badcat SHA `3157969c79255eea027ada5456a2d1cb62c73ba6`, Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`: FAILURE at API28 Android test Java compilation, not runtime. API28 emulator boot succeeded; steps 1–14 passed, including fork concurrency tests, package rebuild, original minSdk28 D8 classification, KVM and single-shell scripts.
- Compiler errors: generated test declared `Scriptable scope = cx.initStandardObjects()` but pinned fork API returns `TopLevel`; then passed Scriptable to `evaluateString`, which requires `VarScope`. Exact fork source `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a` confirms `TopLevel extends ScopeObject` and `ScopeObject implements VarScope`. Fix is to use `TopLevel scope` and pass it directly. This is a test fixture/API type mismatch, not a product or runtime patch failure.
- Original jar D8 at minSdk28 passed, but original API28 runtime reproduction did not execute. Patched API28 3-test JUnit, API35 parity and root app tests did not execute; cleanup passed; finalizer correctly failed closed. Artifact `15269947382`, 1,809,591 bytes, SHA-256 `aa170627062d664659748ad895afb5725845466e3016e3f57eeda4d05e7daf5f`, downloaded and inspected; no passing runtime JUnit.
- Preregistered workflow-only fix: change generated test to import/use `TopLevel` for `initStandardObjects()` and pass it to `evaluateString(VarScope,...)`; retain all three assertions and remaining API35/root/cleanup gates. No product source/dependency/minSdk/upstream edits.
- Retry run `46162021160` attempt 2 / job `141032165873` on SHA `3460032b...` has passed source tests, rebuild and probe preparation and is at original jar D8 step; same fixture mismatch is present in that snapshot. Android Debug `46162021214` and Room/RuleData `46162021133` collateral runs remain independently active. Details audit §24.378.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.329 Task 026EP retry and collateral results; corrected fixture run active (2026-11-28)

- Retry run `46162021160` attempt 2 / job `141032165873`, exact SHA `3460032b440faf04fa09299a351565430bde821e`: failed at API28 Android test Java compilation with the same confirmed fixture mismatch as attempt 5: `initStandardObjects()` returns `TopLevel`, while `evaluateString` accepts `VarScope`; generated fixture incorrectly used `Scriptable`. API28 emulator booted; steps 1–14 passed; source concurrency tests, package rebuild, original D8, KVM and scripts passed. No API28 runtime assertions; API35/root tests skipped; cleanup passed; finalizer failed closed. Artifact `15269888124`, digest `be55b6532af50842a22f6315089184402ed4e190440bdeeaa44ce4b8f94f4494`.
- Corrected workflow-only commit `fdbd7577f60525837d9f25e599e263ccf3da8f9a`: generated Android test now imports and uses `TopLevel` and passes it directly to `evaluateString`. This is valid against pinned fork `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a` because `TopLevel` implements `VarScope`. New SlotMap run `46163025696` / job `141034347859` is in progress at exact fork concurrency tests (steps 1–8 passed); Android compile/runtime/API35/root tests not yet reached.
- Android Debug CI #3742: run `46162021214` / job `141031213271`, SHA `3460032b...`, SUCCESS, 53/53 steps. Unit tests 43 suites / 359 tests, 0 failures/errors/skips. API28 and API35 instrumentation each 5/5. Tests cover RuleAnalyzer APK class availability, cookie domain/path expiry/invalidation, and real WebView provider overloads. Debug APK archive `15269844448`, ZIP digest `1b77009d04deb63514518d7ceb79dcbb67eea86b4bff195f3e846796d1e4d39f`, extracted APK SHA-256 `192e91f31bd45380d50cf4bb4269823e441898353b1783dcd40cd882e7473fa5`; DEX proof is only RuleAnalyzer class presence.
- Same run's Bixiange and Pinshuzhai reports confirm limited search→detail→TOC→chapter probes (Bixiange 114-page AJAX TOC/2,884 chars; Pinshuzhai 1,650 chapters/3,116 chars), but both are standalone Python HTTP/HTML scripts, not Badcat/Legado Rhino runtime E2E. Unit artifact `15270567041` (43 suites/359 tests); API28 report `15269638091`; API35 report `15270443096`.
- Separate Room/RuleData CI #31 run `46162021133` / job `141031212829`, same SHA `3460032b...`: SUCCESS, API35 JUnit 3/3, 0 failures/errors/skips. Exact contracts: SQL/Kotlin/DAO defaults, chapter composite key/unique index replace, and 9,999/10,000 large-variable file persistence/object recreation/replacement/deletion. Artifact `15269722941`. CI-only upstream test minSdk override 26; not product minSdk evidence.
- New exact-SHA collateral runs on corrected SHA `fdbd7577...`: Android Debug #3746 / job `141034348172` active at runtime classpath check; Room/RuleData #35 / run `46163025624` active. Older docs-triggered SlotMap run #20 on `213adad7...` is also running but contains the old fixture. Full details audit §§24.379–24.381.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.330 Task 026EP attempt 7 result — API28 ART rejects updater patch; monitor replacement registered (2026-11-28)

- Corrected TopLevel/VarScope fixture compiled and ran on API28, but the AtomicReferenceFieldUpdater patch failed at runtime. Run #21 46163025696 / job 141034347859, exact Badcat SHA fdbd7577f60525837d9f25e599e263ccf3da8f9a: steps 1–14 success; API28 emulator booted; all 3 tests started, with 2 failures. The standard Rhino scope test passed; compare/exchange witness and contended promotion failed with ART VerifyError in SlotMapOwner$ThreadedAccess.checkAndReplaceMap, DEX offset [0x2], register v1 SlotMapOwner but expected Object[]; subsequent call yielded NoClassDefFoundError. API35 and root tests skipped; cleanup and pinned submodule cleanliness passed; finalizer failed closed. Artifact 15269968848, ZIP digest 898eb72a04060b2341904ece0fafb0e31bd754d02bfd115b4954e38aa24240a6; patched jar SHA 6b8a8dca6a0f5f1e72be625de27cdeaada41503b086f5779f701e3fdcfb267fc.
- Duplicate runs #22 46163613901 / job 141036176784 on SHA 59ff9c7f... and #23 46163954741 / job 141037230050 on SHA 12416cfc... reproduce the same two API28 failures; both pass steps 1–14 and cleanup, skip API35/root tests. #23 artifact 15271107168, ZIP digest cfa5c01220a3ac994bb3ad916a38c78e9317dc281d2e0dc2d5b9ff2e9028d206. No pass is inferred from the duplicate attempts.
- Exact pinned fork source callsite audit: thread-safe promotion flows from ThreadSafeEmptySlotMap/ThreadSafeSingleEntrySlotMap through ThreadedAccess.checkAndReplaceMap; direct setMap is used by non-thread-safe map paths and deserialization. Therefore the next bounded CI-only patch will remove AtomicReferenceFieldUpdater, retain volatile slotMap, and perform the witness read/conditional write inside synchronized(owner). This serializes the only concurrent promotion writers, gives a linearizable witness result and volatile publication, and avoids the API28 ART verifier failure. Existing source concurrency tests and API28/API35/root gates remain unchanged; add a no-VarHandle/no-MethodHandle/no-updater source/bytecode guard.
- Workflow-only change remains ephemeral; no production app/dependency/minSdk/pinned Legado/UI edits. Android Debug #3746 and Room #35 on fdbd7577... passed; #3747 on 59ff9c7f... failed; Room #36 passed; current-SHA Android Debug #3748 is in progress and Room #37 passed. These are independent collateral checks.
- 026EP remains IN_PROGRESS / NOT ACCEPTED. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. See audit §24.382.

### 4.27.331 Task 026EP attempt 8 result — synchronized bytecode verified; API28 helper class-loading issue registered (2026-11-28)

- SlotMap run #25 46166438072 / job 141044900301, exact Badcat SHA 5245af242a452abb2975cf1c2141547b84989454, fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a: FAILURE. Steps 1–14 passed, including exact fork concurrency tests, rebuilt HtmlUnit package, original jar D8 at minSdk28, KVM and script generation. API28 step 15 failed 2/3 tests; standard Rhino scope passed, witness/mismatch and contended promotion failed with NoClassDefFoundError: SlotMapOwner$ThreadedAccess. API35/root tests skipped; cleanup passed; finalizer failed closed; evidence upload passed.
- Patched jar SHA-256 7e89960c29f37a24e56e40c783013aace0b3e8906f842155c7bc8428593c3b51; javap confirms monitorenter/monitorexit, no VarHandle/MethodHandle/updater references, and volatile slotMap. However uploaded original API28 log also shows NoClassDefFoundError for ThreadedAccess and contains no VarHandle text. The expected original VarHandle runtime failure is therefore not proven. Artifact 15272161864, ZIP SHA-256 c7a3cd53e0d79e2cd8cf4f1b6707ee7ee03a2d053b8f28142efe056eb7ed6d31.
- Next workflow-only correction preregistered: compile the public SlotMap probe helper into app/src/debug/java (target APK class loader), keep instrumentation tests in androidTest calling the public helper, collect JUnit/UTP reports and adb logcat even after failure, and require explicit VarHandle evidence for original-runtime classification. Preserve all acceptance gates; no product/upstream changes. Details audit §24.383.
- Android Debug #3750 46166438094 / job 141044901598, same exact SHA: SUCCESS, 53/53 steps; 43 JUnit suites / 359 tests / 0 failures/errors/skips; API28 and API35 instrumentation each 5/5; Debug APK SHA-256 c4ae15442d302b849310faefef84d89c05826873d02892d50a217bcc13bab569. Bixiange standalone HTTP/HTML probe passed (114-page TOC, 2,884 chars); Pinshuzhai search passed but detail timed out after three retries. Not app Runtime E2E.
- Room/RuleData #39 46166438060 attempt 1 failed due Maven Central HTTP 429 resolving R8 9.1.29; failed job rerun as attempt 2 / job 141048361466, currently at API35 instrumentation. No result yet.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.332 Task 026EP attempt 9 preregistration and Room/RuleData #39 retry result (2026-11-28)

- **Task ID:** 026EP-API28-CLASSLOADER-DIAGNOSTICS-ATTEMPT-9
- **Start HEAD:** 3d26e456aef72d12dd8e16c7bfb2615904071b1f; branch integration/legado-upstream-runtime; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; product minSdk remains 28.
- **Dependency/result closure:** SlotMap attempt 8 run 46166438072 / job 141044900301, exact Badcat SHA 5245af242a452abb2975cf1c2141547b84989454, failed at API28 step 15 after all setup/source tests/rebuild/D8/KVM/script steps passed. Standard Rhino test passed; the two direct package-private ThreadedAccess tests failed with NoClassDefFoundError; API35/root tests skipped; cleanup passed; finalizer failed closed. The original runtime error did not include explicit VarHandle evidence, so no original VarHandle runtime failure is claimed. The class-loader explanation remains a test-harness hypothesis pending this attempt.
- **Allowed tracked scope:** .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml only for the test correction. The generated public helper moves from app/src/androidTest/java/org/htmlunit/corejs/javascript/ to app/src/debug/java/org/htmlunit/corejs/javascript/, placing it in the target Debug APK class loader alongside the pinned HtmlUnit dependency; the instrumentation test remains under androidTest and calls only its public methods. Cleanup must remove both generated helper and instrumentation source. No Badcat production source, pinned submodule, dependency/version, Gradle/product minSdk, UI, or runtime behavior changes.
- **Diagnostics:** For each API28 original/patched instrumentation invocation, preserve exit code, Gradle log, adb logcat, connected JUnit/UTP output and Android test HTML report even on failure. Original runtime classification requires explicit java/lang/invoke/VarHandle or java.lang.invoke.VarHandle evidence; generic NoClassDefFoundError is unclassified and must fail closed. Patched run must still pass all three named tests, zero failures/errors/skips. API35 original/patched parity, root Rhino/runtime unit tests, source concurrency tests, D8, cleanup, pinned submodule cleanliness, final evidence and checksums remain mandatory.
- **Static validation before push:** parse workflow YAML; run bash -n over every embedded workflow shell and the extracted API28/API35 scripts; verify generated helper path and public test API; git diff --check. CI result is authoritative for compile/runtime behavior.
- **Independent Room/RuleData retry closure:** CI #39 run 46166438060, attempt 2 / job 141048361466, exact Badcat SHA 5245af242a452abb2975cf1c2141547b84989454, fixed Legado SHA above: SUCCESS, all 16 main steps successful; cleanup/submodule clean and evidence upload passed. Artifact 15272039954, 11,372 bytes, ZIP SHA-256 879c532175562fc32f24e38f63dbe62bc58394aea6a3e63fe90bc09278696ff2. Independently inspected JUnit: 3 tests / 0 failures / 0 errors / 0 skipped; roomSqlDefaultsDifferFromKotlinAndDaoDefaults, chapterBigVariableUsesFileAtTenThousandAndSupportsObjectRecreationAndDeletion, chapterCompositeIdentityAndUniqueIndexUseReplaceSemantics. API35 emulator; the CI-only instrumentation minSdk override is separate from unchanged product minSdk28. This closes the retry's registered narrow Room/DAO/RuleData contracts only, not the wider persistence/data-ownership gate or SlotMap.
- **Acceptance remains:** 026EP IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. The next SlotMap result must be tied to its new exact workflow commit SHA.

### 4.27.333 Exact-SHA Room/RuleData #40 PASS; SlotMap #26 API28 gate PASS, later gates active (2026-11-28)

- **Room/RuleData #40:** run 46170990983 / job 141059140658, attempt 1, exact Badcat SHA 00002111314850fb018cd76136093e418eed5333, pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a: SUCCESS. API35 emulator; all configured steps passed, including cleanup, checksums and evidence upload. Artifact 15273852351, 11,365 bytes, ZIP SHA-256 4627d58126a1bcd51a5cd643cb56721ced0b1c220fc2bdd9caea901cf4aeaaca. Downloaded and independently inspected: test-summary RESULT=PASS; exact JUnit 3 tests / 0 failures / 0 errors / 0 skipped; names roomSqlDefaultsDifferFromKotlinAndDaoDefaults, chapterBigVariableUsesFileAtTenThousandAndSupportsObjectRecreationAndDeletion, chapterCompositeIdentityAndUniqueIndexUseReplaceSemantics. instrumentation-exit.txt=0; artifact source identity matches exact Badcat SHA and fixed Legado SHA; LEGADO_WORKTREE_AFTER_PROBE=CLEAN. Narrow Room/DAO/RuleData contract pass only; no broad model/data-owner/migration acceptance.
- **SlotMap #26:** run 46170990982 / job 141059140696, attempt 1, exact same Badcat SHA and Legado pin: steps 1–14 passed, including source patch/concurrency tests, exact HtmlUnit rebuild, generated helper compilation into Debug source set, original pinned jar D8 classification at product minSdk28, KVM and script syntax. Step 15 API28 original-failure + patched-runtime proof is SUCCESS; API35 original/patched parity is now IN_PROGRESS at step 16. Do not infer API35/root test/cleanup/finalizer success until terminal reports are checked. This is the first run with the helper in the target APK class loader; inspect original VarHandle logs, JUnit names and patched 3/3 report after completion.
- **Android Debug #3751:** run 46170990947 / job 141059140444, same exact SHA: 44 steps completed successfully at this checkpoint; API28 CookieManager instrumentation and API35 WebView provider instrumentation steps completed successfully; currently in best-effort public source repository probe step 45. No final workflow conclusion yet. Its tests/build/APK results are independent collateral and cannot substitute for SlotMap gates.
- **Current branch at this checkpoint:** documentation writeback is intentionally separate from active CI snapshots. Active runs above validate exact SHA 00002111314850fb018cd76136093e418eed5333 only. Any subsequent docs commit must not transfer their results to its new SHA.
- **026EP remains IN_PROGRESS / NOT ACCEPTED** until API35 parity, root Rhino/runtime tests, cleanup, final checksums and artifact inspection pass. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.334 SlotMap #26 API28 PASS / API35 original failure; attempt 10 diagnostics preregistered; Debug #3751 and Room #40 exact-SHA closure (2026-11-28)

- **Exact snapshot:** SlotMap run 46170990982 / job 141059140696 / attempt 1, Android Debug #3751 run 46170990947 / job 141059140444, Room/RuleData #40 run 46170990983 / job 141059140658 all validate Badcat SHA 00002111314850fb018cd76136093e418eed5333, fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; product minSdk=28. These results do not validate this documentation commit or any later workflow correction.
- **SlotMap #26 terminal result:** workflow FAILURE. Steps 1–15 passed, step 16 API35 original/patched parity failed, step 17 root Rhino/runtime unit tests skipped, step 18 cleanup passed, step 19 finalizer failed closed, step 20 evidence upload passed. Artifact 15274550464, 2,622,168 bytes, ZIP SHA-256 3e834ad0ffccc0e4d555bd89c6c7d2ee37f78282791b4b470f12d58243e6d63c; downloaded and independently inspected. Source patch SHA-256 11853a34f30a3eb1862134148c27827738a5d5734c42c4dca04b16d39f9caf8d; rebuilt patched HtmlUnit jar SHA-256 d2869beda5be2106bf8298f7c82663b76aefa72d9db41604511b9a38909885ad.
- **API28 exact evidence:** original pinned jar ran all three tests: standardRhinoScopeExecutesOnDevice passed; contendedPromotionHasSingleWinnerAndPublishesWinner failed with ART VerifyError; compareExchangePreservesWitnessAndMismatch then failed with NoClassDefFoundError after the class verification failure. Original API28 logcat explicitly records hidden method access to java/lang/invoke/VarHandle and MethodHandles$Lookup.findVarHandle; workflow's strict explicit-VarHandle classifier wrote ORIGINAL_JAR_API28_RUNTIME_FAILURE=REPRODUCED_VARHANDLE. Patched jar ran the same three named tests on API28 with exactly 3 tests / 0 failures / 0 errors / 0 skipped; api28-patched-gradle.log says BUILD SUCCESSFUL and api28-patched-junit.xml independently confirms the exact names. patched-threaded-access.javap shows monitorenter/monitorexit; no VarHandle/MethodHandle/AtomicReferenceFieldUpdater; slotMap is private volatile. Exact device fingerprint: Android 9 / API28 x86_64 emulator. Note the API28 patched logcat was cumulative and still contains the preceding original invocation's verifier text; its JUnit/Gradle report is the patched-pass authority. Attempt 10 will isolate logcat between each invocation.
- **API35 failure and evidence gap:** original jar instrumentation started 3 tests; two SlotMap tests failed with NoClassDefFoundError: org.htmlunit.corejs.javascript.SlotMapOwner$ThreadedAccess; the standard Rhino test was not among the failures. api35-original-gradle.log records the failure, but the current script uses set -e on Gradle and exits before copying JUnit/UTP/HTML reports or collecting device logcat. Therefore the underlying API35 cause is UNCLASSIFIED; do not infer that it is VarHandle, class-loader, product, or upstream failure. API35 patched jar was not run. Root app Rhino/runtime tests were skipped. API35 device fingerprint: Android 15 / API35 x86_64 emulator.
- **Attempt 10 preregistration — 026EP-API35-FAILURE-DIAGNOSTICS-ATTEMPT-10:** starting docs baseline 3a0a21219084cd0feb5d05cb3b55196ad55a0c89; allowed tracked scope is only .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml plus this overview/audit/CI ledger result writeback. Keep all source assertions, product minSdk28, exact Legado pin, production source, dependencies, Gradle product configuration, UI and upstream submodule unchanged. For API35 original and patched invocations independently clear logcat, preserve Gradle exit status/log, adb logcat -d -v threadtime, connected JUnit/UTP and HTML reports even after nonzero Gradle exit; always execute the patched API35 variant after collecting original evidence, even if original failed. Record separate JUnit totals and exact test names; require 3/3, zero failures/errors/skips for both variants. Fail the API35 step closed after both diagnostic captures if either variant is not 3/3. Also isolate API28 original/patched logcats with adb logcat -c before each invocation. Finalizer must summarize PASS/FAIL/SKIPPED explicitly and hash whatever evidence exists; it must not label absent root tests as passed. If API35 still fails, use captured VerifyError/causal chain to preregister the next bounded fix; do not change the patch based on an unclassified error.
- **Room/RuleData #40:** run 46170990983 / job 141059140658: SUCCESS, all configured steps including API35 instrumentation, cleanup, checksums and upload passed. Artifact 15273852351, 11,365 bytes, ZIP SHA-256 4627d58126a1bcd51a5cd643cb56721ced0b1c220fc2bdd9caea901cf4aeaaca; independently parsed JUnit exactly 3 tests / 0 failures / 0 errors / 0 skipped, covering SQL/Kotlin/DAO defaults, BookChapter composite identity/unique-index REPLACE and RuleData 10,000-variable persistence/recreation/replacement/deletion. Narrow contract pass only; not broad persistence/data-owner/migration acceptance.
- **Android Debug #3751:** run 46170990947 / job 141059140444: SUCCESS, 53/53 steps, exact same SHA. Unit report artifact 15273920788 (123,460 bytes; SHA-256 d7b761426ba92816d0e9dc0f520f4b4e82c0ad377c1ec0da9d75aaa2752c8302): 43 suites / 359 tests / 0 failures / 0 errors / 0 skipped. API28 artifact 15273926275 (30,669 bytes; SHA-256 869fdeceb889bdbd42efd0f0ac3b9ec393f68d5f9c9fed2fa4c8399f32091733): 5/5; API35 artifact 15273179237 (41,125 bytes; SHA-256 50342fb780a303f06d4c0cfe808872d493f2b763e8b0a69357d35306564f0b83): 5/5. Both instrumented suites cover authentic pinned RuleAnalyzer presence/callability in target APK, CookieManager domain/path/expiry behavior, and real WebView provider overloads for String/Number/null/undefined. Debug APK artifact 15273793434 (13,430,635 bytes; ZIP SHA-256 832918a7306f3502d1e11acc1ecf0bca543855bfafe41f3630fad536a07416e0); extracted APK 32,008,409 bytes, SHA-256 9284f035dbe2719559daf2208bdaf279ff1dcf04bf59d9bb9bd0be23667f4e1c. DEX evidence only checks authentic RuleAnalyzer class definition; not Release/R8 acceptance.
- **External source probes on #3751:** Nyasama search yielded usable results for 3/5 names. Public source collections fetched 267 + 714 + 48 + 22 entries; 14 sources sampled, 8 returned HTTP 200 and 6 failed (403/timeout/444); some HTTP 200 responses had no matching or parseable book rows. Bixiange standalone Python HTTP/HTML smoke passed GBK POST search (斗罗大陆) → detail → 114-page AJAX TOC → chapter (2,884 chars), artifact 15273034847 (716 bytes; SHA-256 ee2099248e27a1064544eb38b8a88e7b49a8d06adff77965548662d5867bfde4). Pinshuzhai standalone Python HTTP/HTML smoke passed search (斗破苍穹) → detail → 1,650-chapter TOC → chapter (3,116 chars), artifact 15274385336 (963 bytes; SHA-256 7334e458e7747784078d44e380d8d61c71d123c6c807e22884c3e1bb039796dc). None invokes Badcat Android or its Legado Rhino/AnalyzeRule/AnalyzeUrl pipeline; these are not Runtime E2E.
- **Gate:** API28 SlotMap patched probe is locally proven 3/3; API35 parity and root tests remain unproven. 026EP IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.335 Task 026EP attempt 10 result — API28 patched pass; API35 original private lookup failure identified; attempt 11 preregistered (2026-11-29)

- Exact Badcat SHA fa9417fc7759300b24ab165115e3cedc9ece647e, fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a, product minSdk28. Workflow-only commit fa9417f implemented the attempt-10 diagnostics: API28 and API35 logcat isolation; API35 original/patched exit, Gradle, logcat, JUnit/UTP and HTML evidence captured separately even after failure; patched API35 is always executed.
- SlotMap #27 run 46174427292 / job 141069807601: FAILURE at step16 API35 original/patched parity; steps1–15 pass, root unit step17 skipped, cleanup/finalizer/upload pass. Artifact 15275640613, 2,915,989 bytes, ZIP SHA-256 67bddd2219a686aae40acfabdf07b128ced36ac17d8ed1616a1d07e83e8c8a2c; 133 internal checksum entries independently pass. Source patch SHA 11853a34f30a3eb1862134148c27827738a5d5734c42c4dca04b16d39f9caf8d; patched jar SHA 47e7ab6c63025b570df6295bff60c1ecc3ced1ca6346e3c9c4561e5f9374d2aa.
- API28 original failure explicitly reproduces VarHandle incompatibility; API28 patched exact three tests pass 3/3. API35 original has 3 tests / 2 failures / 0 errors / 0 skipped: standard Rhino scope passes; the two SlotMap tests fail because MethodHandles$Lookup.findVarHandle throws IllegalAccessException while initializing SlotMapOwner$ThreadedAccess; the following NoClassDefFoundError is secondary. API35 patched runs the same three cases and passes 3/3. Both variants' reports/logcats are preserved; missing-evidence.txt=NONE; pinned Legado cleanup is clean.
- Root Badcat unit tests did not run because the current parity gate rejects the observed original API35 failure, even though the patched API35 probe passes. Do not infer root tests passed.
- Room/RuleData #41 run 46174427279 / job 141069807663: SUCCESS, 20/20 job steps including post-job; API35 JUnit 3/3, 0 failures/errors/skips for SQL/Kotlin/DAO defaults, BookChapter composite/unique identity REPLACE and RuleData 10,000-variable file persistence/recreation/replacement/deletion. Artifact 15275506523, ZIP SHA-256 840bc320bdb98c9230da540d6ec8610977f342e1186a57172eda48103d18a250. Narrow upstream persistence contracts only.
- Android Debug #3752 run 46174427226 / job 141069807592: SUCCESS, 53/53 steps. Unit tests 43 suites / 359 tests / 0 failures/errors/skips; API28 and API35 instrumentation each 5/5 for RuleAnalyzer target-APK presence/callability, CookieManager domain/path/expiry and real WebView provider overloads. Debug APK artifact 15275073848, extracted APK SHA-256 7d3f384c438e7cbb0fecedb5b71f1650f7c543b043518ceb1dffcaa08798f89b. Bixiange and Pinshuzhai external Python HTTP/HTML search→detail→TOC→chapter smoke both pass; they are not Badcat/Legado Runtime E2E. Detailed artifact hashes and mappings are in CI-3600-3799-AUDIT.md #3752.
- **Attempt 11 preregistration:** classify the exact API35 original IllegalAccessException from MethodHandles$Lookup.findVarHandle as an expected baseline failure only when the exact three cases are present, standard Rhino scope passes, and exactly the two SlotMap tests fail for that cause. Require patched API35 3/3, then run and require the root Badcat Rhino/runtime unit tests. Preserve all API28/source/D8/bytecode/cleanup/checksum gates. Only the dedicated workflow and audit/overview/ledger may change; no production/upstream/dependency/minSdk/UI changes.
- 026EP remains IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.336 Task 026EP attempt 11 result — API28/API35 patched probes pass; root suite command used wrong test profile; attempt 12 preregistered (2026-11-29)

- Exact snapshot: Badcat c42d54c5c541779ef70a1a7ec13a6408d026ff50; fixed Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a; product minSdk=28. Only the dedicated workflow was changed in this snapshot.
- SlotMap #28: run 46183858040 / job 141099261826, attempt 1, FAILURE. Steps 1–16 passed, including exact fork concurrency tests, synchronized/volatile patch rebuild, original/patched D8 at product minSdk28, API28 original VarHandle reproduction + patched 3/3, and API35 exact original private-lookup classification + patched 3/3. Root app test step 17 failed; cleanup step 18 passed; finalizer step 19 failed closed because root-unit-tests-result.txt was missing; evidence upload step 20 passed. Artifact 15278777815, 3,054,829 bytes, ZIP SHA-256 2dfbfedb6522fb4196b6fc79b925d24e562c1c0b61b1ccd2b85023152f015a4a; independently verified all 134 internal SHA256SUMS entries, zero missing/mismatches. Patch SHA-256 11853a34f30a3eb1862134148c27827738a5d5734c42c4dca04b16d39f9caf8d; rebuilt patched jar SHA-256 64c97457eced6cd7d03dad89d87f81d4e4fd9ef4f806e4e8151230189c4083e7.
- API28: original unmodified pinned jar reproduced VarHandle failure; patched jar JUnit confirms exactly the three named cases standardRhinoScopeExecutesOnDevice, compareExchangePreservesWitnessAndMismatch, contendedPromotionHasSingleWinnerAndPublishesWinner: 3 tests / 0 failures / 0 errors / 0 skipped. Both original and patched D8 classification passed at product minSdk28.
- API35: original exact three-case report: 3 tests / 2 failures / 0 errors / 0 skipped; standard Rhino scope passed and exactly the two SlotMap cases failed with the preregistered IllegalAccessException from MethodHandles$Lookup.findVarHandle / SlotMapOwner$ThreadedAccess.getSlotMapHandle; classifier wrote EXPECTED_PRIVATE_LOOKUP_FAILURE. Patched exact same three tests passed 3/3, no failures/errors/skips. API35 gate passed.
- Root-suite failure cause: attempt-11 step 17 invoked gradle --no-daemon :app:testDebugUnitTest without -PbadcatThirdCategoryTestProfile=true. This accidentally ran the all-category app suite (361 tests) instead of the third-category filtered suite; two Fourth-category AdMark tests failed: BadcatAdMarkCatalogTest.rejectedImportAndReplaceAllLeavePreviouslyPersistedCatalogUntouched and BadcatPurificationModelsTest.adMarkCodecNeverImportsServerProvidedInjectionScript. The root test log confirms these exact failures. The required profile is defined in app/build.gradle.kts and excludes BadcatPurificationModelsTest, BadcatAdMarkCatalogTest, and BadcatWebViewPurificationAdapterTest. On the same exact SHA, Android Debug #3753 independently ran .github/scripts/run-third-category-unit-tests.sh with the profile enabled and passed 43 suites / 359 tests / 0 failures / 0 errors / 0 skipped (artifact 15278753695). Thus the attempt-11 root step is a workflow command-scope error, not evidence of a Rhino/Runtime test regression. Nevertheless the SlotMap workflow did not obtain its required root-suite pass, so attempt 11 remains NOT ACCEPTED.
- Independent Room/RuleData #42: run 46183858038 / job 141099261913, exact same Badcat SHA and Legado pin: SUCCESS, all 16 configured steps plus post-job steps successful. Artifact 15279341703, 11,373 bytes, ZIP SHA-256 d133ece4489d6d5738f34da21c1e38f05b4dd1a042c7c2f0cd03ce9d5a4ca875; JUnit exactly 3 tests / 0 failures / 0 errors / 0 skipped: SQL/Kotlin/DAO defaults, BookChapter composite identity + unique-index REPLACE, RuleData 10,000-variable file persistence/recreation/replacement/deletion. API35 emulator; CI-only instrumentation minSdk override does not alter product minSdk28. Narrow contracts only, not broad persistence/data-owner/migration acceptance.
- Independent Android Debug #3753: run 46183857974 / job 141099261848, same exact SHA: SUCCESS 53/53. Unit artifact 15278753695 independently parses 43 suites / 359 tests / 0 failures/errors/skips. API28 artifact 15279167251 and API35 artifact 15279475512 each contain exactly 5/5 RuleAnalyzer/CookieManager/WebView instrumentation assertions. Debug APK artifact 15278474441; extracted APK SHA-256 2d8599b08e478acf8366332e62c798cfdcda9c807e2d166119c71e3e8f16292a. Bixiange and Pinshuzhai external Python HTTP/HTML search→detail→TOC→chapter probes passed; neither invokes Badcat/Legado Runtime E2E. Full mapping is in CI-3600-3799-AUDIT.md #3753.
- Attempt 12 preregistration — 026EP-ROOT-THIRD-CATEGORY-TEST-PROFILE-ATTEMPT-12: start HEAD c42d54c5c541779ef70a1a7ec13a6408d026ff50; only allowed tracked code file is .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml, plus corresponding audit/overview/CI ledger writeback. Replace the unfiltered root command with the same shared .github/scripts/run-third-category-unit-tests.sh used by Android Debug CI, which passes -PbadcatThirdCategoryTestProfile=true and retries only the preregistered exact Robolectric dependency HTTP 429. Capture root command exit status, retry summary, all JUnit XML and HTML reports even on failure; always write explicit root-unit-tests-result.txt as PASS/FAIL and include root test counts/failing class names in the final summary. Finalizer must distinguish FAIL from MISSING and require PASS for the attempt's acceptance. Keep all attempt-11 API28/API35 classifications, three assertions per variant, exact source tests, D8, patch bytecode guard, product minSdk28, cleanup, checksums and pinned submodule cleanliness unchanged. No product source, test source, dependency, Gradle product configuration, minSdk, UI or pinned Legado source changes.
- Gate: attempt 11 NOT ACCEPTED because the required root filtered suite did not pass and final evidence reported the missing root result. Attempt 12 is preregistered; the workflow-only correction is prepared in the working tree and static validation passed; no new CI result yet. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.389 Task 026EP SlotMap #29 exact-SHA result; attempt 12 correction prepared and collateral CI #43 / #3754 (2026-11-29)

- Fixed Badcat Legado pin remains 330e606c4d57e08adc056ff8ab7a4132c784da9a; product minSdk=28. Branch baseline 7b440dcd9fb49e7b7e82e152f44a70e71a0b3c80; branch and upstream tracking ref matched at audit.
- **SlotMap #29:** run 46186501824 / job 141107493369, exact Badcat SHA 7b440dcd9fb49e7b7e82e152f44a70e71a0b3c80, attempt 1, FAILURE. Source patch tests, package rebuild, D8 at minSdk28, API28 and API35 runtime gates passed; API28 patched JUnit 3/0/0/0, API35 original matched EXPECTED_PRIVATE_LOOKUP_FAILURE and patched JUnit 3/0/0/0. Root step still used the old unfiltered gradle :app:testDebugUnitTest; it failed with 78 logged failure entries, many through MavenArtifactFetcher.java:129 / IOException from HttpURLConnection, plus a fourth-category AdMark codec assertion. Root result/JUnit report was not captured; finalizer correctly failed closed because root-unit-tests-result.txt was missing. Cleanup reported pinned Legado clean. Artifact 15279873979, 2,962,862 bytes, ZIP SHA-256 5f9efb0c104744e186980858827ba0fb908d0c0b321535fd5066f48ad0793055; all 134 internal checksum entries independently matched. This is the old workflow snapshot on the documentation SHA, not validation of the prepared attempt-12 correction.
- **Room/RuleData #43:** run 46186501985 / job 141107493079, same exact SHA, SUCCESS; all 16 configured steps plus post-job steps succeeded. API35 JUnit exactly 3 tests / 0 failures / 0 errors / 0 skipped: SQL/Kotlin/DAO default divergence; BookChapter composite identity + unique-index REPLACE; RuleData large-variable file threshold, object recreation, replacement and deletion. Artifact 15280395305, 11,370 bytes, ZIP SHA-256 f1e4bc6a7271d810d96feffeb0edcbfe080509a4712e2d25c16b1b5678888f9b. Narrow persistence contract evidence only.
- **Android Debug #3754:** run 46186501823 / job 141107492721, same exact SHA, SUCCESS, all 53 steps success. Third-category shared app test profile passed 335 app tests / 0 failures / 0 errors / 0 skipped (40 app suites); aggregate JUnit artifact contains 43 suites / 359 tests / 0/0/0, including three module-level suites. API28 and API35 RuleAnalyzer/CookieManager/WebView instrumentation each passed 5/5. Debug APK artifact 15279829184, extracted APK SHA-256 02fda369a5fd682412d06f882b0fe7cd6e804409081404efb93aca0d3e4193fd. Bixiange and Pinshuzhai external Python HTTP/HTML search→detail→TOC→chapter probes passed; neither invokes Badcat Android or Legado Runtime. Detailed artifact IDs/digests are in CI-3600-3799-AUDIT.md #3754.
- **Attempt 12 — 026EP-ROOT-THIRD-CATEGORY-TEST-PROFILE-ATTEMPT-12:** only .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml plus this audit/overview/CI-ledger writeback are in scope. Prepared workflow now invokes .github/scripts/run-third-category-unit-tests.sh (third-category Gradle profile and exact-429-only retry classifier), captures root log, retry summary, JUnit XML and HTML report, emits exact PASS/FAIL counts, and makes finalizer reject non-PASS or missing evidence. Additional guards require the transient HtmlUnit dependency override and root JUnit/HTML evidence. Static validation passed: YAML parse, all workflow run blocks bash -n, embedded Python compile, retry-classifier self-test, synthetic root PASS/FAIL, and synthetic finalizer PASS/FAIL fail-closed checks. The correction remains uncommitted/unpushed at this checkpoint; no CI result exists for the corrected workflow yet.
- **Gate:** attempt 11 FAILURE / NOT ACCEPTED; attempt 12 IN_PROGRESS / NOT ACCEPTED pending exact-SHA CI. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.

### 4.27.390 Task 026EP attempt 12 terminal result — SlotMap #30 and same-SHA collateral CI #44 / #3755 (2026-11-29)

- **Exact snapshot:** branch integration/legado-upstream-runtime; Badcat SHA 21b536c9d6c5b79aea8562f18111a0f8701b848e; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; product minSdk remains 28. Branch HEAD and upstream tracking HEAD matched; worktree clean; pinned submodule at exact SHA and clean. This is the attempt-12 workflow correction commit plus audit bookkeeping.
- **SlotMap #30 terminal PASS:** run 46188371536 / job 141113303460, attempt 1, workflow HtmlUnit SlotMap API 28 compatibility source PoC, all 24 job/post-job steps SUCCESS. Source patch SHA-256 11853a34f30a3eb1862134148c27827738a5d5734c42c4dca04b16d39f9caf8d; pinned Rhino fork 76460c0312bfd351df6f2bb11168102cdb54170a, HtmlUnit packaging revision 3eb5071cdca4a357119d1063a53d5f2d47984ed2; patched jar SHA-256 7446bae516a5239227cbbb4f8e23841afb54714ba273dfd0f9900c3df45331f8. Exact fork SlotMap concurrency tests and patched package rebuild passed. Original and patched D8 both passed against product minSdk28.
- **API28 device gate:** original unmodified pinned jar produced the registered VarHandle runtime failure (3 tests, standard Rhino scope passes, the two SlotMap tests fail); patched jar passed the same three named assertions standardRhinoScopeExecutesOnDevice, compareExchangePreservesWitnessAndMismatch, contendedPromotionHasSingleWinnerAndPublishesWinner: 3 tests / 0 failures / 0 errors / 0 skipped.
- **API35 device gate:** original JUnit exactly 3 tests / 2 failures / 0 errors / 0 skipped; standard Rhino scope passed, and exactly the two SlotMap assertions failed with the preregistered IllegalAccessException from MethodHandles$Lookup.findVarHandle / SlotMapOwner$ThreadedAccess.getSlotMapHandle; classifier returned EXPECTED_PRIVATE_LOOKUP_FAILURE. Patched variant passed the same three tests 3/0/0/0. Strict API35 gate PASS; no unrelated failure accepted.
- **Root third-category tests and finalizer:** corrected workflow invoked .github/scripts/run-third-category-unit-tests.sh with badcatThirdCategoryTestProfile; retry diagnostics artifact 15280936741, ZIP SHA-256 2700030e757745e1081ff8dbeb3341041cec5896cfd320222803cd0bab220596, shows attempt 1 / exit 0 (retry only for exact nativeruntime-dist-compat-1.0.16.jar + HTTP 429). Root JUnit has 40 app suites / 335 tests / 0 failures / 0 errors / 0 skipped; HTML report present; root-unit-tests-result.txt=PASS. Finalizer records ACCEPTANCE_FAILURES=NONE, REQUIRED_EVIDENCE_MISSING=NONE; all 271 listed internal SlotMap evidence checksums matched, zero mismatches/missing entries. SlotMap artifact 15281385378, 3,195,045 bytes, ZIP SHA-256 f3faed14ed94c415b0830398bd044e19bc611c6e6ae41321b8d4025c8e02dccb. Cleanup confirms LEGADO_WORKTREE_AFTER_POC=CLEAN; transient source/dependency/probe overrides removed.
- **Room/RuleData #44:** run 46188371547 / job 141113303429, same exact Badcat SHA, SUCCESS, 20/20 steps including post-job. Artifact 15280778267, 11,372 bytes, ZIP SHA-256 3b963cc7c9f845737a1cf651e85e93b5ff0c2ae7ff6f916b7011e6e411b6136c; all 14 internal checksum entries independently matched. API35 JUnit exactly 3/0/0/0 for SQL/Kotlin/DAO defaults, RuleData large-variable file threshold/object recreation/deletion, and BookChapter composite identity/unique-index REPLACE. This test harness has a CI-only minSdk26 init-script override (product_build_files_modified=false); product minSdk remains 28. Pinned Legado worktree clean after probe. Narrow persistence contract evidence only.
- **Android Debug #3755:** run 46188371551 / job 141113303421, same exact Badcat SHA, SUCCESS, 53/53 steps. Third-category app profile 335/0/0/0 across 40 suites; aggregate JUnit 43 suites / 359 tests / 0/0/0. API28 and API35 RuleAnalyzer/CookieManager/WebView instrumentation each 5/5. Debug APK artifact 15280682267, extracted APK SHA-256 30298febb7dd4e5881e52205430202119036dfd7fd1f2be35a03c5cd85bb86a9; DEX artifact 15281166054 confirms authentic RuleAnalyzer class definition only. Bixiange and Pinshuzhai external Python HTTP/HTML search→detail→TOC→chapter probes passed; neither invokes Badcat Android/Legado Runtime. Full artifact IDs/digests and test mapping are in CI-3600-3799-AUDIT.md #3755.
- **Attempt 12 disposition:** 026EP-ROOT-THIRD-CATEGORY-TEST-PROFILE-ATTEMPT-12 is now COMPLETED / ACCEPTED for this narrow CI compatibility PoC: source concurrency tests, package rebuild, D8, API28/API35 original-vs-patched classification, patched 3/3 on both APIs, third-category root tests, cleanup and checksums all passed. This closes the SlotMap API28/API35 workflow defect; it does not prove general HtmlUnit/Rhino/Legado compatibility.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. No Stage-1 implementation was started by this bounded PoC.

### 4.27.391 Task 026EQ preregistration — RSS/TTS BaseSource model and product-boundary ownership (2026-11-29)

- Start HEAD cde87cbcf296861b2629c6d395cfdbbc3cd22098; branch integration/legado-upstream-runtime; pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Continue the incomplete 026EA method ownership review with one bounded 107-declaration batch: RssSource.kt (57), HttpTTS.kt (17), RssArticle.kt (20), RssReadRecord.kt (13). The source scanner's provisional pure-core classification is not an ownership decision.
- Trace RssSource/HttpTTS as BaseSource implementors through NativeBaseSource, App.initRhino, source/java/sourceApi identity and RSS/login-specific bridges; separate their product-owned fields, persistence, DAO/converters and UI callers from the shared source-visible BaseSource contract. Reconcile RssArticle/RssReadRecord data, variableMap/RuleBigDataHelp and serialization ownership.
- Required outputs: exact four-file hashes; 107-row declaration owner ledger; exact direct caller/receiver matrix; Rhino binding/identity map; RSS persistence/serialization owner map; product-only exclusion list; unresolved dynamic/reflection/source-script reachability; :legado-core/App boundary recommendation.
- Allowed tracked changes: architecture audit and this overview only; temporary report under /tmp/task026eq-rss-tts-boundary/. No source/test/Gradle/module/dependency/workflow/Room/schema/database/data/UI changes, no build/test/CI/network/device/live-source, no migration or Stage-1/Task 027.
- Acceptance is static source/caller ownership only; no method-name lexical counts may be presented as overload-resolved callers or runtime execution. Any unresolved dynamic reachability remains explicit. See audit §24.391.

### 4.27.392 Task 026EQ result — RSS/TTS model ownership boundary (2026-11-29)

- Exact pinned Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a; actual review HEAD c705362876304870a6e6caaf6d1176d49ea4fa39. Four target files and hashes: RssSource.kt c8d841ab07af775d875b11ae3a33e1b6c49d871b3986503e4a190a9551d32ff6; HttpTTS.kt 551088889430b14700f41c1e4a7f5812052a8edea7433fc25e49e4a2422726e0; RssArticle.kt 95332cb280c780878afeb97dbc21fc646f2ff1cff3cded5787361c3302eb1baf; RssReadRecord.kt 88dc79f3d565b5609caa286bf338a7da40619b2f3e2a4cd7fd0670134a9015b4.
- 107/107 declarations reconciled: 57 RssSource, 17 HttpTTS, 20 RssArticle, 13 RssReadRecord. 343 exact-token caller references across 63 pinned production Kotlin files. The 362 method-call text candidates are not overload/receiver-resolved.
- RssSource and HttpTTS are App-owned Room entities implementing BaseSource and registered to NativeBaseSource.factory. Preserve their exact FQCN/live object identity; BaseSource/JsExtensions is the shared core API candidate, but its typed HostPort and dependency closure remains a blocker. RssSource getTag/getKey carry JavascriptInterface annotations; HttpTTS versions do not, so concrete Rhino member parity is not proven.
- RssArticle/RssReadRecord/BaseRssArticle/RssStar and RSS DAOs/storage/UI remain App-owned. BaseRssArticle uses RuleDataInterface and RuleBigDataHelp's separate RSS big-variable file namespace keyed by origin/link; do not merge it into Book/BookChapter variable storage. RssSource enabledCookieJar Kotlin true vs SQL default 0 and HttpTTS current-time constructor defaults vs SQL 0 remain untested.
- Evidence: /tmp/task026eq-rss-tts-boundary/. 67 source files verified; SOURCE-SHA256SUMS 8c96c44b9026fef150c14bdd88db74c3ac9461dc79cbaaae9c2da88603a6004c; INPUT-SHA256SUMS 5a0dafba6a2bd5fb179b7dd45c0542b33e45568ebd78b507b80fd54a82a593eb; OUTPUT-SHA256SUMS 96a872306049d300c9d0520fdbdb886b6bf3bc0a1480802168fca6437a27f6d2; RESULT.md 6686dabf2e2bb0be12f74169948aa5e1d0b88cfb0484f96b3aeebf89a06cfe3e.
- Task 026EQ accepted for static ownership only. Dynamic script reachability, class-specific Rhino member execution, persistence defaults and Stage-0 remain open. Phase A OPEN; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. See audit §24.392.


### 4.27.393 Task 026ER preregistration — EventBus ownership boundary (2026-11-29)

- Registered from exact Badcat HEAD `3487942bcbeb435f09d6b32f432ca43da7cbbb10`, branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: read-only declaration/producer/subscriber/JS/lifecycle audit of pinned `EventBus.kt` and `EventBusExtensions.kt`; classify reusable source-runtime event contracts versus App/UI product delivery.
- Allowed tracked files: Stage-0 architecture audit and this overview only. No source, tests, Gradle/modules, workflow, database/schema, UI, build/test/CI, migration or Stage-1 changes.
- Acceptance requires exact source hashes, event/payload catalog, line-backed producer/subscriber map, thread/order/identity/unregister semantics, dynamic reachability caveats, deterministic hashes and docs-only diff.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Details in audit §24.393.


### 4.27.394 Task 026ER result — EventBus ownership boundary (2026-11-29)

- Exact audited Badcat HEAD `51b74f3ac0d4d10458aba42db7ae4d4d7c5a35d8`, branch `integration/legado-upstream-runtime`; pinned Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- 49/49 EventBus constants cataloged; production 203 EventBus-tagged posts / 60 typed observer sites; 77 source files hash-pinned and verified. EventBus helpers and LiveEventBus 1.8.14 bytecode semantics audited.
- Source-runtime-facing events: three Boolean JS refresh callbacks and `SAVE_CONTENT` carrying live `Pair<Book, BookChapter>` after content save. Remaining 45 constants are App/product event coordination.
- Decision: do not move EventBusExtensions/LiveEventBus wholesale into `:legado-core`; use typed HostEvents callbacks for the three refresh operations and successful chapter-save notification. No runtime/device/build/test/CI claim.
- Task 026ER accepted for static ownership only. Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED. Details in audit §24.394 and `/tmp/task026er-eventbus-boundary/`.


### 4.27.395 Task 026ES preregistration — string/encoding utility ownership slice (2026-11-29)

- Registered from Badcat HEAD `1d80841869e19adc3264dd17715f2bd658edad2d`, branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: read-only exact semantic/caller review of 70 remaining 026EA candidates across `StringExtensions.kt` (29), `StringUtils.kt` (22), `ChineseUtils.kt` (7), `EncoderUtils.kt` (6), `EncodingDetect.kt` (6).
- Allowed tracked files: Stage-0 architecture audit and this overview only; temporary evidence `/tmp/task026es-string-encoding-boundary/`. No source/test/module/Gradle/dependency/workflow/DB/schema/UI/build/test/CI/device/live-source changes.
- Acceptance: all 70 declarations source/body-hash reconciled, exact receiver/caller evidence separated from lexical hits, pure core vs HostPort vs App-only ownership, deterministic hashes and docs-only diff.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.396 Task 026ES result — string/encoding utility ownership (2026-11-29)

- 70/70 026EA candidates reconciled across StringExtensions (29), StringUtils (22), ChineseUtils (7), EncoderUtils (6), EncodingDetect (6); five source hashes match prior 026EA exactly.
- Caller/receiver matrix: 298 overload-filtered rows, 117 caller files; 124 source files hash-verified. Overloads were separated by argument expressions; unresolved receiver types are explicitly retained.
- 20 direct pure-core candidates plus additional overload/config/dependency-bound candidates; do not move any file wholesale. Keep Android/locale/clock/DNS/quick-transfer state and file I/O in App/Host adapters.
- Task 026ES accepted for static ownership only; no build/test/CI/runtime parity claim. Details in audit §24.396 and `/tmp/task026es-string-encoding-boundary/`.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.397 Task 026ET preregistration — AppPattern regex ownership/caller boundary (2026-11-29)

- Registered from exact Badcat HEAD `407edff319bca49f516f7d624feac8e20b3a8ecd`, branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`. `AppPattern.kt` SHA-256: `ddf4dd291c8f6f092783673a8f7ed81af6e8eb6fc02271c42220baa00a5b1ae8`.
- Scope: read-only audit of exactly 23 026EA declarations (AppPattern object + 22 regex/pattern properties), all 146 initial import/reference lines, exact regex engine/flags and source-runtime versus App product callers. Triggered by 026ES dependency findings for `dataUriRegex`, `splitGroupRegex`, `regexCharRegex` and `fileNameRegex2`.
- Required result: declaration/body hashes, 23-row owner ledger, property-to-caller path/line matrix, regex semantics and dependency closure, unresolved dynamic-use caveats, selective extraction GO/NO-GO. No pattern changes or runtime compatibility claim.
- Allowed tracked files: architecture audit and this overview only; temporary evidence `/tmp/task026et-app-pattern-boundary/`. No source/test/Gradle/module/dependency/workflow/DB/schema/UI/build/test/CI/device/live-source changes.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


- **Scope amendment:** 026EA has 23 open candidate rows for AppPattern, but the pinned source declares 29 properties. 026ET now inventories all 30 declarations (object + 29 properties), retaining 23 as the exact 026EA candidate subset and adding seven supporting dependency-closure rows: `imgRegex`, `domainRegex`, `fileNameRegex`, `fileNameRegex2`, `bookFileRegex`, `jsFileRegex`, `archiveFileRegex`. This closes the 026ES `fileNameRegex2` dependency without miscounting it as an 026EA candidate. No other scope change.


### 4.27.398 Task 026ET result — AppPattern regex ownership (2026-11-29)

- 30 declarations audited (29 properties + object): 23/23 open 026EA declarations reconciled by exact body hashes; seven additional properties included only for dependency closure. AppPattern source SHA matches 026EA exactly.
- 115 actual property-reference rows across 51 files; 60 imports; 13 adjacent hard-coded marker-handling sites; 1,567 app/src Kotlin/Java source files SHA-256 verified.
- Selective source-runtime pattern extraction is GO; moving AppPattern wholesale is NO-GO. Preserve Pattern/Regex types, flags, capture groups, greediness, anchors and Unicode behavior. App-only reader/TTS/editor/file-name/import/debug patterns stay in App.
- 026ES dependency correction: dataUriRegex, splitGroupRegex, regexCharRegex are the three real pure-core pattern dependencies; fileNameRegex2 is filesystem naming and not part of those pure-core helpers.
- Task 026ET accepted for static ownership only; no tests/build/CI/runtime parity claim. Evidence: /tmp/task026et-app-pattern-boundary/, audit §24.398.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.399 Task 026EU preregistration — Gson JSON adapter/extension ownership (2026-11-29)

- Registered from Badcat HEAD `b37f71de2c151ac6613a50745aa048ecc28368c2`, branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`. GsonExtensions.kt SHA-256: `f1150a4f0d11f911dc3c32394144e954a6ca609cd6ab668c458bca3113a31379`.
- Scope: read-only audit of 22 026EA declarations (20 pure-core candidates + GSON/GSONStrict typed-host properties), all direct Gson/extension calls and 601 initial text matches. Gson dependency pinned at 2.14.0.
- Required result: exact declaration/body hashes, caller/import matrix, Gson builder/adapter graph, JSON/null/number/LocalDate/stream/strictness behavior, source-runtime versus App ownership, selective extraction decision. No JSON behavior changes or runtime compatibility claim.
- Allowed tracked files: architecture audit and this overview only; temporary evidence `/tmp/task026eu-gson-boundary/`. No source/test/Gradle/module/dependency/workflow/DB/schema/UI/build/test/CI/device/live-source changes.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.400 Task 026EU result — Gson JSON adapter/extension ownership (2026-11-29)

- 22/22 declarations reconciled to 026EA (20 candidates + GSON/GSONStrict HostPort); GsonExtensions.kt SHA matches 026EA exactly; Gson pinned at 2.14.0 in app module only.
- 655 actual symbol-reference rows across 172 files; 284 import rows; 1,499 app/src Kotlin/Java source files SHA-256 verified. 601 initial text matches reconciled with broader import/extension-aware scan.
- INITIAL_GSON carries String/Int/Map/LocalDate coercion adapters and builder options; GSON adds six App rule adapters; GSONStrict adds Strictness.STRICT. GSON/GSONStrict are not portable core objects.
- Source runtime uses GSON and GSONStrict; strict-first/lenient fallback in AnalyzeUrl and AnalyzeRule must be preserved. String JSON helpers have 161 object and 65 array callsites; InputStream overloads have no internal caller. Four output-stream callers all use ownership wrappers.
- Selective generic codec extraction is GO only with explicit Gson 2.14.0 dependency and exact behavior preservation; whole-file/GSON registry movement is NO-GO. Static audit only; no build/test/CI/runtime parity claim.
- Evidence: /tmp/task026eu-gson-boundary/, audit §24.400. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.401 Task 026EV preregistration — HtmlFormatter content/image boundary (2026-11-29)

- Registered from Badcat HEAD `13cdbd2691c713dc3a49ca64cf93db1ef0d1b626`, branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`. HtmlFormatter.kt SHA-256: `760ff7a6cad39aae273fb80f846c7eaf1d18a2abd6664c6a421d0bed071c366a`.
- Scope: read-only audit of 17 026EA declarations, exact HTML/text regex pipeline, all format/formatIntro/formatKeepImg callers, JS-visible htmlFormat and AnalyzeUrl/NetworkUtils URL resolution boundary.
- Required result: exact body hashes, caller matrix, regex semantics/capture groups, transformation order, relative-image URL dependency chain, test coverage, pure-core vs App HostPort decision. No behavior changes or runtime compatibility claim.
- Allowed tracked files: architecture audit and this overview only; temporary evidence `/tmp/task026ev-html-formatter-boundary/`. No source/test/Gradle/module/dependency/workflow/DB/schema/UI/build/test/CI/device/live-source changes.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.402 Task 026EV result — HtmlFormatter content/image boundary (2026-11-29)

- 17/17 declarations/body hashes reconciled; HtmlFormatter.kt source SHA matches 026EA exactly. Caller matrix: 23 direct rows across 9 files (13 production, 10 tests); 1,499 app/src Kotlin/Java source files SHA-256 verified.
- Pure text formatting/regex pipeline is a selective core candidate. formatKeepImg also depends on AnalyzeUrl.paramPattern, NetworkUtils.getAbsoluteURL and JS-visible htmlFormat; keep that URL-resolution adapter in App/HostPort.
- Preserve regex order/capture groups and case behavior: notImgHtmlRegex is case-sensitive while formatImagePattern is CASE_INSENSITIVE; uppercase IMG tags are removed before image matching. wrapHtmlRegex is case-sensitive. No behavior fixes made.
- Existing HtmlFormatterTest covers legacy formatting, intro, escaped line breaks and JS relative-image URL; tests were inspected, not run. No production duplicate formatter literals found.
- Task 026EV accepted for static ownership only; no build/test/CI/runtime parity claim. Evidence: /tmp/task026ev-html-formatter-boundary/, audit §24.402. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.403 Task 026EW preregistration — InfoMap Explore-context identity and persistence boundary (2026-11-29)

- Registered from Badcat HEAD `cc499ff94fc6e4b19b7726e44a795bceb6e8359e`, branch `integration/legado-upstream-runtime`; fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: read-only audit of `InfoMap.kt`, every declaration and production/test caller, mutable Map/object-identity contract, source URL keying, lazy/persistent state, CacheManager interaction, ExploreAdapter object LRU, invalidation/eviction and thread/lifecycle semantics. Reconcile the 026EA candidates and keep persistent cache, generic memory LRU and Explore object LRU as distinct layers.
- Trigger: 026EA classified InfoMap as mutable Explore context plus host persistence; prior source-lifecycle audits identified a possible same-URL delete/recreate stale-object path but did not close the full InfoMap method/caller contract.
- Allowed tracked files: architecture audit, this overview and `docs/required/03-LEGADO-RUNTIME.md` registration only; temporary evidence `/tmp/task026ew-infomap-boundary/`.
- Exclusions: no source/test/Gradle/module/dependency/workflow/DB/schema/data/UI changes, no behavior fix or migration, no build/test/CI/device/live-source execution. Reuse 026EA/026DZ evidence; no broad duplicate scan.
- Acceptance: exact declaration/body hashes; path/line caller and identity matrix; full Map contract; three-layer state and lifecycle map; keying/invalidation/eviction/thread behavior; method-level Runtime vs HostPort decision; explicit untested races; deterministic manifests and docs-only diff.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.404 Task 026EW result — InfoMap Explore-context identity and persistence boundary (2026-11-29)

- 16/16 026EA InfoMap candidate/body rows reconcile to the pinned source SHA; four supporting Map-view properties are separately inventoried (20 source declarations total).
- `InfoMap` is a mutable live Map keyed by exact source URL. ExploreAdapter, BookSourceExtensions and WebBook share one `LruCache<String,InfoMap>(99)` object; AnalyzeUrl receives that same object as `MutableMap` and binds it into JS. BookSourceExtensions and WebBook directly import the UI-owned ExploreAdapter registry, a Runtime boundary blocker.
- `save()` only marks dirty/TTL; `saveNow()` persists JSON via CacheManager. Only direct production saveNow caller is ExploreAdapter.onPause, which saves current dirty LRU entries. Dirty eviction has no observed persistence hook. Source deletion removes persistent/generic-memory `infoMap_` entries but does not evict the object LRU; same-URL recreation has a static stale-object/repopulation risk.
- Backup recognizes the `infoMap_` prefix, but existing tests do not verify InfoMap object identity or save/load behavior. No dedicated InfoMap test; external dynamic source scripts remain unenumerated.
- Ownership: keep CacheManager/Room, generic memory LRU, Explore UI LRU and Fragment lifecycle App-owned. A Runtime-facing mutable context/provider is possible only with exact shared-object identity and JS/API preservation. Moving InfoMap wholesale unchanged is NO-GO. No code/test/build/CI/runtime changes or executions.
- Evidence: `/tmp/task026ew-infomap-boundary/`, audit §24.404. Task 026EW accepted for static ownership only. Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.405 Task 026EX preregistration — ACache storage/TTL/eviction caller boundary (2026-11-29)

- Registered from Badcat HEAD 92f6adf07eed245be0789e077af7b888f12430f6, branch integration/legado-upstream-runtime; fixed Legado pin 330e606c4d57e08adc056ff8ab7a4132c784da9a. ACache.kt SHA-256 ade3f92ec5f18bbbdd8f0baecdde5f1b934b46c8fd28c520b5ccd98bc8015ddc, 783 lines; 23 candidate rows in 026EA.
- Goal: read-only closure of all 23 ACache declarations and supporting source, including directory/process instance identity, overloads, key/file encoding, TTL/expiry, LRU capacity/count, eviction, remove/clear, locking/concurrency and error behavior.
- Caller domains to separate: CacheManager generic file/byte store, SharedJsScope jsLib cache, BookSourceExtensions Explore result cache, AppCacheManager font cache and any product-only callers. Compare current Badcat cache adapters only along concrete overlapping paths.
- Allowed tracked files: architecture audit, this overview and category-3 checklist; temporary evidence /tmp/task026ex-acache-boundary/. No source/tests/build/CI/device/live-source changes or runtime claim.
- Acceptance: 23/23 exact body hashes; full caller/instance/namespace matrix; overload and lifecycle contracts; host ownership and typed-port decision; deterministic manifests/checksums; docs-only diff and checklist reread.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.406 Task 026EX result — ACache storage/TTL/eviction caller boundary (2026-11-29)

- 23/23 026EA ACache candidate/body hashes reconciled to pinned source SHA ade3f92ec5f18bbbdd8f0baecdde5f1b934b46c8fd28c520b5ccd98bc8015ddc (783 lines). The source/caller scan found 74 ACache-token lines across 24 files: four source/runtime cache paths, two helper/backup paths and 17 product UI files; no ACache test caller or current Badcat direct ACache reference.
- ACache is App/filesystem-owned: default cacheDir/ACache, filesDir/ACache when cacheDir=false, plus named explore/rssSortUrl/shareJs directories. Process instance key is directory + PID; first size/count limits win. Keys map to decimal Java String.hashCode filenames (collision risk). TTL is an embedded timestamp/seconds header and expires lazily on read; default size is 50,000,000 decimal bytes and count is Int.MAX_VALUE.
- Static risks found in LRU accounting: asynchronous startup scan, Int size accumulation, overwrite count/size over-accounting, remove not updating counters/map, clear not resetting count, missing-file entries, and a size eviction loop that may not progress. No race/hang was executed or reproduced.
- Caller domains are distinct: CacheManager Room + memory + ACache ByteArray/file; SharedJsScope shareJs downloaded JS; BookSourceExtensions explore results; RssSourceExtensions sort results; product UI URI/import/TTS handoffs; DirectLinkUpload/Restore filesDir rule config. AppCacheManager font LRU is not a direct ACache caller. Host source KV/AtomicFile/chapter caches are not equivalent.
- Whole-file ACache migration is NO-GO. Runtime-facing cache behavior needs typed caller/domain-specific App ports and differential tests. CacheManagerTtlContractTest is structural only; no dedicated ACache tests. Static audit only; no tests/build/CI/device/live-source execution.
- Evidence: /tmp/task026ex-acache-boundary/, audit §24.406. Task 026EX accepted for static ownership only. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.407 Task 026EY preregistration — NetworkUtils URL/domain/network ownership boundary (2026-11-29)

- Registered from Badcat HEAD 455edae40717c6f34acbda0e1f53464ec0fb4c88, branch integration/legado-upstream-runtime; fixed Legado pin 330e606c4d57e08adc056ff8ab7a4132c784da9a. NetworkUtils.kt SHA-256 4309414b51161896e589132e025476d0e79d174844a1cf4cf132867dfe132442, 300 lines; 17 026EA candidate/body rows.
- Scope: read-only closure of all 17 declarations, including query/form encoding, URL resolution, base/domain/subdomain, IPv4/IPv6, connectivity and local-interface enumeration; all callers and exact overloads; current Badcat URL/HTTP/cookie gateway comparison.
- Distinguish source-runtime rule/AnalyzeUrl/HtmlFormatter/BookList/BookInfo/BookContent/CookieStore/HttpHelper from App-only WebDAV/LAN backup/MCP/WebService/UI/export/shelf/reader sync. Domain extraction and cookie identity are especially sensitive.
- Required evidence: 17/17 body hashes; declaration/caller matrices; URL encoding/resolution contracts; domain/IP/fallback behavior; Android platform boundary; host safety/cookie differences; pure-core vs typed App HostPort decision; deterministic manifests/checksums.
- Allowed tracked files: architecture audit, runtime overview and category-3 checklist only; temporary evidence /tmp/task026ey-networkutils-boundary/. No source/test/build/CI/device/network/live-source execution or behavior fixes.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.408 Task 026EY result — NetworkUtils URL/domain/network helper ownership (2026-11-29)

- 17/17 026EA candidate/body hashes match pinned NetworkUtils.kt SHA-256 4309414b51161896e589132e025476d0e79d174844a1cf4cf132867dfe132442 (300 lines). Supporting StringExtensions.isAbsUrl/isDataUrl and AppPattern.dataUriRegex were inspected.
- Caller scan: 144 NetworkUtils token lines across 43 upstream files; 103 qualified call expressions across 40 caller files after excluding one source-text assertion. Main hits: getAbsoluteURL 33, getBaseUrl 27, isAvailable 16, getSubDomain 13, getLocalIPAddress 6, getSubDomainOrNull 3, encodedForm 2, getDomain 1, isIPv4Address 1, encodedQuery 1. Nineteen calls are in tests; direct upstream test coverage mainly covers getBaseUrl and AnalyzeUrl request-domain selection.
- getAbsoluteURL is java.net.URL based and preserves HTTP(S)/data, empties javascript, logs/falls back on parse error; supporting predicates are StringExtensions/AppPattern. getBaseUrl strips @js and returns HTTP(S) authority. getSubDomain/OrNull use PublicSuffixDatabase eTLD+1 and IP literals, with distinct invalid-input fallback. AnalyzeUrl uses these for request domain/login-header same-site gating; CookieStore/CookieManager use eTLD+1 for cookie state.
- encodedQuery and encodedForm have distinct safe-character allowlists and valid percent-escape checks; host LegadoUrlParameterEncoder mirrors these with local tests, not differential proof. isAvailable is Android ConnectivityManager transport detection; getLocalIPAddress enumerates non-loopback IPv4; IP validators use Hutool.
- Host equivalents are split: URI/safety resolvers, parameter encoder, request factory/transport, duplicated login-domain helper and persistent domain cookie jar. Host URL resolvers intentionally enforce credential-free HTTP(S) and are not identical to upstream java.net.URL behavior. Whole NetworkUtils move is NO-GO; selective pure encoding/URL/domain pieces need exact contracts and typed App ports; Android network/interface/WebView-cookie features stay App-owned.
- Evidence: /tmp/task026ey-networkutils-boundary/, audit §24.408. Static audit only; no tests/build/CI/device/network/live-source execution. Task accepted for static ownership only. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.409 Task 026EZ preregistration — JsURL returned-object ABI and query-map contract (2026-11-29)

- Registered from Badcat HEAD 600756fbd1a8250030e9b933af256b4321cb0507; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Pinned JsURL.kt SHA a26bf92eea32a4c8c336efdd345abf7899d59bbdb2e0e4ded082abebb21527ad; 44 lines; five 026EA candidate rows. JsExtensions SHA b587bd35e58898a0197abedb352a2acbe8c1a3c5c24573d77d2b7a98b6d7be6c. Host bridge/test hashes recorded in audit §24.409.
- Scope: read-only reconciliation of JsURL class + searchParams/host/origin/pathname, both java.toURL overloads, all source/test callers, Java URL constructor behavior, query decoding/map semantics, host RhinoLegadoUrl getters/property dispatch/aliases and compiled ABI unknowns.
- Existing host test covers a relative URL, host/origin/pathname, two decoded values and absolute URL with null base; it does not establish repeated keys, raw key decoding, empty query, malformed percent escapes, fragments, unusual protocols/ports or compiled class/R8 parity.
- Distinguish JsURL metadata from NetworkUtils URL resolution and HTTP security policy. No WHATWG URLSearchParams assumption. Host returns a different class and uses LinkedHashMap; no behavior changes or source migration in this task.
- Allowed tracked files: architecture audit, runtime overview and category-3 checklist only; evidence /tmp/task026ez-jsurl-boundary/. No source/test/Gradle/dependency/module/workflow/DB/schema/UI/build/test/CI/device/network/live-source changes.
- Acceptance: 5/5 exact candidate hashes; source caller/overload matrix; URL/query semantic table; host differences and ownership; deterministic checksums; docs-only diff. Static audit only, no compiled/Rhino/R8/runtime parity claim.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.

### 4.27.410 Task 026EZ result — JsURL returned-object ABI and query-map contract (2026-11-29)

- 5/5 026EA JsURL candidate/body hashes reconcile to pinned source SHA-256 a26bf92eea32a4c8c336efdd345abf7899d59bbdb2e0e4ded082abebb21527ad. JsExtensions declares one- and two-argument toURL overloads; docs expose the nullable baseUrl form. No direct upstream JsURL unit test or direct source caller beyond the bridge declarations was found; external dynamic source scripts remain unknown.
- Pinned JsURL uses java.net.URL(url) when base is null/empty, otherwise URL(URL(base), url); no trim, scheme allowlist, catch or fallback. It exposes host, origin (port only when >0), pathname and nullable searchParams. Query map uses raw keys, URLDecoder UTF-8 values, split-on-&/first-=, ignores no-equals segments, last duplicate wins, and is a HashMap; malformed percent escapes propagate.
- Host RhinoLegadoUrl follows the same broad parse/query logic but is a different returned class, uses LinkedHashMap (observable iteration-order delta), and adds getPath/getProtocol/getQuery aliases. Existing host Rhino tests cover common property access, decoded values, relative/absolute URLs and aliases; not run in this task.
- Upstream JsURL is @Keep and upstream release minifies. Host wrapper has no @Keep; host app has no minify/proguard config and consumer rules are empty. Compiled upstream/host descriptor and Release/R8 parity remain unverified. Do not equate this metadata object with WHATWG URLSearchParams or NetworkUtils URL resolution.
- Ownership: deterministic metadata parsing is Runtime-facing; Rhino exposure remains App bridge-owned. Whole-class parity/reuse is NO-GO as currently implemented; no behavior change or migration.
- Evidence: /tmp/task026ez-jsurl-boundary/, audit §24.410. 32-row evidence matrix, 16-file source manifest, contract/delta tables and checksums all verified. Static audit only; no tests/build/CI/device/runtime execution. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.

### 4.27.411 Task 026FA preregistration — RegexExtensions replacement execution and JS context (2026-11-29)

- Registered from Badcat HEAD 537b81fc53311142f00de30cf1a0a226e61bd0ce; branch integration/legado-upstream-runtime; fixed Legado SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a. Pinned RegexExtensions.kt SHA-256 9042b6456244cdff49b6ef3997633183dc132b0dfe93262571c83ed4597d493d (96 lines), six 026EA candidates.
- Scope: read-only exact contract/caller audit of literal and @js replacement, Matcher append behavior, RegexJsExtensions and caller-specific JS bindings, BookChapter/ReplaceRule/ReplaceBook/ContentProcessor path, timeout/cancellation/crash/restart behavior, host evaluator and test differences.
- Earlier audits establish a BookChapter display-title/content replacement path and distinguish RegexJsExtensions from general source-rule Java bridges; current exact callers and host parity remain to be closed.
- Preserve distinction from Kotlin stdlib Regex.replace, AnalyzeRule replaceRegex and ReplacePreview UI. Literal matcher replacement escaping differs from JS return quoting. Timeout has coroutine/toast/crash/restart side effects; do not claim child work cancellation from continuation cancellation alone.
- Allowed tracked files: architecture audit, this overview and category-3 checklist only; evidence /tmp/task026fa-regex-replacement-boundary/. No source/test/build/CI/device/live-source changes.
- Acceptance: 6/6 candidate body hashes, exact receiver/caller matrix, matcher/JS context/timeout contract, host delta and ownership, deterministic checksums, docs-only diff. Static audit only.
- Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.

### 4.27.412 Task 026FA result — RegexExtensions replacement execution and JS context (2026-11-29)

- 6/6 026EA RegexExtensions candidate/body hashes match the pinned source SHA-256 9042b6456244cdff49b6ef3997633183dc132b0dfe93262571c83ed4597d493d. Four direct imported-extension production callers: BookChapter title, ContentProcessor content, ReplaceRuleController.testRule, and SourceImportReplacement. Two reading callers pass live BookChapter/ReplaceBook; controller/import pass null context. ReplacePreview is a separate UI matcher.
- Upstream uses Matcher.appendReplacement for both branches. Literal branch preserves Java replacement syntax; @js executes per match with result/chapter/book/java and one RegexJsExtensions helper per replacement invocation. quoteReplacementJs doubles backslashes only and does not escape dollar signs.
- RegexJsExtensions is a separate replacement-only Java object, not the normal source-rule Java bridge. It has six own methods and inherits 30 JsEncodeUtils declarations/overloads. Host exposes 10 helper methods, missing t2s/s2t plus 24 inherited crypto declarations/overloads; host helper state uses ConcurrentHashMap.
- Timeout is not just a regex deadline: upstream Coroutine.async uses MainScope, then timeout cancels the suspend continuation, shows toast, writes crash info, waits up to 3s for child completion and may restart. It does not explicitly cancel the child job. BookChapter/ContentProcessor disable timed-out rules with different output/error side effects.
- Host reader integration uses immutable non-null context snapshots, DeadlineCharSequence, structured Rhino timeout (1–10000ms) and Matcher.quoteReplacement (escapes $ and backslash). It lacks upstream nullable-context behavior and toast/crash/restart effects; no host testRule/source-import call path found. Whole-file migration is NO-GO.
- Evidence /tmp/task026fa-regex-replacement-boundary/: 6/6 candidate hashes, 20 caller/context rows, 48 API/evaluator declarations, 29-file source manifest, contract/delta matrices and checksums. No test/build/CI/device/runtime execution; static audit only.
- Task accepted for static ownership review. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.413 Task 026FB preregistration — JsEncodeUtils inherited replacement-helper ABI and ownership audit (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-JSENCODEUTILS-REPLACEMENT-ABI-OWNERSHIP-AUDIT-026FB
- **Status:** registered; read-only audit not yet started.
- **Start HEAD:** c321a8f2d04156d5f3d5547701567a4ed765c93f; branch `integration/legado-upstream-runtime`; pinned Legado submodule `330e606c4d57e08adc056ff8ab7a4132c784da9a` (verified from the Git tree entry `upstream/legado`).
- **Trigger/dependency:** Task 026FA §4.27.412 found that upstream `RegexJsExtensions` inherits 30 `JsEncodeUtils` declarations/overloads, while the host replacement helper exposes only a 10-method subset and lacks 24 inherited declarations/overloads. This task closes that exact dependency boundary; it does not re-audit RegexExtensions matching/timeout semantics.
- **Goal:** read-only exact audit of the pinned `JsEncodeUtils` declarations and implementations reachable from replacement JS; reconcile signatures, overloads, annotations/keep behavior, argument coercion, return types, encoding/crypto algorithms, errors/null/empty behavior, mutable state and thread/lifecycle requirements with all host implementations, bridges, callers and tests.
- **Target evidence:** pinned source `upstream/legado/app/src/main/java/io/legado/app/help/JsEncodeUtils.kt` (confirm exact path before audit); upstream `RegexJsExtensions` inheritance; host `LegadoRegexJsReplacementExtensions`, Rhino evaluator and any shared encode/crypto helpers; all direct/indirect production and test callers. Include supporting dependencies only where required to close exact method semantics.
- **Allowed tracked files:** this registration/result overview and the dedicated evidence note `docs/audits/task026fb-jsencodeutils-replacement-abi-ownership.md`. Read-only source/test/Gradle inspection only. No production or test source edits.
- **Acceptance:** exact pinned source SHA and per-declaration/body hashes; complete signature/overload/annotation matrix; caller/receiver and dynamic-dispatch matrix; host implementation/semantic delta matrix; crypto/encoding provider and platform dependency ownership; test coverage mapped to assertions; exact Runtime-facing vs typed HostPort vs App-owned decision; explicit unknown/dynamic-script caveats; deterministic input/output checksums and docs-only diff.
- **Risks to examine:** overload dispatch and JavaScript coercion; byte/string charset and Base64/hex conventions; digest/HMAC algorithm/provider availability; null/empty and malformed input behavior; exception propagation; @Keep/R8 ABI; shared helper state and concurrent invocation; accidentally treating a similarly named normal source-rule bridge as the replacement-only helper.
- **Verification plan:** hash pinned source and host files; inspect all exact declarations/callers/tests; produce static contract tables and checksums; re-read the updated overview and task evidence note. No executable behavior claim without differential runtime tests.
- **Explicit exclusions:** no helper implementation/migration, no behavior fixes, no test changes or test execution, no Gradle/dependency/module/workflow/DB/schema/UI changes, no build/CI/device/live-source execution, no Stage-1 GO or full-compatibility claim.
- **Next action:** perform the registered read-only audit using GitHub source snapshots and the exact pinned submodule SHA; retain all gates unchanged (Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED).


### 4.27.414 Task 026FB result — JsEncodeUtils inherited replacement-helper ABI and ownership (2026-11-29)

- Revalidated branch HEAD `ba463927cb29f3a40b716804eca607a35b08df3c` and pinned submodule gitlink `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Pinned `JsEncodeUtils.kt` SHA-256 `4213330217d095a55e2a509775e9479780946836bb446b5514e1d9541eff4b0a` (518 lines); `RegexJsExtensions.kt` SHA-256 `efd8e5025e58b749ac8bf21fb9a31faaaa90d7946c94ccec79fbf8c23d9d8cd6` (48 lines), with `@Keep` and direct `JsEncodeUtils` inheritance.
- Exact inventory: 30 inherited declarations including four `createSymmetricCrypto` overloads; 20 `@JavascriptInterface`, 18 deprecated. Per-declaration header/body SHA-256 matrix and source manifest are in `docs/audits/task026fb-jsencodeutils-replacement-abi-ownership.md`.
- The replacement evaluator injects `LegadoRegexJsExtensions`, which exposes only six inherited crypto methods (MD5, digest, HMAC) plus log/logType/get/put; 24 inherited methods are absent (four symmetric factories, asymmetric/sign factories, ten AES, four DES, four 3DES). It also lacks t2s/s2t from the separate 026FA own-method audit.
- The separate source-script `RhinoSafeSourceJavaExtensions` contains all 30 method names/overload shapes, but is a broad source-scoped bridge with HTTP/Cookie/file/source state and is not the replacement binding. Host source crypto wrappers add 2 MiB input/output bounds; digest/HMAC policy and Base64/provider paths differ. The source bridge is not a safe drop-in replacement.
- Tests for normal source scripts cover crypto factories and legacy helpers; replacement tests cover only MD5 among inherited crypto helpers. No differential upstream-vs-replacement test, API 28 crypto test, or R8 ABI test was found/run. Static audit only; no tests/build/CI/device/network execution.
- Task 026FB accepted for static ABI/ownership review only; replacement crypto parity remains NOT MET. Gate unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.415 Task 026FC preregistration — full replacement RegexJsExtensions ABI implementation (2026-11-29)

- **Task ID:** `R3-S0-T026-PHASE-A-REGEXJS-REPLACEMENT-ABI-IMPLEMENTATION-DIFFERENTIAL-TEST-026FC`
- **Status:** registered; implementation not started.
- **Start HEAD:** `d582675c5ae35928fe05114e8360c85f61f07004`; branch `integration/legado-upstream-runtime`; fixed Legado gitlink `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** 026FA/026FB found the replacement-only helper missing upstream `t2s/s2t` plus 24/30 inherited `JsEncodeUtils` methods; the normal source-script bridge is too broad to inject.
- **Scope:** add exact pinned `JsEncodeUtils.kt` and `MD5Utils.kt` source contracts (the latter only if still absent); make `LegadoRegexJsExtensions` implement all 30 inherited declarations and six own `RegexJsExtensions` methods; add `@Keep`; implement t2s/s2t through the audited host converter; preserve replacement-only log/state and source isolation. Add replacement-evaluator ABI, crypto, legacy quirk, overload, return-object and API28/API35 tests.
- **Allowed paths:** the two upstream helper source paths, replacement evaluator, its existing test, one new replacement compatibility test, this overview and dedicated audit note. No source bridge, crypto wrapper, Gradle/dependency/module/workflow/minSdk/UI/DB/schema changes.
- **Known host policy delta:** existing host AsymmetricCrypto/Sign impose 2 MiB limits absent upstream. Preserve and test these limits explicitly; do not claim oversized-input parity or full Legado compatibility. Host log sink and conversion dependencies must also be disclosed if they differ.
- **Acceptance:** exact source-copy hashes; 30/30 method/overload/annotation ABI and six own methods reachable from replacement Rhino; ordinary-size crypto/legacy behavior tests on API28/35; session state isolation; full app unit CI on exact final SHA and artifact inspection. Task acceptance is limited to replacement ABI plus tested host policy, not global compatibility.
- **Exclusions:** no broad source bridge injection, regex matcher/timeout changes, caller migration, source/network/live-source, UI/DB/schema, workflow/dependency/minSdk changes, Stage-1 GO or Task 027 unblock. Full preregistration: `docs/audits/task026fc-regexjs-replacement-abi-implementation.md`.


### 4.27.416 Task 026FC implementation checkpoint — replacement helper API source added; verification pending (2026-11-29)

- Task 026FC implementation has started from exact registered HEAD `d48acf6feaddf79abc2b93e64fd74a21c0d1b021`. Added exact pinned source copies of `JsEncodeUtils.kt` (Git blob SHA remains `c75b61650db2abdd64a09d2bd8340ef14c2947b3`) and `MD5Utils.kt` (blob SHA `261626aa8fef5295d0070c4e9b4b83028d9d7aab`).
- `LegadoRegexJsExtensions` now implements the pinned interface, adds t2s/s2t via the existing converter, keeps replacement-only log/get/put and adds `@Keep`. The broad source bridge remains excluded.
- Added replacement-specific compatibility tests covering inherited method/overload/annotation ABI, Rhino crypto/digest/HMAC/Chinese helpers, symmetric factories, legacy AES/DES/3DES behavior, RSA/sign returned objects and explicit 2 MiB host policy.
- **Verification pending:** no Gradle compile/test, API28/API35 run, CI or APK inspection is claimed yet. Known asymmetric/sign size caps and log/conversion host deltas remain disclosed. Gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


### 4.27.417 Task 026FC CI attempt 1 — production compiles; two test-fixture corrections identified (2026-11-29)

- Android Debug run `46203226239` / job `141159933658`, exact Badcat SHA `6fd7490a50f0770b56f8b728700c0a58195440e9`: production and test Kotlin compilation passed. Third-category unit suite executed 347 tests, 339 passed and 8 failed.
- Four new test failures were fixture assertions duplicated across API28/API35: Robolectric/JVM reflection exposed 60 declared interface methods (including synthetic/bridge compatibility declarations), while the pinned source ABI contains 30 declarations; filter synthetic/bridge and deduplicate descriptors. MD5-16 test vector was wrong: pinned `substring(8,24)` yields `3cd24fb0d6963f7d` for abc.
- Four other failures were existing `BadcatReadingStateRepositoryTest` cases failing in Robolectric `MavenArtifactFetcher.java:129` with HttpURLConnection IOExceptions; separate external artifact-fetch failure, not a replacement-helper assertion. New factory, RSA/sign, AES, DES and 3DES tests passed on both SDKs.
- JUnit artifact `15286299501` and diagnostics artifact `15286307463` captured. Test-fixture corrections are in scope; no production code correction indicated yet. CI rerun pending. Gates unchanged.


### 4.27.418 Task 026FC CI attempt 2 — deprecation annotation reflection mismatch isolated (2026-11-29)

- Android Debug run `46203967929`, job `141162250780`, exact SHA `9f6721df09df89f3ad833865b18a6917a52e36a0`: production/test Kotlin compilation succeeded; third-category test profile ran 347 tests, 345 passed, 2 failed.
- Both failures duplicate the assertion expecting 18 runtime-visible Java `Deprecated` annotations. The pinned Kotlin source has 18 `@Deprecated` source annotations, but Kotlin's annotation is not equivalent to runtime `java.lang.Deprecated` reflection. The 30 inherited method signatures, four factory overloads, 20 `@JavascriptInterface` annotations, six own methods and crypto/Rhino/legacy behavior tests passed.
- Test-only correction is to remove the invalid runtime deprecation-reflection count; exact upstream source blob/hash plus source annotation matrix remain the evidence for all 18 Kotlin deprecations. No production behavior change indicated. Full workflow remains in progress and no task acceptance is claimed.


### 4.27.419 Task 026FC final scoped result — replacement helper ABI and tested bounded behavior accepted (2026-11-29)

- Final exact code SHA `78de2bba90c58bfd4d647ac89be8b5c7689d64db`, branch `integration/legado-upstream-runtime`; pinned Legado gitlink verified `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Added exact pinned `JsEncodeUtils.kt` and `MD5Utils.kt` source copies (Git blobs `c75b61650db2abdd64a09d2bd8340ef14c2947b3` and `261626aa8fef5295d0070c4e9b4b83028d9d7aab`). Replacement helper implements 30 inherited methods plus six own methods, carries `@Keep`, and remains a narrow replacement-only binding. The broad source-script Java bridge was not injected.
- Android Debug run `46204479037` succeeded on the exact SHA (53/53 workflow steps). Third-category `:app:testDebugUnitTest` profile: 347/347, no failures/errors/skips; `:legado-runtime:testDebugUnitTest`: 24/24. Replacement-specific suite: 12/12 across API28/API35. Connected instrumentation: API28 5/5, API35 5/5; WebView provider probes succeeded at both levels.
- Debug APK assembled and inspected: 32,024,793 bytes, SHA-256 `53f83eb0bc10a1bc0f1ece4ab0c2c86ee4135d25b6cf9cd6bd4a65355f604d79`. DEX evidence confirms 30 unique inherited interface methods, 36 replacement helper API methods plus constructor, and authentic pinned `RuleAnalyzer` class definition. APK Analyzer instrumentation passed API28/API35.
- Exact-head supporting CI: Room/model contract run `46204479111` success; HtmlUnit SlotMap API28 PoC run `46204478987` success. Live source checks passed for Nyasama endpoint smoke, Bixiange E2E, and Pinshuzhai E2E (search/detail/TOC/content).
- Known deltas remain: asymmetric/sign 2 MiB host limits; Android Log sink vs upstream AppLog; host Chinese conversion implementation. No release/R8 minification or physical-device validation. Acceptance is limited to Task 026FC scope; no full Legado claim.
- Gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.420 Task 026FC self-review correction — missing Rhino dispatch coverage blocks acceptance (2026-11-29)

- Correction to §4.27.419: the final test-file review shows only MD5/digest/HMAC/Chinese conversion and one symmetric returned-object path execute through the actual replacement Rhino evaluator. Four factory overloads, AES/DES/3DES wrappers and RSA/sign returned-object tests currently call `LegadoRegexJsExtensions` directly from Kotlin.
- This does not satisfy the registered Rhino-level test requirement for those method families or prove Rhino overload resolution. The earlier “scoped acceptance” wording is superseded. Task 026FC is **in_progress / NOT ACCEPTED**; production implementation and exact-SHA CI results remain valid but are insufficient for task acceptance.
- Required continuation, still within the registered allowed test path: add actual replacement-session scripts for crypto wrappers, all four factory overloads including byte-array/null/random-key forms where representable, and asymmetric/sign returned-object dispatch. Preserve direct Kotlin tests as lower-level coverage. Re-run exact-SHA Android Debug workflow and inspect JUnit/APK artifacts.
- No production code change is indicated by this review. All gates remain unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full Legado compatibility NOT ESTABLISHED.


### 4.27.421 Task 026FC scope amendment — Rhino typed-null ByteArray dispatch boundary (2026-11-29)

- Exact replacement-Rhino evidence: run 46210253232 on Badcat SHA 6d911f429f96dc0ba42a316a59a4085e30b584d3 failed because java.getClass() returns null in the sandboxed script; run 46211173754 on SHA d9e0f70a1b6597e5b30bf80654201eaa003d6699 rejected Packages.app.badcat.client.runtime.LegadoRegexJsExtensions.class as an unsupported class member. Direct null overload dispatch is ambiguous; passing null through the String overload fails at the pinned key.encodeToByteArray() call.
- Amended Task 026FC boundary: all four representable factory signatures remain required through actual replacement Rhino; untyped null/null remains explicitly tested as ambiguous; the nullable ByteArray random-key path remains covered by the direct Kotlin test with explicit null as ByteArray?, and is not represented as Rhino-covered. AES/DES/3DES wrappers and RSA/Sign returned-object dispatch remain required through Rhino. No production API or crypto behavior is waived.
- Current exact HEAD at amendment: d9e0f70a1b6597e5b30bf80654201eaa003d6699. Android Debug run 46211173754 failed only in the replacement Rhino dispatch test (353 total, 2 duplicated failures across API28/Host); Room/model run 46211173764 succeeded; HtmlUnit run 46211173782 was still in progress at this checkpoint. JUnit report artifact 15290355789 confirms the .class member rejection. Revised test and exact-SHA CI remain pending; Task 026FC remains NOT ACCEPTED.
- Gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.422 Task 026FC scoped acceptance — exact final code SHA 0b908512 (2026-11-29)

- Task 026FC is **SCOPED COMPLETE / ACCEPTED** for the registered replacement RegexJsExtensions ABI and bounded behavior only. Final tested code SHA `0b908512268602b78878527d994df4399fff143b`; fixed Legado gitlink `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The subsequent documentation-only task-result commit does not alter the tested code and is not represented as having the same code CI run.
- Android Debug run `46212831907` / job `141190145513`: exact code SHA; 53/53 steps success. Third-category profile 353 tests / 0 failures / 0 errors / 0 skipped (341 app + 12 module tests); aggregate report artifact `15290851954`: 44 suites / 377 tests / 0 failures / 0 errors / 0 skipped. Rhino replacement compatibility suite 18/18 pass, including the four representable factory overloads, explicit null/null ambiguity, AES/DES/3DES wrappers, RSA/Sign returned objects and digest/HMAC/Chinese helper dispatch. Typed-null ByteArray random-key overload remains direct Kotlin strong-type coverage only, not Rhino coverage.
- API28/API35 connected instrumentation artifacts `15290696177` / `15291061396`: each 5/5 pass. Debug APK artifact `15291051579`, extracted APK SHA-256 `008577f2c8cfaee05ba1626df091763b34be413d321a0d2996419ef334db280b`; DEX artifact `15290757280` confirms the authentic pinned RuleAnalyzer definition/package verification. Room/model run `46212831892` passed 3/3 API35 persistence probes (artifact `15290786427`).
- Supporting HtmlUnit SlotMap PoC run `46212831927` passed on exact same code SHA (artifact `15291215820`): the unmodified pinned jar reproduces VarHandle/private-lookup runtime failure on API28/API35; an ephemeral rebuilt patched artifact passes 3/3 on both. This is a separate compatibility PoC and does not imply the production pinned dependency was modified by Task 026FC.
- Known task-local deltas remain explicit: AsymmetricCrypto/Sign 2 MiB bounds, Android Log vs upstream AppLog, host t2s/s2t conversion implementation, and Rhino typed-null ByteArray overload representability. No Release/R8 or physical-device validation; no full Legado compatibility claim.
- Global gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 4.27.423 Task 026FD preregistration — complete compiled/Rhino scope and returned-object ABI crosswalk (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-COMPILED-RHINO-ALL-SCOPE-RETURN-OBJECT-ABI-CROSSWALK-026FD
- **Status:** registered; read-only audit not yet started.
- **Registration HEAD:** 5dafd89ec1f8222de73d2fc64443a1f76e6b82db; branch `integration/legado-upstream-runtime`; pinned Legado gitlink `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Stage-0 overview still reports incomplete JS API signatures/returned objects/dynamic dispatch. Earlier all-scope inventory established the four source bindings (java/cookie/source/cache), replacement scope and several returned-object families, but did not provide one complete per-scope compiled descriptor + actual Rhino-reflected public-member crosswalk against pinned upstream. The master architecture audit §15.4/§16 explicitly leaves this as a bounded static/compiled audit item. Task 026FC closes only replacement RegexJsExtensions ABI and does not close the ordinary source/login/RSS/WebView/returned-object surfaces.
- **Goal:** read-only inventory of every concrete object installed into each Badcat Rhino scope and every public member reachable through its compiled wrapper, including inherited members and returned-object classes; compare each scope separately with the exact pinned upstream provider. Keep source declarations, JVM/DEX descriptors, Rhino-reflected visibility and dynamic script invocation as separate evidence layers.
- **Scope:** ordinary BaseSource/AnalyzeRule/source-login contexts; `java`, `source`, `sourceApi`, `cookie`, `cache`; RSS/TTS-specific contexts; `@js:` replacement helper; WebView/page bridge objects; file/HTTP/URL/Jsoup/element/crypto return objects; nested/derived wrappers reachable from those objects. Reuse prior 026EA candidate hashes and completed 026EQ–026FC audits; do not repeat completed source/body audits except to reconcile exact signatures and object ownership.
- **Required outputs:** (1) exact source SHA, current host code SHA and pinned gitlink; (2) scope-construction/callsite/object-identity matrix with path+line; (3) upstream provider class and host implementation for every scope; (4) complete declared/inherited JVM descriptors and DEX class/member inventory where existing exact-SHA artifacts permit; (5) actual Rhino-reflected member inventory per object using existing exact-SHA evidence, clearly marking unavailable observations; (6) recursive returned-object class graph and method surface; (7) per-scope source-vs-host descriptor/member delta, overload/default/annotation/Keep facts; (8) dynamic/reflection/source-script reachability caveats; (9) Runtime core vs typed App HostPort vs App-only ownership; (10) deterministic manifests/checksums and docs-only diff verification.
- **Allowed tracked files:** this registration/result overview and the dedicated evidence note `docs/audits/task026fd-rhino-scope-return-object-abi-crosswalk.md` only. Temporary evidence under `/tmp/task026fd-rhino-scope-return-object-abi/`.
- **Exclusions:** no production/test/fixture edits; no Gradle/module/dependency/workflow changes; no build/test/CI/device/network/live-source execution; no method-surface changes, broad bridge injection, schema/data/UI changes, migration or Stage-1 authorization. Existing DEX/JUnit/workflow artifacts may be inspected but their exact SHA and coverage limits must be retained.
- **Acceptance:** all registered scopes and known return-object families are either mapped to exact evidence or explicitly marked unresolved; exact class/member descriptors are reconciled against pinned source and host; no lexical name count is misreported as overload-resolved caller or runtime execution; existing evidence hashes and provenance are preserved; only the two allowed documentation files change; registration/result and updated overview are reread and self-reviewed.
- **Stop conditions:** source/pin/hash drift; missing or mismatched artifact provenance; any claim requiring a new build/runtime execution; need for source/test edits; or any tracked diff outside allowed docs. Record the blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** perform the read-only crosswalk from exact pinned source and existing exact-SHA compiled/test artifacts; then append the result to the dedicated note and this overview, reread both, and preserve all global gates.


### 4.27.424 Task 026FD bounded result — Debug Rhino scope/member inventory (2026-11-29)

- Exact code snapshot: `0b908512268602b78878527d994df4399fff143b`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`; source inventory artifact `15290636061` from Android Debug run `46212831907` / job `141190145513` (SUCCESS). ZIP SHA-256 `c4c3c24e10320bf18d2ffb963e8e0ce51995b287a5337d800ad0b7f64fb90c0a`; extracted JSON SHA-256 `7f0a7f763b58178eae9eed177ffc459c2370b7815d9d173cb52131324fce7ed6`.
- The artifact inventories 17 host scope/return objects: 467 declared public descriptors, 950 inherited descriptors, 634 Rhino property IDs and 697 callable names (per-object totals, not deduplicated). Main `scope.java` has 154 declared public methods and 119 Rhino callable names; only 14 are annotated `@JavascriptInterface`. Generic `CatchableNativeJavaObject` reflection exposes methods beyond that annotation set; ClassShutter is class/package-level, not a per-method allowlist. This is a surface finding, not a demonstrated exploit.
- Confirmed source factory binds `java/cookie/source/cache`; no `sourceApi` alias, separate RssJsExtensions scope or WebView page-RPC object is installed there. Host `source` is RhinoSourceLoginExtensions, not upstream BaseSource; host `java.getSource()` returns Map. Nested HTTP/raw response, URL, file, element, Jsoup and crypto return objects expose further public members.
- **Task disposition: PARTIAL / NOT ACCEPTED** for the full pinned-upstream crosswalk. Existing report is Debug-only and does not establish complete upstream descriptor parity, Release/R8, WebView exposure, external dynamic source invocation or provenance parity for third-party return classes. Full detail: `docs/audits/task026fd-rhino-scope-return-object-abi-crosswalk.md`.
- No product source/test/Gradle/workflow/UI/schema change and no new CI/build/runtime execution. Global gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: register and perform the remaining pinned-provider descriptor/behavior crosswalk; do not alter wrapper exposure or unblock Stage-1 based on this inventory alone.


## 4.27.425 Task 026FE preregistration — ordinary source `java` provider ABI and caller delta (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-ORDINARY-SOURCE-JAVA-PROVIDER-ABI-CALLER-DELTA-026FE
- **Status:** registered; read-only pinned-provider crosswalk not yet started.
- **Registration HEAD:** b52afa1e69fa3255f4a74271c47034ca180b112c; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FD established the host Debug `scope.java` surface (154 declared public methods, 119 Rhino-callable names) but the existing report is not an upstream descriptor comparison. Prior 026EA and 026EQ–026FC audits cover selected helper declarations/owners, but do not provide a single exact ordinary-source invocation-provider matrix across pinned BaseSource/AnalyzeRule call contexts and the host bridge.
- **Goal:** read-only, source-backed crosswalk of the pinned ordinary source-rule `java` provider(s) and host `RhinoSafeSourceJavaExtensions`, preserving the distinction between BaseSource.evalJS, AnalyzeRule.evalJS and other callers. Resolve exact declarations, overloads, default arguments, return types, annotations/Keep, receiver identity, direct callers and method ownership; reconcile every known host Rhino-callable method against the pinned source API inventory.
- **Scope:** pinned `JsExtensions`, BaseSource and AnalyzeRule source/runtime call paths; host `RhinoSafeSourceJavaExtensions`, its direct production construction/injection and the existing Debug/Rhino inventory artifact. Reuse prior 026EA method candidate hashes and the completed 026EQ–026FD evidence; do not repeat completed per-helper body audits except to reconcile exact descriptors and caller identity. Exclude cookie/source/cache binding classes and WebView page RPC; they require separate follow-up tasks.
- **Required outputs:** (1) exact pinned source and host snapshot hashes; (2) caller-context matrix identifying actual `java` receiver for each upstream evaluator; (3) complete pinned declaration/overload/descriptor matrix with default/synthetic/annotation facts; (4) host declared/inherited/Rhino-visible matrix from artifact 15290636061; (5) one-to-one method delta table: exact match, signature/return mismatch, host-only, upstream-only, unresolved/dynamic; (6) returned-object types and their provider/source ownership; (7) HostPort/App-only/Runtime-facing classification; (8) explicit dynamic-source and Release/R8 limits; (9) deterministic manifests/checksums and docs-only diff verification.
- **Allowed tracked files:** this overview and `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md` only. Temporary evidence under `/tmp/task026fe-ordinary-source-java-abi/`.
- **Exclusions:** no production/test/fixture edits; no Gradle/module/dependency/workflow/DB/schema/UI changes; no build/test/CI/device/network/live-source execution; no wrapper exposure changes, broad upstream import, adapter migration or Stage-1 authorization.
- **Acceptance:** every pinned ordinary-source `java` declaration in the registered scope is mapped to a host implementation or explicit missing/unresolved status; all host Rhino-callable names are reconciled to pinned declarations or explicitly classified host-only; caller-specific receiver identity and returned-object types are path-backed; prior task findings are not contradicted or silently overwritten; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** pin/source hash drift; a method requiring runtime execution to resolve but no registered dynamic test scope; dependency provenance missing; source/test/build changes needed; or any tracked diff outside the allowed docs. Record the blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** fetch the exact pinned upstream providers and compare their declarations/callers to the exact host snapshot and existing compiled/Rhino inventory; record static parity and all unknowns without changing code.


### 4.27.426 Task 026FE partial result — ordinary source `java` provider mismatch (2026-11-29)

- Pinned source blobs: JsExtensions `f6808edd2a0d312e8bd13649935dea444cb82581`; JsEncodeUtils `c75b61650db2abdd64a09d2bd8340ef14c2947b3`; BaseSource `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`; AnalyzeRule `7591a026a072ac8a6fe4902add0795812fe0a0a6`; AnalyzeUrl `d898c88dfd844d73f06d9396d0b46f39939f7e6c`. Pinned union: 104 unique JS API names across 118 JsExtensions declarations plus 30 inherited JsEncodeUtils declarations.
- Upstream caller identity differs by context: BaseSource binds same BaseSource object as java/source/sourceApi; AnalyzeRule binds java=this AnalyzeRule and source=BaseSource; AnalyzeUrl binds java=this AnalyzeUrl and source=BaseSource. Host always binds RhinoSafeSourceJavaExtensions as java, RhinoSourceLoginExtensions as source, and omits sourceApi.
- Host Debug Rhino scope has 119 callable names; name-only comparison yields 87 shared, 17 pinned names absent (including WebView/browser/verification/reader/theme APIs), and 32 host-only names (23 host helpers, 7 Object members, 2 Kotlin synthetic bridges). Name overlap does not establish signature/return/behavior parity. Examples: getSource returns Map instead of BaseSource; getFile and toURL return different wrapper classes; HTTP methods return host response wrappers; batch context/cacheContent are not implemented with upstream semantics.
- **Task disposition: PARTIAL / NOT ACCEPTED**; full 87-name overload/descriptor differential remains open. Details: `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md`. No product source/test/build/CI changes or executions. Global gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: register the cookie/source/cache provider and identity crosswalk; do not change production wrappers or claim source API parity.


## 4.27.427 Task 026FF preregistration — cookie/source/cache provider identity and lifecycle crosswalk (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-COOKIE-SOURCE-CACHE-PROVIDER-IDENTITY-LIFECYCLE-CROSSWALK-026FF
- **Status:** registered; read-only pinned-provider crosswalk not yet started.
- **Registration HEAD:** 69d9d8eb3d3c931c0e765aa7bbbfd1145847782d; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FD/026FE confirmed host source-scope objects are not upstream equivalents: pinned BaseSource binds `cookie=CookieStore`, `cache=CacheManager`, and `source/sourceApi` to the live BaseSource identity, while host creates separate cookie/cache adapters and a RhinoSourceLoginExtensions facade. Exact singleton/per-source identity, method/return deltas, state namespace and cleanup lifecycle remain open.
- **Goal:** read-only, source-backed crosswalk of pinned CookieStore, CacheManager, BaseSource source/login/variable surface and host RhinoSourceCookieExtensions, RhinoSourceCacheExtensions, RhinoSourceLoginExtensions plus their concrete stores/clear paths. Preserve distinctions among cookie jar, login/session info, source variables, generic CacheManager/Room/ACache, source KV/file cache and chapter cache.
- **Scope:** pinned upstream CookieStore and CacheManager providers and BaseSource caller/binding paths; host cookie/source/cache binding construction, backing stores, sourceId namespace, lifecycle clear/invalidation and return types. Reuse 026EX ACache, 026EY NetworkUtils, 026EW InfoMap and 026FD/026FE binding evidence; do not repeat their full source-body audits. Exclude WebView/browser page bridge and generic Java helper ABI.
- **Required outputs:** (1) exact pinned provider source hashes and host source/store hashes; (2) per-context binding identity matrix for BaseSource/AnalyzeRule/AnalyzeUrl; (3) pinned public methods/overloads/return types vs host callable names/descriptors; (4) cookie domain/path/expiry/header and mutation semantics; (5) login header/info/source variable persistence and encryption/default/clear semantics; (6) CacheManager generic memory/Room/ACache vs host source KV/file cache namespace, TTL, size and mutation semantics; (7) source delete/replace/clear and active-runtime lifecycle graph; (8) explicit object identity/alias differences and stale-state risks; (9) Runtime core vs typed App HostPort vs App-owned decisions; (10) deterministic manifests/checksums and docs-only diff.
- **Allowed tracked files:** this overview and `docs/audits/task026ff-cookie-source-cache-provider-crosswalk.md` only. Temporary evidence under `/tmp/task026ff-cookie-source-cache-provider/`.
- **Exclusions:** no product/upstream source or test edits; no Gradle/module/dependency/workflow/DB/schema/UI changes; no cache/cookie behavior fixes or migration; no build/test/CI/device/network/live-source execution; no Stage-1 authorization or full compatibility claim.
- **Acceptance:** every pinned provider method and host callable surface in this scope is mapped or explicitly unresolved; singleton vs per-source identity and state owners are path-backed; no cache/cookie/login domains are conflated; cleanup/replace/remove paths and unknown dynamic calls are explicit; only the two allowed docs change; result and overview are reread and self-reviewed.
- **Stop conditions:** source/pin drift; missing caller or data-owner evidence requiring runtime proof; any need for source/test/DB changes; or tracked diff outside allowed docs. Record blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** inspect exact pinned CookieStore/CacheManager and BaseSource bindings against the current host adapters and persistence lifecycle; write back a bounded static result with explicit unknowns.



### 4.27.428 Task 026FF partial result — cookie/source/cache provider deltas (2026-11-29)

- Pinned CookieStore blob 09720d79f7009db052c080b54fc5fa2805257b64, CacheManager 9575697d8ed60c0864aa3fd52d548ba059054205, BaseSource 9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa. Host adapters/stores are recorded in docs/audits/task026ff-cookie-source-cache-provider-crosswalk.md.
- Upstream BaseSource binds global CookieStore/CacheManager and same BaseSource identity as java/source/sourceApi. Host installs separate cookie, cache and login facades; source is not BaseSource. Host cleanup is serialized per source and clears scopes, KV/file caches, login state and cookie domain across live runtimes.
- CookieStore uses Room CookieDao + session-cookie state; host uses SharedPreferences persistent domain buckets + process-memory session map. Domain name/value semantics broadly align, but WebView cleanup, overflow handling and bounds differ. CacheManager uses app-global memory LRU/Room/ACache with typed getters; host uses source-partitioned SharedPreferences KV/AtomicFile caches, String-only APIs and bounded TTL. BaseSource login/source facade has substantially more methods and different identity/return semantics than host RhinoSourceLoginExtensions.
- Task disposition: PARTIAL / NOT ACCEPTED; full DB/ACache/WebView/cookie and cache/login behavior parity is not established. No code/test/DB/schema/workflow changes or new CI/runtime execution. Global gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: register a bounded source state data-owner and deletion/replacement lifecycle crosswalk; do not alter storage providers before its owner/transaction/recovery implications are resolved.


# Task 026FG — source state data-owner and lifecycle crosswalk

## 4.27.429 Task 026FG preregistration — source state data-owner, replacement/deletion and recovery crosswalk (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-SOURCE-STATE-DATA-OWNER-REPLACEMENT-DELETION-RECOVERY-CROSSWALK-026FG
- **Status:** registered; read-only callsite/lifecycle audit not yet started.
- **Registration HEAD:** 4ceebe3982248e41816a0f3bbfa7f12178b6b2eb; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FF mapped the broad cookie/cache/login storage models but explicitly left source replacement/deletion ownership, same-domain cookie sharing, cleanup callsites, transaction/recovery behavior and stale-state risk unresolved. This task follows that recorded next action; it does not reopen 026FF provider body audits.
- **Goal:** establish a path-backed source-state lifecycle graph from source create/import/update/replace/delete/disable through active runtime invalidation, cookies, login/header/info, source variables, script KV/file cache and any chapter/source cache dependencies; identify one authoritative owner/writer per domain and the exact cleanup/rollback/restart behavior.
- **Scope:** Badcat source repository/import/update/delete/replace entrypoints and callers; runtime factory/source identity and active-scope registry; clearSourceState and all concrete store clear/remove callsites; same-domain cookie sharing and sourceId-keyed state; pinned Legado source lifecycle callers only where required to compare semantics. Reuse 026FF hashes and provider findings. Exclude implementation changes, generic upstream provider ABI, chapter-cache redesign, UI redesign and unrelated data domains.
- **Required outputs:** (1) exact starting code SHA, pinned gitlink and source/blob hashes; (2) source lifecycle entrypoint→repository→runtime/store call graph with path/line; (3) domain-by-domain owner, writer, key/namespace and reader matrix for cookie, login/header/info, source variable, KV, file cache and source-associated cache; (4) create/import/update/replace/delete/disable/clear behavior matrix; (5) active-runtime invalidation, in-flight work/cancellation, scope and adapter disposal ordering; (6) same-domain multi-source cookie sharing and cross-source cleanup blast radius; (7) transaction/atomicity, crash window, partial failure, retry/idempotency and process-restart recovery; (8) data-loss/stale-state/identity-collision risks; (9) Runtime core vs typed HostPort vs Badcat-owned decisions; (10) unresolved items requiring dynamic tests and a bounded future test plan; (11) deterministic evidence manifest/checksums and docs-only diff review.
- **Allowed tracked files:** this overview and `docs/audits/task026fg-source-state-data-owner-lifecycle-crosswalk.md` only. Temporary evidence under `/tmp/task026fg-source-state-lifecycle/`.
- **Exclusions:** no product/upstream source or test edits; no Gradle/module/dependency/workflow/DB/schema/UI changes; no cleanup behavior fixes, migrations, data deletion or cache/cookie mutation; no build/test/CI/device/network/live-source execution; no Stage-1 authorization or compatibility-complete claim.
- **Acceptance:** all relevant lifecycle entrypoints and concrete cleanup callers are mapped with exact source evidence or explicitly unresolved; every state domain has a named owner/writer and namespace; same-domain cookie blast radius and all ordering/atomicity/recovery gaps are explicit; no inferred runtime behavior is presented as tested; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** pinned/source snapshot drift; callsites cannot be proven from available source; runtime proof is required to resolve an item outside this static task; any need for source/test/schema/DB changes; or tracked diff outside the allowed docs. Record the blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** trace the host source lifecycle entrypoints and cleanup callsites against the exact code snapshot, then record the ownership/recovery graph and unresolved dynamic requirements without changing code.



### 4.27.430 Task 026FG scoped result — source state ownership and cleanup lifecycle (2026-11-29)

- **Task 026FG SCOPED COMPLETE / ACCEPTED for static ownership/lifecycle mapping only.** Exact code snapshot: 0b908512268602b78878527d994df4399fff143b; pinned Legado 330e606c4d57e08adc056ff8ab7a4132c784da9a. Full evidence and blob manifest: `docs/audits/task026fg-source-state-data-owner-lifecycle-crosswalk.md`.
- Current catalog mutations are in SourceCatalogActivity and use FileBookSourceCatalog's invalidation callback; source identity is bookSourceUrl/sourceId/BookSource.id. Catalog AtomicFile commits before multi-store cleanup. If cleanup fails, delete retry sees the source absent and replacement retry sees the replacement unchanged, so the current mutation API does not retry stale-state cleanup.
- clearSourceState serializes with Rhino evaluation/source variable operations and clears live runtime scopes/bridges/KV/file cache/physical JS cache/login and effective-domain Cookie. It does not cancel arbitrary in-flight network/service work. Physical cache deletion failures are swallowed; source lock entries are not pruned.
- Cookie state is shared by effective registrable domain: deleting one source can remove cookies shared with another source. The UI label “this source” understates this domain-wide effect. Login UI v2 state/form and duplicate login JSON are stored separately and not cleared; FileChapterContentCache is also separate and not reached by source invalidation. Badcat reading-state records remain intentionally outside runtime cleanup.
- Existing lifecycle/runtime/cookie/login tests were inspected, not executed. Missing dynamic coverage includes retry/reconciliation, cross-store partial failure, in-flight cancellation, UI v2 state deletion, chapter-cache replacement, and cross-source cookie impact. No product code/test/Gradle/CI/schema/UI change or execution.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: register a separate cleanup transaction/retry and source-state policy decision before any behavior patch; do not delete Badcat product reading state or alter shared-domain cookie behavior without an explicit owner/policy.


# Task 026FH — source-state cleanup transaction, retry and retention policy

## 4.27.431 Task 026FH preregistration — source-state cleanup contract and recovery policy (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-SOURCE-STATE-CLEANUP-TRANSACTION-RETRY-RETENTION-CONTRACT-026FH
- **Status:** registered; static design audit not yet started.
- **Registration HEAD:** 64aef7bfb568a370f21187a9a65bb6085b353c32; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FG identified a non-atomic catalog-commit/multi-store-cleanup boundary, non-retryable delete/replacement cleanup failures, domain-wide cookie blast radius, uncollected Login UI v2 state, chapter-cache staleness, un-fenced in-flight work and swallowed physical-cache deletion failures. This task defines policy/contracts only; it must not implement or mutate those behaviors.
- **Goal:** define a Runtime-3.0-compatible, crash-recoverable source-state lifecycle contract that distinguishes catalog identity changes from state deletion, makes cleanup idempotent/retryable, preserves shared and user-owned data unless policy explicitly authorizes deletion, and specifies cancellation/fencing and observability requirements.
- **Scope:** static design using Task 026FG evidence and current master data rules. Define state-domain classifications (source-owned, domain-shared, book/user-owned, derived cache); identity and namespace rules; mutation intents (disable, update same identity, replace identity, delete source, clear login, clear source cache); cleanup journal/outbox or equivalent recovery contract; idempotency/retry/partial-failure semantics; ordering and active-runtime fence; process restart reconciliation; retention/tombstone/expiry policy; UI wording/confirmation requirements for broad shared-domain effects; typed Runtime HostPort boundary and testable acceptance matrix. No new storage technology is selected absent a separately proven Runtime-3.0 owner decision.
- **Required outputs:** (1) immutable starting code/pin and Task 026FG evidence references; (2) per-domain ownership/retention policy matrix for catalog, Rhino scope, source vars/KV, source file cache, login header/info, Login UI v2 state/form, Cookie persistent/session/WebView metadata, chapter content cache, and Badcat reading-state; (3) operation × domain action matrix for disable/update/replacement/delete/clear-login/clear-cache; (4) durable cleanup intent state machine and idempotency key definition; (5) atomicity boundary, commit ordering, retry/backoff/dead-letter/manual repair and crash/restart recovery contract; (6) runtime/request cancellation, per-source fencing and disposal ordering contract; (7) shared eTLD+1 cookie ownership and safe user-consent policy; (8) sourceId URL changes and old/new identity migration policy; (9) failure observability and truthful UI/API result semantics; (10) contract-level acceptance criteria and focused future tests; (11) explicit unresolved decisions and no-go conditions.
- **Allowed tracked files:** this overview and `docs/audits/task026fh-source-state-cleanup-transaction-retry-policy.md` only. Temporary evidence under `/tmp/task026fh-source-state-policy/`.
- **Exclusions:** no production/upstream source or test edits; no Gradle/module/dependency/workflow/DB/schema/manifest/license/UI changes; no storage-provider selection, migration, cleanup journal implementation, cache/cookie/login mutation, data deletion or migration; no build/test/CI/device/network/live-source execution; no Stage-1 authorization, Task 027 unblock or full-compatibility claim.
- **Acceptance:** every relevant domain and operation has an explicit retain/clear/defer rule and named owner; shared-cookie collateral effects are fail-closed absent explicit consent; catalog mutation cannot be described as fully successful when cleanup is pending; recovery is idempotent across process death and repeated requests; runtime work cannot publish stale results after a replacement/delete fence; all proposals fit the current Runtime-3.0 typed HostPort and single-writer rules or are marked unresolved; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** evidence conflicts with Task 026FG/current source snapshot; a policy would delete Badcat user reading data or shared cookies without a product owner decision; design requires selecting a database/schema before Stage-0 architecture closure; any need for source/test/schema/UI changes; or tracked diff outside allowed docs. Record the unresolved decision and stop without implementation.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** derive the domain/operation policy matrix and durable cleanup/recovery contract from the static lifecycle evidence; do not modify code or data.



### 4.27.432 Task 026FH scoped result — cleanup transaction, retry and retention contract (2026-11-29)

- **Task 026FH SCOPED COMPLETE / ACCEPTED as logical policy/contract design only.** Full matrix and recovery state machine: `docs/audits/task026fh-source-state-cleanup-transaction-retry-policy.md`; based on Task 026FG and code snapshot `0b908512268602b78878527d994df4399fff143b`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Policy: preserve Badcat reading/user data and domain-shared Cookie by default; clear only source-owned login state and generation-owned derived caches on delete; source URL identity remains compatible while a distinct definition generation fences stale work. Disable/display-only edits do not destructively clear state. Domain-wide Cookie clearing requires a separately labelled, explicit confirmation.
- Mutations needing cleanup must atomically commit catalog change/tombstone + durable replayable cleanup intent + generation fence in one authoritative transaction/outbox. Cleanup is idempotent, generation-scoped and retryable; pending/repair outcomes are distinct from complete. Startup replays intents before source runtime admission; stale async results cannot publish after a fence.
- This is not a database/schema or implementation selection. No Room, migration, code/test/Gradle/workflow/UI/data changes and no build/test/CI/device/live-source execution.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: preregister a bounded transaction/outbox feasibility PoC only after checking Stage-0 Runtime-3.0 authoritative owner candidates; no Room install or cleanup implementation before atomicity/recovery proof.


## 4.27.433 Task 026FI preregistration — Runtime-3.0 transaction owner candidate feasibility (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME3-TRANSACTION-OWNER-CANDIDATE-FEASIBILITY-026FI
- **Status:** registered; read-only source/architecture feasibility audit not yet started.
- **Registration HEAD:** e17a2bd58fe94daea96a19c6affe6570ee919e67; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FH defined the logical atomic mutation + durable cleanup intent + generation fence contract but deliberately selected no storage technology. Runtime-3.0 requires one authoritative owner/writer per data domain and forbids preselecting Room/schema or dual writes before Stage-0 closure. Task 026FG mapped FileBookSourceCatalog/AtomicFile and separate SharedPreferences/file/runtime stores, but did not establish an atomic owner for catalog + outbox + generation fence.
- **Goal:** statically determine whether an already-existing authoritative owner can support the Task 026FH contract without choosing a DB/schema, adding a second writer, or crossing Runtime/HostPort/Product boundaries.
- **Scope:** current Badcat source catalog/repository and callers; AtomicFile serialization/locking; SharedPreferences source-state owners; Runtime factory/lifecycle interfaces; Gradle module boundaries and architecture rules; Task 026FG/026FH evidence; Runtime-3.0 single-writer and Stage-0 constraints. Assess co-commit of catalog/tombstone + cleanup intent + generation fence, crash consistency, idempotent replay, backup/restore, writer ownership, multi-process assumptions and typed HostPort fit.
- **Required outputs:** exact source/blob hashes; candidate and owner/writer/caller matrix; atomicity/replay/crash/backup/concurrency capability matrix; distinction between a true authoritative owner and sequential multi-store coordination; Runtime/HostPort/Product boundary; evidence-backed feasibility verdict; unresolved proof requirements; minimal next step without selecting storage technology; docs-only diff/readback.
- **Allowed tracked files:** this overview and `docs/audits/task026fi-runtime3-transaction-owner-candidate-feasibility.md` only. Temporary evidence under `/tmp/task026fi-runtime3-owner-feasibility/`.
- **Exclusions:** no source/test/Gradle/module/dependency/workflow/DB/Room/schema/catalog format changes; no outbox/generation implementation; no migrations or data mutation; no build/test/CI/device/network/live-source execution; no Stage-1 authorization or full-compatibility claim. This is a static feasibility audit, **not an executed PoC**.
- **Acceptance:** every current candidate and caller is mapped; sequential independent writes are not called atomic; Runtime-3.0 single-writer and typed HostPort constraints are enforced; unresolved dynamic proof is explicit; only the two allowed docs change and both are reread.
- **Stop conditions:** source/pin drift; missing owner evidence; need for runtime/fault-injection proof outside scope; need for source/test/schema/Gradle changes; dual-writer risk; or out-of-scope diff.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** inspect the registered candidates and architecture constraints; record a static verdict and unresolved proof plan. Do not implement outbox or choose a storage provider.


### 4.27.434 Task 026FI scoped result — transaction owner candidate feasibility (2026-11-29)

- **Task 026FI SCOPED COMPLETE / ACCEPTED for static feasibility mapping only.** Audited code baseline `0b908512268602b78878527d994df4399fff143b`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`; full report: `docs/audits/task026fi-runtime3-transaction-owner-candidate-feasibility.md`.
- Current `FileBookSourceCatalog` is the sole catalog writer using one `AtomicFile` and a process-local Mutex, but import/remove commit the catalog before invoking independent cleanup. It has no durable intent, generation fence, replay ledger or cross-process protocol. Source KV, login, Cookie, file cache and chapter cache remain separate owners; RuntimeHostPort currently has no catalog/persistence/outbox transaction ports or source generation.
- No existing owner is demonstrated to meet Task 026FH's atomic catalog + cleanup intent + generation fence contract. The catalog is only a possible future anchor if a separately approved design makes it the true authoritative transaction owner; this is not current capability. SharedPreferences stores, chapter save fence and Badcat user reading-state are not substitutes.
- Runtime-3.0 master plan still prohibits preselecting Room/schema, dual writes and migrations before Stage-0 owner closure. No provider/schema/format selected. This was a static assessment, **not an executed PoC**; no source/test/Gradle/CI/build/device/data changes.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** close Stage-0's authoritative owner/writer map before registering any transaction implementation or fault-injection PoC. Any such PoC must be separately scoped and must prove crash/replay/backup/restart behavior without touching user-owned reading state or shared-domain cookies.



## 4.27.435 Task 026FJ preregistration — Runtime-3.0 Book / Chapter / Progress data-owner map (2026-11-29)

- **Task 026FJ registered** at HEAD `968647de5ae555ba251b57e574ce5b4099143def`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Dedicated note: `docs/audits/task026fj-runtime3-book-chapter-progress-data-owner-map.md`.
- **Reason:** Runtime-3.0 master plan §6.4 covers BookSource, Book, BookChapter, Progress, Chapter Cache and associated favorites/bookmarks/history. Tasks 026FG–026FI closed only source lifecycle mapping/policy/transaction-owner feasibility; a current cross-domain Book/Chapter/Progress product-vs-runtime owner matrix remains.
- **Scope:** static current Badcat and pinned upstream audit of BookSource/Book/BookChapter, progress/scroll, favorites, bookmarks, history and chapter cache, including owner, keys, readers/writers, callers, transaction, invalidation and recovery. Explicitly distinguish product-owned user data from source-owned and derived state.
- **Allowed tracked files:** this overview and `docs/audits/task026fj-runtime3-book-chapter-progress-data-owner-map.md` only. No code/test/Gradle/CI/DB/schema/provider/migration/data/UI changes; no dynamic or runtime execution. No Room/schema selection or Stage-1 authorization.
- **Acceptance:** exact current blob evidence and callers; upstream Room owner not mistaken for permission to import AppDatabase; no user-owned reading-data cleanup; all unknown transaction/recovery behavior marked; only the two docs changed and reread.
- **Gate unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** static owner/caller crosswalk and Stage-0 closure gaps only.



### 4.27.436 Task 026FJ scoped result — Book / Chapter / Progress data-owner map (2026-11-29)

- **Task 026FJ SCOPED COMPLETE / ACCEPTED for static owner/caller mapping only.** Code snapshot `0b908512268602b78878527d994df4399fff143b`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`; full evidence: `docs/audits/task026fj-runtime3-book-chapter-progress-data-owner-map.md`.
- Badcat's source-reading path has no canonical durable Book or BookChapter repository in the inspected production path: `BookDetail`/`BookCandidate`/`BookChapter` are transient contract projections. Favorites, progress/bookmarks and history are separate user-owned SharedPreferences domains; chapter content is a separate AtomicFile cache. Their identities and semantics differ materially from upstream.
- Pinned upstream uses Room Book (`bookUrl` PK; chapter index/position/time), BookChapter (`url + bookUrl` PK, unique `bookUrl + index`, FK cascade), ReadRecord (`deviceId + bookName + author` PK with elapsed-time aggregation), and Bookmark (timestamp PK with chapter index/position/text). Upstream BookHelp/CacheManager have separate content/file and generic cache responsibilities. These facts do not authorize importing AppDatabase.
- No atomic transaction spans Badcat catalog, favorites, progress/bookmarks, history and chapter cache. Chapter cache source-wide purge remains unsafe for existing digest-only files; source deletion must preserve user-owned favorites/progress/history/bookmarks by default.
- **Stage-0 remains IN PROGRESS / NOT ACCEPTED.** Remaining closure: reconcile current-head upstream DAO/helper callers, import/export and owner transitions, backup/restore and migration, crash/restart/multiprocess behavior, typed HostPort contracts, and the unified single-writer map. This task is not a PoC or storage selection.
- No source/test/Gradle/CI/build/device/data/UI/Reader changes or execution. Gates unchanged: Phase A OPEN; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.

## 4.27.437 Task 026FK preregistration — Runtime-3.0 pinned DAO/helper caller closure (2026-11-29)

- **Task ID:** `R3-S0-T026-PHASE-A-RUNTIME3-DAO-HELPER-CALLER-CLOSURE-026FK`.
- **Status:** registered / in_progress; read-only static source and caller audit.
- **Registration HEAD:** `03fd699752ae3b6239f127348be088036d36a97c`; registration note commit: `5ba8d6a2ba4fd8391e0635c489069dd012b060c8`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FJ's static cross-domain owner map leaves the current pinned DAO/helper production caller sets and owner transitions open. Runtime-3.0 requires caller, transaction, identity and lifecycle evidence rather than entity/DAO schema descriptions alone.
- **Scope:** exact pinned BookSource, Book, BookChapter, ReadRecord, Bookmark, chapter-body cache and generic CacheManager/ACache DAO/helper declarations; receiver/overload-qualified direct and transitive production/test callers; operation and transaction boundaries; import/export and source/book owner transitions; corresponding Badcat catalog, reading service, progress/favorite/bookmark/history and chapter-cache owners/callers; identity, deletion and cross-domain effects.
- **Required evidence:** pinned declaration/DAO/helper inventory; path/line caller matrix; insert/upsert/update/delete/clear/import/export/replace operation matrix; transaction/atomicity map; host owner/caller crosswalk; identity/cache-key reconciliation; user-owned vs source-owned vs shared vs derived state classification; dynamic/reflection unknowns; source and output SHA-256 manifests; explicit Stage-0 closure gaps.
- **Dependencies/reuse:** Task 026FJ §4.27.436 and its dedicated note; Tasks 026FG/026FH/026FI; prior BookSource, Book/BookChapter, CacheManager/ACache and chapter-cache audits; Runtime-3.0 architecture master plan §§5–7. Reuse matching exact-blob evidence and do not repeat completed field/schema work.
- **Allowed tracked files:** `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md` and this overview only. Temporary evidence: `/tmp/task026fk-runtime3-dao-helper-callers/`.
- **Exclusions:** no source/test/fixture, Gradle/module/dependency/workflow, DB/Room/schema/catalog format, migration/data, manifest/license/notice, UI/Reader changes; no import/export mutation; no runtime/build/test/CI/device/network/live-source execution; no storage provider choice, dual-write, schema freeze, Stage-1 or Task 027 authorization; no full compatibility claim.
- **Acceptance:** all in-scope DAO/helper production callers are mapped or explicitly classified dynamic/unknown; operations reconcile with transactions and owner boundaries; transient projections/caches are not called authoritative; user/shared state preservation is explicit; owner transitions and missing recovery proofs are documented; checksums pass; docs-only diff and readback pass.
- **Stop:** source/pin drift; missing caller evidence; runtime/fault-injection proof required; source/test/schema/provider change needed; user-data or cross-source deletion risk; overlap requiring earlier audit reopen; or out-of-scope diff.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** conduct the registered bounded static DAO/helper caller and owner-transition audit; record backup/restore, process-death/multiprocess and typed HostPort questions as gaps rather than inferring proof.

### 4.27.438 Task 026FK checkpoint — DAO/helper caller and owner-transition inventory (2026-11-29)

- **Status:** PARTIAL / IN_PROGRESS / NOT ACCEPTED; full result and evidence in `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md`.
- Audited code baseline `0b908512268602b78878527d994df4399fff143b`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Current branch changes after that code baseline are documentation-only.
- Inventory: 282 declarations across six DAOs and BookHelp/CacheManager; 535 receiver-qualified DAO caller hits across 138 upstream source/test files; 285 helper hits across 94 files; 65 Badcat owner/caller hits across 13 files. The qualified path/line matrix contains 885 rows; all 26 input files passed SHA-256 verification.
- DAO `@Transaction` annotation counts: BookSource 10, Book 14, BookChapter 0, ReadRecord 4, Bookmark 0, Cache 0. These counts do not imply primitive Room writes are non-atomic; cross-method/domain atomicity remains open.
- Backup snapshots Book + BookMemo in one transaction but reads Bookmark, BookSource, ReadRecord and runtime caches separately. Restore is multi-phase; only ReadRecord per-row merge is explicitly transaction-wrapped. No whole-backup/restore cross-domain atomic snapshot is established.
- BookHelp/CacheManager/ACache have broad product, source lifecycle, cookie/session, WebView, InfoMap and chapter-content callers; they are not one Runtime-only data owner. Badcat still separates source catalog, favorites/folder backup, progress/bookmark/history preferences and chapter-body file cache; no cross-domain transaction is demonstrated.
- **Remaining:** method-level caller closure for aliases/method references/reflection; complete import/export/replace/delete/rename effects; crash/restart/multiprocess and migration proof; typed HostPort contracts. No tests/build/CI/device/network/live-source execution or product/data changes.
- Evidence: `/tmp/task026fk-runtime3-dao-helper-callers/`; input manifest SHA-256 `b6ddce70992a2a4f92c3182ee12b649d72a84b5e0b2a316fb98342f250a1e991`; caller matrix SHA-256 `79ddd3d1ba197c771dfc1a0a6e7495471a8cba763d2e58a107a03debdff0a936`; checkpoint SHA-256 `f4237e15e7cebcaf2f269a3f1bc8f66fe124fd28274f1b3a30df22c26ce6ae48`.
- **Gate unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next: finish method-level caller/operation and owner-transition closure; do not select a provider or start Stage-1.



### 4.27.439 Task 026FK host owner-transition follow-up (2026-11-29)

- GitHub source readback extended the Badcat owner map across `FileBookSourceCatalog`, `SourceCatalogActivity`, `FavoriteBooks`, `FavoriteSyncActivity`, `BadcatReadingStateRepository` and `ReadingHistoryActivity`; exact blob SHAs and operation matrix are recorded in the Task 026FK note.
- Source import/replace and remove persist the source catalog before invoking runtime-state invalidation. If invalidation fails, the API reports Failure although the catalog change is already durable; no rollback spans the catalog and callback-owned stores. The catalog uses a process-local Mutex plus AtomicFile, not demonstrated multiprocess/cross-store atomicity.
- Source deletion's current UI callback is `RhinoSourceScriptRuntime.clearSourceState(sourceId)`. The UI explicitly preserves favorites and reading progress. Exact complete cleanup coverage of login/session, Cookie, JS key/value and file cache still requires method-level inspection.
- Favorite identity is `(sourceId, bookUrl)`; favorite/folder data is separate from progress, bookmark and history preferences. Favorite backup/restore replaces only books/folders, writes those preference keys separately, and does not round-trip the optional status field.
- Progress, bookmark and history are separate preference domains with different identities; history deletion does not delete progress/bookmarks/favorites. No cross-domain transaction or canonical durable Book/BookChapter owner is established.
- These are static GitHub source observations only. No crash/restart/multiprocess or Android runtime tests were run. Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 4.27.440 Task 026FK checkpoint — runtime source-state cleanup caller closure (2026-11-29)

- Current-branch GitHub source inspection closed the direct `SourceCatalogActivity` → `FileBookSourceCatalog` invalidation callback → `RhinoSourceScriptRuntime.clearSourceState` path. Exact source blob SHAs and cleanup sequence are recorded in `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md`.
- Confirmed cleanup spans runtime scopes/global hashes, all live runtime instances' source/Java/cache bridges, source KV/file caches, physical source cache, login header/info, and CookieStore. Per-source mutex serializes clear with evaluation; cleanup exceptions are aggregated after best-effort actions.
- **Cross-source cookie risk:** CookieStore is keyed by effective registrable domain, and clearing a source URL removes the entire domain bucket, including session cookies and WebView import metadata. Sibling source descriptors sharing that domain can lose their cookie state. This is domain-shared upstream-style ownership, not source-ID isolation; it needs an explicit owner/deletion contract.
- **Cleanup false-success risk:** physical cache deletion is wrapped in `runCatching`, and script file-cache deletion ignores individual `File.delete()` results. The callback can report success without proving every derived cache file was deleted.
- Catalog import replacement/removal persists descriptors before invalidation. Callback failure returns Failure after the catalog has changed; no rollback or durable cleanup journal exists. Cleanup across stores remains non-atomic.
- User-owned favorites/progress/bookmarks/history are not called by this cleanup path. No crash/restart/multiprocess test, runtime execution or CI was performed.
- **Status remains:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED. Next: continue exact DAO/helper operation/caller reconciliation and mark dynamic/reflection gaps; do not select a provider or start Stage-1.


### 4.27.441 Task 026FK checkpoint — pinned Book/TOC/history operation closure (2026-11-29)

- GitHub re-read the fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a` and exact DAO/entity/caller/backup/restore files; their blob SHAs and detailed operation matrix are in `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md`.
- `BookDao.replace` and `BookDao.delete` are transactional for Book/memo operations. BookChapter has a foreign key to Book.bookUrl with `ON DELETE CASCADE`, so deleting the Book row cascades chapter rows. Chapter-body files remain filesystem-owned and are not part of that DB transaction.
- Book deletion snapshots an existing local-device ReadRecord in a separate transaction, then deletes memo + Book through BookDao; snapshot and delete are not one atomic operation. Online whole-book cache files are not directly deleted by `Book.delete`; they are eligible for the separate invalid-cache sweep. Local deletion explicitly clears the book cache.
- The shared `replaceBookAfterSourceChange` helper snapshots first, then wraps Book replacement/insertion plus chapter insertion in one DB transaction. MainViewModel TOC refresh similarly wraps Book + TOC replacement. Several reader/manga/audio/book-info/local/export refresh paths instead have caller-side chapter delete/insert outside a common transaction; the DAO's own Book replacement transaction does not cover those later operations. Cache-folder moves happen outside DB transactions.
- Bookmark identity is a time primary key and the entity has no source/book URL. Metadata rename updates all rows matching bookName + bookAuthor. ReadRecord physical identity is (deviceId, bookName, author); rename updates display metadata across matching displayed identity without changing physical keys. History delete by displayed name/author can remove rows across devices. These user-owned records are not cascaded by Book deletion.
- Backup reads Books + BookMemos in one transaction but other domains separately. Restore is phased; ReadRecord lookup/merge/insert is transactional per record only. No whole-restore transaction or crash/restart proof is established.
- **Remaining:** alias/method-reference/reflection caller closure; exact bodies for all search-discovered TOC callers (AudioCacheService, AutoTaskProtocol, BookController); full BookHelp/cache cleanup caller and failure matrix; cache-folder move recovery; cross-domain backup/restore crash consistency; typed HostPort ownership contracts. No tests/build/CI/device/runtime/network/live-source execution or product/data changes.
- **Status unchanged:** Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED. Next: continue remaining exact TOC and cache caller bodies; do not select a provider or start Stage-1.
