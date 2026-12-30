# 第二类专属编号 483｜视口尺寸变化时刷新 TalkBack 虚拟节点边界

- 日期：2026-12-24；基线 main `32460b8313d943b3c7285ec575f3e95f716cfadf`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完整迁移旧 Badcat 阅读器，再建设多阅读器平台，最后开发 UI；本任务继续第二类 Canvas/TalkBack 无障碍迁移，不建设多阅读器空壳，不删除 WebView fallback。
- 根因：Task482 已让连续滚动通知刷新虚拟节点，但真实 viewport resize 路径仍调用 `updatePageIndexFromScroll(notifyHost = false)` 后直接结束。屏幕旋转、分屏/窗口尺寸变化或容器高度变化会改变虚拟子节点的屏幕边界；即使 scroll offset、page index、UTF-16 anchor、目标 ID/label 都未变化，TalkBack 也不会收到任何事件，继续使用旧 bounds。只在 `dispatchPageChanged()` 中维护节点不足以覆盖该生命周期。
- 上游依据：固定上游 `TextChapterLayout.kt` 在发布 TextPage 前更新行位置和 render height；`TextPage.chapterPosition` 取首行 UTF-16 位置。页面锚点不代表 Android viewport 的实际屏幕几何；本修复不改变 Legado 页/行坐标或阅读进度语义。
- 修复：把虚拟节点维护抽为 `dispatchAccessibilityViewportChanged()`，普通滚动仍由 `dispatchPageChanged()` 调用并保留原进度回调去重；`onSizeChanged()` 在保留 scroll offset、重算 page index/可见图片后，直接强制发送 `TYPE_WINDOW_CONTENT_CHANGED`，并在阅读器/虚拟节点有无障碍焦点时发送 `TYPE_VIEW_SCROLLED`，让 TalkBack 重新查询 resize 后的 bounds。resize 路径明确不调用 `onPageChanged`，避免仅因容器尺寸变化产生重复进度持久化。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 resize 使用 `notifyHost = false`、直接触发强制无障碍刷新、不绕行 `dispatchPageChanged()`，并验证 helper 的强制内容/滚动事件条件。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码和固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 484。
