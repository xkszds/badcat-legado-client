# 第二类专属编号 621｜书签批量合并写入移出主线程

- 日期：2026-12-26；基线 main：`ff3593bb730a3909e7d9a1097f579734b866f918`；承接任务 619；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务620已把 SAF 文件读取/解析和 JSON/Markdown 导出移至 worker，但复审实际确认回调仍在主线程遍历最多10,000条记录并逐条构造 SharedPreferences Editor；大备份合并仍可能卡顿，形成“文件在后台、数据批量提交在前台”的半闭环。
- 修复：用户确认合并后，将所有书签 key 与附属 metadata 的 Editor 构造、批量 put/remove 和 apply 移入同一串行 worker；写入完成后才通过主线程生命周期/generation fence 刷新列表并显示成功。失败时显示错误，不提前报告成功；原子单 Editor 合并、相同 key 覆盖、无关 key 保留的语义不变。
- 实际调用链：解析完成 → 合并确认 → `runBookmarkIoTask` worker 批量写入 → 主线程回调 → refresh/成功提示；导入数据不再在主线程遍历。
- 回归源码：扩展 `BookmarkActivityImportContractTest`，锁定 merge loop 和 Editor.apply 位于 worker task，刷新只在成功回调执行。
- 状态：生产合并调用链与 Activity contract 回归源码已同步；静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：622。
