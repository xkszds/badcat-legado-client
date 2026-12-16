## 1255 — Implement Android toast host methods

生产 host capabilities 现将 toast/longToast 通过 main Handler 投递到 Android Toast，并将 source log 写入 Android Log；reading/catalog/login 三个 runtime roots 已注入。openUrl/WebView/browser/captcha/video/reader APIs 仍未实现；log 尚未复刻 AppLog 列表/EventBus。未编译/运行。

## 1254 — Restore deprecated hex downloadFile URL-option type semantics