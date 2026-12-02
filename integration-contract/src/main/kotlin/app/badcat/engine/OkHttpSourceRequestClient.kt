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
import okhttp3.EventListener
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Handshake
import okhttp3.Protocol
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
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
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
    /** Per-call DNS/TCP/TLS/response lifecycle events; observer failures never affect requests. */
    private val networkEventObserver: ((SourceHttpRequest, SourceNetworkEvent) -> Unit)? = null,
    /** Injectable system DNS fallback; request-level dnsIp overrides remain host-scoped. */
    private val dns: Dns = Dns.SYSTEM,
    /** Source-scoped safe adjustments; fetched for each client selection. */
    private val transportProfileProvider: ((String) -> SourceTransportProfile?)? = null,
) : SourceRequestClient {

    private data class ClientCacheKey(
        val sourceId: String,
        val useCookieJar: Boolean,
        val proxyConfig: ProxyConfig?,
        val transportProfile: SourceTransportProfile?,
        val networkGeneration: Long,
    )

    private val cookieJars = ConcurrentHashMap<String, MemorySourceCookieJar>()
    private val clients = ConcurrentHashMap<ClientCacheKey, OkHttpClient>()
    private val networkGeneration = AtomicLong(0L)

    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
        if (request.sourceId.isBlank() || request.url.isBlank() ||
            request.retryCount !in 0..5 ||
            request.timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }
        return try {
            val baseClient = clientFor(request)
            // The base client is cached by source. Attach a fresh listener per execute()
            // so diagnostics always describe this request, never the first cached request.
            val client = networkEventObserver?.let { observer ->
                baseClient.newBuilder()
                    .eventListenerFactory { call -> SourceNetworkEventListener(request, observer) }
                    .build()
            } ?: baseClient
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
                    val parsed = response.use { readResponse(it, request.responseCharset) }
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

    /**
     * Rotate all cached clients after Android changes its default network (including
     * VPN connect/disconnect). Active calls may finish on their existing sockets,
     * but subsequent calls receive a fresh pool and cannot reuse a socket returned
     * to an old pool after this callback has run.
     */
    fun evictIdleConnectionsForNetworkChange() {
        networkGeneration.incrementAndGet()
        val staleClients = clients.values.toList()
        clients.clear()
        staleClients.forEach { client ->
            runCatching { client.connectionPool.evictAll() }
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
            transportProfile = transportProfileProvider?.invoke(request.sourceId),
            networkGeneration = networkGeneration.get(),
        )
        val baseClient = clients.computeIfAbsent(key) {
            val jar = if (request.useCookieJar) {
                cookieJarProvider?.invoke(request.sourceId)
                    ?: cookieJars.computeIfAbsent(request.sourceId) { MemorySourceCookieJar() }
            } else NoSourceCookies
            val builder = OkHttpClient.Builder()
                .cookieJar(jar)
                .dns(dns)
                .connectTimeout(
                    key.transportProfile?.connectTimeoutSeconds ?: connectTimeoutSeconds,
                    TimeUnit.SECONDS,
                )
                .readTimeout(
                    key.transportProfile?.readTimeoutSeconds ?: readTimeoutSeconds,
                    TimeUnit.SECONDS,
                )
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
                .apply {
                    if (key.transportProfile?.forceHttp1 == true) {
                        // Per-source fallback for observed HTTP/2 protocol resets.
                        // No in-flight request is replayed when the profile changes.
                        protocols(listOf(Protocol.HTTP_1_1))
                    }
                }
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
                        .socketFactory(Socks4SocketFactory(config.host, config.port, dns))
                    // Use the explicit tunnel for both auth modes so the proxy host is
                    // resolved through the current Android default Network. The target
                    // hostname stays unresolved and is sent to the SOCKS5 proxy for remote DNS.
                    ProxyProtocol.SOCKS5 -> builder.proxy(Proxy.NO_PROXY)
                        .dns(socks5ProxyDns)
                        .socketFactory(Socks5SocketFactory(config.host, config.port, config.credentials, dns))
                }
            }
            builder.build()
        }
        if (key.networkGeneration != networkGeneration.get()) {
            clients.remove(key, baseClient)
            runCatching { baseClient.connectionPool.evictAll() }
            return clientFor(request)
        }
        val dnsAddresses = request.dnsIp?.let(::parseDnsIpAddresses)
        val dnsTargetHost = dnsAddresses?.let {
            request.url.toHttpUrlOrNull()?.host ?: throw IllegalArgumentException("dnsIp requires a valid HTTP URL")
        }
        if (request.timeoutMillis == null && request.followRedirects == null && dnsAddresses == null) return baseClient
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
        )
    }

    companion object {
        private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
        private val BODY_FORBIDDEN_METHODS = setOf("GET", "HEAD")
    }
}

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


/** A redacted, per-call view of the actual OkHttp route and connection lifecycle. */
data class SourceNetworkEvent(
    val phase: String,
    val host: String? = null,
    val addresses: List<String> = emptyList(),
    val socketAddress: String? = null,
    val proxyType: String? = null,
    val protocol: String? = null,
    val tlsVersion: String? = null,
    val cipherSuite: String? = null,
    val elapsedMillis: Long,
    val error: String? = null,
    val statusCode: Int? = null,
)

private class SourceNetworkEventListener(
    private val request: SourceHttpRequest,
    private val observer: (SourceHttpRequest, SourceNetworkEvent) -> Unit,
) : EventListener() {
    private val startedNanos = System.nanoTime()

    private fun emit(
        phase: String,
        host: String? = null,
        addresses: List<String> = emptyList(),
        socketAddress: String? = null,
        proxy: Proxy? = null,
        protocol: Protocol? = null,
        handshake: Handshake? = null,
        error: IOException? = null,
        statusCode: Int? = null,
    ) {
        runCatching {
            observer(
                request,
                SourceNetworkEvent(
                    phase = phase,
                    host = host,
                    addresses = addresses,
                    socketAddress = socketAddress,
                    proxyType = request.proxyConfig?.protocol?.name ?: proxy?.type()?.name,
                    protocol = protocol?.toString(),
                    tlsVersion = handshake?.tlsVersion?.javaName,
                    cipherSuite = handshake?.cipherSuite?.javaName,
                    elapsedMillis = (System.nanoTime() - startedNanos) / 1_000_000,
                    error = error?.let { "${it.javaClass.simpleName}: ${it.message}" },
                    statusCode = statusCode,
                ),
            )
        }
    }

    override fun callStart(call: Call) = emit("callStart", host = call.request().url.host)

    override fun dnsStart(call: Call, domainName: String) =
        emit("dnsStart", host = domainName)

    override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) =
        emit("dnsEnd", host = domainName, addresses = inetAddressList.map { it.hostAddress ?: it.hostName })

    override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) =
        emit(
            "connectStart",
            host = call.request().url.host,
            socketAddress = inetSocketAddress.toString(),
            proxy = proxy,
        )

    override fun secureConnectStart(call: Call) =
        emit("tlsStart", host = call.request().url.host)

    override fun secureConnectEnd(call: Call, handshake: Handshake?) =
        emit("tlsEnd", host = call.request().url.host, handshake = handshake)

    override fun connectEnd(
        call: Call,
        inetSocketAddress: InetSocketAddress,
        proxy: Proxy,
        protocol: Protocol?,
    ) = emit(
        "connectEnd",
        host = call.request().url.host,
        socketAddress = inetSocketAddress.toString(),
        proxy = proxy,
        protocol = protocol,
    )

    override fun connectFailed(
        call: Call,
        inetSocketAddress: InetSocketAddress,
        proxy: Proxy,
        protocol: Protocol?,
        ioe: IOException,
    ) = emit(
        "connectFailed",
        host = call.request().url.host,
        socketAddress = inetSocketAddress.toString(),
        proxy = proxy,
        protocol = protocol,
        error = ioe,
    )

    override fun responseHeadersStart(call: Call) =
        emit("responseHeadersStart", host = call.request().url.host)

    override fun responseHeadersEnd(call: Call, response: Response) =
        emit(
            "responseHeadersEnd",
            host = response.request.url.host,
            protocol = response.protocol,
            statusCode = response.code,
        )

    override fun connectionAcquired(call: Call, connection: Connection) =
        emit(
            "connectionAcquired",
            host = call.request().url.host,
            socketAddress = connection.socket().remoteSocketAddress?.toString(),
            protocol = connection.protocol(),
        )

    override fun callEnd(call: Call) = emit("callEnd", host = call.request().url.host)

    override fun callFailed(call: Call, ioe: IOException) =
        emit("callFailed", host = call.request().url.host, error = ioe)
}
