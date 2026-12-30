# 第二类专属编号 700｜受限嵌套 MathML 表达式与分组语义接入 Canvas

- 日期：2026-12-27；基线 main：1e30e379dfd93a991a0b9923439683010c6f841a；承接任务699；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游与现状：固定上游阅读页仍以 Spanned/StaticLayout 文本列测量与绘制为基础，没有可直接移植的完整二维 MathML 排版器。Badcat 任务697–699已将受限 MathML token、分数、根式、indexed root 与 synthetic source mapping 接入原生 HTML→Spanned→Canvas 链；此前嵌套结构统一 fallback，且 mrow 分组若不显式标记会让线性输出丢失操作数范围。
- 本任务实现：
  - 将活动 MathML 结构验证收口为递归 allowlist：mfrac/msqrt/mroot 最多两层结构深度；mrow 只允许单层，内部可组合 token、上下标及受限结构；mfrac 恰好两个操作数，msqrt 至少一个操作数，mroot 恰好两个操作数且 index 必须是非空直接 token。msup/msub 仍只接受两个非空直接 token。
  - 为 mfrac/msqrt 的 mrow 操作数生成括号；结构化公式嵌套在 mrow/mfrac/msqrt/mroot 中时也生成括号，保持分组语义。已有 mfrac slash、msqrt radical prefix、mroot root(radicand,index) 语义不变。
  - 扩展 MathMlFrame grouping state；所有生成括号、分隔符、radical/root glyph 继续由 MathMlGeneratedSpan 标记。source-map 构建器现在能在同一原始 tag boundary 连续消费多个 synthetic spans，按源 UTF-16 边界映射，不伪造原始源字符。
  - 修正 mroot index 误接受 mrow 的结构缺口；深度超过两层、嵌套 mrow、空/空白操作数、未知节点/属性、交互祖先及不支持的 CSS 仍 fail-closed 到 WebView。
- 生产调用链：HTML5 tracked MathML tree → 递归结构/深度 allowlist → TagHandler frame stack → generated grouping spans → source-map synthetic boundary mapping → Android Spanned/StaticLayout → HTML producer measured columns → ReaderView Canvas。
- 回归源码：Android parser instrumentation 覆盖分组 mrow、嵌套 fraction/root、深度上限、mroot index 类型与 source-map tag-boundary；HTML producer instrumentation 覆盖 measured columns；JVM contract 锁定递归门禁、深度限制、grouping span 和连续 synthetic mapping。
- 验证：只做静态源码/测试/调用链审查；Gradle、Kotlin compile、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类与 APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体和按需 WebView fallback 继续保留；本任务是受限线性表达式扩展，不宣称完整二维 MathML 等价。
- 下一条第二类专属编号：701。
