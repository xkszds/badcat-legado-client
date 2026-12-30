# 第二类专属编号 773｜迁移 direction:ltr 的纯 LTR 安全子集

- 日期：2026-12-28；基于 main 8553fc9027af7c01620ea54c331ab3c4620c7580；承接任务772；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 已允许 direction 属性，但 native CSS projection 的 supported/value gate 尚未接入；现在只接受 direction:ltr，并以带 CSS nesting depth 的 CssDirectionLtrSpan 记录有效声明。
- direction:ltr 与原生默认方向一致的前提是 block 不含 RTL strong codepoints 或 bidi embedding/override/isolate controls。measured producer 在 StaticLayout 前扫描实际 Spanned 文本；纯 LTR 内容继续 Canvas，含 RTL/bidi 控制的内容明确 fail-closed，避免 Android first-strong 方向与 CSS 强制 LTR 不一致。
- direction:rtl、auto、inherit 不通过 native CSS gate；不伪造方向 marker、不改正文字符、不改变 source/layout UTF-16 map。

## 回归源码

- JVM CSS projection 覆盖 direction:ltr 接受与 rtl/auto/inherit 拒绝。
- Parser instrumentation 覆盖 inline ltr marker/depth 与 rtl 拒绝。
- Producer instrumentation 覆盖纯 LTR 进入 Canvas、Arabic/RTL 内容使用兼容 fallback。

## 边界

- 仅迁移无 RTL/bidi 控制内容的 direction:ltr；direction:rtl、混合双向文本、bidi 控制符仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。