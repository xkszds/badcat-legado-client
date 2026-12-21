### 第三类专属编号 449｜第六项 — Login UI v2 Activity 仍绕过唯一宿主运行时

- 日期：2026-12-22；承接记录 448；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 448 已把 SourceCatalogActivity 的登录状态检查接到组合根的 SourceScriptRuntime，但独立的 SourceLoginUiV2Activity 仍自行创建 RhinoSourceScriptRuntime、CookieJar、脚本 KV/cache/local-file bridges，并另建 FileBookSourceCatalog。登录表单 render/action 因此仍与搜索/详情/目录/正文的真实宿主隔离；登录 UI 的 source.putLoginHeader、Cookie、JS cache/local files 与后续书源请求并非同一生命周期/运行时。
- 修复：Activity 改为从 BadcatRuntimeBootstrap.factory(applicationContext) 获取唯一 factory，再调用 factory.loginUiService() 和 factory.sourceCatalog().all()；删除页面私自组装 Rhino runtime 与 Cookie/脚本存储桥接。登录 UI state/form/login JSON 仍按原有 app-private preferences 保存，LoginSession store 继续使用同一持久化偏好后端。
- 真实调用链：SourceCatalogActivity → SourceLoginUiV2Activity → BadcatRuntimeBootstrap → 单一 BadcatReadingEngineFactory → 当前已安装 SourceScriptRuntime → LegadoSourceLoginUiV2Service.render/dispatchAction/checkLogin；同一 source catalog 用于 source lookup，登录脚本写入的 login headers/Cookie 与后续 Search/Detail/TOC/Content 共享生产 host。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog，断言 Activity 使用组合根 factory/service/catalog，且不再构造 RhinoSourceScriptRuntime 或独立 FileBookSourceCatalog。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：LOGIN UI V2 ACTIVITY REUSES PRODUCTION HOST + REGRESSION SOURCE ADDED; NOT RUN.

# 第三类 Legado 运行时与验证边界摘要

## Purpose

本文件只保留第三类当前活动范围、关键源码状态和验证授权边界；逐项实施记录以 `03-LEGADO-RUNTIME-INDEX.md` 与 `docs/task-registers/03-LEGADO-RUNTIME.md` 为准，不在此重复历史任务或 CI 流水账。

## Current status — record 450

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 当前活动范围：第三类第六项，Legado Android 宿主接入与引擎端到端验收。
- 记录 448：进程级唯一 factory/engine，所有生产入口借用；SourceCatalogActivity 登录检查使用已安装的 source-scoped runtime；search/detail/TOC/content 共用 gateway、脚本 runtime 和初始目录响应存储。宿主 Android instrumentation 与组合根契约源码已添加，NOT RUN。
- 记录 449：修复遗漏的 SourceLoginUiV2Activity 独立 Rhino/Cookie/目录组合根，登录表单 render/action/checkLogin 现在复用 BadcatRuntimeBootstrap 的生产 SourceScriptRuntime 与 FileBookSourceCatalog；新增 Activity 组合根契约测试，NOT RUN。
- 记录 450：在线书源导入改为复用应用组合根的 FileBookSourceCatalog 实例；新增导入路径契约回归，NOT RUN。
- 引擎 search → detail → TOC → chapter 已有 SourceReadingEngineTest 确定性假传输回归源码；未运行，不得视为端到端验收通过。
- 第三类第 1–5 项已有源码与任务记录；相关回归/验证仍按各记录标记 NOT RUN。第六项推进不改变其验证状态。
- PoC-3 尚未获批准的 nested AJAX/WebView/相关 host 能力继续 fail-closed；单例化宿主不构成门禁批准。

## Validation boundary

- 本轮未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源。
- 未启动或取消 CI，未修改 workflow，未构建 APK，未访问服务器。
- 原始 APK 与原始本地数据保持只读。
- 第一层验证仍须取得本次明确授权；第二层八大类完整验收不得提前启动。
