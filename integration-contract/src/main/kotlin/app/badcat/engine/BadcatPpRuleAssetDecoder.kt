package app.badcat.engine

import org.brotli.dec.BrotliInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Bounded decoder for the original offline Badcat trans.proto asset.
 * The decoded payload is accepted only when its SHA-256 matches the APK-extracted baseline.
 * The decoder owns and closes the supplied input stream.
 */
object BadcatPpRuleAssetDecoder {
    const val MAX_COMPRESSED_BYTES = 256 * 1024
    const val MAX_DECODED_BYTES = 8 * 1024 * 1024
    const val TRANS_PROTO_SHA256 =
        "670345711e927030cdad0d98082f73d17778fc6e40a708e74159abc5ca79ed3e"

    fun decodeBrotliAsset(
        input: InputStream,
        expectedSha256: String = TRANS_PROTO_SHA256,
    ): EngineResult<ByteArray> {
        return try {
            input.use { source ->
                if (!expectedSha256.matches(SHA256_PATTERN)) return@use EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Badcat PPRule asset requires a valid SHA-256 expectation",
                )
                val compressed = readCompressedBounded(source)
                val decoded = ByteArrayOutputStream()
                BrotliInputStream(ByteArrayInputStream(compressed)).use { brotli ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val count = brotli.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        if (decoded.size() > MAX_DECODED_BYTES - count) return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Badcat PPRule asset exceeds the decoded size limit",
                        )
                        decoded.write(buffer, 0, count)
                    }
                }
                val bytes = decoded.toByteArray()
                val actualSha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString("") { byte -> "%02x".format(byte) }
                if (!actualSha256.equals(expectedSha256, ignoreCase = true)) return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Badcat PPRule asset SHA-256 does not match the pinned source",
                )
                EngineResult.Success(bytes)
            }
        } catch (error: CompressedAssetTooLarge) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat PPRule compressed asset exceeds the input size limit",
            )
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat PPRule Brotli asset is malformed",
                error,
            )
        }
    }

    fun decodeCatalogAsset(input: InputStream): EngineResult<BadcatPpRuleCatalog> =
        when (val decoded = decodeBrotliAsset(input)) {
            is EngineResult.Failure -> decoded
            is EngineResult.Success -> BadcatPpRuleCatalog.decode(decoded.value)
        }

    private fun readCompressedBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) {
                val single = input.read()
                if (single < 0) break
                if (output.size() >= MAX_COMPRESSED_BYTES) throw CompressedAssetTooLarge()
                output.write(single)
                continue
            }
            if (output.size() > MAX_COMPRESSED_BYTES - count) throw CompressedAssetTooLarge()
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private class CompressedAssetTooLarge : Exception()
    private const val BUFFER_SIZE = 8 * 1024
    private val SHA256_PATTERN = Regex("[0-9a-fA-F]{64}")
}
