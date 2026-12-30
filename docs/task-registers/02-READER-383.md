# 第二类专属编号 383｜统一回收 EPUB/MOBI 复制品与 SVG 回退 Bitmap

- 日期：2026-12-23；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceBookActivity` 的 EPUB/MOBI 图片回退调用 pinned `ImageProvider.getImage()`。上游实现可能返回 `ImageProvider.bitmapLruCache` 中的共享 Bitmap（错误占位图也可能是共享单例）；阅读器为了独立 LRU 生命周期复制它，但复制品此前没有加入 `ownedReaderBitmaps`。同一回退函数中 `SvgUtils.createBitmap()` 创建的 Bitmap 也没有登记。两条路径的 Bitmap 在阅读器 LRU 替换、淘汰或 `clearImageRequests()/clearChapter()/detach` 时会失去引用却不回收。
- 上游所有权核对：固定上游 `ImageProvider.getImage()` 命中时直接返回 `getNotRecycled(vFile.absolutePath)`；解码新图后放入 `bitmapLruCache`。其 LRU 的 `entryRemoved` 负责回收非共享错误占位图。因此调用方不得回收原始 provider Bitmap，只能回收自己复制出来的 Bitmap。
- 修复：以 `ownedFallbackBitmap` 记录最终实际交付的自有 Bitmap，覆盖三种来源：防御性 ARGB_8888 复制品、SVG 独立解码结果、显式转移所有权的 PDF Bitmap。异常/取消和过期请求会回收尚未交付的自有 Bitmap；成功交付时先将同一实例登记到 `ownedReaderBitmaps`，再放入 LRU，由既有 `entryRemoved` 统一处理替换、淘汰和清空。provider 原始缓存 Bitmap 始终不回收。
- 回归：扩展 `LegadoPageReaderLayoutCoordinatorContractTest`，锁定复制品/SVG/PDF 的所有权登记、登记先于 LRU 插入、取消/过期清理，以及 pinned `ImageProvider` 返回缓存共享实例并由自身 LRU 回收的边界。
- 范围：第二类阅读器图片缓存生命周期；不改变 pinned ImageProvider、BookHelp 持久缓存、图片请求/网络语义、PDF 尺寸预算、阅读器 UI、第三类运行时、原版 APK 或原始数据。
- 验证：只完成固定上游源码对照、生产调用链审查、回归源码审查和提交前静态差异检查。Gradle/JUnit/Android instrumentation/API 28/35/CI 均 NOT RUN，未构建 APK，未修改 workflow，未访问服务器。提交使用 `[skip ci]`，不启动验证。
