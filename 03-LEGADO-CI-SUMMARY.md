# 第二类专属编号 750｜恢复 Legado 九宫格偏好并修正进度比较空值收窄

- 日期：2026-12-28；基线 main：`b1196c27e1b7ac1cc3b16aca0f8cc2ca41f6afde`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 失败证据：Run 51835787244 的 reader JVM job 在 `:app:compileDebugKotlin` 报告 `LegadoPageReaderView.kt` 对九项 `AppConfig.clickAction*` 的引用未解析；Run 51835787167 同 SHA 报告 `ReaderProgressSyncPolicy.kt` 对 nullable `BookProgress` 的属性访问无法通过编译。
- 修复一：在本地 AppConfig 补齐 pinned 上游 `pageTouchClick` 和九个 `clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR` 的读写属性，全部读写既有 DefaultSharedPreferences/PreferKey；默认值逐项对齐 pinned AppConfig（pageTouchClick=0，九项为 2/2/1/2/0/1/2/1/1）。这使 Canvas 九宫格点击配置真正读写用户原有偏好，而不是新增偏好空间。
- 修复二：将 nullable `BookProgress?` 显式收窄为非空 `progress` 局部变量，再按 pinned 比较顺序判断本地/远端章节索引和 UTF-16 位置；不改变比较语义。
- 上游核对：固定版本 `AppConfig.kt` 的九宫格默认值与 `pageTouchClick` 默认值已逐项对照；`BookProgress.kt` 确认字段为 `durChapterIndex` 与 `durChapterPos`。
- 验证：仅完成 GitHub 源码与历史 CI 日志静态核对；本次未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。提交使用 `[skip ci]`，不触发验证；此前两个失败 run 仍是失败证据，不能把本修复记作已通过。
- 安全边界：未修改原始 APK/数据、未访问服务器、未修改 workflow、未触发或取消 CI。WebView fallback 和旧阅读器保留。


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

## 2026-12-24 第三类专属编号 507 — 动态验证缓存 Bootstrap 的 CookieStore owner 重绑

- 新增 Android instrumentation 实际调用缓存 `BadcatRuntimeBootstrap.factory()`，在 CookieStore facade reset 后确认同一 factory、engine、backend 和 registry 被恢复/保留；finally 恢复 facade。
- 仅静态源码复核，Gradle/JUnit/Instrumentation/CI NOT RUN；[skip ci]，未启动第二层八大类验收。

## 2026-12-23 第三类专属编号 506 — Bootstrap cached Factory owner rebinding

- 补齐 505 的上层调用缺口：Bootstrap.factory() 命中既有 Factory 时先调用幂等 create()，使登录 UI、catalog helper 等直接 factory service 调用也重新绑定 CookieStore backend。
- 新增两条缓存返回路径的静态契约回归。当前提交使用 [skip ci]，Gradle/JUnit/CI 未运行；未启动第二层八大类验收。

## 2026-12-23 第三类专属编号 505 — CookieStore factory reuse lifecycle fix

- 修复已缓存 ReadingEngine 的 BadcatReadingEngineFactory 在 CookieStore facade 被替换/清空后直接 early-return，未重新经 singleton owner 安装 backend 的缺口。
- sourceCookieJar 现为 owner-backed getter，且 create() 在缓存 Engine 检查前重新获取；新增静态调用顺序回归。
- 当前提交使用 [skip ci]，因为 app/src/test 同时命中第一层和第二类 reader workflow 的 push path；Gradle/JUnit/CI 未运行。没有启动第二层八大类验收。

## 2026-12-23 第二类原生阅读器独立验收入口（1909，等待执行）

- 新增 `.github/workflows/legado-stage2-reader-tests.yml`：reader JVM 过滤回归、Android instrumentation 编译、API 28 与 API 35 reader instrumentation。
- 修复上一轮 Android instrumentation 编译日志暴露的测试源码/API 签名问题；未改阅读器生产逻辑。
- 第一层 push paths 不再包含 `app/src/androidTest/**`，防止仅 instrumentation 源码变化造成第一层重复触发。
- 验收必须核对精确 SHA、API 28/35 connected XML、reader JVM XML、测试执行数量与失败/跳过项；artifact 上传成功不代表通过。
- 当前状态：待提交后运行，NOT VERIFIED；不替代第三类 Room 专项或其他类别验收。

## 2026-12-23 第二层 Room 专项状态 — 首轮编译失败，源码已修正待复验

- Run 51232794928 / workflow 463241372 / SHA e0665a8e23b9d92d1abe99bb4a2d37a3606ea710：KSP/Schema 成功；Android instrumentation 编译失败（8 条 Kotlin 诊断，7 个测试文件）；API 35 emulator 未执行；artifact 上传步骤成功但无测试通过证据。
- 已修正相关测试源码中的导入、Parcelable 读取、字节范围定位、DataSpec Long 参数、ParagraphTextMetrics 参数名和 Charset 参数。未改生产逻辑。
- 该 Room 专项工作流不是第二层八大类完整验收；八大类完整验收仍未启动。当前修复提交后的精确 SHA 结果待跟踪。

## 2026-12-23 当前状态 — 第三类第六项 Android E2E instrumentation 源码已补齐（记录 503）

- 已新增真实宿主链 instrumentation 回归：受控 transport + source catalog fixture，执行 Search → Detail → TOC → Room Book/BookChapter persistence → pinned WebBook chapterContent → BookHelp cache read-back。
- 测试以唯一书籍身份隔离并在 finally 清理 BookHelp 文件缓存、Room Book/章节；恢复 AnalyzeUrlHttpRuntime 与全局 engine registry。测试源码静态审查完成，**NOT RUN**。
- 第一层既有 Run #585（SHA `3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`）仍通过；本次提交不触发 CI。第二层八大类和 Android instrumentation 均未启动，未构建 APK、未访问服务器、未改 workflow/原始 APK/数据。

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

## 已完成状态 — Gate 4 双组合根动态回归已由 Run #585 验证通过

- 第三类 501 新增 BadcatFactoryCompositionRequestParityTest，从两个生产 factory 的真实 Rhino @js:java.ajax(...) 路径观察 recording transport；BadcatReadingEngineFactory 仅替换为内存 catalog fixture，生产 runtime/adapter/login-session wrapper 不替换。
- 本次测试命中 app/src/test/**，随同一次真实代码提交触发唯一第一层 run；在精确 SHA 结果出来前不宣称 Gate 4 通过。PoC-3 仍 NOT APPROVED，第二层八大类仍 NOT STARTED。

## 上一轮第一层状态 — Run 51224635954（PASSED）

- 精确运行 Run 51224635954（workflow 448736911，event=push，SHA `5bf0acb98179833ab09ccc7088b15aec147aee2d`，run #584）全部成功；所有 job/step 均 success。
- Integration contract 1,252/1,252；App JVM 1,312/1,312；两套 XML failures=0、errors=0、skipped=0。固定 Rhino artifact 与扩展源码恢复/校验、App JVM 全量测试、报告上传全部成功。
- `SourceRequestPolicyCompositionParityTest` 的 XML 为 tests=1、failures=0、errors=0、skipped=0；报告 artifact `17616973299`。
- 第一层通过不代表 PoC-3 Gate 4 或六项门禁通过：尚未从两个完整 Android composition roots 观察 live request，nested AJAX/URL-option JS/bodyJs/WebView 继续 fail-closed。第二层八大类仍 NOT STARTED。


## 当前第一层状态 — Run 51220326325（PASSED）

- 精确运行 Run 51220326325（workflow 448736911，event=push，SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b`）全部成功：integration-contract 1,252/1,252；App JVM 1,312/1,312；两套 XML 均 failures=0、errors=0、skipped=0。
- 固定 Rhino artifact 与扩展源码恢复/校验、App JVM 全量测试和报告上传全部成功。测试报告 artifact：17614448738。
- 第三类两项 fixture/path 问题见记录 498。第一层已通过；第二层八大类仍 NOT STARTED。没有手动 dispatch、取消 CI、改 workflow 或访问服务器。

## Run 51218452660 失败归因（已由 Run 51220326325 复验闭合）

- 精确运行 Run 51218452660（workflow 448736911，event=push，SHA `e04c0d4a90872b724e2069cabab03a84b3cc211c`）已完成：integration-contract、固定 Rhino artifact 与扩展源码恢复全部通过；App JVM 1,312 项中 2 项失败，非超时。
- 两项均为第三类测试路径/夹具错误，详见记录 498：BaseSource fixture 漏 rawJson；AnalyzeUrl 测试把 pinned BaseSource 的真实 AnalyzeUrl 路径与 fallback Java bridge callback 混用。
- 测试 fixture 与 fallback 测试边界已修正，并由 Run 51220326325 精确 SHA 复验通过。第二层八大类仍 NOT STARTED；不手动 dispatch、不取消运行、不改 workflow、不访问服务器。

## 当前第一层状态 — Run 51216991290

- Run 51216991290（workflow 448736911，event=push，SHA `23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`）通过 integration-contract、固定 Rhino artifact 与扩展源码恢复；App JVM 1,312 项中仅 3 项失败，较 Run 51213260502 的 13 项减少 10 项。
- 3 项均属第三类测试契约校准，见记录 497；clearSourceState/nested AJAX 回归已通过。第二类 SVG reader 1908 在本轮通过，无第二类失败。
- 当前提交已修正 3 项测试契约；新 SHA 提交后仅跟踪唯一自动第一层运行。第一层范围不变；第二层八大类仍 NOT STARTED。不得手动重复 dispatch、取消 CI、改 workflow 或访问服务器。

## 当前第一层状态 — Run 51213260502

- Run 51213260502（workflow 448736911，event=push，SHA `36b618703596f9e6feb5b31f977787473cd59aea`）通过集成契约、固定 Rhino artifact 与扩展源码检查；App JVM 1,312 项中 13 项失败（第三类 12、第二类阅读器 1），非超时。
- 修复与类别拆分见第三类 496、第二类 1908；真实源码/回归变更提交到 main 后按精确 SHA 跟踪唯一自动第一层 run。
- 第一层仅含 integration-contract、固定 Rhino 校验与 App JVM tests（含已授权第二类测试）；第二层八大类仍 NOT STARTED。不得手动重复 dispatch、取消 CI、改 workflow 或访问服务器。

## 2026-12-23 follow-up — Run 51211850389 test-source visibility repair

- Exact-SHA first-layer Run 51211850389 (workflow 448736911, push SHA `bf23826a69df5b57645b8618652c3a8d2c0de98b`) passed integration contracts, pinned Rhino artifact verification and extension-source restoration, then failed before JUnit execution at `:app:compileDebugUnitTestKotlin`.
- Compiler reported four inaccessible calls in `RhinoEmbeddedUrlScriptEvaluatorTest.kt`: the shared `BookSource.withPinnedRawJson()` top-level fixture helper was declared `private` in `RhinoSourceScriptRuntimeTest.kt`. Kotlin file-private visibility prevents reuse from another test file; this was a test-source visibility defect, not a production runtime failure.
- Minimal correction: change only that helper's visibility from `private` to `internal`, preserving its implementation and all four fixture assertions. No production source, pinned upstream, reader implementation, workflow, timeout, or second-layer scope changed.
- Classification: third-category Rhino test fixture. The separate second-category reader contract tests compiled as far as this compiler stage; no reader issue is reclassified into this record.
- Status: TEST-SOURCE VISIBILITY FIX APPLIED; exact-SHA first-layer revalidation pending. Do not manually dispatch, cancel runs, edit workflow, or start second-layer eight-category acceptance.

## First-layer revalidation after run 51161023192

- Run 51161023192 (workflow 448736911, push SHA `609676856a3c45496f6e267742a9c5e57eb7051a`) passed production Kotlin compilation, integration contracts and pinned Rhino artifact/source checks, then failed at `:app:compileDebugUnitTestKotlin`.
- The sole compiler error was in the third-category pure-JS fixture: an upstream `io.legado.app.data.entities.BookSource` was passed to the app-engine `RhinoSourceScriptRuntime.evaluate`, which correctly requires `app.badcat.engine.BookSource`. The fixture now calls `clearSourceState(sourceId)` to install the shared pinned manager before directly invoking `JsSourceEngine`; no model conversion was introduced.
- Second-category ReaderView duplicate local declaration is resolved; the second-category tests now pass test-source compilation.
- Next run must be checked against the exact new SHA. Do not manually dispatch a duplicate, cancel a run, edit the workflow, or start second-layer eight-category acceptance.

## First-layer revalidation after run 51160031065

- Run 51160031065 (workflow 448736911, push SHA `97d11dfdafda2bae6d52d5cf0b1e04fc973a0704`) passed integration contracts and pinned Rhino artifact/source checks, then failed at `:app:compileDebugUnitTestKotlin`; JUnit did not execute.
- Compiler findings were category-separated: second-category ReaderView contract test had a duplicate local `highlightRenderer`; third-category Rhino runtime test referenced `source` before its declaration. Both are corrected in this follow-up.
- This follow-up also corrects two third-category test fixtures: three-argument `java.getString` uses the runtime's `sourceGet` transport callback, and the fail-closed callTimeout assertion matches the host's actual unsupported-capability error.
- Next run must be verified against its exact SHA. Do not manually dispatch a duplicate, cancel a run, edit the workflow, or start second-layer eight-category acceptance.

## First-layer revalidation after run 51153556097

- Run 51153556097 (workflow 448736911, push SHA `fe474bf517096c377d2c937b3a8e45e9ddf7abbb`) completed with failure after App JVM tests began. Failures were separated by category: reader failures in second-category record 1906; Rhino/host/runtime failures in third-category record 494.
- This revision repairs the process-wide Rhino shared-scope manager lifecycle, test isolation for AnalyzeUrl transport, and the remaining pinned API/serialization assertions. The next run must be checked against the exact new SHA.
- Do not manually dispatch a duplicate, cancel a run, edit the workflow, or start second-layer eight-category acceptance.

## Current first-layer status — record 493

- Exact-SHA run `51149272187` (workflow `448736911`, event `push`, SHA `839823247a793845800067861ded7635f84a365b`) completed with failure. Production `:app:compileDebugKotlin` passed after record 492; failure occurred at `:app:compileDebugUnitTestKotlin` before JUnit execution.
- Four third-category App JVM test-source defects were confirmed: ContentTest still treated one-argument BaseSource.get(key) as a Jsoup Response; one pure-JS runtime test called suspend clearSourceState outside a coroutine; a BatchContentContext fixture converted pinned upstream BookSource into the app engine model; SourceScriptLocalFileStoreTest had a stray top-level `.toByteArray()` expression.
- Record 493 fixes those test sources only. No production behavior, pinned upstream contract, workflow, timeout, second-category reader implementation, or second-layer scope is changed.
- Next first-layer run must be verified against the exact SHA pushed for record 493. Run 511492 is evidence of production compile success only, not unit-test validation.
- First-layer workflow: `.github/workflows/legado-stage1-tests.yml` (ID `448736911`), covering integration contract tests, pinned Rhino artifact/source checks and `:app:testDebugUnitTest`; includes the previously authorized second-category App JVM tests.
- Second-layer eight-category acceptance remains NOT STARTED. No workflow edits, server access, APK build, original APK/data modification, or CI cancellation.


## 2027-01-02｜Run #667 失败项持续修复中

- 第一层 run 53211415879（workflow 448736911，push SHA fefd83cfba53a4f5149d335f5e8e84b9783ea7a9）失败；JUnit XML 实际统计 3,295 tests、23 failures、0 errors。失败分布包括 reader image/cache/local-book contracts、WAP production chain、batch cache contract、HtmlFormatter projection、Rhino source host overload、AnalyzeUrl shared-scope fixture、JS raw-response PPRule。
- 已准备修复：BookHelp 图片缓存先捕获 fence 再排队锁；PPRule 首段缩进仅识别已知 inline 标签；Canvas parser 把 pre 纳入块分隔；同步更新与现行 production path 不一致的源码契约断言。此状态需由新 SHA 的第一层结果验证。
- WebView E2E run 53211415808（run #16，SHA 同上）此前查询为 in_progress：instrumentation compile 成功，API28 执行中，API35 pending。未把它记为通过。后续必须重新查询准确状态。
- 当前尚未通过的其余失败继续按实际调用链排查；不得通过删测试、降低断言、跳过任务或人工伪造 CI 结果转绿。第二层八类验收未启动。

- Run #668（SHA 4ce314619b5453b80339d1b8b06101cbbd320b10）正在执行；第二轮测试夹具修订已基于 #667 XML 与当前 main 源码审查准备，需以随后新 SHA 的第一层报告复核。Run #667 的 23 项失败不得视为已全部解决。
