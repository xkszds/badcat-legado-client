# 第二类专属编号 663｜为原生 Canvas CSS font-style 增加 oblique 斜体角度

- 日期：2026-12-26；基线 main：`c0e364d3a02d87556eb7fa9399e86a79aca46534`；承接任务 662。
- 缺口：native CSS gate/parser 只接受 normal/italic，普通 stylesheet/inline 的 `font-style:oblique` 及角度均 fail-closed；但 LegadoPageHtmlColumn 已捕获 `textSkewX`，ReaderView 已将其写入 Canvas TextPaint，实际绘制链已有能力。
- 修复：普通 CSS 声明支持 `oblique` 默认 14deg，以及单一有界 `deg` 角度 [-30deg,30deg]；通过 `-tan(angle)` 写入 TextPaint.textSkewX，不伪装成 Typeface italic。normal/italic 显式清零继承 skew；子元素未声明 font-style 时保留父级 skew。非法单位、超范围和多角度语法 fail-closed。
- 保留边界：`@font-face` 的 oblique face descriptor 仍不支持，因为现有 custom Typeface matcher 只能选择 normal/italic face；该场景继续 WebView fallback。
- 调用链：CSS profile/inline style → ReaderCssDocument font-style gate → parseCssSpanSpec → CssTypefaceSpan.updateMeasureState/updateDrawState → measured metricPaint.textSkewX → LegadoPageHtmlColumn.textSkewX → ReaderView paint.textSkewX → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 normal/italic/default oblique/±30deg 和非法角度；LegadoPageHtmlCssNativeTest 覆盖默认14deg、负角度、italic 清零、oblique 父级内嵌套 normal 子级清零及超范围拒绝；layout producer test 检查 textSkewX 进入真实 measured column；ReaderView contract 锁定 Canvas 应用。
- 文档：更新 reader-css-customization.md，区分普通 CSS oblique 与 @font-face oblique descriptor 的能力边界。
- 验证：仅源码静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：664。
