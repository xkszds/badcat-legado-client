# 第二类专属编号 726｜新触摸开始时中止仍在运行的连续滚动惯性

- 日期：2026-12-28；起始 main HEAD：`064bd51942039969b113a5b7f7846d5b1d437dee`；承接任务725；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务状态：生产代码与 ReaderView contract 回归源码已更新；唯一归属：第二类原生阅读器。
- 上游依据：固定 `ScrollPageDelegate.onTouch(ACTION_DOWN)` 调用 `abortAnim()`；其 `abortAnim()` 会将移动/运行状态复位，并在 Scroller 尚未结束时调用 `abortAnimation()`，确保新触摸接管当前阅读位置。
- 当前缺口：Canvas 的 ACTION_DOWN 只调用 `cancelPageTurn()`，该方法仅处理横向翻页 animator；没有终止 `scrollScroller`。若连续滚动惯性尚未结束就按下屏幕，旧 fling 仍会在后续 `computeScroll()` 中持续写入 `scrollOffsetPx`，与新手势的 offset baseline/拖动更新竞争，造成手指已接管但内容仍被旧惯性带动。
- 修复：连续滚动模式收到新 ACTION_DOWN 时，先对 `scrollScroller` 调用 `forceFinished(true)` 并清除旧 `scrollDragging` 状态，再初始化新触点与 VelocityTracker；不改变当前已呈现的 `scrollOffsetPx`，新手势从当前视觉位置接管。
- 真实调用链：ACTION_DOWN → stop previous scroll fling → reset drag state → capture pointer 0 / offset baseline → MOVE velocity sampling + slop gate → new drag offset → UP/CANCEL fling。
- 回归源码：新增 ReaderView contract，锁定连续滚动 ACTION_DOWN 在新 VelocityTracker 初始化前中止 Scroller，并复位旧 dragging 状态。
- 边界：仅处理新触摸接管连续滚动惯性的生命周期；不改变 MOVE 采样、pointer handoff、slop、fling velocity、滚动边界/几何、阅读进度与横向翻页；旧阅读器主体和 WebView fallback 保留。
- 验收：本任务只更新生产源码、回归源码和项目状态文档；未启动 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK，不访问服务器，不修改原始 APK/原始数据或 workflow。
- 下一条第二类专属编号：727。
