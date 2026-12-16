## 1253 — Route source-aware covers through the pinned Glide pipeline

固定上游使用 Glide 5.0.7、自定义 OkHttp InputStream fetcher、Glide lifecycle 和缓存；本地之前使用临时文件 + BitmapFactory 手工解码，缺少 Glide request lifecycle、memory/disk cache 和动图解码。现引入 pinned Glide 5.0.7/KSP，注册 SourceCoverModel → File ModelLoader；fetcher 在 Dispatchers.IO 调用既有 ReadingEngine.fetchCoverImage（仍走 sourceId/AnalyzeUrl/Cookie/coverDecodeJs），将响应流写入临时文件，交给 Glide 标准 File 解码/缓存。Glide.with(ImageView) 管理 view 重用与 lifecycle，取消 job 并清理临时文件；默认 1GB disk cache。新增 Android instrumentation 测试，从 fake ReadingEngine 流式返回 1×1 PNG 并验证注册 loader 能解码。源码/测试未编译运行。

**仍未完全对齐：** 当前只接入封面路径；未实现上游 loadOnlyWifi Option、manga 专用 client/解码路径、ImageUtils.skipDecode 判定及完全相同的失败 URL 缓存边界。当前 HTTP/网络失败不永久缓存，仅 PARSE/空封面缓存失败 URL。未宣称图片管线全量完成。

## 1252 — Use the configured host threadCount for batch Java helpers