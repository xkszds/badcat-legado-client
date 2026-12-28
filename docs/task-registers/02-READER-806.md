# 第二类专属编号 806｜按用户确认强制切换 Canvas-only 并关闭 WebView fallback

- 日期：2026-12-28；基线 main：`dd43c3190891f704eefc617d2b9be3bd287124ed`；承接任务805；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户明确确认接受旧 DOM/像素书签迁移、特殊 HTML/CSS/动画资源浏览器兼容、DOM 朗读高亮及阅读页 AdBlock/AdMark 注入暂时丢失，并要求开始删除旧阅读器。
- 本次生产行为切换：Canvas 原生布局无法发布时，不再创建或加载旧 HTML/WebView renderer；统一进入明确的“此章节不受当前原生阅读器支持，无法显示”状态。旧版 DOM 书签位置无法映射到 Canvas 时明确提示，不再尝试 WebView 恢复。清理仅属于本次失败请求的临时 bookmark/native fallback anchor，不重写持久化进度/书签数据。
- 真实调用链：`renderReaderDocument → scheduleNativePageLayout`；CSS/书源净化脚本/正文模型/尺寸/布局/高亮等任一 native gate 不通过时，原先调用 `restorePendingNativeFallbackViewportIfReady → ensureLegacyReaderDocumentLoaded → createLegacyReaderWebView → LegacyReaderWebViewHost`，现在改为统一拒绝状态；Canvas 成功发布路径不变。
- 当前范围：这是强制 Canvas-only 的第一刀，尚未完成旧 WebView 代码、HTML builder、DOM anchor owner、DOM read-aloud adapter、host 和旧专属测试文件的物理删除；Activity 中仍有已失活的历史方法/字段/引用，后续必须继续清理并逐个处理书签、进度、朗读、按键、滚轮、暂停保存及跨类净化调用，不能把本任务描述成“旧代码已全部删除”。
- 保留范围：非阅读器用途的 WebView（书源规则执行、CSS 编辑器预览、应用内浏览器等）不属于本次删除；第四类净化规则/引擎本身不删除，但阅读正文不再执行其旧 WebView page-finished 注入回调。未改动原始 APK/原始本地数据。
- 固定上游：本任务未修改 Legado 上游；Canvas 正文/章节模型、分页、source UTF-16 map 和现有原生交互入口保持原状。
- 验证：仅静态源码审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器。
- 下一条第二类专属编号：807。
