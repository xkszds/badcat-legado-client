# 第二类专属编号 415｜原生 Canvas 保存真实视口偏移而非固定零值

- 日期：2026-12-24；基于 main `34e6fd5ab8cdf8b0a0405afc22acc4670bc74fbb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412–414。
- 根因：414 把 `nativeParagraphViewportSnapshot()` 接入原生书签，但底层 `NativeReaderParagraphAnchor.resolve()` 始终返回 `ReaderViewportSnapshot(paragraph.id, 0)`。因此保存的 viewport offset 永远是 0；413/414 的恢复 API 虽能接受偏移，真实 Activity 调用链却没有提供 Canvas 当前可见行的屏幕坐标。相同缺口还影响原生位置写入通用 viewport key、重排版 fallback 和 Canvas→段落模式切换。
- 上游/坐标核对：固定上游 `PageView.contentViewTop` 将页面根视图与正文 TextView 顶边合并；pinned `TextChapterLayout` 的 TextLine 坐标包含正文布局的 top padding。本地 Canvas 在 `onDraw` 中以 `paddingTop + pageStackOffset - scrollOffset` 绘制行，因此应以同一外层 viewport 坐标保存行顶，而不能恒定写零。
- 修复：`LegadoPageReaderView` 新增 `currentViewportOffsetPx`，与 `currentChapterPositionUtf16` 共用同一 first-visible measured line 选择器；偏移由 `paddingTop + pageStart + lineTop - scrollOffset` 计算并取整。纯几何计算下沉到 `LegadoPageScrollGeometry.viewportOffsetForLine()`。Activity 将真实偏移传给 `NativeReaderParagraphAnchor.resolve()`，让所有既有 snapshot 调用者（书签、生命周期保存、重排版 fallback、进入段落模式）都保存真实 viewport-relative offset；离散翻页模式仍返回 0，保持其页索引语义。
- 回归：新增几何测试覆盖跨页堆叠/滚动/顶部 inset 后的负偏移；新增 Anchor 测试确保非零 offset 不被吞掉；扩展 ReaderView 与 Activity 接线契约，锁定真实 first-visible line → geometry → snapshot 的路径。
- 状态：生产调用链与回归源码已修改并静态审查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。没有修改 workflow 或触发验证；旧 WebView fallback 保留，第二层八大类验收未启动。
