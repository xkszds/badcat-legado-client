### 第三类专属编号 478｜闭合 Run 566 的批量取消、BaseSource Map 空值与测试契约问题

- 日期：2026-12-22；承接记录 477；起始 main HEAD：a4b3dfa90bf613874737eec87de1b1e108cf6600；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 566（50962210773，workflow 448736911，event=push，SHA a4b3dfa90bf613874737eec87de1b1e108cf6600）通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验；App JVM 有两项失败，随后 `javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest` 一直 STARTED，作业到 45 分钟上限后 cancelled。没有手动取消。
- 批量取消根因：`RhinoSafeSourceJavaExtensions.executeBatchRequests()` 只轮询 `RhinoContext.coroutineContext`，但固定上游 `RhinoScriptEngine.evalSuspend()` 并不设置该字段，故轮询线程看不到实际求值 Job。修复为从 `RhinoSourceScriptRuntime` 显式注入本次 evaluation Job，并在每次 completion poll 时检查；取消后沿用原有 Future cancel / executor shutdown 路径。未改固定上游 Rhino、未延长 45 分钟时限。
- BaseSource Map 根因：导航 wrapper 的 `getLoginHeaderMap()` 用 `mapNotNull` 丢弃 JSON null 项，`getHeaderMap()` 也过滤 null；固定上游 Gson Map + `putAll` 保留这些键。修复为保留 Map 中的 null 值，并在回归中检查 login/header 两条路径。
- 两项失败中的测试契约修正：Login UI/action 测试改用固定方法真实的 3/5 参数签名；纯 JS 源的 jsLib 刷新测试移除无关的 `source.refreshExplore()`（它调用 Android Handler/Looper，不属于该测试目标；当前 invocation refresh callback 已由独立回归覆盖）。
- 回归：扩展批量 AJAX 超时取消测试继续验证两个 in-flight 请求均启动且均被取消；Map 测试增加 null key 保留断言。源码和测试已静态复核；新的第一层由本次真实 app 源码/测试改动触发，具体 Actions run 以精确 SHA 查询为准。
- 边界：不改 workflow、45 分钟时限、PoC-3 fail-closed 门禁或第二层；不访问服务器、不构建 APK、不触碰原始 APK/原始数据。第一层仍 NOT VERIFIED，第二层 NOT STARTED。

