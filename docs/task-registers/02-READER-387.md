# 第二类专属编号 387｜双页 ReviewColumn 回归覆盖部分 UTF-16 范围重叠

- 日期：2026-12-23；基线 main：`a83c7559bfe0361e47d641914979b1cfe4c5d811`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复查 386 后发现回归边界不足：原测试的第二行与 ParagraphEdge 完全不相交，只能证明按段落号匹配会泄漏，不能区分“完整覆盖”与“任意范围相交”两种错误实现。
- 加强 `LegadoPageDoublePageComposerTest.duplicateParagraphNumbersDoNotLeakReviewGapAcrossDifferentSourceRanges`：同一个 edge 范围设为 UTF-16 0..12；左行 0..4 被完整覆盖，右行 10..15 仅部分重叠。断言左侧 ReviewColumn 应用 8px residual gap，右侧仍保持无 gap 的原始位置。
- 生产代码复核：双页 composer 与普通 ReviewColumn producer 均要求 edge 完整覆盖当前行；`LegadoPageTextLine` 初始化约束保证 `chapterPosition + text.length` 不溢出。本次无需重复改动生产逻辑。
- 边界：仅增强第二类双页高亮尾部间距的防退化回归；不改生产排版、普通单页、review count/key、第三类运行时、UI、WebView fallback、原始 APK/原始数据。
- 验证：完成固定上游 `HighlightSpacing.resolve` 对照及双页/普通 producer 源码静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器。
