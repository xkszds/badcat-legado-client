# 第二类专属编号 391｜WebView fallback 保留 PILL 高亮的自动排版留白

- 日期：2026-12-23；基线 main：`9567e2598fed0ff443e319aaa0d16519d2c5a2dd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.layoutPadding` 对 PILL 填充形状使用自动胶囊半径作为水平排版留白；即使 `reserveTextSpace=false`，PILL 仍保留该半径。原生 WebView fallback 投影只处理显式 `horizontalPadding`，且对所有 overlay-only 显式 padding 都用负 margin 抵消，导致 PILL 的自动留白丢失或被错误抵消。
- 修复：PILL 且没有显式预留空间时，CSS fallback 按 pinned 上游的 `(textSize * 1.06 + 4dp) / 2 * pillPaddingScale` 投影自动 `padding-inline`，以 `em + px` 保留文字尺寸与 dp 常量的比例；该路径不再生成抵消排版 advance 的负 margin。非 PILL overlay-only 仍按 390 的负 margin 语义处理；显式 reserveTextSpace PILL 保持显式 padding 路径。
- 回归：新增 `pillOverlayPaddingPreservesPinnedAutomaticLayoutAdvance`，覆盖无显式 padding的 PILL、带显式 padding 的 overlay-only PILL，以及显式 reserveTextSpace PILL；检查自动胶囊留白、负 margin 缺席及显式预留分支。
- 边界：仅第二类 WebView fallback 的 PILL 高亮 CSS 投影；不改变 native Canvas 几何、PILL 绘制、书源运行时、用户规则数据、WebView fallback 策略或原始 APK/原始数据。
- 验证：完成 pinned `HighlightSpacing.Cell.padding/layoutPadding` 与本地 CSS 投影的静态调用链对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

