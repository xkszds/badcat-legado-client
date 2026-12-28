# 第二类专属编号 805｜文件前缀恰好在 PNG chunk 边界截断时保守回退

- 日期：2026-12-28；基线 main：`e2c26a61c7c766143d00c0604051c7e926d8645b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务804。
- 必读：`AGENTS.md`、quick-start、项目清单当前状态、五大类边界、`02-READER-INDEX.md`、任务804及任务803；复核 `LegadoPageImageFormat`、缓存文件探测、`LegadoPageLayoutInputResolver.requiresLegacyImageFallback`、`SourceChapterActivity` 的图片尺寸发布门禁，以及固定上游 `ImageProvider.getImageSize/cacheImage`。
- 根因：任务804修复了扫描器在 chunk/字节预算内仍有可见剩余数据时的 false-negative，但 `isAnimatedFile()` 只读取文件前 1MiB，再把截断后的 ByteArray 交给 `isAnimatedBytes()`。若 PNG 的一个合法 ancillary chunk 恰好在第 1MiB 字节结束，扫描游标与 ByteArray 长度相等，扫描器看不到后续 acTL，也无法知道原文件仍有数据，最终仍可能返回 false；完整文件实际为 APNG 时会进入 Glide 单帧 Bitmap Canvas 路径。
- 修复：
  1. `isAnimatedBytes` 增加可选 `hasMoreBytes` 输入，默认 false，保持完整 ByteArray/data URI 调用行为。
  2. 文件探测在读取完成后比较原文件长度与实际读取字节数，将“前缀后仍有文件字节”明确传入 PNG/WebP 扫描器。
  3. PNG 在尚未遇到 IDAT/IEND/acTL 且探测前缀恰好结束于 chunk 边界时，若文件还有未读取字节，按不确定动画资源处理并回退 WebView；已遇到 IDAT/IEND 的完整静态判定不改变。
  4. WebP 将同一截断事实纳入 RIFF 边界判断；若 VP8X 扩展头尚未扫描到且 RIFF 仍有未读内容，不把前缀误判为静态。
- 生产调用链：`LegadoCachedImageDimensions.readExistingInfo → LegadoPageImageFormat.isAnimatedFile` 或 `LegadoPageLayoutInputResolver` 的缓存文件签名检查 → `requiresLegacyImageFallback` / Resolver 返回 null → Activity 不发布 Canvas image size map，保持 WebView 正文可见。未改动 ImageProvider 下载 owner、缓存写入、Glide 解码、request generation fence 或旧 renderer。
- 回归源码：新增精确构造 1MiB 前缀并让下一个 APNG `acTL` 从下一字节开始的缓存文件样例；断言仅有前缀的完整字节数组仍不误报，而完整缓存文件因未读后缀而 fail-closed。既有任务803/804格式、超限和损坏长度样例保留。
- 上游对照：固定上游 `ImageProvider.getImageSize()` 仍通过 `cacheImage()` 返回书籍缓存文件；本地只读尺寸探测与动画格式检查是 Canvas 发布前的附加门禁，不改变上游下载/缓存契约。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。仅源码、调用链与 Git tree 提交内容复核；旧阅读器主体与 WebView fallback 保留；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：806。
