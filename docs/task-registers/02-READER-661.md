# 第二类专属编号 661｜修正 em/百分比装饰粗细的声明元素字号解析

- 日期：2026-12-26；基线 main：`c061f9909e85a55520155bf5f328657545fe81fc`；承接任务 660。
- 复核：任务660把 em/% 粗细乘以每个 measured child column 的 textSize，这是错误的。CSS Text Decoration Level 4 规定 text-decoration-thickness 不继承，但父元素产生的 decoration 会延伸到后代；相对值按 decoration originating element 的 font-size 计算，厚度在整段装饰范围内保持一致，不随子元素字号变化。规范：https://www.w3.org/TR/css-text-decor-4/#text-decoration-thickness-property
- 修复：为同一次 `applyCssSpanSpec` 产生的 `CssFontSizeSpan` 与 `CssTextDecorationThicknessSpan` 加入 ownerToken；measured producer 对相对厚度查找覆盖完整 decoration span 的字号 span，按范围从外到内应用。优先同 owner 的字号、较大范围祖先字号；同范围祖先按 Spanned span 顺序识别，排除后关闭合的子元素字号。最终将 fraction × originating fontSize 解析为固定 px，所有后代列复用。
- 调用链：CSS style → applyCssSpanSpec ownerToken → CssFontSizeSpan/CssTextDecorationThicknessSpan → measured producer resolve owner font size → LegadoPageHtmlColumn.decorationThicknessPx → Canvas painter。
- 回归：新增父元素 20px + 0.5em 装饰、子元素 40px/10px 字号的恒定 10px 测试；新增父级字号 span 与子级内容范围相同的嵌套场景，确保不误取子字号；同一元素自身 40px + 0.5em 仍为 20px。
- 文档：更正任务660的“每列字号解析”说明，改为 decoration originating element 字号；列出 CSSWG 规范边界。
- 验证：源码与 CSSWG 规范静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：662。
