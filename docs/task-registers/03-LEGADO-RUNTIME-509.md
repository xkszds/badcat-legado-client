# 第三类专属编号 509｜第六项：等待应用宿主初始化后再隔离 CookieStore facade

- 日期：2026-12-26；基线 main：`41f4dd0c9b9989f2230ab6d8ddf8f4c99d17c5f8`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 508。
- 根因：`BadcatApplication.onCreate()` 在 `startupScope.launch(Dispatchers.IO)` 中异步执行 `BadcatRuntimeBootstrap.ensure()`。Task508 的 instrumentation 在测试开始时立即快照 `CookieStore.currentBackend()`；若快照时启动协程尚未完成，值可能为 null。测试随后调用 `factory()` 初始化宿主，finally 却恢复 null，从而把真实应用启动协程刚安装的进程级 CookieStore backend 清空。该测试虽恢复了“测试方法开始瞬间”的值，却可能破坏测试进程的应用宿主状态。
- 修复：将回归改为 `runBlocking`，先调用真实 `BadcatRuntimeBootstrap.ensure(context)` 等待应用宿主完成初始化，再快照非空 CookieStore backend；随后通过缓存 `factory()` 路径执行 facade reset/rebind，并断言重绑对象就是测试前的应用 owner。finally 恢复已初始化的 owner，不再可能把启动中的 null 快照写回全局 facade。
- 实际调用链：`BadcatApplication.onCreate → startupScope.launch → BadcatRuntimeBootstrap.ensure → factory/create → SharedPreferencesSourceCookieJarOwner.get → CookieStore.install`；测试等待同一 `ensure` 完成后再验证 `factory → create → owner.get → install` 的缓存恢复路径。
- 固定上游：pinned `CookieStore` 为进程级 facade；本地适配层以 `CookieStore.install` 绑定唯一 app-owned backend。本修复只校正 Android instrumentation 与异步应用启动的先后关系，不改变 Cookie 域名共享、持久/会话 Cookie 或 WebView 语义。
- 回归边界：复用现有 `cachedApplicationFactoryRebindsTheSameCookieStoreBackend`，不新建空壳测试；明确要求初始化后的 previous backend 非空，且测试中的 expected backend 与其为同一对象。保留 finally 与 finally 后状态断言。
- 验证：已完成生产/测试调用链静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：510。
