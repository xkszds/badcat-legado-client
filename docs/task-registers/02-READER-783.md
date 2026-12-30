# 第二类专属编号 783｜迁移 background-clip:border-box 默认值

- 日期：2026-12-28；基于 main 212e9955284e35fc73c9212ff5206a8745e948dc；承接任务782；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument allowlist/native projection 接入 background-clip，仅放行 CSS 初始值 border-box；HTML Spanned parser 将声明记录为 CssDefaultNoOpSpan，inline/stylesheet 均可进入 Canvas measured producer。
- border-box 不改变当前 Canvas 的矩形默认绘制或文本度量；不创建裁切/替换 span，不修改正文字符及 source/layout UTF-16 map。
- padding-box/content-box/text 等实际改变背景绘制边界的值继续 fail-closed。

## 回归源码

- JVM CSS projection 覆盖 border-box 接受与 padding-box/content-box/text/inherit 拒绝。
- Parser instrumentation 覆盖 inline/stylesheet no-op marker 及其它 clip 值拒绝。
- Producer instrumentation 覆盖 background-image:none + background-clip:border-box 组合进入 measured Canvas columns。

## 边界

- 仅迁移默认 border-box；其它 clip geometry 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。