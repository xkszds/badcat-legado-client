# 第二类专属编号 626｜将旧 WebView 锚点待处理状态移出 Activity

- 日期：2026-12-26；基线 main：`e3998f62ad7c9d8bbf42a7b7a0e5829981d7edd2`；承接任务 625；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task619 已抽离 DOM 脚本生成，但 SourceBookActivity 仍直接持有 WebView/native Canvas 交接期间的 pending scrollY、bookmark fallback、bookmark identity/documentVersion、legacy-scroll migration、viewport item/offset、native fallback anchor identity 和 highlight UTF-16 定位字段，DOM 状态生命周期仍与大型 Activity 耦合。
- 修复：新增 `LegacyReaderDomAnchorState`，集中拥有这些待处理锚点字段及 native fallback viewport 的条件清理；SourceBookActivity 的保存/恢复、章节切换、WebView page-finished、Canvas hand-off、书签跳转、高亮定位和 rerender 调用链全部改为读写该 state owner。Activity 仍负责 current source/book/chapter、readerDocumentVersion、latestReaderBaseUrl、isFinishing/isDestroyed、异步 callback 与 programmatic-scroll fence。
- 回归源码：新增 LegacyReaderDomAnchorStateTest，覆盖默认空状态、清理 native fallback anchor 时只删除其拥有的 viewport、不误删不同 paragraph 的新 viewport；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 实际接入 state owner 及关键 fence。
- 兼容边界：仅抽离瞬态 pending state，不改变 Room Book progress、SharedPreferences bookmark key、DOM anchor 格式、WebView fallback 触发门禁或 Canvas sourceLayoutMap；旧 WebView 仍不可删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：627。
