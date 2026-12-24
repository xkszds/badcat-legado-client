# 第二类专属编号 479｜相同语义列的稳定 occurrence 身份

- 日期：2026-12-24；基线 main `c96d512ce649f89a3e9e89522e48f2868c4bd95d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类继续按“先完整迁移旧 Badcat 阅读器、再建设多阅读器平台、最后做 UI”的顺序；本任务仍属于旧阅读器 TalkBack/Canvas 无障碍迁移，不启动平台空壳或新 UI。固定上游 `TextChapterLayout.kt` 使用不可变的 TextPage/TextLine/columns 图和 UTF-16 chapterPosition；本地发布的 `LegadoPageTextChapter` 冻结 page/line/column 列表，chapter 生命周期内这些索引稳定。
- 根因：Task478 的 identity 已按类型、range 和语义字段精确区分，但如果同一测量章节内两个不同列恰好具有完全相同的类型、chapter range 和全部语义字段（例如同位置重复资源/按钮实例），data-class key 仍会把它们合并为同一虚拟节点。仅凭 URLSpan 的 range/URL 对同一链接应继续合并，不能给每个可见 glyph 追加 viewport 相关身份。
- 修复：增加不可变章节图中的 `Occurrence(pageIndex,lineIndex,columnIndex)` 作为非 URLSpan 目标的 identity 组成部分；生产 `appendTarget` 以已存在的 page/line/column 索引构造 occurrence。图片、按钮、评论以及无原始 URLSpan 的 HTML fallback 即使语义字段完全相同，也会按实际列实例分配不同 ID。具有原始 URLSpan start/end/URL 的链接继续只按 span 语义身份合并，不将当前可见 glyph/first visible line 纳入 key，避免滚动时 ID 改变。
- 稳定性：chapter page/line/column 是 immutable published graph 的地址，不是屏幕 x/y 或当前 viewport 序号；滚出/重入时同一列拿回相同 ID。换章/清章清空映射但 ID 计数器不回收，旧 ID 不会被新章节立即复用。
- 回归源码：helper JVM tests 覆盖同语义同坐标不同 occurrence 的唯一性与重复查询稳定性，并锁定 URLSpan identity 不受 glyph occurrence 影响；reader contract 检查生产 occurrence 接线及 URLSpan/图片/按钮/评论身份策略。
- 边界：Occurrence 对同一个 immutable chapter graph 唯一；若未来某个 producer 在同一 page/line/column slot 生成多个需要独立暴露的交互对象，必须在该 producer 提供更细的 stable child ordinal，而不是引入屏幕坐标。此轮未改变分页、正文 UTF-16 坐标或 TalkBack 焦点策略。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 和任务登记同步；仅静态源码/上游契约复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 480。
