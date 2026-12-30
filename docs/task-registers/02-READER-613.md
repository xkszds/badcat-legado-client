# 第二类专属编号 613｜迁移书签摘录与备注双字段编辑

- 日期：2026-12-26；基线 main：`16f12981b84878613de1fb05aebd76675b94685a`；承接任务612/599；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `app/src/main/java/io/legado/app/ui/book/bookmark/BookmarkDialog.kt` 在同一编辑对话框中编辑 `Bookmark.bookText` 与 `Bookmark.content`，并通过 `bookmarkDao.insert(bookmark)` 一起保存；`Bookmark.kt` 将摘录与备注作为两个独立字段。
- 缺口：本地 `BookmarkActivity` 已展示 `_selected_text` 摘录和 `_content` 备注，但管理页操作只有“备注”，只能编辑 `_content`，无法修订或清空保存的摘录；与上游双字段书签编辑能力不等价。
- 修复：将单字段备注编辑升级为多行“编辑书签内容”对话框，分别编辑选中文字摘录与备注；保存时在同一个 SharedPreferences Editor 中原子写入两个字段，空白字段分别删除对应 metadata key；取消不写入。
- 实际调用链：`BookmarkActivity.readBookmarks → bookmark row → showEditBookmarkContent → SharedPreferences(_selected_text/_content) → refresh`；书签打开仍使用原 `EXTRA_BOOKMARK_KEY` 和既有章节身份/UTF-16/page/viewport 恢复链。
- 数据与兼容：不修改 bookmark identity、source UTF-16 起点、native page、viewport anchor、旧 3–7 段 key 解析或普通位置书签；只更新摘录/备注展示 metadata，不写入书源正文或 Legado Room 第二数据源。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest`，锁定双字段编辑入口、分别读取/写入/清空、取消不写入的对话框结构及原 bookmark key 跳转参数。
- 固定上游差异：继续使用 Badcat SharedPreferences 单一书签 owner 和当前管理页，不复制依赖 Room/DataBinding/RecyclerView 的上游整套 UI；仅迁移用户可见的摘录/备注编辑语义。
- 状态：生产 Activity、回归源码、第二类索引、quick-start 与项目进度摘要同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。WebView fallback 保留。
- 下一条第二类专属编号：614。
