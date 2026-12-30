# 第二类专属编号 681｜净化注入完成后再恢复 WebView 阅读位置

- 日期：2026-12-27；基线 main：`68b37f28f836c4826fcdfecf3df40d24ebe1cd53`；承接任务680；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：`onLegacyReaderPageFinished` 启动 Badcat WebView AdBlock/AdMark 注入后立即消费 pending bookmark、DOM paragraph anchor 与 legacy pixel scroll 并执行恢复。注入由共享 JS executor 异步完成；当脚本修改正文 DOM/段落结构时，恢复可能针对注入前 DOM 执行，造成位置错乱或旧 DOM 节点定位失败。原有 URL/document fence 保护迟到回调，却没有建立“注入完成 → 阅读位置恢复”的顺序。
- 修复：`BadcatWebViewPurificationAdapter.onPageFinished` 增加 page-ready completion；有效页面无论是否配置注入脚本，都会建立 generation ticket 并完成回调。存在脚本时必须等待 host evaluator callback；无脚本时在当前 URL fence 通过后立即完成；同步 evaluator 异常时完成回调并记录警告，净化故障不阻塞阅读恢复。过期 URL/旧 generation 回调返回 false，不允许消费当前位置状态。
- Activity 接线：`onLegacyReaderPageFinished` 仅负责校验入口、提交净化注入并等待 page-ready；新的 `restoreLegacyReaderPageFinished` 才消费一次性书签/滚动/viewport 状态、执行 DOM anchor restore、刷新进度/搜索命中/高亮。恢复入口再次校验 Activity 生命周期、documentVersion、回调 URL 和当前 WebView URL；异常注入仍按原容错策略继续恢复。
- 生命周期：回调通过局部一次性 delivery guard 防止 evaluator 重复/迟到回调重复消费状态；generation ticket 在无脚本页面也推进，确保前一页面注入 callback 不能越过当前页面恢复；JavaScript 开关/lease owner 仍是 `LegacyReaderWebViewHost.ScopedWebViewJavascriptExecutor`，本任务不改变 JS enablement ownership。
- 回归源码：更新 `BadcatWebViewPurificationAdapterTest`，覆盖无脚本当前页 ticket、无脚本页使旧 ticket 失效、stale page 不得完成；新增 Activity contract 锁定“净化 callback 之后才消费 restore plan”及双重 document fence；更新模型契约以匹配具名参数调用。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 仍先 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；pinned `ReadView` 的页面/滚动状态不依赖 Badcat AdBlock/AdMark DOM 注入。本任务只收口 Badcat WebView fallback 页面完成顺序，不改变 Legado Bookmark/chapterPos、Canvas 分页/进度或净化规则语义。
- 验证边界：已审查当前 main、Activity 生产调用链、净化适配器/JS host 与固定上游 `ReadBookActivity.kt` / `ReadView.kt`；仅新增/调整回归源码和静态检查，未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。提交使用 `[skip ci]`。
- 下一条第二类专属编号：682。
