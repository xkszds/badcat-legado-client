# 第二类专属编号 774｜迁移 hyphens:manual 的无软连字符安全子集

- 日期：2026-12-28；基于 main 4b9053be7c582c2fcfe7a1df41c59380eb0994d3；承接任务773；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument native CSS projection 接入 hyphens，仅放行 CSS 初始值 manual；parser 通过带 nesting depth 的 CssHyphensManualSpan 记录声明。none/auto/inherit 不通过 native gate/parser。
- CSS hyphens:manual 在没有软连字符 U+00AD 时与当前 StaticLayout 默认断词行为一致，可直接走 Canvas；一旦实际 Spanned 内容含 U+00AD，producer 明确 fail-closed，避免 Android 与浏览器对 discretionary hyphen 的断行/显示差异造成正文列、进度锚点或 source/layout UTF-16 偏移。
- 不插入或删除字符；source/layout map 与章节坐标保持不变。

## 回归源码

- JVM CSS projection 覆盖 manual 接受及 none/auto/inherit 拒绝。
- Parser instrumentation 覆盖 inline marker/depth 与其它值拒绝。
- Producer instrumentation 覆盖无软连字符进入 Canvas、含软连字符回退。

## 边界

- 仅迁移无 U+00AD 的 hyphens:manual；含软连字符、hyphens:none/auto 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。