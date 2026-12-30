# 第二类专属编号 592｜将选中文字接入 Legado 已启用词典规则

- 日期：2026-12-26；基线 main：`02c4dbfa60f8f2058a010a820fb768bc0b4076d3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 591。
- 上游依据：pinned `DictDialog` 读取 `DictViewModel.initData()` 返回的启用词典列表；点击词典 tab 后调用 `DictViewModel.dict` → `DictRule.search(word)`，结果渲染到对话框。固定 `DictRule.kt` 负责 AnalyzeUrl 请求和 AnalyzeRule showRule 解析。
- 缺口：此前选区菜单把词典与 Android ACTION_PROCESS_TEXT 合并为外部处理，未真正使用本地已配置的 Legado DictRule。
- 实现：选区菜单拆分“词典查询”和“其他应用处理”；词典查询从唯一 appDb.dictRuleDao.enabled 读取已启用规则，用户选择规则后在 IO 执行同一 `DictRule.search(word)`，保留 pinned AnalyzeUrl/AnalyzeRule 执行链；结果以可滚动对话框呈现，HTML 结果通过 Android Html parser 渲染，链接使用 LinkMovementMethod。无启用规则、DB 错误、网络/解析失败均给出明确状态或对话框反馈。
- 生命周期：查询由 Activity lifecycleScope 管理；Activity 销毁或结果 dialog 已关闭时丢弃回调，不触碰旧阅读器 WebView fallback。
- 真实调用链：Canvas selection → menu → appDb.dictRuleDao.enabled → selected DictRule.search(word) → pinned AnalyzeUrl/AnalyzeRule → result dialog；外部处理仍保留独立 ACTION_PROCESS_TEXT chooser。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定菜单拆分、唯一 DAO 启用规则来源、IO 查询、DictRule.search、dialog lifecycle guard 与 HTML/link rendering；同时将书签契约测试中的 Kotlin 插值文本显式转义，避免测试源码自身未解析变量。
- 后续闭环：任务632已将原版 DictDialog 的 TabLayout 多词典并列与固定/可滚动模式接入；任务598/600已迁入 Markwon Markdown、表格、Glide 图片与图片长按预览；任务594已迁入非 Markdown HTML button/a/img onclick。固定上游 Markdown setMarkdown 不提供 TextViewTagHandler/DictRule.buttonClick，故 Markdown 自定义按钮不是待迁移能力。词典规则仍由启用的 DictRule.search 执行。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：593。
