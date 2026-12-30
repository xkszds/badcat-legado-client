# 第二类专属编号 701｜安全 MathML mover/munder 接入原生上下标度量链

- 日期：2026-12-27；基线 main：d8f0dc165d91753bf0b6f9743e9ad99584edd035；承接任务700；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游与本地链路：上游阅读页以 Spanned/StaticLayout 文本列测量和绘制为主，没有完整 MathML 二维排版器；Badcat 已有 msup/msub 的 SuperscriptSpan/SubscriptSpan → StaticLayout metric baseline → measured column baselineShiftPx → ReaderView Canvas 路径。
- 实现：扩展活动 MathML allowlist 至 mover/munder，严格要求两个非空直接 token 子节点且无属性/额外内容；base 可为 mi/mn/mo/mtext/ms，script 只接受非空 mi/mn/mtext/ms，不接受 mo accent token，避免将 overline/hat/vector 等二维 accent 错当普通上标。TagHandler 将 mover 第二 token 映射为 SuperscriptSpan，将 munder 第二 token 映射为 SubscriptSpan；mi 斜体、原始 HTML 长度、UTF-16 source map 和章节锚点保持不变。
- 生产调用链：HTML5 tracked MathML tree/allowlist → mover/munder token frame → 第二个 token 的 SuperscriptSpan/SubscriptSpan → Android StaticLayout measurement → metric baselineShift → measured HTML text column → ReaderView Canvas。
- 边界：仅支持非 accent 的简单 over/under script；accent 属性、mo accent glyph、嵌套二维表达式、munder/mover 多子节点、矩阵/表格、CSS cascade 与未知 MathML 结构继续 fail-closed 到按需 WebView。
- 回归源码：Android parser instrumentation 验证 mover/munder script span 与 accent fallback、原始 source mapping；HTML producer instrumentation 验证 measured column baselineShift；JVM contract 锁定 allowlist、script token gate 和真实 Span 生产链。
- 验证：只做静态源码/测试/调用链审查；Gradle/Kotlin compile/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体与按需 WebView fallback 继续保留；本任务是受限线性 script 表示，不宣称完整二维 MathML over/under/accent 等价。
- 下一条第二类专属编号：702。
