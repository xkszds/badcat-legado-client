# 第二类专属编号 407｜原生朗读清理与段落模式退出不再访问隐藏 WebView

- 日期：2026-12-23；起始 main HEAD：`2b4dd1f8f7e1ec450cdf2b80cac4678915df7a7d`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 修复

- `clearReadAloudHighlight()` 之前即使 Canvas 已接管或段落列表可见，也无条件执行隐藏 WebView 的 DOM 清理脚本。现在只清理当前 renderer owner：native ReaderView / ParagraphAdapter；只有 WebView fallback 可见时才调用 DOM。
- `exitParagraphMode()` 之前先通过 WebView DOM 恢复 paragraph scroll，再切回 Canvas；当 native chapter 已完整可用时这段操作只写入隐藏 WebView，最终 Canvas 又从 UTF-16 anchor 定位，属于错误 owner 的冗余操作。现在 native-ready 分支直接由 paragraph ID → UTF-16 → native page index 恢复；仅 native layout 尚未完成时保留 WebView scroll restoration。
- 新增 Activity source-contract，锁定 native cleanup 和 exit 分支不访问隐藏 WebView，同时保留未完成 native layout 的兼容 fallback。

## 验证状态

- 生产调用链和回归源码已同步；静态审查完成。Gradle/JUnit/CI/API28/35/Android instrumentation NOT RUN；未构建 APK、未修改 workflow、未访问服务器。第二层八大类验收未启动。
- 状态：NATIVE/PARAGRAPH READ-ALOUD CLEANUP AND MODE EXIT NO LONGER DEPEND ON HIDDEN WEBVIEW; TEST SOURCE ADDED; NOT EXECUTED.
- 旧阅读器仍未退役，尚有 CSS/混合正文/高亮等正常阅读能力待原生接管。
