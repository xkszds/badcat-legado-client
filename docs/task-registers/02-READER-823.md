# 第二类专属编号 823｜启用 Canvas 安全子集 white-space: break-spaces

- 日期：2026-12-29；基于 main `2d0cf8a45b1bb8eb470c9fb450808ebf48d7e7b9`；承接任务822；核对 `ReaderCssDocument` white-space 值白名单、`LegadoPageHtmlSpannedParser` 的 source-mapped whitespace projection、`LegadoPageHtmlLayoutProducer.breakSpacesWhitespaceIsSafe` 及已有 instrumentation 覆盖。
- 发现：CSS parser 已接受 `break-spaces`，文本投影也保留空格，measured producer 已实现“仅孤立内部 U+0020 空格可发布”的安全门；但 `CssWhiteSpaceSpan` 构造校验漏掉 `break-spaces`，导致该已有支持分支无法到达；parser contract test 还把 `break-spaces` 同时列为 unsupported，却在同一测试中期待其成功。
- 改动：
  1. `CssWhiteSpaceSpan` 允许 `break-spaces`，使已存在的 whitespace normalization/source-map/producer safety gate 连通；不放宽对连续、首尾空格、TAB/form-feed 或自动换行边界的限制。
  2. parser test 将真正未知值 `unknown-value` 留在 unsupported 列表；保留 break-spaces 的成功断言，并补充 B 字符 source-to-layout/layout-to-source 往返映射。
  3. 更新 CSS 文档：`pre`/`pre-wrap`/`pre-line` 已有原生支持；`nowrap` 有 bounded fit gate；`break-spaces` 只支持孤立内部 U+0020 子集；复杂空白仍显式 fail closed。
  4. 修正 no-wrap layout 注释，准确描述水平装饰阻止扩宽、后续 fit gate 负责 fail closed。
- 验证：NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API28/API35/CI/APK。仅源码和现有测试契约静态核对；未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：824。