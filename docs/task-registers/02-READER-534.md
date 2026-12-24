# 第二类专属编号 534｜补齐用户 CSS text-decoration 到 Canvas 的端到端回归

- 日期：2026-12-24；基线 main：`422b7499b0b334ec820144f0434c186a2e02ed3d`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核结论：`ReaderCssDocument.renderNativeRules()` 已允许 `text-decoration`；`LegadoPageHtmlSpannedParser.parseCssSpanSpec()` 已将 `underline` / `line-through` 转为 Android `UnderlineSpan` / `StrikethroughSpan`；HTML producer 将其映射为 `LegadoPageHtmlColumn.isUnderline/isStrikeThrough`，Canvas View 负责绘制对应装饰线。因此这不是生产代码缺失，不改 CSS 白名单或 parser。
- 实际调用链：用户 CSS profile → `ReaderCssDocument.nativeCss()/renderNativeRules()` → parser `additionalCss` → Spanned CSS span → `LegadoPageHtmlLayoutProducer` measured HTML column → `LegadoPageReaderView` underline/strike drawing。
- 原回归缺口：既有 inline-style instrumentation 覆盖装饰 span，既有 profile→native→Canvas instrumentation 覆盖 word-spacing/font-feature-settings，但两者没有在同一条用户 CSS profile 路径上验证最终装饰列。
- 回归补齐：扩展 `readerCssProfileFlowsThroughNativeProjectionParserAndHtmlColumnMetrics`，在 profile CSS 中加入 `text-decoration: underline line-through`，并断言最终测量列同时保留 `isUnderline` 与 `isStrikeThrough`；原 source UTF-16 round-trip 断言保留。
- 边界：仅补齐既有原生能力的端到端回归证据，不宣称增加 CSS 属性支持或完成 CSS/HTML 等价；不改生产行为，不删除 WebView fallback。
- 状态：只新增 Android instrumentation 回归源码并静态检查变更；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 535。
