# 第二类专属编号 610｜迁移 Legado 替换规则完整编辑器与预览

- 日期：2026-12-26；基线 main：bafe86512c09196254ccc5d697ac3ee8eed6c5c0；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：ReplaceEditActivity.kt / ReplaceEditViewModel.kt / ReplacePreview.kt；规则字段包含 name/group/pattern/replacement、scopeTitle/scopeSource/scopeContent、scope/excludeScope、enabled/isRegex/timeout/order；预览对正则与 @js 替换使用超时和受限 Rhino 上下文。
- 缺口：本地 ReplaceRuleActivity 只有导入/导出、启停和删除；阅读器选中文字仅通过简化 AlertDialog 创建规则，无法完整编辑作用范围、分组、超时、预览或后续修改已有规则。
- 实现：新增 ReplaceRuleEditorActivity 原生完整表单、正则/字面开关、标题/书源/正文作用域、排除范围、启用状态、超时、实时安全预览、JSON 复制/粘贴；从选区菜单创建和从规则列表编辑统一进入该屏。编辑时保留 rawJson 未知字段；新增 FileReplaceRuleCatalog.upsert 原子分配 ID/更新；保存后阅读器刷新 ContentProcessor 规则并重载当前章节（即使用户编辑期间切换章节，也刷新返回时的当前章节）。
- 实际调用链：selection action → ReplaceRuleEditorActivity → LegadoReplaceRuleCodec editor fields → FileReplaceRuleCatalog.upsert → CatalogLegadoBookTextReplacement → SourceChapterActivity.onActivityResult → ContentProcessor.upReplaceRules → loadChapterAt(forceReload)。
- 回归源码：扩展 LegadoReplaceRuleCodecTest 覆盖新建 canonical record、稳定 ID、未知 JSON 字段保留和旧字段别名清理；新增 ReplaceRuleEditorActivityContractTest、SourceChapterActivityReplaceRuleEditorContractTest、FileReplaceRuleCatalogUpsertContractTest、ReplaceRulePreviewTest；新增 FileReplaceRuleCatalogUpsertTest Android instrumentation 实测隔离目录下插入/更新/ID 稳定/未知字段保留。
- 固定上游差异：采用 Badcat 原生 Activity/控件，不复制上游 DataBinding/XML；ReplacePreview 的超时/受限 JS 执行逻辑从固定上游移植，样例上限 300 字符。
- 状态：生产编辑/持久化/选区入口/规则列表入口/当前章节刷新调用链及回归源码同步；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：611。
