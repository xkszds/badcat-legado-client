# 第二类专属编号 585｜迁移 Canvas 正文选中文字操作菜单

- 日期：2026-12-26；基线 main：`dd6c673b86dcac52e33a87b0578a4c11e5d58fbf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 584。
- 功能缺口：Canvas 的长按/拖动选区已能产出原文 selection，但 Activity 仅弹出“已选中文字 + 复制”，未接入阅读时常用的本书内搜索和系统分享；用户不能把选区直接作为全文搜索词，也不能从系统分享面板发送选中文字。
- 固定上游依据：pinned `ReadView.kt` 在选区结束后调用 `showTextActionMenu()`；`ReadBookActivity.onMenuItemSelected` 将 `menu_search_content` 绑定到当前选中文字并打开搜索，将 `menu_share_str` 交给系统分享动作。原版还提供替换、书签、高亮、朗读、词典、浏览器及外部 ProcessText 等选项，本任务只迁移当前新宿主已有稳定能力可安全闭环的复制/本书内搜索/分享，不伪报其余选项已迁移。
- 迁移实现：Canvas `onTextSelection` 接入独立 `showNativeTextSelectionActions`；选区保留原始首尾字符，仅拒绝全空白内容，菜单提供复制、本书内搜索、分享。搜索操作将选中文字作为初始 query 传入现有 `showChapterContentSearchDialog`，保留既有全书/向上/向下范围、替换净化和正则选项；用户仍可编辑 query。分享通过 ACTION_SEND + text/plain + chooser，不直接向外部应用发送或泄露未选择内容。
- 真实调用链：`LegadoPageReaderView` selection callback → `SourceChapterActivity.showNativeTextSelectionActions` → (copy clipboard / `showChapterContentSearchDialog(text)` / Android ACTION_SEND chooser)；搜索继续进入现有 `startReaderContentSearch` 与 Canvas/WebView 双 renderer 定位链。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定 Canvas selection callback、三项菜单、复制 payload、搜索初始 query 可编辑、分享 Intent 与 chooser。
- 边界：不修改 selection UTF-16 范围/拖动手势/Canvas 绘制，不改变旧 WebView fallback；替换、选区书签、高亮创建/样式/笔记、朗读/从此处朗读、词典、浏览器和 ProcessText 仍需逐项迁移。旧阅读器主体与 WebView fallback 保留。
- 状态：生产调用链、固定上游菜单语义和回归源码完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。使用 `[skip ci]`。
- 下一条第二类专属编号：586。
