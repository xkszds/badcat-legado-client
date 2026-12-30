# 第三类专属编号 510｜第六项：隔离所有临时 CookieStore instrumentation backend

- 日期：2026-12-26；基线 main：`58223ae5ca08f4faa75c3f03b48d699407be6468`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 509。
- 根因：除宿主重绑测试外，三个 Android instrumentation 类也直接构造 `SharedPreferencesSourceCookieJar`。构造函数会在 init 中调用 `CookieStore.install(this)`，但这些测试只清理 cookie 数据/WebView cookie，没有恢复之前的进程级 backend；因此单个测试结束后，CookieStore 可能仍指向临时 jar，覆盖应用 Bootstrap 的唯一 owner，后续测试或后台任务会受执行顺序影响。
- 修复：新增共享 `CookieStoreBackendIsolationRule`，在每个测试前先 await `BadcatRuntimeBootstrap.ensure(context)`，确认真实应用 owner 已安装并快照非空 backend；测试结束无论成功或失败均在 finally 恢复该 backend。将规则接入 `SharedPreferencesSourceCookieJarAndroidTest`、`CookieManagerFacadeAndroidTest`、`BackstageWebViewCookieSyncAndroidTest`，覆盖所有 Android instrumentation 中直接构造临时 jar 的类。
- 实际调用链：`Application.onCreate → BadcatRuntimeBootstrap.ensure → owner.get → CookieStore.install`（建立基线）→ instrumentation 临时 jar 构造/安装 → test body → rule finally 恢复原 app-owned backend。
- 全量调用点复查：当前 Android instrumentation tree 中所有直接构造 `SharedPreferencesSourceCookieJar` 的文件均已纳入该规则；`BadcatRuntimeHostAndroidTest` 自身已有显式 previous-backend snapshot/finally 恢复，不重复套规则；生产代码无直接第二 jar 构造调用点。
- 固定上游：pinned `CookieStore` 是进程级 facade；本修复只隔离测试控制面，不更改 Cookie domain bucket、persistent/session merge、WebView CookieManager 或生产 owner 生命周期。
- 验证：完成所有直接构造点检索与测试生命周期静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：511。
