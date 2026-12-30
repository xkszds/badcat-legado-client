# 第二类专属编号 490｜新无效滚动锚点取消旧的待恢复位置

- 日期：2026-12-24；基线 main `ca8ce3f79b4df54e4263075e5f23c4c47bc9bb68`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务仍处于 Canvas 阅读位置/生命周期迁移，不提前搭平台、不删除 WebView fallback。
- 根因：Task488 将零 viewport 时的阅读位置恢复改为 pending target，Task489 又增加了 measured chapter anchor 校验。但 `scrollToLayoutPosition()` 只在成功定位且 viewport 已有效后才清除旧 pending。若先收到一个有效请求并排队，随后收到一个更新但无效的 UTF-16 锚点（例如旧朗读位置、已失效书签或不同调用方的过期目标），第二次调用会在空页/无匹配行处提前返回，旧 pending 却仍留存；首次布局时会意外应用更早的目标，违背 latest-wins 和调用方请求顺序。
- 上游对照：固定上游 `TextPage.charSize` 及 `TextLine.chapterPosition` 定义测量页/行的 UTF-16 范围；`TextChapterLayout` 在完成行位置更新后才发布页。当前 Canvas 的 anchor 查找以该不可变 measured page/line 图为准；新请求是否有效与旧 pending 是否仍应保留是两个独立问题。
- 修复：每次进入 `scrollToLayoutPosition()` 时先清除旧 pending，再验证当前章节、测量页和目标 UTF-16 行。新请求若可定位且 viewport 为零，才建立新的 pending；若空页/无匹配行则 fail-closed，旧请求不会在稍后的首次布局中复活。正常已布局路径保持原几何偏移、通知和图片刷新行为。
- 调用链：书签/朗读/其它位置请求 → `showLayoutPosition()` 或 `setReadAloudPosition()` → `scrollToLayoutPosition()` 先 supersede 旧 pending → measured anchor 校验 → 有效新目标入队或立即恢复；无效新目标清空旧目标并返回 false → 首次 `onSizeChanged()` 不会应用过期请求。
- 回归源码：新增 reader contract，锁定清除旧 pending 必须早于章节存在、空 measured pages、无匹配目标等所有提前返回分支，并保留有效目标可正常排队。
- 状态：生产调用链、reader contract、第二类索引及 quick-start 已同步；完成静态源码和固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 491。
