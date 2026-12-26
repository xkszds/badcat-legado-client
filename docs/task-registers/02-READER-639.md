# 第二类专属编号 639｜修正 text-decoration shorthand 的 none 组件与颜色范围校验

- 日期：2026-12-26；基线 main：`9b55478e00970291c8ccab484fd047ed5ed96498`；承接任务 638；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：任务638将 `none` 作为只能独立出现的 shorthand 值，因而拒绝 `text-decoration:none wavy #123456 2px`。CSS shorthand 的 line 组件可取 `none`，并与 style/color/thickness 组件组合；但 `none` 不可与 underline/overline/line-through 等其他 line 值并列。
- 根因二：HTML parser 的 RGB(A) 解析将 RGB 通道越界值静默 clamp 到 0..255、alpha 越界 clamp 到 0..1；alpha 畸形（例如 `0..5`）还可能因浮点解析失败而退化为不透明色。native CSS profile gate 仅做宽松正则检查，存在 gate/parser 语义偏差。
- 修复：CSS native gate 与 Spanned parser 均把 `none` 作为可与非 line 组件组合的 line 组件；重复 none、none+其他 line 值继续拒绝。RGB 通道严格限制 0..255，alpha 严格限制 0..1，alpha 数字语法收紧；非法颜色返回 unsupported 并走既有 WebView fallback，不再 clamp/静默替换。同步校正 native gate 的颜色 token 语义。
- 实际调用链：ReaderCssDocument.renderNativeRules → isNativeTextDecorationShorthandValue / isNativeDecorationColorToken → stylesheet/inline CSS cascade → parseCssSpanSpec / parseCssColor → decoration spans → LegadoPageHtmlLayoutProducer measured columns → LegadoPageReaderView Canvas。
- 回归源码：JVM ReaderCssDocumentTest 覆盖 none+style/color/thickness 放行、none+line/重复 none 拒绝、越界 RGB 与非法 alpha 拒绝；Android LegadoPageHtmlSpannedParserTest 覆盖 none shorthand marker 不生成线、style/thickness/color marker 正常传递、有效 alpha 0.5/1.0 与非法 RGB(A) fail-closed。 Android LegadoPageHtmlLayoutProducerTest 另锁定 none 组合经 measured column 保留样式/颜色/厚度但不产生装饰线。
- 上游对照：固定上游 `TextChapterLayout.kt@330e606c` 继续将 HTML 解析为 Spanned 并交给 StaticLayout；本次修复位于 Badcat CSS profile/parser 扩展，不改变 Legado 分页、StaticLayout、UTF-16 source map 或正文模型契约。
- 边界：不扩大 CSS 功能范围；保留现有受限 RGB(A) 逗号语法、颜色名称/hex/currentColor 支持；现代 slash-alpha、百分比 RGB 通道和颜色空间语法仍 fail-closed。旧阅读器主体与 WebView fallback 保留。
- 验证：生产源码、native gate/parser 规则和回归源码静态复核；Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API28/35、第一层 CI、第二层八大类与 APK 均 NOT RUN；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：640。
