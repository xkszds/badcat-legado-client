## 1255 — Implement the non-navigation Android toast host methods

固定上游 `JsExtensions.toast/longToast` 使用主线程 Toast 展示消息。本地 host capabilities 此前默认 fail-closed；现由 production `SharedPreferencesRhinoSourceHostCapabilities` 将短/长 Toast 投递到 main looper，并用 Android Log 作为 source log sink。该 host 已注入 reading engine、catalog、login UI roots。UI 导航、WebView、browser、captcha、video 和 reader config 仍 fail-closed；日志仍未接入上游 AppLog 的 100 条内存列表/EventBus/debug preference。源码未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics