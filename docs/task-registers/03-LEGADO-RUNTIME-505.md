# 第三类专属编号 505｜第六项：缓存 Engine 复用时重新绑定 CookieStore facade

- 日期：2026-12-23；基线 main：`6b325da29cd6e8e2a5e693e114413bbaf8e00af7`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 承接记录 504：owner.get() 已能在复用 singleton 时重新安装 CookieStore backend，但生产 factory 仍把 sourceCookieJar 声明为 Kotlin lazy 属性，且 create() 首行在 createdEngine 非空时直接返回。
- 根因闭环：应用级 BadcatRuntimeBootstrap 长期复用同一 factory/engine。若隔离宿主生命周期暂时替换/清空进程级 CookieStore facade，后续 engine() 调用虽进入 factory.create()，却因缓存 Engine 早退而不访问 owner；即使只把 lazy 属性读取提前，lazy 已缓存的 jar 也不会再次调用 owner.get()。
- 修复：将 sourceCookieJar 改为每次访问都委托 SharedPreferencesSourceCookieJarOwner.get(applicationContext) 的 getter；并在 create() 的 cached-engine early return 之前重新获取。owner 仍只持有一个 jar，engine 仍只创建一次，所有 HTTP/JS callback 继续捕获同一 backend 实例，不新增 CookieStore 或 transport。
- 回归：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，断言 sourceCookieJar 不再使用 lazy，且每次 create() 都先重新获取 owner，再允许返回 cached Engine。记录 504 的 Robolectric 测试继续覆盖 owner 在 facade reset 后恢复相同实例。
- 上游对照：pinned `CookieStore` 是进程级 object facade；本地 `CookieStore.install` 将其调用委托给 app-owned backend。该修复仅补本地 factory 与全局 facade 的生命周期衔接，不改变上游 Cookie 域名共享、持久/会话 Cookie 或 WebView 清理语义。
- 验证：源码调用顺序和测试契约静态复核；Gradle/JUnit/第一层 CI/第二层验收均未运行。变更同时命中第一层 `app/src/main/**` 与第二类 reader workflow 的 `app/src/test/**` 路径，因此本次提交使用 `[skip ci]`，不触发任一工作流；未修改 workflow、未构建 APK、未访问服务器、未触碰原始 APK/数据。
