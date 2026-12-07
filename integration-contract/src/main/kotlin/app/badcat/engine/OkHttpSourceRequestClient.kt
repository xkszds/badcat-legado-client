package app.badcat.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI
import java.net.InetAddress
import okhttp3.Response
import okhttp3.Interceptor
import okhttp3.Dns
import okhttp3.internal.publicsuffix.PublicSuffixDatabase
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.EOFException
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import java.nio.charset.Charset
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
    private val readTimeoutSeconds: Long = 60,
    private val writeTimeoutSeconds: Long = 30,
    private val maxResponseBytes: Long = 8L * 1024 * 1024,
    /** Optional host-owned cookie persistence; jars remain isolated by source ID. */
    private val cookieJarProvider: ((String) -> CookieJar)? = null,
    /** Bound source-generated request payloads before OkHttp buffers them. */
    private val maxRequestBytes: Long = 8L * 1024 * 1024,
) : SourceRequestClient {

    init {
        require(maxResponseBytes >= 0) { "Response byte limit must not be negative" }
        require(maxRequestBytes >= 0) { "Request byte limit must not be negative" }
    }

    private val cookieJars = ConcurrentHashMap<String, MemorySourceCookieJar>()
    private val clients = ConcurrentHashMap<String, OkHttpClient>()

    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
        if (request.sourceId.isBlank() || request.url.isBlank() ||
            request.url.length > MAX_REQUEST_URL_CHARS ||
            request.retryCount !in 0..5 ||
            request.timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }
        val method = request.method.uppercase()
        if (method !in SUPPORTED_METHODS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "HTTP method '$method' is not supported by the source transport",
            )
        }
        val parsedUrl = request.url.toHttpUrlOrNull()
        val rawUserInfo = runCatching { URI(request.url).rawUserInfo }.getOrNull()
        if (parsedUrl == null ||
            parsedUrl.scheme !in setOf("http", "https") ||
            rawUserInfo != null ||
            parsedUrl.username.isNotEmpty() ||
            parsedUrl.password.isNotEmpty()
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request URL must be an absolute HTTP(S) URL without embedded credentials",
            )
        }
        if (!sourceRequestHeadersAreSafe(request.headers)) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request headers exceed the configured count, character or size limits",
            )
        }
        val requestStartNanos = System.nanoTime()
        return try {
            val client = clientFor(request)
            val builder = Request.Builder().url(request.url)
            val explicitCookie = request.headers.entries
                .lastOrNull { it.key.equals("Cookie", ignoreCase = true) }
                ?.value
            if (explicitCookie != null) {
                builder.tag(
                    ExplicitCookieHeader::class.java,
                    ExplicitCookieHeader(explicitCookie, effectiveCookieDomain(parsedUrl)),
                )
            }
            request.headers.forEach { (name, value) ->
                if (!name.equals("Cookie", ignoreCase = true)) builder.header(name, value)
            }

            if (method !in BODY_FORBIDDEN_METHODS &&
                request.body?.let(::utf8EncodedLength)?.let { it > maxRequestBytes } == true
            ) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Request body exceeds configured ${maxRequestBytes}-byte limit",
                )
            }
            if (method in BODY_FORBIDDEN_METHODS && !request.body.isNullOrEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "HTTP method '$method' does not accept a request body",
                )
            }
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
            if (bodyForMethod?.contentLength()?.let { it > maxRequestBytes } == true) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Request body exceeds configured ${maxRequestBytes}-byte limit",
                )
            }
            builder.method(method, bodyForMethod)

            var attempt = 0
            while (true) {
                try {
                    val response = awaitResponse(client.newCall(builder.build()))
                    val parsed = response.use { readResponse(it, request.responseCharset) }
                    if (attempt < request.retryCount &&
                        shouldRetryHttpResponse(method, parsed.statusCode)
                    ) {
                        attempt++
                        // Retry only idempotent reads on transient server/rate-limit
                        // responses. Never replay arbitrary POST/PUT source actions.
                        delay((250L shl (attempt - 1).coerceAtMost(3)).coerceAtMost(2_000L))
                        continue
                    }
                    val elapsedMillis = ((System.nanoTime() - requestStartNanos) / 1_000_000L)
                        .coerceAtLeast(0L)
                        .coerceAtMost(Int.MAX_VALUE.toLong())
                        .toInt()
                    return EngineResult.Success(parsed.copy(callTime = elapsedMillis))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (io: IOException) {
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

    internal fun clientFor(request: SourceHttpRequest): OkHttpClient {
        val key = request.sourceId + if (request.useCookieJar) "|cookies" else "|no-cookies"
        val baseClient = clients.computeIfAbsent(key) {
            val jar = if (request.useCookieJar) {
                cookieJarProvider?.invoke(request.sourceId)
                    ?: cookieJars.computeIfAbsent(request.sourceId) { MemorySourceCookieJar() }
            } else {
                NoSourceCookies
            }
            OkHttpClient.Builder()
                .cookieJar(TrackingSourceCookieJar(jar))
                .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
                // Bound the complete request, including DNS, redirects and body consumption.
                .callTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                // Allow safe HTTP→HTTPS upgrades. SafeRedirectInterceptor below
                // independently blocks HTTPS→HTTP downgrade and unsafe targets.
                .followSslRedirects(true)
                .addNetworkInterceptor(CookieHeaderMergeInterceptor)
                .addNetworkInterceptor(SafeRedirectInterceptor)
                .build()
        }
        val requestUrl = requireNotNull(request.url.toHttpUrlOrNull()) {
            "DNS override requires a valid HTTP URL"
        }
        val dnsAddresses = request.dnsIp
            ?.takeIf(String::isNotBlank)
            ?.let(::parseDnsIpAddresses)
        if (request.timeoutMillis == null && request.followRedirects == null && dnsAddresses == null) {
            return baseClient
        }
        return baseClient.newBuilder().apply {
            request.timeoutMillis?.let { timeout ->
                // Pinned AnalyzeUrlNetworkOptions applies the URL option to
                // readTimeout and derives a bounded whole-call timeout. It does
                // not overwrite the shared connect/write timeout settings.
                readTimeout(timeout, TimeUnit.MILLISECONDS)
                callTimeout(derivedCallTimeoutMillis(timeout), TimeUnit.MILLISECONDS)
            }
            request.followRedirects?.let { enabled ->
                // Match pinned AnalyzeUrlNetworkOptions: the source option
                // controls both ordinary and protocol-changing redirects.
                followRedirects(enabled)
                followSslRedirects(enabled)
            }
            dnsAddresses?.let { addresses ->
                dns(buildScopedDns(requestUrl.host, addresses, baseClient.dns))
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

    private fun readResponse(response: Response, responseCharset: String?): SourceHttpResponse {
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
        val charset: Charset = responseCharset
            ?.takeUnless { it.equals("escape", ignoreCase = true) }
            ?.let { Charset.forName(it) }
            ?: responseBody?.contentType()?.charset(StandardCharsets.UTF_8)
            ?: StandardCharsets.UTF_8
        val headerMap = response.headers.names().associateWith { name ->
            response.headers.values(name)
        }
        return SourceHttpResponse(
            statusCode = response.code,
            finalUrl = response.request.url.toString(),
            headers = headerMap,
            body = String(bytes, charset),
            contentType = responseBody?.contentType()?.toString(),
            statusMessage = response.message,
            bodyBytes = bytes,
            // HEAD and protocol-defined no-content responses have no HTTP entity,
            // even when OkHttp exposes a non-null empty ResponseBody wrapper.
            bodyPresent = response.request.method != "HEAD" &&
                response.code !in setOf(204, 205, 304) &&
                response.code !in 100..199 &&
                responseBody != null,
        )
    }

    companion object {
        private const val MAX_REQUEST_URL_CHARS = 16 * 1024
        private val SUPPORTED_METHODS = setOf("GET", "HEAD", "POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
        private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
        private val BODY_FORBIDDEN_METHODS = setOf("GET", "HEAD")
    }
}


/** Parse only literal IPv4/IPv6 addresses, matching pinned AnalyzeUrlNetworkOptions. */
internal fun parseDnsIpAddresses(value: String): List<InetAddress> {
    val values = value.split(',')
        .map(String::trim)
        .filter(String::isNotEmpty)
    require(values.isNotEmpty()) { "dnsIp requires at least one IP address" }
    return values.map { parseDnsIpLiteral(it) }
}

private fun parseDnsIpLiteral(value: String): InetAddress {
    val unwrapped = when {
        value.startsWith('[') && value.endsWith(']') -> value.substring(1, value.lastIndex)
        value.startsWith('[') || value.endsWith(']') -> throw IllegalArgumentException("dnsIp must contain only IPv4 or IPv6 addresses")
        else -> value
    }
    require(unwrapped.isNotBlank() && unwrapped.none(Char::isWhitespace) && '%' !in unwrapped) {
        "dnsIp must contain only IPv4 or IPv6 addresses"
    }
    if (':' in unwrapped) {
        // Match the pinned parser: a colon-bearing literal is delegated to
        // InetAddress without imposing a separate Inet6Address subtype check.
        return runCatching { InetAddress.getByName(unwrapped) }
            .getOrElse { throw IllegalArgumentException("dnsIp must contain only IPv4 or IPv6 addresses", it) }
    }
    val parts = unwrapped.split('.')
    require(parts.size == 4 && parts.all { it.isNotEmpty() && it.all(Char::isDigit) }) {
        "dnsIp must contain only IPv4 or IPv6 addresses"
    }
    val address = ByteArray(4)
    parts.forEachIndexed { index, part ->
        val octet = part.toIntOrNull()?.takeIf { it in 0..255 }
            ?: throw IllegalArgumentException("dnsIp must contain only IPv4 or IPv6 addresses")
        address[index] = octet.toByte()
    }
    return InetAddress.getByAddress(address)
}

/** Port of pinned AnalyzeUrlNetworkOptions.derivedCallTimeoutMillis. */
internal fun derivedCallTimeoutMillis(readTimeoutMillis: Long): Long {
    val maxTimeout = Int.MAX_VALUE.toLong()
    val doubled = if (readTimeoutMillis > maxTimeout / 2) {
        maxTimeout
    } else {
        readTimeoutMillis * 2
    }
    return maxOf(60_000L, doubled)
}

/** Override DNS only for the request URL host; all other lookups use the normal resolver. */
internal fun buildScopedDns(
    targetHost: String,
    addresses: List<InetAddress>,
    fallback: Dns,
): Dns {
    require(targetHost.isNotBlank()) { "dnsIp requires a valid HTTP host" }
    require(addresses.isNotEmpty()) { "dnsIp requires at least one IP address" }
    return Dns { hostname ->
        if (hostname.equals(targetHost, ignoreCase = true)) addresses else fallback.lookup(hostname)
    }
}

/** Count UTF-8 bytes without allocating a second copy of an untrusted source body. */
internal fun utf8EncodedLength(value: String): Long {
    var bytes = 0L
    var index = 0
    while (index < value.length) {
        val char = value[index]
        bytes += when {
            char.code <= 0x7f -> 1
            char.code <= 0x7ff -> 2
            char.isHighSurrogate() && index + 1 < value.length && value[index + 1].isLowSurrogate() -> {
                index++
                4
            }
            char.isSurrogate() -> 1 // Java UTF-8 encoding replaces an unpaired surrogate with '?'
            else -> 3
        }
        index++
    }
    return bytes
}

/** Defense in depth for callers that bypass SourceRequestFactory or merge login headers. */
internal fun sourceRequestHeadersAreSafe(headers: Map<String, String>): Boolean {
    if (headers.size > 100) return false
    var totalChars = 0
    headers.forEach { (name, value) ->
        if (name.isBlank() || name.length > 256 ||
            name.any { it !in "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#$%&'*+-.^_`|~" } ||
            value.length > 8 * 1024 ||
            value.any { it == '\r' || it == '\n' || (it.code < 0x20 && it != '\t') || it.code == 0x7f }
        ) return false
        totalChars += name.length + value.length
        if (totalChars > 32 * 1024) return false
    }
    return true
}

/** Retry transient connection, read and DNS failures for idempotent reads, but never TLS validation failures. */
internal fun shouldRetryIOException(method: String, error: IOException): Boolean {
    if (!method.equals("GET", ignoreCase = true) && !method.equals("HEAD", ignoreCase = true)) return false
    if (error is SSLException) return false
    return generateSequence(error as Throwable?) { it.cause }.any {
        it is UnknownHostException || it is SocketTimeoutException || it is SocketException || it is EOFException || it is ProtocolException
    }
}

/** Retry only transient HTTP failures for idempotent source reads. */
internal fun shouldRetryHttpResponse(method: String, statusCode: Int): Boolean {
    val idempotentRead = method.equals("GET", ignoreCase = true) ||
        method.equals("HEAD", ignoreCase = true)
    return idempotentRead && statusCode in setOf(408, 425, 429, 500, 502, 503, 504)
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

/** Explicit Cookie headers are held out of BridgeInterceptor until each exchange. */
private data class ExplicitCookieHeader(
    val value: String,
    val originDomain: String?,
)

private object RequestCookieHeaderContext {
    private val loadedJarHeader = ThreadLocal<String?>()

    fun record(cookies: List<Cookie>) {
        loadedJarHeader.set(cookies.joinToString("; ") { "${it.name}=${it.value}" })
    }

    fun consume(): String = loadedJarHeader.get().orEmpty().also { loadedJarHeader.remove() }
}

private class TrackingSourceCookieJar(
    private val delegate: CookieJar,
) : CookieJar {
    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        delegate.loadForRequest(url).also(RequestCookieHeaderContext::record)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        delegate.saveFromResponse(url, cookies)
    }
}

/**
 * BridgeInterceptor may replace an explicit Cookie header with CookieJar output.
 * Rebuild the header from both inputs on every network exchange; CookieStore
 * values are merged last and therefore win same-name conflicts.
 */
private object CookieHeaderMergeInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val jarHeader = RequestCookieHeaderContext.consume()
        val explicit = request.tag(ExplicitCookieHeader::class.java)
            ?.takeIf { it.originDomain == null || it.originDomain == effectiveCookieDomain(request.url) }
            ?.value
        val merged = mergeCookieHeaders(explicit, jarHeader)
        val builder = request.newBuilder().removeHeader("Cookie")
        if (merged.isNotBlank()) builder.header("Cookie", merged)
        return chain.proceed(builder.build())
    }
}

private fun effectiveCookieDomain(url: HttpUrl): String {
    val host = url.host
    val ipv4Parts = host.split('.')
    val isIpv4 = ipv4Parts.size == 4 && ipv4Parts.all { part ->
        part.toIntOrNull()?.let { it in 0..255 } == true
    }
    if (host.contains(':') || isIpv4) return host
    return runCatching { PublicSuffixDatabase.get().getEffectiveTldPlusOne(host) }
        .getOrNull() ?: host
}

private fun mergeCookieHeaders(explicit: String?, cookieStore: String): String {
    val merged = LinkedHashMap<String, String>()
    fun append(raw: String?) {
        if (raw.isNullOrBlank()) return
        raw.split(';').forEach { part ->
            val pair = part.trim()
            val separator = pair.indexOf('=')
            if (separator <= 0) return@forEach
            val name = pair.substring(0, separator).trim()
            val value = pair.substring(separator + 1).trim()
            if (name.isNotBlank()) merged[name] = value
        }
    }
    append(explicit)
    append(cookieStore)
    return merged.entries.joinToString("; ") { (name, value) -> "$name=$value" }
}


/**
 * Validates each redirect before OkHttp follows it. Source URLs may legitimately
 * redirect across hosts, but redirects must remain credential-free HTTP(S), and
 * HTTPS requests must never be downgraded to cleartext HTTP.
 */
internal object SafeRedirectInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code !in REDIRECT_CODES) return response
        val location = response.header("Location") ?: return response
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
