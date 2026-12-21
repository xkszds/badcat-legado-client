package app.badcat.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cookie
import okhttp3.ConnectionSpec
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.internal.http.promisesBody
import okio.buffer
import okio.source
import org.brotli.dec.BrotliInputStream
import java.net.InetSocketAddress
import java.net.Proxy
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Build a replayable multipart body. File-backed RequestBody opens a fresh file
 * source on every write; byte and string parts are repeatable snapshots.
 */
internal fun buildLegadoMultipartBody(
    parts: List<SourceMultipartPart>,
    multipartType: String?,
): MultipartBody {
    val builder = MultipartBody.Builder()
    multipartType?.takeIf(String::isNotBlank)?.let { builder.setType(it.toMediaType()) }
    parts.forEach { part ->
        val mediaType = part.contentType?.takeIf(String::isNotBlank)?.toMediaType()
        val payload: RequestBody = when {
            part.file != null -> part.file.asRequestBody(mediaType)
            part.bytes != null -> part.bytes.toRequestBody(mediaType)
            else -> part.value!!.toRequestBody(mediaType)
        }
        if (part.fileName == null) {
            builder.addFormDataPart(part.name, part.value!!)
        } else {
            builder.addFormDataPart(part.name, part.fileName, payload)
        }
    }
    return builder.build()
}

/**
 * Concrete asynchronous HTTP transport for imported book sources.
 *
 * Redirects and TLS policy follow the pinned Legado client. The Android host can
 * provide the upstream domain-global CookieStore; cookie storage can be disabled per
 * request. It supports proxy-config-scoped HTTP/SOCKS clients, host-scoped DNS
 * overrides, static headers and upstream-compatible base64 data-URI reads. JavaScript URL expressions
 * and WebView execution remain outside this transport.
 */
class OkHttpSourceRequestClient(
    private val connectTimeoutSeconds: Long = 15,
    private val readTimeoutSeconds: Long = 60,
    private val writeTimeoutSeconds: Long = 15,
    /** Optional application-wide CookieStore; source identity is not part of upstream cookie scope. */
    private val cookieJarProvider: (() -> LegadoCookieStoreJar)? = null,
    /** Optional live AppConfig.userAgent provider; null leaves OkHttp's own fallback in place. */
    private val defaultUserAgentProvider: (() -> String?)? = null,
    /** Android host supplies ICU-compatible fallback charset detection. */
    private val responseCharsetDetector: ((ByteArray) -> String?)? = null,
    /** App-layer transport interceptor hook; the integration module never depends on Cronet classes. */
    private val cronetInterceptorProvider: ((java.util.concurrent.ExecutorService, LegadoCookieStoreJar) -> Interceptor?)? = null,
) : SourceRequestClient {

    /** Internal observation hook for deterministic transport lifecycle tests. */
    @Volatile
    internal var eventListenerFactory: EventListener.Factory = EventListener.Factory { EventListener.NONE }

    private data class ClientCacheKey(
        val proxy: LegadoProxyConfig?,
    )

    private val clients = ConcurrentHashMap<ClientCacheKey, OkHttpClient>()

    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
        executeInternal(request, null)

    override suspend fun executeStreaming(
        request: SourceHttpRequest,
        consumeBody: (java.io.InputStream) -> Unit,
    ): EngineResult<SourceHttpResponse> = executeInternal(request, consumeBody)


    override suspend fun executeOwned(
        request: SourceHttpRequest,
    ): EngineResult<SourceOwnedHttpResponse> {
        if (request.sourceId.isBlank() || request.url.isBlank() ||
            request.timeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.connectTimeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.callTimeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.maxResponseBodyBytes?.let { it < 0 } == true
        ) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Source identity and request URL must not be blank")
        }
        if (request.url.startsWith("data:")) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "A data URI has no live HTTP Call or ResponseBody to transfer",
            )
        }
        return try {
            val (client, preparedRequest) = prepareRequest(request)
            EngineResult.Success(
                awaitOwnedResponseWithRetry(client, preparedRequest, request.retryCount),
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

    /**
     * Returns ownership only after retry selection is complete. Until that point
     * cancellation closes the active response; after hand-off the caller owns both
     * the Call and the unconsumed live ResponseBody.
     */
    private suspend fun awaitOwnedResponseWithRetry(
        client: OkHttpClient,
        request: Request,
        retryCount: Int,
    ): SourceOwnedHttpResponse = suspendCancellableCoroutine { continuation ->
        val activeCall = java.util.concurrent.atomic.AtomicReference<okhttp3.Call?>()
        val transferLock = Any()
        var retriesRemaining = retryCount.coerceAtLeast(0)

        continuation.invokeOnCancellation {
            synchronized(transferLock) {
                activeCall.get()?.cancel()
            }
        }

        fun enqueueAttempt() {
            if (!continuation.isActive) return
            val call = client.newCall(request)
            activeCall.set(call)
            if (!continuation.isActive) {
                call.cancel()
                return
            }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }

                override fun onResponse(call: okhttp3.Call, response: Response) {
                    if (!continuation.isActive) {
                        response.close()
                        return
                    }
                    if (retriesRemaining > 0 && shouldRetryHttpResponse(response.code)) {
                        response.close()
                        retriesRemaining--
                        enqueueAttempt()
                        return
                    }
                    val owned = SourceOwnedHttpResponse(call, response)
                    synchronized(transferLock) {
                        if (continuation.isActive) {
                            continuation.resume(owned) { _, handedOff, _ -> handedOff.close() }
                        } else {
                            owned.close()
                        }
                    }
                }
            })
        }
        enqueueAttempt()
    }

    private suspend fun executeInternal(
        request: SourceHttpRequest,
        streamConsumer: ((java.io.InputStream) -> Unit)?,
    ): EngineResult<SourceHttpResponse> {
        if (request.sourceId.isBlank() || request.url.isBlank() ||
            request.timeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.connectTimeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.callTimeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true ||
            request.maxResponseBodyBytes?.let { it < 0 } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }
        return try {
            if (request.type != null && request.url.startsWith("data:")) {
                val bytes = LegadoBase64DataUri.decode(request.url, request.method)
                if (streamConsumer != null) {
                    java.io.ByteArrayInputStream(bytes).use(streamConsumer)
                    return EngineResult.Success(
                        SourceHttpResponse(
                            statusCode = 200,
                            finalUrl = "http://localhost/",
                            body = "",
                            statusMessage = "OK",
                            analyzeUrlType = request.type,
                        ),
                    )
                }
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        // Upstream StrResponse(url, hex) falls back to localhost
                        // because OkHttp Request.Builder does not accept data: URLs.
                        finalUrl = "http://localhost/",
                        body = bytes.toLowerHex(),
                        bodyBytes = bytes,
                        statusMessage = "OK",
                        analyzeUrlType = request.type,
                    ),
                )
            }
            val (client, preparedRequest) = prepareRequest(request)

            val callStartedAtNanos = System.nanoTime()
            val parsed = awaitResponseWithRetry(
                client = client,
                request = preparedRequest,
                retryCount = request.retryCount,
                encodeBodyAsHex = request.type != null,
                analyzeUrlType = request.type,
                streamConsumer = streamConsumer,
                responseBodyLimitBytes = request.maxResponseBodyBytes,
            )
            val callTimeMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - callStartedAtNanos)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
            EngineResult.Success(parsed.copy(callTime = callTimeMillis))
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


    /** Builds every source request through the same shared client and policy path. */
    private fun prepareRequest(request: SourceHttpRequest): Pair<OkHttpClient, Request> {
        val client = clientFor(request)
        val builder = Request.Builder().url(request.url)
        val injectDefaultUserAgent = request.injectDefaultUserAgentBeforeHeaders
            ?: request.headers.keys.none { it.equals("User-Agent", ignoreCase = true) }
        if (injectDefaultUserAgent) {
            defaultUserAgentProvider?.invoke()?.takeIf { it.isNotBlank() }?.let {
                builder.addHeader("User-Agent", it)
            }
        }
        request.headers.forEach { (name, value) -> builder.addHeader(name, value) }
        if (request.useCookieJar) {
            builder.header(COOKIE_JAR_HEADER, "1")
        } else {
            builder.removeHeader(COOKIE_JAR_HEADER)
        }
        builder.tag(
            LegadoCookieStoreKeyTag::class.java,
            request.cookieStoreKey?.let(::LegadoCookieStoreKeyTag),
        )
        builder.tag(
            LegadoCronetRequestPolicyTag::class.java,
            LegadoCronetRequestPolicyTag(
                useCronet = request.dnsIp.isNullOrBlank() && request.connectTimeoutMillis == null,
                followRedirects = request.followRedirects ?: true,
            ),
        )

        val method = request.method.uppercase()
        require(request.body == null || request.bodyBytes == null) {
            "String and raw-byte request bodies cannot be combined"
        }
        require(request.multipartParts.isEmpty() || (request.body == null && request.bodyBytes == null)) {
            "Multipart parts cannot be combined with a request body"
        }
        val requestBody = when {
            request.multipartParts.isNotEmpty() ->
                buildLegadoMultipartBody(request.multipartParts, request.multipartType)
            request.bodyBytes != null -> {
                val exactContentType = request.headers["Content-Type"]
                request.bodyBytes.copyOf().toRequestBody(
                    exactContentType?.takeIf(String::isNotBlank)?.toMediaType(),
                )
            }
            request.body != null -> request.body.let { body ->
            // AnalyzeUrl looks up headerMap["Content-Type"] with exact key casing.
            // It also routes every blank body through postForm, even when an
            // explicit Content-Type was supplied.
            val exactContentType = request.headers["Content-Type"]
            val contentType = if (request.preserveExplicitBodyContentType) {
                exactContentType?.takeIf(String::isNotBlank)?.toMediaType()
            } else {
                when {
                    body.isBlank() -> "application/x-www-form-urlencoded".toMediaType()
                    !exactContentType.isNullOrBlank() -> exactContentType.toMediaType()
                    exactContentType != null && exactContentType.isNotEmpty() ->
                        "application/json; charset=UTF-8".toMediaType()
                    body.trimStart().startsWith("{") ||
                        body.trimStart().startsWith("[") ||
                        body.trim().let { it.startsWith("<") && it.endsWith(">") } ->
                        "application/json; charset=UTF-8".toMediaType()
                    else -> "application/x-www-form-urlencoded".toMediaType()
                }
            }
            body.toRequestBody(contentType)
            }
            else -> null
        }
        val bodyForMethod = when {
            method in BODY_REQUIRED_METHODS -> requestBody
                ?: ByteArray(0).toRequestBody(null)
            method in BODY_FORBIDDEN_METHODS -> null
            else -> requestBody
        }
        builder.method(method, bodyForMethod)
        if (request.isJsoupConnection) {
            builder.tag(JsoupConnectionRequestTag::class.java, JsoupConnectionRequestTag)
        }

        return client to builder.build()
    }

    internal fun clientFor(request: SourceHttpRequest): OkHttpClient {
        require(request.proxy == null || request.dnsIp.isNullOrBlank()) {
            "dnsIp cannot be used together with a proxy"
        }
        // Pinned upstream caches proxy clients by ProxyConfig, not by source ID.
        val key = ClientCacheKey(request.proxy)
        val baseClient = clients.computeIfAbsent(key) {
            val jar = cookieJarProvider?.invoke() ?: MemoryLegadoCookieStoreJar()
            val dispatcher = okhttp3.Dispatcher()
            val builder = OkHttpClient.Builder()
                .dispatcher(dispatcher)
                .eventListenerFactory(eventListenerFactory)
                .cookieJar(jar)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val requestBuilder = original.newBuilder()
                    if (original.header("User-Agent") == "null") {
                        requestBuilder.removeHeader("User-Agent")
                    }
                    // Jsoup's pinned HttpURLConnection path does not use HttpHelper's
                    // application defaults. Keep those headers on AnalyzeUrl requests only;
                    // OkHttp supplies its own HTTP/1.1 Connection default when needed.
                    if (original.tag(JsoupConnectionRequestTag::class.java) == null) {
                        requestBuilder.addHeader("Keep-Alive", "300")
                        requestBuilder.addHeader("Connection", "Keep-Alive")
                        requestBuilder.addHeader("Cache-Control", "no-cache")
                    }
                    chain.proceed(requestBuilder.build())
                }
            // Cronet is a transport interceptor on the same per-proxy client dispatcher.
            // Proxied clients deliberately omit it, matching pinned HttpHelper.getProxyClient().
            if (request.proxy == null) {
                cronetInterceptorProvider?.invoke(dispatcher.executorService, jar)?.let(builder::addInterceptor)
            }
            builder
                // Match the pinned upstream DecompressInterceptor: advertise all three
                // supported encodings only when the source did not choose its own encoding
                // and the request is not a byte-range request.
                .addInterceptor(LegadoDecompressInterceptor)
                .addNetworkInterceptor { chain ->
                    val original = chain.request()
                    val saveCookies = original.header(COOKIE_JAR_HEADER) != null
                    // AnalyzeUrl always loads the persistent/session CookieStore,
                    // even when this source has disabled saving new CookieJar values.
                    val syntheticSourceCookie = original.tag(LegadoCookieStoreKeyTag::class.java)
                        ?.key
                        ?.let(jar::loadCookieHeaderForKey)
                    // The synthetic source namespace is injected once, just as AnalyzeUrl.setCookie()
                    // does before OkHttp starts. Clearing the tag prevents re-injection after redirects;
                    // URL-domain CookieStore values are still loaded on every network exchange.
                    val requestBuilder = original.newBuilder()
                        .removeHeader(COOKIE_JAR_HEADER)
                        .tag(LegadoCookieStoreKeyTag::class.java, null)
                    // AnalyzeUrl.setCookie merges source-key cookies first and explicit headers second.
                    val explicitAndSource = mergeLegadoCookieHeaders(
                        syntheticSourceCookie,
                        original.header("Cookie"),
                    )
                    val mergedCookie = mergeLegadoCookieHeaders(
                        explicitAndSource,
                        jar.loadCookieHeader(original.url),
                    )
                    if (mergedCookie != null) {
                        requestBuilder.header("Cookie", mergedCookie)
                    }
                    val outgoing = requestBuilder.build()
                    val response = chain.proceed(outgoing)
                    if (saveCookies) {
                        // The pinned upstream network interceptor saves every
                        // network response (including intermediate redirects) only
                        // when the per-request CookieJar marker is present.
                        jar.saveLegadoResponse(
                            outgoing.url,
                            Cookie.parseAll(outgoing.url, response.headers),
                        )
                    }
                    response
                }
                .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
                // Bound the complete request, including DNS, redirects and body consumption.
                .callTimeout(60, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .sslSocketFactory(LegadoUnsafeTls.socketFactory, LegadoUnsafeTls.trustManager)
                .hostnameVerifier(LegadoUnsafeTls.hostnameVerifier)
                .connectionSpecs(
                    listOf(
                        ConnectionSpec.MODERN_TLS,
                        ConnectionSpec.COMPATIBLE_TLS,
                        ConnectionSpec.CLEARTEXT,
                    ),
                )
                .followRedirects(true)
                // Upstream defaults both redirect modes to enabled; request options
                // toggle them together on the per-request client below.
                .followSslRedirects(true)
            configureProxy(builder, request.proxy)
            builder.build()
        }
        val dnsAddresses = request.dnsIp?.let(::parseLegadoDnsIpAddresses)
        val targetHost = dnsAddresses?.let {
            request.url.toHttpUrlOrNull()?.host
                ?: throw IllegalArgumentException("dnsIp requires a valid HTTP URL")
        }
        if (
            request.timeoutMillis == null &&
            request.connectTimeoutMillis == null &&
            request.callTimeoutMillis == null &&
            request.followRedirects == null &&
            dnsAddresses == null
        ) {
            return baseClient
        }
        return baseClient.newBuilder().apply {
            request.connectTimeoutMillis?.let { timeout ->
                connectTimeout(timeout, TimeUnit.MILLISECONDS)
            }
            dnsAddresses?.let {
                dns(buildLegadoScopedDns(requireNotNull(targetHost), it, baseClient.dns))
            }
            request.timeoutMillis?.let { timeout ->
                // AnalyzeUrl's timeout is a read timeout. The complete call gets
                // at least 60s or twice the read timeout, capped to OkHttp's max,
                // unless an explicit constructor callTimeout overrides it below.
                readTimeout(timeout, TimeUnit.MILLISECONDS)
                if (request.callTimeoutMillis == null) {
                    val derivedCallTimeout = maxOf(60_000L, timeout * 2L)
                        .coerceAtMost(Int.MAX_VALUE.toLong())
                    callTimeout(derivedCallTimeout, TimeUnit.MILLISECONDS)
                }
            }
            request.callTimeoutMillis?.let { callTimeout(it, TimeUnit.MILLISECONDS) }
            request.followRedirects?.let {
                // Pinned AnalyzeUrlNetworkOptions.buildRequestClient toggles
                // ordinary and HTTPS redirects together.
                followRedirects(it)
                followSslRedirects(it)
            }
        }.build()
    }

    private fun configureProxy(builder: OkHttpClient.Builder, proxy: LegadoProxyConfig?) {
        if (proxy == null) return
        if (proxy.protocol == LegadoProxyProtocol.SOCKS5 && proxy.credentials != null) {
            // OkHttp's built-in SOCKS proxy path cannot perform RFC 1929 auth.
            // Keep the destination hostname unresolved until the SOCKS5 tunnel.
            builder
                .proxy(Proxy.NO_PROXY)
                .dns(legadoSocks5ProxyDns)
                .socketFactory(LegadoSocks5SocketFactory(proxy.host, proxy.port, proxy.credentials))
            return
        }
        builder.proxy(
            Proxy(proxy.protocol.proxyType, InetSocketAddress(proxy.host, proxy.port)),
        )
        proxy.credentials?.takeIf { proxy.protocol == LegadoProxyProtocol.HTTP }?.let { credentials ->
            builder.proxyAuthenticator { _, response ->
                val challengeCount = response.consecutiveProxyChallengeCount()
                val hasAuthorization = response.request.header("Proxy-Authorization") != null
                if (!shouldRetryLegadoProxyAuthentication(response.code, hasAuthorization, challengeCount)) {
                    return@proxyAuthenticator null
                }
                response.request.newBuilder()
                    .header(
                        "Proxy-Authorization",
                        Credentials.basic(credentials.username, credentials.password),
                    )
                    .build()
            }
        }
    }

    /**
     * Keep the cancellable continuation suspended until the response body has
     * been fully consumed. This keeps invokeOnCancellation wired to Call.cancel()
     * during slow body reads, not only while waiting for response headers.
     */
    /**
     * Match upstream newCallResponse(retry): inspect the HTTP status before reading
     * the body, close retryable responses unread, and only consume the final response.
     * This matters when a retryable error response has a truncated/invalid body.
     */
    private suspend fun awaitResponseWithRetry(
        client: OkHttpClient,
        request: Request,
        retryCount: Int,
        encodeBodyAsHex: Boolean,
        analyzeUrlType: String?,
        streamConsumer: ((java.io.InputStream) -> Unit)?,
        responseBodyLimitBytes: Int?,
    ): SourceHttpResponse = suspendCancellableCoroutine { continuation ->
        val activeCall = java.util.concurrent.atomic.AtomicReference<okhttp3.Call?>()
        // Keep the response reachable while its (possibly transparently decompressed)
        // body is being read. Cancelling only the Call is not sufficient on every
        // OkHttp body/decompressor path; closing the active response also unblocks it.
        val activeResponse = java.util.concurrent.atomic.AtomicReference<Response?>()
        var retriesRemaining = retryCount.coerceAtLeast(0)

        continuation.invokeOnCancellation {
            activeCall.get()?.cancel()
            activeResponse.getAndSet(null)?.close()
        }

        fun enqueueAttempt() {
            if (!continuation.isActive) return
            val call = client.newCall(request)
            activeCall.set(call)
            if (!continuation.isActive) {
                call.cancel()
                return
            }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }

                override fun onResponse(call: okhttp3.Call, response: Response) {
                    if (!continuation.isActive) {
                        response.close()
                        return
                    }
                    if (retriesRemaining > 0 && shouldRetryHttpResponse(response.code)) {
                        response.close()
                        retriesRemaining--
                        enqueueAttempt()
                        return
                    }
                    activeResponse.set(response)
                    if (!continuation.isActive) {
                        activeResponse.compareAndSet(response, null)
                        response.close()
                        return
                    }
                    try {
                        val parsed = response.use {
                            readResponse(
                                it,
                                encodeBodyAsHex,
                                request.url.toString(),
                                analyzeUrlType,
                                streamConsumer,
                                responseBodyLimitBytes,
                            )
                        }
                        activeResponse.compareAndSet(response, null)
                        if (continuation.isActive) continuation.resume(parsed)
                    } catch (failure: Exception) {
                        activeResponse.compareAndSet(response, null)
                        if (continuation.isActive) continuation.resumeWithException(failure)
                    }
                }
            })
        }

        enqueueAttempt()
    }

    private fun readResponse(
        response: Response,
        encodeBodyAsHex: Boolean,
        originalRequestUrl: String,
        analyzeUrlType: String?,
        streamConsumer: ((java.io.InputStream) -> Unit)?,
        responseBodyLimitBytes: Int?,
    ): SourceHttpResponse {
        val responseBody = response.body
        if (streamConsumer != null) {
            if (response.code in 200..299) {
                try {
                    val input = responseBody?.byteStream() ?: java.io.ByteArrayInputStream(ByteArray(0))
                    input.use(streamConsumer)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    throw IOException("Failed to stream AnalyzeUrl response body", failure)
                }
            } else {
                runCatching { responseBody?.close() }
            }
            return SourceHttpResponse(
                statusCode = response.code,
                finalUrl = response.request.url.toString(),
                headers = response.headers.names().associateWith { name -> response.headers.values(name) },
                body = "",
                contentType = responseBody?.contentType()?.toString(),
                statusMessage = response.message,
                requestMethod = response.request.method,
                requestHeaders = response.request.headers.toMultimap(),
                protocol = response.protocol.toString(),
                bodyPresent = responseBody != null,
                analyzeUrlType = analyzeUrlType,
            )
        }
        // Match upstream ResponseBody.bytes(): consume the complete response entity.
        // The decompression interceptor runs first, so these are expanded entity bytes.
        val bytes = try {
            responseBody?.byteStream()?.use { it.readUpTo(responseBodyLimitBytes) } ?: ByteArray(0)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            throw IOException("Failed to read AnalyzeUrl response body", failure)
        }
        val bodyText = if (encodeBodyAsHex) {
            bytes.toLowerHex()
        } else {
            try {
                LegadoResponseTextDecoder.decode(
                    bytes = bytes,
                    contentTypeCharset = responseBody?.contentType()?.charset()?.name(),
                    charsetDetector = responseCharsetDetector,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // Charset/ICU failures occur while decoding a received response,
                // not while validating the source request.
                throw IOException("Failed to decode AnalyzeUrl response text", failure)
            }
        }
        if (encodeBodyAsHex) {
            // AnalyzeUrl wraps getByteArrayAwait() in StrResponse(url, hex).
            // That constructor synthesizes a 200/OK response around the original
            // AnalyzeUrl URL; HTTP status, redirect URL and headers are not exposed.
            return SourceHttpResponse(
                statusCode = 200,
                finalUrl = originalRequestUrl,
                body = bodyText,
                bodyBytes = bytes,
                statusMessage = "OK",
                analyzeUrlType = analyzeUrlType,
            )
        }
        val headerMap = response.headers.names().associateWith { name ->
            response.headers.values(name)
        }
        val retainedRawResponse = response.newBuilder().apply {
            // Keep body-less HTTP responses body-less; only replace an entity when
            // the HTTP status promises one and the original body was consumed.
            if (!response.promisesBody()) {
                body(ResponseBody.EMPTY)
            } else {
                responseBody?.let { body(bytes.toResponseBody(it.contentType())) }
            }
        }.build()
        return SourceHttpResponse(
            statusCode = response.code,
            finalUrl = response.request.url.toString(),
            headers = headerMap,
            body = bodyText,
            bodyBytes = bytes,
            contentType = responseBody?.contentType()?.toString(),
            statusMessage = response.message,
            requestMethod = response.request.method,
            requestHeaders = response.request.headers.toMultimap(),
            protocol = response.protocol.toString(),
            analyzeUrlType = analyzeUrlType,
            rawResponse = retainedRawResponse,
        )
    }

    private fun ByteArray.toLowerHex(): String = buildString(size * 2) {
        val digits = "0123456789abcdef"
        for (byte in this@toLowerHex) {
            val value = byte.toInt() and 0xff
            append(digits[value ushr 4])
            append(digits[value and 0x0f])
        }
    }

    companion object {
        private const val COOKIE_JAR_HEADER = "CookieJar"
        private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
        private val BODY_FORBIDDEN_METHODS = setOf("GET", "HEAD")
    }
}

private fun Response.consecutiveProxyChallengeCount(): Int {
    var count = 0
    var current: Response? = this
    while (current?.code == 407) {
        count++
        current = current.priorResponse
    }
    return count
}

/** Internal request tag carrying AnalyzeUrl's non-URL source CookieStore namespace. */
/** Legado newCallResponse retries completed failures, but never successful or redirect responses. */
internal fun shouldRetryHttpResponse(statusCode: Int): Boolean =
    statusCode !in 200..299 && statusCode !in 300..399

/**
 * In-memory fallback for hosts that do not provide durable Android preferences.
 * It follows the same registrable-domain/global name-value semantics as the
 * pinned upstream CookieStore; state lasts for the process lifetime.
 */
internal class MemoryLegadoCookieStoreJar : LegadoCookieStoreJar {
    override fun saveLegadoResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val domain = cookieDomainKey(url)
        synchronized(lockFor(domain)) {
            val values = cookieBuckets.getOrPut(domain) { linkedMapOf() }
            cookies.forEach { cookie -> values[cookie.name] = cookie.value }
        }
    }

    override fun loadCookieHeader(url: HttpUrl): String = loadCookieHeaderForKey(cookieDomainKey(url))

    override fun loadCookieHeaderForKey(key: String): String {
        if (key.isBlank()) return ""
        val domain = key
        return synchronized(lockFor(domain)) {
            val values = cookieBuckets.getOrPut(domain) { linkedMapOf() }
            var header = values.entries.joinToString("; ") { (name, value) -> "$name=$value" }
            while (header.length > MAX_COOKIE_HEADER_CHARS && values.isNotEmpty()) {
                values.remove(values.keys.random())
                header = values.entries.joinToString("; ") { (name, value) -> "$name=$value" }
            }
            header
        }
    }

    internal fun setCookieHeaderForKey(key: String, cookieHeader: String) {
        if (key.isBlank()) return
        val parsed = parseLegadoCookieHeader(cookieHeader)
        synchronized(lockFor(key)) {
            cookieBuckets[key] = parsed
        }
    }

    private fun lockFor(domain: String): Any = locks.computeIfAbsent(domain) { Any() }

    companion object {
        private const val MAX_COOKIE_HEADER_CHARS = 4_096
        private val locks = ConcurrentHashMap<String, Any>()
        private val cookieBuckets = ConcurrentHashMap<String, LinkedHashMap<String, String>>()

        internal fun clearForTests() {
            synchronized(cookieBuckets) {
                cookieBuckets.clear()
            }
        }
    }
}

private fun cookieDomainKey(url: HttpUrl): String {
    val host = url.host
    val isIpv4 = host.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))
    if (':' in host || isIpv4) return host
    return runCatching {
        okhttp3.internal.publicsuffix.PublicSuffixDatabase.get().getEffectiveTldPlusOne(host) ?: host
    }.getOrDefault(host)
}



private object JsoupConnectionRequestTag

private fun java.io.InputStream.readUpTo(maxBytes: Int?): ByteArray {
    if (maxBytes == null || maxBytes == 0) return readBytes()
    require(maxBytes > 0) { "Response body limit must be zero (unlimited) or greater" }
    val output = java.io.ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
    val buffer = ByteArray(8 * 1024)
    var remaining = maxBytes
    while (remaining > 0) {
        val count = read(buffer, 0, minOf(buffer.size, remaining))
        if (count < 0) break
        output.write(buffer, 0, count)
        remaining -= count
    }
    return output.toByteArray()
}

private const val LEGADO_ACCEPT_ENCODING = "gzip, deflate, br"

private fun Request.canUseLegadoTransparentDecompression(): Boolean =
    header("Accept-Encoding") == null && header("Range") == null

/**
 * Pinned Legado DecompressInterceptor parity. Decompression occurs before
 * readResponse captures the complete decompressed entity bytes just like
 * upstream ResponseBody.bytes().
 */
internal object LegadoDecompressInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val transparent = original.canUseLegadoTransparentDecompression()
        val jsoupConnection = original.tag(JsoupConnectionRequestTag::class.java) != null
        val request = if (transparent) {
            original.newBuilder().header("Accept-Encoding", LEGADO_ACCEPT_ENCODING).build()
        } else {
            original
        }
        val response = chain.proceed(request)
        // Jsoup advertises its own encoding header and manually decodes gzip/deflate.
        // Keep that behavior separate from Legado's transparent gzip/deflate/br policy.
        if ((!transparent && !jsoupConnection) || !response.promisesBody()) return response
        val body = response.body ?: return response
        if (body == ResponseBody.EMPTY) return response
        val encoding = response.header("Content-Encoding")?.lowercase()
        val decompressedSource = try {
            when (encoding) {
                "gzip" -> GZIPInputStream(body.byteStream()).source().buffer()
                "deflate" -> InflaterInputStream(body.byteStream(), Inflater(true)).source().buffer()
                "br" -> if (!jsoupConnection) BrotliInputStream(body.byteStream()).source().buffer() else return response
                else -> return response
            }
        } catch (failure: Throwable) {
            try {
                body.close()
            } catch (closeFailure: Throwable) {
                failure.addSuppressed(closeFailure)
            }
            when (failure) {
                is IOException -> throw failure
                is CancellationException -> throw failure
                is Error -> throw failure
                else -> throw IOException("Failed to decompress AnalyzeUrl response body", failure)
            }
        }
        val builder = response.newBuilder()
        if (!jsoupConnection) builder.removeHeader("Content-Encoding").removeHeader("Content-Length")
        return builder
            .body(decompressedSource.asResponseBody(body.contentType(), if (jsoupConnection) body.contentLength() else -1L))
            .build()
    }
}


/** Shared CookieStore.cookieToMap parser used by the core transport and Android persistence adapter. */
fun parseLegadoCookieHeader(cookieHeader: String): LinkedHashMap<String, String> =
    LinkedHashMap<String, String>().apply {
        cookieHeader.split(';').forEach { pair ->
            val separator = pair.indexOf('=')
            if (separator < 0) return@forEach
            val name = pair.substring(0, separator).trim()
            val value = pair.substring(separator + 1).trim()
            if (value.isNotBlank() || value == "null") put(name, value)
        }
    }
