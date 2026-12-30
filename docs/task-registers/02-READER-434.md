# 第二类专属编号 434｜原生 CSS word-spacing 迁移到 TextPaint

- 日期：2026-12-24；基于 main `8ca5a57f82a399787dd8f31a905ba619e4307536`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 433。
- 根因：CSS profile 的 WebView 安全白名单已经接受 `word-spacing`，但 `ReaderCssDocument.renderNativeRules` 的 native allowlist 和 `LegadoPageHtmlSpannedParser.CssSpanSpec` 都不支持该属性；合法的阅读 CSS 因此让整个 native CSS projection 返回 null，章节被迫退回 WebView。下游 HTML layout/paint metrics、Canvas draw/highlight 已具备 API26+ wordSpacing 采集与应用能力。
- 修复：将 word-spacing 加入 native profile 投影；CSS span parser 支持 `normal`、有界 px/pt/em、零值，并通过双阶段 MetricAffectingSpan 同时设置 measure/draw TextPaint.wordSpacing；em 在最终字体尺寸上计算。超限、calc 等不支持值仍 fail-closed，不伪造布局。现有 sourceLayoutMap 不变。
- 上游/调用链：复用 Android API26+ TextPaint.wordSpacing 与现有 LegadoPageHtmlLayoutProducer/LegadoPageReaderView wordSpacing metrics 管线，接通 CSS profile → native CSS sanitizer → CSS span → StaticLayout measurement → Canvas draw。
- 回归：新增 native CSS 投影单测；新增 instrumentation 覆盖 px/em/normal 的 TextPaint 结果、font-size 顺序、source offset 保持与 calc fail-closed。
- 边界：仅补齐 word-spacing；其他未建模 CSS 仍走原 WebView fallback。本任务不删除 WebView，也不声称 CSS 全量兼容。
- 状态：生产 CSS allowlist/parser span 与 unit/instrumentation 源码已补；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 435。

