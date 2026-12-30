# 第二类专属编号 637｜将 CSS text-decoration-style 的 double 与 wavy 接入原生 Canvas

- 日期：2026-12-26；基线 main：`e270875db54baeb878eb9c0b8c6d0e3eee82fe11`；承接任务 636；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游/现状差异：固定上游 `TextChapterLayout.kt` 将 `<usehtml>` 内容交给 Android HtmlCompat/Spanned 与 StaticLayout 测量；CSS decoration style 的绘制属于 Badcat 原生 HTML/CSS 扩展。任务578已接通 solid/dotted/dashed，但 double/wavy 仍在 native CSS projection、Spanned marker 和 Canvas painter 三处 fail-closed。
- 修复：CSS profile native gate 与 HTML CSS parser 现在接受 double/wavy；非度量 `CssTextDecorationStyleSpan` 和 measured `LegadoPageHtmlColumn` 校验同步扩展；Canvas painter 对 double 绘制双平行线，对 wavy 使用有界半波 Path，underline/line-through/overline 共用同一线型绘制入口。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument native projection → HTML declaration cascade / parseCssSpanSpec → CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView.drawCssDecorationLine → Canvas。
- 状态与边界：保留同元素 decoration owner、shorthand reset 顺序、unknown style fail-closed；绘制只影响装饰线，不改变 StaticLayout、正文 UTF-16/sourceLayoutMap、图片/链接坐标和触摸范围。旧 WebView renderer/fallback 与旧阅读器主体保留，不宣称 CSS/HTML 全量等价。
- 回归源码：ReaderCssDocumentTest 覆盖 native profile 放行 double/wavy、拒绝 blink；LegadoPageHtmlSpannedParserTest 覆盖 double/wavy marker、source map 和未知值拒绝；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定双线与波浪 Path 生产绘制分支。
- 验证：静态源码/差异复核；Gradle/Kotlin 编译/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类与 APK 均 NOT RUN（本轮未获验证授权）。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：638。
