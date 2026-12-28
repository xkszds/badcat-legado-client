# 第二类专属编号 775｜迁移 unicode-bidi:normal 显式默认声明

- 日期：2026-12-28；基于 main `195468cca29e844b8bb2772c0077449c3ad57b5e`；承接任务774；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- ReaderCssDocument 用户 CSS 白名单与 native projection 未接入 `unicode-bidi`；HTML Spanned parser 也未识别该属性，显式初始值 `unicode-bidi:normal` 因此触发整段 fail-closed fallback。
- 现在仅接受 `unicode-bidi:normal`，作为不创建 embedding/isolation 状态的 no-op 声明；用户 CSS profile、inline style 与 stylesheet 均可进入原生 parser，保持原始文本、StaticLayout 度量和 UTF-16 source/layout map 不变。
- `embed`、`bidi-override`、`isolate`、`isolate-override`、`plaintext`、`inherit` 仍 fail-closed。当前 Canvas 未实现这些 bidi run 模型。

## 生产调用链与回归源码

- CSS profile allowlist → native projection supported/value gate → inline/stylesheet cascade → Spanned parser normal no-op → measured producer → Canvas columns。
- JVM projection 覆盖 normal 接受与其它模式拒绝；Android parser 覆盖 inline/stylesheet、source/layout UTF-16 长度不变与非 normal 模式拒绝；producer 覆盖用户 CSS profile + direction:ltr 的真实 Canvas columns。

## 上游契约与边界

- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `ReadView` / `TextChapterLayout` 以 Spanned/StaticLayout 承载章节文本与分页；本地仅将 CSS 初始值 normal 作为无额外 bidi 状态的 no-op，不改变文本/位置契约。
- 不实现 bidi embedding、override、isolation 或 plaintext 算法；复杂双向语义继续使用旧 WebView fallback。旧阅读器主体与 WebView fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器、未修改原始 APK/原始数据。
