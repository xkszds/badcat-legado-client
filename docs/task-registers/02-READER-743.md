# 第二类专属编号 743｜修复 MOBI 文本记录索引越界判断

- 日期：2026-12-28；基于 main 42b6f3d170765f0310d6a991de6efbd5499254bc；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：MobiBook.getTextRecord 的索引保护使用 `index < 0 && index >= numTextRecords`，两个互斥条件以 AND 连接，导致负索引和超出记录数的索引都无法被该保护捕获。
- 修复：新增 validateMobiTextRecordIndex 并在 getTextRecord 访问 PDB 记录前调用，使用 OR 拒绝负索引和 `index >= textRecordCount`，保留 IndexOutOfBoundsException 语义。
- 上游核对：固定上游 MobiBook 同样存在 AND 条件错误；修复不改 PalmDOC 解压算法、记录偏移或合法记录读取。
- 回归源码：新增 MobiBookTextRecordIndexTest，覆盖首/末合法索引、负索引、恰好等于记录数及空记录集。
- 状态：生产调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：744。

---
