# 第二类专属编号 593｜迁移 Legado 多词典选区查询标签与异步结果隔离

- 日期：2026-12-26；基线 main：`3e0c936d93121a5447f1fe90c96baf7a1aa14750`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 592。
- 上游依据：固定 `DictDialog` 使用多个已启用 DictRule 的 TabLayout/分页内容；切换词典后各自调用 `DictViewModel.dict`，词典查询任务可取消，结果回到当前 dialog。
- 实现：把任务592的单次词典选择器升级为水平滚动多词典标签；每个启用 DictRule 对应一个标签，首次打开默认查询第一条，切换标签立即对相同选中文字执行该 DictRule.search；结果区支持 HTML 文本与链接。
- 并发/生命周期：每次标签查询递增 selectionDictionaryGeneration；旧规则较慢返回时不得覆盖当前选中词典的结果；Activity 销毁或 dialog 关闭后不更新已失效 View。数据库读取和 DictRule.search 均在 IO dispatcher 执行。
- 真实调用链：Canvas selection → appDb.dictRuleDao.enabled → tab click → DictRule.search(word) → pinned AnalyzeUrl/AnalyzeRule → current-generation result view。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 enabled DAO、水平词典标签、每标签调用、IO dispatcher、dialog/lifecycle generation fence 和 HTML 链接渲染。
- 边界：原版 DictDialog 的 ViewPager/Markdown/Glide 图片和词典规则自定义按钮回调仍未全部迁移；当前实现以原生水平标签和 HTML/链接呈现，避免引入额外 WebView。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：594。
