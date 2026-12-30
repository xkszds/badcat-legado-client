# 第二类专属编号 530｜统一原生 HTML 属性语义与 CSS/锚点读取

- 日期：2026-12-24；基线 main `b21539d2e9417fa025f463ca594f80f5a6e17da7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读：AGENTS 第二类迁移路线、五大类边界、第二类索引与 Task529/528/525/524/418；第三类索引/CI 摘要及第三类任务 507；固定上游 `TextChapterLayout.setTypeHtml` 与 Badcat HTML Spanned/Canvas source-map 生产路径。
- 根因：Task529 只统一图片尺寸预取与 alt 队列；HTML Spanned parser 仍保留独立正则属性读取和局部 Android 实体 decoder。CSS 选择器元素属性、style 合并、图片 source→ImageSpan 映射、id/name 锚点仍可能与资源 tokenizer 的 ASCII whitespace、完整命名/数字引用解码、首个重复属性语义不一致；CSS class 和 `~=` token matching 也未严格遵循 HTML ASCII whitespace。
- 修复：资源 resolver 暴露同一份 `parseHtmlAttributes` 与 ASCII 空白 token splitter；Spanned parser 的 CSS 属性、inline style、图片 source map、fragment id/name 全部改用共享解析器，移除局部 regex/二次实体解码；CSS class 与 `~=` 匹配复用 HTML ASCII whitespace tokenization。
- 真实链路：HTML tag → shared parseAttributes/Jsoup attribute-context decoder → CSS prepass/cascade + style declarations + img ImageSpan source mapping + anchorSourceOffsets → LegadoPageHtmlLayoutProducer source map → Canvas measured columns / fragment navigation。没有新增旁路 helper；现有生产消费者全部接入。
- 回归源码：Android parser instrumentation 新增 HTML5 `&sol;`、重复属性 first-wins、CSS 属性选择器与 fragment id 解码，以及 NBSP 不拆分 class/word token 的回归；原 Task529 src/alt regression 保留。
- 上游差异：固定上游 `TextChapterLayout.setTypeHtml` 直接经 Android HTML-to-Spanned 路径生成 ImageSpan；Badcat 为 CSS/source anchor/图片预取增加了预扫描和 source map。此次使这些额外解析路径遵守同一 HTML 属性契约，不改上游正文分块或资源请求 owner。
- 边界：未声称 Android Html.fromHtml 对全部 HTML5 character references 与 Jsoup tokenizer 完全一致；本任务统一 Badcat 自有属性消费者。SVG/字体/特殊资源、HTML tokenizer 全量规范、DOM injection/AdMark 和全阅读器等价仍未闭合。WebView fallback 保留。
- 状态：生产调用链静态复核并新增 instrumentation 源码；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`，不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 531。

