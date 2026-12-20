## Current validation evidence — 2026-12-20

- GitHub Actions Run #506 (`50626876823`) completed with failure in the first task, `:integration-contract:compileKotlin`. Compiler diagnostics: unresolved `expressionCount` in `LegadoEmbeddedUrlTemplate.kt:95`; nullable `ResponseBody?` passed where `ResponseBody` is required in `OkHttpSourceRequestClient.kt:679`.
- All later steps were skipped: pinned Rhino restore/verification, Rhino extension restore, Room KSP/schema, app JVM unit tests, Android instrumentation compilation and execution. No test or compile result from those steps is available.
- Source fixes and a no-body HTTP 204 regression are recorded in third-category exclusive record 266. Fixes have NOT been compiled or tested yet; first-layer validation remains blocked/unverified. No workflow change or rerun; no APK/server/original APK/data action.

## 1898 — 原生分页支持 CSS 计数器与引号伪元素内容（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `1126baca0cbdde8689cf60479bb50681fab82f90`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 HTML CSS 规范化器只接受伪元素字符串与 `attr()`，对电子书常见的 `counter()`、`counters()`、`open-quote/close-quote` 直接回退 WebView；计数声明也会被错误送入文本样式解析。
- 修复：按元素维护嵌套 counter/quote scope；支持 counter-reset/increment、counter()/counters()、decimal/leading-zero、alpha/latin、Roman 样式，以及可配置嵌套 quotes、open/close/no-open/no-close-quote；延迟生成 `::after` 内容，确保读取子树结束后的计数和引号深度，并固定伪元素选择器的祖先快照。非法声明、未知计数样式和不支持语法仍 fail-closed。
- 新增 Android 回归覆盖项目递增、嵌套 counter scope、可配置及嵌套引号顺序。测试/编译/API 28/35/真实书源章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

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

## Purpose

第三类原生分页迁移的简明状态与第一层验证边界。此文件只保留当前基线、范围和验证状态，不作为逐次 CI/提交流水账。

## Current status — record 1901

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Record 1901 corrects an over-escaped decimal-point regex in native text-indent profile validation; the record 1900 px/pt and relative-unit JVM regression covers the accepted/rejected cases, NOT RUN.
- Record 1900 adds native CSS profile and HTML Spanned support for absolute px/pt/zero `text-indent`, measured as first-line-only leading margin; Android/JVM regressions added, NOT RUN.
- Record 1899 adds pseudo-element counter-reset/increment/set and quote declaration scopes, including before/after execution timing and nearest-scope updates; Android regressions added, NOT RUN.
- Record 1898 adds element-scoped CSS counters and quote pseudo-element content; Android regressions added, NOT RUN.
- Record 1897 unifies title/body inline image placeholder advances with the pinned shared `reviewCharWidth`; title `TEXT` placeholders no longer derive width from the different `꧁` glyph. Android regression added, NOT RUN.
- Record 1895 snapshots manga Book/BookSource when Glide builds the request, includes book/source identity in disk cache keys, and removes a duplicate ReaderView detach override that prevented Kotlin compilation; lifecycle/cache regressions added, including a direct fetcher context-switch integration case, NOT RUN.
- Record 1894 adds sourceOrigin and manga mode to the Glide disk cache key; same URL under different source/decode contexts no longer shares one data-cache entry. Android regression added, NOT RUN.
- Record 1893 aligns adjacent-image highlight clearance with pinned Insets: merge max-before offsets and translate whole image columns without changing their width; Android regressions added, NOT RUN.
- Record 1892 routes Glide decode failures through the real book-scoped pinned ImageProvider using measured column width/line height, preserving request fencing and reader-owned bitmap lifetime; JVM contract regression added, tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1891 aligns Activity image-size collection with the HTML parser's quote/case/entity handling and excludes comment/script/style text; Android regression added, tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1890 deduplicates in-flight SVG fallback per URL, registers lazy jobs before execution, and removes jobs only when the map still owns that exact Job; regression added, tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Native Canvas reader: request-fenced measured layout, source-map/read-aloud/progress wiring, cover/slide/simulation/no-animation transitions, and continuous scroll are connected to the live reader Activity. Records 1857–1858 add quote-aware embedded CSS rule scanning with fail-closed syntax handling and an exact normalized chapter-text fence before native offset publication. Record 1859 adds basic ::before/::after string and attr() content with synthetic source-map spans; record 1860 fixes pseudo resolver scope and rejects pseudo-element compound suffixes. Record 1898 adds element-scoped counters and quote keywords; record 1899 applies counter-reset/increment/set and quotes on ::before/::after at their actual tree positions. Unsupported pseudo visual styles and syntax remain fail-closed. Android regressions added, NOT RUN.
- Record 1864 closes the two CSS gaps left by 1863: embedded `<style>` imports now expand through the same bounded Legado request context as linked stylesheets, and source `@font-face` resources are fetched with BookSource/Book/BookChapter headers/cookies before native pagination. The immutable layout input carries resolved typefaces into CSS spans so measure and draw use the same face; malformed/missing/unsupported font resources retain WebView fallback. Regression sources added; tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server action.
- Record 1865 closes a live CSS span mismatch: the font loader supported 100–900 @font-face descriptors but the native HTML span bridge accepted only normal/bold and collapsed custom-face lookup to 400/700. Numeric weights now reach Typeface measurement/draw; 500/800 Android regressions added. Tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1866 adds source CSS `letter-spacing` support to the live Spanned path: normal/zero, signed px/pt and em values are converted to TextPaint's em spacing after font-size application; existing HTML column snapshots already carry the value through measure/draw. Android regression added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1867 adds native source-CSS `line-height` via LineHeightSpan in the existing StaticLayout path (normal, unitless, %, em, px, pt); relative values use active font metrics, and measured line top/bottom feed the immutable Canvas layout. Android regression added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1868 bounds native CSS font-size, signed letter-spacing and nonnegative line-height inputs to 4096 before TextPaint/StaticLayout metrics are published; oversized values fail closed. Android regression added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1869 additionally caps relative CSS font-size/line-height and em letter-spacing scales at 16× (±16em for letter spacing), closing finite-but-runaway values missed by the absolute 4096 limit. Android regression updated; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1870 adds CSS `vertical-align:super/sub/baseline` to the native Spanned path using Android baseline spans; baseline shifts flow through the existing measured HTML column snapshot. Unsupported other vertical-align values fail closed. Android regression added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1871 replaces nearest-weight font-face selection with CSS weight search order (100–300, 400–500, 600–900) and prefers an available requested italic/normal style before weight fallback. Pure unit regressions added; tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1872 adds ordered CSS `font-family` fallback parsing for quoted/comma-containing family names, selecting the first available `@font-face` or supported generic family; malformed/unresolvable lists remain fail-closed. Android regressions added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1873 reuses the quote/escape-aware CSS comment scanner for @font-face descriptor bodies, preserving literal comment markers inside quoted family/URL strings while rejecting malformed comments. Unit regression added; tests NOT RUN. No CI/workflow/APK/server/device action.
- Record 1874 adds native `font-variant:small-caps` and `font-variant-caps:small-caps` through the OpenType `smcp` feature span; `normal` resets it, unsupported variants fail closed. Existing HTML column metric snapshots carry the feature setting into Canvas. Android regressions added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1875 fixes a fail-closed false positive for valid `line-height:normal`: it is now accepted as a native no-op without adding a LineHeightSpan, preserving Android's default line metrics. Android regression added; tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.
- Record 1876 resolves linked stylesheets, inline CSS imports and inline @font-face URLs against the first HTML `<base href>` through the real Legado AnalyzeUrl context; only HTTP(S) bases are accepted and request-generation fencing is retained. Unit regressions added; tests NOT RUN. No CI/workflow/APK/server/device action.
- Record 1877 routes compatible enabled user CSS profiles through the request-fenced native HTML/Spanned measurement and Canvas draw chain; supported text styles merge after source CSS without shifting source maps. Unsupported layout-box declarations and mixed/plain-text chapters keep WebView. JVM/Android regressions added; tests/compile/API 28/35 NOT RUN.
- Record 1878 adds a contract test for the full user-CSS Activity-to-Spanned pipeline and fixes the JVM projection regression's assertion call. Tests/compile NOT RUN.
- Record 1879 projects `.reader-content`/document-root wrapper selectors onto the isolated `<usehtml>` fragment and fails closed for title/header/footer selectors that belong to separate producers. Regression added; tests/compile NOT RUN.
- Record 1880 fixes a double-escaped raw-string whitespace regex in wrapper projection and adds a direct-child selector regression. Tests/compile NOT RUN.
- Record 1881 keeps exact reader-container CSS rules on WebView rather than broadening them to `*`, preventing inherited styles from being applied to nested author elements; descendant selectors remain supported. Regression added; tests/compile NOT RUN.
- Record 1882 ports the pinned HTML highlight paragraph inset rule: only residual padding beyond existing page margins is reserved in StaticLayout, with left/right viewport insets carried through the live layout pipeline. Android regression added; tests/compile/API 28/35 NOT RUN.
- Record 1883 uses Long arithmetic when summing extreme residual HTML highlight insets before the line-width cap, preventing Int overflow; Float.MAX_VALUE regression added. Tests/compile NOT RUN.
- Record 1884 reconciles the current open-state summary: external stylesheet and source @font-face/custom font loading are implemented, while authenticated fixtures/API 28/35 remain unverified; remaining open CSS, title-image, ZhLayout, HighlightSpacing and local-format E2E work is now stated accurately.
- Record 1885 adds `font-variant-caps` to the saved-profile sanitizer allowlist, matching the existing native Spanned small-caps implementation; JVM regression added. Tests/compile NOT RUN.
- Record 1889 preserves the bounded image LRU and in-flight image requests across ordinary page navigation; chapter clear and View detach remain the full cleanup boundaries. Contract regression added; tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1888 copies successful Glide resources into reader-owned bitmaps and clears CustomTarget immediately; copy failure retains the target in the managed lifecycle set. Contract regression added; tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1887 fixes SVG fallback for nullable measured image dimensions by using the cached SVG's intrinsic size when needed; invalid intrinsic dimensions fail closed. Contract regression added; tests/compile NOT RUN. No CI/workflow/APK/server/device action.
- Record 1886 fixes the native image request scope: the live Glide/SVG fallback now captures the exact image column, book-scoped cache file and measured dimensions before the asynchronous target; request fencing and detach cleanup remain. JVM contract regression updated; tests/compile NOT RUN.
- Record 1819 follows pinned `ScrollPageDelegate` / `ContentTextView.scroll`: variable measured page heights, viewport composition, pointer-aware vertical drag/Scroller fling, line-aware next/previous movement, `noAnimScrollPage`, image prefetch/hit testing, source-position progress and scroll-position persistence/restore.
- Native Canvas simulation curl now uses pinned Bezier geometry, separate fold/back paths, mirrored back-face rendering and programmatic next/previous start points aligned with HorizontalPageDelegate. Double-page mode is wired through half-width layout, spread composition, left/right hit geometry and read-aloud offset rebuilding. Record 1824 closes the missing AppConfig preference getter, odd-width half-screen rounding, narrow split-screen fallback, viewport resize re-layout and redundant review attachment. Record 1822 fixes HTML button labels and link/read-aloud accent rendering. Pure geometry compilation/sweep passed; new AppConfig/double-page lifecycle contract sources added but Android/JUnit tests remain NOT RUN. Record 1829 adds native HTML advance measurement for HighlightSpacing image-neighbour clearance. Record 1830 corrects the folded-back simulation shadow width to the minimum of both Bezier axes. Record 1831 aligns all four simulation shadow-gradient directions with the pinned corner orientation. Record 1832 extends embedded CSS matching to structural/attribute selectors while preserving source maps. Record 1833 corrects :not() argument specificity in the live cascade. Record 1834 adds adjacent/general sibling combinators to the live embedded CSS matcher. Record 1835 changes previous-sibling retention to a linear linked chain. Record 1836 isolates native text punctuation advances from HTML runs so an HTML first line does not disable following plain-text compression. Record 1837 corrects two simulation-shadow palette direction mismatches found by re-reading the pinned GradientDrawable orientations. Record 1838 aligns transparent terminal alpha, integer shadow bounds, truncated Bezier midpoints and distance-adjusted second-front shadow extent. Record 1839 routes the second front-shadow callsite through the shared transparent palette and removes the extra folder-width clamp. Record 1840 guards zero-width integer back-shadow bounds before constructing LinearGradient. Record 1841 restores the pinned paragraph-first-line punctuation-compression gate after record 1836 drifted from upstream; instrumentation regression updated, NOT RUN. Record 1842 connects uncached chapter-image sizing to pinned ImageProvider after bounded read-only local metadata lookup. Record 1843 binds BookHelp's book-scoped cached image file to the live Canvas Glide decoder. Record 1844 adds upstream-compatible SVG bitmap fallback and request-fenced failed-target cleanup. Record 1845 releases Glide targets and SVG fallback jobs on View detach. Record 1846 loads selected font files/content URIs and matches pinned body/title weight rules. Record 1847 moves resolved typefaces into the shared request scope for both TextPaint initializers after a scope defect was found; contract regression added, NOT RUN. Local Kotlin smoke checks for records 1835–1836 passed; Android/JUnit tests remain NOT RUN. Embedded/inline CSS normalization and source-map preservation are added in record 1825. Record 1826 aligns HighlightSpacing paragraph segmentation, edge aggregation and UTF-16-scoped review gaps; record 1827 fixes its undefined paragraph-edge references; record 1828 wires HTML button actions into the live source Rhino context with generation/lifecycle cancellation. Android/JUnit tests remain NOT RUN. Advanced pseudo-element counters/quotes and unsupported pseudo styles; broader CSS property parity (including layout-box margins/padding/width/flex); full user-profile CSS on mixed/plain-text chapters; real local EPUB/MOBI/PDF/SVG bitmap decode E2E; title-image/custom-font raster parity/ZhLayout metric/padding; and full HighlightSpacing combinations remain open. Linked/external stylesheets and source @font-face/custom font loading are implemented (records 1864/1876), but authenticated source fixtures and API 28/35 rendering remain unverified. Native user-profile CSS is connected for supported text styles in all-HTML chapters; unsupported layout/container/header rules and mixed/plain-text chapters retain WebView. API 28/35 rendering and real-chapter E2E remain open.
- Pure variable-height scroll geometry assertions executed with `kotlinc`: PASS. Records 1835–1836 local Kotlin smoke checks: PASS. Records 1837–1840 JVM regressions; records 1841–1847 Android instrumentation/contract regressions and Android/JUnit contract/parser tests: NOT RUN. Android compilation, API 28/35 emulator and device rendering: NOT RUN. No CI/workflow/APK/server/original APK/data action.

## First-layer validation boundary

Only after the entire third-category source migration is complete and explicitly authorized:
1. Current implemented-feature tests and contract tests.
2. Fixed-version Rhino dependency check and restricted Rhino host tests.
3. Third-category app unit tests.

Do not add unrelated tests, start full acceptance early, change workflow triggers, or run the first-layer workflow while third-category implementation remains open. After first-layer completion, the separately defined eight-category full acceptance is the next authorized stage.

## PoC-3 nested AJAX production gate (2026-12-21)

- Source changes 295–300 add the opt-in nested BaseSource AJAX seam and test coverage. Production factories remain fail-closed until all six deterministic gates pass; no new validation/CI result is claimed since the last recorded run.

## Dual-root request adapter parity (2026-12-21)

- Both production roots now share the same adapter factory; a parity regression was authored for raw vs login-session-wrapped clients. Production nested AJAX callback remains disabled until the six PoC-3 gates pass. No validation/CI result is claimed.

## Verification UI lifecycle host (2026-12-21)

- SourceVerificationUiHost is now installed only while an Activity is resumed; a dedicated WebView/captcha Activity handles source headers, cookie sync and result submission. Cancellation unblocks waiters. No validation/CI result is claimed.

## java.ajax option parity (2026-12-21)

- webJs now fails closed before transport; dnsIp/resolveIp and binary type are wired through the shared request factory. IPv4-mapped IPv6 dnsIp remains deferred. Regression sources authored, no validation result.

## Third-category record 304 — prevent verification host replacement (unverified)

- The Application lifecycle callback now skips BaseActivity, which already installs the full pinned ActivitySourceVerificationUiHost. Other AppCompatActivity instances reuse that same host implementation. The duplicate manual-input SourceVerificationActivity and manifest registration are removed.
- Lifecycle contract regression added. No validation/CI/build result is claimed.

## opt-in BackstageWebView host (2026-12-21)

- Source-bound java.ajax webView/webJs now uses BackstageWebView/WebViewPool in the opt-in nested host callback. Production roots remain disabled until all six PoC-3 gates pass. No validation result claimed.

## Third-category record 305 — SourceHelp RSS service callbacks (unverified)

- SourceHelp now resolves RSS sources through the existing RssSourceDao and supports typed lookup, insert with the pinned 18+ filter, enable, and source/article deletion. Deletion is transactional and invalidates RssSource shared JS state and source variables. No second RSS store is introduced.
- DAO call-site and deletion transaction regressions added. No validation/CI/build result is claimed.

## Third-category record 306 — RSS helper test scope and lifecycle cleanup (unverified)

- RSS deletion regression now calls the internal SourceHelp helper through its owning object; cache invalidation uses an explicit lambda. Removed stale SourceVerificationActivity lifecycle comment/import and locked the absence of that obsolete reference.
- No tests/build/CI result is claimed.
