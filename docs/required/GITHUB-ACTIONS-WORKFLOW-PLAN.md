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
