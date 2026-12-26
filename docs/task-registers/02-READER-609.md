# 第二类专属编号 609｜迁移全书手动高亮管理与精确章节定位

- 日期：2026-12-26；基线 main：`4a3ae04c19b091f412575da537678a7d70fba28c`；承接任务608；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `HighlightFragment.kt` 按 `BookHighlightDao.flowByBook/flowSearch` 展示章节高亮，点击条目按 chapter index/position 返回阅读页定位，长按通过 `HighlightNoteDialog` 编辑摘录/备注或删除；`BookHighlight` 保存 book/chapter identity、chapterPos/start/end、bookText、style、note。
- 现状：任务589–607已在新 Canvas 阅读器完成手动高亮的精确 UTF-16 持久化、组合 HighlightStyle、备注、点击编辑及复制/分享/删除；但只在章节内操作，没有全书管理列表。
- 实现：新增 `ReaderHighlightActivity`，扫描同一 `badcat_reading_progress` 中的 per-chapter selection-highlight records，按小说/章节/原文 UTF-16 顺序列出；支持搜索书名/章节/摘录/备注、复制摘录、编辑备注、删除单条/清空全部、打开所在章节。打开条目将 source/book/chapter/index/UTF-16 start 作为一次性 Intent 目标，Canvas 经 `sourceLayoutMap → layoutPosition → showLayoutPosition` 精确定位；WebView 仅在既有 fallback 页面 ready 后按 paragraph/text-node 定位。
- 数据兼容：保留原 SharedPreferences key 和原三/四字段记录；记录扩为第五个 Base64 excerpt 字段，读取同时接受 3–5 字段。新记录持久化书名/章节名；旧记录在对应章节首次加载真实正文时，只有全部记录均有效且摘录可恢复才惰性补写第五字段与 metadata，UTF-16 start/end 不变；无效/不完整记录不重写，管理页显示位置而不伪造摘录。清空管理列表只删除手动 selection highlights，不影响自动 HighlightRule、书签、阅读进度或源正文。
- 实际调用链：Canvas selection → `toggleSelectionHighlight` → `ReaderSelectionHighlightStore` → SharedPreferences → `ReaderHighlightActivity` → edit/copy/delete/open → `EXTRA_HIGHLIGHT_POSITION_UTF16` → Canvas sourceLayoutMap/legacy paragraph restore。
- 回归源码：新增 `ReaderHighlightManagementTest` 覆盖旧三/四字段、第五字段 round-trip、note/excerpt、identity key、manager CRUD/manifest/菜单入口和 Canvas/fallback 定位。
- 边界：只管理用户手动 selection highlights，不把自动关键词 HighlightRule 混入列表；不创建第二套数据库、不做全库批量迁移、不改书源正文/缓存、不删除 WebView fallback。旧记录仅在其章节正文已正常加载且所有范围均可校验时按章惰性补齐摘录字段。上游 Room `BookHighlight` 未复制为第二数据源，继续以 Badcat 现有 per-chapter SharedPreferences 为唯一 owner。
- 状态：生产代码、回归源码与必需索引/quick-start 已同步；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。下一条第二类专属编号：610。
