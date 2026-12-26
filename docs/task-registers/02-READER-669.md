# 第二类专属编号 669｜按 CSS Fonts 4 修正 @font-face oblique 方向匹配

- 日期：2026-12-27；基线 main：`9712bae1f8c2cea6ace1466d3de0357bddb51d9a`；承接任务668；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务667/668已支持 oblique face descriptor、最近角度选择及残余 shear，但 matcher 仍按绝对角度距离排序。CSS Fonts 4 §5.2 规定方向性搜索：正负请求互为镜像；请求角度绝对值达到11deg时，同方向较大角度优先；低于11deg时，同方向较小角度优先。未匹配同方向 face 时，原生默认合成斜体路径应优先使用 normal face，再考虑 italic face，最后才回退反方向 oblique face。此前只要存在任意 oblique face 就会屏蔽 normal fallback，可能选择反方向字体面。
- 修复：将 matcher 改为有序样式阶段排名：同方向 oblique → normal（由现有 TextPaint synthetic skew 达成目标角度）→ italic → 反方向 oblique；同一阶段先按 CSS 角度方向排序，再按现有 CSS 字重搜索顺序选择。负角度镜像处理；0deg 按 normal/零斜角处理。若最终选中 italic fallback，Typeface 创建时保留其 italic 样式，避免被请求 oblique 的 italic=false 参数错误清除。
- 实际调用链：CSS font-style:oblique <angle> → LegadoPageCssFontResolver.selectFontFaceKey → resolveTypefaceMatch → CssTypefaceSpan.updateMeasureState/updateDrawState → TextPaint Typeface/residual skew → StaticLayout → ReaderView Canvas。没有增加辅助空壳或改变字体下载/cache owner。
- 回归：替换旧“绝对最近”断言，覆盖正负角度、11deg 两侧、同方向优先、normal synthetic fallback、italic fallback、反方向最后回退，以及角度优先于字重/相同角度再按字重选择。既有 Android Spanned/TextPaint instrumentation 与 residual shear 回归保持不变。
- 上游/规范边界：固定 Legado 正文布局仍使用 Android Spanned/TextPaint/StaticLayout 契约；字体面匹配属于 Badcat CSS 扩展。规则依据 W3C CSS Fonts Module Level 4 §2.4、§5.2（2026-12-03 Working Draft）：https://www.w3.org/TR/css-fonts-4/#font-matching-algorithm。当前仅对本项目已支持的离散单角度 @font-face descriptor 执行匹配，不扩展变量字体、角度范围、多角度或其它 descriptor。
- 验证：静态源码、测试断言和调用链审查；未运行 Gradle、Kotlin 编译、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类或 APK。提交使用 [skip ci]；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：670。
