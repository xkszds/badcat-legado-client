# 第二类专属编号 587｜将 Canvas 选中文字保存为可恢复的阅读书签

- 日期：2026-12-26；基线 main：`317e5c82c0f7190bc1d6be2a96fa6d1626d3623c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 586。
- 上游依据：固定 `ReadView.kt` 在选区完成后进入文本操作菜单；`ReadBookActivity.onMenuItemSelected(R.id.menu_bookmark)` 通过当前选区所在页面创建 Bookmark 并交给书签编辑/管理 UI。本地 Canvas 已有不可变 UTF-16 `LegadoPageTextSelection`，Activity 之前只收到 text，导致选区起点丢失。
- 实现：Canvas callback 将完整 `LegadoPageTextSelection` 传给 Activity；选区菜单新增“保存选中文字书签”。沿用现有 `saveChapterBookmark` 与「我的-书签管理」持久化/展示体系，不引入第二套 bookmark DB。Native source position 以选区 layout UTF-16 起点为优先输入，经现有 `LegadoPageReaderProgress.sourcePosition` + sourceLayoutMap 转回原始章节 UTF-16；兼容非选区保存仍使用当前阅读位置。选区原文以 `_selected_text` 元数据存储，并在现有 BookmarkActivity 显示、删除时清理。
- 生命周期/数据：书签身份仍由 sourceId + bookUrl + chapterUrl + chapterIndex 精确构造；位置沿用既有 `_position_utf16`、native page/viewport 字段和恢复路径；selected text 是附加展示元数据，不改变旧书签 key 或旧版数据格式。
- 真实调用链：Canvas `onTextSelection(selection)` → Activity 操作菜单 → `saveChapterBookmark(text, selection.startLayoutUtf16)` → sourceLayoutMap UTF-16 反向映射 → SharedPreferences exact chapter bookmark → BookmarkActivity 读取/显示/删除 → 现有阅读 Activity bookmark restore。
- 回归源码：扩展 `SourceBookActivityNativeBookmarkContractTest`，锁定完整 selection 传递、选区起点优先映射、excerpt 持久化、现有书签管理读取/展示/删除。
- 后续闭环：任务613已按固定上游 BookmarkDialog/Bookmark.kt 的双字段语义，补齐选中文字 excerpt（bookText）与备注（content）的独立编辑、保存和清空；本地仍沿用 Badcat SharedPreferences 书签 owner 与自有管理页，不复制 Room/DataBinding/RecyclerView 整套 UI，也不宣称跨版本 Room entity。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：588。
