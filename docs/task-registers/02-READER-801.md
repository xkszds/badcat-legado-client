# 第二类专属编号 801｜保留缓存与远程 GIF 图片的浏览器动画语义

- 日期：2026-12-28；基线 main：81838690f6190f64194f70718342c14796d9010b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 800。
- 复审任务800后继续沿真实生产链追踪：任务800只把 data:image/gif 移出原生白名单，但普通远程/缓存图片仍会经 LegadoPageReaderView.requestImage → Glide.asBitmap().into(CustomTarget<Bitmap>) → Bitmap LRU → Canvas draw。该路径无帧时钟，普通 URL GIF 仍会被静态化。
- 修复分两层且保持布局身份/请求 owner：
  1. LegadoPageLayoutInputResolver.requiresLegacyImageFallback 在尺寸请求前识别 data:image/gif 与 URL path 的 .gif 扩展（忽略大小写，去除 query/fragment），使常见 GIF 直接走既有 WebView renderer。
  2. 对无扩展名/伪装扩展名的远程或已有缓存资源，尺寸解析后检查 BookHelp 书籍缓存文件的 GIF87a/GIF89a 六字节签名；若命中则拒绝发布 Canvas layout，回到既有 HTML/WebView 动画呈现。PDF 页码资源不参与文件签名探测。签名读取只读 6 字节，不解码图片像素。
- 回归源码覆盖 .gif/大小写/query/fragment/data URI 路由、普通 JPG URL 不误判、扩展名无关的缓存 GIF 文件签名及非 GIF 文件拒绝；Activity → resolver → layout 发布门禁仍使用同一章节请求 fence。
- 边界：不把 GIF 静态化为 Canvas Bitmap；GIF 动画逐帧绘制仍未迁移，必须等 Canvas 具备帧时钟、可见性暂停、请求 generation 与 bitmap 生命周期闭环后再开放。EPUB/MOBI 内部资源通常依赖资源 href 扩展名；若归档资源无 .gif 扩展且未落入 BookHelp 文件缓存，当前签名探测无法识别，仍需单独审计该资源路径。旧阅读器主体与 WebView fallback 保留。
- 验证：仅源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：802。
- 后续闭合：任务802已将 EPUB 普通资源、OPF cover 与 MOBI/KF8/PDB 无扩展名图片的 GIF 签名并入只读 ImageInfo，归档资源未缓存时的识别缺口已闭合；见 `docs/task-registers/02-READER-802.md`。
