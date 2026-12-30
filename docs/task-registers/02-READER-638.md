# 第二类专属编号 638｜补齐 CSS text-decoration 组合 shorthand 的原生解析

- 日期：2026-12-26；基线 main：`e935e96bfcdd929f332ae750c5529d04aa2edb6d`；承接任务 637；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务 580 已迁移 `text-decoration-color/style/thickness` 独立 longhand，任务 581 已迁移 `text-decoration-line`；但 `text-decoration` shorthand 仍只接受 line token。合法组合值（例如 `underline wavy #123456 2px`）会被 native profile gate / HTML parser 拒绝，无法进入 Canvas 原生排版。
- 上游对照：固定上游 `TextChapterLayout.kt` 仍以 `htmlContent.parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 并交给 StaticLayout；组合 shorthand 的 CSS 扩展属于 Badcat ReaderCssDocument/Spanned/Canvas 层，不修改 Legado 分页、测量或正文模型契约。
- 修复：解析器按括号/引号边界切分 shorthand token，允许 line（underline/overline/line-through）、style（solid/double/dotted/dashed/wavy）、color（currentColor、Android 可解析颜色、受限 rgb/rgba）和 thickness（auto、0、px、pt、%）以任意顺序组合；line 分量允许省略并按 CSS 初始 none 处理，shorthand 自身建立装饰属性 owner；同一分量重复、冲突、none 混用和未知 token 继续 fail-closed。shorthand 先重置前置 longhand，再将显式组件传入既有无度量影响的 marker；同一声明块后续 longhand 仍可覆盖。
- Native CSS profile：同步校验相同 shorthand token 集合与厚度上限（绝对值 4096、百分比 1600），避免 profile gate 接受而 HTML parser 随后拒绝。
- 实际调用链：CSS profile / source stylesheet / inline style → ReaderCssDocument.sanitizeDeclarations/renderNativeRules → HTML cascade → parseCssSpanSpec → CssTextDecoration{Style,Color,Thickness}Span → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn → LegadoPageReaderView Canvas painter。
- 回归源码：ReaderCssDocumentTest 覆盖组合 shorthand 放行、非法重复组件/未知 token 拒绝；LegadoPageHtmlSpannedParserTest 覆盖任意顺序、rgba/currentColor、px/pt/%/auto、冲突拒绝和 source map；LegadoPageHtmlLayoutProducerTest 覆盖 shorthand marker 到 measured column 的样式/颜色/厚度与 UTF-16 source offset。
- 边界：不支持 from-font、calc()、现代 slash-alpha/颜色空间语法；这些继续 fail-closed 并保留 WebView fallback。未改变 StaticLayout、正文 UTF-16、图片/链接坐标和阅读器状态。旧阅读器主体与 WebView fallback 保留。
- 验证：源码/差异静态复核；Gradle/Kotlin 编译、JUnit、Android instrumentation、API28/35、CI、APK 均 NOT RUN；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：639。
