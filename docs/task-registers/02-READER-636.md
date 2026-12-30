# 第二类专属编号 636｜统一 WebView JS 设置所有权并修复过期调用契约

- 日期：2026-12-26；基线 main：`1aa9d7156d1771e8025fe6562fcd6de642c4af60`；承接任务 635；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：任务631已将 Activity DOM 脚本和 AdBlock/AdMark 注入接到 LegacyReaderWebViewHost 的 ScopedWebViewJavascriptExecutor，但 BadcatWebViewPurificationAdapter 仍保留旧的 WebSettings JavaScript 基线/恢复分支。生产调用虽然传入共享 evaluator，adapter 仍重复读取 WebSettings 并维护一份已不再负责恢复的 originalJavaScriptEnabled 状态，形成双重生命周期 owner 和误导性回退路径。
- 根因二：BadcatPurificationModelsTest 仍断言旧的两参数 onPageFinished 调用文本；生产 Activity 已传入 source URL、document/base URL 和 host evaluator，旧断言与当前真实签名不一致，会造成回归测试误报失败。
- 修复：adapter 现在必须接收 host evaluator，不再直接读取/修改 WebSettings、不再直接调用 WebView.evaluateJavascript；ScopedWebViewJavascriptExecutor 是唯一 JS 设置 lease owner。保留 adapter 的 per-WebView page-generation ticket，仅负责 source/document URL fence 与旧注入回调隔离；有效无脚本页面也推进 generation，过期 URL 不改变当前 ticket。Activity 真实调用保持 source URL 用于净化规则匹配、base/document URL 用于 WebView 页面身份判断。
- 回归：重写 WebViewPurificationInjectionLifecycleTest，覆盖不同 URL 旧 callback、相同 URL 旧 generation、当前无脚本页面使旧 ticket 失效、迟到 URL 不污染当前 ticket。修正 BadcatPurificationModelsTest 的真实三参数调用契约；扩展 SourceChapterReadAloudHostContractTest 锁定 adapter 不再触碰 WebSettings/直接执行 WebView JS，必须走 host evaluator。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 在 `ReadBook.saveRead()` 前调用 `ReadView.updateScrollReadPosition()`；pinned `Bookmark` 仍以 chapterIndex/chapterPos/bookText/content 保存书签正文、位置和摘录；这些上游进度/书签语义不因 WebView 注入执行器重构而改变。pinned Legado ReadView 不负责 Badcat 注入页面 ticket；本任务属于 Badcat WebView fallback 与第四类净化适配器之间的调用边界。
- 状态：生产 Activity → adapter → host evaluator → ScopedWebViewJavascriptExecutor 真实链路源码已调整；静态源码/契约审查完成。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：637。
