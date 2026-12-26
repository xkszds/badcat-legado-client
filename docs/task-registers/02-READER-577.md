# 第二类专属编号 577｜迁移 CSS text-decoration-color 到原生 Canvas

- 日期：2026-12-26；基线 main：`31e251155b2d912378d1ee23656f1d62eab74e0a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 576。
- 功能迁移：将 CSS `text-decoration-color` 纳入 Badcat 原生 CSS profile allowlist / native projection；HTML CSS parser 支持 Android 可解析的颜色值与 `currentColor`。为避免错误改变父级装饰线或误把子元素颜色当作装饰线 owner，当前仅接受同一元素同时声明 `text-decoration` 与 `text-decoration-color`；单独声明颜色、未知颜色和未实现的复杂继承继续 fail-closed 回退 WebView。
- 真实生产调用链：`ReaderCssDocument.sanitizeDeclarations/renderNativeRules` → HTML stylesheet/inline-style CSS declaration cascade → `parseCssSpanSpec` → 无度量影响的 `CssTextDecorationColorSpan` → `LegadoPageHtmlLayoutProducer` 选择最内层 marker 并生成 `LegadoPageHtmlColumn.decorationColor` → `LegadoPageReaderView` 仅在装饰线 Paint 上使用显式颜色；`currentColor` 以 null 标记回退当前文字 Paint。正文 glyph Paint、StaticLayout 测量、source UTF-16 和 sourceLayoutMap 均不改变。
- 固定上游核对：`TextChapterLayout.kt@330e606c` 的 `setTypeHtml` 仍以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned，再交给 `StaticLayout.Builder` 测量；上游不提供 CSS decoration-color 到 Badcat Canvas column 的扩展元数据。本任务只在 Badcat CSS/Spanned/Canvas 扩展边界迁移颜色，不改 Legado HTML 转换、正文和分页契约。
- 回归源码：`ReaderCssDocumentTest` 覆盖 profile 放行；`LegadoPageHtmlSpannedParserTest` 覆盖 stylesheet/inline 显式颜色、currentColor marker 与 source map 原坐标；`LegadoPageHtmlLayoutProducerTest` 覆盖 marker 到测量列；`LegadoPageReaderViewContractTest` 锁定颜色只作用于 Canvas 装饰 Paint。
- 边界：仅支持当前 Android `Color.parseColor` / 已有 rgb(a) parser 可解析的颜色与 currentColor，并要求同一元素声明 decoration 线型；CSS color 4 / var() / color-mix()、独立继承、复杂嵌套多重装饰线仍 fail-closed。旧阅读器主体及 WebView fallback 保留。
- 状态：本条生产代码、回归源码和文档同步已准备；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：578。
