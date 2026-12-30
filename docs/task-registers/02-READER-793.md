# 第二类专属编号 793｜将 MathML mfenced 自定义括号与分隔符迁入 Canvas

- 日期：2026-12-28；基线 main：`34fdc7903528ba008ce046b790be7e361fa1327f`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器差异：WebView/浏览器按 MathML `mfenced` 的 `open`、`close`、`separators` 属性呈现公式；新 Canvas 已支持默认圆括号与逗号，但把任意 `mfenced` 属性拒绝为 unsupported，导致方括号、花括号及自定义分隔公式仍回退 WebView。
- 生产迁移：MathML HTML5 tracked prepass 对 `open/close/separators` 做属性白名单和有界校验（每项最多 8 个 UTF-16 单元、拒绝控制字符与代理项；分隔符忽略空白）；将每个活动 mfenced 配置按 DOM 顺序传递给 TagHandler。TagHandler 在现有 MathMlGeneratedSpan/source-map synthetic anchor 路径生成自定义开/闭符号与分隔符，分隔符按 MathML 规则逐项消费，超出配置长度时重复最后一个分隔符。空字符串可显式抑制对应符号；未知属性、超限或控制字符仍 fail-closed。
- 兼容边界：不改变 HTML 源长度、章节 UTF-16 位置、分页测量或 Canvas 绘制契约；复杂二维 MathML、未支持属性与 CSS cascade 仍保留 WebView fallback。旧阅读器主体与 fallback 不删除。
- 回归源码：扩展 Android parser instrumentation，覆盖自定义开闭符号、分隔符序列/末项重复、source-map anchor 与超长属性拒绝。源码已补，未运行。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI/APK NOT RUN；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
