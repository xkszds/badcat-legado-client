# 第三类专属登记簿：Legado 运行时

专属编号从 1 开始，按全局登记号升序连续分配。归类依据为 Legado 模型/序列化、规则解析、AnalyzeRule/AnalyzeUrl、Rhino/JS 生命周期、HTTP/Cookie、书源搜索/详情/目录/正文执行、缓存、持久化及其必要运行时宿主依赖。

## 601–1003 范围级归类（不占单条专属编号）

| 原始全局登记范围 | 主类别 | 现存登记主题 | 证据/限制 |
|---|---|---|---|
| 0601–0800 | 第三类 | 上游模型、字段默认值、未知字段/raw JSON 无损保留、Room mapper/DAO、事务、导入导出和迁移 | 阶段核查范围摘要；逐条原文未恢复 |
| 0801–0802 | 第三类 | OkHttp 重试循环编译修复、503→200 本地 HTTP 重试 | 明确标注为提前插入的 AnalyzeUrl/HTTP 任务 |
| 0805–0842 | 第三类 | 模型投影、Room 持久化/完整性、导入导出、迁移及 ReplaceRule codec | 阶段核查范围摘要；逐条原文未恢复 |
| 0850–0945 | 第三类 | SourceRule parser/dispatcher、CSS/XPath/JSONPath/Regex、AnalyzeUrl URL/HTTP/headers/cookies/proxy/TLS/charset | 阶段核查范围摘要；逐条原文未恢复 |
| 0946–0999 | 第三类 | AnalyzeUrl 限流、SourceRule 语义、HTTP 响应/解压/data URI/编码；BaseSource host 接线按边界说明处理 | 主体属于第二阶段引擎运行时；逐条原文未恢复 |
| 1000–1001 | 第三类 | 输入流和响应体生命周期边界；真实 host 接线属于第三阶段 | 阶段核查明确区分审计与宿主接线；逐条原文未恢复 |
| 1002–1003 | 第三类 | XML/bodyJs/StrResponse metadata 与 callTime | 阶段核查范围摘要；逐条原文未恢复 |

**空号处理：** 当前明确提及的 0843、0844、0846 为独立审计/验证/修复记录，已列入单条登记；0845、0847–0849 等未找到具体登记的编号保持空白。范围级归类不代表该范围内每个编号都已逐条验证存在。


## 独立登记（按全局编号升序）

### 第三类专属编号 1｜全局登记 0690

**原始标题：** Nested Rhino evaluation ledger correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：第四卷历史登记原已覆盖 0601–0689；新增的 nested-eval 项实际编号为 0690，不是 0648。审计 §23 记录 RhinoScriptEngine.evalNested 的同线程、活动 Context 与调用方 scope 前置能力。
- 源码/测试/CI/验收状态：实现及测试源码存在；未编译/执行，未运行 CI；PoC-3 未批准。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 2｜全局登记 0698

**原始标题：** Fail-closed nested AnalyzeUrl script fields（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：LegadoJavaAjaxRequestAdapter 对 URL-option js/bodyJs 在嵌套 evaluator 未获批准并接线前返回 typed UNSUPPORTED_RULE；回归断言零 transport requests。
- 源码/测试/CI/验收状态：安全边界实现；相关回归未执行；PoC-3 未批准。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 3｜全局登记 0700

**原始标题：** Nested AJAX callback regression（原始标题未恢复）（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：审计只将其称为 existing 0700 callback regression，未恢复完整原始任务标题/说明。
- 源码/测试/CI/验收状态：只确认存在该回归引用；不推断测试结果、提交或验收。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 4｜全局登记 0701

**原始标题：** java.ajax adapter stage-boundary contract（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：Adapter 拆分 prepare（同步 URL/options/js 与 request 构造）、executeTransport（suspend transport）和 complete（同步 bodyJs）三个阶段；production 对 js/bodyJs 仍 fail-closed。
- 源码/测试/CI/验收状态：adapter-level regression source 有记录但未执行；无 Gradle/CI/APK；Gate #2 未通过。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 5｜全局登记 0702

**原始标题：** Gate #1/#2 application runtime integration fixture（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：注册真实 RhinoSourceScriptRuntime 与 LegadoJavaAjaxRequestAdapter 的确定性集成 fixture；验证 URL-js/bodyJs 顺序、同线程/Context/scope、source Mutex 单次获取、transport worker 无 Rhino Context、失败 request count。
- 源码/测试/CI/验收状态：REGISTERED / IMPLEMENTATION ADDED；测试未执行，验证受阻；PoC-3 未批准。原始 task ID 与起始 HEAD 见审计文档。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 6｜全局登记 0703

**原始标题：** Pinned AnalyzeUrl nested binding parity correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：注册独立 child binding scope：按 pinned AnalyzeUrl.evalJS 语义隔离 caller lexical scope，保留 result 与 source/jsLib shared state；补充 var/let/const、shadowing、failure isolation 与不二次获取 Mutex 的测试要求。
- 源码/测试/CI/验收状态：REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED；仅静态比较；PoC-3 未批准。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 7｜全局登记 0704

**原始标题：** Nested AJAX child-binding parity implementation（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：建立 source-specific nested shared scope；每次 URL-js/bodyJs 创建 fresh ScriptBindings，只复制安全 host/request bindings，不链接 caller persistent lexical scope；加入 jsLib/shared-global 及 invalidation 处理。
- 源码/测试/CI/验收状态：源码和回归更新；未 Gradle 编译/测试、未 Actions；PoC-3 未批准。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 8｜全局登记 0705

**原始标题：** Gate #3 parent-cancellation transport integration regression（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：补齐 runtime → bridge → suspend transport 的父 Job 取消集成路径，断言 transport finally 执行且 host 返回 CancellationException，而非 RULE_TIMEOUT。
- 源码/测试/CI/验收状态：仅 test source + audit/ledger/status docs；未编译/执行、未 Actions；Gate #3 未验证。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 9｜全局登记 0706

**原始标题：** Pinned Legado HTTP method fallback parity（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：URL option method 与上游一致：POST/HEAD 特殊处理，其余（含未知值）回退 GET；增加 resolver/request-policy 与双 adapter request 对比回归。
- 源码/测试/CI/验收状态：源码/测试/文档；未 Gradle compile/test 或 CI；Gate #4 未验证。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 10｜全局登记 0707

**原始标题：** AnalyzeUrl retry and timeout policy parity correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：恢复 connect/read/write/call 默认超时 15s/60s/15s/60s；URL timeout 仅改变 read timeout，call timeout=max(60s,2×read)；retry=0 默认，仅对非 2xx/3xx 完成响应重试并关闭旧响应。
- 源码/测试/CI/验收状态：源码/测试更新；未 Gradle compile/test 或 Actions；Gate #4 未验证。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 11｜全局登记 0801

**原始标题：** OkHttp retry-loop compile fix（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0801–0802 记为提前插入模型/Room 序列的 AnalyzeUrl/HTTP 重试任务。
- 源码/测试/CI/验收状态：仅有阶段范围摘要；未恢复单条原始标题、提交、测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 12｜全局登记 0802

**原始标题：** 503→200 local HTTP retry（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0801–0802 合并描述为 OkHttp 重试循环编译修复及 503→200 本地 HTTP 重试。
- 源码/测试/CI/验收状态：仅有阶段范围摘要；未恢复单条原始标题、提交、测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 13｜全局登记 0832

**原始标题：** Room/migration owner and schema audit（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0832、0833–0835 描述为 Room/迁移 owner、字段/Schema、测试源码数量的静态审计或计数。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交与执行状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 14｜全局登记 0833

**原始标题：** Room fields/schema audit（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0832–0835 范围的字段与 Schema 静态审计/计数。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交与执行状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 15｜全局登记 0834

**原始标题：** Stage 1 status and migration-boundary review（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为第一阶段状态与迁移边界复核、文档纠偏。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交与执行状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 16｜全局登记 0835

**原始标题：** Room test-source count/audit（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为测试源码数量的静态审计或计数。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交与执行状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 17｜全局登记 0841

**原始标题：** Stage 1 full static review（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为第一阶段整轮静态审查。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交与执行状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 18｜全局登记 0843

**原始标题：** Stage 1 dedicated Actions validation（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为 Stage 1 专用 Actions 验证记录。
- 源码/测试/CI/验收状态：历史验证记录；未恢复具体 run/结论，不能宣称通过。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 19｜全局登记 0844

**原始标题：** Stage 1 validation failure analysis（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为 Stage 1 失败分析记录。
- 源码/测试/CI/验收状态：历史分析记录；未恢复具体根因/提交/验收结果。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 20｜全局登记 0846

**原始标题：** Stage 1 model/persistence defect fix（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确记为 Stage 1 验证后的模型/持久化代码修复。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交、测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 21｜全局登记 0933

**原始标题：** AnalyzeUrl redirect policy correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：审计明确记载 0933–0934 更正 redirect policy；当前 main 跟随上游，同时开启 followRedirects 与 followSslRedirects，per-request option 同时切换两者。
- 源码/测试/CI/验收状态：现存审计只提供合并摘要；无独立标题/提交/测试执行状态。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 22｜全局登记 0934

**原始标题：** AnalyzeUrl SSL redirect policy correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0933–0934；此前禁用 SSL redirect 的说法已过时。
- 源码/测试/CI/验收状态：现存审计只提供合并摘要；无独立标题/提交/测试执行状态。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 23｜全局登记 0937

**原始标题：** AnalyzeUrl default request headers and UA sentinel（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0937–0938 归为 HTTP 默认请求头、UA sentinel、AppConfig User-Agent 持久化与 Android 设置提供器。
- 源码/测试/CI/验收状态：仅有范围摘要；无单条测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 24｜全局登记 0938

**原始标题：** Persisted AppConfig User-Agent setting provider（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0937–0938 的 HTTP/User-Agent 配置任务摘要。
- 源码/测试/CI/验收状态：仅有范围摘要；无单条测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 25｜全局登记 0944

**原始标题：** Superseded historical audit conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确说明 0944 等结论被后续记录纠正或 supersede，不是待实施任务；保留为历史审计修订。
- 源码/测试/CI/验收状态：历史状态/审计记录；不作为当前待实施功能，也不声称验收通过。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 26｜全局登记 0946

**原始标题：** AnalyzeUrl per-source concurrency rate limiting（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查说明 per-source concurrentRate 已接入 AnalyzeUrl gateway；BaseSource host/Java ABI 另有边界。
- 源码/测试/CI/验收状态：阶段摘要；逐条原始标题/测试/CI/验收证据未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 27｜全局登记 0947

**原始标题：** BaseSource putConcurrent/batch admission boundary（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查说明 java.putConcurrent ABI、batch reservation、blocking API、java.ajaxAll skipRateLimit 与 BaseSource host wiring 属后续宿主接线边界。
- 源码/测试/CI/验收状态：阶段摘要；逐条原始标题/测试/CI/验收证据未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 28｜全局登记 0954

**原始标题：** Superseded historical audit conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确说明 0954 等结论被后续记录纠正或 supersede，不是待实施任务。
- 源码/测试/CI/验收状态：历史审计修订；不作为当前待实施功能，也不声称验收通过。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 29｜全局登记 0959

**原始标题：** Corrected AnalyzeUrl/SourceRule conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0959 列为后续有效结论，用于纠正早期审计。
- 源码/测试/CI/验收状态：仅有编号与有效性说明；原始标题/正文未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 30｜全局登记 0975

**原始标题：** AnalyzeRule/AnalyzeUrl implementation consolidation（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确 0975–0976 是第二阶段内部代码收敛/重复投影抽取，属于实现维护，不是新的开发阶段。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交及测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 31｜全局登记 0976

**原始标题：** AnalyzeRule/AnalyzeUrl duplicate projection extraction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0975–0976 的重复投影抽取/代码收敛记录。
- 源码/测试/CI/验收状态：仅有摘要；原始标题、提交及测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 32｜全局登记 0995

**原始标题：** Later valid AnalyzeUrl/SourceRule conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0995–0997 列为纠正早期审计后的有效结论。
- 源码/测试/CI/验收状态：仅有编号与有效性说明；原始标题/正文未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 33｜全局登记 0996

**原始标题：** Later valid AnalyzeUrl/SourceRule conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0995–0997 的后续有效结论。
- 源码/测试/CI/验收状态：仅有编号与有效性说明；原始标题/正文未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 34｜全局登记 0997

**原始标题：** Later valid AnalyzeUrl/SourceRule conclusion（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0995–0997 的后续有效结论。
- 源码/测试/CI/验收状态：仅有编号与有效性说明；原始标题/正文未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 35｜全局登记 1000

**原始标题：** InputStream/response-body lifecycle boundary（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确 1000–1001 涉及 getInputStreamAwait、HTTP response body 生命周期、取消/关闭及 image/InputStream host contract；真实 host 接线属第三阶段。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 36｜全局登记 1001

**原始标题：** Image/InputStream host contract（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 1000–1001；审计边界与真实宿主流接口接线分开归类。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 37｜全局登记 1002

**原始标题：** XML/bodyJs/StrResponse metadata（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确 1002–1003 为 XML/bodyJs/StrResponse metadata 与 callTime。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 38｜全局登记 1003

**原始标题：** StrResponse callTime metadata（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 1002–1003 的响应 metadata/callTime 任务摘要。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 39｜全局登记 1041

**原始标题：** BaseSource 请求头/登录头语义（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：审计表说明 headerMapF bypass、默认 UA 时机、同站登录头 gate 与 URL-option precedence 已由 1041/1042 覆盖。
- 源码/测试/CI/验收状态：审计文档仅说明相关回归尚未验证；未找到独立提交/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 40｜全局登记 1042

**原始标题：** BaseSource 请求头/登录头语义（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：同 1041；作为独立全局编号保留，不合并其原始编号。
- 源码/测试/CI/验收状态：审计文档仅说明相关回归尚未验证；未找到独立提交/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 41｜全局登记 1134

**原始标题：** AnalyzeUrl source-keyed concurrency rate limiter（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：实现 SourceRequestRateLimiter/LegadoConcurrentRateLimiter，覆盖源级配额、窗口更新、取消、普通文本与二进制请求限流差异；batch reservation、nested AnalyzeUrl admission、blocking path、java.ajaxAll/BaseSource ABI 仍未闭合。
- 源码/测试/CI/验收状态：回归源码已添加但未执行；未见 Gradle/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 42｜全局登记 1144

**原始标题：** BaseSource login-header CookieStore side effects（审计章节标题；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：putLoginHeader/removeLoginHeader 的 CookieStore replace/remove side effects 接线。
- 源码/测试/CI/验收状态：实现已添加但未验证；审计明确 1144–1146 未运行 Gradle compile/test/CI。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 43｜全局登记 1145

**原始标题：** Evaluate dynamic BaseSource.header on ordinary gateway requests（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：普通 gateway 请求在 Rhino owning thread 评估动态 BaseSource.header。
- 源码/测试/CI/验收状态：审计说明相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 44｜全局登记 1146

**原始标题：** Wire login-header CookieStore callbacks into all runtime call sites（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：为 source-catalog 与 Login UI v2 Activity runtimes 接入 CookieJar read/remove/set/replace callbacks；无 CookieStore host 时 fail closed。
- 源码/测试/CI/验收状态：实现已添加；审计明确 1144–1146 未运行 Gradle compile/test/CI。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 45｜全局登记 1147

**原始标题：** Add upstream result/book/chapter default evalJS bindings（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复 upstream result/book/chapter 默认 evalJS bindings。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 46｜全局登记 1148

**原始标题：** Use NativeJSON.stringify for Scriptable normalization（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：Rhino Scriptable normalization 使用 NativeJSON.stringify。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 47｜全局登记 1149

**原始标题：** Restore login-header JSON persistence and Unit return semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复登录头原始 JSON 持久化及 Unit 返回语义。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 48｜全局登记 1150

**原始标题：** Restore nullable login-header getters and StringJsonDeserializer semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复 nullable getters 与 StringJsonDeserializer value semantics。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 49｜全局登记 1151

**原始标题：** Fail closed for missing public cookie-removal host（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：公共 extension 缺少 CookieStore host 时默认 cookie remover fail closed。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 50｜全局登记 1161

**原始标题：** Migrate legacy BaseSource login metadata/defaults/login（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：包含 Android-ID AES/ECB/PKCS5 兼容持久化、明文迁移、legacy RowUi defaults、button exclusion、Login UI v2 空 map 与 per-source re-entry guard。
- 源码/测试/CI/验收状态：cipher vector/runtime fixtures 已编写但未执行；完整 typed UI callback lifecycle 未证明。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 51｜全局登记 1162

**原始标题：** Migrate Login UI v2 state/action and active-context evalJS（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：增加 evalLoginUiV2/evalLoginActionV2 与 active-context evalJS。
- 源码/测试/CI/验收状态：Book/BookChapter 仍为 opaque host values；完整 UI callback lifecycle 未证明；未见执行证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 52｜全局登记 1163

**原始标题：** Wire source refresh/concurrency lifecycle methods（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：putConcurrent 接入共享 Legado limiter；refreshExplore 经 per-source host capability；刷新 jsLib scope 保留 source data。
- 源码/测试/CI/验收状态：未见独立测试执行/CI/验收证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 53｜全局登记 1164

**原始标题：** Load and cache remote jsLib maps through sourceGet（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：按 map 顺序通过 sourceGet 拉取绝对 URL 值，按 URL-MD5 缓存；refreshJSLib 删除远程缓存。
- 源码/测试/CI/验收状态：未见独立测试执行/CI/验收证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 54｜全局登记 1165

**原始标题：** Port pinned SourceLock singleFlight/lock/tick semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：移植 per-source single-flight、可重入 lock、bounded counter，最大等待 300 秒、引用计数锁项与 4096-entry LRU counters。
- 源码/测试/CI/验收状态：runtime/ABI 回归已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 55｜全局登记 1166

**原始标题：** Port pinned Chinese chapter-number converter（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：移植 toNumChapter，覆盖全角归一化与中文数字转换。
- 源码/测试/CI/验收状态：runtime/ABI 回归已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 56｜全局登记 1301

**原始标题：** Match non-null JsExtensions helper parameters

固定上游 JsExtensions.ajax(url: Any) 与 htmlFormat(String[, String]) 使用非空 Kotlin 参数；本地 bridge 此前接受 null，并把 null ajax URL 转成字符串或把 null HTML 当空串处理。现收窄为固定上游非空参数合同，保留有效输入的既有行为；新增反射回归确认 null 调用触发 Kotlin 参数检查。未运行 Gradle/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsExtensions.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 57｜全局登记 1302

**原始标题：** Extract the pinned model-only foundation into a no-app-dependency module

创建 Android library :legado-model-runtime，按原包名迁入 AppPattern、BookSourceType、BookType、PageAnim、六类 BookSource rule models、RowUi/FlexChildStyle、LoginUiV2、NoStackTraceException/RegexTimeoutException 与 GsonExtensions；:app 改为依赖该模块。模块只依赖 AndroidX annotation/Room、Flexbox 与 Gson，不反向依赖 :app；保留现有 Room projection entities 为唯一 table owners。此项只建立模型模块边界，不宣称 BaseSource/BookSource/Book/BookChapter、BatchContentContext 或 JsSourceEngine 已迁入/实现。未运行 Gradle/KSP/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/constant/BookType.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 58｜全局登记 1303

**原始标题：** Move BaseBook and rule-variable contract behind a model host interface

将 RuleDataInterface、BaseBook 与 splitNotBlank 按原包名迁入 :legado-model-runtime；新增无 app 依赖的 RuleBigDataStore/Provider host contract。app 的 RuleBigDataHelp 实现该接口，并在 install(context) 时注册；BaseBook 不再直接 import app 帮助类。保留原 10,000 字符阈值、变量 map/JSON 同步与文件路径实现。现有 Android 回归源码继续覆盖 BaseBook 大变量读写/删除，但未运行。BaseSource、Book/BookChapter/BookSource 与 BatchContentContext 仍未迁入；未运行 Gradle/KSP/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/BaseBook.kt`、`legado-model-runtime/src/main/java/io/legado/app/modelruntime/host/RuleBigDataStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 59｜全局登记 1304

**原始标题：** Move pinned StrResponse into the model/runtime module

将固定上游 io.legado.app.help.http.StrResponse 按原包名迁入 :legado-model-runtime；新增 OkHttp 5.4.0 API 依赖以保留 raw Response、Headers、ResponseBody 与 constructors 的真实类型。app 的 RhinoStrResponseAdapter 继续通过原包名使用该类，JVM 可见类型不变，模块不依赖 :app。此项为后续 JsExtensions 接口和真实 BaseSource 模型闭合 StrResponse 类型依赖；未运行 Gradle/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/http/StrResponse.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 60｜全局登记 1305

**原始标题：** Move pinned QueryTTF font model into model/runtime

将固定上游 Java QueryTTF 字体解析模型按原包名迁入 :legado-model-runtime。该类仅依赖 AndroidX Keep 与 Java 标准库，无 app service 依赖；app 侧 JsExtensions bridge 继续通过原包名访问，JVM 类型保持一致。未运行 Gradle/Java compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/model/analyzeRule/QueryTTF.java`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 61｜全局登记 1306

**原始标题：** Move JsEncodeUtils and crypto helper types into model/runtime

将固定上游 JsEncodeUtils 接口、MD5Utils、AsymmetricCrypto、Sign 与 SymmetricCryptoAndroid 迁入 :legado-model-runtime；新增 Hutool Crypto 5.8.22 API 依赖。RhinoSafeSourceJavaExtensions 现直接实现 JsEncodeUtils，27 个方法名/30 个 overload 均按上游接口声明 override；bridge 的有效实现保留在 app composition layer，接口和返回 crypto types 不依赖 :app。未运行 Gradle/compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/JsEncodeUtils.kt`、`legado-model-runtime/src/main/java/io/legado/app/help/crypto/SymmetricCryptoAndroid.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 62｜全局登记 1307

**原始标题：** Move pinned JsURL wrapper into model/runtime

将固定上游 io.legado.app.utils.JsURL 按原包名迁入 :legado-model-runtime。该类型只依赖 AndroidX Keep 与 Java URL/URLDecoder；app 的 Rhino Java helper 继续使用原 JVM 类型，模块无 app 依赖。未运行 Gradle/compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/utils/JsURL.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 63｜全局登记 1314

**原始标题：** Expose the existing domain CookieStore through the pinned app-runtime package

- Added the upstream-package `io.legado.app.help.http.CookieStore` service facade and a narrow backend contract. It delegates persistence/session behavior to the existing `SharedPreferencesSourceCookieJar`; the jar installs itself as the active backend when constructed by the reading, catalog, or login runtime.
- The facade exposes the upstream-used set/replace/get/getKey/remove, cookie string↔map conversion, WebView cookie setter, and persistent clear operations. Nullable setCookie input becomes an empty replacement, matching the pinned upstream implementation. The backend remains the existing domain-scoped preference store; no Room entity/table or second cookie owner is introduced.
- Added JVM regression source for facade delegation, merge/overwrite behavior, malformed pairs, values containing '=' and nullable replacement. This is source-only until executed.
- Scope is deliberately limited to the CookieStore dependency family. It does not complete JsExtensions/BaseSource, WebView login lifecycle, CacheManager facade, CookieStore's complete session/WebView lifecycle parity, or the full service closure.
- No Gradle compile/test, CI, APK, server, or original APK/data access was performed. Do not treat this record as a validation pass.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 64｜全局登记 1315

**原始标题：** Close CookieStore facade visibility and domain-key fixture defects

- Post-change review found the backend interface was internal while implemented by a public app cookie-jar class, which would violate Kotlin public-supertype visibility. Promoted the narrow backend contract to public visibility; its installer remains internal.
- Corrected the facade JVM fixture to key fake persistent/session data by the same URL→registrable-domain mapping used by the real jar, so URLs on the same site share one cookie bucket in the test.
- Source-level correction only. Gradle compilation and tests remain unexecuted; no CI/workflow/APK/server action.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 65｜全局登记 1316

**原始标题：** Add the pinned CacheManager app-runtime service facade

- Added `io.legado.app.help.CacheManager` and a narrow backend contract for upstream public cache operations: memory operations, typed reads, persistent reads/writes, byte arrays, file cache and deletion.
- The existing `RhinoSourceCacheExtensions` now implements this contract and is installed as the active facade backend when the runtime prepares the cache binding. It remains backed by existing app-global key/value and ACache stores; no duplicate cache database/storage owner is introduced.
- Added JVM regression source for typed/memory/file facade delegation and TTL argument propagation. This source is not yet executed.
- This does not port upstream CacheManager's appDb/ACache implementation, QueryTTF side cache, or all app lifecycle/clear-source semantics; those remain separate dependencies.
- Static source wiring only; no Gradle compilation/tests, CI, APK, server, or original APK/data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSourceCacheExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 66｜全局登记 1317

**原始标题：** Preserve Kotlin/JVM overloads on the CacheManager adapter

- Static post-change review found that implementing an interface cannot redeclare default parameter values in override methods, and the two-argument disk-read overload also needed an explicit override.
- Removed inherited defaults from the override declarations, added explicit two-argument convenience overloads for `put` and `putFile`, and marked `get(key, onlyDisk)` as the interface override. This preserves the Kotlin call shape while avoiding illegal override defaults.
- Static source correction only; no Gradle compile/test or CI.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 67｜全局登记 1318

**原始标题：** Correct CacheManager adapter override signatures

- Final static signature review corrected the implementation declarations: interface overrides now omit inherited default argument values, `get(key, onlyDisk)` is explicitly overridden, and two-argument `put`/`putFile` convenience methods preserve the existing Kotlin/JVM call shape.
- This is a source correction to 1316/1317. No Gradle compile or tests have run; treat the facade as unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 68｜全局登记 1319

**原始标题：** Complete the small CookieManager/AppCacheManager dependencies

- Added the exact upstream `CookieManager.cookieJarHeader` marker constant used by `JsExtensions` request-header construction.
- Added `io.legado.app.help.AppCacheManager` with the pinned four-entry QueryTTF cache and source-variable memory cleanup. `RhinoSourceFontExtensions` now uses that one process-global QueryTTF cache instead of maintaining a parallel private cache.
- Extended the existing CacheManager facade/backend with source-variable memory cleanup; the existing access-ordered LRU remains the sole memory-cache owner.
- Added no second Room owner or persistent cache. JVM regression source is updated but unexecuted; no Gradle/test/CI/APK/server validation.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/AppCacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 69｜全局登记 1321

**原始标题：** Restore CookieStore keep and WebView error-handling contracts

- Static comparison with pinned upstream `CookieStore` found the fixed-package facade lacked the upstream `@Keep` retention annotation, and `setWebCookie()` did not contain the upstream exception boundary.
- Added `@Keep`/unused suppression to the fixed-package CookieStore object and wrapped WebView CookieManager setup in the same catch-and-log behavior as upstream. Cookie domain/session storage remains backed by the existing app-owned SharedPreferences jar; no duplicate Room owner is introduced.
- Source-only parity correction. No Gradle compilation, JVM/instrumentation tests, CI, APK, server, or original APK/data access was performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 70｜全局登记 1322

**原始标题：** Correct duplicate cache overload and WebCacheManager JVM parity

- Static review of the newly added CacheManager adapter found an identical duplicate Kotlin `put(key, value)` convenience declaration in `RhinoSourceCacheExtensions`; removed the duplicate to avoid a redeclaration compile failure.
- Compared `WebCacheManager` directly with the pinned upstream `CacheManager.kt`: upstream applies `@JvmOverloads` to `put`, but not to `putFile`. Removed the extra generated two-argument `putFile` JVM overload and extended the ABI regression source to assert CacheManager's two-argument Kotlin/JVM `put` overload, WebCacheManager's generated two-argument `put` annotation, and the absence of an upstream-incompatible two-argument `putFile` JVM overload.
- Static source review only. No Gradle compilation or test execution; do not mark the cache facade validated. The larger upstream appDb/ACache cache persistence implementation and complete runtime lifecycle remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 71｜全局登记 1323

**原始标题：** Add AppConst/AppConfig/AppLog/EventBus runtime dependencies

- Added the fixed-package AppConst surface used by JsExtensions/BaseSource: User-Agent header name, Android ID from the installed app context, and date formatting.
- Added the narrow AppConfig properties actually consumed by JsExtensions/BaseSource: threadCount, userAgent, blockSourceNavigation, themeMode and recordLog. The production Rhino host-capability adapter initializes AppConst/AppConfig from the app context; settings read from existing Badcat HTTP/appearance preferences or a dedicated app-config preference namespace.
- Added the fixed EventBus event names and an in-process listener registry, plus the upstream `postEvent(event, data)` utility entry point. Added AppLog buffering/export/debug-gating and event notification.
- Added JVM regression source for event delivery/unsubscription and log retention/export. Not compiled or executed. This does not migrate the full upstream AppConfig or implement reader UI subscribers; events with no subscribers remain fire-and-forget.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppConst.kt`、`app/src/main/java/io/legado/app/help/config/AppConfig.kt`、`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 72｜全局登记 1324

**原始标题：** Use the Java deque implementation for AppLog retention

- Minimal Kotlin compilation of the AppLog collection operations found that the default Kotlin `ArrayDeque` in the configured compiler does not expose the Java-style `addFirst` method used by the upstream-compatible newest-first log buffer.
- Explicitly imported `java.util.ArrayDeque`, whose `addFirst`/ `removeLast` operations match the intended retention behavior.
- Local syntax check only; no Android Gradle compile or test run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 73｜全局登记 1325

**原始标题：** Add pure utility dependencies used by JsExtensions

- Added fixed-package `Debug` and the `VideoPlay.defaultFloatWindow` preference surface consumed by JsExtensions; actual video playback remains a host capability and is not faked.
- Added fixed-package `StringUtils.stringToInt` with upstream full-width normalization and Chinese numeral conversion, `UrlUtil.getSuffix`, Android Base64 `EncoderUtils`, QuickTransfer-backed `ChineseUtils`, and ICU/Jsoup-backed `EncodingDetect`.
- Added JVM regression source for numeric conversion and URL suffix parsing. It has not been compiled or executed.
- These are the helper methods actually used by JsExtensions, not a claim that every unrelated method from the larger upstream utility classes has been migrated.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringUtils.kt`、`app/src/main/java/io/legado/app/utils/UrlUtil.kt`、`app/src/main/java/io/legado/app/utils/EncoderUtils.kt`、`app/src/main/java/io/legado/app/utils/ChineseUtils.kt`、`app/src/main/java/io/legado/app/utils/EncodingDetect.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 74｜全局登记 1326

**原始标题：** Wire production reader refresh helpers to pinned EventBus events

- Compared pinned `JsExtensions.refreshBookInfo/refreshBookToc/refreshContent`: each publishes its distinct `EventBus` event with payload `true`.
- The three Rhino helper methods already delegated through `RhinoSourceHostCapabilities`, but the production SharedPreferences host inherited fail-closed defaults. Added production overrides that publish the exact upstream event names/payloads through the app EventBus.
- Added Android instrumentation regression source that subscribes to all three events and asserts distinct names, order and `true` payloads. Not compiled or executed; event delivery is wired, but reader UI subscribers/observable end-to-end refresh remain separate integration work.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/EventBus.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 75｜全局登记 1328

**原始标题：** Restore source-navigation suppression and default video-window behavior

- Ported the pinned `SuppressSourceNavigation` coroutine-context marker and `shouldSuppressSourceNavigation(enabled, context)` policy into the fixed package.
- `RhinoSafeSourceJavaExtensions` now checks the active source-navigation context plus `AppConfig.blockSourceNavigation` before `openUrl`, video playback, browser launch and browser display. Suppressed fire-and-forget operations are no-ops; `startBrowserAwait` throws the pinned `NoStackTraceException` message. The two-argument video helper now forwards `VideoPlay.defaultFloatWindow` to the three-argument host method.
- Added Android instrumentation regression source for operation-scoped suppression and default floating-window forwarding. Not compiled or executed; production WebView/browser/video UI providers remain fail-closed/unconnected.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/SourceNavigationPolicy.kt`、`app/src/main/java/io/legado/app/help/source/SourceNavigationBridge.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 76｜全局登记 1329

**原始标题：** Add HtmlFormatter, SSLHelper and open-URL activity dependencies

- Added fixed-package HtmlFormatter formatting and image-preservation behavior, including relative image URL resolution and preservation of AnalyzeUrl-style option suffixes without introducing a fake AnalyzeUrl model.
- Added the fixed-package unsafe TLS socket factory/hostname verifier required by upstream JsExtensions' legacy Jsoup helpers. This remains limited to those helper paths; the main source HTTP transport continues using its existing host policy.
- Added a Kotlin typealias from the upstream OpenUrlConfirmActivity symbol to Badcat's existing confirmation Activity, preserving the actual host screen rather than adding a duplicate Activity.
- Corrected escaped-line-break normalization and tab-character trimming in the formatter after source review.
- Added JVM regression source for HTML formatting/image URL resolution. Not compiled or executed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/HtmlFormatter.kt`、`app/src/main/java/io/legado/app/help/http/SSLHelper.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 77｜全局登记 1330

**原始标题：** Declare Jsoup as a direct app runtime dependency

- The fixed-package `EncodingDetect` and Rhino helper use `org.jsoup`; app source compilation must not depend on `:integration-contract`'s implementation-only transitive dependency.
- Added the pinned repository version `org.jsoup:jsoup:1.23.2` directly to `app/build.gradle.kts`.
- Dependency/source review only; no Gradle resolution, compile, tests, CI or APK build was run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/build.gradle.kts`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 78｜全局登记 1331

**原始标题：** Match HtmlFormatter image URL resolution to pinned NetworkUtils semantics

- Static comparison found the initial HtmlFormatter port used a local `URL(base, value)` shortcut and preserved every `data:` URI, while pinned upstream delegates to `NetworkUtils.getAbsoluteURL` (including its base-null, data-base64 and javascript handling).
- Reused the existing `LegadoAnalyzeRuleUrl.getAbsoluteUrl` implementation, which already mirrors the pinned URL resolver, rather than adding a second URL policy.
- Extended the formatter regression source to cover AnalyzeUrl option suffix preservation and javascript URL rejection. Tests not executed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/HtmlFormatter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 79｜全局登记 1332

**原始标题：** Accept pinned URL confirmation activity extras in the Badcat host screen

- The upstream JsExtensions call site supplies `uri` and `mimeType` extras, while the existing Badcat confirmation activity originally read only `source_open_url` and `source_open_mime_type`.
- Added fallback reads for the pinned Legado extra keys so the fixed-package `OpenUrlConfirmActivity` typealias reaches the existing confirmation UI without silently dropping the requested URL or MIME type.
- Source-only compatibility correction; no Activity instrumentation, Gradle, CI or APK validation was run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/SourceOpenUrlConfirmActivity.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 80｜全局登记 1333

**原始标题：** Shared-global namespace identity follow-up（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：审计章节明确记为第三类 1333，source added。
- 源码/测试/CI/验收状态：unverified；未见测试/CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 81｜全局登记 1334

**原始标题：** Restore native Rhino Packages/JavaImporter and pinned ClassShutter behavior

- The local `LEGADO_CRYPTO_COMPAT_JS` previously replaced Rhino's native `Packages` and `JavaImporter` with a narrow JavaScript shim exposing only selected Base64/Arrays/AES operations. This blocked other Java classes that the pinned `RhinoClassShutter` explicitly allows.
- Removed those two overrides and retained only the `String.prototype.getBytes` compatibility helper, now backed by native `Packages.java.lang.String.getBytes()` rather than a source `java` binding captured from the shared scope. Verified the local `RhinoClassShutter.kt` is byte-for-byte source-equivalent to the pinned upstream file; native package access is therefore filtered by the same upstream protected-class/package rules.
- Updated AES fixtures to use native Java `Cipher`/byte-array/String behavior. Added regression source for `JavaImporter.importClass`, `importPackage`, allowed `ArrayList`/`ByteArrayInputStream`, and blocked `Runtime`/`File`.
- This intentionally restores the broader Java access allowed by pinned upstream; it does not remove upstream's protected-class boundary. No Gradle or tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-rhino/src/main/java/com/script/rhino/RhinoClassShutter.kt`、`legado-rhino/src/main/java/com/script/rhino/RhinoContext.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 82｜全局登记 1335

**原始标题：** Add the small Context/File/Flow/UI utility dependencies used by JsExtensions

- Added fixed-package FileExtensions (`createFileReplace`, canonical descendant check), ContextExtensions (`externalCache`, generic Activity launch), HandlerUtils (`isMainThread`/main-thread dispatch), ToastUtils, FlowExtensions.mapAsync, ThrowableExtensions.stackTraceStr, StringExtensions.toStringArray, and ActivityExtensions.showDialogFragment.
- Kept these adapters narrow to the exact JsExtensions import/use surface; did not import unrelated upstream app UI/resources or file-browser behavior.
- Added JVM regression source for Unicode code-point splitting, file replacement/containment and concurrent Flow mapping. Not compiled or executed.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/FileExtensions.kt`、`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`、`app/src/main/java/io/legado/app/utils/HandlerUtils.kt`、`app/src/main/java/io/legado/app/utils/ToastUtils.kt`、`app/src/main/java/io/legado/app/utils/FlowExtensions.kt`、`app/src/main/java/io/legado/app/utils/ThrowableExtensions.kt`、`app/src/main/java/io/legado/app/utils/ActivityExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 83｜全局登记 1336

**原始标题：** Match BaseSource shared-global-state key identity

- Pinned `BaseSourceExtensions.getSharedGlobalStateKey()` builds `md5(jsLib):javaClass.name:md5(getKey())`. The current source runtime's transport descriptor class name was `app.badcat.engine.BookSource`, not the pinned runtime class name.
- Added a single pinned `io.legado.app.data.entities.BookSource` runtime-class identity constant and reused it for both shared-global handles and source cleanup namespace matching. The key still uses the pinned MD5 of the exact jsLib text and source key.
- Added JVM regression sources for the exact key layout and for `clearSourceState()` invalidating the same pinned source-class namespace. Not compiled or executed; this fixes the current BookSource-only runtime identity, not the still-missing real upstream BaseSource/BookSource objects.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/BaseSourceExtensions.kt`、`app/src/main/java/io/legado/app/data/entities/BookSource.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 84｜全局登记 1337

**原始标题：** Correct Context/File/Flow/UI utility edge semantics against pinned upstream

- Static comparison found several observable differences in the new helper dependency surface. Restored unconditional `FLAG_ACTIVITY_NEW_TASK` in generic `Context.startActivity`, pinned internal visibility for the canonical descendant helper, asynchronous main-Looper Handler creation (API 28+ with the upstream reflective fallback), and `mapAsync`'s exact `concurrency == 1` sequential branch.
- Restored `toStringArray`'s upstream exception fallback, removed extra lifecycle guards from `showDialogFragment`, and added reusable/legacy Toast overloads while retaining the existing standard Toast presentation because the upstream themed toast resources are not present in this app.
- Added JVM regression source asserting negative mapAsync concurrency follows the pinned Semaphore failure path. No Gradle/App tests were run. The Activity task flag, dialog-state and Toast presentation differences carry UI behavior trade-offs; custom upstream Toast styling remains open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringExtensions.kt`、`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 85｜全局登记 1338

**原始标题：** Extract the pinned ReplaceBook runtime model

- Added the exact pinned `io.legado.app.data.entities.ReplaceBook` data model to `:legado-model-runtime`; it is a pure model dependency of the upstream `Book.toReplaceBook()` contract and has no app-service or Room-owner behavior.
- Added an app JVM regression source covering pinned defaults and Gson round-trip of every field.
- This is one leaf dependency only. It does not claim that the service-bearing `Book`/`BookChapter`, `ReplaceRule`, `BookHelp`, or the real `BaseSource` closure has migrated. No Gradle or tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/ReplaceBook.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 86｜全局登记 1340

**原始标题：** Process-global Rhino shared jsLib/CryptoJS scope cache（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：将弱 LRU jsLib scopes、CryptoJS compile cache、owner/thread Crypto scopes、secure random 与创建锁放入 companion object，使 runtime manager 共用进程级 scope cache。
- 源码/测试/CI/验收状态：审计记录为已实现；未提供该记录独立测试执行/CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 87｜全局登记 1341

**原始标题：** Extend the large rule-data host contract to chapter variables

- Extended the existing model-runtime `RuleBigDataStore` host contract with the pinned `BookChapter` chapter-scoped put/get operations; the existing app-owned `RuleBigDataHelp` remains the sole file-storage owner and now implements those methods explicitly.
- Updated the Android regression source to exercise chapter-variable put/get/delete through the installed host provider as well as the existing facade, confirming the model-facing service path is wired to the same store.
- This closes only the large-variable service seam needed by the real `BookChapter` runtime model. It does not migrate `BookChapter`, change persistence format, or claim the Book/Chapter service closure is complete. No Gradle or Android tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/modelruntime/host/RuleBigDataStore.kt`、`app/src/main/java/io/legado/app/help/RuleBigDataHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 88｜全局登记 1342

**原始标题：** Align source concurrency identity and test the production lock owner

- Pinned JsExtensions.sourceConcurrencyKey() reads the active source object's getKey(). The bridge previously used its constructor-captured sourceKey, which could diverge from the active BaseSource key after source-model rebinding; it now resolves through effectiveSourceKey().
- The runtime bridge calls the fixed-package io.legado.app.help.SourceLock, but an older duplicate LegadoSourceLock implementation and its tests remained. Removed that unused second lock owner and replaced its tests with pinned SourceLock concurrency, retry, serialization, timeout, counter-sequence and wait-bound coverage.
- Added a bridge regression proving two bridges with stale/different fallback keys share the counter namespace of the active source model's baseUrl.
- Regression sources only; no Gradle/JVM tests were run. This does not complete the real BaseSource migration or the broader third-stage lifecycle closure.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/SourceLock.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 89｜全局登记 1343

**原始标题：** Add atomic single-chapter typed/raw update to the Room store

- Pinned BookChapter.update() updates one existing chapter row. The app Room store previously exposed full-TOC replacement and snapshot reads, but no single-chapter write that kept the typed projection and raw JSON extension synchronized.
- Added chapter-key lookups for both tables and a transactional updateChapter() path. It preserves existing unknown JSON fields, validates incoming and persisted identity/projection consistency, updates both rows atomically, and retains @Update's no-op behavior when the chapter key does not exist.
- Added Android instrumentation regression source for typed edits, unknown-field retention, mismatched raw identity rejection, and missing-row no-op behavior.
- This is a suspend repository capability only; it does not bridge the upstream synchronous BookChapter.update() contract or introduce runBlocking. Android tests and Gradle were not run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 90｜全局登记 1344

**原始标题：** Preserve the synchronous BookChapter update contract at the Room host seam

- Pinned upstream AppDatabase enables allowMainThreadQueries(), and BookChapter.update() performs a synchronous DAO update. The local persistence layer previously exposed only suspend chapter writes, which could not directly satisfy that host contract without runBlocking or deferred-write semantics.
- Added synchronous chapter/raw DAO accessors and a shared transactional update implementation used by both the suspend repository method and updateChapterBlocking(). The blocking path updates the typed chapter projection and lossless raw extension atomically, preserving unknown fields and identity validation.
- Matched the pinned database builder's allowMainThreadQueries() behavior for the dedicated LegadoCoreDatabase. This intentionally preserves upstream blocking semantics and carries the same UI-thread blocking/ANR trade-off; it does not affect the original app database or data.
- Added Android instrumentation regression source for the synchronous host path and unknown-field preservation. No Gradle or Android tests were run. The actual BookChapter class and host-provider wiring remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 91｜全局登记 1345

**原始标题：** Restore fixed-package SharedJsScope facade（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复固定包名 io.legado.app.model.SharedJsScope facade，并注册首个 active runtime manager 为进程级 backend；真实 BaseSource.getShareScope/BookSource identity 仍未迁移。
- 源码/测试/CI/验收状态：仅 facade/cache lifecycle parity；完整 ABI 未闭合，未见独立执行证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 92｜全局登记 1348

**原始标题：** Restore pinned Gson request-header coercion

- Compared the production java.get / java.head / java.post header parser with JsExtensions.parseJsRequestHeaders at the pinned upstream SHA. The local JSON-string path accepted only JSON primitives and rejected nested object/array values, while upstream deserializes Map<String, Any?> through the shared Legado Gson mapper and stringifies each non-null value with toString().
- Restored the pinned Gson map conversion, null-key/value validation and malformed-JSON exception contract. Retained the existing Rhino Scriptable adapter as a host-side input adaptation; Map and JSON string inputs now share the same pinned coercion path.
- Added app JVM regression sources for nested object, array and integer header value coercion plus null-value rejection, exercising the production get bridge and captured HTTP transport arguments.
- Source and regression test were committed together with this index, quick-start, completion checklist and CI-summary update on main. No Gradle/JVM tests, CI, APK build or server access were performed; this is an implementation plus unexecuted regression source, not a validation pass.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsRequestHeaders.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 93｜全局登记 1349

**原始标题：** Preserve pinned unknown theme-mode fallback

- Compared the production theme-mode host callback with pinned JsExtensions.getThemeMode(), which returns AppConfig.themeMode ?: "0". The host previously mapped every non-dark appearance value to "1", incorrectly converting unknown/system values to light mode.
- Delegated directly to the already-installed AppConfig.themeMode so light, dark and fallback values use the same persisted mapping as the upstream helper.
- Extended the Android instrumentation regression source to assert light="1", dark="2", and an unrecognized "system" value="0". No Gradle/Android test, CI, APK build or server access was performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 94｜全局登记 1350

**原始标题：** Match CookieStore duplicate-key lookup semantics

- Pinned JsExtensions.getCookie(tag, key) delegates to CookieStore.getKey(), which converts the merged cookie header to a map; repeated cookie names therefore resolve to the last occurrence.
- The local bridge scanned the header and returned the first matching occurrence. It now uses the fixed-package CookieStore.cookieToMap() implementation, retaining the injected merged-cookie reader while matching the upstream map overwrite behavior.
- Added a JVM regression covering duplicate names, ordinary lookup, and unchanged raw-header lookup. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 95｜全局登记 1351

**原始标题：** Restore pinned concurrency-key exception contract

- Pinned JsExtensions.sourceConcurrencyKey() throws NoStackTraceException for blank/overlong counter names and for a missing source key. The local implementation used require(), exposing IllegalArgumentException instead.
- Restored the exact exception class and messages while retaining the already-correct active-source getKey() identity from record 1342.
- Added JVM regressions for blank names, names over 256 characters and absent source keys. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/SourceLock.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 96｜全局登记 1353

**原始标题：** Restore local/remote importScript dispatch

- Pinned JsExtensions.importScript(path) calls cacheFile(path) for HTTP paths and readTxtFile(path) for local cache paths. The bridge previously sent every path through ajaxRequest(), so a local helper script was incorrectly treated as a network URL and remote helpers bypassed the upstream file-cache path.
- Restored the exact HTTP-prefix dispatch and local file read behavior; remote scripts now use the existing cacheFile/downloadFile implementation.
- Added a JVM regression proving a local helper path is read from the app-private file store without issuing an HTTP request. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 97｜全局登记 1354

**原始标题：** Wire explicit AnalyzeUrl callTimeout through production Java helpers

- Pinned JsExtensions.ajax(url, callTimeout) and connect(url, header, callTimeout) construct AnalyzeUrl with an explicit OkHttp callTimeout, separate from the URL-option read timeout. The production host capability methods were fail-closed, and SourceHttpRequest/SourceRequestFactory/SourceHttpGateway had no explicit callTimeout field.
- Added a distinct callTimeoutMillis request property, validation, factory/gateway propagation and per-request OkHttp override. The read-timeout-derived call timeout remains unchanged when no explicit constructor timeout is supplied.
- Bound the runtime ajax/connect timeout overloads to the same full AnalyzeUrl gateway used by normal connect, preserving source headers, URL options, headerMapF override and synthetic StrResponse failure behavior. Both production gateway factories now pass the explicit timeout through.
- Added contract regressions for OkHttp override precedence and Rhino ajax/connect dispatch. No Gradle/JVM tests, CI, APK build or server access were performed.
- Corrected the quick-start latest-record pointer to 1354; record 1353's implementation and index/checklist/CI-summary entries remain in place.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrlNetworkOptions.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 98｜全局登记 1356

**原始标题：** Fail closed when the fallback runtime cannot apply callTimeout

- The production factories now pass explicit callTimeout through the full SourceHttpGateway, but RhinoSourceScriptRuntime's lightweight default sourceConnectAnalyzeUrl callback has no request-client timeout control. It previously ignored a non-null callTimeout and issued a normal request, falsely appearing to honor the API.
- The fallback callback now returns UNSUPPORTED_RULE for explicit callTimeout rather than silently dropping it. Production factories remain fully connected through record 1354.
- Added a Rhino regression asserting the fallback reports the missing timeout-capable gateway instead of silently running the request. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrlNetworkOptions.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 99｜全局登记 1357

**原始标题：** Restore pinned source log lifecycle and debug sinks

- Pinned JsExtensions.log() first checks the active Rhino coroutine context, writes the source-key-tagged message through Debug.log(), and writes the source-name-prefixed debug entry through AppLog.putDebug(). The bridge previously wrote only to the host's Android log buffer and skipped cancellation propagation and the pinned debug sinks.
- Restored active source-navigation Job cancellation checking, Debug.log(sourceKey, message), and AppLog.putDebug(sourceName + 调试输出). Retained the existing host log callback as an additional local diagnostic sink.
- Added a JVM regression proving a cancelled source-navigation context aborts log() before any host logging. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 100｜全局登记 1358

**原始标题：** Match pinned CookieStore.replaceCookie empty-input no-op

- Pinned upstream `CookieStore.replaceCookie(url, cookie)` returns immediately when either argument is empty. The app facade previously forwarded empty input to the backend; an empty cookie could be treated as an empty merge and a blank key could throw, rather than following the upstream no-op contract.
- Added the same empty-string guard before backend dispatch and a JVM regression proving empty URL/value do not mutate existing cookie state or throw.
- Scope: CookieStore app-runtime compatibility only. Whitespace-only strings remain non-empty, matching Android `TextUtils.isEmpty`; no cookie storage owner or session lifecycle was changed.
- Regression source added; Gradle/JVM tests, CI, APK build and server access were not performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 101｜全局登记 1359

**原始标题：** Use the shared Legado Gson for login defaults

- Pinned BaseSource.getLoginInfoMap() serializes initialized login-form defaults with the shared Legado GSON instance. The local session bridge used a fresh Gson(), which compacted JSON and HTML-escaped values instead of honoring the shared pretty-printing and disableHtmlEscaping configuration.
- Switched default login-info persistence to the shared GSON serializer; stored user-supplied login JSON remains unchanged and encrypted by the existing store.
- Added a JVM regression for the pinned pretty JSON and literal HTML-character output. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 102｜全局登记 1360

**原始标题：** Preserve CookieStore migration state when clearing persistent cookies

- `CookieStore.clear()` now deletes only persisted domain-cookie buckets instead of clearing the entire SharedPreferences file. This preserves the one-time legacy migration marker, preventing deleted legacy cookies from being imported again after runtime recreation.
- Session cookies and unrelated preference values remain untouched; storage-key prefix is shared by writes and clearing.
- Added Android instrumentation regression for persistent removal, session retention, unrelated preference retention and migration-marker retention. Not executed; no Gradle/App tests, CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 103｜全局登记 1361

**原始标题：** Restore CookieStore restore/merge API contracts

- Pinned CookieStore exposes internal restoreCookie(url, cookie) and mergeCookieValues(oldCookie, cookie) helpers. The app facade lacked both, leaving the upstream restore path unavailable despite already having persistent/session cookie backend operations.
- Added restoreCookie using the single app-owned persistent cookie backend, with the pinned empty-input no-op and last-write-wins map merge; added mergeCookieValues with the upstream empty-old-header fast path.
- Added JVM regressions for persistent restore merging, empty-input no-op, duplicate-key overwrite and empty-old-header behavior. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 104｜全局登记 1363

**原始标题：** Source identity key alignment（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：将 RhinoSourceLoginExtensions 与 runtime bridge fallback source keys 从 baseUrl 改为 source.id，匹配 BookSource identity。
- 源码/测试/CI/验收状态：源码修改；未编译/执行，回归未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 105｜全局登记 1364

**原始标题：** Shared jsLib global-state identity（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：shared-global handle 与 cleanup hash 使用 source.id，避免不同 source 共享 baseUrl 时污染/互相清理。
- 源码/测试/CI/验收状态：runtime regression 已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 106｜全局登记 1365

**原始标题：** Shared jsLib global-state cleanup identity correction（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：完成 1364：SharedGlobalStateHandle 与 clearSourceState hash 均使用 BookSource.id。
- 源码/测试/CI/验收状态：runtime regression 已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 107｜全局登记 1367

**原始标题：** Keep the process-global CookieStore backend stable

- The production factory previously constructed a new `SharedPreferencesSourceCookieJar` in the OkHttp cookie-jar provider and again in each JavaScript cookie read/write/remove callback. Every constructor replaces the process-global `CookieStore` backend via `CookieStore.install(this)`, so backend identity and WebView-cookie callback ownership depended on whichever request callback ran most recently.
- `BadcatReadingEngineFactory` now lazily owns one application-context jar for its lifetime and shares that exact instance with OkHttp and all source-cookie callbacks. Persistent and session cookie operations therefore use one stable app-owned backend rather than repeatedly swapping facade owners.
- Scope is the factory's CookieStore backend lifecycle only. It does not claim the complete upstream WebView CookieManager/BackstageWebView lifecycle or real BaseSource migration is closed.
- Regression/test execution not performed. No CI, APK build or server access was intentionally initiated.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 108｜全局登记 1368

**原始标题：** Share one CookieStore owner across every production runtime

- Follow-up to 1367: a factory-local singleton was insufficient because the source-catalog and Login UI v2 Activities construct independent production Rhino runtimes. Each could still instantiate a new jar and replace the process-global `CookieStore` backend.
- Added `SharedPreferencesSourceCookieJarOwner`, a process-wide lazy owner keyed only by the application context. The reading-engine factory, source-catalog login-check runtime, and Login UI v2 runtime now all reuse that exact backend for OkHttp and JavaScript cookie read/write/remove callbacks.
- Added an Android instrumentation regression asserting repeated lookups through an Activity context and its application context return the identical owner instance.
- Test not executed. No CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 109｜全局登记 1371

**原始标题：** Put session cookies in the shared upstream CacheManager memory LRU

- The cookie jar previously kept session cookies in a separate process-global `ConcurrentHashMap`. Pinned upstream `CookieManager` stores `<domain>_session_cookie` through `CacheManager.putMemory`, sharing the same 50 MiB access-ordered LRU and eviction lifecycle as other memory cache values.
- Replaced the separate map with the existing `LegadoCacheMemoryStore` owner used by `RhinoSourceCacheExtensions`. Session-cookie merge, lookup, per-key removal, whole-domain removal, and legacy migration now use the exact upstream cache key and shared memory owner. The pinned empty-map removal no-op is preserved.
- Added an Android instrumentation regression asserting the session-cookie value is visible through the shared CacheManager memory store. Test source not executed; no CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 110｜全局登记 1373

**原始标题：** Migrate the pure ExploreKind model dependency

- Added the pinned upstream `ExploreKind` model to `:legado-model-runtime`; it depends only on the already-migrated `FlexChildStyle` and introduces no app dependency or Room owner.
- Preserved the upstream equality/hash contract (title/type/url/action/default only), type constants, optional chars/viewName/style fields, and default-style behavior.
- Added JVM regression source for identity and default-style behavior. Test not executed. The service-bearing `BookSourceExtensions` and its `BookSourcePart`/Room dependencies remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/rule/ExploreKind.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 111｜全局登记 1374

**原始标题：** Add the real source-check metadata persistence dependency

- Located the pinned upstream BookSourcePart dependency closure: BookSourceCheckState is a separate device-local Room table with a foreign key to book_sources; its view projection also joins this table. The prior 1372 inventory did not identify this concrete table dependency.
- Added the pure BookSourceCheckState runtime model, an app-owned LegadoBookSourceCheckStateEntity projection table (FK targets the existing LegadoBookSourceEntity, which remains the sole book_sources owner), typed model/entity mappers and store, DAO access, and an explicit Room 1→2 migration. No upstream BookSource entity was registered and no existing table owner/schema was replaced.
- Added the upstream InfoMap helper, a UI-independent shared 99-entry ExploreInfoMapStore owner, and ConcurrentException required by the source-aware limiter dependency chain.
- Added an Android instrumentation regression for metadata persistence and source-delete cascade. Test source not executed; migration/Room schema not runtime-validated. BookSourcePart, real BookSource/BaseSource, JsExtensions, and source-to-projection mapper remain open; this record closes only these prerequisite dependencies.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/BookSourceCheckState.kt`、`app/src/main/java/app/badcat/client/storage/LegadoBookCatalogPersistence.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 112｜全局登记 1375

**原始标题：** Add the real BookSourcePart Room view dependency

- Ported the pinned BookSourcePart view model and its exact projection fields/equality/group operations into the app runtime. Added the matching book_sources_part Room view, including login/explore/JS flags and the check-state join introduced in 1374.
- Added a typed DAO for the view and a Room 2→3 migration that creates the view without adding another owner for book_sources. The original source projection entity remains the sole table owner.
- Added the pinned 900-key chunking helper used by BookSourcePart list resolution. The getBookSource()/toBookSource() operations remain open until the real BookSource runtime type and lossless raw-JSON projection mapper exist; no DTO return type or null-success placeholder was introduced.
- Extended the Android instrumentation regression to verify view status/revision projection. Test source not executed; Room migration and view validation remain unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 113｜全局登记 1376

**原始标题：** Verify BookSourcePart pure model behavior and bind its Room view query

- Bound the BookSourcePart DatabaseView annotation to the shared SQL constant used by the app-owned Room migration and added focused JVM contract tests for source-URL identity, display naming, ordered group mutation, and 900-key chunking.
- This closes the pure BookSourcePart view-model surface only. getBookSource()/toBookSource() still require the real BookSource runtime class and a lossless raw-JSON mapper; no placeholder resolver was added.
- Test source added but not executed; Room KSP/schema and migrations remain unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 114｜全局登记 1377

**原始标题：** Add the pinned NetworkUtils URL and host-network dependency

- Ported the pinned NetworkUtils URL/domain/encoding/IP helpers. Replaced its Splitties global connectivity accessor with the existing AppConfig application-context owner; this preserves Android connectivity checks without introducing an uninstalled dependency.
- Added the pinned isAbsUrl/isDataUrl string predicates and debug-only Throwable.printOnDebug helper required by NetworkUtils. These are prerequisite services for Book, BookChapter and AnalyzeUrl runtime types.
- Added JVM contract source for relative URL resolution, js-wrapped source base URL extraction, URL classification and query/form encoding. Test source not executed.
- This does not close AnalyzeUrl transport, Book/BookChapter persistence or the remaining BaseSource/JsExtensions dependency chain.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/NetworkUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 115｜全局登记 1379

**原始标题：** Add the pinned ACache dependency used by BookSourceExtensions

- Ported the pinned ACache implementation used by BookSourceExtensions to persist explore-rule results. Replaced the unavailable Splitties appCtx singleton with the existing AppConfig application-context owner and routed its sole DebugLog call through AppLog; cache layout, keying, expiration and value APIs remain upstream.
- Added an Android instrumentation regression for string cache round-trip and removal. Test source not executed.
- This closes the ACache helper dependency only. BookSourceExtensions still awaits real BookSource resolution, BaseSource/JsExtensions, and production JS execution wiring.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/ACache.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 116｜全局登记 1380

**原始标题：** Add pinned JSON-shape and source-type leaf dependencies

- Added the pinned nullable String JSON/object/array/XML shape predicates used by BookSourceExtensions and AnalyzeUrl, with focused JVM contract source.
- Added the pinned SourceType.book/rss constants and @IntDef model to legado-model-runtime for BaseSourceExtensions source-type dispatch.
- Test source added but not executed. This closes utility/model leaves only; RssSource, BaseSource, BookSource, JsExtensions and source resolution remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/constant/SourceType.kt`、`app/src/main/java/io/legado/app/utils/StringExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 117｜全局登记 1381

**原始标题：** Add the real ReplaceRule model dependency

- Ported the pinned ReplaceRule Parcelable/Room-metadata model into the app runtime without registering it as a Room entity, so it cannot become a second owner or alter the current database schema. Preserved ID equality, lazy regex, group mutation, validity checks and timeout fallback.
- Replaced only the unavailable Android string-resource lookup in checkValid() with the exact simplified-Chinese resource text; the rule validation/error contract remains explicit.
- Added JVM regression source for identity, grouping, timeout fallback and invalid-regex rejection. Test source not executed.
- This supplies the ReplaceRule type required by BookChapter/ContentProcessor, but those service-bearing runtime classes and their appDb/replace-rule storage closure remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReplaceRule.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 118｜全局登记 1382

**原始标题：** Complete pinned StringExtensions utility dependencies

- Replaced the partial app StringExtensions file with the pinned upstream helper set, retaining the already-existing splitNotBlank implementation in legado-model-runtime to avoid duplicate JVM owners. This adds safeTrim, URI parsing, JSON/XML shape predicates, isTrue/isHex, Unicode-aware toStringArray, Chinese comparison, escapeRegex, file-name normalization and IP parsing.
- Expanded JVM contract source for JSON/XML, truthiness, hex validation, trim and regex escaping. Test source not executed.
- These utilities close source/AnalyzeUrl helper leaves; the Book/BookChapter/AnalyzeUrl service-bearing runtime types remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 119｜全局登记 1383

**原始标题：** Add pinned upstream AndroidX runtime dependencies

- Added explicit versions from the pinned Legado version catalog for AppCompat, Core KTX, Collection, Fragment, Activity, Lifecycle Runtime, DocumentFile, Preference, WebKit, RecyclerView and Material. This avoids relying on accidental transitive dependencies for the migrated source/runtime helpers and upcoming JsExtensions/UI host closure.
- Gradle dependency resolution and compilation were not run; no CI was triggered.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/build.gradle.kts`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 120｜全局登记 1385

**原始标题：** Migrate pinned FileUtils/ConvertUtils utilities（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：加入文件列表/IO、MIME lookup、size formatting；与 Rhino Java helper SourceScriptLocalFileStore 分离。
- 源码/测试/CI/验收状态：审计确认实现存在；未见该登记独立测试/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 121｜全局登记 1392

**原始标题：** Add preference, color and file-context utility dependencies

- Ported pinned PreferencesExtensions and ColorUtils. Extended the existing ContextExtensions/FileExtensions owners with the pinned preference accessors, color-resource helpers, externalFiles root, File.getFile/exists, directory creation/replacement and write-check behavior; existing local externalCache/startActivity and canonical containment helpers are preserved.
- Added Android instrumentation regression source for legacy string-boolean migration, nested file path operations and color/alpha semantics. Test source not executed.
- The full UI-heavy ContextExtensions and FileDoc/SAF surface remain separate; this batch only closes the concrete utility functions required by ReadBookConfig and later Book service work. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`、`app/src/main/java/io/legado/app/utils/FileExtensions.kt`、`app/src/main/java/io/legado/app/utils/ColorUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 122｜全局登记 1393

**原始标题：** Add pinned coroutine lifecycle runtime

- Ported pinned Coroutine, CoroutineContainer, CompositeCoroutine and ActivelyCancelException into app runtime. The implementation uses the existing kotlinx-coroutines-android dependency and existing printOnDebug helper; no substitute executor or marker type was added.
- Added JVM regression source for success/error callback delivery and composite cancellation/removal. Test source not executed.
- This closes the Coroutine.async lifecycle dependency used by ReadBookConfig/DefaultData; AppConfig, DefaultData/readConfig assets and the remaining reader runtime services remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/coroutine/Coroutine.kt`、`app/src/main/java/io/legado/app/help/coroutine/CoroutineContainer.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 123｜全局登记 1395

**原始标题：** Add the file-backed replacement-rule DAO host adapter

- Added a synchronous DAO-shaped adapter over the existing AtomicFile-backed FileReplaceRuleCatalog and LegadoReplaceRuleSelector. It maps stored records to the existing ReplaceRule model, preserves title/content scope filtering and order, and mirrors Room UPDATE no-op behavior for missing IDs.
- Added Android instrumentation regression source for title/content selection, enabled-state persistence and missing-ID updates. Not executed.
- This is a reusable production adapter, not yet wired into the appDb facade; no second Room replace_rules table was added. Book/BookChapter runtime services and the complete AnalyzeUrl/BaseSource/JsExtensions cycle remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/FileBackedReplaceRuleDao.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 124｜全局登记 1396

**原始标题：** Restore the pinned JS request-header parser helper

- Added the exact pinned parseJsRequestHeaders contract in io.legado.app.help for null, Map and JSON-string inputs, including strict rejection of invalid JSON and null keys/values.
- Refactored the existing Rhino host bridge to share that helper while preserving its Scriptable-to-Map adaptation; no behavior was removed from the Rhino-specific input path.
- Added JVM regression sources for JSON/map coercion, empty input, invalid JSON, null entries and unsupported types. Not executed.
- This closes one internal helper dependency for AnalyzeUrl/JsExtensions, not the public JavaScript API or runtime cycle. Book/BookChapter, appDb wiring, AnalyzeUrl, BaseSource/BookSource and JsExtensions remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsRequestHeaders.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 125｜全局登记 1401

**原始标题：** Wire the production appDb replacement-rule DAO facade

- Added the pinned-package `io.legado.app.data.appDb` process singleton facade and wired its `replaceRuleDao` to the existing `FileBackedReplaceRuleDao` / AtomicFile catalog owner.
- This provides the exact `findEnabledByTitleScope`, `findEnabledByContentScope`, and `enable` calls used by pinned `ContentProcessor` and `BookChapter`; it does not add a duplicate Room `replace_rules` table.
- Added Android instrumentation regression source for singleton identity and missing-ID update no-op behavior. Not executed.
- The facade intentionally exposes no fake Book/BookChapter DAO yet. Those will be added only with the real pinned types and existing lossless Room projection/store bridge. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/FileBackedReplaceRuleDao.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 126｜全局登记 1405

**原始标题：** Restore the pinned Book model's AppConfig preference leaves

- Added the exact replaceEnableDefault, audioSkipOpenCredits, and audioSkipCloseCredits AppConfig properties used by pinned Book; all read/write through the app's existing default SharedPreferences and pinned PreferKey names. Audio skip setters retain the upstream non-negative clamp.
- Kept the Badcat-specific badcat_app_config and appearance stores unchanged; no preference migration or replacement of existing owners.
- Added Android instrumentation regression source for upstream defaults, key-backed round trips, and negative-value clamping. Test source is not executed.
- This closes only the three AppConfig leaves directly used by Book; broader BookHelp/ContentProcessor settings, the real ReadBook state owner, Book/BookChapter runtime classes and their store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 127｜全局登记 1406

**原始标题：** Close BookHelp/ContentProcessor AppConfig preference leaves

- Added pinned AppConfig settings used by BookHelp/ContentProcessor: imageRetainNum (default 0), preDownloadNum (default 2), tocCountWords (default true), chineseConverterType (default 0), and adaptSpecialStyle (default true). They use the existing default SharedPreferences and exact PreferKey identifiers; setter behavior matches upstream without added clamping.
- Extended the Android instrumentation regression source to cover defaults, persistence, and boolean/int round trips. Test source remains unexecuted.
- This closes these five preference leaves only. The real ReadBook state owner, remaining BookHelp/ContentProcessor dependencies, Book/BookChapter runtime classes and lossless store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 128｜全局登记 1410

**原始标题：** Connect the existing lossless Book/Chapter store to appDb

- Extended the fixed-package process singleton `io.legado.app.data.appDb` composition root to own the existing `LegadoCoreDatabase` and a single `LegadoCoreModelStore` instance.
- This is production wiring to the already-existing Room projection/raw-JSON store; it does not add a database, entity, table, DAO owner, duplicate model or placeholder API. `LegadoBookEntity`/`LegadoBookChapterEntity` and their raw-extension rows remain the only persisted owners.
- Extended `LegadoAppDatabaseFacadeTest` to assert the facade, database and model-store identities remain process singletons. Test source added but not executed.
- This exposes the lossless persistence service to the pinned-package host composition root; it does not yet provide pinned `Book`/`BookChapter` runtime types, their explicit domain↔projection mapper, or the upstream synchronous typed DAO methods. Those remain open alongside their service dependency closure. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 129｜全局登记 1411

**原始标题：** Migrate pinned Book/BookChapter runtime data models and the chapter update seam

- Added pinned-package io.legado.app.data.entities.Book and BookChapter runtime data classes with their persisted constructor fields/defaults, Parcelable contracts, identity equality, variable maps, and Book read-configuration/audio-skip semantics. Retained upstream Entity metadata without registering either class in Room; the existing projection entities remain the only table owners.
- Added explicit Book ↔ LegadoBook and BookChapter ↔ LegadoBookChapter field-by-field mappers, including every nested ReadConfig/paragraph-anchor field. Raw JSON remains separately owned by the existing companion rows and is passed into the mapper/store boundary rather than added as a competing entity field.
- Connected the pinned BookChapter.update() path through appDb.bookChapterDao to LegadoCoreModelStore.updateChapterBlocking(). The existing transaction validates typed/raw identity, merges unknown JSON fields, and writes the projection plus raw extension atomically.
- Added JVM mapper round-trip regression source and Android instrumentation source for the real BookChapter.update() → appDb → existing Room/raw-JSON store path. Neither test has been executed.
- This is an initial real runtime-model slice, not full Book/BookChapter API closure. Still open: Book save/delete/migrate/read-history methods and typed BookDao; BookChapter display-title/replacement and absolute-URL methods; SearchBook runtime type; BookHelp/ContentProcessor and remaining reader/source services. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/Book.kt`、`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 130｜全局登记 1413

**原始标题：** Add SearchBook runtime mapping and BookChapter absolute-URL behavior

- Migrated the pinned SearchBook runtime model with all 18 persisted fields, Parcelable/BaseBook variable behavior, origin aggregation, equality/order semantics, intro/title helpers and SearchBook.toBook(). Added Book.toSearchBook() using the pinned field selection and HTML cache transfer.
- Added explicit SearchBook ↔ LegadoSearchBook projection mapping. The existing SearchBook projection/raw JSON tables remain the sole persistence owner; the runtime SearchBook class is not registered as a Room entity.
- Restored BookChapter.getAbsoluteURL() with the exact pinned option delimiter pattern (whitespace/comma followed by an object) and NetworkUtils relative URL resolution. The pattern is exposed from one shared leaf so the later full AnalyzeUrl implementation can delegate to the same Pattern instead of duplicating parsing.
- Added JVM mapper round-trip and absolute URL regression source. Tests have not been executed. BookChapter.getDisplayTitle() and its timed JS/regex replacement dependency remain open, as do Book save/delete/migrate/read-history, typed BookDao, BookHelp/ContentProcessor and reader/source services. No CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/SearchBook.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 131｜全局登记 1416

**原始标题：** Restore BookChapter display-title replacement on the existing bounded Rhino host

- Implemented pinned BookChapter.getDisplayTitle(): newline normalization, AppConfig-selected Chinese conversion, caller-ordered title rules, blank-result retention, per-rule timeout disable, cancellation return, logging and toast behavior.
- Reused the existing LegadoLiteralReplacement deadline-aware matcher and RhinoLegadoJsReplacementEvaluator instead of adding a second regex/JS engine. Added a nullable JS-book binding flag so the pinned optional ReplaceBook=null call still binds JavaScript book as null.
- Restored the pinned quoteReplacementJs rule (escape backslashes only, leaving dollar capture references active) and added focused regressions for null-book JS, backslash/dollar handling, and title replacement.
- Also corrected the prior malformed URL-option fixture with full-line replacement. Tests remain unexecuted; no Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 132｜全局登记 1417

**原始标题：** Complete pinned JS replacement quoting and nullable-context test compile fixes

- Replaced the remaining Matcher.quoteReplacement call with the pinned quoteReplacementJs helper so JavaScript replacement output escapes backslashes only and keeps dollar capture expansion active.
- Updated the integration regression to safely read the now-nullable JS book context and clarified the BookChapter dependency comment. These are source-level corrections to the 1416 implementation.
- No tests executed; no CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 133｜全局登记 1418

**原始标题：** Add synchronous Book persistence and the pinned Book DAO host

- Added blocking Room DAO queries/inserts/updates for Book and raw Book snapshots, plus blocking chapter/raw reads required to validate cascade safety. Added synchronous store operations for Book lookup/list/save/delete and chapter snapshots; all use Room runInTransaction with blocking DAO methods, never runBlocking.
- The synchronous save path mirrors the lossless suspend path: validates typed/raw identity sets, retains local ReadConfig/custom cover state, merges unknown raw fields, checks child TOC raw rows before a name/author REPLACE cascade, and updates same-URL rows without deleting their chapters.
- Added the pinned appDb.bookDao host for has/get/insert/update/delete and Book.save(). Update preserves Room @Update no-op behavior for missing primary keys; delete validates all parent/child raw snapshots before allowing FK cascade.
- Added Android instrumentation source for insert/update and unknown-field preservation. Tests are not executed. Book.delete() still waits for the real ReadBook/read-history snapshot owner; Book.migrateTo() still waits for BookHelp/ContentProcessor and TOC migration dependencies. No CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 134｜全局登记 1419

**原始标题：** Correct Kotlin interpolation in the synchronous Book store and host

- Removed unintended escape backslashes from Kotlin string templates in the new synchronous Book/Chapter store validation paths and BookChapter.getDisplayTitle() error messages; these messages now interpolate actual identities/rule names instead of printing literal template text.
- Fixed the nullable JS-book integration test's final assertion and synchronized the appDb facade comment and singleton assertion for the Book DAO adapter.
- Updated the CI summary latest-record pointer and current quick-start open-item summary to 1419. No behavior changes beyond correcting the string templates; tests remain unexecuted and no CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 135｜全局登记 1427

**原始标题：** Add synchronous atomic Book/TOC replacement and TOC DAO host

- Added blocking Room chapter insert/delete/search-index methods and a single-transaction replaceBookAndChaptersBlocking() owner. It validates target/previous Book and every affected Chapter typed/raw snapshot before FK cascades, retains old Book local read settings and unknown Book JSON, merges unknown chapter JSON by exact identity then chapter URL, and commits the replacement Book plus complete TOC/raw rows together.
- Restored BookChapter TOC DAO query/search/count/insert/update/metadata/delete host methods on the existing LegadoCoreRoomStore. Vararg chapter updates run in one transaction; insert uses index/URL replacement semantics and routes through the validated atomic Book/TOC owner.
- Added BookDaoAdapter.replace(oldBook,newBook,chapters) to connect Book.migrateTo() output to the atomic store operation.
- Added Android instrumentation source for old/new Book replacement, complete TOC transfer and future Book/Chapter JSON preservation. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 136｜全局登记 1429

**原始标题：** Restore ContentProcessor and durable same-title rule state

- Migrated the pinned ContentProcessor lifecycle: weak per-book processor reuse, replace-rule cache refresh, same-title cache reload, optional heading removal, optional paragraph re-segmentation, Chinese conversion, special-HTML preservation, scoped content replacement, effective-rule reporting, timed-rule disable, title reinsertion and Android 8 NBSP handling.
- Regex/JS content rules reuse the existing deadline-bounded LegadoLiteralReplacement and the app's RhinoLegadoJsReplacementEvaluator; no second regex engine or JS host was introduced. Timed-out rules are disabled through the existing ReplaceRuleDao.
- Added BookContentProcessorFiles for durable per-book .nr marker state. It is deliberately separate from FileChapterContentCache, which stores parsed/offline chapter payloads; the two cache purposes no longer get conflated.
- Added JVM regression source for paragraph/title metrics, title-prefix matching, literal replacement/effective-rule reporting and persistent same-title markers. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 137｜全局登记 1430

**原始标题：** Align same-title markers with the pinned BookHelp cache directory

- Corrected the 1429 marker owner to use the pinned appCtx.externalFiles/book_cache/<book-folder> location. The previous filesDir/legado_book_content directory was not visible to upstream BookHelp.getChapterFiles() and therefore did not preserve the upstream same-title toggle contract.
- getChapterFiles() now mirrors pinned behavior for local TXT books (empty set) and lists the shared per-book chapter-cache directory for other books.
- Removed the broad per-book recursive clear helper: deleting the marker owner must never erase parsed/offline chapter content. Added a regression source that places a sentinel chapter-cache file beside the marker and asserts it survives marker removal.
- Static source review against pinned BookHelp.kt lines 614–625 and 768–804. JVM test source added but not executed; no Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 138｜全局登记 1431

**原始标题：** Restore BookHelp content cache, save fencing and same-title controls

- Added BookHelp's per-book chapter content-cache owner in the pinned externalFiles/book_cache/<book-folder> location: read/has/save/delete, AtomicFile writes, cache-folder migration, chapter file listing, same-title markers and per-chapter save tokens.
- Added ContentSaveFence versioning keyed by (bookUrl, chapterIndex). Save writes publish only when the token is current; delete/cache-folder migration invalidates outstanding tokens so late chapter responses cannot repopulate stale content.
- Unified ContentProcessor's .nr markers with BookHelp's book_cache folder through a compatibility facade; there is one marker/cache directory and no separate filesDir cache.
- Moved Android-dependent ContentProcessor tests out of local JVM tests into Android instrumentation. Added instrumentation source for literal content replacement, marker state, late-write rejection and cache-folder migration. Tests remain unexecuted; no build/CI/APK/server action.
- Local TXT/EPUB readers, image/resource fetch/commit and broader invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 139｜全局登记 1432

**原始标题：** Ensure first content writes materialize save-fence state

- Fixed ContentSaveFence.writeIfCurrent(): the first successful write now creates a state record with the expected version and published filename instead of leaving the map entry absent. This is required so later cache-folder migration and book invalidation can see and invalidate tokens created before the first write.
- Added invalidateAll() and wired global cache clear to invalidate outstanding tokens before deleting files.
- Added Android instrumentation regression source for first-write token state followed by cache-folder migration invalidation. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 140｜全局登记 1447

**原始标题：** Migrate pinned Server, CustomUrl and per-server WebDAV authorization

- Migrated the pinned Server Parcelable/Room model and WebDavConfig contract, added the servers table with a non-destructive 4-to-5 Room migration, and exposed the synchronous Server DAO through the existing appDb singleton.
- Migrated CustomUrl URL/attribute parsing and connected WebDAV-origin serverID metadata to the Basic Authorization construction path. The existing global WebDAV preference fallback remains for origins without serverID.
- Added JVM CustomUrl attribute round-trip and Android Room Server DAO regression sources; neither test has been executed. Static source review only. No Gradle compile, Room migration execution, CI, APK build or server access. Remote WebDAV per-server runtime behavior remains unverified.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/Server.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/CustomUrl.kt`、`app/src/main/java/io/legado/app/lib/webdav/Authorization.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 141｜全局登记 1450

**原始标题：** Close the pinned BookListRule model dependency

- Migrated the pinned BookListRule interface into legado-model-runtime. This closes the direct supertype referenced by the already-migrated ExploreRule and SearchRule models; the shared property names and mutability match the fixed upstream contract.
- Static source/reference check only. No Gradle compile/test, CI, APK build or server access. Real app BookSource/BaseSource/JsExtensions/AnalyzeUrl runtime remains open and is the next dependency chain.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/rule/BookListRule.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 142｜全局登记 1451

**原始标题：** Migrate pinned BookSource/BaseSource/JsExtensions runtime model types

- Migrated the pinned JsExtensions default JavaScript API surface, BaseSource contract, BookSource entity/model and RssArticle model from fixed upstream commit 330e606c4d57e08adc056ff8ab7a4132c784da9. Removed only the unused AudioPlay import from BookSource; BookSource is not registered as a second Room owner because the existing raw-JSON source catalog remains the persistence owner.
- This closes the actual type definitions consumed by the already-present JsSourceEngine and rule models. The cluster is not yet compile-closed: SourceHelp/SourceVerificationHelp, BackstageWebView, ConcurrentRateLimiter, BaseSource/BookSource extensions, BatchContentContext, AnalyzeRule/AnalyzeUrl, RssSource/WebBook and UI host dependencies remain to be migrated. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BaseSource.kt`、`app/src/main/java/io/legado/app/data/entities/BookSource.kt`、`app/src/main/java/io/legado/app/help/JsExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 143｜全局登记 1452

**原始标题：** Connect real BookSource model resolution and source extensions

- Migrated the pinned RssSource model and BaseSourceExtensions/BookSourceExtensions. The UI-owned explore-info map was replaced with the already-extracted ExploreInfoMapStore; no duplicate UI cache owner was introduced.
- Added a lossless BookSource raw-JSON lookup on LegadoCoreModelStore. It validates the typed/raw Room identity pair before returning JSON, and BookSourcePart.getBookSource() now deserializes the actual pinned BookSource model rather than the app.badcat.engine DTO. Explore-kind parsing and cache invalidation use that real model.
- Static source/reference review only. No Gradle compile/test, CI, APK build or server access. ConcurrentRateLimiter, SourceHelp/SourceVerificationHelp, BackstageWebView, BatchContentContext, AnalyzeRule/AnalyzeUrl, WebBook and UI host dependencies remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/BookSourceExtensions.kt`、`app/src/main/java/io/legado/app/help/source/BaseSourceExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 144｜全局登记 1453

**原始标题：** Connect the pinned BaseSource rate-limit API to the shared request limiter

- Added the app-facing ConcurrentRateLimiter wrapper with pinned `withLimit`, `withLimitBlocking` and `updateConcurrentRate` entry points. It delegates to the existing process-wide LegadoConcurrentRateLimiter, preserving source-keyed frequency windows without a second counter map or a premature AnalyzeUrl.ConcurrentRecord placeholder.
- This closes the direct ConcurrentRateLimiter dependency imported by BaseSource/AnalyzeUrl. Existing integration-contract limiter tests cover the shared algorithm; this wrapper has not been compiled or independently tested. No CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/ConcurrentRateLimiter.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/LegadoConcurrentRateLimiter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 145｜全局登记 1454

**原始标题：** Migrate the pinned AnalyzeUrl RequestMethod leaf model

- Migrated the exact upstream `io.legado.app.help.http.RequestMethod` enum (GET, POST, HEAD) into `:legado-model-runtime`, preserving the pinned public package, names and order required by AnalyzeUrl.
- Added an app JVM regression for the exposed enum values/order. Test source is authored but not executed. This closes one leaf model only; it does not claim HttpHelper, Cronet, BackstageWebView or AnalyzeUrl runtime completion. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/http/RequestMethod.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 146｜全局登记 1457

**原始标题：** Shared HTTP callback-scoped stream consumption（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：SharedHttpHelperAdapter.consumeResponseStream 通过 executeStreaming 消费 callback-scoped InputStream，仅返回 metadata，不伪造 OkHttp Response。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 147｜全局登记 1458

**原始标题：** Request.Builder helpers migrated from pinned OkHttpUtils（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：迁移纯 request-construction helpers；执行仍由共享 SourceRequestClient 负责。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 148｜全局登记 1459

**原始标题：** ResponseBody text/BOM and ZIP decompression（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：迁移 Utf8BomUtils、ResponseBody.text(encode) 与 ZIP first-entry streaming wrapper。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；HTML charset fallback 未独立执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 149｜全局登记 1462

**原始标题：** Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.



### 第三类专属编号 150｜全局登记 1463

**原始标题：** Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.



### 第三类专属编号 151｜全局登记 1464

**原始标题：** Pin Cronet 152 artifact acquisition and reconcile HTTP helper coverage

- Audited pinned `OkHttpUtils.kt` against current main. Request.Builder query/form/multipart/JSON/header helpers and ResponseBody text/BOM/charset/ZIP helpers are already present with regression sources. `SharedHttpHelperAdapter` already exposes live caller-owned Response/ResponseBody, StrResponse, raw bytes and live InputStream over the single shared transport; added regression coverage for `newCallResponse()` and `newCallResponseBody()`. No duplicate helper implementation or second OkHttpClient was added.
- Pinned `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`; added explicit artifact acquisition for seven Java JARs and five ABIs, plus the pinned upstream ABI MD5 manifest. The task verifies required artifacts and regenerates the manifest; it is not attached to `preBuild`.
- Static source review only. No artifact downloads, Gradle tests/build, CI, APK or server action. Cronet runtime classes, dynamic loader adaptation, interceptor/callback chain, shared-client integration and AnalyzeUrl call-site closure remain open. Stage 3 remains open.



### 第三类专属编号 152｜全局登记 1465

**原始标题：** Restore pinned AppConfig Cronet switch and custom-host map

- Added the pinned `AppConfig.isCronet` preference lookup and the `customHosts/hostMap` JSON facade over the existing default SharedPreferences keys. Values are read on demand, so switching Cronet or editing host mappings does not leave a stale process cache.
- Added Android regression source for default-preference persistence, String/List host-map values and immediate preference changes. This supplies the real host configuration contract required by the upcoming Cronet interceptor/helper migration.
- Static source review only. No Gradle/instrumentation execution, CI, APK, artifact download or server action. Cronet runtime/loader/interceptor/callback integration remains open; Stage 3 remains open.



### 第三类专属编号 153｜全局登记 1466

**原始标题：** Migrate the pinned Cronet 152 dynamic native-loader adaptation

- Added the exact pinned Cronet 152 bytecode adaptation task. It checks the official `cronet_impl_native_java.jar` SHA-256 before patching only the two Cronet native library load call sites; it leaves the original downloaded JAR untouched and delays the loaded flag until successful completion.
- Added the pinned Cronet Loader implementation and host lifecycle facade, using the app module's generated BuildConfig version fields and the already-installed AppConfig context. The app dependency graph now includes the six unmodified Cronet Java JARs plus the adapted native implementation JAR, and release shrinker rules preserve Cronet reflective/JNI entry points.
- The adaptation task depends on the explicit artifact bootstrap task; it is not attached directly to preBuild or CI. The first normal compile that resolves Cronet runtime dependencies will provision the pinned artifacts.
- Static source review only. No artifact download, Gradle execution, test, CI, APK or server action. CronetHelper/engine initialization, callback and upload providers, CronetInterceptor, shared per-proxy client/CookieStore integration and AnalyzeUrl call sites remain open. Stage 3 remains open.



### 第三类专属编号 154｜全局登记 1467

**原始标题：** Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.



### 第三类专属编号 155｜全局登记 1468

**原始标题：** Migrate Cronet engine, callbacks and shared transport integration

- Migrated pinned CronetHelper engine initialization/custom-host mapping, AbsCallBack/NewCallBack/OldCallback response and redirect handling, CallbackResult/CallbackStep, both upload providers, CronetUnavailableException and CronetInterceptor.
- Cronet now enters through an app-layer interceptor provider injected into the existing OkHttpSourceRequestClient. It reuses that per-proxy client's Dispatcher executor and CookieStore jar; it does not create another OkHttpClient. Proxy-scoped clients omit Cronet, and explicit dnsIp/connectTimeout requests stay on the OkHttp path because Cronet cannot honor those request-specific overrides.
- Made the source-cookie request tag and cookie-merge contract public across the app/integration-contract module boundary. Cronet request/redirect cookies use the same LegadoCookieStoreJar; response cookies are saved only when the existing CookieJar marker requests persistence.
- Added integration-contract regression source proving the Cronet provider receives the exact shared dispatcher executor/jar, is ordered before decompression, and is omitted from proxy clients. Test source has not been executed.
- Static source review only. No Cronet artifact download, Gradle compile/test, CI, APK or server action. AnalyzeUrl call-site closure and runtime execution/acceptance remain open; Stage 3 remains open.



### 第三类专属编号 156｜全局登记 1469

**原始标题：** Restore the AnalyzeUrl app call-site adapter over shared transport

- Added the fixed-package `io.legado.app.model.analyzeRule.AnalyzeUrl` app runtime entry used by existing `JsExtensions.kt` call sites (`ajax`, `ajaxAll`, `ajaxTestAll`, `connect`, downloads, archive fetches and font fetches). It binds the real `BaseSource`, `Book`, `BookChapter`, Rhino script scope, source variables and request context.
- URL initialization now runs pinned `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, URL-option parsing/page tokens and URL-option `js` before query/form encoding. Normal text, binary `type`, raw Response and InputStream calls use the installed `SourceRequestClient` via `SharedHttpHelperAdapter`; the same app factory-owned transport, CookieStore and source limiter are reused.
- `BadcatReadingEngineFactory.create()` installs its existing `SourceLoginSessionRequestClient` and shared limiter into `AnalyzeUrlHttpRuntime`; no second OkHttp client is created.
- Added regression source for static option parsing, shared transport dispatch, query encoding and skipRateLimit. Tests have not been executed.
- Explicit remaining boundaries: upstream `UrlOption` nested public ABI, mutable header-map semantics, `getGlideUrl`/media-item helper parity, multipart upload, WebView/webJs and full exception/call-time parity require further closure. The new adapter is not a claim of complete AnalyzeUrl parity.
- Static source review only. No Gradle compile/test, Cronet artifact download, CI, APK or server action. Stage 3 remains open.



### 第三类专属编号 157｜全局登记 1470

**原始标题：** Migrate AnalyzeUrl UrlOption and network-option helpers

- Added the pinned nested `AnalyzeUrl.UrlOption` class and public `AnalyzeUrl.paramPattern` ABI, including headers/body coercion, retry/type/webView/webJs, timeout, redirect, dnsIp/resolveIp, js/bodyJs, serverID and WebView delay accessors.
- Migrated the pinned `AnalyzeUrlNetworkOptions.kt` helper implementation for timeout/boolean parsing, IPv4/IPv6 dnsIp parsing, scoped DNS, proxy incompatibility, redirect-before-WebView decision and derived timeout policy. Actual source requests continue to use the existing SourceRequestFactory/SourceRequestClient policy path; these helpers do not instantiate a new client owner.
- Added regression source for UrlOption getters/setters and coercion boundaries. Tests have not been executed.
- Static source review only; no Gradle compile/test, Cronet artifact download, CI, APK or server action. Mutable headerMap, multipart, Glide/media, WebView/webJs and complete AnalyzeUrl response/error timing remain open.



### 第三类专属编号 158｜全局登记 1471

**原始标题：** Preserve mutable AnalyzeUrl headerMap and CookieStore semantics

- Request creation now replays JS-visible `headerMap` additions, edits and removals into the shared SourceRequestFactory while keeping the source-level `proxy` field separate from URL-option/script-added ordinary headers.
- Restored AnalyzeUrl's per-request CookieStore merge and CookieJar marker behavior through the existing app CookieStore facade, which is backed by the same persistent/session store used by the shared source transport. No second cookie database or HTTP client is introduced.
- Added regression source for mutable header-map changes and updated shared-transport tests to install/reset a fake CookieStore backend. Tests have not been executed.
- Static source review only. Glide request headers/media integration, multipart, WebView/webJs and full response/error timing remain open; no Gradle/test/CI/APK or server action.



### 第三类专属编号 159｜全局登记 1472

**原始标题：** Migrate AnalyzeUrl multipart upload through the shared transport

- Added a typed multipart-part contract to SourceHttpRequest at the end of the data class to preserve existing positional constructor compatibility. File-backed parts are reopened for each write; ByteArray and String payloads are replayable across retries; ordinary fields, names, filenames, MIME types and multipart subtype are retained.
- The existing OkHttpSourceRequestClient builds MultipartBody and executes it through its existing per-proxy client, CookieStore/CookieJar, redirect, timeout and retry path. Ambiguous simultaneous string-body and multipart requests are rejected.
- AnalyzeUrl.upload() parses the pinned JSON form map, replaces the exact fileRequest marker with supplied file metadata, preserves other file/map and scalar fields, forces POST, enters the shared source limiter and returns the actual StrResponse through SharedHttpHelperAdapter. No second client or one-shot stream is introduced.
- Added transport-body and app-dispatch regression sources. Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action. Glide/media, WebView/webJs and remaining response/error timing parity remain open.



### 第三类专属编号 160｜全局登记 1473

**原始标题：** Restore AnalyzeUrl GlideUrl headers over the shared image request path

- Migrated the pinned public `AnalyzeUrl.getGlideUrl(): GlideUrl` behavior and `GlideHeaders` adapter. It calls the same AnalyzeUrl cookie merge and exposes the resolved URL plus source/URL-option headers to Glide without copying away the live header map.
- Added a focused regression source covering the resolved image URL, source Referer/User-Agent headers and URL-option headers. The app's existing `SourceCoverModel → ReadingEngine.fetchCoverImage → SourceHttpGateway` image path remains the production shared-transport route; no parallel OkHttp client or CookieStore was added.
- Media3 playback is still not closed: the current local `getMediaItem()` returns a URI-only MediaItem and the pinned ExoPlayer header transport/cache stack has not been migrated. Full pinned Glide fetcher/decoder option parity also remains open.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 161｜全局登记 1474

**原始标题：** Preserve source login headers for caller-owned live responses

- Extended `SourceLoginSessionRequestClient` to apply the same pinned source/login/URL-option header merge before delegating `executeOwned()`. This keeps authentication semantics intact for streaming consumers that take ownership of the live OkHttp Call/ResponseBody, including the upcoming Media3 DataSource host.
- Added regression source asserting saved login headers reach the owned request and the exact live response owner is returned unchanged. No additional client is created by the production adapter.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 162｜全局登记 1485

**原始标题：** Restore pooled BackstageWebView and source-aware host dispatch

- 日期：2026-12-17。
- Migrated the pinned non-rule WebView service stack: `WebViewRequestConfig`, `VisibleWebView`, `PooledWebView`, `WebViewPool`, `WebSettingsExtensions` and `BackstageWebView`. Request configuration moves User-Agent into WebSettings and strips the CookieStore internal marker and proxy header from additional request headers. The pool removes stale pinned JavaScript interface names before reuse.
- `RhinoSafeSourceJavaExtensions` now carries the current source's retained `rawJson` and navigation context to `RhinoSourceHostCapabilities`. The SharedPreferences host materializes the actual app `BookSource`, verifies `getKey() == sourceId`, obtains `getHeaderMap(true)`, and routes `webView`, `webViewGetSource` and `webViewGetOverrideUrl` through `BackstageWebView`. The source ID remains the CookieStore synchronization tag; no second OkHttp client or CookieStore was introduced.
- `BackstageWebView(isRule=true)` deliberately remains fail-closed. The pinned `WebJsExtensions`/`RssJsExtensions` JavaScript rule bridge has not been migrated; no reduced same-name bridge or silent-success placeholder was added.
- Added unit regression sources for WebView header filtering/preload eligibility and Android instrumentation sources for source-aware HTML/JavaScript evaluation and pooled interface-name cleanup. Tests have not been executed.
- Remaining `JsExtensions` service dependencies absent from the current tree include `SourceHelp`, `SourceVerificationHelp`, `VerificationResult`, `BatchContentContext`, `ThemeConfig`, `OnLineImportActivity` and `BottomWebViewDialog`. Their real call contracts and UI/service ownership remain open; do not replace them with empty classes or `Any?`.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 163｜全局登记 1486

**原始标题：** Restore SourceConfig with live catalog ownership

- 日期：2026-12-17。
- Migrated pinned `SourceConfig` score APIs (`setBookScore`, `getBookScore`, `getSourceScore`) and source-owned preference cleanup. The cleanup derives protected source identities from the existing Room-backed `FileBookSourceCatalog`, then applies the pinned longest-known-source-prefix ownership rule so overlapping source names do not delete another source's score keys.
- Catalog read failure now aborts preference cleanup; it never treats an unreadable catalog as empty. No new database/table or second source writer was introduced.
- Added pure unit regression sources for overlapping source prefixes, protected owners and empty removal. Tests have not been executed.
- `SourceHelp` itself remains open: it also owns source lookup/CRUD, 18+ import filtering, sorting, cache/shared-global invalidation and active reader source selection. Current tree lacks the pinned `ReadBook`/`AudioPlay`/`ReadManga` context owners and an RSS catalog writer; those gaps must be handled explicitly rather than hidden behind a partial same-name facade.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 164｜全局登记 1487

**原始标题：** Migrate BookSource SourceHelp onto the existing Room catalog

- 日期：2026-12-17。
- Added atomic `LegadoRoomBookSourceCatalog.removeAll()`: it validates every requested typed BookSource row, raw JSON extension and SearchBook child snapshot before the first cascade delete. If any later target is inconsistent, the transaction rolls back and earlier sources remain intact.
- Added `adjustSortNumber()` through the catalog's lossless persist path. It repairs duplicate/out-of-range customOrder values while retaining unknown BookSource JSON fields. `FileBookSourceCatalog` exposes both operations.
- Migrated the supported BookSource portion of `SourceHelp`: key lookup materializes the actual app `BookSource` from retained rawJson and checks identity; insert applies the pinned 18+ host list; enable, single/bulk delete, BookSourcePart delete and order repair use the existing Room writer. Successful deletion then clears SourceConfig-owned keys, shared JS globals and AppCacheManager source variables.
- RSS CRUD remains fail-closed because no RSS catalog/article writer exists. Video playback remains fail-closed because its UI/service owner is absent. The pinned active-reader fallback through ReadBook/AudioPlay/ReadManga is not claimed; current lookup requires an explicit source key.
- Added Room instrumentation regression sources for atomic multi-source deletion and order repair preserving unknown JSON. Tests have not been executed. The 18+ domain asset was migrated from the pinned commit.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 165｜全局登记 1488

**原始标题：** Restore the pinned JavaScript ThemeConfig projection

- 日期：2026-12-17。
- Migrated the exact `ThemeConfig.getDurConfig(context)` day/night projection used by `JsExtensions`, including the pinned `Config` field set, equality/hash behavior and `toMap()` keys. Restored the eight pinned Material Design fallback color resources used when preferences are absent.
- This closes the JavaScript theme-config read projection only; the broader theme editor/apply lifecycle (custom theme import/export, background image download/cache, activity recreation) is not claimed as migrated.
- Removed unused `SourceVerificationHelp` and `VerificationResult` imports from the current `JsExtensions` interface; its active browser/verification path is through `RhinoSourceHostCapabilities`, whose interactive UI methods remain fail-closed. The pinned verification attempt/result lifecycle is still open and must not be considered complete.
- Added a unit regression source for the exact `Config.toMap()` field names and nullable background path. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 166｜全局登记 1489

**原始标题：** Restore verification attempt/result coordination

- 日期：2026-12-17。
- Migrated the pinned `VerificationResult` variants, `VerificationFlightRegistry`, source/host-scoped flight key normalization, owner/waiter coalescing, retry-on-abandon, failure propagation, timeout, cancellation and lease cleanup.
- Restored `SourceVerificationHelp` attempt lifecycle: unique result keys, waiter thread wakeup, UI close callback attachment, cancellation cleanup, `checkResult`/`setResult`/`getResult`/`clearResult`, and the pinned Response/Refetch behavior.
- Replaced direct Activity launches with an explicit lifecycle-bound `SourceVerificationUiHost` registry. No host is installed yet; browser/captcha requests therefore fail closed with a clear error instead of fabricating an empty response or successful verification. The real WebJsExtensions/BottomWebViewDialog/VerificationCodeActivity UI owner remains open.
- Restored the `JsExtensions` imports and call-site types for `SourceVerificationHelp` and `VerificationResult`.
- Added unit regression sources for coalescing, abandonment/retry, failure propagation, host-key normalization and flight eligibility. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 167｜全局登记 1490

**原始标题：** Migrate pinned RssJsExtensions host bridge

- 日期：2026-12-17。
- Migrated the pinned `RssJsExtensions` implementation into its original package, preserving weak Activity/source ownership, source `put/get` helpers, search/add-book/photo actions, login routing, RSS/search/explore navigation, active reader Book/Chapter selection and AnalyzeRule content/URL APIs.
- This is the RSS/reader host superclass only. `WebJsExtensions` request callback bridge, BottomWebViewDialog, VerificationCodeActivity host installation and browser/captcha end-to-end lifecycle remain open. No UI host is installed by this change; verification remains fail-closed.
- Added source-contract regression coverage for the migrated host API and routing anchors. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 168｜全局登记 1491

**原始标题：** Migrate pinned WebJsExtensions asynchronous WebView bridge

- 日期：2026-12-17。
- Migrated the pinned WebJsExtensions implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a into its original package, retaining its RssJsExtensions inheritance, weak WebView/callback references, navigation coroutine context, config forwarding, asynchronous request dispatch, CacheManager in-memory result handoff, JavaScript success/error callbacks, synchronous JavaScript API wrappers and both complete injection scripts.
- Unified nameJava, nameCache, nameSource and nameBasic with WebViewJavascriptInterfaceNames, the exact registry already used by WebViewPool.release() for interface cleanup. This prevents per-class random bridge names from escaping pooled-WebView cleanup. Added a registry-owned result callback name while retaining the pinned random URL and JS injection structure.
- Added source-contract regression coverage for request dispatch, all async bridge operations, cache callback handoff, injection scripts and pool-name consistency. Tests have not been executed.
- This migrates the bridge implementation only. BackstageWebView still fails closed for rule mode; BottomWebViewDialog installation, VerificationCodeActivity and SourceVerificationUiHost lifecycle remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 169｜全局登记 1492

**原始标题：** Close BottomWebViewDialog dependency inventory before host migration

- 日期：2026-12-17。
- Rechecked the pinned BottomWebViewDialog (1363 lines) and VerificationCodeDialog against the current main tree. Confirmed WebViewPool, PooledWebView, WebJsExtensions and WebCacheManager already exist; WebCacheManager delegates to the existing CacheManager facade, so these are not missing migrations.
- BottomWebViewDialog remains blocked by absent DialogWebViewBinding/layout, OnLineImportActivity, HandleFileContract, NoStackTraceException, HTTP response helpers, selector types, Download, ACache/GSON/serialization helpers and UI extensions. VerificationCodeDialog separately requires BaseDialogFragment, its binding/layout, VerificationCodeViewModel, ImageProvider, PhotoDialog, alert/theme/viewbinding helpers. VerificationCodeActivity requires BaseActivity and ActivityTranslucenceBinding.
- No placeholder or duplicate HTTP/Cookie/WebView owner was introduced. SourceVerificationUiHost remains uninstalled; verification stays fail-closed. No source migration is claimed in this inventory record. Tests, Gradle, CI and APK were not run.



### 第三类专属编号 170｜全局登记 1493

**原始标题：** Migrate pinned generic SelectItem dialog contract

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.lib.dialogs.SelectItem<T>` data class (blob `71a8f613a45a6b57673cbe09d5352637d4cf2ef4`) into the app module. It preserves generic typed values, nullable values, title and title-based toString() behavior; no selector implementation or UI behavior is fabricated.
- Added JVM contract regression source for generic, nullable and structured values. Tests have not been executed.
- This closes only the leaf SelectItem type required by HandleFileContract and BottomWebViewDialog. HandleFileContract still requires HandleFileActivity, IntentData, RealPathUtil, externalFiles and URI/file helpers; BottomWebViewDialog still has additional missing bindings, online-import flow, HTTP/download/UI dependencies. SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK action.



### 第三类专属编号 171｜全局登记 1494

**原始标题：** Migrate pinned IntentData handoff store

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.IntentData` implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9 (upstream blob `9e6bcb360aa0f2cf90a939d4313c9df5649a7df0`). Preserves synchronized keyed/generated-key put, nullable input behavior, typed one-shot get/removal and UUID keys without changing its in-memory ownership semantics.
- Added JVM contract regression source for keyed and generated-key values, one-shot consumption, null handling and replacement. Tests have not been executed.
- Dependency inventory correction: current main already contains `RealPathUtil`, `Context.externalFiles`, URI read/write/stream/PFD helpers and `SelectItem<T>`; these must be reused. `HandleFileContract` remains open because `HandleFileActivity` and its real UI dependencies are not yet migrated. BottomWebViewDialog remains blocked by its remaining UI/layout/import/download dependencies. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 172｜全局登记 1495

**原始标题：** Migrate pinned activity-result contracts

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.utils.ActivityResultContracts.kt` source from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9. Includes the nullable-launch convenience extension, image selection contract with ACTION_GET_CONTENT/PickVisualMedia fallback and request-code/result preservation, plus the generic StartActivityContract.
- This closes the missing image-picker contract dependency used by HandleFileActivity; it does not claim HandleFileActivity or file-picker flow is migrated. The source depends on AndroidX Activity Result APIs already referenced by the pinned Android app; no duplicate picker implementation was added. No dedicated runtime test was executed or added in this source-only migration.
- Next: migrate and close HandleFileActivity's true dependencies in order (permission API, Base/VM activity host, file picker UI/viewmodel, layouts/resources, and upload flow); do not introduce placeholder host classes. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 173｜全局登记 1496

**原始标题：** Migrate pinned permission contracts and registry

- 日期：2026-12-17。
- Migrated the pinned permission API leaf contracts: OnErrorCallback, OnPermissionsDeniedCallback, OnPermissionsGrantedCallback, OnPermissionsResultCallback, OnRequestPermissionsResultCallback, RequestPlugins and Permissions (including exact permission strings, group membership/order and Android R storage-permission selection) from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Added JVM contract regression source for exact permission names and stable group membership/order. Not executed. This is only the permission API/registry layer; Request, RequestManager, PermissionActivity and PermissionsCompat remain unmigrated, so HandleFileActivity is not yet closed.
- No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 174｜全局登记 1497

**原始标题：** Migrate pinned DirectLinkUpload and default rules

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.DirectLinkUpload` implementation (upstream blob `43f488b224f56dfb77d8796e8258997caf90062d`) and `defaultData/directLinkUpload.json` (blob `e18238118b17d9098c44d25b193c6cd1927f17e3`). Reuses existing ACache, GSON, FileUtils, ZipUtils, externalCache, NoStackTraceException, AnalyzeRule and the existing AnalyzeUrl.upload multipart transport; no parallel HTTP owner introduced.
- Added JVM contract source for Rule defaults, compression/expiry fields and summary projection. Not executed. This closes the upload service dependency used by HandleFileViewModel at source level, but does not close file picker/activity host or claim runtime validation.
- No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 175｜全局登记 1498

**原始标题：** Migrate pinned coroutine Activity Result launcher adapter

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.utils.ActivityResult.kt` (blob `06d6dc47a058f1df274c78cb7432f25333e9ad76`). This supplies `AppCompatActivity.registerForActivityResult(contract)` as a suspendable launcher, preserving the upstream continuation/resume, launch-options, unregister and contract access behavior.
- This closes the missing Activity Result await-adapter dependency referenced by `PermissionActivity`; it does not close `PermissionActivity` or the permission runtime. The remaining known blocker is `AlertDialog.applyTint()` and its pinned theme/selector dependencies, which are absent from this main tree. No substitute tint implementation or placeholder was introduced.
- Source-only migration. No runtime test, Gradle, CI, APK, artifact download or server action was performed.



### 第三类专属编号 176｜全局登记 1499

**原始标题：** Migrate pinned theme selector and preference substrate

- 日期：2026-12-17。
- Migrated exact pinned upstream `Selector.kt` (`f9985528f73a4eeceba8606e40e0ec54f1ac709a`), `ThemeStore.kt` (`31024a1992b6ba4956cf4f8dca8fb06fe79702b7`), `ThemeUtils.kt` (`4599942f142380a8dbd44aaf803dae7b87e2f4a1`) and `ThemeStorePrefKeys.kt` (`47161032675db591e4c161efb9f6f826720c435f`).
- These are real prerequisites for upstream `DialogExtensions.applyTint()`: selector state-list construction, persisted theme color access and theme-attribute resolution. Existing `ColorUtils` is reused. This dependency-layer migration does not claim `AlertDialog.applyTint()`, `TintHelper`, context theme extensions, theme resources or PermissionActivity complete.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 177｜全局登记 1500

**原始标题：** Close pinned AlertDialog tint dependency substrate

- 日期：2026-12-17。
- Migrated the exact pinned upstream `TintHelper.kt` (blob `055b048210c3e2684dc06802324b7fa7167cc9f9`) and `DialogExtensions.kt` (blob `7bf4e91ec91febe1607b2dc64107dba75646d91a`), including `AlertDialog.applyTint()`, input-method/layout helpers and dialog system-bar/screen-on helpers.
- Added the exact 20 tint color resource names/values consumed by `TintHelper` in a dedicated resource file, avoiding wholesale import of the upstream colors.xml and duplicate existing app color definitions.
- Added the three required Context theme extensions (`accentColor`, `backgroundColor`, `filletBackground`) reusing pinned `ThemeStore` and existing `dpToPx`. Added the two narrow View tint extensions consumed by DialogExtensions. Since current Badcat `AppConfig` has no upstream `isNightTheme` property, their default uses Android's resolved `uiMode`; this is an explicit host adaptation, not a second theme-state owner.
- This closes the tint/theme source dependency required by PermissionActivity's `AlertDialog.applyTint()`. It does not migrate PermissionActivity, Request/RequestManager/PermissionsCompat, Manifest registration, or claim runtime/build validation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 178｜全局登记 1501

**原始标题：** Migrate pinned permission runtime and activity host

- 日期：2026-12-17。
- Migrated the exact pinned upstream `Request.kt` (`64795f721b7da8a87ab9282b5223cda85990e6d4`), `RequestManager.kt` (`734805556f107f810b81b26a4531f8efaddaa5b2`), `PermissionsCompat.kt` (`c29eb31d778f21d9856f53c080dc2900ff53c3e5`) and `PermissionActivity.kt` (`7b783173beff091adfad7cf2216af0648655b973`). This restores queued permission requests, callback delivery, Android runtime permission requests and the special settings routes for storage management, notifications, battery optimization and overlay access.
- Reused existing `RequestPlugins`, `Permissions`, callback interfaces, `ActivityResult.kt`, `DialogExtensions.applyTint()`, `AppLog`, `toastOnUi`, `Context.startActivity` and `NoStackTraceException`; no duplicate helper/owner was introduced.
- Registered the non-exported `PermissionActivity` in the manifest with the pinned translucent AppCompat DayNight theme. Added the six permission declarations used by the migrated runtime and the four required Chinese UI strings. The theme resource reproduces the pinned upstream Activity.Permission window behavior.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action. This closes the permission runtime/host dependency layer, not the remaining HandleFileActivity/file-picker UI chain; no runtime behavior or build success is claimed.



### 第三类专属编号 179｜全局登记 1502

**原始标题：** Migrate pinned file-flow ViewModel substrate

- 日期：2026-12-17。
- Migrated the pinned `BaseViewModel` (`92edd1bc0209e14db179f8c769f8c93f70906c03`), `HandleFileViewModel` (`6eb110db1c37255299e38b62b3a560e129d82494`) and `FilePickerViewModel` (`d444f49d1a52fa39d2488aad895ff265fe89d1a8`). The two feature ViewModels retain the upstream upload, local DocumentFile/file save, directory listing/filtering, folder creation and LiveData update/error paths.
- The current Badcat tree has no `io.legado.app.App` Application subclass. The BaseViewModel context accessor therefore uses its existing AndroidViewModel Application instance directly (`getApplication<Application>()`), preserving the context owner without inventing/registering a second Application class. It reuses the existing Coroutine wrapper, DirectLinkUpload, DocumentFile, FileUtils, URI/file helpers, NoStackTraceException and toast helper.
- This closes only the ViewModel layer. HandleFileContract/HandleFileActivity/FilePickerDialog remain blocked by the absent BaseActivity/VMBaseActivity, BaseDialogFragment, view-binding layouts, adapter/widget dependencies and their resources; no placeholder host was added. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 180｜全局登记 1503

**原始标题：** Migrate pinned RecyclerView adapter substrate

- 日期：2026-12-17。
- Migrated pinned `RecyclerAdapter` (`f0741c88b330bbb1932124d9389453c69c472250`), `ItemViewHolder` (`da57d462752e79d11a31beda5ca0674f2661a53b`), `ItemAnimation` (`2285c824245787c55e788c61da7f99efe578c644`), `CoroutineExtensions` (`2f6c1400b89d6659891b599775eaa7290ee27d4e`) and the original `FilePickerIcon.java` image-byte asset (`138b2be3e6474b821e01db636dafbaa0e97bf3d5`).
- The adapter retains header/footer handling, typed ViewBinding holders, item click/long-click callbacks, DiffUtil update/version fencing, drag/update pause state, GridLayoutManager span sizing and item animations. Reused the current app Coroutine wrapper and added the missing pinned timeout/cancellation helpers.
- The only source adaptation replaces the absent Splitties Views `onLongClick` extension with Android's equivalent `setOnLongClickListener`, preserving the callback's Boolean consumed result and returning false when the item no longer exists. No extra dependency or parallel adapter was introduced.
- These files close reusable adapter/animation/icon prerequisites for FilePickerDialog; BaseDialogFragment, BaseActivity/VMBaseActivity, FilePickerDialog's generated bindings/layouts, custom widget dependencies and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 181｜全局登记 1504

**原始标题：** Migrate pinned dialog fragment base lifecycle

- 日期：2026-12-17。
- Migrated pinned `BaseDialogFragment` (`59ea92f26028fa1b17e53f3a338e7fac6875796e`) and the exact narrow `View.disableAutoFill()` behavior extracted from pinned `ViewExtensions.kt` (`c2f7169ba4348959925b8725e1a04479e9003eb7`). This restores DialogFragment layout construction, duplicate-show fencing, lifecycle callback ordering, dismiss handling/configuration recreation behavior, coroutine execution helper, live-bus hook and TextInputLayout parent lookup.
- The current Badcat host does not implement Legado's `AppConfig.isEInkMode` or the three E-Ink dialog border resources. That optional branch is explicitly deferred; normal dialog background, soft-keyboard adaptation, autofill exclusion and lifecycle behavior remain. The background lookup passes the actual Fragment context to ThemeStore instead of relying on an uninstalled global app-context owner.
- This closes BaseDialogFragment's normal-use dependency for FilePickerDialog. BaseActivity/VMBaseActivity and FilePickerDialog's generated binding/layout, custom widgets, alert/theme/viewbinding helpers and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 182｜全局登记 1505

**原始标题：** Close BaseDialogFragment view ID resource contract

- 日期：2026-12-17。
- Restored the `io.legado.app.R` import required by the pinned BaseDialogFragment's `R.id.vw_bg` lookup and added the shared `vw_bg` ID resource declaration. The ID is a resource contract only; it does not invent a layout or alter the dialog's normal path.
- Source/resource-only correction. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 183｜全局登记 1506

**原始标题：** Migrate pinned alert DSL and lifecycle-safe ViewBinding delegates

- 日期：2026-12-17。
- Migrated pinned `AlertBuilder` (`e791566303d6328eb5c06358ba4a7af6ae58ed70`), `AndroidAlertBuilder` (`0998ce5d5cc3a8945e0d532748b97bbbafb4caca`), `AndroidDialogs` (`7690a47c32184cb4ae2520397d11b8ab53f3c787`) and the three pinned ViewBinding delegate files (`321181022265ddcdbbd34700f9b82f78c1b52791`, `fb713cd6689625b35636961d3810a7aec9c79404`, `10a23ce3c67da6e0e55a7cf466755fc67d64eb99`).
- This restores the upstream Context/Fragment alert DSL used by FilePickerDialog and the Fragment/Activity binding delegates with lifecycle cleanup. The builder retains standard AlertDialog button/list/callback behavior and uses the already migrated AlertDialog.applyTint path.
- The optional upstream E-Ink alert border branch was omitted because this host has no E-Ink mode setting or matching border resources; normal dialog creation/show/tint behavior remains. Added the missing `yes`/`no` string resource keys required by AlertBuilder. Existing AndroidX AppCompat/Fragment/Core, lifecycle and Material dependencies are reused.
- FilePickerDialog itself is not yet migrated: it still needs the file-picker layouts/bindings, VerticalDivider drawable/color, custom AccentBgTextView/TextInputLayout/AutoCompleteTextView and remaining file chooser menu/icon resources. BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 184｜全局登记 1507

**原始标题：** Migrate pinned file-picker divider and accent action widget

- 日期：2026-12-17。
- Migrated pinned `VerticalDivider` (`2ea450d4c59f639a34e246babd22cf3db040a3a8`), its exact `ic_divider` drawable (`21a88f21ad4b351cec4385fa17d0dabf7fcd9e54`) and `AccentBgTextView` (`4cdc562dc71b3aa453a4ebf6780a15272d5040bb`).
- Added the exact upstream `bg_divider_line` and edit-preview accent color values; `accent` resolves to the pinned Material Design `md_pink_800` value (#AD1457). Added the `AccentBgTextView.radius` styleable contract in a dedicated resource file to avoid replacing unrelated host attributes.
- Reuses existing `Selector`, `ThemeStore`, `ColorUtils`, `dpToPx` and `Context.getCompatColor`; no duplicate conversion/theme implementation added. This closes two concrete FilePickerDialog widget dependencies. The file-picker layouts/bindings, remaining custom text widgets, menu/icon, BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 185｜全局登记 1508

**原始标题：** Migrate pinned file-picker text widgets and theme accessors

- 日期：2026-12-17。
- Migrated pinned `TextInputLayout` (`015e848c35948ebe18848415a99fafaa545a7571`) and `AutoCompleteTextView` (`78fd8884be96b4b4d9f5f918ade714d53b860421`), its dropdown row layout (`2cc6daa2cca855e01e13559085e305dc2789ae92`) and clear icon (`dfa860c0034cc432b72722840a3c11914e6e42db`).
- Added the narrow pinned MaterialValueHelper accessors needed by the already migrated AlertDialog and file-picker widgets: Context accent/primary/dark-theme colors, primary and disabled text colors, rounded dialog background and popup background. The required four Material palette values are pinned upstream values. Existing ThemeStore, ColorUtils, dpToPx, ContextCompat and getCompatColor are reused.
- Added the small View.gone/visible helpers used by AutoCompleteTextView. This closes the custom text-widget dependencies in FilePickerDialog and resolves Context.accentColor/filletBackground references from DialogExtensions. FilePickerDialog itself still has a host mismatch: current AppConfig exposes themeMode but no isNightTheme property; resolve the equivalent pinned theme-state contract before migrating its code. BaseActivity/VMBaseActivity, file-picker layouts/bindings/menu/icon and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 186｜全局登记 1509

**原始标题：** Deduplicate shared dialog theme extensions

- 日期：2026-12-17。
- Reconciled the file-picker theme helper with the already migrated `DialogThemeExtensions.kt`: removed duplicate `Context.accentColor` and `Context.filletBackground` declarations. Those remain owned once by DialogThemeExtensions; FilePickerThemeExtensions now contains only its additional primary/dark/text/popup helpers.
- This is a compile-closure correction to 1508, not a second theme implementation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 187｜全局登记 1510

**原始标题：** Migrate pinned FilePickerDialog and its resource closure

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



### 第三类专属编号 188｜全局登记 1511

**原始标题：** Close FilePickerDialog theme-extension imports

- 日期：2026-12-18。
- Corrected two source-level import omissions in the newly migrated file-picker UI: explicitly import the Context.isNightTheme extension used by FilePickerDialog, and android.graphics.drawable.GradientDrawable used by FilePickerThemeExtensions.
- This is a narrow source-closure repair to 1510; it does not claim HandleFileActivity/HandleFileContract or BaseActivity host closure. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 189｜全局登记 1512

**原始标题：** Migrate BaseActivity locale/theme prerequisites

- 日期：2026-12-18。
- Migrated pinned `AppContextWrapper` (locale selection, system-locale fallback, persisted font scale and configuration-context wrapping), `ConfigurationExtensions` (`sysConfiguration` and night-mode projection), and the pinned `Theme` enum required by BaseActivity.
- Restored the exact upstream popup-menu view class names on the existing AppConst owner; retained its current app-context/Android-ID implementation without replacing it.
- These are leaf prerequisites only. BaseActivity still needs its real theme/background, TitleBar, system-bar, toolbar-menu and window utility dependencies; VMBaseActivity, HandleFileContract/HandleFileActivity, binding/layout and Manifest host remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 190｜全局登记 1513

**原始标题：** Migrate pinned Activity window and system-bar helpers

- 日期：2026-12-18。
- Expanded the existing ActivityExtensions owner with pinned window-size calculation (API 30+ insets-aware, legacy display fallback), fullscreen flags, automatic status/navigation bar colors and icon contrast, keep-screen-on, system-bar toggling and navigation-bar inspection helpers. Retained the existing dialog-fragment helper.
- Added the pinned status-bar scrim color in a dedicated resource file and the View.hideSoftInput() helper used by BaseActivity.finish(); reused existing ColorUtils, getCompatColor and Splitties input-method service.
- The upstream help-document convenience was not copied because this host has no TextDialog implementation; it is not needed by BaseActivity. BaseActivity still awaits TitleBar, ThemeConfig background image, toolbar/menu helpers and theme/system-bar integration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 191｜全局登记 1514

**原始标题：** Restore pinned menu tint and toolbar contrast helpers

- 日期：2026-12-18。
- Replaced the file-picker-only Menu.applyTint helper with the shared pinned menu tint owner: Theme-aware action/overflow icon tinting, SearchView tinting, open-menu icon visibility/tint, menu transaction fencing and long-click action-view helper. Existing FilePickerDialog call sites retain the default one-argument API.
- Added the missing toolbar foreground contrast calculation and transparent-navigation-bar projection to the existing theme extension owner, reusing ThemeStore and the already migrated primary/background color accessors. Used platform white/black constants for the pinned MD white/black values to avoid importing an unrelated palette resource bundle.
- BaseActivity still awaits TitleBar, its popup action host, background-image loading and final host integration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 192｜全局登记 1515

**原始标题：** Migrate pinned Intent JSON handoff extensions

- 日期：2026-12-18。
- Migrated the pinned IntentExtensions owner: JSON extra writing plus typed object/array reads. Reuses the existing `legado-model-runtime` GSON instance and its strict project deserialization helpers; no second serializer or Intent payload store is introduced.
- This is the standalone leaf prerequisite used by HandleFileContract/HandleFileActivity for `otherActions` handoff. The contract/activity pair is still not migrated or claimed closed; HandleFileActivity remains blocked on BaseActivity/VMBaseActivity, ActivityTranslucenceBinding/layout, and the actual host registration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 193｜全局登记 1516

**原始标题：** Migrate pinned Drawable tint utilities

- 日期：2026-12-18。
- Migrated the pinned DrawableUtils implementation and its state-list/single-color tint mutation extensions. This supplies the actual drawable tint primitive consumed by TitleBar and shared menu UI; it does not create a second tint owner.
- TitleBar/PopupAction still require their remaining popup, binding/layout, Context/WindowInsets and theme dependencies. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 194｜全局登记 1517

**原始标题：** Close shared popup and toolbar menu dependency chain

- 日期：2026-12-18。
- Migrated pinned PopupAction and ToolbarOverflowMenuExtensions plus the shared MenuExtensions contract (theme-aware icon tint, SearchView tint, open-menu tint, menu transaction and long-click action view). The shared MenuExtensions replaces the file-picker-only tint extension; FilePickerDialog retains its one-argument call against the new defaulted API.
- Added the actual popup/action view-binding layouts, shape/check drawables, toolbar overflow state ID, popup style/drop-down placement helpers and the missing secondary-disabled text/error color resources. Reuses the existing RecyclerAdapter, SelectItem, Flexbox dependency, ThemeStore, popupBackground and DrawableUtils.
- Corrected the earlier 1514 summary gap: shared MenuExtensions source is now present on main. Added DropDownPosition JVM regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 195｜全局登记 1518

**原始标题：** Correct toolbar overflow menu source placement

- 日期：2026-12-18。
- Corrected the 1517 tree assembly path collision: `ToolbarOverflowMenuExtensions.kt` now contains its own pinned toolbar overflow implementation (custom PopupAction rendering, supported-item fallback, action dispatch and overflow-anchor discovery), rather than a duplicate copy of MenuExtensions.
- `MenuExtensions.kt` remains the shared tint/transaction/long-click API; the file-picker-only tint extension remains removed. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 196｜全局登记 1519

**原始标题：** Migrate pinned TitleBar and its host-facing prerequisites

- 日期：2026-12-18。
- Migrated pinned TitleBar and its light/dark toolbar layouts, full TitleBar styleable contract, toolbar title/overlay styles, navigation/back string and secondary text colors.
- Added the owning AppCompatActivity lookup and WindowInsetsCompat listener helper used by TitleBar. Reused the migrated shared MenuExtensions, ToolbarOverflowMenuExtensions, DrawableUtils, ThemeStore and existing theme color accessors.
- Host adaptations are explicit: the current app has no E-Ink mode, so TitleBar omits the unavailable E-Ink border branch; it has no user elevation preference, so the Material app-bar default is used. No Splitties Views dependency was added; inset padding is applied directly while preserving unaffected edges.
- BaseActivity itself still awaits its background-image provider contract and host lifecycle/VM wiring. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 197｜全局登记 1520

**原始标题：** Migrate BaseActivity and VMBaseActivity runtime host

- 日期：2026-12-18。
- Migrated pinned BaseActivity/VMBaseActivity now that TitleBar, shared toolbar menus, system-bar helpers, theme extensions and ViewBinding infrastructure are available.
- Closed the actual host settings consumed by BaseActivity: theme mode projection, transparent status bar, immersive navigation bar and predictive-back preference. Added the pinned ThemeConfig background-image loader with day/night preference, online-cache path, nine-patch, bounded bitmap decode and optional stack blur; migrated the pinned MD5 helper it uses.
- Enabled Android ViewBinding generation and added the pinned RenderScript replacement toolkit dependency required by the existing BitmapUtils stackBlur implementation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 198｜全局登记 1521

**原始标题：** Migrate HandleFileContract and activity host

- 日期：2026-12-18。
- Migrated pinned HandleFileContract and HandleFileActivity with the actual file/image/document selection, persistable URI grants, permission fallback, app file-picker fallback, manual path/image input and upload/export handoff flows. Reuses existing IntentData, Intent JSON extensions, SelectItem, RealPathUtil, FilePickerDialog/ViewModel, permission runtime, SelectImageContract, alert DSL and URI/file helpers.
- Added ActivityTranslucenceBinding layout and the pinned RotateLoading widget/attrs. The layout uses a FrameLayout equivalent rather than adding an otherwise-unused ConstraintLayout dependency; the translucent overlay and centered loading indicator remain. Added required strings/color and registered the activity as non-exported with the transparent AppCompat theme.
- Added JVM regression source for persistable URI grant filtering/security exceptions; not executed. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 199｜全局登记 1522

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate pinned Android selector extensions

- 日期：2026-12-18。
- Migrated the pinned Context.selector overloads for untitled/titled lists and both CharSequence/generic item callbacks. They delegate to the already migrated AndroidAlertBuilder, preserving the shared alert selection behavior without adding a second dialog implementation.
- This closes the Android selector leaf imported by BottomWebViewDialog; the online-import activity/dialog graph and Download service remain separate open dependencies. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate pinned BottomWebViewDialog layout prerequisite

- 日期：2026-12-18。
- Added the exact pinned dialog_web_view.xml two-layer FrameLayout structure and view IDs consumed by DialogWebViewBinding: web_view_container and custom_web_view. This is a resource prerequisite only; it does not claim the BottomWebViewDialog class or browser lifecycle is migrated.
- Android ViewBinding generation is already enabled by record 1520. The layout uses only platform FrameLayout and adds no new dependency. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 200｜全局登记 1523

**原始标题：** Migrate pinned JsonPath context and typed readers

- 日期：2026-12-18。
- Migrated the pinned JsonExtensions owner: shared SUPPRESS_EXCEPTIONS JsonPath ParseContext and typed String/Boolean/Int/Long readers.
- Added the exact upstream JsonPath 3.0.0 runtime dependency used by import and parsing flows, plus JVM contract regression source for scalar typing and missing-path suppression (not executed). This is a prerequisite for BaseAssociationViewModel/online-import classification, not a claim that online import is closed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 201｜全局登记 1524

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate BottomWebViewDialog UI utility leaves

- 日期：2026-12-18。
- Migrated the pinned Snackbar overloads, main-thread Handler/runOnUI utilities and DialogWebViewBinding layout required by BottomWebViewDialog.
- Added the narrow Context.openUrl string/Uri overload used by the dialog. The host lacks upstream IntentHelp, so this adapter launches ACTION_VIEW directly with NEW_TASK and preserves user-visible error feedback instead of introducing an unimplemented browser-selection abstraction.
- BottomWebViewDialog remains blocked on its OnLineImportActivity/import-dialog graph and DownloadService; no claim that the dialog is complete. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate pinned Snackbar view extensions

- 日期：2026-12-18。
- Migrated the exact pinned `io.legado.app.utils.Snackbars` extension overloads for resource/CharSequence messages, short/long/indefinite durations and action callbacks. Preserved the upstream `@JvmName` ABI and Snackbar return values; uses the already-installed Material Components dependency.
- This closes the `View.longSnackbar(message, actionText, action)` leaf imported by `BottomWebViewDialog`; it does not close the dialog, download service or online-import graph. Source-only; no Gradle, tests, CI, APK, artifact download or server action.



### 第三类专属编号 202｜全局登记 1525

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate download notification and intent-type leaf contracts

- 日期：2026-12-18。
- Migrated pinned IntentType MIME mapping, IntentAction/NotificationId constants and Android 16 promoted-progress notification helpers. Added AppConfig.liveUpdateNotifications using the existing PreferKey default (false), so the helper reads the same persisted toggle expected upstream.
- Added JVM IntentType contract source for representative image/text/APK/unknown extensions (not executed). DownloadService/BaseService and their notification channel/Manifest dependencies remain open; this record does not claim downloading is wired. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Reconcile quick-start after UI utility migration

- 日期：2026-12-18。
- Removed literal escaped-newline artifacts and stale duplicated next-step text from the quick-start file. Its active baseline now reflects the latest 1524 utility migration without changing implementation scope.
- Documentation synchronization only; no code, tests, Gradle, CI or APK changes.



### 第三类专属编号 203｜全局登记 1526

**原始标题：** Migrate permission request runtime and activity

- 日期：2026-12-18。
- Migrated Request, RequestManager, PermissionsCompat.Builder and PermissionActivity, completing the request queue, rationale, grant/deny/error callback dispatch and Android settings routes for runtime, notifications, all-files, battery-optimization and overlay permissions.
- Registered PermissionActivity as non-exported with the pinned translucent AppCompat theme and added the rationale/settings strings used by BaseService and permission callers.
- Host safety correction: PermissionActivity now treats an absent permissions extra as an empty array, required by the TYPE_REQUEST_SETTING path on pre-Marshmallow devices; this avoids the upstream force-unwrapped null crash without changing populated request behavior. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 204｜全局登记 1527

**原始标题：** Migrate BaseService permission-aware lifecycle host

- 日期：2026-12-18。
- Migrated pinned BaseService foreground-service lifecycle, permission preflight (notifications and battery-optimization exemption), coroutine execution helper, foreground-start denial handling and timeout/task-removal shutdown behavior.
- Added the lifecycle-service artifact required by LifecycleService and a JVM PermissionRationaleGate regression source (not executed).
- Host adaptation: this app has no io.legado.app.App Application subclass and does not register upstream LifecycleHelp callbacks. BaseService therefore uses the existing AppLog sink for lifecycle diagnostics and omits the unavailable global activity/service registry hooks; permission and foreground-service behavior remains active. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 205｜全局登记 1528

**原始标题：** Migrate DownloadService and DownloadManager notification flow

- 日期：2026-12-18。
- Migrated pinned DownloadService and Download.start with DownloadManager queueing, progress polling, cancellation, terminal/result notifications, Android 16 promoted-progress support, stable notification IDs and app-update handling.
- Added service start/PendingIntent helpers, FileProvider-backed openFileUri, download icons/strings, file_paths provider metadata, AppConst channel/authority constants, and the non-exported dataSync foreground service Manifest entry/permissions.
- The download notification channel is created lazily by DownloadService before its foreground notification because this host has no io.legado.app.App Application subclass to run the upstream global channel initializer. Added JVM helper regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 206｜全局登记 1529

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate BaseDialogFragment host

- 日期：2026-12-18。
- Migrated pinned BaseDialogFragment lifecycle, show/dismiss re-entry guard, configuration-safe finish-on-dismiss behavior, soft-keyboard adaptation, coroutine execution and TextInputLayout parent lookup.
- Added the shared setBackgroundKeepPadding view helper used by dialog/window UI.
- Host adaptation: no E-Ink mode or E-Ink dialog border assets exist in this app, so the unavailable E-Ink dim/border branch is omitted; standard theme background and keyboard behavior remain. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate read-config import transaction

- 日期：2026-12-18。
- Migrated the pinned ReadConfigImport transaction helper unchanged. It serializes imports on the supplied lock, restores defaults when fewer than five reader presets exist, replaces the first same-name preset or appends a new one, persists before reporting success, and rolls the in-memory list back if default loading or persistence fails.
- Added the pinned JVM regression suite covering empty/default lists, append/replace behavior, existing duplicates, persistence/default-loader rollback, and concurrent failed/successful imports. Test source only; not executed. This is an online-import prerequisite, not a completed import flow. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 207｜全局登记 1530

**原始标题：** Repair BaseDialogFragment lifecycle declaration

- 日期：2026-12-18。
- Corrected the onStart/onCreate boundary in the 1529 source adaptation. The E-Ink branch removal had left the onCreate signature malformed; the method declaration and braces are now restored and rechecked. No runtime validation was run.



### 第三类专属编号 208｜全局登记 1531

**原始标题：** Migrate verification-code/photo UI chain

- 日期：2026-12-18。
- Migrated VerificationCodeDialog/ViewModel/Activity, PhotoDialog, the pinned zoom/rotate PhotoView widget and its Info/RotateGestureDetector helpers, view-binding layouts and verification menu. Registered VerificationCodeActivity as a non-exported transparent host.
- Host adaptation: the full upstream ImageProvider depends on absent reader-global ReadBook/BookCover owners. For this captcha path only, introduced a bounded VerificationImageCache for bitmap handoff between VerificationCodeDialog and PhotoDialog; PhotoDialog handles remote/source-origin images and zoom, but does not claim the full book-image provider contract. PhotoDialog uses AppCompatEditText with theme accent tint because the host does not carry upstream ThemeEditText.
- SourceVerificationUiHostRegistry remains intentionally fail-closed and is not installed until BottomWebViewDialog supplies the real browser/verification host. Added pinned PhotoViewScale regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 209｜全局登记 1532

**原始标题：** Add PhotoView interaction/scale regression source

- 日期：2026-12-18。
- Added the pinned PhotoViewScaleTest regression source covering fit-center upscaling bounds, invalid dimensions and single-tap/double-tap dispatch to the dialog click handler. Source is added but not executed.



### 第三类专属编号 210｜全局登记 1533

**原始标题：** Migrate association import classifier and highlight interchange models

- 分类复核：主要交付为跨类型关联文件 JSON 导入分类与交换模型；高亮模型是其中一种数据类型，不改变第三类主分类。
- 日期：2026-12-18。
- Migrated BaseAssociationViewModel JSON file intake/classification, HighlightStyle and the HighlightRule/HighlightRuleFile interchange model. JSON parsing reuses the migrated JsonPath context and existing URI stream helper; the import classifier preserves the pinned branch ordering and rejects ambiguous pattern/style/replacement objects.
- Added JVM contract source for all recognized import types and ambiguous-shape rejection (not executed). HighlightRule's Room entity is present as an interchange model only; it is not added to the current app database/DAO in this record. OnLineImportActivity and its Import*Dialog graph remain open. No tests, Gradle, CI, APK, artifact download or server action.

### 第三类专属编号 211｜全局登记 1534

**原始标题：** Migrate online import ViewModel onto the shared HTTP response owner

- 日期：2026-12-18。
- Migrated pinned OnLineImportViewModel text, read-config and auto-type-detection flows. Requests use SharedHttpHelperAdapter.newCallResponseHandle() over the existing AnalyzeUrlHttpRuntime SourceRequestClient; the live call/response owner is retained and closed after body consumption. Non-2xx responses surface their HTTP status. The #requestWithoutUA marker is stripped and maps to User-Agent="null" while keeping the shared CookieJar enabled.
- Added a cold-start runtime check: when no AnalyzeUrl client is installed, initialize the normal BadcatReadingEngineFactory runtime; otherwise reuse the already installed client. Added request-marker regression source (not executed). No second OkHttpClient/CookieStore, Gradle, CI, APK, artifact download or server action.
- OnLineImportActivity and the real import-dialog/data-owner graph remain open; this record does not claim the online-import UI is complete.



### 第三类专属编号 212｜全局登记 1535

**原始标题：** Close supported online-import dialog and host dependencies

- 日期：2026-12-18。
- Migrated the real ImportHighlightRuleDialog/ViewModel and ImportThemeDialog/ViewModel. Highlight rules persist through the single HighlightRuleDao; theme presets use ThemeConfig's app-private AtomicFile store with validated color fields and same-name upsert. Both remote flows reuse fetchOnlineImportText over the installed shared HTTP owner.
- Migrated AddToBookshelfDialog against the existing ReadingEngine/source catalog and detail service; it saves the resolved Book through the existing Book DAO and opens the existing SourceBookActivity. No parallel BookSource or bookshelf database was added.
- Added the transparent OnLineImportActivity host and legado/yuedu VIEW registration. It routes book-source and replace-rule imports through the existing FileBookSourceCatalog/FileReplaceRuleCatalog owners, and routes highlight/theme/bookshelf/readConfig imports to the real dialogs/transactions. The dialog layouts use standard AndroidX widgets and retain the app's theme colors; the main Badcat home/search/reader layouts were not changed.
- Unsupported RSS source, HTTP TTS, TXT TOC, dictionary and auto-task import types fail visibly without writing data because their real storage/engine owners are not yet migrated. Highlight-rule persistence is complete, but live reader highlighting/refresh remains unconnected. Theme presets are persisted; this import dialog does not automatically apply a theme.
- Added ThemeConfig import merge regression source; not executed. Existing online-import request regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 213｜全局登记 1536

**原始标题：** Route single-book shelf JSON through the real source resolver

- 日期：2026-12-18。
- Hardened OnLineImportActivity's `bookshelf` classifier route: it reads the supplied local/remote JSON through the shared import path, extracts one `bookUrl`, and hands it to AddToBookshelfDialog for source resolution and Book DAO persistence. Multi-book JSON is rejected visibly before any write because batch-book import has no complete host yet.
- No UI layout change, independent HTTP client, Gradle, CI or APK.



### 第三类专属编号 214｜全局登记 1537

**原始标题：** Align import dialog adapters with the migrated AndroidX layouts

- 日期：2026-12-18。
- Updated ImportHighlightRuleDialog and ImportThemeDialog to use the standard CheckBox listener and View click listeners that match the migrated `item_source_import.xml`; removed the upstream-only ThemeCheckBox/Splitties click extension dependency.
- Static binding review confirms the dialog fields map to the migrated `dialog_recycler_view.xml` and `item_source_import.xml` IDs. No Gradle, CI or APK was run.



### 第三类专属编号 215｜全局登记 1538

**原始标题：** Require explicit confirmation before source/rule catalog writes

- 日期：2026-12-18。
- Online book-source and replace-rule import now read/validate the remote or local payload first, then require an explicit user tap on the confirmation dialog before writing to FileBookSourceCatalog or FileReplaceRuleCatalog. Cancel/back performs no catalog write.
- Existing storage owners and shared HTTP transport remain unchanged. No Gradle, CI or APK was run.



### 第三类专属编号 216｜全局登记 1541

**原始标题：** Migrate RSS source persistence and import host

- 日期：2026-12-18。
- Added the pinned `RssSourceDao` query/group/enable/delete API and registered the already-present, byte-for-byte pinned `RssSource` and `RssArticle` entities plus migrated `RssStar` and `RssReadRecord` in the sole `LegadoCoreDatabase` (schema v7, migration 6→7 with all four pinned RSS tables and source/read-record indexes); exposed the four DAO owners through `appDb`.
- Migrated RSS source JSON/array/`sourceUrls` parsing and existing/newer comparison. `OnLineImportActivity` now resolves nested source URLs through the shared HTTP owner, previews sources in a multi-select confirmation, and writes selected sources transactionally through the RSS DAO. Existing `customOrder` is retained on replacement.
- Boundary: source replacement-rule preview/manual rule selection and import preference controls are not yet migrated; RSS source management/article reading UI and feed-fetch orchestration remain open. Regression source added for parsing, selection and Room/DAO wiring; not executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 217｜全局登记 1542

**原始标题：** Complete RSS source import preferences and bounded replacement

- 日期：2026-12-18。
- Added the pinned import preference facade over the existing `PreferKey` entries: preserve name/group/enabled state, show comments, automatic source replacement, remember group and append/replace group behavior. Added `FileBackedReplaceRuleDao.findEnabledBySourceScope()` using the existing `LegadoReplaceRuleSelector` and sole AtomicFile replacement-rule owner.
- Migrated RSS source-scope matching and sequential source JSON replacement through the existing bounded `LegadoLiteralReplacement` engine. The import options UI now exposes these preferences, retains the user's current multi-selection when options are opened, and keeps existing custom order. Invalid, timed-out or unsupported replacement candidates fail closed; `@js:` source replacement is rejected because the pinned source-import JS context is not present (no fake context added).
- Added regression source for source-scope replacement and fail-closed behavior; not executed. Manual per-rule selection remains open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 218｜全局登记 1543

**原始标题：** Migrate RSS source rule selection and source-import Rhino context

- 日期：2026-12-18。
- Added selectable source-scope replacement rules to RSS import options. The selected rule set is applied in pinned order through `LegadoLiteralReplacement`, while the selected source list is retained when opening/closing the options dialog. The current selection scope is global to the import batch; upstream per-source manual rule selection is not claimed.
- Added a restricted RSS source-import Rhino evaluator using the existing `RhinoScriptEngine` and `LegadoRegexJsExtensions`; bindings match the pinned source-import contract (`result` and `java` only, no book/chapter/Android/network context). Regex and JS evaluation share the rule deadline; cancellation propagates, failed/timed-out candidates cannot be imported.
- Added source-level regression for the JS replacement contract; not executed. RSS management/article reading UI and feed-fetch orchestration remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 219｜全局登记 1544

**原始标题：** Migrate HTTP TTS model, DAO and import persistence

- 日期：2026-12-18。
- Migrated the pinned `HttpTTS` entity and full `HttpTTSDao`; registered the table in the sole `LegadoCoreDatabase` (schema v8, migration 7→8) and exposed `appDb.httpTTSDao`.
- Added object/array parsing, nested URL/URI resolution through the shared HTTP/Cookie request owner (including the existing `#requestWithoutUA` contract), new/update comparison, multi-select confirmation and transactional persistence in `OnLineImportActivity`.
- Added import/parser/selection and Room/DAO contract tests; not executed. Boundary: this migrates HTTP TTS configuration import/storage only; reader read-aloud playback/service/settings UI is not connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 220｜全局登记 1545

**原始标题：** Migrate TXT TOC rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `TxtTocRule` entity, complete `TxtTocRuleDao` and content-aware `hasSameImportContent` comparison; registered `txtTocRules` in the sole `LegadoCoreDatabase` (schema v9, migration 8→9) and exposed `appDb.txtTocRuleDao`.
- Routed the existing `txtRule` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, compare existing rules by full import content, present a multi-select confirmation, and write selected rules transactionally.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates TXT TOC rule configuration import/storage only; the local text-file TOC parser has not yet been connected to the rule DAO. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 221｜全局登记 1546

**原始标题：** Migrate dictionary rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `DictRule` model (including its AnalyzeUrl/AnalyzeRule search and button-click behavior) and complete `DictRuleDao`; registered `dictRules` in the sole `LegadoCoreDatabase` (schema v10, migration 9→10) and exposed `appDb.dictRuleDao`.
- Routed the existing `dictRule` classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs reuse the shared HTTP owner, existing names are compared using the upstream default (not selected automatically), and selected rules are transactionally persisted.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: dictionary configuration can be imported and the model's search methods exist, but the dictionary query UI/flow is not connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 222｜全局登记 1547

**原始标题：** Migrate AutoTaskRule persistence, cron validation and import

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRule` entity and complete `AutoTaskRuleDao`; added the pinned five-field `CronSchedule` parser; registered `auto_task_rules` and its `enable/customOrder` index in the sole `LegadoCoreDatabase` (schema v11, migration 10→11), exposed through `appDb.autoTaskRuleDao`.
- Routed the existing `autoTask` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, cron/name/script validation is applied, imports compare by id/configuration, and transactional upsert preserves local order and run-state fields.
- Added parser/validation/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates task configuration persistence/import only; `AutoTask` execution, scheduler/job service and task-management UI are not connected, so imported tasks are stored but not scheduled or run. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 223｜全局登记 1548

**原始标题：** Migrate pinned AutoTask schedule policy

- 日期：2026-12-18。
- Migrated `AutoTaskSchedulePolicy` and its focused regression tests from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Preserves the five-field CronSchedule next-occurrence semantics, first-run five-minute grace window, disabled/invalid-rule filtering, next-batch scheduling and alternating persisted JobScheduler slots.
- Reuses the existing `CronSchedule` implementation and `AutoTaskRule` Room DAO; no new scheduler, storage or clock owner was introduced. Tests are source-only and have not been executed.
- Boundary: this is the pure scheduling policy only. `AutoTaskRunner`, action protocol, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 224｜全局登记 1549

**原始标题：** Establish the pinned AutoTask BaseSource Rhino execution bridge

- 日期：2026-12-18。
- Added a runtime entry point for the real pinned `BookSource` and `BaseSource.evalJS()`, backed by the same factory-created `RhinoSourceScriptRuntime` used for ordinary source rules. Task execution uses the existing source-keyed `RhinoSourceCacheExtensions`, and the previous process CacheManager backend is restored in `finally`.
- Added a shared process-wide coroutine Mutex around ordinary Rhino evaluation and BaseSource task execution to serialize process-global CacheManager backend switching. Both paths acquire the global gate before the per-source lock. Factory cold-start initialization installs a default backend only when no backend owner exists.
- Added the exact runtime registry seam and focused regression test source for task cache access, backend restoration and cold-start initialization. Tests are source-only and have not been executed.
- Boundary: this is only the execution/cache foundation. AutoTaskRunner, action protocol, complete refreshToc detail/TOC/content dependencies, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 225｜全局登记 1550

**原始标题：** Connect AutoTask rule configuration to the factory-owned Rhino BaseSource runtime

- 日期：2026-12-18。
- Added AutoTaskScriptExecutor, matching pinned AutoTask.buildSource() source identity (auto_task:{id}) and forwarding login URL/UI/check script, header, jsLib, concurrency and cookie-jar settings into the real pinned BookSource.
- Added pinned script wrapper normalization (@js: and complete <js>…</js>) and an execution method that resolves the already factory-registered RhinoSourceScriptRuntime and calls its real BaseSource.evalJS() bridge. No parallel runtime, CookieStore or cache owner is created.
- Added regression sources for source construction and script normalization; not executed.
- Boundary: this is the concrete script-execution seam for the Runner, not the Runner itself. Action protocol, full refreshToc detail/TOC/content execution, JobService/Scheduler/Manifest and preference/UI wiring remain open; imported tasks still do not run end-to-end. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 226｜全局登记 1551

**原始标题：** Restore pinned BookHelp metadata formatting needed by BookInfo

- 日期：2026-12-18。
- Added the exact pinned `BookHelp.formatBookName` and `formatBookAuthor` transformations: `AppPattern.nameRegex` / `authorRegex`, followed by the upstream `trim { it <= ' ' }` behavior. These are shared metadata helpers required by the real `BookInfo.analyzeBookInfo` path, not a CSS-service substitute.
- Added focused metadata-format regression test source; not executed.
- Boundary: this closes only two BookInfo leaf helpers. `BookInfo`, `BookChapterList`, `BookContent`, `WebBook`, `JsSourceBook` and the full AutoTask `refreshToc` path remain unconnected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 227｜全局登记 1552

**原始标题：** Restore pinned StringUtils word-count formatting required by BookInfo

- 日期：2026-12-18。
- Migrated both pinned `StringUtils.wordCountFormat(Int)` and `wordCountFormat(String?)` overloads, including the strict `> 10000` threshold, one-decimal `DecimalFormat("#.#")`, non-numeric passthrough, null/zero/negative handling and upstream numeric parsing behavior.
- Added focused regression test source for integer/string inputs and threshold boundaries; not executed.
- Boundary: this closes a shared BookInfo metadata leaf dependency only. It does not claim BookInfo/WebBook/BookChapterList/BookContent or AutoTask refreshToc execution is connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 228｜全局登记 1553

**原始标题：** Migrate pinned BookInfo metadata extraction

- 日期：2026-12-18。
- Migrated the pinned `BookInfo.analyzeBookInfo` implementation from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, retaining rule initialization, cancellation checkpoints, rename policy, author/name normalization, category/word-count/latest-chapter/intro/cover extraction, TOC URL fallback and web-file download URL validation.
- Closed the host-side dependencies required by this file: added the exact web-file bit predicate, a Debug.log state overload that safely falls back to AppLog while explicitly not claiming the absent source-debug panel, and the missing website-content error resource in default and Chinese resource sets.
- Added focused web-file type regression test source; not executed. The detail extraction itself remains unexecuted because no authorized Gradle/Robolectric validation has been run.
- Boundary: this migrates BookInfo detail parsing only. WebBook request orchestration, BookChapterList, BookContent, JsSourceBook/Engine/Marshaller, and the complete refreshToc chain remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 229｜全局登记 1554

**原始标题：** Migrate pinned BookChapterList TOC parsing and ordering

- 日期：2026-12-18。
- Migrated pinned `BookChapterList.analyzeChapterList` and `updateBookTocInfo` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: source TOC rules, paginated next-TOC requests, concurrent page fetches, reverse markers, volume/VIP/pay/update-time/word-count metadata, title-format JS, cancellation checkpoints, title replacement and preserved chapter metadata.
- Added pinned `TocEmptyException` and exact default/Chinese `chapter_list_empty` resources. Added `Debug.log(sourceUrl, msg, print)` compatibility so upstream's print gate is honored; the absent source-debug callback/state UI remains explicitly out of scope.
- Extracted the pinned source-order/dedup/index operation into a pure helper and added focused regression test source. Test source is not executed.
- Boundary: BookChapterList parser is now present but WebBook request orchestration and its JS-source branch remain open; BookContent, BookList, JsSourceBook/Engine/Marshaller and AutoTask refreshToc are not closed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 230｜全局登记 1555

**原始标题：** Migrate pinned BookContent single/batch chapter execution

- 日期：2026-12-18。
- Migrated pinned `BookContent.analyzeContent`, its paginated-content helper and `analyzeContentBatch` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This includes HTML sanitization/image preservation, next-page traversal and concurrent pages, subtitle/lyric/danmaku extraction, whole-content replacement, title/image metadata extraction, empty-content errors, cancellation checkpoints and batch JS execution with per-chapter save tokens.
- Closed required host dependencies: pinned audio/video/online-text type-bit predicates, `ContentEmptyException`, one-slot batch concurrency admission, and BookHelp's source-aware save overload with version-fenced chapter metadata persistence. BookHelp remains the sole content-cache owner; batch token identity and stale-write protection are retained.
- Added media-type predicate regression test source; not executed.
- Boundary: BookContent parser now exists, but WebBook still does not connect network request orchestration/search/detail/TOC/content into one public flow; BookList and JsSourceBook/Engine/Marshaller remain open. AutoTask refreshToc and its actions/service/scheduler remain unconnected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 231｜全局登记 1556

**原始标题：** Migrate pinned BookList search/explore result parsing

- 日期：2026-12-18。
- Migrated pinned `BookList.analyzeBookList`, detail-page fallback, search/explore field extraction, filter/early-break behavior, URL normalization, field-level failure isolation and URL-based result de-duplication from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Preserved the existing BookInfo detail parser and BookHelp metadata formatters as shared owners. Extracted the exact LinkedHashSet URL de-duplication plus optional reverse ordering into a pure helper and added focused regression test source; not executed.
- Explicit host limitation: the pinned Explore JSON warning is emitted only when a source-debug callback is attached. This host has no Debug callback/UI, so that debug-only warning path is omitted; normal search/explore parsing is retained. No substitute callback is fabricated.
- Boundary: BookList parser is present, but WebBook network orchestration and its JS-source dispatch still need migration; JsSourceBook/Engine/Marshaller and AutoTask refreshToc remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 232｜全局登记 1557

**原始标题：** Migrate pinned JS-source result marshalling and debug formatting

- 日期：2026-12-18。
- Migrated pinned `JsSourceMarshaller` and `JsSourceDebugFormatter` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Search/explore results retain source identity/order and validated type bits; detail merges preserve rename policy, variables and download URL filtering; chapter results resolve relative URLs and receive stable indices. Debug summaries use the existing URL/log sanitizer and remain gated by the existing source-debug state.
- Added focused regression source for malformed/partial result entries, source metadata, type fallback, detail merge/URL normalization, and chapter URL/index behavior. Test source is not executed.
- Boundary: this closes only JS-source result marshalling/summary formatting. `JsSourceEngine`, `JsSourceBook` and `WebBook` orchestration remain open; no end-to-end JS-source execution is claimed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 233｜全局登记 1558

**原始标题：** Correct JS-source marshaller regression expectations

- 日期：2026-12-18。
- Static review caught two fixture expectation errors before validation: pinned search marshalling preserves the supplied `bookUrl` (it does not resolve relative search-result URLs at this layer), and the volume chapter fixture must assert its explicit `isVolume=true` flag. Corrected those assertions; production migration unchanged.
- Regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 234｜全局登记 1559

**原始标题：** Identify blocking upstream runtime dependencies before WebBook integration

- 日期：2026-12-18。
- Dependency-closure review found that pinned `AnalyzeRule.kt` and `BatchContentContext.kt` are absent from current `main`, although migrated `BookInfo`, `BookList`, `BookChapterList` and `BookContent` import/use `AnalyzeRule`; `BookContent` and `JsExtensions` also import/use `BatchContentContext` and `setBatchContext`. The pinned `AnalyzeRule.kt` is a 38 KB service-bearing runtime class, not a small helper.
- This means the recent parser migrations are present as source but their dependency closure is not yet compile-verified. Do not claim those migrations build or pass tests. Do not add marker stubs or `Any?` substitutes.
- WebBook/JS-source integration is gated on migrating the real pinned AnalyzeRule/typed host ABI and its required dependencies, plus the real BatchContentContext contract. This is a prerequisite repair to complete the current third-category chain, not a UI change or a CI authorization.
- Next: close the real missing runtime dependency chain against the pinned SHA, then resume `JsSourceEngine` → `JsSourceBook` → `WebBook`. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 235｜全局登记 1560

**原始标题：** Migrate pinned rule tokenizer and selector parser dependencies

- 日期：2026-12-18。
- Migrated pinned `RuleAnalyzer`, `SourceHtmlParser`, `AnalyzeByXPath`, `AnalyzeByJSoup`, `AnalyzeByJSonPath` and `AnalyzeByRegex` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. These are the real selector/tokenization implementations required by the upcoming full `AnalyzeRule`; no CSS-only or marker substitute was introduced.
- Migrated the pinned `AnalyzeByJSoupDomTest` regression source covering legacy self-closing-link text nodes, nested text-node semantics, DOM identity/non-mutation, chained selection and exclusion-index behavior. Test source is not executed.
- `RuleDataInterface` was compared against the pinned source and is already present in `legado-model-runtime` with matching method/threshold semantics; it was not duplicated.
- Boundary: this closes selector/tokenizer leaf dependencies only. The 38 KB service-bearing `AnalyzeRule`, typed `BatchContentContext`, Rhino/HTTP/WebView host wiring, `JsSourceEngine`, `JsSourceBook` and `WebBook` remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 236｜全局登记 1561

**原始标题：** Migrate typed batch chapter-content context

- 日期：2026-12-18。
- Migrated pinned `BatchContentContext` and its focused regression test source from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. The context resolves chapter object identity and unambiguous URL aliases, rejects ambiguous duplicate-URL callbacks, applies the source's content replacement rules, saves only with the request-start `ContentSaveToken`, tracks saved indexes under a lock, and exposes the missing-chapter fallback set.
- This is a real typed batch contract; no `Any?` placeholder or marker class was introduced. It reuses the existing `BookHelp` cache owner and token API.
- Dependency boundary: the migrated source references the still-pending full `AnalyzeRule` and its `setChapter` / `setCoroutineContext` host extensions. This closes the batch-context source slice, not compilation or end-to-end batch execution. Tests remain unexecuted.
- Next: integrate the full pinned `AnalyzeRule` against the existing shared Rhino runtime rather than constructing a competing script engine; then connect `JsSourceEngine` / `JsSourceBook` / `WebBook`. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 237｜全局登记 1562

**原始标题：** Migrate bounded map helpers required by AnalyzeRule

- 日期：2026-12-18。
- Migrated pinned `MapExtensions.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This supplies the exact bounded `getOrPutLimit` cache behavior imported by the pending full `AnalyzeRule`, plus pinned case-insensitive `HashMap.has/get` helpers. The helper computes but does not retain new entries once the configured map size is reached; existing entries remain reusable.
- Added focused regression source for case-insensitive lookup and cache-cap behavior. Test source is not executed.
- This closes a concrete AnalyzeRule leaf dependency only; AnalyzeRule itself, WebBook and JS-source execution remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 238｜全局登记 1563

**原始标题：** Migrate the pinned AnalyzeRule execution class

- 日期：2026-12-18。
- Migrated the complete 37,489-byte `AnalyzeRule.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including SourceRule parsing/evaluation, XPath/Jsoup/JSONPath/regex dispatch, JS bindings, source shared-scope lookup, bounded per-instance compiled-script cache, AJAX, `reGetBook`, `refreshTocUrl`, and the `setCoroutineContext` / `setChapter` / `setBatchContext` extensions required by the migrated content and batch paths.
- The class retains pinned host ownership: it uses the existing `CookieStore`, `CacheManager`, `SharedJsScope`, `JsExtensions`, `BackstageWebView`, and `AnalyzeUrl`; it does not instantiate another Rhino engine/runtime manager. Pinned `RhinoScriptEngine` compile/eval and fresh per-evaluation scope behavior are preserved.
- Added the pinned `AnalyzeRuleElementsNormalizationTest` source covering JavaScript array normalization. Test source is not executed.
- Remaining compile boundary: `AnalyzeRule` imports `WebBook`, which is still absent; the real `WebBook` / JS-source orchestration chain remains the next closure task. This source migration alone is not a compile or end-to-end pass. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 239｜全局登记 1564

**原始标题：** Connect JS-source execution and unified WebBook flow

- 日期：2026-12-18。
- Migrated pinned `JsSourceEngine`, `JsSourceBook`, `WebBook` and `RuleData` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This connects ordinary-source search/explore, detail, TOC, single/batch content and precise-search orchestration, and dispatches JS sources through their real script functions and result marshaller.
- `WebBook` now reads explore-filter state from the existing `ExploreInfoMapStore` instead of importing the ExploreAdapter UI class; no reader/home/shelf UI was changed.
- JS execution preserves pinned shared `RhinoScriptEngine` APIs and the existing `SharedJsScope`, `CookieStore`, and `CacheManager` owners; it does not construct a second runtime manager or parallel HTTP/cookie/cache store.
- Added the pinned `Book` type-bit mutation helpers required by WebBook/JsSourceBook and extended the media-type regression source to cover add/remove/reset semantics. Existing `Book.isWebFile`, source-type and navigation-policy helpers are reused.
- Added pinned `RuleData` implementation needed by WebBook's discovery rules. Tests are source-only and unexecuted.
- This closes source-level wiring for the search→detail→TOC→content path, but compile/runtime/E2E status remains unverified; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 240｜全局登记 1565

**原始标题：** Restore source-aware WebView rule JavaScript bridge

- 日期：2026-12-18。
- Removed the fail-closed placeholder in `BackstageWebView.getStrResponse()` and restored the pinned rule-mode JavaScript interface lifecycle: `WebCacheManager`, active source, `WebJsExtensions`, shared interface names and the pinned injection prelude.
- The active `BaseSource` is now passed directly from `AnalyzeRule`; the WebView host no longer attempts to look it up through the removed legacy `bookSourceDao`. It applies the pinned `withSourceNavigationContext` wrapper so source navigation restrictions remain scoped to the active rule context.
- Added the pinned `SourceNavigationBridge` adapter and a source-contract regression covering source injection, interface registration, and the JavaScript prelude. Test source is not executed.
- This closes the source-aware `AnalyzeRule.getWebJsResult` host wiring at source level; Android WebView execution/lifecycle remains unverified. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 241｜全局登记 1566

**原始标题：** Route AnalyzeUrl WebView options through the shared WebView host

- 日期：2026-12-18。
- Restored the public pinned \`AnalyzeUrl.initUrl()\` entry point while keeping the existing resolver-based initialization pipeline.
- Removed the explicit unsupported-WebView failure. URL options with \`webView=true\` now dispatch to the existing pooled \`BackstageWebView\`, passing \`webJs ?: jsStr\`, \`sourceRegex\`, source headers/tag, delay and source context. POST requests first use the already installed shared \`SourceRequestClient\`; pinned redirect-before-WebView behavior is retained.
- Ordinary HTTP requests continue through the same installed transport and source limiter; XML declaration and \`bodyJs\` response transformation remain in the non-WebView branch. No second OkHttp client, CookieStore or WebView pool is created.
- Added source-contract coverage for the public init API and WebView dispatch; test source is not executed. Android WebView execution remains unverified. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 242｜全局登记 1567

**原始标题：** Strengthen AnalyzeUrl initialization and WebView contract regressions

- 日期：2026-12-18。
- Added a direct JVM regression source that constructs AnalyzeUrl, calls the restored public `initUrl()` method again, and checks the normalized URL remains stable without issuing a request.
- Corrected Kotlin escaping in the WebView bridge source-contract assertion so the expected literal matches the injected JavaScript prelude without accidentally interpolating test-scope variables.
- Test sources only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 243｜全局登记 1568

**原始标题：** Keep nested java.ajax JS/WebView behind the PoC-3 gate

- 日期：2026-12-18。
- After migrating pinned `AnalyzeRule`, found that its upstream `ajax` and the shared `JsExtensions.ajax/ajaxAll/ajaxTestAll` helpers could call `AnalyzeUrl` and accidentally enable nested URL-js/bodyJs/WebView execution before the PoC-3 gates were approved.
- Added an explicit nested-AJAX call marker. Static URL options continue through the existing shared HTTP transport; URL-js/embedded scripts fail before any request, bodyJs fails after exactly one request, and webView=true fails before transport. No production `sourceAjaxHostCall` callback or nested Rhino evaluator is wired.
- Added request-count regression sources for URL-js, bodyJs and WebView rejection; also corrected missing byte-array/null assertion imports in the shared-transport test and set the static-option case to prove it remains allowed. Tests are not executed.
- Updated the PoC-3 service-contract audit: nested AJAX remains NOT APPROVED until all six deterministic gates are executed and pass. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 244｜全局登记 1569

**原始标题：** Complete nested-AJAX regression test imports

- 日期：2026-12-18。
- Corrected the shared AnalyzeUrl transport test's missing OkHttp `toRequestBody` import used by its multipart fixture. This keeps the newly added static/dynamic nested-AJAX request-count cases alongside the existing upload contract in one compilable test source.
- Test source only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 245｜全局登记 1570

**原始标题：** Reconcile the six PoC-3 gate labels with existing tests

- 日期：2026-12-18。
- Mapped all six deterministic gates to the existing Rhino runtime, AJAX adapter, shared transport, HTTP bridge, request-policy and helper-ABI test sources. The three prose-only test labels are not separate classes; equivalent coverage already exists under the mapped names, so no duplicate test suites were added.
- All mapped tests remain unexecuted. Gate status remains NOT VERIFIED and PoC-3 remains NOT APPROVED; the 1568 static-only nested-AJAX guard does not count as a passed gate.
- Documentation only. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 246｜全局登记 1571

**原始标题：** Add pinned AnalyzeUrl network-option and login-header regressions

- 日期：2026-12-18。
- Migrated the pinned `AnalyzeUrlNetworkOptionsTest` coverage for cookie-domain selection, synthetic source namespaces, timeout/redirect parsing, DNS IP validation/scoping, proxy incompatibility, redirect-before-WebView, bounded client timeouts and interceptor removal. Adapted the private-field assertion to the current `cookieDomain` property name.
- Migrated the pinned `AnalyzeUrlLoginHeaderContractTest` source-site restriction contract. These tests complement the existing URL-option, mutable-header and shared-transport regressions.
- Test sources only; not executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 247｜全局登记 1572

**原始标题：** Migrate AutoTask runner and action protocol onto the shared Rhino/reading owners

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRunner`, `AutoTaskProtocol` and bounded log formatter. Task execution now calls the existing factory-installed `AutoTaskScriptExecutor`/Rhino runtime; it does not create a second Rhino engine, CacheManager backend owner, CookieStore or source runtime.
- Restored pinned action parsing and dispatch for `notify` and `refreshToc`, including Rhino result normalization, cancellation propagation, unknown-action rejection, notification ID/text bounds, chapter-delta detection, cache retry policy, and refreshToc detail/TOC/cache behavior. Replaced the removed legacy `appDb.bookSourceDao` lookup with `SourceHelp.getSource(book.origin)`, which materializes the real BookSource from the existing lossless raw-JSON source catalog. Book/Chapter persistence and content caching continue to use the single existing DAO facade and `BookHelp`.
- Added the pinned `AutoTaskCoreTest` regression source and the required notification vector plus default/Chinese notification strings. No reader/home/shelf UI was changed.
- Static source review only; test source is not executed. No Gradle, CI, APK, artifact download or server action.
- Known remaining refreshToc edge: current `LocalBook.getChapterList()` has no TXT parser dispatch, so local TXT refresh is not closed by this record; do not claim all local formats work. AutoTask JobService/Scheduler/Manifest lifecycle and task-management UI remain unconnected.



### 第三类专属编号 248｜全局登记 1573

**原始标题：** Connect the pinned TXT chapter parser and TOC-rule defaults

- 日期：2026-12-18。
- Migrated the pinned `TextFile` parser and `defaultData/txtTocRule.json`. TXT TOC detection, encoding detection, byte-offset chapter ranges, long-chapter splitting, title replacement JS, per-chapter word counts and content reads now use the real parser rather than the previous content-only byte-range reader.
- Connected `LocalBook.getChapterList/getContent/clear` to the parser and its cache. The parser reads/writes the existing `appDb.txtTocRuleDao`; when the table is empty it imports the pinned default rules asset into that same DAO. Added the local-file modified-time check through the existing `FileDoc` API.
- Added an empty-TOC guard that throws the existing `TocEmptyException` before refreshToc can replace persisted chapters with an empty list. Added a focused source-contract regression.
- Static source review only; tests are not executed. No Gradle, CI, APK, server or UI change.



### 第三类专属编号 249｜全局登记 1574

**原始标题：** Close AutoTask model, dual-slot scheduler and JobService lifecycle

- 日期：2026-12-18。
- Migrated the pinned `AutoTask` persistence/execution facade, dual-slot `AutoTaskScheduler` and `AutoTaskJobService`. The facade retains legacy CacheManager rule migration, stable task configuration export, generated book-update tasks, order merge, run-state updates and scheduler refresh after mutations. The missing `mergeFilteredOrder` dependency was inlined with the same stable filtered-order semantics rather than importing an unrelated collection surface.
- Registered the persisted JobService with `BIND_JOB_SERVICE` and `RECEIVE_BOOT_COMPLETED`; restored the `channel_web` ID and created its notification channel. Added `BadcatApplication` startup bootstrap. A shared mutex ensures the factory-installed Rhino runtime/CacheManager backend exists before legacy task migration or a cold JobService dispatch; the task executor now delegates BaseSource construction to the single `AutoTask.buildSource` implementation.
- Reuses the current ReadingEngineFactory, RhinoSourceScriptRuntime, CookieStore/cache stores, AutoTaskRule DAO and notification resources. No task-management or settings UI was added in this record.
- Added a focused scheduler/Manifest/bootstrap contract test source; existing AutoTask core, schedule-policy and executor regression sources remain present. None have been executed. No Gradle, CI, APK, server or UI action.
- Remaining: task management/edit/debug UI and the `autoTaskService` preference control are not connected; do not claim tasks can yet be enabled/configured through the app UI.



### 第三类专属编号 250｜全局登记 1575

**原始标题：** Route AutoTask imports through the model owner and remove a duplicate resource

- 日期：2026-12-18。
- Changed the existing online AutoTask import flow to call AutoTask.importRules instead of writing auto_task_rules directly. The model owner now performs the merge/upsert transaction and refreshes the scheduler only after the transaction completes; import validation and visible dialog layout are unchanged.
- Removed the duplicate web_service string resource from auto_task_strings.xml. Added a regression assertion that the AutoTask import flow uses the model owner and that resource names in this file are unique. The duplicate existed before 1574; this record closes the resource-build risk rather than attributing it to the scheduler commit.
- Source review only; tests are not executed. No Gradle, CI, APK, server or visual UI change. Automatic execution still depends on the persisted autoTaskService preference, whose visible control and task management/edit/debug screens remain deferred to final UI integration.



### 第三类专属编号 251｜全局登记 1576

**原始标题：** Migrate RSS feed fetching, rule parsing and paginated article content

- 日期：2026-12-18。
- Migrated pinned `Rss`, `RssParserDefault` and `RssParserByRule`. Feed retrieval and article-content requests now use the existing `AnalyzeUrl`/shared request runtime, source-scoped `RssSource`, `RuleData`, `AnalyzeRule` and `StrResponse`; login-check JS, error-response fallback and redirect diagnostics retain pinned behavior.
- Restored default XML item parsing and rule-based article field extraction (title/date/description/image/link), next-feed-page URL resolution, article type metadata, reverse ordering, sequential content-page traversal with visited-URL loop protection, and bounded concurrent multi-page content fetching through the already-present `FlowExtensions.mapAsync`. No new HTTP client, cookie store, parser engine or RSS persistence owner was created.
- Migrated the pinned RSS content-pagination regression source, removing only the upstream debug-UI test rule and editor/help-file assertions that do not exist in this host; added a focused default XML parser fixture. Tests are present but unexecuted.
- RSS source/article management and reading UI remain deferred to Phase 6; no existing Badcat UI was changed. No Gradle, CI, APK, server or workflow action.



### 第三类专属编号 252｜全局登记 1662

**原始标题：** Preserve the real BatchContentContext type across the Rhino host bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1b504f243ebf5f2380e650dd54efd8d17c0221ad`。
- Replaced the Phase-3 Rhino host bridge's erased `Any?` batch-context contract with the existing real `io.legado.app.model.BatchContentContext?` type across `RhinoSourceHostCapabilities`, `RhinoSourceLoginExtensions` and `RhinoSafeSourceJavaExtensions`. The typed value now crosses the complete context-provider chain without casts or marker objects.
- Updated source-contract regressions to construct and return a real BatchContentContext instance. `cacheContent(chapter: Any?, content)` remains intentionally unchanged because the pinned public JS ABI accepts a wrapped chapter object or URL-like identifier; batch cache/save semantics remain Phase 5.
- This closes only the erased batch-context type seam. It does not migrate the complete `BaseSource`/`JsExtensions` ABI, change the current `java`/`source` object identity, or wire a new production batch-context owner into the Rhino host. The existing WebView reader UI and search/detail/TOC/content operation order are unchanged.
- Regression sources are present but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 253｜全局登记 1663

**原始标题：** Apply pinned NativeBaseSource property semantics to the Rhino source bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ea309713fb6afa5c6347f0f52c93fbf5c32b05a3`。
- Ported the pinned `io.legado.app.help.rhino.NativeBaseSource` wrapper and registered its factory for the active `RhinoSafeSourceJavaExtensions` bridge in `RhinoWrapFactory`. Source properties remain readable, ordinary `setX` methods are hidden, arbitrary property writes are ignored, and the special `variable` property still routes through `setVariable`.
- Added a Rhino regression source proving that assigning `java.loginUrl` does not mutate the source context, `java.setLoginUrl` is hidden, and `java.variable` remains writable.
- This closes the BaseSource JavaScript property-access wrapper seam only. It does not claim the custom bridge is now the concrete upstream `BaseSource`/BookSource object, does not close the complete `JsExtensions` ABI or source object identity, and does not change search/detail/TOC/content execution order or the default WebView reader UI.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 254｜全局登记 1664

**原始标题：** Bind one retained pinned BaseSource object to source/sourceApi (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15625614d39f5d9a4fb5545e48bcc8cdb9f78992`。
- `RhinoSourceLoginExtensions` now materializes the actual `io.legado.app.data.entities.BookSource` from the current engine descriptor's retained `rawJson`, validates `getKey() == source.id`, and retains that concrete model while the raw-JSON snapshot is unchanged. A changed snapshot replaces the model; `clearSourceState` already evicts the per-source bridge and therefore releases this retained identity.
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `source` and `sourceApi` to the same context-bound upstream `BaseSource` object. `java.getSource()` returns that same object instead of the custom helper bridge. Missing raw JSON does not fabricate a reduced model: source/sourceApi and getSource remain null, while the existing java helper bridge remains available.
- Replaced the anonymous navigation delegate with named `SourceNavigationBoundBaseSource`; its `getSource()` returns itself and it retains the active navigation context while preserving the pinned navigation suppression callbacks. Registered `NativeBaseSource` wrapping for both concrete BookSource and the navigation-bound proxy, preserving hidden `setX` methods and writable `variable`.
- This closes the retained BaseSource identity seam for `source`/`sourceApi` and `java.getSource()`; it does **not** claim the custom `java` object is already the complete upstream `JsExtensions` implementation or the pure-JS `JsSourceEngine`. Those ABI/lifecycle differences remain open. Search/detail/TOC/content order and the default WebView reader UI are unchanged.
- Added regression sources for snapshot identity reuse/invalidation, navigation-proxy self identity, and runtime source/sourceApi/getSource handoff. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 255｜全局登记 1665

**原始标题：** Preserve typed BatchContentContext on the retained BaseSource view (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88bac8cd47fcb43e70c1f574d25e3bba31e3810c`。
- `SourceNavigationBoundBaseSource` now carries an optional typed `BatchContentContext` provider and overrides `getBatchContext()`; `RhinoSourceLoginExtensions` passes its existing provider into the retained BaseSource view. This preserves the 1662 typed boundary on the real object returned by `source`, `sourceApi`, and `java.getSource()`.
- `withSourceNavigationContext` still returns the original source unchanged for ordinary WebView calls with no suppression marker and no batch provider. The Rhino source session supplies its provider, so its BaseSource view is context-bound even when the current provider returns null.
- Unchanged raw JSON keeps the concrete BookSource model and current binding stable until the navigation context is refreshed; a changed raw snapshot replaces the concrete model. `clearSourceState` remains the eviction boundary.
- This does **not** create a production batch owner or claim Phase 5 cache/save semantics are complete; the provider remains the existing host capability callback and may return null. The next step is to bind `java` to the pinned BaseSource/JsSourceEngine implementation without dropping this typed context or source navigation behavior. Reader UI and feature order are unchanged.
- Added a regression source proving the retained BaseSource view exposes the same typed batch context. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 256｜全局登记 1666

**原始标题：** Bind java to pinned BaseSource/JsSourceEngine with shared source identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1bdecf335db504435d6f3f13d8356963147998de`。
- Ordinary BookSource rules now bind `java`, `source`, and `sourceApi` to the same retained, context-bound upstream BaseSource view. Pure-JS sources bind `java` to the pinned `JsSourceEngine` and bind `source`/`sourceApi` to that same BaseSource view; `JsSourceEngine.getSource()` returns the view.
- `JsSourceEngine` now accepts an optional BaseSource binding and typed batch-context provider. Its function scope uses the shared source binding, propagates its navigation context, and returns its active per-call batch context before falling back to the host provider. Existing two-argument constructors retain their previous defaults.
- The custom `RhinoSafeSourceJavaExtensions` remains an internal host/fallback bridge only when no retained raw-JSON source model is available; it is no longer the normal JS `java` object. The current cookie/cache global variables remain separate host bridges and are the next lifecycle gap.
- Typed `BatchContentContext`, navigation suppression, NativeBaseSource property restrictions, and source snapshot invalidation are preserved. No production batch owner or Phase 5 cache/save semantics are claimed. UI, search/detail/catalog/content order, and the default WebView reader are unchanged.
- Added regression sources for pure-JS engine binding and typed batch-context propagation. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 257｜全局登记 1667

**原始标题：** Bind upstream CookieStore and CacheManager globals in Rhino scopes (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `620d579e07a83ead9c6af7f42dff0d5fa5f8260c`。
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `cache` to the process-global pinned `CacheManager` object after installing the app-owned `RhinoSourceCacheExtensions` backend. The global object identity and overload surface now match BaseSource.evalJS/JsSourceEngine; the backend remains serialized by the existing CacheManager execution lock and backed by the shared app-global stores.
- When the app factory has installed the stable `SharedPreferencesSourceCookieJar` backend, Rhino scopes bind `cookie` to the pinned process-global `CookieStore` object. Direct runtime/test construction without an installed global backend retains the explicit `RhinoSourceCookieExtensions` fallback. The new `isInstalled/currentBackend` accessors are internal lifecycle probes; they do not expand the JS API.
- This restores the full CookieStore helper surface and cross-source registrable-domain cookie semantics without creating a second cookie owner. The cookie jar remains installed by the single factory-owned backend; CacheManager continues to use the app-global key/value and file stores.
- Added a regression source proving the installed CookieStore and CacheManager globals are the objects exposed to JS. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data and reader UI untouched.
- Next: close `jsLib/mainJs/shared scope` lifecycle and source isolation without changing the established source execution order.



### 第三类专属编号 258｜全局登记 1668

**原始标题：** Invalidate source globals across runtime instances (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7971a3a8cbd812f6404b93a856c0abfc1d40de05`。
- Removed the per-`RhinoSourceScriptRuntime` source-identity registry from shared-global cleanup. `clearSourceState(sourceId)` now derives the pinned `BookSource` class identity and MD5 source-key hash directly, then calls `ScriptBindings.removeSharedGlobalStatesBySource`. This matches the process-global `SharedJsScope`/shared-generation ownership and does not depend on which runtime instance originally evaluated the source.
- Added a regression source where runtime A creates and reads a source global, runtime B clears that source, and runtime A must then observe `undefined`. Existing process-wide per-source mutex fencing remains unchanged.
- This closes cross-runtime cleanup visibility only; it does not claim the full jsLib/mainJs lifecycle or source-isolation workstream complete. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. UI and original APK/data untouched.
- Next: audit mainJs execution and nested scope reuse against the pinned `JsSourceEngine`/BaseSource paths, preserving one source identity and the pinned execution order.



### 第三类专属编号 259｜全局登记 1669

**原始标题：** Key CryptoJS shared scope by the retained upstream BookSource identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `950c0df2833f185db687ab687dcd9eea8809540f`。
- The source runtime previously selected its no-jsLib CryptoJS scope before resolving the retained upstream `BookSource`, using the app transport DTO as the identity owner. Pinned `SharedJsScope.getCryptoScope` keys by object identity plus thread, and upstream `BaseSource.evalJS`/`JsSourceEngine` pass the retained upstream source object.
- Scope selection now occurs after `RhinoSourceLoginExtensions` resolves the retained concrete `BookSource`; the shared-scope selector uses that model as the CryptoScope owner, falling back to the transport model only when no pinned model can be materialized. Each invocation still receives a fresh child scope; jsLib and per-source global-state chaining are unchanged.
- Added a focused manager/selector regression source proving two distinct transport snapshots for one retained source reuse the same identity-keyed CryptoJS scope. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. Reader UI and original APK/data untouched.
- Next: verify mainJs runs once per pure-JS invocation and remains absent from AnalyzeUrl/BaseSource helper scopes, including nested login UI calls, then close remaining source scope invalidation boundaries.



### 第三类专属编号 260｜全局登记 1670

**原始标题：** Verify pinned mainJs lifecycle across pure-JS and BaseSource entry points (PHASE 3; REGRESSION SOURCES ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 6df134ea1d37bbf105f732d0ac0a085aa7214bc2。
- Compared pinned JsSourceEngine, BaseSource.evalJS, AnalyzeUrl and login paths against current main. Pure-JS function calls create a fresh scope and execute mainJs once; ordinary BaseSource helper/header and AnalyzeUrl scopes do not auto-run mainJs; Login UI v2 composes the raw mainJs prefix with its render/action call; legacy dynamic login defaults evaluate getLoginJs() and the inline UI script in one scope.
- Added focused regression sources for direct pinned JsSourceEngine fresh-scope behavior, BaseSource evalJS/header isolation, legacy dynamic login defaults using pure-JS mainJs, and Login UI v2 action single execution. Existing coverage already exercises root invocation count, AnalyzeUrl isolation, Login UI v2 render, source-global cleanup, jsLib refresh and remote-library cache invalidation.
- No confirmed production execution-order defect was found, so production runtime code was not changed. The startsWith(mainJs) guard is retained because the Login UI v2 service composes the exact raw mainJs string at the start of its script; changing the execution order would risk duplicate top-level lexical declarations.
- Regression sources NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Existing reader UI and original APK/data remain untouched.
- Next: continue the remaining Phase-3 source snapshot, scope invalidation and concurrency/cancellation boundaries, then resume the real pinned pagination producer. Phase 3 is not complete and no validation gate is claimed.



### 第三类专属编号 261｜全局登记 1671

**原始标题：** Refresh retained Rhino source-bridge callbacks on every invocation (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `69e23bdaaa182af3dc17b800a075c36917e17584`。
- Confirmed `sourceExtensions.computeIfAbsent(source.id)` intentionally retains the source bridge so the concrete pinned BookSource identity and source session survive repeated evaluations. However, the bridge's header, login-default, login-runner, evalJS, Login UI v2/action, refresh and batch-context callbacks were closures created inside the first `evaluateInternal` call. Later calls refreshed the source model and navigation context but left those invocation-local callbacks attached, so a repeated source ID could reuse stale scope/host capabilities.
- Added one immutable, volatile evaluation-callback bundle and replace it on every source invocation while retaining the same source bridge and unchanged raw-JSON BookSource identity. The retained BaseSource view now uses a stable batch-context provider that resolves through the latest callback bundle. Added a regression source that reuses one source ID across calls while changing host capabilities and the dynamic header rule; it asserts the second invocation uses its own host and header callback.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default reader UI and original APK/data remain untouched. This closes callback freshness only; Phase 3 remains open.
- Next: continue the real pinned pagination producer. Keep ChapterProvider review count/key inputs bound to the exact book/source/chapter and request version; thread a complete immutable layout context through the pinned TextChapterLayout/entity/column closure; inject bounded read-only image dimensions; derive offsets only from generated TextPage.chapterPosition. Do not revive the removed unconsumed review-summary shortcut or use empty/DTO columns. Preserve the default WebView UI.



## 待核对边界

- 601–1003：范围级摘要与审计明确提及的单条登记分开统计；未找到具体登记的编号留空。
- 1004–1461：仅收录审计文档明确引用的独立编号；没有逐条证据的编号保持空白，不推断其历史上绝对不存在。
- 1462–1901：任务正文来自 `docs/project-completion-checklist.md`、`03-LEGADO-RUNTIME-INDEX.md`；保留原始标题、任务说明、日期、固定上游/提交基线及源码、测试、CI、验收状态。
- 同号多标题的原始片段完整保留并归入同一主类别，不重复计算全局登记数。



