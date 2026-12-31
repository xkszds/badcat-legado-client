# 第五类专属编号 88｜校验 PPRule 正文图片资源 URL，阻断不安全协议（2026-12-31）

- 发现缺口：编号87前，`extractSafeNovelContentHtml()` 已对锚点 href 执行 HTTP(S)/无凭据校验，但图片节点的 `src`、`data-original`、`data-src`、`data-srcset` 未进入同等校验；后续 `HtmlFormatter.formatKeepImgAndSafeAnchors()` 会保留并解析图片地址，可能把 file/ftp/带凭据或活动内容地址交给阅读器图片链。
- 修复：PPRule 小说静态片段现在选择既有优先级图片源（data-original、data-src、data-srcset、src），统一解析为安全绝对 HTTP(S) URL；将所选结果写回 src 并清除备用 URL 属性。允许受限的 PNG/JPEG/GIF/WebP/AVIF Base64 data image（解码后不超过 2 MiB），拒绝 SVG data、无效 Base64、空地址、非 HTTP(S) 与带凭据地址。
- 新增离线回归覆盖：相对 data-original 优先于占位 src 并规范化；有效 PNG data image 保留；javascript/file/ftp/凭据 URL/SVG data/无效 Base64 均 fail-closed。普通 Legado ContentRule 路径、漫画图片提取路径和视频链接路径不变。
- 本编号只改 PPRule evaluator 与对应 integration-contract 测试及本登记/快速入口；不改规则资产、Host 选择、WAP 链、Legado JS 链、workflow。提交后只跟踪一条第一层 `.github/workflows/legado-stage1-tests.yml` push CI；第二层 API28/35 与 Room API35 不启动。待新 SHA 实际验收，不预先宣称通过。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号89。

---

# 第五类专属编号 87｜IPv6/端口边界回归修复及第一层验收通过（2026-12-31）

- 编号87修复提交：`a224324c8f49e33ed886e69dc47324267ed7a8e1`；第一层 Run #646（ID `52972147583`，workflow `legado-stage1-tests.yml`，event=`push`）已完成，结论 `success`，唯一 Job `stage1-tests` 及全部步骤成功。
- 已下载并检查 Run #646 的 JUnit XML：integration-contract 共 86 个 suite、1,340 项测试，0 failures、0 errors、0 skipped；App JVM 共 303 个 suite、1,795 项测试，0 failures、0 errors、0 skipped；合计 3,135 项，全部通过。新增 `hostSelectionAcceptsBracketedIpv6AndRejectsInvalidAuthorityPorts` 在 `BadcatPpRuleCatalogTest` 中实际执行并通过。
- Rhino 固定 artifact 恢复、SHA/blob 校验、extension sources 恢复及 App JVM 完整测试步骤均成功。编号86原提交 Run #645 的编译失败已由编号87修复并在新 SHA 上复验；不把 Run #645 记为成功。
- 本次仅一条第一层 push CI（Run #646）；第二层 API28/35 与 Room API35 未启动，设备验收状态不变。生产 Host 匹配逻辑、PPRule 资产、WAP 链、Legado JS 链均未改动。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号88。

---

# 第五类专属编号 87｜修正 IPv6/端口回归测试编译错误并重新验证（2026-12-31）

- 编号86提交 `944f9cb0e5a1de9be2c1ca81bda3238dc0c519f6` 的第一层 Run #645（`52971549865`）已失败；日志确认失败发生在 `:integration-contract:compileTestKotlin`，三个参数被错误传给 Kotlin 的 `assertEquals`，导致将说明字符串和错误码按 Double 参数重载解析。集成测试本身未执行，App JVM 阶段被跳过，且无测试报告 artifact。
- 修复：非法 URL 断言改为与同文件既有测试一致的两参数形式，直接断言 `EngineErrorCode.INVALID_SOURCE` 与 `Failure.code`。不改生产 Host 解析、不改变预期错误分类，不删除 IPv6/zone ID/端口/scheme 用例。
- 本编号只修复回归测试编译问题并同步登记；不修改 PPRule 资产、生产规则、WAP 链、Legado JS 链或 workflow。新 SHA 应只触发一条第一层 push CI；第二层 API28/35 与 Room API35 不启动。待新 SHA 第一层实际结果，不预先宣称通过。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号88。

---

# 第五类专属编号 86｜补齐 PPRule Host 选择的 IPv6 与端口边界回归（2026-12-31）

- 基线 main：`b907cb87fce480c0d293f0835de736daa3d9ab76`；编号85已记录 Run #644 第一层 3,134 项测试全部通过。
- 审查现有 `BadcatPpRuleCatalogTest` 后发现：已有 IDN、DNS 根点、userinfo、超长 URL、重复 Host 覆盖，但没有直接锁定 bracketed IPv6、IPv6 zone identifier 和非法端口边界的成组回归。
- 新增离线测试：验证 bracketed IPv6 在大小写与合法端口变化下仍按 Host 精确选择；拒绝 IPv6 zone ID、未加方括号的 IPv6 authority、端口 0/65536/空值/非数字、以及非 HTTP(S) scheme。测试只覆盖目录 Host 入口，不改变任何生产解析逻辑。
- 本提交只修改 integration-contract 回归测试与本登记/快速入口；不修改 PPRule 资产、生产规则、WAP 链、Legado JS 链或 workflow。由于路径命中 `.github/workflows/legado-stage1-tests.yml` 的测试触发条件，只应产生一条第一层 push 验证；第二层 API28/35 与 Room API35 不启动。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。新测试须以新 SHA 的第一层实际结果为准，不预先宣称通过。下一编号87。

---

# 第五类专属编号 85｜记录 PPRule Host 归一化修正的第一层验收结果（2026-12-31）

- 基线提交：`469a68391980930faa42e6dcd230249f4a2241eb`；第一层 Run #644（`52969195524`，workflow ID `448736911`，event=`push`）已完成，结论 `success`，Job `stage1-tests` 与全部步骤成功。
- 已下载并检查 Run #644 的 JUnit XML 证据：`integration-contract` 共 86 个 suite、1,339 项测试，0 failures、0 errors、0 skipped；App JVM 共 303 个 suite、1,795 项测试，0 failures、0 errors、0 skipped。固定 Rhino artifact 大小/blob 校验、扩展源码恢复步骤亦成功。
- 因此编号84的唯一失败项已由修正后的测试语义覆盖，并在当前 SHA 上通过完整第一层：唯一归一化 Host 精确命中；同一归一化 Host 的重复记录必须返回 `EngineErrorCode.PARSE`。生产 Host 端口忽略语义及重复项 fail-closed 未改变。
- 本条仅补充已完成 CI 的客观证据，不新增生产代码、不改变总完成清单的设备/API28/API35/第二层验收状态。第二层 API28/35 与 Room API35 未启动；本次仅一个第一层 push run。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号86。

---

- 最新编号84：Run #643 已通过 Robolectric SDK 初始化并加载全部 PPRule assets；App JVM 1,795 项仅余 1 项 Host 覆盖测试失败。失败源于测试把带端口 Host 视为独立匹配键，与生产“忽略端口、归一化重复 Host fail-closed”语义冲突。已调整覆盖测试：唯一归一化 Host 必须精确命中；归一化重复项必须返回 PARSE 歧义错误。未放宽生产规则，待第一层复验。下一编号85。
- 最新编号83：Run #642 的 3,077 项 App JVM 测试中有 5 个 Robolectric 类初始化失败，根因是 app targetSdk 36 高于 Robolectric 4.14.1 的最高 SDK 35；已将 Robolectric 升至支持 SDK36 的稳定版 4.16.1，并新增 `app/src/test/resources/robolectric.properties` 固定 JVM 默认 SDK 35，保留 Android 合并资源/assets 配置与原测试断言。待新 SHA 第一层复验，第二层不启动。下一编号84。
- 最新编号82：Run #641 App JVM 1,795 项中仅3项资产测试失败；确认 app/build.gradle.kts 未启用 Robolectric 所需的 AGP 合并资源。已启用 `testOptions { unitTests.isIncludeAndroidResources = true }`;保留默认 assetDir 与所有资产断言，不设置全局 workingDir；待新 SHA 第一层复验，第二层不启动。下一编号83。
- 最新编号81：Run #640 App JVM 3,134 项中 196 项失败；193 项由编号80强制仓库根目录工作目录导致相对源码路径失效，另3项是显式 Robolectric assetDir 覆盖 Gradle 合并 assets。已撤销全局 workingDir，移除三个资产测试的显式 assetDir，让 Gradle 提供合并资产目录；待新 SHA 第一层验证，第二层不启动。下一编号82。
- 最新编号79：第一层 Run #638（SHA 9a7d72c2）已完成失败；integration-contract、固定 Rhino artifact/source 检查通过，App JVM 执行 1,795 项、4 项失败。失败集中在三项 Robolectric assets 路径仍相对 AndroidManifest 配置错误，以及一条 Canvas reader restore contract 沿用旧变量/调用形式；已改为 manifest 同目录 `assetDir = "assets"`，并把断言限制到真实恢复代码块。仅测试/记录改动，待新 SHA 第一层复验；第二层 API28/35 与 Room API35 不启动。下一编号80。
- 最新编号78：第一层 Run #637 的 8 项 App JVM 失败已逐项修正，形成单一原子提交；Run #638 证明其余 4 项仍未闭合，具体修复见编号79。
- 最新编号77：第一层 Run #636（SHA 18a171dc）已完成，integration-contract、固定 Rhino artifact/source 检查通过；App JVM 实际执行 1,795 项、22 项失败。失败日志逐项归因后，本次修复两处真实生产边界（WAP session/ProcessedBookContent 深层列表快照真正不可变；精确权重 italic @font-face 作为 oblique 最后回退时保留原 Typeface），并校正 assetDir、BitmapFactory Robolectric、ContentProcessor 测试默认参数、Gson JsonReader 取消夹具及书签/高亮/Canvas 无障碍/MathML/Review ID/CSS 回归契约。测试未删除、未降低断言；一次原子提交后只跟踪新 SHA 的第一层。第二层 API28/35 与 Room API35 仍仅手动触发，不更新总完成清单验证结果。下一编号78。
- 最新编号71：第一层 Run #52911486055 中 integration-contract、固定 Rhino artifact/source 检查全部通过；App JVM 阶段暴露 13 条既有 Kotlin 主源码编译错误。逐文件与前一 SHA 比较确认这些文件未被 #70 改动；现已修复 TextView 属性赋值、Canvas Float 参数、Jsoup nullable/实体处理、CSS 变量引用、JS 响应字符串复制、函数可见性、WebDAV 文件名编码及 PPRule formatter URL 类型。下一步按新 SHA 重跑第一层，确认 App 编译和 JVM 单测。两条第二层工作流保持手动触发。下一编号72。
- CI 触发隔离（已修复）：第一层 `.github/workflows/legado-stage1-tests.yml` 保留独立 `push.paths`；第二层两条工作流 `.github/workflows/legado-stage2-reader-tests.yml`（API 28/35）与 `.github/workflows/legado-stage2-room-tests.yml`（Room API 35）均仅保留 `workflow_dispatch`。第一层/第三类代码提交不会自动启动任何第二层验收；需要时必须明确手动启动。
- 最新编号68：第五类第一层 Run #624 / Attempt 2 已实际启动，但 `:integration-contract:compileKotlin` 在 `BadcatPpRuleEvaluator.kt` 的 `ArrayList<Element>` 追加表达式处失败；改为显式 `add()` 保持 Legado XPath 节点顺序与结果不变。修复提交后按精确 SHA 重新跟踪第一层。第二类验收仅手动触发，本轮未启动；未更新总完成清单验证结果。下一编号69。
- CI 触发隔离：第二类阅读器验收 `.github/workflows/legado-stage2-reader-tests.yml` 仅保留 `workflow_dispatch` 手动触发；禁止 push 等自动触发器，避免第一层/第三类提交连带启动第二类 API 28/35 验收。第一层仍由 `.github/workflows/legado-stage1-tests.yml` 自身路径过滤器独立触发。
- 最新编号67：验证审查发现 #65 将 findNewLines 词典参数改为 Set 后，生产 contract 仍错误要求旧 List 签名；已将陈旧正向断言改为禁止 List 签名的负向断言。该真实回归测试修复命中第一层 app/src/test/** 路径，随本次原子 main 提交自动触发第一层验证；等待当前 SHA 的结果。第二层未授权/未启动。下一编号68。
- 最新编号66：段落换行位置的两处 HashSet 去重/排序改为请求 Job 感知 helper，遍历、复制和排序比较期间均可取消；新增升序去重与中途取消单测、生产 contract，NOT RUN。输出位置保持升序且唯一。下一编号67。
- 最新编号65：补齐段落对话识别 Regex 的字符级取消传播；重复词典构建/查询改为 HashSet/LinkedHashSet，避免长章节中的 List.contains 重复线性扫描。新增扫描中途取消单测与生产 contract，NOT RUN。输出语义保持与固定上游一致。提交意外自动触发第一层及两条第二层相关工作流，均待处理；未手动启动验证。下一编号66。
- 最新编号64：将请求 Job 从 ContentProcessor 传入原版段落重排算法，并贯穿字典匹配、引号扫描、段落重建和句末索引 helper；长扫描可响应取消。新增预取消单元与生产 contract 回归源码，NOT RUN。固定上游算法不带 Job，本项不改变段落/随机切分语义。下一编号65。
- 最新编号63：修复重复标题回退匹配遗漏请求 Job 的调用点；首次与第二次 matcher 现在都使用取消感知字符序列，生产 contract 锁定两个调用均传递 parent Job。测试源码 NOT RUN；固定上游 matcher 不含请求 Job，此为应用请求生命周期增强。下一编号64。
- 最新编号62：将请求 Job 贯穿 Legado 同步正文格式化各阶段，修复简繁转换吞取消、无规则路径取消后仍返回、标题匹配/HTML/逐行与段落遍历缺少取消检查，并确保取消优先于超时规则持久化禁用；新增预取消单元与生产 contract 回归源码，NOT RUN。固定上游同步格式化不带请求 Job，本项只增强 Badcat 有 Job 的生产调用。下一编号63。
- 最新编号61：修复 Legado 章节标题与正文 ReplaceRule、去重标题异常边界吞掉 CancellationException；原生阅读请求 Job 已接入同步替换桥接，新增同步 JS/regex 父 Job 取消回归源码，NOT RUN。未运行测试/构建/CI/设备验收；下一编号62。
- 最新编号60：只读 DEX 审计 PC/WAP URL 转换与 Referer 字段调用点。trans2PcList 只发现搜索 helper 调用，trans2WapContent 无静态调用点；PC2WAP 的其他已见调用位于漫画分支；小说 1,425 条规则均未启用 isNotUseReferer。当前小说双链不接入 URL 改写或改变 Referer。未运行测试/构建/CI/设备验收；下一编号61。
# 2026-12-31｜第五类小说 PPRule 当前状态

- 编号59：按原版小说静态 pageRule 证据关闭 WAP Canvas 原版兼容阻塞；小说调用点无 nextPageRule/pageJs/pageJsForSingleHtml 消费者，多响应分页列为未来扩展而非原版兼容门槛。生产链源码复核完成，测试/构建/CI/设备验收未运行；当时下一编号60，现已连续登记至编号66，当前下一编号67。
- 最新编号58：Legado ReplaceRule 正则/JS 超时后禁用规则但保留最后一次成功的章节正文，不再把规则名和异常堆栈写入正文；已补单元测试与生产 contract 回归源码，未运行测试。下一编号59。
- 最新编号57：离线 PPRule Host 与 JS typed 单章/批量最终 URL 规范化均只允许单个 DNS 根点，拒绝连续尾点/内部空标签，避免 `trimEnd('.')` 将畸形域名折叠成有效 Host；回归源码已补，未运行测试。下一编号58。
- 编号56：JS typed raw-HTML 最终 URL 对 ASCII 与 Unicode DNS Host 统一执行离线目录相同的 IDNA STD3、253字符上限和根点归一校验；IPv6 字面量独立处理并拒绝 zone id。新增单章/批量边界回归源码，未运行测试。
- 编号55：JS typed raw-HTML 最终 URL 的 Unicode IDN Host 长度与离线 PPRule 目录保持一致；去掉可选根点后最多253字符，超长域名在 envelope 入口拒绝。回归源码已补，未运行测试。
- 编号54：JS typed raw-HTML 单章/批量最终 URL 支持 Unicode IDN Host；统一转为 IDNA ASCII 后进入 Host PPRule 路由，保留端口/路径校验并传播取消。回归源码已补，未运行测试。
- 编号53：统一 JS typed raw-HTML 单章/批量路径的 Host PPRule → Legado ReplaceRule 顺序；批量 typed saver 不再重复替换，legacy cacheContent(String) 路径保留原替换。回归源码已补，未运行测试。
- 编号52：JS 类型化批量原始 HTML JSON 改为取消感知流式解析，逐项读取章节并在解析第257项前拒绝，避免先构造完整 Gson JsonArray/JsonObject；单章 JSON 也改为 allowlist 流式提取。保留64 MiB envelope、256项、4 MiB单项HTML、16 MiB累计HTML、最终URL约束和旧字符串 ABI。回归源码已补，未执行测试。

- 当前范围：只推进小说净化；漫画和视频暂不接入。两条小说链路保持独立：Badcat 网页搜索/WAP 点击进入后的 Host PPRule 详情、目录、正文处理；Legado 书源链按其自身请求/JS 生命周期处理可验证的原始响应。
- 离线规则资产：原版 `trans.proto` 的 Brotli 资源已入库并由 AssetManager 加载；有界解码、SHA-256 校验和 1,583 个唯一 Host 目录已接入。小说 dataType=0 的详情名/作者、目录 listRule 与正文 contentRule 已接入普通 Legado 原始 HTML 调用点。
- WAP 小说链：已接入 Host 精确匹配、详情/目录静态规则、正文静态 fragment、图片/安全链接/页内锚点到 Canvas 的结构化映射、相邻目录章节原生请求和请求凭据隔离。
- 本次第五类编号18：普通 Legado PPRule 正文保留已验证的安全 HTTP(S) 链接及 id/name 文档锚点；`SourceChapterContentService` 通过 UTF-16 marker 映射穿过 `ContentProcessor` 后恢复 link/document/image anchors，marker 不完整则对应锚点 fail closed。只有 PPRule 命中结果使用 anchor-preserving formatter，普通 Legado formatter 不变；PPRule 片段跳过通用 HTML entity unescape。
- 原版小说语义边界：DEX 证据表明小说 listRule/contentRule 执行当前响应的静态 pageRule；未发现小说 nextPageRule/pageJs/pageJsForSingleHtml 消费者。不要将漫画脚本或未来扩展冒充原版小说兼容。
- JS 书源边界与编号19：旧 `getContent()` 字符串仍不推断为 HTML；新增可选 `getContentResponse()` 类型化协议 `badcat.pprule.raw-html.v1`，必须显式返回 `html` 与最终 HTTP(S) `url`。仅该 opt-in 响应进入小说 Host PPRule，缺 Host/规则/结构或协议字段无效时 fail closed；未实现新函数的旧 JS 书源仍走原 `getContent()`，不重复请求、不绕过 JS 生命周期、登录、Cookie 或缓存 token。
- WAP 小说网页搜索链当前生产接线已复核：小说专用入口 → 四引擎 bundle/受限 bridge → 选中结果目标页面 → Host 详情/静态目录规则 → 目录 allowlist 章节正文 → Canvas；Legado 书源链独立。编号20新增端到端生产接线 contract 源码。真实站点 fixture/设备验收及本次回归源码均 NOT RUN；未执行 Gradle/JUnit/Instrumentation/API28/API35/CI/APK/设备验收。未访问停用服务器或外部网页，未修改原版 APK/DEX/原始数据或 workflow。
- WAP bundle protobuf 字段核对：PPResponse field 7 是 varint `ppRuleVer`，field 8 是 `bookDetailScript`，field 9 是 `jsLibScript`。2,379-byte `secondary-script.js` 属于 field 9；原版 DEX 已确认 TransEngine 将 field 9 交给 Rhino 作为脚本预置，并在漫画 `pageJsForSingleHtml` 路径使用。小说 `transContent` 走独立 XPath/pageRule 路径，没有 field 9 Rhino 调用点；field 9 不注入 WAP WebView，也不接入当前小说链。field 8 未找到生成 protobuf 类以外的业务 getter 调用点，暂不打包/执行。
- 第五类编号21完成字段映射纠错；编号22通过只读 DEX callsite 审计确认 field9 的原版 Rhino/漫画消费者，并确认它不属于小说净化调用链。field8 尚无非生成类消费者。
- 第五类编号23修复 JS 书源可选 `getContentResponse` 缺失时重复执行 `mainJs` 的问题：可选原始 HTML 函数与旧 `getContent` 回退现在在同一 JsSourceEngine scope 执行，避免重复顶层请求/状态副作用；旧字符串不被推断为 HTML，缓存 token/save owner 不变。回归源码 NOT RUN。
- 第五类编号24删除无调用者的旧 `JsSourceBook.getContentAwait()`，消除绕过统一类型化 dispatch/cache-token owner 的第二个 JS 单章正文入口；JS 单章正文唯一经过 `WebBook.getContentAwait()`，LegacyText 与 RawNovelHtml 两种分支保持不变。回归源码 NOT RUN。
- 第五类编号25核对 JS 批量正文边界：pinned `getContentBatch` + `java.cacheContent(chapter, content:String)` 不携带最终 URL/原始响应类型，故批量缓存内容保持 Legado LegacyText，不猜测 HTML、不执行 PPRule；未回存章节回退到单章入口时可使用 `getContentResponse`。批量 PPRule 需要另行设计带章节身份/最终 URL/HTML 的版本化协议，当前明确未闭合。contract 回归源码 NOT RUN。
- 本次未运行 Gradle/JUnit/Robolectric/API28/API35/CI/APK/设备验收，未访问停用服务器或外部网页，未修改原版 APK/DEX/原始数据或 workflow。
- 编号25记录时下一条为26，已由后续编号26完成。

- 第五类编号26已新增 JS 批量 opt-in 原始 HTML 协议 `getContentBatchResponse(chapters, book)` / `badcat.pprule.raw-html-batch.v1`。逐项校验协议、最终 HTTP(S) URL、HTML 上限、整数/唯一章节 index 与 bookUrl，并预检整批章节身份；类型化执行期间禁止混用旧 `cacheContent` 即时写入，并以批次开始时的书籍/书源身份快照防止 JS 修改缓存 owner。先完成整批小说 Host PPRule 安全提取，再在 BatchContentContext token 生命周期内通过专用 typed save 执行原有 ReplaceRule/持久化。新入口与旧 `getContentBatch` 在同一 JS scope 选择，mainJs 不重复执行；协议无效时不回退重跑。旧 ABI 与 LegacyText 语义不变。回归源码 NOT RUN。
- 下一条第五类专属编号：27。

- 编号27修复 JS 类型化批量入口注册缺口：`JsSourceConfig.extract()` 现在允许 `config.maxBatchSize` 与旧 `getContentBatch` 或 Badcat opt-in `getContentBatchResponse` 配对；两者并存时沿用生产 dispatcher 的 typed 优先级。缺少 maxBatchSize 或声明 maxBatchSize 却无批量函数仍 fail closed。测试源码覆盖 legacy/typed/双入口及两种错配拒绝；NOT RUN。
- 下一条第五类专属编号：28。

- 编号28修复 JS 类型化批量入口的预执行隔离：`JsSourceEngine.callContentBatch()` 不再在执行 `mainJs` 前暴露 `BatchContentContext`，避免顶层预执行调用 `java.cacheContent()` 绕过 typed raw-HTML 禁混写模式；选定 typed/legacy 函数后才开放对应批量桥，typed mode 在函数 eval 前启用。保留旧 `getContentBatch/cacheContent(String)` ABI 与 PPRule/token owner；回归源码 NOT RUN。
- 下一条第五类专属编号：29。

- 编号29闭合 JS 类型化批量正文的取消/失败保存边界：整批 PPRule 解析、章节身份/token 及 ReplaceRule 预检完成后，进入无挂起点的同步提交区；取消在提交前生效则零写入，提交中途到达则不留下取消造成的已写前缀。单章保存返回 false 时仅该章保留在 missing 列表，供 LegadoBookContentProcessor 普通单章回退，其余成功章节不重复请求。各章节仍使用原 ContentSaveToken + AtomicFile 独立保存，不宣称多文件事务回滚。回归源码 NOT RUN。
- 下一条第五类专属编号：30。

- 编号30修复 JS 书源缺少 typed/legacy 批量入口时的提前返回：现在统一经过 BatchContentContext.close()/token 释放、协程取消检查，再由 missingChapters() 返回稳定回退副本；不再把 Rhino 可见原始 chapters 直接交给单章回退，也不会吞掉 mainJs 阶段已发生的取消。旧批量 ABI 与单章回退行为不变；回归源码 NOT RUN。
- 下一条第五类专属编号：31。

- 编号31限制 JS 单章/批量类型化原始响应的最终 URL：URI 解析前最多 16 KiB，仅允许未指定端口或 1–65535 端口；超长 URL、端口 0/65536 fail closed。回归源码 NOT RUN。
- 下一条第五类专属编号：32。

- 编号32收紧 JS 单章 raw-HTML envelope 的解析前总长度：在空白扫描与 Gson JSON 对象解析前限制为 32 Mi 字符，批量入口也先执行 64 Mi 长度门禁，防止超大输入先触发全量空白扫描或 JSON 分配；不改变单章/批量协议、旧 Legado ABI、缓存 owner 或 WAP 链。回归源码已补，未运行。
- 下一条第五类专属编号：33。
- 编号33修复 JS 类型化批量响应的单项资源边界：逐项 HTML 在任何二次复制/序列化前执行 4 Mi 上限，批量直接复用共享 URL/HTML 校验入口，移除每项临时 JSON 构建和二次解析；累计字符数改为 Long。保留批量总量/项目数上限与旧 ABI。回归源码已补，未运行。
- 下一条第五类专属编号：34。

- 第五类编号34：JS 书源的类型化单章/批量原始 HTML 响应现在优先直接读取 Rhino 对象的协议字段；对 html、URL、bookUrl、章节数和累计 HTML 长度完成边界校验后才生成 Kotlin 响应模型，不再先把整个对象 JSON.stringify 成大字符串再 GSON 解析。原有显式 JSON 字符串 envelope 仍兼容；旧 getContent()/getContentBatch 字符串 ABI 不变。回归源码已补，未运行。
- 下一条第五类专属编号：35。

- 第五类编号35：JS 类型化批量原始 HTML 的 JSON 字符串与 Rhino 对象解析均在开始解析及逐项处理前检查所属协程取消状态；取消立即传播，不进入后续字段转换。旧批量字符串 ABI、typed PPRule、token/save owner 与失败章节回退不变。回归源码已补，未运行。
- 下一条第五类专属编号：36。

- 第五类编号36：单章 raw-HTML 响应 JSON 与 Rhino 对象解析现在接收请求 CoroutineContext；单章与批量 Gson JSON 解码使用取消感知 Reader 分块检查，长 envelope 空白扫描每4096字符检查取消；单章/批量 Rhino 字段读取和字符串展开也保留取消检查。旧 getContent 字符串 ABI 与 PPRule/cache owner 不变。回归源码已补，未运行。
- 第五类编号37的复核修正（编号38）：固定 HtmlUnit Rhino ConsString 的 charAt()/subSequence() 会先全量 flatten，故单纯按字符分块并不能及时取消。现改为遍历固定 fork 的 left/right rope 字段，叶片 String 每4096字符复制并检查协程；独立限制 rope 节点数为1,000,000，R8 keep 规则保护字段名。真实 ConsString 顶层单章/批量 envelope 与 Scriptable html 字段回归源码已补，包含 regex 返回失败后取消传播与安全 fragment 序列化前后检查，NOT RUN。
- 第五类编号39：小说 PPRule XPath/DOM 提取与安全 fragment 遍历接收调用方 CoroutineContext；CancellationException 不再被转成 EngineResult.PARSE，解析前后、节点/属性/链接遍历边界检查取消。普通 Legado 详情/目录/正文、JS typed 正文、WAP 详情/章节分别传递各自请求上下文。回归源码已补，NOT RUN。
- 第五类编号40：修正 PPRule TransUtils 文本递归漏传 CoroutineContext（原递归调用签名不匹配，存在编译阻塞）；WAP 书籍作者规则补传当前请求上下文，书籍身份与目录完成返回前增加最终取消检查。新增嵌套非段落递归、作者规则中途取消、目录最后一项完成后取消三组回归源码，NOT RUN。
- 第五类编号41：补齐共享 XPath collection adapter 的 CoroutineContext 传递与 CancellationException 显式重抛；PPRule 正文 HTML/目录元素提取均传递所属请求上下文。修复 Legado 书籍作者 PPRule 调用遗漏上下文的问题。新增 XPath 选择完成后取消、目录 XPath 选择取消两项回归源码，NOT RUN。
- 第五类编号42：离线 PPRule 目录预先构建规范化 Host 索引，详情/目录/正文 Host 查询从每次全目录线性扫描改为 O(1)，重复规范化 Host 仍 fail closed；Robolectric 回归逐一验证打包资产全部 1,583 个 Host 均命中自身记录，测试 NOT RUN。
- 第五类编号43：冻结 PPRule 目录公开条目列表快照，防止调用方强转 MutableList 后使公开目录与 Host 索引失同步；新增只读快照回归源码，测试 NOT RUN。
- 第五类编号44：PPRule 目录对外访问改为深拷贝隔离条目级/嵌套规则级未知字段 ByteArray；items 与 selectForUrl 不再泄露内部模型引用，新增字节数组篡改隔离回归源码，测试 NOT RUN。
- 下一条第五类专属编号：45。
