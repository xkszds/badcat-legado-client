# 第二类专属编号 798｜将有界 raster data:image 资源接入 Canvas 图片链

- 日期：2026-12-28；基线 main：`96e384bae0ea2c11f1d53d5cf3b7a8ba9ac01215`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 797。
- 任务797保留了旧 WebView 对 data URI 的显示能力，但完整迁移仍缺 Canvas 原生解码。当前图片链有两个不同阶段：布局前通过 `ImageProvider.getImageSize` 获取固有尺寸，绘制时先由 Glide 加载、失败后调用 Activity 的 `imageBitmapResolver`。两处此前都只认识书籍文件/书源资源，导致 data URI 不能成为原生图片资源。
- 新增 `LegadoPageDataImage`：只接受 PNG/JPEG/GIF/WebP raster data URI；支持 Base64 与百分号字节编码；对 URI 长度、解码字节数、图片宽高、总像素数设上限；先用 `BitmapFactory.Options.inJustDecodeBounds` 读取固有尺寸，绘制时按目标尺寸采样解码，异常/超限/不支持 MIME 返回 null。
- 生产接线：`LegadoPageLayoutInputResolver.resolve` 对支持的 data URI 读取同一解码器的真实固有尺寸；不支持/无效 data URI 仍触发任务797既有 WebView fallback。SourceBookActivity 的图片文件 resolver 不把 data URI 当书籍文件；图片 bitmap resolver 在 SVG/Legado ImageProvider 分支之前调用有界 data URI 解码。这样布局尺寸和最终 Canvas bitmap 共用同一解析语义。
- 回归源码：新增 Android instrumentation 覆盖 PNG Base64 与百分号编码尺寸、目标尺寸采样、非法/不支持 MIME、超长 payload 与损坏数据；扩展 resolver contract 覆盖支持的 raster 进入原生路径、SVG data URI 与无效数据保持 fallback。测试源码已补，未运行。
- 迁移边界：仅 raster PNG/JPEG/GIF/WebP 接入；SVG data URI、其它 MIME、超限或解码失败继续走旧 HTML/WebView，不声称覆盖所有浏览器 data URL。旧阅读器主体与 WebView fallback 保留。
- 验证：静态源码审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：799。
