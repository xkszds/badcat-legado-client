# 第二类专属编号 723｜对齐连续滚动 fling 的上游速度指针与计算时机

- 日期：2026-12-27；起始 main HEAD：`8f43c520b03de2fcb609e8519b3e571c39ccb03d`；承接任务722；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与回归源码已更新，静态复核完成；验证未运行。唯一归属：第二类原生阅读器。
- 上游依据：固定 ScrollPageDelegate.onScroll(event) 在每个 ACTION_MOVE 中（无论是否越过 slop）先 `mVelocity.addMovement(event)`，随后 `mVelocity.computeCurrentVelocity(velocityDuration)`；onAnimStart 使用 `mVelocity.yVelocity`，即 Android VelocityTracker 默认 pointer ID 0 的 Y velocity。ACTION_UP/ACTION_CANCEL 只触发 onAnimStart，不再追加 movement 或重新计算 velocity。
- 当前缺口：本地虽已在任务721对齐 MOVE-only movement 采样，但 ACTION_UP/ACTION_CANCEL 仍重新 compute，并通过 `getYVelocity(activeScrollPointerId)` 读取当前 active pointer。固定上游使用的是 MOVE 时计算的 `yVelocity`（默认 pointer ID 0），与活动指针 ID 不同。
- 实施范围：
  1. 在连续滚动有效 ACTION_MOVE 的 tracker.addMovement(event) 后立即 computeCurrentVelocity(1000)，与 pinned velocityDuration 一致。
  2. ACTION_UP/ACTION_CANCEL 不再 compute；使用 VelocityTracker.yVelocity 默认 pointer ID 0 启动现有 fling。
  3. 保留任务721的 MOVE-only 采样、任务720的 active pointer 坐标身份、任务722的 Euclidean slop/起点重置；不改变现有 Scroller bounds、fling 参数和 scroll geometry。
- 真实调用链：每个 ACTION_MOVE → VelocityTracker.addMovement → computeCurrentVelocity(1000) → slop gate → ACTION_UP/CANCEL → VelocityTracker.yVelocity → startScrollFling → Scroller.computeScroll → scrollOffset/page progress。
- 允许修改文件：`app/src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt`、`app/src/test/java/app/badcat/client/runtime/LegadoPageReaderViewContractTest.kt`；同步 `02-READER-INDEX.md`、quick-start、project completion code-progress summary、任务721/723登记。
- 兼容/回归风险：固定上游的 `yVelocity` 使用默认 pointer ID 0，即使 Canvas 仍以 activeScrollPointerId 跟踪滚动坐标，也不能把 fling velocity 偷换为 active pointer 的速度。单指情况下两者通常一致；多指情况下必须保留 pinned 行为。
- 必需回归：ReaderView contract 锁定 MOVE 中 addMovement 后 computeCurrentVelocity(1000)、ACTION_UP/CANCEL 使用 yVelocity、UP/CANCEL 不再 addMovement/computeCurrentVelocity，且不再调用 getYVelocity(activeScrollPointerId)；锁定 pointer ID 交接和 MOVE-only sampling 仍保留。
- 验收/退出：静态审查 pinned ScrollPageDelegate 与本地 ACTION_MOVE/UP/CANCEL 路径，新增生产调用链 contract。Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 验证均不在本任务授权内，维持 NOT RUN。
- 排除：不改变任务721/722的触点起点、pointer ID 交接、slop、fling 参数/Scroller 边界、阅读进度映射、旧阅读器主体/WebView fallback；不访问服务器、不修改原始 APK/原始本地数据、不修改 workflow。

## 实施结果（2026-12-27）

- 生产修复：连续滚动有效 MOVE 在 addMovement 后立即 computeCurrentVelocity(1000)；ACTION_UP/ACTION_CANCEL 直接使用 VelocityTracker.yVelocity（默认 pointer ID 0），移除结束事件重新计算和 activeScrollPointerId 速度查询。
- 回归源码：扩展 ReaderView contract，覆盖 MOVE 采样/计算顺序、UP/CANCEL 默认 yVelocity 使用，以及结束事件不再 addMovement/computeCurrentVelocity。
- 状态：生产代码与回归源码已同步；Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 均未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：724。

## 后续差异（任务724）

- 任务724静态对照发现：虽然上游 ScrollPageDelegate 在 slop 判断之前对每个 ACTION_MOVE 采样，本地任务723实现仍把 addMovement/computeCurrentVelocity 放在 `if (scrollDragging)` 内，丢失首次越过 slop 前的移动历史。任务724将采样提升到连续滚动 ACTION_MOVE 分支入口，并增加 contract 锁定采样发生在 pointer/slop gate 之前。
