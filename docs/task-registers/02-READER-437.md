# 第二类专属编号 437｜CSS profile 到原生 HTML 列模型端到端回归

- 日期：2026-12-24；基于 main `06bf465c89897059eabd4bc90962d29f4ee8f1b0`；承接任务 435/434。
- 缺口：任务 434/435 分别覆盖 native CSS 投影、CSS span 与 TextPaint，但缺少一个测试把真实 profile selector、ReaderCssDocument 输出、additionalCss 解析、StaticLayout 测量及最终 LegadoPageHtmlColumn 连接起来，不能仅凭分层测试证明 profile 到 Canvas column 的整条链闭合。
- 修复：新增 instrumentation 集成用例：从 `.reader-paragraph` profile 规则经 `ReaderCssDocument.renderNativeRules` 生成 CSS，交给 `LegadoPageHtmlSpannedParser.parseWithSourceMap(additionalCss)`，再传入 `LegadoPageHtmlLayoutProducer.produce(parsedOverride)`；断言最终 HTML column 捕获 wordSpacingPx 与 fontFeatureSettings，且 sourceLayoutMap 正反映射保持原始 UTF-16 位置。
- 边界：只增加真实调用链的回归覆盖，不改变生产逻辑；测试尚未运行，不能宣称运行时通过。
- 状态：端到端 instrumentation 源码已补并完成静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 438。

