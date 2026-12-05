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
import android.widget.Toast
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.BookSource
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewBatchClient
import app.badcat.engine.SourceWebViewRequest
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.URI
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/** IPC client for the serialized WebView service in its own Android process. */
class AndroidSourceWebViewClient(
    context: Context,
    private val cookieBridge: (String) -> SourceWebViewCookieBridge = { id ->
        SourceWebViewCookieBridge(context.applicationContext, id)
    },
    private val automaticLoginHeadersProvider: (String) -> Map<String, String> = { emptyMap() },
    private val rpcRequestExecutor: (suspend (String, String, BookSource, SourceHttpRequest, SourceHttpResponse?, SourceAnalyzeRuleContext, String, List<String?>) -> EngineResult<String>)? = null,
    private val hostEventListener: SourceWebViewHostEventListener? = null,
) : SourceWebViewClient, SourceWebViewBatchClient {
    private val appContext = context.applicationContext
    private val gson = Gson()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingRpcJobs = ConcurrentHashMap<String, kotlinx.coroutines.Job>()
    private val activeSessions = ConcurrentHashMap<String, ActiveSession>()
    private val batchContinuations = ConcurrentHashMap<String, CancellableContinuation<EngineResult<SourceHttpResponse>>>()
    private val nestedBatchSlots = Semaphore(2)

    override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
        val http = request.httpRequest
        val uri = runCatching { URI(http.url) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") ||
            uri.host.isNullOrBlank() || uri.rawUserInfo != null
        ) return fail(EngineErrorCode.INVALID_SOURCE, "WebView URL must be absolute HTTP(S) without credentials")
        if (http.method !in setOf("GET", "POST")) {
            return fail(EngineErrorCode.UNSUPPORTED_RULE, "WebView supports GET and form POST only")
        }
        if (!isAnalyzeRuleContextWithinLimits(request.ruleContext)) {
            return fail(EngineErrorCode.INVALID_SOURCE, "WebView AnalyzeRule context exceeds its size or field limits")
        }
        val preloaded = request.preloadedResponse
        if (request.delayMillis !in 0L..30_000L || (http.body?.length ?: 0) > 2 * 1024 * 1024) {
            return fail(EngineErrorCode.INVALID_SOURCE, "WebView delay or request body exceeds its limit")
        }
        val automaticLoginHeaders = http.automaticLoginHeaders.ifEmpty {
            runCatching { automaticLoginHeadersProvider(http.sourceId) }.getOrDefault(emptyMap())
        }
        val cookies = if (http.useCookieJar) runCatching {
            cookieBridge(http.sourceId).snapshotFor(preloaded?.finalUrl ?: http.url)
        }.getOrElse {
            return fail(EngineErrorCode.INVALID_SOURCE, "Unable to read source-scoped cookies", it)
        } else emptyList()

        val timeoutMillis = (http.callTimeoutMillis ?: http.readTimeoutMillis ?: http.timeoutMillis ?: 60_000L)
            .coerceIn(1L, 120_000L)
        val payload = RequestPayload(
            requestId = UUID.randomUUID().toString(),
            clientSessionId = CLIENT_SESSION_ID,
            sourceId = http.sourceId,
            sourceTag = request.source?.name?.takeIf { it.isNotBlank() } ?: http.sourceId,
            url = http.url,
            method = http.method,
            headers = http.headers.filterKeys { !it.equals("User-Agent", true) },
            automaticLoginHeaders = automaticLoginHeaders,
            sourceBaseUrl = http.sourceBaseUrl,
            analyzeRuleContext = request.ruleContext,
            userAgent = automaticLoginHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
                ?: http.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value,
            body = if (preloaded == null) http.body else null,
            useCookieJar = http.useCookieJar,
            cookies = cookies,
            javaScript = request.javaScript,
            initialResultJson = request.initialResultJson,
            delayMillis = request.delayMillis,
            sourceRegex = request.sourceRegex,
            timeoutMillis = timeoutMillis,
            preloadedHtml = preloaded?.body,
            preloadedBaseUrl = preloaded?.finalUrl,
            preloadedStatusCode = preloaded?.statusCode,
            preloadedHeaders = preloaded?.headers,
            preloadedContentType = preloaded?.contentType,
            preloadedStatusMessage = preloaded?.statusMessage,
        )
        val requestFile = File(appContext.cacheDir, "source-webview-request-" + payload.requestId + ".json")
        try {
            withContext(Dispatchers.IO) { requestFile.writeText(gson.toJson(payload), Charsets.UTF_8) }
        } catch (error: Exception) {
            return fail(EngineErrorCode.UNKNOWN, "Unable to stage WebView IPC request", error)
        }

        return try {
            // Verification helpers may wait for explicit user input for up to five minutes.
            // The service still applies its ordinary navigation timeout until that helper is invoked.
            withTimeout(timeoutMillis + request.delayMillis + 5 * 60_000L + 5_000L) {
                suspendCancellableCoroutine { continuation ->
                    var bound = false
                    var service: Messenger? = null
                    lateinit var connection: ServiceConnection
                    val reply = Messenger(Handler(Looper.getMainLooper()) { message ->
                        if (message.what == SourceWebViewIpc.RPC_COOKIE_SYNC) {
                            val requestId = message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID)
                            val callbackId = message.data.getString(SourceWebViewIpc.EXTRA_CALLBACK_ID)
                            val cookieUrl = message.data.getString(SourceWebViewIpc.EXTRA_COOKIE_URL)
                            val cookieHeader = message.data.getString(SourceWebViewIpc.EXTRA_COOKIE_HEADER)
                            if (requestId == payload.requestId && !callbackId.isNullOrBlank()) {
                                ioScope.launch {
                                    val failure = if (http.useCookieJar && !cookieUrl.isNullOrBlank() &&
                                        !cookieHeader.isNullOrBlank()
                                    ) {
                                        runCatching {
                                            cookieBridge(http.sourceId).mergeWebViewCookies(cookieUrl, cookieHeader)
                                        }.exceptionOrNull()
                                    } else IllegalArgumentException("Invalid nested WebView cookie sync payload")
                                    withContext(Dispatchers.Main.immediate) {
                                        runCatching {
                                            service?.send(Message.obtain(null, SourceWebViewIpc.RPC_COOKIE_SYNC_ACK).apply {
                                                data = Bundle().apply {
                                                    putString(SourceWebViewIpc.EXTRA_REQUEST_ID, payload.requestId)
                                                    putString(SourceWebViewIpc.EXTRA_CALLBACK_ID, callbackId)
                                                    putBoolean(SourceWebViewIpc.EXTRA_SUCCESS, failure == null)
                                                    putString(SourceWebViewIpc.EXTRA_ERROR,
                                                        failure?.localizedMessage ?: "Unable to persist nested WebView cookies")
                                                }
                                            })
                                        }
                                    }
                                }
                            }
                            true
                        } else if (message.what == SourceWebViewIpc.RPC_HOST_EVENT && continuation.isActive) {
                            val requestId = message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID).orEmpty()
                            val eventType = message.data.getString(SourceWebViewIpc.EXTRA_EVENT_TYPE).orEmpty()
                            val value = message.data.getString(SourceWebViewIpc.EXTRA_EVENT_VALUE).orEmpty()
                            if (SourceWebViewHostEventPolicy.shouldDeliver(payload.requestId, requestId, eventType, value)) {
                                val feedback = if (eventType == SourceWebViewHostEventPolicy.UP_CONFIG) {
                                    SourceWebViewHostEventDelivery.deliverUpConfig(hostEventListener, http.sourceId, value)
                                } else {
                                    val arguments = SourceWebViewHostEventPolicy.decodeAction(eventType, value)
                                    if (arguments == null) "书源请求的界面操作参数无效"
                                    else SourceWebViewHostEventDelivery.deliverAction(
                                        hostEventListener, http.sourceId, eventType, arguments,
                                    )
                                }
                                feedback?.let { Toast.makeText(appContext, it, Toast.LENGTH_LONG).show() }
                            }
                            true
                        } else if (message.what == SourceWebViewIpc.RPC_REQUEST && continuation.isActive) {
                            val rpc = runCatching {
                                gson.fromJson(
                                    message.data.getString(SourceWebViewIpc.EXTRA_RPC),
                                    RpcRequestPayload::class.java,
                                )
                            }.getOrNull()
                            if (rpc != null && rpc.requestId == payload.requestId) {
                                val rpcKey = "${payload.requestId}:${rpc.callbackId}"
                                val rpcJob = ioScope.launch(start = CoroutineStart.LAZY) {
                                    try {
                                    val source = request.source
                                    val outcome: EngineResult<String> = try {
                                        when (rpc.functionName) {
                                            "getVerificationCode" -> {
                                                val imageUrl = rpc.params.singleOrNull()?.takeIf { it != null && it.length < 64 * 1024 }
                                                val listener = hostEventListener
                                                if (imageUrl == null || listener == null) {
                                                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "验证码输入界面不可用或参数无效")
                                                } else EngineResult.Success(listener.onGetVerificationCode(http.sourceId, imageUrl))
                                            }
                                            "startBrowserAwait" -> {
                                                val values = rpc.params
                                                val url = values.getOrNull(0)?.takeIf { it.isNotBlank() }
                                                val title = values.getOrNull(1).orEmpty()
                                                val refetch = if (values.size < 3) true else values.getOrNull(2)?.toBooleanStrictOrNull()
                                                val html = values.getOrNull(3)
                                                val listener = hostEventListener
                                                if (source == null || rpcRequestExecutor == null || listener == null ||
                                                    url == null || url.length > 8 * 1024 || values.size !in 2..4 ||
                                                    refetch == null || title.length > 512 || (html?.length ?: 0) > 64 * 1024
                                                ) {
                                                    EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "浏览器验证参数无效或当前页面未接入")
                                                } else {
                                                    val browserResult = listener.onStartBrowserAwait(
                                                        http.sourceId, source.sourceType, rpc.callbackId, url, title, refetch, html,
                                                    )
                                                    rpcRequestExecutor.invoke(
                                                        payload.requestId, rpc.callbackId, source, http, preloaded,
                                                        request.ruleContext, "startBrowserAwaitResult",
                                                        listOf(url, browserResult.url, browserResult.html, refetch.toString(), (html != null).toString()),
                                                    )
                                                }
                                            }
                                            else -> {
                                                if (source == null || rpcRequestExecutor == null) {
                                                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE,
                                                        "WebView JavaScript RPC requires an in-process source runtime")
                                                } else rpcRequestExecutor.invoke(
                                                    payload.requestId, rpc.callbackId, source, http, preloaded,
                                                    request.ruleContext, rpc.functionName, rpc.params,
                                                )
                                            }
                                        }
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (error: Throwable) {
                                        EngineResult.Failure(
                                            if (rpc.functionName == "startBrowserAwait") EngineErrorCode.UNSUPPORTED_RULE else EngineErrorCode.NETWORK,
                                            error.localizedMessage ?: "WebView JavaScript RPC failed",
                                            error,
                                        )
                                    }
                                    val response = when (outcome) {
                                        is EngineResult.Success -> RpcResultPayload(
                                            payload.requestId, rpc.callbackId, true, outcome.value,
                                        )
                                        is EngineResult.Failure -> RpcResultPayload(
                                            payload.requestId, rpc.callbackId, false, outcome.message,
                                        )
                                    }
                                    val completedResponse = response
                                    withContext(Dispatchers.Main.immediate) {
                                        runCatching {
                                            service?.send(Message.obtain(null, SourceWebViewIpc.RPC_RESULT).apply {
                                                data = Bundle().apply {
                                                    putString(SourceWebViewIpc.EXTRA_RPC, gson.toJson(completedResponse))
                                                }
                                            })
                                        }
                                    }
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        // The synchronous JS worker is still blocked in requestRpcSync
                                        // when the user dismisses a foreground dialog/browser. Always
                                        // send a terminal result; parent-request cancellation makes
                                        // late results harmless because its waiter has already closed.
                                        deliverRpcCancellationResult {
                                            withContext(Dispatchers.Main.immediate) {
                                                runCatching {
                                                    service?.send(Message.obtain(null, SourceWebViewIpc.RPC_RESULT).apply {
                                                        data = Bundle().apply {
                                                            putString(
                                                                SourceWebViewIpc.EXTRA_RPC,
                                                                gson.toJson(
                                                                    RpcResultPayload(
                                                                        payload.requestId,
                                                                        rpc.callbackId,
                                                                        false,
                                                                        "WebView JavaScript RPC was cancelled",
                                                                    ),
                                                                ),
                                                            )
                                                        }
                                                    })
                                                }
                                            }
                                        }
                                        throw cancelled
                                    } finally {
                                        pendingRpcJobs.remove(rpcKey)
                                    }
                                }
                                pendingRpcJobs[rpcKey] = rpcJob
                                rpcJob.start()
                            }
                            true
                        } else if (message.what == SourceWebViewIpc.BATCH_WEBVIEW_RESULT) {
                            completeBatchResult(message, payload.requestId)
                            true
                        } else if (message.what == SourceWebViewIpc.RESULT && continuation.isActive) {
                            cancelPendingRpc(payload.requestId)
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
                                            response.statusMessage,
                                            response.priorResponse?.let { prior ->
                                                app.badcat.engine.SourceHttpPriorResponse(
                                                    prior.statusCode,
                                                    prior.url,
                                                    prior.statusMessage,
                                                )
                                            },
                                        ),
                                    )
                                }
                                activeSessions.remove(payload.requestId)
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
                            activeSessions[payload.requestId] = ActiveSession(service!!, reply)
                            try {
                                service?.send(Message.obtain(null, SourceWebViewIpc.REQUEST).apply {
                                    data = Bundle().apply { putString(SourceWebViewIpc.EXTRA_PAYLOAD_FILE, requestFile.absolutePath) }
                                    replyTo = reply
                                })
                            } catch (error: RemoteException) {
                                activeSessions.remove(payload.requestId)
                                if (continuation.isActive) continuation.resume(
                                    fail(EngineErrorCode.NETWORK, "Cannot send WebView IPC request", error),
                                )
                                if (bound) runCatching { appContext.unbindService(this) }
                            }
                        }
                        override fun onServiceDisconnected(name: ComponentName?) {
                            activeSessions.remove(payload.requestId)
                            if (continuation.isActive) continuation.resume(
                                fail(EngineErrorCode.NETWORK, "WebView service process disconnected"),
                            )
                            if (bound) runCatching { appContext.unbindService(this) }
                        }
                    }
                    continuation.invokeOnCancellation {
                        activeSessions.remove(payload.requestId)
                        cancelPendingRpc(payload.requestId)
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

    override suspend fun executeBatchChild(
        parentRequestId: String,
        request: SourceWebViewRequest,
    ): EngineResult<SourceHttpResponse> = nestedBatchSlots.withPermit {
        val session = activeSessions[parentRequestId]
            ?: return@withPermit fail(EngineErrorCode.CANCELLED, "Parent WebView session is no longer active")
        val http = request.httpRequest
        val uri = runCatching { URI(http.url) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") ||
            uri.host.isNullOrBlank() || uri.rawUserInfo != null
        ) return@withPermit fail(EngineErrorCode.INVALID_SOURCE, "Nested batch WebView URL must be credential-free HTTP(S)")
        if (http.method !in setOf("GET", "POST")) {
            return@withPermit fail(EngineErrorCode.UNSUPPORTED_RULE, "Nested batch WebView supports GET and POST only")
        }
        if (!isAnalyzeRuleContextWithinLimits(request.ruleContext)) {
            return@withPermit fail(EngineErrorCode.INVALID_SOURCE, "Nested batch AnalyzeRule context exceeds its limits")
        }
        val preloaded = request.preloadedResponse
        if (request.delayMillis !in 0L..30_000L || (preloaded?.body?.length ?: 0) > MAX_HTML_BYTES ||
            (http.body?.length ?: 0) > 2 * 1024 * 1024
        ) return@withPermit fail(EngineErrorCode.INVALID_SOURCE, "Nested batch WebView payload exceeds its limits")
        val automaticLoginHeaders = http.automaticLoginHeaders.ifEmpty {
            runCatching { automaticLoginHeadersProvider(http.sourceId) }.getOrDefault(emptyMap())
        }
        val cookies = if (http.useCookieJar) runCatching {
            cookieBridge(http.sourceId).snapshotFor(preloaded?.finalUrl ?: http.url)
        }.getOrElse {
            return@withPermit fail(EngineErrorCode.INVALID_SOURCE, "Unable to read nested source cookies", it)
        } else emptyList()
        val timeoutMillis = (http.timeoutMillis ?: 60_000L).coerceIn(1L, 120_000L)
        val childId = UUID.randomUUID().toString()
        val payload = RequestPayload(
            requestId = childId,
            clientSessionId = CLIENT_SESSION_ID,
            sourceId = http.sourceId,
            sourceTag = request.source?.name?.takeIf { it.isNotBlank() } ?: http.sourceId,
            url = http.url,
            method = http.method,
            headers = http.headers.filterKeys { !it.equals("User-Agent", true) },
            automaticLoginHeaders = automaticLoginHeaders,
            sourceBaseUrl = http.sourceBaseUrl,
            analyzeRuleContext = request.ruleContext,
            userAgent = automaticLoginHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
                ?: http.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value,
            body = if (preloaded == null) http.body else null,
            useCookieJar = http.useCookieJar,
            cookies = cookies,
            javaScript = request.javaScript,
            delayMillis = request.delayMillis,
            sourceRegex = request.sourceRegex,
            overrideUrlRegex = request.overrideUrlRegex,
            cacheFirst = request.cacheFirst,
            timeoutMillis = timeoutMillis,
            preloadedHtml = preloaded?.body,
            preloadedBaseUrl = preloaded?.finalUrl,
            preloadedStatusCode = preloaded?.statusCode,
            preloadedHeaders = preloaded?.headers,
            preloadedContentType = preloaded?.contentType,
            preloadedStatusMessage = preloaded?.statusMessage,
        )
        val requestFile = File(appContext.cacheDir, "source-webview-batch-request-$childId.json")
        try {
            withContext(Dispatchers.IO) {
                requestFile.writeText(
                    gson.toJson(BatchRequestPayload(parentRequestId, childId, payload)),
                    Charsets.UTF_8,
                )
            }
        } catch (error: Exception) {
            return@withPermit fail(EngineErrorCode.UNKNOWN, "Unable to stage nested batch WebView request", error)
        }
        try {
            withTimeout(timeoutMillis + request.delayMillis + 5_000L) {
                suspendCancellableCoroutine<EngineResult<SourceHttpResponse>> { continuation ->
                    batchContinuations[childId] = continuation
                    continuation.invokeOnCancellation {
                        batchContinuations.remove(childId, continuation)
                        requestFile.delete()
                        runCatching {
                            session.service.send(Message.obtain(null, SourceWebViewIpc.BATCH_WEBVIEW_CANCEL).apply {
                                data = Bundle().apply {
                                    putString(SourceWebViewIpc.EXTRA_REQUEST_ID, parentRequestId)
                                    putString(SourceWebViewIpc.EXTRA_CALLBACK_ID, childId)
                                }
                            })
                        }
                    }
                    try {
                        session.service.send(Message.obtain(null, SourceWebViewIpc.BATCH_WEBVIEW_REQUEST).apply {
                            data = Bundle().apply {
                                putString(SourceWebViewIpc.EXTRA_REQUEST_ID, parentRequestId)
                                putString(SourceWebViewIpc.EXTRA_CALLBACK_ID, childId)
                                putString(SourceWebViewIpc.EXTRA_PAYLOAD_FILE, requestFile.absolutePath)
                            }
                            replyTo = session.reply
                        })
                    } catch (error: Exception) {
                        batchContinuations.remove(childId, continuation)
                        if (continuation.isActive) continuation.resume(
                            fail(EngineErrorCode.NETWORK, "Cannot send nested batch WebView IPC request", error),
                        )
                    }
                }
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            fail(EngineErrorCode.RULE_TIMEOUT, "Nested batch WebView request timed out")
        } finally {
            requestFile.delete()
            batchContinuations.remove(childId)
        }
    }

    private fun completeBatchResult(message: Message, expectedParentId: String) {
        if (message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID) != expectedParentId) return
        val childId = message.data.getString(SourceWebViewIpc.EXTRA_CALLBACK_ID).orEmpty()
        val raw = message.data.getString(SourceWebViewIpc.EXTRA_RESULT)
        val continuation = batchContinuations.remove(childId)
        if (continuation == null) {
            val stale = runCatching { gson.fromJson(raw, ResponsePayload::class.java) }.getOrNull()
            stale?.bodyFileName?.takeIf {
                it.matches(Regex("source-webview-batch-result-[a-f0-9-]+\\.html"))
            }?.let { name ->
                runCatching {
                    val file = File(appContext.cacheDir, name)
                    require(file.canonicalFile.parentFile == appContext.cacheDir.canonicalFile)
                    file.delete()
                }
            }
            return
        }
        ioScope.launch {
            val response = runCatching { gson.fromJson(raw, ResponsePayload::class.java) }.getOrNull()
            val body = response?.bodyFileName?.let { name ->
                if (!name.matches(Regex("source-webview-batch-result-[a-f0-9-]+\\.html"))) null
                else {
                    val file = File(appContext.cacheDir, name)
                    runCatching {
                        require(file.canonicalFile.parentFile == appContext.cacheDir.canonicalFile)
                        require(file.length() <= MAX_HTML_BYTES)
                        file.readText(Charsets.UTF_8).also { file.delete() }
                    }.getOrNull()
                }
            }
            val result = when {
                response == null -> fail(EngineErrorCode.UNKNOWN, "Invalid nested batch WebView response")
                !response.success -> fail(
                    response.errorCode?.let { runCatching { EngineErrorCode.valueOf(it) }.getOrNull() }
                        ?: EngineErrorCode.NETWORK,
                    response.errorMessage ?: "Nested batch WebView request failed",
                )
                body == null -> fail(EngineErrorCode.UNKNOWN, "Nested batch WebView result file is missing or invalid")
                else -> EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = response.statusCode,
                        finalUrl = response.finalUrl.orEmpty(),
                        headers = response.headers ?: emptyMap(),
                        body = body,
                        contentType = response.contentType,
                        statusMessage = response.statusMessage,
                        priorResponse = response.priorResponse?.let {
                            app.badcat.engine.SourceHttpPriorResponse(it.statusCode, it.url, it.statusMessage)
                        },
                    ),
                )
            }
            withContext(Dispatchers.Main.immediate) {
                if (continuation.isActive) continuation.resume(result)
            }
        }
    }

    private fun isAnalyzeRuleContextWithinLimits(context: SourceAnalyzeRuleContext?): Boolean {
        if (context == null) return true
        if (context.page !in 1..1_000_000 || context.key.length > 2_048 ||
            (context.nextChapterUrl?.length ?: 0) > 8 * 1024 ||
            (context.title?.length ?: 0) > MAX_RULE_CONTEXT_VALUE_CHARS ||
            (context.paraData?.length ?: 0) > MAX_RULE_CONTEXT_VALUE_CHARS ||
            context.chapters.size > MAX_RULE_CONTEXT_CHAPTERS
        ) return false
        val maps = buildList {
            add(context.book)
            add(context.chapter)
            add(context.infoMap)
            addAll(context.chapters)
            add(context.localVariables)
        }
        if (maps.any { it.size > MAX_RULE_CONTEXT_MAP_ENTRIES }) return false
        if ((context.bookUrl?.length ?: 0) > 8 * 1024 ||
            (context.chapterUrl?.length ?: 0) > 8 * 1024
        ) return false
        var totalChars = context.key.length.toLong() +
            (context.title?.length ?: 0) +
            (context.nextChapterUrl?.length ?: 0) +
            (context.paraData?.length ?: 0) +
            (context.bookUrl?.length ?: 0) +
            (context.chapterUrl?.length ?: 0)
        for (map in maps) {
            for ((key, value) in map) {
                if (key.length > MAX_RULE_CONTEXT_KEY_CHARS || value.length > MAX_RULE_CONTEXT_VALUE_CHARS) {
                    return false
                }
                totalChars += key.length.toLong() + value.length
                if (totalChars > MAX_RULE_CONTEXT_TOTAL_CHARS) return false
            }
        }
        return totalChars <= MAX_RULE_CONTEXT_TOTAL_CHARS
    }

    private fun cancelPendingRpc(requestId: String) {
        val prefix = "$requestId:"
        pendingRpcJobs.entries.toList().forEach { entry ->
            if (entry.key.startsWith(prefix) && pendingRpcJobs.remove(entry.key, entry.value)) {
                entry.value.cancel()
            }
        }
    }

    private fun fail(code: EngineErrorCode, message: String, cause: Throwable? = null) =
        EngineResult.Failure(code, message, cause)

    private companion object {
        const val MAX_HTML_BYTES = 8L * 1024L * 1024L
        const val MAX_RULE_CONTEXT_CHAPTERS = 1_000
        const val MAX_RULE_CONTEXT_MAP_ENTRIES = 128
        const val MAX_RULE_CONTEXT_KEY_CHARS = 256
        const val MAX_RULE_CONTEXT_VALUE_CHARS = 64 * 1024
        const val MAX_RULE_CONTEXT_TOTAL_CHARS = 256 * 1024
        val CLIENT_SESSION_ID: String = UUID.randomUUID().toString()
    }

    private data class ActiveSession(val service: Messenger, val reply: Messenger)
    private data class BatchRequestPayload(
        val parentRequestId: String,
        val childRequestId: String,
        val request: RequestPayload,
    )
    private data class RequestPayload(
        val requestId: String,
        val clientSessionId: String,
        val sourceId: String,
        val sourceTag: String,
        val url: String,
        val method: String,
        val headers: Map<String, String>,
        val automaticLoginHeaders: Map<String, String> = emptyMap(),
        val sourceBaseUrl: String? = null,
        val analyzeRuleContext: SourceAnalyzeRuleContext? = null,
        val userAgent: String?,
        val body: String?,
        val useCookieJar: Boolean,
        val cookies: List<SourceWebViewCookieSnapshot>,
        val javaScript: String?,
        val initialResultJson: String? = null,
        val delayMillis: Long,
        val sourceRegex: String? = null,
        val overrideUrlRegex: String? = null,
        val cacheFirst: Boolean = false,
        val timeoutMillis: Long,
        val preloadedHtml: String? = null,
        val preloadedBaseUrl: String? = null,
        val preloadedStatusCode: Int? = null,
        val preloadedHeaders: Map<String, List<String>>? = null,
        val preloadedContentType: String? = null,
        val preloadedStatusMessage: String? = null,
    )
    private data class RpcRequestPayload(
        val requestId: String,
        val callbackId: String,
        val functionName: String,
        val params: List<String?> = emptyList(),
    )
    private data class RpcResultPayload(
        val requestId: String,
        val callbackId: String,
        val success: Boolean,
        val value: String,
    )
    private data class PriorResponsePayload(
        val statusCode: Int,
        val url: String,
        val statusMessage: String,
    )
    private data class ResponsePayload(
        val success: Boolean,
        val statusCode: Int = 0,
        val finalUrl: String? = null,
        val headers: Map<String, List<String>>? = null,
        val bodyFileName: String? = null,
        val contentType: String? = null,
        val statusMessage: String = "",
        val priorResponse: PriorResponsePayload? = null,
        val errorCode: String? = null,
        val errorMessage: String? = null,
        val webViewCookieHeader: String? = null,
    )
}

internal object SourceWebViewIpc {
    const val REQUEST = 1
    const val RESULT = 2
    const val CANCEL = 3
    const val RPC_REQUEST = 4
    const val RPC_RESULT = 5
    const val RPC_COOKIE_SYNC = 6
    const val RPC_COOKIE_SYNC_ACK = 7
    const val RPC_HOST_EVENT = 8
    const val BATCH_WEBVIEW_REQUEST = 9
    const val BATCH_WEBVIEW_RESULT = 10
    const val BATCH_WEBVIEW_CANCEL = 11
    const val EXTRA_EVENT_TYPE = "eventType"
    const val EXTRA_EVENT_VALUE = "eventValue"
    const val EXTRA_CALLBACK_ID = "callbackId"
    const val EXTRA_SUCCESS = "success"
    const val EXTRA_ERROR = "error"
    const val EXTRA_COOKIE_URL = "cookieUrl"
    const val EXTRA_COOKIE_HEADER = "cookieHeader"
    const val EXTRA_PAYLOAD_FILE = "payloadFile"
    const val EXTRA_RESULT = "result"
    const val EXTRA_REQUEST_ID = "requestId"
    const val EXTRA_RPC = "rpc"
}
