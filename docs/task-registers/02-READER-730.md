# 第二类专属编号 730｜将旧阅读器跨章节锚点导航迁入原生 Canvas

- 日期：2026-12-28；基于 main `4dbe7d11ccc53b53e61ec25dec767546ad74ca59`；承接任务729；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧 WebView 链接已有“跳转目录章节并在目标章节加载后恢复 fragment”的兼容路径；Canvas 同章节锚点已通过 HTML anchor UTF-16/source-layout 映射定位，但跨章节链接只调用 `loadChapterAt`，丢弃 fragment。
- 迁移：将跨章节 fragment 作为 renderer-neutral 的待处理阅读导航状态保存。目标章节加载后，Canvas 原生布局发布时优先通过 `anchorLayoutPositions` 解析目标锚点并调用 `showLayoutPosition`；明确链接导航优先于目标章节已保存进度、待处理搜索命中及高亮定位。若目标章节因原生布局不支持而进入 WebView fallback，同一待处理状态仍由既有 page-finished DOM 兼容适配器消费。
- 状态与生命周期：状态绑定目标章节 URL；后续导航到其他章节时由 `loadChapterAt` 清除，成功/找不到锚点时一次性消费；不在 Canvas 路径创建 WebView，也不改变外链确认、同章节 fragment 或 fallback 文档 fence。
- 固定上游：pinned `ContentTextView.click()` 对 `TextHtmlColumn.linkUrl` 使用 `OpenUrlConfirmActivity(uri)`。Badcat 保留此安全确认，并在其上扩展目录内章节路由；本任务补齐该路由在原生 Canvas 中的跨章节 fragment 语义。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定 Canvas 链接分支保存目标章节/fragment、原生 layout 发布后消费 anchor map、调用 Canvas 定位且不触碰 DOM adapter；既有 fallback 测试同步验证共享待处理状态仍由 page-finished 恢复。
- 验收边界：生产调用链与源码契约已更新；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体及 WebView fallback 保留。
- 下一条第二类专属编号：731。
