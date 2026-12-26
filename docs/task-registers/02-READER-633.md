# 第二类专属编号 633｜原子化 WebView JavaScript lease 获取与恢复

- 日期：2026-12-26；基线 main：`78d2985375e5f50ed7aac86593ce0774c9e60ef5`；承接任务 632；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务631的 lease 计数在同步区内更新，但最后一个请求释放 lease 后，原始 JavaScript 设置在锁外恢复。若另一个线程恰在恢复写入前申请新 lease，它会把旧 lease 临时开启的 `true` 错记为新基线；旧恢复随后关闭 JS，新请求完成时又可能恢复为 `true`，导致 WebView 的 JavaScript 状态泄漏。
- 修复：将基线快照、引用计数、启用、最后释放恢复和导航失效恢复统一放入同一把锁；每个 evaluate callback 的一次性完成标记也在该锁下更新。新 lease 只能在旧基线完成恢复后读取设置，旧 generation 的迟到 callback 仍不能修改新文档设置。同步启用失败会释放本次计数并尝试恢复原始设置。
- 实际调用链：SourceChapterActivity / BadcatWebViewPurificationAdapter → LegacyReaderWebViewHost.evaluateJavascript → ScopedWebViewJavascriptExecutor.evaluate；不改变 DOM 脚本、净化脚本、source/document URL fence 或 WebView fallback 路由。
- 回归源码：新增并发竞态回归，使用 latch 暂停最后一个 lease 的恢复，同时让第二个线程申请 lease；断言第二个请求不能在恢复完成前读取临时设置，完成后仍恢复最初关闭状态。保留临时启用/恢复、重叠请求、导航迟到回调、同步执行异常及原本开启状态测试。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 先调用 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView.updateScrollReadPosition()` 以当前可见页的章节位置为准；`Bookmark.chapterPos` 是持久化章节位置，`BookmarkDialog` 更新同一 Bookmark 后写入 DAO。本任务不改变这些位置/书签数据契约，只修复 Badcat WebView 内部 DOM 执行器的生命周期同步。
- 状态：生产执行器和并发回归源码已修改；完成源码级控制流/锁范围/Activity evaluator 接线静态审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。旧 WebView fallback 保留。
- 下一条第二类专属编号：634。
