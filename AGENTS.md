# Project working instructions

> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前开发阶段编号，也不是当前数字任务记录号**。不得因看到这些词就切换到 Stage-0、恢复旧门禁、暂停当前记录，或要求先取得旧架构 GO/NO-GO。当前开发顺序只按 `AGENTS.md` 的六阶段；第三类任务只按 `03-LEGADO-RUNTIME-INDEX.md` 的数字记录顺序推进。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

These instructions are persistent requirements for all future work on this repository. Read this file before making changes.

## Fast-start / bounded reading (mandatory)
- At the start of every task, read this file and `docs/LEGADO-CORE-QUICK-START.md`.
- Read `docs/project-completion-checklist.md` only at its quick status summary and latest dated update; do not load the full historical document by default.
- Read `docs/task-registers/README.md` for the five-category classification and dual-number rules, then the relevant category register; read `03-LEGADO-RUNTIME-INDEX.md` for the third-category implementation scope and `03-LEGADO-CI-SUMMARY.md` for its concise purpose/current status. Do not open old per-CI ledgers; they have been removed from the working tree. Use Git history or native Actions records only when a specific historical fact is necessary.
- For Legado nested AJAX/PoC-3 work, consult only the relevant sections (§21.4–§24) of `docs/audits/legado-runtime-poc3-service-contract-map.md` before touching related code.
- For Phase 2 compatibility audits, read `docs/audits/legado-core-exclusions.md` and reopen an excluded area only when its recorded reopen condition is met; keep new exclusions in that index rather than duplicating audits.
- Record each Phase 2 area excluded after upstream comparison in that index with the pinned scope, current implementation, evidence/tests, validation status, and reopen condition; do not repeat an exclusion audit without a recorded reopen trigger.
- The quick-start document is the compact current-state source; after a task, update it and the full checklist's dated log. Keep only concise third-category scope/purpose/status in `03-LEGADO-CI-SUMMARY.md`; do not recreate verbose per-CI ledgers or duplicate run logs.

## Five-category task classification and dual-number registration (authoritative)

The project task archive has five fixed primary categories. Read `docs/task-registers/README.md` and the matching category register before classifying or extending task history:

1. **Category 1 — Badcat UI:** original UI reconstruction, navigation, shelf, profile and UI interactions.
2. **Category 2 — Reader:** reader interface and reading experience, pagination, typography, chapter display, images, page turns, reading settings and reading-state interactions.
3. **Category 3 — Legado Runtime:** Legado models/serialization, rule parsing, AnalyzeRule/AnalyzeUrl, Rhino, HTTP/Cookie, search/detail/TOC/content execution, cache and persistence.
4. **Category 4 — AdBlock / AdMark:** original ad purification/blocking, ad marking, injection, service and management behavior.
5. **Category 5 — PPRule:** comic PPRule models, parsing, execution and management.

Every task record keeps its immutable **global original number** and receives a separate **category-local number**. Category-local numbering starts at 1 independently for each category and follows the global number's ascending order. A task belongs to exactly one primary category; cross-category relationships are annotations, not duplicate counts. Never infer category from a phase label, filename, number range or recent commit. Never renumber, fill blank global numbers, invent missing source text, or allocate a category-local number to a range summary that is not a confirmed independent task. Preserve evidence gaps explicitly.

The current register snapshot is maintained in `docs/task-registers/README.md`; do not duplicate a stale count here. The presently recorded scan covers global 601–1901, with 619 identifiable independent records plus 7 range summaries; category 2 has 358 records and category 3 has 261. The available evidence currently has no confirmable independent records for categories 1, 4 and 5. This is not proof that no such historical work ever existed: source-text and source-review gaps remain, including the explicitly recorded 1140–1299 reconciliation range. Do not describe the 1901 scan ceiling as proof that every historical record has been fully source-verified.

## User requirements
- Native pagination renderer implementation: a measured-page Canvas host must consume the immutable chapter/page model directly; it must be connected through a request-fenced live Activity pipeline before replacing the existing WebView. Keep WebView fallback until the native chapter is complete and all UI/progress/bookmark/read-aloud/image/link behaviors are wired.
- Work directly from the repository and source URLs the user provides. Inspect source data and code yourself; do not ask the user to download or upload files that can be fetched from the supplied URL.
- **代码操作统一授权（用户明确授权，持久规则）：** 用户已统一授权本仓库全部代码相关操作，包括读取/检索源码与上游、差异分析、创建/修改/删除/重构代码及回归测试、同步必要的项目文档，以及按单主线规则在 `main` 上提交和推送；后续不得对这些代码操作逐项重复索取授权。该授权不自动扩大到验证/构建/打包 APK、启动或取消 CI、修改工作流、服务器访问、原始 APK/原始数据操作或第二层八大类完整验收；这些仍按各自既有边界执行。任何验证结果若要写入本总必读清单，必须先取得用户对该次清单写入的明确授权；未获授权时可在任务回复和允许更新的任务状态文档中如实记录，但不得改写本文件的验证记录。用户可随时收窄或撤销授权，以最新明确指令为准。
- Prioritize fixing reported defects with code changes and regression tests. Do not stop at explanations or merely list likely causes.
- **发现缺口/阻塞必须追到闭环（用户明确要求，强制执行）：** 后续工作中一旦发现缺口、失败或阻塞，必须继续追踪到实际源码、调用链、数据/状态流和对应上游契约；能在当前授权范围内修复的，直接完成最小完整修复并补回归测试、同步必要文档，再做针对性复查。不得把“发现问题”“列出待办”“说明原因”当作阶段成果或提前汇报；不得把可修问题留给用户催促或下一轮。若确有客观阻塞、缺少必要权限/外部条件或超出授权边界，先穷尽当前可执行的排查与替代路径，明确具体阻塞证据、已完成的闭环工作和唯一所需条件；不得越权执行 CI、构建/APK、工作流或服务器操作。只有完成当前可修范围并复核后，才汇报结果与仍无法消除的客观阻塞。
- The six-phase order remains the default development sequence, but when the user explicitly authorizes cross-stage repair, do not defer a confirmed compatibility defect solely because its implementation belongs to a later phase. Fix the smallest complete cross-stage dependency using the pinned upstream contract and regression tests; document the phase boundary crossed and keep phase-completion claims separate. Existing CI/workflow/APK authorization limits remain unchanged.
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
- Prepare production code, regression sources, third-category index entry, quick-start state, completion checklist, CI summary and any affected audit together. Land them in one atomic fast-forward commit on `main` (use a Git tree/commit update, not sequential per-file Contents commits), with `[skip ci]`.
- Move `refs/heads/main` only with the previously observed expected SHA. Afterward, re-fetch `main` and every changed required-reading file; verify the new HEAD, latest record number, pinned upstream SHA and branch declarations all agree before continuing. If the lease fails or any pointer differs, stop and re-read; never force-reset or silently reconcile.
- This branch guard does not authorize CI, workflow edits, APK builds, server access, or changes to the original APK/data.

## Unified Legado runtime six-phase order (authoritative; development + focused checks are integrated)

The third-category Legado runtime uses one six-phase sequence. The former six core-development items and six Rhino/request/error special checks are merged into the phases below; the special checks are acceptance requirements within the relevant phase, not a second competing six-item roadmap. Keep the five-category classification/numbering independent from this development sequence.

1. **Official upstream models and lossless serialization.** Reproduce the pinned upstream models, defaults, nullable and unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data. Add model-contract and round-trip fixtures.
2. **Full AnalyzeRule / AnalyzeUrl execution.** Implement pinned upstream rule dispatch and semantics, selector engines (CSS/XPath/JSONPath/regex), collection-versus-scalar behavior, variables, URL construction/options, scripts, replacement and request-option rules. Validate actual parser/execution paths rather than placeholder helpers.
3. **Rhino extension APIs, BaseSource and JS lifecycle.** Complete Java Helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested Context/Scope execution, source invocation freshness/isolation, lifecycle, cancellation and bounded execution. The former focused checks for the Rhino nested-execution entry, application-level Mutex/deadlock prevention and Java Helper ABI belong here.
4. **Unified search, detail, TOC and chapter-content execution chain.** Carry one source/runtime/request context through search → detail → TOC → content, including pagination and stage-specific errors. Integrate nested `java.ajax`, typed error propagation, unified request policy and cancellation-reason precedence here; verify caller/callee behavior and real transport boundaries.
5. **Batch chapter content, cache tokens and persistence.** Implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage. Include the required Room entities/database/DAO/repository, Book/Chapter/Search persistence, safe migrations, transaction boundaries and idempotent recovery where they are still missing from current main.
6. **Badcat application integration and complete acceptance.** Only after phases 1–5 are closed, connect the completed engine to the existing Badcat application/UI without replacing its visual identity or masking incomplete engine behavior. Keep product-reader feature work classified in category 2; integrate only the engine contracts needed by the reader here.

**Phase completion rule:** each phase requires pinned-upstream comparison, real production call-chain implementation, focused fixtures/regression tests, dependency/lifecycle review and an evidence-based status. Source presence, helper classes, documentation or compilation alone do not establish completion. Fix confirmed cross-phase defects at the smallest complete boundary without silently reordering the roadmap.

**How the former six focused checks are absorbed:** Rhino nested execution, application Mutex and Java Helper ABI → phase 3; nested `java.ajax`, Typed Error, unified request strategy and cancellation-reason priority → phase 4. They are not separate phases and must not be duplicated as another six-step gate.

**Validation after all six phases:** only after the complete third-category source migration and explicit authorization, perform the first layer: (a) current implemented-feature and contract tests; (b) pinned Rhino dependency verification and restricted Rhino host tests; (c) third-category app unit tests. The existing first-layer workflow also runs Room KSP/schema export and Android Room instrumentation; do not start it as a first-layer-only run unless those additional checks are explicitly authorized or a genuinely scoped path exists. Do not edit workflow triggers to bypass this boundary. After the first layer passes, the separate eight-category full acceptance is the next stage and still requires its own explicit authorization.

**Separate workstreams that must not be conflated:**
- The five task categories and their category-local registration numbers are classification/recording dimensions, not development phases.
- The independent native pagination migration recorded from global records 1637 onward in `03-LEGADO-RUNTIME-INDEX.md` is a separate workstream. Its “Phase 3 / third-stage” label is not core roadmap phase 3 (Rhino/BaseSource/JS lifecycle); preserve its own six closure groups and open status.
- Category 2 remains the product-reader feature category. Do not move category-2 reader tasks into category 3 merely because the engine supplies reader data.


## Independent third-category pagination Phase 3 naming (user-confirmed)

- The “Phase 3 / third-stage” label used by `03-LEGADO-RUNTIME-INDEX.md` records 1637 onward refers to the **independent Legado page-layout/pagination migration workstream** (TextChapterLayout, HTML/image/title/review columns, measured pages, reader publication and request fencing).
- It is not core roadmap Phase 3. Core roadmap Phase 3 remains Rhino extension APIs, BaseSource and JS lifecycle as listed in the six-phase order above. Keep the two tracks distinct in plans, records, tests and completion claims.
- When the user says “全程第三阶段” in the active pagination-migration conversation, continue the pagination workstream in `03-LEGADO-RUNTIME-INDEX.md`; do not switch to Rhino/BaseSource tasks. This naming clarification does not reorder the six core phases or waive CI/build/APK/workflow authorization.
- Pagination work remains open until all six closure groups recorded in the latest runtime-index entry are implemented, wired into the live reader, and validated; source-only helper presence is not completion.

## Compatibility workstreams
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
- Preserve the authoritative six-phase order. Continue finishing Phase 2 AnalyzeRule/AnalyzeUrl (including 0974 onward); carry Task 4.27.484 requirements in the same master plan and implement its cache-token/persistence work in Phase 5, then validate the combined search-to-content lifecycle before UI integration. This is sequencing within one workstream, not a switch to a second approach.
- One public rule-execution entry point and one lifecycle invalidation coordinator are the target architecture. Runtime-type adapters may preserve pinned upstream NativeObject/LinkedTreeMap shortcut semantics, but must not create competing rule pipelines or duplicate parser/cache/error-handling logic.
- Do not claim the two tasks are merged or accepted until the current `main` contains the reconciled implementation and the required focused tests and authorized validation have passed.
