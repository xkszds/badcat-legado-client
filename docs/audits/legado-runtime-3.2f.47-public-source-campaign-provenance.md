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


## R9 语料安全复核与来源扩展

- 首轮 #5184 逐源复核发现少数描述符在嵌套 URL/请求体/请求头中带有静态设备标识、API key/secret、token 或 Cookie。原预检未覆盖这些转义/嵌套形式；这些描述符不再进入真实网络执行语料。
- 为保持 80 个不同主机的规模，从同一仓库、同一不可变提交 69a7c2300d5f8abbd47eaba21e8f80c36bd30279 的 sources/yiove-novel.json 补充替换描述符；Git blob：93ddf4dce956331b3432591f5343716fcedd74d6。仓库与许可仍为 liufuyou/read、CC BY-SA 4.0，署名与相同方式共享要求不变。
- 重新扫描嵌套对象和字符串值：敏感字段名、URL 查询参数、请求体、Header Cookie/Authorization、静态设备 ID、动态 JS/远程脚本/可执行插值。含此类值的描述符不得被执行；只允许安全静态模板（如 key/page/JSONPath 字段占位符）。
- Explore 语义按固定 Legado：exploreUrl 是分类菜单（JSON ExploreKind[] 或换行/&& 分隔的 title::url），只请求第一个非空且 type=url 的分类 URL；菜单标题、空分类和 button/text/toggle/select 不作为 HTTP URL。
- 报告扩展 Explore 实际尝试/成功/跳过计数，以及脱敏后的 EngineErrorCode/错误信息；不输出完整 URL、Cookie、令牌、设备标识或凭据。
- R9 修正后的语料 SHA-256 与最终 80 源列表将在实现提交后重新计算并登记；本节不提前声称修正后测试已通过。


## 2026-12-06 R9 source-corpus security refresh

- The R9 preflight found four descriptors in the original 80-source campaign with embedded static sensitive values: `fiction.fengduxiaoshuo.com` (token query parameter), `touchlife.cootekservice.com` (token query parameter), `www.20xs.org` (cookie field), and `api.doufu.me` (cookie field). They were removed from the executable campaign rather than having credentials silently rewritten or security checks bypassed.
- Replacements preserve the 80-source / 80-distinct-host count and use unmodified, statically reviewable descriptors from the same immutable `liufuyou/read` repository snapshot (`69a7c2300d5f8abbd47eaba21e8f80c36bd30279`):
  - `熊猫文学（优+）` — `www.dxmwx.org`, from `sources/yck-novel.json` blob `f7923ead448b27b9876aaa19692d6096032497f0`.
  - `天地中文` — `www.tiandizw.com`, from `sources/yck-novel.json` blob `f7923ead448b27b9876aaa19692d6096032497f0`.
  - `蚂蚁阅读（优）` — `www.mayitxt.org`, from `sources/yiove-novel.json` blob `93ddf4dce956331b3432591f5343716fcedd74d6`.
  - `九五书包` — `www.95dushu.net`, from `sources/yiove-novel.json` blob `93ddf4dce956331b3432591f5343716fcedd74d6`.
- Pinned source parsing behavior confirmed from `BookSourceExtensions.exploreKinds()`: JSON arrays are decoded as `ExploreKind`; legacy entries split on `&&` or newlines and then `title::url`. The campaign now requests only the first nonblank `type=url` category for each enabled source, matching the R9 acceptance wording and avoiding a 1,024-request category fan-out. Other menu item types are not sent as URLs.
- Corpus refresh does not execute source JS, alter source rule values, or bypass the sensitive-data preflight. The 80-source campaign remains pending exact-HEAD execution.


- Additional source-rule hygiene: `轻说百科（优++）` (`lnovel.tw`) was removed because its JSON ExploreKind list contains a trailing comma. Pinned Legado `GSON.fromJsonArray<ExploreKind>()` rejects the resulting null list element; it is not a valid static URL category menu. It was replaced by `潇湘书院` (`www.xxsy.net`) from the same immutable `sources/yiove-novel.json` blob `93ddf4dce956331b3432591f5343716fcedd74d6`. Source rules were not rewritten.
