# 第二类专属编号 573｜迁移 HTML/CSS 段落两端对齐到 Canvas

- 日期：2026-12-26；基线 main：`3ba51a710c24db9c2b36b89a1dd81c2d545125c9`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 572。
- 功能缺口：旧 WebView 对 HTML/CSS 的 `text-align: justify` 按段落执行两端对齐；Canvas HTML parser 仅支持 left/right/start/end/center，profile 原生 CSS 投影虽放行 text-align 属性，却未验证取值，最终在 parser 阶段 fail-closed 回退 WebView。新阅读器因此无法原生呈现常见的两端对齐段落。
- 迁移：CSS parser 将 justify 解析为 ALIGN_NORMAL + 独立 FullJustifySpan 标记；HTML measured producer 只对标记覆盖的非段尾行按可用宽度分配空格/字间距，保留图片/按钮槽位几何与末行自然对齐。RTL/混合双向文本 justify 暂不原生支持并明确 fail-closed；inline 元素上的 justify 也继续回退，避免把块级 text-align 错套到行内节点。
- 生产调用链：用户 CSS profile / HTML inline-style / stylesheet → ReaderCssDocument.renderNativeRules / normalizeHtmlCss → FullJustifySpan + AlignmentSpan → LegadoPageHtmlLayoutProducer StaticLayout measured columns → Canvas columns 绘制；正文 UTF-16 source map 不变。
- 固定上游：核对 pinned `TextChapterLayout.kt` 的 HTML 排版路径及 `justifyHtmlLine()`（固定 SHA 330e606c）；复用上游“段落末行不扩展、保留图片 slot、空格优先否则分配字间距”的行为边界，将规则限定为 CSS 明确声明 justify 的段落，不扩大到全书全局对齐设置。
- 回归源码：扩展 ReaderCssDocumentTest、LegadoPageHtmlSpannedParserTest、LegadoPageHtmlLayoutProducerTest，覆盖 CSS profile 取值门禁、块级 marker、inline fail-closed、非末行扩展至版心和段落末行保持自然宽度。
- 边界：仅迁移 CSS text-align:justify 的 LTR 块级 HTML 段落；RTL、inline justify、复杂 HTML/CSS 仍走旧 WebView fallback。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码与回归源码已更新并完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：574。
