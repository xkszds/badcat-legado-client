# 第二类专属编号 428｜段落 renderer 章节身份改为无碰撞精确快照

- 日期：2026-12-24；基于 main `e6d63a6be11e5eec458b203dee7d8cb17ef79e50`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 427。
- 根因：任务 427 已把 source/book/chapter/stable index 与正文、图片锚点纳入回调身份，但正文和图片锚点只比较 Kotlin `hashCode()`。哈希不是唯一身份；不同正文或不同图片锚点列表存在碰撞可能，可能让同 URL/目录项的旧段落回调错误通过身份门禁。
- 修复：DOM 锚点读取、进入段落模式的进度 post、视口恢复 post 均捕获不可变正文 String 快照与 `currentChapterImageAnchors.toList()` 快照；章节身份 helper 改为正文字符串和 data-class 图片锚点列表精确相等。段落布局提交元数据也保存精确快照，持久化和回调校验统一比较相同快照，不再依赖 hash 值。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()/renderParagraphContent()` 按当前 `TextChapter` 同步切换 renderer 并提交当前章节；Badcat 的异步 DOM/RecyclerView 回调需自行建立身份 fence。本次只提高本地 fence 的身份判定精度，不改变上游段落语义。
- 回归：扩展 `paragraphModeDomAnchorCallbackRequiresFullChapterIdentity` 与 `paragraphModeQueuedProgressAndViewportRestoreRequireCurrentLayoutIdentity`，锁定精确 String/List 快照捕获、提交及相等校验，并防止回退到 hash 身份。
- 边界：只消除任务 427 章节身份哈希碰撞窗口；不删除实验段落 RecyclerView、旧 WebView fallback、DOM fallback 或第四类净化依赖，不宣称新旧阅读器等价。
- 状态：生产调用链、Activity 源码契约及第二类索引/登记簿、快速启动、构建状态和项目完成清单已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 429。
