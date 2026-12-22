### 第三类专属编号 485｜让纯 JS 源刷新回归通过导航绑定 BaseSource

- 日期：2026-12-22；承接记录 484；基线 main：c96a7802e1aa2e0ad47e6cd7d8a1a2561b0fea83；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 568 中 `refreshJSLibInvalidatesOnlyScriptScopesAndPreservesSourceData` 触发 Android `Looper.getMainLooper()` 未 mock 的 JVM 错误。追踪发现该 fixture 是纯 JS 源（有 mainJs）；按固定上游 `JsSourceEngine.buildScope`，`source/sourceApi` 绑定真实 BookSource，而导航绑定 BaseSource 位于 `java.getSource()`。直接 `source.refreshJSLib()` 调用了原始 BaseSource 的 Android CacheManager 路径，绕过了 runtime lifecycle callback。
- 修复：该生命周期回归通过 `java.getSource().refreshJSLib()` 调用本 runtime 注入的 `SourceNavigationBoundBaseSource`，由 `refreshJSLibAction` 失效当前源的 JS scopes，同时保留 source/sourceApi 对真实 BookSource 的绑定和源数据状态断言。没有修改上游 BookSource 身份或生产 CacheManager。
- 本次只修改测试调用路径和第三类任务记录/索引/CI 摘要；不改生产代码、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：PURE-JS REFRESH TEST USES THE RUNTIME NAVIGATION HOST; SOURCE REVIEWED; NOT EXECUTED.
