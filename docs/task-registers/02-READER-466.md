# 第二类专属编号 466｜Canvas 阅读正文接入 TalkBack 无障碍描述

- 日期：2026-12-24；基线 main `a20847c9d8500aeb4777900ecc24b63fa5d62b3a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 的 DOM 文本天然进入 Android 无障碍树；Canvas `LegadoPageReaderView` 虽可聚焦，但 `contentDescription` 仅播报“第几页/共几页”，屏幕阅读器无法读取页面正文。旧阅读器与 Canvas 的正文交互迁移尚未达到无障碍等价。
- 修复：新增有界 `LegadoPageAccessibilityDescription`，组合章节标题、页码和实际可见行文本；连续滚动按 viewport 与测量行几何只提取当前可见行，双页按 chapter UTF-16 顺序排序；空白/图片行和按钮标签提供可读回退。描述长度限制 4000 UTF-16 单元且不会截断代理对。
- 更新时机：章节提交/清空、离散页切换，以及连续滚动的拖动/惯性滚动都刷新描述；连续滚动即使页索引不变、可见行变化也会更新，且仅在描述变化时写入 View。
- 回归源码：新增 JVM helper 测试覆盖章节/页码/正文、空章节、空白行、页码钳制和代理对安全截断；扩展 Canvas reader contract 锁定可见行几何、按钮标签与实时描述接线。
- 边界：这补齐 Canvas 主 View 的正文可朗读文本，不等于完整 WebView 无障碍树等价；链接、图片替代文本、评论/书评及按钮的独立虚拟节点/焦点操作仍需后续迁移。WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记簿和项目清单已同步；仅静态源码/调用链审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 467。
