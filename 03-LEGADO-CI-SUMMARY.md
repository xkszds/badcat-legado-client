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

## Current status — record 478

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Run 566 (50962210773, SHA a4b3dfa90bf613874737eec87de1b1e108cf6600, workflow 448736911, event push) passed integration-contract and pinned Rhino artifact/12 extension-source checks, then reported two App JVM fixture failures; javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest remained STARTED until the 45-minute job limit and the run was cancelled.
- Record 478 injects the active evaluation Job into the Rhino Java batch bridge so timeout/cancellation polling can cancel in-flight futures; preserves null-valued header/login Map entries per pinned BaseSource; corrects the Login UI/action test arities and removes an unrelated Android Looper call from the jsLib-only test.
- A real app main/test source change matches the first-layer push path filter. Confirm the new run by exact pushed SHA + event=push + workflow ID 448736911. First layer remains NOT VERIFIED until that run completes; the 45-minute limit and workflow are unchanged.
- PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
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
