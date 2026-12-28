# 第五类专属编号 6｜加固离线 Brotli 资产解码边界

- 日期：2026-12-29；基线 main：d54f5e70f911ddd9a47ffd0a0d7715fbb1b37903。
- 主归属：第五类 PPRule。
- 修正 SHA-256 十六进制输出：将 Java/Kotlin 有符号 Byte 显式转换为 0..255 后格式化，避免符号扩展导致摘要文本不确定。
- 明确输入流所有权：解码入口负责关闭传入的压缩资产流；无论成功或失败均释放 AssetManager/文件流资源。
- 修正扩张测试注释：fixture 解压内容是 ASCII 字符 '0'，不是数值零字节；不改变测试数据和断言。
- 本次只修复静态可确认的解码边界细节；没有将未入库资源伪装成 app asset，也没有添加无法运行的 AssetManager 假接线。
- 用户上传的 trans.proto.br 已可在本轮工作环境读取，大小 69,736 bytes，SHA-256 501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd，与此前已核验压缩资产一致。GitHub 写入接口仍只接受文本/Base64字段，当前无法直接从本地容器路径传递二进制字节；尚未入库。
- 验证状态：未运行 Gradle/JUnit/Instrumentation/API28/API35/APK/CI；未修改 workflow、未访问服务器、未操作原版 APK/DEX/原始数据。
- 下一步：可靠提交真实二进制资产后，接 Android AssetManager，再实现双路径生产接入；JS 书源仍保持原始响应契约未明确前 fail-closed。
