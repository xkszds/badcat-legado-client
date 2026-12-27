# 第二类专属编号 707｜受限 MathML mspace 水平 advance 接入 Canvas

- 日期：2026-12-27；基线 main：806f62537ce2e8b7eb9b9dafe4295d95040946ba；承接任务706；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游对照：固定上游 `TextChapterLayout` 仍通过 Android `Spanned/StaticLayout` 测量 HTML 文本列，`TextHtmlColumn` 按测量几何绘制文本；上游没有 MathML 专用空间布局器。此扩展复用相同测量/绘制契约，不修改 Legado 章节正文模型。
- 缺口：任务695–706已将安全 token、上下标、分数/根式、mfenced 与 mphantom 接入原生链，但合法空元素 `mspace` 仍被 MathML allowlist 拒绝。若将其丢弃，公式中的显式水平间距会收缩并改变表达式布局。
- 实现：活动 MathML root 内的 `mspace` 加入 allowlist；只允许空元素与可选 `width` 属性，兼容显式闭合与 MathML 自闭合形式。宽度支持缺省/0、非负且不超过16em的 `em`/`mu`，以及 veryverythin 至 veryverythick mathspace 命名值；负值、超限、px/pt/%/未知单位、height/depth 和其它属性继续 fail-closed。
- 生产调用链：HTML5 tracked MathML tree → mspace width validation → 有序 source-prepass width queue → TagHandler frame → U+200B generated marker + `MathMlSpaceSpan(ReplacementSpan)` → Android `StaticLayout` 按 textSize 计算真实 advance → HTML producer ReplacementSpan allowlist 接受 MathMlSpaceSpan → 读取 measured primary-horizontal geometry → `LegadoPageHtmlColumn` 空白 marker → ReaderView Canvas（marker 无墨迹但保留占位宽度）。generated span 由现有 `createSourceLayoutMap` 在显式关闭标签边界或自闭合开始标签范围内消费，源 HTML 长度与 UTF-16 坐标不变。
- 状态/生命周期：空间列不请求网络/图片资源、不创建额外 View；宽度由当前测量 paint 的 textSize 决定，跟随字号/布局重新测量；marker 的 ReplacementSpan 与 source-map synthetic marker 共享同一字符范围。
- 回归源码：Android parser instrumentation 覆盖 0.5em 的实际 ReplacementSpan advance、source-map 结束标签锚点、未知单位与垂直尺寸拒绝；producer instrumentation 覆盖 24px 字号下 0.5em 形成约12px 的 measured Canvas 列；JVM contract 锁定 allowlist、span 和 producer 接线。
- 呈现边界：只支持水平正向 advance；不支持 mspace height/depth、负间距、复杂 CSS cascade、二维 MathML 或任意 MathML 属性。超出范围仍通过既有 unsupportedReason 回退按需 WebView。
- 验证：仅静态源码与调用链审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体与按需 WebView fallback 保留。下一条第二类专属编号：708。
