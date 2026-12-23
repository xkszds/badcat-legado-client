# 第二类专属编号 362（全局登记 1921）｜unsupportedReason 纳入原生页面发布门禁

- 日期：2026-12-23；基于 main `41c7c759916ae669454130cca0629ba469b0e4cc`；承接 1919 的 user CSS fail-closed。
- 根因：1919 已让带 active user CSS 的 mixed/plain TEXT chapter 在 body producer 返回 unsupportedBlockIndex，但 Coordinator.Result.isPublishable 只检查 chapter 完整性和 pageOffsetTable 完整性，没有检查自身的 unsupportedReason。Activity 虽已有 `layout?.isPublishable != true` 发布门禁，仍可能把标记了 unsupportedReason 的部分 Canvas 页面发布。
- 修复：将 `unsupportedReason == null` 加入 `isPublishable` 前置条件。所有 body unsupported block、offset map incomplete 等 coordinator 诊断现在都阻止 native page publish，Activity 保持 WebView。
- 回归：新增 coordinator-to-Activity JVM 源码契约，锁定 unsupportedReason 门禁和现有实际发布调用点。
- 边界：不更改 native layout 的错误诊断、不清空或改写用户 CSS、不影响无 profile 的 ZhLayout；只修复发布资格判断。
- 验证：源码和调用链静态复查完成；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
