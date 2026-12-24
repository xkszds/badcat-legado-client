# 第二类专属编号 539｜CSS 结构事实排除 noscript 惰性子树

- 日期：2026-12-25；基线 main：bd20a43ea4943ac9147d3d4dfda2d8e5b19db21c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task538/537/536/521/418。
- 根因：Task538 的 Jsoup HTML5 结构事实筛选排除了 template 与 SVG/MathML 外来内容，但遗漏了共享资源 tokenizer 已按 scripting-enabled 文档语义排除的 noscript 子树。Jsoup 树中的 noscript 后代若携带 class/id/结构选择器，可能被 CSS native prepass 当作活动 HTML 元素并应用样式，而同一文档资源/图片扫描已将它们视为惰性文本。
- 修复：HTML5 结构事实的活动元素判定统一排除 noscript 子树；noscript 元素自身仍保留在父级结构中，只有其后代不参与 CSS selector 匹配、兄弟计数和 rewrite。
- 实际调用链：normalizeHtmlCss() → shared HTML resource scan → buildCssElementFacts() → active start/end offsets + structural selector facts → CSS matching/rewrite → Html.fromHtml → measured HTML columns → Canvas。修复直接收紧生产 prepass 的 active-tree gate，不增加旁路路径。
- 回归源码：扩展 cssStructuralFactsIgnoreCommentRawTextTemplateAndForeignMarkup，加入 noscript 内带 .target 的伪段落，验证其文本不获得 native CSS span；既有活动元素与其它惰性/外来区域 fixture 保留。
- 上游/语义边界：固定 Legado TextChapterLayout.setTypeHtml() 仍将 HTML 交给 Android HtmlCompat/Spanned；Badcat 的结构预处理采用共享扫描器已确认的 scripting-enabled 活动文档边界。此修复不宣称 TagSoup 与浏览器 DOM 全量等价。
- 状态：生产代码、Android instrumentation 回归源码、第二类索引与 quick-start 已同步；仅静态源码/调用链审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第二类专属编号 540。
