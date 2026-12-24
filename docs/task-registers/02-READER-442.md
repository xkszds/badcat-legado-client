# 第二类专属编号 442｜HighlightSpacing metric-style 行高/基线一致性

- 日期：2026-12-24；基于 main `f6ea9714301993d236d1c06aa3d0dce590c82b23`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 在 `style.changesTextMetrics` run 上用 styled paint + ink bounds 写入 `Insets.textAscent/textDescent`；本地 `LegadoPageParagraphLayoutProducer.prepareHighlightedParagraph` 只在 `resolvedFontSize != null` 时填充 `fontMetricsByUtf16`，letterSpacing-only metric spans 被漏掉。
- 修复：按 `style.changesTextMetrics` 统一采集每个 UTF-16 code point 的 styled ascent/descent，供 ZhLayout 与 StaticLayout 的逐行 lineTop/base/bottom 计算。保持原宽度覆盖、标点压缩、列坐标与 source map 不变。
- 回归：扩展 coordinator contract 断言使用完整 metric-style predicate；新增 ZhLayout letterSpacing metric highlight 的行边界、正文拼接与 UTF-16 连续性 Android instrumentation 用例；既有 fontSize 高度测试保留。
- 状态：源码和回归已更新，静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 443。

