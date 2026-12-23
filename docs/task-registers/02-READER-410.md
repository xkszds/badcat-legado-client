# 第二类专属编号 410｜原生布局失效时 WebView fallback 可见性与请求失效闭环

- 日期：2026-12-23；基于 main `c293279b0deed90f9e0028f1c9bd1b113f03a23c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生布局调度在读取 native CSS、检查章节正文和高亮兼容性之前就可能提前 return；若调度由 Canvas viewport 变化触发，旧 Canvas 已失效但 WebView 仍隐藏，页面会空白。另一个明确错误是翻页动画不支持时把包含 WebView 的父容器 `readerContent` 设为 GONE，再把其子 WebView 设为 VISIBLE，子视图仍不可见。
- 修复：只有段落列表模式或 View 尚未初始化时才不切换 renderer；其余调度先保存当前 Canvas UTF-16 位置、递增 request generation、取消旧布局 job、清除旧 native 状态，并先恢复 `readerContent + body` 可见，再进行 CSS/章节/高亮检查。unsupported animation 和异常路径均显式显示父容器及 WebView fallback。旧异步布局不能在失效后发布。
- 回归：扩展 `SourceChapterReadAloudHostContractTest`，锁定取消旧请求/清除状态/显示 fallback 先于 CSS early-return gate，并断言 unsupported animation 与异常路径不隐藏 readerContent。
- 边界：修复第二类阅读器 renderer 切换时的可见性与生命周期，不扩大原生 CSS 支持范围，不删除 WebView fallback，也不触碰书源 WebView/原始 APK/原始数据。
- 验证：完成源码级调用顺序审查；Gradle/JUnit/Android instrumentation/API 28/35、第一层 CI 均 NOT RUN（本轮未授权验证）；未构建 APK、未修改 workflow、未访问服务器。第二层八大类验收未启动。

