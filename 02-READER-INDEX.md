# 第二类专属编号 464｜延迟书签段落失效时回退到该书签自身的 scrollY

- 日期：2026-12-24；基线 main `7518db5a82777ed81687aba577aec765eb547f67`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书签已有 paragraph ID、WebView 尚未就绪时，延迟 onPageFinished 恢复若找不到该 ID，会回退到 `pendingScrollY`（章节级阅读位置）；原书签自己的 `fallbackScrollY` 未保留，因此可能把另一个位置写回原书签。
- 修复：为带 bookmark key 且带 paragraph ID 的待恢复请求单独保留 `pendingBookmarkFallbackY`；onPageFinished 仅在 bookmark key/chapter URL/documentVersion fence 匹配时优先使用该书签专属 Y，段落 ID 存在时仍优先按 paragraph ID + viewport offset 恢复。成功或真实 fallback 后继续回写原书签 anchor；同章节 rerender 不覆盖待恢复请求。
- 回归：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，锁定书签专属 fallback 的保存、身份 fence、消费/清理顺序及 rerender 保留。
- 上游边界：固定上游 `TextChapterLayout.kt` 消费 TextChapter 并按 UTF-16 位置测量/分页；旧 DOM 书签与 scrollY fallback 属于 Badcat Activity 兼容层，不改变上游分页契约。
- 状态：生产调用链、源码契约和第二类文档静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留。下一条第二类专属编号 465。

