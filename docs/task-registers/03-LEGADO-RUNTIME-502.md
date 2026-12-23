# 第三类专属编号 502｜PoC-3 六项确定性门禁的第一层精确 SHA 执行复核

- 日期：2026-12-23；承接记录 501；验证提交 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 Run #585（Run ID `51226671160`，workflow `448736911`，event `push`）全部 job/step success；integration-contract 1,252/1,252，App JVM 1,313/1,313，failures/errors/skipped 均为 0；报告 artifact `17616694774`。
- 对照 §21.6.1 的现行测试映射逐项检查 XML：Gate 1 的 RhinoNestedEvaluationContextTest 及真实 source-lock runtime assertion 通过；Gate 2 的 adapter 31 项、AnalyzeUrl shared-transport 11 项和 runtime nested URL-js/bodyJs stage assertions 通过；Gate 3 typed failure/cancellation/transport cancellation assertions 通过；Gate 4 的 adapter parity 与新增两个完整生产 factory roots 的 recording-transport parity 均通过；Gate 5 frozen helper ABI inventory 通过；Gate 6 三项 timeout/cancellation precedence assertions 通过。
- 新增的 `BadcatFactoryCompositionRequestParityTest.bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports` XML 确认 1/1、0 failure/error/skipped，执行约 6.47 秒。它从 source-rule JS 真实进入 pinned `JsExtensions.ajax → AnalyzeUrl.getStrResponse()` 路径，并观察两个 factory 的 transport 实际收到的请求。
- 结论：六项确定性门禁的第一层执行证据已全部通过；Gate 4 的双组合根 transport-dispatch 缺口关闭。该结果**不自动批准 PoC-3**：§16 服务契约审计剩余项尚需逐项复核；生产 `sourceAjaxHostCall` 仍 unset，nested AJAX URL-option JS/bodyJs/WebView 继续 fail-closed。
- 第二层八大类、真实 Android instrumentation Room/WebBook/BookHelp persistence E2E 未启动；未构建 APK、未访问服务器、未改 workflow 或原始 APK/数据。
- 状态：SIX DETERMINISTIC GATE TEST GROUPS FIRST-LAYER VERIFIED; GATE 4 ROOT-TO-TRANSPORT PARITY VERIFIED; PoC-3 APPROVAL PENDING REMAINING CONTRACT-MAP REVIEW; PRODUCTION NESTED AJAX FAIL-CLOSED.
