package io.legado.app.help.crypto

import androidx.annotation.Keep
import cn.hutool.core.codec.Base64
import cn.hutool.core.util.HexUtil
import cn.hutool.crypto.symmetric.SymmetricCrypto
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Base64 as JdkBase64

@Keep
class SymmetricCryptoAndroid(
    algorithm: String,
    key: ByteArray?,
) : SymmetricCrypto(algorithm, key) {

    override fun encryptBase64(data: ByteArray): String =
        JdkBase64.getEncoder().encodeToString(encrypt(data))

    override fun encryptBase64(data: String, charset: String?): String =
        JdkBase64.getEncoder().encodeToString(encrypt(data, charset))

    override fun encryptBase64(data: String, charset: Charset?): String =
        JdkBase64.getEncoder().encodeToString(encrypt(data, charset))

    override fun encryptBase64(data: String): String =
        JdkBase64.getEncoder().encodeToString(encrypt(data))

    override fun encryptBase64(data: InputStream): String =
        JdkBase64.getEncoder().encodeToString(encrypt(data))

    override fun decrypt(data: String): ByteArray {
        val bytes = if (data.all { c ->
                c in '0'..'9' || c in 'A'..'F' || c in 'a'..'f'
            }) {
            HexUtil.decodeHex(data)
        } else {
            Base64.decode(data)
        }
        return decrypt(bytes)
    }
}
