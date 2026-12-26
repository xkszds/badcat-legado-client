# 第二类专属编号 583｜修复 Canvas 高亮同时启用强调点与下划线时丢失强调点

- 日期：2026-12-26；基线 main：`bc060dcb36aba315000a40a01cb8ed7200b52fdb`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 582。
- 根因：生产 `LegadoPageHighlightRenderer.drawText` 仅在 `style.emphasis != null && style.underline == null` 时调用 pinned `HighlightDraw.drawEmphasis`。但上游 `HighlightStyle` 允许 emphasis 与 underline 同时存在，固定版本 `HighlightDraw.drawRun` 也独立绘制 underline/strike/box；本地条件额外把 emphasis 与 underline 错误设成互斥。
- 修复：移除错误的 underline-null 条件。强调点仍在文本绘制后按 measured line 几何绘制；underline 仍由 `drawDecorations → HighlightDraw.drawRun` 绘制，两者各自保留颜色和几何，不改变文本度量、布局或 UTF-16 映射。
- 真实调用链：SourceBookActivity 将 matcher ranges 经 `LegadoPageHighlightRangeMapper` 映射并通过 `LegadoPageHighlightRenderer.supports` fence → `LegadoPageReaderView.onDraw` 对列调用 `drawText` → 同一行调用 `drawDecorations` → pinned `HighlightDraw` 强调点/下划线绘制。
- 固定上游：`HighlightStyle.kt@330e606c` 将 emphasis 与 underline 定义为独立可组合字段；`HighlightDraw.kt@330e606c` 的 `obtainTextPaint` 负责文字效果，`drawEmphasis` 独立绘制强调点，`drawRun` 独立绘制 underline。此修复恢复上游可组合语义，不更改上游源码。
- 回归：扩展 Android `LegadoPageHighlightRendererTest`，用真实 Bitmap/Canvas 同时配置红色 emphasis 和蓝色 underline，分别检查两个绘制区域都出现预期像素，并确认组合 range 仍通过 native supports。
- 状态：生产调用链和固定上游已静态对照；回归源码已补，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。旧阅读器主体与 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：584。

---
