# 第二类专属编号 685｜修正 DOM 视口重试异常回归中的过期方法签名断言

- 日期：2026-12-27；基线 main：`f9a2c1e05389541b704938afd79ee0efb7e51b8e`；承接任务684；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：任务684已将重试调度封装为无参数的局部函数 `scheduleNextAttempt(): Boolean`，并在内部调用 `scheduleRetry(attempt)`；但 `SourceChapterReadAloudHostContractTest.domViewportRetryAdapterContainsDelayedEvaluatorAndSchedulerFailures` 仍断言源码包含 `scheduleNextAttempt(null)`。该断言与当前生产实现不一致，会把正确的函数签名误判为缺失。
- 修复：只修正回归契约，改为锁定真实的 `fun scheduleNextAttempt(): Boolean =` 声明；保留对 `runCatching { scheduleRetry(attempt) }.getOrDefault(false)`、逐轮 evaluator catch、attempt once guard 和最大重试次数的既有断言。不改生产实现、重试次数、32ms 调度、document/scroll fence 或 pixel fallback。
- 固定上游边界：pinned `ReadBookActivity.onPause()` 仍先采集 `ReadView.updateScrollReadPosition()` 再保存阅读状态；本任务不改变 Legado Bookmark/chapterPos、Canvas progress 或上游阅读位置语义。
- 验证边界：完成当前 main、生产 adapter 与回归源码的静态一致性复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：686。
