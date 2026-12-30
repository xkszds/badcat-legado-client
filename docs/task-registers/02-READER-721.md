# 第二类专属编号 721｜对齐连续滚动 POINTER_UP 起点与速度采样生命周期

- 日期：2026-12-27；起始 main HEAD：`f42906d9e1fb67fe156ad88a17c4eb7edda92f02`；承接任务720；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与回归源码已更新，静态复核完成；验证未运行。唯一归属：第二类原生阅读器。
- 上游依据：固定 `ReadView.setStartPoint(x,y,false)` 同时重设 startX/startY、lastX/lastY、touchX/touchY；固定 `ReadView.onTouchEvent` 对每个 ACTION_POINTER_DOWN/UP 都调用 pageDelegate.onTouch。固定 `ScrollPageDelegate.onTouch` 在 POINTER_DOWN 时以最新按下触点重设起点，在 POINTER_UP 时无条件以 `event.x/event.y`（默认 pointer 0）重设起点并立即返回；后续 `onScroll(event)` 才按 `pointerCount - 1` 读取最后活动触点。速度采样只发生在 `onScroll(ACTION_MOVE)`，ACTION_DOWN 清空 VelocityTracker；POINTER_DOWN/POINTER_UP/ACTION_UP 不追加 movement，也不在 pointer handoff 时清空历史。
- 当前缺口：任务720把 downX/downY 重设为 lastRemainingPointerIndex 的坐标，只在活动 pointer 被抬起时重设基准；这与上游每次 POINTER_UP 都重设为 event.x/event.y 不同。当前宿主还在 ACTION_DOWN、POINTER_DOWN、POINTER_UP 和 ACTION_UP 额外采样/清空 VelocityTracker，与上游的 MOVE-only 采样生命周期不同。
- 实施范围：
  1. 连续滚动模式下，每次 ACTION_POINTER_UP 都先将 downX/downY 设为 event.x/event.y，并将 scrollDownOffsetPx 设为当前 scrollOffsetPx；该重置不依赖被抬起的 pointer 是否为 active。
  2. 保留任务720的 active pointer ID 交接：只有 active pointer 被抬起时，按 lastRemainingPointerIndex 选择后续最后活动触点；未抬起 active pointer 时保持其 ID。
  3. 对齐速度采样生命周期：ACTION_DOWN 初始化/清空 tracker；POINTER_DOWN/POINTER_UP/ACTION_UP 不额外 addMovement、不在 pointer handoff 时清空；连续滚动模式下每个 ACTION_MOVE 都追加 movement（包括 slop 未越过阶段），POINTER_DOWN/POINTER_UP/ACTION_UP 不追加；采样在 slop gate 之前，具体时序由任务724按固定 ScrollPageDelegate 校准。
  4. 保持现有滚动方向/slop gate、滚动偏移公式、fling 参数、单指滚动、横向分页、书签/选择/TTS 和章节进度映射不变。
- 真实调用链：MotionEvent ACTION_DOWN/POINTER_DOWN/POINTER_UP/MOVE/UP → LegadoPageReaderView.onTouchEvent → downX/downY + scrollDownOffsetPx → activeScrollPointerId → ACTION_MOVE findPointerIndex / scrollOffsetPx → VelocityTracker.getYVelocity(activePointerId) → startScrollFling。
- 允许修改文件：`app/src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt`、`app/src/test/java/app/badcat/client/runtime/LegadoPageReaderViewContractTest.kt`；同步文档：`02-READER-INDEX.md`、`docs/LEGADO-CORE-QUICK-START.md`、`docs/project-completion-checklist.md`（只更新代码进度摘要，不写验证结果）。
- 兼容/回归风险：多指抬起时 pointer 0 可能正是被抬起触点；后续活动触点坐标与起点坐标可能不同，这是固定上游可观察行为，不能擅自改成同一触点。VelocityTracker 对不同 pointer ID 保留的历史必须继续可供当前活动触点计算，不能在 handoff 时误清空。不得破坏单指 fling 或把未进入滚动的触摸误判为拖动。
- 必需回归：扩展 ReaderView contract，锁定每次 POINTER_UP 无条件先重设 event.x/event.y 与 offset baseline、active pointer 仅在自身抬起时切换、pointer handoff 不清空/采样 tracker；锁定 ACTION_DOWN 初始化、ACTION_MOVE 的 scrollDragging 采样，以及 POINTER_DOWN/POINTER_UP/ACTION_UP 不追加采样。检查现有 helper 测试覆盖双指/三指每个 liftedIndex。
- 验收/退出：静态审查生产调用链与固定上游方法；新增回归源码必须覆盖 active/non-active pointer 抬起、pointer0 被抬起、多指最后触点被抬起及 velocity tracker 生命周期。测试执行、CI、构建、APK、API28/35 设备验收均不在本任务授权内，维持 NOT RUN。
- 排除：不改变连续滚动 slop/方向门禁、scroll fling 的速度阈值/阻尼、横向分页 centroid/阈值、手势仲裁、旧阅读器主体/WebView fallback；不访问服务器、不修改原始 APK/原始本地数据、不修改 workflow。

## 实施结果（2026-12-27）

- 生产修复：每次连续滚动 POINTER_UP 均先按 pinned ReadView.setStartPoint 的语义将起点重设为 event.x/event.y（pointer 0），并重置 scroll offset baseline；active pointer ID 仍独立按最后剩余触点规则交接。
- 速度生命周期：ACTION_DOWN 初始化空 tracker；POINTER_DOWN/POINTER_UP/ACTION_UP/ACTION_CANCEL 不再追加 movement 或清空 handoff 历史；仅 scrollDragging 的 ACTION_MOVE 采样，不在 pointer handoff 清空其他触点的速度历史；fling velocity 的 pointer ID 与计算时机由任务723按 pinned yVelocity 契约校准。
- 回归源码：更新 POINTER_UP contract，新增 VelocityTracker 采样生命周期 contract。现有双指/三指 helper 测试继续覆盖 lastRemainingPointerIndex。
- 状态：生产与回归源码已同步；本轮未运行 Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：722。

## 后续精确上游校准（任务723）

- 任务723复核 pinned ScrollPageDelegate.onAnimStart 使用 `mVelocity.yVelocity`（默认 pointer ID 0），而不是当前活动 pointer ID；并将 computeCurrentVelocity 固定在每次有效 MOVE 采样后。任务721保留的 MOVE-only movement 生命周期不变，fling velocity 的 pointer 选择/计算时机以任务723为准。

## 任务724后续校准

- 固定 ScrollPageDelegate.onScroll 每次 ACTION_MOVE 均先 addMovement/computeCurrentVelocity，再进行 slop 判断；本地此前仅在 scrollDragging 后采样。任务724已将采样提升到滚动 ACTION_MOVE 分支入口，覆盖越过 slop 前的轨迹。
