# 第二类专属编号 582｜迁移 CSS text-underline-offset 到原生 Canvas

- 日期：2026-12-26；基线 main：`de5202a4ac213e3fbb86eaf443b249caa90771fd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 581。
- 功能迁移：将坏坏猫高亮 markup 输出的 `text-underline-offset` 接入 CSS profile sanitizer、native projection、HTML Spanned parser、measured HTML column 和 Canvas underline painter。支持 `auto`、unitless zero、带符号 px/pt、em、百分比；绝对单位按 density 换算，em/百分比在 measured producer 中按实际文本 run 字号换算，正值远离基线、负值靠近字形。
- 生产调用链：ReaderHighlightMarkup `underline.distance` → `text-underline-offset` inline declaration → ReaderCssDocument allowlist/native value gate → parseCssSpanSpec → 无度量影响的 CssTextUnderlineOffsetSpan → LegadoPageHtmlLayoutProducer `decorationOffsetPx` → LegadoPageReaderView underline Canvas drawLine y-coordinate。
- 分离语义：offset marker 不改变 MetricAffectingSpan、StaticLayout、字形 Paint、source UTF-16 或 sourceLayoutMap；只调整 underline y 坐标，不移动 line-through 或 overline。 `text-decoration` shorthand 不重置该属性，因为它不是 shorthand longhand 成员。
- 回归源码：ReaderCssDocumentTest 覆盖支持值与边界拒绝；LegadoPageHtmlSpannedParserTest 覆盖 px/pt/负值/em/%/auto、无效值和 source map；LegadoPageHtmlLayoutProducerTest 覆盖绝对与字号相对值到 Canvas column；LegadoPageReaderViewContractTest 锁定仅 underline 使用 offset。
- 固定上游边界：pinned `TextChapterLayout.kt@330e606c` 仍以 HtmlCompat `parseAsHtml` 生成 Spanned 并交给 StaticLayout；本任务仅在 Badcat CSS marker → measured column → Canvas underline y-coordinate 扩展，不改变 Legado 正文分页契约。
- 限制：不支持 `from-font`、`calc()`、非零 unitless length、超出 4096 authored metric 或 16× relative-scale 的值；继续 fail-closed。旧阅读器主体与 WebView fallback 保留。
- 状态：生产代码、回归源码和文档已静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：583。
