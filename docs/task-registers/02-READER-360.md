# 第二类专属编号 360（全局登记 1914）｜PDF 原生阅读图片接入有界直接渲染

- 日期：2026-12-23；基于 main `f98d71346535eeb22d51bcdd6f25ef8f1125f21a`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：PDF 章节正文使用数字 href 表示页码；原生阅读器图片失败回退调用 `ImageProvider.getImage()`，该路径先走 `cacheImage → PdfFile.getImage → openPdfPage`，将整页转成屏幕宽度 Bitmap/JPEG 并持久写入 BookHelp 图片缓存，再按列尺寸解码。与此同时，`PdfFile.renderRegion()` 已有可将 PdfRenderer 直接绘入目标 Bitmap 的能力，却没有接入阅读器调用链。
- 修复：PDF 在原生阅读器中不再查询/加载 BookHelp 的合成页码图片缓存；图片回退直接调用 `PdfFile.renderPageBitmap()`，按测量列宽高创建目标 Bitmap，再调用现有 `renderRegion()`。渲染尺寸限制为单边 8192px、总像素 8MP，避免异常页面尺寸造成超大分配；无效页码/渲染失败会释放临时 Bitmap 并返回 null。PDF resolver 明确将 Bitmap 所有权转交阅读器 LRU，取消/过期请求释放未交付 Bitmap，避免复制后泄漏。非 PDF 图片仍使用原有 ImageProvider/BookHelp 流程。
- 回归：扩展 `LegadoPageReaderLayoutCoordinatorContractTest`，锁定 PDF 分支跳过持久图片缓存、直接调用有界 PdfRenderer、保留非 PDF ImageProvider 路径。
- 边界：不改变 pinned `ImageProvider` 的全局缓存契约、PDF 目录/正文生成、封面持久化或 WebView fallback；只优化原生阅读器 PDF 正文页图片的渲染路径。
- 验证：新增 JVM 源码契约；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
