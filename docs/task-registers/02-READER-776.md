# 第二类专属编号 776｜迁移水平排版下 text-orientation:mixed 默认声明

- 日期：2026-12-28；基于 main `fc5135bf51a44f88a7841a6b451cf54de37e228a`；承接任务775；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- ReaderCssDocument 用户 CSS 白名单/native projection 与 HTML Spanned parser 未接入 `text-orientation`；显式 `mixed` 在当前水平排版中不改变字形方向，却仍触发整段 fallback。
- 现仅接受 `text-orientation:mixed`，作为水平 `writing-mode:horizontal-tb` 下的 no-op；不改变字符、StaticLayout 度量、Canvas 列或 UTF-16 source/layout map。
- `upright`、`sideways`、旧式 `use-glyph-orientation` 与 `inherit` 继续 fail-closed。竖排 writing-mode 仍不受支持。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser 的 mixed no-op marker → measured producer → Canvas columns。
- JVM projection 覆盖 mixed 接受与其它值拒绝；Android parser 覆盖 inline/stylesheet、水平 writing-mode、no-op marker、source/layout UTF-16 长度及其它值拒绝；producer 覆盖 native CSS projection 到 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `TextChapterLayout` 使用水平 StaticLayout/Spanned 页面模型；本任务只接受水平模式下不改变字形方向的 mixed 初始值。
- 竖排布局与 upright/sideways glyph orientation 仍走旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
