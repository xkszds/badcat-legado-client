# 第二类专属编号 713｜修复嵌套 MathML mspace 的 linebreak 前置校验

- 日期：2026-12-27；基线 main：30778cd40ece03847c82bc32f3b4e3c2f27d02ec；承接任务712；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 `TextChapterLayout` 将章节 HTML 解析为 Spanned，由 Android StaticLayout 测量，再将测量后的文本列交给 Canvas；上游没有 MathML 专用排版器。本修复继续使用现有受限 MathML → TagSoup/Spanned → StaticLayout → measured Canvas column 路径。
- 缺口与根因：任务712在 MathML 后续元素遍历中允许 mspace 的 `linebreak` 属性，并支持 `auto`/`nobreak`；但递归 `validExpression()` 的 mspace 分支仍只允许 `width`/`height`/`depth`，没有同步检查 `linebreak` 值。根元素的直接子项校验先执行，因此直接 mspace 和 mrow/结构化表达式中的 mspace 会在后续提取 MathMlSpaceMetrics 前被拒绝，任务712新增能力无法完整到达生产处理链。
- 修复：递归 mspace 门禁允许 `linebreak` 属性，并在该层将缺省值规范化为 `auto`，只接受 `auto`/`nobreak`；newline、goodbreak、badbreak 和未知值仍 fail-closed。后续属性遍历保留相同校验，避免不同解析阶段的能力边界漂移。
- 生产调用链：HTML5 tracked MathML tree → recursive validExpression mspace gate → mspace attribute/value validation → MathMlSpaceMetrics ordered queue → TagSoup opening callback → optional WORD JOINER + U+200B/MathMlSpaceSpan → StaticLayout measured advance → HTML producer measured columns → ReaderView Canvas。
- 回归源码：
  - Android parser instrumentation：保留直接 mspace nobreak marker/ReplacementSpan/source-map 断言；新增 mrow 内 nobreak 接受与两侧 WORD JOINER 断言；新增嵌套 newline 拒绝断言。
  - JVM contract：明确检查 validExpression() 的 mspace 属性 allowlist 包含 linebreak，并检查该递归门禁只接受 auto/nobreak。
- 范围边界：只修复任务712属性扩展未同步到递归校验器的缺口，不新增 MathML break mode；forced newline 与 good/bad break priority 仍不宣称原生支持。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 审查状态：已对照固定 Legado 上游 TextChapterLayout/HTML 测量列契约，并静态检查生产 parser、source-map、producer 与 ReaderView Canvas 交接；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：714。
