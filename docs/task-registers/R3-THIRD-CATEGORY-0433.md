# 第三类专属编号 433｜第五项 — 关闭后的有效章节回调必须被拒绝

- 日期：2026-12-22；承接记录 432；起始 main HEAD：ef1107fa79ce574284be3e3e4c8561c221e9dc6d；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 任务类型：局部回归覆盖补齐；不预设生产代码缺陷。
- 复核依据：记录 432 的 BatchContentContextTest 将上下文关闭后传入一个不属于批次的章节。该断言即使移除 markSaved() 的 closed guard，也会因 belongsToBatch() 拒绝该章节而通过，未独立证明有效批次成员的迟到回调被 closed guard 拒绝。
- 目标：新增独立回归，先创建仅含有效章节的上下文并 close，再对同一个有效批次章节调用 markSaved；断言 isSaved=false、savedCount=0、missingChapters 仍包含该章节。保留现有外书/未知 index 身份用例。
- 允许修改：仅 app/src/test/java/io/legado/app/model/BatchContentContextTest.kt；本任务注册文件；03-LEGADO-RUNTIME-INDEX.md；docs/LEGADO-CORE-QUICK-START.md；03-LEGADO-CI-SUMMARY.md；docs/project-completion-checklist.md。
- 禁止：不改生产 BatchContentContext/BookHelp/ContentSaveFence；不改 Gradle、依赖、workflow、CI；不运行测试/编译/构建/APK/设备/真实书源；不访问服务器；不触碰原始 APK/原始数据。
- 风险：测试必须使用 close 前后完全相同且属于本批次的 BookChapter，避免身份 guard 掩盖 closed guard；不得把测试源码添加误报为已验证。
- 验收：新增回归明确验证 closed guard；测试源码静态检查通过；验证状态保持 NOT RUN，直到另行授权。
- 当前状态：IMPLEMENTED / SOURCE REGRESSION ADDED / NOT RUN。
