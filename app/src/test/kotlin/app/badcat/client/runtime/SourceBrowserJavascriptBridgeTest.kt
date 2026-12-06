package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.script.rhino.RhinoScriptEngine
import com.script.ScriptBindings
import app.badcat.engine.SourceHttpResponse
import java.util.concurrent.atomic.AtomicBoolean
import java.net.URL

class SourceBrowserJavascriptBridgeTest {
    private fun bridge(sourceId: String): RhinoSourceBrowserDialogBridge {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = sourceId,
            store = store,
            ruleStringReader = { "selected:$it &amp; value" },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
            loginInvoker = { },
        )
        val cache = RhinoSourceCacheExtensions(sourceId, store)
        return RhinoSourceBrowserDialogBridge(java, source, cache)
    }

    @Test
    fun oneArgumentJavaGetReadsSourceStoreWhileHttpGetUsesHeaderOverload() {
        val store = InMemorySourceScriptKeyValueStore
        var httpFetches = 0
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "java-get-overloads",
            store = store,
            httpGet = { url, _ ->
                httpFetches++
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 201,
                    finalUrl = url,
                    body = "HTTP response body",
                    statusMessage = "Created",
                )
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "java-get-overloads",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("java-get-overloads", store),
        )
        val urlKey = "https://example.com/page"

        assertEquals("stored-url-key", bridge.put(urlKey, "stored-url-key"))
        assertEquals("stored-url-key", bridge.get(urlKey))
        assertEquals(0, httpFetches)
        assertEquals("HTTP response body", bridge.get(urlKey, "{}", null))
        assertEquals(1, httpFetches)
    }

    @Test
    fun webViewHttpMethodsTreatInvalidHeaderJsonAsAnEmptyHeaderMap() {
        val seenHeaders = mutableListOf<Map<String, String>>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-header-fallback",
            store = InMemorySourceScriptKeyValueStore,
            httpRequest = { _, url, _, headers ->
                seenHeaders += headers
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "ok",
                )
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-header-fallback",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = InMemorySourceScriptKeyValueStore,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("webview-header-fallback", InMemorySourceScriptKeyValueStore),
        )
        val url = "https://example.com/"

        bridge.get(url, "", null)
        bridge.post(url, "body", "not-json", null)
        bridge.head(url, "[]", null)
        bridge.connect(url, "{broken", null)
        kotlinx.coroutines.runBlocking {
            bridge.dispatch("connectAwait", listOf(url, "{broken", null))
        }

        assertEquals(List(5) { emptyMap<String, String>() }, seenHeaders)
    }

    @Test
    fun javaConnectReturnsPinnedResponseString() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "connect-response-facade",
            store = store,
            httpGet = { url, _ ->
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 201,
                    finalUrl = url,
                    headers = mapOf("X-Session" to listOf("token-1", "token-2")),
                    body = """{"statusCode":200}""",
                    statusMessage = "Created",
                    callTime = 23,
                )
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "connect-response-facade",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("connect-response-facade", store),
        )

        assertEquals(
            "Response{protocol=http/1.1, code=201, message=Created, url=https://example.com/api}",
            bridge.connect("https://example.com/api", "{}", null),
        )
    }

    @Test
    fun sourceNavigationContextCarriesTheActiveEvaluationJob() {
        val job = kotlinx.coroutines.Job()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "navigation-context",
            store = InMemorySourceScriptKeyValueStore,
            evaluationCoroutineContext = job,
        )
        assertEquals(job, java.getSourceNavigationContext()[kotlinx.coroutines.Job])
    }

    @Test
    fun javaPutAndGetUseTheSameSourceScopedVariableStore() {
        val bridge = bridge("java-variable-source")
        assertEquals("token-value", bridge.put("token", "token-value"))
        assertEquals("token-value", bridge.get("token"))
    }

    @Test
    fun bridgeNamesAreRandomizedPerDialogAndScriptInstallsPromiseCallbacks() {
        val first = SourceBrowserBridgeNames.create()
        val second = SourceBrowserBridgeNames.create()
        assertNotEquals(first.java, second.java)
        assertNotEquals(first.source, first.cache)
        assertNotEquals(first.basic, first.result)
        assertNotEquals(first.capability, second.capability)
        val script = first.injectionScript()
        assertTrue(script.contains("const capability = names.capability"))
        assertTrue(script.contains("const withCapability = target => new Proxy(target"))
        assertTrue(!script.contains("window.capability"))
        assertTrue(script.contains("window.source = withCapability(nativeSource)"))
        assertTrue(script.contains("window.cache = safeCache"))
        assertTrue(script.contains("const javaApi = new Proxy(nativeJava"))
        assertTrue(script.contains("window.java = javaApi;"))
        assertTrue(script.contains("property === 'setContent' || property === 'setBaseUrl'"))
        assertTrue(script.contains("return (...args) => wrapAnalyzeRule(target[property](capability, ...args));"))
        assertTrue(script.contains("return (...args) => decodeStringList(target.getStringList(...args));"))
        assertTrue(script.contains("return (...args) => decodeStringList(target.getStringList(capability, ...args));"))
        assertEquals(1, script.split("target.getStringList(...args)").size - 1)
        val javaApiStart = script.indexOf("const javaApi = new Proxy(nativeJava")
        val javaApiEnd = script.indexOf("window.java = javaApi", javaApiStart)
        assertTrue(javaApiStart >= 0 && javaApiEnd > javaApiStart)
        assertTrue(script.substring(javaApiStart, javaApiEnd).contains("property === 'getStringList'"))
        assertTrue(script.contains("JSON.parse(value)"))
        assertTrue(script.contains("Array.isArray(parsed)"))
        assertTrue(script.contains("const decodeIndexArray = (target, value, wrap)"))
        assertTrue(script.contains("return () => decodeIndexArray(target, target.toArray(), wrapElement)"))
        assertTrue(script.contains("return (...args) => wrapElement(target.getElement(...args))"))
        assertTrue(script.contains("return (...args) => wrapElementList(target.getElements(...args))"))
        assertTrue(script.contains("yield* values"))
        assertTrue(script.contains("return (...args) => { target[property](...args); return proxy; };"))
        assertTrue(!script.contains("return (...args) => { target[property](...args); return javaApi; }"))
        assertTrue(!script.contains("property === 'setRedirectUrl'"))
        assertTrue(script.contains("nativeJava.request(capability, name, params(args), id)"))
        assertTrue(script.contains("const capability = names.capability;"))
        assertTrue(!script.contains("window.capability"))
        assertTrue(!script.contains("setAttribute('data-capability'"))
        assertTrue(!script.contains("dataset.capability"))
        assertTrue(script.contains("safeCache.getFromMemory(id)"))
        assertTrue(script.contains("safeCache.deleteMemory(id)"))
        assertTrue(script.contains("window[names.result] = function(id, success)"))
        assertTrue(first.basicScript().contains("window.close"))
        assertTrue(first.basicScript().contains("""delete window["${first.basic}"]"""))
        assertTrue(script.contains("property === 'request'"))
        assertTrue(!script.contains("nativeBasic"))
        assertTrue(script.contains("window.ajaxAwait"))
        assertTrue(script.contains("window.getStringAwait"))
        assertTrue(script.contains("window.run = code => invoke('run', [String(code)])"))
    }

    @Test
    fun asyncDispatchUsesTheSourceScopedRuntimeImplementations() {
        val bridge = bridge("source-A")
        assertEquals("selected:rule &amp; value", kotlinx.coroutines.runBlocking {
            bridge.dispatch("getStringAwait", listOf("rule", null, null))
        })
        assertEquals("selected:rule & value", bridge.getString("rule", true))
        assertEquals("selected:rule &amp; value", bridge.getString("rule", false))
    }

    @Test
    fun ajaxAwaitAndSynchronousAjaxPassTheRequestedTimeoutToTheSourceTransport() {
        val store = InMemorySourceScriptKeyValueStore
        val observedTimeouts = mutableListOf<Long?>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "timeout-source",
            store = store,
            ajaxRequestWithTimeout = { _, timeout ->
                observedTimeouts += timeout
                "timeout=$timeout"
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "timeout-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("timeout-source", store)
        val bridge = RhinoSourceBrowserDialogBridge(java, source, cache)

        assertEquals("timeout=1234", kotlinx.coroutines.runBlocking {
            bridge.dispatch("ajaxAwait", listOf("https://example.com/a", "1234"))
        })
        assertEquals("timeout=4321", bridge.ajax("https://example.com/b", 4321))
        assertEquals(listOf(1234L, 4321L), observedTimeouts)
    }

    @Test
    fun webViewSelectorListBridgePreservesNullRuleAndEmptyMatchResults() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "nullable-selector-list",
            store = store,
            ruleStringListReaderWithContent = { rule, _ ->
                if (rule == "no-match") emptyList() else listOf("value")
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "nullable-selector-list",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("nullable-selector-list", store)
        val bridge = RhinoSourceBrowserDialogBridge(java, source, cache)

        assertEquals(null, bridge.getStringList(null, "<main/>", false))
        assertEquals(null, bridge.getStringList("", "<main/>", false))
        assertEquals(emptyList<String>(), bridge.getStringList("no-match", "<main/>", false))
    }

    @Test
    fun synchronousAjaxBridgePreservesNullResponseBody() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "nullable-ajax-bridge",
            store = store,
            ajaxRequest = { null },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "nullable-ajax-bridge",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("nullable-ajax-bridge", store)
        val bridge = RhinoSourceBrowserDialogBridge(java, source, cache)

        assertEquals(null, bridge.ajax("https://example.com/empty", 9000))
        assertEquals("null", kotlinx.coroutines.runBlocking {
            bridge.dispatch("ajaxAwait", listOf("https://example.com/empty", null))
        })
        assertEquals(
            "null",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("ajaxAwait", listOf("https://example.com/empty", "9000"))
            },
        )
    }

    @Test
    fun internalRunDispatchUsesOnlyTheActiveRestrictedSourceScope() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(sourceId = "webview-run-scope", store = store)
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-run-scope",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("webview-run-scope", store)
        val sourceScope = ScriptBindings().apply {
            chainTo(RhinoScriptEngine.newStandardTopLevel())
            this["sourceValue"] = "source-context"
        }
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            cache,
            runScript = { code, coroutineContext ->
                RhinoScriptEngine.compile(code).eval(sourceScope, coroutineContext)
            },
        )

        assertEquals(
            "source-context|webview",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("run", listOf("sourceValue + '|webview'"))
            },
        )
    }

    @Test
    fun configForwarderSendsDistinctPayloadsOnly() {
        val forwarded = mutableListOf<String>()
        val forwarder = SourceBrowserConfigForwarder { forwarded += it }

        forwarder.forward("config-a", active = true)
        forwarder.forward("config-a", active = true)
        forwarder.forward("config-b", active = true)
        forwarder.forward("closed", active = false)
        forwarder.forward("x".repeat(64 * 1024 + 1), active = true)

        assertEquals(listOf("config-a", "config-b"), forwarded)
    }

    @Test
    fun requestDispatchRunsCodeInTheBoundSourceRhinoScope() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-run-scope",
            store = store,
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-run-scope",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("webview-run-scope", store)
        val sourceScope = ScriptBindings().apply {
            chainTo(RhinoScriptEngine.newStandardTopLevel())
            this["sourceValue"] = "source-context"
        }
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            cache,
            runScript = { code, coroutineContext ->
                RhinoScriptEngine.compile(code).eval(sourceScope, coroutineContext)
            },
        )

        assertEquals(
            "source-context|webview",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("run", listOf("sourceValue + '|webview'"))
            },
        )
    }

    @Test
    fun requestDispatchMatchesOptionalTimeoutAndNullRuleCoercion() {
        val store = InMemorySourceScriptKeyValueStore
        var defaultTimeoutUsed = false
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-request-coercion",
            store = store,
            ajaxRequest = { defaultTimeoutUsed = true; "default-timeout" },
            ajaxRequestWithTimeout = { _, timeout -> "timeout=$timeout" },
            ruleStringReaderWithContent = { rule, _ -> "rule:$rule" },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-request-coercion",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("webview-request-coercion", store)
        val bridge = RhinoSourceBrowserDialogBridge(java, source, cache)

        assertEquals(
            "default-timeout",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("ajaxAwait", listOf("https://example.com/", "not-a-number"))
            },
        )
        assertEquals(true, defaultTimeoutUsed)
        assertEquals(
            "",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("getStringAwait", listOf(null, "<main/>"))
            },
        )
    }

    @Test
    fun ajaxAwaitInvalidTimeoutReturnsUpstreamErrorTextInsteadOfRejectingEarly() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-ajax-invalid-timeout",
            store = store,
            ajaxRequestWithTimeout = { _, _ -> error("transport should not be called for invalid timeout") },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-ajax-invalid-timeout",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("webview-ajax-invalid-timeout", store),
        )

        val result = kotlinx.coroutines.runBlocking {
            bridge.dispatch("ajaxAwait", listOf("https://example.com/", "0"))
        }
        assertTrue(result.contains("java.ajax callTimeout must be positive"))
    }

    @Test
    fun headSerializesHeadersUsingPinnedOkHttpNamesAndValuesShape() {
        val store = InMemorySourceScriptKeyValueStore
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "head-header-json",
            store = store,
            httpRequestNoRedirectWithTimeout = { _, url, _, _, _ ->
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    headers = mapOf("X-Session" to listOf("token-1", "token-2")),
                    body = "",
                )
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "head-header-json",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("head-header-json", store),
        )

        assertEquals(
            """{"namesAndValues":["X-Session","token-1","X-Session","token-2"]}""",
            bridge.head("https://example.com/", "{}", null),
        )
        assertEquals(
            """{"namesAndValues":["X-Session","token-1","X-Session","token-2"]}""",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("headAwait", listOf("https://example.com/", "{}", null))
            },
        )
    }

    @Test
    fun requestDispatchFallsBackToEmptyHeadersWhenPinnedJsonParsingFails() {
        val store = InMemorySourceScriptKeyValueStore
        var observedHeaders: Map<String, String>? = null
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-header-fallback",
            store = store,
            httpRequestNoRedirectWithTimeout = { _, url, _, headers, _ ->
                observedHeaders = headers
                SourceHttpResponse(statusCode = 200, finalUrl = url, body = "ok")
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-header-fallback",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val cache = RhinoSourceCacheExtensions("webview-header-fallback", store)
        val bridge = RhinoSourceBrowserDialogBridge(java, source, cache)

        assertEquals(
            "ok",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("getAwait", listOf("https://example.com/", "{invalid-json", "9000"))
            },
        )
        assertEquals(emptyMap<String, String>(), observedHeaders)
    }

    @Test
    fun isUrlExtractionUsesCurrentContentAndRedirectWithoutFetchingItAsANewRequest() {
        var httpFetches = 0
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "url-extraction-context",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringReaderWithContent = { _, content ->
                assertEquals("<html/>", content)
                "../chapter/2"
            },
            ruleStringListReaderWithContent = { _, content ->
                assertEquals("<html/>", content)
                listOf("../chapter/1", "../chapter/2")
            },
            baseUrlReader = { "https://example.com/base/" },
            redirectUrlReader = { "https://example.com/login/dir/page" },
            httpGet = { url, _ ->
                httpFetches++
                app.badcat.engine.SourceHttpResponse(200, url, body = "unused")
            },
        )
        assertEquals(
            "https://example.com/login/chapter/2",
            java.getString("url", "<html/>", true),
        )
        assertEquals(
            listOf("https://example.com/login/chapter/1", "https://example.com/login/chapter/2"),
            java.getStringList("url", "<html/>", true).toList(),
        )
        assertEquals(0, httpFetches)
    }

    @Test
    fun setRedirectUrlUpdatesTheUrlBaseUsedByUrlExtraction() {
        val store = InMemorySourceScriptKeyValueStore
        var redirectUrl = "https://example.com/old/page"
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "redirect-context-source",
            store = store,
            ruleStringReader = { "../chapter/1" },
            redirectUrlReader = { redirectUrl },
            redirectUrlWriter = { redirectUrl = it },
        )
        assertEquals(URL("https://example.com/login/index.html"), java.setRedirectUrl("https://example.com/login/index.html"))
        assertEquals("https://example.com/chapter/1", java.getString("url", null, true))
        assertEquals(URL(redirectUrl), java.setRedirectUrl("data:text/html,ignored"))
    }

    @Test
    fun absoluteUrlExtractionDoesNotRequireAnExistingRedirectBase() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "absolute-url-context",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringReader = { "https://cdn.example.com/chapter/1" },
        )
        assertEquals(
            "https://cdn.example.com/chapter/1",
            java.getString("url", null, true),
        )
    }

    @Test
    fun invalidAndDataRedirectUrlsPreserveThePreviousRedirectContext() {
        var redirect = "https://example.com/current/page"
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "redirect-fallback",
            store = InMemorySourceScriptKeyValueStore,
            redirectUrlReader = { redirect },
            redirectUrlWriter = { redirect = it },
        )
        assertEquals(URL(redirect), java.setRedirectUrl("not a valid URL"))
        assertEquals(URL(redirect), java.setRedirectUrl("data:text/html,hello"))
        assertEquals(URL("https://example.com/next"), java.setRedirectUrl("https://example.com/next"))
        assertEquals("https://example.com/next", redirect)
    }

    @Test
    fun setContentRejectsNullLikePinnedAnalyzeRule() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "null-content",
            store = InMemorySourceScriptKeyValueStore,
        )
        val failure = runCatching { java.setContent(null as Any?, null) }.exceptionOrNull()
        assertTrue(failure is AssertionError)
    }

    @Test
    fun emptyGetStringListEntryResolvesAgainstRedirectUrlLikeAnalyzeRule() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "empty-url-list-context",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringListReaderWithContent = { _, _ -> listOf("") },
            baseUrlReader = { "https://example.com/base/" },
            redirectUrlReader = { "https://example.com/redirect/page" },
        )
        assertEquals(
            listOf("https://example.com/redirect/page"),
            java.getStringList("url", "<html/>", true).toList(),
        )
    }

    @Test
    fun emptyUrlExtractionFallsBackToBaseUrlRatherThanRedirectUrl() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "empty-url-context",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringReader = { "" },
            baseUrlReader = { "https://example.com/base/" },
            redirectUrlReader = { "https://example.com/redirect/" },
        )
        assertEquals("https://example.com/base/", java.getString("url", null, true))
    }

    @Test
    fun inheritedRuleContextMutatorsUpdateTheLiveSourceParserState() {
        val store = InMemorySourceScriptKeyValueStore
        var currentContent = ""
        var currentBaseUrl = "https://example.com/original"
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "rule-context-source",
            store = store,
            ruleStringReader = { "content=$currentContent;rule=$it;base=$currentBaseUrl" },
            ruleStringReaderWithContent = { rule, content -> "content=$content;rule=$rule;base=$currentBaseUrl" },
            contentWriter = { currentContent = it },
            currentContentReader = { currentContent },
            baseUrlWriter = { if (!it.isNullOrBlank()) currentBaseUrl = it },
            baseUrlReader = { currentBaseUrl },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "rule-context-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("rule-context-source", store),
        )

        val facade = bridge.setContent("<html>login</html>", "https://example.com/login")
        assertEquals("<html>login</html>", facade.content())
        assertEquals("https://example.com/login", currentBaseUrl)
        assertEquals("https://example.com/next", facade.setBaseUrl("https://example.com/next").let { currentBaseUrl })
        assertEquals(facade, facade.setBaseUrl("https://example.com/next"))
        assertEquals(
            "content=<html>login</html>;rule=title;base=https://example.com/next",
            bridge.getString("title", null, false),
        )
    }

    @Test
    fun sourceAndCacheCapabilitiesRemainSourceScoped() {
        val first = bridge("source-A")
        val second = bridge("source-B")
        first.putVariable("session-A")
        first.cachePutMemory("result", "A")
        assertEquals("session-A", first.sourceVariable())
        assertEquals("", second.sourceVariable())
        assertEquals("A", first.cacheGetFromMemory("result"))
        assertEquals(null, second.cacheGetFromMemory("result"))
        assertNotNull(first.sourceDescriptorJson())
    }

    @Test
    fun sourceLoginAndLegacyKeyValueMethodsAreBackedByTheSameSourceStore() {
        val first = bridge("source-A")
        val second = bridge("source-B")
        assertEquals("stored", first.sourcePut("custom", "stored"))
        assertEquals("stored", first.sourceGet("custom"))
        assertEquals("", second.sourceGet("custom"))
        assertTrue(first.putLoginInfo("{\"account\":\"a\"}"))
        assertEquals("{\"account\":\"a\"}", first.loginInfo())
        assertEquals(null, second.loginInfo())
        first.login()
        val nativeSource = SourceBrowserSourceJavascriptInterface(first, "source-A-capability")
        assertEquals("source-A", first.sourceKey())
        assertEquals("stored", nativeSource.get("source-A-capability", "custom"))
        assertTrue(nativeSource.putLoginInfo("source-A-capability", """{"account":"a"}"""))
    }
    @Test
    fun sourceAndJavaExposeSourceScopedCookiesAndConfirmedOpenUrl() {
        val store = InMemorySourceScriptKeyValueStore
        val opened = mutableListOf<SourceOpenUrlRequest>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "browser-source",
            store = store,
            cookieReader = { url ->
                if (url == "https://login.example/") "sid=abc; theme=dark" else ""
            },
            openUrlConfirmer = { request -> opened += request },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "browser-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("browser-source", store),
        )
        val sourceInterface = SourceBrowserSourceJavascriptInterface(bridge, "browser-capability")

        assertEquals("sid=abc; theme=dark", bridge.getCookie("https://login.example/"))
        assertEquals("dark", bridge.getCookie("https://login.example/", "theme"))
        assertTrue(SourceBrowserJavaJavascriptInterface::class.java.declaredMethods.any { it.name == "getCookie" })
        assertTrue(SourceBrowserJavaJavascriptInterface::class.java.declaredMethods.any { it.name == "openUrl" })
        assertEquals("abc", sourceInterface.getCookie("browser-capability", "https://login.example/", "sid"))
        sourceInterface.openUrl("browser-capability", "https://example.com/import", "text/html")
        assertEquals(1, opened.size)
        assertEquals("https://example.com/import", opened.single().uri)
        assertEquals("text/html", opened.single().mimeType)
    }

    @Test
    fun inheritedUiAndThemeOperationsUseTheConnectedTypedHost() {
        val store = InMemorySourceScriptKeyValueStore
        var openedVideo: List<Any?>? = null
        val uiCalls = mutableListOf<List<Any?>>()
        val host = object : SourceBrowserDialogHostPort {
            override suspend fun showBrowserDialog(request: SourceBrowserDialogRequest) = Unit
            override suspend fun confirmOpenUrl(request: SourceOpenUrlRequest) = Unit
            override suspend fun searchBook(sourceId: String, bookType: Int, key: String, searchScope: String?) {
                uiCalls += listOf("search", sourceId, bookType, key, searchScope)
            }
            override suspend fun addBook(sourceId: String, bookUrl: String) {
                uiCalls += listOf("add", sourceId, bookUrl)
            }
            override suspend fun showPhoto(sourceId: String, sourceKey: String, src: String) {
                uiCalls += listOf("photo", sourceId, sourceKey, src)
            }
            override suspend fun open(
                sourceId: String,
                sourceKey: String,
                bookType: Int,
                name: String,
                url: String?,
                title: String?,
                origin: String?,

            ) {
                uiCalls += listOf("open", sourceId, sourceKey, bookType, name, url, title, origin)

            }
            override suspend fun openVideoPlayer(sourceKey: String, url: String, title: String, isFloat: Boolean?) {
                openedVideo = listOf(sourceKey, url, title, isFloat)
            }
            override suspend fun getReadBookConfig() = "reader-config"
            override suspend fun getThemeMode() = "2"
            override suspend fun getThemeConfig() = "theme-config"
        }
        val java = RhinoSafeSourceJavaExtensions(sourceId = "host-source", store = store)
        val source = RhinoSourceLoginExtensions(
            sourceId = "host-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("host-source", store),
            uiHost = host,
            sourceId = "host-source",
            sourceKey = "source-key",
            bookType = 1,
        )

        assertEquals("reader-config", bridge.getReadBookConfig())
        assertEquals("2", bridge.getThemeMode())
        assertEquals("theme-config", bridge.getThemeConfig())
        bridge.searchBook("keyword", "scope")
        bridge.addBook("https://example.com/book/1")
        bridge.showPhoto("https://example.com/cover.jpg")
        bridge.open("rss", "https://example.com/rss/1", "RSS title", "rss-origin")
        assertEquals(
            listOf(
                listOf("search", "host-source", 1, "keyword", "scope"),
                listOf("add", "host-source", "https://example.com/book/1"),
                listOf("photo", "host-source", "source-key", "https://example.com/cover.jpg"),
                listOf("open", "host-source", "source-key", 1, "rss", "https://example.com/rss/1", "RSS title", "rss-origin"),
            ),
            uiCalls,
        )
        bridge.openVideoPlayer("https://example.com/video.m3u8", "title", true)
        assertEquals(
            listOf("source-key", "https://example.com/video.m3u8", "title", true),
            openedVideo,
        )
    }

    @Test
    fun inheritedRssUiMethodsFailExplicitlyWhenNoNativeUiHostIsConnected() {
        val bridge = bridge("source-A")
        assertTrue(runCatching { bridge.searchBook("book", null) }.exceptionOrNull() is UnsupportedOperationException)
        assertTrue(runCatching { bridge.addBook("https://example.com/book/1") }.exceptionOrNull() is UnsupportedOperationException)
        assertTrue(runCatching { bridge.showPhoto("https://example.com/image.jpg") }.exceptionOrNull() is UnsupportedOperationException)
        assertTrue(runCatching { bridge.open("rss", null, null, null) }.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun unsupportedPinnedOperationsFailExplicitly() {
        val error = runCatching {
            kotlinx.coroutines.runBlocking { bridge("source-A").dispatch("notImplementedAwait", emptyList()) }
        }.exceptionOrNull()
        assertTrue(error is UnsupportedOperationException)
    }
    @Test
    fun bridgeCapabilityValidationRejectsWrongTokensAndClosedDialogs() {
        requireSourceBridgeCapability("per-dialog-secret", "per-dialog-secret", active = true)
        assertTrue(runCatching {
            requireSourceBridgeCapability("per-dialog-secret", "wrong-secret", active = true)
        }.isFailure)
        assertTrue(runCatching {
            requireSourceBridgeCapability("per-dialog-secret", "per-dialog-secret", active = false)
        }.isFailure)
    }

    @Test
    fun sourceCacheAndBasicInterfacesRejectLateCallsAfterDialogDismissal() {
        val bridge = bridge("source-lifecycle")
        val active = AtomicBoolean(true)
        val capability = "lifecycle-capability"
        val source = SourceBrowserSourceJavascriptInterface(bridge, capability, active)
        val cache = SourceBrowserCacheJavascriptInterface(bridge, capability, active)
        var closeCount = 0
        var orientationCount = 0
        val basic = SourceBrowserBasicJavascriptInterface(
            close = { closeCount++ },
            orientation = { orientationCount++ },
            capability = capability,
            active = active,
        )

        source.put(capability, "before-close", "kept")
        cache.put(capability, "before-close", "kept", 0)

        // Invalid capabilities must be rejected while the dialog is active,
        // before source/cache mutations or native UI callbacks can run.
        assertTrue(runCatching { source.put("wrong-capability", "after-close", "blocked") }.isFailure)
        assertTrue(runCatching { source.putLoginInfo("wrong-capability", """{"late":true}""") }.isFailure)
        assertTrue(runCatching { cache.put("wrong-capability", "after-close", "blocked", 0) }.isFailure)
        assertTrue(runCatching { cache.delete("wrong-capability", "before-close") }.isFailure)
        assertTrue(runCatching { basic.lockOrientation("wrong-capability", "landscape") }.isFailure)
        assertTrue(runCatching { basic.onCloseRequested("wrong-capability") }.isFailure)

        // A valid capability still reaches the intended native operations.
        basic.lockOrientation(capability, "landscape")
        basic.onCloseRequested(capability)
        assertEquals(1, orientationCount)
        assertEquals(1, closeCount)

        active.set(false)
        assertTrue(runCatching { source.put(capability, "after-close", "blocked") }.isFailure)
        assertTrue(runCatching { source.putLoginInfo(capability, """{"late":true}""") }.isFailure)
        assertTrue(runCatching { cache.put(capability, "after-close", "blocked", 0) }.isFailure)
        assertTrue(runCatching { cache.delete(capability, "before-close") }.isFailure)
        assertTrue(runCatching { basic.lockOrientation(capability, "portrait") }.isFailure)
        assertTrue(runCatching { basic.onCloseRequested(capability) }.isFailure)

        assertEquals("kept", bridge.sourceGet("before-close"))
        assertEquals("", bridge.sourceGet("after-close"))
        assertEquals("kept", bridge.cacheGet("before-close"))
        assertEquals(null, bridge.cacheGet("after-close"))
        assertEquals(1, orientationCount)
        assertEquals(1, closeCount)
    }

    @Test
    fun inheritedJsExtensionHelpersDelegateToTheSourceScopedRuntime() {
        val bridge = bridge("api-source")
        assertEquals("SGVsbG8=", bridge.base64Encode("Hello"))
        assertEquals("Hello", bridge.base64Decode("SGVsbG8="))
        assertEquals("6869", bridge.hexEncodeToString("hi"))
        assertEquals("hi", bridge.hexDecodeToString("6869"))
        assertEquals("繁体中文", bridge.t2s("繁體中文"))
        assertEquals("第10章", bridge.toNumChapter("第十章"))
        assertTrue(bridge.randomUUID().matches(Regex("^[0-9a-fA-F-]{36}$")))
        assertTrue(runCatching { bridge.getThemeMode() }.exceptionOrNull() is UnsupportedOperationException)
    }


    @Test
    fun requestDispatchPreservesWebViewExtractionArgumentsAndBounds() {
        val store = InMemorySourceScriptKeyValueStore
        val observed = mutableListOf<SourceWebViewRequest>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "webview-dispatch-source",
            store = store,
            webViewExecutor = { request ->
                observed += request
                SourceWebViewResponse(
                    requestedUrl = request.url,
                    finalUrl = "https://example.com/final",
                    body = "rendered-body",
                )
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "webview-dispatch-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("webview-dispatch-source", store),
        )

        val html = "<main>book content</main>"
        val url = "https://example.com/start"
        val script = "document.querySelector('main').textContent"
        assertEquals(
            "rendered-body",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("webViewAwait", listOf(html, url, script, "true"))
            },
        )
        assertEquals(
            "rendered-body",
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("webViewGetSourceAwait", listOf(html, url, script, "chapter", "true", "1250"))
            },
        )

        assertEquals(2, observed.size)
        assertEquals("webview-dispatch-source", observed[0].sourceId)
        assertEquals(html, observed[0].html)
        assertEquals(url, observed[0].url)
        assertEquals(script, observed[0].javascript)
        assertTrue(observed[0].cacheFirst)
        assertEquals(null, observed[0].sourceRegex)
        assertEquals("chapter", observed[1].sourceRegex)
        assertEquals(1250L, observed[1].delayMillis)
        assertTrue(observed[1].cacheFirst)

        val invalidDelay = runCatching {
            kotlinx.coroutines.runBlocking {
                bridge.dispatch("webViewGetSourceAwait", listOf(html, url, script, "chapter", "false", "60001"))
            }
        }.exceptionOrNull()
        assertTrue(invalidDelay is IllegalArgumentException)
    }

    @Test
    fun webViewRunScopeCopiesBookAndChapterJsonAsReadOnlyPlainObjects() {
        val scope = kotlinx.coroutines.runBlocking {
            createWebViewRunScope(
                java = "java-api",
                source = "source-api",
                cache = "cache-api",
                cookie = "cookie-api",
                baseUrl = "https://example.com/base",
                content = "",
                key = "",
                page = null,
                rule = "",
                bookJson = """{"name":"Novel","nested":{"author":"A"},"items":["one","two"]}""",
                chapterJson = """{"title":"Chapter 1","index":1}""",
            )
        }
        assertEquals(
            "Novel|A|two|Chapter 1|undefined",
            RhinoScriptEngine.eval(
                "book.name + '|' + book.nested.author + '|' + book.items[1] + '|' + chapter.title + '|' + typeof book.getClass",
                scope,
            ),
        )
    }

    @Test
    fun webViewRunScopeExposesOnlySafeScalarRuleContext() {
        val scope = kotlinx.coroutines.runBlocking {
            createWebViewRunScope(
                java = "java-api",
                source = "source-api",
                cache = "cache-api",
                cookie = "cookie-api",
                baseUrl = "https://example.com/base",
                content = "current content",
                key = "keyword",
                page = 3,
                rule = "chapter rule",
                bookJson = null,
                chapterJson = null,
            )
        }
        val result = RhinoScriptEngine.eval(
            "typeof book + '|' + typeof chapter + '|' + (book === null) + '|' + (chapter === null) + '|' + result + '|' + src + '|' + key + '|' + page + '|' + rule + '|' + typeof sourceApi + '|' + java + '|' + source + '|' + cache + '|' + cookie + '|' + baseUrl",
            scope,
        )
        assertEquals(
            "object|object|true|true|null|current content|keyword|3|chapter rule|undefined|java-api|source-api|cache-api|cookie-api|https://example.com/base",
            result,
        )
    }


    @Test
    fun connectAwaitParsesTimeoutUsingThePinnedIntRange() {
        val store = InMemorySourceScriptKeyValueStore
        val observedTimeouts = mutableListOf<Long?>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "connect-timeout-source",
            store = store,
            httpRequestWithTimeout = { _, url, _, _, timeout ->
                observedTimeouts += timeout
                app.badcat.engine.SourceHttpResponse(200, url, body = "ok")
            },
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "connect-timeout-source",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = store,
        )
        val bridge = RhinoSourceBrowserDialogBridge(
            java,
            source,
            RhinoSourceCacheExtensions("connect-timeout-source", store),
        )

        kotlinx.coroutines.runBlocking {
            bridge.dispatch("connectAwait", listOf("https://example.com/a", "{}", "1234"))
            bridge.dispatch("connectAwait", listOf("https://example.com/b", "{}", "2147483648"))
        }

        assertEquals(listOf(1_234L, null), observedTimeouts)
    }

    @Test
    fun basicScriptExposesOrientationAndCloseHelpersForEveryNavigation() {
        val names = SourceBrowserBridgeNames.create()
        val script = names.basicScript()

        assertTrue(script.contains("""window["${names.basic}"]"""))
        assertTrue(script.contains("nativeBasic.lockOrientation(\"${names.capability}\", String(orientation))"))
        assertTrue(script.contains("nativeBasic.lockOrientation(\"${names.capability}\", 'unlock')"))
        assertTrue(script.contains("nativeBasic.onCloseRequested(\"${names.capability}\")"))
    }
}
