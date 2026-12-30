# 第二类专属编号 462｜同章节重排版保留待恢复旧书签身份

- 日期：2026-12-24；基线 main `acd88427ff900711bfa5fc15dd59395809e378e7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：461 为旧 scrollY 书签恢复绑定 bookmark key、chapter URL、documentVersion；但同章节 `renderReaderDocument()`（例如 onResume、主题/字体设置重排）会递增 documentVersion。待恢复书签仍保留旧版本号，新的 `onPageFinished` 因身份不匹配丢弃有效 bookmarkTarget 并清空 pending key，导致旧书签无法完成一次性 Canvas 锚点迁移。
- 修复：同章节生成新 legacy document URL 后，若仍有 pending legacy bookmark（scrollY、bookmark key、chapter URL 均存在且 chapter URL 仍匹配），将 pendingBookmarkDocumentVersion 更新为新 documentVersion。跨章节不更新；原 URL、chapter URL 和文档版本门禁仍负责拒绝旧文档回调。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，断言版本更新发生在新 synthetic document URL/version 创建之后，且仅在 pending scroll、bookmark key 和同章节 URL 全部匹配时执行。
- 上游边界：固定上游 `TextChapterLayout.kt` 以 TextChapter/UTF-16 chapterPosition 测量并生成 TextPage；此修复只维持 Badcat Activity 的旧书签恢复生命周期身份，不改变上游分页/测量契约。
- 迁移边界：修复同章节重排版打断旧 scrollY 书签迁移的问题；不代表 DOM 位置依赖已完全退役。首次旧书签锚点采集仍使用兼容 WebView，后续 Canvas 映射恢复；WebView fallback 保留。
- 状态：生产代码与源码契约已更新，静态差异/调用链复核；未获本轮验证授权，Gradle/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。下一条第二类专属编号 463。
