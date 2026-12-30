# 第二类专属编号 384｜统一限制原生阅读器图片解码尺寸与 LRU 单图预算

- 日期：2026-12-23；基线 main：`bd37e86e7e7dabc85489bf09c02f5c6a77ce6904`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：第二类 383 已闭合 EPUB/MOBI provider、SVG 与 PDF Bitmap 的所有权登记，但没有闭合图片尺寸与 8 MiB reader LRU 的容量关系。Glide 成功分支直接复制原始解码尺寸；provider 即使收到测量尺寸也可能返回更大的缓存 Bitmap；SVG intrinsic fallback 也可按原图尺寸分配。超过 LRU 容量的单个图片会在 put 时立即淘汰，无法稳定留在 reader cache，且会反复请求/解码。
- 修复：新增纯 Kotlin `LegadoPageReaderBitmapBounds`，每张 reader-owned ARGB_8888 图片限制为最多 1 Mi 像素/4096px 单边（约 4 MiB），为 8 MiB LRU 至少保留两个最大尺寸条目的空间。Glide 在 measured image size 入口先执行有界 `override`；Glide、provider、SVG 与转移所有权的 Bitmap 在进入 LRU 前统一规范化到该预算。仅回收显式转移所有权的源 Bitmap；Glide/provider 原始缓存 Bitmap 仍由各自 owner 管理。请求代次、取消与过期清理路径不变。
- 回归：新增 `LegadoPageReaderBitmapBoundsTest`，覆盖普通尺寸保留、超大图像素/边长预算、极端宽高比和非法尺寸；新增 `everyNativeReaderImagePathIsBoundedBeforeEnteringTheViewLru` source contract，锁定 Glide bounded override、provider/SVG 统一规范化及 LRU 所有权顺序。
- 边界：第二类原生阅读器图片内存预算；不改变图片 URL/请求语义、BookHelp 持久缓存、pinned ImageProvider 所有权、PDF renderer、阅读器 UI、第三类运行时、原始 APK/原始数据。
- 验证：源码与固定上游契约静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN；未构建 APK、未访问服务器、未修改 workflow。
