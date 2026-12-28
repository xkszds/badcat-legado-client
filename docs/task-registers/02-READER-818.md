# 第二类专属编号 818｜物理删除旧正文 WebView 阅读器主体

- 日期：2026-12-29；基于 main `41f065975624ae7289010cce885bc091ee67630f`；承接任务817；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务806已明确授权正文 Canvas-only；815–817 已依次切断 page-finished/DOM bookmark/旧链接导航链。818 完成剩余物理退役：Activity 删除 WebView body/readerScroll/host/document/DOM viewport、touch/scroll、像素进度、按键/滚轮 WebView 路由；正文布局失败与不支持翻页模式只显示明确不可用状态。
- 删除旧实现文件：`LegacyReaderWebViewHost`、`LegacyReaderDocumentAdapter`、`LegacyReaderDomViewportAdapter`、`LegacyReaderDomAnchorScripts`；删除其 DOM adapter/document load/viewport tests。保留 `ReaderViewportSnapshot` 作为 Canvas 原生段落 anchor 的轻量数据类型，保留 NativeReaderParagraphAnchor 与其 source-map 映射。
- CSS：从 `ReaderCssDocument` 删除旧正文 HTML document builder 及其 base-URL/HTML escaping helpers；保留 CSS profile native projection 和 CSS editor preview。未删除规则运行时、应用内浏览器、CSS editor preview 等非阅读器 WebView。
- 状态：将旧 DOM state owner 收敛为 `ReaderAnchorState`，仅保留 Canvas viewport paragraph ID/offset 与朗读高亮定位状态。仍可解析的历史 `_viewport_item/_viewport_offset` 数据继续映射到 Canvas；旧 DOM-only bookmark 仍明确提示无法恢复。未清理任何历史 preference、书签、进度数据库记录。
- 回归源码：重写 Activity contract 锁定正文无 WebView/DOM adapter、Canvas-only progress/seek/keyboard/wheel/read-aloud、unsupported 内容显式提示、历史 viewport anchor 映射与 CSS preview 保留；更新 native bookmark contract/state tests。
- 验证：完成 GitHub 源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：819。
