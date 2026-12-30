# 第二类专属编号 561｜迁移九宫格 action 12 阅读进度同步

- 日期：2026-12-25；基线 main：`7492dfdf0385faa8a90538975e2e29fd78e0e65c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560。
- 固定上游语义：`ReadView.click(12)` 调用 `ReadBook.syncProgress`；比较 `BookProgress.durChapterIndex/durChapterPos`，本地较新或云端无记录则上传，本地较旧则把云端进度交给用户确认，完全相同则报告同步完成。后台/网络恢复行为受 `AppConfig.syncBookProgressPlus`、`AppWebDav` 与 `NetworkChangedListener` 控制。
- 本地位置来源：Canvas 使用当前 measured chapter UTF-16 经 `LegadoPageReaderProgress.sourcePosition` 和 `sourceLayoutMap` 映射为原文坐标；WebView fallback 使用 `ReadAloudTextMap` 将稳定 paragraph ID 映射为原文 UTF-16，不把 DOM scrollY 像素误写成正文字符位置。
- 持久化：从 Room 按 bookUrl + source origin 读取 Legado Book；按章节 index + URL 校验 Room BookChapter；更新 `durChapterIndex`、`durChapterPos`、`durChapterTitle`、`durChapterTime`，调用 BookDao.update 与 `SourceCallBack.SAVE_READ`。Canvas 页变化/滚动锚点完成后节流保存，切章和 Activity pause 保存最后位置。
- action 12：接入 `AppWebDav.getBookProgress` / `uploadBookProgress` 与 pinned 比较顺序。云端较新时显示确认框；确认后校验目录/Room 章节身份，更新本地 Book，并将远端 UTF-16 位置写入原生位置 key；WebView fallback 可由相同 source position 反查 paragraph ID 恢复。待恢复期间禁止旧章节快照覆盖云端进度，切换到其他章节会清理 pending identity。
- 自动同步：仅 release build 在 WebDAV 已配置、同步开关开启且网络可用时执行；debug build 只保存本地进度，手动 action 12 仍按用户显式操作执行云同步；`syncBookProgressPlus` 启用时监听网络恢复并在云端较新时提示用户确认；pause 比较云端但不弹恢复框，否则 pause 上传本地。自动同步仅对书架书籍运行；手动 action 12 按上游允许当前书籍执行。网络/授权/功能开关关闭时不误报成功。
- 回归源码：新增 `ReaderProgressSyncPolicyTest` 覆盖云端缺失/本地较新、云端较新和完全一致；扩展 `SourceChapterReadAloudHostContractTest` 锁定 action12、Room/SAVE_READ、WebDAV 比较与上传、source UTF-16/DOM paragraph 恢复、网络监听及 pause 路径。同步修正旧 contract 对 action11 仍断言“未迁移”的过期断言。
- 边界：不修改上游 BookProgress/WebDAV 模型、原始 APK/数据或书源正文；不启动网络同步请求作为开发验证，不访问服务器。旧阅读器主体、WebView fallback 与历史位置 key 兼容仍保留，不代表旧阅读器可删除。
- 验证：完成固定上游源码对照、生产调用链静态审查与回归源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow，使用 `[skip ci]`。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN。下一条第二类专属编号 562。
