### 第三类专属编号 501｜PoC-3 Gate 4：从两个完整生产组合根验证实际 transport dispatch

- 日期：2026-12-23；承接记录 500；基线 main：a1e9cb9e16246941ea64bda79c2af353127275fa；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 追查 500 的剩余证据缺口：adapter 层测试仍无法证明 BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 各自创建的 Rhino runtime/adapter 真正接到 transport。
- 修正：给 BadcatReadingEngineFactory 增加可选 BookSourceCatalog 注入点；生产默认仍使用 Room-backed FileBookSourceCatalog。新增 Robolectric BadcatFactoryCompositionRequestParityTest：一个路径实例化 BadcatSourceHttpGatewayFactory.create()，另一路径实例化完整 BadcatReadingEngineFactory.create()，通过各自真实 Rhino @js:java.ajax(...) 调用执行带 POST/body/header/read-timeout/retry/followRedirects 的请求，并捕获 transport 实际接收的请求；第二条路径仅将持久化 catalog 替换为内存 fixture，真实 runtime、gateway、adapter 和 login-session wrapper 均保持生产接线。
- 固定上游契约：Legado 330e606c 的 JsExtensions.ajax(url, callTimeout) 构造 AnalyzeUrl 并调用 getStrResponse()；本回归从源规则 JS 进入该调用路径，不直接 new adapter 或仅比较 prepare 结果。
- 验证结果：第一层 Run #585（ID `51226671160`，workflow `448736911`，event `push`，精确 SHA `3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`）全部通过。Integration contract 1,252/1,252；App JVM 1,313/1,313；failures/errors/skipped 均为 0；固定 Rhino artifact 与扩展源码恢复/校验成功。
- XML 报告确认 `BadcatFactoryCompositionRequestParityTest.bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports` 实际执行 1/1，通过且零失败/错误/跳过；artifact `17616694774`。
- 状态边界：Gate 4 的双组合根 transport-dispatch parity 证据通过；Gate 1–3/5–6 仍未验证，不开放生产 nested AJAX URL-option JS/bodyJs/WebView，不批准 PoC-3。第二层 Room/WebBook 正文持久化 E2E 仍未执行。

- 本轮未修改 workflow、固定上游、第二层范围、原始 APK/原始数据；未访问服务器，未构建 APK。
