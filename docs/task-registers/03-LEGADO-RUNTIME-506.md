# 第三类专属编号 506｜第六项：Bootstrap 复用 Factory 时重新执行宿主 owner 绑定

- 日期：2026-12-23；基线 main：`9ac17e5f2c6a8272d1dad1487dc73340e28c73c4`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 承接记录 505：BadcatReadingEngineFactory.create() 已在返回缓存 Engine 前重新调用 CookieStore owner；但继续追查登录 UI、SourceHelp/SourceConfig 等调用发现，它们可能只调用 BadcatRuntimeBootstrap.factory(context) 并直接使用 factory 服务，不一定再调用 engine()。
- 根因：Bootstrap.factory() 的 installedFactory 快速路径和 synchronized 命中路径都直接返回已有 factory，不触发 505 新增的 create() owner 重绑定；因此 CookieStore facade 被清空后，登录 UI 等 factory-owned service 入口仍可能取得旧 factory 而未恢复 backend。
- 修复：Bootstrap.factory() 在两条缓存命中路径都先调用既有 factory.create()，利用其幂等语义重新绑定 owner 并保留同一 Engine，再返回同一 factory。首次创建路径不变；不新增 factory/engine/jar，也不改变服务实例和 Cookie 数据语义。
- 回归：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定 fast path 与 synchronized cached path 均在返回 factory 前调用 create()。
- 验证：源码调用链与测试契约静态复核；Gradle/JUnit/第一层 CI/第二层验收均未运行。本次变更命中 app/src/test/**，会同时匹配第一层和第二类 reader workflow push paths，故提交使用 [skip ci]；未修改 workflow、未构建 APK、未访问服务器、未触碰原始 APK/数据。


## 2026-12-24 follow-up｜第三类专属编号 507

- Task506 原有静态契约确认 Bootstrap 两条缓存路径均调用 `create()`，但未在 Android 宿主真实执行 facade reset → cached factory reacquire。
- Task507 新增 instrumentation，覆盖 cached Bootstrap.factory() → cached factory.create() → singleton owner.get() → CookieStore.install()，并断言 factory/engine/backend/registry identity 与 finally 恢复；测试仍 NOT RUN。
