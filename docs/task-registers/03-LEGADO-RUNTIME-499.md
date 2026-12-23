# 第三类专属编号 499｜第六项 — 复核 Android 宿主到 pinned WebBook 的真实正文调用链

- 日期：2026-12-23；审查基线 main：`8587ef869a6eea5ad0e68ce96f846cdc6e663c9e`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 实际调用链复核：`BadcatRuntimeBootstrap.factory()` 持有进程级唯一 factory；`BadcatReadingEngineFactory.create()` 幂等返回同一 engine。阅读器 Activity 从该 bootstrap 取 engine；`SourceChapterActivity.loadInitial()/loadChapterAt()` 将持久化章节身份传入 `ReadingEngine.chapterContent()`，再经 `SourceReadingEngine → SourceChapterContentService.load()` 到生产 `LegadoBookContentProcessor.loadNativeSingleChapter()`。
- 单章宿主边界：生产 loader 从 Room 读取真实 Book、从完整 rawJson 还原 pinned BookSource，并核对 source identity；按 chapter index + URL 唯一解析 Room BookChapter，拒绝外书/卷章节，再调用 `WebBook.getContentAwait(..., needSave = true)`。固定上游 `330e606c` 确认该入口先取得 BookHelp save token、读缓存，再分派普通源 AnalyzeUrl/登录检查/BookContent 或 JS 源 JsSourceBook，最终仍由 BookHelp 保存；没有第二套请求或缓存 owner。
- 返回链复核：WebBook 返回已格式化正文后，SourceChapterContentService 通过共享 rendered-content parser 提取正文与 UTF-16 图片锚点，再由 pinned ContentProcessor 应用书籍替换/标题规则；native 单章路径不读写辅助 ChapterContentCache。生产异常映射保留 Rhino、网络、超时、空正文和不支持规则等错误类别。
- 批量/回退复核：Activity 通过同一 engine 调用 batchChapterContent；成功返回的未保存章节按 index + URL 校验后回退单章，瞬时失败释放预取预约；全量未保存时不伪造批量成功，保留前台单章加载。
- 结论：当前 main 已具备单章/批量的生产宿主接线；本次静态复核未发现新的生产代码缺陷，因此没有为制造改动而修改生产代码。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/URL-option JS/bodyJs/WebView 保持 fail-closed。
- 未闭合验收：现有 `BadcatRuntimeHostAndroidTest` 只验证 factory/engine/registry 对象身份，尚未用隔离 Room 数据和受控 transport 在 Android instrumentation 中跑通真实 Search → Detail → TOC → WebBook Content → BookHelp persistence 全链。该端到端验收仍未执行；本记录不把静态源码接线等同于验收通过。
- 本轮边界：仅静态读取当前 main 与固定上游源码；未运行 Gradle/JUnit/instrumentation、未启动 CI、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。第一层既有通过证据仍以精确 SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b` 为准；当前 HEAD `8587ef869a6eea5ad0e68ce96f846cdc6e663c9e` 是其仅含文档变更的后续提交。
- 状态：PRODUCTION HOST CALL CHAIN SOURCE-REVIEWED; NO NEW PRODUCTION PATCH REQUIRED; TRUE ANDROID END-TO-END ACCEPTANCE NOT RUN.
