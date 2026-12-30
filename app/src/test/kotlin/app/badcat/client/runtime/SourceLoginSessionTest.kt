package app.badcat.client.runtime

import com.google.gson.JsonParser
import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import io.legado.app.help.source.SourceNestedAjaxBatchRequest
import io.legado.app.help.source.SourceNestedAjaxRequest
import io.legado.app.help.source.SourceNestedAjaxHost
import app.badcat.client.runtime.toStrResponse
import org.junit.Test
import kotlin.coroutines.EmptyCoroutineContext

class SourceLoginSessionTest {
    @Test
    fun retainedPinnedSourceIsTheRealBookSourceAndNavigationViewIsTheRealBaseSource() {
        val sourceId = "https://pinned-model-identity.example/"
        val rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Pinned identity","mainJs":"function search() {}"}"""
        val transport = BookSource(
            id = sourceId,
            name = "Pinned identity",
            baseUrl = sourceId,
            rawJson = rawJson,
        )
        val bridge = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = transport,
            sourceNavigationContext = EmptyCoroutineContext,
        )

        val pinned = bridge.getPinnedBookSource()
        val navigationView = bridge.getPinnedSource()

        val actualBookSource = requireNotNull(pinned)
        val fullSourceAbi: io.legado.app.help.JsExtensions = actualBookSource
        val actualBaseSource: io.legado.app.data.entities.BaseSource = actualBookSource
        val navigationBaseSource = requireNotNull(navigationView)
        val navigationSourceAbi: io.legado.app.help.JsExtensions = navigationBaseSource
        val pureJsSourceAbi: io.legado.app.help.JsExtensions =
            io.legado.app.model.jsSource.JsSourceEngine(actualBookSource, EmptyCoroutineContext, navigationBaseSource)

        assertEquals(sourceId, fullSourceAbi.getSource()?.getKey())
        assertEquals(sourceId, actualBaseSource.getKey())
        assertEquals("function search() {}", actualBookSource.mainJs)
        assertSame(navigationBaseSource, navigationSourceAbi.getSource())
        assertSame(navigationBaseSource, pureJsSourceAbi.getSource())
        assertEquals(sourceId, navigationBaseSource.getKey())
    }
    @Test
    fun retainedSourceWrapperRetiresInvocationCallbacksAndNavigationContext() {
        val sourceId = "https://retired-runtime-state.example/"
        val model = BookSource(
            id = sourceId,
            name = "Retired runtime state",
            baseUrl = sourceId,
            rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Retired runtime state"}""",
        )
        val invocationJob = Job()
        val bridge = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = model,
            sourceNavigationContext = invocationJob,
        )
        var nestedCalls = 0
        bridge.updateEvaluationCallbacks(
            loginInfoMapInitializer = null,
            loginRunner = null,
            headerMapProvider = null,
            sourceScriptEvaluator = { "active-evaluation" },
            sourceScriptEvaluatorWithBindings = null,
            loginUiV2Evaluator = null,
            loginActionV2Evaluator = null,
            refreshExploreAction = null,
            refreshJSLibAction = null,
            batchContextProvider = { null },
        )
        val oldWrapper = requireNotNull(
            bridge.getPinnedSourceForRuntime(
                sourceJsoupRequest = { _, url, _, _, _ ->
                    SourceHttpResponse(200, url, body = "ok")
                },
                sourceNestedAjaxRequest = SourceNestedAjaxRequest { _, _, _ ->
                    nestedCalls++
                    "nested-result"
                },
            ),
        )
        val nestedHost = oldWrapper as SourceNestedAjaxHost

        assertSame(invocationJob, oldWrapper.getSourceNavigationContext()[Job])
        assertTrue(nestedHost.hasNestedAjaxHost)
        assertEquals("nested-result", nestedHost.executeNestedAjax("/nested", null))
        assertEquals(1, nestedCalls)
        assertEquals("active-evaluation", bridge.evalJS("ignored"))

        bridge.clearRuntimeEvaluationState()

        // A persistent JS global may still hold oldWrapper. It must see retired state,
        // not retain or invoke the completed evaluation's transport/context callbacks.
        assertEquals(EmptyCoroutineContext, oldWrapper.getSourceNavigationContext())
        assertFalse(nestedHost.hasNestedAjaxHost)
        assertTrue(runCatching { nestedHost.executeNestedAjax("/late", null) }.isFailure)
        assertEquals(1, nestedCalls)
        assertTrue(runCatching { bridge.evalJS("ignored") }.isFailure)
    }

    @Test
    fun retainedSourceWrapperRebindsToTheNextEvaluationWithoutCallingRetiredCallbacks() {
        val sourceId = "https://rebound-runtime-state.example/"
        val model = BookSource(
            id = sourceId,
            name = "Rebound runtime state",
            baseUrl = sourceId,
            rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Rebound runtime state"}""",
        )
        val firstJob = Job()
        val bridge = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = model,
            sourceNavigationContext = firstJob,
        )
        var firstNestedCalls = 0
        var secondNestedCalls = 0
        bridge.updateEvaluationCallbacks(
            loginInfoMapInitializer = null,
            loginRunner = null,
            headerMapProvider = null,
            sourceScriptEvaluator = { "first-evaluation" },
            sourceScriptEvaluatorWithBindings = null,
            loginUiV2Evaluator = null,
            loginActionV2Evaluator = null,
            refreshExploreAction = null,
            refreshJSLibAction = null,
            batchContextProvider = { null },
        )
        val retainedWrapper = requireNotNull(
            bridge.getPinnedSourceForRuntime(
                sourceJsoupRequest = { _, url, _, _, _ ->
                    SourceHttpResponse(200, url, body = "first-response")
                },
                sourceNestedAjaxRequest = SourceNestedAjaxRequest { _, _, _ ->
                    firstNestedCalls++
                    "first-nested"
                },
            ),
        )
        val retainedHost = retainedWrapper as SourceNestedAjaxHost
        assertSame(firstJob, retainedWrapper.getSourceNavigationContext()[Job])
        assertEquals("first-nested", retainedHost.executeNestedAjax("/first", null))
        assertEquals(1, firstNestedCalls)

        bridge.clearRuntimeEvaluationState()
        assertFalse(retainedHost.hasNestedAjaxHost)
        assertEquals(EmptyCoroutineContext, retainedWrapper.getSourceNavigationContext())

        val secondJob = Job()
        bridge.updateEvaluationCallbacks(
            loginInfoMapInitializer = null,
            loginRunner = null,
            headerMapProvider = null,
            sourceScriptEvaluator = { "second-evaluation" },
            sourceScriptEvaluatorWithBindings = null,
            loginUiV2Evaluator = null,
            loginActionV2Evaluator = null,
            refreshExploreAction = null,
            refreshJSLibAction = null,
            batchContextProvider = { null },
        )
        bridge.updateSourceNavigationContext(secondJob)
        val currentWrapper = requireNotNull(
            bridge.getPinnedSourceForRuntime(
                sourceJsoupRequest = { _, url, _, _, _ ->
                    SourceHttpResponse(200, url, body = "second-response")
                },
                sourceNestedAjaxRequest = SourceNestedAjaxRequest { _, _, _ ->
                    secondNestedCalls++
                    "second-nested"
                },
            ),
        )

        // Persistent JS globals can retain the wrapper from the previous evaluation.
        // It must resolve the new invocation state, never the retired callback closures.
        assertSame(secondJob, retainedWrapper.getSourceNavigationContext()[Job])
        assertSame(secondJob, currentWrapper.getSourceNavigationContext()[Job])
        assertEquals("second-nested", retainedHost.executeNestedAjax("/second", null))
        assertEquals(1, firstNestedCalls)
        assertEquals(1, secondNestedCalls)
        assertEquals("second-evaluation", bridge.evalJS("ignored"))

        bridge.clearRuntimeEvaluationState()
        assertFalse(retainedHost.hasNestedAjaxHost)
        assertEquals(EmptyCoroutineContext, retainedWrapper.getSourceNavigationContext())
    }

    private class RecordingClient : SourceRequestClient {
        var lastRequest: SourceHttpRequest? = null
        var ownedResponse: EngineResult<SourceOwnedHttpResponse>? = null
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            lastRequest = request
            return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
        }
        override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> {
            lastRequest = request
            return ownedResponse ?: super.executeOwned(request)
        }
    }

    @Test
    fun putLoginHeaderPersistsOriginalJsonAndReturnsVoidEvenWhenJsonCannotBeParsed() {
        val store = InMemorySourceLoginSessionStore
        val source = "raw-login-header-source"
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(source, store)

        val rawJson = """{ "Authorization" : "Bearer raw", "X-Flag": 7 }"""
        val returned = bridge.putLoginHeader(rawJson)

        assertEquals(Unit, returned)
        assertEquals(rawJson, store.getLoginHeader(source))

        val malformed = "{not-json"
        assertEquals(Unit, bridge.putLoginHeader(malformed))
        assertEquals(malformed, store.getLoginHeader(source))
        store.clearSource(source)
    }

    @Test
    fun directLoginExtensionRemovalFailsClosedWithoutCookieStoreAdapter() {
        val store = InMemorySourceLoginSessionStore
        val source = "direct-login-extension-no-cookie-store"
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(source, store)

        assertTrue(runCatching { bridge.removeLoginHeader() }.isFailure)
        store.clearSource(source)
    }

    @Test
    fun loginHeaderGettersMatchPinnedNullableAndStringDeserializerSemantics() {
        val store = InMemorySourceLoginSessionStore
        val source = "login-header-null-semantics"
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(source, store)

        assertEquals(null, bridge.getLoginHeader())
        assertEquals(null, bridge.getLoginHeaderMap())

        val raw = """{"A":7,"B":true,"C":null,"D":{"nested":1},"E":[1,2]}"""
        bridge.putLoginHeader(raw)
        assertEquals(raw, bridge.getLoginHeader())
        assertEquals(
            mapOf("A" to "7", "B" to "true", "C" to null, "D" to """{"nested":1}""", "E" to "[1,2]"),
            bridge.getLoginHeaderMap(),
        )

        bridge.putLoginHeader("{malformed")
        assertEquals("{malformed", bridge.getLoginHeader())
        assertEquals(null, bridge.getLoginHeaderMap())
        store.clearSource(source)
    }

    @Test
    fun savedLoginHeadersUseExactKeysBeforeUrlOptionHeaders() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val sourceA = "header-merge-source-A"
        store.clearSource(sourceA)
        RhinoSourceLoginExtensions(sourceA, store).putLoginHeader(
            """{"Authorization":"Bearer token-A","X-Session":"session-A"}""",
        )
        val delegate = RecordingClient()
        val client = SourceLoginSessionRequestClient(delegate, store)

        client.execute(
            SourceHttpRequest(
                sourceId = sourceA,
                url = "https://example.test/book",
                headers = mapOf(
                    "Authorization" to "Bearer option",
                    "authorization" to "Bearer lowercase",
                    "Accept" to "application/json",
                ),
                baseHeaders = mapOf(
                    "Authorization" to "Bearer stale",
                    "authorization" to "Bearer lowercase",
                    "Accept" to "application/json",
                ),
                urlOptionHeaders = mapOf("Authorization" to "Bearer option"),
                loginHeaderEligible = true,
            ),
        )
        val request = requireNotNull(delegate.lastRequest)
        assertEquals("Bearer option", request.headers["Authorization"])
        assertEquals("Bearer lowercase", request.headers["authorization"])
        assertEquals("session-A", request.headers["X-Session"])
        assertEquals("application/json", request.headers["Accept"])
        store.clearSource(sourceA)
    }

    @Test
    fun savedLoginHeadersAreAppliedToCallerOwnedStreamingResponses() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "owned-response-login-header"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store).putLoginHeader(
            """{"Authorization":"Bearer live-stream"}""",
        )
        val delegate = RecordingClient()
        val call = OkHttpClient().newCall(
            Request.Builder().url("https://example.test/media").build(),
        )
        val response = Response.Builder()
            .request(call.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("stream".toResponseBody())
            .build()
        val owned = SourceOwnedHttpResponse(call, response)
        delegate.ownedResponse = EngineResult.Success(owned)

        val result = SourceLoginSessionRequestClient(delegate, store).executeOwned(
            SourceHttpRequest(
                sourceId = source,
                url = "https://example.test/media",
                loginHeaderEligible = true,
            ),
        )

        assertTrue(result is EngineResult.Success)
        assertTrue((result as EngineResult.Success).value === owned)
        assertEquals(
            "Bearer live-stream",
            requireNotNull(delegate.lastRequest).headers["Authorization"],
        )
        owned.close()
        store.clearSource(source)
    }

    @Test
    fun savedLoginHeadersOverrideExactSourceKeysButDoNotCrossCase() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "header-exact-key-source"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store).putLoginHeader(
            """{"Authorization":"Bearer login"}""",
        )
        val delegate = RecordingClient()
        SourceLoginSessionRequestClient(delegate, store).execute(
            SourceHttpRequest(
                sourceId = source,
                url = "https://example.test/book",
                headers = mapOf("Authorization" to "Bearer source", "authorization" to "lowercase"),
                baseHeaders = mapOf("Authorization" to "Bearer source", "authorization" to "lowercase"),
                loginHeaderEligible = true,
            ),
        )
        assertEquals("Bearer login", requireNotNull(delegate.lastRequest).headers["Authorization"])
        assertEquals("lowercase", requireNotNull(delegate.lastRequest).headers["authorization"])
        store.clearSource(source)
    }

    @Test
    fun crossSiteRequestDoesNotReceiveSavedLoginHeaders() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "header-cross-site-source"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store).putLoginHeader(
            """{"Authorization":"Bearer private"}""",
        )
        val delegate = RecordingClient()
        SourceLoginSessionRequestClient(delegate, store).execute(
            SourceHttpRequest(
                sourceId = source,
                url = "https://cdn.example.net/cover.jpg",
                headers = mapOf("Accept" to "image/*"),
                baseHeaders = mapOf("Accept" to "image/*"),
                loginHeaderEligible = false,
            ),
        )
        assertEquals(mapOf("Accept" to "image/*"), requireNotNull(delegate.lastRequest).headers)
        store.clearSource(source)
    }

    @Test
    fun exactLoginUserAgentReplacesDefaultUserAgentInjection() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "header-login-ua-source"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store).putLoginHeader(
            """{"User-Agent":"Login-Agent"}""",
        )
        val delegate = RecordingClient()
        SourceLoginSessionRequestClient(delegate, store).execute(
            SourceHttpRequest(
                sourceId = source,
                url = "https://example.test/book",
                injectDefaultUserAgentBeforeHeaders = true,
                baseHeaders = emptyMap(),
                loginHeaderEligible = true,
            ),
        )
        val request = requireNotNull(delegate.lastRequest)
        assertEquals("Login-Agent", request.headers["User-Agent"])
        assertEquals(false, request.injectDefaultUserAgentBeforeHeaders)
        store.clearSource(source)
    }

    @Test
    fun explicitHeaderMapOverrideDoesNotReinjectSavedLoginHeaders() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "header-override-source"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store)
            .putLoginHeader("""{"Authorization":"Bearer saved"}""")
        val delegate = RecordingClient()
        val client = SourceLoginSessionRequestClient(delegate, store)

        client.execute(
            SourceHttpRequest(
                sourceId = source,
                url = "https://example.test/book",
                headers = mapOf("X-Explicit" to "only"),
                bypassLoginHeaders = true,
            ),
        )

        assertEquals(mapOf("X-Explicit" to "only"), requireNotNull(delegate.lastRequest).headers)
        store.clearSource(source)
    }

    @Test
    fun loginInfoAndHeaderCanBeReadBySeparateRhinoBridgeInstances() {
        val store = InMemorySourceLoginSessionStore
        RhinoSourceLoginExtensions("source-A", store).apply {
            putLoginInfo("""{"username":"reader","token":"abc"}""")
            putLoginHeader("""{"Authorization":"Bearer abc"}""")
        }
        val second = RhinoSourceLoginExtensions("source-A", store)
        assertEquals("reader", second.getLoginInfoMap()["username"])
        assertEquals("Bearer abc", second.getLoginHeaderMap()?.get("Authorization"))
    }

    @Test
    fun nullLoginHeaderValueBecomesLiteralNullAtAnalyzeUrlRequestBoundary() = runBlocking {
        val store = InMemorySourceLoginSessionStore
        val source = "login-header-null-value"
        store.clearSource(source)
        RhinoSourceLoginExtensions(source, store).putLoginHeader(
            """{"X-Null":null,"X-Number":7}""",
        )
        val delegate = RecordingClient()

        SourceLoginSessionRequestClient(delegate, store).execute(
            SourceHttpRequest(
                sourceId = source,
                url = "https://example.test/book",
                loginHeaderEligible = true,
            ),
        )

        assertEquals("null", requireNotNull(delegate.lastRequest).headers["X-Null"])
        assertEquals("7", requireNotNull(delegate.lastRequest).headers["X-Number"])
        store.clearSource(source)
    }

    @Test
    fun clearingSourceRemovesOnlyItsAuthenticationState() {
        val store = InMemorySourceLoginSessionStore
        RhinoSourceLoginExtensions("source-A", store).apply {
            putLoginInfo("""{"token":"a"}""")
            putLoginHeader("""{"Authorization":"Bearer a"}""")
        }
        RhinoSourceLoginExtensions("source-B", store).apply {
            putLoginInfo("""{"token":"b"}""")
            putLoginHeader("""{"Authorization":"Bearer b"}""")
        }

        store.clearSource("source-A")

        assertEquals(null, store.getLoginInfo("source-A"))
        assertEquals(null, store.getLoginHeader("source-A"))
        assertEquals("""{"token":"b"}""", store.getLoginInfo("source-B"))
        assertEquals("""{"Authorization":"Bearer b"}""", store.getLoginHeader("source-B"))
    }
    @Test
    fun loginInfoDoesNotAddLocalSizeOrJsonValidation() {
        val store = InMemorySourceLoginSessionStore
        val source = "large-login-info"
        val bridge = RhinoSourceLoginExtensions(source, store)
        val raw = "not-json-" + "x".repeat(80_000)
        assertTrue(bridge.putLoginInfo(raw))
        assertEquals(raw, store.getLoginInfo(source))
        assertEquals(sortedMapOf<String, String?>(), bridge.getLoginInfoMap())
        store.clearSource(source)
    }

    @Test
    fun persistsLoginHeaderJsonWithoutLocalValidationLikePinnedBaseSource() {
        val store = InMemorySourceLoginSessionStore
        val bridge = RhinoSourceLoginExtensions("source-A", store)
        val lineBreakHeader = "{\"Authorization\":\"Bearer ok\r\nInjected: yes\"}"

        // Pinned BaseSource.putLoginHeader() stores the caller's original JSON
        // without validating header lines or requiring a non-empty object.
        assertEquals(Unit, bridge.putLoginHeader(lineBreakHeader))
        assertEquals(lineBreakHeader, store.getLoginHeader("source-A"))
        assertEquals(Unit, bridge.putLoginHeader("{}"))
        assertEquals("{}", store.getLoginHeader("source-A"))
        store.clearSource("source-A")
    }
}


class SourceLoginApiParityTest {
    @Test
    fun loginInfoPreservesRawTextAndUsesBooleanReturn() {
        val store = InMemorySourceLoginSessionStore
        val source = "login-info-parity"
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(source, store)
        val raw = """{ "username":7,"nested":{"a":1},"missing":null }"""
        assertEquals(null, bridge.getLoginInfo())
        assertTrue(bridge.putLoginInfo(raw))
        assertEquals(raw, store.getLoginInfo(source))
        assertEquals(raw, bridge.getLoginInfo())
        assertEquals("7", bridge.getLoginInfoMap()["username"])
        assertEquals("""{"a":1}""", bridge.getLoginInfoMap()["nested"])
        assertEquals(null, bridge.getLoginInfoMap()["missing"])
        bridge.removeLoginInfo()
        assertEquals(sortedMapOf<String, String?>(), bridge.getLoginInfoMap())
        store.clearSource(source)
    }

    @Test
    fun variableSettersMatchVoidAndNullClearsValue() {
        val store = InMemorySourceLoginSessionStore
        val source = "variable-setter-parity"
        val bridge = RhinoSourceLoginExtensions(source, store)
        assertEquals(Unit, bridge.setVariable("one"))
        assertEquals("one", bridge.getVariable())
        assertEquals(Unit, bridge.putVariable("two"))
        assertEquals("two", bridge.getVariable())
        assertEquals(Unit, bridge.setVariable(null))
        assertEquals("", bridge.getVariable())
    }

    @Test
    fun putLoginInfoReturnsFalseWhenPersistenceFails() {
        val failingStore = object : SourceLoginSessionStore by InMemorySourceLoginSessionStore {
            override fun putLoginInfo(sourceId: String, infoJson: String) {
                throw IllegalStateException("storage unavailable")
            }
        }
        assertEquals(false, RhinoSourceLoginExtensions("login-info-failure", failingStore).putLoginInfo("anything"))
    }
}


class SourceLoginInfoLifecycleTest {
    @Test
    fun loginInfoCipherMatchesPinnedAndroidIdAesVector() {
        val cipher = LegadoLoginInfoCipher("0123456789abcdef")
        val plain = """{"user":"alice","pass":"secret"}"""
        val encrypted = "m11stJ04RchKd9eMWkpDE6wARbPAy3qMz8uMdBi0Tdg3ciLgYakkxZHNnCfqFj7U"

        assertEquals(encrypted, cipher.encrypt(plain))
        assertEquals(plain, cipher.decrypt(encrypted))
    }

    @Test
    fun malformedStoredLoginInfoDoesNotRegenerateLegacyDefaults() {
        val source = "malformed-stored-login-info"
        val store = InMemorySourceLoginSessionStore
        store.clearSource(source)
        store.putLoginInfo(source, "{not-json")
        var initializerCalls = 0
        val bridge = RhinoSourceLoginExtensions(
            sourceId = source,
            store = store,
            loginUi = "[{\"name\":\"username\",\"type\":\"text\",\"default\":\"alice\"}]",
            loginInfoMapInitializer = {
                initializerCalls++
                linkedMapOf("username" to "alice")
            },
        )

        assertEquals(sortedMapOf<String, String?>(), bridge.getLoginInfoMap())
        assertEquals(0, initializerCalls)
        assertEquals("{not-json", store.getLoginInfo(source))
        store.clearSource(source)
    }
    @Test
    fun legacyLoginInfoDefaultsPersistOnceAndNestedInitializationReturnsEmpty() {
        val source = "legacy-login-ui-defaults"
        val store = InMemorySourceLoginSessionStore
        store.clearSource(source)
        var calls = 0
        lateinit var bridge: RhinoSourceLoginExtensions
        bridge = RhinoSourceLoginExtensions(
            sourceId = source,
            store = store,
            loginUi = "[]",
            loginInfoMapInitializer = {
                calls++
                val nested = bridge.getLoginInfoMap()
                sortedMapOf("username" to (nested["username"] ?: "alice"))
            },
        )

        assertEquals("alice", bridge.getLoginInfoMap()["username"])
        assertEquals("alice", JsonParser.parseString(requireNotNull(store.getLoginInfo(source))).asJsonObject.get("username").asString)
        assertEquals("alice", bridge.getLoginInfoMap()["username"])
        assertEquals(1, calls)
        store.clearSource(source)
    }

    @Test
    fun loginUiV2DoesNotRunLegacyDefaultInitializer() {
        val source = "login-ui-v2-defaults"
        var called = false
        val bridge = RhinoSourceLoginExtensions(
            sourceId = source,
            store = InMemorySourceLoginSessionStore,
            loginUi = """{"version":2,"rows":[]}""",
            loginInfoMapInitializer = {
                called = true
                sortedMapOf("username" to "legacy")
            },
        )

        assertTrue(bridge.isLoginUiV2())
        assertEquals(sortedMapOf<String, String?>(), bridge.getLoginInfoMap())
        assertFalse(called)
    }

    @Test
    fun variableAndArbitraryDataUsePinnedSourceKeyNamespaces() {
        val source = "source-key-namespace"
        val sourceKey = "https://source.example/"
        val store = InMemorySourceScriptKeyValueStore
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(
            sourceId = source,
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
            sourceKey = sourceKey,
        )

        bridge.putVariable("chapter-token")
        assertEquals("chapter-token", store.get(source, "sourceVariable_$sourceKey"))
        assertEquals("stored", bridge.put("token", "stored"))
        assertEquals("stored", bridge.get("token"))
        assertEquals("stored", store.get(source, "v_${sourceKey}_token"))
        bridge.setVariable(null)
        assertEquals(null, store.get(source, "sourceVariable_$sourceKey"))
        store.clearSource(source)
    }
    @Test
    fun legacyLoginInfoDefaultsUseTheSharedLegadoGsonSerializer() {
        val source = "legacy-login-default-gson"
        val store = InMemorySourceLoginSessionStore
        store.clearSource(source)
        val bridge = RhinoSourceLoginExtensions(
            sourceId = source,
            store = store,
            loginUi = """[{"type":"text","name":"token","default":"<tag>&"}]""",
            loginInfoMapInitializer = {
                linkedMapOf("token" to "<tag>&")
            },
        )

        assertEquals("<tag>&", bridge.getLoginInfoMap()["token"])
        assertEquals(
            "{\n  \"token\": \"<tag>&\"\n}",
            store.getLoginInfo(source),
        )
        store.clearSource(source)
    }


    @Test
    fun getKeyUsesPinnedBookSourceUrlInsteadOfBaseUrlForSourceIdentity() {
        val sourceKey = "tts:voice-1"
        val sourceModel = BookSource(id = sourceKey, name = "Fixture", baseUrl = "https://reader.example/")
        var updatedConcurrencyKey: String? = null
        val values = InMemorySourceScriptKeyValueStore
        values.clearSource("local-source-row")
        val bridge = RhinoSourceLoginExtensions(
            sourceId = "local-source-row",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = values,
            sourceKey = "fallback-key",
            sourceModel = sourceModel,
            concurrentRateUpdater = { key, _ -> updatedConcurrencyKey = key },
        )
        assertEquals(sourceKey, bridge.getKey())
        bridge.putConcurrent("2/1000")
        assertEquals(sourceKey, updatedConcurrencyKey)
        bridge.putVariable("chapter-token")
        assertEquals("chapter-token", values.get("local-source-row", "sourceVariable_" + sourceKey))
        assertEquals(null, values.get("local-source-row", "sourceVariable_" + sourceModel.baseUrl))
        values.clearSource("local-source-row")
    }

}


class SourceBaseSurfaceCallbackTest {
    @Test
    fun sourceIdentityHeaderScriptAndLoginV2CallbacksAreExposed() {
        val bridge = RhinoSourceLoginExtensions(
            sourceId = "source-base-surface",
            store = InMemorySourceLoginSessionStore,
            sourceTag = "Fixture source",
            headerMapProvider = { hasLogin -> if (hasLogin) mapOf("X-Login" to "saved") else emptyMap() },
            sourceScriptEvaluator = { "eval:$it" },
            loginUiV2Evaluator = { state, book, chapter -> "$state|$book|$chapter" },
            loginActionV2Evaluator = { action, state, form, book, chapter -> "$action|$state|$form|$book|$chapter" },
        )
        assertEquals("Fixture source", bridge.getTag())
        assertEquals(bridge, bridge.getSource())
        assertEquals("saved", bridge.getHeaderMap(true)["X-Login"])
        assertTrue(bridge.getHeaderMap(true) is java.util.HashMap<*, *>)
        assertEquals(emptyMap<String, String?>(), bridge.getHeaderMap())
        assertEquals("eval:1+1", bridge.evalJS("1+1"))
        assertEquals("{}|null|null", bridge.evalLoginUiV2("{}"))
        assertEquals("submit|{}|{}|null|null", bridge.evalLoginActionV2("submit", "{}", "{}"))
    }
}


class SourceJsExtensionsLifecycleTest {
    @Test
    fun sourceNavigationAndBatchContextsAreExposed() {
        val bridge = RhinoSourceLoginExtensions(
            sourceId = "source-context-api",
            store = InMemorySourceLoginSessionStore,
            sourceNavigationContext = EmptyCoroutineContext,
        )
        assertEquals(EmptyCoroutineContext, bridge.getSourceNavigationContext())
        assertEquals(null, bridge.getBatchContext())
    }

    @Test
    fun exploreAndJsLibRefreshCallbacksAreInvoked() {
        var explore = false
        var jsLib = false
        val bridge = RhinoSourceLoginExtensions(
            sourceId = "source-refresh-api",
            store = InMemorySourceLoginSessionStore,
            refreshExploreAction = { explore = true },
            refreshJSLibAction = { jsLib = true },
        )
        bridge.refreshExplore()
        bridge.refreshJSLib()
        assertTrue(explore)
        assertTrue(jsLib)
    }
}

class SourceNestedAjaxBatchLifecycleTest {
    @Test
    fun javaBatchCallsUseThePinnedBoundHostAfterNavigationAndModelRefresh() {
        val sourceId = "https://nested-batch-lifecycle.example/source.json"
        fun model(name: String) = BookSource(
            id = sourceId,
            name = name,
            baseUrl = "https://nested-batch-lifecycle.example/",
            rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"$name","bookSourceType":0}""",
        )
        val bridge = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = model("Initial"),
            sourceNavigationContext = EmptyCoroutineContext,
        )
        val bound = bridge.getPinnedSourceForRuntime(
            sourceJsoupRequest = { _, url, _, _, _ ->
                SourceHttpResponse(statusCode = 200, finalUrl = url, body = "ok")
            },
            sourceNestedAjaxBatchRequest = SourceNestedAjaxBatchRequest { source, urls, skipRateLimit, timeout, isTest ->
                assertSame(bridge.getPinnedSource(), source)
                assertEquals(listOf("/one", "/two"), urls.toList())
                assertEquals(true, skipRateLimit)
                assertEquals(isTest, timeout != null)
                if (isTest) assertEquals(1_234L, timeout)
                urls.map { path ->
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://nested-batch-lifecycle.example$path",
                        body = "batch:$path",
                    ).toStrResponse()
                }.toTypedArray()
            },
        )
        assertSame(bound, bridge.getPinnedSource())
        assertTrue((bound as SourceNestedAjaxHost).hasNestedAjaxBatchHost)

        val java = RhinoSafeSourceJavaExtensions(
            sourceId = sourceId,
            store = InMemorySourceScriptKeyValueStore,
            sourceContextProvider = { bridge },
            httpRequest = { _, _, _, _ -> throw AssertionError("batch host must own the request") },
            httpRequestWithTimeout = { _, _, _, _, _ -> throw AssertionError("batch host must own the request") },
        )

        assertEquals(
            listOf("batch:/one", "batch:/two"),
            java.ajaxAll(arrayOf("/one", "/two"), true).map { it.body() },
        )

        bridge.updateSourceNavigationContext(EmptyCoroutineContext)
        bridge.updateSourceModel(model("Updated"))
        val refreshed = bridge.getPinnedSource()
        assertTrue(refreshed is SourceNestedAjaxHost)
        assertTrue((refreshed as SourceNestedAjaxHost).hasNestedAjaxBatchHost)
        assertEquals(
            listOf("batch:/one", "batch:/two"),
            java.ajaxTestAll(arrayOf("/one", "/two"), 1_234, true).map { it.body() },
        )
    }
}

