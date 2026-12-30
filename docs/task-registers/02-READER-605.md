# 第二类专属编号 605｜点击 Canvas 手动高亮重新打开样式与备注编辑器

- 日期：2026-12-26；基线 main：3d31aad356ff74626e13fc22de2a0ef6cf2dfe5e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务602/603已支持精确 selection UTF-16 高亮样式与备注编辑，但只能再次长按选择完全相同文本进入编辑器；直接点击已高亮文字不会触发编辑，备注不易发现。
- 数据标记：LegadoPageHighlightSourceRange/LegadoPageHighlightRange 增加 isSelection（默认 false，兼容自动 HighlightRule）；ReaderHighlightMarkup 只把用户手动 selection range 标记 true，mapper 保留标记，Canvas 绘制与 HTML/CSS 输出不变。
- 点击调用链：LegadoPageReaderView.hitTest 在 TextColumn 或非链接 HtmlColumn 中查找覆盖当前列的 isSelection range；仅当 onHighlightClick 已接线才消费点击。SourceChapterActivity 用当前 layout chapter content + range UTF-16 重建 LegadoPageTextSelection，再打开同一 toggleSelectionHighlight 样式/备注编辑器。自动关键词高亮不被误识别；HTML 链接优先保持原链接行为。
- 回归源码：扩展 LegadoPageReaderViewContractTest、ReaderHighlightMarkupTest，锁定 isSelection 标记/mapper 传递、hitTest 过滤、链接优先和 Activity 重新打开编辑器。
- 边界：点击检测以 touched text/html column 与 selection range 相交为命中；不改变手势、分页、自动高亮规则、WebView fallback。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：606。
