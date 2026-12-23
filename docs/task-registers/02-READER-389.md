# 第二类专属编号 389｜WebView 高亮回退按 reserveTextSpace 投影水平间距

- 日期：2026-12-23；基线 main：`4bfd4c7b301f101a111aa2f69d47932313260899`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`ReaderHighlightMarkup.cssStyle` 仅在 `fill != 0` 时输出 `padding-inline`，因此无背景填充但设置了 `horizontalPadding + reserveTextSpace=true` 的高亮规则在 WebView fallback 中丢失间距；反过来，`reserveTextSpace=false` 的 overlay-only padding 被 CSS padding 投影会改变行布局，违反 `HighlightStyle` 的显式预留语义。
- 修复：将 padding 投影移出 fill 分支，并仅在 `reserveTextSpace=true` 时输出。背景填充与水平间距独立；overlay-only 样式不再借助 CSS padding 改变 WebView 排版。
- 回归：扩展 `ReaderHighlightMarkupTest.horizontalPaddingIsProjectedIndependentlyOfFillOnlyWhenReserved`，覆盖无 fill 的 reserved padding、无 fill 的 overlay-only padding，以及有 fill 但不预留空间的 overlay-only padding。
- 范围：第二类阅读器 WebView fallback 的高亮 CSS 投影；不改变 native Canvas 的 HighlightSpacing、书源运行时、用户高亮数据、阅读器 UI、WebView fallback 保留策略或原始 APK/原始数据。
- 验证：仅源码与回归测试静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器。
