# 第二类专属编号 558｜迁移九宫格正文替换规则开关

- 日期：2026-12-25；基线 main：`5fc58dc18a5923ff09aef838fbf7b77bd35e1f83`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 557。
- 旧阅读器能力：pinned ReadView 九宫格 action 9 调用 ReadBookActivity.changeReplaceRuleState，切换当前 Book 的 useReplaceRule 后刷新正文。
- 缺口：Canvas 九宫格 action 9 之前显示未迁移；虽然 Legado Book.ReadConfig.useReplaceRule、ContentProcessor 与 DAO 都已存在，但 Activity 没有切换和重新处理当前正文的调用链。
- 修复：新增 toggleReplaceRuleState()，通过 appDb.bookDao.getBook(bookUrl) 读取持久化 Book，取反 getUseReplaceRule()，setUseReplaceRule(enabled)，bookDao.update(book)，再调用 ContentProcessor.get(book).upReplaceRules()。刷新异常时回滚 Book 的开关值并重新持久化，避免 UI 显示成功但规则 cache 未刷新。
- 正文闭环：loadChapterAt 增加 forceReload 参数；默认仍保持相同章节短路，action 9 传 forceReload=true 后重新走 engine.chapterContent → LegadoBookContentProcessor → 当前 Canvas layout，确保新开关真正作用于正在阅读的章节，而不是只更新数据库。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest 锁定 action9 → Book DAO → ReadConfig → ContentProcessor refresh → forced same-chapter reload。
- 仍未迁移：action 8 正文编辑、action 11 本书内搜索、action 12 同步进度；继续标记未迁移，不误路由到其他功能。
- 验证：仅静态源码与实际 content processor 调用链审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 边界：此任务仅补齐替换规则开关，旧阅读器主体/WebView fallback 仍不得删除。下一条第二类专属编号 559。
