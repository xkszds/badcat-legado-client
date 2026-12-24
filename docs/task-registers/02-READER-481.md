# 第二类专属编号 481｜清除 TalkBack 排序 contract 中残留的旧实现断言

- 日期：2026-12-24；基线 main `797495628febc365ba8d6bd82131ff2ebed5b30a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与路线：复核 `AGENTS.md`、五大类边界、第二类必读路线、第二类索引、quick-start、总完成清单状态摘要、Task480 和 pinned `TextChapterLayout.kt`。仍处于旧 Badcat 阅读器功能迁移；不建设多阅读器平台空壳或新 UI，不删除 WebView fallback。
- 根因：Task480 已将生产目标排序改为 `LegadoPageAccessibilityOrder.Key(sortPositionUtf16, identity)`，并修正了旧的 `identityFor` contract，但同一个 `talkBackVirtualChildrenUseSemanticChapterScopedIdsAndKeepChapterOrder` 测试方法还残留 `assertTrue(source.contains("return result.sortedBy { it.sortPositionUtf16 }"))`。该字符串在生产源码中已不存在，因此该 reader contract 一旦运行必然失败；Task480 的新增排序断言没有删除这条旧断言，静态核对只验证新断言存在而漏检旧断言。
- 上游/模型依据：固定上游 `TextChapterLayout.kt` 逐页发布 `TextPage`，完成行位置更新后再发布 page；本地 `LegadoPageTextChapter` 冻结 page/line/column 图。Task480 的排序 key 与 immutable occurrence 生产实现仍符合该章节坐标契约。本任务不改上游分页或生产行为。
- 修复：移除过期的单字段 `sortedBy` 断言，改为精确断言生产使用 `LegadoPageAccessibilityOrder.Key(it.sortPositionUtf16, it.identity)`，并增加反向断言，禁止旧排序表达式重新出现。
- 回归：更新现有 `LegadoPageReaderViewContractTest.talkBackVirtualChildrenUseSemanticChapterScopedIdsAndKeepChapterOrder`，锁定新排序生产接线并明确拒绝旧实现；不新增与生产无关的 helper/空壳测试。
- 状态：修正 reader contract；同步第二类索引、quick-start 和本任务登记。仅静态源码核对，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未修改原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 482。
