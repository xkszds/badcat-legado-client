# 第二类专属编号 572｜迁移按书籍保存的翻页动画选择

- 日期：2026-12-26；基线 main：c4088b70cf7eea11a4984c25ff86f326d85ddaf9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 571。
- 功能缺口：固定上游阅读菜单提供页面动画选择，选项为默认、覆盖、滑动、仿真、连续滚动和无动画，并通过 Book.setPageAnim() 保存到当前书籍配置。Badcat Canvas 已支持五种动画并从 models.book.getPageAnim() 读取书籍配置，但阅读工具菜单没有相应入口，用户无法在阅读中切换本书动画。
- 迁移：阅读工具菜单新增翻页动画；选择项按上游 -1..4 编码写回当前书籍 Book.config.pageAnim 并持久化 Room；保存成功后调用现有 renderReaderDocument() → scheduleNativePageLayout()，沿用当前 source anchor 保存/恢复和 request generation fence，无需重新请求章节正文。对话框使用独立自动翻页 pause owner。
- 兼容：历史连续滚动阅读模式偏好只在本书未显式设置 pageAnim（null/-1）时作为旧设置迁移覆盖；用户一旦选择本书动画，明确书籍配置优先。布局中的 FULL 图片滚动语义同步使用同一个有效 pageAnimMode，避免正文动画与图片布局依据不同配置。
- 固定上游：核对 ReadBookActivity.kt 的 menu_page_anim → showPageAnimConfig、BaseReadBookActivity.showPageAnimConfig() 和 Book.setPageAnim()/getPageAnim()（均为 330e606c4d57e08adc056ff8ab7a4132c784da9）；保持默认值 -1 及 PageAnim 0..4 编码。
- 回归源码：新增 SourceChapterPageAnimationContractTest，锁定菜单入口、选项顺序/编码、Room 持久化、重新排版调用、历史连续滚动偏好优先级与 FULL 图片布局共用有效动画模式。
- 边界：只迁移阅读器基本控制能力；不改变五种动画实现、不修改原始 Legado 上游、不删除旧阅读器主体或 WebView fallback。
- 状态：完成生产调用链与固定上游源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：573。

---
