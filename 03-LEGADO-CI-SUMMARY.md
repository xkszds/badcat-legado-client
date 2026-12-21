### 第三类专属编号 447｜第五项 — needSave=false 单章入口仍须校验章节归属

- 日期：2026-12-22；承接记录 446；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 445 已在公开单章入口校验 Book/BookSource 归属，但 BookChapter.bookUrl 的归属检查此前依赖 BookHelp.contentSaveToken()；调用方传 needSave=false 时不会获取 token，因此可能把其他书籍的章节交给当前书源执行正文规则。
- 修复：WebBook.getContentAwait() 无条件先校验 book.bookUrl 非空且 bookChapter.bookUrl == book.bookUrl，再校验 Book/BookSource 归属；两个门禁均先于 token 获取、needSave 分支和 JS/普通规则分派。needSave=false 的不保存语义保持不变。
- 回归源码：LegadoBookContentProcessorContractTest 新增 publicSingleChapterEntryRejectsForeignChapterEvenWhenPersistenceIsDisabled，锁定章节归属门禁先于 token 获取、保存开关和规则执行。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNCONDITIONAL SINGLE-CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 446｜第五项 — 正文缓存身份必须绑定目录章节序号

- 日期：2026-12-22；承接记录 445；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`ChapterContentCache` 只接收 sourceId/bookUrl/chapterUrl，文件缓存也只按 URL 生成 SHA-256 键；Legado 正文 read-through 同样仅按 URL 查找 BookChapter。目录章节的稳定身份还包含书内 index，目录更新、同 URL 多章节或 Room 冲突替换后，URL-only 键可能把其他 index 的缓存正文交给当前章节。原有 URL 歧义检查只观察当前 DAO 行数，无法表达请求本身的 index。
- 修复：将 chapterIndex 贯穿 ChapterContentCache get/put、SourceChapterContentService 与 FileChapterContentCache；新文件键包含 sourceId/bookUrl/chapterIndex/chapterUrl；Legado 批量正文只接受 DAO 中 index 与 URL 同时精确匹配的非卷章节。移除全局 URL 歧义拒绝，使不同 index 的普通缓存互不覆盖。旧 URL-only 文件仅在 DAO 能唯一证明 index/URL/书籍/书源归属时迁移，迁移成功后删除旧键；新写入成功后同样清理旧键，保留 JSON 缓存格式、TTL、AtomicFile 和容量上限。
- 回归源码：SourceChapterContentServiceTest 锁定 cache get/put 透传 chapterIndex；LegadoBatchContentReaderCacheContractTest 锁定相同 URL 不同 index 生成不同文件键、批量正文精确 index 匹配和安全 legacy 迁移。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CHAPTER-INDEX CACHE IDENTITY + EXACT LEGADO READ-THROUGH + SAFE LEGACY MIGRATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 445｜第五项 — 单章正文入口与最终保存边界校验书源归属

- 日期：2026-12-22；承接记录 444；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：批量正文入口 WebBook.getContentBatchAwait() 和 BatchContentContext.createWithTokens() 已要求 Book.origin == BookSource.bookSourceUrl，但公开单章 WebBook.getContentAwait() 在获取请求 token/执行书源规则前未做同等校验；带 BookSource 的 BookHelp.saveContent() 最终持久化重载也只校验章节所属 Book。错误书源组合可执行另一来源的正文规则，并尝试写入当前 Book 的缓存。
- 修复：单章 WebBook 入口在 token 获取和规则执行前拒绝空书源 ID 或 Book.origin 不匹配；BookHelp source-aware 保存重载在创建/使用 token、写正文及发布 SAVE_CONTENT 前再次执行同一身份校验。保留无 BookSource 的本地/内部缓存重载语义，不改变有效书源规则、缓存文件格式、token owner 或事件载荷。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，分别锁定 WebBook 单章入口与 BookHelp 最终保存边界均先于 token 获取执行 source identity guard；扩展 BookHelpInstrumentedTest，断言错源保存返回 false、不产生缓存正文、不发布 SAVE_CONTENT。同步修正有效 source-aware 测试夹具的 Book.origin，使原有测试继续验证其目标分支。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SINGLE-CHAPTER SOURCE OWNERSHIP GATE + FINAL PERSISTENCE SOURCE GATE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 444｜第五项 — 校正批量正文任务登记与 SAVE_CONTENT 消费边界

- 日期：2026-12-22；承接记录 443；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 清单审计：当前 main 的总完成清单、第三类索引、quick-start 与 CI 摘要均已记录 442/443，但第三类任务登记文件停留在 441；任务登记因此遗漏最新两项生产修复。CI 摘要还重复列出 438–440 状态，并保留“419 没有专门 DAO 失败测试”的过期描述，与记录 430 已添加的故障注入回归及当前测试源码冲突。
- 核对：已确认 BookHelpInstrumentedTest.committedBodyRemainsReadableWhenChapterMetadataUpdateThrows 已注入 chapterMetadataUpdater 异常，断言正文保存成功、token 仍有效且正文可读；不重复添加该测试。SAVE_CONTENT 在当前仓库只有测试注册者，没有生产订阅者；固定上游的 CacheActivity、ChapterListFragment、SearchContentActivity 消费者不在当前坏坏猫 UI 树中。阅读器批量正文通过 BookHelp 持久化和 FileChapterContentCache read-through 直接消费，不依赖 UI 事件刷新。
- 处理：将记录 442/443 补入第三类任务登记；清理 CI 摘要重复段落并把 record 420 历史状态标题校正为 Previous status；将记录 419 的测试状态改为“记录 430 已补专门故障注入回归，源码 NOT RUN”。明确当前无生产 SAVE_CONTENT 订阅者是缺少对应缓存状态 UI 的范围边界，不为第五项虚构无效观察者；未来如实现目录/缓存管理 UI，再由对应 UI 类接入。
- 验证边界：仅做 GitHub 源码/文档静态审计与文档同步；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TASK REGISTER + CI SUMMARY RECONCILED; NO NEW PRODUCTION CODE; REGRESSION SOURCES NOT RUN.

### 第三类专属编号 443｜第五项 — 批量缺章身份校验必须先于熔断与预留保留

- 日期：2026-12-22；承接记录 442；起始 main HEAD：882ab5472444f849fd549dbd5df42e8f589afa00；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：阅读器预取先用原始 `missing.size >= candidates.size` 判断书源不支持批量，随后才校验返回缺章是否属于本次候选。重复、外书或伪造缺章条目可能放大原始数量，误触发会话熔断；全部条目身份无效时，`batchCompleted=true` 又会阻止 finally 回收所有候选预留，导致合法后续请求被永久跳过。
- 修复：删除未经校验的原始数量熔断；先按本批 index、URL、bookUrl 过滤并按 index 去重，再仅以有效缺章数量判断全量缺章熔断。有效缺章为空时不熔断，主动释放全部候选预留，允许后续批次重试。有效全量缺章仍维持当前会话熔断；部分缺章继续走记录 442 的单章兜底及失败释放逻辑。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，断言原始 missing 数量不再决定熔断、有效缺章数量才决定熔断、空有效缺章释放候选预留。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VALIDATED-MISSING-IDENTITY BEFORE CIRCUIT BREAKER + INVALID-RESPONSE RESERVATION RELEASE + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 442｜第五项 — 部分批量缺章的单章兜底失败必须释放预留

- 日期：2026-12-22；承接记录 441；起始 main HEAD：9d065f1407f9852c6c82823910f0433f009cb2a8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器批量预取成功后，`batchCompleted` 会阻止外层统一回收候选预留；但部分缺章随后走 `engine.chapterContent()` 单章兜底，原实现忽略其 `EngineResult`。兜底返回 Failure 时，缺章 index 仍留在 `batchPrefetchScheduledChapterIndexes`，同一阅读会话后续滚动预取会永久跳过这些章节，无法重试瞬时失败。
- 修复：先按请求章节 index、URL、bookUrl 校验批量返回的缺章并按 index 去重；逐章执行普通兜底，仅 `EngineResult.Success` 才保留预留。Failure、异常或协程取消时，在 finally 中释放尚未成功兜底的 index；完整批量缺章的会话级 circuit breaker 保持不变。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定缺章身份校验/去重、成功兜底保留预留及未成功兜底释放预留。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PARTIAL-BATCH FALLBACK RESERVATION LIFECYCLE FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 441｜第五项 — 无可用批量规则时停止重复预取探测

- 日期：2026-12-22；承接记录 440；起始 main HEAD：d96dd0ab2ec1fce3df12ba87c1efe7b3ee4c4bfc；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：记录 440 将成功但全量缺章的响应视为当前书源没有可用批量结果，并保留本批次预留，避免同一批重复请求；但阅读器后续翻章会产生新的 index，仍会对每个新窗口再次调用同一无效批量入口，形成逐章重复探测。
- 修复：当批量调用成功但返回全部候选章节均未保存时，设置当前阅读会话级的 `batchPrefetchUnsupported`；后续不再调批量接口，仍保留正常单章前台加载。部分缺章和全部保存的成功结果不触发该禁用标记；批量请求失败仍按记录 440 释放预留，允许后续重试。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定全量缺章时设置会话禁用标记、后续预取入口受该标记阻止，以及 executor 拒绝路径存在预留回收。
- 验证边界：回归源码未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNSUPPORTED-BATCH SESSION CIRCUIT BREAKER + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 439｜第五项 — Legado 批量正文接入阅读器缓存读取链

- 日期：2026-12-22；承接记录 438；起始 main HEAD：948b4de81a4b57c2b35c0c5211d157a469b0aad1；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已确认断链：`WebBook/BookContent → BatchContentContext → BookHelp.saveContent` 将批量正文持久化到 Legado 书籍目录；坏坏猫阅读器通过 `SourceChapterContentService → ChapterContentCache → FileChapterContentCache` 读取另一套缓存。此前两者没有消费桥接。
- 修复：`BookHelp.contentLastModified(book, chapter)` 在当前缓存 fence 下读取正文文件的实际修改时间；`FileChapterContentCache.get` 同时检查 Legado 持久化 Book/BookChapter 身份，按 sourceId、bookUrl、chapterUrl 匹配并读取 BookHelp 正文。由于当前缓存接口只传 chapterUrl，而 Legado 目录允许多个章节共用 URL，重复 URL 时整个 URL 缓存读取 fail-closed（包括普通文件缓存），唯一匹配的非卷章节才允许接入批量正文（`singleOrNull`），避免把任一章节缓存误认成另一章。仅当 Legado 正文文件比阅读器文件缓存的提交时间更新时，才把它作为 rawContent 返回，让既有 `SourceChapterContentService.cachedResult()` 继续走原有 `BookContentProcessor`，保留当前规则处理与图片锚点重建路径。旧的 Legado 缓存不会覆盖较新的阅读器缓存；没有唯一 Legado 正文时保留原文件缓存与网络兜底。
- 阅读器生产调用：`SourceChapterActivity` 在目录就绪及成功翻章后异步预取后续最多 8 个非卷章节，调用 `engine.batchChapterContent`；只对部分成功后返回的缺章执行单章兜底。全量缺章视为无可用批量结果，不额外触发多章普通网络请求。已接通真实 reader → engine → Legado batch processor → BookHelp persistence → FileChapterContentCache read-through → ContentProcessor 展示链。
- 回归源码：新增 `LegadoBatchContentReaderCacheContractTest` 与 `SourceBookActivityBatchPrefetchContractTest`，覆盖缓存桥接、身份/歧义保护、时间比较、批量预取调用及部分缺章兜底。未运行。
- 边界：没有改变批量书源规则、token 生命周期、持久化写入所有权、阅读器 UI、单章请求行为、缓存格式或 TTL；未引入第二份 DAO/缓存目录。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH-TO-READER CACHE READ BRIDGE IMPLEMENTED; REGRESSION SOURCE ADDED; NOT RUN。


## Current third-category status — record 447

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 447 closes the remaining public single-chapter ownership bypass: chapter/book identity is checked even when needSave=false, before token acquisition or rule dispatch. Regression source added, NOT RUN.
- Record 446 binds reader cache reads/writes and Legado batch read-through to the stable chapter index as well as source/book/URL. URL-only legacy files are migrated only when the persisted catalog proves an exact unique chapter identity; regression sources added, NOT RUN.
- Record 445 closes Book/BookSource ownership checks at both the public single-chapter entry and final source-aware persistence overload; regression sources added, NOT RUN.
- Records 438–444 cover late Rhino fallback isolation, batch-to-reader cache bridging, production reader-triggered batch prefetch, rolling reservation recovery, unsupported-batch circuit breaking, missing-chapter validation and task-register/CI-summary reconciliation. Their regression sources remain NOT RUN.
- The production path is reader navigation → ReadingEngine.batchChapterContent → pinned WebBook/BookContent batch dispatch → BookHelp persistence → index-aware FileChapterContentCache lookup → SourceChapterContentService ContentProcessor. Partial batch misses still use the existing single-chapter path.
- SAVE_CONTENT producer publication is implemented, but current main has no production subscriber; the event is not treated as an additional UI dependency.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No Gradle/JUnit/Android instrumentation/compile/first-layer CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Previous status — record 436

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 436 adds a shared BookChapter.bookUrl == Book.bookUrl guard across BookHelp content reads, writes, token issuance, deletion and same-title markers. Foreign-book chapters with colliding indexes can no longer read/overwrite/delete the current book's cache; Android regression source added; NOT RUN.
- Record 435 isolates the Rhino-visible chapters list from internal batch membership; record 434 snapshots caller-owned chapter/token collections; records 431–433 close source/chapter identity and late-close saved-state boundaries.
- Records 410–430 cover production batch dispatch, request token lifecycle, cache persistence and invalidation boundaries.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No Gradle/JUnit/Android instrumentation/compile/first-layer CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Previous status — record 435

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 435 separates the Rhino-visible BatchContentContext.chapters list from the private internal batch membership snapshot. AnalyzeRule.evalJS binds the public list as the JS chapters value; scripts may call Java List mutators, but can no longer mutate internal URL lookup/missing-chapter membership. Regression source added; NOT RUN.
- Record 434 snapshots caller-provided chapter/token collections; records 431–433 close source/chapter identity and late-close saved-state boundaries.
- Records 410–430 cover production batch dispatch, request token lifecycle, cache persistence and invalidation boundaries.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No Gradle/JUnit/compile/first-layer CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Previous status — record 434

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 434 snapshots the input chapter list and save-token map when BatchContentContext is constructed. Caller mutation can no longer desynchronize chapter membership/URL lookup or erase leases before close; regression source added; NOT RUN.
- Record 433 independently proves that close rejects late markSaved on a valid in-batch chapter; record 432 binds saved state to Book/chapter identity; record 431 validates Book/BookSource identity before any non-empty batch request token is acquired.
- Record 430 covers metadata DAO failure after body commit; record 429 makes non-token cache filename operations atomic; records 424–428 close batch token ownership and public book/chapter/source identity guards.
- Records 419–423 close body commit, token identity/release and SAVE_CONTENT observer lifecycle boundaries; records 410–418 cover production batch dispatch and token lifecycle.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No Gradle/JUnit/compile/first-layer CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Previous status — record 432

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 432 binds BatchContentContext.markSaved/isSaved to the current Book and an index actually present in the batch; foreign-book collisions, out-of-batch indexes and post-close marks cannot corrupt savedIndexes. Regression source added; NOT RUN.
- Record 431 validates Book/BookSource identity before any non-empty batch request token is acquired; record 430 covers metadata DAO failure after body commit; record 429 makes non-token cache filename operations atomic.
- Records 424–428 close batch token ownership and public book/chapter/source identity guards; records 419–423 close body commit, token identity/release and SAVE_CONTENT observer lifecycle boundaries; records 410–418 cover production batch dispatch and token lifecycle.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Previous status — record 420

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 420 binds token issuance/release/currentness/write checks to the exact fence-issued token identity; reconstructed tokens cannot consume another request's lease. Regression source added; NOT RUN.
- Record 419 makes the AtomicFile body write/cache-fence commit authoritative; ancillary Room chapter metadata update failures are logged and no longer reverse a committed body save. Record 430 adds a dedicated chapterMetadataUpdater failure-injection regression; source exists but is NOT RUN.
- Records 410–418 cover production batch dispatch, empty-batch/empty-body behavior, SAVE_CONTENT observer isolation, request lease cleanup, stale-token fencing and JS source identity. Their regression sources remain NOT RUN.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 419

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 419 makes the AtomicFile body write/cache-fence commit authoritative; ancillary Room chapter metadata update failures are logged and no longer reverse a committed body save. Record 430 adds a dedicated chapterMetadataUpdater failure-injection regression; source exists but is NOT RUN.
- Record 418 normalizes empty-batch behavior before ordinary/JS dispatch; 417 restores empty-body save semantics; 416 isolates SAVE_CONTENT observer failures; 410–415 cover production batch dispatch, request leases, stale-token fencing and JS source identity.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 418

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 418 normalizes empty-batch behavior at the pinned WebBook dispatch boundary: return emptyList before ordinary/JS dispatch, so an empty batch does not require a batch rule or create runtime work. Contract regression source added; NOT RUN.
- Record 417 restores pinned empty-body save semantics; 416 isolates SAVE_CONTENT observer failures from committed persistence; 415 validates reconstructed JS source identity; 414 revokes released token authority and isolates stale reads; 413 closes duplicate-index acquisition/rollback; 412 closes lease release/pruning; 411 closes request-start registration and atomic cache mutation; 410 connects the batch engine to pinned ordinary/JS dispatch.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 417

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 417 restores pinned empty-body semantics: both BookHelp saveContent overloads reject an empty string before acquiring a request token, writing a filename mapping or publishing SAVE_CONTENT. Regression source added; NOT RUN.
- Record 416 isolates synchronous SAVE_CONTENT observer failures from committed persistence; 415 validates reconstructed JS source identity; 414 revokes released token authority and isolates stale reads; 413 closes duplicate-index acquisition/rollback; 412 closes lease release/pruning; 411 closes request-start registration and atomic cache mutation; 410 connects the batch engine to pinned ordinary/JS dispatch.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 416

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 416 separates committed body persistence from synchronous SAVE_CONTENT observer failures: a listener exception is logged but no longer turns an already-written cache result into a false batch miss. Regression source covers a throwing listener and confirms saved-index/cache state; NOT RUN.
- Record 415 validates the identity of the JS BookSource reconstructed from mainJs config; 414 revokes released token authority and isolates stale reads; 413 closes duplicate-index acquisition/rollback; 412 closes lease release/pruning; 411 closes request-start registration, atomic cache mutation and SAVE_CONTENT publication; 410 connects the batch engine entry to pinned ordinary/JS dispatch.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 415

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 415 validates the identity of the JS BookSource reconstructed from mainJs config after extraction and before WebBook dispatch; a config/source mismatch now fails closed as INVALID_SOURCE.
- Regression source locks the post-extraction identity check. Tests/compile/first-layer validation have NOT RUN.
- Record 414 revokes released token read/write authority and isolates stale reads; 413 closes duplicate-index acquisition/rollback; 412 closes lease release/pruning; 411 closes request-start registration, atomic cache mutation and SAVE_CONTENT publication; 410 connects the batch engine entry to pinned ordinary/JS dispatch and persisted models.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 414

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 414 makes token release revoke the lease's read/write authority: released tokens are rejected by the write gate and current-token check; token-backed cache reads verify the version and lease while holding the cache-fence exclusive lock.
- Regression sources cover post-release read/write rejection and stale-token isolation from content written by a newer lease. Tests/compile/first-layer validation have NOT RUN.
- Record 413 closes duplicate-index token acquisition and partial-construction rollback; 412 closes request release/pruning; 411 closes request-start registration, atomic cache mutation and SAVE_CONTENT publication; 410 connects the batch engine entry to pinned ordinary/JS dispatch and persisted models.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 413

- Active scope: third-category item 5, batch chapter content, request-scoped cache tokens and persistence.
- Record 413 replaces per-chapter token-map construction with one BatchContentContext.withRequestTokens factory shared by ordinary and JS batch paths. It deduplicates by the established chapter identity (BookChapter.index) and releases all acquired leases if token acquisition or context construction fails.
- Regression sources cover duplicate-index lease ownership, partial token-acquisition rollback, and two overlapping leases for one cache key. Tests/compile/first-layer validation have NOT RUN.
- Record 412 closes single/ordinary-batch/JS-batch token release and pruning; 411 closes request-start registration, atomic cache mutation and SAVE_CONTENT publication; 410 connects the batch engine entry to pinned ordinary/JS dispatch and persisted models.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 412

- Active scope: third-category item 5, batch chapter content, request-start cache tokens and persistence.
- Record 412 adds idempotent request-token leases and releases: single-chapter WebBook calls in finally; ordinary/JS batch calls via BatchContentContext.close; auto-owned BookHelp save tokens release internally. Unpersisted fence entries are pruned after the last lease, while persisted filename mappings remain.
- Cache clearing drops invalidated filename mappings; chapter deletion clears its deleted filename mapping; folder migration preserves valid mappings. Regression sources added/updated. Tests/compile/first-layer validation have NOT RUN.
- Record 411 closes request-start registration, atomic cache mutation and SAVE_CONTENT publication; record 410 connects the batch engine entry to pinned ordinary/JS dispatch and persisted models.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 411

- Active scope: third-category item 5, batch chapter content, request-start cache tokens and persistence.
- Record 410 connected the backward-compatible engine batch entry to the pinned ordinary/JS batch dispatch and the persisted Book/BookChapter processor.
- Record 411 closes the request-start token gap: tokens register before first write; cache reads do not create phantom registrations; cache clear/folder migration are fenced atomically with filesystem mutation; source-aware accepted saves publish the pinned SAVE_CONTENT event.
- Regression sources cover pre-write per-book/global invalidation, exclusive registration ordering, read-only misses and SAVE_CONTENT publication. Tests/compile/first-layer validation have NOT RUN.
- Fourth-item records 400–409 remain source-complete as recorded but their regression/validation evidence is still NOT RUN. Do not revert to item 4 solely because validation is unverified.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 408

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 408 moves the missing-catalog recovery status update and navigation to the Android main thread, retaining lifecycle-generation checks.
- Record 407 preserves the recovery target until catalog commit; 406 rehydrates missing Book/BookChapter records through detail→TOC persistence; 405 fixes TOC result/error propagation; 404 excludes volume headings; 403 guards removed saved chapters; 402 restores queued start; 401 permits persisted content before TOC refresh; 400 restores persisted catalog navigation. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–399 cover multi-URL pagination/cache fallback, concurrency configuration, TOC ordering, persisted reverseToc, and incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 407

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 407 keeps the requested recovery chapter URL in the Intent until the newly persisted catalog consumes it, so Activity recreation during catalog loading does not lose the target.
- Record 406 rehydrates missing Book/BookChapter records through the detail→TOC persistence flow; 405 fixes TOC result/error propagation; 404 excludes volume headings from reading navigation; 403 guards removed saved chapters; 402 restores queued start; 401 permits persisted content before TOC refresh; 400 restores persisted catalog navigation when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 406

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 406 routes a reader with a missing same-source Book/BookChapter record back through the existing detail→TOC→atomic persistence path, then auto-opens the requested chapter (or the first current chapter if it was removed).
- Record 405 fixes TOC result/error propagation; 404 excludes volume headings from reading navigation; 403 guards removed saved chapters; 402 restores queued start; 401 permits persisted content before TOC refresh; 400 restores persisted catalog navigation when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 405

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 405 aligns both reader branches with the TOC task's result-plus-refresh-failure pair and preserves the actual refresh error when the requested chapter cannot be resolved.
- Record 404 excludes volume headings from reading navigation; 403 guards removed saved chapters; 402 restores queued start; 401 permits persisted chapter content to load before TOC refresh; 400 restores persisted catalog navigation when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 404

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 404 keeps Legado volume headings in the displayed catalog but excludes them from chapter opening, first-chapter selection, and reader/previous-next navigation.
- Record 403 guards saved progress against removed chapters; 402 restores the tappable queued-start control; 401 allows persisted chapter content to load before TOC refresh; 400 restores persisted catalog navigation when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 403

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 403 guards saved progress against chapters removed by a refreshed TOC; stale progress is cleared and reading starts from the current first chapter.
- Record 402 restores the tappable queued-start control during TOC loading; 401 allows persisted chapter content to load before TOC refresh; 400 restores persisted catalog navigation when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 402

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 402 keeps the start-reading control enabled during TOC loading so the existing pending-start queue can actually be triggered and consumed after the catalog snapshot is committed.
- Record 401 lets a persisted chapter load before the independent TOC refresh; record 400 restores the persisted full catalog when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 401

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 401 removes the unconditional TOC wait when the target BookChapter is already persisted: chapter content can render first while TOC navigation refresh continues independently.
- Record 400 restores the complete same-origin persisted TOC as the navigation fallback when refresh fails. Regression sources were added; tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 400

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 400 restores previous/next chapter navigation from the same-origin persisted BookChapter snapshot when the source TOC refresh fails; a successful refresh remains authoritative.
- Regression source was added. Tests/compile/first-layer validation have NOT RUN.
- Records 392–395 cover multi-URL content/TOC pagination and cache fallback; 396 connects TOC concurrency to AppConfig.threadCount; 397 aligns two-stage TOC ordering; 398–399 preserve the persisted reverseToc preference and the incremental detail-to-TOC path.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 399

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 399 corrects record 398's reader-order overload to reuse the existing incremental detail-to-TOC path; it preserves partial TOC callbacks and keeps one production detail/catalog flow.
- Regression source covers reversed results, incremental callback delivery, and detail→TOC request order. Tests/compile/first-layer validation have NOT RUN.
- Record 398 wires the reader's same-origin persisted Book.reverseToc preference; record 397 aligns two-stage Legado TOC ordering; record 396 connects TOC concurrency to AppConfig.threadCount.
- No CI/workflow/APK/device/server/original-APK/original-data action was performed.

## Current third-category status — record 398

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 398 closes the second-category reader's TOC call-site gap: the existing same-origin persisted Book.reverseToc preference now flows through a backward-compatible ReadingEngine overload into the same SourceTocService. No second TOC pipeline was added.
- Regression sources cover SourceReadingEngine's reversed two-chapter result and SourceChapterActivity's persisted-preference handoff. Tests/compile/first-layer validation have NOT RUN.
- Record 397 covers detail-page preference handoff and two-stage Legado TOC ordering; record 396 connects TOC branch concurrency to AppConfig.threadCount.
- No CI/workflow/APK/device/server/original-APK/original-data action was authorized or performed here.

## Current third-category status — record 397

- Active scope: third-category item 4, unified search → detail → TOC → chapter-content execution chain.
- Record 397 aligns TOC ordering with pinned `BookChapterList.normalizeChapterOrder`: source `chapterList -` order and persisted `Book.readConfig.reverseToc` are independent; the existing book preference now reaches the TOC service and partial callbacks are withheld when final reversal is required.
- Regression sources cover all four ordering combinations and the Android preference handoff. Source changes are committed as authored only; tests/compile/first-layer validation have NOT RUN.
- Record 396 previously connected TOC branch concurrency to `AppConfig.threadCount`; records 392–395 cover multi-URL content/TOC pagination and cache fallback.
- No CI/workflow/APK/device/server/original-APK/original-data action was authorized or performed here.

### 第三类专属编号 395｜第四项 — 多链接目录分支按上游并发调度

- 日期：2026-12-22；承接记录 394；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList` 对多个 nextTocUrl 使用 `mapAsync(AppConfig.threadCount)` 并发请求；每个分支解析时传入 `getNextUrl=false`，并按原 URL 列表顺序合并章节。
- 修复：`SourceTocService` 以有界 semaphore 并发抓取多链接目录分支，保留输入顺序合并；请求 URL 预先登记防止分支互相重定向成环，所有分支响应完成后统一检查最终重定向身份；单链接仍按顺序递归分页。
- 回归源码：更新服务测试，断言所有分支均被请求、分支页 nextTocUrl 不递归；源码未运行。
- 状态：BOUNDED CONCURRENT TOC BRANCH FETCH + ORDERED MERGE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 394｜第四项 — 对齐 nextTocUrl 多链接目录分页与分支页语义

- 日期：2026-12-22；承接记录 393；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookChapterList.analyzeChapterList()` 通过 `AnalyzeRule.getStringList(nextTocUrl, isUrl = true)` 保留所有下一页 URL；返回多个 URL 时将它们作为独立分支解析，并以 `getNextUrl=false` 禁止分支页继续递归提取下一页。
- 修复：同步与脚本目录解析统一保留多 URL 列表，按最终响应 URL 解析、去空去重；`SourceTocService` 将多 URL 识别为独立分支，分支页关闭 nextTocUrl 提取，单 URL 链式分页行为保持不变。
- 回归源码：新增解析器多链接提取测试及服务级分支页不递归测试；源码已登记，未运行。
- 状态：PRODUCTION MULTI-URL TOC BRANCH SEMANTICS + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 393｜第四项 — 多链接正文分页的网络失败缓存回退一致性

- 日期：2026-12-22；承接记录 392；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：单链接正文分页在任一后续 HTTP 请求失败时会回退到已有章节缓存；记录 392 新增的多链接并发分支对 HTTP 非 2xx/NETWORK 失败却直接返回错误，导致相同章节在单链接与多链接分页模式下缓存降级行为不一致。
- 修复：多链接分支收集并发结果后，对 NETWORK 失败复用同一 `cachedResult()` 回退路径；规则解析、URL 循环等非网络失败仍保持 fail-fast，不以旧缓存掩盖规则错误。
- 回归源码：新增过期缓存、首页面成功、并发分支中一个返回 HTTP 503 的测试，锁定所有分支请求完成后回退已缓存章节。未运行测试/编译。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。验证记录未写入总清单。
- 状态：PRODUCTION CACHE-FALLBACK PARITY PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 392｜第四项 — 保留 nextContentUrl 多链接正文页

- 日期：2026-12-22；承接记录 391；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookContent.analyzeContent()` 对 `nextContentUrl` 使用 `AnalyzeRule.getStringList(..., isUrl = true)`。返回一个 URL 时顺序翻页；返回多个 URL 时并发请求每个页面，并在这些分支页禁用再次提取下一页链接。当前解析器只保留单个标量 URL，导致多链接正文规则丢页。
- 修复：`ChapterContent` 增加向后兼容的 `nextPageUrls`；同步与脚本解析路径保留完整 URL 列表，并让旧 `nextPageUrl` 继续指向首个链接。正文服务对单链接保持原有递归分页；多链接按原列表顺序并发抓取、逐页解析且不递归跟随分支页链接。统一应用 20 页上限、请求/重定向 URL 循环检查，并按最终合并顺序累计正文与图片 UTF-16 偏移。
- 回归源码：新增解析器多链接列表测试及服务端到端多页抓取/顺序合并测试。测试源码已添加，未执行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK 或原始数据。不得将源码回归标记为已验证。
- 状态：PRODUCTION MULTI-URL CONTENT PAGINATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

## Latest first-layer validation attempt — run 539

- Commit: `58600c73458d3c1799a39bb3834564b3526bcd0c`.
- Passed: integration-contract tests; pinned Rhino artifact restore and checksum verification; pinned Rhino extension source restore; Room KSP and schema export (database schema version 11).
- Failed: complete app JVM unit-test task at `compileDebugKotlin` (350 Kotlin compilation errors across legacy reader/UI, XPath, Room facade, Rhino host APIs, and missing resources/dependencies). Android Room instrumentation compile/run were skipped because app compilation failed.
- First layer is **not closed**. Do not mark app JVM or Android instrumentation as passed; do not begin the 8-class full acceptance, APK, device, or real-source acceptance from this run.
- Narrow workflow correction: schema gate now checks version `11.json`, matching the current `@Database(version = 11)`; no new workflow steps were added.
- No user server, original APK, or original local data was accessed.

- This run repeats the earlier boundary: integration contract, Rhino artifact, and Room KSP pass; app compile is still not verified. No 8-class acceptance, APK, device, or real-source acceptance may start.

### 第三类专属编号 391｜第四项 — 对齐 BookInfo 可选元数据字段异常容错

- 日期：2026-12-21；承接记录 390；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@41a6e04d8a5e49a0bba9612057812e2ff0c194d2`。
- 上游差异：固定版 `BookInfo.analyzeBookInfo()` 对 kind、wordCount、lastChapter、intro、coverUrl 的字段解析分别 try/catch，单个可选字段失败后继续提取其余元数据；name、author 与 tocUrl 不在这些容错分支内。当前 `CssBookInfoParser` 却在任意字段失败时终止整次详情解析。
- 修复：`parseWithScripts` 与同步 CSS 解析路径均按上游边界容忍可选元数据字段失败；除 `EngineResult.Failure` 外，也捕获可选字段抛出的普通异常；`CancellationException` 仍原样传播，name/author/tocUrl 的普通失败不被吞掉。封面 URL 解析失败按上游可选封面行为忽略，目录 URL 解析失败仍返回错误。
- 追加上游差异：固定版 `BookInfo` 在 tocUrl 规则缺失/空值时将 tocUrl 回退为 `baseUrl`；同步与脚本解析路径现均回退到 `response.finalUrl`。
- 回归源码：覆盖可选 kind 返回失败与抛异常后继续解析、取消异常传播、缺失 tocUrl 在同步/脚本路径回退最终响应 URL。
- 第一层验证（run #535，commit `c1a7afd4aa5a5ead269ca855f9f3d204451a9b45`）：integration-contract 测试通过；固定 Rhino artifact 恢复与哈希校验通过；Room KSP/schema 导出通过（数据库版本 11）。app JVM 单元测试在 `compileDebugKotlin` 阶段失败，Android Room instrumentation 编译/运行因此跳过；第一层尚未闭合，未进入 8 大类完整验收、APK、设备或真实书源验收。
- 第一层构建依赖闭环：清理 Android values 资源重复定义，恢复 pinned `RefreshProgressBar` styleable；补回 `BaseRssArticle` RSS 规则变量桥接及 Android instrumentation 回归；将 app namespace 对齐上游 `io.legado.app`、启用 DataBinding、恢复 `EmptyFileException`/`Throwable.asIOException`。CI 的 schema 检查路径从过期 `1.json` 校正为当前数据库版本 `11.json`，未增加验证步骤。
- 状态：PRODUCTION PARITY PATCH + CONTRACT TESTS PASS; FIRST-LAYER APP COMPILE BLOCKED BY BROADER APP SOURCE/DEPENDENCY GAPS.

### 第三类专属编号 390｜第四项 — 复用 direct-detail 响应作为首个目录页

- 日期：2026-12-21；承接记录 389；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；实现提交 `92199939cee433e797c055ec4baaec025cdd028f`，回调签名兼容性复核提交 `dfa2e97ab377b9ec43aa8e358d70c86599f33c36`。
- 上游差异：固定版 `BookList.getInfoItem()` 将详情响应写入临时 `SearchBook.infoHtml`；`BookInfo.analyzeBookInfo()` 在 `tocUrl == baseUrl` 时将同一 body 写入 `Book.tocHtml`。此前 direct-detail 已复用元数据，但没有把原响应交给目录服务，导致详情页和目录页相同的来源重复请求。
- 修复：增加平台中立的一次性 `InitialTocResponseStore` 契约；搜索解析 direct-detail 时，仅当有效 `tocUrl` 与最终响应 URL 相同时缓存响应并把不透明令牌放入候选。详情 Activity 只传令牌；app-private 文件缓存限制正文 512 KiB、URL 64 KiB、Content-Type 4 KiB、TTL 5 分钟、最多 32 项，原子临时文件写入并校验 URL/长度；保留原 Content-Type，不伪造已经无法还原的原始 bodyBytes。TOC 首页面优先消费缓存；缓存缺失、过期、超限或 URL 不匹配时正常 HTTP 回退，后续目录分页仍走原请求链。
- 回归源码：增加搜索服务测试锁定同 URL direct-detail 响应的缓存令牌生成与原始 body 保留；增加 TOC 首页面零重复请求测试；扩展 Android handoff contract，锁定令牌经搜索结果、Activity 状态保存/恢复、Intent 到详情页及 TOC 调用链。
- 验证边界：源码与回归测试已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 兼容性复核：令牌参数置于 suspend 回调参数之前，保留 Kotlin trailing-lambda 调用形式；实现覆盖方法继承接口默认值，不重复声明默认参数。
- 状态：PRODUCTION RESPONSE-REUSE PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 388｜第四项 — 复用 direct-detail 搜索响应并闭合详情到目录调用链

- 日期：2026-12-21；承接记录 387；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@44d34013f874c4ca490688294291483aeb8a2b71`。
- 根因：记录 383 已在最终搜索响应 URL 命中 `bookUrlPattern` 时解析 BookInfo，但 `BookCandidate` 未标记该结果来自详情页；`SourceBookActivity` 随后仍调用 `bookDetailWithFallback`，对同一 `bookUrl` 再发一次 HTTP 请求。记录 386 的统一链路测试也把这次重复请求固化成预期。它偏离 pinned `BookList` 将同一响应详情数据保留并供后续详情流程复用的语义，并制造无必要的第二次网络失败窗口。
- 修复：`BookCandidate.isDirectDetail` 标记直接详情响应；新增 `ReadingEngine.bookDetailFromSearchResult`，生产 `SourceReadingEngine` 对直接详情候选复用搜索阶段已解析的完整 BookDetail 字段，不再请求详情 URL；普通列表候选仍走标准详情请求。搜索页通过 Intent 传递直接详情标记及 kind/wordCount/tocUrl，并在 Activity 状态恢复中保留这些字段；详情页将当前候选与持久化 SearchBook 的缺失字段合并后调用统一入口，其他收藏/目录入口默认仍走普通详情请求。
- 回归源码：更新 `SourceReadingEngineTest`，direct-detail 端到端请求顺序改为 search→TOC→chapter，且断言直接详情标记；更新 `SourceSearchServiceTest`；新增 Android host contract test 锁定搜索页、状态恢复、Intent 与详情页的实际传递调用链。
- 验证边界：仅增加/更新回归源码，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。源码及测试结果均不得标记为已验证。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 387｜第四项 — 校正第四项统一数据链与第六项 WebBook 宿主接入边界

- 日期：2026-12-21；承接记录 386；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单审计：第 4 项负责搜索→详情→目录→正文的数据执行链与 Book/SearchBook/BookChapter 持久化；第 6 项负责固定上游 WebBook/AnalyzeRule 的 Android 宿主接线及真正端到端验收。此前 task-register 第 620 行把 WebBook 完整宿主编排继续挂在第 4 项，和六项固定顺序冲突。
- 修正：第 4 项当前实现与回归状态按记录 383–386 登记；WebBook/AnalyzeRule 宿主接入明确归第 6 项，不作为第 4 项的未闭合前置。第 4 项回归源码仍 NOT RUN，不据此宣称验证通过。
- 状态：CHECKLIST SCOPE CORRECTED; NO PRODUCTION CODE CHANGE; NO TEST/BUILD/CI/APK/DEVICE VALIDATION.

### 第三类专属编号 386｜第四项 — 增加 direct-detail 搜索到正文的统一链路回归

- 日期：2026-12-21；承接记录 385；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 回归缺口：既有完整链路测试覆盖普通 bookList 搜索→详情→目录→正文，记录 383 的 direct-detail 分支则仅由 SourceSearchService 单测覆盖；两者尚未在同一个 ReadingEngine 流程中组合锁定。
- 补齐：新增 SourceReadingEngine 集成契约测试：搜索请求重定向到匹配 bookUrlPattern 的详情 URL，同一响应体解析 SearchBook 候选，随后继续执行详情、TOC 与章节正文；锁定最终请求顺序和跨阶段 bookUrl/tocUrl。
- 清单纠偏：将 quick-start 中第三类第 3 项“按当前任务继续”的过期文字改为历史状态，明确当前唯一活动范围为第 4 项，避免误把 Rhino 遗留门禁当成第 4 项前置或切回第 3 项。
- 状态：END-TO-END REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 385｜第四项 — 关闭目录分页提前开放阅读导致的 DAO 竞态

- 日期：2026-12-21；承接记录 384；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceTocService` 的增量回调会在每个目录页后立即调用 `showChapters(partial)`，该 UI 会开放章节点击；但 `SourceBookActivity` 原先等完整目录成功后才写入 Book/BookChapter DAO。用户在分页仍进行时打开章节，正文 `LegadoBookContentProcessor` 查不到父 Book/章节记录，形成可复现的时序失败窗口。
- 修复：不再把未持久化的分页片段发布为可点击目录；完整 TOC 成功后先原子提交 Book+BookChapter，再显示章节列表。目录成功但详情请求失败时，使用 SearchBook/候选元数据构造合法 fallback BookDetail，仍可持久化 Book+TOC；只有目录快照持久化成功才开放阅读。将目录保存失败与 SearchBook 元数据保存失败分开处理，后者不阻断已持久化章节的阅读。
- 回归源码：新增 SourceBookActivity contract test，锁定章节展示晚于 Book/BookChapter 提交，并覆盖详情失败时的 fallback Book 路径。
- 状态：PRODUCTION DAO RACE FIX + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第一层验证及 PoC-3 六项门禁仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 384｜第四项 — 接通 SearchBook 搜索结果与详情持久化

- 日期：2026-12-21；承接记录 383；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：Room 已有 SearchBook typed/raw 双表与 `saveSearchBooks/searchBook` lossless API，但搜索页只持有临时 `BookCandidate`，不写 SearchBook；详情页也不从 SearchBook 取回 fallback 元数据，详情刷新后不回写 SearchBook。第三类第 4 项清单中“Book/BookChapter/SearchBook DAO 未接入生产链”因此尚未闭合。
- 修复：SearchRule 补齐 kind/wordCount/tocUrl 候选字段；BookSource engine model/codec 补齐 customOrder；新增候选→SearchBook 映射。搜索完成后按 pinned SearchBook 的 bookUrl 主键去重并写入 Room；详情加载从 SearchBook 读取 fallback 名称，详情与目录保存成功后合并已知详情字段并回写，保留 rawJson 未知字段。
- 回归源码：新增映射测试覆盖书源顺序、SearchBook 字段、详情更新及未知 JSON 保留；扩展 codec 与详情直解析测试。
- 状态：PRODUCTION SEARCH/DETAIL DAO WIRING + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁与第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 383｜第四项 — 对齐 BookList 详情页识别与空列表回退

- 日期：2026-12-21；承接记录 382；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：pinned `BookList.analyzeBookList()` 在解析 `bookList` 前先用最终 `baseUrl` 匹配 `BookSource.bookUrlPattern`；匹配时直接以同一响应体执行 BookInfoRule。未配置 `bookUrlPattern` 且列表为空（包括列表规则缺失）时，再回退详情解析。此前 engine contract 丢失该字段，`SourceSearchService` 只调用列表解析器，详情页搜索结果因此无法进入统一后续链。
- 修复：将 `bookUrlPattern` 纳入平台中立 BookSource 并由 lossless source codec 传入；搜索服务在最终响应 URL 上执行正则匹配，匹配后复用同一响应体和当前 script runtime 解析详情；未配置 pattern 且列表为空/规则缺失时按上游回退。保留已配置 pattern 但未匹配时的空列表语义；非法正则返回 PARSE，不吞掉真实规则解析错误。
- 回归源码：覆盖最终重定向 URL 命中详情、空列表回退、缺失 bookList 回退、pattern 未命中不回退、非法正则 typed failure。
- 状态：PRODUCTION SOURCE PATCH + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第三类第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 382｜第三阶段 — 锁定引擎替换时 Rhino task runtime 的无条件退休契约

- 日期：2026-12-21；承接记录 381；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：当前 main 已包含记录 381 的生产修复：registry setter 接受 nullable runtime；factory 每次创建引擎后无条件安装 Rhino runtime 或 null；CacheManager backend 安装先于 Rhino runtime 注册。任务执行入口只读取 registry 当前值，不自行创建备用 runtime。
- 补齐：在 `BadcatReadingEngineFactoryNestedAjaxHostContractTest` 增加回归契约，锁定 nullable registry API、factory 无条件清理/替换、非 Rhino runtime 可写入 null，以及 Rhino backend 安装顺序；避免未来将 setter 调用重新包回 Rhino-only 条件分支。
- 状态：现有生产修复复核通过；新增回归源码；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs/WebView 仍 fail-closed。未启动/取消 CI，未修改 workflow，未构建 APK，未访问服务器，未触碰原始 APK/数据。

### 第三类专属编号 380｜第三阶段 — 核对 BaseSource/JsExtensions 上游 ABI 并纠正第二类索引归属

- 对照固定上游确认 BaseSource 文件逐行一致、JsExtensions 抽取的 122 条函数签名全部匹配；三个 ajax 入口差异仅为 nested-host 门禁标记。
- 将 291 条第二类阅读器/朗读/分页记录按原编号迁回 02-READER-INDEX；第三类 Rhino/BaseSource、AnalyzeRule/AnalyzeUrl 与 BookSource 记录保留。修正兼容矩阵中的过期 Search URL、HTTP transport、JavaScript 状态。
- 无生产代码变更；测试 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED。

### 第三类专属编号 379｜第三阶段 — 校正上游 concurrentRate 批量预约与阻塞限流状态

- 日期：2026-12-21；承接记录 378；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对范围：上游 `ConcurrentRateLimiter` 的挂起/阻塞等待、`BookContent.getContentBatch` 与 `JsSourceBook` 批量正文入口的批次预约，以及批次内部 `AnalyzeUrl`/JS HTTP 请求再次独立限流。
- 当前实现确认：Badcat 的 `LegadoConcurrentRateLimiter` 已实现可取消挂起等待与真实 `Thread.sleep` 阻塞等待；`SourceRequestRateLimiter.reserveBatch/reserveBatchBlocking` 与 `ConcurrentRateLimiter.getConcurrentRecord/getConcurrentRecordBlocking` 共用同一 source-key 记录；普通正文与 JS 书源批量入口均已调用批次预约；`SourceHttpGateway` 与 nested adapter 的每请求准入仍独立执行。故旧 §17.1 中“blocking path、batch-level reservation 尚未实现”的描述不成立。
- 回归补齐：现有 `LegadoConcurrentRateLimiterBlockingTest` 已覆盖阻塞准入、批次预约与 nested request 分别消费同一 source record；现有 `ConcurrentRateLimiterTest` 覆盖 BaseSource-facing suspend/blocking adapter。新增入口契约回归，锁定 `BookContent` 与 `JsSourceBook` 两个真实批量入口都调用批次预约，防止后续移除。
- 边界：本记录只关闭“批次预约/阻塞限流是否存在”的源码审计缺口，不代表相关测试已运行，也不代表 PoC-3 六项门禁通过；nested AJAX 生产组合根仍保持 fail-closed。没有改变生产限流算法，没有运行 Gradle/JUnit/编译/CI/APK/设备验证，没有修改 workflow、访问服务器或触碰原始 APK/数据。
- 状态：SOURCE CALL-CHAIN CONFIRMED + REGRESSION SOURCE ADDED; NOT RUN。

# 第三类 Legado 运行时与验证边界摘要

## Purpose

本文件只记录第三类范围、当前源码状态和验证授权边界；不作为逐条任务登记或 CI 流水账。逐项源码记录以 `03-LEGADO-RUNTIME-INDEX.md` 和 `docs/task-registers/03-LEGADO-RUNTIME.md` 为准。

## Current status — third-category record 422

- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 当前活动任务：第三类第 5 项。记录 422 新增 EventBus.postSafely()，SAVE_CONTENT 逐个通知监听器；单个观察者异常被收集并记录，不再阻断后续阅读界面等订阅者。保留普通 post() 原有抛错语义；回归源码已补充，未运行。
- 记录 421 批量上下文跨线程可见性；420 token 签发/释放身份绑定；419 正文提交与元数据异常隔离；418 空批次分派；417 空正文拒写；416 保存事件异常隔离；410–415 批量执行链和 token 生命周期修复继续有效。
- 对应回归源码均 NOT RUN；第四项记录 400–409 回归仍 NOT RUN；Rhino nested AJAX/WebView host 仍保持 fail-closed；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED。
- 未启动 CI、未修改 workflow、未构建 APK、未访问服务器，原始 APK/原始数据保持只读。

## Validation boundary

第一层验证须在第三类源码迁移完成并取得该次明确授权后进行，范围仅限：
1. 已实现功能与契约测试；
2. 固定版本 Rhino 依赖检查及受限 Rhino host 测试；
3. 第三类 app 单元测试。

当前不得启动/取消 CI、修改 workflow、构建 APK 或提前进入第二层八大类完整验收。不得访问服务器；原始 APK 与原始本地数据保持只读。
