# 第二类专属编号 563｜修复本书内向上搜索的跨章结果顺序

- 日期：2026-12-25；基线 main：`ae5c6b647b5b7485bbbec83c3d634e622802e595`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560/562。
- 根因：旧阅读器在 UP 范围中先将章节列表逆序，再由 `selectContentSearchResults` 对每章命中列表逆序。新阅读器只对当前章节使用 UP scope；前序章节被改为 ALL，导致跨章结果虽然章节顺序正确，但每章内部仍按正序排列，与固定上游行为不一致。
- 修复：将“是否按向上搜索逆序输出”从命中范围过滤 scope 中独立为 `reverseResults`。当前章节继续按 anchorPosition 过滤并逆序；向上搜索中的其他章节仍扫描全部命中，但同样逆序；向下与全书顺序不变。原始 matchOrdinal 保持不变，WebView fallback 可继续用它定位原文匹配。
- 回归源码：新增 ReaderContentSearchTest 覆盖无方向锚点的前序章节命中逆序及 ordinal 稳定；扩展 SourceChapterContentSearchContractTest 锁定 Activity 按整个搜索范围传入 reverseResults。
- 固定上游：pinned `SearchContentViewModel.searchChapter` 对每章统一调用 `selectContentSearchResults(..., options.scope, anchorPosition)`；pinned `selectContentSearchResults` 在 UP 时无条件反转每章结果。未修改上游。
- 边界：仅校准本书内搜索结果顺序；不接入全局书源搜索，不改变搜索范围、正则、替换净化、缓存扫描或 Canvas 定位；WebView fallback、旧阅读器主体及历史兼容保留。
- 验证：完成固定上游源码对照、生产调用链与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：564。
