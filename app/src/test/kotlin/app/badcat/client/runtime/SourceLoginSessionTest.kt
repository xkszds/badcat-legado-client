package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceLoginSessionTest {
    private class RecordingClient : SourceRequestClient {
        var lastRequest: SourceHttpRequest? = null
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            lastRequest = request
            return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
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
    fun rejectsOversizedAggregateLoginInfoBeforePersisting() {
        val store = InMemorySourceLoginSessionStore
        val bridge = RhinoSourceLoginExtensions("source-A", store)
        val entries = (1..5).joinToString(",") { key ->
            "\"key$key\":\"${"x".repeat(7_000)}\""
        }
        assertTrue(runCatching { bridge.putLoginInfo("{$entries}") }.isFailure)
        assertEquals(null, store.getLoginInfo("source-A"))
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
