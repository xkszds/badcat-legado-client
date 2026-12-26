# 第二类专属编号 659｜补齐原生 CSS font-variant-caps OpenType 模式

- 日期：2026-12-26；基线 main：`61ce9ba65cfe50f64d23cfc915daaa6f38d5875e`；承接任务 658。
- 缺口：reader CSS guide 明确记录原生路径只支持 `small-caps`，`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps` 均 fail-closed；但这些值可通过标准 OpenType feature tags 映射到现有 `CssFontFeatureSpan → TextPaint.fontFeatureSettings → measured column → Canvas` 调用链。
- 修复：`font-variant` / `font-variant-caps` 支持 `normal`、`small-caps`、`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps`，分别映射 `normal`、`'smcp' 1`、`'smcp' 1, 'c2sc' 1`、`'pcap' 1`、`'pcap' 1, 'c2pc' 1`、`'unic' 1`、`'titl' 1`。native CSS gate 同步校验值；与低层 `font-feature-settings` 同时出现时 fail-closed，避免当前 native cascade 错误覆盖。
- 调用链：CSS profile / inline style → ReaderCssDocument validation → parseCssSpanSpec → CssFontFeatureSpan → TextPaintMetrics/HTML measured column → ReaderView TextPaint.fontFeatureSettings → Canvas glyph shaping。
- 回归：ReaderCssDocumentTest 覆盖所有标准 caps 值、非法 shorthand 与混用低层 feature 的 fallback；LegadoPageHtmlCssNativeTest 覆盖每种值最终写入 TextPaint 的 feature tag，并覆盖混用属性 fail-closed。
- 文档：更新 reader-css-customization.md，明确支持的值、OpenType 映射和组合属性的安全边界。
- 验证：仅源码静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：660。
