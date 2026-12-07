# GitHub Actions 工作流职责与分层整理

> 维护分支：`integration/legado-upstream-runtime`。本文件说明工作流文件的用途、调用关系和清理状态。删除工作流文件不删除历史 Actions runs、CI 账本或测试源码。

## 目标结构

- **第一层：`android-build.yml`** — 保留 Android 构建、APK 组装和基础构建门禁；不删除、不改名。
- **第二层：`layer-2-reader.yml`** — 独立承载 Badcat 原版阅读器测试与阅读体验验收。
- **第三层：`layer-3-runtime.yml`** — 独立承载 Legado Runtime、模型/规则/Rhino/HTTP/书源链路及其契约验证。
- 旧的单用途 workflow 应把仍有价值的验证迁入对应层，再删除旧入口。可复用的验证实现可以作为被分层入口调用的 helper；不应产生重复、互相覆盖的独立 CI run。

## 当前文件职责（整理前盘点）

| 文件 | 当前用途 | 关系/处理 |
|---|---|---|
| `android-build.yml` | 第一层 Android 构建与 Debug APK；当前还聚合调用多项第三类验证 | **保留**；后续分层时作为第一层入口 |
| `app-unit-tests-only.yml` | BookSource 导入专项测试 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `pinned-upstream-abi-compile.yml` | 固定上游 App 编译及 JVM ABI 证明 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `pinned-upstream-chapter-readconfig-contract.yml` | 章节身份、ReadConfig 契约测试 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `pinned-upstream-model-contract.yml` | 固定上游模型与生命周期契约测试 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `pinned-htmlunit-slotmap-api28-compatibility-poc.yml` | HtmlUnit SlotMap / API 28 兼容性证明 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `pinned-upstream-room-model-persistence-contract.yml` | 固定上游 Room/模型持久化契约测试 | 被 `android-build.yml` 调用；验证实现保留，后续归入第三层 |
| `catalog-lifecycle-test.yml` | BookSource 文件目录生命周期 Robolectric 测试 | 仅监听旧实验分支且未被总入口调用；测试仍有价值，迁入第三层前不删除 |
| `runtime-variant-compile-proof.yml` | legado-runtime Debug/Release/UnitTest 变体编译证明 | 仅监听旧实验分支且未被总入口调用；验证仍有价值，迁入第三层前不删除 |
| `webview-rhino-focused-validation.yml` | 手动触发的契约、固定 Rhino 依赖和受限宿主测试 | 与第三层范围重叠；迁入第三层入口后删除旧独立入口，避免双跑 |
| `cancel-duplicate-ci.yml` | 取消旧 CI 的独立工作流 | **已删除**：与 `android-build.yml` 内的 `cancel-duplicates` job 重复；保留总入口去重逻辑 |
| `storage-poc-test.yml` | 旧 storage PoC 分支专用测试 | **已删除**：旧 B′/存储 PoC 不再作为 Runtime-3.0 实施门禁；历史 CI 记录和测试源码不删除 |

## 清理纪律

1. 先核对总入口调用关系和当前分类清单，再迁移测试步骤。
2. 删除 YAML 不代表其历史 CI 通过；历史结果始终绑定原始 SHA。
3. 不删除测试源码、报告、CI 账本或历史 run。
4. 不在 `main` 写入；所有整理只针对 `integration/legado-upstream-runtime`。
5. 第二层、第三层入口尚未建立前，目录生命周期与 Runtime 变体编译验证不得丢弃。


## 本轮已执行

- 删除 `.github/workflows/cancel-duplicate-ci.yml`；总入口 `android-build.yml` 内的重复 CI 清理 job 保留。
- 删除 `.github/workflows/storage-poc-test.yml`；只移除旧 PoC 工作流入口，不删除历史 run、CI 账本或测试源码。
- `catalog-lifecycle-test.yml`、`runtime-variant-compile-proof.yml`、`webview-rhino-focused-validation.yml` 尚未删除：它们的有效验证必须先迁入第三层入口。
- 第二层/第三层入口尚未创建；当前第一层仍是 `android-build.yml`。不得把本轮清理误报为分层改造已完成。
