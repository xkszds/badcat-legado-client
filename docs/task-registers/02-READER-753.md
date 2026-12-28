# 第二类专属编号 753｜迁移 Canvas 文本选区拖动放大镜

- 日期：2026-12-28；基线 main：`43360bd617e3290781a8701f0e5678400e77da92`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：pinned Legado `ReadView` 在拖动选区起点/终点手柄时通过 API 28 `Magnifier` 放大手指下方正文；新 Canvas 虽已迁移长按选区、双手柄绘制与 UTF-16 范围更新，但拖动时没有放大镜，精细选字体验不等价。
- 修复：Canvas View 持有惰性创建的 `android.widget.Magnifier`；仅在拖动已有选区手柄时按当前 View 局部触点坐标更新放大镜，不改变 measured column 命中、selection anchor 或 UTF-16 range。
- 生命周期：新触摸、多指触摸、抬起、取消、View detach、reader host destroy 和 View 被禁用时均 dismiss；API 28 以下安全跳过（项目 min API 28）。
- 真实调用链：Canvas `ACTION_MOVE` → active START/END handle → `extendSelectionHandle()` → `showTextMagnifier()`；所有终止/取消入口统一 `dismissTextMagnifier()`。
- 固定上游：pinned `ReadView.kt` 的 `selectMoveAtRaw()` 在更新 start/end handle 后调用 `SelectionMagnifierApi28.show(x,y)`，并在 ACTION_UP、取消手势和 onDestroy 时 dismiss；本地复用平台 Magnifier，不引入额外 overlay 或第二套选区状态。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定手柄拖动显示、ACTION_UP/CANCEL、detach 和 host destroy 清理路径。静态源码审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号 754。
