# 第三类专属编号 511｜第六项：隔离 CookieStore 测试持久数据与会话缓存

- 日期：2026-12-26；基线 main：`901386106cf8eec387330d4be1273429ee3412bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 510。
- 根因：Cookie jar instrumentation 虽已恢复进程级 CookieStore backend，但部分测试仍用 target application context 直接操作生产偏好文件 `legado_cookie_store`，并使用 `example.com` 等通用注册域名。尤其 clearPersistent 测试先对共享偏好执行 `clear()`，可能删除目标应用原有 Cookie；session 测试若断言中途失败，也可能遗留 CacheManager 的全局 session key。
- 修复：临时 jar 测试改用 instrumentation APK context，使持久 Cookie 偏好写入测试包独立空间；唯一保留 targetContext 的测试只检查真实应用级 owner singleton。将共享/通用 host 改为测试专属 `.invalid` 域名；session-cache 与 clearPersistent 测试均在 finally 删除其精确 session key。CookieManager/Backstage 测试的 jar 也改用 instrumentation context，避免清理测试域名时触碰应用持久 Cookie 桶。
- 实际调用链：Android instrumentation test context → `SharedPreferencesSourceCookieJar(context)` → test-package preferences；CookieStore facade 仍由 Task510 rule 在 finally 恢复应用 owner；CacheManager session key 使用唯一测试域名并在 finally 清理。
- 固定上游：不改 pinned CookieStore 的 registrable-domain sharing、`clear()` 仅清持久 Cookie、session memory 或 WebView cookie 语义；只隔离测试数据命名空间和清理范围。
- 验证：静态检查三个 instrumentation 类的 Context、测试域名、session key cleanup 与 Task510 rule；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：512。
