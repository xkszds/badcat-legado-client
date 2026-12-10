# Legado 核心任务快速入口（每次新会话先读）

> 目的：避免每次加载数万字历史清单。此文件是导航与当前状态快照，不替代证据原文；有冲突时以当前 main 源码、对应审计文档和真实 CI 记录为准。

## 每次必读顺序（控制在小范围）

1. `AGENTS.md`：持久规则与用户授权边界。
2. 本文件：当前任务、阻塞门槛、下一步。
3. `docs/project-completion-checklist.md`：只读本文下方的“快速状态摘要”和最新日期记录；不要默认通读 60KB 历史正文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读总索引的范围、分册映射和最新状态。
5. `03-LEGADO-CI-0601-0800.md`：只读 0694–0701 及当前相关条目；需要追查具体历史 CI 时，再按编号打开对应条目，不整册加载。
6. 只有处理 PoC-3 / nested ajax 时，才读取 `docs/audits/legado-runtime-poc3-service-contract-map.md` 的 §21.4–§24.8 和本任务涉及的源码/测试；不要先读整份审计报告。

## 当前项目基线（2026-12-10）

- 仓库：`xkszds/badcat-legado-client`；当前 main HEAD：`d8c5dc27f3cf8f9328d4c03a51d6580d8155e66d`。第三类第四册最新登记 0704（0601–0704，共 104 条）。
- 当前目标：补齐 Legado 核心；严格完成第一层契约与测试，不跳层，不进入第二层八大类验收。
- 0704 已按 pinned upstream `AnalyzeUrl.evalJS` 作用域拓扑加入 source-specific nested shared scope 与 per-stage child `ScriptBindings`：子作用域只链接 source jsLib/crypto shared layer 和 source shared-global handle，不继承调用者 lexical/rule-scope 变量；安全 host bindings、请求参数、baseUrl/result 单独注入。
- 应用层测试源码新增 var/let/const result shadowing、caller lexical isolation、child local declarations、jsLib helper、shared globalThis，以及 URL-js/bodyJs 两阶段同名局部变量和 source Mutex 单次获取断言。
- **验证仍未完成：** 0704 源码和测试尚未 Gradle 编译/执行；PoC-3 仍 **NOT APPROVED**。production composition roots 未接 nested evaluator，实际生产 nested java.ajax 仍保持 fail-closed。
- 六项 deterministic gate 仍以 §21.6 为准：#1/#2 有源码级应用集成覆盖但未执行；#3–#6 仍未执行。引擎级 Rhino 测试也未执行。
- 现有 Android workflow 会在测试后继续 assemble APK 和 live-source probes；没有安全的 Layer-1-only workflow，因此不启动它，不把 Run #5362 当作本轮 gate 证据。

## 不可越过的边界

- 原版 APK、原版应用数据只读；不覆盖原应用或其数据。
- 优先 GitHub；不把低内存服务器作为主构建环境。
- **未经用户明确授权，不启动/重跑/取消 CI，不修改工作流，不做第二层八大类完整验收，不做大规模真实书源导入/验收，不构建或交付 APK。**
- 当前只允许推进第一层：自写功能契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试、第三类单元测试。
- 先完整规划再一次性提交；不连续试错式提交。提交前检查 diff、文件路径、编号和引用；文档/测试源码存在不等于验证通过。
- 每次结束记录：做了什么、改了哪些文件、验证命令/证据、CI 是否启动（默认否）、遗留阻塞、唯一下一步。不得把“未运行”写成“通过”。

## 当前下一步（唯一主线）

已新增 §21.5 helper JVM ABI manifest/反射测试源码（未执行）。0694 抽出两个 roots 共用的 `LegadoJavaAjaxRequestAdapter`；0695/0696 增加 typed host error 及其 wrapper 测试源码；0697 修正嵌套 timeout 与父取消优先级。0698 发现 `LegadoUrlResolver` 会解析 `java.ajax` 的 URL `js`/`bodyJs`，但 adapter 原先忽略它们，现已在未批准 nested evaluator 时 fail-closed 并补测试源码。0700 增加可选 `sourceAjaxHostCall` 同步 seam，将 `RhinoScriptEngine.evalNested` 绑定到当前 scope，并增加 source-evaluation-lock 请求计数探针；新增真实 runtime 调用 `java.ajax` 的应用层测试源码。该 seam 尚未接入两个生产 composition roots，0698 fail-closed 仍有效。0701 将 adapter 拆为同步 `prepare`、suspend `executeTransport`、同步 `complete` 三阶段，并增加 URL-js/bodyJs 顺序及请求次数测试源码；旧 `execute()` 仍无 evaluator、继续 fail-closed。0702（`R3-LEGADO-NESTED-AJAX-RUNTIME-INTEGRATION-20261210-0702`，审计 §24.9）已加入应用层测试接线：`RhinoSourceScriptRuntime` 测试 seam 连接 0701 adapter 三阶段和 `RhinoSyncHttpBridge`；URL-js/bodyJs 在原 Rhino scope/thread/Context 执行，HTTP transport 只携带 evaluation Job 到 IO worker，避免传播 `RhinoContextElement`。新增内存 HTTP fixture 覆盖阶段顺序、URL 改写、result 临时注入/恢复、词法状态、单请求和 Mutex 单次请求。production composition roots 未接线，实际 nested `java.ajax` 仍 fail-closed。测试尚未执行：当前唯一 Android workflow 还会组装 APK 并进行 live-source probes，没有安全的 Layer-1-only workflow；不启动该 workflow，不把未运行写成通过。所有六 gate 实际通过前不接生产 nested AJAX。

## 历史记录如何读取

- 第三类序号当前登记到 0704；本轮 nested AJAX child-binding parity 已登记 0704。不得重复分配序号。
- 纳入序号 ≠ 原始 CI 编号 ≠ Actions Run ID；不得混用。
- 历史条目用于追溯，不是当前状态。判断通过必须看对应 commit SHA、run/job/step 和 artifact；仅有源码或文档不算通过。
- 不需要为每次小任务扫描所有旧 CI；只有当当前失败/接口/测试明确关联某条历史记录时才打开那一条。


### 2026-12-09 本轮请求策略 composition-root 对齐

- main 起始 HEAD：`a142f3f6ba67f925434380e7016cd2bd1865d666`；本轮仅针对 `java.ajax` request policy。
- `BadcatReadingEngineFactory` 不再覆盖 URL option 的 timeout（默认 15s、上限 30s），现在与 `BadcatSourceHttpGatewayFactory` 一样完整保留 `SourceRequestFactory` 的 timeout/followRedirects/retry 结果。
- `BadcatSourceHttpGatewayFactoryTest` 增加默认 GET/retry=0/timeout=null/redirect=null 断言，以及显式 POST/body/header/timeout/followRedirects/retry 透传用例。
- 这统一了两个根的生产 request construction，但 reading root 尚未具备独立 JVM 集成测试 seam；不能把当前测试称为两根完整端到端 parity 已通过。
- 本轮未运行 Gradle、未触发/取消 CI、未改工作流、未构建 APK、未进行真机或真实书源验收。PoC-3 仍 NOT APPROVED。
- 下一步：抽出可注入的 app-level request adapter，并为两个 composition roots 增加同输入同请求的实际集成测试。


### 2026-12-09 java.ajax 共享请求适配器（第三类 0694）

- 本轮起始 main HEAD：`7d1ba8c1cc55e5508dee08a13f9526801883d4ba`。
- 新增 `LegadoJavaAjaxRequestAdapter`，两个 Android composition roots 分别以其各自的 `SourceRequestClient`（reading root 使用带登录态包装的 durable client）调用同一请求实现。
- 统一 URL option 解析、`SourceRequestFactory` 构造、HTTP 2xx 状态要求、8 MiB 响应字符上限。此前 gateway root 没有与 reading root 相同的 HTTP 状态和响应大小检查。
- 新增 adapter 测试源码：默认 GET/retry=0/timeout=null/redirect=null；显式 POST/body/header/timeout/redirect/retry 透传；非 2xx 拒绝；超限响应拒绝。
- 这些测试源码尚未编译/执行。共享 adapter 证明两根复用同一请求与响应策略实现，但 transport client 的登录态/Cookie 装饰仍由各根负责，后续测试必须覆盖此差异。
- 未运行 Gradle、未触发/取消 CI、未修改工作流、未构建 APK、未接入 nested ajax。PoC-3 仍 NOT APPROVED。
- 第三类最新序号：0694；唯一下一步为对本轮 adapter 及现有 request-policy/Rhino ABI 测试执行窄范围本地 Gradle 验证（不启动 GitHub Actions）。


### 2026-12-09 Rhino typed host error envelope（第三类 0695）

- 起始 main HEAD：`0a94f121d6d77789f68214e42ea430fc9117d17c`。
- 新增内部 `RhinoHostFailure(code,message,cause)`；adapter 保留 resolver/request/transport failure 的原始 EngineErrorCode/cause；HTTP 非 2xx 映射 NETWORK，8 MiB 响应上限映射 UNSUPPORTED_RULE。
- Rhino runtime 在通用脚本错误映射前遍历 cause chain 恢复 typed host failure；CancellationException 仍优先恢复并传播。
- 新增 adapter transport/HTTP/size 错误测试及 runtime 经 java.ajax/Rhino wrapper 恢复 NETWORK/cause 的测试源码；尚未编译/执行。
- 不触发 CI、不改工作流、不打 APK、不接入 nested ajax。PoC-3 仍 NOT APPROVED。
- 第三类最新序号 0695；下一步为可用本地仓库环境中的窄范围 Gradle 验证。


### 2026-12-09 Rhino typed host error gate coverage（第三类 0696）

- 起始 main HEAD：`1717259df3fcc9cd2fe2f3aa6432cbc32825deab`。
- 扩展 `RhinoSourceScriptRuntimeTest`：验证 `java.ajax` 经 Rhino host wrapper 后保留 `INVALID_SOURCE`、`UNSUPPORTED_RULE`、`RULE_TIMEOUT`；另加 transport 回调抛出父取消异常时仍以 CancellationException 传播的用例。
- 这些是测试源码，不代表 gate 已通过；未运行 Gradle/CI。PoC-3 仍 NOT APPROVED，未接 nested AJAX。
- 唯一下一步仍为可用本地仓库环境中的窄范围 Gradle 编译/测试。


### 2026-12-09 第三类 0697：Rhino cancellation cause precedence

- 修正 RhinoSourceScriptRuntime 对 Rhino 包装异常的处理：先检查当前 evaluation Job 是否已取消；若父 Job 已取消，保留父取消控制流；若父 Job 仍活动且 cause chain 中包含 TimeoutCancellationException，将嵌套 host timeout 映射为 RULE_TIMEOUT。
- 新增两项回归测试源码：嵌套 host timeout 经 Rhino 包装后返回 RULE_TIMEOUT；父 Job cancellation 与嵌套 timeout 同时出现时，父取消优先。
- 仅完成源码静态检查；未运行 Gradle/测试。未使用服务器、未启动/取消 Actions、未修改工作流、未构建 APK。PoC-3 仍 NOT APPROVED。


### 2026-12-09 第三类 0698：java.ajax script options fail-closed

- 当前 main 起始 HEAD：`4f712490a3254e760a5681fc3ff8ab0bde381f43`。
- 源码审查发现 `LegadoUrlResolver` 已解析 URL option `js` 与 `bodyJs`，但 `LegadoJavaAjaxRequestAdapter` 直接交给 `SourceRequestFactory`，后者只消费静态请求字段，导致两个脚本选项被静默忽略。Legado `SourceHttpGateway` 的普通请求路径已有 URL js-before-request / bodyJs-after-response 处理，但这不代表 `java.ajax` 已实现 nested 语义。
- 修复：`java.ajax` adapter 在 nested evaluator 尚未获批准时，对 `js`/`bodyJs` 返回 `RhinoHostFailure(UNSUPPORTED_RULE)`，不发起 HTTP 请求；新增 adapter regression test 断言两种选项均 fail-closed 且 request count 为 0。
- 仅源码静态检查；未运行 Gradle/测试、未启动 Actions、未使用服务器、未修改工作流、未打 APK。PoC-3 仍 NOT APPROVED。


### 2026-12-10 第三类 0703：nested AJAX result binding parity 审计

- 固定上游 `AnalyzeUrl.evalJS(jsStr, result)` 每次创建新 `ScriptBindings`，注入本阶段 result，再 chain 到书源 jsLib shared scope（或 crypto fallback）及 source shared-global key；不是在外层持久 lexical VarScope 上临时覆盖属性。
- 因此 0702 的同 scope 注入仅覆盖当前 `var result` fixture，不能证明 outer `let/const result` 正确；0702 期待 nested URL/body JS 访问并修改外层 lexical `let` 的测试也不等同于上游 AnalyzeUrl 的 scope 语义。
- 已登记任务 `R3-LEGADO-NESTED-AJAX-BINDING-PARITY-20261210-0703`（审计 §24.10）：实现 per-stage child bindings、正确连接 source/jsLib shared state、补齐 var/let/const 与作用域隔离回归。未开始实现，未运行测试；PoC-3 仍 NOT APPROVED。当前只做第一层，不启动包含 APK/live-source probes 的 broad workflow。


### 2026-12-10 Actions 触发异常记录

登记 0703 的文档提交意外触发现有 `android-build.yml`，Actions Run #5362（ID `48439854707`）运行中。已检查 job：后续包含合同测试、固定 Rhino 校验、受限 Rhino host tests、APK assemble 和多个真实书源探测；它不是 Layer-1-only 验证，不计作 gate 通过。当前 GitHub 连接没有取消 Run 的操作入口，无法在本会话取消。后续文档提交均使用 `[skip ci]` 避免再次触发。Run 地址：`https://github.com/xkszds/badcat-legado-client/actions/runs/48439854707`。


### 2026-12-10 第三类 0704：nested AJAX child bindings 实现（未验证）

- 每个 nested URL-js/bodyJs 阶段新建 ScriptBindings，只链到该 source 的 jsLib/crypto shared scope，并复用 source shared-global handle；不再临时改写调用者持久 scope 的 result。
- child 显式复制安全 host bindings 与调用时注入参数，单独设置 baseUrl/result；caller lexical let/const 和普通 rule-scope 变量不进入 child。
- jsLib 初始化移至 source nested shared scope；持久 rule scope 链接到该 shared layer，mainJs 仍在持久 rule scope初始化。source 编辑和清理时同时失效 nested shared scope。
- 测试源码覆盖 var/let/const result、caller lexical 隔离、child local scope、jsLib helper、shared globalThis、URL/body 阶段同名局部声明、source Mutex 单次请求。
- 未运行 Gradle/单测/CI；不启动包含 APK/live-source probes 的 broad workflow；不接 production nested AJAX，不构建 APK。PoC-3 NOT APPROVED。
- 第三类最新纳入序号：0704；第四册 0601–0704，共 104 条，剩余 96 条。


### 0704 当前验证阻塞与下一步

- 最新提交 a1c790fb0a1b24dbc6123fbd6b80d61679a9486c：child binding implementation + tests + audit/ledger updates; source-only commit used [skip ci].
- 下一步先审查完整 diff 与测试 fixture，再寻找不触发 APK/live-source steps 的 Layer-1-only 执行方式。当前没有该 workflow，故不触发 broad Android workflow；不能将源码或静态检查写成通过。
- 重点复核 source shared-global key 与 pinned BaseSource key 的差异、mainJs 在 nested child scope 中不可见的边界、jsLib shared scope 初始化/失效、parent cancellation 与 HTTP worker 上下文。

- 0704 复核补充：发现 source 初次无 jsLib、后续新增 jsLib 时需要同样失效旧 rule scope；现加入 nested jsLib hash 的 null/empty→非空变更检测与回归测试源码。仍未执行。


### Run #5362 编译失败修复记录

- 已读取 Run 48439854707 的最终 job/step 与日志：contract tests、pinned Rhino artifact hash verify、extension source restore 均成功；app:compileDebugKotlin 失败，单测尚未执行，APK 与 live probes skipped。
- 已定位并修复两类 Kotlin 编译错误：BadcatReadingEngineFactory 补齐 EngineResult import；LegadoJavaAjaxRequestAdapter 将跨模块 resolved.js 先缓存到局部 val，避免不允许的 smart cast。
- 修复尚未运行 Gradle/CI；不重跑 broad workflow。PoC-3 NOT APPROVED。

- 0704 timeout-boundary correction: nested shared scope allocation is non-executing; crypto/jsLib code now initializes inside the existing per-source timeout. Partial initialization failures invalidate the nested/rule scopes and shared-global handle. Still unverified.

- 最新 main HEAD 已更新为 9dceb27ddfd8900da24fadd80f4390553a3fe010；0704 nested shared-scope 初始化现处于 source evaluation 的 withTimeoutOrNull 内，避免 jsLib 初始化绕过书源脚本超时。该调整尚未编译或执行。

- Run #5362 已复核为 failure：失败点是 app Kotlin 编译而非单元测试断言；已补 EngineResult import 与 resolved.js 局部 val，未重跑。