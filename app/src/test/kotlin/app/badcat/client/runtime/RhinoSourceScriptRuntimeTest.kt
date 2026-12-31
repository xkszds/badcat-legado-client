package app.badcat.client.runtime

import app.badcat.engine.BookSource
import io.legado.app.model.BatchContentContext
import app.badcat.engine.BookChapter
import app.badcat.engine.CssTocParser
import app.badcat.engine.EngineResult
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.htmlunit.corejs.javascript.Context
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Assert.assertNull
import org.junit.After
import org.junit.Before
import org.junit.Test
import io.legado.app.help.config.AppConfig
import io.legado.app.constant.AppConst
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.RequestBody.Companion.toRequestBody

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class RhinoSourceScriptRuntimeTest {
    @Before
    fun resetSharedJsScopeRegistryBeforeEachTest() {
        val context = RuntimeEnvironment.getApplication()
        android.provider.Settings.System.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
            "0123456789abcdef",
        )
        AppConst.install(context)
        AppConfig.install(context)
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeManagerRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
    }

    @After
    fun resetSharedJsScopeRegistryAfterEachTest() {
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeManagerRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
        io.legado.app.help.http.CookieStore.install(null)
    }


    @Test
    fun persistentJsGlobalRetainsBaseSourceWrapperButUsesNextEvaluationHostCallbacks() = runBlocking {
        val sourceId = "https://persistent-source-wrapper.example/"
        val jsLib = "var persistentWrapperLibraryReady = true;"
        val mainJs =
            "if (typeof globalThis.__retainedSourceWrapper === 'undefined') " +
                "globalThis.__retainedSourceWrapper = java.getSource();"
        val source = BookSource(
            id = sourceId,
            name = "Persistent source wrapper",
            baseUrl = sourceId,
            jsLib = jsLib,
            mainJs = mainJs,
            rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Persistent source wrapper","jsLib":"$jsLib","mainJs":"$mainJs"}""",
        )
        val calls = CopyOnWriteArrayList<Triple<String, String, Job?>>()
        val retainedBaseSourceWrappers = mutableListOf<Any?>()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, sourceBase, baseUrl, urlAndOptions, callTimeoutMillis, _, _, _, _ ->
                assertEquals(sourceId, requestedSource.id)
                assertEquals(sourceId, sourceBase?.getKey())
                retainedBaseSourceWrappers += sourceBase
                val activeJob = sourceBase?.getSourceNavigationContext()?.get(Job)
                assertTrue("Retained BaseSource wrapper must resolve the active evaluation Job", activeJob?.isActive == true)
                calls += Triple(baseUrl, "$urlAndOptions|$callTimeoutMillis", activeJob)
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = "$baseUrl$urlAndOptions",
                    body = "$baseUrl|$urlAndOptions|$callTimeoutMillis",
                )
            },
        )

        val first = runtime.evaluate(
            source,
            "globalThis.__retainedSourceWrapper.ajax('/first', 111)",
            mapOf("baseUrl" to "https://first-evaluation.example/book/"),
        )
        assertTrue("Expected first evaluation success, got $first", first is EngineResult.Success)
        assertEquals("https://first-evaluation.example/book/|/first|111", (first as EngineResult.Success).value)

        // mainJs deliberately leaves the first JS wrapper in globalThis. The second
        // evaluation must reactivate that same wrapper through the shared source state.
        val second = runtime.evaluate(
            source,
            "globalThis.__retainedSourceWrapper.ajax('/second', 222)",
            mapOf("baseUrl" to "https://second-evaluation.example/book/"),
        )
        assertTrue("Expected retained-wrapper evaluation success, got $second", second is EngineResult.Success)
        assertEquals("https://second-evaluation.example/book/|/second|222", (second as EngineResult.Success).value)
        assertEquals(
            listOf(
                "https://first-evaluation.example/book/|/first|111",
                "https://second-evaluation.example/book/|/second|222",
            ),
            calls.map { "${it.first}|${it.second}" },
        )
        assertTrue("Each invocation must expose its own active Job", calls[0].third !== calls[1].third)
        assertSame(
            "Both calls must dispatch through the exact BaseSource object retained in globalThis",
            retainedBaseSourceWrappers[0],
            retainedBaseSourceWrappers[1],
        )
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun sourceAndSourceApiUseTheRetainedPinnedBaseSourceSnapshot() = runBlocking {
        val sourceId = "https://source-identity.example/"
        val rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Pinned source identity","enabledCookieJar":false}"""
        val source = BookSource(
            id = sourceId,
            name = "Pinned source identity",
            baseUrl = sourceId,
            rawJson = rawJson,
        )
        val runtime = RhinoSourceScriptRuntime()

        val result = runtime.evaluate(
            source,
            "source.getKey() + '|' + sourceApi.getKey() + '|' + java.getSource().getKey()",
        )

        assertTrue("Expected pinned BaseSource bindings, got $result", result is EngineResult.Success)
        assertEquals("$sourceId|$sourceId|$sourceId", (result as EngineResult.Success).value)
        runtime.clearSourceState(sourceId)
    }


    @Test
    fun pinnedBaseSourceJsoupHelpersUseSharedTransportForOrdinaryAndPureJsSources() = runBlocking {
        val requests = CopyOnWriteArrayList<String>()
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequestForJsoup = { requestSource, baseUrl, method, url, body, headers, timeoutMillis ->
                assertNull("Transport worker must not inherit the active Rhino Context", Context.getCurrentContext())
                val userAgent = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value.orEmpty()
                val acceptEncoding = headers.entries.firstOrNull { it.key.equals("Accept-Encoding", ignoreCase = true) }?.value.orEmpty()
                requests += listOf(
                    requestSource.id,
                    baseUrl,
                    method,
                    url,
                    body.orEmpty(),
                    headers["X-Request"].orEmpty(),
                    headers.containsKey(io.legado.app.help.http.CookieManager.cookieJarHeader).toString(),
                    userAgent,
                    acceptEncoding,
                    timeoutMillis.toString(),
                ).joinToString("|")
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "$method:${body.orEmpty()}",
                    requestMethod = method,
                )
            },
        )
        val ordinaryId = "https://jsoup-host.example/source.json"
        val ordinary = BookSource(
            id = ordinaryId,
            name = "Jsoup host",
            baseUrl = "https://jsoup-host.example/",
            enabledCookieJar = true,
            rawJson = """{"bookSourceUrl":"$ordinaryId","bookSourceName":"Jsoup host","enabledCookieJar":true}""",
        )
        val ordinaryResult = runtime.evaluate(
            ordinary,
            """
                [
                  java.get('https://jsoup-host.example/get', '{"X-Request":"get"}', 123).body(),
                  java.head('https://jsoup-host.example/head', '{"X-Request":"head"}').body(),
                  java.post('https://jsoup-host.example/post', 'payload', '{"X-Request":"post"}', 456).body(),
                  java.get('https://jsoup-host.example/custom', '{"X-Request":"custom","user-agent":"custom-agent","accept-encoding":"identity"}', 789).body()
                ].join('|')
            """.trimIndent(),
        )
        assertTrue("Expected shared Jsoup transport result, got $ordinaryResult", ordinaryResult is EngineResult.Success)
        assertEquals("GET:|HEAD:|POST:payload|GET:", (ordinaryResult as EngineResult.Success).value)
        assertEquals(
            listOf(
                "$ordinaryId|${ordinary.baseUrl}|GET|https://jsoup-host.example/get||get|true|${org.jsoup.helper.HttpConnection.DEFAULT_UA}|gzip|123",
                "$ordinaryId|${ordinary.baseUrl}|HEAD|https://jsoup-host.example/head||head|true|${org.jsoup.helper.HttpConnection.DEFAULT_UA}|gzip|30000",
                "$ordinaryId|${ordinary.baseUrl}|POST|https://jsoup-host.example/post|payload|post|true|${org.jsoup.helper.HttpConnection.DEFAULT_UA}|gzip|456",
                "$ordinaryId|${ordinary.baseUrl}|GET|https://jsoup-host.example/custom||custom|true|custom-agent|identity|789",
            ),
            requests.toList(),
        )

        val jsId = "https://jsoup-pure.example/source.json"
        val mainJs = "function getViaJava() { return java.get('https://jsoup-pure.example/get').body(); }"
        val pureJs = BookSource(
            id = jsId,
            name = "Pure JS Jsoup",
            baseUrl = "https://jsoup-pure.example/",
            mainJs = mainJs,
            rawJson = """{"bookSourceUrl":"$jsId","bookSourceName":"Pure JS Jsoup","mainJs":"function getViaJava() { return java.get('https://jsoup-pure.example/get').body(); }"}""",
        )
        val pureJsResult = runtime.evaluate(pureJs, "getViaJava()")
        assertTrue("Expected pure-JS source to delegate Jsoup helpers, got $pureJsResult", pureJsResult is EngineResult.Success)
        assertEquals("GET:", (pureJsResult as EngineResult.Success).value)
        assertTrue(requests.last().startsWith("$jsId|${pureJs.baseUrl}|GET|https://jsoup-pure.example/get||"))
        assertTrue(requests.last().endsWith("|${org.jsoup.helper.HttpConnection.DEFAULT_UA}|gzip|30000"))
        runtime.clearSourceState(ordinaryId)
        runtime.clearSourceState(jsId)
    }

    @Test
    fun pureJsSourceUsesPinnedJsSourceEngineForJavaBinding() = runBlocking {
        val sourceId = "https://pure-js-identity.example/"
        val mainJs = "function getSourceKey() { return java.getSource().getKey(); }"
        val rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Pure JS identity","mainJs":"$mainJs"}"""
        val source = BookSource(
            id = sourceId,
            name = "Pure JS identity",
            baseUrl = sourceId,
            mainJs = mainJs,
            rawJson = rawJson,
        )
        val runtime = RhinoSourceScriptRuntime()

        val result = runtime.evaluate(
            source,
            "typeof java.callFunction + '|' + java.getSource().getKey() + '|' + source.getKey() + '|' + sourceApi.getKey() + '|' + String(source === sourceApi) + '|' + String(source.getMainJs())",
        )

        assertTrue("Expected pinned JsSourceEngine binding, got $result", result is EngineResult.Success)
        assertEquals("function|$sourceId|$sourceId|$sourceId|true|$mainJs", (result as EngineResult.Success).value)
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun pureJsEngineBindsBookSourceToRootAndKeepsNavigationBaseSourceOnJava() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val sourceId = "https://pure-js-engine-binding.example/"
        runtime.clearSourceState(sourceId)
        val mainJs = """
            function inspectBindings() {
                return String(source === sourceApi) + '|' +
                    String(source === expectedSource) + '|' +
                    String(sourceApi === expectedSource) + '|' +
                    String(typeof source.getMainJs === 'function') + '|' +
                    String(String(source.getMainJs()) === String(expectedMainJs)) + '|' +
                    java.getSource().getKey();
            }
        """.trimIndent()
        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = sourceId,
            bookSourceName = "Pure JS engine binding",
            mainJs = mainJs,
        )
        val navigationView = object : io.legado.app.data.entities.BaseSource by source {}
        val engine = io.legado.app.model.jsSource.JsSourceEngine(
            source,
            Dispatchers.IO,
            navigationView,
        )

        val result = engine.callFunction(
            "inspectBindings",
            listOf("expectedSource" to source, "expectedMainJs" to mainJs),
        )

        assertEquals("true|true|true|true|true|$sourceId", result)
        assertSame(navigationView, engine.getSource())
        assertTrue(engine.getSource() !== source)
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun jsSourceEnginePreservesTheTypedBatchContextProvider() {
        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = "https://batch-js.example/",
            bookSourceName = "Batch JS source",
        )
        val batchContext = io.legado.app.model.BatchContentContext(
            source,
            io.legado.app.data.entities.Book(),
            emptyList(),
        )
        val engine = io.legado.app.model.jsSource.JsSourceEngine(
            source,
            Dispatchers.IO,
            source,
        ) { batchContext }

        assertSame(batchContext, engine.getBatchContext())
        assertSame(source, engine.getSource())
    }


    @Test
    fun runtimeUsesTheInstalledPinnedCookieStoreAndCacheManagerGlobals() = runBlocking {
        val previousCookieBackend = io.legado.app.help.http.CookieStore.currentBackend()
        val previousCacheBackend = io.legado.app.help.CacheManager.currentBackend()
        val cookieBackend = object : io.legado.app.help.http.CookieStoreBackend {
            override fun getCookie(url: String): String = "global-cookie"
            override fun getPersistentCookie(url: String): String = ""
            override fun getSessionCookie(url: String): String = ""
            override fun saveResponseCookies(url: String, cookies: List<okhttp3.Cookie>) = Unit
            override fun removeCookieKey(url: String, key: String) = Unit
            override fun setCookie(url: String, cookie: String) = Unit
            override fun replaceCookie(url: String, cookie: String) = Unit
            override fun removeForUrl(url: String) = Unit
            override fun clearPersistentCookies() = Unit
        }
        io.legado.app.help.http.CookieStore.install(cookieBackend)
        try {
            val sourceId = "https://global-hosts.example/"
            val source = BookSource(
                id = sourceId,
                name = "Global host objects",
                baseUrl = sourceId,
                rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Global host objects"}""",
            )
            val runtime = RhinoSourceScriptRuntime(
                sourceCookieReader = { _, _ -> "wrong-fallback-cookie" },
            )
            val result = runtime.evaluate(
                source,
                "cache.put('global-cache-key', 'cache-value'); cookie.getCookie('https://cookie.example/') + '|' + cache.get('global-cache-key')",
            )

            assertTrue("Expected pinned global host objects, got $result", result is EngineResult.Success)
            assertEquals("global-cookie|cache-value", (result as EngineResult.Success).value)
            runtime.clearSourceState(sourceId)
        } finally {
            io.legado.app.help.http.CookieStore.install(previousCookieBackend)
            io.legado.app.help.CacheManager.install(previousCacheBackend)
        }
    }

    @Test
    fun sourceSharedGlobalStateKeyMatchesPinnedBaseSourceExtensionFormula() {
        val jsLib = "{\"common\":\"https://cdn.example/shared.js\"}"
        val sourceKey = "https://source.example/"
        assertEquals(
            "${remoteJsLibCacheKey(jsLib)}:io.legado.app.data.entities.BookSource:${remoteJsLibCacheKey(sourceKey)}",
            pinnedBaseSourceSharedGlobalStateKey(jsLib, sourceKey),
        )
    }

    @Test
    fun clearSourceStateInvalidatesPinnedBaseSourceSharedGlobalNamespace() = runBlocking {
        val source = BookSource(
            id = "https://shared-global-cleanup.example/",
            name = "Shared global cleanup",
            baseUrl = "https://shared-global-cleanup.example/",
            jsLib = "var sharedLibraryReady = true;",
        )
        val scopeOwnerRuntime = RhinoSourceScriptRuntime()
        val cleanupRuntime = RhinoSourceScriptRuntime()
        val write = scopeOwnerRuntime.evaluate(source, "globalThis.__sourceState = 41")
        assertTrue("Expected shared global write, got $write", write is EngineResult.Success)
        val read = scopeOwnerRuntime.evaluate(source, "globalThis.__sourceState")
        assertEquals("41.0", (read as EngineResult.Success).value)

        // A different runtime instance must invalidate the process-global source namespace.
        cleanupRuntime.clearSourceState(source.id)
        val afterClear = scopeOwnerRuntime.evaluate(source, "typeof globalThis.__sourceState")
        assertEquals("undefined", (afterClear as EngineResult.Success).value)
        cleanupRuntime.clearSourceState(source.id)
    }

    @Test
    fun analyzeUrlPageAndResultBindingsPreserveNullAndNumericTypes() = runBlocking {
        val source = BookSource(
            id = "https://analyze-url-null-bindings.example/",
            name = "AnalyzeUrl nullable binding fixture",
            baseUrl = "https://analyze-url-null-bindings.example/",
        )
        val runtime = RhinoSourceScriptRuntime()

        val nullBindings = runtime.evaluateAnalyzeUrl(
            source = source,
            script = "key === null && page === null && result === null",
            key = null,
            page = null,
            result = null,
            baseUrl = source.baseUrl,
        )
        assertTrue("Expected null AnalyzeUrl bindings, got $nullBindings", nullBindings is EngineResult.Success)
        assertEquals("true", (nullBindings as EngineResult.Success).value)

        val adapterBindings = RhinoEmbeddedUrlScriptEvaluator(source, runtime)
            .evaluate("key === null && page === null && result === null", null, null)
        assertTrue("Expected adapter to retain null bindings, got $adapterBindings", adapterBindings is EngineResult.Success)
        assertEquals("true", (adapterBindings as EngineResult.Success).value)

        val numericBindings = runtime.evaluateAnalyzeUrl(
            source = source,
            script = "page === 2 && page + 1 === 3 && result === 'current-url'",
            key = "keyword",
            page = 2,
            result = "current-url",
            baseUrl = source.baseUrl,
        )
        assertTrue("Expected typed AnalyzeUrl bindings, got $numericBindings", numericBindings is EngineResult.Success)
        assertEquals("true", (numericBindings as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun acceptsSourceScriptsBindingsAndArrayResultsBeyondLocalCaps() = runBlocking {
        val source = BookSource(
            id = "https://large-source-runtime.example/",
            name = "Large source runtime",
            baseUrl = "https://large-source-runtime.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val largeScript = "/*" + "x".repeat(128 * 1024 + 1) + "*/ 'ok'"
        val scriptResult = runtime.evaluate(source, largeScript)
        assertTrue("Expected large script to execute, got $scriptResult", scriptResult is EngineResult.Success)
        assertEquals("ok", (scriptResult as EngineResult.Success).value)

        val largeBinding = "v".repeat(64 * 1024 + 1)
        val bindingResult = runtime.evaluate(source, "result.length", mapOf("result" to largeBinding))
        assertTrue("Expected large binding to be preserved, got $bindingResult", bindingResult is EngineResult.Success)
        assertEquals(largeBinding.length.toString(), (bindingResult as EngineResult.Success).value)

        val arrayResult = runtime.evaluate(source, "Array(1001).fill('x')")
        assertTrue("Expected array result over 1000 items, got $arrayResult", arrayResult is EngineResult.Success)
        assertEquals(1001, (arrayResult as EngineResult.Success).value.split('\n').size)

        val largeKey = "k".repeat(257)
        val largeValue = "s".repeat(16 * 1024 + 1)
        assertTrue(runtime.putString(source, largeKey, largeValue) is EngineResult.Success)
        assertEquals(largeValue, (runtime.getString(source, largeKey) as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun coverDecodeScriptReceivesAndReturnsRawByteArray() = runBlocking {
        val source = BookSource(
            id = "https://cover-decode.example/",
            name = "Cover decode fixture",
            baseUrl = "https://cover-decode.example/",
        )
        val bytes = byteArrayOf(8, 7, 6, 5, 4)
        val runtime = RhinoSourceScriptRuntime()

        val result = runtime.decodeCoverImageStream(
            source = source,
            script = "result.read(); java.base64DecodeBytes('AAECAf8=')",
            src = "https://cdn.example/cover.png",
            input = java.io.ByteArrayInputStream(bytes),
        )

        assertTrue("Expected byte-array cover decode result, got $result", result is EngineResult.Success)
        assertEquals(byteArrayOf(0, 1, 2, 1, -1).toList(), (result as EngineResult.Success).value.toList())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxHostCallbackUsesFreshAnalyzeUrlBindingsAndSharedSourceGlobal() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-context.example/",
            name = "Nested ajax context fixture",
            baseUrl = "https://nested-ajax-context.example/",
            jsLib = "function nestedSharedHelper() { return 'shared-helper'; }",
        ).withPinnedRawJson()
        val lockRequests = AtomicInteger()
        var callbackThreadId = -1L
        var callbackContext: Context? = null
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, sourceBase, baseUrl, raw, callTimeoutMillis, skipRateLimit, isTest, evaluateNested, _ ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.id, sourceBase?.getKey())
                assertEquals(null, callTimeoutMillis)
                assertEquals(false, skipRateLimit)
                assertEquals(false, isTest)
                assertEquals(source.baseUrl, baseUrl)
                assertEquals("/nested", raw)
                callbackThreadId = Thread.currentThread().id
                callbackContext = Context.getCurrentContext()
                val nestedValue = evaluateNested(
                    "globalThis.ajaxShared = globalThis.ajaxShared + '-nested'; " +
                        "result + ':' + globalThis.ajaxShared + ':' + nestedSharedHelper()",
                    "nested-input",
                )
                assertSame(callbackContext, Context.getCurrentContext())
                assertEquals(callbackThreadId, Thread.currentThread().id)
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = baseUrl,
                    body = "ajax:$nestedValue",
                )
            },
            onSourceEvaluationLockRequested = { requestedId ->
                assertEquals(source.id, requestedId)
                lockRequests.incrementAndGet()
            },
        )

        val result = runtime.evaluate(
            source,
            "globalThis.ajaxShared = 'outer'; var result = 'outer-result'; " +
                "let lexicalAjaxValue = 'outer-lexical'; " +
                "var ajaxResponse = java.ajax('/nested'); " +
                "lexicalAjaxValue + '|' + ajaxResponse + '|' + result",
        )

        assertTrue("Expected successful nested app-runtime evaluation, got $result", result is EngineResult.Success)
        assertEquals(
            "outer-lexical|ajax:nested-input:outer-nested:shared-helper|outer-result",
            (result as EngineResult.Success).value,
        )
        assertTrue("The Rhino host callback must have run", callbackThreadId >= 0L)
        assertTrue("The nested evaluation must reuse an active Context", callbackContext != null)
        assertEquals("Nested evaluation must not request the source Mutex again", 1, lockRequests.get())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedAjaxAdapterRunsUrlJsTransportAndBodyJsInPinnedThreadOrder() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-adapter.example/",
            name = "Nested ajax adapter fixture",
            baseUrl = "https://nested-ajax-adapter.example/",
            jsLib = "function nestedSharedHelper() { return 'shared-helper'; }",
        ).withPinnedRawJson()
        val events = CopyOnWriteArrayList<String>()
        val lockRequests = AtomicInteger()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                events += "transport"
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "body",
                    ),
                )
            }
        }
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        var callbackThreadId = -1L
        var callbackContext: Context? = null
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, _, baseUrl, raw, _, _, _, evaluateNested, executeTransport ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.baseUrl, baseUrl)
                assertTrue(raw.startsWith("/nested,"))
                callbackThreadId = Thread.currentThread().id
                callbackContext = Context.getCurrentContext()

                val prepared = adapter.prepare(
                    requestedSource,
                    baseUrl,
                    raw,
                    evaluateUrlJs = { script, result, scriptBaseUrl ->
                        events += "url-js"
                        assertEquals(callbackThreadId, Thread.currentThread().id)
                        assertSame(callbackContext, Context.getCurrentContext())
                        evaluateNested(script, result, scriptBaseUrl)?.toString()
                    },
                    evaluateBodyJs = { script, result, scriptBaseUrl ->
                        events += "body-js"
                        assertEquals(callbackThreadId, Thread.currentThread().id)
                        assertSame(callbackContext, Context.getCurrentContext())
                        evaluateNested(script, result, scriptBaseUrl).toString()
                    },
                )
                val response = executeTransport { adapter.executeTransport(prepared) }
                assertSame(callbackContext, Context.getCurrentContext())
                val completed = adapter.complete(prepared, response) { script, result, scriptBaseUrl ->
                    events += "body-js"
                    assertEquals(callbackThreadId, Thread.currentThread().id)
                    assertSame(callbackContext, Context.getCurrentContext())
                    evaluateNested(script, result, scriptBaseUrl).toString()
                }
                SourceHttpResponse(statusCode = 200, finalUrl = prepared.request.url, body = completed)
            },
            onSourceEvaluationLockRequested = { requestedId ->
                assertEquals(source.id, requestedId)
                lockRequests.incrementAndGet()
            },
        )
        val rule = """/nested,{"js":"globalThis.ajaxShared = globalThis.ajaxShared + String.fromCharCode(45,117,114,108); result + 1","bodyJs":"globalThis.ajaxShared = globalThis.ajaxShared + String.fromCharCode(45,98,111,100,121); result + 2"}"""
        val escapedRule = rule.replace("\\", "\\\\").replace("'", "\\'")
        val result = runtime.evaluate(
            source,
            "globalThis.ajaxShared = 'outer'; var result = 'outer-result'; " +
                "let lexicalAjaxValue = 'outer-lexical'; " +
                "var ajaxResponse = java.ajax('$escapedRule'); " +
                "lexicalAjaxValue + '|' + ajaxResponse + '|' + result + '|' + globalThis.ajaxShared",
        )

        assertTrue("Expected nested adapter execution, got $result", result is EngineResult.Success)
        assertEquals(
            "outer-lexical|body2|outer-result|outer-url-body",
            (result as EngineResult.Success).value,
        )
        assertEquals(listOf("url-js", "transport", "body-js"), events)
        assertTrue("Nested host callback must run on an active Rhino thread", callbackThreadId >= 0L)
        assertTrue("Nested host callback must retain the active Rhino Context", callbackContext != null)
        assertEquals("Nested AJAX must not reacquire the source Mutex", 1, lockRequests.get())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedAjaxChildBindingsShadowVarLetAndConstResultWithoutLeakingCallerLexicals() = runBlocking {
        val declarations = listOf(
            "var result = 'outer-var';",
            "let result = 'outer-let';",
            "const result = 'outer-const';",
        )
        declarations.forEachIndexed { index, declaration ->
            val source = BookSource(
                id = "https://nested-result-binding-$index.example/",
                name = "Nested result binding fixture $index",
                baseUrl = "https://nested-result-binding-$index.example/",
                jsLib = "function nestedSharedHelper() { return 'shared-helper'; }",
            ).withPinnedRawJson()
            val runtime = RhinoSourceScriptRuntime(
                sourceAjaxHostCall = { _, _, _, _, _, _, _, evaluateNested, _ ->
                    val nestedValue = evaluateNested(
                        "let nestedLocal = 'child'; " +
                            "result + ':' + typeof callerLexical + ':' + nestedLocal + ':' + nestedSharedHelper()",
                        "nested-input",
                    ).toString()
                    SourceHttpResponse(statusCode = 200, finalUrl = source.baseUrl, body = nestedValue)
                },
            )
            val result = runtime.evaluate(
                source,
                "$declaration let callerLexical = 'caller-secret'; " +
                    "java.ajax('/nested') + ':' + result",
            )

            assertTrue("Nested result binding failed for $declaration: $result", result is EngineResult.Success)
            val expectedOuter = declaration.substringAfter("'").substringBefore("'")
            assertEquals(
                "nested-input:undefined:child:shared-helper:$expectedOuter",
                (result as EngineResult.Success).value,
            )
            runtime.clearSourceState(source.id)
        }
    }

    @Test
    fun nestedAnalyzeUrlBindingsMatchPinnedDefaultsAcrossRecursiveAjaxAndDoNotLeakOuterArguments() = runBlocking {
        val source = BookSource(
            id = "https://nested-analyze-url-defaults.example/",
            name = "Nested AnalyzeUrl default bindings",
            baseUrl = "https://nested-analyze-url-defaults.example/",
        )
        val calls = CopyOnWriteArrayList<String>()
        val timeouts = CopyOnWriteArrayList<Long?>()
        val defaultBindings = """typeof callerExtra + '|' + String(speakText) + '|' + String(speakSpeed) + '|' + String(page) + '|' + String(key) + '|' + String(infoMap) + '|' + typeof book + '|' + typeof sourceUrl + '|' + typeof sourceId + '|' + typeof sourceName + '|' + typeof sourceApi"""
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, _, baseUrl, raw, callTimeoutMillis, _, _, evaluateNested, _ ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.baseUrl, baseUrl)
                assertEquals(if (raw == "/outer") null else 4321L, callTimeoutMillis)
                timeouts += callTimeoutMillis
                calls += "$baseUrl|$raw"
                val nestedValue = if (raw == "/outer") {
                    evaluateNested(
                        "java.ajax('/inner', 4321) + '|' + result + '|' + $defaultBindings",
                        "outer-result",
                        "https://cdn.example/books/",
                    )
                } else {
                    evaluateNested(
                        "result + '|' + $defaultBindings",
                        "inner-result",
                        baseUrl,
                    )
                }
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = baseUrl,
                    body = nestedValue.toString(),
                )
            },
        )

        val result = runtime.evaluate(
            source,
            "java.ajax('/outer')",
            mapOf(
                "callerExtra" to "outer-secret",
                "speakText" to "outer-speech",
                "speakSpeed" to "17",
                "page" to "88",
                "key" to "outer-key",
                "infoMap" to "{\"outer\":\"secret\"}",
                "sourceUrl" to "outer-source-url",
                "sourceId" to "outer-source-id",
                "sourceName" to "outer-source-name",
                "sourceApi" to "outer-source-api",
            ),
        )

        assertTrue("Expected recursive nested AJAX success, got $result", result is EngineResult.Success)
        val pinnedDefaults = "undefined|null|null|null|null|null|object|undefined|undefined|undefined|undefined"
        assertEquals(
            "inner-result|$pinnedDefaults|outer-result|$pinnedDefaults",
            (result as EngineResult.Success).value,
        )
        assertEquals(listOf("${source.baseUrl}|/outer", "${source.baseUrl}|/inner"), calls)
        assertEquals(listOf(null, 4321L), timeouts.toList())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedAnalyzeUrlGetPutUseRequestLocalDefaultsInsteadOfSourceStore() = runBlocking {
        val source = BookSource(
            id = "https://nested-analyze-url-get-put.example/",
            name = "Nested AnalyzeUrl get put defaults",
            baseUrl = "https://nested-analyze-url-get-put.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, _, baseUrl, raw, _, _, _, evaluateNested, _ ->
                assertEquals(source.id, requestedSource.id)
                assertEquals("/nested", raw)
                val nestedValue = evaluateNested(
                    "java.put('request-only', 'written') + '|' + java.get('request-only')",
                    "response-body",
                )
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = baseUrl,
                    body = nestedValue.toString(),
                )
            },
        )

        val result = runtime.evaluate(source, "java.ajax('/nested')")

        assertTrue("Expected nested AnalyzeUrl helper evaluation, got $result", result is EngineResult.Success)
        assertEquals("written|", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedAjaxAdapterStagesReuseActiveRhinoScopeAndBridgeOnlyTransport() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-stages.example/",
            name = "Nested ajax stage fixture",
            baseUrl = "https://nested-ajax-stages.example/",
            jsLib = "function nestedSharedHelper() { return 'shared-helper'; }",
        ).withPinnedRawJson()
        val requests = CopyOnWriteArrayList<SourceHttpRequest>()
        val events = CopyOnWriteArrayList<String>()
        var transportThreadId = -1L
        var transportContext: Context? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                transportThreadId = Thread.currentThread().id
                transportContext = Context.getCurrentContext()
                events += "transport"
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = " response-body "),
                )
            }
        }
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val lockRequests = AtomicInteger()
        var callbackThreadId = -1L
        var callbackContext: Context? = null
        val nestedThreadIds = CopyOnWriteArrayList<Long>()
        val nestedContexts = CopyOnWriteArrayList<Context?>()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, _, baseUrl, raw, _, _, _, evaluateNested, executeTransport ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.baseUrl, baseUrl)
                assertTrue(raw.contains("\"js\""))
                callbackThreadId = Thread.currentThread().id
                callbackContext = Context.getCurrentContext()

                val evaluateUrlStage: (String, String, String?) -> String = { nestedScript, nestedResult, scriptBaseUrl ->
                    nestedThreadIds += Thread.currentThread().id
                    nestedContexts += Context.getCurrentContext()
                    events += "url-js"
                    evaluateNested(nestedScript, nestedResult, scriptBaseUrl)?.toString() ?: nestedResult
                }
                val evaluateBodyStage: (String, String, String?) -> String = { nestedScript, nestedResult, scriptBaseUrl ->
                    nestedThreadIds += Thread.currentThread().id
                    nestedContexts += Context.getCurrentContext()
                    events += "body-js"
                    evaluateNested(nestedScript, nestedResult, scriptBaseUrl).toString()
                }
                val prepared = adapter.prepare(
                    requestedSource,
                    baseUrl,
                    raw,
                    evaluateUrlJs = evaluateUrlStage,
                    evaluateBodyJs = evaluateBodyStage,
                )
                val response = executeTransport { adapter.executeTransport(prepared) }
                assertSame(callbackContext, Context.getCurrentContext())
                val completed = adapter.complete(prepared, response, evaluateBodyStage)
                SourceHttpResponse(statusCode = 200, finalUrl = prepared.request.url, body = completed)
            },
            onSourceEvaluationLockRequested = { requestedId ->
                assertEquals(source.id, requestedId)
                lockRequests.incrementAndGet()
            },
        )

        val result = runtime.evaluate(
            source,
            """
                let lexicalAjaxValue = 'outer';
                var result = 'original-result';
                globalThis.ajaxShared = 'outer-shared';
                var ajaxResponse = java.ajax("/search,{\"js\":\"let nestedStageLocal = 'url'; globalThis.ajaxShared = nestedSharedHelper() + '-' + globalThis.ajaxShared + '-' + nestedStageLocal; result + '?v=' + globalThis.ajaxShared\",\"bodyJs\":\"let nestedStageLocal = 'body'; globalThis.ajaxShared = globalThis.ajaxShared + '-' + nestedStageLocal; result.trim() + '|' + globalThis.ajaxShared\"}");
                lexicalAjaxValue + '|' + ajaxResponse + '|' + result + '|' + globalThis.ajaxShared;
            """.trimIndent(),
        )

        assertTrue("Expected successful staged nested AJAX, got $result", result is EngineResult.Success)
        assertEquals(
            "outer|response-body|shared-helper-outer-shared-url-body|original-result|shared-helper-outer-shared-url-body",
            (result as EngineResult.Success).value,
        )
        assertEquals(1, requests.size)
        assertEquals("https://nested-ajax-stages.example/search?v=shared-helper-outer-shared-url", requests.single().url)
        assertTrue(callbackThreadId >= 0L)
        assertTrue(transportThreadId >= 0L)
        assertTrue("HTTP transport must not run on the Rhino caller thread", transportThreadId != callbackThreadId)
        assertEquals("The IO transport worker must not have a bound Rhino Context", null, transportContext)
        assertEquals(listOf("url-js", "transport", "body-js"), events.toList())
        assertEquals(listOf(callbackThreadId, callbackThreadId), nestedThreadIds.toList())
        assertEquals(2, nestedContexts.size)
        nestedContexts.forEach { assertSame(callbackContext, it) }
        assertEquals("The nested stages must request the source Mutex only once", 1, lockRequests.get())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun addingJsLibAfterInitialSourceEvaluationRebuildsNestedAndRuleScopes() = runBlocking {
        val sourceWithoutLibrary = BookSource(
            id = "https://nested-jslib-refresh.example/",
            name = "Nested jsLib refresh fixture",
            baseUrl = "https://nested-jslib-refresh.example/",
        )
        val sourceWithLibrary = BookSource(
            id = sourceWithoutLibrary.id,
            name = sourceWithoutLibrary.name,
            baseUrl = sourceWithoutLibrary.baseUrl,
            jsLib = "function refreshedNestedHelper() { return 'refreshed'; }",
        )
        val runtime = RhinoSourceScriptRuntime()

        val initial = runtime.evaluate(sourceWithoutLibrary, "'initialized'")
        assertEquals("initialized", (initial as EngineResult.Success).value)

        val afterEdit = runtime.evaluate(sourceWithLibrary, "refreshedNestedHelper()")
        assertTrue("Adding jsLib must rebuild the source scope: $afterEdit", afterEdit is EngineResult.Success)
        assertEquals("refreshed", (afterEdit as EngineResult.Success).value)
        runtime.clearSourceState(sourceWithoutLibrary.id)
    }

    @Test
    fun nestedAjaxRestoresOuterResultWhenBodyJsThrowsAfterOneRequest() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-body-failure.example/",
            name = "Nested ajax body failure fixture",
            baseUrl = "https://nested-ajax-body-failure.example/",
            jsLib = "function nestedAjaxSharedHelper() { return true; }",
        ).withPinnedRawJson()
        val requests = CopyOnWriteArrayList<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "response-body"),
                )
            }
        }
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, _, baseUrl, raw, _, _, _, evaluateNested, executeTransport ->
                val prepared = adapter.prepare(
                    requestedSource,
                    baseUrl,
                    raw,
                    evaluateUrlJs = { script, result, scriptBaseUrl ->
                        evaluateNested(script, result, scriptBaseUrl)?.toString() ?: result
                    },
                    evaluateBodyJs = { script, result, scriptBaseUrl ->
                        evaluateNested(script, result, scriptBaseUrl).toString()
                    },
                )
                val response = executeTransport { adapter.executeTransport(prepared) }
                val completed = adapter.complete(prepared, response) { script, result, scriptBaseUrl ->
                    evaluateNested(script, result, scriptBaseUrl).toString()
                }
                SourceHttpResponse(statusCode = 200, finalUrl = prepared.request.url, body = completed)
            },
        )

        val failed = runtime.evaluate(
            source,
            """
                let lexicalAjaxValue = 'kept';
                var result = 'outer-result';
                var bodyJsError = String(java.ajax("/search,{\"bodyJs\":\"throw new Error('body-js-failed')\"}"))
                    .indexOf('body-js-failed') >= 0;
                String(bodyJsError) + '|' + result + '|' + lexicalAjaxValue
            """.trimIndent(),
        )
        assertTrue("Pinned ajax returns the caught bodyJs error as text: $failed", failed is EngineResult.Success)
        assertEquals("true|outer-result|kept", (failed as EngineResult.Success).value)
        assertEquals("A failing bodyJs must not retry HTTP", 1, requests.size)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun evaluatesSourceJsLibBeforeRuleScript() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://source.example/",
            name = "Fixture source",
            baseUrl = "https://source.example/",
            jsLib = "function fixtureGreeting(name) { return 'hello ' + name; }",
        )

        val result = runtime.evaluate(source, "fixtureGreeting('reader')")

        assertTrue(result is EngineResult.Success)
        assertEquals("hello reader", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun doesNotLeakJsLibFunctionsBetweenSources() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val first = BookSource(
            id = "https://first.example/",
            name = "First source",
            baseUrl = "https://first.example/",
            jsLib = "function sourceOnlyHelper() { return 'first'; }",
        )
        val second = BookSource(
            id = "https://second.example/",
            name = "Second source",
            baseUrl = "https://second.example/",
        )

        val firstResult = runtime.evaluate(first, "sourceOnlyHelper()")
        val secondResult = runtime.evaluate(second, "typeof sourceOnlyHelper")

        assertEquals("first", (firstResult as EngineResult.Success).value)
        assertEquals("undefined", (secondResult as EngineResult.Success).value)
        runtime.clearSourceState(first.id)
        runtime.clearSourceState(second.id)
    }

    @Test
    fun sharedJsLibDoesNotCaptureSourceSpecificJavaBridge() = runBlocking {
        val source = BookSource(
            id = "https://shared-java-binding.example/",
            name = "Shared Java binding",
            baseUrl = "https://shared-java-binding.example/",
            jsLib = "function sharedJavaBindingKey() { return String(typeof java.putString === 'function') + ':' + typeof source; }",
        ).withPinnedRawJson()
        val otherSource = source.copy(
            id = "https://shared-java-binding-other.example/",
            name = "Shared Java binding other",
        ).withPinnedRawJson(force = true)
        val runtime = RhinoSourceScriptRuntime()

        val first = runtime.evaluate(source, "sharedJavaBindingKey()")
        val second = runtime.evaluate(otherSource, "sharedJavaBindingKey()")

        assertTrue("First shared jsLib binding check failed: $first", first is EngineResult.Success)
        assertTrue("Second shared jsLib binding check failed: $second", second is EngineResult.Success)
        assertEquals("false:undefined", (first as EngineResult.Success).value)
        assertEquals("false:undefined", (second as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
        runtime.clearSourceState(otherSource.id)
    }

    @Test
    fun evaluatesUrlScriptWithSafeSourceMetadataAndRequestValues() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, RhinoSourceScriptRuntime())

        val result = evaluator.evaluateWithResult(
            script = "baseUrl + '|' + sourceName + '|' + sourceId + '|' + key + '|' + page + '|' + result",
            key = "cat",
            page = 3,
            result = "previous",
        )

        assertEquals(
            "https://reader.example/|Fixture source|https://reader.example/source.json|cat|3|previous",
            (result as EngineResult.Success).value,
        )
        RhinoSourceScriptRuntime().clearSourceState(source.id)
    }

    @Test
    fun bindsPageAsNumberLikeLegadoAnalyzeUrl() = runBlocking {
        val source = BookSource(
            id = "https://numeric-page.example/",
            name = "Numeric page binding",
            baseUrl = "https://numeric-page.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = RhinoEmbeddedUrlScriptEvaluator(source, runtime)
            .evaluate("typeof page + ':' + (page + 1)", "", 2)

        assertEquals("number:3", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegacyRegexLiteralsContainingUnescapedClosingBraces() = runBlocking {
        val source = BookSource(
            id = "https://legacy-regex.example/",
            name = "Legacy regex compatibility",
            baseUrl = "https://legacy-regex.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val script = """'abc..}}'.match(/\.*?}}/) ? 'matched' : 'not matched'"""
        val result = runtime.evaluate(source, script)

        assertEquals("matched", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegacyIdentityEscapesInNonAsciiRegexLiterals() = runBlocking {
        val source = BookSource(
            id = "https://legacy-identity-regex.example/",
            name = "Legacy identity regex compatibility",
            baseUrl = "https://legacy-identity-regex.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var japaneseWord = 'いくabc}'.match(/\いく.*?}/)[0];
                var repeatedWord = 'く}}'.match(/\く*?}}/)[0];
                japaneseWord + '|' + repeatedWord;
            """.trimIndent(),
        )

        assertTrue("ECMAScript identity escapes must execute in Rhino: $result", result is EngineResult.Success)
        assertEquals("いくabc}|く}}", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun regexCompatibilityDoesNotRewriteStringsCommentsOrValidQuantifiers() {
        val script = """var text = '}}'; // }}
var re = /a{2,3}}/;
text + re.test('aa}}')"""
        val normalized = RhinoRegexCompatibility.normalize(script)

        assertTrue(normalized.contains("var text = '}}'; // }}"))
        assertTrue(normalized.contains("/a{2,3}\\}/"))
    }

    @Test
    fun urlScriptsCannotAccessJavaRuntime() = runBlocking {
        val source = BookSource(
            id = "https://restricted.example/",
            name = "Restricted source",
            baseUrl = "https://restricted.example/",
        )
        val result = RhinoEmbeddedUrlScriptEvaluator(source, RhinoSourceScriptRuntime())
            .evaluate("Packages.java.lang.Runtime.getRuntime().availableProcessors()", "", 1)

        assertTrue(result is EngineResult.Failure)
        RhinoSourceScriptRuntime().clearSourceState(source.id)
    }

    @Test
    fun exposesOnlyAllowListedSourceJavaHelpers() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://safe-java.example/",
            name = "Safe Java source",
            baseUrl = "https://safe-java.example/",
        ).withPinnedRawJson()
        val stored = runtime.evaluate(
            source,
            "java.put('token', 'source-value'); java.get('token')",
        )
        val digest = runtime.evaluate(source, "java.md5Encode('abc')")
        val encoded = runtime.evaluate(source, "encodeURIComponent('a b')")
        val uriEncoded = runtime.evaluate(source, "java.encodeURI('http://m.yimixs.org/##yolo(雪 猫)')")

        assertEquals("source-value", (stored as EngineResult.Success).value)
        assertEquals("900150983cd24fb0d6963f7d28e17f72", (digest as EngineResult.Success).value)
        assertEquals("a%20b", (encoded as EngineResult.Success).value)
        assertEquals("http%3A%2F%2Fm.yimixs.org%2F%23%23yolo%28%E9%9B%AA+%E7%8C%AB%29", (uriEncoded as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesJavaScriptUriComponentEncodingAndDecodingSemantics() = runBlocking {
        val source = BookSource(
            id = "https://uri-components.example/",
            name = "URI component helpers",
            baseUrl = "https://uri-components.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.encodeURIComponent('a/b?x=雪') + '|' + " +
                "java.decodeURIComponent('a+b%2Fc') + '|' + " +
                "java.decodeURI('https%3A%2F%2Fexample.com%2F%E9%9B%AA')",
        )

        assertEquals(
            "a%2Fb%3Fx%3D%E9%9B%AA|a+b/c|https%3A%2F%2Fexample.com%2F雪",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }


    @Test
    fun cryptoScopeUsesRetainedPinnedBookSourceOwnerAcrossRuntimeModelSnapshots() {
        val cryptoJs = """
            var CryptoJS = {
                lib: {
                    WordArray: {
                        create: function(words, sigBytes) {
                            return { words: words, sigBytes: sigBytes };
                        }
                    }
                }
            };
        """.trimIndent()
        val manager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { cryptoJs },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
        )
        val retainedPinnedBookSource = Any()
        val firstRuntimeModelSnapshot = Any()
        val secondRuntimeModelSnapshot = Any()

        val first = pinnedSourceSharedScope(
            manager, null, retainedPinnedBookSource, firstRuntimeModelSnapshot, null,
        )
        val second = pinnedSourceSharedScope(
            manager, null, retainedPinnedBookSource, secondRuntimeModelSnapshot, null,
        )

        assertSame(first, second)
    }

    @Test
    fun mainJsRunsForEachFreshJsSourceInvocationAndAnalyzeUrlSkipsIt() = runBlocking {
        val source = BookSource(
            id = "main-js-lifecycle",
            name = "Main JS lifecycle",
            baseUrl = "https://main-js.example/",
            mainJs = "var count = (typeof count === 'undefined' ? 0 : count) + 1; function getCount(){ return count; }",
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime()
        val first = runtime.evaluate(source, "getCount()")
        val second = runtime.evaluate(source, "getCount()")
        val analyzeUrl = runtime.evaluateAnalyzeUrl(
            source,
            "typeof getCount",
            key = null,
            page = null,
            result = null,
            baseUrl = source.baseUrl,
        )

        assertEquals("1.0", (first as EngineResult.Success).value)
        assertEquals("1.0", (second as EngineResult.Success).value)
        assertEquals("undefined", (analyzeUrl as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun loginUiV2ExecutesEmbeddedMainJsOnlyOnceInTheFreshScope() = runBlocking {
        val source = BookSource(
            id = "main-js-login-ui-v2",
            name = "Main JS Login UI v2",
            baseUrl = "https://main-js-login-ui.example/",
            loginUi = """{"version":2,"rows":[]}""",
            mainJs = """
                const loginUiLabel = 'main-js-once';
                function loginUi(state) {
                    return JSON.stringify({
                        rows: [{ name: loginUiLabel, type: 'text', key: 'username' }]
                    });
                }
            """.trimIndent(),
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = LegadoSourceLoginUiV2Service(runtime).render(source)

        assertTrue("Login UI v2 mainJs should execute once in the same scope: $result", result is EngineResult.Success)
        assertEquals("main-js-once", (result as EngineResult.Success).value.single().name)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun pinnedJsSourceEngineRunsMainJsOnceInFreshScopeForEachFunctionCall() = runBlocking {
        val setupRuntime = RhinoSourceScriptRuntime()
        val setupSource = BookSource(
            id = "https://js-engine-scope-registry-setup.example/",
            name = "JsSourceEngine scope registry setup",
            baseUrl = "https://js-engine-scope-registry-setup.example/",
        )
        val setup = setupRuntime.evaluate(setupSource, "'ready'")
        assertTrue("Could not install the shared-scope manager for JsSourceEngine: $setup", setup is EngineResult.Success)

        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = "https://pure-js-main-lifecycle.example/",
            bookSourceName = "Pure JS main lifecycle",
            mainJs = """
                const invocationToken = 'ready';
                var invocationCount = (typeof invocationCount === 'undefined' ? 0 : invocationCount) + 1;
                function getInvocationState() {
                    return invocationCount + ':' + invocationToken;
                }
            """.trimIndent(),
        )
        val engine = io.legado.app.model.jsSource.JsSourceEngine(source, Dispatchers.IO)

        assertEquals("1:ready", engine.callFunction("getInvocationState", emptyList()))
        assertEquals("1:ready", engine.callFunction("getInvocationState", emptyList()))
        setupRuntime.clearSourceState(setupSource.id)
    }

    @Test
    fun baseSourceHelpersAndHeaderScriptsDoNotAutoRunMainJs() = runBlocking {
        val sourceId = "https://base-source-main-js-scope.example/"
        val mainJs = "function mainJsOnly() { return 'main'; }"
        val header = "<js>JSON.stringify({'X-MainJs': typeof mainJsOnly})</js>"
        val rawJson = com.google.gson.Gson().toJson(
            mapOf(
                "bookSourceUrl" to sourceId,
                "bookSourceName" to "BaseSource mainJs scope",
                "mainJs" to mainJs,
                "header" to header,
            ),
        )
        val source = BookSource(
            id = sourceId,
            name = "BaseSource mainJs scope",
            baseUrl = sourceId,
            mainJs = mainJs,
            header = header,
            rawJson = rawJson,
        )
        val runtime = RhinoSourceScriptRuntime()

        val helperResult = runtime.evaluate(
            source,
            "source.evalJS('typeof mainJsOnly') + '|' + source.getHeaderMap(false).get('X-MainJs')",
        )
        assertTrue("BaseSource helper scope unexpectedly inherited mainJs: $helperResult", helperResult is EngineResult.Success)
        assertEquals("undefined|undefined", (helperResult as EngineResult.Success).value)

        val headerScriptResult = runtime.evaluateSourceHeaderScript(source, "typeof mainJsOnly")
        assertTrue("Header-script scope unexpectedly executed mainJs: $headerScriptResult", headerScriptResult is EngineResult.Success)
        assertEquals("undefined", (headerScriptResult as EngineResult.Success).value)
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun legacyLoginUiDefaultsExecutePureJsMainJsOnceInNestedBaseSourceScope() = runBlocking {
        val sourceId = "https://legacy-login-main-js.example/"
        val mainJs = "const legacyLoginDefault = 'from-main-js';"
        val loginUi = "<js>JSON.stringify([{type:'text',name:'username',default:legacyLoginDefault}])</js>"
        val rawJson = com.google.gson.Gson().toJson(
            mapOf(
                "bookSourceUrl" to sourceId,
                "bookSourceName" to "Legacy login mainJs",
                "mainJs" to mainJs,
                "loginUi" to loginUi,
            ),
        )
        val source = BookSource(
            id = sourceId,
            name = "Legacy login mainJs",
            baseUrl = sourceId,
            mainJs = mainJs,
            loginUi = loginUi,
            rawJson = rawJson,
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = InMemorySourceLoginSessionStore)

        val result = runtime.evaluate(source, "source.getLoginInfoMap().get('username')")

        assertTrue("Legacy Login UI did not evaluate its embedded mainJs: $result", result is EngineResult.Success)
        assertEquals("from-main-js", (result as EngineResult.Success).value)
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun loginUiV2ActionExecutesEmbeddedMainJsOnlyOnce() = runBlocking {
        val sourceId = "https://main-js-login-action.example/"
        val mainJs = """
            const actionToken = 'main-js-action';
            function loginAction(action, state, form) {
                return JSON.stringify({
                    state: { token: actionToken + ':' + action },
                    close: false
                });
            }
        """.trimIndent()
        val loginUi = """{"version":2,"rows":[]}"""
        val rawJson = com.google.gson.Gson().toJson(
            mapOf(
                "bookSourceUrl" to sourceId,
                "bookSourceName" to "Main JS Login UI action",
                "mainJs" to mainJs,
                "loginUi" to loginUi,
            ),
        )
        val source = BookSource(
            id = sourceId,
            name = "Main JS Login UI action",
            baseUrl = sourceId,
            mainJs = mainJs,
            loginUi = loginUi,
            rawJson = rawJson,
        )
        val runtime = RhinoSourceScriptRuntime()

        val result = LegadoSourceLoginUiV2Service(runtime).dispatchAction(
            source = source,
            action = "submit",
            stateJson = "{}",
            formJson = "{}",
        )

        assertTrue("Login UI v2 action did not execute the embedded mainJs once: $result", result is EngineResult.Success)
        assertEquals(
            """{"token":"main-js-action:submit"}""",
            (result as EngineResult.Success).value.stateJson,
        )
        runtime.clearSourceState(sourceId)
    }

    @Test
    fun sharedJsLibGlobalStateIsNamespacedBySourceClassAndBaseUrl() = runBlocking {
        val jsLib = "var sharedLibraryReady = true;"
        val source = BookSource(
            id = "shared-state-a",
            name = "Shared state A",
            baseUrl = "https://shared-state-a.example/",
            jsLib = jsLib,
            mainJs = "globalThis.counter = (globalThis.counter || 0) + 1; function getCount(){ return globalThis.counter; }",
        ).withPinnedRawJson()
        val otherSource = BookSource(
            id = "shared-state-b",
            name = "Shared state B",
            baseUrl = "https://shared-state-b.example/",
            jsLib = jsLib,
            mainJs = source.mainJs,
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime()

        val first = runtime.evaluate(source, "getCount()")
        val second = runtime.evaluate(source, "getCount()")
        val other = runtime.evaluate(otherSource, "getCount()")

        assertEquals("1.0", (first as EngineResult.Success).value)
        assertEquals("2.0", (second as EngineResult.Success).value)
        assertEquals("1.0", (other as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
        runtime.clearSourceState(otherSource.id)
    }

    @Test
    fun sourceHostCapabilitiesProvideBatchContextAndExploreInvalidation() = runBlocking {
        var exploreRefreshes = 0
        var batchContextReads = 0
        val batchContext = BatchContentContext(
            io.legado.app.data.entities.BookSource(),
            io.legado.app.data.entities.Book(),
            emptyList(),
        )
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun currentBatchContext(): BatchContentContext {
                batchContextReads++
                return batchContext
            }

            override fun refreshExplore() {
                exploreRefreshes += 1
            }
        }
        val source = BookSource(
            id = "host-capability-runtime",
            name = "Host capability runtime",
            baseUrl = "https://host-capability.example/",
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime(
            isMainThreadProvider = { false },
            sourceHostCapabilitiesProvider = { capabilities },
        )
        val result = runtime.evaluate(
            source,
            "var cacheError = ''; try { java.cacheContent('chapter-url', 'chapter-body'); } catch (e) { cacheError = String(e); } source.refreshExplore(); cacheError",
        )

        assertTrue(result is EngineResult.Success)
        assertTrue(batchContextReads > 0)
        assertEquals(1, exploreRefreshes)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesPinnedCharsetBase64AndFormEncodeOverloads() = runBlocking {
        val source = BookSource(
            id = "https://encoding-overloads.example/",
            name = "Encoding overloads",
            baseUrl = "https://encoding-overloads.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.encodeURI('a b','UTF-8') + '|' + " +
                "java.strToBytes('é','ISO-8859-1').length + '|' + " +
                "java.bytesToStr(java.strToBytes('é','ISO-8859-1'),'ISO-8859-1') + '|' + " +
                "java.base64Encode('hello',11) + '|' + " +
                "java.base64Decode('aGVsbG8',8)",
        )
        assertEquals("a+b|1|é|aGVsbG8|hello", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun safeJavaStorageSurvivesRuntimeRecreationWhenStoreIsDurable() = runBlocking {
        val store = InMemorySourceScriptKeyValueStore
        val source = BookSource(
            id = "https://persistent-safe-java.example/",
            name = "Persistent safe Java source",
            baseUrl = "https://persistent-safe-java.example/",
        )
        val firstRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)
        val secondRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)

        val written = firstRuntime.evaluate(source, "java.putString('refreshToken', 'persisted')")
        val read = secondRuntime.evaluate(source, "java.getVariable('refreshToken')")

        assertEquals("persisted", (written as EngineResult.Success).value)
        assertEquals("persisted", (read as EngineResult.Success).value)
        secondRuntime.clearSourceState(source.id)
    }

    @Test
    fun sourceDeletionInvalidatesEveryLiveRhinoRuntimeInstance() = runBlocking {
        val store = InMemorySourceScriptKeyValueStore
        val source = BookSource(
            id = "https://runtime-registry-cleanup.example/",
            name = "Runtime registry cleanup",
            baseUrl = "https://runtime-registry-cleanup.example/",
        )
        val firstRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)
        val secondRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)

        val written = firstRuntime.evaluate(source, "java.putString('session', 'persisted')")
        val beforeDelete = secondRuntime.evaluate(source, "java.getVariable('session')")
        assertEquals("persisted", (written as EngineResult.Success).value)
        assertEquals("persisted", (beforeDelete as EngineResult.Success).value)

        RhinoSourceRuntimeRegistry.clearSourceStateBlocking(source.id)

        val afterDelete = secondRuntime.evaluate(source, "java.getVariable('session')")
        assertEquals("", (afterDelete as EngineResult.Success).value)
    }

    @Test
    fun isolatesSafeJavaStorageBetweenBookSources() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val first = BookSource("https://safe-first.example/", "First", "https://safe-first.example/")
        val second = BookSource("https://safe-second.example/", "Second", "https://safe-second.example/")
        runtime.evaluate(first, "java.putString('session', 'first')")
        val result = runtime.evaluate(second, "java.getVariable('session')")
        assertEquals("", (result as EngineResult.Success).value)
        runtime.clearSourceState(first.id)
        runtime.clearSourceState(second.id)
    }

    @Test
    fun sourceLoginHeaderAndInfoApisPersistAcrossRhinoRuntimeInstances() = runBlocking {
        val sessions = InMemorySourceLoginSessionStore
        val source = BookSource(
            id = "https://login-session.example/",
            name = "Login session source",
            baseUrl = "https://login-session.example/",
        ).withPinnedRawJson()
        val loginRuntime = RhinoSourceScriptRuntime(sourceLoginSessionStore = sessions)
        val requestRuntime = RhinoSourceScriptRuntime(sourceLoginSessionStore = sessions)

        val write = loginRuntime.evaluate(
            source,
            """source.putLoginInfo('{"username":"reader"}'); source.putLoginHeader('{"Authorization":"Bearer token"}')""",
        )
        val read = requestRuntime.evaluate(
            source,
            "source.getLoginInfoMap().get('username') + '|' + source.getLoginHeaderMap().get('Authorization')",
        )

        assertTrue(write is EngineResult.Success)
        assertEquals("reader|Bearer token", (read as EngineResult.Success).value)
        loginRuntime.clearSourceState(source.id)
        requestRuntime.clearSourceState(source.id)
    }

    @Test
    fun loginHeaderMutationMirrorsCookieStoreSideEffects() = runBlocking {
        val source = BookSource(
            id = "https://login-cookie.example/source.json",
            name = "Login cookie side effects",
            baseUrl = "https://login-cookie.example/",
        ).withPinnedRawJson()
        val replaced = mutableListOf<Triple<String, String, String>>()
        val removed = mutableListOf<Pair<String, String>>()
        val runtime = RhinoSourceScriptRuntime(
            sourceLoginSessionStore = InMemorySourceLoginSessionStore,
            sourceCookieReplacer = { sourceId, key, cookie ->
                replaced += Triple(sourceId, key, cookie)
            },
            sourceCookieRemover = { sourceId, key ->
                removed += sourceId to key
            },
        )

        val result = runtime.evaluate(
            source,
            """source.putLoginHeader('{"Cookie":"sid=one","cookie":"sid=lower"}'); source.removeLoginHeader(); 'ok'""",
        )

        assertEquals("ok", (result as EngineResult.Success).value)
        assertEquals(
            listOf(Triple(source.id, source.id, "sid=one")),
            replaced,
        )
        assertEquals(listOf(source.id to source.id), removed)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun loginHeaderRemovalFailsClosedWhenCookieStoreIsNotConnected() = runBlocking {
        val source = BookSource(
            id = "https://login-cookie-unwired.example/source.json",
            name = "Unwired login cookie store",
            baseUrl = "https://login-cookie-unwired.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceLoginSessionStore = InMemorySourceLoginSessionStore,
        )

        val result = runtime.evaluate(source, "source.removeLoginHeader()")

        assertTrue("Removing a login header must not silently skip CookieStore removal", result is EngineResult.Failure)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesLegadoSourceKeyAndPersistentVariableHelpers() = runBlocking {
        val store = InMemorySourceScriptKeyValueStore
        val source = BookSource(
            id = "https://source-variable.example/source.json",
            name = "Source variable fixture",
            baseUrl = "https://source-variable.example/",
        ).withPinnedRawJson()
        val firstRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)
        val secondRuntime = RhinoSourceScriptRuntime(sourceKeyValueStore = store)

        val written = firstRuntime.evaluate(
            source,
            "source.setVariable('token-A'); source.getKey() + '|' + source.getVariable()",
        )
        val read = secondRuntime.evaluate(source, "source.getVariable()")
        val cleared = secondRuntime.evaluate(source, "source.setVariable(null); source.getVariable()")

        assertEquals(
            "https://source-variable.example/source.json|token-A",
            (written as EngineResult.Success).value,
        )
        assertEquals("token-A", (read as EngineResult.Success).value)
        assertEquals("", (cleared as EngineResult.Success).value)
        firstRuntime.clearSourceState(source.id)
        secondRuntime.clearSourceState(source.id)
    }

    @Test
    fun sourceVariableIsIsolatedBetweenSourcesAndRejectsOversizedValues() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val first = BookSource("https://source-var-a.example/", "A", "https://source-var-a.example/").withPinnedRawJson()
        val second = BookSource("https://source-var-b.example/", "B", "https://source-var-b.example/").withPinnedRawJson()

        val write = runtime.evaluate(first, "source.setVariable('private-A'); source.getVariable()")
        val isolated = runtime.evaluate(second, "source.getVariable()")
        val oversized = runtime.evaluate(first, "source.setVariable('" + "x".repeat(16 * 1024 + 1) + "')")

        assertEquals("private-A", (write as EngineResult.Success).value)
        assertEquals("", (isolated as EngineResult.Success).value)
        assertTrue(oversized is EngineResult.Failure)
        runtime.clearSourceState(first.id)
        runtime.clearSourceState(second.id)
    }

    @Test
    fun exposesLegadoJavaGetPutTimeFormatAndAjaxHelpers() = runBlocking {
        val source = BookSource(
            id = "https://java-compat.example/",
            name = "Java compatibility",
            baseUrl = "https://java-compat.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { requestedSource, baseUrl, raw ->
                check(requestedSource.id == source.id)
                check(baseUrl == source.baseUrl)
                "ajax:" + raw
            },
        )
        val result = runtime.evaluate(
            source,
            "java.put('headers', '{\\\"headers\\\":{}}'); java.get('headers') + '|' + java.ajax('https://java-compat.example/api') + '|' + java.ajax(['https://java-compat.example/list']) + '|' + (java.randomUUID().length() === 36)",
        )
        assertEquals(
            "{\"headers\":{}}|ajax:https://java-compat.example/api|ajax:https://java-compat.example/list|true",
            (result as EngineResult.Success).value,
        )
        val formatted = runtime.evaluate(source, "java.timeFormat('0')")
        assertTrue((formatted as EngineResult.Success).value.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun preservesTypedHostFailureThrownByJavaAjaxThroughRhinoWrapper() = runBlocking {
        val source = BookSource(
            id = "https://typed-ajax.example/",
            name = "Typed ajax",
            baseUrl = "https://typed-ajax.example/",
        )
        val networkCause = java.io.IOException("socket closed")
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                throw RhinoHostFailure(EngineErrorCode.NETWORK, "java.ajax transport failed", networkCause)
            },
        )
        val result = runtime.evaluate(source, "java.ajax('/chapter')")
        assertTrue(result is EngineResult.Failure)
        result as EngineResult.Failure
        assertEquals(EngineErrorCode.NETWORK, result.code)
        assertEquals(networkCause, result.cause)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun preservesAllTypedHostFailureCodesThroughRhinoAjaxWrapper() = runBlocking {
        val codes = listOf(
            EngineErrorCode.INVALID_SOURCE,
            EngineErrorCode.UNSUPPORTED_RULE,
            EngineErrorCode.RULE_TIMEOUT,
        )
        codes.forEachIndexed { index, code ->
            val source = BookSource(
                id = "https://typed-ajax-$index.example/",
                name = "Typed ajax $code",
                baseUrl = "https://typed-ajax-$index.example/",
            )
            val runtime = RhinoSourceScriptRuntime(
                sourceAjax = { _, _, _ ->
                    throw RhinoHostFailure(code, "host failure $code")
                },
            )

            val result = runtime.evaluate(source, "java.ajax('/chapter')")

            assertTrue("Expected typed failure for $code, got $result", result is EngineResult.Failure)
            assertEquals(code, (result as EngineResult.Failure).code)
            runtime.clearSourceState(source.id)
        }
    }

    @Test
    fun unsupportedHostCapabilityRemainsUnsupportedRuleThroughRhinoCauseWrappers() = runBlocking {
        val source = BookSource(
            id = "https://unsupported-host-capability.example/",
            name = "Unsupported host capability",
            baseUrl = "https://unsupported-host-capability.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceHostCapabilities = object : RhinoSourceHostCapabilities {},
        )

        // The unavailable host throws UnsupportedOperationException from a Java helper.
        // Rhino may wrap it; the runtime must still report a typed capability failure.
        val result = runtime.evaluate(source, "java.getThemeConfig()")

        assertTrue("Expected typed unsupported capability, got $result", result is EngineResult.Failure)
        result as EngineResult.Failure
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, result.code)
        assertTrue(result.message.contains("Theme configuration host is not connected"))
        assertTrue(result.cause is UnsupportedOperationException)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun selectorHelpersPreserveUnsupportedRuleFailuresAndKeepNoMatchEmpty() = runBlocking {
        val source = BookSource(
            id = "https://selector-error-contract.example/",
            name = "Selector error contract",
            baseUrl = "https://selector-error-contract.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val bindings = mapOf("result" to "<p>Present</p>", "baseUrl" to source.baseUrl)

        listOf(
            "java.getString('@js:unsupported')",
            "java.getStringList('@js:unsupported')",
            "java.getElement('@js:unsupported')",
            "java.getElements('@js:unsupported')",
        ).forEach { script ->
            val failure = runtime.evaluate(source, script, bindings)
            assertTrue("Expected typed selector failure for $script, got $failure", failure is EngineResult.Failure)
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (failure as EngineResult.Failure).code)
        }

        val noMatch = runtime.evaluate(source, "java.getString('p.missing')", bindings)
        assertTrue("A valid selector with no match remains a successful empty result: $noMatch", noMatch is EngineResult.Success)
        assertEquals("", (noMatch as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun requestFailureEnvelopePreservesEngineCodesAndCancellation() {
        listOf(
            EngineErrorCode.INVALID_SOURCE,
            EngineErrorCode.UNSUPPORTED_RULE,
            EngineErrorCode.NETWORK,
            EngineErrorCode.RULE_TIMEOUT,
        ).forEach { code ->
            val cause = java.io.IOException("request failure $code")
            val thrown = runCatching {
                EngineResult.Failure(code, "request failure $code", cause).rethrowAsRhinoHostFailure()
            }.exceptionOrNull()
            assertTrue("Expected RhinoHostFailure for $code, got $thrown", thrown is RhinoHostFailure)
            assertEquals(code, (thrown as RhinoHostFailure).code)
            assertSame(cause, thrown.cause)
        }

        val cancellation = kotlinx.coroutines.CancellationException("request cancelled")
        val thrown = runCatching {
            EngineResult.Failure(EngineErrorCode.CANCELLED, "request cancelled", cancellation)
                .rethrowAsRhinoHostFailure()
        }.exceptionOrNull()
        assertSame(cancellation, thrown)
    }

    @Test
    fun missingSourceContextIsTypedUnsupportedCapability() {
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "inactive-context",
            store = InMemorySourceScriptKeyValueStore,
            sourceContextProvider = { null },
        )
        val failure = runCatching { helper.getLoginHeader() }.exceptionOrNull()

        assertTrue("Expected a typed missing-host failure, got $failure", failure is RhinoHostFailure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (failure as RhinoHostFailure).code)
    }

    @Test
    fun connectMalformedOptionalHeaderMatchesPinnedAnalyzeUrlFallback() {
        var defaultCalls = 0
        var overrideCalls = 0
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "connect-header-fallback",
            store = InMemorySourceScriptKeyValueStore,
            httpConnectRequest = { url ->
                defaultCalls += 1
                app.badcat.engine.SourceHttpResponse(statusCode = 200, finalUrl = url, body = "default")
            },
            httpRequestWithHeaderOverride = { url, _ ->
                overrideCalls += 1
                app.badcat.engine.SourceHttpResponse(statusCode = 200, finalUrl = url, body = "override")
            },
        )

        val response = helper.connect("https://connect-header.example/", "{malformed-json", null)

        assertEquals("default", response.body)
        assertEquals(1, defaultCalls)
        assertEquals(0, overrideCalls)
    }

    @Test
    fun analyzeRuleOverloadsPreserveBlankNullUrlAndChainSemantics() = runBlocking {
        var sourceGetCalls = 0
        val source = BookSource(
            id = "https://analyze-rule-overloads.example/",
            name = "AnalyzeRule overloads",
            baseUrl = "https://analyze-rule-overloads.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, url, _ ->
                sourceGetCalls += 1
                app.badcat.engine.SourceHttpResponse(200, url, body = "should not fetch")
            },
        )

        val blank = runtime.evaluate(
            source,
            "String(String(java.getString('')) === '') + '|' + String(java.getStringList('') === null) + '|' + String(java.getElement('') === null) + '|' + java.getElements('').size()",
        )
        assertTrue("Blank AnalyzeRule overloads failed: $blank", blank is EngineResult.Success)
        assertEquals("true|true|true|0", (blank as EngineResult.Success).value)

        val urlValue = runtime.evaluate(
            source,
            "java.setRedirectUrl('https://reader.example/book/1'); java.getString('a@href', '<a href=\"../chapter\">Chapter</a>', true)",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("isUrl resolves the selected value without fetching mContent: $urlValue", urlValue is EngineResult.Success)
        assertEquals("https://reader.example/chapter", (urlValue as EngineResult.Success).value)
        assertEquals(0, sourceGetCalls)

        val unescape = runtime.evaluate(
            source,
            "java.getString('$.title') + '|' + java.getString('$.title', false)",
            mapOf("result" to """{"title":"A&amp;B"}""", "baseUrl" to source.baseUrl),
        )
        assertTrue(unescape is EngineResult.Success)
        assertEquals("A&B|A&amp;B", (unescape as EngineResult.Success).value)

        val objectContent = runtime.evaluate(
            source,
            "java.getString('$.nested.title', {nested: {title: 'Object content'}})",
        )
        assertTrue(objectContent is EngineResult.Success)
        assertEquals("Object content", (objectContent as EngineResult.Success).value)

        val chain = runtime.evaluate(
            source,
            "java.setContent('<p>Chained content</p>').getString('p@text')",
        )
        assertTrue(chain is EngineResult.Success)
        assertEquals("Chained content", (chain as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun parentCancellationThroughNestedAjaxBridgeCancelsActiveTransport() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-parent-cancel.example/",
            name = "Nested ajax parent cancellation",
            baseUrl = "https://nested-ajax-parent-cancel.example/",
        )
        val parentJob = Job(coroutineContext[Job])
        val transportStarted = CompletableDeferred<Unit>()
        val transportCancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { _, _, _, _, _, _, _, _, executeTransport ->
                executeTransport {
                    transportStarted.complete(Unit)
                    try {
                        awaitCancellation()
                        SourceHttpResponse(200, source.baseUrl, body = "unreachable")
                    } finally {
                        transportCancelled.complete(Unit)
                    }
                }
            },
        )

        val evaluation = async {
            withContext(parentJob) {
                runtime.evaluate(source, "java.ajax('/nested')")
            }
        }
        withTimeout(2_000L) { transportStarted.await() }
        parentJob.cancel(kotlinx.coroutines.CancellationException("parent evaluation cancelled"))

        val error = runCatching { withTimeout(2_000L) { evaluation.await() } }.exceptionOrNull()
        withTimeout(2_000L) { transportCancelled.await() }

        assertTrue("Parent cancellation must remain cancellation, got $error", error is kotlinx.coroutines.CancellationException)
        assertTrue("Parent cancellation must not be rewritten as a rule timeout", error !is TimeoutCancellationException)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-scope.example/",
            name = "Nested AJAX source scope",
            baseUrl = "https://nested-ajax-scope.example/",
        ).withPinnedRawJson()
        val lockRequests = AtomicInteger()
        var contextBefore: Context? = null
        var contextAfter: Context? = null
        var threadBefore: Thread? = null
        var threadAfter: Thread? = null
        val nestedBaseUrl = "https://reader.example/book/"
        val runtime = RhinoSourceScriptRuntime(
            onSourceEvaluationLockRequested = { requestedSourceId ->
                assertEquals(source.id, requestedSourceId)
                lockRequests.incrementAndGet()
            },
            sourceAjaxHostCall = { requestedSource, sourceBase, baseUrl, _, callTimeoutMillis, _, _, evaluateNested, _ ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.id, sourceBase?.getKey())
                assertEquals(nestedBaseUrl, baseUrl)
                assertEquals(1_234L, callTimeoutMillis)
                contextBefore = Context.getCurrentContext()
                threadBefore = Thread.currentThread()
                val nestedValue = evaluateNested(
                    "var nestedOnly = 'child'; result + '|' + baseUrl + '|' + " +
                        "source.getKey() + '|' + java.getString('p@text', '<p>Nested helper</p>') + '|' + " +
                        "typeof java + '|' + typeof callerLexical;",
                    "response-body",
                )
                contextAfter = Context.getCurrentContext()
                threadAfter = Thread.currentThread()
                SourceHttpResponse(statusCode = 200, finalUrl = baseUrl, body = nestedValue.toString())
            },
        )

        val result = withTimeout(2_000) {
            runtime.evaluate(
                source,
                "let callerLexical = 'private'; var response = java.ajax('/chapter', 1234); " +
                    "response + '|' + typeof nestedOnly + '|' + callerLexical;",
                mapOf("baseUrl" to nestedBaseUrl),
            )
        }

        assertTrue("Expected successful nested host call, got $result", result is EngineResult.Success)
        assertEquals(
            "response-body|$nestedBaseUrl|${source.id}|Nested helper|object|undefined|undefined|private",
            (result as EngineResult.Success).value,
        )
        assertSame(contextBefore, contextAfter)
        assertSame(threadBefore, threadAfter)
        assertEquals("Nested eval must reuse the active evaluation lock", 1, lockRequests.get())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxExplicitCallTimeoutUsesSharedTransportWhenNestedHostIsDisabled() = runBlocking {
        val source = BookSource(
            id = "https://ajax-timeout-fallback.example/",
            name = "AJAX timeout fallback",
            baseUrl = "https://ajax-timeout-fallback.example/",
        )
        var receivedSourceId: String? = null
        var receivedBaseUrl: String? = null
        var receivedUrl: String? = null
        var receivedTimeout: Long? = null
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ -> error("Explicit timeout must not use the no-timeout callback") },
            sourceAjaxWithTimeout = { requestedSource, baseUrl, urlAndOptions, timeoutMillis ->
                receivedSourceId = requestedSource.id
                receivedBaseUrl = baseUrl
                receivedUrl = urlAndOptions
                receivedTimeout = timeoutMillis
                "timeout-response"
            },
        )

        val result = runtime.evaluate(
            source,
            "java.ajax('/chapter', 1234)",
            mapOf("baseUrl" to source.baseUrl),
        )

        assertTrue("Expected successful timeout-aware transport, got $result", result is EngineResult.Success)
        assertEquals("timeout-response", (result as EngineResult.Success).value)
        assertEquals(source.id, receivedSourceId)
        assertEquals(source.baseUrl, receivedBaseUrl)
        assertEquals("/chapter", receivedUrl)
        assertEquals(1_234L, receivedTimeout)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxExplicitCallTimeoutFailsClosedWithoutTimeoutTransport() = runBlocking {
        val source = BookSource(
            id = "https://ajax-timeout-unavailable.example/",
            name = "AJAX timeout unavailable",
            baseUrl = "https://ajax-timeout-unavailable.example/",
        )
        var noTimeoutCalls = 0
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                noTimeoutCalls++
                "must-not-ignore-timeout"
            },
        )

        val result = runtime.evaluate(source, "java.ajax('/chapter', 1234)")

        assertTrue("Expected fail-closed timeout error, got $result", result is EngineResult.Failure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
        assertEquals("A timeout must never be silently dropped", 0, noTimeoutCalls)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout() = runBlocking {
        val source = BookSource(
            id = "https://nested-timeout-ajax.example/",
            name = "Nested timeout",
            baseUrl = "https://nested-timeout-ajax.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                withTimeout(10) {
                    delay(100)
                    "unreachable"
                }
            },
        )

        val result = runtime.evaluate(source, "java.ajax('/chapter')")

        assertTrue("Expected RULE_TIMEOUT, got $result", result is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout() = runBlocking {
        val source = BookSource(
            id = "https://nested-timeout-generic-wrapper.example/",
            name = "Nested timeout generic wrapper",
            baseUrl = "https://nested-timeout-generic-wrapper.example/",
        )
        val nestedTimeout = runCatching {
            withTimeout(10) {
                delay(100)
                "unreachable"
            }
        }.exceptionOrNull() as TimeoutCancellationException
        val genericCancellation = kotlinx.coroutines.CancellationException("intermediate Rhino cancellation")
            .apply { initCause(nestedTimeout) }
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                throw IllegalStateException("Rhino host wrapper", genericCancellation)
            },
        )

        val result = runtime.evaluate(source, "java.ajax('/chapter')")

        assertTrue("Expected RULE_TIMEOUT, got $result", result is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain() = runBlocking {
        val source = BookSource(
            id = "https://parent-timeout-precedence.example/",
            name = "Parent timeout precedence",
            baseUrl = "https://parent-timeout-precedence.example/",
        )
        val parentJob = Job()
        val nestedTimeout = runCatching {
            withTimeout(10) {
                delay(100)
                "unreachable"
            }
        }.exceptionOrNull() as TimeoutCancellationException
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                parentJob.cancel(kotlinx.coroutines.CancellationException("parent job cancelled"))
                throw IllegalStateException("Rhino host wrapper", nestedTimeout)
            },
        )

        val error = runCatching {
            withContext(parentJob) {
                runtime.evaluate(source, "java.ajax('/chapter')")
            }
        }.exceptionOrNull()

        assertTrue("Expected parent cancellation, got $error", error is kotlinx.coroutines.CancellationException)
        assertTrue("Parent cancellation must not be reported as nested timeout", error !is TimeoutCancellationException)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun parentCancellationThrownByAjaxRemainsCancellationAfterRhinoWrapping() = runBlocking {
        val source = BookSource(
            id = "https://parent-cancel-ajax.example/",
            name = "Parent cancellation",
            baseUrl = "https://parent-cancel-ajax.example/",
        )
        val cancellation = kotlinx.coroutines.CancellationException("parent job cancelled")
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ -> throw cancellation },
        )

        val error = runCatching {
            runtime.evaluate(source, "java.ajax('/chapter')")
        }.exceptionOrNull()

        assertTrue(error is kotlinx.coroutines.CancellationException)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaGetWithOneRelativeUrlArgumentStillPerformsHttpGet() = runBlocking {
        val source = BookSource(
            id = "https://java-get-overload.example/",
            name = "Java get overload",
            baseUrl = "https://java-get-overload.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { requestedSource, baseUrl, url, headers ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(source.baseUrl, baseUrl)
                assertEquals("/chapter/1", url)
                assertEquals("gzip", headers["Accept-Encoding"])
                assertEquals(org.jsoup.helper.HttpConnection.DEFAULT_UA, headers["User-Agent"])
                app.badcat.engine.SourceHttpResponse(200, url, body = "chapter body")
            },
        )
        val result = runtime.evaluate(
            source,
            "java.get('/chapter/1', {}).body()",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertEquals("chapter body", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun formatsLegadoHtmlWhileKeepingAbsoluteImageLinks() = runBlocking {
        val source = BookSource(
            id = "https://html-format.example/",
            name = "HTML format",
            baseUrl = "https://html-format.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.htmlFormat('<div>Hello&nbsp;<b>world</b></div><p>Second</p><img data-src=\\\"/cover.jpg\\\">', 'https://reader.example/book/1')",
        )
        assertTrue("Legado htmlFormat failed: $result", result is EngineResult.Success)
        val formatted = (result as EngineResult.Success).value
        assertTrue(formatted.contains("Hello world"))
        assertTrue(formatted.contains("Second"))
        assertTrue(formatted.contains("<img src=\"https://reader.example/cover.jpg\">"))
        assertTrue(!formatted.contains("<div") && !formatted.contains("<b"))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun htmlFormatPrefersLazyImageUrlAndDropsUnsafeImageSchemes() = runBlocking {
        val source = BookSource(
            id = "https://html-images.example/",
            name = "HTML image safety",
            baseUrl = "https://html-images.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """java.htmlFormat('<img src="/placeholder.gif" data-src="../real.jpg"><img src="javascript:alert(1)"><img src="file:///etc/passwd"><img data-src="data:image/gif;base64,R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs="><img data-src="https://user:pass@cdn.example/cover.jpg">', 'https://reader.example/book/1')""",
        )
        assertTrue("Legado htmlFormat image handling failed: $result", result is EngineResult.Success)
        val formatted = (result as EngineResult.Success).value
        assertTrue(formatted.contains("<img src=\"https://reader.example/real.jpg\">"))
        assertTrue(formatted.contains("data:image/gif;base64,R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs="))
        assertTrue(formatted.contains("https://user:pass@cdn.example/cover.jpg"))
        assertTrue(!formatted.contains("placeholder.gif"))
        assertTrue(!formatted.contains("javascript:") && !formatted.contains("file:"))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun htmlFormatPreservesCredentialsInAbsoluteImageUrlWithoutRedirectBase() = runBlocking {
        val source = BookSource(
            id = "https://html-absolute-image.example/",
            name = "HTML absolute image",
            baseUrl = "https://html-absolute-image.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """java.htmlFormat('<img src="https://user:pass@cdn.example/cover.jpg">')""",
        )
        assertTrue("Legado htmlFormat absolute image handling failed: $result", result is EngineResult.Success)
        val formatted = (result as EngineResult.Success).value
        assertTrue(formatted.contains("""<img src="https://user:pass@cdn.example/cover.jpg">"""))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoHexAndUtcTimeHelpers() = runBlocking {
        val source = BookSource(
            id = "https://utility-helpers.example/",
            name = "Utility helpers",
            baseUrl = "https://utility-helpers.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.hexEncodeToString('AB') + '|' + java.bytesToStr(java.hexDecodeToByteArray('4142')) + '|' + java.timeFormatUTC(0, 'yyyy-MM-dd HH:mm', 0)",
        )
        assertEquals("4142|AB|1970-01-01 00:00", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsBoundedLegadoAjaxAllArrayRequests() = runBlocking {
        val source = BookSource(
            id = "https://ajax-all.example/",
            name = "Ajax all",
            baseUrl = "https://ajax-all.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequest = { _, _, method, url, _, _ ->
                assertEquals("GET", method)
                app.badcat.engine.SourceHttpResponse(200, url, body = "body:$url")
            },
        )
        val result = runtime.evaluate(
            source,
            "var responses = java.ajaxAll(['/one', '/two']); responses.length + '|' + responses[0].body() + '|' + responses[1].code() + '|' + responses[1].url()",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertEquals(
            "2|body:https://ajax-all.example/one|200|https://ajax-all.example/two",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaGetStringExtractsFromTheCurrentJsonDocument() = runBlocking {
        val source = BookSource(
            id = "https://json-get-string.example/",
            name = "JSON getString",
            baseUrl = "https://json-get-string.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.getString('$.update_time') + '|' + java.getString('$.id')",
            mapOf(
                "result" to """{"update_time":123456,"id":"book-7"}""",
                "baseUrl" to source.baseUrl,
            ),
        )
        assertEquals("123456|book-7", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesLegadoCookieGetKeySetReplaceAndRemoveHelpers() = runBlocking {
        val source = BookSource(
            id = "https://cookie-mutation.example/",
            name = "Cookie mutation",
            baseUrl = "https://cookie-mutation.example/",
        )
        val writes = mutableListOf<String>()
        val replacements = mutableListOf<String>()
        val removals = mutableListOf<String>()
        var cookieHeader = "sid=old; token=x=y"
        val runtime = RhinoSourceScriptRuntime(
            sourceCookieReader = { sourceId, url ->
                assertEquals(source.id, sourceId)
                assertEquals("https://cookie-mutation.example/book", url)
                cookieHeader
            },
            sourceCookieWriter = { sourceId, url, value ->
                assertEquals(source.id, sourceId)
                writes += "$url|$value"
                cookieHeader = value
            },
            sourceCookieReplacer = { sourceId, url, value ->
                assertEquals(source.id, sourceId)
                replacements += "$url|$value"
                cookieHeader = value
            },
            sourceCookieRemover = { sourceId, url ->
                assertEquals(source.id, sourceId)
                removals += url
                cookieHeader = ""
            },
        )
        val result = runtime.evaluate(
            source,
            """cookie.setCookie('https://cookie-mutation.example/book', 'sid=new'); cookie.getKey('https://cookie-mutation.example/book', 'sid')""",
        )
        assertEquals("new", (result as EngineResult.Success).value)
        val replaced = runtime.evaluate(
            source,
            """cookie.replaceCookie('https://cookie-mutation.example/book', 'sid=replaced'); cookie.getCookie('https://cookie-mutation.example/book')""",
        )
        assertEquals("sid=replaced", (replaced as EngineResult.Success).value)
        runtime.evaluate(source, """cookie.removeCookie('https://cookie-mutation.example/book')""")
        assertEquals(listOf("https://cookie-mutation.example/book|sid=new"), writes)
        assertEquals(listOf("https://cookie-mutation.example/book|sid=replaced"), replacements)
        assertEquals(listOf("https://cookie-mutation.example/book"), removals)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesSourceScopedLegadoCookieLookupHelpers() = runBlocking {
        val sourceId = "https://cookie-helper.example/"
        val runtime = RhinoSourceScriptRuntime(
            sourceCookieReader = { requestedSource, url ->
                if (requestedSource == sourceId && url.startsWith("https://cookie-helper.example/")) {
                    "sid=abc; token=x=y"
                } else {
                    ""
                }
            },
        )
        val source = BookSource(sourceId, "Cookie helper source", "https://cookie-helper.example/")

        val result = runtime.evaluate(
            source,
            "java.getCookie('https://cookie-helper.example/book') + '|' + " +
                "java.getCookie('https://cookie-helper.example/book', null) + '|' + " +
                "java.getCookie('https://cookie-helper.example/book', 'sid') + '|' + " +
                "java.getCookie('https://cookie-helper.example/book', 'token')",
        )

        assertEquals("sid=abc; token=x=y|sid=abc; token=x=y|abc|x=y", (result as EngineResult.Success).value)
        val otherSource = BookSource(
            "https://other-cookie-helper.example/",
            "Other cookie helper source",
            "https://other-cookie-helper.example/",
        )
        val isolated = runtime.evaluate(
            otherSource,
            "java.getCookie('https://cookie-helper.example/book', null)",
        )
        assertEquals("", (isolated as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
        runtime.clearSourceState(otherSource.id)
    }

    @Test
    fun acceptsLargeSourceJsLibWithoutLocalSizeCap() = runBlocking {
        val source = BookSource(
            id = "https://oversized.example/",
            name = "Oversized source",
            baseUrl = "https://oversized.example/",
            jsLib = " ".repeat(128 * 1024 + 1),
        ).withPinnedRawJson()

        val result = RhinoSourceScriptRuntime().evaluate(source, "'should not run'")

        assertTrue(result is EngineResult.Success)
        assertEquals("should not run", (result as EngineResult.Success).value)
    }
    @Test
    fun serializesConcurrentEvaluationForOneSource() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://concurrent.example/",
            name = "Concurrent source",
            baseUrl = "https://concurrent.example/",
            jsLib = "const concurrentPrefix = 'ok'; function concurrentValue(n) { return concurrentPrefix + n; }",
        )

        val results = coroutineScope {
            (1..12).map { index ->
                async(Dispatchers.Default) {
                    runtime.evaluate(source, "concurrentValue('$index')")
                }
            }.map { it.await() }
        }

        assertEquals(12, results.size)
        assertTrue(results.all { it is EngineResult.Success })
        runtime.clearSourceState(source.id)
    }

    @Test
    fun initializesLexicalJsLibDeclarationsOnlyOnce() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://lexical.example/",
            name = "Lexical source",
            baseUrl = "https://lexical.example/",
            jsLib = "const fixturePrefix = 'hello '; function lexicalGreeting(name) { return fixturePrefix + name; }",
        )

        val first = runtime.evaluate(source, "lexicalGreeting('one')")
        val second = runtime.evaluate(source, "lexicalGreeting('two')")

        assertEquals("hello one", (first as EngineResult.Success).value)
        assertEquals("hello two", (second as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }
    @Test
    fun clearsSourceGlobalsUnderTheEvaluationLock() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://clear-state.example/",
            name = "Clear state source",
            baseUrl = "https://clear-state.example/",
            jsLib = "function clearStateSharedHelper() { return true; }",
        ).withPinnedRawJson()

        val initialized = runtime.evaluate(source, "globalThis.__temporaryValue = 'kept'; globalThis.__temporaryValue")
        val beforeClear = runtime.evaluate(source, "globalThis.__temporaryValue")
        runtime.clearSourceState(source.id)
        val afterClear = runtime.evaluate(source, "typeof globalThis.__temporaryValue")

        assertEquals("kept", (initialized as EngineResult.Success).value)
        assertEquals("kept", (beforeClear as EngineResult.Success).value)
        assertTrue("Source global re-evaluation failed after clear: $afterClear", afterClear is EngineResult.Success)
        assertEquals("undefined", (afterClear as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun resetsLexicalScopeWhenSourceJsLibChanges() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val sourceV1 = BookSource(
            id = "https://edited-source.example/",
            name = "Edited source",
            baseUrl = "https://edited-source.example/",
            jsLib = "const editedPrefix = 'old'; function editedValue() { return editedPrefix; }",
        )
        val sourceV2 = sourceV1.copy(
            jsLib = "const editedPrefix = 'new'; function editedValue() { return editedPrefix; }",
        )

        val beforeEdit = runtime.evaluate(sourceV1, "editedValue()")
        val afterEdit = runtime.evaluate(sourceV2, "editedValue()")

        assertEquals("old", (beforeEdit as EngineResult.Success).value)
        assertEquals("new", (afterEdit as EngineResult.Success).value)
        runtime.clearSourceState(sourceV1.id)
    }


    @Test
    fun initializesMainJsOnceBeforeSourceRules() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://main-js.example/",
            name = "Main JS source",
            baseUrl = "https://main-js.example/",
            mainJs = "var mainJsRuns = 0; mainJsRuns++; function mainJsValue() { return mainJsRuns; }",
        )

        val first = runtime.evaluate(source, "mainJsValue()")
        val second = runtime.evaluate(source, "mainJsValue()")

        assertEquals("1", (first as EngineResult.Success).value)
        assertEquals("1", (second as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun resetsSourceScopeWhenMainJsChanges() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val sourceV1 = BookSource(
            id = "https://main-js-edit.example/",
            name = "Main JS edit source",
            baseUrl = "https://main-js-edit.example/",
            mainJs = "const mainJsLabel = 'old'; function readMainJsLabel() { return mainJsLabel; }",
        )
        val sourceV2 = sourceV1.copy(
            mainJs = "const mainJsLabel = 'new'; function readMainJsLabel() { return mainJsLabel; }",
        )

        val first = runtime.evaluate(sourceV1, "readMainJsLabel()")
        val second = runtime.evaluate(sourceV2, "readMainJsLabel()")

        assertEquals("old", (first as EngineResult.Success).value)
        assertEquals("new", (second as EngineResult.Success).value)
        runtime.clearSourceState(sourceV1.id)
    }
    @Test
    fun persistsSourceVariablesPerBookSourceAndClearsThemWithSourceState() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val first = BookSource(
            id = "https://variables-one.example/",
            name = "Variables one",
            baseUrl = "https://variables-one.example/",
        )
        val second = BookSource(
            id = "https://variables-two.example/",
            name = "Variables two",
            baseUrl = "https://variables-two.example/",
        )

        assertTrue(runtime.putString(first, "session", "one") is EngineResult.Success)
        val firstValue = runtime.getString(first, "session")
        val secondValue = runtime.getString(second, "session")
        assertTrue(firstValue is EngineResult.Success)
        assertTrue(secondValue is EngineResult.Success)
        assertEquals("one", (firstValue as EngineResult.Success<String?>).value)
        assertEquals(null, (secondValue as EngineResult.Success<String?>).value)

        runtime.clearSourceState(first.id)
        val clearedValue = runtime.getString(first, "session")
        assertTrue(clearedValue is EngineResult.Success)
        assertEquals(null, (clearedValue as EngineResult.Success<String?>).value)
    }


    @Test
    fun acceptsLargeMainJsWithoutLocalSizeCap() = runBlocking {
        val source = BookSource(
            id = "https://oversized-main-js.example/",
            name = "Oversized mainJs source",
            baseUrl = "https://oversized-main-js.example/",
            mainJs = " ".repeat(128 * 1024 + 1),
        ).withPinnedRawJson()

        val result = RhinoSourceScriptRuntime().evaluate(source, "'must not run'")

        assertTrue(result is EngineResult.Success)
        assertEquals("must not run", (result as EngineResult.Success).value)
    }


    @Test
    fun supportsNativeJavaImporterAesCbcDecryption() = runBlocking {
        val source = BookSource(
            id = "https://aes-compat.example/",
            name = "AES compatibility",
            baseUrl = "https://aes-compat.example/",
        )
        val key = "0123456789abcdef".toByteArray(Charsets.UTF_8)
        val iv = ByteArray(16) { it.toByte() }
        val plaintext = "Legado AES fixture".toByteArray(Charsets.UTF_8)
        val encryptor = Cipher.getInstance("AES/CBC/PKCS5Padding")
        encryptor.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        val payload = iv + encryptor.doFinal(plaintext)
        val encoded = Base64.getEncoder().encodeToString(payload)
        val runtime = RhinoSourceScriptRuntime()
        val script = """
            var javaImport = new JavaImporter();
            javaImport.importPackage(Packages.java.lang, Packages.javax.crypto.spec, Packages.javax.crypto, Packages.java.util);
            with (javaImport) {
                var ivEncData = Base64.getDecoder().decode('$encoded');
                var secret = new SecretKeySpec(new Packages.java.lang.String('0123456789abcdef').getBytes(), 'AES');
                var vector = new IvParameterSpec(Arrays.copyOfRange(ivEncData, 0, 16));
                var cipher = Cipher.getInstance('AES/CBC/PKCS5Padding');
                cipher.init(2, secret, vector);
                new Packages.java.lang.String(cipher.doFinal(Arrays.copyOfRange(ivEncData, 16, ivEncData.length)), 'UTF-8').toString();
            }
        """.trimIndent()

        val shimCheck = runtime.evaluate(
            source,
            "typeof Packages + '|' + typeof JavaImporter + '|' + typeof String.prototype.getBytes + '|' + typeof Packages.javax + '|' + typeof Packages.javax.crypto.spec",
        )
        assertTrue("Native JavaImporter unavailable: $shimCheck", shimCheck is EngineResult.Success)
        assertEquals("object|function|undefined|object|object", (shimCheck as EngineResult.Success).value)

        val result = runtime.evaluate(source, script)

        assertTrue("Native AES script failed: $result", result is EngineResult.Success)
        assertEquals("Legado AES fixture", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesLegadoChineseConversionHelpersToSourceScripts() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://chinese-conversion.example/",
            name = "Chinese conversion source",
            baseUrl = "https://chinese-conversion.example/",
        )

        val result = runtime.evaluate(
            source,
            "java.t2s('繁體中文') + '|' + java.s2t('繁体中文')",
        )

        assertEquals("繁体中文|繁體中文", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun exposesLegadoGetStringListAndGetElementHelpers() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://element-helpers.example/",
            name = "Element helpers",
            baseUrl = "https://element-helpers.example/",
        )
        val html = """<ul><li>First</li><li>Second</li></ul>"""
        val result = runtime.evaluate(
            source,
            "var values = java.getStringList('ul li@text'); values.size() + '|' + values.get(0) + '|' + values.get(1) + '|' + java.getElement('ul li.0').text() + '|' + java.getElement('ul li.1').toString()",
            mapOf("result" to html, "baseUrl" to source.baseUrl),
        )

        assertTrue("Legado element helpers failed: $result", result is EngineResult.Success)
        assertEquals("2|First|Second|First|<li>Second</li>", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun exposesLegadoGetElementsListAndIndexedAccess() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://elements-helpers.example/",
            name = "Element collection helpers",
            baseUrl = "https://elements-helpers.example/",
        )
        val html = """<ul><li>First</li><li>Second</li></ul>"""
        val result = runtime.evaluate(
            source,
            "var items = java.getElements('ul li'); items.size() + '|' + items.get(1).text() + '|' + items.toArray()[0].text() + '|' + items[0].text() + '|' + items.length",
            mapOf("result" to html, "baseUrl" to source.baseUrl),
        )

        assertTrue("Legado getElements failed: $result", result is EngineResult.Success)
        assertEquals("2|Second|First|First|2", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun returnsBoundedJavaScriptAndLegadoElementArraysAsHtmlFragments() = runBlocking {
        val source = BookSource(
            id = "https://array-results.example/",
            name = "Array results",
            baseUrl = "https://array-results.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val html = "<ul><li>First</li><li>Second</li></ul>"
        val elements = runtime.evaluate(
            source,
            "java.getElements('ul li')",
            mapOf("result" to html, "baseUrl" to source.baseUrl),
        )
        val elementHtml = (elements as EngineResult.Success).value
        assertTrue(elementHtml.contains("<li>First</li>"))
        assertTrue(elementHtml.contains("<li>Second</li>"))

        val nativeArray = runtime.evaluate(
            source,
            "['<li>Alpha</li>', '<li>Beta</li>']",
        )
        val arrayHtml = (nativeArray as EngineResult.Success).value
        assertTrue(arrayHtml.contains("<li>Alpha</li>"))
        assertTrue(arrayHtml.contains("<li>Beta</li>"))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoAesBase64AndSymmetricCryptoHelpers() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://legacy-crypto.example/",
            name = "Legacy crypto",
            baseUrl = "https://legacy-crypto.example/",
        )
        val key = "0123456789abcdef".toByteArray(Charsets.UTF_8)
        val iv = "abcdef0123456789".toByteArray(Charsets.UTF_8)
        val plaintext = "Encrypted chapter payload".toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        val encrypted = Base64.getEncoder().encodeToString(cipher.doFinal(plaintext))
        val script = "java.aesBase64DecodeToString('$encrypted','0123456789abcdef','AES/CBC/PKCS7Padding','abcdef0123456789') + '|' + java.toURL(baseUrl).host"
        val result = runtime.evaluate(source, script, mapOf("baseUrl" to source.baseUrl))

        assertTrue("Legado crypto helper failed: $result", result is EngineResult.Success)
        assertEquals("Encrypted chapter payload|legacy-crypto.example", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun supportsLegadoJavaGetHttpOverloadWithHeadersAndResponseAccessors() = runBlocking {
        val captured = mutableMapOf<String, String>()
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, url, headers ->
                captured["url"] = url
                captured.putAll(headers)
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    headers = mapOf("Location" to listOf("/redirected")),
                    body = "GET response body",
                )
            },
        )
        val source = BookSource(
            id = "https://http-get.example/",
            name = "HTTP GET helper",
            baseUrl = "https://http-get.example/",
        )

        val result = runtime.evaluate(
            source,
            "var response = java.get('/resource', {'User-Agent':'Legado fixture'}); response.body() + '|' + response.statusCode() + '|' + response.header('Location')",
            mapOf("baseUrl" to source.baseUrl),
        )

        assertTrue("Legado java.get overload failed: $result", result is EngineResult.Success)
        assertEquals("GET response body|200|/redirected", (result as EngineResult.Success).value)
        assertEquals("/resource", captured["url"])
        assertEquals("Legado fixture", captured["User-Agent"])
        runtime.clearSourceState(source.id)
    }


    @Test
    fun supportsLegadoGetStringWithExplicitContent() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://explicit-content.example/",
            name = "Explicit content selector",
            baseUrl = "https://explicit-content.example/",
        )
        val result = runtime.evaluate(
            source,
            "java.getString('a@text', '<a>Explicit fragment</a>')",
        )

        assertTrue("Explicit-content getString failed: $result", result is EngineResult.Success)
        assertEquals("Explicit fragment", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun supportsLegadoDesCbcDecryptionHelper() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://des-crypto.example/",
            name = "DES compatibility",
            baseUrl = "https://des-crypto.example/",
        )
        val key = "12345678".toByteArray(Charsets.UTF_8)
        val iv = "abcdefgh".toByteArray(Charsets.UTF_8)
        val plaintext = "DES encrypted chapter".toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("DES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "DES"), IvParameterSpec(iv))
        val encrypted = Base64.getEncoder().encodeToString(cipher.doFinal(plaintext))
        val result = runtime.evaluate(
            source,
            "java.createSymmetricCrypto('DES/CBC/PKCS5Padding','12345678','abcdefgh').decryptStr(java.base64DecodeToByteArray('$encrypted'))",
        )

        assertTrue("Legado DES helper failed: $result", result is EngineResult.Success)
        assertEquals("DES encrypted chapter", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun restoresPinnedLegacySymmetricCryptoOverloadsAndAesDesTripleDesHelpers() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://legacy-crypto-overloads.example/",
            name = "Legacy crypto overloads",
            baseUrl = "https://legacy-crypto-overloads.example/",
        )

        val aesKey = "0123456789abcdef"
        val aesIv = "abcdef0123456789"
        val aesPlaintext = "AES legacy helper payload"
        val aesCipher = Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
            init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(aesKey.toByteArray(Charsets.UTF_8), "AES"),
                IvParameterSpec(aesIv.toByteArray(Charsets.UTF_8)),
            )
        }
        val aesEncrypted = Base64.getEncoder().encodeToString(
            aesCipher.doFinal(aesPlaintext.toByteArray(Charsets.UTF_8)),
        )

        val desEdeKey = "0123456789abcdefghijklmn"
        val desEdeIv = "abcdefgh"
        val desEdePlaintext = "Triple DES legacy helper payload"
        val desEdeCipher = Cipher.getInstance("DESede/CBC/PKCS5Padding").apply {
            init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(desEdeKey.toByteArray(Charsets.UTF_8), "DESede"),
                IvParameterSpec(desEdeIv.toByteArray(Charsets.UTF_8)),
            )
        }
        val desEdeEncrypted = Base64.getEncoder().encodeToString(
            desEdeCipher.doFinal(desEdePlaintext.toByteArray(Charsets.UTF_8)),
        )

        val script =
            "java.aesDecodeToString('$aesEncrypted','$aesKey','AES/CBC/PKCS5Padding','$aesIv') + '|' + " +
                "java.tripleDESDecodeStr('$desEdeEncrypted','$desEdeKey','CBC','PKCS5Padding','$desEdeIv') + '|' + " +
                "java.createSymmetricCrypto('AES/ECB/PKCS5Padding','$aesKey').decryptStr(" +
                "java.createSymmetricCrypto('AES/ECB/PKCS5Padding','$aesKey').encryptBase64('ECB overload'))"

        val result = runtime.evaluate(source, script)
        assertTrue("Legacy symmetric helper API failed: $result", result is EngineResult.Success)
        assertEquals(
            "$aesPlaintext|$desEdePlaintext|ECB overload",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoGlobalCacheAndCommonStringHelpers() = runBlocking {
        val localFiles = InMemorySourceScriptLocalFileStore().apply {
            writeFile("/helper.js", "({value:'imported'})".toByteArray())
        }
        val runtime = RhinoSourceScriptRuntime(sourceLocalFileStore = localFiles)
        val first = BookSource(
            id = "https://cache-one.example/",
            name = "Cache one",
            baseUrl = "https://cache-one.example/",
        )
        val second = first.copy(id = "https://cache-two.example/", baseUrl = "https://cache-two.example/")
        val firstResult = runtime.evaluate(
            first,
            "cache.putMemory('token', {value:'cached'}); cache.getFromMemory('token').value + '|' + java.hexDecodeToString('48656c6c6f') + '|' + java.bytesToStr(java.base64DecodeToByteArray('V29ybGQ=')) + '|' + java.importScript('/helper.js')",
        )
        val secondResult = runtime.evaluate(second, "String(cache.getFromMemory('token').value)")

        assertTrue("Legado global cache/string helpers failed: $firstResult", firstResult is EngineResult.Success)
        assertEquals("cached|Hello|World|({value:'imported'})", (firstResult as EngineResult.Success).value)
        assertTrue(secondResult is EngineResult.Success)
        assertEquals("cached", (secondResult as EngineResult.Success).value)
        runtime.evaluate(first, "cache.deleteMemory('token')")
        runtime.clearSourceState(first.id)
        runtime.clearSourceState(second.id)
    }


    @Test
    fun supportsLegadoSelectorHelpersWithExplicitContentAndOneArgumentHttpGet() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, url, _ ->
                app.badcat.engine.SourceHttpResponse(200, url, body = "one argument GET")
            },
        )
        val source = BookSource(
            id = "https://helper-overloads.example/",
            name = "Helper overloads",
            baseUrl = "https://helper-overloads.example/",
        )
        val result = runtime.evaluate(
            source,
            "var values = java.getStringList('li@text', '<ul><li>A</li><li>B</li></ul>'); values.size() + '|' + values.get(0) + '|' + values.get(1) + '|' + java.getElement('li.1', '<ul><li>A</li><li>B</li></ul>').text() + '|' + java.getElements('li', '<ul><li>A</li><li>B</li></ul>').get(0).text() + '|' + java.get('/plain', {}).body()",
            mapOf("baseUrl" to source.baseUrl),
        )

        assertTrue("Legado helper overloads failed: $result", result is EngineResult.Success)
        assertEquals("2|A|B|B|A|one argument GET", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoJsoupGetResponseSelectionAndParsing() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, url, headers ->
                assertEquals("yes", headers["X-Test"])
                assertEquals("gzip", headers["Accept-Encoding"])
                assertEquals(org.jsoup.helper.HttpConnection.DEFAULT_UA, headers["User-Agent"])
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "<div class='page-search' data-id='book-42'><span>Found</span></div>",
                )
            },
        )
        val source = BookSource(
            id = "https://jsoup-get.example/",
            name = "Jsoup GET response",
            baseUrl = "https://jsoup-get.example/",
        )
        val result = runtime.evaluate(
            source,
            "var res = java.get('/search', {'X-Test':'yes'}); res.parse().select('.page-search').attr('data-id') + '|' + res.parse().select('.page-search').text() + '|' + res.statusCode() + '|' + res.header('Content-Type')",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado Jsoup response helpers failed: $result", result is EngineResult.Success)
        assertEquals("book-42|Found|200|null", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }
    @Test
    fun jsoupExplicitHeadersOverrideDefaultHeadersCaseInsensitively() {
        val headers = jsoupRequestHeaders(
            linkedMapOf(
                "user-agent" to "source-agent",
                "ACCEPT-ENCODING" to "br",
                "X-Test" to "value",
            ),
        )
        assertEquals(3, headers.size)
        assertEquals(null, headers["User-Agent"])
        assertEquals(null, headers["Accept-Encoding"])
        assertEquals("source-agent", headers["user-agent"])
        assertEquals("br", headers["ACCEPT-ENCODING"])
        assertEquals("value", headers["X-Test"])
    }

    @Test
    fun jsoupGetHeadAndPostRejectHttpErrorResponsesThroughRhinoCallChain() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequestForJsoup = { _, _, _, url, _, _, _ ->
                app.badcat.engine.SourceHttpResponse(
                    statusCode = if (url.endsWith("missing")) 404 else 503,
                    finalUrl = url,
                    body = "HTTP failure",
                )
            },
        )
        val source = BookSource(
            id = "https://jsoup-status.example/",
            name = "Jsoup status behavior",
            baseUrl = "https://jsoup-status.example/",
        )
        for (script in listOf(
            "java.get('/missing', {}).statusCode()",
            "java.head('/unavailable', {}).statusCode()",
            "java.post('/unavailable', 'payload', {}).statusCode()",
        )) {
            val result = runtime.evaluate(source, script, mapOf("baseUrl" to source.baseUrl))
            assertTrue("Jsoup HTTP status must fail like pinned Jsoup: $script -> $result", result is EngineResult.Failure)
            assertTrue(
                "Failure must preserve the HTTP-status diagnostic: $result",
                (result as EngineResult.Failure).message.contains("HTTP error fetching URL"),
            )
        }
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoHeadPostAndConnectHttpHelpers() = runBlocking {
        val seen = mutableListOf<String>()
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequest = { _, _, method, url, body, headers ->
                seen += "$method|$url|${body.orEmpty()}|${headers["X-Token"].orEmpty()}"
                app.badcat.engine.SourceHttpResponse(200, url, body = if (method == "HEAD") "" else "${method} response")
            },
            sourceConnectRequest = { _, _, url ->
                seen += "CONNECT|$url||"
                app.badcat.engine.SourceHttpResponse(200, url, body = "GET response")
            },
        )
        val source = BookSource(
            id = "https://http-methods.example/",
            name = "HTTP methods",
            baseUrl = "https://http-methods.example/",
        )
        val result = runtime.evaluate(
            source,
            "java.head('/head', {'X-Token':'h'}).statusCode() + '|' + java.post('/submit', 'payload', {'X-Token':'p'}).body() + '|' + java.connect('/connect').body()",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado HTTP method helpers failed: $result", result is EngineResult.Success)
        assertEquals("200|POST response|GET response", (result as EngineResult.Success).value)
        assertEquals(
            listOf(
                "HEAD|/head||h",
                "POST|/submit|payload|p",
                "CONNECT|/connect||",
            ),
            seen,
        )
        runtime.clearSourceState(source.id)
    }
    @Test
    fun fallbackJavaBridgeConnectRunsFullAnalyzeUrlOptionAndBodyJsPipelineOnActiveRhinoThread() = runBlocking {
        var capturedRequest: SourceHttpRequest? = null
        var connectThreadId: Long? = null
        val requestClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                capturedRequest = request
                val rawRequestBuilder = okhttp3.Request.Builder().url(request.url)
                request.headers.forEach { (name, value) -> rawRequestBuilder.header(name, value) }
                val rawRequest = rawRequestBuilder.method(request.method, request.body?.toRequestBody()).build()
                val rawResponse = okhttp3.Response.Builder()
                    .request(rawRequest)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("raw-body".toResponseBody())
                    .build()
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "raw-body", rawResponse = rawResponse),
                )
            }
        }
        SharedPreferencesSourceCookieJar(RuntimeEnvironment.getApplication())
        AnalyzeUrlHttpRuntime.install(requestClient, SourceRequestRateLimiter { _, _ -> })
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectAnalyzeUrl = { source, ruleUrl, evaluator, headerMapOverride, callTimeoutMillis ->
                connectThreadId = Thread.currentThread().id
                assertTrue(org.htmlunit.corejs.javascript.Context.getCurrentContext() != null)
                val checkedEvaluator = object : LegadoEmbeddedScriptEvaluator {
                    override suspend fun evaluate(
                        script: String,
                        key: String?,
                        page: Int?,
                    ): EngineResult<Any?> = evaluator.evaluate(script, key, page)

                    override suspend fun evaluateSourceHeaders(
                        source: BookSource,
                    ): EngineResult<Map<String, String>> {
                        assertEquals(connectThreadId, Thread.currentThread().id)
                        assertTrue(org.htmlunit.corejs.javascript.Context.getCurrentContext() != null)
                        return evaluator.evaluateSourceHeaders(source)
                    }

                    override suspend fun evaluateWithResult(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                    ): EngineResult<Any?> = evaluator.evaluateWithResult(script, key, page, result)

                    override suspend fun evaluateWithContext(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                        baseUrl: String,
                    ): EngineResult<Any?> {
                        assertEquals(connectThreadId, Thread.currentThread().id)
                        assertTrue(org.htmlunit.corejs.javascript.Context.getCurrentContext() != null)
                        return evaluator.evaluateWithContext(script, key, page, result, baseUrl)
                    }
                }
                SourceHttpGateway(
                    client = requestClient,
                    embeddedScriptEvaluator = checkedEvaluator,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    headerMapOverride = headerMapOverride,
                )
            },
        )
        // Intentionally omit rawJson to exercise the runtime's fallback Java bridge.
        // A pinned BaseSource uses AnalyzeUrlHttpRuntime directly and does not invoke
        // the sourceConnectAnalyzeUrl fallback callback asserted by this regression.
        val source = BookSource(
            id = "https://connect-analyze-url.example/source.json",
            name = "Connect AnalyzeUrl",
            baseUrl = "https://connect-analyze-url.example/",
            header = "<js>({ 'X-Header': connectShared() + ':' + typeof connectMainOnly })</js>",
            jsLib = "function connectShared() { return 'shared'; }",
            mainJs = "function connectMainOnly() { return 'main'; }",
        )
        val ruleUrl = """https://connect-analyze-url.example/search, {"method":"POST","headers":{"X-Option":"option"},"body":"q=cat","js":"result + '?from=' + connectShared() + '&main=' + typeof connectMainOnly + '&identity=' + String(java === source && source === sourceApi)","bodyJs":"result + '!' + connectShared() + ':' + String(java === source && source === sourceApi)"}"""

        val escapedRuleUrl = ruleUrl.replace("\\", "\\\\").replace("'", "\\'")
        val result = runtime.evaluate(source, "java.connect('$escapedRuleUrl').body()")

        assertTrue("connect AnalyzeUrl pipeline failed: $result", result is EngineResult.Success)
        assertEquals("raw-body!shared:false", (result as EngineResult.Success).value)
        val request = requireNotNull(capturedRequest)
        assertEquals("POST", request.method)
        assertEquals("https://connect-analyze-url.example/search?from=shared&main=undefined&identity=false", request.url)
        assertEquals("q=cat", request.body)
        assertEquals("option", request.headers["X-Option"])
        assertEquals("shared:undefined", request.headers["X-Header"])
        assertTrue(connectThreadId != null)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectEvaluatesDynamicBaseSourceHeaderOnActiveRhinoThreadBeforeTransport() = runBlocking {
        var capturedHeaders: Map<String, String>? = null
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectRequestWithHeaders = { _, _, url, sourceHeaders ->
                capturedHeaders = sourceHeaders
                SourceHttpResponse(200, url, body = "connected")
            },
        )
        val source = BookSource(
            id = "https://connect-dynamic-header.example/source.json",
            name = "Connect dynamic header",
            baseUrl = "https://connect-dynamic-header.example/",
            header = "<js>({ 'X-Header': headerSharedValue() + ':' + String(baseUrl) + ':' + typeof headerMainOnly })</js>",
            jsLib = "function headerSharedValue() { return 'shared'; }",
            mainJs = "function headerMainOnly() { return 'main'; }",
        )

        val result = runtime.evaluate(source, "java.connect('/resource').body()")

        assertTrue("connect dynamic header request failed: $result", result is EngineResult.Success)
        assertEquals("connected", (result as EngineResult.Success).value)
        assertEquals(
            mapOf("X-Header" to "shared:${source.id}:undefined"),
            capturedHeaders,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectHeaderMapFBypassesBaseSourceHeaderButKeepsAnalyzeUrlStages() = runBlocking {
        var capturedRequest: SourceHttpRequest? = null
        var headerEvaluations = 0
        var connectThreadId: Long? = null
        val requestClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                capturedRequest = request
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "raw-body"))
            }
        }
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectAnalyzeUrl = { source, ruleUrl, evaluator, headerMapOverride, callTimeoutMillis ->
                connectThreadId = Thread.currentThread().id
                assertTrue(org.htmlunit.corejs.javascript.Context.getCurrentContext() != null)
                val checkedEvaluator = object : LegadoEmbeddedScriptEvaluator {
                    override suspend fun evaluate(
                        script: String,
                        key: String?,
                        page: Int?,
                    ): EngineResult<Any?> = evaluator.evaluate(script, key, page)

                    override suspend fun evaluateSourceHeaders(
                        source: BookSource,
                    ): EngineResult<Map<String, String>> {
                        headerEvaluations++
                        return evaluator.evaluateSourceHeaders(source)
                    }

                    override suspend fun evaluateWithResult(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                    ): EngineResult<Any?> = evaluator.evaluateWithResult(script, key, page, result)

                    override suspend fun evaluateWithContext(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                        baseUrl: String,
                    ): EngineResult<Any?> {
                        assertEquals(connectThreadId, Thread.currentThread().id)
                        assertTrue(org.htmlunit.corejs.javascript.Context.getCurrentContext() != null)
                        return evaluator.evaluateWithContext(script, key, page, result, baseUrl)
                    }
                }
                SourceHttpGateway(
                    client = requestClient,
                    embeddedScriptEvaluator = checkedEvaluator,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    headerMapOverride = headerMapOverride,
                )
            },
        )
        val source = BookSource(
            id = "https://connect-header-override.example/source.json",
            name = "Connect headerMapF",
            baseUrl = "https://connect-header-override.example/",
            header = "<js>java.putString('connect-header-ran', 'yes'); ({ 'X-Source': 'must-not-appear' })</js>",
        )
        val ruleUrl = """https://connect-header-override.example/search, {"method":"POST","headers":{"X-Option":"option"},"body":"q=cat","js":"result + '?override=js'","bodyJs":"result + '!override'"}"""
        val escapedRuleUrl = ruleUrl.replace("\\", "\\\\").replace("'", "\\'")
        val headerMapF = """{"X-Explicit":"explicit"}"""
        val escapedHeaderMapF = headerMapF.replace("\\", "\\\\").replace("'", "\\'")
        val script = "var response = java.connect('$escapedRuleUrl', '$escapedHeaderMapF'); " +
            "response.body() + '|' + java.getStoredString('connect-header-ran')"

        val result = runtime.evaluate(source, script)

        assertTrue("connect headerMapF pipeline failed: $result", result is EngineResult.Success)
        assertEquals("raw-body!override|", (result as EngineResult.Success).value)
        assertEquals(0, headerEvaluations)
        val request = requireNotNull(capturedRequest)
        assertEquals("POST", request.method)
        assertEquals("https://connect-header-override.example/search?override=js", request.url)
        assertEquals("q=cat", request.body)
        assertEquals("explicit", request.headers["X-Explicit"])
        assertEquals("option", request.headers["X-Option"])
        assertEquals(null, request.headers["X-Source"])
        assertEquals(true, request.bypassLoginHeaders)
        assertEquals(false, request.injectDefaultUserAgentBeforeHeaders)
        assertTrue(connectThreadId != null)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun ajaxAndConnectCallTimeoutsReachTheAnalyzeUrlGateway() = runBlocking {
        val observed = mutableListOf<Pair<String, Long?>>()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { _, _, _, url, timeout, _, _, _, _ ->
                observed += url to timeout
                SourceHttpResponse(statusCode = 200, finalUrl = url, body = "ajax-body")
            },
            sourceConnectAnalyzeUrl = { _, url, _, headers, callTimeoutMillis ->
                observed += url to callTimeoutMillis
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = url,
                        body = headers?.get("X-Explicit") ?: "ajax-body",
                    ),
                )
            },
        )
        val source = BookSource(
            id = "https://call-timeout.example/source.json",
            name = "Call timeout",
            baseUrl = "https://call-timeout.example/",
        )

        val result = runtime.evaluate(
            source,
            "var a = java.ajax('/ajax', 1234); " +
                """var c = java.connect('/connect', '{"X-Explicit":"connect-body"}', 5678); """ +
                "a + '|' + c.body()",
        )

        assertTrue("callTimeout requests should succeed through AnalyzeUrl: $result", result is EngineResult.Success)
        assertEquals("ajax-body|connect-body", (result as EngineResult.Success).value)
        assertEquals(listOf("/ajax" to 1_234L, "/connect" to 5_678L), observed)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun defaultAnalyzeUrlHostFailsClosedWhenExplicitCallTimeoutCannotBeApplied() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://missing-call-timeout-host.example/source.json",
            name = "Missing call timeout host",
            baseUrl = "https://missing-call-timeout-host.example/",
        )

        val result = runtime.evaluate(source, "java.ajax('/resource', 1500)")

        assertTrue("fallback host must fail closed for explicit callTimeout: $result", result is EngineResult.Failure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
        assertTrue((result as EngineResult.Failure).message.contains("java.ajax callTimeout transport is not connected"))
        runtime.clearSourceState(source.id)
    }
    @Test
    fun connectConvertsAnalyzeUrlGatewayFailureToSyntheticStrResponse() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectAnalyzeUrl = { _, _, _, _, _ ->
                EngineResult.Failure(
                    EngineErrorCode.NETWORK,
                    "connect gateway failed",
                    IllegalStateException("connect gateway transport failed"),
                )
            },
        )
        val source = BookSource(
            id = "https://connect-gateway-failure.example/",
            name = "Connect gateway failure",
            baseUrl = "https://connect-gateway-failure.example/",
        )

        val result = runtime.evaluate(
            source,
            "var response = java.connect('/resource'); response.code() + '|' + response.message() + '|' + response.body().includes('connect gateway transport failed')",
        )

        assertTrue("gateway failure should become the upstream synthetic response: $result", result is EngineResult.Success)
        assertEquals("200|OK|true", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectPropagatesAnalyzeUrlInitializationFailureInsteadOfSyntheticStrResponse() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectAnalyzeUrl = { _, _, _, _, _ ->
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "URL script initialization failed",
                    app.badcat.engine.AnalyzeUrlInitializationException("URL script initialization failed"),
                )
            },
        )
        val source = BookSource(
            id = "https://connect-init-failure.example/",
            name = "Connect initialization failure",
            baseUrl = "https://connect-init-failure.example/",
        )

        val result = runtime.evaluate(source, "java.connect('/resource').code()")

        assertTrue("AnalyzeUrl construction failures must propagate: $result", result is EngineResult.Failure)
        val failure = result as EngineResult.Failure
        assertEquals(EngineErrorCode.PARSE, failure.code)
        assertTrue(failure.message.contains("URL script initialization failed"))
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectReturnsSyntheticStrResponseForTransportFailure() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectRequestWithHeaders = { _, _, _, _ ->
                throw IllegalStateException("connect transport failed")
            },
        )
        val source = BookSource(
            id = "https://connect-failure.example/",
            name = "Connect failure",
            baseUrl = "https://connect-failure.example/",
        )

        val result = runtime.evaluate(
            source,
            "var response = java.connect('/resource'); " +
                "response.code() + '|' + response.message() + '|' + response.body().includes('connect transport failed')",
        )

        assertTrue("connect should return a synthetic StrResponse: $result", result is EngineResult.Success)
        assertEquals("200|OK|true", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectFallsBackToDefaultHeadersWhenDynamicHeaderScriptFails() = runBlocking {
        var capturedHeaders: Map<String, String>? = null
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectRequestWithHeaders = { _, _, url, sourceHeaders ->
                capturedHeaders = sourceHeaders
                SourceHttpResponse(200, url, body = "connected")
            },
        )
        val source = BookSource(
            id = "https://connect-header-fallback.example/source.json",
            name = "Connect header fallback",
            baseUrl = "https://connect-header-fallback.example/",
            header = "<js>throw new Error('header script failed')</js>",
        )

        val result = runtime.evaluate(source, "java.connect('/resource').body()")

        assertTrue("connect should fall back to default headers: $result", result is EngineResult.Success)
        assertEquals("connected", (result as EngineResult.Success).value)
        assertEquals(emptyMap<String, String>(), capturedHeaders)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectPropagatesParentCancellationInsteadOfSyntheticSuccess() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectRequestWithHeaders = { _, _, _, _ ->
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            },
        )
        val source = BookSource(
            id = "https://connect-cancel.example/",
            name = "Connect cancellation",
            baseUrl = "https://connect-cancel.example/",
        )
        val evaluation = async { runtime.evaluate(source, "java.connect('/slow').body()") }

        withTimeout(5_000) { started.await() }
        evaluation.cancel()
        withTimeout(2_000) { evaluation.join() }

        assertTrue(evaluation.isCancelled)
        withTimeout(2_000) { cancelled.await() }
        runtime.clearSourceState(source.id)
    }

    @Test
    fun connectDistinguishesNullHeaderMapFromEmptyAndNonEmptyOverrides() = runBlocking {
        val calls = mutableListOf<String>()
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequest = { _, _, method, url, _, headers ->
                calls += "source|$method|$url|$headers"
                app.badcat.engine.SourceHttpResponse(200, url, body = "source")
            },
            sourceConnectRequest = { _, _, url ->
                calls += "source|GET|$url|{}"
                app.badcat.engine.SourceHttpResponse(200, url, body = "source")
            },
            sourceHttpRequestWithHeaderOverride = { _, _, url, headers ->
                calls += "override|GET|$url|$headers"
                app.badcat.engine.SourceHttpResponse(200, url, body = "override")
            },
        )
        val source = BookSource(
            id = "https://connect-header-map.example/",
            name = "Connect header map",
            baseUrl = "https://connect-header-map.example/",
            header = """{"Authorization":"source"}""",
        )
        val result = runtime.evaluate(
            source,
            "java.connect('/default').body() + '|' + java.connect('/null', null).body() + '|' + " +
                "java.connect('/empty', '{}').body() + '|' + java.connect('/explicit', '{\"X-Token\":\"only\"}').body()",
            mapOf("baseUrl" to source.baseUrl),
        )

        assertTrue("connect headerMapF behavior failed: $result", result is EngineResult.Success)
        assertEquals("source|source|override|override", (result as EngineResult.Success).value)
        assertEquals(
            listOf(
                "source|GET|/default|{}",
                "source|GET|/null|{}",
                "override|GET|/empty|{}",
                "override|GET|/explicit|{X-Token=only}",
            ),
            calls,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsCommonJsoupElementNavigationAndAttributes() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://element-navigation.example/",
            name = "Element navigation",
            baseUrl = "https://element-navigation.example/",
        )
        val html = "<ul><li class='chapter' id='one'><a href='/one'>One</a></li><li class='chapter' id='two'><a href='/two'>Two</a></li></ul>"
        val result = runtime.evaluate(
            source,
            "var items = java.getElements('li.chapter'); items.first().id() + '|' + items.last().selectFirst('a').absUrl('href') + '|' + items.get(0).hasClass('chapter') + '|' + items.get(1).children().get(0).tagName() + '|' + items.get(0).children().size() + '|' + items.first().next().id() + '|' + items.last().prev().id() + '|' + java.getElement('ul').select('li.chapter').first().parent().tagName() + '|' + java.getElement('ul').select('li.chapter').first().siblings().size()",
            mapOf("result" to html, "baseUrl" to source.baseUrl),
        )
        assertTrue("Jsoup element navigation failed: $result", result is EngineResult.Success)
        assertEquals("one|https://element-navigation.example/two|true|a|1|two|one|ul|1", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }
    @Test
    fun exposesTheConfiguredDeviceWebViewUserAgent() = runBlocking {
        val source = BookSource(
            id = "https://webview-ua.example/",
            name = "WebView UA",
            baseUrl = "https://webview-ua.example/",
        )
        val runtime = RhinoSourceScriptRuntime(webViewUserAgent = "Badcat-WebView-UA")
        val result = runtime.evaluate(source, "java.getWebViewUA()")
        assertEquals("Badcat-WebView-UA", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun allowsNormalSourceAjaxLatencyWithinTheBoundedScriptTimeout() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                Thread.sleep(1_800)
                "slow but successful response"
            },
        )
        val source = BookSource(
            id = "https://slow-ajax.example/",
            name = "Slow ajax",
            baseUrl = "https://slow-ajax.example/",
        )
        val result = runtime.evaluate(source, "java.ajax('/slow')", mapOf("baseUrl" to source.baseUrl))
        assertTrue("Normal source HTTP latency should not exceed the JS execution budget: $result", result is EngineResult.Success)
        assertEquals("slow but successful response", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun exposesLegadoResponseMessageHeadersAndSafeRawRequestMetadata() = runBlocking {
        val runtime = RhinoSourceScriptRuntime(
            sourceConnectRequest = { _, _, url ->
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 206,
                    finalUrl = "https://response.example/final",
                    headers = mapOf("X-Fixture" to listOf("one", "two")),
                    body = "partial",
                    statusMessage = "Partial Content",
                    requestMethod = "POST",
                    requestHeaders = mapOf("X-Request" to listOf("request-first", "request-value")),
                    protocol = "h2",
                    errorBody = "error-text",
                    errorBodyContentType = "text/plain",
                    bodyPresent = false,
                )
            },
        )
        val source = BookSource(
            id = "https://response.example/",
            name = "Response facade",
            baseUrl = "https://response.example/",
        )
        val result = runtime.evaluate(
            source,
            "var r = java.connect('/start'); r.message() + '|' + r.headers().values('X-Fixture').get(0) + '|' + r.headers().values('X-Fixture').get(1) + '|' + " +
                "r.raw().request().url() + '|' + r.raw().code() + '|' + r.raw().isSuccessful() + '|' + " +
                "r.raw().protocol() + '|' + r.raw().request().method() + '|' + " +
                "r.raw().request().header('X-Request') + '|' + r.raw().header('X-Fixture') + '|' + " +
                "(r.body() === null) + '|' + " +
                "r.errorBody().string() + '|' + r.errorBody().contentLength() + '|' + r.errorBody().contentType()",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado response metadata failed: $result", result is EngineResult.Success)
        assertEquals(
            "Partial Content|one|two|https://response.example/final|206|true|h2|POST|request-value|two|true|error-text|10|text/plain",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun ajaxAllUsesConcurrentRequestsAndPreservesInputOrder() = runBlocking {
        val active = AtomicInteger(0)
        val peak = AtomicInteger(0)
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequest = { _, _, _, url, _, _ ->
                val now = active.incrementAndGet()
                peak.updateAndGet { previous -> maxOf(previous, now) }
                try {
                    Thread.sleep(120)
                    app.badcat.engine.SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = url,
                        body = url,
                    )
                } finally {
                    active.decrementAndGet()
                }
            },
        )
        val source = BookSource(
            id = "https://ajax-all.example/",
            name = "Ajax all",
            baseUrl = "https://ajax-all.example/",
        )
        val result = runtime.evaluate(
            source,
            "java.ajaxAll(['/one','/two','/three','/four']).map(function(r) { return r.body(); }).join('|')",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado ajaxAll failed: $result", result is EngineResult.Success)
        assertEquals("https://ajax-all.example/one|https://ajax-all.example/two|https://ajax-all.example/three|https://ajax-all.example/four", (result as EngineResult.Success).value)
        assertTrue("ajaxAll should issue requests concurrently; peak=${peak.get()}", peak.get() in 2..4)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun nestedAjaxBatchRunsUrlAndBodyScriptsOnTheOwningRhinoThreadWhileTransportRemainsConcurrent() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax-batch-context.example/",
            name = "Nested ajax batch context",
            baseUrl = "https://nested-ajax-batch-context.example/",
        ).withPinnedRawJson()
        val active = AtomicInteger(0)
        val peak = AtomicInteger(0)
        val nestedThreadIds = CopyOnWriteArrayList<Long>()
        val nestedContexts = CopyOnWriteArrayList<Context?>()
        val lockRequests = AtomicInteger()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjaxHostCall = { requestedSource, sourceBase, baseUrl, raw, _, skipRateLimit, isTest, evaluateNested, executeTransport ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(true, skipRateLimit)
                assertEquals(false, isTest)
                val url = evaluateNested("result + '-url'", raw).toString().also {
                    nestedThreadIds += Thread.currentThread().id
                    nestedContexts += Context.getCurrentContext()
                }
                val response = executeTransport {
                    val now = active.incrementAndGet()
                    peak.updateAndGet { previous -> maxOf(previous, now) }
                    try {
                        Thread.sleep(120)
                        SourceHttpResponse(statusCode = 200, finalUrl = baseUrl + url, body = url)
                    } finally {
                        active.decrementAndGet()
                    }
                }
                val body = evaluateNested("result + '-body'", response.body).toString().also {
                    nestedThreadIds += Thread.currentThread().id
                    nestedContexts += Context.getCurrentContext()
                }
                response.copy(body = body)
            },
            onSourceEvaluationLockRequested = { requestedId ->
                assertEquals(source.id, requestedId)
                lockRequests.incrementAndGet()
            },
        )
        val result = runtime.evaluate(
            source,
            "java.ajaxAll(['/one','/two','/three','/four'], true).map(function(r) { return r.body(); }).join('|')",
        )

        assertTrue("Nested batch evaluation failed: $result", result is EngineResult.Success)
        assertEquals("/one-url-body|/two-url-body|/three-url-body|/four-url-body", (result as EngineResult.Success).value)
        assertEquals(8, nestedThreadIds.size)
        assertTrue("Transport callbacks should remain concurrent", nestedThreadIds.distinct().size > 1)
        assertTrue("Transport callbacks must not inherit the owner Rhino Context", nestedContexts.all { it == null })
        assertTrue("Batch transports should remain concurrent; peak=${peak.get()}", peak.get() >= 2)
        assertEquals("Nested batch must not reacquire the source Mutex", 1, lockRequests.get())
        runtime.clearSourceState(source.id)
    }

    @Test
    fun ajaxBatchHelpersAcceptMoreThanTwentyUrlsAndUsePinnedParallelism() = runBlocking {
        val source = BookSource(
            id = "https://ajax-batch-large.example/",
            name = "Ajax batch large",
            baseUrl = "https://ajax-batch-large.example/",
        )
        val active = AtomicInteger(0)
        val peak = AtomicInteger(0)
        val seenTimeouts = java.util.concurrent.ConcurrentLinkedQueue<Long>()
        val rateLimitAdmissions = AtomicInteger(0)
        fun response(url: String): SourceHttpResponse {
            val now = active.incrementAndGet()
            peak.updateAndGet { previous -> maxOf(previous, now) }
            try {
                Thread.sleep(100)
                return SourceHttpResponse(statusCode = 200, finalUrl = url, body = url)
            } finally {
                active.decrementAndGet()
            }
        }
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequest = { _, _, _, url, _, _ ->
                rateLimitAdmissions.incrementAndGet()
                response(url)
            },
            sourceHttpRequestSkipRateLimit = { _, _, _, url, _, _ -> response(url) },
            sourceHttpRequestWithTimeout = { _, _, _, url, _, _, timeout ->
                rateLimitAdmissions.incrementAndGet()
                seenTimeouts.add(timeout)
                response(url)
            },
            sourceHttpRequestWithTimeoutSkipRateLimit = { _, _, _, url, _, _, timeout ->
                seenTimeouts.add(timeout)
                response(url)
            },
        )
        val urlArray = (1..21).joinToString(",") { "'/item-$it'" }
        val all = runtime.evaluate(
            source,
            "java.ajaxAll([$urlArray]).map(function(r) { return r.body(); }).join('|')",
        )
        assertTrue("ajaxAll large batch failed: $all", all is EngineResult.Success)
        assertEquals(
            (1..21).joinToString("|") { "https://ajax-batch-large.example/item-$it" },
            (all as EngineResult.Success).value,
        )
        assertTrue("ajaxAll should use more than four workers; peak=${peak.get()}", peak.get() > 4)

        peak.set(0)
        val testAll = runtime.evaluate(
            source,
            "java.ajaxTestAll([$urlArray], 4321).map(function(r) { return r.body(); }).join('|')",
        )
        assertTrue("ajaxTestAll large batch failed: $testAll", testAll is EngineResult.Success)
        assertEquals(
            (1..21).joinToString("|") { "https://ajax-batch-large.example/item-$it" },
            (testAll as EngineResult.Success).value,
        )
        assertTrue("ajaxTestAll should use more than four workers; peak=${peak.get()}", peak.get() > 4)
        assertEquals(21, seenTimeouts.size)
        assertEquals(42, rateLimitAdmissions.get())
        assertTrue(seenTimeouts.all { it == 4321L })

        val bypassAll = runtime.evaluate(source, "java.ajaxAll([$urlArray], true).length")
        assertTrue("ajaxAll skipRateLimit failed: $bypassAll", bypassAll is EngineResult.Success)
        assertEquals("21", (bypassAll as EngineResult.Success).value)
        val bypassTestAll = runtime.evaluate(
            source,
            "java.ajaxTestAll([$urlArray], 4321, true).length",
        )
        assertTrue("ajaxTestAll skipRateLimit failed: $bypassTestAll", bypassTestAll is EngineResult.Success)
        assertEquals("21", (bypassTestAll as EngineResult.Success).value)
        assertEquals("skipRateLimit bypasses only source admission", 42, rateLimitAdmissions.get())
        assertEquals(42, seenTimeouts.size)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun supportsLegadoDigestAndHmacHelpersWithKnownVectors() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://digest-helpers.example/",
            name = "Digest helpers",
            baseUrl = "https://digest-helpers.example/",
        )
        val result = runtime.evaluate(
            source,
            "java.digestHex('abc','SHA-256') + '|' + java.digestBase64Str('abc','SHA-256') + '|' + java.HMacHex('The quick brown fox jumps over the lazy dog','HmacSHA256','key') + '|' + java.HMacBase64('The quick brown fox jumps over the lazy dog','HmacSHA256','key')",
        )
        assertTrue("Legado digest/HMAC helpers failed: $result", result is EngineResult.Success)
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad|" +
                "ungWv48Bz+pBQUDeXa4iI7ADYaOWF3qctBD/YfIAFa0=|" +
                "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8|" +
                "97yD9DBThCSxMpjmqm+xQ+9NWaFJRhdZl0edvC0aPNg=",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }


    @Test
    fun mapsLegadoCacheManagerAndMemoryCacheAcrossSourceScopes() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://cache-compat.example/",
            name = "Cache compatibility",
            baseUrl = "https://cache-compat.example/",
        )
        val first = runtime.evaluate(
            source,
            "cache.put('durable','persisted',60); cache.putMemory('volatile','memory'); " +
                "cache.get('durable') + '|' + cache.getFromMemory('volatile') + '|' + cache.get('volatile')",
        )
        assertTrue("Legado cache.put/get compatibility failed: $first", first is EngineResult.Success)
        assertEquals("persisted|memory|memory", (first as EngineResult.Success).value)

        runtime.clearSourceState(source.id)
        val otherSource = BookSource(
            id = "https://other-cache-compat.example/",
            name = "Other cache compatibility",
            baseUrl = "https://other-cache-compat.example/",
        )
        val second = runtime.evaluate(
            otherSource,
            "cache.get('durable') + '|' + cache.getFromMemory('volatile') + '|' + cache.get('volatile')",
        )
        assertTrue(second is EngineResult.Success)
        assertEquals("persisted|memory|memory", (second as EngineResult.Success).value)
        runtime.clearSourceState(otherSource.id)
    }


    @Test
    fun supportsLegadoPersistentFileCacheAcrossEvaluations() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://cache-file-compat.example/",
            name = "Cache file compatibility",
            baseUrl = "https://cache-file-compat.example/",
        )
        val first = runtime.evaluate(
            source,
            "cache.putFile('large-data','file-backed-content',60); cache.getFile('large-data')",
        )
        assertTrue("Legado cache.putFile/getFile failed: $first", first is EngineResult.Success)
        assertEquals("file-backed-content", (first as EngineResult.Success).value)

        val second = runtime.evaluate(source, "cache.getFile('large-data')")
        assertTrue(second is EngineResult.Success)
        assertEquals("file-backed-content", (second as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun resolvesRelativeUrlsThroughLegadoToUrlBaseOverload() = runBlocking {
        val source = BookSource(
            id = "https://to-url-overload.example/",
            name = "toURL base overload",
            baseUrl = "https://to-url-overload.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "var u = java.toURL('../chapter/2?x=1', 'https://reader.example/book/1'); " +
                "u.origin + '|' + u.host + '|' + u.pathname + '|' + u.searchParams.get('x')",
        )
        assertTrue("Legado java.toURL(url, baseUrl) failed: $result", result is EngineResult.Success)
        assertEquals(
            "https://reader.example|reader.example|/chapter/2|1",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }


    @Test
    fun supportsLegadoGetStringThreeArgumentContentAndUrlResolution() = runBlocking {
        val source = BookSource(
            id = "https://get-string-url.example/",
            name = "getString URL overload",
            baseUrl = "https://get-string-url.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.setRedirectUrl('https://get-string-url.example/book/1'); " +
                "java.getString('a@href', '<a href=\"../fragment\">Chapter</a>', true) + '|' + " +
                "java.getStringList('a@href', '<a href=\"../fragment\">Chapter</a>', true).get(0)",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado three-argument getString content/URL overload failed: $result", result is EngineResult.Success)
        assertEquals("https://get-string-url.example/fragment|https://get-string-url.example/fragment", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }




    @Test
    fun supportsSourceScopedLegadoTextDownloadReadAndDelete() = runBlocking {
        val store = InMemorySourceScriptFileCacheStore
        val source = BookSource(
            id = "https://download-file.example/",
            name = "Download file compatibility",
            baseUrl = "https://download-file.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceFileCacheStore = store,
            sourceConnectAnalyzeUrlBytesStream = { requestedSource, url, _, _, consumeBody ->
                assertEquals(source.id, requestedSource.id)
                assertEquals("/chapter.txt", url)
                java.io.ByteArrayInputStream("downloaded chapter text".toByteArray(Charsets.UTF_8)).use(consumeBody)
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://download-file.example/chapter.txt",
                        body = "",
                        bodyBytes = null,
                    ),
                )
            },
        )
        val result = runtime.evaluate(
            source,
            "var downloadedPath = java.downloadFile('/chapter.txt'); " +
                "var downloadedText = java.readTxtFile(downloadedPath); " +
                "var deleted = java.deleteFile(downloadedPath); " +
                "var deletedAgain = java.deleteFile(downloadedPath); " +
                "downloadedText + '|' + deleted + '|' + deletedAgain + '|' + java.readTxtFile(downloadedPath)",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Legado text download/read/delete failed: $result", result is EngineResult.Success)
        assertEquals("downloaded chapter text|true|false|", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun downloadFileUsesSharedExternalCacheRelativeFileStore() = runBlocking {
        val localStore = InMemorySourceScriptLocalFileStore()
        val source = BookSource(
            id = "https://injected-file-store.example/",
            name = "Injected file store",
            baseUrl = "https://injected-file-store.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceLocalFileStore = localStore,
            sourceConnectAnalyzeUrlBytesStream = { _, url, _, _, consumeBody ->
                assertEquals("/text.txt", url)
                java.io.ByteArrayInputStream("from injected store".toByteArray()).use(consumeBody)
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://injected-file-store.example/text.txt",
                        body = "",
                        bodyBytes = null,
                        analyzeUrlType = "png",
                    ),
                )
            },
        )
        val result = runtime.evaluate(
            source,
            "var p = java.downloadFile('/text.txt'); p.substring(p.lastIndexOf('.') + 1) + '|' + java.readTxtFile(p) + '|' + java.deleteFile(p) + '|' + (java.readFile(p) === null)",
            mapOf("baseUrl" to source.baseUrl),
        )
        assertTrue("Download should use the injected local file store: $result", result is EngineResult.Success)
        assertEquals("png|from injected store|true|true", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun getTxtInFolderReadsChildrenAndDeletesTemporaryDirectory() = runBlocking {
        val localStore = InMemorySourceScriptLocalFileStore()
        localStore.writeFile("/ArchiveTemp/book/a.txt", "first".toByteArray())
        localStore.writeFile("/ArchiveTemp/book/b.txt", "second".toByteArray())
        val source = BookSource(
            id = "https://folder-file-store.example/",
            name = "Folder file store",
            baseUrl = "https://folder-file-store.example/",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLocalFileStore = localStore)
        val result = runtime.evaluate(source, "java.getTxtInFolder('ArchiveTemp/book')")
        assertTrue("Folder read should succeed: $result", result is EngineResult.Success)
        assertEquals("first\nsecond", (result as EngineResult.Success).value)
        assertEquals(false, localStore.deleteFile("ArchiveTemp/book"))
        runtime.clearSourceState(source.id)
    }



    @Test
    fun rejectsPathsOutsideExternalCacheParent() = runBlocking {
        val source = BookSource(
            id = "https://download-path-safety.example/",
            name = "Download path safety",
            baseUrl = "https://download-path-safety.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val traversal = runtime.evaluate(source, "java.readTxtFile('../../../../private.txt')")
        val absolute = runtime.evaluate(source, "java.deleteFile('/../../../../private.txt')")
        assertTrue("Traversal path must be rejected", traversal is EngineResult.Failure)
        assertTrue("Absolute path must be rejected", absolute is EngineResult.Failure)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun pinnedRhinoClassShutterAllowsJavaPackagesAndBlocksSensitiveClasses() = runBlocking {
        val source = BookSource(
            id = "https://crypto-boundary.example/",
            name = "Crypto boundary",
            baseUrl = "https://crypto-boundary.example/",
        )
        val runtime = RhinoSourceScriptRuntime()

        val allowedJavaClasses = runtime.evaluate(
            source,
            """
                var importer = new JavaImporter();
                importer.importClass(Packages.java.util.ArrayList);
                importer.importPackage(Packages.java.io);
                with (importer) {
                    var list = new ArrayList();
                    list.add('allowed');
                    var stream = new ByteArrayInputStream(java.utf8Encode('x'));
                    list.get(0) + '|' + stream.read();
                }
            """.trimIndent(),
        )
        val blockedRuntime = runtime.evaluate(
            source,
            "Packages.java.lang.Runtime.getRuntime().availableProcessors()",
        )
        val blockedFile = runtime.evaluate(
            source,
            "new Packages.java.io.File('/')",
        )

        assertTrue("Pinned Java packages should remain available: $allowedJavaClasses", allowedJavaClasses is EngineResult.Success)
        assertEquals("allowed|120", (allowedJavaClasses as EngineResult.Success).value)
        assertTrue("Pinned RhinoClassShutter must block Runtime", blockedRuntime is EngineResult.Failure)
        assertTrue("Pinned RhinoClassShutter must block java.io.File", blockedFile is EngineResult.Failure)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun nativeJavaImporterRejectsInvalidAesKeyAndIvLengths() = runBlocking {
        val source = BookSource(
            id = "https://aes-boundary.example/",
            name = "AES boundary",
            baseUrl = "https://aes-boundary.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val invalidKey = runtime.evaluate(
            source,
            """
                var importer = new JavaImporter();
                importer.importPackage(Packages.javax.crypto.spec, Packages.javax.crypto);
                with (importer) {
                    var key = new SecretKeySpec(java.utf8Encode('short'), 'AES');
                    var iv = new IvParameterSpec(java.utf8Encode('0123456789abcdef'));
                    var cipher = Cipher.getInstance('AES/CBC/PKCS5Padding');
                    cipher.init(2, key, iv);
                    cipher.doFinal(java.utf8Encode('data'));
                }
            """.trimIndent(),
        )
        val invalidIv = runtime.evaluate(
            source,
            """
                var importer = new JavaImporter();
                importer.importPackage(Packages.javax.crypto.spec, Packages.javax.crypto);
                with (importer) {
                    var key = new SecretKeySpec(java.utf8Encode('0123456789abcdef'), 'AES');
                    var iv = new IvParameterSpec(java.utf8Encode('12345678'));
                    var cipher = Cipher.getInstance('AES/CBC/PKCS5Padding');
                    cipher.init(2, key, iv);
                    cipher.doFinal(java.utf8Encode('data'));
                }
            """.trimIndent(),
        )

        assertTrue("AES keys outside 128/192/256 bits must be rejected", invalidKey is EngineResult.Failure)
        assertTrue("AES-CBC IVs other than 16 bytes must be rejected", invalidIv is EngineResult.Failure)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun nativeJavaImporterDecryptsKnownAesCbcPkcs5PaddingVector() = runBlocking {
        val source = BookSource(
            id = "https://aes-known-vector.example/",
            name = "AES known vector",
            baseUrl = "https://aes-known-vector.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var importer = new JavaImporter();
                importer.importPackage(Packages.javax.crypto.spec, Packages.javax.crypto);
                with (importer) {
                    var key = new SecretKeySpec(java.utf8Encode('0123456789abcdef'), 'AES');
                    var iv = new IvParameterSpec(java.utf8Encode('abcdef9876543210'));
                    var cipher = Cipher.getInstance('AES/CBC/PKCS5Padding');
                    cipher.init(Cipher.DECRYPT_MODE, key, iv);
                    new Packages.java.lang.String(cipher.doFinal(java.base64DecodeBytes('22Al9WL3X2jrWxylxjjTcw==')), 'UTF-8').toString();
                }
            """.trimIndent(),
        )

        assertTrue("AES-CBC known-vector decryption failed: $result", result is EngineResult.Success)
        assertEquals("badcat AES test", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun supportsRegexLiteralsUsedByImportedComicAndKuwoSearchSources() = runBlocking {
        val source = BookSource(
            id = "https://imported-regex-fixtures.example/",
            name = "Imported regex fixtures",
            baseUrl = "https://imported-regex-fixtures.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var mkzhanCover = 'https://img.example/cover.jpg?size=large'
                    .replace(/\.(jpg|JPG).*/g, '.$1!cover-400');
                var kuwoStatus = '30 50'
                    .replace(/30/, '连载')
                    .replace(/50/, '完结');
                var qqPayload = "data: 'payload-123'"
                    .match(/data:\s*'(.*?)'/)[1];
                var kanmanKind = 'action|fantasy'
                    .replace(/[a-zA-Z]|\|/g, '');
                var legacyPattern = '[M comic title}'
                    .match(/\[M.*?}/)[0];
                [mkzhanCover, kuwoStatus, qqPayload, kanmanKind, legacyPattern].join('|');
            """.trimIndent(),
        )

        assertTrue("Imported source regex literals must execute in Rhino: $result", result is EngineResult.Success)
        assertEquals(
            "https://img.example/cover.jpg!cover-400|连载 完结|payload-123||[M comic title}",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }


    @Test
    fun parsesLegadoTocScriptObjectArrayAndAjaxIntoChapters() = runBlocking {
        val bookUrl = "https://www.bixiange.top/trxs/19494"
        val source = BookSource(
            id = "https://www.bixiange.top/",
            name = "笔仙阁",
            baseUrl = "https://www.bixiange.top/",
            ruleTocJson = """{
                "chapterList":"@js:
                    var root = String(baseUrl).replace(/\\/$/, '');
                    var firstPage = String(java.ajax(root + '/index/1.html'));
                    var totalMatch = firstPage.match(/(?:^|[^0-9])1\\/(\\d+)(?:<|[^0-9])/);
                    var total = totalMatch ? Number(totalMatch[1]) : 0;
                    var chapters = [];
                    for (var i = 1; i <= total; i++) {
                      chapters.push({ title: '第' + i + '节', url: root + '/index/' + i + '.html' });
                    }
                    chapters;",
                "chapterName":"title",
                "chapterUrl":"url"
            }""",
        )
        var requestedAjaxUrl = ""
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { requestedSource, baseUrl, raw ->
                assertEquals(source.id, requestedSource.id)
                assertEquals(bookUrl, baseUrl)
                requestedAjaxUrl = raw
                "<div>1/2</div>"
            },
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = bookUrl,
            body = "<html><body>Book detail</body></html>",
        )

        val parsed = CssTocParser().parseWithScripts(source, response, bookUrl, runtime)
        assertTrue("Bixiange JavaScript TOC must parse: $parsed", parsed is EngineResult.Success)
        val page = (parsed as EngineResult.Success).value

        assertEquals("$bookUrl/index/1.html", requestedAjaxUrl)
        assertEquals(listOf("第1节", "第2节"), page.chapters.map { it.title })
        assertEquals(
            listOf("$bookUrl/index/1.html", "$bookUrl/index/2.html"),
            page.chapters.map { it.url },
        )
        runtime.clearSourceState(source.id)
    }



    @Test
    fun supportsJavaScriptRegexWithUnescapedClosingBracesUsedByTemplates() = runBlocking {
        val source = BookSource(
            id = "https://regex-braces.example/",
            name = "Regex brace compatibility",
            baseUrl = "https://regex-braces.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """'a}}'.match(/\.*?}}/)[0];""",
        )

        assertTrue("ECMAScript regex with literal closing braces failed: $result", result is EngineResult.Success)
        assertEquals("}}", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxSupportsSearchFormRegexCaptureUsedByImportedSources() = runBlocking {
        val source = BookSource(
            id = "https://regex-search.example/",
            name = "Search regex compatibility",
            baseUrl = "https://regex-search.example/",
        )
        val requested = AtomicInteger()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, url ->
                requested.incrementAndGet()
                assertEquals("https://regex-search.example/search?q=%E5%89%91%E6%9D%A5", url)
                """<form id="search" action="/search.php"><input name="q"></form>"""
            },
        )

        val result = runtime.evaluate(
            source,
            """
                var url = 'https://regex-search.example/search?q=%E5%89%91%E6%9D%A5';
                java.ajax(url).match(/search.*action="(.+?)"/)[1];
            """.trimIndent(),
        )

        assertTrue("java.ajax + String.match failed: $result", result is EngineResult.Success)
        assertEquals("/search.php", (result as EngineResult.Success).value)
        assertEquals(1, requested.get())
        runtime.clearSourceState(source.id)
    }


    @Test
    fun formatJsUsesBoundedMutableChapterProjectionAndLegadoIndexBindings() = runBlocking {
        val source = BookSource(
            id = "https://format-toc.example/",
            name = "TOC format fixture",
            baseUrl = "https://format-toc.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val chapter = BookChapter(
            index = 4,
            title = "Chapter",
            url = "https://format-toc.example/chapter/4",
            isVip = true,
            tag = "updated",
        )

        val result = runtime.formatTocChapter(
            source = source,
            formatJs = "chapter.title = title + ':' + index + ':' + gInt + ':' + chapter.isVip;",
            chapter = chapter,
            index = 1,
        )

        assertTrue("formatJs chapter bridge failed: $result", result is EngineResult.Success)
        val formatted = (result as EngineResult.Success).value
        assertEquals("Chapter:1:0:true", formatted.title)
        assertEquals(chapter.url, formatted.url)
        assertEquals(chapter.tag, formatted.tag)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun formatJsRoundTripsMutableChapterProjectionFields() = runBlocking {
        val source = BookSource(
            id = "https://format-projection.example/",
            name = "TOC format projection fixture",
            baseUrl = "https://format-projection.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val chapter = BookChapter(
            index = 2,
            title = "Chapter",
            url = "https://format-projection.example/2",
            isVip = true,
            isPay = true,
            tag = "updated",
        )

        val result = runtime.formatTocChapter(
            source = source,
            formatJs = "chapter.isVip = false; chapter.wordCount = '1234'; undefined;",
            chapter = chapter,
            index = 3,
        )

        assertTrue("formatJs chapter mutation failed: $result", result is EngineResult.Success)
        val formatted = (result as EngineResult.Success).value
        assertEquals("Chapter", formatted.title)
        assertEquals(2, formatted.index)
        assertEquals(chapter.url, formatted.url)
        assertEquals(false, formatted.isVip)
        assertEquals(true, formatted.isPay)
        assertEquals("updated", formatted.tag)
        assertEquals("1234", formatted.wordCount)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun formatJsReturnValueReplacesTitleWhenScriptDoesNotMutateChapter() = runBlocking {
        val source = BookSource(
            id = "https://format-return.example/",
            name = "TOC format return fixture",
            baseUrl = "https://format-return.example/",
        )
        val runtime = RhinoSourceScriptRuntime()

        val result = runtime.formatTocChapter(
            source = source,
            formatJs = "title.toUpperCase()",
            chapter = BookChapter(0, "Chapter", "https://format-return.example/1"),
            index = 1,
        )

        assertTrue(result is EngineResult.Success)
        assertEquals("CHAPTER", (result as EngineResult.Success).value.title)
        runtime.clearSourceState(source.id)
    }

}


@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BadcatSourceHttpGatewayFactoryAjaxTest {
    @Before
    fun resetSharedJsScopeRegistryBeforeEachTest() {
        val context = RuntimeEnvironment.getApplication()
        android.provider.Settings.System.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
            "0123456789abcdef",
        )
        AppConst.install(context)
        AppConfig.install(context)
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeManagerRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
    }

    @After
    fun resetSharedJsScopeRegistryAfterEachTest() {
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeManagerRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
    }
    @org.junit.Test
    fun javaAjaxUsesTheSameBoundedSourceHttpTransport() = kotlinx.coroutines.runBlocking {
        val requests = mutableListOf<app.badcat.engine.SourceHttpRequest>()
        val client = object : app.badcat.engine.SourceRequestClient {
            override suspend fun execute(
                request: app.badcat.engine.SourceHttpRequest,
            ): app.badcat.engine.EngineResult<app.badcat.engine.SourceHttpResponse> {
                requests += request
                val body = if (request.url.endsWith("/toc")) "toc body" else "result body"
                return app.badcat.engine.EngineResult.Success(
                    app.badcat.engine.SourceHttpResponse(200, request.url, body = body),
                )
            }
        }
        val source = app.badcat.engine.BookSource(
            id = "https://reader.example/source.json",
            name = "Ajax transport fixture",
            baseUrl = "https://reader.example/",
        )
        val gateway = BadcatSourceHttpGatewayFactory(client).create()

        val result = gateway.execute(
            source,
            "@js:java.ajax('/toc'); 'https://reader.example/result'",
        )

        val response = (result as app.badcat.engine.EngineResult.Success).value
        assertEquals("result body", response.body)
        assertEquals(
            listOf("https://reader.example/toc", "https://reader.example/result"),
            requests.map { it.url },
        )
    }

    @org.junit.Test
    fun javaAjaxHonorsStaticPostRequestOptions() = kotlinx.coroutines.runBlocking {
        val requests = mutableListOf<app.badcat.engine.SourceHttpRequest>()
        val client = object : app.badcat.engine.SourceRequestClient {
            override suspend fun execute(
                request: app.badcat.engine.SourceHttpRequest,
            ): app.badcat.engine.EngineResult<app.badcat.engine.SourceHttpResponse> {
                requests += request
                return app.badcat.engine.EngineResult.Success(
                    app.badcat.engine.SourceHttpResponse(200, request.url, body = "ok"),
                )
            }
        }
        val source = app.badcat.engine.BookSource(
            id = "https://reader.example/source.json",
            name = "Ajax POST fixture",
            baseUrl = "https://reader.example/",
        )
        val gateway = BadcatSourceHttpGatewayFactory(client).create()

        val result = gateway.execute(
            source,
            """@js:java.ajax('/lookup,{"method":"POST","body":"q=cat","retry":0}'); 'https://reader.example/result'""",
        )

        assertTrue(result is app.badcat.engine.EngineResult.Success)
        assertEquals("POST", requests.first().method)
        assertEquals("q=cat", requests.first().body)
        assertEquals("https://reader.example/lookup", requests.first().url)
    }
    @Test
    fun javaAjaxAllFirstFailureCancelsOtherInFlightRequests() = runBlocking {
        val source = BookSource(
            id = "https://rhino-ajax-all-failure.example/",
            name = "Rhino ajaxAll failure fixture",
            baseUrl = "https://rhino-ajax-all-failure.example/",
        )
        val slowStarted = CompletableDeferred<Unit>()
        val slowCancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, url, _ ->
                if (url.endsWith("/fail")) {
                    withTimeout(2_000) { slowStarted.await() }
                    throw IllegalStateException("fixture request failure")
                }
                slowStarted.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    slowCancelled.complete(Unit)
                }
            },
        )

        val result = runtime.evaluate(source, "java.ajaxAll(['/slow', '/fail']).length")

        assertTrue("ajaxAll should return the first request failure: $result", result is EngineResult.Failure)
        withTimeout(2_000) { slowCancelled.await() }
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest() = runBlocking {
        val source = BookSource(
            id = "https://rhino-ajax-all-timeout.example/",
            name = "Rhino ajaxAll timeout fixture",
            baseUrl = "https://rhino-ajax-all-timeout.example/",
        )
        val startedCount = AtomicInteger(0)
        val cancelledCount = AtomicInteger(0)
        val allStarted = CompletableDeferred<Unit>()
        val allCancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, _, _ ->
                if (startedCount.incrementAndGet() == 2) allStarted.complete(Unit)
                try {
                    withTimeout(1_000) { awaitCancellation() }
                } finally {
                    if (cancelledCount.incrementAndGet() == 2) allCancelled.complete(Unit)
                }
            },
        )

        val result = runtime.evaluate(source, "java.ajaxAll(['/one', '/two']).length")

        assertTrue(result is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        withTimeout(2_000) { allStarted.await() }
        withTimeout(2_000) { allCancelled.await() }
        runtime.clearSourceState(source.id)
    }

    @Test
    fun javaAjaxAllParentCancellationCancelsEveryInFlightHttpRequest() = runBlocking {
        val source = BookSource(
            id = "https://rhino-ajax-all-parent-cancel.example/",
            name = "Rhino ajaxAll parent cancellation fixture",
            baseUrl = "https://rhino-ajax-all-parent-cancel.example/",
        )
        val startedCount = AtomicInteger(0)
        val cancelledCount = AtomicInteger(0)
        val allStarted = CompletableDeferred<Unit>()
        val allCancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceGet = { _, _, _, _ ->
                if (startedCount.incrementAndGet() == 2) allStarted.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    if (cancelledCount.incrementAndGet() == 2) allCancelled.complete(Unit)
                }
            },
        )

        val evaluation = async {
            runtime.evaluate(source, "java.ajaxAll(['/one', '/two']).length")
        }
        withTimeout(2_000) { allStarted.await() }
        evaluation.cancel()
        evaluation.join()
        withTimeout(2_000) { allCancelled.await() }
        runtime.clearSourceState(source.id)
    }

    @Test
    fun explicitRhinoAjaxCallTimeoutCancelsItsInFlightHttpRequest() = runBlocking {
        val source = BookSource(
            id = "https://rhino-timeout.example/",
            name = "Rhino explicit call-timeout fixture",
            baseUrl = "https://rhino-timeout.example/",
        )
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val runtime = RhinoSourceScriptRuntime(
            sourceAjax = { _, _, _ ->
                error("Explicit callTimeout must use the timeout-aware transport")
            },
            sourceAjaxWithTimeout = { _, _, _, callTimeoutMillis ->
                started.complete(Unit)
                try {
                    withTimeout(callTimeoutMillis) { awaitCancellation() }
                } finally {
                    cancelled.complete(Unit)
                }
            },
        )

        val result = runtime.evaluate(source, "java.ajax('/slow', 1_000)")

        assertTrue("Expected timeout failure, got $result", result is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        withTimeout(2_000) { started.await() }
        withTimeout(2_000) { cancelled.await() }
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun sourceLoginInfoAndVariableHelpersExposePinnedReturnValues() = runBlocking {
        val sessions = InMemorySourceLoginSessionStore
        val source = BookSource(
            id = "https://login-api-parity.example/",
            name = "Login API parity",
            baseUrl = "https://login-api-parity.example/",
            rawJson = """{"bookSourceUrl":"https://login-api-parity.example/","bookSourceName":"Login API parity"}""",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = sessions)
        val result = runtime.evaluate(
            source,
            """
                var saved = source.putLoginInfo('raw login info');
                var setResult = source.setVariable('one');
                var putResult = source.putVariable('two');
                (saved === true) + '|' + (String(source.getLoginInfo()) === 'raw login info') + '|' +
                    (setResult === undefined) + '|' + (putResult === undefined) + '|' + source.getVariable()
            """.trimIndent(),
        )
        assertTrue("Login API parity failed: $result", result is EngineResult.Success)
        assertEquals("true|true|true|true|two", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun baseSourcePublicHeaderAndLoginUiV2MethodsUseActiveRhinoScope() = runBlocking {
        val source = BookSource(
            id = "https://source-header-api.example/source.json",
            name = "Header API fixture",
            baseUrl = "https://source-header-api.example/",
            header = "<js>JSON.stringify({'X-Source': baseUrl})</js>",
            loginUrl = "<js>function loginUi(state){return {title:state.title};} function loginAction(action,state,form){return {action:action,user:form.user};}</js>",
            rawJson = """{"bookSourceUrl":"https://source-header-api.example/source.json","bookSourceName":"Header API fixture","header":"<js>JSON.stringify({'X-Source': baseUrl})</js>","loginUrl":"<js>function loginUi(state){return {title:state.title};} function loginAction(action,state,form){return {action:action,user:form.user};}</js>"}""",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceLoginSessionStore = InMemorySourceLoginSessionStore,
            webViewUserAgent = "FixtureUA",
        )
        val result = runtime.evaluate(
            source,
            """
                source.putLoginHeader('{"X-Login":"saved"}');
                var withLogin = source.getHeaderMap(true);
                var withoutLogin = source.getHeaderMap(false);
                var ui = source.evalLoginUiV2('{"title":"hello"}');
                var action = source.evalLoginActionV2('submit','{"title":"hello"}','{"user":"alice"}');
                var evaluated = source.evalJS('JSON.stringify({ok:true})');
                var sourceEvalBaseUrl = source.evalJS('baseUrl');
                [
                    source.getTag(),
                    source.getSource().getTag(),
                    source.base64Decode(source.base64Encode('source-helper')),
                    java.getSource() === source,
                    source.getSource() === source,
                    withLogin.get('X-Source'),
                    withLogin.get('User-Agent'),
                    withLogin.get('X-Login'),
                    withoutLogin.get('X-Login') === null,
                    ui,
                    action,
                    evaluated,
                    sourceEvalBaseUrl
                ].join('|')
            """.trimIndent(),
        )
        assertTrue("BaseSource public helper parity failed: $result", result is EngineResult.Success)
        assertEquals(
            "Header API fixture|Header API fixture|source-helper|true|true|https://source-header-api.example/source.json|FixtureUA|saved|true|{\"title\":\"hello\"}|{\"action\":\"submit\",\"user\":\"alice\"}|{\"ok\":true}|https://source-header-api.example/source.json",
            (result as EngineResult.Success).value,
        )
        val headerScriptBaseUrl = runtime.evaluateSourceHeaderScript(source, "baseUrl")
        assertTrue("BaseSource header evaluator failed: $headerScriptBaseUrl", headerScriptBaseUrl is EngineResult.Success)
        assertEquals(source.id, (headerScriptBaseUrl as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun legacyLoginUiDefaultsUseUnifiedBaseSourceJavaBindings() = runBlocking {
        val source = BookSource(
            id = "https://login-scope-identity.example/",
            name = "Login scope identity",
            baseUrl = "https://login-scope-identity.example/",
            loginUrl = "<js>function login() {}</js>",
            loginUi = "<js>JSON.stringify([{name:'bridgeIdentity',default:String(java === source && source === sourceApi)}])</js>",
            rawJson = """{"bookSourceUrl":"https://login-scope-identity.example/","bookSourceName":"Login scope identity","loginUrl":"<js>function login() {}</js>","loginUi":"<js>JSON.stringify([{name:'bridgeIdentity',default:String(java === source && source === sourceApi)}])</js>"}""",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = InMemorySourceLoginSessionStore)

        val result = runtime.evaluate(source, "source.getLoginInfoMap().get('bridgeIdentity')")

        assertTrue("Legacy login UI scope lost the unified BaseSource bridge: $result", result is EngineResult.Success)
        assertEquals("true", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun retainedSourceBridgeUsesCurrentInvocationHostCallbacks() = runBlocking {
        var firstHostRefreshes = 0
        var secondHostRefreshes = 0
        val firstHost = object : RhinoSourceHostCapabilities {
            override fun refreshExplore() { firstHostRefreshes++ }
        }
        val secondHost = object : RhinoSourceHostCapabilities {
            override fun refreshExplore() { secondHostRefreshes++ }
        }
        var activeHost: RhinoSourceHostCapabilities = firstHost
        val runtime = RhinoSourceScriptRuntime(
            sourceHostCapabilitiesProvider = { activeHost },
        )
        val source = BookSource(
            id = "https://source-callback-generation.example/",
            name = "Source callback generation",
            baseUrl = "https://source-callback-generation.example/",
            header = "<js>JSON.stringify({'X-Invocation':'first'})</js>",
        )

        val first = runtime.evaluate(
            source,
            "java.refreshExplore(); java.getHeaderMap(false).get('X-Invocation')",
        )
        assertTrue("Initial source callback invocation failed: $first", first is EngineResult.Success)

        activeHost = secondHost
        val second = runtime.evaluate(
            source.copy(
                name = "Updated source callback generation",
                header = "<js>JSON.stringify({'X-Invocation':'second'})</js>",
            ),
            "java.refreshExplore(); java.getHeaderMap(false).get('X-Invocation')",
        )

        assertTrue("Updated source callback invocation failed: $second", second is EngineResult.Success)
        assertEquals("first", (first as EngineResult.Success).value)
        assertEquals("second", (second as EngineResult.Success).value)
        assertEquals("The first host callback must not be retained", 1, firstHostRefreshes)
        assertEquals("The second invocation must use its current host", 1, secondHostRefreshes)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun baseSourceNormalizesJavaMapResultsAsJsonAcrossHeaderAndLoginUi() = runBlocking {
        val source = BookSource(
            id = "https://java-map-normalization.example/",
            name = "Java map normalization",
            baseUrl = "https://java-map-normalization.example/",
            header = "<js>source.getLoginHeaderMap()</js>",
            loginUrl = "<js>function loginUi(state){return source.getLoginHeaderMap();} function loginAction(action,state,form){return source.getLoginHeaderMap();}</js>",
            rawJson = """{"bookSourceUrl":"https://java-map-normalization.example/","bookSourceName":"Java map normalization","header":"<js>source.getLoginHeaderMap()</js>","loginUrl":"<js>function loginUi(state){return source.getLoginHeaderMap();} function loginAction(action,state,form){return source.getLoginHeaderMap();}</js>"}""",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = InMemorySourceLoginSessionStore)

        val result = runtime.evaluate(
            source,
            """
                source.putLoginHeader('{"X-Java-Map":"preserved","X-Null":null}');
                source.putLoginInfo('{"X-Info":"preserved","X-Null":null}');
                var loginHeaders = source.getLoginHeaderMap();
                var headers = source.getHeaderMap(true);
                var info = source.getLoginInfoMap();
                var ui = source.evalLoginUiV2('{}');
                var action = source.evalLoginActionV2('submit','{}','{}');
                [headers.get('X-Java-Map'), loginHeaders.containsKey('X-Null'), headers.containsKey('X-Null'), info.containsKey('X-Null'), info.get('X-Null') === null, ui.indexOf('X-Java-Map') >= 0, action.indexOf('X-Java-Map') >= 0].join('|')
            """.trimIndent(),
        )

        assertTrue("Java Map return values must use upstream Gson normalization: $result", result is EngineResult.Success)
        assertEquals(
            "preserved|true|true|true|true|true|true",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun cacheContentOutsideBatchUsesPinnedNoStackTraceException() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "cache-content-no-batch",
            store = InMemorySourceScriptKeyValueStore,
        )

        val failure = runCatching { bridge.cacheContent("chapter-url", "chapter-body") }.exceptionOrNull()

        assertTrue(failure is io.legado.app.exception.NoStackTraceException)
        assertEquals("java.cacheContent 只能在批量正文规则中调用", failure?.message)
    }
    @Test
    fun dynamicBaseSourceHeaderFailuresAreLoggedAndDoNotAbortConnect() = runBlocking {
        val source = BookSource(
            id = "https://header-error-log.example/",
            name = "Header error log",
            baseUrl = "https://header-error-log.example/",
            header = "<js>throw new Error('header boom')</js>",
            rawJson = """{"bookSourceUrl":"https://header-error-log.example/","bookSourceName":"Header error log","header":"<js>throw new Error('header boom')</js>"}""",
        )
        val logs = mutableListOf<String>()
        val host = object : RhinoSourceHostCapabilities {
            override fun log(message: String) { logs += message }
        }
        val runtime = RhinoSourceScriptRuntime(
            sourceHostCapabilities = host,
            sourceConnectAnalyzeUrl = { _, url, evaluator, _, _ ->
                assertTrue(evaluator.evaluateSourceHeaders(source) is EngineResult.Success)
                EngineResult.Success(SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "ok",
                    statusMessage = "OK",
                ))
            },
        )

        val result = runtime.evaluate(source, "java.connect('/probe'); 'continued'")

        assertTrue("Connect should continue after a logged header-rule failure: $result", result is EngineResult.Success)
        assertEquals("continued", (result as EngineResult.Success).value)
        assertTrue(logs.any { it.contains("执行请求头规则出错") && it.contains("header boom") })
        runtime.clearSourceState(source.id)
    }
    @Test
    fun legacyLoginInfoDefaultsPreserveLoginUiRowOrder() = runBlocking {
        val source = BookSource(
            id = "https://login-ui-row-order.example/",
            name = "Login UI row order",
            baseUrl = "https://login-ui-row-order.example/",
            loginUi = """[{"name":"zeta","type":"text","default":"Z"},{"name":"alpha","type":"text","default":"A"}]""",
            rawJson = """{"bookSourceUrl":"https://login-ui-row-order.example/","bookSourceName":"Login UI row order","loginUi":"[{\"name\":\"zeta\",\"type\":\"text\",\"default\":\"Z\"},{\"name\":\"alpha\",\"type\":\"text\",\"default\":\"A\"}]"}""",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = InMemorySourceLoginSessionStore)

        val result = runtime.evaluate(source, "String(source.getLoginInfoMap().keySet())")

        assertTrue("Legacy Login UI defaults failed: $result", result is EngineResult.Success)
        assertEquals("[zeta, alpha]", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }
    @Test
    fun refreshJSLibInvalidatesOnlyScriptScopesAndPreservesSourceData() = runBlocking {
        val source = BookSource(
            id = "https://refresh-jslib.example/",
            name = "Refresh jsLib",
            baseUrl = "https://refresh-jslib.example/",
            mainJs = "source.put('mainRuns', String(Number(source.get('mainRuns') || '0') + 1))",
            rawJson = """{"bookSourceUrl":"https://refresh-jslib.example/","bookSourceName":"Refresh jsLib","mainJs":"source.put('mainRuns', String(Number(source.get('mainRuns') || '0') + 1))"}""",
        )
        val sessions = InMemorySourceLoginSessionStore
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = sessions)
        val first = runtime.evaluate(
            source,
            """
                source.putLoginInfo('{"login":"raw-login"}');
                source.put('persist', 'yes');
                java.getSource().refreshJSLib();
                source.get('mainRuns')
            """.trimIndent(),
        )
        assertTrue("Initial refresh fixture failed: $first", first is EngineResult.Success)
        assertEquals("1", (first as EngineResult.Success).value)

        val second = runtime.evaluate(
            source,
            "source.get('mainRuns') + '|' + source.getLoginInfo() + '|' + source.get('persist')",
        )
        assertTrue("Post-refresh evaluation failed: $second", second is EngineResult.Success)
        assertEquals("""2|{"login":"raw-login"}|yes""", (second as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun remoteJsLibMapLoadsCachesAndRefreshJSLibRemovesRemoteFiles() = runBlocking {
        val sourceId = "https://remote-jslib.example/"
        val source = BookSource(
            id = sourceId,
            name = "Remote jsLib",
            baseUrl = sourceId,
            jsLib = """{"common":"https://cdn.example/common.js"}""",
            rawJson = """{"bookSourceUrl":"https://remote-jslib.example/","bookSourceName":"Remote jsLib","jsLib":"{\"common\":\"https://cdn.example/common.js\"}"}""",
        )
        val cacheManagerStore = TestSourceScriptFileCacheStore()
        val sharedJsStore = TestSourceScriptFileCacheStore()
        var downloads = 0
        val runtime = RhinoSourceScriptRuntime(
            sourceFileCacheStore = cacheManagerStore,
            remoteJsLibFileCacheStore = sharedJsStore,
            remoteJsLibFetcher = { _ ->
                downloads++
                "var remoteSharedValue = 'ready';"
            },
        )

        val first = runtime.evaluate(source, "remoteSharedValue")
        assertTrue("Remote jsLib first evaluation failed: $first", first is EngineResult.Success)
        assertEquals("ready", (first as EngineResult.Success).value)
        val second = runtime.evaluate(source, "remoteSharedValue")
        assertTrue("Remote jsLib cache evaluation failed: $second", second is EngineResult.Success)
        assertEquals("ready", (second as EngineResult.Success).value)
        assertEquals(1, downloads)
        assertNull(cacheManagerStore.get(REMOTE_JS_LIB_CACHE_NAMESPACE, remoteJsLibCacheKey("https://cdn.example/common.js")))
        assertEquals(
            "var remoteSharedValue = 'ready';",
            sharedJsStore.get(REMOTE_JS_LIB_CACHE_NAMESPACE, remoteJsLibCacheKey("https://cdn.example/common.js")),
        )

        val refresh = runtime.evaluate(source, "source.refreshJSLib(); 'refreshed'")
        assertTrue("Remote jsLib refresh failed: $refresh", refresh is EngineResult.Success)
        assertNull(
            sharedJsStore.get(REMOTE_JS_LIB_CACHE_NAMESPACE, remoteJsLibCacheKey("https://cdn.example/common.js")),
        )
        val third = runtime.evaluate(source, "remoteSharedValue")
        assertTrue("Remote jsLib reload failed: $third", third is EngineResult.Success)
        assertEquals("ready", (third as EngineResult.Success).value)
        assertEquals(2, downloads)

        runtime.clearSourceState(sourceId)
        cacheManagerStore.clearSource(REMOTE_JS_LIB_CACHE_NAMESPACE)
        sharedJsStore.clearSource(REMOTE_JS_LIB_CACHE_NAMESPACE)
    }

    
    @Test
    fun javaImporterByteHelpersDoNotApplyANonUpstreamTwoMiBLimit() = runBlocking {
        val source = BookSource(
            id = "https://source-large-crypto.example/",
            name = "Large crypto compatibility",
            baseUrl = "https://source-large-crypto.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val payload = "x".repeat(2 * 1024 * 1024 + 1)
        val result = runtime.evaluate(
            source,
            """
                var bytes = java.utf8Encode(payload);
                var copied = java.copyByteRange(bytes, 0, 2097153);
                var key = java.utf8Encode('0123456789abcdef');
                var iv = java.utf8Encode('0123456789abcdef');
                var encrypted = java.aesCrypt(copied, key, iv, 1);
                java.copyByteRange(encrypted, 0, 2097168);
                var encryptedExact = true;
                try {
                    java.copyByteRange(encrypted, 0, 2097169);
                    encryptedExact = false;
                } catch (ignored) {}
                [String(java.utf8Decode(bytes)).length, String(java.utf8Decode(copied)).length, encryptedExact].join('|')
            """.trimIndent(),
            mapOf("payload" to payload),
        )
        assertTrue("Large Java byte-helper input was rejected: $result", result is EngineResult.Success)
        assertEquals(
            "2097153|2097153|true",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun baseSourcePutAndGetUseTheSameUnboundedSourceKeyNamespace() = runBlocking {
        val source = BookSource(
            id = "https://source-put-get.example/",
            name = "Source put/get",
            baseUrl = "https://source-put-get.example/",
            rawJson = """{"bookSourceUrl":"https://source-put-get.example/","bookSourceName":"Source put/get"}""",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var key = 'k'.repeat(257);
                var value = 'v'.repeat(16 * 1024 + 1);
                var written = java.put(key, value);
                [key.length, String(written).length, String(java.get(key)).length].join('|')
            """.trimIndent(),
        )
        assertTrue("BaseSource put/get did not round-trip: $result", result is EngineResult.Success)
        assertEquals("257|16385|16385", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun sourceConcurrencyHelpersExposeSingleFlightLockAndTick() = runBlocking {
        val source = BookSource(
            id = "https://source-lock.example/",
            name = "Source lock",
            baseUrl = "https://source-lock.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var count = 0;
                java.singleFlight('one', function(){ count++; });
                java.lock('two', function(){ count++; });
                var first = java.tick('counter');
                var second = java.tick('counter');
                [count, first, second].join('|')
            """.trimIndent(),
        )
        assertTrue("Source concurrency helper failed: $result", result is EngineResult.Success)
        assertEquals("2|0|1", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun sourceChapterNumberHelperMatchesPinnedChineseAndFullWidthNumbers() = runBlocking {
        val source = BookSource(
            id = "https://source-chapter-number.example/",
            name = "Chapter number",
            baseUrl = "https://source-chapter-number.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                [
                    java.toNumChapter('第十二章'),
                    java.toNumChapter('第０３章'),
                    java.toNumChapter('第两百零三章'),
                    java.toNumChapter('番外篇')
                ].join('|')
            """.trimIndent(),
        )
        assertTrue("Chapter number helper failed: $result", result is EngineResult.Success)
        assertEquals("第12章|第3章|第203章|番外篇", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping() = runBlocking {
        val sourceId = "https://source-file-cache.example/"
        val source = BookSource(id = sourceId, name = "Source file cache", baseUrl = sourceId)
        val otherSource = BookSource(
            id = "https://other-source-file-cache.example/",
            name = "Other source file cache",
            baseUrl = "https://other-source-file-cache.example/",
        )
        val keyValueStore = InMemorySourceScriptKeyValueStore
        val localStore = InMemorySourceScriptLocalFileStore()
        keyValueStore.clearSource("__legado_cache_manager__")
        var requests = 0
        val body = "file-body"
        fun runtime() = RhinoSourceScriptRuntime(
            sourceKeyValueStore = keyValueStore,
            sourceLocalFileStore = localStore,
            sourceConnectRequest = { _, _, url ->
                requests++
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = body,
                    bodyBytes = body.toByteArray(Charsets.UTF_8),
                )
            },
            sourceConnectAnalyzeUrlBytesStream = { _, url, _, _, consumeBody ->
                requests++
                java.io.ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)).use(consumeBody)
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = url,
                        body = "",
                        bodyBytes = null,
                    ),
                )
            },
        )
        val firstRuntime = runtime()
        val result = firstRuntime.evaluate(
            source,
            """
                var path = java.downloadFile('https://files.example/file.txt');
                var text = java.readTxtFile(path);
                var bytes = java.bytesToStr(java.readFile(path));
                var cached1 = java.cacheFile('https://files.example/cached.txt');
                var cached2 = java.cacheFile('https://files.example/cached.txt');
                [text, bytes, cached1, cached2].join('|')
            """.trimIndent(),
        )
        assertTrue("Source file helpers failed: $result", result is EngineResult.Success)
        assertEquals("file-body|file-body|file-body|file-body", (result as EngineResult.Success).value)
        assertEquals(2, requests)

        val secondRuntime = runtime()
        val shared = secondRuntime.evaluate(
            otherSource,
            "java.cacheFile('https://files.example/cached.txt')",
        )
        assertTrue("Global CacheManager mapping should be shared: $shared", shared is EngineResult.Success)
        assertEquals("file-body", (shared as EngineResult.Success).value)
        assertEquals("CacheManager path mapping should avoid a second download", 2, requests)

        firstRuntime.clearSourceState(sourceId)
        secondRuntime.clearSourceState(otherSource.id)
        keyValueStore.clearSource("__legado_cache_manager__")
    }

    @Test
    fun deprecatedHexDownloadFileUsesAnalyzeUrlTypeAndAppCachePath() = runBlocking {
        val localStore = InMemorySourceScriptLocalFileStore()
        val source = BookSource(
            id = "https://hex-download.example/",
            name = "Hex download",
            baseUrl = "https://hex-download.example/",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLocalFileStore = localStore)
        val url = "https://hex-download.example/archive,{\"type\":\"pdf\"}"
        val result = runtime.evaluate(
            source,
            "java.downloadFile('4142', '$url')",
        )
        assertTrue("hex downloadFile should resolve URL-option type: $result", result is EngineResult.Success)
        val path = (result as EngineResult.Success).value
        assertTrue("extension should come from AnalyzeUrl type: $path", path.endsWith(".pdf"))
        assertArrayEquals(byteArrayOf(0x41, 0x42), localStore.readFile(path))

        val missingType = runtime.evaluate(
            source,
            "java.downloadFile('4142', 'https://hex-download.example/no-type')",
        )
        assertTrue(missingType is EngineResult.Success)
        assertEquals("", (missingType as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun downloadFileUsesUpstreamExtFallbackWhenUrlHasNoLegalSuffix() = runBlocking {
        val source = BookSource(
            id = "https://download-suffix.example/",
            name = "Download suffix fallback",
            baseUrl = "https://download-suffix.example/",
        )
        val runtime = RhinoSourceScriptRuntime(
            sourceLocalFileStore = InMemorySourceScriptLocalFileStore(),
            sourceConnectRequest = { _, _, url ->
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "payload",
                    bodyBytes = "payload".toByteArray(Charsets.UTF_8),
                )
            },
            sourceConnectAnalyzeUrlBytesStream = { _, url, _, _, consumeBody ->
                java.io.ByteArrayInputStream("payload".toByteArray(Charsets.UTF_8)).use(consumeBody)
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = url,
                        body = "",
                        bodyBytes = null,
                    ),
                )
            },
        )
        val result = runtime.evaluate(
            source,
            "var path = java.downloadFile('https://files.example/no-extension'); " +
                "path.substring(path.lastIndexOf('.') + 1)",
        )
        assertTrue("downloadFile suffix fallback failed: $result", result is EngineResult.Success)
        assertEquals("ext", (result as EngineResult.Success).value)
    }

    @Test
    fun sourceZipHelpersExtractNamedEntryFromHexInput() = runBlocking {
        val bytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("book.txt"))
                zip.write("zip-body".toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            output.toByteArray()
        }
        val hex = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val source = BookSource(
            id = "https://source-zip.example/",
            name = "ZIP helper",
            baseUrl = "https://source-zip.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.getZipStringContent('$hex', 'book.txt')",
        )
        assertTrue("ZIP source helper failed: $result", result is EngineResult.Success)
        assertEquals("zip-body", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    
    @Test
    fun ajaxTestAllUsesExplicitTimeoutAndPreservesInputOrder() = runBlocking {
        val source = BookSource(
            id = "https://ajax-test-all.example/",
            name = "ajaxTestAll",
            baseUrl = "https://ajax-test-all.example/",
        )
        val seenTimeouts = mutableListOf<Long>()
        val runtime = RhinoSourceScriptRuntime(
            sourceHttpRequestWithTimeout = { _, _, _, url, _, _, timeout ->
                seenTimeouts += timeout
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "response:$url",
                )
            },
        )
        val result = runtime.evaluate(
            source,
            """
                var responses = java.ajaxTestAll(
                    ['https://one.example/', 'https://two.example/'],
                    4321
                );
                [responses.length, responses[0].body(), responses[1].body()].join('|')
            """.trimIndent(),
        )
        assertTrue("ajaxTestAll runtime failed: $result", result is EngineResult.Success)
        assertEquals(
            "2|response:https://one.example/|response:https://two.example/",
            (result as EngineResult.Success).value,
        )
        assertEquals(listOf(4321L, 4321L), seenTimeouts)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun restoresPinnedAsymmetricCryptoAndSignFactories() = runBlocking {
        val keyPair = java.security.KeyPairGenerator.getInstance("RSA").apply {
            initialize(2048)
        }.generateKeyPair()
        val privateKey = java.util.Base64.getEncoder().encodeToString(keyPair.private.encoded)
        val publicKey = java.util.Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val source = BookSource(
            id = "https://asymmetric-crypto.example/",
            name = "Asymmetric crypto",
            baseUrl = "https://asymmetric-crypto.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                var privateKey = java.base64DecodeToByteArray('$privateKey');
                var publicKey = java.base64DecodeToByteArray('$publicKey');
                var cipher = java.createAsymmetricCrypto('RSA')
                    .setPrivateKey(privateKey)
                    .setPublicKey(publicKey);
                var encrypted = cipher.encryptBase64('Legado asymmetric payload');
                var decrypted = cipher.decryptStr(encrypted, false);
                var signer = java.createSign('SHA256withRSA')
                    .setPrivateKey(privateKey)
                    .setPublicKey(publicKey);
                var signature = signer.sign('Legado signature payload');
                var verified = signer.verify(java.utf8Encode('Legado signature payload'), signature);
                decrypted + '|' + verified
            """.trimIndent(),
        )
        assertTrue("Asymmetric crypto/sign runtime failed: $result", result is EngineResult.Success)
        assertEquals("Legado asymmetric payload|true", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun digestAndHmacUsePinnedHutoolAlgorithmDispatch() = runBlocking {
        val data = "Legado extended digest"
        val key = "Legado HMAC key"
        val digestBytes = java.security.MessageDigest.getInstance("SHA-224")
            .digest(data.toByteArray(Charsets.UTF_8))
        val mac = javax.crypto.Mac.getInstance("HmacSHA224").apply {
            init(javax.crypto.spec.SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA224"))
        }.doFinal(data.toByteArray(Charsets.UTF_8))
        fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val expected = listOf(
            hex(digestBytes),
            java.util.Base64.getEncoder().encodeToString(digestBytes),
            hex(mac),
            java.util.Base64.getEncoder().encodeToString(mac),
        ).joinToString("|")
        val source = BookSource(
            id = "https://digest-hmac.example/",
            name = "Digest and HMAC",
            baseUrl = "https://digest-hmac.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            """
                [
                    java.digestHex('$data', 'SHA-224'),
                    java.digestBase64Str('$data', 'SHA-224'),
                    java.HMacHex('$data', 'HmacSHA224', '$key'),
                    java.HMacBase64('$data', 'HmacSHA224', '$key')
                ].join('|')
            """.trimIndent(),
        )
        assertTrue("Hutool digest/HMAC algorithm dispatch failed: $result", result is EngineResult.Success)
        assertEquals(expected, (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun aesBase64DecodeToStringPreservesPinnedHexOrBase64Detection() = runBlocking {
        val key = "0123456789abcdef"
        val plaintext = "1234567890abcdef"
        val encrypted = Cipher.getInstance("AES/ECB/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"))
            doFinal(plaintext.toByteArray(Charsets.UTF_8))
        }
        val hexCiphertext = encrypted.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        assertTrue(hexCiphertext.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' })
        val source = BookSource(
            id = "https://aes-hex-dispatch.example/",
            name = "AES hex dispatch",
            baseUrl = "https://aes-hex-dispatch.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val result = runtime.evaluate(
            source,
            "java.aesBase64DecodeToString('$hexCiphertext','$key','AES/ECB/NoPadding','')",
        )
        assertTrue("AES helper hex/Base64 dispatch failed: $result", result is EngineResult.Success)
        assertEquals(plaintext, (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

}

class RhinoSourceLoginLifecycleTest {
    @Before
    fun resetSharedJsScopeRegistryBeforeEachTest() {
        RhinoSharedJsScopeRegistry.resetForTests()
    }

    @After
    fun resetSharedJsScopeRegistryAfterEachTest() {
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeManagerRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
    }
    @Test
    fun legacyLoginUiDefaultsUseNestedSourceScopeAndLoginLifecycle() = runBlocking {
        val source = BookSource(
            id = "https://legacy-login-ui.example/",
            name = "Legacy login UI",
            baseUrl = "https://legacy-login-ui.example/",
            loginUrl = "<js>var loginDefault = 'alice'; function login(){ source.put('loginCalled', 'yes'); }</js>",
            loginUi = "<js>var nested = source.getLoginInfoMap(); JSON.stringify([{type:'text',name:'username',default:nested.get('username') || loginDefault},{type:'button',name:'submit'}])</js>",
            rawJson = """{"bookSourceUrl":"https://legacy-login-ui.example/","bookSourceName":"Legacy login UI","loginUrl":"<js>var loginDefault = 'alice'; function login(){ source.put('loginCalled', 'yes'); }</js>","loginUi":"<js>var nested = source.getLoginInfoMap(); JSON.stringify([{type:'text',name:'username',default:nested.get('username') || loginDefault},{type:'button',name:'submit'}])</js>"}""",
        )
        val sessions = InMemorySourceLoginSessionStore
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = sessions)
        val result = runtime.evaluate(
            source,
            """
                var info = source.getLoginInfoMap();
                source.login();
                [
                    info.get('username'),
                    info.containsKey('submit') === false,
                    source.get('loginCalled'),
                    source.getLoginJs().indexOf('function login') >= 0,
                    source.getLoginUiJs().indexOf('JSON.stringify') >= 0,
                    source.hasLogin(),
                    source.hasLoginForm(),
                    source.isLoginUiV2()
                ].join('|')
            """.trimIndent(),
        )

        assertTrue("Legacy login UI lifecycle failed: $result", result is EngineResult.Success)
        assertEquals("alice|true|yes|true|true|true|true|false", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun loginUiV2KeepsLegacyLoginInfoMapEmpty() = runBlocking {
        val source = BookSource(
            id = "https://login-ui-v2-map.example/",
            name = "Login UI v2 map",
            baseUrl = "https://login-ui-v2-map.example/",
            loginUi = """{"version":2,"rows":[]}""",
            rawJson = """{"bookSourceUrl":"https://login-ui-v2-map.example/","bookSourceName":"Login UI v2 map","loginUi":"{\"version\":2,\"rows\":[]}"}""",
        )
        val runtime = RhinoSourceScriptRuntime(sourceLoginSessionStore = InMemorySourceLoginSessionStore)
        val result = runtime.evaluate(
            source,
            "String(source.isLoginUiV2()) + '|' + source.getLoginInfoMap().size()",
        )

        assertTrue("Login UI v2 map failed: $result", result is EngineResult.Success)
        assertEquals("true|0", (result as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }


    @Test
    fun sourceSharedGlobalStateUsesBookSourceUrlInsteadOfBaseUrl() = runBlocking {
        val sharedLibrary = "var sharedLibraryReady = true;"
        val firstSource = BookSource(
            id = "https://source-a.example/catalog.json",
            name = "Source A",
            baseUrl = "https://shared-base.example/",
            jsLib = sharedLibrary,
            rawJson = """{"bookSourceUrl":"https://source-a.example/catalog.json","bookSourceName":"Source A","baseUrl":"https://shared-base.example/","jsLib":"var sharedLibraryReady = true;"}""",
        )
        val secondSource = BookSource(
            id = "https://source-b.example/catalog.json",
            name = "Source B",
            baseUrl = "https://shared-base.example/",
            jsLib = sharedLibrary,
            rawJson = """{"bookSourceUrl":"https://source-b.example/catalog.json","bookSourceName":"Source B","baseUrl":"https://shared-base.example/","jsLib":"var sharedLibraryReady = true;"}""",
        )
        val runtime = RhinoSourceScriptRuntime()

        val firstWrite = runtime.evaluate(firstSource, "globalThis.__sourceScopedValue = 'A'; 'written'")
        assertEquals("written", (firstWrite as EngineResult.Success).value)
        val secondRead = runtime.evaluate(secondSource, "typeof globalThis.__sourceScopedValue")
        assertEquals("undefined", (secondRead as EngineResult.Success).value)

        runtime.clearSourceState(firstSource.id)
        runtime.clearSourceState(secondSource.id)
    }
}

private class TestSourceScriptFileCacheStore : SourceScriptFileCacheStore {
    private val values = ConcurrentHashMap<Pair<String, String>, String>()

    override fun get(sourceId: String, key: String): String? = values[sourceId to key]

    override fun put(sourceId: String, key: String, value: String) {
        values[sourceId to key] = value
    }

    override fun remove(sourceId: String, key: String) {
        values.remove(sourceId to key)
    }

    override fun clearSource(sourceId: String) {
        values.keys.removeIf { it.first == sourceId }
    }

}

internal fun BookSource.withPinnedRawJson(force: Boolean = false): BookSource {
    if (!force && !rawJson.isNullOrBlank()) return this
    val pinned = linkedMapOf<String, Any?>(
        "bookSourceUrl" to id,
        "bookSourceName" to name,
        "baseUrl" to baseUrl,
        "enabledCookieJar" to enabledCookieJar,
        "header" to header,
        "jsLib" to jsLib,
        "loginUrl" to loginUrl,
        "loginUi" to loginUi,
        "loginCheckJs" to loginCheckJs,
        "mainJs" to mainJs,
        "concurrentRate" to concurrentRate,
        "bookUrlPattern" to bookUrlPattern,
    )
    return copy(rawJson = com.google.gson.Gson().toJson(pinned))
}
