# 第二类专属编号 758｜将 CSS hanging text-indent 从旧 WebView 迁入 Canvas

- 日期：2026-12-28；基线 main：ff586c8efba579656de95da7e1f51fb5dcfcc38a；承接第二类任务 757；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧兼容缺口：旧 WebView 支持 CSS `text-indent: <length-percentage> hanging`，当前 native CSS gate/parser 只支持首行缩进；合法 hanging 声明导致整段 HTML 回退旧 renderer。
- 迁移：native gate 与 HTML parser 允许有界 px/pt/em/% 数值及前置/后置单个 `hanging` 标记；px/pt 直接映射为 `LeadingMarginSpan.Standard(first=0, rest=indent)`，em 按元素最终继承字号解析，百分比按 HTML 容器宽度解析。通过现有 Spanned → StaticLayout → measured HTML columns → Canvas 生产链生效，正文 UTF-16/source map 不变。
- 明确边界：`each-line`、未知/重复标记、缺失数值、超界单位继续 fail-closed；不删除 WebView fallback 或旧阅读器主体。
- 回归源码：JVM CSS profile native gate 覆盖语法接受/拒绝；Android parser 覆盖 token 顺序、单位、级联重置与 UTF-16/source map；HTML layout producer 覆盖首行不缩进、续行缩进和源长度不变。按用户当前授权仅静态复核，未运行构建、测试、APK 或 CI。
