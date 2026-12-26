# 第二类专属编号 599｜支持多条选中文字书签、精确恢复与备注

- 日期：2026-12-26；基线 main：`92e2aee55f71ea9d70496d908360cb1a8ab05db0`；承接任务 598；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 Legado `BookmarkDialog` 保存选中文本 `bookText` 与用户备注 `content`；`AllBookmarkActivity` 从每条书签恢复指定章节和 chapterPos。
- 缺口：Badcat 书签 key 仅按 source/book/chapter 生成，同一章节保存第二个选区会覆盖第一个；管理页只接受 3–4 段 identity，也未支持备注编辑；打开时仅按当前章节 key 找书签，不能明确恢复某一条选区书签。
- 实现：选区书签使用 source UTF-16 position + SHA-256(selectedText) 生成独立 key，普通“当前位置”书签仍沿用原 chapter key；BookmarkActivity 接受旧 3/4 段及新 7 段 identity，逐条显示 excerpt 和备注，支持添加/编辑/清空备注、单条删除和清空。打开时显式传递 EXTRA_BOOKMARK_KEY，SourceChapterActivity 校验 key 的 source/book/chapter identity 后按该 key 读取原 source UTF-16/page/viewport 元数据。
- 数据兼容：不迁移或删除既有 SharedPreferences key；旧 3/4 段书签解析和打开路径保留；新增选区 key 仍使用 chapter_bookmark_ 前缀，现有清空功能可识别；备注存储于同一 key 的 _content 字段。
- 实际调用链：Canvas selection → saveChapterBookmark → selectionChapterBookmarkKey → SharedPreferences → BookmarkActivity readBookmarks/edit note → explicit EXTRA_BOOKMARK_KEY → jumpToChapterBookmark → sourceLayoutMap/layoutPosition → Canvas restore。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，验证稳定唯一 key 与显式恢复 key；新增 BookmarkActivitySelectionBookmarkContractTest 验证多段 key、excerpt、备注 CRUD 和 manager 跳转参数。
- 状态：生产源码、管理 UI、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：600。
