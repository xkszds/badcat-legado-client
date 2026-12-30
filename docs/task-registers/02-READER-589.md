# 第二类专属编号 589｜迁移精确选区高亮并持久化到 Canvas/HTML 双渲染

- 日期：2026-12-26；基线 main：`ac164ac24f8b6264790634663830093e4cbca041`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 588。
- 功能：选区菜单新增“高亮/取消高亮”，以 selection UTF-16 范围而不是关键词规则保存单次精确注释；再次选择完全相同范围可取消该高亮。默认使用半透明黄色 marker 样式。
- 持久化：使用现有阅读偏好文件与稳定 source/book/chapter/index identity key，存储 start/end 原文 UTF-16 与完整 HighlightStyle JSON（Base64 URL-safe）；不创建第二数据库、不修改 Legado HighlightRule 规则表、不把一次选区扩散成书内所有同词命中。
- 双渲染闭环：`loadHighlightMarkup(title,text,chapterUrl,chapterIndex)` 同时读取书级自动 HighlightRule 与本章精确选区注释；`ReaderHighlightMarkup.build` 将 manual body range 转为 title+newline+body 坐标，输出 HTML span markup 和 `LegadoPageHighlightSourceRange`；既有 `LegadoPageHighlightRangeMapper` 与 Canvas `LegadoPageHighlightRenderer` 继续消费同一 UTF-16 范围。刷新沿用 `refreshHighlightMarkup` 的 generation/chapter/text fence。
- 边界：本任务记录初始精确选区高亮默认样式与双渲染接线；后续任务601–607已补齐可组合样式、备注、点击编辑、复制/分享/精确删除，任务609已新增全书手动高亮管理 Activity。该记录不再代表这些后续能力缺失。
- 回归源码：ReaderHighlightMarkupTest 锁定选区范围转 body absolute UTF-16 和 WebView markup；SourceBookActivityNativeBookmarkContractTest 锁定稳定 key/持久化/重载与 Canvas range 接线。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：590。
