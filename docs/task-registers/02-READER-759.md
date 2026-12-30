# 第二类专属编号 759｜将 CSS white-space: normal 显式兼容迁入 Canvas

- 日期：2026-12-28；基线 main：b04f3f4a7702715fec8bb275371727a70d96bef9；承接任务758；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧 WebView reader document 默认对 `.reader-paragraph` 声明 `white-space:normal`，CSS profile sanitizer 也允许该属性；native CSS projection/parser 却将它视为 unsupported，导致显式重申默认排版的规则整章回退。
- 迁移：native CSS gate 仅接受 `white-space:normal`；HTML CSS parser 将其识别为无额外绘制 Span 的有效语义声明，复用 Canvas 现有 source-mapped whitespace collapse。文本映射将空格、tab、CR/LF、form-feed 归一为空格并折叠连续空白；NBSP 保留，不改变 UTF-16 source/layout map。
- 安全边界：`pre`、`pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 仍 fail-closed；HTML `<pre>` 元素也保留 WebView fallback，避免折叠其制表符与连续空格。
- 回归源码：JVM native CSS projection 覆盖 normal 接受及其他模式拒绝；Android parser 覆盖 stylesheet、连续空白、实体 tab、NBSP 和 source map；measured HTML producer 覆盖显式 normal 保持 Canvas complete。仅静态复核，未运行构建/测试/CI。
