# Runtime-3.2f.39：动态请求头、登录态与请求生命周期审计

- 审计日期：2026-11-30
- 审计分支：`audit/runtime-3.2f.39-dynamic-header-20261130`
- 基线：默认分支 `main`，确认提交 `26bb1ce0a5f9ff23289271994913d5c13fc06675`
- 交叉核对：`integration/legado-upstream-runtime`，已登记关闭点提交 `249f72c4334df993e6125fff7448cc9e1c0ec962`
- Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9a`（GitHub 提交查询在本次审计时返回的最新提交，日期 2026-11-01）
- 本报告是只读源码审计；未改生产代码、测试代码、原版 APK 或用户数据。

## 结论

<badge color="warning">NO-GO：暂不实现动态请求头</badge>

当前默认分支有一个必须先修的登录凭据跨域问题；动态请求头若简单地在网络回调中再次调用同一书源的 `RhinoSourceScriptRuntime.evaluate()`，会重入同一个非重入 Mutex，存在死锁/永久等待风险。另有请求头优先级、默认 UA、登录 Cookie 同步和重定向策略偏差。不能只添加一个 `headerProvider` 回调就认为兼容完成。

## 1. 已核实的 Legado 上游语义

### 1.1 动态请求头语法和错误处理

- `AppPattern.JS_PATTERN` 只识别 `<js>...</js>` 与 `@js:...` 两种包裹形式，大小写不敏感。
- `BaseSource.extractInlineJs()` 要求整个 header 字段匹配该模式；不匹配时按静态 JSON 处理。
- `BaseSource.getHeaderMap()` 的顺序是：执行动态 header JS（或读取静态 JSON）→ 如果没有 User-Agent 则补 `AppConfig.userAgent` → 在允许登录头的同站请求上合并保存的登录头。
- header JS 的普通异常会记录错误并继续；`CancellationException` 必须原样抛出，不能当普通解析错误吞掉。

源码：
- [AppPattern.JS_PATTERN](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/constant/AppPattern.kt)
- [BaseSource.extractInlineJs / getHeaderMap / login header](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/data/entities/BaseSource.kt#L104-L109)
- [BaseSource.getHeaderMap](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/data/entities/BaseSource.kt#L197-L251)

### 1.2 同站登录头与 URL option 优先级

- `AnalyzeUrl` 初始化时先调用 `source.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl))`。
- 登录头资格按书源 URL 与请求初始 URL 的有效注册域（eTLD+1）判断；相对链接按 baseUrl 判断。上游在无法识别域名时保持 fail-open。
- 随后解析 URL option，并把 option 中的 headers 再写入 headerMap。因此同名字段的 URL option 最终覆盖保存的登录头。
- 上游注释说明这项检查针对初始 URL；JS 重写后的跨域跳转不在该检查范围内。显式 URL option header 可用于需要跨域发送的特定场景。

源码：[AnalyzeUrl 初始化、同站判定和 URL option headers](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt#L135-L170)；[URL option headers](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt#L257-L285)

### 1.3 默认 User-Agent 不是 WebView UA

- `AppConfig.userAgent` 读取用户偏好；未设置时使用 Windows 桌面 Chrome/Cronet UA。
- `WebSettings.getDefaultUserAgent()` 是 Android WebView UA，不是 Legado 的 HTTP 默认 UA。
- 因此宿主需要独立的 `LegadoUserAgentProvider`/偏好项；不能把 WebView UA 当成默认 HTTP UA。

源码：[AppConfig.userAgent](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/help/config/AppConfig.kt#L51)；[默认 UA](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/help/config/AppConfig.kt#L921-L927)

### 1.4 Cookie 与请求重定向

- 上游 `BaseSource.putLoginHeader()` 会把登录 header 中的 Cookie 合并到 `CookieStore`；`removeLoginHeader()` 同时删除登录头和该书源域的 Cookie。
- `CookieStore` 按 eTLD+1 维护持久 Cookie 与 session Cookie；`replaceCookie` 按名称合并；`removeCookie` 清除该域存储并调用 Android WebView CookieManager。
- `JsExtensions.get/head/post` 明确使用 `followRedirects(false)`；`ajax/connect` 走 `AnalyzeUrl`，采用另一套请求选项和重定向生命周期。不能把所有 JS 网络 helper 统一设成跟随重定向。

源码：[BaseSource 登录 Cookie 同步](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/data/entities/BaseSource.kt#L240-L251)；[CookieStore](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/help/http/CookieStore.kt)；[JsExtensions get/head/post](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/help/JsExtensions.kt#L575-L647)

## 2. 默认分支 main 的实际代码问题

### R39-01｜严重：登录头无同站限制，可能泄漏到第三方域名

当前 main 的 `SourceLoginSessionRequestClient.execute()` 只按 sourceId 读取登录头，然后直接合并进每个请求；没有检查 `request.url` 是否属于书源站点。书源正文中的封面、图片 CDN 或其它第三方 URL 因此可能收到 Authorization 等登录头。

- 当前实现：[SourceLoginSessionRequestClient](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt#L141-L160)
- 当前测试只验证不同 sourceId 的隔离与大小写不敏感合并，没有覆盖同一 sourceId 下跨域 URL：[SourceLoginSessionTest](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/test/kotlin/app/badcat/client/runtime/SourceLoginSessionTest.kt#L21-L45)

这是发布阻断项。必须在请求发送前加入同站资格判断；对无法解析的 URL 应明确选择兼容上游的 fail-open 还是更安全的 fail-closed，不能继续无条件发送。

### R39-02｜严重：动态 header 若递归调用 evaluate 会重入锁

- main 的 `RhinoSourceScriptRuntime.evaluate()` 在整个脚本执行期间持有 `sourceLocks[source.id]` 的 Mutex。
- `sourceLocks`、`sourceScopes` 是 companion object 级别的共享映射；另建一个 runtime 实例并不能规避同一 sourceId 的锁。
- `BadcatReadingEngineFactory` 暴露给 Rhino 的网络回调使用 `runBlocking(Dispatchers.IO)` 同步等待 HTTP 请求。
- 如果 HTTP 回调中的 header provider 再调用同一 source 的 `evaluate()`，内层调用等待外层持有的 Mutex，而外层 JS 正在等待 HTTP 回调返回，形成锁重入等待环。

源码：[RhinoSourceScriptRuntime.evaluate / Mutex](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt)；[sourceLocks/sourceScopes](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt#L540-L558)；[网络回调组合](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt)

禁止通过“new 一个 runtime”“换线程”或“再包一层 runBlocking”绕过。安全实现必须复用当前活动的 source scope/JS 执行上下文，或重构请求调度，使动态 header 不在持锁的同步回调里递归调用 evaluate；同时必须有重入深度限制、超时和取消传播测试。

### R39-03｜高：请求头优先级与 Legado 相反

当前 main 的顺序：
1. `SourceRequestFactory` 读取静态 source.header；
2. 合并 URL/单次请求 headers；
3. `SourceLoginSessionRequestClient` 最后合并登录头，登录头覆盖单次请求同名 header。

Legado 的顺序：
1. source.header（静态 JSON 或动态 JS）；
2. 缺失时补默认 UA；
3. 同站登录头；
4. URL option headers 最后覆盖。

当前实现既没有动态 header，也没有默认 UA；而且已保存登录头会覆盖 URL option 的显式值。必须用大小写不同的 `Authorization`/User-Agent 测试固定最终优先级。

源码：[SourceRequestFactory](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt)；[登录头最后合并](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt#L141-L160)

### R39-04｜高：生产登录流程没有同步 Cookie

main 的 `RhinoSourceLoginExtensions.putLoginHeader()` 只保存 header JSON；`removeLoginHeader()` 只删除 header JSON。它没有像上游那样把 Cookie 写入 CookieStore，也没有在登出时清除 CookieJar。虽然 `BadcatReadingEngineFactory` 已把 `cookie.setCookie/replaceCookie` 回调接到 OkHttp CookieJar，但这不等于登录 header 的 Cookie 同步。

另外，main 的 `SharedPreferencesSourceCookieJar` 按 sourceId 隔离，并保留 OkHttp 的 host/path/secure/expiry 语义；上游则按 eTLD+1 合并持久与 session Cookie。两者不是同一数据模型。当前 `removeForUrl` 只删除匹配该 URL 的 Cookie，也不同于上游清除整个域 bucket 并同步 WebView CookieManager。

源码：[main SourceLoginSession](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt)；[main CookieJar](https://github.com/xkszds/badcat-legado-client/blob/26bb1ce0a5f9ff23289271994913d5c13fc06675/app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt#L25-L150)；[上游 CookieStore](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/src/main/java/io/legado/app/help/http/CookieStore.kt)

这项需要明确兼容决策：不能为了表面一致就丢掉 OkHttp Cookie 的安全属性，也不能声称现有 CookieJar 已实现 Legado CookieStore 全部语义。

### R39-05｜高：JS helper 重定向策略不一致

main 的 `BadcatReadingEngineFactory` 将 `sourceHttpRequest` 的 `followRedirects` 设为 true；`java.get/head/post` 经该回调时也会跟随重定向。上游 `JsExtensions.get/head/post` 明确关闭自动重定向，而 `ajax/connect` 走 AnalyzeUrl。需拆分 helper 的请求策略并测试 301/302/307/308、POST 方法变化、跨域跳转及 Cookie/Authorization 行为。

### R39-06｜中：HTTP 默认 UA 未实现

main 传入 `WebSettings.getDefaultUserAgent()` 是给 `java.getWebViewUA()` 用的，不是请求头默认值。当前 `SourceRequestFactory` 只处理 source.header 与 per-request headers。必须单独实现可配置 Legado HTTP UA，并保证显式 source/request UA 不被覆盖。

### R39-07｜中：错误与取消语义需要统一

上游 header JS 普通异常可记录后继续，但取消必须传播；上游 `java.ajax/connect` 将普通网络错误转成兼容返回值前，会先检查执行上下文是否仍 active。宿主当前需要为动态 header、`java.ajax`、`connect`、批量请求统一定义：
- 普通 JS/JSON/HTTP 错误如何映射；
- `TimeoutCancellationException` 如何转为超时结果；
- `CancellationException` 如何不被吞掉；
- 登录头、Cookie、loginInfo、动态 header 返回 JSON 永不写入普通日志。

## 3. 分支漂移：integration 分支不能直接当作 main 的等价实现

已登记的 `integration/legado-upstream-runtime` 分支有两项 main 当前缺失的实现：
- `SourceLoginSessionRequestClient` 使用 eTLD+1 同站判断后才附加登录头；
- `RhinoSourceLoginExtensions` 有 login Cookie writer/remover，并把登录 Cookie 合并到域级 Cookie bucket。

但该分支 CookieJar 是域级 name/value bucket；main 的 CookieJar 是 sourceId 分区的 OkHttp Cookie 对象，保留 path/secure/expiry/host-only 属性。两套存储策略不同，不能只 cherry-pick 一两个文件后宣称一致。

参考：
- [integration 同站判定](https://github.com/xkszds/badcat-legado-client/blob/integration/legado-upstream-runtime/app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt)
- [integration 登录头请求包装](https://github.com/xkszds/badcat-legado-client/blob/integration/legado-upstream-runtime/app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt#L244-L267)
- [integration CookieJar 域 bucket](https://github.com/xkszds/badcat-legado-client/blob/integration/legado-upstream-runtime/app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt)

## 4. Legado 官方模块、依赖与许可证复核

在上游提交 `330e606c4d57e08adc056ff8ab7a4132c784da9a`：

- `settings.gradle` 包含 `:app`、`:modules:book`、`:modules:rhino`。
- `:modules:book` 是 Android library，namespace `me.ag2s`，minSdk 21；模块依赖非常轻，不能单独代表完整在线书源引擎。
- `:modules:rhino` 是 Android library，namespace `com.script`，minSdk 21；使用 `org.htmlunit:htmlunit-core-js:5.3.0-legado.4`、Coroutines、OkHttp 5.4.0、AndroidX collection。
- 主 `:app` 持有书源模型、BaseSource、AnalyzeUrl、CookieStore、AppConfig、数据库、网络和规则调度，并依赖上述两个模块。只搬 `:modules:book` 与 `:modules:rhino` 不足以得到完整 Legado 阅读链路。
- 上游 Gradle wrapper 8.14.4；版本目录为 AGP 8.13.2、Kotlin 2.4.20、KSP 2.3.12；主 app 使用 Java 21、minSdk 23、targetSdk 36。compileSdk 由上游版本变量控制，本报告不猜测具体值。
- `settings.gradle` 还配置了本地 `third_party/maven` 仓库用于 HtmlUnit fork；构建前必须确认对应二进制、POM 与校验值齐全。
- 官方 LICENSE 是 GPL-3.0。若把受 GPL 覆盖的 Legado 代码整合进同一衍生客户端并对外分发，必须履行 GPL-3.0 对应源码、许可证/版权声明、修改标识等义务；不能只附一个版权文本就视为完成。

源码：
- [settings.gradle](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/settings.gradle)
- [app/build.gradle](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/app/build.gradle)
- [modules/book/build.gradle](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/modules/book/build.gradle)
- [modules/rhino/build.gradle](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/modules/rhino/build.gradle)
- [Gradle wrapper](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/gradle/wrapper/gradle-wrapper.properties)
- [版本目录](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/gradle/libs.versions.toml)
- [GPL-3.0 LICENSE](https://github.com/LegadoTeam/legado/blob/330e606c4d57e08adc056ff8ab7a4132c784da9a/LICENSE)

## 5. 最小实现验收矩阵

在任何生产实现合并前，至少要有以下自动化用例：

1. Header 解析：静态 JSON、`<js>`、`@js:`、大小写、空结果、非 JSON、普通异常、取消。
2. 锁与作用域：同一 source 的动态 header 由活动 Rhino scope 执行，不递归 acquire 同一 Mutex；header 中调用网络 helper 时有递归保护；mainJs 不重复初始化；两个 source 并发互不串状态。
3. 优先级：source header → 默认 UA（仅缺失时）→ 同站 login header → URL option headers；header name 大小写不同仍按 HTTP 语义覆盖。
4. 安全边界：同 eTLD+1 可按策略携带登录头；第三方 CDN 不携带 Authorization；跨域重定向不意外泄漏；未知域名策略有明确测试。
5. Cookie：登录写入/登出清理、JS cookie.set/replace/remove、Set-Cookie 响应、持久/会话 Cookie、source 隔离、同域多书源、WebView 导入/同步。
6. 请求生命周期：ajax/connect 与 get/head/post 分别测试重定向；GET/HEAD 与 POST 的 retry 策略不同；超时、取消和普通错误返回符合上游语义。
7. 安全日志：自动扫描日志输出不得包含 Authorization、Cookie、loginInfo 或动态 header 原文。
8. 在 API 28/35 执行 JVM/Android 测试、真实书源回归；之后再做 APK 编译和设备安装验证。

## 6. 本次实际验证与未完成项

- 已实际读取并交叉核对 main 与 integration 两个分支的 runtime、factory、request factory、session、cookie jar 和测试源码。
- 已核对 Legado 官方当前可见最新提交、模块 Gradle 文件、依赖版本与 GPL-3.0 LICENSE。
- 本次没有修改生产代码或测试代码；没有运行 Gradle/JUnit/Android instrumentation；没有编译或安装 APK。
- 原始 `坏坏猫_1.5.0.5.apk` 二进制在本次运行容器中不存在，Library 中可见的是此前静态分析报告；因此没有重新扫描 APK。此前只读基线 SHA-256 记录为 `a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`，本次未触碰原包。
- 该分支只新增审计与验收门槛文档，不代表任何代码或 APK 已通过验证。

## 下一步

先按 R39-01 修复登录头跨域发送风险，再单独登记实现任务；之后解决 R39-02 的同 scope 动态 header 执行设计。没有通过重入、优先级、Cookie、重定向和取消测试前，不启用动态 header 功能。
