# 第二类专属编号 634｜锁定临时 JavaScript lease 的无脚本正文输入边界

- 日期：2026-12-26；基线 main：`0f2209bc7ebf323e666543f6878de3203ac53031`；承接任务 633；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 风险边界：任务631/633让 WebView 在内部 DOM 脚本执行期间短暂启用 JavaScript；若书源正文或标题以原始 HTML 注入 fallback 文档，脚本标签、事件属性或 javascript: 链接可能在该窗口执行。
- 源码追踪：SourceChapterActivity.loadHighlightMarkup → ReaderHighlightMarkup.build → ReaderCssDocument.build → ensureLegacyReaderDocumentLoaded → WebView.loadDataWithBaseURL。正文/标题 markup 由应用生成；普通章节文本与书名/章节名经过 HTML escape；高亮 markup 对每个文本片段 escape，CSS style 仅由类型化 HighlightStyle 投影；用户 CSS 仍经过 selector/property/value allowlist。未发现将书源原始 HTML 直接拼入该 fallback document 的调用点。
- 回归：ReaderHighlightMarkupTest 新增恶意 script/img onerror/a javascript URL 输入，验证它们只作为转义文本出现、不生成可执行 HTML 元素；SourceChapterReadAloudHostContractTest 锁定 Activity → highlight builder → escaped markup → fallback document 的真实生产链及标题/正文转义。
- 安全边界：不改变 WebView JavaScript lease、DOM 脚本、净化规则、章节内容或 Canvas 渲染；本任务只锁定当前 script-free fallback document 的输入来源和转义契约。若未来新增原始 HTML/富文本资源，必须先定义 sanitizer/allowlist，不得直接透传。
- 状态：生产调用链静态追踪完成，新增真实生产 builder 回归与 Activity 接线契约源码；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。旧 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：635。
