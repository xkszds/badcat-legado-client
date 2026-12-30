# 第二类专属编号 603｜为精确选区高亮增加可编辑备注

- 日期：2026-12-26；基线 main：17737f5fee567ced2e8de88ccc727947569a211a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 Legado HighlightNoteDialog 将 note/content 作为高亮条目的独立字段保存；高亮样式与备注互不覆盖。
- 实现：在选区高亮样式编辑器增加多行备注输入，编辑已有精确范围时预填当前 note；保存时把 note 与 start/end/style 一起写入同一 selection highlight record。备注为空时规范化为 null；删除高亮仍删除整条精确范围记录。
- 数据兼容：记录行从三字段 start:end:styleBase64 扩展为四字段 start:end:styleBase64:noteBase64；读取器同时接受旧三字段记录，旧记录 note=null，不丢失既有高亮样式与范围。
- 双渲染：note 作为 annotation metadata 保留在 ReaderHighlightMarkup.SelectionRange，但不改变 HTML/CSS、Canvas 绘制范围或正文测量；当前从同一选中文字再次打开编辑器可查看/修改备注。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest，锁定旧三字段兼容、note Base64 编解码、预填/保存和 note 不改变渲染坐标。
- 边界：本任务完成选区备注字段；后续任务605/607已补齐点击高亮快捷操作，任务609已新增独立全书手动高亮管理列表。备注仍作为 annotation metadata，不改变正文绘制坐标。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：604。
