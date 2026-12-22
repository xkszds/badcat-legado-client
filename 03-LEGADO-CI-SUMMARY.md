### 第三类专属编号 453｜第六项 — 单章正文接入 pinned Legado WebBook 原生执行链

- 日期：2026-12-22；承接记录 452；起始 main HEAD：c5c38d74fc39fc00b2daa1bc1cb7a11123582fd7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因闭合：阅读器单章正文此前由 SourceChapterContentService 自行请求并运行受限 CSS parser，随后才把已提取文本交给 ContentProcessor；生产服务没有调用 pinned WebBook.getContentAwait(BookSource, Book, BookChapter)，因此普通源 AnalyzeUrl/webJs/sourceRegex、JS 源 JsSourceBook 分派及原生 BookHelp token/cache/save 生命周期没有进入阅读器正文路径。
- 实现：BookContentProcessor 增加可选原生单章 loader 契约；生产 LegadoBookContentProcessor 从 Room 解析真实 Book、完整 BookSource JSON，并按章节 index + URL 唯一解析 BookChapter，再调用 WebBook.getContentAwait(..., needSave=true)。pinned WebBook 继续拥有请求/规则/登录/JS 源分派与 BookHelp 持久化 token，不复制第二套请求或缓存 owner。
- 正文适配：将 WebBook 返回的已格式化 HTML/文本通过共享 HTML 清理器转换为章节纯文本与 UTF-16 图片锚点，再交给现有 Legado ContentProcessor 执行标题、替换规则与段落处理；缓存中的原生 HTML 与既有纯文本缓存均经过同一转换/图片锚点恢复路径。单章处理也改为按 index + URL 唯一匹配持久化章节，避免同 URL 多章节误绑。
- 回归源码：新增 SourceChapterContentService 原生单章路径回归（断言不再调用 CSS HTTP gateway、图片 URL/偏移保留）；新增生产组合契约回归，锁定 WebBook 委托、needSave=true、精确章节身份与 service 路由。
- 范围边界：第三类第六项仅关闭引擎宿主到 pinned Legado 单章正文执行链的断点；不改第二类阅读器分页/布局，不开放 PoC-3 未批准的 nested AJAX/WebView 宿主能力，不改批量正文入口或 Room schema，不触碰原始 APK/原始数据。
- 验证边界：仅完成源码/上游静态对照与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER WEBBOOK PATH + HTML/IMAGE-ANCHOR ADAPTER + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 452｜第六项 — 阅读器正文服务尚未接入 pinned Legado 原生单章执行链

- 日期：2026-12-22；承接记录 451；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链证据：SourceChapterActivity.loadChapterAt()/loadInitial() 调用 ReadingEngine.chapterContent；SourceReadingEngine 将请求交给 SourceChapterContentService.load；该服务自行通过 SourceHttpGateway 拉取分页响应，再由 CssChapterContentParser.parseWithScripts 解析，最后才调用 LegadoBookContentProcessor.process。LegadoBookContentProcessor.process 只对已取得的 rawContent 调用 pinned ContentProcessor 做标题/正文替换，不负责原生请求与规则执行。
- 与上游差异：固定上游 WebBook.getContentAwait(BookSource, Book, BookChapter, ...) 自己执行 AnalyzeUrl、contentRule.webJs/sourceRegex、登录检查、普通源 BookContent.analyzeContent 与 JS 源 JsSourceBook.getContentAwait，并管理 BookHelp 正文缓存/token。当前服务没有调用该入口。当前 CssChapterContentParser.parseWithScripts 明确拒绝 webJs、sourceRegex、subContent、imageDecode、payAction、callBackJs、contentBatch 等字段；MainJsSourceGuard 又在单章正文服务入口拒绝 mainJs 纯 JS 书源。因此当前链路只是受限规则子集，不等同完整 Legado 单章正文执行。
- 影响：普通 CSS/JSON/脚本规则中已支持的子集仍可经当前引擎工作；依赖上述原生字段、WebView/图片解码/支付回调或 mainJs 的书源会返回 UNSUPPORTED_RULE/解析失败，不能宣称完整书源兼容或真正接通 Legado 原生正文引擎。
- 处理决策：本轮未做表面绕过，也未将 rawContent processor 直接替换成 WebBook 调用。要安全接入，必须先设计 Android 侧 source-aware native content loader/执行接口，让持久化 Book、BookSource、BookChapter、AnalyzeUrl transport、登录/Cookie/脚本 runtime、BookHelp cache token 与阅读器图片锚点/分页返回形成同一调用链；并保证批量正文与单章回退语义一致。仅在 parser 中删掉拒绝字段或放开 MainJsSourceGuard 会造成能力虚报，禁止这样处理。
- 下一步：第六项继续以“原生正文调用链接合”为阻塞主线，先完成 loader 接口与生命周期/缓存/图片锚点契约设计，再追到实际生产代码实现并补回归；不启动验证。
- 验证边界：仅完成 GitHub 当前 main 与固定上游源码静态调用链审查及文档登记；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：CONFIRMED NATIVE SINGLE-CHAPTER EXECUTION GAP; DOCUMENTED AS OPEN BLOCKER; NO PRODUCTION FIX CLAIMED; NOT RUN.

### 第三类专属编号 451｜第六项 — Legado SourceHelp/SourceConfig 仍持有旁路目录实例

- 日期：2026-12-22；承接记录 450；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：在统一在线导入与 Login UI 后，继续检索生产目录实例构造点，发现 pinned Legado 的 SourceHelp 与 SourceConfig 两个进程级 helper 仍各自 lazy 创建 FileBookSourceCatalog(appCtx)。它们最终访问同一 Room BookSource DAO，因此没有第二份持久化数据；但来源查找、删除/启停、评分清理等仍绕过 BadcatRuntimeBootstrap 持有的目录对象，单例目录契约尚未覆盖全部 Legado helper。
- 修复：SourceHelp 与 SourceConfig 均改为延迟获取 BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()；保留原有 runBlocking/IO、Room DAO、错误 fail-closed、删除后状态清理及 RSS DAO 行为，不改写入 owner 或数据格式。调用发生在宿主尚未初始化时，bootstrap.factory 会同步完成同一进程唯一宿主初始化；正常宿主路径则直接复用已安装实例。
- 回归源码：新增 BadcatReadingEngineFactoryNestedAjaxHostContractTest.legadoSourceHelpersBorrowTheApplicationHostCatalog，分别锁定两个 helper 从组合根取 catalog，且不再自行构造 FileBookSourceCatalog。
- 边界：仅统一 BookSource catalog 对象身份；不改 SourceHelp 的 RSS 独立 DAO、Cookie/JS 状态清理、规则执行、WebView/nested AJAX 能力或阅读器 UI。PoC-3 未批准能力继续 fail-closed。
- 验证边界：完成源码及文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：SOURCEHELP + SOURCECONFIG REUSE APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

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

## Current status — record 453

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 当前活动范围：第三类第六项，Legado Android 宿主接入与引擎端到端验收。
- 记录 448：进程级唯一 factory/engine，所有生产入口借用；SourceCatalogActivity 登录检查使用已安装的 source-scoped runtime；search/detail/TOC/content 共用 gateway、脚本 runtime 和初始目录响应存储。宿主 Android instrumentation 与组合根契约源码已添加，NOT RUN。
- 记录 449：修复遗漏的 SourceLoginUiV2Activity 独立 Rhino/Cookie/目录组合根，登录表单 render/action/checkLogin 现在复用 BadcatRuntimeBootstrap 的生产 SourceScriptRuntime 与 FileBookSourceCatalog；新增 Activity 组合根契约测试，NOT RUN。
- 记录 450：在线书源导入改为复用应用组合根的 FileBookSourceCatalog 实例；新增导入路径契约回归，NOT RUN。
- 记录 451：SourceHelp 与 SourceConfig 改为复用应用组合根目录实例；新增两个 helper 的宿主目录契约回归，NOT RUN。
- 记录 452：确认阅读器单章正文仍未接入 pinned WebBook.getContentAwait 原生执行链；该阻塞由记录 453 的生产单章 loader 接线处理，相关回归源码 NOT RUN。
- 记录 453：生产单章 loader 已委托 pinned WebBook.getContentAwait；Room 身份校验、HTML/图片锚点适配和 ContentProcessor 接线已补源码，NOT RUN。
- 引擎 search → detail → TOC → chapter 已有 SourceReadingEngineTest 确定性假传输回归源码；未运行，不得视为端到端验收通过。
- 第三类第 1–5 项已有源码与任务记录；相关回归/验证仍按各记录标记 NOT RUN。第六项推进不改变其验证状态。
- PoC-3 尚未获批准的 nested AJAX/WebView/相关 host 能力继续 fail-closed；单例化宿主不构成门禁批准。

## Validation boundary

- 本轮未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源。
- 未启动或取消 CI，未修改 workflow，未构建 APK，未访问服务器。
- 原始 APK 与原始本地数据保持只读。
- 第一层验证仍须取得本次明确授权；第二层八大类完整验收不得提前启动。
