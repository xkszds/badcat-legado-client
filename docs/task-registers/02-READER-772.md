# 第二类专属编号 772｜迁移 CSS text-transform:none 显式默认声明

- 日期：2026-12-28；基于 main 032de3f196d7a32b3da9b3cc686b20975348174d；承接任务771；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 已将 text-transform 纳入 native CSS allowlist，但 Spanned parser 缺少分支；显式 text-transform:none 即使与当前原生字形投影完全一致，也会导致 HTML CSS parse fail-closed。
- parser 现在仅接受 none，将其记为 no-op CSS 声明，使 stylesheet/inline CSS 的显式默认声明通过 native parser，不创建字符转换 span，不改变可见文本、正文 UTF-16、source/layout map 或阅读位置。
- uppercase/lowercase/capitalize/full-width 等实际改变字符映射的值继续 fail-closed，避免 Canvas 文本与源位置错位。

## 回归源码

- JVM CSS projection 覆盖显式 text-transform:none。
- Parser instrumentation 覆盖 inline/stylesheet none、source/layout 长度不变及其它视觉转换值拒绝。
- Producer instrumentation 覆盖 text-transform:none 的真实 HTML measured columns 进入 Canvas。

## 边界

- 仅迁移无视觉变化的 none；实际字符转换仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。