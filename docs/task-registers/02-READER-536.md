# 第二类专属编号 536｜统一内嵌 CSS 提取与活动 HTML 文档边界

- 日期：2026-12-25；基线 main：`a25d5922df92f6affb016e967a5a9170318f71bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task535/521/418。
- 根因：`LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 仍用全局正则扫描/移除 `<style>` 与 `<script>`，与已按 HTML tokenizer 区分注释、raw-text、template、SVG/MathML 外来内容的共享资源扫描器不一致。伪 style 可进入 CSS cascade；全局替换还可能改写脚本字符串或惰性/外来子树。
- 修复：共享 `HtmlResourceTag` 增加原文 raw-text 内容边界及活动文档标记；CSS 仅消费活动 HTML 命名空间、非 template 的 style 与有效 stylesheet link；所有 style/script raw-text 正文按原文 offset 从后向前剥离，避免伪样式文本泄漏且不改写注释/属性中的标签形文本。扫描语法无法确认时 fail-closed，保留 WebView fallback。
- 回归源码：新增 Android instrumentation，先声明有效蓝色样式，再在注释、script 字符串、template、SVG 中放置冲突红色伪 style；断言活动正文只应用蓝色、脚本文本不泄漏。
- 上游对照：固定上游 `TextChapterLayout.setTypeHtml()` 将 HTML 交给 `parseAsHtml(FROM_HTML_MODE_COMPACT)` 后测量；Badcat 额外做 CSS 提取、资源预取与 source-map 处理，因此前置扫描必须共享同一活动 HTML 边界，不能用正则扩大上游文档资源集合。
- 边界：只修复内嵌 CSS 资源识别/剥离边界，不代表 template/foreign DOM 的全部渲染等价，也不代表 CSS/HTML 全量兼容；WebView fallback 保留。
- 状态：生产代码与 instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 537。

