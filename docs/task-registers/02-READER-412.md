# 第二类专属编号 412｜原生阅读进度按章节身份隔离并跨翻页模式持久化

- 日期：2026-12-23；基于 main `61ebf8f551ee58f923d826c054d668e6f96accfb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 本任务接续 410 的布局失效/WebView 可见性修复与 411 的段首标点悬挂接线；保留 411 的 hanging-punctuation 请求快照和 ZhLayout/StaticLayout 调用链，不回退其实现。

## 根因

- `renderReaderDocument()` 在章节 URL/正文/索引更新后仍会调用位置保存；只判断 `nativePageReaderActive` 或 `paragraphModeActive` 会把上一章 Canvas 页码或旧段落 rows 的 viewport 写进新章节 key。
- 原生位置此前主要在连续滚动模式保存 source UTF-16，封面/滑动/仿真/无动画等模式只保存页码；字体、CSS、窗口尺寸或段首标点布局变化后，旧页码不再对应相同正文位置。
- 段落 adapter 的旧 rows 在新章节 `renderReaderDocument()` 进入时尚未提交新 rows；仅检查模式开关无法证明可见列表属于当前章节。
- task410 已让原生布局失效时 WebView fallback 可见，但布局/CSS失败后仍可能展示隐藏期间的旧 WebView 滚动位置；进程重建时原生位置也未同步到通用段落 viewport key。
- 原生分页进度、书签、朗读位置和跨模式恢复依赖 sourceLayoutMap；若缺失或覆盖长度与正文不一致，不能安全发布原生分页。
- WebView 程序化滚动回调把 `completeProgrammaticScroll()` 放在 documentVersion 条件的短路表达式后；旧文档回调一旦过期就不完成 generation，`isProgrammatic` 可能一直保持 true，后续用户滚动和 viewport 持久化被错误抑制。

## 修复

- 增加独立 `nativePageLayoutFence`，校验 session/request generation/source/book/chapter/stable catalog index/text length；额外校验正文 hash、标题 hash 和当前 `BookContent` 对象身份。布局请求发布前校验 bodyBlocks hash；常规翻页保存只做 O(1) 对象身份检查，避免每次翻页对整章 blocks 重新计算 hash。
- stable catalog index 使用 `chapters[currentIndex].index`，不使用可能被异步目录刷新改变的列表位置；布局 current predicate、`isNativePageLayoutForCurrentChapter()` 和 `isNativePageReviewContextCurrent()` 全部采用同一稳定索引，防止同章目录刷新误判，也避免不同章误用同一页状态。
- `persistNativePagePosition()` 在所有 native page animation 模式都保存 source UTF-16 anchor；重排版使用 `pageOffsetTable.pageIndexForPosition()` 重新计算页码，只有连续滚动模式再恢复页内 layout offset。旧版本只有 page index 的数据保留兼容 fallback；越界 source position 会先 clamp，映射失败则回退旧 page index。
- 原生位置在生命周期保存/章节切换/重排版时，同步写入通用 chapter viewport item/offset/source position；因此进程重建后的段落模式与 WebView fallback 可从同一段落附近恢复。普通翻页回调不重复计算整章段落表。
- 段落 rows 保存 source/book/chapter URL/stable index/text hash/image-anchor hash；`persistParagraphViewport()` 只有在 adapter rows 身份与当前章节完全一致时才保存，并同步更新 native source-position key。
- fallback snapshot 同时记录 source/book/chapter URL/stable index/text hash；恢复前验证完整身份、`body.url == latestReaderBaseUrl` 和 WebView 已加载完成。onPageFinished 成功、fallbackTarget 兜底、章节切换和 bookmark 优先路径都会清理/消费对应快照，避免旧章节或旧滚动位置覆盖新状态。
- 原生布局发布前强制 `sourceLayoutMap` 存在且 `sourceLengthUtf16 == sourceText.length`；不满足时沿用 task410 的 WebView fallback，不发布无法映射进度/书签的 Canvas 页面。
- 所有 WebView 程序化滚动完成回调都先调用 `completeProgrammaticScroll(generation)`，再判断 documentVersion/chapter 是否仍有效；旧文档回调不再因短路条件留下 programmatic 状态。

## 上游契约

- 固定上游 `TextPage.chapterPosition` 表示该页首行在章节中的位置；`TextChapter.getReadLength(pageIndex)` 以对应页的 `chapterPosition` 返回阅读位置，`getPageIndexByCharIndex` 则按章节字符位置反查页索引。本地保存 source UTF-16、重排后反查 pageOffsetTable，与此契约一致。
- 保留 task411 pinned `TextChapterLayout` 段首标点悬挂的开关、缩进和 RTL 处理；本任务只统一阅读位置身份和持久化，不改其排版语义。

## 回归与验证边界

- 扩展 `SourceChapterReadAloudHostContractTest`，覆盖稳定目录 index、native layout fence、review fence、所有翻页模式 source anchor、段落 rows 身份、通用 viewport 持久化、WebView fallback 当前文档门禁、bookmark 优先级、sourceLayoutMap 完整性、章节切换保存顺序，以及过期 WebView 回调必须先完成 programmatic scroll generation。
- 生产 Activity 调用链、回归源码及第二类索引/快速启动/任务登记已同步；本轮仅做 GitHub 源码静态审查，Gradle/JUnit/Android instrumentation/API28/35/第一层 CI 未执行，未构建 APK。
- 未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。
- 这是一项阅读位置/生命周期闭环修复，不代表旧阅读器已经可以删除；CSS/混合正文、资源、链接交互、完整功能等价与整体验收仍须完成。

