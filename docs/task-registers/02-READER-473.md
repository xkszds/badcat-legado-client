# 第二类专属编号 473｜焦点节点离开 viewport 后保留无障碍事件角色

- 日期：2026-12-24；基线 main `2282696650097c44c28022a8586217fcc365b48c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task472 的事件发送器在发送事件时重新调用 `accessibilityTargets()`，按 virtual ID 查当前可见节点类型。连续滚动/翻页后，旧焦点节点已经离开 viewport，target 查询返回 null，清焦点事件的 className 退化为 ReaderView 自身类型，仍与原链接 TextView、图片 ImageView 或按钮 Button 不一致。
- 修复：增加 `accessibilityFocusedTargetColumn`，在取得虚拟焦点时快照原列类型；焦点切换和清除时用该快照发出语义一致的事件；节点因页面/章节位置变化离开可见范围时，在清空焦点身份前将原列类型传给 focus-cleared event。章节替换/清空时同时清理快照。普通点击/当前焦点事件也显式传入目标列，事件发送器仍可对未传入的当前目标做兼容查询。
- 上游边界：固定上游 `TextChapterLayout.kt` 按 Spanned 字符位置识别 URLSpan；Android 无障碍事件角色属于 Canvas View host 的职责，本修复不改变上游链接/分页模型。
- 回归源码：新增 reader contract 锁定焦点角色快照、滚出可见区域时先保留角色再清理、事件发送器优先使用快照。
- 边界：只修复焦点节点移出可见集合后的事件角色一致性；未运行真实 TalkBack/设备验收，不代表无障碍迁移整体完成。WebView fallback 保留。
- 状态：生产代码与回归源码已更新；仅静态调用链审查，未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交使用 `[skip ci]`，避免未授权验证触发。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；未写入总完成清单验证记录。下一条第二类专属编号 474。
