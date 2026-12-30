# 第二类专属编号 744｜修复 MOBI 文本流跨记录 skip 与 EOF 越界

- 日期：2026-12-28；基于 main 96c7c75f670560040abe3f44268a1caea22e2f27；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：MobiBook.getTextRecordInputStream().skip 把 Long 请求强转 Int；负数可能污染 pos/available，超大值可能溢出；恰好跳到文本流末尾时旧代码会把 index 设置为记录总数后仍调用 getTextRecord(index)，越界抛错，违反 InputStream.skip 的非正数/EOF 语义。
- 修复：新增按累计 record end 二分定位的纯函数；skip 对 n<=0 返回 0，按剩余长度限制请求，跨记录直接定位目标记录与记录内偏移；到 EOF 时设置 index=numTextRecords 和空流，不再读取不存在的下一条记录。保持 pos/available 与新流位置同步。
- 上游核对：固定上游 MobiBook 同样使用 n.toInt、二分后无 EOF guard；修复仅改文本流 skip 状态转换，不改压缩记录数据或解码内容。
- 回归源码：新增 MobiBookTextRecordSkipTest，覆盖跨记录边界、当前偏移、Long.MAX_VALUE、负数/零请求、空记录和 EOF；源码 contract 确认生产 skip 使用新 resolver 并设置 EOF。
- 状态：生产调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：745。

---
