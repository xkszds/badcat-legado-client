# 第二类专属编号 825｜最低支持 Android API 提升至 29

- 日期：2027-01-02；基于 main `00f3cf40bc6c7d4a11346e45eeda6ffaaeeabde5`；按用户明确要求将最低 API 调整为 29。
- `app/build.gradle.kts`：`defaultConfig.minSdk` 从 28 提升到 29；`compileSdk=36` 与 `targetSdk=36` 不变。API28及更低版本不再属于本应用支持安装范围。
- 第五类 WebView E2E workflow 的模拟器矩阵由 API28/API35 调整为 API29/API35，并仅安装 android-29、android-35、android-36 平台；第二类 reader stage2 workflow 同步将 API28替换为API29。第二类 workflow 仍为手动触发，本提交不启动第二层验收。
- API29 是最低支持版本回归点，API35 保留新系统回归；不再对 API28 承诺兼容或执行受支持性验收。
- `TextPaint.wordSpacing` API29 guard 与 API29+ 测试保持；API28 fallback 代码可保留为防御性分支，但不再构成产品兼容承诺。
- 本提交待自动第一层和第五类 WebView E2E 对新 SHA 验证；未宣称测试通过。未访问停用服务器、未修改原版 APK/DEX/原始数据。
- 下一条第二类专属编号：826。
