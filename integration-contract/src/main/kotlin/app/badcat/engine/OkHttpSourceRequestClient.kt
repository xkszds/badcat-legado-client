package app.badcat.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.ConnectionSpec
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Response
import okhttp3.Interceptor
import okhttp3.Credentials
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.EOFException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Concrete asynchronous HTTP transport for imported book sources.
 *
 * Redirects are followed by OkHttp. Cookies are isolated by source ID and can
 * be disabled per request. This implements static headers and HTTP only; it
 * does not evaluate JavaScript URL expressions or implement WebView/DNS overrides.
 */
class OkHttpSourceRequestClient(
    private val connectTimeoutSeconds: Long = 20,
    private val readTimeoutSeconds: Long = 45,
    private val writeTimeoutSeconds: Long = 30,
    private val maxResponseBytes: Long = 8L * 1024 * 1024,
    /** Optional host-owned cookie persistence; jars remain isolated by source ID. */
    private val cookieJarProvider: ((String) -> CookieJar)? = null,
    /** Optional per-wire-attempt diagnostics; observer failures never affect the request. */
    private val attemptObserver: ((SourceHttpRequest, Int, Long, Int?, IOException?) -> Unit)? = null,
    /** Receives every intermediate redirect response before OkHttp follows it. */
    private val redirectObserver: ((SourceHttpRequest, String, Int, String?) -> Unit)? = null,
) : SourceRequestClient {

    private data class ClientCacheKey(
        val sourceId: String,
        val useCookieJar: Boolean,
        val proxyConfig: ProxyConfig?,
    )

    private val cookieJars = ConcurrentHashMap<String, MemorySourceCookieJar>()
    private val clients = ConcurrentHashMap<ClientCacheKey, OkHttpClient>()

    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
        if (request.sourceId.isBlank() || request.url.isBlank() ||
            request.retryCount !in 0..5 ||
            request.timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true ||
            request.readTimeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true ||
            request.callTimeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }
        return try {
            val baseClient = clientFor(request)
            val client = baseClient
            val initialRequestUrl = request.url.toHttpUrlOrNull()
                ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Invalid request URL")
            val builder = Request.Builder().url(initialRequestUrl)
            request.headers.forEach { (name, value) ->
                // Match pinned Legado HttpHelper: literal "null" disables
                // its default User-Agent instead of sending "null" on the wire.
                if (name.equals("User-Agent", ignoreCase = true) && value == "null") {
                    builder.removeHeader("User-Agent")
                } else {
                    builder.header(name, value)
                }
            }
            val explicitCredentialHeaders = request.headers.keys.filter(::isCredentialHeader)
            if (request.automaticLoginHeaders.isNotEmpty() || explicitCredentialHeaders.isNotEmpty()) {
                builder.tag(
                    SourceLoginHeaderContext::class.java,
                    SourceLoginHeaderContext(
                        sourceBaseUrl = request.sourceBaseUrl,
                        automaticHeaders = request.automaticLoginHeaders.toMap(),
                        explicitHeaders = request.headers.toMap(),
                        initialRequestUrl = initialRequestUrl,
                    ),
                )
            }

            val method = request.method.uppercase()
            val requestBody = request.body?.let { body ->
                val explicitContentType = request.headers.entries
                    .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
                    ?.value
                val inferredContentType = when {
                    body.trimStart().startsWith("{") || body.trimStart().startsWith("[") ->
                        "application/json; charset=utf-8"
                    body.trimStart().startsWith("<?xml", ignoreCase = true) ->
                        "application/xml; charset=utf-8"
                    else -> "application/x-www-form-urlencoded; charset=utf-8"
                }
                val contentType = (explicitContentType ?: inferredContentType).toMediaTypeOrNull()
                body.toRequestBody(contentType)
            }
            val bodyForMethod = when {
                method in BODY_REQUIRED_METHODS -> requestBody
                    ?: ByteArray(0).toRequestBody(null)
                method in BODY_FORBIDDEN_METHODS -> null
                else -> requestBody
            }
            builder.method(method, bodyForMethod)
            if (redirectObserver != null) {
                builder.tag(
                    SourceRedirectTraceContext::class.java,
                    SourceRedirectTraceContext(request, redirectObserver),
                )
            }

            var attempt = 0
            while (true) {
                val attemptStarted = System.nanoTime()
                var attemptStatus: Int? = null
                try {
                    val response = awaitResponse(client.newCall(builder.build()))
                    attemptStatus = response.code
                    val parsed = response.use { readResponse(it, request.preserveBodyBytes) }
                    reportAttempt(request, attempt + 1, attemptStarted, attemptStatus, null)
                    if (attempt < request.retryCount &&
                        shouldRetryHttpResponse(method, parsed.statusCode)
                    ) {
                        attempt++
                        // Retry only idempotent reads on transient server/rate-limit
                        // responses. Never replay arbitrary POST/PUT source actions.
                        delay((250L shl (attempt - 1).coerceAtMost(3)).coerceAtMost(2_000L))
                        continue
                    }
                    return EngineResult.Success(parsed)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (io: IOException) {
                    reportAttempt(request, attempt + 1, attemptStarted, attemptStatus, io)
                    if (attempt >= request.retryCount || !shouldRetryIOException(method, io)) throw io
                    attempt++
                    delay((250L shl (attempt - 1).coerceAtMost(3)).coerceAtMost(2_000L))
                }
            }
            @Suppress("UNREACHABLE_CODE")
            EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "HTTP retry loop ended unexpectedly",
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (invalid: IllegalArgumentException) {
            EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Invalid request for source '${request.sourceId}': ${invalid.message}",
                invalid,
            )
        } catch (failure: Exception) {
            EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "HTTP request failed for source '${request.sourceId}': ${failure.message}",
                failure,
            )
        }
    }

    private fun reportAttempt(
        request: SourceHttpRequest,
        attemptNumber: Int,
        startedNanos: Long,
        statusCode: Int?,
        failure: IOException?,
    ) {
        runCatching {
            attemptObserver?.invoke(
                request,
                attemptNumber,
                (System.nanoTime() - startedNanos) / 1_000_000,
                statusCode,
                failure,
            )
        }
    }

    internal fun clientFor(request: SourceHttpRequest): OkHttpClient {
        val proxyConfig = request.proxyConfig
        validateDnsIpProxyCompatibility(proxyConfig, request.dnsIp)
        // Use the complete immutable proxy config as part of the key. A hash-only
        // suffix can collide for distinct credentials and reuse the wrong client.
        val key = ClientCacheKey(
            sourceId = request.sourceId,
            useCookieJar = request.useCookieJar,
            proxyConfig = proxyConfig,
        )
        val baseClient = clients.computeIfAbsent(key) {
            val jar = if (request.useCookieJar) {
                cookieJarProvider?.invoke(request.sourceId)
                    ?: cookieJars.computeIfAbsent(request.sourceId) { MemorySourceCookieJar() }
            } else NoSourceCookies
            val builder = OkHttpClient.Builder()
                .cookieJar(jar)
                .dns(Dns.SYSTEM)
                .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS)
                // Match pinned Legado TLS compatibility without disabling certificate checks.
                .connectionSpecs(
                    listOf(
                        ConnectionSpec.MODERN_TLS,
                        ConnectionSpec.COMPATIBLE_TLS,
                        ConnectionSpec.CLEARTEXT,
                    ),
                )
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .addNetworkInterceptor(SafeRedirectInterceptor)
            proxyConfig?.let { config ->
                val address = InetSocketAddress.createUnresolved(config.host, config.port)
                when (config.protocol) {
                    ProxyProtocol.HTTP -> {
                        builder.proxy(Proxy(Proxy.Type.HTTP, address))
                        config.credentials?.let { credentials ->
                            builder.proxyAuthenticator { _, response ->
                                val alreadyAuthorized = response.request.header("Proxy-Authorization") != null
                                val challenges = generateSequence(response as Response?) { it.priorResponse }
                                    .takeWhile { it.code == 407 }.count()
                                val supportsBasic = response.challenges().any {
                                    it.scheme.equals("Basic", ignoreCase = true)
                                }
                                if (
                                    !supportsBasic ||
                                    !shouldRetryProxyAuthentication(response.code, alreadyAuthorized, challenges)
                                ) null
                                else response.request.newBuilder()
                                    .header("Proxy-Authorization", Credentials.basic(credentials.username, credentials.password))
                                    .build()
                            }
                        }
                    }
                    ProxyProtocol.SOCKS4 -> builder.proxy(Proxy.NO_PROXY)
                        .dns(socks5ProxyDns)
                        .socketFactory(Socks4SocketFactory(config.host, config.port, Dns.SYSTEM))
                    // Use the explicit tunnel for both auth modes so the proxy host is
                    // resolved through the current Android default Network. The target
                    // hostname stays unresolved and is sent to the SOCKS5 proxy for remote DNS.
                    ProxyProtocol.SOCKS5 -> builder.proxy(Proxy.NO_PROXY)
                        .dns(socks5ProxyDns)
                        .socketFactory(Socks5SocketFactory(config.host, config.port, config.credentials, Dns.SYSTEM))
                }
            }
            builder.build()
        }
        val dnsAddresses = request.dnsIp?.let(::parseDnsIpAddresses)
        val dnsTargetHost = dnsAddresses?.let {
            request.url.toHttpUrlOrNull()?.host ?: throw IllegalArgumentException("dnsIp requires a valid HTTP URL")
        }
        if (request.timeoutMillis == null && request.readTimeoutMillis == null &&
            request.callTimeoutMillis == null && request.followRedirects == null && dnsAddresses == null
        ) return baseClient
        return baseClient.newBuilder().apply {
            dnsAddresses?.let { addresses ->
                dns(buildScopedDns(requireNotNull(dnsTargetHost), addresses, baseClient.dns))
            }
            request.timeoutMillis?.let { timeout ->
                connectTimeout(timeout, TimeUnit.MILLISECONDS)
                readTimeout(timeout, TimeUnit.MILLISECONDS)
                writeTimeout(timeout, TimeUnit.MILLISECONDS)
                callTimeout(timeout, TimeUnit.MILLISECONDS)
            }
            request.readTimeoutMillis?.let { readTimeout(it, TimeUnit.MILLISECONDS) }
            request.callTimeoutMillis?.let { callTimeout(it, TimeUnit.MILLISECONDS) }
            request.followRedirects?.let {
                followRedirects(it)
                followSslRedirects(true)
            }
        }.build()
    }

    private suspend fun awaitResponse(call: okhttp3.Call): Response =
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }

                override fun onResponse(call: okhttp3.Call, response: Response) {
                    if (continuation.isActive) {
                        continuation.resume(response)
                    } else {
                        response.close()
                    }
                }
            })
        }

    private fun readResponse(response: Response, preserveBodyBytes: Boolean): SourceHttpResponse {
        val responseBody = response.body
        val bytes = responseBody?.byteStream()?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxResponseBytes) {
                    throw IOException("Response exceeds configured ${maxResponseBytes}-byte limit")
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: ByteArray(0)
        // AnalyzeUrl's URL-option charset encodes query/form parameters only.
        // Honor an explicit HTTP charset first; when HTML omits it, match Legado's
        // EncodingDetect behavior by checking the document's meta charset before fallback.
        val contentTypeHeader = response.header("Content-Type")
            ?: responseBody?.contentType()?.toString()
        val headerMap = response.headers.names().associateWith { name ->
            response.headers.values(name)
        }
        return SourceHttpResponse(
            statusCode = response.code,
            finalUrl = response.request.url.toString(),
            headers = headerMap,
            body = decodeSourceResponseBody(bytes, contentTypeHeader),
            contentType = responseBody?.contentType()?.toString(),
            statusMessage = response.message,
            protocol = response.protocol.name,
            bodyBytes = bytes.takeIf { preserveBodyBytes },
            actualRequestMethod = response.request.method,
            actualRequestHeaders = response.request.headers.names().associateWith { name ->
                response.request.headers.values(name)
            },
            actualRequestBodyLength = response.request.body?.contentLength()?.takeIf { it >= 0L },
            actualRequestBodyContentType = response.request.body?.contentType()?.toString(),
            rawResponse = captureRawResponseMetadata(response),
        )
    }

    private fun captureRawResponseMetadata(
        response: Response,
        depth: Int = 0,
    ): SourceHttpResponseMetadata {
        require(depth <= MAX_RAW_RESPONSE_CHAIN_DEPTH) { "HTTP response chain exceeds the metadata depth limit" }
        val request = response.request
        return SourceHttpResponseMetadata(
            code = response.code,
            message = response.message,
            protocol = response.protocol.name,
            headers = response.headers.names().associateWith { name -> response.headers.values(name) },
            requestUrl = request.url.toString(),
            requestMethod = request.method,
            requestHeaders = request.headers.names().associateWith { name -> request.headers.values(name) },
            requestBodyLength = runCatching { request.body?.contentLength()?.takeIf { it >= 0L } }.getOrNull(),
            requestBodyContentType = request.body?.contentType()?.toString(),
            bodyContentLength = runCatching { response.body?.contentLength()?.takeIf { it >= 0L } }.getOrNull(),
            bodyContentType = response.body?.contentType()?.toString(),
            sentRequestAtMillis = response.sentRequestAtMillis,
            receivedResponseAtMillis = response.receivedResponseAtMillis,
            networkResponse = response.networkResponse?.let { captureRawResponseMetadata(it, depth + 1) },
            cacheResponse = response.cacheResponse?.let { captureRawResponseMetadata(it, depth + 1) },
            priorResponse = response.priorResponse?.let { captureRawResponseMetadata(it, depth + 1) },
        )
    }

    companion object {
        private const val MAX_RAW_RESPONSE_CHAIN_DEPTH = 8
        private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
        private val BODY_FORBIDDEN_METHODS = setOf("GET", "HEAD")
    }
}

/**
 * Decodes textual source responses using the response charset, then HTML's
 * own meta declaration. Legado performs the same meta lookup before its
 * statistical CharsetDetector fallback. GB18030 is used only when an HTML
 * body is not valid UTF-8 and supplies no explicit encoding declaration.
 */
private fun decodeSourceResponseBody(bytes: ByteArray, contentTypeHeader: String?): String {
    if (bytes.isEmpty()) return ""
    detectBomCharset(bytes)?.let { (charset, offset) ->
        return String(bytes, offset, bytes.size - offset, charset)
    }
    val declared = contentTypeHeader
        ?.let(HTTP_CHARSET_PATTERN::find)
        ?.groupValues
        ?.getOrNull(1)
        ?.let { name -> runCatching { java.nio.charset.Charset.forName(name) }.getOrNull() }
    if (declared != null) return String(bytes, declared)

    val html = isHtmlResponse(bytes, contentTypeHeader)
    if (html) {
        detectHtmlMetaCharset(bytes)?.let { return String(bytes, it) }
    }
    if (isValidUtf8(bytes)) return String(bytes, StandardCharsets.UTF_8)
    if (html) {
        // GB18030 is a superset of GBK/GB2312 and is present on Android/JVM.
        val legacyChinese = runCatching { java.nio.charset.Charset.forName("GB18030") }.getOrNull()
        if (legacyChinese != null) return String(bytes, legacyChinese)
    }
    return String(bytes, StandardCharsets.UTF_8)
}

private fun hasBytePrefix(bytes: ByteArray, prefix: ByteArray): Boolean =
    bytes.size >= prefix.size && prefix.indices.all { bytes[it] == prefix[it] }

private fun detectBomCharset(bytes: ByteArray): Pair<java.nio.charset.Charset, Int>? {
    val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    val utf16LeBom = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
    val utf16BeBom = byteArrayOf(0xFE.toByte(), 0xFF.toByte())
    return when {
        hasBytePrefix(bytes, utf8Bom) -> StandardCharsets.UTF_8 to utf8Bom.size
        hasBytePrefix(bytes, utf16LeBom) -> StandardCharsets.UTF_16LE to utf16LeBom.size
        hasBytePrefix(bytes, utf16BeBom) -> StandardCharsets.UTF_16BE to utf16BeBom.size
        else -> null
    }
}

private fun isHtmlResponse(bytes: ByteArray, contentTypeHeader: String?): Boolean {
    if (contentTypeHeader.orEmpty().contains("html", ignoreCase = true)) return true
    val prefix = String(bytes, 0, minOf(bytes.size, 512), StandardCharsets.ISO_8859_1)
    return HTML_PREFIX_PATTERN.containsMatchIn(prefix)
}

private fun detectHtmlMetaCharset(bytes: ByteArray): java.nio.charset.Charset? {
    val header = String(bytes, 0, minOf(bytes.size, 8 * 1024), StandardCharsets.ISO_8859_1)
    for (meta in HTML_META_PATTERN.findAll(header)) {
        val charsetName = META_CHARSET_PATTERN.find(meta.value)?.groupValues?.getOrNull(1)
            ?: continue
        val charset = runCatching { java.nio.charset.Charset.forName(charsetName) }.getOrNull()
        if (charset != null) return charset
    }
    return null
}

private fun isValidUtf8(bytes: ByteArray): Boolean = runCatching {
    StandardCharsets.UTF_8.newDecoder()
        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        .decode(java.nio.ByteBuffer.wrap(bytes))
}.isSuccess

private val HTTP_CHARSET_PATTERN =
    Regex("""(?i)(?:^|;)\s*charset\s*=\s*["']?([^;"'\s]+)""")
private val HTML_META_PATTERN = Regex("""(?is)<meta\b[^>]*>""")
private val META_CHARSET_PATTERN =
    Regex("""(?is)\bcharset\s*=\s*["']?\s*([A-Za-z0-9._:-]+)""")
private val HTML_PREFIX_PATTERN = Regex("""(?is)^\s*(?:<!doctype\s+html|<html\b|<head\b|<meta\b)""")

/** Retry transient connection, read and DNS failures for idempotent reads, but never TLS validation failures. */
internal fun shouldRetryIOException(method: String, error: IOException): Boolean {
    if (!method.equals("GET", ignoreCase = true) && !method.equals("HEAD", ignoreCase = true)) return false
    if (error is SSLException) return false
    return generateSequence(error as Throwable?) { it.cause }.any {
        it is UnknownHostException || it is SocketTimeoutException || it is SocketException || it is EOFException
    }
}

/** Retry only transient HTTP failures for idempotent source reads. */
internal fun shouldRetryHttpResponse(method: String, statusCode: Int): Boolean {
    val idempotentRead = method.equals("GET", ignoreCase = true) ||
        method.equals("HEAD", ignoreCase = true)
    return idempotentRead && statusCode in setOf(408, 425, 429, 500, 502, 503, 504, 520, 521, 522, 524)
}

/** In-memory cookie storage, scoped to one source by the owning client. */
internal class MemorySourceCookieJar : CookieJar {
    private val lock = Any()
    private val cookies = LinkedHashMap<String, Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = synchronized(lock) {
        val now = System.currentTimeMillis()
        cookies.forEach { cookie ->
            val key = "${cookie.domain}|${cookie.path}|${cookie.name}"
            if (cookie.expiresAt <= now) this.cookies.remove(key)
            else this.cookies[key] = cookie
        }
        // Serialize insertion and eviction: concurrent responses must not race
        // past the per-source memory limit.
        if (this.cookies.size > MAX_COOKIES) {
            val excess = this.cookies.size - MAX_COOKIES
            this.cookies.entries
                .sortedBy { it.value.expiresAt }
                .take(excess)
                .forEach { this.cookies.remove(it.key) }
        }
    }

    internal val size: Int get() = synchronized(lock) { cookies.size }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        val now = System.currentTimeMillis()
        cookies.entries.removeIf { it.value.expiresAt <= now }
        cookies.values.filter { it.matches(url) }
    }

    private companion object {
        const val MAX_COOKIES = 3_000
    }
}

private object NoSourceCookies : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = Unit
    override fun loadForRequest(url: HttpUrl): List<Cookie> = emptyList()
}


/**
 * Validates each redirect before OkHttp follows it. Source URLs may legitimately
 * redirect across hosts, but redirects must remain credential-free HTTP(S), and
 * HTTPS requests must never be downgraded to cleartext HTTP.
 */
internal data class SourceLoginHeaderContext(
    val sourceBaseUrl: String?,
    val automaticHeaders: Map<String, String>,
    val explicitHeaders: Map<String, String>,
    val initialRequestUrl: HttpUrl? = null,
)

/** Treat conventional and custom authentication/session headers as credentials. */
internal fun isCredentialHeader(name: String): Boolean {
    val normalized = name.lowercase().replace('_', '-')
    return normalized in setOf(
        "authorization",
        "proxy-authorization",
        "cookie",
        "cookie2",
        "api-key",
        "x-api-key",
        "x-auth-token",
        "x-access-token",
        "x-refresh-token",
        "x-session",
        "x-csrf-token",
        "x-xsrf-token",
    ) || normalized.contains("auth") ||
        normalized.contains("token") ||
        normalized.contains("session") ||
        normalized.contains("secret") ||
        normalized.contains("credential") ||
        normalized.endsWith("-key")
}

/** Explicit credentials are restricted to the exact original origin. */
internal fun isSameOrigin(initial: HttpUrl?, target: HttpUrl): Boolean =
    initial != null &&
        initial.scheme.equals(target.scheme, ignoreCase = true) &&
        initial.host.equals(target.host, ignoreCase = true) &&
        initial.port == target.port

/**
 * Reapplies saved login headers independently on every network exchange. Explicit
 * credentials are restored only for the exact initial origin; automatic login
 * headers use the source's registrable-domain boundary. Non-credential rule
 * headers retain OkHttp's normal redirect behavior.
 */
internal fun isSameRegistrableDomain(sourceBaseUrl: String?, target: HttpUrl): Boolean {
    val source = sourceBaseUrl?.toHttpUrlOrNull() ?: return false
    if (source.scheme != "http" && source.scheme != "https") return false
    if (source.username.isNotEmpty() || source.password.isNotEmpty()) return false
    if (target.scheme != "http" && target.scheme != "https") return false
    val sourceDomain = runCatching { source.topPrivateDomain() }.getOrNull() ?: return false
    val targetDomain = runCatching { target.topPrivateDomain() }.getOrNull() ?: return false
    return sourceDomain.equals(targetDomain, ignoreCase = true)
}

internal fun applySourceLoginHeaders(
    request: Request,
    context: SourceLoginHeaderContext?,
): Request {
    if (context == null) return request
    val explicitCredentialHeaders = context.explicitHeaders.filterKeys(::isCredentialHeader)
    if (context.automaticHeaders.isEmpty() && explicitCredentialHeaders.isEmpty()) return request

    val builder = request.newBuilder()
    context.automaticHeaders.keys.forEach(builder::removeHeader)
    explicitCredentialHeaders.keys.forEach(builder::removeHeader)

    if (isSameOrigin(context.initialRequestUrl, request.url)) {
        explicitCredentialHeaders.forEach { (name, value) -> builder.header(name, value) }
    }
    if (isSameRegistrableDomain(context.sourceBaseUrl, request.url)) {
        context.automaticHeaders.forEach { (name, value) -> builder.header(name, value) }
    }
    return builder.build()
}

private data class SourceRedirectTraceContext(
    val sourceRequest: SourceHttpRequest,
    val observer: (SourceHttpRequest, String, Int, String?) -> Unit,
)

internal object SafeRedirectInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val context = original.tag(SourceLoginHeaderContext::class.java)
        val scopedRequest = applySourceLoginHeaders(original, context)
        val response = chain.proceed(scopedRequest)
        if (response.code !in REDIRECT_CODES) return response
        val location = response.header("Location")
        runCatching {
            val trace = response.request.tag(SourceRedirectTraceContext::class.java)
            trace?.observer?.invoke(
                trace.sourceRequest,
                response.request.url.toString(),
                response.code,
                location,
            )
        }
        if (location == null) return response
        if (!isSafeRedirectTarget(response.request.url, location)) {
            response.close()
            throw IOException("Blocked unsafe or HTTPS-downgrade redirect")
        }
        return response
    }

    private val REDIRECT_CODES = setOf(300, 301, 302, 303, 307, 308)
}

internal fun isSafeRedirectTarget(from: HttpUrl, location: String): Boolean {
    val trimmedLocation = location.trim()
    val explicitScheme = Regex("^([A-Za-z][A-Za-z0-9+.-]*):").find(trimmedLocation)?.groupValues?.get(1)
    if (explicitScheme != null && !explicitScheme.equals("http", true) &&
        !explicitScheme.equals("https", true)
    ) return false
    val target = from.resolve(trimmedLocation) ?: return false
    if (target.scheme != "http" && target.scheme != "https") return false
    if (target.username.isNotEmpty() || target.password.isNotEmpty()) return false
    if (from.scheme == "https" && target.scheme != "https") return false
    return true
}
