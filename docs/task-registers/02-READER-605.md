# 第二类专属编号 605｜补齐高亮高级样式字段与自定义颜色

- 日期：2026-12-26；基线 main：`8c985db3deab2f063abc6f304265d72807bc57ee`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 604。
- 缺口：现有高亮编辑器已支持背景/文字色、粗斜体、下划线、删除线、边框、强调点与备注，但仍未暴露 HighlightStyle 的填充形状、下划线种类/宽度/距离、阴影、字体路径、字体大小、字距、水平内边距、胶囊内边距比例和 reserveTextSpace；颜色也只能选固定调色板。
- 实现：增加 AARRGGBB/RRGGBB 自定义颜色输入；填充形状枚举、下划线 Kind/宽度/距离；阴影颜色/半径/dx/dy；字体路径、字体大小、字距、水平内边距、PILL padding scale 与 reserveTextSpace。所有数值经 HighlightStyle.normalized() 统一钳制；保存最近样式到 PreferKey.highlightLastStyle；原有 noteInput 继续写入 SelectionRange.note，不覆盖样式或备注。
- 实际调用链：选区 → HighlightStyle editor → HighlightStyle 完整字段构造/normalized → per-chapter SharedPreferences（style + note）→ ReaderHighlightMarkup → Canvas/WebView renderer。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，覆盖高级字段、自定义颜色、最近样式和 note 保存接线；保留旧三字段高亮记录兼容及备注 Base64 round-trip 测试。
- 固定上游差异：UI 仍使用 Badcat 自有 AlertDialog，不复制上游依赖的 DataBinding/ColorPicker 组件；样式模型与 pinned HighlightStyle 字段一一对齐。
- 状态：生产源码、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：606。
