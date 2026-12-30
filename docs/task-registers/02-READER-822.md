# 第二类专属编号 822｜清除正文 HTML/CSS/图片布局中的旧 WebView fallback 语义

- 日期：2026-12-29；基于 main `e069016cf81cd58a7ef6614bdd8a90959f16ba6c`；承接任务818–821；核对 Canvas HTML parser、measured layout producer、image input resolver、相关 instrumentation/JVM contract tests、reader CSS customization 文档与架构说明。
- 发现：正文 WebView renderer 已删除，但 native HTML/CSS/image pipeline 仍使用 `requiresLegacyImageFallback` 命名，并在注释/测试/当前 CSS 文档中声称 unsupported HTML、MathML、SVG、font、white-space、animated image 会“保留/回退到 WebView”。实际 Activity 只消费 unsupported reason 并显示不可用状态；这些旧描述会误导实现与验收。
- 修正：
  1. 将 `requiresLegacyImageFallback` 更名为 `containsUnsupportedNativeImageSource`，语义明确为拒绝发布不支持的动画/无效 data image；行为和图片安全边界不变。
  2. 更新 `LegadoPageLayoutInputResolver`、`LegadoPageHtmlSpannedParser`、`LegadoPageHtmlLayoutProducer` 注释：unsupported 返回 reason/空 layout，由 Activity 显式报告，不再声称保留旧 WebView renderer。
  3. 更新图片、HTML/CSS、MathML、SVG、white-space、RTL/SHY 等测试名与 assertion message，仍断言原来的 unsupported reason，不改变支持范围。
  4. 更新 `docs/architecture.md` 与 `docs/reader-css-customization.md` 的当前行为说明；保留 CSS editor WebView preview、非 reader WebView、图片解码内部 fallback、历史 DOM anchor 映射及所有历史任务记录。
- 验证：NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API28/API35/CI/APK。仅源码/测试契约静态核对；未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：823。