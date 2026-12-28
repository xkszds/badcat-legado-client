# 第二类专属编号 767｜迁移 white-space:pre / nowrap 的空白与受限不换行语义

- 日期：2026-12-28；基于 main `2351c648df557a283aa5ae31892a7a47a430ec55`；承接任务766；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链修复

- native CSS projection 与 HTML CSS parser 同步接受 `white-space:pre`、`white-space:nowrap`。前者保留空格/TAB/显式换行；后者按 normal/nowrap 规则折叠连续空白和换行。
- HTML5 活动 DOM 中的 `<pre>` 注入最低优先级 user-agent 默认 `white-space:pre` marker；stylesheet/profile 和 inline author declarations 仍按 specificity/order/important 覆盖。template、SVG、MathML 与 noscript 内的伪 pre 不触发默认 marker。
- Spanned white-space marker 传入 source-map-aware walker；原有 UTF-16 映射继续负责实体、CRLF、折叠空白和 TAB 的源坐标，不插入可见字符。
- measured producer 在实际 StaticLayout 建成后按每个字符的最深 CSS marker 找出有效 pre/nowrap run；逐显式换行段检查是否被 viewport 强制拆到多行。没有发生内部折行时直接走现有 StaticLayout → measured columns → Canvas；若 viewport、字体、margin 或嵌套布局导致内部折行，则整块返回明确 `html-white-space-no-wrap-overflows-viewport`，由既有 WebView fallback 保持原语义，不把错误换行显示给用户。

## 回归源码

- JVM CSS projection 覆盖 pre/nowrap 接受及 break-spaces/inherit 拒绝。
- Parser instrumentation 覆盖 CSS pre 保留空白、nowrap 折叠、默认 HTML pre marker、author CSS normal 覆盖默认 pre，以及 marker 存在。
- Producer instrumentation 覆盖 viewport 内 pre/nowrap 进入 Canvas、超宽 HTML pre 明确回退；既有 source/layout UTF-16 与 TAB 回归继续覆盖。

## 边界与后续

- 本项把 viewport 内不发生内部换行的 pre/nowrap 内容接入 Canvas；纯 LTR、纯 no-wrap block 的超宽长行测量与横向平移已由后续任务769/770接管。mixed normal/pre、RTL 与特殊水平布局仍保留 WebView 兼容路径。
- `white-space:break-spaces` 仍 fail-closed；不删除旧 renderer/WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
