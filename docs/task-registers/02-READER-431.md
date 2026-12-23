# 第二类专属编号 431｜Canvas 接管旧 WebView 视口锚点与像素偏移

- 日期：2026-12-24；基于 main `175fac76313b74eda257d2bc2424fad15ea6cb15`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 430。
- 根因：Canvas 成功布局后的初始恢复只读取 `nativeScrollPositionKey` 与旧页码；旧 WebView fallback 保存的稳定 DOM 段落 ID（`_viewport_item`）和 viewport pixel offset（`_viewport_offset`）未被 Canvas 接管路径读取。章节从旧 fallback 切换到 Canvas 时，若没有原生 UTF-16 进度 key，会回到默认页，丢失旧阅读位置。
- 修复：布局提交时按 source/book/chapter 对应的视口 key 读取旧 DOM item ID；通过当前章节的 `ReadAloudTextMap.paragraphs(expectedText)` 精确解析为 source UTF-16 起点；原生保存的 UTF-16 位置优先，旧 DOM 锚点只作为兼容回退。连续滚动模式通过 sourceLayoutMap 映射后，连同持久化 viewport pixel offset 调用 `showLayoutPosition`；离散分页仍按 source position 选择包含页。成功恢复后清空内存 pending anchor，持久化数据保留。
- 上游对照：固定上游章节位置以正文坐标/布局位置驱动分页；Badcat 的旧 WebView 位置以 DOM paragraph ID 与 viewport offset 表示，因此迁移时必须通过相同章节文本的 ReadAloudTextMap 转换，不直接把 WebView scrollY 当作 Canvas 坐标。
- 回归：扩展 Activity 源码契约，锁定旧 DOM ID → UTF-16 → sourceLayoutMap → Canvas layout position 的真实接线与 offset 恢复；补充段落 ID 与 UTF-16 起点一致性单元断言。
- 边界：只关闭旧 WebView 视口状态切换到 Canvas 时的位置丢失；不删除 WebView fallback、DOM 朗读高亮、CSS/HTML 兼容或第四类净化依赖，不宣称新旧阅读器整体等价。
- 状态：生产恢复调用链、Activity 源码契约、ReadAloudTextMap 单元断言和第二类文档已同步；静态源码审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 432。

