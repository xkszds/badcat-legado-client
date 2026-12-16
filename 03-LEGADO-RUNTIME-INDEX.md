## 1258 — Include source identity in the cover disk-cache key

Glide ModelLoader 的 disk-cache ObjectKey 改为 sourceId + URL 复合键，避免相同 URL 在不同书源 headers/Cookie 下复用错误图片。内存模型 identity 原已包含 sourceId；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双书源 instrumentation 回归，未编译/运行。

## 1257 — Match Glide failed-URL caching boundaries

固定上游 OkHttpStreamFetcher 只把非成功 HTTP 响应和图片二次解密失败/空流加入 failed-URL 集合；普通网络 IOException 不缓存，后续请求仍可重试。SourceCoverDataFetcher 曾把所有异常（包括临时网络/本地文件 I/O）永久加入集合，且 SourceReadingEngine 把 HTTP 状态失败与网络异常都折叠成 NETWORK。现增加 SourceCoverHttpStatusException 保留 HTTP 状态来源；Glide 只缓存 PARSE、明确 HTTP 状态失败和空封面，普通异常不缓存。新增 HTTP 404 分类及临时传输失败重试回归源码，未编译/运行。

**图片边界：** loadOnlyWifi Option 尚未接入；当前小说阅读产品没有 manga 阅读流程，不移植 manga 专用 client/解码路径；封面路径已按 coverDecodeJs 是否为空实现 ImageUtils.skipDecode 的等价分支。

## 1256 — Apply source-rate admission to normal ajaxAll/ajaxTestAll requests

固定上游 `ajaxAll/ajaxTestAll` 对每个 URL 构造 AnalyzeUrl，并在请求阶段进入同一个 source-keyed `ConcurrentRateLimiter`；本地 1248 虽恢复了并发/顺序/timeout，但其直接 `httpRequest` / `httpRequestWithTimeout` 路径未经过来源限流。现新增 runtime suspend rate-admission callback，在 `RhinoSyncHttpBridge` 的 child IO coroutine 内、transport 前调用；reading engine factory 注入与 SourceHttpGateway 相同的 `requestRateLimiter` 实例。21 URL 的 ajaxAll 与 21 URL 的 ajaxTestAll 回归现在断言共 42 次 source admission。未编译/运行。

**仍未闭合：** 普通 batch request 仍是直接 request helper，不是完整 AnalyzeUrl（URL-option js/bodyJs、动态 headers、完整 Cookie/header policy 等）；`skipRateLimit=true` overload 仍 fail-closed host capability。PoC-3 nested `java.ajax` 的生产 wiring/gates 不变。

## 1255 — Implement the non-navigation Android toast host methods