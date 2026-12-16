## 1257 — Match Glide failed-URL caching boundaries

只缓存明确 HTTP 状态失败、解析/解密失败和空封面；普通网络异常及本地 I/O 异常不污染 failed-URL 集合。SourceReadingEngine 用 SourceCoverHttpStatusException 保留 HTTP 状态失败类型。新增 404 分类与临时网络重试回归源码，未编译/运行。

## 1256 — Isolate source-aware cover disk-cache identity

Glide ModelLoader disk-cache ObjectKey 使用 sourceId + URL 复合键，防止同 URL 不同来源 headers/Cookie 产生缓存串用；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双来源 instrumentation 回归，未编译/运行。

## 1255 — Implement Android toast host methods

生产 host capabilities 现将 toast/longToast 通过 main Handler 投递到 Android Toast，并将 source log 写入 Android Log；reading/catalog/login 三个 runtime roots 已注入。openUrl/WebView/browser/captcha/video/reader APIs 仍未实现；log 尚未复刻 AppLog 列表/EventBus。未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics