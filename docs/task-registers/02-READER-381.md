# 第二类专属编号 381｜PILL-only 高亮间距不应触发段落标点压缩

- 日期：2026-12-23；基于 main `557c800aa3b16edc15ca72dc9b037ee6edc176f1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 只有在段落存在 `resolvedHorizontalPadding` 时才预计算段落 native advances。单独 PILL fill 的 `layoutPadding` 仍需参与图片间距，但不应触发 `PunctuationCompressor.beginParagraph`。本地 `measureNativeAdvances` 的早退条件却使用 `needsSpacing`，把 PILL-only 也当作显式水平 padding；启用 All/Adjacent 标点压缩时，会缩短前置标点的 native advance，错误增加 PILL 与相邻图片之间的 after-inset。
- 修复：段落 native advance 预计算改为仅在任一高亮样式具有 `resolvedHorizontalPadding` 时触发；PILL-only 仍由既有 `cellPadding` 与相邻图片 clearance 逻辑处理，但不再错误继承段落标点压缩。
- 回归：新增 `pillOnlyClearanceDoesNotApplyParagraphPunctuationCompression`，先确认固定压缩器确实缩短全角标点，再比较同一图片/文字/40px PILL 布局在 None 与 All 模式下的图片几何，要求两者完全一致。
- 边界：第二类 HighlightSpacing 的上游语义 parity；不改变显式水平 padding 的压缩路径、正文分页、图片宽度、UTF-16 坐标、第三类请求或 WebView fallback。
- 验证：完成 pinned 上游条件对照及源码审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。
