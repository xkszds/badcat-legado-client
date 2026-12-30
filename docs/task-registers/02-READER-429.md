# 第二类专属编号 429｜Canvas 布局与 fallback 章节身份改为精确快照

- 日期：2026-12-24；基于 main `5fc2e9ff98b3f3832b19bcd8d47824f932876d83`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 428。
- 根因：任务 428 关闭了段落 renderer 的正文/图片锚点 hash 身份碰撞，但 Canvas 布局仍用正文/标题 hash 和 bodyBlocks hash 校验异步请求；Canvas 已发布布局的持久化身份也保存正文/标题 hash。原生布局失败后待恢复的 fallback viewport 另用正文 hash 判断章节是否仍匹配。哈希碰撞会使旧 Canvas 结果或旧 fallback 视口状态被误认为当前章节。
- 修复：Canvas 布局请求的 current predicate 改为正文、标题字符串精确相等，bodyBlocks 与当前 ProcessedBookContent.textList 使用 List 精确相等；发布成功时保存正文 String、正文块 List、标题 String 快照，持久化身份 helper 逐项精确比较。待恢复 fallback viewport 同样保存/比较正文 String 快照。所有布局失效/销毁路径同步清空新快照字段。
- 上游对照：固定上游 `ReadBookActivity` 以当前 `TextChapter`/BookChapter 模型执行同步布局与状态提交；Badcat Canvas 使用异步布局 job 与延迟 fallback viewport，因此必须用本地不可变快照保护异步结果，不改变上游章节内容或分页契约。
- 回归：扩展 `nativeReaderPositionPersistenceIsBoundToChapterIdentityAndSourceOffsets`，锁定 Canvas 正文/正文块/标题精确身份、请求 current predicate 的精确 List 比较，以及 fallback viewport 精确正文快照，防止重新引入 hash 身份。
- 边界：只消除 Canvas 布局发布/持久化及 fallback viewport 的章节哈希碰撞窗口；不删除 WebView fallback、段落 renderer 或第四类净化依赖，不宣称新旧阅读器等价。
- 状态：生产调用链、Activity 源码契约、第二类索引/登记簿、快速启动、构建状态和项目完成清单已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 430。
