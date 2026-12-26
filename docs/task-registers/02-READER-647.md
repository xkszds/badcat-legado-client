# 第二类专属编号 647｜校准选区菜单、书签、高亮与替换编辑的历史缺口记录

- 日期：2026-12-26；基线 main：`101ee176f122ee338cfc97dcf7ae50776ef9fdda`；承接任务 646；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查范围：第二类索引、项目完成清单、quick-start，以及任务586/587/589/590/603/610/612/613 的后续闭环记录；对照当前 SourceChapterActivity 生产调用链与已存在的任务记录。
- 发现：历史进度段仍把 TextSelectMenuConfig bar/more、选区书签、手动高亮编辑/管理、ReplaceEditActivity 编辑 UI 标为“尚未迁移”，但后续任务已分别完成 596、587/599/613、601–609、610/612。该过期状态会误导后续工程重复实现，或错误判断阅读器能力缺失。
- 修订：将历史任务的缺口表述改为“当时缺口 + 后续任务闭环”，明确每项能力对应的任务号和当前生产入口；区分已迁移的数据/业务能力与有意保留的 UI 差异。
- 保留的真实差异：高亮编辑保留 Badcat AlertDialog，不复制 Legado BottomSheet/DataBinding/ColorPicker 整套 UI；书签沿用 Badcat SharedPreferences 单一 owner，不复制上游 Room entity；替换规则采用原生 Activity，不复制 Sora CodeEditor，语法高亮/代码补全仍未迁移。以上是明确的实现边界，不伪称像素级等价。
- 生产调用链复核：选区菜单实际调用 ReaderTextSelectMenuConfig.partitionItems；选区书签走 saveChapterBookmark/sourceLayoutMap/BookmarkActivity；高亮样式走 toggleSelectionHighlight/ReaderHighlightMarkup/ReaderHighlightActivity；替换规则走 ReplaceRuleEditorActivity/FileReplaceRuleCatalog/ContentProcessor 当前章节刷新。
- 修改范围：仅同步第二类索引、项目完成清单和 quick-start；不改生产代码、持久化格式、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码/文档静态交叉核对；未运行 Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 `[skip ci]`。
- 下一条第二类专属编号：648。