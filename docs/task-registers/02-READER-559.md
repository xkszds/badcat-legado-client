# 第二类专属编号 559｜迁移本机章节正文编辑与恢复

- 日期：2026-12-25；基线 main：`51c2a56488efd9310082d5d1edbdfb70967d400f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 558。
- 旧阅读器能力：pinned ReadView action 8 打开 ContentEditDialog，允许用户编辑当前章节正文。
- 约束：新阅读器使用独立 ReadingEngine/Canvas，不持有旧 ReadBook global session，不能将旧 ContentEditDialog 直接接到错误的全局 Book/ChapterProvider。不能修改原始书源正文或覆盖原始章节缓存。
- 修复：新增本机章节正文 override。key 由 sourceId/bookUrl/chapterUrl/chapterIndex 稳定身份构成；编辑 dialog 保存/恢复本机 override。加载链在 engine.chapterContent 成功后调用 applyChapterContentOverride，再生成 highlight markup 和 renderChapter；覆盖时同步 ProcessedBookContent.textList，清空 imageAnchors/nextPageUrls 避免原文图片/分页坐标与编辑后文本错配。
- 实际接线：九宫格 action 8 → showChapterContentEditDialog；保存后立即构造 ChapterContent 并 renderChapter 到 Canvas；恢复原文删除 override 并调用 loadChapterAt(currentIndex, forceReload=true)，重新执行 engine → content processor → Canvas layout。编辑只保存在应用本地 SharedPreferences，不写回原始书源数据/缓存。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest 锁定 action8、稳定 override key、加载时覆盖、图片/分页锚点失效保护和恢复重载。
- 仍未迁移：action 11 本书内搜索、action 12 进度同步。
- 验证：仅静态源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 边界：此任务实现本机正文编辑而非原始 source data mutation；旧阅读器主体/WebView fallback 仍不得删除。下一条第二类专属编号 560。
