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

# Third-category Legado runtime and validation boundary summary

## Purpose

This file records only the current third-category six-item aggregate status and the separation between first-layer and second-layer validation. Detailed implementation records belong in 03-LEGADO-RUNTIME-INDEX.md and docs/task-registers/03-LEGADO-RUNTIME.md. Historical run-by-run diagnoses remain in the task register, not in this summary.

## Current status — record 477

- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Run 565 (50971912925, SHA 75a5cc375f020cef25fbd76df0e335b0b4fa53d9, workflow 448736911, event push) passed integration-contract and pinned Rhino artifact/12 extension-source checks, then exposed App JVM failures recorded in task record 477. The final javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest remained STARTED; the 45-minute workflow ended cancelled.
- Record 477 repairs BaseSource navigation wrapper callbacks for headers/login/refresh, removes ambiguous non-upstream ajaxTestAll(Object,long), adds cancellation polling on the Rhino owner context, prevents scope cleanup from masking initialization failures, and corrects stale JVM fixtures and the ABI manifest.
- First layer remains NOT VERIFIED until the exact new pushed SHA completes workflow 448736911. First-layer scope remains :integration-contract:test, pinned Rhino artifact and 12 extension-source checks, and :app:testDebugUnitTest. The 45-minute limit and workflow are unchanged.
- PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Second layer remains NOT STARTED.


- Fixed upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Third-category items 1–6 remain the aggregate reviewed scope; item 6 is the latest active implementation item.
- Record 473 fixes a verification-cancellation/UI-teardown race and adds a deterministic App JVM regression.
- Run 561 (SHA f107f83956b06163f27c196c02f55235c567ad7e) passed integration-contract and pinned Rhino artifact/source checks, but failed at App JVM test-source compilation before any App test executed. Record 474 aligns affected test fixtures/adapters with current production APIs.
- Run 562 (SHA 7dbba229fe4f03aef11f90b03bd3202a4535f51d) passed integration-contract and pinned Rhino artifact/source checks but failed App JVM test compilation with four remaining errors. Record 476 fixes the remaining CookieStore member qualification and nullable Jsoup Elements assertions.
- Run 563 (SHA 1029661f49ec6564796c210aeaa4d815d4bac524) was triggered by the real OkHttp test fixture correction in record 475 and is in progress. Do not cancel Run 562 or 563; record 476's push will trigger a further first-layer run.
- Records 474–475 contain genuine App JVM regression-source corrections under the first-layer push path filter. First layer remains NOT VERIFIED until a matching run for the latest repaired SHA completes.
- PoC-3 six gates remain NOT VERIFIED / NOT APPROVED; production nested AJAX/WebView stays fail-closed.
- Second layer remains NOT STARTED.

## First layer — one aggregate run

- Scope: :integration-contract:test, pinned Rhino artifact and 12 extension-source integrity checks, and :app:testDebugUnitTest (restricted Rhino host plus third-category app JVM regressions).
- Workflow: .github/workflows/legado-stage1-tests.yml (workflow ID 448736911).
- Startup: use workflow_dispatch when explicitly authorized and available; otherwise a real necessary code/test change matching the workflow's on.push.paths may trigger one atomic push to main. Confirm the exact pushed SHA with event push and workflow ID 448736911.
- Do not use empty commits, dummy tests, unrelated edits or workflow changes to manufacture a run. Documentation-only commits do not match the first-layer path filter.
- Do not start/cancel CI or validation without the user's explicit validation authorization.

## Second layer — separate extra acceptance

- Room KSP/schema export, API 35 Room instrumentation, API 28/35 WebView/RuleAnalyzer emulator coverage and the remaining eight-category full acceptance are separate second-layer work.
- The manual-only .github/workflows/legado-stage2-room-tests.yml is not part of the first-layer run and remains unstarted.

## Safety and authorization

- No server access; original APK and original local data remain untouched and read-only.
- No APK build, workflow modification, CI start/cancel or second-layer run is authorized by the source-edit scope.
