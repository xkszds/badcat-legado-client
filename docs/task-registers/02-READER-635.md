# 第二类专属编号 635｜补齐 WebView JavaScript lease 的异常与重复回调回归

- 日期：2026-12-26；基线 main：`682b86e0eccdfc2cef3ee522c7311b4309971c21`；承接任务 633/634；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 task633 的异常/一次性完成分支：生产执行器已在开启 JS 同步失败时释放刚申请的计数，并为每个异步 evaluation 使用 once guard；原测试只覆盖 evaluateScript 抛错，未直接锁定 WebSettings 开启失败与重复 callback。
- 回归补齐：模拟首次 setJavaScriptEnabled(true) 抛错后再次执行成功，验证失败 lease 不泄漏且原始 false 状态保留；模拟同一 callback 重复到达，验证它不能提前释放另一条并发请求的 lease。
- 生产逻辑不变；真实调用链仍为 SourceChapterActivity/BadcatWebViewPurificationAdapter → LegacyReaderWebViewHost → ScopedWebViewJavascriptExecutor。与 task634 的 script-free document 输入边界互补。
- 状态：新增两项直接调用生产执行器的 JVM 回归源码并完成静态结构审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：636。
