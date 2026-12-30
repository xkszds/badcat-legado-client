# 第二类专属编号 448｜Badcat DOM 净化脚本 fallback 门禁

- 日期：2026-12-24；基于 main `e74c4e82f1639efa9e9cacf65811c45a2ae9a335`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 原生阅读路径不经过 WebView `onPageFinished`，因此启用的 Badcat 任意 DOM 注入脚本会被跳过，造成旧阅读器净化行为丢失。
- 修复：新增 `BadcatPurificationUrlPolicy.requiresWebViewForPage` 与 `BadcatWebViewPurificationAdapter.requiresWebViewForUrl`，复用既有 script-enabled + HTTP(S) URL policy；`scheduleNativePageLayout` 在 CSS/native layout 前检查，需执行脚本时调用 `restorePendingNativeFallbackViewportIfReady()`，确保懒创建 WebView、加载 HTML 并由原 onPageFinished adapter 注入。
- 边界：只保障已验证的 Badcat page-injection script 不被 Canvas 静默绕过；AdMark `markRules` 仍为 opaque data，本任务未执行其 DOM 删除语义，也不宣称已实现。WebView fallback 继续保留。
- 回归：新增纯 JVM policy tests 与 Activity→adapter→fallback 源码契约；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 449。

