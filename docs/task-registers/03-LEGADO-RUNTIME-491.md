### 第三类专属编号 491｜修复 BaseSource.get(String) 与非上游 Jsoup 单参重载冲突

- 日期：2026-12-23；承接记录 490；审查基线 main：`b2cfc66972d1cbdb636057f2a091028a3a02c71d`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51131986713（workflow 448736911，event=push，SHA `b2cfc66972d1cbdb636057f2a091028a3a02c71d`）的 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验全部通过；App JVM 阶段尚未运行测试，在 `:app:compileDebugKotlin` 失败。编译器精确指出 `SourceNavigationBridge.kt:410` 的 `get(key: String)` 隐藏 BaseSource 成员且缺少 override。
- 上游对照：固定 `BaseSource` 定义 `get(key: String): String`，用于源作用域缓存值；固定 `JsExtensions` 的网络 GET 只提供 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)`，不存在单参数网络 GET。
- 根因：`SourceNavigationBoundBaseSource` 通过接口委托承接 BaseSource 与 JsExtensions，却额外声明非上游 `get(urlStr: String): Connection.Response`。它与 BaseSource 的单 String 参数缓存 API 在 Kotlin/JVM 签名上冲突，且返回类型不同，不能通过简单增加 override 修复。
- 修复：删除非上游单参数 Jsoup GET 便捷重载；保留 pinned 的两参数/三参数网络 GET 与真实 BaseSource 单参数缓存 GET 委托，不改变 HTTP 请求路径。
- 回归：新增反射契约测试，断言单 String 参数 `get` 返回 String，而 `get(String, Any)` 返回 `Connection.Response`；现有真实 Jsoup 404 与 redirect 测试继续覆盖网络 GET。
- 边界：仅第三类 BaseSource/Jsoup helper ABI 与 App JVM 回归；不改变固定上游、请求语义、workflow、45 分钟限制或第二层范围。Run 511319 的失败是编译失败，不是单元测试失败；本次修复后需由唯一第一层工作流重新验证。
- 状态：ROOT CAUSE CONFIRMED; SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING.
