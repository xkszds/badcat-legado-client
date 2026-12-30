# 第二类专属编号 696｜将安全 MathML 上下标 token 接入 Canvas 度量链

- 日期：2026-12-27；基线 main：`894b4adbace0cc3efa350d96f3e951d13ad538c8`；承接任务695；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定上游 `TextHtmlColumn` 仍将 HTML 解析为 Spanned/StaticLayout 的文本列；没有独立 MathML 排版器。本地已有 HTML `sup/sub` 的 MetricAffectingSpan → StaticLayout → `baselineShiftPx` → Canvas 能力，本任务将 MathML 上下标严格映射到这条既有生产链，不改变 Legado 正文分页/坐标契约。
- 根因：任务695只允许线性 token/row，`msup/msub` 因未知标签被拒绝。Canvas 本身已有真实的上/下标度量绘制路径，但 MathML token 没有映射到 Android 的 `SuperscriptSpan/SubscriptSpan`。
- 修复：扩展 MathML allowlist 至 `msup/msub`，仅接受恰好两个直接 token 子节点、子节点只能是 `mi/mn/mo/mtext/ms`，且父节点不得含非空直接文本；不接受嵌套二维表达式、属性、额外节点或 malformed source range。保留 `msup/msub` 与 `mi` 为 TagHandler 可识别的未知标签；TagHandler 用有界元素栈统计两个直接子节点，仅在第二个 token 的真实 Spanned 范围应用 SuperscriptSpan/SubscriptSpan，并对 `mi` 应用 italic StyleSpan。原始 HTML 不插入字符、不改变 UTF-16 长度和 source map。
- 生产调用链：MathML HTML5 tracked tree/allowlist → 等长 math/mrow wrapper normalization → Android TagSoup TagHandler token frame → 第二个 token 的 SuperscriptSpan/SubscriptSpan + mi italic → Android StaticLayout measurement → measured `metricPaint.baselineShift` → `LegadoPageHtmlColumn.baselineShiftPx` → ReaderView Canvas baseline shift。源正文、链接/图片占位与章节 UTF-16 映射保持原位。
- 兼容边界：仅支持两个直接 token 子节点的简单上下标，例如 x²、aᵢ；分数、根式、复杂嵌套上下标、munder/mover、矩阵/表格、semantics/annotation、CSS cascade、未知属性/节点仍 fail-closed 到按需 WebView。MathML 存在 stylesheet/additional CSS 或活动 inline style 时仍整体 fallback。template/noscript 惰性内容不触发；SVG 链不变。
- 回归源码：Android parser instrumentation 覆盖 x²/aᵢ Span 范围与 source-map 坐标；HTML producer instrumentation 覆盖上下标最终 baselineShiftPx；JVM contract 锁定 TagHandler→StaticLayout→column→Canvas 真实生产链。测试源码已补，未执行。
- 提交后复核：静态 diff 检查发现既有 MathML allowlist contract 仍锁定任务695旧集合，已同步更新为包含 msup/msub；TagHandler parent 栈访问增加显式非空保护，并补充三子节点 malformed 上下标 fallback 回归。修正已进入后续原子提交。
- 状态：静态源码/调用链审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体及 WebView fallback 保留。下一条第二类专属编号 697。

---

