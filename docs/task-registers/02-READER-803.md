# 第二类专属编号 803｜保留 APNG 与动画 WebP 的浏览器动画语义

- 日期：2026-12-28；基线 main：`0e8acba1304684a0fc7855a56d711a80d7691dcd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务802。
- 必读依据：`AGENTS.md`、`02-READER-INDEX.md`、`docs/PROJECT-TASK-CATEGORIES.md`、quick-start、项目清单当前状态、任务801/802、固定上游 `ImageProvider.kt`，以及本地 `LegadoPageReaderView.requestImage` 的真实 Glide 调用链。
- 根因：Canvas 图片缓存只保留单张 Bitmap；生产链在 `LegadoPageReaderView.requestImage` 使用 `Glide.with(this).asBitmap()`，因此动画图片会丢失帧时序。任务800–802只识别 GIF：PNG 中的 APNG（`acTL` chunk）与 WebP 动画（VP8X animation flag / ANIM/ANMF chunk）会因普通 .png/.webp MIME/扩展名被误当成静态图，随后进入 BitmapFactory/Glide 静态 Bitmap 路径。
- 修复：
  1. `LegadoPageImageFormat` 增加 GIF/APNG/动画 WebP 统一字节探测。PNG 仅在 IDAT 前识别合法 `acTL`；WebP 识别 VP8X animation feature bit 及 ANIM/ANMF chunk；chunk 长度、扫描字节数和 chunk 数均有上限，损坏输入不越界。
  2. data URI 的 PNG/WebP 在原生尺寸解析前先用同一有界 payload 解码器识别动画；GIF MIME 与 .gif/.apng URL 仍可直接早期回退。
  3. 缓存文件与远程下载后缓存资源读取有界头部字节；EPUB 普通资源/OPF cover 与 MOBI/KF8/PDB 使用既有受限归档字节，同一 ImageInfo 同时携带尺寸与动画格式。Resolver 在发布 Canvas size map 前回 WebView。
  4. 保留 GIF 专用辅助 API，不改变静态 PNG/JPEG/WebP 的正常 Canvas 路径；不更改 ImageProvider 下载/缓存生命周期、请求 fence、Bitmap 所有权或旧 WebView fallback。
- 回归源码：新增纯 JVM 格式测试覆盖 GIF87a/89a、APNG acTL、静态 PNG、动画/静态 WebP、data URI、扩展名无关缓存文件与损坏 chunk；扩展归档/远程 resolver contract，修正 task802后仍残留的 OPF cover 方法名断言（生产实现已是 `readEpubCoverImageInfo`）。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。旧阅读器主体与 WebView fallback 保留；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：804。
