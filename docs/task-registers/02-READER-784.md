# 第二类专属编号 784｜进入脚本必需的 WebView fallback 前保存 Canvas 阅读位置

- 日期：2026-12-28；基于 main `63bc2ff0609d0686ab0118c1bad90e7047f088de`；承接任务783；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与修复

- `scheduleNativePageLayout()` 的 DOM 注入必需分支早于普通 Canvas rerender 的位置保存分支；当当前章节已经由 Canvas 显示，随后因页面脚本策略变化必须切换到 WebView fallback 时，旧分支直接加载 DOM 文档，可能丢失当前 Canvas viewport/source anchor。
- 在进入脚本必需 fallback 前，复用同一套 `preserveReaderPositionForRerender()`；仅当不是替换预览、当前 Canvas 确实活跃且布局身份仍匹配时保存，随后再创建/恢复兼容 WebView。保存路径同时记录 DOM fallback viewport anchor 与原生进度，不引入第二份位置状态。
- 替换预览期间不持久化临时正文位置；首次加载时 Canvas 未活跃则保持原流程。

## 生产调用链与回归

- `scheduleNativePageLayout → requiresWebViewForUrl → preserveReaderPositionForRerender → nativeParagraphViewportSnapshot/persistNativePagePosition → restorePendingNativeFallbackViewportIfReady → LegacyReaderDocumentAdapter`。
- 新增 Activity contract，锁定脚本 fallback 分支先保存当前 Canvas viewport，再恢复 WebView；并确认保存路径写入 native fallback anchor 与原生进度。

## 边界

- 不改变脚本匹配、注入时序、WebView JS lease、DOM anchor 格式或历史进度 key；不改变 Canvas 不支持内容的 fail-closed 策略，不删除旧阅读器主体或 WebView fallback。
- 仅完成源码与回归源码静态审查；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK，未访问服务器或操作原始 APK/数据。
