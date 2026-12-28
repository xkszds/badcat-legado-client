# 第二类专属编号 765｜迁移 CSS tab-size 整数值到 Canvas

- 日期：2026-12-28；基于 main `c1aada95458663a0aed7f1cb482c8b2df3e6107f`；承接任务764；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产迁移

- `ReaderCssDocument.renderNativeRules` 与 HTML CSS parser 同步接受 `tab-size` 整数 1–32；0、超界、长度单位、auto、inherit 等值明确拒绝。
- 新增 `CssTabSizeSpan(spaces, depth)`，与 `CssWhiteSpaceSpan` 使用同一 CSS wrapper 嵌套深度。source/layout walker 不插入字符，正文坐标不变。
- `LegadoPageHtmlLayoutProducer.applyPreformattedTabStops` 在每个 TAB 位置查询最深有效 tab-size marker；用 `tab-size × 当前 TAB 字体空格 advance` 计算该段落的 tab stop。没有显式声明时回落 CSS 初始值 8。
- 同段落 TAB 的最终间隔不一致时仍 fail-closed，因为 Android `TabStopSpan` 是段落级停靠表，不能用一个 grid 假装支持同段不同 tab-size。

## 实际调用链

CSS profile / embedded stylesheet / inline style → native CSS gate → CSS cascade wrapper → `CssTabSizeSpan` → measured producer per-TAB style lookup → paragraph TabStopSpan grid → StaticLayout → measured HTML columns → Canvas。

## 回归源码

- JVM CSS projection：1/4/8/32 接受；0/33/4px/auto/inherit 拒绝。
- Parser instrumentation：级联 marker 的 spaces=4、深度选择及 source/layout 长度不变。
- Producer instrumentation：真实 `white-space:pre-wrap;tab-size:4` 的 B 起点等于四个空格 advance，且完整进入 native measured path。

## 边界与验证

- 显式 `tab-size` 仅支持 1–32 整数；CSS 长度值及动态混合字体 tab grids 暂不支持，保持 fail-closed。
- 不改变 CSS 默认八空格行为、pre-line 空白折叠、pre-wrap 自动换行或 HTML `<pre>` 保留字符；不解决 CSS `white-space:pre` 长行不换行。
- 仅源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。
