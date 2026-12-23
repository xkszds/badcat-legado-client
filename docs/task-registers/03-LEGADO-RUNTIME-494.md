### 第三类专属编号 494｜Rhino 运行时跨调用生命周期与固定上游契约闭环

- 日期：2026-12-23；基线 main：`fe474bf517096c377d2c937b3a8e45e9ddf7abbb`；固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第一层证据：Run 51153556097（workflow 448736911，SHA `fe474bf517096c377d2c937b3a8e45e9ddf7abbb`）完成 App JVM suite 后失败。第二类 reader 静态契约失败单独登记在第二类 1906；本记录只收第三类 Rhino/JS host、AnalyzeUrl、cookie、媒体和 RSS runtime。
- 根因与修复：
  1. 多个 `RhinoSourceScriptRuntime` 实例各自持有 lazy `RhinoSharedJsScopeManager`，但 pinned Rhino registry 是进程级单例；第二个 runtime 清理或安装 manager 后，第一个 runtime 再评估会出现 “SharedJsScope runtime not installed by active source runtime”。改为进程共享 manager，并在每次访问时重新安装到 pinned registry；测试重置时同时重置共享 manager。
  2. `AnalyzeUrlHttpRuntime` 是进程级 transport/limiter registry，测试未隔离时会留下全局状态；增加 internal test reset，并在相关 Robolectric 测试前后清理。需要完整 gateway 的测试显式安装同一个 request client 与 limiter。
  3. 缓存、批量请求与 header override 测试按目标分别使用普通 source 注入 transport callback；完整 AnalyzeUrl/body-JS 测试显式安装共享 gateway，避免把未安装的全局 limiter 误判为功能缺陷。
  4. Rhino 对 JavaBean getter 的 JS 暴露按属性访问；动态 header 回归改用 `source.key` / `sourceApi.key`，纯 JS shared-jsLib 隔离用 BookSource 的 `source.id`，不再把 Java/Kotlin getter 误当成普通 JS Function。
  5. 适配器跨站测试此前把两个 `example.com` 子域误标为跨站；改用不同可注册域。SourceContext 测试按 BaseSource key（BookSource.id）校验，而非 request baseUrl。
  6. 登录信息加密测试显式设置 16 字节 Robolectric Android ID；cookie 子域测试以 pinned NetworkUtils 结果为准；Coroutine 失败回调只保证异常类型与消息，不要求跨 dispatcher 的 Throwable 对象身份。
  7. 修正固定上游序列化/ABI 测试：GSON body/header JSON 按语义或当前 GSON 输出校验；移除不存在的单参数 Jsoup GET ABI；POST fake response 构造保留 request body；Glide manga option 缺省为 null，使 Data URL loader 只在显式 false 时拒绝。
  8. SourceVariable 按 pinned BaseSource 的 `sourceVariable_<key>` 缓存路径增加 16 KiB 上限，避免单个脚本变量无界占用持久缓存；RSS contract 测试同步当前 readerContextProvider 与 SourceHelp 调用；HostCapabilities 测试把批量请求断言放在实际 transport callbacks。
- 分类：第三类 runtime/host；不含第二类阅读器问题。没有更改 CI workflow、没有访问服务器、没有启动第二层八大类验收。
- 状态：Run 51161023192 已通过生产 Kotlin 编译、集成契约与 pinned Rhino 检查，但 App JVM 测试编译发现纯 JS fixture 将 upstream BookSource 传入 app engine runtime。已改为通过 clearSourceState(sourceId) 安装共享 manager 后再运行 pinned JsSourceEngine；等待新 SHA 第一层重验。


## Run 51161680958 follow-up — 2026-12-23

- 第一层 Run 51161680958（SHA f04f23388db6be65149ccd9f6303f7550502974e）进入 1,312 项 App JVM tests 后失败；本第三类记录中归属 19 项，另 4 项原生阅读器静态契约已独立归入第二类 1907。
- 生产修复：移除非 pinned 的 connect(String, Any?) 重载，避免 JS null 调用与 connect(String, String?) 产生反射歧义；同步更新 Java helper ABI fixture。批量 AJAX fallback 在执行前按当前 baseUrl 解析相对 URL。
- 测试/fixture 复核：动态 header 测试提供 pinned BookSource raw JSON；完整 AnalyzeUrl connect 测试安装并清理 CookieStore；source-global lifecycle 测试提供 jsLib 以启用 pinned shared-global state；共享 jsLib 测试验证不捕获调用级 source/java；getString 三参数按 content + isUrl 语义覆盖；本地 importScript 使用 InMemorySourceScriptLocalFileStore，不再误用 sourceAjax；其他 API、response headers、URL 编码、source key 与 timeout 断言按固定上游真实语义校正。
- 登录头域比较回归使用 IP 地址，避免 Robolectric 未加载 PublicSuffixDatabase 时把未知域名错误作为跨站证据；生产 fail-open 行为未改变。
- 状态：修复与回归夹具已写入待推送提交；尚无新 SHA 第一层结果，不标记通过。