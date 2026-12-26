# 第二类专属编号 625｜损坏的历史 DOM 书签锚点安全回退

- 日期：2026-12-26；基线 main：`4e2c282b9dd6a2163a38b0d883d4d7761a15fd43`；承接任务 624；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务619将旧 WebView DOM 段落身份限制为稳定的 `p:<index>:<offset>` 并在脚本生成器中严格拒绝非法 ID，但章节书签恢复路径直接从 SharedPreferences 读取 `_viewport_item`，没有执行同样的校验。损坏/旧版本残留的字符串会在 `restoreLegacyBookmarkInWebView` 调用严格生成器时抛出异常，打断阅读页恢复；合法格式但属于其他正文版本的旧段落 ID 也不应压过仍可用的 source UTF-16 位置。此外，`_position_utf16` 只排除了缺省哨兵，负值或超出正文长度的损坏值会被 layout mapper clamp 到章节首尾，造成错误跳转。
- 修复：
  1. 在 `LegacyReaderDomAnchorScripts` 提供统一的 `isValidParagraphIdentity`，脚本构造器和恢复入口共用同一格式规则。
  2. 书签恢复只接受格式正确且能在当前章节段落表中解析的 DOM ID；否则优先使用范围内的 source UTF-16 位置，再回退旧像素位置。
  3. source UTF-16 位置仅接受 `0..normalizedChapterText.length`；损坏值不再被 mapper 静默夹到首/尾。
  4. `restoreLegacyBookmarkInWebView` 再做一次防御性校验；无效 ID 清空 viewport offset 并走已有 scrollY 恢复/重新捕获锚点路径。原生 fallback 的待恢复快照也在执行脚本前校验。
- 实际调用链：BookmarkActivity/章节书签 SharedPreferences → `jumpToChapterBookmark` → 当前章节 paragraph/source-position 解析 → `restoreLegacyBookmarkInWebView` → `LegacyReaderDomAnchorScripts` → WebView evaluateJavascript；无效历史数据走既有像素回退并可重新持久化稳定锚点。Canvas source-map、书签 key、进度、章节身份 fence 与旧数据均不重写。
- 上游依据：固定上游 `Bookmark.kt` 以非负 `chapterPos` 保存章节位置，`BookmarkDialog.kt` 编辑摘录/备注并写回同一 Bookmark；旧 WebView paragraph ID 是 Badcat 自有兼容元数据，不属于 Legado Bookmark 契约。未修改 pinned upstream。
- 回归源码：扩展 `ReaderViewportSnapshotTest` 覆盖合法/空值/负字段/注入式/错误格式 ID；扩展 `SourceBookActivityNativeBookmarkContractTest` 锁定当前章节 ID 解析、UTF-16 范围门禁、像素 fallback 与原生 fallback 保护。
- 边界：只修复历史书签/视口元数据的损坏输入处理；不更改正常书签位置、DOM 数据格式、Canvas 布局、WebView fallback 条件或原始用户数据，不删除旧阅读器主体。
- 状态：生产调用链、回归源码及文档完成静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 任务编号校正：按实际提交先后将并行写入中的重复 task619 分别恢复为唯一的 619（DOM 脚本抽离）、620（备份 I/O worker）、621（批量合并 worker）、622（列表异步加载与分页）、623（空状态换行修正）、624（空状态回归断言修正）；本记录使用 625。历史实现与提交未回滚。
- 下一条第二类专属编号：626。
