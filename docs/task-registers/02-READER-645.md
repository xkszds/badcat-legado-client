# 第二类专属编号 645｜释放 Glide 图片加载失败后的 CustomTarget

- 日期：2026-12-26
- 基线 main：`1b22d5c4d7b643b6b70451f28027bf614faab0f7`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：644
- 归属：第二类（原生阅读器图片加载与资源生命周期）

## 根因与上游契约

固定上游 `ImageColumn.draw()` 使用 pinned `ImageProvider.getImage(book, src, width, height)` 获取图片。Badcat Canvas 将它拆成 Glide 异步快速路径与 ImageProvider/SVG fallback。Glide `CustomTarget` 在 `onLoadFailed` 后仍需显式清理；当前失败回调只从本地 `targets` map 移除 target，没有调用 Glide RequestManager.clear。若没有 fallback resolver/SVG 文件会直接返回；有 fallback 时则启动 fallback 后也不再跟踪该 target，均可能留下 Glide target 生命周期泄漏。

## 修复

- 在确认请求 generation 仍有效后，先从本地 map 移除当前 target，再调用 `Glide.with(this@LegadoPageReaderView).clear(this)`。
- 显式清理位于 fallback 条件判断之前，因此无 fallback 早退和 ImageProvider/SVG fallback 两条路径均释放 Glide target。
- 保持成功回调独立 Bitmap 所有权、ImageProvider 缓存 owner、SVG fallback、请求 generation fence、取消异常传播及 LRU 回收语义不变。

## 生产调用链

可见 Canvas 页 → `requestPageImages` → `requestImage` → Glide `CustomTarget` → `onLoadFailed` → 本地 target map 移除 + Glide.clear → 可选 pinned ImageProvider/SVG fallback → generation fence → Bitmap LRU → Canvas redraw。

## 回归源码

新增 `failedGlideTargetIsReleasedBeforeFallbackOrEarlyReturn`，锁定失败 target 显式 clear 的位置早于无 fallback 早退和 fallback 启动，并确认先移除本地 map 条目。

## 验证边界

完成生产源码、固定上游 `ImageColumn.draw()`、Activity 图片 resolver 接线与回归源码静态复核。未运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留；提交使用 `[skip ci]`。

- 下一条第二类专属编号：646。
