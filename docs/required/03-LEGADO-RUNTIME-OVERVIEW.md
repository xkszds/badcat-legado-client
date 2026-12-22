# 第三类总进度与 CI 分册索引：Legado Runtime

> **第三类唯一总入口。** 每次第三类任务必须先读 `docs/required/00-MASTER-WORKFLOW.md`，再读本文件；随后只读当前任务需要的 CI 分册或技术历史段。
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

1. 历史第 1 册 #0001–#0199 已完成 151/151 候选审计；历史第 2 册 #0200–#0399 正在逐条核验：#0200–#0249 已完成，#0250–#0285 已完成七组证据记录（见 `CI-0250-0299-DETAIL-AUDIT.md` §§1–36），下一条为 #0286；先检索真实 run 和第三类边界，不预造编号。
2. 第 17 册 #3200–#3399 已登记 198/200 实际 run：165 success / 33 failure；#3398–#3399 无真实 run。
3. 第 18 册 #3400–#3599 已建立，当前 19 次实际 run：16 success / 3 failure；完整状态见 CI-3400-3599-AUDIT.md。
4. 第 19 册 #3600–#3799 已建立，当前 #3600–#3680 共 81 次实际 run：69 success / 12 failure；完整索引见 CI-3600-3799-AUDIT.md。该册保持开放，继续只登记后续真实 run。
4. #3463–#3467 已完成终态核验：5/5 success、每个 Job 53/53 steps success；详细证据见 CI-3463-3467-DETAIL-AUDIT.md。
5. 每次新发现真实第三类 CI，按对应 200 编号册登记 exact SHA、Run/Job/Step、日志/报告/产物及实际功能覆盖；无真实 run 的编号不造记录。
6. CI 审计与 Runtime 技术任务分开登记；Stage-0 仍 in_progress/not accepted，Stage-1 仍 NO-GO。


## 9. 历史档案与详细证据

- [第三类 Runtime 历史任务/检查点档案](../audits/03-legado-runtime-progress-history.md)：原总进度文件第 196–5496 行，完整保留历史登记、审计结论和阶段性 CI 检查点；仅按需读取，不作为每轮必读入口。
- [CI-3200–3399 审计分册](CI-3200-3399-AUDIT.md)：逐 CI 功能覆盖与失败证据。
- [CI-3400–3599 审计分册](CI-3400-3599-AUDIT.md)：逐 CI 功能覆盖与失败证据。
- [CI-3600–3799 审计分册](CI-3600-3799-AUDIT.md)：当前开放分册，逐 CI 功能覆盖与失败证据。
- 技术历史档案 `03-LEGADO-RUNTIME.md`：仅在具体技术任务需要时按章节读取。

## 10. 最近完成的实现任务：Task 4.27.484（已完成登记范围）

### 4.27.484 Task 026FK continuation registration — host chapter-cache owner metadata and lifecycle invalidation implementation (2026-11-29)

- Registered from exact start HEAD: `8fc9381dc4ca2529e4ef17b141ba6999f2572527`; fixed upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Goal: implement self-describing indexed chapter-cache owner metadata, source descriptor revision, source/book save epochs and exact-owner invalidation; wire source replacement/removal to runtime and chapter-cache cleanup.
- Allowed tracked files: ChapterContentCache.kt, ChapterContentSaveFence.kt, SourceChapterContentService.kt, ReadingEngine.kt only if required for a compatible source revision accessor, new SourceRevisionRegistry.kt and test if needed, FileChapterContentCache.kt, BadcatReadingEngineFactory.kt, FileBookSourceCatalog.kt, SourceCatalogActivity.kt, focused cache/fence/catalog tests, this audit note and this overview. Add `integration-contract/src/test/kotlin/app/badcat/engine/SourceChapterContentServiceTest.kt` explicitly for stale-descriptor-before-cache and in-flight-network acceptance.
- Required safety: new content + owner metadata share one AtomicFile; exact owner tuple required for purge; source/book epoch increments before delete; obsolete descriptor requests rejected even when begun after replacement; unknown/corrupt/legacy entries retained; no separate global sidecar index; retries idempotent and cleanup errors surfaced.
- Acceptance: focused tests for same-ID source replacement, stale in-flight and late old-descriptor requests, owner isolation, exact purge, legacy/corrupt retention, AtomicFile recovery/sidecars, concurrent instances, catalog cleanup ordering and existing cache behavior; record exact commands/results.
- Status: COMPLETE for the registered process-local cache-owner and lifecycle-invalidation scope. Validation is bound to source/test SHA `a5ac2a2aec965804c7c13c86c104694e0dcc251a`; the earlier CI evidence is not inherited by later HEADs.
- Current-branch recheck: HEAD `0a1e8bbc2b71a072136846b6bbc56ca4ef40a44a`. The registered cache/fence/service/revision/catalog/factory source files and focused cache/service/fence tests retain the validated blob SHAs. `RhinoSourceScriptRuntimeTest.kt` has one later unrelated nested-Jsoup test addition; Gradle mirror settings and the CI retry classifier also changed after the validated SHA. No current-HEAD CI pass is claimed.
- Explicit limits: pending cleanup retry, revision registry, owner epochs and synchronization are process-local; process-death durability and multiprocess coordination remain unproven. Parent Task 026FK remains PARTIAL / IN_PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.
- Next: no new implementation task is registered. Follow §8 historical CI sequence (#0286 next), then register the next technical task from the remaining Stage-0 gaps; no Stage-1 promotion or provider selection.


### 4.27.484 Task 026FK implementation source-review checkpoint (2026-11-29)

- Static source review at exact HEAD 7319e3134526735af6b869d8b160d2de6a04ba25 confirms the cache lacks descriptor revision/owner metadata, the service lacks a stale-descriptor check before cache access, and the fence tracks only per-chapter generations.
- Catalog lifecycle: changed imports/removals invoke cleanup after commit; setEnabled currently does not. Factory and SourceCatalogActivity create separate catalog/runtime/cache graphs; SourceLoginUiV2Activity only reads catalog data. A shared revision registry must observe catalog reads and post-commit mutation state.
- Amend 4.27.484 allowlist to include integration-contract/src/test/kotlin/app/badcat/engine/SourceChapterContentServiceTest.kt for stale-descriptor-before-cache and in-flight-network tests. No source/test changes or tests/build/CI/runtime execution occurred.
- Task remains IN PROGRESS; all parent gates unchanged.


### 4.27.484 Task 026FK implementation boundary re-review (2026-11-29)

- Rechecked exact branch HEAD `f660cbc3ed22a350a4a2d5b2dec1f30834f9c15e`. SourceReadingEngine resolves every operation through `catalog.all()`, making complete catalog snapshots the source-revision publication point; BookSource.rawJson retains the complete imported descriptor.
- Newly confirmed gap: `setEnabled()` changes descriptor JSON but does not invoke invalidation; factory catalog has a no-op callback, while SourceCatalogActivity's separate callback clears only its own runtime. Factory-created caches and runtimes are therefore not part of one cleanup owner.
- Required implementation: process-wide descriptor revision registry, revision-aware cache keys/tokens/payloads, source/book epochs, and one cleanup fan-out across all active script runtimes and cache instances. Publish the new descriptor snapshot after catalog commit and before cleanup for import/replacement/removal/setEnabled. Reject obsolete descriptors before cache access and after each network await.
- Preserve fail-closed deletion: only exact, parseable, known-version owner metadata may be deleted. Legacy URL-keyed, pre-owner indexed, corrupt and unknown-version files remain.
- Current cache/catalog synchronization is process-wide only; multiprocess safety is not established. Add focused coverage for multiple factory/catalog instances, setEnabled, removed-source late requests, in-flight requests, cleanup fan-out failures and retries.
- No source/test code or runtime validation was performed in this review. Task 4.27.484 remains IN PROGRESS; do not make a partial purge implementation. All parent gates unchanged.



### 4.27.484 current-HEAD recheck and implementation clarification (2026-11-29)

- Rechecked mandatory workflow and this overview at exact HEAD `763b3e0c353dc45a1f28e37c81fc4e305fa62f9c`; intervening commit is documentation-only, registered source/test blobs remain unchanged.
- Existing Rhino runtime tracks all live instances weakly and `clearSourceState` fans cleanup out to each instance with aggregated failures; a focused existing test covers cross-instance invalidation. Reuse this behavior instead of expanding the generic SourceScriptRuntime contract.
- Implement one process-wide host lifecycle coordinator within the already allowed factory/catalog files; register live Rhino runtimes and chapter-cache instances. Non-Rhino injected runtimes without a cleanup capability must fail closed.
- Existing allowlist remains sufficient: optional SourceRevisionRegistry.kt + test, service/cache/fence/factory/catalog/activity and the listed focused tests. No additional tracked path authorized.
- No source/test changes or test/build/CI/runtime execution. Task 4.27.484 remains REGISTERED / IN PROGRESS; parent gates unchanged.



### 4.27.484 latest exact-SHA validation handoff — 2026-11-30

- Source/test SHA `c133a9a6a0ac2b9f48da31466953a145ee529f76`: cleanup fan-out regression added; test proves two failing cache consumers do not prevent two runtime consumers from running and all four failures are aggregated.
- Android run `46287079686` / job `141422065119`: SUCCESS. App 363/363; lifecycle 14/14; AtomicFile cache 7/7; Runtime module contracts 24/24; API 28 and API 35 instrumentation 5/5 each; APK/DEX checks passed. APK SHA-256: `597c9553a58b9ef7eda4b961eb92fa27356c0eeda70c8e431bc249fa83217669`.
- Same-SHA companion workflows: pinned Room/model `46287079651` and HtmlUnit SlotMap API 28 `46287079620`, both SUCCESS. Bixiange and Pinshuzhai real-source search→detail→TOC→content smoke tests passed.
- CI evidence is for source/test SHA `c133a9a6...`; documentation-only follow-up commits do not inherit a new exact-SHA CI claim. See the Task 4.27.484 audit checkpoint for artifact IDs and details.
- Task 4.27.484 remains IN PROGRESS pending final acceptance-matrix/source review. Process-death durability and multiprocess coordination remain unproven. Parent gates unchanged: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 11. 文档可读性恢复结果

- 原 1,102,992-byte / 5,535-line 总进度文件已拆分为本轻量必读入口和独立历史档案；历史检查点正文按原顺序完整迁移。
- 本次仅整理第三类文档；没有修改产品代码、测试、Gradle、工作流、数据库、Schema、UI 或数据。
- 未运行测试、构建、CI、设备、Runtime、网络或真实书源验证。
- Task 4.27.484 仍为 REGISTERED / IN PROGRESS；Task 026FK PARTIAL / IN_PROGRESS / NOT ACCEPTED；Phase A OPEN；Stage-0 IN PROGRESS / NOT ACCEPTED；Stage-1 NO-GO；Task 027 BLOCKED；完整固定 SHA Legado 兼容 NOT ESTABLISHED。
- 文档恢复任务状态：COMPLETED；历史迁移以 archive blob 和下方校验值为准。


### 4.27.484 mandatory re-read and GitHub source recheck — 2026-11-29

- **Review HEAD:** `760bae759a01c9d808d3263bbe4d466701ff471c`; branch `integration/legado-upstream-runtime`; fixed Legado upstream unchanged at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Re-read in this continuation: `docs/required/00-MASTER-WORKFLOW.md` (blob `3dc6b27558665422ef246f778887feef275b16a7`), this overview (blob `a81ea2b469be6ea1b6ce38ea7b2e228367a6386c` before this update), and `docs/audits/task026fk-runtime3-dao-helper-caller-closure.md` (blob `f7ae419848f67b373c4a2e3e7bc8814c956c0e2b`). Confirmed the mandatory GitHub-first rule is present in the master checklist.
- Reconfirmed current product/test blobs: `ChapterContentCache.kt` `95135a2cdd2b79ee0994b328012f25000ba07ad5`; `ChapterContentSaveFence.kt` `88fe8e5bdf8ee2ad685376d4a0d1d724c383f9ab`; `SourceChapterContentService.kt` `8e2da87c300784fe4a0ca96e161c9597590e6e0f`; `FileChapterContentCache.kt` `585b3fb96b70d2d84536d507dd67112b5a0d312c`; `FileBookSourceCatalog.kt` `815c081940767dc3ab156f07fc94d3688dab1257`; `BadcatReadingEngineFactory.kt` `cd8946aaaffacef3d2a748a537736cf2798c96c8`; `SourceCatalogActivity.kt` `20ca409aa192ce4e2f7a7d6e41de9a8fac059e6b`; `SourceChapterContentServiceTest.kt` `a8592ea9c645c28e25240169282c6eab146982ca`.
- Findings remain: the cache payload has no owner/revision tuple; the save fence tracks only per-chapter generations; the service has no descriptor-current check before cache access or after network awaits; catalog `all()` does not publish a revision snapshot; `setEnabled()` does not publish/invalidate; factory and SourceCatalogActivity use separate callback/runtime/cache graphs; cleanup failure after committed removal has no reliable absent-source retry path.
- Existing `RhinoSourceScriptRuntime.clearSourceState(sourceId)` already fans out to all live Rhino instances and aggregates runtime cleanup failures; reuse that behavior rather than adding a second generic runtime-clear contract. Cache invalidation still must be wired into every mutating catalog entry point and cleanup consumers must not short-circuit each other.
- **No product or test source changes in this recheck.** No tests, builds, CI, device/runtime, or live-source validation were run. This is a static GitHub review only.
- **Task 4.27.484 remains REGISTERED / IN PROGRESS.** Implement the full revision-registry + source/book-epoch + self-describing indexed-cache + shared catalog lifecycle/retry slice as one cohesive change; do not land cache-only or fence-only work. Parent gates unchanged.


### 4.27.484 implementation checkpoint — owner-aware cache lifecycle (2026-11-29)

- Implementation commit: `e66a5414be44ba2020421e438d55af721caee651` (parent `609a288ad39c8a5a3746e906acaf118250059568`); focused owner-purge test follow-up: `62d7b8476f3cf73b52fafdcd6cc9d7a74d58f430`.
- Implemented a process-wide descriptor revision registry from full retained `BookSource.rawJson`, source/book epoch fencing, revision-aware cache reads/writes, embedded owner metadata committed with indexed cache payloads, exact-owner source/book purge, and a shared host lifecycle fan-out for active cache and script-runtime instances.
- Catalog `all()`, import/replacement, `setEnabled()`, and removal publish the committed descriptor snapshot. Repeated removal of an absent source invokes cleanup again, enabling retry after a committed removal whose cleanup failed.
- Added service stale-descriptor tests, registry tests, epoch tests, catalog enabled-state/removal retry tests, and a cache owner-purge test that verifies legacy, corrupt and unknown-version entries are retained.
- Static review note: cleanup is process-local; no multiprocess guarantee is established. The registered coordinator currently invokes the shared source cache invalidation once per live cache instance (all instances share the same process-wide lock/fence and directory); this is redundant but fences and deletes conservatively.
- Validation at implementation commit `e66a5414...`: GitHub Actions run `46281524738` (Android debug build) started on that exact SHA; its Third-category Runtime unit-suite step reported failure while the job continued into emulator setup. The exact failing test/log is not yet recovered. Runs `46281524590` and `46281524576` are separate pinned Room/model and HtmlUnit API-28 PoCs, not substitutes for this task's focused tests.
- Follow-up test commit `62d7b847...` is not covered by the `e66a5414...` run. Re-run and inspect CI against the new exact HEAD before acceptance. Task 4.27.484 remains IN PROGRESS; Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cleanup retry correction — 2026-11-29

- Source/test correction commit: `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6` (parent `9de20a739fc16654c2b11ef98e9f592e0614ec72`). Changed only `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt` and `app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt`.
- Exact-HEAD CI evidence at parent `9de20a7...`: Android debug run `46282066524` completed the Kotlin compile steps and executed 356 app unit tests; one failure was `FileBookSourceCatalogLifecycleTest.removeInvalidatesOnlyAfterCatalogCommitAndOnlyWhenSourceExists`. The old test expected an absent-source remove not to invoke cleanup, contradicting the new retry contract. Retry diagnostic artifact classified this as a non-retryable Gradle test failure, not a transient Maven 429.
- Correction: retain failed source cleanup IDs in a process-wide pending set protected by the existing process-wide catalog mutex. Subsequent import, setEnabled (including an idempotent same-value call), or remove operations retry pending IDs. Successful cleanup clears the pending ID; failures remain queued. This is process-local retry state; it does not claim process-death durability or multiprocess coordination.
- Updated the absent-remove assertion and added focused catalog tests for import-replacement retry and setEnabled retry after the catalog mutation has committed but cleanup fails. Updated the existing cleanup-failure test to complete its retry and avoid leaving pending state behind.
- New Android debug CI run `46282809512` targets exact source/test SHA `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6`. At this checkpoint, contract unit tests were still running and the app unit suite had not started; no result is claimed. Combined status is empty. No local tests/build were run.
- Task 4.27.484 remains IN PROGRESS pending exact-SHA focused/app tests and remaining acceptance review. Parent gates remain Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cancellation-safe cleanup retry correction — 2026-11-29

- **Source/test commit:** `33acdcc8a91cf5885e1959190ee893124a1a8649`, parent `73304ef342f1ff91dd4436aa962e0143a5f2534b`. Changed only `FileBookSourceCatalog.kt` and `FileBookSourceCatalogLifecycleTest.kt`.
- **Finding fixed:** after a catalog mutation had committed, a coroutine cancellation during runtime/cache cleanup was rethrown before the source ID entered the pending retry set. A subsequent idempotent `setEnabled` could therefore miss the interrupted cleanup. The correction queues every cleanup target before propagating cancellation; re-running cleanup remains idempotent.
- **Regression test added:** `cancellationDuringCommittedCleanupIsQueuedForRetry`; it verifies cancellation propagates and a later same-value `setEnabled` retries cleanup successfully. This test has been committed but has not yet been executed on this exact SHA.
- **Prior exact-SHA CI:** Android run `46282809512` targets `438010fdb7f4f3ae15372a7a67a6dd65e3ca40a6`. Contract unit tests, authentic Legado runtime model contract tests, and Third-category app unit suite all completed successfully; the job then remained active in real Android CookieManager instrumentation (API 28). The run is not complete, and these successes do not validate the new cancellation regression test on `33acdcc8...`.
- **Current exact-SHA CI:** Android debug run `46283450825` targets `33acdcc8a91cf5885e1959190ee893124a1a8649` and is in progress. Separate pinned Room/model run `46283450815` and HtmlUnit SlotMap run `46283450917` also target this SHA; they do not substitute for the Android task acceptance.
- **Remaining acceptance review:** tests still need explicit proof for multi-instance lifecycle fan-out/consumer aggregation and cache owner purge sidecar behavior. Cache/catalog revision and epoch coordination remains process-local; no multiprocess guarantee is claimed.
- **Status:** Task 4.27.484 remains IN PROGRESS. Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 cancellation and owner-purge regression coverage — 2026-11-29

- **Cancellation-safe retry source/test commit:** `33acdcc8a91cf5885e1959190ee893124a1a8649`. If cleanup is cancelled after the catalog mutation commits, all current and pending cleanup targets are now queued before cancellation propagates. Added `cancellationDuringCommittedCleanupIsQueuedForRetry`.
- **Owner purge regression tests:** `7a105167de8226cca7cb0cd48a52c57338fd6b50` added `sourcePurgeRemovesOwnedBackupSidecarAcrossCacheInstances`; follow-up `6f01c9f22246c6325e76fc80bc16e7d618cff157` made the assertion explicitly verify shared cache visibility from both cache instances. `def90c5f755f8315080d1aec61cf9d8c36265e7a` added `bookPurgeDeletesOnlyExactOwnerBookAndPreservesSiblingBook`.
- These tests are within the existing Task 4.27.484 allowlist. They have been committed but are not yet confirmed passing on the current exact HEAD.
- **CI:** exact current source/test SHA `def90c5f755f8315080d1aec61cf9d8c36265e7a` has Android debug run `46283809974` in progress. Its separate pinned Room/model and HtmlUnit PoC runs are `46283810021` and `46283810025`. Earlier Android runs for intermediate commits remain active; their results cannot substitute for current exact SHA.
- Prior Android run `46282809512` on `438010f...` has already completed Contract unit tests, authentic Legado runtime model contract tests, and the Third-category app unit suite successfully; it is still running later API 28/API 35 instrumentation and best-effort live-source steps. The cancellation and owner-purge regression tests were added after that SHA and are not covered by those successes.
- **Remaining review:** no dedicated assertion yet proves host lifecycle coordinator fan-out aggregation across every live runtime/cache consumer. Process-death persistence and multiprocess coordination remain out of scope/unproven.
- **Status:** Task 4.27.484 remains IN PROGRESS; Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 lifecycle fan-out aggregation coverage — 2026-11-29

- **Coordinator change/test commit:** `3a9f950c250017ffe88b69ccbad813b92ed25977`. Added explicit `unregisterRuntime` so tests and host lifecycle owners can remove a registered runtime; added `lifecycleCoordinatorAggregatesEveryUnsupportedRuntimeConsumer`, which registers two distinct unsupported runtimes, verifies both failures are aggregated, and unregisters them in `finally`.
- **Current implementation/test chain:** cancellation retry `33acdcc8...`; source owner backup-sidecar and cross-instance cache visibility `7a105167...` + `6f01c9f...`; exact book-owner purge `def90c5f...`; runtime failure aggregation `3a9f950c...`. These commits stay within the existing Task 4.27.484 allowlist.
- **Current exact-SHA CI:** Android debug run `46283966717`, pinned Room/model run `46283966722`, and HtmlUnit SlotMap run `46283966714` target `3a9f950c250017ffe88b69ccbad813b92ed25977`; all were queued at last check. No test result is claimed for this SHA.
- Previous Android run `46282809512` on `438010f...` has passed its Contract, authentic Legado runtime model, and Third-category app unit-suite steps, but remains in progress in later instrumentation/live-source steps. It does not cover the later cancellation, sidecar, book-purge or coordinator aggregation tests.
- **Remaining acceptance review:** source/book owner metadata deletion and preservation cases have targeted tests committed; exact-SHA execution remains pending. The lifecycle coordinator still has only process-local ownership; process-death durability and multiprocess safety are not established.
- **Status:** Task 4.27.484 remains IN PROGRESS. Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 exact-SHA validation checkpoint — 2026-11-30

- Source/test SHA: `a5ac2a2aec965804c7c13c86c104694e0dcc251a`. The only source/test change in this checkpoint is the allowlisted cross-catalog integration test `separateCatalogInstancesShareRevisionRegistryAndInvalidateSharedCache` in `FileBookSourceCatalogLifecycleTest.kt`.
- Exact-SHA Android debug CI [46310149116](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149116) SUCCESS; app JUnit 364/364 pass; `FileBookSourceCatalogLifecycleTest` 15/15 pass and the new cross-catalog test is present in JUnit XML. Legado runtime contract tests 24/24 pass. API 28 and API 35 instrumentation each 5/5 pass.
- Debug APK artifact `15330051315`: 32,057,561 bytes, SHA-256 `3d83a429e69c563e0d133065f9fbbfb9c61c74e62503855bfd58587d3e9ce745`. DEX artifact `15329731918` confirms authentic `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined. Bixiange GBK POST and Pinshuzhai 1,650-chapter source E2E smoke both passed; samples are not full compatibility proof.
- Parallel pinned Room/model workflow [46310149107](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149107) SUCCESS (3/3 API 35 probe tests); HtmlUnit SlotMap PoC [46310149174](https://github.com/xkszds/badcat-legado-client/actions/runs/46310149174) SUCCESS (unpatched runtime failures reproduced as expected; patched fork runtime 3/3 on API 28 and API 35). G2d source-group compile probe succeeded but does not pass Stage-1.
- Evidence is valid only for source/test SHA `a5ac2a2...`; this overview/audit documentation follow-up is not itself covered by those runs. Revision/owner epochs and cleanup retry remain process-local; process-death durability and multiprocess coordination are unproven.
- **Task 4.27.484 remains IN PROGRESS pending final acceptance-matrix/source-caller review.** Parent gates unchanged: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 4.27.484 registered-scope completion — 2026-11-30

- Final source/caller and acceptance-matrix review completed against source/test SHA `a5ac2a2aec965804c7c13c86c104694e0dcc251a`. Catalog mutation callers are closed: SourceCatalogActivity and BadcatReadingEngineFactory use the shared host lifecycle coordinator; SourceLoginUiV2Activity is read-only. Rhino cleanup fans out across all live runtime instances and clears source-scoped runtime, cache, login and Cookie state.
- All registered cache-owner lifecycle acceptance items have implementation and focused test evidence; exact-SHA Android/contract tests, API 28/API 35 instrumentation, APK/DEX and live-source smoke results are recorded in the preceding checkpoint and detailed audit.
- **Task 4.27.484: COMPLETE for the registered process-local lifecycle/cache-owner scope.** Explicit limitations: pending cleanup retry, revision registry, owner epochs and synchronization are process-local; process-death durability of pending cleanup and multiprocess coordination are not established.
- Parent gates are deliberately unchanged: Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. The documentation-only completion commit is not validated by the source/test SHA CI.


## 12. 复刻主线恢复：暂停历史 CI 审计，继续 Runtime-3.0

### R3-S0-PLATFORM-WEBVIEW-VERIFY-005 — WebView / browser / CAPTCHA typed HostPort source-gap closure

- **Start HEAD:** `fda264ea5d1eaa81db66a900dd2aac50038014db`; branch `integration/legado-upstream-runtime`; fixed upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Scope:** Stage-0 source/host boundary audit for pinned `webView`, `webViewGetSource`, `webViewGetOverrideUrl`, `startBrowser`, `startBrowserAwait`, `getVerificationCode` and their Android WebView/interactive verification lifecycle.
- **Evidence note:** `docs/audits/task-r3-s0-webview-verification-host-port-005.md`.
- **Static finding:** Badcat `RhinoSafeSourceJavaExtensions` exposes `getWebViewUA()` but none of the six API families; `RhinoSourceScriptRuntime` injects no typed WebView/browser/verification HostPort. Current source login UI v2 is not a substitute for browser verification or image CAPTCHA.
- **Upstream contract:** pinned BackstageWebView uses pooled UI-thread WebView, source headers/UA, JS evaluation/extraction regex, delay/cache/timeout and cancellation cleanup. SourceVerificationHelp uses serialized interactive UI, source-scoped single-flight, cancellable result wait, browser response/refetch distinction and a separate image-CAPTCHA UI path.
- **Status:** static source-gap slice complete; Stage-0 overall remains IN PROGRESS / NOT ACCEPTED. No production/test edits, tests, builds, CI, emulator/device or live-source execution.
- **Lifecycle closure:** pinned BackstageWebView/WebViewPool extraction, WebViewActivity/WebViewModel interactive browser, VerificationCodeActivity/Dialog image CAPTCHA, and WebJsExtensions async bridge were inspected. The note records response/refetch, pooled-resource, cookie/header/UA, cancellation, result-key and source-navigation semantics. Dynamic imported source scripts remain unbounded by repository code search.
- **Next:** complete the remaining Stage-0 cross-cutting dependency/caller closure and register the Runtime-3.0 boundary PoC; do not implement empty/no-op substitutes or promote Stage-1.
- **Gates unchanged:** Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 13. 复刻主线继续：Jsoup Response ABI 缺口

### R3-S0-HTTP-RESPONSE-006 — `java.get/head/post` response contract

- **Start HEAD:** `f16a678a08edc976da12a444e8d15a4163fa7482`; fixed Legado SHA unchanged.
- **Pinned dependency:** Jsoup 1.23.2. `JsExtensions.get/head/post` return `org.jsoup.Connection.Response`; its inherited `Connection.Base` API includes mutable headers/cookies and multi-value headers; Response additionally includes byte/body-stream/buffering/parse APIs.
- **Host gap (path-specific):** `java.parseHtml(content[, baseUri])` returns the real pinned Jsoup 1.23.2 `Document` (whose `select()` returns real `Elements`); do not classify this entry point as a shadow facade. In contrast, `RhinoSourceHttpResponse.parse()/select()` and `java.getElement(s)` return `LegadoSourceElement` / `LegadoSourceElementList`, which reparse serialized fragments and are not Jsoup `Document` / `Element` / `Elements`. The response facade still has incompatible `header`, `headers(name)`, no-arg `headers()` and `parse()` semantics, and lacks byte/stream/cookie/header-presence/mutation APIs; transport buffers bytes but does not preserve original request method/URL or body-consumption state. RhinoClassShutter does not block Jsoup classes and RhinoWrapFactory has a typed `Elements` index-to-`Element` wrapping path; actual `parseHtml().select().first()/get()` invocation and Element property/method dispatch remain not dynamically demonstrated.
- **Evidence note:** `docs/audits/task-r3-s0-jsoup-response-contract-006.md`.
- **Status:** static contract comparison complete; no source/test edits, test/build/CI/device/live-source execution. Stage-0 remains IN PROGRESS / NOT ACCEPTED.
- **Next:** continue Stage-0 AnalyzeUrl/HTTP request configuration and Jsoup Document/Elements ABI inventory, then consolidate the Runtime-3.0 boundary PoC allowlist. No generic map facade, silent method aliases or false full-compatibility claims.
- **Gates unchanged:** Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 14. 复刻主线继续：AnalyzeUrl / HTTP 请求配置闭包

### R3-S0-ANALYZEURL-HTTP-OPTIONS-007

- **Start HEAD:** `03ada35646f3045bfe40713fe928c95f5eae7861`; fixed upstream unchanged.
- **Scope:** compare pinned `AnalyzeUrl` URL processing, URL options, HTTP/WebView request branches, byte/stream/upload paths and JS execution context against the Badcat `SourceHttpGateway` / resolver / request factory / Rhino host chain.
- **Evidence note:** `docs/audits/task-r3-s0-analyzeurl-http-options-007.md`.
- **Confirmed supported path:** host gateway executes `@js/<js>`, `{{...}}`, URL-option `js`, and response `bodyJs`; do not incorrectly classify these as wholly absent.
- **Confirmed gaps:** `webView/webJs`, `dnsIp/resolveIp`, `type`, `charset=escape` are explicitly rejected; `webViewDelayTime` is not carried; URL-option method fallback, body typing, proxy extraction, same-site login headers, retry/timeout, response charset, bodyJs order/branch scope and `java.ajax` bypass differ from pinned AnalyzeUrl. `origin/serverID` are App product metadata per the caller-backed Task 026AT matrix, not generic transport fields.
- **Documentation discrepancy:** `BadcatSourceHttpGatewayFactory.kt` still says bodyJs unsupported although `SourceHttpGateway.execute` runs it. No source comment was changed in this docs-only task.
- **Status:** static source/call-chain comparison complete; no production/test edits, tests/build/CI/device/live-source execution. Stage-0 remains IN PROGRESS / NOT ACCEPTED.
- **Next:** complete AnalyzeUrl/JsExtensions reachable object/API surface and Jsoup Document/Elements/selector object graph; then preregister Runtime-3.0 boundary PoC. WebView and Jsoup Response remain separate tasks.
- **Gates unchanged:** Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 15. Task 026FE ordinary-source Java ABI crosswalk — normalized source type shapes

- Reused exact pinned source files `JsExtensions.kt` / `JsEncodeUtils.kt` and host source snapshot `0b908512268602b78878527d994df4399fff143b`; no source SHA drift.
- Static extraction: 148 pinned declarations / 104 names; 150 host class-level declarations / 110 names; 87 shared, 17 pinned-only, 23 host-only source names. Normalized simple source type-shapes: 67 matching, 20 mismatching.
- Mismatch set includes ajax/ajaxAll/ajaxTestAll, base64Decode/base64Encode, connect/get/head/post, getBatchContext/getFile/getSource/getTag, hexEncodeToString/htmlFormat/log/logType, timeFormat/timeFormatUTC/toURL. The detailed table and all three name lists are in `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md`.
- **Important limit:** matching source type-shapes are not JVM descriptor, default-overload, fully qualified return-object, Rhino reflection, R8 or behavior parity. The 67 names remain semantically open; 026FE remains PARTIAL / NOT ACCEPTED.
- No source/test/build/CI/device/network/live-source work was performed. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full compatibility NOT ESTABLISHED.


## 16. Task 4.27.484 completion reconciled — no CI audit

- **Subtask:** Task 4.27.484, host chapter-cache owner metadata and lifecycle invalidation, is COMPLETE for its registered process-local scope.
- **Source/test snapshot:** `a5ac2a2aec965804c7c13c86c104694e0dcc251a`. A GitHub compare from that exact snapshot to the current branch before this checkpoint found only documentation paths in the net diff; production/test sources remain unchanged.
- **Acceptance scope:** full descriptor revision registry, source/book epoch fencing, atomic owner metadata, exact-owner invalidation, stale descriptor rejection, cross-catalog/cache/runtime cleanup fan-out, committed cleanup retry and focused regression coverage. Manual sources without retained rawJson remain explicitly untracked.
- **Limits:** revision registry, epochs and retry queue are process-local. Process-death durability and multiprocess coordination are not established and are not claimed.
- **No new CI work:** this reconciliation inspected source/task documentation and the net Git diff only. No Actions query, log/artifact audit, build or test was run.
- **Parent gates unchanged:** Task 026FK PARTIAL / IN PROGRESS / NOT ACCEPTED; Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** continue Stage-0 source/API and typed HostPort closure; do not treat completion of this cache lifecycle subtask as permission for broad upstream import or production wiring.


## 17. Task 026FE caller-specific AnalyzeUrl / AnalyzeRule / BaseSource receiver delta

- The 104-name `JsExtensions + JsEncodeUtils` union is not the complete upstream `java=this` surface. Pinned BaseSource, AnalyzeRule and AnalyzeUrl each install themselves as the Java receiver in different execution contexts.
- Static comparison against the host main `RhinoSafeSourceJavaExtensions` finds 25 BaseSource-specific names, 8 AnalyzeRule-specific names and 16 AnalyzeUrl-specific names absent from the host main Java class. Some BaseSource login methods have analogues on a separate host `scope.source` facade, but the upstream `java/source/sourceApi` same-instance identity is still not preserved.
- AnalyzeUrl's missing class-specific methods include the actual `getStrResponse`, `getResponse`, byte-array, input-stream, upload and WebView-capable request execution paths; AnalyzeRule's include its stateful `evalJS` and rule-context methods.
- Full declarations and pinned blob hashes are recorded in `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md`. Task 026FE remains PARTIAL / NOT ACCEPTED; no production source changes or CI work.


## 18. Task 026FE shared declaration matrix — all 87 common Java API names

- Re-extracted the pinned `JsExtensions.kt` + `JsEncodeUtils.kt` and host `RhinoSafeSourceJavaExtensions.kt` at the exact recorded source blobs. The new source-level table in `docs/audits/task026fe-ordinary-source-java-provider-abi-crosswalk.md` records every declaration/overload, source line, parameter/return signature and directly adjacent `@JavascriptInterface` annotation for all 87 shared names.
- Reconciled counts: 148 pinned declarations / 104 unique names; 150 host class-level declarations / 110 names; 87 shared, 17 pinned-only, 23 host-only. Existing normalization remains 67 same simple type-shapes / 20 shape-delta names.
- This is a complete extracted source declaration map for the registered JsExtensions/JsEncodeUtils-to-host class scope, not a JVM/DEX descriptor, R8, runtime Rhino dispatch or behavioral parity proof. The caller-specific BaseSource/AnalyzeRule/AnalyzeUrl receiver deltas and return-object graph remain separate.
- No source/test/Gradle/module/CI work. Task 026FE remains PARTIAL / NOT ACCEPTED; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


## 19. Task 026FE — AnalyzeRule dynamic return-object gap

- Pinned `AnalyzeRule.getElement/getElements` are mode-dependent APIs, not CSS-only element selectors: Regex returns capture lists, WebJs returns maps, JS returns arbitrary values, JSONPath returns JSON objects/lists, XPath returns JXNode lists, and default Jsoup returns real `Elements`. `getStringList` also preserves nullable List and URL normalization semantics.
- Host `RhinoSafeSourceJavaExtensions.getElement(s)` delegates to a selector-oriented dispatcher, rejects the dedicated `@js:` path, normalizes outputs to strings and wraps them as `LegadoSourceElement` objects. It cannot preserve the upstream dynamic return graph or AnalyzeRule receiver identity. Exact source hashes and parser-mode matrix are in the 026FE audit note.
- This confirms a behavioral/return-object blocker beyond the previously recorded 8 AnalyzeRule-specific missing method names. Task 026FE remains PARTIAL / NOT ACCEPTED; no code/test/CI changes.


## R3-S0-JSOUP-RHINO-ELEMENT-INVOCATION-008 — focused nested Element Rhino contract

- **Status:** REGISTERED / IN_PROGRESS; test-only runtime contract verification. Registration HEAD: `f404d37131bcce2bd407c244017bfc446eea3483`; branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** dynamically verify that the authentic pinned Jsoup 1.23.2 objects exposed by `java.parseHtml()` survive the nested Rhino return chain `Document.select() → Elements.first()/get() → Element`, including nested `Element.select().first()`, parent/child traversal and public Element method dispatch.
- **Evidence/dependencies:** current static audit in `docs/audits/task-r3-s0-jsoup-response-contract-006.md`; `RhinoSafeSourceJavaExtensions.kt` blob `6a00e649895c4c1d223b768c6b288632ec033de9`; `RhinoClassShutter.kt` blob `e9033fa47753038751191926a4f898bf5680c05b`; `RhinoWrapFactory.kt` blob `4a3d8c30329664e725cb64ae89a88a5dfe4ebc6a`; `CatchableNativeJavaObject.kt` blob `d53d606745c8e31a9feeff96b87c2c835b1dfcaa`; `RhinoSourceScriptRuntimeTest.kt` blob `803831e73835409155629a3255776cc3c808a8cf`; app dependency pins Jsoup `1.23.2`.
- **Allowed tracked files:** `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt` (add one focused contract test); `docs/audits/task-r3-s0-jsoup-response-contract-006.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No production source, Gradle, dependency, workflow, database/schema, UI or data changes.
- **Test contract:** execute a source script through the real `RhinoSourceScriptRuntime.evaluate`; call `java.parseHtml`, `Document.select`, `Elements.first()`, `Elements.get(0)`, `Element.select().first()`, `Element.parent/children` and representative `tagName/attr/text/absUrl` methods; compare the Rhino-visible primitive results against direct Jsoup 1.23.2 results for the same fixed HTML/base URI. Always clear the source runtime in `finally`.
- **Acceptance:** exact current source/test blob and branch HEAD recorded; focused test passes on the resulting exact SHA; no class-shutter or wrapper production changes are required; test proves the nested Element return and method-dispatch path, not the complete Document/Element/Elements ABI.
- **Exclusions:** no changes to the HTTP response facade or `java.get/head/post(...).parse()`; no expansion of `LegadoSourceElement`; no security allowlist changes; no dynamic external source/network; no broad Jsoup ABI claim; no Stage-1 GO, Task 027, provider selection or full Legado compatibility claim.
- **Validation plan:** run `:app:testDebugUnitTest --tests app.badcat.client.runtime.RhinoSourceScriptRuntimeTest`; then rely only on exact-SHA GitHub Actions for any broader app/contract/instrumentation evidence. If invocation fails, record the precise runtime failure and stop; any production fix requires a separately preregistered task.
- **Stop conditions:** branch/pin drift; result cannot be isolated to the registered test; test requires production/security/dependency changes; or diff escapes the allowlist.


## 2026-11-30 过时 Android CI 处理记录

- 已将“后续提交替代旧提交后，取消仍在 queued / in_progress 的旧 CI”写入总必读清单 `docs/required/00-MASTER-WORKFLOW.md`，作为所有工作流强制规则；执行前必须核对分支 HEAD、workflow、run SHA 和替代关系，执行后重新查询确认 cancelled。
- 本次核查分支：`integration/legado-upstream-runtime`；核查时最新提交为 `39e2c1b7f379b56fbb2b97078db179b2c24ad949`（#3916 对应提交）。
- Android debug build #3915：Run ID `46321695261`，head SHA `3c7ee79da90581b0b5d553a8f25a5c8ca79cb5e3`，核查时仍为 `in_progress`；该提交已被后续 #3916 提交替代，应取消。
- Android debug build #3916：Run ID `46321703021`，head SHA `39e2c1b7f379b56fbb2b97078db179b2c24ad949`，核查时仍为 `in_progress`，对应当时分支最新提交，故保留为当前验证 run，不按旧 CI 取消。
- #3914 至 #3908 在核查时均已 `completed/failure`，不能再取消；保留为历史失败证据。不得将其状态改写为 cancelled。
- **执行结果：#3915 尚未取消（blocked）。** GitHub 连接器只提供 Actions GET 查询，没有 cancel 写操作；已连接远程设备，但 Desktop Commander 返回本月用量已达上限并暂停工具调用，因此未能运行 `gh run cancel 46321695261`。没有对取消作成功声明。待可用的 GitHub Actions 写权限或远程 CLI 恢复后，按总清单规则取消并复查状态。
- 本次总清单规则已提交；本条为状态记录，不代表 #3915 已取消，也不代表 #3916 已通过。取消旧 CI 不替代 #3916 的 exact-SHA 验证。

### R3-S0-JSOUP-RHINO-ELEMENT-INVOCATION-008 — CI report class attribution correction (2026-11-30)

- **Correction to prior note:** the previous interpretation that the Jsoup tests were undiscovered was wrong. The two methods are not members of `RhinoSourceScriptRuntimeTest`; they are members of the separate `BadcatSourceHttpGatewayFactoryAjaxTest` class, which begins at source line 2429. The class remains open around both Jsoup methods. Their absence from `RhinoSourceScriptRuntimeTest.xml` is expected and is not a discovery failure.
- **Exact source:** `RhinoSourceScriptRuntimeTest.kt` blob `a714926e2fa4b9841770471c18274c2dde4538d5` at source/test SHA `4388850cfe1e5b0c9958a03400e9cdf8fb15c844`; `supportsLegadoOrgJsoupParseSelectSiblingAndRemoveFacade` and `authenticJsoupElementReturnsRemainCallableAcrossNestedRhinoWrappers` are both annotated tests within `BadcatSourceHttpGatewayFactoryAjaxTest`.
- **JUnit evidence:** exact-SHA runs #3916 (run `46321703021`, SHA `39e2c1b7f379b56fbb2b97078db179b2c24ad949`, artifact `15335061064`), #3917 (run `46322847794`, SHA `675c54127ce02f79d2aba49c64c273e0e876043f`, artifact `15335246791`) and #3918 (run `46322861891`, SHA `4388850cfe1e5b0c9958a03400e9cdf8fb15c844`, artifact `15334723912`) each contain `TEST-app.badcat.client.runtime.BadcatSourceHttpGatewayFactoryAjaxTest.xml` with 4 tests, 0 failures, 0 errors; both Jsoup method names are present. Thus the nested Jsoup contract test did execute and pass on #3918's exact source/test SHA.
- **Corrected selector:** the test class is `BadcatSourceHttpGatewayFactoryAjaxTest`; the isolated selector, if run independently, is `:app:testDebugUnitTest --tests app.badcat.client.runtime.BadcatSourceHttpGatewayFactoryAjaxTest`. The registered test itself is already explicitly present as a passing JUnit testcase in the exact-SHA broader suite, so no source change or extra isolated run is required to establish that it executed.
- **Status:** **Task 008 COMPLETE for the registered nested real-Element Rhino invocation contract** on source/test SHA `4388850cfe1e5b0c9958a03400e9cdf8fb15c844` (#3918); **Task 009 COMPLETE for the nullable fixture compile correction** on the same exact SHA. This does not promote Stage-0 or establish full Jsoup ABI / full Legado compatibility.
- **Scope:** no production/test source change is authorized or required by this correction. Only the already registered test file, this overview and the audit note remain in scope; no class-shutter, wrapper, Gradle, dependency, workflow, UI or database changes.


## 20. Runtime-3.0 Stage-0 registration — AnalyzeUrl receiver and returned-object graph

### R3-S0-ANALYZEURL-RECEIVER-OBJECT-GRAPH-010

- **Status:** REGISTERED / IN PROGRESS; read-only pinned-source/host-boundary audit.
- **Start HEAD:** `dab94e0cb134c52f03d1f27112ca409880c23bcc`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the remaining caller-qualified `AnalyzeUrl` / `java=this` receiver surface and its reachable return-object graph, consolidating (without duplicating) Task 026FE and R3-S0-ANALYZEURL-HTTP-OPTIONS-007 evidence. Determine which upstream object instance is `java` in each BaseSource / AnalyzeRule / AnalyzeUrl context, inherited versus class-specific API/overload, state/context properties, and the concrete request/response objects returned to scripts.
- **Pinned source scope:** `AnalyzeUrl.kt`, `AnalyzeRule.kt`, `BaseSource.kt`, `JsExtensions.kt`, related HTTP/response/WebView extension types and their direct source-script callers at the fixed pin. Host comparison: `RhinoSourceScriptRuntime`, `RhinoSafeSourceJavaExtensions`, `SourceHttpGateway`, request resolver/factory, `RhinoSourceHttpResponse`, and the existing source-runtime tests.
- **Required audit rows:** every AnalyzeUrl-specific declaration and overload; inherited JsExtensions members reachable on that same receiver; direct production call sites and receiver identity; request-option branch and return type; `String` / `Connection.Response` / `Document` / bytes / stream / upload / WebView callback object graph; header/cookie/body-consumption/error/cancellation ownership; host method/return-type delta; pure-core versus typed Android HostPort ownership; test and dynamic unknowns.
- **Risks:** do not conflate the ordinary `RhinoSafeSourceJavaExtensions` host object with upstream `AnalyzeUrl`; do not count similarly named methods on a separate `scope.source` facade as same-instance parity; do not infer response or stream parity from buffered body text; keep WebView UI callbacks and Android resources App-owned while preserving upstream contracts.
- **Allowed tracked files:** new `docs/audits/task-r3-s0-analyzeurl-receiver-object-graph-010.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`; `docs/required/03-LEGADO-RUNTIME.md`. Source files may be read as evidence only.
- **Forbidden:** production/upstream source, tests/fixtures, Gradle/modules/dependencies/workflows, database/schema/data, UI/Reader, behavior fixes, adapters, migration, builds/tests/CI/device/network/live-source execution, Stage-1 promotion and Task 027.
- **Acceptance:** exact pinned source hashes and line-backed declaration/caller inventory; receiver-specific API/overload and returned-object graph reconciled; existing 026FE/007 findings deduplicated; ownership split and all unresolved dynamic/compiled ABI items explicit; deterministic evidence and docs-only diff; no runtime proof claimed.
- **Stop:** pin/branch drift, source mismatch, unresolved declarations needing dynamic/compiled proof, or any requirement to modify source/tests/Gradle/Android behavior. Record the blocker without expanding scope.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### R3-S0-ANALYZEURL-RECEIVER-OBJECT-GRAPH-010 result

- **Status:** **COMPLETE — STATIC AUDIT ONLY**
- **Audit:** `docs/audits/task-r3-s0-analyzeurl-receiver-object-graph-010.md`, blob `379b77effadc6fd114ef78c79ba5671421f18155`.
- **Pinned evidence:** AnalyzeUrl `d898c88dfd844d73f06d9396d0b46f39939f7e6c`; AnalyzeRule `7591a026a072ac8a6fe4902add0795812fe0a0a6`; BaseSource `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`; JsExtensions `f6808edd2a0d312e8bd13649935dea444cb82581`; StrResponse `ee9d52e3486cc54d7cf1abda8d6d30ed0756457b`.
- **Host evidence:** RhinoSourceScriptRuntime `879d6ed978894b16271cf5207348176fd040eda7`; RhinoSafeSourceJavaExtensions `6a00e649895c4c1d223b768c6b288632ec033de9`; SourceHttpGateway `8dde6479650379b280d7d237b25366654d69210b`; SourceRuntime `c99001865c1c4eaeae7979af7d5c85daabe9f09c`; SourceRequestFactory `cd70c32bc933a6716692e6043d9634dbcbf10e7e`; OkHttpSourceRequestClient `25de6e42eec8146629060a6c1a142fa0befeacb2`; BadcatSourceHttpGatewayFactory `042bc1401e4b667e903ded5f03a34c27f70cb561`.
- **Confirmed:** upstream `java=this` means BaseSource, AnalyzeRule or AnalyzeUrl depending on evaluator; these are three different live receivers. AnalyzeUrl returns distinct StrResponse, OkHttp Response, ByteArray, InputStream, multipart StrResponse and GlideUrl families. Inherited JsExtensions additionally exposes Jsoup Connection.Response and StrResponse paths. Host substitutes a generic per-evaluation Java facade and buffered SourceHttpResponse/RhinoSourceHttpResponse graph; the default factory wires ajax and explicit-timeout connect, but not default get/head/post or no-redirect transport callbacks. Exact caller evidence includes default HTTP TTS scripts expecting OkHttp Response.body().string()/headers().get and java.getResponse().
- **Overlap:** 026FE remains PARTIAL / NOT ACCEPTED for full ordinary-source ABI; 007 remains the URL-option semantics audit; Task 006 remains the Jsoup Response/Document wrapper audit. This result consolidates but does not replace those tasks.
- **Diff:** GitHub compare from registration HEAD `dab94e0cb134c52f03d1f27112ca409880c23bcc` to audit HEAD `9dd23a3723df1537d789cae265147a659f4b98ef` contains only this audit file, this overview and `docs/required/03-LEGADO-RUNTIME.md`. No source/test/build/workflow file changed; no runtime parity or test execution is claimed.
- **Gate unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 4.5 Runtime-3.0 Stage-0 registration — Jsoup Document / Elements / selector object graph

### R3-S0-JSOUP-DOCUMENT-ELEMENTS-SELECTOR-GRAPH-011

- **Status:** REGISTERED / IN PROGRESS; read-only pinned-source and host-boundary audit.
- **Registration HEAD:** `85cb304f06113b009a851ae928d8096156668b5b`; branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** audit the reachable Jsoup DOM and selector object graph beyond the narrow Task 008 nested Element invocation and Task 006 HTTP response wrapper checks.
- **Scope:** pinned Jsoup dependency/version and upstream entry points/callers for `java.parseHtml`, `java.getElement(s)`, AnalyzeRule CSS/XPath/JSONPath/regex/JS results, and HTTP `Connection.Response.parse/select`; compare host Element/Elements wrappers, Rhino wrapping/class shutter, response facade, selector adapters and tests.
- **Risks:** shadow wrappers are not authentic Jsoup subtypes; scalar/collection/null semantics may diverge; wrapper identity may differ from DOM node identity; class-shutter/reflection behavior and mutation/clone/remove semantics need explicit evidence.
- **Allowed files:** new `docs/audits/task-r3-s0-jsoup-document-elements-selector-graph-011.md`, this overview and `docs/required/03-LEGADO-RUNTIME.md`. Source/test files are read-only evidence.
- **Forbidden:** production/upstream source, tests, Gradle/dependencies/workflows, database/schema, UI/Reader, adapters/fixes, builds/tests/CI/device/network/live-source execution, Stage-1 promotion and Task 027.
- **Acceptance:** exact dependency/source hashes and line-backed caller inventory; return-type/object-graph matrix for Document/Elements/Element/Response; selector mode, collection, traversal and mutation semantics; Task 006/008/010 evidence deduplicated; host gaps and dynamic/compiled unknowns explicit; docs-only diff in allowlist; no runtime parity claim.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### R3-S0-JSOUP-DOCUMENT-ELEMENTS-SELECTOR-GRAPH-011 result

- **Status:** COMPLETE — STATIC AUDIT ONLY.
- **Audit:** `docs/audits/task-r3-s0-jsoup-document-elements-selector-graph-011.md`, blob `aed85d02ce3e8f24b1ee9de9cea64fb8809f6d34`.
- **Confirmed:** pinned AnalyzeRule `getElement(s)` returns mode-dependent native objects; CSS preserves Jsoup `Elements`, XPath/JSON/regex/WebJs/JS do not share that return type. Upstream source compatibility and DOM tests exercise collection methods and live node/parent identity. Host `java.parseHtml` is an authentic Jsoup Document route, but host `java.getElement(s)` converts mode results into HTML-fragment shadow wrappers and loses native types, DOM identity/mutation continuity and the full Elements collection surface. XPath non-element and JSON values are stringified before wrapper construction.
- **Callers:** BookInfo init, BookList, BookChapterList, RssParserByRule and RssJsExtensions are inventoried in the audit. Task 006/008/010 evidence is cross-referenced without promotion or duplication.
- **Diff / validation:** documentation-only; no production, test, Gradle or workflow files changed; no build/test/CI/device/network/live-source execution. Static audit only.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 4.6 Runtime-3.0 Stage-0 registration — source replacement/deletion cleanup lifecycle

### R3-S0-SOURCE-REPLACEMENT-DELETION-CLEANUP-LIFECYCLE-012

- **Status:** REGISTERED / IN PROGRESS; read-only lifecycle caller/data-owner audit.
- **Registration HEAD:** `06e35a6cdc06ddb0182283ffe7aa9a20d3cd917d`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the lifecycle caller gap left by Task 026FF: trace source import/replacement/edit/disable/delete/re-add through runtime scope, JS globals/library, login state, source variables/KV/file cache, persistent/session cookies and shared-domain cookie state.
- **Scope:** pinned BookSource persistence/update/delete callers, BaseSource identity, CookieStore/CacheManager/SharedJsScope cleanup; compare host SourceCatalogActivity, FileBookSourceCatalog, BadcatReadingEngineFactory, RhinoSourceScriptRuntime.clearSourceState callers, login/KV/file/cookie stores and WebView/process cookie bridge.
- **Risks:** URL changes can alter identity/domain; one source deletion may affect another source sharing a domain; sourceId-scoped stores may diverge from upstream-global state; a cleanup method existing does not prove every mutation calls it; async cleanup can race stale writes; process-local state is not restart-durable evidence.
- **Allowed files:** new `docs/audits/task-r3-s0-source-replacement-deletion-cleanup-lifecycle-012.md`, this overview and `docs/required/03-LEGADO-RUNTIME.md`. Source/test files are read-only evidence.
- **Forbidden:** production/upstream source, tests, Gradle/modules/dependencies/workflows, DB/schema/data, UI/Reader, behavior fixes/adapters/migration, builds/tests/CI/device/network/live-source execution, Stage-1 promotion and Task 027.
- **Acceptance:** exact pinned/host blob hashes and line-backed lifecycle caller matrix; import/replace/disable/delete flows traced to cleanup or marked missing; same-domain multi-source side effects and synchronization/failure/durability limits explicit; Task 026FF/PoC-7d/§24.53 deduplicated; docs-only diff in allowlist; no runtime parity claim.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### R3-S0-SOURCE-REPLACEMENT-DELETION-CLEANUP-LIFECYCLE-012 result

- **Status:** COMPLETE — STATIC LIFECYCLE AUDIT ONLY. Audit: `docs/audits/task-r3-s0-source-replacement-deletion-cleanup-lifecycle-012.md`, blob `d3d57568de57ef0771bc422075e4db26f7bafbbf`.
- Pinned caller chain: source delete uses SourceHelp's Room transaction, shared-global-state removal, source-variable/login cache-key deletion and SourceConfig cleanup; enable/disable only changes the DAO flag; edit performs targeted explore/jsLib invalidation and has different same-URL versus changed-URL cleanup; import upsert does not invoke full cleanup. The inspected pinned delete/enable/import paths do not explicitly remove CookieStore state.
- Host caller chain: catalog replacement, changed enabled state and remove commit first, then fan out to chapter-cache and Rhino cleanup. The Rhino cleanup clears source runtime/login/KV/file/chapter state and the configured cookie domain. Host production wiring is present in both SourceCatalogActivity and BadcatReadingEngineFactory; cleanup failures retry only through a process-local pending-ID set.
- **Confirmed gaps:** host enable/disable and changed same-ID import clear more state than the inspected pinned paths; host lifecycle cleanup removes the whole effective-domain cookie bucket and can affect another same-domain source; no atomic old-source-ID→new-source-ID edit operation exists; pending cleanup has no durable restart recovery/startup reconciliation.
- Documentation-only. Existing lifecycle/cookie tests were inspected but not executed; no build/test/CI/device/network/live-source execution or runtime parity claim. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## 4.7 Runtime-3.0 Stage-0 registration — AnalyzeRule content and JS context

### R3-S0-ANALYZERULE-CONTENT-JS-CONTEXT-013

- **Status:** REGISTERED / IN PROGRESS; read-only pinned-source/host-boundary audit.
- **Registration HEAD:** `8570c33866ba55f47531e74ad354323f92736bb3`; branch `integration/legado-upstream-runtime`; fixed Legado pin `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** audit the stateful AnalyzeRule content, base/redirect context, string/list rule chaining, replacements, URL resolution, RuleData variables and JS binding/scope lifecycle beyond Task 010/011.
- **Scope:** pinned AnalyzeRule/RuleDataInterface/RuleData/RuleAnalyzer/SourceRule and parser paths/callers; compare host SourceDocument, selector runtime/dispatcher, rule adapters, Rhino bindings and current tests.
- **Risks:** do not equate SourceDocument with AnalyzeRule.content/ruleData; preserve Any?/nullable List/List<String>/Jsoup Elements/JXNode/JSON/arbitrary JS result distinctions; preserve baseUrl vs redirectUrl, replacement order, putMap and variable ownership; WebJs thread/coroutine behavior is separate from ordinary JS.
- **Allowed files:** new `docs/audits/task-r3-s0-analyzerule-content-js-context-013.md`, this overview and `docs/required/03-LEGADO-RUNTIME.md`. Source/test files are read-only evidence.
- **Forbidden:** production/upstream source, tests, Gradle/modules/dependencies/workflows, DB/schema/data, UI/Reader, fixes/adapters/migration, builds/tests/CI/device/network/live-source execution, Stage-1 promotion and Task 027.
- **Acceptance:** exact pinned/host hashes and line-backed caller matrix; overload/result/null/empty/URL behavior; JS binding and variable owner graph; host gaps and dynamic unknowns; Task 010/011/026FE deduplicated; docs-only allowlist diff; no runtime parity claim.
- **Gate:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### Task 012 post-review addendum (2026-11-30)

- A second pass found additional source-owned state not represented in the initial result: SourceLoginUiV2Activity persists form_<sourceId>_<field>, state_<sourceId> and login_<sourceId> in the separate badcat_legado_login_ui_v2 SharedPreferences file. clearSourceState and the manual clear-login action do not remove these keys; delete/re-add with the same sourceId can restore stale login UI state.
- DefaultProcessCookieBridge implements WebView-cookie invalidation and has direct unit/instrumentation coverage, but the inspected production lifecycle wiring only injects SharedPreferencesSourceCookieJar.clearDomain. RhinoSourceScriptRuntime.clearSourceState does not call DefaultProcessCookieBridge.invalidateDomain; WebView CookieManager cleanup is therefore not established by the lifecycle tests.
- SourceScriptFileCacheStore.clearSource ignores File.delete() results; RhinoSourceScriptRuntime.clearPhysicalSourceCache suppresses exceptions and ignores deleteRecursively() results. clearSourceState can therefore report success despite silent file deletion failures. SharedPreferences apply() is not a synchronous disk-commit acknowledgement.
- FileChapterContentCache.invalidateSource purges only entries with readable owner metadata. Current writes add that metadata only on the descriptor-revision indexed path; URL-keyed and other ownerless legacy entries remain outside source-wide purge (see existing chapter-cache purge audit).
- This is a documentation-only supplement to Task 012 audit blob 0a3c5049851451cf973b1bf5771147e1b5517416. Status remains COMPLETE — STATIC LIFECYCLE AUDIT ONLY; compatibility gaps remain open. No source/test/build/CI/device execution or runtime parity claim.


### R3-S0-ANALYZERULE-CONTENT-JS-CONTEXT-013 result

- **Status:** COMPLETE — STATIC AUDIT ONLY. Audit: `docs/audits/task-r3-s0-analyzerule-content-js-context-013.md`, blob `b09ccf62319227cef86d54ab31c11807b1202638`.
- **Confirmed:** upstream AnalyzeRule is a stateful per-rule object with arbitrary content, separate baseUrl/redirectUrl, RuleData, chapter, nextChapterUrl, batchContext, per-instance parser/script caches, local variables and coroutine context. Its string/list chain retains intermediate Any? values and has distinct nullable-list, empty-string, HTML-unescape and URL-resolution contracts.
- **Variable ownership:** upstream writes resolve chapter → book → ruleData → source; values below 10,000 characters use variableMap, larger values use owner-specific big-variable storage. Host @put/@get uses source-scoped KV only.
- **JS ABI:** upstream java=this AnalyzeRule and source=BaseSource, with live book/chapter/chapters/src/nextChapterUrl/rssArticle/fromBookInfo context. Host java is RhinoSafeSourceJavaExtensions, source is a separate RhinoSourceLoginExtensions; script bindings are string maps and results are normalized to strings/bounded arrays.
- **Callers:** BookInfo, BookList, BookChapterList, BookContent and RssParserByRule construction and stage transitions are inventoried. Host search/detail/TOC/content parser paths and stage-specific binding differences are mapped.
- **Confirmed gaps:** SourceDocument has one URL and string body rather than arbitrary content plus distinct base/redirect URLs; parser-specific adapters do not share the full AnalyzeRule state/context; chapter/book/ruleData variable owners, WebJS and batch context are not established in Host.
- **Validation:** documentation-only; no production/test/Gradle/workflow files changed; no build/test/CI/device/network/live-source execution. Existing tests were inspected as source evidence only.
- **Gate unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


## R3-PLATFORM-WEBVIEW-IMPLEMENT-014 — Android WebView 核心与书源交互浏览器实现

- **Status:** CORE IMPLEMENTATION MOSTLY COMPLETE / EXACT CODE-SHA CI QUEUED / NOT ACCEPTED；本任务只实现 WebView/浏览器/验证码平台宿主切片，不提升 Stage-0/Stage-1 总门禁，不宣称完整 Legado 兼容。
- **Registration HEAD:** `8570c33866ba55f47531e74ad354323f92736bb3`；branch `integration/legado-upstream-runtime`；fixed upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- **Goal:** 在不搬运 Legado UI、不暴露 Android 对象给 Rhino 的前提下，补齐 pinned WebView extraction、source browser、browser-await/refetch 与 image-CAPTCHA 的 typed HostPort；保留 `startBrowserAwait` 的 pinned `StrResponse` 返回 ABI；完成大部分实现与 focused tests 后才启动 GitHub Actions CI。
- **Upstream contract / dependency:** 复用 R3-S0-PLATFORM-WEBVIEW-VERIFY-005 与 `docs/audits/task-r3-s0-webview-verification-host-port-005.md` 的静态证据。覆盖 `webView`、`webViewGetSource`、`webViewGetOverrideUrl` 全部 overload；`startBrowser`、`startBrowserAwait`、`getVerificationCode`；并核对 `showBrowser` / `openUrl` 的 source caller，避免遗漏活跃入口。
- **Allowed files:** new typed contracts/Android host implementation/source browser and CAPTCHA Activity files under `app/src/main/java/app/badcat/client/`; `RhinoSafeSourceJavaExtensions.kt`; `RhinoSourceScriptRuntime.kt`; `BadcatSourceHttpGatewayFactory.kt`; `AndroidManifest.xml`; exact pinned `io.legado.app.help.http.StrResponse` ABI shim at `app/src/main/java/io/legado/app/help/http/StrResponse.kt` (only if required to preserve `startBrowserAwait` return ABI); focused runtime/HostPort/WebView tests under `app/src/test` and `app/src/androidTest`; this overview; new implementation audit note `docs/audits/task-r3-platform-webview-implementation-014.md`.
- **Required behavior:** source identity/type/tag; source headers and UA normalization; source-scoped CookieManager synchronization; HTTP(S)-only navigation and redirect policy; HTML or URL input; JS execution and HTML/source/override extraction; cache-first, delay and bounded timeout; UI-thread-only WebView lifecycle; pooled or explicitly owned instances; cancellation-safe destroy/release; browser result vs refetch distinction; serialized/single-flight interactive waits; explicit user cancel/timeout; separate image CAPTCHA result path; no Activity/WebView/Context/CookieManager/reflection object exposed to JS.
- **Compatibility rules:** preserve overload/default/null behavior from the pinned source; distinguish response from refetch; never fake success, silently return empty content for unavailable provider, or route WebView through ordinary HTTP; source UI suppression follows the pinned semantic boundary; all waits are off main thread and cancellable on runtime/activity destruction.
- **Tests / acceptance:** deterministic unit tests for overload mapping, input validation, URL policy, UA/header/cookie normalization, timeout/cancel/refetch/result-key behavior and missing-provider errors; Android instrumentation for actual WebView load/JS extraction, UI-thread release and cancellation cleanup; no live-source dependency for deterministic tests. Record exact source/test blob IDs and command results. Any Android instrumentation not run remains explicitly unverified.
- **Exclusions:** no broad Legado source import, no Legado Activity/dialog reuse, no Reader/UI redesign, no database/schema migration, no unrelated HTTP/Jsoup ABI changes, no Stage-1 promotion, no CI until most implementation and focused tests are ready.
- **Risks / stop conditions:** no safe source-specific CookieManager ownership; unbounded WebView resource use; inability to preserve redirect/refetch semantics; dynamic JS bridge widening; UI lock deadlock; branch/pin drift; any need to expand beyond allowlist. Stop and record evidence rather than adding permissive fallbacks.
- **Delivery gate:** implementation may be marked “核心大部分完成” only when typed HostPort, extraction, browser wait/refetch and CAPTCHA path are wired and focused tests exist. Then run exact-HEAD GitHub Actions; CI/build/test results are recorded separately and cannot promote full compatibility.

- **Implementation snapshot:** `ed2b1067881b987960a08cd224001f8a1e4f4b85`；后续 `4b5a6b0`、`a635ebf` 仅更新审计文档，未改动生产代码/测试代码。
- **Implemented:** typed extraction HostPort；WebView URL/HTML、JS、cache-first、delay、sourceRegex/override URL capture、redirect metadata、timeout/cancel/release；browser-await response/refetch；same-source/type/origin single-flight；browser/CAPTCHA serialized UI and result keys；source identity/type/header/UA/cookie transfer（Cookie header 多键逐项写入 WebView CookieManager）；context-scoped source UI suppression；pinned `StrResponse` return ABI。
- **Focused tests added:** unit tests for overloads, response ABI, redirect, CAPTCHA context, suppression, single-flight, retry-on-cancel and UI serialization; Android instrumentation for actual HTML/JS extraction, cookie sync, resource capture, override navigation and cancellation. **No test/build result is claimed yet.**
- **Current code-snapshot CI:** `Android debug build #5014 / 47461463263`; `Pinned upstream Room and model persistence contracts #346 / 47461463191`; `HtmlUnit SlotMap API 28 compatibility source PoC #332 / 47461463233`; exact CI trigger SHA `36684b84b3e167346d0d766a4363c69070931344`, with production/test code unchanged from `ed2b1067881b987960a08cd224001f8a1e4f4b85`; all queued at last check.
- **Stale CI cancellation:** latest queue audit found 144 queued/in-progress runs on superseded SHAs (49 HtmlUnit, 47 Room/model, 48 Android debug). Cancellation is **BLOCKED**: GitHub connector has no Actions write/cancel operation; authorized Ubuntu VM has no `gh` and no `GH_TOKEN`/`GITHUB_TOKEN`. No run is claimed cancelled. Exact run IDs/SHA/status evidence is in `docs/audits/task-r3-platform-webview-implementation-014.md`.
- **Next:** inspect the three current code-snapshot workflows and their exact jobs/logs/artifacts; keep the task NOT ACCEPTED until Android instrumentation and focused unit tests actually pass. Do not treat stale-run cancellation as completed.


## R3-CI-RUN-SCOPE-015 — GitHub Actions stale-run deduplication safety

- **Status:** REGISTERED / IN PROGRESS.
- **Registration HEAD:** `a17ce647980e31cf0aa1a7ffe692a2704c2e62a7`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** stop the Android build workflow's cancellation preflight from cancelling distinct Room/model and HtmlUnit workflows on the same branch; only cancel superseded runs of the same workflow, and treat a run that finishes between listing and cancellation as already terminal rather than failing the new build.
- **Evidence:** Android debug build run `47465499153` cancelled Room run `47465499156` and HtmlUnit run `47465499184` despite all three sharing the same exact commit `a17ce647980e31cf0aa1a7ffe692a2704c2e62a7`. Its log also records HTTP 409 for a run that completed after enumeration and failed the cancellation job.
- **Allowed files:** `.github/workflows/android-build.yml`; this overview; new audit note `docs/audits/task-r3-ci-run-scope-015.md`.
- **Required behavior:** filter candidates by branch, same workflow identity/name, superseded head SHA and queued/in-progress state; never cancel another workflow's independent validation; ignore only the race where GitHub reports the target is already completed; preserve exact-SHA evidence and fail on genuine authorization/API errors.
- **Acceptance:** static review of the workflow filter and race handling; exact commit's Android workflow proceeds beyond cancellation preflight; separate workflow runs on the same SHA are not cancelled; cancellation log records each target workflow/SHA and accepted/skipped/failed outcome.
- **Exclusions:** no changes to Android app/runtime source, no cancellation of unrelated workflow families, no rewriting historical CI evidence, no force-push or branch reset.


## R3-PLATFORM-WEBVIEW-INSTRUMENTATION-016 — Execute the real Badcat WebView Host instrumentation on API 28 and 35

- **Status:** REGISTERED / IN PROGRESS.
- **Registration base:** current branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** execute the existing `AndroidSourceWebViewHostInstrumentedTest` on actual API 28 and API 35 emulators. The existing Runtime-2.3 provider probe and RuleAnalyzer instrumentation are not substitutes for this host's own tests.
- **Evidence prompting task:** Android debug build #5024 on SHA `9d04093d63b6523d755dfdf201f8e2bf8ed0e694` succeeded and ran unit tests plus generic WebView provider probes, but the workflow did not invoke `AndroidSourceWebViewHostInstrumentedTest`.
- **Allowed files:** `.github/workflows/android-build.yml`; this overview only. Existing instrumented test source is read-only for this task.
- **Required behavior:** run the exact test class with Gradle instrumentation runner arguments on both API levels; preserve the existing provider probe and RuleAnalyzer instrumentation; collect connected Android test XML/HTML reports and emulator diagnostics; fail the job when the host test fails.
- **Acceptance:** API 28 and API 35 each report all tests in `AndroidSourceWebViewHostInstrumentedTest` passing on the exact workflow SHA; report files and device/provider versions are uploaded; no test is silently skipped.
- **Exclusions:** no production source edits, no UI redesign, no broad Legado compatibility claim, no replacement of host tests with provider-only probes, no unrelated workflow cleanup.


### R3-PLATFORM-WEBVIEW-IMPLEMENT-014 — follow-up status (2026-12-05)

- New code fixes: the WebView extraction timeout now includes waiting for the shared WebView mutex; a regression test covers a request expiring while queued. Cookie header parsing now rejects malformed/invalid pairs and more than 128 cookies; asynchronous CookieManager.setCookie rejection is propagated instead of silently loading without the requested source session.
- Instrumentation workflow: API 28 and API 35 emulator steps now run the exact AndroidSourceWebViewHostInstrumentedTest class via :app:connectedDebugAndroidTest, in addition to the existing provider probes. API 28/35 host instrumentation has not yet been verified passing.
- Latest known exact run before cookie follow-up: Android debug build #5028 / 47508273593 on SHA 938c0f3a2ae041fe9b5a630e8ecbed4fe47120f0; it had passed contract tests, authentic model tests, JS API inventory, dependency closure and Rhino artifact verification, then was compiling the G2d source group when last inspected. It is superseded by later cookie follow-up commits and is not evidence for the current HEAD.
- Current latest code SHA at follow-up: 1d9990135e362ad400eafb84048bad6fd29b4ef3 before this documentation/test-only commit. Android debug build #5033 / 47508627048 was in progress; Room/model #365 / 47508627133 queued; HtmlUnit #351 / 47508627043 in progress. Recheck exact HEAD and final jobs before claiming results.
- Open compatibility blockers: pinned JsExtensions.openUrl and all showBrowser overloads are absent from Badcat RhinoSafeSourceJavaExtensions; pinned SourceLoginJsExtensions.showBrowser is not wired; BottomWebViewDialog preload-JS and JSON config/bottom-sheet behavior has no equivalent in the current browser Activity. These are not marked complete.
- Stale CI cancellation: no cancellation action is exposed by the connected GitHub integration. Do not claim stale runs cancelled; preserve the explicit BLOCKED status in Task 014 audit.

## R3-PLATFORM-WEBVIEW-JS-API-017 — pinned openUrl/showBrowser and login-browser parity

- **Status:** REGISTERED / IN PROGRESS; implementation must preserve the pinned public JS ABI and the actual browser-dialog behavior, not just add same-named stubs.
- **Registration HEAD:** 448431987c899f251c033037c50124560d61d665; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** close the remaining WebView-facing JS entry points: `openUrl(String)`, `openUrl(String, String?)`, all four `showBrowser` overloads, and the login extension's `showBrowser` override. Preserve source identity/type, URL scheme behavior, source-navigation suppression, html input, preload-JS injection, JSON config semantics, browser bottom-sheet lifecycle and login bookType/customButtonKey context.
- **Upstream evidence:** pinned `JsExtensions.kt` lines 1239–1299; pinned `SourceLoginJsExtensions.kt` lines 64–83; pinned `BottomWebViewDialog.kt` preload-JS injection, JS bridge, WebViewPool release and Config data class. The current full-screen `SourceBrowserActivity` is not equivalent to this dialog.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`; `RhinoSafeSourceJavaExtensions.kt`; `RhinoSourceScriptRuntime.kt`; `SourceLoginSession.kt`; `app/src/main/java/app/badcat/client/SourceBrowserActivity.kt`; new Badcat-owned bottom-sheet browser host/dialog under `app/src/main/java/app/badcat/client/`; `app/src/main/AndroidManifest.xml` only if required; focused tests under `app/src/test/kotlin/app/badcat/client/runtime/` and `app/src/androidTest/kotlin/app/badcat/client/runtime/`; this overview; `docs/audits/task-r3-platform-webview-js-api-017.md`.
- **Required behavior:** exact overload/default/null mapping; openUrl allows only the pinned `legado://`/`yuedu://` import handoff and otherwise performs a Badcat-owned explicit URL confirmation/open flow with mimeType and source attribution; showBrowser uses a dialog/bottom-sheet host rather than silently substituting full-screen Activity; preload JS is injected at the correct document lifecycle point; parse and validate config fields while preserving nullable/default behavior; support the login extension's bookType and customButtonKey without exposing Android objects to Rhino; cancellation/dismissal releases WebView and returns no fabricated success; HTTP(S) navigation and source-scoped cookies remain enforced.
- **Tests / acceptance:** unit tests for every overload and argument/null/default mapping, source-navigation suppression, URL schemes/mime/source attribution, config parsing/limits/defaults, preload-JS injection order and login context; Android instrumentation for dialog presentation/dismissal, WebView load/JS bridge and release on API 28 and 35. No full parity claim if any pinned config/bridge behavior is intentionally unsupported.
- **Exclusions:** no Legado UI/Activity/dialog reuse; no Reader/UI redesign; no unrelated HTTP, database, model, cache or persistence changes; no Stage-1 promotion or full-runtime acceptance based on this slice.
- **Risks / stop conditions:** do not accept arbitrary JS bridge exposure, external URI auto-launch, config-driven unbounded layout dimensions, unsafe scheme navigation, or a full-screen-only fallback as equivalent. If pinned behavior cannot be represented safely, record a precise blocker instead of silently dropping the API.

### R3-PLATFORM-WEBVIEW-JS-API-017 — validation update at 9b5e624d8604ee3e93e0f196b452cb3515631205

- **Android Debug Build #5035 / run 47509658159: SUCCESS** on exact SHA 9b5e624d8604ee3e93e0f196b452cb3515631205. Both cancel-duplicates and assemble-debug jobs completed successfully.
- API 28 and API 35 each executed the explicit AndroidSourceWebViewHostInstrumentedTest class: log shows 5 tests started and 5 finished on each emulator; both Gradle invocations report BUILD SUCCESSFUL. This is host-test evidence, distinct from the earlier provider-probe suite and RuleAnalyzer instrumentation.
- Third-category unit suite completed and uploaded report artifact 15929205784; compiled host JVM ABI artifact 15928448136; debug APK artifact 15928802209 (artifact ZIP SHA-256 e172d6fb57bd7e3f7ff83a1029e7e6e5598aa521612cd092da45ab9bfc8d1dc9). The API 28/35 provider and RuleAnalyzer evidence artifacts were also uploaded.
- Independent exact-SHA workflows passed: Room/model persistence run 47509658175 and HtmlUnit SlotMap API 28 run 47509658210. Their success does not satisfy JS API parity.
- Live Pinshuzhai smoke report shows search, detail, TOC (1650 chapters), and chapter content all passed; it is a site/runtime smoke sample, not broad source compatibility acceptance.
- **Task 017 remains IN PROGRESS / NOT ACCEPTED.** The compiled bridge ABI still lacks pinned openUrl and showBrowser; the login extension is not wired to a browser host; the current browser UI is a full-screen Activity rather than the pinned bottom-sheet dialog. No API parity claim is permitted.
- **Stale CI cancellation remains BLOCKED.** The new run's own cancel-duplicates job succeeded, but no authorized Actions cancellation path is available; do not claim the historical stale queue was cleared.
- Next implementation slice: build a Badcat-owned browser-dialog host and typed request/config contracts from the pinned BottomWebViewDialog.Config; add preload-JS injection with safe main-frame resource handling; then connect the exact showBrowser overloads and login context. Implement openUrl separately with explicit confirmation and source attribution, preserving the pinned import-scheme handoff only after the Badcat source-import entry point is verified. Do not reuse Legado UI or silently route to full-screen Activity.


### R3-PLATFORM-WEBVIEW-JS-API-017 implementation slice 1 — typed Config contract

- Added a Badcat-owned nullable projection of the pinned BottomWebViewDialog.Config surface and strict JSON primitive decoding. Missing/null values remain null; unknown keys are ignored; malformed roots/types and out-of-range state, dimensions, ratios, cache modes, dim values and scale values fail closed.
- Added unit tests for null/default semantics, field mapping, unknown fields, malformed JSON, invalid primitive types and safety bounds.
- This is only the config-contract foundation. It is not yet connected to a browser dialog, does not implement preload JS, and does not close openUrl/showBrowser/login integration. The task remains NOT ACCEPTED.


### R3-PLATFORM-WEBVIEW-JS-API-017 — current exact-HEAD validation and config correction (2026-12-05)

- Re-read required workflow and runtime overview before continuing. Current branch HEAD at registration was `ebcda47535dd76e5d31c53094f11af29d7e802d4`.
- Android Debug Build #5037 / run `47512090449` on exact SHA `ebcda47535dd76e5d31c53094f11af29d7e802d4`: SUCCESS; `cancel-duplicates` and `assemble-debug` completed successfully. The job log shows the third-category tests and Android instrumentation/build steps completing. This validates only the code present at that SHA.
- Same-SHA Room/model run `47512090454` and HtmlUnit SlotMap API 28 run `47512090443`: SUCCESS; neither is evidence for JS API/dialog/login parity.
- Superseded Android Debug Build #5036 / run `47512033610` on `baf72f242f595b3f162b53329572b0cf531ec9dd`: confirmed CANCELLED. This cancellation statement applies only to that exact Android run.
- Config parser correction now aligns the nullable projection with pinned sentinels and percentage/ratio ranges; regression tests added. No test result is claimed for the correction until a CI run on its exact commit completes.
- Task 017 remains IN PROGRESS / NOT ACCEPTED. Missing implementation remains: Badcat-owned bottom-sheet dialog with Config application; correct preload-JS resource injection; exact `openUrl` and four `showBrowser` JS overloads; login extension browser callback carrying `bookType` and `customButtonKey`; explicit URL confirmation and verified import-scheme handoff.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 2 registered

- Registration base: `330ee1e8e6091d6829701322c49d74709041b0fe`; exact branch `integration/legado-upstream-runtime`; pinned Legado SHA unchanged.
- Next atomic slice: add a distinct typed `SourceBrowserDialogRequest` / `SourceBrowserDialogHostPort` for the pinned `showBrowser` and login browser arguments. Keep it separate from the existing verification/refetch `SourceBrowserRequest`; no Activity/WebView/Context object may cross the port.
- Planned fields: source identity/key/name/type, bookType, URL, nullable MIME/HTML/preload JS/config/customButtonKey, headers, cookies and user agent. Add bounds and null-preservation tests.
- This is registration only; bottom-sheet UI, preload resource interception, JS overloads and login callback remain NOT IMPLEMENTED. No CI until the complete implementation slice is ready.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 3 registered (2026-12-05)

- Added weak foreground Activity tracking in `BadcatApplication` and a Badcat-owned Material BottomSheetDialog WebView host. No Activity/WebView/Context object is passed to Rhino.
- Added the dialog host to the default Rhino runtime factory graph and Material Components dependency.
- This is a partial host implementation only. Public Rhino `openUrl` / `showBrowser` overloads and login extension are not yet connected. Preload behavior and Config application still require parity review and API 28/35 tests. Do not mark the task accepted.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 4

- Added Java bridge `openUrl` overloads with explicit source-attributed HTTP(S) confirmation; unsupported import/custom schemes fail closed until the Badcat receiver is verified.
- Added four Java `showBrowser` overloads connected to the typed bottom-sheet host. Login browser callback and full preload/config parity remain open.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 5

- Added login bridge `source.showBrowser` overload family and routed it through the same typed browser dialog host with source headers, cookies and user agent.
- Login request contract carries `bookType/customButtonKey`; current imperative login call site has not yet been wired to provide those values, so parity is still incomplete.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 6

- Added JVM ABI regression tests for the public Java-visible `openUrl` and `showBrowser` overload families. Login extension instances are now evaluation-scoped so callbacks do not retain stale evaluation context.
- Tests are pending execution; browser parity remains incomplete.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 7

- Hardened per-dialog preload isolation, CookieManager flush, dismissal continuation, MIME-aware URL confirmation, additional BottomSheetBehavior Config fields and height caps. Verification remains pending.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 8

- Login browser request metadata now includes source display name/type and reads optional `bookType/customButtonKey` from the active evaluation bindings. The login caller's end-to-end propagation remains to be verified.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 9

- Added AndroidX WebKit document-start injection for preload bootstrap when supported, retaining a page-start fallback for older WebView providers. Provider compatibility and actual execution ordering remain unverified pending API 28/35 instrumentation.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 11

- Added JVM callback contract tests for browser argument/source metadata mapping, URL confirmation, navigation suppression and login bookType/customButtonKey propagation. Execution remains pending.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation status recorded in commit `48827b153735155ea8415a63f7b5f1efb85214af` (code/test snapshot `58b301d4de32f818c2973e975b240cd7cc90b1cc`)

- Implemented Activity lifecycle host, Badcat-owned Material bottom-sheet WebView, typed request/confirmation callbacks, Java `openUrl/showBrowser` overloads, login `source.showBrowser` overloads, source metadata/cookie/header forwarding, document-start preload bootstrap and selected Config application. JVM ABI/callback tests have been added.
- No current-HEAD compile/test/instrumentation evidence exists. Import scheme handoff, login metadata end-to-end, network/POST preload parity, remaining Config semantics and API 28/35 instrumentation remain open. Task is IN PROGRESS / NOT ACCEPTED.


### R3-PLATFORM-WEBVIEW-JS-API-017 — 2026-12-05 continued implementation

- **Latest code snapshot:** `e565c880ae2900b250d5c86116a1f270cd387e7d`; task audit update: `bc822e8ca9c313d73eef90827896e19beeb3541f`.
- Applied additional pinned Config host behavior: responsive breakpoint, sheet width/max-width, expanded top corners, scroll-aware draggable behavior, long-press image save, and upstream nested-scroll disable semantics.
- Image save currently supports HTTP(S) via DownloadManager (forwards the URL's WebView cookies) and data-image via MediaStore on API 29+; custom folder picker and API 28 data-image saving remain divergent.
- Login UI v2 now passes `InvocationContext.bookType` into the runtime `bookType` binding for both render and action dispatch. The existing activity supplies no book context by default; the separate pinned imperative custom-button key path still has no proven Badcat caller.
- Config and login invocation regression tests were added but have not been run. No Gradle/JVM/API 28/35 validation or exact-HEAD CI is claimed.
- Import-scheme handoff, imperative login/custom-button caller parity, preload GET/POST/non-HTML/redirect behavior, remaining image-save parity and device/build verification remain open.
- **Status: IN PROGRESS / NOT ACCEPTED.**


## 2026-12-05 — WebView compatibility continuation

- Latest implementation commits: `9374aae98def81e26c2965d73c86efdab565b0eb` (WebView resource callback type + cookie ordering), `d89cf1b15b32276e141fb2a57aab70d9e0d7fcbc` (verified pinned book-source import handoff).
- `java.openUrl` now supports only the two verified Legado book-source import URI forms and retains explicit source attribution/confirmation. The Badcat source catalog receives the confirmed URI and reuses the bounded HTTP importer. Other import routes remain unsupported/fail-closed.
- **Current status remains NOT ACCEPTED.** The two latest code commits have not yet been built or tested. Exact-HEAD CI is pending. Remaining blockers are: true imperative login custom-button caller/context proof; pinned preload interception differential for GET/POST/non-HTML/redirects/cookies; complete Config differential; image folder picker and API 28 embedded-image parity; external URL/MIME differential; API 28/35 dialog instrumentation; exact-HEAD build and test evidence.


## 2026-12-05 — WebView core status correction

- Code snapshots: `9374aae98def81e26c2965d73c86efdab565b0eb`, `d89cf1b15b32276e141fb2a57aab70d9e0d7fcbc`, and `62297d4f1a62f2e87556e479480bfda3cbf35354`.
- Concrete fixes: intercepted resource delegation now passes the actual `WebResourceRequest`; initial WebView navigation waits for the CookieManager callback; `java.openUrl` supports only verified pinned book-source import URI routes with explicit confirmation and Badcat catalog handoff; WebView initial-scale/dim/max-size config application was corrected against pinned source.
- Parser unit tests are present but unexecuted. Exact-HEAD workflows were queued; no build/test/device pass is claimed.
- **Remaining WebView blockers:** (1) replace current document-start/late fallback preload behavior with the pinned main-frame GET HTML response interception semantics, preserving POST bypass, non-HTML/attachment bypass, redirect and Set-Cookie behavior; (2) add the pinned JS_INJECTION bridge behavior required by pages using java/source/cache callbacks; (3) implement and trace the imperative SourceCallBack custom-button caller so bookType and customButtonKey are real end-to-end values, not optional test bindings; (4) implement upstream image-folder selection and API 28 embedded-image saving; (5) complete bottom-sheet height/full-screen/config differential including behavior-driven height modes; (6) run API 28 and API 35 dialog instrumentation, JVM tests and exact-HEAD Android build, inspect logs/JUnit/artifacts, and perform real source login/import verification.
- **Status: IN PROGRESS / NOT ACCEPTED.** The phrase “WebView core complete” is not authorized until every blocker and acceptance gate above has evidence.


## 2026-12-05 — CI supersession handling

- Android debug build, HtmlUnit SlotMap API 28 PoC and pinned Room/model persistence workflows now use separate branch-scoped concurrency groups with `cancel-in-progress: true`. A newer push supersedes only the older queued/running run of the same workflow and branch; independent validation workflows are not cross-cancelled.
- This is cancellation policy only. Latest exact-HEAD workflows must still complete and their logs/JUnit/APK must be inspected; cancelled older snapshots are not validation evidence.


## 2026-12-05 — guarded stale CI cancellation

- The duplicate-cancellation workflow now waits for all three current-HEAD validation workflows to register, verifies old commits are ancestors of the current HEAD, and cancels only queued/in-progress runs of the same workflow on the same branch. It confirms cancellation through a follow-up status read. Completed/history runs and independent workflows are retained.


### R3-PLATFORM-WEBVIEW-JS-API-017 — implementation slice 15 (2026-12-05)

- Registered and implemented the first network-preload parity slice against pinned `BottomWebViewDialog.CustomWebViewClient`: main-frame interception, POST/data-HTML bypass, OkHttp request headers + WebView CookieManager cookie, redirect following, Set-Cookie propagation, HTML/XHTML/unknown-MIME eligibility, attachment bypass and one-time virtual script response.
- Added Android-free preload decision/MIME/HTML-insertion helpers and focused JVM tests.
- **Remaining:** full pinned `JS_INJECTION` JavaScript API and its Java/source/cache interfaces; real API 28/35 interception and provider tests; imperative login custom-button caller; image-folder picker and API 28 data-image save; remaining Config/external URL differential; exact-HEAD CI.
- **Status: IN PROGRESS / NOT ACCEPTED.** This slice is code, not a validation result.


### 2026-12-05 — Android CI duplicate-cleanup deadlock fix

- Android debug build concurrency is now unique per run so the cleanup job is not blocked behind the old run it must cancel. Cleanup verifies old SHA ancestry and confirms terminal cancellation before the build proceeds.
- Current WebView preload slice still awaits exact-HEAD Android debug, Room/model and HtmlUnit API 28 PoC results. No pass is inferred from queued/running jobs.


### 2026-12-05 — CI pending-state correction

- Duplicate cleanup now includes GitHub Actions `pending` runs as well as queued/in-progress runs. The previous exact-HEAD Android run `47519142587` was cancelled before build/test completion; no acceptance evidence was produced. Fresh exact-HEAD CI is required.


### 2026-12-05 — WebView compile correction

- Exact-HEAD Android unit-test step failed at Kotlin compilation on nullable height, Regex replacement overload, Rhino VarScope access, and suspend login browser launch. The diagnostic artifact classified this as non-retryable Gradle compilation failure, not transient dependency 429.
- Corrected these four source issues; next exact HEAD must rerun Android debug, Room/model and HtmlUnit API 28 workflows. No test pass is claimed for 160e.


### 2026-12-05 — unresponsive stale-run force-cancel fallback

- Normal cancellation of the 160e Android emulator run was accepted by GitHub but not confirmed within 60 seconds; the 632 Android cleanup job failed closed and skipped its build.
- Both cleanup workflows now use GitHub force-cancel as a fallback and still require a terminal status confirmation before declaring cleanup successful.


### R3-PLATFORM-WEBVIEW-JS-API-017 — exact HEAD recovery and JS bridge gap (2026-12-05)

- Current code branch before this audit update: `5255418a6565224ab9bfb44e625a58744d4d1c2c`; WebView task remains **IN PROGRESS / NOT ACCEPTED**.
- Pinned upstream comparison confirms that the WebView host must install randomized JavascriptInterface objects for `java`, `source`, `cache`, and basic orientation/close handling, plus inject the Promise-based `JS_INJECTION` result bridge. Badcat currently has corresponding safe Rhino-scope objects but has not wired them into the WebView dialog. A JS-only copy would be a false bridge and is prohibited.
- Registered next slice `WEBVIEW-JSBRIDGE-016` in the task audit; implementation must bind real source-scoped operations and preserve async result/error/cache semantics. Unsupported host APIs remain explicit blockers.
- Exact-HEAD CI snapshot `5255418a6565224ab9bfb44e625a58744d4d1c2c`: Room/model run `47520082029` passed; duplicate cleanup `47520081979` passed; HtmlUnit API 28 PoC `47520082003` was still in progress; Android debug run `47520081977` was still in progress but its Third-category unit-test step had failed. API 28 WebView provider instrumentation completed successfully, API 35 was still running. No Android build pass or WebView acceptance is claimed.
- While WebView remains incomplete, keep CI limited to Android debug, Room/model and HtmlUnit API 28 workflows on each implementation HEAD.
- Detailed source comparison, run/job IDs, remaining work and validation rules: `docs/audits/task-r3-platform-webview-js-api-017.md`.


### R3-PLATFORM-WEBVIEW-JS-API-017 — Android unit suite failure evidence (2026-12-05)

- Inspected Android run `47520081977` diagnostic artifact `15932728675` for exact SHA `5255418a6565224ab9bfb44e625a58744d4d1c2c`: `:app:testDebugUnitTest` ran 416 tests and reported 96 failures. Main/test Kotlin compilation succeeded; failures span Rhino runtime contracts, HTTP/ajax, login UI v2 scope/dispatch, crypto, source metadata/cache/selector and imported Nyasama source parsing. Retry policy correctly classified this as non-retryable Gradle test failure, not a dependency 429.
- API 28 CookieManager and WebView provider instrumentation steps completed successfully (emulator provider Chrome 69.0.3497.100); API 35 was still running. These successes do not supersede 96 JVM test failures.
- Next: retrieve JUnit/stack traces, cluster and repair the shared runtime regressions before further WebView bridge implementation/acceptance. No Android build or WebView pass is claimed.
- Detail and artifact/run IDs are recorded in `docs/audits/task-r3-platform-webview-js-api-017.md`.


### 2026-12-05 — WebView 修复优先级与 Bridge 阻断复核

- 当前按正常使用影响排序：闪退/白屏/页面打不开、书源搜索或解析失败、登录失败、正文加载失败、数据丢失、功能不可操作优先；罕见触发且不影响主要流程的小问题暂缓，不为此做大范围重构。
- 固定上游差分已确认 WebView 缺少真实的 java/source/cache/basic JavascriptInterface 注册及 Promise 异步结果回传，这是正常登录/浏览脚本的主要功能阻断。POST 与 data:text/html 预加载绕过已由现有策略和契约测试覆盖，不再重复登记为缺陷。
- 详细 API 清单、证据与下一代码切片见 docs/audits/task-r3-platform-webview-js-api-017.md。WebView 核心仍 IN PROGRESS / NOT ACCEPTED；本次为审计记录，不代表生产代码或验证已通过。


## 统一缺陷修复优先级（所有模块强制）

- **只修复影响正常使用的 Bug。** 优先处理正常使用时会导致闪退、白屏、页面打不开、书源搜索或解析失败、登录失败、正文无法加载、数据丢失，或导致主要功能无法操作的问题。
- **暂缓不影响使用的低频 Bug。** 对触发条件苛刻、正常使用基本遇不到、且不影响主要功能的问题，不投入当前修复主线；可简要登记，等主线完成或出现真实影响证据后再评估。
- **不扩大修复范围。** 不为难触发、无实际使用影响的小 Bug 引入大改动或重构。优先局部修复，保护原有功能、用户数据和兼容性。
- **例外。** 即使触发频率低，只要可能造成数据丢失、隐私/安全风险或不可恢复损害，仍按高优先级处理。
- **验收原则。** 以正常用户流程是否恢复为准；低优先级暂缓项不得阻塞主要功能交付，也不得将暂缓项写成已修复。


### 2026-12-05 — WebView 验证范围再次收紧（用户最新指令）

本节优先于本文件此前“Android debug / Room-model / HtmlUnit PoC”或“契约测试 / 生产编译 / Rhino 文件校验 / 固定上游源码验证”等旧验证范围记录。WebView 核心未完成期间只允许三项验证：
1. 契约测试：`:integration-contract:verifyPinnedLegadoRuntimeJar`、`:integration-contract:test`，以及 WebView bridge/Promise 定向契约测试。
2. 固定版本 Rhino 依赖校验：固定 Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`、Rhino `5.3.0-legado.4` JAR 大小/blob 哈希及 Gradle 实际解析版本。
3. 受限 Rhino 宿主测试：仅运行登记的 Rhino host surface、overload、JS ABI、source/cache/WebView bridge 定向 JVM 测试。

不再运行独立生产编译、Android Debug Build 全流程、API 28/35 仿真器矩阵、Room/model、HtmlUnit PoC、G2d 编译探针、全量第三类测试、真实书源扫描或其他验证。单元测试任务内部必要的 Kotlin 编译只是测试执行前置，不是独立生产编译验收。新增专用工作流 `.github/workflows/webview-rhino-focused-validation.yml`；旧 Android Debug Build 自动触发已从该分支移除。

旧范围在途 run（SHA `e725f98509cffa677ae4222c0d47ed39405dd35a`，最后检查均为 in_progress）：Android Debug Build `47529601201`、HtmlUnit PoC `47529601186`、Room/model `47529601193`。专用工作流会在新提交上请求取消这些过时/不再允许的活动 run，并查询确认终态；未确认前保留为 pending，不记作取消成功。WebView 仍 IN PROGRESS / NOT ACCEPTED。


## 2026-12-05 — WebView Bridge late-call lifecycle correction

- Task: WEBVIEW-JSBRIDGE-016; starting HEAD b9aa51cbeddfff0c8e894b130ee4ad6288645326; upstream pin remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Source review found that WebView could have synchronous Java/source/cache interface calls already queued when the dialog dismissed. Those methods did not consistently check the per-dialog active flag; late calls could still write source variables/login info or mutate cache. An async request coroutine could also start dispatch after deactivation.
- Updated the per-dialog gate to be shared by Java/source/cache/basic interfaces. Closed Java/source/cache calls now fail closed, orientation/close callbacks are ignored after closure, and async dispatch checks the gate before executing. Added a targeted JVM regression test for late source/login/cache mutations and basic callbacks.
- No changes to unrelated WebView APIs or data ownership. Validation remains strictly limited to contract tests, fixed-version Rhino dependency verification and restricted Rhino host/bridge tests.
- Exact-HEAD CI is pending; this change does not mark WebView accepted.


## 2026-12-05 — WebView inherited JsExtensions API coverage

- Pinned WebJsExtensions inherits the annotated JsExtensions JavaScript surface. The previous Badcat bridge exposed only its local network/cookie/string subset, omitting inherited source-page helpers for Base64/hex, time/URI/HTML formatting, Chinese conversion, import/cache/download, WebView UA, file/archive reads, chapter-title conversion, UUID and Android ID.
- Added source-scoped delegation for inherited helpers backed by RhinoSafeSourceJavaExtensions, retaining the per-dialog active gate. Added explicit UnsupportedOperationException for pinned video playback and reader/theme config APIs that have no genuine Badcat host provider; no fake values are returned. Batch-only cacheContent keeps its explicit no-context failure.
- Added WebView API ABI/contract tests to the focused workflow. Only the three user-authorized validation categories remain enabled. Exact-HEAD CI is pending; this is partial API coverage, not WebView acceptance.

## 2026-12-05 — WebView run(code) scope isolation and ABI alignment

- The exact-HEAD focused run for a843c40dd8644a4c003a5655dadb3380c1586412 succeeded for all three allowed validation types: contract tests, fixed-version Rhino dependency verification and restricted Rhino host/WebView bridge tests. The focused report artifact was uploaded.
- WebView run(code) previously reused the full persistent source-rule Rhino scope. It now runs in a fresh per-dialog ScriptBindings scope containing only java/source/cache/cookie/baseUrl; book/chapter/result and sourceApi bindings are not inherited. Callback invocation uses the callback function's own scope.
- Aligned WebView ABI details: getStringList returns a List shape; cacheContent accepts Any?; cacheFile overloads are explicit annotated methods. Expanded ABI checks to cover the full pinned Java WebView method inventory.
- Added a regression test for run-scope isolation. Only the three user-authorized validation categories remain enabled. The new exact-HEAD CI is pending; WebView remains IN PROGRESS / NOT ACCEPTED.

## 2026-12-05 — WebView follow-up correction

- a843c40 focused validation passed all three authorized types. Follow-up commit 855c7bf3 introduced the isolated run-scope change and ABI alignment; its test placement and cacheContent parameter type are corrected in the next commit. Do not treat 855c7bf3 as accepted.
- Exact-HEAD focused validation is pending on the corrected commit. Scope remains contract tests, fixed-version Rhino dependency verification and restricted Rhino host/WebView bridge tests only.

## 2026-12-05 — focused CI supersession

- Updated focused workflow concurrency to branch-level cancellation and added prior focused workflow runs to the same-branch superseded-run cleanup. Old exact-SHA focused runs are retired when a newer commit supersedes them.
- Intermediate runs 47532328784 and 47532387193 are superseded and are not acceptance evidence. The next run on the updated workflow is the only validation candidate for its exact HEAD.
- Only the three user-authorized validation categories remain enabled.

## 2026-12-05 — WebView preload navigation state correction

- The focused run for bd35729c7e6514f74c62b5b1242f67dd60408f89 passed contract tests, fixed Rhino dependency verification and restricted Rhino/WebView bridge tests.
- Corrected jsInjected lifecycle to reset on every main-frame navigation, including POST and data:text/html pass-through, matching pinned BottomWebViewDialog. This prevents a later document from skipping the bridge preload after a form/data navigation.
- Added the preload-policy regression test to the restricted focused WebView host tests. New exact-HEAD CI pending; overall WebView remains IN PROGRESS / NOT ACCEPTED.

## 2026-12-05 — focused workflow command correction

- Run 47533112057 passed contract tests and fixed-version Rhino dependency verification, but the restricted host/WebView test command failed before execution because the workflow passed a literal backslash as a Gradle task. This is a workflow formatting error; no restricted host test result is claimed for af055898.
- Fixed the shell continuation and expanded the preload state regression to cover GET, POST and data:text/html main-frame navigation. New exact-HEAD focused CI pending.

## 2026-12-05 — WebView navigation handoff

- Run 47533325837 passed contract tests and fixed Rhino dependency verification but failed app Kotlin compilation because the new preload-reset helper import was missing. The restricted host tests did not execute.
- Fixed the import and connected top-level non-HTTP navigation to the existing user-confirmation flow. Valid Legado/Yuedu book-source import URIs route to SourceCatalogActivity; intent:// links are parsed only after confirmation; javascript/file/content/chrome schemes are blocked; about/data/blob remain in WebView.
- Added navigation-scheme policy tests. New exact-HEAD focused CI pending.

## 2026-12-05 — navigation policy control-flow correction

- Corrected an invalid Kotlin return label in the external-navigation policy. Invalid external URL requests now remain blocked; valid ones launch the confirmation flow. The intermediate ae4cd17f commit is superseded and is not acceptance evidence.
- The next exact-HEAD focused run covers the complete preload-reset and navigation policy changes.

## 2026-12-05 — navigation test placement correction

- Corrected the navigation-policy test placement so it is part of SourceWebViewPreloadPolicyTest. Fixed intent:// MIME handling to preserve the parsed data URI when a MIME type is supplied.
- Intermediate 98873ea7 is superseded and not acceptance evidence; the next exact-HEAD focused run is the validation candidate.

## 2026-12-05 — navigation coroutine import correction

- Added the missing kotlinx.coroutines.launch import required by the external-navigation confirmation coroutine. The intermediate 7b0a1d8b commit is superseded; the next exact-HEAD focused run is the validation candidate.

### 2026-12-06 — WebView partial upConfig interaction-state fix

- Fixed scrollNoDraggable and longClickSaveImg persistence across partial upConfig updates by applying merged dialog configuration rather than the latest partial payload/default.
- Added a targeted merge regression test and included SourceBrowserDialogConfigTest in the restricted focused workflow. Exact-HEAD focused validation is pending; scope remains only contract tests, fixed Rhino dependency verification and restricted Rhino host/bridge tests. WebView remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — WebView inherited rule-context API slice

- Added source-scoped WebView bridge methods setContent(content[, baseUrl]) and setBaseUrl(baseUrl), backed by RhinoSafeSourceJavaExtensions live rule content/base URL state rather than no-op placeholders.
- Added a regression test proving subsequent selector evaluation observes the updated content/base URL, and ABI arity assertions. These tests are included in the restricted focused workflow.
- Exact-HEAD validation is pending after the documentation update. Only contract tests, fixed-version Rhino dependency verification and restricted Rhino host/bridge tests are allowed.
- Remaining inherited WebView blockers: setRedirectUrl and RssJsExtensions UI operations searchBook/addBook/showPhoto/open need genuine host ports. WebView remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 全部阻断缺口整批收口登记

- 起始 HEAD：`02bbdabb68fc67cac3bbfa4fab3b34545b1d613c`；固定 Legado SHA：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 以审计文档 `docs/audits/task-r3-platform-webview-js-api-017.md` 的 WEBVIEW-CORE-018 登记为唯一范围。一次性处理继承 API/ABI、WebChromeClient、Cookie 双向同步、主文档 preload 响应保真与限额、Dialog 生命周期、run 安全语义上下文、方向和 partial upConfig 差异。
- WEBVIEW-JSBRIDGE-017 的 setContent/setBaseUrl 已在起始 HEAD，不重复计为本任务新改动。
- 唯一允许验证：integration-contract 契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主/JS ABI/source-cache/WebView 定向 JVM 测试。生产编译、完整 Android Debug Build、设备矩阵、PoC、全量套件和真实书源扫描继续暂停。
- 为避免整批实现前的中间提交触发 CI，专用 workflow 暂改为仅 workflow_dispatch；全部实现与定向测试完成后再手动提交一次最终 exact-HEAD 验证。
- 状态：REGISTERED / IN PROGRESS / NOT ACCEPTED；尚未修改生产代码，尚未启动 CI。


## 2026-12-06 — WEBVIEW-CORE-018 整批实施进度

- 代码批次已覆盖继承 API/ABI、Rss UI 宿主 provider、WebChromeClient 全屏媒体、Cookie 会话差异回写、preload HTTP 响应保真与限额/取消、Dialog 生命周期、隔离 Rhino 安全上下文和 responsive partial upConfig。
- 增加对应定向回归测试；专用 workflow 保持仅手动触发，并补入 SourceWebViewCookieHeaderTest。
- 固定上游 SHA：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 验证尚未运行；当前不代表已通过 CI 或设备验证。唯一允许验证仍为 integration-contract 契约测试、固定 Rhino 依赖验证、受限 Rhino 宿主/JS ABI/source-cache/WebView JVM 定向测试。
- 已知兼容边界：Android CookieManager 为进程级共享模型，沿用上游域级 CookieStore；book/chapter 只从调用方提供的 JSON binding 安全注入；java.get 的 DOMParser facade 覆盖常用操作但不等于完整 Jsoup；WebChromeClient 与系统 Cookie 生命周期没有设备验证。
- 状态：IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。不得提前宣称 WebView 核心完成。


## 2026-12-06 — WEBVIEW-CORE-018 RSS 路由与兼容性复核补充

- `open("rss")` 补齐固定上游的 startHtml 静态/JS 处理、singleUrl 外部链接确认和 RSS 阅读历史/收藏记录行为；JS startHtml 使用受限 Rhino run scope，不暴露 Android 对象。
- 所有 RSS/书源 DAO 查找与阅读记录写入切换到 IO，Activity 路由留在 Main。
- `getString(rule, unescape)` 改用与上游一致的 Apache Commons HTML4 unescape。
- Cookie 异步导航 seed 回调增加 teardown guard。
- 验证尚未运行；状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — WebView core 最终复核准备验证

- RSS startHtml 静态/JS 路由、阅读历史记录、外链确认已补齐；Room 查询/写入在 IO，界面跳转在 Main。
- `java.get(url)` facade 补齐常用 response/DOM 查询链；解析基于 DOMParser，仍不宣称完整 Jsoup 等价。
- 专用 workflow 仅执行三类授权验证：integration-contract 契约、固定 Rhino 工件/解析版本、受限 Rhino host + WebView bridge 定向 JVM 测试。没有生产 APK 构建、全量 Debug Build 或设备矩阵。
- 尚未运行验证；保持 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — WebView Cookie baseline 并发一致性

- WebView 并发导航/网络回调可能竞争同一 URL 的 Cookie baseline。现以共享 map 锁原子捕获首份 source/WebView Cookie 快照，避免后续回调覆盖初始值。
- 新增并发 JVM 回归测试；尚未执行 CI，WebView 核心仍未验收。


## 2026-12-06 — 登录 WebView 规则上下文差分修复

- 登录 WebView 的受限 Rhino run scope 补齐与普通书源 WebView 一致的 `rule`、`book`、`chapter` JSON 快照；对象使用无原型 Rhino NativeObject 转换，不扩张 Android/Java 反射权限。
- 新增 JVM 测试验证嵌套 book 属性、数组、chapter、rule/page/key 上下文。
- 尚未执行授权 CI；状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — 历史 WebView 定向验证失败归档

- 历史 run `47565744661`（SHA `1d037a777ee8e14f05a5418dbf4cf88a8cbfba78`）在定向测试编译前置阶段失败，原因为 JS facade 的 `setBaseUrl` 返回类型错误；后续实现已改为返回传入的 URL 字符串，fluent 语义由 JS Proxy 维持。
- 该结果不代表当前 HEAD；当前代码与新增测试仍待同一 exact HEAD 的三类授权验证。


## 2026-12-06 — WebView 继承搜索参数兼容修复

- 修复 `SourceBrowserDialogHostPort.searchBook` 参数链：Rhino bridge 现在传递原始 `bookType`，Android 搜索 host 根据类型保留小说/漫画/综合分类，不再固定使用小说。
- 新增定向测试以非默认漫画类型验证参数透传。
- 尚未运行 CI；状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — WebView 继承 UI 路由阻断复核

- 固定上游 RSS `open("rss")` / `open("sort")` 路由在当前 host 仍明确不支持；项目尚无原生 RSS 阅读/分类 UI provider，不能把搜索页或普通网页伪装成等价功能。
- 浮动视频播放 `isFloat=true` 仍无 provider；普通播放仅转交外部播放器。
- 这些是未完成的继承 UI 功能，不得记为兼容通过；当前仍 NOT ACCEPTED。


## 2026-12-06 — WebView focused validation selection and remaining host gaps

- Focused manual workflow now includes `SourceLoginSessionTest` and `SourceWebViewInteractionCoordinatorTest` in addition to the registered Rhino/WebView bridge suites. This is test-selection coverage only; neither suite has yet been run on the final exact HEAD.
- Re-audit confirms `open("rss")` / `open("sort")` and floating video playback (`isFloat=true`) are still explicitly unsupported by the current Badcat host. These remain genuine WebView inherited-API blockers, not completed features.
- Workflow remains `workflow_dispatch` only; no CI was started. WebView remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 browser verification cookie-flight fix preregistration

- Registered `WEBVIEW-CORE-018-BROWSER-COOKIE-FLIGHT-001` in the WebView audit. The browser verification single-flight follower currently receives `Refetch` without the owner's updated Cookie header, which can race the owner's later source-cookie persistence and cause a stale-cookie retry.
- Added `app/src/main/java/app/badcat/client/runtime/SourceWebViewInteractionCoordinator.kt` to the task's allowed files; regression coverage stays in the already-authorized `SourceWebViewInteractionCoordinatorTest`.
- This is an in-progress code correction only. No CI started; only the three previously authorized validation categories remain permitted.


## 2026-12-06 — WEBVIEW-CORE-018 browser verification Cookie handoff implementation

- Implemented `WEBVIEW-CORE-018-BROWSER-COOKIE-FLIGHT-001`: single-flight completion now carries the successful owner's Cookie header to same-source/origin followers, whose `Refetch` result preserves that header for source-cookie persistence before retry.
- Added a regression assertion for the exact Cookie header in `SourceWebViewInteractionCoordinatorTest`.
- Commits: implementation `76227a3a71ea8bf1ab0f8b4f395dca4561dd78fc`; test `23326ab0d20895dd90b9b4c5dc2cafb36d1e7e9b`.
- Test has not run; no CI started. Exact-HEAD validation remains pending; WebView remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 BookSource RSS-route fallback correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-BOOKSOURCE-RSS-ROUTE-FALLBACK-001`; registered after rechecking pinned `RssJsExtensions.open`.
- In the pinned implementation, `rss` and `sort` require a resolvable `RssSource`; when no RSS source exists, the upstream route returns without launching UI. Badcat's current BookSource-only host incorrectly throws for these routes.
- Registered a narrow correction in `SourceBrowserDialogHost.kt` and `SourceWebViewHostPort.kt`, with `SourceBrowserApiContractTest.kt` coverage. This matches the no-RssSource fallback only; it does not add RSS product features or claim RSS UI compatibility.
- No RSS/video/TTS product UI or storage is authorized by this slice. Floating/native video remains outside the Badcat book-source product boundary and must remain an explicit unsupported capability, not be simulated by an external player.
- **Start HEAD:** `015ccc5bcd9cfdd5b78b06e8a4bf4964a8050f7d`; preregistration audit commit: `5462930800f8976efdf090ab6440228e9cdea50c`.
- No production code or tests changed yet; no test or CI run started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 BookSource RSS-route fallback implementation

- Implemented `WEBVIEW-CORE-018-BOOKSOURCE-RSS-ROUTE-FALLBACK-001` at source/test HEAD `5da634559957a3036152b5941da0745eff215774`.
- In the pinned source, `RssJsExtensions.open("rss"/"sort")` returns when neither the optional origin nor current source resolves to `RssSource`. Badcat's BookSource-scoped host now follows that branch before Activity lookup instead of throwing an unconditional unsupported-operation exception.
- Added a pure route predicate and regression assertions for `rss`, `sort`, case normalization, and supported BookSource routes. Test not run.
- No RSS product UI/data/parser was added. Floating/native video remains outside the Badcat book-source product boundary and is not claimed as compatible.
- Commits: implementation/predicate `16edc78093f6af50f1b274f30dc7a1a873d65b47`; host `12185f61369400c796dd194812d7cb9393933161`; stale exception removal `a75043a085c026155b4e64f5d85c93beaf408a73`; test `5da634559957a3036152b5941da0745eff215774`.
- No tests or CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending one authorized exact-HEAD focused validation.


## 2026-12-06 — WEBVIEW-CORE-018 final source review checkpoint (validation still pending)

- **Code/test snapshot:** `5da634559957a3036152b5941da0745eff215774`; documentation review started from branch HEAD `51971acf09a2258759377545407c05f14e6d244e`.
- Rechecked the current BookSource WebView host, typed HostPort, JS bridge, Android WebView host, preload policy, and registered ABI/contract/Cookie/lifecycle test selections. The BookSource-specific `search`, `login`, and `explore` routes are backed by Badcat UI; `searchBook`, `addBook`, and `showPhoto` have real host implementations. The `rss`/`sort` missing-RssSource branch now matches the pinned early-return behavior.
- Product-boundary exclusions remain explicit: no RSS source model/database/reader/sort UI and no native/floating video player are added. These are not silently reported as supported. `openVideoPlayer(isFloat=true)` remains unsupported; non-floating external-player launch is only a fallback, not pinned native video-player parity.
- The focused workflow remains `workflow_dispatch` only and contains the three registered validation categories: integration-contract tests; fixed Rhino artifact/version verification; restricted Rhino/WebView JVM tests. It does not run production APK builds or a device matrix.
- Historical evidence: run `47560006827` succeeded on exact SHA `02bbdabb68fc67cac3bbfa4fab3b34545b1d613c`; that SHA is 120 commits behind the current code/test snapshot and is not current acceptance evidence. Run `47565744661` failed on older SHA `1d037a777ee8e14f05a5418dbf4cf88a8cbfba78`; it is also not current evidence.
- Current exact-head check found no `workflow_dispatch` run for the current snapshot and no active run to cancel. No test or CI was started in this review. The available GitHub integration in this session can inspect Actions but does not expose a workflow-dispatch operation, so the final exact-head run is still pending.
- **Status:** IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED. No APK, device, or full Legado compatibility acceptance is claimed.


## 2026-12-06 — WEBVIEW-CORE-018 WebView Cookie root-scope correction preregistration

- Registered `WEBVIEW-CORE-018-WEBVIEW-COOKIE-ROOT-SCOPE-001` from HEAD `e6f510ec31b402de9742d7b46ce300a390bab5fe`.
- Pinned Legado `CookieManager.applyToWebView` normalizes to `NetworkUtils.getBaseUrl(url)` (scheme + authority) before calling Android CookieManager. Badcat currently passes the full page URL, which can cause Android's default cookie path to restrict login cookies to a deep directory.
- Allowed changes are limited to `AndroidSourceWebViewCookieSync.kt`, `SourceWebViewCookieHeaderTest.kt`, this overview and the WebView audit. The fix must preserve scheme/host/non-default port, remove path/query/fragment, and reject invalid URLs.
- No implementation/test/CI has run for this slice yet. Only the existing three-category focused workflow is authorized after the complete WebView batch; WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 WebView Cookie origin-root correction implementation

- Fixed the CookieManager import scope to match pinned Legado `NetworkUtils.getBaseUrl` / `CookieManager.applyToWebView`: source CookieStore name/value pairs are now installed against scheme + authority at origin root, not the deep login page path. This prevents Android's default-path rule from silently limiting a source login cookie to `/login/... ` instead of the whole origin.
- The helper strips the optional `@js:` wrapper case-insensitively, preserves scheme/host/non-default port, and drops path/query/fragment; invalid and non-HTTP URLs fail before CookieManager writes.
- Implementation/test snapshot: `71ddd07388fa02d24475e0ae301b05439e3942ac`. Commits: preregistration audit `df324f424301f36b0d3b14c9b5d585a575610a8b`; preregistration overview `6a1b5c99eea0b637e2f0d86090ad1e4b409419ad`; implementation `b46bb4718e782e31e54d05bf38dd374f64ad452e`; case-insensitive wrapper handling `d0d0ed949e185bc49cdc5c9384377ffee0fe53a2`; tests `a1b6f51cd85f04385ccd68cace1153ae6cce159a` and `71ddd07388fa02d24475e0ae301b05439e3942ac`.
- Tests have not run; no CI/build/device validation started. Only the pre-authorized three-category focused workflow remains allowed after all WebView code review is complete. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 explicit explore URL route correction preregistration

- Registered `WEBVIEW-CORE-018-EXPLORE-ROUTE-URL-001` from HEAD `30373e673e0bb06de1388e03768c902b485b3ec8`.
- Pinned `RssJsExtensions.open("explore", url, title, origin)` passes the supplied explore URL and title to the discovery page, resolving the source from origin or the current BookSource. Badcat currently discards that URL and uses the source's configured default explore URL through aggregate discovery, so custom/category routes can show unrelated results.
- The registered correction keeps the existing Badcat search/discovery screen and adds a typed explicit-URL engine path through `SourceExploreService` using `ruleExplore`; it does not import Legado UI. It also preserves the pinned explicit-route behavior when `enabledExplore` is false.
- Allowed paths are the existing WebView host/search screen, engine interface/adapter/explore service, the two existing integration-contract test files, and these two tracking documents. No CI until the whole WebView batch is complete.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- Scope clarification for `WEBVIEW-CORE-018-EXPLORE-ROUTE-URL-001`: resolve `origin` when it matches an enabled BookSource; otherwise fall back to the current source identity passed by the WebView bridge. A blank explicit URL is an upstream no-op. Only the `enabledExplore` gate is bypassed for this explicit JS route; disabled sources and unsafe URLs remain rejected.

- Test-scope amendment: use the existing `SourceBrowserApiContractTest` (already in the authorized focused workflow) to verify exact-origin resolution with current-source fallback and explicit explore operation selection; no workflow test-category expansion.


## 2026-12-06 — WEBVIEW-CORE-018 explicit explore URL route implementation

- Implemented `open("explore", url, title, origin)` as a true single-source custom discovery route in the existing Badcat search screen. Blank URL returns without navigation; nonblank URL/title are passed through unchanged, and the requested origin source ID is used when resolvable, otherwise the current BookSource ID is used.
- Added `ReadingEngine.exploreAtUrl` and a `SourceReadingEngine` implementation that sends the exact URL through the existing bounded `SourceExploreService` and `ruleExplore` parser, including page template expansion. The explicit upstream route bypasses only `enabledExplore`; source enabled-state and request safety checks remain.
- Added tests for service behavior with `enabledExplore=false`, exact engine URL/page/rule routing, and pure UI source-resolution/operation selection. Existing focused workflow already includes the app contract suite and integration-contract module tests.
- Implementation/test snapshot: `0808f2eb2d3efcfd09156dfd5725734c8150f56d`. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED; tests and CI have not run.


## 2026-12-06 — Historical WebView/RSS status reconciliation

- The earlier historical notes at lines 927, 942, 950 and 961 describing an implemented RSS UI provider / complete `open("rss")` route are **not current implementation evidence** and are superseded by the exact current source review. The current branch contains no RSS source model/DAO or RSS reader/sort Activity/provider; the current BookSource-scoped `SourceBrowserDialogHost` does not implement those product screens.
- Current behavior is intentionally narrower: for a BookSource context with no resolvable upstream `RssSource`, `rss` and `sort` return before Activity lookup, matching the pinned `RssJsExtensions.open` no-RssSource branch. This is not RSS feature compatibility. Do not report RSS UI as implemented.
- `setRedirectUrl`, `searchBook`, `addBook`, `showPhoto`, and the BookSource `search/login/explore` routes are present in the current source; the stale earlier blocker note must not be read as saying these current implementations are absent.
- `WebChromeClient.onShowCustomView/onHideCustomView` handles fullscreen custom WebView content only. It is not equivalent to the separate upstream `openVideoPlayer(isFloat=true)` media player, which remains unsupported/outside this BookSource WebView slice.


## 2026-12-06 — WEBVIEW-CORE-018 legacy WebView login route correction preregistration

- Registered `WEBVIEW-CORE-018-LOGIN-ROUTE-LEGACY-WEBVIEW-001` from HEAD `fbb98655b5c52c80f85a695cb98c33ec356971ee`.
- Pinned `open("login")` routes v2/login forms to SourceLoginActivity and legacy URL login to WebViewLoginFragment. Badcat currently always launches its Login UI v2 Activity, so non-v2 URL login sources are rejected.
- The registered fix preserves the existing V2 flow and reuses Badcat's existing SourceBrowserActivity for legacy WebView login URLs, carrying the source's header/login-header, cookie jar and user agent. Legacy declarative login forms are explicitly not part of this WebView slice and must not be misrouted.
- Allowed files: existing `SourceBrowserDialogHost.kt`, existing `SourceBrowserApiContractTest.kt`, this overview and the WebView audit. No CI until all WebView work is complete.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 legacy WebView login route implementation

- `open("login")` now preserves pinned BookSource resolution semantics: blank origin selects the current source; nonblank origin must resolve by exact source ID. Login UI v2 remains on the existing V2 activity.
- Legacy sources with a WebView login URL and no legacy form now use the existing Badcat `SourceBrowserActivity` through the typed `AndroidSourceWebViewHost`, with safe URL resolution, source headers, stored login headers, source Cookie jar and User-Agent. This fixes the previous behavior that sent every source to the V2-only activity.
- Old non-v2 declarative login forms are explicitly detected and reported as a separate unsupported login UI capability; no false WebView/V2 fallback is claimed.
- Added contract tests for source resolution and route classification. Implementation/test snapshot: `91eaa596630df58ae0d7ce59dc3ba41bec3bd8ae`. Tests and CI have not run; WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 showPhoto source-session propagation preregistration

- Registered `WEBVIEW-CORE-018-SHOW-PHOTO-SOURCE-SESSION-001` from HEAD `b484fbeea6e687e052b1bbc57b515caf6203f3a9`.
- Pinned `PhotoDialog(src, sourceOrigin)` uses source-origin-aware image loading. Badcat's current WebView photo dialog omits source headers/login headers/Cookies/User-Agent, so authenticated source images can fail.
- The registered fix keeps the existing Badcat dialog and adds bounded source request context plus root-scoped Cookie seeding before image navigation. A pure helper is tested in the existing focused app contract suite.
- Allowed files: existing `SourceBrowserDialogHost.kt`, existing `SourceBrowserApiContractTest.kt`, this overview and the WebView audit. No new UI or image stack.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

- Static review corrected the legacy login Cookie-header merge before validation: it now uses the bounded Cookie pair parser and a dedicated non-persistent merge helper (login header overrides same-name jar values). Regression test added. Snapshot `910298ae96ab748e9bec536fcad6a5a06f016477`; tests remain unrun and no CI started.


## 2026-12-06 — WEBVIEW-CORE-018 showPhoto source-session implementation

- Existing Badcat photo dialog now obtains the BookSource and stored login headers on IO, derives a bounded request context, seeds the source Cookie pairs into WebView CookieManager at origin root, and only then loads the image with filtered source headers and the source User-Agent. The dialog still uses the existing UI and destroys its WebView on dismissal.
- Added contract tests for source/login header precedence, Cookie pair merge, default User-Agent and oversized User-Agent fallback.
- Implementation/test snapshot: `c72ba695d3396b4c587700a0d924eb2385954a18`. Tests and CI have not run; WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

- Static review replaced the login/photo metadata lookups from `BadcatReadingEngineFactory.create().sources()` with `FileBookSourceCatalog.all()` on IO. This avoids constructing and registering a new Rhino runtime merely to read source metadata on each open. Correction snapshot `1c5cc4b503e005caab0ccffc7cdda5323c46dec7`; tests remain unrun.


## 2026-12-06 — WEBVIEW-CORE-018 connectAwait timeout ABI correction preregistration

- Registered `WEBVIEW-CORE-018-CONNECT-AWAIT-TIMEOUT-INT-001` from HEAD `c2d13701d578c2eadfdea98ef470ae0dcefeab37`.
- Pinned `connectAwait` parses timeout as Int; Badcat currently accepts Long. The correction is limited to the dispatch parser and its existing bridge JVM test, widening to Long only after Int parsing.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 connectAwait timeout ABI implementation

- Corrected `connectAwait` timeout parsing to the pinned Int range before widening to the transport's Long type. Added a regression for valid Int and out-of-range input.
- Implementation/test snapshot: `12085d5ba03bd4c79db4d19936d4f6b5420bf50e`. Test not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 setRedirectUrl return-value compatibility preregistration

- Registered `WEBVIEW-CORE-018-SET-REDIRECT-URL-RETURN-001` from HEAD `5eb750b4456dcd7ca3d370b7a4135efb2437ec1e`.
- Pinned `setRedirectUrl` returns the resolved URL; the current injected Proxy incorrectly returns the chainable `javaApi` object for this method. The registered fix separates it from the chainable `setContent`/`setBaseUrl` methods.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 setRedirectUrl return-value implementation

- Separated `setRedirectUrl` from the chainable `setContent`/`setBaseUrl` Proxy branch so it returns the actual resolved URL value. Added a focused injected-script contract assertion.
- Implementation/test snapshot: `17a9635d4d8442f24b6c5dedadf0c92fd4a648db`. Test not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 basic JS page-start lifecycle preregistration

- Registered `WEBVIEW-CORE-018-BASIC-JS-PAGE-START-001` from HEAD `b1029a1e99b53b7e2391becc2fafb15275516f84`.
- Pinned WebView evaluates `basicJs` in `onPageStarted`; Badcat currently only injects the bridge through the intercepted GET document. The registered fix adds the upstream basic helpers on every page start so POST/data navigations still have `window.close` and orientation lock/unlock.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 basic JS page-start lifecycle implementation

- Added a basic-only script that captures the randomized native basic interface and installs orientation lock/unlock plus `window.close`. `SourceBrowserDialogHost` now evaluates it from `onPageStarted` for every navigation while the bridge is active, matching pinned lifecycle on POST/data pages as well as GET.
- Added a focused generated-script contract test. Implementation/test snapshot: `c44d9e46ec7e8e25c678fb032a9ec3234f96e8d7`. Test not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 source WebView session-cookie reset preregistration

- Registered `WEBVIEW-CORE-018-SESSION-COOKIE-RESET-001` from HEAD `8babdaefedf59bea460c80ef6468b4add5592a86`.
- Pinned Legado clears WebView session cookies before seeding the current source Cookie header. Badcat currently skips cookie seeding when the header is empty and never clears old session cookies, allowing stale process cookies to leak into a new source WebView session.
- The registered fix covers new extraction/browser sessions only. The active photo dialog must not clear cookies because it shares the current source session. No CookieManager partitioning is introduced.
- No code/tests/CI changed for this slice yet. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 source session CookieManager reset implementation

- New extraction WebViews, interactive bottom-sheet browser sessions, and standalone SourceBrowserActivity sessions now clear old WebView session cookies before seeding the current source Cookie header; the clear occurs even when the header is empty.
- Cookie preparation is ordered and callback-driven. Added fake-port tests for clear → seed → navigate, empty-cookie clear, and seed failure. Photo preview intentionally reuses the active session and does not clear process cookies.
- Implementation/test snapshot: `b3348229a440e0c976fd12d2154d49f8adf6b5f6`. Tests not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

- Extended the Cookie reset fake-port suite to cover asynchronous clear completion and fail-closed behavior when clear throws. Latest test snapshot: `6d27bf497c4a0975985d9b1e4be4398070a92bb6`; still unrun.


## 2026-12-06 — WEBVIEW-CORE-018 AnalyzeRule facade return compatibility

- Registered task slice `WEBVIEW-CORE-018-ANALYZERULE-FACADE-RETURN-001` in `docs/audits/task-r3-platform-webview-js-api-017.md` from start HEAD `7b7043d25f0715d9cdc9d530601cb35b8111d1b9`.
- Confirmed current bridge defect: the typed source-scoped `RhinoSourceAnalyzeRuleFacade` exists and exposes selector/URL continuation methods, but Android's `@JavascriptInterface` methods currently discard it and return the original content/base URL; injected JS then returns `javaApi` rather than the live facade. This breaks chained AnalyzeRule calls after `setContent`/`setBaseUrl`.
- Allowed scope remains the existing bridge, its focused JVM tests, the facade compatibility test, this overview and the task audit. No UI/runtime architecture expansion; no CI until the WebView batch review is complete.
- Status: REGISTERED; implementation not started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-CORE-018 AnalyzeRule facade return compatibility implementation

- Native WebView `setContent`/`setBaseUrl` now return the live source-scoped `RhinoSourceAnalyzeRuleFacade`; the injected Proxy returns that object rather than the original `javaApi` proxy. `setRedirectUrl` remains a resolved URL value.
- Added generated-script/bridge assertions and facade tests for content, selector string/list, element/list, URL extraction and identity-preserving chaining.
- Implementation/test snapshot: `0d8e742d674fb821a4b22cda7bcd4deaf75f3f2e`. Tests remain unrun; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- **AnalyzeRule ABI test-scope amendment:** added the existing `SourceBrowserApiAbiTest.kt` to the registered facade-return task's allowlist. Its old primitive/String-only assertion encoded the previous JS Proxy workaround and must now assert the supported Java-object return contract for `setContent/setBaseUrl`, preserving String return for `setRedirectUrl`. Scope amendment commit: `adc79581b023262bd821123b25f35d8049a5f6b0`.


- Updated the existing WebView ABI guard after the facade-return change: it now expects the explicitly annotated `RhinoSourceAnalyzeRuleFacade` from `setContent/setBaseUrl`, keeps `setRedirectUrl` as String, and checks that the JS Proxy returns the facade directly. Test snapshot `014a02f7559cd2f6fef19b50b94980d27e9c8609`; not run, no CI started.

- Tightened the ABI guard to assert both generated `setContent` overloads return the facade object. Latest test snapshot `b5abbf06127e23abaedacabdb4e3fc1e0e4fe60a`; not run, no CI started.


- **AnalyzeRule returned-object safety amendment:** static review found that the new facade's own methods are annotated, but raw element/list objects returned from it are not Java Bridge annotated, and retained facade references lack a teardown guard. Registered an in-scope correction to add Badcat-owned annotated element/list wrappers and propagate the active-session guard through nested results. Added `RhinoSafeSourceJavaExtensions.kt` to the allowed production files; no new UI/dependencies or validation categories. Audit amendment commit: `3074167f0c2ed58f14a8f943c00091679a871804`.


### AnalyzeRule nested JavaScript facade and lifecycle guard

- Added explicitly annotated Badcat-owned element/list wrapper objects for `getElement/getElements`, including safe text/HTML/attribute/selection/navigation/list operations. Nested results and arrays remain wrapped; raw unannotated parser objects no longer cross the JavaScript bridge.
- The returned AnalyzeRule facade and nested wrappers inherit the dialog's active guard; saved references now reject calls after bridge teardown.
- Implementation/test snapshot: `b9d6dbb192bbeb18f9ac87d93ac99dd58223b091`. Tests not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- **JavaScript string-list return amendment:** registered a correction for `java.getStringList` and returned AnalyzeRule `getStringList`: raw Java `List` return values are not native JS arrays through the Android Java Bridge. The existing Gson dependency will serialize at the native boundary and the injected Proxy will decode to JS arrays while preserving null/empty. Scope stays within existing bridge/facade/ABI tests. Audit amendment: `621bd696ea1d8892a4ef43f9e5679fed3f79975f`.


### WebView getStringList JavaScript array compatibility

- Native `java.getStringList` and the returned AnalyzeRule facade now serialize list results as JSON strings. The injected Proxy decodes them to native JavaScript arrays, preserving null and empty-list values. Typed internal host contracts remain Kotlin lists.
- ABI and generated-script/facade regression tests updated. Implementation/test snapshot: `87e1187e6cc3128a5937045b15d70508bad34c0e`. Tests not run; no CI started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- **Element `.toArray()` bridge correction registered:** Java arrays are not a supported Java-to-JavaScript return type in Android's Java Bridge. The annotated element/list wrappers will return bounded JSON index strings; the injected JS Proxy will map indices through guarded `get(index)` calls to native JS arrays of wrapped elements. No new files or validation categories.


### WEBVIEW-CORE-018 element/list JavaScript array adapter implementation

- AnalyzeRule facade calls now wrap returned element and element-list objects in JavaScript Proxies. Native `toArray()` JSON index strings are decoded and mapped through guarded `get(index)` bridge methods into native JavaScript arrays; nested results and iteration remain wrapped.
- Added generated-script contract assertions for index decoding, nested element/list wrapping and iterator adaptation. Implementation/test HEAD: `4c3e4f7aa5f89154b83404e18e0b491de34f9c86`.
- Tests remain unrun; no CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 pinned source-object API parity review

- Reviewed the pinned Legado BaseSource and RssJsExtensions `@JavascriptInterface` surface against Badcat's source/java adapters at HEAD `64018a1941ec6d6779491e5074116147ed20bdb7`. The annotated source login/session, key-value, cookie and URL methods, and the annotated RSS Java helper/UI/AnalyzeRule methods are represented. Unannotated upstream methods were not incorrectly promoted to WebView JS API.
- Source inspection only; no tests or CI run. Continue with inherited synchronous helper ABI and request/lifecycle review. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 preregistration

- **Task ID:** `WEBVIEW-CORE-018-SYNC-JAVA-ABI-002`; **status:** REGISTERED.
- **Start HEAD:** `d037fa5f7ba0c47875c0bd375023dc3a47b0fe5a`; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Goal:** exact annotated WebView synchronous ABI comparison for `WebJsExtensions` and inherited `RssJsExtensions`; check each exposed method's name, overload/arity, nullability, default arguments, parameter coercion, return type, exception behavior and actual caller usage. Separate WebView Java Bridge API from Rhino-only extension methods and typed AnalyzeRule facade methods.
- **Initial confirmed discrepancy:** Badcat's native Java interface annotates `getStringList(rule, content, isUrl)` and `getString(rule, content, isUrl)`; pinned `RssJsExtensions` defines these overloads without `@JavascriptInterface`. The annotated upstream `getString(rule, unescape)` overload is distinct. The local ABI test currently treats the three-argument overloads as part of WebView ABI, so its expected surface must be checked against actual upstream reflection semantics before editing production code.
- **Other candidate ABI differences to verify:** upstream `ajax` returns nullable `String?` while local bridge contracts currently require non-null `String`; upstream helper passes nullable `rule` through to AnalyzeRule, while local adapters coerce nullable rule strings to empty strings in some methods. Confirm behavior at the full call chain before deciding if these are real behavior deltas or only type-level differences.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`; `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt` only if required by confirmed behavior; `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt`; `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; this overview; `docs/audits/task-r3-platform-webview-js-api-017.md`.
- **Acceptance:** generated exact annotated method/overload matrix against the pinned sources; no unannotated upstream methods accidentally counted as upstream WebView API; preserve nullable/default/return/error semantics; contract tests assert exact annotated ABI and distinguish facade-only methods; review all callers before narrowing/removing any local bridge surface.
- **Exclusions:** no CI/build/device run until the current full WebView review batch is complete; no unrelated runtime/reader/UI/data changes; no claim of WebView completion from reflection-only coverage.
- **Validation policy:** source and reflection contract review first; after batch review, only authorized contract tests, production build, Rhino file check and fixed upstream source check. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 result

- Compared inherited `WebJsExtensions → RssJsExtensions → JsExtensions` annotated methods at fixed upstream SHA with Badcat's WebView bridge.
- Initial selector-overload correction was based on RssJsExtensions alone and is superseded: pinned WebJsExtensions explicitly annotates its three-argument getStringList and getString overrides. The current implementation restores both JavaScript bridge annotations and preserves null for null/empty getStringList rules.
- Updated ABI tests to assert both the expected annotated arity and non-exposure of the unannotated overloads. Code/test HEAD: `1395e6b2de7d8669e21af62602c18b6f82f45d69`.
- Tests/build/CI not run; exact ABI test is pending. Continue nullability/return semantics and full request/caller review. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WEBVIEW-CORE-018 nullable ajax and AnalyzeRule list semantics

- Implemented nullable ajax return propagation through the synchronous JavaScript bridge. The async ajaxAwait path applies upstream .toString() semantics, so null becomes the literal string "null" before caching; request failures continue to return upstream-style stack-trace text.
- Mirrored the pinned nullable Kotlin return declaration for timeFormatUTC.
- AnalyzeRule facade getStringList now preserves upstream null for null/empty rule input and preserves [] for a valid rule with no matches.
- Added focused regression tests for nullable ajax callbacks/bridge dispatch and selector-list null/empty semantics. Test code is authored but not run.
- **Unresolved transport caveat:** production SourceHttpResponse.body remains non-nullable; BadcatReadingEngineFactory's sourceAjax path therefore cannot currently surface an absent HTTP body as null. Keep the nullable ABI correction distinct from complete production null-body parity.
- Code/test snapshot: b596585987294228712a33fb20f4e0ade98522b2. No CI/build started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WebView selector ABI source-review correction

- Re-read the fixed WebJsExtensions source, not only its RssJsExtensions parent: the subclass explicitly annotates getStringList(rule, content, isUrl) and getString(rule, content, isUrl). The earlier omission is corrected in code and in SourceBrowserApiAbiTest.
- The selector-list bridge now preserves null for null/empty rules; valid no-match selectors remain [].
- Current code/test snapshot: b833face8ad8d6fd2c6cb8c3777712c65cbb02aa. SourceBrowserApiAbiTest now compares the complete local annotated method/arity map for exact equality with the pinned upstream map. Tests remain unrun; no CI/build started. WebView core remains IN PROGRESS / NOT ACCEPTED.

## 2026-12-06 — WebView nullable ABI and page-to-Rhino boundary correction

- Preserved nullable ajax success bodies across synchronous bridge, async dispatch and memory-cache handoff; transport failures remain error-stack text.
- Matched nullable timeFormatUTC Kotlin contracts and AnalyzeRule getStringList null/empty behavior (null versus valid no-match []).
- Removed the page-callable, non-upstream window.run(code) entry point that evaluated page-provided code in the persistent Rhino source scope. Removed its dispatch route, evaluator callback from browser-host open contract, and unused Rhino run-scope factory.
- Reasserted the pinned WebView selector ABI: the three-argument getStringList/getString helpers are not JavaScript-interface methods; the typed AnalyzeRule facade remains available.
- Regression tests have been authored for these cases. Source and caller review only; tests/CI/build/device checks remain unrun. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WEBVIEW-CORE-018-REQUEST-DISPATCH-001 registered

- Start HEAD: aac5a5843b2a0de22df101449d2f6825a5275a85. Fixed Legado pin unchanged.
- Scope: exact parity review of WebJsExtensions.request / JS_INJECTION dispatch versus Badcat's request, dispatch, and result-cache path, including run, ajaxAwait coercion, getStringAwait null rules, HTTP header parsing, error propagation, cancellation and source-scope isolation.
- The earlier review found run missing locally; pinned run calls AnalyzeRule.evalJS in its source-bound context. It must not be implemented by exposing a raw Rhino engine/scope to WebView JavaScript.
- Allowed files and acceptance are registered in task-r3-platform-webview-js-api-017.md.
- No tests/CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### Selector ABI correction

- Fixed-source recheck of WebJsExtensions.kt at SHA 330e606c4d57e08adc056ff8ab7a4132c784da9 confirms the three-argument getStringList and getString overloads are explicitly annotated at lines 209–216. These subclass declarations are part of the WebView Java API.
- The earlier review incorrectly considered only the inherited RssJsExtensions declarations. The native bridge annotations and ABI test expectations have been restored to the pinned WebJsExtensions contract: getStringList(3), getString(2,3).
- The temporary selector-removal change is superseded. Contract tests remain unrun.

### 2026-12-06 — WEBVIEW-CORE-018-REQUEST-DISPATCH-001 implementation review

- Restored the upstream window.run(code) Promise wrapper, with the raw native request method still hidden. run evaluates compiled code in a fresh ScriptBindings child of the active source scope, reusing the source shared-global handle and current request coroutine context. It exposes only the source-safe java/source/cache/cookie facades; it does not pass a Rhino scope or Android object to page JavaScript.
- Added bounded JSON-to-Rhino conversion for optional bookJson/chapterJson snapshots (size, depth and node-count limits).
- Matched ajaxAwait timeout parsing and null-to-"null" stringification, getStringAwait null/empty rule behavior, six-slot request argument projection, upstream empty-header fallback, and upstream error fallback messages.
- Added focused tests for source-scoped run, injected window.run, invalid timeout, null rule, malformed header fallback, and selector/bridge null semantics. Tests remain authored but unrun.
- **Remaining boundaries:** current SourceScriptRuntime callers have not been verified to supply real book/chapter snapshots; only explicit JSON bindings populate those context objects. Production SourceHttpResponse.body is still non-nullable, so absent HTTP body parity remains unproven.
- Current code/test snapshot: d36050caf1c75beaccedcbd6e1ec88fcdb88f271. No tests/CI/build/device run. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WEBVIEW-CORE-018-PRELOAD-COMPAT-001 registered

- Start HEAD: bdcee77344fe9555a4ca4fc7e8f76f80a51d40df. Fixed upstream SHA unchanged.
- Scope: source-browser preload injection, headless/malformed HTML, CSP response headers, navigation schemes that bypass injection, redirect/base handling, MIME/attachment rules, and teardown.
- Initial source comparison found headless HTML receives no preload script locally, transformed responses preserve CSP headers unlike pinned upstream, and top-level about/data/blob schemes bypass the preload path.
- Allowed files and acceptance are registered in task-r3-platform-webview-js-api-017.md. No tests/CI/build/device validation started.

### 2026-12-06 — WEBVIEW-CORE-018-PRELOAD-COMPAT-001 implementation review

- Headless or malformed HTML now receives the preload script before document content; normal head insertion remains unchanged.
- CSP response headers are stripped only when the HTML body is transformed, preventing strict script-src policies from blocking the injected bridge script.
- about:, data: and blob: navigations now go through external confirmation rather than silently loading without the preload wrapper. javascript:, file:, content: and chrome: remain blocked.
- Focused regression tests were added but not run.
- Remaining review item: POST documents and interception/body-size failures can still fall back to a normal WebView load without the injected wrapper, matching upstream POST behavior but requiring a final fail-open/security decision.
- Code snapshot before this docs update: b7c6aacdf6e84985b01a7feb9fae3ab9536d6c0e. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WEBVIEW-CORE-018 return-type adapter corrections

- java.connect now returns the pinned response string instead of a Java response facade; the richer facade remains internal to Rhino.
- setContent accepts Any?/Object and still returns the restricted, lifecycle-guarded AnalyzeRule facade.
- java.head now serializes headers using the pinned OkHttp namesAndValues JSON layout, preserving repeated values.
- Tests cover the connect return type, setContent parameter type and head JSON serialization. Tests remain unrun.
- Code snapshot before this docs update: 067f022291fbab4279a81434a63203b66be15cbc. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView ABI, request, and preload fail-closed review update

- Pinned WebJsExtensions selector declarations and return types are rechecked: connect String, setContent Any?, head namesAndValues JSON, setRedirectUrl URL?, getStringList(3), getString(2,3). One-argument get remains source key/value access; HTTP GET uses the two-/three-argument overloads.
- request dispatch now uses the active source-scoped child bindings for run in both runtime entry paths. window.run is retained for pinned compatibility; native request remains hidden behind the injected proxy. ajaxAwait null stringification, null-rule getStringAwait, invalid-header fallback, and async head JSON shape are aligned.
- java.ajax now preserves non-2xx response bodies and original transport causes; no forced 15-second default remains. SourceHttpResponse now distinguishes absent and empty entities with bodyPresent; ajax and Rhino StrResponse preserve null while Jsoup get/post return empty strings.
- Source bridge activation is fail-closed for uninstrumented main-frame documents: POST/pass-through and failed interception remain viewable but native source capabilities stay inactive until the preload script is served. Basic close/orientation setup is separately active and deletes its own randomized interface.
- Regression tests have been authored for these contracts, but no tests/CI/build/device validation has run. Cross-origin iframe isolation for Android addJavascriptInterface remains an explicit security boundary. Pinned JsExtensions get/head/post use an unsafe TLS socket factory, while the local source transport retains platform certificate validation as a deliberate security hardening; this can reject legacy sources with invalid certificates. WEBVIEW-CORE-018 stays IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView ABI return adapters and facade state

- Confirmed pinned WebJsExtensions exposes top-level getStringList; its JSON-string adapter is decoded by the injected Proxy both on java and on the returned AnalyzeRule facade. The raw request dispatcher remains hidden.
- Added explicit JavaScript bridge overloads for facade getStringList/setContent and shared current-content state across earlier facade instances.
- Corrected connect to return the upstream response string, setContent to accept Any?/Object, setRedirectUrl to URL?, and head JSON to the pinned OkHttp namesAndValues layout.
- Added config duplicate-forwarding behavior and focused regression/ABI assertions. No tests/CI/build/device validation run.
- Code snapshot before this docs update: 6155bafbedffda4f277dc5787895c8d41de044c7. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView preload fallback review disposition

- POST form navigations intentionally pass through because the WebView interception API does not provide the POST body; pinned Legado does the same.
- The 8 MiB document cap and network-interception fallback remain for rare large-page/network-difference cases. They are documented and deferred under the normal-use-only bug priority rather than risking memory spikes or breaking WebView fallback.
- about:/data:/blob: now require external confirmation instead of silently loading without preload. Standard HTTP(S), redirects, cookies and GET/POST flows remain.
- PRELOAD-COMPAT-001 source review is complete; validation still pending. Code snapshot before this docs update: 8a450ffa05b1c82a7b44f167c9b7fd316e9ef9e5.

### 2026-12-06 — AnalyzeRule facade and timeout parity

- The safe AnalyzeRule facade now exposes pinned getString/getStringList overload semantics, including Boolean unescape, explicit content and three-argument URL resolution. Previously returned facades share current content.
- timeFormatUTC already used pinned SimpleTimeZone/SimpleDateFormat semantics; tests now cover offset and invalid-pattern behavior.
- ajaxAwait preserves nullable Long timeout/default transport behavior; synchronous ajax errors flow through the upstream-style error string instead of being rejected by an outer guard.
- Added ABI and regression assertions. Validation remains pending; no CI/build/device run. Code snapshot before this docs update: f56f4ae6f1b17f1a740da79d2cf6d344bc8879f7.

### 2026-12-06 — WebView focused CI evidence #25/#26

- #25 / Run ID `47560006827` / SHA `02bbdabb68fc67cac3bbfa4fab3b34545b1d613c`: contract tests, Rhino dependency/artifact check, and restricted Rhino/WebView tests all succeeded on that exact SHA.
- #26 / Run ID `47565744661` / SHA `1d037a777ee8e14f05a5418dbf4cf88a8cbfba78`: contract tests and Rhino dependency check succeeded; restricted tests failed at app test-compilation prerequisite. Compiler log showed Rhino scope/type mismatches, stale bridge return-type mismatches and unresolved upstream app symbols. This is a historical failure on an older SHA; subsequent commits changed affected sources.
- Current HEAD `193bf9492d6eb154787efbf10b7a4f3357e9f04f` has no attached workflow run. Neither historical result transfers to current HEAD. No new CI was started.

### 2026-12-06 — WEBVIEW-CORE-018-FRAME-CAPABILITY-001 registered

- Start HEAD: `b4b6b4660dd180f5015f421b31828a0d8a5ff224`.
- Android addJavascriptInterface is frame-wide; randomized names and main-frame preload activation alone do not prevent cross-origin iframe calls.
- Registered a capability-token gate for every annotated native bridge method while preserving the synchronous page-facing Legado API through injected wrappers. Scope, allowed files and acceptance are in task-r3-platform-webview-js-api-017.md.
- No code/tests/CI changed in this registration. WebView core remains IN PROGRESS / NOT ACCEPTED.



### 2026-12-06 — FRAME-CAPABILITY-001 negative-test alignment

- Updated WebView bridge JVM tests to use the per-dialog capability argument and assert rejection of wrong capabilities before source/cache/UI side effects, valid-capability behavior, and rejection after teardown.
- Updated Java ABI checks to account for the hidden capability parameter while preserving the original page-facing Legado arities through the injected Proxy.
- Production implementation was not changed in this slice. Tests remain unrun; WebView core remains IN PROGRESS / NOT ACCEPTED pending completion of the full review and the three master-approved exact-HEAD validations.
- Detailed evidence: `docs/audits/task-r3-platform-webview-js-api-017.md`.

### 2026-12-06 — WebView frame capability and TLS policy review

- Source-level review confirms all annotated Java/source/cache/basic bridge methods validate a per-dialog capability token; host wiring shares the token across interfaces, keeps source capabilities disabled until preload is served, and disables/removes interfaces on teardown. The token stays in injected-script closures and is not assigned to page globals/DOM attributes.
- Negative tests now cover wrong-token rejection before side effects, valid-token operation, and teardown rejection; tests remain unrun and cross-origin iframe behavior remains unverified on a device.
- Pinned Legado JsExtensions.get/head/post uses SSLHelper.unsafeSSLSocketFactory; Badcat intentionally retains platform TLS certificate validation in the shared OkHttp source transport. This can reject legacy sources with invalid certificates. Keep strict TLS rather than globally weakening certificate checks; exact upstream TLS parity is a documented security divergence. A future compatibility option, if needed, must be per-source opt-in.
- Detailed source evidence and disposition: docs/audits/task-r3-platform-webview-js-api-017.md. WebView core remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView extraction request-dispatch regression coverage

- Added focused fake-executor coverage for webViewAwait and webViewGetSourceAwait, including source identity, HTML/URL/JavaScript, cacheFirst, sourceRegex, delayMillis, returned body and the 60-second delay bound.
- Tests are authored but not run. No production code changed. Detailed evidence is in docs/audits/task-r3-platform-webview-js-api-017.md.

### 2026-12-06 — FRAME-CAPABILITY-001 constant-time cache token fix

- SourceBrowserCacheJavascriptInterface now uses the shared MessageDigest.isEqual capability verifier, matching the Java/source/basic interfaces. Re-read confirms no direct token String equality remains in the native bridge.
- Existing negative tests cover invalid token, valid token and teardown behavior; tests remain unrun. WebView core remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView frame capability source audit snapshot

- Code snapshot: `81ee7d7994ae4505c1d6b2ee375f0dff91c512fe`.
- All 94 annotated Java/source/cache/basic native interface methods now require a per-dialog capability as their first argument and validate it with a constant-time comparison plus the dialog active flag.
- The host supplies one shared capability to all four interfaces. Injected main-frame wrappers add it to synchronous methods, Promise dispatch, result-cache access and basic close/orientation calls. The token stays in script closures and is not published as a window property or DOM attribute.
- Returned AnalyzeRule/element/list objects keep their separate lifecycle guards; the token is only required for the top-level native interfaces.
- Static source audit and regression tests are authored; no current-HEAD CI, tests, build or device validation has run. Cross-origin iframe behavior remains device-unverified; same-origin scripts remain trusted.
- Strict platform TLS validation is retained as a deliberate security divergence from pinned Legado's trust-all TLS methods. WebView core remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — WebView inherited reader/theme getter contract correction

- getThemeMode now uses pinned Legado enum strings for Badcat's supported light/dark modes ("1"/"2"). getThemeConfig now emits the pinned ThemeConfig.Config field names and actual Badcat palette colors.
- getReadBookConfig now emits only the pinned ReadTipConfig fields backed by Badcat settings; unsupported reader typography/layout properties are omitted instead of returning unrelated Badcat-only keys or invented defaults.
- Added focused contract tests. Tests remain unrun. Full Legado ReadBookConfig parity remains partial because Badcat does not implement the same reader style model.
- Detailed evidence: docs/audits/task-r3-platform-webview-js-api-017.md.

- Reader-config contract tests additionally verify the serialized JSON contains only the supported pinned tip-field names; unsupported style fields remain omitted.

### 2026-12-06 — WEBVIEW-CORE-018-REQUEST-HEADERS-001 registered

- Start HEAD: `1949318d269e448b38f056097df5b3d21aad7ac1`.
- Pinned upstream filters internal `CookieJar` and `proxy` options from WebView request headers. Badcat's background WebView, interactive dialog initial load and source-photo context currently do not consistently filter these options.
- Registered one shared pure header-filter helper and focused tests. Allowed files and acceptance are in task-r3-platform-webview-js-api-017.md. No production code changed in this registration.

### 2026-12-06 — REQUEST-HEADERS-001 explicit Cookie/CAPTCHA clarification

- Pinned WebViewRequestConfig removes internal CookieJar/proxy and uses WebSettings for User-Agent, but preserves an explicit Cookie header. Background extraction, interactive dialog and CAPTCHA WebView paths must preserve it; source-photo requests merge Cookie into CookieManager and remove it from the separate header map.
- Added SourceVerificationCodeActivity.kt to the allowed implementation scope. This amendment supersedes any earlier reading that all Cookie headers should be stripped.

### 2026-12-06 — REQUEST-HEADERS-001 interactive browser scope amendment

- SourceBrowserActivity's openBrowser/awaitBrowser flow also had a duplicate incomplete filter. It is included in the shared-helper migration, preserving explicit Cookie and removing CookieJar/proxy.

### 2026-12-06 — WebView request-header compatibility implementation

- Added a shared pure header policy and applied it to background extraction, interactive bottom-sheet navigation, openBrowser/awaitBrowser activity, CAPTCHA image WebView and source-photo context.
- CookieJar/proxy and browser-managed transport headers are removed case-insensitively; explicit Cookie is preserved for normal WebView loads, while source-photo Cookie is merged into CookieManager and removed from its duplicate header map.
- Added focused unit tests for header filtering, explicit Cookie preservation, custom-header order and source-photo cookie projection. Tests remain unrun; no CI/build/device validation started.
- Code snapshot: `9d57fddbf7f73cd10c14d273de799a25cbc7627a`. WebView core remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — WebView request-header replay follow-up

- Rechecked the five request-header paths and found the cookie-synchronized main-frame navigation replay in `SourceBrowserDialogHost` still used a Cookie-only filter. It now uses the shared WebView header policy and removes Cookie only after CookieManager synchronization.
- Added a focused regression test for browser-managed headers and custom-header ordering. Test remains unrun; no CI/build/device validation started. Exact code snapshot: `cec55a80c5e3098585b8cca510fe0f22ecc9b49a`. WebView core remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WEBVIEW-CORE-018-REQUEST-HEADERS-002 registered

- Dynamic BookSource header rules were found to be ignored by the WebView host: local code parses source.header as static JSON, while pinned BaseSource.getHeaderMap(true) evaluates <js>/@js: rules in the source AnalyzeRule scope.
- Registered active-scope JS evaluation, JsSourceEngine normalization and login-header overlay parity. Allowed files and acceptance are in task-r3-platform-webview-js-api-017.md. No production code changed in this registration.


### 2026-12-06 — WebView dynamic BookSource header scope correction

- Dynamic `<js>` / `@js:` request-header rules now evaluate in a child scope chained to the active source Rhino scope, preserving access to source-loaded jsLib functions and active bindings. `baseUrl` remains the BookSource key, matching pinned `BaseSource.evalJS`.
- Added regression coverage proving a header rule can call a function declared in the parent source scope. Test remains unrun; no CI/build/device validation started. WebView core remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — Dynamic WebView header resolver clarification

- The resolver is synchronous by design to match pinned BaseSource.getHeaderMap(true) / evalJS. It executes with Rhino's current evaluation CoroutineContext so cancellation/instruction limits still apply; this corrects the earlier “suspend resolver” wording.
- The client module does not bundle the app-only JsSourceEngine helper, so the local normalizer mirrors its behavior using Rhino unwrap, NativeJSON.stringify for Scriptable results and Gson fallback. JSON primitive header values are coerced to strings.
- Added an integration regression test proving evaluated source header values reach the WebView host through java.webView. Tests remain unrun; no CI/build/device validation.
- Code snapshot: `e8b4c03b6397ba2079e64c2e6a44b45b2a776953`. WebView core remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — WebView invalid TLS certificate rejection

- Background `AndroidSourceWebViewHost` no longer calls `SslErrorHandler.proceed()` for active requests. It always cancels the certificate error and fails the active extraction. `SourceBrowserActivity` already cancelled; other checked WebView entry points rely on Android's default rejection.
- Production source scan found no remaining WebView `SslErrorHandler.proceed()` calls. No self-signed test fixture was added; actual invalid-certificate behavior remains pending Android validation. No tests/build/CI/device run. Code snapshot: `a190248a774693010bed0270269443ebab280a84`. WebView core remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — WebView empty JavaScript result correction

- `AndroidSourceWebViewHost` now distinguishes JavaScript `null`/undefined from a valid empty string. Empty-string results complete immediately, matching pinned BackstageWebView; only null/undecodable values retry.
- Added API instrumentation coverage for HTML input with JavaScript `''`. Test remains unrun; no build/CI/device validation started. Overall WebView remains IN PROGRESS / NOT ACCEPTED.

- **TLS compatibility clarification:** pinned `BackstageWebView` itself also calls `SslErrorHandler.proceed()` for active `HtmlWebViewClient` and `SnifferWebClient` requests. Badcat intentionally rejects these certificate errors instead; this is a disclosed security hardening divergence, not exact upstream parity. See the WebView TLS audit.

### 2026-12-06 — WEBVIEW-CORE-018-RUN-CONTEXT-003 registered

- Pinned AnalyzeRule.evalJS binds result=null and src=current content; local WebView run currently puts content in both and clears inherited context fields.
- Current chapter-content script callers do not pass Book/BookChapter snapshots, so run's bounded JSON object conversion is not reached during normal chapter reads.
- Registered run-context semantic correction and chapter-context propagation through direct, embedded, @put and replacement JS paths. Only known book fields will be serialized; no missing metadata will be fabricated.
- Scope and acceptance are recorded in task-r3-platform-webview-js-api-017.md. No production code changed in this registration.



### 2026-12-06 — WebView browser/login implementation status reconciliation

- Rechecked current source and caller wiring: `java.openUrl` and all `java.showBrowser` overloads are present; the source-scoped login bridge also exposes all four `showBrowser` overloads with `bookType`/`customButtonKey`; runtime wires the typed dialog host with source headers, cookies and UA. The bottom-sheet config projection includes all 31 pinned fields and preload JS is consumed. This supersedes the older note that these entry points/config were absent.
- Narrow remaining difference: `customButtonKey` is passed through but not used for the upstream `handlesCustomButton` duplicate-dialog suppression. Broader login UI callback methods are not claimed as implemented. Current exact HEAD has no validation run; WebView remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView chapter AnalyzeRule context propagation

- WebView `run(code)` now uses `result=null` and `src=current content`, and preserves inherited AnalyzeRule values. Chapter content supplies bounded Book/BookChapter snapshots using only pinned known fields; direct JS, embedded JS, `@put` and `replaceRegex` all receive the same context.
- Rhino projects those snapshots into native `book`/`chapter` objects for the active evaluation, hides the JSON transport keys, restores request bindings afterward, and uses an active child scope for WebView/header/login callbacks while keeping actual source rule execution on the persistent VarScope. This preserves source `jsLib`/`mainJs` and top-level variable lifetime.
- Added focused tests for context object access, no leakage, persistent source globals, dynamic WebView headers, exact snapshot schema, all chapter script paths, and JSON size/depth/node bounds. Tests remain unrun; no CI/build/device validation started. RUN-CONTEXT-003 is implemented pending validation; WebView core remains IN PROGRESS / NOT ACCEPTED. Details: `docs/audits/task-r3-platform-webview-js-api-017.md`.


### 2026-12-06 — WebView chapter context review snapshot

- RUN-CONTEXT-003 code/test snapshot is `4f9577e423490844fc070704043e2379c38075f9`; duplicate service coverage was consolidated into the stronger exact-schema test. The current code review confirms persistent source-scope semantics, temporary Book/Chapter context overlay/restoration, and active child scope for nested WebView/header/login callbacks.
- No exact-current-HEAD workflow run exists. Tests remain authored but unrun; no CI/build/device validation started. RUN-CONTEXT-003 is implemented pending validation; WebView core remains IN PROGRESS / NOT ACCEPTED.

### 2026-12-06 — WebView final source review checkpoint

- Rechecked the current WebView production entry points: all explicit SSL-error handlers cancel; no production `SslErrorHandler.proceed()` remains. This is an intentional security divergence from pinned BackstageWebView's active-request `proceed()` behavior.
- Rechecked all 94 annotated native bridge methods: each requires the per-dialog capability first, and the Java/source/cache/basic interfaces use the shared constant-time validator. Cross-origin iframe behavior remains source-reviewed but not device-verified.
- Rechecked the five WebView request-header paths and the focused workflow selection. The new chapter-context tests are included through `:integration-contract:test` and `RhinoSourceScriptRuntimeTest`; the workflow remains manual-only.
- No further high-priority ordinary BookSource WebView/login/extraction defect was found in this pass. Known boundaries remain: partial reader typography config, `customButtonKey` duplicate-dialog suppression, native floating video/RSS and old declarative login-form UI, image folder-picker/API 28 data-image save, plus unverified device-level TLS/iframe behavior. These are not claimed as complete parity.
- No tests/build/CI/device validation has run. Current code review snapshot: `6fa0800261f82d1f7ca37afb2e0c31782e7198b4`; WebView core remains IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — Comprehensive validation CI #5162 result

- Run #5162 / Run ID 47592925298, exact HEAD 4d61e49bf259452068d323cd9b247a3776ea3be1: upstream pin, runtime contract/model tests, dependency/API inventories, Rhino and RuleAnalyzer classpath checks, G2d stage-1 probe, API 28 (11/11) and API 35 (6/6) instrumentation, Debug APK assembly and RuleAnalyzer DEX verification passed.
- App unit tests did not run: :app:compileDebugUnitTestKotlin failed on stale test API usage/syntax across three app test files. The test-only repair is registered as R3-APP-UNIT-TEST-ALIGN-20261206-001; exact compiler diagnostics and correction scope are recorded in 03-LEGADO-VALIDATION-2026-12-06.md.
- Debug APK SHA-256: 82c57dfa75272ac64357f8088bfef501166daffbdd14a112d95e55900ac09e66; diagnostic only, not release acceptance.
- Live imported-source smoke steps were skipped. Large real-source in-app E2E remains unverified; no full Legado compatibility claim.
- WebView/runtime and comprehensive validation remain IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — Test-fixture rewrite audit follow-up

- Before #5163 reached test execution, review of the committed diff caught two unintended test-only edits in SourceBrowserJavascriptBridgeTest: a separate HTTP fixture constructor line and the window.close assertion. Both are corrected in the next exact-HEAD commit. #5163 is superseded and is not validation evidence.


### 2026-12-06 — CI #5164: App unit-test execution and 15-failure triage

- Exact HEAD bfee641853b9387f8f059fd6ade1229c5b8efe4b: App unit-test sources compiled and 517 tests executed; 502 passed and 15 failed. Full JUnit XML/report artifact was inspected.
- Triage found a mix of production defects and stale test assumptions: Rhino NOT_FOUND context binding and Scriptable result conversion outside active Context; Login UI v2 action bookType missing; WebView CookieJar duplicate scoped/synthetic cookies; facade fixtures without live content readers; tests confusing one-argument java.get(key) with HTTP java.get(url, headers); incorrect AnalyzeRule selector URL expectations; and stale bridge expected values.
- Production/test-only repairs are registered in R3-APP-UNIT-TEST-15FAIL-20261206-001 and documented in 03-LEGADO-VALIDATION-2026-12-06.md. All changes require a new exact-HEAD workflow run.
- CI #5164's API 28/35 instrumentation, contracts, dependency checks, APK assembly and DEX verification passed; App unit suite did not pass. Live real-source smoke steps remain skipped. No full compatibility or release acceptance claim.


### 2026-12-06 — CI #5167 and three-test repair registration

- CI #5167 / Run ID 47596973686 used exact HEAD `8a340c69a577a38c66593f8f0cea2ff3d045de4a`. All upstream pin, contract/model, dependency/API, Rhino/RuleAnalyzer, G2d probe, API 28/35 instrumentation, bridge ABI, Debug APK and DEX checks passed. App unit suite executed 517 tests: 514 passed, 3 failed. See `03-LEGADO-VALIDATION-2026-12-06.md` for exact JUnit failures.
- Registered `R3-APP-UNIT-TEST-3FAIL-20261206-001`: repair WebView source-header context projection; correct the invalid-URL AnalyzeRule test fixture; assert that absent book/chapter are explicit JS null values. No tests are weakened or skipped.
- Real imported-source E2E steps were skipped. Full compatibility remains IN PROGRESS / NOT ACCEPTED.


### 2026-12-06 — App-only CI #5175: three remaining test failures

- Run ID 47599812603, exact HEAD 76771546eec97e5a7dac144bbeca3c4297e2d0d9; dedicated App-only workflow completed :app:testDebugUnitTest with 543 tests: 540 passed, 3 failed.
- Dependency preparation succeeded, including SHA-256 verification of the exact pinned htmlunit-core-js-5.3.0-legado.4.jar; this run reached actual unit-test execution.
- JUnit XML identified three incorrect test fixtures/expectations: duplicate records were passed through encode() (which correctly rejects duplicates before import); server-script test expected markRules from a different fixture than the payload; Jsoup .text() was expected to return markup rather than decoded text.
- Registered R3-APP-UNIT-TEST-ADMARK-RHINO-FIX-20261206-001. Fixes are test-only and must be re-run on a new exact HEAD. No production code changed; no other validation categories are in scope.


### 2026-12-06 — App-only CI #5176: one remaining assertion

- Run ID 47600115847, exact HEAD f7be87683e1b19b5a9a16e298788735ebe25920d: dependency restoration and Kotlin compilation succeeded; all 543 App unit tests executed, 542 passed and one failed.
- JUnit XML showed the remaining assertion expected raw nested markup from Jsoup Element.text(); actual normalized text is `items: first`. The two assertions for the same ElementList wrapper are corrected to compare the normalized text. No production code changed.
- Current App-only rerun is required; no other validation categories are included.


### 2026-12-06 — R6 comprehensive compatibility validation registered

- Task: `R6-COMPREHENSIVE-CI-VALIDATION-20261206-001`, branch `integration/legado-upstream-runtime`, starting HEAD `d6c1592847653d0f276947e36c2a1f136a1a077d`.
- User expanded scope beyond App-only tests to all applicable integration-branch validation layers: contracts, Legado runtime, App and third-category unit suites, ABI/dependency checks, API 28/35 instrumentation, APK/DEX, HtmlUnit API 28 PoC, and Room/model persistence.
- Exact workflow matrix, branch-specific exclusions, trigger strategy and acceptance rules are in `03-LEGADO-VALIDATION-2026-12-06.md`. No full-pipeline result is claimed until exact-HEAD runs finish and reports are inspected.


## 4.5 R7 单一总工作流整合验证 — 2026-12-06

- Task ID: `R7-UNIFIED-COMPATIBILITY-WORKFLOW-20261206-001`; starting HEAD `664c6acf0b33920b3401b01aa2f75e3f6479b855`。
- 用户明确要求：所有适用流程合并到一个 GitHub Actions run 中，不再分开触发/分开统计。
- 唯一入口：`.github/workflows/comprehensive-compatibility.yml`。该总工作流通过 reusable workflow jobs 调用 Android comprehensive、App 全量 JVM 单测、ABI/compile、chapter/ReadConfig、model/lifecycle、HtmlUnit API 28、Room persistence 七项验证；同一个父级 Run ID、同一 `github.sha`，末尾 aggregate job 统一判定，任一子项非 success 则总 Run 失败。
- 子工作流不再有独立 push/dispatch 入口；只接受 `workflow_call`。App 全量单测保留为独立 job，因为 Android 主流程中的第三类测试 profile 排除了第四类测试，两者覆盖范围不同。Android 主流程的旧 app-unit-only 条件跳过已移除。
- 分支专用 catalog lifecycle/runtime variant/storage PoC 不迁移；housekeeping 与会取消其他验证的旧 WebView focused workflow 不纳入。
- R6 旧分散 Run 仅保留为各自 exact SHA 的历史证据，不能替代 R7 单一总 Run。R7 的运行结果待新总工作流完成后按父级 Run ID、每个 Job/Step 和产物逐项登记。
- 状态：工作流整合已提交；统一运行与兼容验收仍待验证，完整兼容仍未验收。


## 2026-12-06 — 总验证入口统一归入 Android Build

- 用户明确要求：不新开分支；完整验证统一由现有 integration 分支的 `.github/workflows/android-build.yml` 触发和汇总，不再使用独立的 comprehensive workflow 作为入口。
- `android-build.yml` 现作为唯一 push/dispatch 入口；Android Runtime/API 28/API 35/80 源 E2E/Debug APK/DEX 检查，以及 App 全量单测、固定上游 ABI、chapter/ReadConfig、model/lifecycle、HtmlUnit SlotMap、Room persistence reusable jobs，均挂在同一个 Android Build workflow run 下，使用同一触发 SHA。
- 末尾 aggregate job 统一检查全部验证 job；任何失败、取消、跳过或缺失均使本次 Build 总体验证失败。旧 `comprehensive-compatibility.yml` 入口删除，避免双重触发。
- Build 的去重步骤会清理同一分支上被新 exact SHA 替代的旧 Android Build、旧 comprehensive 和旧拆分验证 run；只取消旧快照，不改写历史、不创建分支。
- 注意：Reusable job 仍按独立 job 显示，但不再创建独立 workflow run；所有结果归属于同一个 Android Build Run ID。


### 2026-12-06 — CI #5184：WebView 核心与 80 源首轮统一验证结果

- Run ID 47632281448，exact HEAD a8fcf047ffd513c11d79019016d19bcf9bb4f6a0；同一 Android Build Run 的 9 个 jobs 全部 success。
- 固定 Legado SHA、模型/生命周期契约、依赖/API 检查、Rhino/RuleAnalyzer、API 28/API 35 WebView provider 与 instrumentation、Debug APK、RuleAnalyzer DEX、App 全量 JVM 单测、第三类单测及持久化/HtmlUnit 验证均通过。
- API 35 真实书源报告：80/80 导入、80/80 搜索请求；搜索失败 48、搜索无结果 10、详情失败 4、目录失败 14、完整搜索→详情→目录→正文 4。HTTP/TLS/解析器分类必须逐源区分，不能将 80 次搜索尝试写成 80 条完整通过。
- 该结果不是 WebView/Legado 完整验收：逐源复核发现探索测试将整个 exploreUrl 分类菜单误当请求 URL；安全预检未识别部分嵌套在 URL/请求体中的设备标识、API 凭据和 Cookie。#5184 仅作为首轮执行证据，不能作为修正后安全语料和 Explore 链路的最终验收。
- 旧中间提交 CI #5181–#5183 已被 #5184 去重取消；不重复运行这些旧快照。

### 2026-12-06 — R9 真实书源 Explore 与安全预检纠正注册

- Task ID：R3-PUBLIC-SOURCE-CAMPAIGN-EXPLORE-PREFLIGHT-20261206-001；起始 exact HEAD a8fcf047ffd513c11d79019016d19bcf9bb4f6a0；仅使用现有分支 integration/legado-upstream-runtime。
- #5184 报告的 Explore 失败不能直接归因于解析器：测试错误地把整个 exploreUrl 菜单字符串传给 engine.explore。固定 Legado 先把 JSON/文本菜单解析为 ExploreKind(type=url) 分类，再以分类 URL 执行 Explore。修正为解析首个静态 URL 分类并调用显式 Explore URL 入口；记录尝试/成功/跳过数量。
- 安全预检扩大到嵌套 JSON、请求 URL/请求体、Header 中的 Cookie/Authorization、API key/secret、token、IMEI、Android ID、OpenUDID、device ID、UID 等标识；阻止未审查的动态 JS、远程脚本和可执行插值。替换语料中含静态凭据/设备标识的描述符，保持 80 个不同主机并保留来源归属。
- 增加脱敏失败诊断，记录 EngineErrorCode、分类、耗时和清理后的有限长度错误信息；不输出完整 URL、Cookie、令牌或凭据。对书源超时继续按用户既定口径视为解析器/规则执行缺陷，必须结合诊断定位，不得直接归咎于网站。
- 验收：80 条安全描述符全部导入并实际搜索；对启用且存在静态 URL 分类的源执行 Explore；分页按源配置执行；安全拦截数为 0；至少一条真实源完成搜索→详情→目录→正文；逐源审查超时、UNSUPPORTED_RULE、解析失败和 HTTP/TLS 站点错误。所有测试仍统一由 Android Build 的 build 流程执行，不新开分支、不拆分总验证入口。
- 状态：已注册，待实现并触发一次 exact-HEAD Android Build；WebView 核心仍 IN PROGRESS / NOT ACCEPTED。


### 2026-12-06 — R9 implementation correction after #5184 source report

- Exact evidence: Android Build #5184 / run ID `47632281448` / SHA `a8fcf047ffd513c11d79019016d19bcf9bb4f6a0`. The 80-source report had 80 imports and 80 search attempts, but only 4 complete search→detail→TOC→content chains; outcomes were 48 search failures, 10 empty search results, 4 detail failures and 14 TOC failures.
- The same report exposed a deterministic campaign defect: 51 Explore calls used `engine.explore(sourceId, "", 1)`, which passes the entire Explore menu string as if it were a resolved category URL and fails for disabled Explore sources. Pinned Legado `BookSource.exploreKinds()` parses JSON `ExploreKind` arrays or legacy `title::url` lines; only nonblank `type=url` entries are requestable categories.
- Corrected the campaign to parse those two pinned formats, skip disabled Explore sources and non-URL menu entries, and call `engine.exploreAtUrl(sourceId, categoryUrl, 1)` for the first valid static URL category of each enabled source. Added per-source and aggregate expected/attempted/passed/failed counters; the report validator now requires every expected category request to be attempted.
- Expanded preflight to inspect nested JSON and JSON encoded inside string fields, URL query parameter names and HTTP header lines for static credentials/device identifiers/cookies. Executable source JS and remote script references remain excluded; no security preflight is bypassed.
- Every failed stage now records a stable error code, sanitized and length-limited diagnostic, classification and elapsed time. URLs and credential-bearing header/query values are redacted. Stage timeouts explicitly direct diagnosis toward source-rule/parser execution before external-site attribution.
- **Validation state:** implementation and regression coverage are committed below; this task remains pending the next exact-HEAD Android Build. #5184 is diagnostic baseline only, not R9 acceptance.


- Follow-up corpus review removed `lnovel.tw` as well: its ExploreKind JSON has a trailing comma, which pinned Legado's Gson array decoder rejects. It was replaced with the reviewed `www.xxsy.net` descriptor. The campaign remains 80 distinct hosts.


- API 28 and API 35 evidence preservation: each RuleAnalyzer, WebView host and API 35 source-campaign instrumentation invocation now snapshots its connected-test XML before the next Gradle instrumentation task can overwrite it. RuleAnalyzer JSON references the preserved XML copy.


## R3-SOURCE-RULE-ROOTCAUSE-FIX-018 — restore pinned default-mode semantics for `@@` CSS-like rules

- **Status:** REGISTERED / IN PROGRESS; first production root-cause fix for the public-source reading failures.
- **Registration HEAD:** `8128e6a40242f0c1b16cfc6aa8dad051939dd8dc`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** In the host `LegadoRuleExpressionDispatcher.toUpstreamCssRule`, a leading `@@` is rewritten to explicit `@CSS:`. Pinned upstream `AnalyzeByJSoup.SourceRule` recognizes only `@CSS:` as explicit CSS mode; otherwise `AnalyzeByJSoup.getElements/getStringList` uses default-mode `RuleAnalyzer.trim()` and chained `@` selector steps. Therefore converting `@@a.highlight@span.text@text` to `@CSS:a.highlight@span.text@text` changes the grammar and disables the default chained-selector path. Existing tests cover `@@` in the legacy `CssRuleEvaluator`, but the production dispatcher test only checks `resolve()`; it does not exercise this upstream conversion.
- **Goal:** preserve the pinned upstream behavior end-to-end: strip the leading `@@` mode marker before calling the pinned default JSoup evaluator; do not convert it into `@CSS:`. Keep explicit `@CSS:` direct-selector behavior unchanged.
- **Allowed tracked files:** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoRuleExpressionDispatcher.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/LegadoRuleExpressionDispatcherTest.kt`; this overview; new evidence note `docs/audits/task-r3-source-rule-rootcause-fix-018.md`. Other production/test files are read-only during this slice.
- **Callers to re-audit:** `CssSearchResultsParser`, `CssBookInfoParser`, `CssTocParser`, `CssChapterContentParser`, `SelectorLegadoRuleRuntime`, and `RhinoSourceScriptRuntime.ruleStringListReader`; ensure all continue through the same dispatcher and no alternate `@@` rewrite remains.
- **Compatibility/security risks:** do not alter `@CSS:`, XPath/JSONPath/regex/JS dispatch, replacement handling, combined `||/&&/%%` semantics, relative URL extraction, or source/network security. Avoid implementing a second CSS grammar or a book-source-specific workaround.
- **Regression tests:** compare dispatcher scalar and collection results against the pinned `UpstreamLegadoCssRuleEvaluator` for `@@` default-mode chained selectors, including `@@a.highlight@span.text@text`, collection-root extraction with nested steps, index suffixes, and a leading `@@` combined-rule branch; retain existing explicit `@CSS:` tests and add a regression proving its direct-selector semantics remain unchanged.
- **Validation:** run `:integration-contract:test --tests app.badcat.engine.LegadoRuleExpressionDispatcherTest` (or the module's supported equivalent), then full `:integration-contract:test`; run `:app:testDebugUnitTest` and `:app:assembleDebug` through the existing GitHub Android Build workflow on the exact resulting HEAD. Inspect JUnit, all jobs/steps, source report and APK artifact; no workflow-success-only claim.
- **Acceptance/exit:** pinned evaluator and dispatcher produce equivalent ordered values for all registered fixtures; explicit `@CSS:` unchanged; no source caller bypass; exact-HEAD tests/build evidence recorded. If a mismatch exposes a broader RuleAnalyzer/AnalyzeRule gap, register a separate dependent task before expanding scope.
- **Exclusions:** no WebView, Rhino API expansion, HTTP/TLS policy changes, source corpus mutation, UI/Reader, schema/data migration, new branch, or broad "full Legado compatible" claim.


## R3-SOURCE-HEADER-RULE-COMPAT-019 — restore pinned BaseSource request-header semantics

- **Status:** REGISTERED / INDEPENDENT / IN PROGRESS; source-request compatibility fix discovered during the 80-source Android report review.
- **Registration HEAD:** `ef2a8fde3a49d40fe3f10c780f1bb725836faf14`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Observed evidence:** the API 35 campaign report records multiple ordinary source searches failing with `INVALID_SOURCE: Source header must be a JSON object with string values` (including 同人小说、灵感小说、爱爱中文、爱写小说、潇湘书院). This is not the pinned BaseSource behavior.
- **Pinned upstream contract:** `BaseSource.getHeaderMap(hasLoginHeader)` extracts a complete inline `<js>...</js>` / `@js:...` header rule using `extractInlineJs`, evaluates it through the source JS runtime, normalizes the JS result, parses a `Map<String,String>`, catches/logs ordinary parse/evaluation errors instead of aborting the request, inserts the configured default User-Agent when absent, and optionally merges login headers. Cancellation is rethrown. The exact upstream source is `BaseSource.kt` at the fixed pin.
- **Host root cause:** `SourceRequestFactory.parseHeaders` accepts only a static JSON object and returns `INVALID_SOURCE` for malformed/non-JSON header text; it has no inline-JS evaluator or upstream fallback/default-UA behavior. Production callers include `SourceHttpGateway`, `BadcatSourceHttpGatewayFactory`, and `BadcatReadingEngineFactory`, so a fix must cover ordinary reading requests and Rhino Java HTTP helpers consistently.
- **Goal:** implement a typed, source-scoped header-resolution path matching pinned BaseSource semantics for static JSON, inline JS, malformed JSON fallback, default UA and login-header merge; keep security bounds and header-injection checks. Do not silently accept unsafe header values or expose Android objects.
- **Allowed tracked files:** `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceRequestFactoryTest.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceHttpGatewayTest.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`; focused runtime tests under `app/src/test/kotlin/app/badcat/client/runtime/` only if needed; this overview; new audit note `docs/audits/task-r3-source-header-rule-compat-019.md`.
- **Required caller audit:** enumerate every `SourceRequestFactory.create` and direct `SourceRequestClient.execute` production call; identify source-script runtime, current-source bindings, login-header provider, cookie/session ownership, cancellation propagation and default-UA source. All ordinary and Java-extension request branches must use the same resolver or an explicitly proven upstream-equivalent path.
- **Compatibility/security risks:** distinguish malformed static JSON from inline executable header rules; evaluate scripts only in the correct source scope; do not run scripts on the main thread; preserve cancellation; merge header names case-insensitively; enforce count/size/CRLF limits after evaluation; do not leak login headers across source identities; do not disable TLS verification or relax URL policy.
- **Regression tests:** static JSON headers; empty/malformed/non-object header fallback to default UA without failing the request; inline JS returning a JSON header object; JS returning null/invalid JSON; absent UA insertion; login-header merge precedence; cancellation propagation; source isolation; malicious CRLF/invalid header rejection; direct factory and gateway/Java-helper call paths.
- **Validation:** run focused `:integration-contract:test` header/request/gateway tests, full `:integration-contract:test`, `:app:testDebugUnitTest`, and existing Android API 28/35 instrumentation + Debug APK workflow on exact final HEAD. Re-run the 80-source Android campaign and verify the named header-failure sources no longer fail at request construction. Inspect logs/JUnit/artifacts.
- **Dependency/order:** implementation is file-disjoint from Task 018's dispatcher/test slice; it may proceed after the current exact-HEAD workflow has captured Task 018, but must not change Task 018's files or claim its CI result for a later SHA.
- **Exclusions:** no TLS bypass, no source corpus rewriting, no UI/Reader changes, no arbitrary network execution from header parsing, no global cookie sharing, no "complete compatibility" claim.
- **Acceptance/exit:** behavior matches pinned BaseSource for all registered header cases; all request-factory callers are covered; header-failure fixtures pass; exact-HEAD CI and 80-source campaign report are inspected. Unimplemented upstream header/login behavior remains explicitly blocked.


## R3-PARSER-FAILURE-LOCALIZATION-020 — identify exact failing field for public-source CSS/RuleAnalyzer exceptions

- **Status:** REGISTERED / DIAGNOSTIC ONLY / INDEPENDENT.
- **Registration HEAD:** `2985a6d0449dd3efa195249a731f8c720805d40d`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** the API 35 public-source campaign recorded five TOC-stage `PARSE` failures with `Index: 1, Size: 1`, one detail-stage parse failure in 梧桐中文, and one detail-stage parse failure in 安轻小说. Current diagnostics omit the exact rule field and parser call site, so changing selector semantics based on the generic message would be guesswork.
- **Goal:** make the next real-source run identify the exact stage, rule field, parser entry point and exception origin without logging raw HTML, full source URLs, credentials or source header values.
- **Allowed tracked files:** `integration-contract/src/main/kotlin/app/badcat/engine/CssTocParser.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/CssBookInfoParser.kt`; focused tests `CssTocParserTest.kt` and `CssBookInfoParserTest.kt`; this overview; new audit note `docs/audits/task-r3-parser-failure-localization-020.md`. Do not modify `LegadoRuleExpressionDispatcher.kt` or its tests in this slice.
- **Implementation requirements:** when a delegated rule evaluation fails, preserve the original EngineErrorCode/cause and add only stage + rule-field name + rule-expression SHA-256 + expression length + exception class/message + first bounded parser stack frames. Never include full rule text, response HTML, query URL, Cookie, Authorization, login state or arbitrary script. For missing/empty required fields, report the exact field name and whether it was absent, blank or produced no value.
- **Required caller audit:** cover search list parsing, detail init and detail fields, TOC list and per-chapter fields, content rules and pagination where equivalent failure context is currently lost. Only change the registered TOC/detail files in this task; record any other callers as follow-up work.
- **Regression tests:** verify field context and original error code/cause survive; verify hashes/lengths are stable; verify raw HTML, source URL and header values are absent from diagnostics; verify stack frames are bounded and cancellation is rethrown.
- **Validation:** focused contract tests, full `:integration-contract:test`, app unit suite and the existing Android API 35 public-source campaign on the exact final HEAD. Inspect the JSON report and logcat; use the resulting field+stack evidence to register a separate behavior-fix task before changing the pinned parser semantics.
- **Exclusions:** no selector behavior change, no blanket catch-and-ignore, no response/body dump, no source corpus modification, no TLS bypass, no broad parser rewrite.
- **Acceptance/exit:** each reproduced parser failure identifies the precise field and first relevant parser frame while diagnostics remain secret-safe. Root-cause code repair is deliberately deferred to a separate task.


### Task 018 validation progress — 2026-12-06

- Implementation commit under validation: `ef2a8fde3a49d40fe3f10c780f1bb725836faf14`.
- Exact GitHub Actions run: `47645691326`.
- `:integration-contract:test`: passed on the implementation commit.
- Third-category app unit suite: passed on the implementation commit.
- Separate complete App JVM unit-test job: passed.
- Pinned upstream source verification, RuleAnalyzer Android classpath check, G2d stage-1 manifest verification and compile probe: passed.
- API 28 CookieManager/WebView instrumentation: running at the time of this update. API 35 provider instrumentation, 80-source E2E report, Debug APK assembly and DEX verification remain pending.
- Do not mark Task 018 fully validated until the exact run completes and its reports/artifacts are inspected.


### 2026-12-06 — R3-SOURCE-HEADER-RULE-COMPAT-019 implementation

- Added a shared pre-request resolver matching pinned BaseSource header behavior: static JSON, <js>...</js> and @js: rules, per-source Rhino evaluation, tolerant fallback for ordinary parse/evaluation errors, and default User-Agent insertion.
- Request header count/value/CRLF checks remain in SourceRequestFactory after source headers and per-request overrides are merged. Existing SourceLoginSessionRequestClient continues to merge saved login headers only for the source domain, with login values taking precedence.
- Routed shared SourceHttpGateway and direct java.ajax / java.get / HTTP helper paths through resolved source headers. Cancellation is propagated rather than converted into a fallback request.
- Added contract coverage for dynamic header evaluation, malformed-header fallback, default UA, cancellation and gateway transport application.
- Validation is pending exact-HEAD CI; no source-campaign or APK acceptance is claimed yet.


### R3-SOURCE-HEADER-RULE-COMPAT-019 — implementation boundary correction

- Exact implementation snapshot: commit `08d4675fe667a1ead62ffba308255ed734a45ccd`; Android Build Run ID `47646648046`.
- The shared reading `SourceHttpGateway` now resolves static/dynamic source headers before transport, using the active per-source Rhino runtime; ordinary malformed header parse/evaluation errors fall back to the configured pinned-style default User-Agent. Header safety validation remains in the request factory; saved login headers remain in the existing source-domain-scoped client wrapper.
- **Important correction before acceptance:** do not call `SourceScriptRuntime.evaluate()` recursively from the `RhinoSourceScriptRuntime` Java helper callbacks. Those callbacks execute while the same source's runtime mutex is held; recursive evaluation would deadlock. The direct `java.ajax` / `java.get` / `connect` callbacks therefore remain on their existing path in this commit and are not claimed as dynamically-header compatible. The attempted reentrant helper was removed before treating this task as validated.
- Task 019 remains IN PROGRESS until standard gateway tests, real-source replay and the direct-helper gap are covered. No full header-contract acceptance is claimed.

## R3-SOURCE-HEADER-IN-CURRENT-RHINO-SCOPE-021 — resolve dynamic headers inside active Java helper execution

- **Status:** IN PROGRESS; implement and validate alongside the remaining Task 019 source-header contract, with direct Java-helper behavior as the critical acceptance path.
- **Registration HEAD:** `08d4675fe667a1ead62ffba308255ed734a45ccd`; branch `integration/legado-upstream-runtime`; fixed upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** Task 019's shared gateway resolves dynamic headers by calling the source runtime before dispatch. The direct Java helper callbacks are invoked from inside `RhinoSourceScriptRuntime.evaluate()` while the per-source mutex is held. Calling `evaluate()` again from those callbacks would re-enter the same mutex and deadlock; therefore header JS must be evaluated in the already-active Rhino source scope.
- **Goal:** reuse the active source `ScriptBindings` / source Java bridge and upstream-style header normalization to resolve headers synchronously at the helper call boundary, without a second runtime evaluation or scope/mutex acquisition. Keep request headers separate from login headers; let the existing durable request client apply same-domain login-header precedence.
- **Allowed tracked files:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt`; focused `RhinoSourceScriptRuntimeTest.kt`, `BadcatReadingEngineFactoryTest.kt`, and `BadcatSourceHttpGatewayFactoryTest.kt`; this overview; new audit note `docs/audits/task-r3-source-header-in-current-rhino-scope-021.md`.
- **Required caller audit:** cover `java.ajax`, `java.get`, `java.post`, `connect` timeout and no-redirect variants, and every callback that reaches `SourceRequestFactory.create`. Verify helper request headers are source-scoped and do not leak across sources or cross-domain login targets.
- **Regression tests:** dynamic header JS sees the current source scope and source jsLib; static header rules still work; malformed/evaluation errors fall back to default UA; CRLF/size validation remains enforced after request overrides; cancellation and timeout semantics remain unchanged; nested helper execution does not reacquire the source mutex or deadlock; login headers still override only for the source domain.
- **Validation:** focused Rhino/runtime and gateway tests, full contract and app unit tests, Android API 28/35, Debug APK/DEX, and expanded real-source campaign on exact final HEAD. Inspect per-stage reports and helper-path tests.
- **Exclusions:** no TLS relaxation, no new branch, no source-specific workaround, no broad Rhino API rewrite, no change to source/login identity.


## R3-HHTMLUNIT-SLOTMAP-API28-PERMANENT-FIX-022 — ship API-28-safe pinned Rhino dependency

- **Status:** REGISTERED / IN PROGRESS.
- **Registration HEAD:** `389db964193c19864fa03bd0296141392be7e0a5`; branch `integration/legado-upstream-runtime`; fixed Legado upstream `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** exact API 28 emulator report from run `47648460213`, artifact `15987398944`: the unmodified `htmlunit-core-js:5.3.0-legado.4` reaches `SlotMapOwner$ThreadedAccess` and fails class verification because `VarHandle.compareAndExchange` is not available to the API-28 verifier; the same class then raises `NoClassDefFoundError`. A temporary build from `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a` and packaging revision `mgz0227/htmlunit-core-js@3eb5071cdca4a357119d1063a53d5f2d47984ed2`, with volatile publication plus synchronized compare-and-replace, passed API 28 and API 35 probes. Patched JAR SHA-256: `fc061dc71e25765334122502b491eca43ef67c49a4d8848b4dd7d4faa262d262`.
- **Goal:** make the API-28-safe artifact the actual production dependency, retain all Legado fork behavior and licenses, and test the exact committed binary on API 28 and API 35. The temporary POC must become a reproducible, source-attributed production dependency, not an ephemeral CI-only override.
- **Allowed tracked files:** `legado-rhino/build.gradle.kts`; new local Maven coordinate under `third_party/maven/org/htmlunit/htmlunit-core-js/5.3.0-legado.4-api28.1/` (POM + JAR + README); `third_party/htmlunit-core-js-5.3.0-legado.4/SOURCE.md` and new `SlotMapOwner.patch`; checked-in API 28/35 Android instrumentation probe under `app/src/androidTest/java/org/htmlunit/corejs/javascript/`; `.github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml`; this overview; new audit note `docs/audits/task-r3-htmlunit-slotmap-api28-permanent-fix-022.md`.
- **Required source audit:** inspect exact `SlotMapOwner.java`, `SlotMap` implementations and every caller of `ThreadedAccess.checkAndReplaceMap` at the pinned fork revision; verify witness/compare semantics, memory visibility, lock ordering and no reentrant callbacks; inspect packaging POM, fork diff and licenses. Do not replace the Legado-specific Rhino fork with stock Rhino/HtmlUnit.
- **Regression tests:** exact API 28 and API 35 device tests for standard Rhino execution, SlotMap map promotion, witness behavior on match/mismatch, contended single-winner promotion, and property visibility after promotion; run fork's existing concurrent SlotMap tests against the patch. Assert the committed production dependency has the expected hash and contains no `VarHandle`/unsupported `MethodHandle` linkage in `SlotMapOwner$ThreadedAccess`.
- **Validation:** focused fork tests; Gradle dependency resolution; API 28 + API 35 emulator instrumentation using the production coordinate; full fixed-version Rhino dependency verification; exact-HEAD CI; inspect JUnit/logcat and final APK DEX/runtime dependency evidence.
- **Acceptance:** app production dependency resolves only the patched fixed-fork artifact; original POC workflow no longer mutates dependency coordinates or sources transiently; API 28 and 35 tests pass against the exact committed artifact; source/license provenance and checksums are recorded. If the synchronized replacement fails stress or upstream semantic comparison, do not ship it.
- **Exclusions:** no TLS/request policy changes, no UI/Reader changes, no source-specific hacks, no new branch, no stock Rhino substitution, no full compatibility/release claim based on this task alone.


## R10 — Network aggregate BookSource import

- Task: `R3-NETWORK-BOOKSOURCE-IMPORT-20261206-001`; registration and exact allowlist: `docs/required/03-LEGADO-VALIDATION-2026-12-06.md` and `docs/audits/task-r3-network-booksource-import-20261206-001.md`.
- Starting HEAD: `f7242f7277bf2779f47c34d4b5b50492e5d56ecd`; branch remains `integration/legado-upstream-runtime`; pinned Legado SHA unchanged.
- Confirmed importer bounds/gaps: 5 MiB per network response and whole catalog; 2,000 sources per JSON; duplicate `bookSourceUrl` entries rejected; `sourceUrls` manifest parser is not connected to the production import path; save errors hide the underlying size/count/storage cause.
- Selected public import sets: XIU2 22/163 KB; YCK 267; Yiove 714; Shidahuilang backup 2,973/about 16.1 MB (metadata-only isolated stress; never execute scripts); cjj aggregate (measure at run time).
- Status: REGISTERED / IN PROGRESS. No live URL import has yet been executed by the production Android importer. Match the pinned upstream HTTP/TLS/hostname/redirect/user-info behavior exactly; do not independently tighten those transport boundaries. Isolate test storage and inspect exact Android Build evidence before claiming success.


## R10 — Network aggregate import implementation pending validation

- Production network import now delegates to `BookSourceNetworkImporter`; response compression, redirects, timeouts and error categories are explicit and bounded.
- Candidate limits are 32 MiB and 5,000 descriptors; Android live tests will attempt five public aggregate bundles, both individually and sequentially, using isolated test storage only.
- Current status: implementation authored; exact-HEAD GitHub Build, importer JUnit, Android live-import report and final measured bundle outcomes are still pending. Do not mark import compatibility accepted yet.


## R10 prerequisite — App compile blocker

- Run #5221 / Run ID 47652784231 exposed four compile-time mismatches in BadcatSourceHttpGatewayFactory.kt: a LegadoResolvedUrl was passed using the url: String argument.
- Minimal fix is to call the existing resolved: LegadoResolvedUrl overload at all four call sites, preserving the resolved HTTP options.
- Task: R3-IMPORT-BUILD-PREREQ-20261206-001; starting HEAD 6d739cddd3a8df1e1944556d87534315c45617d0. Import validation remains pending until this prerequisite compiles and the new exact-HEAD Build runs.


## R11 — Multi-format BookSource import compatibility (2026-12-06)

- Task: `R3-SOURCE-IMPORT-FORMAT-COMPAT-20261206-002`; registration starting HEAD `8052b53503eb8161cf7e9758017026e033ea6c2b`; same integration branch and fixed Legado SHA.
- Audit: `docs/audits/task-r3-source-import-format-compat-20261206-002.md`.
- Confirmed pinned import forms: JSON object/array, sourceUrls manifest, absolute URL, URI/local text, and pure JavaScript single-file source. Content is re-dispatched after URL/URI fetch; sourceUrls children are imported sequentially; JS extraction uses pinned Rhino and validates source functions. This is not evidence for NDJSON/YAML/XML support.
- Confirmed host gaps: sourceUrls is parsed but blocked by the production catalog call; JS source extraction is absent; known string-field coercion differs from pinned Gson; network fetch has no format-dispatch handoff.
- Status: REGISTERED / IN PROGRESS; no implementation or validation accepted yet. Exact allowlist and tests are in the audit note. No new branch or workflow.
- CI note: Run #5222 / ID `47653481864` at exact SHA `8052b53503eb8161cf7e9758017026e033ea6c2b` failed in duplicate-cancellation guard; substantive validation jobs were skipped. Superseded Run #5221 / ID `47652784231` was still in progress when checked. Neither is importer evidence.


## 4.5 2026-12-06 — BookSource import build prerequisite result

- Task: `R3-IMPORT-BUILD-PREREQ-20261206-001`; source fix is limited to `BadcatSourceHttpGatewayFactory.kt` and its resolved-header callbacks.
- The App production Kotlin and Java compile stages now pass on the local snapshot derived from `e5f5c348b01632314a489ff1446612f27497a29f` after preserving resolved URL options and explicitly merging callback method/body/headers.
- Focused JVM result: 11/12 passed. Network importer 6/6, catalog ordering 1/1, import URI routing 3/3; gateway test 1/2. The remaining failure is dynamic source-header propagation, not an importer assertion.
- Robolectric catalog lifecycle tests remain pending because the server dependency download stalled. GitHub Actions exact-HEAD validation is the next validation environment. No APK or full compatibility claim is made.
- The multi-format import task `R3-SOURCE-IMPORT-FORMAT-COMPAT-20261206-002` remains IN PROGRESS; JSON manifest, pure-JS source extraction, production format dispatch and Gson coercion gaps remain open.


## 4.6 2026-12-06 — GitHub BookSource import validation prerequisite

- Task `R3-IMPORT-GITHUB-RHINO-RESTORE-20261206-001` is registered to repair the reusable App test workflow's Rhino artifact restoration and narrow its App test invocation to Badcat-owned BookSource import tests.
- CI #5223 failed before test execution because the reusable workflow fetched upstream Rhino `5.3.0-legado.4`, while the Android module requires `5.3.0-legado.4-badcat.1`. The main assemble workflow already contains the correct pinned-source rebuild script; the reusable App test workflow did not invoke it.
- No production importer code is changed by this prerequisite. The BookSource multi-format import task remains IN PROGRESS.

## 4.7 2026-12-06 — R11 BookSource import-focused GitHub acceptance

- Exact HEAD `8a17477ec13d91cf3eefe79a2b7a0c1a31fa4565`, workflow #5225 / Run ID `47669570121`.
- Dedicated BookSource import job ID `146145396858` passed. Uploaded JUnit artifact `booksource-import-tests` (ID `15996182019`) confirms 72/72 tests passed, 0 failures/errors/skips.
- Coverage includes codec (22), coordinator (6), network importer (11), catalog lifecycle (16), catalog order (1), JS extractor (12), persistent-runtime CryptoJS (1), and URI import (3). The duplicate source-ID DAO-replace lifecycle testcase ran and passed.
- R11 Badcat-owned BookSource import-focused gate: **PASS**. This does not close Runtime-3.0 or establish full Legado compatibility.
- Overall Android workflow #5225 failed only in separate broader gates (full App suite, API 28 CookieManager, API 35 WebView, SlotMap API 28 proof); the focused BookSource job itself succeeded.
- Separate open compatibility gap: review/reply function pairing is validated during JS import, but upstream `JsSourceReview` also registers in-memory review/reply capabilities. Badcat has no equivalent capability cache/consumer yet; retain as an explicit Runtime-3.0 blocker and do not claim review parity.



## R3 full Android validation and Debug APK — 2026-12-07

- Task: `R3-FULL-ANDROID-VALIDATION-APK-20261207-001`; audit: `docs/audits/task-r3-full-android-validation-apk-20261207-001.md`.
- Registration starting HEAD: `26bb1ce0a5f9ff23289271994913d5c13fc06675`; branch `integration/legado-upstream-runtime`; fixed Legado SHA unchanged.
- Requested scope: existing complete Android Build workflow, including all currently configured unit/contract/upstream/ABI/API28/API35/WebView/CookieManager/RuleAnalyzer/SlotMap/public-source E2E checks, Debug APK assembly and DEX verification. No production code changes are included in the validation task.
- Prior run #5225 is not current-HEAD evidence: its BookSource-only job passed 72/72 on SHA `8a17477ec13d91cf3eefe79a2b7a0c1a31fa4565`, while the overall workflow failed in separate broader gates.
- Status: REGISTERED / IN PROGRESS; require exact-HEAD CI, per-job and artifact inspection, and APK from the same run before acceptance.


## R3 full Android validation result — Run #5226 (2026-12-07)

- Task R3-FULL-ANDROID-VALIDATION-APK-20261207-001; [GitHub Actions #5226](https://github.com/xkszds/badcat-legado-client/actions/runs/47679416698); exact HEAD 9c5c88746fd140dce9818922c5d08d6c203409b8; overall FAILURE / NOT ACCEPTED.
- Passed: focused BookSource import tests; pinned chapter identity/ReadConfig; pinned model/lifecycle; upstream App compile/JVM ABI; Room/RuleData API35 persistence; Debug APK assembly and RuleAnalyzer DEX verification.
- Blocking failures: 550 App unit tests / 2 active-scope dynamic-header assertions; Android aggregate import instrumentation failed with “No public aggregate descriptor bundle could be imported”; SlotMap API28 patched-runtime gate had a test-name/evidence mismatch after four actual probe methods passed, so patched API28 acceptance is inconclusive and API35 proof was skipped.
- Public-source report: 54 explore attempts / 11 passes / 43 failures; 5 full E2E passes. Not broad-source acceptance.
- Debug APK artifact ID 16001590510; APK SHA-256 ccd84e7a8431988d6f20f3fdc41a9f0970f79014b705dce97b80c9dab8c9aa5c; 16 DEX files; RuleAnalyzer class verified. Build artifact exists but must not be described as a fully accepted compatibility APK.
- Next: fix the dynamic-header test/runtime contract, diagnose production aggregate bundle import failure, repair SlotMap proof's test-name/evidence gate, and rerun the full required validation graph on the new exact HEAD.

## R3 full validation blocker repair registration — 2026-12-07

- Task: R3-FULL-VALIDATION-BLOCKER-REPAIR-20261207-002; audit: task-r3-full-validation-blocker-repair-20261207-002.md.
- Starting HEAD: d780249f0383e673b3ee6bc5737339401edd8e76; same integration branch and pinned Legado SHA.
- User delivery rule: no APK delivery until all required gates pass on the same exact HEAD.
- Scope: repair Run #5226's two dynamic-source-header JVM regressions, diagnose and fix public aggregate import failure through the production Android importer/catalog, and reconcile SlotMap API28/35 JUnit evidence with the actual four checked-in instrumentation methods. Exact files and acceptance are listed in the audit.
- Scope amended to include android-build.yml solely to make same-branch runs mutually exclusive and ensure the cancellation guard identifies the workflow by its path; no unrelated CI behavior changes. Status: REPAIR IN PROGRESS.

## R3 full validation checkpoint — Run #5234 and retry #5238 (2026-12-07)

- #5234 / `47697411828` at `4a06f47ab001e9a4c16fd7d11d01c81aecca5f33` failed and is not accepted. BookSource-focused, pinned model/lifecycle, upstream compile/ABI, Room persistence, and chapter/ReadConfig jobs passed; App unit suite had one failing injected-transport test, and API28/API35 androidTest compilation stopped on an undefined test context identifier. SlotMap runtime classification was not reached.
- Follow-up corrections: androidTest isolated storage now uses its defined target app context; the injected ajax test runtime now routes through the recording HTTP client with the pinned URL/request factories; SlotMap original verifier classifier now matches the previously recorded `Object[]` verifier type literally.
- Follow-up exact source HEAD: `db2d991aaae1108e1fc27aa3bab54ee1a1f4efb3`; current full validation #5238 / ID `47699270794`. Do not borrow #5234 passes as acceptance for #5238; inspect all gates and evidence on #5238's exact SHA.
- APK delivery remains blocked until the full required validation graph passes on one exact SHA.


## 2026-12-07 — Run #5242 verification and next public-source runtime blockers

- Exact validation SHA: `e8f092e67c5a81c185a9d4e2f295fcd38a9fb93a`; Run #5242 / ID `47703186137`; overall configured workflow SUCCESS.
- Verified: App JVM 574/574; focused BookSource import 72/72; API28 and API35 WebView host 6/6 and RuleAnalyzer 16/16; patched SlotMap 4/4 on API28 and API35; upstream fork JVM promotion/concurrency tests and D8 minSdk28 proof pass; API35 network import instrumentation 1/1.
- APK DEX proof confirms pinned `io.legado.app.model.analyzeRule.RuleAnalyzer` class definition and 16 DEX files. Diagnostic APK hash `b8bbd386adae95e251052777e9a02d3417aceeac10a90ce00eb931cc965ff5a5`; do not deliver it.
- Public-source E2E is not accepted: 80 descriptors imported / 80 searches attempted / 5 complete search→detail→TOC→content; 54 Explore categories attempted / 11 passed / 43 failed. The test currently asserts only one complete source, not broad-source parity.
- Proven runtime gap: AnalyzeUrl `webView` / `webJs` options are rejected by `LegadoUrlResolver`, even though the Android host WebView service is injected into Rhino. This is an integration gap, not a site failure.
- Real-source CSS parser failures include `Index: 1, Size: 1` from the wrapped upstream CSS evaluator. Reproduce exact descriptors/responses and compare against the pinned upstream before changing behavior.
- 19 stage timeouts are caused by the campaign harness's hard-coded 15s/20s timeout. The pinned HTTP default is 60s; add phase timing to distinguish request wait, decode, CSS/XPath/JSON parsing and Rhino execution. Investigate parser/runtime execution first.
- Some Explore failures are missing/empty `ruleExplore.bookList` source configuration and must be classified as unconfigured rules, not as missing runtime API. Pinshuzhai Python smoke's raw descriptor URL returned 404; external endpoint-only probe, not in-app E2E.
- New registered task: `R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003`; audit `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`; status IN PROGRESS. It covers typed AnalyzeUrl WebView handoff, CSS differential repair, phase timing and campaign/source-failure accounting.
- Overall Runtime-3.0 Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO. Full Legado compatibility and APK delivery remain blocked.


## 2026-12-07 — R10 network importer pinned-upstream transport correction

- User explicitly directed that BookSource import network security boundaries match the pinned Legado source; no independently invented restrictions.
- Re-read fixed upstream files directly from GitHub at `330e606c4d57e08adc056ff8ab7a4132c784da9a`: `HttpHelper.kt`, `SSLHelper.kt`, `DecompressInterceptor.kt`, `OkHttpUtils.kt`, `ImportBookSourceViewModel.kt`, and `BookSourceImport.kt`.
- Confirmed upstream: trust-all certificate manager; always-true hostname verifier; HTTPS-to-HTTP redirects enabled; OkHttp redirect/retry defaults; no import-level credential URL rejection; 15s connect/write, 60s read/call; UA marker removes the header; transparent gzip/raw-deflate/Brotli; exact application/zip first-entry extraction; non-2xx response bodies continue to parser; import uses default UTF-8 bufferedReader decoding.
- Current Badcat importer and its tests are being aligned through a dedicated OkHttp client. The 32 MiB body cap remains explicitly marked as a Badcat resource limit and compatibility difference.
- The current base SHA before this amendment was `0c66dc87ea5f40e6cc8b951dfc095b418f98a5b0`. Existing Run #47736888354 is not evidence for this new change; its BookSource-focused 72/72 job passed, while the overall workflow failed in independent Reader/Rhino-artifact/catalog-lifecycle/actionlint/storage gates.
- No workflow YAML, branch structure, or main branch is changed. Validation is through the existing GitHub Android Build on the new exact SHA.


## 2026-12-07 — user-reported large BookSource catalog freeze/crash

- Task: repair management-screen freeze/crash after importing a large collection.
- Exact start HEAD: `c0ef815ab9d255235214caa8d2803d1c83441cf6`; branch unchanged; pinned Legado SHA unchanged.
- Confirmed root cause: management screen materialized every full source descriptor and synchronously built every row's controls on the UI thread inside a ScrollView.
- Implemented streaming lightweight metadata index, on-demand full descriptor load for login-check action, and 30-row pagination. Existing catalog contents are preserved.
- Added 1,200-source Robolectric regression coverage; not yet executed on the resulting commit. Task remains IN PROGRESS; first-layer validation only.

## 2026-12-07 — large BookSource import memory and merge correctness

- Task: `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005`; registration audit: `docs/audits/task-r3-large-booksource-import-20261207-005.md`.
- Registration HEAD before this checklist update: `c7bb8ebaf2f26c6fa5df2585c1b64c854d928d92`; current branch remains `integration/legado-upstream-runtime`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Confirmed: current limit is 5,000 descriptors (not 1,000), 32 MiB document/catalog, sourceUrls default 100 / max 500. These are host limits, not upstream import limits.
- Confirmed remaining peak-memory path: coordinator and codec return a full descriptor List; catalog import reads all existing descriptors, creates a merged LinkedHashMap, and publishes a full snapshot. Streaming JSON parsing and file output alone do not make the end-to-end pipeline streaming.
- Confirmed upstream import behavior: update timestamp comparison, default selection of new/updated sources, optional preservation of local name/group/enabled/enabledExplore/customOrder, source replacement processing, and DAO REPLACE keyed by bookSourceUrl. Current host direct import does not provide the full comparison/preservation workflow.
- Scope: bounded staged/streaming import and merge; preserve AtomicFile rollback, all existing records/unknown fields, source invalidation and runtime snapshot correctness; add large corpus and interrupted-write regression coverage. Capacity limits are to be measured before changing, not raised speculatively.
- Acceptance: focused import/catalog tests, then only the user's first-layer Third-category gates (contract, fixed Rhino dependency verification, restricted Rhino host tests, Third-category App unit tests). No eight-category full acceptance for this task until the whole designated category is complete.
- Status: REGISTERED / IN PROGRESS; no code changes or test results are claimed yet.

## 2026-12-07 — large BookSource import merge implementation checkpoint

- Task `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005`; implementation snapshot HEAD `85dd3122c5541e1414ca955986be78776d939509`.
- Catalog merge now streams existing catalog records into AtomicFile rather than materializing the old catalog and merged full-descriptor map; revision hashes are published without a second full BookSource snapshot. Existing order, DAO duplicate last-write-wins behavior, atomic rollback and source invalidation are retained in code.
- Pinned import update comparison is now applied: existing records update only for strictly newer `lastUpdateTime`; local `customOrder` is preserved. Upstream keep-name/group/enable preferences default false, so these are optional compatibility preferences rather than unconditional defaults.
- Added large merge and update-selection lifecycle tests; execution remains unverified. Incoming list materialization, 32 MiB/5,000 limits, manifest limits, and full-list setEnabled/remove/export paths remain open. Status IN PROGRESS; do not claim the large-import crash fully fixed.

 
### 2026-12-07 — large BookSource import streaming checkpoint

- Task R3-LARGE-BOOKSOURCE-IMPORT-20261207-005 remains IN PROGRESS. Production Activity and importJson entrypoints now decode JSON arrays incrementally, stage descriptors to a temporary disk spool, and atomically merge the spool with the existing catalog. The spool holds only an ID/offset index in memory and preserves duplicate last-write-wins ordering, newer-timestamp update selection, local customOrder, and raw unknown fields.
- Focused tests have been added for callback decoding, sequential manifest children, a 2,000-record staged merge, the 5,000-source capacity boundary, large-catalog mutations, and UTF-8 size accounting. They are authored, not yet run; no test/CI pass is claimed.
- all() and exportJson() still materialize complete results by contract. Network/file input APIs still expose bounded full String/byte buffers; 5,000/32 MiB caps have not been re-evaluated; 1,200/5,000/10,000 management reopen tests and exact-HEAD first-layer verification remain pending.


## 2026-12-07 — large BookSource import revalidation / compile blocker

- Revalidation inspected GitHub Actions #5286 / Run ID `47755014925`, whose code SHA is `1b8fc23e4590ff3a9551a2b006cfde1579e88c98`; current branch HEAD at inspection is `1bebf0b45b681faa9c6c0370f730bccdf294cf15`. The run is not exact-current-HEAD evidence.
- The focused BookSource import job failed at App Kotlin compilation with seven diagnostics in `FileBookSourceCatalog.kt`; no BookSource import assertions ran. Prepared corrections cover internal visibility, instance-scoped revision hashing, cleanup collection type and allocation-free UTF-8 accounting. A 10,000-source overflow/no-data-loss regression is added but unexecuted.
- The focused catalog lifecycle job failed before tests because its artifact restore step stages upstream HtmlUnit `.4`, while the Android module requires patched `.4-badcat.1`. The WebView-focused job reports the same missing patched artifact. These are workflow/dependency-staging blockers, not failed catalog assertions or proven Rhino host behavior. No workflow file is changed in this task.
- Network responses and selected local files still enter as bounded whole-body buffers; manager index still materializes one full source object at a time. Those remain memory-pressure gaps for the large-import task; no capacity increase is authorized or claimed.
- User's explicit instruction: ask and receive explicit approval in the current conversation before starting eight-category full acceptance. Do not push a commit that automatically starts it before approval.
- Task `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005` remains IN PROGRESS / NOT VERIFIED; this checkpoint is not acceptance evidence.

### 2026-12-07 — before-push CI gate for large BookSource import repair

- Run #5286 / `47755014925` completed FAILURE on old code SHA `1b8fc23e4590ff3a9551a2b006cfde1579e88c98`; current integration branch has no active queued/in-progress runs at the latest check.
- The existing Android Build workflow is push-triggered for app source/test changes (only docs paths are ignored), runs the second-layer Reader workflow and the third-layer Runtime workflow, and uses `cancel-in-progress: true` plus a superseded-run cancellation job. A push is therefore not a first-layer-only validation.
- The prepared source/test repair has not been pushed. No workflow was changed and no CI was cancelled. Obtain explicit user approval before any push that starts eight-category complete acceptance; the user's approval gate takes precedence over automatic workflow behavior.


## 2026-12-07 — 验证层级纠正与第一层范围门禁

- 用户已明确：验证只有两层。第一层包含自写功能/契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试、第三类 App 单元测试；第二层是 8 大类完整验收。
- “第三类”指 Legado Runtime 产品类别，不是第三验证层。此前工作流 job 名称“Third-layer Legado Runtime”属于错误命名，已在本任务的工作流修正中映射为第二层 8 大类验收门禁。
- 当前任务只执行第一层；push/default workflow 必须将第二层 Reader 与 8 大类 Runtime 验收保持 skipped。只有用户在当前对话明确同意第二层后，才可手动启用输入。
- 第一层实际执行项仍以 docs/required/03-LEGADO-VALIDATION-2026-12-06.md 与本任务登记范围为准；不把未执行项记作通过。


## 2026-12-07 — large BookSource import task and final validation-layer boundary

- Current active repair: R3-LARGE-BOOKSOURCE-IMPORT-20261207-005; task audit: docs/audits/task-r3-large-booksource-import-20261207-005.md. Status remains IN PROGRESS / NOT VERIFIED.
- The final Layer 1 list is exhaustive: self-written feature/functionality and contract tests; fixed-version Rhino dependency verification; restricted Rhino host tests; Third-category App unit tests. All other validation/build/acceptance is Layer 2, including API 28/35 device/emulator tests, WebView instrumentation, APK/DEX, G2d probes, broad public-source checks and full source E2E. API 28 remains the minimum supported Android API; its compatibility validation is Layer 2.
- The Android Build workflow had still run Layer 2 steps inside the default first job despite gating the two reusable acceptance jobs. Workflow has now been corrected so non-first-layer steps require the explicit run_eight_category_acceptance input; the default path contains only the four Layer 1 items and test evidence upload. The aggregate job still evaluates Layer 1 on default push. First-layer job ID is first-layer-validation.
- Run #5287 / 47758322617 on SHA f04138a1e09c0af695c78af07cb43a23797effe4 predates this workflow correction and remains active; do not cancel without user instruction. Contract tests and pinned Rhino dependency verification passed; Third-category App unit tests failed; API 28 ran and API 35 was still running at last inspection. This run is not current-HEAD acceptance evidence.
- Exact corrected workflow commit / code HEAD: 0d7055af084172b8d135dfadb451528326433fb5; first-layer-only Run #5289 / 47760367915 is pending on that SHA. Do not count it as passed until its jobs/steps and JUnit are inspected.


## R3 large book-source import / source-manager reopen repair — 2026-12-07

- Task: `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005` (registered audit: `docs/audits/task-r3-large-booksource-import-20261207-005.md`).
- Confirmed reopen bottleneck: `FileBookSourceCatalog.listIndex()` previously materialized every complete source JSON object (including large rule/script fields), converted it to text, and decoded the full model merely to create lightweight list rows. The UI's 30-row paging did not prevent this full-catalog parse/allocation.
- Current repair changes the index to read only list metadata via `JsonReader` and skip large rule/script/unknown values. The 1,200-source regression fixture now includes 4 KiB each of `mainJs`, `jsLib`, and nested rule data.
- Superseded by the later Reader transport repair: production network/file JSON now streams into disk staging; only JS documents and the current source object are materialized. The 32 MiB/5,000-source/manifest caps remain Badcat-specific differences from upstream.
- Status: code patch authored, not yet executed. No CI or APK build was started. Validation must remain Layer 1 only (the four permitted items); all API/emulator/APK/large real-source acceptance is Layer 2 and remains unauthorized.


- R3 import transport repair: JSON network/file responses flow as bounded Readers into callback decoding and disk staging; manifest children remain sequential and share the aggregate UTF-8 budget. Direct EditText input is read from its existing CharSequence without an extra full String copy. JS documents and the current individual JSON source object remain per-document materialized. Added Reader/manifest and bounded-HTTP regression coverage. Not yet tested; no CI or APK build started.


## R3 large BookSource import — implementation checkpoint 2026-12-07

- Current branch HEAD: `68db9fe7f9d0e39c44680969499dd7c5774d6497`; audit: `docs/audits/task-r3-large-booksource-import-20261207-005.md`.
- Source-manager reopen now indexes only metadata and skips large script/rule fields. Network/file import streams JSON Readers into disk staging; direct pasted text avoids a second full String copy. Manifest child URLs remain sequential.
- The previous #5289 App-unit failure (2 tests) was traced to incorrect test expectations versus pinned upstream OkHttp 5.4.0: URL user-info does not synthesize Authorization, and a 205 response with a payload is rejected. The assertions were corrected after checking pinned upstream `OkHttpUtils.kt` and `DecompressInterceptor.kt`.
- Tests authored: 1,200-source heavy-payload index; existing 5,000-source limit/10,000-source rejection; Reader manifest/aggregate-budget; HTTP Reader and bounded response; JSON nesting parity. None has been run on this exact HEAD.
- No current-head CI, APK, device test, or Layer-2 acceptance was started. Task remains IN PROGRESS / NOT VERIFIED.


- Workflow boundary correction: `:legado-runtime:testDebugUnitTest` is now explicitly second-layer gated because it is the upstream runtime model suite, not one of the four allowed first-layer items. The self-written integration-contract suite remains first-layer/default.


- Latest workflow boundary verification (2026-12-07): branch HEAD `9380f7d10c4be8d5050bc7eac64551e5284cb0bd`. Default path runs self-written contract tests, pinned Rhino dependency verification and Third-category App unit tests; upstream Legado runtime model unit tests are approval-gated as Layer 2. No CI run exists on this exact HEAD; source/import repair remains unverified.


- R3 follow-up memory review: list-index parsing skips the potentially large `loginCheckJs` value instead of materializing it; catalog merge decodes existing parsed JSON objects directly (no stringify/reparse cycle); UTF-8 byte accounting avoids transient byte arrays; page filtering retains only the visible 30 rows. Extended the 1,200-source heavy-payload fixture. Not yet executed on exact HEAD.


## 2026-12-07 — R3 persisted-catalog UTF-8 integrity repair

- Found a strictness regression in the shared openCatalogReader(): default UTF-8 replacement decoding differed from the strict decoder used by readSources(). Corrupt local bytes could therefore be accepted by list/import/mutation paths and rewritten.
- Changed the persisted-catalog reader to report malformed/unmappable UTF-8 and added a lifecycle regression asserting failed indexing/import and byte-for-byte AtomicFile rollback preservation.
- The regression is authored, not executed; exact-HEAD Layer-1 validation remains pending. No CI or Layer-2 validation was started.


## 2026-12-07 — bounded source-manager page materialization repair

- Follow-up audit found that the prior lightweight index still returned and sorted metadata for every stored source, even though the Activity displayed only 30 rows. The first screen entry therefore retained up to 5,000 metadata objects unnecessarily.
- Added FileBookSourceCatalog.listIndexPage(query, pageIndex, pageSize): catalog scanning remains on Dispatchers.IO; it counts total/enabled/matching sources while a reversed priority queue retains only the sorted window needed for the requested page. First-page retained metadata is capped at 30 rows.
- SourceCatalogActivity no longer stores the complete metadata index. Search, previous/next navigation, refresh after import/mutation, and page rendering request only the visible page. The existing customOrder ASC + originalIndex ASC order and case-insensitive name/URL search are preserved.
- Added regression coverage for 1,200 descriptors carrying 4 KiB mainJs, jsLib, loginCheckJs and nested rule payloads; verifies first/second page boundaries, bounded page result size, metadata-only rows, enabled/total counts, tied customOrder ordering and search-before-pagination.
- Code HEAD: 5dbf53df056ef046b012e0e973610acf8cdc64be. Changed files are limited to FileBookSourceCatalog.kt, SourceCatalogActivity.kt, FileBookSourceCatalogLifecycleTest.kt, and this task documentation.
- Validation status: tests have NOT been executed; no CI, server, APK, device or Layer-2 validation was started. This is an implementation checkpoint, not proof that the reported device freeze/crash is resolved.
- Remaining: each page request still scans the persisted catalog to compute exact counts/order, so CPU and disk read time remain O(N), although retained page metadata and Android rows are bounded. The 32 MiB/5,000-source/manifest caps and upstream import-preview/selection parity remain open. Exact-HEAD first-layer tests are pending.


## 2026-12-07 — stale page-scan cancellation and current implementation status

- Added cooperative cancellation checks every 32 catalog records in the page scan. Rapid search edits or navigation cancel the prior page job; the prior scan now exits promptly rather than continuing to consume IO/CPU behind the catalog mutex.
- Final implementation HEAD before this documentation update: dd10e549199704f1b1b290a09e8ac1c914d198ee.
- Validation remains NOT RUN on this exact code HEAD. No CI run, server, APK, device test or second-layer acceptance was started. Do not interpret the implementation commits as proof of a runtime fix.
- Remaining technical cost: each page/search request scans the persisted JSON catalog to calculate exact total/enabled/matching counts and identify the sorted page. Retained metadata is bounded by the requested page window, but scan time remains proportional to catalog size. A persisted sidecar index or measured device optimization is not part of this repair pass.


## 2026-12-07 — bounded sourceUrls manifest parsing implementation checkpoint

- Static caller review found the top-level sourceUrls manifest path materialized the entire root JsonObject and then its full JsonArray/List<String> before checking the coordinator's 100/500 URL limit. A valid but very large manifest could therefore allocate a large Gson tree/list before rejection.
- Added `LegadoBookSourceCodec.forEachImportDocumentBounded` for Reader inputs. It reads the top-level object field-by-field, parses sourceUrls entries sequentially, and throws immediately when the caller's URL ceiling would be exceeded. The previous `forEachImportDocument` signatures remain as compatibility wrappers using the codec's default ceiling; ordinary BookSource object fields and non-primitive sourceUrls coercion remain preserved.
- `BookSourceImportCoordinator.decodeReaderEach` now passes its configured `maxManifestUrls` directly into the bounded parser. The later count check remains as a defensive invariant. Added a 2,000-URL regression test with a tracking Reader asserting early stop, no child fetch, and the expected limit error.
- Implementation HEAD: `0c767e0f1653686a6f94c6008ab1bbae0f0da358` (branch `integration/legado-upstream-runtime`). Changed files: `LegadoBookSourceCodec.kt`, `BookSourceImportCoordinator.kt`, `BookSourceImportCoordinatorTest.kt`, and this task audit.
- Static review only: no tests or build were executed; no CI, server, APK, device, or Layer-2 acceptance was started. Exact-HEAD first-layer validation remains pending.
- Remaining bounded-memory caveat: each individual BookSource object is still materialized as one Gson object/model plus its `rawJson` string before being written to staging; staging currently creates a UTF-8 byte-array copy per source. Aggregate input is capped at 32 MiB, but peak memory for a single unusually large descriptor has not been measured. Existing-catalog merge parses one full existing descriptor at a time. Do not claim measured OOM safety until focused tests and memory profiling establish it.
- Other open R3 gaps remain: upstream import preview/selection and source replacement-rule parity; host-specific 32 MiB/5,000 source/100-or-500 manifest limits; and real-device manager reopen/import behavior.


## 2026-12-07 — large BookSource import staging follow-up

- The staging spool no longer creates a full UTF-8 byte-array copy when appending a descriptor or a full record-sized byte array when reading it. It writes and reads each length-prefixed record through bounded streams and a strict UTF-8 Reader.
- The codec can decode one staged object directly from a Reader with nesting/trailing-data checks; customOrder/enabled transformations decode the already-parsed JsonObject without a serialize-then-reparse cycle.
- Added a large CJK/emoji descriptor staging round-trip regression fixture and unknown-field preservation assertion.
- Static review only; tests remain unexecuted. This does not prove OOM safety: the current source object, Gson tree and canonical rawJson String are still materialized once per descriptor. No CI, APK, device or second-layer validation was run.


## 2026-12-07 — staged merge avoids losing-record materialization

- R3 merge follow-up at base HEAD `405fe76872eb5c2abb3326e649f10d58dedf509f`: staged offsets now retain each incoming descriptor's decoded update timestamp. Existing catalog records are validated through a metadata-only codec path. The incoming full descriptor is decoded only when its timestamp is strictly newer; the existing local `customOrder` remains authoritative. Older/equal incoming descriptors do not allocate their full rule/script model and raw JSON representation during merge.
- Added a regression for older incoming timestamps preserving the local name, timestamp, customOrder and unknown fields. The test is authored but not executed. No CI, server, APK, device, or Layer-2 validation was started; R3 remains IN PROGRESS / NOT VERIFIED.

## 2026-12-07 — latest R3 merge-memory review at HEAD 0e4a51e81a0037cef10830a5676bb2957c05e399

- Latest source commit: `0e4a51e81a0037cef10830a5676bb2957c05e399` (`[skip ci] fix: avoid materializing losing staged sources`). It records incoming `lastUpdateTime` in the disk-stage ID/offset index and avoids decoding a staged incoming descriptor when its timestamp is not strictly newer than the local descriptor. The local descriptor and `customOrder` remain authoritative for older/equal timestamps.
- Follow-up source review found the staged merge still calls `JsonParser.parseReader(reader)` for each existing catalog record, constructing a complete `JsonElement`. For a newer incoming record, the old JSON tree remains live while the staged incoming descriptor is decoded and `withCustomOrder` creates another JSON tree/model representation. For a non-newer record, the old tree is serialized back to a String before append. Thus the latest commit reduces one avoidable incoming decode in the losing case but does not remove the existing-record tree or peak overlap in the winning case.
- Source-manager page lookup still scans the entire persisted catalog to calculate exact counts and sorted page membership on every open/search/page navigation. It retains only the requested page window, but CPU/disk work remains O(N); no persistent sidecar index has been designed or measured.
- Status: R3 remains IN PROGRESS / NOT VERIFIED. Existing regression tests are authored but have not been executed on this exact HEAD. No CI, server, APK, device test, or Layer-2 validation was started.
- Next bounded task within the existing R3 allowlist: design and test a token-streaming existing-record merge path that extracts only `bookSourceUrl`, `lastUpdateTime`, and `customOrder`, preserves unknown JSON values, validates the same depth/field/type constraints, and streams the old descriptor directly to the AtomicFile writer whenever the old descriptor wins. Preserve AtomicFile rollback, source revision calculation, duplicate identity behavior, catalog order, and local customOrder. Do not change import security or host capacity limits in this step.


## 2026-12-07 — R3 staged-merge peak-overlap mitigation (unverified)

- Implementation commit: `1f8489570bb5338d7daeb30422cb458e77ae2949`.

- At branch source checkpoint `6fb1164a07d1ae73f1b00ddbb9144ac17187829d`, the existing-catalog merge retained a full old `JsonElement` in the caller while decoding a newer staged descriptor. The merge has been restructured so the old tree is confined to a short-lived inspection function; only merge metadata crosses that boundary. A newer staged descriptor is decoded after that function returns, and the losing old descriptor is no longer serialized to a String.
- The old-wins path still emits the same normalized Gson JSON String, preserving unknown fields and the existing raw-JSON revision hash input. Timestamp comparison, duplicate incoming-ID handling, catalog order, local `customOrder`, AtomicFile rollback, revision publication and invalidation remain unchanged by design.
- Added a 256 KiB old/new script production-path regression for newer-wins selection and local `customOrder` retention.
- This is not token-streaming: one full old `JsonElement` is still parsed at a time; old-wins still allocates a normalized String. Heap peak is not measured. Token streaming remains deferred pending proof of duplicate-key, known-field/nested-rule validation, and revision-hash equivalence.
- Test authored but NOT RUN; no build/CI/server/APK/device/Layer-2 validation. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — R3 staged source customOrder applied before model materialization

- The strictly-newer merge path previously decoded a staged descriptor into a full model, then reparsed its `rawJson` and decoded a second model to apply the existing local `customOrder`. The staged Reader and pinned codec now support applying the integer override to the already-parsed JSON object before constructing the model/rawJson representation.
- This removes one redundant model decode and JSON parse from the winning update path. Existing source timestamp selection, local order preservation, unknown fields, canonical raw JSON revision calculation, and AtomicFile behavior are intended to remain unchanged.
- The production lifecycle regression checks the canonical `customOrder` field and verifies `SourceRevisionRegistry.isCurrent` immediately after catalog reload. Test authored but not yet executed; no CI/build/APK/device/second-layer validation is claimed.


## 2026-12-07 — R3 implementation snapshot 7073ee0 (unverified)

- Source/test commit: `7073ee0eaa57ace50fe2b96911852de4552e2128`.
- The staged merge applies the existing local `customOrder` directly to the parsed incoming JSON object before decoding the BookSource model, eliminating one redundant model decode and JSON reparse from strictly-newer updates.
- Regression asserts the stored customOrder, preservation of unknown fields, and agreement between the persisted descriptor's raw-JSON hash and the revision map published by import.
- No focused tests or first-layer validation have been executed on this exact commit. No CI, build, APK, device or second-layer acceptance is claimed. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — R3 manager-index structured exploreUrl allocation follow-up

- The management index now checks the non-blank state of `exploreUrl` without constructing a Gson tree/string when the field is an object or array; compact JSON representations of these structured values are always non-blank, so the displayed `canExplore` flag is preserved. Primitive and null handling remains unchanged.
- Added a 4 MiB structured-value lifecycle regression plus an empty-string behavior assertion. Authored only, NOT RUN; no memory profile is claimed. No CI/build/APK/device/Layer-2 validation was started. R3 remains IN PROGRESS / NOT VERIFIED.


## 4.3 R3 — large book-source import and manager reopen repair checkpoint (2026-12-07)

- The staged merge now streams canonical existing catalog objects from validated JsonReader to the AtomicFile output, extracts only source ID/timestamp/customOrder and validates known field contracts including nested ruleContent.maxBatchSize. It avoids a full old-source JsonElement and the old-wins normalized raw JSON String. Newer incoming records tentatively replace the old output segment using a flushed file-channel truncate before the staged source is decoded; AtomicFile rollback remains the outer transaction.
- The streaming merge preserves unknown JSON values and computes the existing raw-JSON SHA-256 while writing. Revision hashing for ordinary raw strings also uses a fixed 8 KiB UTF-8 buffer instead of a descriptor-sized byte array.
- The current manager page result is cached process-wide across catalog/Activity instances (at most 100 metadata rows) and invalidated after successful catalog writes. Reopening the same page avoids rescanning the full catalog; a different query/page or cold cache still scans on IO while retaining only the requested sorted window.
- Tests authored for canonical serialization parity, ruleContent maxBatchSize validation, large existing-source old/new timestamp merge and revision consistency, cache invalidation after import/enable/remove, and chunked UTF-8 digest equivalence. Existing 1,200/5,000/10,000 capacity coverage remains.
- **Not verified:** tests/build/CI/device memory and latency have not been run on the resulting HEAD. No CI was started or cancelled, no workflow changed, and no APK/Layer-2 work was performed. Keep R3 IN PROGRESS / NOT VERIFIED until exact-HEAD first-layer tests and device behavior are checked. Host caps remain 5,000 sources and 32 MiB.


- Implementation checkpoints: 316f7dad565c036b528ecab72a1b9166efd6d67e, eadcc540567d68da028e15fe710cc795f27e0b8e, and 6b04e10daba9e0e46b5f7278e5cec2363628f295. Latest implementation commit changes only the manager cache to retain one page rather than a full metadata index.


## R3 large BookSource import — first-layer verification checkpoint (2026-12-07)

- Authorized first-layer run #5290 tested trigger SHA `8703ce7f97db947fa45eb7db4f4a6de809d171fd` and failed: 540 contract tests ran, 3 newly added streaming-copy tests failed because the root JsonReader object was not opened before reading its fields.
- Corrective implementation commit: `bb9fc44a4bb5fe9e9378385fd975611fd5a7a165`, adding `reader.beginObject()` after the root token check. The fix is not yet verified.
- #5290 stopped at the contract test failure; pinned Rhino artifact verification and third-category App unit tests did not execute. Both second-layer jobs were skipped; no APK/device validation occurred.
- R3 remains IN PROGRESS / NOT VERIFIED. Next: focused codec/catalog/revision tests and then the authorized first-layer suite on the repaired exact HEAD. No eight-category acceptance.


## R3 large BookSource import — first-layer run #5291 follow-up (2026-12-07)

- Run #5291: [GitHub Actions](https://github.com/xkszds/badcat-legado-client/actions/runs/47829065626), exact tested SHA `bb9fc44a4bb5fe9e9378385fd975611fd5a7a165`, FAILURE.
- Contract unit tests passed; pinned Rhino dependency artifact restore and verification passed. Third-category App unit tests failed during Kotlin test compilation, before execution.
- Compiler root causes: duplicate `BookSourceNetworkImporterTest` class declarations across the java/ and kotlin/ test roots; two R3 lifecycle assertions incorrectly invoked `toEngineSource()` on the host `BookSource` instead of passing it directly to `SourceRevisionRegistry.isCurrent`.
- Test-only corrections: commit `1c02e6561091a9efdee1ff86c231c751454b8d6b` renames the bounded-response test class; commit `bcfe543d8c77c05d954b10093f4d8d89b38a31d4` corrects both revision assertions. No production or workflow files changed in these corrections.
- App unit tests have not yet been rerun; first-layer acceptance remains incomplete. Second-layer Reader/eight-category jobs were skipped as required. No APK/device/server validation. R3 remains IN PROGRESS / NOT VERIFIED.


### 2026-12-07 — R3 first-layer CI #5292 / #5293 results

- #5292 / Run ID `47830537444`, exact SHA `1c02e6561091a9efdee1ff86c231c751454b8d6b`: FAILURE. Contract tests passed; App test compilation failed on two remaining host `BookSource.toEngineSource()` calls, so App tests did not execute.
- #5293 / Run ID `47830543911`, exact SHA `bcfe543d8c77c05d954b10093f4d8d89b38a31d4`: SUCCESS. Pinned upstream source identity check, contract test task, pinned Rhino artifact restore/verification, and Third-category App unit suite all succeeded. App JUnit report summary: 575 tests, 0 failures, 0 errors, 0 skipped.
- Both second-layer jobs (Reader and eight-category acceptance) were skipped. No API 28/35, WebView instrumentation, APK/DEX, broad public-source, live-source, device, or memory/latency validation ran. #5292 was not cancelled.
- Results apply only to their exact SHAs. The green first-layer result on #5293 does not close R3's import/reopen runtime symptom; task remains **IN PROGRESS / NOT VERIFIED** pending remaining focused large-corpus and real-device evidence.
- Audit details: `docs/audits/task-r3-large-booksource-import-20261207-005.md`.


### 2026-12-07 — R3 production-path large-import stress fixtures

- Added exact production-path tests for a lazily generated 5,000-source JSON Reader through coordinator, disk staging, AtomicFile merge, manager paging and on-demand descriptor loading. Each record carries script/rule/unknown-field payloads.
- Added a 10,000-source Reader overflow test confirming the parser stops at the 5,000-source host cap and leaves a pre-existing catalog untouched without committing the partial stage.
- Tests are authored and await exact-HEAD first-layer validation. No production implementation or workflow was changed; Layer 2 remains skipped/unauthorized. See the R3 task audit.


### 2026-12-07 — R3 first-layer CI #5294 failure and test-only repair

- #5294 / Run ID `47832805331`, exact SHA `bb0a70018042d8ac3aa4e164c7c0e7878a13f23f`: FAILURE. Pinned upstream identity, contract tests, pinned Rhino artifact restore and verification all passed. App unit-test compilation failed before JUnit because of over-escaped JSON field-name assertions and an invalid Kotlin call form for Java `String.getChars` in the new lazy Reader stress fixture.
- Test-only repair: correct Kotlin JSON string escaping and use `toCharArray().copyInto(...)` for Reader chunk copying. Production implementation and workflows are unchanged. Exact-HEAD first-layer rerun pending; Layer 2 remains skipped. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — R3 large BookSource import first-layer run #5295
- Run #5295 / ID `47833859897`, exact SHA `c52ad5ed1b3335a0f89936d2e779e085db621e6f`: FAILURE. Upstream identity check, contract tests, and pinned Rhino artifact restore/verification passed. Third-category App suite executed 577 tests with one failure.
- The only failure was a test assertion expecting Chinese `超过限制`; the pinned codec actually emits `Book-source document exceeds the 5000 source limit`. This is an assertion-message mismatch. The 10,000-source test's later checks (5,000 staged records, early stop, and preservation of the old catalog) were not reached and remain unverified.
- A test-only wording correction is prepared; no production or workflow change. Reader and eight-category jobs stayed skipped. R3 remains **IN PROGRESS / NOT VERIFIED**; no device import/reopen or memory/latency evidence exists.


## 2026-12-07 — R3 first-layer CI #5296 passed
- [GitHub Actions #5296](https://github.com/xkszds/badcat-legado-client/actions/runs/47838413393), exact SHA `2627fbe02df7e3fdcd90d2eceb4402cc66d97739`: SUCCESS. Pinned upstream identity check passed; `:integration-contract:verifyPinnedLegadoRuntimeJar` and `:integration-contract:test` passed; fixed pinned Rhino artifact restore and verification passed for `5.3.0-legado.4-badcat.1`.
- Third-category App unit suite passed: 577 tests, 0 failures, 0 errors, 0 skipped. Both 5,000-source staged-import/page/load and 10,000-source overflow/early-stop/no-partial-commit production-path regressions executed successfully.
- Second-layer Reader and eight-category jobs remained SKIPPED. No API 28/35, WebView instrumentation, APK/DEX, public/live source, device import/reopen, or memory/latency evidence was produced. Host caps remain 5,000 sources and 32 MiB.
- First-layer gate is green on that exact SHA; R3 remains **IN PROGRESS / NOT VERIFIED** pending remaining compatibility audit and device behavior evidence. Do not infer the user's freeze/OOM symptom is resolved from unit tests alone.


## 2026-12-07 — strengthen 5,000-source cold manager-reopen coverage
- Review after #5296 found the 5,000-source stress fixture used only a small payload. The generated production Reader now emits a mixed distribution: every tenth source has approximately 4 KiB each in `mainJs`, `jsLib`, and nested rule data; the rest remain small, keeping the aggregate below the 32 MiB cap.
- The 5,000-source test explicitly clears the process page cache and requests the first page through a new catalog instance, exercising cold manager reopen. This test-only refinement needs a new exact-HEAD first-layer run; no production/workflow changes. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — R3 first-layer CI #5297: strengthened cold manager reopen

- Run #5297 / Run ID `47841858840`; exact SHA `66e60f9b6259b2e86610337f77ce19f1fbc9e081`; SUCCESS. Pinned upstream identity check, `:integration-contract:verifyPinnedLegadoRuntimeJar`, `:integration-contract:test`, fixed Rhino artifact restore/verification and third-category `:app:testDebugUnitTest` all passed.
- App JUnit summary: 577 tests, 0 failures, 0 errors, 0 skipped. The suite executes the strengthened 5,000-source mixed-large-payload production import and cold manager-reopen regression (cache invalidation plus a new catalog instance), as well as the 10,000-source overflow/early-stop/no-partial-commit regression.
- Second-layer Reader and eight-category jobs were SKIPPED. No API 28/35 or WebView instrumentation, APK/DEX verification, public/live-source E2E, physical-device import/reopen, or memory/latency profiling ran.
- Exact-HEAD first-layer validation only; no claim that the user's device freeze/OOM is resolved. R3 remains **IN PROGRESS / NOT VERIFIED**; 5,000-source and 32 MiB host caps remain.


## 2026-12-07 — R3 near-cap 5,000-source cold-reopen fixture (pending validation)

- Corrected the prior fixture-size characterization: #5297's every-tenth large-record distribution was approximately 6.85 MiB, not near the 32 MiB cap.
- The new test fixture uses every-second large records and asserts the lazily generated JSON stream is between 30 and 32 MiB (approximately 31,745,561 bytes / 30.27 MiB, about 94.6% of the 32 MiB limit). Each large record carries ~4 KiB each in `mainJs`, `jsLib`, and nested rule data. It still tests 5,000-source staged import, cache invalidation, a new catalog instance and cold manager-page loading without constructing a full fixture String.
- Static Activity call-path review confirms network import uses the same decode/stage/atomic-catalog path through `fetchEach`; no real HTTP transport test is claimed by this fixture.
- Exact-HEAD first-layer validation is pending. No production/workflow change; R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — R3 first-layer CI #5298: near-cap 5,000-source cold reopen

- Run #5298 / ID `47845406311`; exact SHA `3b3ffba4fad03b0ef11349361a432b8daf4f077a`; SUCCESS. Upstream identity, authentic Legado model contract, fixed Rhino dependency restore/verification, and third-category App unit suite passed.
- JUnit: 577 tests, 0 failures, 0 errors, 0 skipped. The suite executed the 5,000-source ~30.27 MiB lazy Reader fixture and 10,000-source overflow/early-stop/no-partial-commit regression.
- The 5,000-source fixture covers staged parsing, atomic catalog merge, cache invalidation and a new catalog instance's first manager-page load. It is host JVM/Robolectric evidence, not physical-device memory or ANR evidence.
- Second-layer Reader and eight-category jobs were SKIPPED; API 28/35, WebView, APK/DEX, live-source and device tests did not run. Import-selection/local-preference parity and measured memory/latency remain open. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — selected-file import UTF-8 parity correction (pending validation)

- Fixed a concrete difference against pinned `ImportBookSourceViewModel`: selected URI/file imports now use UTF-8 replacement decoding like upstream `bufferedReader().readText()`, rather than strict malformed-byte rejection. Added a focused regression for malformed UTF-8.
- Network import already used UTF-8 replacement decoding and its transport tests passed in #5298. This new selected-file change requires a new exact-HEAD first-layer run.
- Still open: upstream per-source import selection and search, select-new/select-update, keep-name/group/enabled preferences, group assignment/remembering, and source-replacement processing. Host currently auto-commits new/strictly newer records; customOrder is always retained. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 4.5 R3 BookSource import — public bundle Gson compatibility repair

- **Task ID:** `R3-BOOKSOURCE-GSON-IMPORT-COERCION-20261207-006`
- **Evidence:** #5245 / Run ID `47722957967` fetched all five public bundles; four imported. `Shidahuilang-large` (2,973 descriptors, 16,138,248 bytes) failed at source index 0 because its numeric `lastUpdateTime` was encoded as a JSON string. Full-corpus inspection found eight quoted Long timestamps and four descriptors with empty-array rule fields.
- **Root cause:** host-only strict validation diverged from pinned Gson: Long adapters accept numeric strings; six rule adapters map arrays to null; Boolean adapters accept strings; IntJsonDeserializer has numeric-only/coercion semantics. Streaming catalog merge duplicated the timestamp/rule-array rejection.
- **Repair scope:** codec decoding, streaming catalog merge coercion, focused contract tests, the R3 large-import audit and this overview. No workflow/branch changes, no TLS/security changes, no cap changes, and no public source script execution.
- **Status:** implementation prepared; focused and Third-category first-layer exact-HEAD validation pending. The historical public campaign is not rerun as part of first-layer validation.


## 2026-12-07 — Search URL normalization / legacy escape charset repair (R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003)

- User narrowed the active defect target to novel search failures (not source import).
- Starting exact HEAD: `624af4ce603ddae4cad003ed9c5cd932f1345fe9`; pinned Legado SHA unchanged.
- Corpus review confirmed two app-side search URL compatibility gaps: 多多书院 provides an absolute `searchUrl` while its unrelated legacy `baseUrl` has a malformed double-hash fragment; 铁血读书 uses pinned Legado `charset="escape"` query encoding, but host resolver/request validation rejected it and request preparation could re-encode the resolved query.
- Repair: absolute HTTP(S) references bypass base parsing but continue rejecting unsafe schemes/credentials; relative references retain strict base validation. Escape-mode query encoding preserves the pinned `%uXXXX` output as URI-safe `%25uXXXX` wire text and suppresses resolved-query re-encoding while keeping POST body processing active.
- Regression tests updated in WebUrlResolver, LegadoUrlResolver and SourceRequestFactory.
- Verification pending: tests have not run; no CI, live-source E2E, API matrix, instrumentation, APK or eight-category acceptance was started. This is not a compatibility pass.


## 2026-12-07 — Search URL option parsing: pinned Gson fallback (registered, not verified)

- Task `R3-ANALYZEURL-GSON-LEGACY-FALLBACK-20261207-004`, registered after audit commit `7e283e976011726ddf26461ffa73730a9867c2e7`.
- Pinned `AnalyzeUrl` uses strict `GSONStrict` first and falls back to default `GSON`; current host `LegadoUrlResolver.parseOptions` has no equivalent fallback. This is a confirmed behavioral gap in search URL option parsing.
- Registered scope is limited to `LegadoUrlResolver.kt`, its direct contract tests, this overview and the task audit. Preserve field validation and all URL/network security checks.
- Focused tests are to cover strict success, legacy-Gson fallback success, malformed/truncated and non-object rejection, plus existing single-quoted POST and URL-safety regressions.
- Implementation authored in `LegadoUrlResolver.kt`: strict Gson parse, default Gson fallback matching pinned syntax mode, then the retained host single-quote escape-preserving fallback. Direct tests cover unquoted legacy member names and malformed/truncated rejection; prior URL safety and encoding regressions remain.
- Exact implementation HEAD: `db82509140d20d045cc6b74b2227ac413d13f215`. Tests were not executed; no Layer-1 CI, Layer-2 validation, live-source campaign or APK. Status: **IMPLEMENTED / NOT VERIFIED**.


### R3-ANALYZEURL-GSON-LEGACY-FALLBACK-20261207-004 — upstream failure semantics correction

Pinned `AnalyzeUrl.analyzeUrl()` confirms that if both strict and default Gson parsing fail, `urlOption` remains null and the `urlOption?.let` block is skipped. The already-resolved URL continues with default request settings; malformed option JSON does not abort URL resolution. The earlier expected-failure test was incorrect and is replaced by tests proving malformed/truncated options are ignored and GET resolution continues. Existing single-quote fallback remains as a host compatibility extension. Object-valued option coercion/serialization remains outside this syntax/failure-semantics fix. No CI or Layer 2 validation was triggered; status remains **IMPLEMENTED / NOT VERIFIED**.


### R3-ANALYZEURL-GSON-LEGACY-FALLBACK-20261207-004 — implementation checkpoint

- Code/test HEAD: `065278f4a1d132af3998823d8bb16d66cbd492f4`; branch ref was confirmed identical before this documentation update.
- `parseOptions` now performs strict Gson → default Gson → retained single-quote compatibility parsing; if all fail it returns null, and URL resolution continues with default GET/no-body/no-custom-header settings as pinned AnalyzeUrl does.
- Regressions authored for legacy unquoted option names, malformed/truncated options being ignored, and ensuring ignored malformed options do not bypass resolved URL scheme/credential checks. Existing single-quoted POST regression retained.
- Exact source/test files: `LegadoUrlResolver.kt` and `LegadoUrlResolverTest.kt`. No CI run; no tests executed; no Layer 2 validation. **IMPLEMENTED / NOT VERIFIED**.
- Typed `UrlOption` coercion/aliases and Any?-typed body/header behavior remain open; this is not full AnalyzeUrl parity.


### Real-source regression — 独步小说（优） (#5242)

The exact campaign descriptor for `www.dbxsn.com` has `searchUrl=/plus/search.php?q={{key}}, {"body": "id"="search-form"}`. Run #5242 reported this as `INVALID_SOURCE / MalformedJsonException ... path $.body`. Pinned AnalyzeUrl ignores URL options when both Gson passes fail and continues with default GET, so this was a host-side error-semantics mismatch. Added a resolver regression using the exact expression after key interpolation. It proves URL resolution semantics only, not live-site success. Descriptor SHA-256: `8b852713ece933472b67daac9d4503fdea7f96babdc9ac1d7eb9d41cbb132790`; corpus SHA-256: `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`.


Final source/test snapshot: exact-source `dbxsn.com` regression was added in commit `1bb4776307c00ea0d6c124c55c5de326e8b7e111`; the production nullable-parser change remains in `LegadoUrlResolver.kt`. Latest branch HEAD before this note was `8721cd09f9a7ef2fb0913c56b1bfbacceda3add1`, confirmed identical. No test execution or CI is recorded.


## 2026-12-07 — R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005 (registered)

- Starting exact HEAD `8b60a8cf766ebdf172f71b7ede28c3548953f9a1`; pinned Legado SHA unchanged.
- Pinned `AnalyzeUrl.UrlOption` is a typed model with `Any?` body/headers/timeout/followRedirects/webView, `Int?` retry, `Long?` serverID/webViewDelayTime, and `dnsIp` / `resolveIp` alias. Pinned `AnalyzeUrlNetworkOptions.kt` implements numeric/string timeout coercion, Boolean option parsing, strict IPv4/IPv6 literal parsing and request-host-scoped DNS. Pinned `GsonExtensions.kt` supplies LONG_OR_DOUBLE, integer-preserving Map<String,Any>, String and Int adapters.
- Host gap: URL option projection currently hand-coerces JsonElement fields and rejects dnsIp/resolveIp; SourceHttpRequest and OkHttp client have no per-request DNS override. Valid upstream DNS-option sources therefore fail before HTTP dispatch.
- Registered scope and allowlist are recorded in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md` under task `R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005`. Work includes typed Gson-compatible option parsing and host-scoped DNS handoff, with resolver/factory/gateway/OkHttp tests. No importer, UI, workflow, branch, or TLS-policy changes.
- Validation: registration only; no tests run, no CI triggered, no Layer 2. Status **REGISTERED / NOT VERIFIED**.


## 2026-12-07 — R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005 implementation checkpoint

- Exact code/test HEAD: `416c44c01aa5ed810df44b2d823796c154c00eeb`; branch ref verified identical before this documentation update. Pinned upstream SHA remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Replaced hand-projected URL option fields with a typed Gson-compatible option model, pinned String/Int and Map adapters, strict→default Gson parsing, and existing single-quote fallback last. Malformed option objects are ignored as upstream does.
- Added upstream-compatible method/body/header/timeout/redirect/retry coercion and the `dnsIp`/`resolveIp` request-host-scoped DNS path through resolver, factory, request contract and OkHttp. Timeout now changes read timeout and derives the bounded call timeout without overwriting connect/write defaults.
- Tests authored for typed coercion, header map variants, timeout derivation, DNS aliases/trimming/validation/scoping, and gateway/factory propagation. Existing URL security and transport regressions retained.
- Remaining unsupported URL options: `type` and `serverID`; proxy + dnsIp compatibility and `origin` handling are not part of this slice. HTTPS downgrade remains blocked by host security policy. Not full AnalyzeUrl parity.
- Exact changed paths and detailed audit: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`, task `R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005`.
- No tests executed; no CI triggered/cancelled; no Layer 2, APK, device or live-source validation. Status **IMPLEMENTED / NOT VERIFIED**.


## 2026-12-07 — R3-ANALYZEURL-WEBVIEW-HANDOFF-20261207-006 (registered)

- Starting exact HEAD `1831cc8cba33fb00311d5c378dd62be1776728ad`; pinned upstream unchanged.
- Pinned `AnalyzeUrl.getStrResponseAwait` calls BackstageWebView with `webJs ?: jsStr`, sourceRegex, headers and delay. BackstageWebView timeout defaults to 60 seconds; URL-option timeout applies to the HTTP request phase, not GET WebView timeout. POST first uses the configured HTTP request then renders the response HTML at its final URL.
- Host gaps recorded: gateway drops jsStr/sourceRegex arguments, blank webJs is collapsed to null, and URL-option HTTP timeout is reused as WebView timeout. Existing Android SourceWebViewRequest already supports sourceRegex, but factory mapping omits it.
- Scope, corrected allowlist and tests registered in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`; the app handoff mapping is in `BadcatReadingEngineFactory.kt`. No Android host rewrite, no TLS relaxation, no CI or Layer 2.
- Status **REGISTERED / NOT VERIFIED**.


## 2026-12-07 — R3-ANALYZEURL-WEBVIEW-HANDOFF-20261207-006 implementation checkpoint

- Exact implementation/test HEAD: `2128c495102feec04b39d11682bf6ec2466f022c`; pinned upstream unchanged.
- Preserved blank `webJs`, added upstream `jsStr` fallback and `sourceRegex` propagation through gateway and Android host request projection.
- GET WebView now uses the pinned 60-second BackstageWebView timeout. POST+WebView keeps URL-option timeout on the initial HTTP POST and uses 60 seconds for the WebView phase. Existing 3xx short-circuit for `followRedirects=false` is retained.
- Added focused gateway and Android projection regression tests. Android host lifecycle was not rewritten; TLS certificate failures remain rejected, intentionally stricter than pinned upstream's `proceed()` behavior.
- Detailed scope and residual risks in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- Tests not executed; no CI, APK, instrumentation, live-source or Layer 2 validation. Status **IMPLEMENTED / NOT VERIFIED**.


## 2026-12-07 — R3-SAFE-HTTP-HTTPS-REDIRECT-20261207-007 (registered)

- Historical #5242 returned HTTP 301 for three search sources whose corpus URLs start with HTTP.
- Current OkHttp config disables all protocol-changing redirects with `followSslRedirects(false)`, unintentionally blocking HTTP→HTTPS upgrades. Existing `SafeRedirectInterceptor` already blocks HTTPS→HTTP downgrade and credential-bearing/non-HTTP(S) targets.
- Registered a narrowly scoped fix to allow safe upgrades while retaining certificate/hostname validation and downgrade rejection. Audit contains the exact source evidence and test requirements.
- No CI, live-source test or Layer 2 authorization. Status **REGISTERED / NOT VERIFIED**.


### 2026-12-08 — R3-SAFE-HTTP-HTTPS-REDIRECT-20261207-007 scope correction

- The safe HTTP→HTTPS default enablement is already present in the in-progress branch source diff; the host safety interceptor remains active.
- Pinned `AnalyzeUrlNetworkOptions.buildRequestClient` applies the source's `followRedirects` value to both OkHttp `followRedirects` and `followSslRedirects`. Current per-request projection only changes the first, and its test expects the second to stay true even when the source says false.
- Close the parity gap: null/default and explicit true => both true; explicit false => both false. Keep SafeRedirectInterceptor installed; continue blocking HTTPS→HTTP, credentials and non-HTTP(S) redirects. TLS chain/hostname validation is unchanged.
- See the task scope correction in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`. Only the already-registered OkHttp client, direct test and two checklist files are touched. No CI, live-site test or Layer 2.


### 2026-12-08 — R3-SAFE-HTTP-HTTPS-REDIRECT-20261207-007 implementation checkpoint

- Exact code/test HEAD: `ac7813d045b9a11a7a035fc09a7df87490d55cff`; branch ref was identical at closeout; pinned upstream unchanged.
- Default OkHttp allows protocol upgrades. Per-source `followRedirects` now controls both `followRedirects` and `followSslRedirects`: null/default true, explicit true true/true, explicit false false/false, matching pinned AnalyzeUrlNetworkOptions.
- SafeRedirectInterceptor remains installed and blocks HTTPS→HTTP downgrade, credential-bearing and non-HTTP(S) targets. TLS certificate and hostname validation unchanged.
- Focused contract regression tests authored; not executed. No CI/workflow, live-site, APK, instrumentation or Layer 2. Status **IMPLEMENTED / NOT VERIFIED**. Detailed evidence in the task audit.


## 2026-12-08 — R3-DASH-SEARCHURL-DAOMUBIJI-20261208-008 (registered)

- Historical #5242 source `盗墓笔记（优+）`: base `http://www.daomubiji.com`, searchUrl `-`, failed locally with an absolute HTTP(S) URL validation message.
- Pinned NetworkUtils resolves this relative reference to `http://www.daomubiji.com/-`. Current codec/search/gateway path appears to preserve the valid base and relative reference, so the historical failure is not yet reproduced. No source-specific bypass or security relaxation.
- Add exact resolver regression only; no production change unless a current reproducer is found. Scope and acceptance in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- No test execution, CI, live request or Layer 2. Status **REGISTERED / NOT VERIFIED**.


### 2026-12-08 — R3-DASH-SEARCHURL-DAOMUBIJI-20261208-008 triage checkpoint

- Exact code/test HEAD: `1a1a72813d178a612dbb047fa4b0d6414c1f8635`; branch ref verified identical.
- Added a resolver regression for the exact descriptor base `http://www.daomubiji.com` and `searchUrl="-"`, expecting `http://www.daomubiji.com/-` as pinned URL joining does.
- Current codec → search resolver → gateway → URL resolver inspection did not reproduce the old failure; no production edit. Historical stack/input unavailable; cause unconfirmed.
- Test not executed; no CI or live request. Status **TRIAGED / NOT VERIFIED**.


## 2026-12-08 — R3-SEARCH-REQUEST-DEADLINE-20261208-009 (registered)

- Search UI currently imposes a hard 15s per-source `withTimeout`, which cancels the underlying OkHttp call before the pinned default 60s call timeout. Fixed upstream `HttpHelper.kt` defaults to 60s read and call timeout; URL-option derived call timeout also has a 60s minimum.
- Scope: change only the UI outer deadline to 60s, expose it for an App unit regression, preserve concurrency/cancellation/UI. Do not interpret `respondTime` as request timeout.
- Detailed allowlist and tests in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`. No CI, APK, live source or Layer 2.
- Status **REGISTERED / NOT VERIFIED**.


### 2026-12-08 — R3-SEARCH-REQUEST-DEADLINE-20261208-009 implementation checkpoint

- Exact code/test HEAD: `9129268baa272e05ec67649d3c07d82b0b49b985`; branch ref verified identical.
- Per-source search/explore UI deadline increased from 15s to 60s, matching pinned Legado HttpHelper's default whole-call timeout. Concurrency, cancellation, result collection and UI remain unchanged.
- Added an App unit test for the 60s deadline. Not executed; no CI or Layer 2. Status **IMPLEMENTED / NOT VERIFIED**.


## 2026-12-08 — R3-SEARCH-TIMEOUT-DECOMPOSITION-20261208-010

- Search timing now explicitly distinguishes the 60s app UI deadline (task #009), 20s historical campaign stage cap, 15s default / 30s maximum per Rhino evaluation, and 60s default HTTP call timeout.
- Search result parsing can perform sequential Rhino evaluations across candidate rows and JS-backed fields. The 20s campaign timeout can therefore include both network and cumulative rule/parser work.
- #5242 lacks phase-level timings; the ten historical timeout failures remain unattributed. No Rhino security limit was increased and no production fix was made from ambiguous evidence.
- This is a docs-only static triage checkpoint. No tests, CI, workflows, APK, live-source or Layer 2 activity. Detailed scope and evidence limitations are in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.


## 2026-12-08 — R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011 (registered)

- User explicitly authorized fresh real public-source data for the narrow search-timeout diagnosis. Target is only the ten historical #5242 search-timeout sources; this does not authorize eight-category full acceptance.
- The ten source descriptors are present in the 80-source corpus. Static inspection found no `<js>`/`@js:` markers and no non-empty `jsLib`, `mainJs`, `loginCheckJs` or `coverDecodeJs` fields in this cohort; the existing security preflight must still run.
- Registered opt-in timing for gateway/request phase, transport `callTime`, parser elapsed/candidate count, Rhino evaluation count/elapsed, total search elapsed and typed outcomes. Reports must exclude URLs/queries, headers, cookies, response bodies and script text.
- Dedicated search-only campaign uses a bounded 60s stage cap and does not run explore/detail/TOC/content or eight-category acceptance. TLS, hostname validation, redirect protections, Rhino limits and cancellation remain unchanged.
- No workflow/CI trigger is authorized by this registration. The GitHub connection currently exposes no workflow-dispatch action, so actual Android instrumentation may remain blocked pending a separate authorized execution path. No real-source result is claimed yet.
- Detailed allowlist, risks and acceptance: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`, task `R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011`. Status **REGISTERED / NOT VERIFIED**.


### 2026-12-08 — R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011 implementation checkpoint

- Implemented opt-in per-request transport, request-phase, parser and Rhino timing with hashed source correlation, HTTP status/typed failure cause classes (including timeouts) and cancellation-preserving observers. Diagnostic callbacks cannot change runtime results; the concrete Rhino delegate remains registered for source-state invalidation.
- Added contract and App unit regressions for HTTP request timing, status/failure/cancellation, parser phases and Rhino evaluation, plus a search-only API 35 instrumentation test for the ten historical timeout sources. Its redacted report includes individual HTTP elapsed totals/statuses, parser timing and Rhino counts/timing. The test keeps the existing security preflight and isolates catalog/cookie/script state in device-protected storage.
- Exact code/test HEAD: `a4e12521682d757421f742d61a2e608fb09ba969`. Tests not executed; no CI, workflow, live-source request, APK or broad acceptance run.
- The current shared validation workflow does not invoke this new campaign. The only existing manual second-layer route invokes broad Reader/eight-category acceptance; no narrow workflow-dispatch capability is available through the connected GitHub integration. No workflow was changed. Fresh real-source data remains **BLOCKED / NOT COLLECTED** pending an explicitly authorized narrow execution path.
- Detailed scope and implementation evidence: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`, task `R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011`.


### 2026-12-08 — R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011 execution authorization update

- User explicitly authorized a dedicated GitHub workflow for only the ten historical search-timeout sources. New allowed workflow path: `.github/workflows/search-timeout-diagnostic.yml`; no existing workflow may be modified or invoked as a substitute.
- The dedicated workflow is manual-dispatch only and must execute only the API 35 instrumentation method `PublicLegadoSourcesEndToEndInstrumentedTest#recordsRealSearchPhaseTimingsForHistoricalTimeoutCohort`, restore pinned Rhino, and upload the redacted timing report/log. It must not run any other validation suite or eight-category acceptance.
- GitHub integration lacks a workflow-dispatch action. A push trigger on the integration branch is prohibited because it would also start the existing Android build workflow. Workflow creation is authorized; dispatch must be performed through GitHub Actions UI unless dispatch capability becomes available. No real-source result is claimed before an observed run and inspected artifact.
- Status: **WORKFLOW AUTHORIZED / MANUAL DISPATCH REQUIRED / NOT EXECUTED**.


### 2026-12-08 — R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011 dedicated workflow checkpoint

- Added `.github/workflows/search-timeout-diagnostic.yml` at commit `8e5f2a4010bac87394c4ba7ef0dd6af5b4e12ffa` (workflow blob `fa468a8b60d7ae3c22de68a28437ec788f4c86b6`). It runs only the ten-source API 35 search timing instrumentation, restores the pinned Rhino artifact, and uploads redacted timing/instrumentation evidence.
- Existing workflows were not modified; the new workflow has no push trigger to avoid accidentally invoking the existing Android build/Layer 1 pipeline.
- Dispatch is blocked: repo default branch is `main`, and GitHub requires the workflow_dispatch file on the default branch. The connected GitHub tools do not expose workflow dispatch; no write to main was made. No run exists for the workflow commit and no real source request has been sent.
- Status: **WORKFLOW CREATED ON INTEGRATION / DISPATCH BLOCKED / REAL DATA NOT COLLECTED**.


## 2026-12-08 — R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012 (registered)

- Ten historical search-timeout source descriptors use only exact `{{key}}` / `{{page}}` URL expressions. The current adapter unnecessarily routes those primitive identifier lookups through a full Rhino runtime/scope initialization.
- Implement a strict fast-path for only trimmed `key` and `page` in `RhinoEmbeddedUrlScriptEvaluator`; all compound/custom JavaScript continues through the bounded Rhino runtime. Preserve key String and page integer-to-decimal-string output semantics.
- Allowed code/test paths: `RhinoEmbeddedUrlScriptEvaluator.kt` and `RhinoEmbeddedUrlScriptEvaluatorTest.kt`; this overview and the dedicated R3 audit.
- No general script bypass, no security/timeout weakening, no live-source request, no workflow/CI trigger, no APK or Layer 2 acceptance. Focused unit regressions must prove fast-path isolation and normal expression delegation.
- Detailed scope and evidence: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`, task `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`. Status **REGISTERED / NOT VERIFIED**.


### 2026-12-08 — R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012 implementation checkpoint

- Exact implementation HEAD: `668c88284c3961a4e7394a9e359b1c039210ba25`.
- Exact `key` and `page` URL expressions now use their existing primitive bindings directly; every other expression remains on the bounded Rhino path.
- Focused App tests cover no-Rhino fast paths, whitespace, empty key, page boundary, compound-expression delegation and Rhino failure propagation.
- Tests are authored but not executed. No CI/workflow, live network, APK or Layer 2 run. No claim that the ten historical live-source failures are resolved.
- Detailed evidence: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`. Status **IMPLEMENTED / NOT VERIFIED**.


### 2026-12-08 — R3 URL identifier fast-path safety refinement

- Full JSON scan of the ten target descriptors confirms their embedded template expressions are only `key` / `page`, with no executable/stateful script markers.
- Fast-path is guarded by the complete descriptor: any custom script/state marker or non-primitive template expression disables it and keeps the original bounded Rhino path.
- Tests cover a primitive-only full descriptor and verify script-bearing descriptors still invoke Rhino. Final code/test commit: `7b9cf476fd9b9dbce1d2d0bef3d2faeb4f920127`; tests not executed.


### Safety amendment — source JS bodies disable key/page fast-path (2026-12-08)

- Static marker scanning alone is insufficient: plain unmarked `mainJs` / `jsLib` bodies can affect source initialization and shared JS scope.
- Fail closed: any non-empty `jsLib`, `mainJs`, `loginCheckJs`, or `coverDecodeJs` disables the fast-path, even without `<js>` or `@js:` markers. Add explicit regressions for all four fields.
- Scope remains the registered key/page URL-template optimization only; no CI/workflow, live-source, APK or Layer 2 validation. Details in audit task `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`.


### 2026-12-08 — fail-closed source-JS guard correction

- Corrected the primitive URL-template guard: non-empty `jsLib`, `mainJs`, `loginCheckJs`, or `coverDecodeJs` now unconditionally disables the fast-path, including plain unmarked JavaScript bodies.
- Added regressions for all four script fields, blank fields, and complex embedded-expression fallback.
- Production commit `42a73a3a8e59bdd6a86ac6b7dbddd45727568f29`; tests commit `b8587c3b5ac454b24c5c8169c1d411f40430c75c`.
- Tests remain unexecuted; no CI/workflow, live-source, APK or Layer 2 activity. Status **IMPLEMENTATION CORRECTED / NOT VERIFIED**. See task `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`.


### R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012 — marker regression follow-up (2026-12-08)

- Added explicit fail-closed regression coverage for each descriptor marker: `<js>`, `@js:`, `@regex:`, `@get:`, and `@put:`. These cases prove the exact `{{key}}` optimization is disabled when executable/stateful markers coexist in the URL descriptor.
- Test commit: `049dc693e3edcba9d7c51f56bdc5f716d0cdf8ff`.
- Audit wording corrected to reflect that the plain-JavaScript guard is already implemented (audit commit `3a715852b408542a16f02c5cd37e32553d1ed834`).
- All work remains within the registered allowlist. No CI/workflow was triggered or changed; no tests were executed; no live network, APK, or Layer 2 activity.
- **Status:** implementation and regressions authored; **NOT VERIFIED**. Next permitted work remains the registered focused test authoring/review. Do not claim the ten historical source timeouts are fixed.


## 2026-12-08 — R3-SOURCE-ENTRY-RECOVERY-20261208-013 (registered)

- Source entry/retry is not guaranteed merely by bounding script execution. Static review found the per-source Mutex acquisition happens before the inner Rhino timeout, so queue wait is unbounded by the configured deadline.
- Registered a narrow host-runtime repair: include same-source lock wait in the timeout budget, preserve caller cancellation, and prove timeout → retry success plus request-binding restoration and cross-source independence.
- Allowed paths: `RhinoSourceScriptRuntime.kt`, its direct App unit test, this overview and the dedicated R3 task audit. No UI/catalog/importer/workflow/Gradle changes.
- Focused App tests only; no CI/workflow, live source, APK, device/API matrix or Layer 2. No existing run may be cancelled.
- Detailed registration: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`, task `R3-SOURCE-ENTRY-RECOVERY-20261208-013`. Status **REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED**.

 
### 2026-12-08 — R3-SOURCE-ENTRY-RECOVERY-20261208-013 implementation checkpoint

- Bounded the per-source Rhino mutex wait by the configured runtime timeout; timeout/cancellation mapping now preserves parent cancellation.
- Added App regressions for timeout→retry, request binding restoration, cancellation propagation, queued timeout behind a blocking callback, and independent execution of another source.
- Exact code/test HEAD: `46a7fad03ab86b406b6d40547a7442fc2b9808c2`. Tests authored but not executed; no CI/workflow, live source, APK or Layer 2.
- This closes the host-runtime lock-wait gap only; actual UI source-entry integration remains to be audited. Detailed evidence: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- Status **IMPLEMENTED / TESTS AUTHORED / NOT VERIFIED**.


## 2026-12-08 — R3-BOOK-ENTRY-SINGLE-DETAIL-20261208-014 (registered)

- Static caller audit confirmed `SourceBookActivity.loadBook()` concurrently requests book detail and incremental TOC; `SourceReadingEngine.chaptersIncrementalWithFallback()` requests the detail page again before loading TOC. This duplicates the detail request and same-source Rhino work.
- Registered a compatibility-preserving `chaptersFromDetail` contract method: legacy adapters default to the old fallback path; production `SourceReadingEngine` reuses the already-loaded `BookDetail.tocUrl/name` and calls TOC directly. Update the book-entry Activity to fetch detail once, then load TOC from that detail while retaining retry and partial-catalog UI.
- Allowed files: `ReadingEngine.kt`, `SourceReadingEngine.kt`, `SourceReadingEngineTest.kt`, `SourceBookActivity.kt`, this overview and the R3 task audit. No workflow/UI redesign/other source changes.
- Focused contract/App tests only; no CI/workflow, live-source, APK, device or Layer 2. Detailed registration in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- Status **REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED**.


### 2026-12-08 — R3-BOOK-ENTRY-SINGLE-DETAIL-20261208-014 implementation checkpoint

- Added a compatibility-preserving `chaptersFromDetail` API. The production engine reuses the loaded detail's TOC URL/name; the Activity no longer fetches the same detail page twice before entering the book/TOC screen.
- Detail failure now avoids a second detail request and leaves an explicit retry; TOC partial updates and retry behavior remain.
- Fixture regression now asserts four requests total (search, one detail, TOC, content) and incremental chapter delivery.
- Exact code/test HEAD: `ae5033b9e12a0ac7ab440a9629e514214e7eeb99`. Tests authored but not executed; no CI, live source, APK or Layer 2.
- Status **IMPLEMENTED / NOT VERIFIED**. Details in the R3 task audit.


### 2026-12-08 — R3-LAYER1-DEDICATED-WORKFLOW-20261208-015 (registered)

- User requested switching to a dedicated workflow to run the currently authorized first validation layer.
- Existing `layer-3-runtime.yml` calls the broad shared suite (including Layer-2 work and an old-run cancellation job); `search-timeout-diagnostic.yml` runs real-source/API-35 instrumentation. Neither is suitable for this scope.
- Registered a new `.github/workflows/layer-1-runtime-validation.yml` with only: contract tests; fixed API-28-safe pinned Rhino dependency verification; restricted Rhino host/WebView bridge unit tests; Third-category App unit tests.
- It must use GitHub Actions only, exact SHA checks, and `cancel-in-progress: false`; it must not build/package APKs, run emulators/instrumentation, live sources, Layer 2, the shared suite, or eight-category acceptance. Its narrow push path includes its own workflow file so the initial workflow commit starts the exact first-layer run without an empty commit.
- Existing workflows and active runs remain untouched. Details and allowlist: `R3-LAYER1-DEDICATED-WORKFLOW-20261208-015` in the task audit.
- Status **REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED**.


### 2026-12-08 — R3-LAYER1-DEDICATED-WORKFLOW-20261208-015 execution checkpoint

- Dedicated first-layer workflow committed: `60308836958b22546bba0c8a298c0e33b29cb6e1`; path `.github/workflows/layer-1-runtime-validation.yml`.
- GitHub Actions run `47908787923` was created for the exact commit. Initial checkout, pinned upstream revision check and JDK 21 setup passed; Android SDK setup was in progress at the last inspection.
- No existing workflow was edited or run cancelled; no APK, live-source, emulator, Layer-2 or eight-category work was started.
- **Status: WORKFLOW COMMITTED / CI RUNNING / NOT VERIFIED.**


### 2026-12-08 correction — canonical validation remains inside Build

- User clarified that validation must remain in the existing Build workflow and no other branch is to be created/used.
- Existing `.github/workflows/android-build.yml` already runs the contract tests, pinned Rhino restore/verification, and Third-category App unit suite as its first layer. Add the missing restricted Rhino host/WebView bridge unit-test allowlist there; keep all eight-category steps gated by the existing explicit dispatch input.
- Remove the temporary separate `.github/workflows/layer-1-runtime-validation.yml`; do not touch any other workflows or branches.
- Temporary run `47908787923` was already started before this correction; leave it running (no cancellation). The canonical workflow going forward is Build.


### 2026-12-08 — Canonical Build workflow migration completed

- Continued on the existing `integration/legado-upstream-runtime` branch only; no new branch created.
- Added the missing restricted Rhino host/WebView bridge test allowlist to `.github/workflows/android-build.yml`. It now contains all four first-layer validation groups.
- Removed the temporary standalone Layer-1 workflow. No other workflow changed; no active run cancelled.
- Canonical Build run `47909659761` is running on exact SHA `85f4589d6ef1953de537b053e0624003fdb526df`. Push event leaves the optional eight-category acceptance input disabled.
- Earlier temporary workflow run failed at contract tests and is not counted as validation pass.
- **Status: BUILD WORKFLOW CANONICAL / FIRST LAYER RUNNING / NOT VERIFIED.**


### 2026-12-08 — R3-LAYER1-CONTRACT-TEST-REPAIR-20261208-016 (registered)

- Canonical Build run `47909659761` failed at `:integration-contract:test`: 558 tests completed, 3 failed. Failures: retry-option coercion assertion, stale rejection of the pinned `charset="escape"` mode, and a JUnit test method returning a value instead of void/Unit.
- Pinned upstream audit: `AnalyzeUrl.UrlOption.retry` is nullable `Int?`; `charset="escape"` selects the legacy `EncoderUtils.escape` request-encoding path. The current contract fixture resolves the string retry token to 2; correct the stale test assertion/comment, not production coercion. The diagnostics-observer test must retain its assertion but use a JUnit-compatible Unit return signature.
- Registered a test-only repair. Allowed paths are the three failing contract test files, this overview and the R3 audit. No production code, workflow, Gradle, branch, APK, live-source, instrumentation or Layer-2 changes.
- After repair, execute focused contract tests and then the existing Build workflow's four Layer-1 groups only. Keep the optional second-layer gates disabled and do not cancel existing runs.
- The third-category retry-diagnostics upload also had no file because the preceding contract failure prevented that suite from starting; record it as secondary, without changing the workflow in this task.
- Status: **REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED**. Details: `R3-LAYER1-CONTRACT-TEST-REPAIR-20261208-016` in the R3 task audit.


## 2026-12-08 当前第一层 CI 修复状态

- 当前硬性开工门禁已写入并提交于 AGENTS.md、docs/required/00-MASTER-WORKFLOW.md 与本清单；每次新任务或“继续”均须重新完整读取，不得凭聊天摘要跳过。
- 第一层严格四项；第二层只有在四项同一 exact HEAD 全通过且当前对话明确批准后才可开始。
- 当前处理任务：R3-LAYER1-APP-UNIT-FAILURE-REPAIR-20261208-017 与 R3-LAYER1-WORKFLOW-SEQUENCING-20261208-018。代码修复和 Build 步骤重排已准备，待 exact-head GitHub Build 结果验证；未启动第二层。

## 2026-12-08 Build workflow syntax correction

- Commit a9b64296fbf27b26c28aa7e640cad31cb5c54612 had a workflow parse/startup failure before jobs were created because the second-layer `needs` keys were misindented. Corrected the YAML structure; that run is not a validation pass or a code-test failure.
- The next Build dispatch must set run_eight_category_acceptance=false; no second-layer work is authorized.

## 2026-12-08 第一层 CI 后续修复

- 修正第二层 Job 的 YAML needs 缩进；上一次 run 47914891640 在创建 Job 前失败，不属于测试结果。
- 加强请求绑定回归：覆盖成功请求和超时请求后，继承的来源级 key/result 不得被临时请求绑定遮蔽。
- 下一次由代码测试文件变更触发 Build 普通 push，仅运行第一层；第二层仍未获批准。

## 2026-12-08 — R3-LAYER1-APP-UNIT-ASSERTION-REPAIR-20261208-019 (registered)

- **Starting exact HEAD:** `e563ed24f631f0331b765d8579da996a8acba3c2`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger evidence:** Build #5319 / run `47916141756`, source SHA `0ad9f17cca02e26aab723419db8a5faccae1e4e8`, third-category App unit suite `597 tests, 2 failures`. JUnit reports: successful-request binding test failed because top-level `this` was undefined in the continuation-evaluation context; timeout/retry test expected `typeof key/result === 'undefined'` but the inherited scope resolves those names, so this assertion did not isolate request-binding leakage. Earlier first-layer groups passed; second-layer jobs were skipped.
- **Goal:** make both Task 017 regressions assert the actual contract: request bindings are visible during their request; after successful or timed-out evaluation they no longer shadow persistent source-global `key/result`; same-source retry remains usable. Avoid assumptions about top-level `this` or absence of inherited globals. Ensure the binding snapshot enumerates all own properties, including non-enumerable ones.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; this overview; `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`. No workflow/Gradle/dependency/UI/catalog/schema changes.
- **Required tests:** focused execution of `requestBindingsDoNotCreateOwnShadowsOfInheritedSourceGlobalsAfterSuccessfulEvaluation` and `timedOutSourceEvaluationReleasesItsLockAndAllowsSameSourceRetry`; then existing Build first-layer four groups on the resulting exact HEAD. No second-layer work.
- **Risks/guardrails:** do not weaken the semantic cleanup requirement; do not delete legitimate source globals; do not change Rhino timeout, cancellation, lock behavior, HTTP/TLS or sandbox policy; do not alter or cancel Build #5320 currently running on immutable SHA `e563ed24f631f0331b765d8579da996a8acba3c2`.
- **Exit criteria:** request values observed during each request; post-success and post-timeout evaluations resolve persistent source-global values; retry succeeds; full Third-category App suite has zero failures/errors; first-layer results remain tied to the exact tested SHA; Layer 2 stays skipped.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.


### 2026-12-08 — Task 019 exact Rhino own-property API audit

- Build #5323 (`47919029674`, exact HEAD `8284f40ea99a6aab557f4ec8825a567992225156`) failed at Kotlin compilation because `ScriptBindings.getAllIds()` is unresolved; the first two Layer-1 groups passed and the App suite was skipped.
- Re-read the pinned fork source `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a`. Its `TopLevel.getAttributes(name)` delegates to the per-source `globalThis.getAttributes(name)` when the name is not a direct TopLevel slot. That method checks the own slot table, so inherited shared-global names are not mistaken for own bindings, and DONTENUM properties are still found.
- Task 019 is amended to use this exact API per requested binding name, treating `EvaluatorException` as absence, and to add a non-enumerable own `key/result` regression across success and timeout. The existing inherited-global and same-source retry regressions remain.
- Documentation pre-registration only; no source change or CI triggered yet. First-layer only; Layer 2 remains unauthorized.



### Task 019 implementation checkpoint — own-slot API correction

- Replaced the unsupported `ScriptBindings.getAllIds()` call with the pinned fork's `TopLevel.getAttributes(name)` own-slot query. Only `EvaluatorException` is interpreted as absence; existing own values are still captured and restored, and temporary request-only values are deleted.
- Added `nonEnumerableOwnSourceGlobalsAreRestoredAfterSuccessAndTimeout`: defines non-enumerable persistent `globalThis.key/result`, verifies request values are visible during a request, and verifies persistent values plus DONTENUM attributes survive successful and timed-out evaluations.
- Existing inherited-global success/timeout coverage and same-source retry coverage remain unchanged.
- Changed source/test paths: `RhinoSourceScriptRuntime.kt`, `RhinoSourceScriptRuntimeTest.kt`.
- **Status:** IMPLEMENTED / REGRESSION ADDED / EXACT-HEAD BUILD CI PENDING / NOT VERIFIED. First-layer only; Layer 2 remains unauthorized.



### 2026-12-08 — Task 019 Build #5324 failure diagnosis

- Build #5324 / run `47922354563` tested exact SHA `094f7d31218f18a5a79be726103a3df870359613`. The first three Layer-1 groups passed; Third-category App unit suite ran 601 tests with 3 failures; Layer-2 jobs were skipped.
- The three failures were assertion failures, not compilation or Rhino dependency failures. All expected persistent values from bare `key/result`, but got `:null` (or `:null:ready:4`).
- Root cause identified in the host binding contract: every call to `RhinoSourceScriptRuntime.evaluate()` injects request-local `key/result` values, defaulting to empty string/null. Badcat `ScriptBindings.chainTo` deliberately separates that execution VarScope from the per-source shared object exposed as JavaScript `globalThis/global`. Bare identifiers are therefore not the right observation point for persistent shared-global state.
- Amend Task 019: assert request-time bare identifiers against the request values; inspect persistent values and non-enumerable descriptors through `globalThis.key/result` and `Object.getOwnPropertyDescriptor(globalThis, name)`. Keep the production snapshot/restore code unchanged unless a focused regression demonstrates an actual runtime defect.
- Required focused cases: inherited/shared global after success; non-enumerable shared global after success and timeout; same-source retry after timeout. Then the four Layer-1 groups on one exact HEAD. Layer 2 remains unauthorized and skipped.
- **Status:** FAILURE DIAGNOSED / TEST ASSERTION AMENDMENT REGISTERED / NOT VERIFIED.


## 2026-12-08 — R3-LAYER1-APP-AND-SEARCH-BAR-REPAIR-20261208-020 (registered)

- **Starting exact HEAD:** `455a62b90ad3872d338beb9487c6cf15be0f6e0a`; branch `integration/legado-upstream-runtime`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Build #5325 / run `47924353664`, exact SHA `455a62b90ad3872d338beb9487c6cf15be0f6e0a`. First three Layer-1 groups passed. Third-category App unit suite ran 601 tests and failed only `nonEnumerableSharedGlobalsSurviveRequestEvaluationAndTimeout` at `RhinoSourceScriptRuntimeTest.kt:3085`; compiler warning at the later string-literal line indicates the second descriptor expression is currently a standalone unused expression. All Layer-2 steps/jobs were skipped.
- **Rhino goal:** correct the missing Kotlin string-concatenation operator in the test's `persistentSnapshot` expression so both non-enumerable property descriptors are evaluated. Do not weaken assertions or change production Rhino code absent separate runtime evidence.
- **Search-bar goal (carry forward the earlier UI repair):** restore the agreed home-position choices `8/24/40dp` with `24dp` default and migration of unsupported legacy values; preserve adjustable search-bar heights `34/38/42/46dp` consistently on home and results; apply changed height live when returning from Layout settings; align the results-page back control and shared search field in one fixed `48dp` row while keeping the configured field height vertically centered. Preserve the shared Badcat search control and the existing search-state restoration/back-stack work from `BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001`.
- **Existing search-state context:** `SourceSearchActivity`/ `SearchScreenState` already persist query, content type, page, source position, results, failures and scroll; `SearchScreenStateTest` covers complete/incomplete round trips and malformed state. Keep these behaviors and run their tests in the App unit suite. The separately reported “second search returns to Home” symptom remains unattributed in the existing UI audit; do not add speculative task flags or claim that symptom fixed without source-backed reproduction.
- **Allowed paths:** `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; `app/src/main/java/app/badcat/client/HomeSearchBarLayout.kt` (new); `app/src/test/kotlin/app/badcat/client/HomeSearchBarLayoutTest.kt` (new); `app/src/main/java/app/badcat/client/MainActivity.kt`; `app/src/main/java/app/badcat/client/LayoutSettingsActivity.kt`; `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`; `app/src/main/java/app/badcat/client/BadcatSearchBarView.kt`; `docs/required/01-BADCAT-UI.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`; `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- **Risks/guardrails:** preserve current query/type/source/page/scroll restoration and standard Activity back stack; do not change source search/Legado runtime behavior; do not alter search source filtering, concurrency, pagination semantics or product UI hierarchy; do not regress home tap-to-open behavior; do not make home/result field heights inconsistent; do not modify workflows, Gradle/dependencies, branches, DB/schema, or cancel runs.
- **Focused tests:** `HomeSearchBarLayoutTest`; `SearchScreenStateTest`; `BadcatSourceHttpGatewayFactoryAjaxTest.nonEnumerableSharedGlobalsSurviveRequestEvaluationAndTimeout`; then verify the inherited-global and timeout/retry Rhino regressions.
- **CI/validation:** after focused tests, use only the existing Build workflow on the resulting exact HEAD for the four Layer-1 groups: contract tests, fixed-version Rhino dependency verification, restricted Rhino host/WebView bridge tests, and Third-category App unit tests. No APK, emulator, instrumentation, live-source, Layer-2 or eight-category acceptance. Do not change workflows or cancel any run.
- **Exit criteria:** the non-enumerable Rhino regression passes with both descriptors checked; search position/height normalization and live application are covered by tests/code-path review; search-results header is a 48dp row with vertically aligned controls; existing search-state tests pass; all four Layer-1 groups pass on the same exact SHA; Layer 2 remains skipped. Physical-device visual parity remains a separate unverified Layer-2 item.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.


## 2026-12-08 — R3 large BookSource import: Build #5326 first-layer result

- Task: `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005`; exact code/test SHA `b69ea5a350ed21f6dec4a14b02c6be3d2474ce75`; Build #5326 / Run ID `47926479775`; first-layer and aggregate jobs succeeded. Detailed run/job/artifact evidence is recorded in `docs/audits/task-r3-large-booksource-import-20261207-005.md`.
- App JUnit: **603/603**, zero failures/errors/skips. The BookSource importer/catalog suites contributed 77 passing tests. The 5,000-source near-cap (30–32 MiB) staged-import + cold manager-reopen test and 10,000-source overflow/no-partial-commit test both executed and passed.
- This only verifies first-layer contract/Rhino/App JVM coverage. Layer-2 Reader and eight-category jobs were skipped; no live aggregate HTTP import, Android emulator/device import/reopen, memory/latency or ANR/OOM measurement was run. The user's reported device freeze/crash is therefore **not yet declared fixed**.
- **Next permitted implementation work:** close the already-identified pinned-upstream import-preview/selection and local-preference gaps within the registered R3 import allowlist. Physical-device import/reopen and memory/latency acceptance remain Layer 2 and are not started here.
- R3 status: **IN PROGRESS / NOT ACCEPTED**; host limits remain 5,000 sources / 32 MiB and are not upstream limits.


## 2026-12-08 — R3-BOOKSOURCE-IMPORT-SELECTION-PARITY-20261208-024 WITHDRAWN (ERRONEOUS REGISTRATION)

- **Status: WITHDRAWN / INVALID NEXT-STEP REGISTRATION / NO IMPLEMENTATION AUTHORIZED.**
- This entry was added after Build #5326 by incorrectly interpreting the user's successful real-book-source validation as a request to continue book-source import parity work. That interpretation was wrong.
- It must not be treated as the next task, must not affect the sequence of the 80-source validation campaign, and must not be used as an implementation or CI authorization.
- No code, import-selection behavior, workflow, or CI action is authorized by this withdrawn entry. The historical large-import task remains separately recorded and is not evidence that it is the next task.
- Restore the prior active sequence: continue the already-registered real-source validation track and its original 80-source denominator; the ten-source search-timeout cohort is a subset of that corpus, not a replacement. Determine the exact next cohort/stage from its existing task registration and observed CI report before proceeding. Do not invent a new task ID or reorder existing tasks.

## 2026-12-08 — 80 源计划与 10 源诊断批次边界（强制）

- 本类真实书源验证的既定总语料为 80 个不同主机（R8/R9 与 docs/required/03-LEGADO-VALIDATION-2026-12-06.md）。后续仅选择其中 10 个源进行的验证属于限定批次/诊断 cohort，不是新的 10 源总计划。
- 10 源结果只覆盖该 cohort 在对应 exact SHA 上实际执行的阶段；必须保留 80 的总分母、10 的本轮分子、逐源阶段结果及剩余样本。不能把 10 个通过写成 80 个通过，也不能因 80 个源描述符载入或请求已发起就记为 80 个完整通过。
- 当前 10 源诊断的登记目标是**真实搜索阶段耗时/超时归因**，不是书源导入。是否执行导入必须由测试代码/步骤/报告中的明确证据决定；不得从“书源”一词推断。
- 搜索运行兼容、Explore、详情、目录、正文、多页、分页、登录/Cookie 与本地/网络书源导入是不同的验证维度。报告必须按实际测试逐项标注，不得将其中一类结果替代另一类。
- 本批完成后继续原定 80 源计划及尚未覆盖的样本/阶段；不得擅自把任务改成导入修复、另起导入验收、改变总样本数或启动第二层八大类完整验收。
- 此规则纠正了将 10 源搜索诊断误说成书源导入验证的错误；不改写此前 80 源 CI 的历史结果，也不对未执行的源/阶段作通过声明。


## 2026-12-08 — 10-source search-only diagnostic Run #8: baseline collected

- Exact evidence: dedicated diagnostic run `47895793014`, job `146897864843`, SHA `13e85e999f55435f697ddfd2611bd73070004344`, API 35; artifact `16096786066` (`b3faed507d4d62ff749f01e7acfe3e0b8911c402dd6718a34892bcb43ee2c8a9`). The instrumentation test itself passed 1/1 and its JUnit says `OK (1 test)`; workflow conclusion failed because `test_exit` was empty in the final shell (`exit: Illegal number:`), not because the test assertion failed.
- The 10 sources are a subset of the fixed 80-source corpus: 10 imported, 10 search attempts, 0 security-blocked. All 10 stopped before HTTP (0 observed requests, no HTTP status, no parser phase/candidate count); each made one Rhino evaluation. Three were diagnostic-stage timeouts and seven were `RULE_TIMEOUT`. Per-source timings, host names, exact descriptor hashes and typed outcomes are recorded in the parent audit.
- This run predates the exact `key`/`page` primitive fast-path implementation on the current branch. It is the pre-fast-path baseline, not evidence that the current optimization failed or passed. It identifies a Rhino-before-HTTP bottleneck to recheck.
- First-layer Build run `47931854011` on SHA `ad59f68c7562f1a1c953e9a258265f512735ded3` passed all four Layer-1 groups; all second-layer steps/jobs were skipped. Current branch head has only documentation commits after that code snapshot, so this is not relabeled as an exact-current-HEAD pass.
- **Next:** continue the existing Task 011/012 sequence, not a new task ID. Add a nested raw-descriptor executable-marker regression; strengthen the ten-source instrumentation to assert after all ten attempts that the script-free cohort used no Rhino evaluation and each attempted source reached an observed HTTP request; correct diagnostic shell exit-status preservation; and gate the dedicated diagnostic on a successful `android-build.yml` Layer-1 job for the same exact SHA. Run only this ten-source API 35 search diagnostic after that gate.
- Scope remains 10/80 and search-only. No detail/TOC/content/pagination/login/Cookie, no other 70 sources yet, no import-UI work, no APK/device matrix, and no eight-category full acceptance. The 80-source denominator and original campaign sequence remain unchanged.


## 2026-12-08 — Additional timeout sources outside the ten-source diagnostic cohort

- Registered `R3-ADDITIONAL-PUBLIC-SOURCE-TIMEOUT-TRIAGE-20261208-025` at exact starting HEAD `43c3be9eafe3968687c9f7d2934f55559cfdc1fc`; detailed evidence is in `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- Re-read the exact API35 80-source report from Run #5245 (tested SHA `25acb8e4cd041b7838b197e79306543e6bc9f9fe`, artifact ID `16019800678`, corpus SHA `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb)): 80 imported / 80 searched / 5 full-chain passes; 11 Search stage timeouts (20s harness cap) and 9 Explore stage timeouts (15s harness cap). The additional timeout source outside the ten-source cohort is **次元姬子 (`www.ciyuanji.com`)**.
- Historical `respondTime >= 60s` applies to 22 descriptors but is not a current timeout measurement; Run #5245 shows mixed HTTP/TLS/DNS/rule/empty-result outcomes for those descriptors. Do not conflate them.
- Static trace of 次元姬子 found simple `{{key}}`/`{{page}}` URL templates, no source bootstrap JS bodies, and an unrelated JavaScript template in `ruleBookInfo.intro`. The current URL primitive fast-path scans unrelated rule fields and is disabled by that template; this may leave the URL expansion on the slower Rhino path. This is a plausible code-path cause, not a fresh live reproduction.
- Current campaign still uses 20s Search / 15s other-stage wrappers, while current UI and HTTP whole-call defaults are 60s. Pinned HTTP defaults differ from the current client on connect/write (upstream 15s/15s; current 20s/30s); causal impact is unproven.
- **Status:** static triage only; no production/test changes, live requests, CI, workflow edits, APK, Layer 2 or eight-category acceptance. Do not mark the additional source fixed or the 80-source corpus accepted.


### Cross-run update — two additional sources outside the ten-source cohort

- Compared the full API35 80-source report artifacts from Run #5242 (artifact `16009924380`) and Run #5245 (artifact `16019800678`). Both use corpus SHA `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`.
- Run #5242 adds **铅笔轻说 (`www.qxsw.cc`)** as an Explore-only 15s stage timeout; its Search failure was a separate TLS chain validation error. Run #5245 adds **次元姬子 (`www.ciyuanji.com`)** with Search 20s and Explore 15s stage timeouts.
- The union is 12 unique sources across the two historical runs: the original ten-source cohort plus 铅笔轻说 and 次元姬子. Neither report has phase-level timing; do not label these as proven network or Rhino timeouts.
- Static review suggests 铅笔轻说's Explore timeout occurs before parsing because its Explore rule has no `bookList`; 次元姬子's exact key/page URL fast-path is blocked by unrelated BookInfo templates. Both are hypotheses pending phase evidence.
- See task audit `R3-ADDITIONAL-PUBLIC-SOURCE-TIMEOUT-TRIAGE-20261208-025` for source-level detail. Status remains **historical static triage only / no current live-source verification / no code change**.


### 2026-12-08 — Historical ten-source phase report reviewed as a baseline

- Inspected Run #8 artifact `16096786066` (run `47895793014`, SHA `13e85e999f55435f697ddfd2611bd73070004344`). All ten original timeout sources had zero HTTP calls, zero parser phase events and one failed Rhino evaluation each; 3 hit the 65s diagnostic cap and 7 returned `RULE_TIMEOUT`. The instrumentation JUnit passed, while the workflow shell status-capture step failed on an empty exit variable.
- This is pre-fast-path evidence and must not be treated as a current-HEAD result. It supports investigating 次元姬子's guard-blocked key/page expansion; 铅笔轻说's Explore-only timeout has a static URL and missing Explore `bookList`, so it needs a separate transport-phase diagnosis.
- No new live requests or CI were started. Detailed records remain in the R3 task audit.


### 2026-12-08 — Existing workflow state left untouched during timeout triage

- Observed existing ten-source diagnostic Run #12 (`47947496846`) still in progress and First-layer Build Run #5331 (`47947496988`) successful, both on SHA `299d043716a2748cb64e08483d27b5987e958be8`, not this triage's documentation HEAD.
- No CI was triggered or cancelled. Documentation updates used `[skip ci]`; do not treat these older-SHA runs as current 80-source timeout verification.


## 2026-12-08 — User pivot: complete the pinned Legado core; Runtime-3.0 Stage-0 closure registration

- **User direction:** timeout evidence must be retained, then the main task is to complete the Legado core. The timeout triage is no longer the active implementation priority.
- **Timeout record:** see the appended 2026-12-08 section in audit docs/audits/task-r3-public-source-runtime-compat-20261207-003.md. Historical cross-run union = 12 unique sources with harness-stage timeouts across two old 80-source runs; this is not a current live timeout count or a causal attribution. The fixed corpus remains 80 sources.
- **Task ID:** R3-RUNTIME3-STAGE0-CORE-CLOSURE-20261208-026
- **Starting exact HEAD:** ee42e3b386820513de20368b83a0905af50efdda (the preceding audit-record commit); branch integration/legado-upstream-runtime; pinned upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Goal:** close the remaining Runtime-3.0 Stage-0 evidence gaps across the complete book-source execution closure: upstream source/API declarations and call graph, Gradle/dependency/resource/reflection closure, typed Host Ports and Android boundary, model/rule/JS/HTTP/Cookie/login/WebView/cache lifecycle dependencies, data ownership and all production callers. Deduplicate already completed Stage-0 slices (§24.42–§24.53 and registrations 4.1–4.7); do not repeat completed audits or treat matching names/type shapes as behavioral parity.
- **Current known state:** Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO. Runtime-3.0 is the governing architecture. The prior B′/Room candidate is historical evidence only and must not be assumed as the chosen architecture. Full Legado compatibility is NOT ESTABLISHED.
- **Allowed files for this registration:** docs/audits/legado-runtime-3.0-stage0-architecture-audit.md, this overview, and the timeout parent audit only. Source, test, fixture, Gradle, dependency, workflow, database/schema, UI, branch, and data files are read-only during this Stage-0 slice.
- **Required audit method:** inspect the exact pinned upstream declarations and reachable callers; search the whole current host tree for implementations, adapters, overloads, fallbacks, tests and production wiring; map each dependency to a typed Host Port or identify a blocker; record exact source paths/line ranges and pinned/current blob or commit identity; separate source facts, static inference and dynamic-unverified behavior. Compare the entire reachable runtime closure, not a hand-picked subset.
- **Risks to resolve:** omitted transitive dependency/resource/manifest/reflection edges; Android Context/Room/DAO leakage; lossy shadow models or Map/Any? bridges; missing overloads/return-object ABI; source/global JS state leakage; cancellation/thread/Coroutine lifecycle mismatch; HTTP/TLS/Cookie/login/WebView semantic drift; incomplete cache/batch lifecycle; multiple writers or unsafe migration; accidentally importing Legado UI/Reader or excluding a real book-source dependency.
- **Required output:** one deduplicated upstream-symbol/API inventory; dependency/resource/manifest graph; production caller graph; typed Host Port matrix; data-owner and transaction matrix; exact parity/gap matrix with blockers and evidence; Runtime-3.0 boundary GO/NO-GO recommendation; separate, small Stage-1 implementation registrations ordered by dependency.
- **Validation boundary:** this Stage-0 slice is static/source architecture audit only. No production/test changes, no Gradle/build/test/CI/APK, no live-source requests, no emulator/device work, no Layer 2 or eight-category acceptance. Layer 1 remains exactly four groups and is not run as part of this audit.
- **Exit criteria:** every reachable book-source API and dependency is classified; no unexplained production caller or transitive dependency remains; all data domains have explicit owners/writers/transactions or recorded blockers; Runtime-3.0 boundary has evidence-backed GO/NO-GO; Stage-1 work is split into preregistered allowlists with regression/contract tests. Until these criteria are met, do not start broad production implementation or claim the core is complete.
- **Status:** REGISTERED / STAGE-0 AUDIT IN PROGRESS / NO CODE OR CI AUTHORIZED.


### 2026-12-08 — Task 026 checkpoint result: production runtime is a bounded host subset

- Added exact source/Gradle evidence in stage-0 architecture audit §24.413 and mirrored the result in docs/required/03-LEGADO-RUNTIME.md.
- Confirmed app module dependencies: integration-contract + legado-runtime + legado-rhino; legado-runtime-poc is not connected to production app.
- Confirmed production legado-runtime compile source set contains only the seven upstream rule model classes and GsonExtensions. integration-contract compiles a small pinned parser subset and local bridges, but not pinned AnalyzeRule or AnalyzeUrl.
- Confirmed BadcatReadingEngineFactory wires host SourceReadingEngine/services, custom HTTP gateway, Rhino host and Android WebView. It does not call pinned WebBook/BookList/BookInfo/BookChapterList/BookContent/AnalyzeRule/AnalyzeUrl.
- The host Search/Detail/TOC/Content pipeline is explicitly bounded; the content parser rejects several upstream features including webJs, sourceRegex, subContent, imageDecode, payAction, callBackJs and contentBatch. Full AnalyzeRule state, live upstream Book/BookChapter objects and BatchContentContext are not connected.
- **Interpretation:** the current app is not the complete Legado core. This is now a source-backed architectural gap, not merely an unverified concern. Do not call the current build full-compatible or patch only one class at a time.
- **Next work:** close the remaining complete API/overload inventory, transitive dependencies/assets/manifest/reflection/R8/native/license closure, production caller graph, typed HostPort contracts and single-owner data boundaries. Then issue the Runtime-3.0 Stage-0 GO/NO-GO and preregister implementation slices in upstream dependency order.
- **Gate:** Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; no source/test/Gradle/workflow/CI/APK/live-source work performed in this checkpoint.


### 2026-12-08 — Task 026 second checkpoint: Rhino receiver and batch-content closure

- Added §24.414 to docs/audits/legado-runtime-3.0-stage0-architecture-audit.md and mirrored the result in docs/required/03-LEGADO-RUNTIME.md.
- Confirmed current host Rhino binds java to RhinoSafeSourceJavaExtensions and source to a separate RhinoSourceLoginExtensions; host java.getSource() returns a Map snapshot. Pinned AnalyzeRule/AnalyzeUrl use live receiver objects and BaseSource as source. This is a JS object-identity and behavior gap.
- Confirmed the host has no functional batch-content context: getBatchContext() returns null and cacheContent() throws. Pinned JsExtensions routes through a live BatchContentContext with chapter identity, save tokens, replacement and persistence.
- The first-class method-name scan is only a coarse screen; no full overload/JVM descriptor parity is inferred. Existing JsExtensions ABI tasks remain to be consolidated.
- **Next:** finish current exact-branch method/overload map, login/header/cookie/jsLib/navigation lifecycle, BatchContentContext and durable cache/save-token ownership, then close dependency/resource/reflection and all production callers before Stage-0 GO/NO-GO.
- **Gate:** Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; static audit only; no source/test/Gradle/workflow/CI/APK/live-source work.


### 2026-12-08 — Task 026 checkpoint: exact-branch JS/BaseSource and session lifecycle consolidation

- Reviewed exact current branch HEAD `b8d69e559da6676cc1e54c3a0b2cfd69804f7c94` (seven commits after the task's registered start HEAD; all seven were documentation-only). Pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Consolidated the prior §24.62 JsExtensions/JsEncodeUtils inventory with current Rhino receiver wiring. Pinned base surface = 77 JsExtensions public names + 27 JsEncodeUtils names; the current `RhinoSafeSourceJavaExtensions` exposes 125 public names but is not an implementation of either upstream interface. Six pinned base names are absent from that Java facade: `openVideoPlayer` and the five read/theme configuration methods. Source-level overload-count deltas remain for ajax/ajaxAll/ajaxTestAll/get/timeFormat/timeFormatUTC; no compiled parity is inferred.
- Current `source` binding is `RhinoSourceLoginExtensions`, a 19-method bridge rather than pinned BaseSource. Fourteen BaseSource names are absent from that narrow bridge; some functions live in separate services/callbacks, but the live BaseSource receiver identity and inherited JsExtensions behavior are still missing. Confirmed return/nullability differences in login header/info and source variable APIs; legacy login form initialization is not reproduced by the current stored-JSON map accessor.
- Login UI v2 render/action/check flows are implemented in `LegadoSourceLoginUiV2Service` and called by `SourceLoginUiV2Activity`, not as the pinned BaseSource JS receiver methods. Header evaluation, login-header persistence, Cookie synchronization and login UI are split across host services.
- Cookie storage is domain-bucketed on both sides, but the persistence owner differs (pinned Room CookieDao/CacheManager/CookieManager vs host SharedPreferences + process session store/OkHttp CookieJar); exact error, empty-value, session, WebView and cleanup parity remains open. Source variables/KV and jsLib/mainJs scope ownership also need complete caller-level reconciliation.
- Catalog mutation invalidation and host source-scope cleanup have a useful existing foundation, but all mutation and cleanup callers remain to be closed. BatchContentContext remains a confirmed production blocker: null context and throwing cacheContent.
- Detailed exact blob hashes, source lines, method counts, behavior differences, ownership notes and remaining Stage-0 work are in `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` §24.415.
- **Disposition:** intermediate static audit only; Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO. No production/test/Gradle/workflow/CI/APK/live-source/device changes or validation execution.


### 2026-12-08 — Task 026 dependency/resource checkpoint

- Reconciled current module declarations: production App depends on integration-contract, legado-runtime and legado-rhino; Runtime still compiles only seven rule models plus GsonExtensions and declares only coroutines-core/Gson/AndroidX annotation. The Rhino engine module and parser source set do not supply the complete upstream BaseSource/AnalyzeRule/AnalyzeUrl and book lifecycle closure.
- Reused the historical dependency/notice evidence in §24.249 rather than rerunning resolution. Runtime dependency ownership, Room/DAO, Commons Text, App-only host APIs, native libarchive/zlib provenance and packaged notices remain open.
- CryptoJS app asset matches the pinned upstream content except for the final newline. Host Rhino consumer rules are comment-only while pinned upstream Rhino has an explicit keep rule; current App build does not declare Release minification/R8, so no release ABI/shrinker parity is established.
- Current manifest/resource comparison is partial: host App has INTERNET and cleartext enabled; pinned upstream references a network security config and a larger set of App components. Reachable source browser/WebView/login/verification/file/native operations still need explicit manifest/resource/Host Port mapping.
- Exact build/resource blobs, prior dependency evidence reuse, limits and remaining closure are in audit §24.416.
- **Disposition:** static checkpoint only; Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO. No source, tests, Gradle, dependencies, workflow, manifest, license, notice, packaging, CI, APK or device changes/execution.


### 2026-12-08 — Task 026 BaseSource login parity checkpoint

- Confirmed a concrete JS-source login gap: pinned `BookSource.getLoginJs()` uses `mainJs` for JS sources; current host `source.login()` callback reads only `loginUrl` and can no-op when it is blank. Login UI v2 is a separate Activity/service and does not replace the normal BaseSource login v1/default-form path.
- Corrected the storage assessment: host login-info persistence already uses Android-ID-derived AES through `SymmetricCryptoAndroid`, matching the pinned storage format shape, and migrates legacy plain JSON. Do not treat it as a plaintext-storage gap.
- Remaining differences include nullable/return/error contracts, legacy `getLoginInfoMap()` initialization, missing source receiver methods (`getHeaderMap`, `refreshExplore`, `refreshJSLib`, `putConcurrent`, `evalJS`) and split java/source/cookie/cache object identity.
- Exact caller evidence and Stage-1 implications are recorded in audit §24.417. Static audit only; Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO.


### 2026-12-08 — Task 026 production caller and Host Port checkpoint

- Current production flow is a host CSS/parser subset plus string-only Rhino callbacks: Search/Explore/Detail/TOC/Content services are wired by `BadcatReadingEngineFactory`; the source-facing `LegadoRuleRuntime` interface is not injected into `SourceReadingEngine`, and `PinnedLegadoRuleAnalyzer` only splits rule expressions.
- Content parsing explicitly rejects `webJs`, `sourceRegex`, `subContent`, `imageDecode`, `payAction`, `callBackJs` and `contentBatch`. The five upstream lifecycle objects are still not in the production call graph.
- Five typed Runtime Host Port interfaces exist in `:legado-runtime`, but the inspected production runtime uses separate App-owned WebView/browser interfaces and callbacks rather than those types. The v2 login/catalog standalone runtimes also lack the browser-dialog host wired by the main reading factory.
- Exact activity/service/parser call graph, source blob hashes, port ownership and next boundary work are in audit §24.418.
- **Disposition:** static audit only; Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO.


### 2026-12-08 — Task 026 data-owner and transaction checkpoint

- Mapped upstream Room owners (BookSourceDao, BookDao, BookChapterDao, CookieDao, CacheDao) against current host AtomicFile catalog, FileChapterContentCache, SharedPreferences login/KV/Cookie stores and process-local SourceRevisionRegistry.
- Confirmed the BookSource identity mapping is aligned: pinned `BookSource.getKey()` returns `bookSourceUrl`; the host codec reads that field as `sourceId` and projects it as `BookSource.id`.
- Host login-info AES encryption is already aligned in key derivation/crypto shape; preserve it. Cookie is domain-bucketed on both sides. These partial matches do not make the storage owners or transaction semantics identical.
- The host has atomic file writes and revision/save-token fences, but no authoritative Book/BookChapter Room owner or full upstream metadata write path. BatchContentContext still requires live chapter candidates and the upstream ContentSaveToken.
- Detailed owner/writer/transaction matrix and remaining Stage-0 blockers are in audit §24.419.
- **Disposition:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO.

- The concrete browser host implements video-player and reader/theme configuration calls and the WebView bridge exposes them; however the Rhino source-script `java` facade still lacks the six corresponding pinned methods (including map variants), and floating video remains unsupported. See audit §24.418.

### 2026-12-09 — Task 026 direct-import dependency closure checkpoint

- Added Stage-0 audit §24.420 with exact pinned import/blob/line evidence for `AnalyzeRule`, `AnalyzeUrl`, `BaseSource`, `JsExtensions` and `BatchContentContext`, then reconciled it against the current `:legado-runtime`, `:integration-contract` and App Gradle source/dependency declarations.
- Confirmed the production Runtime compile source set remains only seven upstream rule-model classes plus `GsonExtensions.kt`; integration-contract compiles four pinned parser classes and local parser bridges, not the authentic AnalyzeRule/AnalyzeUrl lifecycle.
- Direct imports expose App-owned CacheManager/CookieStore/BackstageWebView/AppConfig, source/book/chapter entities, Rhino scope, BookHelp/save-token, media and UI callback dependencies. The App→Runtime dependency direction means Runtime cannot simply depend back on App; copying the upstream files or adding the App dependency list wholesale would not establish a valid core boundary.
- This is an import-level dependency map, not a complete transitive graph or a behavior/ABI/build result. Product-specific imports (for example Media3/Glide) still require caller classification. Native/resource/manifest/reflection/license closure remains open.
- **Disposition:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO. No production/test/Gradle/dependency/workflow/manifest/schema/UI changes; no build/test/CI/APK/live-source/device execution. The next audit is caller-specific transitive closure for the reachable source-runtime services and their typed Host Ports.


### 2026-12-09 — Task 026 checkpoint: CacheManager / CookieStore / SharedJsScope / WebView service boundary

- Added detailed source-backed Stage-0 audit §24.421 in `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`.
- Compared pinned `CacheManager`, `CookieStore`, `SharedJsScope` and `BackstageWebView` against the current Badcat source-scoped file cache, chapter cache, OkHttp CookieJar/session store, Rhino source runtime and factory wiring.
- Findings: upstream CacheManager is a Room + memory LRU + ACache multi-tier service with TTL and typed accessors; host file/script cache and chapter cache are separate primitives, not a complete equivalent. Upstream CookieStore merges domain-persistent, memory and WebKit session state; host CookieJar has SharedPreferences domain persistence, process session state and explicit WebView import, but exact JS/API/error/merge parity remains unproven. Upstream SharedJsScope owns jsLib/CryptoJS shared bindings, weak LRU and creation/removal lifecycle; host source-scoped Rhino runtime is not yet proven equivalent. BackstageWebView's UI-thread, cancellation, timeout, callback, cookie and destroy lifecycle requires a typed Host Port.
- This is a named-service boundary audit, not complete transitive closure. Native/resource/manifest/reflection/license edges and all reachable production callers remain open.
- **Disposition:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO. Static GitHub inspection only; no code/test/Gradle/workflow/CI/APK/live-source/device changes or execution.


### 2026-12-09 — Task 026 checkpoint: BatchContentContext / ContentSaveToken caller closure

- Added source-backed Stage-0 audit §24.422 using pinned BookHelp, BatchContentContext, BookContent, JsSourceEngine and JsExtensions at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream batch flow captures a per-chapter ContentSaveToken at request start, binds a live BatchContentContext into AnalyzeRule/JS-source execution, resolves chapter objects by index (URL aliases only when unique), applies the source replacement rule, persists via BookHelp.saveContent, closes context in finally, and returns missing chapters for single-chapter fallback.
- Current Badcat production `RhinoSafeSourceJavaExtensions.getBatchContext()` returns null and `cacheContent()` throws; `SourceChapterContentService` only loads one chapter at a time using the host ChapterContentSaveToken/FileChapterContentCache. These are explicit unsupported batch semantics, not an upstream-equivalent implementation.
- Host FileChapterContentCache is a useful storage primitive but has a different token and owner contract; do not connect a second BookHelp/Room writer before the Book/BookChapter single-owner and transaction boundary is decided.
- **Disposition:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full Legado compatibility NOT ESTABLISHED. Static source audit only; no code/tests/build/CI/APK/live-source/device validation.


### 2026-12-09 — Task 026 checkpoint: Book / BookChapter persistence and TOC caller closure

- Added source-backed Stage-0 audit §24.423 in `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md`.
- Pinned Book uses Room `bookUrl` identity plus unique name/author conflict handling and stores Reader/product metadata; BookChapter uses `(url, bookUrl)` primary key, unique `(bookUrl,index)`, cascading Book FK, and a larger field set than the current host DTO. Upstream TOC parsing assigns ordered indices and updates Book summary/check metadata; caller ViewModels persist the chapter list separately.
- Current Badcat production `ReadingEngine` exposes reduced Book/BookChapter DTOs; `SourceTocService` only parses/deduplicates/reindexes and emits transient partial lists. `SourceBookActivity` keeps chapter lists in Activity memory. `BadcatReadingStateRepository` stores progress/bookmarks/history, not canonical Book/BookChapter entities; `FileChapterContentCache` stores parsed content, not the upstream metadata/repository contract.
- Identified blockers: no authoritative Book/BookChapter owner; missing entity fields and uniqueness/transaction behavior; TOC metadata and chapter persistence not connected; host progress identity differs from upstream Book/Chapter identity; parsed-text cache and BookHelp content-file/token lifecycle must not become competing writers.
- No database choice, schema, Room DAO, migration, source/test/Gradle/workflow or UI changes were made. No build/test/CI/APK/live-source/device validation was run.
- **Disposition:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED. Next: close native/resource/manifest/reflection/R8/license closure and remaining reachable production callers/typed Host Ports, then produce evidence-backed Stage-0 GO/NO-GO.

### 2026-12-09 — Task 026 checkpoint: native/resource/manifest/R8/license closure

- Added Stage-0 audit §24.424. Host manifest currently declares INTERNET and broad cleartext traffic but has no network-security config; upstream has a config with debug user/system trust anchors and additional broad-product permissions that must be caller-classified rather than copied wholesale.
- Host source tree lacks the pinned JS single-file source template, Cronet metadata/resource set and packaged app license directory. CryptoJS exists and its content match (apart from final newline) is already recorded in §24.416.
- Host app declares a bounded dependency list; the Runtime module owns only coroutines/Gson/annotation and seven rule-model sources. AnalyzeRule/AnalyzeUrl/BaseSource/JsExtensions import further Rhino, Room, WebView, Commons Text, Glide, Media3, Cronet and archive/service symbols whose full transitive caller/owner closure remains open. Host declares libarchive but no checked-in jniLibs; transitive native ABI/package contents remain unverified.
- Upstream Release uses minification/resource shrinking and extensive keep rules; current Badcat Runtime consumer rules are empty, Rhino consumer rules are comment-only, and no equivalent Release shrinker configuration is present. Reflection/JavascriptInterface/Gson/Rhino release ABI parity is not established. Root-level GPL notices exist, but packaged app license assets are incomplete/unverified.
- No production/resource/manifest/dependency/shrinker/native/license edits, build, test, CI, APK or device validation were performed. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO. See §24.424 for exact blob identities and unresolved classification.

### 2026-12-10 — Task 026 checkpoint: interactive WebView / browser Host Port caller map

- Starting exact HEAD: `7a3190e94784fb2cc23e358cc32bca4d06ae877b`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Traced production wiring from `BadcatReadingEngineFactory` into separate `AndroidSourceWebViewHost`, `SourceBrowserDialogHost` and source-scoped Rhino bindings. The two WebView/browser hosts are distinct execution contexts and cannot be treated as interchangeable.
- Confirmed the concrete `SourceBrowserDialogHost` overrides all ten methods in `SourceBrowserDialogHostPort`; its default throwing methods are fallbacks, not missing production overrides. `AndroidSourceWebViewHost` implements the four-method `SourceWebViewHostPort` and uses request-owned WebView cleanup.
- Compared pinned `WebJsExtensions` / inherited `RssJsExtensions` with the tokenized Badcat JavaScript Proxy bridge. The token wrapper is an intentional host boundary, but Promise/error/cancellation/receiver/return-object behavior still requires differential proof.
- Confirmed remaining gap: floating video playback (`isFloat=true`) is explicitly unsupported in `SourceBrowserDialogHost`; RSS-only `open` route behavior still needs exact caller classification.
- **Disposition:** static source audit only; no source/test/Gradle/workflow/CI/APK/live-source/device execution. Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED. Detailed source/blob evidence is in architecture audit §24.425.



### 2026-12-09 — Task 026 checkpoint: Runtime Host Port production wiring

- Added Stage-0 audit §24.425 at exact branch HEAD 7a3190e94784fb2cc23e358cc32bca4d06ae877b, pinned Legado SHA unchanged.
- Rechecked RuntimeHostPort.kt against the production factory and Rhino runtime. The five Runtime-owned ports are declarations only; production composition still injects App-owned SourceWebViewHostPort / SourceBrowserDialogHostPort and host callback lambdas. The two contract families are not wired as one Runtime boundary.
- The current Host Port declaration also does not by itself establish live BaseSource/AnalyzeRule/AnalyzeUrl receiver identity, Book/BookChapter repositories, Cookie/session, generic cache, jsLib/shared scope, save-token or batch-context ownership. This reinforces the Stage-0 boundary gap; it does not authorize a one-class patch.
- Next: finish the remaining reachable caller + transitive dependency/resource/reflection/native/license classification and reconcile the complete typed Host Port/data-owner matrix before issuing Stage-0 GO/NO-GO and preregistering Stage-1 implementation slices.
- Disposition: Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED. Static GitHub inspection only; no source/test/Gradle/workflow/CI/APK/live-source/device validation.


### 2026-12-10 — Task 026 checkpoint: WebView HEAD response-shape differential

- Added architecture audit §24.426 using fixed upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a` and current Badcat production source snapshot `7a3190e94784fb2cc23e358cc32bca4d06ae877b`. The branch comparison shows only documentation commits after that source snapshot.
- Confirmed a reachable browser ABI mismatch: pinned `WebJsExtensions.head()` serializes the upstream response `headers()` map; Badcat sync `java.head()` and async `headAwait` serialize a host-specific `{"namesAndValues":[...]}` wrapper derived from a flattened alternating list. Duplicate-header behavior and actual JS consumer impact still need a separately registered differential/runtime test.
- Reconciled overlap: BookSource/RSS `open` route classification, `searchBook(key, BookSource)`, SourceLogin callback lifecycle and floating-video behavior already exist in §24.12/§24.16/§24.425 and category-3 §26.3; they were not duplicated as new findings.
- Documentation-only result. No production/test/Gradle/workflow/dependency/UI/schema changes and no tests/build/CI/APK/device/live-source validation. The current Stage-0 audit registration remains read-only; no Layer-1 or Layer-2 work was triggered.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** continue remaining reachable caller/return-object and transitive dependency/reflection/resource/native/license closure; reconcile typed Host Ports and data owners before Stage-0 GO/NO-GO.


### 2026-12-10 — Task 026 checkpoint: WebJsExtensions dispatch and receiver-context matrix

- Reviewed current branch HEAD `9cca72390afbb016ae5da7d3020b4dd818c8db3b` (source snapshot unchanged since `7a3190e94784fb2cc23e358cc32bca4d06ae877b`; intervening commits are documentation-only) against pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Pinned source surfaces: `WebJsExtensions.kt` blob `dd6532396b8f02e37376885aa2c6c1e430af1ad9`, `RssJsExtensions.kt` blob `8e01035e8d5802ed931ac46050cd45cfb0254701`, and `JsExtensions.kt` blob `f6808edd2a0d312e8bd13649935dea444cb82581`. Host surfaces: `SourceBrowserJavascriptBridge.kt` blob `7c51179bfe941ab8b8e0b7cbddc10b307937fbb3`, `RhinoSafeSourceJavaExtensions.kt` blob `09e23b5ac3a7d4504886a0eef023970d669a322d`, and `RhinoSourceScriptRuntime.kt` blob `bee968edaf6cb2659f405103da0a16d70a82941e`.
- Pinned WebJs adds `upConfig` and `request`, exposes its synchronous web methods, and inherits the RSS receiver surface; RSS in turn uses the live `BaseSource` and `AnalyzeRule` and has a distinct `searchBook(key, BookSource)` overload. SourceLogin adds a further callback/UI lifecycle. These are separate receiver contexts, not one flat Java method list.
- Enumerated the 16 pinned async dispatcher labels (`run`, ajax/connect/get/head/post Await, webView/webViewGetSource Await, three crypto operations, createSignHex, downloadFile, readTxtFile, importScript, getString). The Badcat dialog dispatcher has corresponding labels. This closes the name-level dispatch inventory only; it does not prove Promise settlement, exception text, Activity-scope cancellation, cache ownership or result-object parity.
- Confirmed architectural boundary: Badcat's tokenized `SourceBrowserJavascriptBridge` is the visible browser-dialog adapter. It binds separate java/source/cache proxies and adapts returned AnalyzeRule element objects. It is not the source-rule Rhino receiver and does not establish the pinned live `BaseSource`/inherited `JsExtensions` object graph used by search/detail/TOC/content evaluation. Keep the browser dialog and background source-evaluation WebView call paths separate.
- The already-confirmed HEAD response-shape gap in §24.426 remains the only newly re-confirmed concrete mismatch in this dispatch slice; do not duplicate it. Floating video, SourceLogin callback, RSS route classification, live BaseSource identity, and batch context remain cross-referenced to §§24.415/24.418/24.422/24.425.
- **Disposition:** static source/caller inventory only. No code, test, Gradle, dependency, workflow, schema, UI, CI, APK, device or live-source changes/execution. The user's current permission to verify does not expand Task 026's registered read-only allowlist or authorize Layer 2; no validation job was triggered.
- **Gate:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next dependency-ordered closure remains the remaining source-runtime caller/return-object matrix plus transitive dependency/reflection/native/resource/license classification, followed by a reconciled typed Host Port and single-owner matrix before Stage-0 GO/NO-GO.


### 2026-12-10 — Task 026 checkpoint: JsEncodeUtils inherited API name coverage

- Compared pinned `JsEncodeUtils.kt` (blob `c75b61650db2abdd64a09d2bd8340ef14c2947b3`, upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`) with Badcat `RhinoSafeSourceJavaExtensions.kt` (blob `09e23b5ac3a7d4504886a0eef023970d669a322d`).
- Static declaration-name inventory found 27 unique upstream encode/crypto helpers and all 27 names present in the host Java-extension class: HMacBase64/HMacHex, AES encode/decode families, DES and triple-DES helpers, createSign/createSymmetricCrypto/createAsymmetricCrypto, digestHex/digestBase64Str, md5Encode/md5Encode16. This closes only the name-presence check for the inherited JsEncodeUtils surface.
- **Not proven:** exact overload/JVM descriptors, nullable/default behavior, byte-array vs String return semantics, transformation/provider availability, padding/IV/key handling, Base64 flags, exception behavior, algorithm test vectors, and JS-visible exposure in each distinct source/browser receiver. The host class has additional methods not declared by JsEncodeUtils; do not treat those as upstream API parity.
- No source or test changes and no crypto execution/differential tests were run. The result is static inventory evidence only; it does not promote Stage-0 or authorize Stage-1.
- **Gate:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED. Next: continue exact signature/return-object and production caller mapping, then close transitive dependency/reflection/native/resource/license ownership before the Stage-0 architecture decision.


### 2026-12-10 — Task 026 checkpoint: JsExtensions receiver signature and returned-object parity

- Added source-backed architecture audit §24.427 at source baseline HEAD `2962f0e19f42ba9a5656b6fda93922d53b1e5f5b`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Confirmed exact receiver deltas: pinned `getSource(): BaseSource?` vs host detached `Map<String, Any?>`; nullable `getTag()` vs non-null host String; pinned typed `BatchContentContext?` vs host `Any? = null`; upstream batch cache saves through Wrapper-unwrapped chapter identity while host cache write always throws; pinned `getStringList` returns nullable `List<String>?` while host overloads return `Array<String>`.
- These are not repaired by method-name coverage. Source object identity, JS collection ABI, batch save-token/replacement/persistence and the production Search/Explore/Detail/TOC/Content caller graph remain blockers. No method-only patch is authorized by the current Stage-0 registration.
- Documentation-only static audit; no tests/build/CI/APK/device/live-source execution. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 checkpoint: AnalyzeRule continuation and selector-list return parity

- Compared pinned `AnalyzeRule.kt` (blob `7591a026a072ac8a6fe4902add0795812fe0a0a6`) with Badcat `RhinoSafeSourceJavaExtensions.kt` (blob `09e23b5ac3a7d4504886a0eef023970d669a322d`).
- Confirmed pinned `AnalyzeRule` itself implements `JsExtensions`; `setContent` / `setBaseUrl` return the same live AnalyzeRule object, and `getStringList` returns nullable `List<String>?`. Host `java.setContent/setBaseUrl` return a narrow `RhinoSourceAnalyzeRuleFacade`; the base host Java helper returns non-null `Array<String>`, while the WebView-facing facade returns Gson JSON as a String and literal `"null"` for an empty rule.
- This adds a concrete continuation/returned-object mismatch beyond the receiver-level differences in §24.427. No explicit JSON-to-JavaScript-array decoder was found in the inspected facade. Five checked-in Android source fixtures were searched; none contained literal `setContent`/`getStringList` calls, which is not a complete external-source caller scan.
- Evidence and boundaries are in architecture audit §24.428. Static comparison only; no source/test/Gradle/workflow/schema/UI changes and no tests/build/CI/APK/live-source/device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next: continue remaining source-runtime returned-object/caller and transitive dependency closure before the Stage-0 architecture decision.


### 2026-12-10 — Task 026 checkpoint: AnalyzeUrl request/result and resource closure

- Added architecture audit §24.429 comparing pinned `AnalyzeUrl.kt` at Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a` with Badcat `LegadoUrlResolver`, `SourceHttpGateway`, `SourceRequestFactory` and `SourceRuntime`.
- Confirmed host URL option `type` and `serverID` are explicitly rejected; pinned `type` selects byte retrieval and hex string output. Host `LegadoResolvedUrl` also does not carry `origin`; its actual network effect remains unproven. Pinned AnalyzeUrl exposes separate string/raw Response/byte-array/InputStream/upload paths, while the current gateway emits a `SourceHttpResponse` DTO path. Do not infer raw response/stream/upload parity from DTO fields.
- Pinned request setup also includes strict-first/legacy option parsing, JS/shared-scope bindings, source/chapter variables, cookie setup, per-source concurrency rate limiting, GET/POST/HEAD encoding and response transformation. These must be mapped to a single execution context and typed host/resource owner; do not add parallel cookie/rate-limit/cache owners.
- Static audit only. No production/test/Gradle/dependency/workflow/manifest/schema/UI changes; no tests, Layer-1 CI, Layer-2, build, APK, live-source or device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next: close exact AnalyzeUrl callers and response/stream ownership, then remaining dependency and data-owner matrices before Stage-0 decision.


### 2026-12-10 — Task 026 checkpoint: AnalyzeUrl caller and response-resource closure

- Audited the exact current source snapshot 7a3190e94784fb2cc23e358cc32bca4d06ae877b; branch HEAD before this docs-only checkpoint was fa7072f3ed7ba1cbf3d1e0bf845cdeca7a7681b3. Compare confirms the 14 intervening commits were documentation-only. Pinned upstream remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Mapped the pinned Search/Explore/Detail, TOC pagination, chapter-content pagination, contentBatch, AnalyzeRule URL helper, JS ajax/ajaxAll/ajaxTestAll/connect/downloadFile, BookHelp source-image and BookCover callers to exact source paths/lines. Product-only RSS, dictionary, browser, review, audio/TTS, upload, local import and video callers remain separately classified rather than being pulled wholesale into the novel engine.
- Confirmed the host production graph is a Badcat SourceReadingEngine plus custom Search/Explore/Detail/TOC/Content services and a shared SourceHttpGateway; it does not call pinned WebBook/BookContent/BookChapterList. Host response transport eagerly buffers/closes OkHttp responses and exposes a DTO, not raw Response/InputStream/multipart upload. Source image-byte decoding is not wired to the novel service graph. Batch context remains the already-recorded §24.422 blocker.
- New concrete deltas: pinned base HTTP defaults are connect/read/write/call 15s/60s/15s/60s, while host defaults are 20s/60s/30s/60s; pinned URL-option timeout changes read timeout only, while host has one timeout field that also derives whole-call timeout. The host synchronous Rhino HTTP callbacks use runBlocking(Dispatchers.IO); active source-job cancellation propagation is not established. Host ajax lacks the upstream post-failure ensureActive recheck. These require differential tests; no behavioral parity is claimed.
- Detailed evidence, blob identities, exact paths/line ranges and typed Host Port additions are in architecture audit §24.430.
- Documentation-only static audit. No source/test/Gradle/dependency/workflow/schema/UI changes and no tests, Layer-1 CI, Layer-2, build, APK, live-source or device execution.
- Gate unchanged: Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next: complete reachable JS/AnalyzeRule overload and returned-object parity plus remaining transitive dependency and single-owner matrices before the Stage-0 architecture decision.


### 2026-12-10 — Task 026 checkpoint: source receiver and overload inventory

- Static declaration inventory completed for pinned JsExtensions, RssJsExtensions, WebJsExtensions, SourceLoginJsExtensions, AnalyzeRule and AnalyzeUrl, and host RhinoSafeSourceJavaExtensions, RhinoSourceAnalyzeRuleFacade, RhinoSourceLoginExtensions and SourceBrowserJavascriptBridge.
- Pinned AnalyzeRule binds java=this and returns its live object from setContent/setBaseUrl; Badcat binds separate java/source/cookie/cache adapters and returns a narrow facade. Eight pinned AnalyzeRule public method names are absent from the host Java/facade receiver. Pinned AnalyzeUrl has 51 unique names; the host does not expose a same-type AnalyzeUrl facade, with 45 method names absent on the Rhino Java receiver. These are source API/receiver gaps, not proof that every imported source calls each method.
- The host browser/RSS/login APIs are split across separate bridge classes; name-only counts are not a compatibility proof. Pinned SourceLogin UI methods still require consumer mapping.
- Full declaration counts, missing method names, overload/return-value differences and the differential test matrix are recorded in architecture audit §24.431.
- Documentation-only static inventory. No product/test source changes and no tests/build/CI/APK/live-source/device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 checkpoint: direct dependency and module-owner closure

- Compared pinned app/modules/rhino/modules/book Gradle declarations and version catalog with Badcat app, legado-runtime, legado-rhino and integration-contract declarations.
- Confirmed matching direct versions for OkHttp, Gson, Jsoup, JsoupXpath, JSONPath, coroutines, Hutool, Bouncy Castle, Brotli, libarchive and QuickTransfer. Rhino intentionally uses the API-28-safe 5.3.0-legado.4-badcat.1 derivative rather than the unpatched upstream .4 artifact; preserve the existing fixed-artifact gate/provenance.
- Confirmed the host Runtime module contains only seven pinned rule-model classes plus GsonExtensions; integration-contract compiles a bounded parser/RuleAnalyzer slice, not full AnalyzeRule/AnalyzeUrl/WebBook/BookContent. Host app does not directly declare Commons Text, Glide, Room, Media3 or Cronet. Commons Text is used by pinned AnalyzeRule HTML4 unescape; Glide is reachable through source image/cover paths; Room owns upstream book/chapter/batch persistence; Cronet is an optional upstream HTTP interceptor path; Media3 is audio/video product scope. Each is classified separately rather than blindly copied.
- Existing resource/native/license gaps from §24.424 remain; no resolved dependency graph or packaged AAR/JAR/native inspection was run in this static pass. Exact module/build blob IDs, versions, import owners and open decisions are in architecture audit §24.432.
- Documentation-only. No source/test/Gradle/dependency/workflow/resource/manifest/schema/UI changes; no dependency resolution, build, test, CI, APK, live-source or device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED. Next: reconcile the single authoritative data/session/cache/script/request/batch owners and the typed Host Port matrix before Stage-0 GO/NO-GO.


### 2026-12-10 — Task 026 checkpoint: source/book/chapter/session/cache owner matrix

- Traced the current owner graph from FileBookSourceCatalog and SourceRevisionRegistry through SourceReadingEngine, SourceChapterContentService, FileChapterContentCache, RhinoSourceScriptRuntime, source KV/file cache, login session and shared cookie jar.
- Confirmed several single-owner boundaries: full source JSON is retained by the catalog; descriptor revisions are published process-wide; source deletion/replacement fans out to all live Rhino runtime state, script KV/file cache, login session, cookie state and registered chapter caches; HTTP, WebView and cookie JS adapters share the factory cookie store. These guarantees remain process-local.
- Confirmed the core missing object graph: BookCandidate/BookDetail/BookChapter are host DTOs; the engine has no canonical live upstream Book/BookChapter repository; script bindings use book/chapter JSON snapshots; java/source/cookie/cache are separate adapters rather than pinned AnalyzeRule's live java=this object graph. BatchContentContext remains unsupported and cacheContent remains fail-closed.
- Refresh actions are package-scoped broadcasts; the production receiver-to-UI consumer path is not verified. The exact owner table and six remaining design decisions are in architecture audit §24.433.
- Documentation-only static audit. No source/test/Gradle/database/schema/workflow/UI changes; no tests/build/CI/APK/live-source/device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED. Next: settle one Book/Chapter persistence owner and BatchContentContext save-token owner before Stage-0 GO/NO-GO or Stage-1 implementation.


### 2026-12-10 — Task 026 correction: existing shelf and reading-state persistence

- Verified the current Badcat app does have SharedPreferences-backed FavoriteBooks, BadcatReadingStateRepository, bookmarks and reading history. These persist partial shelf metadata and URL-based progress/bookmarks/history; they are not full upstream Book/BookChapter entities or a durable TOC repository.
- ReadingProgressStore explicitly documents URL-keyed chapter restore and the need to resolve to the pinned Legado chapter index. SourceBookActivity holds TOC DTOs in Activity memory; SourceChapterActivity reloads TOC and passes both index and URL to content loading.
- Corrected the owner matrix: the unresolved gap is not "no reading state"; it is the absence of one canonical engine Book/BookChapter identity and the adapter preserving index/URL/reorder/duplicate semantics while keeping the existing shelf/progress stores as the single UI owners.
- Exact owners and five design decisions are recorded in architecture audit §24.434. No source/test/schema/DB changes or tests/build/CI/APK/device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 checkpoint: legacy BookSource login-form caller gap

- Compared pinned `BaseSource.hasLoginForm/hasLogin`, `SourceLoginActivity`, `SourceLoginDialog`, `SourceLoginJsExtensions` and `SourceLoginV2Delegate` with Badcat `SourceBrowserDialogHost`, `SourceLoginUiV2Activity` and `LegadoSourceLoginUiV2Service`.
- Confirmed the upstream login entry has three distinct paths: legacy RowUi JSON form, legacy inline `loginUi` JS-rendered form, and Login UI v2. No-form sources use WebView login. The current host correctly preserves form-before-WebView route precedence, but the legacy form route explicitly shows “旧版表单登录，当前未接入该表单格式”; only the v2 form and bounded loginUrl browser path are wired.
- This is a reachable BookSource login capability gap, not a v2 parser bug. The JS-source `mainJs` login selection and BaseSource login receiver differences remain the separate findings in §24.417.
- Exact upstream/host blob identities, route conditions, caller paths, required differential fixtures and exclusions are recorded in architecture audit §24.435.
- Documentation-only Stage-0 audit. No product/test/Gradle/dependency/manifest/workflow/UI changes and no tests, Layer-1 CI, Layer-2, build, APK, live-source or device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 schema correction: legacy RowUi is distinct from Login UI v2

- Compared pinned `RowUi` and `FlexChildStyle` with the host `LegadoLoginUiV2.Row` contract. Legacy forms are JSON arrays with nullable chars/default/viewName/style/options and six string row types; v2 is a versioned object with bounded rows/options and a different Row model.
- Reusing the v2 parser for legacy forms would reject the legacy root shape or lose legacy-only fields and dynamic UI styling. The implementation must keep three paths distinct: legacy RowUi JSON, legacy inline loginUi JS, and Login UI v2.
- Exact field/default matrix and differential fixture requirements are in architecture audit §24.436. Documentation-only; no source/test/CI/build/APK/device changes.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 checkpoint: Gradle / shrinker / manifest / native-resource closure (§24.437)

- Re-read current branch total and category-3 entry checklists; starting source HEAD was `a4e044aa08442c4e6cb505aa6334ef998f426305`. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Compared Badcat root/app/runtime/Rhino/contract Gradle declarations and manifest with pinned upstream app, modules:book, modules:rhino, version catalog and ProGuard/consumer rules. Exact blob identities and line-backed findings are recorded in architecture audit §24.437.
- Confirmed Badcat has the API-28-safe custom Rhino fork and matching core Rhino dependency families; this is not a full upstream book runtime. Badcat `:legado-runtime` currently declares only Gson/annotation, no `:modules:book` equivalent exists, and selected authentic model sources are compiled through the bounded `:integration-contract` source set.
- Confirmed Commons Text is absent from the inspected Badcat declarations although pinned AnalyzeRule's HTML4 unescape path uses it. Room's pinned entity/DAO/batch contract is also not implemented in Badcat; this remains a single-owner/typed-persistence decision, not permission to add Room or a second writer.
- Confirmed upstream Rhino consumer rules preserve runtime-visible HtmlUnit classes and upstream app rules preserve JsExtensions/entity/DAO/JsoupXpath/reflection surfaces. Badcat consumer rules are empty/minimal, but Badcat currently does not enable app minification; therefore this is a Release/shrinker risk, not a proven Debug failure. Resolved R8 version and minified artifact behavior remain unverified.
- Manifest comparison: Badcat intentionally keeps a small Badcat activity surface and INTERNET permission; upstream's broad permissions/services/providers include unrelated product features and must not be copied wholesale. The source file/archive helper APIs still lack a complete typed host file/archive service despite libarchive being declared.
- Native/resource comparison: Badcat declares libarchive at the pinned version but no archive helper runtime path or packaged native ABI inspection was performed. Upstream Cronet loader/native download and checksum path is optional and separately classified; it is not assumed mandatory for the shared OkHttp route.
- **Disposition:** documentation-only static audit. No source/test/Gradle/manifest/resource/workflow/schema/UI changes; no dependency resolution, tests, Layer-1 CI, Layer-2, build, APK, live-source or device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. Next: finish resolved AAR/JAR/native/resource/license graph, reflection/consumer-rule caller map and typed file/archive Host Port, then reconcile the full owner/transaction matrix before Stage-0 GO/NO-GO.


### 2026-12-10 — Task 026 checkpoint: file/archive helper and host-owner closure (§24.438)

- Registered read-only sub-scope `R3-S0-FILE-ARCHIVE-HOSTPORT-CLOSURE-20261210` under Stage-0 Task 026, starting from integration branch HEAD `11063b32f7c70678084b7a6ce429012ff5c851cf`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Compared pinned `JsExtensions`, `ArchiveUtils`, `LibArchiveUtils` and JS helper documentation with Badcat `RhinoSafeSourceJavaExtensions`, `RhinoSourceFileHandle`, `SourceLibArchiveReader`, runtime/factory wiring and existing runtime tests. The production root is source-private beneath external cache; file operations are canonical-path and symlink confined.
- Confirmed partial parity for download/read/delete return shapes and selected file operations. The host returns a bounded `RhinoSourceFileHandle` instead of upstream `java.io.File`; archive extraction uses stricter size/count/path bounds and source-private temp ownership. These are deliberate security adaptations but not complete API parity.
- Found a concrete RAR/7z filename fallback delta: pinned LibArchive uses ICU charset detection for non-UTF-8 entry names; host `SourceLibArchiveReader` currently decodes fallback pathname bytes as UTF-8. Existing runtime tests cover file confinement/download/charset but no archive-specific fixture was found in the inspected test file.
- Detailed evidence, source blob IDs, compatibility risks and required differential fixtures are in architecture audit §24.438. Static audit only: no production/test/Gradle/workflow/schema/UI changes, tests, Layer-1/Layer-2, build, APK, live-source or device execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 2026-12-10 — Task 026 checkpoint: Rhino reflection, shrinker and archive-native closure (§24.439)

- Registered read-only sub-scope R3-S0-RHINO-REFLECTION-R8-NATIVE-CLOSURE-20261210 under Stage-0 Task 026, starting from branch HEAD 0b90aa323def4e032f3c9b348cd61b583353691f; pinned upstream remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Compared pinned upstream app/Rhino keep rules with Badcat consumer rules, host receiver annotations, app shrinker configuration and libarchive dependency ownership. Upstream preserves JsExtensions subclasses and reflective/runtime-visible APIs; Badcat's Rhino consumer rules are comment-only and runtime consumer rules are empty. Host dynamic Rhino receivers are not all covered by @Keep.
- Badcat currently does not enable app minification, so this is an unresolved Release/R8 compatibility risk, not a proven Debug failure. The app declares libarchive 1.1.6 and injects the host reader/extractor, but no resolved AAR/native ABI or final packaged .so inspection was performed.
- Exact blob IDs, scope, keep-rule mapping requirements and native/notice gaps are recorded in architecture audit §24.439. Static audit only; no code/test/Gradle/dependency/workflow/schema/UI changes or validation execution.
- **Gate unchanged:** Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.


### 2026-12-12 — Task 026 checkpoint: Rhino/WebView/Gson reflection caller map (§24.440)

- Added a caller-qualified static map for the live Rhino `java/source/cache/cookie` receivers, returned HTTP/URL/AnalyzeRule/element wrappers, four Android WebView JavaScript interfaces, Gson-visible pinned models and the pinned upstream keep-rule families.
- Confirmed `RhinoSafeSourceJavaExtensions` is bound directly to the source Rhino scope but is not a pinned `JsExtensions` implementation; the upstream `extends JsExtensions` keep rule therefore does not cover it. The source/cache/cookie receivers and several returned wrapper types also lack class-level `@Keep` in the inspected declarations. `RhinoSourceFileHandle` and `QueryTTF` do have class-level `@Keep`.
- Traced the four `SourceBrowser*JavascriptInterface` objects to the production `SourceBrowserDialogHost.addJavascriptInterface` calls. Their exported methods carry `@JavascriptInterface`; merged R8 behavior remains unverified.
- Pinned entity/Gson sources are compiled through `:legado-runtime`, whose consumer rules are empty; the current app has no tracked app-level ProGuard file and does not enable minification. These are prospective Release/R8 risks, not proven current Debug failures.
- Static source/tree/Gradle inspection only. No source/test/Gradle/consumer-rule/workflow/dependency/schema/UI changes, tests, dependency resolution, CI, build, APK, live-source or device execution.
- Gate unchanged: Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED. See architecture audit §24.440 for exact blobs, callers, line ranges and limits.


### 2026-12-12 — 用户明确要求：Legado 运行时不保留本地语义差异（§24.441）

- 固定上游 SHA 330e606c4d57e08adc056ff8ab7a4132c784da9a 是所有书源运行行为的唯一标准；不再把本地更严格、更简单、更窄或更易编译的实现当作可接受的 intentional compatibility delta。
- 逐项对齐上游 API/overload、Java 可见类型、返回对象、默认值/null、顺序/状态/异常、HTTP/redirect/TLS/Cookie、文件/压缩/字符集、缓存/变量、回调、协程/线程、取消和资源释放。
- Android 平台适配只能放在 typed Host Port 后面，且对书源脚本可观察行为必须与上游等价。确实受平台/安全约束不能等价时，必须列为硬阻断并取得明确决策，不得静默替换后宣称兼容。
- 已登记的已知差异包括 RhinoSourceFileHandle 对 java.io.File 的 ABI 收窄、文件根/临时目录所有权、压缩包限制与分派、RAR/7z 文件名字符集、HTTP/AnalyzeUrl 调用链及 host DTO/receiver 类型差异；清单尚不完整，须继续全量盘点。
- 本项为 Task 026 下的文档/静态审计子任务；未修改生产/测试代码，未执行测试、Layer-1 CI、Layer-2、构建、APK、设备或真实书源验证。Stage-0 NOT ACCEPTED；Stage-1 NO-GO；Task 027 BLOCKED；完整上游兼容尚未成立。
- 下一步仍是完成 resolved AAR/JAR/native/resource/license closure、typed file/archive Host Port 与 single-owner/transaction matrix，再作 Stage-0 GO/NO-GO；不得提前进行 Stage-1 实现。


### 2026-12-12 — Stage-0 文件/压缩包/HTTP 上游差异证据（§24.443）

- 已直接对照固定上游 JsExtensions、ArchiveUtils、LibArchiveUtils 与当前 Badcat RhinoSafeSourceJavaExtensions、RhinoSourceFileHandle、SourceLibArchiveReader、RhinoSourceScriptRuntime 和 HTTP gateway。
- 确认差异：上游 getFile 返回 java.io.File，Badcat 返回有限方法集的 RhinoSourceFileHandle；上游共享 externalCache/ArchiveTemp，Badcat 使用 sourceId 私有目录和虚拟文件存储；上游按后缀验证并通过 ArchiveUtils 解压，Badcat ZIP 优先再回退 libarchive，且增加压缩/解压大小、条目数、路径长度限制；RAR/7z 文件名回退字符集上游使用 ICU CharsetDetector，Badcat 使用 UTF-8；压缩包读取请求上游使用 AnalyzeUrl，Badcat 走本地 HTTP gateway。
- 已区分一个容易误判的点：Badcat 普通文件内容的 detectTextCharset 已调用上游 CharsetDetector；当前已证实的字符集差异仅为 RAR/7z archive entry pathname fallback。
- 上述均按新要求登记为待消除的源可观察差异或未证明等价的阻断项，不再作为可接受的 intentional compatibility delta。另有 Commons Text 依赖缺口及实际 AAR/JAR/native/license/R8 包装闭环未动态核验。
- 仅静态源码/调用/Gradle 声明审查；没有生产或测试代码修改，没有 Gradle 依赖解析、测试、CI、构建、APK、设备或真实书源运行。
- 下一步：补齐全部文件/压缩包 API overload 和调用方矩阵、精查上游路径/后缀/覆盖/清理语义，并把 AnalyzeUrl 请求参数和 HTTP gateway 逐项映射；依赖/native/license 动态闭环须另行登记授权。
- Task 026 IN PROGRESS；Stage-0 NOT ACCEPTED；Stage-1 NO-GO；Task 027 BLOCKED；完整上游兼容未成立。


### 2026-12-12 — Task 026 checkpoint: file/archive JS helper overload and test-coverage matrix (read-only)

- Branch / starting HEAD: `integration/legado-upstream-runtime` / `b62fc317083a09da43dd5a7d9f9c174b997f5de5`. Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream source blobs re-read: `JsExtensions.kt` `f6808edd2a0d312e8bd13649935dea444cb82581`; `ArchiveUtils.kt` `51672517425ae5606ec84b739aee7e2847553290`; `LibArchiveUtils.kt` `03c38c3e3886ed2be6bcde90c2221f86c10f4c40`; `ArchivePathUtils.kt` `42e0c94144c98c1d1ed459ceb08f40001bd58ba7`.
- Host source blobs: `RhinoSafeSourceJavaExtensions.kt` `09e23b5ac3a7d4504886a0eef023970d669a322d`; `RhinoSourceFileHandle.kt` `de9b29c1170eda6453ee6527d68f166f91f1015d`; `SourceLibArchiveReader.kt` `5fd007b2c1d9a353839dedda864f3671b6c0aaf1`; `BadcatSourceHttpGatewayFactory.kt` `82dfc5fb781b6f4ebb3d7a43222ecec705004e04`.
- Reconciled the complete pinned JS file/archive surface: `getFile`, `readFile`, both `readTxtFile` overloads, `deleteFile`, `unzipFile`/`un7zFile`/`unrarFile`/`unArchiveFile`, `getTxtInFolder`, six ZIP/RAR/7z string overloads, three byte-array entry methods, both `downloadFile` overloads, `cacheFile` overloads and `importScript`.
- Confirmed source-visible deltas: upstream `getFile` returns `java.io.File`; host returns `RhinoSourceFileHandle`. Upstream files share `appCtx.externalCache`; host roots files per source and mirrors selected content in a virtual store. The wrapper exposes only a subset of File behavior. Host `getTxtInFolder` filters to confined regular files and skips escaping symlinks; upstream iterates the directory's direct children, charset-decodes each and deletes the folder. Host archive extraction imposes compressed/expanded/entry/path limits, uses ZIP-first then libarchive fallback and materializes entries in memory; upstream validates the `.zip/.rar/.7z` suffix, uses LibArchiveUtils streaming extraction, and returns files below shared `ArchiveTemp/<md5-16>`. Upstream canonical archive-path validation is present in `ArchivePathUtils`; however, upstream permits a normalized internal `nested/../file` path while the host rejects dot segments before canonical resolution. Host RAR/7z pathname fallback decodes UTF-8 instead of upstream ICU detection.
- Archive entry URL requests differ: upstream constructs pinned `AnalyzeUrl(url, source=getSource(), coroutineContext=context)`; host calls its injected HTTP gateway, checks 2xx, and applies local size limits. Full AnalyzeUrl request-state/response/error/cancellation equivalence remains unproven. Host `cacheFile` uses a source-scoped prefixed key; upstream uses shared CacheManager with the MD5 URL key. The legacy `downloadFile(content,url)` overload also has host-side extension/size guards absent from the inspected upstream path.
- Test evidence inventory only (not execution): `RhinoSourceScriptRuntimeTest.kt` includes source file isolation, confined File facade, symlink, `getTxtInFolder`, download/read/delete and charset tests. No archive extraction or ZIP/RAR/7z entry differential fixture was found in that test file; the expected `SourceLibArchiveReaderTest.kt` path is absent. No Gradle tests were run.
- Security correction: upstream itself has canonical destination confinement for archive entries and path checks for getFile; do not describe the upstream implementation as having no path protection. Host's stricter source-private boundaries and quotas remain source-visible differences, not accepted parity. If exact upstream behavior cannot coexist with a required platform/security constraint, keep it a hard blocker for an explicit decision rather than silently removing safeguards.
- Disposition: static GitHub source/caller/test inventory only. No production/test/Gradle/workflow/schema/UI changes; no dependency resolution, tests, Layer-1 CI, Layer-2, build, APK, emulator/device, live-source or server execution. Task 026 remains IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.
- Next: finish the remaining AnalyzeUrl/HTTP option and response/cancellation mapping against the same typed source/runtime context, then reconcile the file/archive helper's full production call and cleanup lifecycle. Dependency resolution/native/license/R8 and dynamic parity remain separate registered gates.


### 2026-12-12 — Task 026 checkpoint: AnalyzeUrl HTTP/transport differential re-audit (read-only)

- Starting code snapshot remains the same as the previous checkpoint; documentation parent commit is `5c441772bb3c57bb89c883494cc6cb09be2a89ad`. Fixed upstream: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream identities: `AnalyzeUrl.kt` blob `d898c88dfd844d73f06d9396d0b46f39939f7e6c`; `HttpHelper.kt` blob `2b69aae0123972a5b62e89e6d0b5ea99313d67b4`; `OkHttpUtils.kt` blob `d918f0efbee7bd36394e1218ed608a5ffaa99fd6`.
- Host identities: `LegadoUrlResolver.kt` blob `a2106c2647bf92f0cb80f37acf1ed958f77c34e9`; `SourceRequestFactory.kt` blob `9e49630b7a008a749f0336eee8bcc9d7c904e7b7`; `SourceRuntime.kt` blob `49aa8ef230c44796466243877a8b0c5d74a4a847`; `SourceHttpGateway.kt` blob `688658236969810861f09ffdb67159d5fd61b66f`; `OkHttpSourceRequestClient.kt` blob `ef61720315f15e1a18ecca9eb4d1c81349f73f97`.
- **Confirmed timeout defaults have regressed from the historical parity note:** pinned HttpHelper defaults are connect 15s / write 15s / read 60s / call 60s. Current host OkHttpSourceRequestClient constructor defaults are connect 20s / read 60s / write 30s / call 60s. Per-request timeout still maps to read timeout plus derived call timeout, but base connect/write defaults are not equal.
- **Confirmed TLS/redirect security delta:** pinned HttpHelper configures the unsafe SSL socket factory and hostname verifier and follows HTTP and SSL redirects. Current host uses platform-default certificate validation and an explicit SafeRedirectInterceptor that rejects HTTPS-to-HTTP downgrade. These are observable source-runtime differences and security-sensitive hard blockers under §24.441; do not weaken certificate/redirect safeguards or claim parity without an explicit product/security decision.
- **Confirmed retry delta:** pinned `newCallResponse(retry)` retries any non-success response except 3xx until the configured retry count is exhausted. Host retries only GET/HEAD for selected statuses (408/425/429/500/502/503/504) and selected I/O exceptions; it does not reproduce upstream retry behavior for other non-2xx statuses or non-idempotent methods.
- **Confirmed header delta:** upstream AnalyzeUrl keeps a case-sensitive `LinkedHashMap` and `OkHttpUtils.addHeaders` calls `Request.Builder.addHeader`. Host SourceRequestFactory merges same-name headers case-insensitively, and OkHttpSourceRequestClient uses `builder.header`, replacing prior values rather than appending. This changes duplicate/case-variant header visibility and request wire behavior.
- **Confirmed response charset delta:** upstream URL-option charset is used for query/form parameter encoding; upstream ResponseBody.text removes UTF-8 BOM, honors HTTP Content-Type charset, then uses HTML charset detection. Host passes `resolved.charset` through `SourceHttpRequest.responseCharset` and gives it first priority in `readResponse`, then uses Content-Type, then UTF-8. The inspected host path therefore applies the URL-option charset to response text and does not reproduce the BOM/HTML-meta fallback order.
- **Confirmed URL option gaps:** pinned AnalyzeUrl with non-null `type` returns the byte response as lowercase hex; current LegadoUrlResolver explicitly rejects nonblank `type`. Pinned AnalyzeUrl stores `serverID`; current resolver also rejects non-null `serverID`. These remain unsupported source-visible contracts, not equivalent fallbacks.
- **Rate-limit parity remains unproven:** pinned AnalyzeUrl invokes ConcurrentRateLimiter for getResponseAwait/getStrResponseAwait (except the explicit skipRateLimit path in getStrResponseAwait). The inspected host SourceHttpGateway and OkHttpSourceRequestClient dispatch path has no equivalent AnalyzeUrl-level limiter call; the separate Java helper rateLimit callback does not prove coverage for ordinary gateway requests.
- **Positive parity retained:** both upstream Call.await and host awaitResponse tie coroutine cancellation to OkHttp Call.cancel; host closes a response received after the continuation is no longer active. This is a narrow cancellation match, not proof of full AnalyzeUrl lifecycle parity.
- Disposition: static source inspection only. No code/test/Gradle/workflow changes; no dependency resolution, tests, Layer-1 CI, Layer-2, build, APK, emulator/device, live-source or server execution. Historical notes claiming these exact dimensions are aligned must be rechecked against the current blobs before reuse. Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: reconcile the complete caller/state path for source headers, cookies, ConcurrentRateLimiter, proxy/DNS, response metadata and WebView/bodyJs/type/serverID; keep TLS/redirect semantic decisions as explicit blockers. Only after Stage-0 closure and a separate Stage-1 registration may implementation begin.


### 2026-12-12 — Task 026 checkpoint: AnalyzeUrl proxy / rate-limit / cookie / login-header caller closure (§24.444)

- Static source/caller evidence is recorded in architecture audit §24.444, against pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a` and the current integration branch.
- Confirmed gaps: source `proxy` is extracted and used by upstream `getProxyClient`, but the host request contract has no proxy field and currently merges source headers into ordinary HTTP headers; `BookSource.concurrentRate` exists in the host projection but no limiter is wired into the gateway/client; login-header same-site decision and precedence differ around URL-option JS/header application; cookie storage uses a shared effective-domain bucket but host-only Cookie reconstruction changes sibling-subdomain matching and imposes additional caps.
- DNS override is present in the host request model/client for the target host, but combined proxy/DNS behavior is not closed. These findings extend §24.443; no compatibility claim is made.
- Documentation-only Stage-0 continuation. No production/test/Gradle/workflow/dependency/resource/schema/UI changes; no tests, dependency resolution, Layer-1 CI, Layer-2, build, APK, emulator/device, live-source or server execution.
- Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- Next: finish URL-option/request state and returned-object mapping (`origin`, `type`, `serverID`, WebView/bodyJs, proxy/DNS), then reconcile the typed Host Port and single-owner/transaction matrix. Native/resource/license/R8 dynamic closure remains separately gated.



### 2026-12-12 — Task 026 checkpoint: AnalyzeUrl URL-option metadata and nested Ajax dispatch (§24.445)

- Starting branch HEAD: integration/legado-upstream-runtime / 1bb9decb88fe6861d3e11072ac83beb4433c3ef2; fixed Legado SHA unchanged.
- Pinned UrlOption.origin is consumed by AddToBookshelfDialog and BookshelfViewModel to select a BookSource for a book URL; host parses but drops it before the request/selection boundary. Pinned type selects byte retrieval and lowercase-hex string output; host explicitly rejects it. Pinned serverID is consumed by WebDav.fromPath to obtain WebDAV authorization; host explicitly rejects it. These are distinct metadata/response contracts, not HTTP headers.
- Ordinary SourceHttpGateway carries webView/webJs through a typed host executor and applies bodyJs after non-WebView HTTP, broadly matching the pinned execution branch. Nested java.ajax callbacks in BadcatSourceHttpGatewayFactory and BadcatReadingEngineFactory bypass that gateway and call resolver → request factory → transport directly; js/bodyJs can therefore be silently skipped. See audit §24.445 for exact pinned and host blob identities/callers.
- Documentation-only static audit. No production/test/Gradle/workflow/dependency/resource/schema/database/UI/data changes; no tests, dependency resolution, Layer-1 CI, Layer-2, build, APK, emulator/device, live-source or server execution.
- Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.
- Next: finish the AnalyzeUrl caller/returned-object and raw response/byte/InputStream/upload ownership graph, then reconcile typed Host Ports, single-owner/transaction, and dependency/native/resource/license/reflection/R8 closure before Stage-0 GO/NO-GO.



### 2026-12-12 — Task 026 checkpoint: AnalyzeUrl raw Response / byte / stream / multipart ownership (§24.446)

- Revalidated the returned-object and resource lifecycle against the current host source blobs and pinned upstream callers. Upstream reachable families include StrResponse/raw OkHttp Response, ByteArray, live InputStream, multipart upload returning StrResponse, and GlideUrl request metadata.
- Caller paths confirmed: HttpReadAloudService evaluates login-check JS against the real OkHttp Response and returns its live audio stream; AudioCacheManager owns/closes a raw Response while copying its body stream; BookHelp fetches image bytes; LocalBook remote import and JsExtensions.downloadFile consume InputStream under use/close; DirectLinkUpload uses multipart file parts and parses StrResponse; OkHttpStreamFetcher consumes GlideUrl headers.
- Current host transport buffers the entire response into SourceHttpResponse (String plus optional bytes), closes the live OkHttp Response before returning, and defaults to an 8 MiB response cap. RhinoSourceHttpResponse exposes metadata/string and a metadata-only raw wrapper; the bridge has no matching getResponse/getByteArray/getInputStream/upload/getGlideUrl contract. Request bodies are String-only, not multipart file parts. Buffered downloadFile/archive helpers do not prove live stream or raw Response parity.
- Current test-source inventory includes buffered HTTP/body-presence, Java response-facade and downloadFile byte-preservation cases, but no raw OkHttp Response, live InputStream lifecycle, multipart upload or GlideUrl differential test. Tests were not executed.
- Exact current and pinned blob identities, source line behavior and ownership implications are recorded in architecture audit §24.446. This is a current-HEAD static revalidation of the older Task 010 graph, not a claim that the earlier audit or any runtime gap has been fixed.
- Documentation-only Stage-0 continuation. No production/test/fixture/Gradle/dependency/workflow/manifest/resource/schema/database/UI/data changes; no tests, dependency resolution, Layer-1 CI, Layer-2, build, APK, emulator/device, network/live-source or server execution.
- Task 026 IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; complete pinned Legado compatibility NOT ESTABLISHED.
- Next: close the remaining caller/return-object edges and reconcile all AnalyzeUrl response, byte, stream, upload and image paths into the typed Host Port and single-owner/transaction matrices; then finish dependency/native/resource/license/reflection/R8 closure before Stage-0 GO/NO-GO.


### 2026-12-22 — Task 026 checkpoint: residual AnalyzeUrl helper/caller boundary (§24.447)

- Current branch starting HEAD: `3a471e42c58ba57e2c3ba2f86a567187ae6de2a6`; fixed upstream SHA unchanged.
- Added read-only source/caller classification in `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` §24.447. It closes the remaining public helper edges `getMediaItem`, `getUserAgent`, `isPost`, `getSource/getTag`, `getGlideUrl` and `UrlUtil.getFileName(AnalyzeUrl)` without duplicating §§24.445–24.446 or Task 010.
- Confirmed boundary: audio MediaItem, RSS User-Agent, browser POST detection, online-file filename discovery and Glide image loading are App product/host adapters; they are not interchangeable with the novel text Search → Detail → TOC → Content transport. Their public upstream API declarations remain in the compatibility inventory; current product-scope exclusion is not an implementation claim.
- Reconfirmed receiver identity gap: host `getTag()` returns the source tag, but host `getSource()` returns a descriptor Map rather than the pinned live `BaseSource`; Task 010 already records the receiver/lifecycle consequences.
- Documentation-only update. No production/test/fixture/Gradle/dependency/workflow/manifest/resource/schema/database/UI/data changes; no tests, Layer-1 CI, Layer-2, build, APK, device, live-source or server execution. Commit uses `[skip ci]`; no workflow was triggered.
- Task 026 remains **IN PROGRESS**; Stage-0 **NOT ACCEPTED**; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full pinned Legado compatibility **NOT ESTABLISHED**.
- Next dependency-ordered action: consolidate AnalyzeUrl/JsExtensions/AnalyzeRule receiver and returned-object contracts with typed Host Ports and the single-owner/transaction matrix, then finish the remaining dependency/native/resource/license/reflection/R8 closure before Stage-0 GO/NO-GO.


### 2026-12-22 — Task 026 checkpoint: current-HEAD source-state and transaction-policy reconciliation (§24.448)

- Revalidated 026FG/026FH/026FI/026FJ/026FK ownership evidence against current production blobs, not only the November snapshots.
- Current source has process-wide catalog serialization and in-memory pending cleanup IDs, cross-instance cache/runtime invalidation, and owner-tagged chapter-cache source purge. These close parts of the earlier lifecycle map, but the pending retry set is not durable and only retries on a later catalog mutation.
- Found current behavior conflicts with the accepted 026FH policy: setEnabled invalidates all runtime state; any changed raw source JSON invalidates without separating display-only from execution-affecting fields; runtime cleanup clears effective-domain shared cookies; Login UI v2 state_/login_/form_ preferences are not cleared by SourceLoginSessionStore.clearSource.
- Full raw-descriptor SHA revisions protect chapter-cache reads/writes; ownerless legacy files are rejected under revision-aware reads but are retained on disk. User-owned favorites/history/bookmarks/progress remain outside runtime cleanup.
- No single authoritative catalog + generation fence + durable cleanup-intent transaction or complete old-generation HTTP/WebView job cancellation/fence is established by current RuntimeHostPort and store owners.
- The previous exact-SHA validation source/test commit a5ac2a2... differs from current source/test blobs; its CI result is not current-HEAD validation. This pass did not query Actions or run tests.
- See §24.448 for exact current blob identities and line-backed ownership findings. Documentation-only update; no product/test/build/dependency/workflow/data change and no CI trigger.
- Task 026 remains **IN PROGRESS**; Stage-0 **NOT ACCEPTED**; Stage-1 **NO-GO**; Task 027 **BLOCKED**; full pinned Legado compatibility **NOT ESTABLISHED**.
- Next dependency-ordered action: reconcile current AnalyzeUrl/JsExtensions/AnalyzeRule receiver and returned-object contracts with typed Host Ports and this current owner map. Any change to disable/replacement/cookie/login cleanup requires its own bounded implementation task and explicit acceptance tests; do not make a storage/schema choice in this audit.
