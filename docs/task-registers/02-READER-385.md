# 第二类专属编号 385｜原生连续滚动书签保存并恢复精确正文位置

- 日期：2026-12-23；基线 main：`38af63d80719c76d6f6d4ca4dc4c2eaf1cde3f8c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生阅读器连续滚动时，`currentChapterPositionUtf16` 已按当前首条可见测量行变化，阅读进度也会经 `LegadoPageSourceLayoutMap.layoutToSource()` 映射到原正文 UTF-16 坐标；但保存书签只写入页码，跳转只调用 `showPage()`。因此同一测量页内保存的书签会丢失具体滚动位置，跳回页起点。普通分页书签也只保存页码，保持原有行为即可。
- 上游核对：固定上游 `ScrollPageDelegate` 在连续滚动期间持续更新滚动位置并标记阅读位置变化；`ContentTextView.createBookmark()` 使用章节位置而非只依赖页码。Badcat 的书签偏好存储是本地宿主实现，因此本次沿用已有 source/layout map，不改上游。
- 修复：保存原生书签时，复用 `LegadoPageReaderProgress.sourcePosition()` 将当前测量位置映射为原正文 UTF-16 偏移，并与既有页码一同持久化到书签记录的 `_position_utf16` 字段。跳转时通过新增 `layoutPosition()` 反向映射回标题+正文的测量布局坐标，再调用 `showLayoutPosition()`；若是旧书签、映射缺失或布局不可用，继续回退到原页码路径。段落模式原有 `_position_utf16` 数据继续兼容。
- 回归：扩展纯 JVM 位置映射测试，覆盖 HTML 替换片段后的 source→layout 反向恢复与缺失映射回退；新增 Activity source contract 锁定保存映射、精确位置跳转及旧页码 fallback。
- 边界：第二类原生阅读器书签位置恢复；不改变书签列表格式/展示、阅读进度自动保存、段落模式定位、第三类正文链、WebView fallback、原版 APK/原始数据。
- 验证：仅完成固定上游源码对照、生产调用链静态审查与回归源码审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未访问服务器、未修改 workflow。
