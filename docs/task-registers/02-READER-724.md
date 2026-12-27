# 第二类专属编号 724｜将连续滚动速度采样前移至滑动阈值判断之前

- 日期：2026-12-27；起始 main HEAD：`f61f17cbfc9f0ed1ac2d5099f950381bbffe2416`；承接任务723；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与回归源码已更新，静态复核完成；验证未运行。唯一归属：第二类原生阅读器。
- 上游依据：固定 `ScrollPageDelegate.onScroll(event)` 每次 ACTION_MOVE 一进入函数即 `mVelocity.addMovement(event)`、`computeCurrentVelocity(velocityDuration)`，之后才读取触点、判断 `isMoved/slopSquare`。首次超过 slop 之前的 MOVE 同样进入速度历史。
- 当前缺口：任务723已把 computeCurrentVelocity 放在 addMovement 后，但两者仍位于本地 `if (scrollDragging)` 内；本地只采样越过 slop 的 MOVE，丢失阈值之前的有效速度轨迹。
- 修复：将 addMovement 与 computeCurrentVelocity(1000) 提升到连续滚动 ACTION_MOVE 分支入口，先于 pointer lookup 和 Euclidean slop gate；从 scrollDragging 分支移除重复采样。
- 真实调用链：ACTION_MOVE → addMovement → computeCurrentVelocity(1000) → active pointer coordinate lookup → LegadoPageTouchSlop → 首次 drag start / scroll offset → ACTION_UP/CANCEL 默认 yVelocity → startScrollFling。
- 回归源码：更新 ReaderView contract，锁定 MOVE 采样/速度计算早于 pointer lookup 和 slop gate，并确认 scrollDragging 内不重复采样；保留 ACTION_DOWN tracker 初始化、POINTER_DOWN/UP 无额外采样、UP/CANCEL 不追加采样/重新计算及默认 yVelocity。
- 兼容/回归风险：采样历史包含手指尚未越过 slop 的移动，可能改变快速斜向/轻微预移动后正式滚动的 fling 速度；这是 pinned 上游语义。pointer ID handoff、滚动偏移公式、fling bounds、进度映射不改。
- 验收/退出：静态复核固定 ScrollPageDelegate 与本地 ACTION_MOVE 调用顺序；Gradle/JUnit/Instrumentation/CI/构建/APK/API28/35 均未运行，维持 NOT RUN。
- 排除：不改变任务720–723的指针身份/起点/slop/速度 pointer ID 0 契约，不调整 Scroller 边界和滚动几何，不删除旧阅读器主体/WebView fallback，不访问服务器、不修改原始 APK/数据、不修改 workflow。
- 下一条第二类专属编号：725。

## 后续语义纠正（任务725）

- 任务725复核普通阅读首次越阈 MOVE 的 `isMoved` 状态：pinned 在本次 MOVE 不调用 setTouchPoint，而是直接 setStartPoint；Canvas 因而不应将该 MOVE 的 delta 计入 scrollOffset。已修正并扩展 ReaderView contract。
