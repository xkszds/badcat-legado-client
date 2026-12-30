# 第二类专属编号 762｜将 HTML <pre> 基础保留空白迁入 Canvas

- 日期：2026-12-28；基于 main `1c06b70176d7579a006b3ca914830a2df772db01`；承接任务761；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 迁移内容

- 在 HTML→Spanned source-map walker 中跟踪活动 `<pre>` 元素栈；仅在其文本内容范围内启用保留空白映射，不改变普通 HTML 的 `white-space: normal` 折叠规则。
- 预格式文本中的连续普通空格和 TAB 保持原字符与 UTF-16 长度；实体 TAB 解码为 TAB；LF、CR、CRLF 按预格式文本换行边界映射到 LF，CRLF 的两个源 UTF-16 单元映射到一个布局换行；form-feed 保留为原字符并保持一对一坐标。
- 仅当不存在作者 stylesheet、additional CSS 或 inline style 时允许原生 `<pre>`；一旦存在作者 CSS，因本轮尚未实现 white-space 级联覆盖计算，继续返回明确 unsupported reason，避免把 `white-space: normal` 等覆盖错误地忽略。
- 使用现有 `LegadoPageSourceLayoutMap` 记录直接源字符与 replacement 字符区间；不改变章节正文身份、书签/进度/锚点的统一 UTF-16 坐标契约。

## 实际调用链

原始章节 HTML → `normalizeHtmlCss` 的活动 HTML/CSS 检查 → Android `Html.fromHtml` / TagSoup Spanned → `createSourceLayoutMap` 活动 `pre` 作用域识别 → 保留空白 source/layout 映射 → `LegadoPageHtmlLayoutProducer` / StaticLayout → measured HTML columns → Canvas。

## 回归源码

- Parser instrumentation：重复空格、TAB、实体 TAB、CRLF、form-feed 原字符、布局长度、可见文本起点 source→layout / layout→source，以及连续空格不折叠。
- Layout producer instrumentation：确认 `<pre>` 不触发旧 WebView fallback，预格式文本进入 measured HTML columns，source length 与原始 HTML UTF-16 长度一致。
- CSS stylesheet/inline 覆盖回归：确认 `pre { white-space: normal }` 与 `<pre style="white-space:normal">` 在 cascade 尚未投影时明确 fail-closed。

## 保留边界与验证状态

- CSS `white-space:pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 继续 fail-closed；CSS cascade 对 `<pre>` 的覆盖继续 fail-closed。
- 普通 HTML 的 `white-space:normal`、NBSP 保留和既有折叠映射不变。
- 旧阅读器主体与 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 仅完成源码与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。