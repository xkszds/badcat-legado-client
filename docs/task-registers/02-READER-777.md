# 第二类专属编号 777｜迁移 text-align-last:auto 默认对齐声明

- 日期：2026-12-28；基于 main `2fc5f61319b795eb61b41277a703dfddaff8f9fd`；承接任务776；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- ReaderCssDocument 用户 CSS 白名单/native projection 与 HTML Spanned parser 未接入 `text-align-last`；显式初始值 `auto` 本身不新增对齐策略，但此前会导致整段 CSS fail-closed。
- 现仅接受 `text-align-last:auto`，并作为 no-op marker；其默认行为跟随 `text-align`，Canvas 已对段落最后一行不执行 FullJustifySpan，因此不改变现有行对齐、文本、StaticLayout 度量或 UTF-16 source/layout map。
- `start`、`end`、`left`、`right`、`center`、`justify` 与 `inherit` 继续 fail-closed；显式覆盖最后一行对齐仍需单独实现。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser auto no-op marker → measured producer → Canvas columns。
- JVM projection 覆盖 auto 接受与非默认值拒绝；Android parser 覆盖 inline/stylesheet、marker、source/layout UTF-16 长度与非默认值拒绝；producer 覆盖 text-align:justify + text-align-last:auto 组合进入 measured Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的章节布局仍基于 Spanned/StaticLayout 分行；本地 Canvas 已将段落末行与中间行区分，auto 仅保留 CSS 默认跟随行为。
- 非 auto 的最后一行对齐策略尚未原生实现，继续使用 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
