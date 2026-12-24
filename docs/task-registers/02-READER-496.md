# 第二类专属编号 496｜朗读进度回调统一切回阅读器主线程

- 日期：2026-12-24；基线 main `07bd54a663ac6554985f9580bf278ba97137bc57`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务修复既有 TTS 服务到 Canvas/WebView 阅读器的进度同步边界，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：`ReadAloudReaderHost` 只明确约束章节加载回调在 reader main thread 交付，没有为 `syncReadAloudProgress()` 声明线程保证；但 Activity 实现直接调用 Canvas View 的 `setReadAloudPosition()`，并更新进度 UI。TTS 服务通过 host registry 同步派发该方法，host 本身却没有线程封送，调用线程一旦不是主线程就会跨线程访问 View；同时，用户已手动翻页/滚动并关闭跟随后，已排队的进度回调也缺少最后一道 follow 状态门禁。
- 修复：`syncReadAloudProgress()` 先将工作投递到 `mainHandler`，在主线程再次检查 Activity 生命周期和 `ReadAloud.followReadAloudPosition`。Canvas 分支在主线程读取同一时刻的 page table/layout map 后更新朗读位置；若 native layout 资料缺失，则清除旧朗读高亮及 pending restore，避免旧状态复活。WebView 分支也从该主线程入口创建 speech generation，再进入既有 DOM 更新路径。
- 调用链：TTS service progress → `ReadAloudReaderHostRegistry.updateProgress()` → host `syncReadAloudProgress()` → `mainHandler.post` → lifecycle/follow fence → Canvas position/highlight 或 WebView DOM highlight。用户手动导航关闭 follow 后，已排队回调在执行前被丢弃。
- 回归源码：新增 `readAloudProgressMarshalsReaderViewUpdatesAndDropsDetachedFollowCallbacks`，锁定 Canvas View 更新和进度 UI 更新均位于主线程 post 内，并要求 follow/lifecycle 门禁及缺失 native map 时清理旧状态。
- 上游/服务对照：核对 `ReadAloudReaderHostRegistry.updateProgress()` 的同步 host dispatch，以及 `ReadAloudPlaybackService` 的 TTS progress 路径；host 接口没有对 progress dispatch 提供主线程契约，因此 UI host 必须自行封送。章节加载回调的既有主线程保证保持不变。
- 验证边界：完成服务→registry→Activity→Canvas/DOM 的静态调用链复核与回归源码审查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 497。
