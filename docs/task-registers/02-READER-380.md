# 第二类专属编号 380｜修复 HighlightSpacing 对 HTML 原生 advance 的测量偏差

- 日期：2026-12-23；基于 main `f7baf797c63abfda73b28e97fbab354d279eb247`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `LegadoPageHighlightSpacing.measureNativeAdvances()` 对 `LegadoPageHtmlColumn` 重新调用 `TextPaint.measureText(column.text)`，并以其与列宽的较小值作为 native advance。固定上游 `TextHtmlColumn.nativeAdvance` 明确为已测量的 `end - start`；HTML 列宽来自同一次 `StaticLayout`，已经包含字距和平台边界补偿。重新测量丢失这些信息，在 HTML 字符与高亮/图片相邻时低估 HTML advance，错误地把本应由 HTML 列吸收的间距转嫁给图片；API 35 letter-spacing edge compensation 尤其容易触发。
- 修复：HTML 列的 native advance 直接使用其已测量 `endPx - startPx`，与 pinned `TextHtmlColumn.nativeAdvance` 一致；普通 TextColumn 仍按段落原生字宽/标点压缩规则计算。没有改图片自身宽度、UTF-16 占位、CSS 样式或上游模型。
- 回归：扩展 `nativeHtmlAdvanceUsesMeasuredColumnWidthWhenPillClearanceCrossesHtmlText`，给 HTML 列设置 letterSpacing，构造已测量 20px HTML 列并在其后放置图片；断言图片保持原始 30–90px 区间，防止重新测量文本宽度后产生错误平移。
- 边界：第二类原生阅读器 HighlightSpacing 与 HTML/图片几何；不改第三类请求、WebView fallback、阅读器 UI、原版 APK/原始数据。
- 验证：完成 pinned 上游字段/调用链静态对照及差异审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。
