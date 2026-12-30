# 第二类专属编号 779｜迁移 text-emphasis-style:none 默认声明

- 日期：2026-12-28；基于 main `7d47e651eb02767d818e0d1f7d662b80937c3e64`；承接任务778；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- ReaderCssDocument 用户 CSS 白名单/native projection 与 HTML Spanned parser 接入 `text-emphasis-style:none`，通过 `CssDefaultNoOpSpan` 保留声明属性与 nesting depth。
- none 不绘制强调标记、不创建度量 span，不改变正文、StaticLayout 或 UTF-16 source/layout map；filled/open/dot/circle/sesame/double-circle/inherit 继续 fail-closed。
- 实际强调标记绘制、方向和位置仍需单独原生实现，当前走 WebView fallback。

## 回归源码

- JVM projection 覆盖 none 接受及可见强调标记值拒绝。
- Parser instrumentation 覆盖 inline/stylesheet、no-op marker、source/layout 长度与非 none 值拒绝。
- Producer instrumentation 覆盖 native measured Canvas columns。

## 边界

- 仅迁移无标记的初始值 none；可见强调标记继续 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。
