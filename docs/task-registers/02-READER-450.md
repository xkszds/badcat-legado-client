# 第二类专属编号 450｜修正 Canvas 段落锚点的过时 renderer 注释

- 日期：2026-12-24；基于 main `517395cc65fc82157098dc58354e22cdff8be77f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 449。
- 根因：`NativeReaderParagraphAnchor` 的 KDoc 仍称该锚点供 optional paragraph-list renderer 使用；任务 438 已退役该 RecyclerView renderer，实际调用链仍由 Canvas 读取当前位置并生成稳定段落身份/viewport offset，供视口与书签恢复。
- 修复：仅修正 KDoc，明确锚点服务于原生 Canvas 视口/书签恢复，并继续复用 source map 与朗读段落身份；不改解析、位置映射、进度或 WebView fallback 行为。
- 调用链核对：`SourceChapterActivity.nativeParagraphViewportSnapshot()` 在当前 native page layout 有效且 source length 匹配时调用该 resolver，传入 Canvas 的 currentChapterPositionUtf16、source map、ReadAloudTextMap paragraphs 和真实 viewport offset；现有 JVM tests 覆盖标题偏移、source map、段落边界、offset 保留及空段落。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的阅读器仍以 ReadBookActivity/ReadView 作为正文阅读宿主；本次只是修正 Badcat 自定义锚点注释，不声称上游存在同名 API。
- 状态：生产行为与测试均未改变；完成源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 451。
