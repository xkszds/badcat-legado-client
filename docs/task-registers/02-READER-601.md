# 第二类专属编号 601｜迁移选区高亮颜色编辑与精确取消

- 日期：2026-12-26；基线 main：d091e069762ca2317ce8a2f87a2190a313a38bc7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589已持久化精确 selection UTF-16 高亮，但只能使用默认黄色，不能修改颜色；重新选中相同范围时也只能直接切换删除，缺少颜色/删除选择。
- 实现：选区菜单“高亮/取消高亮”打开样式选择器，提供黄/绿/蓝/粉/橙五种半透明 marker 和“取消这段高亮”。同一精确范围再次选择颜色时更新原记录而不是重复叠加；取消只删除该 start/end，不影响相邻或重叠的其他注释。
- 状态/竞态：弹出对话框前捕获 chapterUrl/chapterIndex/chapterText；用户选择颜色前若已切章或正文变化，拒绝把旧选区写入新章节。保存继续使用唯一 SharedPreferences key 与原文 UTF-16 range，调用现有 refreshHighlightMarkup 让 WebView/Canvas 双渲染同步更新。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，锁定调色板、marker style、同范围更新/取消和章节身份门禁。
- 边界：仍未迁移原版完整 HighlightStyleDialog（自定义颜色、字体/下划线/删除线/强调点/边框组合）与高亮注释文本编辑；当前完成常用 marker 颜色选择与精确取消。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：602。
