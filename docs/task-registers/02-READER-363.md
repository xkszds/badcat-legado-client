# 第二类专属编号 363（全局登记 1922）｜直接验证 unsupportedReason 的发布资格行为


- 日期：2026-12-23；基于 main `2fa989b8c58da631e2608edc227b58126390a039`；承接 1921。
- 缺口：1921 的回归只用源码字符串断言门禁表达式，未构造有效完成章节和完整页偏移表，因此没有实际执行 `Result.isPublishable` 的 true/false 行为。
- 修复：测试现在构造完整 fence、已完成章节、已完成页面和匹配的页偏移表；先确认无诊断时可发布，再给同一有效布局注入 `unsupportedReason` 并断言不可发布，同时保留 Activity WebView fallback 调用点断言。
- 上游边界：`LegadoPageReaderLayoutCoordinator.Result` 是 Badcat request-fenced 发布协调器，不是 pinned Legado 的上游模型；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。本修复只增强项目自身发布门禁回归，不改变上游排版语义。
- 验证：新增 JVM 行为回归源码，未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
