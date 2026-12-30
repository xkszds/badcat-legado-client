# 第二类专属编号 488｜首次布局前的连续滚动阅读位置恢复

- 日期：2026-12-24；基线 main `41f49b49d0222ae5aa30e4eb7794c265153af0de`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 正文/阅读状态真实调用链迁移，不建空壳平台，不删除 WebView fallback。
- 根因：连续滚动模式的章节测量与宿主 View 首次测量是两个独立生命周期。Activity 可以在 Canvas 首次布局前提交已测量章节并恢复书签/阅读位置；旧 `scrollToLayoutPosition()` 在 viewport 高度为零时直接返回，`showPage()` 则只改逻辑 pageIndex、不设置滚动 offset。首次 `onSizeChanged()` 随后按旧 offset（通常为 0）执行 viewport resize 保持逻辑，覆盖目标页，导致恢复位置丢失。
- 上游对照：固定上游 `TextPage.height` 独立保存页面测量高度（初始值为 0，布局后由 `TextChapterLayout` 填充）；`ScrollPageDelegate` 的翻页距离还依赖真实 `ChapterProvider.visibleHeight` 与当前可见行。上游 measured page 并不能证明宿主 View 已有可用 viewport，恢复必须等待宿主尺寸有效后执行。
- 修复：新增 View 生命周期内的 latest-wins pending target，分别保存 page index 或 layout UTF-16 位置 + viewport offset + top inset。首次正高度 `onSizeChanged()` 优先消费待恢复目标，再回退普通 resize anchor；章节提交/清空时废弃旧目标。页面索引恢复按统一 `maxOffset` 几何钳制，避免短末页恢复时滚出正文尾部；连续滚动 `showLayoutPosition()` 在目标已排队时明确返回已接收。待恢复目标落地后，按实际可见 UTF-16 锚点补发阅读位置回调，避免 Activity 在布局前先发布的临时位置成为最终进度。
- 调用链：`SourceChapterActivity` 书签/阅读状态恢复调用 `showPage()` 或 `showLayoutPosition()` → `LegadoPageReaderView` 保存 pending target → 首次测量 `onSizeChanged()` → `applyPendingScrollTarget()` → 原有 page geometry / UTF-16 anchor → 更新页索引、阅读进度回调、可见图片和绘制。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 page/layout 两种 pending target、首次正高度布局消费、目标偏移 clamp、页索引重算、恢复后进度回调及章节生命周期清理。测试源码已添加，未执行。
- 状态：生产调用链与回归源码、第二类索引、quick-start 和本任务登记同步；完成静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 489。
