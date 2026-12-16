## 1252 — Use configured host threadCount for batch Java helpers

新增 host-level threadCount 持久设置，默认 32；reading engine、source catalog、login UI 的 Rhino runtime 注入该配置，gateway factory 可显式传入 host capability。批量执行器移除本地 coerceAtLeast(1)，不静默改写配置值。新增 Android instrumentation 覆盖默认/自定义值，未编译/运行。此为 Badcat host 配置映射，不等于移植 Legado AppConfig/设置 UI；PoC-3 gates 不变。

## 1251 — Match replacement rule debug-log payload