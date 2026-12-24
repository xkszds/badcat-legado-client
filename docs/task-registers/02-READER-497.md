# 第二类专属编号 497｜朗读进度回调携带章节身份并拒绝跨章节迟到更新

- 日期：2026-12-24；基线 main `a95c870c1d412242aa4843c4509d46d673b9224d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务继续迁移 TTS 进度到可见阅读器的状态一致性，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：Task496 已将 host progress callback 切回主线程，但接口只传 UTF-16 位置。服务端的 `ReadAloudReaderSession` 实际持有当前章节快照，`ReadAloudReaderHostRegistry.updateProgress()` 在更新进度后仍只向 Activity 传位置。若旧章节进度已进入主线程队列、而阅读器先切到下一章，执行时会读取新章节的 page table/layout map，却把旧章节坐标写入新章节的 Canvas/WebView 高亮与进度状态。
- 修复：扩展 host progress 契约，将 session 当前快照中的 `chapterUrl` 和 `chapterIndex` 与 UTF-16 位置一起传递；registry 只在快照存在时派发。Activity 在主线程执行时同时校验章节 URL 与索引，任一身份不匹配即丢弃迟到回调。该身份来自同一 session snapshot，而不是在回调排队后重新读取可变 Activity 字段。
- 调用链：TTS service → `ReadAloudReaderSession.updateProgress()` → session current snapshot → `ReadAloudReaderHostRegistry.updateProgress()` → `syncReadAloudProgress(position, chapterUrl, chapterIndex)` → mainHandler → lifecycle/chapter/follow fence → Canvas 或 WebView。
- 回归源码：扩展 Activity contract，锁定主线程 post 内的双重章节身份门禁；扩展 `ReadAloudReaderHostTest`，锁定 registry 从 session snapshot 转发精确 chapter URL/index，而非只转发位置。测试源码已更新，未执行。
- 上游/服务对照：固定上游 TTS service 的章节播放进度以 UTF-16 章节位置推进；Badcat host bridge 的 session 层已有章节 URL/index 快照。修复在桥接边界保留身份，不改变上游朗读坐标、TTS 分段或章节加载行为。
- 验证边界：完成 host → registry → session → Activity 的静态调用链复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 498。
