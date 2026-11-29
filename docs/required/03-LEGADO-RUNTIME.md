# 第三类 Legado Runtime 必读清单与任务登记

> 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。第三类唯一进度/技术入口另见 `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`。仅在 `integration/legado-upstream-runtime` 工作，禁止写入 `main`。

## 强制执行要求

1. 每次工作先读 `AGENTS.md`、`docs/required/00-MASTER-WORKFLOW.md` 和本文件，再按需读第三类总览/技术审计。
2. 每个任务先登记唯一 ID、起始 HEAD、目标/排除、允许文件、上游依据、调用方、兼容/安全风险、测试和验收标准；只改登记范围。
3. 每次改动后跑最窄相关验证，再跑可行的单元/构建/CI；所有结果绑定 exact SHA，并检查 JUnit、APK/报告产物。
4. 不把网络/仓库 403/404/429/TLS/超时归类为业务代码缺陷；也不因 APK 编译成功宣称测试通过。
5. 结束时记录实际改动、测试命令与结果、CI run/job/head、产物证据、遗留问题和自审结论。

## R3-CI-MAVEN-429-001 — Robolectric / Gradle Maven Central 429 稳定性修复

- **状态：** REGISTERED / IN PROGRESS；尚未修改构建配置或测试脚本。
- **起始分支 / HEAD：** `integration/legado-upstream-runtime` / `72adb612fe0b5e4c52572dfb92513c6903fd79df`。
- **固定 Legado 上游：** `330e606c4d57e08adc056ff8ab7a4132c784da9a`（不变）。
- **问题证据：**
  - Android Debug Build #3856（SHA `5e62b11a7a82424723eb1468df3d75138f3bb903`）和 #3867（SHA `783c6e8efa5d984db8e8ba11715a80f3261337c3`）在 Gradle 下载 `org.robolectric:nativeruntime-dist-compat:1.0.16` 时，从 `repo.maven.apache.org` 收到 HTTP 429；现有 retry 脚本已对该精确依赖重试 3 次但耗尽。
  - Android Debug Build #3895（SHA `03ada35646f3045bfe40713fe928c95f5eae7861`）JUnit XML 确认 11 项失败并非测试断言失败：Robolectric 4.14.1 为 SDK 28 下载 `org.robolectric:android-all-instrumented:9-robolectric-4913185-2-i7` 时，从 `https://repo1.maven.org/maven2/` 收到 HTTP 429。失败只发生在 SDK 28 测试实例；同批 SDK 35 实例未见此下载失败。
  - Robolectric 4.14.1 上游 `MavenRoboSettings` 读取 `robolectric.dependency.repo.url` 系统属性，默认指向 `https://repo1.maven.org/maven2`；`MavenDependencyResolver` 因而可由测试 JVM 的 system property 配置镜像。上游依据：`robolectric/robolectric@2659448b30bee335f909557629d555bbe3d43495`。
  - 当前 `settings.gradle.kts` 已使用 Google Maven Central mirror，但 content filter 仅包含 libarchive 和 Kotlin Parcelize；尚未覆盖 `org.robolectric:nativeruntime-dist-compat`。
- **目标：** 将受限的 Maven Central mirror 用于 Robolectric SDK artifact 下载和 Gradle 的精确 Robolectric native runtime 依赖；扩展 retry classifier，使其能从 JUnit XML 识别精确的 Robolectric SDK artifact HTTP 429，而不是把它误判为普通测试断言失败。
- **允许修改文件（仅限）：**
  1. `settings.gradle.kts` — 仅扩展 Google mirror content filter 至 `org.robolectric:nativeruntime-dist-compat`。
  2. `app/build.gradle.kts` — 仅为 Gradle `Test` worker 设置 `robolectric.dependency.repo.url` 为已配置的 Google Maven Central mirror。
  3. `.github/scripts/run-third-category-unit-tests.sh` — 仅扩展精确 429 分类与重试自测，读取测试 XML 中的 Robolectric SDK 下载异常。
  4. `docs/required/03-LEGADO-RUNTIME.md` — 本任务登记与结果。
- **调用方 / 影响边界：** Gradle 所有 `Test` tasks（只注入 Robolectric Maven repo system property，不影响 APK 运行时）；依赖解析中精确的 `org.robolectric:nativeruntime-dist-compat`；第三类单元测试 retry 脚本。不会改变生产网络客户端或 Android app runtime。
- **兼容与安全风险：** 镜像必须提供 POM、JAR 和 SHA-512 校验文件；不得关闭校验或把未知仓库设为不受限 fallback。只对精确 Maven group/module 和 Robolectric property 生效。retry 只对已证实的两个精确 artifact + HTTP 429 生效，不得重试普通断言失败或任意 429。
- **必需验证：**
  1. retry classifier `--self-test` 覆盖 native-runtime 429、Robolectric android-all-instrumented 429、无关 429 和普通断言失败。
  2. `:app:testDebugUnitTest -PbadcatThirdCategoryTestProfile=true` 在 API 28 / API 35 Robolectric 上完整通过；检查 JUnit XML 无错误。
  3. 完整 Android Debug Build 的单元测试、APK assemble、API 28 / API 35 instrumentation 和 DEX 验证。
  4. 验证 CI 结果绑定最终 exact HEAD；检查 APK 与 JUnit 产物。
- **验收 / 退出条件：** 两类依赖均通过 mirror 下载并校验；不再出现上述 429；第三类单元测试零失败；CI exact HEAD 的 build/instrumentation 通过。若镜像缺失 artifact 或校验文件，停止扩大修改并记录实际响应；不得跳过测试或降低 SDK 覆盖。
- **明确排除：** 不改生产 Kotlin/Java 代码、不改测试断言、不升级 Robolectric/Gradle/Android/Legado 依赖版本、不改 pinned Legado SHA、不修改 UI/数据库/源规则、不写入 main。
