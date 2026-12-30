# 第三类专属编号 511｜第六项：隔离 CookieStore 测试持久数据与会话缓存

- 日期：2026-12-26；基线 main：`901386106cf8eec387330d4be1273429ee3412bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 510。
- 根因：Cookie jar instrumentation 虽已恢复进程级 CookieStore backend，但部分测试仍用 target application context 直接操作生产偏好文件 `legado_cookie_store`，并使用 `example.com` 等通用注册域名。尤其 clearPersistent 测试先对共享偏好执行 `clear()`，可能删除目标应用原有 Cookie；session 测试若断言中途失败，也可能遗留 CacheManager 的全局 session key。
- 修复：临时 jar 测试改用 instrumentation APK context，使持久 Cookie 偏好写入测试包独立空间；唯一保留 targetContext 的测试只检查真实应用级 owner singleton。将共享/通用 host 改为测试专属 `.invalid` 域名；session-cache 与 clearPersistent 测试均在 finally 删除其精确 session key。CookieManager/Backstage 测试的 jar 也改用 instrumentation context，避免清理测试域名时触碰应用持久 Cookie 桶。
- 实际调用链：Android instrumentation test context → `SharedPreferencesSourceCookieJar(context)` → test-package preferences；CookieStore facade 仍由 Task510 rule 在 finally 恢复应用 owner；CacheManager session key 使用唯一测试域名并在 finally 清理。
- 固定上游：不改 pinned CookieStore 的 registrable-domain sharing、`clear()` 仅清持久 Cookie、session memory 或 WebView cookie 语义；只隔离测试数据命名空间和清理范围。
- 验证：静态检查三个 instrumentation 类的 Context、测试域名、session key cleanup 与 Task510 rule；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：512。

# 第三类专属编号 510｜第六项：隔离所有临时 CookieStore instrumentation backend

- 日期：2026-12-26；基线 main：`58223ae5ca08f4faa75c3f03b48d699407be6468`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 509。
- 根因：除宿主重绑测试外，三个 Android instrumentation 类也直接构造 `SharedPreferencesSourceCookieJar`。构造函数会在 init 中调用 `CookieStore.install(this)`，但这些测试只清理 cookie 数据/WebView cookie，没有恢复之前的进程级 backend；因此单个测试结束后，CookieStore 可能仍指向临时 jar，覆盖应用 Bootstrap 的唯一 owner，后续测试或后台任务会受执行顺序影响。
- 修复：新增共享 `CookieStoreBackendIsolationRule`，在每个测试前先 await `BadcatRuntimeBootstrap.ensure(context)`，确认真实应用 owner 已安装并快照非空 backend；测试结束无论成功或失败均在 finally 恢复该 backend。将规则接入 `SharedPreferencesSourceCookieJarAndroidTest`、`CookieManagerFacadeAndroidTest`、`BackstageWebViewCookieSyncAndroidTest`，覆盖所有 Android instrumentation 中直接构造临时 jar 的类。
- 实际调用链：`Application.onCreate → BadcatRuntimeBootstrap.ensure → owner.get → CookieStore.install`（建立基线）→ instrumentation 临时 jar 构造/安装 → test body → rule finally 恢复原 app-owned backend。
- 全量调用点复查：当前 Android instrumentation tree 中所有直接构造 `SharedPreferencesSourceCookieJar` 的文件均已纳入该规则；`BadcatRuntimeHostAndroidTest` 自身已有显式 previous-backend snapshot/finally 恢复，不重复套规则；生产代码无直接第二 jar 构造调用点。
- 固定上游：pinned `CookieStore` 是进程级 facade；本修复只隔离测试控制面，不更改 Cookie domain bucket、persistent/session merge、WebView CookieManager 或生产 owner 生命周期。
- 验证：完成所有直接构造点检索与测试生命周期静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：511。

# 第三类专属编号 509｜第六项：等待应用宿主初始化后再隔离 CookieStore facade

- 日期：2026-12-26；基线 main：`41f4dd0c9b9989f2230ab6d8ddf8f4c99d17c5f8`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 508。
- 根因：`BadcatApplication.onCreate()` 在 `startupScope.launch(Dispatchers.IO)` 中异步执行 `BadcatRuntimeBootstrap.ensure()`。Task508 的 instrumentation 在测试开始时立即快照 `CookieStore.currentBackend()`；若快照时启动协程尚未完成，值可能为 null。测试随后调用 `factory()` 初始化宿主，finally 却恢复 null，从而把真实应用启动协程刚安装的进程级 CookieStore backend 清空。该测试虽恢复了“测试方法开始瞬间”的值，却可能破坏测试进程的应用宿主状态。
- 修复：将回归改为 `runBlocking`，先调用真实 `BadcatRuntimeBootstrap.ensure(context)` 等待应用宿主完成初始化，再快照非空 CookieStore backend；随后通过缓存 `factory()` 路径执行 facade reset/rebind，并断言重绑对象就是测试前的应用 owner。finally 恢复已初始化的 owner，不再可能把启动中的 null 快照写回全局 facade。
- 实际调用链：`BadcatApplication.onCreate → startupScope.launch → BadcatRuntimeBootstrap.ensure → factory/create → SharedPreferencesSourceCookieJarOwner.get → CookieStore.install`；测试等待同一 `ensure` 完成后再验证 `factory → create → owner.get → install` 的缓存恢复路径。
- 固定上游：pinned `CookieStore` 为进程级 facade；本地适配层以 `CookieStore.install` 绑定唯一 app-owned backend。本修复只校正 Android instrumentation 与异步应用启动的先后关系，不改变 Cookie 域名共享、持久/会话 Cookie 或 WebView 语义。
- 回归边界：复用现有 `cachedApplicationFactoryRebindsTheSameCookieStoreBackend`，不新建空壳测试；明确要求初始化后的 previous backend 非空，且测试中的 expected backend 与其为同一对象。保留 finally 与 finally 后状态断言。
- 验证：已完成生产/测试调用链静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：510。

# 第三类专属编号 508｜缓存 Bootstrap CookieStore 回归的全局状态隔离

- 日期：2026-12-25；基线 main：1e738903c89f302da8131f589374128eb6b4a2ce；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接第三类 507/506/505/504。
- 分类与范围：第三类第六项，宿主全局 owner 生命周期测试隔离；不属于第二类阅读器，不改变第三类前五项，也不改变 PoC-3/nested AJAX 门禁。
- 根因：Task507 的 Android instrumentation 在测试开始时先调用 BadcatRuntimeBootstrap.factory().create()，然后才捕获 CookieStore.currentBackend()；finally 恢复的是刚由本测试取得的 owner，而不是测试前进程级 facade 状态。如果此前 facade 为 null 或由另一个合法测试宿主 backend 占用，测试会泄漏/覆盖该状态，导致同进程后续测试受执行顺序影响。
- 修复：在任何 factory/bootstrap 获取动作之前快照 previousBackend；所有 factory 获取、engine 创建、facade reset/reacquire 断言均放入 try；finally 恢复真正的前置 backend（包括 null），并在 finally 后显式断言状态完全恢复。验证目标仍是 reset 后缓存 Bootstrap 能重绑同一个 owner、保持 factory/engine/registry identity。
- 实际调用链：BadcatRuntimeBootstrap.factory() → cached BadcatReadingEngineFactory.create() → SharedPreferencesSourceCookieJarOwner.get() → pinned CookieStore.install()；仅修正测试生命周期，不改生产 CookieStore backend 或数据语义。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9/app/src/main/java/io/legado/app/help/http/CookieStore.kt 的 CookieStore 是进程级 object facade；本地 adapter 对 facade 的 install/reset 属于测试控制面，必须恢复测试前状态。未改上游。
- 验证边界：只静态审查测试源码与调用顺序；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 [skip ci]，未改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第三类专属编号 509。

# 第三类专属编号 507｜第六项：动态验证缓存 Bootstrap 重绑 CookieStore owner

- 日期：2026-12-24；基线 main：`96c8e686a2af177e59ec0a9e54792198332785be`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与边界：按 `AGENTS.md`、五大类权威边界、第三类六项顺序、quick-start、第三类索引、Task506/505/504，以及 pinned `CookieStore.kt` 检查。此任务归第三类第六项宿主全局 owner 生命周期，不涉及第二类阅读器，也不改变 nested AJAX/PoC-3 门禁。
- 根因/前序缺口：Task504 修复 owner singleton 在 facade 被清空后可重新安装；Task505 确保缓存 Engine 的 factory.create() 在 early-return 前重新获取 owner；Task506 确保 Bootstrap.factory() 两条缓存 Factory 路径也会调用 create()。但 Task506 只有静态源码顺序契约，尚缺真实 Android 宿主路径的动态回归，无法直接证明调用者只取 factory-owned services 时，已缓存 Bootstrap 会恢复同一个 facade backend。
- 修复/接线：扩展 `BadcatRuntimeHostAndroidTest`，先从真实 `BadcatRuntimeBootstrap.factory(context)` 取得唯一 factory/engine/backend，再将 pinned CookieStore facade 暂时置空，重新通过缓存 Bootstrap.factory() 取 factory；断言 factory、engine、CookieStore backend 均为原对象，且 global engine registry 未被替换。finally 恢复原 backend，避免测试进程留下失效 facade。
- 上游契约：固定上游 `CookieStore.kt` 是进程级 object facade；本地 adapter 的 `CookieStore.install(null)` 仅用于模拟 facade 丢失，实际重新安装仍由应用 singleton owner 完成。没有创建第二个 CookieStore/jar，也没有改变持久/会话 Cookie 或域名共享语义。
- 实际闭环：覆盖 `BadcatRuntimeBootstrap.factory → cached BadcatReadingEngineFactory.create → SharedPreferencesSourceCookieJarOwner.get → CookieStore.install`，并同时锁定 ReadingEngine/registry identity；不是仅断言源码包含某段调用。
- 验证：新增 Android instrumentation 回归源码；仅完成静态检查。Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第三类专属编号 508。

### 第三类专属编号 506｜第六项：Bootstrap 复用 Factory 时重新执行宿主 owner 绑定

- 修复：BadcatRuntimeBootstrap.factory() 在已安装 Factory 的快速路径与锁内缓存命中路径都调用幂等 factory.create()，确保登录 UI、SourceHelp/SourceConfig 等直接使用 factory 服务的入口也触发 505 的 CookieStore owner 重绑定。
- 回归：扩展 factory/bootstrap 静态契约，断言两条缓存返回路径先调用 create()。
- 状态：源码与回归已补，静态复核；Gradle/JUnit/CI NOT RUN。因 app/src/test 同时命中两个工作流，本次使用 [skip ci]；第二层八大类验收未启动。

### 第三类专属编号 505｜第六项：缓存 Engine 复用时重新绑定 CookieStore facade

- 修复：将 BadcatReadingEngineFactory.sourceCookieJar 从 lazy 缓存属性改为每次访问都调用 SharedPreferencesSourceCookieJarOwner.get()；create() 在 cached Engine early return 前重新获取，确保进程级 CookieStore facade 被恢复。
- 回归：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定非 lazy owner getter 与 create() 重新获取先于缓存 Engine 返回；继承 504 的 facade reset → owner reacquire 回归。
- 状态：源码与回归已补，静态复核；Gradle/JUnit/CI NOT RUN。因 app/src/test 同时命中第一层和第二类 reader workflow 的 push path，本次使用 [skip ci]；第二层八大类验收未启动。

### 第三类专属编号 504｜第六项：恢复进程级 CookieStore owner 的 facade 绑定

- 修复：SharedPreferencesSourceCookieJarOwner.get() 在复用既有 singleton 时重新将其安装到 pinned CookieStore facade，避免全局 facade 被隔离测试/宿主生命周期清空后，owner 仍返回 jar 却不恢复实际 JS/HTTP CookieStore。
- 回归：新增 Robolectric 回归，先取得 owner jar、清空 facade，再通过同一 owner 获取并断言对象身份与 facade backend 同时恢复；Android 宿主 Search → Detail → TOC → WebBook E2E 测试现在快照并恢复前置 CookieStore backend，避免跨测试污染。
- 分类：第三类第六项宿主全局依赖生命周期；不改变 Cookie 持久化格式、域名共享语义或固定上游，不改变 nested AJAX 门禁。
- 状态：源码与回归已补，尚未运行 Gradle/JUnit/Android instrumentation/CI。第二层八大类验收未启动。

### 第三类专属编号 503｜第六项：真实 Android 宿主端到端验收测试接线

- 日期：2026-12-23；审查基线 main：`d85956850391e2b67014520dd3e95689a95b1de9`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 承接记录 499/502：生产宿主已有 `BadcatReadingEngineFactory → SourceReadingEngine → Search/Detail/TOC/SourceChapterContentService → LegadoBookContentProcessor → WebBook.getContentAwait(needSave=true) → BookHelp` 接线；旧 `BadcatRuntimeHostAndroidTest` 只断言 factory/engine/registry 对象身份，没有执行真实数据流。
- 新增 Android instrumentation 回归：`BadcatRuntimeHostAndroidTest.androidHostRunsSearchDetailTocAndNativeContentThroughBookHelpPersistence`。通过真实 `BadcatReadingEngineFactory`、内存 BookSourceCatalog fixture 和受控 `SourceRequestClient`，依次执行搜索、详情、目录、正文；将详情 Book 和 TOC BookChapter 按真实宿主持久化边界写入目标应用 Room，再调用生产 chapterContent/native WebBook 路径，断言正文返回、BookHelp 缓存存在且可读，并确认四阶段请求均到达受控 transport。
- 隔离/清理：每次使用唯一书籍 URL、书名、作者和章节 URL；测试只写入 instrumentation 目标应用自己的 Room，不替换进程级 `appDb`，不触碰原始 APK/原始用户数据。finally 先清理该书 BookHelp 缓存，再删除该唯一 Book（Room cascade 删除章节）；同时恢复测试前的 `AnalyzeUrlHttpRuntime` client/limiter 与 `BadcatReadingEngineRegistry` engine/task-runtime 引用，避免污染同进程其他测试。
- 生产变更边界：仅增加 Registry 的内部测试后恢复入口；不改变默认 Factory/Room/BookHelp 生产行为，不启用 nested AJAX、URL-option JS/bodyJs 或 WebView。
- 静态审查：核对 Factory 的 catalog/request-client 注入 seam、SourceReadingEngine 的 detail-to-TOC 入口、native loader 对 Room Book/BookChapter/source identity 的校验、pinned WebBook 的保存入口及 BookHelp cache/token owner。测试响应全部由本地 fixture 映射，未知 URL fail closed。
- 验证状态：测试源码已添加并完成静态结构审查；**NOT RUN**。未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。该回归属于第二层 Android instrumentation 证据，不能把源码存在写成 E2E 已通过；第二层八大类仍未启动。

## 2026-12-23 — PoC-3 六项确定性门禁第一层执行证据（Run #585）

- 精确 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event `push`，Run ID `51226671160`，run #585。全部 job/step success。Integration contract 1,252/1,252；App JVM 1,313/1,313；failures/errors/skipped 均为 0。报告 artifact：`17616694774`。
- 按 §21.6.1 的真实测试映射核对 XML：
  1. Gate 1：`RhinoNestedEvaluationContextTest` 7/7，及 `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex`，均通过。
  2. Gate 2：`LegadoJavaAjaxRequestAdapterTest` 31/31、`AnalyzeUrlSharedTransportTest` 11/11；同一 runtime suite 中 URL-js/transport/bodyJs 顺序、当前 scope 与失败请求数回归均执行通过。
  3. Gate 3：`RhinoSourceScriptRuntimeTest` 中 typed host failure、parent cancellation/active transport cancellation 回归，以及 `RhinoSyncHttpBridgeTest` 2/2，均通过。
  4. Gate 4：`SourceRequestPolicyCompositionParityTest` 1/1 与新增 `BadcatFactoryCompositionRequestParityTest` 1/1；后者从两个实际 factory 根经 Rhino `java.ajax` 到 recording transport，比较实际收到的请求策略，均通过。
  5. Gate 5：`LegadoJavaHelperAbiInventoryTest` 1/1，通过。
  6. Gate 6：`RhinoSourceScriptRuntimeTest` 中 `nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout`、`nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`、`parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain` 均通过。
- 证据边界：上述六项确定性测试映射已在同一精确 SHA 的第一层 App JVM 套件中执行通过。它们证明当前门禁回归，不等同于生产 nested AJAX 已启用，也不自动批准 PoC-3。§16 服务契约审计的剩余审查项仍需逐项确认；生产 composition roots 的 `sourceAjaxHostCall` 继续 unset，nested AJAX URL-option JS/bodyJs/WebView 保持 fail-closed，直至明确完成 PoC-3 审批。
- 第二层八大类及 Android instrumentation 的真实 Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 未启动；未构建 APK、未访问服务器、未修改原始 APK/数据。

## 2026-12-23 当前闭环状态 — 第三类 501 / 第一层 Run #585（PASSED）

- 精确提交 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event=`push`，Run ID `51226671160`，run #585。
- 所有 job/step 均 success；integration-contract：1,252 tests，failures/errors/skipped 均 0；App JVM：1,313 tests，failures/errors/skipped 均 0。固定 Rhino artifact 与扩展源码恢复/校验、完整 App JVM 测试、报告上传均成功。
- 报告 artifact：`17616694774`（`badcat-legado-stage1-test-evidence`）。XML 已逐项核验 `BadcatFactoryCompositionRequestParityTest`：1/1 通过、0 failures、0 errors、0 skipped；测试方法 `bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports` 确实执行，耗时约 6.47 秒。该测试从两个生产 factory 根经真实 Rhino `java.ajax` 到 recording transport 比较请求策略。
- 结论：第三类 501 的 Gate 4 双组合根 transport-dispatch parity 证据通过；不代表 PoC-3 其余门禁通过，也不批准 PoC-3。生产 nested AJAX / URL-option JS / bodyJs / WebView 继续 fail-closed。
- 第一层通过不替代第二层八大类验收。真实 Android instrumentation Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 仍未执行；第二层未启动，未构建 APK。
- 本轮没有取消或重复触发 CI，没有修改 workflow、固定上游、原始 APK/数据，也没有访问服务器。

### 第三类专属编号 501｜PoC-3 Gate 4：从两个完整生产组合根验证实际 transport dispatch

- 日期：2026-12-23；承接记录 500；基线 main：a1e9cb9e16246941ea64bda79c2af353127275fa；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 追查 500 的剩余证据缺口：adapter 层测试仍无法证明 BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 各自创建的 Rhino runtime/adapter 真正接到 transport。
- 修正：给 BadcatReadingEngineFactory 增加可选 BookSourceCatalog 注入点；生产默认仍使用 Room-backed FileBookSourceCatalog。新增 Robolectric BadcatFactoryCompositionRequestParityTest：一个路径实例化 BadcatSourceHttpGatewayFactory.create()，另一路径实例化完整 BadcatReadingEngineFactory.create()，通过各自真实 Rhino @js:java.ajax(...) 调用执行带 POST/body/header/read-timeout/retry/followRedirects 的请求，并捕获 transport 实际接收的请求；第二条路径仅将持久化 catalog 替换为内存 fixture，真实 runtime、gateway、adapter 和 login-session wrapper 均保持生产接线。
- 固定上游契约：Legado 330e606c 的 JsExtensions.ajax(url, callTimeout) 构造 AnalyzeUrl 并调用 getStrResponse()；本回归从源规则 JS 进入该调用路径，不直接 new adapter 或仅比较 prepare 结果。
- 状态边界：源码/测试已添加，待第一层精确 SHA 验证；即使通过，也只关闭 Gate 4 的双组合根请求 parity 证据，不代表 Gate 1–3/5–6 通过，不开放生产 nested AJAX URL-option js/bodyJs/WebView，不批准 PoC-3。第二层 Room/WebBook 正文持久化 E2E 仍未执行。
### 第三类专属编号 500｜PoC-3 Gate 4 从请求准备 parity 补到实际 transport dispatch

- 日期：2026-12-23；承接记录 499；审查基线 main：`d3b09b14303affe4a97434c90d714d215d0ffcf9`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 §21.6 Gate 4 发现：原 `SourceRequestPolicyCompositionParityTest` 只比较 `prepare()` 生成的请求对象，两个 fake client 的 `execute()` 都故意抛错；因此不能证明请求真的从 adapter dispatch 到 transport。
- 修正：将 fake client 改为 recording transport；在相同源/URL options 下，分别通过 raw gateway client 与 login-session-wrapped app client 执行 `executeTransport()`，捕获 transport 实际收到的 `SourceHttpRequest`，并比较请求、响应及显式 callTimeout、read timeout、method/body/header/retry/followRedirects。
- 生产边界：没有改生产请求逻辑；两生产组合根仍由现有静态接线契约证明使用同一 adapter，nested `sourceAjaxHostCall` 仍未接线，生产 nested AJAX/URL-option JS/bodyJs/WebView 继续 fail-closed。
- 证据边界：这补上 adapter 到 recording transport 的真实执行回归，但仍未实例化两个 Android factory 并从完整组合根观察 live request；Gate 4 仍 NOT VERIFIED，PoC-3 仍 NOT APPROVED，不能把本次测试源修改算作门禁通过。
- 验证：新增/修改的 App JVM 回归命中第一层 `app/src/test/**`；按既有第一层授权随本次真实测试改动一次性推送后，必须只跟踪该精确 SHA 的 workflow 448736911。不得手动重复 dispatch、取消 CI、启动第二层、修改 workflow、访问服务器或构建 APK。
- 第一层结果：Run 51224635954（workflow 448736911，event=push，精确 SHA `5bf0acb98179833ab09ccc7088b15aec147aee2d`）全部成功。Integration contract 1,252/1,252、App JVM 1,312/1,312，failures/errors/skipped 均为 0；固定 Rhino artifact 与扩展源码恢复/校验成功。
- 报告证据：artifact `17616973299`（`badcat-legado-stage1-test-evidence`）；XML 中 `SourceRequestPolicyCompositionParityTest` 为 1/1、零失败/错误/跳过。
- 状态：TRANSPORT-DISPATCH REGRESSION FIRST-LAYER VERIFIED; GATE 4 NOT VERIFIED; PoC-3 NOT APPROVED.

### 第三类专属编号 499｜第六项 — 复核 Android 宿主到 pinned WebBook 的真实正文调用链

- 日期：2026-12-23；审查基线 main：`8587ef869a6eea5ad0e68ce96f846cdc6e663c9e`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 实际调用链复核：`BadcatRuntimeBootstrap.factory()` 持有进程级唯一 factory；`BadcatReadingEngineFactory.create()` 幂等返回同一 engine。阅读器 Activity 从该 bootstrap 取 engine；`SourceChapterActivity.loadInitial()/loadChapterAt()` 将持久化章节身份传入 `ReadingEngine.chapterContent()`，再经 `SourceReadingEngine → SourceChapterContentService.load()` 到生产 `LegadoBookContentProcessor.loadNativeSingleChapter()`。
- 单章宿主边界：生产 loader 从 Room 读取真实 Book、从完整 rawJson 还原 pinned BookSource，并核对 source identity；按 chapter index + URL 唯一解析 Room BookChapter，拒绝外书/卷章节，再调用 `WebBook.getContentAwait(..., needSave = true)`。固定上游 `330e606c` 确认该入口先取得 BookHelp save token、读缓存，再分派普通源 AnalyzeUrl/登录检查/BookContent 或 JS 源 JsSourceBook，最终仍由 BookHelp 保存；没有第二套请求或缓存 owner。
- 返回链复核：WebBook 返回已格式化正文后，SourceChapterContentService 通过共享 rendered-content parser 提取正文与 UTF-16 图片锚点，再由 pinned ContentProcessor 应用书籍替换/标题规则；native 单章路径不读写辅助 ChapterContentCache。生产异常映射保留 Rhino、网络、超时、空正文和不支持规则等错误类别。
- 批量/回退复核：Activity 通过同一 engine 调用 batchChapterContent；成功返回的未保存章节按 index + URL 校验后回退单章，瞬时失败释放预取预约；全量未保存时不伪造批量成功，保留前台单章加载。
- 结论：当前 main 已具备单章/批量的生产宿主接线；本次静态复核未发现新的生产代码缺陷，因此没有为制造改动而修改生产代码。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/URL-option JS/bodyJs/WebView 保持 fail-closed。
- 未闭合验收：现有 `BadcatRuntimeHostAndroidTest` 只验证 factory/engine/registry 对象身份，尚未用隔离 Room 数据和受控 transport 在 Android instrumentation 中跑通真实 Search → Detail → TOC → WebBook Content → BookHelp persistence 全链。该端到端验收仍未执行；本记录不把静态源码接线等同于验收通过。
- 本轮边界：仅静态读取当前 main 与固定上游源码；未运行 Gradle/JUnit/instrumentation、未启动 CI、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。第一层既有通过证据仍以精确 SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b` 为准；当前 HEAD `8587ef869a6eea5ad0e68ce96f846cdc6e663c9e` 是其仅含文档变更的后续提交。
- 状态：PRODUCTION HOST CALL CHAIN SOURCE-REVIEWED; NO NEW PRODUCTION PATCH REQUIRED; TRUE ANDROID END-TO-END ACCEPTANCE NOT RUN.

### 第三类专属编号 498｜Run 512184 两项测试失败调用路径校正
- Run 51218452660（workflow 448736911，push SHA `e04c0d4a90872b724e2069cabab03a84b3cc211c`）：integration-contract、固定 Rhino artifact 与扩展源码恢复通过；App JVM 1,312 项中 2 项失败。
- 根因：BaseSource property fixture 缺少 rawJson，导致 pinned source 按设计为 null；AnalyzeUrl 测试在 pinned BaseSource 路径中错误期待 fallback-only callback 执行。
- 修正：补齐 sourceId 一致的 rawJson；另一测试明确走无 rawJson 的 fallback Java bridge，保留真实 active Rhino Context/thread 与完整 URL-option/bodyJs 断言。未改生产行为。
- Run 51220326325（workflow 448736911，event=push，SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b`）已通过：integration-contract 1,252/1,252、App JVM 1,312/1,312，失败/错误/跳过均为 0。详见 `docs/task-registers/03-LEGADO-RUNTIME-498.md`。第二类 reader 1908 未受影响。

### 第三类专属编号 497｜Run 512169 的三项剩余失败归因
- Run 51216991290：1,312 项 App JVM 测试仅 3 项失败；clearSourceState/nested AJAX 回归通过，第二类 reader 1908 通过。
- 三项均为错误测试契约：BaseSource wrapper 测试误用 helper facade；Jsoup GET 漏断言默认 UA/gzip 头；AnalyzeUrl 的 java=this 不等于 source。
- 详见 `docs/task-registers/03-LEGADO-RUNTIME-497.md`；修正后待精确 SHA 第一层复验。

### 第三类专属编号 496｜Run 512132 后的 Rhino helper 包装与上游契约回归
- 第一层 Run 51213260502：13 项失败中 12 项归第三类；真实生产缺口为 RhinoSafeSourceJavaExtensions 被错误注册为 NativeBaseSource wrapper，导致 setRedirectUrl 不可见。
- 其余失败按 pinned BaseSource/CacheManager/JsExtensions/AnalyzeUrl 语义校准测试夹具；clearSourceState/source-global 与 nested AJAX 回归已在 Run 51216991290 通过。PoC-3 仍 NOT APPROVED。
- 详见 `docs/task-registers/03-LEGADO-RUNTIME-496.md`；第一层自动复验待当前 SHA。

## 2026-12-23 follow-up — Run 51211850389 test-source visibility repair

- Exact-SHA first-layer Run 51211850389 (workflow 448736911, push SHA `bf23826a69df5b57645b8618652c3a8d2c0de98b`) passed integration contracts, pinned Rhino artifact verification and extension-source restoration, then failed before JUnit execution at `:app:compileDebugUnitTestKotlin`.
- Compiler reported four inaccessible calls in `RhinoEmbeddedUrlScriptEvaluatorTest.kt`: the shared `BookSource.withPinnedRawJson()` top-level fixture helper was declared `private` in `RhinoSourceScriptRuntimeTest.kt`. Kotlin file-private visibility prevents reuse from another test file; this was a test-source visibility defect, not a production runtime failure.
- Minimal correction: change only that helper's visibility from `private` to `internal`, preserving its implementation and all four fixture assertions. No production source, pinned upstream, reader implementation, workflow, timeout, or second-layer scope changed.
- Classification: third-category Rhino test fixture. The separate second-category reader contract tests compiled as far as this compiler stage; no reader issue is reclassified into this record.
- Status: TEST-SOURCE VISIBILITY FIX APPLIED; exact-SHA first-layer revalidation pending. Do not manually dispatch, cancel runs, edit workflow, or start second-layer eight-category acceptance.

### 第三类专属编号 494｜Rhino 运行时跨调用生命周期与固定上游契约闭环

- 日期：2026-12-23；基线 main：`fe474bf517096c377d2c937b3a8e45e9ddf7abbb`；固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第一层证据：Run 51153556097（workflow 448736911，SHA `fe474bf517096c377d2c937b3a8e45e9ddf7abbb`）完成 App JVM suite 后失败。第二类 reader 静态契约失败单独登记在第二类 1906；本记录只收第三类 Rhino/JS host、AnalyzeUrl、cookie、媒体和 RSS runtime。
- 根因与修复：
  1. 多个 `RhinoSourceScriptRuntime` 实例各自持有 lazy `RhinoSharedJsScopeManager`，但 pinned Rhino registry 是进程级单例；第二个 runtime 清理或安装 manager 后，第一个 runtime 再评估会出现 “SharedJsScope runtime not installed by active source runtime”。改为进程共享 manager，并在每次访问时重新安装到 pinned registry；测试重置时同时重置共享 manager。
  2. `AnalyzeUrlHttpRuntime` 是进程级 transport/limiter registry，测试未隔离时会留下全局状态；增加 internal test reset，并在相关 Robolectric 测试前后清理。需要完整 gateway 的测试显式安装同一个 request client 与 limiter。
  3. 缓存、批量请求与 header override 测试按目标分别使用普通 source 注入 transport callback；完整 AnalyzeUrl/body-JS 测试显式安装共享 gateway，避免把未安装的全局 limiter 误判为功能缺陷。
  4. Rhino 对 JavaBean getter 的 JS 暴露按属性访问；动态 header 回归改用 `source.key` / `sourceApi.key`，纯 JS shared-jsLib 隔离用 BookSource 的 `source.id`，不再把 Java/Kotlin getter 误当成普通 JS Function。
  5. 适配器跨站测试此前把两个 `example.com` 子域误标为跨站；改用不同可注册域。SourceContext 测试按 BaseSource key（BookSource.id）校验，而非 request baseUrl。
  6. 登录信息加密测试显式设置 16 字节 Robolectric Android ID；cookie 子域测试以 pinned NetworkUtils 结果为准；Coroutine 失败回调只保证异常类型与消息，不要求跨 dispatcher 的 Throwable 对象身份。
  7. 修正固定上游序列化/ABI 测试：GSON body/header JSON 按语义或当前 GSON 输出校验；移除不存在的单参数 Jsoup GET ABI；POST fake response 构造保留 request body；Glide manga option 缺省为 null，使 Data URL loader 只在显式 false 时拒绝。
  8. SourceVariable 按 pinned BaseSource 的 `sourceVariable_<key>` 缓存路径增加 16 KiB 上限，避免单个脚本变量无界占用持久缓存；RSS contract 测试同步当前 readerContextProvider 与 SourceHelp 调用；HostCapabilities 测试把批量请求断言放在实际 transport callbacks。
- 分类：第三类 runtime/host；不含第二类阅读器问题。没有更改 CI workflow、没有访问服务器、没有启动第二层八大类验收。
- 状态：Run 51161023192 已通过生产 Kotlin 编译、集成契约与 pinned Rhino 检查，但 App JVM 测试编译发现纯 JS fixture 将 upstream BookSource 传入 app engine runtime。已改为通过 clearSourceState(sourceId) 安装共享 manager 后再运行 pinned JsSourceEngine；等待新 SHA 第一层重验。

### 第三类专属编号 493｜修复 BaseSource ABI 清理后暴露的 App JVM 测试源码缺口

- 日期：2026-12-23；承接记录 492；审查基线 main：`839823247a793845800067861ded7635f84a365b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51149272187（workflow 448736911，event=push，SHA `839823247a793845800067861ded7635f84a365b`）中 `:app:compileDebugKotlin` 已通过，说明记录 492 清除了第二处 BaseSource.get(String) 生产编译冲突；但 `:app:compileDebugUnitTestKotlin` 随后失败，JUnit 尚未执行。
- 编译器确认的测试源码问题均属第三类 runtime/host：
  1. `RhinoSafeSourceJavaExtensionsContentTest` 仍把一参数 `get(url)` 当作 Jsoup Response 使用；按 pinned API，网络 GET 必须传 headers，因此改为 `get(url, emptyMap())`，继续验证共享 Jsoup 请求路径与响应。
  2. `RhinoSourceScriptRuntimeTest.pureJsEngineBindsBookSourceToRootAndKeepsNavigationBaseSourceOnJava` 调用 suspend 的 `clearSourceState`，但测试函数不是 coroutine；改用现有 `runBlocking` 测试模式。
  3. 同文件的 BatchContentContext fixture 把 upstream `io.legado.app.data.entities.BookSource` 错误转换成 app engine `BookSource`；移除不适用的 `withPinnedRawJson()`，保持构造参数与 pinned 上游类型一致。
  4. `SourceScriptLocalFileStoreTest` 文件末尾存在孤立的 `.toByteArray()`，造成 Kotlin 语法错误；删除无归属表达式。
- 本次只修正上述三份第三类 App JVM 测试源码，不改变生产行为、上游 API、第二类阅读器代码、CI workflow、超时配置或第二层验收范围。
- 状态：PRODUCTION KOTLIN COMPILE PASSED IN RUN 51149272187; FOUR TEST-SOURCE COMPILE DEFECTS ROOT-CAUSED AND CORRECTED; NEXT EXACT-SHA FIRST-LAYER RUN PENDING。

### 第三类专属编号 492｜清除 Rhino Java 扩展中的第二处 BaseSource.get(String) ABI 冲突

- 日期：2026-12-23；承接记录 491；审查基线 main：`5e883db45a77578714354bb541ba3cf497647e52`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51139072224（workflow 448736911，event=push，SHA `5e883db45a77578714354bb541ba3cf497647e52`）已完成，结论 failure。integration-contract、固定 Rhino artifact 和扩展源码完整性检查均通过；App JVM 在 `:app:compileDebugKotlin` 失败，尚未进入 JUnit。
- 编译器精确报告：`RhinoSafeSourceJavaExtensions.kt:917` 的 `get(url: String): Connection.Response` 与 `RhinoSafeSourceJavaExtensions.kt:949` 的 `get(key: String): String` 为 conflicting overloads。
- 上游契约复核：固定 `JsExtensions.kt` 仅有 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)` 两个网络 GET 入口；`BaseSource.get(key: String): String` 是单参数源作用域缓存 API。当前类同时实现两类 API，单参数网络 GET 是第二处非上游扩展。
- 修复：删除单参数网络 GET 便捷重载；保留 BaseSource 单参数缓存读取，以及 JsExtensions 双参数/三参数网络 GET。网络调用仍通过既有共享 source transport，不更改请求行为或超时策略。
- 回归：在 `RhinoBaseSourceGetCompatibilityTest` 增加反射 ABI 检查，锁定 `get(String)` 返回 String、`get(String, Any)` 返回 Jsoup `Connection.Response`；已有两参数 GET transport 测试继续覆盖真实网络 helper 路径。
- 分类：第三类第 3 项 Rhino 扩展 API / BaseSource ABI。与记录 491 是同一上游契约在两个不同本地宿主类中的重复偏差；不得将其误记为第二类阅读器问题。
- 状态：ROOT CAUSE CONFIRMED; SECOND CONFLICTING OVERLOAD REMOVED; REGRESSION ADDED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING。

### 第三类专属编号 491｜修复 BaseSource.get(String) 与非上游 Jsoup 单参重载冲突

- 日期：2026-12-23；承接记录 490；审查基线 main：`b2cfc66972d1cbdb636057f2a091028a3a02c71d`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51131986713（workflow 448736911，event=push，SHA `b2cfc66972d1cbdb636057f2a091028a3a02c71d`）的 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验全部通过；App JVM 阶段尚未运行测试，在 `:app:compileDebugKotlin` 失败。编译器精确指出 `SourceNavigationBridge.kt:410` 的 `get(key: String)` 隐藏 BaseSource 成员且缺少 override。
- 上游对照：固定 `BaseSource` 定义 `get(key: String): String`，用于源作用域缓存值；固定 `JsExtensions` 的网络 GET 只提供 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)`，不存在单参数网络 GET。
- 根因：`SourceNavigationBoundBaseSource` 通过接口委托承接 BaseSource 与 JsExtensions，却额外声明非上游 `get(urlStr: String): Connection.Response`。它与 BaseSource 的单 String 参数缓存 API 在 Kotlin/JVM 签名上冲突，且返回类型不同，不能通过简单增加 override 修复。
- 修复：删除非上游单参数 Jsoup GET 便捷重载；保留 pinned 的两参数/三参数网络 GET 与真实 BaseSource 单参数缓存 GET 委托，不改变 HTTP 请求路径。
- 回归：新增反射契约测试，断言单 String 参数 `get` 返回 String，而 `get(String, Any)` 返回 `Connection.Response`；现有真实 Jsoup 404 与 redirect 测试继续覆盖网络 GET。
- 边界：仅第三类 BaseSource/Jsoup helper ABI 与 App JVM 回归；不改变固定上游、请求语义、workflow、45 分钟限制或第二层范围。Run 511319 的失败是编译失败，不是单元测试失败；本次修复后需由唯一第一层工作流重新验证。
- 状态：ROOT CAUSE CONFIRMED; SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING.

### 第三类专属编号 490｜恢复验证 UI host 的前台 Activity 栈

- 日期：2026-12-23；承接记录 489；审查基线 main：`c5cd74530f231123e94b924ef88be6a9eec8c24e`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：`BadcatApplication.onCreate()` 注册 `SourceVerificationUiHostLifecycle`；非 BaseActivity 的 AppCompatActivity 在 `onActivityResumed` 安装 host，`onActivityPaused/onActivityDestroyed` 清理；BaseActivity 自身在 `onResume/onPause` 安装/清理 host。
- 确认缺口：注册表只保存单个 `current`。当 BaseActivity A 仍处于可见/恢复状态，非 BaseActivity B 覆盖 host 后暂停，`clear(B)` 会把 current 置空，未恢复 A 的 host；之后书源验证码/浏览器验证请求会错误报 “host is not installed”。
- 修复：注册表改为按最近恢复顺序维护 host 集合；重复 install 同一 host 会移至栈顶，clear 只移除对应 host，移除顶层后自动恢复最近仍注册的 host。所有读写在同一锁内完成。
- 回归：新增覆盖 overlay 暂停后恢复底层 host、重复恢复不产生重复栈项的 JVM 测试；保留非 owner 清理与 host 不存在断言。
- 边界：只修改第三类宿主注册表及对应 App JVM 回归；未改 Legado 固定上游、书源请求/规则语义、工作流、超时限制或第二层范围。源码静态复核完成，Gradle/JUnit 尚未执行；本轮既有第一层授权可通过该真实 App 源码/测试改动触发唯一第一层 workflow 448736911，随后按精确 SHA 跟踪。不得把当前旧 SHA 的历史运行当作验证。
- 状态：SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER VALIDATION PENDING.

### 第三类专属编号 489｜闭合第一层日志中的 SourceVerification / RSS JS 宿主契约夹具

- 日期：2026-12-23；承接记录 488；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：旧第一层 Run 51113476535（workflow 448736911，event=push，SHA e22fd19d7aae326b41acb23e18d0833d2f6fc760）App JVM 阶段失败；integration-contract、固定 Rhino artifact 和扩展源码校验通过。该 run 的日志实际报告 1,311 tests completed、154 failed；旧索引中“155 条”计数不准确。
- 本记录仅保留第三类职责：
  1. SourceVerification WebView URL 回传调用的源码契约检查按真实多行参数格式验证。
  2. RSS JS contract 测试类补齐闭合边界，避免测试源码本身无法编译。
- 原提交：`e5fce569`、`7c9a086d`、`7155f8b7`；其中混合提交的 reader/UI 内容已分别迁至第二类 1905 和第一类 1，不再计入第三类成果。
- 验证边界：这些修正仅经静态源码审查；旧 Run 511134 不是当前 main SHA 的验证。当前第一层仍 NOT VERIFIED。
- 状态：THIRD-CATEGORY SOURCE/HOST TEST FIXTURES SOURCE-REVIEWED; CURRENT-HEAD VALIDATION PENDING。

### 第三类专属编号 488｜修复第一层失败中确认的 BaseSource ABI 与 Raw AnalyzeUrl 测试宿主缺口

- 日期：2026-12-23；承接记录 487；审查基线 main：095e499aeeba62ba49544ad837a106224072bc7a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 Run 51089538998（workflow 448736911，event=push，SHA 095e499aeeba62ba49544ad837a106224072bc7a）的 integration-contract、固定 Rhino artifact 与 12 份扩展源码检查通过；`:app:testDebugUnitTest` 执行约 2 分 11 秒后失败，1,311 项中 157 项失败。它不是 45 分钟超时；失败分布跨 Rhino/宿主、Room/模型、阅读器、媒体及其他测试类别。
- 逐条日志确认本次闭合的三项第三类缺口：
  1. 固定 BaseSource 的 `evalJS(String, ScriptBindings.() -> Unit = {})` 仅有 Kotlin 默认参数，不会生成 Java/Rhino 可反射的一参数 JVM overload。导航 wrapper 只覆写双参数形式，书源脚本调用 `source.evalJS('...')` 报 `Can't find method ...evalJS(string)`。在 `SourceNavigationBoundBaseSource` 显式增加一参数 overload，并委托双参数导航上下文实现。
  2. `supportsSourceScopedLegadoTextDownloadReadAndDelete` 与 `downloadFileUsesSharedExternalCacheRelativeFileStore` 的 direct-runtime fixture 只注入文本 `sourceConnectRequest`。固定上游 `BaseSource.downloadFile` 使用 Raw AnalyzeUrl streaming host，因此实际落入 fail-closed 默认 callback。两项测试改为注入 `sourceConnectAnalyzeUrlBytesStream`，通过真实 InputStream 消费字节并返回无 body response snapshot；生产传输路径不变。
  3. 大字节数组回归直接读取 Rhino Java String 的 `.length`，实际得到反射方法对象而非 JS 字符数。显式 `String(...)` 转换后再读 `.length`，不添加非上游 helper ABI。
- 本次只修改导航 BaseSource wrapper 与三个对应测试点；未改 pinned 上游、生产 HTTP transport、规则语义、工作流、45 分钟限制、PoC-3 门禁或第二层范围。
- 其他失败未被错误归类为本次已修复：AppConfig 未初始化的 JVM fixture、其余 Rhino host/ABI 差异、静态源码测试路径、Room/模型测试、阅读器/媒体测试等仍须按唯一责任类别追踪。尤其不得把 157 项失败概括为一个超时问题。
- 执行边界：源码与回归已静态复核；本次未在本地运行 Gradle/JUnit。真实 app 源码/测试改动命中第一层 `app/src/main/**` 与 `app/src/test/**` push filter，按既有第一层授权通过一次原子 main 提交触发 workflow 448736911；只跟踪该精确 SHA，不启动第二层、不改 workflow、不构建 APK、不访问服务器、不触碰原始 APK/数据。验证状态仍以该 SHA 的 Actions 结果为准。
- 任务归属说明：用户最新活动仍是第三类第 6 项宿主接入；本记录是第一层失败证据揭示的第 3 项 BaseSource/JS ABI 跨项依赖修复，不改变六项顺序，也不宣称第 3 项整体完成。
- 状态：THREE CONFIRMED RHINO ABI/FIXTURE GAPS CORRECTED; SOURCE REVIEWED; FIRST-LAYER REVALIDATION TRIGGERED BY REAL CODE CHANGE; NOT VERIFIED UNTIL EXACT-SHA RUN COMPLETES.

### 第三类专属编号 487｜补齐真实 OkHttp readTimeout 与 callTimeout 的独立端到端验证

- 日期：2026-12-22；承接记录 486；基线 main：d3a627f131c913dfe010fab8c37d79d6a38c2df9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核第一层启动规则：当前 GitHub 工具连接未提供 workflow_dispatch 写操作；必读清单明确要求无 dispatch 时，只能由命中 push.paths 的真实且必要代码/测试改动触发，禁止空提交/无关改动/改 workflow。
- 记录 486 已覆盖显式 callTimeout 的全程请求截止。继续核对发现 transport 还需独立证明 `timeoutMillis` 对应的 readTimeout 先于更长的 whole-call timeout 生效；配置 getter 测试只证明 OkHttpClient 参数，不能证明网络读取实际被中断。
- 新增本地 ServerSocket 回归：服务端读完请求头后不响应；客户端设置 `timeoutMillis=200ms`、显式 `callTimeoutMillis=2000ms`。断言请求到达、失败类型为 NETWORK、cause chain 含 timeout InterruptedIOException，且耗时低于 1500ms。该测试与 486 的 200ms callTimeout / 10s readTimeout 形成互补，分别验证读取超时与整次调用超时。
- 只增加 integration-contract 真实 transport regression 与第三类记录/索引/CI 摘要；不改生产实现、默认超时、workflow、依赖或 45 分钟限制。经此必要测试改动命中第一层 workflow 的 `integration-contract/src/test/**` push filter；单次原子提交后按精确 SHA 检查只启动 workflow 448736911。若出现任何额外 workflow，立即记录并核对，不取消运行。
- 状态：READ-TIMEOUT AND WHOLE-CALL-TIMEOUT HAVE DISTINCT LOCAL END-TO-END REGRESSIONS; SOURCE REVIEWED; FIRST-LAYER RUN PENDING.

### 第三类专属编号 486｜增加真实 OkHttp callTimeout 端到端回归

- 日期：2026-12-22；承接记录 485；基线 main：294adeffe138cdab1d9ff5a8cbc46b7e86933d64；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 生产超时链路静态闭合：`java.ajax(url, callTimeout)` → `RhinoSafeSourceJavaExtensions.ajax(..., callTimeout)` → production `sourceAjaxWithTimeout` → `LegadoJavaAjaxRequestAdapter.prepare()` → `SourceRequestFactory.create(callTimeoutMillis)` → `SourceHttpRequest.callTimeoutMillis` → `OkHttpSourceRequestClient.clientFor().callTimeout(...)`。现有 adapter、gateway、OkHttpClient builder 测试分别锁定中间契约。
- 现有 runtime `RULE_TIMEOUT` 回归模拟的是协程级 host timeout；真实 OkHttp `callTimeout` 属 HTTP transport timeout，按当前 transport contract 返回 `EngineErrorCode.NETWORK` 并携带 `InterruptedIOException`，不能错误要求它映射成 JS 规则执行超时。
- 新增 integration-contract 本地 ServerSocket 回归：服务端接收请求后不响应，客户端设置 10s read timeout + 200ms explicit callTimeout；断言请求确实到达本地服务、最终返回 NETWORK、cause chain 含 timeout `InterruptedIOException`，且总耗时小于 2s。无外网依赖，不改生产代码或默认 60s 上限。
- 本次只新增确定性 transport regression 和第三类文档；未运行 Gradle/JUnit/CI。第一层仍 NOT VERIFIED；不访问服务器、不构建 APK、不触碰原始 APK/数据、不启动第二层。
- 状态：REAL OKHTTP CALL-TIMEOUT REGRESSION ADDED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 485｜让纯 JS 源刷新回归通过导航绑定 BaseSource

- 日期：2026-12-22；承接记录 484；基线 main：c96a7802e1aa2e0ad47e6cd7d8a1a2561b0fea83；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史 App JVM 日志中的 `refreshJSLibInvalidatesOnlyScriptScopesAndPreservesSourceData` 触发 Android `Looper.getMainLooper()` 未 mock 的 JVM 错误。追踪发现该 fixture 是纯 JS 源（有 mainJs）；按固定上游 `JsSourceEngine.buildScope`，`source/sourceApi` 绑定真实 BookSource，而导航绑定 BaseSource 位于 `java.getSource()`。直接 `source.refreshJSLib()` 调用了原始 BaseSource 的 Android CacheManager 路径，绕过了 runtime lifecycle callback。
- 修复：该生命周期回归通过 `java.getSource().refreshJSLib()` 调用本 runtime 注入的 `SourceNavigationBoundBaseSource`，由 `refreshJSLibAction` 失效当前源的 JS scopes，同时保留 source/sourceApi 对真实 BookSource 的绑定和源数据状态断言。没有修改上游 BookSource 身份或生产 CacheManager。
- 本次只修改测试调用路径和第三类任务记录/索引/CI 摘要；不改生产代码、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：PURE-JS REFRESH TEST USES THE RUNTIME NAVIGATION HOST; SOURCE REVIEWED; NOT EXECUTED.

### 第三类专属编号 484｜收紧大字节数组回归与原始书源快照

- 日期：2026-12-22；承接记录 483；基线 main：873ce839df9b438bcc98f8c5fb185a555d02d663；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 静态复核记录 483 的字节数组断言时发现 `RhinoSafeSourceJavaExtensions.base64Encode` 只有 String overload，不接受 ByteArray；不能把不存在的 overload 当作测试 API。改为对 AES 结果执行 `copyByteRange(0, 2_097_168)` 并确认 `copyByteRange(0, 2_097_169)` 必然失败，精确验证 AES/CBC/PKCS5 输出长度；原始和复制的 2MiB+1 UTF-8 数据仍以解码后字符数验证。
- 清理 header API rawJson fixture 中重复的 bookSourceUrl key，确保原始快照单义。
- 本次仅修正 App JVM 测试表达式/fixture；不添加 Java ABI、不修改生产实现或 workflow。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：BYTE ARRAY TEST USES ONLY EXISTING UPSTREAM-COMPATIBLE ABI; SOURCE REVIEWED; NOT EXECUTED.

### 第三类专属编号 483｜修正 App JVM 中暴露的 BaseSource/字节 ABI 测试夹具

- 日期：2026-12-22；承接记录 482；基线 main：6388819297f02bf68ddf2503486bba0857a95b85；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史 App JVM 失败清单中，三个 BaseSource 测试 fixture 未提供 `BookSource.rawJson`。当前 runtime 按设计从同一 sourceId 的原始 JSON materialize 固定上游 BookSource；rawJson 缺失时 `getPinnedBookSource()/getPinnedSource()` 为 null，不能用没有原始模型的测试对象假装生产 source。为 header、loginUi defaults、dynamic header fixtures 增加与 sourceId 一致的原始 JSON 快照。
- `toNumChapter` 的混合输入 `０三` 按 pinned `StringUtils.stringToInt` 先 full-to-half 后转整数/中文数；混合阿拉伯数字与中文数无法解析，正确结果是 -1。将测试输入改为纯全角数字 `０３`，仍验证 full-width normalization，而不是改变生产算法去迎合错误预期。
- Hutool `Sign.verify` 的上游方法签名接收 byte[] data 与 byte[] signature；测试传入 String 导致 Rhino 无匹配重载。改为 `java.utf8Encode(...)`，不增加非上游 overload。
- ByteArray 从 Java/Rhino 暴露的 `length` 是可调用方法而非测试中假设的 JS 数值属性。回归改用 `utf8Decode(...).length` 检查原始/复制数据长度，并用 Base64 字符串长度验证加密输出大小；copyByteRange 使用已知确切边界，仍验证大于 2MiB 输入不被裁切。
- 本次只修改 App JVM 测试 fixture/assertions 与第三类文档；不修改生产 ABI、上游行为、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：SOURCE FIXTURES ALIGNED WITH PINNED MODEL/ABI; TEST EXPECTATIONS ALIGNED WITH PINNED UPSTREAM; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 482｜补齐所有直接 Runtime 的 downloadFile streaming 测试宿主

- 日期：2026-12-22；承接记录 481；基线 main：be88f4d4e6ee58d83f9e42648a849ff553f5189e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 继续检查历史 App JVM 日志，发现同一缺失 seam 还影响 `downloadFileUsesUpstreamExtFallbackWhenUrlHasNoLegalSuffix`。它与 source-file/cache manager 测试一样直接 new `RhinoSourceScriptRuntime`，只注入了 text `sourceConnectRequest`，没有注入 raw streaming callback；Pinned `java.downloadFile` 明确走 `httpConnectBytesStreamRequest`，因此该测试也必然命中 fail-closed 默认 callback。
- 修复：为该测试注入 `sourceConnectAnalyzeUrlBytesStream`，通过 ByteArrayInputStream 将 payload 交给消费者，返回无 body snapshot。与记录 481 的 source-file/cache fixture 一致；生产 factory 的 streaming host 已在 `BadcatReadingEngineFactory` 和 `BadcatSourceHttpGatewayFactory` 中接通，不添加新生产路径。
- 本次只修改 App JVM 测试 fixture 和第三类文档索引/状态；未修改生产 transport/runtime、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：ALL IDENTIFIED DIRECT-RUNTIME DOWNLOADFILE FIXTURES HAVE STREAM HOST; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 481｜修正 Source file helpers 测试缺失的 AnalyzeUrl streaming host fixture

- 日期：2026-12-22；承接记录 480；基线 main：69ac078a579fbc2d67af53c3b5bc4c804a4d750e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 App JVM 日志中的 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 失败并非生产 factory 没接 streaming host。直接创建 RhinoSourceScriptRuntime 的测试 fixture 只注入了 sourceConnectRequest，却没有注入 sourceConnectAnalyzeUrlBytesStream；Pinned upstream downloadFile 会通过 httpConnectBytesStreamRequest 走 raw AnalyzeUrl streaming 分支，故落到 runtime 的 fail-closed 默认实现。
- 生产接线核对：BadcatReadingEngineFactory 在 main 中为 sourceConnectAnalyzeUrlBytesStream 注入 SourceHttpGateway.execute(... useWebView=false, rawBytes=true, streamBody=streamConsumer)；BadcatSourceHttpGatewayFactory 也有同样接线。生产 callback 已存在，不添加第二条 transport 路径。
- 修复：在 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的测试 runtime fixture 中注入 streaming callback；使用 ByteArrayInputStream 向消费端提供响应字节，并返回与 streaming contract 一致的无 body snapshot。保留原有 request 计数及跨 runtime CacheManager 映射断言。
- 本次只修改 App JVM 测试 fixture 与第三类任务记录/索引/CI 摘要；不修改生产 runtime、transport、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：STREAMING HOST TEST FIXTURE CORRECTED; PRODUCTION FACTORY WIRING SOURCE-REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 480｜修正 Rhino 单请求超时回归的错误 fixture

- 日期：2026-12-22；承接记录 479；基线 main：58940a4b4d71752f6516b3a4c7e6ee4adda259eb；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层运行日志定位到 App JVM 的 localRhinoTimeoutCancelsItsInFlightHttpRequest。原测试只注入 sourceAjax 并永久 awaitCancellation()，脚本却调用无显式超时的 java.ajax('/slow')；该测试 seam 不会自行模拟 OkHttp 的 callTimeout，因此没有任何超时事件，测试必然一直等待。这不是生产 HTTP transport 的超时证据，而是回归测试没有真正配置 timeout。
- 修复：改为调用 java.ajax('/slow', 1_000)，强制进入 sourceAjaxWithTimeout；fixture 在 timeout-aware transport 回调中以 withTimeout(callTimeoutMillis) 模拟真实 transport call timeout，并在 finally 记录请求取消。另以普通 sourceAjax 回调主动报错，确保显式超时不能静默走无超时路径。
- 批量 timeout 回归已能推进到后续测试；当前剩余 timeout 卡点是单请求 fixture 未提供 timeout 事件。日志还暴露 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的独立失败：Raw AnalyzeUrl streaming host 未连接，不能混同为 timeout 问题。
- 变更范围：仅修改 App JVM 回归 fixture；未修改生产 timeout 语义、Rhino bridge、workflow、45 分钟上限或第二层。静态复核已完成；本次未运行 Gradle/JUnit/CI。因验证仍需单独授权，提交使用 [skip ci]，不触发验证。
- 状态：SINGLE-REQUEST TIMEOUT FIXTURE CORRECTED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 479｜补齐 BaseSource 便捷重载、登录信息 null 语义与真实本地超时回归

- 日期：2026-12-22；承接记录 478；起始 main HEAD：05cdf6aeeb80fe5e418b10afdc50ce863b97fd34；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 前一轮 App JVM 未完成；记录 478 的批量桥接 Job 检查保留，用于响应外层 evaluation Job 取消。
- 重新追踪批量 AJAX timeout 回归：测试的 `sourceGet` 永远 `awaitCancellation()`，却没有任何 `withTimeout` 或外层 timeout；运行时只有在请求实际抛出 `TimeoutCancellationException` 时才映射 `RULE_TIMEOUT`，所以测试本身不会产生预期的本地超时。回归改为在请求回调中用 `withTimeout(1_000)` 模拟真实 transport timeout，并新增父 evaluation Job 取消用例，分别覆盖请求超时和外层取消时的 in-flight 清理。
- 登录 UI/action 的失败也不是测试参数写错：`SourceLoginSession` 暴露一参数 `evalLoginUiV2` 与三参数 `evalLoginActionV2` 便捷重载，但 `SourceNavigationBoundBaseSource` 只覆盖完整 3/5 参数方法。补齐 wrapper 的公开便捷重载，回归恢复真实书源 JS 调用形式。
- 继续闭合 BaseSource Map 语义：`getLoginInfoMap()` 原先把已存 JSON null 转成空字符串；固定上游 Gson map 保留 null。改为保留底层 Map 值，并在同一 Rhino 回归中断言 login header、合并 header、login info 三条路径的 null key/value。
- 本次仅修改 app runtime/测试与第三类文档；不改 workflow、依赖、45 分钟时限、PoC-3 fail-closed 门禁或第二层。第一层仍 NOT VERIFIED，第二层 NOT STARTED；不访问服务器、不构建 APK、不触碰原始 APK/数据。

- 详细执行记录：见 `docs/task-registers/03-LEGADO-RUNTIME-479.md`。
### 第三类专属编号 478｜闭合批量取消、BaseSource Map 空值与测试契约问题

- 详细执行记录：见 `docs/task-registers/03-LEGADO-RUNTIME-478.md`；旧的 03-LEGADO-RUNTIME.md 保留为历史连续登记，不重写整份大文件。
- 日期：2026-12-22；承接记录 477；起始 main HEAD：a4b3dfa90bf613874737eec87de1b1e108cf6600；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 前一轮 App JVM 通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验；App JVM 有两项失败，随后批量 timeout 回归一直未结束，作业最终被取消。
- 批量取消根因：`RhinoSafeSourceJavaExtensions.executeBatchRequests()` 只轮询 `RhinoContext.coroutineContext`，但固定上游 `RhinoScriptEngine.evalSuspend()` 并不设置该字段，故轮询线程看不到实际求值 Job。修复为从 `RhinoSourceScriptRuntime` 显式注入本次 evaluation Job，并在每次 completion poll 时检查；取消后沿用原有 Future cancel / executor shutdown 路径。未改固定上游 Rhino、未延长 45 分钟时限。
- BaseSource Map 根因：导航 wrapper 的 `getLoginHeaderMap()` 用 `mapNotNull` 丢弃 JSON null 项，`getHeaderMap()` 也过滤 null；固定上游 Gson Map + `putAll` 保留这些键。修复为保留 Map 中的 null 值，并在回归中检查 login/header 两条路径。
- 两项失败中的测试契约修正：Login UI/action 测试改用固定方法真实的 3/5 参数签名；纯 JS 源的 jsLib 刷新测试移除无关的 `source.refreshExplore()`（它调用 Android Handler/Looper，不属于该测试目标；当前 invocation refresh callback 已由独立回归覆盖）。
- 回归：扩展批量 AJAX 超时取消测试继续验证两个 in-flight 请求均启动且均被取消；Map 测试增加 null key 保留断言。源码和测试已静态复核；新的第一层由本次真实 app 源码/测试改动触发，具体 Actions run 以精确 SHA 查询为准。
- 边界：不改 workflow、45 分钟时限、PoC-3 fail-closed 门禁或第二层；不访问服务器、不构建 APK、不触碰原始 APK/原始数据。第一层仍 NOT VERIFIED，第二层 NOT STARTED。

### 第三类专属编号 476｜修正 CookieStore 成员调用与 Jsoup nullable Element 测试断言

- 日期：2026-12-22；承接记录 475；失败运行：Run 562（50961765870），提交 7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 失败证据：Run 562 的 integration-contract、固定 Rhino artifact 校验、12 份 Rhino 扩展源码校验全部通过；App JVM 编译错误已从 132 条收敛到 4 条，全部位于两份测试源码：CookieStoreFacadeTest 后两处仍把 CookieStore object 成员当作顶层函数调用；RhinoJsoupConnectionResponseTest 的 Jsoup Elements.first() 返回可空 Element，另两处未判空。
- 修复：统一将三处 base URL helper 调用限定到 CookieStore object；对 Jsoup first() 结果使用 requireNotNull，保留原本应有的元素存在断言，不改变解析器行为。
- 状态：源码修复已提交；Run 562 保持 FAILURE，不重跑、不取消。Run 563（commit 1029661f49ec6564796c210aeaa4d815d4bac524）已由前一真实测试改动触发且继续运行；本次修复提交会按 push fallback 触发新的第一层。第二层不启动。

### 第三类专属编号 475｜按真实 OkHttp Builder 前置 URL 完善测试 fixture

- 日期：2026-12-22；承接记录 474；基线提交：7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 静态复审发现：将 Request.Builder 扩展恢复为 pinned upstream 的 Unit 返回契约后，OkHttp helper 回归仍有两处 fixture 语义未闭合：FormBody 的 encodedName() 返回编码值，不是解码后的字段名；postForm/postJson/postMultipart 只设置请求体，build() 仍要求先设置 URL。
- 修复：普通表单字段断言改用 FormBody.name()；所有仅测试 body 构造的 Request.Builder 先设置测试 URL，encoded 表单仍用 encodedName/encodedValue 验证编码字面量。没有更改扩展实现或生产 API。
- 验证边界：Run 562 的 integration-contract、固定 Rhino artifact/source 校验已通过，App JVM 测试仍在执行；本记录是针对测试 fixture 的源码复审修正，不宣称 Run 562 或第一层通过。修复提交会由 push fallback 触发新的第一层；不取消已启动的 Run 562，不启动第二层。

### 第三类专属编号 474｜闭合 Run 561 暴露的 App JVM 测试编译缺口

- 日期：2026-12-22；承接记录 473；失败运行：Run 561（50959543155），提交 f107f83956b06163f27c196c02f55235c567ad7e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层的 :integration-contract:test、固定 Rhino artifact/source 校验均通过；失败发生在 :app:compileDebugUnitTestKotlin，因此 App JVM 测试用例尚未执行。编译日志显示 132 条 Kotlin 诊断，覆盖 18 份测试源码；另有 1 份测试的弃用临时目录 API 警告被当前严格编译策略提升为错误。
- 根因分类：测试仍链式调用固定上游返回 Unit 的 OkHttp Request.Builder 扩展；测试 fixture 假定 inputs 为 data class；过期请求 DTO 字段/nullable 标志、BaseSource 扩展导入、CookieStore object 成员归属和 BookSource 新必填 baseUrl 未同步；JUnit/Kotlin 测试断言导入、项目文件 helper、Jsoup nullable parse、重复 import、awaitCancellation 泛型及 deprecated createTempDir；Rhino host callback 仍返回 String 而生产 ABI 要求 SourceHttpResponse，构造器已不再接受 timeoutMillis，且一处 Kotlin/JS 字符串转义与文件末尾类闭合不完整。
- 修复：仅修正受影响的 App JVM 测试源码，使断言和 fixtures 对齐当前生产 API/固定上游；没有更改生产 API 来迎合旧测试，没有删减测试或放宽行为断言。OkHttp 测试现在按 upstream Unit-returning helper 先构造 builder 再 build；Rhino host 测试按 SourceAjaxHostCall 的 SourceHttpResponse 契约返回响应；移除无效 constructor 参数并保留请求 timeout 语义测试；修正项目测试工具与类边界。
- 审查边界：生产源码未改；第一层 workflow 未改；没有构建 APK、访问服务器、触碰原始 APK/数据或启动第二层。当前修复待第一层复验；不把静态源码修复宣称为编译/测试通过。

### 第三类专属编号 473｜验证取消时先完成 UI 关闭再允许等待线程清理

- 日期：2026-12-22；承接记录 472；起始 main HEAD：9a57bebd55c51f29fcf845d4f423a7cd17ed13d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：`cancelVerificationAttempt()` 先发布空结果并唤醒等待线程，再执行 Activity/UI 关闭回调。等待线程轮询 `getResult()`，并不依赖 `unpark` 才能继续，因此可能在 UI 关闭完成前进入 `clearResult()`，提前移除 attempt。
- 修复：为每次验证 attempt 增加 UI teardown 完成门闩；取消路径先标记 closing、发布取消结果并执行 UI close callback，finally 中释放门闩并 unpark。等待线程的 `clearResult()` 在取消关闭期间等待门闩，再移除 attempt；保留中断状态，不因中断泄漏 attempt。若正常清理先取得 attempt 锁，取消路径会识别映射已变化并退出。
- 回归：将原来依赖重复调度的竞态测试改为确定性双线程门闩测试：人为阻塞 UI close callback，同时让等待线程观察取消结果并尝试清理；断言 callback 返回前 attempt 仍存在，释放 callback 后等待线程才完成清理。
- 变更边界：仅修改 SourceVerificationHelp 生命周期与其 JVM 回归；不改变验证结果格式、UI 路由、书源请求、PoC-3 门禁或第二层范围。源码静态复核完成；Gradle/JUnit 尚未执行。
- 第一层触发：本次生产源码与 App JVM 回归均命中 `legado-stage1-tests.yml` 的 `app/src/main/**`、`app/src/test/**` push 路径；按清单 fallback，以无 skip 标记的单次原子 main 提交触发第一层。第二层不启动。

### 第三类专属编号 472｜记录 471 测试源码修复后的残留尾段清理

- 日期：2026-12-22；承接记录 471；起始 main HEAD：60e4e2640c01317e61cee6cdd1bf91c10cd51c1f；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 471 修正 WebJsExtensionsContractTest 的 Kotlin 字符串字面量时，文件末尾仍残留一份重复测试片段；它位于测试类闭合大括号之后，仍会造成 Kotlin 顶层语法错误，因此记录 471 的“测试源码已修复”结论不完整。
- 修复：删除类闭合之后的重复尾段，保留类内全部 5 个契约测试与 window.$JSBridgeResult 字面量断言；未删减测试用例、未放宽断言、未改生产代码。
- 静态复核：确认文件只保留一个完整测试类，末尾以类闭合大括号结束；SourceNavigationBridgeTest 与 SourceVerificationHelpTest 的记录 471 修复继续保留。
- 验证边界：仅做 GitHub 源码静态检查；未运行 Kotlin/Gradle/JUnit、第一层验证或 CI，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第一层仍 NOT VERIFIED；第二层未启动。
- 状态：DUPLICATE TOP-LEVEL TEST TAIL REMOVED; SOURCE REVIEWED; NOT COMPILED OR TESTED.

### 第三类专属编号 471｜第一层 App JVM 测试源码编译失败闭环

- 日期：2026-12-22；承接记录 470；失败运行：Run 558（50957154391），head `fce1f938e2040af37156ce385cd3ff3e79dd636b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 558 的 integration-contract、固定 Rhino artifact、12 个扩展源码完整性检查及 App 主源码编译全部通过；失败发生在 `:app:compileDebugUnitTestKotlin`，因此 App JVM 测试用例尚未执行。
- 根因与修复：
  1. `SourceNavigationBridgeTest.kt` 在完整测试类结束后残留重复代码片段，导致第 150 行起出现顶层语法错误；删除类外重复尾段，保留完整有效测试类和全部导航/嵌套 AJAX/HTTP 状态回归。
  2. `SourceVerificationHelpTest.kt` 仍引用已不存在的 `getVerificationResultForTest`。生产 API 的 `getResult(key)` 在 `clearResult(key)` 后应返回 null；两处断言改为验证这一实际边界，不增加仅供测试的生产访问器。
  3. `WebJsExtensionsContractTest.kt` 的 Kotlin 字符串将反斜杠转义与模板插值混用，触发未解析符号；改为拼接字符 `'$'` 构造字面量，继续验证 JS bridge 全局回调名称，不改变生产代码。
- 审查边界：仅修正三份 App JVM 测试源码；未删减测试用例、未放宽断言、未改生产行为或工作流。Run 558 的第一层仍 FAILURE，新的测试源码尚待完整第一层复验；第二层未启动。

### 第三类专属编号 470｜第一层编译失败闭环 — 移除 nullable URL helper 的 JVM 签名冲突

- 日期：2026-12-22；承接记录 469；失败运行：Run 557（50956421290），head `a792dc2dd6d93834bdd32a70aea83beea1d42329`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 557 的 integration-contract、固定 Rhino artifact 和 12 个扩展源码完整性检查通过；App Kotlin 编译失败于 `RhinoSharedJsScopeManager.kt` 中两个扩展函数的 JVM 平台签名冲突：`String.isAbsoluteHttpUrl()` 与 `String?.isAbsoluteHttpUrl()` 都映射为 `isAbsoluteHttpUrl(Ljava/lang/String;)Z`。
- 根因：Kotlin nullability 不参与 JVM 方法签名；同文件的 nullable wrapper 与非 nullable helper 无法以同名扩展共存。复核全部调用点后，现存调用均在 `value?.takeIf { it.isAbsoluteHttpUrl() }` 的非空 lambda 内，nullable overload 没有调用者。
- 修复：仅删除未使用的 `String?.isAbsoluteHttpUrl()` overload；保留非空 String 的绝对 HTTP(S) URL 判定和全部调用路径，不改变 JS URL 语义或请求处理行为。
- 状态：单一生产 helper 修复随记录 470 一并提交到 main；Run 557 保持 FAILURE（失败于 App 编译），App JVM 测试尚未启动；第二层未启动。
### 第三类专属编号 469｜第一层编译失败闭环 — 补齐可见性 API 与应用标签读取

- 日期：2026-12-22；承接记录 468；失败运行：Run 556（50955836949），head `bd21ddf186140233c5ae116aeed1cdf9afc61eab`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 556 的 integration-contract、固定 Rhino artifact 和 12 个扩展源码完整性检查通过；App 编译仍未通过，诊断已收敛到 6 个缺失符号/调用点：通知渠道 app_name 资源不存在；ImportThemeDialog 两处未导入 gone；WebViewActivity 与 BottomWebViewDialog 三处依赖 invisible，但当前本地唯一 ViewVisibilityExtensions 未提供该 API。App JVM 测试尚未启动。
- 修复：
  1. 通知渠道名称改从 `PackageManager.getApplicationLabel(applicationInfo)` 读取实际应用标签，不再引用不存在的 `R.string.app_name`。
  2. ImportThemeDialog 显式导入本地既有 `gone` 扩展。
  3. 在唯一的 `ViewVisibilityExtensions` owner 中补充 `View.invisible()`，沿用 Android `View.INVISIBLE` 语义，不再恢复重复的整份上游 ViewExtensions。
  4. 同步更新 `BottomWebViewDialogLifecycleContractTest`：验证旧浏览器 source lookup 已由 `SourceHelp.getSource(sourceKey, SourceType.book)` 接管，并明确禁止回退到不存在的 `appDb.bookSourceDao`。
- 审查边界：不新增第二个 View 扩展 owner；不改 WebView/底部弹窗生命周期；不改书源目录存储实现，只锁定已存在的 SourceHelp 权威读取路径。
- 当前状态：代码与回归断言已随记录 469 一并提交到 main；Run 556 保持 FAILURE（失败于 App 编译），本次修复尚无新验证结论；第二层未启动。
### 第三类专属编号 467｜第一层 App 编译失败依赖闭合（Run 554 后续修复，待复验）

- 日期：2026-12-22；承接记录 466；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；起始 main：20490509c7e97815de2b598d0502e4dbb90e092f。
- 失败证据：第一层 Run 554（50951240612，workflow 448736911，event=push）中，integration-contract、固定 Rhino artifact 与 12 个扩展源码完整性检查均通过；App JVM 测试未开始，失败发生在 :app:compileDebugKotlin。日志包含 147 条诊断，涉及 19 个 App 源文件，主要为缺失的上游 UI/工具源文件与 Gradle 依赖、旧页面路由残留、数据库门面/模型适配不一致，以及若干明确的 Kotlin 类型/导入错误。
- 根因闭合与修复范围：
  1. 按 pinned upstream 恢复 ViewExtensions、WaitDialog、CodeDialog、RefreshProgressBar；补齐其 Markwon core/image-glide/html/tables 与 Splitties views 依赖。
  2. 修复 ReaderParagraphAdapter 的 boundId 所属对象；修复 Room raw JSON 校验调用传入实体而非 rawJson 字符串；处理 WebView 响应 body 可空类型；按当前 Android BulletSpan API 读取颜色；移除不存在的 R.id.titleBar 备用 ID。
  3. 补齐阅读器朗读 Host 导入、验证码缓存导入与 Context receiver；修正 SourceBookActivity 从持久化 readConfig 读取 reverseToc；恢复 AppConst 的 imagePathKey/fileNameFormat；通知渠道名称使用现有 app_name 资源。
  4. 恢复 AutoTask 所需的最小 Book.isLocal/isType/update 扩展，并让 WebViewModel 通过 SourceHelp 的权威书源目录查询，不再引用不存在的 appDb.bookSourceDao。
  5. RssJsExtensions 移除对已裁剪 RSS/旧搜索/旧登录 Activity 的硬引用：搜索接现有 SourceSearchActivity，登录接现有 SourceLoginUiV2Activity，explore 使用现有 WebViewActivity；未接入的 RSS sort/read 页面明确 fail-closed，不伪造空 Activity。
  6. 补充剪贴板 sendToClip 适配；修正文件选择/导入对话框的 Context 扩展调用边界。
- 本次状态：源码与依赖修复已准备并完成静态差异检查；尚未执行新一轮 Gradle/第一层验证，不能宣称 App 编译或第一层通过。第二层仍未启动。
### 第三类专属编号 465｜第一层编译失败闭环 — 修正正文测试章节构造器与断言导入

- 日期：2026-12-22；承接记录 464；失败运行：第一层 Run 550（50947692650），提交 `440a4916c142e0881cec5d78202ec96239081ae2`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：`:integration-contract:compileTestKotlin` 报 3 处 `SourceChapterContentServiceTest.kt` 将 `bookUrl` 作为 `BookChapter` 第 4 个位置参数传入；该参数实际是 `isVolume: Boolean`。另有 `SourceReadingEngineTest.kt` 使用 `assertTrue` 但未导入。
- 根因：测试仍沿用旧的四参数构造器位置假设；当前 `BookChapter` 的第 4 个参数是 `isVolume`，`bookUrl` 位于后续参数。该失败发生在测试源码编译阶段，尚未运行任何测试断言。
- 修复：三处章节 fixture 改为显式命名 `index/title/url/bookUrl` 参数；补充 `kotlin.test.assertTrue` 导入。未改生产代码或上游模型。
- 复核：对照当前 `ReadingEngine.kt` 的完整构造器签名；三处错误调用均已定位并替换，断言导入缺口已补。待新第一层运行确认编译及后续步骤。
- 状态：TEST-SOURCE COMPILE DEFECT FIXED IN SOURCE; FIRST-LAYER RERUN PENDING.

### 第三类专属编号 464｜同步 TOC 入口明确拒绝需要 Legado 状态运行时的 @put/@get 规则

- 日期：2026-12-22；承接记录 463；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 `AnalyzeRule.getStringList()` 会在规则求值前调用 `putRule(sourceRule.putMap)`，并在 JSON、XPath、CSS、JS 等规则分派期间读取/写入 RuleData 状态；`BookChapterList` 的 `nextTocUrl` 直接经此入口按 `isUrl=true` 求值。因而 `@put:{...}` / `@get:{...}` 不是普通 CSS/XPath 文本。
- 真实缺口：同步兼容入口 `CssTocParser.parse()` 没有 RuleData/SourceScriptRuntime，原先只拦截 JS 与插值标记；带状态指令的规则会落入普通 selector dispatcher，错误分类不稳定，且可能被误当作 selector。
- 修复：同步入口统一扫描 TOC 全部规则字段，凡包含 JS、插值、`@put:` 或 `@get:` 均返回 `UNSUPPORTED_RULE`，要求走具备 Legado runtime 的 `parseWithScripts()`；不伪造空状态，也不改变异步路径行为。
- 回归：新增 `synchronousParserRejectsStatefulPutAndGetRulesWithoutRuntime`，分别锁定 `@put` 和 `@get` 不会进入同步 selector evaluator；原有异步 `@put/@get` 目录行规则测试继续覆盖具备 runtime 的路径。
- 范围：只明确同步 API 的能力边界；未修改固定上游语义、异步求值、宿主接线、UI、缓存或持久化。源码静态复核完成；Gradle/JUnit/CI 尚未执行。
- 状态：STATEFUL TOC RULES FAIL-CLOSED IN SYNC API; ASYNC RUNTIME PATH PRESERVED; FIRST-LAYER TRIGGER COMMIT PREPARED, RUN CONFIRMATION PENDING.

### 第三类专属编号 463｜同步 TOC 兼容入口回归补强

- 日期：2026-12-22；承接记录 462；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：同步 `CssTocParser.parse()` 与脚本型 `parseWithScripts()` 继续保持各自执行边界；同步入口在解析前拒绝 JS/插值规则，普通 XPath/regex/collection 分页走同步 evaluator，脚本分页走 suspend evaluator。
- 清理：移除同步 evaluator 中未使用的 `BookSource` 参数，避免留下误导性的宿主依赖。
- 回归：新增 `synchronousParserRejectsJavaScriptNextTocRuleWithoutRuntime`，锁定同步 API 不会静默吞掉或尝试执行 JS nextTocUrl；既有 XPath、regex、collection 和 async script pagination fixtures 继续覆盖各自路径。
- 静态复查：确认同步 parse 的所有调用点均不再引用 suspend evaluator；唯一 suspend evaluator 调用点仍在 `parseWithScripts()`。未运行编译、JUnit 或 CI。
- 状态：SYNC/SUSPEND CALL BOUNDARY REVIEWED; FAIL-CLOSED REGRESSION ADDED; NOT EXECUTED.

### 第三类专属编号 462｜第一层失败闭环 — 保留同步 TOC parser 与异步脚本分页执行边界

- 日期：2026-12-22；承接记录 461；失败验证：Run 548（50943565983），head `50767bf0d4e3a8bfd7fbd87d18a65ca2480cb581`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 `:integration-contract:test` 在 `CssTocParser.kt:414` 的 Kotlin 编译阶段失败：同步 `parse()` 调用了 suspend `evaluateNextTocUrls()`。该调用来自 50767bf 将 nextTocUrl evaluator 改为 suspend 以支持脚本运行时，但遗漏了仍保持同步的兼容 parser。后续 Rhino artifact/source checks 和 App JVM tests 因 job fail-fast 被跳过。
- 根因闭合：`CssTocParser.parse()` 是既有非挂起 API，且在其入口明确拒绝 JS/插值规则；`parseWithScripts()` 才是持有 SourceScriptRuntime 并允许 suspend JS 求值的路径。不能简单把同步 API 改成 suspend，否则会破坏现有同步调用契约。
- 修复：新增仅供同步 `parse()` 使用的 `evaluateNextTocUrlsWithoutScripts()`，保留 direct-get、正则和普通规则提取，并对 JS 明确 fail-closed；将 URL 解析、去重与错误映射提取为共享 `resolveNextTocUrls()`。异步 `evaluateNextTocUrls()` 继续由 `parseWithScripts()` 调用并保留 JS runtime 行为。同步 parse 的调用点改用同步 evaluator。
- 回归覆盖：现有 `CssTocParserTest` 已有同步 parse 的 XPath next-page 与 regex next-page 用例，以及脚本分页的独立 suspend 用例；本修复保持这两条路径分离。源码静态检查已完成；未运行测试/编译。
- 验证边界：Run 548 是本次唯一第一层聚合运行，结果 FAILURE；未重跑、未启动新 CI、未启动第二层、未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。修复提交后仍需获准执行后续验证。
- 状态：SYNC/SUSPEND CALL-BOUNDARY FIXED IN SOURCE; REGRESSION COVERAGE PRESENT; NOT COMPILED OR TESTED.

### 第三类专属编号 461｜六项整体源码审查与第一/二层验证拆分

- 日期：2026-12-22；审查基线 main：143a91cf413de89e2d8b5bd10406e9a203b836b8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 用户确认的整体边界：第三类第 1–6 项必须作为一个整体完成源码审查、跨项缺口修复和合并；随后只执行一次第一层验证。Room KSP/schema 导出、API 35 Room instrumentation 等额外验证全部归第二层，不得作为第一层阻塞条件。
- 六项审查结论：
  1. 官方模型/无损序列化：复核 pinned 模型投影、原始 JSON 保留、导入/导出与 Room raw companion 路径；本轮未发现新增模型/序列化实现缺口。
  2. AnalyzeRule/AnalyzeUrl：按固定上游与 Phase 2 exclusions index 复核；未触发既有排除项的重开条件。现有选择器/规则能力仍有兼容矩阵明确列出的部分边界，不宣称完整书源语义已全部验收。
  3. Rhino/BaseSource/JS 生命周期：BaseSource 与 pinned 上游 blob 完全一致；复核完整 JsExtensions ABI、真实 BookSource 绑定、导航 wrapper 和 source scope 生命周期。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。
  4. 搜索/详情/目录/正文链：复核统一 SourceReadingEngine、共享 gateway/runtime、直达详情与初始目录响应复用、目录分页/URL 去重及阶段错误路径；记录 459 的 URL 身份语义修正仍与 pinned BookChapter/Room 主键一致。规则覆盖范围仍以兼容矩阵为准。
  5. 批量正文/token/持久化：复核 WebBook 批量分派、BatchContentContext、请求开始 token、BookHelp 单一缓存 owner、未回存章节单章回退与失效/释放路径；批量章节对象按上游 index 语义解析，重复 URL 仅作为异常/瞬态输入防御，不代表合法持久化目录允许同书重复 URL。
  6. Android 宿主接入：复核进程级唯一 factory/engine、导入/登录/SourceHelp/SourceConfig 复用宿主、WebBook 单章/批量正文接线、错误分类、章节 index 传递和续读/书签恢复；记录 460 的空标题上游默认值修复保留。
- 跨项结果：未发现需要新增生产代码改写的缺口；纠正兼容矩阵中“拒绝重复书源 URL”的过期描述，固定上游导入允许重复 URL 并按 DAO REPLACE 处理。批量上下文说明同步澄清重复 URL 只作防御性输入，不改变执行语义。
- 第一层唯一范围：`:integration-contract:test`、固定版本 Rhino artifact 与扩展源码校验、`:app:testDebugUnitTest`（包含受限 Rhino host 与第三类 app 单元回归）。六项一次性纳入同一个第一层工作流。
- 第二层范围：Room KSP/schema export、API 35 Room instrumentation，以及其余八大类完整验收；本轮不启动第二层。
- 工作流调整：原混合 workflow 已拆为第一层专用 workflow 与仅手动触发的第二层 Room workflow；第一层不再包含 Room KSP/schema/API 35 instrumentation。
- 验证状态：代码审查完成；回归源码仍未执行。当前 GitHub 连接没有 workflow_dispatch 启动动作，因此本轮不能声称第一层已运行或通过；第一层专用 workflow 已提供手动运行入口。未启动/取消 CI，未构建 APK，未访问服务器，未触碰原始 APK/原始数据。
- 状态：SIX-ITEM SOURCE REVIEW COMPLETE; FIRST-LAYER WORKFLOW SCOPED; FIRST-LAYER EXECUTION PENDING MANUAL DISPATCH; SECOND-LAYER CHECKS SEPARATED.

### 第三类专属编号 460｜第六项推进中的前置契约修复 — 空标题章节不得被宿主入口拒绝

- 日期：2026-12-22；起始 main HEAD：288564141a08fe78f9e375cae3ffd6d32c6ed28a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现来源：执行第三类第六项 Android 宿主接入审查时，回看统一引擎入口与 pinned BookChapter 模型，发现单章和批量 SourceReadingEngine 入口额外要求章节标题非空。
- 上游契约：固定 BookChapter.title 是非空类型 String，但默认值为 ""；上游模型没有把标题非空作为真实章节身份/正文请求前置条件。章节归属由 bookUrl、章节 url、卷标记及批量 index 约束。
- 修复：单章入口移除 chapter.title.isBlank() 拒绝条件；批量入口移除对应标题检查。保留书籍归属、章节 URL、非卷章节和批量 index 唯一性校验。SourceChapterContentService 原有单章/批量处理链可接收空标题，未增加第二套处理分支。
- 回归源码：SourceReadingEngineTest 新增空标题单章通过原生 loader 并返回正文的测试；SourceReadingEngineBatchContentTest 新增空标题章节进入批量 processor 的测试，同时保留现有错书、卷标题、重复 index 拒绝测试。
- 审查边界：复核两个引擎入口、正文 service 的标题回退/processor 路径和 pinned BookChapter 字段默认值；未改 UI、缓存 owner、持久化、Room schema、WebBook 或 PoC-3 fail-closed 门禁。源码审查完成，测试尚未执行。
- 第一层验证边界：用户已授权第一层验证，但现有 .github/workflows/legado-stage1-tests.yml 除第一层目标外还执行 Room KSP/schema export 与 API 35 Room instrumentation；按 AGENTS.md 边界，未获这两项额外检查授权前不得触发该整套 workflow。没有修改 workflow 或启动 CI。
- 状态：EMPTY-TITLE UPSTREAM CONTRACT FIX + SINGLE/BATCH REGRESSION SOURCES ADDED; CODE REVIEWED; FIRST-LAYER EXECUTION BLOCKED BY WORKFLOW SCOPE.

### 第三类专属编号 459｜第四项依赖复核 — 恢复与固定上游一致的 TOC URL 身份去重

- 日期：2026-12-22；承接记录 458；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 458 对上游 `LinkedHashSet<BookChapter>` 的解释有误。固定 `BookChapter.kt` 明确覆盖 `equals/hashCode`，仅以 `url` 判断相等；Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引。因此同一本书的 URL 本来就是章节身份的一部分，重复 URL 不是有效目录状态；`SourceTocService.distinctBy { it.url }` 与上游语义一致。
- 修正：撤销记录 458 引入的三处 `distinct()` 改动，恢复增量、分支及最终 TOC 合并按 URL 去重；恢复原跨页重复 URL 回归测试。下一页请求 URL 的 cycle/dedup 规则保持不变。
- 同步纠正记录 456/457 的问题描述：index + URL 传递和书签索引化仍作为跨 Activity 的稳定身份强化保留；但“合法目录可含同 URL 不同章节并因此发生书签覆盖”的前提不成立。记录 456 的重复 URL resolver 测试仅用于损坏/异常输入的 fail-closed 防御，不代表正常上游数据模型允许重复 URL。
- 结果：TOC URL 去重已回到 pinned upstream 行为；记录 458 的错误实现和测试预期已被纠正。没有修改 BookChapter 模型、Room 主键/索引、目录持久化或书签 UI。
- 验证边界：固定上游 `BookChapter.kt`、`BookChapterList.kt` 与 Room DAO 静态对照；源码和回归测试已复核，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：PINNED URL-IDENTITY DEDUPE CONFIRMED; INCORRECT RECORD-458 CHANGE REVERTED; SOURCE REGRESSION RESTORED, NOT RUN.
### 第三类专属编号 458｜第四项依赖复核 — TOC URL 去重与上游身份语义核对（已由 459 更正）

- 日期：2026-12-22；承接记录 457；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史判断：曾把上游 `LinkedHashSet<BookChapter>` 误读为按全部字段相等，因而暂时把本地 `distinctBy { it.url }` 改为 `distinct()` 并改写测试。
- 更正：固定上游 `BookChapter.kt` 覆盖 `equals/hashCode`，比较键实际就是 URL；Room 也以 `(url, bookUrl)` 为主键。因此本地 URL 去重本来与上游一致，记录 458 的实现变更不正确。
- 该错误变更已由记录 459 完整撤销；本条保留为审计轨迹，不作为实现成果或待办。
- 状态：SUPERSEDED BY RECORD 459; NO ACTIVE CODE CHANGE.
### 第三类专属编号 457｜第六项 — 修正续读索引回退条件并强化书签稳定身份

- 日期：2026-12-22；承接记录 456；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因一（续读）：`SourceChapterActivity.loadInitial()` 的索引回退分支误写为 `takeIf(String::isBlank)`。正常章节 URL 非空，因此分支永远不执行；缺少显式 index 的入口无法使用已保存的稳定章节序号。回退若不校验 URL，也可能把其他章节的旧 index 套用到当前章节。
- 修复一：仅当当前 `currentChapterUrl` 非空且与该书持久化阅读进度 URL 完全一致时，才读取保存的 index；显式 Intent index 始终优先。
- 书签身份强化：新书签键编码 chapterIndex + URL；管理页兼容旧三段键和新四段键，旧键仅在存储 index 匹配，或无 index 且完整目录确认 URL 唯一时接受。上游 BookChapter 本身以 URL（同书范围）作为身份，因此索引化是额外一致性/陈旧状态防护，不是修复“正常目录重复 URL”碰撞。
- 回归源码：覆盖续读 URL/index 回退门槛、复合书签身份、旧键唯一性兼容、完整目录门槛和管理页新旧键解码。源码已补，未运行。
- 验证边界：源码静态复核和回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：RESUME INDEX FALLBACK FIXED + INDEX-QUALIFIED BOOKMARK STATE; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 456｜第六项 — 阅读器宿主传递稳定章节身份，消除 URL-only 恢复歧义

- 日期：2026-12-22；承接记录 455；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceBookActivity → SourceChapterActivity 的部分入口只传 chapter URL，没有显式传递持久化章节 index；续读、书签和历史记录也只保存 URL，跨 Activity 恢复时无法验证索引与请求章节是否一致。
- 上游身份约束：固定 BookChapter 的 Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引；BookChapter.equals/hashCode 以 URL 为身份。因此正常上游目录不会在同一本书内产生重复 URL。resolver 对重复 URL 的 fail-closed 行为是防御损坏/异常输入，不是声称合法目录允许重复 URL。
- 修复：新增平台无关 `resolveChapterIdentity()`；有 index 时必须同时匹配 index + URL，URL-only 旧记录仅在唯一匹配时恢复。目录打开、续读、书签、阅读历史和目录恢复均传递可用 index；阅读进度、书签和新历史记录持久化 index。目录刷新后的当前章节定位按 index + URL 配对。
- 兼容：旧进度/历史/书签仍可按唯一 URL 恢复；异常或无法唯一定位的记录不再静默选择第一项。未改变 Legado 上游规则、Room schema、缓存 owner、阅读器布局或分页行为。
- 回归源码：ChapterIdentityResolutionTest 覆盖精确 index+URL、URL-only 唯一匹配、过期 index 和异常重复 URL 防御、卷标题排除；Activity 契约测试锁定 index 传递。源码已补，未运行。
- 验证边界：静态调用链复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：STABLE CHAPTER IDENTITY PROPAGATION + DEFENSIVE AMBIGUOUS-URL FAIL-CLOSED; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 455｜第六项 — 原生正文路径统一由 Legado BookHelp 持有缓存

- 日期：2026-12-22；承接记录 454；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 453 接入 WebBook.getContentAwait 后，SourceChapterContentService 仍先读取并在成功后写入独立 ChapterContentCache。该 12 小时辅助缓存没有 BookHelp 的 save token/version fence，会在有效期内遮蔽 WebBook/BookHelp 的缓存版本与刷新结果，形成两个正文缓存 owner。
- 修复：当 BookContentProcessor 声明 supportsNativeSingleChapter 时，跳过辅助 ChapterContentCache 的 get/put；生产正文缓存、token、版本隔离与持久化继续完全由 pinned WebBook/BookHelp 管理。非 native/contract fallback 路径保留原辅助缓存行为。
- 回归源码：新增 native loader 与辅助缓存隔离契约，注入伪造的陈旧缓存，锁定 native loader 必须执行且辅助缓存 get/put 均不得调用。源码已补，未运行。
- 范围边界：只消除 native 单章路径的双缓存 owner，不改变 WebBook/BookHelp、批量 token、Room schema、图片锚点转换或 fallback cache 行为；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：静态源码复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER CACHE OWNER UNIFIED + STALE AUXILIARY CACHE REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 454｜第六项 — 原生正文异常保留引擎错误分类

- 日期：2026-12-22；承接记录 453；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：生产 LegadoBookContentProcessor 的单章、批量与最终 ContentProcessor 边界均把所有非取消 Exception 映射为 PARSE；pinned WebBook/AnalyzeUrl 通过包装异常传出的 RhinoHostFailure、网络 IO、规则超时、正文空结果和不支持能力因此丢失原始语义。
- 修复：增加统一异常链解包器，先保留 CancellationException 控制流，再恢复 RhinoHostFailure 原始 EngineErrorCode；规则超时映射 RULE_TIMEOUT、ContentEmptyException 映射 NOT_FOUND、UnsupportedOperationException 映射 UNSUPPORTED_RULE、IOException 映射 NETWORK，其余未知异常仍为 PARSE。单章、批量和 ContentProcessor 三个生产边界共用同一映射函数。
- 回归源码：覆盖 AnalyzeUrlInitializationException 包裹的 RhinoHostFailure、网络异常、空正文、规则超时、不支持能力、普通解析错误和嵌套协程取消身份。源码已补，未运行。
- 范围边界：只修复第三类第六项宿主错误分类，不开放 nested AJAX/WebView 门禁，不修改第二类阅读器、不修改请求/缓存 owner、Room schema、workflow 或原始 APK/数据。
- 验证边界：静态源码复查与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：TYPED LEGADO CONTENT ERROR PROPAGATION + REGRESSION SOURCES ADDED; NOT RUN.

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

### 第三类专属编号 450｜第六项 — 在线书源导入必须复用应用宿主目录实例

- 日期：2026-12-22；承接记录 449；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 449 已让在线导入 ViewModel 初始化并借用应用级引擎，但 OnLineImportActivity.importCatalog("bookSource") 仍自行创建新的 FileBookSourceCatalog(applicationContext) 执行 importJson。该 facade 最终写入同一 Room 数据库，因此没有第二份持久化数据；但它绕过组合根持有的 catalog 实例，令在线导入与目录/搜索共用宿主目录对象的契约不完整。
- 修复：书源在线导入改为 BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog().importJson(json)；保持导入确认交互、Room 写入 owner、错误映射和成功后跳转不变。替换规则导入仍使用独立的 FileReplaceRuleCatalog，不属于 BookSource catalog。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.onlineBookSourceImportReusesApplicationHostCatalog，锁定在线书源导入必须借用组合根 catalog，禁止重新构造 FileBookSourceCatalog。
- 范围边界：仅统一第三类书源导入的 catalog 实例；不改变第一类页面外观、第二类阅读器、不改变 Legado 规则语义、Room schema 或持久化 owner；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：只完成源码/回归契约与文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ONLINE BOOKSOURCE IMPORT REUSES APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 449｜第六项 — Login UI v2 Activity 仍绕过唯一宿主运行时

- 日期：2026-12-22；承接记录 448；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 448 已把 SourceCatalogActivity 的登录状态检查接到组合根的 SourceScriptRuntime，但独立的 SourceLoginUiV2Activity 仍自行创建 RhinoSourceScriptRuntime、CookieJar、脚本 KV/cache/local-file bridges，并另建 FileBookSourceCatalog。登录表单 render/action 因此仍与搜索/详情/目录/正文的真实宿主隔离；登录 UI 的 source.putLoginHeader、Cookie、JS cache/local files 与后续书源请求并非同一生命周期/运行时。
- 修复：Activity 改为从 BadcatRuntimeBootstrap.factory(applicationContext) 获取唯一 factory，再调用 factory.loginUiService() 和 factory.sourceCatalog().all()；删除页面私自组装 Rhino runtime 与 Cookie/脚本存储桥接。登录 UI state/form/login JSON 仍按原有 app-private preferences 保存，LoginSession store 继续使用同一持久化偏好后端。
- 真实调用链：SourceCatalogActivity → SourceLoginUiV2Activity → BadcatRuntimeBootstrap → 单一 BadcatReadingEngineFactory → 当前已安装 SourceScriptRuntime → LegadoSourceLoginUiV2Service.render/dispatchAction/checkLogin；同一 source catalog 用于 source lookup，登录脚本写入的 login headers/Cookie 与后续 Search/Detail/TOC/Content 共享生产 host。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog，断言 Activity 使用组合根 factory/service/catalog，且不再构造 RhinoSourceScriptRuntime 或独立 FileBookSourceCatalog。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：LOGIN UI V2 ACTIVITY REUSES PRODUCTION HOST + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 448｜第六项 — Android 宿主必须复用唯一 Legado 引擎运行时

- 日期：2026-12-22；承接记录 447；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`BadcatRuntimeBootstrap.ensure()` 虽在应用启动时创建引擎，但搜索、详情、目录、收藏、封面缓存、在线导入和加书架等生产入口又各自 `BadcatReadingEngineFactory(...).create()`。每次 create 都重新安装进程级 `AnalyzeUrlHttpRuntime`、替换 `BadcatReadingEngineRegistry` 与 Rhino task runtime；各页面和后台任务因此可能在同一进程中使用不同请求/脚本/Cookie 组合根。SourceCatalogActivity 还单独构造 Login UI Rhino runtime 与 BookSourceCatalog，未复用引擎当前的源上下文。
- 修复：`BadcatRuntimeBootstrap` 改为进程级同步初始化并持有唯一 factory/engine；`BadcatReadingEngineFactory.create()` 幂等缓存唯一 `SourceReadingEngine`。搜索、详情、目录、收藏、封面加载、净化、在线导入和外部加书架入口统一借用 bootstrap；目录页复用同一 FileBookSourceCatalog。Login UI v2/checkLogin 改用组合根实际安装的同一个 SourceScriptRuntime。Search 与 TOC 服务共用同一个 InitialTocResponseStore。引擎仍由应用进程持有，Activity 销毁不再隐式替换或退休共享运行时。
- 真实调用链：应用启动/冷启动任务 → BadcatRuntimeBootstrap → BadcatReadingEngineFactory → 单一 SourceReadingEngine → 共享 SourceHttpGateway/SourceScriptRuntime → Search/Detail/TOC/Content services；在线导入、封面与登录检查借用同一宿主运行时。引擎内部 search→detail→TOC→chapter 的既有 SourceReadingEngineTest 继续作为数据链回归。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定工厂幂等、宿主单例、全部生产入口不再直接构造 factory、Login UI 共用脚本 runtime 及四阶段服务共享 gateway/runtime；新增 BadcatRuntimeHostAndroidTest，使用真实 Application Context 验证 factory、engine 与全局 Registry 的对象身份一致。源码已补，NOT RUN。
- 范围边界：只关闭 Android 宿主组合根与引擎生命周期断裂；不改第一类 UI 外观、不改第二类阅读器分页/排版、不改变 pinned Legado 规则语义。PoC-3 中仍受门禁约束的 nested WebView/相关能力继续 fail-closed，不因宿主单例化而开放。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第 1–5 项此前回归源码的 NOT RUN 状态不变。
- 状态：PROCESS-SCOPED HOST COMPOSITION + IDEMPOTENT ENGINE + SHARED LOGIN SCRIPT RUNTIME + HOST REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 447｜第五项 — needSave=false 单章入口仍须校验章节归属

- 日期：2026-12-22；承接记录 446；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 445 已在公开单章入口校验 Book/BookSource 归属，但 BookChapter.bookUrl 的归属检查此前依赖 BookHelp.contentSaveToken()；调用方传 needSave=false 时不会获取 token，因此可能把其他书籍的章节交给当前书源执行正文规则。
- 修复：WebBook.getContentAwait() 无条件先校验 book.bookUrl 非空且 bookChapter.bookUrl == book.bookUrl，再校验 Book/BookSource 归属；两个门禁均先于 token 获取、needSave 分支和 JS/普通规则分派。needSave=false 的不保存语义保持不变。
- 回归源码：LegadoBookContentProcessorContractTest 新增 publicSingleChapterEntryRejectsForeignChapterEvenWhenPersistenceIsDisabled，锁定章节归属门禁先于 token 获取、保存开关和规则执行。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNCONDITIONAL SINGLE-CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 446｜第五项 — 正文缓存身份必须绑定目录章节序号

- 日期：2026-12-22；承接记录 445；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`ChapterContentCache` 只接收 sourceId/bookUrl/chapterUrl，文件缓存也只按 URL 生成 SHA-256 键；Legado 正文 read-through 同样仅按 URL 查找 BookChapter。目录章节的稳定身份还包含书内 index，目录更新、同 URL 多章节或 Room 冲突替换后，URL-only 键可能把其他 index 的缓存正文交给当前章节。原有 URL 歧义检查只观察当前 DAO 行数，无法表达请求本身的 index。
- 修复：将 chapterIndex 贯穿 ChapterContentCache get/put、SourceChapterContentService 与 FileChapterContentCache；新文件键包含 sourceId/bookUrl/chapterIndex/chapterUrl；Legado 批量正文只接受 DAO 中 index 与 URL 同时精确匹配的非卷章节。移除全局 URL 歧义拒绝，使不同 index 的普通缓存互不覆盖。旧 URL-only 文件仅在 DAO 能唯一证明 index/URL/书籍/书源归属时迁移，迁移成功后删除旧键；新写入成功后同样清理旧键，保留 JSON 缓存格式、TTL、AtomicFile 和容量上限。
- 回归源码：SourceChapterContentServiceTest 锁定 cache get/put 透传 chapterIndex；LegadoBatchContentReaderCacheContractTest 锁定相同 URL 不同 index 生成不同文件键、批量正文精确 index 匹配和安全 legacy 迁移。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CHAPTER-INDEX CACHE IDENTITY + EXACT LEGADO READ-THROUGH + SAFE LEGACY MIGRATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 445｜第五项 — 单章正文入口与最终保存边界校验书源归属

- 日期：2026-12-22；承接记录 444；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：批量正文入口 WebBook.getContentBatchAwait() 和 BatchContentContext.createWithTokens() 已要求 Book.origin == BookSource.bookSourceUrl，但公开单章 WebBook.getContentAwait() 在获取请求 token/执行书源规则前未做同等校验；带 BookSource 的 BookHelp.saveContent() 最终持久化重载也只校验章节所属 Book。错误书源组合可执行另一来源的正文规则，并尝试写入当前 Book 的缓存。
- 修复：单章 WebBook 入口在 token 获取和规则执行前拒绝空书源 ID 或 Book.origin 不匹配；BookHelp source-aware 保存重载在创建/使用 token、写正文及发布 SAVE_CONTENT 前再次执行同一身份校验。保留无 BookSource 的本地/内部缓存重载语义，不改变有效书源规则、缓存文件格式、token owner 或事件载荷。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，分别锁定 WebBook 单章入口与 BookHelp 最终保存边界均先于 token 获取执行 source identity guard；扩展 BookHelpInstrumentedTest，断言错源保存返回 false、不产生缓存正文、不发布 SAVE_CONTENT。同步修正有效 source-aware 测试夹具的 Book.origin，使原有测试继续验证其目标分支。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SINGLE-CHAPTER SOURCE OWNERSHIP GATE + FINAL PERSISTENCE SOURCE GATE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 444｜第五项 — 校正批量正文任务登记与 SAVE_CONTENT 消费边界

- 日期：2026-12-22；承接记录 443；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 清单审计：当前 main 的总完成清单、第三类索引、quick-start 与 CI 摘要均已记录 442/443，但第三类任务登记文件停留在 441；任务登记因此遗漏最新两项生产修复。CI 摘要还重复列出 438–440 状态，并保留“419 没有专门 DAO 失败测试”的过期描述，与记录 430 已添加的故障注入回归及当前测试源码冲突。
- 核对：已确认 BookHelpInstrumentedTest.committedBodyRemainsReadableWhenChapterMetadataUpdateThrows 已注入 chapterMetadataUpdater 异常，断言正文保存成功、token 仍有效且正文可读；不重复添加该测试。SAVE_CONTENT 在当前仓库只有测试注册者，没有生产订阅者；固定上游的 CacheActivity、ChapterListFragment、SearchContentActivity 消费者不在当前坏坏猫 UI 树中。阅读器批量正文通过 BookHelp 持久化和 FileChapterContentCache read-through 直接消费，不依赖 UI 事件刷新。
- 处理：将记录 442/443 补入第三类任务登记；清理 CI 摘要重复段落并把 record 420 历史状态标题校正为 Previous status；将记录 419 的测试状态改为“记录 430 已补专门故障注入回归，源码 NOT RUN”。明确当前无生产 SAVE_CONTENT 订阅者是缺少对应缓存状态 UI 的范围边界，不为第五项虚构无效观察者；未来如实现目录/缓存管理 UI，再由对应 UI 类接入。
- 验证边界：仅做 GitHub 源码/文档静态审计与文档同步；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TASK REGISTER + CI SUMMARY RECONCILED; NO NEW PRODUCTION CODE; REGRESSION SOURCES NOT RUN.

### 第三类专属编号 443｜第五项 — 批量缺章身份校验必须先于熔断与预留保留

- 日期：2026-12-22；承接记录 442；起始 main HEAD：882ab5472444f849fd549dbd5df42e8f589afa00；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：阅读器预取先用原始 `missing.size >= candidates.size` 判断书源不支持批量，随后才校验返回缺章是否属于本次候选。重复、外书或伪造缺章条目可能放大原始数量，误触发会话熔断；全部条目身份无效时，`batchCompleted=true` 又会阻止 finally 回收所有候选预留，导致合法后续请求被永久跳过。
- 修复：删除未经校验的原始数量熔断；先按本批 index、URL、bookUrl 过滤并按 index 去重，再仅以有效缺章数量判断全量缺章熔断。有效缺章为空时不熔断，主动释放全部候选预留，允许后续批次重试。有效全量缺章仍维持当前会话熔断；部分缺章继续走记录 442 的单章兜底及失败释放逻辑。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，断言原始 missing 数量不再决定熔断、有效缺章数量才决定熔断、空有效缺章释放候选预留。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VALIDATED-MISSING-IDENTITY BEFORE CIRCUIT BREAKER + INVALID-RESPONSE RESERVATION RELEASE + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 442｜第五项 — 部分批量缺章的单章兜底失败必须释放预留

- 日期：2026-12-22；承接记录 441；起始 main HEAD：9d065f1407f9852c6c82823910f0433f009cb2a8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器批量预取成功后，`batchCompleted` 会阻止外层统一回收候选预留；但部分缺章随后走 `engine.chapterContent()` 单章兜底，原实现忽略其 `EngineResult`。兜底返回 Failure 时，缺章 index 仍留在 `batchPrefetchScheduledChapterIndexes`，同一阅读会话后续滚动预取会永久跳过这些章节，无法重试瞬时失败。
- 修复：先按请求章节 index、URL、bookUrl 校验批量返回的缺章并按 index 去重；逐章执行普通兜底，仅 `EngineResult.Success` 才保留预留。Failure、异常或协程取消时，在 finally 中释放尚未成功兜底的 index；完整批量缺章的会话级 circuit breaker 保持不变。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定缺章身份校验/去重、成功兜底保留预留及未成功兜底释放预留。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PARTIAL-BATCH FALLBACK RESERVATION LIFECYCLE FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 441｜第五项 — 无可用批量规则时停止重复预取探测

- 日期：2026-12-22；承接记录 440；起始 main HEAD：d96dd0ab2ec1fce3df12ba87c1efe7b3ee4c4bfc；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：记录 440 将成功但全量缺章的响应视为当前书源没有可用批量结果，并保留本批次预留，避免同一批重复请求；但阅读器后续翻章会产生新的 index，仍会对每个新窗口再次调用同一无效批量入口，形成逐章重复探测。
- 修复：当批量调用成功但返回全部候选章节均未保存时，设置当前阅读会话级的 `batchPrefetchUnsupported`；后续不再调批量接口，仍保留正常单章前台加载。部分缺章和全部保存的成功结果不触发该禁用标记；批量请求失败仍按记录 440 释放预留，允许后续重试。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定全量缺章时设置会话禁用标记、后续预取入口受该标记阻止，以及 executor 拒绝路径存在预留回收。
- 验证边界：回归源码未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNSUPPORTED-BATCH SESSION CIRCUIT BREAKER + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 440｜第五项 — 修复阅读器滚动批量预取的候选预留丢失

- 日期：2026-12-22；承接记录 439；起始 main HEAD：0e8f896618f09dcdbb262577819d3b73e4dcd7d3；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器每次成功加载章节后，会继续预取后续最多 8 章。原实现先把候选 index 写入 scheduled 集合，再判断候选是否达到 2 章；当上一批 8 章已经预留，向前翻一章时通常只剩一个新尾章，该尾章被提前标记后又因不足 2 章退出，下一次翻章便永久跳过它。批量调用失败或 executor 拒绝时，已预留 index 也不会释放，导致后续无法重试。
- 修复：在同一集合锁内先排除已预留章节，再选取最多 8 个新候选；不足 2 章时不登记任何 index，使尾章可与下一章组成后续批次。只有成功预留后才入队；批量返回失败/任务异常或 executor 拒绝时释放预留，成功批量结果（包括书源不支持批量时的全量缺章结果）保留完成标记，避免重复请求。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定先过滤已预留章节、最小批量阈值不污染集合、失败/拒绝释放预留及既有缺章兜底。源码已补，未运行。
- 边界：不改变每批最多 8 章、批量返回缺章语义、单章兜底身份校验、书源规则执行顺序、阅读器 UI 或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ROLLING BATCH PREFETCH RESERVATION FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 439｜第五项 — Legado 批量正文接入阅读器缓存读取链

- 日期：2026-12-22；承接记录 438；起始 main HEAD：948b4de81a4b57c2b35c0c5211d157a469b0aad1；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已确认断链：`WebBook/BookContent → BatchContentContext → BookHelp.saveContent` 将批量正文持久化到 Legado 书籍目录；坏坏猫阅读器通过 `SourceChapterContentService → ChapterContentCache → FileChapterContentCache` 读取另一套缓存。此前两者没有消费桥接。
- 修复：`BookHelp.contentLastModified(book, chapter)` 在当前缓存 fence 下读取正文文件的实际修改时间；`FileChapterContentCache.get` 同时检查 Legado 持久化 Book/BookChapter 身份，按 sourceId、bookUrl、chapterUrl 匹配并读取 BookHelp 正文。由于当前缓存接口只传 chapterUrl，而 Legado 目录允许多个章节共用 URL，重复 URL 时整个 URL 缓存读取 fail-closed（包括普通文件缓存），唯一匹配的非卷章节才允许接入批量正文（`singleOrNull`），避免把任一章节缓存误认成另一章。仅当 Legado 正文文件比阅读器文件缓存的提交时间更新时，才把它作为 rawContent 返回，让既有 `SourceChapterContentService.cachedResult()` 继续走原有 `BookContentProcessor`，保留当前规则处理与图片锚点重建路径。旧的 Legado 缓存不会覆盖较新的阅读器缓存；没有唯一 Legado 正文时保留原文件缓存与网络兜底。
- 阅读器生产调用：`SourceChapterActivity` 在目录就绪及成功翻章后异步预取后续最多 8 个非卷章节，调用 `engine.batchChapterContent`；只对部分成功后返回的缺章执行单章兜底。全量缺章视为无可用批量结果，不额外触发多章普通网络请求。已接通真实 reader → engine → Legado batch processor → BookHelp persistence → FileChapterContentCache read-through → ContentProcessor 展示链。
- 回归源码：新增 `LegadoBatchContentReaderCacheContractTest` 与 `SourceBookActivityBatchPrefetchContractTest`，覆盖缓存桥接、身份/歧义保护、时间比较、批量预取调用及部分缺章兜底。未运行。
- 边界：没有改变批量书源规则、token 生命周期、持久化写入所有权、阅读器 UI、单章请求行为、缓存格式或 TTL；未引入第二份 DAO/缓存目录。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH-TO-READER CACHE READ BRIDGE IMPLEMENTED; REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 438｜第五项 — 兜底章节与 Rhino 可变对象引用隔离

- 日期：2026-12-22；承接记录 437；起始 main HEAD：502a15c381e17f0a71d2d49c62ac364374688d8b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：普通源 `BookContent.analyzeContentBatch()` 与 JS 源 `JsSourceBook.getContentBatchAwait()` 都在 `finally` 中关闭批次上下文，随后调用 `missingChapters()` 返回单章兜底列表。批次章节对象同时暴露给 Rhino/JS；关闭上下文只阻止迟到的缓存回调，不会冻结已暴露的 `BookChapter` 引用。原实现虽然先恢复 `bookUrl/index`，但仍把原对象引用交给调用方；迟到异步回调仍可能在返回后修改身份字段或标题，进而污染 `LegadoBookContentProcessor` 的缺章索引映射及后续单章重试参数。
- 修复：继续恢复 DAO-backed 原对象的稳定 `bookUrl/index`，但 `missingChapters()` 现在按身份快照生成浅拷贝，并在拷贝时强制写入稳定身份字段。返回给单章兜底的对象不再与 Rhino 可见的原对象共享引用；其他章节元数据按收集时的值保留。
- 回归源码：新增 `missing chapter fallback is detached from late Rhino mutations`，覆盖关闭上下文、原对象身份字段已被污染、收集兜底后迟到回调再次修改原对象的场景；断言兜底对象引用独立且 bookUrl/index/title 不受后续修改影响。回归源码已补，未运行。
- 边界：仅浅拷贝兜底章节，不深拷贝章节内部数据；不改变批量书源函数签名、token 版本/所有权、缓存 owner、普通单章处理规则或 pinned 上游语义。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：DETACHED FALLBACK CHAPTER SNAPSHOT + LATE-MUTATION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 437｜第五项 — 固定书源可变章节对象的身份字段

- 日期：2026-12-22；承接记录 436；起始 main HEAD：58cf8f042b19e92546a5ad05683d5a329ba0c60b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：第 435 项只将 Rhino 可见 List 与内部 List 分离，但 List 元素仍是同一批 BookChapter 对象；该 pinned 数据类的 bookUrl/index 均为 var。AnalyzeRule.evalJS 将章节对象直接暴露给书源 JS。脚本修改某章 index 为另一章 index 后，原 resolveChapter 依据实时字段查找，可能把回调重绑定到错误章节；修改 bookUrl/index 也会污染 missingChapters，生产 processor 随后按返回 index 计算兜底集合，可能漏掉章节。
- 修复：在 BatchContentContext 创建时用 IdentityHashMap 按对象引用记录不可变 (bookUrl,index) 快照，并建立按快照 index 的 canonical 映射。原批次对象若身份字段被改动，对象回调和 URL 回调均 fail-closed；外部副本仅在字段与稳定身份匹配时接受。saved 状态和 token 查找使用快照 index。missingChapters 返回兜底前恢复原始 bookUrl/index，仅恢复身份字段，不改 title/url/tag 等可变元数据。 正文替换与 BookHelp 持久化使用带稳定身份字段的请求局部副本，避免身份校验后并发脚本再次修改原对象而改变缓存键。
- 回归源码：新增 mutable chapter identity fields cannot rebind batch membership，分别修改脚本可见对象的 index 和 bookUrl，断言不会解析到同批另一章或外书，且兜底列表恢复原始身份字段。源码已补，未运行。
- 边界：不深拷贝 BookChapter，不改变其非身份元数据可变语义、URL 唯一性规则、token 版本算法、缓存 owner、普通/JS 源函数签名或 pinned 上游分派。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IMMUTABLE BATCH CHAPTER IDENTITY SNAPSHOT + RHINO MUTABLE-FIELD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 436｜第五项 — 所有正文缓存入口校验章节所属书籍

- 日期：2026-12-22；承接记录 435；起始 main HEAD：2e30f4c794bce173e54d6a5aa172b00623dd49f5；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BookHelp.contentSaveKey() 以传入 Book.bookUrl + BookChapter.index 生成缓存键，但 hasContent/getContent/saveContent/saveText/delContent/contentSaveToken 与 removeSameTitle/setRemoveSameTitle 均未一致校验 BookChapter.bookUrl。外书同 index 的章节对象可被绑定到当前 Book 的缓存键，进而误读、覆盖或删除当前书籍正文/去重标记；批量入口已有身份校验，但单章 WebBook/BookHelp 公共入口仍有缺口。
- 修复：新增统一 belongsToBook(book, chapter)；读操作对错配返回 null/false，写入与删除/去重操作 fail-closed，token 创建对错配抛出 IllegalArgumentException；两个 saveContent overload 在签发 token 前拒绝错配，避免产生无效租约。保留 BookChapter 的可变标题、URL 等模型语义，不改变缓存键格式与唯一 BookHelp 写入 owner。
- 回归源码：新增 Android 回归，以同 index/URL/title 的外书章节验证 token 创建、两种 saveContent、两种 getContent、hasContent、saveText、delContent 与去重标记均不能触碰当前书缓存；原书正文及 token 仍保持有效。源码已补，未运行。
- 边界：不改变目录批量分派、token version 算法、AtomicFile 提交、DAO 更新、EventBus、UI 或本地原始数据。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-CHAPTER CACHE IDENTITY GUARD + CROSS-BOOK COLLISION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 435｜第五项 — 隔离 Rhino 暴露的章节集合与内部批次快照

- 日期：2026-12-22；承接记录 434；起始 main HEAD：4f057d4f8005fb7b101061a5735b60d875adefa8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：AnalyzeRule.evalJS() 将 batchContext.chapters 直接绑定为 Rhino 脚本的 chapters。记录 434 虽复制了构造入参，但内部成员集合仍与该公开属性共用同一个 List；脚本通过 Java List 的 clear/remove 等方法可改变上下文成员，而 chaptersByUrl 与 request token Map 已在构造时建立，造成成员、URL 解析、missing fallback 与 token 身份集合分离。
- 修复：新增私有 batchChapters 作为内部成员快照；公开 chapters 改为独立浅拷贝，继续保留 Rhino 可见的 List 形态和同一批 BookChapter 对象引用。URL 索引、对象解析、成员判断、missingChapters 全部只读取内部快照；不深拷贝 BookChapter，不改变其标题/图片等可变元数据语义。
- 回归源码：新增 rhino exposed chapter list mutation cannot alter batch membership，模拟 AnalyzeRule 绑定值被脚本调用 clear()，断言内部 missingChapters 与 resolveChapter 仍保持原批次。源码已补，未运行。
- 边界：不改变 saveTokens、ContentSaveFence、BookHelp 唯一缓存 owner、书源批量函数签名、重复 URL/index 语义或 UI；JS 源函数收到的原始 chapters 参数不变。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RHINO-VISIBLE LIST DETACHED FROM INTERNAL BATCH MEMBERSHIP + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 434｜第五项 — 批量上下文固定章节与令牌集合快照

- 日期：2026-12-22；承接记录 433；起始 main HEAD b7e32370b000576e34c6c402665b1a3907f65530；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext 构造时 chaptersByUrl 已按传入章节列表建立快照，但公开 chapters 属性仍引用调用方原始 List；savedIndexes/missingChapters/belongsToBatch 后续继续读取该可变列表。调用方若传入 MutableList 并在请求期间清空/替换元素，目录映射、章节成员校验和缺失章节结果会彼此不一致。saveTokens 同样直接保留调用方 Map，外部清空可导致 close 漏释放已取得的 request lease。
- 修复：构造时分别复制 chapters 与 saveTokens；上下文从创建到 close 始终使用同一批章节成员快照和令牌所有权快照。对外保留只读 List/Map 使用形态，不改变构造参数名或批量行为。
- 回归源码：新增可变章节列表和可变令牌 Map 的外部清空回归，断言 missingChapters/resolveChapter 仍使用原批次，close 仍释放原 token。源码已补，未运行。
- 边界：仅固定 BatchContentContext 对调用方集合的所有权；不深拷贝 Book/BookSource/BookChapter 模型，不改变章节 index 身份、重复 URL 语义或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH CHAPTER/TOKEN COLLECTION SNAPSHOTS + MUTABLE INPUT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 433｜第五项 — 关闭后的有效章节回调必须被拒绝

- 日期：2026-12-22；承接记录 432；起始 main HEAD：ef1107fa79ce574284be3e3e4c8561c221e9dc6d；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 任务类型：局部回归覆盖补齐，不预设生产代码缺陷。
- 记录 432 的关闭后回调断言使用了不属于批次的章节；即使移除 markSaved() 的 closed guard，也会因 belongsToBatch() 拒绝而通过，未独立证明有效批次成员的迟到回调被关闭状态拒绝。
- 目标：新增独立回归，使用 close 前后完全相同且属于本批次的章节；close 后调用 markSaved，断言 isSaved=false、savedCount=0、missingChapters 仍包含该章节。
- 允许修改：仅 BatchContentContextTest.kt、任务登记文件、第三类索引、quick-start、CI 摘要及完成清单。生产源码、Gradle、依赖、workflow、CI、构建/APK/设备/真实书源均不在范围内。
- 风险：测试必须让身份校验通过、仅由 closed guard 拒绝；不得把测试源码添加误报为已验证。
- 验收：回归源码静态检查通过；验证状态保持 NOT RUN，直到另行授权。
- 实现：新增独立回归 `closed batch rejects late markSaved for a valid member chapter`；close 前后使用同一有效批次章节，close 后迟到标记后断言 `isSaved=false`、`savedCount=0`、`missingChapters` 仍包含该章节。该用例让身份校验通过，单独覆盖 closed guard。
- 状态：IMPLEMENTED / SOURCE REGRESSION ADDED / NOT RUN；未运行 Gradle/JUnit/编译/第一层验证/CI。

### 第三类专属编号 432｜第五项 — 批次 saved 状态必须绑定本批章节身份

- 日期：2026-12-22；承接记录 431；起始 main HEAD f9918803e6a85b27ae53300afb36c0c5ec6e84c6；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext.resolveChapter/saveContent 已按 bookUrl + 本书内 index 解析章节；但公开 markSaved() 和 isSaved() 仅按 index 读写 savedIndexes。外书同序号或本批次不存在的章节对象可被标记为已保存，导致本批次真实章节从 missingChapters 中消失，或外来对象被误报已保存。
- 修复：新增 belongsToBatch()，要求章节 bookUrl 属于当前 Book 且 index 确实存在于本批次；markSaved 对外书/未知章节及已关闭上下文的迟到标记 fail-closed，isSaved 对非本批章节始终返回 false。保留同书 URL 刷新按 index 识别的既有语义。
- 回归源码：覆盖外书同 index、同书但不在本批次的 index、正常本批章节，以及 close 后迟到 markSaved 不得改变状态。源码已补，未运行。
- 边界：仅收紧本地 BatchContentContext 状态账本；不改变 cacheContent 回存、token 生命周期、重复 URL 判定或 pinned WebBook 规则。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH SAVED-STATE BOOK/CHAPTER IDENTITY GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 431｜第五项 — 缓存租约入口再次绑定书籍与书源身份

- 日期：2026-12-22；承接记录 430；起始 main HEAD c0af7ec920548b7738702b64fe82ae18b9040177；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 428 已在公开 WebBook.getContentBatchAwait 校验 Book.origin == BookSource.bookSourceUrl；但 BatchContentContext.withRequestTokens/createWithTokens 是实际取得 request-start token 的独立入口，允许直接调用。其原有 guard 只校验 Book/BookChapter 归属，未校验 BookSource，故绕过 WebBook 时仍可为跨书源组合取得缓存租约。
- 修复：在 createWithTokens 获取任何 token 前，对非空批次要求 BookSource.bookSourceUrl 非空且与 Book.origin 精确相等；空批次仍不获取 token，既有空批次 no-op 行为保留。与 WebBook 公共入口及生产 LegadoBookContentProcessor 的身份契约保持一致。
- 回归源码：新增三种拒绝场景：BookSource URL 不匹配、BookSource URL 为空、Book.origin 不匹配；逐项断言 tokenFactory 调用次数为 0。源码已补，未运行。
- 上游边界：pinned WebBook 仍按原普通源/JS 源分派；此处闭合的是 Badcat 生产 processor 与 WebBook 已采用的持久化 Book/source 身份边界，不改变 pinned 正文规则或批量分派语义。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/BOOKSOURCE IDENTITY GATE + THREE CASES REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 430｜第五项 — 元数据 DAO 失败不得反转正文缓存提交

- 日期：2026-12-22；承接记录 429；起始 main HEAD 75e91ed30905efe181730391e666a72216c6d49f；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已知缺口：记录 419 将正文 AtomicFile/fence 提交与附属 Room 章节元数据更新分离，并在元数据异常时记录日志；但此前没有专门注入 DAO 异常的回归，无法锁定“正文已提交、DAO 失败仍返回成功且正文可读”的契约。
- 修复：将章节元数据写入委托给 BookHelp 内部可替换的 chapterMetadataUpdater；生产默认仍调用原 Room DAO，异常仍只记录，不改变正文文件提交结果。该注入点仅用于精准回归，不改变生产数据 owner。
- 回归源码：新增 Android instrumentation 回归，注入抛错的元数据 updater，断言 saveContent 返回成功、token 仍有效且正文可读；测试源码已补，未运行。
- 边界：不改变 DAO schema、正文 AtomicFile、缓存 token/fence、SAVE_CONTENT 事件或 pinned 上游正文格式。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：METADATA DAO FAILURE INJECTION + COMMITTED BODY READBACK REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 429｜第五项 — 缓存文件名快照与读取/删除操作原子化

- 日期：2026-12-22；承接记录 428；起始 main HEAD fe48ffac50e76dda8c0cc3d61a05c1dc8e929dd8；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：BookHelp.hasContent/getContent/delContent 原先先在 fence 锁外读取 contentSaveFileName，再分别检查、读取或删除文件。并发 saveText/章节标题变更可先提交新文件名映射，旧文件仍存在时，getContent 可能读回旧正文；delContent 也可能删除旧文件而遗漏新映射指向的文件。
- 修复：ContentSaveFence.withCurrentFileName 在同一同步临界区解析映射/回退文件名并执行操作回调；hasContent、无 token getContent、delContent 均使用该入口。delContent 内部 replace 在同一 monitor 上可重入，文件删除与映射失效保持原子；移除已无调用者的裸文件名快照 helper。
- 回归源码：新增并发回归，锁定文件名选择与操作回调期间 replace 必须等待，回调结束后才发布新映射。源码已补，未运行。
- 风险与边界：避免缓存文件名更新与非 token 读/删之间出现过期快照；token-backed getContent 原有临界区不变，不改变缓存文件名、格式或唯一 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：FILENAME SNAPSHOT + READ/DELETE OPERATION ATOMICITY + CONCURRENCY REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 428｜第五项 — WebBook 批量入口绑定书源与书籍归属

- 日期：2026-12-22；承接记录 427；起始 main HEAD 242a08c8b1ea996a05e09485c477ca384d2416cb；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：LegadoBookContentProcessor 已要求持久化 Book.origin == 请求 source.id；但公开 WebBook.getContentBatchAwait 只验证章节 bookUrl 属于 Book，没有验证 Book 本身是否属于传入 BookSource。直接调用该入口可将另一书源的 Book/章节交给当前 BookSource 的正文规则执行。
- 修复：WebBook 在普通源/JS 源分派前同时要求 bookSource.bookSourceUrl 非空且 book.origin 与之完全相等；空批次仍先返回 emptyList，不改变既有 no-op 语义。错误输入 fail-closed，不获取缓存 token、不执行书源脚本。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，验证 source identity guard 位于普通/JS 分派之前。源码已补，未运行。
- 上游边界：复用当前项目 LegadoBookContentProcessor 已有的 Book.origin/source.id 精确身份契约；不改变有效书源的规则、批量分派或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-TO-SOURCE IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 427｜第五项 — 缓存租约工厂独立校验章节归属

- 日期：2026-12-22；承接记录 426；起始 main HEAD efe0d63ab8d38d16ccd641db674cfcc19e60bf66；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 426 在公开 WebBook 入口增加了章节校验，但 BatchContentContext.withRequestTokens/createWithTokens 仍是实际 request-start cache lease 获取边界；普通/JS 批量内部入口或未来调用方可绕过 WebBook，直接为外书章节取得当前 Book 的 token。
- 修复：createWithTokens 在 tokenFactory 首次调用前验证 book.bookUrl 非空，并验证每个章节均属于该书、URL 非空且不是卷标题。保留现有重复 index 的去重 lease 语义（记录 413），不在该层擅自改变上下文测试/调用契约。
- 回归源码：新增跨书章节在 tokenFactory 调用次数为 0 时被拒绝的测试；NOT RUN。
- 约束：WebBook 仍负责公开入口拒绝重复 index；BatchContentContext token factory 负责最后一道书籍归属/正文行校验，避免缓存租约被错误书籍持有。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 426｜第五项 — WebBook 公共批量入口校验书籍归属与章节身份

- 日期：2026-12-22；承接记录 425；起始 main HEAD a9ff396f22c99426d9f5c23ad44f365e85850883；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：SourceChapterContentService.loadBatch 已拒绝跨书、空 URL、卷标题和重复 index；LegadoBookContentProcessor 也核对数据库章节归属。但 pinned WebBook.getContentBatchAwait 是公开的普通/JS 共用入口，空批次 guard 之后直接按源类型分派，未独立保护调用方。直接调用该入口可将跨书章节送入 BatchContentContext 并取得当前书籍的缓存 token。
- 修复：WebBook 在源类型分派前统一拒绝空 bookUrl、bookUrl 不匹配、空章节 URL、卷标题和重复 index；空列表仍保持无操作返回。两种书源类型共用同一入口约束，异常 fail-closed，不触碰缓存 token 或脚本执行。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定空批次和身份/唯一性 guard 均先于普通/JS 分派。测试源码已补，NOT RUN。
- 上游边界：保留 pinned WebBook 普通源/JS 源分派、规则执行、批次切片和 java.cacheContent 缓存 owner；不改 SourceChapterContentService 既有校验。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PUBLIC BATCH ENTRY BOOK/CHAPTER IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 425｜第五项 — 批量回存拒绝跨书籍同序号章节对象

- 日期：2026-12-22；承接记录 424；起始分支 main；起始 HEAD 87ae8caa3edeaf43e6a287802cc155540acfc012；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：JsExtensions.cacheContent() 解包 Rhino Wrapper 后，将章节对象传入 BatchContentContext.saveContent()；resolveChapter() 原先只按 index 查找当前批次章节。不同书籍都可能有相同 index，外来/过期章节对象因此可能被误绑定到当前书籍的章节并写入错误正文。
- 修复：章节对象必须先满足 identifier.bookUrl == book.bookUrl，候选章节也必须属于当前书籍，再按本书内 index 匹配。仍不比较 URL，以保留同一本书目录刷新后 URL 变化但章节 index 身份不变的既有语义。
- 回归源码：新增跨书籍同 index 对象必须拒绝的测试；新增同书籍同 index、URL 已变化的旧快照仍解析到当前批次章节的测试。未运行。
- 允许文件：app/src/main/java/io/legado/app/model/BatchContentContext.kt、app/src/test/java/io/legado/app/model/BatchContentContextTest.kt、第三类索引/任务登记/quick-start/完成清单/CI 摘要及 docs/audits/legado-model-runtime-boundary.md。
- 风险与边界：防止批量回调跨书籍串章；不改变 URL 字符串的唯一匹配规则、同书 index 身份、批量执行、token owner 或缓存文件格式。
- 退出条件：跨书对象拒绝；同书 URL 变化仍按 index 匹配；普通 URL 歧义/重复 URL 行为不变；生产 token owner 不变。
- 验证边界：只更新源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-OWNED CHAPTER OBJECT IDENTITY GUARD + TWO REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 424｜第五项 — 批量上下文令牌释放器与 Fence 所有权一致

- 日期：2026-12-22；承接记录 423；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 423 将 `BookHelp.releaseContentSaveToken()` 收紧为只接受 BookHelp 自己的 Fence 签发令牌；但 `BatchContentContext.createWithTokens()` 的测试注入点允许测试用 tokenFactory 构造假令牌，close 与构造失败回滚却仍硬编码调用 BookHelp 全局释放器。该全局 Fence 正确拒绝外来令牌，导致测试假令牌无法按测试预期释放。
- 修复：将 token releaser 与 token factory 一并注入批量上下文；生产默认仍绑定 `BookHelp::releaseContentSaveToken`，close 和 token 获取失败回滚共用同一个释放器。测试假令牌显式提供对应的测试释放器，不再借用生产 Fence 释放外来令牌。
- 回归源码：更新重复 index 单租约关闭与部分 token 获取失败回滚两项测试，显式验证测试释放器接收已创建令牌；生产默认释放路径保持不变。测试源码已补，未运行。
- 边界：仅修正批量上下文的令牌所有权注入一致性；不改变生产缓存 owner、请求 lease 语义、批量规则或 pinned 上游正文行为。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOKEN FACTORY/RELEASER OWNERSHIP ALIGNED; TEST FIXTURES USE THEIR OWN RELEASE OWNER; NOT RUN.

### 第三类专属编号 423｜第五项 — 跨 Fence 释放与读缓存回写权限收口

- 日期：2026-12-22；承接记录 422；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：记录 420 的 `release(token)` 先把 token 的 released 标志置位，再检查当前 fence 是否拥有该 token。若错误地由另一个 fence 收到该 token，会在未移除原 owner lease 的情况下永久撤销其有效性，造成活动租约泄漏。
- 根因二：`BookHelp.readContent()` 为 EPUB 修复/本地 EPUB 物化构造未登记的同 key/version token，再调用 key/version 写入重载；这条路径绕过了记录 420 的身份门禁。该路径是读缓存维护，不是请求 lease，必须与请求写入明确分开。
- 修复：释放前先验证 token 对象身份确属当前 fence，再执行 released CAS；token-backed 读取把原始 request token 传入 readContent 并通过 token 写门禁回写；无 token 的 read-through 维护写入改走专用方法，仅在该章节没有活动请求 lease 时允许。底层 key/version 写入函数收为 private，生产调用不再存在裸 key/version token 绕过路径。
- 回归源码：新增跨 fence 释放不得撤销 owner token、重建 token 释放不得改变其自身状态、活动请求期间维护写拒绝、无活动 lease 时维护写成功四项断言；保留同 key 并发 lease 与失效回归。测试源码已补，未运行。
- 上游边界：pinned BookHelp 的 readContent 对 EPUB 修复和本地 EPUB 缓存物化使用当前缓存版本写入；本次将其映射到本地 request-token/maintenance 两种所有权入口，不改变正文内容、文件名、缓存格式或唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-FENCE RELEASE OWNERSHIP + EXPLICIT READ-THROUGH WRITE AUTHORITY CLOSED; REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 422｜第五项 — SAVE_CONTENT 安全派发不得被单个监听器中断

- 日期：2026-12-22；承接记录 421；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 416 已防止监听器异常反转正文保存结果，但原 `EventBus.post()` 在第一个监听器抛异常时立即中止遍历；后续监听器（包括阅读界面刷新订阅者）收不到 SAVE_CONTENT。
- 修复：保留原 `post()` 的既有抛错语义，新增 `postSafely()` 对每个监听器独立派发并收集异常；BookHelp 的 SAVE_CONTENT 改用安全派发，逐个记录失败且不阻断后续订阅者。
- 回归源码：新增 EventBusTest，注册一个抛异常监听器和一个成功监听器，断言失败被收集且后者仍收到事件。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：OBSERVER-ISOLATED SAVE_CONTENT FAN-OUT + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 421｜第五项 — 批量上下文引用对跨线程 Java 回调安全发布

- 日期：2026-12-22；承接记录 420；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BatchContentContext` 本身对可变状态使用锁，但两个实际 owner（`AnalyzeRule.batchContext`、`JsSourceEngine.batchContext`）的引用字段不是 volatile。JS 书源/规则允许异步或并发 Java 回调；仅锁住 context 内部状态不能保证其他线程及时看见 owner 发布的 context，也不能保证关闭时 null/closed 引用的可见性。
- 修复：两个 owner 的 batchContext 引用均改为 `@Volatile`；上下文内部状态仍由原有锁保护，不改变执行 owner 或生命周期。
- 回归源码：新增反射契约测试，锁定两个 owner 的 JVM 字段均具备 volatile 修饰。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-THREAD BATCH CONTEXT REFERENCE VISIBILITY FIXED + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 420｜第五项 — 缓存令牌释放必须绑定原始租约身份

- 日期：2026-12-22；承接记录 419；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码审计发现：`ContentSaveFence` 只按 key 维护活动请求计数；`release(token)` 仅检查 token 自身的 AtomicBoolean，未验证 token 是否由该 fence 实际签发。若调用链误重建出相同 key/version 的 token，它可能错误扣减另一个并发请求的 lease，并让未持久化状态提前回收；token-aware 的 `isCurrent/writeIfCurrent` 也只校验版本，未校验租约归属。
- 修复：由 fence 在同一同步临界区签发并登记完整 `ContentSaveToken`；按对象身份保存活动 lease。释放、当前性判断和 token 写入都必须匹配原始 token 实例。伪造/重建 token 既不能写入，也不能释放其他请求的租约；同 key 并发请求仍各自独立释放。
- 回归源码：更新 `ContentSaveFenceInstrumentedTest` 使用 fence 签发的 token；新增重建 token 不得写入/释放真实请求 lease 的回归，并保留并发 lease、失效、幂等释放与持久化映射测试。测试源码已添加，未运行。
- 阶段边界：这是第三类第 5 项的本地 token 生命周期归属修复；不改变 pinned 正文规则、批量分发、缓存文件格式或 BookHelp 唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IDENTITY-BOUND TOKEN ISSUANCE/RELEASE/WRITE GATES + FORGED-TOKEN REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 419｜第五项 — 正文文件提交不再被章节元数据更新异常反转

- 日期：2026-12-22；承接记录 418；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BookHelp.saveContent()` 在同一个 cache-fence 写入闭包中先完成 AtomicFile 正文写入，再执行 Room `updateContentMetadata()`。若后者抛异常，`writeIfCurrent` 不会提交 filename 状态，外层把整次保存返回 false；磁盘正文可能已经落盘，批量流程却把章节认定为未保存并再次兜底。
- 修复：正文文件写入仍是 cache-fence 的提交条件；章节元数据更新改为独立的 best-effort 操作，异常单独记录，不反转已提交的正文保存结果。正文写入本身失败仍按原路径返回失败。
- 回归边界：现有 BookHelp 保存/缓存 instrumented regressions继续覆盖 token、写入与事件；本次元数据异常分支没有可注入 DAO 故障的专用测试，未将其记为已测试。源码静态检查已完成，Gradle/JUnit 未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BODY FILE COMMIT DECOUPLED FROM ANCILLARY ROOM METADATA FAILURE; NO DEDICATED DAO-FAILURE TEST; NOT RUN.

### 第三类专属编号 418｜第五项 — WebBook 批量入口对空章节统一无操作返回

- 日期：2026-12-22；承接记录 417；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链复核：生产 `LegadoBookContentProcessor.processBatch()` 已在入口短路空章节；但公开的 pinned `WebBook.getContentBatchAwait()` 仍先按源类型分派。JS 实现自行短路，普通源却先调用 `getContentRule()` 并检查批量规则，导致同一空输入在普通源/JS 源表现不同，空请求可能被误报为缺少批量规则。
- 修复：WebBook 统一在源类型分派前对空章节返回 `emptyList()`，保证空批次是无网络、无令牌、无规则求值的 no-op。
- 回归源码：扩展 `LegadoBookContentProcessorContractTest`，锁定空章节 guard 存在且先于 JS/普通源分派。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BATCH NO-OP NORMALIZED AT PINNED DISPATCH BOUNDARY + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 417｜第五项 — 空正文不得创建缓存映射或发布保存事件

- 日期：2026-12-22；承接记录 416；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `BookHelp.saveContent()` 发现上游在正文为空时立即返回；当前 bool 化实现虽跳过了文件写入，却仍让 `writeIfCurrent` 提交 filename 状态并返回 true，source-aware 重载还会发布 SAVE_CONTENT。批量上下文会过滤空白正文，但单章/其他调用路径仍可能因此形成“保存成功但没有正文文件”的假映射。
- 修复：两个 saveContent 重载均在 token 获取前拒绝空字符串；不登记请求 token、不写缓存、不发布事件，保持上游空正文语义。
- 回归源码：新增空正文保存回归，断言返回 false、缓存文件/读取均为空且 SAVE_CONTENT 事件未发布。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BODY SAVE REJECTED BEFORE TOKEN ACQUISITION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 416｜第五项 — SAVE_CONTENT 监听器异常不得反转已提交的正文保存结果

- 日期：2026-12-22；承接记录 415；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：当前 `EventBus.post()` 通过 CopyOnWriteArrayList 同步调用监听器且不隔离异常；source-aware `BookHelp.saveContent()` 在正文 AtomicFile 写入和缓存 fence 状态提交成功后发布 SAVE_CONTENT。若任一监听器抛出 RuntimeException，外层 catch 会把已持久化正文误报为 false，批量上下文因此不标记 savedIndexes，随后把已保存章节再次交给单章兜底。
- 修复：SAVE_CONTENT 事件发布单独捕获并记录监听器异常；返回值继续反映正文持久化是否成功，不再把观察者失败伪装成缓存写入失败。没有改变事件载荷、发布时机或缓存唯一 owner。
- 回归源码：新增批量上下文场景，故意注册抛异常的 SAVE_CONTENT 监听器，断言 saveContent 仍成功、章节被标记已保存且缓存正文可读取。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED SAVE RESULT DECOUPLED FROM OBSERVER FAILURE + BATCH REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 415｜第五项 — JS 批量运行配置源身份二次校验

- 日期：2026-12-22；承接记录 414；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：生产批量处理器先验证持久化 BookSource JSON 的 source id，再对 JS 源执行 JsSourceConfig.extract(mainJs) 重建批量运行配置；该提取器返回的是另一份 BookSource 对象。若 mainJs 内 config.bookSourceUrl 与已持久化 source id 不一致，处理器此前仍会把这份身份不同的配置交给 WebBook/JS runtime，造成跨源请求上下文与限流身份偏移。
- 修复：在 JS 配置提取后、批量能力判断和 WebBook 分发前，再校验 executionSource.getKey() 与当前 source.id 一致；不一致时以 INVALID_SOURCE fail-closed，不启动批量规则。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定 JS 运行配置重建后必须进行 source identity 二次校验。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REBUILT JS CONFIG SOURCE IDENTITY REVALIDATION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 414｜第五项 — 释放后的缓存令牌失权与旧版本读取隔离

- 日期：2026-12-22；承接记录 413；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：412 虽然释放活动请求计数，但已释放的 ContentSaveToken 仍可通过原版本号调用 BookHelp.saveContent；此外 token 读取路径只检查 key/folder，没有在缓存读取临界区验证 token 版本，旧请求可能读到缓存清理/失效后由新请求写入的正文。
- 修复：ContentSaveFence 增加 token-aware write gate 与 isCurrent 检查；released token 无法再写入或被认定为当前请求。BookHelp 的 token 读取在同一 exclusive 临界区验证租约状态与版本，再读取对应缓存，避免失效后旧 token 读到新版本正文。普通无 token 缓存读取保持原语义。
- 回归源码：新增已释放 token 不可读/不可写，以及旧 token 不可读取新租约写入内容的 Android 集成回归。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RELEASED TOKEN AUTHORITY REVOKED + STALE TOKEN READ ISOLATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 413｜第五项 — 批次请求令牌创建去重与异常回滚

- 日期：2026-12-22；承接记录 412；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：普通源与 JS 源批量入口均通过章节 index 映射创建令牌。若批次章节含重复 index，后创建的 token 会覆盖先创建的 token，但两个都已登记为活动请求，覆盖的 token 永远不会进入 BatchContentContext.close()；若映射构建或上下文初始化中途抛异常，已创建 token 也会因 finally 尚未建立而泄漏。
- 修复：BatchContentContext.withRequestTokens() 按上下文既有章节身份规则（BookChapter.index）每个 index 只创建一个令牌；工厂将令牌获取与上下文构造放入同一异常回滚范围，任一步失败均释放此前创建的所有令牌。普通源与 JS 源统一改走该工厂，保持唯一缓存写入 owner 与原有批量规则语义。
- 回归源码：新增重复 index 只创建/释放一个令牌、令牌获取中途失败释放已创建令牌的单元测试；新增同一 ContentSaveKey 两个并发请求分别释放、首个释放不得回收另一个活动请求状态的门禁测试。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH TOKEN ACQUISITION DEDUP + EXCEPTION ROLLBACK + SHARED-KEY LEASE REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 412｜第五项 — 请求令牌租约释放与未持久化状态回收

- 日期：2026-12-22；承接记录 411；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：411 将每个章节的请求开始 token 登记进进程级 `ContentSaveFence.states`，但请求结束后没有释放登记；单章缓存命中/空规则/卷标题提前返回、批量初始化或限流/脚本异常都会留下未持久化状态。JS 批量入口的日志也位于 finally 保护范围之外。
- 修复：`ContentSaveToken` 增加原子幂等释放标记，`ContentSaveFence` 以 key 计数活动请求；单章 `WebBook.getContentAwait` 在完整 try/finally 释放，普通与 JS 批次由 `BatchContentContext.close` 释放。普通/JS 批次将日志、规则初始化和限流等待纳入 close 保护。自动创建 token 的 `BookHelp.saveContent` 重载也在 finally 释放；显式传入的 token 仍由调用方所有。
- 回收规则：无活动请求且无持久化文件名的状态立即移除；成功写入的文件名映射保留以兼容章节改名/缓存读取；清空缓存时清除失效文件名，删除单章时不保留已删除文件名。目录迁移继续保留有效映射。
- 回归源码：新增幂等释放、未写入状态回收、成功持久化映射保留测试；更新 BookHelp 集成测试的 token 所有权清理。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST TOKEN LEASE RELEASE + UNPERSISTED STATE PRUNING + SINGLE/ORDINARY-BATCH/JS-BATCH FINALLY CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 411｜第五项 — 请求开始缓存令牌登记与失效/目录变更原子化

- 日期：2026-12-22；承接记录 410；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：记录 1432 的 first-write 状态物化只覆盖已经成功写入的章节；批次/单章请求开始时取得的 token 仅读取默认 state，没有登记 key。若请求取得 token 后、首次写入前执行删章或清缓存，失效表看不到该 key，旧回调仍可能写入。另有清缓存/迁移时先失效、再在锁外删除/移动目录的窗口；只读缓存查询也不应登记请求 key。带 `BookSource` 的保存重载还忽略了 source 并漏发 pinned `SAVE_CONTENT` 事件。
- 修复：新增 `ContentSaveFence.register()`，`contentSaveToken()` 在请求开始登记 key；只读 `readContent()` 通过非登记的 state 快照取版本。全局/单书 `clearCache` 与 `updateCacheFolder` 将失效和文件系统删除/移动包在同一 `exclusive` 临界区，阻止新 token 在中间窗口注册。source-aware `saveContent(bookSource,...)` 仅在写入被 fence 接受后发布 `EventBus.SAVE_CONTENT`，并保留上游异常记录/失败返回语义。
- 回归源码：扩展 `ContentSaveFenceInstrumentedTest` 覆盖首次写入前的单书/全局失效与 exclusive 并发登记；扩展 `BookHelpInstrumentedTest` 覆盖首次写入前清缓存拒写、只读 miss 不注册、成功保存才发布事件，以及旧 token 不重复发布。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST-START TOKEN REGISTRATION + ATOMIC CACHE INVALIDATION/MOVE + PINNED SAVE_CONTENT EVENT; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 410｜第五项 — 接通批量正文执行入口与缓存 token 持久化

- 日期：2026-12-22；承接第三类第四项记录 409；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `WebBook.getContentBatchAwait()`、普通源 `BookContent.analyzeContentBatch()`、JS 源 `JsSourceBook.getContentBatchAwait()` 与 `BatchContentContext` 已有实现，但当前引擎没有批量正文调用入口，生产 `LegadoBookContentProcessor` 也没有把持久化 Book/BookChapter 接入该调用链；批量规则和 token 持久化因此无法从统一引擎服务被调用。
- 修复：增加向后兼容的 `ReadingEngine.batchChapterContent()`，经 `SourceReadingEngine → SourceChapterContentService → BookContentProcessor.processBatch()` 到达生产处理器；处理器核对真实 Room Book/BookChapter 与原始 BookSource JSON，按 pinned `supportContentBatch()/contentBatchSize()` 分批调用 `WebBook.getContentBatchAwait()`，并仅返回未回存章节供普通单章流程兜底。JS 源先通过 pinned `JsSourceConfig` 解析 `config.maxBatchSize`，避免从原始导出 JSON 漏判 JS 批量配置。
- 持久化与生命周期：继续使用 pinned `BatchContentContext` 在批次开始时快照每章 `ContentSaveToken`，由既有 `BookHelp` 唯一写入正文缓存；删除/替换后的旧批次回调不能覆盖新内容。普通源与 JS 源的批次取消检查、限流预约均移入 `try/finally`，确保限流等待期间取消也会关闭批次上下文。
- 回归源码：新增 `SourceReadingEngineBatchContentTest`；扩展 `BatchContentContextTest`、`BookHelpInstrumentedTest` 与 `LegadoBookContentProcessorContractTest`。源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH ENGINE ENTRY + PINNED WEBBOOK DISPATCH + REQUEST-START CACHE TOKEN/PERSISTENCE + CANCELLATION-SAFE CONTEXT CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 409｜第四项 — 恢复指定章节时清除并发排队的默认首章请求

- 日期：2026-12-22；承接记录 408；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：恢复目标章节的详情页目录加载期间，用户仍可点击“开始阅读”并设置 `pendingStartReading`；目录完成后指定章节优先打开，但若不清理该标志，后续目录重绘可能再触发一次默认首章打开。
- 修复：消费恢复目标 URL 时同步清除 `pendingStartReading`，确保指定历史/书签章节与排队的默认首章请求互斥。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复目标分支清除默认首章排队状态。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET/QUEUED START MUTUAL EXCLUSION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 408｜第四项 — 将目录恢复提示放回 Android 主线程

- 日期：2026-12-22；承接记录 407；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 的目录缺失恢复分支在 worker/coroutine 线程直接写入 Activity 状态栏，再通过 Handler 启动详情页；这是 Android View 线程违规。
- 修复：恢复提示与跳转统一放入主线程 Handler 回调，并保留 Activity generation/生命周期检查；DAO 与网络任务仍在后台执行。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复分支先进入 mainHandler，再更新状态栏。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ANDROID MAIN-THREAD RECOVERY UI PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 407｜第四项 — 保留章节恢复目标直到目录快照提交并消费

- 日期：2026-12-22；承接记录 406；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 新增的恢复目标 URL 在详情页 onCreate 时就从 Intent 移除；若目录加载期间发生 Activity 重建或进程恢复，尚未消费的目标章节会丢失，恢复后只能打开默认首章。
- 修复：目标 URL 保留在 Intent 与 Activity 状态中，直到 `showChapters()` 收到已持久化目录并尝试打开目标章节时才移除；目录失败/Activity 重建前不会提前丢弃恢复目标。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Intent extra 的移除发生在目录结果消费之后。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET LIFETIME FIX + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 406｜第四项 — 章节记录缺失时重新走详情与目录持久化流程

- 日期：2026-12-22；承接记录 405；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书架删除、历史/书签仍保留时，或旧目录记录不完整时，阅读器会尝试从实时 TOC 临时构造 BookChapter 并直接调用正文处理器；生产 BookContentProcessor 依赖 Room 中真实 Book 与 BookChapter，临时对象无法满足持久化上下文，导致历史/书签入口失效。
- 修复：阅读器先确认同源 Book 与目标非卷 BookChapter 都存在；任一缺失时转回 SourceBookActivity，复用详情→完整目录→原子持久化链。通过新的目标章节 Intent extra，在目录成功提交后自动打开原目标章节；若该章节已从新目录移除，则回退到首个真实章节并提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定缺失记录时必须先回到详情/目录持久化流程，禁止在记录缺失时直接请求正文；并锁定恢复后自动打开目标章节。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：MISSING CHAPTER CATALOG REHYDRATION VIA DETAIL-TOC PERSISTENCE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 405｜第四项 — 修正目录回退结果解包与失败原因传递

- 日期：2026-12-22；承接记录 404；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 400 将阅读器目录任务结果扩展为“有效目录结果 + 刷新失败原因”二元组后，正文目标章节缺失分支仍按旧的单一 EngineResult 读取；这会丢失网络刷新失败的真实原因，并使回退结果类型处理不一致。
- 修复：目标章节缺失分支与正常导航合并分支统一解包目录结果及刷新失败原因；优先显示目录解析错误，其次显示刷新错误，最后才使用章节未找到提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定二元组解包并禁止旧单结果读取。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOC FALLBACK RESULT/ERROR PROPAGATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 404｜第四项 — 将目录卷标题排除在正文阅读与前后章导航之外

- 日期：2026-12-22；承接记录 403；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：TOC 按 Legado 模型保留 `isVolume` 卷标题，但详情页把所有目录行都做成可点击章节、开始阅读也直接取首项；正文服务又明确拒绝卷标题作为真实章节，导致卷标题可能成为首章/导航目标并触发正文加载失败。
- 修复：目录仍保留卷标题作为不可点击分组行；开始阅读与继续阅读只选择非卷章节；阅读器加载持久化/刷新目录时过滤卷标题，前后章与朗读章节列表只接收真实章节；`openChapter` 对卷标题 fail-closed。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定卷标题保留展示但不进入点击、首章选择和阅读器导航。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VOLUME-HEADING READER-NAVIGATION GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 403｜第四项 — 避免恢复已从新目录移除的上次阅读章节

- 日期：2026-12-22；承接记录 402；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书源刷新目录后可能删除旧章节；详情页仍会无条件展示“继续上次阅读”，开始阅读入口也只判断进度 URL 是否非空。旧 URL 已不在新 BookChapter 快照中时，阅读器无法从当前目录恢复真实章节，正文处理还可能因章节记录已删除而失败。
- 修复：仅当保存的章节 URL 仍存在于当前完整目录时展示/恢复继续阅读；若进度指向已移除章节，清理该书的失效章节进度并从当前目录首章打开，同时提示用户。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定继续阅读按钮和进度恢复都必须匹配当前目录，失效进度被清理。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：STALE SAVED-CHAPTER PROGRESS GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 402｜第四项 — 修复目录加载期间“开始阅读”排队入口被禁用

- 日期：2026-12-22；承接记录 401；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`beginReadingOrQueue()` 已实现目录未完成时记录 `pendingStartReading`、目录持久化展示后自动打开首章，但 `loadBook()` 同时将开始阅读按钮设为 disabled，用户无法触发排队分支。
- 修复：目录加载期间保持按钮可点击；点击时继续由既有队列等待完整目录和 Book/BookChapter 持久化完成，再打开首章。失败/重试状态仍由原有结果分支管理。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定加载期间按钮保持 enabled 且目录成功后消费 pendingStartReading。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：QUEUED START-READING ENTRY RESTORED + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 401｜第四项 — 已持久化章节不再等待目录刷新后才加载正文

- 日期：2026-12-22；承接记录 400；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 虽已从 Room 读取真实 BookChapter，但随后无条件等待并发目录刷新任务，再调用 `chapterContent()`；这使“先显示已保存章节正文、目录导航稍后补齐”的设计无法成立，慢书源/离线时会让可用缓存正文一起等待目录请求。
- 修复：仅当本地没有目标 BookChapter 时才等待 TOC 结果来解析章节；已有持久化章节时立即加载正文，目录刷新仍并发进行，并在正文首次渲染后补齐导航列表。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 persisted-chapter 分支先于 TOC await，并保留正文加载路径。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED CHAPTER EARLY-CONTENT LOAD PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 400｜第四项 — 阅读器目录刷新失败时回退到已持久化目录

- 日期：2026-12-22；承接记录 399；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 原先只从 Room 读取当前章节，随后必须重新请求书源目录才能构建前后章导航；当当前正文可从已保存章节加载、但目录刷新遇到网络失败时，导航列表退化为单章，上一章/下一章功能不可用。
- 修复：读取同源 Book 下完整持久化 BookChapter 快照，按 index 恢复顺序；目录刷新失败且本地快照非空时，以快照恢复导航，并在阅读状态提示已回退本地目录。刷新成功仍优先使用新目录；没有有效快照时保持原失败语义。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Room 全目录读取、刷新失败回退及状态提示。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED TOC NAVIGATION FALLBACK PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 399｜第四项 — 倒序目录偏好保留增量加载契约

- 日期：2026-12-22；承接记录 398；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 398 的三参数 `chapters()` 实现直接组合 detailService 与 tocService，绕开 `chaptersIncrementalWithFallback` 的既有生产入口；调用该重载时会丢失增量目录回调，且产生第二条详情到目录实现路径。
- 修复：将倒序偏好版本的 `chaptersIncrementalWithFallback` 加入接口兼容重载；SourceReadingEngine 的 `chapters(reverseBookToc)` 委托该增量入口，并由统一实现执行详情加载、目录加载、排序和 `onChapters` 回调。旧签名继续保留。
- 回归源码：新增两页/两章夹具，断言倒序结果、增量回调和 detail→TOC 请求顺序。
- 验证边界：源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 状态：REVERSE-TOC PREFERENCE REUSES INCREMENTAL DETAIL-TOC PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 398｜第四项 — 阅读器目录入口沿用 Book.reverseToc

- 日期：2026-12-22；承接记录 397；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：记录 397 已把详情页目录入口接入已持久化 Book 的 `ReadConfig.reverseToc`，但 `SourceChapterActivity.loadInitial()` 仍调用两参数 `engine.chapters(sourceId, bookUrl)`，默认目录方向可能与详情页/用户偏好不一致，影响阅读器目录导航及前后章顺序。
- 修复：ReadingEngine 增加三参数兼容重载，旧两参数 API 保留；SourceReadingEngine 将旧入口委托为默认正序，将新入口的偏好传入同一个 SourceTocService；SourceChapterActivity 在读取同源持久化 Book 后快照 `getReverseToc()`，并把值传给目录加载，复用该 Book 快照读取章节记录，避免重复 DAO 查询。
- 回归源码：新增 SourceReadingEngine 集成测试，使用两章 TOC 断言 reverseBookToc=true 后顺序反转；新增 Android Activity 契约测试，锁定同源 Book 偏好先读取、后传给 engine。
- 分类：主归属第三类第 4 项（引擎目录排序契约）；第二类仅消费该契约，不新增阅读器分页/排版行为。
- 验证边界：源码及回归已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：READER TOC ENTRY WIRED TO ENGINE BOOK PREFERENCE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 397｜第四项 — 对齐 Legado 双重目录排序与 Book.reverseToc

- 日期：2026-12-22；承接记录 396；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约：固定版 `BookChapterList.normalizeChapterOrder(chapters, reverseSourceOrder, reverseBookToc)` 先按 `chapterList` 的 `-` 前缀决定是否反转书源原始顺序，再按 `Book.readConfig.reverseToc` 决定最终目录方向；两者是独立开关，默认 `reverseToc=false`。
- 缺口：引擎目录服务只保留书源前缀标志，未把已持久化 Book 的 `ReadConfig.reverseToc` 传入；当用户启用倒序目录时，搜索→详情→目录链仍返回错误顺序，且可能提前发布尚未按最终偏好排序的分页片段。
- 修复：ReadingEngine 增加向后兼容的 `reverseBookToc=false` 参数；SourceBookActivity 在目录请求前读取同书源已持久化 Book 配置并传递；SourceReadingEngine 转发给 SourceTocService。服务按固定上游两步排序、URL 去重后重编号；任一排序开关要求反转时不发布错误顺序的中间目录，最终排序完成后统一回调。
- 回归源码：服务测试覆盖书源前缀有/无与 `reverseBookToc` 开/关的四种组合；Activity 契约测试锁定读取既有 Book 配置并在目录请求前传入。
- 验证边界：新增/更新生产源码和回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION ORDERING PARITY PATCH + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 396｜第四项 — 目录分页并发数接入 Legado 全局配置

- 日期：2026-12-22；承接记录 395；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList.analyzeChapterList()` 的多链接目录分支通过 `mapAsync(AppConfig.threadCount)` 调度；`FlowExtensions.mapAsync` 有界并发且按输入发射顺序收集结果。
- 缺口：`SourceTocService` 已有有界 semaphore 和稳定顺序合并，但 Android 生产组合根没有传入 `AppConfig.threadCount`，导致目录服务使用默认 4，与固定上游配置及正文服务不一致。
- 修复：`BadcatReadingEngineFactory` 显式注入 `AppConfig.threadCount.coerceAtLeast(1)`；保留服务构造器默认值以兼容平台中立调用方。新增生产组合根契约回归，锁定目录并发配置来源。
- 验证边界：只增加生产源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION CONCURRENCY CONFIGURATION WIRED + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 395｜第四项 — 多链接目录分支按上游并发调度

- 日期：2026-12-22；承接记录 394；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList` 对多个 nextTocUrl 使用 `mapAsync(AppConfig.threadCount)` 并发请求；每个分支解析时传入 `getNextUrl=false`，并按原 URL 列表顺序合并章节。
- 修复：`SourceTocService` 以有界 semaphore 并发抓取多链接目录分支，保留输入顺序合并；请求 URL 预先登记防止分支互相重定向成环，所有分支响应完成后统一检查最终重定向身份；单链接仍按顺序递归分页。
- 回归源码：更新服务测试，断言所有分支均被请求、分支页 nextTocUrl 不递归；源码未运行。
- 状态：BOUNDED CONCURRENT TOC BRANCH FETCH + ORDERED MERGE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 394｜第四项 — 对齐 nextTocUrl 多链接目录分页与分支页语义

- 日期：2026-12-22；承接记录 393；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookChapterList.analyzeChapterList()` 通过 `AnalyzeRule.getStringList(nextTocUrl, isUrl = true)` 保留所有下一页 URL；返回多个 URL 时将它们作为独立分支解析，并以 `getNextUrl=false` 禁止分支页继续递归提取下一页。
- 修复：同步与脚本目录解析统一保留多 URL 列表，按最终响应 URL 解析、去空去重；`SourceTocService` 将多 URL 识别为独立分支，分支页关闭 nextTocUrl 提取，单 URL 链式分页行为保持不变。
- 回归源码：新增解析器多链接提取测试及服务级分支页不递归测试；源码已登记，未运行。
- 状态：PRODUCTION MULTI-URL TOC BRANCH SEMANTICS + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 393｜第四项 — 多链接正文分页的网络失败缓存回退一致性

- 日期：2026-12-22；承接记录 392；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：单链接正文分页在任一后续 HTTP 请求失败时会回退到已有章节缓存；记录 392 新增的多链接并发分支对 HTTP 非 2xx/NETWORK 失败却直接返回错误，导致相同章节在单链接与多链接分页模式下缓存降级行为不一致。
- 修复：多链接分支收集并发结果后，对 NETWORK 失败复用同一 `cachedResult()` 回退路径；规则解析、URL 循环等非网络失败仍保持 fail-fast，不以旧缓存掩盖规则错误。
- 回归源码：新增过期缓存、首页面成功、并发分支中一个返回 HTTP 503 的回退测试，并增加重定向循环不回退的 fail-fast 回归。未运行测试/编译。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。验证记录未写入总清单。
- 状态：PRODUCTION CACHE-FALLBACK PARITY PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 392｜第四项 — 保留 nextContentUrl 多链接正文页

- 日期：2026-12-22；承接记录 391；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookContent.analyzeContent()` 对 `nextContentUrl` 使用 `AnalyzeRule.getStringList(..., isUrl = true)`。返回一个 URL 时顺序翻页；返回多个 URL 时并发请求每个页面，并在这些分支页禁用再次提取下一页链接。当前解析器只保留单个标量 URL，导致多链接正文规则丢页。
- 修复：`ChapterContent` 增加向后兼容的 `nextPageUrls`；同步与脚本解析路径保留完整 URL 列表，并让旧 `nextPageUrl` 继续指向首个链接。正文服务对单链接保持原有递归分页；多链接按原列表顺序并发抓取、逐页解析且不递归跟随分支页链接。统一应用 20 页上限、请求/重定向 URL 循环检查，并按最终合并顺序累计正文与图片 UTF-16 偏移。
- 回归源码：新增解析器多链接列表测试及服务端到端多页抓取/顺序合并测试。测试源码已添加，未执行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK 或原始数据。不得将源码回归标记为已验证。
- 状态：PRODUCTION MULTI-URL CONTENT PAGINATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 391｜第四项 — 对齐 BookInfo 可选元数据字段异常容错

- 日期：2026-12-21；承接记录 390；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@41a6e04d8a5e49a0bba9612057812e2ff0c194d2`。
- 上游差异：固定版 `BookInfo.analyzeBookInfo()` 对 kind、wordCount、lastChapter、intro、coverUrl 的字段解析分别 try/catch，单个可选字段失败后继续提取其余元数据；name、author 与 tocUrl 不在这些容错分支内。当前 `CssBookInfoParser` 却在任意字段失败时终止整次详情解析。
- 修复：`parseWithScripts` 与同步 CSS 解析路径均按上游边界容忍可选元数据字段失败；除 `EngineResult.Failure` 外，也捕获可选字段抛出的普通异常；`CancellationException` 仍原样传播，name/author/tocUrl 的普通失败不被吞掉。封面 URL 解析失败按上游可选封面行为忽略，目录 URL 解析失败仍返回错误。
- 追加上游差异：固定版 `BookInfo` 在 tocUrl 规则缺失/空值时将 tocUrl 回退为 `baseUrl`；同步与脚本解析路径现均回退到 `response.finalUrl`。
- 回归源码：覆盖可选 kind 返回失败与抛异常后继续解析、取消异常传播、缺失 tocUrl 在同步/脚本路径回退最终响应 URL。
- 上游取消边界补齐：固定版每个可选字段 catch 后立即 `ensureActive()`；脚本解析路径现对普通异常和 `EngineResult.Failure` 都在吞掉可选字段错误前检查父 Job，避免最后一个可选字段失败时吞掉并发取消。新增“父 Job 已取消 + 可选字段抛普通异常”回归。
- 第一层验证（run #539，commit `58600c73458d3c1799a39bb3834564b3526bcd0c`）：integration-contract 测试通过；固定 Rhino artifact 恢复与哈希校验通过；Room KSP/schema 导出通过（数据库版本 11）。app JVM 单元测试仍在 `compileDebugKotlin` 阶段失败（350 条 Kotlin 编译错误，涉及既有 Android UI/Reader、XPath、Room facade、Rhino host 与资源依赖）；Android Room instrumentation 编译/运行因此跳过。第一层尚未闭合，未进入 8 大类完整验收、APK、设备或真实书源验收。
- 第一层构建依赖闭环：清理 Android values 资源重复定义，恢复 pinned `RefreshProgressBar` styleable；补回 `BaseRssArticle` RSS 规则变量桥接及 Android instrumentation 回归；将 app namespace 对齐上游 `io.legado.app`、启用 DataBinding、恢复 `EmptyFileException`/`Throwable.asIOException`。CI 的 schema 检查路径从过期 `1.json` 校正为当前数据库版本 `11.json`，未增加验证步骤。
- 状态：PRODUCTION PARITY PATCH + CONTRACT TESTS PASS; FIRST-LAYER APP COMPILE BLOCKED BY BROADER APP SOURCE/DEPENDENCY GAPS.

### 第三类专属编号 390｜第四项 — 复用 direct-detail 响应作为首个目录页

- 日期：2026-12-21；承接记录 389；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；实现提交 `92199939cee433e797c055ec4baaec025cdd028f`，回调签名兼容性复核提交 `dfa2e97ab377b9ec43aa8e358d70c86599f33c36`。
- 上游差异：固定版 `BookList.getInfoItem()` 将详情响应写入临时 `SearchBook.infoHtml`；`BookInfo.analyzeBookInfo()` 在 `tocUrl == baseUrl` 时将同一 body 写入 `Book.tocHtml`。此前 direct-detail 已复用元数据，但没有把原响应交给目录服务，导致详情页和目录页相同的来源重复请求。
- 修复：增加平台中立的一次性 `InitialTocResponseStore` 契约；搜索解析 direct-detail 时，仅当有效 `tocUrl` 与最终响应 URL 相同时缓存响应并把不透明令牌放入候选。详情 Activity 只传令牌；app-private 文件缓存限制正文 512 KiB、URL 64 KiB、Content-Type 4 KiB、TTL 5 分钟、最多 32 项，原子临时文件写入并校验 URL/长度；保留原 Content-Type，不伪造已经无法还原的原始 bodyBytes。TOC 首页面优先消费缓存；缓存缺失、过期、超限或 URL 不匹配时正常 HTTP 回退，后续目录分页仍走原请求链。
- 回归源码：增加搜索服务测试锁定同 URL direct-detail 响应的缓存令牌生成与原始 body 保留；增加 TOC 首页面零重复请求测试；扩展 Android handoff contract，锁定令牌经搜索结果、Activity 状态保存/恢复、Intent 到详情页及 TOC 调用链。
- 验证边界：源码与回归测试已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 兼容性复核：令牌参数置于 suspend 回调参数之前，保留 Kotlin trailing-lambda 调用形式；实现覆盖方法继承接口默认值，不重复声明默认参数。
- 状态：PRODUCTION RESPONSE-REUSE PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 388｜第四项 — 复用 direct-detail 搜索响应并闭合详情到目录调用链

- 日期：2026-12-21；承接记录 387；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@44d34013f874c4ca490688294291483aeb8a2b71`。
- 根因：记录 383 已在最终搜索响应 URL 命中 `bookUrlPattern` 时解析 BookInfo，但 `BookCandidate` 未标记该结果来自详情页；`SourceBookActivity` 随后仍调用 `bookDetailWithFallback`，对同一 `bookUrl` 再发一次 HTTP 请求。记录 386 的统一链路测试也把这次重复请求固化成预期。它偏离 pinned `BookList` 将同一响应详情数据保留并供后续详情流程复用的语义，并制造无必要的第二次网络失败窗口。
- 修复：`BookCandidate.isDirectDetail` 标记直接详情响应；新增 `ReadingEngine.bookDetailFromSearchResult`，生产 `SourceReadingEngine` 对直接详情候选复用搜索阶段已解析的完整 BookDetail 字段，不再请求详情 URL；普通列表候选仍走标准详情请求。搜索页通过 Intent 传递直接详情标记及 kind/wordCount/tocUrl，并在 Activity 状态恢复中保留这些字段；详情页将当前候选与持久化 SearchBook 的缺失字段合并后调用统一入口，其他收藏/目录入口默认仍走普通详情请求。
- 回归源码：更新 `SourceReadingEngineTest`，direct-detail 端到端请求顺序改为 search→TOC→chapter，且断言直接详情标记；更新 `SourceSearchServiceTest`；新增 Android host contract test 锁定搜索页、状态恢复、Intent 与详情页的实际传递调用链。
- 验证边界：仅增加/更新回归源码，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。源码及测试结果均不得标记为已验证。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 387｜第四项 — 校正第四项统一数据链与第六项 WebBook 宿主接入边界

- 日期：2026-12-21；承接记录 386；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单审计：第 4 项负责搜索→详情→目录→正文的数据执行链与 Book/SearchBook/BookChapter 持久化；第 6 项负责固定上游 WebBook/AnalyzeRule 的 Android 宿主接线及真正端到端验收。此前 task-register 第 620 行把 WebBook 完整宿主编排继续挂在第 4 项，和六项固定顺序冲突。
- 修正：第 4 项当前实现与回归状态按记录 383–386 登记；WebBook/AnalyzeRule 宿主接入明确归第 6 项，不作为第 4 项的未闭合前置。第 4 项回归源码仍 NOT RUN，不据此宣称验证通过。
- 状态：CHECKLIST SCOPE CORRECTED; NO PRODUCTION CODE CHANGE; NO TEST/BUILD/CI/APK/DEVICE VALIDATION.

### 第三类专属编号 386｜第四项 — 增加 direct-detail 搜索到正文的统一链路回归

- 日期：2026-12-21；承接记录 385；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 回归缺口：既有完整链路测试覆盖普通 bookList 搜索→详情→目录→正文，记录 383 的 direct-detail 分支则仅由 SourceSearchService 单测覆盖；两者尚未在同一个 ReadingEngine 流程中组合锁定。
- 补齐：新增 SourceReadingEngine 集成契约测试：搜索请求重定向到匹配 bookUrlPattern 的详情 URL，同一响应体解析 SearchBook 候选，随后继续执行详情、TOC 与章节正文；锁定最终请求顺序和跨阶段 bookUrl/tocUrl。
- 清单纠偏：将 quick-start 中第三类第 3 项“按当前任务继续”的过期文字改为历史状态，明确当前唯一活动范围为第 4 项，避免误把 Rhino 遗留门禁当成第 4 项前置或切回第 3 项。
- 状态：END-TO-END REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 385｜第四项 — 关闭目录分页提前开放阅读导致的 DAO 竞态

- 日期：2026-12-21；承接记录 384；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceTocService` 的增量回调会在每个目录页后立即调用 `showChapters(partial)`，该 UI 会开放章节点击；但 `SourceBookActivity` 原先等完整目录成功后才写入 Book/BookChapter DAO。用户在分页仍进行时打开章节，正文 `LegadoBookContentProcessor` 查不到父 Book/章节记录，形成可复现的时序失败窗口。
- 修复：不再把未持久化的分页片段发布为可点击目录；完整 TOC 成功后先原子提交 Book+BookChapter，再显示章节列表。目录成功但详情请求失败时，使用 SearchBook/候选元数据构造合法 fallback BookDetail，仍可持久化 Book+TOC；只有目录快照持久化成功才开放阅读。将目录保存失败与 SearchBook 元数据保存失败分开处理，后者不阻断已持久化章节的阅读。
- 回归源码：新增 SourceBookActivity contract test，锁定章节展示晚于 Book/BookChapter 提交，并覆盖详情失败时的 fallback Book 路径。
- 状态：PRODUCTION DAO RACE FIX + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第一层验证及 PoC-3 六项门禁仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 384｜第四项 — 接通 SearchBook 搜索结果与详情持久化

- 日期：2026-12-21；承接记录 383；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：Room 已有 SearchBook typed/raw 双表与 `saveSearchBooks/searchBook` lossless API，但搜索页只持有临时 `BookCandidate`，不写 SearchBook；详情页也不从 SearchBook 取回 fallback 元数据，详情刷新后不回写 SearchBook。第三类第 4 项清单中“Book/BookChapter/SearchBook DAO 未接入生产链”因此尚未闭合。
- 修复：SearchRule 补齐 kind/wordCount/tocUrl 候选字段；BookSource engine model/codec 补齐 customOrder；新增候选→SearchBook 映射。搜索完成后按 pinned SearchBook 的 bookUrl 主键去重并写入 Room；详情加载从 SearchBook 读取 fallback 名称，详情与目录保存成功后合并已知详情字段并回写，保留 rawJson 未知字段。
- 回归源码：新增映射测试覆盖书源顺序、SearchBook 字段、详情更新及未知 JSON 保留；扩展 codec 与详情直解析测试。
- 状态：PRODUCTION SEARCH/DETAIL DAO WIRING + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁与第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 383｜第四项 — 对齐 BookList 详情页识别与空列表回退

- 日期：2026-12-21；承接记录 382；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：pinned `BookList.analyzeBookList()` 在解析 `bookList` 前先用最终 `baseUrl` 匹配 `BookSource.bookUrlPattern`；匹配时直接以同一响应体执行 BookInfoRule。未配置 `bookUrlPattern` 且列表为空（包括列表规则缺失）时，再回退详情解析。此前 engine contract 丢失该字段，`SourceSearchService` 只调用列表解析器，详情页搜索结果因此无法进入统一后续链。
- 修复：将 `bookUrlPattern` 纳入平台中立 BookSource 并由 lossless source codec 传入；搜索服务在最终响应 URL 上执行正则匹配，匹配后复用同一响应体和当前 script runtime 解析详情；未配置 pattern 且列表为空/规则缺失时按上游回退。保留已配置 pattern 但未匹配时的空列表语义；非法正则返回 PARSE，不吞掉真实规则解析错误。
- 回归源码：覆盖最终重定向 URL 命中详情、空列表回退、缺失 bookList 回退、pattern 未命中不回退、非法正则 typed failure。
- 状态：PRODUCTION SOURCE PATCH + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第三类第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 382｜第三阶段 — 锁定引擎替换时 Rhino task runtime 的无条件退休契约

- 日期：2026-12-21；承接记录 381；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：当前 main 已包含记录 381 的生产修复：registry setter 接受 nullable runtime；factory 每次创建引擎后无条件安装 Rhino runtime 或 null；CacheManager backend 安装先于 Rhino runtime 注册。任务执行入口只读取 registry 当前值，不自行创建备用 runtime。
- 补齐：在 `BadcatReadingEngineFactoryNestedAjaxHostContractTest` 增加回归契约，锁定 nullable registry API、factory 无条件清理/替换、非 Rhino runtime 可写入 null，以及 Rhino backend 安装顺序；避免未来将 setter 调用重新包回 Rhino-only 条件分支。
- 状态：现有生产修复复核通过；新增回归源码；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs/WebView 仍 fail-closed。未启动/取消 CI，未修改 workflow，未构建 APK，未访问服务器，未触碰原始 APK/数据。

### 第三类专属编号 381｜第三阶段 — 清理被替换引擎遗留的全局 Rhino 任务运行时

- 日期：2026-12-21；承接记录 380；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BadcatReadingEngineFactory.create()` 每次都安装新的 `ReadingEngine`，但仅当新 `SourceScriptRuntime` 是 Rhino 时才更新 `BadcatReadingEngineRegistry.currentTaskScriptRuntime`。当新引擎注入非 Rhino runtime 时，旧 Rhino task runtime 留在进程级 registry；`AutoTaskScriptExecutor` 与 `SourceBookActivity` 的任务脚本入口仍可能取到旧实例。
- 修复：registry 安装入口允许显式传入 null；工厂每次创建引擎时都将当前 runtime（Rhino 或 null）同步写入 registry。非 Rhino runtime 会清空旧 Rhino task runtime；Rhino runtime 仍先安装默认 CacheManager backend 再注册。
- 范围：只修复全局 task-runtime 引用的替换/退休，不改变 Rhino eval、source Mutex、BaseSource ABI、nested AJAX 或 PoC-3 gate。
- 状态：PRODUCTION SOURCE PATCHED; STATIC CALL-SITE REVIEW ONLY; TESTS/COMPILE NOT RUN. PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs 与 WebView 仍 fail-closed。

### 第三类专属编号 380｜第三阶段 — 核对 BaseSource/JsExtensions 固定上游 ABI 并纠正第二类索引归属

- 日期：2026-12-21；承接记录 379；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异核对：当前 `BaseSource.kt` 与固定上游文件逐行一致；`JsExtensions.kt` 抽取的 122 条函数签名全部匹配，函数体差异仅为 `ajax`、`ajaxAll`、`ajaxTestAll` 增加 nested-host caller 标记/宿主分派，没有发现缺失的 helper ABI。纯 JS `JsSourceEngine` 的 `source/sourceApi` 继续绑定上游原始 `BookSource`，独立 `sourceBinding` 只承担导航上下文与请求 helper；`NativeBaseSource` 保留仅允许写入 `variable` 的上游属性语义。以上均未发现需要新增生产补丁的上游差异。
- 文档纠正：更新 `docs/legado-compatibility-matrix.md` 中过期的 Search URL、HTTP transport、JavaScript 状态；明确批次预约与 `ajaxAll(skipRateLimit)` 已接线，`mainJs/jsLib` 与 BaseSource/JsExtensions 当前已有实现，同时明确 nested URL-option JS/bodyJs/WebView 仍受 PoC-3 生产门禁限制。
- 分类索引纠正：将 291 条第二类阅读器/朗读/分页记录按原编号和原文迁入 `02-READER-INDEX.md`，从本索引移出；原编号 1901 已在第二类索引存在，未重复添加。保留第三类 1662–1671 的 Rhino/BaseSource 生命周期记录、第三类 1715 AnalyzeRule/AnalyzeUrl 审计及 1902 BookSource 模型记录；删除混合两类待办的过期“历史下一步”段落。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。

### 第三类专属编号 379｜第三阶段 — 校正上游 concurrentRate 批量预约与阻塞限流状态

- 日期：2026-12-21；承接记录 378；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对范围：上游 `ConcurrentRateLimiter` 的挂起/阻塞等待、`BookContent.getContentBatch` 与 `JsSourceBook` 批量正文入口的批次预约，以及批次内部 `AnalyzeUrl`/JS HTTP 请求再次独立限流。
- 当前实现确认：Badcat 的 `LegadoConcurrentRateLimiter` 已实现可取消挂起等待与真实 `Thread.sleep` 阻塞等待；`SourceRequestRateLimiter.reserveBatch/reserveBatchBlocking` 与 `ConcurrentRateLimiter.getConcurrentRecord/getConcurrentRecordBlocking` 共用同一 source-key 记录；普通正文与 JS 书源批量入口均已调用批次预约；`SourceHttpGateway` 与 nested adapter 的每请求准入仍独立执行。故旧 §17.1 中“blocking path、batch-level reservation 尚未实现”的描述不成立。
- 回归补齐：现有 `LegadoConcurrentRateLimiterBlockingTest` 已覆盖阻塞准入、批次预约与 nested request 分别消费同一 source record；现有 `ConcurrentRateLimiterTest` 覆盖 BaseSource-facing suspend/blocking adapter。新增入口契约回归，锁定 `BookContent` 与 `JsSourceBook` 两个真实批量入口都调用批次预约，防止后续移除。
- 边界：本记录只关闭“批次预约/阻塞限流是否存在”的源码审计缺口，不代表相关测试已运行，也不代表 PoC-3 六项门禁通过；nested AJAX 生产组合根仍保持 fail-closed。没有改变生产限流算法，没有运行 Gradle/JUnit/编译/CI/APK/设备验证，没有修改 workflow、访问服务器或触碰原始 APK/数据。
- 状态：SOURCE CALL-CHAIN CONFIRMED + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 378｜第三阶段 — 保留 AnalyzeUrl 构造时原始 URL 的登录头判定

- 日期：2026-12-21；承接记录 377；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl` 构造器在 `initUrl()` 运行前，直接用原始 `mUrl` 执行 `isLoginHeaderSite(mUrl)`。nested host 先把 `{{...}}` 模板展开，再调用 adapter；虽然 source-bound headers 已按原始 URL 选择，但 `SourceRequestFactory` 仍从展开后的 URL 重新计算 `loginHeaderEligible`，login-session wrapper 因而可能按最终 URL 改写构造时的凭据资格。
- 修复：`LegadoJavaAjaxRequestAdapter.prepare` 增加独立 `loginHeaderCheckUrl`，传入 `LegadoUrlResolver.resolve`；nested host 将未展开的原始 `urlAndOptions` 一路传到 request factory。实际请求 URL 仍由模板和 URL-option js 正常解析，只有登录头资格固定使用上游构造时输入。
- 回归：新增双向测试：原始跨站 URL 经模板变为同站目标仍不得获得登录头；原始同站 URL 经 URL-option js 改写为跨站目标仍保留上游构造时的登录头资格。该语义与 pinned 上游一致，不做事后目的地址重判。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 377｜第三阶段 — 补齐 XML 已有声明时 bodyJs 的上游分支回归

- 日期：2026-12-21；承接记录 376；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：pinned `AnalyzeUrl.executeStrRequest()` 的 XML 分支不是“所有 XML 都跳过 bodyJs”，而是仅当 Content-Type 匹配 XML 且正文缺少 XML 声明时先补声明并返回；正文已经含 XML 声明时继续进入 `bodyJs` 分支。
- 补齐：新增回归，使用带 XML 声明的 XML 响应，断言 bodyJs evaluator 收到原始 XML 并执行；与记录 376 的“缺少声明则补声明并跳过 bodyJs”用例形成双向分支覆盖。
- 状态：TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 376｜第三阶段 — 对齐 AnalyzeUrl XML、binary type 与 webJs 忽略语义

- 日期：2026-12-21；承接记录 375；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：nested adapter 与 pinned `AnalyzeUrl` 的普通文本完成阶段存在三处差异：XML Content-Type 且正文缺少 XML 声明时，上游先补 XML 声明并跳过 bodyJs；`type != null` 的二进制分支在进入 WebView/bodyJs 处理前就返回；未启用 WebView 或二进制路径上的 webJs 是被忽略而非报错。本地 adapter 曾无条件执行/拒绝这些选项。
- 修复：复用 pinned `AppPattern.xmlContentTypeRegex`，在 bodyJs 前插入 XML 声明；binary type 不要求 bodyJs evaluator 且跳过 bodyJs/webJs；webJs 仅在实际启用的非 binary WebView 请求中保留，其他情况按上游忽略。真正需要执行的 URL-option js、bodyJs 与 WebView 仍受现有 evaluator/host 门禁约束。
- 回归：更新 webJs 无 WebView 时的普通 HTTP 结果测试；新增 binary type 忽略 bodyJs/webJs 与 XML 声明优先于 bodyJs 的回归。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 375｜第三阶段 — 嵌套 AnalyzeUrl WebView 保留上游默认页面超时

- 日期：2026-12-21；承接记录 374；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeUrl` 构造 `BackstageWebView` 时只传 URL、source key、headers、webJs 和 delay，不把 URL-option 的 HTTP read timeout 传给 WebView；`BackstageWebView` 因而使用自身 60 秒默认页面超时。本地 nested host 曾将 `prepared.request.timeoutMillis` 传入 WebView，导致短 HTTP read timeout 意外截断页面加载。
- 修复：GET 与 POST 两条 nested WebView 分支均移除该额外 timeout 参数，恢复 pinned 页面加载超时默认值；HTTP transport 的 URL-option timeout 仍只作用于对应 HTTP 请求。
- 回归：新增静态契约，确保 nested WebView 不把 AnalyzeUrl read timeout 透传为页面超时。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 374｜第三阶段 — 嵌套 AnalyzeUrl WebView 标签与 callTime 起点遵循上游

- 日期：2026-12-21；承接记录 373；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` WebView host 将 `BackstageWebView.tag` 传为 `BaseSource.getTag()`（书源名称），而 pinned `AnalyzeUrl` 传入 `source.getKey()`（书源 URL）；同时 host 在 source rate-limit admission 前记录 `callTime` 起点，导致限流等待被错误计入请求耗时。固定上游在限流准入和 Cookie 准备后才开始计时。
- 修复：GET WebView 与 POST/WebView 两条分支统一使用 `activeSource.getKey()`；为 adapter transport 增加 admission 后的 start callback，普通 HTTP、POST WebView 与二进制请求在限流通过后开始计时，GET WebView 在 admission 后、启动页面前开始计时。
- 回归：新增 callback 顺序测试（rate admission → timing start → HTTP execution）和静态 WebView source-key tag 契约测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 373｜第三阶段 — 嵌套 AnalyzeUrl 请求头遵循上游同站登录头边界

- 日期：2026-12-21；承接记录 372；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` host callback 原先无条件调用 source-bound `BaseSource.getHeaderMap(true)`。固定上游 `AnalyzeUrl` 在构造时按原始 `mUrl` 调用 `isLoginHeaderSite(mUrl)` 决定是否包含登录头；跨域请求不应携带来源站点登录凭据。仅依赖后续 transport 的 `loginHeaderEligible=false` 不够，因为凭据可能已经被提前放进显式 `sourceHeaders`。
- 修复：新增同站判定，复用 `NetworkUtils.getSubDomainOrNull`，以原始 `urlAndOptions` 为初始 URL、相对地址回退到传入 `baseUrl`，并保留上游未知域名 fail-open 语义；仅在判定允许时调用 `getHeaderMap(true)`，否则使用 `getHeaderMap(false)`。不以 URL-option JS 改写后的目标替代初始 URL，保持 pinned 构造时序。
- 回归：新增同站、相对地址、跨域、`@js:` 包装 URL 与未知域名策略测试。该修复只收紧 opt-in host 的凭据边界，不接通生产 `sourceAjaxHostCall`。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 372｜第三阶段 — 校正 BaseSource/JsExtensions 依赖审计中的过期状态

- 日期：2026-12-21；承接记录 371；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：`docs/audits/legado-model-runtime-boundary.md` 仍保留 1485–1488、1346–1366 时期的历史快照，文字称 SourceHelp、SourceVerificationHelp、ThemeConfig、OnLineImportActivity、BottomWebViewDialog、真实 BaseSource/BookSource、完整 JsExtensions ABI、BatchContentContext 类型以及 source/sourceApi 身份尚未迁移；这些描述已被 main 后续源码和记录覆盖，继续原样呈现会误导后续执行者重复迁移或错误回退。
- 当前源码复核：固定上游 BaseSource/BookSource/JsExtensions 已在 app 运行时层落地；SourceHelp 的 BookSource/RSS 目录与删除路径、SourceVerificationHelp 尝试状态及 Activity UI host、ThemeConfig JS 读取、legado/yuedu 在线导入分发和 BottomWebViewDialog host 均有当前实现。SourceLoginSession 保留真实 pinned BookSource；普通书源与纯 JS 书源遵循各自 pinned root identity；BatchContentContext 为真实类型，批量内容持久化/缓存 token 的阶段职责仍属于第三类第 5 项。
- 纠正：在模型边界审计中增加当前状态覆盖说明，并逐处标明旧段落是历史快照及其被后续记录取代的范围；同步 quick-start、第三类索引、总完成清单、第三类专属登记簿和 CI 摘要，防止再次按过期依赖清单重复开发。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX 与 nested URL-option JS/bodyJs/WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 371｜第三阶段 — 校正 PoC-3 Gate 4 请求策略覆盖映射

- 日期：2026-12-21；承接记录 370；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 静态复核发现：Gate 4 的审计映射只列出了 integration-contract 层的 `SourceRequestPolicyParityTest`，遗漏了 app 层已经存在的 `SourceRequestPolicyCompositionParityTest` 与 `BadcatReadingEngineFactoryNestedAjaxHostContractTest`；前者比较共享 `LegadoJavaAjaxRequestAdapter.prepare()` 在 raw client 与 login-session-wrapped client 下生成的请求，后者检查两个生产组合根都注入同一 adapter、普通/timeout-aware callback，并保持 `sourceAjaxHostCall` 未接线。
- 纠正：将两项现有测试加入 PoC-3 §21.6 Gate 4 覆盖映射，并修正 `SourceRequestPolicyParityTest` 中“组合根 parity 仍完全没有 app 层覆盖”的过时注释。
- 证据边界：现有组合根测试是静态接线契约，adapter parity 测试比较准备阶段请求对象；两者尚未在真实 Android factory 实例中观察完整请求流。因此这只是覆盖映射纠正和部分源码证据补齐，不代表 Gate 4 通过。
- 状态：SOURCE/AUDIT REVIEW + DOCUMENTATION CORRECTION; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 370｜第三阶段 — 锁定 persistent JS global 中同一 BaseSource wrapper 的真实复用

- 日期：2026-12-21；承接记录 369；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核 369 的 Rhino 集成测试时发现：第一次请求仍通过 java.ajax() 发起，虽然 mainJs 已把 java.getSource() 保存进 globalThis，但首次调用没有经过被保存的 wrapper；因此测试尚未证明两次请求确实使用同一个持久 JS wrapper。
- 修正测试：第一次和第二次请求均通过 globalThis.__retainedSourceWrapper.ajax(...)；host callback 同时记录底层 BaseSource 引用，并断言两次调用收到的是同一个对象，而两个 evaluation 的 Job、baseUrl、timeout 与 host callback 状态按各自调用动态更新。
- 本次只收紧 Rhino/runtime 回归证明，不改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。
### 第三类专属编号 369｜第三阶段 — 用真实持久 JS global 验证 BaseSource wrapper 跨 evaluation 重绑定

- 日期：2026-12-21；承接记录 368；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核记录 368 的 Java wrapper 测试后，补齐其未覆盖的 Rhino JS 包装层：单纯持有 Kotlin BaseSource 对象不能证明 persistent JS global 中的 NativeBaseSource wrapper 跨 evaluation 仍能正确路由。
- 新增 `persistentJsGlobalRetainsBaseSourceWrapperButUsesNextEvaluationHostCallbacks`，通过真实 `RhinoSourceScriptRuntime.evaluate`、pinned `JsSourceEngine.getSource()`、`NativeBaseSource` 和共享 `globalThis`：第一次 evaluation 把 JS wrapper 存入 globalThis；第二次保留同一 JS wrapper 发起 AJAX，并断言其使用第二次 evaluation 的 baseUrl、timeout、Job 与 host callback，而不是第一轮已退休闭包。
- 本次仅新增真实 Rhino/runtime 集成回归源码；未改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 368｜第三阶段 — 验证持久 JS wrapper 跨 evaluation 重新绑定当前调用状态

- 日期：2026-12-21；承接记录 367；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码生命周期复核确认：每个 source 的 `RhinoSourceLoginExtensions` 与 `SourceNavigationRuntimeState` 会跨 Rhino evaluation 复用；持久 JS global 可能继续持有前一次 evaluation 创建的 BaseSource wrapper。清理时 wrapper 必须变为 inert；下一次 evaluation 激活同一 source 状态后，旧 wrapper 应动态读取新 Job/transport callback，而不能重新调用已退休闭包。
- 新增 `retainedSourceWrapperRebindsToTheNextEvaluationWithoutCallingRetiredCallbacks`，覆盖首次调用、evaluation cleanup、旧 wrapper inert、第二次 evaluation 重新绑定、旧 wrapper 使用新 callback、旧 callback 不再触发，以及再次 cleanup 后重新 inert。
- 本次仅补充跨 evaluation 生命周期回归源码，未改变生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 367｜第三阶段 — 验证 source lock 持有者取消后的锁交接

- 日期：2026-12-21；承接记录 366；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核缺口：记录 366 的回归只覆盖等待者取消；未直接证明当前持锁动作被取消时，Mutex 会释放、排队调用能够接管，以及最后一个调用退出后 registry entry 会被回收。
- 回归补齐：新增 `cancellingLockOwnerReleasesMutexForWaiterAndReclaimsEntry`。先让 owner 持锁、waiter 排队，再取消 owner；断言 waiter 随后进入临界区、引用数降为 1，waiter 完成后 retained key 数归零。
- 边界：仅补充生命周期回归源码；未改变生产锁实现。测试、编译、CI、APK、设备验证均 NOT RUN；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。

### 第三类专属编号 366｜第三阶段 — 回收已结束书源的 Rhino source lock

- 日期：2026-12-21；承接记录 365；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime` 的 companion-object `sourceLocks` 是进程级 `ConcurrentHashMap<String, Mutex>`。evaluate、BaseSource 脚本、get/put 和 clear 都通过 `computeIfAbsent` 创建锁，但 source 删除/清理后从不移除键；书源反复导入、删除或更换时，已无调用者的 sourceId/Mutex 会永久留在进程内存中。
- 修复：改为进程级引用计数 `SourceMutexRegistry`。每个持锁或等待锁的调用在挂起前取得 lease，并在成功、异常或取消（包括等待锁时取消）时释放；只有最后一个持有者/等待者退出才移除该 sourceId。不同 source 仍使用独立 Mutex，所有 runtime 实例仍共享同一 registry，不改变原有 source 锁顺序。
- 回归：新增 `SourceMutexRegistryTest`，覆盖同源串行、等待者取消后引用回收、不同 source 并发、成功/异常退出后的条目清理。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 仍 fail-closed；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 365｜第三阶段 — 清理 SharedJsScope 测试中的已退役构造参数

- 日期：2026-12-21；承接记录 364；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 364 已从 `RhinoSharedJsScopeManager` 移除非上游 `compatibilityScript` 构造参数和注入逻辑，但 `RhinoSourceScriptRuntimeTest.cryptoScopeUsesRetainedPinnedBookSourceOwnerAcrossRuntimeModelSnapshots` 仍传入旧参数。当前生产构造器不再声明该参数，因此测试源码与构造器签名不一致。
- 修复：删除该测试调用中的过期命名参数，保留 CryptoScope owner 身份/跨 runtime snapshot 复用断言；不恢复兼容脚本或任何共享 scope 注入。
- 状态：TEST SOURCE FIXED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX/WebView 仍 fail-closed。

### 第三类专属编号 364｜第三阶段 — 移除 SharedJsScope 非上游 String 原型全局注入

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接记录 363。
- 根因：本地 `RhinoSharedJsScopeManager` 将 `String.prototype.getBytes` 兼容脚本注入共享 jsLib、CryptoJS 及 fallback scope；固定上游 `SharedJsScope` 只初始化 CryptoJS/jsLib 并冻结扩展，不修改 String 原型。该注入会把非上游全局行为传播给同一进程的不同书源。
- 修复：移除共享作用域管理器的兼容脚本参数和注入点，恢复 pinned SharedJsScope 的作用域初始化边界。AES 回归改为显式使用 `java.lang.String.getBytes()`，运行时契约断言锁定 JS `String.prototype.getBytes` 不被宿主额外注入。
- 状态：SOURCE FIX + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 保持 fail-closed。

### 第三类专属编号 363｜第三阶段 — AnalyzeRule Scriptable content 使用 Rhino 顶层 scope 序列化

- 日期：2026-12-21；承接记录 362。
- 根因：`java.setContent(scriptableObject)` 的 JSON 序列化把当前对象自身误作 Rhino scope；遇到依赖全局内建对象/原型链的嵌套 JS 值时，可能与 pinned Rhino `AnalyzeRule` 的顶层 scope 行为不同。
- 修复：通过 `ScriptableObject.getTopLevelScope(value)` 取得真实顶层 scope，再调用 `NativeJSON.stringify`；保留 String、Map/Iterable/Array 和 null/error 分支。
- 回归：将现有 object-content 用例扩展为嵌套对象 JSONPath 读取，确保序列化结果进入真实 AnalyzeRule selector 链。
- 状态：SOURCE FIX + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 362｜第三阶段 — JS 本地文件路径越界访问收口

- 日期：2026-12-21；承接记录 361；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`InMemorySourceScriptLocalFileStore` 与生产 `FileSourceScriptLocalFileStore` 的通用路径解析把安全边界设为文件根目录的父目录，允许脚本通过 `../` 从 cache 根跨入同一应用私有目录下的兄弟目录（例如 shared_prefs）；这超出了 Legado cache-relative 文件 API 的文件根权限范围。
- 修复：新增统一 canonical-root 路径解析器，保留前导 `/` 表示相对文件根的既有行为，但要求规范化目标必须位于配置根目录自身或其子目录；内存实现与生产实现共用该检查。
- 回归：新增对 `../outside` 读写路径和生产路径解析器访问兄弟 `shared_prefs` 的拒绝用例，并锁定根目录与普通根内路径仍可解析。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；原始 APK/数据未访问，PoC-3 仍 NOT APPROVED。
### 第三类专属编号 361｜第三阶段 — SourceScriptArchiveSupport Android 原生解压路径回归

- 日期：2026-12-21；承接记录 360；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：现有原生归档 instrumentation 夹具覆盖 RAR/7z/ZIP 的 `readEntry` 与损坏归档错误，但没有通过生产 `FileSourceScriptLocalFileStore` 执行 `SourceScriptArchiveSupport.extract` 的 Android 解压回归；仅凭读条目不能证明应用私有文件写入路径闭合。
- 回归：扩展既有 `SourceScriptArchiveSupportFixtureTest`，在 Android instrumentation 环境生成 ZIP 输入，调用真实 `FileSourceScriptLocalFileStore` 与 `SourceScriptArchiveSupport.extract`，检查嵌套目录和解压文件内容，并在 finally 清理输入/输出。覆盖 native libarchive + Android 文件存储的实际解压调用链。
- 边界：这补齐 ZIP 的 Android 解压路径测试源码，不代表 RAR/7z 解压、API28/API35 ABI 矩阵或完整 PoC-3 已通过。
- 状态：ANDROID INSTRUMENTATION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。
### 第三类专属编号 360｜第三阶段 — BackstageWebView page-completion CookieStore 写回回归

- 日期：2026-12-21；承接记录 359。
- 根因：`BackstageWebView.HtmlWebViewClient/SnifferWebClient.onPageFinished` 已读取 Android platform CookieManager 并调用 `CookieStore.setCookie(tag, cookie)`，但这一真实页面生命周期写回链路此前只有静态代码审查，没有 Android E2E 回归。
- 回归：新增 `BackstageWebViewCookieSyncAndroidTest`，通过真实后台 WebView 加载带 HTTPS base URL 的 HTML，执行 `document.cookie` 写入，等待 page-completion 异步回调，再断言同一共享 CookieStore 可读到该 cookie；finally 清理平台 CookieManager 与持久/session jar。
- 剩余验证：测试源码已添加但未运行；跨多次导航、重定向和真实源登录流程的完整 roundtrip 仍需 API28/API35 设备验证。
- 状态：ANDROID E2E TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 359｜第三阶段 — WebView 请求局部取消回传失败，导航取消才静默终止

- 日期：2026-12-21；承接记录 358；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：rule WebView 的 `WebJsExtensions.request()` 已将请求挂到导航/Activity owner Job，但 catch 分支把所有 `CancellationException` 无条件重新抛出。单次请求的超时或局部取消会因此跳过 `CacheManager` 错误结果与 JS bridge failure callback，Promise 永久 pending；只有 owner Job 已取消才表示页面/导航生命周期结束，应抑制回调。
- 修复：新增 owner 状态判定。owner 已取消时仍原样传播取消并不触碰失效 WebView；owner 仍活动（或不存在）时，将局部取消消息写入结果缓存并通过既有 UI-thread `deliverResult(success=false)` 拒绝 Promise。
- 回归：新增父导航 Job/子请求 Job 分离用例，验证局部子 Job 取消不会被误判为导航取消、owner 取消会被识别；新增源码契约断言锁定局部取消错误回传分支。
- 上游边界：pinned `WebJsExtensions` 使用 Activity lifecycleScope 的 `Coroutine.async().onError` 回传错误；本地 rule-WebView 无 Activity 适配仍保留导航 owner 取消时不回调已回收 WebView 的生命周期保护。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 358｜第三阶段 — 全局 OkHttp RequestBody 默认 Content-Type 保留

- 日期：2026-12-21；承接记录 357。
- 根因：OkHttp 的 BridgeInterceptor 会在网络层把 `RequestBody.contentType()` 补成 `Content-Type` 请求头；共享 facade 在构造 SourceHttpRequest 时绕过 BridgeInterceptor，若调用者没有显式 header，只复制 Request.headers 会丢失 RequestBody 自带的 media type。
- 修复：global facade 优先使用显式 `Request.header("Content-Type")`，否则回退到 `Request.body.contentType()`，统一写入 DTO 的规范键。
- 回归：新增无显式 Content-Type 的 POST 用例，验证 body media type 和原始 body bytes 一并进入共享 transport。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 357｜第三阶段 — 全局 OkHttp 请求体 Content-Type 大小写兼容

- 日期：2026-12-21；承接记录 356。
- 根因：OkHttp `Headers` 查询对 header 名称大小写不敏感，但 `SourceHttpRequest.headers` 是大小写敏感 Map；共享 transport 的 raw body 分支按精确 `Content-Type` 键读取 media type。直接复制请求头会让调用者使用小写 `content-type` 时丢失请求体 media type。
- 修复：在 global HttpHelper facade 边界按 OkHttp 语义读取最终 Content-Type，并规范化为 DTO 约定的精确 `Content-Type` 键；其余 header 的原始键与顺序仍保留。
- 回归：将代理 POST 测试改为小写 `content-type` 输入，仍断言 transport 收到正确 media type 与原始 body bytes。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 356｜第三阶段 — 全局 HttpHelper 调用点接入共享 transport

- 日期：2026-12-21；承接记录 355；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：WebViewModel 与 BottomWebViewDialog 仍导入 pinned `okHttpClient/newCallResponse/newCallResponseBody`，但 Badcat 源码没有这些全局 helper 的定义；同时不能通过再建一个 OkHttpClient 来补符号，否则会产生第二套 CookieStore/TLS/代理/超时/Cronet owner。
- 修复：新增 `SharedOkHttpClientFacade`，通过 `AnalyzeUrlHttpRuntime.requestClient()` 与 `SharedHttpHelperAdapter` 提供当前真实调用点需要的 live Response/ResponseBody API；请求由 `SourceRequestFactory` 构造，支持代理配置、原始 body bytes、显式 CookieJar marker、默认 UA、全局请求跳过 source login header。新增 `getProxyClient` 兼容入口，空代理复用同一 facade，非空代理交由共享 SourceRequestClient 的 per-proxy client 缓存处理。
- 回归：新增 facade 单元测试，验证 Response/ResponseBody 所有权、header 合并、CookieJar marker、login header bypass、代理路由及原始 body。
- 边界：不新增 OkHttpClient、不创建第二个 CookieStore；当前只暴露仓库现有 WebView 调用点需要的 response/body API。manga 专用进度 client 仍单独登记，不伪称已实现。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 355｜第三阶段 — 更新 HTTP/JS 与 WebView Cookie 验收边界说明

- 日期：2026-12-21；承接记录 354。
- 审计纠偏：`BadcatSourceHttpGatewayFactory` 当前类注释已准确区分普通 SourceHttpGateway/静态 `java.ajax` 的 URL-option js/bodyJs 与另一个仍受 PoC-3 门禁控制的 nested `java.ajax` host bridge；不再把两条路径混为“全部不支持”。
- WebView 边界：`CookieManagerFacadeAndroidTest` 现覆盖 `CookieManager.applyToWebView` 向 Android platform CookieManager 导出 persistent/session cookies；它不等于 BackstageWebView page-completion 写回或真实页面 `document.cookie`/跨导航 roundtrip，后者仍待 Android E2E。
- 状态：AUDIT/DOCUMENTATION CORRECTED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 354｜第三阶段 — CookieStore 到 Android CookieManager 的 WebView 导出回归

- 日期：2026-12-21；承接记录 353。
- 根因：共享 CookieStore 已有持久/session 合并、源间同域共享、请求合并和 BackstageWebView page-completion 写回，但 pinned `CookieManager.applyToWebView(url)` 将 jar 内容导出到 Android platform CookieManager 的桥接缺少真实 instrumentation。
- 回归：扩展 `CookieManagerFacadeAndroidTest`，在 Android 主线程清理平台 CookieManager，向共享 jar 写入 persistent 与 session cookie，调用 pinned `applyToWebView`，flush 后验证平台 CookieManager 同时收到两类 cookie；finally 清理平台与 jar 状态。
- 剩余验证：这覆盖 platform CookieManager 导出，不等同于完整 WebView 页面加载/JS `document.cookie`/跨导航回写 E2E；该端到端链路仍未运行验证。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 353｜第三阶段 — 保留普通 WebView 导航 Job 的 BaseSource 上下文

- 日期：2026-12-21；承接记录 352；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BackstageWebView` 将挂起请求的 continuation `CoroutineContext` 传给 `withSourceNavigationContext`；该上下文通常包含普通 `Job`，但未必包含 `SuppressSourceNavigation`。旧条件只在存在抑制标记或额外 host callback 时创建 wrapper，普通上下文因此被丢弃，后续 BaseSource/JsExtensions helper 无法继承调用方取消与调度上下文。
- 修复：仅当上下文确为 `EmptyCoroutineContext` 且没有额外 host provider 时才返回原对象；任何非空导航上下文均使用 source-bound BaseSource wrapper，保留原 source identity 与既有导航策略。
- 回归：新增无抑制标记的 `Dispatchers.IO + Job` 用例，验证 wrapper identity、完整 context/Job 保留及 Job 取消状态可见。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 352｜第三阶段 — SharedPreferences 登录会话持久化与源隔离回归补齐

- 日期：2026-12-21；承接记录 351。
- 根因：现有 `SourceLoginSessionTest` 已覆盖内存 store 的跨源隔离、登录头优先级、跨站排除、流式响应、AES 固定向量和 clearSource；但 SharedPreferences 持久 store 在重新创建 store/进程边界后的读回与源隔离缺少 Android instrumentation 回归。
- 修复/回归：新增 `SharedPreferencesSourceLoginSessionStoreTest`，验证 header JSON 持久化、loginInfo AES 密文与 encrypted 标志、重新创建 store 后读回、clearSource 只清理目标 source、不影响另一 source；无效 Android ID 环境以 Assume 跳过。
- 剩余验证：Cookie jar 过期/合并策略和 WebView cookie import/export 仍需真实 Android WebView E2E；本次未运行 instrumentation。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 351｜第三阶段 — setRedirectUrl 解析失败时保留上一次有效地址

- 日期：2026-12-21；承接记录 350；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeRule.setRedirectUrl` 仅在 `URL(url)` 成功时更新字段；解析异常会记录错误并返回之前的 `redirectUrl`。本地 helper 将异常分支赋值为 null，导致一次无效 URL 覆盖清空了此前有效的重定向基准，后续 `getString/getStringList(isUrl=true)` 的相对地址解析结果随之改变。
- 修复：先解析到局部变量；解析失败直接返回当前 `redirectUrl`，只有成功后才更新字段。保留 data: URL 不改变当前 redirect URL 的既有语义。
- 回归：新增连续调用用例，验证有效 URL → 无效 URL → data URL 均保留同一个最后有效 URL。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 350｜第三阶段 — Jsoup 请求默认头与显式覆盖语义统一

- 日期：2026-12-21；承接记录 349；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.get/head/post` 通过 Jsoup 建立连接，自动附带 Jsoup 默认 `User-Agent` 与 `Accept-Encoding: gzip`，调用者显式 headers 再覆盖默认值。source-bound BaseSource 路径已补默认头，但 Rhino helper facade 直接把用户 headers 送入 transport，造成同一 API 两条调用链请求头不同。
- 修复：新增共享 `jsoupRequestHeaders`，统一注入 Jsoup 默认头，并按大小写不敏感规则用调用者 headers 覆盖；Rhino helper 与 source-bound BaseSource 共用同一逻辑。CookieJar 仍由 SourceRequestFactory 的 source-enabledCookieJar 标志接入，不泄漏内部标记为普通请求头。
- 回归：更新真实 Rhino GET helper 测试检查默认 UA/Accept-Encoding；新增大小写不同的显式 header 覆盖测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 349｜第三阶段 — 对齐 AnalyzeRule.getStringList(isUrl) URL 解析语义

- 日期：2026-12-21；承接记录 348；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 343 已补齐 `getStringList` 的 Java List/null 形状，但三参数重载仍忽略 `isUrl`。固定上游 `AnalyzeRule.getStringList(..., isUrl = true)` 会逐项按 `redirectUrl` 解析绝对地址、丢弃空结果并按首次出现顺序去重；本地此前原样返回相对 URL 和重复项，影响多页目录/正文 nextUrl 链。
- 修复：保留 `isUrl=false` 原始列表语义；`isUrl=true` 使用固定上游 `NetworkUtils.getAbsoluteURL(redirectUrl, value)` 逐项解析、过滤空结果并稳定去重，不发起额外网络请求。
- 回归：新增 helper 级测试覆盖相对路径、根路径、绝对 URL、重复项、非 URL 模式原样返回及空规则 null。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 348｜第三阶段 — Rhino Jsoup HTTP 错误状态与上游默认行为对齐

- 日期：2026-12-21；承接记录 347；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.get/head/post` 使用 Jsoup 默认 `ignoreHttpErrors=false`，HTTP 状态不在 200–399 时抛出 `HttpStatusException`。source-bound BaseSource 路径原本已有该检查，但 Rhino `java.get/head/post` helper facade 把 4xx/5xx 直接包装成正常 `Connection.Response`，两条实际调用链行为分裂。
- 修复：把状态检查收敛到 `SourceHttpResponse.toJsoupConnectionResponse(requestUrl)`，source-bound BaseSource 与 Rhino helper 共用；404/5xx 抛出带原始请求 URL 的 `HttpStatusException`，3xx 仍返回响应，保留 Jsoup 不自动跟随重定向的行为。
- 回归：新增适配器级 404/503 拒绝与 302 接受测试，以及 runtime 级 `java.get/head/post` 错误传播测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 347｜第三阶段 — ajaxAll 批量调度改为有界 in-flight 窗口

- 日期：2026-12-21；承接记录 346。
- 根因：`executeBatchRequests` 虽使用固定线程池限制并发，但一次性为全部 URL 创建 Future 并提交到 executor 队列；大批次会保留 O(N) Future/排队任务，线程数限制并未限制待执行任务数量。
- 修复：按 `hostCapabilities.threadCount()` 建立 worker 窗口，只保持最多 workerCount 个 Future in-flight；每完成一个请求再提交下一个；仍按原输入索引组装结果，不添加上游没有的总 URL 数上限；失败/取消/中断时仅取消当前 in-flight 集合并保留中断标志。
- 回归：沿用既有 ajaxAll 并发/顺序、超过 20 URL、首错取消和本地超时取消测试覆盖；未运行。
- 状态：SOURCE FIX; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 346｜第三阶段 — Response 回归保留与测试构造器静态修正

- 日期：2026-12-21；承接记录 345。
- 复核：Response facade 测试文件原本已有完整 HTML/XML/charset/Cookie/Jsoup stream 覆盖；在扩展时保留原有测试，只增加重复头合并值、bodyStream 实际字节和 bodyAsBytes 副本隔离断言。
- 修正：补齐新增 runtime helper 测试的必需 sourceId/store 构造参数，并将 InMemorySourceScriptKeyValueStore 按项目 singleton 用法传入，避免测试源码编译错误。
- 状态：TEST SOURCE CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 345｜第三阶段 — JsExtensions.getTag nullable 语义对齐

- 日期：2026-12-21；承接记录 344；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `java.getTag()` 在 source context/tag 缺失时回退到 `sourceId`，而 pinned `JsExtensions.getTag()` 返回 nullable source tag；脚本无法区分“无 tag”和“source id”。
- 修复：`getTag()` 改为直接返回 `sourceContextProvider()?.getTag()`，保留 null，不再伪造 sourceId。
- 回归：新增缺失 context/tag 时保持 null 的测试；与 upstream JsExtensions 的其余方法名/参数重载静态对照无缺失，RegexJsExtensions 与 JsEncodeUtils 30 个方法重载静态对照一致。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 344｜第三阶段 — HTTP Response 双门面与工具兼容向量回归补齐

- 日期：2026-12-21；承接记录 343；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 纠正响应门面模型：`java.connect` 返回 pinned `StrResponse`（body/raw/code/message/headers/callTime/url/errorBody）；`java.get/head/post` 返回 Jsoup `Connection.Response` 安全适配器（状态、方法、重复头、Cookie、charset、HTML/XML parse、内存 body bytes/stream）。此前审计把两类响应包装器及 raw/socket 能力混写。
- 测试：扩展既有 `RhinoJsoupConnectionResponseTest`，真实覆盖重复响应头、Set-Cookie、ISO-8859-1 解码、HTML/XML parser、bodyStream/bodyAsBytes 副本隔离和 header 增删；保留既有 StrResponse compatibility test。
- 工具向量：新增 `RhinoSourceUtilityCompatibilityVectorTest`，用固定 golden vectors 覆盖 URI/URIComponent 编码解码、UTF-8 Base64、SHA-256、HmacSHA256、正负时区偏移；既有 runtime tests 继续覆盖 AES/DES 和中简繁转换。
- 资源边界：核实 `SourceScriptArchiveLimits` 已执行 maxEntries 与 maxUncompressedBytes/ArchiveOutputBudget，审计不再把扩展输出/条目数配额标为未实现。
- 状态：TEST SOURCE ADDED + AUDIT CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 343｜第三阶段 — AnalyzeRule/AnalyzeUrl 内容、列表、URL 与链式 API 对齐

- 日期：2026-12-21；承接记录 342；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `RhinoSafeSourceJavaExtensions` 与上游 `AnalyzeRule/AnalyzeUrl` 的可见语义不一致：`getStringList` 返回 JS Array 而非 Java List；`getString(rule,content,isUrl)` 错把 isUrl 当作“先 GET content”；空规则、空匹配、getElement 无匹配的 null/list 语义不一致；缺少 unescape、setBaseUrl、setRedirectUrl，且 setContent 返回字符串而非可链式 helper。
- 修复：对齐 nullable/empty 规则结果和 List/element wrapper 语义；isUrl 改为按 redirectUrl 解析最终提取值，不额外发起网络请求；补齐 getString(unescape)、setBaseUrl、setRedirectUrl；setContent 支持 String/Map/Scriptable/数组内容序列化并返回自身以支持链式调用；未连接的 selector/content/baseUrl/cookie 回调默认 fail-closed。
- ABI：更新冻结 JVM manifest 中 getString/getStringList/getElement/getElements/setContent 的参数与返回签名，并登记新增 setBaseUrl/setRedirectUrl。
- 回归：更新 List 调用方式；新增空规则/null/empty、URL 不触发 GET、HTML unescape、Scriptable 对象内容、setContent 链式调用和未接入 helper 默认拒绝测试。
- 状态：SOURCE FIX + ABI/REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 342｜第三阶段 — Cookie 与 BaseSource 宿主缺失 fail-closed、connect 头部解析遵循上游

- 日期：2026-12-21；承接记录 341；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：独立 Cookie helper 的默认读取返回空字符串、删除为空操作，运行时默认 sourceCookieReader 也返回空字符串；宿主未接入时会伪装成“没有 Cookie”或“删除成功”，违反 C 能力必须显式拒绝的边界。
- 根因二：缺失 BaseSource 登录上下文抛出普通 IllegalStateException，最终被 Rhino 误归类为 PARSE。
- 根因三：固定上游 AnalyzeUrl.connect(url, header, callTimeout) 对可选 header JSON 使用 GSON.fromJsonObject(...).getOrNull()；本地 String 重载却直接抛解析异常，与上游不一致。
- 修复：未接入 Cookie 读/删默认抛 UnsupportedOperationException（经记录 340 的统一边界映射为 UNSUPPORTED_RULE）；缺失 BaseSource 上下文直接抛 typed RhinoHostFailure(UNSUPPORTED_RULE)；connect 可选 header JSON 解析失败时回退到无 override 请求，与固定上游一致，不发送空 header 覆盖。
- 回归：新增默认 Cookie helper fail-closed 测试、缺失 BaseSource context typed-error 测试和 connect malformed-header fallback 测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 341｜第三阶段 — 规则解析失败与请求错误码不再被静默降级

- 日期：2026-12-21；承接记录 340；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`RhinoSourceScriptRuntime` 的 `java.getString/getStringList/getElement/getElements` 回调把 `LegadoRuleExpressionDispatcher` 的 `EngineResult.Failure` 统一折叠成空字符串、空列表或 null；无效/不支持规则因此与合法规则无匹配混为一谈。固定上游 `AnalyzeRule` 不会把解析异常伪装成无结果。
- 根因二：`BadcatReadingEngineFactory.rethrowRequestFailure()` 根据 cause 类型重抛 `IOException/IllegalArgumentException`，丢失原始 `EngineErrorCode`；NETWORK 可能最终变成 PARSE，CANCELLED 也可能因 cause 缺失被误报为普通输入错误。
- 修复：所有 selector 回调对 dispatcher Failure 转换为 `RhinoHostFailure`，保留原始 code/message/cause；合法无匹配仍返回上游空结果。新增统一 `EngineResult.Failure.rethrowAsRhinoHostFailure()`，生产请求 helper 使用该入口保留 INVALID_SOURCE/UNSUPPORTED_RULE/NETWORK/RULE_TIMEOUT，并优先原样传播取消链。
- 回归：新增 selector 错误与 no-match 区分测试，以及请求错误 envelope 对四种错误码和 CANCELLED 的传播测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 340｜第三阶段 — 保留 Rhino 包装链中的宿主能力不支持错误类型

- 日期：2026-12-21；承接记录 339；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：部分 Rhino 宿主能力在未接入时按契约抛出 `UnsupportedOperationException`。异常经过 Rhino Java 调用包装后，`findRhinoHostFailure()` 只识别既有 `RhinoHostFailure`，导致外层运行时把该能力缺失误报为 `PARSE`。
- 修复：统一异常 cause-chain 扫描识别 `UnsupportedOperationException`，将其转换为带原始 cause/message 的 `RhinoHostFailure(UNSUPPORTED_RULE)`；已有显式 RhinoHostFailure 优先级不变，取消与超时检测顺序不变。所有 source host、HTTP helper 和 UI capability 的 fail-closed 入口共用该映射，不逐个添加表面包装。
- 回归：新增 `RhinoSourceScriptRuntimeTest.unsupportedHostCapabilityRemainsUnsupportedRuleThroughRhinoCauseWrappers`，从真实 Rhino Java helper 调用未连接的 ThemeConfig host，检查包装后的错误码、消息和原始异常 cause。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 339｜第三阶段 — 按固定上游 removeLoginHeader 清理共享域名 Cookie

- 日期：2026-12-21；修正记录 338 对清理语义的过度保守处理；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游证据：固定版本 `BaseSource.removeLoginHeader()` 在删除登录请求头后调用 `CookieStore.removeCookie(getKey())`。CookieStore 的键是注册域名，故清理一个 source 的登录头会删除该 source URL 对应的整个共享域名 Cookie 桶，影响同域名其他书源；这是明确的上游语义，不可改成静默保留 Cookie。
- 修复：仍只使用 `SharedPreferencesSourceCookieJarOwner` 的进程级唯一实例，不再构造第二个 jar；清理时通过 `removeForUrl(source.baseUrl)` 删除 URL 对应的持久 Cookie、会话 Cookie 和 WebView Cookie。确认文案明确提示同域名其他书源也会受影响。
- 回归：更新 `SourceCatalogDeletionLifecycleContractTest`，锁定 singleton owner、URL 域名桶删除、无第二 jar 构造及共享影响提示。
- 状态：SOURCE FIX + CONTRACT REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。记录 338 中“保留共享 Cookie”的实现决策由本记录纠正；记录 338 对第二 jar/无效 clear 调用的缺陷判断仍成立。

### 第三类专属编号 338｜第三阶段 — 修复单书源登录清理误操作全局 CookieStore

- 日期：2026-12-21；承接记录 337；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceCatalogActivity` 的“清除该书源登录信息”操作调用了未导入且无 `clear()` 成员的 `SharedPreferencesSourceCookieJar` 构造实例；该构造函数还会在 init 中 `CookieStore.install(this)`，会覆盖进程级 CookieStore backend。即使补齐导入/方法，也不能用 sourceId 清除 Cookie，因为固定上游 CookieStore 以注册域名全局共享，并非按 sourceId 隔离。
- 修复：清理动作只清除该 sourceId 的持久登录请求头/登录信息，不再构造第二个 CookieStore jar、不替换全局 backend、不清空其他书源共享 Cookie；确认文案与完成提示明确说明共享域名 Cookie 保留。
- 回归：扩展 `SourceCatalogDeletionLifecycleContractTest`，锁定单书源登录清理不构造新 CookieStore、不调用全局 CookieStore.clear，并明确保留共享域名 Cookie。
- 状态：SOURCE FIX + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不把本记录视为验证通过。

### 第三类专属编号 337｜第三阶段 — CookieStore 域名键遵循固定上游 @js: URL 解析

- 日期：2026-12-21；承接记录 336；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 336 只修正 `setWebCookie()` 的 transport origin。其余 CookieStore 读写、删除和请求合并仍经 `cookieStoreKeyForUrl()` 直接调用 OkHttp `HttpUrl` 解析；固定上游 `NetworkUtils.getSubDomain()` 会先调用 `getBaseUrl()` 剥离 `@js:` 载荷。对 `https://host@js:'data:...'`，本地普通 Cookie 路径仍可能把包装地址作为错误键，导致同一 transport host 的 cookie 读写/删除/请求合并不一致。
- 修复：`cookieStoreKeyForUrl()` 统一委托固定上游 `NetworkUtils.getSubDomain(value)`。普通 HTTP(S)、IP、无效/非 URL 合成键及 `@js:` 包装地址均沿用同一上游解析规则；响应 Set-Cookie 仍按实际 HTTP 响应 `HttpUrl` 归桶，不新增第二个持久化 owner。
- 回归：新增 `@js:` 包装地址与普通 transport URL 得到相同 registrable-domain 键的契约用例，并保留非 URL 合成键用例。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；SharedPreferences 单一持久层与上游 Room 的实现差异、真实进程死亡/重启及 WebView Cookie 全生命周期仍未验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 336｜第三阶段 — CookieStore WebView cookie origin 遵循固定上游 URL 解析

- 日期：2026-12-21；承接记录 335；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `CookieStore.setWebCookie` 使用 `NetworkUtils.getBaseUrl(url)`，该方法会先剥离 `@js:` 规则载荷，再提取 HTTP(S) transport origin。本地 CookieStore 曾用 `Uri.parse` 直接取 scheme/host/port；对 `https://host@js:'data:...'` 等合法书源地址，WebView cookie 写入 origin 会解析错误或被拒绝。
- 修复：统一改用与固定上游相同的 `NetworkUtils.getBaseUrl`，并使用上游 `splitNotBlank(";")` 分割 cookie 项；保留先清除 WebView session cookies、再逐项 setCookie 的既有行为。
- 回归：新增 WebView cookie origin 解析契约用例，覆盖 @js 包裹 URL、普通带路径/查询 URL 和非 HTTP(S) 输入。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；CookieStore 持久后端仍为 SharedPreferences，与上游 Room 的存储实现差异及真实进程重启/WebView 端到端生命周期仍未验证，PoC-3 仍 NOT APPROVED。

### 第三类专属编号 335｜第三阶段 — 修复纯 JS JsSourceEngine 根作用域 source 身份被导航代理覆盖

- 日期：2026-12-21；承接记录 334；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `JsSourceEngine` 为保留请求导航上下文新增独立 `sourceBinding: BaseSource`，但 `buildScope()` 将根作用域的 `source/sourceApi` 也绑定到该导航代理。固定上游明确绑定真实 `BookSource`；导航代理只应由 `java.getSource()` 和 Jsoup helper 使用。两种身份被折叠会使纯 JS 书源根作用域拿不到真实 BookSource 对象身份。
- 修复：根作用域 `source/sourceApi` 恢复绑定真实 `BookSource`；`java` 仍为当前 `JsSourceEngine`，`java.getSource()`、get/head/post helper 继续使用独立导航 `BaseSource`。
- 回归：新增差异身份测试，传入独立导航 BaseSource，并断言 source/sourceApi 与原始 BookSource 同一、getMainJs 可调用，java.getSource() 仍指向导航对象。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 与生产 nested AJAX/WebView 门禁状态不变。

### 第三类专属编号 334｜第三阶段 — 归档首次失败后的部分输出清理

- 日期：2026-12-21；承接记录 333；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：归档配额触发异常时，首次解压可能已写入部分 entry；旧逻辑直接抛错但留下稳定临时目录，同名后续调用可能误读部分文件。
- 修复：SourceScriptArchiveSupport.extract 记录目标目录是否预先存在；失败时只删除本次新建目录，保留原先已成功且可能被源脚本引用的稳定目录。新增累计预算超限后的部分目录清理回归。
- 同步修正 CookieStore Android 测试缺失的 toHttpUrl 扩展导入。未运行任何测试/编译/CI；生产 nested callback 仍关闭，PoC-3 NOT APPROVED。

### 第三类专属编号 333｜第三阶段 — 退役 Rhino 求值结束后残留的 BaseSource 导航与扩展回调

- 日期：2026-12-21；承接记录 332；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceLoginExtensions` 按书源长期复用，但每次求值都会把当前 Job、HTTP bridge、Jsoup/nested AJAX host 与登录/JS evaluator 闭包装入 source bridge 和 `SourceNavigationBoundBaseSource`。求值结束时原先只关闭 `httpBridge`，持久 JS scope 若保存旧 source wrapper，仍会保留已结束调用的上下文/闭包并暴露已关闭的 transport。
- 修复：增加 per-source `SourceNavigationRuntimeState`，所有 runtime-bound BaseSource wrapper（包括被 JS 持久变量留存的旧 wrapper）都通过同一状态动态读取导航 context、Jsoup、单条/批量 nested AJAX 与 batch provider。求值退出时，在关闭 HTTP bridge 的 finally 路径清空状态、回调和 evaluator，并重建空上下文 wrapper；旧 wrapper 不再持有本次求值的 Job/transport closures；本轮 nested AJAX host 已退役，其入口 fail-closed，wrapper 的 pinned source identity 仍保留。正常 WebView 等静态导航 wrapper 保持原有静态上下文路径。 同时删除没有任何读取调用点、却长期强引用每轮 `RhinoSafeSourceJavaExtensions`/`javaBridge` 的 `javaExtensions` map，避免额外保留已关闭 HTTP bridge 的回调闭包。
- 回归源码：新增 `SourceLoginSessionTest.retainedSourceWrapperRetiresInvocationCallbacksAndNavigationContext`，验证旧 wrapper 在退役前可使用本轮 host，退役后同一 wrapper 观察到空导航上下文、host 不可用、迟到调用 fail-closed，且 login JS evaluator 已清空。测试尚未运行。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；没有启用生产 nested AJAX/WebView，PoC-3 仍 NOT APPROVED。

### 第三类专属编号 332｜第三阶段 — 原子化验证取消与 UI 关闭回调交接

- 日期：2026-12-21；承接记录 331；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期。
- 根因：记录 331 修复了取消后 Activity 迟到绑定，但复查发现 `cancelVerificationAttempt` 原先先写入终止结果并 unpark 等待线程，再取得 UI 关闭回调。等待线程可能先醒来执行 `clearResult` 并清空回调，造成取消已结束请求却没有关闭已打开的验证码/WebView UI。
- 修复：现在在同一个 attempt 锁内原子完成取消结果发布与关闭回调摘取；释放锁后才 unpark 等待线程并执行关闭回调。这样 waiter 的清理即使立即发生，也不能抢先吞掉 UI 关闭动作。与记录 331 的迟到绑定检查共用同一 attempt 锁。
- 回归源码：新增并发回归，等待线程观察到取消结果后立即清理 attempt，断言 64 次竞争循环中 UI 关闭回调均在清理前被可靠摘取/调用；测试尚未运行。
- 状态：SOURCE FIX + CONCURRENCY REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；完整 Activity/WebView 生命周期仍未端到端验证，PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 331｜第三阶段 — 修复验证取消与 Activity UI 迟到绑定竞态

- 日期：2026-12-21；承接记录 330；归属第三类第 3 项 Rhino 扩展 API、BaseSource 与 JS 生命周期。
- 根因：验证等待线程被取消后会先写入终止结果并开始清理；验证码/浏览器 Activity 的 `onCreate` 可能随后才调用 `attachVerificationUi`。旧逻辑只检查 attempt 是否仍在 Map 中，可能在清理完成前把关闭回调挂到已终止 attempt，随后回调被清理丢弃，UI 与验证请求生命周期脱节。
- 修复：`attachVerificationUi` 在 attempt 锁内同时校验 Map identity 和 `result == null`；已结束或已被移除的 attempt 拒绝绑定，现有 Activity 收到 false 后立即 finish。取消与 attach 并发时，锁顺序保证要么取消取得并关闭已绑定 UI，要么迟到 attach 被拒绝。
- 回归源码：新增“取消先发生、Activity 后绑定”的用例，断言迟到绑定返回 false、不会保留关闭回调，并清理 attempt。测试尚未运行。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 330｜第三阶段 — 为 Legado 归档读取与解压补齐宿主资源配额

- 日期：2026-12-21；承接记录 329；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：归档 ABI、路径包含性和 native reader 已存在，但恶意/异常压缩包仍可通过大量 entry 或高压缩比数据消耗过量磁盘与内存；此前只限制网络归档输入大小，没有限制解压后的输出规模和 entry 数。
- 修复：`SourceScriptArchiveSupport` 新增可注入的 `SourceScriptArchiveLimits`，生产默认最多处理 10,000 个 entry（含目录），跨 entry 聚合解压输出上限 64 MiB。限制同时作用于文件解压和 JS entry 内容读取；超过限制抛出明确的 `ArchiveExtractionLimitException`，不静默截断。
- 回归源码：新增 entry 数超限、单个 entry 解压字节超限，以及多个 entry 累计超过总配额的测试。测试源码已写入但未运行。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/compile/CI/APK/emulator/device；不宣称 native packaging 或 Android fixture 通过。PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 329｜第三阶段 — 校正文件/归档能力清单并补强 CookieStore 生命周期回归

- 日期：2026-12-21；承接记录 328；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 按当前真实代码回查，文件/归档 ABI 已不是“缺失并应全部 fail-closed”：`RhinoSafeSourceJavaExtensions` 已提供 app-cache-relative `getFile/readFile/readTxtFile/deleteFile/getTxtInFolder/downloadFile/cacheFile`、ZIP/RAR/7z URL/hex entry helper 和 `unzipFile/un7zFile/unrarFile/unArchiveFile`；`FileSourceScriptLocalFileStore` 执行 canonical containment，`SourceScriptArchiveSupport` 使用 libarchive。旧 §18/§20 的“文件/归档 API 不存在”结论已由当前实现 supersede。
- 剩余差异明确保留：禁止任意绝对路径逃逸；网络归档输入受共享响应上限约束；解压后总字节数/entry 数配额尚未实现；native archive 依赖打包与 Android fixture 尚未执行。不能把文件/归档整项标成验收完成。
- 扩展 `SharedPreferencesSourceCookieJarAndroidTest`：验证独立 source-facing jar 对同一 registrable domain 共享 persistent/session cookie、模拟进程内存丢失后只保留 persistent cookie，以及删除 domain bucket 同时清理两层并调用 WebView remover。
- Cookie 持久层仍按既有 Room ownership 决策保留单一 SharedPreferences backend；这与 pinned Room backend 的差异已显式记录，不新建第二套 Cookie Room entity/store。当前新增用例仍未运行，不能证明真实进程死亡/重启和 WebView import/export 全链路。
- 更新 PoC-3 discrepancy/test map 与 §20 helper inventory，撤销过期的 file/archive C 类结论，并把实际已有测试源映射到 gate。仅 source/test/docs；未运行 Gradle/JUnit/instrumentation/compile/CI/APK/emulator/device；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 328｜第三阶段 — 补齐 BaseSource 委托 receiver 审计发现的归档/字体请求入口

- 日期：2026-12-21；承接记录 327。
- 对 `JsExtensions.kt` 中全部 `getSource()`、`context`、`getBatchContext()` 调用点逐一回扫后，发现记录 327 的 wrapper 覆盖清单还漏了 deprecated `downloadFile(content,url)`、ZIP/RAR/7z 字符串/字节入口、`queryBase64TTF` 和两个 `queryTTF` overload。它们内部会创建 AnalyzeUrl 或继续调用其他 helper，若仍委托给 original receiver，同样丢失导航绑定。
- 已为这些 overload 增加 `super<BaseSource>` wrapper override，保证 AnalyzeUrl 使用当前 bound source/context，字符串 archive helper 的后续字节读取也继续动态分派到 wrapper。新增反射契约测试，锁定 source-sensitive 上游方法的 wrapper override 清单。
- 状态：SOURCE + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；生产 nested host 仍不默认启用，PoC-3 整体门禁未通过。

### 第三类专属编号 327｜第三阶段 — 修复导航绑定 BaseSource 的 Kotlin 委托接收者丢失

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceNavigationBoundBaseSource : BaseSource by originalSource` 只覆盖了少量方法；未覆盖的 `JsExtensions` 默认方法由 Kotlin 委托转发到原始 BookSource 实例执行，默认方法内部的 `getSource()` 因而返回原始 BookSource，而不是导航绑定 wrapper。结果是普通真实书源的 `java.ajax/connect/webView/browser/login/header/download/cacheContent` 等路径可能丢失导航上下文，`java.ajax` 也可能看不到 wrapper 上的 `SourceNestedAjaxHost`，此前仅直接调用 `executeNestedAjax` 的测试无法发现该问题。
- 修复：对所有依赖 source receiver/navigation context 的上游默认方法显式通过 `super<BaseSource>` 在 wrapper 自身执行，包括 `evalJS`、请求头/登录脚本、ajax/批量 ajax/connect、WebView/verification/browser、文件下载缓存、`cacheContent` 和 UI 导航；未注入 Jsoup transport 时的 get/head/post fallback 也改为 wrapper 的上游默认实现。保留原始 BookSource 作为 identity owner，用于 `getSourceType`、`getSharedGlobalStateKey` 和 CryptoScope，避免 wrapper 类名改变书源类型/共享全局隔离键。
- 回归测试从真实公开 `bound.ajax(url, timeout)` 入口进入，断言 nested host 收到同一个 source-bound BaseSource；同时断言 wrapper 上 `java.getSource().getKey()` 与真实 source key 一致，且 `getSourceType()` 仍为 book。生产 nested host 仍受 PoC-3 门禁控制，没有因此默认启用。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不宣称 PoC-3 通过。

### 第三类专属编号 326｜第三阶段 — 真实 BaseSource / BookSource / JsExtensions 依赖闭合复核与身份回归

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对固定上游逐文件比对：本地 `io.legado.app.data.entities.BaseSource.kt` 与 pinned 上游逐字节一致；本地 `BookSource.kt` 与 pinned 版本的行为/字段一致（上游多一条未使用的 `AudioPlay` import）；本地 `JsExtensions.kt` 保留完整上游接口及默认方法，仅增加 source-aware nested AJAX host dispatch 和对应 call-timeout/nested-host 参数传递。不得把 `RhinoSafeSourceJavaExtensions : JsEncodeUtils` 误当作完整 source ABI：真实书源对象由 `BookSource : BaseSource : JsExtensions` 承载。
- 运行时身份链核对：`SourceLoginSession.materializePinnedSource` 从同一 sourceId 的原始 JSON 反序列化真实 `io.legado.app.data.entities.BookSource`；`getPinnedBookSource()` 返回真实 BookSource；`getPinnedSource()` 返回 source-navigation-bound `BaseSource`，其 `getSource()` 返回自身，保留导航上下文。普通书源根作用域绑定该 BaseSource；纯 JS 根作用域的 `source/sourceApi` 绑定真实 BookSource，`JsSourceEngine.getSource()` 仍返回导航绑定 BaseSource。
- 当前 `RhinoSourceHostCapabilities.currentBatchContext()` 与 `SourceLoginSession` batch provider 均为真实 `BatchContentContext?`，不是 `Any?`。此前审计关于当前 main 仍用 DTO source/sourceApi、batch context 暴露 Any? 的表述属于旧快照，现由本记录 supersede。
- 新增 `SourceLoginSessionTest.retainedPinnedSourceIsTheRealBookSourceAndNavigationViewIsTheRealBaseSource`，锁定真实类型、BookSource key/mainJs 和 BaseSource wrapper identity。该测试源码尚未执行。
- 状态：SOURCE PARITY CONFIRMED BY STATIC FILE COMPARISON + REGRESSION ADDED; NOT RUN。此记录关闭的是三个类型/身份闭合项，不代表 PoC-3 整体门禁通过。URL-option/HTTP/缓存/文件能力的剩余 A/B/C 差异、全部服务方法的生命周期映射和门禁测试执行仍须继续。未运行 Gradle/JUnit/编译/CI/APK/设备验证；无 workflow/服务器/原始 APK/原始数据改动。
### 第三类专属编号 325｜第三阶段 — 修正纯 JS 书源根作用域的 source/sourceApi 身份

- 日期：2026-12-21；基于前序记录 324；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `JsSourceEngine.buildScope`，纯 JS 书源的根作用域应绑定 `java=JsSourceEngine`、`source=BookSource`、`sourceApi=BookSource`；该引擎内部的 `sourceBinding` 才是带 navigation context 的 `BaseSource`，由 `java.getSource()` 和 Jsoup helper 使用。
- 本地运行时此前把 `activeBaseSourceBinding` 同时用作根作用域的 `source/sourceApi`，将纯 JS 源的 BookSource 身份折叠成 BaseSource wrapper。现在仅在纯 JS 根作用域绑定保留的 pinned `BookSource`；普通书源仍绑定活动 BaseSource，嵌套 AnalyzeUrl/login scope 仍使用 source-bound BaseSource，不改变网络导航 owner。
- 扩展纯 JS runtime 回归源码，检查根作用域 source/sourceApi 同一对象且可读取 pinned BookSource 的 `mainJs`，同时保留 java.getSource() 的导航绑定 key 检查。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备/真实书源验证；不宣称完整 BookSource/BaseSource/JsExtensions 类型迁移完成，也不通过 PoC-3 gate。无 workflow、服务器、原始 APK/数据改动。

### 第三类专属编号 324｜第三阶段 — 修复 java.ajax 超时请求与 source-bound BaseSource 上下文丢失

- 日期：2026-12-21；基于 main `223676723c6b0eeef06da2c2897235e0d7896cfe`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：普通生产组合根只注入 `sourceAjax = javaAjaxAdapter::execute`。`java.ajax(url, callTimeout)` 虽已进入 timeout-aware helper callback，但 nested host 未启用时却转向默认不可用的 `hostCapabilities.ajax`，绕过同一共享 AnalyzeUrl adapter；因此显式超时请求在正常生产路径中失败。
- 根因二：`executeJavaAjax` 调用可选 `SourceAjaxHostCall` 时把第二个参数固定传为 null，尽管当前 source runtime 已创建并持有 source-bound pinned `BaseSource`。这使 nested WebView 请求无法取得 source navigation context/header owner，并在 adapter 的 WebView 分支 fail-closed。
- 修复：新增 timeout-aware `sourceAjaxWithTimeout` runtime transport seam；两个生产 composition roots 均将其接到同一个 `LegadoJavaAjaxRequestAdapter.execute(..., callTimeoutMillis)`，未安装 nested host 时显式超时请求仍走共享请求策略和 transport。nested host callback 现在传递当前活动的 `activeBaseSourceBinding`，使 WebView/header/navigation 消费同一个 source owner。生产 `sourceAjaxHostCall` 默认仍关闭，nested URL-js/bodyJs/WebView 不会因此提前启用。
- 回归源码：新增无 nested host 时 `java.ajax(url, timeout)` 实际调用共享 timeout transport 的 runtime 测试；扩展 nested host runtime 测试断言收到正确 source-bound BaseSource；生产组合根契约测试锁定两处 timeout adapter 注入并继续断言默认 nested host 未接线。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/模拟器/设备/真实书源验证；不宣称通过 PoC-3 任一 gate。未修改 workflow、服务器、原始 APK 或原始数据。

### 第三类专属编号 323｜第三阶段 — 按 pinned AnalyzeUrl 契约校正递归 java.ajax 的 baseUrl 归属

- 日期：2026-12-21；基于 main `e3dec211d78d3b0d3cf82a1d26280bc21e906e34`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游复核：pinned `AnalyzeUrl.evalJS` 把 `java` 绑定为当前 AnalyzeUrl，但 `JsExtensions.ajax(url, callTimeout)` 创建新的 `AnalyzeUrl(url, source = getSource(), callTimeout = ...)`，没有传递当前 AnalyzeUrl 实例的 `baseUrl`；新实例的构造参数 `baseUrl` 因而使用默认空值。当前脚本的 `baseUrl` 绑定只服务当前 URL-option/bodyJs 脚本，不应被误认为递归 `java.ajax` 的继承参数。
- 纠正：撤销记录 321 对递归 `java.ajax` 强行继承 nested script baseUrl 的实现；递归 helper host dispatch 恢复使用当前外层 rule/source request baseUrl。记录 320 的 URL-option JS/bodyJs 仍接收解析后的 baseUrl，不受影响。
- 保留：记录 322 的 timeout-aware callback 统一有/无超时的 helper dispatch，并在 nested host 存在时传递精确 callTimeout；未安装 nested host 时仍走既有 source-host timeout fallback。
- 回归源码：调整递归 fixture，显式让 nested evaluator 内的 `baseUrl` 变为跨域 URL，但断言递归 `java.ajax('/inner', 4321)` 仍按 pinned source-owned helper 请求上下文使用 source rule baseUrl，同时保留 timeout 断言。未运行测试/编译。
- 边界：这是按固定上游源码纠正记录 321 的过度推断，不代表生产 nested AJAX 已启用；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 322｜第三阶段 — 带 callTimeout 的递归 java.ajax 保留嵌套请求上下文

- 日期：2026-12-21；基于 main `c6400fabfdeb7837eadf882e6f0ab9b6d2ad3c31`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 321 已让无超时的递归 `java.ajax(url)` 使用活动嵌套 AnalyzeUrl baseUrl；但 `java.ajax(url, callTimeout)` 仍直接绕过 helper 的 nested host callback，调用 `hostCapabilities.ajax`，导致嵌套请求的 URL-option、解析 baseUrl 和超时参数不能沿同一请求路径传递。
- 修复：增加可选的 timeout-aware AJAX host callback；运行时把有/无超时的 `java.ajax` 统一送入同一 request dispatch，nested host 存在时传递活动 baseUrl 与原始 callTimeout，未安装 nested host 时保留原有 source host timeout fallback。没有更改生产 nested AJAX 的启用状态。
- 回归源码：扩展跨域递归 AJAX runtime fixture，使内部脚本调用 `java.ajax('/inner', 4321)`，断言递归 host 收到跨域 baseUrl 和 4321ms timeout，外层请求仍无 timeout。未运行测试/编译。
- 边界：仅补齐 timeout overload 的 helper dispatch；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 321｜第三阶段 — 嵌套 AnalyzeUrl 递归 java.ajax 继承当前请求 baseUrl

- 日期：2026-12-21；基于 main `250fdc3a7492bcc5f73e66205221abe0fe7aac92`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl.evalJS` 将当前 AnalyzeUrl 实例作为 `java`，其 `baseUrl` 在 URL-option JS 中已由解析后的请求 URL 更新。嵌套脚本再次调用 `java.ajax(relativeUrl)` 时，运行时 helper callback 却捕获外层 `currentRuleBaseUrl`，使递归请求重新相对外层书源地址解析，丢失当前 AnalyzeUrl 请求上下文。
- 修复：在 source-aware Java helper 上下文中以可重入 ThreadLocal 保存嵌套 AnalyzeUrl 的活动 baseUrl；嵌套 JS 求值进入/退出时精确设置并恢复；递归 `java.ajax` 的 host 与 fallback transport 均使用活动 baseUrl。普通根规则的 `java.ajax` 仍回退原始 `currentRuleBaseUrl`，不改变 source 级别请求语义。
- 回归源码：扩展递归 nested AJAX runtime fixture：外层请求的 nested evaluator 切换到跨域 baseUrl 后，内部 `java.ajax('/inner')` 必须把该 baseUrl 传给下一层 host；同时验证递归 evaluator 的 scope 继承与退出恢复。未运行测试/编译。
- 边界：仅修复嵌套 helper 的请求上下文传递；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 320｜第三阶段 — 嵌套 AnalyzeUrl URL-option JS 与 bodyJs 的解析后 baseUrl 传递

- 日期：2026-12-21；基于 main `ff5cfa4a649178610aeaa12edcee04727ded64de`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl.analyzeUrl()` 先解析初始 URL 并更新实例 `baseUrl`，之后才执行 URL-option `js`；响应返回后执行 `bodyJs` 时也继续使用该更新后的 `baseUrl`。本地 `LegadoUrlResolver` 已产出解析后的 baseUrl，但 Java AJAX adapter 只把 script/result 传给 nested evaluator，runtime 因而回退到当前外层 rule baseUrl。跨域 URL-option 脚本会观察到错误的 baseUrl。
- 修复：引入带可选 baseUrl 的 nested evaluator ABI；adapter 将 `resolved.baseUrl`（缺省时回退请求传入 baseUrl）同时传给 URL-js 与 bodyJs；Prepared 请求保存同一脚本上下文 baseUrl。递归 AJAX 与批量脚本回传队列也保留该字段，仍在原 Rhino owner thread/Context 执行；URL 模板脚本仍使用 AnalyzeUrl 初始化阶段的原始 baseUrl。
- 回归源码：adapter 回归断言跨域 URL-js/bodyJs 获得 resolver 更新后的 baseUrl；现有 runtime/adapter 集成夹具同步传递该上下文。未运行测试/编译。
- 边界：生产 composition roots 的 `sourceAjaxHostCall` 仍关闭；不启用生产 nested AJAX，不通过任何 PoC-3 gate。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 319｜第三阶段 — 嵌套 AnalyzeUrl 默认绑定与递归 helper scope parity

- 日期：2026-12-21；基于 main `fdb2adfcdeb3b45670bfd622a9b196b290254247`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 318 修正了嵌套 java helper facade，但 child scope 仍从 caller 继承 speakText/speakSpeed、以空 map 代替 null 注入 infoMap，并暴露 sourceUrl/sourceId/sourceName/sourceApi 等非 pinned 字段；递归 ajaxRequest fallback 还保留另一套会复制 caller bindings 的 child-scope builder。嵌套 java.get/put 也错误复用了 source KV 语义。
- 修复：按 pinned AnalyzeUrl.evalJS 默认值建立唯一 child-scope builder；caller bindings 与 source-only aliases 不进入嵌套 scope；主 host 和递归 helper ajaxRequest 共用 evaluator。通过可重入 ThreadLocal 将嵌套 java.get/put 切换为 pinned request-local 默认行为，离开嵌套 scope 后恢复 source KV 行为。
- 回归源码：新增递归 nested AJAX、默认 null binding、caller binding isolation、request-local get/put 测试；修正所有旧式 5/6 参数 SourceAjaxHostCall lambda 到当前九参数 ABI。
- 边界：生产 roots 的 sourceAjaxHostCall 仍关闭；Java 绑定仍是 source-aware helper facade，不宣称完整 AnalyzeUrl request object ABI；PoC-3 六项门禁未通过。测试/编译/CI 未运行。

### 第三类专属编号 318｜第三阶段 — 嵌套 AnalyzeUrl 脚本绑定完整 Java helper

- 日期：2026-12-21；基于 main `b1866c7a6326a4ddc6d6f51065360de987ef0c26`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`evaluateAnalyzeUrlNested` 创建隔离子作用域时，把 `java` 绑定为根执行路径的 `activeJavaBinding`（普通源为 BaseSource，纯 JS 源为 JsSourceEngine）。但 pinned `AnalyzeUrl.evalJS` 的 `java` 是 AnalyzeUrl 的 JsExtensions helper 对象；BaseSource 不提供 `getString/getElements/setContent` 等 AnalyzeUrl helper，导致嵌套 URL-option JS 即使进入 opt-in host 也缺少实际可调用 API。
- 修复：嵌套 AnalyzeUrl scope 的 `java` 改用当前 source runtime 已构造的 `RhinoSafeSourceJavaExtensions` helper facade；`source` 与 `sourceApi` 继续绑定同一个真实、带导航上下文的 pinned BaseSource。未改变根 scope 的 `java` 身份，也未启用生产 nested AJAX。
- 回归源码：扩展真实 Rhino runtime nested-evaluation 测试，在嵌套脚本内调用 `java.getString(rule, content)`，同时保留 source identity、同线程/Context、外层词法隔离及 source Mutex 单次请求断言。
- 边界：这是嵌套 AnalyzeUrl helper surface 的真实调用链修复，不代表 AnalyzeUrl 所有 request-local `get/put` 状态语义或 PoC-3 六项门禁已闭合。生产 roots 的 `sourceAjaxHostCall` 仍保持关闭。测试/编译/CI 未运行。

### 第三类专属编号 317｜第三阶段 — 校正 Rhino 浏览器/验证/字体宿主的过期阻塞说明

- 日期：2026-12-21；基于 main b6be695553058e32c7214c1804eb52de89443b13；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：服务契约审计矩阵仍保留记录 290/294/302/304 之前的旧状态，错误地把 startBrowser/startBrowserAwait、浏览器验证、BottomWebViewDialog、QueryTTF 和单 URL Media3 播放入口列为未接通；SharedJsScope 段落也仍声称 BaseSource.getShareScope 与 BookSource identity 未迁移。BaseActivity 中同样留有过期的 browser verification fail-closed 注释。
- 修复：根据当前生产代码和现有生命周期契约测试，更新 WebView/browser/verification、font/media、JS binding、SharedJsScope 与 PoC-3 边界矩阵；修正 ActivitySourceVerificationUiHost 注释。明确仅嵌套 AnalyzeUrl URL-option JS/WebView 仍受六项 PoC-3 gate 控制，且 Android/UI E2E 未验证。
- 验证边界：本次仅静态对照当前实现和既有测试源码，没有运行 Gradle/JUnit/编译/CI/设备测试，不将源码存在等同于通过。

### 第三类专属编号 316｜第三阶段 — 无活动 runtime 时清除持久化 JS 键值状态

- 日期：2026-12-21；基于 main `6de7a21aca78100ed3366eacacda5252ea4713d6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceRuntimeRegistry` 只能清理仍存活 runtime 注入的 `SourceScriptKeyValueStore`。实际生产 `SharedPreferencesSourceScriptKeyValueStore` 将 `java.getString/putString` 状态持久化到 app-private preferences；当写入它的 runtime 已销毁时，删除书源仍会遗留 durable JS state。
- 修复：`SourceHelp.deleteBookSourceKeys` 在删除成功后直接调用 `SharedPreferencesSourceScriptKeyValueStore(appCtx).clearSource(key)`，随后清理持久登录会话和所有存活 runtime。此存储有明确 sourceId 分区；共享 ACache 与 app 外部缓存文件不是 source-owned，不在删除时全局清空。
- 回归：扩展删除生命周期契约测试，锁定无活动 runtime 时 SourceHelp 直接清除持久 JS key/value 和登录会话，并保留活动 runtime 清理。测试/编译/CI 未运行。

### 第三类专属编号 315｜第三阶段 — 确保无活动 Rhino runtime 时也清除持久登录会话

- 日期：2026-12-21；基于 main `23effad9235c12c7c971393b50b4b165073752a1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 312 的 runtime registry 会清理所有仍存活 runtime 所持有的登录 store，但持久 SharedPreferences 登录信息可能在创建它的 runtime 已销毁后继续存在。书源删除不能依赖恰好有 runtime 存活才能清除 durable login header/info。
- 修复：统一的 `SourceHelp.deleteBookSourceKeys` 在删除成功后直接清除 app-private `SharedPreferencesSourceLoginSessionStore` 对应 source key，再清理所有活动 runtime 的内存桥、source state 和其 store。两条路径幂等，分别覆盖 durable 与 live state。
- 回归：修正并扩展目录删除契约测试，分别锁定 SourceHelp 对持久 store 的直接失效，以及 Rhino runtime 对活动 store 的清理；记录 314 的目录页入口仍走统一 SourceHelp owner。测试/编译/CI 未运行。

### 第三类专属编号 314｜第三阶段 — 将书源目录删除入口接入统一 Rhino 状态失效链

- 日期：2026-12-21；基于 main `8e3c747985f14a960b31aa910a3b1505d671e9dd`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 312 已将 `SourceHelp.deleteBookSourceKeys` 接入所有活动 Rhino runtime 的状态清理，但实际书源目录页 `SourceCatalogActivity` 的“删除此书源”按钮仍直接调用 `catalog.remove(source.id)`，绕过 SourceHelp，导致已删除书源的 JS shared scope、运行时桥和登录会话可能残留。
- 修复：目录页删除改为在 IO dispatcher 调用 `SourceHelp.deleteBookSource(source.id)`；统一走 Room 删除、SourceConfig 清理、shared JS global 失效、所有存活 Rhino runtime 的 source-state 清理及 AppCacheManager 清理。SourceHelp 单源删除现在返回是否实际删除；不存在的书源不再触发无关状态清理。
- 数据边界：修正删除确认文案，明确共享域名 Cookie 遵循 pinned 全局作用域，不声称删除书源会删除共享 Cookie；收藏小说和阅读进度保持不变。
- 回归：新增目录页真实删除入口契约，锁定 Activity→SourceHelp→runtime registry 调用链、IO 调度及 missing-source no-op。测试/编译/CI 未运行；不宣称通过。

### 第三类专属编号 313｜第三阶段 — 修正 Java Helper ABI 冻结清单中的 BaseSource 与批量上下文返回类型

- 日期：2026-12-21；基于 main `74a83d22cc8d24ade2037bd69ba5967ae2fe8026`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 309/310 已将 `RhinoSafeSourceJavaExtensions.getSource()` 改为返回真实 pinned `BaseSource`，并将两个运行时桥的 `getBatchContext()` 改为真实 `BatchContentContext`；但冻结 ABI 资源仍保留旧的桥自身/泛型 Object 返回类型。现有 `LegadoJavaHelperAbiInventoryTest` 会因 expected/actual JVM signatures 不一致而失败。
- 修复：将三条冻结签名更新为 `BaseSource` 和 `BatchContentContext` 的实际 JVM 返回类型；不改生产调用行为、不扩大公开 API。
- 复核：逐一对照当前 Kotlin 声明、真实类型定义和 ABI inventory 反射测试过滤规则。未运行 Gradle/JUnit/编译/CI；因此记录为 SOURCE + CONTRACT RESOURCE UPDATED，NOT RUN，不宣称测试通过。

### 第三类专属编号 312｜第三阶段 — 将书源删除接入所有活动 Rhino runtime 的状态清理

- 日期：2026-12-21；基于 main `f7fd1b9e26eacde68bbae12fe97784c603a05563`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime.clearSourceState(sourceId)` 已清理 source-scoped Java/source/cache bridges、键值、文件缓存和登录会话，但全仓没有生产调用点；`SourceHelp.deleteBookSourceKeys` 只清理 SharedJsScope 与 AppCacheManager，长生命周期 runtime 仍可能保留已删除书源的内存桥接及持久状态。
- 修复：新增弱引用 `RhinoSourceRuntimeRegistry`，每个 runtime 初始化时登记；书源删除路径在删除后遍历所有存活 runtime，逐个执行既有 `clearSourceState`。清理错误聚合后回报，同时保证继续清理其他 source key 和 AppCacheManager 变量，不因单个清理失败跳过剩余项。
- 调用链回归：新增跨 runtime 实例的持久变量写入/读取/删除测试，以及 SourceHelp.deleteBookSourceKeys 到 registry 的真实调用点契约。弱引用避免 registry 延长 runtime 生命周期；RSS 删除仍使用其独立 RssSource 清理路径。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 311｜第三阶段 — 收紧 URL 确认页导出边界，防止伪造书源管理操作

- 日期：2026-12-21；基于 main `a646748146215bd87b0f2aab82e4ce7f4792893a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 风险：`SourceOpenUrlConfirmActivity` 原本 exported=true 且注册 legado/yuedu VIEW filter；加入 sourceOrigin/sourceType 后，外部应用可显式构造 Intent extras，伪造来源身份并触发禁用/删除来源动作。该 filter 又与正确的 `OnLineImportActivity` 重复。
- 修复：确认页改为 exported=false 并移除重复 VIEW filter；书源脚本由 app 内部 source host 显式启动确认页。公开 legado/yuedu deep link 统一由已有 `OnLineImportActivity` 处理，与 pinned 在线导入分发一致。外部应用不能再伪造 source management extras 进入确认页。
- 回归：扩展 URL host contract，断言确认页不可导出且无重复 filter，同时在线导入 Activity 仍保留 deep-link 声明。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/Manifest merge/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 310｜第三阶段 — 修正 java.cacheContent 对活动 BatchContentContext 的真实委派

- 日期：2026-12-21；基于 main `88f0c4fe22056f49ac66737fb5b06a2bf8863d1f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.cacheContent` 在取到当前 BatchContentContext 后直接调用 `saveContent`；本地 bridge 虽然已取得同一个 typed context，却丢弃它并转调 `RhinoSourceHostCapabilities.cacheContent`。生产 host 没有该 override，因此即使未来正确提供 batch context，调用仍会落入默认 UnsupportedOperationException。
- 修复：`RhinoSafeSourceJavaExtensions.cacheContent` 现在解包 Rhino Wrapper 后直接调用活动 `BatchContentContext.saveContent`；移除无上游依据且无生产 owner 的 host capability 假接口。非批量流程仍在缺少 context 时 fail-closed。
- 回归：更新 Rhino runtime 测试，不再用 fake host 的 cacheContent 假成功；测试现在提供真实 typed BatchContentContext 并断言调用进入章节身份解析/保存逻辑，同时保留 refreshExplore 回调断言。
- 阶段边界：实际批量 owner 将 BatchContentContext 注入当前 Rhino runtime 的完整调用链仍属于第三类第 5 项；本记录只修正第 3 项 Java helper 在 context 已存在时的委派语义，不宣称批量正文持久化端到端完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 309｜第三阶段 — 补齐 java.openUrl 来源上下文与书源管理生命周期

- 日期：2026-12-21；基于 main `f53d4bccd3f13ef693cace0eb383e5ef5d2cc278`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 不仅传递 URL/MIME，还将 sourceOrigin、sourceName、sourceType 交给 OpenUrlConfirmActivity，使确认页可显示来源并执行禁用/删除来源；本地 Java host 原先丢失了 source context，确认页也没有接入 SourceHelp 的来源管理动作。
- 修复：`RhinoSafeSourceJavaExtensions.openUrl` 现在把 source ID、raw JSON、navigation context、URL/MIME 一起传给 source-aware host overload；真实 host 从同一 pinned BookSource 恢复 name/type 并传入确认 Activity。确认页兼容本地与 pinned extra key，显示来源名称，并通过既有 `SourceHelp.enableSource/deleteSource` 执行禁用/删除；数据库操作放到后台线程，结果回到 UI 线程反馈。
- URI 边界修正：只有精确小写 `legado://` / `yuedu://` 前缀走在线导入入口；大小写不同的 scheme 按 pinned startsWith 语义进入普通外部链接确认，不再错误拒绝或误识别为在线导入。外部链接继续透传 MIME type。
- 回归：新增 Rhino bridge source identity/context forwarding 测试；扩展 host→confirm Activity→SourceHelp 管理动作契约；策略测试锁定大小写与导入/外链分支。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 308｜第三阶段 — 恢复 java.openUrl 的 pinned legado/yuedu 在线导入分发

- 日期：2026-12-21；基于 main `63b6ee9696cfcc1aaacf2c5b432cfcc07c7a1142`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 对 `legado://` / `yuedu://` URI 直接启动 `OnLineImportActivity` 并传递 data URI；当前 host 却把所有链接统一送入外部 URL 确认页，导致书源脚本通过 openUrl 触发 RSS、主题、书架、朗读配置等其他在线导入类型时无法进入既有导入分发器。
- 修复：`SourceExternalUrlPolicy.isPinnedOnlineImportUri` 精确复现上游大小写敏感的 startsWith 规则；真实 `SharedPreferencesRhinoSourceHostCapabilities.openUrl` 对这两类 URI 直接启动现有 `OnLineImportActivity` 并设置原始 Uri data；其他 URI 仍走 `SourceOpenUrlConfirmActivity`，保留外部链接确认边界及 MIME type。
- 调用链回归：新增策略测试覆盖 legado/yuedu、大小写和外部 URL；新增 host→OnLineImportActivity→intent.data/src/path 的 source contract，确保不是仅增加未接线 helper。既有 importer 已处理 bookSource、replaceRule、rssSource、theme、bookshelf、readConfig 等真实路径。
- 范围边界：第三类第 3 项仅负责 Rhino Java helper 的 openUrl ABI/路由；视频 overlay/GSY/选集等播放器规则属于第五类 PPRule，不得作为第三类第 3 项阻塞或重复计数。当前 source-aware Media3/PiP host 已保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 307｜第三阶段 — 接通 java.ajaxAll/ajaxTestAll 的 source-bound nested batch host 并保留 pinned host 生命周期

- 日期：2026-12-21；起始 main HEAD：`4c25e7d32fcda254da4a62f3d147a9279284cacc`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Rhino runtime 已创建 `SourceNestedAjaxBatchRequest` 并挂到 `SourceNavigationBoundBaseSource`，但实际 Java helper `RhinoSafeSourceJavaExtensions.ajaxAll/ajaxTestAll` 仍直接走简化 HTTP 回调，绕过 AnalyzeUrl URL option、nested js/bodyJs、skipRateLimit、test-mode 和 timeout 语义；同时 `getPinnedSourceForRuntime()` 返回的带 host wrapper 未写回 `activePinnedSourceBinding`，后续 navigation context / BookSource raw snapshot 更新又会重建无 host 的 wrapper，导致 Java helper 无法取得已安装的 batch host。
- 修复：扩展 `SourceNestedAjaxHost` 的 batch capability 与显式 dispatch；`RhinoSafeSourceJavaExtensions` 在 source-bound batch host 存在时，将 `ajaxAll` / `ajaxTestAll` 的 URL、skipRateLimit、timeout、isTest 交给同一 nested host，未安装 opt-in host 时保留既有 fallback，不绕过生产 gate。 `RhinoSourceLoginExtensions` 现在持有 runtime Jsoup/single-AJAX/batch-AJAX callbacks，并在 source model 或 navigation context 更新时重建完整绑定；`getPinnedSourceForRuntime` 同步更新 active pinned binding，确保 `java.getSource()` 与 Rhino `source` 指向同一 source-bound host。
- 并发/线程边界：批次 worker 只负责请求准备与 HTTP transport；URL-option js/bodyJs 通过 pending-script queue 回送到发起 Java helper 的 Rhino caller thread，并保留同一个 active Context。批次仍按 pinned threadCount 并发 transport；runBlocking 显式移除 source navigation context 的 ContinuationInterceptor，避免把 Rhino owner loop 派发到另一个 IO 线程。
- 回归源码：新增端到端桥接测试，验证 Java helper 的 ajaxAll/ajaxTestAll 使用真实 pinned batch host、保留结果顺序与 source identity、传递 skipRateLimit 和 test timeout，并在 navigation context 与 raw-JSON model 更新后仍保留 host callback；SourceNavigationBridge 测试显式锁定 batch-host capability。
- 边界：仅接通已有 opt-in host 的真实 Java batch 调用链；production `sourceAjaxHostCall` 默认仍关闭，PoC-3 六项门禁没有因此被标记通过，也没有启用 nested URL-js/bodyJs/WebView。未执行本地 Gradle/JUnit/编译/模拟器或 PoC-3 验收，未构建 APK，未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。
- CI 事故说明：早期分文件 Contents 提交意外触发了 13 个 push workflow runs（9 个 Legado Stage 1、4 个 Android debug）；其中 3 个 completed failure（`50687480269`、`50687628395`、`50687749383`），10 个 completed cancelled。未手动取消这些 runs；未检查失败日志，也不将它们视为授权验证或通过证据。后续带 `[skip ci]` 的原子提交未触发 workflow。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。

### 第三类专属编号 306｜第三阶段 — 修正 RSS 删除回归调用作用域并清理验证宿主生命周期陈旧引用

- 日期：2026-12-21；基于 main `fbbe6ba9585ad0203c9f5e228f04da53fbb97220`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：RSS 删除事务 helper 保持为 SourceHelp 的 internal 成员，单元测试显式通过 SourceHelp 调用；CacheManager 清理回调改用显式 lambda，避免对象 callable-reference 解析差异。验证 UI lifecycle 移除已删除 SourceVerificationActivity 的陈旧注释和无用 Intent import，并增加无残留引用断言。
- 状态：SOURCE + REGRESSION CORRECTION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；不宣称通过。

### 第三类专属编号 305｜第三阶段 — 接通 SourceHelp 的 RSS BaseSource 服务回调与 Room 生命周期

- 日期：2026-12-21；基于 main `c8cce57604471c1c554e3e9fcfc24297c3f4fb41`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：当前 SourceHelp 的 getSource(key,type)、deleteSource、enableSource、insertRssSource、deleteRssSource(s) 对 RSS 全部抛 UnsupportedOperationException；但应用已有唯一 Room owner 的 RssSourceDao/RssArticleDao 和 appDb facade，RSS 源及文章数据已存在。
- 修复：getSource(key) 在 BookSource 查找后回退现有 RSS DAO；类型化 lookup 直接按 SourceType 分流。RSS 插入复用 18+ 过滤并写入现有 DAO；启用/删除走 DAO；删除源与其文章在同一 Room transaction 中级联，并按 RssSource identity 清理 shared JS scope、清除 source variables。所有同步 DAO 访问统一切到 Dispatchers.IO；不创建第二套 RSS catalog/store。
- 回归：新增真实 SourceHelp DAO call-site contract；对删除事务的去重、源/文章原子删除、异常后状态失效和空输入 no-op 增加可执行单元测试源码。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器或真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 304｜第三阶段 — 防止 Application lifecycle host 覆盖 BaseActivity 的 pinned verification host

- 日期：2026-12-21；基于 main `c7fc99868071f7011c1bc05fb408843ac34099f3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：BaseActivity 在自身 onResume/onPause 已安装并清理完整的 ActivitySourceVerificationUiHost；Application.ActivityLifecycleCallbacks 的 onActivityResumed 随后又安装了另一套 host，覆盖 pinned browser/captcha/dialog owner。302 的 SourceVerificationActivity 也不应保留为第二套手工输入 UI。
- 修复：Application lifecycle callback 对 BaseActivity 明确跳过；仅为非 BaseActivity 的 AppCompatActivity 安装同一 ActivitySourceVerificationUiHost。BaseActivity 继续独占自己的注册/清理；registry 的实例身份清理保持不变。删除重复 SourceVerificationActivity 及 Manifest 声明。
- 回归：新增 lifecycle contract，锁定 BaseActivity skip、非 BaseActivity AppCompatActivity 使用 pinned host，以及重复 Activity 不再注册；原有 BaseActivity host 参数透传与 WebViewModel refetch/DOM result 测试保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器或真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 303｜第三阶段 — 闭合 java.ajax webJs fail-closed 与 dnsIp/type 真实请求投影

**状态更正（记录 304）：** webJs 现在仅在 webView=true 且存在 source-bound BackstageWebView host 时支持；webJs 单独使用仍 fail-closed。生产 roots 仍不启用 callback。


- 日期：2026-12-21；基于 main e7de68ad77a6ca03d1a7f8b3cf901109f6b8ef01；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现 adapter 虽然把 LegadoResolvedUrl 交给 SourceRequestFactory，但没有显式拒绝 webJs，存在静默忽略 WebView JS 的兼容性风险。现在 nonblank webJs 在请求构造/网络前返回 UNSUPPORTED_RULE；webView 仍由 SourceRequestFactory 的真实 WebView-host guard fail-closed。
- 确认 dnsIp/resolveIp alias 与 binary type 已通过 LegadoUrlResolver→SourceRequestFactory→SourceHttpRequest/共享 transport 实际投影，不再错误登记为 unsupported。IPv4-mapped IPv6 dnsIp 仍按 exclusions register 保持用户明确延期，不扩展支持。
- 新增 webJs no-network、dnsIp/resolveIp 透传、binary type HEAD→GET 规范化回归。测试/编译/CI/设备未运行。
### 第三类专属编号 302｜第三阶段 — 接通生命周期验证浏览器与验证码 UI host

- 日期：2026-12-21；基于 main 8a0ed58330bd9d7cd2f0fe2d4b49b114c109b13f；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceVerificationHelp 已有 verification-flight、attempt、cancel 与 browser/captcha 抽象，但 SourceVerificationUiHostRegistry 没有任何 Application Activity lifecycle installer，真实 BaseSource.startBrowser/startBrowserAwait/getVerificationCode/showBrowser 因无 host 而失败。
- 修复：新增 Application.ActivityLifecycleCallbacks，在任一 Activity resumed 时安装 ActivitySourceVerificationUiHost，paused/destroyed 时按实例安全清除；新增 SourceVerificationActivity 承载 WebView、动态 source headers、CookieStore→WebView cookie、WebView→CookieStore cookie 同步、preload JS/config、验证码图片与用户提交/取消。
- 生命周期修复：cancelVerificationAttempt 现在写入空结果并 unpark waiter，再关闭 UI；waitForVerification 能及时退出并在 finally 清理 attempt，不再等待五分钟超时。
- 回归：新增 registry replacement/clear 与 cancellation-unpark 测试；既有 VerificationFlightRegistry concurrency/abandon/failure tests 保留。测试/编译/API28/35/真实验证码源 E2E 未运行。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。未运行 Gradle/JUnit/模拟器/CI；未构建 APK、未访问服务器或真实书源。
### 第三类专属编号 301｜第三阶段 — 固定双 composition root request adapter parity

- 日期：2026-12-21；基于 main 30a874d645dc6af9e414654aa48123b43e355c64；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 将 BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 的 java.ajax adapter 创建统一到 createLegadoJavaAjaxRequestAdapter；两者分别使用原始 SourceRequestClient 与 SourceLoginSessionRequestClient 包装客户端，但 request preparation 共用同一实现和 limiter policy。
- 新增 SourceRequestPolicyCompositionParityTest，以两个不同 transport client wrapper 对同一 BookSource/URL option/显式 callTimeout 构造请求，断言完整 SourceHttpRequest 相等，并逐项锁定 callTimeout、read timeout、redirect、retry、body 与 header。
- 本记录不启用 production nested URL-js/bodyJs host callback；两根默认 sourceAjaxHostCall 仍为 null，待 PoC-3 六项门禁验证通过后另行授权启用。测试未运行。
### 第三类专属编号 300｜第三阶段 — 恢复 nested AJAX 的 PoC-3 生产启用门禁并统一双根 request adapter

- 日期：2026-12-21；基于 main 67d565785c5aa171c96bc9efd45019fd11392f49。
- 撤回未经六项 PoC-3 验证的生产 callback 注入；BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 默认保持 sourceAjaxHostCall=null，实际 BaseSource callback 仅在显式 opt-in runtime 下可用。
- nested URL-js/bodyJs 集成回归显式 opt-in；另加默认生产 runtime fail-closed/no-network 回归。两生产根统一通过 createLegadoJavaAjaxRequestAdapter 创建同一 adapter；新增双根 fail-closed contract test。
- PoC-3 六项门禁未执行/未通过，生产能力不得启用。未运行 Gradle/JUnit/编译/CI、未构建 APK、未访问服务器。
### 第三类专属编号 299｜第三阶段 — 修复视频播放列表绕过媒体 URL/header resolver 的调用链

- 日期：2026-12-21；基于 main `eacd6abceaeecd64c05496670deb3d11081d609d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：新接入的 JSON playlist 通过 `ExoPlayerHelper.getMediaSource` 创建 `MediaItem` 时，虽然编码了 source headers，但原方法仍使用裸 `DefaultDataSource.Factory(sharedNetworkDataSourceFactory())`，没有经过 `resolveDataSpec`，导致 playlist URL 的 header payload 不会被解包，source Referer/User-Agent/Cookie 等会丢失或变成错误 URI。
- 修复：playlist 现在与单 URL 使用同一 `resolvingDataSourceFactory(context.applicationContext)`，统一经过 cache、`ResolvingDataSource`、header JSON 解包及共享 `SourceRequestClient`；每个 playlist item 使用 `createMediaItem(uri, headers)`。
- 回归：新增 `ExoPlayerHelperTest.playlistMediaSourceUsesTheSameHeaderResolvingTransportAsSingleItems`，锁定 playlist data source resolver 与 per-item header payload 两个真实调用点；既有 `resolveDataSpec` 测试覆盖 URL/header 解包与 DataSpec 元数据保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。
### 第三类专属编号 298｜第三阶段 — 补齐视频播放列表、进度恢复与系统媒体控制

- 日期：2026-12-21；基于 main `9fc72d2471246c3d86bce096283537dd78e0710b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 在 296 的共享 Media3 播放入口上继续闭环：JSON URL 列表通过 `ExoPlayerHelper.getMediaSource` 生成 concatenated MediaSource，并将同一 source headers 应用于每个 playlist item；单 URL 仍使用带 headers 的 MediaItem。
- 新增按 sourceKey+URL SHA-256 隔离的播放位置保存/恢复（window index + position），播放结束清理进度；Activity stop/destroy 持久化并释放 player。
- 接入 `MediaSessionCompat`，同步 playback state/metadata，支持系统播放、暂停、seek、上一项/下一项控制；PiP 浮动模式保持。
- 仍未迁移 pinned `VideoPlayService` 的系统 overlay/前台通知、完整选集/播放规则/进度模型与 GSY 手势/特效；当前是 Media3 playlist + PiP + MediaSessionCompat 适配，不声称完整上游 UI 等价。测试/编译/设备/CI 未运行。
### 第三类专属编号 297｜第三阶段 — 闭合 BaseSource.ajax 实际入口、双 composition root 与 callTimeout

**状态更正（记录 300）：** 本记录实现的是可选 nested host seam；由于 PoC-3 六项门禁尚未获得实际通过证据，生产 composition roots 不安装 sourceAjaxHostCall。只有显式 opt-in 测试 runtime 会经过该 seam；生产默认路径继续 fail-closed。


- 日期：2026-12-21；基于 main `e15994317b816a0c4e1c479ad9dfb6c272c234d0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 纠正 295 的剩余接线缺口：`BadcatSourceHttpGatewayFactory` 默认 runtime 已注入 `createLegadoJavaAjaxHostCall`，但 App 实际使用的 `BadcatReadingEngineFactory` 会预先注入 runtime，导致 gateway factory 跳过默认 runtime 构造；App composition root 此前仍未安装 nested callback。
- 统一 `SourceAjaxHostCall` 六参数契约，新增 `callTimeoutMillis`，由 `createLegadoJavaAjaxHostCall` 透传到 `LegadoJavaAjaxRequestAdapter.prepare` 和 `SourceRequestFactory`。两套生产 composition root 现在都注入同一 callback；`SourceNavigationBoundBaseSource` 把 callback 接到真实 `BaseSource.ajax()` / `JsExtensions.ajax()`，无 callback 时仍 fail-closed。
- 回归：真实 factory nested URL/js/bodyJs 测试改为显式 `java.ajax(..., 1234)` 并断言 `SourceHttpRequest.callTimeoutMillis == 1234`；新增双 composition root 注入契约测试。SourceHelp 视频 header 解析也统一在保留的 source navigation CoroutineContext 下执行。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。Gradle/JUnit/编译/模拟器/CI 未运行；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED。
### 第三类专属编号 296｜第三阶段 — 接通 source-aware Media3 视频播放 UI owner（SOURCE + REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-21；基于 main `e917a9248ce173a930be8e895432e203f5d85136`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.openVideoPlayer()` → `SourceHelp.openVideoPlayer()` 在本地仍抛出 UI host 未安装；自定义 `RhinoSourceHostCapabilities` 也未实现 source-aware 播放宿主。已有 Media3 ExoPlayerHelper 和 SharedTransportHttpDataSource，但没有 PlayerView/UI owner。
- 修复：新增 `SourceVideoPlayerActivity` + `SourceVideoPlayerRequest`，使用已有 `ExoPlayerHelper.createHttpExoPlayer()` 和 `createMediaItem()`，所有视频请求继续走已安装的共享 SourceRequestClient；源动态 headers/login headers 与 CookieStore cookie 在启动前合并并传入媒体请求。Activity 生命周期释放播放器；`isFloat` 使用 Android PiP（API 26+）作为浮动播放适配。
- 调用链：`SourceHelp.openVideoPlayer` 实际启动 Activity；`SourceNavigationBoundBaseSource.openVideoPlayer` 在原导航 CoroutineContext 下调用 SourceHelp；`RhinoSafeSourceJavaExtensions` 的 fallback host 通过 source key/raw JSON/navigation context 还原真实 BaseSource 后复用同一 SourceHelp 播放入口。Manifest 与 `media3-ui:1.10.1` 已接入。
- 回归：新增 `SourceVideoPlayerRequestTest` 覆盖 source identity、headers、CookieStore 合并、PiP 标志和输入 map 不变性。此实现闭合单 URL 播放 UI/共享传输入口；完整 pinned `VideoPlayService` overlay、播放列表/选集、进度持久化、媒体通知/MediaSession 与 GSY 特效尚未迁移，不得宣称与上游视频系统完全等价。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。
## 第三类专属编号 295｜第三阶段 — 生产 java.ajax 嵌套 URL 模板与 js/bodyJs 接通

- 日期：2026-12-21；基于 main f935aa118a7c441829f787f715557000ea6570d3；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：RhinoSourceScriptRuntime 已预留 sourceAjaxHostCall，并有同一活动 Rhino scope 的 nested evaluator 与 suspend transport bridge；但 BadcatSourceHttpGatewayFactory 未注入该回调，导致生产 java.ajax 对 URL-option js/bodyJs 仍走 fail-closed adapter。
- 修复：新增 createLegadoJavaAjaxHostCall 并由生产 factory 注入；先用 LegadoEmbeddedUrlTemplate(analyzeUrlMode=true) 在当前 Rhino scope 展开嵌套 {{...}}，再执行 URL-option js（请求前）、一次受限/限速 HTTP transport、bodyJs（响应后）。嵌套脚本通过当前 evaluation 的 evaluateNested，不重新获取 source Mutex；仅网络段经 RhinoSyncHttpBridge 跨 suspend transport。
- 回归源码：新增真实 factory 端到端用例，覆盖 java.ajax 内嵌套模板 + URL js + bodyJs 的顺序和最终 URL；更新直接 adapter 的 HTTP 非 2xx 语义测试，遵循 pinned AnalyzeUrl 的 StrResponse body 返回行为。
- 安全边界：直接构造、未提供 nested host evaluator 的 adapter 仍对 js/bodyJs fail-closed；java.ajax 的 webView、dnsIp、resolveIp、binary type 等未支持选项仍不伪装完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 294｜第三阶段 — 接通 Rhino Java 浏览器/验证码宿主能力

- 日期：2026-12-21；基于 main `9841c315ee9b8f6c17b9c5013edf970b667c0d8e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 差异根因：`RhinoSafeSourceJavaExtensions` 的 `startBrowser/startBrowserAwait/getVerificationCode/showBrowser` 虽已暴露 API，但生产 `RhinoSourceHostCapabilities` 仍 fail-closed；且旧宿主调用没有把 source identity、source JSON 与导航 CoroutineContext 传入。
- 修复：新增 source-aware host overload 并从 Java bridge 透传 sourceKey/sourceRawJson/navigationContext；生产宿主接入 `SourceVerificationHelp`，分别走 WebViewActivity、验证码 Activity、Refetch AnalyzeUrl；`showBrowser` 走 BaseActivity 的 BottomWebViewDialog。同步恢复 `getReadBookConfig/getReadBookConfigMap/getThemeConfig/getThemeConfigMap` 的真实配置投影。
- 回归源码：新增 source-aware Java UI 参数透传测试；更新 Activity host 契约，确保 BottomWebViewDialog 由 UI 线程启动。
- 未迁移项：`java.openVideoPlayer` 仍缺真实视频播放器 UI owner，不能把当前 fail-closed 误报成可用；下一项差异为上游视频播放页面/播放器服务及其 source context 调用链。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 293｜第三阶段 — 恢复通用 BottomWebViewDialog 实际 UI 调用链

- 日期：2026-12-21；基于 main `3604d8fd3ecc80c894242caa2e49abda7d48afe7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 差异根因：`JsExtensions.showBrowser()` 与 `SourceLoginJsExtensions` 已调用 `BottomWebViewDialog`，但本地缺失该类，导致通用规则浏览器/登录弹窗调用链没有真实 UI owner；原有 `dialog_web_view.xml` 已存在。
- 修复：迁移 pinned `BottomWebViewDialog`，恢复 BottomSheet、PooledWebView acquire/release、WebJsExtensions bridge、preload JS、动态 HTML、文件选择/下载/图片保存、登录自定义按钮与 dialog 去重/生命周期；补齐 `ThemeOverlay.Legado.BottomWebViewDialog` 样式。
- 回归源码：迁移 `BottomWebViewDialogLifecycleContractTest` 与 `BrowserDialogRequestTest`，覆盖 dialog show/lifecycle、池化 WebView 释放、重复请求身份与行为。
- 这与编号 292 的 source-verification `WebViewActivity` 是两个独立 UI owner：前者用于通用浏览器/登录弹窗，后者用于书源验证流程。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 292｜第三阶段 — 接通书源验证的真实浏览器 Activity

- 日期：2026-12-21；基于 main `ea2aab291a8805740880bfdd64d9d9ad20dc92ed`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 现状差异：验证码 Activity 已接入 attempt-key 生命周期，但 `SourceVerificationUiHost.openBrowser()` 仍 fail-closed；pinned 上游使用 `WebViewActivity + WebViewModel`，负责加载 URL/HTML、源请求头、WebJsExtensions、CookieStore、保存验证结果及 refetch/DOM 两种回传方式。
- 修复：迁移 pinned `WebViewActivity`、`WebViewModel`、Activity 布局、菜单和刷新图标；注册 Manifest；BaseActivity host 在 UI 线程启动 WebViewActivity，并传递 URL/title/source key/name/type/saveResult/refetchAfterSuccess/html/verificationResultKey。Activity attach/finish 与 Model.setResult 继续使用 SourceVerificationHelp 现有 attempt-key 状态机。
- 回归源码：更新 host intent 契约测试，新增 Activity attach/checkResult、Model 双回传路径及 Manifest 注册检查。
- 边界：此项接通书源验证浏览器 Activity；独立 `BottomWebViewDialog` / 通用 rule `webView()` UI 不在本次声称范围内。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 291｜第三阶段 — 对齐 AnalyzeUrl 的非 2xx 响应语义

- 日期：2026-12-21；基于 main `83837cac3b368981f698eb373daafaef494e7ceb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- pinned `AnalyzeUrl.getStrResponseAwait()` 对 HTTP 4xx/5xx 仍返回真实 Response/StrResponse；只有 DNS、连接、TLS、超时等 transport 异常才抛出。此前 `LegadoJavaAjaxRequestAdapter.executeTransport()` 把所有非 2xx 都错误转成 `RhinoHostFailure(NETWORK)`，会丢失错误页正文并阻断 bodyJs。
- 修复：移除非 2xx 状态到 NETWORK host failure 的错误映射；保留 response status/message/body，bodyJs 在 503 响应后仍按一次 transport 正常执行。
- 回归源码：新增 HTTP 503 + bodyJs 测试，断言真实状态、状态文本、原始正文和处理后的正文；传输异常测试保持原样。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 290｜第三阶段 — 接通验证码 UI 宿主与 Activity 生命周期注册

- 日期：2026-12-21；基于 main `87dc9064a1b339a28602baf3807d706c49e391c8`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链核对：`SourceVerificationHelp.waitForVerification(useBrowser=false)` 已有按 attempt key 关联的等待/清理状态，`VerificationCodeActivity` 与 `VerificationCodeDialog` 也已迁移并会回写该 key；缺口是 `SourceVerificationUiHostRegistry` 从未安装 host，导致 `getVerificationCode()` 即使有完整 Activity/Dialog 也无法启动。
- 修复：BaseActivity 在 onResume 注册 Activity-owned host，在 onPause 按实例清理；host 将 imageUrl、source key/name/type 与 attempt key 传给现有 VerificationCodeActivity，并同步等待主线程 dispatch 结果以保留启动异常。openBrowser 仍显式 fail-closed，不伪装成验证码 UI 或外部浏览器。
- 回归源码：新增 BaseActivity host 生命周期与 Intent 参数契约测试；覆盖 Activity active/inactive 注册边界、验证码 attempt key 透传和 browser 未连接时的明确失败。
- 边界：只闭合 getVerificationCode 图片验证码 UI 路径；不宣称 startBrowser/startBrowserAwait、BottomWebViewDialog 或交互式浏览器已完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 289｜第三阶段 — 将嵌套 Rhino 上下文测试接入真实 source mutex 路径

- 日期：2026-12-21；基于 main `257dbd2415c158e43fd05dd942b01e0be5a81023`。
- 现有 `RhinoNestedEvaluationContextTest` 覆盖 Rhino 内核同线程/同 Context/lexical gate，但没有经过 `RhinoSourceScriptRuntime.evaluate()` 持有的 per-source Mutex。新增 runtime 集成测试，通过 `sourceAjaxHostCall` 的实际 nested-evaluator seam 执行 URL/body 阶段。
- 测试断言：嵌套执行保持同一 Rhino Context 与线程；child scope 可读取 response/baseUrl/source/java，但 caller lexical 与 child var 不泄漏；`onSourceEvaluationLockRequested` 仅触发一次；2 秒边界内完成，证明没有再次获取同一 source Mutex。
- 同步六项 PoC-3 gate 的 Gate 1 源码映射和证明条件。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器。

## 第三类专属编号 288｜第三阶段 — 修复规则 WebView 异步 JS bridge 的 Activity-null 生命周期断链

- 日期：2026-12-21；基于 main `6c913fe06a4a8395d535809daffa3ddb7cc1d684`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链核对：`AnalyzeRule` 以 `isRule=true` 创建 `BackstageWebView`；该宿主明确以 `activity=null` 创建 `WebJsExtensions`，但其 `request(funName,...)` 原先第一行要求 `activityRef.get()` 非空，否则直接 return。注入脚本的 `run/ajaxAwait/connectAwait/getAwait/headAwait/postAwait/webViewAwait/...` 都通过该 request 回调 Promise，因而规则 WebView 内异步桥接永远不回调，最终表现为规则 JS 超时。
- 修复：request 执行上下文优先使用 BackstageWebView 传入的活动 navigation Job；有 Activity 的常规宿主才回退到 lifecycleScope。请求在 IO dispatcher 执行，保留 CancellationException，完成/失败后通过 WebView.post 回到 UI 线程执行 JS bridge callback；宿主导航 Job 取消或 WebView 被替换后不再向旧页面回调。
- 回归源码：更新 WebJsExtensionsContractTest，覆盖 Activity-null 路径、navigation Job 绑定、取消保留、UI-thread post 回调，以及 BackstageWebView 实际传递 navigationContext。
- 边界：修复只闭合已存在的 isRule WebJsExtensions 异步请求生命周期；不启用 nested java.ajax 的 URL-option js/bodyJs，不更改六个 PoC-3 gate 状态，不扩展浏览器/验证码交互 UI。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 287｜第三阶段 — 补齐 Rhino 超时与中间 CancellationException 优先级回归

- 日期：2026-12-21；基于 main `4d104e084dbf9a990427417d1ca88f9ac4cab501`。
- 运行时先用 `currentCoroutineContext().ensureActive()` 判定真实 parent Job cancellation，再扫描 Rhino wrapper 全链路寻找 `TimeoutCancellationException`。这避免中间普通 `CancellationException` 抢先遮蔽真正的嵌套超时，也避免 parent cancellation 被误报为 RULE_TIMEOUT。
- 新增 `nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`：在 parent Job 仍 active 时，构造 Rhino IllegalStateException → 普通 CancellationException → TimeoutCancellationException 的链路，要求返回 RULE_TIMEOUT。同步更新六项 PoC-3 gate 对应测试名与审计说明。
- 现有 parent Job cancellation + nested timeout 测试保持，确保外部取消优先。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 286｜第三阶段 — 对齐 StrResponse 与 ajaxTestAll 错误语义

- 日期：2026-12-21；基于 main `25237df55cbd86ac9fac0ff7cb464af32f54eaf3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `AnalyzeUrl.executeStrRequest(isTest=true)`：正常 HTTP 500/503 仍返回带真实 code/message/body 的 StrResponse；仅传输异常转为 `StrResponse(url, exception.message)`，并把 legacy 错误码写入 callTime：SocketTimeout -2、UnknownHost -3、Connect -4、Socket -5、SSL -6、timeout InterruptedIOException -1、其他 -7。非 test 模式应继续抛出原始传输异常。
- 修复：`ajaxTestAll` 对每个 URL 单独捕获传输异常并生成上述 StrResponse，不再因单个失败取消整个测试批次；CancellationException 仍向外传播；普通 `ajaxAll` 保持异常传播。ReadingEngineFactory 的共享 HTTP 回调现在重抛底层 IOException/CancellationException/IllegalArgumentException，不再无差别包成 IllegalStateException。
- 回归源码：新增完整错误码矩阵、HTTP 503 状态保留、批次 URL 顺序，以及普通 ajaxAll 仍传播 SocketTimeoutException 的测试。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 285 补记 — host preference 接线校正

- `SharedPreferencesRhinoSourceHostCapabilities.threadCount()` 直接读取已安装的 `AppConfig.threadCount`；移除旧的 `SharedPreferencesSourceHttpSettings` 运行时字段，避免保留错误的独立偏好源。
- 同步更新服务契约矩阵中 worker-count 偏好源的描述：现在使用 `PreferKey.threadCount`，旧值仅在目标键不存在时迁移。

## 第三类专属编号 285｜第三阶段 — 将线程数与 User-Agent 设置接回 Legado 偏好源

- 日期：2026-12-21；基于 main `4e6eccbecbd85009a686d230916b456f3b938ded`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `AppConfig`：`threadCount` 读写 `PreferenceManager.getDefaultSharedPreferences` 的 `PreferKey.threadCount`（默认 32）；`userAgent` 读写 `PreferKey.userAgent`，空值回退到由 `BuildConfig.Cronet_Main_Version` 组成的默认 UA。此前 Badcat AppConfig 与 Rhino batch host 使用独立 `legado_http_settings`，导致 Legado 设置页与 JS `ajaxAll` worker count 不一致。
- 修复：AppConfig threadCount/userAgent 改为 pinned default preference；Rhino host worker count 直接读取 AppConfig；旧 `legado_http_settings` 中已保存的 threadCount/userAgent 仅在新偏好键不存在时迁移一次，不清除旧值。
- 回归源码：更新 Android preference tests，覆盖默认 32、旧值迁移、default-preference 写回、host 读取一致性和自定义 UA 迁移。
- 不新增设置 UI，不改源书源独立 header precedence。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 284｜第三阶段 — 对齐 Jsoup CookieStore 与请求代理边界

- 日期：2026-12-21；基于 main `6950240ef948e993ae14f313c82af188d7a8388d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 追踪 `SourceRequestFactory.create()` 发现它按 AnalyzeUrl 语义提取精确小写 `proxy` 头作为代理配置，并为非 URL source id 附加 AnalyzeUrl 专用 CookieStore namespace；但 pinned `JsExtensions.get/head/post` 直接把用户 headers 交给 Jsoup，使用域名 CookieStore，不使用 AnalyzeUrl source-key cookie namespace，也不读取 `proxy` 头作为 transport proxy。
- 修复：请求工厂增加可选 `extractProxyHeader` 策略，Jsoup 路径关闭该提取并保留普通 proxy header；Jsoup 请求选项清空 proxy 与 synthetic source-key cookie tag，仍保留域名 CookieStore 读取及 CookieJar marker 控制的响应保存。
- 同时保留网络失败的原始 IOException/CancellationException/IllegalArgumentException cause，不再统一丢失 cause 包成无 cause 的 IllegalStateException。
- 回归源码：新增请求工厂 proxy-header/source-key 清理测试；新增真实本地 HTTP 请求测试，确认 Jsoup 仍加载域名 cookie、但不混入 AnalyzeUrl source-key cookie；既有 AnalyzeUrl source-key 合并测试保持不变。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 283｜第三阶段 — 隔离 Jsoup 与 AnalyzeUrl 的请求头策略

- 日期：2026-12-21；基于 main `db3ab156f71322aa67b4daddcde5a60bb0920365`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 追踪共享 OkHttp client 的 application interceptor，发现其无条件追加 AnalyzeUrl/HttpHelper 专用的 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；pinned `JsExtensions.get/head/post` 直接使用 `Jsoup.connect()`，不经过该 HttpHelper 默认头层。
- 修复：通过 Jsoup 专用 request tag 跳过这组应用默认头；OkHttp 仍保留协议层必要的默认连接行为，书源显式请求头不受影响，AnalyzeUrl 原有头策略保持不变。
- 回归源码：扩展 Jsoup gzip transport 测试捕获实际网络请求头，确认不再注入 Keep-Alive/Cache-Control，同时保持 gzip 解压与原响应头。
- 另将 responseCharset 的静态 Charset 解码调用改为显式 lambda，避免 Java 静态方法引用的 Kotlin 编译歧义。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 282｜第三阶段 — 补齐 Jsoup 响应解析器与字符集行为

- 日期：2026-12-21；基于 main `fe883a108deba7389a993bdcda770fafbd71067a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 对照 `HttpConnection.Response`：响应 Content-Type 命中 XML MIME 类型时，默认解析器切换为 XML；`parse()` 从响应字节按 Content-Type charset 解码，并在 charset 未指定时保留 HTML/XML 自身的编码探测；`charset(String)` 会影响后续 `body()/readBody()`。
- 修复：响应适配器改为基于保留的解压后字节创建 Document，按 XML MIME 类型选择 Parser；body/readBody 根据可变 responseCharset 解码，不再固定返回 transport 预解码文本；StreamParser 同步选择 HTML/XML parser。
- 同时修正 281 的回归测试 HTTP 行结束符，并将新增请求标记字段移到 SourceHttpRequest 构造器尾部，避免改变既有位置参数含义。
- 回归源码：新增 Atom/XML 解析、StreamParser XML 解析、charset setter 解码测试；保留 gzip、2 MiB 上限与零超时回归。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 281｜第三阶段 — 补齐 pinned Jsoup HTTP 状态、压缩与响应上限语义

- 日期：2026-12-21；基于 main `8be429d12167ee5e9596ff45d8c056210f041f8f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 继续对照 `HttpConnection.execute()` 发现：默认 `ignoreHttpErrors=false`，状态码小于 200 或大于等于 400 会抛 `HttpStatusException`；Jsoup 默认对显式 gzip/deflate 响应解压但保留原始响应头；默认响应体上限为解压后的 2 MiB；`timeout(0)` 表示无限等待。此前共享 transport 接线没有完整承接这些默认语义，且新增的显式 gzip 默认头会绕过普通透明解压分支。
- 修复：BaseSource helper 对非 200–399 响应抛出同类型 `HttpStatusException`；请求标记区分 Jsoup 解压策略，显式 gzip/deflate 解压且保留 Content-Encoding/Content-Length，Brotli 不擅自解压；请求响应体按解压后 2 MiB 截断；允许 Jsoup timeout=0 映射到 OkHttp 无限 connect/read timeout。
- 回归源码：新增 BaseSource 404/302 行为测试；新增显式 gzip 头解压且保留响应头、2 MiB 响应上限和零超时测试。
- 边界：普通 AnalyzeUrl 显式 Accept-Encoding 仍保持原有压缩字节语义；普通透明 gzip/deflate/br 路径不变。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 280｜第三阶段 — 对齐 pinned Jsoup 默认请求头

- 日期：2026-12-21；基于 main `d2ac4867049078b91599efef0d0bc414957c1b82`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 对照 `HttpConnection.Request` 构造器：每次 `Jsoup.connect()` 默认带 `Accept-Encoding: gzip` 与 `HttpConnection.DEFAULT_UA`；随后 `headers(Map)` 以大小写不敏感方式替换同名默认头。此前共享 transport 接线只转发书源传入的 headers，导致无自定义 UA 时落到 OkHttp 默认 UA，且缺少 Jsoup 默认头。
- 修复：BaseSource 的共享 Jsoup callback 先注入 Jsoup 默认请求头，再按大小写不敏感规则覆盖用户传入值，最后保留 CookieStore marker；普通源与纯 JS 源继续走同一 RhinoSyncHttpBridge/SourceRequestClient。
- 回归源码：扩展普通源 GET/HEAD/POST 与纯 JS GET 测试，检查默认 UA/gzip 以及小写自定义 `user-agent`/`accept-encoding` 对默认值的覆盖。
- 边界：不改变普通 AnalyzeUrl 请求头策略，不引入第二 HTTP client。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 279｜第三阶段 — 将 pinned BaseSource 的 Jsoup 网络 helper 接入共享 transport

- 日期：2026-12-21；基于 main `9b532df43beb1367b81bf0e178f029de621e3a13`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链审查发现：正常源的 `java` 绑定是 pinned BaseSource；其继承的 `JsExtensions.get/head/post` 仍会直接调用 `Jsoup.connect`。runtime 虽已有 `sourceHttpRequestForJsoup` 和 `RhinoJsoupConnectionResponse` 共享 transport 适配器，但仅 `RhinoSafeSourceJavaExtensions` 使用它，实际 BaseSource binding 未接入。纯 JS 的 `JsSourceEngine` 也继承相同接口默认实现。
- 修复：request-context-bound `SourceNavigationBoundBaseSource` 增加同步 Jsoup callback，普通源 `get/head/post` 通过现有 `RhinoSyncHttpBridge` 调用 `sourceHttpRequestForJsoup`；保留显式 headers、enabledCookieJar marker、默认/显式 timeout 与 Jsoup `Connection.Response` 形状。无 runtime callback 的非运行时包装仍委托原始实现。runtime 的纯 JS `JsSourceEngine` 三个方法转发到同一绑定的 BaseSource。
- 回归源码：新增 runtime 集成测试覆盖普通源与纯 JS 源 GET/HEAD/POST、方法/body/headers、cookie marker、默认/显式 timeout，并断言 HTTP worker 不持有 Rhino Context。
- 边界：不创建第二 HTTP client；不启用 nested java.ajax URL-js/bodyJs/WebView；不据此宣称完整 BaseSource ABI 或 PoC-3 门禁通过。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未执行 Gradle/JUnit/编译/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据；全局编号保持不变。

## 第三类专属编号 278｜第三阶段 — 将批次预留与同步阻塞限流接入 BaseSource 入口

- 日期：2026-12-21；基于 main `5d9df2aaa14456b4c14c93c4d1669e20b4efcf1b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 277 后发现：接口层虽已增加 `reserveBatch`、`reserveBatchBlocking` 和 `acquireBlocking`，但生产包装器 `io.legado.app.help.ConcurrentRateLimiter` 仍将批次入口映射到普通 `acquire`，同步 `withLimitBlocking` 仍通过 `runBlocking` 调用 suspend 等待；新增契约没有进入真实 BaseSource 调用链。
- 修复：`getConcurrentRecord()` 现在调用共享 limiter 的 `reserveBatch`；补齐 pinned `getConcurrentRecordBlocking()` 并映射到 `reserveBatchBlocking`；`withLimitBlocking` 改为同步调用阻塞入口，不再包装 `runBlocking`。默认 `reserveBatchBlocking` 继续复用同一 `acquireBlocking`/source-key 记录。
- 真实调用链：`BookContent.analyzeContentBatch()` 与 `JsSourceBook.getContentBatchAwait()` 已调用 `getConcurrentRecord()`，现在进入批次预留契约；pinned `JsExtensions.get/head/post` 通过 `withLimitBlocking` 进入阻塞限流；批内 AnalyzeUrl/HTTP 请求仍各自调用同一个 limiter 的 `acquire`，不把批次预留误当成请求许可。
- 新增 app adapter regression，通过注入的记录型 limiter 锁定 batch/request/blocking 三条调用边界、source key/rate 透传和阻塞等待先于 block 执行。
- 边界：只接通既有限流契约，不提前实现第五项 `BatchContentContext` 生命周期，不更改 `ajaxAll(skipRateLimit)` 的显式绕过语义；不触碰 nested Rhino 生产 gate。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未执行 Gradle/JUnit/编译/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据；全局任务编号保持不变。

## 第三类专属编号 277｜第三阶段 — 补齐源限流器阻塞等待与批次预留契约

- 日期：2026-12-21；基于 main `bee14405a96cf926f46717a4dd3739b30a9c6463`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照上游 `ConcurrentRateLimiter`：除可取消的 suspend 等待外，还公开同步阻塞等待；批量正文流程先为整批预留一个书源频率名额，批内由书源发出的每个 AnalyzeUrl 请求仍独立限流。
- 修复：`SourceRequestRateLimiter` 增加 `reserveBatch` / `reserveBatchBlocking` 契约，默认复用同一 source-key 记录；增加 `acquireBlocking`，具体 Legado limiter 使用 Thread.sleep 等待并与 suspend 路径共享同一原子记录，不另建计数器。
- 新增回归源码：阻塞等待直到窗口滚动；批次预留与批内请求分别消耗名额；阻塞批次预留与阻塞请求共享同一 source 记录。
- 边界：只补齐限流器契约与行为，不接入 `BatchContentContext` 或提前实现第五项批量正文生命周期；`ajaxAll(skipRateLimit)` 仍只允许在对应重载显式绕过。测试/编译 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 275｜第三阶段 — 修正 java.ajax URL-option js 返回值语义

- 日期：2026-12-21；基于 main `2587da136d39ad4e54638379f0865d3393190b09`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `AnalyzeUrl`：URL-option `js` 仅在返回非 null 时以 `toString()` 替换 URL；不做 `trim()`，也不在该阶段拒绝空字符串。此前适配器多做了裁剪和空值拦截，改变脚本语义。
- 修复：回调改为可返回 null；null 保留原解析 URL，非 null 原样传给统一请求构造器，由后续 URL 构造边界报告非法值。
- 新增回归覆盖 null 保留原 URL、非裁剪结果保持原样。测试/编译 NOT RUN；不代表 PoC-3 gate 通过。生产 nested AJAX 接线继续保持关闭；未启动 CI、未修改 workflow、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 276｜第三阶段 — 补齐 nested java.ajax 应用层顺序与锁边界回归

- 日期：2026-12-21；基于 main `57352a860c00099e646866d2c6022007c0d3de81`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增 runtime-level seam regression，将真实 `RhinoSourceScriptRuntime` host callback 与 `LegadoJavaAjaxRequestAdapter`、fake request client 组合，验证 URL-js → transport → bodyJs 顺序；两个脚本阶段均回到同一活动 Rhino caller thread/Context；source-global 变更跨阶段可见；外层 lexical/result 不被覆盖；source Mutex 只请求一次。
- 仅测试源码，NOT RUN；不代表六项 PoC-3 gates 通过。生产 composition roots 仍未接入 `sourceAjaxHostCall`，nested AJAX/WebView 继续保持关闭；未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

> **第三类索引边界（权威）**：本索引只登记第三类 Legado 运行时任务。原生分页、Canvas 阅读器、阅读器字体/图片/高亮等记录已按原编号迁入 `02-READER-INDEX.md`，不计入第三类进度。第三类第六项是 Legado 宿主接入与引擎端到端验收，不包含 Badcat UI 或阅读器分页。

## 第三类专属编号 274｜第三阶段 — 对齐 BaseSource.evalJS 的 baseUrl 绑定语义

- 日期：2026-12-20；基于 main 877871d3ad9b98f75e685443e2db7679a25fc3cb；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `BaseSource.evalJS()`：绑定的 `baseUrl` 是 `getKey()`；pinned `BookSource.getKey()` 返回 `bookSourceUrl`。Badcat 的运行时模型以 `source.id` 表示该书源身份 URL，`source.baseUrl` 是请求解析基址，两者允许不同。
- 修复：`evaluateSourceHeaderScript()` 和当前 Rhino 调用内的 `createBaseSourceLoginScope()` 均将 BaseSource 脚本绑定改为 `source.id`；AnalyzeUrl 的请求基址和外部传入的 URL context 不变。
- 回归：将 BaseSource 测试夹具改为不同的 source identity/request base，验证 `source.getHeaderMap()`、`source.evalJS()` 和独立 header-script evaluator 均看到 pinned `getKey()` 值。
- 源码与回归已更新；测试/编译 NOT RUN。未启动 CI、未修改 workflow、未构建 APK、未访问服务器或原始 APK/数据。核心第三阶段仍进行中。

## 第三类专属编号 273｜第二阶段 — AnalyzeUrl.getErrResponse 保留原 URL 构造失败

- 日期：2026-12-20；基于 main 7e7482d2b32fc545ae3608b53286aa1e296a6d7a；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- pinned getErrResponse() 直接使用 Request.Builder().url(url)，非法 URL 会按 OkHttp 原样抛出异常。本地适配器此前捕获该异常并伪造 http://localhost/ 请求，改变了公开方法的失败语义。
- 修复：删除 localhost fallback，恢复直接构造原 URL；新增回归通过反射注入非法 URL，断言 IllegalArgumentException 继续传播。
- 测试/编译 NOT RUN；不代表第二阶段完成。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 272｜第二阶段 — AnalyzeUrl 二进制/流式请求复用 POST-or-GET 回退

- 日期：2026-12-20；起始 main 49d2c7a1c7c456dc4c2503970e515af7aee62f8b；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 对照 pinned getByteArrayAwait()/getInputStreamAwait()：两者均委托 getResponseAwait()，因此 URL option 的 HEAD 在这两个入口也必须回退 GET；POST 保持 POST。此前 269 只修复了 getResponseAwait() 本身，而两个二进制入口仍直接把 HEAD 传给 transport，留下同一语义缺口。
- 修复：ByteArray 与 InputStream 请求均采用同一 POST-or-GET 方法映射，同时继续使用共享 transport 的 caller-owned response；ByteArray 读完释放 owner，InputStream close 释放 owner，Data URI 快速路径和单次 source limiter admission 保持不变。
- 新增 live owned-response regression，覆盖 HEAD→GET 的字节数组与流式入口、POST 保持 POST、响应内容及 limiter 次数。测试/编译 NOT RUN；不代表第二阶段完成。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 271｜第二阶段 — AnalyzeUrl.upload 固定使用 urlNoQuery

- 日期：2026-12-20；基于 main 4c3a8a95483827390fbba2580b43ee2eb49c831b；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复查 pinned upload() 的 url(urlNoQuery)：当 AnalyzeUrl 原始方法不是 POST 时，urlNoQuery 在初始化阶段已移除 query；只有原始 POST 保留完整 URL。此前共享适配器虽修正了 headers/cookie/限流，但仍把 resolved.url 直接交给 factory，GET 配置的上传 URL 会错误保留 query。
- 修复：上传 request 使用 urlNoQuery 并清空 urlForScript，仍通过统一 SourceRequestFactory/SourceRequestClient；回归改用带 query 的 GET 配置并断言 multipart 上传 URL 不带 query。
- 测试/编译 NOT RUN；不代表第二阶段完成。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 270｜第二阶段 — 锁定 AnalyzeUrl 两条 HEAD 请求路径的差异

- 日期：2026-12-20；基于 main 589cc2579f9da576586ca19ba1e2c1e3c3aa5613；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 补齐双向回归：getResponseAwait() 对 HEAD 回退 GET；getStrResponseAwait(useWebView=false) 对 HEAD 保留 HEAD。此测试防止通用 request() 的局部 methodOverride 意外改变文本响应分支。
- 仅新增测试源码及文档；测试/编译 NOT RUN，不代表验证通过。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 269｜第二阶段 — AnalyzeUrl.getResponseAwait 的 HEAD 回退语义

- 日期：2026-12-20；起始 main e5006719b2204c1fca57ec5f11f6beb2eee136d3；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 对照 pinned getResponseAwait()：仅 POST 走 POST，其余方法全部通过 get(urlNoQuery, encodedQuery) 发出 GET；HEAD 仅在 getStrResponseAwait() 的文本响应分支显式调用 head()。本地 getResponseAwait() 此前把 HEAD 原样交给 transport，形成分支语义差异。
- 修复：仅 getResponseAwait() 构造请求时覆盖为 POST-or-GET；文本响应 HEAD 路径保持不变，限流与 Cookie 准备顺序不变。新增 live owned-response contract regression，验证 HEAD URL option 在该路径发出 GET。
- 测试/编译 NOT RUN；不代表第二阶段完成。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 268｜第二阶段 — AnalyzeUrl multipart upload 请求边界对齐上游

- 日期：2026-12-20；起始 main da6a19e0f7b8d97f136bb91a4e5059e0464522a6；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 对照 pinned AnalyzeUrl.upload()：上游直接调用 getClient().newCallStrResponse，不经过普通请求的 setCookie/headerMap 注入，也不获取 source 并发限流槽位。本地此前复用 request()，因此会附加 Cookie/headerMap 并限流，构成实际行为差异。
- 修复：上传继续使用唯一 SourceRequestFactory/SourceRequestClient；只保留 getClient 所需的 source proxy 元数据及 URL transport options，清空 HTTP headers，关闭 cookie jar，不调用 CookieStore、不获取限流槽位；同时保留共享传输层默认 User-Agent 注入（对应上游 HttpHelper interceptor），并保留 multipart 字段、文件/字节内容和 subtype。
- 扩展上传回归，断言 headerMap、URL-option headers、CookieStore/cookie jar 与限流器均不影响上传请求。测试/编译 NOT RUN；未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 267｜第二阶段 — AnalyzeUrl callTime 不计入并发限流等待

- 日期：2026-12-20；基于 main a353a2b46c5ee83ef9e00502fc92bdeb27c8e2c6；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 对照上游 AnalyzeUrl.getStrResponseAwait() → executeStrRequest()：上游先通过并发限流器，再在请求执行函数内合并 CookieStore，最后开始记录 callTime。本地适配器此前在限流之前启动计时，导致排队等待被错误计入网络耗时；并且限流异常落入 isTest 的请求错误转换范围。
- 修复：文本响应路径现在先获取限流槽位，再合并 CookieStore，之后启动计时并进入请求异常转换；skipRateLimit 仍只跳过限流。计时中的请求构造复用已准备的 Cookie header，不重复执行 CookieStore 合并。
- 新增 app contract regression，锁定 limiter → cookie setup → timer → response 的顺序。测试/编译 NOT RUN；不代表第二阶段完成。未启动 CI、未构建 APK、未访问服务器或原始 APK/数据。

## 第三类专属编号 266｜全局登记暂缓 — 第一阶段针对性验证前的编译缺口修复

- 日期：2026-12-20；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；起始 main `d6a4b8159f75b95474b5e2b6065bf725f8a932c5`。
- Run #506 在 `:integration-contract:compileKotlin` 暴露两个实际编译错误：`LegadoEmbeddedUrlTemplate` 引用了不存在的 `expressionCount`，并残留与现有上游兼容性测试相矛盾的模板/表达式/输出长度上限；`OkHttpSourceRequestClient` 将可空 `ResponseBody?` 传给要求非空 body 的 OkHttp builder。
- 修复：移除与 pinned AnalyzeUrl/RuleAnalyzer 测试语义冲突的本地模板长度、表达式长度、表达式数量和展开输出上限；保留模板解析、执行和原有模式分派。构造 raw response 时仅在原响应确有 body 时替换已消费实体，204 等无 body 响应保留合法的空 body 状态。
- 回归：已有模板测试覆盖 513 个表达式、超长表达式/模板和超长展开结果；新增 HTTP 204 无响应体测试，断言状态码、空文本、raw response 存在且 body 仍为空。
- 当前仅完成源码与回归测试修复；尚未执行 Gradle targeted tests/compile。Run #506 因上述编译错误在首个任务失败，后续步骤跳过。未修改 workflow、未启动/重跑 CI、未构建 APK、未访问服务器或原始 APK/数据。
- 第三类第一阶段仍进行中；本记录不代表第一阶段完成，也不分配全局登记号。

## 第三类专属编号 265｜全局登记暂缓 — ReplaceRule 上游导入兼容

- 日期：2026-12-20；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；起始 main `847249094601a9309011b98c1e1ce4de34421a19`；实现提交基于专属登记提交 `c473dac65f0400d74d82f6e1065332671bca59e8`。
- 已补齐旧版字段回退、缺失 ID 持久化、ID=0 本地生成、负 ID 保留、pinned Gson 类型转换和旧格式 enable 字段更新；导入数组按上游过滤无效正则，单对象保留非空无效规则。导入重复 ID 按输入顺序后项覆盖，已持久化文件仍校验唯一 ID。
- 新增 codec 回归覆盖 legacy/default/coercion/duplicate/invalid-array-vs-object/id 语义；新增 Android catalog 回归覆盖旧格式导入、重复 ID last-wins、ID=0 分配及 enable 更新。源码已提交；测试 NOT RUN。
- 第三类第一阶段继续进行；只更新第三类专属索引，不分配全局编号、不修改总登记簿。

## 第三类专属编号 264｜全局登记暂缓 — Book/SearchBook 动态默认值快照

- 日期：2026-12-20；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；起始 main `40cf9d826cfa071ed31a491cb706158968d3fc8d`；实现提交基于专属登记提交 `ae67efb01facc119192f135fc848bcedcafaa09a`。
- `Book.toLegadoBook(rawJson)` 与 `SearchBook.toLegadoSearchBook(rawJson)` 已接入现有 projection snapshot helper，防止上游动态默认时间字段在 no-op lossless encode 中被误判为编辑。
- 新增 mapper 回归：原始 wire 文本 no-op 精确保留；只编辑已知字段时保留未来字段，且不把原始 JSON 缺少的动态时间字段写入。源码与回归已提交；测试/编译 NOT RUN。
- 第三类第一阶段继续进行；只更新第三类专属索引，不分配全局编号、不修改总登记簿。

## 第三类专属编号 263｜全局登记暂缓 — 单书源 raw snapshot 查询

- 日期：2026-12-20；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8cca7b3fea0fe4709144ee62e92e868d6f5a7f6e`。
- `SourceHelp.getSource(key)` 原先调用 `catalog.all()` 扫描并验证全部书源。改为按 key 读取一个已验证的 Room raw snapshot，在 catalog mutex/迁移与单个 Room transaction 内完成 typed/raw identity 检查后映射为真实 runtime BookSource。
- 新增 source-contract 与 Room instrumentation regression：只读目标 source、隔离无关坏行、目标 typed/raw 不一致 fail closed。测试 NOT RUN。
- 第三类第一阶段继续进行；只更新第三类专属索引，未新增全局编号或修改总登记簿。

## 1902 — Add bidirectional lossless mapping for runtime BookSource (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `caef5ef567aaed8cc3a0bd42bda6531911ecb100`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第三类第一阶段：对照固定上游后，BookSource、Book、BookChapter、SearchBook 及六种书源规则模型的持久化构造字段均已逐项匹配；补齐此前缺少的实际 app-runtime `io.legado.app.data.entities.BookSource` ↔ `LegadoUpstreamBookSource` 双向映射。
- 映射覆盖 33 个书源字段和 Explore/Search/BookInfo/TOC/Content/Review 六种嵌套规则。运行时 BookSource 不持有 raw JSON；编辑既有记录时必须传入原始 companion-row 快照，再由 `LegadoUpstreamModelJson.encodeLossless` 合并已知字段变更并保留未知顶层/嵌套字段。
- 新增 app 单元回归源码：全字段映射、六类未来规则字段、未知顶层字段、修改后重新解码、无修改时精确保留原始 JSON 文本。测试/编译未运行；未执行验证、CI、工作流修改、APK 构建、服务器访问或原始 APK/数据操作。
- 状态：第一阶段进行中；本记录只关闭 BookSource 映射缺口，不代表官方模型与无损序列化阶段整体完成。

## 当前下一步（record 1819 后）

1. 对照固定上游 `SimulationPageDelegate` 实现真正的原生 Canvas 页面卷曲；Simulation 当前仍保留 WebView fallback。
2. 完成 `doublePageHorizontal` 配置、半宽测量、左右栏合页、leftLineSize/ReviewColumn 归属、双栏绘制/触摸/图片点击与 UTF-16 进度映射；双页尚未实现。
3. 补齐 HTML/CSS 与 font-provider、图片/标题图片/ZhLayout 的 metric/padding、image-placeholder 高亮绘制/间距与完整 HighlightSpacing。
4. record 1819 已把 pinned ScrollPageDelegate/ContentTextView.scroll 的变量页高连续滚动接入真实 Canvas 调用链，并接入滚动进度、source-map、朗读定位、章节位置保存/恢复；纯几何断言已通过，JUnit/Gradle/Android/API28/35 尚未执行。
5. 第三类全部闭合后再执行 API 28/35、第一层与真实章节端到端验收；不得把源码存在视为验证通过。

## 1671 — Refresh retained Rhino source-bridge callbacks on every invocation (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `69e23bdaaa182af3dc17b800a075c36917e17584`。
- Confirmed `sourceExtensions.computeIfAbsent(source.id)` intentionally retains the source bridge so the concrete pinned BookSource identity and source session survive repeated evaluations. However, the bridge's header, login-default, login-runner, evalJS, Login UI v2/action, refresh and batch-context callbacks were closures created inside the first `evaluateInternal` call. Later calls refreshed the source model and navigation context but left those invocation-local callbacks attached, so a repeated source ID could reuse stale scope/host capabilities.
- Added one immutable, volatile evaluation-callback bundle and replace it on every source invocation while retaining the same source bridge and unchanged raw-JSON BookSource identity. The retained BaseSource view now uses a stable batch-context provider that resolves through the latest callback bundle. Added a regression source that reuses one source ID across calls while changing host capabilities and the dynamic header rule; it asserts the second invocation uses its own host and header callback.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default reader UI and original APK/data remain untouched. This closes callback freshness only; Phase 3 remains open.
- Next: continue the real pinned pagination producer. Keep ChapterProvider review count/key inputs bound to the exact book/source/chapter and request version; thread a complete immutable layout context through the pinned TextChapterLayout/entity/column closure; inject bounded read-only image dimensions; derive offsets only from generated TextPage.chapterPosition. Do not revive the removed unconsumed review-summary shortcut or use empty/DTO columns. Preserve the default WebView UI.

## 1670 — Verify pinned mainJs lifecycle across pure-JS and BaseSource entry points (PHASE 3; REGRESSION SOURCES ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 6df134ea1d37bbf105f732d0ac0a085aa7214bc2。
- Compared pinned JsSourceEngine, BaseSource.evalJS, AnalyzeUrl and login paths against current main. Pure-JS function calls create a fresh scope and execute mainJs once; ordinary BaseSource helper/header and AnalyzeUrl scopes do not auto-run mainJs; Login UI v2 composes the raw mainJs prefix with its render/action call; legacy dynamic login defaults evaluate getLoginJs() and the inline UI script in one scope.
- Added focused regression sources for direct pinned JsSourceEngine fresh-scope behavior, BaseSource evalJS/header isolation, legacy dynamic login defaults using pure-JS mainJs, and Login UI v2 action single execution. Existing coverage already exercises root invocation count, AnalyzeUrl isolation, Login UI v2 render, source-global cleanup, jsLib refresh and remote-library cache invalidation.
- No confirmed production execution-order defect was found, so production runtime code was not changed. The startsWith(mainJs) guard is retained because the Login UI v2 service composes the exact raw mainJs string at the start of its script; changing the execution order would risk duplicate top-level lexical declarations.
- Regression sources NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Existing reader UI and original APK/data remain untouched.
- Next: continue the remaining Phase-3 source snapshot, scope invalidation and concurrency/cancellation boundaries, then resume the real pinned pagination producer. Phase 3 is not complete and no validation gate is claimed.

## 1669 — Key CryptoJS shared scope by the retained upstream BookSource identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `950c0df2833f185db687ab687dcd9eea8809540f`。
- The source runtime previously selected its no-jsLib CryptoJS scope before resolving the retained upstream `BookSource`, using the app transport DTO as the identity owner. Pinned `SharedJsScope.getCryptoScope` keys by object identity plus thread, and upstream `BaseSource.evalJS`/`JsSourceEngine` pass the retained upstream source object.
- Scope selection now occurs after `RhinoSourceLoginExtensions` resolves the retained concrete `BookSource`; the shared-scope selector uses that model as the CryptoScope owner, falling back to the transport model only when no pinned model can be materialized. Each invocation still receives a fresh child scope; jsLib and per-source global-state chaining are unchanged.
- Added a focused manager/selector regression source proving two distinct transport snapshots for one retained source reuse the same identity-keyed CryptoJS scope. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. Reader UI and original APK/data untouched.
- Next: verify mainJs runs once per pure-JS invocation and remains absent from AnalyzeUrl/BaseSource helper scopes, including nested login UI calls, then close remaining source scope invalidation boundaries.

## 1668 — Invalidate source globals across runtime instances (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7971a3a8cbd812f6404b93a856c0abfc1d40de05`。
- Removed the per-`RhinoSourceScriptRuntime` source-identity registry from shared-global cleanup. `clearSourceState(sourceId)` now derives the pinned `BookSource` class identity and MD5 source-key hash directly, then calls `ScriptBindings.removeSharedGlobalStatesBySource`. This matches the process-global `SharedJsScope`/shared-generation ownership and does not depend on which runtime instance originally evaluated the source.
- Added a regression source where runtime A creates and reads a source global, runtime B clears that source, and runtime A must then observe `undefined`. Existing process-wide per-source mutex fencing remains unchanged.
- This closes cross-runtime cleanup visibility only; it does not claim the full jsLib/mainJs lifecycle or source-isolation workstream complete. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. UI and original APK/data untouched.
- Next: verify mainJs runs once per pure-JS invocation and remains absent from AnalyzeUrl/BaseSource helper scopes, including nested login UI calls, then close remaining source scope invalidation boundaries.

## 1667 — Bind upstream CookieStore and CacheManager globals in Rhino scopes (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `620d579e07a83ead9c6af7f42dff0d5fa5f8260c`。
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `cache` to the process-global pinned `CacheManager` object after installing the app-owned `RhinoSourceCacheExtensions` backend. The global object identity and overload surface now match BaseSource.evalJS/JsSourceEngine; the backend remains serialized by the existing CacheManager execution lock and backed by the shared app-global stores.
- When the app factory has installed the stable `SharedPreferencesSourceCookieJar` backend, Rhino scopes bind `cookie` to the pinned process-global `CookieStore` object. Direct runtime/test construction without an installed global backend retains the explicit `RhinoSourceCookieExtensions` fallback. The new `isInstalled/currentBackend` accessors are internal lifecycle probes; they do not expand the JS API.
- This restores the full CookieStore helper surface and cross-source registrable-domain cookie semantics without creating a second cookie owner. The cookie jar remains installed by the single factory-owned backend; CacheManager continues to use the app-global key/value and file stores.
- Added a regression source proving the installed CookieStore and CacheManager globals are the objects exposed to JS. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data and reader UI untouched.
- Next: close `jsLib/mainJs/shared scope` lifecycle and source isolation without changing the established source execution order.

## 1666 — Bind java to pinned BaseSource/JsSourceEngine with shared source identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1bdecf335db504435d6f3f13d8356963147998de`。
- Ordinary BookSource rules now bind `java`, `source`, and `sourceApi` to the same retained, context-bound upstream BaseSource view. Pure-JS sources bind `java` to the pinned `JsSourceEngine` and bind `source`/`sourceApi` to that same BaseSource view; `JsSourceEngine.getSource()` returns the view.
- `JsSourceEngine` now accepts an optional BaseSource binding and typed batch-context provider. Its function scope uses the shared source binding, propagates its navigation context, and returns its active per-call batch context before falling back to the host provider. Existing two-argument constructors retain their previous defaults.
- The custom `RhinoSafeSourceJavaExtensions` remains an internal host/fallback bridge only when no retained raw-JSON source model is available; it is no longer the normal JS `java` object. The current cookie/cache global variables remain separate host bridges and are the next lifecycle gap.
- Typed `BatchContentContext`, navigation suppression, NativeBaseSource property restrictions, and source snapshot invalidation are preserved. No production batch owner or Phase 5 cache/save semantics are claimed. UI, search/detail/catalog/content order, and the default WebView reader are unchanged.
- Added regression sources for pure-JS engine binding and typed batch-context propagation. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1665 — Preserve typed BatchContentContext on the retained BaseSource view (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88bac8cd47fcb43e70c1f574d25e3bba31e3810c`。
- `SourceNavigationBoundBaseSource` now carries an optional typed `BatchContentContext` provider and overrides `getBatchContext()`; `RhinoSourceLoginExtensions` passes its existing provider into the retained BaseSource view. This preserves the 1662 typed boundary on the real object returned by `source`, `sourceApi`, and `java.getSource()`.
- `withSourceNavigationContext` still returns the original source unchanged for ordinary WebView calls with no suppression marker and no batch provider. The Rhino source session supplies its provider, so its BaseSource view is context-bound even when the current provider returns null.
- Unchanged raw JSON keeps the concrete BookSource model and current binding stable until the navigation context is refreshed; a changed raw snapshot replaces the concrete model. `clearSourceState` remains the eviction boundary.
- This does **not** create a production batch owner or claim Phase 5 cache/save semantics are complete; the provider remains the existing host capability callback and may return null. The next step is to bind `java` to the pinned BaseSource/JsSourceEngine implementation without dropping this typed context or source navigation behavior. Reader UI and feature order are unchanged.
- Added a regression source proving the retained BaseSource view exposes the same typed batch context. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1664 — Bind one retained pinned BaseSource object to source/sourceApi (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15625614d39f5d9a4fb5545e48bcc8cdb9f78992`。
- `RhinoSourceLoginExtensions` now materializes the actual `io.legado.app.data.entities.BookSource` from the current engine descriptor's retained `rawJson`, validates `getKey() == source.id`, and retains that concrete model while the raw-JSON snapshot is unchanged. A changed snapshot replaces the model; `clearSourceState` already evicts the per-source bridge and therefore releases this retained identity.
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `source` and `sourceApi` to the same context-bound upstream `BaseSource` object. `java.getSource()` returns that same object instead of the custom helper bridge. Missing raw JSON does not fabricate a reduced model: source/sourceApi and getSource remain null, while the existing java helper bridge remains available.
- Replaced the anonymous navigation delegate with named `SourceNavigationBoundBaseSource`; its `getSource()` returns itself and it retains the active navigation context while preserving the pinned navigation suppression callbacks. Registered `NativeBaseSource` wrapping for both concrete BookSource and the navigation-bound proxy, preserving hidden `setX` methods and writable `variable`.
- This closes the retained BaseSource identity seam for `source`/`sourceApi` and `java.getSource()`; it does **not** claim the custom `java` object is already the complete upstream `JsExtensions` implementation or the pure-JS `JsSourceEngine`. Those ABI/lifecycle differences remain open. Search/detail/TOC/content order and the default WebView reader UI are unchanged.
- Added regression sources for snapshot identity reuse/invalidation, navigation-proxy self identity, and runtime source/sourceApi/getSource handoff. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1663 — Apply pinned NativeBaseSource property semantics to the Rhino source bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ea309713fb6afa5c6347f0f52c93fbf5c32b05a3`。
- Ported the pinned `io.legado.app.help.rhino.NativeBaseSource` wrapper and registered its factory for the active `RhinoSafeSourceJavaExtensions` bridge in `RhinoWrapFactory`. Source properties remain readable, ordinary `setX` methods are hidden, arbitrary property writes are ignored, and the special `variable` property still routes through `setVariable`.
- Added a Rhino regression source proving that assigning `java.loginUrl` does not mutate the source context, `java.setLoginUrl` is hidden, and `java.variable` remains writable.
- This closes the BaseSource JavaScript property-access wrapper seam only. It does not claim the custom bridge is now the concrete upstream `BaseSource`/BookSource object, does not close the complete `JsExtensions` ABI or source object identity, and does not change search/detail/TOC/content execution order or the default WebView reader UI.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1662 — Preserve the real BatchContentContext type across the Rhino host bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1b504f243ebf5f2380e650dd54efd8d17c0221ad`。
- Replaced the Phase-3 Rhino host bridge's erased `Any?` batch-context contract with the existing real `io.legado.app.model.BatchContentContext?` type across `RhinoSourceHostCapabilities`, `RhinoSourceLoginExtensions` and `RhinoSafeSourceJavaExtensions`. The typed value now crosses the complete context-provider chain without casts or marker objects.
- Updated source-contract regressions to construct and return a real BatchContentContext instance. `cacheContent(chapter: Any?, content)` remains intentionally unchanged because the pinned public JS ABI accepts a wrapped chapter object or URL-like identifier; batch cache/save semantics remain Phase 5.
- This closes only the erased batch-context type seam. It does not migrate the complete `BaseSource`/`JsExtensions` ABI, change the current `java`/`source` object identity, or wire a new production batch-context owner into the Rhino host. The existing WebView reader UI and search/detail/TOC/content operation order are unchanged.
- Regression sources are present but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.

## 1576 — Migrate RSS feed fetching, rule parsing and paginated article content

- 日期：2026-12-18。
- Migrated pinned `Rss`, `RssParserDefault` and `RssParserByRule`. Feed retrieval and article-content requests now use the existing `AnalyzeUrl`/shared request runtime, source-scoped `RssSource`, `RuleData`, `AnalyzeRule` and `StrResponse`; login-check JS, error-response fallback and redirect diagnostics retain pinned behavior.
- Restored default XML item parsing and rule-based article field extraction (title/date/description/image/link), next-feed-page URL resolution, article type metadata, reverse ordering, sequential content-page traversal with visited-URL loop protection, and bounded concurrent multi-page content fetching through the already-present `FlowExtensions.mapAsync`. No new HTTP client, cookie store, parser engine or RSS persistence owner was created.
- Migrated the pinned RSS content-pagination regression source, removing only the upstream debug-UI test rule and editor/help-file assertions that do not exist in this host; added a focused default XML parser fixture. Tests are present but unexecuted.
- RSS source/article management and reading UI remain deferred to Phase 6; no existing Badcat UI was changed. No Gradle, CI, APK, server or workflow action.

## 1575 — Route AutoTask imports through the model owner and remove a duplicate resource

- 日期：2026-12-18。
- Changed the existing online AutoTask import flow to call AutoTask.importRules instead of writing auto_task_rules directly. The model owner now performs the merge/upsert transaction and refreshes the scheduler only after the transaction completes; import validation and visible dialog layout are unchanged.
- Removed the duplicate web_service string resource from auto_task_strings.xml. Added a regression assertion that the AutoTask import flow uses the model owner and that resource names in this file are unique. The duplicate existed before 1574; this record closes the resource-build risk rather than attributing it to the scheduler commit.
- Source review only; tests are not executed. No Gradle, CI, APK, server or visual UI change. Automatic execution still depends on the persisted autoTaskService preference, whose visible control and task management/edit/debug screens remain deferred to final UI integration.

## 1574 — Close AutoTask model, dual-slot scheduler and JobService lifecycle

- 日期：2026-12-18。
- Migrated the pinned `AutoTask` persistence/execution facade, dual-slot `AutoTaskScheduler` and `AutoTaskJobService`. The facade retains legacy CacheManager rule migration, stable task configuration export, generated book-update tasks, order merge, run-state updates and scheduler refresh after mutations. The missing `mergeFilteredOrder` dependency was inlined with the same stable filtered-order semantics rather than importing an unrelated collection surface.
- Registered the persisted JobService with `BIND_JOB_SERVICE` and `RECEIVE_BOOT_COMPLETED`; restored the `channel_web` ID and created its notification channel. Added `BadcatApplication` startup bootstrap. A shared mutex ensures the factory-installed Rhino runtime/CacheManager backend exists before legacy task migration or a cold JobService dispatch; the task executor now delegates BaseSource construction to the single `AutoTask.buildSource` implementation.
- Reuses the current ReadingEngineFactory, RhinoSourceScriptRuntime, CookieStore/cache stores, AutoTaskRule DAO and notification resources. No task-management or settings UI was added in this record.
- Added a focused scheduler/Manifest/bootstrap contract test source; existing AutoTask core, schedule-policy and executor regression sources remain present. None have been executed. No Gradle, CI, APK, server or UI action.
- Remaining: task management/edit/debug UI and the `autoTaskService` preference control are not connected; do not claim tasks can yet be enabled/configured through the app UI.

## 1573 — Connect the pinned TXT chapter parser and TOC-rule defaults

- 日期：2026-12-18。
- Migrated the pinned `TextFile` parser and `defaultData/txtTocRule.json`. TXT TOC detection, encoding detection, byte-offset chapter ranges, long-chapter splitting, title replacement JS, per-chapter word counts and content reads now use the real parser rather than the previous content-only byte-range reader.
- Connected `LocalBook.getChapterList/getContent/clear` to the parser and its cache. The parser reads/writes the existing `appDb.txtTocRuleDao`; when the table is empty it imports the pinned default rules asset into that same DAO. Added the local-file modified-time check through the existing `FileDoc` API.
- Added an empty-TOC guard that throws the existing `TocEmptyException` before refreshToc can replace persisted chapters with an empty list. Added a focused source-contract regression.
- Static source review only; tests are not executed. No Gradle, CI, APK, server or UI change.

## 1572 — Migrate AutoTask runner and action protocol onto the shared Rhino/reading owners

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRunner`, `AutoTaskProtocol` and bounded log formatter. Task execution now calls the existing factory-installed `AutoTaskScriptExecutor`/Rhino runtime; it does not create a second Rhino engine, CacheManager backend owner, CookieStore or source runtime.
- Restored pinned action parsing and dispatch for `notify` and `refreshToc`, including Rhino result normalization, cancellation propagation, unknown-action rejection, notification ID/text bounds, chapter-delta detection, cache retry policy, and refreshToc detail/TOC/cache behavior. Replaced the removed legacy `appDb.bookSourceDao` lookup with `SourceHelp.getSource(book.origin)`, which materializes the real BookSource from the existing lossless raw-JSON source catalog. Book/Chapter persistence and content caching continue to use the single existing DAO facade and `BookHelp`.
- Added the pinned `AutoTaskCoreTest` regression source and the required notification vector plus default/Chinese notification strings. No reader/home/shelf UI was changed.
- Static source review only; test source is not executed. No Gradle, CI, APK, artifact download or server action.
- Known remaining refreshToc edge: current `LocalBook.getChapterList()` has no TXT parser dispatch, so local TXT refresh is not closed by this record; do not claim all local formats work. AutoTask JobService/Scheduler/Manifest lifecycle and task-management UI remain unconnected.

## 1571 — Add pinned AnalyzeUrl network-option and login-header regressions

- 日期：2026-12-18。
- Migrated the pinned `AnalyzeUrlNetworkOptionsTest` coverage for cookie-domain selection, synthetic source namespaces, timeout/redirect parsing, DNS IP validation/scoping, proxy incompatibility, redirect-before-WebView, bounded client timeouts and interceptor removal. Adapted the private-field assertion to the current `cookieDomain` property name.
- Migrated the pinned `AnalyzeUrlLoginHeaderContractTest` source-site restriction contract. These tests complement the existing URL-option, mutable-header and shared-transport regressions.
- Test sources only; not executed. No Gradle, CI, APK, artifact download or server action.

## 1570 — Reconcile the six PoC-3 gate labels with existing tests

- 日期：2026-12-18。
- Mapped all six deterministic gates to the existing Rhino runtime, AJAX adapter, shared transport, HTTP bridge, request-policy and helper-ABI test sources. The three prose-only test labels are not separate classes; equivalent coverage already exists under the mapped names, so no duplicate test suites were added.
- All mapped tests remain unexecuted. Gate status remains NOT VERIFIED and PoC-3 remains NOT APPROVED; the 1568 static-only nested-AJAX guard does not count as a passed gate.
- Documentation only. No Gradle, CI, APK, artifact download or server action.

## 1569 — Complete nested-AJAX regression test imports

- 日期：2026-12-18。
- Corrected the shared AnalyzeUrl transport test's missing OkHttp `toRequestBody` import used by its multipart fixture. This keeps the newly added static/dynamic nested-AJAX request-count cases alongside the existing upload contract in one compilable test source.
- Test source only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1568 — Keep nested java.ajax JS/WebView behind the PoC-3 gate

- 日期：2026-12-18。
- After migrating pinned `AnalyzeRule`, found that its upstream `ajax` and the shared `JsExtensions.ajax/ajaxAll/ajaxTestAll` helpers could call `AnalyzeUrl` and accidentally enable nested URL-js/bodyJs/WebView execution before the PoC-3 gates were approved.
- Added an explicit nested-AJAX call marker. Static URL options continue through the existing shared HTTP transport; URL-js/embedded scripts fail before any request, bodyJs fails after exactly one request, and webView=true fails before transport. No production `sourceAjaxHostCall` callback or nested Rhino evaluator is wired.
- Added request-count regression sources for URL-js, bodyJs and WebView rejection; also corrected missing byte-array/null assertion imports in the shared-transport test and set the static-option case to prove it remains allowed. Tests are not executed.
- Updated the PoC-3 service-contract audit: nested AJAX remains NOT APPROVED until all six deterministic gates are executed and pass. No Gradle, CI, APK, artifact download or server action.

## 1567 — Strengthen AnalyzeUrl initialization and WebView contract regressions

- 日期：2026-12-18。
- Added a direct JVM regression source that constructs AnalyzeUrl, calls the restored public `initUrl()` method again, and checks the normalized URL remains stable without issuing a request.
- Corrected Kotlin escaping in the WebView bridge source-contract assertion so the expected literal matches the injected JavaScript prelude without accidentally interpolating test-scope variables.
- Test sources only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.

## 1566 — Route AnalyzeUrl WebView options through the shared WebView host

- 日期：2026-12-18。
- Restored the public pinned \`AnalyzeUrl.initUrl()\` entry point while keeping the existing resolver-based initialization pipeline.
- Removed the explicit unsupported-WebView failure. URL options with \`webView=true\` now dispatch to the existing pooled \`BackstageWebView\`, passing \`webJs ?: jsStr\`, \`sourceRegex\`, source headers/tag, delay and source context. POST requests first use the already installed shared \`SourceRequestClient\`; pinned redirect-before-WebView behavior is retained.
- Ordinary HTTP requests continue through the same installed transport and source limiter; XML declaration and \`bodyJs\` response transformation remain in the non-WebView branch. No second OkHttp client, CookieStore or WebView pool is created.
- Added source-contract coverage for the public init API and WebView dispatch; test source is not executed. Android WebView execution remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1565 — Restore source-aware WebView rule JavaScript bridge

- 日期：2026-12-18。
- Removed the fail-closed placeholder in `BackstageWebView.getStrResponse()` and restored the pinned rule-mode JavaScript interface lifecycle: `WebCacheManager`, active source, `WebJsExtensions`, shared interface names and the pinned injection prelude.
- The active `BaseSource` is now passed directly from `AnalyzeRule`; the WebView host no longer attempts to look it up through the removed legacy `bookSourceDao`. It applies the pinned `withSourceNavigationContext` wrapper so source navigation restrictions remain scoped to the active rule context.
- Added the pinned `SourceNavigationBridge` adapter and a source-contract regression covering source injection, interface registration, and the JavaScript prelude. Test source is not executed.
- This closes the source-aware `AnalyzeRule.getWebJsResult` host wiring at source level; Android WebView execution/lifecycle remains unverified. No Gradle, CI, APK, artifact download or server action.

## 1564 — Connect JS-source execution and unified WebBook flow

- 日期：2026-12-18。
- Migrated pinned `JsSourceEngine`, `JsSourceBook`, `WebBook` and `RuleData` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This connects ordinary-source search/explore, detail, TOC, single/batch content and precise-search orchestration, and dispatches JS sources through their real script functions and result marshaller.
- `WebBook` now reads explore-filter state from the existing `ExploreInfoMapStore` instead of importing the ExploreAdapter UI class; no reader/home/shelf UI was changed.
- JS execution preserves pinned shared `RhinoScriptEngine` APIs and the existing `SharedJsScope`, `CookieStore`, and `CacheManager` owners; it does not construct a second runtime manager or parallel HTTP/cookie/cache store.
- Added the pinned `Book` type-bit mutation helpers required by WebBook/JsSourceBook and extended the media-type regression source to cover add/remove/reset semantics. Existing `Book.isWebFile`, source-type and navigation-policy helpers are reused.
- Added pinned `RuleData` implementation needed by WebBook's discovery rules. Tests are source-only and unexecuted.
- This closes source-level wiring for the search→detail→TOC→content path, but compile/runtime/E2E status remains unverified; no Gradle, CI, APK, artifact download or server action.

## 1563 — Migrate the pinned AnalyzeRule execution class

- 日期：2026-12-18。
- Migrated the complete 37,489-byte `AnalyzeRule.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including SourceRule parsing/evaluation, XPath/Jsoup/JSONPath/regex dispatch, JS bindings, source shared-scope lookup, bounded per-instance compiled-script cache, AJAX, `reGetBook`, `refreshTocUrl`, and the `setCoroutineContext` / `setChapter` / `setBatchContext` extensions required by the migrated content and batch paths.
- The class retains pinned host ownership: it uses the existing `CookieStore`, `CacheManager`, `SharedJsScope`, `JsExtensions`, `BackstageWebView`, and `AnalyzeUrl`; it does not instantiate another Rhino engine/runtime manager. Pinned `RhinoScriptEngine` compile/eval and fresh per-evaluation scope behavior are preserved.
- Added the pinned `AnalyzeRuleElementsNormalizationTest` source covering JavaScript array normalization. Test source is not executed.
- Remaining compile boundary: `AnalyzeRule` imports `WebBook`, which is still absent; the real `WebBook` / JS-source orchestration chain remains the next closure task. This source migration alone is not a compile or end-to-end pass. No Gradle, CI, APK, artifact download or server action.

## 1562 — Migrate bounded map helpers required by AnalyzeRule

- 日期：2026-12-18。
- Migrated pinned `MapExtensions.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This supplies the exact bounded `getOrPutLimit` cache behavior imported by the pending full `AnalyzeRule`, plus pinned case-insensitive `HashMap.has/get` helpers. The helper computes but does not retain new entries once the configured map size is reached; existing entries remain reusable.
- Added focused regression source for case-insensitive lookup and cache-cap behavior. Test source is not executed.
- This closes a concrete AnalyzeRule leaf dependency only; AnalyzeRule itself, WebBook and JS-source execution remain open. No Gradle, CI, APK, artifact download or server action.

## 1561 — Migrate typed batch chapter-content context

- 日期：2026-12-18。
- Migrated pinned `BatchContentContext` and its focused regression test source from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. The context resolves chapter object identity and unambiguous URL aliases, rejects ambiguous duplicate-URL callbacks, applies the source's content replacement rules, saves only with the request-start `ContentSaveToken`, tracks saved indexes under a lock, and exposes the missing-chapter fallback set.
- This is a real typed batch contract; no `Any?` placeholder or marker class was introduced. It reuses the existing `BookHelp` cache owner and token API.
- Dependency boundary: the migrated source references the still-pending full `AnalyzeRule` and its `setChapter` / `setCoroutineContext` host extensions. This closes the batch-context source slice, not compilation or end-to-end batch execution. Tests remain unexecuted.
- Next: integrate the full pinned `AnalyzeRule` against the existing shared Rhino runtime rather than constructing a competing script engine; then connect `JsSourceEngine` / `JsSourceBook` / `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1560 — Migrate pinned rule tokenizer and selector parser dependencies

- 日期：2026-12-18。
- Migrated pinned `RuleAnalyzer`, `SourceHtmlParser`, `AnalyzeByXPath`, `AnalyzeByJSoup`, `AnalyzeByJSonPath` and `AnalyzeByRegex` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. These are the real selector/tokenization implementations required by the upcoming full `AnalyzeRule`; no CSS-only or marker substitute was introduced.
- Migrated the pinned `AnalyzeByJSoupDomTest` regression source covering legacy self-closing-link text nodes, nested text-node semantics, DOM identity/non-mutation, chained selection and exclusion-index behavior. Test source is not executed.
- `RuleDataInterface` was compared against the pinned source and is already present in `legado-model-runtime` with matching method/threshold semantics; it was not duplicated.
- Boundary: this closes selector/tokenizer leaf dependencies only. The 38 KB service-bearing `AnalyzeRule`, typed `BatchContentContext`, Rhino/HTTP/WebView host wiring, `JsSourceEngine`, `JsSourceBook` and `WebBook` remain open. No Gradle, CI, APK, artifact download or server action.

## 1559 — Identify blocking upstream runtime dependencies before WebBook integration

- 日期：2026-12-18。
- Dependency-closure review found that pinned `AnalyzeRule.kt` and `BatchContentContext.kt` are absent from current `main`, although migrated `BookInfo`, `BookList`, `BookChapterList` and `BookContent` import/use `AnalyzeRule`; `BookContent` and `JsExtensions` also import/use `BatchContentContext` and `setBatchContext`. The pinned `AnalyzeRule.kt` is a 38 KB service-bearing runtime class, not a small helper.
- This means the recent parser migrations are present as source but their dependency closure is not yet compile-verified. Do not claim those migrations build or pass tests. Do not add marker stubs or `Any?` substitutes.
- WebBook/JS-source integration is gated on migrating the real pinned AnalyzeRule/typed host ABI and its required dependencies, plus the real BatchContentContext contract. This is a prerequisite repair to complete the current third-category chain, not a UI change or a CI authorization.
- Next: close the real missing runtime dependency chain against the pinned SHA, then resume `JsSourceEngine` → `JsSourceBook` → `WebBook`. No Gradle, CI, APK, artifact download or server action.

## 1558 — Correct JS-source marshaller regression expectations

- 日期：2026-12-18。
- Static review caught two fixture expectation errors before validation: pinned search marshalling preserves the supplied `bookUrl` (it does not resolve relative search-result URLs at this layer), and the volume chapter fixture must assert its explicit `isVolume=true` flag. Corrected those assertions; production migration unchanged.
- Regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.

## 1557 — Migrate pinned JS-source result marshalling and debug formatting

- 日期：2026-12-18。
- Migrated pinned `JsSourceMarshaller` and `JsSourceDebugFormatter` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Search/explore results retain source identity/order and validated type bits; detail merges preserve rename policy, variables and download URL filtering; chapter results resolve relative URLs and receive stable indices. Debug summaries use the existing URL/log sanitizer and remain gated by the existing source-debug state.
- Added focused regression source for malformed/partial result entries, source metadata, type fallback, detail merge/URL normalization, and chapter URL/index behavior. Test source is not executed.
- Boundary: this closes only JS-source result marshalling/summary formatting. `JsSourceEngine`, `JsSourceBook` and `WebBook` orchestration remain open; no end-to-end JS-source execution is claimed. No Gradle, CI, APK, artifact download or server action.

## 1556 — Migrate pinned BookList search/explore result parsing

- 日期：2026-12-18。
- Migrated pinned `BookList.analyzeBookList`, detail-page fallback, search/explore field extraction, filter/early-break behavior, URL normalization, field-level failure isolation and URL-based result de-duplication from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Preserved the existing BookInfo detail parser and BookHelp metadata formatters as shared owners. Extracted the exact LinkedHashSet URL de-duplication plus optional reverse ordering into a pure helper and added focused regression test source; not executed.
- Explicit host limitation: the pinned Explore JSON warning is emitted only when a source-debug callback is attached. This host has no Debug callback/UI, so that debug-only warning path is omitted; normal search/explore parsing is retained. No substitute callback is fabricated.
- Boundary: BookList parser is present, but WebBook network orchestration and its JS-source dispatch still need migration; JsSourceBook/Engine/Marshaller and AutoTask refreshToc remain open. No Gradle, CI, APK, artifact download or server action.

## 1555 — Migrate pinned BookContent single/batch chapter execution

- 日期：2026-12-18。
- Migrated pinned `BookContent.analyzeContent`, its paginated-content helper and `analyzeContentBatch` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This includes HTML sanitization/image preservation, next-page traversal and concurrent pages, subtitle/lyric/danmaku extraction, whole-content replacement, title/image metadata extraction, empty-content errors, cancellation checkpoints and batch JS execution with per-chapter save tokens.
- Closed required host dependencies: pinned audio/video/online-text type-bit predicates, `ContentEmptyException`, one-slot batch concurrency admission, and BookHelp's source-aware save overload with version-fenced chapter metadata persistence. BookHelp remains the sole content-cache owner; batch token identity and stale-write protection are retained.
- Added media-type predicate regression test source; not executed.
- Boundary: BookContent parser now exists, but WebBook still does not connect network request orchestration/search/detail/TOC/content into one public flow; BookList and JsSourceBook/Engine/Marshaller remain open. AutoTask refreshToc and its actions/service/scheduler remain unconnected. No Gradle, CI, APK, artifact download or server action.

## 1554 — Migrate pinned BookChapterList TOC parsing and ordering

- 日期：2026-12-18。
- Migrated pinned `BookChapterList.analyzeChapterList` and `updateBookTocInfo` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: source TOC rules, paginated next-TOC requests, concurrent page fetches, reverse markers, volume/VIP/pay/update-time/word-count metadata, title-format JS, cancellation checkpoints, title replacement and preserved chapter metadata.
- Added pinned `TocEmptyException` and exact default/Chinese `chapter_list_empty` resources. Added `Debug.log(sourceUrl, msg, print)` compatibility so upstream's print gate is honored; the absent source-debug callback/state UI remains explicitly out of scope.
- Extracted the pinned source-order/dedup/index operation into a pure helper and added focused regression test source. Test source is not executed.
- Boundary: BookChapterList parser is now present but WebBook request orchestration and its JS-source branch remain open; BookContent, BookList, JsSourceBook/Engine/Marshaller and AutoTask refreshToc are not closed. No Gradle, CI, APK, artifact download or server action.

## 1553 — Migrate pinned BookInfo metadata extraction

- 日期：2026-12-18。
- Migrated the pinned `BookInfo.analyzeBookInfo` implementation from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, retaining rule initialization, cancellation checkpoints, rename policy, author/name normalization, category/word-count/latest-chapter/intro/cover extraction, TOC URL fallback and web-file download URL validation.
- Closed the host-side dependencies required by this file: added the exact web-file bit predicate, a Debug.log state overload that safely falls back to AppLog while explicitly not claiming the absent source-debug panel, and the missing website-content error resource in default and Chinese resource sets.
- Added focused web-file type regression test source; not executed. The detail extraction itself remains unexecuted because no authorized Gradle/Robolectric validation has been run.
- Boundary: this migrates BookInfo detail parsing only. WebBook request orchestration, BookChapterList, BookContent, JsSourceBook/Engine/Marshaller, and the complete refreshToc chain remain open. No Gradle, CI, APK, artifact download or server action.

## 1552 — Restore pinned StringUtils word-count formatting required by BookInfo

- 日期：2026-12-18。
- Migrated both pinned `StringUtils.wordCountFormat(Int)` and `wordCountFormat(String?)` overloads, including the strict `> 10000` threshold, one-decimal `DecimalFormat("#.#")`, non-numeric passthrough, null/zero/negative handling and upstream numeric parsing behavior.
- Added focused regression test source for integer/string inputs and threshold boundaries; not executed.
- Boundary: this closes a shared BookInfo metadata leaf dependency only. It does not claim BookInfo/WebBook/BookChapterList/BookContent or AutoTask refreshToc execution is connected. No Gradle, CI, APK, artifact download or server action.

## 1551 — Restore pinned BookHelp metadata formatting needed by BookInfo

- 日期：2026-12-18。
- Added the exact pinned `BookHelp.formatBookName` and `formatBookAuthor` transformations: `AppPattern.nameRegex` / `authorRegex`, followed by the upstream `trim { it <= ' ' }` behavior. These are shared metadata helpers required by the real `BookInfo.analyzeBookInfo` path, not a CSS-service substitute.
- Added focused metadata-format regression test source; not executed.
- Boundary: this closes only two BookInfo leaf helpers. `BookInfo`, `BookChapterList`, `BookContent`, `WebBook`, `JsSourceBook` and the full AutoTask `refreshToc` path remain unconnected. No Gradle, CI, APK, artifact download or server action.
## 1550 — Connect AutoTask rule configuration to the factory-owned Rhino BaseSource runtime

- 日期：2026-12-18。
- Added AutoTaskScriptExecutor, matching pinned AutoTask.buildSource() source identity (auto_task:{id}) and forwarding login URL/UI/check script, header, jsLib, concurrency and cookie-jar settings into the real pinned BookSource.
- Added pinned script wrapper normalization (@js: and complete <js>…</js>) and an execution method that resolves the already factory-registered RhinoSourceScriptRuntime and calls its real BaseSource.evalJS() bridge. No parallel runtime, CookieStore or cache owner is created.
- Added regression sources for source construction and script normalization; not executed.
- Boundary: this is the concrete script-execution seam for the Runner, not the Runner itself. Action protocol, full refreshToc detail/TOC/content execution, JobService/Scheduler/Manifest and preference/UI wiring remain open; imported tasks still do not run end-to-end. No Gradle, CI, APK, artifact download or server action.
## 1549 — Establish the pinned AutoTask BaseSource Rhino execution bridge

- 日期：2026-12-18。
- Added a task execution entry point that accepts the real pinned `io.legado.app.data.entities.BookSource` and calls its `BaseSource.evalJS()`; it does not pass the app engine DTO or a substitute JS facade as `source`.
- The task entry point reuses the existing runtime's `RhinoSourceCacheExtensions` for the task source key, the existing process CookieStore through BaseSource, and restores the previously installed CacheManager backend in `finally`.
- Ordinary `RhinoSourceScriptRuntime.evaluateInternal()` and the BaseSource task entry point now share one process-wide coroutine Mutex around CacheManager backend switching, with a consistent global-gate-then-source-lock order. The factory installs a default backend once at cold start so AutoTask legacy-rule migration can read CacheManager before the first source evaluation.
- Added a runtime registry seam for the exact factory-created Rhino runtime and focused regression test source for cache access/backend restoration and cold-start install-if-absent. Tests have not been executed.
- Boundary: this closes only the real BaseSource execution/cache-lifecycle foundation. AutoTaskRunner orchestration, action protocol, Book/TOC/content execution dependencies, JobService/Scheduler, Manifest persisted-job wiring, preference controls and management UI remain open. No Gradle, CI, APK, artifact download or server action.

## 1548 — Migrate pinned AutoTask schedule policy

- 日期：2026-12-18。
- Migrated `AutoTaskSchedulePolicy` and its focused regression tests from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Preserves the five-field CronSchedule next-occurrence semantics, first-run five-minute grace window, disabled/invalid-rule filtering, next-batch scheduling and alternating persisted JobScheduler slots.
- Reuses the existing `CronSchedule` implementation and `AutoTaskRule` Room DAO; no new scheduler, storage or clock owner was introduced. Tests are source-only and have not been executed.
- Boundary: this is the pure scheduling policy only. `AutoTaskRunner`, action protocol, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.
## 1547 — Migrate AutoTaskRule persistence, cron validation and import

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRule` entity and complete `AutoTaskRuleDao`; added the pinned five-field `CronSchedule` parser; registered `auto_task_rules` and its `enable/customOrder` index in the sole `LegadoCoreDatabase` (schema v11, migration 10→11), exposed through `appDb.autoTaskRuleDao`.
- Routed the existing `autoTask` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, cron/name/script validation is applied, imports compare by id/configuration, and transactional upsert preserves local order and run-state fields.
- Added parser/validation/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates task configuration persistence/import only; `AutoTask` execution, scheduler/job service and task-management UI are not connected, so imported tasks are stored but not scheduled or run. No Gradle, CI, APK, artifact download or server action.
## 1546 — Migrate dictionary rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `DictRule` model (including its AnalyzeUrl/AnalyzeRule search and button-click behavior) and complete `DictRuleDao`; registered `dictRules` in the sole `LegadoCoreDatabase` (schema v10, migration 9→10) and exposed `appDb.dictRuleDao`.
- Routed the existing `dictRule` classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs reuse the shared HTTP owner, existing names are compared using the upstream default (not selected automatically), and selected rules are transactionally persisted.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: dictionary configuration can be imported and the model's search methods exist, but the dictionary query UI/flow is not connected. No Gradle, CI, APK, artifact download or server action.
## 1545 — Migrate TXT TOC rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `TxtTocRule` entity, complete `TxtTocRuleDao` and content-aware `hasSameImportContent` comparison; registered `txtTocRules` in the sole `LegadoCoreDatabase` (schema v9, migration 8→9) and exposed `appDb.txtTocRuleDao`.
- Routed the existing `txtRule` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, compare existing rules by full import content, present a multi-select confirmation, and write selected rules transactionally.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates TXT TOC rule configuration import/storage only; the local text-file TOC parser has not yet been connected to the rule DAO. No Gradle, CI, APK, artifact download or server action.
## 1544 — Migrate HTTP TTS model, DAO and import persistence

- 日期：2026-12-18。
- Migrated the pinned `HttpTTS` entity and full `HttpTTSDao`; registered the table in the sole `LegadoCoreDatabase` (schema v8, migration 7→8) and exposed `appDb.httpTTSDao`.
- Added object/array parsing, nested URL/URI resolution through the shared HTTP/Cookie request owner (including the existing `#requestWithoutUA` contract), new/update comparison, multi-select confirmation and transactional persistence in `OnLineImportActivity`.
- Added import/parser/selection and Room/DAO contract tests; not executed. Boundary: this migrates HTTP TTS configuration import/storage only; reader read-aloud playback/service/settings UI is not connected. No Gradle, CI, APK, artifact download or server action.
## 1543 — Migrate RSS source rule selection and source-import Rhino context

- 日期：2026-12-18。
- Added selectable source-scope replacement rules to RSS import options. The selected rule set is applied in pinned order through `LegadoLiteralReplacement`, while the selected source list is retained when opening/closing the options dialog. The current selection scope is global to the import batch; upstream per-source manual rule selection is not claimed.
- Added a restricted RSS source-import Rhino evaluator using the existing `RhinoScriptEngine` and `LegadoRegexJsExtensions`; bindings match the pinned source-import contract (`result` and `java` only, no book/chapter/Android/network context). Regex and JS evaluation share the rule deadline; cancellation propagates, failed/timed-out candidates cannot be imported.
- Added source-level regression for the JS replacement contract; not executed. RSS management/article reading UI and feed-fetch orchestration remain open. No Gradle, CI, APK, artifact download or server action.
## 1542 — Complete RSS source import preferences and bounded replacement

- 日期：2026-12-18。
- Added the pinned import preference facade over the existing `PreferKey` entries: preserve name/group/enabled state, show comments, automatic source replacement, remember group and append/replace group behavior. Added `FileBackedReplaceRuleDao.findEnabledBySourceScope()` using the existing `LegadoReplaceRuleSelector` and sole AtomicFile replacement-rule owner.
- Migrated RSS source-scope matching and sequential source JSON replacement through the existing bounded `LegadoLiteralReplacement` engine. The import options UI now exposes these preferences, retains the user's current multi-selection when options are opened, and keeps existing custom order. Invalid, timed-out or unsupported replacement candidates fail closed; `@js:` source replacement is rejected because the pinned source-import JS context is not present (no fake context added).
- Added regression source for source-scope replacement and fail-closed behavior; not executed. Manual per-rule selection remains open. No Gradle, CI, APK, artifact download or server action.
## 1541 — Migrate RSS source persistence and import host

- 日期：2026-12-18。
- Added the pinned `RssSourceDao` query/group/enable/delete API and registered the already-present, byte-for-byte pinned `RssSource` and `RssArticle` entities plus migrated `RssStar` and `RssReadRecord` in the sole `LegadoCoreDatabase` (schema v7, migration 6→7 with all four pinned RSS tables and source/read-record indexes); exposed the four DAO owners through `appDb`.
- Migrated RSS source JSON/array/`sourceUrls` parsing and existing/newer comparison. `OnLineImportActivity` now resolves nested source URLs through the shared HTTP owner, previews sources in a multi-select confirmation, and writes selected sources transactionally through the RSS DAO. Existing `customOrder` is retained on replacement.
- Boundary: source replacement-rule preview/manual rule selection and import preference controls are not yet migrated; RSS source management/article reading UI and feed-fetch orchestration remain open. Regression source added for parsing, selection and Room/DAO wiring; not executed. No Gradle, CI, APK, artifact download or server action.
## 1538 — Require explicit confirmation before source/rule catalog writes

- 日期：2026-12-18。
- Online book-source and replace-rule import now read/validate the remote or local payload first, then require an explicit user tap on the confirmation dialog before writing to FileBookSourceCatalog or FileReplaceRuleCatalog. Cancel/back performs no catalog write.
- Existing storage owners and shared HTTP transport remain unchanged. No Gradle, CI or APK was run.
## 1537 — Align import dialog adapters with the migrated AndroidX layouts

- 日期：2026-12-18。
- Updated ImportHighlightRuleDialog and ImportThemeDialog to use the standard CheckBox listener and View click listeners that match the migrated `item_source_import.xml`; removed the upstream-only ThemeCheckBox/Splitties click extension dependency.
- Static binding review confirms the dialog fields map to the migrated `dialog_recycler_view.xml` and `item_source_import.xml` IDs. No Gradle, CI or APK was run.
## 1536 — Route single-book shelf JSON through the real source resolver

- 日期：2026-12-18。
- Hardened OnLineImportActivity's `bookshelf` classifier route: it reads the supplied local/remote JSON through the shared import path, extracts one `bookUrl`, and hands it to AddToBookshelfDialog for source resolution and Book DAO persistence. Multi-book JSON is rejected visibly before any write because batch-book import has no complete host yet.
- No UI layout change, independent HTTP client, Gradle, CI or APK.
## 1535 — Close supported online-import dialog and host dependencies

- 日期：2026-12-18。
- Migrated the real ImportHighlightRuleDialog/ViewModel and ImportThemeDialog/ViewModel. Highlight rules persist through the single HighlightRuleDao; theme presets use ThemeConfig's app-private AtomicFile store with validated color fields and same-name upsert. Both remote flows reuse fetchOnlineImportText over the installed shared HTTP owner.
- Migrated AddToBookshelfDialog against the existing ReadingEngine/source catalog and detail service; it saves the resolved Book through the existing Book DAO and opens the existing SourceBookActivity. No parallel BookSource or bookshelf database was added.
- Added the transparent OnLineImportActivity host and legado/yuedu VIEW registration. It routes book-source and replace-rule imports through the existing FileBookSourceCatalog/FileReplaceRuleCatalog owners, and routes highlight/theme/bookshelf/readConfig imports to the real dialogs/transactions. The dialog layouts use standard AndroidX widgets and retain the app's theme colors; the main Badcat home/search/reader layouts were not changed.
- Unsupported RSS source, HTTP TTS, TXT TOC, dictionary and auto-task import types fail visibly without writing data because their real storage/engine owners are not yet migrated. Highlight-rule persistence is complete, but live reader highlighting/refresh remains unconnected. Theme presets are persisted; this import dialog does not automatically apply a theme.
- Added ThemeConfig import merge regression source; not executed. Existing online-import request regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.
## 1534 — Migrate online import ViewModel onto the shared HTTP response owner

- 日期：2026-12-18。
- Migrated pinned OnLineImportViewModel text, read-config and auto-type-detection flows. Requests use SharedHttpHelperAdapter.newCallResponseHandle() over the existing AnalyzeUrlHttpRuntime SourceRequestClient; the live call/response owner is retained and closed after body consumption. Non-2xx responses surface their HTTP status. The #requestWithoutUA marker is stripped and maps to User-Agent="null" while keeping the shared CookieJar enabled.
- Added a cold-start runtime check: when no AnalyzeUrl client is installed, initialize the normal BadcatReadingEngineFactory runtime; otherwise reuse the already installed client. Added request-marker regression source (not executed). No second OkHttpClient/CookieStore, Gradle, CI, APK, artifact download or server action.
- OnLineImportActivity and the real import-dialog/data-owner graph remain open; this record does not claim the online-import UI is complete.
## 1533 — Migrate association import classifier and highlight interchange models

- 日期：2026-12-18。
- Migrated BaseAssociationViewModel JSON file intake/classification, HighlightStyle and the HighlightRule/HighlightRuleFile interchange model. JSON parsing reuses the migrated JsonPath context and existing URI stream helper; the import classifier preserves the pinned branch ordering and rejects ambiguous pattern/style/replacement objects.
- Added JVM contract source for all recognized import types and ambiguous-shape rejection (not executed). HighlightRule's Room entity is present as an interchange model only; it is not added to the current app database/DAO in this record. OnLineImportActivity and its Import*Dialog graph remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1532 — Add PhotoView interaction/scale regression source

- 日期：2026-12-18。
- Added the pinned PhotoViewScaleTest regression source covering fit-center upscaling bounds, invalid dimensions and single-tap/double-tap dispatch to the dialog click handler. Source is added but not executed.

## 1534.1 — Add pinned HighlightRule model and single-owner Room persistence

- 日期：2026-12-18。
- Migrated pinned HighlightStyle, HighlightRule and HighlightRuleFile with the complete style payload, UUID identity, validation, normalization and style-cache behavior. Added the pinned HighlightRuleDao import/merge/reorder/replace-all transactions and deterministic query ordering.
- Integrated the entity and DAO into the existing LegadoCoreDatabase as schema version 6 with a 5→6 table/index migration; exposed the DAO through the existing appDb facade. No parallel database or duplicate Room owner was created.
- Added upstream model and DAO contract regression sources; not executed. The reader's live highlight-rule application hook and import UI are not yet wired. No Gradle, CI, APK, artifact download or server action.
## 1531 — Migrate verification-code/photo UI chain

- 日期：2026-12-18。
- Migrated VerificationCodeDialog/ViewModel/Activity, PhotoDialog, the pinned zoom/rotate PhotoView widget and its Info/RotateGestureDetector helpers, view-binding layouts and verification menu. Registered VerificationCodeActivity as a non-exported transparent host.
- Host adaptation: the full upstream ImageProvider depends on absent reader-global ReadBook/BookCover owners. For this captcha path only, introduced a bounded VerificationImageCache for bitmap handoff between VerificationCodeDialog and PhotoDialog; PhotoDialog handles remote/source-origin images and zoom, but does not claim the full book-image provider contract. PhotoDialog uses AppCompatEditText with theme accent tint because the host does not carry upstream ThemeEditText.
- SourceVerificationUiHostRegistry remains intentionally fail-closed and is not installed until BottomWebViewDialog supplies the real browser/verification host. Added pinned PhotoViewScale regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1530 — Repair BaseDialogFragment lifecycle declaration

- 日期：2026-12-18。
- Corrected the onStart/onCreate boundary in the 1529 source adaptation. The E-Ink branch removal had left the onCreate signature malformed; the method declaration and braces are now restored and rechecked. No runtime validation was run.

## 1529 — Migrate BaseDialogFragment host

- 日期：2026-12-18。
- Migrated pinned BaseDialogFragment lifecycle, show/dismiss re-entry guard, configuration-safe finish-on-dismiss behavior, soft-keyboard adaptation, coroutine execution and TextInputLayout parent lookup.
- Added the shared setBackgroundKeepPadding view helper used by dialog/window UI.
- Host adaptation: no E-Ink mode or E-Ink dialog border assets exist in this app, so the unavailable E-Ink dim/border branch is omitted; standard theme background and keyboard behavior remain. No tests, Gradle, CI, APK, artifact download or server action.

## 1529 — Migrate read-config import transaction

- 日期：2026-12-18。
- Migrated the pinned ReadConfigImport transaction helper unchanged. It serializes imports on the supplied lock, restores defaults when fewer than five reader presets exist, replaces the first same-name preset or appends a new one, persists before reporting success, and rolls the in-memory list back if default loading or persistence fails.
- Added the pinned JVM regression suite covering empty/default lists, append/replace behavior, existing duplicates, persistence/default-loader rollback, and concurrent failed/successful imports. Test source only; not executed. This is an online-import prerequisite, not a completed import flow. No Gradle, CI, APK, artifact download or server action.
## 1528 — Migrate DownloadService and DownloadManager notification flow

- 日期：2026-12-18。
- Migrated pinned DownloadService and Download.start with DownloadManager queueing, progress polling, cancellation, terminal/result notifications, Android 16 promoted-progress support, stable notification IDs and app-update handling.
- Added service start/PendingIntent helpers, FileProvider-backed openFileUri, download icons/strings, file_paths provider metadata, AppConst channel/authority constants, and the non-exported dataSync foreground service Manifest entry/permissions.
- The download notification channel is created lazily by DownloadService before its foreground notification because this host has no io.legado.app.App Application subclass to run the upstream global channel initializer. Added JVM helper regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1527 — Migrate BaseService permission-aware lifecycle host

- 日期：2026-12-18。
- Migrated pinned BaseService foreground-service lifecycle, permission preflight (notifications and battery-optimization exemption), coroutine execution helper, foreground-start denial handling and timeout/task-removal shutdown behavior.
- Added the lifecycle-service artifact required by LifecycleService and a JVM PermissionRationaleGate regression source (not executed).
- Host adaptation: this app has no io.legado.app.App Application subclass and does not register upstream LifecycleHelp callbacks. BaseService therefore uses the existing AppLog sink for lifecycle diagnostics and omits the unavailable global activity/service registry hooks; permission and foreground-service behavior remains active. No tests, Gradle, CI, APK, artifact download or server action.

## 1526 — Migrate permission request runtime and activity

- 日期：2026-12-18。
- Migrated Request, RequestManager, PermissionsCompat.Builder and PermissionActivity, completing the request queue, rationale, grant/deny/error callback dispatch and Android settings routes for runtime, notifications, all-files, battery-optimization and overlay permissions.
- Registered PermissionActivity as non-exported with the pinned translucent AppCompat theme and added the rationale/settings strings used by BaseService and permission callers.
- Host safety correction: PermissionActivity now treats an absent permissions extra as an empty array, required by the TYPE_REQUEST_SETTING path on pre-Marshmallow devices; this avoids the upstream force-unwrapped null crash without changing populated request behavior. No tests, Gradle, CI, APK, artifact download or server action.

## 1525 — Migrate download notification and intent-type leaf contracts

- 日期：2026-12-18。
- Migrated pinned IntentType MIME mapping, IntentAction/NotificationId constants and Android 16 promoted-progress notification helpers. Added AppConfig.liveUpdateNotifications using the existing PreferKey default (false), so the helper reads the same persisted toggle expected upstream.
- Added JVM IntentType contract source for representative image/text/APK/unknown extensions (not executed). DownloadService/BaseService and their notification channel/Manifest dependencies remain open; this record does not claim downloading is wired. No tests, Gradle, CI, APK, artifact download or server action.

## 1525 — Reconcile quick-start after UI utility migration

- 日期：2026-12-18。
- Removed literal escaped-newline artifacts and stale duplicated next-step text from the quick-start file. Its active baseline now reflects the latest 1524 utility migration without changing implementation scope.
- Documentation synchronization only; no code, tests, Gradle, CI or APK changes.

## 1524 — Migrate BottomWebViewDialog UI utility leaves

- 日期：2026-12-18。
- Migrated the pinned Snackbar overloads, main-thread Handler/runOnUI utilities and DialogWebViewBinding layout required by BottomWebViewDialog.
- Added the narrow Context.openUrl string/Uri overload used by the dialog. The host lacks upstream IntentHelp, so this adapter launches ACTION_VIEW directly with NEW_TASK and preserves user-visible error feedback instead of introducing an unimplemented browser-selection abstraction.
- BottomWebViewDialog remains blocked on its OnLineImportActivity/import-dialog graph and DownloadService; no claim that the dialog is complete. No tests, Gradle, CI, APK, artifact download or server action.

## 1524 — Migrate pinned Snackbar view extensions

- 日期：2026-12-18。
- Migrated the exact pinned `io.legado.app.utils.Snackbars` extension overloads for resource/CharSequence messages, short/long/indefinite durations and action callbacks. Preserved the upstream `@JvmName` ABI and Snackbar return values; uses the already-installed Material Components dependency.
- This closes the `View.longSnackbar(message, actionText, action)` leaf imported by `BottomWebViewDialog`; it does not close the dialog, download service or online-import graph. Source-only; no Gradle, tests, CI, APK, artifact download or server action.

## 1523 — Migrate pinned JsonPath context and typed readers

- 日期：2026-12-18。
- Migrated the pinned JsonExtensions owner: shared SUPPRESS_EXCEPTIONS JsonPath ParseContext and typed String/Boolean/Int/Long readers.
- Added the exact upstream JsonPath 3.0.0 runtime dependency used by import and parsing flows, plus JVM contract regression source for scalar typing and missing-path suppression (not executed). This is a prerequisite for BaseAssociationViewModel/online-import classification, not a claim that online import is closed. No Gradle, CI, APK, artifact download or server action.

## 1522 — Migrate pinned Android selector extensions

- 日期：2026-12-18。
- Migrated the pinned Context.selector overloads for untitled/titled lists and both CharSequence/generic item callbacks. They delegate to the already migrated AndroidAlertBuilder, preserving the shared alert selection behavior without adding a second dialog implementation.
- This closes the Android selector leaf imported by BottomWebViewDialog; the online-import activity/dialog graph and Download service remain separate open dependencies. No tests, Gradle, CI, APK, artifact download or server action.

## 1522 — Migrate pinned BottomWebViewDialog layout prerequisite

- 日期：2026-12-18。
- Added the exact pinned dialog_web_view.xml two-layer FrameLayout structure and view IDs consumed by DialogWebViewBinding: web_view_container and custom_web_view. This is a resource prerequisite only; it does not claim the BottomWebViewDialog class or browser lifecycle is migrated.
- Android ViewBinding generation is already enabled by record 1520. The layout uses only platform FrameLayout and adds no new dependency. No tests, Gradle, CI, APK, artifact download or server action.

## 1521 — Migrate HandleFileContract and activity host

- 日期：2026-12-18。
- Migrated pinned HandleFileContract and HandleFileActivity with the actual file/image/document selection, persistable URI grants, permission fallback, app file-picker fallback, manual path/image input and upload/export handoff flows. Reuses existing IntentData, Intent JSON extensions, SelectItem, RealPathUtil, FilePickerDialog/ViewModel, permission runtime, SelectImageContract, alert DSL and URI/file helpers.
- Added ActivityTranslucenceBinding layout and the pinned RotateLoading widget/attrs. The layout uses a FrameLayout equivalent rather than adding an otherwise-unused ConstraintLayout dependency; the translucent overlay and centered loading indicator remain. Added required strings/color and registered the activity as non-exported with the transparent AppCompat theme.
- Added JVM regression source for persistable URI grant filtering/security exceptions; not executed. No tests, Gradle, CI, APK, artifact download or server action.

## 1520 — Migrate BaseActivity and VMBaseActivity runtime host

- 日期：2026-12-18。
- Migrated pinned BaseActivity/VMBaseActivity now that TitleBar, shared toolbar menus, system-bar helpers, theme extensions and ViewBinding infrastructure are available.
- Closed the actual host settings consumed by BaseActivity: theme mode projection, transparent status bar, immersive navigation bar and predictive-back preference. Added the pinned ThemeConfig background-image loader with day/night preference, online-cache path, nine-patch, bounded bitmap decode and optional stack blur; migrated the pinned MD5 helper it uses.
- Enabled Android ViewBinding generation and added the pinned RenderScript replacement toolkit dependency required by the existing BitmapUtils stackBlur implementation. No tests, Gradle, CI, APK, artifact download or server action.

## 1519 — Migrate pinned TitleBar and its host-facing prerequisites

- 日期：2026-12-18。
- Migrated pinned TitleBar and its light/dark toolbar layouts, full TitleBar styleable contract, toolbar title/overlay styles, navigation/back string and secondary text colors.
- Added the owning AppCompatActivity lookup and WindowInsetsCompat listener helper used by TitleBar. Reused the migrated shared MenuExtensions, ToolbarOverflowMenuExtensions, DrawableUtils, ThemeStore and existing theme color accessors.
- Host adaptations are explicit: the current app has no E-Ink mode, so TitleBar omits the unavailable E-Ink border branch; it has no user elevation preference, so the Material app-bar default is used. No Splitties Views dependency was added; inset padding is applied directly while preserving unaffected edges.
- BaseActivity itself still awaits its background-image provider contract and host lifecycle/VM wiring. No tests, Gradle, CI, APK, artifact download or server action.

## 1518 — Correct toolbar overflow menu source placement

- 日期：2026-12-18。
- Corrected the 1517 tree assembly path collision: `ToolbarOverflowMenuExtensions.kt` now contains its own pinned toolbar overflow implementation (custom PopupAction rendering, supported-item fallback, action dispatch and overflow-anchor discovery), rather than a duplicate copy of MenuExtensions.
- `MenuExtensions.kt` remains the shared tint/transaction/long-click API; the file-picker-only tint extension remains removed. No tests, Gradle, CI, APK, artifact download or server action.

## 1517 — Close shared popup and toolbar menu dependency chain

- 日期：2026-12-18。
- Migrated pinned PopupAction and ToolbarOverflowMenuExtensions plus the shared MenuExtensions contract (theme-aware icon tint, SearchView tint, open-menu tint, menu transaction and long-click action view). The shared MenuExtensions replaces the file-picker-only tint extension; FilePickerDialog retains its one-argument call against the new defaulted API.
- Added the actual popup/action view-binding layouts, shape/check drawables, toolbar overflow state ID, popup style/drop-down placement helpers and the missing secondary-disabled text/error color resources. Reuses the existing RecyclerAdapter, SelectItem, Flexbox dependency, ThemeStore, popupBackground and DrawableUtils.
- Corrected the earlier 1514 summary gap: shared MenuExtensions source is now present on main. Added DropDownPosition JVM regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.

## 1516 — Migrate pinned Drawable tint utilities

- 日期：2026-12-18。
- Migrated the pinned DrawableUtils implementation and its state-list/single-color tint mutation extensions. This supplies the actual drawable tint primitive consumed by TitleBar and shared menu UI; it does not create a second tint owner.
- TitleBar/PopupAction still require their remaining popup, binding/layout, Context/WindowInsets and theme dependencies. No tests, Gradle, CI, APK, artifact download or server action.

## 1515 — Migrate pinned Intent JSON handoff extensions

- 日期：2026-12-18。
- Migrated the pinned IntentExtensions owner: JSON extra writing plus typed object/array reads. Reuses the existing `legado-model-runtime` GSON instance and its strict project deserialization helpers; no second serializer or Intent payload store is introduced.
- This is the standalone leaf prerequisite used by HandleFileContract/HandleFileActivity for `otherActions` handoff. The contract/activity pair is still not migrated or claimed closed; HandleFileActivity remains blocked on BaseActivity/VMBaseActivity, ActivityTranslucenceBinding/layout, and the actual host registration. No tests, Gradle, CI, APK, artifact download or server action.

## 1514 — Restore pinned menu tint and toolbar contrast helpers

- 日期：2026-12-18。
- Replaced the file-picker-only Menu.applyTint helper with the shared pinned menu tint owner: Theme-aware action/overflow icon tinting, SearchView tinting, open-menu icon visibility/tint, menu transaction fencing and long-click action-view helper. Existing FilePickerDialog call sites retain the default one-argument API.
- Added the missing toolbar foreground contrast calculation and transparent-navigation-bar projection to the existing theme extension owner, reusing ThemeStore and the already migrated primary/background color accessors. Used platform white/black constants for the pinned MD white/black values to avoid importing an unrelated palette resource bundle.
- BaseActivity still awaits TitleBar, its popup action host, background-image loading and final host integration. No tests, Gradle, CI, APK, artifact download or server action.

## 1513 — Migrate pinned Activity window and system-bar helpers

- 日期：2026-12-18。
- Expanded the existing ActivityExtensions owner with pinned window-size calculation (API 30+ insets-aware, legacy display fallback), fullscreen flags, automatic status/navigation bar colors and icon contrast, keep-screen-on, system-bar toggling and navigation-bar inspection helpers. Retained the existing dialog-fragment helper.
- Added the pinned status-bar scrim color in a dedicated resource file and the View.hideSoftInput() helper used by BaseActivity.finish(); reused existing ColorUtils, getCompatColor and Splitties input-method service.
- The upstream help-document convenience was not copied because this host has no TextDialog implementation; it is not needed by BaseActivity. BaseActivity still awaits TitleBar, ThemeConfig background image, toolbar/menu helpers and theme/system-bar integration. No tests, Gradle, CI, APK, artifact download or server action.

## 1512 — Migrate BaseActivity locale/theme prerequisites

- 日期：2026-12-18。
- Migrated pinned `AppContextWrapper` (locale selection, system-locale fallback, persisted font scale and configuration-context wrapping), `ConfigurationExtensions` (`sysConfiguration` and night-mode projection), and the pinned `Theme` enum required by BaseActivity.
- Restored the exact upstream popup-menu view class names on the existing AppConst owner; retained its current app-context/Android-ID implementation without replacing it.
- These are leaf prerequisites only. BaseActivity still needs its real theme/background, TitleBar, system-bar, toolbar-menu and window utility dependencies; VMBaseActivity, HandleFileContract/HandleFileActivity, binding/layout and Manifest host remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1511 — Close FilePickerDialog theme-extension imports

- 日期：2026-12-18。
- Corrected two source-level import omissions in the newly migrated file-picker UI: explicitly import the Context.isNightTheme extension used by FilePickerDialog, and android.graphics.drawable.GradientDrawable used by FilePickerThemeExtensions.
- This is a narrow source-closure repair to 1510; it does not claim HandleFileActivity/HandleFileContract or BaseActivity host closure. No tests, Gradle, CI, APK, artifact download or server action.

## 1510 — Migrate pinned FilePickerDialog and its resource closure

- 日期：2026-12-17。
- Migrated pinned `FilePickerDialog` (`8364ecf25fea1f3226497dba0f3e87acddc783f7`) and its layouts, file chooser menu, folder icon and selection drawable:
  - `app/src/main/res/layout/dialog_file_chooser.xml` (`6c5f87ae3ac4d5b3f2c627775e51112cd130b47f`)
  - `app/src/main/res/layout/item_file_picker.xml` (`3c491c31982c008e9f4cadb793c7f0d9a73fd7cf`)
  - `app/src/main/res/layout/item_path_picker.xml` (`c6c47c49eb3cd418674baefe7a8ba56c87b6ca6c`)
  - `app/src/main/res/layout/dialog_edit_text.xml` (`a857a3da74d0a248fb0b6e04c8122d636a9c5df2`)
  - `app/src/main/res/menu/file_chooser.xml` (`572fc3e2df232e34ed5c4cdb77e66dd224f4691e`)
  - `app/src/main/res/drawable/shape_radius_1dp.xml` (`d8e0c3f872b8e4c6f069c305b08f90f75c4142f3`)
  - `app/src/main/res/drawable/ic_create_folder_outline.xml` (`8428fd381458c04daddc68c785bcc2c173f74368`)
- Reuses BaseDialogFragment, RecyclerAdapter/ItemViewHolder, FilePickerViewModel, FilePickerIcon, VerticalDivider, TextInputLayout/AutoCompleteTextView, AlertBuilder DSL, ViewBinding delegate, DialogExtensions, ConvertUtils and FileUtils. Added a narrow default-theme Menu.applyTint adapter for the file chooser action icon.
- Replaced missing `AppConfig.isNightTheme` with a Context extension derived from existing `themeMode` and system UI mode for Auto; no fake AppConfig field. Added required strings, palette and toolbar styles.
- This closes FilePickerDialog only. BaseActivity/VMBaseActivity, HandleFileActivity, HandleFileContract and Activity/Manifest host wiring remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1509 — Deduplicate shared dialog theme extensions

- 日期：2026-12-17。
- Reconciled the file-picker theme helper with the already migrated `DialogThemeExtensions.kt`: removed duplicate `Context.accentColor` and `Context.filletBackground` declarations. Those remain owned once by DialogThemeExtensions; FilePickerThemeExtensions now contains only its additional primary/dark/text/popup helpers.
- This is a compile-closure correction to 1508, not a second theme implementation. No tests, Gradle, CI, APK, artifact download or server action.

## 1508 — Migrate pinned file-picker text widgets and theme accessors

- 日期：2026-12-17。
- Migrated pinned `TextInputLayout` (`015e848c35948ebe18848415a99fafaa545a7571`) and `AutoCompleteTextView` (`78fd8884be96b4b4d9f5f918ade714d53b860421`), its dropdown row layout (`2cc6daa2cca855e01e13559085e305dc2789ae92`) and clear icon (`dfa860c0034cc432b72722840a3c11914e6e42db`).
- Added the narrow pinned MaterialValueHelper accessors needed by the already migrated AlertDialog and file-picker widgets: Context accent/primary/dark-theme colors, primary and disabled text colors, rounded dialog background and popup background. The required four Material palette values are pinned upstream values. Existing ThemeStore, ColorUtils, dpToPx, ContextCompat and getCompatColor are reused.
- Added the small View.gone/visible helpers used by AutoCompleteTextView. This closes the custom text-widget dependencies in FilePickerDialog and resolves Context.accentColor/filletBackground references from DialogExtensions. FilePickerDialog itself still has a host mismatch: current AppConfig exposes themeMode but no isNightTheme property; resolve the equivalent pinned theme-state contract before migrating its code. BaseActivity/VMBaseActivity, file-picker layouts/bindings/menu/icon and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1507 — Migrate pinned file-picker divider and accent action widget

- 日期：2026-12-17。
- Migrated pinned `VerticalDivider` (`2ea450d4c59f639a34e246babd22cf3db040a3a8`), its exact `ic_divider` drawable (`21a88f21ad4b351cec4385fa17d0dabf7fcd9e54`) and `AccentBgTextView` (`4cdc562dc71b3aa453a4ebf6780a15272d5040bb`).
- Added the exact upstream `bg_divider_line` and edit-preview accent color values; `accent` resolves to the pinned Material Design `md_pink_800` value (#AD1457). Added the `AccentBgTextView.radius` styleable contract in a dedicated resource file to avoid replacing unrelated host attributes.
- Reuses existing `Selector`, `ThemeStore`, `ColorUtils`, `dpToPx` and `Context.getCompatColor`; no duplicate conversion/theme implementation added. This closes two concrete FilePickerDialog widget dependencies. The file-picker layouts/bindings, remaining custom text widgets, menu/icon, BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1506 — Migrate pinned alert DSL and lifecycle-safe ViewBinding delegates

- 日期：2026-12-17。
- Migrated pinned `AlertBuilder` (`e791566303d6328eb5c06358ba4a7af6ae58ed70`), `AndroidAlertBuilder` (`0998ce5d5cc3a8945e0d532748b97bbbafb4caca`), `AndroidDialogs` (`7690a47c32184cb4ae2520397d11b8ab53f3c787`) and the three pinned ViewBinding delegate files (`321181022265ddcdbbd34700f9b82f78c1b52791`, `fb713cd6689625b35636961d3810a7aec9c79404`, `10a23ce3c67da6e0e55a7cf466755fc67d64eb99`).
- This restores the upstream Context/Fragment alert DSL used by FilePickerDialog and the Fragment/Activity binding delegates with lifecycle cleanup. The builder retains standard AlertDialog button/list/callback behavior and uses the already migrated AlertDialog.applyTint path.
- The optional upstream E-Ink alert border branch was omitted because this host has no E-Ink mode setting or matching border resources; normal dialog creation/show/tint behavior remains. Added the missing `yes`/`no` string resource keys required by AlertBuilder. Existing AndroidX AppCompat/Fragment/Core, lifecycle and Material dependencies are reused.
- FilePickerDialog itself is not yet migrated: it still needs the file-picker layouts/bindings, VerticalDivider drawable/color, custom AccentBgTextView/TextInputLayout/AutoCompleteTextView and remaining file chooser menu/icon resources. BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.

## 1505 — Close BaseDialogFragment view ID resource contract

- 日期：2026-12-17。
- Restored the `io.legado.app.R` import required by the pinned BaseDialogFragment's `R.id.vw_bg` lookup and added the shared `vw_bg` ID resource declaration. The ID is a resource contract only; it does not invent a layout or alter the dialog's normal path.
- Source/resource-only correction. No tests, Gradle, CI, APK, artifact download or server action.

## 1504 — Migrate pinned dialog fragment base lifecycle

- 日期：2026-12-17。
- Migrated pinned `BaseDialogFragment` (`59ea92f26028fa1b17e53f3a338e7fac6875796e`) and the exact narrow `View.disableAutoFill()` behavior extracted from pinned `ViewExtensions.kt` (`c2f7169ba4348959925b8725e1a04479e9003eb7`). This restores DialogFragment layout construction, duplicate-show fencing, lifecycle callback ordering, dismiss handling/configuration recreation behavior, coroutine execution helper, live-bus hook and TextInputLayout parent lookup.
- The current Badcat host does not implement Legado's `AppConfig.isEInkMode` or the three E-Ink dialog border resources. That optional branch is explicitly deferred; normal dialog background, soft-keyboard adaptation, autofill exclusion and lifecycle behavior remain. The background lookup passes the actual Fragment context to ThemeStore instead of relying on an uninstalled global app-context owner.
- This closes BaseDialogFragment's normal-use dependency for FilePickerDialog. BaseActivity/VMBaseActivity and FilePickerDialog's generated binding/layout, custom widgets, alert/theme/viewbinding helpers and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1503 — Migrate pinned RecyclerView adapter substrate

- 日期：2026-12-17。
- Migrated pinned `RecyclerAdapter` (`f0741c88b330bbb1932124d9389453c69c472250`), `ItemViewHolder` (`da57d462752e79d11a31beda5ca0674f2661a53b`), `ItemAnimation` (`2285c824245787c55e788c61da7f99efe578c644`), `CoroutineExtensions` (`2f6c1400b89d6659891b599775eaa7290ee27d4e`) and the original `FilePickerIcon.java` image-byte asset (`138b2be3e6474b821e01db636dafbaa0e97bf3d5`).
- The adapter retains header/footer handling, typed ViewBinding holders, item click/long-click callbacks, DiffUtil update/version fencing, drag/update pause state, GridLayoutManager span sizing and item animations. Reused the current app Coroutine wrapper and added the missing pinned timeout/cancellation helpers.
- The only source adaptation replaces the absent Splitties Views `onLongClick` extension with Android's equivalent `setOnLongClickListener`, preserving the callback's Boolean consumed result and returning false when the item no longer exists. No extra dependency or parallel adapter was introduced.
- These files close reusable adapter/animation/icon prerequisites for FilePickerDialog; BaseDialogFragment, BaseActivity/VMBaseActivity, FilePickerDialog's generated bindings/layouts, custom widget dependencies and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1502 — Migrate pinned file-flow ViewModel substrate

- 日期：2026-12-17。
- Migrated the pinned `BaseViewModel` (`92edd1bc0209e14db179f8c769f8c93f70906c03`), `HandleFileViewModel` (`6eb110db1c37255299e38b62b3a560e129d82494`) and `FilePickerViewModel` (`d444f49d1a52fa39d2488aad895ff265fe89d1a8`). The two feature ViewModels retain the upstream upload, local DocumentFile/file save, directory listing/filtering, folder creation and LiveData update/error paths.
- The current Badcat tree has no `io.legado.app.App` Application subclass. The BaseViewModel context accessor therefore uses its existing AndroidViewModel Application instance directly (`getApplication<Application>()`), preserving the context owner without inventing/registering a second Application class. It reuses the existing Coroutine wrapper, DirectLinkUpload, DocumentFile, FileUtils, URI/file helpers, NoStackTraceException and toast helper.
- This closes only the ViewModel layer. HandleFileContract/HandleFileActivity/FilePickerDialog remain blocked by the absent BaseActivity/VMBaseActivity, BaseDialogFragment, view-binding layouts, adapter/widget dependencies and their resources; no placeholder host was added. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.

## 1501 — Migrate pinned permission runtime and activity host

- 日期：2026-12-17。
- Migrated the exact pinned upstream `Request.kt` (`64795f721b7da8a87ab9282b5223cda85990e6d4`), `RequestManager.kt` (`734805556f107f810b81b26a4531f8efaddaa5b2`), `PermissionsCompat.kt` (`c29eb31d778f21d9856f53c080dc2900ff53c3e5`) and `PermissionActivity.kt` (`7b783173beff091adfad7cf2216af0648655b973`). This restores queued permission requests, callback delivery, Android runtime permission requests and the special settings routes for storage management, notifications, battery optimization and overlay access.
- Reused existing `RequestPlugins`, `Permissions`, callback interfaces, `ActivityResult.kt`, `DialogExtensions.applyTint()`, `AppLog`, `toastOnUi`, `Context.startActivity` and `NoStackTraceException`; no duplicate helper/owner was introduced.
- Registered the non-exported `PermissionActivity` in the manifest with the pinned translucent AppCompat DayNight theme. Added the six permission declarations used by the migrated runtime and the four required Chinese UI strings. The theme resource reproduces the pinned upstream Activity.Permission window behavior.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action. This closes the permission runtime/host dependency layer, not the remaining HandleFileActivity/file-picker UI chain; no runtime behavior or build success is claimed.

## 1500 — Close pinned AlertDialog tint dependency substrate

- 日期：2026-12-17。
- Migrated the exact pinned upstream `TintHelper.kt` (blob `055b048210c3e2684dc06802324b7fa7167cc9f9`) and `DialogExtensions.kt` (blob `7bf4e91ec91febe1607b2dc64107dba75646d91a`), including `AlertDialog.applyTint()`, input-method/layout helpers and dialog system-bar/screen-on helpers.
- Added the exact 20 tint color resource names/values consumed by `TintHelper` in a dedicated resource file, avoiding wholesale import of the upstream colors.xml and duplicate existing app color definitions.
- Added the three required Context theme extensions (`accentColor`, `backgroundColor`, `filletBackground`) reusing pinned `ThemeStore` and existing `dpToPx`. Added the two narrow View tint extensions consumed by DialogExtensions. Since current Badcat `AppConfig` has no upstream `isNightTheme` property, their default uses Android's resolved `uiMode`; this is an explicit host adaptation, not a second theme-state owner.
- This closes the tint/theme source dependency required by PermissionActivity's `AlertDialog.applyTint()`. It does not migrate PermissionActivity, Request/RequestManager/PermissionsCompat, Manifest registration, or claim runtime/build validation. No tests, Gradle, CI, APK, artifact download or server action.

## 1499 — Migrate pinned theme selector and preference substrate

- 日期：2026-12-17。
- Migrated exact pinned upstream `Selector.kt` (`f9985528f73a4eeceba8606e40e0ec54f1ac709a`), `ThemeStore.kt` (`31024a1992b6ba4956cf4f8dca8fb06fe79702b7`), `ThemeUtils.kt` (`4599942f142380a8dbd44aaf803dae7b87e2f4a1`) and `ThemeStorePrefKeys.kt` (`47161032675db591e4c161efb9f6f826720c435f`).
- These are real prerequisites for upstream `DialogExtensions.applyTint()`: selector state-list construction, persisted theme color access and theme-attribute resolution. Existing `ColorUtils` is reused. This dependency-layer migration does not claim `AlertDialog.applyTint()`, `TintHelper`, context theme extensions, theme resources or PermissionActivity complete.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action.

## 1498 — Migrate pinned coroutine Activity Result launcher adapter

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.utils.ActivityResult.kt` (blob `06d6dc47a058f1df274c78cb7432f25333e9ad76`). This supplies `AppCompatActivity.registerForActivityResult(contract)` as a suspendable launcher, preserving the upstream continuation/resume, launch-options, unregister and contract access behavior.
- This closes the missing Activity Result await-adapter dependency referenced by `PermissionActivity`; it does not close `PermissionActivity` or the permission runtime. The remaining known blocker is `AlertDialog.applyTint()` and its pinned theme/selector dependencies, which are absent from this main tree. No substitute tint implementation or placeholder was introduced.
- Source-only migration. No runtime test, Gradle, CI, APK, artifact download or server action was performed.

## 1497 — Migrate pinned DirectLinkUpload and default rules

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.DirectLinkUpload` implementation (upstream blob `43f488b224f56dfb77d8796e8258997caf90062d`) and `defaultData/directLinkUpload.json` (blob `e18238118b17d9098c44d25b193c6cd1927f17e3`). Reuses existing ACache, GSON, FileUtils, ZipUtils, externalCache, NoStackTraceException, AnalyzeRule and the existing AnalyzeUrl.upload multipart transport; no parallel HTTP owner introduced.
- Added JVM contract source for Rule defaults, compression/expiry fields and summary projection. Not executed. This closes the upload service dependency used by HandleFileViewModel at source level, but does not close file picker/activity host or claim runtime validation.
- No Gradle, CI, APK, artifact download or server action.

## 1496 — Migrate pinned permission contracts and registry

- 日期：2026-12-17。
- Migrated the pinned permission API leaf contracts: OnErrorCallback, OnPermissionsDeniedCallback, OnPermissionsGrantedCallback, OnPermissionsResultCallback, OnRequestPermissionsResultCallback, RequestPlugins and Permissions (including exact permission strings, group membership/order and Android R storage-permission selection) from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Added JVM contract regression source for exact permission names and stable group membership/order. Not executed. This is only the permission API/registry layer; Request, RequestManager, PermissionActivity and PermissionsCompat remain unmigrated, so HandleFileActivity is not yet closed.
- No Gradle, CI, APK, artifact download or server action.

## 1495 — Migrate pinned activity-result contracts

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.utils.ActivityResultContracts.kt` source from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9. Includes the nullable-launch convenience extension, image selection contract with ACTION_GET_CONTENT/PickVisualMedia fallback and request-code/result preservation, plus the generic StartActivityContract.
- This closes the missing image-picker contract dependency used by HandleFileActivity; it does not claim HandleFileActivity or file-picker flow is migrated. The source depends on AndroidX Activity Result APIs already referenced by the pinned Android app; no duplicate picker implementation was added. No dedicated runtime test was executed or added in this source-only migration.
- Next: migrate and close HandleFileActivity's true dependencies in order (permission API, Base/VM activity host, file picker UI/viewmodel, layouts/resources, and upload flow); do not introduce placeholder host classes. No Gradle, CI, APK, artifact download or server action.

## 1494 — Migrate pinned IntentData handoff store

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.IntentData` implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9 (upstream blob `9e6bcb360aa0f2cf90a939d4313c9df5649a7df0`). Preserves synchronized keyed/generated-key put, nullable input behavior, typed one-shot get/removal and UUID keys without changing its in-memory ownership semantics.
- Added JVM contract regression source for keyed and generated-key values, one-shot consumption, null handling and replacement. Tests have not been executed.
- Dependency inventory correction: current main already contains `RealPathUtil`, `Context.externalFiles`, URI read/write/stream/PFD helpers and `SelectItem<T>`; these must be reused. `HandleFileContract` remains open because `HandleFileActivity` and its real UI dependencies are not yet migrated. BottomWebViewDialog remains blocked by its remaining UI/layout/import/download dependencies. No Gradle, CI, APK, artifact download or server action.

## 1493 — Migrate pinned generic SelectItem dialog contract

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.lib.dialogs.SelectItem<T>` data class (blob `71a8f613a45a6b57673cbe09d5352637d4cf2ef4`) into the app module. It preserves generic typed values, nullable values, title and title-based toString() behavior; no selector implementation or UI behavior is fabricated.
- Added JVM contract regression source for generic, nullable and structured values. Tests have not been executed.
- This closes only the leaf SelectItem type required by HandleFileContract and BottomWebViewDialog. HandleFileContract still requires HandleFileActivity, IntentData, RealPathUtil, externalFiles and URI/file helpers; BottomWebViewDialog still has additional missing bindings, online-import flow, HTTP/download/UI dependencies. SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK action.
 
## 1492 — Close BottomWebViewDialog dependency inventory before host migration

- 日期：2026-12-17。
- Rechecked the pinned BottomWebViewDialog (1363 lines) and VerificationCodeDialog against the current main tree. Confirmed WebViewPool, PooledWebView, WebJsExtensions and WebCacheManager already exist; WebCacheManager delegates to the existing CacheManager facade, so these are not missing migrations.
- BottomWebViewDialog remains blocked by absent DialogWebViewBinding/layout, OnLineImportActivity, HandleFileContract, NoStackTraceException, HTTP response helpers, selector types, Download, ACache/GSON/serialization helpers and UI extensions. VerificationCodeDialog separately requires BaseDialogFragment, its binding/layout, VerificationCodeViewModel, ImageProvider, PhotoDialog, alert/theme/viewbinding helpers. VerificationCodeActivity requires BaseActivity and ActivityTranslucenceBinding.
- No placeholder or duplicate HTTP/Cookie/WebView owner was introduced. SourceVerificationUiHost remains uninstalled; verification stays fail-closed. No source migration is claimed in this inventory record. Tests, Gradle, CI and APK were not run.
 
## 1491 — Migrate pinned WebJsExtensions asynchronous WebView bridge

- 日期：2026-12-17。
- Migrated the pinned WebJsExtensions implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a into its original package, retaining its RssJsExtensions inheritance, weak WebView/callback references, navigation coroutine context, config forwarding, asynchronous request dispatch, CacheManager in-memory result handoff, JavaScript success/error callbacks, synchronous JavaScript API wrappers and both complete injection scripts.
- Unified nameJava, nameCache, nameSource and nameBasic with WebViewJavascriptInterfaceNames, the exact registry already used by WebViewPool.release() for interface cleanup. This prevents per-class random bridge names from escaping pooled-WebView cleanup. Added a registry-owned result callback name while retaining the pinned random URL and JS injection structure.
- Added source-contract regression coverage for request dispatch, all async bridge operations, cache callback handoff, injection scripts and pool-name consistency. Tests have not been executed.
- This migrates the bridge implementation only. BackstageWebView still fails closed for rule mode; BottomWebViewDialog installation, VerificationCodeActivity and SourceVerificationUiHost lifecycle remain open. No Gradle, CI, APK, artifact download or server action.

## 1490 — Migrate pinned RssJsExtensions host bridge

- 日期：2026-12-17。
- Migrated the pinned `RssJsExtensions` implementation into its original package, preserving weak Activity/source ownership, source `put/get` helpers, search/add-book/photo actions, login routing, RSS/search/explore navigation, active reader Book/Chapter selection and AnalyzeRule content/URL APIs.
- This is the RSS/reader host superclass only. `WebJsExtensions` request callback bridge, BottomWebViewDialog, VerificationCodeActivity host installation and browser/captcha end-to-end lifecycle remain open. No UI host is installed by this change; verification remains fail-closed.
- Added source-contract regression coverage for the migrated host API and routing anchors. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1489 — Restore verification attempt/result coordination

- 日期：2026-12-17。
- Migrated the pinned `VerificationResult` variants, `VerificationFlightRegistry`, source/host-scoped flight key normalization, owner/waiter coalescing, retry-on-abandon, failure propagation, timeout, cancellation and lease cleanup.
- Restored `SourceVerificationHelp` attempt lifecycle: unique result keys, waiter thread wakeup, UI close callback attachment, cancellation cleanup, `checkResult`/`setResult`/`getResult`/`clearResult`, and the pinned Response/Refetch behavior.
- Replaced direct Activity launches with an explicit lifecycle-bound `SourceVerificationUiHost` registry. No host is installed yet; browser/captcha requests therefore fail closed with a clear error instead of fabricating an empty response or successful verification. The real WebJsExtensions/BottomWebViewDialog/VerificationCodeActivity UI owner remains open.
- Restored the `JsExtensions` imports and call-site types for `SourceVerificationHelp` and `VerificationResult`.
- Added unit regression sources for coalescing, abandonment/retry, failure propagation, host-key normalization and flight eligibility. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1488 — Restore the pinned JavaScript ThemeConfig projection

- 日期：2026-12-17。
- Migrated the exact `ThemeConfig.getDurConfig(context)` day/night projection used by `JsExtensions`, including the pinned `Config` field set, equality/hash behavior and `toMap()` keys. Restored the eight pinned Material Design fallback color resources used when preferences are absent.
- This closes the JavaScript theme-config read projection only; the broader theme editor/apply lifecycle (custom theme import/export, background image download/cache, activity recreation) is not claimed as migrated.
- Removed unused `SourceVerificationHelp` and `VerificationResult` imports from the current `JsExtensions` interface; its active browser/verification path is through `RhinoSourceHostCapabilities`, whose interactive UI methods remain fail-closed. The pinned verification attempt/result lifecycle is still open and must not be considered complete.
- Added a unit regression source for the exact `Config.toMap()` field names and nullable background path. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1487 — Migrate BookSource SourceHelp onto the existing Room catalog

- 日期：2026-12-17。
- Added atomic `LegadoRoomBookSourceCatalog.removeAll()`: it validates every requested typed BookSource row, raw JSON extension and SearchBook child snapshot before the first cascade delete. If any later target is inconsistent, the transaction rolls back and earlier sources remain intact.
- Added `adjustSortNumber()` through the catalog's lossless persist path. It repairs duplicate/out-of-range customOrder values while retaining unknown BookSource JSON fields. `FileBookSourceCatalog` exposes both operations.
- Migrated the supported BookSource portion of `SourceHelp`: key lookup materializes the actual app `BookSource` from retained rawJson and checks identity; insert applies the pinned 18+ host list; enable, single/bulk delete, BookSourcePart delete and order repair use the existing Room writer. Successful deletion then clears SourceConfig-owned keys, shared JS globals and AppCacheManager source variables.
- RSS CRUD remains fail-closed because no RSS catalog/article writer exists. Video playback remains fail-closed because its UI/service owner is absent. The pinned active-reader fallback through ReadBook/AudioPlay/ReadManga is not claimed; current lookup requires an explicit source key.
- Added Room instrumentation regression sources for atomic multi-source deletion and order repair preserving unknown JSON. Tests have not been executed. The 18+ domain asset was migrated from the pinned commit.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1486 — Restore SourceConfig with live catalog ownership

- 日期：2026-12-17。
- Migrated pinned `SourceConfig` score APIs (`setBookScore`, `getBookScore`, `getSourceScore`) and source-owned preference cleanup. The cleanup derives protected source identities from the existing Room-backed `FileBookSourceCatalog`, then applies the pinned longest-known-source-prefix ownership rule so overlapping source names do not delete another source's score keys.
- Catalog read failure now aborts preference cleanup; it never treats an unreadable catalog as empty. No new database/table or second source writer was introduced.
- Added pure unit regression sources for overlapping source prefixes, protected owners and empty removal. Tests have not been executed.
- `SourceHelp` itself remains open: it also owns source lookup/CRUD, 18+ import filtering, sorting, cache/shared-global invalidation and active reader source selection. Current tree lacks the pinned `ReadBook`/`AudioPlay`/`ReadManga` context owners and an RSS catalog writer; those gaps must be handled explicitly rather than hidden behind a partial same-name facade.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1485 — Restore pooled BackstageWebView and source-aware host dispatch

- 日期：2026-12-17。
- Migrated the pinned non-rule WebView service stack: `WebViewRequestConfig`, `VisibleWebView`, `PooledWebView`, `WebViewPool`, `WebSettingsExtensions` and `BackstageWebView`. Request configuration moves User-Agent into WebSettings and strips the CookieStore internal marker and proxy header from additional request headers. The pool removes stale pinned JavaScript interface names before reuse.
- `RhinoSafeSourceJavaExtensions` now carries the current source's retained `rawJson` and navigation context to `RhinoSourceHostCapabilities`. The SharedPreferences host materializes the actual app `BookSource`, verifies `getKey() == sourceId`, obtains `getHeaderMap(true)`, and routes `webView`, `webViewGetSource` and `webViewGetOverrideUrl` through `BackstageWebView`. The source ID remains the CookieStore synchronization tag; no second OkHttp client or CookieStore was introduced.
- `BackstageWebView(isRule=true)` deliberately remains fail-closed. The pinned `WebJsExtensions`/`RssJsExtensions` JavaScript rule bridge has not been migrated; no reduced same-name bridge or silent-success placeholder was added.
- Added unit regression sources for WebView header filtering/preload eligibility and Android instrumentation sources for source-aware HTML/JavaScript evaluation and pooled interface-name cleanup. Tests have not been executed.
- Remaining `JsExtensions` service dependencies absent from the current tree include `SourceHelp`, `SourceVerificationHelp`, `VerificationResult`, `BatchContentContext`, `ThemeConfig`, `OnLineImportActivity` and `BottomWebViewDialog`. Their real call contracts and UI/service ownership remain open; do not replace them with empty classes or `Any?`.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1484 — Restore HTML GlideImageGetter, SVG/data-URI and GIF lifecycle

- 日期：2026-12-17。
- Migrated the pinned `GlideImageGetter` HTML ImageGetter: inline SVG/data-URI decoding through existing `SvgUtils`, UrlOption parsing/width/style alignment, cached Glide targets, sourceOrigin option, GIF animation lifecycle, TextView invalidation/layout notification and lifecycle-bound requests.
- The pinned appDb facade in this repository intentionally has no `bookSourceDao`; the getter resolves its real `BookSource` from the already-installed `MangaImageContext` (which is materialized from the retained raw BookSource JSON by `BadcatReadingEngineRegistry.installMangaContext(book)`). No second Room owner or blocking DB lookup was added.
- Corrected the Glide module's `java.io.File` import for its existing String→File registration and clarified the Data URL loader's explicit-false-only option behavior.
- Added an instrumentation regression source for inline SVG data URI bounds. Tests have not been executed. There is still no active manga/HTML reader call site in this repository to install/clear the context or own the getter lifecycle; the helper itself is migrated, but UI hookup is not claimed complete.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1483 — Restore Glide public loader options and ImageLoader facade

- 日期：2026-12-17。
- Restored the pinned `OkHttpModelLoader` option/loader ABI and `OkHttpModeLoaderFactory` name as adapters to `SharedGlideUrlModelLoader`. Existing `loadOnlyWifi`, `sourceOrigin` and `manga` options now resolve to the same shared-transport options; Glide registration uses the pinned factory facade, not a second loader/client.
- Migrated the pinned `ImageLoader` facade for path auto-detection, Fragment/Lifecycle requests, Bitmap loads with sourceOrigin, File loads and Drawable/Uri/Bitmap/ByteArray/resource overloads. Added the pinned `RequestManager.lifecycle(Lifecycle)` observer adapter.
- Corrected `LegadoDataUrlLoader` option semantics to match upstream: unspecified manga option still accepts data: URLs; only an explicit `mangaOption=false` declines the model. The Data URL instrumentation regression now exercises the default option path; added unit source for unspecified/false option selection.
- The repository still has no local `GlideImageGetter`/HTML reader call site or manga-reader lifecycle to install/clear the image context. Those UI host connections remain open; no placeholder call site was invented.
- Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1482 — Restore async bitmap recycling and manga image progress callbacks

- 日期：2026-12-17。
- Migrated the pinned process-wide single-thread `globalExecutor` and `AsyncRecycleBitmapPool`; Glide bitmap `put()` now returns after queueing the recycle operation, while the underlying `BitmapPool` still owns all other pool methods.
- Restored pinned Glide memory sizing, the async bitmap pool, ImageDecoder bitmap support, disk-cache sizing and release log-level policy in `BadcatGlideModule`. The module initializes the app's real `AppConst`/`AppConfig` host context before reading preferences.
- Migrated `OnProgressListener`, `ProgressManager` and `ProgressResponseBody`. URL-option suffixes are normalized using the same public `AnalyzeUrl.paramPattern`; callbacks are posted to the main looper and completion removes the listener.
- Manga Glide requests now wrap the existing caller-owned response body with `ProgressResponseBody` and acquire the already-installed source-keyed `AnalyzeUrlHttpRuntime` limiter before transport. This matches pinned `okHttpClientManga` behavior without adding an interceptor, client or CookieStore.
- Added instrumentation regression sources for off-caller-thread bitmap recycling and URL-option-aware manga progress completion/removal. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1481 — Restore manga image decoding and data-URI loading over the shared transport

- 日期：2026-12-17。
- Migrated the pinned `ImageUtils.decode/skipDecode` dispatch for real `BaseSource`, `Book`, `BookSource` and `RssSource` instances. Image-decode scripts receive the pinned `book`, `result` and `src` bindings; Rhino execution remains on the owning coroutine context.
- Added an atomic `MangaImageContext` containing the app's actual `Book` and `BookSource` objects. `BadcatReadingEngineRegistry.installMangaContext(book)` locates the source by `book.origin`, materializes the real pinned app `BookSource` from the catalog's untouched `rawJson`, and verifies its source identity. The engine DTO is only a lookup descriptor, never passed to `BaseSource.evalJS`.
- `SharedGlideUrlDataFetcher` now handles `mangaOption`: it builds the pinned `AnalyzeUrl.getGlideUrl()` context from the active Book/BookSource, forwards its resolved headers/cookies through the same `SourceRequestClient.executeOwned()`, keeps the live response owner for undecoded streams, and runs `ImageUtils.decode(..., isCover=false, source, book)` for configured manga image rules. No second OkHttp client or CookieStore is created.
- Migrated and registered `LegadoDataUrlLoader` for `String → InputStream` only when `mangaOption` is enabled. It uses `AnalyzeUrl.getByteArrayAwait()`, the same live manga context and `ImageUtils` decoder, with coroutine/stream cancellation.
- Added regression sources for actual BookSource materialization, manga GlideUrl shared transport/headers/cookies, data-URI Glide decode and ImageUtils no-rule passthrough. Tests have not been executed. The current repository has no manga reader UI call site yet; the explicit context-install/clear API is ready for that later integration. Full `ReadManga` reader lifecycle/UI is not claimed complete.
- Static source review only. No Gradle, CI, APK, artifact download or server action.

## 1480 — Restore GlideUrl fetcher over the shared transport

- 日期：2026-12-17。
- Registered a dedicated `GlideUrl → InputStream` ModelLoader/DataFetcher instead of Glide's default URLConnection fetcher. It sends the live `GlideUrl` headers through the installed `SourceRequestClient.executeOwned()`, uses the existing CookieStore keying, and closes/cancels the caller-owned response with Glide lifecycle callbacks. No OkHttp client or CookieStore is created.
- Restored `loadOnlyWifi` and `sourceOrigin` options. When sourceOrigin is supplied, the loader resolves the installed ReadingEngine source and delegates to its existing source-aware `fetchCoverImage()` path, preserving source `coverDecodeJs`. The ReadingEngine factory now publishes the already-created engine for this loader; it does not construct another engine or transport.
- Migrated pinned String-to-File `FilePathLoader` and registered it ahead of Glide's default loader.
- Added instrumentation regression sources for direct shared-transport GlideUrl loading and sourceOrigin/coverDecodeJs delegation, plus FilePathLoader unit sources. Tests have not been executed. `mangaOption` remains explicitly fail-closed until the pinned `ReadManga.book` decoder host is migrated; `LegadoDataUrlLoader`, async bitmap-pool recycling and progress callbacks also remain open. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1479 — Complete Media3 DataSpec method and raw-byte body transport

- 日期：2026-12-17。
- Appended replayable `SourceHttpRequest.bodyBytes` without changing existing positional constructor arguments. `OkHttpSourceRequestClient` now snapshots raw bytes into a repeatable OkHttp RequestBody and sends only an explicitly supplied Content-Type; no charset conversion or string-body coercion is applied. Conflicting string/raw/multipart bodies are rejected.
- Media3 `SharedTransportHttpDataSource` now dispatches GET, POST and HEAD DataSpecs through the same `executeOwned()` transport. POST payloads are copied as raw bytes; GET/HEAD bodies fail explicitly rather than being silently dropped. Existing Range, CookieStore, cancellation and response-owner behavior is retained.
- Added DataSource regression sources for POST binary bytes and HEAD, plus an integration-contract local HTTP fixture that checks exact binary bytes received by OkHttp. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1478 — Migrate Media3 HTTP playback onto the shared owned-response transport

- 日期：2026-12-17。
- Added `SharedTransportHttpDataSource`, a Media3 `HttpDataSource` backed exclusively by the installed `SourceRequestClient.executeOwned()`. The synchronous `open()` contract is bridged on `Dispatchers.IO`; `close()` cancels a pending coroutine/Call or the handed-off live response body. No stock `OkHttpDataSource.Factory`, new `OkHttpClient`, or second CookieStore is created.
- Implemented DataSpec Range generation, 206 range validation, local skip when a server ignores Range with 200, gzip/identity negotiation, response status/header/final-URI/content-length exposure, bounded error-body capture, transfer callbacks, and caller-owned response cleanup. The first playback adapter intentionally accepts GET without a body; DataSpec POST/HEAD and binary POST-body parity remain open.
- Restored the pinned ExoPlayer player/media-source factory path and a 100 MiB `SimpleCache`/LRU `CacheDataSource` chain, with `DefaultDataSource` preserving local file/content URI dispatch. Added the explicit Media3 database dependency. ResolvingDataSource runs before the cache so the encoded URL is normalized before cache lookup.
- Added regression sources for 206 Range, 200 Range fallback, open-ended Range, 416 status mapping and close-during-open cancellation. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

## 1477 — Restore pinned ResolvingDataSource URL/header resolution

- Added a production ResolvingDataSource.Factory adapter that unwraps the pinned 🚧 + Gson header payload before the supplied upstream DataSource opens. It merges MediaItem headers over existing DataSpec headers and preserves position, length, key, flags and customData. Malformed header JSON follows upstream behavior: strip the encoded suffix and continue without decoded headers.
- The factory accepts its upstream DataSource.Factory from the caller and owns no HTTP client. This does not yet supply the required shared SourceRequestClient network factory, Range/status/response-owner lifecycle or the 100 MiB cache chain; those remain open.
- Added unit regression sources for delimiter removal, header precedence, metadata preservation, plain URLs and malformed JSON. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1476 — Restore pinned MediaItem URL+headers encoding

- Replaced AnalyzeUrl.getMediaItem()'s URI-only result with the pinned ExoPlayerHelper.createMediaItem(url, headers) contract. The URL is followed by the upstream 🚧 delimiter and Gson JSON Map<String,String>; AnalyzeUrl first applies its existing CookieStore/header merge.
- Added the original-package ExoPlayerHelper.createMediaItem() adapter and regression tests for ordered headers and empty headers. This is the MediaItem encoding slice only: ResolvingDataSource, shared SourceRequestClient-backed Media3 network DataSource, Range/close cancellation and the 100 MiB cache chain remain open. No independent OkHttp client is created.
- Static source review only. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.

## 1475 — Migrate pinned InputStreamDataSource and Media3 dependency baseline

- Migrated the pinned Legado `InputStreamDataSource` implementation under the original package, preserving DataSpec position/length handling, transfer lifecycle callbacks, unknown-length EOF behavior and known-length truncation errors. The DataSource owns only the supplied InputStream; it does not create an HTTP client.
- Added the pinned Media3 1.10.1 `media3-exoplayer` and `media3-datasource-okhttp` dependencies, matching the fixed upstream version catalog. Added Android instrumentation regression source for range reads, unknown-length streams and premature EOF.
- This closes the reusable stream adapter/dependency foundation only. It does not yet migrate `ExoPlayerHelper`, the URL+headers MediaItem encoding/ResolvingDataSource, HTTP/cache lifecycle, or the shared-transport-backed Media3 network DataSource. Do not wire Media3's stock OkHttpDataSource.Factory to a new client; the next step must adapt the existing `SourceRequestClient.executeOwned()` response lifecycle.
- Static source review only; instrumentation tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1474 — Preserve source login headers for caller-owned live responses

- Extended `SourceLoginSessionRequestClient` to apply the same pinned source/login/URL-option header merge before delegating `executeOwned()`. This keeps authentication semantics intact for streaming consumers that take ownership of the live OkHttp Call/ResponseBody, including the upcoming Media3 DataSource host.
- Added regression source asserting saved login headers reach the owned request and the exact live response owner is returned unchanged. No additional client is created by the production adapter.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1473 — Restore AnalyzeUrl GlideUrl headers over the shared image request path

- Migrated the pinned public `AnalyzeUrl.getGlideUrl(): GlideUrl` behavior and `GlideHeaders` adapter. It calls the same AnalyzeUrl cookie merge and exposes the resolved URL plus source/URL-option headers to Glide without copying away the live header map.
- Added a focused regression source covering the resolved image URL, source Referer/User-Agent headers and URL-option headers. The app's existing `SourceCoverModel → ReadingEngine.fetchCoverImage → SourceHttpGateway` image path remains the production shared-transport route; no parallel OkHttp client or CookieStore was added.
- Media3 playback is still not closed: the current local `getMediaItem()` returns a URI-only MediaItem and the pinned ExoPlayer header transport/cache stack has not been migrated. Full pinned Glide fetcher/decoder option parity also remains open.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.

## 1472 — Migrate AnalyzeUrl multipart upload through the shared transport

- Added a typed multipart-part contract to SourceHttpRequest at the end of the data class to preserve existing positional constructor compatibility. File-backed parts are reopened for each write; ByteArray and String payloads are replayable across retries; ordinary fields, names, filenames, MIME types and multipart subtype are retained.
- The existing OkHttpSourceRequestClient builds MultipartBody and executes it through its existing per-proxy client, CookieStore/CookieJar, redirect, timeout and retry path. Ambiguous simultaneous string-body and multipart requests are rejected.
- AnalyzeUrl.upload() parses the pinned JSON form map, replaces the exact fileRequest marker with supplied file metadata, preserves other file/map and scalar fields, forces POST, enters the shared source limiter and returns the actual StrResponse through SharedHttpHelperAdapter. No second client or one-shot stream is introduced.
- Added transport-body and app-dispatch regression sources. Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action. Glide/media, WebView/webJs and remaining response/error timing parity remain open.

## 1471 — Preserve mutable AnalyzeUrl headerMap and CookieStore semantics

- Request creation now replays JS-visible `headerMap` additions, edits and removals into the shared SourceRequestFactory while keeping the source-level `proxy` field separate from URL-option/script-added ordinary headers.
- Restored AnalyzeUrl's per-request CookieStore merge and CookieJar marker behavior through the existing app CookieStore facade, which is backed by the same persistent/session store used by the shared source transport. No second cookie database or HTTP client is introduced.
- Added regression source for mutable header-map changes and updated shared-transport tests to install/reset a fake CookieStore backend. Tests have not been executed.
- Static source review only. Glide request headers/media integration, multipart, WebView/webJs and full response/error timing remain open; no Gradle/test/CI/APK or server action.

## 1470 — Migrate AnalyzeUrl UrlOption and network-option helpers

- Added the pinned nested `AnalyzeUrl.UrlOption` class and public `AnalyzeUrl.paramPattern` ABI, including headers/body coercion, retry/type/webView/webJs, timeout, redirect, dnsIp/resolveIp, js/bodyJs, serverID and WebView delay accessors.
- Migrated the pinned `AnalyzeUrlNetworkOptions.kt` helper implementation for timeout/boolean parsing, IPv4/IPv6 dnsIp parsing, scoped DNS, proxy incompatibility, redirect-before-WebView decision and derived timeout policy. Actual source requests continue to use the existing SourceRequestFactory/SourceRequestClient policy path; these helpers do not instantiate a new client owner.
- Added regression source for UrlOption getters/setters and coercion boundaries. Tests have not been executed.
- Static source review only; no Gradle compile/test, Cronet artifact download, CI, APK or server action. Mutable headerMap, multipart, Glide/media, WebView/webJs and complete AnalyzeUrl response/error timing remain open.

## 1469 — Restore the AnalyzeUrl app call-site adapter over shared transport

- Added the fixed-package `io.legado.app.model.analyzeRule.AnalyzeUrl` app runtime entry used by existing `JsExtensions.kt` call sites (`ajax`, `ajaxAll`, `ajaxTestAll`, `connect`, downloads, archive fetches and font fetches). It binds the real `BaseSource`, `Book`, `BookChapter`, Rhino script scope, source variables and request context.
- URL initialization now runs pinned `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, URL-option parsing/page tokens and URL-option `js` before query/form encoding. Normal text, binary `type`, raw Response and InputStream calls use the installed `SourceRequestClient` via `SharedHttpHelperAdapter`; the same app factory-owned transport, CookieStore and source limiter are reused.
- `BadcatReadingEngineFactory.create()` installs its existing `SourceLoginSessionRequestClient` and shared limiter into `AnalyzeUrlHttpRuntime`; no second OkHttp client is created.
- Added regression source for static option parsing, shared transport dispatch, query encoding and skipRateLimit. Tests have not been executed.
- Explicit remaining boundaries: upstream `UrlOption` nested public ABI, mutable header-map semantics, `getGlideUrl`/media-item helper parity, multipart upload, WebView/webJs and full exception/call-time parity require further closure. The new adapter is not a claim of complete AnalyzeUrl parity.
- Static source review only. No Gradle compile/test, Cronet artifact download, CI, APK or server action. Stage 3 remains open.

## 1468 — Migrate Cronet engine, callbacks and shared transport integration

- Migrated pinned CronetHelper engine initialization/custom-host mapping, AbsCallBack/NewCallBack/OldCallback response and redirect handling, CallbackResult/CallbackStep, both upload providers, CronetUnavailableException and CronetInterceptor.
- Cronet now enters through an app-layer interceptor provider injected into the existing OkHttpSourceRequestClient. It reuses that per-proxy client's Dispatcher executor and CookieStore jar; it does not create another OkHttpClient. Proxy-scoped clients omit Cronet, and explicit dnsIp/connectTimeout requests stay on the OkHttp path because Cronet cannot honor those request-specific overrides.
- Made the source-cookie request tag and cookie-merge contract public across the app/integration-contract module boundary. Cronet request/redirect cookies use the same LegadoCookieStoreJar; response cookies are saved only when the existing CookieJar marker requests persistence.
- Added integration-contract regression source proving the Cronet provider receives the exact shared dispatcher executor/jar, is ordered before decompression, and is omitted from proxy clients. Test source has not been executed.
- Static source review only. No Cronet artifact download, Gradle compile/test, CI, APK or server action. AnalyzeUrl call-site closure and runtime execution/acceptance remain open; Stage 3 remains open.

## 1467 — Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.

## 1466 — Migrate the pinned Cronet 152 dynamic native-loader adaptation

- Added the exact pinned Cronet 152 bytecode adaptation task. It checks the official `cronet_impl_native_java.jar` SHA-256 before patching only the two Cronet native library load call sites; it leaves the original downloaded JAR untouched and delays the loaded flag until successful completion.
- Added the pinned Cronet Loader implementation and host lifecycle facade, using the app module's generated BuildConfig version fields and the already-installed AppConfig context. The app dependency graph now includes the six unmodified Cronet Java JARs plus the adapted native implementation JAR, and release shrinker rules preserve Cronet reflective/JNI entry points.
- The adaptation task depends on the explicit artifact bootstrap task; it is not attached directly to preBuild or CI. The first normal compile that resolves Cronet runtime dependencies will provision the pinned artifacts.
- Static source review only. No artifact download, Gradle execution, test, CI, APK or server action. CronetHelper/engine initialization, callback and upload providers, CronetInterceptor, shared per-proxy client/CookieStore integration and AnalyzeUrl call sites remain open. Stage 3 remains open.

## 1465 — Restore pinned AppConfig Cronet switch and custom-host map

- Added the pinned `AppConfig.isCronet` preference lookup and the `customHosts/hostMap` JSON facade over the existing default SharedPreferences keys. Values are read on demand, so switching Cronet or editing host mappings does not leave a stale process cache.
- Added Android regression source for default-preference persistence, String/List host-map values and immediate preference changes. This supplies the real host configuration contract required by the upcoming Cronet interceptor/helper migration.
- Static source review only. No Gradle/instrumentation execution, CI, APK, artifact download or server action. Cronet runtime/loader/interceptor/callback integration remains open; Stage 3 remains open.

## 1464 — Pin Cronet 152 artifact acquisition and reconcile HTTP helper coverage

- Audited pinned `OkHttpUtils.kt` against current main. Request.Builder query/form/multipart/JSON/header helpers and ResponseBody text/BOM/charset/ZIP helpers are already present with regression sources. `SharedHttpHelperAdapter` already exposes live caller-owned Response/ResponseBody, StrResponse, raw bytes and live InputStream over the single shared transport; added regression coverage for `newCallResponse()` and `newCallResponseBody()`. No duplicate helper implementation or second OkHttpClient was added.
- Pinned `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`; added explicit artifact acquisition for seven Java JARs and five ABIs, plus the pinned upstream ABI MD5 manifest. The task verifies required artifacts and regenerates the manifest; it is not attached to `preBuild`.
- Static source review only. No artifact downloads, Gradle tests/build, CI, APK or server action. Cronet runtime classes, dynamic loader adaptation, interceptor/callback chain, shared-client integration and AnalyzeUrl call-site closure remain open. Stage 3 remains open.

## 1463 — Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.

## 1462 — Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.



## 1715 — Audit AnalyzeRule/AnalyzeUrl Phase 2 parity delta (SOURCE REVIEW ONLY; NO NEW PRODUCTION PATCH)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main `d229a52af4cb6e96ee65e3c14f17ad8f2b34e663`。
- Rechecked the complete public/private function bodies in `AnalyzeRule.kt` and `AnalyzeUrl.kt` against the pinned files, in addition to the current phase checklists and exclusion register. AnalyzeRule's selector, scalar/list, replacement, variable and script helper bodies otherwise match after normalizing formatting; its `getWebJsResult()` passes the current source context into the app-owned BackstageWebView adapter, an intentional host integration difference rather than a confirmed rule-result mismatch.
- AnalyzeUrl's request, byte/stream, multipart, cookie, and response paths contain already-recorded shared-transport adaptations (EX-URL-05 through EX-URL-09). No additional isolated production mismatch was confirmed in this pass. The source-key cookie namespace fallback and owned-response stream lifecycle remain deliberate shared-store/transport adaptations; do not replace them with a second upstream client or cookie store.
- One concrete compatibility gap remains deliberately gated: upstream `AnalyzeRule.ajax()` creates a normal AnalyzeUrl and permits nested URL-option `js/bodyJs` and WebView behavior; local `nestedAjaxHostCall` blocks those paths. The gate cannot safely be removed yet: the current synchronous Rhino host bridge would re-enter the same non-reentrant per-source Mutex, while evaluating against the active Rhino scope on the bridge worker violates scope thread ownership. The existing POC contract map (section 21.1–21.6) defines the required same-thread nested evaluator, transport-only worker, typed error and cancellation gates. Carry this exact gap into core Phase 3 (Rhino extension APIs/nested scopes); do not claim Phase 2 or upstream parity complete and do not silently bypass the gate.
- No production source/test changes in this audit; no Gradle/tests/CI/APK/workflow/server action. Phase 2 remains open.