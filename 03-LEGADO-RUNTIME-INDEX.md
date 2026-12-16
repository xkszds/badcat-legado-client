## 1254 — Restore deprecated hex downloadFile URL-option type semantics

固定上游 `JsExtensions.downloadFile(content, url)` 从 `AnalyzeUrl(url, source).type` 读取 URL-option 类型；类型为空返回空字符串，否则以 URL 的 MD5-16 文件名和该 type 扩展名写入 app cache，hex payload 使用 Hutool HexUtil 解码。此前本地直接委托一个未接线 host capability，所有调用 fail-closed。现由 Rhino runtime 使用当前 source/baseUrl 调用固定版 `LegadoUrlResolver` 解析 URL-option type；type 存在时用同一 Hutool 兼容 hex decoder 写入 SourceScriptLocalFileStore，并返回相同格式的 cache-relative path；无 type 返回空字符串，不发网络请求。新增 URL-option type / hex bytes / missing-type 回归源码，未编译/运行。

**边界：** 仅恢复已解析 URL-option type 的同步 helper；URL-option 动态 JS 修改 type 的完整 AnalyzeUrl 构造/执行语义仍需另行核对。

## 1253 — Route source-aware covers through the pinned Glide pipeline