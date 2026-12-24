# 第二类专属编号 465｜Canvas 朗读高亮迁移为整段跟随

- 日期：2026-12-24；基线 main `a37b2d933d0deead77bb8605e374ea9fd58f3d87`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器功能缺口：WebView 的 `.reader-paragraph.read-aloud-active` 对整段应用背景高亮；固定上游 `TextPage.upPageAloudSpan()` 也按当前朗读 UTF-16 位置标记当前段落及其后续行。Canvas 旧实现只给命中朗读位置的单个 measured column 绘制蓝色矩形，段落其它行没有高亮，且视觉颜色与旧 renderer 的暖黄色段落背景不一致。
- 修复：Canvas 根据 `sourceLayoutMap` 映射后的 chapter layout UTF-16 位置，查找所属的 measured paragraph number；绘制该段落所有可见行的圆角暖黄色背景，跨分页/连续滚动均按同一 paragraph number 命中。双页模式按左右页分别绘制；章节没有有效 paragraph metadata 时保留原精确列回退；切章、提交新布局和停止朗读均清除段落身份。
- 上游对照：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/entities/TextPage.kt` 的 `upPageAloudSpan()` 以朗读位置定位段落并标记整段；Badcat 旧 WebView 使用 `ReaderCssDocument.kt` 的 `.read-aloud-active` 背景色。本修复只迁移阅读器朗读高亮视觉/段落范围，不改变 TTS 服务、朗读进度、自动跟随和上游分页契约。
- 回归：新增 JVM 测试覆盖朗读位置定位段落、段落跨页时所有行持续高亮、下一段不被误高亮及无效位置不伪造段落；扩展 Canvas reader source contract 锁定 Activity 映射接线、整段背景绘制和旧 CSS 颜色。
- 迁移边界：本项关闭 Canvas 与旧 WebView 在朗读高亮范围/颜色上的一项可复现差异；不代表朗读控制、DOM 注入、AdMark/净化、CSS/HTML 或特殊资源全量等价，不删除 WebView fallback。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记及项目清单已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 466。

# 第二类专属编号 464｜延迟书签段落失效时回退到该书签自身的 scrollY

- 日期：2026-12-24；基线 main `7518db5a82777ed81687aba577aec765eb547f67`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书签已有 paragraph ID、WebView 尚未就绪时，延迟 onPageFinished 恢复若找不到该 ID，会回退到 `pendingScrollY`（章节级阅读位置）；原书签自己的 `fallbackScrollY` 未保留，因此可能把另一个位置写回原书签。
- 修复：为带 bookmark key 且带 paragraph ID 的待恢复请求单独保留 `pendingBookmarkFallbackY`；onPageFinished 仅在 bookmark key/chapter URL/documentVersion fence 匹配时优先使用该书签专属 Y，段落 ID 存在时仍优先按 paragraph ID + viewport offset 恢复。成功或真实 fallback 后继续回写原书签 anchor；同章节 rerender 不覆盖待恢复请求。
- 回归：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，锁定书签专属 fallback 的保存、身份 fence、消费/清理顺序及 rerender 保留。
- 上游边界：固定上游 `TextChapterLayout.kt` 消费 TextChapter 并按 UTF-16 位置测量/分页；旧 DOM 书签与 scrollY fallback 属于 Badcat Activity 兼容层，不改变上游分页契约。
- 状态：生产调用链、源码契约和第二类文档静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留。下一条第二类专属编号 465。

