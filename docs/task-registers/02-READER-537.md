# 第二类专属编号 537｜CSS 属性存在性预检统一活动 HTML tokenizer

- 日期：2026-12-25；基线 main：`bc864333ef3f0be4b26d08d59005293d95973be7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task536/535/521/418。
- 根因：Task536 已统一 style/script 内容与 CSS 收集边界，但 normalizeHtmlCss 随后仍以全局正则搜索 `style=`、`class=`、`id=`。注释、script 字符串、template、SVG/MathML 中的伪属性仍可误触发 native CSS 预处理，或令本来可原生显示的章节被错误判定为 class-without-embedded-css 并回退 WebView。
- 修复：共享 HTML 扫描器现在为活动 HTML 元素记录 CSS 相关属性；style/script raw-text 元素也保留属性与活动命名空间标记。normalizeHtmlCss 的 inline-style/class/id 检测改为只消费 tokenizer 确认的活动元素属性，不再对整段源文本做全局正则判断。资源标签仍只按既有 name 分派，新增的普通元素 metadata 不会成为 stylesheet/image/base 请求。
- 回归源码：新增 Android instrumentation，注释、script 字符串、template、SVG、MathML 内的 class/id/style 伪属性不得触发 CSS fallback；同时锁定真实活动元素 class 且无内嵌 CSS 时仍返回 `html-class-without-embedded-css`，保留原有 fail-closed 行为。
- 上游对照：固定上游 `TextChapterLayout.setTypeHtml()` 将章节 HTML 直接交给 `parseAsHtml(FROM_HTML_MODE_COMPACT)`；Badcat 的 CSS 预检属于额外 native prepass，必须基于 tokenizer 确认的活动 HTML 元素，而不能把注释或惰性/外来 DOM 中的标签形文本当作实际属性。
- 边界：只修复 CSS 预检的属性存在性判断，不扩大 CSS selector/property 子集，不改变 DOM 渲染语义；WebView fallback 保留。
- 状态：生产扫描器/预检调用链与 instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 538。

