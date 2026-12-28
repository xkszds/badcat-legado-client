# 第二类专属编号 802｜保留 EPUB/MOBI 无扩展名 GIF 的动画兼容

- 日期：2026-12-28；基线 main：e5e077eb2a6da16995b051a7555adf646e1da8a8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 801。
- 任务801的闭环复审发现，URL 扩展名和 BookHelp 文件签名无法识别尚未落入缓存、且 EPUB/MOBI 内部 href 无 .gif 扩展的归档图片；两类格式的既有只读尺寸解析器本来已经读取了受限资源字节，但只返回 Size，丢弃了可识别格式的字节信息。
- 修复：把只读归档解析结果提升为 ImageInfo(size,isGif)，同一字节缓冲同时产生固有尺寸和 GIF87a/GIF89a 签名；EPUB 普通资源与 OPF 选中的 synthetic cover、MOBI/KF8/PDB 资源均保留该元数据。已有缓存文件同样在读取尺寸时附带文件签名。Resolver 只调用一次 readExistingInfo；若资源为 GIF 则在 Canvas size map 发布前返回 fallback。远程未缓存资源仍按 pinned ImageProvider 下载/测量后读取书籍缓存文件签名。PDF 页码保持独立，不做 GIF sniff。
- 保留兼容 API：readExisting/read 继续返回 Size，委托新 metadata 方法，避免其它既有调用点被破坏；本轮只改变原生 reader layout resolver 使用 metadata 的路径。
- 回归源码覆盖 EPUB/MOBI 同一受限字节缓冲携带 GIF 类型、resolver 依据 metadata 在发布尺寸前 fallback，以及既有远程缓存签名路径；不改变 ZIP/PDB 读取上限、文件/描述符 owner、请求 fence 或 ImageProvider 缓存生命周期。
- 验证：仅源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。旧阅读器主体与 WebView fallback 保留；未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：803。
