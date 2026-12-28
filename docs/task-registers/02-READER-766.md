# 第二类专属编号 766｜修复超宽预格式段落的 TAB 停靠点覆盖

- 日期：2026-12-28；基于 main `bdcd00c2f770079b25ab7fa9b1044d4a826592bf`；承接任务765；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 根因与生产修复

- 任务764/765 的 TabStopSpan grid 只生成到 viewport 宽度附近。若预格式段落先出现超出 viewport 的不可断词串，再出现 TAB，Android 找不到大于当前水平位置的显式停靠点，会退回平台默认 20px tab increment，导致 CSS 八空格/显式 tab-size 语义失效。
- measured producer 现在使用 `Layout.getDesiredWidth` 估算整个段落的排版宽度，并额外纳入 viewport 与每个 TAB 的间隔余量，生成覆盖超宽前缀的段落级停靠点。
- 保留 512 个 stop 的硬上限；宽度异常、非有限值或需要超过上限时 fail-closed，不让错误停靠结果静默进入 Canvas。
- TabStopSpan 使用段落范围上的 `SPAN_EXCLUSIVE_EXCLUSIVE`，避免在段落边界插入内容时意外扩展 span。正文字符、source/layout UTF-16 长度与坐标不变。

## 实际调用链与回归源码

HTML/CSS parser（CSS 默认 8 或最深 tab-size marker）→ measured producer（当前字体间隔 + 段落宽度上界）→ paragraph TabStopSpan grid → StaticLayout → measured columns → Canvas。
- 新增超宽不可断前缀后接 TAB 的 StaticLayout 回归源码，断言 TAB 后字符仍落在正确的下一个 CSS stop，而非 Android 默认 20px stop；同时锁定原始字符串及 UTF-16 长度不变。
- 沿用既有默认 8-space、显式 tab-size 和混合字体 fail-closed 回归源码。

## 边界与验证

- 此修复只补齐超宽段落的 TAB stop 覆盖，不实现 CSS `white-space:pre` 的全行不换行，也不改变 `pre-wrap`/ `pre-line` 的折叠与换行语义。
- 仅源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。
