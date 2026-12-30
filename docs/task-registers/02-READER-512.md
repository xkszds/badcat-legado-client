# 第二类专属编号 512｜阅读器整体无障碍描述朗读图片 alt

- 日期：2026-12-24；基线 main `169ed445287e5ceb846780d7a5ac05a47871f86b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task510/511 已将图片 alt 传入虚拟节点与全屏预览，但 Canvas 主 View 的 `updateAccessibilityDescription()` 仍只读取 `line.text`，图片 placeholder 被作为内部占位字符朗读；独立图片行则统一降级为“图片”。因此 TalkBack 聚焦阅读器主体时，仍听不到图片替代文本。
- 修复：新增生产实际调用的 `LegadoPageAccessibilityLineText`，按 measured image column 的 chapter UTF-16 offset，将 inline `袮` / review `꧁` / HTML object-replacement placeholder 替换为 alt；standalone image line 直接输出 alt；缺少 alt 时保留“图片”回退。ReaderView 的页面描述生成改用该 helper，按钮标签合并逻辑保持不变。
- 调用链：measured TextLine.text + ImageColumn(chapterStart, altText) → AccessibilityLineText → spokenLines → LegadoPageAccessibilityDescription → View.contentDescription。
- 回归源码：新增 JVM helper 测试覆盖 inline UTF-16 位置替换、standalone alt、缺失 alt fallback 和普通文本不变；扩展 reader contract 锁定 ReaderView 的实际调用。NOT RUN。
- 上游边界：固定上游 TextChapterLayout 以 UTF-16 chapterPosition 发布 measured line/column；该任务只把已有 ImageColumn metadata 转成 Android accessibility spoken text，不改上游排版/分页坐标。
- 边界：补齐 Canvas 主 View 描述中的图片 alt，不改变独立虚拟图片节点及预览弹窗路径；不代表真实 TalkBack/OEM、CSS/HTML、DOM injection/AdMark 或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链/回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 513。
