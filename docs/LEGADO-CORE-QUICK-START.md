# 2026-12-29｜第五类专属编号 6：修正离线 Brotli 解码边界细节

- SHA-256 十六进制输出显式按无符号字节格式化，避免负 Byte 的符号扩展歧义；解码器负责关闭传入的压缩资源流，明确流所有权。
- 修正扩张测试注释：测试数据实际为 ASCII '0'，不是零值字节。
- 代码与回归源码已同步；未运行 Gradle/JUnit/Instrumentation、API28/API35、APK 或 CI 验证。
- 已找到用户上传的 trans.proto.br（69,736 bytes，SHA-256 501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd），与此前生成的 Brotli 资产一致；尚未写入 GitHub 仓库，AssetManager 和生产页面链路仍未接入。
- 未修改 workflow、未触发/取消 CI、未访问服务器、未修改原始 APK/DEX/数据。下一步先可靠入库真实二进制资产，再实现 AssetManager 加载与生产调用接线。

---

# 2026-12-29｜第五类专属编号 5：加入有界 Brotli 规则资产解码入口

- 新增 BadcatPpRuleAssetDecoder：压缩输入上限 256 KiB、解压输出上限 8 MiB，并对解压后的 Protobuf 字节执行固定 SHA-256 校验；通过校验后才交给现有 Catalog。
- 增加压缩流损坏、摘要不符、输入超限和解压炸弹回归源码；未执行 Gradle/JUnit 验证。
- 资产尚未进入仓库，应用仍不能加载 1,583 条真实规则；须先可靠入库，再接 Android AssetManager。
- 未接生产页面链路；未运行构建/CI/API28/35/APK；未修改 workflow、未访问服务器或原版 APK/DEX/数据。

---

