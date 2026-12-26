# 第二类专属编号 618｜校准全书高亮管理与词典 Markdown 的上游差异记录

- 日期：2026-12-26；基线 main：`df121be9a74c5a039aff6140733fd5e3c28159a7`；承接任务 617；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查一：task589/task603 与 02-READER-INDEX 中仍写“全书高亮管理列表未迁移”，但 task609 已新增生产 `ReaderHighlightActivity`，并在 AndroidManifest 注册；SourceBookActivity 阅读工具 action 15 可实际打开。Activity 读取共享 `ReaderSelectionHighlightStore`，支持跨书/章节搜索、摘录/备注展示、复制、备注编辑、单条删除、清空和按 source/book/chapter/index/UTF-16 位置打开；`ReaderHighlightManagementTest` 覆盖 store/manifest/菜单/Canvas 定位调用链。原边界已过期。
- 审查二：task595/quick-start 仍称 Markwon Markdown、表格与图片长按未迁移，但 task598 已引入 pinned Markwon 4.6.2 core/Glide/HTML/table 渲染，task600 已接入 AsyncDrawableSpan 图片长按 PhotoDialog；该描述已过期。
- 固定上游复核：pinned `DictDialog.kt` 的 `<md>` 分支调用 `TextView.setMarkdown(markwon, markdown, imgOnLongClickListener)`；pinned `ViewExtensions.kt` 的 `setMarkdown` 只登记 AsyncDrawableSpan 图片范围并处理图片长按，未创建 `TextViewTagHandler`。只有非 Markdown HTML 分支创建 `TextViewTagHandler`，并把 button/image onclick 分别交给 `DictRule.buttonClick`。因此“Markdown 自定义按钮回调”不是 pinned 上游支持的能力，不应作为待迁移差异，也不应自行发明 Markdown button 语法。
- 修订：同步修正 task589/603/595/600 的历史边界、第二类索引、quick-start、主登记簿和项目进度摘要；不改生产行为、不删除 WebView fallback，不改变书源规则执行。
- 状态：完成生产 Activity/manifest/菜单/回归源码与 pinned 上游方法调用静态对照；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：619。
