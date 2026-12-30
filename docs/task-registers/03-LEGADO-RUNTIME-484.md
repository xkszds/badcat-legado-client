### 第三类专属编号 484｜收紧大字节数组回归与原始书源快照

- 日期：2026-12-22；承接记录 483；基线 main：873ce839df9b438bcc98f8c5fb185a555d02d663；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 静态复核记录 483 的字节数组断言时发现 `RhinoSafeSourceJavaExtensions.base64Encode` 只有 String overload，不接受 ByteArray；不能把不存在的 overload 当作测试 API。改为对 AES 结果执行 `copyByteRange(0, 2_097_168)` 并确认 `copyByteRange(0, 2_097_169)` 必然失败，精确验证 AES/CBC/PKCS5 输出长度；原始和复制的 2MiB+1 UTF-8 数据仍以解码后字符数验证。
- 清理 header API rawJson fixture 中重复的 bookSourceUrl key，确保原始快照单义。
- 本次仅修正 App JVM 测试表达式/fixture；不添加 Java ABI、不修改生产实现或 workflow。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：BYTE ARRAY TEST USES ONLY EXISTING UPSTREAM-COMPATIBLE ABI; SOURCE REVIEWED; NOT EXECUTED.
