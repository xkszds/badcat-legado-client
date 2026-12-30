# 第二类专属编号 405｜原生阅读器重排版时保存真实可见视口

- 日期：2026-12-23；起始 main HEAD：`f65e2c0a67bfade24ccfb228d8d9e8774177aea1`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务目标：推进新原生阅读器取代旧 WebView 阅读器；本记录只关闭重排版时的阅读位置所有权缺口，不代表已完成整体替换或允许删除旧阅读器。

## 根因与修复

- 旧逻辑在 `renderReaderDocument()`、`onResume()` 和高亮规则刷新时无条件读取 `body.scrollY`。当 Canvas 原生阅读器已经接管可见视口时，WebView 已隐藏，其滚动位置是陈旧状态；切换字体/行距/主题/CSS、恢复 Activity 或刷新高亮时，重排版会错误地以隐藏 WebView 的位置覆盖原生页码/滚动正文位置。
- 新增 `preserveReaderPositionForRerender()`，严格按当前可见视口 owner 保存位置：Canvas 使用 `persistNativePagePosition()`（含连续滚动 source-map UTF-16 位置），实验段落列表使用 `persistParagraphViewport()`，仅旧 WebView fallback 才读取 `body.scrollY`。
- 将视口捕获放在 `renderReaderDocument()` 失效 native layout / 清空当前章节之前；移除 `onResume()` 和高亮刷新处对隐藏 WebView 的直接读取，避免双重或错误状态写入。
- 新增 Activity source-contract 回归，检查三种 viewport owner 分流、native 状态失效前持久化，以及 onResume/高亮刷新不再直接读取隐藏 WebView scrollY。

## 上游与调用链审查

- 固定上游 `TextChapterLayout` 的阅读位置属于当前 `TextPage` / `ReadBook.durChapterPos`；本地 Canvas 对应的章节位置由 `LegadoPageReaderView.currentChapterPositionUtf16` 和 `LegadoPageSourceLayoutMap` 转回原始章节 UTF-16 坐标。
- Activity 原生页回调已调用 `persistNativePagePosition()`；此修复让所有会销毁/重建布局的入口先走同一位置持久化边界，避免将 WebView 的历史滚动值混作当前阅读进度。
- 本次不删除 WebView；CSS、纯文本混合段落、特殊高亮和实验段落阅读等 fallback 仍未全部迁移，必须继续完成原生能力闭环后再删除。

## 验证状态

- 生产代码、回归源码及第二类索引/快速启动文档已同步。
- GitHub 源码静态审查：已完成；Gradle/JUnit/第一层 CI/API 28/API 35/Android instrumentation：NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 本提交使用 `[skip ci]`，避免未经验证授权触发 reader acceptance workflow；第二层八大类验收未启动。
- 状态：NATIVE/PARAGRAPH/WEBVIEW VIEWPORT OWNERSHIP FIXED IN SOURCE; TEST SOURCE ADDED; NOT EXECUTED; LEGACY READER RETIREMENT NOT COMPLETE.
