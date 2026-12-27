# 第二类专属编号 680｜仅在 DOM 锚点成功持久化后完成旧像素进度迁移

- 日期：2026-12-27；基线 main：`df0ca58bbb98230b470ba890c3ecb8a7de5a8c43`；承接任务679；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务679的 lease completion 接在 `saveCurrentScrollPosition(onViewportPersisted)` 后，但 `persistReaderViewport` 原先无论 DOM capture 成功、结果为空、文档 fence 失效还是 evaluator 异常，都会调用无结果 callback。迁移状态机因此可能在没有写入有效 paragraph anchor 时清除 lease；后续 Canvas layout 又会因旧 pixel-only preference 重新创建 lease，造成不必要的 WebView document reload/反复迁移，且无法区分“保存流程结束”和“锚点确已持久化”。
- 修复：将 viewport persistence completion 改为显式 Boolean 结果；只有当前 source/book/chapter/document fence 有效且 paragraph snapshot 已写入 viewport preferences 时，才允许 `completeAfterViewportCapture` 清除 migration lease。pause/save 的完成回调仍在无 anchor、失效或异常时被唤醒，避免阻塞既有进度同步。
- 重试闭环：匹配的 pending lease 若对应 WebView document 已加载，不再重复请求 reload，而是进入 `captureLoadedDocument` 路径；capture 失败时保持 WebView 可见并保留 lease。后续滚动/保存或布局重试可直接在已加载 DOM 上再次捕获；成功持久化后清除匹配 lease 并重新调度 Canvas layout。新 lease 在尚无已加载文档时仍按原路径加载；新 lease 遇到旧文档时仍先 invalidate 再 reload。
- 上游契约：固定 `ReadBookActivity.onPause()` 在 `ReadView.updateScrollReadPosition()` 后调用 `ReadBook.saveRead()`；本地 pause callback 仍保证同步流程继续，不把 DOM anchor capture 失败升级为阅读保存阻塞。此任务只修复 Badcat 旧像素进度到 paragraph anchor 的迁移门禁，不改变 Legado Bookmark/chapterPos 或 Canvas source UTF-16 契约。
- 回归源码：扩展 `LegacyReaderPositionMigrationTest`，覆盖已加载文档走 capture 而非 reload、未加载文档继续 load、未成功持久化 anchor 不得完成 lease、成功后只清理匹配 lease；扩展 Activity contract 锁定 capture 结果、重试路径及实际生产接线。
- 验证边界：仅完成当前 main、生产调用链、固定上游 `ReadBookActivity.kt` / `ReadView.kt` 与回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。提交使用 `[skip ci]`。
- 下一条第二类专属编号：681。
