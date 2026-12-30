# 第二类专属编号 689｜同步净化模型测试的 page-finished 四参数调用契约

- 日期：2026-12-27；基线 main：`58bd935b237cd902e3bcc8b0e26931c335efc56b`；承接任务688；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务686将 host document generation 纳入 page-finished → DOM restore fence，Activity 调用由三参数扩展为四参数；全仓调用点搜索发现 `BadcatPurificationModelsTest.webViewPurificationUsesTheActualChapterUrlNotTheSyntheticDocumentBase` 仍断言旧三参数调用，属于与生产实现不一致的过期契约。
- 修复：更新该测试，锁定从 host 获取 generation、传递四参数 restore 调用、校验当前 generation，并明确拒绝旧三参数形式；保留 source URL 与 synthetic document base 分离以及统一 host evaluator 的原有断言。
- 调用链：`onLegacyReaderPageFinished` 捕获 host generation → purification page-ready callback 校验 generation → `restoreLegacyReaderPageFinished(view,url,documentVersion,hostDocumentGeneration)` → DOM retry 的 document/scroll fence。该测试只验证 Activity 生产接线，不更改净化策略或阅读器状态。
- 验证边界：源码与测试契约静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：690。
