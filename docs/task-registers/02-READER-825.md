# 第二类专属编号 825｜最低支持 Android API 调整决定撤回

- 日期：2027-01-02；用户随后明确撤回“最低 API 提升至 29”的决定，恢复 Android API 28 为最低支持版本。
- app/build.gradle.kts：defaultConfig.minSdk 恢复为 28；compileSdk=36 与 targetSdk=36 不变。API28及以上为支持范围。
- 第五类 WebView E2E 与第二类 reader instrumentation 的设备矩阵恢复为 API28/API35；SDK 安装项同步恢复 android-28。API28验证最低支持版本，API35覆盖较新系统。
- 第二类 #824 / 第五类 #153 的 TextPaint.wordSpacing 修复继续保留：该属性仅在 API29+ 读写；API28 使用默认字距，不访问不存在的 getter/setter。API29 专项属性测试仍限定 API29+，但 API28完整 reader/WebView instrumentation 必须执行。
- 本记录取代本编号先前的 API29最低版本决定；不是新增兼容性缺陷。提交后以新 SHA 的第一层、WebView E2E 实际结果为准，不提前宣称通过。
- 本次只恢复 minSdk 与测试矩阵，不启动第二层八类验收。
