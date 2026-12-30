# 第二类专属编号 708｜修复 MathML mspace 自闭合元素的 TagSoup 生命周期

- 日期：2026-12-27；基线 main：87c345bb5c2b016877e4c9d47312cc60e1ad6aa0；承接任务707；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游对照：固定上游 `TextChapterLayout.setTypeHtml` 仍通过 AndroidX `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler=...)` 生成 Spanned，再由 StaticLayout 测量 HTML 列；上游 `TextHtmlColumn` 消费测量列并在 Canvas 绘制。上游没有独立 MathML 解析器；本地受限 MathML 扩展必须遵守同一 TagSoup/Spanned 生命周期。
- 缺口与根因：任务707虽识别 MathML `mspace` 自闭合源标签，但 TagHandler 将它当普通成对元素压入 `MathMlFrame`，只在 closing callback 生成 U+200B + `MathMlSpaceSpan`。Android `Html.fromHtml` 使用 HTML TagSoup 规则处理 foreign-content 自闭合标记，不保证为未知 `mspace` 发出匹配 end callback；因此自闭合空元素可能没有 advance，且空 frame 会滞留并影响后续 MathML 子节点/分隔符。
- 修复：`mspace` 在 opening callback 即消费有序 width queue，并在当前空元素源边界立即生成不可见 marker + ReplacementSpan；不再建立等待 closing callback 的 MathMlFrame。显式闭合与自闭合标签统一按空元素语义处理；对作为 `mfrac`/`mroot` 首操作数或 `mfenced` operand 的 mspace，保留原有 slash/comma separator 与 pending separator 顺序。
- 生产调用链：HTML5 tracked MathML tree → width validation/ordered queue → TagSoup opening callback → U+200B + MathMlSpaceSpan → StaticLayout measured advance → HTML producer allowlist → measured Canvas column → ReaderView。
- 回归源码：parser instrumentation 覆盖显式/自闭合空元素、连续两个不同宽度的自闭合 mspace、源锚点、后随格式空白，以及 mfrac/mroot/mfenced 中 mspace operand 的 slash/comma 顺序；producer instrumentation 同时覆盖显式闭合与自闭合宽度；JVM contract 锁定 opening-callback 直接生成且不依赖 closing frame。
- 边界：不扩展 MathML 语法/二维排版；原有宽度限制、root/template 隔离、非法属性 fail-closed 和 WebView fallback 不变。旧阅读器主体不删除。
- 验证：静态源码/调用链与回归源码审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器或操作原始 APK/数据。
- 下一条第二类专属编号：709。
