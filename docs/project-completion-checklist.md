# 项目完成情况与剩余工作清单

更新时间：2026-12-02（Legado WebView 与 AnalyzeUrl 兼容增量，UTC+8）

## 项目定位

目标是制作独立安装的坏坏猫 1.5.0.5 增强客户端：尽量保留原版坏坏猫 UI 和操作流程，在独立客户端中接入 Legado 书源/阅读能力，并分别恢复经证据确认的原版净化功能。原 APK 仅作只读基线，不覆盖原应用，不绕过签名、完整性或访问控制。

**当前结论：这是可由 CI 构建的增强原型，不是已完成的原版复刻或可发布成品。**

## 已完成（代码/文档层面）

- [x] Android 工程、独立客户端包结构和 GitHub Actions Debug 构建流程。
- [x] Legado 上游版本固定、部分依赖与许可证记录。
- [x] 书源 JSON 导入/导出和原始字段保留。
- [x] 有边界的 HTTP(S) 请求、重定向校验、URL 模板处理。
- [x] Android 默认书源 HTTP 客户端按书源隔离并持久化 Cookie（应用私有存储；不等于完整 Legado 登录系统）。
- [x] 正文解析后缓存到应用私有磁盘（64 MiB 总上限、12 小时新鲜期，网络失败时可回退到过期缓存）。
- [x] CSS/XPath/JSONPath 混合嵌套组合递归解析；搜索/发现列表支持 JSONPath 根及逐条 JSONPath 字段。
- [x] CSS 书源规则的受限解析子集，搜索、详情、目录、章节内容路径。
- [x] 目录与章节分页、重复 URL/重定向/fragment 循环保护及对应回归测试。
- [x] Legado 替换规则本地目录、JSON 编解码、启用/范围筛选、字面量与受限正则替换。
- [x] 有边界的 Rhino 替换规则执行器；仅支持受限上下文，不等同完整 Legado JS 环境。
- [x] 开发阅读页的章节阅读、进度/书签基础能力与 CSS 自定义方案管理。
- [x] 独立阅读历史页与历史记录持久化；历史记录页长按仅删除阅读历史（不删除书签/收藏）。首页不再显示未经用户要求添加的最近阅读面板。
- [x] 阅读 CSS 多方案、子选择器命名/备注、启停、复制、排序、预览、冲突提示、导入导出和资源上限。
- [x] CSS 选择器、净化器、规则顺序与输出大小的单元测试。
> [历史/已撤销] 曾加入的书源网络自动诊断、VPN/默认网络判断、传输事件记录和自动适配已全部删除；不是当前功能，也不是后续目标。Android 系统负责默认网络及 per-app VPN 路由，客户端不得自行判断 VPN 状态、绕过 VPN、绑定网络或实现网络自动适配。
- [x] 先前基线提交 `e226dd6b559c` 的 CI 曾全部通过：契约测试、受限 Rhino 宿主测试、Android Debug APK 组装和产物上传均成功。Actions：[run #43845483951](https://github.com/xkszds/badcat-legado-client/actions/runs/43845483951)。该产物不是当前分支构建。
- [x] 当前统一开发分支 `fix/favorites-search-ui` 的提交 `106134128b648b57579cfb86431a1aef63b07d2d` 已通过完整 CI：362 项契约测试、受限 Rhino 宿主测试、Android Debug APK 组装及产物上传均成功。Actions：[run #44173422055](https://github.com/xkszds/badcat-legado-client/actions/runs/44173422055)。APK 仅为 Debug 构建，仍需真机验收。

## 尚未完成（主要交付阻塞项）

### P0：必须完成才能称为目标客户端

- [ ] **原版 UI 还原**：逐页重建搜索首页/结果、书籍详情、目录、书架/文件夹、阅读页和设置页；以原 APK 资源和参考截图逐屏比对。首页搜索栏位置设置位于「设置 → 布局」，当前不显示最近阅读面板；整页结构和截图仍未达到原版验收。
- [ ] **完整 Legado 规则运行时**：补齐上游模型和规则实体、AnalyzeRule/AnalyzeUrl、CSS/XPath/JSONPath 等解析、JS 绑定、请求头/Cookie/缓存/代理等宿主环境，以及初始化/持久化依赖。当前 CSS 解析器和 Rhino 都只是有界子集。
- [ ] **端到端适配**：将完整引擎接入原版搜索、详情、目录、阅读和书架 UI，验证来源切换、错误呈现、章节导航和离线/缓存策略。
- [ ] **原版净化功能迁移**：通过方法级证据确认 ADBlockUtils、AdBlockPresenter、AdMark 服务、PPRule 的真实数据结构、调用时机与行为；分别实现 WebView/页面广告过滤、AdMark、目录/分页/视频规则。现有 Legado 正文替换不能代替这些功能。
- [ ] **真机验收**：在目标 Android 设备安装独立包，完成导入书源、搜索、详情、目录翻页、章节分页、阅读、CSS、书签、进度、异常/断网、净化开关等回归测试；截图核对 UI。
- [ ] **系统网络下的端到端验收**：验证书源搜索→详情→目录→正文及正常重定向。网络选择和 VPN/per-app routing 完全遵循 Android 系统设置；可在系统 VPN 正常开启时做普通流程回归，但不得增加 VPN 状态检测、专用网络诊断、VPN 绕过、网络绑定或自动适配代码。
- [ ] **发布包**：完成包名/版本/权限/崩溃检查、正式签名流程、可复现 Release 构建和安装升级验证。当前产物是 Debug APK。

### P1：分发前必须完成

- [ ] **GPL-3.0 对应源码交付**：将 CI 下载的上游 Rhino JAR/扩展源码及修改记录纳入可复现的源码交付方案，提供构建脚本、许可证、版权和修改声明。
- [ ] **第三方资产与许可证审查**：核对图标、字体、图片、依赖库和原版资源使用边界。
- [ ] **安全与稳定性验收**：审计 JS 沙箱逃逸面、资源上限、网络重定向、文件导入、WebView、存储迁移和异常恢复。

## 重要差距说明

- CI 通过只说明自动化测试和 Debug APK 打包成功，不代表 APK 已在手机安装运行。
- 已有书源导入不代表所有 Legado 书源都能运行。
- 已有 CSS 阅读自定义仅针对客户端生成的阅读 DOM，不是任意网站原始页面 DOM。
- 已有 Legado 替换规则不代表坏坏猫原有广告净化、AdMark、PPRule 已移植。
- 已有书签/进度为开发阅读器基础能力，不代表原版阅读体验和完整数据模型。
- 原 APK 必须保持只读；新客户端使用独立包身份，不覆盖原应用或其数据。

## 建议执行顺序

1. 先完成原版 UI 逐页清单与资源/截图基线，搭出原版导航和页面骨架。
2. 同时按 Legado 上游固定版本逐层补齐规则运行时，优先完成可测试的搜索→详情→目录→章节完整纵向切片。
3. 用方法级证据恢复坏坏猫净化，不把字符串猜测当实现规格。
4. 接入 UI，做自动化截图/流程测试和真机回归。
5. 最后处理 GPL 对应源码、依赖许可证、正式签名和 Release 交付。


## Latest batch status (2026-11-16)

- Working branch: `fix/favorites-search-ui`; latest inspected head: `05e3a0238e077f011cfa5a7486078038f49d6f9a`.
- Pull request: [#2](https://github.com/xkszds/badcat-legado-client/pull/2), still open and mergeable at the last inspection.
- New code in this batch includes recursive mixed CSS/XPath/JSONPath scalar rules, JSONPath collection extraction for search/TOC, per-item JSONPath search fields, and explicit `@js:` marker disambiguation.
- Latest current-head CI run failed. Workflow log retrieval was unavailable in the latest attempt; do not infer that current-head tests or APK assembly passed.
- The full second category remains incomplete: full upstream AnalyzeRule/AnalyzeUrl semantics and JS host bindings, login/session helpers, source corpus compatibility, original UI integration, purification migration, device acceptance and release signing are still open gates.


## 2026-11-17 current batch update

- Working branch: `fix/favorites-search-ui`.
- Home layout settings now use three positions (8/24/40dp); MainActivity re-reads the saved position on return and applies the margin to the live search-bar view. Device verification is still required.
- The dedicated search page aligns the back control and search bar to the same 48dp row. Initial state shows search history only; source chips (without a separate “全部” chip) and pagination are hidden until an actual search is submitted.
- The home screen no longer adds a recent-reading panel that the user did not request.
- Bottom navigation uses a shared 24dp custom line-icon family and tap ripple/scale feedback. Personal-page feature icons use the same custom family; duplicate正文替换 entry, favorite count and avatar-top “我的” label are removed.
- Favorites overflow is a larger horizontal three-dot action.
- Legado runtime increment in progress: upstream `@@` forced-default CSS mode is now dispatched explicitly and covered by scalar and collection tests. This is not full AnalyzeRule compatibility.
- Badcat purification increment in progress: AdMark matching now rejects non-HTTP(S) schemes while preserving the verified exact-host + integer-array URL regex behavior; regression tests cover scheme and host boundaries. Original `markRules` DOM deletion semantics remain unimplemented because their exact contract is not recovered.
- The remaining parallel tracks are: complete more upstream AnalyzeRule/AnalyzeUrl semantics; recover and implement AdMark DOM deletion only from verified method-level evidence; continue PPRule/page-video runtime; and finish original UI/device parity, source corpus and release gates.
- The latest fully verified UI-only build was commit `1cdf5604380038b275e49f8b85a6a35f6391a20e`, Actions run [#44076883907](https://github.com/xkszds/badcat-legado-client/actions/runs/44076883907). Later parallel commits are not yet covered by that run; wait for a fresh build of the current HEAD before distributing another APK.


## 2026-11-17 parallel category work

- Legado: `@@` forced-default JSoup mode is dispatched; default-mode `@` chained selector stages, legacy `children/class/tag/id/text` heads and bounded numeric index suffixes are supported by the selector adapter. Contract tests cover chained and scalar forms. Remaining upstream AnalyzeRule gaps remain substantial.
- Badcat AdMark: the original APK/DEX ZIP were re-materialized read-only and their hashes verified. DEX method inspection confirms the `adMark` bridge handler, confirmation flow, one-item JSON payload sent to `onDeleteAd`, and `getInfoFromJS` callback for the page URL-pattern list. The client models/tests that payload and now imports both the original nested `markItems/ruleItems` JSON subset and the previous flat export; export uses the original nested shape. Server `adBlockJsInject` is intentionally not auto-installed. The client still does not call the page callback or remove DOM nodes.
- AdMark URL matching is restricted to HTTP(S), with exact host matching and the confirmed integer-array-to-regex `find()` semantics. `markRules` remains opaque until the page-side deletion contract is recovered.
- PPRule remains a separate pending track: DEX consumers now confirm the novel/comic/video dispatch paths, regex/XPath extraction, comic image URL fallback, and video path/episode selectors. The wire-compatible decoder and complete execution semantics remain unimplemented; see `docs/badcat-pp-rule-runtime-evidence.md`.
- These parallel changes are committed on `fix/favorites-search-ui`; they still require a fresh CI run against the current branch HEAD and, later, device-level validation.


## 2026-11-17 all-category parallel batch

- The shared main and fix/favorites-search-ui line is anchored at the unified CI-tested baseline; the active development branch now advances all workstreams together rather than waiting for one category to finish.
- Home/favorites/search UI: removed the two requested home shortcuts (排行榜、今日抽奖), retained the earn-cash shortcut, and kept the explicit-source-status cover badge in search results and favorites. Badge priority is 完结 → 连载 → 更新; missing/unrecognized source metadata produces no badge.
- Reader CSS: added regression coverage that rejects script-like declaration values and at-rules while retaining safe declarations.
- Legado rule runtime: added regression coverage for selector attribute values containing && and ||; this is a guard against incorrectly splitting quoted CSS attribute content, not a claim of full AnalyzeRule support.
- Badcat PPRule: added a bounded href/title extraction helper for the verified XPath/regex video element subset. It resolves relative HTTP(S) targets, deduplicates by URL and rejects unsafe schemes/blank labels. The caller supplies the specific rule; original video path/episode grouping and JavaScript semantics remain unimplemented.
- Badcat AdMark: the verified data codec, URL filtering and WebView injection preference path remain active; DOM deletion/long-press marking are still blocked on recovering the exact original callback semantics. No guessed DOM script was added.
- Validation gate: run the complete contract tests, bounded Rhino host tests and Android Debug APK assembly on the newest commit before calling this batch green. CI success does not replace Android device acceptance.


## 2026-11-17 parallel continuation (PPRule safety + UI/reader/Legado tracks)

- PPRule video href extraction now resolves links through URI resolution and accepts only absolute HTTP/HTTPS targets with a host and without embedded user credentials. Protocol-relative links are supported; malformed scheme-relative values and credential-bearing URLs are rejected.
- Added regression tests for malformed HTTP URI forms, credential-bearing links, protocol-relative links and duplicate resolved episode URLs.
- The existing novel-cover status badge is wired into both search results and favorites, and the favorite JSON model persists the source status; labels are based on explicit source metadata only (完结 > 连载 > 更新).
- The active branch continues to carry CSS safety regressions, quoted selector-operator regressions and bounded PPRule video extraction from the previous parallel batch. AdMark DOM deletion remains deliberately unimplemented until exact original semantics are recovered.
- The latest main-line build is still being checked independently; the next branch CI run must validate this new PPRule hardening before it is treated as green. Device/UI acceptance remains outstanding.


## 2026-11-17 all-workstream parallel batch (continued)

- Latest previously verified baseline `9f12c7c311aca66cb7a2067d90297412944bb03a` passed its contract/Rhino/Debug APK workflow and was fast-forwarded to `main` and `automation/chapter-redirect-cycle-guard-20261116`.
- New UI regression tests cover novel cover badge precedence (完结 > 连载 > 更新) and ensure unrelated source metadata does not produce invented labels.
- New reader CSS tests cover malformed nested selectors, commas inside `:not()`/attribute values, and scoping of comma-separated selector groups while retaining valid declarations.
- These tests join the PPRule video URL hardening/tests already included in `9f12c7c`; no DOM-removal behavior is inferred for opaque AdMark `markRules`.
- The current working branch contains this additional UI/CSS test batch; wait for its own CI before syncing it to the unified main line or publishing a new APK.
- Remaining project gates are still substantial: full upstream Legado AnalyzeRule/AnalyzeUrl and JS host compatibility, original UI page-by-page parity, complete Badcat AdMark/PPRule behavior, end-to-end source corpus testing, Android device acceptance, and release/source-license delivery.


## 2026-11-18 unified parallel continuation

- All five workstreams continue on the shared `fix/favorites-search-ui` branch; the verified unified CI baseline is `106134128b648b57579cfb86431a1aef63b07d2d` (run #44173422055).
- Legado contract tests (362), bounded Rhino host tests, Android Debug APK assembly and artifact upload all passed for that exact commit. Artifact SHA-256: `a0227b5b66675954a12e8b544a1d788a1b836bf00e5a57fa8999fcc3007b5339`.
- Reader/UI stability: cover image loading now needs a bounded pending-work queue; this is being added with an executor contract test to prevent unbounded task accumulation during rapid list scrolling.
- Passing CI does not close the remaining P0 gates: full upstream Legado compatibility, full original UI parity, complete AdMark/PPRule behavior, real-device acceptance and release signing remain incomplete.


## 2026-11-30 security increment — Runtime-3.2f.40

- Saved source login headers are separated from explicit request headers in the isolated branch `fix/runtime-3.2f.40-login-origin-guard-20261130`; the original `BookSource.baseUrl` is propagated into `SourceHttpRequest`.
- Automatic login headers are scoped to the source's registrable domain using the pinned OkHttp Public Suffix List on every network exchange. Explicit credential-like headers (Authorization, Cookie, API keys, token/session/auth headers) are restricted to the exact original request origin; ordinary headers retain normal redirect behavior.
- Regression coverage includes PSL/subdomain/IDN/IP cases and a real local HTTP redirect from `reader.example.com` to `attacker.test`, asserting that automatic and explicit credentials are not forwarded.
- **CI verified for code commit `272e51fdd238416e46fc547de52b6b247fc8cfa4`:** contract tests, pinned Rhino artifact restore/integrity check, bounded Rhino host tests, Android Debug APK assembly and artifact upload all passed. Actions run [#46353004423](https://github.com/xkszds/badcat-legado-client/actions/runs/46353004423). APK SHA-256: `d50744c0585ec531bfff5bbe73e1828bd1f8a8fcc30088de69bd5d427a002041`.
- App `minSdk` is now API 28. A GitHub Actions API 28 emulator install/launch smoke step has been added; its first run must pass before emulator acceptance can be marked. Physical-device and UI acceptance remain outstanding; this is not release approval.
- Remaining separate gaps: dynamic-header reentrancy remains disabled, CookieJar/login-Cookie synchronization is unresolved, unknown-TLD status is not separately exposed by OkHttp's PSL API, and full Legado runtime, original UI/purification parity, GPL source delivery and release signing remain open.


## 2026-11-30 API 28 emulator gate diagnosis

- The first API 28 emulator attempt [#46386179700](https://github.com/xkszds/badcat-legado-client/actions/runs/46386179700) failed before APK installation because the GitHub-hosted Linux VM had no KVM/hardware CPU acceleration and the emulator rejected `-accel off`. This is not evidence of an application startup crash.
- Contract tests, bounded Rhino host tests, Debug APK assembly and artifact upload passed for commit `59e7b3f7acdbc74c2c6f7476a09bd938461f4102`.
- The workflow now opts into Android Emulator TCG software CPU emulation with `ANDROID_I_WANT_MY_TCG=yes`, allows a longer boot window and explicitly disables unavailable hardware acceleration.
- API 28 emulator acceptance remains **open** until the corrected retry passes installation and launcher-process checks. Physical-device acceptance remains a separate open gate.


## 2026-11-30 API 28 emulator shell follow-up

- Run [#46388854143](https://github.com/xkszds/badcat-legado-client/actions/runs/46388854143) proved the TCG emulator now boots successfully and reached the APK installation command. It then failed because the emulator action's shell runner did not execute the multi-line `for` loop as expected (`expecting "done"`).
- The launch assertion has been simplified to a POSIX-compatible `sleep`, `pidof | grep` and package-version check. API 28 install/launch acceptance remains open pending the next CI result.


## 2026-11-30 API 28 emulator / live-source verification update

- [x] CI API 28 x86_64 emulator Debug APK install and launcher-process startup smoke — run [#46390203541](https://github.com/xkszds/badcat-legado-client/actions/runs/46390203541), tested commit `df4b284a217ee0bf7a9b0bbe797c6ea7f2af5c3d`. Emulator boot completed; APK install succeeded; launcher process PID was observed; package version was read back. This closes only the CI emulator smoke subtask, **not** the physical-device acceptance item below.
- [x] Live reading flow: Feisuzhong/Bixiange GBK POST search → detail → paginated TOC → chapter content passed.
- [x] Live reading flow: Pinshuzhai search → detail → 1,650-chapter TOC → chapter content passed.
- [ ] Imported 235-source corpus compatibility: only 1/4 selected candidates completed the full reading flow (精华书阁). 唐三中文 and 零零小说 timed out; 笔趣阁fun returned HTTP 404. This is a partial corpus result, not a completed compatibility gate.
- [ ] Physical-device acceptance: still requires installation and the complete regression list on a real target Android device, with screenshot/UI checks.
- [ ] Full original UI parity, complete Legado runtime compatibility, original Badcat purification behavior, GPL corresponding source, and Release signing remain open.


## 2026-11-30 latest HEAD verification — run #46393352622

- [x] Current HEAD `6a01bc8a75ef4c98006066dc5bf8facefeca941a` CI run [#46393352622](https://github.com/xkszds/badcat-legado-client/actions/runs/46393352622) completed successfully, including contract tests, bounded Rhino host tests, Debug APK assembly/upload and API 28 emulator install/launch smoke.
- [x] Inspect the uploaded 235-source report rather than relying on the overall green workflow: 1/4 selected candidates completed search → detail → TOC → chapter content (精华书阁); 唐三中文 and 零零小说 timed out at search; 笔趣阁fun returned HTTP 404.
- [!] The 235-source smoke is implemented in Python `urllib` + BeautifulSoup and uses copied source rule snippets. It does not exercise the Android Kotlin reading engine, app OkHttp transport or Rhino host. Count it only as an external live-site probe, not client-engine compatibility or end-to-end acceptance.
- [x] Add deterministic platform-neutral Kotlin `SourceReadingEngine` tests against a loopback HTTP fixture using the production `OkHttpSourceRequestClient`: search → detail → paginated TOC → paginated chapter content, static source headers and source-isolated CookieJar behavior. Verified by contract tests in run [#46397701274](https://github.com/xkszds/badcat-legado-client/actions/runs/46397701274), tested HEAD `7e4021a9a3b22f85a20702a22966efebc29e912a`.
- [ ] Extend the fixture to cover redirect handling, static URL options (method/body/charset/timeout), and real bounded Rhino URL/rule bindings. The current fixture uses CSS selectors and a loopback server; it does not establish full AnalyzeRule/AnalyzeUrl or Android app-layer integration.
- [ ] Physical-device acceptance, original Badcat page-by-page UI parity, full upstream AnalyzeRule/AnalyzeUrl/JS-host compatibility, complete AdMark/PPRule purification behavior, GPL corresponding-source delivery and Release signing remain open.
- Branch compare at the pre-documentation tested HEAD: 42 commits ahead / 0 behind; `main` remains unchanged at `26bb1ce0a5f9ff23289271994913d5c13fc06675`. The two documentation commits add 2 commits to the working branch; they do not modify `main`.


## 2026-11-30 Kotlin reading-engine loopback fixture — run #46397701274

- [x] Added `SourceReadingEngineHttpFixtureTest` using JDK loopback `HttpServer`, the production `OkHttpSourceRequestClient`, `SourceHttpGateway`, `SourceRequestFactory` and `SourceReadingEngine`. The deterministic flow verifies search, book detail, two-page TOC, chapter content pagination, source header propagation and session CookieJar behavior without external websites.
- [x] CI run [#46397701274](https://github.com/xkszds/badcat-legado-client/actions/runs/46397701274), tested commit `7e4021a9a3b22f85a20702a22966efebc29e912a`, completed successfully. Contract tests, pinned Rhino restore/integrity, bounded Rhino host tests, Debug APK assembly/upload and API 28 emulator install/launcher-process smoke all passed. Best-effort live-source steps also completed; their individual corpus limitations remain as recorded above.
- [!] Scope: this is a real Kotlin orchestration + production OkHttp loopback integration test, not an Android UI/device test. The fixture uses CSS rule fixtures; redirect behavior, static URL-option combinations and actual Rhino rule bindings are not covered by this test. It does not close full Legado compatibility or physical-device acceptance.
- [ ] Next: extend deterministic fixture coverage for redirect policy and credential boundaries, static POST/charset/timeout URL options, and real bounded Rhino URL/rule bindings; then connect the verified engine path to the original-compatible Android UI.
- Branch remains isolated from `main`: 46 commits ahead / 0 behind; `main` remains `26bb1ce0a5f9ff23289271994913d5c13fc06675`.


## 2026-11-30 latest CI verification — run #46402672181

- [x] Current tested HEAD `1c18858e82f5f09d75fffbdb4bb725b8e654845a` passed Actions run [#46402672181](https://github.com/xkszds/badcat-legado-client/actions/runs/46402672181): contract tests, pinned Rhino artifact verification, Rhino extension-source restore, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher-process smoke.
- [x] Inspect JUnit XML: `BadcatSourceHttpGatewayFactoryAjaxTest` 4/4 passed, including real loopback OkHttp static URL options and bounded Rhino AJAX; `RhinoSourceScriptRuntimeTest` 68/68 passed.
- [x] API 28 emulator installed the Debug APK (`adb install -r` returned `Success`), passed launcher-process assertion, and reported `versionName=0.1.0-integration`. This is emulator smoke only; physical-device acceptance remains open.
- [!] Debug APK artifact is not a Release package. Artifact ZIP: 5,398,509 bytes, SHA-256 `80965508c13467c8e01783c116f48a0c5cbb7d293752eb6f50ecfe688fbaa2d9`.
- [!] Best-effort 235-source probe remains 1/4 and is Python-based, not the in-app Kotlin/OkHttp/Rhino engine. Do not count the overall green workflow as source-corpus compatibility.
- [ ] Continue deterministic Kotlin engine coverage for redirect and credential-boundary behavior, and improve the join between bounded Rhino runtime bindings and the reading pipeline.
- [ ] Physical-device regression, original Badcat UI parity, full Legado AnalyzeRule/AnalyzeUrl compatibility, complete original purification, GPL corresponding-source delivery, Release reproducibility and signing remain open.
- Branch remains isolated: 53 commits ahead / 0 behind; `main` remains `26bb1ce0a5f9ff23289271994913d5c13fc06675`.


## 2026-11-30 redirect-through-reading-engine verification — run #46405687670

- [x] Added and CI-verified a 302 redirect in the real `SourceReadingEngineHttpFixtureTest`: search result points to `/book/redirect`, the loopback fixture redirects to `/book/1`, and the production OkHttp transport completes detail parsing. The same test then completes paginated TOC and chapter reading and checks request order, source header and source-isolated cookies.
- [x] Run [#46405687670](https://github.com/xkszds/badcat-legado-client/actions/runs/46405687670) passed contract tests, pinned Rhino artifact verification, Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher-process smoke.
- [x] JUnit XML inspection: app AJAX host suite 4/4, Rhino source runtime suite 68/68, no failures/errors. Integration-contract Gradle task succeeded.
- [!] Debug APK only; artifact ID `15371399794`, 5,398,513 bytes, ZIP SHA-256 `d9f46df7101d61cf1bca57423b7e118109e615431f07394d59c0bbd9f760f8d4`. API 28 emulator success does not equal physical-device acceptance.
- [!] Uploaded 235-source corpus remains 1/4 end-to-end; public probes encounter site-side HTTP failures/timeouts and are not app-engine E2E.
- [ ] Continue closing the P0 gates: full upstream Legado rule/runtime integration and source compatibility; original Badcat UI and purification parity; physical-device test; GPL corresponding-source package; reproducible signed Release and upgrade verification.


## 2026-12-01 book-source editor implementation status

- The source catalog editor now exposes the fields in the pinned Legado `BookSource` model in grouped form, while keeping `bookSourceUrl` immutable. Rule objects have dedicated JSON editors; advanced mode edits the complete source JSON for fields not represented in the form.
- The editor covers metadata, source type (0–4), request and explore settings, all rule objects including `ruleReview`, JS/login configuration, cookie behavior, event listener and custom button flags.
- The save dialog remains open after validation or persistence errors. The catalog validates the edited single source and stable identity before replacement; unknown fields are retained.
- Contract tests cover extended pinned fields, malformed field types, source-type range, identity immutability and unknown-field round-trip preservation.
- **Status: implementation, contract tests, Debug APK assembly and API 28 emulator install/launcher smoke passed CI #4160** for HEAD `9718ef995a1ed4b1905c7e46c47c8e9ea6ede177`. The separate best-effort live Kotlin source suite failed 4/4 and is not an editor-contract test; its corpus result was 4/16 complete reading flows. Physical-device editor acceptance remains open. See `docs/build-status.md`.


## 2026-12-01 reader interaction and request-safety increment

- The reader now rejects stale chapter-content callbacks: every initial/chapter request receives a generation token, and only the newest request may replace the visible chapter. Pending callbacks are invalidated when the reader Activity is destroyed.
- Added deterministic tests for latest-request-wins behavior, Activity invalidation, and invalid tokens.
- Added three-zone reader tap navigation: left/right edge taps scroll by a viewport fraction; when already at the matching document boundary they navigate to the adjacent chapter if one exists; center taps toggle reader controls. Native vertical WebView scrolling/fling remains unconsumed.
- Added deterministic tests for tap-zone geometry, boundary navigation, missing adjacent chapters and invalid dimensions.
- **Status: source and tests committed; pending GitHub Actions validation.** This does not yet close the complete reader UI/gesture, full Legado engine, source-corpus, physical-device or original Badcat parity gates.


## 2026-12-01 reader chapter retry

- Added an in-reader retry action to the chapter status line after a chapter-content request fails. Retry reuses the last requested chapter and index, does not require reloading the TOC, and is guarded by the same latest-request token so stale retry responses cannot replace a newer chapter selection.
- Successful content clears the retry action. **Implementation is committed; CI validation pending.** Network retry remains user-triggered and does not mask source/HTTP/parser errors or increase request timeouts.


## 2026-12-01 reader failure-state isolation

- Chapter-content failure now invalidates the prior WebView document, switches the active reader document to a safe diagnostic page for the requested chapter, clears stale text and pending scroll/bookmark restoration, and preserves the explicit retry action.
- The failed chapter URL/title are retained as the current navigation target; no successful reading-progress/history write occurs because the content remains empty. The existing request-generation and document-session guards continue to reject stale responses/callbacks.
- Added an HTML-escaping helper and regression tests so source/server error text is rendered as text, not executable markup.
- **Status: implementation committed; pending the next GitHub Actions run.** This is a reader-state correctness fix, not physical-device or full reading-experience acceptance.


## 2026-12-01 reader bookmark callback guard

- The delayed two-stage jump-to-bookmark scroll now captures the active reader document token and chapter URL and rechecks both document identity and readiness before scrolling.
- A bookmark action queued for one chapter can no longer move the reader after a rapid chapter switch or CSS/theme document replacement.
- **Status: implementation committed; pending GitHub Actions validation.**


## 2026-12-01 reader request cancellation follow-up

- [x] Re-selecting the currently displayed chapter invalidates an in-flight request so its delayed response cannot overwrite the reader. Request-gate regression tests cover invalidation and generation ordering.
- [ ] Run GitHub Actions against the new commit; do not mark this fix validated until contract tests, Debug APK assembly and API 28 emulator smoke complete.
- [ ] Physical-device reader navigation and rapid re-selection remain unverified.


## 2026-12-01 CI #4176 follow-up

- [x] Reader request-cancellation code and regression tests passed the contract-test stage on HEAD `8bd192638359a3a0b9e8812b2f16267f0f0480ed`.
- [x] Rhino artifact restore/integrity, extension-source restore, bounded Rhino host tests, Debug APK assembly and upload passed.
- [ ] API 28 emulator boot completed but `adb install` hung until the 18-minute workflow step timeout. The workflow now bounds boot and ADB operations and captures diagnostics; fresh CI must pass install/launch before closing this validation gate.
- [ ] Physical-device reader navigation remains unverified.


## 2026-12-02 continuation checkpoint — Android CI #4190

- [x] Re-read all five mandatory project documents from the isolated working branch before continuing.
- [x] Verified Actions run #4190 on HEAD `76b49513ca2b67471af4a82fb3efa06a795a8e67`: contract tests, pinned Rhino restore/integrity, bounded Rhino host tests, Debug APK assembly/upload and API 28 emulator install/launcher startup passed. Workflow lint guard run #7 also passed.
- [x] Recorded exact CI results and the separate live-source failures in `docs/build-status.md`; the overall green status is not treated as a source-corpus pass.
- [ ] Continue full compatibility work from the verified isolated HEAD. First investigate the two HTTP-200/no-search-candidate sources (万层中文、晋江书斋) at the parser/rule stage; keep connection timeouts, HTTP status failures, protocol resets and redirect-target timeouts classified separately. Do not alter source domains or raise timeouts without evidence.
- [ ] Expand deterministic parser/AnalyzeRule/AnalyzeUrl compatibility tests and keep the pinned upstream commit unchanged. Full upstream engine, original Badcat UI/purification parity, physical-device acceptance, GPL corresponding-source delivery and signed Release remain open.
- No changes to `main`, the original APK or its app data.


## 2026-12-02 reader typography and final-batch CI policy

- [x] Re-read all five mandatory project documents from the isolated branch before this work.
- [x] User explicitly requested: finish the reader work as a complete batch, then submit CI once. Do not push intermediate commits that repeatedly trigger/cancel Android Actions. Stage accumulated source, tests and documentation into one atomic Git commit and move the isolated branch ref once.
- [x] Audited existing reader functions: catalog search/reverse, source switching, chapter retry, progress persistence, bookmarks, tap/volume navigation, brightness, theme and CSS profile manager are already implemented.
- [x] Added persistent typography controls for font size, line spacing, theme, font family, paragraph alignment, first-line indentation, paragraph spacing and page margins; renderer consumes bounded/whitelisted values and settings return refreshes the current chapter while retaining scroll.
- [ ] Run one consolidated CI only after all reader batch work is complete; require contract tests, Debug APK assembly and API 28 emulator install/launch. Physical-device acceptance remains separate.
- [ ] Real vivo-device visual/touch acceptance, original Badcat reader UI parity, full upstream Legado reader/runtime parity and source corpus remain separate open gates.
- Previous pre-batch CI #4195 passed contract tests, pinned Rhino restore, host tests, Debug APK assembly and artifact upload. Its API 28 emulator step failed while the action attempted to download/replace the Android Emulator package (sdkmanager reported corrupt ZIP content); it failed before emulator boot/install and is not an application failure or reader regression.
- main, original APK and original app data remain untouched.


## [历史/已撤销] 2026-12-02 Android VPN/default-network compatibility increment

> This was an intermediate implementation and is not part of the current target. Removed by commits b1d1a4be696da9dd1ebfb15678476a49b75ea784 and b1f5aee9688fa56ebb2ed6650af1fd1244944a63; see the correction section below.

- [x] Re-read all five mandatory project documents before modifying the isolated branch.
- [x] Added Android `ACCESS_NETWORK_STATE` permission and per-call diagnostic snapshot for active VPN/default-network state, Internet capability, validation and metered status. Logs remain redacted: no URL, query, headers, cookies, body or credentials.
- [x] Added a process-wide Android default-network callback that evicts idle OkHttp pooled connections on network availability/loss/capability changes, so subsequent requests reconnect and resolve using the current Android default network after VPN toggles or network handovers.
- [ ] CI validation pending. Require contract tests, Android compile/Debug APK and API 28 emulator startup.
- [ ] VPN acceptance remains open until the same source is tested with a real VPN tunnel enabled and disabled on a device. This implementation does not bypass VPN per-app routing, change VPN node policy, or migrate in-flight sockets.
- [x] Expose per-source HTTP/SOCKS4/SOCKS5 proxy configuration in the source editor and persist it through Legado `header.proxy`; canonical parser validation is shared with the transport.


### [历史/已撤销] Network compatibility acceptance (2026-12-02)

> The custom VPN/default-network diagnosis and adaptation described here were removed. Do not resume or reintroduce them.

- [x] Android default-network/VPN snapshot and redacted request-phase diagnostics.
- [x] Resolve DNS against the current Android default Network; do not fall back outside an active VPN/default network after its resolver fails.
- [x] Rotate client generations and evict idle connection pools after default-network changes.
- [x] Per-source HTTP proxy forwarding and bounded 407 Basic authentication; reject unsupported challenge schemes and avoid pre-emptive credentials.
- [x] SOCKS4a remote hostname forwarding; authenticated and unauthenticated SOCKS5 tunnel handshakes with current-network proxy-host DNS and remote origin DNS.
- [x] Proxy credential cache isolation; reject simultaneous `dnsIp` and explicit proxy; bounded idempotent-only retry classification.
- [ ] Run one consolidated CI after the complete network batch is staged; require contract tests, pinned Rhino tests, Android Debug APK and API 28 install/launch.
- [ ] Verify VPN connect/disconnect and real proxy interoperability on the target vivo device. This cannot be marked complete by a GitHub runner without the user's actual VPN tunnel.


## [历史/已撤销] 2026-12-02 per-source manual network controls

> These custom transport profiles were removed with the network-adaptation cleanup and are not current requirements.

- [x] Added explicit manual transport profiles per source: HTTP/1.1-only toggle, connect timeout 20–30s, read timeout 45–60s.
- [x] Manual profiles are applied only in Manual mode; Smart and Diagnose-only retain their distinct behavior.
- [x] Added per-source reset of learned/manual transport overrides without deleting diagnosis history.
- [ ] CI/build and runtime acceptance intentionally not run for this batch per user instruction; do not mark verified.


## [历史阶段记录/已被后续实现更新] 2026-12-02 source WebView execution increment

> This initial implementation note is superseded by the CookieStore, GET-header, lifecycle and process-restart sections below. Its initial limitations are not the current implementation status.

- [x] Added an Android SourceWebViewClient IPC adapter and a dedicated :source_webview service process. The service serializes WebView work on its main thread and keeps its process-scoped CookieManager separate from the app's OkHttp process.
- [x] Added source-scoped CookieJar snapshot import preserving domain, path, expiry, host-only, Secure and HttpOnly attributes where the pinned OkHttp cookie model exposes them. On source switch, clear WebView cookies, DOM storage, cache and history before importing the next source's snapshot.
- [x] Added WebView navigation, direct webJs execution after page load, webViewDelayTime, final HTML extraction, request timeout, cancellation, a bounded queue, and app-private file IPC for request/HTML payloads to avoid Binder transaction-size limits.
- [x] Navigation accepts HTTP(S) only; TLS validation errors fail closed; file/content/javascript/data top-level navigation is blocked; file access and mixed content are disabled; no JavaScript interface is exposed.
- [x] The reading-engine factory now installs this adapter by default.
- [ ] Full browser-cookie export back into the OkHttp CookieJar remains intentionally unsupported: Android CookieManager.getCookie() omits Domain/Path/expiry/Secure/HttpOnly/SameSite metadata, so reconstructing cookies would broaden scope or lose security attributes. WebView-created cookies remain in the dedicated WebView process for sequential requests from the same source, but are not durably synchronized to OkHttp or guaranteed across process death.
- [ ] Saved source login headers, source-specific proxy/DNS overrides, redirect-disable requests, and custom non-allowlisted headers fail closed on the WebView path because Android WebView cannot guarantee exact-origin credential scoping across redirect hops. WebView currently supports GET and form POST; this is not full Legado transport parity.
- [ ] Contract tests, Android compile/Debug APK, API 28 emulator and physical-device acceptance were not run for this increment. Do not mark runtime compatibility as verified.

## 2026-12-02 clarified source/VPN/WebView scope

- Correction to the earlier reader-app-only scope note: the user did **not** ask to pause Legado source runtime work. The intended pause applies only to project-invented VPN judgement/diagnostic/automatic-adaptation logic.
- Do not add custom VPN-state judgement, VPN detection UI, VPN bypass, per-source VPN routing decisions, network diagnosis or automatic transport adaptation as a substitute for Legado behavior. Normal Android default-network and per-app VPN routing must remain under Android/user control.
- Continue completing the pinned Legado WebView book-source runtime. The target is upstream behavior and contracts, not a simplified custom adapter presented as full compatibility.
- WebView parity work includes the upstream request lifecycle and integration with AnalyzeUrl/BookContent: GET/POST and supported request bodies, headers and login headers, redirects and redirect policy, cookies and persistence/synchronization, webJs execution, webViewDelayTime, response status/headers/final URL/HTML extraction, cancellation/timeouts, source/session isolation, and documented upstream security behavior.
- Inspect the exact pinned upstream implementation before each compatibility port. Do not weaken TLS validation, leak credentials across origins, or claim unsupported behavior is implemented. Where Android WebView cannot expose an upstream capability faithfully, document the exact gap and implement the closest safe upstream-compatible contract rather than silently dropping it.
- Existing custom VPN/network-diagnosis features already present in the branch are not part of the target feature set; audit their call sites and dependencies before removing them so ordinary Legado networking remains functional. Do not delete shared transport code that Legado itself requires.
- Continue on `fix/runtime-3.2f.40-login-origin-guard-20261130`; do not modify `main`. Keep the original APK and original app data read-only.
- No build/CI/device validation is implied by this scope note. Validation remains subject to the user's later instruction.


## 2026-12-02 correction — custom network adaptation removed

- The earlier 2026-12-02 Android VPN/default-network compatibility and per-source manual network-control increments are historical records only; they are superseded and are **not** part of the target product behavior.
- Removed in commit `b1d1a4be696da9dd1ebfb15678476a49b75ea784`: the user-facing source network adaptation screen, VPN/network-state diagnostics and monitor, custom Android active-network DNS adapter, their factory wiring, and their dedicated tests.
- Removed in follow-up commit `b1f5aee9688fa56ebb2ed6650af1fd1244944a63`: dormant OkHttp network event listener, network-generation/pool-rotation hook, per-source transport-profile hook and their tests.
- Ordinary HTTP DNS now uses `Dns.SYSTEM`; Android's normal default-network and per-app VPN routing remain under Android and the user's control. Legado request-level `dnsIp`/resolveIp and `header.proxy` parsing, proxy authentication and redirect handling are retained; do not remove or replace these native source options.
- Do not reintroduce custom VPN-state judgement, VPN detection UI, VPN bypass, per-source VPN routing, network diagnosis, or automatic/manual transport adaptation.
- WebView runtime work remains active and is not paused. Continue porting the pinned Legado `AnalyzeUrl` / `BackstageWebView` / cookie lifecycle; do not treat the existing simplified adapter as full compatibility.
- Code-only change; no Gradle build, tests, CI, emulator or device validation was run. Compilation/runtime status is unverified.

## 2026-12-02 WebView POST and JavaScript-result parity (initial stage; later sections supersede remaining gaps)

- [x] Compare the pinned AnalyzeUrl POST branch and BackstageWebView response handoff.
- [x] Route WebView-enabled POST through the source HTTP client once, then pass the response body/final URL into WebView using loadDataWithBaseURL; do not replay POST through WebView.
- [x] Return the actual webJs evaluation result, use the upstream default outerHTML expression when absent, and retry null/undefined results with bounded upstream-style delays.
- [x] Keep redirect-disable 3xx responses outside the WebView handoff; retain Android TLS certificate validation.
- [ ] Synchronize WebView-created cookies back into the source-scoped CookieJar without broadening cookie scope.
- [ ] Complete GET navigation header/login handling with redirect-origin credential protection; finish response metadata/charset parity and cover supported request options.
- [ ] Build, contract tests, API 28 emulator and physical vivo acceptance remain intentionally unrun for this batch. Do not mark compilation or runtime compatibility verified.

## 2026-12-02 WebView CookieStore synchronization

- [x] Return WebView CookieManager state for the final page URL over the existing bounded IPC response.
- [x] Merge browser cookie values back into the correct source CookieJar while preserving known attributes for existing cookies.
- [x] Scope newly observed cookies conservatively to host-only/current URL path; keep them session-only in process memory and out of durable SharedPreferences.
- [x] Add regression coverage for attribute-preserving updates, URL-scoped deletion and conservative new-cookie scope.
- [ ] Exact SameSite/Path/Domain attributes for newly created browser cookies remain unavailable from Android CookieManager; ambiguous duplicate-name cookies are intentionally not guessed.
- [ ] Run contract tests/build/CI/API 28 emulator and physical vivo acceptance only when validation is resumed.

## 2026-12-02 WebView GET header/login compatibility

- [x] Pass source-defined custom headers into GET WebView navigation.
- [x] Retrieve saved per-source login headers and scope them to the source registrable domain.
- [x] Keep explicit credential headers on the exact initial origin; re-issue cross-origin main-frame navigation with filtered headers.
- [x] Block non-HTTP(S) navigation and HTTPS-to-HTTP main-frame downgrade; preserve TLS certificate validation.
- [x] Confirm pinned upstream GET WebView does not use the HTTP client's proxy/dnsIp/followRedirects path; keep POST options on the HTTP-first handoff.
- [x] Synthetic WebView redirect metadata matches pinned BackstageWebView: final 200/OK with a 302/Found prior response at the initial URL.
- [x] POST HTTP-first status/reason phrase/headers/content type survive the WebView IPC handoff; AnalyzeUrl uses BackstageWebView's default UTF-8 encoding.
- [ ] Android WebViewClient does not expose successful GET main-frame response headers or actual successful HTTP status/reason phrase; retain the upstream synthetic response shape and document this platform limit.
- [ ] Build/test/CI/API 28 emulator/physical-device validation remains intentionally unrun.

## 2026-12-02 WebView lifecycle/session hardening

- [x] Flush CookieManager before exporting the final URL's browser-visible cookie state.
- [x] Keep WebView-created session cookies in source-keyed process memory only; do not serialize them as durable cookies.
- [x] Stop/destroy each completed WebView instance and reject stale callbacks from any previous instance before processing the next queued request.
- [ ] Lifecycle/cookie tests and Android API 28 emulator/device behavior remain unverified; do not claim runtime acceptance.

## 2026-12-02 WebView process-restart cookie isolation

- [x] Carry a random owner-app-process session identifier through WebView IPC.
- [x] When the dedicated WebView process survives an app-process restart, clear old browser cookies and re-import the current source jar so process-only cookies do not leak across app sessions.
- [x] Preserve persistent source cookies and retain WebStorage in the app-process restart case; source switches continue to clear WebStorage/cache/history.
- [ ] Runtime/lifecycle validation remains unrun.

## 2026-12-02 WebView redirect response metadata

- [x] Detect main-frame redirects using Android WebResourceRequest.isRedirect.
- [x] Reproduce the pinned BackstageWebView synthetic response shape: final rendered page is 200/OK and a redirected navigation carries a 302/Found prior-response record for the original URL.
- [x] Preserve POST HTTP response status, reason phrase, headers and content type through the IPC handoff instead of replacing them with defaults.
- [x] Preserve available HTTP-error response status and headers; do not invent a reason phrase Android does not expose.
- [ ] Android WebView does not expose successful main-frame response headers or the actual successful HTTP status/reason phrase through WebViewClient callbacks. The GET path therefore follows upstream's synthetic 200/OK contract; exact network response metadata cannot be reconstructed without replacing the WebView request with a different transport.
- [x] Charset behavior matches the AnalyzeUrl call site: GET documents are decoded by WebView; POST's preloaded HTML uses UTF-8, which is BackstageWebView's default getEncoding() because AnalyzeUrl does not pass a non-default encode argument.
- [ ] Build/tests/CI/API 28 emulator/physical-device validation remains intentionally unrun.

## 2026-12-02 Legado URL-option charset semantics

- [x] Rename the request option field to parameterCharset so it cannot be mistaken for response decoding.
- [x] Use charset only for URL query/form parameter encoding.
- [x] Legado `escape` is supported for POST form bodies; GET/HEAD and other non-POST query URLs remain fail-closed when `%uXXXX` output cannot be represented safely by the HTTP URL model.
- [x] Decode HTTP response bodies from the server's Content-Type charset, falling back to UTF-8.
- [x] Add regression coverage for POST form `escape` encoding, non-POST `%u` query rejection, POST query non-encoding, and independence of response Content-Type decoding from request parameterCharset.
- [ ] Build, contract tests and CI remain intentionally unrun; compilation/runtime status is unverified.

## 2026-12-02 CSS/XPath parser repeated-DOM-parse reduction

- [x] Cache parsed HTML/XML once per SourceDocument and provide isolated DOM clones for CSS and XPath evaluation.
- [x] Preserve special table/list/select fragment insertion contexts and pinned XML parsing in their cached roots.
- [x] Add regression tests for @html mutation isolation, top-level collection selection and XPath clone isolation.
- [ ] Run parser contract tests and profile representative real-source search responses before claiming timeout improvement; no validation was run for this code-only increment.


## 2026-12-02 JSONPath repeated-response-parse reduction

- [x] Added one lazy Jayway JsonPath parse context per `SourceDocument` and reused it for scalar and collection rule evaluation, including repeated search-card fields.
- [x] Synchronize reads to the shared parsed context; preserve existing PathNotFound-to-empty and parse-error behavior.
- [ ] Run the JSONPath contract suite and profile representative JSON-heavy sources before claiming an observed timeout reduction. No build/tests/CI/device validation was run; compilation/runtime remains unverified.

## 2026-12-02 regex collection capture propagation

- [x] Add a capture-preserving collection result: each regex row retains group 0 and all capture groups.
- [x] Keep the old string-list collection API as a compatibility wrapper for existing consumers.
- [x] Carry per-row capture metadata through collection || fallback, %% interleaving and regex && stage chaining; non-regex CSS/XPath/JSONPath rows retain a null capture context.
- [x] Route synchronous and script-enabled search/explore collection parsing through the capture-aware dispatcher.
- [x] Expand per-row $1 / $2 field references and keep captured book/cover URLs behind the existing safe URL resolver.
- [x] Evaluate non-capture field rules using their own CSS/XPath/JSONPath/regex mode instead of incorrectly forcing every field into regex mode just because the collection root was regex.
- [x] Add regression cases for multiple regex matches, collection operators, interleaved search rows and ordinary selector fields on regex-selected cards.
- [ ] Complete full SourceRule.makeUpRule() parity for mixed rule parameters, @get, interpolation, JS/WebJS and all AnalyzeRule stages.
- [ ] Run the focused regex/search contract tests, then the full contract/Rhino suite and current-head CI when validation is resumed. No validation was run for this code-only increment.
- [x] Match upstream SourceRule ordering for direct `$n` fields: expand captures only in the rule expression, preserve the `##regex##replacement###` suffix, and apply that suffix after extracting the capture. Added a search regression for direct captured URL plus first-only replacement.
- [x] In the script-enabled search path, expand `$n` after extracting `@put` assignments but before inserting `@get` values, matching the upstream tokenization boundary; variable values containing literal `$1` are not rewritten as row captures.

## 2026-12-02 WebView rule-mode source/cache bridge

- [x] For the pinned BackstageWebView HTML-response handoff, install source-scoped `source` and `cache` JavaScript interfaces before `loadDataWithBaseURL`; use the same app-private key/value, login-session and file-cache stores as the foreground runtime.
- [ ] The `java` bridge and its async request callback protocol are not implemented yet. The source/cache slice is not full WebView rule-host compatibility.
- Validation intentionally skipped: no unit tests, Gradle build, CI, emulator or device run.

## 2026-12-02 WebView `java` utility bridge increment

- [x] Added a narrow `java` JavaScript interface for deterministic source helpers already implemented by `RhinoSafeSourceJavaExtensions`: URI encoding/decoding, Base64, digest/HMAC, hex, time formatting, UUID, HTML formatting, Chinese conversion, User-Agent and source-scoped string storage.
- [ ] Still missing upstream `java.request`/`JSBridgeResult`, `run`, async HTTP (`ajaxAwait`/`getAwait`/`postAwait`), selector helpers bound to current AnalyzeRule, WebView helpers, crypto object compatibility and file import/download routing. This is not full WebView `java` parity.
- No tests/build/CI/device validation was run.


## 2026-12-02 WebView asynchronous RPC request-option parity

This section supersedes the earlier WebView notes above that said the asynchronous callback/RPC layer was not implemented.

- [x] The HTML handoff now has request-correlated Promise callbacks for ajaxAwait, getAwait, headAwait and postAwait, routed over IPC to the foreground source runtime.
- [x] ajaxAwait now follows the pinned AnalyzeUrl URL-option path through LegadoUrlResolver and SourceRequestFactory, including method, body, headers, timeout, redirect policy, retry, charset, proxy and dnsIp options supported by those layers.
- [x] getAwait, headAwait and postAwait use the source-scoped request client and preserve the pinned Jsoup helper's no-automatic-redirect behavior so redirect responses remain observable to the source script.
- [x] The original BookSource remains in-process only; it is not serialized into the dedicated WebView process. Automatic login headers continue through the existing source-origin policy.
- [x] Added request-factory regression tests for URL-option POST, source and rule headers, timeout override, redirect handling and explicit POST parameters.
- [ ] Still incomplete: run/AnalyzeRule-bound selectors, connectAwait response-object semantics, nested WebView await helpers, crypto await helpers, download/import/file APIs and complete WebJsExtensions/RssJsExtensions surface.
- [ ] No tests, Gradle build, CI, API 28 emulator or physical-device validation was run. Compilation and runtime remain unverified.


## 2026-12-02 WebView connectAwait response parity — code only

- [x] Added connectAwait to the existing request-correlated RPC path using the pinned WebJsExtensions argument order: URL, optional JSON headers, optional call timeout.
- [x] Uses the source-scoped HTTP request client, source headers/cookies and saved-login origin policy. Default call timeout is 9000 ms; explicit timeout is bounded.
- [x] Preserves normal AnalyzeUrl redirect-following defaults for connectAwait, unlike getAwait/headAwait/postAwait which deliberately disable redirects.
- [x] Preserves the HTTP protocol token and reason phrase in SourceHttpResponse and formats the OkHttp Response.toString() shape returned by upstream connectAwait.
- [x] Added request contract cases for default/explicit timeout, headers, redirect default and source login context.
- [ ] Still incomplete: run/current AnalyzeRule state, connect response raw headers/body access semantics beyond Response.toString(), webViewAwait/webViewGetSourceAwait, crypto await methods, file/download/import and inherited RssJsExtensions APIs.
- [ ] No tests, Gradle build, CI, emulator or device validation was run. Compilation/runtime remain unverified.


## 2026-12-02 WebView run/getStringAwait — bounded document-context increment

This section supersedes earlier entries that described run as entirely absent. It is a partial host implementation, not a claim of full AnalyzeRule parity.

- [x] The Android WebView RPC now passes the in-process SourceHttpResponse used for the HTML handoff to the foreground RPC executor; the response is never serialized into the isolated WebView process.
- [x] run evaluates through the existing source-isolated Rhino runtime with only the active handoff baseUrl and result bindings. Source jsLib/mainJs, existing safe java/source/cache bridges and source scope are reused.
- [x] getStringAwait evaluates against the active handoff document or its explicitly supplied content using the shared Legado selector dispatcher, including CSS/XPath/JSONPath/regex paths and combined selectors already supported by that dispatcher.
- [x] Added a Rhino runtime regression case for the handoff baseUrl/result bindings.
- [ ] This does not yet recreate the live upstream AnalyzeRule object: key, page, book, chapter, infoMap, mutable rule variables, @put/@get sequencing, JS-mode selector evaluation and full AnalyzeRule.getString semantics still require a proper per-request rule execution context. Unsupported selector modes fail through the dispatcher rather than being treated as CSS.
- [ ] webViewAwait, webViewGetSourceAwait, crypto await methods, file/download/import APIs and inherited RssJsExtensions APIs remain open.
- [ ] No tests, Gradle build, CI, emulator or device validation was run. Compilation and runtime remain unverified.


## 2026-12-02 WebView Promise helper injection correction

- [x] The rule-mode JavaScript wrapper now exposes Promise functions for run, ajaxAwait, connectAwait, getStringAwait, getAwait, headAwait and postAwait. Previously connectAwait had a foreground dispatcher but was not reachable through the injected JS helper; run/getStringAwait had the same missing wrapper exposure.
- [x] Extended SourceWebViewScriptInjectionTest to assert the newly exposed run/connectAwait/getStringAwait helpers alongside the existing HTTP methods.
- [ ] webViewAwait, webViewGetSourceAwait, crypto await, download/read/import await and the complete AnalyzeRule context remain unimplemented or incomplete.
- [ ] Code only: no tests, Gradle build, CI, emulator or device validation was run.


## 2026-12-02 WebView symmetric crypto await increment

- [x] Added foreground RPC handling and injected Promise helpers for decryptStrAwait, encryptBase64Await and encryptHexAwait.
- [x] Reused the reviewed bounded symmetric crypto implementation and added AES-CBC Base64/hex round-trip regression coverage.
- [ ] This remains a bounded subset: AES/DES/DESede CBC and ECB with PKCS5 padding (AES PKCS7 alias); CBC requires IV and ECB permits omitted IV. Arbitrary Hutool transformations and createSignHexAwait are not implemented.
- [ ] webViewAwait, webViewGetSourceAwait, download/read/import await and the full AnalyzeRule context remain open.
- [ ] Code only: no tests, build, CI, emulator or device validation was run.


## 2026-12-02 regex timeout propagation fix

- [x] Fixed collection selector-to-regex fallback so a regex deadline failure is returned as `RULE_TIMEOUT` instead of being replaced by the earlier selector parse error.
- [x] Made the regex timeout budget injectable through the collection dispatcher and added a deterministic 1 ms regression case for the fallback path.
- [ ] Regression test is added but not run; no build, CI or device validation was performed.


## 2026-12-02 nested WebView-await execution increment

- [x] Added Promise injection for `webViewAwait` and `webViewGetSourceAwait`.
- [x] Implemented a separate child WebView execution lane inside the dedicated WebView service, rather than re-enqueueing through the foreground serial request queue. This avoids parent/child queue deadlock.
- [x] `webViewAwait` supports HTML-or-URL navigation, optional result JavaScript, cache-first mode and bounded result retries. `webViewGetSourceAwait` additionally supports the upstream resource-URL regex match and delay argument.
- [ ] Full upstream parity remains open: pooled WebView/cache lifecycle, source cookie persistence for every nested origin, exact redirect/status behavior and full source AnalyzeRule context are not yet reproduced. No compile/test/CI/device validation was run.


## 2026-12-02 nested WebView cookie handoff increment

- [x] Nested child WebView now captures the applicable CookieManager cookie header at the matched resource URL or final page URL and sends a source-scoped cookie-sync IPC message to the foreground owner.
- [x] The foreground `AndroidSourceWebViewClient` merges that cookie header into the owning source CookieJar; cookies are not written into another source's jar.
- [ ] Cookie synchronization is currently one-way/asynchronous and does not acknowledge persistence before the child Promise resolves. Exact browser-cookie attributes remain lossy where Android CookieManager omits them. This increment is uncompiled and untested.


## 2026-12-02 nested WebView cookie persistence acknowledgement — code only

- Replaced the nested WebView cookie return's fire-and-forget handoff with a request- and callback-scoped acknowledgement. The foreground merges the URL-scoped cookie header into the owning source CookieJar on the IO dispatcher, then acknowledges success/failure to the dedicated WebView service.
- The service waits up to 5 seconds for the acknowledgement before resolving the JavaScript Promise; send failure, merge failure and acknowledgement timeout become an RPC failure. Parent cancellation/finish clears pending acknowledgement timeouts.
- This closes the asynchronous ordering gap for the nested-cookie merge operation, but does not make Android CookieManager read-back lossless: newly observed cookie Domain/Path/expiry/SameSite attributes remain approximate. It also does not provide device-level proof of durability.
- Source edits only. No Gradle compilation, tests, CI, emulator or device validation was run; code remains uncompiled/unverified.


## 2026-12-02 CI compileTestKotlin cleanup

The latest CI #4559 failed in `:integration-contract:compileTestKotlin`, not in Android SDK setup or app production compilation. Stale tests still supplied the deleted client-constructor `dns` hook and referenced deleted `NetworkAwareSourceDns`. The proxy fixtures now use loopback proxy endpoints and retain their SOCKS target-host assertions. The Legado request-level `dnsIp` regression remains covered without injecting a custom client DNS resolver. No VPN detection/bypass or client-wide DNS injection was restored. The cleanup has been committed but awaits a fresh CI result.


## 2026-12-02 CI #4565 follow-up

- [ ] Resolve the six failures from Android Debug Build #4565 (464 tests ran; 6 failed). Root causes span regex scalar fallback for regex-root search results, a misleading @put test fixture, an incorrect expected value for sequential regex && semantics, Jsoup serialization whitespace, a JUnit4 test method return type, and an outdated expectation for Legado's HTTP-first WebView POST flow.
- [ ] Re-run the complete current-head CI, including bounded Rhino tests, Debug APK assembly and Android API 28 emulator install/launch. No APK or compatibility acceptance is claimed from #4565.


## 2026-12-02 CI #4566 regression follow-up

- [ ] Fix CSS `@html` mutation isolation: sanitize a clone of each selected element so later rules still see the original script/style nodes.
- [ ] Correct the capture-expansion fixture to read the nested `name@text` field, not the whole `book@text` fragment that includes the URL separator.
- [ ] Re-run current-head contract, Rhino, APK assembly, Android API 28 emulator and source smoke validation. #4566 ran 492 contract tests with 2 failures; no full build validation is claimed.


## 2026-12-02 CI #4567 follow-up

- [ ] Re-run and verify the chained CSS HTML extraction isolation fix from commit `f47eea93c97103d74be39e4a390d7d8d90e41208`; #4567 exposed a remaining DOM mutation in `evaluateChained` after the scalar extraction path had been isolated.
- [ ] Confirm all 492+ contract tests, bounded Rhino tests, Debug APK assembly, and Android API 28 emulator install/launch on the follow-up current HEAD. #4567 failed before these later workflow stages, so none may be treated as verified by that run.


## 2026-12-02 CI #4570 test-fixture correction

- [ ] Verify follow-up commit `07a2c83216dbac66eb98df85f2629b805bfa1228`: CSS DOM-cache isolation regression now checks `script@html`, not `script@text`, because Jsoup represents script contents as DataNodes and `Element.text()` is empty for them. This preserves a meaningful check that the cached script survives HTML sanitization.
- [ ] Confirm full contract suite, bounded Rhino tests, Debug APK assembly, API 28 emulator install/launch, and live-source tests on the new current HEAD.


## 2026-12-03 WebView signature Promise helper

- [x] Add the missing `createSignHexAwait` Promise wrapper and foreground RPC handler, following the pinned `WebJsExtensions` argument order: signature algorithm, public key, private key, UTF-8 data.
- [x] Implement bounded JCA signing for standard RSA, ECDSA, DSA and EdDSA signature algorithms with PKCS#8 private keys and X.509 public keys; accept PEM-wrapped or Base64 DER key text and enforce input limits.
- [x] Add generated-key signing/verification tests, PEM-key coverage, unsupported-algorithm rejection and JavaScript wrapper exposure assertions.
- [x] CI #4582 for commit `caf0413214ef2c3aa00df72016c39a1d17eb9250` passed contract tests (including app unit tests), bounded Rhino tests, Debug APK assembly and upload. API 28 emulator/live-source steps were still running at last inspection. This is not full Hutool Sign/KeyUtil compatibility; nonstandard key encodings and algorithms remain unsupported.


## 2026-12-03 WebView file/script Promise helpers

- [x] Expose `downloadFileAwait`, `readTxtFileAwait` and `importScriptAwait` through the rule-mode Promise wrapper and foreground RPC dispatcher.
- [x] Add an opt-in raw-byte response channel so binary bytes are retained only for download calls, not for every ordinary source response.
- [x] Add bounded, source-isolated app-private download storage with opaque relative paths, canonical-path checks, per-file/per-source limits and UTF BOM/explicit-charset text reads.
- [x] Support the pinned URL option `type` as a validated file extension; reject unsafe extension strings.
- [x] Support remote script import through the source-scoped HTTP client with source-isolated persistent script caching; local imports are limited to files created in this client's source-private download store.
- [ ] Validate this increment with current-head app/unit tests, contract tests, APK build and API 28 emulator. Scripted URL/body transforms and WebView-rendered downloads fail closed until their upstream runtime context is available.


## 2026-12-03 WebView AnalyzeRule request context — bounded increment

- [x] Carry the active request key/page from search and explore into WebView RPC; carry available book identity for detail/TOC/content and chapter identity/title/page for content parsing.
- [x] Preserve request-scoped mutable variables across successive WebView RPC calls. `getStringAwait` now applies Legado @put/@get expansion to the active document and reads/writes this request-local state before falling back to the existing source variable store.
- [x] `run` receives key/page/title/src/fromBookInfo scalar bindings and object-shaped `book`, `chapter`, `chapters` and `infoMap` values built from metadata currently available (empty objects/arrays when the host has no corresponding data).
- [ ] Full upstream AnalyzeRule parity remains open: concrete BaseBook/BookChapter instances and their methods, durable book/chapter variable scopes, `java.get/put` AnalyzeRule delegation, local paraIndex/paraData bindings, complete SourceRule.makeUpRule() interpolation/capture/replace sequencing, JS/WebJS selectors and full inherited RssJsExtensions surface.
- [ ] Add/complete regression tests and validate this increment with current-head contract/app tests, Rhino tests, Debug APK assembly and Android API 28 emulator. No validation result is claimed for this code-only increment.


## 2026-12-03 AnalyzeRule variable scope and TOC context — implementation pending validation

- [x] Persist `@put/@get` values in chapter scope first, then book scope, then source scope, following the pinned AnalyzeRule lookup order. Scope keys are URL-safe encoded and stored in the existing source-private durable key-value store.
- [x] Carry accumulated TOC chapter rows into subsequent paginated WebView requests; provide only fields known to the current engine models.
- [x] Pass stable book/chapter identities into the WebView RPC rule-expansion path; content requests expose current chapter URL and known chapter flags.
- [ ] Full upstream `BaseBook` / `BookChapter` object parity and methods remain unimplemented. `nextChapterUrl` is intentionally not fabricated because the current content-service contract does not receive the next chapter in the book catalog.
- [ ] `java.get/put` inside source JavaScript still uses the source-level bridge and is not delegated to active AnalyzeRule book/chapter objects. Full JS/WebJS selectors, paraIndex/paraData, and SourceRule.makeUpRule() sequencing remain open.
- [ ] Current-head contract/app tests, Rhino tests, Debug APK assembly and API 28 emulator validation are required; no pass is claimed until reports complete.


## 2026-12-03 AnalyzeRule live JS object and variable bridge — code pending CI

- [x] Add a dedicated `evaluateAnalyzeRule` runtime entry point so normal source JavaScript stays isolated from per-book/per-chapter state.
- [x] WebView `run` and JavaScript-valued `@put` assignments now execute with request-scoped `book`, `chapter`, `chapters`, and `infoMap` objects plus a contextual `java` facade.
- [x] Implement `java.put/get` semantics with chapter → book → source write/read precedence; expose `book.putVariable/getVariable`, `putCustomVariable/getCustomVariable`, `getKindList`, and chapter variable methods. Durable keys are source-isolated and URL-scope encoded.
- [x] Bind `paraIndex` and `paraData` when supplied by the active context; `java.get('bookName')` and `java.get('title')` resolve from known book/chapter metadata.
- [x] Expand TOC chapter JS objects with the known upstream fields `baseUrl`, `bookUrl`, `isVolume`, `isVip`, and `isPay`; preserve source origin metadata on book context.
- [ ] These are compatibility adapters, not actual upstream `BaseBook` / `BookChapter` JVM instances. Remaining methods, `BatchContentContext` production of `paraIndex/paraData`, `nextChapterUrl` propagation, full inherited `RssJsExtensions`, and complete `SourceRule.makeUpRule()` sequencing remain open.
- [ ] New Rhino regression coverage exercises variable scopes, metadata access and batch bindings. Current-head contract/app tests, bounded Rhino tests, Debug APK assembly and Android API 28 emulator validation are still required; no pass is claimed until CI completes.


## 2026-12-03 CI #4587 JUnit fixture correction

- [x] Root cause confirmed from Android Debug CI #4587: LoopbackHttpFixture was accidentally treated as a JUnit test class because the new AnalyzeRule regression method had been appended inside the fixture class and annotated with @Test.
- [x] Move analyzeRuleRunBindsBookChapterVariablesAndBatchFields into RhinoSourceScriptRuntimeTest; keep the HTTP fixture as a plain private helper with no test methods.
- [ ] Re-run the current HEAD app unit tests, contract tests, bounded Rhino tests, Debug APK assembly and API 28 emulator. #4587 compiled app/test Kotlin and ran 221 tests, with 1 JUnit initialization failure; it did not reach APK assembly or emulator validation.


## 2026-12-03 CI #4588 Rhino Java bridge correction

- [x] CI #4588 confirmed the AnalyzeRule regression test now registers correctly, but exposed a runtime integration defect: Rhino refuses assignment to the inherited Java method property when wrapping the Java bridge with Object.create(nativeJava).
- [x] Route AnalyzeRule-aware java.get(non-URL key) and java.put(key,value) through optional reader/writer callbacks on the existing RhinoSafeSourceJavaExtensions instance. HTTP URL get overloads and the remaining native Java bridge methods remain unchanged.
- [x] Remove the Java-object prototype override; the AnalyzeRule script wrapper now receives the existing native java bridge directly. Bind and clean up nextChapterUrl when present in the supplied context.
- [ ] Fresh CI is required; #4588 compiled successfully but failed the new AnalyzeRule regression at runtime before the correction. No APK/emulator result was produced.


## 2026-12-03 AnalyzeRule nextChapterUrl propagation — implementation pending CI

- The reading-engine contract now has an additive overload accepting the actual TOC `BookChapter` plus an optional next chapter URL; legacy engine implementations remain source-compatible through the URL-based default method.
- The production source adapter passes the chapter title/index and known next URL into `SourceChapterContentService`, which exposes the value as `SourceAnalyzeRuleContext.nextChapterUrl` for AnalyzeRule/WebView JS evaluation.
- The reader supplies the successor URL for chapter turns and retries when the TOC is already available. Initial chapter rendering remains independent of the asynchronous TOC load and therefore does not wait or invent a successor URL.
- A contract regression test checks that the actual request context receives the known next URL. Full TOC object fidelity and actual upstream `BookChapter` JVM model parity remain open. Current-head CI has not yet validated this change.


## 2026-12-03 nextChapterUrl test fixture correction

Android Debug CI #4590 compiled the production contract module but failed at `:integration-contract:compileTestKotlin`: the new test attempted to read `ruleContext` from `SourceHttpRequest`, while the pinned architecture carries AnalyzeRule context on `SourceWebViewRequest`. The fixture now explicitly exercises the WebView URL-option path and captures the context from that adapter boundary. This was a test-fixture compile error; no APK assembly or emulator step ran. The corrected test is pending a fresh CI run.


## 2026-12-03 nextChapterUrl-aware chapter cache identity

Chapter content parsing can depend on AnalyzeRule's `nextChapterUrl`. The parsed-content cache identity now includes that context when present, preventing a prior chapter parse with no successor (or a different successor) from masking the current rule context. A regression test verifies distinct cache lookups for two successor URLs. This change is pending the current-head CI run.


## 2026-12-03 AnalyzeRule model primitive and kind-list parity — code pending CI

- The request adapter serializes known `BookChapter.index` as a JavaScript number and `isVolume/isVip/isPay` as booleans, avoiding truthy string values such as `"false"`. Unknown metadata is preserved unchanged.
- `BaseBook.getKindList()` trims comma/newline-separated categories and removes blank entries while retaining nonblank `wordCount` first, matching the pinned upstream implementation.
- Rhino regression coverage checks primitive types and kind-list normalization. This remains a JS object adapter, not an upstream Room `BaseBook`/`BookChapter` instance; persistence and model side effects are not claimed. Await current-head CI.


## 2026-12-03 BookChapter helper-method compatibility increment — code pending CI

Compared against pinned Legado `BookChapter.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The JS chapter adapter now exposes `primaryStr()`, `getAbsoluteURL()`, `getFileName(suffix = "nb")`, and `getFontName()`. Absolute URL resolution preserves the comma + JSON AnalyzeUrl option suffix and the volume-heading special case, using the app's credential-free HTTP(S) URL resolver. Filename generation matches upstream's MD5-16 slice (hex digest chars 8..23) and five-digit index format.

This is method-level JS adapter parity only. `getDisplayTitle()`, `putImgUrl()`, persisted variable-map behavior, Room entity lifecycle and other model side effects are not emulated. The test currently checks these helper outputs and is awaiting current-head CI.


## 2026-12-03 BaseBook custom-variable regression coverage — code pending CI

The existing AnalyzeRule adapter already implements the pinned `BaseBook.putCustomVariable/getCustomVariable` methods through the book-scoped durable variable store. Added a direct Rhino regression assertion that writes and reads the custom value from the `book` object. This closes a test-coverage gap only; it does not add Room entity persistence or imply full BaseBook model parity. Await current-head CI.


## 2026-12-03 Android Debug #4597 compile failure and correction

Android Debug run #4597 for `fef412eafa8ffb0c95ea8f297063464ff37478fe` failed at `:app:compileDebugKotlin`: `analyzeRuleObjectJson` and `analyzeRuleObject` were referenced by the AnalyzeRule wrapper but their helper declarations were absent. This is a genuine production Kotlin compile defect, not an emulator or source-network failure. The current correction adds the missing serializer helpers and maps only upstream-known `BookChapter` primitive fields: `index` to Int, `start/end` to Long, and `isVolume/isVip/isPay` to Boolean; invalid or unknown values remain unchanged. The new head requires fresh contract/Rhino tests and Debug APK CI before validation can be claimed.


## 2026-12-03 AnalyzeUrl option delimiter normalization

A pinned-upstream comparison found a small URL-options mismatch: `BookChapter.getAbsoluteURL()` strips whitespace matched around the comma delimiter and re-emits exactly one comma before the JSON options. The adapter now follows that delimiter normalization while preserving the JSON payload verbatim. The Rhino fixture now supplies whitespace on both sides of the delimiter. Current-head CI is pending.

## 2026-12-03 Android Debug #4601 regression fixture correction

- #4601 passed integration-contract tests, pinned Rhino artifact verification and Kotlin compilation, but failed one of 221 app tests at the AnalyzeRule helper-method assertion (4 skipped). The report showed incorrect expected-value formatting: array fields are joined with |, while getKindList() internally joins categories with commas; primaryStr() preserves the raw chapter URL/options suffix as upstream does. This was a test expectation defect, not evidence of a runtime production failure.
- Corrected the assertion in 41e3e42315e95cb5551ee9bd31525f4c2df3ac31. The expected primary string now retains the original whitespace; the separate getAbsoluteURL() expected value remains normalized to a single comma.
- Fresh current-head CI is required. #4601 did not reach APK assembly, API 28 emulator launch, or live source probes.

## 2026-12-03 compatibility CI correction after #4605

- Re-opened #4601 and #4605 XML reports instead of relying on the earlier summary. Both failures are in the single AnalyzeRule test assertion: script output fields are joined with vertical bars, not commas. The first correction also needed to preserve raw URL whitespace in primaryStr(); getAbsoluteURL() alone normalizes the options delimiter.
- #4605 passed contract tests, pinned Rhino artifact checks and Kotlin compilation; one app unit test failed due to the remaining comma separators in the expected filename fields. The assertion is now fully corrected in commit 10eae835e1f9fbe7f02936f9e4e6d3a92c0f10b9. This is test-only; no runtime behavior changed.
- Do not mark the compatibility task complete. Await a fresh CI run, then continue the pinned-upstream compatibility audit. #4605 did not reach APK assembly, API 28 emulator validation, or live imported-source reading.


## 2026-12-03 API 28 emulator install gate

- [ ] Fix and rerun the API 28 emulator install/launch stage. #4607 passed all contract/Rhino/Kotlin/Debug APK build and artifact steps; the emulator booted, but `adb install -r` exceeded its 120-second timeout. No install failure code or app crash was captured. Do not claim API 28 acceptance until package installation, launcher start, process presence and version check pass on a fresh current-head run.

## 2026-12-03 BookChapter.getDisplayTitle() adapter — implementation pending CI

- The pinned upstream default title path is now represented in the production WebView AnalyzeRule context: remove CR/LF only, select enabled title-scope rules by book name/origin, apply DAO order, preserve the previous nonblank title when a replacement becomes blank, and process each rule independently.
- Title regex and @js: replacements use the bounded existing executor with immutable book/chapter snapshots. A timed-out title rule is disabled through the durable catalog and later title rules continue.
- The active WebView chapter snapshot now receives a precomputed displayTitle; the Rhino chapter object exposes getDisplayTitle() to source scripts. Chapter loading and WebView RPC share one catalog-backed replacement service.
- Regression coverage was added for line-break handling, title scope/order, timeout disable-and-continue, @js: context and the Rhino JS method binding.
- Not yet full upstream parity: the host has no AppConfig.chineseConverterType equivalent wired into this adapter; explicit getDisplayTitle(replaceRules, useReplace, chineseConvert, replaceBook) arguments and complete upstream ReplaceBook/ReplaceRule JVM objects are not implemented. Only the default no-argument JS method over the active chapter snapshot is supported. Wait for current-head CI before treating this increment as validated.

## 2026-12-03 #4610 test fixture correction — pending CI

#4610 exposed two incorrect display-title fixtures, not a production compile error: the CR/LF test supplied literal backslash sequences, and the timeout regex could not match because its start anchor conflicted with the `Chapter ` prefix. Both fixtures are corrected; wait for fresh CI before accepting the title adapter.


## 2026-12-03 WebView Cookie utility regression fixture (#4612)

Android Debug #4612 (run 46982596978, commit `186db8442c538519a2bb5ae4e4e43ee8cec97f24`) passed integration contract tests, pinned Rhino artifact restore/integrity and extension-source restore, and compiled the Android app and unit tests. It then failed one app unit test: `SourceWebViewJavaBridgeContractTest.utilityDelegateSupportsUriEncodingAndSourceScopedStorage`. The fixture asserted CookieManager output but had omitted the injected `cookieReader`, so the bridge correctly returned its default empty cookie string. This is a test-fixture wiring error, not evidence of a CookieManager runtime failure. The fixture now supplies the same deterministic cookie string as the other bridge test. APK assembly, API 28 emulator install/launch and live-source probes were skipped. A fresh current-head CI is required.


## 2026-12-03 WebView synchronous AnalyzeRule selector slice — pending CI

- Added request-local synchronous java.getString/getStringList and setContent/setBaseUrl/setRedirectUrl adapters for rule-mode WebView requests.
- Selector evaluation reuses the shared CSS/XPath/JSONPath/regex dispatcher; content and URL state are isolated to the active WebView job and content is capped at 8 MiB.
- JS/WebJS selector execution, @put/@get interpolation, URL-fetch overloads, and full getElement/getElements model semantics remain explicitly unsupported. No full AnalyzeRule parity is claimed.
- Regression tests cover scalar/list results, explicit content overrides, content/base URL updates, and fail-closed behavior when context or unsupported rule features are requested.
- Await current-head contract tests, Rhino tests, Debug APK assembly and API 28 emulator validation.


## 2026-12-03 WebView AnalyzeRule SourceRule compatibility increment — code pending CI

- The request-local WebView AnalyzeRule context now follows the pinned SourceRule order for synchronous string/list calls: process `@put:{...}` writes against the active content, resolve `@get:{key}`, recursively evaluate nested `{{rule}}` selector expressions, then apply the `##regex##replacement` suffix including replace-first mode.
- AnalyzeRule variables use source-scoped private key-value storage in the dedicated WebView process; the adapter keeps a request-local local-variable layer and enforces key/value, recursion, content and URL limits.
- Added the upstream `isUrl` overloads for getString/getStringList, preserving baseUrl fallback for an empty scalar and redirectUrl-based resolution/deduplication for URL results.
- Added host-side getElement/getElements adapters for CSS element wrappers and bounded regex capture arrays. Arbitrary model objects are not exposed across the WebView Java bridge.
- JavaScript `<js>/@js:`, WebJS, XPath/JSONPath element-object models, and complete NativeObject/LinkedTreeMap behavior remain explicit gaps. This is a compatibility increment, not full AnalyzeRule parity. Await the fresh current-head CI before treating this batch as validated.

## 2026-12-03 Legado HTML response charset compatibility — implementation pending CI

The production OkHttp response decoder now honors an explicit HTTP Content-Type charset, then checks HTML meta charset declarations (including http-equiv content-type) before decoding. When an HTML response has no declaration and is not valid UTF-8, it falls back to GB18030, which covers common GBK/GB2312 pages. A local HTTP fixture verifies a GBK response with no HTTP charset header is decoded without mojibake. This is a bounded EncodingDetect-compatible slice, not the full upstream ICU4J statistical detector. CI validation is pending.

## 2026-12-03 Charset decoder CI correction

Android Debug #4618 found a compile-time defect in the new BOM detector (`ByteArray.startsWith` is not a Kotlin byte-array API). The implementation now uses an explicit bounded prefix comparison. The local HTTP test fixture's header framing and meta-charset regex escaping were corrected before revalidation. No runtime or live-source pass is claimed until the next CI completes.


## 2026-12-03 CI #4619 compatibility boundary

- [x] #4619 passed contract tests, pinned Rhino verification/host tests, Debug APK assembly/upload, and Android API 28 emulator install/launch.
- [ ] Live imported-source corpus: 4/16 complete reading flows passed; 10 failed before selector parsing at HTTP/transport; 2 returned HTTP 200 with zero candidates. 万层中文 now decodes as readable Chinese but the server returned zero results for the test keyword; 晋江书斋 returned JSON code 1055.
- [ ] Full Legado compatibility remains incomplete. Best-effort corpus failures must remain visible and must not be represented as workflow failures or compatibility passes.

## 2026-12-03 AnalyzeRule capture-reference correction — pending CI

- Pinned upstream `AnalyzeRule.SourceRule.splitRegex()` uses the exact token pattern `$\\d{1,2}`. `makeUpRule(result)` expands those references only when the preceding stage result is a list; a non-list leaves the literal token unchanged, while a missing index in a list contributes no text.
- `LegadoPutRule.resolve()` now preserves those distinctions, limits the token to one or two digits, and leaves the `##regex##replacement` suffix untouched during capture expansion.
- Added regressions for capture indices 0/1/2, missing captures, non-list input, the two-digit boundary (`$100` = capture 10 + literal 0), and replacement-suffix preservation.
- This is one compatibility correction, not full multi-stage AnalyzeRule parity. Validate with a fresh current-head CI before marking it complete.


## 2026-12-03 WebView AnalyzeRule scoped-variable IPC — pending CI

- The active `SourceAnalyzeRuleContext` is now carried through the bounded WebView request payload into the isolated WebView process; local bindings are copied into that request's synchronous AnalyzeRule context.
- Added a scoped variable-store adapter with upstream read precedence chapter → book → source, and write precedence to the nearest available chapter/book scope before source fallback. `bookName` and `title` resolve from the active request metadata.
- IPC context fields, maps, chapter rows, individual values and total serialized character volume are bounded before dispatch.
- Added tests for chapter/book/source reads and writes, and request-local variable precedence. This does not add concrete upstream Room model instances or full JS/WebJS execution. Current-head CI is required.


## 2026-12-03 Ordered SourceRule stage parser — pending CI

- Added a dedicated parser that retains ordered ordinary selector, Rhino JavaScript (<js> / @js:), and WebView JavaScript (@webjs:) stages.
- Selector mode detection covers explicit XPath/JSON prefixes, implicit JSONPath and XPath forms, @CSS:, @@ escape, the leading-colon all-in-one regex form, and inherited regex mode.
- The parser intentionally does not execute scripts or claim full AnalyzeRule parity. Real Rhino/WebView execution, cross-stage typed values, capture-context propagation, and replacement/put/get evaluation remain follow-up work.
- Added focused contract tests for stage order, script modes, selector prefixes, regex modes, and empty input. Validate on current-head CI before marking complete.


## 2026-12-03 Stage parser CI correction — pending CI

- CI #4627 exposed a single shared parser defect: raw Kotlin regexes were over-escaped, preventing <js>, @js: and @webjs: marker recognition. Four new parser tests failed; compilation completed.
- Corrected the patterns to use scoped DOTALL mode and added a mixed WebJS/inline-JS source-order regression. Await fresh current-head CI.


## 2026-12-03 CI #4628 — WebJS greedy-tail fixture correction

- The corrected script marker patterns passed their focused tests; one new mixed-order test failed because it placed an inline <js> marker after @webjs:.
- Pinned upstream WebJS_PATTERN is greedy through the remainder of the expression, so @webjs: is a terminal stage and later text belongs to its payload. The fixture was invalid for upstream semantics, not a parser defect.
- Replaced it with a valid sequence where inline JS precedes the terminal WebJS stage. Fresh CI pending.



## 2026-12-03 WebView AnalyzeRule HTML4 scalar decoding — pending CI

- The synchronous WebView AnalyzeRule adapter now mirrors pinned Legado `AnalyzeRule.getString()` HTML4 entity decoding at the final scalar boundary, for `@put` assignment values (upstream `putRule()` calls `getString(value)`), and for nested `{{rule}}` calls that re-enter `getString()`.
- `getStringList()` list items remain undecoded, matching the pinned upstream list API.
- The app pins `org.apache.commons:commons-text:1.13.1`, the exact version used by the pinned Legado baseline. Regression tests cover JSONPath scalar entities, `@get`, `@put` storage/output, nested JSONPath interpolation and unchanged list values.
- This is a bounded AnalyzeRule semantic correction, not full JS/WebJS or typed-object compatibility. Current-head contract/Rhino/Debug APK/API 28 CI is required; no validation is claimed before that run completes.

## 2026-12-03 Rhino java.getString HTML4 scalar decoding

The Rhino `java.getString()` callbacks now apply the pinned Legado scalar HTML4 entity decoding after rule evaluation, both for the current AnalyzeRule document and the overload receiving explicit content. `java.getStringList()` remains unchanged and does not decode list items. Regression coverage checks current-content scalar decoding, explicit-content scalar decoding and raw list values. This is a bounded bridge-parity correction; it does not imply full AnalyzeRule object or JS/WebJS selector parity.


## 2026-12-03 CI 结束后自动续做规则

- 当前批次 CI 结束后，立即检查 workflow 结论、失败 job/step 和日志，不等待用户再次提醒。
- 若本批次所有必需检查通过，直接整理并提交下一批兼容修复；若有失败，先定位并修复失败项，再启动新的 CI 验证，失败未解决前不得叠加下一批功能。
- CI 仍在运行时不得把它标记为通过；除非确认旧运行已结束或被替代，不得用新 push 中断仍有价值的验证。
- 每次续做前仍须刷新当前分支 HEAD，并在该 HEAD 阅读本清单、许可证、Legado 集成、构建状态和上游基线五份文档。


## 2026-12-03 typed AnalyzeRule element result pipeline — code pending CI

- The shared collection dispatcher now carries typed selections alongside legacy string values: JSONPath retains parsed object/array/primitive values, XPath retains original JsoupXpath nodes, CSS retains safe element fragments, and regex retains capture groups.
- Legacy `List<String>` consumers keep the previous string output. The Rhino bridge exposes JSON values as objects, XPath through a restricted node facade, and CSS through the existing safe `LegadoSourceElement` wrapper.
- Focused contract and Rhino regressions have been added. This increment is not validated until its own CI passes. Full XPath node-method parity and WebView getElement/getElements exposure remain open.


## 2026-12-03 CI #4634 failure and typed dispatcher correction

- #4634 failed before tests at `:integration-contract:compileKotlin`: `CollectionElement` had not gained the typed selection field while the regex branch supplied three constructor arguments.
- Correct the shared dispatcher end-to-end before accepting this increment: typed selector dispatch, regex capture typing, legacy string adaptation, and JSON array/null compatibility must all be covered by regression tests.
- This run did not validate the Android app, Rhino bridge, APK, emulator or live sources.


## 2026-12-03 CI #4635 — XPath fixture correction

- Production contract sources compiled successfully in #4635.
- The run failed only while compiling the newly added XPath test source: its expected HTML string had one excess escaping layer. The corrected fixture uses a Kotlin triple-quoted string.
- The run did not execute contract tests or validate the app, Rhino bridge, APK, emulator or live-source flow.
- Before the next CI, also cover JSON array/null preservation and retain CSS selection context for sibling navigation.


## 2026-12-03 CI #4636 — JSON collection and XPath node-kind corrections

- #4636 ran 512 contract tests and failed 5: four imported JSON search fixtures returned zero rows; one XPath typed-node assertion misclassified JsoupXpath's synthetic `JX_TEXT` element as a real element.
- Collection-root JSON arrays must expand into individual book/chapter rows to preserve existing parser behavior. Arrays nested inside each selected JSON row remain typed arrays; explicit JSON null remains typed null while legacy string consumers continue to omit null.
- XPath text() selections are represented by JsoupXpath as a synthetic Element tagged `JX_TEXT`; the typed adapter now distinguishes that pseudo-node from actual DOM elements.
- The fix needs fresh contract, Rhino, APK and API 28 emulator validation before this batch is accepted.


## 2026-12-03 CI #4637 — JSON collection assertion correction

- #4637 compiled successfully and ran 513 contract tests; 512 passed.
- The sole failure was an incorrect new test assumption: `$.books` is a collection root and must expand to multiple rows, not one array-valued result. The four imported JSON source regressions and the XPath JX_TEXT regression passed.
- The assertion now checks the two expanded rows and verifies the first row remains a typed JSON object. The app/Rhino/APK/emulator gates did not run in #4637.
- The next CI must validate the corrected contract suite and the Rhino list/null adapters.


## 2026-12-03 CI #4638 — Rhino list wrapper compile correction

- #4638 passed the contract suite and failed at `:app:compileDebugKotlin`.
- The failures were list-adapter integration errors: Kotlin imports followed declarations, an internal wrapper type appeared in public API signatures, and two runtime fallback branches returned a plain list instead of the wrapper.
- Correct the declaration order, wrapper visibility and callback fallback types before rerunning the Rhino tests. #4638 did not validate APK assembly, emulator launch or live sources.


## 2026-12-03 CI #4639 — XPath Rhino method-call assertion

- #4639 passed all contract tests, compiled the app, and ran 245 app unit tests: 244 passed, one failed.
- The only failure was test syntax: Rhino exposes the Kotlin Boolean getters as Java methods, so XPath node flags must be called as `isElement()` and `isText()`, not read as JS properties.
- JSON object access, JSON null, CSS sibling navigation and the Java-compatible collection wrapper tests passed.
- The test is corrected; the next run must finish the remaining API 28 APK/emulator and live-source checks.


## 2026-12-03 CI #4640 — XPath boolean fixture correction

- #4640 passed compilation and 513/514 contract tests; the only failure was the test fixture's use of the unregistered XPath `boolean()` function.
- The boolean fixture was changed to the registered `not()` function in the next iteration. Re-run contract, Rhino, Debug APK and API 28 emulator gates on the corrected head.

## 2026-12-03 CI #4641 — XPath boolean scalar fixture correction

- #4641 passed compilation and 513/514 contract tests.
- The sole failure came from an unsupported nested XPath location-path argument in the `not()` test fixture, not the scalar adapter. The fixture now uses `not(0)` to exercise a Boolean result through the pinned parser's supported function argument path.
- The next cohesive batch also extends the Rhino JXNode facade to expose the upstream node methods and nested selection APIs. Validate the full contract/Rhino/APK/API 28 gates before claiming success.


## 2026-12-03 CI #4642 — numeric JXNode accessor correction

- #4642 failed at the XPath scalar regression after 513/514 contract tests passed.
- The failed change incorrectly called JXNode.asDouble() on a Long-backed result. The pinned JXDocument normalizes integer results to Long and decimal results to Double; JXNode.value() selects the matching accessor. The evaluator now captures value(), and the Rhino wrapper performs safe Number conversions from the captured value.
- This supersedes the prior #4640 note that attributed the count result to an Integer cast. Re-run current contract and Rhino tests.


## 2026-12-03 CI #4643 — Rhino result-shape compatibility

- #4643 passed contract tests and app compilation, then failed two Rhino tests. The first still used unsupported XPath `boolean()`; the second expected `2.0` and text-only element output, while Rhino/JXNode produce `2` and element HTML.
- Correct the fixtures to use `not(0)`, call `.get(0)` on XPath getElement() collections, and assert the pinned JXNode string form.
- Pinned upstream comparison also exposed a real adapter gap: getElement() must preserve the complete mode-specific result (CSS Elements, XPath JXNode list, JSON object/array/scalar, regex capture list), not take the first item. getElements() is collection-only and does not apply the scalar replacement suffix.
- This batch implements these result shapes and adds tests for JSON root arrays, scalar-vs-list semantics and replacement boundaries. Current CI #4643 did not reach APK/emulator validation.


- Keep the remaining `SourceRule.makeUpRule()` gaps visible: `@put` extraction and nearest-scope writes, `@get:key`, `{{JavaScript}}` and `$1`–`$99` capture interpolation. These are not covered by the result-shape correction and must be implemented/tested before claiming complete AnalyzeRule parity.


- Distinguish valid empty selection from parser failure: malformed JSONPath/regex failures must propagate to the runtime error result rather than silently becoming empty collections; explicit JSON null remains a distinct null value.


## 2026-12-03 CI #4644 — primary gates passed; live-source failures classified

- Workflow #4644 completed with conclusion success. Primary unit tests: 247 run, 4 skipped, 0 failed; bounded Rhino tests passed.
- Debug APK assembly and API 28 emulator install/launch passed.
- Best-effort imported-source Kotlin smoke task ran 4 tests and all 4 failed; workflow policy allowed it to continue. The 16-source corpus completed full reads for 4 sources and failed 12. Ten failures were remote transport/status errors; two returned HTTP success but no candidates (万层中文: explicit zero-results HTML; 晋江书斋: API code 1055 with no items).
- Separate 零零小说 and 唐三中文 smoke tests hit connect timeouts; 笔趣阁fun returned HTTP 404. Bixiange GBK POST → detail → AJAX TOC → content and Pinshuzhai search → detail → 1,650-chapter TOC → content passed.
- For connect-timeout failures, traces show roughly 40–44 seconds in HTTP and only 4–10 ms in rule/orchestration; the parser did not receive a response body. Do not label these specific failures as parser defects. Investigate the two HTTP-200 no-candidate cases separately, but current evidence does not prove parser failure.


## 2026-12-03 AnalyzeRule stage parser increment

- The ordered SourceRule stage parser now retains stage-local `##regex##replacement` metadata and the `replaceFirst` marker.
- It recognizes `$1`–`$99` capture references as Regex-mode stages and provides a bounded, typed-list-aware interpolation helper matching the pinned upstream list/non-list fallback behavior.
- This is parser/preprocessing groundwork only. The production AnalyzeRule executor still does not run the complete ordered CSS/XPath/JSONPath → Rhino JS → WebJS pipeline; do not mark full AnalyzeRule compatibility complete until the runtime is wired to this metadata and end-to-end tests pass.


## 2026-12-03 ordered AnalyzeRule pipeline executor — contract layer pending CI

- Added a host-injected ordered stage executor that consumes the existing stage parser output and passes each stage's result to the next stage without forcing JSON objects, XPath nodes, CSS elements or regex captures through a String conversion.
- Capture interpolation now runs against typed regex capture values at the next stage boundary; each stage's replacement is applied before the next stage receives its input. Stage failures stop the pipeline immediately.
- The host boundary deliberately keeps Rhino JS and WebView JS separate. This increment does not yet wire the Android Rhino/WebView hosts or replace the per-parser production paths; do not claim end-to-end AnalyzeRule compatibility until those integrations and production-path regressions are complete.
- Added contract tests for typed handoff, capture interpolation, replacement boundaries and failure short-circuiting. Await CI #4651 (or the run created by this commit).

## 2026-12-03 WebView native element bridge increment — CI #47099969710

- The rule-mode WebView now hydrates CSS element and collection wrappers with request-local native Jsoup handles. Element/collection text, HTML, attributes, selection, children, parent/ancestor, sibling navigation, index access and collection methods route through the existing Jsoup-backed wrapper rather than reparsing each fragment with browser DOM APIs.
- XPath node `sel()` / `selOne()` calls route back to the original pinned JsoupXpath `JXNode` through bounded request-local handles; nested selection no longer evaluates against a reconstructed browser document.
- CSS selection wrappers recover parent/ancestor metadata from the original response document. Calling `setContent()` invalidates all CSS and XPath handles tied to the prior document.
- `getElements()` performs upstream `@put` assignments without applying `makeUpRule()` interpolation or scalar replacement. `getElement()` and `getElements()` retain distinct result shapes.
- Core CI #47099969710 passed for commit `ac28fabb15c07c1052a45f32fd4ccb684a43187c`: contract tests passed; app unit reports show 269 tests, 4 skipped, 0 failures; bounded Rhino host tests passed; workflow lint passed. This CI intentionally does not build an APK, run an emulator, or probe live source websites.
- Remaining WebView/AnalyzeRule gaps include full `{{JavaScript}}` interpolation, capture-reference propagation through all synchronous WebView calls, exact model/collection parity beyond the exposed method subset, and end-to-end ordered CSS/XPath/JSONPath → Rhino JS → WebJS execution. This is a tested increment, not WebView core completion.


## 2026-12-03 WebView CSS collection parent traversal correction

A WebView bridge review found that LegadoSourceElementList.parents() returned ancestors of each selected element's parent, omitting the immediate parent itself. This diverged from Jsoup Elements.parents() and caused scripts traversing a collection returned by getElements() or select() to miss the nearest container. The adapter now includes each selected element's immediate parent before its higher ancestors. A regression fixture verifies both section and main ancestors are present. Core CI is required before this correction is treated as validated.


## 2026-12-03 CSS collection parents test fixture correction

Core CI #47102388801 exposed malformed Kotlin raw-string HTML: escaped quotes were written literally into the class attribute, so `.chapter` matched no nodes and the immediate-parent regression assertion failed. This is a test-fixture defect, not evidence that the parent traversal implementation failed. The fixture now uses ordinary quotes inside the raw string. Re-run Core CI before accepting the parent traversal change.

## 2026-12-03 WebView getElement capture handoff — CI #47103102662

- The WebView JavaScript facade now passes `window.result` to native `getElement()` as bounded JSON. String capture lists are supplied to `SourceWebViewAnalyzeRuleContext` so `$1`–`$99` references expand against the previous capture list; a non-list result preserves the literal reference and a missing list index expands to an empty string.
- `getElements()` remains unchanged: pinned upstream does not call `makeUpRule()` for this method.
- Regression tests cover a matched capture, a non-list/literal reference, a missing capture index, and the WebView-to-native bridge.
- Core CI #47103102662 passed on `1f1cd85a572f5ffbd0dc79e8bbbc53d4cfd08e14`: 529 contract tests passed; app unit reports show 271 tests, 4 skipped, 0 failures; pinned Rhino artifact/source checks and bounded Rhino host tests passed. Workflow lint #47103102725 passed.
- Remaining: `{{JavaScript}}` interpolation still requires a pinned Rhino AnalyzeRule host callback; full capture handoff for every synchronous API and full ordered Rhino/WebJS pipeline are not complete. Do not mark WebView core complete.


## 2026-12-03 WebView interpolation host correction

A temporary WebView-side `eval()` expansion for `{{JavaScript}}` was removed. It executed expressions in the Android WebView JavaScript engine, not the pinned Legado Rhino AnalyzeRule host, so it did not satisfy upstream semantics and could produce different globals/results. `SourceWebViewAnalyzeRuleContext.prepareRule()` remains fail-closed with an explicit unsupported-host error for JavaScript interpolation. Do not count `{{JavaScript}}` compatibility as implemented until an isolated, bounded callback reaches the pinned Rhino host with the correct source scope and request bindings. The nested regex capture-list handoff and `$1`–`$99` behavior remain separate and are not reverted by this correction.

## 2026-12-03 WebView {{JavaScript}} Rhino callback — code and Core CI verified

- The WebView rule context no longer treats every `{{JavaScript}}` interpolation as permanently unsupported. It delegates non-rule interpolation through a host callback to the pinned Rhino `SourceScriptRuntime.evaluateAnalyzeRule` path; nested selector/rule interpolation remains distinct and is not routed through JavaScript.
- The isolated WebView service sends a dedicated synchronous RPC to the foreground runtime. The wait is permitted only off the WebView main looper, is bounded to 16 seconds and bounded payload/result sizes, and is released when the request is cancelled or the service stops.
- Core CI #47140279804 passed: contract tests passed; app unit reports show 277 tests, 4 skipped, 0 failures; pinned Rhino artifact/source checks and bounded Rhino host tests passed. Workflow lint #47140279844 passed.
- Acceptance limit: this CI does not execute an actual Android WebView JavaScript-interface worker/IPC round trip. Do not mark `{{JavaScript}}` or WebView core complete yet. The next acceptance step must verify real WebView-thread behavior and the foreground RPC response/cancellation path, then cover exact upstream formatting/bindings.
- Still open: full capture/result typing through all synchronous bridge APIs; exact `getElement/getElements` model/collection parity; mixed ordered CSS/XPath/JSONPath → Rhino JS → terminal WebJS production execution; full real-source end-to-end compatibility.

## 2026-12-03 ordered Rhino stage typed-value handoff — Core CI #47142741010

- Android AnalyzeRule stage host now preserves JSON objects/arrays, JSON typed values, numbers, booleans, null and regex capture groups across the Rhino boundary using bounded JSON serialization and pre-evaluation hydration. Plain strings remain strings.
- CSS/XPath native wrappers are still rejected if they cannot cross the Rhino boundary without losing native object semantics; this is deliberate fail-closed behavior, not full model parity.
- Core CI #47142741010 passed: app unit reports show 279 tests, 4 skipped, 0 failures; contract suite and bounded Rhino host tests passed. Workflow lint #47142740904 passed.
- Remaining production gaps: selector stages must consume prior typed JSON values rather than falling back to the original document; CSS/XPath object wrappers need a safe cross-stage representation; verify full ordered mixed selector → Rhino → WebJS execution on the actual parser paths.


## 2026-12-04 WebView CSS typed initial-result handoff — pending CI

- Foreground WebJS stage results now use bounded typed descriptors for native CSS element collections rather than flattening them into HTML. The WebView service reconstructs Jsoup-backed values against the preloaded document, registers request-local native handles, and injects those wrappers into `window.result`.
- The service rejects XPath node descriptors because it cannot safely reconstruct the original pinned JXNode from display-only fields. XPath cross-process handoff remains open.
- Added regressions for CSS collection rehydration, native collection/item calls, parent/next context and fail-closed XPath descriptors.
- Commit `dc11317effb8` contains the implementation; `21a341856f6f` adds the tests. CI observed so far is still running on the implementation commit, so the test commit is not yet verified.


## 2026-12-04 CSS selection-context handoff correction

- CSS element wire descriptors now carry a bounded explicit selection snapshot (ordered items, selected index, per-item parent and ancestor chains). The isolated service reconstructs each element from that snapshot instead of inferring sibling position from neighboring HTML fragments.
- CSS collection rehydration now restores each item's own selection context, including detached/nested selections that are not present in the original preloaded page DOM.
- The Android stage host supplies the source HTML when creating CSS wrappers, allowing the native parser to reassociate parent/ancestor DOM context where possible.
- Added a regression that transfers a detached nested selection into a different WebView document and verifies next() and parent() survive. Pending Core CI.


## 2026-12-04 WebView XPath typed handoff — implementation pending Core CI

- Foreground AnalyzeRule XPath nodes are now serialized as bounded typed descriptors rather than rejected. The service reconstructs element and JX_TEXT nodes with Jsoup plus pinned JsoupXpath JXNode.create(Element), and reconstructs String, Long, Double, Boolean and Date nodes with the same pinned JXNode.create(Object) API.
- Numeric wire data carries an exact textual representation and a Long/Double kind so integer values are not rounded through a Double during IPC. The service then registers request-local native XPath handles; sel() / selOne() continue to execute on the reconstructed pinned JXNode, not browser XPath.
- Added regression coverage for element chaining, JX_TEXT preservation, all XPath scalar categories and a Long value above JavaScript's exact-integer range. The foreground/service Android WebView round trip is still not device-verified; await current-head contract and bounded Rhino CI.

## 2026-12-04 XPath IPC CI failure and fixture correction

- Core CI #47293016685 for XPath handoff commit `9d3ff2b` failed in `SourceWebViewAnalyzeRuleContextTest.xpathElementAndTextNodesSurviveTypedWebViewHandoffAndKeepNativeSelection` at line 330. The failing `//item/text()` query had no direct text children in its fixture (`item` contained only a nested `child` element); the empty selection was correct XPath behavior, so this was a regression-fixture defect rather than evidence that JX_TEXT restoration itself failed.
- Contract tests passed; the app test task compiled and ran 286 tests (1 failed, 4 skipped). Bounded Rhino host tests did not run because the app test task failed. Workflow lint #47293016708 passed. This workflow did not assemble an APK.
- Commit `ed25bddc64267106431d1340e1a39a5dfbdcbc90` corrects the fixture by adding direct text nodes while retaining the `//item/text()` assertion. It is awaiting a fresh Core CI run; do not treat the XPath handoff as verified until that run passes.

## 2026-12-04 WebView result handback continuation

- Core CI [#4796](https://github.com/xkszds/badcat-legado-client/actions/runs/47300397644) ran against `853ad623`: contract tests passed; app tests completed 290 cases with 1 failure and 4 skipped. The failing assertion was in `javascriptStageReceivesNativeCssAndXPathResultsFromPreviousStages`: CSS-to-Rhino text access passed, while the XPath fixture incorrectly expected `JXNode.asString()` on an element to return its text rather than the element's serialized HTML. The test now asks the retained element for `.asElement().text()`; this correction awaits CI.
- The WebJS executor previously decoded returned JSON objects as generic Gson maps/lists, losing the typed CSS/XPath node contract. A bounded result decoder is being added to restore CSS elements/collections, XPath element/text/scalar nodes, dates and exact Long values using the current document URL and HTML context. Unknown typed descriptors fail closed.
- The new WebJS result restoration tests and the XPath assertion correction are pending Core CI. This does not close WebView core compatibility or authorize APK/device/network validation.

## 2026-12-04 WebView typed-result CI verification

- Core CI [#4797](https://github.com/xkszds/badcat-legado-client/actions/runs/47301217772) passed for `93baa924`: contract tests and bounded Rhino host test workflow succeeded; uploaded JUnit reports show 292 app tests, 0 failures, 0 errors and 4 skipped.
- This run validates the bounded host/unit-test path only. It does not perform APK assembly, Android WebView IPC/device validation, live book-source probes or end-to-end device acceptance.
- Follow-up review found nullable optional fields in a single CSS WebView descriptor (`selectionItems`, parent and ancestor snapshots) must be treated as absent arrays. A regression and null-safe decoder correction are queued for the next Core CI; full WebView core remains incomplete.

## 2026-12-04 WebJS typed return handback — Core CI #4798

- Core CI [#4798](https://github.com/xkszds/badcat-legado-client/actions/runs/47301601487) passed for `3cb592900805ee5725f71da9d296a643975d2e45`: contract tests, pinned Rhino artifact/source verification and bounded Rhino host tests all succeeded. The uploaded JUnit report contains 293 tests, 0 failures, 0 errors and 4 skipped.
- This validates the bounded decoder path for CSS collections/elements, XPath typed nodes/scalars and nullable CSS selection snapshots. It does not validate a real Android WebView JavaScript-interface worker/IPC round trip.
- Added a production-pipeline regression for CSS selector → pinned Rhino native-element stage → terminal WebJS. It checks that Rhino receives native Jsoup-backed CSS elements and that the terminal WebJS receives the Rhino output as its typed initial result. This test is pending the next Core CI.
- The next CI remains restricted to contract tests and bounded Rhino host tests. Do not run APK assembly/upload, emulator/device acceptance or live book-source probes until the WebView-core gate is explicitly lifted.


## 2026-12-04 WebView JavaScript interpolation callback contract

- Core CI [#4801](https://github.com/xkszds/badcat-legado-client/actions/runs/47303933283) passed on 0822ec27cf0015617b56257a825d673f02346d62: the uploaded JUnit report contains 300 tests, 0 failures, 0 errors and 4 ignored. Contract tests, pinned Rhino artifact/source verification and bounded Rhino host tests all completed successfully.
- The next focused regression covers the SourceWebViewAnalyzeRuleContext callback boundary for {{JavaScript}}: exact trimmed expression forwarding, JSON-preserved previous capture values including null/quotes, null-versus-empty previous-result distinction, and fail-closed behavior when no Rhino callback is installed. The production WebView service already routes this callback through synchronous analyzeRuleExpression RPC to the foreground pinned Rhino host.
- These are host-side callback/contract tests. They do not exercise Android WebView JavaScript-interface threading, Messenger IPC, actual source execution on a device, APK assembly or live book-source networking. Keep those gates closed until the checklist is explicitly updated after the remaining WebView-core gaps are covered.


## 2026-12-04 #4802 JavaScript interpolation test compile correction

Core CI [#4802](https://github.com/xkszds/badcat-legado-client/actions/runs/47304720853) reached Kotlin unit-test compilation after the contract tests, pinned Rhino artifact verification and extension source restore all passed. It failed before executing the bounded Rhino host tests because the new assertion compared List<String> to MutableList<String?> at SourceWebViewAnalyzeRuleContextTest.kt:444. This is a test type-inference defect, not a production WebView/Rhino failure. The expected list is now explicitly nullable-typed. A further regression asserts that a Rhino callback exception propagates and is not silently replaced by fallback output. Await fresh CI before treating these tests as passed.


## 2026-12-04 WebView interpolation callback follow-up

- Core CI #4803 ran 304 app tests: 1 failure, 0 errors, 4 skipped. The only failure was an incorrect replacement-fixture expectation (`Title` vs the correct `TitleNovel`); contract tests and pinned Rhino dependency verification passed.
- The assertion is corrected on the next commit. The synchronous Rhino callback path remains unverified on a real Android WebView/Messenger process; no APK/device validation is authorized by the current stage gate.


## 2026-12-04 Core CI #4804 and synchronous RPC lifecycle follow-up

- Core CI #4804 passed for `6f4654fd8312e2a74c480cde210db5a59c4e451f`: 304 tests, 0 failures, 0 errors, 4 skipped. The skipped tests are live-source network smoke tests, not part of the current allowed validation scope.
- The synchronous Rhino callback pending-map/latch coordination is being extracted into a small pure Kotlin registry so cancellation, timeout, duplicate/late response, request isolation and result-size limits can be regression-tested without pretending to simulate Android Messenger/WebView.
- The registry extraction and lifecycle tests are pending a fresh Core CI. Android process/IPC/device acceptance remains a separate future gate; no APK assembly or live-source probes are authorized at this stage.


## 2026-12-04 WebView interpolation result conversion follow-up

Core CI #4805 passed for `6b03edd037bbb25cef19e2308247d3fad27e5699` (312 tests, 0 failures, 0 errors, 4 skipped). The synchronous RPC lifecycle registry's 8 tests all passed. A pinned-upstream audit found that loose `== null` incorrectly treated JavaScript Undefined as null in `{{JavaScript}}` interpolation; upstream omits null but stringifies Undefined as `undefined`. A bounded Rhino script builder and host tests are added to cover this semantic boundary. Await the next Core CI. The WebView core gate remains closed: no APK assembly, emulator/device, live-source probes or real Android IPC claims.


## 2026-12-04 WebView collection API parity increment

- Pinned upstream `AnalyzeRule.getElements()` filters top-level null/`Scriptable.NOT_FOUND` entries during final list normalization. The WebView adapter now filters top-level null only; nested JSON null properties remain intact, and scalar `getElement()` can still return explicit null.
- JavaScript result arrays and native CSS collection wrappers now expose `.isEmpty()`; native collection calls are routed through the request-local CSS handle.
- Added regressions for top-level/null-nested JSON behavior and empty/non-empty CSS collection handles. Await current-head Core CI. This is not full ordered JS/WebJS stage parity or real Android WebView IPC/device validation.


## 2026-12-04 WebView synchronous network helper batch

The pinned `WebJsExtensions` exposes synchronous `java.ajax`, `java.connect`, `java.get`, `java.head` and `java.post` in addition to Promise helpers. The isolated WebView Java bridge now routes these calls through the request-correlated foreground RPC path; waits occur only on the JavaScript-interface worker thread, are cancelled with their owning WebView request, and use bounded arguments/results plus a network-specific deadline. The request factory parses `connectAwait` with the pinned AnalyzeUrl URL-option resolver (method/body/headers/timeout/redirect/retry) and honors explicit `headerMapF` replacement semantics. Jsoup-style get/head/post requests now use only their explicit header map, do not follow redirects, and fail on HTTP 4xx/5xx rather than silently returning an error body. Regression tests cover argument forwarding, URL-option parsing and header isolation. Await Core CI; no real Android WebView worker/Messenger roundtrip is claimed.


## 2026-12-04 AnalyzeUrl network parity correction after Core CI #47310523970

Core CI #47310523970 failed during Kotlin compilation because the previous edit inserted a duplicate request-factory block at the wrong anchor; no unit-test report was produced. Replaced the request factory as a complete, structured implementation. AnalyzeUrl-backed `ajaxAwait`/`connectAwait` now use the pinned zero-retry default while preserving explicit URL-option retry values. Explicit `connectAwait` headerMapF replaces source headers and automatic-login headers; when omitted, source and automatic-login headers remain. Jsoup-style get/head/post use only explicit headers plus CookieJar behavior and no automatic-login headers. Added regression coverage for these defaults and argument forwarding. A new Core CI run is required before this correction can be considered passing; real Android WebView IPC/device behavior remains unverified.


## 2026-12-04 Core CI #47311237748 test-compile correction

Core CI #47311237748 compiled production code and passed contract tests, then failed compiling the new bridge regression test because Kotlin could not infer the nullable list element type in the expected argument list. The assertion now declares `List<Pair<String, List<String?>>>` explicitly. The same upstream audit corrected the default timeout for WebJsExtensions get/head/post helpers from 30 seconds to their pinned 9000 ms; regression tests cover all three defaults and confirm no automatic-login headers are injected into Jsoup-style calls. A new Core CI run is required to validate this correction. No APK, emulator or real WebView IPC/device test was run.


## 2026-12-04 Core CI #47311754243 assertion overload correction

Core CI #47311754243 passed production compilation, contract tests and pinned Rhino dependency/source verification. The bounded host-test step then failed at test compilation because two JUnit `assertEquals` calls supplied a third message parameter in an unsupported overload. Removed the two message arguments; no production source change was required. The report artifact was not emitted because test compilation stopped before test execution. New Core CI is required to validate the correction; no APK or real WebView IPC/device validation was run.


## 2026-12-04 Core CI #47312233206 stale Jsoup login-header assertion

Core CI #47312233206 completed production compilation, contract tests, pinned Rhino artifact verification and bounded Rhino host test compilation/execution, but the app unit suite had one failure: 322 tests ran, 1 failed and 4 were skipped. The failing test `SourceWebViewRpcStructuredHeadersTest.getAwaitCarriesJavascriptHeaderObjectThroughCodecIntoHttpRequest` still expected automatic-login headers on `getAwait`. The pinned WebJsExtensions implementation parses only the explicitly supplied Jsoup header map and calls the Jsoup helper; it does not inject the source's automatic-login header map. Updated the regression to assert explicit headers are retained, source headers are absent and automatic-login headers are empty. Workflow lint for the same commit passed. This test-only correction needs a fresh Core CI; no APK assembly, emulator or actual Android WebView IPC/device test was run.


## 2026-12-04 WebView RPC regression batch

- Core CI #47313868018 passed on b083a76fdc43ca44b3bf39c0d6405e463b817367. JUnit artifact 15830765335 reports 324 tests, 0 failures, 0 errors, 4 skipped. This includes production pipeline tests for CSS → Rhino → WebJS, XPath → Rhino → WebJS and JSONPath → Rhino → WebJS. Workflow lint #47313868070 passed.
- The next audit found request-argument parity gaps against pinned WebJsExtensions: ajaxAwait was using a 15-second default instead of 9 seconds; malformed timeout text failed instead of falling back to the default; malformed Jsoup header JSON failed instead of becoming an empty map; and missing required Jsoup header arguments were accepted. A focused correction and regressions are now pending a fresh CI.
- Core CI remains a host/contract/Rhino test gate only. It does not run APK assembly, Android WebView Messenger/worker IPC, emulator/device acceptance or live-source probes.


## 2026-12-04 Core CI #47315597526 retry result

Retry attempt 2 restored Gradle dependencies successfully and passed contract tests, pinned Rhino artifact verification and extension-source restoration. The bounded Rhino host test step completed its app unit suite: 327 tests, 1 failure, 4 skipped. The only failure exposed Gson Map<String, String> primitive coercion mismatch in WebView Jsoup request headers; fix is prepared in the next commit. No APK assembly or real Android WebView IPC/device acceptance was run.


### CI correction — inherited WebView UI helper test

- Core CI #47318619658: production compilation, contract tests, pinned Rhino artifact verification and extension source restoration passed; app unit-test compilation failed at the new toast callback assertion due to Kotlin generic type inference only. The assertion now specifies `List<Pair<String?, Boolean>>`. No app unit tests executed in the failed run; await a fresh Core CI.


## 2026-12-04 WebView compatibility increment

- Added the pinned `getString(rule, unescape)` overload to the isolated Java bridge and JavaScript facade. Boolean second arguments now control HTML4 entity decoding instead of being stringified and misinterpreted as content.
- Added host regression coverage for decoded/encoded scalar output and the JS dispatch branch. Await Core CI; no APK assembly or real Android WebView IPC/device validation.


## 2026-12-04 Core CI #47320034544 test-source correction

Core CI #47320034544 passed production compilation, contract tests, pinned Rhino artifact restore/checksum, and extension-source restore. It then failed compiling `SourceWebViewScriptInjectionTest.kt`: a JavaScript snippet assertion used a Kotlin single-quoted character literal containing multiple characters. Changed it to a Kotlin string literal; this is a test-source syntax correction, not a production-code failure. A fresh Core CI is required. No APK assembly or Android WebView IPC/device validation was run.


## 2026-12-04 Core CI #47320417259 getString unescape fixture correction

Core CI [#47320417259](https://github.com/xkszds/badcat-legado-client/actions/runs/47320417259) passed production compilation, contract tests, pinned Rhino artifact verification and extension-source restoration. The app unit suite ran 330 tests (1 failed, 4 skipped): `SourceWebViewJavaBridgeContractTest.analyzeRuleGetStringSupportsPinnedUnescapeBooleanOverload` incorrectly used a Jsoup text selector as the raw entity fixture. Jsoup text extraction decodes HTML entities before AnalyzeRule's final `unescape` switch, so the test could not distinguish the overload. Replaced the fixture with a JSONPath-selected string containing literal HTML4 entities; this isolates the final unescape behavior and does not require a production change. No APK assembly or real Android WebView IPC/device validation was run. A fresh Core CI is required.


## 2026-12-04 WebView host-event failure feedback

A valid `upConfig` event with no foreground listener was previously dropped without feedback. The Android foreground client now reports that the current screen cannot apply source UI configuration; listener exceptions also produce explicit failure feedback. This does not implement a consumer or persist/apply the configuration. The regression tests cover absent, successful and failing listeners. The remaining pinned RssJsExtensions UI actions (`searchBook`, `addBook`, `showPhoto`, `open`) are still not wired to app navigation/UI. No real WebView IPC or device validation is claimed.
## 2026-12-04 WebView inherited UI host-action bridge increment

- The JavaScript bridge now exposes pinned RssJsExtensions methods searchBook(key, searchScope?), addBook(bookUrl), showPhoto(src), and open(name, url?, title?, origin?).
- Calls are sent over request-correlated foreground Messenger events using bounded primitive string/null arguments. open route names are allowlisted to login, sort, rss, search, and explore; invalid routes, malformed values, oversized fields and stale request IDs are rejected.
- Missing or failing foreground consumers produce an explicit Toast instead of silent no-op behavior.
- Not complete: app screens have not yet registered actual consumers. The four host APIs are now exposed and safely transported, but they do not yet launch search, add-book/photo dialogs, or the open destinations. upConfig still has no UI consumer. Real Android Messenger/WebView delivery remains blocked by the current validation gate.
- Parent commit de0fba8 Core CI #47322030012 / run #4824 passed the existing contract tests, pinned Rhino artifact/source checks and bounded Rhino host tests. This does not validate the new increment; no APK assembly or device IPC test occurred. Require fresh Core CI before accepting this change.

## 2026-12-04 Core CI #4826 correction

The inherited WebView host-action transport increment at e918482 failed production Kotlin compilation at SourceWebViewHostEvent.kt:117: "$subject处理失败" was parsed as an unresolved identifier. The source now uses explicit braced interpolation. No unit tests or APK assembly ran in #4826; fresh Core CI is required before accepting the transport increment.


## 2026-12-04 WebView addBook consumer increment

- [x] The existing SourceBookActivity registers a foreground listener for addBook(bookUrl). It only adds the book when the event's source ID and URL exactly match the current detail page, using the existing FavoriteBooks store.
- [ ] Other UI callbacks remain open: searchBook, showPhoto, open(login/sort/rss/search/explore), and upConfig. No arbitrary URL lookup or route guessing was added.
- Validation scope: source/book identity policy regression tests are included. This does not prove Android Messenger/WebView IPC or device behavior; keep the existing Core CI gate.


## 2026-12-04 WebView host-action progress

- [x] `addBook(bookUrl)` is consumed only for the exact current source and book on SourceBookActivity.
- [x] `searchBook(key, searchScope)` and `open("search", ...)` now launch the existing SourceSearchActivity; upstream SearchScope's single-source and comma-separated group encodings are preserved and regression-tested, with upstream-compatible all-enabled fallback for unknown scopes.
- [ ] `showPhoto`, `open(login/sort/rss/explore)`, non-detail-page host consumers and `upConfig` remain incomplete or explicitly unsupported until their source identity, destination, and payload contracts are implemented.
- [ ] Actual Android WebView/Messenger IPC and device acceptance remain outside the current Core CI gate.


## 2026-12-04 WebView host UI actions — partial

- [x] `addBook(bookUrl)`: detail-page only; exact active source and exact current book URL required.
- [x] `searchBook(key, searchScope)` and `open("search", ...)`: detail-page only; existing search Activity and upstream source/group scope fallback.
- [x] `showPhoto(src)`: detail-page only; exact active source, absolute credential-free HTTP(S) URL, full-screen tap-to-dismiss preview, bounded image size/dimensions/redirects, source-scoped Cookie lookup per redirect.
- [x] `open("login")`: detail-page only; resolves the upstream `origin` source key (blank means current source) and opens the existing Login UI v2 Activity only. Legacy login pages remain unsupported.
- [ ] `open("explore")`: preserve and implement the upstream custom explore URL contract.
- [ ] `open("sort")`, `open("rss")`, and `upConfig`: implement only after the corresponding destination/model contracts are established.
- [ ] Validate real WebView/Messenger IPC and device behavior after the current stage gate is explicitly lifted.

These checkmarks indicate foreground host code and bounded unit-test coverage only. They do not establish full RssJsExtensions parity or real Android IPC acceptance.


## 2026-12-04 WebView host action continuation

- `open("explore", url, title, origin)` is connected from the detail-page host to SourceExploreActivity. The exact supplied URL is preserved end-to-end and parsed with the EXPLORE rule object; title is displayed as the page title.
- A known origin selects that exact local BookSource. Blank or unknown origin falls back to the current source, matching the pinned upstream DAO lookup fallback.
- Explicit custom explore URLs work even when the normal `enabledExplore` discovery toggle is off, matching upstream direct ExploreShowActivity behavior. Disabled sources remain blocked by the host safety guard.
- The results page supports loading subsequent pages and opens candidates in the existing detail Activity. Service, engine-forwarding and origin-resolution regression tests were added; Core CI for this commit is pending.
- Core CI #4836 passed on `0fc21ba31e8bf4413168f31ad12dbe403725ca36` for contract tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload. It did not assemble an APK or exercise real WebView/Messenger IPC.


## 2026-12-04 Core CI #4840 correction

- Core CI #4840 passed contract tests, Rhino artifact checksum verification and extension-source restoration, then stopped at app production Kotlin compilation because `SourceWebViewExploreRoutePolicyTest.kt` was accidentally stored in `app/src/main/java` while importing `kotlin.test`.
- No app unit tests or bounded Rhino host tests ran; no APK was assembled. The correction moves this policy test to the app test source set and removes the production-source copy. Re-run Core CI before treating the custom explore route as validated.


## 2026-12-04 WebView host-action validation and search-screen consumer

- Core CI #4841 passed for `c4308d20b3871960b05f447b9d64f8e3d931a4cb`: contract tests, pinned Rhino artifact verification, extension-source restoration, bounded Rhino host tests and report upload. Workflow lint #658 passed. This workflow did not assemble an APK or test real WebView/Messenger IPC.
- `showPhoto` is already implemented on SourceBookActivity: it validates the exact source ID, accepts only absolute credential-free HTTP(S), opens a full-screen black FIT_CENTER preview, and uses BookCoverLoader with the source ID so cookies are looked up per redirect URL. The loader has redirect, response-size, image-dimension and bounded-queue limits.
- `open(explore)` is implemented end-to-end for the custom URL and paginated results. `open(login)` supports declarative Login UI v2 only; legacy login pages remain unsupported. `searchBook` and `open(search)` are supported on the detail page.
- The current change adds the host-action consumer to SourceSearchActivity. Search-book actions preserve the supplied search scope; open(search) maps a nonblank origin to the pinned single-source scope; open(explore) forwards the exact custom URL; login is v2-only; photo preview reuses the bounded source-cookie cover loader. addBook is accepted only when source ID and book URL exactly match a candidate in the current displayed result snapshot. Unknown sources and non-visible book pairs fail closed.
- RSS/sort routes remain unsupported because this client has no RssSource/RSS article data model or reader destination. upConfig remains unsupported. Real Android WebView/Messenger IPC remains outside the current validation gate.


## 2026-12-04 WebView search-screen host action implementation (pending CI)

Commit `020d5bf7ca8d92cd6f00fef830e5069f01795996` attaches a host listener to SourceSearchActivity. The listener validates the event source against the currently enabled source snapshot. It supports searchBook with the original scope string, open(search) with keyword/title and optional source origin, custom-URL open(explore), Login UI v2 only, showPhoto through the safe source-cookie image loader, and addBook only for an exact candidate in the visible result snapshot. The Activity dismisses the preview dialog on destruction. Added tests for source validation, scope mapping and exact source/book matching. Await Core CI; no actual WebView/Messenger IPC or device behavior is claimed.

Still unsupported: legacy login page, RSS/sort routes (no RSS source/article model or reader screen), and upConfig.


## 2026-12-04 WebView host-action consumer CI results

- Core CI #4842 passed for `fa2cb56d63035c0861e20bd63c6bee906e3505f9`; Workflow lint #659 passed. Contract tests and app unit tests passed; bounded Rhino host tests and report upload passed. The report artifact was 122,127 bytes. No APK was assembled and no actual WebView/Messenger IPC was exercised.
- Core CI #4843 passed for `d886ce6b06fa243d5f8a5dc729cf4c85171f2083`; Workflow lint #660 passed. Contract tests and app unit tests passed; bounded Rhino host tests and report upload passed. The report artifact was 122,029 bytes. No APK was assembled and no actual WebView/Messenger IPC was exercised.
- SourceSearchActivity now consumes searchBook, addBook for exact visible results, showPhoto, open(search), open(explore), and Login UI v2 open(login).
- SourceExploreActivity now consumes the same bounded host actions; addBook is restricted to loaded results and every event must match the current exploration source. The current source is bound before engine rule execution.
- Remaining UI gaps: legacy login WebView, RSS/sort routes (no RSS model/reader), and upConfig. Do not claim full RssJsExtensions parity or real Android WebView IPC compatibility.


## 2026-12-04 SourceCatalogActivity explore WebView host actions

- The source-catalog utility's manual explore probe now attaches the same request-scoped host event listener pattern used by the search and explore screens.
- It validates every callback against the exact source selected for the probe. searchBook preserves the raw supplied scope; open(search) maps a trimmed origin to the upstream single-source scope; custom open(explore) forwards the exact supplied URL; and open(login) opens only the existing Login UI v2 form after resolving the requested source.
- Unsupported actions (upConfig, showPhoto, addBook, RSS/sort and legacy login) remain fail-closed on this utility screen. No arbitrary URL is resolved into a book and no cross-source event is accepted.
- Added pure policy regressions for source identity, origin-scope normalization and explicit custom explore URLs. Await current-head Core CI; no actual Android WebView/Messenger IPC or device behavior is claimed.


## 2026-12-04 legacy login WebView core increment — pending CI

- [x] Pinned upstream `SourceLoginActivity`, `BaseSource.hasLoginForm()`, and `WebViewLoginFragment` were audited: no login form selects WebView; configured login forms select the native dialog. Login UI v2 remains native; legacy dynamic RowUi remains a separate unsupported branch.
- [x] Added the bounded legacy WebView branch for sources without a login form: source-key-relative loginUrl resolution, static/inline-JS source header evaluation plus saved login headers, source CookieJar import/export including in-process session cookies, and cookie cleanup at browser-session boundaries.
- [x] Added regression tests for branch selection, unsafe URLs, cross-origin credential-header stripping and Cookie attribute seeding.
- [ ] Full legacy RowUi rendering, the complete SourceLoginJsExtensions callback surface, and real Android WebView/Messenger/device acceptance remain open. Core CI is required; this is not full login compatibility.


## 2026-12-04 legacy login WebView CI failure and source correction

Core CI #4846 for `1571f44ff77d7470a7d0125271a85d5f9124867f` failed at production Kotlin compilation: `SourceLoginRoutePolicy.kt:51:33` supplied an OkHttp `HttpUrl` to a String-only predicate. Contract tests and pinned Rhino dependency/source verification passed; bounded Rhino host tests did not execute, and no APK was assembled. The correction converts the resolved URL to its canonical string before validation, accepts underscore in HTTP header token names, validates cookie-name CR/LF characters without excluding ordinary `r`/`n`, and removes a default User-Agent lookup from the IO dispatcher. Regression tests cover the header/cookie cases. The new commit must pass Core CI before this WebView increment advances; legacy RowUi, full callback parity, real WebView IPC and device acceptance remain open.


## 2026-12-04 legacy WebView CookieManager session serialization

- [x] Core CI #4847 passed on `b5474d9308c7f7a926643cf2e76768c8f3874b3b`: production compile, contract tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload.
- [x] Legacy login WebView Activity is now singleTask because Android CookieManager is process-global. Reopening login for another source reuses the Activity, stops the old page, cancels any in-flight source-load job, resets navigation/check state and loads the new source session. This prevents two legacy login Activities from concurrently clearing/reseeding the same CookieManager.
- [ ] Verify source-switch and back-stack behavior on Android API 28+ devices/emulators. Real WebView/Messenger IPC acceptance remains open; current Core CI does not assemble an APK.


## 2026-12-04 legacy login WebView Cookie ownership follow-up

- [x] Core CI #4848 passed for `d4104cb37c75b94d436c4c2f131c341ccfa5c099` (production compile, contract tests, pinned Rhino verification, bounded Rhino tests and report upload); no APK was assembled.
- [x] Cookie writes are bound to a dedicated active-source owner, not the Activity's mutable selected-source field. Source switching syncs the outgoing session before releasing ownership.
- [x] Source switching destroys/recreates the WebView; stale callbacks from the old instance are ignored so they cannot write cookies into the new source.
- [ ] Validate lifecycle/back-stack behavior with real Android WebView on API 28+ and the target vivo device. Core CI does not provide this acceptance.


## 2026-12-05 legacy WebView cookie-owner validation correction

- Commit `7a6915ba7b929c332114d4cf43740cbd6fe7630d` introduced explicit ownership of the process-global WebView CookieManager session and detached-WebView callback identity checks. The branch's Core CI #4849 compiled production code and ran the app unit suite; 364 tests completed, 1 failed, 4 skipped. The only failure was a mistaken test expectation: after activating source-b, deactivation must return source-b before clearing the owner. The production owner behavior was correct.
- The test now asserts the returned source-b ID and verifies the owner becomes null. This correction still requires Core CI. Real WebView lifecycle ordering, redirects, cookie persistence on API 28+, Android IPC and physical-device acceptance remain open; this Core workflow does not assemble an APK.


## 2026-12-05 legacy login WebView check-flow hardening

- [x] Core CI #4850 passed for `42caf0caf16f6d1b5ef33ed87f2c7d061da1dbac`, validating the previous Cookie-owner test correction. This workflow does not assemble an APK.
- [ ] Next host-code batch: unify main-frame network/HTTP/TLS failure state so `onPageFinished` cannot close the Activity after a failed check; reject duplicate check taps; synchronize the current page's source CookieJar before reloading the login URL. Add focused state tests and run one Core CI.
- [ ] Real Android WebView callback ordering, HTTP error behavior, cookie persistence and source-switch lifecycle on API 28+ remain unverified; no phone/device acceptance is claimed.


## 2026-12-05 WebView legacy-login status update

- [x] Legacy login WebView check-flow host state: duplicate check prevention, pre-check Cookie synchronization, main-frame network/HTTP/TLS failure gating, retry/source-reset behavior; Core CI #4851 passed these host-side tests.
- [ ] Preserve main-frame failure text against late WebChrome page-title callbacks; follow-up regression added after #4851 and awaits a fresh Core CI.
- [ ] Legacy RowUi native form compatibility, complete SourceLoginJsExtensions host parity, real Android WebView/Messenger IPC and API 28+ device acceptance remain incomplete.


## 2026-12-05 WebView Java encoding assertion correction

- [x] Core CI #4854 exposed the Kotlin import-order error; follow-up commit `92a90c8f26e03169d75abe1c7eb57607439b81b6` moved Base64 constants below imports.
- [ ] Core CI #4855 (`47395601864`) confirmed Kotlin compilation succeeds, but `:app:testDebugUnitTest` failed one assertion in `RhinoSourceScriptRuntimeTest.exposesOnlyAllowListedSourceJavaHelpers`: the old expected value still assumed ECMAScript `encodeURI` semantics. The pinned Legado implementation uses `URLEncoder` form encoding, so the assertion is updated to expect encoded scheme/slashes/parentheses, `%23` fragments and `+` for spaces.
- [ ] Rerun the single Core CI after this expectation correction. #4855 did not reach the bounded Rhino host test phase beyond the app unit-test task, and did not assemble an APK or verify real Android WebView/Messenger IPC/device behavior.


## 2026-12-05 WebView java.toNumChapter compatibility increment

- Core CI #4856 (run 47396287405) passed on `dd4bb9dbc9bbcb5eccdfb1c4bdd5e7933a8408f0`: integration contract tests, production Kotlin compilation, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload. Despite the historical `assemble-debug` job name, this workflow did not assemble an APK or validate Android WebView/Messenger IPC or a physical device.
- Added the pinned `JsExtensions.toNumChapter(String?)` helper to the allow-listed source Java helper and exposed it through the Android `@JavascriptInterface` bridge. The implementation follows pinned `AppPattern.titleNumPattern` and `StringUtils.stringToInt/chineseNumToInt` behavior, including full-width normalization and the upstream `-1` fallback for unsupported numerals.
- Added regression coverage for Arabic/Chinese/financial numerals, full-width digits, whitespace, unmatched text, embedded chapter matches, null and bridge delegation. Await fresh Core CI; no APK, real WebView IPC or device acceptance is claimed.


## 2026-12-05 WebView Java time-format overload parity

Pinned Legado `JsExtensions` exposes `timeFormat(Long)` and `timeFormatUTC(Long, String, Int)`. The safe helper already had numeric timestamp formatting, but the Android `@JavascriptInterface` bridge exposed only String timestamp overloads. Added the upstream Long overloads while retaining the existing String overloads for compatibility, with regression coverage for epoch-zero formatting and equivalence between overloads. This is a focused Java bridge signature correction; await Core CI and do not infer real Android WebView JavaScript overload dispatch or device acceptance from host tests.


## 2026-12-05 WebView synchronous ajax timeout signature parity

- Pinned Legado `WebJsExtensions.ajax(url, callTimeout: Int = 9000)` exposes a 32-bit integer timeout. The local Android `@JavascriptInterface` bridge had declared the two-argument overload as `Long`, unlike the pinned public method signature.
- Changed the bridge overload to `Int` and added a contract assertion for the JVM-visible method signature plus the forwarded timeout value. The RPC transport continues to serialize the timeout as decimal text and applies its existing bounded timeout policy.
- This is a narrow signature-alignment correction; it does not establish Android WebView JavaScript overload dispatch. Await current-head Core CI; APK assembly, real WebView/Messenger IPC and device acceptance remain separate.


## 2026-12-05 WebView RPC timeout integer-width parity

At pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `ajaxAwait` parses its explicit timeout with `toLongOrNull()`; `connectAwait`, `getAwait`, `headAwait`, and `postAwait` parse with `toIntOrNull()`. The RPC request factory now preserves that per-method distinction. Malformed text and values outside the respective numeric type fall back to the pinned 9000 ms helper default; values that parse successfully still pass through the client's existing 1–120000 ms safety bound. Regression tests cover the Long-versus-Int overflow boundary and valid Int timeout forwarding. This is host-level request-factory validation only; Android WebView/Messenger IPC and device behavior remain unverified.


## 2026-12-05 WebView downloaded-text charset detection

- SourceWebViewDownloadStore now delegates text decoding to SourceWebViewTextDecoder.
- Explicit charset arguments are honored; otherwise UTF-8/UTF-16/UTF-32 BOMs are recognized, then Android ICU android.icu.text.CharsetDetector is used, with UTF-8 as the no-match fallback. Android ICU is available above the project's API 28 minimum and adds no third-party runtime dependency.
- BOM bytes are retained in the decoded string, matching pinned Legado's String(file.readBytes(), charset(charsetName)) behavior rather than silently stripping the marker.
- Host tests cover GBK without BOM through an injected detector, UTF BOM selection, explicit charset precedence and UTF-8 fallback. The Android ICU adapter is compile-checked but still needs API 28+ runtime/device validation.
- This does not yet restore the upstream general getFile() relative-path namespace; local files remain confined to the source-isolated download directory.


## 2026-12-05 WebView charset detector compile correction and online import parity

- Core CI #4861 (run 47403874222) failed at app production Kotlin compilation because android.icu.text.CharsetDetector is not exposed by the configured Android SDK. The new decoder unit tests and bounded Rhino host tests did not execute; no APK was assembled.
- Replaced the unavailable platform API with the eight-file ICU-derived detector subset already used by pinned Legado, preserving per-file notices and recording its Unicode/ICU licenses and local Android-only overload removal.
- Online importScriptAwait now requests raw response bytes and decodes them through the same detector as downloaded local files. The cache namespace is versioned to prevent previously misdecoded script text from being reused.
- Tests now exercise the vendored detector against a GBK fixture plus BOM, explicit charset and empty-input behavior. Android WebView/Messenger IPC and device acceptance remain open.


## 2026-12-05 WebView explicit charset test correction after Core CI #4862

- Core CI #4862 (run 47404856803) passed integration-contract tests, app production compilation, pinned Rhino artifact checksum verification and extension-source restoration, then reported 384 app tests with 1 failure and 4 skipped.
- The only failing test was `SourceWebViewTextDecoderTest.explicitCharsetOverridesBom`. The test combined a UTF-8 BOM byte prefix with GBK text but expected U+FEFF after decoding as GBK. That expectation contradicted pinned Legado: `readTxtFile(path, charsetName)` directly returns `String(file.readBytes(), charset(charsetName))`, so explicit charset wins and all bytes (including the BOM prefix) are decoded as GBK.
- Corrected only the test expectation to compare with `String(bytes, Charset.forName("GBK"))`; production decoding logic was not changed.
- The bounded Rhino host test suite did not complete; no APK, Android WebView/Messenger IPC, emulator or physical-device acceptance was produced. Fresh Core CI is required.
- Remaining WebView compatibility work includes safe source-private relative-path mapping, full AnalyzeUrl/downloadFile type and suffix semantics, and actual Android WebView/Messenger IPC/device verification.

 
## 2026-12-05 WebView download/import AnalyzeUrl defaults and suffix parity

- Pinned `JsExtensions.downloadFile()` constructs `AnalyzeUrl(url, source, coroutineContext)` without overriding retry, so its default is zero. `importScript()` network caching calls the same `downloadFile()` path. WebView download and online import now use a dedicated policy with zero default retries while preserving explicit URL-option retry values within the resolver's existing safety bound.
- File extension fallback now mirrors pinned `UrlUtil.getSuffix()`: remove the custom URL option, query and fragment; accept only a 1–5 character alphanumeric suffix; otherwise use `ext`. Explicit safe `type` remains higher priority. Added focused tests for retry defaults/overrides and suffix handling.
- The current bridge still exposes the asynchronous `downloadFileAwait` / `readTxtFileAwait` / `importScriptAwait` routes, not the full inherited synchronous `JsExtensions` file API (`downloadFile`, `readTxtFile`, `importScript`, `cacheFile`, `deleteFile`, archive helpers). These are open compatibility items; do not mark WebView file compatibility complete.


## 2026-12-05 WebView synchronous source-file API increment — pending Core CI

- Added the inherited synchronous `downloadFile(url)`, deprecated `downloadFile(hex,url)`, `cacheFile(url[,saveTime])`, `importScript(path)`, `readTxtFile(path[,charset])`, and `deleteFile(path)` entry points to the WebView Java bridge.
- Network-backed synchronous helpers use the existing request-correlated foreground RPC and its bounded worker-thread wait; local reads/deletes remain inside the source-hashed private download directory. No broad external-cache path access was added.
- Script cache now supports upstream `saveTime` seconds, including zero/no-expiry and immediate-expiry behavior, while reading legacy plain-text cache files. Added bridge ABI, hex input and TTL tests.
- Base64 data-URI download is now supported for pinned `data:...;base64,` inputs, including the trailing URL-option `type` override. Encoded payloads are capped at 512 KiB and decoded bytes at 384 KiB to keep synchronous Messenger/Binder requests bounded; non-Base64 data URLs remain unsupported.
- Archive helpers (`unzipFile`, `un7zFile`, `unrarFile`, archive content readers) and real Android WebView/Messenger IPC/device validation remain open. Hex input is capped at 512 KiB of characters over IPC; synchronous script results are capped at 512 KiB.
- Core CI #4866 (run 47408065512, commit `e7bdf7c58161880cacc7569ce4d14c46f4ab40b0`) passed integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload. Workflow lint #682 (run 47408065634) also passed. This workflow did not assemble an APK or validate Android WebView/Messenger IPC or a physical device.


## 2026-12-05 Core CI #4865 — bridge test generic annotation correction

Core CI #4865 (run 47407573553, commit 8e311a704245ba8bb1875225f329f2774aa1728e) passed integration-contract tests, production Kotlin compilation, Rhino artifact checksum/source restoration, then failed while compiling the new app unit test at `SourceWebViewJavaBridgeContractTest.kt:243`. Kotlin could not infer the nullable element type for the expected list of RPC argument pairs. Corrected the test's expected value to an explicit `List<Pair<String, List<String?>>>`. No production code change was required. Fresh Core CI and Workflow lint are required.


## 2026-12-05 WebView ZIP archive compatibility increment — pending Core CI

Added bounded ZIP extraction and archive-folder text aggregation to the source-private WebView download namespace. ZIP entries are validated against absolute paths, traversal segments, Windows drive/alternate-stream paths, backslashes, duplicate names, excessive depth, entry count, per-entry expansion and total expansion. Extracted entries are always ordinary files; ZIP link metadata is never followed. The returned folder path is an opaque source-scoped alias, and getTxtInFolder reads only direct regular-file children before deleting that extraction folder. RAR/7z remain fail-closed pending the native AAR ABI and complete bundled-license audit. This increment adds no native dependency and does not widen the upstream external-cache path mapping. Await Core CI and Workflow lint; no Android WebView/Messenger IPC or device validation is claimed.

## 2026-12-05 WebView ZIP test correction and content-reader increment — pending CI

- Core CI #4868 passed production Kotlin compilation and pinned Rhino artifact/source restoration but failed at :app:compileDebugUnitTestKotlin: tests passed ByteArray instead of InputStream to extractZip and used deprecated createTempDir. Corrected test inputs to ByteArrayInputStream and switched to kotlin.io.path.createTempDirectory.
- Fixed ZIP resource accounting: bytes consumed from skipped entries and directory entries now count against per-entry and total decompressed-byte limits; selected-entry reading also accounts for preceding entries and rejects duplicate normalized paths.
- Added getZipStringContent(url,path) and explicit-charset overloads. URL input uses source-aware download RPC and the same-source private binary store; hexadecimal input is strictly validated and capped. Added tests for skipped-entry expansion limits, strict hex input and bridge overload behavior.
- RAR/7z, all archive APIs, Android WebView JavaScript dispatch, Messenger IPC and device acceptance remain open. Await fresh Core CI and workflow lint.

## 2026-12-05 WebView ZIP content-reader follow-up

- [x] Core CI #4869 (run 47413325215, commit `6609c61f7f3f7360b273b7b4fbbc76b98c54ac3b`) passed contract tests, production compile, app unit tests, pinned Rhino verification, bounded Rhino host tests and report upload. Workflow lint #686 passed. This workflow did not assemble an APK or test Android WebView/Messenger IPC/device behavior.
- [x] Pinned `getZipByteArrayContent()` uses `isAbsUrl()` before `AnalyzeUrl`; Base64 `data:` URI is therefore routed as URL input, not hex. The local ZIP text helper now forwards `data:` through the existing bounded source-aware `downloadFile` RPC and same-source private binary store, with a bridge regression test.
- [ ] The follow-up data-URI routing change still awaits Core CI and lint. RAR/7z native support, broader AnalyzeUrl scheme semantics, real WebView JS dispatch, Messenger IPC and API 28+ device acceptance remain open.


## 2026-12-05 WebView archive follow-up

- Core CI #4874 and Workflow lint #691 passed for HEAD 7cfed8b5e222f9f0b522922e51392dbc7fe2d83e. Core CI validates contract/host tests and Kotlin compilation only; it did not assemble an APK or validate real WebView/Messenger IPC.
- ZIP bridge support remains partial and bounded, including Base64 data: URL dispatch and ZIP text extraction.
- RAR/7z extraction and text readers remain open. Native dependency review is incomplete (bzip2 and zstd license retrieval, per-file source review and published AAR ABI contents still need verification); do not enable these formats yet.


## 2026-12-05 WebView synchronous importScript data-URI follow-up

- Corrected the inherited synchronous `importScript(path)` dispatch for Base64 `data:` URLs. These are absolute AnalyzeUrl inputs, not local source-private paths. The bridge now uses the existing bounded `downloadFile` RPC and then reads the downloaded bytes through the current source-private text decoder.
- Added a bridge contract regression covering the data-URI download dispatch and subsequent same-source file read. Await Core CI and Workflow lint; no Android WebView/Messenger IPC or device validation is claimed.


## 2026-12-05 Core CI #4885 — importScript data-URI test typing correction

Core CI #4885 (run 47417273543, commit `9ff1770afd3b571d0d0529a8778263f9eb9dbb43`) passed integration contract tests and production Kotlin compilation, then failed while compiling app unit tests at `SourceWebViewJavaBridgeContractTest.kt:782`: Kotlin could not infer the nullable generic type for the expected RPC-call list. The production bridge code compiled; the failure was in the new regression assertion. The assertion now explicitly declares `List<Pair<String, List<String?>>>` in commit `6475dd8210e32dfdf5e68d54525af7aff56c109c`. Fresh Core CI and workflow lint are required before treating the data-URI change as validated. The failed run did not complete app unit tests or bounded Rhino host tests and did not assemble an APK.


## 2026-12-05 WebView override-URL capture status

- [x] Added the Promise-based `webViewGetOverrideUrlAwait(html, url, js, overrideUrlRegex, cacheFirst, delayTime)` adapter using the isolated nested WebView. Matching HTTP(S) navigation is intercepted and its full URL is returned; bounded full-match regex validation rejects invalid/oversized patterns.
- [x] Core CI #4897 (run 47420456453, HEAD `88bda40874093d05ef9b602600f8ee9fd26f2f15`) passed integration contracts, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload. Workflow lint #714 (run 47420456344) passed.
- [ ] Exact synchronous `webViewGetOverrideUrl` ABI, verification-code user interaction, Android WebView JavaScript dispatch, Messenger IPC and API 28+ device acceptance remain incomplete. `ajaxAll` / `ajaxTestAll` now have a bounded host-side batch implementation; see the 2026-12-05 batch compatibility entry below. This Core workflow did not assemble an APK.


## 2026-12-05 WebView ajaxAll / ajaxTestAll batch compatibility increment

- [x] Added synchronous \`java.ajaxAll(urlList, skipRateLimit)\` and \`java.ajaxTestAll(urlList, timeout, skipRateLimit)\` bridge/RPC routes. The batch runner validates JSON input, URL count/length, concurrency, per-response size and total Messenger payload size; result order follows input order.
- [x] Batch requests now run through the shared source-aware \`SourceHttpGateway\` and bounded source Rhino runtime. Supported paths include \`@js\` URL preprocessing, URL-option \`js\` / \`bodyJs\`, and \`type\` binary response hex encoding. URL-option \`timeout\` maps to OkHttp read timeout; the explicit \`ajaxTestAll\` timeout maps to call timeout. The AnalyzeUrl batch default retry count is zero.
- [x] \`ajaxTestAll\` network errors are converted to synthetic \`200 OK\` StrResponse records with the pinned negative \`callTime\` error mapping; ordinary \`ajaxAll\` failures remain failures. The JS facade exposes the common StrResponse methods and a Response-like raw facade.
- [ ] Embedded default-selector URL expressions still fail closed in the batch evaluator and require the active AnalyzeRule selector context to be wired through.
- [x] URL option `webView=true` is routed from the foreground batch RPC through the dedicated active-service nested WebView child channel (host implementation; Android IPC/device acceptance remains open).
- [ ] The `raw()` facade remains a read-only metadata snapshot rather than a live OkHttp `Response`/`ResponseBody`; nested network/cache/prior-response and final Request metadata are now captured, but live streaming/socket semantics are intentionally not exposed.
- [ ] Android WebView JavaScript-interface dispatch, Messenger IPC, API 28+ runtime and physical-device acceptance remain unverified. No APK was assembled by the Core workflow.
- [x] Core CI #4924 (run 47429127468, commit \`71cfaf25ae3bfdcb5f1bbba7b45ada209a9784c7\`) passed contract tests, app unit tests, pinned Rhino JAR checksum verification, 12 extension-source restoration, bounded Rhino host tests and report upload. Workflow lint #741 (run 47429127478) passed.

 
## 2026-12-05 nested WebView batch IPC implementation — pending validation

- [x] Added the dedicated foreground-to-active-service batch-child IPC path for `ajaxAll` / `ajaxTestAll` URL-option `webView:true`; nested children do not enter the ordinary request queue.
- [x] Added child-specific request context, result-file handoff, CookieJar acknowledgement, cancellation and the existing two-child concurrency bound. The batch executor now routes WebView URL options through this adapter.
- [x] Added a host regression asserting that a batch URL with `webView:true` invokes the nested adapter and does not call ordinary HTTP transport.
- [ ] Await Core CI and Workflow lint. Do not call this Android runtime verified until the service Messenger path, WebView callbacks and CookieJar round trip are exercised on API 28+; physical-device acceptance remains open.

## 2026-12-05 Core CI #4932 — nested batch IPC continuation type correction

- Core CI #4932 (run [#47438945230](https://github.com/xkszds/badcat-legado-client/actions/runs/47438945230), commit `6e856ef168094124fc65d366facee4e20f33ba0d`) passed integration-contract tests and pinned Rhino artifact/source restoration, then failed during `:app:compileDebugKotlin`.
- The compiler inferred the nested batch `suspendCancellableCoroutine` continuation as `CancellableContinuation<EngineResult.Failure>` from the failure-only resume branch, conflicting with the stored `EngineResult<SourceHttpResponse>` continuation map. Added the explicit generic type `EngineResult<SourceHttpResponse>`; no test or runtime result was produced by the failed run.
- Workflow lint #749 (run [#47438945219](https://github.com/xkszds/badcat-legado-client/actions/runs/47438945219)) passed for the prior commit. The explicit generic correction and subsequent lifecycle-cleanup adjustments require a fresh Core CI and lint.


## 2026-12-05 nested WebView batch IPC validation

- [x] Core CI #4933 (run [#47439350454](https://github.com/xkszds/badcat-legado-client/actions/runs/47439350454), HEAD `c45fa19f49759f0d08a3a9d76b3cb63e70c4560a`) passed integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload.
- [x] Workflow lint #750 (run [#47439350396](https://github.com/xkszds/badcat-legado-client/actions/runs/47439350396)) passed on the same HEAD.
- [ ] These workflows did not assemble an APK or exercise Android WebView callbacks, JavaScript-interface dispatch, Messenger IPC, emulator behavior or API 28+ device acceptance.

## 2026-12-05 synchronous WebView override-URL ABI implementation — pending CI

- Added the pinned `JsExtensions.webViewGetOverrideUrl` 4-, 5- and 6-argument synchronous Java bridge overloads, preserving default `cacheFirst=false` and `delayTime=0` semantics.
- The synchronous RPC now routes through the active parent's dedicated nested-WebView child channel rather than re-enqueueing a top-level request. Child requests carry the regex/cache policy, source request context and CookieJar snapshot; the existing child cancellation, timeout, origin-filtered headers and CookieJar acknowledgement remain in force.
- The nested service now waits for a matching main-frame URL interception rather than incorrectly returning the initial page's outerHTML when no match occurs, matching the pinned BackstageWebView completion behavior.
- Added bridge overload/argument regression coverage. Await Core CI and Workflow lint; this host/contract implementation is not Android WebView/Messenger IPC or API 28 device validation.

## 2026-12-05 WebView StrResponse.raw() metadata increment — pending CI

- Captures immutable OkHttp response-chain metadata before the response is closed: final response code/message/protocol/headers, actual final-hop request URL/method/headers/body length/type, response body length/type, send/receive timestamps, and bounded network/cache/prior-response metadata.
- Carries that metadata through the batch StrResponse record and exposes nested `raw().networkResponse()`, `cacheResponse()`, `priorResponse()`, request metadata and timestamps in the JavaScript facade. The Kotlin raw-response helper also exposes the retained metadata without exposing sockets or streams.
- Added a local redirect fixture for the actual OkHttp prior-response chain and batch serialization coverage for POST request details and a prior 302.
- Core CI #4934 (run [#47440702918](https://github.com/xkszds/badcat-legado-client/actions/runs/47440702918), HEAD `cea376b26a544cc0041ca06457f78752aa48e4f7`) passed contract tests and pinned Rhino restoration/checksum verification, but stopped before app tests because Maven Central returned HTTP 429 while Gradle resolved the Kotlin Android plugin. This is an external dependency rate-limit failure, not a test assertion or Kotlin source diagnostic. Workflow lint #751 passed.
- [ ] Fresh Core CI for this metadata increment is pending. No Android APK, WebView JavaScript-interface dispatch, Messenger IPC or API 28+ device acceptance is claimed.

## 2026-12-05 Core CI #4935 — redirect fixture correction

- Core CI #4935 (run ID 47441968023, commit `ac38fe393c767224b3c112985f515d2a3de9a18b`) compiled the integration-contract production and test Kotlin sources, then ran 536 contract tests with one failure in the newly added local redirect fixture.
- The fixture emitted literal backslash-r/backslash-n text instead of HTTP CRLF delimiters, so the local server response was malformed and the transport returned a network failure before the assertions. This is a test-fixture defect, not a production metadata implementation failure. The fixture is corrected to emit actual CRLF; rerun on the next commit.
- Workflow lint #752 passed. No app test suite, APK or Android WebView/Messenger/device validation ran after the contract test failure.

## 2026-12-05 WebView raw-response metadata validation and next helper ABI increment

- [x] Core CI #4937 (run [#47442754718](https://github.com/xkszds/badcat-legado-client/actions/runs/47442754718)) passed the response-chain metadata/facade increment on HEAD `fccfcd4d0bf5e76f9451b4b571db9d806078d382`; Workflow lint #754 (run [#47442754712](https://github.com/xkszds/badcat-legado-client/actions/runs/47442754712)) passed.
- [x] Batch StrResponse raw metadata now preserves bounded network/cache/prior-response snapshots, actual final-hop Request metadata and timestamps. It remains a read-only snapshot, not a live OkHttp ResponseBody/socket.
- [ ] Add synchronous inherited `webView()` and `webViewGetSource()` helper ABI through the active nested WebView channel, including source-URL regex capture, cache-first and delay options. Current host implementation and regression coverage are pending Core CI.
- [ ] Real Android WebView JavaScript dispatch, Messenger IPC, API 28+ runtime and physical-device acceptance remain open; #4937 did not assemble an APK.

- [ ] Follow-up review on commit `740c55e` found the synchronous service RPC allowlist still rejected all three nested WebView helper names before foreground dispatch. The allowlist and bounded argument policy are corrected in the next commit; do not treat the initial bridge increment as runtime-wired until that correction passes CI.


## 2026-12-05 WebView batch URL-option correction

- [x] Host-side ajaxAll / ajaxTestAll URL-option webView=true routes through the active parent session's dedicated nested WebView IPC adapter. GET and POST preloading are covered; the regression fixture also checks webJs and webViewDelayTime forwarding.
- [ ] Embedded default-selector URL-template semantics, verification-code UI interaction, real Android WebView JavaScript bridge dispatch, Messenger IPC and API 28+ device acceptance remain incomplete. A passing host test does not close these runtime gates.


## 2026-12-05 interactive WebView verification-code increment

- [ ] Pinned `JsExtensions.getVerificationCode(imageUrl)` now has a synchronous Java bridge entry and request-correlated foreground RPC path. The detail, search and explore screens provide a source-validated image/code dialog; submitted text resumes the blocked RPC, while cancellation/dismissal fails the RPC so the source script does not continue with an invented value.
- [ ] Regression coverage asserts the exact bridge method and RPC argument. Core CI and Workflow lint for this increment are pending. Android WebView JavaScript-interface dispatch, Messenger callback delivery, cancellation under real process/activity lifecycle, and API 28+ device acceptance remain unverified.


## 2026-12-05 WebView verification-code first compile failure and correction

- Core CI #4943 (run [#47446718232](https://github.com/xkszds/badcat-legado-client/actions/runs/47446718232), HEAD `a1eac7c2e381d920ba79272fb3ed6d87bf3e96d8`) passed integration-contract tests, pinned Rhino artifact checksum/source restoration, then failed at app production Kotlin compilation: `SourceVerificationDialog.kt` used unresolved `EditText.singleLine`; the Android property is `isSingleLine`. No app unit tests or APK/device tests ran after that compiler failure.
- Workflow lint #4942 (run [#47446718132](https://github.com/xkszds/badcat-legado-client/actions/runs/47446718132)) passed. The property typo is corrected in the next commit; fresh Core CI and lint are required.
- The verification-code UI/RPC increment is still pending runtime validation. Do not claim the complete WebView bridge is finished; startBrowser/startBrowserAwait and API 28+ Android WebView/Messenger validation remain open.


## 2026-12-05 AnalyzeRule nested interpolation prefix correction — pending CI

- Pinned `AnalyzeRule.SourceRule.isRule()` recognizes nested `{{...}}` rule expressions beginning with `@`, `$.`, `$[`, or `//`; a single leading slash is not a nested-rule marker.
- Removed the local extra single-slash classification. This prevents valid JavaScript regex literals such as `{{/foo/.test('foo')}}` from being sent to the selector parser instead of the Rhino evaluator. Added a focused dispatch regression.
- Await Core CI; do not mark the broader AnalyzeRule/WebView compatibility workstream complete.


## 2026-12-05 WebView startBrowser foreground UI increment — pending CI

- Added the pinned `JsExtensions.startBrowser(url, title[, html])` bridge overloads as a request-scoped foreground action. The detail, search and explore hosts now open the existing source-isolated WebView login surface in a generic browser mode, preserving the source CookieJar and source request headers.
- The host action accepts only credential-free HTTP(S) URLs, caps URL/title/preloaded HTML sizes, and rejects script/data schemes. Preloaded HTML is loaded with the requested URL as its base; normal requests load the URL. The browser mode provides back navigation and a completion action, and saves source cookies on exit.
- Added bridge ABI and host-action policy tests. This is only the non-blocking `startBrowser` overload family; `startBrowserAwait` result/refetch semantics remain open. Await fresh Core CI; no Android WebView/Messenger/device acceptance is claimed.


## 2026-12-05 WebView validation checkpoint after Core CI #4946

- Re-read all six required project instruction/baseline files at HEAD ffdd14afa68d75b50717285500aa09902baad07c before continuing.
- Core CI #4946 failed at app unit-test compilation only: SourceWebViewJavaBridgeContractTest.kt:68 had a Kotlin nested generic inference error. Production Kotlin compilation and earlier contract/Rhino artifact restore steps succeeded; bounded Rhino host tests did not run. The fixture is corrected with an explicit nullable generic type; wait for a new CI.
- Current WebView scope remains partial: non-blocking startBrowser is present; startBrowserAwait must still implement the three pinned overloads, UI result/URL/body return, cancel/timeout/parent teardown, and the refetchAfterSuccess ordinary HTTP refetch path. Do not claim it complete until these behaviors and tests exist.


## 2026-12-05 Core CI #4947 regression-test correction

- Core CI #4947 passed production Kotlin compilation and the pinned Rhino restore/checksum steps, but failed 1 of 424 app unit tests: the regex-literal interpolation test expected the JavaScript evaluator output to be returned directly as extracted text. Upstream AnalyzeRule first evaluates the interpolation and then parses its returned string as the active rule, so the test fixture was wrong.
- Corrected the fixture to return p@text, asserting extracted page text Result and the exact expression /foo/.test('foo') received by the JavaScript evaluator. This preserves the intended regression: a single leading slash is not an XPath/nested-rule prefix.
- Rhino host tests did not run; fresh Core CI required. No APK or device test is claimed.

## 2026-12-05 WebView startBrowserAwait end-to-end increment — Core CI #4949 passed; device validation pending

- Added the three pinned startBrowserAwait(url, title[, refetchAfterSuccess[, html]]) bridge overloads and a rule-mode JavaScript facade that hydrates the returned JSON into the existing StrResponse facade.
- Added a request-correlated foreground browser-await callback. The existing source-isolated login/browser Activity now returns the final HTTP(S) URL and rendered outerHTML when the user taps 完成, flushes WebView cookies and merges the final URL's cookies into the selected source CookieJar before resuming the blocked RPC.
- Browser dismissal, Activity destruction, parent RPC cancellation and continuation cancellation terminate the wait and close the pending browser UI. Browser UI use is serialized; same-source/same-origin default-refetch requests share a flight, and followers skip a second UI and refetch.
- Default refetchAfterSuccess=true with no supplied HTML now uses the original URL through SourceHttpGateway with useWebView=false and the pinned zero-retry default. Explicit non-refetch and supplied-HTML calls return the browser page as a StrResponse-shaped record.
- Added host tests for overload argument/default parity, JavaScript facade wiring, same-origin flight coalescing and forced ordinary-HTTP refetch despite a webView=true URL option. Browser HTML and serialized StrResponse payloads are bounded to protect Messenger/Binder transactions.
- Core CI #4949 and Workflow lint #766 passed on commit 9b4d8abc. Core CI completed contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and Debug APK assembly. Android WebView JavaScript-interface dispatch, Messenger IPC, API 28 emulator/device behavior and real-site verification remain unverified.

## 2026-12-05 WebView verification browser milestone

- `startBrowserAwait` overloads, JS `StrResponse` hydration, request-correlated foreground UI, source CookieJar synchronization, ordinary HTTP refetch, cancellation cleanup, serialized browser UI and same-origin coalescing are implemented in commit `9b4d8abc`.
- Core CI #4949 and Workflow lint #766 passed on that commit, including Debug APK assembly. This is host/CI validation only; real Android WebView JavaScript-interface dispatch, Messenger IPC, API 28 emulator/physical-device behavior and real-site challenge flows remain open.
- The follow-up now being prepared aligns flight-key source type/URL-option normalization and upstream cancellation/failure semantics; it is pending its own CI.

## 2026-12-05 WebView foreground-host coverage expansion — pending CI

- Added source-validated foreground listener support to SourceChapterActivity chapter-content requests and SourceCatalogActivity exploration requests.
- Both now route getVerificationCode, non-blocking startBrowser, and cancellable startBrowserAwait through the existing source-isolated browser/dialog UI.
- Core CI #4950 exposed a test-harness issue in the ordinary-failure flight test (structured-concurrency parent cancellation); the test is corrected with supervisorScope. Await a fresh Core CI before claiming this increment validated.

## 2026-12-05 WebView terminal cancellation and Activity lifecycle follow-up

- Added terminal failure delivery for cancelled synchronous WebView RPCs, race-safe registration for the singleTask browser Activity, and pinned Legado browser result fallback/empty-body semantics. The previous foreground-host coverage expansion for SourceChapterActivity and SourceCatalogActivity is already in HEAD `99a940b`.
- Added focused regression tests for RPC waiter release, Activity registration races and browser result validation. This follow-up is pending commit/CI; actual Android WebView JavaScript-interface dispatch, Messenger IPC, API 28+ emulator/device and real-site challenge flows remain acceptance gates.


## 2026-12-07 Core CI #5263 compile failure correction

- [x] Identified exact production compile break in `SourceWebViewHostEvent.kt`: malformed MIME regex literal caused syntax errors and cascading unresolved `SourceWebViewHostEventDelivery` references.
- [x] Restored the MIME type token regex as a single raw Kotlin string.
- [x] Moved the OPEN_URL policy test methods back inside `SourceWebViewHostEventPolicyTest`; they had been placed after the class terminator.
- [ ] Re-run Core CI on the correction commit. Do not claim APK assembly or Android validation until the new run completes.


## 2026-12-14 Core CI #5264 — test-source syntax failure isolated

- Re-inspected the actual job log for run [#47734383019](https://github.com/xkszds/badcat-legado-client/actions/runs/47734383019), commit `d13391488c9218c18cb7410600d5c23b7ece80aa`.
- The earlier checklist note describing this as a bounded Rhino host-test failure was inaccurate. The real failure occurred at `:app:compileDebugUnitTestKotlin`: `SourceWebViewHostEventPolicyTest.kt:97` reported `Syntax error: Missing '}'`.
- Production Kotlin compilation completed, and integration contract tests plus pinned Rhino artifact checksum/source restoration passed. App unit tests did not start; bounded Rhino host tests did not run; no APK was assembled.
- Restored the missing closing brace for `SourceWebViewHostEventPolicyTest`. This is a test-source syntax correction only; it is not validated until a fresh Core CI passes.

## 2026-12-14 upstream Legado source/architecture recheck

- Checked the current public `LegadoTeam/legado` master tree and its `LICENSE` and `settings.gradle`. The upstream license file is GNU GPL version 3.
- Current upstream Gradle settings show a local `third_party/maven` repository scoped to `org.htmlunit:htmlunit-core-js`, Google repositories restricted to Android/Google/AndroidX groups, JitPack restricted to `com.github.*`, and Maven Central. Plugin setup includes the R8 release repository and R8 9.1.29 buildscript dependency.
- Upstream currently has `app`, `modules/book`, and `modules/rhino` directories. The local integration project is not a full upstream app import: its `settings.gradle.kts` includes `:app`, `:integration-contract`, and `:legado-rhino`. Treat the latter as a pinned runtime compatibility component, not evidence that upstream app/data/UI modules are integrated.
- GPL-3.0 corresponding-source and build/notice obligations remain release blockers. This audit does not change the pinned upstream revision or dependencies.
