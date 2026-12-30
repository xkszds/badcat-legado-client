# 第二类专属编号 705｜默认 mfenced 接入受限复合表达式 operand

- 日期：2026-12-27；基线 main：1bbac2b65e675e7da5829ec960e30834cfebc6eb；承接任务704；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游阅读页仍通过 HTML/Spanned 与 TextHtmlColumn 测量绘制；本地 MathML 继续使用已建立的 tracked tree、TagHandler frame、synthetic source map 和 Canvas measured columns。
- 缺口：任务704已支持1至32个 mfenced 直接 token，但一个 mfenced operand 若是 mrow、mfrac、msqrt、mroot 或嵌套 mfenced，仍因 validToken-only 限制整块回退 WebView；这些表达式本身已有受限 validExpression 与 TagHandler 线性表示能力。
- 修复：mfenced 的每个直接 operand 现在走现有 bounded validExpression(structuredDepth, allowMrow=true)；保留1..32 direct child 限制、无属性/无直接非空文本、每个 operand 必须可见。支持现有安全子集中的 token、单层 mrow 和有界结构化表达式；不新增 MathML tag、属性或二维公式 renderer。
- 调用链：tracked MathML root → mfenced direct-child validator → bounded validExpression recursion → existing mrow/structured TagHandler frames → prior-child-end comma insertion → source-map synthetic anchors → Spanned/StaticLayout → Canvas columns → ReaderView。
- 生命周期/映射：mrow/structured operand 完成时记录 pendingSeparatorOffset；下一个 mfenced direct child 开始时把逗号插入前一 operand 的结束位置，避免逗号跑到标签间格式空白后面；嵌套 frame 的 separator 状态独立于父 frame。
- 回归源码：parser instrumentation 覆盖 mrow 及 mfrac operand 的线性输出、嵌套 mrow fail-closed；producer instrumentation 覆盖 mrow+mfrac 混合 operands 的 Canvas measured columns；JVM contract 固定 validExpression 复用和可见内容门禁。
- 边界：mfenced 自身仍仅允许默认无属性 delimiters/separators、1..32 operands；operand 仅接受现有受限 MathML 子集。未知元素/属性、非法嵌套、超过结构深度和二维结构继续 fail-closed。
- 验证：仅静态源码/上游/生产调用链与回归源码审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：706。
