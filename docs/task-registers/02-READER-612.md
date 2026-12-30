# 第二类专属编号 612｜补齐替换规则长文本编辑与预览样例上限

- 日期：2026-12-26；基线 main：`fd0ad8336786668f21590166efa8d78048980b3e`；承接任务611；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `ReplaceEditActivity.kt` 通过 `CodeEditActivity` 支持匹配表达式/替换脚本全屏编辑，并在预览输入时调用 `ReplacePreview.normalizeSample`，立即截断超长样例并提示用户；本仓库未迁入上游 Sora CodeEditor，不能假称其已存在。
- 缺口：任务610的原生表单仅给匹配、替换和预览样例保留两至六行输入框；长正则/JS 替换脚本难以编辑。预览计算虽限制为300字符，但输入框本身不截断，用户看到的样例与实际预览样例可能不同。
- 修复：为匹配内容、替换内容和预览样例增加全屏多行文本编辑 Dialog，取消不修改原字段，保存回填原字段并触发既有 watcher/预览；预览样例在输入、粘贴、全屏保存及载入历史样例时统一规范化到300字符，并避免截断 UTF-16 代理对。
- 实际调用链：ReplaceRuleEditorActivity field → expandedEditorButton/showExpandedEditor → 原字段 TextWatcher → schedulePreview → ReplaceRulePreview.normalizeSample/apply；预览样例持久化仍使用原 previewPrefs sample key。
- 回归源码：扩展 ReplaceRuleEditorActivityContractTest 锁定三个全屏编辑入口、全屏 Dialog、样例输入截断与载入规范化；扩展 ReplaceRulePreviewTest 覆盖300字符边界上的代理对安全。
- 固定上游差异：保留 Badcat 原生 EditText/Activity UI，不复制 Sora CodeEditor、WebView safe editor 或上游键盘工具；全屏 Dialog 是当前实现的轻量替代，不宣称具备语法高亮、代码补全、搜索/替换或超大文件安全编辑能力。
- 状态：生产编辑 UI/预览样例生命周期及 JVM/Activity 契约回归源码、第二类索引、quick-start、项目清单和第二类登记簿同步；仅静态源码审查，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：613。
