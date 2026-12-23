# 第二类专属编号 414｜原生 Canvas 书签保留视口锚点与像素偏移

- 日期：2026-12-23；基于 main `fc108394c5b303d8ae20b9d4a1b57e46e5995c0f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 413。
- 根因：原生 Canvas 保存书签时只记录 source UTF-16 位置与 page index，跳转虽能通过 sourceLayoutMap 回到正文位置，却未保存当前可见段落 ID 和 viewport-relative pixel offset；连续滚动模式会把书签位置吸附到测量行顶部，无法复现保存时屏幕位置。段落模式本身已有 item/offset 持久化，造成不同 renderer 的书签精度不一致。
- 修复：保存原生书签时同时捕获 request-fenced `nativeParagraphViewportSnapshot()`，将段落 item ID 与 viewport offset 写入该书签独立键；snapshot 缺失时主动清理旧 viewport 元数据，避免旧书签位置串用。跳转时读取 offset 并传给 `LegadoPageReaderView.showLayoutPosition`；连续滚动模式通过 source/layout map 与 Canvas top inset 还原同一屏幕位置，离散翻页模式仍按布局位置选页。旧书签无 offset 时默认 0，source map 不可用仍使用旧 page-index fallback。
- 回归：扩展 `SourceBookActivityNativeBookmarkContractTest`，锁定原生书签保存 viewport snapshot/item/offset、跳转时恢复 offset 的实际 Activity 接线；几何偏移和 Canvas inset 数值回归由 413 的 `LegadoPageScrollGeometryTest` 覆盖。
- 状态：生产代码与回归源码已修改；静态审查完成。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。旧 WebView fallback 保留，第二层八大类验收未启动。
