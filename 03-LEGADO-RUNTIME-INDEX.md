## 1256 — Apply source-rate admission to normal ajaxAll/ajaxTestAll requests

固定上游 `ajaxAll/ajaxTestAll` 对每个 URL 构造 AnalyzeUrl，并在请求阶段进入同一个 source-keyed `ConcurrentRateLimiter`；本地 1248 虽恢复了并发/顺序/timeout，但其直接 `httpRequest` / `httpRequestWithTimeout` 路径未经过来源限流。现新增 runtime suspend rate-admission callback，在 `RhinoSyncHttpBridge` 的 child IO coroutine 内、transport 前调用；reading engine factory 注入与 SourceHttpGateway 相同的 `requestRateLimiter` 实例。21 URL 的 ajaxAll 与 21 URL 的 ajaxTestAll 回归现在断言共 42 次 source admission。未编译/运行。

**仍未闭合：** 普通 batch request 仍是直接 request helper，不是完整 AnalyzeUrl（URL-option js/bodyJs、动态 headers、完整 Cookie/header policy 等）；`skipRateLimit=true` overload 仍 fail-closed host capability。PoC-3 nested `java.ajax` 的生产 wiring/gates 不变。

## 1255 — Implement the non-navigation Android toast host methods