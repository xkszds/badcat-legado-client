# 第五类专属编号 88｜校验 PPRule 正文图片资源 URL，阻断不安全协议（2026-12-31）

- 发现缺口：编号87前，`extractSafeNovelContentHtml()` 已对锚点 href 执行 HTTP(S)/无凭据校验，但图片节点的 `src`、`data-original`、`data-src`、`data-srcset` 未进入同等校验；后续 `HtmlFormatter.formatKeepImgAndSafeAnchors()` 会保留并解析图片地址，可能把 file/ftp/带凭据或活动内容地址交给阅读器图片链。
- 修复：PPRule 小说静态片段现在选择既有优先级图片源（data-original、data-src、data-srcset、src），统一解析为安全绝对 HTTP(S) URL；将所选结果写回 src 并清除备用 URL 属性。允许受限的 PNG/JPEG/GIF/WebP/AVIF Base64 data image（解码后不超过 2 MiB），拒绝 SVG data、无效 Base64、空地址、非 HTTP(S) 与带凭据地址。
- 新增离线回归覆盖：相对 data-original 优先于占位 src 并规范化；有效 PNG data image 保留；javascript/file/ftp/凭据 URL/SVG data/无效 Base64 均 fail-closed。普通 Legado ContentRule 路径、漫画图片提取路径和视频链接路径不变。
- 本编号只改 PPRule evaluator 与对应 integration-contract 测试及本登记/快速入口；不改规则资产、Host 选择、WAP 链、Legado JS 链、workflow。提交后只跟踪一条第一层 `.github/workflows/legado-stage1-tests.yml` push CI；第二层 API28/35 与 Room API35 不启动。待新 SHA 实际验收，不预先宣称通过。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号89。

---

# 第五类专属编号 87｜IPv6/端口边界回归修复及第一层验收通过（2026-12-31）

- 编号87修复提交：`a224324c8f49e33ed886e69dc47324267ed7a8e1`；第一层 Run #646（ID `52972147583`，workflow `legado-stage1-tests.yml`，event=`push`）已完成，结论 `success`，唯一 Job `stage1-tests` 及全部步骤成功。
- 已下载并检查 Run #646 的 JUnit XML：integration-contract 共 86 个 suite、1,340 项测试，0 failures、0 errors、0 skipped；App JVM 共 303 个 suite、1,795 项测试，0 failures、0 errors、0 skipped；合计 3,135 项，全部通过。新增 `hostSelectionAcceptsBracketedIpv6AndRejectsInvalidAuthorityPorts` 在 `BadcatPpRuleCatalogTest` 中实际执行并通过。
- Rhino 固定 artifact 恢复、SHA/blob 校验、extension sources 恢复及 App JVM 完整测试步骤均成功。编号86原提交 Run #645 的编译失败已由编号87修复并在新 SHA 上复验；不把 Run #645 记为成功。
- 本次仅一条第一层 push CI（Run #646）；第二层 API28/35 与 Room API35 未启动，设备验收状态不变。生产 Host 匹配逻辑、PPRule 资产、WAP 链、Legado JS 链均未改动。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号88。

---

# 第五类专属编号 87｜修正 IPv6/端口回归测试编译错误并重新验证（2026-12-31）

- 编号86提交 `944f9cb0e5a1de9be2c1ca81bda3238dc0c519f6` 的第一层 Run #645（`52971549865`）已失败；日志确认失败发生在 `:integration-contract:compileTestKotlin`，三个参数被错误传给 Kotlin 的 `assertEquals`，导致将说明字符串和错误码按 Double 参数重载解析。集成测试本身未执行，App JVM 阶段被跳过，且无测试报告 artifact。
- 修复：非法 URL 断言改为与同文件既有测试一致的两参数形式，直接断言 `EngineErrorCode.INVALID_SOURCE` 与 `Failure.code`。不改生产 Host 解析、不改变预期错误分类，不删除 IPv6/zone ID/端口/scheme 用例。
- 本编号只修复回归测试编译问题并同步登记；不修改 PPRule 资产、生产规则、WAP 链、Legado JS 链或 workflow。新 SHA 应只触发一条第一层 push CI；第二层 API28/35 与 Room API35 不启动。待新 SHA 第一层实际结果，不预先宣称通过。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号88。

---

# 第五类专属编号 86｜补齐 PPRule Host 选择的 IPv6 与端口边界回归（2026-12-31）

- 基线 main：`b907cb87fce480c0d293f0835de736daa3d9ab76`；编号85已记录 Run #644 第一层 3,134 项测试全部通过。
- 审查现有 `BadcatPpRuleCatalogTest` 后发现：已有 IDN、DNS 根点、userinfo、超长 URL、重复 Host 覆盖，但没有直接锁定 bracketed IPv6、IPv6 zone identifier 和非法端口边界的成组回归。
- 新增离线测试：验证 bracketed IPv6 在大小写与合法端口变化下仍按 Host 精确选择；拒绝 IPv6 zone ID、未加方括号的 IPv6 authority、端口 0/65536/空值/非数字、以及非 HTTP(S) scheme。测试只覆盖目录 Host 入口，不改变任何生产解析逻辑。
- 本提交只修改 integration-contract 回归测试与本登记/快速入口；不修改 PPRule 资产、生产规则、WAP 链、Legado JS 链或 workflow。由于路径命中 `.github/workflows/legado-stage1-tests.yml` 的测试触发条件，只应产生一条第一层 push 验证；第二层 API28/35 与 Room API35 不启动。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。新测试须以新 SHA 的第一层实际结果为准，不预先宣称通过。下一编号87。

---

# 第五类专属编号 85｜记录 PPRule Host 归一化修正的第一层验收结果（2026-12-31）

- 基线提交：`469a68391980930faa42e6dcd230249f4a2241eb`；第一层 Run #644（`52969195524`，workflow ID `448736911`，event=`push`）已完成，结论 `success`，Job `stage1-tests` 与全部步骤成功。
- 已下载并检查 Run #644 的 JUnit XML 证据：`integration-contract` 共 86 个 suite、1,339 项测试，0 failures、0 errors、0 skipped；App JVM 共 303 个 suite、1,795 项测试，0 failures、0 errors、0 skipped。固定 Rhino artifact 大小/blob 校验、扩展源码恢复步骤亦成功。
- 因此编号84的唯一失败项已由修正后的测试语义覆盖，并在当前 SHA 上通过完整第一层：唯一归一化 Host 精确命中；同一归一化 Host 的重复记录必须返回 `EngineErrorCode.PARSE`。生产 Host 端口忽略语义及重复项 fail-closed 未改变。
- 本条仅补充已完成 CI 的客观证据，不新增生产代码、不改变总完成清单的设备/API28/API35/第二层验收状态。第二层 API28/35 与 Room API35 未启动；本次仅一个第一层 push run。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号86。

---

# 第五类专属编号 84｜校正 PPRule 目录 Host 覆盖测试的端口归一化预期（2026-12-31）

- 基线 main：`613f356b60b0aa7e6c32a87c7cfcdaacd2507c56`；第一层 Run #643（`52968375042`，workflow 448736911，event=push）已结束失败。integration-contract 测试 1,339 项全部通过；App JVM 测试 1,795 项中 1,794 项通过，仅 `BadcatPpRuleCatalogStoreTest` 1 项失败。
- 失败位置：目录覆盖测试在 `www.qingdou.net:88` 处要求每条原始记录单独返回 Success。检查生产 `BadcatPpRuleCatalog.selectForUrl`：Host 匹配有意忽略 URL 端口；目录索引保留归一化后的所有冲突记录；当多个记录归一化为同一 Host 时返回 `EngineErrorCode.PARSE`，防止任意挑选规则。这是既定 fail-closed 语义，不应为了测试通过而改变生产匹配。
- 修复：测试先按 URI 提取端口无关的 Host 分组。每个唯一归一化 Host 必须返回 Success 且精确匹配原条目；每个归一化重复组必须返回 PARSE 歧义失败。继续校验原始 Host 记录无重复且总数为 1,583。没有修改生产 PPRule 逻辑、原始资产、Host 归一化、端口处理或歧义保护。
- 本批仅校正回归测试预期及任务登记/快速入口；保留 Robolectric 4.16.1、JVM SDK 35 与 AGP 合并资源配置。待新 SHA 唯一第一层 CI 复验；第二层 API28/35 与 Room API35 不启动，不更新总完成清单验收状态。
- 未访问停用服务器；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号85。

---

# 第五类专属编号 83｜对齐 Robolectric 与应用 targetSdk，并固定 JVM 测试 SDK（2026-12-31）

- 基线 main：`a1da13aeced43bc7e43e439ab912d8b6b057d402`；第一层 Run #642（`52966850117`，workflow 448736911，event=push）已完成失败。integration-contract、固定 Rhino artifact 与 extension source 检查全部通过；App JVM 共执行 3,077 项，5 个测试类初始化失败。
- 失败类：`BadcatPpRuleCatalogStoreTest`、`BadcatWapSearchBundleStoreTest`、`BadcatWapSecondaryScriptAssetTest`、`ReaderCssDocumentTest`、`MobiFileChapterIdentityTest`。5 项错误均为 Robolectric 初始化阶段抛出 `Package targetSdkVersion=36 > maxSdkVersion=35`；并非 PPRule 资产内容、SHA、Host 目录或业务断言失败。
- 根因：应用 compile/target SDK 已为 36，但测试依赖仍固定在 Robolectric 4.14.1（最高支持 Android SDK 35）。编号82启用 AGP 合并 Android resources/assets 后，测试终于使用应用合并 Manifest，暴露出此前被资产配置问题遮蔽的 targetSdk 与 Robolectric 支持范围不匹配。
- 修复：将测试依赖升级至稳定版 Robolectric 4.16.1（支持 Android SDK 36）；新增 `app/src/test/resources/robolectric.properties`，明确将 App JVM Robolectric 默认运行 SDK 固定为 35，避免依赖升级后测试默认 SDK 随最高支持版本漂移。保留 `unitTests.isIncludeAndroidResources = true`，使 Robolectric 仍读取 AGP 合并 Manifest/resources/assets。
- 本批不改生产代码、原版 PPRule/WAP 资产、任何测试断言或 CI workflow；不删测试、不降低覆盖。新配置待唯一第一层 CI 实际复验，第二层 API28/35 与 Room API35 不启动；不更新总完成清单的验收通过状态。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号84。

---

# 第五类专属编号 82｜启用 Robolectric 的 Android 合并资源与 assets（2026-12-31）

- 基线 main：`1d55b0d19f95c429af5789210dda548b44fb0901`；第一层 Run #641（`52965644078`，workflow 448736911，event=push）已结束失败。integration-contract、固定 Rhino artifact 与 extension source 检查全部通过；App JVM 共执行 1,795 项，只有 3 项失败，均为 PPRule/WAP 的 AssetManager 资产读取。
- 实际失败：`BadcatPpRuleCatalogStoreTest` 与 `BadcatWapSearchBundleStoreTest` 未能加载其打包资产；`BadcatWapSecondaryScriptAssetTest` 对 `badcat/wap/search-bundle.properties` 抛出 `FileNotFoundException`。检查仓库树确认所需文件确实存在于 `app/src/main/assets/pprule/**` 与 `app/src/main/assets/badcat/wap/**`；生产 AssetManager 路径正确。
- 根因纠正：编号81移除显式 `assetDir` 后假设 Gradle 已向 Robolectric 提供 `android_merged_assets`，但 `app/build.gradle.kts` 的 `android {}` 从未启用 `testOptions.unitTests.isIncludeAndroidResources`。因此 JVM 测试未得到 AGP 合并后的 Android manifest/resources/assets；仅移除 `@Config(assetDir=...)` 不会自动生成这些资源输入。Run #641 以 1,792 项通过、3 项资产测试失败直接验证了这一点。
- 修复：在 Android 配置中启用 `testOptions { unitTests.isIncludeAndroidResources = true }`，让 AGP 为 Robolectric 任务提供合并 manifest、resources 与 assets；继续保留三个测试的默认 Robolectric 资源解析，不再覆盖 assetDir，不设置全局 workingDir。所有资产摘要、1,583 Host 全量检查、WAP bundle 内容/签名和辅助脚本 SHA 断言保持不变。
- 本次只改 JVM 测试资源配置与第五类登记/快速入口；不改生产代码、资产、CI workflow 或测试断言。未本地运行 Gradle；修复待下一次第一层 Run 实际验证。提交后只检查唯一第一层 push 工作流，第二层 API28/35 与 Room API35 不启动。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。下一编号83。

---

# 第五类专属编号 81｜恢复 App 测试模块工作目录并使用 Gradle 合并 assets（2026-12-31）

- 基线 main：`229caec15fffa8f83e74fa71179aa0ea23a70793`；第一层 Run #640（`52964740468`，workflow 448736911，event=push）已结束失败。integration-contract、固定 Rhino artifact 与 extension source 检查全部通过；App JVM 报告共 3,134 项、196 项失败。
- 失败证据与根因：其中 193 项为测试通过相对路径读取 `src/main/java/**`、`build.gradle.kts` 或资源文件时 FileNotFound；这些契约测试依赖 Gradle App 子项目默认工作目录。编号80把所有 Test JVM 的 `workingDir` 强制改为仓库根目录，反而使相对路径基准错位。另有 3 项离线资产测试仍因显式 `@Config(assetDir=...)` 覆盖 Android Gradle Plugin 为 Robolectric 提供的合并资产目录而失败；Robolectric 的非默认 assetDir 相对 manifest 目录拼接，不能用仓库路径替代合并 assets。
- 修复：撤销全局 Test `workingDir` 覆盖，恢复 App 模块默认工作目录；从 PPRule catalog、WAP bundle、secondary-script 三个资产测试移除显式 `@Config(assetDir=...)`，让 Robolectric 使用 Gradle test_config.properties 提供的 `android_merged_assets`。保留资产摘要、Host 全量校验、bundle 内容校验和所有断言，不修改生产代码或资产。
- 本批仅修正测试环境配置及登记；不修改 CI workflow，不启动第二层 API28/35 或 Room API35，不更新总完成清单验收状态。提交后只跟踪该 SHA 自动触发的第一层唯一工作流。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。修复待第一层复验，不预先宣称通过。下一编号82。

---

# 第五类专属编号 80｜固定 Robolectric JVM 工作目录以正确加载主资产（2026-12-31）

- 基线 main：`87c00bd272f6b36b9715e1e6662f63a1ee3a0590`；第一层 Run #639（`52962930289`，workflow 448736911，event=push）已结束失败。integration-contract、固定 Rhino artifact 与 extension source 检查通过；App JVM 测试结果中 3 项失败，分别为 PPRule catalog、WAP search bundle 和 secondary-script 资产读取；Canvas reader restore contract 已通过。
- 报告证据：`BadcatWapSecondaryScriptAssetTest` 抛出 `FileNotFoundException: badcat/wap/search-bundle.properties`；另两项存储器测试未加载到 APK 资产，返回非 Success。仓库资产实际位于 `app/src/main/assets/**`，不是测试目录下的 `assets/**`。
- 根因修正：Robolectric 的 `assetDir` 是相对测试 JVM 工作目录解析；Gradle 子项目测试 JVM 默认工作目录并非仓库根目录。仅改注解相对路径会产生两次反向偏差。现在在 `app/build.gradle.kts` 为该项目 Test 任务显式固定 `workingDir = rootProject.projectDir`，三个测试统一声明 `@Config(assetDir = "app/src/main/assets")`，使配置指向仓库内真实打包资产目录。
- 本批只调整测试执行工作目录和三个测试资源配置；不修改生产 AssetManager、资产字节、摘要校验、测试断言或工作流，不删测试。
- 单一原子 main 提交后只检查该 SHA 的 push 工作流，确保第一层仅启动一条；第二层 API28/35 与 Room API35 保持手动触发、不启动。总完成清单验收状态不变。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；漫画/视频仍不接入。修复待第一层复验，不预先宣称通过。下一编号81。

---

# 第五类专属编号 79｜修复 Run #638 剩余 4 项 App JVM 测试失败（2026-12-31）

- 基线 main：`9a7d72c2d9c532e37cb8a1781e89377d9bb6098a`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证证据：第一层 Run #638（`52961527964`，workflow ID 448736911，event=push，SHA `9a7d72c2d9c532e37cb8a1781e89377d9bb6098a`）已结束失败；integration-contract、固定 Rhino artifact 与 extension source 检查通过；App JVM 执行 1,795 项，剩余 4 项失败。
- 失败归因：
  1. PPRule catalog、WAP bundle、secondary-script 三项 Robolectric 资产读取仍失败。Run #638 的 secondary-script 报告明确为 `FileNotFoundException`；Robolectric 的 `assetDir` 路径相对 AndroidManifest 所在目录，而不是仓库根目录，因此此前填写 `app/src/main/assets` 仍然错误。
  2. Canvas reader 一项静态契约仍引用旧变量 `savedScrollSourcePosition` 和旧 `showPage(savedPage)` 调用形式，且在整个 Activity 文件范围内比较索引；当前生产实现实际使用 `savedSourcePosition`、`safeSourcePosition`，并在同一 restore block 中调用 `pageReaderView.showPage(`。
- 修复：
  1. 三个 Robolectric 测试统一将 `@Config(assetDir = "assets")` 指向 manifest 同目录下的 assets 文件夹；生产 AssetManager 路径、资产内容、摘要校验均不变。
  2. Canvas reader contract 将断言限制在 `viewportPositionKey` 到 `readerAnchorState.clearPendingViewport()` 的真实恢复代码块，核对当前 source position 变量、showPage 调用顺序及 source-to-layout 映射。
- 本批仅修正测试配置和过期静态契约，不修改生产逻辑、不删除测试、不放宽断言。
- 本次代码与登记/quick-start 通过一个原子 main 提交；只跟踪该提交自动触发的第一层 `.github/workflows/legado-stage1-tests.yml`。第二层 API28/35 与 Room API35 仍仅手动触发，不启动；不修改总完成清单的验收结论。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；未接入漫画/视频。当前修复待新 SHA 第一层验证，不宣称通过。下一编号80。

---

# 第五类专属编号 78｜修复 Run #637 剩余 8 项 App JVM 测试失败（2026-12-31）

- 基线 main：`f84beea449cec4b381b5eba9a4955bcc0cf26e98`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证证据：第一层 Run #637（`52960166255`，workflow ID 448736911，event=push）已结束失败；integration-contract、固定 Rhino artifact 与 extension source 检查通过；App JVM 执行 1,795 项，剩余 8 项失败。
- 失败归因：3 项 Robolectric 测试因 assetDir 错误无法读取打包资源；2 项书签/高亮静态契约仍按旧方法边界和旧 SourceRange 构造器断言；2 项 Canvas reader 契约使用了过期的 dispatcher 提取范围与旧 source-position 恢复表达式；1 项 MathML 契约仍断言已移除的旧空白子节点判断。
- 修复：
  1. PPRule catalog、WAP search bundle、secondary script 的 Robolectric assetDir 统一设为 `app/src/main/assets`，与仓库根目录执行 Gradle 的实际路径一致。
  2. 书签 progress 契约以 `captureReaderProgressSnapshot()` 作为 updateReaderProgress 方法边界，避免误把后续书签保存方法纳入断言；高亮 SourceRange 契约同步到当前五参数（含 selection 标记与 ruleId）结构。
  3. Canvas reader 契约按实际 `dispatchAccessibilityTargetClick(target): Boolean` 声明提取函数，并断言当前 `sourceLayoutMap.sourceToLayout(safeSourcePosition)` 恢复路径。
  4. MathML 契约检查当前 `children.any { hasVisibleContent(it) }` 可见内容门禁，不再要求已删除的旧文本节点表达式。
- 本批仅修正测试夹具/静态契约，不修改生产逻辑、不删除测试、不放宽断言。编号77中的 WAP 深层不可变快照与 CSS italic fallback 生产修复保持不变。
- 本次以一个原子提交更新上述测试与本登记；只允许该提交触发第一层 `.github/workflows/legado-stage1-tests.yml`。第二层 API28/35 与 Room API35 仍仅手动触发，不启动；不修改总必读清单的验收结论。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；未接入漫画/视频。当前修复待 Run #638 第一层验证，不宣称通过。下一编号79。

---

# 第五类专属编号 77｜修复 Run #636 的 22 项 App JVM 回归失败（2026-12-31）

- 基线 main：`18a171dc7c51d41186186d4786bebacb4ff952a8`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证证据：第一层 Run #636（`52954344680`，workflow ID 448736911，event=push）已完成失败；integration-contract、固定 Rhino artifact 和扩展源码校验通过；App JVM 实际执行 1,795 项，22 项失败。
- 生产缺陷修复：
  1. WAP session 的 `toList()` 仅复制集合，返回的列表仍可经 MutableList cast 修改。现对 WAP session chapters、image/link/document anchors、next-page URLs 使用独立 ArrayList + `Collections.unmodifiableList`；`ProcessedBookContent.immutableCopy()` 的 textList/effectiveReplaceRules 同样真正不可变。
  2. CSS oblique 请求仅有精确权重 italic @font-face 可回退时，重新调用 Typeface.create 会丢失该字体的 italic style。现在精确权重分支直接保留已匹配 Typeface；其它权重仍按 CSS weight 做合成。
- 测试夹具/契约修复：
  1. PPRule catalog、WAP bundle 与 secondary-script 的 Robolectric assetDir 曾误改为 `src/main/assets`；Run #637 证实该路径无法读取 APK assets，本次统一纠正为仓库根目录下的 `app/src/main/assets`。
  2. BitmapFactory data-image 测试启用 SDK 35 Robolectric，避免 mock Android framework 无法解码 PNG/JPEG 尺寸。
  3. ContentProcessor 预取消用例显式传入 paragraphIndent，避免无关默认参数触发未初始化的 appCtx；固定上游默认行为不变。
  4. raw-HTML cancellation 用例改为生产同款 Gson `JsonReader`，在后续 buffer read 取消，验证 `BadcatCancellationCheckingReader` 的读后取消传播。
  5. CSS underline-offset 合法/非法值测试与同规则 `text-decoration-line` 配对，符合 native Canvas fail-closed 投影要求。
  6. 书签/高亮 contract 同步到当前 source-position 映射、HighlightStyle editor、跨章节写入守卫及 `ReaderSelectionHighlightStore` 的 note/legacy-record codec。
  7. Canvas reader contract 同步到当前 dash path、TalkBack disabled/click guard、节点 ACTION_CLICK 条件、viewport focus cleanup、scroll RangeInfo 和 image script callback。
  8. MathML mfenced contract 检查动态配置 separator；Review ID 预期按固定 Legado `ContentTextView.resolveReviewId` 的规则修正：偏移后不大于零时回退原 paragraph number。
- 未删除测试、未放宽断言安全边界；未改 workflow。新提交只应触发第一层 `.github/workflows/legado-stage1-tests.yml`；第二层 API28/35 与 Room API35 仍仅手动触发，本轮不启动。未修改 `docs/project-completion-checklist.md` 验证结果。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；未接入漫画/视频。当前修复待新 SHA 第一层验证，不宣称通过。下一编号78。

---

# 第五类专属编号 76｜修复 Run #635 的 Rhino 测试对象类型编译错误（2026-12-31）

- 基线 main：`271c0e3115b39a3fc019d80a0489731ac5dd621b`；第一层 Run #635（`52921663847`，workflow ID 448736911，event=push）已完成失败。
- 结果：`:integration-contract:test`、固定 Legado Rhino artifact 校验、固定 Rhino extension source 校验全部通过；App JVM 在 `:app:compileDebugUnitTestKotlin` 失败，尚未执行 JUnit 用例。
- 编译诊断共 8 条，全部位于 `BadcatJsRawNovelHtmlResponseTest.kt` 的测试辅助构造器：`Context.initStandardObjects()` 返回 Rhino `TopLevel`（其 API 的 scope 参数类型是 `VarScope`），`Context.newObject/newArray` 同样要求 `VarScope`，此前误将 helper 的 scope 声明为 `Scriptable`；批量数组重载需要 `Array<Any>`，此前传入 `Array<Scriptable>`。这属于测试夹具编译错误，不是生产解析器或 PPRule 运行时故障。
- 修复：测试 helper 改用固定 Rhino API 的 `VarScope`；批量条目通过 `MutableList<Any>` 形成 `Array<Any>` 后传入 `Context.newArray`。仍直接构造 Rhino Scriptable 对象，不使用 `Context.evaluateString` 绕过受限 host；不修改生产代码、不放宽断言。
- 本次仅同步测试与专属记录/quick-start/第三类交叉索引；不改 `docs/project-completion-checklist.md` 验证结果。提交后只跟踪该 SHA 自动触发的第一层工作流；第二层 API28/35 与 Room API35 不手动启动。
- 未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据，未接入漫画/视频。下一编号77。

---

# 第五类专属编号 75｜修复第一层 Run #634 暴露的 App JVM 回归失败（2026-12-31）

- 基线 main：`a9407f8f4bfe86b3fc2fd7dc6badad0c341a5af3`；第一层 Run #634（`52918914141`）已结束失败，App JVM 全量执行 1,795 项、60 项失败；integration-contract、固定 Rhino artifact 与 extension source 检查通过。失败不是编译阶段阻断。
- 根因分组复核：一部分 reader/CSS/WAP/bookmark/图片/Review/Rhino 测试仍断言旧实现源码片段；Robolectric assetDir 和 Android Typeface/ContentProcessor 环境配置不完整；WAP session 返回不可变快照，旧测试错误地强制修改；PDF bitmap 上限与 MathML mroot 实现已迁移到独立 helper/when 分支；AnalyzeUrl 测试 fake 未实现 owned response 接口；JS raw-HTML 测试通过 `Context.evaluateString` 执行脚本，违反受限 Rhino host 的测试边界。
- 本批修正：更新 reader Canvas 可访问性、点击、高亮、图片预览、原生搜索/书签/朗读、WAP 导航、PDF/MathML、Review ID、CSS 和替换规则编辑器等静态契约，使其检查当前实现；修正 WAP/PPRule assetDir 与 Robolectric SDK；修正书签元数据解码长度、双页 Review fixture 的 titleOffset、Review ID 的默认偏移；session 测试验证 immutable snapshot；JS 测试改用 Rhino Scriptable 对象构造，取消 Job wrapper 通过 `CoroutineContext.get(Job)` 返回自身；AnalyzeUrl recording client 增加 owned response。
- 生产修复：`BadcatCancellationCheckingReader` 在底层 Reader 返回数据后再次检查请求 CoroutineContext，避免取消恰好发生在最后一次 buffer read 时被漏检；`ReaderCssDocument.renderNativeRules` 要求 decoration-style/color/thickness/underline-offset 与同一 CSS rule 中的 decoration shorthand/line 配对，孤立元数据 fail closed。其余本批为测试契约/夹具校正，不改变原生阅读器交互行为。
- 已提交为 `271c0e3115b39a3fc019d80a0489731ac5dd621b`（单一原子提交）。第一层 Run #635（`52921663847`，workflow 448736911，event=push）中 integration-contract、固定 Rhino artifact 与扩展源码检查通过；App JVM 在 `:app:compileDebugUnitTestKotlin` 失败，8 条类型诊断集中于本记录新增的 Rhino Scriptable 测试 helper。具体编译修复登记于编号76；Run #635 没有执行 JUnit 测试方法。
- 未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据；未接入漫画/视频。下一编号76。

---

# 第五类专属编号 74｜第一层 JVM 测试首批语义与 CSS 回归修正（2026-12-31）

- 基线：`bba32b76a171de375ec94ac9c27c379c60157ab3`；第一层 Run #633 已完成失败，App JVM 1,795 项中 90 项失败；integration-contract 与固定 Rhino 检查通过。
- 本批只处理有明确证据的 CSS/选择菜单/WAP 会话测试契约：损坏 JSON 原先被 Gson 解析为 null 后错误生成空菜单，现回退到正式默认菜单；CSS 安全白名单补齐已经由 native 投影器支持且仅接受默认安全值的 `ruby-position`/`ruby-align`；CSS 文本装饰/阴影测试启用 Robolectric，避免 Android `Color.parseColor` 在 mock Android JAR 中造成伪失败；已处理内容的段落缩进测试改为核对当前 Activity 实际传递的 `paragraphIndentText`；HTML parser 正则合同测试改为核对当前源代码真实使用的 Kotlin raw-string 模式；`!important` 保留语义测试改为与 sanitizer 的 terminal priority contract 一致；WAP session 测试验证返回的 immutableCopy 保持不可变，拒绝修改且不污染后续读取；选中文字高亮 HTML 测试匹配真实输出的 `font-weight:700` 与 `outline`。
- 这些改动不删测试、不放宽安全边界；其余 reader 视图、书签、WAP/Rhino 与缓存图像失败仍需逐项追查，不在本批推断修复。
- 一次性提交本批源代码/测试/记录，等待单条自动第一层 CI；不手动启动第二层 API28/35 或 Room API35 工作流，不改完成清单的验证状态。
- 未访问停用服务器，未触碰原版 APK/DEX/原始数据，未接入漫画/视频。下一编号75。

---

# 第五类专属编号 73｜第一层 App JVM 全量测试首次执行与首批运行期故障修复（2026-12-31）

- 基线 main：4513bd7868a78f28479409f5f763cad54a149150；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 验证证据：第一层 Run #52915379415（run_number 632，event=push，SHA `4513bd7868a78f28479409f5f763cad54a149150`）已完成但失败。Integration-contract、固定 Rhino artifact 与 extension source 检查通过；App JVM 已执行 1,795 个测试，90 个失败。不是 Kotlin 测试源码编译失败。
- 失败分组复核：源码/资源测试路径与 Robolectric asset 目录配置有误；3 个 Typeface 用例在未模拟 Android 框架的 JVM 环境调用 `Typeface.create`；MOBI 测试未安装 `RuleBigDataHelp`；一个 session 测试错误地对明确 immutableCopy 的集合执行 clear；其余失败还包括 reader/CSS/bookmark/WAP/Rhino 等断言和运行期行为，不能整体归咎于测试环境，也不能通过删除/放宽断言掩盖。
- 首批修复：WAP 图片请求头测试改为解析 Gson JSON；资产测试指定 Robolectric main assetDir；Typeface 用例启用 Robolectric；MOBI nextUrl 用例显式安装 RuleBigDataHelp；修正模块根目录路径及 integration-contract tracker 的真实路径；Session 测试尊重 immutableCopy；图片点击状态机让非图片点击只推进全局时间戳而不翻转图片双击状态；修正 debounce、regex alternation 和 scroll viewport 测试向量。
- 本批未调整 Reader/CSS/Bookmark/WAP/Rhino 其余断言，未降低覆盖率；剩余失败必须按具体生产行为或陈旧 contract 逐项核实。下一提交合并本批代码与登记后，只触发一条第一层 CI，再按该 SHA 检查实际剩余失败。
- 第二层 API28/35 与 Room API35 工作流继续仅允许 workflow_dispatch；未手动启动。未修改 docs/project-completion-checklist.md 的验证结果；未访问停用服务器；未触碰原版 APK/DEX/原始数据；未接入漫画/视频。下一编号74。

---

# 第五类专属编号 72｜修复第一层 App JVM 单元测试源码编译阻塞（2026-12-31）

- 基线 main：ef01e063853ed6f723dc80f5bd7fed72e99af983；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 验证证据：第一层 Run #52912426758（workflow ID 448736911，event=push，SHA `ef01e063853ed6f723dc80f5bd7fed72e99af983`）中 integration-contract 与固定 Rhino artifact/extension source 检查成功；App JVM 步骤失败于 `:app:compileDebugUnitTestKotlin`。因此本次不是 JUnit 用例执行失败，App JVM 测试未开始。
- 根因与修复：
  1. `app` 模块仅配置 JUnit/Robolectric，缺少 `kotlin.test` 与本地 JVM 测试使用的 AndroidX Test core；增加 `testImplementation(kotlin("test"))` 与 `testImplementation("androidx.test:core:1.7.0")`，保留 Android instrumentation 原有依赖。
  2. WAP image request context 测试补入真实 `AnalyzeUrl` import。
  3. 修正 Legado 正文 contract 同一函数内重复声明 `chapter`。
  4. 水平拖动测试调用真实 Euclidean slop helper `LegadoPageTouchSlop`，不再调用仅负责方向映射的 `LegadoPageHorizontalDragGesture`。
  5. 将包含双引号的源码 contract 从 Kotlin `Char` 字面量改为 `String`。
  6. 对 `positionKey`/`viewportKey` 与 `$it` 源码片段使用正确转义，避免测试代码发生插值。
- 追加验证复核：第一层 Run #52914355150（run_number 631，workflow ID 448736911，event=push，SHA `3e4057a534fed2677db1fa5c2027f41c288a385f`）已完成但失败；integration-contract、固定 Rhino artifact 与 extension source 检查均通过，失败发生在 `:app:compileDebugUnitTestKotlin`，因此 App JVM 测试方法仍未执行。日志只报告 `LegadoBookContentProcessorContractTest.kt` 中局部变量错名：前一测试声明 `chapter` 却引用 `chapterForTitle`；后一测试声明 `chapterForTitle` 却引用 `chapter`，引发未解析引用。现已将前一测试统一命名为 `chapterForTitle`，后一测试统一命名为 `chapter`，不改变测试断言或生产行为。
- CI 编号说明：#630 对应 SHA `476c3d74`，#631 对应 SHA `3e4057a5`；两者均为同一个第一层工作流对连续两次 main push 的自动运行，并非同一提交重复运行，也不是两个不同工作流。#630/#631 均失败；下一次应只在本次完整修复与文档同步完成后提交一次，并按新 SHA 跟踪唯一新 run。
- 仅修复 App JVM 测试依赖/回归源码与任务登记；不改生产 PPRule/Legado/阅读器实现、不降低测试范围、不改 workflow 或总完成清单。
- 新提交命中第一层 `app/**` 自动触发路径；需按新 SHA 确认 `compileDebugUnitTestKotlin`、全量 App JVM 测试与第一层最终结论。第二层 API28/35 与 Room API35 仍仅手动触发，本轮不启动。
- 未访问停用服务器/外部网页；未触碰原版 APK/DEX/原始数据；未接入漫画/视频。

---

# 第五类专属编号 71｜修复第一层 App JVM 阶段暴露的 Kotlin 主源码编译阻塞（2026-12-31）

- 基线 main：cc4b486bdee69e491be27c74f9f2c2ef51d56330；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 验证证据：第一层 Run #52911486055（workflow ID 448736911，event=push，SHA cc4b486bdee69e491be27c74f9f2c2ef51d56330）中，:integration-contract:test、固定 Rhino artifact 校验和扩展源码完整性检查全部成功；App JVM 阶段失败于 :app:compileDebugKotlin，13 条 Kotlin 编译诊断导致 App JVM 单测未执行。逐文件与父提交 23fc803b5990c603097bb7429ef28a06de33d67b 比较，相关生产源码 blob 完全相同，证明这些编译错误在 #70 修复前已存在，并非 #70 测试夹具改动引入。
- 修复范围：
  1. SourceBookActivity 删除不可写的 TextView textClassifier 属性赋值；Markdown 展示流程不依赖该赋值。
  2. LegadoPageHtmlSpannedParser 将 ReplacementSpan 绘制基线转换为 Canvas API 要求的 Float；SVG root 先做 nullable 安全提取；CSS <pre> selector 失败时返回原始 html；块级 inset 从已计算的 styleValue 读取；HTML entity 使用 Jsoup Parser.unescapeEntities。
  3. BadcatJsRawNovelHtmlResponse 使用 Kotlin String.toCharArray 的目标数组重载复制 bounded chunk，避免调用不可见的 Java getChars。
  4. JsSourceBook.getContentOrRawResponseAwait 收窄为 internal，与其 internal ChapterContentResult 返回类型一致；唯一生产调用方 WebBook 位于同一 app module。
  5. LocalBookWebDavRecovery 使用本文件已导入的 Android Uri.encode 对 WebDAV 文件名编码，替代当前 UrlUtil 中不存在的旧 helper。
  6. PPRule JS 原始 HTML 路径把已验证的绝对响应 URL 转为 java.net.URL，匹配 HtmlFormatter.formatKeepImgAndSafeAnchors 的真实参数类型。
- 不改 PPRule 选择/提取语义、书源 ABI、HTML 安全策略、CSS 支持范围、WebDAV 请求行为或固定上游；不改 workflow/总完成清单。
- 本次生产源码命中第一层自动触发路径；下一步按新 SHA 检查 App 主源码编译、App JVM 测试和完整第一层结论。第二层 API28/35 与 Room API35 仍仅手动触发，本轮不启动。
- 未访问停用服务器/外部网页；未触碰原版 APK/DEX/原始数据；未接入漫画/视频。

---

# 第五类专属编号 70｜修复 PPRule 第一层验证暴露的取消测试夹具与未知字段断言（2026-12-31）

- 基线 main：23fc803b5990c603097bb7429ef28a06de33d67b；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证证据：第一层 Run #52910935879（workflow ID 448736911，event=push，SHA `23fc803b5990c603097bb7429ef28a06de33d67b`）已完成，`:integration-contract:test` 实际执行 1,339 项测试，10 项失败。失败集中在 9 个 PPRule 取消回归和 1 个未知 protobuf 字段深拷贝回归；固定 Rhino artifact/source 检查与 App JVM 全量测试因 integration-contract 失败而 skipped。
- 根因一：测试用 `CancellingJob : Job by delegate` 只覆盖 `isActive`，但继承的 `CoroutineContext.Element.get(Job)` 仍把查询委托给底层 Job。生产 `CoroutineContext.ensureActive()` 因此看不到测试包装 Job，取消触发器没有被调用；这属于测试夹具缺陷，不是生产取消传播失败。
- 根因二：protobuf decoder 按既定未知字段保留契约保存完整 raw wire slice（tag + length + payload），原测试却只用 payload 字节作为预期，错误地把字段头也算成数据差异。
- 修复：四组测试夹具（Catalog、PPRule Evaluator、Proto Decoder、WAP Page Parser）覆盖 `CoroutineContext.get(Job)`，确保上下文查询返回包装 Job，并将其他 Key 继续委托给底层 Job；未知字段隔离测试的预期值改为完整编码 wire field。未改生产代码、protobuf schema、取消行为或业务断言阈值。
- 只改 integration-contract 回归测试及本登记/quick-start；本次命中第一层自动触发路径。两条第二层工作流仍保持仅 `workflow_dispatch`，本轮不启动 API28/35 或 Room 验收。
- 下一步以本次新 SHA 第一层 Actions 为准；需确认 integration contract、固定 Rhino 资源检查及 App JVM 测试均实际执行。未更新总完成清单验证结果；未修改 workflow、原版 APK/DEX/原始数据；未访问停用服务器/外部网页；未接入漫画/视频。

---

# 第五类专属编号 69｜修正 PPRule 取消回归测试的 Kotlin assertTrue 参数顺序（2026-12-31）

- 基线 main：125653740230c088b31b64d7f196ad08979ef59f；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证证据：第五类第一层 Run #625（workflow ID 448736911，event=push，SHA `159194649ab0f3775caf5e18c2eb8c60b14142e4`）已完成，但在 `:integration-contract:compileTestKotlin` 失败。编译器定位 `BadcatPpRuleCatalogTest.kt:184` 与 `BadcatPpRuleProtoDecoderTest.kt:154`：两处均将 message 放在 Kotlin `kotlin.test.assertTrue` 的首参数位置，导致 String/Boolean 与断言重载不匹配；后续固定 Rhino artifact/source 检查和 App JVM 单测全部 skipped，未实际执行。
- 修复：将两处调用改为 `assertTrue(condition, message)`，分别保留 `job.checks >= 14` 与 `job.checks >= 12` 的原始断言条件和提示文本。检查 integration-contract 搜索结果，未发现其他同类 message-first `assertTrue` 调用。
- 仅修正回归测试编译错误，不改 PPRule 生产代码、取消语义、断言门槛或固定上游行为。
- 本次修改命中第一层工作流 `integration-contract/src/test/**`，通过一次原子 main 提交启动第一层验证。未改 Room 第二层匹配的生产路径；两条第二层工作流均仅手动触发，不会随本提交启动。
- 本次推送前未在本地执行 Gradle；必须以本次精确提交 SHA 的第一层 Actions 步骤和结果为准。不得将 Run #625 旧 SHA 失败当成本次修复后的结果。
- 未修改 workflow、总完成清单、原版 APK/DEX/原始数据；未访问停用服务器或外部网页；未接入漫画/视频。

---
# 第五类专属编号 68｜修复第一层验证暴露的 XPath 目录节点集合编译错误（2026-12-31）

- 基线 main：6a4fd9bad59fa4ec7a28c8aad5f0ba5a0d359459；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第五类第一层 Run #624 / Attempt 2（旧提交 SHA 68a153b7f8e8bc1bb5503e19a2d729447dd35813）已由 GitHub Runner 实际执行；`:integration-contract:compileKotlin` 失败于 `BadcatPpRuleEvaluator.kt` 的目录 XPath 节点收集处：对声明为 `ArrayList<Element>` 的可变列表使用 `+=`，Kotlin 解析为不可变 `plus` 赋值，导致 val 重赋值及 `List<Element>` / `ArrayList<Element>` 类型不匹配。后续固定 Rhino 检查与 App JVM 测试因此跳过。
- 修复：将 `elements += node.asElement()` 改为显式 `elements.add(node.asElement())`。固定上游 `AnalyzeByXPath.getElements()` 使用 `ArrayList<JXNode>.add/addAll` 累积 XPath 结果；本修复仅明确可变列表追加方式，不改变 XPath 选择、节点类型、文档顺序、取消检查或目录结果语义。
- 现有 `BadcatPpRuleEvaluatorTest.novelListPpRuleReturnsSelectedElementsInDocumentOrder` 已覆盖多节点选择及文档顺序；`novelListPpRuleReturnsEmptyForNoMatchAndFailsClosedForRegex` 覆盖空结果与不支持规则。此次未放宽断言或改变测试范围。
- 本修复命中第一层 `integration-contract/src/main/**` 路径；与本登记、quick-start 一次原子 main 提交，提交信息不含 CI skip 标记，自动触发唯一第一层验证。第二类 API 28/35 与第二层八大类验收保持手动且本轮未启动。
- 本条代码修复尚待新提交 SHA 的第一层验证；不得将旧 SHA 的失败运行当作修复后验证结果。未修改 workflow、总完成清单、原版 APK/DEX/原始数据；未访问停用服务器或外部网页；未接入漫画/视频。

---
# 第五类专属编号 67｜修正段落词典 Set 改造后遗留的过期生产 contract 断言（2026-12-31）

- 基线 main：`498608873b0de9e2f2c98275112fe82af6a43402`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 验证审查发现：#65 已将 `ContentHelp.findNewLines` 的词典参数从 `List<String>` 改为 `Set<String>`，并由 #66 延续该实现；但 `LegadoBookContentProcessorContractTest.synchronousContentFormattingChecksRequestCancellationAcrossProcessingStages` 仍保留一条要求旧 `List<String>` 签名存在的正向断言。该断言与当前生产签名矛盾，会使第一层 App JVM 测试失败，即使生产实现正确。
- 修复：将该过期断言改为 `assertFalse`，明确禁止旧 List 签名回归；保留相邻的 Set 签名正向断言和其余取消传播 contract。只修正错误测试契约，不改生产行为。
- 该测试文件命中 `.github/workflows/legado-stage1-tests.yml` 的 `app/src/test/**` push path；本次原子提交将连同本登记和 quick-start 同步推送，以自动启动唯一第一层验证。提交信息不使用 `[skip ci]`。不修改 `integration-contract/src/main/**`，不触发 Room 的重叠路径。
- 测试/Gradle 当前尚未运行；等待本次精确提交 SHA 对应的第一层 Actions 结果。不得将旧 SHA 的运行当成本次验证。第二层八大类验收不在本次授权范围。
- 未修改 workflow、总完成清单、生产代码、原版 APK/DEX/原始数据；未访问停用服务器或外部网页，不接入漫画/视频。
- 下一条第五类专属编号：68。

# 第五类专属编号 66｜段落换行位置去重与排序传播请求取消（2026-12-31）

- 基线 main：`33a757ba5f2b91efc93279a3b3337cda1801c592`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：#64/#65 已覆盖段落扫描、正则与词典查找，但 `findNewLines()` 两处仍用 `ArrayList(HashSet(insN))` 和无请求上下文的 `sort()` 对所有插入换行位置做批量去重/排序。超长章节产生大量位置时，这些内部集合遍历和排序无法及时响应请求取消。
- 修复：新增真实生产 helper `uniqueSortedPositions()`，在 HashSet 去重遍历、结果复制遍历、排序比较器及返回边界持续检查 parent Job；`findNewLines()` 的两处位置整理均接入该 helper。保留整数位置去重后升序排列的既有输出语义。
- 回归：新增升序/去重语义单测，以及在集合收集过程中确定性取消的单测；生产 contract 断言两个真实调用点均使用该 helper，且排序比较器检查请求 Job。测试源码 NOT RUN。
- 主归属：第五类小说 PPRule 正文处理；受影响依赖：第三类 Legado `ContentHelp`。不改变 WAP 搜索链、PPRule 规则选择或 Legado 正文的正常输出。
- 上游差异：固定上游直接构造 HashSet 并执行无上下文 sort；本项仅为 Badcat 已有请求 Job 增加取消传播，不改排序结果。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：67。

# 第五类专属编号 65｜段落对话识别取消传播与重复词典查找优化（2026-12-31）

- 基线 main：`c2836b53df9bda6529f9d4a7086b5ff87a555806`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：#64 已把 Job 传入段落重排并覆盖扫描循环与主要 Regex，但 `reduceLength()` 对每个段落调用 `PARAGRAPH_DIAGLOG.matches()` 时仍传普通 String；超长单段的正则匹配无法在字符扫描期间响应请求取消。另外 `makeDict()` 通过 List.contains 对重复引号词条做线性去重，`findNewLines()` 又用 List.contains 查询词典，词条多时产生重复线性扫描，扩大长章节取消延迟。
- 修复：段落对话识别 Regex 使用共享 `CancellationAwareCharSequence`，让 Matcher 每次字符访问都检查当前请求 Job；词典构建改为 HashSet 去重并以 LinkedHashSet 保留重复词条的插入顺序，`findNewLines` 使用 Set 成员查询。词典仍只收录至少出现两次的引号词条；不更改匹配规则、正文文本、分段算法或输出顺序。
- 回归：新增字符扫描中途取消的确定性单元测试；扩展生产 contract，锁定 `reduceLength` 真实 Regex 调用使用取消感知字符序列，以及词典 Set 类型/去重逻辑，排除退回 List.contains。测试源码 NOT RUN。
- 主归属：第五类小说 PPRule 正文处理；受影响依赖：第三类 Legado `ContentHelp` 正文格式化。两条小说净化链继续独立，WAP 链不变。
- 上游差异：固定上游 `ContentHelp` 使用无 Job 的 Regex.matches 与 List.contains；本项只增强 Badcat 请求取消响应和内部词典查询复杂度，不改变上游可观察的正文结果。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：66。

# 第五类专属编号 64｜段落重排算法传播请求取消（2026-12-31）

- 基线 main：`4d527cfff19ee79a4102d42241e83663c1128759`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：编号62/63已为 ContentProcessor 的阶段处理和重复标题 matcher 接入请求 Job，但固定上游 `ContentHelp.reSegment()` 的段落重排算法仍独立运行：预处理/清理正则、字典 matcher、引号/段落遍历、句末/句中标点索引、对话段落修正及换行位置计算均未检查请求取消。长章节被取消后仍可能继续占用 CPU，直到整篇重排结束才返回到外层检查。
- 修复：为 `ContentHelp.reSegment` 增加可选 parent Job，并由生产 `ContentProcessor.getContent()` 传入当前请求 Job；将 Job 贯穿 makeDict、findNewLines、reduceLength、splitQuote、forceSplit、seekIndexes、seekLast、seekIndex。所有扫描循环及算法阶段检查取消；预处理、分段、清理 Regex 和字典 Pattern matcher 均通过共享 `CancellationAwareCharSequence` 在字符访问时响应取消。无 Job 的既有调用仍走原算法；不更改正则、段落文本、随机切分策略或输出语义。
- 回归：新增预取消段落重排单元测试；生产 contract 锁定 ContentProcessor → ContentHelp 真实调用、Job 传递和内部扫描取消检查。测试源码已补，NOT RUN。
- 上游差异：固定上游 `ContentHelp.reSegment(content, chapterName)` 没有 Job 参数；本项只为 Badcat 已有请求生命周期补充取消传播，不改动固定上游正常输入输出语义。只影响 Legado 书源正文格式化，不改变独立 WAP 搜索链。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：65。

# 第五类专属编号 63｜重复标题第二次匹配传递请求取消（2026-12-31）

- 基线 main：`73931d310bdd5768da6d4015b6a429c036389c95`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：编号62已让首次重复标题 matcher 接收请求 Job，但当首次匹配未命中、并通过 `BookChapter.getDisplayTitle()` 生成替换标题后，第二次 `sameTitleLineMatcher(mContent, name, title)` 调用遗漏 parent Job。该次正则匹配因此仍使用普通 String；请求若在标题生成完成后、匹配期间取消，无法在字符访问边界及时中止，只能等匹配结束后才到达后续取消检查。
- 修复：第二次 matcher 调用同样传入 parent Job，使两条重复标题匹配路径统一使用 `CancellationAwareCharSequence`；不改变正则表达式、标题替换、匹配顺序或正文处理语义。
- 回归：扩展生产 contract 测试，要求两处 `mContent` 标题 matcher 调用均传递 parent Job，并拒绝任何遗漏参数的调用。测试源码已更新，NOT RUN。
- 上游差异：固定上游 `sameTitleLineMatcher` 不接收请求 Job；这是 Badcat 已有请求生命周期的取消增强，不改变无 Job 的上游匹配语义。仅影响 Legado 书源正文格式化，不改变独立 WAP 搜索链。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：64。

# 第五类专属编号 62｜Legado 同步正文格式化全阶段传播请求取消（2026-12-31）

- 基线 main：`713acf3612d295b889ab2eca7a5a7232366f49fb`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：编号61已把请求 Job 接入替换执行，但同步 `ContentProcessor.getContent()` 在无替换规则、仅字面替换、简繁转换异常、特殊 HTML 处理、重新分段及段落构建等路径仍可能在请求取消后继续执行或返回成功；简繁转换的通用 `catch (Exception)` 还会吞掉 CancellationException。章节标题生成和重复标题 matcher 同样缺少完整的请求检查点。
- 修复：ContentProcessor 入口、阶段边界、规则循环、HTML 占位恢复、标题追加和返回前检查 parent Job；简繁转换显式重抛取消。标题匹配、特殊 HTML 正则、逐行清理与段落生成使用 cancellation-aware CharSequence，在字符/行遍历边界检查 Job；段落长度统计也改为可取消循环。BookChapter.getDisplayTitle 在转换、规则循环和返回边界检查 Job；JS timeout 剩余预算计算和标题/正文超时 catch 在持久化禁用规则前均先检查父 Job，避免取消与超时竞态时错误禁用规则。
- 回归：新增预取消的标题 matcher/段落处理单元测试；生产 contract 锁定阶段检查、可取消字符序列、简繁转换取消分支和段落调用链。测试源码已补，NOT RUN。
- 上游差异：固定上游的同步格式化仍无请求 Job 参数且保留吞取消行为；本项仅在 Badcat 生产桥接已有可选 Job 时启用取消感知，不改变无 Job 的原有 Legado 同步调用语义、段落输出、ReplaceRule 顺序/作用域或 WAP 独立链。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：63。


# 第五类专属编号 61｜Legado 章节标题与正文 ReplaceRule 取消信号向上游传播（2026-12-31）

- 基线 main：`5f49eb531073c575ba244ba67bef93a3c7b4d3d5`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游在 `ContentProcessor.getContent()` 正文替换循环中吞掉 `CancellationException`；项目的 `BookChapter.getDisplayTitle()` 也在标题 ReplaceRule 超时/取消处理分支中直接返回旧标题。另有 ContentProcessor 去重标题的通用异常捕获会吞掉其内部传播的取消。
- 修复：正文替换分支原样重抛取消；标题 ReplaceRule 不再将取消降级为旧标题；去重标题的通用异常捕获前增加显式取消重抛。同步兼容替换 API 增加可选 parent Job，并由原生阅读器生产调用链传入当前请求 Job，使同步 runBlocking 桥接中的 Rhino suspend evaluator 与 deadline-aware regex 字符访问均能响应父请求取消；规则循环和 regex 字符访问边界检查当前 Job。取消不会禁用规则、污染章节正文或继续后续规则；Regex/JS 超时仍由独立分支禁用规则并保留最后一次成功正文。
- 回归：新增取消异常对象身份单元测试、同步桥接 JS 父 Job 取消测试、灾难性 regex 匹配期间父 Job 取消测试，并在生产 contract 中锁定原生阅读器请求 Job 传递。测试源码已补，未运行。
- 上游差异：固定上游仍保留原有吞取消行为；本项为应用请求生命周期补齐结构化取消，不改变正常替换结果、规则排序/作用域、JS helper、缓存 token 或 WAP 独立链。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器或外部网页，未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：62。


# 第五类专属编号 60｜原版 PC/WAP URL 转换与 Referer 字段调用点审计（2026-12-31）

- 证据输入：只读 Library 文件 `com.hhm.verticalsearch.zip`，SHA-256 `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`；本地只读解包，覆盖 classes.dex 至 classes6.dex 六份业务 DEX（classes7.dex 仅为空兼容类）。
- 方法级结果：`TransEngine.trans2PcList(String)` 读取 Host 的 `WAP2PC` 规则，并出现 Pattern/Matcher/find/group/replaceFirst 调用；六份业务 DEX 中唯一直接调用点位于 `com.search.verticalsearch.search.b.d.f.f(String)`。该包装方法被同类合成 lambda 引用。它不是 `TransEngine.transList/transContent` 小说目录/正文解析器的调用步骤。
- `TransEngine.trans2WapContent(String)` 读取 `PC2WAP` 规则并委托独立 helper；在六份业务 DEX 的静态 invoke 扫描中未发现直接调用点。另有 `PC2WAP` getter 调用出现在 `transComicList/transComicContent`，不得据此把转换接入小说链。
- `PPConfigItem.getIsNotUseReferer()` 的非生成类调用点只在 `com.reader.reader.control.j$1.getRules()` 的规则加载/Host 集合构建流程；未发现它被 `TransEngine.transList/transContent` 小说调用链直接消费。原版 `trans.proto` 的 1,425 条小说 dataType=0 记录中，该字段全部为 false。
- 结论：字段号与原始值继续解码、保留；当前没有证据支持在 Badcat 网页小说详情/目录/正文链或 Legado raw-HTML PPRule 链中执行 PC/WAP URL 改写，亦没有小说 Host 需要通过该字段关闭 Referer。两条小说链继续使用各自已验证的最终响应 URL 与请求上下文；不新增 URL 改写、不改变 Referer、不推断漫画/搜索 UI 之外的行为。
- 本条为只读 DEX 调用点审计与范围确认，不新增生产代码或回归源码；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：61。

---

# 第五类专属编号 59｜按原版小说静态 pageRule 语义关闭 WAP Canvas 阅读链兼容性阻塞（2026-12-31）

- 基线：本次从 main 读取；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核范围：WAP 搜索目标 Host 上下文、详情/目录 PPRule、章节 allowlist、章节原生请求、最终响应 Host 选择、静态 contentRule、ChapterContent 解析、图片请求上下文、Canvas 投影、相邻目录章节导航、链接点击与文档 fragment 定位。
- 证据结论：原版 1.5.0.5 小说 `TransEngine.transList/transContent` 只消费当前响应的静态 `pageRule`；小说调用点没有执行 `nextPageRule`、`pageJs` 或 `pageJsForSingleHtml` 的证据。后两类 JS 字段的已恢复消费者属于漫画链。因而 WAP 小说链的多响应分页不是已证实的原版兼容能力，不能继续作为原版阅读链的必需闭合条件，也不能猜测分页 URL 或脚本语义。
- 当前实现与证据一致：WAP 小说入口使用单响应静态规则；下一章仅请求已净化 TOC 中的精确相邻 URL；正文链接/fragment 由 Canvas 原生交互处理；跨 Host 图片请求使用目标资源自身的请求上下文。Legado 书源路径仍独立执行其自身请求/JS 生命周期。
- 状态修正：第五类编号17此前“仍未闭合”的唯一保留项——原版小说 TOC/正文多页抓取——改列为**非原版兼容范围的未来扩展**；不阻塞已恢复的原版静态小说链。漫画/视频仍不接入本轮。
- 本条为证据驱动的范围/状态纠偏，不新增生产代码，不代表真实站点 fixture、设备或完整验收已通过。相关回归源码仍 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收。
- 未访问停用服务器或外部网站；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：60。

---

# 第五类专属编号 58｜ReplaceRule 正则超时后保留章节正文（2026-12-31）

- 基线 main：`dc9fcf00bee6b22f5ea6ae1f575ae205add1f008`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：Legado `ContentProcessor` 的正则/JS 替换超时分支在禁用规则后，将 `规则名 + 异常堆栈` 写入 `mContent`。这会把章节正文污染为错误文本；后续规则和 Canvas 只能接收到被污染内容。固定上游同样存在此行为，但不应把该缺陷作为兼容目标继承。
- 修复：超时仍禁用当前规则并持久化禁用状态；保留进入当前规则前最后一次成功处理的正文，记录错误日志而不将异常信息写入章节文本；后续规则继续按既定顺序处理。普通非超时错误及其他替换顺序不变。
- 回归源码：新增超时恢复 helper 单元测试，断言章节正文原样保留且禁用回调只执行一次；新增生产 contract 测试，锁定 ContentProcessor 超时分支实际调用 helper、持久化禁用规则且不把规则名/堆栈写入正文。测试源码已补，NOT RUN。
- 主归属：第五类 PPRule 的正文交接安全；受影响依赖：第三类 Legado ContentProcessor/ReplaceRule。此修复不改变 PPRule 规则模型、Host 匹配、WAP 与 Legado 双路径边界。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/构建/APK/设备验收；未修改 workflow；未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：59。

---

# 第五类专属编号 57｜拒绝 PPRule Host 的多重尾随点与空标签（2026-12-31）

- 基线 main：`da1fa34938382f2320da3ca4329a445e75ee0368`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：离线目录 `normalizeHost()` 对 Host 使用 `trimEnd('.')`，会把 `reader.example..` 及其他连续尾随点折叠为合法 `reader.example`，也可能让目录中的畸形 Host 进入索引。JS typed URL 解析使用 IDNA STD3，已拒绝相同畸形 Host，造成目录选择与 typed envelope 的边界不一致。
- 修复：目录规范化仅移除一个可选 DNS 根点；移除后若仍以点结尾则拒绝，内部空标签继续由 IDNA STD3 拒绝。随后复核发现 JS typed 最终 URL 校验仍使用 `trimEnd('.')`，现同步改为仅移除一个可选根点，并在移除后仍有尾点时拒绝。IPv6 literal 分支不受影响。单个根点仍保留为合法等价 Host。
- 新增回归源码：目录接受单根点 Host；目录查询拒绝多重尾点和内部空标签；畸形目录条目不进入可匹配索引；JS typed 单章及批量 URL 均对多重尾点/内部空标签 fail closed。
- 测试源码已补，NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收。未修改 workflow；未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：58。

---

# 第五类专属登记簿：PPRule

专属编号从 1 开始。归类依据是任务主要交付目标为原版 PPRule 数据结构、规则解析、漫画规则执行、规则管理及其兼容性。

## 已分类记录

已建立并核对第五类专属编号 1–66；当前主线状态以各编号记录及最新 main 为准。

## 待恢复/核对

其余全局登记记录尚待恢复原始正文；PPRule 不与通用 Legado AnalyzeRule 混为一类。

# 第五类专属编号 1｜坏坏猫 PPRule 与 Legado 双路径融合实施路线（路线登记，未计实现完成）

- 日期：2026-12-29；基线 main：`bab415acc4bddfae09ed057d31d556a3b904648a`。
- 主归属：第五类 PPRule。受影响依赖类：第三类 Legado 运行时（提供书源请求、JS 生命周期、详情/目录/正文数据）；第一类 Badcat UI（提供网页搜索入口、点击和页面路由）；第二类阅读器（只消费净化后的章节结构并由 Canvas 呈现）；第四类 AdBlock/AdMark 不参与本路线。
- 本记录只确定路线、依赖顺序、边界和验收门禁；不是代码迁移完成声明，也不代表测试、构建或设备验证已执行。

## 一、必须保持的双路径架构

### A. 网页搜索路径（Badcat 原版网页入口）

1. 用户在应用内网页搜索页使用百度、360、搜狗、神马等搜索入口；WAP 搜索结果净化脚本负责识别、聚合和展示搜索结果。
2. 用户点击小说结果后，沿原网页导航进入目标 Host；不要求用户预先输入 URL、创建书源或手工配置规则。
3. 在详情、目录和章节页面进入各自处理阶段时，以实际页面 URL 的 Host 查找本地 Badcat PPRule 配置，使用 PPRule/TransEngine 对应的页面规则提取字段、目录或正文。
4. 将结构化章节正文交给现有 Canvas 原生阅读链；保留段落边界、图片锚点、链接和 UTF-16 source offset 映射。
5. WAP 搜索脚本与 PPRule 是两个连续但独立的阶段：前者负责搜索结果识别/聚合，后者负责 Host 对应的页面/目录/正文规则。不得把 WAP bundle 当作正文净化器。

### B. Legado 书源路径（Legado 原生引擎入口）

1. 用户通过现有 Legado 书源搜索、打开详情、目录和章节；由 Legado 负责请求、普通/JS 书源执行、登录态、详情/目录/正文解析。
2. 仅在取得对应阶段的原始 HTML/页面文档且 Host 命中 Badcat PPRule 时，才调用 Badcat PPRule 对应规则。必须先确认原始响应在 pinned Legado 链路中的实际可用位置；不能把已经由 Legado 解析成纯文本的正文伪装成 HTML 再执行 XPath。
3. 若 Legado 书源自身规则已经直接产出正文文本，保持其既有解析结果；只对确实有原始 HTML 且语义匹配的阶段应用 PPRule。不得为了强行融合而重复抓取、重复提取或二次净化。
4. PPRule 阶段结束后，再由既有 Legado ReplaceRule 执行其标题/正文替换；随后交给 Canvas。Badcat PPRule 与 Legado ReplaceRule 保持独立数据模型、独立执行器、独立开关和独立错误状态。

两条路径可共用：PPRule 规则数据仓库、版本/来源标识、Host 归一化与匹配服务、规则解析基础设施、执行预算/诊断模型和 fixture 验收工具；不得共用一个解析器，也不得把两类规则合并成一个执行器。

## 二、实施顺序与交付物

### 阶段 0：规则资产与原版语义闭合

- 以原版 APK 内置 `assets/trans.proto` 为本地离线基线；不依赖已停用服务器，不把服务端更新视为启动条件。
- 完成 PPResponse、PPConfigItem、PPRule 字段号/类型/默认值、未知字段保留、版本字段和 dataType 枚举的证据表；规则资产必须可追溯版本和来源。
- 恢复 TransEngine 的 Host 匹配、PC/WAP URL 转换、Referer 标记、规则类型分派、目录顺序及正文提取语义。没有方法级证据的语义标记为未恢复，不猜测。
- 将小说、漫画、视频分派保持为明确的独立处理分支；不得把视频规则套到小说章节或把漫画图片规则当作正文文本规则。

### 阶段 1：PPRule 本地仓库与 Host 选择

- 解码原版内置规则，保存完整原始 wire 数据和未知字段；不得因模型尚不认识某字段而丢弃。
- 建立 Host 归一化/匹配与规则选择服务，明确精确 Host、子域名、端口、国际化域名和异常 URL 的策略；只有从原版代码或受控 fixture 证实的匹配行为才能作为兼容语义。
- 明确规则版本、规则来源、启用/禁用、诊断和回滚；本地资产为离线可用基线。不得把 Legado BookSource 或 ReplaceRule JSON 当作 PPRule 存储格式。

### 阶段 2：小说详情、目录、正文核心执行器

- 按原版语义实现 `bookNameRule`、`authorRule`、`listRule`、`contentRule`，支持已验证的 XPath 与 RE 两种 ruleType。
- 正文提取必须保留原版递归文本节点与 `<br>`/`<p>` 换行语义；当前简单 `element.text()` 只能作为已知基础子集，不能宣称等价 TransUtils。
- 目录提取保留 href、标题、URL 规范化、去重和已验证的章节顺序/反转行为；不可擅自推断未恢复的 next-page 行为。
- URL 转换、`isNotUseReferer` 与 `chapterIsReverse` 按原版调用链分阶段接入；不适用的字段必须保留但不执行。

### 阶段 3：漫画与视频规则分支

- 漫画：验证页面列表、分页、图片 URL 提取、data-original/src 优先级、相对 URL 解析和图片资源交付；与小说正文段落链分开。
- 视频：验证 path/episode 分组、链接与标题提取、顺序及播放器交付；现有两阶段提取 helper 不等于原版完整播放器语义。
- 只有对应分支的输入、输出和真实 fixture 验收通过后，才开放该 dataType；未支持类型明确 fail closed，不误用小说规则。

### 阶段 4：JavaScript 与分页语义

- `pageJs`、`pageJsForSingleHtml` 和 `nextPageRule` 当前仍属于未闭合语义。先恢复原版调用点、参数、返回值、执行时机、单页/多页行为及错误处理。
- 任意规则 JS 不得直接在应用主 Rhino 环境或带宿主权限的 Legado JS 上下文中执行。必须先建立独立、能力受限、可取消、有执行时间/内存/结果大小预算的执行边界，并验证无文件、网络、反射或任意宿主逃逸能力。
- 在原版语义和安全边界未闭合前，字段只保留/显示为未支持；不得伪造空结果或静默跳过后宣称兼容。

### 阶段 5：两条生产链路接入

- 网页搜索路径：确认 WAP 搜索脚本的原生回调与网页导航入口；在点击进入目标页面后的详情/目录/正文阶段按 Host 选取 PPRule。WAP 搜索 bundle 只承担搜索结果识别和聚合。
- Legado 路径：沿 pinned `WebBook.getContentAwait`、普通源 `BookContent`、JS 源 `JsSourceBook` 和 `BookHelp` 实际调用链定位原始 HTML 可用边界；必要时增加窄接口返回“原始响应 + 请求 URL + 请求上下文”，不能绕过 Legado 的请求、登录、Cookie、JS 生命周期和缓存 token。
- 生产接入必须覆盖搜索→详情→目录→正文的真实调用点，不能只新增 helper、测试夹具或 contract interface。
- 不得恢复旧正文 WebView renderer/fallback；不依赖远程规则服务器；不要求用户手工输入 URL。手动 URL 仅可作为高级调试工具。

### 阶段 6：Canvas 结构映射与净化顺序

- 明确数据阶段：HTML/DOM 页面提取 → PPRule 页面/目录/正文处理 → Legado ReplaceRule（仅 Legado 路径）→ 章节结构化结果 → Canvas。
- 禁止同一 PPRule 或同一文本替换规则在两个阶段重复执行；为每次处理保留规则身份、版本、输入阶段和执行轨迹。
- 净化前后保留段落、图片锚点、链接和 UTF-16 坐标契约；若规则删除/改写文本，必须产生可验证的 source-map/anchor 迁移结果。映射不完整时宁可不发布错误锚点，也不能猜位置。
- 失败、超时、无规则、Host 不匹配或不支持字段时，保留原始有效内容或返回明确的 typed failure；不得将异常堆栈、规则名称或诊断信息写入小说正文。

### 阶段 7：自动发现、人工纠错与安全验证

- 对没有可用 PPRule 的网页 Host，可在真实详情/目录/章节 HTML 上运行静态候选识别，生成待审核 XPath/RE 候选；不要求用户先输入 URL。
- 可借鉴 Inkwell 的真实页面探测、候选置信度、用户点选目录项/正文片段纠错和 dry-run 试抓，但不直接复制 CSS selector，也不把候选自动覆盖已验证规则。
- 规则启用前必须用真实页面 fixture 试跑详情、多个目录项、至少一章正文；检查标题/作者、章节数量与顺序、正文长度/段落、广告误删、图片/链接和 source map；支持差异预览、版本回滚。
- 对正则/ XPath/JS 设置独立执行预算、取消和失败隔离；超时不得污染正文或阻断后续章节。

## 三、固定边界与禁止事项

1. 不访问已停用服务器；不把远程规则同步作为本地可用前提。
2. 原版 APK、DEX 和原始本地数据只读；不覆盖、不重签、不迁移破坏。
3. 不恢复旧正文 WebView renderer/fallback；章节阅读始终走现有 Canvas 原生阅读器。
4. 不合并 PPRule、Legado ReplaceRule、WAP 搜索净化、AdBlock、AdMark 五种不同职责。
5. 不要求用户输入 URL 作为正常入口；以用户实际点击/打开的页面 Host 自动选择规则。
6. 不推断未恢复的 JS、分页、Referer、URL 转换或播放器语义；未验证功能 fail closed。
7. 不以 contract test/helper 存在代表生产接入完成；必须追踪并接入真实调用链。
8. 不为净化牺牲段落、图片、链接、UTF-16 source map 或章节缓存一致性。

## 四、当前源码基线与已知缺口

- 当前 main：`bab415acc4bddfae09ed057d31d556a3b904648a`。
- 已有：`BadcatPpRuleProtoDecoder` 的有界 Protobuf 子集解码与未知字段保留；`BadcatPpRuleEvaluator` 的 RE/XPath 基础选择、scalar、漫画图片/视频链接辅助提取及章节反转 helper。
- 未证明：上述 evaluator 在生产详情/目录/正文链路存在调用点；不能把测试调用当作生产接入。
- 已知语义缺口：TransUtils 正文递归文本节点/换行提取、完整 Host 选择、dataType 分派、URL 转换与 Referer、`pageJs`/`pageJsForSingleHtml`、`nextPageRule`。
- Legado 生产链已由第三类记录 499 等任务接入 pinned WebBook 单章/批量内容与 BookHelp 持久化；PPRule 不能绕过这条链或擅自接管其缓存。
- 当前 `LegadoBookContentProcessor` 接收的是 Legado 返回的章节内容并交给 `ContentProcessor`；必须先确认原始 HTML 在 pinned WebBook/普通源/JS 源哪一层可用，不能把 PPRule XPath 放在纯文本后处理阶段。
- `ContentProcessor` 正则超时分支存在将规则名和异常堆栈写入 `mContent` 的可复核缺陷；该修复属于第三类 Legado ReplaceRule 主责，不计入第五类 PPRule 完成项，应独立登记和修复。

## 五、验收门禁与状态

- 当前状态：路线已登记；生产实现未开始/未闭合；本记录不声明任何 PPRule 生产功能已完成。
- 第一层验证：待相关代码实现和回归源码闭合后，按项目总清单及独立授权执行；不得自行启动 CI。
- 完整验收：在第一层类别全部完成后，再按总清单执行真实网页/书源 fixture、规则版本/未知字段 round-trip、小说/漫画/视频分支、Host 匹配、JS 沙箱、Canvas source-map、API28/API35 WebView/RuleAnalyzer 与 APK 检查。
- 本次只读核对 GitHub 必读文件、登记簿和源码并登记路线；未修改生产代码、未运行测试/构建/CI、未构建 APK、未访问服务器、未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：2。

# 第五类专属编号 2｜Legado 原始 HTML 接入边界复核与规则资产阻塞定位

- 日期：2026-12-29；审查基线 main：`b5da2f6cad9481a2f92f3266f5c98e40a01ac92a`。
- 主归属：第五类 PPRule；第三类 Legado 运行时提供请求与原始响应生命周期；第二类 Canvas 只消费最终结构化章节。本记录是实现前调用链审查与阻塞定位，不计为生产功能完成。

## 一、已复核的真实生产调用链

### 普通 Legado 书源

- `LegadoBookContentProcessor.loadNativeSingleChapter()` 从 Room 读取 Book/BookChapter、还原完整 BookSource JSON 并校验身份，然后调用 `WebBook.getContentAwait(..., needSave=true)`。
- `WebBook.getContentAwait()` 先获取 BookHelp save token 并读取缓存；普通源分支通过 `AnalyzeUrl.getStrResponseAwait()` 获得 `StrResponse`，其中 `res.url` 与 `res.body` 仍是响应 URL 和原始响应 HTML；之后把 body 传给 `BookContent.analyzeContent(...)`。
- `BookContent.analyzeContent()` 在 `AnalyzeRule.setContent(body, baseUrl)` 后执行 Legado `ContentRule.content`、分页规则和 HtmlFormatter。故普通源存在明确的原始 HTML 窄接入点：在已完成请求、重定向与登录检查后、Legado 正文规则解析前，才能安全评估是否按 Host 应用 PPRule。
- 此处仍需解决 PPRule 与书源 `ContentRule.content` 的优先/组合策略，以及多页正文每页分别处理、图片/链接锚点和 source-map 映射；当前不能直接替换 Legado 内容规则或只对最终纯文本运行 XPath。

### Legado JS 书源

- `WebBook.getContentAwait()` 将 JS 源分派到 `JsSourceBook.getContentAwait()`。
- `JsSourceBook.getContentAwait()` 调用 JS 源 `getContent` 并接收字符串；此边界没有保证该字符串是原始 HTML，也没有可普遍恢复的响应 URL/请求上下文。
- 因此 JS 源默认不接入 XPath PPRule。只有未来 JS 源宿主明确提供类型化原始响应载荷（HTML、最终 URL、请求上下文、来源阶段）时，才可按 Host 评估；不得把纯文本重新包装成 HTML，不得为 PPRule 重复请求，也不得绕过 JS 生命周期、登录、Cookie 或缓存 token。

## 二、当前仓库资产与执行器现状

- 当前 main 为 `b5da2f6cad9481a2f92f3266f5c98e40a01ac92a`。
- 递归检查当前仓库 Git tree：`app/src/main/assets` 中未发现 `trans.proto`；现有命中只有规则证据文档、bounded decoder/evaluator 与 contract tests。原版 APK 的 802,268-byte `assets/trans.proto` 是调查记录中的证据，不等于它已被提交到新项目。
- `BadcatPpRuleProtoDecoder` 已有有界 wire 解码和未知字段保留；`BadcatPpRuleEvaluator` 已有 RE/XPath 标量/元素选择及漫画/视频辅助提取，但未见生产调用点。
- 现有 XPath scalar 对普通元素使用 `element.text()`；这不等价于原版 TransUtils 的递归 TextNode 提取与 `<br>/<p>` 换行语义。当前不能将该 scalar helper 直接当作小说正文生产提取器。
- `ContentProcessor` 的正则超时异常污染正文问题仍归第三类 ReplaceRule 主责，不在本第五类任务中修复或重复计数。

## 三、阻塞与下一步执行顺序

1. 找回并校验原版只读 `trans.proto` 字节资产（或从原版 APK 重新提取后，以来源、长度、摘要和解码统计记录可追溯证据）；在资产缺失前不创建空规则库、不伪造默认 Host 规则。
2. 完成规则仓库和 Host 选择策略；保留原始 wire bytes/unknown fields，规则版本和启停/回滚必须有明确所有者。
3. 实现与 scalar 分离的小说正文提取器，按已恢复的 TransUtils 递归文本节点和段落换行语义工作；为图片/链接保留结构节点与 UTF-16 source-map 契约，不能只返回丢失结构的纯字符串。
4. 先为普通 Legado 源设计窄的原始响应 hook，按 Host 命中后在 Legado ContentRule 解析前执行；无规则或不支持规则时原样走 Legado 既有路径。JS 源保持 fail-closed，直到其宿主提供真实原始响应载荷。
5. 再接 Badcat 网页搜索路径：先查明当前应用是否仍有可用的原版网页搜索入口/导航生命周期；WAP 搜索 bundle 与 PPRule 页面处理分阶段接线，不借用第四类 AdBlock/AdMark adapter。
6. 对每条真实生产路径补受控 HTML fixture 和 source-map 回归；验证/构建/CI 仍按总清单及单独授权执行。

## 四、本次结论与状态

- 已找到普通 Legado 源原始 HTML 的真实调用边界；已确认 JS 源没有可假定为 HTML 的返回契约。
- 当前仓库缺少原版 `trans.proto` 文件，且尚无 PPRule evaluator 生产调用点；故本轮没有将 XPath 接入纯文本处理器，也没有生成空规则仓库或错误的默认规则。
- 本轮未修改生产代码、未运行测试/构建/CI、未构建 APK、未访问服务器、未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：3。

# 第五类专属编号 3｜补齐离线 PPRule Host 目录与小说正文文本提取基础

- 日期：2026-12-29；基线 main：`92e8201c41ea49cc57c4c616aa8820287246cc46`。
- 主归属：第五类 PPRule；第三类仍负责请求/响应与 Legado 生命周期；第二类只消费最终章节结构。
- 新增 `BadcatPpRuleCatalog`：从完整 PPResponse 字节解码离线快照，保留原始 wire bytes 的防御性副本；暴露版本与规则项；按 HTTP(S) Host 精确选择，不推断通配符/父域继承；非法 URL、重复 Host 记录 fail closed。端口、路径与协议不参与 Host 比对；IDN 域名转 ASCII。
- 扩展 `BadcatPpRuleEvaluator.extractContentText`：单独提供小说正文 XPath 提取路径；递归读取 TextNode.wholeText，保留文本空白；只对已证实的 `<br>` 与 `<p>` 建立换行边界；不将简单 `element.text()` 当作 TransUtils 等价实现。RE 内容规则暂不开放此提取方法。
- 新增回归源码覆盖：嵌套文本节点/段落换行、RE fail-closed、Host 大小写/端口/IDN/精确子域边界、重复 Host 歧义、原始 wire bytes 防篡改。
- 严格边界：本次只补齐可独立验证的目录/提取能力，不代表 PPRule 规则资产已恢复，也没有生产调用点接入。当前 Library 中可用的 DEX ZIP 仅含 7 个 DEX；未找到原始 APK 文件或 `assets/trans.proto` 字节文件。故尚不能创建真实离线规则目录，也不能启用任何 Host 的 PPRule。
- 普通 Legado 源的原始 HTML hook 尚未改动；JS 源与网页搜索路径仍保持各自未接入状态。未恢复 WAP 搜索 bundle、未恢复 `pageJs`/`nextPageRule` 语义、不触碰第四类 adapter、不恢复旧正文 WebView。
- 验证状态：已补回归源码；未运行 Gradle/JUnit/Instrumentation、API28/API35、第一层 CI 或 APK 构建。未修改 workflow、未触发/取消 CI、未访问服务器、未修改原版 APK/DEX/原始数据。
- 下一条第五类专属编号：4。

# 第五类专属编号 4｜恢复并核验原版 trans.proto 资产，纠正 PC/WAP wire 字段映射

- 日期：2026-12-29；基线 main：`a60c11eee159e15789b7cf28c1b4fc450de83d90`。
- 纠正编号 3 的资产搜索结论：此前只检查到 DEX ZIP 的 7 个 DEX，未完成 Library 全分页；本次完整分页检索后找回原版 APK `坏坏猫_1.5.0.5(2).apk`。只读核验 SHA-256：`a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`，大小 24,608,277 bytes，ZIP 3,177 entries，CRC 检查通过。伴随 DEX ZIP SHA-256：`f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`。
- 从原版 APK 提取 `assets/trans.proto`，大小 802,268 bytes，SHA-256：`670345711e927030cdad0d98082f73d17778fc6e40a708e74159abc5ca79ed3e`。原 APK/DEX 未修改。
- 用原始 protobuf wire 数据核验：PPResponse 有 1,583 个 PPConfigItem，dataType 值分布 0=1,425、1=83、2=75；Host 共 1,583 个且无空值/重复。小说(0)规则统计：listRule 1,425 条 XPath；contentRule 1,425 条 XPath；bookNameRule 1,378 条（1,372 XPath、6 默认 RE）；authorRule 1,332 条（917 XPath、415 默认 RE）；listRule 的 chapterIsReverse=true 为 7 条；PC2WAP 1,346 条、WAP2PC 1,382 条；小说 isNotUseReferer 无启用项。缺省 ruleType 按原型默认值 0（RE）统计，不能误算成 XPath。
- 从 companion DEX 的 `sens.Pp.PPConfigItem` generated field constants 直接确认：`PC2WAP_RULE_FIELD_NUMBER=4`、`WAP2PC_RULE_FIELD_NUMBER=5`。修正 `BadcatPpRuleProtoDecoder` 之前将 field 4/5 对调的映射，并同步 decoder fixture；这会影响 PC/WAP 地址转换语义，必须先修正再继续实现 URL 转换。
- 已确认 RuleType 常量：RE=0、XPATH=1；PPResponse/PPRule 的字段号与现有 decoder 其余字段一致。当前仍未恢复 TransEngine 的实际 URL 转换调用方向/触发条件，不能仅凭字段名自动转换 URL。
- 状态边界：`BadcatPpRuleCatalog` 与小说 XPath 文本提取能力已写入主线；本次恢复的 `trans.proto` 已在当前工作环境提取并校验，但尚未作为项目 asset 提交到 GitHub，因此应用运行时尚不能加载这 1,583 条真实规则。下一步先将该资产纳入项目可复现的离线资源，再接规则目录加载与 Host 路由；生产调用链仍未接入。
- 验证：本轮只读 APK ZIP CRC、SHA-256、protobuf wire 统计及 DEX generated constants 静态核验；未运行 Gradle/JUnit/Instrumentation、API28/API35、第一层 CI 或 APK 构建。未修改 workflow、未触发/取消 CI、未访问服务器、未修改原始 APK/DEX/原始数据。
- 下一条第五类专属编号：5。

# 第五类专属编号 5｜建立有界 Brotli 离线规则资产解码入口

- 日期：2026-12-29；基线 main：bead30347cd97660d44b72b5e34936e52ef9e89d。
- 主归属：第五类 PPRule；第三类 Legado 运行时仅在后续生产接入阶段提供原始响应生命周期；第二类 Canvas 不参与规则资产解码。
- 新增 BadcatPpRuleAssetDecoder：压缩输入上限 256 KiB，Brotli 解压输出上限 8 MiB；解压后对完整原始 Protobuf 字节执行固定 SHA-256 校验（670345711e927030cdad0d98082f73d17778fc6e40a708e74159abc5ca79ed3e），校验成功后才允许交给 BadcatPpRuleCatalog.decode。失败返回 typed failure，不产生空规则目录、不执行规则 JS。
- 新增回归源码覆盖 Brotli 空流、摘要不匹配、非法摘要、解压输出超限（小体积扩张流）和压缩输入超限。
- 明确阻塞：原版 trans.proto 与 trans.proto.br 已在当前工作容器中存在并核验，但 GitHub 连接没有接受本地路径的二进制上传能力；本轮未将 69,736-byte Brotli 文件入库。因此 Android AssetManager 尚无可读取资源，Catalog 尚未获得真实 1,583 项规则。不得把解码入口误报为资产已入库或生产可用。
- 验证状态：新增测试源码未运行；未运行 Gradle/JUnit/Instrumentation、API28/API35、APK 构建或 CI；未修改 workflow、未访问服务器、未修改原始 APK/DEX/数据。
- 下一步：可靠提交 app/src/main/assets/trans.proto.br（或等价受校验资源）后，接 Android AssetManager 加载，再进入 Host 路由与真实页面链路；JS 源仍须 fail closed，普通 Legado 源只能在原始 HTML 请求阶段评估 PPRule。
- 下一条第五类专属编号：6。
# 第五类专属编号 6｜修正离线 Brotli 解码边界细节

- 日期：2026-12-29；基线 main：d54f5e70f911ddd9a47ffd0a0d7715fbb1b37903。
- SHA-256 十六进制输出显式按无符号字节格式化；修正扩张测试注释（测试数据为 ASCII '0'，不是零值字节）；解码器负责关闭传入压缩资源流。
- 回归源码已同步；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行。

# 第五类专属编号 7｜纳入原版离线规则资产并接入 Android AssetManager

- 日期：2026-12-29；基线 main：f6df2ce9d04853074f2ac0306ac6260803f8a435。
- 将原版 APK 提取并核验的 Brotli 资产加入 app/src/main/assets/pprule/trans.proto.br。传输文件为 92,984 字符 Base64，解码后 69,736 bytes，SHA-256 501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd。
- 新增 BadcatPpRuleCatalogStore，通过 Android AssetManager 打开固定资源路径，调用有界 Brotli 解码与原版 trans.proto SHA-256 校验；成功后缓存不可变 Catalog。应用启动 IO 初始化路径加载并记录 typed failure，不影响既有 Legado runtime/自动任务启动。
- 新增 Robolectric 回归源码，验证真实 packaged asset 解码后版本为 1、Host 数为 1,583，并验证进程缓存快照身份。
- 本条只闭合资源入库与 Android AssetManager 目录加载；网页搜索/详情/目录/正文 PPRule Host 路由、Legado 普通源 raw HTML hook、JS typed raw-response 契约、Canvas 链接锚点与 UTF-16 source-map 仍未闭合。未运行测试/构建/CI/APK；不修改 workflow、不访问服务器、不操作原版 APK/DEX/数据。
- 下一条第五类专属编号：8。

# 第五类专属编号 8｜普通 Legado 正文原始 HTML 阶段接入 Host PPRule

- 日期：2026-12-29；基线 main：5704d20cf32b9a0f6e1d98df485d8de1e8e1aab4。
- 扩展 BadcatPpRuleEvaluator.extractContentHtml：只接受已恢复的 XPath 内容规则，复用 pinned XPath 节点选择并返回首个匹配节点的 HTML fragment，使下游既有 HtmlFormatter 与图片锚点 parser 可以消费真实结构；不把 element.text() 或纯文本伪装成 HTML。
- 修改 pinned app BookContent 私有 analyzeContent 页处理：每个普通源响应页在 Legado ContentRule.content 之前，以最终 redirectUrl Host 选择本地 Catalog，仅小说 dataType=0 且 contentRule XPath 实际命中时使用 PPRule。无规则/Host 不匹配/不支持/解析失败/无命中/空内容均保持原 Legado selector 路径。
- 为避免当前 Canvas 缺少 link-anchor model 时丢失链接，对含 a/area、表单控件、媒体/嵌入元素或 onclick 的 PPRule fragment fail closed，回到既有 Legado selector。排除音视频、在线文本、卷目录及 bookUrl/tocHtml 特殊入口。JS 源不接入、不重复请求、不改变 WebBook/BookHelp 的请求、token、缓存和持久化 owner。
- 新增 evaluator HTML fragment tests 与普通源生产调用顺序 contract test；均为源码，未运行。没有声称链接锚点或完整结构映射已完成。
- 下一条第五类专属编号：9。

# 第五类专属编号 9｜接入普通 Legado 详情页书名/作者 PPRule

- 日期：2026-12-29；基线 main：53fc7bb1760a17a6c1830e446dc3aacf57d408ae。
- 在 pinned BookInfo.analyzeBookInfo 完成现有 Legado 详情字段解析后，针对同一原始详情 HTML 与最终响应 URL，按离线 Catalog Host 选择小说 dataType=0 规则；分别运行 bookNameRule/authorRule，使用现有 BookHelp 格式化并尊重 canReName/空字段条件。
- 其它 Legado 详情字段、书源请求/登录/重定向、tocUrl/tocHtml 以及 JS 书源分派不变；无规则、Host 不匹配、类型不适用或规则失败时保留 Legado 原值。
- 修正任务 8 中原 analyzeContent 的 @Throws 注解因插入位置而挂到 helper 的问题，恢复到原私有 suspend 解析方法。
- 新增普通详情 PPRule 调用顺序 contract 回归源码，未运行。TOC listRule 与排序语义尚未接入；网页搜索/WAP 路径、JS raw-response、URL/Referer/JS/分页字段、Canvas link anchors/source-map 仍未闭合。
- 下一条第五类专属编号：10。

# 第五类专属编号 10｜目录解码强制 IO，避免冷加载阻塞主线程

- 日期：2026-12-29；基线 main：bbf215e2132cd2a7b7230b3465ff43b6f98e0f23。
- BadcatPpRuleCatalogStore.load 改为 suspend + withContext(Dispatchers.IO)，把 AssetManager 读取、有界 Brotli 解压、SHA-256 校验和 protobuf decode 固定放在 IO dispatcher；缓存命中不重复工作。
- BookContent 正文与 BookInfo 详情接入 helper 改为 suspend，避免首次加载与应用启动预加载竞态时在调用线程执行压缩解码。
- Robolectric packaged-asset 测试改为 runBlocking 调用；未运行测试/构建/CI。
- 下一条第五类专属编号：11。

# 第五类专属编号 11｜普通 Legado 目录原始 HTML 阶段接入 Badcat listRule

- 日期：2026-12-29；基线 main：3c6ee0bb9469bb29f324bbbf8d37c0d798d8975e。
- 新增 BadcatPpRuleEvaluator.extractNovelListElements：仅接受已恢复 XPath，并要求所有命中均为 DOM Element；保持 XPath 返回顺序，不把标量、正则或字符串片段伪装成 Element。
- 普通源 BookChapterList 每个目录响应页以最终 redirectUrl Host 选择离线 Catalog；仅小说 dataType=0 且 listRule XPath 有命中时，使用命中 Element 作为 Legado AnalyzeRule 的当前节点，再由 Legado TocRule.chapterName/chapterUrl/isVip/isPay/updateTime/isVolume 等现有字段规则提取章节数据。
- 先保留原 Legado chapterList 选择结果；PPRule 不支持/无匹配/空节点/无法提取章节时回退原 selector。多页 nextTocUrl、AnalyzeUrl 请求/并发、normalizeChapterOrder、书籍反转偏好、章节索引及 updateBookTocInfo 不变。JS 书源在 WebBook 先分派 JsSourceBook，不进入普通 BookChapterList hook。
- 原版 DEX：TransEngine.transList 通过 TransUtils（DEX 中类描述符 La/b/a/a/f;，source string `TransUtils`）按 PPRule XPath 取 Elements，循环读取每个 Element 的 href 与 text 构造 sens.Base.Chapter，并进行 URL 规范化/去重；仅对原版特定 host 执行额外比较排序。isListReverse() 读取 listRule.chapterIsReverse，但已恢复调用点位于漫画/视频链，小说 transList 调用链未调用它；因此本轮不把 chapterIsReverse 强行映射到小说 Legado 目录反转。
- 新增 evaluator 节点保真/顺序/空命中/RE fail-closed 测试源码及普通源目录接线/JS 分流 contract 源码。未运行 Gradle/JUnit/Instrumentation/API28/API35/APK/CI；未写总必读清单验证记录。
- 不包含原版网页搜索/WAP 页面点击链、PPRule nextPageRule/pageJs/URL 转换、JS 源 typed raw-response 或 Canvas link-anchor/source-map。下一条第五类专属编号：12。

# 第五类专属编号 12｜恢复原版 WAP JSBridge queue 与 onBookInfo 原生回调契约

- 日期：2026-12-29；基线 main：`99533f9642b5ced5675bd64f36f9fcf70bc374bb`。
- 原版 JS bridge 协议已通过 APK asset 与 DEX 方法级核对：JS 的 queue signal 为 `yy://__QUEUE_MESSAGE__/`；`_fetchQueue()` 将队列转为 `yy://return/_fetchQueue/<encodeURIComponent(JSON)>`。原版 `BridgeWebView.flushMessageQueue()` 主动调用 `javascript:WebViewJavascriptBridge._fetchQueue();`，bridge URL handler 识别返回前缀并解析队列。
- 原版 WAP click handler 先调用 `onBookInfo(JSON.stringify({bookName, author}))`，再导航至 `data-hostUrl`。DEX 注册链：`registerWebViewHandler()` → `onBookInfo` handler → `handleOnBookInfo(String)` → 解析 `JsBookInfo` → 保存到 `search.b.a.b` holder；`JsBookInfo` 字段为 `bookName` 与 `author`。
- 当前 app 的非 reader `WebViewActivity` 未实现该 Scheme queue transport 或 `onBookInfo` handler；其余 Scheme 会提示外部跳转。WAP bundle 与 bridge JS 也尚未作为当前仓库资源提供。因此不能仅把 WAP bundle 注入现有 WebView，必须先完成 transport 和上下文关联。
- 本条为原版协议/调用链证据恢复；未改生产代码、未新增空壳 handler，也未声称网页搜索→详情→目录→正文已接通。下一步：受限 queue transport、目标 Host 导航上下文、资源入库，然后接真实 PPRule 页面链。
- 验证未运行：Gradle/JUnit/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未修改原始 APK/DEX/原始数据。
- 下一条第五类专属编号：13。

# 第五类专属编号 13｜接入原版 WAP JSBridge queue transport 与 onBookInfo 上下文

- 日期：2026-12-29；基线 main：`ed66fa827af3874353e402309f94b6f1d3e604ca`。
- 在 `WebViewActivity` 增加显式 `EXTRA_BADCAT_WAP_SEARCH` 模式。仅该模式加载 `assets/badcat/wap/WebViewJavascriptBridge.js` 协议兼容副本，避免把原版 bridge 注入 Legado 书源 WebView、CSS 预览或其他普通浏览页面。
- `shouldOverrideUrlLoading` 消费原版 `yy://__QUEUE_MESSAGE__/` 信号并执行 `WebViewJavascriptBridge._fetchQueue()`；随后解析 `yy://return/_fetchQueue/<encodeURIComponent(JSON)>`。未知/畸形 `yy://` scheme 在 WAP 模式下 fail closed，不交给外部应用。
- 新增 `BadcatWapBridgeProtocol` 纯 JVM 契约：严格限制 URI authority/path、encoded/decoded payload、队列长度和字段长度；仅识别 `onBookInfo`，仅接受原版传入的 JSON 字符串书名/作者；其他 handler 不执行，不暴露通用 JS 接口。
- `WebViewModel` 通过纯 JVM `BadcatWapNavigationContextTracker` 把回调暂存的小说身份绑定到之后的 HTTP(S) 目标页面，并在重定向时更新 URL/Host；返回搜索结果页不会污染目标 Host。此处只记录正确上下文，不代表详情/目录/正文 PPRule 已接入。
- 新增 queue signal、payload、未知 handler、错误/超限、字段校验，以及目标 Host/重定向/返回搜索页上下文回归源码；未运行测试/构建/设备/CI。
- 未打包原版 WAP `js.proto` 搜索 bundle，未添加搜索结果注入或用户入口；因此完整网页搜索模式尚未启用。下一步先把经 SHA/MD5 校验的原版 bundle 可靠入库并建立页面注入生命周期，再接目标 Host 的详情/目录/正文处理与 Canvas 结构交付。
- 未访问服务器、未修改 workflow、未操作原始 APK/DEX/原始数据。
- 下一条第五类专属编号：15（独立 WAP ReadingEngine、Canvas 原生阅读交接与链接/source-map）。


# 第五类编号 13｜主线回归修复补记：恢复误删的离线 PPRule 资产与详情/正文生产调用链

- 日期：2026-12-29；基线 main：`4f2b39e322d3cfb8b97e5a08010386a7e1cbc9bf`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：main 提交 `24ff3b28cf247b1543f840cb055841bc1bc7755e` 删除了 `app/src/main/assets/pprule/trans.proto.br`、`BadcatPpRuleCatalogStore.kt`、其 Robolectric 测试和 Application 启动预加载，并从 `BookInfo`/普通源 `BookContent` 移除 PPRule hook；但同一提交仍保留 `BookChapterList` 对缺失 Store 的引用与目录 PPRule 调用。结果是离线规则目录不可加载、目录路径存在未解析依赖，详情/正文也退回纯 Legado 解析。
- 修复：从已验证历史 Git blob 恢复原版 69,736-byte `trans.proto.br`（SHA-256 `501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd`）；恢复 `BadcatPpRuleCatalogStore` 的 IO 解码、SHA-256 校验、只读快照缓存和失败可重试；恢复 Application 启动预加载/typed log；恢复普通源 `BookInfo` 对同一 raw detail HTML 的 Host 书名/作者规则，以及普通源 `BookContent` 对每页 raw HTML 的 Host contentRule hook。
- 保持原有边界：仅小说 dataType=0；普通源请求、最终 redirect URL、Cookie/登录、BookHelp token/缓存/保存 owner 不变；PPRule 无匹配/失败/空结果回退 Legado；含链接、表单、媒体、onclick 的正文 fragment 继续 fail closed；JS 源不伪装为 raw HTML，不重复请求；目录仍交由 Legado TocRule 提取字段与既有排序/分页逻辑。
- 另将 WAP bridge asset 替换为从原始 APK 提取的原版 5,530-byte `WebViewJavascriptBridge.js`；当前 native transport 仍限制只处理 `onBookInfo`，原版 `js.proto` 搜索 bundle 与网页详情/目录/正文到 Canvas 的链路仍未接入。
- 回归源码：恢复 packaged-asset Store 测试；既有 `LegadoBookContentProcessorContractTest` 的正文、详情和目录生产调用顺序断言重新对应生产代码。仅完成静态源码审查；Gradle/JUnit/Robolectric/Instrumentation/API28/API35/第一层 CI/第二层验收/APK 未运行。未修改 workflow、未触发/取消 CI、未访问服务器、未修改原始 APK/DEX/数据。
- 下一条第五类专属编号：14。


# 第五类专属编号 14｜原版 WAP 搜索脚本资产、入口与网页阅读链

- 目标：将原 APK `assets/js.proto` 中的 WAP 搜索净化脚本接入新 App，建立“网页搜索 → 净化结果聚合 → onBookInfo → Host PPRule 详情/目录/正文 → 新原生 Canvas 阅读器”闭环；与 Legado 书源搜索/解析链保持独立。
- 已从只读原 APK 提取并核对：`assets/js.proto` 407,556 bytes，SHA-256 `014a07c9e007385649f224541237594c6488523513d749f641ef6cfe77be0622`；protobuf version field 3 = 1；field 4 为 405,134-byte webpack WAP bundle，MD5 field 5 = `1e7d142a1aec84b48932c50c9e73111b`；PPResponse field 7 是 varint `ppRuleVer`、field 8 是 `bookDetailScript`、field 9 是 `jsLibScript`；已保存的 2,379-byte `secondary-script.js` 对应 field 9，不能标成 field 7。field 4 已以 Brotli 资源 `app/src/main/assets/badcat/wap/search-bundle.js.br` 入库并由 Store 校验解压 SHA-256、MD5 与字节数；field 9 `jsLibScript` helper 亦已单独入库；字段语义与运行时消费者以编号21/22的后续核对为准。
- bundle 静态调用链已恢复：入口按 `location.host` 分派 so.com、baidu.com、sogou.com、sm.cn 四种 Injector；点击净化结果时先调用 `WebViewJavascriptBridge.callHandler('onBookInfo', JSON.stringify({bookName, author}))`，随后跳转 `data-hostUrl`。bundle 另调用 `getUserInfo` 回调；当前 Native bridge 已允许 `onBookInfo` 与受限 `getUserInfo`；后者仅接受空对象和严格 callbackId，并返回空 `us`/`distinc_id` 匿名回包，不暴露真实账号标识。
- 当前已具备：原版 bridge 与 field-4 bundle 与 field-9 jsLibScript 资产、四搜索引擎入口与受限注入、bridge queue 与匿名回包、detail/target 分离、TOC URL allowlist、章节页面 Host PPRule contentRule 及 pinned ChapterContent parser，解析文本/图片锚点存入有界 session。尚缺：独立 WAP ReadingEngine、TOC 多页/URL 转换、将 ChapterContent 转为真实 Legado reader models 并交给 Canvas、链接锚点和 UTF-16 source-map 迁移。所有新增回归源码未运行。
- 资产阻塞已解除：field-4 原版 WAP bundle 已以 Brotli 压缩二进制资源入库，并由 `BadcatWapSearchBundleStore` 在 IO 线程验证解压 SHA-256、原 protobuf MD5、原始字节数和四个 injector 标记；field-9 jsLibScript helper 也单独保留。
- 完成顺序：先入库并校验真实 bundle/version/MD5；再接入只在四个搜索引擎 host 注入的异步资源加载、匿名 `getUserInfo` 安全回包与 `onBookInfo`；再接入网页搜索入口与目标页 Host PPRule；最后将详情/目录/正文结构化结果交给 Canvas，并补齐图片/链接锚点与回退/生命周期。
- 新增章节 allowlist 导航、detail/chapter 身份分离、raw DOM→Host PPRule→pinned ChapterContent parser→UTF-16 文本/图片锚点 session 生产链；回归源码 NOT RUN。
- 验证授权未包含在本次代码授权中；未运行 Gradle/JUnit/模拟器/API28/API35/APK/CI。未访问服务器、未修改 workflow、未修改原始 APK/DEX/用户数据。


# 第五类专属编号 15｜WAP 已解析章节交接原生 Canvas 阅读器

- 日期：2026-12-29；基线 main：79dfda030fc24b5945d9687fef86588d3a34f29c；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 生产交接：WAP 章节 DOM 经 Host PPRule contentRule 与 pinned CssChapterContentParser.parseRenderedContent 形成 ChapterContent 并存入有界 detail+chapter session；解析成功后 WebViewActivity 启动独立 BadcatWapReaderActivity。Activity 只接受 detail session TOC 中精确匹配的 chapter URL。
- Canvas 文档投影：新增 BadcatWapCanvasDocumentProjection，将正文纯文本按 UTF-16 image-anchor offset 投影为静态 HTML；转义正文/属性并生成 ChapterContent UTF-16 boundary → generated HTML UTF-16 offset map。图片 URL scheme/长度、alt、锚点偏移（含 surrogate pair 边界）、click script 与 HTML 输出大小受限；不完整/无效锚点、图片 click script 和非 HTTP(S)/raster data image 拒绝发布。
- 原生布局：Activity 构造内存态 pinned Legado Book/BookChapter/BookSource 与 ProcessedBookContent，复用既有 Canvas layout input resolver、measured layout coordinator、page offset/source map 与 LegadoPageReaderView.submitChapter；不写入 Room，不调用 SourceHelp 查询伪造 source，不改变 ReadBook/ChapterProvider 全局游标，不使用或恢复旧正文 WebView renderer。图片无法获得可靠尺寸、CSS 不受支持或 UTF-16/source-map 不一致时显示明确不可用原因。
- 分类边界：WAP Host 解析、PPRule 与投影归第五类；Activity 是第二类 Canvas 的独立 consumer host，不修改 Canvas 核心 renderer。第四类 AdBlock/AdMark 仍不参与正文 reader。
- 尚未闭合：WAP TOC/正文 nextPageRule 多页抓取、下一章原生网络获取、链接 anchor/click 交互、跨 Host 图片请求 header/cookie/referer 上下文。不得宣称 WAP 全站已具备完整阅读功能。
- 回归源码：新增 projection UTF-16/escaping/image anchor/fail-closed tests 与 Activity→Canvas contract tests，均 NOT RUN。未运行 Gradle/JUnit/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未修改原始 APK/DEX/用户数据。
- 下一条第五类专属编号：16。


# 第五类专属编号 16｜WAP Canvas 阅读样式接入共享阅读偏好

- 日期：2026-12-29；基线 main：791f227de79f25087f660d0e9876d98a8ea6186b；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现：任务15的独立 BadcatWapReaderActivity 虽复用 Canvas 的字体、CSS、排版与图片管线，但正文字号仍在布局协程中硬编码为 18sp，行距也固定为 1.15；主原生阅读器使用的用户偏好键 badcat_reading_progress/reader_text_size 与 reader_line_spacing 没有传递到 WAP host，导致同一用户、同一阅读引擎的两条阅读入口外观不一致。
- 修复：WAP Activity 在构建界面前读取主阅读器相同的 SharedPreferences 与键；字号限制 14–32sp，行距限制 1.0–2.0；标题字号、章节编号字号基于当前正文字号继续沿用 ReadBookConfig 的既有规则，Measured Canvas layout 使用用户行距。未创建新偏好文件/键，不写回或覆盖用户设置。
- 回归源码：扩展 BadcatWapReaderActivityContractTest，锁定共享偏好读取、边界约束、实际 layout request 消费，并防止重新引入局部固定字号。NOT RUN。
- 分类边界：本条主归属第五类 WAP 阅读链的 Canvas consumer integration；排版/测量仍由第二类现有 Canvas 管线负责，不改第二类核心 renderer。没有接入 WAP 多页目录/正文、下一章网络获取、链接锚点或跨 Host 图片鉴权，不宣称 WAP 完整阅读闭环。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未修改原始 APK/DEX/原始数据。下一条第五类专属编号：17。


# 第五类专属编号 17｜WAP 图片请求上下文与原生阅读链剩余闭环（进行中）

- 日期：2026-12-29；基线 main：`b6da89c5ffdc5a2c026b1aac7c386b8cd9948aca`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 本轮已闭合一个真实生产子链：Canvas 布局阶段图片尺寸预取与 Canvas 绘制阶段图片缓存下载，均通过逐图片临时 BookSource 提供请求头；source identity 使用图片自身 URL，Referer 使用当前章节 URL，Cookie 从 Android WebView CookieManager 按图片 URL 获取，避免将书籍 Host Cookie 泄漏到跨 Host CDN。临时 CookieJar 关闭，不复用 Legado 的另一份 CookieJar；请求头不持久化、不记录日志。
- 新增纯 JVM BadcatWapImageRequestContext，校验 HTTP(S)、host、userinfo、Referer、Cookie/User-Agent 长度及 CR/LF；缺失目标 Host Cookie 时不借用详情/章节 Host Cookie。生产接入 LegadoPageLayoutInputResolver.resolve 的尺寸下载和 LegadoPageReaderView 的图片缓存下载；补充请求上下文单测源码与 Activity→Canvas contract assertions。
- 回归源码 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI。未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据。总完成清单未改动。
- 仍在进行，不能标记任务17完成：WAP TOC/正文多页抓取、下一章原生请求与导航、链接 anchor/click 交互未闭合。必须继续基于已恢复的 TransEngine/Legado 请求调用链；不得臆造未恢复的 nextPageRule/pageJs/URL 转换语义，也不得恢复旧正文 WebView renderer。


# 第五类专属编号 17｜续：目录白名单相邻章节原生获取

- 日期：2026-12-30；基线 main：`5b200b5de03128e77cddb8d45a6d31512a2805a6`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增 Canvas 阅读页上一章/下一章控件；目标只能来自当前 detail session 的相邻 TOC 项，不接受任意 URL 或按章节编号拼接地址。
- 使用 pinned Legado AnalyzeUrl 进行原生请求，临时 BookSource 的 source identity 是目标章节 URL，关闭 CookieJar；Referer 为当前章节 URL，Cookie 从 WebView CookieManager 按目标 URL 获取，UA 使用 WebView 默认 UA。最终响应 Host 必须与请求目标 Host 相同，否则 fail closed。
- 最终响应 URL 精确选择离线 PPRule，静态 contentRule 提取后交给 pinned CssChapterContentParser；成功结果写入有界进程 session，并重建内存 Book/BookChapter/ProcessedBookContent 交给现有 Canvas 测量布局。generation fence 与 Job cancellation 防止过期章节请求覆盖当前阅读状态；不写 Room、不恢复旧正文 WebView。
- 新增 Activity→AnalyzeUrl→PPRule→ChapterContent→Canvas 源码契约回归与目标章节请求上下文回归；未运行。仅覆盖目录已知的相邻章节直链；JS 渲染、跨 Host redirect、Host 缺规则时明确失败。
- 仍未闭合：原版 WAP TOC/正文多页分页字段/执行语义、Canvas link-anchor/click；不得猜测 nextPageRule/pageJs/URL 转换。测试/构建/API28/API35/APK/CI 均 NOT RUN；未修改 workflow、未访问服务器、未操作原版 APK/DEX/原始数据。


# 第五类专属编号 17｜续：WAP Canvas 安全链接锚点与点击

- 日期：2026-12-30；基线 main：`954d250b391a8db8887d12c8b0a0a932e1ad1edd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- PPRule 正文静态 fragment 只允许安全 HTTP(S) href 的普通 a 标签；拒绝不安全 scheme、空 href、事件属性和其他交互/嵌入元素。
- ChapterContent 新增 UTF-16 半开区间 ChapterLinkAnchor；CssChapterContentParser 保留链接文本并记录绝对目标 URL/起止范围，图片锚点继续保留。链接不完整时投影拒绝发布。
- Canvas 投影验证目标 URL、范围、surrogate pair、重叠和数量限制，再生成静态 a[href]；复用 LegadoPageHtmlSpannedParser→URLSpan→LegadoPageHtmlLayoutProducer→LegadoPageReaderView.onLinkClick。WAP Activity 将目录内链接路由到原生章节请求，外部 HTTP(S) 链接经 SourceOpenUrlConfirmActivity 二次确认；本章 fragment 明确显示暂不支持。
- 新增 PPRule fragment、parser UTF-16、projection 和 Activity callback 源码回归；未运行。
- 仍未闭合：TOC/正文多页抓取。Recovered novel PPRule 尚无足够 nextPageRule/pageJs/URL 转换执行证据，不猜测分页行为。测试/构建/API28/API35/APK/CI NOT RUN；不修改 workflow、不访问服务器、不操作原版 APK/DEX/数据。


# 第五类专属编号 17｜续：WAP 正文页内锚点原生定位

- 日期：2026-12-30；基线 main：`97138a9337c0d1a95f233042e6504b3cd8181902`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- ChapterContent 新增 UTF-16 ChapterDocumentAnchor；CssChapterContentParser 收集 HTML id 与 a[name] 位置，named-only anchor 不误识别为可点击链接；嵌套 a markup fail closed。
- PPRule 静态 fragment 允许无 href 的 id/name 锚点，仍拒绝空 href、不安全 scheme 和事件属性。
- Canvas 投影输出静态 id anchor，沿用 LegadoPageHtmlSpannedParser 的 id/name source offset 与现有 Canvas anchorLayoutPositions。
- WAP Activity 实现本章 fragment 原生定位；跨目录章节链接保留 target chapter URL + fragment，目标章节布局完成后调用 Canvas showLayoutPosition；不恢复正文 WebView。
- 新增 parser/PPRule/projection/Activity contract 回归源码，NOT RUN。TOC/正文多页抓取仍未闭合；nextPageRule/pageJs/URL 转换执行语义没有足够原版证据，不作推断。
- 测试、构建、API28/35、APK、CI 未运行；未修改 workflow、未访问服务器、未操作原始 APK/DEX/数据。


# 第五类专属编号 17｜续：空 fragment 归一化

- 日期：2026-12-30；基线 main：`22cd4c8b254458241fb31649d9cdd2e7c9a9217f`。
- `href="#"` 的 URI raw fragment 是空字符串，不应作为空名称锚点查询。Resolver 现将空 fragment 归一化为 null，Activity 因而按当前文档链接处理，不误报“未找到本章锚点”；普通非空 fragment 的 URL 解码及字面 `+` 保留逻辑不变。
- 新增 `LegadoPageLinkTargetResolverTest` 回归源码，NOT RUN。此修复只收敛链接边界，不改变 TOC/正文多页抓取；原版 `nextPageRule/pageJs` 调用语义仍无足够证据，保持 unsupported。
- 未运行 Gradle/JUnit/构建/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据。


# 第五类专属编号 17｜续：未恢复分页/脚本字段 fail closed

- 日期：2026-12-30；基线 main：`02f5653b39e585c67089806e20a34bcf97e3915f`。
- 静态 WAP TOC parser 原先只拒绝非空 `nextPageRule`，仍可能静默忽略 listRule 中的 `pageJs/pageJsForSingleHtml`；正文 contentRule 同样可能只执行静态 XPath/RE 并忽略 JS/分页字段。现新增统一 guard：TOC 与正文任一 `nextPageRule/pageJs/pageJsForSingleHtml` 非空，均返回 typed `UNSUPPORTED_RULE`，不执行脚本、不把单页提取冒充完整兼容。
- 新增回归源码覆盖 TOC 与正文三类字段，NOT RUN。原版 DEX 目前仍无已确认的 novel nextPageRule getter 消费者；真实调用点、JS 参数/返回值/生命周期及安全沙箱仍未恢复，因此没有启用多页抓取。
- 未运行 Gradle/JUnit/构建/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据。


# 第五类专属编号 17｜续：WAP session 保留链接与文档锚点

- 日期：2026-12-30；基线 main：6fe16fbf5a8b549575a4b78e61b3856cd15a292f。
- 生产缺陷：`BadcatWapPageSessionRegistry` 写入/读取 `ChapterContent` 时仅复制 `imageAnchors` 与 `nextPageUrls`。任务17后来新增的 `linkAnchors`、`documentAnchors` 未做防御性复制，导致 session handoff 的内容快照不完整，Canvas 接收的链接点击与页内 fragment 定位数据可能丢失。
- 修复：统一 `toSessionSnapshot()`，对图片、链接、文档锚点及 next-page URL 列表做独立副本，并对可选 `ProcessedBookContent` 调用 `immutableCopy()`；链接/文档锚点各限制 8192 条，next-page URL 限制 256 条，延续正文 4 MiB 与图片 8192 条限制。
- 新增 registry 回归源码：验证写入后原始列表变更不影响 session、读取副本变更不污染后续读取，覆盖 image/link/document anchors 与 next-page URLs。NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据；未修改总完成清单。


# 第五类专属编号 17｜续：ProcessedBookContent session 快照回归

- 日期：2026-12-30；基线 main：18f7f03d17fb8e04e2f07ca8315211e086decb6b。
- 扩展 `BadcatWapPageSessionRegistryTest`：覆盖 `ProcessedBookContent.textList` 和 `effectiveReplaceRules` 的双向防御性复制。验证写入后调用方修改原始列表不会影响缓存快照，读取后修改返回对象中的列表也不会污染后续读取。
- 此条补足上条 `immutableCopy()` 生产逻辑的回归覆盖；源码 NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据；未修改总完成清单。


# 第五类专属编号 17｜续：空锚点列表不完整状态 fail closed

- 日期：2026-12-30；基线 main：`5b791fb4e8afc70959a879deb4408536ca3eebec`。
- Canvas projection 原先仅在 image/link anchor 列表非空时检查完整性标记。若解析过程中所有锚点均丢失，列表为空但 `imageAnchorsComplete/linkAnchorsComplete=false`，旧判断仍会继续投影正文，形成静默丢失链接/图片的风险。
- 修复：完整性标记改为无条件 gate；新增空 image/link 列表与 false 标记组合的 projection 回归源码，必须返回 `UNSUPPORTED_RULE`。测试源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据；未修改总完成清单。

# 第五类专属编号 17｜续：原版小说规则调用链闭合，修正过宽 fail-closed

- 日期：2026-12-30；DEX 证据输入：只读 `com.hhm.verticalsearch.zip`；main 基线：`668f42fa201c83bcda096d852f978a35c761c442`。
- 逐方法扫描恢复的业务 DEX：小说目录由 `TransEngine.transList()` → `getListRule()` → `a/b/a/a/f` 静态 `pageRule` 选择器；小说正文由 `TransEngine.transContent()` → `getContentRule()` → `a/b/a/a/f` 静态 `pageRule` RE/XPath 提取器。
- `pageJs` / `pageJsForSingleHtml` 的执行消费者位于漫画内容/图片提取分支；脚本通过漫画工具中的 WebView bridge/evaluateJavascript 处理页面并解析图片 URL JSON。`nextPageRule` 在全部恢复业务 DEX 中没有非生成代码 getter 消费者。
- 结论：Badcat 1.5.0.5 小说网页链是当前响应单页静态规则提取；这三个字段不能作为小说分页/脚本能力依据。修正 WAP parser：小说 listRule/contentRule 使用 `pageRule`，保留但忽略这三个非小说运行字段；漫画/视频仍 fail closed。没有新增网络翻页、URL 拼接或 JS 执行。
- 新增回归源码：小说目录和正文规则即使带有 nextPageRule/pageJs/pageJsForSingleHtml，也仍按原版静态 pageRule 得到当前响应结果；非小说类型继续拒绝。源码 NOT RUN。
- 该项关闭“原版小说分页/脚本语义不明”阻塞；未来真正的多页小说抓取属于独立扩展，不再列为原版 1.5.0.5 兼容缺口。Task 17 的其他 Canvas/请求链验收仍须按登记逐项核实。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未访问服务器、未修改原始 APK/DEX/原始数据、未修改 workflow 或总完成清单。


# 2026-12-30｜第五类编号 17 续：章节请求发布后再刷新导航状态

- 修复 `loadChapter()` 在新 `chapterLoadJob` 赋值前刷新按钮状态的问题。现在先创建并发布请求 Job，再刷新上一章/下一章按钮；finally 仍仅由当前 generation 清空 Job 并恢复按钮。
- 新增 Activity contract 回归锁定刷新顺序，源码 NOT RUN。该修复防止请求开始后导航按钮短暂保持可点击，不改变请求 URL 白名单、取消/generation fence、Host 校验或 Canvas 内容管线。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未访问服务器、未修改原始 APK/DEX/原始数据、未修改 workflow 或总完成清单。

---



# 第五类专属编号 17｜续：隔离 WAP 请求与 Legado 域级 CookieStore

- 固定上游 `AnalyzeUrl.setCookie()` 的 CookieStore 读取独立于 `enabledCookieJar`：即使临时 BookSource 关闭 CookieJar，仍会按请求 URL 的注册域名读取 domain-global 持久/会话 Cookie，再与请求头 Cookie 合并。仅依赖 `enabledCookieJar=false` 不能保证 WAP 请求只使用 WebView CookieManager 按目标 URL 匹配的 Cookie。
- 修复：WAP 临时请求头增加内部 `AnalyzeUrl.HEADER_SKIP_STORED_COOKIES` marker；AnalyzeUrl 初始化时消费并删除 marker，后续 `setCookie()` 不查询全局 CookieStore。marker 在构建网络请求前移除，显式目标 URL Cookie、当前章节 Referer 与 WebView UA 保留。图片 `ImageProvider.cacheImage → BookHelp.saveImage → AnalyzeUrl` 和相邻章节 `AnalyzeUrl` 两条请求链均经过同一 helper，因而同时隔离；普通 Legado 请求未带 marker，原有 CookieStore 行为不变。
- 回归源码：扩展 `BadcatWapImageRequestContextTest` 锁定图片/章节临时 source 携带内部 marker；新增 `AnalyzeUrlSharedTransportTest.internalMarkerSuppressesDomainGlobalCookiesWithoutLeakingToTransport`，fake CookieStore 返回域级 Cookie，断言传输层只收到显式目标 Cookie 且 marker 不外泄。NOT RUN。
- 原版 DEX 证据补正：此前漏扫的非空 `classes3.dex` 已加入方法/code-item 扫描；六份非空 DEX（classes.dex 至 classes6.dex）均已覆盖，classes3.dex 未发现额外 TransEngine/PPRule 消费者；classes7.dex 仅含空兼容类。原版小说静态 pageRule 的结论保持不变。
- 同步修正文档中已过时的“尚无原生链接锚点”注释；安全 HTTP(S) 链接已由 Canvas anchor path 支持，危险链接与嵌入控件仍 fail closed。
- 仅完成源码静态审查与回归源码编写；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI。未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据、未修改总完成清单。


# 第五类专属编号 17｜续：CookieStore opt-out 贯通共享传输与 Cronet

- 再次追踪完整 transport：AnalyzeUrl adapter 的 `setCookie()` 之外，`OkHttpSourceRequestClient` network interceptor、CronetInterceptor 与 AbsCallBack 重定向回调也会独立读取/合并 CookieStore。只跳过 AnalyzeUrl 层仍可能在传输层重新注入 source-key 或 URL-domain Cookie。
- 新增 `SourceHttpRequest.useCookieStore`（默认 true）与 `LegadoCookieStorePolicyTag`；WAP 的内部 marker 在 AnalyzeUrl 初始化时消费，`request()` 将 opt-out 传递为该请求字段。共享 `Request.withLegadoCookieStore()` 统一处理 source-key 与 URL-domain Cookie 合并，并在 OkHttp network interceptor、Cronet 初始请求及 AbsCallBack 重定向时遵循 policy tag。opt-out 时显式 Cookie 原样保留，CookieJar 保存仍只由原有 CookieJar marker 控制。
- 新增 `OkHttpSourceRequestClientTest.requestCanSkipSourceAndUrlDomainCookiesButKeepTheExplicitTargetCookie`：fake jar 同时返回 source-key 与 URL-domain Cookie，实际本地 ServerSocket 请求验证 tag 已到达 interceptor，最终请求仅含显式目标 Cookie。扩展 AnalyzeUrl adapter 回归断言 `SourceHttpRequest.useCookieStore=false`。NOT RUN。
- 本项修正上一轮“仅跳过 AnalyzeUrl CookieStore 已完成隔离”的不足；现已覆盖 AnalyzeUrl、OkHttp、Cronet 初始请求和 Cronet redirect 四层。仍需在获授权后运行相关 JVM/Robolectric/transport tests；当前不宣称运行通过。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据、未修改总完成清单。


# 第五类专属编号 17｜续：WAP opt-out 同时绕过已保存书源登录头

- 补齐共享登录态：仅关闭 AnalyzeUrl/transport CookieStore 仍不足以排除 SourceLoginSessionRequestClient 的已保存书源登录头。WAP marker 现使 AnalyzeUrl 请求使用 `headerMapOverride=true`，将 `bypassLoginHeaders=true`、`loginHeaderEligible=false` 传入 SourceHttpRequest，阻止共享登录态包装器向临时 WAP 请求追加书源登录头。
- 回归改为真实 source-header marker 路径（不再只通过 headerMapF 注入），断言 marker 被消费、`useCookieStore=false`、`bypassLoginHeaders=true`、`loginHeaderEligible=false`，并保留显式 target URL Cookie。NOT RUN。
- 现在 WAP 请求隔离同时覆盖 AnalyzeUrl CookieStore、共享 OkHttp/Cronet CookieStore、Cronet redirect CookieStore 和 SourceLoginSessionRequestClient 登录头；普通 Legado 请求不带 marker，默认行为不变。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据、未修改总完成清单。


# 第五类专属编号 17｜续：重定向时继续限制 WAP 凭据作用域

- WAP 临时请求的 Cookie/Referer 不仅需要避免借用 CookieStore，也不能在后续重定向中泄露到不匹配的目标。`LegadoCookieStorePolicyTag` 现在保存初始 scheme/host/port/path；共享 `Request.withLegadoCookieStore()` 对 opt-out 请求实施 URL 作用域校验。
- 跨 Host 或 scheme：同时删除显式 Cookie 与 Referer；跨 port：删除 Referer；同 Host/scheme 但跳出初始 path 前缀：删除 Cookie；初始路径及其下级路径保留相应凭据。策略 tag 跨 OkHttp redirect 与 Cronet redirect 保留；普通 Legado CookieStore merge 不受影响。
- 新增 `OkHttpSourceRequestClientTest.wapRequestCredentialsAreStrippedWhenRedirectLeavesTheOriginalUrlScope`，覆盖跨 Host、兄弟路径和下级路径。NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据、未修改总完成清单。


# 第五类专属编号 17｜续：WAP 重定向策略缺失初始 URL 时 fail closed

- 复核发现 `LegadoCookieStorePolicyTag` 的初始 scheme/host/port/path 原先均为 nullable；若 WAP 请求的 URL 无法解析，旧逻辑将缺失 host/scheme/port 默认视为匹配，并可能把显式 Cookie/Referer 保留到后续跳转，形成 fail-open。
- 修复：opt-out 请求必须具有完整、有效的 HTTP(S) scheme、Host、port 和绝对 path；任何初始作用域字段缺失或不完整时，立即删除 Cookie 与 Referer。有效作用域仍按既定规则处理：跨 Host/scheme 清除两者，跨 port 清除 Referer，超出初始 path segment 边界清除 Cookie。
- 新增 `OkHttpSourceRequestClientTest.wapRedirectPolicyFailsClosedForMissingOriginAndEnforcesOriginBoundaries`，覆盖缺失初始作用域、scheme 变化、port 变化和 path-prefix collision。NOT RUN，等待本轮第一层验证。
- 本次为必要生产安全修复及回归，触及 `integration-contract/src/main/**` 与 `integration-contract/src/test/**`，符合唯一第一层 workflow push path；将与 quick-start/专属登记同一原子 main 提交。未修改 workflow/总完成清单，不启动第二层，不构建 APK，不访问停用服务器或操作原始 APK/DEX/数据。


# 第五类专属编号 17｜续：第一层 run #602 的三项失败断言校正

- 第一层 run #602 执行 1,316 tests，3 项失败：PPRule fixture 的格式化缩进被 TransUtils 兼容实现按 TextNode 原样保留；可选 WAP author 超长时按既有契约降级为空；图片 placeholder 只用于解析中间结构，ChapterContent.text 发布时不保留，Canvas projection 按 imageAnchor offset 重新插入 img。
- 只调整三项测试的 fixture/断言，不改变上述生产语义；图片测试额外验证 documentAnchor 与 imageAnchor 同为 UTF-16 offset 1，并检查最终 Canvas HTML 在“前/后”之间输出 cover id 与图片。
- 额外自动触发的 Room workflow #16（ID 463241372）来自 integration-contract/src/main path filter 与第一层路径重叠。KSP/schema export 成功，Android test Kotlin compile 因既有 app 源码 unresolved references 失败，connected tests skipped；未取消、不计入第二层八类验收。
- 当前三项 test-only 修正命中第一层 workflow path，未改 integration-contract production source，因此不会再次匹配该 Room workflow path。待第一层复跑确认。未修改 workflow、总完成清单、原始 APK/DEX/数据；未访问停用服务器或构建 APK。


# 第五类专属编号 17｜续：修正 bridge 测试的空格 URL 编码

- 第一层 run #603（workflow 448736911）执行 1,316 tests，仅余 bridge 的空白 bookName 测试失败。根因是 URLEncoder 将两个空格编码成 `++`，但 bridge 协议按原版 queue 语义保留字面 `+`，所以生产 parser 收到的是非空加号字符串。
- 测试现对 URLEncoder 结果将空格对应的 `+` 替换为 `%20`，正确构造空白书名；字面加号仍按既有 protocol regression 单独覆盖。生产实现不变。
- 本次仅改 integration-contract test source + 文档，不改 production source；不会命中 Room workflow 的 integration-contract main path。等待第一层 run #604。未修改 workflow、总完成清单或原始 APK/DEX/数据；未访问停用服务器或构建 APK。


# 2026-12-30｜第五类编号 17 续：修复 run #604 暴露的 App/WAP 编译断点（源码未验证）

- 第一层 run #604 的 `:integration-contract:test` 已执行并通过 1,316 项；完整 App JVM 测试未开始，失败位于 `:app:compileDebugKotlin`。本轮没有重跑 CI/Gradle。
- 修复 HTML Spanned parser 的 TagHandler 缺失闭合括号与 CSS joinToString 裸换行；修正 WAP WebView bridge/session/navigation tracker imports；补齐 SourceChapterActivity 的 Canvas link/replace-preview resolver imports，并修复重复 else、章节预取索引、Activity receiver label、换行字符转义、单行输入 API 与 nullable lastPage。
- 补齐 Canvas reader 依赖的 pinned AppConfig 偏好读取/写入（沿用既有 PreferKey 与 DefaultSharedPreferences，不新建偏好键），修正 shared touch-slop helper、AccessibilityAction id、nullable IntRange、章节图片 altText List→String、CSS scale 常量；修正 ReplaceRulePreview 使用本地 `LegadoRegexJsExtensions`，以及替换规则编辑器/高亮管理器的 Kotlin API/type errors。
- 恢复 pinned `BookProgress` 数据模型和 `NetworkChangedListener`，并补齐 BookChapterList 的 `isWebFile` extension import。所有修改均按固定上游 `330e606c4d57e08adc056ff8ab7a4132c784da9` 核对。
- 仍有 App 编译依赖未闭合：`AppWebDav`、`SourceCallBack`、`BaseReadAloudService` 与 `LegadoAppDatabaseFacade.bookSourceDao` 等引用仍需按 pinned 实际依赖迁移；本次不以空壳或 no-op 替代。ReplaceRulePreview、reader parser、WAP Activity 等本次源码修复尚未运行编译/测试，不宣称通过。
- 本次仅提交源码与本类别专属登记/quick-start，提交标记 `[skip ci]`；不触发第一层 workflow，不启动第二层八类验收，不修改 workflow/总完成清单。未访问停用服务器，未操作原始 APK/DEX/原始数据。

---


# 2026-12-30｜第五类编号17续：补齐阅读器宿主缺失依赖与真实 WebDAV 进度传输

- 修复 run #604 剩余的宿主依赖断点：恢复 pinned `SourceCallBack`（330e606c4d57e08adc056ff8ab7a4132c784da9）；`SourceBookActivity` 的书源回调通过 `SourceHelp.getSource(sourceId)` 从现有无损书源目录取回真实 `BookSource`，不再引用不存在的 `appDb.bookSourceDao`。
- 不恢复已迁移/不存在的 `BaseReadAloudService`。播放状态由现有 `ReadAloudPlaybackService` 单一 owner 暴露 `isPlaying`，`ReadAloud` facade 和 action 13 使用该状态，暂停时不会误判为正在播放。
- 不恢复缺失的旧 `AppWebDav` / `WebDav` wrapper。阅读进度同步扩展现有 `LocalBookWebDavRecovery` OkHttp/WebDAV transport，复用其 URL/Authorization host 限制；增加本地凭据检查、MKCOL collection 创建、PUT 上传、GET 下载、404 缺失语义及 JSON 校验。凭据检查不发网络请求；只有用户主动触发同步时才发出 WebDAV 请求。本轮没有访问任何服务器。
- 新增 `ReaderProgressWebDavContractTest`，并扩展 `ReadAloudFacadeContractTest` 锁定新宿主状态 owner 与实际传输接线。测试源码未运行；未执行 Gradle、CI、APK 或设备验收。
- 分类边界：主归属第五类编号17的 WAP→Canvas 宿主编译闭合；进度同步/朗读是其依赖的第二类既有能力，仅修复共享 facade 接口，不重复登记为第二类功能成果。总完成清单未修改。

---


# 2026-12-30｜第五类编号17续：处理 run #604 的剩余源码级级联诊断

- 复核 run #604 的完整 Kotlin 诊断清单：`LegadoPageHtmlSpannedParser` 在 `TagHandler.handleTag` 结束后缺少类闭合，导致后续 CSS span、selector、normalize helpers 被错误嵌套，并连锁产生 `LegadoPageHtmlLayoutProducer`、`LegadoPageCssFontResolver` 的大量未解析引用。前一提交已补齐 TagHandler 闭合，使 CssElement/后续 helpers 回到 parser object 作用域；CSS joinToString 的换行字面量也已修正。旧 run 的 450 条诊断是修复前的历史日志，不代表当前源码仍有 450 个独立问题。
- 清理 `SourceBookActivity` 中无实际分支行为的空 `else`；Markdown 结果渲染改用 Markwon 的 `toMarkdown()` 返回 Spanned 后直接设置 TextView，避免旧编译器对 `setMarkdown` 调用解析为属性 setter 的错误。
- `LegadoPageHtmlLayoutProducer` 的 span 类型/`getSpans` 泛型错误、CSS resolver 的 `stripCssComments` 未解析错误属于 parser 作用域级联；已从源码结构上修复其根因，但尚无新的 Kotlin 编译证据。
- 仍保持源码审查状态：没有运行 Gradle、JUnit、Instrumentation 或 CI；没有构建 APK、访问服务器或触碰原始 APK/DEX/数据。第五类编号17不标记完成，等待获准的第一层验证给出当前 HEAD 的真实结果。

---


# 第五类专属编号 18｜普通 Legado 小说 PPRule 安全链接保留（2026-12-30）

- 基线 main：`5e3f821d7cb4a2c7636fb6e847c13b02e4c410a6`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：普通 Legado 书源的 `BookContent.resolveBadcatPpRuleContent()` 原先将任何 `a` 节点视为不支持；即使 PPRule fragment 只有安全 HTTP(S) 链接，也会回退到 Legado `ContentRule.content`。同时 `HtmlFormatter.formatKeepImg()` 会剥掉所有 anchor 标签，导致 PPRule 的链接和页内锚点不能进入后续 Canvas parser。
- 修复：`BadcatPpRuleEvaluator.extractSafeNovelContentHtml()` 现在验证 PPRule 选中的静态 fragment：拒绝表单/嵌入/脚本元素、任意事件属性、空 href、非 HTTP(S) 或带凭据链接；安全相对链接按实际响应 URL 解析为绝对 URL，保留 id/name 文档锚点。无文本/图片的空 fragment 仍回退。
- 普通 Legado 正文链仅在成功命中 PPRule 时使用 `HtmlFormatter.formatKeepImgAndSafeAnchors()`；普通 Legado `ContentRule` 路径继续使用原有 `formatKeepImg()`，不改变其格式化语义。已验证的 anchor 随正文进入既有 ChapterContent UTF-16 link/document-anchor parser 和 Canvas 消费链；没有创建第二套阅读器或请求/缓存 owner。
- PPRule 片段跳过通用 `unescapeHtml4`，避免把已经安全校验的文本实体重新解释成 HTML 标签/属性；普通 Legado `ContentRule` 的既有实体解码行为保持不变。
- 新增 evaluator 回归源码覆盖相对链接规范化、id/name 锚点保留、javascript URL 与事件属性拒绝；新增 HtmlFormatter 回归源码锁定 PPRule 安全 anchor 保留及普通 formatter 原行为；扩展 Legado BookContent 生产接线 contract。
- `SourceChapterContentService` 现将 `parseRenderedContent()` 产生的 link/document anchors 与 image anchors 一起通过不可见 supplementary private-use markers 穿过 pinned `ContentProcessor` 的段落重排/替换，再按处理后的 UTF-16 位置恢复；任一 marker 丢失或重复时对应 anchor completeness=false 并清空该类不完整锚点。缓存快照同步保存原始 link/document anchor 数据。
- Legado JS 书源仍保持 fail-closed：`JsSourceBook.getContentAwait()` 的 `getContent` 返回值是任意字符串，不保证是原始 HTML，也没有普遍可用的最终响应 URL/请求上下文。本条不伪造 HTML、不重复请求、不绕过 JS 生命周期；后续需先建立明确的类型化原始响应契约。
- 验证状态：回归源码已新增/更新，NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK。未修改 workflow、未访问停用服务器、未操作原版 APK/DEX/原始数据。
- 下一条第五类专属编号：19。


# 第五类专属编号 19｜JS 书源类型化原始 HTML 响应交接（2026-12-30）

- 基线 main：`45aa81b6d136b79ac74e57205d5af32fba441e3d`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因确认：pinned `JsSourceEngine.callFunction()` 对 JS 返回值执行 JSON.stringify 并归一化为字符串；`JsSourceBook.getContentAwait()` 将该字符串直接作为章节正文并保存。字符串本身不能证明是 HTML，也没有可推断的最终响应 URL。旧 `getContent()` 的任何返回值均不得被猜测为 HTML。
- 新增可选 JS 函数 `getContentResponse(chapter, book, nextChapterUrl)`，返回版本化 JSON 对象：`{ protocol: "badcat.pprule.raw-html.v1", html: "<raw response HTML>", url: "<final HTTP(S) response URL>" }`。新入口只调用该函数一次；协议、HTML、URL 必须通过严格类型/长度/HTTP(S)/Host/userinfo 校验。函数缺失时才走原有 `getContent()`；函数存在但载荷无效时 fail closed，不回退并重复执行脚本。
- `WebBook.getContentAwait()` 保持原 BookHelp save-token/cache owner：JS raw-response hook 的结果通过既有 Host catalog + novel dataType=0 + contentRule + safe-fragment evaluator，再由 anchor-preserving formatter 输出；保存仍使用原 save token。未命中精确小说 Host、缺规则、非小说 Host 或不安全片段均显式失败，不把任意字符串重新包装成 HTML。
- 旧 JS 书源不需要修改，仍完全走 `getContent()`；未新增网络请求，不绕过 JsSourceEngine 的 request-context BaseSource、JS 生命周期、登录/Cookie 或缓存 token。此接口只让主动 opt-in 且确实持有原始 HTML/最终 URL 的书源进入第二条独立 Legado 净化链。
- JS 源示例：`getContentResponse(chapter, book, nextChapterUrl) { var response = java.get(chapter.url); return { protocol: "badcat.pprule.raw-html.v1", html: response.body(), url: response.url().toString() }; }`。此函数必须由书源自行保证返回的是未经正文提取的原始 HTML 与该次响应最终 URL。
- 新增协议解析与 WebBook 接线回归源码，覆盖正确 envelope、缺字段/错误协议、危险 scheme、userinfo、空 HTML、长度上限、opt-in 优先级和缓存 owner；本次测试源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK；未修改 workflow、未访问停用服务器、未操作原版 APK/DEX/原始数据或总完成清单。
- 下一条第五类专属编号：20。


# 第五类专属编号 20｜WAP 搜索到详情、目录、正文及 Canvas 生产链路复核（2026-12-30）

- 基线 main：`7c9868c139d401e3abfafda5198be213541e347d`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对发现：此前 WAP bridge / bundle 恢复阶段的“未接入”状态已被后续 main 生产代码取代；当前不可再把这些旧记录当作现状，也不能重复实现第二套网页阅读链。
- 搜索入口：`SourceSearchActivity.openBadcatWapSearch()` 仅接受非空小说查询，打开 `https://m.baidu.com/s?word=...` 并显式设置 `EXTRA_BADCAT_WAP_SEARCH`；漫画/综合被明确阻止进入小说 WAP PPRule。WebViewModel 仅在该显式模式加载已入库的原版 bundle。
- 搜索净化：`BadcatWapSearchBundleStore` 从 `assets/badcat/wap/search-bundle.js.br` 解压并核对字节数 405,134、原 protobuf MD5 `1e7d142a1aec84b48932c50c9e73111b`、SHA-256 `7dd26672e47a29c260d6b7cc5ca0aab8fac424824c298ea4a56e0eb93b411926` 和四引擎入口标记。WebView 仅在 Baidu/360/Sogou/Shenma 受支持搜索结果 URL 注入 bridge 与 bundle，带当前 document URL / generation fence；queue return 受一次性短时 lease 约束。
- 选中结果：bridge 仅接受 allowlist 内的 `onBookInfo`（以及受限匿名 `getUserInfo`），导航 tracker 将书名/作者绑定到点击后的目标 HTTP(S) 页面及显式 redirect 链，不能以搜索页 Host 选规则，也不让普通用户链接继承书籍身份。
- 详情/目录：WebView 仅在目标页面加载完成且 URL 与 tracker target 一致时捕获完整 DOM HTML（上限 4 MiB）。`WebViewModel.parseBadcatWapPage()` 用该页面实际 URL 精确选择离线 Host PPRule，`BadcatWapPageParser.parsePage()` 提取小说名/作者及当前响应的静态目录；章节链接必须为安全 HTTP(S)，按文档 URL 解析、去重并保留规则顺序。结果存入有界进程内 session，不保存原始 HTML/Cookie/账号信息。
- 正文：只有主框架 URL 精确命中已净化目录 allowlist 才提升为章节导航。章节页面 DOM 再按该章节实际 URL 的 Host 选择小说 contentRule，静态安全 fragment 通过 `CssChapterContentParser` 转为 ChapterContent，存入 detail+chapter session；解析成功后启动 `BadcatWapReaderActivity`。
- Canvas：WAP reader 仅从 session 消费结构化正文，复用现有 Canvas layout/projection、图片请求上下文、链接与文档锚点；相邻章节只请求目录中已允许的确切 URL，复用 AnalyzeUrl 并执行 WAP CookieStore/登录头隔离及 redirect 凭据作用域限制。不恢复正文 WebView，不创建 Room/书源持久化或第二套阅读器。
- 与 Legado 书源链严格分开：WAP 路径由搜索 bundle + 浏览器 DOM 页面 + Host PPRule 驱动；Legado 路径仍由 ReadingEngine/BookSource/JsSourceBook 自己请求并按已验证的原始响应边界执行 PPRule。两者不共用页面解析调用链，不把 WAP 搜索脚本当作正文规则。
- 新增 `BadcatWapProductionChainContractTest`，锁定网页搜索入口、bundle 显式加载/受限注入、bridge 选中结果与目标页面绑定、详情/目录 Host 解析、章节 allowlist/正文解析及 Canvas handoff 的真实生产接线。测试源码 NOT RUN。
- 本轮未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、总完成清单、原版 APK/DEX/原始数据。
- 仍未通过真实站点 fixture/设备验收证明所有 Host 的页面动态加载与 PPRule 命中；当前小说语义仍限于已恢复的单响应静态 pageRule。未恢复的 URL 转换/Referer 语义不得推断。
- 下一条第五类专属编号：21。


# 第五类专属编号 21｜WAP PPResponse helper 脚本字段映射纠错（2026-12-30）

- 基线 main：`913b9f7f1c7b8a091d1983c383db01243e398687`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 按当前仓库的 `BadcatPpRuleProtoDecoder` 和 `BadcatPpRuleProtoDecoderTest` 复核原版 PPResponse 顶层 wire schema：field 7 = varint `ppRuleVer`；field 8 = `bookDetailScript`；field 9 = `jsLibScript`。现有 decoder test 已分别构造并断言 7/8/9 三个字段。
- 之前把 2,379-byte `secondary-script.js` 标成 field 7 是元数据错误。其内容是 btoa/atob、base64、UTF-8、globalmatch helpers；本轮将其元数据归类改为 field 9 `jsLibScript`。保留现有文件名以避免无意义资源路径迁移。
- field 8 `bookDetailScript` 与 field 9 `jsLibScript` 是不同字段；field 8 当前没有独立打包资产。不得将 field 9 polyfill 伪装成 bookDetailScript。
- 本条提交时尚未恢复 field 9 helper 的原版调用点；该阶段性结论已由编号22对只读业务 DEX 的调用点审计修正。field 9 helper 不注入 WAP 搜索页或详情页，field-4 bundle 的生产注入保持不变。
- 修正 `search-bundle.properties`、第五类历史记录对应字段表述、原版证据文档、quick-start 和五类任务索引；第五类类别定义恢复为小说/漫画/视频全域，但本阶段按用户明确要求只执行小说，漫画/视频不接入。
- 新增 `BadcatWapSecondaryScriptAssetTest`，检查字段元数据、asset byte count、SHA-256 与 helper 内容标记；现有 decoder test 覆盖 field7/8/9 wire mapping。新增测试源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：22。


# 第五类专属编号 22｜PPResponse field8/9 原版 DEX 消费链审计（2026-12-30）

- 基线 main：`ec7379a8d25f917a8f03e7fe98e0a7574f93e4e4`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 证据来源：只读检查用户 Library 中的 `com.hhm.verticalsearch.zip`（19,708,863 bytes，SHA-256 `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`）。仅提取到工作目录分析，未回写/修改原 DEX。关键业务 DEX：classes4.dex SHA-256 `0d33bc1d0153f9b4fb7255731b0461af25dbe87a628200dba24e2341a6c56e05`；classes5.dex SHA-256 `35ec662a215c83fc66c3c52a81ab998af96f2fd91ea76c0c9c0db450d8ca6114`；classes6.dex SHA-256 `76b83f3f1aadce9cf1b45fdb654905e951d8e3214bacb7af6232c9b1e0db416a`。
- field 9 `jsLibScript` 并非“没有原版消费者”：`TransEngine.a(PPResponse)`（classes4.dex，method index 9227，code offset `0x25ca84`）在 code-unit offset 514 调用 `PPResponse.getJsLibScript()`，并把返回值写入 TransEngine 的字符串字段 `h`；`TransEngine.getJsLibScript()`（method index 9230，code offset `0x25cfd0`）通过读锁返回该字段。
- Rhino 预置链：`La/b/a/b/a.<clinit>`（classes5.dex，method index 60，code offset `0x2e30d4`）读取 `TransEngine.getJsLibScript()` 并缓存到静态字段 `a`；`La/b/a/b/a.a(Context, Scriptable, String)`（method index 61，code offset `0x2e30f8`）将缓存脚本交给 Rhino `Context.evaluateString`，随后定义 `getSensUrlJs` / `getSensHtml` 包装函数。这里是 Rhino 脚本上下文预置，不是 WebView 的 `evaluateJavascript` 注入。
- 实际业务入口：`La/b/a/a/a.a(String, String)`（classes5.dex，method index 10，code offset `0x2e13f4`）建立 Rhino Context/standard scope，调用上述预置器，再执行 JS；`TransEngine.transComicContent()`（classes4.dex，method index 9247，code offset `0x25d77c`）在 contentRule 的 `pageJsForSingleHtml` 分支调用该 JS runner。由此确认 field 9 helper 被原版 TransEngine 的脚本执行链消费，至少明确落在漫画单响应 JS 路径。
- 小说边界：`TransEngine.a(PPResponse)` 对 `DATA_TYPE_NOVEL` 的分支读取小说 `contentRule.pageRule`；`TransEngine.transContent()` 走 `La/b/a/a/f` 的规则提取调用，不调用上述 Rhino runner。小说分支没有 field 9 helper 执行调用点。field 9 虽然在原版共用 TransEngine 中有真实消费者，但不能据此把漫画/视频 JS 语义接到当前小说链。
- field 8 `bookDetailScript`：对全部六个业务 DEX 的 getter 调用点进行指令级扫描，`PPResponse.getBookDetailScript()` 与 `JsScriptResponse.getBookDetailScript()` 没有生成 protobuf 类之外的业务调用者；可见引用仅是生成类自身 getter/builder/clear/serialized-size/writeTo。当前没有证据表明原版小说详情链消费该字段，也不把它打包或执行。
- 与 WAP 搜索链区分：field 4 是四搜索引擎 WAP bundle；field 9 是原版 TransEngine/Rhino helper。field 9 不注入 WAP 搜索页、小说详情页，也不注入新 App 的 Legado 书源 JS scope。固定上游 `JsSourceEngine.buildScope()` 以书源 `mainJs` 构建其独立 scope，field 9 不属于该上游契约。
- 修正 task14 的历史字段笔误，并将 task21“尚未找到 field9 消费者”标注为当时阶段性结论；更新当前 quick-start 与原版证据文档。将资产回归断言从宽泛的非空改为明确断言 WAP bundle 是 field 4，避免字段混淆。
- 测试源码已更新但 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收。未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：23。




# 第五类专属编号 23｜JS 书源原始响应探测与旧正文回退共用一次脚本作用域（2026-12-30）

- 基线 main：`636ab40d684f3d2cda575caed07e67efd0a719e8`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：编号19新增的 `getContentResponse` opt-in 探测与原有 `getContent` 回退分别创建 `JsSourceEngine` 并调用 `buildScope()`。固定上游与当前实现均在 `buildScope()` 中执行书源 `mainJs`；当旧书源没有 `getContentResponse` 时，一次章节读取会执行两次 `mainJs`。这可能重复主脚本顶层请求/状态副作用，违反“不增加请求、不改变旧 JS 生命周期”的兼容边界。
- 修复：`JsSourceEngine.callOptionalFunctionOrFallback()` 在同一个 scope 中先判断可选函数；存在则仅执行 `getContentResponse`，缺失则在同一 scope 执行 `getContent`。`JsSourceBook.getContentOrRawResponseAwait()` 将两种结果封装为互斥类型；`WebBook.getContentAwait()` 只调用该统一入口，按结果走原始 HTML PPRule 或旧字符串正文。卷目录/书籍详情等不允许 raw HTML 的场景显式禁用可选入口，仍只执行一次旧函数；原卷目录短路行为、BookHelp save-token/cache owner 和单次持久化保持不变。
- 错误边界：可选函数存在但返回协议无效时仍 fail closed，不执行旧 `getContent` 重试；旧函数缺失仍抛出原明确缺函数错误；旧书源返回字符串不推断为 HTML。
- 新增/更新源码 contract 回归，检查单一 `buildScope`、可选/回退函数共用 scope、WebBook 不再二次创建旧 JS 调用以及原有缓存保存顺序。测试源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：24。


# 第五类专属编号 24｜移除绕过统一 PPRule 入口的孤立 JS 正文方法（2026-12-30）

- 基线 main：`a286ee228db02901cf5c3799a12956ba68b7387d`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用点审计：当前 main 的生产章节入口为 `WebBook.getContentAwait()`，其 JS 分支只调用 `JsSourceBook.getContentOrRawResponseAwait()`，并按 `RawNovelHtml/LegacyText` 结果分别进入小说 PPRule 或旧字符串兼容路径。仓库代码搜索未发现任何 `JsSourceBook.getContentAwait()` 调用者。
- 缺口：`JsSourceBook` 仍保留一份公开的旧 `getContentAwait()`，它会直接执行 `getContent` 并独立处理保存；该孤立入口绕过类型化原始响应协议与统一 WebBook cache-token owner，容易被后续调用误接回第二条正文执行路径。
- 修复：删除无调用者的旧 JS 正文入口及其专属 `BookHelp` import；保留 pinned Legado 必需的 JS 搜索/详情/目录/批量方法。所有 JS 单章正文继续唯一经过 WebBook 的统一入口；旧书源仍由同一 scope 中的 `getContent` 回退，显式 raw HTML 仍由 `getContentResponse` 处理，不增加请求或改变 batch 合同。
- 回归源码更新：检查 JS 书源统一入口存在、旧独立入口已删除、WebBook 只使用统一类型化 dispatch，并继续锁定 save-token/cache owner 顺序。测试源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：25。


# 第五类专属编号 25｜JS 批量正文与原始 HTML PPRule 协议边界审计（2026-12-30）

- 基线 main：`83ed926e77a99083d2a195f510e544a6c134ecac`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 沿 pinned 上游与当前生产调用链复核：JS 单章入口使用 Badcat 可选 `getContentResponse(chapter, book, nextChapterUrl)`，要求版本化 envelope 和最终 HTTP(S) URL；JS 批量入口仍遵循 Legado 原有 `getContentBatch(chapters, book)` + `java.cacheContent(chapter, content)` ABI。pinned `JsExtensions.cacheContent` 的 content 参数是 String，BatchContentContext 在回调中应用 ReplaceRule 并立即按请求 token 保存；该 ABI 不携带最终响应 URL，也没有类型化原始 HTML 阶段标识。
- 结论：不得把批量 `cacheContent` 字符串猜成 HTML，也不得在保存后再包装成 HTML运行 XPath。已通过离线源码 contract 回归锁定批量接口仍是 LegacyText；普通 JS 单章 opt-in PPRule 与批量缓存路径保持语义隔离。
- 明确未闭合边界：JS 书源若通过 `getContentBatch` 回存章节，其批量结果当前不进入 Badcat 原始 HTML PPRule；未回存章节回退到单章入口时，才可使用 `getContentResponse`。要让批量也支持 PPRule，需另行设计带 chapter identity、final URL、raw HTML 的版本化批量响应协议，并在 BatchContentContext 的 token/save owner 内先完成 PPRule 再持久化；本条不伪造该能力、不改变 pinned Legado ABI。
- 新增 contract 测试源码检查批量 JS 仍经 `callContentBatch/cacheContent(String)`，且没有原始 HTML 协议解析；测试 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：26。


# 第五类专属编号 26｜JS 批量原始 HTML 类型化响应接入小说 PPRule（2026-12-30）

- 基线 main：`d0ae51b9224f9e51dc5a4c9d14eb0274b88e09a6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增可选 JS 批量入口 `getContentBatchResponse(chapters, book)`，返回 `{ protocol: "badcat.pprule.raw-html-batch.v1", chapters: [{ chapterIndex, bookUrl, html, url }] }`。每项必须明确提供书籍/章节身份、未经正文提取的原始 HTML 与该次响应最终 HTTP(S) URL；旧单章协议及 LegacyText 语义不变。
- `JsSourceEngine.callContentBatch` 在同一个 scope 中优先探测新入口，缺失时才执行旧 `getContentBatch`；`mainJs` 只执行一次。新入口存在但 envelope 无效时 fail closed，不运行旧入口重试。
- Kotlin 端完整校验协议、字段类型、整数 chapterIndex、唯一 index、URL/HTML、256 项上限与 16 Mi 字符总上限；随后对所有条目按 `(bookUrl, chapterIndex)` 做整批身份预检，全部通过才开始净化。
- 类型化入口运行期间禁止混用旧 `java.cacheContent` 即时字符串写入；书籍 URL、书源 URL、章节 index 均以批次开始时快照校验，避免 JS 可变模型改写缓存 owner。所有 Host 小说 PPRule 选择、安全 fragment 提取和 anchor-preserving 格式化先全部完成，再在 BatchContentContext 原请求 token 生命周期内通过专用 typed save 复用原 ReplaceRule、BookHelp 持久化和 savedIndexes owner。finally 在净化/保存完成后释放 token。
- 旧 `java.cacheContent(chapter, content: String)` 与 pinned Legado ABI 完全保留；旧 `getContentBatch` 字符串仍不推断为 HTML。未回传章节继续单章回退；WAP 与 Legado 两条小说链保持独立。
- 新增协议解析、重复身份/危险 URL/非整数 index/超限拒绝及生产调用顺序回归源码；测试 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：27。


# 第五类专属编号 27｜JS 类型化批量入口与 maxBatchSize 配对注册（2026-12-30）

- 基线 main：`65f3863e5672982035f68564f4678bcdf8c651c1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 编号26已把 `getContentBatchResponse(chapters, book)` 接入 `JsSourceEngine` 与 `JsSourceBook`，但继续沿 pinned Legado 的 `JsSourceConfig.extract()` 审计发现导入/保存配置校验仍只接受 `getContentBatch`。因此仅声明新类型化入口和 `config.maxBatchSize` 的书源会在配置抽取阶段被错误拒绝，生产调度无法到达编号26的类型化批量处理器。
- 修复 `JsSourceConfig` 的批量函数配对检查：`config.maxBatchSize` 可与旧 `getContentBatch` 或 Badcat 扩展 `getContentBatchResponse` 任一配对；两者同时存在时类型化入口优先，保持旧入口 ABI 不变。任一批量入口未声明 `maxBatchSize` 时仍拒绝，声明了 `maxBatchSize` 却没有任一入口时仍拒绝。
- 以独立纯校验函数覆盖四种边界：legacy only、typed only、两者并存、typed 缺少 maxBatchSize、maxBatchSize 缺少函数。实际生产配置抽取调用该校验函数，不仅是测试壳。
- 继续保持旧 Legado `getContentBatch/cacheContent(String)` 兼容；不改变批量协议、PPRule 执行、缓存 token/save owner 或单章回退行为。
- 新增回归源码；NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：28。


# 第五类专属编号 28｜隔离 JS 批量书源 mainJs 预执行与类型化缓存模式（2026-12-30）

- 基线 main：`522487d6541b518f7264f7fd821ab0cd87f81078`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对编号26/27 的生产批量调用链继续审计：`JsSourceEngine.callContentBatch()` 原先先把 `BatchContentContext` 暴露给 `java.cacheContent()`，再调用 `buildScope()`；而 `buildScope()` 会先执行书源 `mainJs`。因此 typed batch source 的顶层预执行代码若调用缓存桥，会在 `enableTypedRawResponseMode()` 之前通过旧字符串 ABI 写入，绕过“类型化 raw HTML 批次禁止混用 legacy cacheContent”的边界。
- 修复 dispatch 生命周期：先在没有活动 batch context 的情况下执行一次 `mainJs` 并解析 typed/legacy 入口；确认所选批量函数存在后，才向所选函数暴露 batch context。typed 模式在执行 `getContentBatchResponse` 函数体之前启用；legacy 模式仍在旧 `getContentBatch` 函数体中使用原 `java.cacheContent(chapter, content: String)`。无批量入口时不暴露缓存桥，异常/返回后均在 finally 清除 engine context。
- 不改变同一 scope/mainJs 单次执行、typed 优先级、旧 ABI、协议校验、PPRule 提取、请求开始 token、持久化 owner、未回传章节单章回退或 WAP 独立链路。
- 扩展生产调用顺序 contract，锁定 `buildScope` 与入口选择发生在 batch context 暴露之前，且 typed mode 必须先于 typed 函数 eval。回归源码 NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据或全项目完成清单。
- 下一条第五类专属编号：29。


# 第五类专属编号 29｜类型化批量保存取消边界与失败章节回退（2026-12-30）

- 基线 main：`cf0f1fbcb4db2407db38467edf4d157964cd0d99`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。上游原始 JS 批量 ABI 仍是 `getContentBatch(chapters, book)` + `java.cacheContent(chapter, content: String)`；本任务仅修复 Badcat opt-in typed raw-HTML 扩展的提交边界，不改变旧 ABI。
- 生产链缺口：`JsSourceBook.getContentBatchAwait()` 先完成整批 PPRule 提取，再逐章执行 `ensureActive()` 和 typed save；取消若发生在中途会留下已保存前缀。单章 typed save 返回 false 还会直接抛错，导致已失败章节不能通过批量返回值进入普通单章回退。生产上游 `LegadoBookContentProcessor.processBatch()` 会把批量返回的 missing chapter index 合并回调用方的单章处理队列。
- 修复：`BatchContentContext.saveTypedRawResponseContents()` 在写入前统一检查取消状态、书籍/书源身份、唯一章节身份、请求 token，并预先应用 ReplaceRule；全部准备完成后进入无挂起点、无逐项取消检查的同步提交区。取消在提交开始前生效则零写入；提交过程中到达的取消不会打断写入前缀，全部章节都会被尝试，方法返回后调用方仍通过原协程取消检查终止后续流程。
- 单章保存返回 false（包括请求 token 已过期/AtomicFile 写入失败）只把对应章节留在 `missingChapters()`，其余章节继续保存；调用方据此只对失败/未回传章节执行普通单章回退，不把整批已成功章节重复下载。整批协议/身份/PPRule 提取失败仍发生在提交前，保持 fail closed 且不产生部分正文写入。
- 新增可注入的生产保存回调边界，回归源码覆盖：中途取消不会中断同步提交、提交前取消零写入、单章保存失败仅保留该章进入 fallback。未承诺跨多个章节文件的事务级原子回滚；每章仍由现有 BookHelp ContentSaveToken + AtomicFile 独立保护。
- 回归源码 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收。未修改 workflow、全项目完成清单、原版 APK/DEX/原始数据；未访问停用服务器或外部网站。
- 下一条第五类专属编号：30。


# 第五类专属编号 30｜JS 批量入口缺失时统一关闭、取消检查与安全回退（2026-12-30）

- 基线 main：`5538e5c5eff6819e7eac03b06f93a4ab42533385`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 沿 pinned 上游 `JsSourceBook.getContentBatchAwait()` 与 Badcat 加强后的 `BatchContentContext` 对照发现：Badcat 入口在 `call.exists == false` 时于 try 内直接 `return chapters`。虽然 finally 会释放 token，但该提前返回跳过 finally 之后统一的 `coroutineContext.ensureActive()` 和 `batchContext.missingChapters()`。这会把已取消的批量请求误当成可继续单章回退，并把 Rhino 可见的原始章节对象直接交给回退流程，绕过 context 已有的身份恢复与脱离回调引用的副本边界。
- 修复：缺少 typed/legacy 批量函数时只记录回退日志，不在 try 内返回；统一经过 finally 关闭 BatchContentContext 并释放请求 token，再执行协程取消检查，最后通过 `missingChapters()` 返回稳定回退副本。正常 legacy/typed 分支保持不变；若 mainJs 在未定义批量入口时取消请求，取消会在回退列表返回前正确传播。
- 新增生产调用链 contract，锁定缺失入口分支不直接返回原 chapters，且 context close → ensureActive → missingChapters 顺序不可回退。固定上游原始批量 ABI 和函数缺失时的回退语义不变，仅修复 Badcat 扩展上下文的统一收尾边界。
- 回归源码 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收。未修改 workflow、原版 APK/DEX/原始数据；未访问停用服务器或外部网站。
- 下一条第五类专属编号：31。


# 第五类专属编号 31｜限制 JS 原始响应最终 URL 的解析资源边界（2026-12-30）

- 基线 main：`1dbd5a11e9107596e3caa1b61373c326de47ae4d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查编号19/26以来的 JS 单章/批量 raw-HTML envelope：HTML、批量条目数和批量总字符数已有上限，但每条最终响应 URL 直接进入 `java.net.URI(rawUrl).normalize()`，没有独立长度限制；URI 也允许保留超出 TCP 端口范围的数值端口。恶意或损坏书源可用接近 envelope 总上限的 URL 字段触发不必要的 URI 解析/分配，或让不可用端口进入 Host 选择。
- 修复：单章和批量共用的最终 URL 解析入口在 URI 解析前限制 URL 长度为 16 KiB；只接受未指定端口或 1–65535 范围内的端口。继续拒绝非 HTTP(S)、无 host、userinfo URL；正常 HTTP(S) 路径/query 与最大合法端口保持原样，Host 规则仍只按最终响应 URL 选择。
- 新增单章与批量 envelope 共用边界回归：超长 URL、端口 0、端口 65536 均拒绝；端口 65535 接受。未更改 pinned Legado 的旧 `getContentBatch/cacheContent(String)` ABI，也不改变 WAP 或普通 Legado 请求路径。
- 回归源码 NOT RUN；未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收。未修改 workflow、原版 APK/DEX/原始数据；未访问停用服务器或外部网站。
- 下一条第五类专属编号：32。


# 第五类专属编号 32｜限制 JS 单章原始响应 envelope 的解析前总长度（2026-12-30）

- 基线 main：`17afe54b1ddeb548c5ad9e50915c9c8f67fee910`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：编号19/31 已分别限制 HTML 字段和最终 URL，但单章 `getContentResponse` 的 JSON 字符串在 `GSON.fromJson` 前没有 envelope 总长度限制。字段级 HTML 上限是在 JSON 对象分配/解析后才检查，超大附加字段或异常转义输入仍可先消耗大量解析内存。批量入口已有 64 Mi 字符总 envelope 上限，单章入口缺少同等的解析前资源边界。
- 修复：单章 raw-HTML envelope 在空白扫描和 JSON 解析前限制为 32 Mi UTF-16 字符；批量 envelope 也先执行 64 Mi 长度门禁，再扫描空白。避免超大字符串先被 isBlank() 全量扫描。单章上限为 4 Mi HTML 字段按最坏 `\\uXXXX` 转义膨胀（约 6 倍）及 URL/元数据留出空间。超限直接 fail closed，不进入 Gson 对象构建、Host 选择或正文持久化。既有 HTML 4 Mi、URL 16 Ki、HTTP(S)/Host/userinfo/端口校验继续生效；批量协议 64 Mi 上限不变。
- 实际调用链仍是 `WebBook.getContentAwait → JsSourceBook.getContentOrRawResponseAwait → parseBadcatJsRawNovelHtmlResponse → BookContent.analyzeJsRawNovelContent → BookHelp.saveContent`；仅收紧解析入口，不改变 JS scope/mainJs 次数、旧字符串 ABI、批量 typed 协议、缓存 token/save owner 或 WAP 独立链。
- 新增回归源码覆盖超大单章 envelope 拒绝，并静态断言长度门禁位于 Gson 解析之前。测试未运行；未启动 CI、构建/APK 或设备验收。未访问停用服务器/外部网站，未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：33。

# 第五类专属编号 33｜批量响应逐项限额并移除 JSON 二次序列化/解析（2026-12-30）

- 基线 main：`ea8d2f6e7cc254c16d6f8b17bd213c3042c2552d`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：批量 envelope 虽有限制 64 Mi 总长度、256 项和 16 Mi HTML 累计量，但逐项 HTML 在进入单章 4 Mi 上限前，会先被复制进临时 `JsonObject`、再次 JSON 序列化，再交给单章 parser 二次解析。一个超过单章 4 Mi 上限、但仍低于批量累计上限的条目，会触发不必要的多份大字符串/JSON 树分配后才被拒绝；批量路径还重复解析每个条目。
- 修复：抽出共享的 raw HTML/最终 URL 验证构造入口。单章 parser 在解析 JSON 后调用该入口；批量 parser 对每项先检查非空和 4 Mi 单项 HTML 上限，再累加 16 Mi 总量，并直接调用共享入口校验 URL、HTTP(S)、Host、userinfo 与端口。删除临时 JsonObject、GSON.toJson 和单章 parser 二次调用；累计字符数改为 Long，避免累加溢出。
- 真实调用链不变：`JsSourceBook.getContentBatchAwait → parseBadcatJsRawNovelHtmlBatchResponse → BookContent.analyzeJsRawNovelContent → BatchContentContext.saveTypedRawResponseContents`。旧 `getContentBatch/cacheContent(String)` ABI、单章协议、缓存 token/save owner、WAP 链均不变。
- 新增回归源码覆盖批量单项 HTML 超限拒绝，并静态锁定批量解析器直接调用共享校验入口、不再构造并二次解析临时 JSON。测试未运行；未启动 CI、构建/APK 或设备验收。未访问停用服务器/外部网站，未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：34。

# 第五类专属编号 34｜JS 类型化原始响应先做结构化限额，避免无界 JSON 往返（2026-12-31）

- 基线 main：`928cca18b878176b0ae38a4f4042b0b28a8bf6a2`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：编号31–33虽然已在 GSON 解析后约束最终 URL、envelope、逐项 HTML 和累计 HTML，但 JS 类型化入口在到达这些限制前，`JsSourceEngine.normalizeJsResult()` 已先对整个 Rhino NativeObject/NativeArray 执行 `JSON.stringify`。恶意/异常 JS 返回对象可在长度门禁前制造大 JSON 字符串及转义膨胀；随后 parser 又构建一棵 GSON JsonObject 树，造成重复峰值分配。
- 修复：单章 `getContentResponse` 和批量 `getContentBatchResponse` 对 Rhino Scriptable 返回对象增加专用结构化解析：在 Rhino context 内只读取 allowlist 字段；先限制 batch 项数、每项 bookUrl/URL/HTML 长度及累计 HTML，再构建 Kotlin typed response。对象返回不再经过 JSON.stringify/GSON 二次解析；显式返回 JSON 字符串的兼容形式仍使用原 bounded JSON parser。
- JS dispatcher 仅在 typed 函数分支保留原始 Rhino 值；旧 `getContent()` 与旧 `getContentBatch()` 仍按原 Legado 字符串归一化 ABI。没有改变 mainJs 单次执行、函数优先级、Host 选择、PPRule→ReplaceRule→token-owned save、失败章节回退或 WAP 独立链。
- 回归源码新增 Rhino 对象单章/批量解析、超限 HTML 早拒绝及 dispatcher 原始值保留检查；NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：35。


# 第五类专属编号 35｜批量原始响应解析期间响应协程取消（2026-12-31）

- 基线 main：`cdf5e177e0bafb757ec87ccfd3d777a0c35e45e2`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号34的 Rhino 结构化批量解析仅在进入 `withBadcatJsValueContext` 时检查一次协程取消；JSON 字符串解析也没有把调用方协程状态传入逐项遍历。取消若在批量解析进行中到达，剩余项目仍会继续读取、转换和校验。
- 修复：批量 JSON parser 增加可选 CoroutineContext，解析前与每项处理前调用 `ensureActive()`；typed String/CharSequence 路径传递原上下文；Rhino NativeArray 遍历也逐项检查。取消作为 CancellationException 传播，不会被转换成协议无效、空列表或普通章节回退。
- 不改变 64 Mi envelope、256 项、4 Mi 单项 HTML、16 Mi 累计 HTML、最终 URL 限制；不改变单章响应、旧 `getContentBatch/cacheContent(String)` ABI、PPRule/ReplaceRule 顺序、BatchContentContext token/save owner 或 WAP 独立链。
- 新增回归源码覆盖已取消 Job 对 JSON 与 Rhino typed 两种批量入口的传播，并静态锁定两种遍历的逐项取消检查。NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：36。


# 第五类专属编号 36｜单章与批量 raw-HTML envelope 的可取消解码（2026-12-31）

- 基线 main：`7799d1b8b51f4b58f7c41b7e2622fd0867cf176a`；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号35为批量 JSON/Rhino 列表逐项遍历增加取消检查，但 Gson 仍先将最多64 Mi字符 JSON 一次性构造成完整 JsonObject；解析过程中没有协程检查。单章 parser 未接收 CoroutineContext，单章 Rhino 对象字段读取也缺少字段边界检查。取消可能在较大的单章/批量 envelope 解码或空白扫描期间延迟。
- 修复：单章 JSON parser 增加可选 CoroutineContext；单章与批量 JSON 统一通过 `BadcatCancellationCheckingReader` 交给 Gson，每次 Reader buffer read 前检查 `ensureActive()`，解码结束后再次检查。取消异常原样传播，其他 JSON 解码错误仍 fail closed。受限 envelope 的空白扫描每4096字符检查一次取消。单章 Rhino String/CharSequence/Scriptable 路径在展开和字段读取边界检查取消；批量 Rhino 字段读取共用相同的上下文感知读取。
- 不改变32 Mi单章/64 Mi批量 envelope、4 Mi HTML、16 Ki URL、256项/16 Mi累计 HTML上限；不改变旧 `getContent()/getContentBatch/cacheContent(String)` ABI、JS scope/mainJs次数、PPRule/ReplaceRule顺序、BatchContentContext token/save owner、失败章节回退或WAP独立链。
- 新增回归源码：已取消 Job 的单章 JSON/Rhino typed 入口传播；Reader 首次读取后取消、后续 buffer read 立即传播；源码 contract 锁定单章/批量共用取消感知 Reader 和可取消空白扫描。NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：37。

# 第五类专属编号 37｜JS 类型化原始响应 CharSequence 展开期间响应协程取消（2026-12-31）

- 基线 main：`5ca9b2e37b3e7e74138caf208eddfe061ce78d79`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号36已让 JSON Reader 解码与空白扫描响应协程取消，但类型化 JS 入口仍对非 String `CharSequence` 直接调用 `toString()`；Rhino `ConsString` 可能在单次不可取消的展开中处理最多32 Mi单章或64 Mi批量 envelope，Scriptable 字段的 html/url/bookUrl/protocol 也有相同问题。
- 修复：新增统一的有界 CharSequence 展开器，先检查字段长度，再按4096字符分块读取，每块前检查调用方 CoroutineContext；String 保持零复制直通。单章/批量 envelope 与 Rhino Scriptable allowlist 字段共用该入口；超限仍 fail closed，取消异常原样传播。
- 不改变单章32 Mi/批量64 Mi envelope、4 Mi HTML、16 Ki URL、批量256项/16 Mi累计 HTML边界；不改变旧 `getContent()/getContentBatch/cacheContent(String)` ABI、mainJs/scope次数、PPRule/ReplaceRule顺序、BatchContentContext token/save owner、失败章节回退或 WAP 独立链。
- 新增回归源码：模拟 CharSequence 在展开中途取消，分别覆盖顶层 envelope 与 Rhino Scriptable 字段，并锁定分块展开入口；NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：38。

# 第五类专属编号 38｜修正 Rhino ConsString 分块复制仍触发全量 flatten 的取消漏洞（2026-12-31）

- 基线 main：`dcb09da96c3aa82705de219725dbba10cfe62d06`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；固定 Rhino fork：`mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a`，打包版本 `org.htmlunit:htmlunit-core-js:5.3.0-legado.4`。
- 编号37复核发现其分块循环对 Rhino `ConsString` 仍不具备实际取消能力：固定 fork 的 `charAt()` 与 `subSequence()` 均先调用 `flatten()`，第一次索引访问便会同步展开整棵拼接树，取消检查无法介入。
- 修复：对固定 fork 的 `ConsString` 不再调用 `charAt()/subSequence()/toString()`；通过其私有 `left/right` rope 字段显式深度优先遍历，叶片仅接受 String，并按4096 UTF-16字符分块复制、每块检查 CoroutineContext。独立限制 rope 节点访问最多1,000,000，异常结构/反射失败/超限均 fail closed；普通非 ConsString CharSequence 仍走有界索引读取，String 零复制。
- 增加 R8 keepclassmembers 规则，固定 fork 字段名，避免 release shrinker 重命名反射读取字段。
- 新增真实 Rhino `ConsString` 回归源码：顶层单章 JSON envelope、批量 JSON envelope、Scriptable html 字段解析后仍保持未 flatten；通过可取消 Job 代理模拟遍历中途取消，确认 CancellationException 传播且原 rope 未被 flatten。
- 不改变32 Mi单章/64 Mi批量 envelope、4 Mi HTML、16 Ki URL、256项/16 Mi累计 HTML、旧 Legado JS 字符串 ABI、JS scope/mainJs 次数、PPRule/ReplaceRule 顺序、BatchContentContext token/save owner、失败章节回退或 WAP 独立链。
- 回归源码已补，NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：39。

# 第五类专属编号 39｜小说 PPRule XPath/DOM 解析取消传播与遍历边界（2026-12-31）

- 基线 main：`6dd57e80780990d0a50137d14961098bf7f92f97`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：小说 PPRule XPath 选择、TransUtils 文本递归、安全 fragment 节点/属性/链接扫描同步执行且未接收请求 CoroutineContext；更关键的是 `catch (Exception)` 会将 `CancellationException` 包装成普通 `EngineResult.PARSE`，使调用方误判为解析失败或 fallback。
- 修复：小说标量、目录元素、正文 HTML/文本、安全 fragment API 增加可选 CoroutineContext；在解析/选择前后、节点/文本递归、属性与链接逐项遍历边界检查 `ensureActive()`。相关 catch 显式先重抛 CancellationException；其他解析异常分类不变。
- WAP 详情身份、目录和正文保持独立 WAP 调用链并传递 WAP context；Legado 普通详情/目录/正文、JS typed raw-HTML 正文分别传入所属请求 context。没有共享 WAP session、Cookie、Legado cache/token owner。
- 新增已取消 Job 传播、安全 fragment 属性遍历中途取消、regex 返回失败后取消传播与序列化后取消检查回归源码。
- 边界：Jsoup HTML 构建与 JsoupXpath 单次底层 parse/select 为同步库调用，不能由适配器硬抢占；调用前后检查取消，后续遍历逐项响应，不宣称库内部硬中断。
- 回归源码已补，NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：40。

# 第五类专属编号 40｜修复 PPRule 递归上下文遗漏与 WAP 解析末端取消窗口（2026-12-31）

- 基线 main：`0b47a373c143ba3a3f3d6d697f4553969b19d312`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号39将 TransUtils 文本递归 helper 改为三参数后，非 `p` 节点的普通递归分支仍调用旧双参数签名，导致 Kotlin 编译错误；WAP 作者规则调用遗漏 CoroutineContext，且书籍身份/目录在最后一个字段或元素完成后缺少最终取消检查。
- 修复：所有 TransUtils 子节点递归均传递原 CoroutineContext；WAP authorRule 使用与 bookNameRule 相同的请求上下文；书籍身份、目录遍历结束及 WAP 页面快照构建前执行最终取消检查。WAP 与 Legado 书源仍保持独立请求上下文和数据所有权。
- 新增回归源码：嵌套非段落节点文本递归中途取消；WAP 作者规则提取中途取消；目录最后一个选中章节处理后取消必须传播而不能返回成功。
- 固定上游 AnalyzeByXPath 复核：其 parse/getElements/getString 为同步 JsoupXpath 调用，不接受 CoroutineContext；本实现仅在调用边界与递归/逐项遍历边界响应取消，不宣称底层单次同步 XPath 运算可抢占。
- 回归源码已补，NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：41。

# 第五类专属编号 41｜补齐 XPath collection 取消传播与书籍作者请求上下文（2026-12-31）

- 基线 main：`e7e2b9b6810693be4a08f80340bec72a0677a67a`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号39/40 已在 PPRule 外层添加取消检查，但正文 HTML 与目录元素最终调用的 `XPathRuleEvaluator.evaluateNodes()` 没有接收 CoroutineContext；其内部 `catch (Exception)` 会把 XPath 选择期间抛出的 CancellationException 包装为普通 PARSE 失败。Legado 详情作者 PPRule 调用也遗漏当前请求上下文。
- 修复：XPath collection API 增加可选 CoroutineContext；在 payload 解析前后、每个组合 XPath 分支前后及结果返回前检查取消；内外 catch 均显式重抛 CancellationException。PPRule 正文 HTML 与目录元素调用传递各自请求上下文。BookInfo 作者提取现在与书名提取一致，使用同一详情请求上下文。
- 新增回归源码：XPath collection 选择后取消必须传播；小说目录 XPath 选择期间取消必须传播。保留普通 XPath 调用方的默认无上下文 ABI。
- 边界：固定 JsoupXpath 的单次同步 select 仍无法在其内部抢占；取消在选择调用返回后立即检查并传播，遍历组合分支之间也响应取消。
- 回归源码已补，NOT RUN。未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。
# 第五类专属编号 42｜建立离线 PPRule Host 索引并覆盖全部真实 Host 命中（2026-12-31）

- 基线 main：`72015e1133be65a26d2b73012c63163edb22d054`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。本项仅优化离线目录选择，不改变 Legado 规则执行契约。
- 缺口：1,583 条真实 Host 资产此前只在加载测试中核对总数；没有逐条证明每个 Host 均可通过生产 `selectForUrl` 命中其自身记录。每次详情、目录和正文查询还会重新线性扫描并规范化整个目录。
- 修复：`BadcatPpRuleCatalog` 在解码后一次性建立规范化 Host 索引，查询改为 O(1)；保留所有规范化冲突项，重复 Host 仍按原逻辑 fail closed。仍只做精确 Host 匹配，不增加通配符、父域继承或协议/端口/路径匹配。
- 扩展真实打包资产 Robolectric 回归：逐一遍历全部 1,583 条记录，通过实际 `selectForUrl(https://{host}/...)` 验证返回同一条目录记录，并检查 Host 原始条目唯一；既有合成重复规范化 Host 拒绝测试继续保留。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；回归源码已补但结果 NOT RUN。未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。两条小说净化链路、漫画/视频暂不接入的范围均不变。
# 第五类专属编号 43｜冻结 PPRule 目录公开条目快照，防止 Host 索引失同步（2026-12-31）

- 基线 main：`e772f38b238703a0c3a4d55ecf81cad4c7319c24`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号42增加了独立 Host 索引，但 `BadcatPpRuleCatalog.items` 仍直接暴露解码器持有的 Kotlin `List` 实例。调用方可将其强转为 MutableList 并修改，导致公开目录内容与构造时建立的 Host 索引不一致，破坏目录不可变快照契约。
- 修复：目录构造时复制条目列表并通过 Java `Collections.unmodifiableList` 暴露只读快照；Host 索引和 `items` 属性共同基于同一份冻结列表。原始 protobuf wire bytes 防御性复制和精确 Host/重复 Host fail-closed 语义保持不变。
- 新增回归源码：尝试将公开条目强转 MutableList 并清空必须抛出 `UnsupportedOperationException`；随后目录数量和原 Host 查询结果仍保持一致。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；回归源码已补但结果 NOT RUN。未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。两条小说净化链路及漫画/视频范围不变。
# 第五类专属编号 44｜隔离 PPRule 目录模型中的嵌套可变未知字段（2026-12-31）

- 基线 main：`57e0854f3813599275c703dbf48e735918e925b8`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号43只冻结 `items` 最外层 List。目录条目及其嵌套 `BadcatPpRule` 仍公开 `List<ByteArray>` 未知 protobuf 字段；调用方可改写数组内容，且 `selectForUrl` 直接返回内部模型引用，破坏“不可变离线快照”边界。
- 修复：目录内部先深复制条目及各层未知字段 ByteArray；`items` 和 `selectForUrl` 对外均返回脱离内部状态的深拷贝，未知字段列表使用只读包装。调用方可以修改自己拿到的数组副本，但不会污染目录缓存、Host 索引或后续查询结果。原始 wire bytes 仍独立防御性复制。
- 新增 contract 回归源码：分别修改条目级与嵌套规则级未知字段数组、尝试修改未知字段列表，并再次读取目录/Host 选择结果，验证原始未知字段字节保持不变。打包资产 Host 覆盖测试调整为比较精确 Host 内容而非跨快照对象引用身份。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/APK/设备验收；回归源码已补但结果 NOT RUN。未访问停用服务器或外部网页；未修改 workflow、原版 APK/DEX/原始数据。双小说链路边界及漫画/视频暂不接入范围不变。
- 下一条第五类专属编号：45。





# 第五类专属编号 45｜关闭离线 PPRule 资产输入流（2026-12-31）

- 基线 main：`a14e00d57f7e77f1ded015cfb1b915495320ee01`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：离线 `trans.proto.br` 由 AssetManager 打开后交给 Brotli 解码器；解码器没有关闭调用方传入的原始流，成功、摘要参数拒绝和解码异常等路径都可能遗留资源。
- 修复：解码器现在明确拥有传入的资产输入流，并通过 `input.use` 在所有返回路径关闭它；压缩/解压尺寸限制、SHA-256 校验和错误分类保持不变。
- 新增回归源码：跟踪输入流在成功解码、摘要参数无效和损坏 Brotli 输入三种路径均被关闭。
- 本项只修复离线资产资源生命周期；不改变 WAP 网页搜索与 Legado 书源两条独立小说链路，不访问停用服务器，不接入漫画/视频。未执行测试、构建、CI、API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：46。


# 第五类专属编号 46｜并发目录加载改用可取消协程互斥（2026-12-31）

- 基线 main：`30d2eb35ecec8add27862952bb9de6272809e7ef`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：目录 store 虽已将资产读取与解码放到 `Dispatchers.IO`，但冷缓存并发请求仍通过 JVM `synchronized` 竞争同一把锁。等待者会占住 IO worker，且等待 monitor 不响应协程取消；详情、目录、正文和 WAP 同时首次触发时可能形成不必要的阻塞线程。
- 修复：改用项目已有的 `kotlinx.coroutines.sync.Mutex.withLock`，保留 volatile 快速缓存命中、锁内二次检查、单次成功加载及失败不缓存/可重试语义；等待互斥锁的协程可按协程取消规则退出，不再阻塞 monitor waiter 线程。
- 新增并发回归源码：12 个 IO 并发调用同时冷启动目录加载，要求全部成功且返回同一个进程级目录快照；原有 1,583 个 Host 精确命中覆盖断言保留。
- 本项仅调整第五类离线目录加载同步方式，不改变两条小说净化链路、Host 匹配或资产解码语义；不访问停用服务器，不接入漫画/视频。未运行测试、构建、CI、API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：47。

# 第五类专属编号 47｜离线 PPRule Brotli 解码传播协程取消（2026-12-31）

- 基线 main：`479a9c19a31284c9051db8f20f46cc0819bec234`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号36/39已使上游响应解析、XPath/DOM 与 fragment 遍历支持请求取消，但离线 PPRule Brotli 资产解码仍是同步无上下文循环；其通用 `catch (Exception)` 会把 `CancellationException` 错误转换成普通 PARSE 失败。冷启动目录与 WAP bundle 加载因此无法在压缩读取/解压期间及时响应所属请求取消。
- 修复：解码 API 增加可选 `CoroutineContext`（默认空上下文，保持既有同步调用兼容）；压缩输入分块读取、Brotli 分块解压和摘要边界检查所属 Job；取消异常显式重抛。目录 Store 与 WAP bundle Store 从各自 IO 请求上下文传入 Job，WAP 的后续校验前再次检查取消。输入流仍由解码器 `use` 统一关闭，尺寸限制、摘要校验和既有错误分类不变。
- 新增 contract 回归源码：预先取消和输入读取期间触发取消两条路径均断言 `CancellationException` 原样传播，并断言输入流关闭。
- 本项只修复离线资产加载的协程取消边界，不改变 Host 选择、PPRule 语义或两条小说净化链路；不访问停用服务器，不接入漫画/视频。未运行 Gradle/JUnit/CI、API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：48。

# 第五类专属编号 48｜WAP 搜索 bundle 冷加载互斥支持协程取消（2026-12-31）

- 基线 main：`d79fa38d8eee8d3ef8379b32d693748df04ec55d`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号46已将 PPRule 目录 Store 的冷加载等待从 JVM monitor 改为可取消协程 Mutex，但 WAP 搜索 bundle Store 仍使用 `synchronized`。并发首次加载时等待者会阻塞 IO worker，且无法及时响应请求取消。
- 修复：WAP bundle Store 改用 `Mutex.withLock`，保留 volatile 缓存快速命中、锁内二次检查、成功后缓存、失败不缓存/可重试，以及现有 SHA-256、MD5、长度、UTF-8 和 injector marker 校验。
- 新增 Robolectric 回归源码：锁定冷加载互斥后启动等待者并取消，要求取消等待在时限内结束；测试隔离并恢复单例缓存状态。
- 本项仅统一第五类两个离线资产 Store 的可取消冷加载互斥，不改变 Host 选择、规则语义或两条小说净化链路；不访问停用服务器，不接入漫画/视频。测试、构建、CI、API28/API35、APK 和设备验收均未运行；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：49。

# 第五类专属编号 49｜PPRule protobuf 解码与目录构建传播协程取消（2026-12-31）

- 基线 main：9fc7c66ece5ee6cc1d8b781900c1a123114ea029；固定 Legado 上游仍为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：编号47使 Brotli 压缩读取/解压支持请求取消，但 protobuf decoder 的字段扫描、嵌套 group 遍历和 UTF-8 解码没有 CoroutineContext；通用异常捕获会将取消误分类为 PARSE。解码后的目录深拷贝和 Host 索引构建也缺少循环边界检查。
- 修复：decodeResponse/decodeRule、response/config/rule 解析、字段扫描、嵌套 group 跳过和 UTF-8 字符串解码增加可选 CoroutineContext；CancellationException 显式重抛。BadcatPpRuleCatalog.decode 接收并传递请求上下文，目录条目深拷贝、未知字段字节数组复制和 Host 索引构建逐项检查取消；目录 Store 将所属请求上下文传入 catalog。
- 新增 contract 回归源码：构造多字段 protobuf，在字段遍历过程中取消 Job，断言 CancellationException 原样传播。未运行测试。
- 不改变原始 wire schema、未知字段保留、大小/字段预算、Host 精确匹配或双小说链路；不访问停用服务器，不接入漫画/视频。测试、构建、CI、API28/API35、APK/设备验收未运行；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：50。

# 第五类专属编号 50｜PPRule Host 选择与规则快照复制传播协程取消（2026-12-31）

- 基线 main：`5dd34014e7a514a75dc8cb14afaa5be28aff1f33`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号49使 protobuf 解码、目录快照深拷贝和 Host 索引构建支持请求取消，但生产每次详情/目录/正文调用的 `selectForUrl()` 仍无请求上下文；其 IDN/URI 归一化和嵌套未知字段 ByteArray 防御性复制无法及时响应取消。
- 修复：`selectForUrl` 增加可选 CoroutineContext（默认空上下文，兼容同步调用），在 URL 归一化、URI/IDN 处理、歧义结果和规则深拷贝边界检查取消；Host 查找输入限制为16 Ki字符，超限按 INVALID_SOURCE 拒绝。
- 生产接线：普通 Legado 详情、目录、正文与 JS typed raw-HTML 正文，以及 WAP 详情、目录章节和 Canvas 章节加载均传递各自请求上下文；两条小说链路保持独立。同步更新生产调用链 contract 断言。
- 新增 contract 回归源码：超长 URL 拒绝；嵌套未知字段防御性复制期间取消，断言 CancellationException 原样传播。未运行测试、构建或 CI。
- 不改变精确 Host 匹配、重复 Host fail closed、未知字段保留或小说静态 pageRule 语义；不访问停用服务器，不接入漫画/视频。测试、构建、CI、API28/API35、APK/设备验收未运行；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：51。

# 第五类专属编号 51｜目录 Host 数量统计避免无用规则深拷贝（2026-12-31）

- 基线 main：`c196af6c83d388bf13339af566d8719d35ff8a2c`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：应用启动日志通过 `catalog.items.size` 获取 Host 数量；`items` 为保护不可变快照会深拷贝全部目录条目、嵌套规则和未知字段 ByteArray。启动仅需计数，却额外分配整份规则快照。
- 修复：目录增加只读 `itemCount` 元数据属性，直接返回内部不可变目录的条目数；`BadcatApplication` 启动日志改用该属性，不再为计数创建防御性快照。原 `items` getter 的深拷贝/只读契约保持不变。
- 新增 contract 回归源码：使用两条合成 Host 断言 `itemCount` 与公开快照条目数一致。未运行测试、构建或 CI。
- 本项只优化离线目录元数据读取，不改变 Host 匹配、规则内容、缓存生命周期或两条小说净化链路；不访问停用服务器，不接入漫画/视频。测试、构建、CI、API28/API35、APK/设备验收未运行；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：53。

# 第五类专属编号 52｜JS 类型化批量原始响应 JSON 流式限额（2026-12-31）

- 基线 main：`691c20cd49b359a38c43d94c58753da98ad39ba2`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：JS 书源显式 JSON 字符串批量响应虽然限制 64 MiB envelope、256 项和 16 MiB HTML 总量，但旧实现先通过 Gson 构造完整 JsonObject/JsonArray，再检查章节数量。大量极小章节对象可在被 256 项门禁拒绝前造成高额对象树分配。
- 修复：单章与批量 JSON 字符串协议改用取消感知 JsonReader 流式读取，只提取协议 allowlist 字段；未知字段通过 skipValue 跳过，不构建完整 JSON 对象树。批量章节逐项解析，遇到第257项时在读取该项对象前立即 fail closed；章节唯一性、bookUrl/HTML/最终 URL 校验及累计 HTML 上限均在逐项过程中执行。重复协议字段 fail closed。
- 不改变 Rhino Scriptable typed 对象路径、64 MiB envelope、256 项、4 MiB 单章 HTML、16 MiB 批量 HTML、URL/Host 校验、PPRule/ReplaceRule/token-owned save 顺序、旧 getContentBatch/cacheContent(String) ABI 或独立 WAP 链。
- 新增超 256 项回归源码，并更新单章/批量取消感知 reader、逐项资源边界及调用顺序 contract 断言。测试源码 NOT RUN；未运行构建、CI、API28/API35、APK 或设备验收。未访问停用服务器/外部网站，未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：53。


# 第五类专属编号 53｜统一 JS 原始 HTML 单章与批量正文替换语义（2026-12-31）

- 基线 main：`64819e0a789890bb1afe6c07bbe5d760a9b197b0`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：JS 书源 opt-in typed raw-HTML 单章和批量路径都先执行 Host PPRule，但 `BookContent.analyzeJsRawNovelContent()` 只提取/格式化正文，没有执行书源 `ContentRule.replaceRegex`。批量 saver 又在 `saveTypedRawResponseContents()` 内额外执行 ReplaceRule，造成同一书源单章与批量结果不一致，且替换执行位置不统一。
- 修复：将 `bookSource` 传入统一 analyzer；完成 Host PPRule 提取后，以原始响应 HTML/最终 URL、章节和请求 CoroutineContext 初始化 `AnalyzeRule`，再按 Legado 正文规则语义执行 ReplaceRule。JS 单章与批量 typed raw-HTML 现在都通过同一 analyzer 完成 PPRule → ReplaceRule。
- 批量 typed saver 仅保存 analyzer 已处理内容，不再重复替换；保留其章节身份/token 预检与无挂起点同步提交。旧 `java.cacheContent(chapter, content: String)` / `saveContentLocked()` 路径仍调用 `applyContentReplace()`，不改变 Legacy ABI 与旧缓存保存语义。WAP 链路不变。
- 新增生产链 contract 回归源码，锁定单章/批量共用 analyzer、ReplaceRule 顺序、typed saver 不重复替换，以及 legacy cache 路径继续替换。测试源码已写入但 NOT RUN；未执行 Gradle/JUnit、构建、CI、API28/API35、APK 或设备验收。
- 不访问停用服务器或外部网页；不接入漫画/视频；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：54。


# 第五类专属编号 54｜JS 类型化原始响应支持国际化 Host 最终 URL（2026-12-31）

- 基线 main：`7b1964b75719147b8d4aba476a5d2d16ca84d0e2`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：类型化 JS 单章/批量原始 HTML 协议要求最终 HTTP(S) URL 用于离线 Host PPRule 路由，但 `java.net.URI.host` 对合法 Unicode 国际化域名返回 null，导致单章 JSON、批量 JSON 和 Rhino Scriptable 响应被错误拒绝；与离线 Host 目录已支持 IDN→ASCII 的能力不一致。
- 修复：新增统一最终响应 URL 规范化入口。ASCII Host 保持原有语义；Unicode authority 在无 userinfo、合法域名及有效端口条件下通过 IDNA STD3 转成 ASCII，再重新解析完整 URL，保留路径/查询/片段并执行原有路径规范化和端口范围校验。规范化入口传播请求协程取消；单章 JSON、批量 JSON 与 Rhino Scriptable 单章响应共用该校验入口。旧 JS 字符串 ABI 与 WAP 链路不变。
- 新增回归源码：覆盖国际化 Host 的单章 JSON、批量 JSON、Rhino Scriptable 三种协议形态、端口拒绝与预取消传播。测试源码已补，NOT RUN。
- 不访问停用服务器或外部网站；不接入漫画/视频；未修改 workflow、原版 APK/DEX/原始数据。未执行 Gradle/JUnit、构建、CI、API28/API35、APK 或设备验收。
- 下一条第五类专属编号：55。


# 第五类专属编号 55｜JS 类型化原始响应 IDN Host 长度与离线目录限制一致（2026-12-31）

- 基线 main：`0129134b21a8296ba7605ba46284b4d1ba7cbd43`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号54为 JS typed raw-HTML 最终响应 URL 增加 Unicode IDN → ASCII 规范化，但只检查 IDN 结果非空。离线 PPRule 目录对 DNS Host 另有 253 字符上限；过长的 IDN Host 因此可能先通过 typed envelope 解析，再在实际 Host 选择时才被拒绝，两个边界不一致。
- 修复：IDN 转换后按离线目录相同规则检查规范化 DNS Host 长度（去掉可选末尾根点后最多 253 字符）；保留 URL 中原有末尾根点，避免改变最终响应 URL 表示。无效/超长域名在 typed envelope 入口直接 fail closed。
- 新增回归源码：21 个合法 IDN 标签的 ASCII 结果长度在 253 字符以内时接受；22 个标签超过目录限制时拒绝。覆盖统一 parser 入口，适用于单章/批量 JSON 与 Rhino Scriptable。
- 不改变 ASCII Host、端口、路径、查询、片段、旧 JS 字符串 ABI、PPRule 选择语义或 WAP 独立链。测试源码已补，NOT RUN；未运行构建、CI、API28/API35、APK 或设备验收。未访问停用服务器/外部网站，未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：56。


# 第五类专属编号 56｜JS typed 最终 URL 对 ASCII 与 IDN DNS Host 统一执行目录边界校验（2026-12-31）

- 基线 main：`9e305c6a878f35a57bd502a9435a50f27900bb84`；固定 Legado 上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：编号55把 253 字符 DNS Host 上限放在 `uri.host == null` 的 IDN 分支内。ASCII DNS URL 的 `URI.host` 通常非空，因此即使 Host 超过离线目录的 253 字符上限，或含 STD3 禁止字符，也能通过 typed envelope；直到生产 `selectForUrl` 才被拒绝，单章/批量 typed 入口与离线目录的 Host 规范化契约仍不一致。
- 修复：IDN authority 仍只在 URI 无法识别 Host 时转换为 IDNA ASCII 并重建完整 URL；随后对最终 URI Host 统一执行 IDNA STD3 校验、去根点后的非空检查及 253 字符 DNS 上限。ASCII 与 Unicode DNS Host 因而共享同一边界；IPv6 字面量继续走独立 literal-host 分支，不套用 DNS 长度限制，并拒绝 URI zone identifier（与离线目录一致）。端口、路径、查询、片段、路径规范化和取消传播保持不变。
- 新增回归源码：ASCII DNS Host 253 字符接受、254 字符拒绝、末尾根点边界、STD3 下划线拒绝、IPv6 字面量接受及 zone id 拒绝；批量 typed envelope 的超长 ASCII Host 也在入口拒绝。已有 Unicode IDN 单章/批量/Scriptable 边界继续覆盖。
- 测试源码已补，NOT RUN；未运行 Gradle/JUnit、构建、CI、API28/API35、APK 或设备验收。未访问停用服务器/外部网页；未修改 workflow、原版 APK/DEX/原始数据。
- 下一条第五类专属编号：57。
