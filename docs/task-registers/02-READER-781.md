# 第二类专属编号 781｜迁移无背景图层时的 background 默认值

- 日期：2026-12-28；基于 main `6c55ca46665756e55f43927a175c3a901eb97c5d`；承接任务780；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- CSS profile/native projection/parser 先前只支持 `background-image:none`，但同一无图层场景下显式初始值 `background-repeat:repeat`、`background-position:0% 0%`、`background-size:auto`、`background-attachment:scroll`、`background-origin:padding-box` 仍触发整段 fallback。
- 现仅接受上述五个 background 子属性的初始值，并通过 `CssDefaultNoOpSpan` 保留声明范围；与 `background-image:none` 组合时不创建图片图层、资源请求、绘制或度量状态，不改变正文/StaticLayout/UTF-16 source-layout map。
- 非默认 repeat/position/size/attachment/origin 值继续 fail-closed；实际背景图片 URL 与渐变仍不支持。

## 生产调用链与回归源码

- CSS profile allowlist → native projection value gate → inline/stylesheet cascade → Spanned parser no-op markers → measured producer → Canvas columns。
- JVM projection 覆盖六个默认声明接受及非默认值拒绝；Android parser 覆盖每项 marker、source/layout UTF-16 长度及非默认值拒绝；producer 覆盖六项组合进入 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的章节正文仍由 Spanned/StaticLayout 测量；这些默认 background layer 子属性在无背景图像时不改变正文排版。
- 背景图片资源解析、加载、裁切和绘制仍走旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
