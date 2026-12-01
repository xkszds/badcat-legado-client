# Runtime-3.2f.40：登录凭据同站隔离实现登记

- 登记日期：2026-11-30
- 实现分支：fix/runtime-3.2f.40-login-origin-guard-20261130
- 基线分支/提交：main @ 26bb1ce0a5f9ff23289271994913d5c13fc06675
- 上游 Legado：330e606c4d57e08adc056ff8ab7a4132c784da9（GPL-3.0）
- 状态：实现范围已登记；生产代码尚未修改；不得将本登记视为修复完成。

## 本次允许的唯一生产范围

只处理 R39-01：保存的 source login headers 在 HTTP 请求前的站点资格判断，以及该判断所需的最小回归测试。不得在本任务顺便启用动态 header、改 Cookie 数据模型、改 UI 或修改原版 APK。

## 安全策略

1. 书源站点与目标请求 URL 均须成功解析为合法 HTTP/HTTPS URL。
2. 以 Public Suffix List 计算 registrable domain（eTLD+1）；仅当两者 eTLD+1 相同才允许自动附加保存的 login headers。
3. 无效 URL、缺失 host、IP literal、无法识别的 public suffix、非 HTTP(S) scheme 一律 fail-closed：不自动附加保存的 Authorization/Cookie 等登录头。
4. 不使用字符串后缀判断域名；必须覆盖 example.com.evil.test、evil-example.com、子域、大小写、尾点、IDN/punycode、公共后缀（如 co.uk）和 IP 地址。
5. 明确区分自动保存的 login headers 与书源规则显式配置的 per-request URL option headers。此任务只阻止自动登录头跨站注入，不删除用户在规则中明确配置的请求头。
6. 检查 HTTP transport 的每跳重定向行为。跨 registrable domain 的 301/302/303/307/308 不得转发自动登录凭据；不能只凭 OkHttp 默认行为推断安全，必须以真实 transport 测试证明。若当前 transport 无法逐跳保证，采用不跟随跨站跳转并返回可诊断结果的 fail-closed 策略。
7. 不得记录登录头、Cookie、Authorization 或 loginInfo 明文。

## 必须修改/测试的范围

- app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt
- app/src/test/kotlin/app/badcat/client/runtime/SourceLoginSessionTest.kt
- 仅当逐跳重定向保护确实需要时，最小修改 OkHttpSourceRequestClient 及其专属测试；不得扩大到其他网络 helper 的语义变更。
- 新增纯函数/单元测试可放在现有 Android/JVM 测试结构中；PSL 解析依赖必须有明确版本、许可证和离线构建可用性审查。

## 验收测试

- 同 eTLD+1 的书源与子域请求：按策略允许自动登录头。
- 不同 eTLD+1、第三方 CDN、相似后缀域名：不得携带自动登录头。
- co.uk 等多段公共后缀、IDN、尾点、大小写、IP literal、非法 URL、非 HTTP scheme：结果符合 fail-closed 规则。
- URL option 显式 header 仍按既定规则传递，且大小写不敏感；本任务不得悄悄改变现有优先级。
- 301/302/303/307/308 跨站重定向：Authorization/Cookie 不泄漏；同站重定向行为有独立断言。
- 其他 sourceId 的登录态完全隔离。
- 日志脱敏测试不得出现任何凭据值。
- API 28 与 API 35 CI 测试通过；两条已知书源 search→detail→TOC→content 回归通过。
- Android Debug APK 构建成功后才可登记候选产物；设备安装/启动另行验证。

## 回滚点与边界

- 回滚点：本分支起点 26bb1ce0a5f9ff23289271994913d5c13fc06675。
- 仅在本分支实现和验证；不直接 cherry-pick 旧 integration 分支代码，因为其 CookieJar 数据模型与 main 不同。
- 若 PSL 依赖无法在现有依赖策略下安全、离线、可重建地使用，则停止并记录阻塞，不以简单 host 字符串后缀比较替代。
- 本次安全修复不改 minSdk；最终交付工程的最低 Android API 必须不低于 28。当前 main 的 minSdk=26 与该交付约束不一致，需在独立兼容性任务中调整并验证，不得把当前值误认为最终要求。
- 不修改、覆盖、重签原版坏坏猫 1.5.0.5 APK，不接触其用户数据，不绕过 native/签名校验。
- 本任务不改变 Legado GPL-3.0 源码分发义务；任何后续分发仍须提供对应完整源码、构建脚本和修改/版权/许可证声明。

## 当前已核实的基线事实

- 当前 main 的 SourceLoginSessionRequestClient.execute() 只按 sourceId 读取 login headers，并合并到该 sourceId 的每个请求，没有校验 request URL。
- 当前测试验证 sourceId 隔离和 header 名大小写合并，但未覆盖同 sourceId 跨域请求。
- 当前 app 使用 OkHttp 5.4.0；是否能安全逐跳处理自定义 Authorization/Cookie 必须从实际 transport 和测试验证，不得猜测。
- 当前 app/build.gradle.kts 的 minSdk=26；本任务不得擅自调整。
- 本登记本身未修改生产代码、测试代码或 APK，也未运行测试/CI。

## 执行顺序

1. 检查当前 OkHttp transport 的 redirect/cookie/header 实际路径与依赖树。
2. 确定并固定 PSL 解析实现及许可证；若无法确认，停止。
3. 实现请求初始 URL 同站门禁和必要的逐跳重定向凭据保护。
4. 补齐上述回归矩阵，执行 API 28/35 CI 与两条真实书源回归。
5. 只有全部通过才将 R39-01 标记为完成；动态 header（R39-02）仍保持 NO-GO，另行登记。


## 追加的 transport 代码核对（2026-11-30）

本轮继续读取了 `SourceHttpRequest`、`OkHttpSourceRequestClient`、`SafeRedirectInterceptor` 和持久 CookieJar，发现实现时必须处理以下结构性事实：

- `SourceHttpRequest` 当前只有 `sourceId` 和目标 `url`，没有书源定义的 origin/base URL。因此 `SourceLoginSessionRequestClient` 无法仅凭当前 request 判断“目标是否与书源同站”。实现时必须从已解析的 `BookSource.bookSourceUrl` 显式传递不可变的 `sourceBaseUrl`（或以等价、可验证的方式提供 origin）；禁止猜测 sourceId 是 URL 或从任意目标请求反推书源 origin。
- 当前 OkHttp transport 的 `SafeRedirectInterceptor` 只阻止不安全 scheme、userinfo 和 HTTPS 降级，并未阻止携带手工 Authorization/Cookie header 的跨 registrable-domain 跳转。它是 network interceptor，可观察每次网络响应；应增加专门测试证明跨站 redirect 在 follow-up 前被拒绝，或采用经验证的逐跳清理方案。
- 登录头 JSON 可能包含显式 `Cookie`。由于它作为普通 request header 注入，不能假设 OkHttp CookieJar 的 domain/path/secure 匹配会替它做隔离。实现必须把自动登录 Cookie 与普通登录头区分，并避免将 Cookie 字符串当作不受作用域限制的通用 header 转发。
- OkHttp 5.4.0 的 `HttpUrl.topPrivateDomain()` 是公开 API，使用 OkHttp 内置 Public Suffix List；IP 地址、公用后缀和无法计算 eTLD+1 的 host 返回 null。可优先复用此 API，避免新增 PSL 依赖，但必须在锁定的 5.4.0 实际构建与测试中验证。参考：[OkHttp 5.x API](https://lysine.dev/okhttp/5.x/okhttp/okhttp3/-http-url/top-private-domain.html)。
- `SharedPreferencesSourceCookieJar` 按 sourceId 隔离并保留 Cookie 的 domain/path/secure/hostOnly/expiry 属性；本任务不迁移其存储模型，也不把登录 header 中的 Cookie 自动写入/清除 CookieJar（那属于 R39-04，需单独设计）。

因此，最小实现范围必须在 `SourceHttpRequest` 增加经来源确认的 `sourceBaseUrl` 并由 request factory 传递；只改 `SourceLoginSessionRequestClient` 的目标 URL 判断是不充分的。此项属于 R39-01 的必要接口改动，不代表动态 header 或 CookieStore 兼容已获准实现。


## 2026-11-30 implementation increment

The following code changes are now committed on this isolated branch:

- `SourceHttpRequest` carries the original `sourceBaseUrl` and a separate `automaticLoginHeaders` map. Both fields are appended after existing constructor fields to preserve positional call compatibility.
- `SourceRequestFactory` copies `BookSource.baseUrl` into every request; it does not infer origin from the request URL or source ID.
- `SourceLoginSessionRequestClient` no longer merges saved credentials into ordinary request headers. It places them in the dedicated automatic-header field.
- `OkHttpSourceRequestClient` attaches an internal request tag and `SafeRedirectInterceptor` scopes automatic headers on every network exchange using OkHttp 5.4.0 `HttpUrl.topPrivateDomain()`. This uses the pinned OkHttp Public Suffix List and adds no third-party PSL dependency.
- If the source URL, host, IP/public-suffix lookup or target URL cannot yield a registrable domain, automatic credentials are not added. Matching eTLD+1 allows source subdomains. On a cross-eTLD+1 redirect, automatic Authorization/Cookie/custom login headers are removed on the follow-up exchange. Explicit request headers remain separate and are restored if they share a header name with saved login credentials.
- Tests were added for subdomains, deceptive suffixes, unrelated hosts, `.co.uk`, IDN/punycode, IP/public suffix/invalid origins, cross-site follow-up credential removal, explicit-header restoration and source-base URL propagation.

### Current verification state

- Production and test source edits: committed.
- CI workflow: branch added to the existing push filter so a branch push can run the repository's Android build workflow.
- Tests: authored; execution result has not yet been observed.
- Build/APK/device: not verified in this increment.
- The PSL behavior for unknown TLDs must not be overstated: OkHttp's API exposes registrable-domain lookup, but it does not provide a separate “unknown TLD” status. Public suffix and IP cases are explicitly fail-closed.
- The redirect unit test exercises the same per-exchange header-scoping function used by the network interceptor; an actual end-to-end redirect transport fixture is still desirable before closing R39-01.
- Dynamic headers remain NO-GO. CookieJar storage semantics remain unchanged.


### Commit and CI handoff record

- Contract/request model and source-base propagation: `d847c06e0e498eeb0232f7d9c8f955a02d7a991a`, `0b6a75016635ee651c41c6009eceb6226083f330`.
- Login-session separation: `9e1b8aef4f204a9c0efd76742e5b774654ef7404`.
- Per-exchange PSL guard: `69f5cc1a926b03b14ce9302ba03ca7f866d7f572`.
- Regression tests: `2c7aa9fca199bb766072f57595ffc37631a90ee2`, `a2cd1d9175da697df8b4628d65c1c7b20cabd88c`, `9a49951e95af510b7b63467dcaf3b27d53218a5e`.
- Workflow branch filters: `3c26e474e8508d7fea795c09c15d0033847c374a`, `114c33f1e3adf58306a2d86829ee1cb4f26fbb4c`.
- This branch is 16 commits ahead of `main`, with no divergence behind it at the last compare.
- GitHub combined status for the latest inspected documentation commit returned no status checks; commit-associated workflow lookup returned no runs. A draft PR creation attempt was denied by the GitHub integration (403), so it did not start PR CI.
- Therefore compilation, test execution and APK assembly remain **unverified**. Do not merge or mark R39-01 complete based on authored tests alone.


## 2026-11-30 follow-up: credential-origin hardening and CI verification

The initial redirect review exposed a second credential path: explicit URL-option headers such as Authorization, Cookie and custom API/session tokens must not be restored after a cross-origin redirect merely because they were distinct from saved login headers. The implementation has been tightened:

- The request context records the original request URL.
- Conventional and custom credential-like explicit headers are removed on every exchange and restored only when the exchange remains on the exact original origin (scheme, host and port).
- Saved automatic login headers remain governed by the source-base registrable-domain policy. Non-credential headers such as Accept retain normal redirect behavior.
- The request context is attached even when there are explicit credentials but no saved automatic login headers.

Regression coverage now includes a local HTTP server that performs a real redirect from `reader.example.com` to `attacker.test`. The fixture verifies that automatic Authorization/Cookie and explicit X-API-Key do not reach the redirected host. It also verifies that ordinary Accept is retained. The earlier unit-only redirect fixture now checks that explicit Authorization is not restored cross-site.

The latest code commit tested by Actions is `272e51fdd238416e46fc547de52b6b247fc8cfa4`:

- Integration contract tests: passed.
- Pinned Rhino artifact restore and integrity check: passed.
- Bounded Rhino host tests: passed.
- Android Debug APK assembly: passed.
- Debug APK artifact upload: passed.
- Artifact: `badcat-legado-debug`, 5,398,512 bytes; SHA-256 `d50744c0585ec531bfff5bbe73e1828bd1f8a8fcc30088de69bd5d427a002041`; expires 2026-12-14.
- Workflow run: [#46353004423](https://github.com/xkszds/badcat-legado-client/actions/runs/46353004423). The optional public-source/live-corpus probes were still running when this record was prepared; they are not required to establish the successful unit-test and APK-assembly steps.

The app module's `minSdk` is now 28. This build is still a Debug APK; no API 28 physical-device installation/runtime test, original UI/purification parity, release signing, or GPL corresponding-source delivery has been completed. Dynamic headers remain disabled, and CookieJar/login-Cookie synchronization remains a separate unresolved design item. Do not merge or release on the basis of CI alone.
