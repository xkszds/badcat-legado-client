# Task 0601–1003 阶段归属核查

> 核查基线：main；项目固定上游为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
> 本文件回答“哪些历史任务没有按六阶段主线顺序执行”，不把历史编号改写成新的开发顺序。

## 结论

历史 Task 编号不是阶段编号。0601–1003 的主体大致遵循阶段主线，但存在少量跨阶段插入、阶段外验证/审计记录，以及明确预先登记的第五阶段任务。当前执行仍以 `AGENTS.md` 的六阶段顺序和 `main` 现状为准。

## 明确的跨阶段/提前登记项

| 历史项 | 实际主题 | 应归属 | 核查结论与处理 |
|---|---|---|---|
| 0801–0802 | OkHttp 重试循环编译修复、503→200 本地 HTTP 重试 | 第二阶段 AnalyzeUrl/HTTP | 插在第一阶段模型与 Room 任务序列中，属于提前混入第二阶段的任务；保留其第二阶段归属，不把它算作第一阶段模型任务。 |
| 4.27.484 | 章节缓存 owner、revision、生命周期 fencing、缓存令牌/持久化 | 第五阶段 | 这是独立历史 Task，不属于当时第三类 0601–1003 的第二阶段连续任务序列。按 AGENTS 规则纳入同一主线总计划，但缓存令牌/持久化实施留第五阶段；历史提交仅作参考，逐项对照 main，不整支合并。 |
| 0946–0947 的 BaseSource 部分 | per-source concurrentRate 已在 AnalyzeUrl gateway 接入；`java.putConcurrent` ABI、batch 预占位、blocking API、`java.ajaxAll` skipRateLimit 与 BaseSource host wiring | 前半第二阶段；宿主 ABI/接线第三阶段 | 这是跨阶段边界任务，不得把 gateway limiter 的完成等同于 BaseSource/Java ABI 完成。 |
| 1000–1001 | `getInputStreamAwait`、HTTP response body 生命周期、取消/关闭、image/InputStream host contract | 第二阶段只做 AnalyzeUrl 边界审计；真实 InputStream/BaseSource/image host 接线属第三阶段 | 审计可提前完成；生产宿主流接口不得计入第二阶段完成，也不得在第二阶段新增伪 streaming API。 |
| 0937–0938 | HTTP 默认请求头、UA sentinel、AppConfig User-Agent 持久化与 Android 设置提供器 | 第二阶段 AnalyzeUrl/HTTP 配置 | 属 AnalyzeUrl 请求语义，不是第六阶段 UI 重建；后续设置 UI 调用不改变其核心归属。 |

## 阶段外的辅助记录（不是独立开发阶段）

以下记录本身不是新的产品功能阶段，不应与六阶段并列，也不能当作阶段验收：

- 0832、0833–0835：Room/迁移 owner、字段/Schema、测试源码数量的静态审计或计数。
- 0834：第一阶段状态与迁移边界复核、文档纠偏。
- 0841：第一阶段整轮静态审查。
- 0843–0844、0846：Stage 1 专用 Actions 验证、失败分析及修复记录。它们是阶段验证/缺陷处理证据，不是新的阶段。0846 的代码修复仍归第一阶段模型/持久化。
- 0975–0976：第二阶段内部的代码收敛/重复投影抽取。它们是第二阶段实现维护，不是新的独立阶段；只保留仍有价值的公共实现，不为历史去重任务另开路径。
- 0954、0944 等被后续记录纠正或 supersede 的结论：属于历史审计修订，不是待实施任务。以 0959、0995–0997 等后续有效结论为准。

## 其余任务的阶段归属

| 历史范围 | 主体内容 | 阶段归属 |
|---|---|---|
| 0601–0800（剔除 0801–0802） | 上游模型、字段默认值、未知字段/raw JSON 无损保留、Room mapper/DAO、事务、导入导出和迁移 | 第一阶段 |
| 0801–0802 | HTTP 重试 transport | 第二阶段（提前插入第一阶段编号区间） |
| 0805–0842 | 模型投影、Room 持久化/完整性、导入导出、迁移及 ReplaceRule codec | 第一阶段 |
| 0850–0945 | SourceRule parser/dispatcher、CSS/XPath/JSONPath/Regex、collection/scalar、AnalyzeUrl URL/HTTP/headers/cookies/proxy/TLS/charset 等 | 第二阶段 |
| 0946–0999 | AnalyzeUrl 限流、SourceRule 语义、HTTP 响应/解压/data URI/编码等；其中 BaseSource host 接线明确延后第三阶段 | 主体第二阶段，按上表保留跨阶段边界 |
| 1000–1001 | 输入流和响应体生命周期边界 | 审计归第二阶段；真实 host 接线第三阶段 |
| 1002–1003 | XML/bodyJs/StrResponse metadata 与 callTime | 第二阶段 |

## 当前执行规则

1. 继续第二阶段 AnalyzeRule/AnalyzeUrl，不因历史 Task 4.27.484 或 1000–1001 的边界审计而跳阶段。
2. Task 4.27.484 的有用行为逐项与当前 main 比较：已覆盖则记录覆盖；部分覆盖只保留缺口；过时/冲突/重复内容丢弃。缓存令牌与持久化实现放第五阶段。
3. 第三阶段只接手真实 Rhino/Java helper/BaseSource/jsLib/mainJs/流式宿主 ABI 与生命周期；第二阶段不提前伪造宿主能力。
4. CI、测试计数、静态审计和文档整理只作为验证/辅助记录，不构成新的产品阶段。不得把测试源码存在视为测试通过。
5. 不因 Task 编号连续就假定属于同一阶段；不回退 main 去匹配历史分支/补丁。

## 证据与限制

- `AGENTS.md`：权威六阶段顺序、Task 4.27.484 与 0973+ 单主线规则、历史 Task 对当前 main 的优先级。
- `docs/LEGADO-CORE-QUICK-START.md`：当前主线为第二阶段；第三类登记 0601–1003；1000/1001 明确把真实流式宿主接线留给第三阶段。
- `03-LEGADO-RUNTIME-INDEX.md`：第三类任务摘要与各编号主题。
- `docs/project-completion-checklist.md`：当前阶段状态、最新 1003 记录及 1000–1002 的边界说明。

本次是阶段归属与顺序核查，不代表重新执行 403 项历史任务，也不代表任何尚未运行的测试/CI 已通过。历史索引存在合并编号、重复主题编号（如 0980、0985）和被后续更正的记录；对这些项目按有效结论归并，不重复计数。
