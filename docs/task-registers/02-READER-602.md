# 第二类专属编号 602｜扩展选区高亮样式编辑为完整可组合 HighlightStyle

- 日期：2026-12-26；原始基线 main：0c971ff54ce29d7215b29f898b4f569aa77eb7be；后续高级字段扩展基线 main：8c985db3deab2f063abc6f304265d72807bc57ee；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589/601已持久化精确 selection UTF-16 高亮并支持颜色，但原版 HighlightStyle 还支持文字颜色、粗体、斜体、下划线、删除线、边框和强调点；随后确认还缺自定义颜色、填充形状、下划线种类/宽度/距离、阴影、字体路径/大小/字距、水平内边距、PILL padding scale 和 reserveTextSpace。
- 实现：将选区高亮弹窗升级为样式编辑器，支持背景色/文字色、粗斜体、下划线/删除线、边框、强调点；后续扩展同一编辑器，支持 AARRGGBB/RRGGBB 自定义颜色、FillShape、Underline Kind/width/distance、Shadow radius/dx/dy/color、fontPath/fontSize/letterSpacing/horizontalPadding/pillPaddingScale/reserveTextSpace。最近样式持久化到 PreferKey.highlightLastStyle。
- 数据与生命周期：现有精确 range 预填其 style/note，保存替换同一 range，不创建重复记录；删除只移除当前精确 range；保留 chapterUrl/chapterIndex/chapterText identity fence。样式与 note 一起存入 SelectionRange，不改变 source UTF-16 坐标、分页、自动 HighlightRule 或双 renderer 绘制路径。
- 实际调用链：Canvas selection → toggleSelectionHighlight/style editor → HighlightStyle.normalized → SelectionRange(style + note) → SharedPreferences → ReaderHighlightMarkup → Canvas/HTML renderer。
- 回归源码：SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest 覆盖旧三字段兼容、note Base64、颜色/装饰/高级字段、自定义色值、保存/删除和双 renderer range 契约。
- 固定上游差异：保留 Badcat AlertDialog 交互，不复制依赖上游 DataBinding/RecyclerView/ColorPicker 的 HighlightStyleDialog UI；样式字段与 pinned HighlightStyle 可编辑模型对齐。
- 状态：生产调用链与回归源码静态复核；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。后续任务603补充备注，605/607补充点击/快捷操作。
