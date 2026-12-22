### 第三类专属编号 479｜补齐 BaseSource 便捷重载、登录信息 null 语义与真实本地超时回归

- 日期：2026-12-22；承接记录 478；起始 main HEAD：05cdf6aeeb80fe5e418b10afdc50ce863b97fd34；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 567（51072425665，workflow 448736911，event=push，SHA 05cdf6aeeb80fe5e418b10afdc50ce863b97fd34）前置步骤通过，App JVM 仍在执行；未手动取消。记录 478 的批量桥接 Job 检查保留，用于响应外层 evaluation Job 取消。
- 重新追踪 Run 565/567 的 `javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest`：测试的 `sourceGet` 永远 `awaitCancellation()`，却没有任何 `withTimeout` 或外层 timeout；运行时只有在请求实际抛出 `TimeoutCancellationException` 时才映射 `RULE_TIMEOUT`，所以测试本身不会产生预期的本地超时。回归改为在请求回调中用 `withTimeout(1_000)` 模拟真实 transport timeout，并新增父 evaluation Job 取消用例，分别覆盖请求超时和外层取消时的 in-flight 清理。
- Run 566 的登录 UI/action 失败也不是测试参数写错：`SourceLoginSession` 暴露一参数 `evalLoginUiV2` 与三参数 `evalLoginActionV2` 便捷重载，但 `SourceNavigationBoundBaseSource` 只覆盖完整 3/5 参数方法。补齐 wrapper 的公开便捷重载，回归恢复真实书源 JS 调用形式。
- 继续闭合 BaseSource Map 语义：`getLoginInfoMap()` 原先把已存 JSON null 转成空字符串；固定上游 Gson map 保留 null。改为保留底层 Map 值，并在同一 Rhino 回归中断言 login header、合并 header、login info 三条路径的 null key/value。
- 本次仅修改 app runtime/测试与第三类文档；不改 workflow、依赖、45 分钟时限、PoC-3 fail-closed 门禁或第二层。Run 567 不取消；本次 push 的第一层验证按 `cancel-in-progress: false` 排队/顺序执行，精确 run 以 SHA 查询为准。第一层仍 NOT VERIFIED，第二层 NOT STARTED；不访问服务器、不构建 APK、不触碰原始 APK/数据。

