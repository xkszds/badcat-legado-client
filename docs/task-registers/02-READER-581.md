# 第二类专属编号 581｜迁移 CSS text-decoration-line longhand 到原生 Canvas

- 日期：2026-12-26；基线 main：`94d4c71f55293c8eeb9273ee5e501aa2827ea421`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 580。
- 缺口：坏坏猫高亮 markup 实际输出 CSS `text-decoration-line`，但本地 CSS profile sanitizer/native projection 和 HTML Spanned parser 只支持 `text-decoration` shorthand。该 longhand 被拒绝会使含线型高亮的 HTML 文档无法进入原生 measured-page pipeline。
- 修复：将 `text-decoration-line` 加入本地 CSS allowlist 与 native projection；parser 支持 `none`、`underline`、`overline`、`line-through` 及无重复组合，复用现有无度量影响的 decoration owner 标记和 UnderlineSpan/StrikethroughSpan/CssTextOverlineSpan。它只替换线型，不重置 color/style/thickness；`text-decoration` shorthand 继续按声明顺序重置 color/style/thickness，后续 line longhand 可以覆盖线型。
- 生产调用链：ReaderHighlightMarkup inline style / source stylesheet / user CSS profile → ReaderCssDocument sanitizeDeclarations/renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → applyCssSpanSpec（同范围 TagSoup decoration 替换）→ Spanned spans → LegadoPageHtmlLayoutProducer measured columns → LegadoPageReaderView Canvas decoration painter。
- 回归源码：ReaderCssDocumentTest 覆盖允许/拒绝值；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet、inline、shorthand 前后顺序、none 对 TagSoup 同范围 span 的覆盖、其他 decoration longhand 保留和 source map；LegadoPageHtmlLayoutProducerTest 锁定三种 Canvas 线型和 source 坐标不变。
- 固定上游边界：pinned `TextChapterLayout.kt@330e606c` 仍以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned，再交给 `StaticLayout.Builder`；本任务只补 Badcat CSS 声明到既有 Canvas column 的扩展，不改 Legado 正文分页契约。
- 限制：仅原生支持的三种线型；`blink`、spelling/grammar 标记、重复 token、`none` 混合组合和复杂祖先装饰传播继续 fail-closed。旧阅读器主体与 WebView fallback 保留。
- 状态：生产代码、回归源码和文档已准备并静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：582。
