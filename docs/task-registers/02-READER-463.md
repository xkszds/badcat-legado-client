# 第二类专属编号 463｜延迟恢复段落书签后同步原书签视口锚点

- 日期：2026-12-24；基线 main `c5ea518412c9fb279546afe29836cba64d8b4969`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：461/462 的 pending bookmark identity 仅在 `viewportItemId == null`（旧 scrollY 书签）时保留。历史书签若已有 paragraph ID，但 WebView 尚未加载完成，`onPageFinished` 会进入异步 paragraph-ID 恢复分支；该分支只保存章节级位置，不把实际恢复后的 viewport offset 回写原 bookmark key。WebView 已就绪时 `restoreLegacyBookmarkInWebView()` 会写回，因此立即/延迟两条路径行为不一致。
- 修复：只要恢复请求带有 bookmark key，就保留 pending key、chapter URL 和 documentVersion；不再把 identity 绑定到缺失 paragraph ID 的旧 scrollY 分支。延迟 paragraph-ID 恢复成功，或 ID 不存在而确实执行 fallback scrollY 时，使用共享 `persistReaderViewport(bookmarkKey, chapterUrl, documentVersion)` 更新原书签的 paragraph ID/offset。未找到 ID 且没有 fallback position 时不写入任意当前位置。
- 生命周期：同章节 rerender 仅在 pending bookmark key 与 chapter URL 匹配时续接 documentVersion；切章/旧 URL/旧文档仍由 onPageFinished 与 evaluateJavascript 的 URL/version fence 拦截。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，断言带 paragraph ID 的延迟路径保留 bookmark identity、恢复成功/fallback 后回写原 key，且 rerender 不再错误依赖 pending scrollY。
- 上游边界：固定上游 `TextChapterLayout.kt` 消费 TextChapter 并以 UTF-16 chapterPosition 测量/生成 TextPage；本修复只对齐 Badcat Activity 的书签持久化时序，不改变上游分页契约。
- 迁移边界：修复旧书签已有 paragraph ID 时的延迟回写；首次旧 scrollY 迁移仍需 WebView DOM 采集。CSS/HTML 全量等价、AdMark/净化跨类依赖和特殊资源 E2E 未闭合，WebView fallback 保留。
- 状态：生产代码与源码契约已更新，静态差异/调用链复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。下一条第二类专属编号 464。
