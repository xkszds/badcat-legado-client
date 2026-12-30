# 第二类专属编号 646｜随 Bitmap LRU 淘汰释放 Glide 所有权 target

- 日期：2026-12-26；基线 main：`68b50d60f13e57b84bae2cf0238a1bdc54e3be42`；承接任务 645；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务645补齐 `onLoadFailed` 的显式 Glide.clear，但成功回调中若 reader-owned Bitmap 防御性复制失败，会把仍由 Glide 持有的原 Bitmap 放入 ReaderView LRU，并刻意保留 CustomTarget 以维持资源有效。原 LRU `entryRemoved` 只回收 ownedReaderBitmaps，不解除这个 target；条目被淘汰/替换后，`targets[url]` 仍存在，后续可见页请求被去重逻辑永久挡住，Glide target 与资源也一直存活到章节/视图整体清理。
- 修复：为暂存 Glide-owned Bitmap 的 key 建立独立 target 身份映射；LRU entryRemoved 在条目确实被替换/淘汰时先移除映射和 targets 身份，再 Glide.clear 对应 CustomTarget；onLoadCleared 仅允许仍拥有该 key 的 target 删除缓存，防止清理旧 target 时误删同 key 的新值。章节清理/视图 detach 先递增 generation fence，再释放 target 并显式清空关联表，最后清空 LRU，避免重复 clear 或残留映射。
- 生产调用链：Glide CustomTarget.onResourceReady → reader-owned copy 失败 → glideOwnedBitmapTargets[url] + Bitmap LRU → LRU eviction/replacement → targets 身份解除 → Glide.clear → 后续可见页 requestImage 可重新发起。
- 所有权边界：独立复制成功的 Bitmap 仍由 ReaderView ownedReaderBitmaps 管理并在淘汰时 recycle；暂存的 Glide Bitmap 不由 ReaderView recycle，只通过 Glide.clear 释放；ImageProvider 源缓存 owner 不变。
- 回归源码：新增 `glideOwnedBitmapTargetIsReleasedWhenItsLruEntryIsEvictedOrReplaced`，锁定 target 与缓存 key 的关联、淘汰先解除 map 再 clear、资源替换时旧 onLoadCleared 不得删除新缓存。
- 上游对照：固定上游 `ImageColumn.draw()` 每次按 book/src/测量宽高向 ImageProvider 获取资源；Badcat 的 Glide 仅为异步快速路径。本任务确保快速路径在 LRU 淘汰后仍能重新加载，不改变上游图片内容/尺寸语义。
- 验证：完成生产代码、测试源码和文档静态审查；Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API28/35、第一层 CI、第二层八大类验收及 APK 构建均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留；提交使用 `[skip ci]`。
- 下一条第二类专属编号：647。