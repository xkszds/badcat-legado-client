# 第二类专属编号 780｜迁移 background-image:none 默认声明

- 日期：2026-12-28；基于 main `7d47e651eb02767d818e0d1f7d662b80937c3e64`；承接任务779；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- 用户 CSS profile 白名单与 native projection/parser 未接入 `background-image`；显式初始值 `none` 不生成背景图层、不改变内容或布局，却会导致整段 CSS fallback。
- 现仅接受 `background-image:none`，通过 `CssDefaultNoOpSpan` 保留 CSS nesting depth 与声明范围；不创建图片、绘制或度量 span，不改变正文、StaticLayout、资源请求或 UTF-16 source/layout map。
- `url(...)`、渐变和 `inherit` 继续 fail-closed；背景图片资源解析、加载、裁切和绘制尚未迁移。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser none no-op marker → measured producer → Canvas columns。
- JVM projection 覆盖 none 接受与 URL/gradient/inherit 拒绝；Android parser 覆盖 inline/stylesheet、marker、source/layout UTF-16 长度及非 none 值拒绝；producer 覆盖 native CSS profile 到 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的章节正文仍由 Spanned/StaticLayout 测量；本任务只接受不产生背景资源层的 CSS 初始值。
- 实际背景图层与渐变的解析/加载/绘制仍使用旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
