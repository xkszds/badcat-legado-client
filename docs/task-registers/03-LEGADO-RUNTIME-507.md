# 第三类专属编号 507｜第六项：动态验证缓存 Bootstrap 重绑 CookieStore owner

- 日期：2026-12-24；基线 main：`96c8e686a2af177e59ec0a9e54792198332785be`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与边界：按 `AGENTS.md`、五大类权威边界、第三类六项顺序、quick-start、第三类索引、Task506/505/504，以及 pinned `CookieStore.kt` 检查。此任务归第三类第六项宿主全局 owner 生命周期，不涉及第二类阅读器，也不改变 nested AJAX/PoC-3 门禁。
- 根因/前序缺口：Task504 修复 owner singleton 在 facade 被清空后可重新安装；Task505 确保缓存 Engine 的 factory.create() 在 early-return 前重新获取 owner；Task506 确保 Bootstrap.factory() 两条缓存 Factory 路径也会调用 create()。但 Task506 只有静态源码顺序契约，尚缺真实 Android 宿主路径的动态回归，无法直接证明调用者只取 factory-owned services 时，已缓存 Bootstrap 会恢复同一个 facade backend。
- 修复/接线：扩展 `BadcatRuntimeHostAndroidTest`，先从真实 `BadcatRuntimeBootstrap.factory(context)` 取得唯一 factory/engine/backend，再将 pinned CookieStore facade 暂时置空，重新通过缓存 Bootstrap.factory() 取 factory；断言 factory、engine、CookieStore backend 均为原对象，且 global engine registry 未被替换。finally 恢复原 backend，避免测试进程留下失效 facade。
- 上游契约：固定上游 `CookieStore.kt` 是进程级 object facade；本地 adapter 的 `CookieStore.install(null)` 仅用于模拟 facade 丢失，实际重新安装仍由应用 singleton owner 完成。没有创建第二个 CookieStore/jar，也没有改变持久/会话 Cookie 或域名共享语义。
- 实际闭环：覆盖 `BadcatRuntimeBootstrap.factory → cached BadcatReadingEngineFactory.create → SharedPreferencesSourceCookieJarOwner.get → CookieStore.install`，并同时锁定 ReadingEngine/registry identity；不是仅断言源码包含某段调用。
- 验证：新增 Android instrumentation 回归源码；仅完成静态检查。Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第三类专属编号 508。

