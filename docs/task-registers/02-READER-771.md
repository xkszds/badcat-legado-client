# 第二类专属编号 771｜将显式 writing-mode:horizontal-tb 默认声明迁入 Canvas

- 日期：2026-12-28；基于 main `8fbf5bf716eddad7cea22affb53159193acd7933`；承接任务770；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- `ReaderCssDocument` 已将 `writing-mode` 纳入 native CSS 属性 allowlist，但 HTML Spanned parser 没有对应分支；因此即使声明 `writing-mode:horizontal-tb`（与当前原生水平排版默认模式一致），也会被判为不支持并使整章回退 WebView。
- parser 现在仅接受 `horizontal-tb`，将其记录为有效 no-op CSS 声明，使只有该声明的元素也能通过 CSS span gate；不创建绘制/度量 span，不改变 StaticLayout 的水平行几何、正文字符、source/layout UTF-16 map 或阅读位置。
- `vertical-rl`、`vertical-lr`、`sideways-rl`、`sideways-lr` 与其它未识别值继续 fail-closed；不把竖排内容错误地伪装成水平排版，也不将 `direction`/双向文本语义纳入本任务。

## 生产调用链与回归源码

- native CSS projection → stylesheet/inline CSS declaration cascade → `parseCssSpanSpec` 的水平默认 no-op → Spanned/source-map → measured HTML producer → Canvas。
- JVM CSS projection 回归确认显式 horizontal-tb 保留在 native CSS。
- Android parser 回归覆盖 inline 与 stylesheet 声明、source-map UTF-16 长度不变及 vertical/sideways 拒绝。
- Android producer 回归确认显式 horizontal-tb 的正文仍产生完整 native measured columns。

## 边界

- 仅迁移与现有水平布局完全一致的显式默认声明；真正的 vertical/sideways writing mode 仍走 WebView fallback。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。
