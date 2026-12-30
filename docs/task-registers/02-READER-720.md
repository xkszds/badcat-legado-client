# 第二类专属编号 720｜修复连续滚动多指抬起后的活动指针交接

- 日期：2026-12-27；基线 main：826c5a5e9a4719642a730e1313a755e7411c57c3；承接任务719；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 `ScrollPageDelegate.onTouch()` 在 POINTER_DOWN 时以最新按下触点作为起点；POINTER_UP 后，后续 `onScroll()` 始终使用 `event.pointerCount - 1`（最后一个活动触点）读取坐标。当前 Canvas 已采用 pointer ID 跟踪并在触点交接时重置位移/VelocityTracker，但 active pointer 抬起时固定选择 index 0（仅 index0 抬起时选 index1），三指及以上时不一定是最后剩余触点。
- 缺口影响：例如三指拖动中最后按下的活动指针抬起，Canvas 错选 index0；上游会继续跟随 index1。触点身份、downX/downY、滚动 offset 基准和 fling 速度可能因此分叉。
- 修复：新增纯 JVM `LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(pointerCount, liftedIndex)`，按 POINTER_UP 事件仍包含抬起指针的规则返回最后一个剩余 pointer index；若抬起的不是末尾触点，保留当前末尾；若抬起末尾，则回退到前一末尾。Canvas 只在活动 pointer 被抬起时使用该索引交接，并同步重设 downX/downY、scrollDownOffsetPx 与 VelocityTracker；无有效剩余指针时清空 active ID。单指、普通滚动、fling 与其他手势状态机不变。
- 真实调用链：MotionEvent.ACTION_POINTER_UP → active pointer identity check → last remaining pointer index helper → activeScrollPointerId / downX/downY / scrollDownOffsetPx handoff → ACTION_MOVE findPointerIndex → scrollOffsetPx clamp / visible page + progress dispatch → ACTION_UP VelocityTracker fling。
- 回归源码：新增 helper JVM 测试，覆盖三指每个抬起位置、双指交接和无效 POINTER_UP；扩展 ReaderView contract 锁定生产 POINTER_UP 分支使用 helper，且不再使用“非 index0 一律选 index0”的旧逻辑。
- 边界：仅修复连续滚动多指活动指针交接；不改变横向分页 centroid（任务718）、横向 drag-start threshold（任务719）、连续滚动 slop/方向门禁、pull-bookmark、selection、TTS 和阅读进度映射。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产触摸路径、JVM helper 回归源码、第二类索引、quick-start、完成清单代码进度摘要和任务登记同步；仅完成固定上游与本地代码静态复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；未写入验证结论。
- 下一条第二类专属编号：721。
