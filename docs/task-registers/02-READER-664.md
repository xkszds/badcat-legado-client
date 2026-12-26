# 第二类专属编号 664｜收口 oblique 继承回归并复审阅读器当前边界

- 日期：2026-12-26；基线 main：`7968b86ff31da3c766bc104b229848299065471b`；承接任务 663。
- 回归修正：将 `font-style:normal` 测试改为嵌套在 oblique 父元素内部，实际验证子元素清除继承 skew；修正 Kotlin 位运算断言括号，避免断言表达式解析歧义。生产代码不变。
- 必读复核：AGENTS.md、LEGADO-CORE-QUICK-START.md、PROJECT-TASK-CATEGORIES.md、project-completion-checklist.md、02-READER-INDEX.md、任务662/663记录；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 ContentTextView、TextHtmlColumn、HighlightDraw、TextChapterLayout。确认上游以 Spanned/StaticLayout/Canvas 为正文布局基础；Badcat DOM 注入与 WebView fallback 属兼容层。
- 当前已迁移证据复核：
  - 阅读器手势/键盘滚轮/自动翻页/九宫格动作/进度与本书搜索：任务553–564。
  - 选区、朗读、词典、书签、高亮编辑/备注：任务586–606及后续记录。
  - WebView host 生命周期、AdBlock/AdMark JS lease、URL/document fence、异常和并发回调隔离：任务546–551、631–635；这些能力仍服务于 fallback，不代表 DOM 页面已原生化。
  - HTML 属性/tokenizer、raw-text/template/foreign-content、base URL、图片 alt/资源与预览：任务511–532；未声称完整 HTML5/SVG/MathML 等价。
  - DOM 书签 ID/source UTF-16/旧 scrollY 迁移回退：任务622–625；兼容链继续保留。
  - 原生 CSS 子集：任务578、580–645、656–663；复杂/未知语法 fail-closed 到 WebView。
- 当前未闭合边界：DOM-only/JS 驱动页面仍依赖 WebView fallback；HTML5/SVG/MathML 与特殊资源语义未完成全量等价证明；CSS 仍有多重 text-shadow、@font-face oblique、from-font、现代颜色语法及部分 feature cascade 等 fallback；旧 DOM/像素位置和历史书签兼容虽有 fence/迁移逻辑，仍需完整设备验收。
- 退役规则：不得删除旧阅读器主体、WebView fallback 或新阅读器仍依赖的兼容层；只有正文/CSS/图片资源/进度/书签/朗读/链接交互等等价接管并完成规定验收后才允许退役。
- 验证：本轮仅 GitHub 源码与 pinned upstream 静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。无验证授权，不触发验证；未访问服务器、未修改 workflow、未操作原始 APK/数据。
- 下一条第二类专属编号：665。
