# 第二类专属编号 611｜修正替换规则 @js 预览对上下文标识符的误判

- 日期：2026-12-26；基线 main：`059d9f8429dd3c45972bf08359d9bafc7b2294ef`；承接任务610；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `ReplacePreview.kt` 在预览上下文缺失时拒绝 book/chapter 访问；其简单词法扫描会把任意同名标识符都当成上下文引用，并跳过模板插值。
- 根因：本地预览沿用相同扫描方式，导致 `result.book`、`result.chapter`、对象字面量键 `book:`/`chapter:`、正则字面量中的单词被误判为上下文引用；反引号模板字符串又整体跳过，模板插值中的真正 `book.title`/`chapter.xxx` 未被识别。
- 修复：以词法扫描区分自由标识符与成员属性/对象键；字符串、注释、正则字面量不参与检测；递归扫描模板字面量插值；真正自由引用 book/chapter 仍 fail closed，预览不会把空上下文伪装成真实书籍/章节对象。
- 实际调用链：ReplaceRuleEditorActivity.schedulePreview → ReplaceRulePreview.apply → evaluateJsReplacement → containsUnavailableContextReference → 受限 Rhino ScriptBindings；仅修正预览安全门禁，不改变生产正文替换执行器、书源上下文或持久化规则。
- 回归源码：扩展 ReplaceRulePreviewTest，覆盖合法成员属性/对象键、字符串/注释/正则字面量、模板插值和真正自由上下文访问。
- 边界：不把真实 Book/BookChapter 注入编辑预览；不更改生产 RhinoLegadoJsReplacementEvaluator 的真实上下文、JS API、规则执行顺序、超时和书源作用范围。
- 状态：生产预览安全扫描与 JVM 回归源码、第二类索引、quick-start、项目清单和第二类登记簿同步；仅静态源码审查，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：612。
