# 第二类专属编号 718｜迁移横向翻页的多指焦点跟踪

- 日期：2026-12-27；基线 main：c19e225eafdc2974204e2799e05f2acbf930e149；承接任务717；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧阅读器依据：固定上游 `HorizontalPageDelegate.onScroll()` 对所有活动触点计算 focusX/focusY；收到 POINTER_UP 时排除即将抬起的 actionIndex，再以剩余触点平均值计算焦点。拖动起点、方向切换和触摸点均使用该焦点。
- 当前缺口：Canvas 横向 cover/slide/simulation 分支使用 `event.x/event.y`，只读取默认 pointer 0；多指时第二触点移动不参与焦点，pointer 0 抬起/主指切换会造成拖动坐标与旧阅读器不一致。连续滚动分支已有独立 active pointer/VelocityTracker 处理，不应被横向修复改写。
- 修复：增加 `horizontalPageFocus(MotionEvent)`，按上游方式累加所有活动触点坐标；若事件为 POINTER_UP，排除 actionIndex，并以剩余触点数求平均。横向页面拖动的 dx/dy、反向切页重设触点、simulation 当前触点/角点更新统一使用 centroid；连续滚动、选择/书签手势和 ACTION_UP 点击语义不变。
- 真实调用链：MotionEvent.ACTION_MOVE → horizontalPageFocus 聚合活动指针 → Canvas 横向拖动方向/偏移与 simulation 几何 → 任务717反向切页 helper → ACTION_UP 既有 commit threshold/动画 → setPage → Activity onPageChanged/进度持久化。
- 回归源码：扩展 ReaderView JVM contract，锁定 ACTION_POINTER_UP 排除 actionIndex、其余指针平均、横向拖动与反向 helper 使用 focusX/focusY、simulation 使用 centroid。未运行测试。
- 边界：只迁移固定上游 HorizontalPageDelegate 的多指焦点算法；不改 continuous-scroll pointer lifecycle、tap zone、pull-bookmark、selection、动画阈值和章节导航。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码、JVM contract、第二类索引、quick-start 和完成清单代码进度摘要已同步；完成固定上游及本地触摸路径静态复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未写入验证结论。
- 下一条第二类专属编号：719。

---

