# 第二类专属编号 590｜将选中文字直接创建为当前小说正文替换规则

- 日期：2026-12-26；基线 main：`a2a8e93cde49f0c0baf529678b8154b229934755`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 589。
- 上游依据：固定 `ReadBookActivity.onMenuItemSelected(R.id.menu_replace)` 将选中文字作为 ReplaceEditActivity 的 pattern，并把当前书名/书源作为 scope；本地无完整 ReplaceEditActivity UI，但已有单一持久 owner `FileReplaceRuleCatalog.importJson`、Legado codec/scope selector 和 ContentProcessor.upReplaceRules()。
- 实现：选区菜单新增“创建替换规则”简化编辑对话框，默认将选中文字作为 literal pattern（不误把普通文本当正则），输入替换文本，支持用户显式勾选正则并在保存前校验语法；规则作用于正文，不作用于标题/书源，scope 使用当前 bookName（遵循 Legado scope selector 的书名匹配语义；同名书的匹配范围与上游一致）。通过现有 FileReplaceRuleCatalog.importJson 进入同一 AtomicFile catalog/LegadoReplaceRuleCodec，id=0 由 catalog 按既有规则分配唯一 ID。
- 生效闭环：导入成功后在 IO 上重新读取当前 Room Book，调用同一 ContentProcessor.upReplaceRules()，再对原章节 URL/index 执行 loadChapterAt(forceReload=true)，让规则立即影响当前章节；不创建第二规则库、不直接修改正文缓存、不吞掉规则保存/刷新错误。
- 关联修复：任务589 的 refreshHighlightMarkup 现在在 worker 启动前捕获 chapterIndex，避免快速切章后把旧 chapterUrl/text 与新 currentIndex 混用；更新书签回归测试以匹配精确 selection source offset helper 与 excerpt 元数据的新写法。
- 回归源码：SourceChapterReadAloudHostContractTest 锁定 menu→dialog→FileReplaceRuleCatalog→ContentProcessor→force reload，及高亮 refresh identity 在 worker 前捕获；修复 SourceBookActivityNativeBookmarkContractTest 过期的 bookmark method anchor。
- 边界：不替代原版完整 ReplaceEditActivity（规则名称/分组/排除范围/超时/预览/高级正则编辑等未全部迁移）；本次只提供可实际保存、立即生效的基础 literal/regex 规则。固定 WebView fallback 与原版 APK/数据不变。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：591。
