### 第三类专属编号 493｜修复 BaseSource ABI 清理后暴露的 App JVM 测试源码缺口

- 日期：2026-12-23；承接记录 492；审查基线 main：`839823247a793845800067861ded7635f84a365b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51149272187（workflow 448736911，event=push，SHA `839823247a793845800067861ded7635f84a365b`）中 `:app:compileDebugKotlin` 已通过，说明记录 492 清除了第二处 BaseSource.get(String) 生产编译冲突；但 `:app:compileDebugUnitTestKotlin` 随后失败，JUnit 尚未执行。
- 编译器确认的测试源码问题均属第三类 runtime/host：
  1. `RhinoSafeSourceJavaExtensionsContentTest` 仍把一参数 `get(url)` 当作 Jsoup Response 使用；按 pinned API，网络 GET 必须传 headers，因此改为 `get(url, emptyMap())`，继续验证共享 Jsoup 请求路径与响应。
  2. `RhinoSourceScriptRuntimeTest.pureJsEngineBindsBookSourceToRootAndKeepsNavigationBaseSourceOnJava` 调用 suspend 的 `clearSourceState`，但测试函数不是 coroutine；改用现有 `runBlocking` 测试模式。
  3. 同文件的 BatchContentContext fixture 把 upstream `io.legado.app.data.entities.BookSource` 错误转换成 app engine `BookSource`；移除不适用的 `withPinnedRawJson()`，保持构造参数与 pinned 上游类型一致。
  4. `SourceScriptLocalFileStoreTest` 文件末尾存在孤立的 `.toByteArray()`，造成 Kotlin 语法错误；删除无归属表达式。
- 本次只修正上述三份第三类 App JVM 测试源码，不改变生产行为、上游 API、第二类阅读器代码、CI workflow、超时配置或第二层验收范围。
- 状态：PRODUCTION KOTLIN COMPILE PASSED IN RUN 51149272187; FOUR TEST-SOURCE COMPILE DEFECTS ROOT-CAUSED AND CORRECTED; NEXT EXACT-SHA FIRST-LAYER RUN PENDING。
