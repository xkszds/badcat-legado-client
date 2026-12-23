# 第二类专属编号 364（全局登记 1923）｜阅读器图片 LRU 回收 Glide 独立 Bitmap 副本

- 日期：2026-12-23；基于 main `f050769b75b674ce3a14dc56c92bbb22bb914ef3`；固定上游 Legado：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 归属：第二类原生阅读器图片缓存生命周期；与 1914–1917 的 PDF 有界渲染、Bitmap 内存预算、所有权回收属于同一阅读器 LRU，但本记录只处理此前遗漏的 Glide 成功解码分支。
- 根因：`LegadoPageReaderView.requestImage()` 的 `onResourceReady` 会将 Glide 的 Bitmap 复制为独立 ARGB_8888 Bitmap，随后立即清除 Glide target 并将副本放入 view LRU；但没有把副本加入 `ownedReaderBitmaps`。LRU 的 `entryRemoved` 只回收登记在该集合中的 Bitmap，因此副本在替换、淘汰或 `clearImageRequests()/clearChapter()/detach` 时会从 LRU 移除却不回收，造成 native pixel 内存滞留。
- 修复：在释放 Glide target 后、插入 LRU 前，将独立副本登记为 view-owned。现有 `entryRemoved` 统一负责在替换、淘汰和清空时移除所有权记录并回收副本；仍由 Glide 持有的原始 resource 不加入该集合，避免错误回收 Glide 资源。PDF/provider 转移所有权路径保持原样。
- 回归：扩展 `successfulGlideImageReleasesTargetAfterRetainingAnIndependentBitmap`，要求副本所有权登记先于 LRU 插入；保留原始 Glide resource 与 fallback 所有权边界断言。
- 边界：只修复第二类阅读器 view LRU 的 Glide 独立副本生命周期；不改 PDF 渲染尺寸、PdfRenderer、BookHelp 持久缓存、ImageProvider 上游语义、第三类请求、原版 APK/原始数据或 UI。
- 验证：完成源码调用链审查与提交前静态差异复核；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。提交使用 `[skip ci]`，不启动验证；未修改 workflow，未访问服务器。
