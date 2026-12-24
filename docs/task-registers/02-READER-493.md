# 第二类专属编号 493｜朗读坐标归一化后统一驱动布局映射与页跟随

- 日期：2026-12-24；基线 main `6d5ca2ed9aaa2e553c5681913f3224ca05510767`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务继续迁移 TTS 位置/高亮/跟随语义，不提前建设平台，不删除 WebView fallback。
- 根因：`setReadAloudPosition()` 将传入 source UTF-16 位置 clamp 到 source map 合法范围后用于 source→layout 映射，但页索引查询仍使用原始未归一化位置。负数或超过 sourceLength 的迟到/异常 TTS 坐标因此可能映射到正文首尾并更新高亮，却因页表收到越界原值而返回 -1，导致阅读位置与高亮位置分离、Canvas 不跟随。
- 修复：先计算唯一的 `boundedSourcePositionUtf16`，source→layout 映射和 `ReadAloudPageOffsetTable.pageIndexForPosition()` 均使用同一归一化坐标；合法范围内的回调行为不变，越界坐标不会再让两条路径采用不同位置。
- 上游对照：固定上游 `TextPage.containPos()` 按页实际章节坐标判断是否命中；页归属和页内位置必须针对同一章节坐标。此处保持 Badcat source-map 的边界兼容策略，但确保布局与页表共用同一坐标。
- 回归源码：新增 `readAloudClampsOneSourcePositionForBothLayoutAndPageLookup`，锁定单一归一化值同时传入映射和页表，并拒绝页表继续使用原始参数；未运行测试。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 494。
