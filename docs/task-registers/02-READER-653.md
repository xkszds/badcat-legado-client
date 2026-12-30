# 第二类专属编号 653｜修正 CSS wavy 原生支持后的矛盾回归断言

- 日期：2026-12-26；基线 main：`e8c59f0361407dab733423bd8193bae01548e577`；承接任务 652；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 发现：当前生产代码 `ReaderCssDocument.renderNativeRules` 与 `LegadoPageHtmlSpannedParser` 已接受 `text-decoration-style:wavy`，Canvas painter 与 measured-column 也有 wavy 路径；任务 637/638/640 已完成迁移。但 `ReaderCssDocumentTest.nativeCssProjectionAcceptsOnlyCanvasDecorationStyles` 仍断言 wavy 必须返回 null，与同文件后续测试及生产能力直接矛盾，会使 JVM 测试失败。
- 修复：将旧断言改为要求 wavy 原生投影成功，并保留 `blink` 未支持时 fail-closed 的断言；不改生产解析器、Canvas 绘制或 WebView fallback。
- 回归范围：对照 ReaderCssDocument native gate、Spanned parser、measured HTML column、Canvas painter 与任务 637/638/640 的实际生产调用链；检查同文件重复 wavy 测试后，确认矛盾只来自该历史断言。
- 验证：源码静态核对；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：654。
