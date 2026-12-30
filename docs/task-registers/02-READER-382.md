# 第二类专属编号 382｜PILL-only 间距按真实文字 advance 而非 justified 列宽计算

- 日期：2026-12-23；基于 main `db7e253ff2789020ade688c8d6cf4351ad775362`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.advance` 在没有 metric Insets/nativeAdvance 时使用 `min(column.end - column.start, paint.measureText(text))`，因为 justified 列宽在后续 reflow 时可能消失。PILL-only 不触发 paragraph-native advance 预计算（见 381）；本地 `advance()` 的无样式邻接文本分支却直接返回 measured column width，可能把 justification 空间误当作真实字宽，低估相邻图片/高亮需要保留的间距。
- 修复：无 metric style 且无 nativeAdvance 时，按 pinned 规则用当前 text size 的普通 Paint 测量文字，并与列宽取较小值；显式 padding 的 paragraph-native advance 与 metric-style measurement 保持原路径。
- 回归：新增 `pillOnlyClearanceUsesMeasuredAdvanceInsteadOfJustifiedNeighbourWidth`，构造 30px justified 邻接列但实际文字较窄的布局，验证 PILL-only clearance 仍按实际文字宽度保留空间，同时图片自身宽度不变。
- 边界：第二类 HighlightSpacing 的邻接 advance parity；不改变显式 horizontal padding、HTML measured advance、标点压缩门禁、分页正文或第三类运行时。
- 验证：完成 pinned `Cell.advance` 对照与调用链审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。
