# 第二类专属编号 391｜WebView fallback 保留 PILL 高亮自动视觉边界且不改变排版宽度

- 日期：2026-12-23；基线 main：`d12b57656a319a9016a573154d82a9262ef183e3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.padding` 会为 PILL 计算自动胶囊半径；当没有显式 `horizontalPadding` 时，该半径用于视觉边界及相邻图片间距，而非高亮文字本身的 inline advance。原生 fallback 未投影这层自动视觉留白；若只加 CSS padding 又会错误增加换行宽度。
- 修复：PILL 且没有显式 `horizontalPadding` 时，CSS fallback 按 pinned 上游的 `(textSize * 1.06 + 4dp) / 2 * pillPaddingScale` 同时输出正 `padding-inline` 与等量负 `margin-inline`，用以扩展每行片段的视觉边界并抵消排版 advance。显式 padding 分支保持 390 的 reserve/overlay 语义。
- 回归：`pillOverlayPaddingPreservesPinnedAutomaticLayoutAdvance` 覆盖无显式 padding 的 PILL（正负自动补偿）、显式 overlay PILL（显式正负补偿）及显式 reserveTextSpace PILL（只保留正 padding）。
- 边界：仅第二类 WebView fallback 的 PILL 高亮 CSS 投影；不改变 native Canvas 几何、PILL 绘制、书源运行时、用户规则数据、WebView fallback 策略或原始 APK/原始数据。
- 验证：完成 pinned `HighlightSpacing.Cell.padding/layoutPadding`、`explicit` 分支及相邻图片间距调用链的静态对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

