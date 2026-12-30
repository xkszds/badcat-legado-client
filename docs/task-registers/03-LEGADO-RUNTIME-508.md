# 第三类专属编号 508｜缓存 Bootstrap CookieStore 回归的全局状态隔离

- 日期：2026-12-25；基线 main：1e738903c89f302da8131f589374128eb6b4a2ce；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接第三类 507/506/505/504。
- 分类与范围：第三类第六项，宿主全局 owner 生命周期测试隔离；不属于第二类阅读器，不改变第三类前五项，也不改变 PoC-3/nested AJAX 门禁。
- 根因：Task507 的 Android instrumentation 在测试开始时先调用 BadcatRuntimeBootstrap.factory().create()，然后才捕获 CookieStore.currentBackend()；finally 恢复的是刚由本测试取得的 owner，而不是测试前进程级 facade 状态。如果此前 facade 为 null 或由另一个合法测试宿主 backend 占用，测试会泄漏/覆盖该状态，导致同进程后续测试受执行顺序影响。
- 修复：在任何 factory/bootstrap 获取动作之前快照 previousBackend；所有 factory 获取、engine 创建、facade reset/reacquire 断言均放入 try；finally 恢复真正的前置 backend（包括 null），并在 finally 后显式断言状态完全恢复。验证目标仍是 reset 后缓存 Bootstrap 能重绑同一个 owner、保持 factory/engine/registry identity。
- 实际调用链：BadcatRuntimeBootstrap.factory() → cached BadcatReadingEngineFactory.create() → SharedPreferencesSourceCookieJarOwner.get() → pinned CookieStore.install()；仅修正测试生命周期，不改生产 CookieStore backend 或数据语义。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9/app/src/main/java/io/legado/app/help/http/CookieStore.kt 的 CookieStore 是进程级 object facade；本地 adapter 对 facade 的 install/reset 属于测试控制面，必须恢复测试前状态。未改上游。
- 验证边界：只静态审查测试源码与调用顺序；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 [skip ci]，未改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第三类专属编号 509。
