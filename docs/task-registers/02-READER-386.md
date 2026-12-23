# 第二类专属编号 386｜双页合成按 UTF-16 段落范围匹配高亮尾部间距

- 日期：2026-12-23；基线 main：`c018756dc0d0e275e503b4843fcc8ff9af1a1c5e`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegadoPageHighlightSpacing` 已明确段落编号可能在 HTML/title runs 或重建段落间重复，因此以 UTF-16 source range 识别段落边界；普通 `LegadoPageReviewColumnProducer` 也同时检查 paragraphNumber、line.chapterPosition 与 line.text.length。但 `LegadoPageDoublePageComposer` 仅按 paragraphNumber 取 `reviewGapPx`，会把一个段落的高亮尾部残余间距错误应用到同编号的另一个段落，令双页模式中的 ReviewColumn 横向位置偏移。
- 上游对照：固定上游 `HighlightSpacing.resolve` 以按顺序收集的真实 paragraph cells 处理边缘间距，不将 paragraph number 当作唯一段落身份。Badcat 普通 ReviewColumn 路径已有完整 UTF-16 范围约束，双页路径应保持相同契约。
- 修复：双页合成器选取 `ParagraphEdge` 时，除 paragraphNumber 外，要求 edge 的 `startUtf16/endUtf16` 完整覆盖当前行的 `chapterPosition..chapterPosition + text.length`；不匹配的重复编号 edge 不再泄漏到其他段落。
- 回归：扩展 `LegadoPageDoublePageComposerTest`，构造两个 paragraphNumber 相同但 UTF-16 范围不同的双页段落，只有第一段有 residual review gap，断言第一栏 ReviewColumn 应用间距、第二栏保持原位。
- 边界：第二类双页阅读器高亮/ReviewColumn 几何；不改普通单页路径、review count/key 数据、分页文本、上游数据、UI、第三类请求、WebView fallback、原版 APK/原始数据。
- 验证：完成固定上游源码对照、双页/普通 ReviewColumn 调用链静态审查及回归源码审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未访问服务器、未修改 workflow。
