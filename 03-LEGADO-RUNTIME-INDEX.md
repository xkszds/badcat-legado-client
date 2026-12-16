## 1252 — Use the configured host threadCount for batch Java helpers

固定上游 `AppConfig.threadCount` 的默认值为 32，并允许通过偏好配置调整。1248 已移除 URL 数量/4-worker 限制，但 production runtime 此前仍只使用硬编码默认值，未接入宿主配置；同时本地 `coerceAtLeast(1)` 会静默改写无效配置。现新增 `SharedPreferencesSourceHttpSettings.threadCount/setThreadCount`，默认 32；新增 `SharedPreferencesRhinoSourceHostCapabilities` 从该 host setting 读取 worker 数，并注入 reading engine、source catalog、login UI 三个生产 Rhino root；gateway factory 支持显式注入 host capability。批量执行器不再本地钳制值，保持配置值语义。新增 Android instrumentation 回归验证默认值与修改后 runtime host 读取一致；未编译/运行。

**边界：** 这是 Badcat 宿主对 pinned `threadCount` 的可配置映射，不是完整移植 Legado `AppConfig`/偏好设置页面；用户偏好 UI 尚未实现。PoC-3 nested `java.ajax` 的 §21.6 gates 和 NOT APPROVED 状态不变。

## 1251 — Match replacement rule debug-log payload