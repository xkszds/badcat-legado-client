### 第三类专属编号 480｜修正 Rhino 单请求超时回归的错误 fixture

- 日期：2026-12-22；承接记录 479；基线 main：58940a4b4d71752f6516b3a4c7e6ee4adda259eb；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层运行日志定位到 App JVM 的 localRhinoTimeoutCancelsItsInFlightHttpRequest。原测试只注入 sourceAjax 并永久 awaitCancellation()，脚本却调用无显式超时的 java.ajax('/slow')；该测试 seam 不会自行模拟 OkHttp 的 callTimeout，因此没有任何超时事件，测试必然一直等待。这不是生产 HTTP transport 的超时证据，而是回归测试没有真正配置 timeout。
- 修复：改为调用 java.ajax('/slow', 1_000)，强制进入 sourceAjaxWithTimeout；fixture 在 timeout-aware transport 回调中以 withTimeout(callTimeoutMillis) 模拟真实 transport call timeout，并在 finally 记录请求取消。另以普通 sourceAjax 回调主动报错，确保显式超时不能静默走无超时路径。
- Run 568 日志显示上一条 javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest 已经结束并推进到后续测试，说明记录 479 对批量测试的修正不再是当前卡点；但单请求 fixture 仍未闭合。日志同时暴露 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的独立失败：Raw AnalyzeUrl streaming host 未连接，不能混同为 timeout 问题。
- 变更范围：仅修改 App JVM 回归 fixture；未修改生产 timeout 语义、Rhino bridge、workflow、45 分钟上限或第二层。静态复核已完成；本次未运行 Gradle/JUnit/CI。因验证仍需单独授权，提交使用 [skip ci]，不触发验证。
- 状态：SINGLE-REQUEST TIMEOUT FIXTURE CORRECTED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.
