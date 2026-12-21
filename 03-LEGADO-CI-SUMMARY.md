# 第三类 Legado 运行时与验证边界摘要

## Purpose

本文件只保留第三类当前活动范围、关键源码状态和验证授权边界；逐项实施记录以 `03-LEGADO-RUNTIME-INDEX.md` 与 `docs/task-registers/03-LEGADO-RUNTIME.md` 为准，不在此重复历史任务或 CI 流水账。

## Current status — record 448

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 当前活动范围：第三类第六项，Legado Android 宿主接入与引擎端到端验收。
- 记录 448：应用进程持有唯一 `BadcatReadingEngineFactory` / `SourceReadingEngine`；生产页面、在线导入、加书架与封面加载统一借用；Login UI v2/checkLogin 复用已安装的 source-scoped `SourceScriptRuntime`；search/detail/TOC/content 共用同一 gateway、脚本 runtime 和初始目录响应存储。宿主 Android instrumentation 与组合根契约回归源码已添加，NOT RUN。
- 引擎数据链 `search → detail → TOC → chapter` 已有 `SourceReadingEngineTest` 确定性假传输回归源码；未运行。不得将宿主对象身份测试或现有引擎测试源码视为端到端验收已通过。
- 第三类第 1–5 项已有源码与任务记录；相关回归/验证仍按各记录标记 NOT RUN。第六项推进不改变其验证状态。
- PoC-3 尚未获批准的 nested AJAX/WebView/相关 host 能力继续 fail-closed；单例化宿主不构成门禁批准。

## Validation boundary

- 本轮未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源。
- 未启动或取消 CI，未修改 workflow，未构建 APK，未访问服务器。
- 原始 APK 与原始本地数据保持只读。
- 第一层验证仍须取得本次明确授权；第二层八大类完整验收不得提前启动。
