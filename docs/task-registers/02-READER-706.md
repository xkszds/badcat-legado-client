# 第二类专属编号 706｜MathML mphantom 透明墨迹接入 Canvas

- 日期：2026-12-27；基线 main：9dfe2a0c9a66dd8a44a3989f6deb8891fe474165；承接任务705；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定阅读页仍使用 Spanned/StaticLayout 保留字符测量与分页；Canvas measured HTML column 已携带 textColor、装饰和链接字段，因此可通过显式 phantom marker 覆盖绘制属性而不删字符、不改宽度。
- 缺口：安全 MathML 子集尚未支持 mphantom；遇到合法占位表达式时整段回退 WebView。原生 HTML producer 已支持 ForegroundColorSpan → LegadoPageHtmlColumn.textColor → Canvas draw，缺少的只是受限 MathML token gate 与实际 TagHandler span。
- 修复：将 mphantom 纳入 MathML allowlist；只接受1..32个非空、可见且由现有 bounded validExpression 支持的直接子项，不接受属性/直接非空文本。TagHandler 在元素关闭时对完整内容范围应用 MathMlPhantomSpan marker；HTML producer 显式将其 measured textColor 设为透明并抑制装饰/背景/链接绘制，保留文本 UTF-16/source map、Spanned 度量和 Canvas 行宽，不生成/删除源字符。
- 生产调用链：tracked MathML tree → mphantom child allowlist → existing expression parser/TagHandler → MathMlPhantomSpan marker → HTML StaticLayout measurement → producer phantom gate → transparent measured HtmlColumn.textColor with decorations/background/links suppressed → ReaderView Canvas；普通兄弟节点保持原有颜色。
- 回归源码：parser instrumentation 覆盖内容保留、source map、透明 Span、兄弟文本不透明、空内容和33项上限；producer instrumentation 覆盖透明列仍进入 measured Canvas columns 且后续普通文本保持可见；JVM contract 锁定 allowlist 与透明 Span 的真实生产接线。
- 边界：仅隐藏安全 MathML 文本/线性表达式墨迹；不接受图片、任意 DOM、CSS cascade、未知属性或二维结构；不声称完整 MathML 等价。
- 验证：仅静态源码/上游/生产调用链与回归源码审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：707。
