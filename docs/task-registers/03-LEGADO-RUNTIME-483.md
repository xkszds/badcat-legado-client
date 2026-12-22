### 第三类专属编号 483｜修正 App JVM 中暴露的 BaseSource/字节 ABI 测试夹具

- 日期：2026-12-22；承接记录 482；基线 main：6388819297f02bf68ddf2503486bba0857a95b85；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 568 的失败清单中，三个 BaseSource 测试 fixture 未提供 `BookSource.rawJson`。当前 runtime 按设计从同一 sourceId 的原始 JSON materialize 固定上游 BookSource；rawJson 缺失时 `getPinnedBookSource()/getPinnedSource()` 为 null，不能用没有原始模型的测试对象假装生产 source。为 header、loginUi defaults、dynamic header fixtures 增加与 sourceId 一致的原始 JSON 快照。
- `toNumChapter` 的混合输入 `０三` 按 pinned `StringUtils.stringToInt` 先 full-to-half 后转整数/中文数；混合阿拉伯数字与中文数无法解析，正确结果是 -1。将测试输入改为纯全角数字 `０３`，仍验证 full-width normalization，而不是改变生产算法去迎合错误预期。
- Hutool `Sign.verify` 的上游方法签名接收 byte[] data 与 byte[] signature；测试传入 String 导致 Rhino 无匹配重载。改为 `java.utf8Encode(...)`，不增加非上游 overload。
- ByteArray 从 Java/Rhino 暴露的 `length` 是可调用方法而非测试中假设的 JS 数值属性。回归改用 `utf8Decode(...).length` 检查原始/复制数据长度，并用 Base64 字符串长度验证加密输出大小；copyByteRange 使用已知确切边界，仍验证大于 2MiB 输入不被裁切。
- 本次只修改 App JVM 测试 fixture/assertions 与第三类文档；不修改生产 ABI、上游行为、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：SOURCE FIXTURES ALIGNED WITH PINNED MODEL/ABI; TEST EXPECTATIONS ALIGNED WITH PINNED UPSTREAM; NOT EXECUTED; FIRST LAYER NOT VERIFIED.
