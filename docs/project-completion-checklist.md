# 2026-12-23｜第二类原生阅读器最新补齐

- 专属编号 384：统一限制 Glide/provider/SVG/PDF 阅读器图片解码与缓存尺寸；每个 ARGB_8888 reader-owned 图片最多 1 Mi 像素/约 4 MiB，与 8 MiB LRU 容量闭合。新增纯 Kotlin 尺寸预算回归及 source contract，NOT RUN。
- 专属编号 383：统一登记 EPUB/MOBI 防御性复制 Bitmap、SVG 解码 Bitmap 与 PDF 转移 Bitmap 的阅读器所有权；取消/过期清理和 LRU 淘汰回收闭合。回归源码已补，NOT RUN。
- 编号体系校正：全局登记 1904–1923 的 20 条第二类记录按登记顺序映射为专属编号 360–379；第二类登记簿现连续至 384，下一编号为 385。
- 专属编号 382：PILL-only 邻接文字 advance 改为 `min(measured column width, Paint.measureText(text))`，防止 justified 列宽被当作真实文字宽度。
- 专属编号 380–381：HighlightSpacing HTML native advance 与 PILL-only 标点压缩门禁保持 pinned 上游语义。
- 相关生产代码、回归源码、第二类索引、专属登记簿和快速启动状态已同步。


# 第二类专属编号 379（全局登记 1923）｜阅读器图片 LRU 回收 Glide 独立 Bitmap 副本

- 日期：2026-12-23；基于 main `f050769b75b674ce3a14dc56c92bbb22bb914ef3`；固定上游 Legado：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 归属：第二类原生阅读器图片缓存生命周期；与全局登记 1914–1917 的 PDF 有界渲染、Bitmap 内存预算、所有权回收属于同一阅读器 LRU，但本记录只处理此前遗漏的 Glide 成功解码分支。
- 根因：`LegadoPageReaderView.requestImage()` 的 `onResourceReady` 会将 Glide 的 Bitmap 复制为独立 ARGB_8888 Bitmap，随后立即清除 Glide target 并将副本放入 view LRU；但没有把副本加入 `ownedReaderBitmaps`。LRU 的 `entryRemoved` 只回收登记在该集合中的 Bitmap，因此副本在替换、淘汰或 `clearImageRequests()/clearChapter()/detach` 时会从 LRU 移除却不回收，造成 native pixel 内存滞留。
- 修复：在释放 Glide target 后、插入 LRU 前，将独立副本登记为 view-owned。现有 `entryRemoved` 统一负责在替换、淘汰和清空时移除所有权记录并回收副本；仍由 Glide 持有的原始 resource 不加入该集合，避免错误回收 Glide 资源。PDF/provider 转移所有权路径保持原样。
- 回归：扩展 `successfulGlideImageReleasesTargetAfterRetainingAnIndependentBitmap`，要求副本所有权登记先于 LRU 插入；保留原始 Glide resource 与 fallback 所有权边界断言。
- 边界：只修复第二类阅读器 view LRU 的 Glide 独立副本生命周期；不改 PDF 渲染尺寸、PdfRenderer、BookHelp 持久缓存、ImageProvider 上游语义、第三类请求、原版 APK/原始数据或 UI。
- 验证：完成源码调用链审查与提交前静态差异复核；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。提交使用 `[skip ci]`，不启动验证；未修改 workflow，未访问服务器。


## 第二类专属编号 377（全局登记 1921）｜unsupportedReason 纳入原生页面发布门禁

- 修复 1919 的最后一段调用链：Coordinator.Result.isPublishable 现在要求 unsupportedReason == null；否则 SourceBookActivity 的现有 publishability guard 拒绝 Canvas 发布，保留 WebView 正文。
- 新增 coordinator-to-Activity JVM 契约，锁定 unsupportedReason 门禁和实际调用点。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

## 2026-12-23 — 第二类专属编号 375｜用户 CSS 与混合/纯文本章节的 fail-closed 边界

- 原生 HTML Spanned CSS 只覆盖 <usehtml> block；如果同一章节还含普通 TEXT block，ZhLayout 分支不消费 additionalCss。现在在 body producer 入口检测并返回 unsupported block，整个章节保留 WebView，而不是悄悄发布部分应用了 CSS 的 Canvas 页面。
- 同时将块级 inset 的首/末行 LineHeightSpan 判定改为行区间与 span 区间相交，避免 span 起止点位于换行行内时漏掉首/末行间距。
- 新增混合 TEXT + <usehtml> profile 回退 Android 回归；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

- 验证边界：新增回归源码，NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器、未修改 workflow。

## 2026-12-23 — 第二类专属编号 374（NOT RUN）

- 原生 HTML user CSS profile 支持六种有界块级 inset：margin-left/padding-left 映射到每行 LeadingMarginSpan，margin-top/padding-top 与 margin-bottom/padding-bottom 分别扩展首末行 FontMetrics；仅非负 px/pt 或 0，且仅块元素。
- 新增 profile 投影单测、parser Android 回归与真实 HtmlLayoutProducer 几何回归，锁定左缩进 16px、垂直间距增加、UTF-16/source-map 不变。源码已添加，NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器或修改 workflow。

## 2026-12-23 — 第二类专属编号 371：图片缓存失败保持错误位图回退（NOT RUN）

- 本地 EPUB/MOBI 资源 fallback 在 IO 中调用 pinned ImageProvider.cacheImage 后再 ImageProvider.getImage；cacheImage 的普通异常不再逃出 reader 的 SupervisorJob 导致未处理协程异常，而是继续走 ImageProvider 标准错误位图；CancellationException 仍传播，保留章节切换/视图 detach 的取消语义。
- 补充 JVM 源码契约；NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器或修改 workflow。

# 第二类专属编号 372｜PDF 原生页 Bitmap 与阅读器 LRU 内存预算闭合

- 日期：2026-12-23；基于 main `b5182c7f0394f65641707b1780da0ef097d06261`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：1914 的 PDF 单页 Bitmap 上限为 8 Mi 像素（ARGB_8888 约 32 MiB），但 `LegadoPageReaderView` 的图片 LRU 容量只有 8 MiB。超出 LRU 容量的最新 Bitmap 会被立即逐出，PDF 页可能无法显示；直接转交给 LRU 的 Bitmap 后续被逐出时也没有明确释放所有权。
- 修复：新增纯 Kotlin `PdfReaderBitmapBounds`，将 PDF 页 Bitmap 限制为最多 2 Mi 像素（ARGB_8888 约 8 MiB），同时限制单边 8192px，并在四舍五入后再次校验总像素。尺寸计算独立可测。
- 生命周期：阅读器 LRU 只追踪显式转交所有权的 PDF/provider Bitmap；条目被替换、淘汰或清空时回收这些自有 Bitmap，不触碰仍由 Glide 管理的资源。
- 回归：新增 `PdfReaderBitmapBoundsTest` 覆盖原尺寸保留、极端尺寸、像素预算舍入边界和非法尺寸；增加 reader contract 锁定 8 MiB LRU 与自有 Bitmap 淘汰释放。
- 边界：只调整第二类 PDF 原生阅读器资源预算与 Bitmap 所有权；不改 PDF 页内容/比例来源、封面缓存、非 PDF ImageProvider、第三类请求或原版 APK/数据。
- 验证：只新增测试源码，未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI；未构建 APK、未访问服务器、未修改 workflow。

## 2026-12-23 — 第二类专属编号 371（NOT RUN）

- 本地 EPUB/MOBI 图片尺寸可由只读 ZIP/PDB 路径成功取得，但此前该路径不落盘；Glide 对相对 archive href 失败后，旧 fallback 只调用 ImageProvider.getImage（仅读缓存），没有调用负责从 archive 提取并写入 BookHelp 的 cacheImage。
- reader bitmap resolver 改为 suspend；IO fallback 先调用 pinned ImageProvider.cacheImage，再 getImage。PDF 专用分支仍直接 PdfRenderer 渲染，非 PDF 资源使用既有 archive/cache 机制。
- 新增 JVM 源码契约，NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器或修改 workflow。

## 2026-12-23 — 第二类专属编号 370（NOT RUN）

- 原生 PDF 页图片的调用链已从 `ImageProvider.getImage → cacheImage → PdfFile.getImage → 全页 Bitmap/JPEG → BookHelp 图片缓存` 改为 `PdfFile.renderPageBitmap → PdfRenderer.renderRegion → 有界目标 Bitmap`；按实测列宽高渲染，单边上限 8192px、总像素上限 8MP。Bitmap 所有权交给阅读器 LRU；取消/过期请求会释放未交付结果。
- 非 PDF 图片仍走原有 ImageProvider；未改 pinned 上游行为、PDF 封面/章节生成、WebView fallback。
- 已增加 JVM 源码契约，NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器或修改 workflow。

## 2026-12-23 — PoC-3 六项确定性门禁第一层执行证据（Run #585）

- 精确 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event `push`，Run ID `51226671160`，run #585。全部 job/step success。Integration contract 1,252/1,252；App JVM 1,313/1,313；failures/errors/skipped 均为 0。报告 artifact：`17616694774`。
- 按 §21.6.1 的真实测试映射核对 XML：
  1. Gate 1：`RhinoNestedEvaluationContextTest` 7/7，及 `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex`，均通过。
  2. Gate 2：`LegadoJavaAjaxRequestAdapterTest` 31/31、`AnalyzeUrlSharedTransportTest` 11/11；同一 runtime suite 中 URL-js/transport/bodyJs 顺序、当前 scope 与失败请求数回归均执行通过。
  3. Gate 3：`RhinoSourceScriptRuntimeTest` 中 typed host failure、parent cancellation/active transport cancellation 回归，以及 `RhinoSyncHttpBridgeTest` 2/2，均通过。
  4. Gate 4：`SourceRequestPolicyCompositionParityTest` 1/1 与新增 `BadcatFactoryCompositionRequestParityTest` 1/1；后者从两个实际 factory 根经 Rhino `java.ajax` 到 recording transport，比较实际收到的请求策略，均通过。
  5. Gate 5：`LegadoJavaHelperAbiInventoryTest` 1/1，通过。
  6. Gate 6：`RhinoSourceScriptRuntimeTest` 中 `nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout`、`nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`、`parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain` 均通过。
- 证据边界：上述六项确定性测试映射已在同一精确 SHA 的第一层 App JVM 套件中执行通过。它们证明当前门禁回归，不等同于生产 nested AJAX 已启用，也不自动批准 PoC-3。§16 服务契约审计的剩余审查项仍需逐项确认；生产 composition roots 的 `sourceAjaxHostCall` 继续 unset，nested AJAX URL-option JS/bodyJs/WebView 保持 fail-closed，直至明确完成 PoC-3 审批。
- 第二层八大类及 Android instrumentation 的真实 Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 未启动；未构建 APK、未访问服务器、未修改原始 APK/数据。

## 2026-12-23 当前闭环状态 — 第三类 501 / 第一层 Run #585（PASSED）

- 精确提交 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event=`push`，Run ID `51226671160`，run #585。
- 所有 job/step 均 success；integration-contract：1,252 tests，failures/errors/skipped 均 0；App JVM：1,313 tests，failures/errors/skipped 均 0。固定 Rhino artifact 与扩展源码恢复/校验、完整 App JVM 测试、报告上传均成功。
- 报告 artifact：`17616694774`（`badcat-legado-stage1-test-evidence`）。XML 已逐项核验 `BadcatFactoryCompositionRequestParityTest`：1/1 通过、0 failures、0 errors、0 skipped；测试方法 `bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports` 确实执行，耗时约 6.47 秒。该测试从两个生产 factory 根经真实 Rhino `java.ajax` 到 recording transport 比较请求策略。
- 结论：第三类 501 的 Gate 4 双组合根 transport-dispatch parity 证据通过；不代表 PoC-3 其余门禁通过，也不批准 PoC-3。生产 nested AJAX / URL-option JS / bodyJs / WebView 继续 fail-closed。
- 第一层通过不替代第二层八大类验收。真实 Android instrumentation Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 仍未执行；第二层未启动，未构建 APK。
- 本轮没有取消或重复触发 CI，没有修改 workflow、固定上游、原始 APK/数据，也没有访问服务器。

### 第三类专属编号 499｜第六项 — 复核 Android 宿主到 pinned WebBook 的真实正文调用链

- 日期：2026-12-23；审查基线 main：`8587ef869a6eea5ad0e68ce96f846cdc6e663c9e`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 实际调用链复核：`BadcatRuntimeBootstrap.factory()` 持有进程级唯一 factory；`BadcatReadingEngineFactory.create()` 幂等返回同一 engine。阅读器 Activity 从该 bootstrap 取 engine；`SourceChapterActivity.loadInitial()/loadChapterAt()` 将持久化章节身份传入 `ReadingEngine.chapterContent()`，再经 `SourceReadingEngine → SourceChapterContentService.load()` 到生产 `LegadoBookContentProcessor.loadNativeSingleChapter()`。
- 单章宿主边界：生产 loader 从 Room 读取真实 Book、从完整 rawJson 还原 pinned BookSource，并核对 source identity；按 chapter index + URL 唯一解析 Room BookChapter，拒绝外书/卷章节，再调用 `WebBook.getContentAwait(..., needSave = true)`。固定上游 `330e606c` 确认该入口先取得 BookHelp save token、读缓存，再分派普通源 AnalyzeUrl/登录检查/BookContent 或 JS 源 JsSourceBook，最终仍由 BookHelp 保存；没有第二套请求或缓存 owner。
- 返回链复核：WebBook 返回已格式化正文后，SourceChapterContentService 通过共享 rendered-content parser 提取正文与 UTF-16 图片锚点，再由 pinned ContentProcessor 应用书籍替换/标题规则；native 单章路径不读写辅助 ChapterContentCache。生产异常映射保留 Rhino、网络、超时、空正文和不支持规则等错误类别。
- 批量/回退复核：Activity 通过同一 engine 调用 batchChapterContent；成功返回的未保存章节按 index + URL 校验后回退单章，瞬时失败释放预取预约；全量未保存时不伪造批量成功，保留前台单章加载。
- 结论：当前 main 已具备单章/批量的生产宿主接线；本次静态复核未发现新的生产代码缺陷，因此没有为制造改动而修改生产代码。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/URL-option JS/bodyJs/WebView 保持 fail-closed。
- 未闭合验收：现有 `BadcatRuntimeHostAndroidTest` 只验证 factory/engine/registry 对象身份，尚未用隔离 Room 数据和受控 transport 在 Android instrumentation 中跑通真实 Search → Detail → TOC → WebBook Content → BookHelp persistence 全链。该端到端验收仍未执行；本记录不把静态源码接线等同于验收通过。
- 本轮边界：仅静态读取当前 main 与固定上游源码；未运行 Gradle/JUnit/instrumentation、未启动 CI、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。第一层既有通过证据仍以精确 SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b` 为准；当前 HEAD `8587ef869a6eea5ad0e68ce96f846cdc6e663c9e` 是其仅含文档变更的后续提交。
- 状态：PRODUCTION HOST CALL CHAIN SOURCE-REVIEWED; NO NEW PRODUCTION PATCH REQUIRED; TRUE ANDROID END-TO-END ACCEPTANCE NOT RUN.

### 第三类专属编号 497｜Run 512169 的三项剩余失败归因与回归契约修正

- 日期：2026-12-23；承接第三类 496；基线 main：`23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第一层证据：Run 51216991290（workflow 448736911，event=push，SHA `23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`）通过 integration-contract、固定 Rhino artifact 与扩展源码恢复；App JVM 全量 1,312 项执行后仅 3 项失败。相较 Run 51213260502 的 13 项失败减少 10 项。clearSourceState / source-global 清理、nested AJAX 调用方绑定回归已通过；第二类阅读器 SVG 契约 1908 也在本轮通过。
- 三项失败均为测试契约/夹具不符合真实对象边界，不是新的生产缺陷：
  1. `RhinoSourceContextCompatibilityTest.javaBridgeUsesPinnedBaseSourcePropertyWriteRules` 原先把 `RhinoSafeSourceJavaExtensions` helper 当成真实 BaseSource。helper facade 与 BaseSource 是不同对象类型；NativeBaseSource 属性写入限制只应注册到 pinned `io.legado.app.data.entities.BookSource` / navigation-bound BaseSource。测试现在从 SourceLoginSession 取得 pinned BookSource，注册真实 BaseSource wrapper，并验证 loginUrl setter 被隐藏、属性值不被改写；不再要求 helper facade 隐藏自身的 JavaBean setter。
  2. `javaGetWithOneRelativeUrlArgumentStillPerformsHttpGet` 的相对 URL 路径断言正确，但错误地要求请求 headers 为空。pinned `JsExtensions.get` 的 Jsoup connection 默认会添加 `Accept-Encoding: gzip` 与 `User-Agent: HttpConnection.DEFAULT_UA`；本地 helper 已通过 `jsoupRequestHeaders` 恢复这两个默认头。测试现在明确验证两个默认头，不改变相对 URL 或 transport 行为。
  3. `connectRunsFullAnalyzeUrlOptionAndBodyJsPipelineOnActiveRhinoThread` 错误期待 `java === source`。固定上游 `AnalyzeUrl.evalJS` 绑定 `java = this`（AnalyzeUrl 实例），`source = source`；因此 java 与 source 不同，source/sourceApi 才是同一源对象。URL option 的 identity 合取结果正确为 false，测试预期已校准；不改生产绑定。
- 本轮同步修正：第一项测试直接验证真正 BaseSource 包装规则；第二项断言 Jsoup 默认请求头；第三项按 pinned AnalyzeUrl binding 身份语义断言 false。没有放宽功能断言，也没有改生产行为。
- 分类：三项均为第三类 Rhino/host regression；第二类 1908 单独保持，不混入本记录。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView composition roots 继续 fail-closed。
- 边界：未修改固定上游、workflow、超时限制、第二层八大类验收、原始 APK/数据或服务器。测试路径命中第一层 push filter；提交后只跟踪该精确 SHA 的唯一自动第一层运行。
- 状态：10/13 PREVIOUS FAILURES CLEARED IN RUN 512169; THREE UPSTREAM TEST CONTRACTS CORRECTED; FIRST-LAYER REVALIDATION PENDING.

### 第三类专属编号 489｜闭合第一层日志中确认的阅读器/宿主契约夹具偏差

- 日期：2026-12-23；承接记录 488；本轮静态修复基线 main：6936f3ead1ee0e67f3edff528d10fbfd723b0e58；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 Run 51113476535（workflow 448736911，event=push，SHA e22fd19d7aae326b41acb23e18d0833d2f6fc760）在 App JVM 阶段失败；integration-contract、固定 Rhino artifact 与扩展源码校验通过。日志中有 155 条失败记录，跨 Rhino/宿主、Room/模型、阅读器、媒体及其他类别；不是 45 分钟超时。
- 重新核对 Run 511134 之后 main 上的既有修复并保留：4253454 将 Room schema acceptance 移到第二层 Android suite；56f9dae 将 native libarchive acceptance 移到 Android instrumentation；2be3cbd 隐藏 Rhino host-only 方法；6936f3e 同步冻结 Java helper ABI。上述提交均为 [skip ci]，尚未重新验证。
- 本轮确认并修正的夹具/契约问题：
  1. LegadoPageSourceLayoutMapTest 原始章节末尾换行被合成布局换行替代时，必须先 skipSource(1) 消耗原始 UTF-16 换行，再追加 synthetic segment。
  2. ReviewColumn 双页左栏位置按固定上游 ReviewColumnGeometry.start 计算：viewport 1000、左页边界 500、列宽 54、1px edge inset，正确范围为 445–499；段落编号 3 的 review ID 按 paragraphNum - titleOffset 为 2。
  3. CSS 字体匹配先选请求的 italic/normal 样式，再按 CSS weight 顺序选择；只有 400 italic 候选时，700 italic 请求应选 400 italic。
  4. 固定上游 AppPattern.imgPattern 的正则会匹配 data-src 子串；空 src 才是此处验证“不解析空图片地址”的有效夹具。RIGHT 对齐测试改用宽度小于 viewport 的图片，避免被正常缩放到满宽后无法观察右对齐。
  5. 大小写混合的 per-image Text 不是精确 text/TEXT inline 分支，测试需提供图片尺寸才能验证其 reviewCount 不被接受；阅读器静态契约路径统一相对 app module 根目录；批量正文身份守卫检查限定在 getContentBatchAwait 方法内。
  6. SourceVerification 的 WebView URL 回传调用按真实多行参数格式验证；RSS JS contract 测试类补齐闭合边界。
  7. 生产主题修正：BottomWebViewDialog 的 BottomSheet theme 明确设置 android:windowIsFloating=false，与 edge-to-edge bottom sheet 预期一致。
- 提交：c986cf35da1e1856f6bbb22cd394190e81598230（reader fixtures）；e5fce5696326c20c3c52e8a6064fd6adf39a0868（reader/host contracts）；7c9a086de0d44d67e1a667a8111d2c2e1f950e92（任务记录）；1c361e8655cf87034ac714929746b354f1b9f0b6（空 src 图片夹具）；7155f8b760ad89bc9bc285e67eb080cdeb0fcd8b（剩余 reader 源码路径）。所有提交均带 [skip ci]，没有启动验证。
- 验证边界：只完成 GitHub 源码静态审查和提交；未运行 Gradle/JUnit、未启动第一层/第二层、未修改 workflow、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。Run 511134 仍是旧 SHA 的失败证据，不能用本轮源码修正宣称通过；第一层仍 NOT VERIFIED。
- 未闭合项：旧日志中的其余失败类别仍须以当前 main 重新执行第一层后逐项归因；本记录不宣称 155 条失败已全部解决。
- 状态：CONFIRMED READER/HOST FIXTURE MISMATCHES CORRECTED; BOTTOM SHEET THEME FIXED; SOURCE REVIEWED; NO VALIDATION RUN; FIRST LAYER NOT VERIFIED。

### 第三类专属编号 477｜第一层失败追根：Rhino 批量取消与 BaseSource 宿主回调闭环

- 日期：2026-12-22；承接记录 476；源码审查基线 main：75a5cc375f020cef25fbd76df0e335b0b4fa53d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 565（50971912925，workflow 448736911，event=push，SHA 75a5cc375f020cef25fbd76df0e335b0b4fa53d9）已通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验，进入 App JVM 执行。App JVM 暴露朗读服务常量契约、在线导入 Manifest FQCN 契约、ajaxTestAll 重载歧义、remote jsLib fixture/初始化异常、BaseSource header/login callback、refreshExplore 静态全局调用、Java String length 属性断言等失败；最后 javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest 保持 STARTED，run 到 45 分钟上限后 cancelled。
- 真实宿主缺口：SourceNavigationBoundBaseSource 的 header、登录头/登录信息读写与 refresh 方法通过 Kotlin delegation 落到 pinned BaseSource 静态全局，而不是当前 RhinoSourceLoginExtensions/SourceLoginSession。将这些方法绑定到共享 SourceNavigationRuntimeState 的当前回调，并在 evaluation teardown 时清空，避免持久化 Rhino global 保留旧请求 Job/宿主。
- ABI 缺口：非上游 ajaxTestAll(Object,long) 与 pinned ajaxTestAll(String[],int) 对 Rhino JS array/number 产生反射歧义。移除非上游 public overload，array/int 方法直接调用私有 executeAjaxTestAll；同步更新冻结 ABI manifest。
- 初始化异常遮蔽：scope 在 jsLib/shared scope 初始化前尚未赋值时 finally 无条件执行 scope::delete，覆盖原始异常。改为 nullable invocation scope，只有成功创建后才清理绑定。
- 批量取消：同步批量 helper 改为短间隔 poll，并在 Rhino owner thread 检查 RhinoContext.coroutineContext 的父 Job；取消后沿用现有 in-flight Future 清理。未延长工作流时限或弱化超时断言。
- 测试/契约对齐：remote jsLib 测试注入专用 remoteJsLibFetcher；Java String 包装显式 String(value).length；朗读服务常量改为实际 PhoneStateListener.LISTEN_CALL_STATE；Manifest 测试按实际完全限定 Activity 名称定位。
- 审查边界：未更改固定上游、工作流、45 分钟时限、PoC-3 六项门禁或第二层；生产 nested AJAX/WebView 仍 fail-closed。当前为源码变更，尚未重新运行 Gradle/JUnit/第一层，不能宣称通过。
- 状态：SOURCE FIX COMMITTED; FIRST-LAYER REVALIDATION REQUIRED; NOT VERIFIED.

### 第三类专属编号 473｜验证取消时先完成 UI 关闭再允许等待线程清理

- 日期：2026-12-22；承接记录 472；起始 main HEAD：9a57bebd55c51f29fcf845d4f423a7cd17ed13d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：`cancelVerificationAttempt()` 先发布空结果并唤醒等待线程，再执行 Activity/UI 关闭回调。等待线程轮询 `getResult()`，并不依赖 `unpark` 才能继续，因此可能在 UI 关闭完成前进入 `clearResult()`，提前移除 attempt。
- 修复：为每次验证 attempt 增加 UI teardown 完成门闩；取消路径先标记 closing、发布取消结果并执行 UI close callback，finally 中释放门闩并 unpark。等待线程的 `clearResult()` 在取消关闭期间等待门闩，再移除 attempt；保留中断状态，不因中断泄漏 attempt。若正常清理先取得 attempt 锁，取消路径会识别映射已变化并退出。
- 回归：将原来依赖重复调度的竞态测试改为确定性双线程门闩测试：人为阻塞 UI close callback，同时让等待线程观察取消结果并尝试清理；断言 callback 返回前 attempt 仍存在，释放 callback 后等待线程才完成清理。
- 变更边界：仅修改 SourceVerificationHelp 生命周期与其 JVM 回归；不改变验证结果格式、UI 路由、书源请求、PoC-3 门禁或第二层范围。源码静态复核完成；Gradle/JUnit 尚未执行。
- 第一层触发：本次生产源码与 App JVM 回归均命中 `legado-stage1-tests.yml` 的 `app/src/main/**`、`app/src/test/**` push 路径；按清单 fallback，以无 skip 标记的单次原子 main 提交触发第一层。第二层不启动。

### 第三类专属编号 472｜记录 471 测试源码修复后的残留尾段清理

- 日期：2026-12-22；承接记录 471；起始 main HEAD：60e4e2640c01317e61cee6cdd1bf91c10cd51c1f；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 471 修正 WebJsExtensionsContractTest 的 Kotlin 字符串字面量时，文件末尾仍残留一份重复测试片段；它位于测试类闭合大括号之后，仍会造成 Kotlin 顶层语法错误，因此记录 471 的“测试源码已修复”结论不完整。
- 修复：删除类闭合之后的重复尾段，保留类内全部 5 个契约测试与 window.$JSBridgeResult 字面量断言；未删减测试用例、未放宽断言、未改生产代码。
- 静态复核：确认文件只保留一个完整测试类，末尾以类闭合大括号结束；SourceNavigationBridgeTest 与 SourceVerificationHelpTest 的记录 471 修复继续保留。
- 验证边界：仅做 GitHub 源码静态检查；未运行 Kotlin/Gradle/JUnit、第一层验证或 CI，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第一层仍 NOT VERIFIED；第二层未启动。
- 状态：DUPLICATE TOP-LEVEL TEST TAIL REMOVED; SOURCE REVIEWED; NOT COMPILED OR TESTED.

---

## 2026-12-22 — 第一层验证启动办法与触发确认规则

- 第一层专用工作流：`.github/workflows/legado-stage1-tests.yml`（ID `448736911`）。仅包含 `:integration-contract:test`、固定版本 Rhino artifact 与扩展源码校验、`:app:testDebugUnitTest`；第二层 Room/API 35/八大类验收不得混入。
- 已确认的启动办法：优先使用可用的 `workflow_dispatch`；没有 dispatch 操作时，复用历史成功路径——真实且必要的源码/回归测试改动命中工作流的 `on.push.paths` 后，提交并推送到 `main`，且提交信息不能带 `[skip ci]` / `[ci skip]`。必须是单次原子提交。
- 禁止空提交、无关改动、虚构测试或修改 workflow 来制造触发。纯文档提交不匹配 paths filter。若没有真实代码变更且没有 dispatch 工具，记录阻塞并保持 NOT STARTED。
- 触发后必须用精确提交 SHA + `event=push` 查询运行记录，并确认 workflow ID 448736911；旧提交的运行记录不得作为当前验证证据。
- 第一层 Run 551（`50948359072`，SHA `2fb88daa1072a956b894f5358ab906676b81fdc8`）已完成但失败：1,250 项测试中 6 项失败；Rhino artifact/12 个扩展源码校验及 App JVM 测试因 fail-fast 未执行。失败复核后确认 2 项是真正实现缺口（`@regex` 下一页规则未剥离前缀/未取捕获组；非法 nextTocUrl selector 错误分类），另 4 项是测试预期偏离固定上游（Java URL query-only 解析路径、BookChapterList 先排序后 URL 去重保留最后重复项）。
- 修复提交 `e9b60418f303ac1fe118c23c93fc771cf5b543ee`：统一同步/脚本目录解析的正则分页提取，使用上游 AnalyzeByRegex 捕获行语义；将 nextTocUrl 选择器语法错误分类为 UNSUPPORTED_RULE；将 URL/重复章节测试断言修正为固定上游 `NetworkUtils.getAbsoluteURL` 与 `BookChapterList.analyzeChapterList` 的实际顺序语义。
- 新第一层 Run 552（`50949610107`，workflow ID `448736911`，同 SHA `e9b60418f303ac1fe118c23c93fc771cf5b543ee`）已按精确 SHA + `event=push` 确认启动，目前仍在运行；尚未取得测试结果，不能标记通过。此 SHA 仅触发第一层，没有触发 Android debug 工作流；`android-build.yml` 已排除 `integration-contract/src/main/**` 与 `integration-contract/src/test/**`，文档提交也不会触发构建。第二层未启动。
- Android 误触发根因及修复：Android `paths-ignore` 原先漏排 Markdown；已在提交 `3ca1c4edb656aac6f045666a5babfa9d1e9306c1` 加入 `*.md` 与 `**/*.md`，保留 `workflow_dispatch`。文档及 workflow 修复提交均按精确 SHA 查询，未产生 push workflow run。

---

### 第三类专属编号 466｜第一层失败归因与目录分页修复

- 日期：2026-12-22；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；起始 main：602c44416eac48aa315e5245a71cd1f61b5cb691。
- Run 551 报告：1,250 项测试中 6 项失败。逐项读取 XML 测试报告，并对照固定上游 NetworkUtils.getAbsoluteURL、AnalyzeByRegex.getElements、BookChapterList.analyzeChapterList。
- 两项真实实现缺口：@regex:/legacy : 前缀未从 nextTocUrl 正则表达式剥离，且取值错误地使用整条匹配而非捕获组；非法 nextTocUrl CSS selector 的 PARSE 错误未在规则边界归类为 UNSUPPORTED_RULE。
- 四项过期测试预期：query-only URL 由固定上游 URL(baseURL, relativePath) 解析；?page=2 对应的实际路径与旧断言不同。目录合并遵循上游“按 source/reverse 顺序处理后再以 URL 做 LinkedHashSet 去重”，因此重复章节保留项和最终顺序与旧断言不同。没有为通过测试而改动生产 URL 解析/目录顺序。
- 修复提交 e9b60418f303ac1fe118c23c93fc771cf5b543ee：同步和脚本解析共用正则分页提取，使用 pinned AnalyzeByRegex 捕获行语义；nextTocUrl 选择器 PARSE 错误转换为 UNSUPPORTED_RULE；修正与 pinned 上游一致的 URL 和目录重复项测试预期。
- 完整审查边界：本次仅改 CssTocParser.kt 与对应两个测试文件；未改目录服务排序算法、缓存、Room、UI、Rhino Host 或第二层内容。
- 第一层 Run 552：50949610107，workflow ID 448736911，精确 SHA 为本记录修复提交；已启动，当前待结果。已确认该 SHA 只触发第一层，没有额外 Android debug run。第二层未启动。
- 状态：SOURCE FIX COMMITTED; PINNED-UPSTREAM TEST EXPECTATIONS CORRECTED; FIRST-LAYER RUN 552 IN PROGRESS; NOT YET VERIFIED.

---

### 第三类专属编号 461｜六项整体源码审查与第一/二层验证拆分

- 日期：2026-12-22；审查基线 main：143a91cf413de89e2d8b5bd10406e9a203b836b8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 用户确认的整体边界：第三类第 1–6 项必须作为一个整体完成源码审查、跨项缺口修复和合并；随后只执行一次第一层验证。Room KSP/schema 导出、API 35 Room instrumentation 等额外验证全部归第二层，不得作为第一层阻塞条件。
- 六项审查结论：
  1. 官方模型/无损序列化：复核 pinned 模型投影、原始 JSON 保留、导入/导出与 Room raw companion 路径；本轮未发现新增模型/序列化实现缺口。
  2. AnalyzeRule/AnalyzeUrl：按固定上游与 Phase 2 exclusions index 复核；未触发既有排除项的重开条件。现有选择器/规则能力仍有兼容矩阵明确列出的部分边界，不宣称完整书源语义已全部验收。
  3. Rhino/BaseSource/JS 生命周期：BaseSource 与 pinned 上游 blob 完全一致；复核完整 JsExtensions ABI、真实 BookSource 绑定、导航 wrapper 和 source scope 生命周期。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。
  4. 搜索/详情/目录/正文链：复核统一 SourceReadingEngine、共享 gateway/runtime、直达详情与初始目录响应复用、目录分页/URL 去重及阶段错误路径；记录 459 的 URL 身份语义修正仍与 pinned BookChapter/Room 主键一致。规则覆盖范围仍以兼容矩阵为准。
  5. 批量正文/token/持久化：复核 WebBook 批量分派、BatchContentContext、请求开始 token、BookHelp 单一缓存 owner、未回存章节单章回退与失效/释放路径；批量章节对象按上游 index 语义解析，重复 URL 仅作为异常/瞬态输入防御，不代表合法持久化目录允许同书重复 URL。
  6. Android 宿主接入：复核进程级唯一 factory/engine、导入/登录/SourceHelp/SourceConfig 复用宿主、WebBook 单章/批量正文接线、错误分类、章节 index 传递和续读/书签恢复；记录 460 的空标题上游默认值修复保留。
- 跨项结果：未发现需要新增生产代码改写的缺口；纠正兼容矩阵中“拒绝重复书源 URL”的过期描述，固定上游导入允许重复 URL 并按 DAO REPLACE 处理。批量上下文说明同步澄清重复 URL 只作防御性输入，不改变执行语义。
- 第一层唯一范围：`:integration-contract:test`、固定版本 Rhino artifact 与扩展源码校验、`:app:testDebugUnitTest`（包含受限 Rhino host 与第三类 app 单元回归）。六项一次性纳入同一个第一层工作流。
- 第二层范围：Room KSP/schema export、API 35 Room instrumentation，以及其余八大类完整验收；本轮不启动第二层。
- 工作流调整：原混合 workflow 已拆为第一层专用 workflow 与仅手动触发的第二层 Room workflow；第一层不再包含 Room KSP/schema/API 35 instrumentation。
- 验证状态：代码审查完成；回归源码仍未执行。当前 GitHub 连接没有 workflow_dispatch 启动动作，因此本轮不能声称第一层已运行或通过；第一层专用 workflow 已提供手动运行入口。未启动/取消 CI，未构建 APK，未访问服务器，未触碰原始 APK/原始数据。
- 状态：SIX-ITEM SOURCE REVIEW COMPLETE; FIRST-LAYER WORKFLOW SCOPED; FIRST-LAYER EXECUTION PENDING MANUAL DISPATCH; SECOND-LAYER CHECKS SEPARATED.

### 第三类专属编号 460｜第六项推进中的前置契约修复 — 空标题章节不得被宿主入口拒绝

- 日期：2026-12-22；起始 main HEAD：288564141a08fe78f9e375cae3ffd6d32c6ed28a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现来源：执行第三类第六项 Android 宿主接入审查时，回看统一引擎入口与 pinned BookChapter 模型，发现单章和批量 SourceReadingEngine 入口额外要求章节标题非空。
- 上游契约：固定 BookChapter.title 是非空类型 String，但默认值为 ""；上游模型没有把标题非空作为真实章节身份/正文请求前置条件。章节归属由 bookUrl、章节 url、卷标记及批量 index 约束。
- 修复：单章入口移除 chapter.title.isBlank() 拒绝条件；批量入口移除对应标题检查。保留书籍归属、章节 URL、非卷章节和批量 index 唯一性校验。SourceChapterContentService 原有单章/批量处理链可接收空标题，未增加第二套处理分支。
- 回归源码：SourceReadingEngineTest 新增空标题单章通过原生 loader 并返回正文的测试；SourceReadingEngineBatchContentTest 新增空标题章节进入批量 processor 的测试，同时保留现有错书、卷标题、重复 index 拒绝测试。
- 审查边界：复核两个引擎入口、正文 service 的标题回退/processor 路径和 pinned BookChapter 字段默认值；未改 UI、缓存 owner、持久化、Room schema、WebBook 或 PoC-3 fail-closed 门禁。源码审查完成，测试尚未执行。
- 第一层验证边界：用户已授权第一层验证，但现有 .github/workflows/legado-stage1-tests.yml 除第一层目标外还执行 Room KSP/schema export 与 API 35 Room instrumentation；按 AGENTS.md 边界，未获这两项额外检查授权前不得触发该整套 workflow。没有修改 workflow 或启动 CI。
- 状态：EMPTY-TITLE UPSTREAM CONTRACT FIX + SINGLE/BATCH REGRESSION SOURCES ADDED; CODE REVIEWED; FIRST-LAYER EXECUTION BLOCKED BY WORKFLOW SCOPE.

### 第三类专属编号 459｜第四项依赖复核 — 恢复与固定上游一致的 TOC URL 身份去重

- 日期：2026-12-22；承接记录 458；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 458 对上游 `LinkedHashSet<BookChapter>` 的解释有误。固定 `BookChapter.kt` 明确覆盖 `equals/hashCode`，仅以 `url` 判断相等；Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引。因此同一本书的 URL 本来就是章节身份的一部分，重复 URL 不是有效目录状态；`SourceTocService.distinctBy { it.url }` 与上游语义一致。
- 修正：撤销记录 458 引入的三处 `distinct()` 改动，恢复增量、分支及最终 TOC 合并按 URL 去重；恢复原跨页重复 URL 回归测试。下一页请求 URL 的 cycle/dedup 规则保持不变。
- 同步纠正记录 456/457 的问题描述：index + URL 传递和书签索引化仍作为跨 Activity 的稳定身份强化保留；但“合法目录可含同 URL 不同章节并因此发生书签覆盖”的前提不成立。记录 456 的重复 URL resolver 测试仅用于损坏/异常输入的 fail-closed 防御，不代表正常上游数据模型允许重复 URL。
- 结果：TOC URL 去重已回到 pinned upstream 行为；记录 458 的错误实现和测试预期已被纠正。没有修改 BookChapter 模型、Room 主键/索引、目录持久化或书签 UI。
- 验证边界：固定上游 `BookChapter.kt`、`BookChapterList.kt` 与 Room DAO 静态对照；源码和回归测试已复核，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：PINNED URL-IDENTITY DEDUPE CONFIRMED; INCORRECT RECORD-458 CHANGE REVERTED; SOURCE REGRESSION RESTORED, NOT RUN.
### 第三类专属编号 458｜第四项依赖复核 — TOC URL 去重与上游身份语义核对（已由 459 更正）

- 日期：2026-12-22；承接记录 457；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史判断：曾把上游 `LinkedHashSet<BookChapter>` 误读为按全部字段相等，因而暂时把本地 `distinctBy { it.url }` 改为 `distinct()` 并改写测试。
- 更正：固定上游 `BookChapter.kt` 覆盖 `equals/hashCode`，比较键实际就是 URL；Room 也以 `(url, bookUrl)` 为主键。因此本地 URL 去重本来与上游一致，记录 458 的实现变更不正确。
- 该错误变更已由记录 459 完整撤销；本条保留为审计轨迹，不作为实现成果或待办。
- 状态：SUPERSEDED BY RECORD 459; NO ACTIVE CODE CHANGE.
### 第三类专属编号 457｜第六项 — 修正续读索引回退条件并强化书签稳定身份

- 日期：2026-12-22；承接记录 456；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因一（续读）：`SourceChapterActivity.loadInitial()` 的索引回退分支误写为 `takeIf(String::isBlank)`。正常章节 URL 非空，因此分支永远不执行；缺少显式 index 的入口无法使用已保存的稳定章节序号。回退若不校验 URL，也可能把其他章节的旧 index 套用到当前章节。
- 修复一：仅当当前 `currentChapterUrl` 非空且与该书持久化阅读进度 URL 完全一致时，才读取保存的 index；显式 Intent index 始终优先。
- 书签身份强化：新书签键编码 chapterIndex + URL；管理页兼容旧三段键和新四段键，旧键仅在存储 index 匹配，或无 index 且完整目录确认 URL 唯一时接受。上游 BookChapter 本身以 URL（同书范围）作为身份，因此索引化是额外一致性/陈旧状态防护，不是修复“正常目录重复 URL”碰撞。
- 回归源码：覆盖续读 URL/index 回退门槛、复合书签身份、旧键唯一性兼容、完整目录门槛和管理页新旧键解码。源码已补，未运行。
- 验证边界：源码静态复核和回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：RESUME INDEX FALLBACK FIXED + INDEX-QUALIFIED BOOKMARK STATE; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 456｜第六项 — 阅读器宿主传递稳定章节身份，消除 URL-only 恢复歧义

- 日期：2026-12-22；承接记录 455；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceBookActivity → SourceChapterActivity 的部分入口只传 chapter URL，没有显式传递持久化章节 index；续读、书签和历史记录也只保存 URL，跨 Activity 恢复时无法验证索引与请求章节是否一致。
- 上游身份约束：固定 BookChapter 的 Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引；BookChapter.equals/hashCode 以 URL 为身份。因此正常上游目录不会在同一本书内产生重复 URL。resolver 对重复 URL 的 fail-closed 行为是防御损坏/异常输入，不是声称合法目录允许重复 URL。
- 修复：新增平台无关 `resolveChapterIdentity()`；有 index 时必须同时匹配 index + URL，URL-only 旧记录仅在唯一匹配时恢复。目录打开、续读、书签、阅读历史和目录恢复均传递可用 index；阅读进度、书签和新历史记录持久化 index。目录刷新后的当前章节定位按 index + URL 配对。
- 兼容：旧进度/历史/书签仍可按唯一 URL 恢复；异常或无法唯一定位的记录不再静默选择第一项。未改变 Legado 上游规则、Room schema、缓存 owner、阅读器布局或分页行为。
- 回归源码：ChapterIdentityResolutionTest 覆盖精确 index+URL、URL-only 唯一匹配、过期 index 和异常重复 URL 防御、卷标题排除；Activity 契约测试锁定 index 传递。源码已补，未运行。
- 验证边界：静态调用链复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：STABLE CHAPTER IDENTITY PROPAGATION + DEFENSIVE AMBIGUOUS-URL FAIL-CLOSED; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 455｜第六项 — 原生正文路径统一由 Legado BookHelp 持有缓存

- 日期：2026-12-22；承接记录 454；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 453 接入 WebBook.getContentAwait 后，SourceChapterContentService 仍先读取并在成功后写入独立 ChapterContentCache。该 12 小时辅助缓存没有 BookHelp 的 save token/version fence，会在有效期内遮蔽 WebBook/BookHelp 的缓存版本与刷新结果，形成两个正文缓存 owner。
- 修复：当 BookContentProcessor 声明 supportsNativeSingleChapter 时，跳过辅助 ChapterContentCache 的 get/put；生产正文缓存、token、版本隔离与持久化继续完全由 pinned WebBook/BookHelp 管理。非 native/contract fallback 路径保留原辅助缓存行为。
- 回归源码：新增 native loader 与辅助缓存隔离契约，注入伪造的陈旧缓存，锁定 native loader 必须执行且辅助缓存 get/put 均不得调用。源码已补，未运行。
- 范围边界：只消除 native 单章路径的双缓存 owner，不改变 WebBook/BookHelp、批量 token、Room schema、图片锚点转换或 fallback cache 行为；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：静态源码复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER CACHE OWNER UNIFIED + STALE AUXILIARY CACHE REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 454｜第六项 — 原生正文异常保留引擎错误分类

- 日期：2026-12-22；承接记录 453；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：生产 LegadoBookContentProcessor 的单章、批量与最终 ContentProcessor 边界均把所有非取消 Exception 映射为 PARSE；pinned WebBook/AnalyzeUrl 通过包装异常传出的 RhinoHostFailure、网络 IO、规则超时、正文空结果和不支持能力因此丢失原始语义。
- 修复：增加统一异常链解包器，先保留父协程取消控制流，再恢复 RhinoHostFailure 原始 EngineErrorCode；规则超时映射 RULE_TIMEOUT、ContentEmptyException 映射 NOT_FOUND、UnsupportedOperationException 映射 UNSUPPORTED_RULE、IOException 映射 NETWORK，其余未知异常仍为 PARSE。单章、批量和 ContentProcessor 三个生产边界共用同一映射函数。
- 回归源码：覆盖 AnalyzeUrlInitializationException 包裹的 RhinoHostFailure、规则超时、空正文、不支持能力、普通解析错误和嵌套协程取消身份。源码已补，未运行。
- 范围边界：只修复第三类第六项宿主错误分类，不开放 nested AJAX/WebView 门禁，不修改第二类阅读器、不修改请求/缓存 owner、Room schema、workflow 或原始 APK/数据。
- 验证边界：仅静态源码复查与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：TYPED LEGADO CONTENT ERROR PROPAGATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 453｜第六项 — 单章正文接入 pinned Legado WebBook 原生执行链

- 日期：2026-12-22；承接记录 452；起始 main HEAD：c5c38d74fc39fc00b2daa1bc1cb7a11123582fd7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因闭合：阅读器单章正文此前由 SourceChapterContentService 自行请求并运行受限 CSS parser，随后才把已提取文本交给 ContentProcessor；生产服务没有调用 pinned WebBook.getContentAwait(BookSource, Book, BookChapter)，因此普通源 AnalyzeUrl/webJs/sourceRegex、JS 源 JsSourceBook 分派及原生 BookHelp token/cache/save 生命周期没有进入阅读器正文路径。
- 实现：BookContentProcessor 增加可选原生单章 loader 契约；生产 LegadoBookContentProcessor 从 Room 解析真实 Book、完整 BookSource JSON，并按章节 index + URL 唯一解析 BookChapter，再调用 WebBook.getContentAwait(..., needSave=true)。pinned WebBook 继续拥有请求/规则/登录/JS 源分派与 BookHelp 持久化 token，不复制第二套请求或缓存 owner。
- 正文适配：将 WebBook 返回的已格式化 HTML/文本通过共享 HTML 清理器转换为章节纯文本与 UTF-16 图片锚点，再交给现有 Legado ContentProcessor 执行标题、替换规则与段落处理；缓存中的原生 HTML 与既有纯文本缓存均经过同一转换/图片锚点恢复路径。单章处理也改为按 index + URL 唯一匹配持久化章节，避免同 URL 多章节误绑。
- 回归源码：新增 SourceChapterContentService 原生单章路径回归（断言不再调用 CSS HTTP gateway、图片 URL/偏移保留）；新增生产组合契约回归，锁定 WebBook 委托、needSave=true、精确章节身份与 service 路由。
- 范围边界：第三类第六项仅关闭引擎宿主到 pinned Legado 单章正文执行链的断点；不改第二类阅读器分页/布局，不开放 PoC-3 未批准的 nested AJAX/WebView 宿主能力，不改批量正文入口或 Room schema，不触碰原始 APK/原始数据。
- 验证边界：仅完成源码/上游静态对照与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER WEBBOOK PATH + HTML/IMAGE-ANCHOR ADAPTER + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 452｜第六项 — 阅读器正文服务尚未接入 pinned Legado 原生单章执行链

- 日期：2026-12-22；承接记录 451；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链证据：SourceChapterActivity.loadChapterAt()/loadInitial() 调用 ReadingEngine.chapterContent；SourceReadingEngine 将请求交给 SourceChapterContentService.load；该服务自行通过 SourceHttpGateway 拉取分页响应，再由 CssChapterContentParser.parseWithScripts 解析，最后才调用 LegadoBookContentProcessor.process。LegadoBookContentProcessor.process 只对已取得的 rawContent 调用 pinned ContentProcessor 做标题/正文替换，不负责原生请求与规则执行。
- 与上游差异：固定上游 WebBook.getContentAwait(BookSource, Book, BookChapter, ...) 自己执行 AnalyzeUrl、contentRule.webJs/sourceRegex、登录检查、普通源 BookContent.analyzeContent 与 JS 源 JsSourceBook.getContentAwait，并管理 BookHelp 正文缓存/token。当前服务没有调用该入口。当前 CssChapterContentParser.parseWithScripts 明确拒绝 webJs、sourceRegex、subContent、imageDecode、payAction、callBackJs、contentBatch 等字段；MainJsSourceGuard 又在单章正文服务入口拒绝 mainJs 纯 JS 书源。因此当前链路只是受限规则子集，不等同完整 Legado 单章正文执行。
- 影响：普通 CSS/JSON/脚本规则中已支持的子集仍可经当前引擎工作；依赖上述原生字段、WebView/图片解码/支付回调或 mainJs 的书源会返回 UNSUPPORTED_RULE/解析失败，不能宣称完整书源兼容或真正接通 Legado 原生正文引擎。
- 处理决策：本轮未做表面绕过，也未将 rawContent processor 直接替换成 WebBook 调用。要安全接入，必须先设计 Android 侧 source-aware native content loader/执行接口，让持久化 Book、BookSource、BookChapter、AnalyzeUrl transport、登录/Cookie/脚本 runtime、BookHelp cache token 与阅读器图片锚点/分页返回形成同一调用链；并保证批量正文与单章回退语义一致。仅在 parser 中删掉拒绝字段或放开 MainJsSourceGuard 会造成能力虚报，禁止这样处理。
- 下一步：第六项继续以“原生正文调用链接合”为阻塞主线，先完成 loader 接口与生命周期/缓存/图片锚点契约设计，再追到实际生产代码实现并补回归；不启动验证。
- 验证边界：仅完成 GitHub 当前 main 与固定上游源码静态调用链审查及文档登记；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：CONFIRMED NATIVE SINGLE-CHAPTER EXECUTION GAP; DOCUMENTED AS OPEN BLOCKER; NO PRODUCTION FIX CLAIMED; NOT RUN.

### 第三类专属编号 451｜第六项 — Legado SourceHelp/SourceConfig 仍持有旁路目录实例

- 日期：2026-12-22；承接记录 450；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：在统一在线导入与 Login UI 后，继续检索生产目录实例构造点，发现 pinned Legado 的 SourceHelp 与 SourceConfig 两个进程级 helper 仍各自 lazy 创建 FileBookSourceCatalog(appCtx)。它们最终访问同一 Room BookSource DAO，因此没有第二份持久化数据；但来源查找、删除/启停、评分清理等仍绕过 BadcatRuntimeBootstrap 持有的目录对象，单例目录契约尚未覆盖全部 Legado helper。
- 修复：SourceHelp 与 SourceConfig 均改为延迟获取 BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()；保留原有 runBlocking/IO、Room DAO、错误 fail-closed、删除后状态清理及 RSS DAO 行为，不改写入 owner 或数据格式。调用发生在宿主尚未初始化时，bootstrap.factory 会同步完成同一进程唯一宿主初始化；正常宿主路径则直接复用已安装实例。
- 回归源码：新增 BadcatReadingEngineFactoryNestedAjaxHostContractTest.legadoSourceHelpersBorrowTheApplicationHostCatalog，分别锁定两个 helper 从组合根取 catalog，且不再自行构造 FileBookSourceCatalog。
- 边界：仅统一 BookSource catalog 对象身份；不改 SourceHelp 的 RSS 独立 DAO、Cookie/JS 状态清理、规则执行、WebView/nested AJAX 能力或阅读器 UI。PoC-3 未批准能力继续 fail-closed。
- 验证边界：完成源码及文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：SOURCEHELP + SOURCECONFIG REUSE APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 450｜第六项 — 在线书源导入必须复用应用宿主目录实例

- 日期：2026-12-22；承接记录 449；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 449 已让在线导入 ViewModel 初始化并借用应用级引擎，但 OnLineImportActivity.importCatalog("bookSource") 仍自行创建新的 FileBookSourceCatalog(applicationContext) 执行 importJson。该 facade 最终写入同一 Room 数据库，因此没有第二份持久化数据；但它绕过组合根持有的 catalog 实例，令在线导入与目录/搜索共用宿主目录对象的契约不完整。
- 修复：书源在线导入改为 BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog().importJson(json)；保持导入确认交互、Room 写入 owner、错误映射和成功后跳转不变。替换规则导入仍使用独立的 FileReplaceRuleCatalog，不属于 BookSource catalog。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.onlineBookSourceImportReusesApplicationHostCatalog，锁定在线书源导入必须借用组合根 catalog，禁止重新构造 FileBookSourceCatalog。
- 范围边界：仅统一第三类书源导入的 catalog 实例；不改变第一类页面外观、第二类阅读器、不改变 Legado 规则语义、Room schema 或持久化 owner；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：只完成源码/回归契约与文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ONLINE BOOKSOURCE IMPORT REUSES APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 449｜第六项 — Login UI v2 Activity 仍绕过唯一宿主运行时

- 日期：2026-12-22；承接记录 448；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 448 已把 SourceCatalogActivity 的登录状态检查接到组合根的 SourceScriptRuntime，但独立的 SourceLoginUiV2Activity 仍自行创建 RhinoSourceScriptRuntime、CookieJar、脚本 KV/cache/local-file bridges，并另建 FileBookSourceCatalog。登录表单 render/action 因此仍与搜索/详情/目录/正文的真实宿主隔离；登录 UI 的 source.putLoginHeader、Cookie、JS cache/local files 与后续书源请求并非同一生命周期/运行时。
- 修复：Activity 改为从 BadcatRuntimeBootstrap.factory(applicationContext) 获取唯一 factory，再调用 factory.loginUiService() 和 factory.sourceCatalog().all()；删除页面私自组装 Rhino runtime 与 Cookie/脚本存储桥接。登录 UI state/form/login JSON 仍按原有 app-private preferences 保存，LoginSession store 继续使用同一持久化偏好后端。
- 真实调用链：SourceCatalogActivity → SourceLoginUiV2Activity → BadcatRuntimeBootstrap → 单一 BadcatReadingEngineFactory → 当前已安装 SourceScriptRuntime → LegadoSourceLoginUiV2Service.render/dispatchAction/checkLogin；同一 source catalog 用于 source lookup，登录脚本写入的 login headers/Cookie 与后续 Search/Detail/TOC/Content 共享生产 host。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog，断言 Activity 使用组合根 factory/service/catalog，且不再构造 RhinoSourceScriptRuntime 或独立 FileBookSourceCatalog。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：LOGIN UI V2 ACTIVITY REUSES PRODUCTION HOST + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 448｜第六项 — Android 宿主必须复用唯一 Legado 引擎运行时

- 日期：2026-12-22；承接记录 447；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`BadcatRuntimeBootstrap.ensure()` 虽在应用启动时创建引擎，但搜索、详情、目录、收藏、封面缓存、在线导入和加书架等生产入口又各自 `BadcatReadingEngineFactory(...).create()`。每次 create 都重新安装进程级 `AnalyzeUrlHttpRuntime`、替换 `BadcatReadingEngineRegistry` 与 Rhino task runtime；各页面和后台任务因此可能在同一进程中使用不同请求/脚本/Cookie 组合根。SourceCatalogActivity 还单独构造 Login UI Rhino runtime 与 BookSourceCatalog，未复用引擎当前的源上下文。
- 修复：`BadcatRuntimeBootstrap` 改为进程级同步初始化并持有唯一 factory/engine；`BadcatReadingEngineFactory.create()` 幂等缓存唯一 `SourceReadingEngine`。搜索、详情、目录、收藏、封面加载、净化、在线导入和外部加书架入口统一借用 bootstrap；目录页复用同一 FileBookSourceCatalog。Login UI v2/checkLogin 改用组合根实际安装的同一个 SourceScriptRuntime。Search 与 TOC 服务共用同一个 InitialTocResponseStore。引擎仍由应用进程持有，Activity 销毁不再隐式替换或退休共享运行时。
- 真实调用链：应用启动/冷启动任务 → BadcatRuntimeBootstrap → BadcatReadingEngineFactory → 单一 SourceReadingEngine → 共享 SourceHttpGateway/SourceScriptRuntime → Search/Detail/TOC/Content services；在线导入、封面与登录检查借用同一宿主运行时。引擎内部 search→detail→TOC→chapter 的既有 SourceReadingEngineTest 继续作为数据链回归。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定工厂幂等、宿主单例、全部生产入口不再直接构造 factory、Login UI 共用脚本 runtime 及四阶段服务共享 gateway/runtime；新增 BadcatRuntimeHostAndroidTest，使用真实 Application Context 验证 factory、engine 与全局 Registry 的对象身份一致。源码已补，NOT RUN。
- 范围边界：只关闭 Android 宿主组合根与引擎生命周期断裂；不改第一类 UI 外观、不改第二类阅读器分页/排版、不改变 pinned Legado 规则语义。PoC-3 中仍受门禁约束的 nested WebView/相关能力继续 fail-closed，不因宿主单例化而开放。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第 1–5 项此前回归源码的 NOT RUN 状态不变。
- 状态：PROCESS-SCOPED HOST COMPOSITION + IDEMPOTENT ENGINE + SHARED LOGIN SCRIPT RUNTIME + HOST REGRESSION SOURCES ADDED; NOT RUN.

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

### 第三类专属编号 440｜第五项 — 修复阅读器滚动批量预取的候选预留丢失

- 日期：2026-12-22；承接记录 439；起始 main HEAD：0e8f896618f09dcdbb262577819d3b73e4dcd7d3；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器每次成功加载章节后，会继续预取后续最多 8 章。原实现先把候选 index 写入 scheduled 集合，再判断候选是否达到 2 章；当上一批 8 章已经预留，向前翻一章时通常只剩一个新尾章，该尾章被提前标记后又因不足 2 章退出，下一次翻章便永久跳过它。批量调用失败或 executor 拒绝时，已预留 index 也不会释放，导致后续无法重试。
- 修复：在同一集合锁内先排除已预留章节，再选取最多 8 个新候选；不足 2 章时不登记任何 index，使尾章可与下一章组成后续批次。只有成功预留后才入队；批量返回失败/任务异常或 executor 拒绝时释放预留，成功批量结果（包括书源不支持批量时的全量缺章结果）保留完成标记，避免重复请求。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定先过滤已预留章节、最小批量阈值不污染集合、失败/拒绝释放预留及既有缺章兜底。源码已补，未运行。
- 边界：不改变每批最多 8 章、批量返回缺章语义、单章兜底身份校验、书源规则执行顺序、阅读器 UI 或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ROLLING BATCH PREFETCH RESERVATION FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 439｜第五项 — Legado 批量正文接入阅读器缓存读取链

- 日期：2026-12-22；承接记录 438；起始 main HEAD：948b4de81a4b57c2b35c0c5211d157a469b0aad1；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已确认断链：`WebBook/BookContent → BatchContentContext → BookHelp.saveContent` 将批量正文持久化到 Legado 书籍目录；坏坏猫阅读器通过 `SourceChapterContentService → ChapterContentCache → FileChapterContentCache` 读取另一套缓存。此前两者没有消费桥接。
- 修复：`BookHelp.contentLastModified(book, chapter)` 在当前缓存 fence 下读取正文文件的实际修改时间；`FileChapterContentCache.get` 同时检查 Legado 持久化 Book/BookChapter 身份，按 sourceId、bookUrl、chapterUrl 匹配并读取 BookHelp 正文。由于当前缓存接口只传 chapterUrl，而 Legado 目录允许多个章节共用 URL，重复 URL 时整个 URL 缓存读取 fail-closed（包括普通文件缓存），唯一匹配的非卷章节才允许接入批量正文（`singleOrNull`），避免把任一章节缓存误认成另一章。仅当 Legado 正文文件比阅读器文件缓存的提交时间更新时，才把它作为 rawContent 返回，让既有 `SourceChapterContentService.cachedResult()` 继续走原有 `BookContentProcessor`，保留当前规则处理与图片锚点重建路径。旧的 Legado 缓存不会覆盖较新的阅读器缓存；没有唯一 Legado 正文时保留原文件缓存与网络兜底。
- 阅读器生产调用：`SourceChapterActivity` 在目录就绪及成功翻章后异步预取后续最多 8 个非卷章节，调用 `engine.batchChapterContent`；只对部分成功后返回的缺章执行单章兜底。全量缺章视为无可用批量结果，不额外触发多章普通网络请求。已接通真实 reader → engine → Legado batch processor → BookHelp persistence → FileChapterContentCache read-through → ContentProcessor 展示链。
- 回归源码：新增 `LegadoBatchContentReaderCacheContractTest` 与 `SourceBookActivityBatchPrefetchContractTest`，覆盖缓存桥接、身份/歧义保护、时间比较、批量预取调用及部分缺章兜底。未运行。
- 边界：没有改变批量书源规则、token 生命周期、持久化写入所有权、阅读器 UI、单章请求行为、缓存格式或 TTL；未引入第二份 DAO/缓存目录。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH-TO-READER CACHE READ BRIDGE IMPLEMENTED; REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 438｜第五项 — 兜底章节与 Rhino 可变对象引用隔离

- 日期：2026-12-22；承接记录 437；起始 main HEAD：502a15c381e17f0a71d2d49c62ac364374688d8b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：普通源 `BookContent.analyzeContentBatch()` 与 JS 源 `JsSourceBook.getContentBatchAwait()` 都在 `finally` 中关闭批次上下文，随后调用 `missingChapters()` 返回单章兜底列表。批次章节对象同时暴露给 Rhino/JS；关闭上下文只阻止迟到的缓存回调，不会冻结已暴露的 `BookChapter` 引用。原实现虽然先恢复 `bookUrl/index`，但仍把原对象引用交给调用方；迟到异步回调仍可能在返回后修改身份字段或标题，进而污染 `LegadoBookContentProcessor` 的缺章索引映射及后续单章重试参数。
- 修复：继续恢复 DAO-backed 原对象的稳定 `bookUrl/index`，但 `missingChapters()` 现在按身份快照生成浅拷贝，并在拷贝时强制写入稳定身份字段。返回给单章兜底的对象不再与 Rhino 可见的原对象共享引用；其他章节元数据按收集时的值保留。
- 回归源码：新增 `missing chapter fallback is detached from late Rhino mutations`，覆盖关闭上下文、原对象身份字段已被污染、收集兜底后迟到回调再次修改原对象的场景；断言兜底对象引用独立且 bookUrl/index/title 不受后续修改影响。回归源码已补，未运行。
- 边界：仅浅拷贝兜底章节，不深拷贝章节内部数据；不改变批量书源函数签名、token 版本/所有权、缓存 owner、普通单章处理规则或 pinned 上游语义。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：DETACHED FALLBACK CHAPTER SNAPSHOT + LATE-MUTATION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 437｜第五项 — 固定书源可变章节对象的身份字段

- 日期：2026-12-22；承接记录 436；起始 main HEAD：58cf8f042b19e92546a5ad05683d5a329ba0c60b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：第 435 项只将 Rhino 可见 List 与内部 List 分离，但 List 元素仍是同一批 BookChapter 对象；该 pinned 数据类的 bookUrl/index 均为 var。AnalyzeRule.evalJS 将章节对象直接暴露给书源 JS。脚本修改某章 index 为另一章 index 后，原 resolveChapter 依据实时字段查找，可能把回调重绑定到错误章节；修改 bookUrl/index 也会污染 missingChapters，生产 processor 随后按返回 index 计算兜底集合，可能漏掉章节。
- 修复：在 BatchContentContext 创建时用 IdentityHashMap 按对象引用记录不可变 (bookUrl,index) 快照，并建立按快照 index 的 canonical 映射。原批次对象若身份字段被改动，对象回调和 URL 回调均 fail-closed；外部副本仅在字段与稳定身份匹配时接受。saved 状态和 token 查找使用快照 index。missingChapters 返回兜底前恢复原始 bookUrl/index，仅恢复身份字段，不改 title/url/tag 等可变元数据。
- 回归源码：新增 mutable chapter identity fields cannot rebind batch membership，分别修改脚本可见对象的 index 和 bookUrl，断言不会解析到同批另一章或外书，且兜底列表恢复原始身份字段。源码已补，未运行。
- 边界：不深拷贝 BookChapter，不改变其非身份元数据可变语义、URL 唯一性规则、token 版本算法、缓存 owner、普通/JS 源函数签名或 pinned 上游分派。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IMMUTABLE BATCH CHAPTER IDENTITY SNAPSHOT + RHINO MUTABLE-FIELD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 436｜第五项 — 所有正文缓存入口校验章节所属书籍

- 日期：2026-12-22；承接记录 435；起始 main HEAD：2e30f4c794bce173e54d6a5aa172b00623dd49f5；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BookHelp.contentSaveKey() 以传入 Book.bookUrl + BookChapter.index 生成缓存键，但 hasContent/getContent/saveContent/saveText/delContent/contentSaveToken 与 removeSameTitle/setRemoveSameTitle 均未一致校验 BookChapter.bookUrl。外书同 index 的章节对象可被绑定到当前 Book 的缓存键，进而误读、覆盖或删除当前书籍正文/去重标记；批量入口已有身份校验，但单章 WebBook/BookHelp 公共入口仍有缺口。
- 修复：新增统一 belongsToBook(book, chapter)；读操作对错配返回 null/false，写入与删除/去重操作 fail-closed，token 创建对错配抛出 IllegalArgumentException；两个 saveContent overload 在签发 token 前拒绝错配，避免产生无效租约。保留 BookChapter 的可变标题、URL 等模型语义，不改变缓存键格式与唯一 BookHelp 写入 owner。
- 回归源码：新增 Android 回归，以同 index/URL/title 的外书章节验证 token 创建、两种 saveContent、两种 getContent、hasContent、saveText、delContent 与去重标记均不能触碰当前书缓存；原书正文及 token 仍保持有效。源码已补，未运行。
- 边界：不改变目录批量分派、token version 算法、AtomicFile 提交、DAO 更新、EventBus、UI 或本地原始数据。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-CHAPTER CACHE IDENTITY GUARD + CROSS-BOOK COLLISION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 435｜第五项 — 隔离 Rhino 暴露的章节集合与内部批次快照

- 日期：2026-12-22；承接记录 434；起始 main HEAD：4f057d4f8005fb7b101061a5735b60d875adefa8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：AnalyzeRule.evalJS() 将 batchContext.chapters 直接绑定为 Rhino 脚本的 chapters。记录 434 虽复制了构造入参，但内部成员集合仍与该公开属性共用同一个 List；脚本通过 Java List 的 clear/remove 等方法可改变上下文成员，而 chaptersByUrl 与 request token Map 已在构造时建立，造成成员、URL 解析、missing fallback 与 token 身份集合分离。
- 修复：新增私有 batchChapters 作为内部成员快照；公开 chapters 改为独立浅拷贝，继续保留 Rhino 可见的 List 形态和同一批 BookChapter 对象引用。URL 索引、对象解析、成员判断、missingChapters 全部只读取内部快照；不深拷贝 BookChapter，不改变其标题/图片等可变元数据语义。
- 回归源码：新增 rhino exposed chapter list mutation cannot alter batch membership，模拟 AnalyzeRule 绑定值被脚本调用 clear()，断言内部 missingChapters 与 resolveChapter 仍保持原批次。源码已补，未运行。
- 边界：不改变 saveTokens、ContentSaveFence、BookHelp 唯一缓存 owner、书源批量函数签名、重复 URL/index 语义或 UI；JS 源函数收到的原始 chapters 参数不变。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RHINO-VISIBLE LIST DETACHED FROM INTERNAL BATCH MEMBERSHIP + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 434｜第五项 — 批量上下文固定章节与令牌集合快照

- 日期：2026-12-22；承接记录 433；起始 main HEAD b7e32370b000576e34c6c402665b1a3907f65530；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext 构造时 chaptersByUrl 已按传入章节列表建立快照，但公开 chapters 属性仍引用调用方原始 List；savedIndexes/missingChapters/belongsToBatch 后续继续读取该可变列表。调用方若传入 MutableList 并在请求期间清空/替换元素，目录映射、章节成员校验和缺失章节结果会彼此不一致。saveTokens 同样直接保留调用方 Map，外部清空可导致 close 漏释放已取得的 request lease。
- 修复：构造时分别复制 chapters 与 saveTokens；上下文从创建到 close 始终使用同一批章节成员快照和令牌所有权快照。对外保留只读 List/Map 使用形态，不改变构造参数名或批量行为。
- 回归源码：新增可变章节列表和可变令牌 Map 的外部清空回归，断言 missingChapters/resolveChapter 仍使用原批次，close 仍释放原 token。源码已补，未运行。
- 边界：仅固定 BatchContentContext 对调用方集合的所有权；不深拷贝 Book/BookSource/BookChapter 模型，不改变章节 index 身份、重复 URL 语义或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH CHAPTER/TOKEN COLLECTION SNAPSHOTS + MUTABLE INPUT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 433｜第五项 — 关闭后的有效章节回调必须被拒绝

- 日期：2026-12-22；承接记录 432；起始 main HEAD：ef1107fa79ce574284be3e3e4c8561c221e9dc6d；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 432 的关闭后回调测试使用了批次外章节；即使删除 `markSaved()` 的 `closed` guard，仍会被章节身份校验拒绝，无法独立证明关闭状态门禁。
- 补齐：新增独立回归，close 后对同一个有效批次章节调用 `markSaved()`，断言 `isSaved=false`、`savedCount=0`、`missingChapters` 仍包含该章节。
- 范围：仅测试源码；生产实现未改。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CLOSED-GUARD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 432｜第五项 — 批次 saved 状态必须绑定本批章节身份

- 日期：2026-12-22；承接记录 431；起始 main HEAD f9918803e6a85b27ae53300afb36c0c5ec6e84c6；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext.resolveChapter/saveContent 已按 bookUrl + 本书内 index 解析章节；但公开 markSaved() 和 isSaved() 仅按 index 读写 savedIndexes。外书同序号或本批次不存在的章节对象可被标记为已保存，导致本批次真实章节从 missingChapters 中消失，或外来对象被误报已保存。
- 修复：新增 belongsToBatch()，要求章节 bookUrl 属于当前 Book 且 index 确实存在于本批次；markSaved 对外书/未知章节及已关闭上下文的迟到标记 fail-closed，isSaved 对非本批章节始终返回 false。保留同书 URL 刷新按 index 识别的既有语义。
- 回归源码：覆盖外书同 index、同书但不在本批次的 index、正常本批章节，以及 close 后迟到 markSaved 不得改变状态。源码已补，未运行。
- 边界：仅收紧本地 BatchContentContext 状态账本；不改变 cacheContent 回存、token 生命周期、重复 URL 判定或 pinned WebBook 规则。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH SAVED-STATE BOOK/CHAPTER IDENTITY GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 431｜第五项 — 缓存租约入口再次绑定书籍与书源身份

- 日期：2026-12-22；承接记录 430；起始 main HEAD c0af7ec920548b7738702b64fe82ae18b9040177；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 428 已在公开 WebBook.getContentBatchAwait 校验 Book.origin == BookSource.bookSourceUrl；但 BatchContentContext.withRequestTokens/createWithTokens 是实际取得 request-start token 的独立入口，允许直接调用。其原有 guard 只校验 Book/BookChapter 归属，未校验 BookSource，故绕过 WebBook 时仍可为跨书源组合取得缓存租约。
- 修复：在 createWithTokens 获取任何 token 前，对非空批次要求 BookSource.bookSourceUrl 非空且与 Book.origin 精确相等；空批次仍不获取 token，既有空批次 no-op 行为保留。与 WebBook 公共入口及生产 LegadoBookContentProcessor 的身份契约保持一致。
- 回归源码：新增三种拒绝场景：BookSource URL 不匹配、BookSource URL 为空、Book.origin 不匹配；逐项断言 tokenFactory 调用次数为 0。源码已补，未运行。
- 上游边界：pinned WebBook 仍按原普通源/JS 源分派；此处闭合的是 Badcat 生产 processor 与 WebBook 已采用的持久化 Book/source 身份边界，不改变 pinned 正文规则或批量分派语义。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/BOOKSOURCE IDENTITY GATE + THREE CASES REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 430｜第五项 — 元数据 DAO 失败不得反转正文缓存提交

- 日期：2026-12-22；承接记录 429；起始 main HEAD 75e91ed30905efe181730391e666a72216c6d49f；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已知缺口：记录 419 将正文 AtomicFile/fence 提交与附属 Room 章节元数据更新分离，并在元数据异常时记录日志；但此前没有专门注入 DAO 异常的回归，无法锁定“正文已提交、DAO 失败仍返回成功且正文可读”的契约。
- 修复：将章节元数据写入委托给 BookHelp 内部可替换的 chapterMetadataUpdater；生产默认仍调用原 Room DAO，异常仍只记录，不改变正文文件提交结果。该注入点仅用于精准回归，不改变生产数据 owner。
- 回归源码：新增 Android instrumentation 回归，注入抛错的元数据 updater，断言 saveContent 返回成功、token 仍有效且正文可读；测试源码已补，未运行。
- 边界：不改变 DAO schema、正文 AtomicFile、缓存 token/fence、SAVE_CONTENT 事件或 pinned 上游正文格式。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：METADATA DAO FAILURE INJECTION + COMMITTED BODY READBACK REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 429｜第五项 — 缓存文件名快照与读取/删除操作原子化

- 日期：2026-12-22；承接记录 428；起始 main HEAD fe48ffac50e76dda8c0cc3d61a05c1dc8e929dd8；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：BookHelp.hasContent/getContent/delContent 原先先在 fence 锁外读取 contentSaveFileName，再分别检查、读取或删除文件。并发 saveText/章节标题变更可先提交新文件名映射，旧文件仍存在时，getContent 可能读回旧正文；delContent 也可能删除旧文件而遗漏新映射指向的文件。
- 修复：ContentSaveFence.withCurrentFileName 在同一同步临界区解析映射/回退文件名并执行操作回调；hasContent、无 token getContent、delContent 均使用该入口。delContent 内部 replace 在同一 monitor 上可重入，文件删除与映射失效保持原子；移除已无调用者的裸文件名快照 helper。
- 回归源码：新增并发回归，锁定文件名选择与操作回调期间 replace 必须等待，回调结束后才发布新映射。源码已补，未运行。
- 风险与边界：避免缓存文件名更新与非 token 读/删之间出现过期快照；token-backed getContent 原有临界区不变，不改变缓存文件名、格式或唯一 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：FILENAME SNAPSHOT + READ/DELETE OPERATION ATOMICITY + CONCURRENCY REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 428｜第五项 — WebBook 批量入口绑定书源与书籍归属

- 日期：2026-12-22；承接记录 427；起始 main HEAD 242a08c8b1ea996a05e09485c477ca384d2416cb；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：LegadoBookContentProcessor 已要求持久化 Book.origin == 请求 source.id；但公开 WebBook.getContentBatchAwait 只验证章节 bookUrl 属于 Book，没有验证 Book 本身是否属于传入 BookSource。直接调用该入口可将另一书源的 Book/章节交给当前 BookSource 的正文规则执行。
- 修复：WebBook 在普通源/JS 源分派前同时要求 bookSource.bookSourceUrl 非空且 book.origin 与之完全相等；空批次仍先返回 emptyList，不改变既有 no-op 语义。错误输入 fail-closed，不获取缓存 token、不执行书源脚本。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，验证 source identity guard 位于普通/JS 分派之前。源码已补，未运行。
- 上游边界：复用当前项目 LegadoBookContentProcessor 已有的 Book.origin/source.id 精确身份契约；不改变有效书源的规则、批量分派或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-TO-SOURCE IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 427｜第五项 — 缓存租约工厂独立校验章节归属

- 日期：2026-12-22；承接记录 426；起始 main HEAD efe0d63ab8d38d16ccd641db674cfcc19e60bf66；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 426 在公开 WebBook 入口增加了章节校验，但 BatchContentContext.withRequestTokens/createWithTokens 仍是实际 request-start cache lease 获取边界；普通/JS 批量内部入口或未来调用方可绕过 WebBook，直接为外书章节取得当前 Book 的 token。
- 修复：createWithTokens 在 tokenFactory 首次调用前验证 book.bookUrl 非空，并验证每个章节均属于该书、URL 非空且不是卷标题。保留现有重复 index 的去重 lease 语义（记录 413），不在该层擅自改变上下文测试/调用契约。
- 回归源码：新增跨书章节在 tokenFactory 调用次数为 0 时被拒绝的测试；NOT RUN。
- 约束：WebBook 仍负责公开入口拒绝重复 index；BatchContentContext token factory 负责最后一道书籍归属/正文行校验，避免缓存租约被错误书籍持有。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 426｜第五项 — WebBook 公共批量入口校验书籍归属与章节身份

- 日期：2026-12-22；承接记录 425；起始 main HEAD a9ff396f22c99426d9f5c23ad44f365e85850883；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：SourceChapterContentService.loadBatch 已拒绝跨书、空 URL、卷标题和重复 index；LegadoBookContentProcessor 也核对数据库章节归属。但 pinned WebBook.getContentBatchAwait 是公开的普通/JS 共用入口，空批次 guard 之后直接按源类型分派，未独立保护调用方。直接调用该入口可将跨书章节送入 BatchContentContext 并取得当前书籍的缓存 token。
- 修复：WebBook 在源类型分派前统一拒绝空 bookUrl、bookUrl 不匹配、空章节 URL、卷标题和重复 index；空列表仍保持无操作返回。两种书源类型共用同一入口约束，异常 fail-closed，不触碰缓存 token 或脚本执行。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定空批次和身份/唯一性 guard 均先于普通/JS 分派。测试源码已补，NOT RUN。
- 上游边界：保留 pinned WebBook 普通源/JS 源分派、规则执行、批次切片和 java.cacheContent 缓存 owner；不改 SourceChapterContentService 既有校验。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PUBLIC BATCH ENTRY BOOK/CHAPTER IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 425｜第五项 — 批量回存拒绝跨书籍同序号章节对象

- 日期：2026-12-22；承接记录 424；起始分支 main；起始 HEAD 87ae8caa3edeaf43e6a287802cc155540acfc012；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：JsExtensions.cacheContent() 解包 Rhino Wrapper 后，将章节对象传入 BatchContentContext.saveContent()；resolveChapter() 原先只按 index 查找当前批次章节。不同书籍都可能有相同 index，外来/过期章节对象因此可能被误绑定到当前书籍的章节并写入错误正文。
- 修复：章节对象必须先满足 identifier.bookUrl == book.bookUrl，候选章节也必须属于当前书籍，再按本书内 index 匹配。仍不比较 URL，以保留同一本书目录刷新后 URL 变化但章节 index 身份不变的既有语义。
- 回归源码：新增跨书籍同 index 对象必须拒绝的测试；新增同书籍同 index、URL 已变化的旧快照仍解析到当前批次章节的测试。未运行。
- 允许文件：app/src/main/java/io/legado/app/model/BatchContentContext.kt、app/src/test/java/io/legado/app/model/BatchContentContextTest.kt、第三类索引/任务登记/quick-start/完成清单/CI 摘要及 docs/audits/legado-model-runtime-boundary.md。
- 风险与边界：防止批量回调跨书籍串章；不改变 URL 字符串的唯一匹配规则、同书 index 身份、批量执行、token owner 或缓存文件格式。
- 退出条件：跨书对象拒绝；同书 URL 变化仍按 index 匹配；普通 URL 歧义/重复 URL 行为不变；生产 token owner 不变。
- 验证边界：只更新源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-OWNED CHAPTER OBJECT IDENTITY GUARD + TWO REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 424｜第五项 — 批量上下文令牌释放器与 Fence 所有权一致

- 日期：2026-12-22；承接记录 423；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 423 将 `BookHelp.releaseContentSaveToken()` 收紧为只接受 BookHelp 自己的 Fence 签发令牌；但 `BatchContentContext.createWithTokens()` 的测试注入点允许测试用 tokenFactory 构造假令牌，close 与构造失败回滚却仍硬编码调用 BookHelp 全局释放器。该全局 Fence 正确拒绝外来令牌，导致测试假令牌无法按测试预期释放。
- 修复：将 token releaser 与 token factory 一并注入批量上下文；生产默认仍绑定 `BookHelp::releaseContentSaveToken`，close 和 token 获取失败回滚共用同一个释放器。测试假令牌显式提供对应的测试释放器，不再借用生产 Fence 释放外来令牌。
- 回归源码：更新重复 index 单租约关闭与部分 token 获取失败回滚两项测试，显式验证测试释放器接收已创建令牌；生产默认释放路径保持不变。测试源码已补，未运行。
- 边界：仅修正批量上下文的令牌所有权注入一致性；不改变生产缓存 owner、请求 lease 语义、批量规则或 pinned 上游正文行为。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOKEN FACTORY/RELEASER OWNERSHIP ALIGNED; TEST FIXTURES USE THEIR OWN RELEASE OWNER; NOT RUN.

### 第三类专属编号 423｜第五项 — 跨 Fence 释放与读缓存回写权限收口

- 日期：2026-12-22；承接记录 422；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：记录 420 的 `release(token)` 先把 token 的 released 标志置位，再检查当前 fence 是否拥有该 token。若错误地由另一个 fence 收到该 token，会在未移除原 owner lease 的情况下永久撤销其有效性，造成活动租约泄漏。
- 根因二：`BookHelp.readContent()` 为 EPUB 修复/本地 EPUB 物化构造未登记的同 key/version token，再调用 key/version 写入重载；这条路径绕过了记录 420 的身份门禁。该路径是读缓存维护，不是请求 lease，必须与请求写入明确分开。
- 修复：释放前先验证 token 对象身份确属当前 fence，再执行 released CAS；token-backed 读取把原始 request token 传入 readContent 并通过 token 写门禁回写；无 token 的 read-through 维护写入改走专用方法，仅在该章节没有活动请求 lease 时允许。底层 key/version 写入函数收为 private，生产调用不再存在裸 key/version token 绕过路径。
- 回归源码：新增跨 fence 释放不得撤销 owner token、重建 token 释放不得改变其自身状态、活动请求期间维护写拒绝、无活动 lease 时维护写成功四项断言；保留同 key 并发 lease 与失效回归。测试源码已补，未运行。
- 上游边界：pinned BookHelp 的 readContent 对 EPUB 修复和本地 EPUB 缓存物化使用当前缓存版本写入；本次将其映射到本地 request-token/maintenance 两种所有权入口，不改变正文内容、文件名、缓存格式或唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-FENCE RELEASE OWNERSHIP + EXPLICIT READ-THROUGH WRITE AUTHORITY CLOSED; REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 422｜第五项 — SAVE_CONTENT 安全派发不得被单个监听器中断

- 日期：2026-12-22；承接记录 421；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 416 已防止监听器异常反转正文保存结果，但原 `EventBus.post()` 在第一个监听器抛异常时立即中止遍历；后续监听器（包括阅读界面刷新订阅者）收不到 SAVE_CONTENT。
- 修复：保留原 `post()` 的既有抛错语义，新增 `postSafely()` 对每个监听器独立派发并收集异常；BookHelp 的 SAVE_CONTENT 改用安全派发，逐个记录失败且不阻断后续订阅者。
- 回归源码：新增 EventBusTest，注册一个抛异常监听器和一个成功监听器，断言失败被收集且后者仍收到事件。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：OBSERVER-ISOLATED SAVE_CONTENT FAN-OUT + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 421｜第五项 — 批量上下文引用对跨线程 Java 回调安全发布

- 日期：2026-12-22；承接记录 420；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BatchContentContext` 本身对可变状态使用锁，但两个实际 owner（`AnalyzeRule.batchContext`、`JsSourceEngine.batchContext`）的引用字段不是 volatile。JS 书源/规则允许异步或并发 Java 回调；仅锁住 context 内部状态不能保证其他线程及时看见 owner 发布的 context，也不能保证关闭时 null/closed 引用的可见性。
- 修复：两个 owner 的 batchContext 引用均改为 `@Volatile`；上下文内部状态仍由原有锁保护，不改变执行 owner 或生命周期。
- 回归源码：新增反射契约测试，锁定两个 owner 的 JVM 字段均具备 volatile 修饰。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-THREAD BATCH CONTEXT REFERENCE VISIBILITY FIXED + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 420｜第五项 — 缓存令牌释放必须绑定原始租约身份

- 日期：2026-12-22；承接记录 419；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码审计发现：`ContentSaveFence` 只按 key 维护活动请求计数；`release(token)` 仅检查 token 自身的 AtomicBoolean，未验证 token 是否由该 fence 实际签发。若调用链误重建出相同 key/version 的 token，它可能错误扣减另一个并发请求的 lease，并让未持久化状态提前回收；token-aware 的 `isCurrent/writeIfCurrent` 也只校验版本，未校验租约归属。
- 修复：由 fence 在同一同步临界区签发并登记完整 `ContentSaveToken`；按对象身份保存活动 lease。释放、当前性判断和 token 写入都必须匹配原始 token 实例。伪造/重建 token 既不能写入，也不能释放其他请求的租约；同 key 并发请求仍各自独立释放。
- 回归源码：更新 `ContentSaveFenceInstrumentedTest` 使用 fence 签发的 token；新增重建 token 不得写入/释放真实请求 lease 的回归，并保留并发 lease、失效、幂等释放与持久化映射测试。测试源码已添加，未运行。
- 阶段边界：这是第三类第 5 项的本地 token 生命周期归属修复；不改变 pinned 正文规则、批量分发、缓存文件格式或 BookHelp 唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IDENTITY-BOUND TOKEN ISSUANCE/RELEASE/WRITE GATES + FORGED-TOKEN REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 419｜第五项 — 正文文件提交不再被章节元数据更新异常反转

- 日期：2026-12-22；承接记录 418；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BookHelp.saveContent()` 在同一个 cache-fence 写入闭包中先完成 AtomicFile 正文写入，再执行 Room `updateContentMetadata()`。若后者抛异常，`writeIfCurrent` 不会提交 filename 状态，外层把整次保存返回 false；磁盘正文可能已经落盘，批量流程却把章节认定为未保存并再次兜底。
- 修复：正文文件写入仍是 cache-fence 的提交条件；章节元数据更新改为独立的 best-effort 操作，异常单独记录，不反转已提交的正文保存结果。正文写入本身失败仍按原路径返回失败。
- 回归边界：现有 BookHelp 保存/缓存 instrumented regressions继续覆盖 token、写入与事件；本次元数据异常分支没有可注入 DAO 故障的专用测试，未将其记为已测试。源码静态检查已完成，Gradle/JUnit 未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BODY FILE COMMIT DECOUPLED FROM ANCILLARY ROOM METADATA FAILURE; NO DEDICATED DAO-FAILURE TEST; NOT RUN.

### 第三类专属编号 418｜第五项 — WebBook 批量入口对空章节统一无操作返回

- 日期：2026-12-22；承接记录 417；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链复核：生产 `LegadoBookContentProcessor.processBatch()` 已在入口短路空章节；但公开的 pinned `WebBook.getContentBatchAwait()` 仍先按源类型分派。JS 实现自行短路，普通源却先调用 `getContentRule()` 并检查批量规则，导致同一空输入在普通源/JS 源表现不同，空请求可能被误报为缺少批量规则。
- 修复：WebBook 统一在源类型分派前对空章节返回 `emptyList()`，保证空批次是无网络、无令牌、无规则求值的 no-op。
- 回归源码：扩展 `LegadoBookContentProcessorContractTest`，锁定空章节 guard 存在且先于 JS/普通源分派。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BATCH NO-OP NORMALIZED AT PINNED DISPATCH BOUNDARY + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 417｜第五项 — 空正文不得创建缓存映射或发布保存事件

- 日期：2026-12-22；承接记录 416；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `BookHelp.saveContent()` 发现上游在正文为空时立即返回；当前 bool 化实现虽跳过了文件写入，却仍让 `writeIfCurrent` 提交 filename 状态并返回 true，source-aware 重载还会发布 SAVE_CONTENT。批量上下文会过滤空白正文，但单章/其他调用路径仍可能因此形成“保存成功但没有正文文件”的假映射。
- 修复：两个 saveContent 重载均在 token 获取前拒绝空字符串；不登记请求 token、不写缓存、不发布事件，保持上游空正文语义。
- 回归源码：新增空正文保存回归，断言返回 false、缓存文件/读取均为空且 SAVE_CONTENT 事件未发布。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BODY SAVE REJECTED BEFORE TOKEN ACQUISITION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 416｜第五项 — SAVE_CONTENT 监听器异常不得反转已提交的正文保存结果

- 日期：2026-12-22；承接记录 415；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：当前 `EventBus.post()` 通过 CopyOnWriteArrayList 同步调用监听器且不隔离异常；source-aware `BookHelp.saveContent()` 在正文 AtomicFile 写入和缓存 fence 状态提交成功后发布 SAVE_CONTENT。若任一监听器抛出 RuntimeException，外层 catch 会把已持久化正文误报为 false，批量上下文因此不标记 savedIndexes，随后把已保存章节再次交给单章兜底。
- 修复：SAVE_CONTENT 事件发布单独捕获并记录监听器异常；返回值继续反映正文持久化是否成功，不再把观察者失败伪装成缓存写入失败。没有改变事件载荷、发布时机或缓存唯一 owner。
- 回归源码：新增批量上下文场景，故意注册抛异常的 SAVE_CONTENT 监听器，断言 saveContent 仍成功、章节被标记已保存且缓存正文可读取。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED SAVE RESULT DECOUPLED FROM OBSERVER FAILURE + BATCH REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 415｜第五项 — JS 批量运行配置源身份二次校验

- 日期：2026-12-22；承接记录 414；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：生产批量处理器先验证持久化 BookSource JSON 的 source id，再对 JS 源执行 JsSourceConfig.extract(mainJs) 重建批量运行配置；该提取器返回的是另一份 BookSource 对象。若 mainJs 内 config.bookSourceUrl 与已持久化 source id 不一致，处理器此前仍会把这份身份不同的配置交给 WebBook/JS runtime，造成跨源请求上下文与限流身份偏移。
- 修复：在 JS 配置提取后、批量能力判断和 WebBook 分发前，再校验 executionSource.getKey() 与当前 source.id 一致；不一致时以 INVALID_SOURCE fail-closed，不启动批量规则。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定 JS 运行配置重建后必须进行 source identity 二次校验。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REBUILT JS CONFIG SOURCE IDENTITY REVALIDATION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 414｜第五项 — 释放后的缓存令牌失权与旧版本读取隔离

- 日期：2026-12-22；承接记录 413；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：412 虽然释放活动请求计数，但已释放的 ContentSaveToken 仍可通过原版本号调用 BookHelp.saveContent；此外 token 读取路径只检查 key/folder，没有在缓存读取临界区验证 token 版本，旧请求可能读到缓存清理/失效后由新请求写入的正文。
- 修复：ContentSaveFence 增加 token-aware write gate 与 isCurrent 检查；released token 无法再写入或被认定为当前请求。BookHelp 的 token 读取在同一 exclusive 临界区验证租约状态与版本，再读取对应缓存，避免失效后旧 token 读到新版本正文。普通无 token 缓存读取保持原语义。
- 回归源码：新增已释放 token 不可读/不可写，以及旧 token 不可读取新租约写入内容的 Android 集成回归。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RELEASED TOKEN AUTHORITY REVOKED + STALE TOKEN READ ISOLATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 413｜第五项 — 批次请求令牌创建去重与异常回滚

- 日期：2026-12-22；承接记录 412；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：普通源与 JS 源批量入口均通过章节 index 映射创建令牌。若批次章节含重复 index，后创建的 token 会覆盖先创建的 token，但两个都已登记为活动请求，覆盖的 token 永远不会进入 BatchContentContext.close()；若映射构建或上下文初始化中途抛异常，已创建 token 也会因 finally 尚未建立而泄漏。
- 修复：BatchContentContext.withRequestTokens() 按上下文既有章节身份规则（BookChapter.index）每个 index 只创建一个令牌；工厂将令牌获取与上下文构造放入同一异常回滚范围，任一步失败均释放此前创建的所有令牌。普通源与 JS 源统一改走该工厂，保持唯一缓存写入 owner 与原有批量规则语义。
- 回归源码：新增重复 index 只创建/释放一个令牌、令牌获取中途失败释放已创建令牌的单元测试；新增同一 ContentSaveKey 两个并发请求分别释放、首个释放不得回收另一个活动请求状态的门禁测试。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH TOKEN ACQUISITION DEDUP + EXCEPTION ROLLBACK + SHARED-KEY LEASE REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 412｜第五项 — 请求令牌租约释放与未持久化状态回收

- 日期：2026-12-22；承接记录 411；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：411 将每个章节的请求开始 token 登记进进程级 `ContentSaveFence.states`，但请求结束后没有释放登记；单章缓存命中/空规则/卷标题提前返回、批量初始化或限流/脚本异常都会留下未持久化状态。JS 批量入口的日志也位于 finally 保护范围之外。
- 修复：`ContentSaveToken` 增加原子幂等释放标记，`ContentSaveFence` 以 key 计数活动请求；单章 `WebBook.getContentAwait` 在完整 try/finally 释放，普通与 JS 批次由 `BatchContentContext.close` 释放。普通/JS 批次将日志、规则初始化和限流等待纳入 close 保护。自动创建 token 的 `BookHelp.saveContent` 重载也在 finally 释放；显式传入的 token 仍由调用方所有。
- 回收规则：无活动请求且无持久化文件名的状态立即移除；成功写入的文件名映射保留以兼容章节改名/缓存读取；清空缓存时清除失效文件名，删除单章时不保留已删除文件名。目录迁移继续保留有效映射。
- 回归源码：新增幂等释放、未写入状态回收、成功持久化映射保留测试；更新 BookHelp 集成测试的 token 所有权清理。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST TOKEN LEASE RELEASE + UNPERSISTED STATE PRUNING + SINGLE/ORDINARY-BATCH/JS-BATCH FINALLY CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 411｜第五项 — 请求开始缓存令牌登记与失效/目录变更原子化

- 日期：2026-12-22；承接记录 410；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：记录 1432 的 first-write 状态物化只覆盖已经成功写入的章节；批次/单章请求开始时取得的 token 仅读取默认 state，没有登记 key。若请求取得 token 后、首次写入前执行删章或清缓存，失效表看不到该 key，旧回调仍可能写入。另有清缓存/迁移时先失效、再在锁外删除/移动目录的窗口；只读缓存查询也不应登记请求 key。带 `BookSource` 的保存重载还忽略了 source 并漏发 pinned `SAVE_CONTENT` 事件。
- 修复：新增 `ContentSaveFence.register()`，`contentSaveToken()` 在请求开始登记 key；只读 `readContent()` 通过非登记的 state 快照取版本。全局/单书 `clearCache` 与 `updateCacheFolder` 将失效和文件系统删除/移动包在同一 `exclusive` 临界区，阻止新 token 在中间窗口注册。source-aware `saveContent(bookSource,...)` 仅在写入被 fence 接受后发布 `EventBus.SAVE_CONTENT`，并保留上游异常记录/失败返回语义。
- 回归源码：扩展 `ContentSaveFenceInstrumentedTest` 覆盖首次写入前的单书/全局失效与 exclusive 并发登记；扩展 `BookHelpInstrumentedTest` 覆盖首次写入前清缓存拒写、只读 miss 不注册、成功保存才发布事件，以及旧 token 不重复发布。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST-START TOKEN REGISTRATION + ATOMIC CACHE INVALIDATION/MOVE + PINNED SAVE_CONTENT EVENT; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 410｜第五项 — 接通批量正文执行入口与缓存 token 持久化

- 日期：2026-12-22；承接第三类第四项记录 409；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `WebBook.getContentBatchAwait()`、普通源 `BookContent.analyzeContentBatch()`、JS 源 `JsSourceBook.getContentBatchAwait()` 与 `BatchContentContext` 已有实现，但当前引擎没有批量正文调用入口，生产 `LegadoBookContentProcessor` 也没有把持久化 Book/BookChapter 接入该调用链；批量规则和 token 持久化因此无法从统一引擎服务被调用。
- 修复：增加向后兼容的 `ReadingEngine.batchChapterContent()`，经 `SourceReadingEngine → SourceChapterContentService → BookContentProcessor.processBatch()` 到达生产处理器；处理器核对真实 Room Book/BookChapter 与原始 BookSource JSON，按 pinned `supportContentBatch()/contentBatchSize()` 分批调用 `WebBook.getContentBatchAwait()`，并仅返回未回存章节供普通单章流程兜底。JS 源先通过 pinned `JsSourceConfig` 解析 `config.maxBatchSize`，避免从原始导出 JSON 漏判 JS 批量配置。
- 持久化与生命周期：继续使用 pinned `BatchContentContext` 在批次开始时快照每章 `ContentSaveToken`，由既有 `BookHelp` 唯一写入正文缓存；删除/替换后的旧批次回调不能覆盖新内容。普通源与 JS 源的批次取消检查、限流预约均移入 `try/finally`，确保限流等待期间取消也会关闭批次上下文。
- 回归源码：新增 `SourceReadingEngineBatchContentTest`；扩展 `BatchContentContextTest`、`BookHelpInstrumentedTest` 与 `LegadoBookContentProcessorContractTest`。源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH ENGINE ENTRY + PINNED WEBBOOK DISPATCH + REQUEST-START CACHE TOKEN/PERSISTENCE + CANCELLATION-SAFE CONTEXT CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 399｜第四项 — 倒序目录偏好保留增量加载契约

- 日期：2026-12-22；承接记录 398；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 398 的三参数 `chapters()` 实现直接组合 detailService 与 tocService，绕开 `chaptersIncrementalWithFallback` 的既有生产入口；调用该重载时会丢失增量目录回调，且产生第二条详情到目录实现路径。
- 修复：将倒序偏好版本的 `chaptersIncrementalWithFallback` 加入接口兼容重载；SourceReadingEngine 的 `chapters(reverseBookToc)` 委托该增量入口，并由统一实现执行详情加载、目录加载、排序和 `onChapters` 回调。旧签名继续保留。
- 回归源码：新增两页/两章夹具，断言倒序结果、增量回调和 detail→TOC 请求顺序。
- 验证边界：源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 状态：REVERSE-TOC PREFERENCE REUSES INCREMENTAL DETAIL-TOC PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 398｜第四项 — 阅读器目录入口沿用 Book.reverseToc

- 日期：2026-12-22；承接记录 397；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：记录 397 已把详情页目录入口接入已持久化 Book 的 `ReadConfig.reverseToc`，但 `SourceChapterActivity.loadInitial()` 仍调用两参数 `engine.chapters(sourceId, bookUrl)`，默认目录方向可能与详情页/用户偏好不一致，影响阅读器目录导航及前后章顺序。
- 修复：ReadingEngine 增加三参数兼容重载，旧两参数 API 保留；SourceReadingEngine 将旧入口委托为默认正序，将新入口的偏好传入同一个 SourceTocService；SourceChapterActivity 在读取同源持久化 Book 后快照 `getReverseToc()`，并把值传给目录加载，复用该 Book 快照读取章节记录，避免重复 DAO 查询。
- 回归源码：新增 SourceReadingEngine 集成测试，使用两章 TOC 断言 reverseBookToc=true 后顺序反转；新增 Android Activity 契约测试，锁定同源 Book 偏好先读取、后传给 engine。
- 分类：主归属第三类第 4 项（引擎目录排序契约）；第二类仅消费该契约，不新增阅读器分页/排版行为。
- 验证边界：源码及回归已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：READER TOC ENTRY WIRED TO ENGINE BOOK PREFERENCE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 397｜第四项 — 对齐 Legado 双重目录排序与 Book.reverseToc

- 日期：2026-12-22；承接记录 396；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约：固定版 `BookChapterList.normalizeChapterOrder(chapters, reverseSourceOrder, reverseBookToc)` 先按 `chapterList` 的 `-` 前缀决定是否反转书源原始顺序，再按 `Book.readConfig.reverseToc` 决定最终目录方向；两者是独立开关，默认 `reverseToc=false`。
- 缺口：引擎目录服务只保留书源前缀标志，未把已持久化 Book 的 `ReadConfig.reverseToc` 传入；当用户启用倒序目录时，搜索→详情→目录链仍返回错误顺序，且可能提前发布尚未按最终偏好排序的分页片段。
- 修复：ReadingEngine 增加向后兼容的 `reverseBookToc=false` 参数；SourceBookActivity 在目录请求前读取同书源已持久化 Book 配置并传递；SourceReadingEngine 转发给 SourceTocService。服务按固定上游两步排序、URL 去重后重编号；任一排序开关要求反转时不发布错误顺序的中间目录，最终排序完成后统一回调。
- 回归源码：服务测试覆盖书源前缀有/无与 `reverseBookToc` 开/关的四种组合；Activity 契约测试锁定读取既有 Book 配置并在目录请求前传入。
- 验证边界：新增/更新生产源码和回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION ORDERING PARITY PATCH + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 396｜第四项 — 目录分页并发数接入 Legado 全局配置

- 日期：2026-12-22；承接记录 395；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList.analyzeChapterList()` 的多链接目录分支通过 `mapAsync(AppConfig.threadCount)` 调度；`FlowExtensions.mapAsync` 有界并发且按输入发射顺序收集结果。
- 缺口：`SourceTocService` 已有有界 semaphore 和稳定顺序合并，但 Android 生产组合根没有传入 `AppConfig.threadCount`，导致目录服务使用默认 4，与固定上游配置及正文服务不一致。
- 修复：`BadcatReadingEngineFactory` 显式注入 `AppConfig.threadCount.coerceAtLeast(1)`；保留服务构造器默认值以兼容平台中立调用方。新增生产组合根契约回归，锁定目录并发配置来源。
- 验证边界：只增加生产源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION CONCURRENCY CONFIGURATION WIRED + REGRESSION SOURCE ADDED; NOT RUN.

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
- 回归源码：新增过期缓存、首页面成功、并发分支中一个返回 HTTP 503 的回退测试，并增加重定向循环不回退的 fail-fast 回归。
- 状态：PRODUCTION CACHE-FALLBACK PARITY PATCH + REGRESSION SOURCE ADDED.

### 第三类专属编号 392｜第四项 — 保留 nextContentUrl 多链接正文页

- 日期：2026-12-22；承接记录 391；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookContent.analyzeContent()` 对 `nextContentUrl` 使用 `AnalyzeRule.getStringList(..., isUrl = true)`。返回一个 URL 时顺序翻页；返回多个 URL 时并发请求每个页面，并在这些分支页禁用再次提取下一页链接。当前解析器只保留单个标量 URL，导致多链接正文规则丢页。
- 修复：`ChapterContent` 增加向后兼容的 `nextPageUrls`；同步与脚本解析路径保留完整 URL 列表，并让旧 `nextPageUrl` 继续指向首个链接。正文服务对单链接保持原有递归分页；多链接按原列表顺序并发抓取、逐页解析且不递归跟随分支页链接。统一应用 20 页上限、请求/重定向 URL 循环检查，并按最终合并顺序累计正文与图片 UTF-16 偏移。
- 回归源码：新增解析器多链接列表测试及服务端到端多页抓取/顺序合并测试。测试源码已添加，未执行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK 或原始数据。不得将源码回归标记为已验证。
- 状态：PRODUCTION MULTI-URL CONTENT PAGINATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 391｜第四项 — 对齐 BookInfo 可选元数据字段异常容错

- 日期：2026-12-21；承接记录 390；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@41a6e04d8a5e49a0bba9612057812e2ff0c194d2`。
- 上游差异：固定版 `BookInfo.analyzeBookInfo()` 对 kind、wordCount、lastChapter、intro、coverUrl 的字段解析分别 try/catch，单个可选字段失败后继续提取其余元数据；name、author 与 tocUrl 不在这些容错分支内。当前 `CssBookInfoParser` 却在任意字段失败时终止整次详情解析。
- 修复：`parseWithScripts` 与同步 CSS 解析路径均按上游边界容忍可选元数据字段失败；除 `EngineResult.Failure` 外，也捕获可选字段抛出的普通异常；`CancellationException` 仍原样传播，name/author/tocUrl 的普通失败不被吞掉。封面 URL 解析失败按上游可选封面行为忽略，目录 URL 解析失败仍返回错误。
- 追加上游差异：固定版 `BookInfo` 在 tocUrl 规则缺失/空值时将 tocUrl 回退为 `baseUrl`；同步与脚本解析路径现均回退到 `response.finalUrl`。
- 回归源码：覆盖可选 kind 返回失败与抛异常后继续解析、取消异常传播、缺失 tocUrl 在同步/脚本路径回退最终响应 URL。
- 上游取消边界补齐：固定版每个可选字段 catch 后立即 `ensureActive()`；脚本解析路径现对普通异常和 `EngineResult.Failure` 都在吞掉可选字段错误前检查父 Job，避免最后一个可选字段失败时吞掉并发取消。新增“父 Job 已取消 + 可选字段抛普通异常”回归。
- 第一层验证（run #539，commit `58600c73458d3c1799a39bb3834564b3526bcd0c`）：integration-contract 测试通过；固定 Rhino artifact 恢复与哈希校验通过；Room KSP/schema 导出通过（数据库版本 11）。app JVM 单元测试仍在 `compileDebugKotlin` 阶段失败（350 条 Kotlin 编译错误，涉及既有 Android UI/Reader、XPath、Room facade、Rhino host 与资源依赖）；Android Room instrumentation 编译/运行因此跳过。第一层尚未闭合，未进入 8 大类完整验收、APK、设备或真实书源验收。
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

### 第三类专属编号 389｜第四项 — 详情失败时保留搜索候选目录地址与元数据

- 日期：2026-12-21；承接记录 388；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@24cf17b7a3fe4b5d438af08c5c388595e493fe8a`。
- 根因：详情请求失败时，`SourceBookActivity` 的目录请求只回退到持久化 SearchBook 的 `tocUrl`，忽略当前 Intent 已携带的搜索候选 `tocUrl`；若 SearchBook 写入失败或旧记录字段为空，目录会错误回退到 `bookUrl`。同一 fallback BookDetail 也优先读取可能陈旧的 SearchBook 字段，未完整保留当前搜索响应的作者、封面、简介、最新章节、状态、分类和字数。
- 修复：搜索候选字段先按非空值优先、SearchBook 作兜底合并；详情返回缺少目录地址时直接使用合并候选的 `tocUrl`。抽出纯数据映射 `BookCandidate.toCatalogFallbackBookDetail()`，详情失败时用当前候选构造完整 fallback BookDetail，并仅在候选没有目录地址时才回退到书籍 URL。
- 回归源码：新增映射测试覆盖搜索元数据全量保留及目录地址回退；扩展 Activity contract test 锁定 TOC 调用使用合并候选地址、fallback detail 使用同一候选。
- 验证边界：仅源码与回归测试变更；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION FALLBACK DATA-PATH FIX + REGRESSION SOURCE ADDED; NOT RUN.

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

### 第三类专属编号 381｜第三阶段 — 清理被替换引擎遗留的全局 Rhino 任务运行时

- 日期：2026-12-21；承接记录 380；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：工厂每次创建新引擎，但原先只在 runtime 为 Rhino 时更新全局 task runtime；切换到非 Rhino runtime 时旧 Rhino 实例未退休，任务脚本入口仍可能调用旧实例。
- 修复：registry setter 接受 nullable Rhino runtime；工厂每次创建引擎都写入当前 Rhino runtime 或 null，非 Rhino 时清除旧引用。
- 状态：生产源码已修复；仅静态调用链复核；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，nested AJAX/URL-option JS/bodyJs/WebView 仍 fail-closed。

### 第三类专属编号 380｜第三阶段 — 核对 BaseSource/JsExtensions 固定上游 ABI 并纠正第二类索引归属

- 日期：2026-12-21；承接记录 379；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 当前 `BaseSource.kt` 与固定上游逐行一致；`JsExtensions.kt` 抽取的 122 条函数签名全部匹配，差异仅为三个 nested-host caller 标记/宿主分派；没有发现需新增生产补丁的 helper ABI 缺口。
- 已纠正第三类索引中第二类阅读器/朗读/分页记录的错误归属，按原编号迁入第二类专属索引；保留第三类 Rhino/BaseSource 生命周期、AnalyzeRule/AnalyzeUrl 和 BookSource 模型记录。
- 已同步修正 Legado 兼容矩阵中 Search URL、HTTP transport 与 JavaScript 的过期状态。

### 第三类专属编号 379｜第三阶段 — 校正上游 concurrentRate 批量预约与阻塞限流状态

- 日期：2026-12-21；承接记录 378；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对范围：上游 `ConcurrentRateLimiter` 的挂起/阻塞等待、`BookContent.getContentBatch` 与 `JsSourceBook` 批量正文入口的批次预约，以及批次内部 `AnalyzeUrl`/JS HTTP 请求再次独立限流。
- 当前实现确认：Badcat 的 `LegadoConcurrentRateLimiter` 已实现可取消挂起等待与真实 `Thread.sleep` 阻塞等待；`SourceRequestRateLimiter.reserveBatch/reserveBatchBlocking` 与 `ConcurrentRateLimiter.getConcurrentRecord/getConcurrentRecordBlocking` 共用同一 source-key 记录；普通正文与 JS 书源批量入口均已调用批次预约；`SourceHttpGateway` 与 nested adapter 的每请求准入仍独立执行。故旧 §17.1 中“blocking path、batch-level reservation 尚未实现”的描述不成立。
- 回归补齐：现有 `LegadoConcurrentRateLimiterBlockingTest` 已覆盖阻塞准入、批次预约与 nested request 分别消费同一 source record；现有 `ConcurrentRateLimiterTest` 覆盖 BaseSource-facing suspend/blocking adapter。新增入口契约回归，锁定 `BookContent` 与 `JsSourceBook` 两个真实批量入口都调用批次预约，防止后续移除。
- 边界：本记录只关闭“批次预约/阻塞限流是否存在”的源码审计缺口，不代表相关测试已运行，也不代表 PoC-3 六项门禁通过；nested AJAX 生产组合根仍保持 fail-closed。没有改变生产限流算法，没有运行 Gradle/JUnit/编译/CI/APK/设备验证，没有修改 workflow、访问服务器或触碰原始 APK/数据。
- 状态：SOURCE CALL-CHAIN CONFIRMED + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 378｜第三阶段 — 保留 AnalyzeUrl 构造时原始 URL 的登录头判定

- 日期：2026-12-21；承接记录 377；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl` 构造器在 `initUrl()` 运行前，直接用原始 `mUrl` 执行 `isLoginHeaderSite(mUrl)`。nested host 先把 `{{...}}` 模板展开，再调用 adapter；虽然 source-bound headers 已按原始 URL 选择，但 `SourceRequestFactory` 仍从展开后的 URL 重新计算 `loginHeaderEligible`，login-session wrapper 因而可能按最终 URL 改写构造时的凭据资格。
- 修复：`LegadoJavaAjaxRequestAdapter.prepare` 增加独立 `loginHeaderCheckUrl`，传入 `LegadoUrlResolver.resolve`；nested host 将未展开的原始 `urlAndOptions` 一路传到 request factory。实际请求 URL 仍由模板和 URL-option js 正常解析，只有登录头资格固定使用上游构造时输入。
- 回归：新增双向测试：原始跨站 URL 经模板变为同站目标仍不得获得登录头；原始同站 URL 经 URL-option js 改写为跨站目标仍保留上游构造时的登录头资格。该语义与 pinned 上游一致，不做事后目的地址重判。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 377｜第三阶段 — 补齐 XML 已有声明时 bodyJs 的上游分支回归

- 日期：2026-12-21；承接记录 376；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：pinned `AnalyzeUrl.executeStrRequest()` 的 XML 分支不是“所有 XML 都跳过 bodyJs”，而是仅当 Content-Type 匹配 XML 且正文缺少 XML 声明时先补声明并返回；正文已经含 XML 声明时继续进入 `bodyJs` 分支。
- 补齐：新增回归，使用带 XML 声明的 XML 响应，断言 bodyJs evaluator 收到原始 XML 并执行；与记录 376 的“缺少声明则补声明并跳过 bodyJs”用例形成双向分支覆盖。
- 状态：TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 376｜第三阶段 — 对齐 AnalyzeUrl XML、binary type 与 webJs 忽略语义

- 日期：2026-12-21；承接记录 375；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：nested adapter 与 pinned `AnalyzeUrl` 的普通文本完成阶段存在三处差异：XML Content-Type 且正文缺少 XML 声明时，上游先补 XML 声明并跳过 bodyJs；`type != null` 的二进制分支在进入 WebView/bodyJs 处理前就返回；未启用 WebView 或二进制路径上的 webJs 是被忽略而非报错。本地 adapter 曾无条件执行/拒绝这些选项。
- 修复：复用 pinned `AppPattern.xmlContentTypeRegex`，在 bodyJs 前插入 XML 声明；binary type 不要求 bodyJs evaluator 且跳过 bodyJs/webJs；webJs 仅在实际启用的非 binary WebView 请求中保留，其他情况按上游忽略。真正需要执行的 URL-option js、bodyJs 与 WebView 仍受现有 evaluator/host 门禁约束。
- 回归：更新 webJs 无 WebView 时的普通 HTTP 结果测试；新增 binary type 忽略 bodyJs/webJs 与 XML 声明优先于 bodyJs 的回归。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 375｜第三阶段 — 嵌套 AnalyzeUrl WebView 保留上游默认页面超时

- 日期：2026-12-21；承接记录 374；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeUrl` 构造 `BackstageWebView` 时只传 URL、source key、headers、webJs 和 delay，不把 URL-option 的 HTTP read timeout 传给 WebView；`BackstageWebView` 因而使用自身 60 秒默认页面超时。本地 nested host 曾将 `prepared.request.timeoutMillis` 传入 WebView，导致短 HTTP read timeout 意外截断页面加载。
- 修复：GET 与 POST 两条 nested WebView 分支均移除该额外 timeout 参数，恢复 pinned 页面加载超时默认值；HTTP transport 的 URL-option timeout 仍只作用于对应 HTTP 请求。
- 回归：新增静态契约，确保 nested WebView 不把 AnalyzeUrl read timeout 透传为页面超时。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 374｜第三阶段 — 嵌套 AnalyzeUrl WebView 标签与 callTime 起点遵循上游

- 日期：2026-12-21；承接记录 373；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` WebView host 将 `BackstageWebView.tag` 传为 `BaseSource.getTag()`（书源名称），而 pinned `AnalyzeUrl` 传入 `source.getKey()`（书源 URL）；同时 host 在 source rate-limit admission 前记录 `callTime` 起点，导致限流等待被错误计入请求耗时。固定上游在限流准入和 Cookie 准备后才开始计时。
- 修复：GET WebView 与 POST/WebView 两条分支统一使用 `activeSource.getKey()`；为 adapter transport 增加 admission 后的 start callback，普通 HTTP、POST WebView 与二进制请求在限流通过后开始计时，GET WebView 在 admission 后、启动页面前开始计时。
- 回归：新增 callback 顺序测试（rate admission → timing start → HTTP execution）和静态 WebView source-key tag 契约测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 373｜第三阶段 — 嵌套 AnalyzeUrl 请求头遵循上游同站登录头边界

- 日期：2026-12-21；承接记录 372；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` host callback 原先无条件调用 source-bound `BaseSource.getHeaderMap(true)`。固定上游 `AnalyzeUrl` 在构造时按原始 `mUrl` 调用 `isLoginHeaderSite(mUrl)` 决定是否包含登录头；跨域请求不应携带来源站点登录凭据。仅依赖后续 transport 的 `loginHeaderEligible=false` 不够，因为凭据可能已经被提前放进显式 `sourceHeaders`。
- 修复：新增同站判定，复用 `NetworkUtils.getSubDomainOrNull`，以原始 `urlAndOptions` 为初始 URL、相对地址回退到传入 `baseUrl`，并保留上游未知域名 fail-open 语义；仅在判定允许时调用 `getHeaderMap(true)`，否则使用 `getHeaderMap(false)`。不以 URL-option JS 改写后的目标替代初始 URL，保持 pinned 构造时序。
- 回归：新增同站、相对地址、跨域、`@js:` 包装 URL 与未知域名策略测试。该修复只收紧 opt-in host 的凭据边界，不接通生产 `sourceAjaxHostCall`。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 372｜第三阶段 — 校正 BaseSource/JsExtensions 依赖审计中的过期状态

- 日期：2026-12-21；承接记录 371；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：`docs/audits/legado-model-runtime-boundary.md` 仍保留 1485–1488、1346–1366 时期的历史快照，文字称 SourceHelp、SourceVerificationHelp、ThemeConfig、OnLineImportActivity、BottomWebViewDialog、真实 BaseSource/BookSource、完整 JsExtensions ABI、BatchContentContext 类型以及 source/sourceApi 身份尚未迁移；这些描述已被 main 后续源码和记录覆盖，继续原样呈现会误导后续执行者重复迁移或错误回退。
- 当前源码复核：固定上游 BaseSource/BookSource/JsExtensions 已在 app 运行时层落地；SourceHelp 的 BookSource/RSS 目录与删除路径、SourceVerificationHelp 尝试状态及 Activity UI host、ThemeConfig JS 读取、legado/yuedu 在线导入分发和 BottomWebViewDialog host 均有当前实现。SourceLoginSession 保留真实 pinned BookSource；普通书源与纯 JS 书源遵循各自 pinned root identity；BatchContentContext 为真实类型，批量内容持久化/缓存 token 的阶段职责仍属于第三类第 5 项。
- 纠正：在模型边界审计中增加当前状态覆盖说明，并逐处标明旧段落是历史快照及其被后续记录取代的范围；同步 quick-start、第三类索引、总完成清单、第三类专属登记簿和 CI 摘要，防止再次按过期依赖清单重复开发。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX 与 nested URL-option JS/bodyJs/WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 371｜第三阶段 — 校正 PoC-3 Gate 4 请求策略覆盖映射

- 日期：2026-12-21；承接记录 370；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 静态复核发现：Gate 4 的审计映射只列出了 integration-contract 层的 `SourceRequestPolicyParityTest`，遗漏了 app 层已经存在的 `SourceRequestPolicyCompositionParityTest` 与 `BadcatReadingEngineFactoryNestedAjaxHostContractTest`；前者比较共享 `LegadoJavaAjaxRequestAdapter.prepare()` 在 raw client 与 login-session-wrapped client 下生成的请求，后者检查两个生产组合根都注入同一 adapter、普通/timeout-aware callback，并保持 `sourceAjaxHostCall` 未接线。
- 纠正：将两项现有测试加入 PoC-3 §21.6 Gate 4 覆盖映射，并修正 `SourceRequestPolicyParityTest` 中“组合根 parity 仍完全没有 app 层覆盖”的过时注释。
- 证据边界：现有组合根测试是静态接线契约，adapter parity 测试比较准备阶段请求对象；两者尚未在真实 Android factory 实例中观察完整请求流。因此这只是覆盖映射纠正和部分源码证据补齐，不代表 Gate 4 通过。
- 状态：SOURCE/AUDIT REVIEW + DOCUMENTATION CORRECTION; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 370｜第三阶段 — 锁定 persistent JS global 中同一 BaseSource wrapper 的真实复用

- 日期：2026-12-21；承接记录 369；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核 369 的 Rhino 集成测试时发现：第一次请求仍通过 java.ajax() 发起，虽然 mainJs 已把 java.getSource() 保存进 globalThis，但首次调用没有经过被保存的 wrapper；因此测试尚未证明两次请求确实使用同一个持久 JS wrapper。
- 修正测试：第一次和第二次请求均通过 globalThis.__retainedSourceWrapper.ajax(...)；host callback 同时记录底层 BaseSource 引用，并断言两次调用收到的是同一个对象，而两个 evaluation 的 Job、baseUrl、timeout 与 host callback 状态按各自调用动态更新。
- 本次只收紧 Rhino/runtime 回归证明，不改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。
### 第三类专属编号 369｜第三阶段 — 用真实持久 JS global 验证 BaseSource wrapper 跨 evaluation 重绑定

- 日期：2026-12-21；承接记录 368；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核记录 368 的 Java wrapper 测试后，补齐其未覆盖的 Rhino JS 包装层：单纯持有 Kotlin BaseSource 对象不能证明 persistent JS global 中的 NativeBaseSource wrapper 跨 evaluation 仍能正确路由。
- 新增 `persistentJsGlobalRetainsBaseSourceWrapperButUsesNextEvaluationHostCallbacks`，通过真实 `RhinoSourceScriptRuntime.evaluate`、pinned `JsSourceEngine.getSource()`、`NativeBaseSource` 和共享 `globalThis`：第一次 evaluation 把 JS wrapper 存入 globalThis；第二次保留同一 JS wrapper 发起 AJAX，并断言其使用第二次 evaluation 的 baseUrl、timeout、Job 与 host callback，而不是第一轮已退休闭包。
- 本次仅新增真实 Rhino/runtime 集成回归源码；未改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 368｜第三阶段 — 验证持久 JS wrapper 跨 evaluation 重新绑定当前调用状态

- 日期：2026-12-21；承接记录 367；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码生命周期复核确认：每个 source 的 `RhinoSourceLoginExtensions` 与 `SourceNavigationRuntimeState` 会跨 Rhino evaluation 复用；持久 JS global 可能继续持有前一次 evaluation 创建的 BaseSource wrapper。清理时 wrapper 必须变为 inert；下一次 evaluation 激活同一 source 状态后，旧 wrapper 应动态读取新 Job/transport callback，而不能重新调用已退休闭包。
- 新增 `retainedSourceWrapperRebindsToTheNextEvaluationWithoutCallingRetiredCallbacks`，覆盖首次调用、evaluation cleanup、旧 wrapper inert、第二次 evaluation 重新绑定、旧 wrapper 使用新 callback、旧 callback 不再触发，以及再次 cleanup 后重新 inert。
- 本次仅补充跨 evaluation 生命周期回归源码，未改变生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 367｜第三阶段 — 验证 source lock 持有者取消后的锁交接

- 日期：2026-12-21；承接记录 366；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核缺口：记录 366 的回归只覆盖等待者取消；未直接证明当前持锁动作被取消时，Mutex 会释放、排队调用能够接管，以及最后一个调用退出后 registry entry 会被回收。
- 回归补齐：新增 `cancellingLockOwnerReleasesMutexForWaiterAndReclaimsEntry`。先让 owner 持锁、waiter 排队，再取消 owner；断言 waiter 随后进入临界区、引用数降为 1，waiter 完成后 retained key 数归零。
- 边界：仅补充生命周期回归源码；未改变生产锁实现。测试、编译、CI、APK、设备验证均 NOT RUN；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。

### 第三类专属编号 366｜第三阶段 — 回收已结束书源的 Rhino source lock

- 日期：2026-12-21；承接记录 365；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime` 的 companion-object `sourceLocks` 是进程级 `ConcurrentHashMap<String, Mutex>`。evaluate、BaseSource 脚本、get/put 和 clear 都通过 `computeIfAbsent` 创建锁，但 source 删除/清理后从不移除键；书源反复导入、删除或更换时，已无调用者的 sourceId/Mutex 会永久留在进程内存中。
- 修复：改为进程级引用计数 `SourceMutexRegistry`。每个持锁或等待锁的调用在挂起前取得 lease，并在成功、异常或取消（包括等待锁时取消）时释放；只有最后一个持有者/等待者退出才移除该 sourceId。不同 source 仍使用独立 Mutex，所有 runtime 实例仍共享同一 registry，不改变原有 source 锁顺序。
- 回归：新增 `SourceMutexRegistryTest`，覆盖同源串行、等待者取消后引用回收、不同 source 并发、成功/异常退出后的条目清理。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 仍 fail-closed；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 365｜第三阶段 — 清理 SharedJsScope 测试中的已退役构造参数

- 日期：2026-12-21；承接记录 364；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 删除 RhinoSourceScriptRuntimeTest 中已退役的 `compatibilityScript` 命名参数，保持 CryptoScope owner 身份回归不变；此处仅登记测试源码修正，不登记测试执行或验证结果。

### 第三类专属编号 364｜第三阶段 — 移除 SharedJsScope 非上游 String 原型全局注入

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接记录 363。
- 对照固定上游 `SharedJsScope`，移除本地管理器对共享 jsLib、CryptoJS 和 fallback scope 的 `String.prototype.getBytes` 非上游注入，避免进程共享作用域向其他书源泄漏额外全局原型行为。
- 同步调整 AES Java 互操作回归与 Rhino 全局原型契约断言；本记录只登记源码/回归源码变化，不登记验证结果。

### 第三类专属编号 363｜第三阶段 — AnalyzeRule Scriptable content 使用 Rhino 顶层 scope 序列化

- 日期：2026-12-21；承接记录 362。
- 根因：`java.setContent(scriptableObject)` 的 JSON 序列化把当前对象自身误作 Rhino scope；遇到依赖全局内建对象/原型链的嵌套 JS 值时，可能与 pinned Rhino `AnalyzeRule` 的顶层 scope 行为不同。
- 修复：通过 `ScriptableObject.getTopLevelScope(value)` 取得真实顶层 scope，再调用 `NativeJSON.stringify`；保留 String、Map/Iterable/Array 和 null/error 分支。
- 回归：将现有 object-content 用例扩展为嵌套对象 JSONPath 读取，确保序列化结果进入真实 AnalyzeRule selector 链。
- 状态：SOURCE FIX + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 362｜第三阶段 — JS 本地文件路径越界访问收口

- 日期：2026-12-21；承接记录 361；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`InMemorySourceScriptLocalFileStore` 与生产 `FileSourceScriptLocalFileStore` 的通用路径解析把安全边界设为文件根目录的父目录，允许脚本通过 `../` 从 cache 根跨入同一应用私有目录下的兄弟目录（例如 shared_prefs）；这超出了 Legado cache-relative 文件 API 的文件根权限范围。
- 修复：新增统一 canonical-root 路径解析器，保留前导 `/` 表示相对文件根的既有行为，但要求规范化目标必须位于配置根目录自身或其子目录；内存实现与生产实现共用该检查。
- 回归：新增对 `../outside` 读写路径和生产路径解析器访问兄弟 `shared_prefs` 的拒绝用例，并锁定根目录与普通根内路径仍可解析。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；原始 APK/数据未访问，PoC-3 仍 NOT APPROVED。
### 第三类专属编号 361｜第三阶段 — SourceScriptArchiveSupport Android 原生解压路径回归

- 日期：2026-12-21；承接记录 360；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：现有原生归档 instrumentation 夹具覆盖 RAR/7z/ZIP 的 `readEntry` 与损坏归档错误，但没有通过生产 `FileSourceScriptLocalFileStore` 执行 `SourceScriptArchiveSupport.extract` 的 Android 解压回归；仅凭读条目不能证明应用私有文件写入路径闭合。
- 回归：扩展既有 `SourceScriptArchiveSupportFixtureTest`，在 Android instrumentation 环境生成 ZIP 输入，调用真实 `FileSourceScriptLocalFileStore` 与 `SourceScriptArchiveSupport.extract`，检查嵌套目录和解压文件内容，并在 finally 清理输入/输出。覆盖 native libarchive + Android 文件存储的实际解压调用链。
- 边界：这补齐 ZIP 的 Android 解压路径测试源码，不代表 RAR/7z 解压、API28/API35 ABI 矩阵或完整 PoC-3 已通过。
- 状态：ANDROID INSTRUMENTATION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。
### 第三类专属编号 360｜第三阶段 — BackstageWebView page-completion CookieStore 写回回归

- 日期：2026-12-21；承接记录 359。
- 根因：`BackstageWebView.HtmlWebViewClient/SnifferWebClient.onPageFinished` 已读取 Android platform CookieManager 并调用 `CookieStore.setCookie(tag, cookie)`，但这一真实页面生命周期写回链路此前只有静态代码审查，没有 Android E2E 回归。
- 回归：新增 `BackstageWebViewCookieSyncAndroidTest`，通过真实后台 WebView 加载带 HTTPS base URL 的 HTML，执行 `document.cookie` 写入，等待 page-completion 异步回调，再断言同一共享 CookieStore 可读到该 cookie；finally 清理平台 CookieManager 与持久/session jar。
- 剩余验证：测试源码已添加但未运行；跨多次导航、重定向和真实源登录流程的完整 roundtrip 仍需 API28/API35 设备验证。
- 状态：ANDROID E2E TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 359｜第三阶段 — WebView 请求局部取消回传失败，导航取消才静默终止

- 日期：2026-12-21；承接记录 358；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：rule WebView 的 `WebJsExtensions.request()` 已将请求挂到导航/Activity owner Job，但 catch 分支把所有 `CancellationException` 无条件重新抛出。单次请求的超时或局部取消会因此跳过 `CacheManager` 错误结果与 JS bridge failure callback，Promise 永久 pending；只有 owner Job 已取消才表示页面/导航生命周期结束，应抑制回调。
- 修复：新增 owner 状态判定。owner 已取消时仍原样传播取消并不触碰失效 WebView；owner 仍活动（或不存在）时，将局部取消消息写入结果缓存并通过既有 UI-thread `deliverResult(success=false)` 拒绝 Promise。
- 回归：新增父导航 Job/子请求 Job 分离用例，验证局部子 Job 取消不会被误判为导航取消、owner 取消会被识别；新增源码契约断言锁定局部取消错误回传分支。
- 上游边界：pinned `WebJsExtensions` 使用 Activity lifecycleScope 的 `Coroutine.async().onError` 回传错误；本地 rule-WebView 无 Activity 适配仍保留导航 owner 取消时不回调已回收 WebView 的生命周期保护。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 358｜第三阶段 — 全局 OkHttp RequestBody 默认 Content-Type 保留

- 日期：2026-12-21；承接记录 357。
- 根因：OkHttp 的 BridgeInterceptor 会在网络层把 `RequestBody.contentType()` 补成 `Content-Type` 请求头；共享 facade 在构造 SourceHttpRequest 时绕过 BridgeInterceptor，若调用者没有显式 header，只复制 Request.headers 会丢失 RequestBody 自带的 media type。
- 修复：global facade 优先使用显式 `Request.header("Content-Type")`，否则回退到 `Request.body.contentType()`，统一写入 DTO 的规范键。
- 回归：新增无显式 Content-Type 的 POST 用例，验证 body media type 和原始 body bytes 一并进入共享 transport。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 357｜第三阶段 — 全局 OkHttp 请求体 Content-Type 大小写兼容

- 日期：2026-12-21；承接记录 356。
- 根因：OkHttp `Headers` 查询对 header 名称大小写不敏感，但 `SourceHttpRequest.headers` 是大小写敏感 Map；共享 transport 的 raw body 分支按精确 `Content-Type` 键读取 media type。直接复制请求头会让调用者使用小写 `content-type` 时丢失请求体 media type。
- 修复：在 global HttpHelper facade 边界按 OkHttp 语义读取最终 Content-Type，并规范化为 DTO 约定的精确 `Content-Type` 键；其余 header 的原始键与顺序仍保留。
- 回归：将代理 POST 测试改为小写 `content-type` 输入，仍断言 transport 收到正确 media type 与原始 body bytes。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 356｜第三阶段 — 全局 HttpHelper 调用点接入共享 transport

- 日期：2026-12-21；承接记录 355；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：WebViewModel 与 BottomWebViewDialog 仍导入 pinned `okHttpClient/newCallResponse/newCallResponseBody`，但 Badcat 源码没有这些全局 helper 的定义；同时不能通过再建一个 OkHttpClient 来补符号，否则会产生第二套 CookieStore/TLS/代理/超时/Cronet owner。
- 修复：新增 `SharedOkHttpClientFacade`，通过 `AnalyzeUrlHttpRuntime.requestClient()` 与 `SharedHttpHelperAdapter` 提供当前真实调用点需要的 live Response/ResponseBody API；请求由 `SourceRequestFactory` 构造，支持代理配置、原始 body bytes、显式 CookieJar marker、默认 UA、全局请求跳过 source login header。新增 `getProxyClient` 兼容入口，空代理复用同一 facade，非空代理交由共享 SourceRequestClient 的 per-proxy client 缓存处理。
- 回归：新增 facade 单元测试，验证 Response/ResponseBody 所有权、header 合并、CookieJar marker、login header bypass、代理路由及原始 body。
- 边界：不新增 OkHttpClient、不创建第二个 CookieStore；当前只暴露仓库现有 WebView 调用点需要的 response/body API。manga 专用进度 client 仍单独登记，不伪称已实现。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 355｜第三阶段 — 更新 HTTP/JS 与 WebView Cookie 验收边界说明

- 日期：2026-12-21；承接记录 354。
- 审计纠偏：`BadcatSourceHttpGatewayFactory` 当前类注释已准确区分普通 SourceHttpGateway/静态 `java.ajax` 的 URL-option js/bodyJs 与另一个仍受 PoC-3 门禁控制的 nested `java.ajax` host bridge；不再把两条路径混为“全部不支持”。
- WebView 边界：`CookieManagerFacadeAndroidTest` 现覆盖 `CookieManager.applyToWebView` 向 Android platform CookieManager 导出 persistent/session cookies；它不等于 BackstageWebView page-completion 写回或真实页面 `document.cookie`/跨导航 roundtrip，后者仍待 Android E2E。
- 状态：AUDIT/DOCUMENTATION CORRECTED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 354｜第三阶段 — CookieStore 到 Android CookieManager 的 WebView 导出回归

- 日期：2026-12-21；承接记录 353。
- 根因：共享 CookieStore 已有持久/session 合并、源间同域共享、请求合并和 BackstageWebView page-completion 写回，但 pinned `CookieManager.applyToWebView(url)` 将 jar 内容导出到 Android platform CookieManager 的桥接缺少真实 instrumentation。
- 回归：扩展 `CookieManagerFacadeAndroidTest`，在 Android 主线程清理平台 CookieManager，向共享 jar 写入 persistent 与 session cookie，调用 pinned `applyToWebView`，flush 后验证平台 CookieManager 同时收到两类 cookie；finally 清理平台与 jar 状态。
- 剩余验证：这覆盖 platform CookieManager 导出，不等同于完整 WebView 页面加载/JS `document.cookie`/跨导航回写 E2E；该端到端链路仍未运行验证。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 353｜第三阶段 — 保留普通 WebView 导航 Job 的 BaseSource 上下文

- 日期：2026-12-21；承接记录 352；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BackstageWebView` 将挂起请求的 continuation `CoroutineContext` 传给 `withSourceNavigationContext`；该上下文通常包含普通 `Job`，但未必包含 `SuppressSourceNavigation`。旧条件只在存在抑制标记或额外 host callback 时创建 wrapper，普通上下文因此被丢弃，后续 BaseSource/JsExtensions helper 无法继承调用方取消与调度上下文。
- 修复：仅当上下文确为 `EmptyCoroutineContext` 且没有额外 host provider 时才返回原对象；任何非空导航上下文均使用 source-bound BaseSource wrapper，保留原 source identity 与既有导航策略。
- 回归：新增无抑制标记的 `Dispatchers.IO + Job` 用例，验证 wrapper identity、完整 context/Job 保留及 Job 取消状态可见。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 352｜第三阶段 — SharedPreferences 登录会话持久化与源隔离回归补齐

- 日期：2026-12-21；承接记录 351。
- 根因：现有 `SourceLoginSessionTest` 已覆盖内存 store 的跨源隔离、登录头优先级、跨站排除、流式响应、AES 固定向量和 clearSource；但 SharedPreferences 持久 store 在重新创建 store/进程边界后的读回与源隔离缺少 Android instrumentation 回归。
- 修复/回归：新增 `SharedPreferencesSourceLoginSessionStoreTest`，验证 header JSON 持久化、loginInfo AES 密文与 encrypted 标志、重新创建 store 后读回、clearSource 只清理目标 source、不影响另一 source；无效 Android ID 环境以 Assume 跳过。
- 剩余验证：Cookie jar 过期/合并策略和 WebView cookie import/export 仍需真实 Android WebView E2E；本次未运行 instrumentation。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 351｜第三阶段 — setRedirectUrl 解析失败时保留上一次有效地址

- 日期：2026-12-21；承接记录 350；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeRule.setRedirectUrl` 仅在 `URL(url)` 成功时更新字段；解析异常会记录错误并返回之前的 `redirectUrl`。本地 helper 将异常分支赋值为 null，导致一次无效 URL 覆盖清空了此前有效的重定向基准，后续 `getString/getStringList(isUrl=true)` 的相对地址解析结果随之改变。
- 修复：先解析到局部变量；解析失败直接返回当前 `redirectUrl`，只有成功后才更新字段。保留 data: URL 不改变当前 redirect URL 的既有语义。
- 回归：新增连续调用用例，验证有效 URL → 无效 URL → data URL 均保留同一个最后有效 URL。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 350｜第三阶段 — Jsoup 请求默认头与显式覆盖语义统一

- 日期：2026-12-21；承接记录 349；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.get/head/post` 通过 Jsoup 建立连接，自动附带 Jsoup 默认 `User-Agent` 与 `Accept-Encoding: gzip`，调用者显式 headers 再覆盖默认值。source-bound BaseSource 路径已补默认头，但 Rhino helper facade 直接把用户 headers 送入 transport，造成同一 API 两条调用链请求头不同。
- 修复：新增共享 `jsoupRequestHeaders`，统一注入 Jsoup 默认头，并按大小写不敏感规则用调用者 headers 覆盖；Rhino helper 与 source-bound BaseSource 共用同一逻辑。CookieJar 仍由 SourceRequestFactory 的 source-enabledCookieJar 标志接入，不泄漏内部标记为普通请求头。
- 回归：更新真实 Rhino GET helper 测试检查默认 UA/Accept-Encoding；新增大小写不同的显式 header 覆盖测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 349｜第三阶段 — 对齐 AnalyzeRule.getStringList(isUrl) URL 解析语义

- 日期：2026-12-21；承接记录 348；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 343 已补齐 `getStringList` 的 Java List/null 形状，但三参数重载仍忽略 `isUrl`。固定上游 `AnalyzeRule.getStringList(..., isUrl = true)` 会逐项按 `redirectUrl` 解析绝对地址、丢弃空结果并按首次出现顺序去重；本地此前原样返回相对 URL 和重复项，影响多页目录/正文 nextUrl 链。
- 修复：保留 `isUrl=false` 原始列表语义；`isUrl=true` 使用固定上游 `NetworkUtils.getAbsoluteURL(redirectUrl, value)` 逐项解析、过滤空结果并稳定去重，不发起额外网络请求。
- 回归：新增 helper 级测试覆盖相对路径、根路径、绝对 URL、重复项、非 URL 模式原样返回及空规则 null。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 348｜第三阶段 — Rhino Jsoup HTTP 错误状态与上游默认行为对齐

- 日期：2026-12-21；承接记录 347；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.get/head/post` 使用 Jsoup 默认 `ignoreHttpErrors=false`，HTTP 状态不在 200–399 时抛出 `HttpStatusException`。source-bound BaseSource 路径原本已有该检查，但 Rhino `java.get/head/post` helper facade 把 4xx/5xx 直接包装成正常 `Connection.Response`，两条实际调用链行为分裂。
- 修复：把状态检查收敛到 `SourceHttpResponse.toJsoupConnectionResponse(requestUrl)`，source-bound BaseSource 与 Rhino helper 共用；404/5xx 抛出带原始请求 URL 的 `HttpStatusException`，3xx 仍返回响应，保留 Jsoup 不自动跟随重定向的行为。
- 回归：新增适配器级 404/503 拒绝与 302 接受测试，以及 runtime 级 `java.get/head/post` 错误传播测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 347｜第三阶段 — ajaxAll 批量调度改为有界 in-flight 窗口

- 日期：2026-12-21；承接记录 346。
- 根因：`executeBatchRequests` 虽使用固定线程池限制并发，但一次性为全部 URL 创建 Future 并提交到 executor 队列；大批次会保留 O(N) Future/排队任务，线程数限制并未限制待执行任务数量。
- 修复：按 `hostCapabilities.threadCount()` 建立 worker 窗口，只保持最多 workerCount 个 Future in-flight；每完成一个请求再提交下一个；仍按原输入索引组装结果，不添加上游没有的总 URL 数上限；失败/取消/中断时仅取消当前 in-flight 集合并保留中断标志。
- 回归：沿用既有 ajaxAll 并发/顺序、超过 20 URL、首错取消和本地超时取消测试覆盖；未运行。
- 状态：SOURCE FIX; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 346｜第三阶段 — Response 回归保留与测试构造器静态修正

- 日期：2026-12-21；承接记录 345。
- 复核：Response facade 测试文件原本已有完整 HTML/XML/charset/Cookie/Jsoup stream 覆盖；在扩展时保留原有测试，只增加重复头合并值、bodyStream 实际字节和 bodyAsBytes 副本隔离断言。
- 修正：补齐新增 runtime helper 测试的必需 sourceId/store 构造参数，并将 InMemorySourceScriptKeyValueStore 按项目 singleton 用法传入，避免测试源码编译错误。
- 状态：TEST SOURCE CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 345｜第三阶段 — JsExtensions.getTag nullable 语义对齐

- 日期：2026-12-21；承接记录 344；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `java.getTag()` 在 source context/tag 缺失时回退到 `sourceId`，而 pinned `JsExtensions.getTag()` 返回 nullable source tag；脚本无法区分“无 tag”和“source id”。
- 修复：`getTag()` 改为直接返回 `sourceContextProvider()?.getTag()`，保留 null，不再伪造 sourceId。
- 回归：新增缺失 context/tag 时保持 null 的测试；与 upstream JsExtensions 的其余方法名/参数重载静态对照无缺失，RegexJsExtensions 与 JsEncodeUtils 30 个方法重载静态对照一致。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 344｜第三阶段 — HTTP Response 双门面与工具兼容向量回归补齐

- 日期：2026-12-21；承接记录 343；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 纠正响应门面模型：`java.connect` 返回 pinned `StrResponse`（body/raw/code/message/headers/callTime/url/errorBody）；`java.get/head/post` 返回 Jsoup `Connection.Response` 安全适配器（状态、方法、重复头、Cookie、charset、HTML/XML parse、内存 body bytes/stream）。此前审计把两类响应包装器及 raw/socket 能力混写。
- 测试：扩展既有 `RhinoJsoupConnectionResponseTest`，真实覆盖重复响应头、Set-Cookie、ISO-8859-1 解码、HTML/XML parser、bodyStream/bodyAsBytes 副本隔离和 header 增删；保留既有 StrResponse compatibility test。
- 工具向量：新增 `RhinoSourceUtilityCompatibilityVectorTest`，用固定 golden vectors 覆盖 URI/URIComponent 编码解码、UTF-8 Base64、SHA-256、HmacSHA256、正负时区偏移；既有 runtime tests 继续覆盖 AES/DES 和中简繁转换。
- 资源边界：核实 `SourceScriptArchiveLimits` 已执行 maxEntries 与 maxUncompressedBytes/ArchiveOutputBudget，审计不再把扩展输出/条目数配额标为未实现。
- 状态：TEST SOURCE ADDED + AUDIT CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 343｜第三阶段 — AnalyzeRule/AnalyzeUrl 内容、列表、URL 与链式 API 对齐

- 日期：2026-12-21；承接记录 342；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `RhinoSafeSourceJavaExtensions` 与上游 `AnalyzeRule/AnalyzeUrl` 的可见语义不一致：`getStringList` 返回 JS Array 而非 Java List；`getString(rule,content,isUrl)` 错把 isUrl 当作“先 GET content”；空规则、空匹配、getElement 无匹配的 null/list 语义不一致；缺少 unescape、setBaseUrl、setRedirectUrl，且 setContent 返回字符串而非可链式 helper。
- 修复：对齐 nullable/empty 规则结果和 List/element wrapper 语义；isUrl 改为按 redirectUrl 解析最终提取值，不额外发起网络请求；补齐 getString(unescape)、setBaseUrl、setRedirectUrl；setContent 支持 String/Map/Scriptable/数组内容序列化并返回自身以支持链式调用；未连接的 selector/content/baseUrl/cookie 回调默认 fail-closed。
- ABI：更新冻结 JVM manifest 中 getString/getStringList/getElement/getElements/setContent 的参数与返回签名，并登记新增 setBaseUrl/setRedirectUrl。
- 回归：更新 List 调用方式；新增空规则/null/empty、URL 不触发 GET、HTML unescape、Scriptable 对象内容、setContent 链式调用和未接入 helper 默认拒绝测试。
- 状态：SOURCE FIX + ABI/REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 342｜第三阶段 — Cookie 与 BaseSource 宿主缺失 fail-closed、connect 头部解析遵循上游

- 日期：2026-12-21；承接记录 341；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：独立 Cookie helper 的默认读取返回空字符串、删除为空操作，运行时默认 sourceCookieReader 也返回空字符串；宿主未接入时会伪装成“没有 Cookie”或“删除成功”，违反 C 能力必须显式拒绝的边界。
- 根因二：缺失 BaseSource 登录上下文抛出普通 IllegalStateException，最终被 Rhino 误归类为 PARSE。
- 根因三：固定上游 AnalyzeUrl.connect(url, header, callTimeout) 对可选 header JSON 使用 GSON.fromJsonObject(...).getOrNull()；本地 String 重载却直接抛解析异常，与上游不一致。
- 修复：未接入 Cookie 读/删默认抛 UnsupportedOperationException（经记录 340 的统一边界映射为 UNSUPPORTED_RULE）；缺失 BaseSource 上下文直接抛 typed RhinoHostFailure(UNSUPPORTED_RULE)；connect 可选 header JSON 解析失败时回退到无 override 请求，与固定上游一致，不发送空 header 覆盖。
- 回归：新增默认 Cookie helper fail-closed 测试、缺失 BaseSource context typed-error 测试和 connect malformed-header fallback 测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 341｜第三阶段 — 规则解析失败与请求错误码不再被静默降级

- 日期：2026-12-21；承接记录 340；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`RhinoSourceScriptRuntime` 的 `java.getString/getStringList/getElement/getElements` 回调把 `LegadoRuleExpressionDispatcher` 的 `EngineResult.Failure` 统一折叠成空字符串、空列表或 null；无效/不支持规则因此与合法规则无匹配混为一谈。固定上游 `AnalyzeRule` 不会把解析异常伪装成无结果。
- 根因二：`BadcatReadingEngineFactory.rethrowRequestFailure()` 根据 cause 类型重抛 `IOException/IllegalArgumentException`，丢失原始 `EngineErrorCode`；NETWORK 可能最终变成 PARSE，CANCELLED 也可能因 cause 缺失被误报为普通输入错误。
- 修复：所有 selector 回调对 dispatcher Failure 转换为 `RhinoHostFailure`，保留原始 code/message/cause；合法无匹配仍返回上游空结果。新增统一 `EngineResult.Failure.rethrowAsRhinoHostFailure()`，生产请求 helper 使用该入口保留 INVALID_SOURCE/UNSUPPORTED_RULE/NETWORK/RULE_TIMEOUT，并优先原样传播取消链。
- 回归：新增 selector 错误与 no-match 区分测试，以及请求错误 envelope 对四种错误码和 CANCELLED 的传播测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 340｜第三阶段 — 保留 Rhino 包装链中的宿主能力不支持错误类型

- 日期：2026-12-21；承接记录 339；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：部分 Rhino 宿主能力在未接入时按契约抛出 `UnsupportedOperationException`。异常经过 Rhino Java 调用包装后，`findRhinoHostFailure()` 只识别既有 `RhinoHostFailure`，导致外层运行时把该能力缺失误报为 `PARSE`。
- 修复：统一异常 cause-chain 扫描识别 `UnsupportedOperationException`，将其转换为带原始 cause/message 的 `RhinoHostFailure(UNSUPPORTED_RULE)`；已有显式 RhinoHostFailure 优先级不变，取消与超时检测顺序不变。所有 source host、HTTP helper 和 UI capability 的 fail-closed 入口共用该映射，不逐个添加表面包装。
- 回归：新增 `RhinoSourceScriptRuntimeTest.unsupportedHostCapabilityRemainsUnsupportedRuleThroughRhinoCauseWrappers`，从真实 Rhino Java helper 调用未连接的 ThemeConfig host，检查包装后的错误码、消息和原始异常 cause。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 339｜第三阶段 — 按固定上游 removeLoginHeader 清理共享域名 Cookie

- 日期：2026-12-21；修正记录 338 对清理语义的过度保守处理；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游证据：固定版本 `BaseSource.removeLoginHeader()` 在删除登录请求头后调用 `CookieStore.removeCookie(getKey())`。CookieStore 的键是注册域名，故清理一个 source 的登录头会删除该 source URL 对应的整个共享域名 Cookie 桶，影响同域名其他书源；这是明确的上游语义，不可改成静默保留 Cookie。
- 修复：仍只使用 `SharedPreferencesSourceCookieJarOwner` 的进程级唯一实例，不再构造第二个 jar；清理时通过 `removeForUrl(source.baseUrl)` 删除 URL 对应的持久 Cookie、会话 Cookie 和 WebView Cookie。确认文案明确提示同域名其他书源也会受影响。
- 回归：更新 `SourceCatalogDeletionLifecycleContractTest`，锁定 singleton owner、URL 域名桶删除、无第二 jar 构造及共享影响提示。
- 状态：SOURCE FIX + CONTRACT REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。记录 338 中“保留共享 Cookie”的实现决策由本记录纠正；记录 338 对第二 jar/无效 clear 调用的缺陷判断仍成立。

### 第三类专属编号 338｜第三阶段 — 修复单书源登录清理误操作全局 CookieStore

- 日期：2026-12-21；承接记录 337；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceCatalogActivity` 的“清除该书源登录信息”操作调用了未导入且无 `clear()` 成员的 `SharedPreferencesSourceCookieJar` 构造实例；该构造函数还会在 init 中 `CookieStore.install(this)`，会覆盖进程级 CookieStore backend。即使补齐导入/方法，也不能用 sourceId 清除 Cookie，因为固定上游 CookieStore 以注册域名全局共享，并非按 sourceId 隔离。
- 修复：清理动作只清除该 sourceId 的持久登录请求头/登录信息，不再构造第二个 CookieStore jar、不替换全局 backend、不清空其他书源共享 Cookie；确认文案与完成提示明确说明共享域名 Cookie 保留。
- 回归：扩展 `SourceCatalogDeletionLifecycleContractTest`，锁定单书源登录清理不构造新 CookieStore、不调用全局 CookieStore.clear，并明确保留共享域名 Cookie。
- 状态：SOURCE FIX + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不把本记录视为验证通过。

### 第三类专属编号 337｜第三阶段 — CookieStore 域名键遵循固定上游 @js: URL 解析

- 日期：2026-12-21；承接记录 336；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 336 只修正 `setWebCookie()` 的 transport origin。其余 CookieStore 读写、删除和请求合并仍经 `cookieStoreKeyForUrl()` 直接调用 OkHttp `HttpUrl` 解析；固定上游 `NetworkUtils.getSubDomain()` 会先调用 `getBaseUrl()` 剥离 `@js:` 载荷。对 `https://host@js:'data:...'`，本地普通 Cookie 路径仍可能把包装地址作为错误键，导致同一 transport host 的 cookie 读写/删除/请求合并不一致。
- 修复：`cookieStoreKeyForUrl()` 统一委托固定上游 `NetworkUtils.getSubDomain(value)`。普通 HTTP(S)、IP、无效/非 URL 合成键及 `@js:` 包装地址均沿用同一上游解析规则；响应 Set-Cookie 仍按实际 HTTP 响应 `HttpUrl` 归桶，不新增第二个持久化 owner。
- 回归：新增 `@js:` 包装地址与普通 transport URL 得到相同 registrable-domain 键的契约用例，并保留非 URL 合成键用例。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；SharedPreferences 单一持久层与上游 Room 的实现差异、真实进程死亡/重启及 WebView Cookie 全生命周期仍未验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 336｜第三阶段 — CookieStore WebView cookie origin 遵循固定上游 URL 解析

- 日期：2026-12-21；承接记录 335；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `CookieStore.setWebCookie` 使用 `NetworkUtils.getBaseUrl(url)`，该方法会先剥离 `@js:` 规则载荷，再提取 HTTP(S) transport origin。本地 CookieStore 曾用 `Uri.parse` 直接取 scheme/host/port；对 `https://host@js:'data:...'` 等合法书源地址，WebView cookie 写入 origin 会解析错误或被拒绝。
- 修复：统一改用与固定上游相同的 `NetworkUtils.getBaseUrl`，并使用上游 `splitNotBlank(";")` 分割 cookie 项；保留先清除 WebView session cookies、再逐项 setCookie 的既有行为。
- 回归：新增 WebView cookie origin 解析契约用例，覆盖 @js 包裹 URL、普通带路径/查询 URL 和非 HTTP(S) 输入。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；CookieStore 持久后端仍为 SharedPreferences，与上游 Room 的存储实现差异及真实进程重启/WebView 端到端生命周期仍未验证，PoC-3 仍 NOT APPROVED。

### 第三类专属编号 335｜第三阶段 — 修复纯 JS JsSourceEngine 根作用域 source 身份被导航代理覆盖

- 日期：2026-12-21；承接记录 334；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `JsSourceEngine` 为保留请求导航上下文新增独立 `sourceBinding: BaseSource`，但 `buildScope()` 将根作用域的 `source/sourceApi` 也绑定到该导航代理。固定上游明确绑定真实 `BookSource`；导航代理只应由 `java.getSource()` 和 Jsoup helper 使用。两种身份被折叠会使纯 JS 书源根作用域拿不到真实 BookSource 对象身份。
- 修复：根作用域 `source/sourceApi` 恢复绑定真实 `BookSource`；`java` 仍为当前 `JsSourceEngine`，`java.getSource()`、get/head/post helper 继续使用独立导航 `BaseSource`。
- 回归：新增差异身份测试，传入独立导航 BaseSource，并断言 source/sourceApi 与原始 BookSource 同一、getMainJs 可调用，java.getSource() 仍指向导航对象。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 与生产 nested AJAX/WebView 门禁状态不变。

### 第三类专属编号 334｜第三阶段 — 归档首次失败后的部分输出清理

- 日期：2026-12-21；承接记录 333；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：归档配额触发异常时，首次解压可能已写入部分 entry；旧逻辑直接抛错但留下稳定临时目录，同名后续调用可能误读部分文件。
- 修复：SourceScriptArchiveSupport.extract 记录目标目录是否预先存在；失败时只删除本次新建目录，保留原先已成功且可能被源脚本引用的稳定目录。新增累计预算超限后的部分目录清理回归。
- 同步修正 CookieStore Android 测试缺失的 toHttpUrl 扩展导入。未运行任何测试/编译/CI；生产 nested callback 仍关闭，PoC-3 NOT APPROVED。

### 第三类专属编号 333｜第三阶段 — 退役 Rhino 求值结束后残留的 BaseSource 导航与扩展回调

- 日期：2026-12-21；承接记录 332；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceLoginExtensions` 按书源长期复用，但每次求值都会把当前 Job、HTTP bridge、Jsoup/nested AJAX host 与登录/JS evaluator 闭包装入 source bridge 和 `SourceNavigationBoundBaseSource`。求值结束时原先只关闭 `httpBridge`，持久 JS scope 若保存旧 source wrapper，仍会保留已结束调用的上下文/闭包并暴露已关闭的 transport。
- 修复：增加 per-source `SourceNavigationRuntimeState`，所有 runtime-bound BaseSource wrapper（包括被 JS 持久变量留存的旧 wrapper）都通过同一状态动态读取导航 context、Jsoup、单条/批量 nested AJAX 与 batch provider。求值退出时，在关闭 HTTP bridge 的 finally 路径清空状态、回调和 evaluator，并重建空上下文 wrapper；旧 wrapper 不再持有本次求值的 Job/transport closures；本轮 nested AJAX host 已退役，其入口 fail-closed，wrapper 的 pinned source identity 仍保留。正常 WebView 等静态导航 wrapper 保持原有静态上下文路径。 同时删除没有任何读取调用点、却长期强引用每轮 `RhinoSafeSourceJavaExtensions`/`javaBridge` 的 `javaExtensions` map，避免额外保留已关闭 HTTP bridge 的回调闭包。
- 回归源码：新增 `SourceLoginSessionTest.retainedSourceWrapperRetiresInvocationCallbacksAndNavigationContext`，验证旧 wrapper 在退役前可使用本轮 host，退役后同一 wrapper 观察到空导航上下文、host 不可用、迟到调用 fail-closed，且 login JS evaluator 已清空。测试尚未运行。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；没有启用生产 nested AJAX/WebView，PoC-3 仍 NOT APPROVED。

### 第三类专属编号 332｜第三阶段 — 原子化验证取消与 UI 关闭回调交接

- 日期：2026-12-21；承接记录 331；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期。
- 根因：记录 331 修复了取消后 Activity 迟到绑定，但复查发现 `cancelVerificationAttempt` 原先先写入终止结果并 unpark 等待线程，再取得 UI 关闭回调。等待线程可能先醒来执行 `clearResult` 并清空回调，造成取消已结束请求却没有关闭已打开的验证码/WebView UI。
- 修复：现在在同一个 attempt 锁内原子完成取消结果发布与关闭回调摘取；释放锁后才 unpark 等待线程并执行关闭回调。这样 waiter 的清理即使立即发生，也不能抢先吞掉 UI 关闭动作。与记录 331 的迟到绑定检查共用同一 attempt 锁。
- 回归源码：新增并发回归，等待线程观察到取消结果后立即清理 attempt，断言 64 次竞争循环中 UI 关闭回调均在清理前被可靠摘取/调用；测试尚未运行。
- 状态：SOURCE FIX + CONCURRENCY REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；完整 Activity/WebView 生命周期仍未端到端验证，PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 331｜第三阶段 — 修复验证取消与 Activity UI 迟到绑定竞态

- 日期：2026-12-21；承接记录 330；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期。
- 根因：验证等待线程被取消后会先写入终止结果并开始清理；验证码/浏览器 Activity 的 `onCreate` 可能随后才调用 `attachVerificationUi`。旧逻辑只检查 attempt 是否仍在 Map 中，可能在清理完成前把关闭回调挂到已终止 attempt，随后回调被清理丢弃，UI 与验证请求生命周期脱节。
- 修复：`attachVerificationUi` 在 attempt 锁内同时校验 Map identity 和 `result == null`；已结束或已被移除的 attempt 拒绝绑定，现有 Activity 收到 false 后立即 finish。取消与 attach 并发时，锁顺序保证要么取消取得并关闭已绑定 UI，要么迟到 attach 被拒绝。
- 回归源码：新增“取消先发生、Activity 后绑定”的用例，断言迟到绑定返回 false、不会保留关闭回调，并清理 attempt。测试尚未运行。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 330｜第三阶段 — 为 Legado 归档读取与解压补齐宿主资源配额

- 日期：2026-12-21；承接记录 329；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：归档 ABI、路径包含性和 native reader 已存在，但大量 entry 或高压缩比内容仍可能耗尽磁盘/内存；此前只有网络输入上限，没有解压输出与 entry 数上限。
- 修复：`SourceScriptArchiveSupport` 默认最多处理 10,000 个 entry（含目录），跨 entry 聚合解压输出上限 64 MiB；文件解压和 JS entry 内容读取共用配额，超限抛出 `ArchiveExtractionLimitException`。
- 回归源码：entry 数超限、单次解压字节超限、多个 entry 累计超限三项测试已添加，尚未运行。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。native archive packaging 与 Android fixture 未验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 329｜第三阶段 — 校正文件/归档能力清单并补强 CookieStore 生命周期回归

- 日期：2026-12-21；承接记录 328；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 按当前真实代码回查，文件/归档 ABI 已不是“缺失并应全部 fail-closed”：`RhinoSafeSourceJavaExtensions` 已提供 app-cache-relative `getFile/readFile/readTxtFile/deleteFile/getTxtInFolder/downloadFile/cacheFile`、ZIP/RAR/7z URL/hex entry helper 和 `unzipFile/un7zFile/unrarFile/unArchiveFile`；`FileSourceScriptLocalFileStore` 执行 canonical containment，`SourceScriptArchiveSupport` 使用 libarchive。旧 §18/§20 的“文件/归档 API 不存在”结论已由当前实现 supersede。
- 剩余差异明确保留：禁止任意绝对路径逃逸；网络归档输入受共享响应上限约束；解压后总字节数/entry 数配额尚未实现；native archive 依赖打包与 Android fixture 尚未执行。不能把文件/归档整项标成验收完成。
- 扩展 `SharedPreferencesSourceCookieJarAndroidTest`：验证独立 source-facing jar 对同一 registrable domain 共享 persistent/session cookie、模拟进程内存丢失后只保留 persistent cookie，以及删除 domain bucket 同时清理两层并调用 WebView remover。
- Cookie 持久层仍按既有 Room ownership 决策保留单一 SharedPreferences backend；这与 pinned Room backend 的差异已显式记录，不新建第二套 Cookie Room entity/store。当前新增用例仍未运行，不能证明真实进程死亡/重启和 WebView import/export 全链路。
- 更新 PoC-3 discrepancy/test map 与 §20 helper inventory，撤销过期的 file/archive C 类结论，并把实际已有测试源映射到 gate。仅 source/test/docs；未运行 Gradle/JUnit/instrumentation/compile/CI/APK/emulator/device；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 328｜第三阶段 — 补齐 BaseSource 委托 receiver 审计发现的归档/字体请求入口

- 日期：2026-12-21；承接记录 327。
- 对 `JsExtensions.kt` 中全部 `getSource()`、`context`、`getBatchContext()` 调用点逐一回扫后，发现记录 327 的 wrapper 覆盖清单还漏了 deprecated `downloadFile(content,url)`、ZIP/RAR/7z 字符串/字节入口、`queryBase64TTF` 和两个 `queryTTF` overload。它们内部会创建 AnalyzeUrl 或继续调用其他 helper，若仍委托给 original receiver，同样丢失导航绑定。
- 已为这些 overload 增加 `super<BaseSource>` wrapper override，保证 AnalyzeUrl 使用当前 bound source/context，字符串 archive helper 的后续字节读取也继续动态分派到 wrapper。新增反射契约测试，锁定 source-sensitive 上游方法的 wrapper override 清单。
- 状态：SOURCE + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；生产 nested host 仍不默认启用，PoC-3 整体门禁未通过。

### 第三类专属编号 327｜第三阶段 — 修复导航绑定 BaseSource 的 Kotlin 委托接收者丢失

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceNavigationBoundBaseSource : BaseSource by originalSource` 只覆盖了少量方法；未覆盖的 `JsExtensions` 默认方法由 Kotlin 委托转发到原始 BookSource 实例执行，默认方法内部的 `getSource()` 因而返回原始 BookSource，而不是导航绑定 wrapper。结果是普通真实书源的 `java.ajax/connect/webView/browser/login/header/download/cacheContent` 等路径可能丢失导航上下文，`java.ajax` 也可能看不到 wrapper 上的 `SourceNestedAjaxHost`，此前仅直接调用 `executeNestedAjax` 的测试无法发现该问题。
- 修复：对所有依赖 source receiver/navigation context 的上游默认方法显式通过 `super<BaseSource>` 在 wrapper 自身执行，包括 `evalJS`、请求头/登录脚本、ajax/批量 ajax/connect、WebView/verification/browser、文件下载缓存、`cacheContent` 和 UI 导航；未注入 Jsoup transport 时的 get/head/post fallback 也改为 wrapper 的上游默认实现。保留原始 BookSource 作为 identity owner，用于 `getSourceType`、`getSharedGlobalStateKey` 和 CryptoScope，避免 wrapper 类名改变书源类型/共享全局隔离键。
- 回归测试从真实公开 `bound.ajax(url, timeout)` 入口进入，断言 nested host 收到同一个 source-bound BaseSource；同时断言 wrapper 上 `java.getSource().getKey()` 与真实 source key 一致，且 `getSourceType()` 仍为 book。生产 nested host 仍受 PoC-3 门禁控制，没有因此默认启用。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不宣称 PoC-3 通过。

### 第三类专属编号 326｜第三阶段 — 真实 BaseSource / BookSource / JsExtensions 依赖闭合复核与身份回归

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对固定上游逐文件比对：本地 `io.legado.app.data.entities.BaseSource.kt` 与 pinned 上游逐字节一致；本地 `BookSource.kt` 与 pinned 版本的行为/字段一致（上游多一条未使用的 `AudioPlay` import）；本地 `JsExtensions.kt` 保留完整上游接口及默认方法，仅增加 source-aware nested AJAX host dispatch 和对应 call-timeout/nested-host 参数传递。不得把 `RhinoSafeSourceJavaExtensions : JsEncodeUtils` 误当作完整 source ABI：真实书源对象由 `BookSource : BaseSource : JsExtensions` 承载。
- 运行时身份链核对：`SourceLoginSession.materializePinnedSource` 从同一 sourceId 的原始 JSON 反序列化真实 `io.legado.app.data.entities.BookSource`；`getPinnedBookSource()` 返回真实 BookSource；`getPinnedSource()` 返回 source-navigation-bound `BaseSource`，其 `getSource()` 返回自身，保留导航上下文。普通书源根作用域绑定该 BaseSource；纯 JS 根作用域的 `source/sourceApi` 绑定真实 BookSource，`JsSourceEngine.getSource()` 仍返回导航绑定 BaseSource。
- 当前 `RhinoSourceHostCapabilities.currentBatchContext()` 与 `SourceLoginSession` batch provider 均为真实 `BatchContentContext?`，不是 `Any?`。此前审计关于当前 main 仍用 DTO source/sourceApi、batch context 暴露 Any? 的表述属于旧快照，现由本记录 supersede。
- 新增 `SourceLoginSessionTest.retainedPinnedSourceIsTheRealBookSourceAndNavigationViewIsTheRealBaseSource`，锁定真实类型、BookSource key/mainJs 和 BaseSource wrapper identity。该测试源码尚未执行。
- 状态：SOURCE PARITY CONFIRMED BY STATIC FILE COMPARISON + REGRESSION ADDED; NOT RUN。此记录关闭的是三个类型/身份闭合项，不代表 PoC-3 整体门禁通过。URL-option/HTTP/缓存/文件能力的剩余 A/B/C 差异、全部服务方法的生命周期映射和门禁测试执行仍须继续。未运行 Gradle/JUnit/编译/CI/APK/设备验证；无 workflow/服务器/原始 APK/原始数据改动。
### 第三类专属编号 325｜第三阶段 — 修正纯 JS 书源根作用域的 source/sourceApi 身份

- 日期：2026-12-21；基于前序记录 324；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `JsSourceEngine.buildScope`，纯 JS 书源的根作用域应绑定 `java=JsSourceEngine`、`source=BookSource`、`sourceApi=BookSource`；该引擎内部的 `sourceBinding` 才是带 navigation context 的 `BaseSource`，由 `java.getSource()` 和 Jsoup helper 使用。
- 本地运行时此前把 `activeBaseSourceBinding` 同时用作根作用域的 `source/sourceApi`，将纯 JS 源的 BookSource 身份折叠成 BaseSource wrapper。现在仅在纯 JS 根作用域绑定保留的 pinned `BookSource`；普通书源仍绑定活动 BaseSource，嵌套 AnalyzeUrl/login scope 仍使用 source-bound BaseSource，不改变网络导航 owner。
- 扩展纯 JS runtime 回归源码，检查根作用域 source/sourceApi 同一对象且可读取 pinned BookSource 的 `mainJs`，同时保留 java.getSource() 的导航绑定 key 检查。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备/真实书源验证；不宣称完整 BookSource/BaseSource/JsExtensions 类型迁移完成，也不通过 PoC-3 gate。无 workflow、服务器、原始 APK/数据改动。

### 第三类专属编号 324｜第三阶段 — 修复 java.ajax 超时请求与 source-bound BaseSource 上下文丢失

- 日期：2026-12-21；基于 main `223676723c6b0eeef06da2c2897235e0d7896cfe`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：普通生产组合根只注入 `sourceAjax = javaAjaxAdapter::execute`。`java.ajax(url, callTimeout)` 虽已进入 timeout-aware helper callback，但 nested host 未启用时却转向默认不可用的 `hostCapabilities.ajax`，绕过同一共享 AnalyzeUrl adapter；因此显式超时请求在正常生产路径中失败。
- 根因二：`executeJavaAjax` 调用可选 `SourceAjaxHostCall` 时把第二个参数固定传为 null，尽管当前 source runtime 已创建并持有 source-bound pinned `BaseSource`。这使 nested WebView 请求无法取得 source navigation context/header owner，并在 adapter 的 WebView 分支 fail-closed。
- 修复：新增 timeout-aware `sourceAjaxWithTimeout` runtime transport seam；两个生产 composition roots 均将其接到同一个 `LegadoJavaAjaxRequestAdapter.execute(..., callTimeoutMillis)`，未安装 nested host 时显式超时请求仍走共享请求策略和 transport。nested host callback 现在传递当前活动的 `activeBaseSourceBinding`，使 WebView/header/navigation 消费同一个 source owner。生产 `sourceAjaxHostCall` 默认仍关闭，nested URL-js/bodyJs/WebView 不会因此提前启用。
- 回归源码：新增无 nested host 时 `java.ajax(url, timeout)` 实际调用共享 timeout transport 的 runtime 测试；扩展 nested host runtime 测试断言收到正确 source-bound BaseSource；生产组合根契约测试锁定两处 timeout adapter 注入并继续断言默认 nested host 未接线。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/模拟器/设备/真实书源验证；不宣称通过 PoC-3 任一 gate。未修改 workflow、服务器、原始 APK 或原始数据。

### 第三类专属编号 323｜第三阶段 — 按 pinned AnalyzeUrl 契约校正递归 java.ajax 的 baseUrl 归属

- 日期：2026-12-21；基于 main `e3dec211d78d3b0d3cf82a1d26280bc21e906e34`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游复核：pinned `AnalyzeUrl.evalJS` 把 `java` 绑定为当前 AnalyzeUrl，但 `JsExtensions.ajax(url, callTimeout)` 创建新的 `AnalyzeUrl(url, source = getSource(), callTimeout = ...)`，没有传递当前 AnalyzeUrl 实例的 `baseUrl`；新实例的构造参数 `baseUrl` 因而使用默认空值。当前脚本的 `baseUrl` 绑定只服务当前 URL-option/bodyJs 脚本，不应被误认为递归 `java.ajax` 的继承参数。
- 纠正：撤销记录 321 对递归 `java.ajax` 强行继承 nested script baseUrl 的实现；递归 helper host dispatch 恢复使用当前外层 rule/source request baseUrl。记录 320 的 URL-option JS/bodyJs 仍接收解析后的 baseUrl，不受影响。
- 保留：记录 322 的 timeout-aware callback 统一有/无超时的 helper dispatch，并在 nested host 存在时传递精确 callTimeout；未安装 nested host 时仍走既有 source-host timeout fallback。
- 回归源码：调整递归 fixture，显式让 nested evaluator 内的 `baseUrl` 变为跨域 URL，但断言递归 `java.ajax('/inner', 4321)` 仍按 pinned source-owned helper 请求上下文使用 source rule baseUrl，同时保留 timeout 断言。未运行测试/编译。
- 边界：这是按固定上游源码纠正记录 321 的过度推断，不代表生产 nested AJAX 已启用；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 322｜第三阶段 — 带 callTimeout 的递归 java.ajax 保留嵌套请求上下文

- 日期：2026-12-21；基于 main `c6400fabfdeb7837eadf882e6f0ab9b6d2ad3c31`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 321 已让无超时的递归 `java.ajax(url)` 使用活动嵌套 AnalyzeUrl baseUrl；但 `java.ajax(url, callTimeout)` 仍直接绕过 helper 的 nested host callback，调用 `hostCapabilities.ajax`，导致嵌套请求的 URL-option、解析 baseUrl 和超时参数不能沿同一请求路径传递。
- 修复：增加可选的 timeout-aware AJAX host callback；运行时把有/无超时的 `java.ajax` 统一送入同一 request dispatch，nested host 存在时传递活动 baseUrl 与原始 callTimeout，未安装 nested host 时保留原有 source host timeout fallback。没有更改生产 nested AJAX 的启用状态。
- 回归源码：扩展跨域递归 AJAX runtime fixture，使内部脚本调用 `java.ajax('/inner', 4321)`，断言递归 host 收到跨域 baseUrl 和 4321ms timeout，外层请求仍无 timeout。未运行测试/编译。
- 边界：仅补齐 timeout overload 的 helper dispatch；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 321｜第三阶段 — 嵌套 AnalyzeUrl 递归 java.ajax 继承当前请求 baseUrl

- 日期：2026-12-21；基于 main `250fdc3a7492bcc5f73e66205221abe0fe7aac92`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl.evalJS` 将当前 AnalyzeUrl 实例作为 `java`，其 `baseUrl` 在 URL-option JS 中已由解析后的请求 URL 更新。嵌套脚本再次调用 `java.ajax(relativeUrl)` 时，运行时 helper callback 却捕获外层 `currentRuleBaseUrl`，使递归请求重新相对外层书源地址解析，丢失当前 AnalyzeUrl 请求上下文。
- 修复：在 source-aware Java helper 上下文中以可重入 ThreadLocal 保存嵌套 AnalyzeUrl 的活动 baseUrl；嵌套 JS 求值进入/退出时精确设置并恢复；递归 `java.ajax` 的 host 与 fallback transport 均使用活动 baseUrl。普通根规则的 `java.ajax` 仍回退原始 `currentRuleBaseUrl`，不改变 source 级别请求语义。
- 回归源码：扩展递归 nested AJAX runtime fixture：外层请求的 nested evaluator 切换到跨域 baseUrl 后，内部 `java.ajax('/inner')` 必须把该 baseUrl 传给下一层 host；同时验证递归 evaluator 的 scope 继承与退出恢复。未运行测试/编译。
- 边界：仅修复嵌套 helper 的请求上下文传递；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 320｜第三阶段 — 嵌套 AnalyzeUrl URL-option JS 与 bodyJs 的解析后 baseUrl 传递

- 日期：2026-12-21；基于 main `ff5cfa4a649178610aeaa12edcee04727ded64de`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl.analyzeUrl()` 先解析初始 URL 并更新实例 `baseUrl`，之后才执行 URL-option `js`；响应返回后执行 `bodyJs` 时也继续使用该更新后的 `baseUrl`。本地 `LegadoUrlResolver` 已产出解析后的 baseUrl，但 Java AJAX adapter 只把 script/result 传给 nested evaluator，runtime 因而回退到当前外层 rule baseUrl。跨域 URL-option 脚本会观察到错误的 baseUrl。
- 修复：引入带可选 baseUrl 的 nested evaluator ABI；adapter 将 `resolved.baseUrl`（缺省时回退请求传入 baseUrl）同时传给 URL-js 与 bodyJs；Prepared 请求保存同一脚本上下文 baseUrl。递归 AJAX 与批量脚本回传队列也保留该字段，仍在原 Rhino owner thread/Context 执行；URL 模板脚本仍使用 AnalyzeUrl 初始化阶段的原始 baseUrl。
- 回归源码：adapter 回归断言跨域 URL-js/bodyJs 获得 resolver 更新后的 baseUrl；现有 runtime/adapter 集成夹具同步传递该上下文。未运行测试/编译。
- 边界：生产 composition roots 的 `sourceAjaxHostCall` 仍关闭；不启用生产 nested AJAX，不通过任何 PoC-3 gate。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 319｜第三阶段 — 嵌套 AnalyzeUrl 默认绑定与递归 helper scope parity

- 日期：2026-12-21；基于 main `fdb2adfcdeb3b45670bfd622a9b196b290254247`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 318 修正了嵌套 java helper facade，但 child scope 仍从 caller 继承 speakText/speakSpeed、以空 map 代替 null 注入 infoMap，并暴露 sourceUrl/sourceId/sourceName/sourceApi 等非 pinned 字段；递归 ajaxRequest fallback 还保留另一套会复制 caller bindings 的 child-scope builder。嵌套 java.get/put 也错误复用了 source KV 语义。
- 修复：按 pinned AnalyzeUrl.evalJS 默认值建立唯一 child-scope builder；caller bindings 与 source-only aliases 不进入嵌套 scope；主 host 和递归 helper ajaxRequest 共用 evaluator。通过可重入 ThreadLocal 将嵌套 java.get/put 切换为 pinned request-local 默认行为，离开嵌套 scope 后恢复 source KV 行为。
- 回归源码：新增递归 nested AJAX、默认 null binding、caller binding isolation、request-local get/put 测试；修正所有旧式 5/6 参数 SourceAjaxHostCall lambda 到当前九参数 ABI。
- 边界：生产 roots 的 sourceAjaxHostCall 仍关闭；Java 绑定仍是 source-aware helper facade，不宣称完整 AnalyzeUrl request object ABI；PoC-3 六项门禁未通过。测试/编译/CI 未运行。

### 第三类专属编号 318｜第三阶段 — 嵌套 AnalyzeUrl 脚本绑定完整 Java helper

- 日期：2026-12-21；基于 main `b1866c7a6326a4ddc6d6f51065360de987ef0c26`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：嵌套 AnalyzeUrl scope 的 java 改用 source-aware RhinoSafeSourceJavaExtensions helper facade，source/sourceApi 保留 pinned BaseSource view；补充嵌套 java.getString(rule, content) 的 runtime 回归源码。
- 边界：不代表 AnalyzeUrl request-local get/put 语义或 PoC-3 六项门禁已闭合。测试/编译/CI 未运行，生产 nested AJAX 仍关闭。

### 第三类专属编号 317｜第三阶段 — 校正 Rhino 浏览器/验证/字体宿主的过期阻塞说明

- 日期：2026-12-21；基于 main b6be695553058e32c7214c1804eb52de89443b13；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：服务契约审计矩阵仍保留记录 290/294/302/304 之前的旧状态，错误地把 startBrowser/startBrowserAwait、浏览器验证、BottomWebViewDialog、QueryTTF 和单 URL Media3 播放入口列为未接通；SharedJsScope 段落也仍声称 BaseSource.getShareScope 与 BookSource identity 未迁移。BaseActivity 中同样留有过期的 browser verification fail-closed 注释。
- 修复：根据当前生产代码和现有生命周期契约测试，更新 WebView/browser/verification、font/media、JS binding、SharedJsScope 与 PoC-3 边界矩阵；修正 ActivitySourceVerificationUiHost 注释。明确仅嵌套 AnalyzeUrl URL-option JS/WebView 仍受六项 PoC-3 gate 控制，且 Android/UI E2E 未验证。
- 验证边界：本次仅静态对照当前实现和既有测试源码，没有运行 Gradle/JUnit/编译/CI/设备测试，不将源码存在等同于通过。

### 第三类专属编号 316｜第三阶段 — 无活动 runtime 时清除持久化 JS 键值状态

- 日期：2026-12-21；基于 main `6de7a21aca78100ed3366eacacda5252ea4713d6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceRuntimeRegistry` 只能清理仍存活 runtime 注入的 `SourceScriptKeyValueStore`。实际生产 `SharedPreferencesSourceScriptKeyValueStore` 将 `java.getString/putString` 状态持久化到 app-private preferences；当写入它的 runtime 已销毁时，删除书源仍会遗留 durable JS state。
- 修复：`SourceHelp.deleteBookSourceKeys` 在删除成功后直接调用 `SharedPreferencesSourceScriptKeyValueStore(appCtx).clearSource(key)`，随后清理持久登录会话和所有存活 runtime。此存储有明确 sourceId 分区；共享 ACache 与 app 外部缓存文件不是 source-owned，不在删除时全局清空。
- 回归：扩展删除生命周期契约测试，锁定无活动 runtime 时 SourceHelp 直接清除持久 JS key/value 和登录会话，并保留活动 runtime 清理。测试/编译/CI 未运行。

### 第三类专属编号 315｜第三阶段 — 确保无活动 Rhino runtime 时也清除持久登录会话

- 日期：2026-12-21；基于 main `23effad9235c12c7c971393b50b4b165073752a1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 312 的 runtime registry 会清理所有仍存活 runtime 所持有的登录 store，但持久 SharedPreferences 登录信息可能在创建它的 runtime 已销毁后继续存在。书源删除不能依赖恰好有 runtime 存活才能清除 durable login header/info。
- 修复：统一的 `SourceHelp.deleteBookSourceKeys` 在删除成功后直接清除 app-private `SharedPreferencesSourceLoginSessionStore` 对应 source key，再清理所有活动 runtime 的内存桥、source state 和其 store。两条路径幂等，分别覆盖 durable 与 live state。
- 回归：修正并扩展目录删除契约测试，分别锁定 SourceHelp 对持久 store 的直接失效，以及 Rhino runtime 对活动 store 的清理；记录 314 的目录页入口仍走统一 SourceHelp owner。测试/编译/CI 未运行。

### 第三类专属编号 314｜第三阶段 — 将书源目录删除入口接入统一 Rhino 状态失效链

- 日期：2026-12-21；基于 main `8e3c747985f14a960b31aa910a3b1505d671e9dd`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 312 已将 `SourceHelp.deleteBookSourceKeys` 接入所有活动 Rhino runtime 的状态清理，但实际书源目录页 `SourceCatalogActivity` 的“删除此书源”按钮仍直接调用 `catalog.remove(source.id)`，绕过 SourceHelp，导致已删除书源的 JS shared scope、运行时桥和登录会话可能残留。
- 修复：目录页删除改为在 IO dispatcher 调用 `SourceHelp.deleteBookSource(source.id)`；统一走 Room 删除、SourceConfig 清理、shared JS global 失效、所有存活 Rhino runtime 的 source-state 清理及 AppCacheManager 清理。SourceHelp 单源删除现在返回是否实际删除；不存在的书源不再触发无关状态清理。
- 数据边界：修正删除确认文案，明确共享域名 Cookie 遵循 pinned 全局作用域，不声称删除书源会删除共享 Cookie；收藏小说和阅读进度保持不变。
- 回归：新增目录页真实删除入口契约，锁定 Activity→SourceHelp→runtime registry 调用链、IO 调度及 missing-source no-op。测试/编译/CI 未运行；不宣称通过。

### 第三类专属编号 313｜第三阶段 — 修正 Java Helper ABI 冻结清单中的 BaseSource 与批量上下文返回类型

- 日期：2026-12-21；基于 main `74a83d22cc8d24ade2037bd69ba5967ae2fe8026`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 309/310 已将 `RhinoSafeSourceJavaExtensions.getSource()` 改为返回真实 pinned `BaseSource`，并将两个运行时桥的 `getBatchContext()` 改为真实 `BatchContentContext`；但冻结 ABI 资源仍保留旧的桥自身/泛型 Object 返回类型。现有 `LegadoJavaHelperAbiInventoryTest` 会因 expected/actual JVM signatures 不一致而失败。
- 修复：将三条冻结签名更新为 `BaseSource` 和 `BatchContentContext` 的实际 JVM 返回类型；不改生产调用行为、不扩大公开 API。
- 复核：逐一对照当前 Kotlin 声明、真实类型定义和 ABI inventory 反射测试过滤规则。未运行 Gradle/JUnit/编译/CI；因此记录为 SOURCE + CONTRACT RESOURCE UPDATED，NOT RUN，不宣称测试通过。

### 第三类专属编号 312｜第三阶段 — 将书源删除接入所有活动 Rhino runtime 的状态清理

- 日期：2026-12-21；基于 main `f7fd1b9e26eacde68bbae12fe97784c603a05563`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime.clearSourceState(sourceId)` 已清理 source-scoped Java/source/cache bridges、键值、文件缓存和登录会话，但全仓没有生产调用点；`SourceHelp.deleteBookSourceKeys` 只清理 SharedJsScope 与 AppCacheManager，长生命周期 runtime 仍可能保留已删除书源的内存桥接及持久状态。
- 修复：新增弱引用 `RhinoSourceRuntimeRegistry`，每个 runtime 初始化时登记；书源删除路径在删除后遍历所有存活 runtime，逐个执行既有 `clearSourceState`。清理错误聚合后回报，同时保证继续清理其他 source key 和 AppCacheManager 变量，不因单个清理失败跳过剩余项。
- 调用链回归：新增跨 runtime 实例的持久变量写入/读取/删除测试，以及 SourceHelp.deleteBookSourceKeys 到 registry 的真实调用点契约。弱引用避免 registry 延长 runtime 生命周期；RSS 删除仍使用其独立 RssSource 清理路径。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 311｜第三阶段 — 收紧 URL 确认页导出边界，防止伪造书源管理操作

- 日期：2026-12-21；基于 main `a646748146215bd87b0f2aab82e4ce7f4792893a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 风险：`SourceOpenUrlConfirmActivity` 原本 exported=true 且注册 legado/yuedu VIEW filter；加入 sourceOrigin/sourceType 后，外部应用可显式构造 Intent extras，伪造来源身份并触发禁用/删除来源动作。该 filter 又与正确的 `OnLineImportActivity` 重复。
- 修复：确认页改为 exported=false 并移除重复 VIEW filter；书源脚本由 app 内部 source host 显式启动确认页。公开 legado/yuedu deep link 统一由已有 `OnLineImportActivity` 处理，与 pinned 在线导入分发一致。外部应用不能再伪造 source management extras 进入确认页。
- 回归：扩展 URL host contract，断言确认页不可导出且无重复 filter，同时在线导入 Activity 仍保留 deep-link 声明。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/Manifest merge/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 310｜第三阶段 — 修正 java.cacheContent 对活动 BatchContentContext 的真实委派

- 日期：2026-12-21；基于 main `88f0c4fe22056f49ac66737fb5b06a2bf8863d1f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.cacheContent` 在取到当前 BatchContentContext 后直接调用 `saveContent`；本地 bridge 虽然已取得同一个 typed context，却丢弃它并转调 `RhinoSourceHostCapabilities.cacheContent`。生产 host 没有该 override，因此即使未来正确提供 batch context，调用仍会落入默认 UnsupportedOperationException。
- 修复：`RhinoSafeSourceJavaExtensions.cacheContent` 现在解包 Rhino Wrapper 后直接调用活动 `BatchContentContext.saveContent`；移除无上游依据且无生产 owner 的 host capability 假接口。非批量流程仍在缺少 context 时 fail-closed。
- 回归：更新 Rhino runtime 测试，不再用 fake host 的 cacheContent 假成功；测试现在提供真实 typed BatchContentContext 并断言调用进入章节身份解析/保存逻辑，同时保留 refreshExplore 回调断言。
- 阶段边界：实际批量 owner 将 BatchContentContext 注入当前 Rhino runtime 的完整调用链仍属于第三类第 5 项；本记录只修正第 3 项 Java helper 在 context 已存在时的委派语义，不宣称批量正文持久化端到端完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 309｜第三阶段 — 补齐 java.openUrl 来源上下文与书源管理生命周期

- 日期：2026-12-21；基于 main `f53d4bccd3f13ef693cace0eb383e5ef5d2cc278`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 不仅传递 URL/MIME，还将 sourceOrigin、sourceName、sourceType 交给 OpenUrlConfirmActivity，使确认页可显示来源并执行禁用/删除来源；本地 Java host 原先丢失了 source context，确认页也没有接入 SourceHelp 的来源管理动作。
- 修复：`RhinoSafeSourceJavaExtensions.openUrl` 现在把 source ID、raw JSON、navigation context、URL/MIME 一起传给 source-aware host overload；真实 host 从同一 pinned BookSource 恢复 name/type 并传入确认 Activity。确认页兼容本地与 pinned extra key，显示来源名称，并通过既有 `SourceHelp.enableSource/deleteSource` 执行禁用/删除；数据库操作放到后台线程，结果回到 UI 线程反馈。
- URI 边界修正：只有精确小写 `legado://` / `yuedu://` 前缀走在线导入入口；大小写不同的 scheme 按 pinned startsWith 语义进入普通外部链接确认，不再错误拒绝或误识别为在线导入。外部链接继续透传 MIME type。
- 回归：新增 Rhino bridge source identity/context forwarding 测试；扩展 host→confirm Activity→SourceHelp 管理动作契约；策略测试锁定大小写与导入/外链分支。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 308｜第三阶段 — 恢复 java.openUrl 的 pinned legado/yuedu 在线导入分发

- 日期：2026-12-21；基于 main `63b6ee9696cfcc1aaacf2c5b432cfcc07c7a1142`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 对 `legado://` / `yuedu://` URI 直接启动 `OnLineImportActivity` 并传递 data URI；当前 host 却把所有链接统一送入外部 URL 确认页，导致书源脚本通过 openUrl 触发 RSS、主题、书架、朗读配置等其他在线导入类型时无法进入既有导入分发器。
- 修复：`SourceExternalUrlPolicy.isPinnedOnlineImportUri` 精确复现上游大小写敏感的 startsWith 规则；真实 `SharedPreferencesRhinoSourceHostCapabilities.openUrl` 对这两类 URI 直接启动现有 `OnLineImportActivity` 并设置原始 Uri data；其他 URI 仍走 `SourceOpenUrlConfirmActivity`，保留外部链接确认边界及 MIME type。
- 调用链回归：新增策略测试覆盖 legado/yuedu、大小写和外部 URL；新增 host→OnLineImportActivity→intent.data/src/path 的 source contract，确保不是仅增加未接线 helper。既有 importer 已处理 bookSource、replaceRule、rssSource、theme、bookshelf、readConfig 等真实路径。
- 范围边界：第三类第 3 项仅负责 Rhino Java helper 的 openUrl ABI/路由；视频 overlay/GSY/选集等播放器规则属于第五类 PPRule，不得作为第三类第 3 项阻塞或重复计数。当前 source-aware Media3/PiP host 已保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

## 2026-12-21 — 第三类第三阶段：接通 java.ajaxAll/ajaxTestAll source-bound batch host（专属登记 307）

- 修正 Rhino Java helper 的实际批量 AJAX 调用链：有 opt-in source-bound batch host 时，java.ajaxAll/ajaxTestAll 不再绕过 AnalyzeUrl nested host 而直接走简化 HTTP helper。
- SourceLoginSession 保存 runtime Jsoup/single/batch callbacks，并在 source model 与 navigation context 刷新时重建完整 pinned source binding；java.getSource() 可读取同一个带 host 的 source wrapper。
- 嵌套 URL/body JavaScript 在 Rhino 调用线程处理，HTTP transport 仍可并发运行于 IO worker；生产 sourceAjaxHostCall 继续 fail-closed，未打开 PoC-3 gate。
- 新增 runtime integration regression，覆盖 batch JS 阶段线程/Context、并发 transport、source Mutex 单次获取、结果顺序与 lifecycle callback 保留。

## 2026-12-21 — 第三类第三阶段：修正 RSS 删除 helper 测试作用域与生命周期陈旧引用（专属登记 306；未验证）

- RSS 删除事务 helper 的测试通过 SourceHelp 成员入口调用；CacheManager 清理使用显式 lambda。
- 验证 UI lifecycle 移除已删除 Activity 的注释和无用 import，新增无陈旧引用断言。
- 仅源码/回归修正，未运行测试、编译、模拟器或 CI。

## 2026-12-21 — 第三类第三阶段：闭合 SourceHelp RSS catalog service callbacks（专属登记 305；未验证）

- RSS 读取、类型化查询、插入、启用和删除现在接入现有 RssSourceDao/RssArticleDao；未创建第二套 RSS store。
- RSS 源与文章在 Room transaction 内删除；之后按 RssSource identity 清理 shared JS scope，并清除 source variables。DAO 同步调用统一切换到 IO。
- 新增 DAO call-site 与事务/异常清理/空输入回归源码。测试、编译、设备、CI 未运行。

## 2026-12-21 — 第三类第三阶段：opt-in java.ajax BackstageWebView（专属登记 304；未验证）

- SourceRequestFactory 需要显式 allowWebView；普通 adapter 默认 fail-closed。opt-in nested host callback 传入真实 source-bound BaseSource，使用 BackstageWebView/WebViewPool，并透传 source headers、CookieStore tag、webJs、delay、timeout 和 source rate limit。
- webJs 只在 webView=true 且非 binary type 时启用；其他情况 fail-closed。生产 roots 仍默认关闭 nested host，等待 PoC-3 六项门禁通过。
- 新增 factory/adapter/SourceNavigationBridge 回归源码。测试/编译/CI/设备未运行。
## 2026-12-21 — 第三类第三阶段：避免验证 UI host lifecycle 互相覆盖（专属登记 304；未验证）

- BaseActivity 已有 pinned host，Application lifecycle callback 现在跳过 BaseActivity，仅为非 BaseActivity AppCompatActivity 安装同一 host 实现。
- 删除重复手工输入 SourceVerificationActivity 与 Manifest 注册；保留 VerificationCodeActivity、WebViewActivity/WebViewModel、BottomWebViewDialog 的既有结果/生命周期语义。
- 新增 lifecycle skip/owner contract regression。测试、编译、模拟器、真实书源 E2E 未运行。

## 2026-12-21 — 第三类第三阶段：java.ajax webJs 与网络选项闭环（专属登记 303；未验证）

- nonblank java.ajax webJs 现在在网络请求前 fail-closed，不再静默丢弃；webView 仍由 SourceRequestFactory 的 WebView-host guard 拒绝。
- dnsIp/resolveIp alias 与 binary type 已通过 resolver/factory/transport 实际投影；IPv4-mapped IPv6 dnsIp 继续按明确延期项不扩展。
- 新增 webJs no-network、dnsIp/resolveIp、binary type HEAD→GET 回归源码。测试/编译/CI 未运行。
## 2026-12-21 — 第三类第三阶段：Verification UI lifecycle host（专属登记 302；未验证）

- BadcatApplication 注册 Activity lifecycle callbacks；前台 Activity 安装/卸载 SourceVerificationUiHost。新增 SourceVerificationActivity，支持验证码图片、浏览器 WebView、动态 source headers、CookieStore 双向同步、preload JS/config、用户提交/取消。
- 修复 cancelVerificationAttempt：取消时写空结果并 unpark waiter，避免验证线程遗留至五分钟超时。
- 新增 registry lifecycle 与 cancellation 回归源码。测试/编译/模拟器/真实书源 E2E 未运行。
## 2026-12-21 — 第三类第三阶段：双 composition root request adapter parity（专属登记 301；未验证）

- 两生产根统一通过 createLegadoJavaAjaxRequestAdapter 创建 java.ajax adapter，保留 raw 与 login-session-wrapped transport wrapper 差异，共用 request construction 与 limiter policy。
- 新增 SourceRequestPolicyCompositionParityTest 比较两 wrapper 的完整 SourceHttpRequest（timeout/callTimeout/redirect/retry/body/header）。生产 nested host callback 仍默认关闭；PoC-3 六门禁未运行。
## 2026-12-21 — 第三类第三阶段：恢复 nested AJAX PoC-3 生产启用门禁（专属登记 300；未验证）

- 撤回未经 PoC-3 六项门禁验证的 production callback 注入；两个生产 composition roots 默认保持 sourceAjaxHostCall=null，真实 BaseSource callback 仅由显式 opt-in runtime 测试使用。
- Nested URL-js/bodyJs integration test 显式 opt-in；default factory test 断言 fail-closed 且不发请求。两个生产根通过同一 createLegadoJavaAjaxRequestAdapter；contract test 锁定双根默认关闭。
- PoC-3 门禁未运行，生产功能不得启用；未运行 Gradle/JUnit/CI/构建。
## 2026-12-21 — 第三类第三阶段：视频 playlist header resolver 调用链（专属登记 299；未验证）

- 修复 JSON playlist 的裸 DataSource 绕过 ResolvingDataSource 问题；每个播放项现在通过共享 cache/resolver/SourceRequestClient，正确解包并应用 source headers。
- 新增 playlist factory source-contract regression；已有 resolveDataSpec tests 覆盖 header payload 解码。测试/编译/模拟器/CI 未运行。
## 2026-12-21 — 第三类第三阶段：视频播放列表/进度/系统媒体控制（专属登记 298；未验证）

- Media3 视频入口现在识别 JSON URL 列表，并对每个播放项使用相同 source headers；单 URL 保留原路径。
- 按 sourceKey+URL 保存/恢复播放 window index 与 position，播放完成清理；MediaSessionCompat 接入系统 play/pause/seek/previous/next。
- 上游 VideoPlayService 前台 overlay/通知、完整选集/播放规则、GSY 手势特效仍未迁移。测试/编译/设备/CI 未运行。
## 2026-12-21 — 第三类第三阶段：BaseSource.ajax 双 composition root 与 timeout 闭环（专属登记 297；未验证）

- `SourceAjaxHostCall` 统一携带 `callTimeoutMillis`；生产 callback 将显式 timeout 传入 `SourceRequestFactory`。
- `BadcatSourceHttpGatewayFactory` 和实际 App `BadcatReadingEngineFactory` 都注入相同 nested URL/js/bodyJs host callback；BaseSource `java.ajax()` 真实入口已接入该可选 callback，无 callback 继续 fail-closed。
- Factory E2E regression 覆盖嵌套 URL/js/bodyJs 和 1234ms timeout；新增双 composition root 注入契约测试。SourceHelp 动态 headers 在 source navigation context 下解析。测试/编译/CI 未运行。
## 2026-12-21 — 第三类第三阶段：source-aware Media3 视频播放入口（专属登记 296；未验证）

- `JsExtensions.openVideoPlayer()` 实际调用 `SourceHelp` 启动新 Media3 PlayerView Activity；共享 `ExoPlayerHelper` / `SourceRequestClient` 传输，不创建第二 HTTP 客户端。源动态/登录 headers 与 CookieStore cookie 透传。
- `SourceNavigationBoundBaseSource` 保留导航上下文；自定义 Java host 通过 source key/raw JSON/context 还原 source 后复用同一播放入口。float mode 使用 Android PiP。
- 新增 source-aware 播放请求测试。完整上游 VideoPlayService overlay、播放列表/选集、进度保存、媒体通知/MediaSession 和 GSY 特效仍未迁移。测试/编译/CI 未运行；未构建 APK 或访问服务器。
## 2026-12-21 — 第三类第三阶段：接通真实 BaseSource.ajax 到可选 nested host seam（专属登记 295；未验证）

- `JsExtensions.ajax(url, callTimeout)` 现在从 runtime request-context-bound `BaseSource` 识别内部 nested host capability；无 capability 时仍保持 AnalyzeUrl 的 URL-js/bodyJs fail-closed。
- 将可选 `sourceAjaxHostCall` 安装到实际 pinned BaseSource view，复用 fresh nested bindings、活动 Rhino Context/thread、单次 source Mutex 和 transport-only RhinoSyncHttpBridge；显式 callTimeout 贯通 request contract。
- 真实 BaseSource `java.ajax()` runtime 回归及 adapter callTimeout 回归源码已添加。测试/编译/CI 未运行；不构成 PoC-3 门禁通过。未构建 APK、未访问服务器或原始 APK/数据。
## 2026-12-21 — 第三类第三阶段生产 java.ajax 嵌套脚本接线（未验证）

- BadcatSourceHttpGatewayFactory 注入 nested host callback；同一 Rhino scope 中执行嵌套 {{...}}、URL-option js、一次限速 HTTP transport、bodyJs。
- 不重新获取 source Mutex；direct adapter 未接 host callback 时仍 fail-closed；webView/dnsIp/resolveIp/binary type 仍未支持。
- 新增 factory 集成回归，修正 HTTP 非 2xx StrResponse 语义测试。NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 Rhino Java 浏览器/验证码宿主接线（未验证）

- 将 startBrowser/startBrowserAwait/getVerificationCode/showBrowser 从 fail-closed 改为 source-aware 生产调用，透传 source key/JSON/navigation context；分别接入 SourceVerificationHelp、WebViewActivity、VerificationCodeActivity、BottomWebViewDialog 和 Refetch AnalyzeUrl。
- 恢复 ReadBookConfig/ThemeConfig JSON 与 Map 读取。java.openVideoPlayer 仍等待播放器 UI/service owner 迁移。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第二类原生高亮间距补齐前置图片 after-inset（全局登记 1903；未验证）

- 对照 pinned `HighlightSpacing.resolve`，补齐高亮 run 前方最近图片的 trailing after-inset；保留图片 intrinsic 宽度与 UTF-16/source-map 坐标，并将额外 advance 应用到同一实测行后续列。
- 将 viewport content width 接入真实 `LegadoPageReaderLayoutCoordinator`；超出行宽或遇到未知列类型时拒绝发布原生布局，保留既有 WebView 回退。
- 新增 Android regression 覆盖前置图片间距、图片宽度/源位置不变及溢出 fail-closed。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-21 — 同步第二类阅读器登记 1901

- 将第二类专属编号 358／全局登记 1901 的 text-indent 正则转义修正同步到 `02-READER-INDEX.md`。源码修复已在当前 main；既有 JVM regression 覆盖合法 `12px/9pt` 与拒绝 `2em`。
- 本次仅补齐索引，不改动阅读器源码或测试；Gradle/JUnit/Android 编译、API 28/35、真实章节 E2E 均未运行，未启动 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 BottomWebViewDialog 通用 UI owner 迁移（未验证）

- 恢复 pinned BottomWebViewDialog 类及 ThemeOverlay 样式，接回 JsExtensions.showBrowser / SourceLoginJsExtensions 现有调用点；复用 dialog_web_view 布局和 WebViewPool。
- 新增/迁移 dialog lifecycle 与 BrowserDialogRequest 单元契约测试。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段书源验证浏览器 Activity 接线（未验证）

- 迁移 pinned WebViewActivity/WebViewModel 和布局、菜单、刷新图标；BaseActivity openBrowser 启动 Activity 并透传 source、URL、title、save/refetch/html/attempt key；Manifest 注册。
- 新增 browser host Intent、Activity attach/checkResult、Model 双结果回传路径测试。
- 独立 BottomWebViewDialog 与通用 rule webView UI 仍是不同入口，不混为已完成。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 AnalyzeUrl 非 2xx 响应语义修复（未验证）

- java.ajax 对 HTTP 4xx/5xx 保留真实响应状态、状态文本和正文，不再误判为 transport NETWORK failure；bodyJs 仍在单次请求后执行。
- 新增 HTTP 503 + bodyJs 回归源码。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段验证码 UI 宿主接线（未验证）

- BaseActivity onResume/onPause 注册/清理 Activity-owned SourceVerificationUiHost。
- getVerificationCode 通过现有 VerificationCodeActivity 传递 imageUrl、source identity/type 和 verificationResultKey；主线程 dispatch 异常会回传调用端。
- startBrowser/startBrowserAwait 仍 fail-closed，未声称 BottomWebViewDialog 或交互式浏览器完成。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段嵌套 Rhino/source Mutex 集成回归（未验证）

- 新增 runtime 集成测试：在 evaluate 持有 source Mutex 时经 sourceAjaxHostCall 执行 nested evaluator；断言同一 Rhino Context/线程、子作用域隔离、共享 source/java bindings、锁请求仅一次且不会死锁。
- 同步 PoC-3 Gate 1 的审计映射。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段规则 WebView 异步 JS bridge 生命周期修复（未验证）

- 修复 `BackstageWebView(isRule=true)` 以 `activity=null` 创建 `WebJsExtensions`，但 `request()` 依赖 Activity lifecycleScope 并提前 return，导致注入异步 API Promise 永不完成的问题。
- request 优先绑定宿主 navigation Job，无 Activity 时仍可执行；有 Activity 的普通宿主回退 lifecycleScope。IO 执行、取消传播、WebView.post 回 UI 线程回调，并在宿主取消/视图替换后抑制旧页面回调。
- 更新 WebJsExtensionsContractTest。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 Rhino 超时/取消优先级回归（未验证）

- 增加普通 CancellationException 包裹 TimeoutCancellationException 的 Rhino cause-chain 测试；parent Job 仍 active 时应归类 RULE_TIMEOUT。parent Job 已取消时，ensureActive 优先传播外部取消。
- 同步六项 PoC-3 gate 测试映射与审计说明。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 StrResponse/ajaxTestAll 错误语义修复（未验证）

- ajaxTestAll 按 pinned AnalyzeUrl test-mode 语义将传输异常转换为 StrResponse，并用 callTime 返回 -2/-3/-4/-5/-6/-1/-7 错误码；HTTP 5xx 仍保留真实状态码与响应 body；普通 ajaxAll 继续抛出原始传输异常。
- ReadingEngineFactory 共享请求回调保留底层 IOException/CancellationException/IllegalArgumentException。
- 新增错误码矩阵、HTTP 503 与 ajaxAll 错误传播回归源码。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 AppConfig worker-count host 接线补记

- SharedPreferencesRhinoSourceHostCapabilities.threadCount 直接读取 AppConfig.threadCount，移除旧 custom settings 字段；服务契约矩阵已同步。
- 旧 legado_http_settings 值仅在 PreferKey 目标键不存在时迁移。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 Legado threadCount/User-Agent 偏好源对齐（未验证）

- AppConfig.threadCount 读写 PreferKey.threadCount（默认 32），userAgent 读写 PreferKey.userAgent 并按 Cronet_Main_Version 回退；Rhino batch host 使用 AppConfig.threadCount。
- 旧 legado_http_settings 的 threadCount/userAgent 仅在新键不存在时迁移，不清除旧数据。
- Android preference 回归源码覆盖默认值、一次迁移、写回与 host 读取。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 Jsoup CookieStore/代理边界修复（未验证）

- Jsoup helper 不再把精确小写 proxy 头解析成 AnalyzeUrl transport proxy；请求保留该普通 header。Jsoup request 取消 AnalyzeUrl synthetic source-key CookieStore namespace，只保留域名 CookieStore load 与 CookieJar marker 控制的保存。
- SourceRequestFactory 增加默认保持旧行为的 extractProxyHeader 开关，Jsoup 调用显式关闭；网络异常保留 IOException/CancellationException 等原始 cause。
- 新增 factory 与本地 HTTP CookieStore 回归源码。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段隔离 Jsoup 与 AnalyzeUrl 请求头策略（未验证）

- Jsoup 请求不再被共享 client 的 HttpHelper application interceptor 追加 Keep-Alive、Connection、Cache-Control 默认头；普通 AnalyzeUrl 请求维持原有策略。
- 扩展实际网络请求头回归源码，覆盖 Jsoup 显式 gzip 请求，检查 Keep-Alive/Cache-Control 不再被额外注入。
- responseCharset 解码改为显式 Charset.forName lambda。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 pinned Jsoup 响应解析器/字符集修复（未验证）

- 响应适配器按 Content-Type 选择 HTML/XML parser；parse 从保留字节读取并允许 Jsoup 识别文档编码；body/readBody 随 charset(String) 更新解码。
- 修正 281 新增 transport 测试中的 HTTP 行结束符；将 SourceHttpRequest 的 Jsoup 专用字段移动到构造器尾部，避免改变既有位置参数。
- 新增 XML/Atom parse、StreamParser 和 GBK charset 回归源码。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器。

## 2026-12-21 — 第三类第三阶段 pinned Jsoup HTTP 状态/压缩/响应上限语义修复（未验证）

- 对齐 Jsoup 1.23.2：默认 HTTP 状态检查（200–399 返回、其余抛 HttpStatusException）、显式 gzip/deflate 解压但保留原响应头、解压后 2 MiB 默认响应上限，以及 timeout=0 无限等待。
- 为 Jsoup 请求添加专用 transport 标记，避免普通 AnalyzeUrl 显式 Accept-Encoding 的原始压缩字节语义被改变；普通透明 gzip/deflate/br 仍走既有分支。
- 新增 BaseSource 状态码回归与 transport gzip、2 MiB 上限、零超时回归源码。测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器或修改原始 APK/数据。

## 2026-12-21 — 第三类第三阶段 pinned Jsoup 默认请求头语义修复（未验证）

- 固定 Jsoup 1.23.2 的 `HttpConnection.Request` 默认请求头为 `Accept-Encoding: gzip` 与 `HttpConnection.DEFAULT_UA`；`headers(Map)` 对同名头执行大小写不敏感覆盖。
- BaseSource 的共享 Jsoup 请求桥现先注入这两个默认值，再应用书源显式 headers，并保留 CookieStore marker；避免无显式 UA 时发送 OkHttp 默认 UA。回归源码覆盖普通源 GET/HEAD/POST、纯 JS GET 以及小写自定义头覆盖。
- 测试/编译 NOT RUN；未触发 CI、未构建 APK、未访问服务器，未修改 workflow、原始 APK 或原始数据。

## 2026-12-21 — 第三类第三阶段 pinned BaseSource Jsoup helper 共享 transport 接线（未验证）

- 发现正常源的 pinned BaseSource/JsExtensions.get/head/post 仍直接走 Jsoup.connect，绕过现有 SourceRequestClient 与 RhinoSyncHttpBridge；纯 JS runtime 绑定也继承该路径。
- 为 request-context-bound BaseSource 增加同步 Jsoup host callback，通过现有 RhinoSyncHttpBridge 调用 sourceHttpRequestForJsoup；保留显式 headers、CookieStore marker、timeout 和 Jsoup Connection.Response。纯 JS runtime JsSourceEngine 委托同一 BaseSource binding。
- 新增普通源与纯 JS 源 GET/HEAD/POST runtime regression，检查请求参数、CookieStore marker 和 transport worker 不持有 Rhino Context。测试/编译 NOT RUN；不启动 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 2026-12-21 — 第三类第三阶段生产限流包装器接线（未验证）

- 将 `ConcurrentRateLimiter.getConcurrentRecord()` 接到 `SourceRequestRateLimiter.reserveBatch`；新增同步 `getConcurrentRecordBlocking()`，并让 `withLimitBlocking` 直接走阻塞预留路径，移除包装层的 `runBlocking` 等待。
- 现有 BookContent / JsSourceBook 批量入口与 JsExtensions get/head/post 入口因此使用新增契约；批内 AnalyzeUrl 请求仍单独 admission，共享 source-key 限流记录。
- 新增 app adapter regression 覆盖 batch/request/blocking 分流与参数透传。测试/编译 NOT RUN；不启动 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 2026-12-21 — 第三类第三阶段源限流器阻塞/批次预留契约补齐（未验证）

- 对齐 pinned `ConcurrentRateLimiter`：增加共享同一 source-key 记录的同步阻塞等待，以及批次单次预留接口；批内 java.ajax 请求仍单独执行 per-source admission。
- 新增阻塞窗口滚动、批次预留 + nested request 双重 admission、阻塞批次路径回归源码。
- 不接入第五项 `BatchContentContext` 生命周期，不开放 nested Rhino 生产回调；测试/编译 NOT RUN。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-21 — 第三类第三阶段 nested java.ajax 应用层门禁回归补充（未验证）

- 新增一项 runtime-level seam regression，将真实 `RhinoSourceScriptRuntime`、`LegadoJavaAjaxRequestAdapter` 与 fake request client 串联，覆盖 URL-js → transport → bodyJs 顺序、同一 Rhino caller thread/Context、source-global 跨阶段状态、外层 lexical/result 隔离和 source Mutex 仅获取一次。
- 仅增加测试源码；测试/编译 NOT RUN。生产 composition roots 未接入 `sourceAjaxHostCall`，不代表 PoC-3 六项门禁通过或 nested AJAX 已启用。

## 2026-12-21 — 第三类第三阶段 java.ajax URL-option js 返回值上游语义修复（未验证）

- 固定上游 `AnalyzeUrl` 对 URL-option `js` 的返回值仅在非 null 时调用 `toString()` 并替换 URL；不额外 trim，也不在脚本阶段拒绝空字符串。
- 本地 `LegadoJavaAjaxRequestAdapter.prepare()` 已移除额外裁剪和空字符串拦截；null 保留原解析 URL，非 null 原样进入统一 URL 请求构造。新增两项针对性回归源码。
- 测试/编译 NOT RUN；不代表 PoC-3 gate 通过或生产 nested AJAX 已启用。未启动 CI、未修改 workflow、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 五大类任务边界重整（仅分类与文档迁移，不改变完成状态）

- 按唯一职责重新划分五大类：第一类 Badcat UI；第二类原生阅读器/分页/排版；第三类 Legado 运行时；第四类 AdBlock/AdMark；第五类 PPRule（小说、漫画、视频）。权威定义见 `docs/PROJECT-TASK-CATEGORIES.md`。
- 修正第三类第六项：仅为 Legado Android 宿主接入与引擎端到端验收，不再包含 Badcat UI 集成或原生阅读器分页。
- 将此前误登记在第三类索引中的 24 条可识别阅读器/分页记录，按原编号和原文迁入 `02-READER-INDEX.md`；第三类索引保留 Legado 运行时记录。原始实现、提交、测试状态及历史编号不变；分类迁移不代表功能完成。
- 本次只修改分类/索引/架构文档；未运行测试、未构建 APK、未启动 CI、未修改 workflow、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类核心第三阶段 BaseSource baseUrl 身份语义修复（未验证）

- 固定上游 `BaseSource.evalJS()` 将 `baseUrl` 绑定到 `getKey()`；`BookSource.getKey()` 返回 `bookSourceUrl`。本地运行时中该身份对应 `source.id`，而 `source.baseUrl` 是请求解析基址。
- 修正独立请求头脚本 evaluator 与 Rhino 内 BaseSource helper/login scope，均绑定 `source.id`；AnalyzeUrl 请求上下文保持原样。
- 更新回归覆盖 source identity 与 request base 不同的场景，包括动态请求头、`source.evalJS()` 和独立 header evaluator。测试/编译 NOT RUN；未启动 CI、未构建 APK、未访问服务器。第三阶段仍进行中。

## 2026-12-20 — 第三类第二阶段 AnalyzeUrl.getErrResponse 非法 URL 失败语义修复（未验证）

- 固定上游 getErrResponse() 不替换非法 URL；OkHttp Request.Builder().url(url) 的 IllegalArgumentException 直接传播。本地 localhost fallback 已删除并新增回归。
- 测试/编译尚未运行；不构成通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第二阶段 AnalyzeUrl 二进制/流式 HEAD 回退闭环（未验证）

- 固定上游 getByteArrayAwait()/getInputStreamAwait() 均委托 getResponseAwait()；此前本地两个入口绕过该方法，HEAD option 仍会发 HEAD，与上游 GET 回退不一致。
- 两个入口现在统一采用 POST-or-GET，保留 Data URI、共享 owned response、流关闭释放 owner 和单次限流；新增 HEAD→GET、POST 保留、响应内容与限流次数回归。
- 测试/编译尚未运行；不构成通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第二阶段 AnalyzeUrl.upload urlNoQuery 修复（未验证）

- pinned upload() 直接使用 urlNoQuery；原始 GET/HEAD URL 的 query 在 AnalyzeUrl 初始化时已被剥离，而原始 POST URL 保留完整地址。上传适配器此前使用 resolved.url，可能保留本应剥离的 query。
- 已改为上传专用 resolved URL 使用 urlNoQuery、清空 urlForScript；新增带 query 的 GET 配置上传回归。
- 测试/编译尚未运行；不构成通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第二阶段补齐 HEAD 双路径回归（未验证）

- 新增 getStrResponseAwait(useWebView=false) 的 HEAD 回归，与 getResponseAwait() 的 HEAD→GET 回归配对，明确两条 pinned 上游调用路径语义不同。
- 测试/编译尚未运行；不构成通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第二阶段 AnalyzeUrl.getResponseAwait HEAD 回退修复（未验证）

- 固定上游 getResponseAwait() 仅将 POST 特判，其余方法（包括 HEAD URL option）均发 GET；文本响应 getStrResponseAwait() 的 HEAD 分支独立保留。适配器此前把 HEAD 传给共享 transport。
- 已将 getResponseAwait() 的请求方法收敛为 POST-or-GET，新增 live owned-response 回归；不改变文本响应 HEAD、限流和 Cookie 准备顺序。
- 测试/编译尚未运行；不构成通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第二阶段 AnalyzeUrl multipart upload 上游边界修复（未验证）

- 固定上游 AnalyzeUrl.upload() 直接使用 getClient().newCallStrResponse，不执行普通请求的 Cookie/headerMap 注入和 source 并发限流。当前适配器此前错误复用普通 request()。
- 已改为继续走唯一共享 SourceRequestFactory/SourceRequestClient，仅保留 source proxy 与 URL transport options，关闭 CookieStore/cookie jar、清空请求 headers、跳过限流；保留 multipart 字段与文件数据。新增上传请求边界回归。
- 测试/编译尚未运行；本记录不是兼容通过或阶段完成证明。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 2026-12-20 — 第三类第一阶段针对性验证前的编译阻塞修复（未验证）

- 检查必读清单后确认当前 main 为 `d6a4b8159f75b95474b5e2b6065bf725f8a932c5`，第三类专属索引最新为 265；本次修复另记第三类专属 266，不写入全局登记簿。
- Run #506 的 `:integration-contract:compileKotlin` 首个任务失败，报错为模板解析器未声明的 `expressionCount`，以及 nullable `ResponseBody?` 传入非空 builder 参数。已按现有 pinned 兼容测试修复两处并补充 204 无 body 回归。
- 目标测试与编译尚未运行；第一层未通过。后续步骤被首个编译任务阻断。无 workflow 修改、无 CI 重跑、无 APK/服务器/原始数据操作。

## 1897 — 统一标题 TEXT 图片与正文的占位列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2318cdf63f55d07eeb9c8a847a63b25ebd7f1908`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：正文行内图片统一使用 `measureText("袮") * 1.5556` 作为 pinned `reviewCharWidth`；标题行内图片却按实际 placeholder glyph 测量再乘 1.5556。对 `TEXT` 标题图片占位符 `꧁`，这会产生与正文及上游 `getTextWidthsCompat(..., reviewCharWidth)` 不一致的列宽，影响标题换行、对齐和图片绘制/点击命中几何。
- 修复：将占位宽度比例提取为共享常量；标题和正文统一基于 `袮` 的字宽计算 reviewCharWidth，保留 UTF-16 一格占位、图片源和 click 行为。
- 新增 Android instrumentation assertion，锁定 `TEXT` 标题图片列宽与共享 pinned reviewCharWidth 一致。未运行测试/编译/API 28/35；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1896 — 允许无原始尺寸的 HTML TEXT 行内图片进入原生分页（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `f0edd4dcaee4bae64df6571d7339a6f2bdd0bde6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML Spanned parser 在尺寸缺失时给 ImageSpan 1px 透明 Drawable；布局生产器又在判断 inline/TEXT 之前强制要求原始尺寸，导致本应由行内文本占位宽度承载的 TEXT 图片直接退出原生分页。固定上游 TextChapterLayout 将 HTML ImageSpan 作为行内 ImageColumn，列宽来自 StaticLayout 字符测量；ImageColumn 绘制时再按列宽/行高调用 ImageProvider，不要求 ImageColumn 持有图片原始尺寸。
- 修复：解析 HTML 时为无尺寸 ImageSpan 提供基于当前 TextPaint 的占位字形宽度和字体行高；TEXT 图片在缺少 intrinsic size 时仍生成 nullable-imageSize 的行内 ImageColumn，沿用现有 source map、点击命中、阅读进度/朗读位置和 reader 图片请求链。非行内/独立图片仍要求真实尺寸，缺失时继续 fail-closed 到 WebView，不伪造尺寸。
- 新增 Android instrumentation regression：覆盖无尺寸 HTML TEXT 图片仍发布原生行内图片列、列宽等于测量占位字形、click/source-map 保留；并覆盖无尺寸 standalone 图片仍拒绝原生分页。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1895 — 固定漫画图片请求上下文并合并重复的 Reader detach 清理（SOURCE + REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `55b327f7e7cc51e8f19b0bb6323e0dd443c77216`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：漫画 Glide 请求在 fetcher 执行时才读取全局 `MangaImageContext`。如果阅读器在请求排队期间切换漫画书籍，旧 URL 可能使用新书的 Book/BookSource 进行 AnalyzeUrl 和 ImageUtils.decode，缓存身份也无法区分同源不同书的书籍级解密结果。
- 修复一：在 `buildLoadData` 时原子捕获 Book/BookSource snapshot，将 bookUrl、source key 纳入 Glide source/disk cache key，并将同一 snapshot 传给 fetcher；请求解析、限速、cookie 和解密始终使用该请求所属上下文，不再在异步执行时读取可变全局状态。
- 根因二：`LegadoPageReaderView` 存在两个同签名 `onDetachedFromWindow` override，属于 Kotlin 编译级重复声明；较早的 override 还会遗漏模拟页 bitmap 与 review icon bitmap 清理。
- 修复二：删除不完整重复 override，保留统一 detach 清理路径；新增 contract regression 锁定唯一 override 及图片请求、模拟页和 review bitmap 的生命周期清理。新增 Android regression：锁定同 URL 不同漫画 Book 的 cache key 隔离，并直接构造 fetcher、在异步请求启动前切换全局 MangaImageContext，验证实际 HTTP source/header 仍来自创建请求时捕获的 Book/BookSource。
- 源码与回归测试已写入 main；Gradle/JUnit/Android 编译、API 28/35 和真实跨书漫画图片 E2E 均 NOT RUN。未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1894 — 将书源身份与图片解码模式纳入 Glide 磁盘缓存键（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `62a0c280ead2723d513e3539b8d63be03db6e375`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：SharedGlideUrlModelLoader 的 `sourceOriginOption` 和 `mangaOption` 使用 Glide memory-only Option，但 fetcher 的 source key 仅为 `ObjectKey(model)`。同 URL 在不同书源下可能走不同 ReadingEngine 请求/图片解密路径，磁盘数据缓存却仍共享同一键。
- 修复：新增稳定的 `SharedGlideUrlCacheKey`，保留 GlideUrl 自身 URL/headers 摘要，并把 sourceOrigin 的 null/非 null、UTF-8 长度和值，以及 manga 解码模式纳入磁盘 key；请求 fetcher 继续使用同一份已解析 options，避免缓存身份与实际 transport 分叉。
- 新增 Android regression，验证同 URL 不同 sourceOrigin、同 source 不同 manga mode 得到不同 source key。测试、编译、API 28/35 和真实跨书源图片 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1893 — 高亮邻接间距不再压缩图片列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `813d90d6b8e20e3d74e1725033be33f1407f8676`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `LegadoPageHighlightSpacing.reserveAdjacentImage` 通过缩短 ImageColumn 的 start/end 来腾出高亮间距；固定上游 `HighlightSpacing` 将相邻图片 Insets 合并为最大 before/after，随后以原 contentWidth 保留完整图片列宽，不能把图片横向压扁。多段高亮邻接同一图片时，逐次修改还会累积缩窄。
- 修复：改为按 (line,column) 聚合最大 before inset，在所有高亮 run 计算完成后整体平移图片列的 start/end，保持原宽度和纵横比；图片位于高亮文字之前时不再错误缩窄图片。UTF-16 位置、点击范围和图片源不变。
- 新增 Android regression 覆盖图片宽度保留、多个高亮 run 取最大间距而非累加、图片前后两种邻接方向。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1892 — Glide 解码失败时回退到固定上游 ImageProvider（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `a27681c5c263a161b7d59e07ed6320bb5c8ea4af`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 Canvas reader 的 Glide `onLoadFailed` 只尝试缓存 SVG；非 SVG 的损坏/不支持图片会从 target 集合移除后直接留白。固定上游 `ImageColumn.draw` 始终调用 `ImageProvider.getImage(book, src, columnWidth, lineHeight)`，其解码失败会返回 Legado 的错误图片占位。
- 修复：SourceBookActivity 将真实 `Book` 作用域的 `ImageProvider.getImage` 注入 ReaderView；请求遍历保留所属测量行高度，Glide 失败后在 IO 线程按列宽/行高调用上游 provider，将返回 bitmap 复制为阅读器独立资源后写入同一 LRU。request-generation、LAZY fallback Job 登记/身份清理、SVG intrinsic fallback、章节清理和 View detach 生命周期保持不变。
- 新增 reader contract regression，覆盖 Activity→View 注入、列宽/行高、IO 解码、独立 bitmap 复制及请求代次/Job 清理。测试、编译、API 28/35 和真实 EPUB/PDF/MOBI/SVG 章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1891 — 使用 HTML 解析器同源规则收集正文图片尺寸输入（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `4c9f00375303e42380deeedc04c46487717ce376`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：Activity 在布局输入解析前仅用双引号正则提取 `<img src="...">`；实际 HTML Spanned parser 支持单引号、无引号、大小写不敏感及实体解码。格式合法但非双引号的图片因此未进入 ImageProvider 尺寸解析，随后 HTML ImageGetter 只能得到 1px 透明占位尺寸，破坏真实图片排版。
- 修复：在实际 parser 内新增同源 `collectImageSources`，沿用相同的 tag-end、attribute、entity-decoding 规则，忽略注释/script/style 内容；SourceBookActivity 的真实图片尺寸输入链改用该收集器，标题图仍单独纳入。
- 新增 Android regression 覆盖单双引号、无引号、实体解码、注释/script/style 排除和去重。测试、编译、API 28/35 和真实 HTML 图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1890 — 去重 SVG 回退任务并保护跨章节同 URL 的任务所有权（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2c84a49f14cca9d9347f9c955665635d06f49014`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：Glide 失败后启动的 SVG 解码任务没有在请求入口去重；滚动/预取再次遇到同一图片时会重复发起 Glide。任务完成/取消时按 URL 无条件删除 map 项，还可能误删新章节同 URL 的新任务，导致新任务脱离章节清理集合。
- 修复：请求入口将已登记的 SVG fallback 视为同一 URL 的在途请求；fallback 使用 LAZY 启动，先登记后运行；finally 仅在 map 仍指向自身 Job 时移除，保证取消、异常、成功均收尾且旧章节不能移除新章节任务。
- 新增 contract regression 覆盖 fallback 去重、先登记后启动和 Job 身份保护。测试、编译、API 28/35 和真实 SVG 章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1889 — 保留普通翻页间的图片缓存并限定完整清理生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `9897dacad923ef7f8d690b78eaa2c074af023a73`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：普通分页调用 `setPage()` 时默认执行 `clearImageRequests()`，同时递增请求代次、取消所有未完成图片请求并清空 8 MiB LRU；因此已解码图片在翻页后无法复用，跨页图片和预取请求也会被无谓取消。
- 修复：移除普通页面导航对整组图片资源的清理；当前章节内的请求继续受同一 request generation 管理，LRU 继续跨页复用。完整清理仍保留在 `clearChapter()` 和 `onDetachedFromWindow()`，章节身份/生命周期边界不变。
- 新增 contract regression，约束普通 `setPage` 不清空缓存/请求，同时章节清理和 View detach 仍执行完整清理。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1888 — 闭合 Glide 成功图片的资源所有权与 View 生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `291fbdb6bd7b1c4ac40a80cd3dfed55bfa5bf590`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Glide `CustomTarget` 在 `onResourceReady` 后仍持有解码资源，旧实现立即从 `targets` 移除 target，导致后续翻页/切章/Activity detach 时 `clearImageRequests()` 无法清理已成功的请求，资源所有权脱离 View 生命周期。
- 修复：成功回调先复制为阅读器 LRU 独立持有的 ARGB_8888 bitmap，再从 target 集合移除并显式 Glide.clear；clear 回调发生在 LRU put 前，避免误删新缓存。复制失败时保留 target 在受管集合中，使既有清理路径仍可释放原资源。失败/SVG 回退及请求代次逻辑保持不变。
- 增加成功资源复制、clear 顺序和失败复制保留受管 target 的 contract regression。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1887 — 修复无测量尺寸 SVG 图片回退的空值调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `930439c8815082c299567d4070cd1eecbe2538b1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegadoPageImageColumn.imageSize` 按模型契约允许为 null（例如 HTML/本地图片尺寸无法预先解析）；1886 的 SVG 失败回退却直接读取 `imageSize.widthPx/heightPx`，仍有 Kotlin 可空类型编译错误，并会阻断这类图片的回退。
- 修复：SVG 回退在同一书籍缓存文件上读取 SVG intrinsic size；测量尺寸存在时按测量宽高约束栅格化，缺失时使用 intrinsic 宽度并保持原始纵横比；无效/不可读尺寸安全返回 null，不伪造尺寸。Glide 正常解码、sourceId/request-generation fencing 和 detach 清理不变。
- 回归契约覆盖 nullable imageSize、intrinsic-size fallback 与 fail-closed；测试/编译/API 28/35/真实书籍 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1886 — 修复原生阅读器图片请求作用域并闭合 SVG 回退调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `fb2338f876ec6a7774139c3b1237a82b8ed41ff0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：`requestImage(url)` 的异步 Glide 回调引用了方法作用域之外的 `cachedFile` 与 `column`，但两者原先在目标对象之后/其他方法上下文中定义，SVG 解码尺寸和缓存文件并未与请求绑定；该实现存在编译级错误。
- 修复：页面请求保留去重后的不可变 `LegadoPageImageColumn`；请求开始时捕获该列的尺寸与书籍作用域缓存文件，再创建 Glide target；SVG 失败回退只使用同一列尺寸和同一缓存文件；保留 sourceId、request generation、View detach 清理与 Glide source-origin 选项。真实 `SourceBookActivity → BookHelp.getImage → setImageFileResolver → ReaderView` 调用链无需旁路。
- 更新 reader contract regression，锁定列上下文传递、缓存文件先于异步 target 捕获、尺寸绑定及按 source 去重。
- 测试、编译、API 28/35 和真实 EPUB/PDF/MOBI/SVG 章节验收均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1885 — Preserve supported font-variant-caps in saved reader CSS profiles (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `af60eef088874c5154d7f5cf03dc44ebfdcf6569`。
- The native HTML span parser already supports `font-variant-caps: small-caps`, but the saved-profile sanitizer omitted the property and removed it before the native bridge. Added it to the shared CSS profile allowlist so WebView rendering and native profile projection retain the same supported declaration.
- Added a JVM projection regression. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

## 1884 — Reconcile current native-reader open items with already-landed stylesheet/font-provider work (STATUS + CHECKLIST CORRECTION)

- 日期：2026-12-20；核对当前 main 与记录 1864、1876、1877–1883。
- Corrected the concise status summary: linked/external stylesheet resolution and source @font-face/custom font loading are implemented in source; their authenticated fixtures and API 28/35 rendering remain unverified, not unimplemented. Current open work is narrowed to advanced pseudo rules, broader CSS/layout-box parity, mixed/plain user-profile CSS, local EPUB/MOBI/PDF/SVG decode E2E, title-image/custom-font raster parity, ZhLayout metric/padding and remaining HighlightSpacing combinations.
- No code, CI, workflow, build/APK, server or device action.

## 1883 — Saturate extreme HTML highlight insets without integer overflow (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- The residual left/right HTML highlight inset sum uses Long arithmetic before applying the line-width cap, preventing Int overflow from extreme finite values.
- Added a Float.MAX_VALUE regression. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

## 1882 — Match upstream HTML highlight paragraph insets without double-counting page margins (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Compared pinned `TextChapterLayout.highlightLineInsets()` and `setTypeHtml()`: the upstream LeadingMarginSpan reserves only the deficit beyond existing left/right page padding. The native HTML producer previously reserved twice the full edge padding, over-narrowing lines whenever the configured page margins were nonzero. The measured HTML path now carries both viewport margins through the live coordinator/body producer and computes `max(edge-left,0)+max(edge-right,0)`, capped to the available line width.
- Added Android regression coverage for asymmetric margins, margins already larger than the highlight edge, and the width cap. Tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.

## 1881 — Fail closed for reader container rules that cannot be represented without wrapper nodes (SOURCE + REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；基于 main `b9189365d6a0d3dd94ecac3dd2b751ba6277fc5f`。
- Further cascade review found that mapping an exact `.reader-content`/document-root rule to universal `*` would apply inherited container styles directly to every nested element and could override nested author styles. Exact container-only selectors now remain on WebView; descendant selectors such as `.reader-content p` still project to the matching source fragment descendants.
- Added a regression for container-only fail-closed behavior. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

## 1879–1880 — Complete user CSS wrapper projection and correct descendant/direct-child selector normalization (SOURCE + REGRESSION UPDATED; NOT RUN)

- The native CSS profile path now removes the synthetic WebView `.reader-root` and `.reader-content` ancestors when matching the original isolated `<usehtml>` fragment; document-root selectors map to the fragment root. Header/title/footer selectors are rejected because those elements are owned by separate native title/layout producers.
- Corrected a double-escaped raw-string whitespace regex in wrapper removal and added direct-child selector coverage.
- JVM/Android regression sources are present; tests, compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/server/device action.

## 1878 — Strengthen the user-CSS live-pipeline contract and keep regression sources compile-safe (TEST SOURCE + CHECKLIST UPDATED; NOT RUN)

- 日期：2026-12-20；基于 main `2178e40483c377b0e25d37b148f597625faf7e33`。
- Corrected the native CSS projection JVM test to use its existing assertion imports and added a cross-layer contract test proving the active profile CSS value reaches the Spanned parser through the real Activity/input/coordinator/body/HTML producer chain.
- Tests and compilation NOT RUN. No CI/workflow/APK/server/device action.

## 1877 — Route compatible user reader CSS through the live native HTML pagination pipeline (SOURCE + REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0066462f0da6938a9617c842afc58f55b3dafa84`。
- Enabled user-profile CSS is projected from WebView `.reader-root` selectors to isolated `<usehtml>` fragments and carried immutably through Activity → LayoutInputResolver → LayoutInput → Coordinator → ChapterBodyProducer → HtmlLayoutProducer → Spanned parser. Rules merge after source CSS without injecting markup, preserving original UTF-16 source-map offsets; spans participate in StaticLayout measurement and Canvas draw.
- Native profile CSS accepts only text paint/metric properties already supported by the Spanned bridge. Unsupported selectors/declarations, layout-box properties, and mixed/plain-text chapters retain WebView rather than silently dropping styles.
- Added JVM projection/fail-closed tests and Android source-map/style-span regressions. Tests, compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/server/device/original-app/data action.

## 1876 — Resolve source CSS against the document's first HTML base URL (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `26b0907910cec4fffbe8a77644402eb50c2892c4`。
- Found a request-context gap in the real external stylesheet path: linked `<link href>`, inline `@import` and inline `@font-face url()` were resolved against the chapter URL even when the source HTML declared a first `<base href>`. The resolver now reads the first nonblank base href in document order, entity-decodes it, resolves it through the same Legado AnalyzeUrl BookSource/Book/BookChapter context, and uses the resulting HTTP(S) URL for linked stylesheets, imports and inline font-face URLs.
- Non-HTTP(S) base schemes fail closed; request-generation checks bracket base resolution. Added unit regressions for first-base selection, HTML entity decoding and scheme rejection. Tests NOT RUN; no CI/workflow/APK/device/server/original-app/data action.

## 1875 — Accept CSS line-height:normal as an explicit native no-op (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4b6b7020c151578755bc2bd0662b2b305a7749cf`。
- The line-height parser handled numeric and length values but treated `normal` as if no supported property had been parsed. A standalone valid `line-height:normal` therefore produced a null span spec and incorrectly forced the whole chapter to WebView. Added an explicit declaration-presence marker so normal is accepted without adding a LineHeightSpan or changing platform default metrics.
- Added an Android regression asserting no unsupported reason and no extra LineHeightSpan for normal. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1874 — Apply CSS small-caps font features in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dbabdf10f76708bba4e06f6269e9a3e8e11c0d40`。
- Added native support for `font-variant:small-caps` and `font-variant-caps:small-caps` by applying the OpenType `smcp` feature through a MetricAffectingSpan. The existing HTML producer already snapshots font-feature settings into measured columns and checks measure/draw parity, so this setting affects actual pagination and Canvas rendering. `normal` resets feature settings; unsupported variant modes remain fail-closed.
- Added Android regressions for both small-caps properties and unsupported all-small-caps. Tests, Android compilation and API 28/35 font rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1873 — Preserve quoted comment markers in source @font-face descriptors (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `33bf43788203048921caa0370ce7362eb35c3ba8`。
- The @font-face parser previously removed comments with a regex, which could delete literal `/*...*/` text inside quoted family names and font URLs. Reused the native parser's quote/escape-aware comment scanner for each font-face descriptor body; malformed unclosed comments remain fail-closed.
- Added a unit regression with comment markers inside both a quoted family name and URL, plus an ordinary removable comment. Tests NOT RUN; Android/JUnit compilation and actual font loading remain unverified. No CI/workflow/APK/device/server/original-app/data action.

## 1872 — Honor ordered CSS font-family fallback lists in native HTML spans (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e55f88b0421285fdf344ac01197a963c8bd4d04`。
- The native HTML CSS parser previously selected only the first comma-separated `font-family` value. A missing/unloaded custom family therefore rejected the entire native chapter even when a later generic family was valid; commas inside quoted family names were also split incorrectly.
- Added a quote/escape-aware family-list tokenizer and select the first available loaded `@font-face` family or supported generic family in declaration order (including the `system-ui` alias). Malformed lists and lists with no resolvable family remain fail-closed to WebView. This does not fetch additional resources or change user-profile CSS permissions.
- Added Android regressions for a quoted family name containing a comma followed by a valid generic fallback, and for malformed quoted input. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/server/device/original-app/data action.

## 1871 — Match CSS @font-face selection order for weight and style (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `705fab58f05351d51268a45fa1076c326b2ffa34`。
- Rechecking the native font-face selection found a parity gap: choosing the numerically nearest weight can select 700 instead of 900 for a requested 800 when both are present, depending on stylesheet order. Replaced nearest-distance selection with CSS weight matching order for 100–300, 400–500 and 600–900 ranges; an available requested italic/normal style is preferred before weight fallback, then Android applies the requested weight to the selected face.
- Added pure unit regressions for 800 tie-breaking, 500 fallback ordering and italic-style preference. Tests NOT RUN; Android/JUnit compilation and actual font raster behavior remain unverified. No CI/workflow/APK/device/server/original-app/data action.

## 1870 — Map CSS super/sub vertical alignment into native baseline spans (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1dc0306aebf28de8893555f648b83de85e0e9020`。
- Added native handling for CSS `vertical-align:super`, `sub` and `baseline`. Super/sub use Android's existing metric-affecting spans, so their baseline shifts are captured by the existing HTML column metric snapshot and carried into native Canvas drawing; baseline is a supported no-op. Unsupported top/middle/bottom/length values remain fail-closed rather than being silently mislaid.
- Added Android regressions for both baseline directions and for unsupported vertical alignment. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1869 — Bound relative CSS font and line metrics to prevent runaway page geometry (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1aa40c6e3e4352bc6d0fb5e4674f512b853a38c7`。
- Follow-up on record 1868 found that a raw-value ceiling alone still admitted `font-size:4096em`, `line-height:100em` and `letter-spacing:100em`; these are finite but can inflate measured text and page geometry by orders of magnitude. Relative font-size, line-height and letter-spacing scales are now additionally capped at 16× (or ±16em for letter spacing), while absolute px/pt values retain the 4096 authored-value ceiling.
- Extended the Android fail-closed regression with oversized relative values. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1868 — Bound native CSS metric values before StaticLayout publication (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d7f1abdbc6115b8f6dca81cacad1ad961ab266af`。
- Static review of the newly connected font-size, letter-spacing and line-height spans found that finite but extreme CSS numbers could still overflow TextPaint/StaticLayout metrics or create impractically large line advances. Added a shared 4096 CSS metric-value ceiling and reject out-of-range font-size, signed letter-spacing and nonnegative line-height values through the existing fail-closed native-to-WebView boundary.
- Added Android regressions proving oversized font-size, letter-spacing and line-height declarations do not publish native layout. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1867 — Apply source CSS line-height before native page measurement (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `115f361f230468d064c68cb56af6ad1071f7c689`。
- The native CSS span bridge now translates `line-height` values into a LineHeightSpan consumed by Android StaticLayout before page measurement. Supported forms are `normal`, unitless multipliers, percentages, em, px and pt; malformed/negative values remain fail-closed. Relative forms derive their line box from the active font metrics, so same-element font-size changes are reflected in pagination.
- The measured HTML producer already publishes line top/bottom from StaticLayout, so the resulting vertical metrics flow into immutable page columns and Canvas page assembly without a parallel layout path. Added an Android regression asserting a 2× line-height expands the measured line box. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1866 — Preserve CSS letter-spacing in native HTML pagination metrics (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a0ea28ec5583478ae4d38fcb147483e0d4ad02b3`。
- The native CSS span bridge now handles `letter-spacing` values used by real e-book stylesheets: `normal`, unitless zero, signed px/pt lengths and em lengths. Lengths are converted to Android TextPaint's em-based letterSpacing after the active font size is applied, so StaticLayout measurement and the immutable Canvas column snapshot share the same spacing.
- The HTML producer already snapshots letterSpacing into measured column metadata and validates measure/draw paint parity; this change connects the previously rejected CSS property to that live path rather than adding a separate renderer. Added Android regressions for positive px spacing after font-size and negative em spacing. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1865 — Preserve numeric CSS font-weight through native measurement and drawing (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d5c3e2a7d29fd746a3e45d5e1d47b4be03361519`。
- Follow-up through the live CSS span path found that the @font-face loader already parsed 100–900 face descriptors, but the actual CSS-to-Spanned parser accepted only normal/bold/400/700 and reduced every custom face lookup to 400 or 700. Valid rules such as `font-weight:500` and `800` therefore failed closed or selected the wrong face.
- CSS font-weight now retains the numeric 100–900 hundred-step value in the immutable span spec and calls Android's API-28 Typeface weight/italic overload for both custom and system families. The exact requested weight and inherited italic state flow into custom @font-face matching; normal/bold map to 400/700. Unsupported lighter/bolder and nonstandard descriptors remain fail-closed.
- Added Android regression coverage for 500 and 800 custom-font spans, asserting the Typeface weight applied to measurement/draw. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

## 1864 — Resolve embedded CSS imports and source-provided @font-face before native pagination (SOURCE + REGRESSIONS ADDED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5fcab3a7ecc2fb74ec29e8d800347f2a8071a975`。
- Embedded `<style>` `@import` statements now use the same bounded recursive `AnalyzeUrl` request context as linked stylesheets. Inline stylesheet content is keyed by a stable SHA-256 identity, preserving original document order and source-map offsets; print styles are skipped and unsupported media/syntax fail closed.
- Added source-provided `@font-face` resolution before pagination measurement. Relative font URLs are resolved against the stylesheet response URL; font bytes use the actual BookSource/Book/BookChapter request context and a bounded response stream (4 MiB per font, 8 MiB aggregate, 16 faces, 15-second request timeout). Loaded typefaces are carried in the immutable layout input and applied by the native Spanned measurement/draw path, with request fencing and a bounded source/book/resource/face cache. Missing, malformed or unsupported font resources keep the WebView fallback rather than publishing incorrectly measured native pages.
- Added regressions for inline stylesheet identity/import expansion inputs, relative font URL resolution, @font-face descriptor parsing and URL alternatives, custom Typeface spans and original source-map preservation. No CI/workflow/APK/device/server action.

## 1863 — Expand linked-stylesheet @import rules through the same Legado request context (SOURCE + UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main ee3dfdd83a8e015328670ccfe345a1ab7a8ddb9e。
- Linked external CSS now expands top-level `@import url(...)` and quoted imports recursively using the same `AnalyzeUrl` BookSource/Book/BookChapter context, resolving nested relative URLs against the imported stylesheet response URL. Screen/all imports are expanded, print imports are skipped, and unsupported media/syntax fail closed.
- Added quote/comment-aware import parsing plus bounds for depth (4), total CSS files (16), per-file size (512 KiB) and aggregate size (2 MiB); cycles and request failures fail closed to WebView. Embedded `<style>` @import and `@font-face` font loading remain open. Unit regressions added; tests NOT EXECUTED. No CI/workflow/APK/device/server action.

## 1862 — Remove stale fallback that blocked successfully loaded external stylesheets (SOURCE + EXISTING REGRESSION; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 578dfbe262c9d5af28494e1aa1dd11ee05e52dfb。
- Final call-chain review found the old unconditional `html-external-stylesheet-unsupported` gate still rejected every linked stylesheet after the new resolver had successfully fetched it. Removed that stale gate; a linked stylesheet now reaches the native CSS cascade when its source-context response is present, and still fails closed when the resource is missing.
- The external CSS Android regression already asserts the resolved color span and original HTML source offset. Tests NOT EXECUTED; Android/JUnit compilation and authenticated source fixtures remain unverified. No CI/workflow/APK/device action.

## 1861 — Load linked chapter stylesheets through the pinned Legado source request context (SOURCE + TESTS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main bf0bf3011dac7330db3d463f69eb7c05e179674d。
- Native HTML layout previously ignored `<link rel="stylesheet">` resources. Added a bounded resolver that fetches them through pinned `AnalyzeUrl` using the actual `BookSource`, `Book`, `BookChapter` and chapter base URL, with shared source headers/cookies and `useWebView=false`; stylesheet order is preserved relative to embedded `<style>` blocks.
- Active screen/all stylesheets are capped at 8 files, 512 KiB each and 2 MiB total, with a 15-second per-request timeout. Missing/failed/unsupported media or resources fail closed to the existing WebView reader; print/alternate/disabled stylesheets are skipped. Added extraction/order/bounds and external-CSS source-map regressions. Tests NOT EXECUTED; authenticated real-source CSS fixtures and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1860 — Close CSS pseudo-element selector scope and resolver context (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 69d4863d69df672c79e692af09951acbdc3f8585。
- Follow-up review found the pseudo resolver referenced the ancestor chain before its local declaration and the selector parser could accept class suffixes after a pseudo-element. Moved the captured ancestor context before the resolver and made pseudo-elements terminal in their compound; unsupported suffixes continue to fail closed.
- Added a regression for invalid `p::before.extra` selectors. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1859 — Support CSS ::before/::after generated text with synthetic source mapping (SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 820decc5a5886a99a99588c30927f9406b85b541。
- Embedded CSS pseudo-element selectors were previously rejected. The native parser now supports simple `::before`/`::after` content strings and `attr(name)`, applies supported color/font spans, and marks generated text as synthetic in the UTF-16 source/layout map. Unsupported counters, quotes, void-element pseudo content and unsupported pseudo styles fail closed to WebView.
- Added before/after rendering, attribute-content, style-span and source-map regressions. Tests NOT EXECUTED; Android/JUnit compilation, real book-source fixtures and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1858 — Fence native pagination against same-length chapter-content divergence (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 68b01b09e5b542645e09da2dffddec73690cf3ec。
- The live Activity previously checked only UTF-16 length between `ProcessedBookContent.textList.joinToString("\\n")` and `ChapterContent.text` before publishing native source/layout offsets. A same-length but different string could pass and make visible page content disagree with read-aloud, progress and source-map anchors.
- Native publication now requires exact equality after the CRLF/CR normalization used by `ReadAloudTextMap`, while retaining the UTF-16 length checks. Added a source-contract regression proving the content fence runs before Legado model resolution/layout. Tests NOT EXECUTED; no Gradle/CI/APK/device action.

## 1857 — Parse embedded CSS rule boundaries without breaking quoted delimiters (SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 68b01b09e5b542645e09da2dffddec73690cf3ec。
- The embedded CSS rule regex treated every brace as a rule delimiter and stripped comment markers even inside quoted strings. A valid attribute selector such as `[data-token="a{b}"]` could therefore be split into a malformed selector and lose its style.
- Replaced regex splitting with quote/escape/parenthesis/bracket-aware comment and rule scanning. Malformed/unclosed rule blocks and malformed declarations now fail closed to the existing WebView path instead of publishing a partial native style cascade. Added quoted-brace and malformed-block regressions. Tests NOT EXECUTED; Android/JUnit compilation and real-source CSS fixtures remain unverified.

## 1856 — Avoid double-reserving explicit highlight padding beside images (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9f6b8a203a72691b89704850b034c0f20489888a。
- Re-reading the pinned HighlightSpacing explicit branch exposed that explicit reserveTextSpace is already carried by text-column Insets/ReplacementSpan advances; upstream does not run the overlay-only adjacent-image shrink path for that branch. The local port incorrectly skipped this only for HTML cells and could double-reserve plain-text image spacing.
- The adjacent-image residual clearance now runs only for non-explicit overlay/PILL styles. Updated the 1853/1854 regressions to assert native glyph/metric advance through paragraph-edge padding while explicit text padding does not move the image a second time. Tests NOT EXECUTED; Android/JUnit and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1855 — Measure inline body images inside the surrounding text paragraph (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main c2f8104bcd2bf38d9965e36f4969f0fa8ca843fb。
- The body producer previously flushed text before each inline image, measured the one-character image placeholder as a standalone paragraph line, then measured the suffix separately. This split an upstream TextChapterLayout/ImageSpan inline run into multiple vertical lines even when the text and image fit together.
- Inline image placeholders now stay in the same measured paragraph invocation as surrounding prefix/suffix text, with per-offset width overrides and a source-position-preserving replacement to ImageColumn after layout. Only true standalone image styles split the paragraph. Added a regression requiring “before + inline image + after” to share a measured line and retain source-map mapping. Tests NOT EXECUTED; Android/JUnit compilation, mixed-image wrapping and real chapter rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1854 — Measure metric-highlight advances with the complete styled TextPaint (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9e76ae8de66ab858911e64c53e0ae6194f1bbcb3。
- Follow-up against pinned HighlightSpacing.Cell.advance found that metric-changing highlights (font size/letter spacing) were measured with only a changed textSize. The native path omitted the active highlight letterSpacing/font paint and used measureText rather than the pinned getTextWidthsCompat per-codepoint advance.
- The metric branch now builds the complete HighlightDraw paint, measures per-codepoint widths, sums the actual run advance and recycles the paint. Added a negative-letter-spacing regression proving the adjacent image receives the larger required clearance. Tests NOT EXECUTED; Android/JUnit and API 35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1853 — Use native glyph advance for HighlightSpacing clearance on justified lines (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9cd958d4d40c4df517fe8452434c46dc5cdca076。
- Compared local HighlightSpacing.cellPadding with pinned HighlightSpacing.Cell.padding: upstream subtracts Cell.advance, which prefers metric content width/native paragraph advance and only falls back to measured text. The native port instead subtracted the full column bounds, which can include justification stretch and therefore under-reserve the gap before an adjacent image.
- Changed the clearance calculation to use the same request-scoped native advance helper already used by neighbour traversal. Added a regression with a 100px justified text cell containing a short glyph followed by an image; expected clearance must follow glyph width, not the stretched column. Tests NOT EXECUTED; Android/JUnit and API 35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

## 1852 — Complete reverse sibling and empty-element CSS structural selectors (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main e4d03e58b4c743ee437bb634011710c07598d8a6。
- Added a lightweight prepass over normalized HTML tags to compute each element's total sibling count, same-type sibling count and empty-content state before the cascade runs. This keeps the existing linked previous-sibling chain and avoids quadratic sibling copies.
- Native embedded CSS now matches :last-child, :only-child, :nth-last-child(an+b), :last-of-type, :only-of-type, :nth-last-of-type(an+b) and :empty in addition to the previously supported first/nth selectors. Added regressions for last-child, nth-last-child and only-of-type cascade application. Tests NOT EXECUTED; malformed-HTML edge cases and Android/JUnit compilation remain unverified. Pseudo-elements, external stylesheets and broader CSS properties remain fail-closed. No CI/workflow/APK/server/original-app/data action.

## 1851 — Preserve CSS typeface weight in published native HTML columns (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main 13a283c5e6d996aa650b3403965846bddc90f191。
- Follow-up through the real HTML producer found that CSS font-weight was applied to TextPaint by the new MetricAffectingSpan bridge, but the immutable Canvas column metadata still derived bold/italic only from StyleSpan. That would measure bold CSS correctly yet draw it as regular text.
- Column metadata now also captures the resolved TextPaint Typeface style, so measurement, immutable page model and Canvas draw agree. Qualified CSS span callbacks through the parser singleton to avoid nested-class scope ambiguity; tightened the producer regression to inspect the actual emitted run. Tests NOT EXECUTED; Android/JUnit compilation and rendering remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1850 — Convert supported inline and embedded CSS into native Spanned styles (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 640e4df9a87cf216525f7b983908afe44baa09d4。
- The CSS cascade previously wrote merged declarations back to style attributes, but Android Html.fromHtml does not translate arbitrary CSS style attributes into spans. Inline CSS without a matching embedded rule was also bypassed by the normalizer early return, silently losing font/color styles.
- Added a CSS wrapper-span bridge on the actual HTML parser path for supported color/background, generic font-family, bold/normal, italic/normal, px/pt/em/% font sizes, underline/line-through and text alignment. Embedded class rules and inline declarations now share the same specificity/important cascade; source-map offsets remain based on original HTML.
- Unsupported layout-affecting declarations, custom @font-face families, pseudo/unsupported selectors and external linked stylesheets fail closed to the existing WebView instead of publishing a visually incorrect native page. Added parser and producer regressions for inline and embedded styles, source-map preservation and native column metadata. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1849 — Match upstream split-title, title-number and title-image layout ordering (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ff3101ee97a7f2a10358d561fde48a6c906d705d`。
- Native title layout now uses the pinned `ChapterTitleParser.split` behavior for chapter-number/title pairs and newline-separated title paragraphs. Number lines copy the already-resolved title paint (including selected custom typeface), override upstream title-number color/size, and apply title-number spacing after the number paragraph.
- Fixed title top spacing to precede standalone title images (not be inserted after them), applied title bottom spacing only when the title block is visible, and attached inline title images to the first non-number line. Highlight ranges are remapped from original title UTF-16 offsets to emitted per-line layout offsets; review-column application is limited to the final visual line of each title paragraph.
- Added split-title paint/spacing, visible-empty/hidden-title spacing, standalone image top spacing, inline image placement after a number line, and coordinator/Activity wiring regressions. Local Kotlin smoke confirmed the pinned title split and source offsets; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action.

## 1848 — Match pinned title-size offsets and legacy title/body weight semantics (SOURCE + JVM/CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3373e2c02facd4ccf7ddb48720663c334bd5e6c9`。
- Re-read pinned `ChapterProvider.getPaints` and `ReadBookConfig`: `titleSize` is an additive SP offset (`textSize + titleSize`), not an absolute size ratio. The native reader had treated it as an absolute multiplier, shrinking titles when a positive offset was configured.
- Corrected native title sizing to add the configured offset to the active reader body size. Corrected weight dispatch: upstream body bold uses `Typeface.BOLD` (not synthetic weight 900); unset titleBold (`-1`) inherits the pinned legacy bold/normal title choice from `textBold`, while light weight remains API-28-gated.
- Added JVM regressions for additive/negative title offsets and all title/body weight branches, plus a live Activity contract assertion. This explicitly corrects record 1846's inaccurate “900” parity claim. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 font raster checks remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1847 — Keep resolved custom typefaces in the shared request scope for both paints (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5b8be5c0b65db758c0b352bc730932a3b7c0a322`。
- Immediate call-chain review after 1846 found the title base Typeface had been declared inside the body TextPaint initializer but was consumed by the following title TextPaint initializer. Moved both resolved base typefaces into the enclosing request scope so body/title paint creation shares the same captured font objects and the code compiles lexically.
- Added a contract regression that verifies declaration/use scope ordering. Tests NOT EXECUTED; Android compilation remains unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1846 — Resolve user-selected TTF/OTF and content-URI fonts in the native Canvas reader (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3c77601302cbe6658fec62fd3ec23e0f9743a380`。
- Pinned `ChapterProvider.getTypeface/loadTypeface/getPaints` was compared with the live native Activity. The native path used `Typeface.create(fontPath, style)`, which treats a selected file path or `content://` URI as a family name and silently falls back instead of loading the user's chosen TTF/OTF.
- Added a shared native typeface resolver matching upstream file-path and content-URI loading (FileDescriptor/Typeface.Builder on API 26+, RealPathUtil below API 26), system fallback selection, invalid-path reset/save, and upstream body/title weight rules including API 28 light/900 weights. Wired it before TextPaint snapshots are captured.
- Added a source-contract regression. Tests NOT EXECUTED; API 28 content-URI permission/path behavior, custom-font raster parity and Android compilation remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1845 — Close native image request lifecycle on reader detach (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a459ce17b1afb50f1c06d01153768e1fd5d128c1`。
- Lifecycle review found that request-generation fencing handled chapter/page replacement but the native View did not release in-flight Glide targets or SVG fallback jobs when detached. Added detach cleanup through the existing single `clearImageRequests()` owner; attach already re-requests the visible page, so reattachment restores images without retaining stale targets.
- Replaced a potentially ambiguous Job method reference with an explicit cancellation lambda. Added a contract regression for detach/reattach behavior. Tests NOT EXECUTED; device lifecycle and bitmap recycling behavior remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1844 — Add request-fenced SVG bitmap fallback and release failed image targets (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5f88d280ed9eb2c42a443c14556dede510d49679`。
- Rechecked the native bitmap decoder against pinned `ImageProvider.getImage`: upstream explicitly falls back from BitmapUtils to `SvgUtils.createBitmap`, while the Canvas view's Glide `asBitmap()` path had no SVG decoder registered. A failed Glide target also remained in the target map, suppressing later requests for that URL.
- Added a request-generation-fenced SVG file fallback using the measured target dimensions and `SvgUtils.createBitmap` on `Dispatchers.IO`; stale results are discarded, successful Glide loads cancel fallback work, and page/chapter image clearing cancels all fallback jobs. Failed targets are removed so later visible-page requests can retry.
- Added a source-contract regression. Tests NOT EXECUTED; SVG raster comparison, actual image retry and device E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1843 — Load native reader images from the exact book-scoped cache used during measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `526f684a7c6f829a2dfc601a74f26e0cfc902382`。
- Followed the image lifecycle after 1842: the resolver now uses pinned `ImageProvider.getImageSize` to cache remote/EPUB/PDF/MOBI assets, but the Canvas view still passed every source string to Glide as a URL. Relative local-book hrefs and PDF/MOBI resource identifiers therefore had valid measured dimensions but no decodable file path at draw time.
- Added a request-scoped `BookHelp.getImage(models.book, source)` file resolver to the live Activity → Canvas view publication path. The view now prefers an existing book-scoped cached file for bitmap decoding, while data/network URLs retain the existing source-aware Glide path. Clearing a chapter clears the resolver to avoid retaining a previous Book.
- Added a contract regression for the measured-cache → file-decoder path and lifecycle clearing. Tests NOT EXECUTED; real EPUB/PDF/MOBI bitmap decode and chapter E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1842 — Resolve uncached chapter images with the pinned ImageProvider before native measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2b0b08511ca4db66f814f90107dee3346a742a53`。
- Traced title/body image positions through `SourceBookActivity` → `LegadoPageLayoutInputResolver` → title/body producers. The resolver only read existing cached/local dimensions; uncached remote images were silently omitted from `imageSizes`, making the native producer reject otherwise valid chapters as `title-image-unresolved` / `unsupported-body-block`. The pinned `TextChapterLayout` instead calls `ImageProvider.getImageSize(book, src, bookSource)`, which caches the image and returns its intrinsic dimensions (including the upstream error-image fallback).
- Kept the bounded read-only EPUB/PDF/MOBI/cache metadata readers as the first path; when they cannot resolve dimensions, now call the pinned `ImageProvider.getImageSize` with the exact resolved Book and BookSource. Request-fence checks remain before and after each image, and cancellation is rethrown. This is scoped to the new app's own Legado image cache; it does not access the original app package/data.
- Added a source-contract regression proving the live resolver falls back through the real pinned model/source pair. Tests NOT EXECUTED; network-backed image success/failure and chapter E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1841 — Preserve the pinned first-line paragraph gate for HighlightSpacing punctuation compression (SOURCE + INSTRUMENTATION REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3d4eabd6f253d8f80fcf437dde50f26aff402c95`。
- A pinned-source recheck found record 1836 had changed an upstream semantic: `HighlightSpacing.resolve` gates punctuation compression for the whole paragraph using `paragraph.first().line.isHtml/isTitle`. It does not re-enable compression on later plain-text runs when the first line is HTML/title.
- Restored the paragraph-wide first-line gate while retaining separate captured paint/advance measurement for native-text and HTML runs. Updated the instrumentation regression to assert that an HTML first line keeps subsequent plain-text punctuation uncompressed, as pinned upstream specifies.
- This corrects the contrary claim in record 1836; no CI/workflow/APK/server/original APK/data action. Android/JUnit test NOT EXECUTED.

## 1840 — Guard zero-width back-page shadow after upstream integer bound truncation (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44d1d7224dddfa05171c45babf9a90519d87469b`。
- Integer `GradientDrawable.setBounds` parity exposed an edge case: a very narrow back-shadow width can truncate to equal left/right coordinates. Upstream drawable safely paints no pixels for that empty bound, while constructing a native `LinearGradient` with equal endpoints can throw.
- Added the exact integer back-shadow bound calculation and skipped shader construction/drawing when its width is zero. Added a regression for the collapsed-bound case; local Kotlin helper smoke is separate from the Android/JUnit test, which remains NOT EXECUTED.
- No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1839 — Route both front-shadow draw sites through the pinned transparent palette (SOURCE + JVM REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `11b0d1d40cdc14f10c1324e1905ff8a8ec3be713`。
- Final call-site audit after 1838 found the second front-shadow draw still carried the old translucent `0x11111111` literal even though the first front shadow and back shadow had been corrected. Replaced the remaining literal with the shared pinned `0x80111111, 0x00111111` palette provider.
- Removed the extra one-pixel minimum clamp from folder-shadow width; upstream uses the computed Bezier width directly, including zero-width degenerate bounds.
- Tightened the palette regression name to explicitly cover both front-shadow drawable color stops. Local helper smoke remains PASS; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1838 — Match simulation shadow alpha, integer bounds and upstream second-front extent (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc1831923808c2bef8b4c3f226eb3efa55010268`。
- Compared each local Canvas shadow with the pinned `GradientDrawable.setBounds` calls. Fixed three additional raster mismatches: upstream shadow terminal colors are transparent `0x00111111` (not translucent `0x11111111`); bounds are integer-truncated before drawing; and the second front shadow shifts its horizontal extent when its control-point distance exceeds the page diagonal.
- Corrected folder-width calculation to truncate each Bezier midpoint before measuring its control-point distance, matching upstream's `.toInt()` semantics. Added pure geometry for exact second-front integer bounds and palette constants, all consumed by the live Canvas renderer.
- Added JVM regressions for fractional midpoint rounding, transparent alpha and distance-adjusted second-front bounds. Raster/device verification and Android/JUnit execution remain pending. No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1837 — Correct simulation back/front shadow gradient orientation against pinned drawable axes (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6e7676433e61847b89535e1bbb2b190b0fc22f7b`。
- Re-opened the exact `SimulationPageDelegate` shadow constructors and found two direction defects still present after record 1831: the back-page palette was reversed for right-top/left-bottom although upstream uses LEFT_RIGHT there, and the second front shadow did not reverse for the opposite BOTTOM_TOP corner family.
- Added one corner-to-gradient direction contract: right-top/left-bottom use LEFT_RIGHT/TOP_BOTTOM (no palette reversal); top-left/bottom-right use RIGHT_LEFT/BOTTOM_TOP (reverse). Applied it to the back-page and both front-shadow gradients; the folder shadow already followed the same mapping.
- Added a four-corner JVM regression. This corrects the earlier record 1831 direction claim; full raster parity (GradientDrawable edge interpolation, rotated bounds/clipping and pixel comparison) remains open. Tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1836 — Isolate native punctuation advances from HTML cells in HighlightSpacing (SOURCE + INSTRUMENTATION REGRESSION ADDED; LOCAL SMOKE PASSED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e7b6d4f1019e2d10d48fd21be2be8d99da611d6`。
- Reworked native neighbour-advance measurement into contiguous homogeneous runs: plain-text runs use their own captured paint metrics and punctuation compression; HTML columns use their own captured HTML paint and native measured text advance; images/other columns break runs. A first HTML line can no longer disable punctuation compression for following plain-text lines or lend its paint metrics to unrelated text.
- Added a regression where an HTML first line precedes highlighted plain text, adjacent punctuation and an image; adjacent punctuation compression must affect remaining image clearance. Local Kotlin smoke compilation passed for the run-isolation logic. Android/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1835 — Bound CSS sibling-selector memory to a linked previous-sibling chain (SOURCE OPTIMIZATION; LOCAL SMOKE PASSED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e7b6d4f1019e2d10d48fd21be2be8d99da611d6`。
- Replaced per-element copies of the full previous-sibling list with one linked `previousSibling` reference. Adjacent `+` checks the immediate previous element; general sibling `~` walks the linked chain. This keeps retained sibling history linear in the number of elements instead of quadratic for long chapters.
- Local Kotlin smoke compilation passed for the linked adjacent/general sibling matching logic. Android parser/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1834 — Support adjacent and general sibling combinators in native embedded CSS (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3d9452617b27ff10bf2db1b34a8440e4811da348`。
- Extended the live embedded-CSS DOM matcher with adjacent-sibling (`+`) and general-sibling (`~`) combinators. Each parsed element retains its preceding siblings; matching now walks the actual preceding-sibling and ancestor paths, including chained selectors, instead of rejecting both combinators.
- Added an Android parser regression proving `.lead + p` affects only the adjacent paragraph while `.lead ~ p` affects all following sibling paragraphs. Existing child/descendant matching and source-map generation remain on the same parser path.
- Source/test added; Android/JUnit tests NOT EXECUTED. External stylesheets, @font-face/font provider, pseudo-elements/last-child family, broader CSS properties and API 28/35 rendering remain open. No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1833 — Apply CSS :not() argument specificity during embedded stylesheet cascade (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3ea2876fb3ec49f78f85a71f9567a88fffdb58f8`。
- Follow-up review of record 1832 found a real cascade defect: `:not(#id)` was counted as a single pseudo-class (10) instead of inheriting its argument specificity (100). This could let a competing ID selector incorrectly override a higher-specificity negation selector.
- Added per-compound specificity calculation; `:not(...)` now contributes the maximum supported argument specificity, while other supported pseudo-classes retain pseudo-class specificity. The computed value feeds the existing source-order/specificity cascade used by the live HTML parser.
- Added an Android parser regression where `p:not(#excluded)` must override `#headline`. Source/test added; Android/JUnit tests NOT EXECUTED. External stylesheets, @font-face/font provider, unsupported sibling/pseudo-element selectors and API 28/35 rendering remain open. No CI/workflow/APK/server/original APK/data action; UI unchanged.

## 1832 — Extend embedded CSS matching to common structural and attribute selectors (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4c8b417f5fcc771063d12db73ed142d705585d23`。
- Extended the native embedded-CSS matcher with `:first-child`, `:nth-child(an+b)`, `:first-of-type`, `:nth-of-type(an+b)`, `:root`, simple `:not(...)`, and attribute existence/equality/token/prefix/suffix/substring selectors. Sibling indices are tracked per parent/type; style/script elements remain as empty DOM nodes for selector indexing while their original source ranges are excluded from visible text/source maps. Common malformed adjacent paragraphs auto-close for correct sibling matching.
- Added parser regressions for `:nth-child`, `:not`, `[data-kind=...]`, `[class~=...]`, inline CSS and source-map preservation. The selector/pseudo/attribute helper subset compiled and passed a local Kotlin smoke sweep; Android parser tests NOT EXECUTED.
- Still unsupported: adjacent/general sibling combinators, last/only/empty-child and pseudo-element selectors, advanced attribute flags, external stylesheet fetching and @font-face resolution. No CI/workflow/APK/server/original APK/data action.

## 1831 — Match simulation shadow gradient direction for all four fold corners (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5e7fa5f57dbf13e666220d4b24f1a4afcf192b31`。
- Compared the pinned `SimulationPageDelegate` GradientDrawable orientations with the native Canvas LinearGradient coordinates. The native renderer previously kept all palettes left-to-right/top-to-bottom, while upstream reverses folder/back/front shadow orientation for the opposite corner family.
- Added a copy-safe palette orientation helper and applied the pinned direction to folded-back, folder and both front-shadow gradients. The previous record 1830 two-axis folder-shadow width correction remains intact. Added a JVM regression for forward/reversed palettes and caller-array immutability.
- Source and regression added; JVM/Android tests NOT EXECUTED and compilation unverified. GradientDrawable raster parity, API 28/35 rendering and real-chapter gesture verification remain open. No CI/workflow/APK/server/original APK/data action; existing UI unchanged.

## 1830 — Match upstream simulation fold-back shadow width on both Bezier axes (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d26145f5d33a0070a7e9f67f0383fe8f76a33561`。
- Compared the native fold-back shadow in `LegadoPageReaderView.drawSimulationPageCurl` with pinned `SimulationPageDelegate.drawCurrentBackArea`. Upstream derives the folder-shadow width from the minimum of the horizontal and vertical Bezier midpoint-to-control distances; the native renderer previously used only the horizontal distance, making the folded-page shadow too wide for asymmetric curl geometry.
- Added the pure geometry helper `folderShadowHalfWidth` using both axes and wired the live Canvas renderer to it. Added a JVM regression with deliberately asymmetric horizontal/vertical distances to prevent regression.
- Source and regression added; JVM/Android tests NOT EXECUTED and compilation unverified. GradientDrawable-vs-Canvas shadow raster parity, API 28/35 rendering and real-chapter gesture verification remain open. No CI/workflow/APK/server/original APK/data action; existing UI unchanged.

## 1829 — Measure native HTML advances for highlight/image neighbour spacing (SOURCE + INSTRUMENTATION REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c492df9e821d9326fe3167835d8a6ec480c6eda0`。
- Closed the remaining native HTML neighbour-width gap in `HighlightSpacing`: HTML text cells now measure their native advance with the captured line paint and the HTML column's own typeface, size, scale, skew, letter spacing, font features, variation settings and locales. Adjacent-image clearance consumes this native advance instead of the full StaticLayout column box.
- Text/HTML producers continue to apply their own padding and metric spans; paragraph-edge aggregation, `isParagraphEnd` segmentation and UTF-16-scoped review gaps remain connected to the same live layout coordinator.
- Added an Android instrumentation regression for a pill-highlighted text cell followed by a narrower native HTML cell and an image. Static source assertions PASS; instrumentation/JUnit tests NOT EXECUTED. API 28/35 visual and real-chapter verification remain pending. No CI/workflow/APK/server/original APK/data action.

## 1828 — Execute native HTML button actions through the live source Rhino runtime (SOURCE + CALLBACK + LIFECYCLE CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `990bde05029dc41f404266a5cc07b941cfa7d1cb`。
- Closed the button action callback gap: native HTML buttons now invoke their retained `@onclick:` script through the factory-installed source Rhino runtime instead of merely printing the action string in the status view. Execution supplies `result = null`, `java`, `book` and `chapter`, matching the pinned upstream button execution context.
- Added a separate generation-fenced button job; a newer button action, chapter navigation and Activity destruction cancel stale execution. Errors are surfaced as a short Toast and logged.
- Added reader-view contract assertions for action dispatch, Rhino context, result binding and cancellation. Android/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1827 — Repair HighlightSpacing paragraph-edge source compile blockers (SOURCE FIX; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `990bde05029dc41f404266a5cc07b941cfa7d1cb`。
- Fixed undefined references introduced by the record 1826 paragraph-edge aggregation: resolve now reads paragraph-end and paragraph-number metadata from `measuredLines[tail.lineIndex]` and passes `measuredLines` to native-advance calculations. The file no longer references nonexistent `lines` or `tail.line` members inside `resolve`.
- Existing regressions cover repeated paragraph numbers, paragraph-end segmentation, max edge aggregation, trailing-text review gap and punctuation-compressed advances. No Android/JUnit compile or execution; no CI/workflow/APK/server/original APK/data action.

## 1826 — Match HighlightSpacing paragraph boundaries and paragraph-wide edge aggregation (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fedad17eccd3b11cb03a8e5d47a526ecbf9c0b2e`。
- Replaced paragraph grouping by `paragraphNumber` with the pinned `TextLine.isParagraphEnd` boundary walk. This prevents repeated paragraph numbers from joining separate paragraphs and lets a soft page/line wrap remain inside one paragraph.
- Highlight edge padding is now aggregated once per paragraph using the maximum run padding and combined explicit-padding state; the residual review gap is retained for the paragraph tail. Review-column placement now matches both paragraph number and the edge's UTF-16 range, preventing a repeated paragraph number from borrowing another paragraph's review gap.
- Added Android/JVM regression sources for repeated paragraph numbers beside images, multiple highlight runs in one paragraph, paragraph-wide edge range, and range-scoped review gap. Static source/contract checks PASS; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action.
- Remaining HighlightSpacing parity: complete per-cell inset/metric result parity and native HTML advance behavior still need upstream-level fixtures, followed by API 28/35 and real-chapter verification.

## 1825 — Parse inline and embedded e-book CSS without forcing WebView fallback (SOURCE + SOURCE-MAP + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `869373d8efafa8a5b954d1bccd6097ff85230123`。
- Removed the blanket native HTML rejection of every `style`, `class` and `id` attribute. Embedded `<style>` blocks are now parsed and inlined onto matching elements before Android Html parsing; supports tag, class, ID, compound, descendant and child selectors, selector lists, source-order/specificity cascade and `!important`. Existing inline CSS is merged last. Common text CSS (color/background, font size/weight/family/style, underline and alignment) then flows through the same Android Spanned pipeline used by upstream.
- Style/script blocks are removed from rendered text and skipped by the original-markup source-map scanner, preserving visible UTF-16 source anchors. External linked stylesheets, @font-face downloads and pseudo/attribute selectors are not fetched/resolved; they remain explicit CSS parity gaps rather than triggering a blanket WebView fallback.
- Added Android parser regressions for stylesheet class/ID/child selectors, inline CSS spans, script removal and source-map round-tripping. CSS selector/cascade helper syntax and matching were smoke-compiled locally; Android parser tests NOT EXECUTED.
- No CI/workflow/APK/server/original APK/data action. Remaining HTML work: broader CSS selector/property parity, custom @font-face/local font-provider resolution, API 28/35 rendering verification and complex malformed-HTML cases.

## 1824 — Close double-page preference/config and viewport lifecycle gaps (SOURCE + CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `57307e6538e37689f1943911310b929c2d76a65e`。
- Closed a live compile/API gap: `SourceBookActivity` already read `AppConfig.doublePageHorizontal`, but `AppConfig` had no getter. Added the getter backed by the pinned `PreferKey.doublePageHorizontal`.
- Matched integer half-screen geometry for odd viewport widths in both spread composition and left/right hit testing. Added a narrow split-screen guard that keeps single-column layout if half-width insets leave no usable content area.
- Reader viewport size changes now re-run the request-fenced native layout so orientation/multi-window resizing cannot leave stale single/double-page geometry. Double-page review columns are attached once by the spread composer; the coordinator skips the redundant pre-composition single-page review pass.
- Added regression assertions for AppConfig preference access, all four upstream preference modes, split-screen guard, resize-triggered remeasurement, single review pass, and odd-width right-column offset. Tests NOT EXECUTED; Android compilation, API 28/35 and real-chapter dual-page rendering/touch remain unverified. No CI/workflow/APK/server/original APK/data action.
- Remaining third-category parity: exact SimulationPageDelegate visual/shadow parity, remaining HTML/CSS/custom-font cases, image/title-image/ZhLayout metric and padding, complete HighlightSpacing behavior, and final device acceptance.

## 1823 — Align non-gesture simulation turns with upstream horizontal delegate start points (SOURCE + CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `68d9cc6e255f5fdc96c74221e97aa24f5b0730ed`。
- Corrected programmatic simulation turns to match `HorizontalPageDelegate.nextPageByAnim/prevPageByAnim`: next starts from the right edge at 90% width with upstream top/bottom start-Y choice; previous starts from the left/bottom edge and travels off the left side. Previously the native previous-turn path initialized at the right edge and could animate only a one-pixel distance.
- Extended the reader-view contract to pin the Bezier path and both programmatic start positions. Pure geometry Kotlin compilation/sweep remains PASS; Android/JUnit tests NOT RUN. No CI/workflow/APK/server/original APK/data action.
- Third-category work remains open; this is a targeted lifecycle/animation correction, not a claim that the complete reader migration is finished.

## 1822 — Port upstream simulation-curl geometry and close HTML button/link rendering (SOURCE + VIEW + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `132ada7cf1b2da6c8c7a31c8458cade4257dcdab`。
- Simulation curl now uses the pinned `SimulationPageDelegate` Bezier control/start/end/intersection construction, four-corner selection, fold-back reflection matrix, separate front/back clipping paths, drag corner tracking and settle/cancel touch trajectories. Current/target snapshots remain lifecycle-fenced and are invalidated on page, image, size and detach changes. Gradient shadows are a Canvas approximation and are not yet claimed pixel-identical.
- Closed a real HTML button rendering defect: the native view previously painted the `@onclick:` action string as the visible button. The measured button column now retains its label separately from its action, paints the upstream rounded accent button and label, and keeps the action on the existing click callback. HTML links and the active read-aloud HTML span now use the upstream accent text color.
- Added four-corner Bezier geometry regressions, exact-corner stability coverage, button-label producer assertions and view contract assertions. The pure geometry Kotlin source was compiled locally and its sweep executed; Android/JUnit tests NOT EXECUTED.
- Clarification to record 1821: double-page mode `1` is always-on; modes `2` and `3` require non-scroll animation. No CI/workflow/APK/server/original APK/data action.
- Remaining third-category parity still requires the remaining HTML/CSS and custom-font edge cases, full image/title-image/ZhLayout metric and padding comparison, complete highlight placeholder/spacing parity, and API 28/35 plus real-chapter device acceptance.

## 1821 — Port the pinned horizontal double-page setting into the live Canvas chapter pipeline (SOURCE + COMPOSER + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc010b1af0e1f36ab69d01172138358eb06b6184`。
- Read pinned `ChapterProvider.upLayout`, `TextChapterLayout.prepareNextPageIfNeed`, `TextLine.isLeftLine`, `TextPage.leftLineSize/doublePage`, `ContentTextView.touch` and `ChapterProvider.getReviewWidth`. Captured mode semantics: off/always/landscape/landscape-or-tablet, with double-page disabled for scroll-page animation.
- The live Activity captures double-page mode in the immutable viewport; the real title/body producers measure at half-page content width. The coordinator joins consecutive measured pages into left/right spread pages, translates typed-column and paragraph-decoration X geometry, preserves UTF-16 positions and leftLineSize, recomputes review-column placement against the correct half-page edge, and rebuilds the read-aloud page-offset table from spread starts. Touch dispatch explicitly respects left/right ownership.
- Added composer regressions for spread pairing, odd final pages, translated right-column bounds, left/right ownership and review-column edges, plus Activity/coordinator/view contract coverage. NOT EXECUTED. Android compilation, instrumentation, API 28/35 and real-chapter gesture/hit-test verification remain pending.
- No CI/workflow/APK/server/original APK/data action. Remaining third-category parity: exact upstream SimulationPageDelegate fold geometry/drag edges; remaining HTML/CSS/font-provider and image/title-image/ZhLayout metric/padding differences; complete image-placeholder highlight drawing/spacing; final API 28/35 and real-chapter acceptance.

## 1820 — Connect native Canvas simulation page curl to the live reader (SOURCE + ACTIVITY + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a142d4eb07882896c19280f45e32c134a9804a73`。
- Added a native Canvas simulation-curl path to the measured-page reader: it snapshots only the current/adjacent immutable measured pages, clips the visible leaf and mirrored folded face along a quadratic fold, renders a moving soft fold shadow, tracks horizontal finger drag, settles through the existing guarded page-turn animator, and prefetches target-page images. Snapshot bitmaps are invalidated on page publication/turn, image arrival, size changes, cancellation and detach.
- Enabled `PageAnim.simulationPageAnim` in the request-fenced live Activity pipeline. Simulation no longer falls back to the WebView solely because of the animation mode; chapter/source-map/progress/read-aloud/image/link callbacks continue through the existing native reader host.
- Added pure JVM fold-progress/fold-edge geometry regressions and Activity/Canvas contract assertions. Tests NOT EXECUTED; Android compilation, API 28/35 rendering and real-chapter gesture/device verification remain pending. No CI/workflow/APK/server/original APK/data action.
- This is a native simulation-curl implementation, not a claim of pixel-identical parity with every upstream shadow/drag edge. Double-page layout, full HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity remain open.

## 1819 — Wire pinned continuous-scroll delegate into the native Canvas reader (SOURCE + ACTIVITY + GEOMETRY/CONTRACT REGRESSION ADDED; PURE GEOMETRY ASSERTIONS RUN; ANDROID/JUNIT NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `307bba316fe7df27edac4f8d6b32b2a66c89999c`。
- Compared pinned `ScrollPageDelegate` and `ContentTextView.scroll`: the native view now stacks measured TextPages by their actual variable heights (not fixed full-screen strides), draws every page intersecting the viewport, supports vertical drag and bounded velocity fling, maps hit tests back to the visible measured page/line, and prefetches adjacent visible-page images. Next/previous taps advance from the last/first visible line to preserve upstream line overlap; image-book pages and non-TEXT visible pages containing image/empty content use a viewport-sized step.
- The live Activity now admits `PageAnim.scrollPageAnim` into the native Canvas reader and captures the pinned `AppConfig.noAnimScrollPage` plus image-book/TEXT-image-style settings as an immutable view snapshot. Visible layout UTF-16 positions map through the request-fenced source map for progress/read-aloud updates. Scroll source position is persisted per source/book/chapter only in scroll mode and restored through the inverse source map; changing to another animation mode no longer overwrites that saved scroll position.
- Added variable-height/oversized-last-page scroll geometry and reader/Activity contract regressions. Pure geometry assertions were executed with `kotlinc` and passed. JUnit/Gradle, Android compilation, API 28/35 emulator and device rendering were NOT run; no CI/workflow/APK/server/original APK/data action.
- Native simulation page-curl and double-page layout remain open. HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity also remain open. Do not treat this narrow scroll closure as completion of the third category.

## 1818 — Include PILL-only ranges in punctuation-aware native neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `2f923a30661b6e2913affe7c82a19e601ae355e6`。
- Final review found record 1813's native paragraph advance prepass was gated only by explicit `resolvedHorizontalPadding`. Pinned `needsSpacing` also includes overlay-only PILL ranges, so those ranges still used `Paint.measureText` and could miss punctuation-compressed residual image clearance.
- The prepass now runs for every paragraph containing any `needsSpacing` style, including PILL-only overlays. Added a PILL-only regression with adjacent full-width punctuation and an image placeholder. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1817 — Guard concurrent page turns and clear native readiness on unsupported animation fallback (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `1d48579e96078bdfd9bbea8b04cc23c25ff7b4c0`。
- Follow-up review found two lifecycle hazards in 1816: a second programmatic page request could overlap an active animator, and the WebView fallback left `nativePageReady` true, allowing paragraph-mode exit to reactivate a native view for unsupported simulation/scroll modes.
- Navigation now rejects overlapping transitions; unsupported-mode fallback clears native readiness, offset table and native layout result before exposing WebView. Added a contract assertion for this state reset. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1816 — Native cover/slide/no-animation page transitions; explicit fallback for simulation/scroll (SOURCE + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ed238e8f1f5853fbc664d6734c488c1ee3524485`。
- The native measured-page view previously changed pages immediately for every stored `PageAnim` value. It now receives the persisted book page-animation mode and implements pinned horizontal cover/slide transitions with finger tracking, 300 ms proportional settle animation, cover-edge shadow, adjacent-page image prefetch, and an 8 MiB bitmap LRU. `noAnim` remains immediate.
- Simulation and continuous-scroll modes are deliberately not presented as native-supported: `SourceChapterActivity` leaves the existing WebView reader visible for those modes rather than silently substituting an incorrect animation. The native view is selected only for cover/slide/no-animation.
- Added pure geometry tests for cover/slide forward/backward offsets and a contract for the explicit fallback. Tests NOT EXECUTED; Android compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1815 — Apply paragraph-edge highlight spacing to title pages and title review columns (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f02ff3fd1422f9d59f4d5284883ec87fbac67b33`。
- The coordinator previously resolved `HighlightSpacing` only for `mappedBodyHighlights`; title highlights were drawn but title-image adjacency and paragraph-end title ReviewColumn gaps were not passed through the same measured spacing path.
- Resolve title ranges from the same request-fenced source/layout map after the final title metric pass, apply the measured title columns, and merge title paragraph edges with body edges before the assembler. The existing assembler → ReviewColumnProducer handoff now covers both title and body paragraphs, including title image placeholders and title review counts. No global reader cursor/config reads.
- Added title paragraph-end review geometry and coordinator handoff regressions. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1814 — Preserve upstream review-column gap after highlighted paragraph edges (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b3ba896577ca0f00b846cc5ecf95992fd2f4f028`。
- Pinned `HighlightSpacing.resolve` adds the residual highlight padding to the paragraph's trailing `Insets.after` when a PILL/explicit-padding run reaches a paragraph end with a review column. The native pipeline previously computed `ParagraphEdge` and `ReviewColumn` independently, so the review icon could touch or overlap the highlight capsule.
- Extended the immutable paragraph edge with its paragraph number and residual review gap, calculated from the same measured trailing-cell advances (including record 1813 punctuation compression). Passed the edge snapshot through the coordinator and chapter assembler; the review producer applies the gap only to a paragraph-ending line with an actual review count. No global ChapterProvider/ReadBookConfig reads were added.
- Added Android spacing and JVM review-column regressions plus a coordinator/assembler handoff contract. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1813 — Match pinned punctuation-compressed paragraph advances in native highlight/image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `32bee4c5f12b13e9c174bda683868275c1f56817`。
- Pinned `HighlightSpacing.resolve` measures paragraph-native advances with `getTextWidthsCompat` and `PunctuationCompressor` under the active punctuation mode before traversing neighbours. The native resolver previously relied only on measured column bounds / `Paint.measureText`, which could overestimate the residual distance across compressed full-width punctuation and leave an adjacent image without the required highlight clearance.
- Passed the immutable request's `punctuationMode` into all spacing passes; native text advances are now measured per paragraph/base font size with the pinned punctuation compressor. HTML continues to use its measured StaticLayout advance, and metric-changing text continues to use its second-pass measured width. No global `ReadBookConfig` or `ChapterProvider` reads were added.
- Added an Android regression proving adjacent punctuation compression changes the remaining image inset without changing chapter UTF-16 positions. Test NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1812 — Propagate per-book scroll-page animation semantics into native image layout (SOURCE + ACTIVITY CONTRACT UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0223c08d338a3352b6b338345f5413b0c3cd18bc`。
- Pinned `TextChapterLayout` captures `book.getPageAnim()` and checks `PageAnim.scrollPageAnim` when laying out FULL images: scroll-page mode must not force the page break/clipping used by other page-turn modes. The native title/body producers already accept this immutable request flag, but `SourceBookActivity` omitted it, so every book silently used the default `false`. The live Activity now passes the resolved book's own page-animation setting into the same request-fenced layout pipeline.
- Added a reader Activity contract assertion for the real call-site handoff. This closes the image-layout semantic mismatch only; native animated page-turn rendering (cover/slide/simulation/scroll) and double-page presentation remain separate open reader work. Tests NOT EXECUTED; no Gradle/CI/APK/device verification.

## 1811 — Clamp inline review-badge scale to the pinned 50–200% range (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `784c5b61c015ca2ce076c43a4a22522c950c5aa5`。
- `ChapterProvider.getReviewHeight` clamps the configured review scale to 50–200%. Applied the same clamp when producing inline image review-badge geometry for body, HTML and title images; previously those paths multiplied by the raw setting while ordinary ReviewColumns used the clamped value.
- Updated the Android producer regression to verify a 250% input is rendered at the upstream 200% cap. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1810 — Capture and apply upstream review-icon paint color (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5815977b303d43d48a8cf9959812921e70e97ab2`。
- Pinned `ChapterProvider.upStyle` applies `ReadBookConfig.reviewIconColor`, otherwise lightens the content color in night mode or darkens it in day mode; fallback review text is 45% of body text size and centered. The native renderer previously used its generic text color. Captured the resolved review color in the immutable style snapshot and applies it to both normal and inline-image fallback badges.
- Added a reader Activity contract assertion for the snapshot-to-view color handoff. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1809 — Match upstream review-icon maximum page-width ratio (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0b4f1092df04d2864cb1d258184f042a12a894cd`。
- The final comparison of `ChapterProvider.getReviewWidth` showed the native Activity snapshot used a 0.2 page-width cap while pinned upstream uses `reviewIconMaxPageWidthRatio = 0.5f`. Corrected the captured style input so both normal ReviewColumns and inline image review badges receive upstream-sized geometry.
- Added an Activity contract assertion for the pinned 0.5 ratio. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1808 — Render the captured Legado review SVG in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c91b2d2023d537cf06ed64dfbd533ac4217b917a`。
- Completed the review-icon rendering path that had remained a fallback-only port: the immutable layout input already captured the review SVG template and aspect ratio, but the native view passed `null` to every ReviewColumn draw. The Activity now publishes those captured values with the measured chapter.
- Added a bounded 1 MiB bitmap LRU keyed by count and requested dimensions, uses the pinned `{{count}}` replacement and rejects unsupported aspect ratios / invalid SVG just as upstream does. Both ordinary chapter ReviewColumns and image-option reviewCount badges use the cache; the existing vector/text fallback remains when SVG is absent or invalid. No global ReadBookConfig or ChapterProvider reads were introduced.
- Added Android SVG cache/render regressions and updated reader/Activity contract tests for the live snapshot-to-Canvas call chain. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

## 1807 — Restrict image reviewCount to the explicit upstream URL style option (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fb609932d88253287b5c5a7de628ddbfc198a70a`。
- A second pass over pinned `parseImageReviewOption(src, click)` found that it inspects the literal URL-option `style`, not the effective style inferred from global settings or small-image defaults. Tightened body, HTML and title parsing so only explicit exact `text`/`TEXT` options can activate `reviewCount`; inferred inline style and mixed-case style cannot.
- Extended the JVM regression for a small image whose effective style defaults to `text` but whose URL options omit `style`; it must remain an ordinary image. Tests NOT EXECUTED; compilation unverified. No CI/workflow/APK/server/original APK/data action.

## 1806 — Port image reviewCount badges through the native reader image-column pipeline (SOURCE + REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bcf836e9c69b12125c0534d69a0f0435e23d8368`。
- Compared pinned `ImageColumn.parseImageReviewOption` and `ImageColumn.draw`: only exact per-image `text`/`TEXT` options with a positive `reviewCount` and a nonblank click action replace the inline bitmap with the review badge. Previously the native parser discarded `reviewCount`, so the Canvas reader downloaded/drew the image and never exposed the review action.
- Carried the validated count through body, HTML and title image resolution into the real `LegadoPageImageColumn`; the production Canvas renderer now draws the count badge instead of requesting/drawing the bitmap, keeps the existing image click callback, and derives icon height from the captured review scale. Global TEXT mode retains its separate upstream fast path.
- Added JVM option-resolution regressions and an Android body-producer integration regression covering count, click, scale and no-image-size inline behavior. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

## 1805 — Preserve upstream inline-image aspect ratio in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `39d6c0713c84aac90799990f0cb0e9ee01f7e29b`。
- Compared the pinned `ImageColumn.draw`: standalone image lines fill their measured line bounds, but inline images use the measured column width to preserve the decoded bitmap's aspect ratio and center vertically; tall inline images may extend above/below the text line. The native reader previously stretched every bitmap to the full line rectangle.
- Added `LegadoPageImageGeometry` and routed Canvas image drawing through it. The image paint now follows the upstream `AppConfig.useAntiAlias` setting. Added Android regressions for wide/tall inline images, standalone image bounds and invalid dimensions.
- Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1804 — Make the styled-font clearance regression device-independent (TEST REFINED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ccee9ea5ea85b954ce5b0448e831ec0ea75a669f`。
- Refined the 1802/1803 regression to derive a textScaleX between the base-font and highlighted-font PILL thresholds from the runtime's actual font metrics. This keeps the test discriminating without depending on a hard-coded Roboto glyph width or assuming a fixed scaled-density value.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1803 — Make the styled-font image-clearance regression discriminating (TEST FIXED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2cc5a41e50fb2a8060691e99640d1ddcc9c24c36`。
- Tightened the 1802 Android regression so the chosen glyph width is explicitly asserted to fall below the base-font PILL cap but above the highlighted-font cap. This ensures the test fails with the old base-font advance/radius behavior and passes only when both use the effective highlighted size.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1802 — Measure highlight neighbour clearance at the effective font size (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7089cf016a40e3423637daece0517e46052349d8`。
- Corrected a pinned Cell metric mismatch: local PILL radius and text-neighbour advance previously used the unstyled paragraph text size, while the upstream cell uses `HighlightDraw.textSize(baseTextSize, style)`. The resolver now uses the effective highlighted font size for both the cap radius and ordinary-text advance; HTML continues to use its StaticLayout measured advance. This prevents a font-size + PILL highlight from reserving incorrect clearance against adjacent images.
- Added an Android regression combining a larger highlighted font size, PILL geometry and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1801 — Use measured HTML advance for adjacent image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3dee9bd1368fba62cbe5093d0ba8a8529a3b58c2`。
- Corrected neighbour traversal for HTML columns: their `startPx/endPx` are taken from StaticLayout and already include Layout-only advances such as letter spacing. Capping that measured advance with `Paint.measureText` (which omits some Layout-only spacing) undercounted the HTML run and could unnecessarily inset an adjacent image for a PILL highlight. HTML now uses its measured column advance; ordinary text retains the upstream conservative measured/paint-width minimum.
- Added an Android regression where the HTML measured advance exceeds its paint width and verifies the adjacent image geometry remains unchanged. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1800 — Scope HTML padding suppression to its measured run (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4a4cb2f5c2932f7b60adc50d3c8bce38736ee47d`。
- Fixed a mixed-content paragraph spacing leak: an HTML explicit-padding run no longer suppresses residual image clearance for a separate plain-text explicit-padding run elsewhere in the same paragraph. The previous paragraph-wide HTML check incorrectly treated unrelated runs as already measured by HTML ReplacementSpans; the decision is now scoped to the current contiguous run, preserving the existing no-double-reservation behavior for HTML runs.
- Added an Android regression with an HTML run, a separate plain-text run and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1799 — Preserve metric-highlight reflow across body image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dc52e81f735ccf8d8436bf38eb61fd2c7f72fb25`。
- Removed the coordinator's chapter-wide WebView fallback when a body metric-highlight range intersects an inline/standalone image placeholder. The pinned model assigns ImageColumn one UTF-16 position, but ImageColumn is not a TextBaseColumn/MetricAffectingSpan target; the native body producer already splits source text around each image and measures the prefix/suffix independently. Keeping the original mapped range therefore applies metrics to neighbouring text while leaving image geometry and its one-unit anchor unchanged.
- Updated the Android body-layout regression to use one font-size range spanning text + image placeholder + following text, asserting both text segments reflow while the image anchor, source/layout length and producer cursor remain stable. Updated coordinator contract coverage for the split-measurement path. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1798 — Keep title metric reflow aligned after standalone title-image placeholder (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3a835c715baca32345f841646eb27fc10f5c7c6b`。
- Title metric requests now remain on the measured path when the pinned title-image resolver can produce either an inline placeholder or a standalone image with captured dimensions. Unresolved standalone images still fail closed.
- The title orchestrator shifts title-text-relative highlight ranges by the exact one-unit UTF-16 prefix consumed by a standalone title image; inline images remain appended to title text and receive no shift. This keeps partial ranges attached to the same text glyphs and preserves the title/image chapter anchors.
- Added a regression using an emoji title and a one-code-unit highlight at the first title glyph after a standalone image; it checks image/title positions, measured font-size height and stable total title length. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1797 — Reflow title text metrics beside inline title-image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5275fc2f4c792470ba97105ab7565cb268614798`。
- The coordinator now admits title metric ranges when the pinned title-image resolver confirms the image uses an inline `text`/`TEXT` placeholder; standalone title images remain on WebView for metric-highlight requests. The title orchestrator also passes the pinned global SINGLE-image centering mode into title-text layout so reflow is measured before vertical placement.
- Fixed inline title-image width override indexing to use the UTF-16 text length (the placeholder's actual layout position), not Unicode code-point count. This preserves correct image anchors after supplementary characters such as emoji.
- Added a regression for font-size reflow on title text with an inline image, stable placeholder/source/click metadata and unchanged title layout length; added coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. Standalone title-image metric/padding parity remains open. No CI/workflow/build/APK/server/original APK/data action.

## 1796 — Port pinned per-line font metrics into ZhLayout highlight reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `33bd7c754c628e9db0942ba4cc4e5d7e33069335`。
- Fixed the ZhLayout metric path against the pinned `TextChapterLayout` line-metric algorithm. ZhLayout returns zero for Layout line-top/baseline/bottom APIs, so the previous generic “measured metric run” branch collapsed vertical geometry whenever letter-spacing or reserved-padding width overrides were present. ZhLayout now advances each line using its measured base line height and per-line ascent/descent; font-size runs capture styled-paint font/ink bounds per UTF-16 code point and expand only the lines they touch.
- Removed the coordinator's ZhLayout font-size fallback for supported text/title ranges. The existing title-anchor UTF-16 equality fence, request-fenced second pass, image/title-image/centering restrictions and image-placeholder overlap guard remain in force.
- Added regressions for non-zero ZhLayout line progression under letter-spacing, per-line font-size height changes in body and title, and stable UTF-16 positions/anchors. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1795 — Allow text metric reflow around measured inline/standalone images (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc76ade9777d46d6c04d5445ccb5a138ca89563e`。
- Removed the coordinator's blanket rejection of metric-highlight chapters containing image-bearing text blocks. The existing body producer already measures each image as one UTF-16 placeholder and continues measuring surrounding text segments; the request-fenced second pass now uses that path when mapped metric ranges stay outside image placeholders.
- Added an explicit overlap guard: any metric/reserved-padding range intersecting an inline, standalone or HTML image column remains on WebView because the image placeholder itself is not a text MetricAffectingSpan target. Source/layout length and image chapter positions are unchanged.
- Replaced the stale “stop before inline image” Android test with a regression proving font-size reflow on both neighbouring text segments while image position and source/layout map remain stable. Added coordinator and reader contract coverage. Tests NOT EXECUTED; compilation unverified. This is not full image metric/padding parity. No CI/workflow/build/APK/server/original APK/data action.

## 1794 — Admit safe ZhLayout title letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `62c6818f387c9aca186839277eb9499d22f7eaeb`。
- Chapter-title metric highlights now share the safe ZhLayout subset: letter-spacing and reserved horizontal padding can reflow title lines when there is no title image and vertical-centering mode is off. UTF-16 title-anchor length is still compared between unstyled and measured title passes before body offsets are published. ZhLayout font-size title highlights remain on WebView until variable per-run line-height metrics are implemented.
- Added chapter-title ZhLayout letter-spacing reflow/anchor-length regression and coordinator gate coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1793 — Admit safe ZhLayout letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5e93c94a1416c79c8615ef78d06d956199a8af8a`。
- The native paragraph producer now uses its existing per-codepoint width-override and draw-offset path for ZhLayout letter-spacing and reserved horizontal padding. The coordinator admits these safe body metric ranges when block types are native-supported, but keeps ZhLayout font-size highlights on WebView because the current ZhLayout line-height model cannot yet represent variable per-run font metrics. StaticLayout HTML/text font-size highlights remain supported.
- Added ZhLayout letter-spacing wrap, reserved-padding draw-offset and font-size fail-closed regressions plus coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1792 — Reflow native HTML font-size and letter-spacing highlight runs (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0a7b25e016358d6827d257d50694f9a6f86804ae`。
- HTML highlight `fontSize`/`letterSpacing` now use a dedicated `HtmlHighlightMetricsSpan` in the request-fenced second body measurement. The measured Spanned stream drives StaticLayout reflow, while HTML column metadata retains the base HTML paint so the Canvas renderer applies highlight metrics exactly once. Existing HTML MetricAffectingSpan measure/draw parity checks remain in place; reserved padding and PILL paragraph-edge handling compose with the metric span path.
- Coordinator now admits body metric highlights for non-ZhLayout chapters whose blocks are supported native HTML, page-break, or text-without-inline-image blocks. Unsupported CSS, unsupported HTML spans, image-bearing ordinary text blocks, and ZhLayout combinations still fail closed to WebView.
- Added font-size HTML reflow/source-map regression and coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1791 — Port HTML reserveTextSpace padding through per-codepoint ReplacementSpan measurement (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88be183be57b35811fe1e422a3db62aff35a0158`。
- Native HTML now consumes mapped highlight ranges for padding-only `reserveTextSpace` rules. It applies breakable per-codepoint ReplacementSpans with copied font metrics, pinned API 35 half-letter-spacing edge compensation and ink-aware run clearance from the first-pass ParagraphEdge; measured Canvas columns exclude the reserved before/after advance so glyph drawing stays on the actual ink position. Paragraph-edge spans are still applied before StaticLayout, and the request-fenced second pass verifies the unchanged UTF-16 source map and edge geometry.
- The coordinator admits HTML only when the body metric ranges are padding-only (no metric-changing style and no ZhLayout); HTML explicit padding no longer falls back. The post-layout resolver avoids double-reserving adjacent images for HTML spans already measured into the layout, while retaining the existing plain-text image-clearance path.
- HTML metric-changing highlight styles, CSS, remaining HTML span/font-provider gaps, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML glyph-position/source-map, spacing and coordinator contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1790 — Feed PILL paragraph-edge clearance into HTML StaticLayout reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fae9421572a87acfa0904cf67bdbdfba79551422`。
- Ported the pinned HTML paragraph-edge step: the first request-fenced body measurement resolves PILL-only paragraph edges, the coordinator re-runs the body with those edges, and the HTML producer applies `LeadingMarginSpan.Standard(leftInset + rightInset)` before `StaticLayout`. The second source/layout map and paragraph-edge geometry must match the first pass before publication. UTF-16 text/source mapping remains unchanged.
- Fixed HTML paragraph identity so each actual newline-terminated paragraph receives its own paragraph number, and carried the next paragraph number into following body blocks. This prevents separate HTML paragraphs from being merged by the shared spacing resolver.
- Explicit horizontal-padding highlights inside HTML remain on WebView because their per-glyph ReplacementSpan advances are not yet ported. CSS, HTML metric highlights, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML measurement, paragraph identity, coordinator and source-contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1789 — Fail closed for HTML highlight paragraph-edge spacing until HTML reflow is wired (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `226a04774e0599a1a371a024ed04f5e075b73912`。
- Upstream `TextChapterLayout.setTypeHtml` consumes `HighlightSpacing.paragraphEdges` by applying paragraph leading insets before `StaticLayout`. The current native HTML producer does not yet consume those edges; the post-measurement resolver alone cannot reproduce that reflow. The coordinator now rejects native publication for chapters containing HTML when body PILL/horizontal-padding highlights could require paragraph-edge spacing, retaining the existing WebView path rather than silently dropping the inset.
- Added a source contract regression proving the fallback guard precedes body measurement. This is a correctness guard, not HTML paragraph-edge implementation. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1788 — Match pinned per-cell highlight ink clearance and measured neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1a73ac5ccf5a29675675e6329d8b82d6c0a071f6`。
- Follow-up source review replaced the initial radius-only estimate with the pinned per-cell ink-bound clearance calculation, including styled HTML paint state, PILL clearance, box minimums and Android 15 letter-spacing edge compensation. Neighbour traversal now uses the smaller of measured column advance and the matching paint-measured text width.
- Added Android instrumentation coverage distinguishing overlay-only padding (no layout/image inset) from reserveTextSpace padding (residual image clearance is applied), alongside the PILL and unchanged-geometry regressions.
- Source and tests are committed; tests NOT EXECUTED and compilation remains unverified. Full HTML paragraph insets/ParagraphEdge consumption and the other open pagination closure groups remain outstanding. No CI/workflow/build/APK/server/original APK/data action.

## 1787 — Wire PILL and horizontal-padding paragraph clearance to adjacent image columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `157effe221d7aa4914650582804a6b7283298d6f`。
- Added a request-local HighlightSpacing resolver and connected it after the coordinator's final measured body pass. It resolves the mapped chapter highlight ranges against immutable measured columns, computes PILL/horizontal-padding clearance, and reserves residual horizontal space on adjacent image columns without changing chapter text, UTF-16 positions, source/layout mapping, or page-offset inputs.
- Added Android instrumentation regressions for PILL-to-image clearance and unchanged geometry without highlights.
- This closes only the measured adjacent-image clearance slice. Full upstream paragraph-edge/HTML inset parity, HTML/image/ZhLayout/title-image metric and padding parity, custom CSS/remaining HTML spans, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation remain open. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1786 — Keep native highlight gate getter valid after coordinator-owned fallback (SOURCE CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dc8201a2382c968bcb44b00dad2046b40fdeabe2`。
- Final source review corrected the compatibility property to an expression-bodied getter. Native eligibility is no longer prematurely rejected by the markup adapter; the request-fenced coordinator remains responsible for rejecting unsupported title/body/HTML/image/ZhLayout measured combinations and retaining WebView fallback.
- Source corrected; tests NOT EXECUTED. No CI/workflow/build/APK/server action.

## 1785 — Keep per-range padding geometry split and strengthen reflow regression (SOURCE REVIEW CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `cd0b96e7baf80b75ec85ee0e875b4285e8577b6b`。
- Follow-up review keeps underline/strike/box runs split when adjacent highlight ranges request different horizontal padding, so each ink-edge calculation uses its own geometry. Tightened the reserved-padding paragraph regression to require an actual additional StaticLayout line at the chosen narrow width.
- Regression sources only; NOT EXECUTED. No CI/workflow/build/APK/server action.

## 1784 — Measure reserved highlight padding in the live StaticLayout reader path (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `e99d1283dd0d24f7c174c021839451fe24b6ea02`。
- Native markup/renderer no longer blanket-reject horizontal-padding highlights. For `reserveTextSpace=true`, the coordinator includes padding ranges in the request-fenced second measurement, and the paragraph producer applies per-codepoint ReplacementSpan advances only at the highlighted run's outer glyphs. The spans preserve measured font metrics, remain breakable between code points, and the immutable Canvas columns retain the leading glyph draw offset. For `reserveTextSpace=false`, layout advances remain unchanged; fill/decoration geometry derives ink-aware requested padding from measured columns. Unsupported HTML/image/ZhLayout/title-image cases remain on WebView.
- Added Android regressions for reserved-space wrapping/origin, overlay-only no-reflow, ink-edge fill bounds, markup gate and coordinator contract. Tests NOT EXECUTED; no Gradle, API 28/35, CI, workflow, APK or server action.

## 1783 — Align metric/PILL compatibility regression expectations with the measured path (TEST SOURCE CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `8c4d146cd4ddab378b778df79a4a35e2546ec9dc`。
- Corrected the focused markup regression to assert native compatibility for a single combined metric+PILL rule, overlapping metric/PILL rules, and separate metric and PILL ranges. The renderer support regression added in 1782 remains in place.
- Source assertions are present; tests NOT EXECUTED and API 28/35 pixel output remains unverified. No CI/workflow/build/APK/server action.

## 1782 — Enable metric-changing highlights with PILL geometry on the measured native path (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `c0c90d82d3e0aadb9976d21930787f2f127b4be1`。
- Removed the blanket metric+PILL fallback from the early markup gate, native renderer support predicate and coordinator. Metric spans already trigger the request-fenced StaticLayout remeasurement; PILL fill geometry is derived from the resulting measured font size/ink band and does not itself change text advances. The coordinator still rejects explicit horizontal padding, title/body boundary-crossing ranges, and unsupported HTML/image/ZhLayout metric cases.
- Updated unit expectations for combined/overlapping/separate metric and PILL rules, and added a renderer support regression. Tests NOT EXECUTED; compilation and API 28/35 pixel verification remain unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1781 — Fence title metric remeasurement against chapter-offset drift (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `00d085ffbd2953af334cc8c939192fb6aab475bf`。
- Tightened record 1780: the unstyled and metric-styled title passes must retain exactly the same UTF-16 title layout length before the styled result can feed body measurement. A changed anchor length now rejects publication rather than allowing body/page/read-aloud offsets to drift.
- Corrected the concise CI summary to state the supported plain-title second pass explicitly. Added a coordinator contract assertion for the offset fence. NOT EXECUTED; no CI/workflow/build/APK/server action.

## 1780 — Add request-fenced metric-highlight measurement for plain chapter titles (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15802eda2d186c36ffef0e7df17bc8cb12b778a2`。
- Closed the title-side gap left by 1779: title orchestration and paragraph production now accept immutable highlight ranges. The coordinator performs an initial title pass, then remeasures supported title metric ranges with the pinned MetricAffectingSpan path before body measurement; body metric ranges retain their separate source-map-checked second pass.
- Support is bounded to plain StaticLayout titles whose displayed UTF-16 text exactly matches the captured title source, with no title image, ZhLayout, vertical-centering special mode, horizontal padding, PILL geometry, or range crossing the title/body separator. Unsupported cases remain on WebView. Title vertical extent now comes from measured line bounds.
- Added Android title-width/line-height and coordinator contract regressions. NOT EXECUTED; compilation and API 28/35 rendering remain unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1779 — Add request-fenced second-pass measurement for native metric highlights (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `744608af284506a14bc3c2d9f65f0b3e199c1249`。
- SourceBookActivity snapshots original UTF-16 highlight ranges and title-source length into the request, and fences publication against source/book identity, body snapshot, title/highlight-markup identity or range changes, and viewport size/padding changes. The coordinator performs the first body/source-map pass, maps ranges into layout coordinates, then re-runs supported body paragraphs with pinned MetricAffectingSpan paint state and run-level advances before final chapter assembly. It verifies the second source map maps every matcher range identically; final pages, source map and read-aloud offsets come from the second pass.
- The measured path supports body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text. Run widths preserve pinned API 35 half-letter-spacing edge compensation and review-marker width semantics; paragraph-indent columns remain excluded. Metric + PILL and explicit horizontal-padding combinations, title metrics, ZhLayout, HTML, images and [newpage] remain on WebView. Existing PILL-only caps and page-coordinate drawing are preserved.
- Added Android wrapping/line-height, letter-spacing, indent, final page-boundary and read-aloud-offset regressions plus contract/gate tests. NOT EXECUTED; compilation and API 28/35 rendering remain unverified. No CI/workflow/build/APK/server/original APK/data action.
## 1778 — Fence MetricAffectingSpan measure/draw divergence and correct locale run grouping (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ba01705959d72e67518e401d50fe84c953faabad`。
- Final source review found two issues: the native HTML producer captured only MetricAffectingSpan draw state without checking that StaticLayout's measure state matched it, and LocaleList was duplicated in one run comparator but omitted from decoration-run grouping. The producer now captures measure and draw TextPaint independently and fails closed to WebView when any retained metric/shaping property differs; locale is compared exactly once in both run-grouping paths. The superscript fill regression fixture was also corrected to avoid overlapping duplicate columns.
- Added an Android regression for deliberately divergent measure/draw spans and strengthened reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1777 — Preserve LocaleSpan/TextPaint textLocales through native HTML measurement and drawing (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `937404e6690eb9a20843c6adf019c8a8300122f4`。
- HTML MetricAffectingSpan capture previously omitted TextPaint.textLocales. LocaleSpan could therefore measure with one language shaping context and be drawn with the device default locale. The immutable HTML column now retains LocaleList, and both the Canvas reader and highlight ink-measurement path restore it; run grouping also treats locale changes as distinct metrics.
- Extended the custom MetricAffectingSpan Android regression to set/assert a non-default locale and added reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1776 — Apply HTML superscript/subscript baseline shift to native highlight fill geometry (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8e797276e44d8618e2806ddccfe7b208b7899b66`。
- Follow-up rendering audit found HTML columns already moved glyphs and underline/box decorations by `baselineShiftPx`, but fill bands still used the unshifted line baseline. Superscript/subscript highlights therefore painted at the wrong vertical position. Fill-band measurement now includes the first run column's captured baseline shift, which also feeds PILL ink/cap clearance.
- Added an Android pixel regression for a superscript-like HTML column using BASELINE fill. Test NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. Full HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1775 — Fail closed for HTML CSS that the native parser cannot reproduce (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c4979e5d8d932dd686c90cf8dd0a04344e2b7e7d`。
- The native HTML path uses Android Spanned/StaticLayout but does not implement arbitrary inline CSS, embedded stylesheets or class/id selector resolution. It previously could publish a native page after silently dropping these CSS declarations. The producer now detects style blocks, linked stylesheets and class/id/style attributes before measurement and returns a non-publishable result so the live reader retains the WebView rendering for that chapter.
- Added Android regressions for inline style, class selector and linked stylesheet cases. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This is a fail-closed correctness guard, not native CSS support. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlights, full CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1774 — Port upstream rounded PILL fill caps into the native highlight renderer (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a64181e19d85ace497ce43d2484844df5af3abaa`。
- Ported the pinned `TextLine.drawHighlightFills` capsule geometry: derive padding from the measured fill band, compute left/right ink-aware cap radii with `HighlightGeometry.pillRadiusX`, clip caps against adjacent non-text columns, and draw in page-local coordinates. Both the early markup gate and renderer support gate now allow PILL styles without explicit horizontal padding or metric-changing spans.
- Added native compatibility and Android pixel regressions for rounded caps. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. The full HighlightSpacing second pass, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1773 — Translate native highlight geometry from line-local to page-local coordinates (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a6bb08d525da04c0e3595df7ddeac1d390b46f21`。
- A renderer coordinate audit found `HighlightGeometry.fillBand`, `drawEmphasis` and `drawRun` consume line-local Y coordinates, while the Canvas host draws directly in page-local coordinates. The old code therefore placed fill bands, emphasis marks and box bounds at the wrong vertical position on every non-first line. Fill bands now compute against baseline minus line top and add the page offset; emphasis and underline/strike/box drawing translate the Canvas to the measured line origin and use local baseline/height.
- Added Android pixel regressions for fill, box and emphasis placement on a line starting below page origin. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1772 — Render HTML BulletSpan and QuoteSpan through immutable page-line decorations (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d5e74772d18a447106142a23fbf5448aca028287`。
- Replaced the temporary 1771 fallback for standard HTML list/blockquote spans with actual measured decorations: the HTML producer derives bullet center/radius and quote stripe bounds from StaticLayout line geometry and pinned Android span metrics; immutable decorations travel through measured-line input, page-local assembly and the live Canvas reader. Unknown LeadingMarginSpan, LineBackgroundSpan and ReplacementSpan types still fail closed, so unsupported decorations cannot silently vanish.
- Added Android list/blockquote production regressions, page-local coordinate assembly regression and reader draw-contract assertions. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, other unsupported HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1771 — Fail closed for HTML paragraph spans not drawn by the native Canvas host (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1abd7ebfa226b5b726efc462d8bd754e7fb3e21`。
- Call-chain audit found StaticLayout honored HTML BulletSpan/QuoteSpan and other paragraph drawing spans, but the native column model retained only glyph columns; publishing those chapters silently omitted bullets, quote stripes and line backgrounds. The HTML producer now rejects unsupported non-standard LeadingMarginSpan, LineBackgroundSpan and unknown ReplacementSpan before creating a publishable native layout. Standard leading-margin geometry remains measured by StaticLayout; known image/button/horizontal-rule replacement spans retain their dedicated producers. The live coordinator therefore keeps these unsupported chapters on the established WebView fallback.
- Added Android regressions for unordered-list and blockquote HTML. Tests NOT EXECUTED; compilation and API 28/35 rendering remain unverified. This is a correctness guard, not a claim that native list/quote drawing is implemented. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML span drawing, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1770 — Preserve complete MetricAffectingSpan paint state in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `41c58981de8ed639f4ab224fcb9cddd52d1ff8d8`。
- The native HTML producer previously retained only text size, typeface and baseline shift from MetricAffectingSpan, while StaticLayout measured the complete styled paint. Canvas therefore lost textScaleX, textSkewX, letterSpacing, fake-bold, font-feature and font-variation state for custom/extended metric spans. The producer now applies each run's MetricAffectingSpan set once to a private TextPaint snapshot, stores all shaping/draw properties on the immutable HTML column, and the Canvas glyph/highlight-decoration paths consume and compare those exact values. The follow-up source audit also found the renderer's sameBaseTextMetrics call had no definition; added the metric-aware implementation rather than leaving a latent compile failure.
- Added an Android regression that injects a custom MetricAffectingSpan and asserts the complete paint state survives into measured columns, plus reader contract guards. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This does not close HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing persistent highlights, custom CSS, unsupported HTML spans, double-page layout or page animations. No CI/workflow/build/APK/server/original APK/data action.

## 1769 — Route compatible custom-font highlights through the pinned native font provider (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c869835c749213828fa7924d3ff8b3e504cd8d2a`。
- Call-chain review found both the early Activity markup gate and renderer support predicate rejected every non-empty `resolvedFontPath`, despite the pinned `HighlightDraw.obtainTextPaint()` path resolving `ChapterProvider.getHighlightTypeface()` and preserving the original text advance when the font does not change layout metrics. Compatible custom-font persistent highlights therefore never reached the native path. The gates now allow non-metric custom-font styles; decoration runs use the same pinned styled-paint helper for font metrics and split when font path/bold/italic differs.
- Added markup and native-renderer contract regressions for custom-font compatibility and decoration paint reuse. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. This closes only compatible persistent-highlight fontPath rendering; HighlightSpacing reflow, PILL/horizontal-padding geometry, metric-changing styles, custom CSS and remaining HTML custom-font behavior remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1768 — Keep native highlight decorations aligned with HTML font metrics (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c11eb4ba2e4fd75380828a6f591383923a88b5fa`。
- Follow-up call-chain review after 1767 found a real downstream omission: the HTML glyph renderer applied the retained Typeface and superscript/subscript baseline shift, but the persistent-highlight decoration renderer still measured/drew underline, strike and box runs with the base line paint. It also merged adjacent HTML columns with incompatible font metrics into one decoration run. Decoration drawing now uses the HTML run's Typeface/bold/italic state and shifted baseline; adjacent runs split when text size, typeface, bold/italic or baseline shift differ, and HTML/plain runs cannot be merged as if they shared metrics.
- Extended the native reader contract regression to guard the exact decoration paint and run-splitting path. Test NOT EXECUTED; compilation and visual verification remain unverified. This closes decoration parity for retained standard HTML run metrics only; full HighlightSpacing second-pass reflow, horizontal padding/PILL geometry and custom font-provider parity remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1767 — Preserve HTML MetricAffectingSpan typeface in native columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b77b49d67928e1aab07fa16db4bf0b328321f9bf`。
- Continued tracing the native HTML conversion: StaticLayout measured Android MetricAffectingSpan runs, but Canvas columns previously retained only size/color/bold/italic and baseline shift. This caused HTML `<font face>`/TypefaceSpan runs to be measured with one family and drawn with the base reader family. The producer now applies the actual MetricAffectingSpan draw-state updates to a private TextPaint snapshot, stores a differing resolved Typeface on the immutable HTML column, and the Canvas renderer uses it for that run. Superscript/subscript baseline shift now comes from the same complete span pass, avoiding a separate incomplete span dispatch.
- Added a `<font face='monospace'>` regression asserting that the resolved run typeface is retained. Android tests NOT EXECUTED; API 28/35 rendering and compilation remain unverified. This covers standard typeface spans, not custom font-provider loading, full CSS font fallback, or the HighlightSpacing second-pass reflow. No CI/workflow/build/APK/server/original APK/data action.

## 1766 — Preserve superscript and subscript baseline shifts in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `12d4f58ccf50add8331d585e78d964477ec8c925`。
- The measured HTML producer already retained font size, color, links and common inline decorations, but dropped Android's `SuperscriptSpan`/`SubscriptSpan` baseline displacement when converting Spanned characters to typed Canvas columns. It now captures the actual span-adjusted TextPaint baselineShift, stores it as immutable column metadata, and applies it consistently to glyphs, background fills and inline underline/strike geometry. StaticLayout remains the source of line wrapping and vertical metrics.
- Extended the HTML Android regression with `<sup>` and `<sub>` cases asserting opposite baseline-shift directions. Tests NOT EXECUTED; compilation and device rendering remain unverified. This closes only superscript/subscript baseline drawing, not all HTML typography (font-family resolution, custom spans, and spacing/reflow remain open). No CI/workflow/build/APK/server/original APK/data action.

## 1765 — Preserve common HTML inline style spans in native measured columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `755cdbc4bfa0dac5242a94b6f9d3c7825ae0531e`。
- The native HTML producer already measured Spanned text and retained font size, foreground color and links, but dropped standard bold/italic, underline, strike-through and background-color spans when converting each UTF-16 character into a typed HTML column. Added immutable style metadata to `LegadoPageHtmlColumn`, extracted the exact Android spans from the parsed Spanned ranges, and applied those styles during Canvas drawing without changing the StaticLayout-measured positions.
- Added an Android regression covering all five inline style forms. Tests NOT EXECUTED; compilation and device rendering remain unverified. This closes only these common inline spans, not the complete HTML span contract (font family/typeface, superscript/subscript, relative baseline, margins/padding and other custom spans remain open). No CI/workflow/build/APK/server/original APK/data action.

## 1764 — Freeze native reader layout request inputs at submission time (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `eed3abe6c939778b279396e857e2a53c43aea078`。
- The coordinator executes on `Dispatchers.Default`, but its Request previously retained the caller's List and mutable TextPaint references until the coroutine copied them. A caller/config update between submission and worker execution could therefore change the chapter text or measured font metrics under an unchanged request fence. Request now copies the body blocks into an unmodifiable snapshot and privately snapshots both paints at construction; paint access returns fresh copies. The layout worker continues using isolated paints.
- Added a source contract regression for the immutable list and paint snapshots. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Exact HighlightSpacing second-pass reflow remains open.

## 1763 — Route unsupported highlight geometry to WebView before native chapter measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7035e90aa291903dda78cbabcbb52489a37a567a`。
- The live Activity previously built the complete native chapter before checking whether the mapped highlight ranges were supported. Metric-changing, horizontal-padding, custom-font and PILL styles therefore paid the full native layout cost only to fall back to WebView afterward. Added an early check against the already captured matcher snapshot before resolving native layout inputs or measuring the chapter; the later renderer support check remains as defense in depth.
- Added an Activity contract regression asserting the fallback gate precedes the native layout coordinator. This does not claim HighlightSpacing support: exact second-pass reflow remains open. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1762 — Make native highlight support gate independently reject unsupported PILL geometry (SOURCE + EXISTING REGRESSION ALIGNED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3195ffbb420eed1ba845b5da1f9d557e410b057f`。
- Call-chain review found that Activity's markup gate rejected PILL fills, and the existing renderer contract test also required `LegadoPageHighlightRenderer.supports()` to reject them, but the renderer-level predicate omitted the PILL condition. Added the same fail-closed geometry condition to the renderer predicate so direct callers cannot bypass the WebView fallback policy.
- Existing PILL regression assertion now matches the implementation. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Full HighlightSpacing geometry, metric/padding layout support, custom font-provider parity, complete HTML span styling, double-page layout and remaining page animations remain open.

## 1761 — Fail closed on pill-cap and mixed HTML text-metric highlight geometry (SOURCE + REGRESSION SOURCES UPDATED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1f2dcc215e06334852832af331819304e609be96`。
- Source comparison against pinned `TextLine.drawHighlightFills()` found that PILL fills need measured ink clearance, horizontal cap padding, and independently resolved left/right radii. The native renderer does not yet carry those geometry inputs, so PILL fill matches now remain on WebView rather than rendering an inaccurate capsule.
- Fill runs now split when measured text size or HTML base metrics differ; underline/strike/box runs also split across incompatible text/HTML metrics. This prevents one HTML span's font metrics from being reused for adjacent differently-sized spans.
- Added PILL fallback and metric-run contract regressions. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Remaining: full HighlightSpacing/pill-cap geometry, text-metric and horizontal-padding support, custom font-provider parity, complete HTML span styling, double-page layout, remaining page animations and authorized end-to-end validation.

## 1760 — Render supported persistent Legado highlights in the native Canvas reader (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0443c22cca64aae2b93600c6ac490e630f40fa7b`。
- Extended the shared highlight markup snapshot to retain exact matcher-produced UTF-16 ranges. The native Activity maps title/body matches through the assembled chapter source/layout map before publishing the immutable page model.
- Added Canvas rendering for compatible highlight fills, text color/weight/italic/shadow, underline, strike, box and emphasis. Continuous fill/decor runs are grouped across adjacent measured columns; paragraph-indent columns remain excluded.
- Styles that change measured text metrics, reserve horizontal padding, or require custom font loading still use WebView fallback; custom CSS remains WebView-only. Added matcher-offset, source/layout mapping, unsupported-style gating and Activity/renderer contract regressions.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Remaining: full HighlightSpacing metrics/padding, custom font-provider parity, complete HTML span styles, double-page layout, remaining page animations and authorized end-to-end validation.

## 1759 — Keep coordinator contract regression aligned with stricter page-table validation (TEST SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8641f1369d4f0204d873a616273a3d56a6c38e6b`。
- Updated the coordinator source-contract regression after publishability was strengthened to require a complete page table with one-to-one page-start/rendered-page cardinality. The test now checks both conditions instead of the superseded simple completion predicate.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1758 — Align live-reader contract test with source-to-layout speech mapping (TEST SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6d9e8effe7e95dd5dbd7ba39c0258230f70aaf4d`。
- Updated the Activity contract test to assert the actual retained source-layout map and native view speech-position handoff, rather than an obsolete direct page-index call that was replaced by the source-to-layout highlight bridge.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1757 — Keep the Canvas column renderer exhaustive for future typed column variants (SOURCE REVIEW UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5a45cc53af1276729d4d17a40cd977189cd07d27`。
- Added an explicit no-op fallback for unrecognized measured column types so future typed column additions cannot make the native Canvas renderer fail Kotlin exhaustiveness checks or accidentally draw with an unrelated branch.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1756 — Persist native page progress through the same periodic lifecycle hook (SOURCE UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `030359bb7370ad0a54e55184295e3b971b53c099`。
- The periodic progress persistence hook now routes to the native page-index key when the Canvas reader is active and to paragraph viewport persistence in paragraph mode, avoiding accidental writes of the hidden WebView's stale scrollY over the active reader position.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1755 — Add reader tap-zone navigation and restrict native links to HTTP(S) (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `11b36cfc3ff9d195f2a88b950cf6db01e43da74b`。
- Native reader now supports left/right edge tap page turns, center tap to open the reader tools, and keeps image/link/button/review hit testing ahead of the page zones. User-initiated page turns detach read-aloud follow.
- HTML link activation is restricted to HTTP/HTTPS; non-web schemes are blocked rather than passed to Android intent resolution.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1754 — Allow native pagination when highlight markup has no active matches (SOURCE + REGRESSION UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fd1daa399ca8b37c6a8948de9105238105ac8c2c`。
- The chapter loader always builds paragraph HTML, even when no highlight rule matched. The previous fallback gate treated any non-empty paragraph markup as styled highlights and therefore prevented native pagination from activating. Added an explicit `hasHighlights` bit to the markup result and now retain WebView only when there are actual matched highlight ranges.
- Custom CSS remains a WebView fallback; actual highlight matches remain a WebView fallback until native persistent highlight drawing is implemented.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1753 — Keep custom CSS and highlighted HTML on the compatible WebView path (SOURCE + FALLBACK POLICY UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b845add59ff0cf2e7a7ee4b3557264c555f28b20`。
- Exposed a read-only active-CSS check and made native pagination fail closed to the existing WebView whenever an enabled custom CSS profile or non-empty rendered highlight markup is active. This prevents the new Canvas host from silently discarding user CSS/manual highlight styling it does not yet reproduce.
- Native paragraph indentation now avoids applying a second indent when the processed chapter content already carries the pinned indentation.
- Native rendering remains an incremental path: unsupported CSS/highlight chapters continue using the existing WebView. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1752 — Match native title/body paint defaults to the active Legado reader config (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8c0345580077d1b166d2ece74102a529d2c94d55`。
- Native paint capture now follows the configured body font family/weight and letter spacing; title size uses the configured titleSize with the pinned zero-means-body-size fallback, title color uses the explicit title color when present, title font follows the resolved title font, and title weight preserves the `-1` follow-body behavior. Title line spacing uses the configured tenths value.
- This improves the scalar paint snapshot but does not yet port ChapterProvider's font-file resolution, full Paint state, or every reader paint option. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1751 — Rebuild native pages after reader-style changes and preserve title-image click scripts (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `73cb7fc4ff346003a10953a57ba48b282e78a051`。
- Style/font/spacing/theme document rebuilds now invalidate and clear the previous measured page result before rendering. If the user was in paragraph-list mode, leaving it schedules a fresh native layout rather than reusing pages measured with stale settings; WebView remains visible until the new result is complete.
- Title images and other page images without a matching body anchor now still retain their original AnalyzeUrl expression and click script through a chapter-scoped synthetic anchor. Image preview uses the stripped URL, while the source runtime receives the original expression.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1750 — Preserve full-height reader layout across native and paragraph mode handoff (SOURCE + CONTRACT UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d6b254cfcdb561f10660ed66a5f2c1a19bb5782c`。
- Corrected the new layered reader container's visibility arbitration: when the experimental paragraph list is active, the entire native/WebView content frame is hidden so the list retains the full reading viewport; returning restores the frame and chooses the complete native page host or the WebView fallback.
- Manual native page swipes now detach speech follow and clear the transient speech highlight. Stop/clear events also clear hidden native highlights while paragraph mode is active, preventing stale highlighting when switching back.
- Extended the existing Activity contract regression for the full-height container handoff. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1749 — Connect source-to-layout offsets to native read-aloud highlighting (SOURCE PATH ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0d4150104cff9da2d2ce2b096792b9e8f9e3efc4`。
- Extended the assembled chapter result to retain its verified source/layout map. The native page view now maps the read-aloud UTF-16 source position through that map and the measured title prefix into the exact typed text/HTML/image column, draws a transient active-column background, and follows the corresponding measured page without feeding a layout offset back into the source-coordinate progress store.
- Connected the native Activity's speech-follow and clear-highlight paths to the new source-to-layout bridge. The page table remains publishable only when page starts and rendered page count are one-to-one.
- This is the transient read-aloud highlight path, not the full pinned HighlightSpacing/HighlightDraw style system or persistent/manual highlight decoration. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1748 — Enforce one-to-one page-table publication and normalize image request URLs (SOURCE REVIEW UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c2d49d4cb299e0f734ec7c9b0d0c2dcd5c369172`。
- Tightened native layout publishability: the measured page-offset table must contain exactly one source-coordinate page start per rendered page, in addition to matching chapter length and completion. This prevents page-index consumers from indexing a deduplicated/incomplete source map as though it were one-to-one with the renderer.
- The native page image loader now strips the pinned AnalyzeUrl comma/JSON option suffix before passing the URL to Glide, while retaining the original expression for option/click semantics. A new layout request clears the prior chapter's image targets and page snapshot before measurement.
- The Activity continues to fall back to WebView whenever layout/model/image/page-map requirements fail. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1747 — Tighten native reader page lifecycle and coordinate handoff (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bc143f682fd66b48f32d5742eb1509a425fd0bc2`。
- Corrected the live body-text join to use the same single UTF-16 newline separator as the pinned chapter-content plan; without this, multi-block chapter lengths could not match and the page map would fail closed.
- Native image requests are now limited to the visible page, cancelled/fenced on page changes and view detachment, and re-requested on attachment. Corrected image Canvas coordinates so view padding is applied once, not twice.
- Added user-page-navigation detachment from speech follow; manual page changes now persist their source UTF-16 start to the retained read-aloud session. Native bookmarks store page index separately from the legacy WebView pixel bookmark to avoid cross-mode coordinate corruption. Coordinator input length now validates only against the actual requested body blocks.
- Added focused page-offset lookup regression source. Remaining parity gaps are still open: complete highlight drawing, HTML style fidelity, font-provider parity, double-page and animation, and fully executed validation. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1746 — Wire measured native pages into SourceChapterActivity with WebView fallback (LIVE READER PATH ADDED; NOT VALIDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d3a16dcd5f13e241fc39d5dff76dbb19838c486f`。
- Connected the actual `SourceChapterActivity` chapter result to the real Legado model bridge, request-fenced image/review input resolver, title/body layout coordinator and native Canvas page view. Layout is attempted only when the persisted Book/BookChapter/BookSource identities resolve and the processed body text exactly matches the reader's UTF-16 text; unresolved images, incomplete source maps, stale requests or mismatched read-aloud coordinates retain the existing WebView.
- Native pages are now an alternate live reader surface in the existing reader container. Added chapter-scoped source-aware image click/preview handling, HTML link opening, button/review feedback, page swipe navigation, native page-index persistence/bookmarks, seek/progress mapping and measured page-table publication to read-aloud snapshots. The experimental paragraph-list mode still takes precedence and falls back to WebView.
- Added page-offset lookup by UTF-16 position and a live Activity source-contract regression. The renderer still does not yet reproduce the full pinned HighlightSpacing/HighlightDraw style system, all HTML span decorations, font-provider behavior, double-page layout, or every page-turn animation. Native display must remain fail-closed to WebView when required inputs are absent.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1745 — Connect real title/body producers into one request-fenced layout coordinator (SOURCE + CONTRACT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `63cb94735ed336e39643f4de7e73f59e8b2b1264`。
- Added `LegadoPageReaderLayoutCoordinator`: clones caller paints, creates the pinned chapter-content plan, runs title-image/title-text and body text/HTML/image producers in the same request, attaches request-scoped review columns, assembles measured pages, and exposes a publishability predicate requiring a complete chapter and complete source-mapped page-offset table.
- Cancellation and generation freshness are checked before/after every producer stage; stale requests throw cancellation rather than returning a publishable chapter. Missing body blocks or page-offset maps remain explicit incomplete results.
- This coordinator is not yet invoked by `SourceChapterActivity`; model/config capture and Activity-to-native-view handoff remain the next live integration step. The renderer and coordinator are now real production components, not yet the active screen. Regression sources NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1744 — Begin the native measured-page reader host (RENDERER ADDED; LIVE ACTIVITY WIRING OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `738850397c7d26b26aa6e286b4ec7b4c20bb5040`。
- Added `LegadoPageReaderView`, a native single-page Canvas host that consumes the immutable measured `LegadoPageTextChapter` directly. It draws captured TextPaint columns, HTML text/rules, measured image columns, review-column fallback and button actions; it owns horizontal page navigation, page-start UTF-16 publication, column hit testing and source-aware Glide image requests with detach cleanup.
- Corrected the prior 1742 regression: pinned SINGLE image behavior must retain `startsNewPage=true` even for the first image. The assembler's empty-page finish is a no-op, while the page-origin reset is necessary to preserve the vertically centered line coordinates. Restored that contract and corrected its first-image regression. Record 1742's opposite claim is superseded.
- Added a source-contract regression for the native view. This is a real renderer component, but it is NOT YET wired into `SourceChapterActivity`: live model/config snapshot creation, request-fenced producer orchestration, UI handoff/fallback, progress/bookmark/read-aloud synchronization and full HTML/review style drawing remain open. No claim of active-reader integration.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1743 — Preserve upstream default standalone dispatch for body images (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1b5bfc9ed52a998f1c1c328f3aa2c8e4b6d37e3`。
- Compared the pinned body-image branch: when no per-image style is supplied, small images use the inline `text` placeholder, while a larger image with no global style falls through to the ordinary standalone `setTypeImage()` branch. The local resolver instead returned null for the latter, marking an otherwise measurable chapter incomplete.
- Added the explicit `DEFAULT` standalone dispatch sentinel for body images when both per-image and global styles are absent. Added regressions for large-image standalone fallback (including click retention) and the unchanged small-image inline placeholder.
- This closes the missing-style dispatch gap only; missing cached dimensions still fail closed, and no image is downloaded or cached by the resolver. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1742 — Match SINGLE-image page ownership to pinned setTypeImage (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `af293d9d8bf32e438486953f607eae6b17b9d0d1`。
- Rechecked the pinned `TextChapterLayout.setTypeImage()`: SINGLE image layout calls `prepareNextPageIfNeed()` only when the current page Y (`durY`) is greater than zero. The local producer had regressed to setting `startsNewPage=true` even for a first image at Y=0.
- Corrected the SINGLE branch to start a new page only when `currentTopPx > 0f`, while preserving vertical centering and the existing non-empty-page transition. Updated the first-image regression to require no page break at Y=0; the existing Y=80 case continues to require a page break.
- This repairs the image geometry/page-ownership contract only; the independent page model is still not wired to the active WebView/RecyclerView reader. Regression source NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1741 — Trace independent pagination into the active reader and identify the renderer boundary (CALL-CHAIN AUDIT; MIGRATION STILL OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cedee715405c79eadd067bce7bf30092954aef0a`。
- Re-read the required project instructions, quick-start, completion status, third-category index and CI summary. Compared the pinned `HighlightSpacing` / `HighlightDraw` sources with the current independent column/line model.
- Production call-site search confirms the independent `LegadoPageChapterTitleLayoutProducer`, `LegadoPageChapterBodyLayoutProducer`, `LegadoPageTextLayoutAssembler` and `LegadoPageLayoutInputResolver` currently have no live reader invocation. Their references are declarations and regression sources, not the active reader flow.
- Traced `SourceChapterActivity`: `renderReaderDocument()` feeds `ReaderCssDocument.build()` into `WebView.loadDataWithBaseURL()`; optional paragraph mode uses `ReaderParagraphAdapter` / `RecyclerView`. `readAloudSnapshot()` omits `pageOffsetTable`, leaving its default null. No production assignment currently publishes an independently measured page table.
- Pinned `HighlightSpacing` is coupled to the old `TextChapter`, `TextLine`, `BaseColumn` / `TextBaseColumn` / `TextHtmlColumn`, `ChapterProvider`, `ReadBookConfig`, `PaintPool`, `HighlightDraw` and native page renderer. Those old page entities/renderer are absent from the current tree; the independent model has different typed columns and no Canvas text renderer. Copying the old file unchanged would not compile or satisfy request-scoped isolation.
- **Safety decision:** do not attach native measured page offsets to the WebView/RecyclerView reader. Those are different layout coordinate systems; doing so would misreport page numbers and speech jumps. Do not claim highlight geometry is complete from the geometry helper alone.
- No production source changed in this record. No CI, workflow, build/APK, server, original APK or original data action. All pagination closure groups remain open where not explicitly completed by records 1736–1740.
- Required next implementation boundary: provide a real request-fenced page-rendering host that consumes the independent chapter model while preserving the existing reader appearance/behavior; then connect measured layout, HighlightSpacing/HighlightDraw, cancellation/publication and page-offset consumers to that same renderer. Until that host exists, native page-offset publication and end-to-end page validation must remain disabled.

## 1740 — Migrate pinned highlight geometry primitives and upstream regression fixtures (SOURCE + TEST ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4e57358c969b7b530fd6dc914a30e425ba62eae9`。
- Ported the pinned pure `HighlightGeometry` contract unchanged: pill clearance/radius, fill bands, strike/glyph positions, underline render bounds and wave point generation.
- Added the pinned geometry regression fixture covering pill clipping/clearance, glyph metrics, wave bounds, underline extents and fill-band clamping. This closes the geometry utility dependency only; it does not claim HighlightSpacing calculation or Canvas drawing is wired into the independent page renderer.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action.

## 1739 — Exercise paragraph metadata and reconstructed paint in Android layout regressions (ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ae7682b35f543c4f7a389b8227bd00dfb24267a3`。
- Extended the Android paragraph-producer regressions to assert that only the final wrapped line carries the paragraph-end flag, indent columns retain the upstream indent role, and every emitted text line captures paint metrics.
- Added a TextPaint round-trip regression for size, scale, skew, letter spacing, density, color, typeface and font ascent/descent, using a reconstructed private paint from the immutable snapshot.
- Test source updated; NOT EXECUTED. This validates the producer contract only and does not close native HighlightSpacing drawing or live reader publication. No CI/workflow/build/APK/server/original-app/data action.

## 1738 — Preserve line-local paint metrics and paragraph boundaries for highlight layout (SOURCE + REGRESSION SOURCE ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9cf7dc76bee94f7d64365872931a08249a69da31`。
- Added an immutable per-line TextPaint snapshot (font metrics, typeface, size/scale/skew, letter spacing, density, color/flags and supported font/word-spacing settings) with private-paint reconstruction. Ordinary paragraph and HTML StaticLayout producers capture it once per layout; the page assembler preserves it on the owned TextLine.
- Propagated the pinned paragraph-end boundary through measured lines and retained HTML line identity. Ordinary paragraph producers mark only the final measured line as paragraph end; HTML producers mark StaticLayout paragraph-ending segments. Text columns now retain the upstream paragraph-indent role emitted by LineColumnLayout, rather than losing the kind in the callback.
- Added an assembler regression for paint snapshot, HTML/paragraph-end flags and indent-column retention. This is a prerequisite contract only: HighlightSpacing calculation/drawing is not yet ported or connected to a live page renderer. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; WebView UI unchanged.
- Remaining pagination closure: image-placeholder highlight drawing/spacing parity (image columns are not text MetricAffectingSpan targets), full body-image and ZhLayout/title-image metric/padding parity, custom CSS and remaining HTML span/font-provider parity, double-page/remaining animations, API 28/35 rendering, and executed focused/end-to-end regressions. Metric reflow around images is supported only for adjacent text ranges that do not touch image placeholders.

## 1737 — Integrate right-title review inset and pinned review-column edge geometry (SOURCE + REGRESSION SOURCES ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d72475472bad67fc1efe0351e9e0f6f8268d0136`。
- Captured right-title mode and source review capability in the immutable layout snapshot. When no summary provider exists, JS review-function capability or configured rule-review summary URL can reserve title space; when a provider exists, the actual title count decides. The chapter-title producer now applies the pinned trailing inset only for right-aligned review-capable titles with body content, non-volume chapters and non-SINGLE image style, and carries inset/padding/applied metadata through measured lines into assembled TextLines.
- Review columns are now suppressed for non-right-aligned title lines. Corrected review-column placement to use the pinned 1.dp page-edge inset rather than reader right padding. Added resolver, title-producer, assembly-retention, left-title gating and exact edge-position regression sources.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

## 1736 — Add fail-closed HTML raw-to-Spanned UTF-16 mapping and compose it into chapter offsets (SOURCE + REGRESSION SOURCES ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ee908cb0c257484f2991d5712bae1095cb26bf0a`。
- Added a parser side-channel aligning raw HTML UTF-16 ranges with the actual Android `Html.fromHtml(FROM_HTML_MODE_COMPACT)` Spanned output. Ordinary text is source-backed; decoded entities and image tags are replacement segments; removed tags and button action suffixes are skipped; generated BR/block newlines and HR output are synthetic/tag replacements. Supplementary Unicode is processed by code point while preserving UTF-16 boundaries. Unmatched visible characters/spans and non-newline output gaps fail closed.
- Composed the HTML-local map into the chapter-wide map, including extracted `<usehtml>` wrapper ranges and inter-block separators. Corrected HTML cursor accounting to match pinned `setTypeHtml()`: HTML contributes its parsed Spanned length only; it does not receive the ordinary-text block's additional synthetic newline.
- Added Android regressions for entity decoding, BR-generated newline, numeric supplementary entity, image-tag replacement, and full HTML block composition; added a JVM regression for preserving replacement/synthetic segments when composing maps. All tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

## 1735 — Keep HTML standalone-image lines in monotonic chapter order (SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `df3f31d266b4c1213996accd7f2a1755181db1d7`。
- Follow-up assembler-contract review found that emitting a standalone image before its containing HTML line left measured chapter positions out of order (the image placeholder can occur after the line's initial text). The HTML producer now flushes the preceding text segment, emits the one-UTF-16-unit standalone image line at its exact placeholder position, and continues with the following segment. This preserves monotonic source positions and keeps text before/after the image on the correct sides of the image-owned page transition.
- Extended the HTML standalone-image regression to assert nondecreasing measured chapter positions.
- Raw-markup-to-Spanned mapping remains open and HTML sourceLayoutMap remains null. Regression sources NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

## 1734 — Dispatch standalone HTML ImageSpans through pinned image-page geometry (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ee93da4d26b7acafaa848fb80fda27933e89c570`。
- HTML ImageSpan handling now resolves both inline and standalone styles. Inline images remain columns on the HTML line; non-TEXT images call the existing standalone image geometry producer with the HTML UTF-16 placeholder position, resolved width/style/click, viewport geometry, page animation mode, paragraph spacing and touch extension. The standalone image line is emitted at the same point in the line walk as pinned `setTypeImage()`, before the containing HTML text line is appended.
- The chapter-body producer now passes its captured viewport/image-layout parameters into the HTML producer. HTML image resolution also preserves the upstream default standalone style when no global style is configured. Added an Android regression for a SINGLE-style HTML image, including source position, page ownership, geometry and click retention.
- **This closes standalone HTML image geometry dispatch only.** Raw-markup-to-Spanned source mapping remains unimplemented; HTML body sourceLayoutMap remains null, so chapter completion and page-offset publication remain fail-closed. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

## 1733 — Trace pinned HTML image layout and source-mapping contract (UPSTREAM REVIEW; IMPLEMENTATION OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `e886071f514739be4b1f4599d964f5a4fd2a65e8`。
- Compared the complete pinned `TextChapterLayout.setTypeHtml()` image branch with the local HTML producer. Upstream first parses HTML to Spanned and records source segments; while shaping each line, an `ImageSpan` with URL options resolves per-image style/width/click. A style whose uppercase value is `TEXT` becomes an inline image column; every other style dispatches to `setTypeImage(..., htmlSourcePosition = charIndex)`, which owns standalone image geometry/page transitions and source-image mapping. An ImageSpan without URL options also dispatches through the global image style.
- Local `resolveHtml()` currently handles only the inline TEXT branch; `LegadoPageHtmlLayoutProducer` returns incomplete with `html-standalone-image-requires-page-dispatch` for other styles. The local `Html.fromHtml()` result also has no exact raw-markup-to-Spanned source map, so arithmetic offsets are unsafe for entities, removed tags, generated newlines and image spans. The pinned `recordHtmlSource()` / `ParagraphItems` mapping semantics must be ported or equivalently reproduced before a complete source-layout map can be published.
- This record corrects the implementation target; it does not claim the gap fixed. No production source or regression was changed in this review; tests remain NOT EXECUTED and compilation unverified. Next: implement standalone HTML image dispatch with page ownership and exact source mapping together, then add mixed inline/standalone/entity/newline/click/page-boundary regressions. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1732 — Match HTML image-option dispatch and retain click actions (SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `90ba18b1c99e58f56f858a8a7965db95647ce367`。
- HTML now uses a dedicated image-option resolver matching the pinned HTML branch: per-image style overrides global style, text/TEXT matching is case-insensitive for HTML, and URL click actions survive inline image-column creation. This intentionally remains separate from ordinary body-image case-sensitive dispatch.
- Updated the HTML image regression to cover scaled dimensions and click retention. NOT EXECUTED; compilation unverified. Standalone HTML image page dispatch and exact HTML source mapping remain open, so HTML chapters cannot yet publish complete page-offset tables. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1731 — Repair HTML image-parser call formatting found during source review (SOURCE CORRECTION, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6d82357468079ffc8ace7c68df36819013a6b50e`。
- Follow-up review caught a literal escaped-newline sequence in the new HTML producer's ImageGetter call. Replaced it with valid Kotlin multiline syntax; the call now passes captured image dimensions and visible width to the parser.
- Source corrected; regression sources remain NOT EXECUTED and compilation unverified. HTML source mapping, standalone image page dispatch and live reader publication remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1730 — Measure HTML inline images before Spanned shaping (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44bb8a4a8e08ac8b33b45dec8fa6b00e5fd6204b`。
- HTML ImageGetter now receives the immutable cached image-size snapshot and visible width, applies the pinned per-image width option before StaticLayout shaping, and sets the placeholder drawable bounds. The HTML producer uses the same option resolver and rejects an image when its actual dimensions are unavailable instead of accepting a collapsed zero-width span.
- Added Android regression sources for ImageGetter dimensions and the measured inline HTML image column. NOT EXECUTED; compilation unverified.
- HTML original-markup/Spanned source mapping remains null; standalone HTML image page dispatch, live reader measured-page publication, title-review/highlight completion and page-layout lifecycle remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1729 — Replace obsolete HTML fail-stop regression with measured-dispatch coverage (REGRESSION SOURCE CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `22e3946a819e89cf26e1e690d8d2adb65f38a5a4`。
- Follow-up review found the body test still asserted the old HTML fail-stop contract even though the new producer is now dispatched. Replaced it with assertions for measured HTML line positions, styled text/link columns, and the deliberate null source map.
- Test source corrected but NOT EXECUTED; compilation unverified. HTML source mapping, standalone HTML image page dispatch, live reader publication, title-review/highlight completion and page-layout lifecycle remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1728 — Correct HTML rule column source range and preserve pinned StaticLayout spacing (SOURCE REVIEW CORRECTION, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f2b2e4993bc218d6f02b669a43bd1372de90f66f`。
- Static review of record 1727 corrected two HTML producer details before validation: horizontal-rule display metadata is now separate from its one-character UTF-16 source range, and HTML StaticLayout no longer inherits the ordinary paragraph line-spacing multiplier (the pinned HTML path uses StaticLayout defaults).
- HTML source mapping remains null for <usehtml>, and standalone HTML images remain fail-closed until their page-break/image dispatch is integrated. Regression sources remain NOT EXECUTED; compilation unverified. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1727 — Measure HTML Spanned blocks and connect body dispatch (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `638e4ba8157ef8bcef0a15cd04ed5e1087ddf40f`。
- Added a dedicated Spanned/StaticLayout producer and connected it to chapter-body dispatch. It emits typed HTML text/link columns, button hit columns, horizontal-rule columns and inline image columns when the pinned image-option resolver can resolve them. Unsupported or unresolved standalone HTML images fail closed rather than being flattened into text.
- HTML markup-to-Spanned source mapping is still not exact: body sourceLayoutMap remains null for HTML, so the assembler must not mark the chapter complete or publish read-aloud page offsets. This record closes only the first HTML measurement/dispatch slice, not full HTML support or live reader publication.
- Updated the body regression and added Android HTML layout regression sources. NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing reader UI unchanged.

## 1726 — Fence initial-load failure UI and complete stale navigation callbacks (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fb6dfa3e36e8bc95c66171ceeeed752d3517844d`。
- Follow-up review found two remaining edges in the new chapter generation fence: an obsolete initial-load failure could still replace the current status message, and a superseded chapter worker could exit without completing its still-current read-aloud callback. Both now check the generation; stale callback completion is suppressed if the read-aloud request itself has already been superseded.
- Extended reader host source-contract assertions for both edges. Regression source UPDATED, NOT EXECUTED; compilation unverified.
- This closes the remaining callback/status edges for chapter-load generation fencing. It still does not forcibly interrupt synchronous engine work or implement the independent page-layout job/generation lifecycle.
- HTML Spanned StaticLayout/image/link/button columns and exact source mapping, title-review integration, complete highlight geometry, real measured-page producer publication, page-layout cancellation/resource release, and executed end-to-end regression remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing UI unchanged.

## 1725 — Fence every reader chapter load against newer navigation (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `616eb58c994e9f34c77a3d48de12d3133a241e58`。
- Added a reader-wide chapter-load generation independent of the read-aloud callback generation. Initial content and delayed TOC publication both check the captured generation; chapter navigation checks it after content fetch and again before rendering, so a stale queued result cannot overwrite the latest chapter. Activity teardown invalidates the chapter generation.
- Extended the existing reader host contract regression to require the generation field, capture/check points and teardown invalidation. Regression source ADDED, NOT EXECUTED; compilation unverified.
- This closes stale chapter-result fencing for the existing reader load path. It does not forcibly interrupt an already-running synchronous engine request, nor does it replace the separate pending page-layout generation/job cancellation still required by pagination Phase 3.
- HTML Spanned StaticLayout/image/link/button columns and exact source mapping, title-review integration, complete highlight geometry, real measured-page producer publication, page-layout cancellation/resource release, and executed end-to-end regression remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing UI unchanged.

## 1724 — Preserve UTF-16/code-point distinction for inline title-image width (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `80b08b32d75f262fd573fbfdcca95f7dd63aba1e`。
- Corrected the title inline-image width override index to use Unicode code-point count, while retaining UTF-16 chapter positions. The Android regression now places a supplementary emoji before the inline placeholder to exercise both coordinate systems.
- Regression source UPDATED, NOT EXECUTED; compilation unverified.
- The six pagination closure groups remain open except for the implemented inline-title-image column slice: full HTML Spanned/source mapping; title-review inset integration; full review/highlight geometry; live reader invocation and page-offset publication; request-generation lifecycle/cancellation; executed regression and end-to-end validation. Do not claim pagination Phase 3 complete.
- Pagination Phase 3 is the independent third-category page-layout migration workstream, not core roadmap Phase 3 (Rhino/BaseSource/JS lifecycle). No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1722 — Reject body lines and page breaks before the measured title boundary (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cd53b0b0bd97586934c17d7529ea59d02b9bb1b3`。
- Tightened chapter assembly beyond checking the producer's declared body start: every measured body line and page-break offset must also be at or after the title's measured UTF-16 boundary, and the body's final cursor cannot move backwards. Added a regression for a stale body line even when the declared start is correct.
- This closes the title/body boundary validation gap in the isolated assembler. Regression source NOT RUN; compilation unverified. Production reader wiring, inline title-image mapping, review insets, HTML Spanned layout and full highlight geometry remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1721 — Bind measured title output to body start and final chapter assembly (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `361e228bd5ab3c1eac9b1d4472c5dade2b74cfc5`。
- Added the body's absolute UTF-16 start to its result and a chapter-level assembler entry point that derives the context title length from the measured title, checks that body measurement starts exactly at the title boundary, and prevents an incomplete title from publishing a complete chapter/page-offset table.
- Added JVM regression coverage for title/body offset continuity, derived title length and stale-offset rejection. This closes the title-result → body-result → measured assembler contract only; production reader wiring, inline title-image mapping, review insets, HTML Spanned layout and full highlight geometry remain open. Tests NOT RUN; compilation unverified. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1720 — Orchestrate standalone title image before title text (PHASE 3; SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d51b55a40293db11ce0d8fa7d3b1408ba0d94dee`。
- Added `LegadoPageChapterTitleLayoutProducer` to connect the existing title-image and title-text producers in the pinned `getTextChapter()` order. A standalone title image contributes its one-character UTF-16 placeholder before title text; title text retains its UTF-16 start, and its trailing synthetic newline is included in `titleLayoutLengthUtf16`.
- Added Android regressions for image-before-text ordering, image click/source column retention, emoji UTF-16 title length and inline-image fail-closed behavior.
- Inline title-image placeholders are still explicitly incomplete because their image-column mapping is not yet merged into title text. Asynchronous title-review insets/spacing, HTML Spanned layout, highlight geometry and live reader publication remain open. Regression source NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1719 — Add title text measurement and title-page placement producer (PHASE 3; SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `16201536c541fc28b9a2b1b183971cd28ceb7bf1`。
- Added `LegadoPageTitleTextLayoutProducer`, reusing the chapter's pinned StaticLayout/ZhLayout paragraph shaper with title punctuation-compression opt-out. It preserves UTF-16 title offsets, marks paragraph 0/title lines, applies title top spacing, title line/paragraph spacing, optional empty-content/SINGLE vertical centering, and START/CENTER/END column positioning. It returns the exact title layout length and next body Y.
- Added Android regressions for title UTF-16 measurement/top spacing, centered-column translation without offset mutation, and vertical-centering/top-spacing floor.
- Scope is deliberately bounded: this producer does not yet merge inline title-image placeholders, apply asynchronous title-review insets/spacing, or coordinate a standalone title image with body layout. It must be wired by the chapter orchestrator before claiming end-to-end title support. Regression source NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1718 — Correct title FULL image regression to pinned viewport scaling (PHASE 3; REGRESSION SOURCE CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b39a4104313d9f3ce7e4f7c8f5e607232a4bcdc0`。
- Static review caught an incorrect expectation in record 1717's new test: the URL width option first scales the captured source dimensions, but pinned `setTypeImage(FULL)` then expands the image to the full visible width while preserving the scaled aspect ratio. Corrected the expected measured bounds and final geometry from 240×120 to 480×240 at the 480 px viewport, retaining the 12 px horizontal origin and click action.
- Regression source CORRECTED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1717 — Connect title-image options to measured standalone geometry (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7cfd6410df679ba39cd188d15f3878f76516d9b6`。
- Added `LegadoPageTitleImageLayoutProducer`: title-specific URL options feed the shared pinned standalone-image geometry producer, retaining title ownership, chapter position, click action, width scaling, page-origin/centering and scroll-page behavior. Inline `text`/`TEXT` images are handed back to the title text caller without creating standalone image lines; missing standalone dimensions fail closed.
- Added JVM regressions for title FULL geometry with percentage width/click, inline review-placeholder handoff and missing-dimension failure.
- This closes the title-image option-to-geometry adapter only. It does NOT yet measure title text, merge inline placeholders into title text, calculate title spacing/title offsets, or orchestrate title/body pagination. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1716 — Match exact pinned HTML span measurement metrics (PHASE 3; SOURCE CORRECTION, REGRESSION SOURCE RETAINED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main acfdb069f090a4d7fc4ac2e9f1730658db9f8819.
- Follow-up source comparison corrected the new parser's span metrics to the pinned TagHandler exactly: button width truncates measured text plus horizontal padding before adding margins; HR width truncates the measured placeholder; both spans update only the upstream ascent/descent fields and leave top/bottom untouched.
- No new test execution or build. Existing 1715 Android regression source remains NOT EXECUTED. Full HTML StaticLayout/image columns/source mapping remain open; no CI/APK/workflow/server/original-app/data action; UI unchanged.

## 1715 — Preserve pinned HTML button/HR spans during <usehtml> parsing (PHASE 3; PARSER + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main d24aba74bede9147a28c840d0d5cbb2a93c0586e.
- Added an isolated Spanned parser for the pinned custom <button> and <hr> TagHandler behavior. Button markup is replaced by its visible name while retaining the exact @onclick: action and measured ReplacementSpan range; HR retains the upstream em-dash plus newline placeholder and vertical metrics. Android Spanned UTF-16 offsets are preserved; no reader/global-state or image-cache access occurs.
- Added Android regressions for button text/action/span range, HR placeholder/range, and the no-delimiter plain-text fallback. Tests NOT EXECUTED; compilation unverified.
- This closes only HTML custom-tag parsing; StaticLayout HTML lines, image spans, HTML source mapping and final HTML columns are not yet connected to the chapter producer. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 永久执行要求（用户明确要求）

发现任何缺口、失败或阻塞，必须继续追到实际源码、调用链、数据/状态流和固定上游契约；在当前授权范围内能修的，直接完成最小完整修复、回归测试和必要文档同步，并复查闭环。不得仅发现、列出、解释后就汇报，也不得把可修问题留给用户催促或下一轮。只有当前可修范围全部处理并复核后才能汇报。确有客观阻塞或超出授权边界时，先穷尽可执行排查与替代路径，提供具体证据和唯一所需条件；不得越权执行 CI、构建/APK、工作流或服务器操作。

---

## 1708 — Preserve horizontal page origin for standalone image columns (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9da3b27c40d9de69edc1e3a98d4c39cba838e657`。
- Static review of the newly connected image path found that standalone geometry supported an absolute horizontal origin, but the chapter-body producer always left it at zero. Added an immutable scalar input for the origin and passed it through to the image column; the regression now asserts that the page inset is preserved.
- This prevents images from being shifted left when the content viewport begins after reader padding or a double-page column origin. It does not introduce a new renderer or alter the Badcat UI.
- Regression source UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server action.
- Next remains HTML Spanned/image/button column production and exact source mapping; title/title-image, complete highlight-spacing geometry and request-fenced live reader publication remain open.

## 1707 — Port standalone image placement into chapter measurement and page assembly (PHASE 3; SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `461921b71a5e51f2147762122acb718e1d6a1a21`。
- Added request-input-only standalone image geometry for the pinned FULL/SINGLE/LEFT/RIGHT/default branches. FULL uses visible width and pinned overflow behavior (including scroll-page overflow); SINGLE reserves a page and preserves vertical centering; ordinary images are bounded by the viewport and LEFT/RIGHT preserve horizontal alignment. URL-option width/click and the one-character UTF-16 image placeholder are retained.
- Connected non-inline image matches in the chapter-body producer to the standalone geometry result and measured page assembler. Image-owned page starts now reset page origin without erasing SINGLE centering; scroll FULL images may exceed the viewport without an unintended page split. Source/layout mapping still consumes the complete image tag as one layout placeholder.
- Standalone dimensions are read only from the immutable captured image-size map. No image download/cache write, database mutation, original APK/data access, or UI change was introduced.
- Added JVM geometry/assembler regressions and Android instrumentation coverage for standalone image placement, source offsets and click retention. Tests NOT EXECUTED; compilation unverified.
- This closes standalone image geometry for the current ordinary-text image path only. HTML Spanned/image/button columns, title/title-image orchestration, complete highlight-spacing geometry and request-fenced production reader publication remain open. No Gradle/build/CI/APK/workflow/server action.
- Next: implement HTML Spanned line/column measurement with exact image/button span offsets and source mapping, then title/title-image orchestration, highlight geometry and live request-fenced publication.

## 1706 — Preserve per-image inline style, width and click URL options (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c3753d107ea96932398418de3d8991bb9f63ef92`。
- Ported the pinned `AnalyzeUrl.paramPattern` + JSON option handling for per-image inline `style`, `width` and `click`. Lowercase `text` maps to `袮`, uppercase `TEXT` maps to `꧁`; both use the pinned review-character width. Width options scale only from a captured image size and the captured visible width; click actions are retained on `LegadoPageImageColumn`.
- The pinned global TEXT style continues to bypass per-image options and does not require image-size lookup. Non-inline styles remain fail-closed until their separate page-image geometry is implemented; a width option without a captured size is also fail-closed.
- Added instrumentation regressions for JSON option parsing, width scaling, click retention and non-inline stop behavior. Tests NOT EXECUTED; compilation unverified.
- This closes only inline per-image `text`/`TEXT` options. Standalone FULL/SINGLE/LEFT/RIGHT image geometry, HTML images/Spanned columns, title image, full highlight-spacing geometry and live reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: migrate standalone image page geometry with exact page-height/centering rules, then HTML spans and request-fenced reader publication.

## 1705 — Measure pinned global TEXT-style inline images as placeholder columns (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f636c2fdb6fd1a735907beca67a1cd1e5c67d0be`。
- Migrated the pinned global `imageStyle=TEXT` branch: each exact `AppPattern.imgPattern` image tag becomes one `袮` layout placeholder; the placeholder width uses upstream `measureText("袮") * 1.5556f`; the measured text column is replaced by a typed `LegadoPageImageColumn` without performing an image-size lookup; an optional already-captured size is retained when available. No download/cache lookup is performed.
- Extended the source/layout mapper so each image tag maps to its one-character placeholder. The global TEXT branch does not require image dimensions or trigger image loading; non-TEXT image styles still stop the chapter before the image block.
- Added instrumentation regressions for inline placeholder width/source mapping and missing-size fail-closed behavior. Tests NOT EXECUTED; compilation unverified.
- This closes only the pinned global TEXT inline-image branch. Per-image URL options/style/click handling, FULL/SINGLE/LEFT/RIGHT standalone image geometry, HTML images, HTML Spanned columns, title image and actual reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: port per-image URL options and non-inline image placement using captured dimensions, then HTML spans and request-fenced page publication.

## 1704 — Reset page-local Y after explicit [newpage] splits (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7d827b14bed02b6c93343cbd12385eb1be30258a`。
- Static review found that the new forced-break branch finished the previous page but retained its old pageTop, leaving the next page's first line at a non-zero page-local Y. The assembler now resets pageTop/pageBottom to the next measured line's actual top immediately after a forced split.
- Extended the producer-to-assembler regression to assert the first line on the new page starts at local Y=0. Tests NOT EXECUTED; compilation unverified.
- This is a correctness fix within the plain-text/[newpage] assembly path. HTML/image/title production and request-fenced live reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.

## 1703 — Connect chapter body output to page assembly and measured source offsets (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88ee2c1752719cddc1c10b2ab8bf6d684bcd31fb`。
- Added one assembler entry point that consumes the body producer result, combines caller-supplied measured title lines, passes the producer's [newpage] offsets into the measured page assembler, and derives the read-aloud page table from the resulting pages' actual chapter positions through the complete source/layout map.
- The page table is withheld when the body map is absent/inconsistent or the producer is incomplete; HTML/image stop paths cannot publish guessed page coordinates.
- Added JVM regressions for the plain-text + [newpage] producer → page assembly → source offset path and for refusing a complete table on unsupported HTML. Tests NOT EXECUTED; compilation unverified.
- This closes the pure producer-to-assembler-to-offset path for plain-text/page-break-only chapters. It is not yet invoked by SourceChapterActivity or published into ReadAloudReaderSession; HTML/image/title production, full request-fenced reader invocation and rendering parity remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: connect the assembled result to a request-fenced live reader update without substituting WebView scroll estimates for measured TextPage positions; then migrate HTML/image/title branches.

## 1702 — Require measured pagination to begin at chapter offset zero (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f7b33cadae90a7f498314a268489ba47634500a5`。
- Tightened the source-layout page-offset overload to reject a measured page list whose first `TextPage.chapterPosition` is not zero. The mapper no longer silently manufactures a zero source offset for a truncated/non-origin page sequence.
- Added a regression for non-zero first measured page positions. Tests NOT EXECUTED; compilation unverified.
- This is a validation correction to the page-offset contract; production page assembly and reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.

## 1701 — Map measured page starts back through the chapter source/layout map (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2fe02d8d83e81e15c58cf67793999232d4781918`。
- Added a preferred page-offset mapping overload that consumes the exact body-local source/layout map. It keeps page starts sourced from measured `TextPage.chapterPosition`, removes only the title layout prefix, and translates the remaining measured position back to native `BookContent.toString()` UTF-16 coordinates.
- Rejects chapter-length mismatches, invalid measured positions and non-monotonic mapped page starts; no character-count or image-offset guessing is used.
- Added JVM regressions for [newpage] removal, synthetic newline mapping, source-length mismatch and unmapped page positions. Tests NOT EXECUTED; compilation unverified.
- This supplies the exact source-coordinate conversion contract but does not yet publish the resulting table from a production page producer into the live reader/read-aloud snapshot. HTML/image chapters still fail closed until their source maps exist. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: connect the request-fenced page producer to the measured page assembler and publish only the resulting measured/mapped table through the existing reader-host snapshot contract.

## 1700 — Connect complete plain-text source mapping to the chapter body producer (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c7603c9f121f35cc8db2d239a9fe6952d7d1c517`。
- Added a chapter-plan mapper that builds a complete body-local source/layout map for the currently supported exact branches: ordinary text keeps its source span and receives the upstream synthetic newline; [newpage] markup and its inter-block separator are removed without advancing layout coordinates.
- The body producer now returns that map and asserts its layout length matches the actual measured cursor. HTML and image blocks remain explicit stop points and return no complete map rather than fabricating parsed/image offsets.
- Extended instrumentation regressions to verify map lengths, source positions across a removed [newpage] block and fail-closed behavior for HTML/image chapters. Tests NOT EXECUTED; compilation unverified.
- This connects mapping to the producer only for ordinary text/page-break-only chapters. HTML Spanned/entity mapping, image replacement/columns, title offsets, assembler invocation and production reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: pass complete producer output into the page assembler with the same request fence, then publish only mapped measured page starts to the reader/read-aloud session.

## 1699 — Align chapter source coordinates with native BookContent text (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f54f8f094a2c1d3cb9d5a7d645499b2f264f5ebd`。
- Corrected the chapter plan's original-source coordinate length to match pinned `BookContent.toString()` / `textList.joinToString("\\n")`: separators exist only between body blocks, not after the final block. Block starts remain unchanged; the final block now ends exactly at the native source length.
- Added a regression for the native joined-text length and a map regression proving that TextChapterLayout's final synthetic layout newline maps to the end boundary of the source rather than inventing an original source character.
- This fixes a one-UTF-16-unit-per-chapter trailing-coordinate drift in the planner/map contract. The full producer still must construct and consume the map for actual transformations. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: build the source/layout map from every pinned body transformation and pass its mapped positions through measured columns, HTML/image handling and actual page assembly.

## 1698 — Make measured page assembly consume explicit [newpage] boundaries (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cbf7ede7e6075a15c541c58e429830440cf3a011`。
- Extended the measured-line assembler to consume ordered absolute UTF-16 page-break offsets. A break now finishes the current non-empty page before the first measured line at/after that boundary, even when the page-height limit would otherwise fit both lines; leading/trailing breaks do not create empty pages.
- Rejects out-of-range, unordered and mid-line break offsets rather than silently splitting text or manufacturing positions. Existing measured line geometry, columns, review attachment and actual first-line chapter positions remain authoritative.
- Added JVM regression sources for explicit page splitting, empty-page suppression and invalid break offsets. Tests NOT EXECUTED; compilation unverified.
- This closes only the assembler's page-break consumer contract. The chapter-body producer's emitted offsets are not yet connected to this assembler; source/layout mapping consumption, HTML/image/title orchestration and production reader/page-offset publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: wire the chapter producer's page-break offsets and source/layout map into one request-fenced chapter layout producer, then add real HTML/image column paths.

## 1697 — Add explicit UTF-16 source-to-layout mapping primitives (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4b0249acb65dc8ed61de9de7e0e24f7a52a6ae0b`。
- Added a bidirectional immutable UTF-16 map with distinct source-backed, replacement, removed and synthetic spans. It models image-tag placeholders, removed `[newpage]` markup and synthetic paragraph newlines without guessing offsets; removed spans map to the following visible layout boundary, and synthetic spans retain an explicit source anchor.
- Extended the chapter content plan to retain the exact original source range of extracted `<usehtml>` bodies, including leading whitespace and supplementary characters. This fixes the prior ambiguity where extracted HTML text length differed from its original source range.
- Added focused JVM regression sources for supplementary-plane UTF-16 text, image replacement, removed page-break markup, synthetic newlines, invalid/incomplete maps and HTML body source ranges.
- This is a mapping contract and planner correction only: it is not yet consumed by the production chapter producer; HTML entity decoding/Spanned offsets, image sizing/columns, title orchestration, page-break-aware assembly and reader publication remain open. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: make the chapter producer emit this map from its exact upstream transformations, then use the mapped measured positions to build HTML/image columns and page-break-aware pages.

## 1696 — Connect plain chapter blocks to paragraph measurement (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44d43194bea4c09c904468be96d12c9d55a9ae1f`。
- Added a chapter-body producer that consumes record 1695's immutable dispatch plan and invokes the existing pinned paragraph measurement producer for ordinary text blocks. It carries the running chapter-layout UTF-16 position and paragraph number, emits explicit page-break offsets, and follows upstream's no-extra-newline behavior for `[newpage]`.
- HTML and inline-image blocks stop the producer explicitly; they are not flattened into plain text and no guessed layout offsets are emitted. Image-size resolution, image replacement/columns, HTML spans, highlight spacing and page-break-aware assembly remain separate open work.
- Added Android instrumentation regression sources for ordinary text measurement, page-break position accounting, HTML stop behavior and inline-image stop behavior. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: implement HTML span measurement and image/source replacement with immutable inputs, then add page-break-aware page assembly and chapter-level title/body orchestration. Third-stage remains incomplete.

## 1695 — Add immutable chapter body segmentation plan (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f8e6e51f9ab1b427bd5db0d114c12a159a9bea34`。
- Added a side-effect-free chapter body planner mirroring pinned `TextChapterLayout` dispatch for opt-in `[newpage]`, `<usehtml>` and ordinary text blocks. It preserves raw source UTF-16 offsets and extracts the pinned quoted-`src` image-tag form with exact tag ranges.
- Special directives remain ordinary text when special-style adaptation is disabled. Image references are metadata only: no size lookup, cache write, download, BookChapter mutation or reader-global access. Each block separately retains raw source length so HTML extraction cannot corrupt source-range validation.
- Added unit regression sources for dispatch, HTML extraction, paragraph offsets, exact image ranges, disabled special-style handling and malformed image tags.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: feed the plan into paragraph measurement; immutable image width/size policy; HTML span measurement and HTML/image columns; source-to-layout mapping, highlight spacing, variable per-line metrics, production reader invocation and page-offset publication. Third-stage remains incomplete.
- Next: consume this plan in the chapter producer and connect plain-text blocks to the existing paragraph measurement pipeline; keep HTML/image handling unresolved until their pinned metrics and image-size inputs are available.

## 1694 — Retain the full request fence in review-column inputs (PHASE 3; SOURCE REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1f886061399209184cb01a4c992f45015618c254`。
- Review-column layout inputs now retain the complete `LegadoPageLayoutFence` (session, request generation, source, book, chapter identity/index and chapter text length), rather than reducing it to chapter-only scalar fields. The normal constructor path derives the snapshot from the same `LegadoPageLayoutInput`; assembler still rejects chapter mismatch before attaching columns.
- Removed an unnecessary style/provider precondition that could reject a valid immutable snapshot constructed by tests or callers when review display is disabled; the producer itself remains responsible for returning no columns when disabled/unavailable.
- Regression source now builds the complete fence and explicitly asserts malformed double-page side flags are rejected.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining pagination gaps unchanged: chapter text orchestration, HTML/image/source substitutions, highlight spacing, variable per-line metrics, actual reader invocation and page-offset publication. Third-stage remains incomplete.

## 1693 — Attach chapter review columns during measured page assembly (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cbbddb68dfbe5b8c9ca0a62c7a67cd0f6fe07b1e`。
- Connected the existing immutable ChapterProvider review count/key snapshot to the measured-line -> page assembly seam. The assembler now attaches concrete ReviewColumn instances before TextLine ownership is finalized; title and paragraph IDs use the captured count/key mapping, and double-page placement requires explicit per-line left/right flags.
- Review columns retain the chapter review key alongside count, bounds, image/text touch semantics and captured line geometry. Disabled or unavailable review providers add no columns. Chapter identity and text length are checked against the assembler context to prevent cross-chapter reuse.
- Added unit regression sources for title/body review keys, assembly ownership, disabled/unavailable providers and double-page side placement.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: highlight-spacing lookup/geometry, HTML/image/source substitution into measured columns, title/body/paragraph chapter orchestration, variable per-line metrics, actual reader invocation and page-offset publication. Third-stage remains incomplete.
- Next: connect source/image placeholder substitution and chapter paragraph segmentation to the same measured-line pipeline without invoking upstream cache writes or mutable reader globals.

## 1692 — Derive paragraph line roles from measured output (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8a5a4465182dafe57d6f57b7f764a0a5045bde84`。
- Removed the caller-wide `isParagraphFinalLine` switch. A single complete-paragraph measurement now identifies its actual final measured line: with full justification enabled, the first and middle lines use the pinned justified-first/justified algorithms and only the final line remains natural. This removes the previous ambiguity where one boolean incorrectly classified every line in the paragraph.
- Clamp first-line indentation to the number of measured code points on that line before calling the pinned column helper, preventing a short first line from indexing beyond its measured words. Natural text columns, UTF-16 source ranges and draw offsets remain unchanged.
- Updated the instrumentation regression to assert first-line justification, middle-line justification and final-line natural fallback in one paragraph production call.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: highlight spacing lookup and renderer application, HTML/image/review columns and metadata, variable per-line font metrics, title/body/chapter orchestration, actual page assembly invocation and reader page-offset publication. Third-stage pagination remains incomplete.
- Next: migrate the pinned chapter-level paragraph segmentation and HTML/source/image substitution path, then connect the complete measured line stream to page assembly.

## 1691 — Port pinned full-justification line-column branches (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `20fa159ff133047e1a7a3b75f9b91eb88d37fa41`。
- Paragraph producer now routes configured non-final lines through pinned `LineColumnLayout.justifiedFirst` (indented first line) or `LineColumnLayout.justified` (middle line); final paragraph lines remain natural. It preserves computed indent width, justification start/gap, word-spacing-vs-letter-spacing choice, and hanging state in measured line snapshots. Natural layout also accepts the pinned hanging-width/padding inputs.
- Added instrumentation regression source for first-line full justification and final-line natural fallback.
- Remaining: exact upstream paragraph line-role orchestration (caller must identify final lines correctly), highlight spacing lookup, renderer application of spacing metadata, source/image/review columns, variable per-line font metrics, HTML spans and chapter/page production wiring. This does not complete full TextChapterLayout.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: migrate chapter paragraph segmentation and source substitution/HTML/image column production, then bind line roles and page assembly in a real chapter producer.

## 1690 — Emit pinned natural text columns from measured paragraph lines (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `17986e11b02a3bb2469506b43eed62c81508f423`。
- Paragraph producer now maps measured code-point widths and punctuation draw offsets into concrete chapter-scoped `LegadoPageTextColumn` values using the pinned `LineColumnLayout.natural` coordinate algorithm. Each column retains exact UTF-16 chapter start/end and per-glyph draw offset; first body line indentation is represented as measured column geometry. Assembler now receives real columns rather than empty column lists from this producer.
- Added Android instrumentation regression sources for supplementary-character UTF-16 ranges, punctuation draw offsets, ordered natural column geometry and first-line indentation.
- Still incomplete: upstream first-line/middle-line full justification, hanging punctuation, highlight spacing, HTML spans, image/review placeholder substitution and click metadata, title/body orchestration, upstream variable line-height metrics, full chapter pagination orchestration and reader publication. No claim of complete TextChapterLayout parity.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: port pinned TextChapterLayout first/middle/final line selection and justification inputs/columns, then HTML/image source substitution and chapter-level orchestration.

## 1689 — Add a pinned paragraph-to-measured-line producer (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b022f59cb46d3c7109dc62aa2fd8d52a7e901db7`。
- Added a paragraph-scoped producer that invokes the existing pinned `ParagraphTextMetrics` adapter with either `StaticLayout` or `ZhLayout`, preserving absolute UTF-16 chapter offsets, punctuation line-end compression, title compression opt-out, measured paint baseline and explicit vertical line spacing.
- Added Android instrumentation regression sources for wrapped Latin/supplementary text, Chinese ZhLayout, contiguous source offsets, title handling and invalid paint/line-height geometry.
- This is a real paragraph line-measurement producer, but it is NOT yet the complete TextChapterLayout producer: title/body orchestration, image/HTML parsing, inline image spans, concrete per-glyph TextColumn/ImageColumn construction, justification/highlight spacing, page-boundary decisions and production reader invocation remain open. The output lines currently carry no drawing columns.
- Tests NOT EXECUTED; compilation unverified. No UI, original APK/data, workflow, CI, Gradle/build/APK/server action.
- Next: migrate TextChapterLayout's paragraph orchestration and column-placement helpers, then connect measured columns and page assembly without approximating unsupported branches.

## 1688 — Assemble measured TextLine snapshots into immutable TextPage groups (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `17a314ff3872081cd0cc83cf0d47e740127cf918`。
- Added a pure measured-line page assembler. It groups already-measured lines by the captured page-height boundary, translates line Y geometry into page-local coordinates, retains each line's measured columns and UTF-16 chapter offset, and creates immutable TextPage/TextChapter snapshots.
- Added regression sources for vertical-boundary page splitting, page-local geometry translation, measured column ownership, incomplete-page state and empty input.
- Scope is intentionally limited to the measured-line -> page transition. It does NOT yet port upstream TextChapterLayout text shaping/StaticLayout, title/body construction, HTML/image parsing, punctuation/justification, or production invocation. No page offsets are published to the reader yet.
- Tests NOT EXECUTED; compilation unverified. No UI, original APK/data, workflow, CI, Gradle/build/APK/server action.
- Next: port the pinned TextChapterLayout measurement and column-production path against captured paints and immutable inputs; then call this assembler from that producer and publish measured page offsets.

## 1686 — Port chapter/page state and concrete measured column contracts (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0d906c7935b25abe01b68ae6e207f635c278b1dc`。
- Added immutable chapter/page/paragraph entities whose page read lengths come from the first measured line's actual UTF-16 `chapterPosition`, not summed text lengths. Added bounded page lookup, previous/next page positions, content/unread extraction and paragraph reconstruction.
- Added distinct measured text, HTML, image and button column contracts. Text ranges are UTF-16; image placeholders consume one layout position; hit-testing preserves the pinned BaseColumn x-range behavior and allows the density-converted image touch extension to be supplied explicitly.
- Added regression sources for measured page offsets, paragraph reconstruction, UTF-16 surrogate-pair ranges and concrete column hit contracts. Static review completed; tests NOT EXECUTED and compilation unverified.
- This closes the page/chapter state and concrete-column model slice only. It does NOT claim a real TextChapterLayout producer, generated TextPage offsets, full pinned TextLine drawing, or end-to-end pagination. WebView UI, original APK/data, workflows and CI unchanged; no Gradle/test/build/CI/APK/server action.
- Next: migrate the pinned TextChapterLayout producer against the immutable layout input, create measured lines/pages using the already-ported measurement helpers, and publish page offsets only from those measured pages.

## 1684 — Migrate ReviewColumn Canvas renderer with immutable inputs (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fd64d648c1a7eaad81fd2c303f563bf87088f44c`。
- Added a concrete chapter-scoped ReviewColumn renderer using the immutable review metrics and measured column bounds. It ports upstream SVG bitmap destination sizing/placement, image-vs-text effective height, vector/path fallback and count text rendering, plus image-specific two-axis hit testing.
- SVG bitmap generation remains an explicit caller-supplied input from the captured style template; the renderer does not read ChapterProvider/ReadBook, global config, image caches, network, or database. Fallback drawing restores the caller's Paint style.
- Added regression coverage for immutable column count/text and text/image touch behavior. Static review corrected the image hit-test sample to the pinned baseline-relative touch band; tests remain NOT EXECUTED and compilation unverified. The renderer is not yet attached to upstream TextLine/TextPage construction; full page production remains open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate TextLine's measured geometry/column ownership and connect this renderer without restoring global reader cursor dependencies.

## 1683 — Port chapter-bound ReviewColumn geometry and hit testing (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `501771349db792720fc0709c4e6057d18cd13f71`。
- Extended the immutable review metrics with a chapter-bound column-bounds result, matching pinned ReviewColumn horizontal hit expansion (including image-line behavior), image vertical hit region, and SVG bitmap draw rectangle placement/centering. Column creation now uses the captured paragraph count, actual measured text end, page side, viewport and review width; absent/zero-count reviews produce no column.
- Added regression cases for double-page bounds, strict horizontal touch edges, image touch bounds, centered/non-centered bitmap placement, invalid bitmap dimensions and no-review omission. A missing pair of JUnit assertion imports was caught by static review and corrected; tests remain NOT EXECUTED and compilation unverified.
- This is the real ReviewColumn geometry/hit-test port only; Canvas drawing and the TextLine/TextPage/TextChapterLayout producer are not yet integrated. No global ChapterProvider, ReadBook cursor, image cache, database or UI access was introduced.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate the pinned TextLine and column interfaces as a compile-closed group, then wire these bounds into measured line construction.

## 1682 — Snapshot bounded review SVG template with immutable layout style (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `efc2d755e2612ad2c4333106ee2e4ee6eea26570`。
- Extended `LegadoPageStyleSnapshot` to retain the normalized review SVG template as immutable renderer input, alongside its captured aspect ratio. The snapshot enforces the pinned SvgUtils 512 KiB parser bound; blank/oversized templates fail closed to null. Resolver captures the normalized template and parses its `{{count}}` → `88` aspect ratio off-thread.
- Added regression source for whitespace normalization and the 512 KiB boundary; a malformed assertion found during post-commit static review was corrected before validation. Tests NOT EXECUTED; compilation unverified. No real ReviewColumn renderer consumes this template yet, and no production caller supplies the template.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate the real ReviewColumn/TextLine dependency closure to consume this immutable SVG template and review snapshot; do not introduce a parallel fake column model.

## 1681 — Capture pinned review SVG aspect ratio in immutable page inputs (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `43f6de6003b91be8ab7ed06610d41164083bfddd`。
- Extended `LegadoPageLayoutInputResolver.resolve` with an optional explicit review SVG template snapshot. When supplied, it parses the exact pinned template after replacing `{{count}}` with `88`, matching `ChapterProvider.getReviewIconAspectRatio`, and stores only the finite positive ratio in the immutable style snapshot. SVG parsing runs off the caller thread; pagination does not read mutable `ReadBookConfig`.
- Added focused regression source for placeholder substitution, whitespace normalization, invalid/NaN/zero ratios and parser failure; the test explicitly imports the internal capture helper. Tests NOT EXECUTED; compilation unverified. Existing callers must pass the captured `ReadBookConfig.reviewIconSvg` value when wiring the real producer; no caller or TextPage producer is claimed complete here.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: pass the captured SVG template at the future real layout-input call site, then migrate and wire the concrete TextLine/ReviewColumn/TextPage production closure.

## 1680 — Match ReviewColumn effective image-line draw geometry (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4bf837fa1fc9202d21a3747f39097750e0a24252`。
- Corrected the review SVG sizing adapter to accept the actual ReviewColumn bounds and effective draw height, rather than recomputing a nominal width from the default review geometry. This preserves custom/highlight-gap column widths. Added the pinned image-line height clamp used by `ReviewColumn.draw` and the separate 90%-height image touch target used by `ReviewColumn.isTouch`.
- Regression sources cover actual column-bound dimensions, zero/invalid geometry, image-line draw-height clamping and image touch height. Tests NOT EXECUTED; compilation unverified. This is still a renderer-input contract slice; the actual ReviewColumn/TextLine/TextPage execution closure and page producer remain open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate real TextLine/ReviewColumn with the captured per-layout review provider, preserving draw/touch behavior without global ChapterProvider access; then close TextPage/page production.

## 1679 — Correct ReviewColumn bitmap request height to pinned 90% rule (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4ae98e9d2c7f3f8cd06a2e55af452900058a74bb`。
- Rechecked the actual pinned `ReviewColumn.drawToCanvas`: the SVG bitmap request uses the full column width but only `height * 0.9f` for its requested height. Corrected `LegadoPageReviewLayoutMetrics.iconSize` to round that 90% height (minimum one pixel), instead of incorrectly requesting the full configured height. Updated title/body regression expectations accordingly.
- Tests NOT EXECUTED; compilation unverified. This fixes a concrete upstream parity mismatch in the immutable review-render input contract; the concrete ReviewColumn/TextLine/TextPage execution closure and page producer remain open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate the actual review column and text/page entities to consume immutable layout metrics without global ChapterProvider reads in measurement; keep drawing bitmap generation as a renderer-side operation.

## 1678 — Match pinned ReviewColumn SVG count and bitmap sizing contract (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1ef05397b1bbf3ae9fa5811c0b0f967da911ff60`。
- Extended the immutable per-layout review geometry adapter with the exact pinned `ChapterProvider.getReviewCountText` 999 display cap and `ReviewColumn` rounded positive SVG bitmap request dimensions. Non-positive counts produce no icon request; geometry continues to use captured chapter review values, paint sizes, viewport and SVG aspect ratio only.
- Added regression coverage for count formatting, title/body bitmap dimensions and no-icon cases. Tests NOT EXECUTED; compilation unverified. This closes the SVG sizing contract needed by the upcoming concrete ReviewColumn port, not the actual column/layout producer or page offsets.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate the real TextLine/TextPage and concrete ReviewColumn path to consume the immutable per-layout metrics, preserving drawing behavior while excluding global ChapterProvider and cache/config reads from layout measurement.

## 1677 — Replace global review geometry reads with immutable per-layout metrics (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d3cd959571cc356869a0d57c626c4f25efaa73b0`。
- Extended the immutable style snapshot with the optional SVG review-icon aspect ratio captured for the layout. Added `LegadoPageReviewLayoutMetrics` to resolve chapter-bound review counts/keys and reproduce pinned `ChapterProvider` review height scaling (50–200 clamp), SVG aspect fallback/cap, visible-width cap, trailing inset and single/double-page start geometry using only the captured review snapshot, paint metrics and viewport.
- This is the immutable review-geometry provider slice for the upcoming real TextChapterLayout/ReviewColumn port; it does not install or read global ChapterProvider callbacks and does not fabricate TextPage positions. Regression sources cover count/key mapping, scale clamping, SVG ratio fallback, width cap and page-edge geometry. Tests NOT EXECUTED; compilation unverified.
- Default WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action. Phase 3 remains open.
- Next: use this per-layout provider while porting the real pinned TextLine/TextPage/ReviewColumn closure; keep rendering-only bitmap/cache calls outside measurement and wire only generated TextPage.chapterPosition into the page-offset table.

## 1676 — Assemble request-fenced immutable pagination inputs from real chapter resources (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5747ef515b17bfd9b026103872bd6a4c14480615`。
- Added `LegadoPageLayoutInputResolver`, which validates the source/book/chapter/index fence against resolved pinned models, captures review summaries only when review layout is enabled, and rechecks request currency before and after suspending resource reads.
- The resolver snapshots only already-available image dimensions through `LegadoCachedImageDimensions.readExisting`; it does not call ImageProvider, download/cache images, or invent dimensions. Missing/unreadable resources remain unresolved. Duplicate/blank image source references are excluded.
- Added focused regression coverage for nullable/invalid/valid image-size conversion. Test NOT EXECUTED; compilation unverified.
- Corrected the runtime index to include record 1675, which was present in quick-start/checklist/CI summary but missing from the index. This adds immutable-input assembly; it still does not generate TextPage instances or measured offsets. WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action.
- Next: port and wire the pinned page entities/column/layout closure; derive offsets only from generated TextPage.chapterPosition.

## 1675 — Resolve immutable chapter-bound review snapshots for pagination (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f0edda8ff88621d0394385b90753f1962e62404d`。
- Added `LegadoPageReviewSnapshotResolver`: it resolves the pinned `JsSourceReview.getReviewSummaryAwait(source, book, chapter)` against the exact `LegadoPageLayoutModels`, validates source/book/chapter/index identity against the layout fence, and rechecks the caller's request-generation predicate after the suspending JS call. A stale result is discarded; a missing upstream provider remains distinct from an available provider with an empty summary.
- Added immutable snapshot lookup helpers matching the pinned `ChapterProvider.getReviewCount` paragraph/title ID mapping and key lookup, without installing or reading mutable global ChapterProvider callbacks or `ReadBook.durChapterIndex`.
- Added focused regression sources for title ID `-1`, paragraph ID offset, missing/zero counts, key mapping and unavailable-provider behavior. Tests NOT EXECUTED; compilation unverified.
- This is the review-input capture slice consumed by the upcoming isolated layout port; it does not yet create TextChapterLayout/TextPage or measured offsets. Existing WebView UI, original APK/data, workflows and CI remain unchanged. No Gradle/build/CI/APK/server action.
- Next: migrate the real pinned TextChapter/TextPage/TextLine/column closure and make the layout consume this snapshot plus read-only image dimensions. Do not route through global ChapterProvider or synthesize page offsets.

## 1674 — Add immutable request-scoped pagination input contract (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `61009bb8fec77048375376f9b8662b1ea4daa8f0`。
- Added `LegadoPageLayoutInput.kt`: a request-scoped envelope retaining the exact resolved pinned Book/BookChapter/BookSource/BookContent models while snapshotting the session/request/chapter identity fence, viewport insets, scalar paint metrics, layout style flags, chapter-bound review count/key maps, and already-available image dimensions.
- The contract rejects incomplete/mismatched model identity, invalid viewport geometry, non-finite paint/style metrics, invalid review IDs/counts, and invalid image dimensions. Review maps are defensive unmodifiable copies; unknown review counts remain distinct from zero. No global ReadBook/ChapterProvider lookup, image fetch/cache write, Room write, or fabricated geometry is introduced.
- Added focused contract regression sources for exact generation/chapter fencing, viewport geometry, finite metrics, review snapshot defensive copying and unknown-vs-zero behavior. Tests NOT EXECUTED; compilation unverified.
- This is the first immutable-input boundary required by 1673, not a page producer: no upstream TextChapterLayout/entities/columns have been migrated, no TextPage.chapterPosition offsets are generated, and Phase 3 remains open. Default WebView UI, original APK/data, workflows and CI state are unchanged. No Gradle/build/CI/APK/server action.
- Next: thread this input through the real pinned TextChapterLayout and its actual TextLine/TextPage/column closure; replace global ChapterProvider reads with chapter-bound snapshot access and use the bounded read-only image-size resolver at every measurement site. Do not introduce no-op renderers or DTO columns.

## 1673 — Close the pinned pagination producer dependency map before porting entities (PHASE 3; SOURCE AUDIT ONLY)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `525d6c5c984a28ee57068c03c1c3e39c5734b445`。
- Re-counted the pinned `ui/book/read/page` tree: 43 Kotlin source files; current target contains 7. The missing production closure is not a single layout class: it includes `TextChapterLayout`, `TextChapter`, `TextPage`, `TextLine`, `TextParagraph`, and all seven concrete column classes (`BaseColumn`, `TextBaseColumn`, `TextColumn`, `TextHtmlColumn`, `ImageColumn`, `ReviewColumn`, `ButtonColumn`). The existing paragraph measurement helpers are only leaf-level measurement pieces.
- The pinned `TextChapterLayout` constructor snapshots global `ChapterProvider` geometry/paints and `ReadBookConfig`/ `AppConfig` flags. Its active algorithm also reads `ReadBook.bookSource`, `JsSourceReview`, review counts/width/refresh callbacks, and writes via `ImageProvider.cacheImage`, `appDb.bookChapterDao.upWordCount`, and `BookHelp.saveImages`. Image dimensions are queried at title-image, inline-image and body-image paths. Therefore copying the layout file as-is would retain global reader cursor coupling and write side effects; replacing those with null/no-op stubs would not preserve upstream behavior.
- Call-graph boundary: `TextChapterLayout` uses actual `TextLine`/ `TextPage` geometry and column creation/reflow. Drawing entry points (`ContentTextView`, `HighlightDraw`, CanvasRecorder) are not direct layout inputs, but line/page render-height metadata and column geometry remain part of the page result. They may be separated only through a real renderer contract while preserving measured behavior; no fake columns or reduced page DTOs.
- Migration gate: first define the immutable per-layout input from resolved Book/BookChapter/BookSource/BookContent, viewport and paint metrics, style flags, chapter/request fence, and immutable chapter-bound review count/key maps. Then port the actual entities and concrete columns as a compile-closed group, inject the bounded read-only image-dimension resolver at every measurement site, remove layout-time image cache/database writes from the measurement path, and wire the real producer into chapter loading. The resulting page starts must come only from generated `TextPage.chapterPosition`.
- No source/test changed in this audit; no tests/Gradle/build/CI/APK/workflow/server action. This record narrows the next implementation slice; it does not close the page producer or Phase 3. Default WebView reader UI and original APK/data remain untouched.

## 1672 — Preserve measured page offsets when reader host refreshes the same chapter snapshot (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bd54db9abad79536f90032fa510dd7ef33e60eb9`。
- The reader host currently reconstructs its snapshot from Activity fields and leaves `pageOffsetTable` null. The process-scoped session can hold a measured table independently; blindly replacing its snapshot with the host copy would discard those offsets. Session refresh now retains an existing table only when session/source/book/chapter URL/index and exact chapter text all still match and the table length matches the UTF-16 text length. A changed chapter or changed text drops the table.
- Registry attach/current-state/detach now publish the session's merged immutable snapshot after applying a host refresh, so the host's null table cannot temporarily hide or overwrite a same-chapter measured table. Added a regression source for preservation and chapter-change invalidation.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. This is lifecycle protection for the future real page producer, not a page producer: no TextChapterLayout has been migrated or connected, no offsets are yet generated, and Phase 3 remains open. Reader UI and original APK/data remain untouched.
- Next: continue the pinned TextChapterLayout dependency closure and integrate the actual producer into the chapter-load generation fence; derive page starts exclusively from generated TextPage.chapterPosition. Keep review count/key maps chapter-bound and immutable, inject bounded read-only image dimensions, and do not revive unused review-summary DTOs or fake columns.

## 1671 — Refresh retained Rhino source-bridge callbacks on every invocation (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `69e23bdaaa182af3dc17b800a075c36917e17584`。
- Confirmed `sourceExtensions.computeIfAbsent(source.id)` intentionally retains the source bridge so the concrete pinned BookSource identity and source session survive repeated evaluations. However, the bridge's header, login-default, login-runner, evalJS, Login UI v2/action, refresh and batch-context callbacks were closures created inside the first `evaluateInternal` call. Later calls refreshed the source model and navigation context but left those invocation-local callbacks attached, so a repeated source ID could reuse stale scope/host capabilities.
- Added one immutable, volatile evaluation-callback bundle and replace it on every source invocation while retaining the same source bridge and unchanged raw-JSON BookSource identity. The retained BaseSource view now uses a stable batch-context provider that resolves through the latest callback bundle. Added a regression source that reuses one source ID across calls while changing host capabilities and the dynamic header rule; it asserts the second invocation uses its own host and header callback.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default reader UI and original APK/data remain untouched. This closes callback freshness only; Phase 3 remains open.
- Next: continue the real pinned pagination producer. Keep ChapterProvider review count/key inputs bound to the exact book/source/chapter and request version; thread a complete immutable layout context through the pinned TextChapterLayout/entity/column closure; inject bounded read-only image dimensions; derive offsets only from generated TextPage.chapterPosition. Do not revive the removed unconsumed review-summary shortcut or use empty/DTO columns. Preserve the default WebView UI.

## 1670 — Verify pinned mainJs lifecycle across pure-JS and BaseSource entry points (PHASE 3; REGRESSION SOURCES ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 6df134ea1d37bbf105f732d0ac0a085aa7214bc2。
- Compared pinned JsSourceEngine, BaseSource.evalJS, AnalyzeUrl and login paths against current main. Pure-JS function calls create a fresh scope and execute mainJs once; ordinary BaseSource helper/header and AnalyzeUrl scopes do not auto-run mainJs; Login UI v2 composes the raw mainJs prefix with its render/action call; legacy dynamic login defaults evaluate getLoginJs() and the inline UI script in one scope.
- Added focused regression sources for direct pinned JsSourceEngine fresh-scope behavior, BaseSource evalJS/header isolation, legacy dynamic login defaults using pure-JS mainJs, and Login UI v2 action single execution. Existing coverage already exercises root invocation count, AnalyzeUrl isolation, Login UI v2 render, source-global cleanup, jsLib refresh and remote-library cache invalidation.
- No confirmed production execution-order defect was found, so production runtime code was not changed. The startsWith(mainJs) guard is retained because the Login UI v2 service composes the exact raw mainJs string at the start of its script; changing the execution order would risk duplicate top-level lexical declarations.
- Regression sources NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Existing reader UI and original APK/data remain untouched.
- Next: continue the remaining Phase-3 source snapshot, scope invalidation and concurrency/cancellation boundaries, then resume the real pinned pagination producer. Phase 3 is not complete and no validation gate is claimed.

## 1669 — Key CryptoJS shared scope by the retained upstream BookSource identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `950c0df2833f185db687ab687dcd9eea8809540f`。
- The source runtime previously selected its no-jsLib CryptoJS scope before resolving the retained upstream `BookSource`, using the app transport DTO as the identity owner. Pinned `SharedJsScope.getCryptoScope` keys by object identity plus thread, and upstream `BaseSource.evalJS`/`JsSourceEngine` pass the retained upstream source object.
- Scope selection now occurs after `RhinoSourceLoginExtensions` resolves the retained concrete `BookSource`; the shared-scope selector uses that model as the CryptoScope owner, falling back to the transport model only when no pinned model can be materialized. Each invocation still receives a fresh child scope; jsLib and per-source global-state chaining are unchanged.
- Added a focused manager/selector regression source proving two distinct transport snapshots for one retained source reuse the same identity-keyed CryptoJS scope. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. Reader UI and original APK/data untouched.
- Next: verify mainJs runs once per pure-JS invocation and remains absent from AnalyzeUrl/BaseSource helper scopes, including nested login UI calls, then close remaining source scope invalidation boundaries.

## 1668 — Invalidate source globals across runtime instances (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7971a3a8cbd812f6404b93a856c0abfc1d40de05`。
- Removed the per-`RhinoSourceScriptRuntime` source-identity registry from shared-global cleanup. `clearSourceState(sourceId)` now derives the pinned `BookSource` class identity and MD5 source-key hash directly, then calls `ScriptBindings.removeSharedGlobalStatesBySource`. This matches the process-global `SharedJsScope`/shared-generation ownership and does not depend on which runtime instance originally evaluated the source.
- Added a regression source where runtime A creates and reads a source global, runtime B clears that source, and runtime A must then observe `undefined`. Existing process-wide per-source mutex fencing remains unchanged.
- This closes cross-runtime cleanup visibility only; it does not claim the full jsLib/mainJs lifecycle or source-isolation workstream complete. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. UI and original APK/data untouched.
- Next: audit mainJs execution and nested scope reuse against the pinned `JsSourceEngine`/BaseSource paths, preserving one source identity and the pinned execution order.

## 1667 — Bind upstream CookieStore and CacheManager globals in Rhino scopes (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `620d579e07a83ead9c6af7f42dff0d5fa5f8260c`。
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `cache` to the process-global pinned `CacheManager` object after installing the app-owned `RhinoSourceCacheExtensions` backend. The global object identity and overload surface now match BaseSource.evalJS/JsSourceEngine; the backend remains serialized by the existing CacheManager execution lock and backed by the shared app-global stores.
- When the app factory has installed the stable `SharedPreferencesSourceCookieJar` backend, Rhino scopes bind `cookie` to the pinned process-global `CookieStore` object. Direct runtime/test construction without an installed global backend retains the explicit `RhinoSourceCookieExtensions` fallback. The new `isInstalled/currentBackend` accessors are internal lifecycle probes; they do not expand the JS API.
- This restores the full CookieStore helper surface and cross-source registrable-domain cookie semantics without creating a second cookie owner. The cookie jar remains installed by the single factory-owned backend; CacheManager continues to use the app-global key/value and file stores.
- Added a regression source proving the installed CookieStore and CacheManager globals are the objects exposed to JS. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data and reader UI untouched.
- Next: close `jsLib/mainJs/shared scope` lifecycle and source isolation without changing the established source execution order.

## 1666 — Bind java to pinned BaseSource/JsSourceEngine with shared source identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1bdecf335db504435d6f3f13d8356963147998de`。
- Ordinary BookSource rules now bind `java`, `source`, and `sourceApi` to the same retained, context-bound upstream BaseSource view. Pure-JS sources bind `java` to the pinned `JsSourceEngine` and bind `source`/`sourceApi` to that same BaseSource view; `JsSourceEngine.getSource()` returns the view.
- `JsSourceEngine` now accepts an optional BaseSource binding and typed batch-context provider. Its function scope uses the shared source binding, propagates its navigation context, and returns its active per-call batch context before falling back to the host provider. Existing two-argument constructors retain their previous defaults.
- The custom `RhinoSafeSourceJavaExtensions` remains an internal host/fallback bridge only when no retained raw-JSON source model is available; it is no longer the normal JS `java` object. The current cookie/cache global variables remain separate host bridges and are the next lifecycle gap.
- Typed `BatchContentContext`, navigation suppression, NativeBaseSource property restrictions, and source snapshot invalidation are preserved. No production batch owner or Phase 5 cache/save semantics are claimed. UI, search/detail/catalog/content order, and the default WebView reader are unchanged.
- Added regression sources for pure-JS engine binding and typed batch-context propagation. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1665 — Preserve typed BatchContentContext on the retained BaseSource view (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88bac8cd47fcb43e70c1f574d25e3bba31e3810c`。
- `SourceNavigationBoundBaseSource` now carries an optional typed `BatchContentContext` provider and overrides `getBatchContext()`; `RhinoSourceLoginExtensions` passes its existing provider into the retained BaseSource view. This preserves the 1662 typed boundary on the real object returned by `source`, `sourceApi`, and `java.getSource()`.
- `withSourceNavigationContext` still returns the original source unchanged for ordinary WebView calls with no suppression marker and no batch provider. The Rhino source session supplies its provider, so its BaseSource view is context-bound even when the current provider returns null.
- Unchanged raw JSON keeps the concrete BookSource model and current binding stable until the navigation context is refreshed; a changed raw snapshot replaces the concrete model. `clearSourceState` remains the eviction boundary.
- This does **not** create a production batch owner or claim Phase 5 cache/save semantics are complete; the provider remains the existing host capability callback and may return null. The next step is to bind `java` to the pinned BaseSource/JsSourceEngine implementation without dropping this typed context or source navigation behavior. Reader UI and feature order are unchanged.
- Added a regression source proving the retained BaseSource view exposes the same typed batch context. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1664 — Bind one retained pinned BaseSource object to source/sourceApi (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15625614d39f5d9a4fb5545e48bcc8cdb9f78992`。
- `RhinoSourceLoginExtensions` now materializes the actual `io.legado.app.data.entities.BookSource` from the current engine descriptor's retained `rawJson`, validates `getKey() == source.id`, and retains that concrete model while the raw-JSON snapshot is unchanged. A changed snapshot replaces the model; `clearSourceState` already evicts the per-source bridge and therefore releases this retained identity.
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `source` and `sourceApi` to the same context-bound upstream `BaseSource` object. `java.getSource()` returns that same object instead of the custom helper bridge. Missing raw JSON does not fabricate a reduced model: source/sourceApi and getSource remain null, while the existing java helper bridge remains available.
- Replaced the anonymous navigation delegate with named `SourceNavigationBoundBaseSource`; its `getSource()` returns itself and it retains the active navigation context while preserving the pinned navigation suppression callbacks. Registered `NativeBaseSource` wrapping for both concrete BookSource and the navigation-bound proxy, preserving hidden `setX` methods and writable `variable`.
- This closes the retained BaseSource identity seam for `source`/`sourceApi` and `java.getSource()`; it does **not** claim the custom `java` object is already the complete upstream `JsExtensions` implementation or the pure-JS `JsSourceEngine`. Those ABI/lifecycle differences remain open. Search/detail/TOC/content order and the default WebView reader UI are unchanged.
- Added regression sources for snapshot identity reuse/invalidation, navigation-proxy self identity, and runtime source/sourceApi/getSource handoff. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1663 — Apply pinned NativeBaseSource property semantics to the Rhino source bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ea309713fb6afa5c6347f0f52c93fbf5c32b05a3`。
- Ported the pinned `io.legado.app.help.rhino.NativeBaseSource` wrapper and registered its factory for the active `RhinoSafeSourceJavaExtensions` bridge in `RhinoWrapFactory`. Source properties remain readable, ordinary `setX` methods are hidden, arbitrary property writes are ignored, and the special `variable` property still routes through `setVariable`.
- Added a Rhino regression source proving that assigning `java.loginUrl` does not mutate the source context, `java.setLoginUrl` is hidden, and `java.variable` remains writable.
- This closes the BaseSource JavaScript property-access wrapper seam only. It does not claim the custom bridge is now the concrete upstream `BaseSource`/BookSource object, does not close the complete `JsExtensions` ABI or source object identity, and does not change search/detail/TOC/content execution order or the default WebView reader UI.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1662 — Preserve the real BatchContentContext type across the Rhino host bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1b504f243ebf5f2380e650dd54efd8d17c0221ad`。
- Replaced the Phase-3 Rhino host bridge's erased `Any?` batch-context contract with the existing real `io.legado.app.model.BatchContentContext?` type across `RhinoSourceHostCapabilities`, `RhinoSourceLoginExtensions` and `RhinoSafeSourceJavaExtensions`. The typed value now crosses the complete context-provider chain without casts or marker objects.
- Updated source-contract regressions to construct and return a real BatchContentContext instance. `cacheContent(chapter: Any?, content)` remains intentionally unchanged because the pinned public JS ABI accepts a wrapped chapter object or URL-like identifier; batch cache/save semantics remain Phase 5.
- This closes only the erased batch-context type seam. It does not migrate the complete `BaseSource`/`JsExtensions` ABI, change the current `java`/`source` object identity, or wire a new production batch-context owner into the Rhino host. The existing WebView reader UI and search/detail/TOC/content operation order are unchanged.
- Regression sources are present but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1661 — Keep punctuation exclusions paragraph-local after chapter-base support (COORDINATE CONTRACT CLARIFIED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9930d31b0e7c2ee5003b05fbd81c8e83a89b405d`。
- Follow-up source review clarified that `excludedPositions` is sized and consumed against the paragraph's own UTF-16 string, not the full chapter. Corrected the API contract/error text to say paragraph-local and added a non-zero chapter-base regression source proving exclusions still target the original paragraph-local code unit while emitted line positions are absolute chapter offsets.
- Tests NOT EXECUTED. This is a coordinate-contract clarification only; no TextLine/TextPage producer or page-offset table was added. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1660 — Add paragraph chapter base to measured line positions (ABSOLUTE UTF-16 HANDOFF CORRECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7e1fc3e68ad22c6923ff0a8906815561b36217ee`。
- Source review found that ParagraphTextMetrics emitted paragraph-local UTF-16 offsets in fields named `chapterStartUtf16/chapterEndUtf16`. Pinned TextChapterLayout assigns `TextLine.chapterPosition = chapterStart + layout.getLineStart(lineIndex)`; later paragraphs therefore require their absolute chapter base. Added a validated `chapterStartUtf16` input to the paragraph metrics factory and apply it only when emitting line records. Line breaking, compressor indexes, excluded-position arrays and glyph-offset lookups remain paragraph-local, avoiding a coordinate-system change inside the compressor.
- Added instrumentation regression sources for supplementary-code-point line records at a non-zero chapter base and wrapped StaticLayout ranges. Tests NOT EXECUTED. This corrects the line-to-chapter coordinate handoff only; it does not create TextLine/TextPage, page splitting, title/Review/image geometry or a measured page-offset table. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1659 — Restore the measured-line result model declaration (SOURCE CLOSURE FIXED; PAGINATION OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `66dde4de8f452fbdaec5fe5a81453fd0d88a0e5f`。
- Source review of the 1658 adapter exposed a missing `ParagraphLineMetrics` declaration: the adapter referenced the result shape but no production Kotlin source declared it. Added the explicit internal immutable result model with source UTF-16 range, measured widths, aggregate width, draw offsets and compression state, including basic range/width invariants.
- Existing line-metric instrumentation sources cover the constructed fields; NOT EXECUTED. This closes a source-level type omission only; no claim of compilation or pagination. TextLine/TextPage production and measured page offsets remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1658 — Unify StaticLayout and ZhLayout measured-line adaptation (BOTH LINE-BREAKER PATHS CONNECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3f4837790000ec29bde32cf7efefc4520c5716a6`。
- Added one `measureLayoutLines(Layout)` adapter that consumes exact `getLineStart/getLineEnd` UTF-16 ranges from either Android `StaticLayout` or pinned `ZhLayout`, validates paragraph identity and code-point boundaries, skips empty ranges, and applies line-end punctuation compression only to non-final layout lines. The ZhLayout entry point now delegates to this shared path.
- Added an Android instrumentation regression for wrapped StaticLayout text with a supplementary character and contiguous source offsets. Tests NOT EXECUTED.
- This connects both line-breaker-to-measured-line branches, but still does not port paragraph/title/image/Review geometry, create upstream TextLine/TextPage, split measured pages or populate the measured page-offset table. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1657 — Connect pinned ZhLayout line breaking to measured source offsets (CHINESE LINE PATH CONNECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a949551a72a3fee18451445b85e1894beebb976d`。
- Added `ParagraphTextMetrics.breakIntoZhLines`, which invokes the existing pinned-compatible `ZhLayout` using the paragraph's punctuation-adjusted widths, translates its UTF-16 boundaries back to exact code-point ranges, and emits contiguous `ParagraphLineMetrics` with original chapter offsets. Non-final lines apply the pinned line-end compressor in order; malformed boundaries inside surrogate pairs fail closed.
- Added Android instrumentation regressions for contiguous Chinese lines, line-end compression, and supplementary-character boundary preservation. Tests NOT EXECUTED.
- This connects only the Chinese `ZhLayout` branch. StaticLayout/hanging-punctuation branches, title/paragraph/image/Review geometry, TextLine/TextPage construction and measured page offsets remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1656 — Correct paragraph line-metrics compression dispatch (SOURCE FIXED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `837b76b7c30317d094cc701f7f06dc8f352563b8`。
- Corrected the line-metrics flag name so it cannot shadow the `compressLineEnd` member call, and compute glyph offsets once per measured line. This removes an ambiguous Kotlin call and avoids repeating the compressor offset lookup.
- No new test run; the existing Task 1655 instrumentation cases cover the behavior but remain NOT EXECUTED. This correction does not create a line breaker or page producer. No Gradle/test/build/CI/APK/workflow/server action.

## 1655 — Produce source-aligned measured paragraph-line records (LINE METRICS API ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `eaec15a7acb831b4d110b5a66c6cd50a4ae44d02`。
- Added `ParagraphTextMetrics.measureLine`: consumes the exact code-point range chosen by the upstream-compatible line breaker, applies optional non-final-line punctuation compression in paragraph order, and returns line text, original UTF-16 chapter start/end, post-compression per-code-point widths, measured width and glyph draw offsets as one record.
- Added instrumentation regressions for supplementary-code-point line boundaries, compressed glyph metrics and empty-line rejection. Tests NOT EXECUTED.
- This is now a usable measured-line boundary for the future producer, but it does not choose line breaks, create TextLine/TextPage, apply Review/image geometry, or generate measured page offsets. The pinned TextChapterLayout producer and immutable layout context remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1654 — Expose exact paragraph-to-chapter UTF-16 boundaries (OFFSET API ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c57f3f4c235983de09a03c3c7f5e2b54bd537655`。
- Exposed `ParagraphTextMetrics.utf16OffsetAt` for every code-point boundary, including the exclusive paragraph end. The page producer can now create line/chapter positions from original source-text offsets without summing rendered widths or splitting supplementary characters.
- Extended the Android instrumentation regression to assert the complete UTF-16 boundary sequence across a supplementary character. Tests NOT EXECUTED.
- This is still paragraph input/position plumbing only: no `TextLine`, `TextPage`, `TextChapterLayout` producer or measured `chapterPosition` is present. Immutable layout context, chapter-scoped Review, read-only image injection and the real producer closure remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

## 1653 — Connect paragraph code-point measurement to UTF-16 punctuation compression (ADAPTER ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `73856e3e700ef0bb099d34ea6179bbda39f2297e`。
- Added `ParagraphTextMetrics` as the real paragraph-level adapter between existing `TextMeasure.measureTextSplit` code-point tokens and the pinned `PunctuationCompressor` UTF-16 position contract. It maps each code point to its original UTF-16 start, keeps supplementary characters as one layout word, carries paragraph compression state across line ranges, and exposes line-end width mutation plus glyph draw offsets.
- Added Android instrumentation regression sources for supplementary-character position alignment, adjacent punctuation, line-end compression and excluded UTF-16 positions. Tests NOT EXECUTED.
- This closes only the paragraph-metrics adapter; it does not create `TextPage`, `TextLine`, measured `chapterPosition`, or connect `TextChapterLayout`. Immutable chapter layout context, chapter-scoped Review input, read-only image injection and the actual page producer remain open. No Gradle/test/build/CI/APK/workflow/server action. Default Badcat WebView UI and original APK/data untouched.

## 1652 — Migrate pinned punctuation compression engine primitive (SOURCE ADDED; PRODUCER NOT YET CONNECTED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `05afd9d56200d1eea518d28f1e88a1240b46a06b`。
- Migrated pinned `PunctuationCompressRule` and `PunctuationCompressor` verbatim into the Legado page-provider package, together with the upstream `PunctuationCompressRuleTest` regression suite. The target already contains the exact pinned `PunctuationCompressMode` enum; it is reused without duplication.
- Covers punctuation classes, adjacent-pair decisions, variation-selector/multi-codepoint exclusion, glyph-bearing-aware trim width and draw offsets; compressor retains per-paint glyph metrics, paragraph exclusions, zero-width grouping, line-end compression and per-position state.
- This is a real upstream layout primitive migration, **not** a functioning pagination path: `TextChapterLayout` does not yet call it, and this change produces no measured `TextPage.chapterPosition`. The page producer, immutable chapter layout context, Review inputs and read-only image injection remain open.
- Regression tests added but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default Badcat WebView UI and original APK/data untouched.

## 1651 — Connect bounded MOBI dimensions to the image resolver (SOURCE COMPLETE; NOT VERIFIED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7efe12721f220e0a648a57fad8f610306affb91a`。
- Follow-up audit found Task 1650's PDB reader existed but `LegadoCachedImageDimensions.readExisting()` still dispatched only PDF and EPUB. The earlier Task 1650 statement that MOBI was connected was inaccurate; no MOBI image request could reach that reader.
- Added the missing `Book.isMobi` dispatch branch to the existing read-only image-dimension entry point. MOBI now follows the same cache-first behavior as other local books, then the bounded PDB reader for uncached local MOBI/AZW3 images; unsupported/remote/malformed/oversized resources remain unresolved.
- Added a resolver-dispatch contract test so a future refactor cannot silently leave the PDB reader orphaned. Existing KF6/KF8 locator tests remain. Tests NOT EXECUTED; source review only.
- This closes only the resolver dispatch. The page producer still does not call `readExisting`; actual `TextChapterLayout`/ImageColumn injection, immutable chapter-scoped Review input and measured `TextPage.chapterPosition` remain open. No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

## 1650 — Add bounded read-only MOBI image-resource lookup (PARSER ADDED; DISPATCH FIXED IN 1651)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c454ef1256baeb35f0754c8b8d93eb5d8146beca`。
- Added an image-only bounded PDB reader for local MOBI/AZW3 books. It was initially not dispatched by `LegadoCachedImageDimensions`; Task 1651 connects it. It reads the 78-byte PDB header, a bounded 16-bit record-offset table, record 0 (max 1 MiB), an optional KF8 boundary header, and only the requested image record (max 16 MiB). Unsigned offsets stay Long, offsets must be monotonic and inside the file, and positional reads loop until complete.
- Mirrors pinned KF6 `recindex:N` and KF8 `kindle:embed:ID` base-32 mapping; `flow`, malformed IDs, invalid boundaries, unsupported URIs and out-of-range records fail closed. Hybrid KF6/KF8 selection follows the pinned boundary-record check while retaining the initial MOBI header resourceStart.
- Does not construct `MobiReader`, `MobiBook` or `MobiFile`; therefore it does not decompress text records, create full-book offsets, or invoke cover initialization/cache writes. Only image bounds are decoded; SVG fallback remains bounded to the already-capped record bytes.
- Added locator contract tests and source-contract coverage. Fixed a stale EPUB test assertion that did not match the production fallback branch. The missing resolver dispatch is recorded and fixed in Task 1651. Tests NOT EXECUTED; static review only.
- Real `TextChapterLayout` page producer, measured `TextPage.chapterPosition` offsets and immutable chapter-bound ChapterProvider review inputs remain open. No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

## 1649 — Complete bounded read-only EPUB image-resource lookup (PARTIAL)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `12fedc317ef650d8f1612a9349309078e376a2c7`。
- PFD-backed ZIP stream short-read/EOF handling is corrected. Uncached ordinary EPUB resources now use the read-only `BookHelp.getBookPFD(book)` + `AndroidZipFile` path, exact pinned `URLDecoder.decode(href, "UTF-8")` lookup, a 16 MiB declared and actual decompressed-byte cap, and entry-stream-before-ZIP/PFD closure.
- Synthetic `cover.jpeg` now follows the pinned OPF selection path without creating `EpubFile`: bounded `META-INF/container.xml` and OPF reads (1 MiB each), pinned `PackageDocumentReader.read` cover selection, lazy ZIP-backed resources, and bounded cover-stream decoding. ZIP entry enumeration is capped at 20,000 resources. No cover/cache writes or bitmap allocation occur.
- Raster bounds use `BitmapFactory.Options.inJustDecodeBounds`; SVG falls back to `SvgUtils.getSize(InputStream)`. Unsupported/malformed/over-limit resources remain unresolved. MOBI remains unresolved because its full parser decompresses all text records and PDB record allocation is unbounded.
- Added source-contract checks for ordinary EPUB and OPF cover paths plus bounded-reader unit cases for exact-limit, over-limit, short reads and zero-length bulk-read fallback. Tests NOT EXECUTED.
- Real TextChapterLayout/page producer and immutable chapter-bound ChapterProvider review inputs remain open. No Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

## 1648 — Audit lower-level EPUB/MOBI archive access and bounded stream constraints

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9dbc780667434a94c99528c6be585b9ed7e004e6`。
- EPUB finding: `BookHelp.getBookPFD(book)` opens the resolved local document read-only. `AndroidZipFile(ParcelFileDescriptor, originName)` itself only retains that descriptor; `getEntry/getInputStream` reads the ZIP central directory and returns a bounded-to-compressed-entry `PartialInputStream`, optionally wrapped in `InflaterInputStream`. This lower-level route can avoid constructing `EpubFile`, whose init calls `upBookCover(true)`. The lazy `EpubReader.readEpubLazy` route is less suitable for a measurement probe because `ResourcesLoader` still materializes non-lazy resources and the EpubBook owns a live ZIP provider.
- Before implementing the direct EPUB path, cap *decompressed* bytes (compressed entry size alone does not prevent a ZIP bomb), normalize href exactly as pinned `EpubFile.getImage` does (`URLDecoder.decode(..., UTF-8)`), close each entry stream before closing `AndroidZipFile` (its close also closes the PFD), and handle synthetic `cover.jpeg` separately because it resolves through OPF cover metadata rather than a literal ZIP entry. If a resource exceeds the cap or is unsupported, return null and keep geometry incomplete.
- MOBI finding: calling `MobiReader.readMobi(PFD)` is not a bounded image-only lookup. It constructs KF6/KF8 models; `MobiBook.init` builds offsets by decompressing every text record, and KF6/KF8 constructors parse sections/NCX. `PDBFile.getRecordData(index)` allocates the entire record into a ByteBuffer. Do not invoke this full parser or allocate untrusted record sizes for image measurement. A safe MOBI resolver needs a dedicated bounded PDB record reader and exact KF6 `recindex:` / KF8 resource URI mapping, or must remain unresolved.
- Review provider contract confirmed: `ReadBookActivity.applyReviewSummary` supplies immutable-summary-backed count/key callbacks plus chapter index to `ChapterProvider.setReviewProviders`, then refreshes existing current/adjacent page columns. The callback data is `SummaryResult.counts` and `SummaryResult.keys`; callbacks are chapter-index fenced. Async results are fenced by request token and a composite book/source/rule/chapter key; clear paths invalidate the token and clear the singleton providers. The headless equivalent must snapshot both maps and carry book/source/chapter identity, chapter index and the request/version key, then be consumed directly by each layout; it must not call Activity, ReadBook cursor or singleton providers.
- No production/test source changed in this audit. The 1647 PDF metadata resolver and source-contract regression remain in main; tests NOT EXECUTED. No Gradle/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.
- Next: implement the direct EPUB ZIP-entry stream path with a strict decompressed-byte limit and explicit stream/descriptor ownership; keep synthetic cover and MOBI misses unresolved until exact safe mapping is proven. In parallel, define the immutable chapter-bound review input at the actual page producer boundary and migrate it together with its consumer, not as an unused snapshot.

## 1647 — Resolve uncached PDF page dimensions from read-only page metadata

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bf83f29f4605920e99fce47a24a5ec28ba928b89`。
- Extended `LegadoCachedImageDimensions`: existing cached raster/SVG behavior is unchanged; when the cache file is absent and the book is a local PDF, parse the numeric page href and open the document through the same `Book.getLocalUri()`/read-only `ParcelFileDescriptor` pattern as pinned `PdfFile.readPdf()`.
- The resolver opens only the requested `PdfRenderer.Page`, reads page width/height, and calculates the output `Size` using pinned `SystemUtils.screenWidthPx` scaling. This exactly mirrors the dimensions of pinned `openPdfPage()` output without calling `Page.render`, allocating a bitmap, or writing the image cache. Invalid page indexes, missing descriptors, invalid dimensions and decode/open failures remain unresolved (`null`); cached-but-undecodable files do not silently fall back to another dimension source.
- Added source-contract regression coverage for the PDF metadata path and the no-render/no-write boundary. Tests NOT EXECUTED.
- Review callback audit: pinned `ReadBookActivity.applyReviewSummary` captures immutable `SummaryResult.counts/keys` and a chapter index in closures, installs both via `ChapterProvider.setReviewProviders`, then calls `readView.upContent(resetPageOffset=false)`. Request tokens and a composite book/source/rule/chapter key fence async completion; stale chapter results are rejected. Clear paths invalidate the request token and call `clearReviewProviders`; `ChapterProvider` refreshes current/previous/next chapter columns when the provider changes. A real headless input therefore needs immutable count/key maps, chapter identity/index and a version/key fence; applying it must not touch the Activity or global singleton. No unused snapshot was added.
- EPUB/MOBI still require a lower-level read-only resource lookup: `EpubFile` and `MobiFile` constructors invoke `upBookCover(true)`; although `EpubReader.readEpubLazy(AndroidZipFile,...)` and `MobiReader.readMobi(PFD)` appear to expose lower-level parser entry points, their ownership, close behavior and bounded resource-stream behavior need dedicated proof before use. PDF metadata is now closed without that risk.
- No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no real TextPage offsets or non-zero page indexes are claimed. Third-stage pagination remains open.
- Next: prove a bounded, independently owned EPUB/MOBI archive reader that avoids cover initialization and preserves parser synchronization/stream lifetime; then migrate the actual review count/key maps into the page producer's immutable chapter-bound context and connect both inputs to the compile-closed TextChapterLayout/entity/column unit.

## 1646 — Block unsafe local-archive image probing; define read-only boundary

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8dddfe76ce48451ffe7b19ea64f44834f1a99c66`。
- Re-read the pinned `ImageProvider`, `EpubFile`, `MobiFile`, `PdfFile`, `SvgUtils`, `ChapterProvider` and the target cached-image contract. The local-book accessors are not safe to call from a nominally read-only measurement resolver: their cached parser objects are constructed through constructors that perform cover initialization; when a cover file is absent, EPUB/MOBI/PDF initialization can write a cover image. This occurs before/around the accessor's returned image stream and is outside the target resolver's current cache-write guard.
- PDF `getImage(href)` parses the page index, renders a complete page bitmap through `openPdfPage` at screen-width scale, then converts that bitmap to a stream. Calling it only to inspect dimensions can therefore incur large page-render allocations and does not constitute bounded metadata probing.
- MOBI/EPUB image streams are archive resources, but invoking their current public accessors can initialize the side-effecting parser/cache owner. Do not call them from page measurement until a separately proven read-only accessor exists. Do not instantiate parallel parser owners or bypass their synchronization/lifecycle casually.
- Therefore no production resolver change is safe in this slice. Keep `LegadoCachedImageDimensions.readExisting` limited to already-existing cached files; remote and uncached archive misses remain null/incomplete. Do not return the upstream error-bitmap size as a fabricated exact dimension. The current source-contract test remains relevant but does not prove runtime read-only behavior.
- Review provider remains a separate unresolved dependency: pinned `ChapterProvider` owns mutable singleton count/key callbacks and refreshes existing `TextPage` columns when providers change. The callbacks are installed/cleared by reader lifecycle and keyed by chapter index; no current immutable chapter-bound input is present in `LegadoPageLayoutModels`. Do not resurrect the removed unconsumed Task 1630 summary snapshot.
- No production/test source changed; tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no measured page offsets or non-zero page indexes are claimed.
- Next: inspect lower-level EPUB/MOBI container APIs and PDF page metadata access that can be opened without constructing the cover-writing local-book owners; prove bounded input/stream lifetime and no writes before adding a resolver. In parallel, map the exact review callback installation, chapter-index fencing and refresh dependencies into the actual page-layout context; only add it together with the producer that consumes it.

## 1645 — Audit read-only image dimension parity and review-state availability

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1032465d35c70eed7c0ddc6c4bfb5e404ff12ca4`。
- Re-read pinned `ImageProvider.cacheImage/getImageSize`, `BookHelp.getImage/isImageExist/saveImage`, all image call sites in `TextChapterLayout`, and the target `LegadoCachedImageDimensions`.
- Pinned `getImageSize` always calls `cacheImage`: remote sources may call `BookHelp.saveImage` and write downloaded bytes; EPUB/PDF/MOBI books open embedded images through `EpubFile.getImage`, `PdfFile.getImage` or `MobiFile.getImage`, then write those streams to the book image cache. It then reads raster dimensions, falls back to SVG dimensions, and finally returns the private error bitmap's dimensions when decoding fails.
- Target `LegadoCachedImageDimensions.readExisting` is correctly side-effect-free for already-cached files, but it only checks `BookHelp.getImage(...).isFile`. Therefore it does not reproduce pinned behavior for uncached local EPUB/PDF/MOBI resources even though those resources can be opened from their local containers without a network request. For remote uncached images, returning null is an intentional fail-closed boundary; silently using the pinned error-bitmap size would hide missing dimensions and falsely claim exact measured offsets.
- Pinned `TextChapterLayout` uses image dimensions in title images, HTML images and inline ImageSpan placement; separate `cacheImage` calls create render resources for text-style image columns. Dimension lookup affects line/page geometry; the later image-column cache writes are render-resource preparation and can be separated from the pure layout stage only if the actual drawing host takes ownership of loading. The current resolver is not injected into TextChapterLayout because that producer has not yet been migrated.
- Review-state correction: the earlier Task 1630 summary-snapshot experiment was explicitly removed by Task 1632 after call-graph review showed it was not consumed by the pinned ChapterProvider contract. Current `LegadoPageLayoutModels` has no review snapshot. Do not refer to an already-present snapshot; the actual chapter-scoped review provider must be designed and migrated with the real layout context.
- No production/test source changed in this audit. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no measured TextPage offsets or non-zero page indexes are claimed.
- Next: extend the read-only image resolver for local archive streams using the pinned EPUB/MOBI/PDF accessors without writing cache files, with bounded decoding and exact failure semantics; keep remote misses unresolved until the ordinary content/image path has populated the cache. Then pass the resolver into the actual page producer and defer image-column cache/download work to the rendering host. Separately migrate ChapterProvider review count/key callbacks into a real immutable chapter-bound input; do not resurrect the removed unconsumed JsSourceReview shortcut.

## 1644 — Restore the native pinned BookContent from the lossless engine snapshot

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fcb0a745f0762243a39d910c00ab51c19803254d`。
- Compared the complete pinned `ReplaceRule` model with `EffectiveReplaceRuleSnapshot`: every persisted field is represented (id, name, group, pattern, replacement, scope, scopeTitle, scopeSource, scopeContent, excludeScope, isEnabled, isRegex, timeoutMillisecond, order). The only omitted member is editor-only transient `previewText`; `regex` is derived from pattern. These do not alter the `ContentProcessor.getContent` output contract.
- Added `ProcessedBookContent.toPinnedBookContentWithoutEmbeddedTitle()`, restoring native Android `BookContent` and native `ReplaceRule` instances. It preserves same-title flag, paragraph list, nullable-vs-empty effective-rule list, all persisted rule fields and titleLength. It intentionally keeps native `BookContent.displayTitle=null`: production always calls pinned `getContent(includeTitle=false)`, while `ProcessedBookContent.displayTitle` is the separately resolved chapter heading and must not be confused with the embedded content title.
- Connected the restored native value as `LegadoPageLayoutModels.nativeContent`; the bridge now contains both the immutable platform-neutral cache snapshot and the native pinned content value derived from it. No Room owner or source model is mutated.
- Added focused regression source covering every ReplaceRule persisted field, chapter-title separation, defensive text-list copy and null-vs-empty effective rules; extended the real-model bridge contract source to require the native content property.
- Tests NOT EXECUTED. No Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched. This closes only the DTO→native BookContent handoff; it does NOT migrate TextChapterLayout, remove ImageProvider writes/global cursor reads, or produce real TextPage.chapterPosition offsets.
- Next: trace and isolate the pinned image dimension path so pagination can resolve dimensions without ImageProvider cache/download writes; then migrate the ChapterProvider review count/key contract into an actual chapter-bound per-layout input (the Task 1630 summary shortcut was removed in 1632 because it was not consumed). Continue with the producer/entities/columns as one compile-closed unit. Third-stage completion remains open.

## 1643 — Trace TextChapterLayout execution inputs, content conversion and write paths (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `296490cd62e6b9ce9ad45b85ffff7714ce96b4c0`。
- Re-read the complete pinned `TextChapter` constructor/page-index contract and the first-page pipeline in `TextChapterLayout`, then compared them with the current real-model bridge and content processor.
- Pinned `TextChapterLayout` constructor is not a pure function: it launches an IO coroutine immediately. With `saveChapterData=true`, it invokes `BookHelp.saveImages` before layout. Setting it false avoids that initial batch image persistence, but does NOT make layout read-only: the pinned parser still calls `ImageProvider.getImageSize` on title/body/inline images and invokes `ImageProvider.cacheImage` in multiple image branches. It also reads `ReadBook.bookSource` directly in review capability and image resolution. Thus a headless page-offset worker must inject a side-effect-free image-dimension resolver and the exact BookSource, and must not rely on the upstream ImageProvider cache path.
- Exact real content bridge gap: target `LegadoPageLayoutModels` resolves real persisted Book/BookChapter/BookSource and holds `ProcessedBookContent`; pinned `TextChapterLayout` consumes native `BookContent` (`textList`, native `ReplaceRule` list, title metadata) and its `TextChapter` owns page collection, chapter identity, title/body flags, effective native replace rules and the layout lifecycle. `LegadoBookContentProcessor` currently returns the platform-neutral immutable snapshot (including effective-rule fields), but no verified lossless conversion back to native `BookContent`/native `ReplaceRule` has been established. Do not construct a partial BookContent with dropped rules or synthesize a TextChapter page holder that bypasses pinned semantics.
- Pinned page index is derived only from actual `TextPage.chapterPosition`; `TextChapter.getReadLength(pageIndex)` reads the selected page's real chapterPosition. The layout's own `chapterPosition()` advances using actual final-line chapterPosition/charSize/paragraph-end and pending text. No current WebView/paragraph offset mapper can substitute for this.
- Constructor's `saveChapterData=false` is necessary for measurement but insufficient by itself. Remaining unsafe calls include cached-image dimension lookup that may itself call cacheImage, cacheImage writes, global source cursor reads, global review provider reads/mutations, and paint mutation. Image dimensions must use `LegadoCachedImageDimensions.readExisting`; missing dimensions must leave the map incomplete rather than guess. Existing bridge already checks source/book/chapter identity; preserve it as the model entry point.
- No compile-closed production slice is safe to add yet: a converter without exact native ReplaceRule identity would be lossy; a TextChapter shell without the pinned layout lifecycle would be scaffolding; a direct TextChapterLayout invocation would still write/cache images and read mutable global cursor/providers. No production or test source changed. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.
- Next: trace the pinned native ReplaceRule origin/identity and exact `ContentProcessor.getContent` output ownership, then define a lossless native BookContent handoff from the existing processor (or change the bridge to retain the native result only within the Android layer). In parallel, specify a per-layout image resolver and chapter-bound review snapshot as explicit TextChapterLayout inputs, then port the producer/entities/columns together with all remaining live global reads removed. No singleton fallback, dropped replacement rules, guessed image dimensions or altered default reader UI.

## 1642 — Enumerate the full pinned pagination context and ChapterProvider lifecycle (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9b40b0459054a5186bc656906486ad963013aeb0`。
- Re-read the full pinned `ChapterProvider`, `TextChapterLayout`, `TextLine`, `TextPage`, `ReadBook`, and reader Activity sources. This extends 1641 from the two page entities to the actual producer and host lifecycle.
- Exact captured inputs in `TextChapterLayout`: ChapterProvider paddings, title/content paints, text heights and FontMetrics, title/paragraph spacing, visible width/height, view width, double-page mode and indent width; ReadBookConfig title-number spacing, paragraph indent, title mode/alignment, Chinese layout, full justification, hanging punctuation, punctuation compression and title splitting; AppConfig special-style adaptation; real Book page animation; chapter-scoped review count/width and source review capability. These constructor fields are captured once, but paint references are mutable objects, not immutable values.
- Further live reads/writes remain inside the producer and entities: TextChapterLayout checks/refreshes global review providers, appends review columns, reads `ReadBook.bookSource`, calls `ImageProvider.getImageSize/cacheImage`, and changes the shared content paint color for message formatting. TextLine reads live ChapterProvider paints/metrics/padding/visible bounds, ReadBookConfig underline/color options, AppConfig render/E-Ink flags and ReadBook image-book state. TextPage reads live bottom-justify config and ChapterProvider line-spacing/visible geometry/paint for page positioning and message-page formatting. Therefore a constructor-only snapshot in TextChapterLayout does not isolate the complete algorithm.
- ChapterProvider lifecycle is process-wide: `init` calls `upStyle()`; style refresh replaces shared paints/metrics and derives spacing from ReadBookConfig; `upViewSize` posts a delayed size update; `upLayout` derives double-page and geometry from AppConfig, ReadBook page animation, device form factor and ReadBookConfig padding, and posts `EventBus.UP_CONFIG` on size changes. Review count/key providers are mutable singleton callbacks keyed by chapter index. ReadBookActivity installs them for the active chapter and clears them on failure/transition; refreshing review columns mutates existing TextLine columns/coordinates and invalidates their recorders.
- Isolation requirements are now concrete: capture independent copies of all three layout paints (including the review paint where consumed), FontMetrics and geometry; capture every layout/draw-affecting ReadBookConfig/AppConfig value; keep any content-paint color mutation local; bind review counts/keys to the exact resolved chapter without installing callbacks into the singleton; bind source/book identity and image-size resolution to the same real Book/BookChapter/BookSource. Image dimensions must remain read-only for pagination, while any cache/download writes remain outside the layout worker. The existing `LegadoPageLayoutModels` bridge supplies the real model identity/content but does not yet supply this rendering context.
- No independent compile-closed source slice was found: a context type alone would be unused scaffolding, while copying ChapterProvider alone would retain UI lifecycle/event/global review behavior. No production or test source changed. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; measured page offsets and non-zero page indexes remain unavailable.
- Next: implement the captured context as an actual constructor dependency threaded through the pinned TextChapterLayout → TextPage/TextLine creation and all layout-affecting reads, with a chapter-owned review snapshot and read-only image resolver. Port the exact page algorithm and its required column/entity/drawing closure as one compile-closed unit; preserve the existing default WebView UI and do not add a parallel pager or singleton-backed fallback.

## 1641 — Separate pinned TextLine/TextPage layout state from drawing state (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a82f7035181ef513b589e75981c2646ed772e63d`。
- Read the full pinned `TextLine.kt` and `TextPage.kt` and enumerated their direct state reads. `TextLine` is not a plain line model: construction creates a recorder; layout helpers `upTopBottom()` and `isVisible()` read global `ChapterProvider` geometry; model getters `textPaint`, `textColor`, and `textFontMetrics` read global paints/config; drawing methods read `ReadBookConfig`, `ReadBook`, `ChapterProvider`, `HighlightDraw`, `ContentTextView` and per-column draw methods. Thus merely moving `draw()` behind an interface is insufficient—the model's layout and rendering properties are interleaved.
- `TextPage` has the same coupling: construction captures global top padding and creates a recorder; `upLinesPosition()` reads global bottom-justify and ChapterProvider line spacing/visible bounds; message-page `format()` builds lines from global width/paint/padding; page draw/render/record paths require `ContentTextView`, drawing and recorder. Its `chapterPosition` is derived from the first actual line, so it cannot be produced by the existing independent geometry helpers alone.
- Corrected dependency inventory against current main: `PaintPool`, `HighlightGeometry`, and the full `CanvasRecorderFactory`/recorder implementation already exist in target. They are not migration gaps. Prior broad dependency descriptions must not be read as requiring duplicate copies. `ContentTextView`, `HighlightDraw`, page columns, `ChapterProvider`, and the pinned page entities remain absent.
- The smallest safe architecture boundary is now explicit: introduce a per-layout immutable/captured geometry + paint/config context and make `TextLine`/ `TextPage` consume it for every layout-affecting read; separately retain the pinned draw contract for the eventual view adapter. This is a cross-file refactor of the pinned model semantics, not a standalone helper copy. Do not substitute local/global singleton reads, default paints, or estimated offsets. Before implementation, enumerate every read and mutation of ChapterProvider/ReadBookConfig across `TextChapterLayout`, `TextLine`, and `TextPage`, then design a constructor/threaded context preserving upstream defaults for the existing reader.
- No production or test source changed. No tests/Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched. No measured page producer or non-zero page indexes are claimed; third-stage completion remains open.

## 1640 — Audit exact column/entity closure after 1639 (AUDIT ONLY; NO SOURCE CHANGE)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Re-read the pinned column/entity sources and compared their package paths with the current target tree. All seven column files are absent: `BaseColumn`, `TextBaseColumn`, `TextColumn`, `TextHtmlColumn`, `ImageColumn`, `ReviewColumn`, and `ButtonColumn`; `TextParagraph` and `TextPos` are also absent.
- This is not a standalone pure-column slice: `BaseColumn.draw` requires the missing `ContentTextView` and every column stores a `TextLine`; text columns additionally require highlight/config/render helpers; HTML columns read `ChapterProvider`; image columns directly call `ImageProvider`/ReadBook and UI toast/cache helpers; review columns read `ChapterProvider` geometry. `TextParagraph` requires the missing `TextLine` entity. Porting these files individually would not compile or preserve pinned behavior.
- `TextPos` is locally self-contained apart from AndroidX `@Keep`, but copying it alone would be unused scaffolding and would not close a real pagination call path; it was deliberately not migrated. `PageDirection` likewise does not close the page producer.
- The exact next closure must include the real `ContentTextView`/drawing contract and `TextLine` dependency graph, while separating drawing-time UI effects from measured layout only where the pinned call graph proves this safe. In particular, image dimension reads must remain side-effect-free and review geometry must remain chapter-scoped. Do not replace any upstream column with a DTO/no-op implementation.
- No production source or test source changed. No tests/Gradle/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched. No page producer, measured `TextPage.chapterPosition`, or non-zero page indexes are claimed. Third-stage completion is not claimed.

## 1639 — Audit the upstream page-entity import closure before porting (AUDIT ONLY, NO SOURCE CHANGE)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Re-read pinned `TextLine`, `TextPage`, and `TextChapter` against the actual target tree. Their apparent entity names are not self-contained model files: `TextLine` has 21 unresolved app imports including `ContentTextView`, `HighlightDraw`, `ChapterProvider`, `ReadBook`, paint/highlight helpers and column implementations; `TextPage` has 9 unresolved imports including `ContentTextView`, `ChapterProvider`, `TextChapter`, columns and resource `R`; `TextChapter` has 5 unresolved imports including `TextChapterLayout`, `LayoutProgressListener`, `HighlightSpacing`, `BookHighlight` and a binary-search helper.
- The target already contains the official `Book`, `BookChapter`, `BookContent`, and `HighlightStyle` sources, but not the page drawing host, provider, paragraph entity or several rendering helpers. A blind copy of any one page entity would leave the source tree uncompilable; replacing missing behavior with DTO/empty stubs would violate the checklist.
- No production source or test source changed in this audit. Do not alter the default WebView UI to fake closure. Next: map the exact upstream page drawing/provider support closure, separate reusable pagination state from the existing UI host only where the pinned call graph permits, then migrate the smallest genuinely compile-closed slice before taking the page entities.
- No tests/build/CI/APK/workflow/server/original APK/original data action. Third-stage completion is not claimed.

## 1638 — Port pinned Chinese line-breaking and text-measure primitives (SOURCE PORTED, TESTS NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `ZhLayout`, `TextMeasure` and `LineColumnLayout` implementations into the matching Legado package. `ZhLayout` consumes the previously ported `HangingLineWidth`; the line-column primitive preserves the pinned natural/justified placement and hanging-punctuation coordinate rules.
- Added `LineColumnLayoutTest` for indent bounds, hanging punctuation geometry, natural placement, glyph-gap justification, word-spacing justification and the distinct hanging-column kind.
- This is a utility/dependency slice, not a connected page producer: `TextChapterLayout` is not yet present/wired to these classes, no real `TextPage.chapterPosition` values are produced, and non-zero page indexes remain unavailable. No UI or default WebView reader changes.
- Test source is added but NOT EXECUTED. No Gradle, CI, APK, workflow, server, original APK or original-data action. Continue with the real page-entity/column and per-layout context closure; do not add unused snapshots or a parallel pager.

## 1637 — Port pinned chapter-title and hanging-line layout primitives (SOURCE PORTED, TESTS NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `ChapterTitleParser` and `HangingLineWidth` implementations plus their matching upstream JUnit tests. These preserve supported chapter-prefix splitting (including full-width spacing and volume/extra chapters) and first-line-only hanging punctuation width, including StaticLayout ceil/right-indent behavior.
- This is an algorithm-preserving helper slice only, not the full page producer. It is not yet connected to `ZhLayout`/`TextChapterLayout`, does not produce `TextPage.chapterPosition`, and does not enable non-zero page indexes.
- Test sources are added but NOT EXECUTED. No Gradle, CI, APK, workflow, server, default WebView UI, original APK or original-data action. Continue with the remaining compile-closed upstream layout/entity/column/context closure.

## 1636 — Add focused regression source for recorder invalidation state (TEST SOURCE ADDED, NOT EXECUTED)

- 日期：2026-12-18；新增 `CanvasRecorderStateTest`，覆盖正常录制后变为 clean、录制期间发生 invalidate 时仍保持 dirty、下一次完整录制后恢复 clean。
- Test follows the pinned upstream state regression and targets the actual `CanvasRecorderState` implementation introduced in 1635; no source-only grep assertion or mock pager is used.
- Test source has not been executed. No Gradle, CI, APK, workflow or server activity. The recorder dependency remains a supporting rendering component, not a pagination producer; measured page offsets remain unavailable.

## 1635 — Port the pinned canvas-recorder and object-pool dependency slice (SOURCE PORTED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `utils/canvasrecorder` implementation and its `utils/objectpool` support: recorder interfaces/base, API 23 Picture recorder, API 29 RenderNode recorder, bitmap fallback, locking wrapper, factory, drawing extensions, Canvas/Picture/RenderNode pools and synchronized object-pool adapters (16 Kotlin files total).
- Verified the current app already supplies the required AppConfig.optimizeRender, Glide bitmap pool, appCtx, AndroidX Pools/annotations and core graphics extensions; no duplicate target paths existed before migration.
- Small isolation seam: retained the upstream `create(locked)` behavior, and added `create(locked, optimizeRender)` so a future per-layout caller can pass its captured render preference without rereading global AppConfig. The default overload remains source-compatible and preserves the upstream setting.
- This is a real dependency slice required by pinned TextLine/TextPage rendering, not a pagination producer. It does not claim measured page offsets or non-zero page indexes. The remaining page entities/columns, drawing host and layout/provider closure still need migration and per-layout context wiring.
- Source-only review completed for the imported package and its internal imports. No test source added; tests/Gradle/CI/APK not run. No workflow change, default WebView UI change, server use, or original APK/data access.

## 1634 — Establish the compile-closed upstream pagination port boundary (AUDIT RECORDED, NO SOURCE PORT YET)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Rechecked the pinned import closure against the current `main` tree before attempting a source copy. The five mutually coupled core files are all absent: `TextChapterLayout` (about 1,800 lines), `ChapterProvider` (about 800), `TextLine` (760), `TextPage` (403), and `TextChapter` (391). Copying any one or the layout class alone cannot compile or execute the upstream algorithm.
- Direct internal import scan reports 30 unresolved references in TextChapterLayout, 12 in ChapterProvider, 22 in TextLine, 10 in TextPage, and 5 in TextChapter (the counts include nested symbols/companions as well as top-level types). Critical absent closure includes BaseColumn/TextBaseColumn/TextColumn/TextHtmlColumn/ImageColumn/ReviewColumn, ContentTextView/HighlightDraw, CanvasRecorderFactory, ReadBook, ImageProvider, ChapterProvider and the three page entities. Some other imports resolve through nested/generated symbols and must be validated by exact source paths, not blindly copied.
- Therefore the next source port must be a compile-closed, algorithm-preserving slice, not a partial file drop: migrate the five core files together with the exact column/entity/recording dependencies they actually use; split UI-only drawing and lifecycle adapters only where static call-graph proof shows they are not required for pagination. The per-layout context must be threaded into the real TextLine/TextPage/TextChapterLayout path and replace their direct global reads; no parallel simplified pager or unused metrics DTO.
- This record adds the exact implementation boundary and missing closure to prevent repeated partial-port attempts. No production/test source changed in 1634. Tests/Gradle/CI/APK not run; default WebView UI and original APK/data untouched. Non-zero page indexes remain unavailable.

## 1633 — Map the full pinned per-layout global-state dependency surface (AUDIT RECORDED, PORT NOT YET STARTED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- The pinned `TextChapterLayout` reads `ChapterProvider` geometry/paints/FontMetrics, spacing, double-page and review providers; it also reads `ReadBookConfig` directly, uses `ReadBook.bookSource`, and calls the side-effecting upstream `ImageProvider.getImageSize/cacheImage` paths. Replacing only the ChapterProvider singleton with a captured metrics object would therefore still leave cross-chapter/global reads and image-cache writes.
- The dependency is wider than the layout class: pinned `TextPage` reads ChapterProvider padding, visible dimensions, content Paint and line spacing plus ReadBookConfig bottom-justify; pinned `TextLine` reads ChapterProvider Paints/FontMetrics/padding/visible bounds and directly reads ReadBook/ReadBookConfig for book-image and underline behavior. These three classes must share one explicit layout context, including drawing-time line state, not just a constructor-time geometry snapshot.
- `ChapterProvider` itself combines (a) pure geometry/paint inputs, (b) chapter-scoped review count/key providers and mutable review-column refresh, and (c) UI/global lifecycle, event posting, delayed size updates and shared bitmap cache. Only the first two categories belong in an isolated page-layout instance; UI/event lifecycle and shared caches must not be invoked by a headless pagination worker. Review callbacks must be attached to the exact chapter/context and must never be installed in the global singleton.
- Next implementation boundary: port the pinned TextLine/TextPage/TextChapter and TextChapterLayout dependency closure together with an explicit per-layout context; convert direct ReadBook/ReadBookConfig/ImageProvider calls into captured real model/config values and read-only image dimensions; preserve all line/page algorithms. Do not create a standalone metrics snapshot that no real layout consumes. Only after the context is wired through all three classes can measured `TextPage.chapterPosition` be emitted.
- No production source or tests changed in 1633. Tests/Gradle/CI/APK not run; default WebView UI and original APK/data untouched. Non-zero page indexes remain unavailable.

## 1632 — Remove the unconsumed review-summary shortcut; retain the pinned geometry contract (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Rechecked the pinned call graph after 1630: `TextChapterLayout` obtains review counts and title/paragraph width reservations through `ChapterProvider.getReviewCount`, `hasReviewCountProvider` and the provider's review-column geometry. Calling `JsSourceReview.getReviewSummaryAwait` directly in the model resolver did not populate that provider and was not consumed by the pinned layout algorithm.
- Removed that unconnected summary fetch/property rather than retaining duplicate, unused review state. The real Book/BookChapter/BookSource/ProcessedBookContent bridge remains unchanged. Review geometry must be migrated with the actual ChapterProvider per-layout provider contract, not approximated from a side API.
- Updated the model bridge contract test accordingly. Test NOT EXECUTED.
- No page producer or measured offsets are claimed. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

## 1631 — Add a side-effect-free cached image-dimension resolver (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Pinned upstream `ImageProvider.getImageSize` calls `cacheImage`, which can invoke `BookHelp.saveImage` and persist a downloaded image during layout. Added `LegadoCachedImageDimensions.readExisting`: it measures only an already-existing book image file using the upstream bitmap/SVG dimension readers; missing files return null without downloading or writing.
- The future page producer must treat a missing dimension as unresolved and keep its measured-offset table incomplete; it must not substitute a guessed image size or silently trigger the content cache.
- Added a source-contract regression that rejects the upstream cache/download/write path. Test NOT EXECUTED.
- This supplies only the read-only dimension primitive. It is not yet connected to TextChapterLayout, does not handle uncached remote/local-archive images, and does not produce page offsets. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

## 1630 — Snapshot source review counts and keys per real chapter layout (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Extended the real-model resolver to call the pinned `JsSourceReview.getReviewSummaryAwait(source, book, chapter)` using the exact resolved BookSource/Book/BookChapter. The result is copied into an immutable chapter-scoped `LegadoPageLayoutReviewSnapshot` (paragraph counts and stable keys), rather than installed into process-wide `ChapterProvider` review callbacks.
- Unsupported review returns null according to the pinned source capability path; execution/cancellation errors are not silently converted into an empty review result.
- Extended the model-bridge source contract to require this exact chapter-scoped review snapshot. Test NOT EXECUTED.
- This captures the review inputs only; the pinned geometry calculation and rendering columns are not yet migrated or isolated, and measured page offsets remain unavailable. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

## 1629 — Add an identity-checked bridge to the real pinned pagination models (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added `LegadoPageLayoutModels.resolve`, which loads the real `BookSource` through the single `SourceHelp` source owner and the real persisted `Book`/`BookChapter` through the existing Room model store. It carries the exact immutable `ProcessedBookContent` snapshot; it does not reconstruct models from UI strings or config DTOs.
- Resolution fails closed on missing/ambiguous chapters, volume rows, missing models, and source/book/chapter identity mismatches; work runs on IO and coroutine cancellation propagates.
- Added a source-contract regression for the four-model bridge. Test NOT EXECUTED.
- Boundary: this creates the verified real-model input bundle only. It is not yet called by a page-layout producer, does not snapshot geometry/review widths, does not isolate ChapterProvider, and does not produce measured TextPage offsets. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

## 1628 — Preserve BookContent in the live SourceChapterActivity snapshot producer (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Follow-up inspection found the active Activity's `readAloudSnapshot()` reconstructs a new snapshot from its own fields and had not copied the session's processed BookContent. The host registry therefore preferred this incomplete Activity snapshot over the complete retained-session snapshot and could overwrite the 1626 metadata.
- Added an Activity-owned immutable `currentChapterBookContent` field, populated from each successful `ChapterContent` render and copied into the live reader snapshot. Failed chapter loads leave the currently displayed chapter metadata intact.
- Extended the existing SourceChapterActivity host contract test to require both the render assignment and snapshot handoff. Test NOT EXECUTED.
- This closes the live WebView host's BookContent handoff only. It does not introduce upstream page layout, change default WebView UI, or enable non-zero page indexes. No Gradle, CI, APK, workflow, server or original-app/data action.

## 1627 — Close deep-copy propagation for processed reader snapshots (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Post-1626 review found one missed registry branch: `currentState()` stored a shallow snapshot copy and returned the host snapshot directly, so processed BookContent metadata could escape the defensive-copy boundary. The same issue applied to retained-session snapshot reads.
- Added one `ReadAloudReaderSnapshot.immutableCopy()` boundary covering paragraph/image lists, measured-page offsets and nested `ProcessedBookContent` lists. Host attach/detach/current-state/progress paths and session update/read/load paths now use it consistently.
- Extended host-registry regression sources to assert BookContent survives both attached and detached snapshot paths. Tests NOT EXECUTED.
- This is a defensive handoff correction only; no upstream pagination classes or measured page offsets have been migrated. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action. Continue with the pinned layout/model bridge.

## 1626 — Preserve processed BookContent across retained reader sessions (SOURCE UPDATED, PAGINATION CORE OPEN)

- 日期：2026-12-18。
- Corrected a handoff gap: `ChapterContent` already carried the complete platform-neutral `ProcessedBookContent` snapshot, but `ReadAloudReaderSession` flattened it to text/paragraphs and discarded same-title state, effective replacement-rule snapshots, title length and display title.
- Added defensive-copy semantics for `ProcessedBookContent` and carried it into `ReadAloudReaderSnapshot`. Host-registry and retained-session snapshot copies now preserve the nested lists without sharing caller-owned mutable list instances.
- Added a focused retained-session regression source covering the complete metadata handoff. Test source has NOT BEEN EXECUTED.
- This closes only the processed-content DTO handoff; it does not synthesize or claim real upstream `Book`/`BookChapter`/`BookSource` model availability in the layout worker. The pinned pagination core, immutable per-layout metrics/review geometry, side-effect-free image sizing and measured `TextPage.chapterPosition` producer remain open. Default WebView UI unchanged.
- No Gradle, CI, APK, workflow, server, original APK or original-data action. Continue from 1626.

## 1625 — Persist Legado models and close the single-owner BookContent pipeline (IN PROGRESS; PAGINATION CORE OPEN)

- 日期：2026-12-18。
- Both TOC parser paths retain the real parent `bookUrl` and each page's `finalUrl`; `BookDetail.kind/wordCount` and the pinned `AppConfig.tocCountWords` behavior are retained.
- A successful detail + complete non-empty TOC is committed through the existing lossless `replaceBookAndChaptersBlocking` transaction. Existing read progress/configuration, group/custom cover, matching chapter word-count/variable/image metadata and unknown raw JSON are retained; chapter metadata preservation follows the pinned `tocCountWords` gate. Failed detail/TOC loads never replace persisted data.
- The parsed `BookChapter` object flows through `ReadingEngine.chapterContent(..., chapter)`, `SourceChapterContentService`, reader navigation and `ReadAloudReaderSession`. Initial reader entry resolves the real chapter from same-source Room data, falling back to the exact live TOC entry; the production source engine rejects URL-only requests. Per-chapter `baseUrl` reaches replacement context.
- Production now uses the pinned Android `ContentProcessor.getContent` as the sole title/body transformation owner. It resolves real persisted `Book`/`BookChapter`, refreshes the shared DAO-backed rule catalog, respects per-book replace/re-segment/chinese settings, and keeps the separate reader heading from being duplicated in body text. The prior parallel `CatalogLegadoBookTextReplacement` path is no longer injected into production.
- `ChapterContent` carries the `BookContent` snapshot (paragraphs, same-title result, effective rules, title length and display title). The bounded AtomicFile cache now retains parsed raw body, raw image anchors and the processed snapshot; fresh cache hits re-run current BookContent rules. Invisible private-use markers recover exact image offsets after paragraph processing; missing/changed markers fail closed rather than estimating offsets.
- Added parser, persistence, chapter-model, BookContent marker/cache and production-wiring regression sources. Tests NOT EXECUTED; static source review only. No Gradle, CI, APK, workflow, server, original APK or original-data action.
- Pinned `ReviewRuleParser` and `JsSourceReview` are now present with their upstream unit-test suites; they are prerequisites for a per-chapter immutable review snapshot, but are not yet wired into page layout.
- NOT CLOSED: port/isolate the pinned pagination core; give each layout immutable paints/font metrics/geometry/review snapshots; replace global `ChapterProvider` state; isolate image-size resolution from persistent cache side effects; produce true offsets from `TextPage.chapterPosition` and connect the existing 1622 consumer. No completion claim.
## 1624 — Audit the concrete headless-layout context and reader-model bridge (AUDIT COMPLETE, CORE PORT REQUIRED)

- 日期：2026-12-18。
- Rechecked the exact pinned reader tree against current `main`. The app already contains `ReadBookConfig`, the upstream `Book`/`BookChapter`/`BookSource` models and `BookContent`, but it does not contain the pinned `ChapterProvider`, `TextChapterLayout`, `TextChapter`, `TextPage`, `TextLine`, `ImageProvider`, `ReadBook` or `JsSourceReview` implementation. Therefore a style snapshot cannot be extracted from an existing app-side page-layout provider; the minimum layout core and its context boundary must first be ported/refactored.
- The pinned `ChapterProvider.upStyle()` creates typefaces, paints, font metrics, indent width and line/title spacing from `ReadBookConfig`; `upLayout()` derives double-page mode and visible geometry from real view dimensions, `AppConfig`, page animation and configured paddings. `upViewSize()` mutates that process-wide singleton and can post `EventBus.UP_CONFIG`. Copying `ReadBookConfig.Config` alone is not a complete metric/geometry snapshot, and calling these singleton methods from a headless job is not safe.
- Pinned `TextPage` and `TextLine` continue reading the global provider/config while positioning/measuring lines; their drawing-only code also reads global paints and rendering preferences. The isolated path must pass a per-layout context through line/page construction and keep render-only behavior out of the measurement path without changing pinned line breaking.
- The active `SourceChapterActivity` (nested in `SourceBookActivity.kt`) and `ReadAloudReaderSession` currently retain the engine plus Badcat `BookChapter`/`ChapterContent` DTOs, not the upstream `Book`, `BookChapter`, `BookSource` and `BookContent` objects expected by the pinned layout. The engine source DTO carries raw source JSON, which is a possible exact source bridge, but there is no current reader-side mapper; flattened `ChapterContent.text` also does not preserve all `BookContent` title/replacement metadata. Do not synthesize missing source or chapter fields.
- Chapter review counts/keys and calculated widths are chapter-scoped layout inputs; omitting them changes line wrapping. The current tree has no pinned `JsSourceReview` provider to snapshot. Likewise, pinned `ImageProvider.getImageSize()` calls `cacheImage()`, so the headless producer needs an explicit source-aware, non-persisting image-size path rather than `saveChapterData=false`.
- No production code or test source changed: adding a config-only snapshot or no-op recorder now would be unconsumed scaffolding and would not isolate pagination. The 1622 measured-offset consumer remains wired, but no real producer exists; non-zero page indexes remain rejected. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: port the minimum pinned layout core together with an explicit engine-to-upstream model bridge; replace global `ChapterProvider` reads with immutable per-layout paint/metric/geometry and chapter-review snapshots; add a source-aware image-size resolver that cannot persist images; then generate page starts from actual `TextPage.chapterPosition` values and connect the existing offset table. Preserve the default WebView UI and exact pinned pagination semantics.

## 1623 — Audit the non-visual page-layout dependency boundary (AUDIT COMPLETE, CONTEXT EXTRACTION OPEN)

- 日期：2026-12-18。
- Confirmed that a no-op `CanvasRecorder` is technically possible because the pinned recorder contract is a small interface, but this alone does not isolate pagination: `TextPage` and `TextLine` still read global `ChapterProvider` paints, dimensions and `ReadBookConfig` fields while constructing lines and measuring text.
- `TextChapterLayout` directly reads global state for padding, paints/font metrics, view dimensions, double-page mode, indent width, title/paragraph spacing, punctuation mode, title alignment, review widths and source context. It also calls global review-column mutation helpers when pages complete.
- Image sizing is not read-only in the pinned implementation: `ImageProvider.getImageSize()` calls `cacheImage()`, which may call `BookHelp.saveImage()` and persist a downloaded image. Passing `saveChapterData=false` to `TextChapterLayout` suppresses the separate chapter-image save job, but does not suppress these per-image cache writes. Therefore it is not a safe read-only page-offset mode.
- Review support is layout-affecting, not merely decorative: source review capability and chapter-scoped review counts reserve title/paragraph widths and can add review columns. Dropping review widths would change line breaks and therefore page-start offsets.
- The current `BookContent` model carries only title-removal state, text list, replacement rules and title metadata. The current reader host is an engine-backed WebView/RecyclerView snapshot, not an upstream `Book`/`BookChapter`/source-aware layout context. A correct producer must explicitly bridge the current chapter/source into the pinned model and preserve image dimensions and review geometry.
- No production code or test source changed in this audit. 1622's measured-offset contract is wired to the consumer, but no producer exists; non-zero page playback remains unavailable. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: extract an immutable per-layout style/geometry snapshot from `ChapterProvider` and `ReadBookConfig`; introduce a source-aware image-dimension resolver that can distinguish existing cached dimensions from required network fetches without silently changing pagination; snapshot chapter review widths before layout; then inject a no-op recorder into the layout-only path. Preserve the pinned line-breaking algorithm exactly.

## 1622 — Add a typed measured-page-offset contract to the retained read-aloud path (SOURCE UPDATED, PRODUCER OPEN)

- 日期：2026-12-18。
- Added immutable `ReadAloudPageOffsetTable` to the reader snapshot contract. It accepts only non-empty measured chapter UTF-16 offsets beginning at zero, strictly increasing and bounded by the exact chapter length; it defensively copies the supplied list and records whether layout is complete.
- The READ_ALOUD_PLAY resolver now follows pinned `TextPage.chapterPosition + startPos` semantics for non-zero page indexes only when the supplied table is complete and matches the current chapter length. Negative indexes, incomplete/mismatched tables and out-of-range pages fail closed; page zero retains the existing whole-chapter UTF-16 behavior.
- The retained session and weak-host snapshot copies preserve a defensive copy of the offset table. The current WebView/RecyclerView host still supplies no measured table, so it cannot unlock non-zero page playback. No page lengths are estimated and no UI changes.
- Added focused test source for valid page starts, page-local startPos, incomplete/mismatched tables, invalid measurements, negative indexes and chapter-bound clamping. Tests NOT EXECUTED; no Gradle, CI, APK, workflow, server or original-app/data action.
- Remaining: produce this table from the pinned TextChapterLayout's actual TextPage.chapterPosition values using isolated per-layout metrics and no shared ChapterProvider/rendering side effects. This is a contract/consumer step only; page-layout migration remains OPEN.

## 1621 — Prove the pinned page-layout path cannot run against shared reader globals (AUDIT COMPLETE, ISOLATION OPEN)

- 日期：2026-12-18。
- Inspected the exact pinned implementations rather than introducing a speculative adapter. `TextChapterLayout` is 1,827 lines and directly reads `ChapterProvider` global layout metrics/paints in 36 places and `ReadBookConfig` in 12 places; it also reaches `AppConfig`, `ReadBook`, `ImageProvider`, `JsSourceReview`, `appDb` and `BookHelp`. `TextPage` and `TextLine` also read the same global provider/config and allocate/use canvas-recording and drawing objects.
- `ChapterProvider` is a process-wide mutable object. Its style/layout/size paths replace shared paints, dimensions, metrics and review-provider state; `upViewSize` can post `EventBus.UP_CONFIG`. `TextChapterLayout` starts asynchronous IO work, may save source images, resolves image dimensions, refreshes global review columns, and owns a cancellable page channel. A background call would therefore share state and side effects with other readers, not merely calculate offsets.
- A synchronized wrapper is insufficient: ordinary reader code does not acquire that wrapper, and the upstream singleton exposes shared mutable fields. Calling `upStyle`/`upViewSize` or constructing the pinned layout in the current WebView reader could alter live reader state. Do not do so.
- No production code or test source changed. The page-zero path remains valid; non-zero page indexes remain rejected until an isolated, real page layout exists. Static source review only; tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: extract a per-layout immutable configuration/metrics context from `ChapterProvider`, then decouple page/line construction from canvas recording and live review/UI side effects while preserving the pinned pagination algorithm. Only after source-aware image dimensions, title/review widths, cancellation and exact page-start fixtures are covered may measured offsets be connected to the retained read-aloud service.

## 1620 — Audit the pinned TextChapter page-offset dependency closure (AUDIT COMPLETE, MIGRATION OPEN)

- 日期：2026-12-18。
- Confirmed the pinned `READ_ALOUD_PLAY` contract: `BaseReadAloudService.newReadAloud()` resolves the chapter start as `TextChapter.getReadLength(pageIndex) + startPos`; `getReadLength()` returns the selected `TextPage.chapterPosition`. Page indexes are therefore generated by actual `TextChapterLayout` output, not by a fixed character count or a RecyclerView row number.
- Compared the pinned reader tree at `330e606c4d57e08adc056ff8ab7a4132c784da9` with current main: 49 upstream files exist under the page/paragraph reader packages; only 2 are present in the current corresponding package paths (47 missing). The selected core layout files (`TextChapterLayout`, `ChapterProvider`, `TextLine`, `TextPage`, column types) also import 64 project symbols not resolved by the current tree-path check, including `BookContent`, `ReadBookConfig`, image/review helpers, text metrics, drawing and canvas-recording support.
- The existing `SourceChapterActivity` uses WebView plus an optional RecyclerView and retains whole-chapter UTF-16 coordinates. It has no `TextChapter`/`TextPage` instances or measured page-start table. Treating RecyclerView row indexes, WebView scroll fractions, or estimated character lengths as pinned page indexes would be incorrect.
- No production code or test source changed in this audit. The existing page-zero path remains valid; non-zero page indexes remain explicitly rejected rather than mapped to a guessed offset. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next implementation: port the minimum pinned `BookContent -> TextChapterLayout -> TextChapter/TextPage.chapterPosition` layout path as a non-visual page-offset provider, close its exact config/image/text-metric dependencies and isolate its global `ChapterProvider` state/lifecycle. Feed its measured offsets into the existing retained read-aloud service without replacing the default WebView UI. Add fixture coverage for page starts, page-local `startPos`, incomplete layout and cancellation before enabling non-zero page indexes.

## 1619 — Complete paragraph-list accessibility actions and end-of-list coordination (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added the pinned paragraph text accessibility action as a separate “阅读操作” action routed to the existing reader-tools menu; normal text selection remains available and is not intercepted. Image rows retain their accessible descriptions and click behavior.
- Added the upstream trailing-space behavior to the optional RecyclerView: the final row can be positioned at the top of the viewport, and item decorations are recalculated when either the list viewport or the final row's measured height changes (including image load).
- Together with 1618, accessibility scroll actions detach speech follow and inactive WebView/list descendants are hidden while switching modes. The default WebView reader and its UI remain unchanged.
- Added reader-host and adapter source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: a truthful page-offset table for non-zero READ_ALOUD_PLAY pageIndex and upstream TextChapter page-based progress; current WebView/RecyclerView reader has no pinned paged TextChapter layout. Third-category completion is not claimed.

## 1618 — Map paragraph-list indexes to canonical chapter positions and coordinate accessibility scrolling (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Added one canonical UTF-16 position/index mapper for text and image rows. Image rows retain their source chapter offset but no longer inflate progress percentages or distort seek-bar targets; bookmark and viewport snapshots also persist a canonical UTF-16 fallback alongside stable item IDs.
- Paragraph-mode seek now resolves the requested chapter position to the containing text/image row; displayed progress follows the top row's chapter offset instead of the RecyclerView row count.
- Matched the pinned ParagraphReadView accessibility scroll contract: accessibility scroll-forward/backward/up/down actions detach read-aloud follow and invalidate stale user-scroll state. Switching between the optional list and WebView explicitly hides the inactive view's accessibility descendants.
- Added pure position-mapping regressions and reader-host source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: the current reader is continuous WebView/RecyclerView content, not the pinned TextChapter paged layout. Non-zero READ_ALOUD_PLAY pageIndex therefore still has no truthful page-offset table; accessibility focus transfer between modes and upstream TextChapter page-based progress remain open. Third-category completion is not claimed.

## 1617 — Restore the pinned SourceLoginJsExtensions image-click host (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added the pinned SourceLoginJsExtensions Java host over the existing RssJsExtensions; image-click scripts now receive this host as java, while the real persisted BookSource, Book, BookChapter and original result remain bound by source.evalJS.
- The reader now uses FragmentActivity so the existing lifecycle and support-Dialog APIs are available without switching to an AppCompat theme or changing the reader layout. RssJsExtensions accepts an explicit current-reader Book/BookChapter provider and retains its original global ReadBook/AudioPlay/VideoPlay fallback for existing callers.
- Migrated the pinned login callbacks, copy, browser and HTTP-TTS cache helpers. Cache clearing stops the current Badcat playback service before deleting its existing cacheDir/httpTTS files; it does not call the upstream-only upReadAloudClass() API.
- Added focused source-contract regression coverage for the host binding and reader-context provider. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: optional paragraph reader exact page/index mapping and full accessibility/view coordination. Third-category completion is not claimed.

## 文档同步记录 — 2026-12-18

- 修正 `docs/LEGADO-CORE-QUICK-START.md` 内部基线与唯一下一步：统一到最新第三类实现记录 1616；清除过期的 1586 基线和 1594 待办。
- 复核 `03-LEGADO-RUNTIME-INDEX.md`、本清单和 `03-LEGADO-CI-SUMMARY.md`，三者原已正确反映 1616，因此不重复添加实现记录或冗长 CI 历史。
- 本次仅同步文档；未改生产代码、测试或 workflow，未运行 Gradle/CI、未构建 APK。所有 1616 回归测试仍为 NOT EXECUTED；第三阶段未宣告完成。

## 1616 — Execute source image click scripts in the pinned reader context (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Retained the original image `src` expression, including its comma-plus-JSON options suffix, separately from the resolved display URL. This preserves the upstream `result` binding without reconstructing or normalizing source text.
- Optional paragraph image taps with a `click` option now load the persisted BookSource, Book and current BookChapter, then invoke the already factory-installed `RhinoSourceScriptRuntime` BaseSource evaluator with native `book`, `chapter` and original `result` bindings. It reuses the existing source-scoped execution/cache locks and shared jsLib scope; no parallel Rhino engine is created. Taps without a click script still open the zoomable image preview.
- Reader lifecycle fences reject stale chapter/source context, cancel a previous click job when superseded, and cancel on Activity teardown. The default WebView UI is unchanged.
- Added parser metadata and reader-host contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Compatibility boundary: the current app's BaseSource evaluator binds `java` to the actual BaseSource object (which implements the JsExtensions contract); pinned legacy ReadBookActivity used its Activity-backed `SourceLoginJsExtensions` wrapper. Activity-only helper behavior is therefore not claimed as exact parity and must be closed separately. Runtime execution has not been validated.

## 1615 — Preserve pinned image URL options and click-script metadata (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned `ReadBookActivity.oldClickImg` and `AnalyzeUrl.paramPattern` behavior. Chapter image parsing now separates the URL from the upstream comma-plus-JSON option suffix, resolves only the actual image URL, and retains the optional `click` script on `ChapterImageAnchor`.
- In the opt-in paragraph reader, images without a click script continue to open the existing zoomable preview. Images with a source click script no longer incorrectly open the preview; the UI reports that the script execution bridge is not yet connected. This is an explicit partial compatibility boundary, not a claim that the script executes. Default WebView reading UI is unchanged.
- Added a parser regression for URL-option separation and click-script retention. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: connect the pinned source.evalJS lifecycle with the exact `java`/`book`/`chapter`/`result` bindings and cancellation/lifecycle fencing before claiming click-script execution. Exact page/index mapping and complete accessibility/view coordination also remain open.

## 1614 — Add zoomable preview for paragraph image rows (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned upstream ParagraphReadView image-row callback and PhotoView behavior. The optional paragraph adapter now exposes an image-row click callback; SourceChapterActivity opens the existing Legado PhotoView in a full-screen dialog. PhotoView retains its pinch/double-tap zoom and single-tap close interaction.
- Preview image requests reuse the existing Glide loader with OkHttpModelLoader.sourceOriginOption set to the current source ID; dismissing the dialog clears the image request. The feature remains inside the opt-in paragraph reader and does not change the default WebView UI.
- Added a source-contract regression for adapter click routing, PhotoView use, source-origin propagation and request cleanup. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: ChapterImageAnchor now retains upstream imageClick JS metadata, but source-defined click scripts are not yet executed in this optional list; the pinned source.evalJS context bridge remains open. Exact page/index mapping and complete accessibility/view coordination also remain open. Third-category completion is not claimed.

## 1613 — Preserve viewport handoff across mixed text/image rows (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Mixed image rows can split one legacy WebView paragraph ID into multiple UTF-16 text rows. The paragraph adapter now resolves the legacy `p:start:end` viewport ID to the first overlapping text row, preserving the existing entry/bookmark restoration path.
- When the first visible list row is an image, leaving paragraph mode now maps its viewport to the nearest adjacent text row before restoring the WebView. Reader teardown detaches the adapter so its attached Glide image requests are cleared. This avoids leaving stale image requests or losing the viewport solely because the anchor row has no matching WebView paragraph node.
- Added source-contract assertions for viewport ID resolution and adapter teardown. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: this closes the mixed-row viewport handoff and request teardown source paths; exact upstream page/index mapping, image zoom/click behavior and full accessibility coordination remain open. Third-category completion is not claimed.

## 1612 — Render source-aware image rows in the optional paragraph reader (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned upstream ParagraphReadView/ParagraphItems image-row contract with the current chapter image-anchor model. The optional paragraph adapter now builds one ordered text/image row sequence from UTF-16 image offsets, splitting text rows around inline images and retaining image order at shared offsets and paragraph boundaries.
- Image rows use the existing shared Glide URL loader with the current source ID as sourceOrigin, so requests retain the app's source-aware HTTP/header/cookie path instead of issuing raw independent image requests. Recycled/detached image rows clear Glide requests. Speech highlighting continues to target only text rows using their canonical UTF-16 ranges; viewport/bookmark identity also accepts stable image anchor IDs.
- Complete image-anchor chapters may now use the opt-in paragraph list; incomplete image metadata still falls back to the original WebView. The default WebView reader and its UI remain unchanged.
- Added focused builder regressions for inline UTF-16 splitting, same-offset image order, paragraph-start and trailing images, plus activation-predicate coverage. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: image rows and source-aware loading are source-connected but not runtime-verified; full-screen image zoom/click behavior, exact upstream page/index mapping and full accessibility/view coordination remain open. Third-category completion is not claimed.

## 1611 — Defer paragraph-mode activation until chapter content is ready (FIXED IN SOURCE, TEST NOT RUN)

- 日期：2026-12-18。
- Review of task 1610 found an ordering defect: the reader called applyParagraphModePreference during Activity creation, before the initial chapter was loaded. Empty image-anchor state could therefore activate the text-only list prematurely; a later image-bearing chapter might remain hidden because paragraphModeActive was already true.
- Paragraph mode now refuses activation while chapter text is empty. The current chapter's optional mode is reevaluated after the matching WebView document finishes loading, when ChapterContent text and image-anchor completeness are available. Existing image-bearing/incomplete-image fallback remains fail-closed.
- Added regression coverage for content-readiness gating and source-contract assertions for the early-return and post-document reevaluation. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: closes activation-order regression; image rows/loading in the experimental list and full upstream page/index parity remain open. Third-category completion is not claimed.

## 1610 — Keep image-bearing chapters in the original WebView reader (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Audited the 1609 experimental text-only paragraph list against the existing ChapterContent image-anchor contract. The adapter has no image-row renderer or source-aware image loading lifecycle, so entering it for an image-bearing chapter silently omitted chapter images.
- Added a fail-closed compatibility predicate: paragraph-list mode is allowed only when image anchors are complete and the chapter has zero image anchors. Chapters with images or incomplete image metadata remain in the original WebView reader, with a concise status explanation; if the current experimental list was active, it is exited before hiding the WebView.
- The preference remains opt-in/default-off and is not rewritten. No Legado engine, image transport, default UI, layout, chapter data or original app/data behavior changed.
- Added focused predicate unit coverage and a SourceChapterActivity source-contract assertion. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or artifact action.
- Boundary: prevents silent image loss; full paragraph-mode image rows, image loading/zoom/accessibility and upstream page/index parity remain open. Third-category completion is not claimed.

## 1609 — Add removable experimental paragraph reading mode (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Added an opt-in `experimental_paragraph_read_mode` switch to the existing Reader Settings page. It defaults OFF. The same SourceChapterActivity now hosts a RecyclerView paragraph list beside the retained WebView and switches visibility in place; no separate Activity or default reader UI change.
- The experimental list is built from the existing stable UTF-16 `ReadAloudTextMap` ranges. It carries item-ID/viewport-offset restoration across WebView/list entry and exit, chapter changes and pause/resume; manual list scrolling detaches speech follow; paragraph-start events highlight and optionally follow the active item. Volume paging, seek progress and chapter bookmarks have list-mode paths.
- The feature is deliberately isolated behind one preference key and `ReaderParagraphAdapter.kt`, so it can be removed later without changing the Legado engine, retained read-aloud service/session or default WebView reader. The regression contract checks that the optional mode remains inside the existing Activity.
- This is an experimental text-only vertical list, not a claim of full pinned `ParagraphReadView` parity: embedded chapter images, upstream native page/index mapping, and the complete upstream view-coordination/accessibility contract remain open. Existing WebView remains the default and fallback.
- Added a focused source-contract regression. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: optional in-Activity paragraph presentation is source-connected; full upstream paragraph item/image/page semantics and third-category completion are not claimed.

## 1608 — Persist reader viewport by stable paragraph identity (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- The pinned ParagraphReadView viewport contract stores book URL, chapter URL, top paragraph item ID and pixel offset. The WebView reader previously persisted only absolute scrollY. The existing ReadAloudTextMap already generated stable `p:start:end` IDs, but neither HTML renderer exposed them as DOM attributes.
- Both normal and highlight-markup paragraph renderers now emit `data-read-aloud-id`. The existing reader captures the first visible paragraph plus its viewport-relative top offset, persists it alongside legacy scrollY, and restores by paragraph ID/offset after document load. Bookmarks retain their existing absolute-pixel behavior; missing/changed IDs fall back to legacy scrollY. No reader UI/layout or separate paragraph screen was added.
- The asynchronous item-ID restoration callback also refreshes the existing progress indicator after the final viewport position is known.
- Added focused viewport-snapshot parsing tests and source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: stable viewport persistence is source-connected; native paragraph-mode entry/exit, accessibility list behavior and page-index mapping remain open. Third-category completion is not claimed.

## 1607 — Coordinate manual reader viewport scrolling with speech follow (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned Legado `ParagraphScrollState` / `ParagraphReadView` behavior with the existing WebView reader. The upstream contract distinguishes manual user scrolling from programmatic viewport restoration, invalidates stale speech-follow requests when the user navigates, and rejects delayed positioning callbacks from superseded generations.
- Added the same scroll-state coordinator to the existing WebView host. Touch-drag, seek-bar and volume-page navigation detach speech follow; user scroll invalidates pending speech/restore work. Chapter/document replacement fences delayed highlight callbacks by document version and chapter URL. Speech progress still uses the existing UTF-16 WebView paragraph mapping; no native paragraph screen or UI/layout change was introduced.
- Added focused state-machine unit tests and source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: closes manual-scroll/programmatic-scroll/speech-follow arbitration only. Stable paragraph-item viewport persistence by item ID plus pixel offset, entry/exit switching, and non-zero page-index mapping remain open; third-category completion is not claimed.

## 1606 — Initialize the retained reader session in the reader Activity (FIXED, TEST NOT RUN)

- 日期：2026-12-18。
- Corrected the 1605 relocation: SourceChapterActivity now initializes its ReadAloudReaderSession immediately after creating the ReadingEngine and reading source/book identifiers, before ReadAloudReaderHostRegistry.attach. The misplaced detail-Activity reference remains removed. This prevents the reader's lateinit session from being accessed before initialization when the host registers.
- Added a source-contract regression checking the required order: engine creation < session initialization < host registration. The existing regression also ensures SourceBookActivity has no reader-session references. No UI/layout, WebView, book data, engine semantics, or original app/data changed.
- Tests NOT EXECUTED. No Gradle, CI, APK, workflow, or server action.
- Boundary: fixes reader-session initialization ordering only; the original paragraph-reader viewport/session, entry/exit controls and page-level paging semantics remain open.

## 1605 — Remove misplaced reader-session initialization from book detail (FIXED, TEST NOT RUN)

- 日期：2026-12-18。
- Removed an invalid paragraph read-aloud session assignment from the SourceBookActivity setup. The assignment referenced readAloudSessionId and readAloudSession, which are members of the later SourceChapterActivity class, and accessed the lateinit engine before its initialization. The actual reader-session initialization remains in SourceChapterActivity after its engine is created.
- Added a source-contract regression asserting that the book-detail Activity section does not reference reader-session state. No reader controls, layout, WebView document, UI, data, or upstream engine behavior changed.
- Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, or original-app/data action.
- Boundary: this closes only the misplaced initialization defect; it does not claim completion of the original paragraph-reader viewport/session or full ReadAloud parity.

## 1604 — Preserve detached paragraph chapter navigation semantics (PARTIAL)

- 日期：2026-12-18。
- Added a visible-reader chapter navigation request to the retained host contract. When paragraph playback is active and follow is attached, changeParagraphChapter continues moving the speech chapter through the retained service/session. When the service is absent, not in paragraph mode, or follow is detached, the command now falls back to the existing SourceChapterActivity chapter navigation path, which detaches speech follow and moves only the visible reader.
- Added host and facade/service contract regression assertions. Existing reader buttons, layout and WebView document remain unchanged. Tests NOT EXECUTED; no Gradle, CI, APK or server action.
- Boundary: original Legado paragraph-reader viewport and paragraph-mode preference/UI entry remain unsupported; this only closes the chapter-navigation fallback contract for the existing WebView reader.

## 1603 — Make attached reader-host chapter requests cancellable (PARTIAL)

- 日期：2026-12-18。
- Extended the retained reader-host contract with a cancellation hook. SourceChapterActivity now assigns a generation to each read-aloud chapter request, checks it before starting and before rendering worker results, and invalidates it on cancellation/teardown. A stale completion can no longer overwrite a newer chapter or deliver an obsolete callback.
- ReadAloudPlaybackService retains the active host request owner and cancels it when a paragraph chapter transition is superseded, explicitly cancelled, a new session starts, or the service is destroyed. Detached session loads continue to use the cancellable Job path added in 1602. Existing reader controls/layout are unchanged.
- Added reader-host and service contract assertions plus a host cancellation regression. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: cancellation invalidates host completion/rendering but does not interrupt an already-running synchronous engine call on the Activity's single-thread executor; upstream paragraph-reader viewport and detached manual-navigation fallback remain open.

## 1602 — Fence and cancel paragraph chapter transitions (PARTIAL)

- 日期：2026-12-18。
- Added explicit paragraph-chapter waiting state and a retained Job for detached-session chapter loading. Starting a new chapter transition cancels the previous detached load; results are accepted only for the current playback generation, and paragraph-mode results additionally require the service to still be waiting for that chapter. Preparing the accepted snapshot clears the waiting state.
- Added a facade/service cancellation entry matching the pinned cancelParagraphChapterPlayback lifecycle: it invalidates the generation, cancels the retained detached load, stops current TTS/HTTP playback, clears transient paragraph announcement state and leaves playback paused. Service teardown also cancels the chapter job. Existing follow-attached host callbacks remain generation-fenced even though the Activity host does not expose a cancellable request handle.
- Added focused generation/wait-state unit regression sources and service/facade contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: upstream's ReadBook-owned paragraph viewport, detached manual-navigation fallback and complete page/session transition behavior remain unsupported by the WebView host; no UI was added and third-category completion is not claimed.

## 1601 — Connect paragraph-item playback commands to the retained reader session (PARTIAL)

- 日期：2026-12-18。
- Added the pinned paragraph-play and paragraph-chapter command entry points to the existing typed ReadAloud facade and the single foreground playback service. Commands carry the retained session ID, canonical UTF-16 position, optional stable paragraph item ID, requested play state and preserve-playback-state flag; stale/mismatched session commands are rejected.
- Paragraph start resolves the requested stable item ID before falling back to the canonical chapter offset, then enters the same existing TTS/HTTP-TTS queue, cache, progress and EventBus lifecycle. Paragraph chapter navigation is accepted only while paragraph mode is active and follow is attached. No second service, reader screen, UI control or layout change was introduced.
- Added focused queue-index and facade/service contract regression sources. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI-layout redesign.
- Boundary: the original Legado paragraph-reader viewport/session, visible paragraph-mode preference switching, paused viewport restore, and non-zero paginated page mapping remain unsupported by the current WebView host; this entry point does not claim full paragraph-reader UI parity.

## 1600 — Connect reader-side paragraph speech events and transient WebView highlight (PARTIAL)

- 日期：2026-12-18。
- The existing SourceChapterActivity now subscribes to paragraph-start, paragraph-stop, playback-stop and follow-detached events. Each subscription is closed during Activity teardown; callbacks are book/session/chapter filtered before touching the current reader.
- Paragraph start events select the matching WebView paragraph by its canonical UTF-16 chapter offset. The existing syncReadAloudProgress path now applies the same active paragraph marker while scrolling to speech progress. Playback stop, matching paragraph stop and follow detach clear the marker.
- Added a subtle transient CSS state to the existing reader paragraph style; it does not add controls, alter layout or replace user CSS profiles. No pagination or paragraph-reader screen was introduced.
- Extended reader-host contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI-layout redesign.
- Boundary: reader-side TTS_PROGRESS still uses the existing host progress bridge rather than a separate EventBus observer; paragraph-reader entry/exit and page-level paging/follow semantics remain open.

## 1599 — Connect READ_ALOUD_PLAY EventBus entry to retained-session playback (PARTIAL)

- 日期：2026-12-18。
- Added the pinned READ_ALOUD_PLAY Bundle producer (play, pageIndex, startPos) to ReadAloud.playByEventBus.
- The active playback service now subscribes once per service instance, dispatches events on its main thread, routes valid requests through the retained reader session, and closes the AutoCloseable subscription during teardown. play=false prepares the selected position without automatically resuming playback.
- The current Badcat reader stores whole-chapter UTF-16 offsets but has no page-offset table. Page zero is mapped directly to the chapter offset; non-zero page indexes are explicitly rejected rather than silently producing a wrong location. The event path is available only while the playback service is active, matching the upstream observer lifecycle.
- Added regression source for page-zero clamping and unsupported page rejection, plus facade contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: non-zero page mapping, reader-side progress/highlight subscribers, paragraph-reader entry/exit and full page-level follow remain open. Third-category ReadAloud work remains PARTIAL.

## 1598 — Restore read-aloud playback/progress and paragraph lifecycle EventBus signals (PARTIAL)

- 日期：2026-12-18。
- Matched pinned BaseReadAloudService event contracts: ALOUD_STATE now emits Status.PLAY, Status.PAUSE, and Status.STOP; TTS_PROGRESS emits the bounded UTF-16 speech offset; paragraph start/stop events carry the upstream ParagraphTtsStart and ParagraphTtsStopped payload shapes.
- Exposed the current speech chapter index and chapter UTF-16 start through the ReadAloud facade; values track snapshot changes and progress, and reset when the active service stops.
- Corrected the existing playback-service contract test to assert the exact-index chapter load introduced in 1597 rather than the superseded loadNext/loadPrevious calls.
- Added source-contract assertions for playback state, progress, paragraph lifecycle events, and facade cursor fields. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: event producers and payload contracts are source-connected, but no reader-side subscriber/highlight renderer is wired to these events yet; full upstream playByEventBus, paragraph-reader entry/exit and page-level follow/highlight behavior remain open.

## 1597 — Add next-chapter HTTP TTS prefetch and ReadAloud follow-state parity (PARTIAL)

- 日期：2026-12-18。
- Added a serialized, non-mutating ReadAloudReaderSession.prefetchChapter(index) path. It reuses the retained ReadingEngine and TOC, shares the chapter-load mutex, and returns an immutable next-chapter snapshot without replacing the current speech/reader cursor.
- HTTP TTS now speculatively prepares the first ten readable speech items of the next chapter into the existing atomic cache. The job is generation-fenced, cancellable with the existing prefetch lifecycle, opportunistic on failure, and runs for streaming and non-streaming HTTP TTS playback.
- Connected upstream follow semantics to the existing SpeechFollowState: start/stop restores follow; manual chapter navigation detaches it; READ_ALOUD_FOLLOW is posted on state changes; the typed ReadAloud facade exposes follow state and detach/restore controls. Detached speech progress no longer scrolls the visible reader.
- Chapter advancement now uses the speech snapshot's exact chapter index. When follow is detached, it loads the next speech chapter through the retained session rather than incorrectly advancing from the manually navigated visible chapter. When following, it requests that exact chapter index through the active reader host.
- Added regression sources for non-mutating chapter prefetch, detached progress, follow facade and host/service wiring. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: prefetch timing/benefit and TTS provider concurrency are not runtime-verified; upstream page-level follow/highlight and paragraph-mode lifecycle/EventBus events are not fully reproduced. This does not claim full ReadAloud/HttpReadAloudService parity.

## 1596 — Match HTTP TTS retry, silent fallback and empty streaming-queue completion (PARTIAL)

- 日期：2026-12-18。
- Matched pinned HttpReadAloudService.getSpeakStream: consecutive network timeout/connection errors retry until the shared counter exceeds five; other download/provider errors use the upstream silent MP3 fallback until that same threshold; a successful audio response resets the counter.
- ScriptException and Rhino WrappedException propagate instead of being converted to silence. Both cached-file preparation and Media3 streaming use the same response-owning stream/error policy; cancellation still closes the active response. The fallback uses the repository's existing R.raw.silent_sound.
- Closed the 1595 empty-playlist edge: if a streaming producer finishes without adding any speech/pause media item (for example, all speech chunks are blank), the retained session advances instead of waiting forever for STATE_ENDED.
- Added focused policy regression cases for network retry limit, non-network silent fallback, threshold failure and success reset, plus service contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: actual provider playback, streaming body-read failures after a stream is handed to Media3, cross-chapter speculative prefetch and full upstream ReadAloud follow/EventBus parity remain unverified. This is not full HttpReadAloudService parity.

## 1595 — Connect HTTP TTS streaming to the retained-session ExoPlayer queue (PARTIAL)

- 日期：2026-12-18。
- Connected `HttpTtsStreamingMediaSourceFactory` to `ReadAloudPlaybackService` when `PreferKey.streamReadAloudAudio` is enabled; the existing non-streaming cached-file path remains the fallback when disabled.
- Added a bounded Media3 playlist producer and bounded Downloader channel. Player queue capacity includes speech and inserted pause items and is capped at 12; the producer waits for slots, the worker is cancellable, and completed playlist items are trimmed on media transitions.
- Added session/generation/index-fenced speech and pause media IDs. Media transitions synchronize speech index, pause state and UTF-16 paragraph-start progress. Queue completion advances the retained reader session to the next chapter; pause/resume retains the streaming playlist. Seek, chapter replacement, engine replacement and service teardown invalidate the queue and close the active downloader/cache owner.
- Added source-contract assertions for service connection, bounded queue, media transitions and cancellation. Tests NOT EXECUTED. No Gradle, CI, APK or server action; existing reader UI/layout unchanged.
- Boundary: runtime playback, real TTS provider behavior, retry/silent fallback parity, cross-chapter speculative prefetch and full upstream ReadAloud follow/EventBus parity remain unverified/open. This is not full `HttpReadAloudService` parity.

## 1594 — Migrate the HTTP TTS streaming DataSource/Downloader owners (PARTIAL)

- 日期：2026-12-18。
- Added a response-owning `HttpTtsSpeechEngine.openAudioStream`: it uses the same pinned `AnalyzeUrl` request, source headers/CookieStore, loginCheckJs and audio validation, and closes the OkHttp response when Media3 closes the supplied stream.
- Added `HttpTtsStreamingMediaSourceFactory` with Media3 `SimpleCache` (128 MiB LRU), `CacheDataSource`, `CacheDataSink`, existing `InputStreamDataSource`, `DefaultMediaSourceFactory` and `DefaultDownloaderFactory`. The upstream supplier opens audio only through `HttpTtsSpeechEngine`; no independent HTTP client/cookie owner is created.
- Added stable media IDs containing session ID, playback generation and paragraph index, plus source-contract tests for stream ownership, cache/downloader construction and ID fencing. Tests NOT EXECUTED.
- Boundary: streaming DataSource/Downloader factory is source-present but not yet connected to the active ExoPlayer playlist or bounded downloader worker. Do not mark streaming queue or full `HttpReadAloudService` complete. No UI changes. No Gradle, CI, APK or server action.

## 1593 — Add bounded, cancellable HTTP TTS paragraph-file prefetch (PARTIAL)

- 日期：2026-12-18。
- While the current HTTP TTS paragraph plays, the retained-session service now prefetches up to the next eleven paragraph audio files through the existing `HttpTtsSpeechEngine` and atomic cache (current item + at most eleven prefetched = 12-item bound).
- Added a pure prefetch-end calculation and regression cases for empty, short, full and out-of-range windows. Prefetch is opportunistic: errors do not interrupt the current paragraph; foreground playback retries a missing file on demand.
- Prefetch is generation-fenced and cancelled on pause, seek, chapter change, engine replacement and service teardown; stream cancellation closes the active response through the existing cancellable downloader. Added service integration contract assertions. Tests NOT EXECUTED.
- Boundary: this is bounded file prefetch, not the pinned Media3 streaming playlist/12-item player queue. Streaming DataSource/Downloader queue and full retry/fallback parity remain open. No reader UI changes. No Gradle, CI, APK or server action.

## 1592 — Migrate per-book/global HTTP and named system TTS engine selection

- 日期：2026-12-18。
- Reproduced pinned `ReadAloud.ttsEngine` precedence: a nonblank per-book `Book.ReadConfig.ttsEngine` overrides global `appTtsEngine`. Numeric values resolve through the existing `HttpTTSDao`; JSON `SelectItem<String>` values select the named Android system TTS engine; blank/invalid/missing HTTP IDs fall back to the default system engine.
- Deferred TextToSpeech construction until the reader session and engine choice are known. Added initialization-generation fencing so stale async callbacks from a replaced engine/session cannot start playback; switching to HTTP TTS shuts down system TTS, switching back releases ExoPlayer, and an unavailable named system engine falls back once to the platform default. Engine lookup failure safely falls back to default system TTS.
- Added pure engine-selection regression tests and expanded service integration contract coverage. Tests NOT EXECUTED. No Gradle, CI, APK or server action. Reader UI/layout unchanged.

## 1591 — Connect HTTP TTS audio preparation to the retained-session player (PARTIAL)

- 日期：2026-12-18。
- `ReadAloudPlaybackService` resolves HTTP TTS selection from persisted book `ReadConfig.ttsEngine` first, then global `appTtsEngine`; numeric IDs resolve through the existing `appDb.httpTTSDao`. Missing/invalid selection falls back to platform TextToSpeech.
- Connected `HttpTtsSpeechEngine.prepareAudio` to Media3 ExoPlayer within the same foreground service, MediaSession and retained `ReadAloudReaderSession`. It plays atomic cached/downloaded paragraph audio, maps paragraph-start progress to UTF-16 offsets, inserts pinned pause audio only between distinct paragraph items, and continues across chapters using the existing reader session.
- Pause/resume preserves a prepared ExoPlayer item; cancellation during download closes the active response stream, fences stale callbacks and restarts through the atomic cache path. Chapter/paragraph navigation clears the prior media item and request. ExoPlayer is released with the service. Added service integration contract regression source. Tests NOT EXECUTED.
- Boundary: this is non-streaming sequential HTTP TTS playback. Pinned streaming queue/prefetch, full retry/fallback/error parity, named system-TTS engine selection, complete ReadAloud follow/event-bus facade and reader UI entry point remain open. No UI layout changes. No Gradle, CI, APK or server action.

## 1590 — Migrate pinned HTTP TTS request, validation and atomic audio preparation (PARTIAL)

- 日期：2026-12-18。
- Added `HttpTtsSpeechEngine`: resolves speech text/rate through the existing `AnalyzeUrl` shared transport and `HttpTTS` source context, including source headers/CookieStore, source variable, login header and `loginCheckJs` response transformation.
- Validates returned content type, rejects text/JSON and empty audio, checks cancellation through the existing `checkedAudioStream` + `downloadCancellable` path, and publishes completed files through `HttpTtsFileCache`. Cache identity includes chapter, URL, rate, source variable, login header and exact speech text.
- Migrated pinned pause-duration normalization, paragraph/chapter pause predicates, 12-item queue capacity, and PCM silent-WAV generation. Added focused helper/provider contract regression sources. Tests NOT EXECUTED.
- Boundary: provider and cache preparation are implemented but not yet connected to ExoPlayer playback or per-book/global TTS engine selection. No claim of `HttpReadAloudService` completion; no reader UI changes. No Gradle, CI, APK or server action.

## 1589 — Add a typed ReadAloud control facade over the retained session (PARTIAL)

- 日期：2026-12-18。
- Added `io.legado.app.model.ReadAloud` as the single public control facade for the current Badcat playback session. Play requires an explicit retained session ID and UTF-16 start position; pause/resume/stop, previous/next paragraph, previous/next chapter and sleep-timer commands route to the existing `ReadAloudPlaybackService`.
- Added service-side main-thread dispatch methods and an `isRun` state view. Commands are rejected when no playback service is active; no orphan service or second reader/session is created.
- Added facade contract regression source. Tests NOT EXECUTED. This is the current-session control subset, not full pinned upstream facade parity: upstream engine selection/HTTP-TTS ownership, ReadBook follow-state, event-bus play entry and HttpReadAloudService integration remain open. No reader UI changes. No Gradle, CI, APK or server action.

## 1588 — Wire chapter-stop and sleep-timer state into foreground playback

- 日期：2026-12-18。
- Connected the pinned `ChapterStopTimer` policy to real playback lifecycle: natural chapter completion decrements the chapter-stop count; reaching zero stops the service before loading another chapter. Manual chapter navigation does not consume the count.
- Added minute timer initialization from the existing `ttsTimer` preference, bounded set/add timer operations, chapter-stop configuration, a cancellable minute loop, and pause-aware countdown (paused playback does not consume minutes; chapter-loading transitions do not accidentally pause the timer).
- Published `READ_ALOUD_DS` and `READ_ALOUD_CHAPTER_STOP` updates through the existing EventBus, reflected remaining time/count in the playback notification, and added an “延长定时” notification action plus service dispatch APIs for the upcoming ReadAloud facade.
- Timer job and ChapterStopTimer state are cleared on service teardown. Extended service contract regression assertions. Tests NOT EXECUTED; no Gradle, CI, APK or server action. Existing reader UI/layout unchanged.
- Remaining: migrate the upstream `ReadAloud` control facade, pinned `HttpReadAloudService`, playback lifecycle edge coverage, and reader UI entry point.

## 1587 — Migrate incoming-call pause/resume policy and live preference wiring

- 日期：2026-12-18。
- Matched the pinned `BaseReadAloudService` condition: phone-state monitoring is enabled only when both `ignoreAudioFocus` and `pauseReadAloudWhilePhoneCalls` are true. Changes to either default SharedPreferences key register/unregister the listener while the service is alive.
- Added runtime `READ_PHONE_STATE` permission handling and manifest declaration. The listener pauses only if playback was active when ringing began, resumes on `CALL_STATE_IDLE` only for that service-paused session, and leaves `CALL_STATE_OFFHOOK` unchanged. Permission denial or revocation fails closed; teardown unregisters listener/preferences and clears pending resume state.
- Extracted `ReadAloudCallPausePolicy` and added regression sources for ringing/idle, already-paused playback, OFFHOOK and reset; extended service/manifest contract assertions. Tests NOT EXECUTED.
- This closes the incoming-call preference/listener edge for the adapted playback service; it does not claim full `BaseReadAloudService` parity. ChapterStopTimer/sleep-timer lifecycle and notification/event wiring, upstream ReadAloud facade, HttpReadAloudService and reader UI entry point remain open. No UI layout changes. No Gradle, CI, APK or server action.

## 1586 — Migrate active-session headset and media-button routing

- 日期：2026-12-18。
- Added a dedicated `ReadAloudMediaButtonReceiver` and registered it for `ACTION_MEDIA_BUTTON`. The active playback service supplies the explicit mutable broadcast PendingIntent required for the system to attach the KeyEvent.
- Routes PLAY/PAUSE/PLAY_PAUSE/HEADSETHOOK/NEXT/PREVIOUS/STOP only to an already-running playback service; the receiver never starts an orphan foreground service when no read-aloud session exists.
- Honors the pinned `mediaButtonPerNext` preference: previous/next keys navigate chapters when enabled, otherwise they skip to the adjacent complete speech item using `ParagraphSpeechQueue.adjacentItemStart`, preserving multi-chunk paragraph identity. Chapter-boundary fallback uses the retained reader session.
- Added receiver/manifest/service contract assertions. Tests not executed; no Gradle, CI, APK or server action. No reader UI changes.
- Remaining BaseReadAloudService gaps include phone-call state handling/preferences, ChapterStopTimer and sleep-timer state/event/notification wiring, upstream ReadAloud facade and HTTP TTS service integration.

## 1585 — Add foreground TTS playback service over the retained reader session

- 日期：2026-12-18。
- Added `ReadAloudPlaybackService`, an Android foreground service that retains/releases the existing `ReadAloudReaderSession`, consumes `ReadAloudParagraphMapper` + `ParagraphSpeechQueue`, and speaks the current chapter through the platform `TextToSpeech` engine.
- Added MediaSession transport controls and media metadata, audio-focus handling (including transient-focus resume), noisy-audio pause, a non-reference-counted partial wake lock, foreground media-playback notification/channel, and explicit teardown of TTS, MediaSession, focus, wake lock, notification and retained session.
- Playback progress is mapped back to UTF-16 chapter offsets and synchronized through `ReadAloudReaderHostRegistry`. Previous/next chapter requests use the active reader host when available and the retained `ReadingEngine` session after Activity detach. Stale utterance/chapter callbacks are fenced by a generation counter; pause/resume retains the current speech offset.
- Registered the service with `mediaPlayback` foreground type and added the required foreground-service/wake-lock permissions. Added a source-contract regression test.
- This is an adapted playback-service foundation, **not full pinned BaseReadAloudService parity**: phone-call listener/preferences, chapter-stop/sleep-timer wiring, upstream ReadAloud facade, explicit MediaButtonReceiver integration, HTTP TTS service and reader UI entry point remain open. The existing reader UI/layout is unchanged; service start is exposed as an API but not wired into a menu.
- Tests not executed. No Gradle, CI, APK, artifact download or server action.

## 1584 — Bridge reader snapshots into the existing paragraph speech queue

- 日期：2026-12-18。
- Added `ReadAloudParagraphMapper`: converts typed reader paragraph/image anchors into the existing `ParagraphItem`/`ParagraphPositionRange` model consumed by `ParagraphSpeechQueue`.
- Text paragraphs are split at image offsets so speech chunks retain exact UTF-16 chapter positions; image items remain zero-width, ordered display items and are excluded from spoken text by the existing queue. Unresolved image URLs are not fabricated; surrounding text remains speakable.
- Added regression sources for image/text ordering, supplementary-character offsets, unresolved images and speech-queue continuity. Tests not executed.
- This prepares BaseReadAloudService integration but does not yet start playback or alter reader UI. No Gradle, CI, APK or server action.

## 1583 — Migrate ChapterStopTimer policy helper

- 日期：2026-12-18。
- Migrated the pinned pure `ChapterStopTimer` policy helper: bounded chapter-stop count, natural chapter-completion countdown, and sleep-timer increment policy.
- Added focused unit tests for bounds, completion, disabled state and timer increment behavior. Upstream static tests that assume unrelated AudioPlayService/SleepTimerDialog files were intentionally not copied.
- This is a BaseReadAloudService dependency only; it does not yet wire notifications, service lifecycle or playback. Tests not executed; no Gradle, CI, APK or server action.

## 1582 — Add typed chapter image anchors with UTF-16 offsets

- 日期：2026-12-18。
- Extended `ChapterContent` with typed `ChapterImageAnchor` entries (resolved source URL, alt text, stable ID and UTF-16 text offset) plus an explicit `imageAnchorsComplete` flag. Existing constructors remain source-compatible through default fields; cached ChapterContent now carries the additional metadata.
- Replaced text-only HTML cleanup with ordered image-node extraction. Image nodes do not inject visible placeholder characters; offsets point into the exact normalized text. Relative image URLs resolve against the final response URL; missing/unresolvable URLs mark the mapping incomplete.
- Preserved image offsets across content fragments and paginated pages. If JavaScript `replaceRegex` or book text purification changes the body text, anchors are dropped and completeness is set false rather than retaining stale offsets.
- Propagated image anchors through the process-scoped ReadAloudReaderSession and active reader snapshot. Added parser, pagination, replacement-invalidation and session propagation regression sources; not executed.
- The existing reader still does not render images; this change only preserves image positions for read-aloud synchronization and does not alter UI. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK or server action.

## 1581 — Add process-scoped read-aloud session with retained ReadingEngine/TOC

- 日期：2026-12-18。
- Added `ReadAloudReaderSession`, which owns the existing `ReadingEngine` instance, source/book identity, immutable `BookChapter` TOC, current text/paragraph snapshot and UTF-16 progress. It serializes chapter loads and can load previous/next chapters without an Activity.
- Connected `SourceChapterActivity` to create one session, publish TOC updates and chapter snapshots, and attach the host plus session to the registry. The registry now supports explicit service retain/release, preserves a session after Activity destruction only while retained, and clears it when the service releases it.
- Added regression sources for loading the next chapter through the existing engine after retention and clamping UTF-16 progress. Test sources are present but unexecuted.
- NOT CLOSED: no typed image anchors yet because `ChapterContent` is text-only; BaseReadAloudService/HttpReadAloudService still need to retain/release and consume this session. No Gradle, CI, APK, server or UI redesign.

## 1580 — Add UTF-16 paragraph mapping and read-aloud progress synchronization (PARTIAL)

- 日期：2026-12-18。
- Added `ReadAloudTextMap` to normalize CRLF/CR and produce stable paragraph ranges in UTF-16 coordinates, matching Kotlin String and WebView JavaScript offsets (including supplementary-plane emoji).
- Reader paragraph DOM now carries invisible `data-read-aloud-start/end` attributes; the fallback document path does the same. The host snapshot exposes paragraph ranges, supports previous/next chapter requests, and can scroll the existing WebView to a spoken UTF-16 position without changing reader styling/layout.
- The weak registry now retains the last immutable snapshot after Activity detach and exposes `hostAvailable=false`; a future service can finish the current chapter and stop safely at the boundary if the Activity host disappears. Session clear does not detach an active reader.
- Added UTF-16 map, registry, reader host and markup regression sources; not executed.
- NOT CLOSED: current `ChapterContent` is text-only and has no typed image anchors; Activity destruction still loses the live ReadingEngine/TOC session, so background playback cannot yet load the next chapter without a process-scoped session. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK, server or UI redesign.

## 1579 — Introduce a typed read-aloud reader-host adapter (PARTIAL)

- 日期：2026-12-18。
- Added `ReadAloudReaderSnapshot`, `ReadAloudReaderHost` and a weak-reference `ReadAloudReaderHostRegistry`; the bridge exposes the actual source/book/chapter/text snapshot, callback-based chapter loading and status reporting without retaining an Activity or using `Any?`.
- Connected the existing `SourceChapterActivity` to the host contract. Snapshot fields are safely published across service threads; chapter requests/status changes are marshalled to the main thread; chapter callbacks return after rendering; registry detach is identity-checked.
- Existing WebView reader layout and controls are unchanged. Added registry and reader-host source-contract tests; not executed.
- NOT CLOSED: stable paragraph/image UTF-16 position mapping, explicit previous/next helpers, read-aloud progress-to-reader synchronization, process-scoped session continuity after Activity destruction, and service-lost-host recovery. This is a host-adapter foundation only, not BaseReadAloudService/HttpReadAloudService playback. No Gradle, CI, APK, server or UI redesign.

## 1579 — Migrate paragraph speech items, chunk queue and event-driven prefetch state

- 日期：2026-12-18。
- Migrated the pinned ParagraphItem/ParagraphPositionRange data model and ParagraphItems collector. It preserves stable display-item identity, UTF-16 canonical chapter offsets across split/reflowed text, source-order HTML text/images, title identity and image progress positions without changing rendered layout.
- Migrated ParagraphSpeechQueue, ParagraphPrefetchState and SpeechFollowState. Speech chunks honor engine input limits, sentence boundaries and surrogate pairs; prefetch counts complete readable display items, is event-driven with one attempt/load per target, and discards stale session results; manual detachment can continue speech without moving the visible reader.
- Added pinned ParagraphItems, speech-queue, prefetch-state and follow-state regression sources. These are pure model/service helpers; no ReadAloud/MediaSession/reader UI was added or changed. Tests are present but unexecuted; no Gradle, CI, APK or server action.
- Remaining playback dependency graph: BaseReadAloudService, HttpReadAloudService, ReadAloud/TTSReadAloudService and notification/MediaSession lifecycle still depend on the pinned ReadBookActivity, TextChapter, ChapterProvider, ParagraphAloudHighlight/ParagraphPosition and reader state owners absent from this WebView-based host. Map and adapt real reader contracts; do not add empty placeholders or claim playback works.

## 1578 — Migrate media focus and system TTS support primitives

- 日期：2026-12-18。
- Migrated pinned `MediaHelp` media-session action flags, AudioFocusRequestCompat creation/request, and the silent-audio MediaPlayer workaround. Added the exact upstream silent audio asset and pinned `androidx.media:media:1.8.0` compatibility dependency.
- Migrated the pinned `TTS` system TextToSpeech helper with queue-flush/add behavior, utterance callbacks, stop/shutdown lifecycle and delayed idle cleanup; added the pinned `Status` playback constants and the missing TTS initialization-failure string.
- Added a source-contract regression for media focus, system TTS queue/lifecycle, dependency and resource registration. Test source is present but unexecuted.
- This closes only media/system-TTS support primitives. The real active-reader state owner, chapter/text/paragraph position bridge, BaseReadAloudService, HttpReadAloudService, ReadAloud facade and reader integration remain open. No Gradle, CI, APK, server or UI action.

## 1577 — Migrate cancellable HTTP TTS download and atomic audio-file cache

- 日期：2026-12-18。
- Migrated pinned `downloadCancellable` and `checkedAudioStream`: blocking downloader work runs interruptibly on IO, cancellation invokes the underlying downloader's cancel callback, completion joins the cancellation watcher, and the first-byte probe rejects empty audio without consuming the byte or closing a valid stream.
- Migrated pinned `HttpTtsFileCache`: audio is copied to a sibling temporary file, cancellation is checked around reads and before publication, empty/failed streams leave no final file, and the completed file is atomically exposed under a publication lock without replacing another concurrent completed download.
- Added the pinned downloader and file-cache regression sources for empty audio, cancellation, blocked reads, interrupted transfers, partial-file cleanup, cache reuse and concurrent publication. Tests are present but unexecuted.
- This closes only the standalone HTTP TTS download/cache leaf dependencies. `HttpReadAloudService`, `BaseReadAloudService`, `ReadAloud`, system TTS, MediaSession/notification lifecycle and reader integration remain open. No Gradle, CI, APK, server or UI action.

## 1576 — Migrate RSS feed fetching, rule parsing and paginated article content

- 日期：2026-12-18。
- Migrated pinned `Rss`, `RssParserDefault` and `RssParserByRule`. Feed retrieval and article-content requests now use the existing `AnalyzeUrl`/shared request runtime, source-scoped `RssSource`, `RuleData`, `AnalyzeRule` and `StrResponse`; login-check JS, error-response fallback and redirect diagnostics retain pinned behavior.
- Restored default XML item parsing and rule-based article field extraction (title/date/description/image/link), next-feed-page URL resolution, article type metadata, reverse ordering, sequential content-page traversal with visited-URL loop protection, and bounded concurrent multi-page content fetching through the already-present `FlowExtensions.mapAsync`. No new HTTP client, cookie store, parser engine or RSS persistence owner was created.
- Migrated the pinned RSS content-pagination regression source, removing only the upstream debug-UI test rule and editor/help-file assertions that do not exist in this host; added a focused default XML parser fixture. Tests are present but unexecuted.
- RSS source/article management and reading UI remain deferred to Phase 6; no existing Badcat UI was changed. No Gradle, CI, APK, server or workflow action.

## 1575 — Route AutoTask imports through the model owner and remove a duplicate resource

- 日期：2026-12-18。
- Changed the existing online AutoTask import flow to call AutoTask.importRules instead of writing auto_task_rules directly. The model owner now performs the merge/upsert transaction and refreshes the scheduler only after the transaction completes; import validation and visible dialog layout are unchanged.
- Removed the duplicate web_service string resource from auto_task_strings.xml. Added a regression assertion that the AutoTask import flow uses the model owner and that resource names in this file are unique. The duplicate existed before 1574; this record closes the resource-build risk rather than attributing it to the scheduler commit.
- Source review only; tests are not executed. No Gradle, CI, APK, server or visual UI change. Automatic execution still depends on the persisted autoTaskService preference, whose visible control and task management/edit/debug screens remain deferred to final UI integration.

## 1574 — Close AutoTask model, dual-slot scheduler and JobService lifecycle

- 日期：2026-12-18。
- Migrated the pinned `AutoTask` persistence/execution facade, dual-slot `AutoTaskScheduler` and `AutoTaskJobService`. The facade retains legacy CacheManager rule migration, stable task configuration export, generated book-update tasks, order merge, run-state updates and scheduler refresh after mutations. The missing `mergeFilteredOrder` dependency was inlined with the same stable filtered-order semantics rather than importing an unrelated collection surface.
- Registered the persisted JobService with `BIND_JOB_SERVICE` and `RECEIVE_BOOT_COMPLETED`; restored the `channel_web` ID and created its notification channel. Added `BadcatApplication` startup bootstrap. A shared mutex ensures the factory-installed Rhino runtime/CacheManager backend exists before legacy task migration or a cold JobService dispatch; the task executor now delegates BaseSource construction to the single `AutoTask.buildSource` implementation.
- Reuses the current ReadingEngineFactory, RhinoSourceScriptRuntime, CookieStore/cache stores, AutoTaskRule DAO and notification resources. No task-management or settings UI was added in this record.
- Added a focused scheduler/Manifest/bootstrap contract test source; existing AutoTask core, schedule-policy and executor regression sources remain present. None have been executed. No Gradle, CI, APK, server or UI action.
- Remaining: task management/edit/debug UI and the `autoTaskService` preference control are not connected; do not claim tasks can yet be enabled/configured through the app UI.

## 1573 — Connect the pinned TXT chapter parser and TOC-rule defaults

- 日期：2026-12-18。
- Migrated the pinned `TextFile` parser and `defaultData/txtTocRule.json`. TXT TOC detection, encoding detection, byte-offset chapter ranges, long-chapter splitting, title replacement JS, per-chapter word counts and content reads now use the real parser rather than the previous content-only byte-range reader.
- Connected `LocalBook.getChapterList/getContent/clear` to the parser and its cache. The parser reads/writes the existing `appDb.txtTocRuleDao`; when the table is empty it imports the pinned default rules asset into that same DAO. Added the local-file modified-time check through the existing `FileDoc` API.
- Added an empty-TOC guard that throws the existing `TocEmptyException` before refreshToc can replace persisted chapters with an empty list. Added a focused source-contract regression.
- Static source review only; tests are not executed. No Gradle, CI, APK, server or UI change.

## 1572 — Migrate AutoTask runner and action protocol onto the shared Rhino/reading owners

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRunner`, `AutoTaskProtocol` and bounded log formatter. Task execution now calls the existing factory-installed `AutoTaskScriptExecutor`/Rhino runtime; it does not create a second Rhino engine, CacheManager backend owner, CookieStore or source runtime.
- Restored pinned action parsing and dispatch for `notify` and `refreshToc`, including Rhino result normalization, cancellation propagation, unknown-action rejection, notification ID/text bounds, chapter-delta detection, cache retry policy, and refreshToc detail/TOC/cache behavior. Replaced the removed legacy `appDb.bookSourceDao` lookup with `SourceHelp.getSource(book.origin)`, which materializes the real BookSource from the existing lossless raw-JSON source catalog. Book/Chapter persistence and content caching continue to use the single existing DAO facade and `BookHelp`.
- Added the pinned `AutoTaskCoreTest` regression source and the required notification vector plus default/Chinese notification strings. No reader/home/shelf UI was changed.
- Static source review only; test source is not executed. No Gradle, CI, APK, artifact download or server action.
- Known remaining refreshToc edge: current `LocalBook.getChapterList()` has no TXT parser dispatch, so local TXT refresh is not closed by this record; do not claim all local formats work. AutoTask JobService/Scheduler/Manifest lifecycle and task-management UI remain unconnected.

## 1571 — Add pinned AnalyzeUrl network-option and login-header regressions

- 日期：2026-12-18。
- Migrated the pinned `AnalyzeUrlNetworkOptionsTest` coverage for cookie-domain selection, synthetic source namespaces, timeout/redirect parsing, DNS IP validation/scoping, proxy incompatibility, redirect-before-WebView, bounded client timeouts and interceptor removal. Adapted the private-field assertion to the current `cookieDomain` property name.
- Migrated the pinned `AnalyzeUrlLoginHeaderContractTest` source-site restriction contract. These tests complement the existing URL-option, mutable-header and shared-transport regressions.
- Test sources only; not executed. No Gradle, CI, APK, artifact download or server action.

## 1570 — Reconcile the six PoC-3 gate labels with existing tests

- 日期：2026-12-18。
- Mapped all six deterministic gates to the existing Rhino runtime, AJAX adapter, shared transport, HTTP bridge, request-policy and helper-ABI test sources. The three prose-only test labels are not separate classes; equivalent coverage already exists under the mapped names, so no duplicate test suites were added.
- All mapped tests remain unexecuted. Gate status remains NOT VERIFIED and PoC-3 remains NOT APPROVED; the 1568 static-only nested-AJAX guard does not count as a passed gate.
- Documentation only. No Gradle, CI, APK, artifact download or server action.

## 1569 — Complete nested-AJAX regression test imports

- 日期：2026-12-18。
- Corrected the shared AnalyzeUrl transport test's missing OkHttp `toRequestBody` import used by its multipart fixture. This keeps the newly added static/dynamic nested-AJAX request-count cases alongside the existing upload contract in one compilable test source.
- Test source only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1568 — Keep nested java.ajax JS/WebView behind the PoC-3 gate

- 日期：2026-12-18。
- After migrating pinned `AnalyzeRule`, found that its upstream `ajax` and the shared `JsExtensions.ajax/ajaxAll/ajaxTestAll` helpers could call `AnalyzeUrl` and accidentally enable nested URL-js/bodyJs/WebView execution before the PoC-3 gates were approved.
- Added an explicit nested-AJAX call marker. Static URL options continue through the existing shared HTTP transport; URL-js/embedded scripts fail before any request, bodyJs fails after exactly one request, and webView=true fails before transport. No production `sourceAjaxHostCall` callback or nested Rhino evaluator is wired.
- Added request-count regression sources for URL-js, bodyJs and WebView rejection; also corrected missing byte-array/null assertion imports in the shared-transport test and set the static-option case to prove it remains allowed. Tests are not executed.
- Updated the PoC-3 service-contract audit: nested AJAX remains NOT APPROVED until all six deterministic gates are executed and pass. No Gradle, CI, APK, artifact download or server action.

## 1567 — Strengthen AnalyzeUrl initialization and WebView contract regressions

- 日期：2026-12-18。
- Added a direct JVM regression source that constructs AnalyzeUrl, calls the restored public `initUrl()` method again, and checks the normalized URL remains stable without issuing a request.
- Corrected Kotlin escaping in the WebView bridge source-contract assertion so the expected literal matches the injected JavaScript prelude without accidentally interpolating test-scope variables.
- Test sources only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1566 — Route AnalyzeUrl WebView options through the shared WebView host

- 日期：2026-12-18。
- Restored the public pinned \`AnalyzeUrl.initUrl()\` entry point while keeping the existing resolver-based initialization pipeline.
- Removed the explicit unsupported-WebView failure. URL options with \`webView=true\` now dispatch to the existing pooled \`BackstageWebView\`, passing \`webJs ?: jsStr\`, \`sourceRegex\`, source headers/tag, delay and source context. POST requests first use the already installed shared \`SourceRequestClient\`; pinned redirect-before-WebView behavior is retained.
- Ordinary HTTP requests continue through the same installed transport and source limiter; XML declaration and \`bodyJs\` response transformation remain in the non-WebView branch. No second OkHttp client, CookieStore or WebView pool is created.
- Added source-contract coverage for the public init API and WebView dispatch; test source is not executed. Android WebView execution remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1565 — Restore source-aware WebView rule JavaScript bridge

- 日期：2026-12-18。
- Removed the fail-closed placeholder in `BackstageWebView.getStrResponse()` and restored the pinned rule-mode JavaScript interface lifecycle: `WebCacheManager`, active source, `WebJsExtensions`, shared interface names and the pinned injection prelude.
- The active `BaseSource` is now passed directly from `AnalyzeRule`; the WebView host no longer attempts to look it up through the removed legacy `bookSourceDao`. It applies the pinned `withSourceNavigationContext` wrapper so source navigation restrictions remain scoped to the active rule context.
- Added the pinned `SourceNavigationBridge` adapter and a source-contract regression covering source injection, interface registration, and the JavaScript prelude. Test source is not executed.
- This closes the source-aware `AnalyzeRule.getWebJsResult` host wiring at source level; Android WebView execution/lifecycle remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1564 — Connect JS-source execution and unified WebBook flow

- 日期：2026-12-18。
- Migrated pinned `JsSourceEngine`, `JsSourceBook`, `WebBook` and `RuleData` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This connects ordinary-source search/explore, detail, TOC, single/batch content and precise-search orchestration, and dispatches JS sources through their real script functions and result marshaller.
- `WebBook` now reads explore-filter state from the existing `ExploreInfoMapStore` instead of importing the ExploreAdapter UI class; no reader/home/shelf UI was changed.
- JS execution preserves pinned shared `RhinoScriptEngine` APIs and the existing `SharedJsScope`, `CookieStore`, and `CacheManager` owners; it does not construct a second runtime manager or parallel HTTP/cookie/cache store.
- Added the pinned `Book` type-bit mutation helpers required by WebBook/JsSourceBook and extended the media-type regression source to cover add/remove/reset semantics. Existing `Book.isWebFile`, source-type and navigation-policy helpers are reused.
- Added pinned `RuleData` implementation needed by WebBook's discovery rules. Tests are source-only and unexecuted.
- This closes source-level wiring for the search→detail→TOC→content path, but compile/runtime/E2E status remains unverified; no Gradle, CI, APK, artifact download or server action.

## 1563 — Migrate the pinned AnalyzeRule execution class

- 日期：2026-12-18。
- Migrated the complete 37,489-byte `AnalyzeRule.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including SourceRule parsing/evaluation, XPath/Jsoup/JSONPath/regex dispatch, JS bindings, source shared-scope lookup, bounded per-instance compiled-script cache, AJAX, `reGetBook`, `refreshTocUrl`, and the `setCoroutineContext` / `setChapter` / `setBatchContext` extensions required by the migrated content and batch paths.
- The class retains pinned host ownership: it uses the existing `CookieStore`, `CacheManager`, `SharedJsScope`, `JsExtensions`, `BackstageWebView`, and `AnalyzeUrl`; it does not instantiate another Rhino engine/runtime manager. Pinned `RhinoScriptEngine` compile/eval and fresh per-evaluation scope behavior are preserved.
- Added the pinned `AnalyzeRuleElementsNormalizationTest` source covering JavaScript array normalization. Test source is not executed.
- Remaining compile boundary: `AnalyzeRule` imports `WebBook`, which is still absent; the real `WebBook` / JS-source orchestration chain remains the next closure task. This source migration alone is not a compile or end-to-end pass. No Gradle, CI, APK, artifact download or server action.

## 1562 — Migrate bounded map helpers required by AnalyzeRule

- 日期：2026-12-18。
- Migrated pinned `MapExtensions.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This supplies the exact bounded `getOrPutLimit` cache behavior imported by the pending full `AnalyzeRule`, plus pinned case-insensitive `HashMap.has/get` helpers. The helper computes but does not retain new entries once the configured map size is reached; existing entries remain reusable.
- Added focused regression source for case-insensitive lookup and cache-cap behavior. Test source is not executed.
- This closes a concrete AnalyzeRule leaf dependency only; AnalyzeRule itself, WebBook and JS-source execution remain open. No Gradle, CI, APK, artifact download or server action.

## 1561 — Migrate typed batch chapter-content context

- 日期：2026-12-18。
- Migrated pinned `BatchContentContext` and its focused regression test source from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. The context resolves chapter object identity and unambiguous URL aliases, rejects ambiguous duplicate-URL callbacks, applies the source's content replacement rules, saves only with the request-start `ContentSaveToken`, tracks saved indexes under a lock, and exposes the missing-chapter fallback set.
- This is a real typed batch contract; no `Any?` placeholder or marker class was introduced. It reuses the existing `BookHelp` cache owner and token API.
- Dependency boundary: the migrated source references the still-pending full `AnalyzeRule` and its `setChapter` / `setCoroutineContext` host extensions. This closes the batch-context source slice, not compilation or end-to-end batch execution. Tests remain unexecuted.
- Next: integrate the full pinned `AnalyzeRule` against the existing shared Rhino runtime rather than constructing a competing script engine; then connect `JsSourceEngine` / `JsSourceBook` / `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1560 — Migrate pinned rule tokenizer and selector parser dependencies

- 日期：2026-12-18。
- Migrated pinned `RuleAnalyzer`, `SourceHtmlParser`, `AnalyzeByXPath`, `AnalyzeByJSoup`, `AnalyzeByJSonPath` and `AnalyzeByRegex` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. These are the real selector/tokenization implementations required by the upcoming full `AnalyzeRule`; no CSS-only or marker substitute was introduced.
- Migrated the pinned `AnalyzeByJSoupDomTest` regression source covering legacy self-closing-link text nodes, nested text-node semantics, DOM identity/non-mutation, chained selection and exclusion-index behavior. Test source is not executed.
- `RuleDataInterface` was compared against the pinned source and is already present in `legado-model-runtime` with matching method/threshold semantics; it was not duplicated.
- Boundary: this closes selector/tokenizer leaf dependencies only. The 38 KB service-bearing `AnalyzeRule`, typed `BatchContentContext`, Rhino/HTTP/WebView host wiring, `JsSourceEngine`, `JsSourceBook` and `WebBook` remain open. No Gradle, CI, APK, artifact download or server action.

## 1559 — Identify blocking upstream runtime dependencies before WebBook integration

- 日期：2026-12-18。
- Dependency-closure review found that pinned `AnalyzeRule.kt` and `BatchContentContext.kt` are absent from current `main`, although migrated `BookInfo`, `BookList`, `BookChapterList` and `BookContent` import/use `AnalyzeRule`; `BookContent` and `JsExtensions` also import/use `BatchContentContext` and `setBatchContext`. The pinned `AnalyzeRule.kt` is a 38 KB service-bearing runtime class, not a small helper.
- This means the recent parser migrations are present as source but their dependency closure is not yet compile-verified. Do not claim those migrations build or pass tests. Do not add marker stubs or `Any?` substitutes.
- WebBook/JS-source integration is gated on migrating the real pinned AnalyzeRule/typed host ABI and its required dependencies, plus the real BatchContentContext contract. This is a prerequisite repair to complete the current third-category chain, not a UI change or a CI authorization.
- Next: close the real missing runtime dependency chain against the pinned SHA, then resume `JsSourceEngine` → `JsSourceBook` → `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1558 — Correct JS-source marshaller regression expectations

- 日期：2026-12-18。
- Static review caught two fixture expectation errors before validation: pinned search marshalling preserves the supplied `bookUrl` (it does not resolve relative search-result URLs at this layer), and the volume chapter fixture must assert its explicit `isVolume=true` flag. Corrected those assertions; production migration unchanged.
- Regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.

## 1557 — Migrate pinned JS-source result marshalling and debug formatting

- 日期：2026-12-18。
- Migrated pinned `JsSourceMarshaller` and `JsSourceDebugFormatter` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Search/explore results retain source identity/order and validated type bits; detail merges preserve rename policy, variables and download URL filtering; chapter results resolve relative URLs and receive stable indices. Debug summaries use the existing URL/log sanitizer and remain gated by the existing source-debug state.
- Added focused regression source for malformed/partial result entries, source metadata, type fallback, detail merge/URL normalization, and chapter URL/index behavior. Test source is not executed.
- Boundary: this closes only JS-source result marshalling/summary formatting. `JsSourceEngine`, `JsSourceBook` and `WebBook` orchestration remain open; no end-to-end JS-source execution is claimed. No Gradle, CI, APK, artifact download or server action.

## 1556 — Migrate pinned BookList search/explore result parsing

- 日期：2026-12-18。
- Migrated pinned `BookList.analyzeBookList`, detail-page fallback, search/explore field extraction, filter/early-break behavior, URL normalization, field-level failure isolation and URL-based result de-duplication from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Preserved the existing BookInfo detail parser and BookHelp metadata formatters as shared owners. Extracted the exact LinkedHashSet URL de-duplication plus optional reverse ordering into a pure helper and added focused regression test source; not executed.
- Explicit host limitation: the pinned Explore JSON warning is emitted only when a source-debug callback is attached. This host has no Debug callback/UI, so that debug-only warning path is omitted; normal search/explore parsing is retained. No substitute callback is fabricated.
- Boundary: BookList parser is present, but WebBook network orchestration and its JS-source dispatch still need migration; JsSourceBook/Engine/Marshaller and AutoTask refreshToc remain open. No Gradle, CI, APK, artifact download or server action.

## 1555 — Migrate pinned BookContent single/batch chapter execution

- 日期：2026-12-18。
- Migrated pinned `BookContent.analyzeContent`, its paginated-content helper and `analyzeContentBatch` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This includes HTML sanitization/image preservation, next-page traversal and concurrent pages, subtitle/lyric/danmaku extraction, whole-content replacement, title/image metadata extraction, empty-content errors, cancellation checkpoints and batch JS execution with per-chapter save tokens.
- Closed required host dependencies: pinned audio/video/online-text type-bit predicates, `ContentEmptyException`, one-slot batch concurrency admission, and BookHelp's source-aware save overload with version-fenced chapter metadata persistence. BookHelp remains the sole content-cache owner; batch token identity and stale-write protection are retained.
- Added media-type predicate regression test source; not executed.
- Boundary: BookContent parser now exists, but WebBook still does not connect network request orchestration/search/detail/TOC/content into one public flow; BookList and JsSourceBook/Engine/Marshaller remain open. AutoTask refreshToc and its actions/service/scheduler remain unconnected. No Gradle, CI, APK, artifact download or server action.

## 1554 — Migrate pinned BookChapterList TOC parsing and ordering

- 日期：2026-12-18。
- Migrated pinned `BookChapterList.analyzeChapterList` and `updateBookTocInfo` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: source TOC rules, paginated next-TOC requests, concurrent page fetches, reverse markers, volume/VIP/pay/update-time/word-count metadata, title-format JS, cancellation checkpoints, title replacement and preserved chapter metadata.
- Added pinned `TocEmptyException` and exact default/Chinese `chapter_list_empty` resources. Added `Debug.log(sourceUrl, msg, print)` compatibility so upstream's print gate is honored; the absent source-debug callback/state UI remains explicitly out of scope.
- Extracted the pinned source-order/dedup/index operation into a pure helper and added focused regression test source. Test source is not executed.
- Boundary: BookChapterList parser is now present but WebBook request orchestration and its JS-source branch remain open; BookContent, BookList, JsSourceBook/Engine/Marshaller and AutoTask refreshToc are not closed. No Gradle, CI, APK, artifact download or server action.

## 1553 — Migrate pinned BookInfo metadata extraction

- 日期：2026-12-18。
- Migrated the pinned `BookInfo.analyzeBookInfo` implementation from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, retaining rule initialization, cancellation checkpoints, rename policy, author/name normalization, category/word-count/latest-chapter/intro/cover extraction, TOC URL fallback and web-file download URL validation.
- Closed the host-side dependencies required by this file: added the exact web-file bit predicate, a Debug.log state overload that safely falls back to AppLog while explicitly not claiming the absent source-debug panel, and the missing website-content error resource in default and Chinese resource sets.
- Added focused web-file type regression test source; not executed. The detail extraction itself remains unexecuted because no authorized Gradle/Robolectric validation has been run.
- Boundary: this migrates BookInfo detail parsing only. WebBook request orchestration, BookChapterList, BookContent, JsSourceBook/Engine/Marshaller, and the complete refreshToc chain remain open. No Gradle, CI, APK, artifact download or server action.

## 1552 — Restore pinned StringUtils word-count formatting required by BookInfo

- 日期：2026-12-18。
- Migrated both pinned `StringUtils.wordCountFormat(Int)` and `wordCountFormat(String?)` overloads, including the strict `> 10000` threshold, one-decimal `DecimalFormat("#.#")`, non-numeric passthrough, null/zero/negative handling and upstream numeric parsing behavior.
- Added focused regression test source for integer/string inputs and threshold boundaries; not executed.
- Boundary: this closes a shared BookInfo metadata leaf dependency only. It does not claim BookInfo/WebBook/BookChapterList/BookContent or AutoTask refreshToc execution is connected. No Gradle, CI, APK, artifact download or server action.

## 1551 — Restore pinned BookHelp metadata formatting needed by BookInfo

- 日期：2026-12-18。
- Added the exact pinned `BookHelp.formatBookName` and `formatBookAuthor` transformations: `AppPattern.nameRegex` / `authorRegex`, followed by the upstream `trim { it <= ' ' }` behavior. These are shared metadata helpers required by the real `BookInfo.analyzeBookInfo` path, not a CSS-service substitute.
- Added focused metadata-format regression test source; not executed.
- Boundary: this closes only two BookInfo leaf helpers. `BookInfo`, `BookChapterList`, `BookContent`, `WebBook`, `JsSourceBook` and the full AutoTask `refreshToc` path remain unconnected. No Gradle, CI, APK, artifact download or server action.
## 1550 — Connect AutoTask rule configuration to the factory-owned Rhino BaseSource runtime

- 日期：2026-12-18。
- Added AutoTaskScriptExecutor, matching pinned AutoTask.buildSource() source identity (auto_task:{id}) and forwarding login URL/UI/check script, header, jsLib, concurrency and cookie-jar settings into the real pinned BookSource.
- Added pinned script wrapper normalization (@js: and complete <js>…</js>) and an execution method that resolves the already factory-registered RhinoSourceScriptRuntime and calls its real BaseSource.evalJS() bridge. No parallel runtime, CookieStore or cache owner is created.
- Added regression sources for source construction and script normalization; not executed.
- Boundary: this is the concrete script-execution seam for the Runner, not the Runner itself. Action protocol, full refreshToc detail/TOC/content execution, JobService/Scheduler/Manifest and preference/UI wiring remain open; imported tasks still do not run end-to-end. No Gradle, CI, APK, artifact download or server action.
## 1549 — Establish the pinned AutoTask BaseSource Rhino execution bridge

- 日期：2026-12-18。
- Added a runtime entry point for the real pinned `BookSource` and `BaseSource.evalJS()`, backed by the same factory-created `RhinoSourceScriptRuntime` used for ordinary source rules. Task execution uses the existing source-keyed `RhinoSourceCacheExtensions`, and the previous process CacheManager backend is restored in `finally`.
- Added a shared process-wide coroutine Mutex around ordinary Rhino evaluation and BaseSource task execution to serialize process-global CacheManager backend switching. Both paths acquire the global gate before the per-source lock. Factory cold-start initialization installs a default backend only when no backend owner exists.
- Added the exact runtime registry seam and focused regression test source for task cache access, backend restoration and cold-start initialization. Tests are source-only and have not been executed.
- Boundary: this is only the execution/cache foundation. AutoTaskRunner, action protocol, complete refreshToc detail/TOC/content dependencies, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.

## 1548 — Migrate pinned AutoTask schedule policy

- 日期：2026-12-18。
- Migrated `AutoTaskSchedulePolicy` and its focused regression tests from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Preserves the five-field CronSchedule next-occurrence semantics, first-run five-minute grace window, disabled/invalid-rule filtering, next-batch scheduling and alternating persisted JobScheduler slots.
- Reuses the existing `CronSchedule` implementation and `AutoTaskRule` Room DAO; no new scheduler, storage or clock owner was introduced. Tests are source-only and have not been executed.
- Boundary: this is the pure scheduling policy only. `AutoTaskRunner`, action protocol, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.
## 1547 — Migrate AutoTaskRule persistence, cron validation and import

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRule` entity and complete `AutoTaskRuleDao`; added the pinned five-field `CronSchedule` parser; registered `auto_task_rules` and its `enable/customOrder` index in the sole `LegadoCoreDatabase` (schema v11, migration 10→11), exposed through `appDb.autoTaskRuleDao`.
- Routed the existing `autoTask` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, cron/name/script validation is applied, imports compare by id/configuration, and transactional upsert preserves local order and run-state fields.
- Added parser/validation/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates task configuration persistence/import only; `AutoTask` execution, scheduler/job service and task-management UI are not connected, so imported tasks are stored but not scheduled or run. No Gradle, CI, APK, artifact download or server action.
## 1546 — Migrate dictionary rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `DictRule` model (including its AnalyzeUrl/AnalyzeRule search and button-click behavior) and complete `DictRuleDao`; registered `dictRules` in the sole `LegadoCoreDatabase` (schema v10, migration 9→10) and exposed `appDb.dictRuleDao`.
- Routed the existing `dictRule` classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs reuse the shared HTTP owner, existing names are compared using the upstream default (not selected automatically), and selected rules are transactionally persisted.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: dictionary configuration can be imported and the model's search methods exist, but the dictionary query UI/flow is not connected. No Gradle, CI, APK, artifact download or server action.
## 1545 — Migrate TXT TOC rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `TxtTocRule` entity, complete `TxtTocRuleDao` and content-aware `hasSameImportContent` comparison; registered `txtTocRules` in the sole `LegadoCoreDatabase` (schema v9, migration 8→9) and exposed `appDb.txtTocRuleDao`.
- Routed the existing `txtRule` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, compare existing rules by full import content, present a multi-select confirmation, and write selected rules transactionally.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates TXT TOC rule configuration import/storage only; the local text-file TOC parser has not yet been connected to the rule DAO. No Gradle, CI, APK, artifact download or server action.
## 1544 — Migrate HTTP TTS model, DAO and import persistence

- 日期：2026-12-18。
- Migrated the pinned `HttpTTS` entity and full `HttpTTSDao`; registered the table in the sole `LegadoCoreDatabase` (schema v8, migration 7→8) and exposed `appDb.httpTTSDao`.
- Added object/array parsing, nested URL/URI resolution through the shared HTTP/Cookie request owner (including the existing `#requestWithoutUA` contract), new/update comparison, multi-select confirmation and transactional persistence in `OnLineImportActivity`.
- Added import/parser/selection and Room/DAO contract tests; not executed. Boundary: this migrates HTTP TTS configuration import/storage only; reader read-aloud playback/service/settings UI is not connected. No Gradle, CI, APK, artifact download or server action.
## 1543 — Migrate RSS source rule selection and source-import Rhino context

- 日期：2026-12-18。
- Added selectable source-scope replacement rules to RSS import options. The selected rule set is applied in pinned order through `LegadoLiteralReplacement`, while the selected source list is retained when opening/closing the options dialog. The current selection scope is global to the import batch; upstream per-source manual rule selection is not claimed.
- Added a restricted RSS source-import Rhino evaluator using the existing `RhinoScriptEngine` and `LegadoRegexJsExtensions`; bindings match the pinned source-import contract (`result` and `java` only, no book/chapter/Android/network context). Regex and JS evaluation share the rule deadline; cancellation propagates, failed/timed-out candidates cannot be imported.
- Added source-level regression for the JS replacement contract; not executed. RSS management/article reading UI and feed-fetch orchestration remain open. No Gradle, CI, APK, artifact download or server action.
## 1542 — Complete RSS source import preferences and bounded replacement

- 日期：2026-12-18。
- Added the pinned import preference facade over the existing `PreferKey` entries: preserve name/group/enabled state, show comments, automatic source replacement, remember group and append/replace group behavior. Added `FileBackedReplaceRuleDao.findEnabledBySourceScope()` using the existing `LegadoReplaceRuleSelector` and sole AtomicFile replacement-rule owner.
- Migrated RSS source-scope matching and sequential source JSON replacement through the existing bounded `LegadoLiteralReplacement` engine. The import options UI now exposes these preferences, retains the user's current multi-selection when options are opened, and keeps existing custom order. Invalid, timed-out or unsupported replacement candidates fail closed; `@js:` source replacement is rejected because the pinned source-import JS context is not present (no fake context added).
- Added regression source for source-scope replacement and fail-closed behavior; not executed. Manual per-rule selection remains open. No Gradle, CI, APK, artifact download or server action.
## 1541 — Migrate RSS source persistence and import host

- 日期：2026-12-18。
- Added the pinned `RssSourceDao` query/group/enable/delete API and registered the already-present, byte-for-byte pinned `RssSource` and `RssArticle` entities plus migrated `RssStar` and `RssReadRecord` in the sole `LegadoCoreDatabase` (schema v7, migration 6→7 with all four pinned RSS tables and source/read-record indexes); exposed the four DAO owners through `appDb`.
- Migrated RSS source JSON/array/`sourceUrls` parsing and existing/newer comparison. `OnLineImportActivity` now resolves nested source URLs through the shared HTTP owner, previews sources in a multi-select confirmation, and writes selected sources transactionally through the RSS DAO. Existing `customOrder` is retained on replacement.
- Boundary: source replacement-rule preview/manual rule selection and import preference controls are not yet migrated; RSS source management/article reading UI and feed-fetch orchestration remain open. Regression source added for parsing, selection and Room/DAO wiring; not executed. No Gradle, CI, APK, artifact download or server action.
## 1540 — Connect persisted highlight rules to the WebView reader

- 日期：2026-12-18。
- Connected the current `SourceChapterActivity` to the existing `appDb.highlightRuleDao`: chapter content is matched off the UI thread using the pinned `HighlightRuleMatcher`; the current reader's script-free HTML document receives escaped, bounded inline spans for title/body ranges. Navigation loads compute rules with the chapter; returning from import/editor triggers an asynchronous DAO refresh in `onResume`, fenced by chapter identity and refresh generation while preserving scroll position.
- Added a focused `ReaderHighlightMarkupTest` source for escaped HTML, body/title scope and cancellation. It is source-only and has not been executed.
- Host boundary: this WebView renderer maps supported style fields to CSS; `fontPath`/reserved text geometry are not reproduced by the upstream Canvas renderer, and are not claimed. This does not replace upstream ReadBook/Canvas. No Gradle, CI, APK, artifact download or server action.
## 1539 — Migrate pinned highlight matching and text-anchor helpers

- 日期：2026-12-18。
- Migrated the pinned `HighlightRuleMatcher`, `HighlightMatcher`, `HighlightTextBuilder` and `HighlightAnchor` implementations from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This closes the pure matching/layout-range/anchor helper dependency: literal and regex matching, title/body scope, cancellation/deadline handling, the shared 10,000-match cap, per-column style resolution and stable text anchors.
- Added the pinned `HighlightRuleMatcherTest` source. It is source-only and has not been executed.
- Boundary: the current Badcat `SourceChapterActivity` is a separate WebView reader, not upstream `ReadBook`/Canvas page pipeline. This record does not claim live Room rule observation, WebView markup/style application, or reader refresh. Those remain the next reader integration task. No Gradle, CI, APK, artifact download or server action.
## 1538 — Require explicit confirmation before source/rule catalog writes

- 日期：2026-12-18。
- Online book-source and replace-rule import now read/validate the remote or local payload first, then require an explicit user tap on the confirmation dialog before writing to FileBookSourceCatalog or FileReplaceRuleCatalog. Cancel/back performs no catalog write.
- Existing storage owners and shared HTTP transport remain unchanged. No Gradle, CI or APK was run.
## 1537 — Align import dialog adapters with the migrated AndroidX layouts

- 日期：2026-12-18。
- Updated ImportHighlightRuleDialog and ImportThemeDialog to use the standard CheckBox listener and View click listeners that match the migrated `item_source_import.xml`; removed the upstream-only ThemeCheckBox/Splitties click extension dependency.
- Static binding review confirms the dialog fields map to the migrated `dialog_recycler_view.xml` and `item_source_import.xml` IDs. No Gradle, CI or APK was run.
## 1536 — Route single-book shelf JSON through the real source resolver

- 日期：2026-12-18。
- Hardened OnLineImportActivity's `bookshelf` classifier route: it reads the supplied local/remote JSON through the shared import path, extracts one `bookUrl`, and hands it to AddToBookshelfDialog for source resolution and Book DAO persistence. Multi-book JSON is rejected visibly before any write because batch-book import has no complete host yet.
- No UI layout change, independent HTTP client, Gradle, CI or APK.
## 1535 — Close supported online-import dialog and host dependencies

- 日期：2026-12-18。
- Migrated the real ImportHighlightRuleDialog/ViewModel and ImportThemeDialog/ViewModel. Highlight rules persist through the single HighlightRuleDao; theme presets use ThemeConfig's app-private AtomicFile store with validated color fields and same-name upsert. Both remote flows reuse fetchOnlineImportText over the installed shared HTTP owner.
- Migrated AddToBookshelfDialog against the existing ReadingEngine/source catalog and detail service; it saves the resolved Book through the existing Book DAO and opens the existing SourceBookActivity. No parallel BookSource or bookshelf database was added.
- Added the transparent OnLineImportActivity host and legado/yuedu VIEW registration. It routes book-source and replace-rule imports through the existing FileBookSourceCatalog/FileReplaceRuleCatalog owners, and routes highlight/theme/bookshelf/readConfig imports to the real dialogs/transactions. The dialog layouts use standard AndroidX widgets and retain the app's theme colors; the main Badcat home/search/reader layouts were not changed.
- Unsupported RSS source, HTTP TTS, TXT TOC, dictionary and auto-task import types fail visibly without writing data because their real storage/engine owners are not yet migrated. Highlight-rule persistence is complete, but live reader highlighting/refresh remains unconnected. Theme presets are persisted; this import dialog does not automatically apply a theme.
- Added ThemeConfig import merge regression source; not executed. Existing online-import request regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.
## 1534 — Migrate online import ViewModel onto the shared HTTP response owner

- 日期：2026-12-18。
- Migrated pinned OnLineImportViewModel text, read-config and auto-type-detection flows. Requests use SharedHttpHelperAdapter.newCallResponseHandle() over the existing AnalyzeUrlHttpRuntime SourceRequestClient; the live call/response owner is retained and closed after body consumption. Non-2xx responses surface their HTTP status. The #requestWithoutUA marker is stripped and maps to User-Agent="null" while keeping the shared CookieJar enabled.
- Added a cold-start runtime check: when no AnalyzeUrl client is installed, initialize the normal BadcatReadingEngineFactory runtime; otherwise reuse the already installed client. Added request-marker regression source (not executed). No second OkHttpClient/CookieStore, Gradle, CI, APK, artifact download or server action.
- OnLineImportActivity and the real import-dialog/data-owner graph remain open; this record does not claim the online-import UI is complete.
## 1533 — Migrate association import classifier and highlight interchange models

- 日期：2026-12-18。
- Migrated BaseAssociationViewModel JSON file intake/classification, HighlightStyle and the HighlightRule/HighlightRuleFile interchange model. JSON parsing reuses the migrated JsonPath context and existing URI stream helper; the import classifier preserves the pinned branch ordering and rejects ambiguous pattern/style/replacement objects.
- Added JVM contract source for all recognized import types and ambiguous-shape rejection (not executed). HighlightRule's Room entity is present as an interchange model only; it is not added to the current app database/DAO in this record. OnLineImportActivity and its Import*Dialog graph remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1532 — Add PhotoView interaction/scale regression source

- 日期：2026-12-18。
- Added the pinned PhotoViewScaleTest regression source covering fit-center upscaling bounds, invalid dimensions and single-tap/double-tap dispatch to the dialog click handler. Source is added but not executed.

## 1534.1 — Add pinned HighlightRule model and single-owner Room persistence

- 日期：2026-12-18。
- Migrated pinned HighlightStyle, HighlightRule and HighlightRuleFile with the complete style payload, UUID identity, validation, normalization and style-cache behavior. Added the pinned HighlightRuleDao import/merge/reorder/replace-all transactions and deterministic query ordering.
- Integrated the entity and DAO into the existing LegadoCoreDatabase as schema version 6 with a 5→6 table/index migration; exposed the DAO through the existing appDb facade. No parallel database or duplicate Room owner was created.
- Added upstream model and DAO contract regression sources; not executed. The reader's live highlight-rule application hook and import UI are not yet wired. No Gradle, CI, APK, artifact download or server action.
## 1531 — Migrate verification-code/photo UI chain

- 日期：2026-12-18。
- Migrated VerificationCodeDialog/ViewModel/Activity, PhotoDialog, the pinned zoom/rotate PhotoView widget and its Info/RotateGestureDetector helpers, view-binding layouts and verification menu. Registered VerificationCodeActivity as a non-exported transparent host.
- Host adaptation: the full upstream ImageProvider depends on absent reader-global ReadBook/BookCover owners. For this captcha path only, introduced a bounded VerificationImageCache for bitmap handoff between VerificationCodeDialog and PhotoDialog; PhotoDialog handles remote/source-origin images and zoom, but does not claim the full book-image provider contract. PhotoDialog uses AppCompatEditText with theme accent tint because the host does not carry upstream ThemeEditText.
- SourceVerificationUiHostRegistry remains intentionally fail-closed and is not installed until BottomWebViewDialog supplies the real browser/verification host. Added pinned PhotoViewScale regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1530 — Repair BaseDialogFragment lifecycle declaration

- 日期：2026-12-18。
- Corrected the onStart/onCreate boundary in the 1529 source adaptation. The E-Ink branch removal had left the onCreate signature malformed; the method declaration and braces are now restored and rechecked. No runtime validation was run.

## 1529 — Migrate BaseDialogFragment host

- 日期：2026-12-18。
- Migrated pinned BaseDialogFragment lifecycle, show/dismiss re-entry guard, configuration-safe finish-on-dismiss behavior, soft-keyboard adaptation, coroutine execution and TextInputLayout parent lookup.
- Added the shared setBackgroundKeepPadding view helper used by dialog/window UI.
- Host adaptation: no E-Ink mode or E-Ink dialog border assets exist in this app, so the unavailable E-Ink dim/border branch is omitted; standard theme background and keyboard behavior remain. No tests, Gradle, CI, APK, artifact download or server action.

## 1529 — Migrate read-config import transaction

- 日期：2026-12-18。
- Migrated the pinned ReadConfigImport transaction helper unchanged. It serializes imports on the supplied lock, restores defaults when fewer than five reader presets exist, replaces the first same-name preset or appends a new one, persists before reporting success, and rolls the in-memory list back if default loading or persistence fails.
- Added the pinned JVM regression suite covering empty/default lists, append/replace behavior, existing duplicates, persistence/default-loader rollback, and concurrent failed/successful imports. Test source only; not executed. This is an online-import prerequisite, not a completed import flow. No Gradle, CI, APK, artifact download or server action.
## 1528 — Migrate DownloadService and DownloadManager notification flow

- 日期：2026-12-18。
- Migrated pinned DownloadService and Download.start with DownloadManager queueing, progress polling, cancellation, terminal/result notifications, Android 16 promoted-progress support, stable notification IDs and app-update handling.
- Added service start/PendingIntent helpers, FileProvider-backed openFileUri, download icons/strings, file_paths provider metadata, AppConst channel/authority constants, and the non-exported dataSync foreground service Manifest entry/permissions.
- The download notification channel is created lazily by DownloadService before its foreground notification because this host has no io.legado.app.App Application subclass to run the upstream global channel initializer. Added JVM helper regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1527 — Migrate BaseService permission-aware lifecycle host

- 日期：2026-12-18。
- Migrated pinned BaseService foreground-service lifecycle, permission preflight (notifications and battery-optimization exemption), coroutine execution helper, foreground-start denial handling and timeout/task-removal shutdown behavior.
- Added the lifecycle-service artifact required by LifecycleService and a JVM PermissionRationaleGate regression source (not executed).
- Host adaptation: this app has no io.legado.app.App Application subclass and does not register upstream LifecycleHelp callbacks. BaseService therefore uses the existing AppLog sink for lifecycle diagnostics and omits the unavailable global activity/service registry hooks; permission and foreground-service behavior remains active. No tests, Gradle, CI, APK, artifact download or server action.

## 1526 — Migrate permission request runtime and activity

- 日期：2026-12-18。
- Migrated Request, RequestManager, PermissionsCompat.Builder and PermissionActivity, completing the request queue, rationale, grant/deny/error callback dispatch and Android settings routes for runtime, notifications, all-files, battery-optimization and overlay permissions.
- Registered PermissionActivity as non-exported with the pinned translucent AppCompat theme and added the rationale/settings strings used by BaseService and permission callers.
- Host safety correction: PermissionActivity now treats an absent permissions extra as an empty array, required by the TYPE_REQUEST_SETTING path on pre-Marshmallow devices; this avoids the upstream force-unwrapped null crash without changing populated request behavior. No tests, Gradle, CI, APK, artifact download or server action.

## 1525 — Migrate download notification and intent-type leaf contracts

- 日期：2026-12-18。
- Migrated pinned IntentType MIME mapping, IntentAction/NotificationId constants and Android 16 promoted-progress notification helpers. Added AppConfig.liveUpdateNotifications using the existing PreferKey default (false), so the helper reads the same persisted toggle expected upstream.
- Added JVM IntentType contract source for representative image/text/APK/unknown extensions (not executed). DownloadService/BaseService and their notification channel/Manifest dependencies remain open; this record does not claim downloading is wired. No tests, Gradle, CI, APK, artifact download or server action.

## 1525 — Reconcile quick-start after UI utility migration

- 日期：2026-12-18。
- Removed literal escaped-newline artifacts and stale duplicated next-step text from the quick-start file. Its active baseline now reflects the latest 1524 utility migration without changing implementation scope.
- Documentation synchronization only; no code, tests, Gradle, CI or APK changes.

## 1524 — Migrate BottomWebViewDialog UI utility leaves

- 日期：2026-12-18。
- Migrated the pinned Snackbar overloads, main-thread Handler/runOnUI utilities and DialogWebViewBinding layout required by BottomWebViewDialog.
- Added the narrow Context.openUrl string/Uri overload used by the dialog. The host lacks upstream IntentHelp, so this adapter launches ACTION_VIEW directly with NEW_TASK and preserves user-visible error feedback instead of introducing an unimplemented browser-selection abstraction.
- BottomWebViewDialog remains blocked on its OnLineImportActivity/import-dialog graph and DownloadService; no claim that the dialog is complete. No tests, Gradle, CI, APK, artifact download or server action.

## 1524 — Migrate pinned Snackbar view extensions

- 日期：2026-12-18。
- Migrated the exact pinned `io.legado.app.utils.Snackbars` extension overloads for resource/CharSequence messages, short/long/indefinite durations and action callbacks. Preserved the upstream `@JvmName` ABI and Snackbar return values; uses the already-installed Material Components dependency.
- This closes the `View.longSnackbar(message, actionText, action)` leaf imported by `BottomWebViewDialog`; it does not close the dialog, download service or online-import graph. Source-only; no Gradle, tests, CI, APK, artifact download or server action.

## 1523 — Migrate pinned JsonPath context and typed readers

- 日期：2026-12-18。
- Migrated the pinned JsonExtensions owner: shared SUPPRESS_EXCEPTIONS JsonPath ParseContext and typed String/Boolean/Int/Long readers.
- Added the exact upstream JsonPath 3.0.0 runtime dependency used by import and parsing flows, plus JVM contract regression source for scalar typing and missing-path suppression (not executed). This is a prerequisite for BaseAssociationViewModel/online-import classification, not a claim that online import is closed. No Gradle, CI, APK, artifact download or server action.

## 1522 — Migrate pinned Android selector extensions

- 日期：2026-12-18。
- Migrated the pinned Context.selector overloads for untitled/titled lists and both CharSequence/generic item callbacks. They delegate to the already migrated AndroidAlertBuilder, preserving the shared alert selection behavior without adding a second dialog implementation.
- This closes the Android selector leaf imported by BottomWebViewDialog; the online-import activity/dialog graph and Download service remain separate open dependencies. No tests, Gradle, CI, APK, artifact download or server action.

## 1522 — Migrate pinned BottomWebViewDialog layout prerequisite

- 日期：2026-12-18。
- Added the exact pinned dialog_web_view.xml two-layer FrameLayout structure and view IDs consumed by DialogWebViewBinding: web_view_container and custom_web_view. This is a resource prerequisite only; it does not claim the BottomWebViewDialog class or browser lifecycle is migrated.
- Android ViewBinding generation is already enabled by record 1520. The layout uses only platform FrameLayout and adds no new dependency. No tests, Gradle, CI, APK, artifact download or server action.

## 1521 — Migrate HandleFileContract and activity host

- 日期：2026-12-18。
- Migrated pinned HandleFileContract and HandleFileActivity with the actual file/image/document selection, persistable URI grants, permission fallback, app file-picker fallback, manual path/image input and upload/export handoff flows. Reuses existing IntentData, Intent JSON extensions, SelectItem, RealPathUtil, FilePickerDialog/ViewModel, permission runtime, SelectImageContract, alert DSL and URI/file helpers.
- Added ActivityTranslucenceBinding layout and the pinned RotateLoading widget/attrs. The layout uses a FrameLayout equivalent rather than adding an otherwise-unused ConstraintLayout dependency; the translucent overlay and centered loading indicator remain. Added required strings/color and registered the activity as non-exported with the transparent AppCompat theme.
- Added JVM regression source for persistable URI grant filtering/security exceptions; not executed. No tests, Gradle, CI, APK, artifact download or server action.

## 1520 — Migrate BaseActivity and VMBaseActivity runtime host

- 日期：2026-12-18。
- Migrated pinned BaseActivity/VMBaseActivity now that TitleBar, shared toolbar menus, system-bar helpers, theme extensions and ViewBinding infrastructure are available.
- Closed the actual host settings consumed by BaseActivity: theme mode projection, transparent status bar, immersive navigation bar and predictive-back preference. Added the pinned ThemeConfig background-image loader with day/night preference, online-cache path, nine-patch, bounded bitmap decode and optional stack blur; migrated the pinned MD5 helper it uses.
- Enabled Android ViewBinding generation and added the pinned RenderScript replacement toolkit dependency required by the existing BitmapUtils stackBlur implementation. No tests, Gradle, CI, APK, artifact download or server action.

## 1519 — Migrate pinned TitleBar and its host-facing prerequisites

- 日期：2026-12-18。
- Migrated pinned TitleBar and its light/dark toolbar layouts, full TitleBar styleable contract, toolbar title/overlay styles, navigation/back string and secondary text colors.
- Added the owning AppCompatActivity lookup and WindowInsetsCompat listener helper used by TitleBar. Reused the migrated shared MenuExtensions, ToolbarOverflowMenuExtensions, DrawableUtils, ThemeStore and existing theme color accessors.
- Host adaptations are explicit: the current app has no E-Ink mode, so TitleBar omits the unavailable E-Ink border branch; it has no user elevation preference, so the Material app-bar default is used. No Splitties Views dependency was added; inset padding is applied directly while preserving unaffected edges.
- BaseActivity itself still awaits its background-image provider contract and host lifecycle/VM wiring. No tests, Gradle, CI, APK, artifact download or server action.

## 1518 — Correct toolbar overflow menu source placement

- 日期：2026-12-18。
- Corrected the 1517 tree assembly path collision: `ToolbarOverflowMenuExtensions.kt` now contains its own pinned toolbar overflow implementation (custom PopupAction rendering, supported-item fallback, action dispatch and overflow-anchor discovery), rather than a duplicate copy of MenuExtensions.
- `MenuExtensions.kt` remains the shared tint/transaction/long-click API; the file-picker-only tint extension remains removed. No tests, Gradle, CI, APK, artifact download or server action.

## 1517 — Close shared popup and toolbar menu dependency chain

- 日期：2026-12-18。
- Migrated pinned PopupAction and ToolbarOverflowMenuExtensions plus the shared MenuExtensions contract (theme-aware icon tint, SearchView tint, open-menu tint, menu transaction and long-click action view). The shared MenuExtensions replaces the file-picker-only tint extension; FilePickerDialog retains its one-argument call against the new defaulted API.
- Added the actual popup/action view-binding layouts, shape/check drawables, toolbar overflow state ID, popup style/drop-down placement helpers and the missing secondary-disabled text/error color resources. Reuses the existing RecyclerAdapter, SelectItem, Flexbox dependency, ThemeStore, popupBackground and DrawableUtils.
- Corrected the earlier 1514 summary gap: shared MenuExtensions source is now present on main. Added DropDownPosition JVM regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1516 — Migrate pinned Drawable tint utilities

- 日期：2026-12-18。
- Migrated the pinned DrawableUtils implementation and its state-list/single-color tint mutation extensions. This supplies the actual drawable tint primitive consumed by TitleBar and shared menu UI; it does not create a second tint owner.
- TitleBar/PopupAction still require their remaining popup, binding/layout, Context/WindowInsets and theme dependencies. No tests, Gradle, CI, APK, artifact download or server action.

## 1515 — Migrate pinned Intent JSON handoff extensions

- 日期：2026-12-18。
- Migrated the pinned IntentExtensions owner: JSON extra writing plus typed object/array reads. Reuses the existing `legado-model-runtime` GSON instance and its strict project deserialization helpers; no second serializer or Intent payload store is introduced.
- This is the standalone leaf prerequisite used by HandleFileContract/HandleFileActivity for `otherActions` handoff. The contract/activity pair is still not migrated or claimed closed; HandleFileActivity remains blocked on BaseActivity/VMBaseActivity, ActivityTranslucenceBinding/layout, and the actual host registration. No tests, Gradle, CI, APK, artifact download or server action.

## 1514 — Restore pinned menu tint and toolbar contrast helpers

- 日期：2026-12-18。
- Replaced the file-picker-only Menu.applyTint helper with the shared pinned menu tint owner: Theme-aware action/overflow icon tinting, SearchView tinting, open-menu icon visibility/tint, menu transaction fencing and long-click action-view helper. Existing FilePickerDialog call sites retain the default one-argument API.
- Added the missing toolbar foreground contrast calculation and transparent-navigation-bar projection to the existing theme extension owner, reusing ThemeStore and the already migrated primary/background color accessors. Used platform white/black constants for the pinned MD white/black values to avoid importing an unrelated palette resource bundle.
- BaseActivity still awaits TitleBar, its popup action host, background-image loading and final host integration. No tests, Gradle, CI, APK, artifact download or server action.

## 1513 — Migrate pinned Activity window and system-bar helpers

- 日期：2026-12-18。
- Expanded the existing ActivityExtensions owner with pinned window-size calculation (API 30+ insets-aware, legacy display fallback), fullscreen flags, automatic status/navigation bar colors and icon contrast, keep-screen-on, system-bar toggling and navigation-bar inspection helpers. Retained the existing dialog-fragment helper.
- Added the pinned status-bar scrim color in a dedicated resource file and the View.hideSoftInput() helper used by BaseActivity.finish(); reused existing ColorUtils, getCompatColor and Splitties input-method service.
- The upstream help-document convenience was not copied because this host has no TextDialog implementation; it is not needed by BaseActivity. BaseActivity still awaits TitleBar, ThemeConfig background image, toolbar/menu helpers and theme/system-bar integration. No tests, Gradle, CI, APK, artifact download or server action.

## 1512 — Migrate BaseActivity locale/theme prerequisites

- 日期：2026-12-18。
- Migrated pinned `AppContextWrapper` (locale selection, system-locale fallback, persisted font scale and configuration-context wrapping), `ConfigurationExtensions` (`sysConfiguration` and night-mode projection), and the pinned `Theme` enum required by BaseActivity.
- Restored the exact upstream popup-menu view class names on the existing AppConst owner; retained its current app-context/Android-ID implementation without replacing it.
- These are leaf prerequisites only. BaseActivity still needs its real theme/background, TitleBar, system-bar, toolbar-menu and window utility dependencies; VMBaseActivity, HandleFileContract/HandleFileActivity, binding/layout and Manifest host remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1511 — Close FilePickerDialog theme-extension imports

- 日期：2026-12-18。
- Corrected two source-level import omissions in the newly migrated file-picker UI: explicitly import the Context.isNightTheme extension used by FilePickerDialog, and android.graphics.drawable.GradientDrawable used by FilePickerThemeExtensions.
- This is a narrow source-closure repair to 1510; it does not claim HandleFileActivity/HandleFileContract or BaseActivity host closure. No tests, Gradle, CI, APK, artifact download or server action.

## 1510 — Migrate pinned FilePickerDialog and its resource closure

- 日期：2026-12-17。
- Migrated pinned `FilePickerDialog` (`8364ecf25fea1f3226497dba0f3e87acddc783f7`) and its layouts, file chooser menu, folder icon and selection drawable:
  - `app/src/main/res/layout/dialog_file_chooser.xml` (`6c5f87ae3ac4d5b3f2c627775e51112cd130b47f`)
  - `app/src/main/res/layout/item_file_picker.xml` (`3c491c31982c008e9f4cadb793c7f0d9a73fd7cf`)
  - `app/src/main/res/layout/item_path_picker.xml` (`c6c47c49eb3cd418674baefe7a8ba56c87b6ca6c`)
  - `app/src/main/res/layout/dialog_edit_text.xml` (`a857a3da74d0a248fb0b6e04c8122d636a9c5df2`)
  - `app/src/main/res/menu/file_chooser.xml` (`572fc3e2df232e34ed5c4cdb77e66dd224f4691e`)
  - `app/src/main/res/drawable/shape_radius_1dp.xml` (`d8e0c3f872b8e4c6f069c305b08f90f75c4142f3`)
  - `app/src/main/res/drawable/ic_create_folder_outline.xml` (`8428fd381458c04daddc68c785bcc2c173f74368`)
- Reuses BaseDialogFragment, RecyclerAdapter/ItemViewHolder, FilePickerViewModel, FilePickerIcon, VerticalDivider, TextInputLayout/AutoCompleteTextView, AlertBuilder DSL, ViewBinding delegate, DialogExtensions, ConvertUtils and FileUtils. Added a narrow default-theme Menu.applyTint adapter for the file chooser action icon.
- Replaced missing `AppConfig.isNightTheme` with a Context extension derived from existing `themeMode` and system UI mode for Auto; no fake AppConfig field. Added required strings, palette and toolbar styles.
- This closes FilePickerDialog only. BaseActivity/VMBaseActivity, HandleFileActivity, HandleFileContract and Activity/Manifest host wiring remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1509 — Deduplicate shared dialog theme extensions

- 日期：2026-12-17。
- Reconciled the file-picker theme helper with the already migrated `DialogThemeExtensions.kt`: removed duplicate `Context.accentColor` and `Context.filletBackground` declarations. Those remain owned once by DialogThemeExtensions; FilePickerThemeExtensions now contains only its additional primary/dark/text/popup helpers.
- This is a compile-closure correction to 1508, not a second theme implementation. No tests, Gradle, CI, APK, artifact download or server action.

## 1508 — Migrate pinned file-picker text widgets and theme accessors

- 日期：2026-12-17。
- Migrated pinned `TextInputLayout` (`015e848c35948ebe18848415a99fafaa545a7571`) and `AutoCompleteTextView` (`78fd8884be96b4b4d9f5f918ade714d53b860421`), its dropdown row layout (`2cc6daa2cca855e01e13559085e305dc2789ae92`) and clear icon (`dfa860c0034cc432b72722840a3c11914e6e42db`).
- Added the narrow pinned MaterialValueHelper accessors needed by the already migrated AlertDialog and file-picker widgets: Context accent/primary/dark-theme colors, primary and disabled text colors, rounded dialog background and popup background. The required four Material palette values are pinned upstream values. Existing ThemeStore, ColorUtils, dpToPx, ContextCompat and getCompatColor are reused.
- Added the small View.gone/visible helpers used by AutoCompleteTextView. This closes the custom text-widget dependencies in FilePickerDialog and resolves Context.accentColor/filletBackground references from DialogExtensions. FilePickerDialog itself still has a host mismatch: current AppConfig exposes themeMode but no isNightTheme property; resolve the equivalent pinned theme-state contract before migrating its code. BaseActivity/VMBaseActivity, file-picker layouts/bindings/menu/icon and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1507 — Migrate pinned file-picker divider and accent action widget

- 日期：2026-12-17。
- Migrated pinned `VerticalDivider` (`2ea450d4c59f639a34e246babd22cf3db040a3a8`), its exact `ic_divider` drawable (`21a88f21ad4b351cec4385fa17d0dabf7fcd9e54`) and `AccentBgTextView` (`4cdc562dc71b3aa453a4ebf6780a15272d5040bb`).
- Added the exact upstream `bg_divider_line` and edit-preview accent color values; `accent` resolves to the pinned Material Design `md_pink_800` value (#AD1457). Added the `AccentBgTextView.radius` styleable contract in a dedicated resource file to avoid replacing unrelated host attributes.
- Reuses existing `Selector`, `ThemeStore`, `ColorUtils`, `dpToPx` and `Context.getCompatColor`; no duplicate conversion/theme implementation added. This closes two concrete FilePickerDialog widget dependencies. The file-picker layouts/bindings, remaining custom text widgets, menu/icon, BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1506 — Migrate pinned alert DSL and lifecycle-safe ViewBinding delegates

- 日期：2026-12-17。
- Migrated pinned `AlertBuilder` (`e791566303d6328eb5c06358ba4a7af6ae58ed70`), `AndroidAlertBuilder` (`0998ce5d5cc3a8945e0d532748b97bbbafb4caca`), `AndroidDialogs` (`7690a47c32184cb4ae2520397d11b8ab53f3c787`) and the three pinned ViewBinding delegate files (`321181022265ddcdbbd34700f9b82f78c1b52791`, `fb713cd6689625b35636961d3810a7aec9c79404`, `10a23ce3c67da6e0e55a7cf466755fc67d64eb99`).
- This restores the upstream Context/Fragment alert DSL used by FilePickerDialog and the Fragment/Activity binding delegates with lifecycle cleanup. The builder retains standard AlertDialog button/list/callback behavior and uses the already migrated AlertDialog.applyTint path.
- The optional upstream E-Ink alert border branch was omitted because this host has no E-Ink mode setting or matching border resources; normal dialog creation/show/tint behavior remains. Added the missing `yes`/`no` string resource keys required by AlertBuilder. Existing AndroidX AppCompat/Fragment/Core, lifecycle and Material dependencies are reused.
- FilePickerDialog itself is not yet migrated: it still needs the file-picker layouts/bindings, VerticalDivider drawable/color, custom AccentBgTextView/TextInputLayout/AutoCompleteTextView and remaining file chooser menu/icon resources. BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1505 — Close BaseDialogFragment view ID resource contract

- 日期：2026-12-17。
- Restored the `io.legado.app.R` import required by the pinned BaseDialogFragment's `R.id.vw_bg` lookup and added the shared `vw_bg` ID resource declaration. The ID is a resource contract only; it does not invent a layout or alter the dialog's normal path.
- Source/resource-only correction. No tests, Gradle, CI, APK, artifact download or server action.

## 1504 — Migrate pinned dialog fragment base lifecycle

- 日期：2026-12-17。
- Migrated pinned `BaseDialogFragment` (`59ea92f26028fa1b17e53f3a338e7fac6875796e`) and the exact narrow `View.disableAutoFill()` behavior extracted from pinned `ViewExtensions.kt` (`c2f7169ba4348959925b8725e1a04479e9003eb7`). This restores DialogFragment layout construction, duplicate-show fencing, lifecycle callback ordering, dismiss handling/configuration recreation behavior, coroutine execution helper, live-bus hook and TextInputLayout parent lookup.
- The current Badcat host does not implement Legado's `AppConfig.isEInkMode` or the three E-Ink dialog border resources. That optional branch is explicitly deferred; normal dialog background, soft-keyboard adaptation, autofill exclusion and lifecycle behavior remain. The background lookup passes the actual Fragment context to ThemeStore instead of relying on an uninstalled global app-context owner.
- This closes BaseDialogFragment's normal-use dependency for FilePickerDialog. BaseActivity/VMBaseActivity and FilePickerDialog's generated binding/layout, custom widgets, alert/theme/viewbinding helpers and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1503 — Migrate pinned RecyclerView adapter substrate

- 日期：2026-12-17。
- Migrated pinned `RecyclerAdapter` (`f0741c88b330bbb1932124d9389453c69c472250`), `ItemViewHolder` (`da57d462752e79d11a31beda5ca0674f2661a53b`), `ItemAnimation` (`2285c824245787c55e788c61da7f99efe578c644`), `CoroutineExtensions` (`2f6c1400b89d6659891b599775eaa7290ee27d4e`) and the original `FilePickerIcon.java` image-byte asset (`138b2be3e6474b821e01db636dafbaa0e97bf3d5`).
- The adapter retains header/footer handling, typed ViewBinding holders, item click/long-click callbacks, DiffUtil update/version fencing, drag/update pause state, GridLayoutManager span sizing and item animations. Reused the current app Coroutine wrapper and added the missing pinned timeout/cancellation helpers.
- The only source adaptation replaces the absent Splitties Views `onLongClick` extension with Android's equivalent `setOnLongClickListener`, preserving the callback's Boolean consumed result and returning false when the item no longer exists. No extra dependency or parallel adapter was introduced.
- These files close reusable adapter/animation/icon prerequisites for FilePickerDialog; BaseDialogFragment, BaseActivity/VMBaseActivity, FilePickerDialog's generated bindings/layouts, custom widget dependencies and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1502 — Migrate pinned file-flow ViewModel substrate

- 日期：2026-12-17。
- Migrated the pinned `BaseViewModel` (`92edd1bc0209e14db179f8c769f8c93f70906c03`), `HandleFileViewModel` (`6eb110db1c37255299e38b62b3a560e129d82494`) and `FilePickerViewModel` (`d444f49d1a52fa39d2488aad895ff265fe89d1a8`). The two feature ViewModels retain the upstream upload, local DocumentFile/file save, directory listing/filtering, folder creation and LiveData update/error paths.
- The current Badcat tree has no `io.legado.app.App` Application subclass. The BaseViewModel context accessor therefore uses its existing AndroidViewModel Application instance directly (`getApplication<Application>()`), preserving the context owner without inventing/registering a second Application class. It reuses the existing Coroutine wrapper, DirectLinkUpload, DocumentFile, FileUtils, URI/file helpers, NoStackTraceException and toast helper.
- This closes only the ViewModel layer. HandleFileContract/HandleFileActivity/FilePickerDialog remain blocked by the absent BaseActivity/VMBaseActivity, BaseDialogFragment, view-binding layouts, adapter/widget dependencies and their resources; no placeholder host was added. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1501 — Migrate pinned permission runtime and activity host

- 日期：2026-12-17。
- Migrated the exact pinned upstream `Request.kt` (`64795f721b7da8a87ab9282b5223cda85990e6d4`), `RequestManager.kt` (`734805556f107f810b81b26a4531f8efaddaa5b2`), `PermissionsCompat.kt` (`c29eb31d778f21d9856f53c080dc2900ff53c3e5`) and `PermissionActivity.kt` (`7b783173beff091adfad7cf2216af0648655b973`). This restores queued permission requests, callback delivery, Android runtime permission requests and the special settings routes for storage management, notifications, battery optimization and overlay access.
- Reused existing `RequestPlugins`, `Permissions`, callback interfaces, `ActivityResult.kt`, `DialogExtensions.applyTint()`, `AppLog`, `toastOnUi`, `Context.startActivity` and `NoStackTraceException`; no duplicate helper/owner was introduced.
- Registered the non-exported `PermissionActivity` in the manifest with the pinned translucent AppCompat DayNight theme. Added the six permission declarations used by the migrated runtime and the four required Chinese UI strings. The theme resource reproduces the pinned upstream Activity.Permission window behavior.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action. This closes the permission runtime/host dependency layer, not the remaining HandleFileActivity/file-picker UI chain; no runtime behavior or build success is claimed.

## 1500 — Close pinned AlertDialog tint dependency substrate

- 日期：2026-12-17。
- Migrated the exact pinned upstream `TintHelper.kt` (blob `055b048210c3e2684dc06802324b7fa7167cc9f9`) and `DialogExtensions.kt` (blob `7bf4e91ec91febe1607b2dc64107dba75646d91a`), including `AlertDialog.applyTint()`, input-method/layout helpers and dialog system-bar/screen-on helpers.
- Added the exact 20 tint color resource names/values consumed by `TintHelper` in a dedicated resource file, avoiding wholesale import of the upstream colors.xml and duplicate existing app color definitions.
- Added the three required Context theme extensions (`accentColor`, `backgroundColor`, `filletBackground`) reusing pinned `ThemeStore` and existing `dpToPx`. Added the two narrow View tint extensions consumed by DialogExtensions. Since current Badcat `AppConfig` has no upstream `isNightTheme` property, their default uses Android's resolved `uiMode`; this is an explicit host adaptation, not a second theme-state owner.
- This closes the tint/theme source dependency required by PermissionActivity's `AlertDialog.applyTint()`. It does not migrate PermissionActivity, Request/RequestManager/PermissionsCompat, Manifest registration, or claim runtime/build validation. No tests, Gradle, CI, APK, artifact download or server action.

## 1499 — Migrate pinned theme selector and preference substrate

- 日期：2026-12-17。
- Migrated exact pinned upstream `Selector.kt` (`f9985528f73a4eeceba8606e40e0ec54f1ac709a`), `ThemeStore.kt` (`31024a1992b6ba4956cf4f8dca8fb06fe79702b7`), `ThemeUtils.kt` (`4599942f142380a8dbd44aaf803dae7b87e2f4a1`) and `ThemeStorePrefKeys.kt` (`47161032675db591e4c161efb9f6f826720c435f`).
- These are real prerequisites for upstream `DialogExtensions.applyTint()`: selector state-list construction, persisted theme color access and theme-attribute resolution. Existing `ColorUtils` is reused. This dependency-layer migration does not claim `AlertDialog.applyTint()`, `TintHelper`, context theme extensions, theme resources or PermissionActivity complete.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action.

## 1498 — Migrate pinned coroutine Activity Result launcher adapter

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.utils.ActivityResult.kt` (blob `06d6dc47a058f1df274c78cb7432f25333e9ad76`). This supplies `AppCompatActivity.registerForActivityResult(contract)` as a suspendable launcher, preserving the upstream continuation/resume, launch-options, unregister and contract access behavior.
- This closes the missing Activity Result await-adapter dependency referenced by `PermissionActivity`; it does not close `PermissionActivity` or the permission runtime. The remaining known blocker is `AlertDialog.applyTint()` and its pinned theme/selector dependencies, which are absent from this main tree. No substitute tint implementation or placeholder was introduced.
- Source-only migration. No runtime test, Gradle, CI, APK, artifact download or server action was performed.

## 1497 — Migrate pinned DirectLinkUpload and default rules

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.DirectLinkUpload` implementation (upstream blob `43f488b224f56dfb77d8796e8258997caf90062d`) and `defaultData/directLinkUpload.json` (blob `e18238118b17d9098c44d25b193c6cd1927f17e3`). Reuses existing ACache, GSON, FileUtils, ZipUtils, externalCache, NoStackTraceException, AnalyzeRule and the existing AnalyzeUrl.upload multipart transport; no parallel HTTP owner introduced.
- Added JVM contract source for Rule defaults, compression/expiry fields and summary projection. Not executed. This closes the upload service dependency used by HandleFileViewModel at source level, but does not close file picker/activity host or claim runtime validation.
- No Gradle, CI, APK, artifact download or server action.

## 1496 — Migrate pinned permission contracts and registry

- 日期：2026-12-17。
- Migrated the pinned permission API leaf contracts: OnErrorCallback, OnPermissionsDeniedCallback, OnPermissionsGrantedCallback, OnPermissionsResultCallback, OnRequestPermissionsResultCallback, RequestPlugins and Permissions (including exact permission strings, group membership/order and Android R storage-permission selection) from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Added JVM contract regression source for exact permission names and stable group membership/order. Not executed. This is only the permission API/registry layer; Request, RequestManager, PermissionActivity and PermissionsCompat remain unmigrated, so HandleFileActivity is not yet closed.
- No Gradle, CI, APK, artifact download or server action.

## 1495 — Migrate pinned activity-result contracts

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.utils.ActivityResultContracts.kt` source from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9. Includes the nullable-launch convenience extension, image selection contract with ACTION_GET_CONTENT/PickVisualMedia fallback and request-code/result preservation, plus the generic StartActivityContract.
- This closes the missing image-picker contract dependency used by HandleFileActivity; it does not claim HandleFileActivity or file-picker flow is migrated. The source depends on AndroidX Activity Result APIs already referenced by the pinned Android app; no duplicate picker implementation was added. No dedicated runtime test was executed or added in this source-only migration.
- Next: migrate and close HandleFileActivity's true dependencies in order (permission API, Base/VM activity host, file picker UI/viewmodel, layouts/resources, and upload flow); do not introduce placeholder host classes. No Gradle, CI, APK, artifact download or server action.

## 1494 — Migrate pinned IntentData handoff store

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.IntentData` implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9 (upstream blob `9e6bcb360aa0f2cf90a939d4313c9df5649a7df0`). Preserves synchronized keyed/generated-key put, nullable input behavior, typed one-shot get/removal and UUID keys without changing its in-memory ownership semantics.
- Added JVM contract regression source for keyed and generated-key values, one-shot consumption, null handling and replacement. Tests have not been executed.
- Dependency inventory correction: current main already contains `RealPathUtil`, `Context.externalFiles`, URI read/write/stream/PFD helpers and `SelectItem<T>`; these must be reused. `HandleFileContract` remains open because `HandleFileActivity` and its real UI dependencies are not yet migrated. BottomWebViewDialog remains blocked by its remaining UI/layout/import/download dependencies. No Gradle, CI, APK, artifact download or server action.

## 1493 — Migrate pinned generic SelectItem dialog contract

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.lib.dialogs.SelectItem<T>` data class (blob `71a8f613a45a6b57673cbe09d5352637d4cf2ef4`) into the app module. It preserves generic typed values, nullable values, title and title-based toString() behavior; no selector implementation or UI behavior is fabricated.
- Added JVM contract regression source for generic, nullable and structured values. Tests have not been executed.
- This closes only the leaf SelectItem type required by HandleFileContract and BottomWebViewDialog. HandleFileContract still requires HandleFileActivity, IntentData, RealPathUtil, externalFiles and URI/file helpers; BottomWebViewDialog still has additional missing bindings, online-import flow, HTTP/download/UI dependencies. SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK action.
 
## 1492 — Close BottomWebViewDialog dependency inventory before host migration

- 日期：2026-12-17。
- Rechecked the pinned BottomWebViewDialog (1363 lines) and VerificationCodeDialog against the current main tree. Confirmed WebViewPool, PooledWebView, WebJsExtensions and WebCacheManager already exist; WebCacheManager delegates to the existing CacheManager facade, so these are not missing migrations.
- BottomWebViewDialog remains blocked by absent DialogWebViewBinding/layout, OnLineImportActivity, HandleFileContract, NoStackTraceException, HTTP response helpers, selector types, Download, ACache/GSON/serialization helpers and UI extensions. VerificationCodeDialog separately requires BaseDialogFragment, its binding/layout, VerificationCodeViewModel, ImageProvider, PhotoDialog, alert/theme/viewbinding helpers. VerificationCodeActivity requires BaseActivity and ActivityTranslucenceBinding.
- No placeholder or duplicate HTTP/Cookie/WebView owner was introduced. SourceVerificationUiHost remains uninstalled; verification stays fail-closed. No source migration is claimed in this inventory record. Tests, Gradle, CI and APK were not run.
 
## 1491 — Migrate pinned WebJsExtensions asynchronous WebView bridge

- 日期：2026-12-17。
- Migrated the pinned WebJsExtensions implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a into its original package, retaining its RssJsExtensions inheritance, weak WebView/callback references, navigation coroutine context, config forwarding, asynchronous request dispatch, CacheManager in-memory result handoff, JavaScript success/error callbacks, synchronous JavaScript API wrappers and both complete injection scripts.
- Unified nameJava, nameCache, nameSource and nameBasic with WebViewJavascriptInterfaceNames, the exact registry already used by WebViewPool.release() for interface cleanup. This prevents per-class random bridge names from escaping pooled-WebView cleanup. Added a registry-owned result callback name while retaining the pinned random URL and JS injection structure.
- Added source-contract regression coverage for request dispatch, all async bridge operations, cache callback handoff, injection scripts and pool-name consistency. Tests have not been executed.
- This migrates the bridge implementation only. BackstageWebView still fails closed for rule mode; BottomWebViewDialog installation, VerificationCodeActivity and SourceVerificationUiHost lifecycle remain open. No Gradle, CI, APK, artifact download or server action.

## 1490 — Migrate pinned RssJsExtensions host bridge

- 日期：2026-12-17。
- Migrated the pinned `RssJsExtensions` implementation into its original package, preserving weak Activity/source ownership, source `put/get` helpers, search/add-book/photo actions, login routing, RSS/search/explore navigation, active reader Book/Chapter selection and AnalyzeRule content/URL APIs.
- This is the RSS/reader host superclass only. `WebJsExtensions` request callback bridge, BottomWebViewDialog, VerificationCodeActivity host installation and browser/captcha end-to-end lifecycle remain open. No UI host is installed by this change; verification remains fail-closed.
- Added source-contract regression coverage for the migrated host API and routing anchors. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1489 — Restore verification attempt/result coordination

- 日期：2026-12-17。
- Migrated the pinned `VerificationResult` variants, `VerificationFlightRegistry`, source/host-scoped flight key normalization, owner/waiter coalescing, retry-on-abandon, failure propagation, timeout, cancellation and lease cleanup.
- Restored `SourceVerificationHelp` attempt lifecycle: unique result keys, waiter thread wakeup, UI close callback attachment, cancellation cleanup, `checkResult`/`setResult`/`getResult`/`clearResult`, and the pinned Response/Refetch behavior.
- Replaced direct Activity launches with an explicit lifecycle-bound `SourceVerificationUiHost` registry. No host is installed yet; browser/captcha requests therefore fail closed with a clear error instead of fabricating an empty response or successful verification. The real WebJsExtensions/BottomWebViewDialog/VerificationCodeActivity UI owner remains open.
- Restored the `JsExtensions` imports and call-site types for `SourceVerificationHelp` and `VerificationResult`.
- Added unit regression sources for coalescing, abandonment/retry, failure propagation, host-key normalization and flight eligibility. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1488 — Restore the pinned JavaScript ThemeConfig projection

- 日期：2026-12-17。
- Migrated the exact `ThemeConfig.getDurConfig(context)` day/night projection used by `JsExtensions`, including the pinned `Config` field set, equality/hash behavior and `toMap()` keys. Restored the eight pinned Material Design fallback color resources used when preferences are absent.
- This closes the JavaScript theme-config read projection only; the broader theme editor/apply lifecycle (custom theme import/export, background image download/cache, activity recreation) is not claimed as migrated.
- Removed unused `SourceVerificationHelp` and `VerificationResult` imports from the current `JsExtensions` interface; its active browser/verification path is through `RhinoSourceHostCapabilities`, whose interactive UI methods remain fail-closed. The pinned verification attempt/result lifecycle is still open and must not be considered complete.
- Added a unit regression source for the exact `Config.toMap()` field names and nullable background path. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1487 — Migrate BookSource SourceHelp onto the existing Room catalog

- 日期：2026-12-17。
- Added atomic `LegadoRoomBookSourceCatalog.removeAll()`: it validates every requested typed BookSource row, raw JSON extension and SearchBook child snapshot before the first cascade delete. If any later target is inconsistent, the transaction rolls back and earlier sources remain intact.
- Added `adjustSortNumber()` through the catalog's lossless persist path. It repairs duplicate/out-of-range customOrder values while retaining unknown BookSource JSON fields. `FileBookSourceCatalog` exposes both operations.
- Migrated the supported BookSource portion of `SourceHelp`: key lookup materializes the actual app `BookSource` from retained rawJson and checks identity; insert applies the pinned 18+ host list; enable, single/bulk delete, BookSourcePart delete and order repair use the existing Room writer. Successful deletion then clears SourceConfig-owned keys, shared JS globals and AppCacheManager source variables.
- RSS CRUD remains fail-closed because no RSS catalog/article writer exists. Video playback remains fail-closed because its UI/service owner is absent. The pinned active-reader fallback through ReadBook/AudioPlay/ReadManga is not claimed; current lookup requires an explicit source key.
- Added Room instrumentation regression sources for atomic multi-source deletion and order repair preserving unknown JSON. Tests have not been executed. The 18+ domain asset was migrated from the pinned commit.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1486 — Restore SourceConfig with live catalog ownership

- 日期：2026-12-17。
- Migrated pinned `SourceConfig` score APIs (`setBookScore`, `getBookScore`, `getSourceScore`) and source-owned preference cleanup. The cleanup derives protected source identities from the existing Room-backed `FileBookSourceCatalog`, then applies the pinned longest-known-source-prefix ownership rule so overlapping source names do not delete another source's score keys.
- Catalog read failure now aborts preference cleanup; it never treats an unreadable catalog as empty. No new database/table or second source writer was introduced.
- Added pure unit regression sources for overlapping source prefixes, protected owners and empty removal. Tests have not been executed.
- `SourceHelp` itself remains open: it also owns source lookup/CRUD, 18+ import filtering, sorting, cache/shared-global invalidation and active reader source selection. Current tree lacks the pinned `ReadBook`/`AudioPlay`/`ReadManga` context owners and an RSS catalog writer; those gaps must be handled explicitly rather than hidden behind a partial same-name facade.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1485 — Restore pooled BackstageWebView and source-aware host dispatch

- 日期：2026-12-17。
- Migrated the pinned non-rule WebView service stack: `WebViewRequestConfig`, `VisibleWebView`, `PooledWebView`, `WebViewPool`, `WebSettingsExtensions` and `BackstageWebView`. Request configuration moves User-Agent into WebSettings and strips the CookieStore internal marker and proxy header from additional request headers. The pool removes stale pinned JavaScript interface names before reuse.
- `RhinoSafeSourceJavaExtensions` now carries the current source's retained `rawJson` and navigation context to `RhinoSourceHostCapabilities`. The SharedPreferences host materializes the actual app `BookSource`, verifies `getKey() == sourceId`, obtains `getHeaderMap(true)`, and routes `webView`, `webViewGetSource` and `webViewGetOverrideUrl` through `BackstageWebView`. The source ID remains the CookieStore synchronization tag; no second OkHttp client or CookieStore was introduced.
- `BackstageWebView(isRule=true)` deliberately remains fail-closed. The pinned `WebJsExtensions`/`RssJsExtensions` JavaScript rule bridge has not been migrated; no reduced same-name bridge or silent-success placeholder was added.
- Added unit regression sources for WebView header filtering/preload eligibility and Android instrumentation sources for source-aware HTML/JavaScript evaluation and pooled interface-name cleanup. Tests have not been executed.
- Remaining `JsExtensions` service dependencies absent from the current tree include `SourceHelp`, `SourceVerificationHelp`, `VerificationResult`, `BatchContentContext`, `ThemeConfig`, `OnLineImportActivity` and `BottomWebViewDialog`. Their real call contracts and UI/service ownership remain open; do not replace them with empty classes or `Any?`.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1484 — Restore HTML GlideImageGetter, SVG/data-URI and GIF lifecycle

- 日期：2026-12-17。
- Migrated the pinned `GlideImageGetter` HTML ImageGetter: inline SVG/data-URI decoding through existing `SvgUtils`, UrlOption parsing/width/style alignment, cached Glide targets, sourceOrigin option, GIF animation lifecycle, TextView invalidation/layout notification and lifecycle-bound requests.
- The pinned appDb facade in this repository intentionally has no `bookSourceDao`; the getter resolves its real `BookSource` from the already-installed `MangaImageContext` (which is materialized from the retained raw BookSource JSON by `BadcatReadingEngineRegistry.installMangaContext(book)`). No second Room owner or blocking DB lookup was added.
- Corrected the Glide module's `java.io.File` import for its existing String→File registration and clarified the Data URL loader's explicit-false-only option behavior.
- Added an instrumentation regression source for inline SVG data URI bounds. Tests have not been executed. There is still no active manga/HTML reader call site in this repository to install/clear the context or own the getter lifecycle; the helper itself is migrated, but UI hookup is not claimed complete.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1483 — Restore Glide public loader options and ImageLoader facade

- 日期：2026-12-17。
- Restored the pinned `OkHttpModelLoader` option/loader ABI and `OkHttpModeLoaderFactory` name as adapters to `SharedGlideUrlModelLoader`. Existing `loadOnlyWifi`, `sourceOrigin` and `manga` options now resolve to the same shared-transport options; Glide registration uses the pinned factory facade, not a second loader/client.
- Migrated the pinned `ImageLoader` facade for path auto-detection, Fragment/Lifecycle requests, Bitmap loads with sourceOrigin, File loads and Drawable/Uri/Bitmap/ByteArray/resource overloads. Added the pinned `RequestManager.lifecycle(Lifecycle)` observer adapter.
- Corrected `LegadoDataUrlLoader` option semantics to match upstream: unspecified manga option still accepts data: URLs; only an explicit `mangaOption=false` declines the model. The Data URL instrumentation regression now exercises the default option path; added unit source for unspecified/false option selection.
- The repository still has no local `GlideImageGetter`/HTML reader call site or manga-reader lifecycle to install/clear the image context. Those UI host connections remain open; no placeholder call site was invented.
- Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1482 — Restore async bitmap recycling and manga image progress callbacks

- 日期：2026-12-17。
- Migrated the pinned process-wide single-thread `globalExecutor` and `AsyncRecycleBitmapPool`; Glide bitmap `put()` now returns after queueing the recycle operation, while the underlying `BitmapPool` still owns all other pool methods.
- Restored pinned Glide memory sizing, the async bitmap pool, ImageDecoder bitmap support, disk-cache sizing and release log-level policy in `BadcatGlideModule`. The module initializes the app's real `AppConst`/`AppConfig` host context before reading preferences.
- Migrated `OnProgressListener`, `ProgressManager` and `ProgressResponseBody`. URL-option suffixes are normalized using the same public `AnalyzeUrl.paramPattern`; callbacks are posted to the main looper and completion removes the listener.
- Manga Glide requests now wrap the existing caller-owned response body with `ProgressResponseBody` and acquire the already-installed source-keyed `AnalyzeUrlHttpRuntime` limiter before transport. This matches pinned `okHttpClientManga` behavior without adding an interceptor, client or CookieStore.
- Added instrumentation regression sources for off-caller-thread bitmap recycling and URL-option-aware manga progress completion/removal. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1481 — Restore manga image decoding and data-URI loading over the shared transport

- 日期：2026-12-17。
- Migrated the pinned `ImageUtils.decode/skipDecode` dispatch for real `BaseSource`, `Book`, `BookSource` and `RssSource` instances. Image-decode scripts receive the pinned `book`, `result` and `src` bindings; Rhino execution remains on the owning coroutine context.
- Added an atomic `MangaImageContext` containing the app's actual `Book` and `BookSource` objects. `BadcatReadingEngineRegistry.installMangaContext(book)` locates the source by `book.origin`, materializes the real pinned app `BookSource` from the catalog's untouched `rawJson`, and verifies its source identity. The engine DTO is only a lookup descriptor, never passed to `BaseSource.evalJS`.
- `SharedGlideUrlDataFetcher` now handles `mangaOption`: it builds the pinned `AnalyzeUrl.getGlideUrl()` context from the active Book/BookSource, forwards its resolved headers/cookies through the same `SourceRequestClient.executeOwned()`, keeps the live response owner for undecoded streams, and runs `ImageUtils.decode(..., isCover=false, source, book)` for configured manga image rules. No second OkHttp client or CookieStore is created.
- Migrated and registered `LegadoDataUrlLoader` for `String → InputStream` only when `mangaOption` is enabled. It uses `AnalyzeUrl.getByteArrayAwait()`, the same live manga context and `ImageUtils` decoder, with coroutine/stream cancellation.
- Added regression sources for actual BookSource materialization, manga GlideUrl shared transport/headers/cookies, data-URI Glide decode and ImageUtils no-rule passthrough. Tests have not been executed. The current repository has no manga reader UI call site yet; the explicit context-install/clear API is ready for that later integration. Full `ReadManga` reader lifecycle/UI is not claimed complete.
- Static source review only. No Gradle, CI, APK, artifact download or server action.

## 1480 — Restore GlideUrl fetcher over the shared transport

- 日期：2026-12-17。
- Registered a dedicated `GlideUrl → InputStream` ModelLoader/DataFetcher instead of Glide's default URLConnection fetcher. It sends the live `GlideUrl` headers through the installed `SourceRequestClient.executeOwned()`, uses the existing CookieStore keying, and closes/cancels the caller-owned response with Glide lifecycle callbacks. No OkHttp client or CookieStore is created.
- Restored `loadOnlyWifi` and `sourceOrigin` options. When sourceOrigin is supplied, the loader resolves the installed ReadingEngine source and delegates to its existing source-aware `fetchCoverImage()` path, preserving source `coverDecodeJs`. The ReadingEngine factory now publishes the already-created engine for this loader; it does not construct another engine or transport.
- Migrated pinned String-to-File `FilePathLoader` and registered it ahead of Glide's default loader.
- Added instrumentation regression sources for direct shared-transport GlideUrl loading and sourceOrigin/coverDecodeJs delegation, plus FilePathLoader unit sources. Tests have not been executed. `mangaOption` remains explicitly fail-closed until the pinned `ReadManga.book` decoder host is migrated; `LegadoDataUrlLoader`, async bitmap-pool recycling and progress callbacks also remain open. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1479 — Complete Media3 DataSpec method and raw-byte body transport

- 日期：2026-12-17。
- Appended replayable `SourceHttpRequest.bodyBytes` without changing existing positional constructor arguments. `OkHttpSourceRequestClient` now snapshots raw bytes into a repeatable OkHttp RequestBody and sends only an explicitly supplied Content-Type; no charset conversion or string-body coercion is applied. Conflicting string/raw/multipart bodies are rejected.
- Media3 `SharedTransportHttpDataSource` now dispatches GET, POST and HEAD DataSpecs through the same `executeOwned()` transport. POST payloads are copied as raw bytes; GET/HEAD bodies fail explicitly rather than being silently dropped. Existing Range, CookieStore, cancellation and response-owner behavior is retained.
- Added DataSource regression sources for POST binary bytes and HEAD, plus an integration-contract local HTTP fixture that checks exact binary bytes received by OkHttp. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1478 — Migrate Media3 HTTP playback onto the shared owned-response transport

- 日期：2026-12-17。
- Added `SharedTransportHttpDataSource`, a Media3 `HttpDataSource` backed exclusively by the installed `SourceRequestClient.executeOwned()`. The synchronous `open()` contract is bridged on `Dispatchers.IO`; `close()` cancels a pending coroutine/Call or the handed-off live response body. No stock `OkHttpDataSource.Factory`, new `OkHttpClient`, or second CookieStore is created.
- Implemented DataSpec Range generation, 206 range validation, local skip when a server ignores Range with 200, gzip/identity negotiation, response status/header/final-URI/content-length exposure, bounded error-body capture, transfer callbacks, and caller-owned response cleanup. The first playback adapter intentionally accepts GET without a body; DataSpec POST/HEAD and binary POST-body parity remain open.
- Restored the pinned ExoPlayer player/media-source factory path and a 100 MiB `SimpleCache`/LRU `CacheDataSource` chain, with `DefaultDataSource` preserving local file/content URI dispatch. Added the explicit Media3 database dependency. ResolvingDataSource runs before the cache so the encoded URL is normalized before cache lookup.
- Added regression sources for 206 Range, 200 Range fallback, open-ended Range, 416 status mapping and close-during-open cancellation. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1477 — Restore pinned ResolvingDataSource URL/header resolution

- Added a production ResolvingDataSource.Factory adapter that unwraps the pinned 🚧 + Gson header payload before the supplied upstream DataSource opens. It merges MediaItem headers over existing DataSpec headers and preserves position, length, key, flags and customData. Malformed header JSON follows upstream behavior: strip the encoded suffix and continue without decoded headers.
- The factory accepts its upstream DataSource.Factory from the caller and owns no HTTP client. This does not yet supply the required shared SourceRequestClient network factory, Range/status/response-owner lifecycle or the 100 MiB cache chain; those remain open.
- Added unit regression sources for delimiter removal, header precedence, metadata preservation, plain URLs and malformed JSON. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1476 — Restore pinned MediaItem URL+headers encoding

- Replaced AnalyzeUrl.getMediaItem()'s URI-only result with the pinned ExoPlayerHelper.createMediaItem(url, headers) contract. The URL is followed by the upstream 🚧 delimiter and Gson JSON Map<String,String>; AnalyzeUrl first applies its existing CookieStore/header merge.
- Added the original-package ExoPlayerHelper.createMediaItem() adapter and regression tests for ordered headers and empty headers. This is the MediaItem encoding slice only: ResolvingDataSource, shared SourceRequestClient-backed Media3 network DataSource, Range/close cancellation and the 100 MiB cache chain remain open. No independent OkHttp client is created.
- Static source review only. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1475 — Migrate pinned InputStreamDataSource and Media3 dependency baseline

- Migrated the pinned Legado `InputStreamDataSource` implementation under the original package, preserving DataSpec position/length handling, transfer lifecycle callbacks, unknown-length EOF behavior and known-length truncation errors. The DataSource owns only the supplied InputStream; it does not create an HTTP client.
- Added the pinned Media3 1.10.1 `media3-exoplayer` and `media3-datasource-okhttp` dependencies, matching the fixed upstream version catalog. Added Android instrumentation regression source for range reads, unknown-length streams and premature EOF.
- This closes the reusable stream adapter/dependency foundation only. It does not yet migrate `ExoPlayerHelper`, the URL+headers MediaItem encoding/ResolvingDataSource, HTTP/cache lifecycle, or the shared-transport-backed Media3 network DataSource. Do not wire Media3's stock OkHttpDataSource.Factory to a new client; the next step must adapt the existing `SourceRequestClient.executeOwned()` response lifecycle.
- Static source review only; instrumentation tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1474 — Preserve source login headers for caller-owned live responses

- Extended `SourceLoginSessionRequestClient` to apply the same pinned source/login/URL-option header merge before delegating `executeOwned()`. This keeps authentication semantics intact for streaming consumers that take ownership of the live OkHttp Call/ResponseBody, including the upcoming Media3 DataSource host.
- Added regression source asserting saved login headers reach the owned request and the exact live response owner is returned unchanged. No additional client is created by the production adapter.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1473 — Restore AnalyzeUrl GlideUrl headers over the shared image request path

- Migrated the pinned public `AnalyzeUrl.getGlideUrl(): GlideUrl` behavior and `GlideHeaders` adapter. It calls the same AnalyzeUrl cookie merge and exposes the resolved URL plus source/URL-option headers to Glide without copying away the live header map.
- Added a focused regression source covering the resolved image URL, source Referer/User-Agent headers and URL-option headers. The app's existing `SourceCoverModel → ReadingEngine.fetchCoverImage → SourceHttpGateway` image path remains the production shared-transport route; no parallel OkHttp client or CookieStore was added.
- Media3 playback is still not closed: the current local `getMediaItem()` returns a URI-only MediaItem and the pinned ExoPlayer header transport/cache stack has not been migrated. Full pinned Glide fetcher/decoder option parity also remains open.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1472 — Migrate AnalyzeUrl multipart upload through the shared transport

- Added a typed multipart-part contract to SourceHttpRequest at the end of the data class to preserve existing positional constructor compatibility. File-backed parts are reopened for each write; ByteArray and String payloads are replayable across retries; ordinary fields, names, filenames, MIME types and multipart subtype are retained.
- The existing OkHttpSourceRequestClient builds MultipartBody and executes it through its existing per-proxy client, CookieStore/CookieJar, redirect, timeout and retry path. Ambiguous simultaneous string-body and multipart requests are rejected.
- AnalyzeUrl.upload() parses the pinned JSON form map, replaces the exact fileRequest marker with supplied file metadata, preserves other file/map and scalar fields, forces POST, enters the shared source limiter and returns the actual StrResponse through SharedHttpHelperAdapter. No second client or one-shot stream is introduced.
- Added transport-body and app-dispatch regression sources. Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action. Glide/media, WebView/webJs and remaining response/error timing parity remain open.

## 1471 — Preserve mutable AnalyzeUrl headerMap and CookieStore semantics

- Request creation now replays JS-visible `headerMap` additions, edits and removals into the shared SourceRequestFactory while keeping the source-level `proxy` field separate from URL-option/script-added ordinary headers.
- Restored AnalyzeUrl's per-request CookieStore merge and CookieJar marker behavior through the existing app CookieStore facade, which is backed by the same persistent/session store used by the shared source transport. No second cookie database or HTTP client is introduced.
- Added regression source for mutable header-map changes and updated shared-transport tests to install/reset a fake CookieStore backend. Tests have not been executed.
- Static source review only. Glide request headers/media integration, multipart, WebView/webJs and full response/error timing remain open; no Gradle/test/CI/APK or server action.

## 1470 — Migrate AnalyzeUrl UrlOption and network-option helpers

- Added the pinned nested `AnalyzeUrl.UrlOption` class and public `AnalyzeUrl.paramPattern` ABI, including headers/body coercion, retry/type/webView/webJs, timeout, redirect, dnsIp/resolveIp, js/bodyJs, serverID and WebView delay accessors.
- Migrated the pinned `AnalyzeUrlNetworkOptions.kt` helper implementation for timeout/boolean parsing, IPv4/IPv6 dnsIp parsing, scoped DNS, proxy incompatibility, redirect-before-WebView decision and derived timeout policy. Actual source requests continue to use the existing SourceRequestFactory/SourceRequestClient policy path; these helpers do not instantiate a new client owner.
- Added regression source for UrlOption getters/setters and coercion boundaries. Tests have not been executed.
- Static source review only; no Gradle compile/test, Cronet artifact download, CI, APK or server action. Mutable headerMap, multipart, Glide/media, WebView/webJs and complete AnalyzeUrl response/error timing remain open.

## 1469 — Restore the AnalyzeUrl app call-site adapter over shared transport

- Added the fixed-package `io.legado.app.model.analyzeRule.AnalyzeUrl` app runtime entry used by existing `JsExtensions.kt` call sites (`ajax`, `ajaxAll`, `ajaxTestAll`, `connect`, downloads, archive fetches and font fetches). It binds the real `BaseSource`, `Book`, `BookChapter`, Rhino script scope, source variables and request context.
- URL initialization now runs pinned `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, URL-option parsing/page tokens and URL-option `js` before query/form encoding. Normal text, binary `type`, raw Response and InputStream calls use the installed `SourceRequestClient` via `SharedHttpHelperAdapter`; the same app factory-owned transport, CookieStore and source limiter are reused.
- `BadcatReadingEngineFactory.create()` installs its existing `SourceLoginSessionRequestClient` and shared limiter into `AnalyzeUrlHttpRuntime`; no second OkHttp client is created.
- Added regression source for static option parsing, shared transport dispatch, query encoding and skipRateLimit. Tests have not been executed.
- Explicit remaining boundaries: upstream `UrlOption` nested public ABI, mutable header-map semantics, `getGlideUrl`/media-item helper parity, multipart upload, WebView/webJs and full exception/call-time parity require further closure. The new adapter is not a claim of complete AnalyzeUrl parity.
- Static source review only. No Gradle compile/test, Cronet artifact download, CI, APK or server action. Stage 3 remains open.

## 1468 — Migrate Cronet engine, callbacks and shared transport integration

- Migrated pinned CronetHelper engine initialization/custom-host mapping, AbsCallBack/NewCallBack/OldCallback response and redirect handling, CallbackResult/CallbackStep, both upload providers, CronetUnavailableException and CronetInterceptor.
- Cronet now enters through an app-layer interceptor provider injected into the existing OkHttpSourceRequestClient. It reuses that per-proxy client's Dispatcher executor and CookieStore jar; it does not create another OkHttpClient. Proxy-scoped clients omit Cronet, and explicit dnsIp/connectTimeout requests stay on the OkHttp path because Cronet cannot honor those request-specific overrides.
- Made the source-cookie request tag and cookie-merge contract public across the app/integration-contract module boundary. Cronet request/redirect cookies use the same LegadoCookieStoreJar; response cookies are saved only when the existing CookieJar marker requests persistence.
- Added integration-contract regression source proving the Cronet provider receives the exact shared dispatcher executor/jar, is ordered before decompression, and is omitted from proxy clients. Test source has not been executed.
- Static source review only. No Cronet artifact download, Gradle compile/test, CI, APK or server action. AnalyzeUrl call-site closure and runtime execution/acceptance remain open; Stage 3 remains open.

## 1467 — Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.

## 1466 — Migrate the pinned Cronet 152 dynamic native-loader adaptation

- Added the exact pinned Cronet 152 bytecode adaptation task. It checks the official `cronet_impl_native_java.jar` SHA-256 before patching only the two Cronet native library load call sites; it leaves the original downloaded JAR untouched and delays the loaded flag until successful completion.
- Added the pinned Cronet Loader implementation and host lifecycle facade, using the app module's generated BuildConfig version fields and the already-installed AppConfig context. The app dependency graph now includes the six unmodified Cronet Java JARs plus the adapted native implementation JAR, and release shrinker rules preserve Cronet reflective/JNI entry points.
- The adaptation task depends on the explicit artifact bootstrap task; it is not attached directly to preBuild or CI. The first normal compile that resolves Cronet runtime dependencies will provision the pinned artifacts.
- Static source review only. No artifact download, Gradle execution, test, CI, APK or server action. CronetHelper/engine initialization, callback and upload providers, CronetInterceptor, shared per-proxy client/CookieStore integration and AnalyzeUrl call sites remain open. Stage 3 remains open.

## 1465 — Restore pinned AppConfig Cronet switch and custom-host map

- Added the pinned `AppConfig.isCronet` preference lookup and the `customHosts/hostMap` JSON facade over the existing default SharedPreferences keys. Values are read on demand, so switching Cronet or editing host mappings does not leave a stale process cache.
- Added Android regression source for default-preference persistence, String/List host-map values and immediate preference changes. This supplies the real host configuration contract required by the upcoming Cronet interceptor/helper migration.
- Static source review only. No Gradle/instrumentation execution, CI, APK, artifact download or server action. Cronet runtime/loader/interceptor/callback integration remains open; Stage 3 remains open.

## 1464 — Pin Cronet 152 artifact acquisition and reconcile HTTP helper coverage

- Audited pinned `OkHttpUtils.kt` against current main. Request.Builder query/form/multipart/JSON/header helpers and ResponseBody text/BOM/charset/ZIP helpers are already present with regression sources. `SharedHttpHelperAdapter` already exposes live caller-owned Response/ResponseBody, StrResponse, raw bytes and live InputStream over the single shared transport; added regression coverage for `newCallResponse()` and `newCallResponseBody()`. No duplicate helper implementation or second OkHttpClient was added.
- Pinned `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`; added explicit artifact acquisition for seven Java JARs and five ABIs, plus the pinned upstream ABI MD5 manifest. The task verifies required artifacts and regenerates the manifest; it is not attached to `preBuild`.
- Static source review only. No artifact downloads, Gradle tests/build, CI, APK or server action. Cronet runtime classes, dynamic loader adaptation, interceptor/callback chain, shared-client integration and AnalyzeUrl call-site closure remain open. Stage 3 remains open.

## 1463 — Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.

## 1462 — Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.



## 历史下一步（record 1675，当时的任务状态；不作为当前执行顺序）

继续第三阶段真实分页生产链，不再回头重复已闭合的 EPUB/PDF/MOBI 只读图片探针：
1. 先把 pinned `ChapterProvider` 的 Review `count/key` maps、book/source/chapter identity、chapter index 和 request/version fence 作为不可变输入，接入真实 page producer 和消费方；禁止 Activity、ReadBook cursor 或全局单例回退。
2. 以 pinned `TextChapterLayout` 为核心，成组迁入 `TextChapter`、`TextPage`、`TextLine`、`TextParagraph`、columns 及其精确依赖；布局与绘制只在调用图证明可分离时拆分，不能使用 DTO、空实现或伪造列替代。
3. 将有界只读图片尺寸输入接入真实 ImageColumn/layout，保持未解析资源 fail-closed。
4. 页码和偏移必须由实际生成的 `TextPage.chapterPosition` 得出；连接真实页索引与现有读取会话后，才能声称非零页可用。
5. 同步相关回归测试与所有清单；Stage 3 完全闭合前不启动第一层 CI/八大类验收，不构建 APK。


## 1709 — Map standalone and inline image tags to one measured UTF-16 placeholder (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 4146ff74705fbf393368820f18300adf019a7aff.
- Fixed a concrete coordinate-space defect in LegadoPageChapterBodyLayoutProducer: image matches are located in the original source string, but the pinned layout replaces each complete <img> tag with exactly one UTF-16 placeholder. The producer previously reused raw-source cursors as measured chapter offsets and advanced the layout cursor by the full HTML tag length. This made text/image positions after an image incorrect and caused the producer cursor to disagree with the source/layout map for image-bearing blocks.
- Added a separate transformed layoutCursor: ordinary text advances by its measured UTF-16 length, every inline or standalone image advances by one, and the synthetic block newline advances by one. Source matching still uses the original sourceCursor; image click/source metadata remains unchanged.
- Replaced the standalone-image regression with a two-image case asserting both measured chapter positions, click metadata, source-to-layout conversion, total layout length and producer cursor. Test source UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. Existing UI is unchanged.
- Remaining independent-image work is not declared complete: HTML Spanned image spans, title-image orchestration and request-fenced live reader publication remain open.


## 1710 — Match pinned SINGLE image page ownership on an empty page (PHASE 3; SOURCE + JVM REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main f328448e6557b5365e33fcc87d1d014455ad8dae.
- Compared the actual pinned TextChapterLayout.setTypeImage branch: SINGLE calls prepareNextPageIfNeed() only when durY > 0f. The local standalone-image producer incorrectly set startsNewPage=true unconditionally, so the first SINGLE image on an empty chapter/page was treated as a page transition. This could manufacture an empty leading page and shift the image's page index.
- Corrected the branch to start a new page only when currentTopPx > 0f; vertical centering remains applied after the page-origin decision. Added a regression proving a first landscape SINGLE image remains on page zero and is centered, while the existing non-empty-page case still advances.
- Source + JVM regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged. Remaining HTML Spanned/image, title-image, highlight geometry and live reader publication work is not claimed complete.

## 1711 — Reset measured page-local Y after explicit [newpage] (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main d37de80ab4f49079769f6d3911161a0450425d31.
- Traced the explicit PAGE_BREAK path against pinned TextChapterLayout: `[newpage]` calls `prepareNextPageIfNeed()`, which completes the current page and resets `durY = 0f`. The body producer previously emitted only the chapter offset and left its local `top` unchanged, so all following measured lines retained the previous page's Y coordinate even though the assembler split the page.
- Reset the producer's page-local Y to zero at the same boundary while preserving the source/layout chapter offset and no-synthetic-newline rule. Extended the existing Android regression to assert that the first measured line after [newpage] starts at Y=0.
- Source + Android regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged. HTML Spanned/image columns, title-image orchestration, highlight geometry and live reader publication remain open.

## 1712 — Preserve case-sensitive per-image TEXT dispatch (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 1ca6964de8a662fb59495ee68e05a82b4190839b.
- Compared the pinned TextChapterLayout per-image `when(style)` dispatch: only exact lowercase `text` and uppercase `TEXT` are inline placeholders; mixed-case values fall through to standalone image layout. The local parser incorrectly used equals(ignoreCase=true), treating mixed-case `Text` as an inline placeholder and assigning the wrong placeholder semantics.
- Changed per-image dispatch to exact case-sensitive matching while preserving the separate global image-style TEXT check (which is case-insensitive upstream). Added an Android regression requiring mixed-case `Text` to produce standalone image geometry and preserve click/size metadata.
- Source + Android regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged; HTML Spanned and title-image production remain open.

## 1713 — Preserve SINGLE centering without creating an empty leading page (PHASE 3; SOURCE + JVM REGRESSION CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 1f07a3ba94d6bb1566e507e7a8edcd6a7e6e477b.
- Corrected the interpretation introduced in record 1710. Pinned `setTypeImage(SINGLE)` does not call `prepareNextPageIfNeed()` when `durY == 0`, but the local `startsNewPage` flag also tells the measured assembler to keep the page-local origin at zero. The assembler calls `finishPage()` only when the current page already contains lines; therefore setting this flag for the first image does not create an empty leading page. It is required to preserve the upstream vertical-centering Y coordinate instead of normalizing it to zero.
- Restored `startsNewPage = true` for SINGLE and corrected the regression expectation. The existing assembler regression `imageOwnedPageKeepsSingleStyleVerticalCenteringAtPageOrigin` verifies one page only and retains the image's centered top/bottom coordinates. Record 1710's claim that false avoids an empty leading page was incorrect and is superseded by this fix.
- Source + JVM regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged.

## 1714 — Resolve title-image URL options with the pinned title-specific dispatch (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 10827230ddc28c7f8abd2106bbae704feaeb9d60.
- Compared `TextChapterLayout.getTextChapter()` title-image handling with the ordinary body-image path. Title images always parse per-image `style`, `width` and `click` options before falling back to the global style; exact `text` and `TEXT` become different inline placeholders, while mixed-case styles remain standalone. This differs from the body producer's global-TEXT fast path, which intentionally bypasses per-image options.
- Added `resolveTitle()` to the existing image-options parser and a distinct immutable title-image result. It applies the pinned integer width scaling and small-image default, preserves click even for global TEXT mode, allows explicit inline styles without cached dimensions, and fails closed when standalone dimensions are unavailable. No image I/O/cache mutation is performed.
- Added JVM regressions for title `text`/`TEXT`, click retention, percentage width, small-image default, mixed-case fallback and missing-dimension fail-closed behavior. Tests NOT EXECUTED; compilation unverified. This closes title-image option resolution only; title text/image measurement and title-page orchestration remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

## 2026-12-20 — Third-category Phase 2 AnalyzeRule/AnalyzeUrl parity audit (record 1715)

- Re-read the required project/third-category instructions and compared current `main` AnalyzeRule and AnalyzeUrl function bodies with pinned Legado `330e606c`. Existing rule dispatch/replacement semantics and recorded URL transport adaptations were rechecked; no new standalone production mismatch was confirmed.
- Explicit remaining delta: nested `java.ajax` URL-option `js/bodyJs` and WebView execution remain gated pending a safe same-thread nested Rhino evaluator. This is a Phase 3 Rhino/nested-scope dependency, not a reason to bypass the gate or claim Phase 2 complete.
- Source review only. Tests/compile/CI/APK NOT RUN; no workflow/server/original APK/data changes.

## 第三类专属编号 318｜嵌套 AnalyzeUrl 脚本绑定完整 Java helper（2026-12-21）

- 对照固定上游 `AnalyzeUrl.evalJS`，发现嵌套 URL-option JS scope 的 `java` 错误继承根 scope 的 BaseSource/JsSourceEngine，而不是 AnalyzeUrl 使用的 helper API；因此 `java.getString/getElements/setContent` 等方法在嵌套脚本中不可用。
- 将嵌套 scope 的 `java` 改为当前 runtime 的 `RhinoSafeSourceJavaExtensions`，保留 `source/sourceApi` 指向真实 pinned BaseSource；扩展真实 runtime 回归源码验证嵌套 `java.getString(rule, content)`。
- 这是 nested helper surface 的源码修复，不代表所有 request-local `get/put` 语义或 PoC-3 门禁闭合。测试/编译/CI 未运行；生产 nested AJAX 仍关闭。
