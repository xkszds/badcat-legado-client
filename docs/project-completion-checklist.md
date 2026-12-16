## 1254 — Restore deprecated hex downloadFile URL-option type semantics

移除 downloadFile(content,url) 对未实现 host capability 的依赖；从当前 source/baseUrl 通过固定版 LegadoUrlResolver 读取 URL-option type，按 MD5-16 文件名和 type 扩展名将 Hutool 兼容 hex 解码结果写入 SourceScriptLocalFileStore；type 缺失返回空字符串。新增 URL-option type/hex payload/missing type 回归源码，未编译/运行。动态 URL-option JS 改写 type 的语义仍需核对。

## 1253 — Restore Glide lifecycle/cache/animation for source covers