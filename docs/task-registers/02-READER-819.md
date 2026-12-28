# 第二类专属编号 819｜删除孤儿 WebView JS lease 与程序化滚动状态

- 日期：2026-12-29；基于 main `7dab6de8acbf9d6118b158e8c1307a506451ab91`；承接任务818；固定 Legado 上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务818已从生产路径删除正文 WebView host/document/DOM renderer。全仓引用复核确认 `ScopedWebViewJavascriptExecutor` 只剩自身源码与专属测试，没有任何生产 owner；删除 executor 及其测试，避免保留一套无调用者的 JavaScript lease/lifecycle。
- `ReadAloudReaderScrollState` 原先同时承载 WebView 程序化滚动 generation、DOM scroll callback 和朗读跟随请求；任务818移除 DOM renderer 后，程序化 scroll generation、`isProgrammatic`、`onScrolled`、`onIdle` 已无生产消费者。状态类收敛为 speech-follow generation：手动翻页/滚动与生命周期 invalidation 只使过期朗读跟随请求失效；保留 `beginUserScroll`、`invalidate`、`requestSpeechFollow`、`isSpeechRequestCurrent`。
- `ReaderCssDocument.hasActiveCss/activeCss` 只服务已删除的旧 HTML renderer，没有 CSS 编辑器或 Canvas caller；删除孤儿 profile-to-HTML CSS 拼装器；保留 `nativeCss` 使用的 profile JSON size bound。保留 `nativeCss`、`renderRules`、`preview/previewRules`、CSS profile parser/sanitizer 与 editor preview。
- 回归：重写 ReadAloudReaderScrollStateTest，只覆盖 speech-follow generation 的手动导航失效、新请求覆盖与显式 invalidation；扩展 Activity contract 锁定不存在 WebView programmatic scroll lease，扩展 CSS contract 锁定 native projection/preview 保留而旧 activeCss helper 不存在。
- 非 reader WebView、第四类净化 coordinator/adapter、CSS 编辑器预览与其他应用内浏览器均未改动；旧 preference、书签、进度及历史 viewport anchor 不清除。
- 验证 NOT RUN；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35、APK 或 CI；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：820。
