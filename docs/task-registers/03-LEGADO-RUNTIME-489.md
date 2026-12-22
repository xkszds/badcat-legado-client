### 第三类专属编号 489｜闭合第一层日志中确认的阅读器/宿主契约夹具偏差

- 日期：2026-12-23；承接记录 488；本轮静态修复基线 main：6936f3ead1ee0e67f3edff528d10fbfd723b0e58；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 Run 51113476535（workflow 448736911，event=push，SHA e22fd19d7aae326b41acb23e18d0833d2f6fc760）在 App JVM 阶段失败；integration-contract、固定 Rhino artifact 与扩展源码校验通过。日志中有 155 条失败记录，跨 Rhino/宿主、Room/模型、阅读器、媒体及其他类别；不是 45 分钟超时。
- 重新核对 Run 511134 之后 main 上的既有修复并保留：4253454 将 Room schema acceptance 移到第二层 Android suite；56f9dae 将 native libarchive acceptance 移到 Android instrumentation；2be3cbd 隐藏 Rhino host-only 方法；6936f3e 同步冻结 Java helper ABI。上述提交均为 [skip ci]，尚未重新验证。
- 本轮确认并修正的夹具/契约问题：
  1. LegadoPageSourceLayoutMapTest 原始章节末尾换行被合成布局换行替代时，必须先 skipSource(1) 消耗原始 UTF-16 换行，再追加 synthetic segment。
  2. ReviewColumn 双页左栏位置按固定上游 ReviewColumnGeometry.start 计算：viewport 1000、左页边界 500、列宽 54、1px edge inset，正确范围为 445–499；段落编号 3 的 review ID 按 paragraphNum - titleOffset 为 2。
  3. CSS 字体匹配先选请求的 italic/normal 样式，再按 CSS weight 顺序选择；只有 400 italic 候选时，700 italic 请求应选 400 italic。
  4. 固定上游 AppPattern.imgPattern 的正则会匹配 data-src 子串；空 src 才是此处验证“不解析空图片地址”的有效夹具。RIGHT 对齐测试改用宽度小于 viewport 的图片，避免被正常缩放到满宽后无法观察右对齐。
  5. 大小写混合的 per-image Text 不是精确 text/TEXT inline 分支，测试需提供图片尺寸才能验证其 reviewCount 不被接受；阅读器静态契约路径统一相对 app module 根目录；批量正文身份守卫检查限定在 getContentBatchAwait 方法内。
  6. SourceVerification 的 WebView URL 回传调用按真实多行参数格式验证；RSS JS contract 测试类补齐闭合边界。
  7. 生产主题修正：BottomWebViewDialog 的 BottomSheet theme 明确设置 android:windowIsFloating=false，与 edge-to-edge bottom sheet 预期一致。
- 提交：c986cf35da1e1856f6bbb22cd394190e81598230（reader fixtures）；e5fce5696326c20c3c52e8a6064fd6adf39a0868（reader/host contracts）；7c9a086de0d44d67e1a667a8111d2c2e1f950e92（任务记录）；1c361e8655cf87034ac714929746b354f1b9f0b6（空 src 图片夹具）；7155f8b760ad89bc9bc285e67eb080cdeb0fcd8b（剩余 reader 源码路径）。所有提交均带 [skip ci]，没有启动验证。
- 验证边界：只完成 GitHub 源码静态审查和提交；未运行 Gradle/JUnit、未启动第一层/第二层、未修改 workflow、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。Run 511134 仍是旧 SHA 的失败证据，不能用本轮源码修正宣称通过；第一层仍 NOT VERIFIED。
- 未闭合项：旧日志中的其余失败类别仍须以当前 main 重新执行第一层后逐项归因；本记录不宣称 155 条失败已全部解决。
- 状态：CONFIRMED READER/HOST FIXTURE MISMATCHES CORRECTED; BOTTOM SHEET THEME FIXED; SOURCE REVIEWED; NO VALIDATION RUN; FIRST LAYER NOT VERIFIED。

