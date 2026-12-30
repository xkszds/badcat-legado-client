# 第二类专属编号 515｜HTML 同 URL 图片保留各自 alt 文本

- 日期：2026-12-24；基线 main `00d3b101ff07d454dcd568adbbdc1e1b9d14860e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：复核第二类必读路线、Task514、Task418 退役审计、HTML parser/producer 与固定上游 `TextChapterLayout.setTypeHtml()` 的 ImageSpan 逐个遍历语义。上游按每个 ImageSpan 的 source/章节位置生成独立 ImageColumn；Badcat 的 alt side-channel 必须保留 HTML 图片出现次数，不能只按 URL 合并语义。
- 根因：`LegadoPageHtmlSpannedParser.collectImageAltTexts()` 以 decoded img[src] 为 Map key，`putIfAbsent` 只保存同一 URL 的第一个 alt；`LegadoPageHtmlLayoutProducer` 再用 `parsed.imageAltTexts[source]` 给每个 ImageColumn 赋值。同一 HTML 中重复使用同一图片 URL、但 alt 不同的图片会全部读出第一张图片的描述；缺失 alt 的重复项也会因未占用序号而错位。
- 修复：将 side-channel 改为 `Map<String, List<String?>>`，按每个 source 的 HTML 出现顺序保存 alt（缺失/空白 alt 也保留 null 槽位）；producer 对每个 ImageSpan 按 source 维护 occurrence index，inline 与 standalone ImageColumn 都消费对应 occurrence 的 alt。图片尺寸、source URL、缓存和布局不变。
- 回归源码：Android parser test 覆盖相同 src 的多次出现、不同 alt、entity decode 与缺失 alt slot；HTML layout instrumentation 覆盖三张相同 src 的图片最终各自得到 First/Second/null；reader contract 锁定 parser 的 occurrence list 与 producer 消费索引。NOT RUN。
- 上游边界：pinned `TextChapterLayout.setTypeHtml()` 对每个 ImageSpan 按其 span position/source 单独建列；本任务只修复 Badcat HTML alt 元数据 side-channel 的 occurrence identity，不改 Legado HTML/分页模型。
- 迁移边界：关闭同 URL 重复 HTML 图片 alt 被合并的问题；不代表 HTML/CSS 全量等价、真实 TalkBack/OEM 或 WebView 全量退役。WebView fallback 保留。
- 验证边界：仅静态生产调用链、固定上游源码和回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 516。
