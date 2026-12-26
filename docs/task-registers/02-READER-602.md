# 第二类专属编号 602｜扩展选区高亮样式编辑为可组合文字装饰

- 日期：2026-12-26；基线 main：0c971ff54ce29d7215b29f898b4f569aa77eb7be；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589/601已持久化精确 selection UTF-16 高亮并支持颜色，但原版 HighlightStyle 还支持文字颜色、粗体、斜体、下划线、删除线、边框和强调点；本地 HighlightStyle/Canvas/HTML renderer 已有对应模型与绘制通路，但没有从选区 UI 设置这些字段。
- 实现：将选区高亮弹窗升级为样式编辑器：背景色（无/黄/绿/蓝/粉/橙）、文字色（默认/黑/红/蓝）、粗体、斜体、下划线、删除线、边框、强调点。现有精确 range 若已存在，编辑器预填其 style；保存替换同一 range 的样式，不创建重复 range；删除按钮只移除当前精确 range。
- 兼容：样式仍序列化为现有 HighlightStyle JSON，ReaderHighlightMarkup.build 输出同一 HTML/CSS 与 Canvas source range；不改分页/测量、自动 HighlightRule、旧 WebView fallback。
- 生命周期：保留 chapterUrl/chapterIndex/chapterText identity fence，切章后不允许把旧选区样式写入新章节。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest，锁定颜色/文字装饰字段、保存/删除调用和双 renderer 输出。
- 边界：仍未迁移原版 HighlightStyleDialog 的自定义色盘、下划线线型/宽度/距离、阴影、字体路径、字体大小/字距、填充形状细节；本次迁移常用可组合样式通道。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：603。
