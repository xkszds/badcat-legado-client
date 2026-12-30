# 第二类专属编号 614｜迁移全书书签 JSON 与 Markdown 导出

- 日期：2026-12-26；基线 main：`97d98a4c83141fa8c2e698a30050d7b8d0a45210`；承接任务613/599；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `AllBookmarkActivity.kt` 提供 JSON/Markdown 两种导出入口；`AllBookmarkViewModel.exportBookmark` 从唯一 bookmark DAO 导出全部 Bookmark JSON，`exportBookmarkMd` 按书名/章节输出摘录与备注。
- 缺口：本地书签管理已经支持跨小说列表、摘录/备注编辑、精确打开和删除，但没有导出入口，用户无法备份或在外部阅读/整理书签。
- 实现：书签管理页新增“导出”，通过 Storage Access Framework 的 `ACTION_CREATE_DOCUMENT` 让用户选择 JSON 或 Markdown 文件；导出全部当前可见的合法书签记录。JSON 使用明确的 `badcat-bookmarks-v1` schema，保留 source/book/chapter identity、摘录、备注、原文 UTF-16 位置、native page、scrollY 与 viewport anchor；Markdown 按小说/章节分组输出选中文字和备注。导出成功/失败均给出反馈。
- 实际调用链：BookmarkActivity header → format chooser → ACTION_CREATE_DOCUMENT → onActivityResult → readBookmarks → ContentResolver.openOutputStream → JSON/Markdown serializer；不触碰源正文或阅读位置。
- 兼容与边界：只增加导出，不覆盖/删除现有书签；不引入额外文件库依赖、不访问服务器；JSON 为 Badcat 明确版本化格式，包含上游字段名映射但不宣称可直接作为 Legado Room 数据库导入。WebView fallback 保留。
- 回归源码：新增 `BookmarkActivityExportContractTest`，锁定 SAF 入口、两种格式分支、JSON anchor metadata、Markdown 摘录/备注和成功/失败反馈。
- 状态：生产 Activity、回归源码、第二类索引、quick-start 与项目进度摘要同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：615。
