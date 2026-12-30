# 第二类专属编号 494｜修复朗读 latest-wins 回归契约中的过期断言

- 日期：2026-12-24；基线 main `3fb04fcd94ee196f8965fd7592c4fcab16cb6af4`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务只修复第二类朗读位置回归契约，不提前建设平台，不删除 WebView fallback。
- 根因：Task493 将页表查询改为使用 `boundedSourcePositionUtf16`，Task492 又将 source-map miss 从简写 Elvis return 改为 `?: run { clearReadAloudPosition(); return }`。但 Task491 的旧 contract 仍硬编码检查 `pageIndexForPosition(sourcePositionUtf16)` 和 `) ?: return`。该测试已与当前正确生产实现脱节：第一项要求恢复 Task493 刚修复的坐标不一致，第二项因控制流改写而找不到 guard，静态源码断言会失败/阻断真实回归验证。
- 修复：重写 `newerUnmappableReadAloudPositionCancelsAnOlderDeferredRestore`，检查 pending 清理先于 source-map 映射；显式检查 `) ?: run {` 分支在映射之后；确认该分支先清除朗读高亮再 return；并确认页表在清理门禁之后使用归一化坐标查询。保留 `targetPage >= 0` 的有效页分支断言。
- 生产代码：未改。此任务属于第二类回归契约维护，修复的是历史测试与当前生产代码的断言漂移，不改变朗读运行行为。
- 固定上游对照：`TextPage.containPos()` 以页首 `chapterPosition` 和 `charSize` 计算同一章节坐标区间；当前 contract 继续约束 Badcat source-map miss 清理和同一归一化坐标查页，不将旧参数名当作行为契约。
- 验证边界：完成源码/断言静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 495。
