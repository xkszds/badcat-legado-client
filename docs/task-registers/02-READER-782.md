# 第二类专属编号 782｜恢复任务779的无阴影与零边框默认值

- 日期：2026-12-28；基于 main 当前任务781；修复任务779能力被后续提交回退的问题；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与修复

- 任务779曾迁移 `box-shadow:none`、零 `border-radius` 与零 `border-width`，但后续 unicode-bidi 变更将它们从 native supported/value gate 与 Spanned parser 删除，并移除对应 JVM/parser 回归；CSS profile allowlist 和任务779既有 Canvas producer 回归仍保留，造成 CSS profile → parser → measured Canvas 的生产链断裂。
- 恢复 native supported set/value gate 与 parser no-op marker；仅接受 `box-shadow:none`、`border-radius:0|0px|0pt|0%`、`border-width:0|0px|0pt`。可见阴影、非零圆角/宽度和其它语法继续 fail-closed。
- 恢复 JVM projection 与 parser instrumentation 回归，沿用已有 profile-to-Canvas producer 回归。

## 边界

- 不创建绘制/度量 span，不改变正文、布局几何或 UTF-16 source/layout map；不扩大任务779支持范围。
- 仅静态核对源码与调用链，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。