# 第二类专属编号 671｜按 CSS Fonts 4 收口 normal/italic/oblique 字体面回退

- 日期：2026-12-27；基线 main：`fa807b24995d74e7b41e80c54f2e932b05897f42`；承接任务670；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务667–670 逐步补齐 oblique 请求的方向匹配，但普通 normal/italic 请求仍使用“先筛同类 face，否则对全部候选只按字重排序”的旧路径；normal 请求因此可能跳过 CSS Fonts 4 要优先检查的非负 oblique face，italic 请求也可能在缺少 italic face 时错误选择 normal 而不是正向 oblique。另一个边界是非零 oblique 请求把 authored `oblique:0deg` 当作 normal synthetic face，令其越过 italic fallback。
- 修复：统一在字重匹配前执行样式阶段排名：normal 请求按非负 oblique（角度升序）→ normal → italic → 负向 oblique（接近0优先）；italic 请求按 authored italic → oblique ≥11deg（升序）→ 正向 oblique <11deg（降序）→ normal → 非正向 oblique；既有 oblique 请求保留方向/11deg 规则，并仅将真正的 normal face 用作 synthetic shear；normal/italic 请求若选中 authored oblique，也保留该字体面，不重建成合成 normal/italic。authored `oblique:0deg` 对非零请求留在非正向 oblique 回退阶段。
- 生产调用链：CSS font-style/font-weight → `parseFontFaceRules` 及 `selectFontFaceKey` → `resolveTypefaceMatch` → `CssTypefaceSpan` → TextPaint/StaticLayout → ReaderView Canvas；不改变字体下载、缓存、Typeface owner 或 fallback 生命周期。
- 回归：新增 normal/italic style order、oblique 角度阶段、style-before-weight、零角度 authored face 非零请求回退，以及 normal/italic 回退保留 oblique 字体面测试；保留既有 0deg 请求、正负方向、11deg 边界和 residual shear 回归。
- 上游/规范：固定 Legado `ContentTextView.kt`、`TextHtmlColumn.kt`、`TextChapterLayout.kt` 仍负责 Canvas/TextPaint/Spanned/StaticLayout 的布局绘制契约；面选择是 Badcat CSS 扩展。按 W3C CSS Fonts Module Level 4 §5.2（2026-12-03 Working Draft）核对 normal、italic、oblique 的离散静态 face 顺序：https://www.w3.org/TR/css-fonts-4/#font-matching-algorithm。
- 验证：仅完成源码、回归断言和真实调用链静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：672。
