# 第二类专属编号 800｜保留 GIF data:image 的动画兼容

- 日期：2026-12-28；基线 main：`5679f37d534f8752195829407d807f421cc90fc4`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 799。
- 复审任务798的真实绘制调用链：`LegadoPageReaderView.requestImage` 使用 `Glide.with(this).asBitmap().into(CustomTarget<Bitmap>)`，缓存和 Canvas painter 消费单帧 `Bitmap`；这条路径不保留 GIF 帧时序。旧 HTML/WebView renderer 则由浏览器按 GIF 动画资源呈现。任务798把 `image/gif` 纳入 data URI raster 白名单，会让动画 GIF 绕过 WebView 并静态化。
- 修复：从原生 data URI 解码白名单移除 `image/gif`。GIF data URI 的 `readSize` 现在 fail-closed，既有 `requiresLegacyImageFallback` 将可见 GIF 送回 HTML/WebView；PNG/JPEG/WebP 原生尺寸与 bitmap 路径不变。未将动画资源误报为已迁移，也不改变普通图片缓存/Glide owner。
- 回归源码：Android instrumentation 增加有效 GIF data URI 的 fallback 断言，锁定它不会进入 Canvas 静态 bitmap 解码；既有 PNG/JPEG/WebP 原生覆盖与损坏资源 fail-closed 回归保留。
- 迁移边界：本任务恢复旧阅读器 GIF 动画语义，不实现 Canvas 动画解码。待未来 Canvas 有逐帧时钟、可见性暂停、请求 generation 与 bitmap 生命周期闭环后，才能重新开放原生 GIF。
- 验证：仅源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。旧阅读器主体与 WebView fallback 保留；未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：801。
