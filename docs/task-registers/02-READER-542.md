# 第二类专属编号 542｜CSS oblique 字体样式不得误映射为 italic

- 日期：2026-12-25；基线 main：6943ff61ec5e306c1663d5ffa23b3ece52b37f81；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：Task541 已限制 @font-face 描述符，但字体样式值解析仍把 `font-style: oblique` 当成 `italic`。CSS oblique 与 italic 是不同的字体匹配样式；原生 Typeface 桥只保存 Boolean italic，无法表达 oblique 斜体角度或区分 oblique face。静默映射会选错字体并改变字形度量。
- 修复：`font-style` 仅接受 normal/italic；plain oblique 以及带角度的 oblique 值均 fail-closed，布局保留旧 WebView fallback。未改变标准 italic、normal、字重匹配或 URL fallback。
- 上游契约：固定 Legado `TextChapterLayout.kt`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）通过 Android Spanned/Typeface 字体样式进入正文测量；Badcat 的 @font-face 预加载是原生额外适配。Android Typeface Boolean italic 无法保留 CSS oblique angle，因此不能将其当作等价 italic。
- 回归源码：新增 JVM 用例覆盖 oblique、oblique 10deg、oblique -12deg 均被拒绝；既有 normal/italic 及字体权重选择用例保留。
- 状态：生产代码、JVM 回归、阅读器索引、quick-start、418 退役审计和 CSS 支持说明已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
