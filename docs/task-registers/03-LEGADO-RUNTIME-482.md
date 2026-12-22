### 第三类专属编号 482｜补齐所有直接 Runtime 的 downloadFile streaming 测试宿主

- 日期：2026-12-22；承接记录 481；基线 main：be88f4d4e6ee58d83f9e42648a849ff553f5189e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 继续检查 Run 568 日志，发现同一缺失 seam 还影响 `downloadFileUsesUpstreamExtFallbackWhenUrlHasNoLegalSuffix`。它与 source-file/cache manager 测试一样直接 new `RhinoSourceScriptRuntime`，只注入了 text `sourceConnectRequest`，没有注入 raw streaming callback；Pinned `java.downloadFile` 明确走 `httpConnectBytesStreamRequest`，因此该测试也必然命中 fail-closed 默认 callback。
- 修复：为该测试注入 `sourceConnectAnalyzeUrlBytesStream`，通过 ByteArrayInputStream 将 payload 交给消费者，返回无 body snapshot。与记录 481 的 source-file/cache fixture 一致；生产 factory 的 streaming host 已在 `BadcatReadingEngineFactory` 和 `BadcatSourceHttpGatewayFactory` 中接通，不添加新生产路径。
- 本次只修改 App JVM 测试 fixture 和第三类文档索引/状态；未修改生产 transport/runtime、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：ALL IDENTIFIED DIRECT-RUNTIME DOWNLOADFILE FIXTURES HAVE STREAM HOST; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.
