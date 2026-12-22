### 第三类专属编号 486｜增加真实 OkHttp callTimeout 端到端回归

- 日期：2026-12-22；承接记录 485；基线 main：294adeffe138cdab1d9ff5a8cbc46b7e86933d64；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 生产超时链路静态闭合：`java.ajax(url, callTimeout)` → `RhinoSafeSourceJavaExtensions.ajax(..., callTimeout)` → production `sourceAjaxWithTimeout` → `LegadoJavaAjaxRequestAdapter.prepare()` → `SourceRequestFactory.create(callTimeoutMillis)` → `SourceHttpRequest.callTimeoutMillis` → `OkHttpSourceRequestClient.clientFor().callTimeout(...)`。现有 adapter、gateway、OkHttpClient builder 测试分别锁定中间契约。
- 现有 runtime `RULE_TIMEOUT` 回归模拟的是协程级 host timeout；真实 OkHttp `callTimeout` 属 HTTP transport timeout，按当前 transport contract 返回 `EngineErrorCode.NETWORK` 并携带 `InterruptedIOException`，不能错误要求它映射成 JS 规则执行超时。
- 新增 integration-contract 本地 ServerSocket 回归：服务端接收请求后不响应，客户端设置 10s read timeout + 200ms explicit callTimeout；断言请求确实到达本地服务、最终返回 NETWORK、cause chain 含 timeout `InterruptedIOException`，且总耗时小于 2s。无外网依赖，不改生产代码或默认 60s 上限。
- 本次只新增确定性 transport regression 和第三类文档；未运行 Gradle/JUnit/CI。第一层仍 NOT VERIFIED；不访问服务器、不构建 APK、不触碰原始 APK/数据、不启动第二层。
- 状态：REAL OKHTTP CALL-TIMEOUT REGRESSION ADDED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.
