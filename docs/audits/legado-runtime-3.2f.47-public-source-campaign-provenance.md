# Runtime-3.2f.47：大规模公开书源 Android E2E 语料来源与安全筛选

- 日期：2026-12-06
- 任务：`R3-PUBLIC-SOURCE-CAMPAIGN-20261206-001`
- 起始 Badcat HEAD：`67ddda0f8a8cf97ecce7f767c37d8ce6166d457f`
- 固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9a`

## 来源与许可

- 仓库：`liufuyou/read`
- 固定提交：`69a7c2300d5f8abbd47eaba21e8f80c36bd30279`
- 原始文件：`sources/yck-novel.json`
- Git blob：`f7923ead448b27b9876aaa19692d6096032497f0`
- 仓库根目录许可证：Creative Commons Attribution-ShareAlike 4.0 International（CC BY-SA 4.0）。
- 语料署名：幼星羽（liufuyou），来源仓库 `https://github.com/liufuyou/read`。测试资产按 CC BY-SA 4.0 保留署名与相同方式共享说明。

## 筛选结果

- 原始集合：267 条。
- 纳入：80 条启用书源描述符，覆盖 80 个不同 HTTP(S) 主机。
- 每条均具有搜索、详情、目录和正文规则；规则字段和值保留，只规范化 JSON 空白。
- 排除可执行 `<js>`/`@js:`、动态代码/远程执行标记、远程脚本引用、凭据/授权/Cookie 字段或值、显式成人内容名称。
- 每个主机只保留一条；排除用户此前暂停的 `xtangsanshu.com`、`00shu.la`、`bqg.fun`、`jhsssd.com`。
- 不含用户登录信息或用户私有书源；不执行第三方动态 JS。

## 规则形状（重叠计数）

- GET：60；POST：20。
- XPath：1；JSONPath：6；正则：46。
- 搜索分页占位符：15；正文 nextContentUrl：24。
- 规则形状可在同一书源中同时出现，不能相加为总源数。

## 运行语义

语料仅提供测试输入，不代表站点当前可用。Android API 35 仪器测试通过 BadcatReadingEngineFactory 的生产集成引擎逐源执行导入和真实搜索；有配置时也执行发现和第二页搜索；只有搜索得到书籍后才继续详情、目录（含源配置的目录分页）、最多两章正文（含正文 nextContentUrl 分页规则）。每个源按阶段输出脱敏结果和分类，记录描述符 SHA-256、源名称、主机、耗时与失败类型，不输出完整 URL、Cookie 或原始凭据。

网络/站点错误（403/404/429/5xx、DNS、TLS）与解析规则/运行时错误分别记录；书源阶段超时按用户既定口径归类为 `source_rule_or_parser_timeout`，并保留具体阶段和耗时。外部 Python/HTTP 探测不计入 App Runtime E2E。测试要求 80 条全部导入并触发搜索，且至少一条真实源完成搜索→详情→目录→正文；未达到即 CI 失败。

## 明确边界

- 不包含 Legado UI/Reader。
- 不代表 80 条书源全部可用，也不以单次全链路成功宣称完整 Legado 兼容。
- 不执行未经审查的第三方 JS；需要 JS 的源不纳入本轮静态安全语料。
- 原版 Badcat APK 和用户本地数据不参与、不修改。
