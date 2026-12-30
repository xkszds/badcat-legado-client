# 第二类专属编号 760｜将显式默认断行声明迁入 Canvas

- 日期：2026-12-28；基线 main：f342b243a9bca5e78be44cf4e325c32b61e9166a；承接任务759；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：显式声明 `word-break:normal` 与 `overflow-wrap:normal` 原先未进入原生 CSS gate/parser，导致仅重申默认断行行为的章节整章回退。
- 迁移：native gate 与 Spanned parser 仅接受这两个属性的 `normal` 值，作为有效无绘制语义声明；正文仍由 StaticLayout 测量、Canvas 列投影及 UTF-16 source/layout map 负责。
- 边界：`break-all`、`keep-all`、`anywhere`、`break-word` 继续 fail-closed；不宣称 Android 与浏览器所有 Unicode 断行算法完全等价，不删除 WebView fallback。
- 回归源码覆盖 JVM gate、Android parser/source map 和 measured HTML producer；仅静态复核，未运行构建/测试/CI。
