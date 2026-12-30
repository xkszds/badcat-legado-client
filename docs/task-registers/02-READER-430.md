# 第二类专属编号 430｜实验段落模式迁入原生 Canvas 连续滚动

- 日期：2026-12-24；基于 main `67416b59a8374ccbe434b6683a870a8c64b03dfb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 429。
- 根因：历史 `KEY_PARAGRAPH_MODE` 会把章节从 Canvas 主 renderer 切换到独立 `ReaderParagraphAdapter + RecyclerView`，造成第二套正文测量、图片、进度、书签和朗读状态路径；该 renderer 与 Canvas 的完整 CSS/资源/高亮能力不一致，且仍有 DOM 锚点兼容分支。
- 修复：保留原 SharedPreferences key，避免用户设置丢失；将其语义改为“连续滚动阅读模式”，在实际 Canvas 布局请求中把有效 PageAnim 设为 pinned Legado 已支持的 `PageAnim.scrollPageAnim`。Canvas 支持的所有模式现在都发布到 `LegadoPageReaderView`，不再因该偏好跳过 Canvas 或启用独立 RecyclerView；若 Canvas 对当前章节 fail-closed，仍按既有门禁进入 WebView fallback。
- 上游对照：固定上游 `ReadBookActivity` 的 `PageAnim.scrollPageAnim` 是正式阅读模式；上游段落阅读模式仍是独立 ParagraphReadView。本任务只把 Badcat 的实验偏好映射到原生 Canvas 连续滚动，不声称实现了上游 ParagraphReadView 的全部专属交互，也不改变上游正文模型/章节定位。
- 回归：将原“实验段落 renderer 可激活”源码契约改为锁定旧 preference key 兼容、Canvas 连续滚动模式覆盖、Canvas 主 renderer 不受 paragraph flag 阻断、模式切换重排由 Canvas 接管。
- 边界：ReaderParagraphAdapter 及其旧代码暂留待完整调用链复核/删除；本任务未删除 WebView、HTML/CSS fallback、DOM bookmark/朗读兼容或第四类 WebView purification 依赖。WebView 仍是原生布局不支持时的实际 fallback，不能宣布新旧阅读器等价或退役完成。
- 状态：生产 Activity 与设置 UI、源码契约和第二类索引/登记簿/快速启动/构建状态/项目清单已同步；完成静态源码审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 431。

