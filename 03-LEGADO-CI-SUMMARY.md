### 第三类专属编号 479｜补齐 BaseSource 便捷重载、登录信息 null 语义与真实本地超时回归

- 日期：2026-12-22；承接记录 478；起始 main HEAD：05cdf6aeeb80fe5e418b10afdc50ce863b97fd34；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 567（51072425665，workflow 448736911，event=push，SHA 05cdf6aeeb80fe5e418b10afdc50ce863b97fd34）前置步骤通过，App JVM 仍在执行；未手动取消。记录 478 的批量桥接 Job 检查保留，用于响应外层 evaluation Job 取消。
- 重新追踪 Run 565/567 的 `javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest`：测试的 `sourceGet` 永远 `awaitCancellation()`，却没有任何 `withTimeout` 或外层 timeout；运行时只有在请求实际抛出 `TimeoutCancellationException` 时才映射 `RULE_TIMEOUT`，所以测试本身不会产生预期的本地超时。回归改为在请求回调中用 `withTimeout(1_000)` 模拟真实 transport timeout，并新增父 evaluation Job 取消用例，分别覆盖请求超时和外层取消时的 in-flight 清理。
- Run 566 的登录 UI/action 失败也不是测试参数写错：`SourceLoginSession` 暴露一参数 `evalLoginUiV2` 与三参数 `evalLoginActionV2` 便捷重载，但 `SourceNavigationBoundBaseSource` 只覆盖完整 3/5 参数方法。补齐 wrapper 的公开便捷重载，回归恢复真实书源 JS 调用形式。
- 继续闭合 BaseSource Map 语义：`getLoginInfoMap()` 原先把已存 JSON null 转成空字符串；固定上游 Gson map 保留 null。改为保留底层 Map 值，并在同一 Rhino 回归中断言 login header、合并 header、login info 三条路径的 null key/value。
- 本次仅修改 app runtime/测试与第三类文档；不改 workflow、依赖、45 分钟时限、PoC-3 fail-closed 门禁或第二层。Run 567 不取消；本次 push 的第一层验证按 `cancel-in-progress: false` 排队/顺序执行，精确 run 以 SHA 查询为准。第一层仍 NOT VERIFIED，第二层 NOT STARTED；不访问服务器、不构建 APK、不触碰原始 APK/数据。

### 第三类专属编号 478｜闭合 Run 566 的批量取消、BaseSource Map 空值与测试契约问题

- 日期：2026-12-22；承接记录 477；起始 main HEAD：a4b3dfa90bf613874737eec87de1b1e108cf6600；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 566（50962210773，workflow 448736911，event=push，SHA a4b3dfa90bf613874737eec87de1b1e108cf6600）通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验；App JVM 有两项失败，随后 `javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest` 一直 STARTED，作业到 45 分钟上限后 cancelled。没有手动取消。
- 批量取消根因：`RhinoSafeSourceJavaExtensions.executeBatchRequests()` 只轮询 `RhinoContext.coroutineContext`，但固定上游 `RhinoScriptEngine.evalSuspend()` 并不设置该字段，故轮询线程看不到实际求值 Job。修复为从 `RhinoSourceScriptRuntime` 显式注入本次 evaluation Job，并在每次 completion poll 时检查；取消后沿用原有 Future cancel / executor shutdown 路径。未改固定上游 Rhino、未延长 45 分钟时限。
- BaseSource Map 根因：导航 wrapper 的 `getLoginHeaderMap()` 用 `mapNotNull` 丢弃 JSON null 项，`getHeaderMap()` 也过滤 null；固定上游 Gson Map + `putAll` 保留这些键。修复为保留 Map 中的 null 值，并在回归中检查 login/header 两条路径。
- 两项失败中的测试契约修正：Login UI/action 测试改用固定方法真实的 3/5 参数签名；纯 JS 源的 jsLib 刷新测试移除无关的 `source.refreshExplore()`（它调用 Android Handler/Looper，不属于该测试目标；当前 invocation refresh callback 已由独立回归覆盖）。
- 回归：扩展批量 AJAX 超时取消测试继续验证两个 in-flight 请求均启动且均被取消；Map 测试增加 null key 保留断言。源码和测试已静态复核；新的第一层由本次真实 app 源码/测试改动触发，具体 Actions run 以精确 SHA 查询为准。
- 边界：不改 workflow、45 分钟时限、PoC-3 fail-closed 门禁或第二层；不访问服务器、不构建 APK、不触碰原始 APK/原始数据。第一层仍 NOT VERIFIED，第二层 NOT STARTED。

# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category six-item aggregate status and the separation between first-layer and second-layer validation. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and the append-only docs/task-registers/03-LEGADO-RUNTIME*.md records. Historical run-by-run diagnoses remain in the task register, not in this summary.

## Current status — record 479

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Run 567 (51072425665, SHA 05cdf6aeeb80fe5e418b10afdc50ce863b97fd34, workflow 448736911, event push) passed all pre-App-JVM checks; the complete App JVM suite remains in progress. It is not cancelled.
- Record 479 restores the pinned one-/three-argument Login UI/action convenience APIs on the navigation wrapper, preserves JSON null values in stored login-info maps, and makes the local batch-timeout fixture actually throw a TimeoutCancellationException. A separate parent-job cancellation regression covers the evaluationJob poll.
- Run 567 remains untouched. The new source/test push will be ordered by the existing concurrency policy (cancel-in-progress=false); verify the next first-layer run by exact SHA + event=push + workflow ID 448736911.
- First layer remains NOT VERIFIED until the final SHA completes. The 45-minute limit and workflow are unchanged; PoC-3 remains NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Second layer remains NOT STARTED.

## First layer — one aggregate run

- Scope: :integration-contract:test, pinned Rhino artifact and 12 extension-source integrity checks, and :app:testDebugUnitTest (restricted Rhino host plus third-category app JVM regressions).
- Workflow: .github/workflows/legado-stage1-tests.yml (workflow ID 448736911).
- Startup: use workflow_dispatch when explicitly authorized and available; otherwise a real necessary code/test change matching the workflow's on.push.paths may trigger one atomic push to main. Confirm the exact pushed SHA with event push and workflow ID 448736911.
- Do not use empty commits, dummy tests, unrelated edits or workflow changes to manufacture a run. Documentation-only commits do not match the first-layer path filter.
- Do not start/cancel CI or validation without the user's explicit validation authorization.

## Second layer — separate extra acceptance

- Room KSP/schema export, API 35 Room instrumentation, API 28/35 WebView/RuleAnalyzer emulator coverage and the remaining eight-category full acceptance are separate second-layer work.
- The manual-only .github/workflows/legado-stage2-room-tests.yml is not part of the first-layer run and remains unstarted.

## Safety and authorization

- No server access; original APK and original local data remain untouched and read-only.
- No APK build, workflow modification, CI start/cancel or second-layer run is authorized by the source-edit scope.
