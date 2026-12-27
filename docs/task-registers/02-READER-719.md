# 第二类专属编号 719｜迁移横向翻页的上游滑动阈值与起点重置

- 日期：2026-12-27；基线 main：ae2455bfa5af6604117e65f75ce47d767a5b25f2；承接任务718；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧阅读器依据：固定上游 `HorizontalPageDelegate.onScroll()` 将焦点相对起点的 dx/dy 转为整数，按 `dx² + dy² > pageSlopSquare2` 判断拖动开始；方向仅由 dx 正负决定。首次越过阈值后，调用 `ReadView.setStartPoint(focusX, focusY, false)`，把当前焦点重设为翻页起点，再更新触点。
- 当前缺口：Canvas 横向 cover/slide/simulation 使用固定 48dp/24dp 横向阈值，并额外要求横向位移大于纵向位移的 1.2 倍；这与上游可配置的平方距离阈值不同。首次开始拖动时 Canvas 继续以 ACTION_DOWN 坐标为起点，第一帧会直接产生偏移，而旧阅读器会先重设焦点起点。
- 修复：新增纯 JVM `LegadoPageHorizontalDragGesture`，以 Long 安全计算整数 dx/dy 的平方和，严格采用大于阈值语义，并按 dx 正负映射 PREV/NEXT。AppConfig 接通既有 `PreferKey.pageTouchSlop`；配置值大于零时沿用配置像素阈值，零/未配置时回退 Android scaledTouchSlop。Canvas 横向三种动画共用该 gate，首次越阈时将 downX/downY 重设为多指焦点、偏移归零，并以该焦点初始化仿真角点；后续反向切页继续使用任务718的 centroid。
- 真实调用链：MotionEvent.ACTION_MOVE → horizontalPageFocus centroid → AppConfig.pageTouchSlop / ViewConfiguration scaledTouchSlop → Euclidean slop helper → direction/page bounds → downX/downY reset → page image request / simulation geometry → ACTION_UP existing commit/animation → Activity onPageChanged / progress persistence。
- 回归源码：新增 `LegadoPageHorizontalDragGestureTest` 覆盖严格边界、斜向位移、横/纵位移和方向；扩展 ReaderView contract 锁定配置阈值、移除旧固定横向角门禁、焦点起点重置，并同步修正任务717 contract 对任务718 centroid 接线的过期断言。
- 边界：只迁移固定上游横向翻页的 drag-start 判定与首次起点重置；不改变连续滚动 pointer lifecycle、pull-bookmark、文本选择、ACTION_UP 点击、翻页提交阈值和章节导航。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码、JVM 回归源码、第二类索引、quick-start、完成清单代码进度摘要和本任务登记已同步；完成固定上游与 Canvas 真实触摸路径静态复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未写入验证结论。
- 下一条第二类专属编号：720。
