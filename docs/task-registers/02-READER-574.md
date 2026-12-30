# 第二类专属编号 574｜迁移 CSS 相对字号段落首行缩进

- 日期：2026-12-26；基线 main：`378c987a7efeb08960dc5012b698f8a821f3a643`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 573。
- 功能缺口：原生 CSS profile 投影只接受 `text-indent` 的 px/pt，HTML CSS parser 也只生成绝对像素 `LeadingMarginSpan.Standard`；常见 `text-indent:2em` 被拒绝并触发整段 HTML WebView fallback。相对单位必须按该元素实际计算字号换算，不能固定按 Activity 基础字号。
- 迁移：parser 将 em 缩进保留为 `CssTextIndentEmSpan` 标记；HTML measured producer 在创建 `StaticLayout` 前，读取标记首字符上实际生效的 `MetricAffectingSpan`（包含父元素继承字号和本元素字号），以最终 `TextPaint.textSize × em` 换算为 `LeadingMarginSpan.Standard(firstLine, 0)`，随后移除临时 marker。source UTF-16 长度与映射不变；像素/点单位原路径不变。
- 生产调用链：ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextIndentEmSpan → LegadoPageHtmlLayoutProducer.resolveCssTextIndentEm → StaticLayout first-line leading margin → Canvas measured columns。百分比、calc() 等尚未建模的单位继续 fail-closed。
- 固定上游：核对 pinned `TextChapterLayout.kt`（330e606c）HTML 由 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT)` 转成 Spanned 后交给 StaticLayout 测量；本实现仍由 Android `LeadingMarginSpan.Standard` 参与同一 StaticLayout 测量阶段，不在测量后手工移动绘制列，保持首行缩进几何语义。
- 回归源码：ReaderCssDocumentTest 覆盖 em 放行与百分比拒绝；LegadoPageHtmlSpannedParserTest 覆盖 marker 与继承样式；LegadoPageHtmlLayoutProducerTest 覆盖父级 1.5em 字号下子段落 2em 首行缩进、后续行不缩进。测试源码已添加，未运行。
- 边界：只补齐 CSS text-indent 的 em 单位；百分比、calc()、hanging/each-line 旗标和复杂级联冲突仍回退 WebView。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码与回归源码完成静态文本核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：575。
