# 第二类专属编号 541｜未实现的 @font-face 描述符必须安全回退

- 日期：2026-12-25；基线 main：bad5d3f12de057f3f98e2e6485b61de3335e6eaa；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：原生 `LegadoPageCssFontResolver.parseFontFaceRules()` 只消费 `font-family/src/font-weight/font-style`，但会静默忽略其它 `@font-face` 描述符。诸如 `unicode-range`、`font-stretch`、`font-feature-settings`、`font-variation-settings`、`size-adjust` 与 ascent/descent override 会改变字体适用字符、字宽或度量；忽略它们会将字体错误应用到整段正文，导致 Canvas 测量/绘制偏离 CSS 语义。
- 修复：建立明确的原生描述符白名单，仅接受 `font-family`、`src`、`font-weight`、`font-style` 和当前预加载模型可忽略时序差异的标准 `font-display` 值；未知或未实现描述符、非法 font-display 值一律返回 unsupported，使布局输入解析失败并沿现有 fail-closed 路径保留 WebView fallback。没有静默丢弃字体匹配条件。
- 实际调用链：`LegadoPageLayoutInputResolver.resolve()` → `LegadoPageCssFontResolver.resolve()` → `parseFontFaceRules()` → 下载/构造 Typeface → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 剥离 font-face 并注入 CSS span → HTML measured columns → Canvas。失败返回 null 会阻止错误 Typeface 进入分页，不改变上游 `TextChapterLayout.setTypeHtml()` 的 Spanned 契约。
- 回归源码：保留标准 `font-display: swap` 现有解析用例；新增对 unicode-range、font-stretch、font-feature-settings、font-variation-settings、size-adjust、ascent-override 和非法 font-display 的 fail-closed JVM 回归。
- 状态：生产代码、JVM 回归、阅读器索引、quick-start、418 退役审计和 CSS 支持说明已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
