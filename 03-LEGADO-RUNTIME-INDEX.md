## 1257 — Match Glide failed-URL caching boundaries

固定上游 OkHttpStreamFetcher 只把非成功 HTTP 响应和图片二次解密失败/空流加入 failed-URL 集合；普通网络 IOException 不缓存，后续请求仍可重试。当前 SourceCoverDataFetcher 曾把所有异常（包括临时网络/本地文件 I/O）永久加入集合，且 SourceReadingEngine 把 HTTP 状态失败与网络异常都折叠成 NETWORK。现增加 SourceCoverHttpStatusException 保留 HTTP 状态来源；Glide 只缓存 PARSE、明确 HTTP 状态失败和空封面，普通异常不缓存。新增 HTTP 404 分类及临时传输失败重试回归源码，未编译/运行。

## 1256 — Include source identity in the cover disk-cache key

Glide ModelLoader 的 disk-cache ObjectKey 改为 sourceId + URL 复合键，避免相同 URL 在不同书源 headers/Cookie 下复用错误图片。内存模型 identity 原已包含 sourceId；failed-URL 集合仍按 URL 保持 pinned 上游语义。新增同 URL 双书源 instrumentation 回归，未编译/运行。

**剩余图片差异：** loadOnlyWifi Option、manga 专用 client/解码路径仍未接入；封面路径中 SourceReadingEngine 已按 coverDecodeJs 是否为空决定是否解密，等价于 ImageUtils.skipDecode(source, isCover=true)，该点不重复实现。当前产品未提供漫画阅读流程，manga 分支暂不纳入小说阅读路径。

## 1255 — Implement the non-navigation Android toast host methods

固定上游 `JsExtensions.toast/longToast` 使用主线程 Toast 展示消息。本地 host capabilities 此前默认 fail-closed；现由 production `SharedPreferencesRhinoSourceHostCapabilities` 将短/长 Toast 投递到 main looper，并用 Android Log 作为 source log sink。该 host 已注入 reading engine、catalog、login UI roots。UI 导航、WebView、browser、captcha、video 和 reader config 仍 fail-closed；日志仍未接入上游 AppLog 的 100 条内存列表/EventBus/debug preference。源码未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics