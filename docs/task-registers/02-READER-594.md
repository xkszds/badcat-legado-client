# 第二类专属编号 594｜迁移 Legado 词典 HTML 自定义按钮回调

- 日期：2026-12-26；基线 main：`9f76f3b0ca5f96c755d786b5cd581fecbc458cf2`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 593。
- 上游依据：pinned `DictDialog` 使用 `TextViewTagHandler.OnButtonClickListener`，对词典 HTML 的 button onclick 调用 `DictViewModel.onButtonClick(dictRule, "button $name", click)`；`DictRule.buttonClick` 在同一规则的 AnalyzeRule JS scope 执行回调。
- 缺口：任务593已支持多词典标签、AnalyzeUrl/AnalyzeRule 查询与 HTML/link 展示，但 HTML 中自定义 button/a/img onclick 仍只显示文本，没有执行规则作者提供的 JS。
- 实现：查询结果使用 Jsoup 解析 `button[onclick],a[onclick],img[onclick]`；把可执行动作渲染为原生按钮并从 HTML body 移除原占位，避免重复显示；点击后在 IO 调用同一 `DictRule.buttonClick("button $name", click)`，成功后重查当前词典以刷新共享 JS 状态结果。图片 onclick 标记为 image；无 onclick 的普通链接继续由 LinkMovementMethod 处理。
- 并发/生命周期：按钮执行和查询共用 selectionDictionaryGeneration；切换词典、重复点击、dialog 关闭或 Activity 销毁都会使旧结果失效，避免旧词典响应覆盖新标签。
- 真实调用链：DictRule.search → Jsoup action extraction → native Button → DictRule.buttonClick → DictRule.search refresh → current dialog result。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 HTML action selector、native button dispatch、DictRule.buttonClick、成功后重新查询和 generation fence。
- 边界：本任务未移植原版 Glide 图片下载/图片长按 PhotoDialog、Markdown Markwon 表格与图片插件；普通 HTML/链接、自定义 JS 按钮已接通。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：595。
