### 第三类专属编号 496｜闭合 Run 512132 的 Rhino helper 包装与固定上游测试契约

- 日期：2026-12-23；承接第三类 495；基线 main：`36b618703596f9e6feb5b31f977787473cd59aea`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 第一层证据：Run 51213260502（workflow 448736911，event=push，SHA `36b618703596f9e6feb5b31f977787473cd59aea`）完成 App JVM 测试阶段，1,312 项中 13 项失败。分类拆分为第三类 12 项（Rhino/host 11 项、SourceContext 1 项）和第二类阅读器静态契约 1 项；第二类另记 1908，不计入本记录。
- 生产缺口：`RhinoSafeSourceJavaExtensions` 被错误注册为 `NativeBaseSource.factory`。该 wrapper 的 setter/property 隐藏规则只适用于真实 BaseSource；应用到 Java helper 后会把 `setRedirectUrl` 当成属性 setter 隐藏，导致 `java.setRedirectUrl(...)` 报 `Cannot find function setRedirectUrl`。移除 helper 类的错误注册；保留 pinned BookSource 与 SourceNavigationBoundBaseSource 的 BaseSource wrapper 注册。现有 `supportsLegadoGetStringThreeArgumentContentAndUrlResolution` 回归直接覆盖该方法调用。
- 固定上游契约与夹具校准：
  1. `RhinoSourceLoginExtensions.updateSourceModel` 只刷新模型快照/字段，不清除按 sourceId 存储的 `sourceVariable_<key>` 与 `v_<key>_<name>`；SourceContext 回归改为验证其保留。
  2. pinned `CacheManager.putMemory/getFromMemory` 使用进程级 LRU，跨书源共享；cache 回归改为验证 app-global memory 语义，并显式删除测试 token，避免污染其它用例。
  3. shared jsLib scope 中可见 Rhino 的 `java` package namespace 对象，但不应捕获调用级 helper；回归改为检查 `java.putString` 是否为函数及 `source` 是否泄漏。
  4. pinned `JsExtensions.get(urlStr, headers)` 直接执行 `Jsoup.connect(urlStr)`，不自动解析相对 URL；GET fixture 按原始相对路径验证。
  5. pinned `JsExtensions.connect(url, header)` 的第二参数是 JSON 字符串；headerMapF 回归改传序列化 JSON，不再传非上游 JS Map。
  6. 完整 AnalyzeUrl transport helper 要求保留真实 raw OkHttp `Response`；测试 fake 增加 rawResponse，不放宽生产 `requireRawResponse` 约束。
  7. pinned ajaxAll 在请求前解析相对 URL；并发/批量 fixture 不再对已绝对化 URL 二次拼接域名。
  8. Java `String` 返回值在 Rhino 中可能是包装对象；空字符串 AnalyzeRule 断言先显式 `String(...)` 再比较。
  9. nested AJAX 测试不再假设调用级 lexical/var 变量跨独立 evaluation 持久化；改为在同一次活动 evaluation 中验证 bodyJs 失败后调用方局部绑定不被破坏。该测试 seam 不代表生产 nested AJAX 已启用；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 composition roots 继续 fail-closed。
  10. clear-source regression 改为直接验证 `globalThis` source-global namespace，并把 `EngineResult.Failure` 输出放入断言消息。旧失败只暴露了 ClassCastException；Run 51216991290 的新报告中该 clearSourceState/source-global regression 已通过，因此该诊断项关闭。
- 边界：没有修改固定上游、生产 nested AJAX/WebView 门禁、CI workflow、超时限制、第二层八大类验收、原始 APK/数据或服务器。第一层本次真实代码/回归变更命中 push.paths，提交后自动触发唯一第一层 workflow 448736911。
- 状态：BASESOURCE HELPER WRAPPER DEFECT FIXED IN SOURCE; UPSTREAM FIXTURE CONTRACTS CORRECTED; CLEAR-SOURCE REGRESSION PASSED IN RUN 51216991290; THREE OTHER TEST CONTRACTS TRACKED IN RECORD 497.
