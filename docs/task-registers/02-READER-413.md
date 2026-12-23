# 第二类专属编号 413｜段落模式退出时按 UTF-16 锚点和视口偏移恢复 Canvas

- 日期：2026-12-23；基于 main `367ec5a7f61e4ecbf95a11db16ef40930f1dfd83`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412。
- 根因：段落模式退出时旧逻辑只把可见段落映射成 source UTF-16，再调用 `pageOffsetTable.pageIndexForPosition()` 和 `showPage()`。这会丢弃段落在 RecyclerView 中的 viewport-relative pixel offset；连续滚动模式还会直接跳到整页起点，而不是恢复同一正文行。跨阅读模式切换因此会发生可见跳动，且长段落/图片混排时定位误差更明显。
- 修复：从已持久化的 `viewport_position_utf16` 读取原文位置（缺失时再从稳定段落 ID 回退），经当前原生布局的 `sourceLayoutMap.sourceToLayout()` 和标题布局长度转换为 Canvas chapter-layout UTF-16；调用 `showLayoutPosition(layoutPosition, pendingViewportOffsetPx)`。连续滚动模式按测量行 top 减去保存的 viewport offset 计算滚动量并 clamp 到章节边界；离散翻页模式仍按布局位置选中所属页，保持现有翻页语义。source map 不可用时保留旧 page-index 兼容回退。
- 回归：扩展 `LegadoPageScrollGeometryTest`，覆盖负/正 viewport offset 与章节边界 clamp；扩展 `SourceChapterReadAloudHostContractTest`，锁定 Activity 从 source UTF-16 → source/layout map → Canvas layout position + viewport offset 的真实接线。
- 上游/调用链：沿 pinned `TextChapterLayout` 的 chapter-position/page-index 语义检查本地 `LegadoPageReaderView.showLayoutPosition`；将原先只支持 read-aloud/bookmark 的布局位置入口扩展为可恢复视口锚点，不改变上游测量页/正文坐标。
- 状态：生产代码与回归源码已修改；完成静态源码审查。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK；不将源码存在记为通过。旧 WebView fallback 保留，第二层八大类验收未启动。
