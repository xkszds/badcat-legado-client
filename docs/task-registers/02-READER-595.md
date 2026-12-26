# 第二类专属编号 595｜补齐 Legado 词典 HTML 图片资源与点击预览

- 日期：2026-12-26；基线 main：`93c460af7e550c57427b811d3a8b9b8e7b1af74a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 594。
- 上游依据：固定 `DictDialog` 使用 `GlideImageGetter` 加载词典 HTML 图片，并通过 PhotoDialog 提供图片预览；图片 onclick 以 `DictRule.buttonClick("image", click)` 回调。
- 实现：复用仓库既有 `GlideImageGetter`（同一 Lifecycle、TextView、可用宽度和 sourceId），将它作为 `Html.fromHtml` ImageGetter；保留 img 节点加载图片，同时将 onclick 映射为原生“image”动作按钮，执行 `DictRule.buttonClick("image", click)`。通过 ImageSpan hit-test 将图片点击交给既有 `PhotoDialog`，普通 HTML 链接仍由 LinkMovementMethod 处理。
- 生命周期：词典 dialog dismiss 时使 generation 失效并调用 `GlideImageGetter.clear()`，清理 Glide drawable/cache 与弱引用；查询/按钮回调继续受 dialog、Activity 和 generation 三重门禁。
- 真实调用链：DictRule.search HTML → GlideImageGetter/Html.fromHtml → ImageSpan → PhotoDialog；img onclick → native button → DictRule.buttonClick("image", click) → requery。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 ImageGetter、ImageSpan 触摸命中、PhotoDialog、img 节点保留、image JS callback 与 dismiss clear。
- 后续闭环：任务598已迁入 pinned Markwon 4.6.2 Markdown/HTML/表格/Glide 图片渲染；任务600已迁入 Markdown 图片长按 PhotoDialog。该任务记录只覆盖普通 HTML 图片/链接/按钮接线，不再代表 Markwon 依赖或 Markdown 图片能力缺失。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：596。
