# 第二类专属编号 390｜WebView fallback 保留非占位高亮的视觉水平边界

- 日期：2026-12-23；基线 main：`df2e122d6ce132ab68c3144572397f27f7724b42`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：389 将 CSS padding 限制为 `reserveTextSpace=true`，避免 overlay-only 样式改变 WebView 行宽，但也一起丢掉了 native `LegadoPageHighlightRenderer.explicitPaddingBounds` 所保留的视觉边界。native 的 `reserveTextSpace=false` 意味着只不改变排版 advance，并不意味着抹掉绘制边界。
- 修复：只要存在有效 `resolvedHorizontalPadding`，CSS 都输出 `padding-inline` 和 `box-decoration-break:clone`；仅当 `reserveTextSpace=false` 时增加等量负 `margin-inline` 抵消 inline padding 对行宽的贡献。这样保留视觉/装饰边界，同时不把视觉间距计入排版 advance；显式预留空间仍只使用 padding。
- 回归：替换 389 的过窄断言，覆盖 reserved fill、reserved no-fill、无 fill overlay-only、带 fill overlay-only 四种组合；检查 clone、padding 和负 margin 的组合及有/无预留差异。
- 边界：仅第二类现有 WebView fallback 高亮 CSS 投影；不改变 native Canvas 的测量/绘制、书源运行时、用户规则数据、WebView fallback 保留策略或原始 APK/原始数据。
- 验证：完成生产调用链与 native `explicitPaddingBounds` 语义静态对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器。
