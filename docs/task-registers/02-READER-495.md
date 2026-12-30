# 第二类专属编号 495｜延迟布局锚点失效时回退视口尺寸锚点保留

- 日期：2026-12-24；基线 main `90ca3c5399330bb09b3b8e45ed988a5e4bb24f14`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务修复 Canvas 连续滚动恢复的生命周期调用链，不提前建设平台，不删除 WebView fallback。
- 根因：首次有效视口到达时，`onSizeChanged()` 调用 `applyPendingScrollTarget()`，其 LayoutPosition 分支调用 `scrollToLayoutPosition()`。若等待期间 measured chapter 的行/页几何已变化，目标可能不再存在，`scrollToLayoutPosition()` 会正确返回 false；但旧实现丢弃该返回值并无条件返回 true。调用方因此误以为恢复成功，跳过 `preserveOffsetForViewportResize()`，旧滚动 offset 也未被替换，导致无效锚点被消费后视口位置漂移/丢失。
- 修复：LayoutPosition 分支直接返回 `scrollToLayoutPosition()` 的实际结果。锚点仍有效时照常恢复并抑制 resize 覆盖；锚点失效时返回 false，让 `onSizeChanged()` 执行既有 viewport resize offset preservation。Page index 分支保持原有有效性校验与行为。
- 调用链：首次正高度 `onSizeChanged()` → `applyPendingScrollTarget()` → LayoutPosition → measured line lookup → `scrollToLayoutPosition()` 返回实际成功状态 → 成功则保持恢复目标，失败则回退 `preserveOffsetForViewportResize()`。章节替换/清空仍由既有生命周期逻辑清理 pending。
- 上游对照：固定上游 `TextPage.containPos()` 以页首 `chapterPosition` 和 `charSize` 判断锚点是否落在当前页的章节坐标范围；`TextChapterLayout.onPageCompleted()` 在更新行位置/渲染高度后才发布已测量页。由此可知 pending anchor 在稍后消费时必须重新按当前 measured line 图验证，不能仅凭曾经排队就视为成功。
- 回归源码：新增 `stalePendingLayoutAnchorFallsBackToViewportResizePreservation`，锁定 pending layout 分支传播真实恢复结果，并确认首次布局仅在恢复失败时走 viewport resize offset preservation。
- 验证边界：完成生产调用链、回归源码与固定上游契约静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 496。
