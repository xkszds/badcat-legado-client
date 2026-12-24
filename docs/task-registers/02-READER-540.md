# 第二类专属编号 540｜防止不匹配的外来结束标签提前退出 SVG/MathML 状态

- 日期：2026-12-25；基线 main：5d16918227519a21d850751ab98ffcd512860a4d；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task539/538/521/418。
- 根因：共享 HTML 资源扫描器以单个 foreignContentDepth 计数追踪 SVG/MathML。遇到 SVG 内不匹配的 `</math>`，或 MathML 内不匹配的 `</svg>`，都会无条件减小计数；随后外来子树中的伪 `base/link/style` 会被误判为活动 HTML 文档资源，污染文档 base、触发 CSS 请求或改变 native stylesheet 顺序。
- 修复：用有序 foreign root 名称栈替代无类型深度计数；只有存在匹配的 `svg/math` 根结束标签时才从该根及其嵌套根退出，未匹配的外来结束标签不改变状态。HTML template 深度、raw-text 跳过和既有资源收集入口保持原有语义。
- 实际调用链：`scanHtmlResourceTags()` → `extractDocumentBaseHref()` / `extractStylesheetHrefs()` / `resolve()` inline stylesheet 收集 / `orderedStylesheets()` → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` → HTML Spanned → measured columns → Canvas。修复位于共享扫描器状态源，所有消费者一致受益。
- 回归源码：新增 JVM 回归同时覆盖 SVG 内伪 `</math>` 与 MathML 内伪 `</svg>`；断言两种伪 base/link/style 均不进入文档资源，真实 base、inline stylesheet、外部 stylesheet 与原有顺序保持不变。
- 固定上游边界：固定 Legado `TextChapterLayout.setTypeHtml()` 仍通过 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT)` 进入 Android Spanned；本修复只收紧 Badcat CSS/资源预处理的 HTML 文档边界，不宣称 SVG/MathML 图形内容原生渲染等价。
- 状态：生产扫描器与 JVM 回归源码已修改；静态审查共享调用链及固定上游入口。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，未改 workflow、不访问服务器、不操作原始 APK/原始数据；WebView fallback 保留。下一条第二类专属编号 541。
