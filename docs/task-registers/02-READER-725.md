# 第二类专属编号 725｜修正连续滚动首次越过 slop 时的首帧偏移语义

- 日期：2026-12-27；起始 main HEAD：`32af7043cb1e5d9e8c69eb5eeb114c44599ca003`；承接任务724；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与回归源码已更新，静态复核完成；验证未运行。唯一归属：第二类原生阅读器。
- 上游依据：固定 `ScrollPageDelegate.onScroll(event)` 先在 `if (isMoved || readView.isLongScreenShot())` 内调用 setTouchPoint；普通阅读首次 slop-crossing MOVE 进入时 isMoved 仍为 false，因此不调用 setTouchPoint。随后检测 slop，首次越阈只 markReadPositionChanged 并 setStartPoint(event.x,event.y,false)。后续 MOVE 才进入 setTouchPoint/curPage.scroll。
- 当前缺口：任务722曾把首次越阈 MOVE 的 `scrollDownOffsetPx - dy` 立即应用到 Canvas scrollOffsetPx，再重设起点；这与 pinned 普通阅读调用顺序不符，会把 slop threshold 之前的位移额外计入内容滚动。
- 修复：首次 startsScrollDragging 时只将 downX/downY 设为 event.x/event.y（pointer 0），并将 scrollDownOffsetPx 设为当前 scrollOffsetPx；仅在后续 MOVE（scrollDragging 已成立且 startsScrollDragging=false）更新 scrollOffsetPx。
- 真实调用链：ACTION_MOVE → MOVE velocity sample（任务724）→ active pointer delta/slop → 首次越阈设置 scrollDragging + origin reset（不改 offset）→ 后续 MOVE 计算增量 offset → page index/progress/image update。
- 回归源码：更新 ReaderView contract，锁定首次 origin reset 先于 scrollOffset clamp 更新，并锁定 offset 更新仅位于 startsScrollDragging 的 else 分支；共享 Euclidean slop 与速度采样先后契约保持。
- 兼容/回归风险：滚动开始时视觉内容不再因 threshold-crossing delta 突然跳动；首次有效滚动发生在下一次 MOVE。任务724每个 MOVE 仍在 slop 前采样，fling velocity 历史不受影响。
- 验收/退出：静态复核 pinned ScrollPageDelegate 的 setTouchPoint/isMoved/setStartPoint 顺序与 Canvas 实际 offset 路径；Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 均未运行，维持 NOT RUN。
- 排除：不改变任务720–724 pointer ID handoff、pointer 0 起点重置、Euclidean slop、VelocityTracker 默认 yVelocity、Scroller bounds、滚动几何、进度映射；旧阅读器主体/WebView fallback 保留。不访问服务器、不修改原始 APK/数据、不修改 workflow。
- 下一条第二类专属编号：726。
