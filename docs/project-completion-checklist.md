## 1256 — Apply source-rate admission to ajaxAll/ajaxTestAll

runtime 新增 suspend source limiter callback，在同步 Rhino bridge 的 child IO coroutine 内、transport 前执行；reading engine factory 注入与 SourceHttpGateway 共享的 requestRateLimiter。21 URL ajaxAll + 21 URL ajaxTestAll 回归断言 42 次 admission，未编译/运行。完整 AnalyzeUrl URL-option js/bodyJs/header/cookie 语义与 skipRateLimit host path 仍未闭合。

## 1255 — Implement Android toast host methods