# 第二类专属编号 580｜将 CSS text-decoration-thickness 迁移到 Canvas 装饰线

- 日期：2026-12-26；基线 main：`a8cd20e9c3b8aa880dd17f15a260731c708dc8ff`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 579。
- 功能迁移：原生 CSS profile / HTML parser 增加 `text-decoration-thickness`；支持 `px`、`pt`、百分比、`0` 和 `auto`；`from-font` 因缺少可读取的字体专属装饰度量而 fail-closed。绝对单位在解析时按 density 转像素；百分比在 measured producer 中按该文本 run 的实际 `metricPaint.textSize` 换算，确保跟随 CSS font-size/继承字号。
- 生产调用链：ReaderCssDocument allowedProperties/native supported/value gate → HTML stylesheet/inline CSS declaration cascade → `parseCssSpanSpec`（要求同一元素具有 text-decoration owner）→ 无度量影响 `CssTextDecorationThicknessSpan` → `LegadoPageHtmlLayoutProducer` 按最内层 marker 生成 `LegadoPageHtmlColumn.decorationThicknessPx` → `LegadoPageReaderView` Canvas decoration Paint.strokeWidth。
- shorthand 顺序：`text-decoration` 遇到时重置此前的 color/style/thickness longhand；之后的 longhand 仍可覆盖。补充回归锁定 thickness 被 shorthand 清除、shorthand 后 thickness 生效。当前 shorthand 中直接写长度/颜色/样式 token 仍 fail-closed，不宣称完整 shorthand grammar。
- Canvas 行为：缺省/`auto` 继续采用既有 1dp fallback；`from-font` 因缺少字体专属度量而 fail-closed；显式 0 不绘制装饰线；百分比按测量时实际字号计算。CSS thickness marker 不参与 glyph Paint、StaticLayout 度量或 UTF-16/sourceLayoutMap 长度。
- 固定上游核对：pinned `TextChapterLayout.kt@330e606c` 仍以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 产生 Spanned，再交给 `StaticLayout.Builder`；本任务仅在 Badcat CSS marker → measured column → Canvas 装饰线 Paint 边界传递厚度，不改变 Legado 正文分页契约。
- 回归源码：ReaderCssDocumentTest 覆盖 px/pt/%/auto/0、from-font 拒绝及非法/无 owner 值；LegadoPageHtmlSpannedParserTest 覆盖 marker 数值、非度量和 shorthand 重置/后置覆盖；LegadoPageHtmlLayoutProducerTest 覆盖绝对与字号百分比换算；LegadoPageReaderViewContractTest 锁定厚度传入 Canvas strokeWidth 和零厚度不绘制。
- 状态：生产代码、回归源码、第二类索引与 quick-start 已准备并静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：581。
