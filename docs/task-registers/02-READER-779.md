# 第二类专属编号 779｜迁移无阴影与零边框几何默认值

- 日期：2026-12-28；基于 main `394d6f7f008c1d5ec3e1b7d0a7e366f084f24f55`；承接任务778；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- `box-shadow`、`border-radius`、`border-width` 已在用户 CSS profile 白名单，但 native projection/parser 未接入；显式无阴影、零圆角、零边框宽度声明不改变当前 Canvas 输出，却会触发整段 fallback。
- 现仅接受 `box-shadow:none`、`border-radius:0|0px|0pt|0%`、`border-width:0|0px|0pt`，通过带 nesting depth 的 `CssDefaultNoOpSpan` 保留声明范围；不创建绘制/度量/裁切 span，不改变文本、几何或 UTF-16 source/layout map。
- 可见阴影、非零圆角/边框宽度及不在安全语法内的复合值继续 fail-closed。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser no-op markers → measured producer → Canvas columns。
- JVM projection 覆盖安全默认值接受与非默认值拒绝；Android parser 覆盖 marker、source/layout UTF-16 长度和非默认值拒绝；producer 覆盖三个默认声明组合进入 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 Spanned/StaticLayout 章节测量不受这些 no-op 声明影响；本地仅保留 CSS 声明范围以便级联与审计。
- 非零阴影、圆角和边框绘制仍未迁移，继续使用旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
