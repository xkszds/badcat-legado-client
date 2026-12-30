# 第二类专属编号 790｜收紧 CSS box shorthand 数值上限与 inline fail-closed

- 日期：2026-12-28；基于 main c271319883a1997331cfd1ce04e09dc8ca434fc8；承接任务789；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 根因与生产修复

- ReaderCssDocument.isNativeBoxInsetValue 原先仅用正则检查单位，未限制数值；Spanned parser 的 parseCssBoxInsetPx 已限制 4096，造成 projection 接受 4097px/pt、实际 parser 又拒绝的契约不一致。现在 projection 同样要求有限、非负且不超过 4096 CSS 单位；非零 unitless 与非零百分比仍拒绝，零百分比仅按 shorthand/right no-op 规则接受。
- HTML normalizer 的 block gate 原先只覆盖 text-indent 与 left/top/bottom longhand；margin:4px 0、padding:4px 0 这类右侧为零但仍含其他边几何的 shorthand，可能在 inline span 上绕过 block-only 约束。现在按解析后的最终盒模型几何判断：任何非零边几何在 inline 上 fail-closed；全零 shorthand/right no-op 仍可保留为 no-op，不误伤无布局效果的声明。
- profile→Canvas 测试改为通过 margin:0 24px; padding:0 12px 验证真实 shorthand 投影、parser additionalCss、StaticLayout reflow 和 Canvas columns；原有 unsupported CSS 测试改用非零百分比，避免把现在已支持的 padding shorthand 当作负例。

## 回归

- JVM projection：4096px 边界值接受，4097px/4097pt 被拒绝。
- Parser instrumentation：4096px 边界值接受，4097px/4097pt 被拒绝；inline span 上 margin:4px 0 因 block inset fail-closed，全零 margin:0 no-op 仍可接受。
- Profile→Canvas instrumentation：用 shorthand 经过 native projection、parser 与 measured producer，确认真实换行收窄；unsupported 非零百分比仍回退。

## 验证边界

- 源码和回归源码已更新；未运行 Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
- 不删除旧阅读器主体或 WebView fallback；未访问服务器、未修改原始 APK/原始数据或 workflow。
