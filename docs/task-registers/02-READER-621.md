# 第二类专属编号 621｜书签管理列表异步加载并分页呈现

- 日期：2026-12-26；基线 main：`4a064286e6773ebe4256b88c01a6f33e4c7ba9bd`；承接任务 620；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务616允许最多10,000条备份导入；虽然任务619/620已将文件 I/O、解析和批量写入移至后台，书签 Activity 的 `refresh()` 仍在主线程遍历/解码全部 SharedPreferences key、排序并为每条记录创建多个 View。导入大备份后刷新会造成 UI 卡顿和瞬时大量 View 分配。
- 修复：书签列表读取、身份 key 解码与排序移至既有单线程 Executor；主线程通过 Handler 与 list-generation fence 接收结果。列表按每页100条呈现，提供上一页/下一页，避免一次创建全部书签卡片；刷新取消旧列表 Future，Activity 销毁时递增 generation 并取消列表任务。
- 实际调用链：onCreate/onResume/导入成功/编辑/删除/清空 → refresh → worker readBookmarks/sort → main Handler generation fence → renderBookmarkList 当前页100条 → 分页导航；导出仍在同一 worker 读取全量书签，不受 UI 当前页限制。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest`，锁定异步读取、回调门禁、每页100条与分页导航。
- 状态：生产列表刷新/呈现调用链与 Activity contract 回归源码已同步；静态源码审查，验证未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：622。
