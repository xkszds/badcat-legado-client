# 第五类专属编号 90｜WAP 目录与正文 XPath 自动发现、双页验证和本地覆盖（2026-12-31）

- 修复编号89的 XPath 字符串模板与导航标记处理；Host 归一化与离线 PPRule 目录保持同一边界：HTTP(S)、拒绝凭据/非法端口、IDN 转 ASCII、仅按 Host 匹配且不把端口纳入键。
- 扩展 DOM 分析器：正文容器候选与详情页目录链接候选分开分析；目录候选排除导航/登录/站内跳转/片段锚点，只接受同 Host 安全章节链接。DOM 节点、文档长度和候选 XPath 执行次数均有上限。
- 新增应用私有已验证规则覆盖层：正文规则须由两个不同章节页验证；目录规则须由两个不同详情页验证。只持久化 XPath、置信度、样本 URL、版本、验证状态和时间，不持久化 DOM/正文 HTML；失效规则可删除并重新学习。
- WAP WebView→Canvas 生产链优先使用原版静态 PPRule；静态目录缺失/未产出章节时才尝试已验证目录覆盖；静态正文规则提取失败时才回退到已验证/新学习正文规则。Legado JS/raw-response 书源链保持独立，不调用此 WAP DOM 学习器。
- 新增 integration-contract 分析器回归源码和 app Robolectric 覆盖层回归源码；按“先完善完再验证”要求，本编号所有测试均 NOT RUN，未派发 CI。编号89既有 Run #648 的 Kotlin 编译问题已纳入修复，需在后续完整功能完成后统一验证。
- 书名沿用静态 `bookNameRule` 或 WAP 导航桥接书名；作者优先静态 `authorRule`，缺失时回退桥接 `author`。独立书名/作者 XPath 规则候选生成尚未实现。真实 Android WebView→Canvas 端到端验收及 API28/API35/Room API35 第二层验收仍未完成。不能标记第五类自动规则生成全量完成。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据；未修改 CI workflow。下一编号91。

# 第五类专属编号 89｜WAP 正文 DOM 候选 XPath 自动发现与多页验证基础（2026-12-31）

- 新增离线 WAP 正文候选发现器：从真实捕获 DOM 中对 article/main/section/div 候选进行正文长度、段落密度、链接文本密度与导航/推荐/广告区域排除评分，生成现有 XPath 规则模型可执行的绝对 XPath 候选。
- 规则只有在同一安全 HTTP(S) Host 的至少两份页面样本上均唯一命中、正文足够且链接密度受限，才可通过候选验证；单页或跨 Host 样本不能通过。
- 这是自动生成规则的离线核心第一步，尚未接入 WebView 自动触发、书名/作者/目录生成、持久化覆盖层或阅读时激活；不得标记完整自动生成闭环。Legado JS 书源链不调用此 WAP DOM 分析器。
- 新增 integration-contract 单元测试，待第一层唯一 push CI 实际验收；第二层 API28/API35 与 Room API35 不启动。未访问停用服务器；未修改原版 APK/DEX/原始数据或 workflow。下一编号90。
