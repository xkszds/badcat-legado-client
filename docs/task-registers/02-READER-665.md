# 第二类专属编号 665｜修复 oblique 原生 CSS 解析的过期回归契约

- 日期：2026-12-26；基线 main：`b15f14bcd6cbe1c800aeb444acaa71bb1782c0df`；承接任务664；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务663已将普通 CSS `font-style:oblique`、默认14deg及有界单一 deg 角度接入 Spanned/Canvas；但 `LegadoPageHtmlSpannedParserTest` 仍保留任务543时期“oblique 必须 fail-closed”的旧断言。该测试与当前生产解析器及任务663/664回归相矛盾，执行对应 Android instrumentation 时会把已支持功能错误判为失败。
- 修复：将旧测试改为覆盖 stylesheet 的 normal/italic/default oblique/10deg oblique，以及 inline -12deg oblique；对每种样式检查实际 `MetricAffectingSpan` 更新后的 TextPaint skew/typeface，而不是只检查解析结果。越界角度、多角度和非 deg 单位仍明确断言 fail-closed。
- 实际调用链：活动 stylesheet/inline CSS → `parseCssSpanSpec()` → `CssTypefaceSpan.updateMeasureState()` → `TextPaint.textSkewX` → measured HTML column → ReaderView Canvas；本任务修复的是这条生产链对应的 instrumentation 契约，不增加辅助空壳或改变生产行为。
- 上游对照：固定 Legado `TextHtmlColumn.kt` 已持有并应用 TextPaint 的斜切属性；Badcat 的 `LegadoPageHtmlColumn`/ReaderView 已在任务663接通对应值。本任务不修改上游模型或字体下载契约。
- 边界：`@font-face` 的 oblique face descriptor 仍不支持并继续 WebView fallback；本任务不把该边界误记为已完成，也不删除 WebView fallback。
- 验证：仅完成源码/测试契约静态复核；未运行 Gradle、Kotlin 编译、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：666。
