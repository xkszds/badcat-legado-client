# 第二类专属编号 778｜迁移 text-emphasis-style:none 默认声明

- 日期：2026-12-28；基于 main `3d8c563fc5531c692e1c8b00c4489a756656803e`；承接任务777；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- ReaderCssDocument 用户 CSS 白名单/native projection 与 HTML Spanned parser 未接入 `text-emphasis-style`；显式初始值 `none` 不绘制强调标记，也不影响字体度量，但此前会触发整段 CSS fallback。
- 现仅接受 `text-emphasis-style:none`，通过现有带 nesting depth 的 `CssDefaultNoOpSpan` 保留声明范围；不创建 glyph、绘制或度量 span，不改变正文、StaticLayout 或 UTF-16 source/layout map。
- `filled`、`open`、`dot`、`circle`、`sesame`、`double-circle`、`inherit` 等实际标记样式继续 fail-closed，直到 Canvas 实现其位置/方向/字体绘制。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser none no-op marker → measured producer → Canvas columns。
- JVM projection 覆盖 none 接受与可见标记值拒绝；Android parser 覆盖 inline/stylesheet、marker、source/layout UTF-16 长度与非 none 值拒绝；producer 覆盖 native CSS profile 到 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的章节正文仍由 Spanned/StaticLayout 测量；本任务只接受不生成任何 emphasis mark 的 CSS 初始值。
- 可见 emphasis mark 的绘制与垂直/水平位置仍需独立原生实现，当前继续使用旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
