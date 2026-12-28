# 第二类专属编号 799｜收紧 raster data:image Base64 解码的输入校验

- 日期：2026-12-28；基线 main：`1e9667e2bb917accb7386ce3652cc1dbee8572a9`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 798。
- 复审任务798的原生 raster data URI 解码器时发现，`Base64.DEFAULT` 会忽略部分非 Base64 字符；因此带有合法 PNG/JPEG 数据并追加任意垃圾字符的 malformed data URI 可能被接受为有效 Canvas 图片。仅检查最终字节数不足以约束输入语法。
- 修复：Base64 解码前显式校验字符集、padding 位置/数量和编码长度；只容忍 ASCII 空格、TAB、CR、LF 作为换行空白；拒绝其它字符、内部/过量 padding、长度模 4 为 1 的输入。先按编码长度估算解码上限，再调用 `Base64.NO_WRAP`，避免为超限数据分配完整解码缓冲区。百分号编码路径和 raster MIME 白名单不变。
- 真实调用链保持：`LegadoPageLayoutInputResolver.requiresLegacyImageFallback` / `resolve` → `LegadoPageDataImage.readSize` → 同一 `readPayload`；Canvas 绘制时 `SourceBookActivity.imageBitmapResolver` → `LegadoPageDataImage.decode`。非法数据仍返回 null，由既有 resolver 将可见资源送回 WebView fallback；不改变章节布局、图片尺寸、bitmap 所有权或请求生命周期。
- 回归源码：Android instrumentation 新增垃圾字符、错误 padding、非法长度拒绝，以及 ASCII 换行空白仍可解码的用例；原有 PNG Base64/百分号字节解码用例保留。
- 验证：仅源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。旧阅读器主体与 WebView fallback 保留；未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：800。
