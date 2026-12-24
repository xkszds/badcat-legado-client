# 第二类专属编号 538｜CSS 结构事实使用 HTML5 活动文档树

- 日期：2026-12-25；基线 main：f025cff04fcff97247d27108bf5f3acd545e2a9c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task537/536/535/521/418。
- 根因：Task537 将 CSS 属性预检改为共享 tokenizer，但 buildCssElementFacts() 仍用独立的 indexOf('<')/findTagEnd 扫描。注释、raw-text 字符串、template 和 SVG/MathML 中的标签形文本会被计入兄弟数量、同类兄弟数量和 :empty 子节点事实，进而改变 :nth-child、:nth-of-type、:empty 的匹配结果。CSS rewrite pass 也会逐个遇到这些非活动区域中的伪标签。
- 追加闭环：结构事实携带直接父元素 source offset；遇到显式祖先与隐式 html/body 包装之间的结构断层时 fail-closed；CSS rewrite 遇到新元素时按 HTML5 父节点重整 frame/ancestor/sibling-counter 栈，覆盖相邻 li/p 省略结束标签造成的隐式闭合；显式祖先与隐式 html/body 包装之间无法无损映射时明确回退。回归 fixture 使用省略 </li> 的真实列表结构，并覆盖隐式 body 父节点不被错误压扁为 html > div 的情况。
- 额外闭环：结构事实在原始 HTML 上构建，再按 style/script 正文剥离区间把 Jsoup source offsets 映射到 normalizedHtml；避免预先剥除 raw-text 后把非空 script/style 错判为 :empty，也不改变后续 rewrite offset。
- 修复：结构事实改由固定依赖 Jsoup 1.23.2 HTML5 parser 在开启 source position tracking 后构建；只为活动 HTML 文档树元素生成 source-offset facts，使用真实元素兄弟集合与子节点语义。同步把 start/end source offsets 接入现有 CSS rewrite pass；不属于活动 HTML 元素的标签形文本按原字符复制，不再进入 CSS 规则匹配、结构计数或 wrapper 改写。
- 实际调用链：normalizeHtmlCss() → Jsoup HTML5 parse/source ranges → CssPrepassFacts（facts + active start/end offsets）→ CSS selector match / sibling counters / wrapper rewrite → Html.fromHtml → measured HTML columns → Canvas reader。没有新增旁路 helper；现有 native CSS prepass 直接消费新的结构事实与活动标签边界。
- 回归源码：新增 Android instrumentation，构造注释、script raw-text、template、SVG 伪 p 元素，再验证真实活动 p 的 :nth-child(2) 仍命中，且 :empty 不被注释中的伪子元素污染。
- 上游对照：固定上游 TextChapterLayout.setTypeHtml() 仍将 HTML 直接交给 parseAsHtml(FROM_HTML_MODE_COMPACT)；Badcat 额外 CSS prepass 必须避免自行将非 DOM 文本计入结构选择器。本次只对齐 HTML5 文档树/源位置边界，不宣称 Android Spanned 与浏览器 DOM 完全等价。
- 边界：template/foreign 子树不进入 native CSS rewrite；原生不支持区域仍由既有 fail-closed 条件与 WebView fallback 兜底。未扩大 CSS selector/property 子集，未删除 WebView fallback。
- 状态：生产 CSS 结构事实与 rewrite token gate、Android instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 539。
