# 第二类专属编号 778｜迁移 unicode-bidi:normal 显式默认声明

- 日期：2026-12-28；基于 main 3d8c563fc5531c692e1c8b00c4489a756656803e；承接任务777；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 用户 CSS allowlist/native projection 与 HTML Spanned parser 接入 unicode-bidi:normal，作为不创建 embedding/isolation 状态的 no-op；parser 通过 CssDefaultNoOpSpan 保留属性与 CSS nesting depth，inline/stylesheet 可进入 Canvas measured pipeline。
- embed、bidi-override、isolate、isolate-override、plaintext、inherit 继续 fail-closed；当前 Canvas 没有这些模式的 bidi run 模型。
- 不创建方向或绘制 span，不改变字符、source/layout UTF-16 map、章节位置或 measured columns。

## 回归源码

- JVM CSS projection 覆盖 normal 接受及 embed/override/isolate/plaintext/inherit 拒绝。
- Parser instrumentation 覆盖 inline/stylesheet no-op marker 与其它值 fail-closed。
- Producer instrumentation 覆盖显式 unicode-bidi:normal 的 measured Canvas columns。

## 边界

- 仅迁移 unicode-bidi:normal；需要 embedding/override/isolation/plaintext 的值仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。