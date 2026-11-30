# Runtime-3.2f.39 实现门槛清单

- 基线分支：`main` @ `26bb1ce0a5f9ff23289271994913d5c13fc06675`
- 审计分支：`audit/runtime-3.2f.39-dynamic-header-20261130`
- 状态：只读审计完成；实现未开始；NO-GO。
- 本清单不授权直接改生产代码。开始实现前必须另行登记明确的实现提交范围、回滚点和 CI 验收项。

## P0：先消除凭据跨域风险

- [ ] `SourceLoginSessionRequestClient` 不得对同一 sourceId 的所有 URL 无条件附加登录头。
- [ ] 增加 eTLD+1 同站判断；对不可解析域名采用明确、可测试的策略。
- [ ] 第三方 CDN、不同 registrable domain、IP/无效 URL 的 Authorization/Cookie 行为必须有测试。
- [ ] URL option 显式 headers 的优先级不得被保存的登录头静默覆盖。
- [ ] 对跨域 301/302/307/308 重定向验证 Authorization/Cookie 不泄漏。

## P1：动态 header 必须复用活动 Rhino scope

- [ ] 支持上游 `<js>...</js>` 与 `@js:...` 完整字段语法；静态 JSON 继续可用。
- [ ] 禁止在持有同 source Mutex 的网络回调里递归调用 `evaluate()`。
- [ ] 设计并实现活动 source scope 的受控 header 执行入口，或先重构请求调度以消除同步重入。
- [ ] 不允许通过 new runtime、换 sourceId、额外 runBlocking 或移除 Mutex 来规避死锁。
- [ ] 同一 source 的动态 header 网络调用有递归深度/循环保护；不同 source 并发隔离。
- [ ] jsLib/mainJs 初始化只执行一次；header 执行共享同一 source 变量与登录状态。
- [ ] 普通 JS/JSON 错误与 CancellationException 分开处理；取消必须传播。

## P1：请求头优先级与默认 UA

- [ ] 固定顺序：source header → 默认 UA（缺失时）→ 同站 login header → URL option headers。
- [ ] HTTP header 名称大小写不敏感；重复字段按既定优先级覆盖。
- [ ] 新增独立的 Legado HTTP User-Agent 偏好/Provider。
- [ ] `java.getWebViewUA()` 继续返回 WebView UA，不得与 HTTP 默认 UA 混用。

## P1：Cookie 与登录态

- [ ] `source.putLoginHeader()` 中的 Cookie 与 HTTP CookieJar 同步。
- [ ] `source.removeLoginHeader()` 清理登录 Cookie，行为与所选兼容策略一致。
- [ ] 覆盖 cookie.setCookie、replaceCookie、removeCookie、getCookie/getKey。
- [ ] 明确 main 的 sourceId Cookie 分区与 Legado eTLD+1 CookieStore 的兼容取舍。
- [ ] 明确持久/会话 Cookie、path、secure、host-only、多 source 同域、WebView CookieManager 导入/同步策略。
- [ ] 不记录任何 Cookie、Authorization、loginInfo 或动态 header 明文。

## P2：请求生命周期

- [ ] `ajax/connect` 与 `get/head/post` 分开实现和测试重定向策略。
- [ ] 明确每个 helper 的 timeout、retry、HTTP 方法重写和跨域凭据处理。
- [ ] GET/HEAD 可重试策略与 POST 等非幂等请求分开。
- [ ] 普通网络错误、脚本错误、超时、协程取消映射到明确的结果类型。

## 必须通过的测试

- [ ] 静态 header 与动态 header 的 JSON/JS fixtures。
- [ ] 同 source 动态 header + java.ajax 不死锁。
- [ ] mainJs 不重复执行，source global 不串源。
- [ ] source/login/URL option 覆盖优先级矩阵（含不同大小写）。
- [ ] 同站与跨站登录头隔离矩阵。
- [ ] Cookie 登录同步、登出清理、持久化和 WebView 导入/同步。
- [ ] 301/302/307/308、retry、timeout、cancellation。
- [ ] 日志脱敏测试。
- [ ] API 28 与 API 35 测试通过。
- [ ] 两条已知真实书源 search→detail→TOC→content 回归通过。
- [ ] Debug APK 构建成功；之后单独完成用户设备安装/启动验证。

## 禁止事项

- 不修改、覆盖或重签原版坏坏猫 APK。
- 不绕过 native/签名校验。
- 不以旧分支 CI 结果冒充当前 main 提交的验证。
- 不把静态源码审计写成动态 header 已实现。
- 不在未编译前声称测试通过或 APK 已交付。
- 不将 Legado GPL-3.0 义务简化为只附 LICENSE 文件。
