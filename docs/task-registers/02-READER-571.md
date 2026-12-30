# 第二类专属编号 571｜补齐 Canvas 阅读器触摸阈值的 Android 类型导入

- 日期：2026-12-26；基线 main：`1065357758b5167ca8a05ae2be1e50202e016c00`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 570。
- 根因：`LegadoPageReaderView` 的真实生产字段 `pullBookmarkTouchSlop` 调用 `ViewConfiguration.get(context).scaledTouchSlop`，但文件 import 区没有导入 Android 的 `android.view.ViewConfiguration`，导致该类型无法解析；同一 import 区还重复导入了 `ReadBookConfig`。
- 修复：为阅读 View 显式导入 `android.view.ViewConfiguration`，删除重复的 `ReadBookConfig` import；在既有 `LegadoPageReaderViewContractTest` 增加源码契约，防止该 Android 类型导入再次遗漏。
- 调用链：Canvas 阅读 View 初始化 pull-to-toggle-bookmark 手势阈值 → `ViewConfiguration.get(context).scaledTouchSlop` → `LegadoPagePullBookmarkGesture.resolveDistance`。修复只恢复 Android framework 类型解析，不改变手势阈值、用户偏好或上游 Legado 手势语义。
- 固定上游：固定版本仍为 `330e606c4d57e08adc056ff8ab7a4132c784da9`；另核对 pinned `AutoPager.kt` 的 pause/resume 调度实现，确认本任务不触碰上游自动翻页语义。该缺口属于 Badcat Canvas 文件自身 Android import，不修改上游。
- 范围：1 个生产文件、1 个既有 contract 测试、第二类索引、快速状态和本任务登记；不删除旧阅读器主体，不改变 WebView fallback。
- 状态：完成源码静态核对与变更后文本复查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：572。

---

