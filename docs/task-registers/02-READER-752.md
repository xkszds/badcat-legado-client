# 第二类专属编号 752｜统一自动翻页与阅读锁屏的常亮状态所有权

- 日期：2026-12-28；基线 main：`ba686b5981dab94f91d0f33850b68ad5e9a1baaf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：Canvas 已迁移自动翻页和阅读锁屏时长，但两者分别直接操作 `FLAG_KEEP_SCREEN_ON`。自动翻页开始前遗留的阅读锁定时器仍可在运行中清除常亮标志；自动翻页停止回调也直接清除标志，覆盖用户配置的阅读锁屏时长。
- 修复：`scheduleReadingLock()` 统一决定窗口常亮状态。自动翻页运行时拥有优先权，调度时取消普通锁屏定时器并保持常亮；定时回调触发时再次检查自动翻页状态，避免过期回调关闭屏幕。自动翻页停止后重新应用用户配置的锁屏时长，而不是直接清除标志。
- 生命周期：Activity 销毁时先通知 ReaderView 停止自动翻页，再次清理停止回调可能恢复的锁屏定时器，最后清除窗口常亮标志；已销毁/正在结束的 Activity 不再重新排定计时。
- 真实调用链：阅读设置 `KEY_LOCK_MINUTES` → `scheduleReadingLock()`；自动翻页 start/stop → 同一调度入口；触摸/按键交互 → `onUserInteraction()/onKeyDown()` → 同一调度入口。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，覆盖自动翻页优先级、延时回调二次检查、停止后恢复阅读锁定、自动翻页启动收口和 Activity 销毁后的最终清理。
- 固定上游：pinned `ReadView.kt` 在触摸 DOWN/UP 和内容更新时请求重置息屏计时；pinned `ReadBookActivity.kt` 在自动翻页期间将 screen timeout 设为无限，停止后恢复用户设置。本地保持 Badcat 阅读设置 UI 与偏好 owner，不引入第二套偏好。
- 状态：生产调用链与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。未访问服务器、未修改 workflow、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号 753。
