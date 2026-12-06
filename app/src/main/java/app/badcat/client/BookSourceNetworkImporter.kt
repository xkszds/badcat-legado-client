package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSourceCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream
import javax.net.ssl.SSLException

/**
 * The single production HTTP(S) fetch path used by the network BookSource import UI.
 *
 * The response is bounded after decompression, UTF-8 is decoded strictly, redirects
 * are checked individually, and failures are classified without echoing source URLs
 * (which may contain private query values).
 */
class BookSourceNetworkImporter(
    private val openConnection: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    },
    private val maxResponseBytes: Int = LegadoBookSourceCodec.MAX_IMPORT_BYTES,
    private val maxRedirects: Int = MAX_REDIRECTS,
    private val connectTimeoutMillis: Int = 15_000,
    private val readTimeoutMillis: Int = 60_000,
) {
    init {
        require(maxResponseBytes > 0)
        require(maxRedirects >= 0)
    }

    @OptIn(InternalCoroutinesApi::class)
    suspend fun fetch(rawUrl: String): EngineResult<String> = withContext(Dispatchers.IO) {
        val job = currentCoroutineContext().job
        // Match pinned Legado's URL suffix: the marker is transport metadata, not
        // part of the URL fragment, and explicitly suppresses the default UA.
        val requestWithoutUserAgent = rawUrl.endsWith(REQUEST_WITHOUT_UA_SUFFIX)
        val normalizedUrl = if (requestWithoutUserAgent) {
            rawUrl.removeSuffix(REQUEST_WITHOUT_UA_SUFFIX)
        } else {
            rawUrl
        }
        val initial = runCatching { URL(normalizedUrl) }.getOrNull()
            ?: return@withContext invalidUrl()
        validateUrl(initial)?.let { reason ->
            return@withContext EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, reason)
        }

        var current = initial
        for (redirect in 0..maxRedirects) {
            val connection = try {
                openConnection(current)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                return@withContext EngineResult.Failure(
                    EngineErrorCode.NETWORK,
                    safeNetworkFailure(error),
                    error,
                )
            }

            val cancellationHandle = job.invokeOnCompletion(
                onCancelling = true,
                invokeImmediately = true,
            ) { cause ->
                if (cause is CancellationException) connection.disconnect()
            }
            try {
                connection.connectTimeout = connectTimeoutMillis
                connection.readTimeout = readTimeoutMillis
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.setRequestProperty("Accept", "application/json, text/plain, */*")
                connection.setRequestProperty("Accept-Encoding", "gzip, deflate")
                connection.setRequestProperty(
                    "User-Agent",
                    if (requestWithoutUserAgent) "null" else "BadcatLegadoClient/1.0",
                )

                val status = connection.responseCode
                if (status in 300..399) {
                    if (redirect >= maxRedirects) {
                        return@withContext EngineResult.Failure(
                            EngineErrorCode.NETWORK,
                            "网络重定向次数超过 ${maxRedirects} 次",
                        )
                    }
                    val location = connection.getHeaderField("Location")
                        ?: return@withContext EngineResult.Failure(
                            EngineErrorCode.NETWORK,
                            "服务器重定向缺少目标地址",
                        )
                    val next = runCatching { URL(current, location) }.getOrNull()
                        ?: return@withContext EngineResult.Failure(
                            EngineErrorCode.INVALID_SOURCE,
                            "服务器返回了无效的重定向地址",
                        )
                    validateUrl(next)?.let { reason ->
                        return@withContext EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, reason)
                    }
                    if (current.protocol.equals("https", ignoreCase = true) &&
                        next.protocol.equals("http", ignoreCase = true)
                    ) {
                        return@withContext EngineResult.Failure(
                            EngineErrorCode.INVALID_SOURCE,
                            "拒绝从 HTTPS 降级到不安全的 HTTP 地址",
                        )
                    }
                    current = next
                    continue
                }
                if (status !in 200..299) {
                    return@withContext EngineResult.Failure(
                        EngineErrorCode.NETWORK,
                        "服务器返回 HTTP $status",
                    )
                }

                val decodedStream = decodedBodyStream(
                    connection.inputStream,
                    connection.getHeaderField("Content-Encoding"),
                )
                val bytes = decodedStream.use { readBounded(it) }
                val json = try {
                    LegadoBookSourceCodec.decodeUtf8ToString(bytes)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    return@withContext EngineResult.Failure(
                        EngineErrorCode.INVALID_SOURCE,
                        "书源响应不是有效的 UTF-8 文本",
                        error,
                    )
                }
                return@withContext EngineResult.Success(json)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val code = if (error is ResponseTooLargeException ||
                    error is UnsupportedEncodingException
                ) EngineErrorCode.INVALID_SOURCE else EngineErrorCode.NETWORK
                return@withContext EngineResult.Failure(code, safeNetworkFailure(error), error)
            } finally {
                cancellationHandle.dispose()
                connection.disconnect()
            }
        }
        EngineResult.Failure(EngineErrorCode.NETWORK, "网络重定向次数过多")
    }

    private fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > maxResponseBytes) {
                throw ResponseTooLargeException(
                    "书源响应超过 ${maxResponseBytes / (1024 * 1024)} MiB 导入上限",
                )
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun decodedBodyStream(input: InputStream, contentEncoding: String?): InputStream =
        when (contentEncoding?.trim()?.lowercase()) {
            null, "", "identity" -> input
            "gzip" -> GZIPInputStream(input)
            "deflate" -> InflaterInputStream(input)
            else -> {
                input.close()
                throw UnsupportedEncodingException("不支持服务器返回的压缩格式")
            }
        }

    private fun validateUrl(url: URL): String? {
        val uri = runCatching { url.toURI() }.getOrNull()
            ?: return "网址无效：请输入完整的 HTTP/HTTPS JSON 地址"
        if (url.protocol.lowercase() !in setOf("http", "https") ||
            uri.host.isNullOrBlank() ||
            uri.userInfo != null ||
            url.toExternalForm().length > MAX_URL_LENGTH
        ) {
            return "网址无效：只允许不含账号密码的 HTTP/HTTPS 地址"
        }
        return null
    }

    private fun invalidUrl() = EngineResult.Failure(
        EngineErrorCode.INVALID_SOURCE,
        "网址无效：请输入完整的 HTTP/HTTPS JSON 地址",
    )

    private fun safeNetworkFailure(error: Exception): String = when (error) {
        is ResponseTooLargeException -> error.message ?: "书源响应超过导入大小上限"
        is UnsupportedEncodingException -> error.message ?: "不支持服务器返回的压缩格式"
        is SocketTimeoutException -> "网络读取超时"
        is UnknownHostException -> "域名解析失败"
        is SSLException -> "TLS 连接失败"
        else -> "网络获取失败（${error.javaClass.simpleName}）"
    }

    private class ResponseTooLargeException(message: String) : IOException(message)
    private class UnsupportedEncodingException(message: String) : IOException(message)

    companion object {
        const val MAX_REDIRECTS = 5
        const val MAX_URL_LENGTH = 4096
        const val REQUEST_WITHOUT_UA_SUFFIX = "#requestWithoutUA"
    }
}