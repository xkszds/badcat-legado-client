package app.badcat.client.runtime

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.URI
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

/** IPC client for the serialized WebView service in its own Android process. */
class AndroidSourceWebViewClient(
    context: Context,
    private val cookieBridge: (String) -> SourceWebViewCookieBridge = { id ->
        SourceWebViewCookieBridge(context.applicationContext, id)
    },
    private val hasSavedLoginHeaders: (String) -> Boolean = { false },
) : SourceWebViewClient {
    private val appContext = context.applicationContext
    private val gson = Gson()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
        val http = request.httpRequest
        val uri = runCatching { URI(http.url) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") ||
            uri.host.isNullOrBlank() || uri.rawUserInfo != null
        ) return fail(EngineErrorCode.INVALID_SOURCE, "WebView URL must be absolute HTTP(S) without credentials")
        if (http.method !in setOf("GET", "POST")) {
            return fail(EngineErrorCode.UNSUPPORTED_RULE, "WebView supports GET and form POST only")
        }
        val preloaded = request.preloadedResponse
        if (preloaded == null &&
            (http.proxyConfig != null || http.dnsIp != null || http.followRedirects == false)
        ) {
            return fail(
                EngineErrorCode.UNSUPPORTED_RULE,
                "WebView cannot safely apply source-specific proxy, DNS override, or redirect-disable options",
            )
        }
        if (preloaded == null &&
            (http.automaticLoginHeaders.isNotEmpty() || hasSavedLoginHeaders(http.sourceId))
        ) {
            return fail(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Saved login headers are blocked for WebView navigation because redirects cannot guarantee exact-origin credential scoping",
            )
        }
        if (request.delayMillis !in 0L..30_000L || (http.body?.length ?: 0) > 2 * 1024 * 1024) {
            return fail(EngineErrorCode.INVALID_SOURCE, "WebView delay or request body exceeds its limit")
        }
        val safeHeaders = setOf("accept", "accept-language", "cache-control", "pragma", "content-type")
        val unsafeHeader = if (preloaded == null) http.headers.keys.firstOrNull { name ->
            !name.equals("User-Agent", true) && name.lowercase() !in safeHeaders
        } else null
        if (unsafeHeader != null) {
            return fail(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This WebView adapter rejects custom headers that cannot be guaranteed origin-scoped across redirects",
            )
        }
        if (preloaded == null && http.method == "POST" && http.headers.any { (name, value) ->
                !name.equals("User-Agent", true) &&
                    !(name.equals("Content-Type", true) &&
                        value.substringBefore(';').trim().equals("application/x-www-form-urlencoded", true))
            }
        ) return fail(EngineErrorCode.UNSUPPORTED_RULE, "WebView POST cannot preserve these custom headers safely")

        val cookies = if (http.useCookieJar) runCatching {
            cookieBridge(http.sourceId).snapshotFor(preloaded?.finalUrl ?: http.url)
        }.getOrElse {
            return fail(EngineErrorCode.INVALID_SOURCE, "Unable to read source-scoped cookies", it)
        } else emptyList()

        val timeoutMillis = (http.timeoutMillis ?: 60_000L).coerceIn(1L, 120_000L)
        val payload = RequestPayload(
            requestId = UUID.randomUUID().toString(),
            sourceId = http.sourceId,
            url = http.url,
            method = http.method,
            headers = if (preloaded == null) http.headers.filterKeys { !it.equals("User-Agent", true) } else emptyMap(),
            userAgent = http.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value,
            body = if (preloaded == null) http.body else null,
            useCookieJar = http.useCookieJar,
            cookies = cookies,
            javaScript = request.javaScript,
            delayMillis = request.delayMillis,
            timeoutMillis = timeoutMillis,
            preloadedHtml = preloaded?.body,
            preloadedBaseUrl = preloaded?.finalUrl,
            preloadedStatusCode = preloaded?.statusCode,
            preloadedHeaders = preloaded?.headers,
            preloadedContentType = preloaded?.contentType,
        )
        val requestFile = File(appContext.cacheDir, "source-webview-request-" + payload.requestId + ".json")
        try {
            withContext(Dispatchers.IO) { requestFile.writeText(gson.toJson(payload), Charsets.UTF_8) }
        } catch (error: Exception) {
            return fail(EngineErrorCode.UNKNOWN, "Unable to stage WebView IPC request", error)
        }

        return try {
            withTimeout(timeoutMillis + request.delayMillis + 5_000L) {
                suspendCancellableCoroutine { continuation ->
                    var bound = false
                    var service: Messenger? = null
                    lateinit var connection: ServiceConnection
                    val reply = Messenger(Handler(Looper.getMainLooper()) { message ->
                        if (message.what == SourceWebViewIpc.RESULT && continuation.isActive) {
                            val raw = message.data.getString(SourceWebViewIpc.EXTRA_RESULT)
                            ioScope.launch {
                                val response = runCatching { gson.fromJson(raw, ResponsePayload::class.java) }.getOrNull()
                                val body = response?.bodyFileName?.let { name ->
                                    if (!name.matches(Regex("source-webview-result-[a-f0-9-]+\\.html"))) {
                                        null
                                    } else {
                                        val file = File(appContext.cacheDir, name)
                                        runCatching {
                                            require(file.canonicalFile.parentFile == appContext.cacheDir.canonicalFile)
                                            require(file.length() <= MAX_HTML_BYTES)
                                            file.readText(Charsets.UTF_8).also { file.delete() }
                                        }.getOrNull()
                                    }
                                }
                                val cookieSyncFailure = if (response?.success == true && http.useCookieJar) {
                                    val cookieUrl = response.finalUrl ?: preloaded?.finalUrl ?: http.url
                                    runCatching {
                                        cookieBridge(http.sourceId).mergeWebViewCookies(
                                            cookieUrl,
                                            response.webViewCookieHeader.orEmpty(),
                                        )
                                    }.exceptionOrNull()
                                } else null
                                val result = if (response == null) {
                                    fail(EngineErrorCode.UNKNOWN, "Invalid WebView service response")
                                } else if (cookieSyncFailure != null) {
                                    fail(EngineErrorCode.UNKNOWN, "Unable to synchronize WebView cookies", cookieSyncFailure)
                                } else if (!response.success) {
                                    fail(
                                        response.errorCode?.let { runCatching { EngineErrorCode.valueOf(it) }.getOrNull() }
                                            ?: EngineErrorCode.NETWORK,
                                        response.errorMessage ?: "WebView request failed",
                                    )
                                } else if (body == null) {
                                    fail(EngineErrorCode.UNKNOWN, "WebView result file is missing or invalid")
                                } else {
                                    EngineResult.Success(
                                        SourceHttpResponse(
                                            response.statusCode,
                                            response.finalUrl ?: http.url,
                                            response.headers ?: emptyMap(),
                                            body,
                                            response.contentType,
                                        ),
                                    )
                                }
                                withContext(Dispatchers.Main.immediate) {
                                    if (continuation.isActive) continuation.resume(result)
                                    if (bound) runCatching { appContext.unbindService(connection) }
                                }
                            }
                            true
                        } else true
                    })
                    connection = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName?, binder: android.os.IBinder?) {
                            service = Messenger(binder)
                            try {
                                service?.send(Message.obtain(null, SourceWebViewIpc.REQUEST).apply {
                                    data = Bundle().apply { putString(SourceWebViewIpc.EXTRA_PAYLOAD_FILE, requestFile.absolutePath) }
                                    replyTo = reply
                                })
                            } catch (error: RemoteException) {
                                if (continuation.isActive) continuation.resume(
                                    fail(EngineErrorCode.NETWORK, "Cannot send WebView IPC request", error),
                                )
                                if (bound) runCatching { appContext.unbindService(this) }
                            }
                        }
                        override fun onServiceDisconnected(name: ComponentName?) {
                            if (continuation.isActive) continuation.resume(
                                fail(EngineErrorCode.NETWORK, "WebView service process disconnected"),
                            )
                            if (bound) runCatching { appContext.unbindService(this) }
                        }
                    }
                    continuation.invokeOnCancellation {
                        requestFile.delete()
                        runCatching {
                            service?.send(Message.obtain(null, SourceWebViewIpc.CANCEL).apply {
                                data = Bundle().apply { putString(SourceWebViewIpc.EXTRA_REQUEST_ID, payload.requestId) }
                                replyTo = reply
                            })
                        }
                        if (bound) runCatching { appContext.unbindService(connection) }
                    }
                    try {
                        val intent = Intent(appContext, SourceWebViewService::class.java)
                        appContext.startService(intent)
                        bound = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
                        if (!bound && continuation.isActive) continuation.resume(
                            fail(EngineErrorCode.NETWORK, "Cannot bind WebView service"),
                        )
                    } catch (error: Exception) {
                        if (continuation.isActive) continuation.resume(
                            fail(EngineErrorCode.NETWORK, "Cannot start WebView service", error),
                        )
                    }
                }
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            fail(EngineErrorCode.RULE_TIMEOUT, "WebView request timed out")
        } finally {
            requestFile.delete()
        }
    }

    private fun fail(code: EngineErrorCode, message: String, cause: Throwable? = null) =
        EngineResult.Failure(code, message, cause)

    private companion object { const val MAX_HTML_BYTES = 8L * 1024L * 1024L }

    private data class RequestPayload(
        val requestId: String,
        val sourceId: String,
        val url: String,
        val method: String,
        val headers: Map<String, String>,
        val userAgent: String?,
        val body: String?,
        val useCookieJar: Boolean,
        val cookies: List<SourceWebViewCookieSnapshot>,
        val javaScript: String?,
        val delayMillis: Long,
        val timeoutMillis: Long,
        val preloadedHtml: String? = null,
        val preloadedBaseUrl: String? = null,
        val preloadedStatusCode: Int? = null,
        val preloadedHeaders: Map<String, List<String>>? = null,
        val preloadedContentType: String? = null,
    )
    private data class ResponsePayload(
        val success: Boolean,
        val statusCode: Int = 0,
        val finalUrl: String? = null,
        val headers: Map<String, List<String>>? = null,
        val bodyFileName: String? = null,
        val contentType: String? = null,
        val errorCode: String? = null,
        val errorMessage: String? = null,
        val webViewCookieHeader: String? = null,
    )
}

internal object SourceWebViewIpc {
    const val REQUEST = 1
    const val RESULT = 2
    const val CANCEL = 3
    const val EXTRA_PAYLOAD_FILE = "payloadFile"
    const val EXTRA_RESULT = "result"
    const val EXTRA_REQUEST_ID = "requestId"
}
