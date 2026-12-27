# 第二类专属编号 693｜修复原生 SVG intrinsic size 的小数截断与 viewBox 回退

- 日期：2026-12-27；基线 main：b815ab1c13415ab3dbb205168080b087bb09c5ae；承接任务692；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 迁移范围：沿任务692确认的外部 SVG 原生资源链继续修复 ImageProvider.getImageSize → SvgUtils.getSize → SvgUtils.createBitmap → LegadoPageReaderView。固定上游 SvgUtils 同样使用 SVG document dimensions / viewBox 作为图片 intrinsic size；Badcat 的额外 Canvas 图片列依赖正整数尺寸完成测量与 bitmap bounds。
- 根因：当前 SvgUtils.getSize(svg) 对 documentWidth/documentHeight 和 viewBox 宽高直接 toInt() 截断。合法的小数尺寸（例如 10.1×5.01）会被缩小为 10×5；小于 1 的有效尺寸会变成 0，随后图片尺寸预取或 bitmap 创建失败。document dimensions 某一轴无效时，viewBox 的另一轴也需要独立回退，不能要求两轴同时回退。
- 修复：新增纯尺寸解析 calculateSvgIntrinsicSize，每轴优先使用有限正数 document dimension，否则独立回退有限正数 viewBox dimension，并向上取整为正整数；若任一轴没有可用尺寸，明确返回 null，由既有异常/图片失败路径处理，不伪造尺寸。SvgUtils.getSize 统一使用该解析器。
- 回归源码：扩展 SvgUtilsSizingTest，覆盖 fractional dimensions 向上取整、小于 1 的有效尺寸、document/viewBox 按轴混合回退，以及缺失/非有限/非正尺寸拒绝。
- 边界：只修复外部 SVG 图片的原生 intrinsic sizing；没有宣称 inline SVG vector-to-Canvas、MathML、DOM-only/JS-driven 语义或复杂 CSS 已迁移。inline SVG/MathML 继续按任务692安全 fallback；旧 WebView 兼容路径保留。
- 验证：新增/更新生产与 JVM 回归源码，尚未运行 Gradle/JUnit/Kotlin 编译/Android instrumentation/API28/API35/CI/APK。使用 [skip ci]；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：694。
