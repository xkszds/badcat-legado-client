# 第二类专属编号 785｜迁移零 margin/padding shorthand 与右侧零值

- 日期：2026-12-28；基于 main `ab6082e31976524c97792d3d5613c0062d1739cf`；承接任务784；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- ReaderCssDocument native projection 与 HTML Spanned parser 接入 margin:0/0px/0pt/0%、margin-right 同值，以及 padding:0/0px/0pt/0%、padding-right 同值。
- shorthand 按 CSS 声明顺序重置 parser 已解析的 left/top/bottom inset；随后出现的 longhand 仍可覆盖，先出现的 longhand 会被后续 shorthand 清零。right 方向仅接受零值，不引入未实现的 trailing inset。
- 所有零值记录为 CssDefaultNoOpSpan；不插入空格/字符，不改变盒子宽度、段落测量或 UTF-16/source-layout map。非零 right inset 与非零 shorthand 继续 fail-closed。

## 回归源码

- JVM CSS projection 覆盖零 shorthand/right side 接受与非零值拒绝。
- Parser instrumentation 覆盖 no-op marker、shorthand/longhand 声明顺序和非零值 fail-closed。
- Producer instrumentation 覆盖 margin/padding 零 shorthand 与 right-side 零值组合进入 Canvas。

## 边界

- 仅迁移零值；非零 margin-right/padding-right 与非零 margin/padding shorthand 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。
