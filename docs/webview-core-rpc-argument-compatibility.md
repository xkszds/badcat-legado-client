# WebView RPC 参数兼容修复

- 基线：`2d853523b45b6aeb9ca07bb57fc48a0a096c0bad`
- 修复：WebView 异步 RPC 对象/数组参数此前被 `String(value)` 压成 `[object Object]`；原生桥接又只读取 JSON primitive，导致请求头对象无法到达请求工厂。
- 现在 JS 侧对对象/数组使用 `JSON.stringify`，原生侧对非 primitive JSON 值保留 JSON 文本；字符串、数字、布尔和 null 的既有参数语义不变。
- 回归测试覆盖对象请求头、数组参数、primitive/null 参数以及拒绝非数组 payload。
- #4799（提交 `2d853523`）已通过：293 项契约测试，0 失败、0 错误、4 跳过。该 CI 不执行 APK 组装，也不验证真实 Android WebView IPC。
- 本修复仍需由后续 GitHub 契约测试验证；WebView 真机/IPC 验收仍未开放。
