package app.badcat.client.runtime

import android.content.Context
import app.badcat.engine.BadcatPpRuleAssetDecoder
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Loads the APK-extracted original Badcat four-engine WAP search bundle.
 *
 * The packaged bytes are Brotli-compressed only for APK size. Both the
 * uncompressed SHA-256 and the original protobuf MD5 signature are checked
 * before the script is exposed to WebView.
 */
object BadcatWapSearchBundleStore {
    const val ASSET_PATH = "badcat/wap/search-bundle.js.br"
    const val SCRIPT_BYTE_COUNT = 405_134
    const val SCRIPT_MD5 = "1e7d142a1aec84b48932c50c9e73111b"
    const val SCRIPT_SHA256 = "7dd26672e47a29c260d6b7cc5ca0aab8fac424824c298ea4a56e0eb93b411926"

    private val loadMutex = Mutex()

    @Volatile
    private var cachedScript: String? = null

    suspend fun load(context: Context): EngineResult<String> = withContext(Dispatchers.IO) {
        val requestContext = currentCoroutineContext()
        requestContext.ensureActive()
        cachedScript?.let { return@withContext EngineResult.Success(it) }
        loadMutex.withLock {
            cachedScript?.let { return@withLock EngineResult.Success(it) }
            val result: EngineResult<String> = try {
                val decoded = context.applicationContext.assets.open(ASSET_PATH).use { input ->
                    BadcatPpRuleAssetDecoder.decodeBrotliAsset(
                        input = input,
                        expectedSha256 = SCRIPT_SHA256,
                        coroutineContext = requestContext,
                    )
                }
                requestContext.ensureActive()
                when (decoded) {
                    is EngineResult.Failure -> decoded
                    is EngineResult.Success -> {
                        val bytes = decoded.value
                        if (bytes.size != SCRIPT_BYTE_COUNT) {
                            EngineResult.Failure(
                                EngineErrorCode.PARSE,
                                "Badcat WAP search bundle byte count does not match the APK baseline",
                            )
                        } else if (!md5(bytes).equals(SCRIPT_MD5, ignoreCase = true)) {
                            EngineResult.Failure(
                                EngineErrorCode.PARSE,
                                "Badcat WAP search bundle MD5 does not match the original protobuf signature",
                            )
                        } else {
                            val script = try {
                                StandardCharsets.UTF_8.newDecoder()
                                    .onMalformedInput(CodingErrorAction.REPORT)
                                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                                    .decode(ByteBuffer.wrap(bytes))
                                    .toString()
                                    .also { requestContext.ensureActive() }
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                return@withLock EngineResult.Failure(
                                    EngineErrorCode.PARSE,
                                    "Badcat WAP search bundle is not valid UTF-8",
                                    error,
                                )
                            }
                            if (
                                !script.contains("onBookInfo") ||
                                !script.contains("BaiduInjector") ||
                                !script.contains("SogouInjector") ||
                                !script.contains("SmInjector") ||
                                !script.contains("SoInjector")
                            ) {
                                EngineResult.Failure(
                                    EngineErrorCode.PARSE,
                                    "Badcat WAP search bundle does not contain the pinned four-engine entry points",
                                )
                            } else {
                                EngineResult.Success(script)
                            }
                        }
                    }
                }
            } catch (error: IOException) {
                EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "Packaged Badcat WAP search bundle could not be opened",
                    error,
                )
            } catch (error: SecurityException) {
                EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Packaged Badcat WAP search bundle access was denied",
                    error,
                )
            }
            if (result is EngineResult.Success) cachedScript = result.value
            result
        }
    }

    fun current(): String? = cachedScript

    private fun md5(bytes: ByteArray): String =
        MessageDigest.getInstance("MD5").digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
}
