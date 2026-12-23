# 第二类专属编号 420｜Canvas 主路径按需创建旧 WebView 正文文档

- 日期：2026-12-24；基于 main `2cc207b603458e1b305292e451310229792be670`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418 的 WebView 退役顺序与 419 的 renderer 生命周期解耦。
- 根因：即使 Canvas 最终成功接管正文，`renderReaderDocument()` 仍先调用 `ReaderCssDocument.build()` 生成完整 HTML，再无条件执行 `body.loadDataWithBaseURL()`。因此每次章节渲染、主题重绘、恢复前台都会额外创建/解析/布局一份隐藏 DOM；实验段落 renderer 也会在重绘时加载不使用的 WebView 文档。Canvas 本身从 `currentChapterBookContent`、章节身份 fence、CSS projection 和原生 layout producer 获取正文，不需要先读取这份 DOM。
- 上游边界：固定 Legado `TextChapterLayout` 消费 `TextChapter`、`BookContent` 与测量配置生成分页；它不要求先创建 WebView HTML。Badcat 的 `ReaderCssDocument` 是本地 fallback/CSS profile 适配层，不应成为 Canvas 成功路径的先决步骤。
- 修复：将 HTML 构建和 `loadDataWithBaseURL()` 移入按文档版本幂等的 `ensureLegacyReaderDocumentLoaded()`。普通渲染先隐藏 WebView 并直接调度 Canvas；实验段落 renderer 保持自己的列表呈现，不再物化旧 DOM。只有 native CSS/章节/内容模型/布局/映射等既有 fail-closed 分支调用 fallback restore 时，才生成并加载对应版本 HTML。旧 DOM 位置恢复、书签/滚动回调和 `webViewPurificationAdapter.onPageFinished()` 均保留在真实 fallback 加载完成后执行。
- 回归：新增 `canvasAndParagraphRenderersDoNotMaterializeLegacyHtmlUnlessFallbackIsNeeded`，锁定 Canvas/段落主路径不调用 HTML builder/loadData、fallback loader 的版本幂等与原 WebView 净化回调保留。
- 退役边界：这只把旧 WebView 从“每章无条件加载”降为“原生不支持时按需加载”，没有删除 WebView、DOM 脚本、旧书签兼容或第四类净化适配器；原生不支持的 CSS/HTML/资源/交互仍安全回退。必须继续逐项迁移和验收，未达到删除条件。
- 状态：生产代码、源码契约回归和第二类状态文档已同步；仅完成 GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API 28/35/CI **NOT RUN**，未构建 APK。无 workflow 修改、无服务器访问、未触碰原始 APK/数据。
