## 1258 — Isolate source-aware cover disk-cache identity

Glide ModelLoader disk-cache ObjectKey 使用 sourceId + URL 复合键，防止同 URL 不同来源 headers/Cookie 产生缓存串用；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双来源 instrumentation 回归，未编译/运行。

## 1257 — Match Glide failed-URL caching boundaries

只缓存明确 HTTP 状态失败、解析/解密失败和空封面；普通网络异常及本地 I/O 异常不污染 failed-URL 集合。SourceReadingEngine 用 SourceCoverHttpStatusException 保留 HTTP 状态失败类型。新增 404 分类与临时网络重试回归源码，未编译/运行。

## 1256 — Apply source-rate admission to ajaxAll/ajaxTestAll

runtime 新增 suspend source limiter callback，在同步 Rhino bridge 的 child IO coroutine 内、transport 前执行；reading engine factory 注入与 SourceHttpGateway 共享的 requestRateLimiter。21 URL ajaxAll + 21 URL ajaxTestAll 回归断言 42 次 admission，未编译/运行。完整 AnalyzeUrl URL-option js/bodyJs/header/cookie 语义与 skipRateLimit host path 仍未闭合。

## 1255 — Implement Android toast host methods