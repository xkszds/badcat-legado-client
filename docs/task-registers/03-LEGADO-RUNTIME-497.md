### 第三类专属编号 497｜Run 512169 的三项剩余失败归因与回归契约修正

- 日期：2026-12-23；承接第三类 496；基线 main：`23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第一层证据：Run 51216991290（workflow 448736911，event=push，SHA `23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`）通过 integration-contract、固定 Rhino artifact 与扩展源码恢复；App JVM 全量 1,312 项执行后仅 3 项失败。相较 Run 51213260502 的 13 项失败减少 10 项。clearSourceState / source-global 清理、nested AJAX 调用方绑定回归已通过；第二类阅读器 SVG 契约 1908 也在本轮通过。
- 三项失败均为测试契约/夹具不符合真实对象边界，不是新的生产缺陷：
  1. `RhinoSourceContextCompatibilityTest.javaBridgeUsesPinnedBaseSourcePropertyWriteRules` 原先把 `RhinoSafeSourceJavaExtensions` helper 当成真实 BaseSource。helper facade 与 BaseSource 是不同对象类型；NativeBaseSource 属性写入限制只应注册到 pinned `io.legado.app.data.entities.BookSource` / navigation-bound BaseSource。测试现在从 SourceLoginSession 取得 pinned BookSource，注册真实 BaseSource wrapper，并验证 loginUrl setter 被隐藏、属性值不被改写；不再要求 helper facade 隐藏自身的 JavaBean setter。
  2. `javaGetWithOneRelativeUrlArgumentStillPerformsHttpGet` 的相对 URL 路径断言正确，但错误地要求请求 headers 为空。pinned `JsExtensions.get` 的 Jsoup connection 默认会添加 `Accept-Encoding: gzip` 与 `User-Agent: HttpConnection.DEFAULT_UA`；本地 helper 已通过 `jsoupRequestHeaders` 恢复这两个默认头。测试现在明确验证两个默认头，不改变相对 URL 或 transport 行为。
  3. `connectRunsFullAnalyzeUrlOptionAndBodyJsPipelineOnActiveRhinoThread` 错误期待 `java === source`。固定上游 `AnalyzeUrl.evalJS` 绑定 `java = this`（AnalyzeUrl 实例），`source = source`；因此 java 与 source 不同，source/sourceApi 才是同一源对象。URL option 的 identity 合取结果正确为 false，测试预期已校准；不改生产绑定。
- 本轮同步修正：第一项测试直接验证真正 BaseSource 包装规则；第二项断言 Jsoup 默认请求头；第三项按 pinned AnalyzeUrl binding 身份语义断言 false。没有放宽功能断言，也没有改生产行为。
- 分类：三项均为第三类 Rhino/host regression；第二类 1908 单独保持，不混入本记录。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView composition roots 继续 fail-closed。
- 边界：未修改固定上游、workflow、超时限制、第二层八大类验收、原始 APK/数据或服务器。测试路径命中第一层 push filter；提交后只跟踪该精确 SHA 的唯一自动第一层运行。
- 状态：10/13 PREVIOUS FAILURES CLEARED IN RUN 512169; THREE UPSTREAM TEST CONTRACTS CORRECTED; FIRST-LAYER REVALIDATION PENDING.
