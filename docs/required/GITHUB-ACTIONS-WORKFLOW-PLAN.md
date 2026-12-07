# GitHub Actions 工作流职责与分层整理

> 维护分支：`integration/legado-upstream-runtime`。本文件记录工作流入口结构。历史 Actions runs、CI 账本和测试源码不随 YAML 清理而删除。

## 最终目标结构

- **第一层：`android-build.yml`** — Android 构建、APK 组装和基础构建门禁；作为总入口保留。
- **第二层：`layer-2-reader.yml`** — Badcat 阅读器 CSS/进度契约测试。
- **第三层：`layer-3-runtime.yml`** — Legado Runtime 兼容验证总入口。
- **公共验证集：`shared-validation-suite.yml`** — 将旧分散工作流中的有效 Job 集中在一个文件，由第三层调用；不再为每个小验证单独创建 workflow run。

## 公共验证集迁入内容

| 原工作流 | 迁入的 Job | 验证职责 |
|---|---|---|
| `app-unit-tests-only.yml` | `booksource-app-unit-tests` | BookSource 导入专项测试、固定 Rhino 工件校验 |
| `catalog-lifecycle-test.yml` | `catalog-catalog-lifecycle` | BookSource 文件目录生命周期 Robolectric 测试 |
| `pinned-htmlunit-slotmap-api28-compatibility-poc.yml` | `slotmap-slotmap-api28-poc` | HtmlUnit SlotMap/API 28 兼容性证明 |
| `pinned-upstream-abi-compile.yml` | `abi-upstream-app-abi` | 固定上游编译和 JVM ABI |
| `pinned-upstream-chapter-readconfig-contract.yml` | `chapter-upstream-model-contract` | 章节身份与 ReadConfig 契约 |
| `pinned-upstream-model-contract.yml` | `model-upstream-model-contract` | 固定上游模型与生命周期契约 |
| `pinned-upstream-room-model-persistence-contract.yml` | `room-room-model-persistence` | Room/模型持久化契约 |
| `runtime-variant-compile-proof.yml` | `runtimevariant-runtime-variant-compile` | Runtime Debug/Release/UnitTest 变体编译 |
| `webview-rhino-focused-validation.yml` | `webview-retire-out-of-scope-runs`, `webview-focused-validation` | WebView/Rhino 定向验证及旧任务清理 |

## 入口调用关系

```text
android-build.yml
  ├── assemble-debug
  ├── layer-2-reader.yml
  │     └── Reader CSS + progress contracts
  └── layer-3-runtime.yml
        └── shared-validation-suite.yml
              ├── BookSource import
              ├── catalog lifecycle
              ├── HtmlUnit SlotMap/API 28
              ├── upstream ABI compile
              ├── chapter/ReadConfig contracts
              ├── upstream model/lifecycle contracts
              ├── Room/model persistence
              ├── Runtime variant compile
              └── WebView/Rhino focused validation
```

## 清理规则与当前结果

1. 先迁移所有有效 Job，再删除旧工作流入口；不删除测试源码、CI 账本、历史 run 或 artifacts。
2. 所有旧验证 Job 在公共验证集中保留独立 Job 名称、步骤、断言和报告上传；只对同名 Job ID 加前缀以避免冲突。
3. 第一层 build 只调用第二层和第三层，不再直接维护多个小型 workflow 调用。
4. 历史 CI 结果始终绑定原始 SHA；新结构必须在当前 exact HEAD 重新运行，历史通过不能替代新 CI。
5. 不在 `main` 写入。

### 本轮执行

- 新建 `.github/workflows/shared-validation-suite.yml`，从 9 个旧工作流迁入 10 个 Job。
- 新建 `.github/workflows/layer-2-reader.yml`，运行 `ReaderCssDocumentTest` 与 `ReaderProgressMetricsTest`。
- 新建 `.github/workflows/layer-3-runtime.yml`，调用统一公共验证集。
- 更新 `.github/workflows/android-build.yml`，第一层只调用第二层、第三层，并保留 APK 构建。
- 已删除被迁入替代的旧工作流文件；历史运行与测试源码保留。

## 跨分支工作流归并与清理（2026-12-07）

### 归并原则

- 本分支是工作流唯一维护入口；第一层仍是各分支的 `android-build.yml`，第二层/第三层由本分支维护的 `layer-2-reader.yml`、`layer-3-runtime.yml` 提供，第三层调用 `shared-validation-suite.yml`。
- 不删除 Git 分支；只清理已迁移或已退役的 `.github/workflows/*.yml`。每个分支保留自己的 `android-build.yml`，避免移除该分支的构建入口。
- `layer-2-reader`、`layer-3-runtime` 分支中重复的 11 个旧验证工作流已迁入公共验证集或由现有集中 Job 覆盖，清理后仅保留 `android-build.yml`。
- `catalog-lifecycle/026DH`、`runtime-proof/026BT`、`storage-poc/026CZ` 中的目录生命周期和 Runtime 变体验证，已由公共验证集中的 `catalog-catalog-lifecycle`、`runtimevariant-runtime-variant-compile` 覆盖。
- `cancel-duplicate-ci.yml` 的过期运行清理职责由公共验证集的 `webview-retire-out-of-scope-runs` 承载；`actionlint-probe.yml` 的工作流语法检查并入公共验证集 `workflow-lint` Job（actionlint 版本固定为 1.7.12）。
- `storage-poc-test.yml` 属于旧 B′/存储 PoC 历史验证，不属于当前 Runtime-3.0 Stage-0/Stage-1 活动门禁；依据总清单的历史方案保留规则，不再在每次第三层验证中自动运行。仅退役旧工作流入口，测试源码、历史 Actions runs 和 artifacts 保留。
- `main` 不写入；所有分支均保留，不做分支删除或合并。

### 分支清理范围

- `layer-2-reader`、`layer-3-runtime`：删除已迁移/替代的旧验证工作流，保留 `android-build.yml`。
- `catalog-lifecycle/026DH`：删除已迁移的目录生命周期、Runtime 变体及退役存储 PoC 工作流，保留 `android-build.yml`。
- `runtime-proof/026BT`：删除已迁移的 Runtime 变体工作流，保留 `android-build.yml`。
- `storage-poc/026CZ`：删除已迁移的 Runtime 变体和退役存储 PoC 工作流，保留 `android-build.yml`。
- `fix/runtime-3.2f.40-login-origin-guard-20261130`：删除已并入公共验证集的独立 `actionlint-probe.yml`，保留 `android-build.yml`。
- 其他分支经检查仅含 `android-build.yml`，无需清理。

### 中央验证集新增

- 新增 `workflow-lint`：使用固定版本 actionlint 1.7.12 检查集中维护的全部工作流文件。
- 旧工作流删除不等于删除验证历史；每个旧 Actions run 仍绑定原始 SHA，可追溯。


## WebView、pinned 与 isolated 工作流归并（2026-12-07 补充）

- **WebView**：API 28/35 CookieManager、WebView Provider、RuleAnalyzer、SlotMap、Android WebView Host、公共书源 E2E 与网络书源导入仪器测试统一迁入 `webview-focused-validation`。该 Job 负责 KVM、两个 API 模拟器和诊断/JUnit/报告上传；旧 `android-build.yml` 中对应模拟器步骤已移除。
- **pinned**：固定上游模型契约、ABI、Room、SlotMap PoC 等独立验证继续集中在本文件；新增 `pinned-runtime-validation`，承载固定 Rhino 工件/扩展源码、RuleAnalyzer runtime classpath、JS API/依赖闭包清点及 G2d Stage-1 源码编译探针。
- **isolated**：目录生命周期任务的 isolated Gradle 8.14.4（关闭 Gradle cache）保留在 `catalog-catalog-lifecycle`；新增 pinned runtime Job 同样采用独立 Gradle User Home 和关闭缓存，避免共享缓存污染。
- **build 保留项**：`android-build.yml` 继续负责 APK 所需的 pinned Rhino 工件与扩展源码恢复、APK 组装、APK DEX 中 RuleAnalyzer 类定义检查和产物上传。构建依赖准备与 APK 后置检查不移出 build。
- 所有迁移任务仍由第三层 `layer-3-runtime.yml` 调用公共验证集；不创建额外分支、不删除分支、不修改 `main`。
