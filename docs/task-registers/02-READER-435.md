# 第二类专属编号 435｜原生 CSS font-feature-settings 映射到 TextPaint

- 日期：2026-12-24；基于 main `65919500ad2b803f39cdd68b15bfe91f38d9e8aa`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 434。
- 根因：Reader CSS profiles 的 WebView allowedProperties 接受 OpenType `font-feature-settings`，但 native allowlist 未接受；HTML parser 虽有 CssFontFeatureSpan（服务 font-variant），却没有解析直接 font-feature-settings 声明。合法的字体特性规则因此导致 native CSS projection 失败或无法进入 native span。
- 修复：把 `font-feature-settings` 纳入 profile/native allowlist；复用现有 CssFontFeatureSpan，解析 `normal` 或最多 16 个四字符 ASCII OpenType tag，支持默认值、on/off、0–65535 整数，拒绝重复 tag、非法 tag、超界值及任意函数表达式。measure/draw 共用同一 apply 逻辑；normal 在两个阶段都清空 feature settings，避免 metric mismatch。现有 TextPaintMetrics、HTML columns、Canvas draw 已传递 fontFeatureSettings，无需新平行模型。
- 上游/调用链：沿现有 `CssFontFeatureSpan → TextPaint.fontFeatureSettings → LegadoPageTextPaintMetrics → LegadoPageHtmlColumn → LegadoPageReaderView` 真实链路接通，不创建 helper-only 路径；sourceLayoutMap 不变。
- 回归：新增 native CSS projection 单测与 parser instrumentation，覆盖合法 feature tags、on/off 规范化、normal 的 measure/draw 一致、source offset 保持及非法/重复/超界值 fail-closed。
- 边界：仅支持安全子集 OpenType tags；其他 CSS 仍按原 fail-closed WebView fallback，不删除 WebView。
- 状态：生产 allowlist/parser/span 与 unit/instrumentation 源码已补；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 436。

