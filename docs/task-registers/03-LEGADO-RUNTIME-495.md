### 第三类专属编号 495｜修复跨测试文件共享 Rhino fixture helper 的可见性

- 日期：2026-12-23；基线 main：`bf23826a69df5b57645b8618652c3a8d2c0de98b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 Run 51211850389（workflow 448736911，event=push，SHA `bf23826a69df5b57645b8618652c3a8d2c0de98b`）通过 integration-contract、固定 Rhino artifact 校验和扩展源码恢复；随后在 `:app:compileDebugUnitTestKotlin` 失败，JUnit 尚未执行。
- 编译器明确指出 `RhinoEmbeddedUrlScriptEvaluatorTest.kt` 四处调用无法访问 `RhinoSourceScriptRuntimeTest.kt` 中的 `BookSource.withPinnedRawJson()`。该扩展函数是 Kotlin file-private；跨文件测试 fixture 不能访问。
- 最小修复：仅将该共享测试 helper 从 `private` 改为 `internal`，不改变实现内容、序列化字段或测试断言；不改生产源码、pinned upstream、第二类阅读器实现或 workflow。
- 分类：第三类 Rhino/host 测试夹具可见性问题。第二类阅读器 4 项仍独立登记于第二类 1907，不计入本记录。
- 验证边界：本修复命中第一层 `app/src/test/**` 自动触发路径；沿用已授权的第一层验证，仅跟踪本次新 SHA 的唯一自动 run。不手动 dispatch、不取消 CI、不启动第二层八大类验收、不构建 APK、不访问服务器、不触碰原版 APK/原始数据。
- 状态：TEST-SOURCE VISIBILITY FIX APPLIED; SOURCE REVIEWED; FIRST-LAYER REVALIDATION PENDING.
