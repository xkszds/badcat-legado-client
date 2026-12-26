# 第二类专属编号 578｜迁移 CSS text-decoration-style 的实线、点线与虚线到 Canvas

- 日期：2026-12-26；基线 main：`e4b679068c4c1e8d1cf5a4d6a1cd87d2bc377f52`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 577。
- 功能迁移：CSS `text-decoration-style` 的 `solid`、`dotted`、`dashed` 进入原生 CSS profile 与 HTML CSS parser；以无度量影响的 `CssTextDecorationStyleSpan` 将元素样式传到 measured HTML column，Canvas 绘制时使用 DashPathEffect。默认/缺省仍为 solid；点线使用圆端短划，虚线使用固定比例短划。
- 生产调用链：ReaderCssDocument allowlist/native value gate → HTML stylesheet/inline declaration cascade → parseCssSpanSpec（要求同一元素存在 text-decoration）→ CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer 最内层 marker → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView Canvas Paint.pathEffect。
- 安全边界：仅原生实现 solid/dotted/dashed；合法但尚未实现的 double/wavy、未知值、没有同元素 decoration owner 的独立 style 声明均 fail-closed，保留 WebView fallback。该属性不参与正文 glyph Paint 或 StaticLayout 测量，不改变 UTF-16/sourceLayoutMap、链接/图片坐标。
- 固定上游核对：固定 `TextChapterLayout.kt@330e606c` 仍由 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 并交给 StaticLayout；上游布局/正文分页契约不变，本功能属于 Badcat CSS marker 到 Canvas 装饰线绘制的扩展。
- 回归源码：ReaderCssDocumentTest 覆盖支持值/拒绝值/同元素 owner；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline dotted/dashed/solid marker、未归属 style 与 wavy fail-closed、source map；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定 Canvas DashPathEffect 与列模型接线。
- 状态：生产代码、回归源码和同步文档已准备并完成静态文本/差异复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体及 WebView fallback 保留。
- 下一条第二类专属编号：579。
