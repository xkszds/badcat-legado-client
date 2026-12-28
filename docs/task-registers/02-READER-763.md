# 第二类专属编号 763｜迁移 CSS white-space:pre-wrap 与 pre-line

- 日期：2026-12-28；基于 main `d686c07e3d0348c95fb4cc18ae125e9a41cd635b`；承接任务762；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产迁移

- `ReaderCssDocument.renderNativeRules` 与 HTML CSS parser 的白名单同步接受 `white-space:normal`、`pre-wrap`、`pre-line`；CSS `pre`、`nowrap`、`break-spaces`、`inherit` 继续拒绝。
- CSS white-space 值不再只是“接受声明”的布尔标记；通过 `CssWhiteSpaceSpan` 将每个元素最终声明的模式和 CSS wrapper 嵌套深度带入 Spanned。
- source-layout walker 对每个源文本片段查询当前位置最深的 white-space marker；没有 CSS marker 时，HTML `<pre>` 提供默认预格式模式，其余元素使用 normal。父元素声明自然覆盖未重写的子元素，子元素显式声明可覆盖父元素。
- `pre-wrap` 保留普通空格、TAB 和显式换行，允许 StaticLayout 按可用宽度自动换行；`pre-line` 折叠水平空白但保留显式换行。CRLF 的两个源 UTF-16 单元映射到一个布局 LF，实体 TAB 按当前模式处理。
- HTML `<pre>` 的 CSS `white-space:normal` 现在可通过 CSS marker 正确覆盖基础预格式模式；stylesheet 与 inline style 不再因“存在任意作者 CSS”而一概回退。

## 实际调用链

CSS profile / embedded stylesheet / inline style → native CSS gate → selector cascade / CSS span wrapper → TagHandler `CssWhiteSpaceSpan(mode, depth)` → `createSourceLayoutMap.whiteSpaceModeAt` → `appendTextUnits` mode-specific UTF-16 mapping → StaticLayout → measured HTML columns → Canvas。

## 回归源码

- JVM CSS projection：normal/pre-wrap/pre-line 接受；pre/nowrap/break-spaces/inherit 拒绝。
- Parser instrumentation：pre-wrap 连续空格、TAB、实体 TAB、CRLF；pre-line 水平空白折叠与显式换行；父元素继承与子元素 normal 覆盖；source→layout / layout→source。
- Layout producer instrumentation：两种模式均保持 native complete 并进入 measured Canvas columns；pre-wrap 长文本发生 StaticLayout 自动换行。

## 边界与验证

- CSS `white-space:pre`（不换行）、`nowrap`、`break-spaces` 仍 fail-closed；不以 NBSP 替换普通空格，不改变可断行空格的宽度/语义。
- HTML `<pre>` 的空格/TAB/显式换行保留已迁移，但长行仍由 StaticLayout 自动换行，尚未等价实现 CSS `pre` 的不换行语义；该差异必须在后续任务处理或明确 fallback。
- 不删除旧阅读器主体/WebView fallback；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。
- 仅静态源码审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。