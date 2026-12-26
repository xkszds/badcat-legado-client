# 第二类专属编号 619｜书签备份导入导出移出主线程并闭合 Activity 生命周期

- 日期：2026-12-26；基线 main：`023d2b19d5d8659c1c3c218a81e0bb3f45b7dd13`；承接任务 618；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task614–616 的 SAF 书签 JSON/Markdown 导入导出已经形成可用链路，但导入文件读取与 UTF-8/JSON 解析（最多 5 MiB、10,000 条）以及导出时 SharedPreferences 遍历、序列化和 DocumentProvider 写入均直接在 Activity 主线程执行；大备份或慢速云盘/文档提供器会冻结书签管理 UI。
- 修复：统一使用 Activity 私有单线程 Executor 执行导入解析与 JSON/Markdown 导出；通过主线程 Handler 回传结果，只有 Activity 仍有效且 generation 未变化时才显示确认框/Toast。重复文件任务被串行门禁拒绝；Activity 销毁时递增 generation、取消在途 Future 并 shutdownNow，避免后台任务回调访问已销毁 Activity。
- 实际调用链：SAF result → `runBookmarkIoTask` → worker stream/codec 或 prefs/serializer/output stream → main Handler → lifecycle/generation fence → 导入合并确认或成功/失败反馈。导入确认与 SharedPreferences 原子合并仍在主线程执行；书签 key、锚点、数据格式和合并语义不变。
- 回归源码：扩展 `BookmarkActivityImportContractTest` 与 `BookmarkActivityExportContractTest`，锁定 import/export worker、主线程回调、generation/Activity 销毁门禁、Future 取消与 Executor 关闭。
- 固定上游：pinned `AllBookmarkActivity.kt` / `AllBookmarkViewModel.kt` 将文件导出放入 ViewModel 后台 execute；本地保留原生 Activity/SharedPreferences 与版本化 JSON，不复制上游 Room/DAO UI。
- 状态：生产导入/导出调用链及 Activity lifecycle 清理、两份 Activity contract 回归源码、索引/quick-start/任务登记同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：620。
