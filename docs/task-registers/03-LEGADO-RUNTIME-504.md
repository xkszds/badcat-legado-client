# 第三类专属编号 504｜第六项：恢复进程级 CookieStore owner 的 facade 绑定

- 日期：2026-12-23。
- 起始 main HEAD：0306ac33f3b09ab7f3ba8a3d27b61c6b7d7d8d88。
- 固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 承接：第三类 503 的 Android 宿主 Search → Detail → TOC → WebBook → BookHelp E2E 测试接线。

## 根因与修复

- SharedPreferencesSourceCookieJar 构造时会安装 pinned CookieStore facade，但 SharedPreferencesSourceCookieJarOwner.get() 在 singleton 已存在时直接返回 jar。若测试清理或隔离宿主生命周期将全局 facade 置空/替换，owner 再次被调用不会恢复 backend；后续 JsExtensions/BaseSource 的 CookieStore 读取会失败或落到错误 backend。
- owner.get() 现在在复用 singleton 时重新执行 CookieStore.install(existing)，首次创建路径也显式安装 owner 实例。没有创建第二个 jar，不改变 cookie 持久化、session 合并、域名共享或 WebView 清理语义。
- 新增 Robolectric 回归：取得 owner singleton、清空 facade、再次经 owner 获取，断言 singleton 身份不变且 CookieStore.currentBackend() 恢复为该实例；测试 finally 恢复此前 backend。
- 记录 503 的 Android 宿主 E2E 测试现快照并恢复 CookieStore facade 原 backend，避免测试结束后遗留其全局状态。其余 Room/BookHelp 清理和 AnalyzeUrlHttpRuntime/Registry 恢复不变。

## 审查边界

- 对照 pinned CookieStore facade 的 backend delegation 与 Badcat Factory 对 SharedPreferencesSourceCookieJarOwner 的获取调用；修复的是进程级 owner 生命周期，不改上游接口或 Cookie 语义。
- 不启用 nested AJAX、URL-option JS/bodyJs/WebView；不改 workflow、固定上游、原始 APK/数据；不访问服务器。

## 验证状态

SOURCE + ROBOLECTRIC REGRESSION + ANDROID TEST ISOLATION UPDATED; STATIC REVIEW ONLY; NOT RUN. 未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。第二层八大类验收未启动。总必读清单验证记录未修改。
