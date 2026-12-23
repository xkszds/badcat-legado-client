# 第二类专属编号 426｜净化注入异步回调不得覆盖后续 WebView 文档设置

- 日期：2026-12-24；基于 main `9476456f679b5a879f05fd06e4b253433a92c038`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。承接任务 418–425 的旧 WebView fallback 职责迁移。
- 根因：`BadcatWebViewPurificationAdapter.onPageFinished()` 在注入脚本前临时开启 WebView JavaScript，并在 `evaluateJavascript` 完成回调中无条件按本次调用捕获的 `wasJavaScriptEnabled` 恢复。若章节文档在回调前切换，旧回调可能关闭新文档的 JavaScript；连续注入页面时，第二次调用还可能把第一次临时开启的 `true` 误认为原始设置，造成最终状态泄漏。
- 修复：新增纯 JVM 可测的 `WebViewPurificationInjectionLifecycle`，按每个 WebView 串行追踪 generation、当前 page URL 和首次注入前的原始 JavaScript 状态。每次页面完成（包括无注入脚本的页面）都会推进 generation；只有最新 generation 且 WebView URL 仍匹配的回调才恢复设置。若回调 URL 与 WebView 当前 URL 已不一致，则不注入且保留待恢复基线，交给下一次匹配页面接管。连续注入沿用最初状态；新页面无脚本时在 URL 匹配后恢复待处理状态。适配器以 WeakHashMap 关联 WebView 生命周期，避免强持有已销毁页面。
- 回归：新增 `BadcatWebViewPurificationAdapterTest`，覆盖旧文档回调跨章节、连续注入沿用原始设置、相同 URL 的旧 generation、无脚本页面 URL 不匹配时保留待恢复状态，以及过期 URL 不启动注入等场景。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 由原生 reader/paragraph views 同步切换，没有该 Badcat WebView 注入回调。任务只加固 Badcat 保留的 fallback 净化适配器异步生命周期，不改变 Legado 阅读器模式或 AdBlock/AdMark 规则语义。
- 边界：修复只解决净化脚本回调对后续 WebView 文档 JavaScript 设置的竞态；不删除 WebView fallback，不改变注入策略，不宣称新旧阅读器整体等价。
- 状态：生产适配器与纯 JVM 回归源码、快速启动、第二类索引/登记簿、构建状态同步。仅做 GitHub 源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 427。
