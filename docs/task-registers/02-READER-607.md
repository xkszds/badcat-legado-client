# 第二类专属编号 607｜补齐 Canvas 高亮快捷操作菜单

- 日期：2026-12-26；基线 main：`762b139be50d4852c895566496c890785df2273f`；承接任务 606；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `HighlightNoteDialog.kt` 支持查看摘录、编辑备注和删除；阅读页点击高亮后进入高亮操作流程。
- 现状：任务605已把手动 selection identity 从 ReaderHighlightMarkup 传到 Canvas hitTest，点击高亮可重新打开样式/备注编辑器；任务606补齐 isSelection mapper 契约，但点击仍直接进入编辑器，没有复制、分享和快速删除入口。
- 实现：点击高亮先显示快捷菜单：编辑样式/备注、复制摘录、分享摘录、删除高亮；编辑仍复用现有 toggleSelectionHighlight，复制/分享使用当前 selection.text；删除按 source UTF-16 精确匹配 selection range，并在写入前校验 chapterUrl/chapterIndex/chapterText，防止切章误删。
- 实际调用链：Canvas hitTest → onHighlightClick → LegadoPageTextSelection.fromRange → showNativeHighlightActionMenu → edit/copy/share/delete → SharedPreferences exact range → refreshHighlightMarkup。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，锁定点击回调、四项菜单、编辑复用、精确删除和章节 identity guard；保留 LegadoPageReaderViewContractTest 对自动规则高亮过滤与 HTML 链接优先的检查。
- 状态：生产调用链、快捷操作与文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：608。
