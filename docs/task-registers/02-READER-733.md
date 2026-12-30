# 第二类专属编号 733｜将原生阅读器图片长按操作迁入 Canvas

- 日期：2026-12-28；基于 main `d64661e0f40f859bb67ee650cde4f2a21543279e`；承接任务732；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ContentTextView` 的图片长按会调用 `onImageLongPress(x, y, src)`；`ReadBookActivity` 提供查看、刷新、保存、阅读菜单和选择保存目录。当前 Canvas 的长按统一进入文本选择入口，非文本图片仅被吞掉，Activity 没有图片长按回调，因此新阅读器无法对正文图片执行这些常用操作。
- 迁移：Canvas 在长按命中图片列时触发章节图片回调，并继续消费本次手势，避免抬手再触发图片点击/翻页；普通文本长按仍走原 UTF-16 文本选择流程。Activity 接入同一真实回调，提供查看、刷新、保存、阅读菜单和选择保存目录。
- 数据与生命周期：预览复用章节图片 anchor 与 source-origin；刷新先通过 `ImageProvider.clearImage(book, source)` 清除书籍级图片缓存，再清空 Canvas 图片请求/位图缓存并重载可见图片；保存使用 `ImageProvider.cacheImage(book, sourceExpression, source)` 走书源鉴权/图片解码路径，再写入既有 `HandleFileContract` 选择的目录。书源、书籍、章节 URL 与保存任务 generation 均做核对；Activity 销毁时取消异步任务。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，新增 Activity 图片长按/保存/刷新 contract，锁定 Canvas 命中分流、动作回调、source-aware cache、目录选择、generation 与可见图片刷新闭环。
- 验证边界：只做源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：734。

---

