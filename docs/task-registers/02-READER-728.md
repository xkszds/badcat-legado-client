# 第二类专属编号 728｜对齐连续滚动 ACTION_CANCEL 的上游惯性收尾

- 日期：2026-12-28；起始 main HEAD：`f734849a533733ec38de2eae9885f7096fe579eb`；承接任务727；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `ScrollPageDelegate.onTouch()` 将 `ACTION_CANCEL` 与 `ACTION_UP` 一样交给 `onAnimStart()`；后者无条件使用 `mVelocity.yVelocity` 启动 fling。速度历史由每个 ACTION_MOVE（包括未越过 slop 的 MOVE）提前采样。
- 当前差异：Canvas 的 ACTION_CANCEL 仅在 `scrollDragging` 已成立时启动 fling，导致被父容器/系统取消的连续滚动手势若尚未越过 slop，已采样的速度历史被直接丢弃，与固定上游的取消收尾不一致。
- 修复：连续滚动 ACTION_CANCEL 在非“下拉切换书签”手势时始终将当前 `VelocityTracker.yVelocity` 交给既有 `startScrollFling()`，之后按原顺序复位 dragging、pointer 并回收 tracker。零速度或无可滚动范围仍由既有 Scroller/边界逻辑自然收敛；Canvas 专属的书签下拉取消不触发 fling。
- 真实调用链：ACTION_MOVE → addMovement/computeCurrentVelocity（含 slop 前采样）→ ACTION_CANCEL → yVelocity → startScrollFling → Scroller.computeScroll → scrollOffset/page progress。
- 回归源码：新增 ReaderView contract，锁定取消分支不再以 `scrollDragging` 为启动前提，fling 先于 dragging/pointer/tracker 清理，并保留下拉书签取消的排除条件。
- 边界：不改变 ACTION_UP 的点击/横向轻扫分派、slop、pointer handoff、速度 pointer ID、fling bounds、滚动 offset、进度映射或横向翻页；旧阅读器主体与 WebView fallback 保留。
- 验收状态：生产源码、contract 回归源码及项目状态文档已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。未访问服务器，未修改 workflow、原始 APK 或原始数据。
- 下一条第二类专属编号：729。
