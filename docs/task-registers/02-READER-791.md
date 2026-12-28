# 第二类专属编号 791｜将安全单注音 HTML ruby 迁入 Canvas

- 日期：2026-12-28；基线 main：`0525dcb4ea166fe2e16a5e9fa538611435b09a07`；承接任务790；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧 WebView 对 HTML `ruby/rt/rp` 提供注音排版；原生 HTML TagSoup 路径此前没有 ruby 语义处理，可能把注音与括号回退文本按普通正文连续排版。阅读器样式快照虽保留 `enableRuby`，但原生 HTML measured-column 没有 ruby column/draw 路径。
- 实现：HTML5 DOM 校验活动 ruby，只允许无属性、单个 rt 注音、纯文本 rb/rt/rp 的简单结构；模板/noscript 中惰性 ruby 不影响原生布局。TagHandler 将整个 ruby run 作为一个 ReplacementSpan，测量宽度取 base/annotation 较大值并扩展行 ascent；producer 将该范围消费为单个 measured HTML column，保留源 UTF-16 范围；Canvas 使用既有高亮绘制器绘制 base，并在上方居中绘制半字号注音。
- CSS/复杂边界：ruby/rt/rp/rb 专属 CSS selector、通配符/`:not()`、带属性的 ruby 节点、多重注音、嵌套/非文本结构继续 fail-closed 到 WebView。ruby 的原始字符仍保留在 Spanned/source-layout stream 中；本项不改变书源正文抓取、TTS 文本抽取、书签和 DOM 兼容语义。
- 生产调用链：BookContent HTML → `prepareRubyHtml` → `Html.fromHtml/TagHandler` → `RubySpan` → `LegadoPageHtmlLayoutProducer` measured column → `LegadoPageReaderView` Canvas ruby draw；不完整/复杂结构沿现有 unsupportedReason 门禁回到 WebView。
- 回归源码：parser instrumentation 覆盖基础注音、源映射、ReplacementSpan 行度量、复杂结构/CSS fallback 与 inert template；reader contract 锁定 parser→producer→model→Canvas 绘制接线。
- 验证：仅静态源码审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类 NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：792。
