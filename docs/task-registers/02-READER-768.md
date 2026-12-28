# 第二类专属编号 768｜迁移 break-spaces 的安全空白子集到 Canvas

- 日期：2026-12-28；基于 main `744e0343ed47c8961e2a7e9b7dca21d4462cc391`；承接任务767；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- native CSS projection / HTML parser 接受 `white-space:break-spaces`，source-layout walker 保留普通空格、TAB、显式换行和 form-feed，不执行 normal/nowrap 折叠。
- measured producer 只在 Android StaticLayout 的普通空格断行能等价表达时发布 Canvas：有效 break-spaces run 仅允许不发生自动折行的孤立行内 U+0020 空格；连续/行首/行尾空格、自动折行落在保留空格后、TAB 与 form-feed 均明确回退，避免丢失 CSS 的逐空白断行机会和 trailing-space hanging 宽度语义。
- nested white-space marker 按最深 CSS 深度判定；子元素 normal/pre-wrap 等覆盖不会被父元素 break-spaces 错误扩张。source/layout UTF-16 映射保持原样。

## 回归源码

- JVM native CSS projection 接受 break-spaces。
- Parser instrumentation 验证原始连续空格保留及 break-spaces marker。
- Producer instrumentation 验证无自动折行的孤立内部空格可进入 Canvas；若自动折行落在保留空格后，或出现连续/行首/行尾空格，则明确走 WebView fallback。

## 边界

- 这是保守的原生子集，不宣称完整 CSS break-spaces。连续/边界空格、自动折行落在保留空格后、TAB、form-feed 仍走既有 WebView 兼容路径；旧 renderer/fallback 保留。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
