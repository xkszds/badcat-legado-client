### 第三类专属编号 487｜补齐真实 OkHttp readTimeout 与 callTimeout 的独立端到端验证

- 日期：2026-12-22；承接记录 486；基线 main：d3a627f131c913dfe010fab8c37d79d6a38c2df9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核第一层启动规则：当前 GitHub 工具连接未提供 workflow_dispatch 写操作；必读清单明确要求无 dispatch 时，只能由命中 push.paths 的真实且必要代码/测试改动触发，禁止空提交/无关改动/改 workflow。
- 记录 486 已覆盖显式 callTimeout 的全程请求截止。继续核对发现 transport 还需独立证明 `timeoutMillis` 对应的 readTimeout 先于更长的 whole-call timeout 生效；配置 getter 测试只证明 OkHttpClient 参数，不能证明网络读取实际被中断。
- 新增本地 ServerSocket 回归：服务端读完请求头后不响应；客户端设置 `timeoutMillis=200ms`、显式 `callTimeoutMillis=2000ms`。断言请求到达、失败类型为 NETWORK、cause chain 含 timeout InterruptedIOException，且耗时低于 1500ms。该测试与 486 的 200ms callTimeout / 10s readTimeout 形成互补，分别验证读取超时与整次调用超时。
- 只增加 integration-contract 真实 transport regression 与第三类记录/索引/CI 摘要；不改生产实现、默认超时、workflow、依赖或 45 分钟限制。经此必要测试改动命中第一层 workflow 的 `integration-contract/src/test/**` push filter；单次原子提交后按精确 SHA 检查只启动 workflow 448736911。若出现任何额外 workflow，立即记录并核对，不取消运行。
- 状态：READ-TIMEOUT AND WHOLE-CALL-TIMEOUT HAVE DISTINCT LOCAL END-TO-END REGRESSIONS; SOURCE REVIEWED; FIRST-LAYER RUN PENDING.
