# 第二类专属编号 804｜动画图片元数据探测超限时安全回退

- 日期：2026-12-28；基线 main：`90f19b651c1a1e13776bcb55c6dfd6f8b50cff5f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务803。
- 必读：`AGENTS.md`、quick-start、项目清单当前状态、五大类边界、`02-READER-INDEX.md`、任务803/802，以及 `LegadoPageImageFormat`、`LegadoPageLayoutInputResolver`、data URI 解码器、缓存/EPUB/MOBI 图片元数据生产链和 `LegadoPageReaderView.requestImage → Glide.asBitmap`。
- 根因：任务803对 PNG/APNG 与 WebP 使用 1MiB/1024 chunks 有界扫描，但两个扫描器在达到上限时都可能直接返回 false。PNG 的 acTL 必须在 IDAT 前，却可以出现在大量合法 ancillary chunks 之后；WebP 的动画控制 chunk 也可能位于较大的前置 chunk 之后。探测前缀未覆盖完整元数据并不等于图片是静态图，false-negative 会把动画资源送进单 Bitmap Canvas 链，丢失帧时序。
- 修复：
  1. PNG 扫描区分明确静态（IDAT/IEND 已到达）、明确动画（acTL 已识别）和探测不完整；达到 chunk/字节预算但仍有未扫描数据时按不确定处理，回退浏览器。
  2. WebP 扫描遇到声明长度真实存在但跨越 1MiB 前缀的 chunk 时，不再把前缀截断误判为静态；确认 chunk 数预算耗尽且 RIFF 内容仍未扫描完也 fail-closed。
  3. 真正损坏/截断的 chunk 仍拒绝识别为动画；完整静态 PNG/WebP 在 IDAT/RIFF 终点可确认时继续走原生路径。没有放宽字节/chunk 上限，也不解码像素。
  4. 新增 JVM 回归源码覆盖 1024 chunk 预算后的 acTL、1MiB 之后的 PNG acTL、跨越 1MiB 的 WebP metadata chunk，以及原有静态/动画与损坏长度样例。
- 调用链：仍复用任务803的 `requiresLegacyImageFallback → Resolver` 布局发布门禁；任何探测不确定都在 Canvas image size map 发布前回到现有 WebView。未改动 ImageProvider 下载缓存 owner、请求 generation fence、Canvas Bitmap 生命周期或旧阅读器 fallback。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。仅源码与 GitHub 提交内容复核；旧阅读器主体与 WebView fallback 保留；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：805。
