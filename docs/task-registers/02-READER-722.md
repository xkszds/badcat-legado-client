# 第二类专属编号 722｜迁移连续滚动的欧氏滑动阈值与首次起点重置

- 日期：2026-12-27；起始 main HEAD：`f3e91e58c9f22ae1ab7404b2954dc9d72b02e579`；承接任务721；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与回归源码已更新，静态复核完成；验证未运行。唯一归属：第二类原生阅读器。
- 上游依据：固定 ReadView 的 `pageSlopSquare2` 为 `pageTouchSlop * pageTouchSlop`，默认 pageTouchSlop 为 ViewConfiguration.scaledTouchSlop，用户配置非零时使用配置值。ScrollPageDelegate.onScroll 将最后活动 pointer 与 startX/startY 的 dx/dy 转为 Int，按 `dx*dx + dy*dy > slopSquare` 严格判断移动开始；普通阅读时，`isMoved` 尚为 false 的首次越阈 MOVE 不调用 `setTouchPoint`，只标记位置变化并调用 `ReadView.setStartPoint(event.x,event.y,false)` 重设起点，后续 MOVE 才产生滚动增量（长截图模式另有 setTouchPoint 特例）。该门禁不要求纵向位移大于横向位移。
- 当前缺口：Canvas 连续滚动仍使用固定 8dp 阈值并额外要求 `abs(dy) > abs(dx) * 1.15`，斜向/横向移动与上游不同；首次进入 scrollDragging 后仍沿用 ACTION_DOWN/最近 POINTER_DOWN 的起点，没有在应用首次滚动位移后按 event.x/event.y 重设起点。
- 实施范围：
  1. 将现有 `LegadoPageHorizontalDragGesture.hasCrossedSlop` 的通用平方距离实现抽取为共享纯 JVM `LegadoPageTouchSlop.hasCrossedSlop`，由横向分页与连续滚动共同调用，避免复制门禁逻辑；将 dx/dy 截断为 Int，按安全平方距离严格比较 `distanceSquared > slopPx²`；使用既有 `AppConfig.pageTouchSlop`，零值回退 scaledTouchSlop。
  2. 移除连续滚动的固定 8dp 与纵向 1.15 倍方向门禁；首次越阈时仅将 downX/downY 重设为 event.x/event.y（pointer 0），scrollDownOffsetPx 保持当前 scrollOffsetPx；不把尚未进入 isMoved 状态的首个 MOVE delta 计入滚动，后续 MOVE 才更新 scrollOffsetPx。
  3. 保留任务721的 pointer-up 起点、active pointer ID 交接和 MOVE-only VelocityTracker 生命周期；不改变现有 scroll geometry clamp、可见页/进度回调、fling 参数和滚动动画。
- 真实调用链：MotionEvent.ACTION_MOVE → active pointer findPointerIndex → dx/dy → configured slop helper → first drag transition → scrollOffsetPx update → event.x/event.y start reset + offset baseline → page index/progress/image request → MOVE velocity sampling → ACTION_UP fling。
- 允许修改文件：`app/src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt`、新增 `app/src/main/java/app/badcat/client/runtime/LegadoPageTouchSlop.kt`、新增对应 `app/src/test/java/app/badcat/client/runtime/LegadoPageTouchSlopTest.kt`，并更新 `LegadoPageHorizontalDragGesture.kt` 与其测试以委派共享 helper、扩展 `app/src/test/java/app/badcat/client/runtime/LegadoPageReaderViewContractTest.kt`；同步 `02-READER-INDEX.md`、quick-start、project completion code-progress summary 与本任务登记。
- 回归风险：首帧滚动必须先应用旧起点到当前触点的位移，再重设 pointer 0 起点；如果先重设会丢失首次滚动距离。多指时 active pointer 与 reset origin 可以不是同一个 pointer，这是固定上游语义。必须保留严格大于阈值而非大于等于。
- 必需回归：共享 helper 覆盖严格阈值边界、横向/纵向/斜向距离、负方向和浮点转 Int；ReaderView contract 锁定配置阈值、删除固定方向门禁、首次越阈只重设 event.x/event.y 起点而不应用首帧 delta，后续 MOVE 才更新 scroll offset，并锁定任务721 pointer/velocity 生命周期不回退。
- 验收/退出：静态审查生产调用链与固定上游；新增 JVM 回归源码。Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 验证均不在本任务授权内，维持 NOT RUN。
- 排除：不改变任务721 pointer lifecycle、连续滚动 fling 参数、横向分页 centroid/阈值、pull-bookmark/selection/TTS、章节进度映射、旧阅读器主体/WebView fallback；不访问服务器、不修改原始 APK/原始本地数据、不修改 workflow。

## 实施结果（2026-12-27）

- 共享门禁：将严格欧氏 touch-slop 逻辑抽取为 LegadoPageTouchSlop，横向分页和连续滚动共用；AppConfig.pageTouchSlop 非零时使用配置值，零值回退 scaledTouchSlop。
- 连续滚动：移除固定 8dp 与纵向 1.15 倍方向门禁；首次越阈先按旧起点应用滚动 offset，再按 event.x/event.y 重设 pointer 0 起点及 offset baseline。
- 回归源码：新增共享 helper JVM 测试；横向 helper 测试仅保留方向映射；扩展 ReaderView contract 覆盖横向/连续滚动共用门禁与首帧重置顺序。
- 状态：生产代码与回归源码已同步；Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 均未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：723。

## 后续上游语义纠正（任务725）

- 复核固定 ScrollPageDelegate.onScroll：普通阅读首次越过 slop 时，因进入函数时 `isMoved == false`，本次不会调用 `setTouchPoint`；只设置 isMoved、标记阅读位置变化并重设 pointer 0 起点。此前任务722曾把首次 MOVE 的 delta 先计入滚动，属于对上游调用顺序的误读；任务725已修正为首帧只重设基准，后续 MOVE 才产生滚动增量。长截图模式的 `isLongScreenShot()` 特例不在本 Canvas 普通阅读路径内。
