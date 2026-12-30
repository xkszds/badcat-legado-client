# 第二类专属编号 584｜Canvas 高亮装饰跟随压缩字形绘制偏移

- 日期：2026-12-26；基线 main：`9af5c24c28e37e02967d6612ff9027701a39beb6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 583。
- 根因：生产分页列 `LegadoPageTextColumn.drawOffsetPx` 保存固定上游标点压缩器为单字形提供的实际绘制偏移；`LegadoPageReaderView.onDraw` 将该偏移传给 Canvas 正文绘制，但高亮强调点仍使用未偏移的 measured column 左右边界，underline/strike/box 也直接使用原始列边界。标点压缩发生时，文字已移动而高亮装饰留在旧位置，造成强调点错位、装饰线/边框与字形脱离。
- 修复：正文高亮强调点使用与 glyph 相同的 `drawOffsetPx + API 35 letter-spacing origin offset`；装饰绘制使用相同的实际 origin offset。显式 horizontal-padding 的 bounds 已按各列真实 ink origin 计算，继续沿用且不重复偏移；默认 measured bounds 则加上绘制偏移。相邻列仅在 decoration draw offset 一致时合并为同一装饰 run，避免不同压缩偏移被错误合并成一条横跨空隙的线。
- 真实调用链：固定分页/标点压缩结果 → `LegadoPageParagraphLayoutProducer` 生成 `LegadoPageTextColumn.drawOffsetPx` → `LegadoPageReaderView.onDraw` 将 offset 传入 `LegadoPageHighlightRenderer.drawText` → emphasis 与 `drawDecorations` 的 underline/strike/box 共用 rendered origin。
- 回归：扩展 Android Bitmap/Canvas instrumentation，创建带 6px punctuation-compression offset 的正文列，同时绘制红色 emphasis 和蓝色 underline；分别检查两种装饰位于实际绘制位置，且原始未偏移位置不残留装饰像素。
- 固定上游边界：不修改 pinned Legado、分页/标点压缩算法、measured column 几何、source UTF-16 或分页结果；只修正 Canvas 装饰绘制坐标。
- 状态：生产调用链与现有偏移字段/宿主传参静态复核；生产修复与 Bitmap/Canvas 回归源码已同步。未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：585。

---
