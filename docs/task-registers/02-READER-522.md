# 第二类专属编号 522｜按 HTML 属性名精确识别 disabled

- 日期：2026-12-24；基线 main `99b6b3889c00a92212b0e7d09918ced25bff5866`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移路线与 fallback 门槛、五大类边界、第二类索引、quick-start、Task521/520、Task418 退役审计及固定上游 HTML/WebView 行为。
- 根因：`isStylesheetLink()` 与 `extractStylesheetHrefs()` 用正则在整段 opening tag 上搜索 `disabled`。HTML 属性名是独立 token；`data-disabled`、`aria-disabled` 或其它属性值/文本包含 disabled 不等于 link 的 boolean `disabled` 属性。旧正则会错误忽略合法 stylesheet，导致原生样式缺失或不必要/错误回退。
- 修复：新增有界 HTML attribute presence scanner，按属性 token 名精确比较；支持 boolean/value 形式 disabled，按 HTML 引号边界跳过其它属性值，不把 data-/aria- 前缀或 title 文本误判为 disabled。两个真实 stylesheet 入口共用该判断。
- 实际调用链：`isStylesheetLink()` 与 `extractStylesheetHrefs()` 均接入 `hasHtmlAttribute()`；前者用于最终 ordered stylesheet，后者控制真实 CSS 请求，保证请求与顺序过滤一致。
- 回归源码：新增 JVM 测试覆盖 boolean disabled、disabled="false" 仍按属性存在处理、data-disabled/aria-disabled/title 文本不得屏蔽真实 stylesheet，以及 extraction 仅忽略确实带 disabled 的链接。
- 迁移边界：仅修正 HTML link attribute token 识别，不宣称 HTML/CSS 完整等价；SVG/MathML、AdMark/DOM injection、特殊资源与真实书源/API28/35仍有独立验收范围。WebView fallback 保留。
- 验证边界：静态生产调用链与回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 523。


- 代码审查补充：检查新增测试 import 后发现 `assertFalse/assertTrue` 未导入；已补齐 JUnit 静态导入。该修正仅是源码静态检查，不代表测试已执行。
