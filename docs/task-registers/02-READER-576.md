# 第二类专属编号 576｜迁移 CSS text-decoration overline 到 Canvas

- 日期：2026-12-26；基线 main：`638037be9952c90f77c5467be20bcb2aab812044`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 575。
- 功能迁移：原生 CSS profile 与 HTML parser 的 `text-decoration` 子集新增 `overline`，支持与 `underline`、`line-through` 组合；`none` 仍按同一元素声明顺序清除本级 overline。新增无度量影响的 `CssTextOverlineSpan`，不改变正文、source UTF-16、图片占位或链接锚点。
- 真实调用链：ReaderCssDocument.renderNativeRules / sanitizeDeclarations → HTML CSS cascade / parseCssSpanSpec → CssTextOverlineSpan → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn.isOverline → LegadoPageReaderView Canvas drawLine（字体 metrics.ascent）→ 阅读器实际绘制。overline 颜色沿用当前列的 CSS currentColor/阅读高亮色，与 underline/strike 使用同一绘制 paint。
- 固定上游核对：pinned `TextChapterLayout.setTypeHtml` 以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 后交给 StaticLayout；Android HTML 基础解析承接语义标签，但不提供 CSS overline 的原生列元数据。本任务在 Badcat CSS profile/HTML 扩展层保留该 CSS 线型，再接入 Canvas 列绘制；不修改 Legado 上游 HTML、正文解析或页面坐标语义。
- 回归源码：ReaderCssDocumentTest 覆盖 overline profile 放行；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline overline、组合线型、同级后续 none 清除及 source map 长度；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 HTML column；LegadoPageReaderViewContractTest 锁定列元数据与 Canvas 顶部线绘制。
- 随任务修复：任务 575 的 parser 声明区遗漏 `textIndentEm` 累加变量，虽已有 em 分支、spec 字段与后续 resolver 引用，却未声明本地变量。现恢复本地 accumulator，保留 em/百分比/px/pt 的 last-declaration-wins 语义，避免该 parser 源码无法编译。
- 边界：仅支持 CSS text-decoration 的 overline 线型；text-decoration-color/style/thickness、双线/波浪线和复杂继承仍 fail-closed。旧阅读器主体及 WebView fallback 保留。
- 状态：生产代码、回归源码和索引/快速状态完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：577。
