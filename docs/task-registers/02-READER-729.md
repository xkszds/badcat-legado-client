# 第二类专属编号 729｜迁移旧阅读器 fallback 的链接与锚点兼容

- 日期：2026-12-28；起始 main HEAD：`fef92b0d7e6cf0a681a23b526363af855a1488d8`；承接任务728；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `ContentTextView.click()` 对 HTML `TextHtmlColumn.linkUrl` 统一启动 `OpenUrlConfirmActivity`，使用 `uri` extra；本仓库已有 `SourceOpenUrlConfirmActivity` 和 `LegadoPageLinkTargetResolver`，Canvas 链路已复用安全确认与目录内跳章。
- 旧兼容缺口：懒创建的 `LegacyReaderWebViewHost` 未覆盖 `shouldOverrideUrlLoading`，fallback 中的链接仍由 WebView 默认导航处理；同时 `loadDataWithBaseURL` 使用 `reader.invalid` 合成身份 URL，HTML 没有真实章节 `<base href>`，相对链接/相对资源会错误解析到合成域，远端页面导航还会使 fallback 文档失去原有身份门禁。
- 修复：保留 `loadDataWithBaseURL(latestReaderBaseUrl)` 作为文档身份与 origin fence，给兼容 HTML 注入经 HTTP(S)/host/no-userinfo 校验并 HTML 属性转义的真实 `<base href=currentChapterUrl>`；host 同时拦截现代 WebResourceRequest 与旧字符串重载，统一委托 Activity 路由。Activity 复用已有 resolver：本章 fragment 由安全 DOM id/name lookup 跳转，目录章节链接回到真实章节加载，跨章节 fragment 绑定目标章节并仅在对应文档 page-finished 后恢复，外部 HTTP(S) 继续走用户确认 Activity，非网页 scheme 明确拦截。
- 安全与生命周期：fragment 以 JSON string literal 传入脚本，不拼接 selector/代码；异步滚动回调绑定 chapter URL、documentVersion、synthetic base URL、WebView generation 与 programmatic-scroll generation；目标章节被后续导航替代时清理待处理 fragment。
- 真实调用链：fallback HTML `<base>` → WebView top-level navigation callback → `handleLegacyReaderNavigation` → `LegadoPageLinkTargetResolver` → same-document DOM fragment / `loadChapterAt` / `SourceOpenUrlConfirmActivity`；相对图片资源继续由浏览器按真实章节 base 解析。
- 回归源码：扩展 Activity host contract，锁定双重 shouldOverride 重载、真实章节 base 与 synthetic document identity 分离、内部/外部路由和跨章节 fragment 的文档身份门禁；新增 DOM fragment adapter 测试覆盖 JSON quoting、id/name 查询与滚动结果。
- 边界：不改变 Canvas 原生链接路由、书源请求/规则、WebView JS 默认关闭策略、DOM 进度/书签迁移、净化回调或 fallback 懒创建；旧阅读器主体及 WebView fallback 保留。未修改第四类 AdBlock/AdMark 行为。
- 验收状态：生产调用链、回归源码及第二类状态文档已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。未访问服务器，未修改 workflow、原始 APK 或原始数据。
- 下一条第二类专属编号：730。
