## 1253 — Restore Glide lifecycle/cache/animation for source covers

引入 pinned Glide 5.0.7/KSP 与 SourceCoverModel File loader；复用 ReadingEngine.fetchCoverImage 的来源感知 AnalyzeUrl/coverDecodeJs 流，将临时文件交给 Glide 标准解码/缓存，使用 Glide.with(ImageView) 管理生命周期、重用、取消及动图；设置 1GB disk cache。新增 fake ReadingEngine PNG instrumentation 回归，未编译/运行。尚缺 loadOnlyWifi、manga client/解码和 ImageUtils.skipDecode，HTTP failure URL cache 也未完全一致。

## 1252 — Use configured host threadCount for batch Java helpers