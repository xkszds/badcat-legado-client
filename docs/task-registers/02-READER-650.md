# 第二类专属编号 650｜将替换脚本全屏编辑接入 Sora TextMate 编辑器

- 日期：2026-12-26；基线 main：`be1e456134a4ac3b794dc2832a9e6c61a4ed2f12`；承接任务649；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游差异：pinned ReplaceEditActivity 将匹配内容/替换内容全屏编辑交给 CodeEditActivity；CodeEditActivity 使用 Sora Editor 0.24.6 与 TextMate grammar。此前本地全屏 Dialog 仅为普通 EditText，缺少 JavaScript 语法高亮和语言自动补全。
- 修复：引入 pinned Sora Editor BOM/core/TextMate 依赖；替换内容全屏编辑在文本长度不超过256 KiB且非高密度组合字符时使用 Sora TextMate JavaScript 编辑器，加载随 APK 打包的 JS grammar 与深色 Monokai/浅色 Modern theme；迁入 pinned RuntimeObjectCompletionLanguage 的 java/source/config/cookie/cache/book/chapter 成员补全，未知对象/成员委派 TextMate 默认补全；超长/组合字符文本切换到仅加载本地 HTML 的 WebView textarea，禁用网络/文件/内容访问并以 CSP 限制资源；Sora 初始化异常回退普通 EditText。取消不回写，保存回写原字段并触发现有 watcher/预览链。
- 生命周期：Sora editor 仅由全屏 Dialog 持有，Dialog dismiss 时调用 release；安全 WebView dismiss 时移除 JS bridge、停止加载并销毁；Sora 初始化异常回退 EditText，不影响规则保存和预览；章节/规则数据 owner、JSON 编解码、替换执行和预览状态不变。
- 生产调用链：ReplaceRuleActivity/SourceBookActivity → ReplaceRuleEditorActivity → expandedEditorButton → showExpandedEditor → Sora CodeEditor/TextMate → target EditText → TextWatcher → schedulePreview → ReplaceRulePreview → 保存 catalog.upsert。
- 边界：已迁移运行时对象上下文补全与深浅主题；未复制上游完整 CodeEditActivity 的全局编辑器设置、搜索/替换工具栏、格式化、JavaScript 语法诊断。预览样例仍保留原生 EditText 全屏编辑；匹配表达式与替换内容均接入 Sora/安全 WebView 编辑路径。旧阅读器/WebView fallback 不变。
- 回归源码：扩展 ReplaceRuleEditorActivityContractTest，锁定 Sora TextMate 接入、grammar 初始化、长度/组合字符安全回退、WebView 网络/CSP 限制、JS bridge 清理、Dialog dismiss release 与原有生产入口。
- 验证：仅完成静态源码/差异审查；未运行 Gradle、依赖解析、Kotlin 编译、JUnit、Instrumentation、API28/35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/数据。提交使用 [skip ci]。
- 下一条第二类专属编号：651。
