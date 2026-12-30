# 第二类专属编号 535｜修复原生 CSS text-decoration:none 覆盖与不支持值回退

- 日期：2026-12-24；基线 main：`22ec7b17b6f5258658007b377576e8254a2a5856`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task534/418。
- 根因：native CSS projection 的属性白名单接受任意 `text-decoration` 值，但 Spanned parser 仅识别 underline/line-through；合法 `none` 会被静默忽略，而原生未实现的 `overline` 也可能通过 projection。另当 CSS 为同一 HTML 元素设置 underline/line-through 时，原 TagSoup 的 `<u>/<s>/<strike>` span 未被覆盖，可能叠加成错误样式。
- 修复：`ReaderCssDocument.renderNativeRules()` 只接受原生实际可绘制的唯一 token：`none`、`underline`、`line-through` 及后两者组合；`overline`、重复 token、`none` 混合组合 fail-closed，令 Activity 保留 WebView fallback。Spanned parser 将 `none` 作为显式装饰覆盖；CSS 装饰覆盖时只移除同一精确文本范围内 TagSoup 产生的装饰 span，再添加最终 underline/strike span，祖先范围更大的装饰 span 不被删除。
- 实际调用链：CSS profile → `ReaderCssDocument.renderNativeRules()` value gate → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` CSS wrapper → `parseCssSpanSpec()` → `applyCssSpanSpec()` exact-range decoration replacement → measured HTML columns → Canvas underline/strike rendering。
- 回归源码：JVM `ReaderCssDocumentTest` 覆盖 none 可进入 native、overline 和 none+underline 拒绝；Android instrumentation 覆盖 `<u>` + CSS none 移除同元素默认下划线、`<s>` + CSS underline 移除删除线并绘制下划线，同时保留 source UTF-16 map。
- 边界：只支持原生 renderer 已具备绘制能力的 text-decoration 子集；不支持的合法 CSS 值明确回退，不将其静默忽略。未宣称完整 CSS/HTML 等价；WebView fallback 保留。
- 状态：生产代码、JVM/Android instrumentation 回归源码与索引文档已更新；仅静态源码检查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 536。
