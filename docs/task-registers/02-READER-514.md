# 第二类专属编号 514｜修复正文图片朗读占位符及多图片 UTF-16 偏移

- 日期：2026-12-24；基线 main `f7096c7274a2045a1ef51533c1b39c2ac8ffbcd2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与上游依据：复核 AGENTS.md、第二类必读路线、五大类边界、第二类索引、quick-start、Task513、Task418 退役审计及固定上游 `TextChapterLayout.kt` / `ChapterProvider.kt`。上游 ChapterProvider 明确将图片占位符 `袮` 替换为 `祢`，评论按钮使用 `꧁`；HTML ImageSpan 使用 object-replacement placeholder。
- 根因一：Task512 的 `LegadoPageAccessibilityLineText.IMAGE_PLACEHOLDERS` 只包含 `袮`、`꧁` 和 U+FFFC；普通 TEXT 正文在实际生产布局前已按 pinned upstream 语义把 `袮` 规范化为 `祢`，因此 Canvas 主 View 仍可能把内部 `祢` 字符朗读出来。Task512 原测试使用未规范化的 `袮`，没有覆盖生产中的实际字符。
- 根因二：图片 alt 替换按 chapter offset 升序直接修改 String；较早图片 alt 展开为多个 UTF-16 单元后，会移动后续 placeholder 的字符串下标，导致同一行后续图片无法命中或替换错误。
- 修复：识别原始 `袮`、上游规范化后的 `祢`、评论 `꧁` 和 HTML U+FFFC；保留图片列表的章节顺序用于空文本 fallback，实际字符串替换按反向 offset 执行，避免较早 alt 扩展改变后续原始坐标。Activity/ReaderView 的生产调用链不变。
- 回归源码：更新 JVM helper tests，覆盖 emoji 前缀下 UTF-16 offset、多张 inline 图片、alt trim、替换长度扩展、评论占位符、HTML object replacement、原始/规范化字符和缺失 alt fallback；扩展 reader contract 锁定 reverse-offset 生产实现及 ReaderView 实际调用。
- 上游边界：只适配 pinned ChapterProvider 的既有占位符规范化语义，不改变 Legado 正文/分页/图片列模型或图片请求行为。
- 迁移边界：关闭 Canvas 主 View 正文可访问描述中普通 TEXT 图片规范化占位符遗漏及多图片坐标替换问题；不代表真实 TalkBack/OEM、CSS/HTML、DOM injection/AdMark 或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链、固定上游源码和回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 515。


## Task515 follow-up

- HTML alt side-channel 不再把相同 img[src] 合并成一个描述；每次出现保留独立 alt/null 槽位，producer 按同 source 的 ImageSpan 顺序消费。相关 parser、producer instrumentation 与 reader contract 已补，NOT RUN。
