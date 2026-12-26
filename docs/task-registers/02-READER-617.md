# 第二类专属编号 617｜删除书签时完整清理作者、摘录与备注元数据

- 日期：2026-12-26；基线 main：`42563e530c9084efbf52aa345498243f73cf6a38`；承接任务 616；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：两条真实删除调用链均只清理部分书签字段。全书书签管理删除遗漏 `chapter_bookmark_author_$raw`；目录章节书签删除除遗漏作者外，还遗漏该书签的 `_selected_text` 摘录和 `_content` 备注。残留 key 会在删除后继续占用 SharedPreferences，并可能在相同稳定 key 再次建立时显示旧作者/摘录/备注。
- 修复：BookmarkActivity 单条删除补齐作者 metadata；SourceBookActivity 章节书签删除补齐作者、选区摘录和备注字段。保留原子 Editor 删除、既有章节索引/原文位置/native page/viewport 清理，不触碰其他书签、阅读进度或正文缓存。全量清空仍按 `chapter_bookmark_` 前缀删除，已覆盖这些 metadata。
- 实际调用链：BookmarkActivity 书签行 → 删除确认 → SharedPreferences Editor；SourceBookActivity 目录章节书签 → 删除确认 → SharedPreferences Editor。两条路径均清理同一 bookmark owner 的全部附属字段。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest` 与 `SourceBookActivityNativeBookmarkContractTest`，分别锁定管理页删除与目录删除的作者/摘录/备注及位置锚点清理。
- 状态：生产删除调用链、回归源码、第二类索引、第二类登记簿和 quick-start 已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：618。
