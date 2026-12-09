# Legado 核心任务快速入口（每次新会话先读）

> 目的：避免每次加载数万字历史清单。此文件是导航与当前状态快照，不替代证据原文；有冲突时以当前 main 源码、对应审计文档和真实 CI 记录为准。

## 每次必读顺序（控制在小范围）

1. `AGENTS.md`：持久规则与用户授权边界。
2. 本文件：当前任务、阻塞门槛、下一步。
3. `docs/project-completion-checklist.md`：只读本文下方的“快速状态摘要”和最新日期记录；不要默认通读 60KB 历史正文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读总索引的范围、分册映射和最新状态。
5. `03-LEGADO-CI-0601-0800.md`：只读 0690 及其后的相关条目；需要追查具体历史 CI 时，再按编号打开对应条目，不整册加载。
6. 只有处理 PoC-3 / nested ajax 时，才读取 `docs/audits/legado-runtime-poc3-service-contract-map.md` 的 §21.4–§24 和本任务涉及的源码/测试；不要先读整份审计报告。

## 当前项目基线（2026-12-09）

- 仓库：`xkszds/badcat-legado-client`；文档整理后 `main` HEAD 为 `4633f3c4235b05b253eb3fa55ba2afda072cb2d8`；其父提交 `47afb381346abb125c73ffadfb840a6e2cafa3ea` 是本次代码检查基线（本次只改文档）。
- 当前目标：补齐 Legado 核心；优先推进第一层测试与契约，不跳层。
- 当前关键状态：Rhino `evalNested(js, scope)` 已有代码与基础测试源码；代码/测试尚未通过本轮 Gradle 执行验证。
- PoC-3：**NOT APPROVED**。nested `java.ajax` 的生产接线暂不可做，必须先满足下方第一层 gate。
- 六项 deterministic gate：Rhino nested context；nested ajax URL-js/bodyJs 阶段与请求次数；Rhino typed host errors；SourceRequestPolicy parity；Java helper ABI inventory；cancellation cause precedence。逐项以 service-contract-map §21.6 为准。
- Rhino engine 已补充词法绑定读写、跨线程 fail-closed、父协程取消传播三项测试源码；原有同线程/同 Context、外层 gate 恢复、coroutine context 身份、递归计数与上限、globals、外层脚本继续执行测试仍在。所有测试尚未执行。App 层另需证明 nested path 不会二次获取同一 source Mutex。

## 不可越过的边界

- 原版 APK、原版应用数据只读；不覆盖原应用或其数据。
- 优先 GitHub；不把低内存服务器作为主构建环境。
- **未经用户明确授权，不启动/重跑/取消 CI，不修改工作流，不做第二层八大类完整验收，不做大规模真实书源导入/验收，不构建或交付 APK。**
- 当前只允许推进第一层：自写功能契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试、第三类单元测试。
- 先完整规划再一次性提交；不连续试错式提交。提交前检查 diff、文件路径、编号和引用；文档/测试源码存在不等于验证通过。
- 每次结束记录：做了什么、改了哪些文件、验证命令/证据、CI 是否启动（默认否）、遗留阻塞、唯一下一步。不得把“未运行”写成“通过”。

## 当前下一步（唯一主线）

已为 `RhinoNestedEvaluationContextTest` 增加词法绑定、跨线程和取消传播测试源码；下一步审查这些测试及 engine 实现，再逐个完成 §21.6 六项 deterministic tests。先不改 nested ajax 生产 wiring。每完成一个可独立审查的测试切片，更新当前状态记录；只有所有前置测试真实通过后，才重新评审 PoC-3。

## 历史记录如何读取

- 第三类序号当前从 0601 连续登记到 0690；不要重复分配序号。下一序号只在确认新增内容确属第三类且确需登记时使用。
- 纳入序号 ≠ 原始 CI 编号 ≠ Actions Run ID；不得混用。
- 历史条目用于追溯，不是当前状态。判断通过必须看对应 commit SHA、run/job/step 和 artifact；仅有源码或文档不算通过。
- 不需要为每次小任务扫描所有旧 CI；只有当当前失败/接口/测试明确关联某条历史记录时才打开那一条。
