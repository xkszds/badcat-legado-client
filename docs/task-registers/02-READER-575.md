# 第二类专属编号 575｜迁移 CSS 容器宽度百分比段落首行缩进

- 日期：2026-12-26；基线 main：`e7e7fdf724316454e6ea44c4d590f7a2fa85bd4c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 574。
- 迁移内容：CSS `text-indent` 增加百分比单位。Parser 将百分比保存为无文本长度变化的 `CssTextIndentPercentSpan`；HTML measured producer 在 StaticLayout 测量前按当前 HTML 容器宽度 `lineWidthPx × fraction` 解析为首行 `LeadingMarginSpan.Standard(indentPx, 0)`，然后移除 marker。正负百分比均有界；同一 CSS 声明块按声明顺序由最后一个 text-indent 值生效；续行不缩进。
- 生产调用链：ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextIndentPercentSpan → LegadoPageHtmlLayoutProducer.resolveCssTextIndent → StaticLayout first-line leading margin → Canvas measured columns。UTF-16 正文长度、sourceLayoutMap 和锚点偏移不变；em 仍按实际继承/本级字号解析，px/pt 路径不变。
- 固定上游：固定版本 `TextChapterLayout.kt` 将 HTML 转为 Spanned 后交给 `StaticLayout.Builder` 测量；本任务将 CSS 百分比按传入的 HTML 内容容器宽度解析，并让 LeadingMarginSpan 在同一测量阶段参与排版，不在绘制后移动列。
- 回归源码：ReaderCssDocumentTest 覆盖 profile 百分比投影；LegadoPageHtmlSpannedParserTest 覆盖百分比 marker、同一声明块的最后值优先与 inline fail-closed；LegadoPageHtmlLayoutProducerTest 覆盖 160px 容器的 10% 首行缩进及续行不缩进。
- 边界：只迁移 CSS text-indent 百分比；calc()、hanging/each-line 旗标及复杂级联冲突仍 fail-closed。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码、回归源码和文档完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：576。
