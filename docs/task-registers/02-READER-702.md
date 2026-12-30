# 第二类专属编号 702｜默认 mfenced 二元表达式接入 Canvas

- 日期：2026-12-27；基线 main：3f098a77bae065480e701c25bef479f61b7452c9；承接任务701；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游阅读页没有完整 MathML 二维排版器；Badcat 原生 MathML 路径以 tracked HTML5 tree、TagHandler frame、MathMlGeneratedSpan、source-map 和 Canvas measured columns 为基础。
- 实现：将 mfenced 纳入活动 MathML allowlist，仅接受无属性、恰好两个非空直接 token 子节点的默认 fence 形式；输出默认左括号、逗号分隔和右括号，即 (a,b)。mfenced 可作为受限 mfrac/msqrt/mroot/mrow 表达式的子项；未知属性、自定义 delimiters/separators、单项/多项及嵌套 operand 仍 fail-closed。
- 生命周期与映射：TagHandler 对 mfenced 开始/第一个子项结束/元素结束生成括号、逗号、括号三个 MathMlGeneratedSpan；现有 source-map 连续 synthetic-span 消费器将它们映射到对应原始 UTF-16 tag boundary。作为 mfrac operand 时，mfenced 关闭括号与外层 fraction separator 在同一边界依序消费。
- 生产调用链：HTML5 tracked MathML tree → mfenced default-shape validation → TagHandler frame/direct-child count → generated fence/separator spans → source-map boundary mapping → Spanned/StaticLayout → measured columns → ReaderView Canvas。
- 回归源码：Android parser instrumentation 覆盖默认输出、三个 synthetic anchor、fraction operand、非法 child count 与自定义属性；HTML producer instrumentation 验证 measured columns；JVM contract 锁定 mfenced allowlist、frame separator 与生成标记。
- 验证：只做静态源码/测试/调用链审查；Gradle/Kotlin compile/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体和按需 WebView fallback 保留；本任务仅实现默认双 token mfenced 线性形式，不宣称完整 MathML mfenced attributes/separator list 等价。
- 下一条第二类专属编号：703。
