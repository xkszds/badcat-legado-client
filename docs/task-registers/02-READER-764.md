# 第二类专属编号 764｜迁移预格式文本的 CSS 八空格 TAB 停靠点

- 日期：2026-12-28；基于 main `465386ac9c5e86e32226c868d6a50010df79dfb7`；承接任务763；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与生产修复

- HTML/CSS 预格式文本（HTML `<pre>`、CSS `white-space:pre-wrap`）保留 TAB 字符，但原生 `StaticLayout` 未配置 TabStopSpan 时采用 Android 默认 20 px TAB 间隔，与 CSS 默认 `tab-size:8`（八个当前字体空格 advance）不一致。
- 在 `LegadoPageHtmlLayoutProducer` 实际 measured Spanned 生产链中、创建 StaticLayout 之前，为含 TAB 的每个段落添加显式 `TabStopSpan.Standard` 停靠点；停靠点间隔由该段 TAB 位置全部 `MetricAffectingSpan` 应用后的 TextPaint 计算，即八个空格宽度。
- 不插入 WORD JOINER、NBSP 或占位字符，不改变正文字符、可见文本、UTF-16 长度、章节坐标或 source/layout map。
- 同段落 TAB 若对应有效字体度量不一致，或停靠点数量超出有界上限，生产器返回明确 unsupported reason，保留 WebView fallback，不把一个字体的 tab grid 静默应用到另一种字体。

## 实际调用链

HTML parser 保留 TAB → source/layout map 一对一映射 → CSS/HTML font MetricAffectingSpan → measured producer 解析每个 TAB 的实际字体空格宽度 → 每段添加 CSS 八空格 TabStopSpan → StaticLayout → measured HTML columns → Canvas。

## 回归源码

- StaticLayout instrumentation：`A\tB` 中 B 的水平位置等于八个空格的测量宽度，不再使用 Android 默认 20 px。
- Producer instrumentation：真实 `<pre>A\tB</pre>` 保持 native complete，source UTF-16 长度与 measured layout 字符数一致。
- 混合字体度量：同段 TAB 的空格 advance 不一致时 helper 返回 null，锁定 fail-closed。

## 验证与边界

- 仅迁移 CSS 默认八空格 TAB 停靠点；显式 CSS `tab-size` 仍未纳入 native CSS 白名单，继续 fail-closed。
- 本任务不实现 CSS `white-space:pre` 的长行不换行语义；不改变 pre-wrap 自动换行和 pre-line 水平空白折叠。
- 仅源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体和 WebView fallback 保留。
