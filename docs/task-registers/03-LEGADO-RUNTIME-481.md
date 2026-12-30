### 第三类专属编号 481｜修正 Source file helpers 测试缺失的 AnalyzeUrl streaming host fixture

- 日期：2026-12-22；承接记录 480；基线 main：69ac078a579fbc2d67af53c3b5bc4c804a4d750e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 App JVM 日志中的 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 失败并非生产 factory 没接 streaming host。直接创建 RhinoSourceScriptRuntime 的测试 fixture 只注入了 sourceConnectRequest，却没有注入 sourceConnectAnalyzeUrlBytesStream；Pinned upstream downloadFile 会通过 httpConnectBytesStreamRequest 走 raw AnalyzeUrl streaming 分支，故落到 runtime 的 fail-closed 默认实现。
- 生产接线核对：BadcatReadingEngineFactory 在 main 中为 sourceConnectAnalyzeUrlBytesStream 注入 SourceHttpGateway.execute(... useWebView=false, rawBytes=true, streamBody=streamConsumer)；BadcatSourceHttpGatewayFactory 也有同样接线。生产 callback 已存在，不添加第二条 transport 路径。
- 修复：在 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的测试 runtime fixture 中注入 streaming callback；使用 ByteArrayInputStream 向消费端提供响应字节，并返回与 streaming contract 一致的无 body snapshot。保留原有 request 计数及跨 runtime CacheManager 映射断言。
- 本次只修改 App JVM 测试 fixture 与第三类任务记录/索引/CI 摘要；不修改生产 runtime、transport、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：STREAMING HOST TEST FIXTURE CORRECTED; PRODUCTION FACTORY WIRING SOURCE-REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.
