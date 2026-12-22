### 第三类专属编号 492｜清除 Rhino Java 扩展中的第二处 BaseSource.get(String) ABI 冲突

- 日期：2026-12-23；承接记录 491；审查基线 main：`5e883db45a77578714354bb541ba3cf497647e52`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51139072224（workflow 448736911，event=push，SHA `5e883db45a77578714354bb541ba3cf497647e52`）已完成，结论 failure。integration-contract、固定 Rhino artifact 和扩展源码完整性检查均通过；App JVM 在 `:app:compileDebugKotlin` 失败，尚未进入 JUnit。
- 编译器精确报告：`RhinoSafeSourceJavaExtensions.kt:917` 的 `get(url: String): Connection.Response` 与 `RhinoSafeSourceJavaExtensions.kt:949` 的 `get(key: String): String` 为 conflicting overloads。
- 上游契约复核：固定 `JsExtensions.kt` 仅有 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)` 两个网络 GET 入口；`BaseSource.get(key: String): String` 是单参数源作用域缓存 API。当前类同时实现两类 API，单参数网络 GET 是第二处非上游扩展。
- 修复：删除单参数网络 GET 便捷重载；保留 BaseSource 单参数缓存读取，以及 JsExtensions 双参数/三参数网络 GET。网络调用仍通过既有共享 source transport，不更改请求行为或超时策略。
- 回归：在 `RhinoBaseSourceGetCompatibilityTest` 增加反射 ABI 检查，锁定 `get(String)` 返回 String、`get(String, Any)` 返回 Jsoup `Connection.Response`；已有两参数 GET transport 测试继续覆盖真实网络 helper 路径。
- 分类：第三类第 3 项 Rhino 扩展 API / BaseSource ABI。与记录 491 是同一上游契约在两个不同本地宿主类中的重复偏差；不得将其误记为第二类阅读器问题。
- 状态：ROOT CAUSE CONFIRMED; SECOND CONFLICTING OVERLOAD REMOVED; REGRESSION ADDED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING。
