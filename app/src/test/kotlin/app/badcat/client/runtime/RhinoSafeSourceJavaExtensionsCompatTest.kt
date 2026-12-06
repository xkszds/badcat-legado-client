package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNull
import app.badcat.engine.SourceHttpResponse
import org.junit.Test

class RhinoSafeSourceJavaExtensionsCompatTest {
    private val extensions = RhinoSafeSourceJavaExtensions(
        sourceId = "https://headers.example/",
        store = InMemorySourceScriptKeyValueStore,
    )

    @Test
    fun connectResponsePreservesNullBodyForAbsentHttpEntity() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "str-response-null-body",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, url, _, _, _ ->
                SourceHttpResponse(
                    statusCode = 204,
                    finalUrl = url,
                    body = "",
                    bodyPresent = false,
                )
            },
        )

        assertNull(java.connect("https://example.com/no-content").body())
    }

    @Test
    fun timeFormatUTCUsesRawMillisecondOffsetAndSimpleDateFormatPatterns() {
        assertEquals(
            "1970-01-01 01:00:00",
            extensions.timeFormatUTC(0L, "yyyy-MM-dd HH:mm:ss", 3_600_000),
        )
        assertEquals(
            "1969-12-31 19:00:00",
            extensions.timeFormatUTC(0L, "yyyy-MM-dd HH:mm:ss", -18_000_000),
        )
    }

    @Test
    fun timeFormatUTCPropagatesInvalidSimpleDateFormatPattern() {
        assertThrows(IllegalArgumentException::class.java) {
            extensions.timeFormatUTC(0L, "yyyy-MM-dd 'broken", 0)
        }
    }

    @Test
    fun batchContextMatchesPinnedUpstreamDefaultOutsideBatchExecution() {
        org.junit.Assert.assertNull(extensions.getBatchContext())
    }

    @Test
    fun cacheContentFailsExplicitlyWhenNoBatchContextIsInstalled() {
        val error = assertThrows(IllegalStateException::class.java) {
            extensions.cacheContent(mapOf("index" to 1), "chapter text")
        }
        assertEquals(
            "java.cacheContent can only be called in a batch content rule",
            error.message,
        )
    }

    @Test
    fun inheritedRefreshMethodsDispatchTheirCorrespondingHostEvents() {
        val events = mutableListOf<String>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "refresh-events",
            store = InMemorySourceScriptKeyValueStore,
            refreshBookInfoAction = { events += "book-info" },
            refreshBookTocAction = { events += "book-toc" },
            refreshContentAction = { events += "content" },
        )
        java.refreshBookInfo()
        java.refreshBookToc()
        java.refreshContent()
        assertEquals(listOf("book-info", "book-toc", "content"), events)
    }

    @Test
    fun sourceNavigationContextMatchesPinnedUpstreamDefault() {
        assertEquals(kotlin.coroutines.EmptyCoroutineContext, extensions.getSourceNavigationContext())
    }

    @Test
    fun ajaxUrlCollectionMaterializationStopsAtConfiguredLimit() {
        var consumed = 0
        val unbounded = Iterable {
            generateSequence { consumed++; "https://example/$consumed" }.iterator()
        }
        assertThrows(IllegalArgumentException::class.java) {
            boundedAjaxUrlValues(unbounded, maxUrls = 20, maxJsonChars = 1024)
        }
        assertEquals(21, consumed)
    }

    @Test
    fun ajaxUrlCollectionsBoundIndividualAndAggregateUrlLengths() {
        assertThrows(IllegalArgumentException::class.java) {
            boundedAjaxUrlValues(listOf("x".repeat(16 * 1024 + 1)), 20, 64 * 1024)
        }
        assertThrows(IllegalArgumentException::class.java) {
            boundedAjaxUrlValues(listOf("x".repeat(16 * 1024), "y".repeat(16 * 1024),
                "z".repeat(16 * 1024), "w".repeat(16 * 1024), "v"), 20, 64 * 1024)
        }
    }

    @Test
    fun ajaxUrlJsonInputIsBoundedBeforeParsing() {
        assertThrows(IllegalArgumentException::class.java) {
            boundedAjaxUrlValues(" ".repeat(1025), maxUrls = 20, maxJsonChars = 1024)
        }
        assertEquals(
            listOf("https://one.example/", "https://two.example/"),
            boundedAjaxUrlValues("""["https://one.example/","https://two.example/"]""", 20, 1024),
        )
    }

    @Test
    fun ajaxTestAllMapsNestedTransportCausesToUpstreamErrorCodes() {
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-test-nested-cause-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, _, _, _, _ ->
                throw IllegalStateException("gateway wrapper", java.net.SocketTimeoutException("read timed out"))
            },
        )
        val response = guarded.ajaxTestAll(listOf("https://example.com/"), timeout = 100).single()
        assertEquals(-2, response.callTime())
    }

    @Test
    fun ajaxTestAllBoundsCyclicTransportCauseTraversal() {
        val first = IllegalStateException("first")
        val second = IllegalArgumentException("second")
        first.initCause(second)
        second.initCause(first)
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-test-cyclic-cause-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, _, _, _, _ -> throw first },
        )
        val response = guarded.ajaxTestAll(listOf("https://example.com/"), timeout = 100).single()
        assertEquals(-7, response.callTime())
    }

    @Test
    fun legacyAjaxRejectsOversizedUrlBeforeCallingTransport() {
        var called = false
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            ajaxRequest = { called = true; "unexpected" },
        )
        val result = guarded.ajax("https://example.com/" + "a".repeat(16 * 1024))
        assertEquals(false, called)
        org.junit.Assert.assertTrue(result.orEmpty().contains("per-URL character limit"))
    }

    @Test
    fun ajaxPreservesNullableSuccessfulBodiesAndReturnsErrorTextOnFailure() {
        val emptyBody = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-null-body",
            store = InMemorySourceScriptKeyValueStore,
            ajaxRequest = { null },
        )
        assertEquals(null, emptyBody.ajax("https://example.com/empty"))

        val failedRequest = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-error-body",
            store = InMemorySourceScriptKeyValueStore,
            ajaxRequest = { throw IllegalStateException("network failed") },
        )
        org.junit.Assert.assertTrue(
            failedRequest.ajax("https://example.com/failure").orEmpty().contains("network failed"),
        )
    }

    @Test
    fun legacyHttpGetRejectsOversizedUrlBeforeCallingTransport() {
        var called = false
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "get-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpGet = { _, _ -> called = true; throw AssertionError("must not call transport") },
        )
        assertThrows(IllegalArgumentException::class.java) {
            guarded.get("https://example.com/" + "a".repeat(16 * 1024))
        }
        assertEquals(false, called)
    }

    @Test
    fun selectorUrlOverloadsResolveSelectedLinksWithoutStartingNetworkRequests() {
        var calls = 0
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "selector-url-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpGet = { _, _ -> calls++; throw AssertionError("selector helpers must not call transport") },
            ruleStringReaderWithContent = { _, _ -> "/chapter/1" },
            ruleStringListReaderWithContent = { _, _ -> listOf("/chapter/1", "https://cdn.example/2") },
            baseUrlReader = { "https://example.com/catalog/index.html" },
        )
        assertEquals(
            "https://example.com/chapter/1",
            guarded.getString("a@href", "<a href='/chapter/1'>chapter</a>", true),
        )
        assertEquals(
            listOf("https://example.com/chapter/1", "https://cdn.example/2"),
            guarded.getStringList("a@href", "<a href='/chapter/1'>chapter</a>", true).toList(),
        )
        assertEquals(0, calls)
    }

    @Test
    fun connectRejectsOversizedUrlBeforeCallingTransport() {
        var called = false
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "connect-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, _, _, _, _ ->
                called = true
                throw AssertionError("must not call transport")
            },
        )
        val response = guarded.connect("https://example.com/" + "a".repeat(16 * 1024))
        assertEquals(false, called)
        org.junit.Assert.assertTrue(response.body().orEmpty().contains("16 KiB character limit"))
    }

    @Test
    fun downloadFileRejectsOversizedUrlBeforeCallingTransport() {
        var called = false
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "download-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpGet = { _, _ -> called = true; throw AssertionError("must not call transport") },
        )
        assertThrows(IllegalArgumentException::class.java) {
            guarded.downloadFile("https://example.com/" + "a".repeat(16 * 1024))
        }
        assertEquals(false, called)
    }

    @Test
    fun cacheFileRejectsOversizedUrlBeforeCacheLookupOrTransport() {
        var called = false
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "cache-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpGet = { _, _ -> called = true; throw AssertionError("must not call transport") },
        )
        assertThrows(IllegalArgumentException::class.java) {
            guarded.cacheFile("https://example.com/" + "a".repeat(16 * 1024))
        }
        assertEquals(false, called)
    }

    @Test
    fun sourceConcurrencyKeysDoNotAliasWhenIdsAndNamesContainAtSigns() {
        val first = RhinoSafeSourceJavaExtensions(
            sourceId = "a@b",
            store = InMemorySourceScriptKeyValueStore,
        )
        val second = RhinoSafeSourceJavaExtensions(
            sourceId = "a",
            store = InMemorySourceScriptKeyValueStore,
        )

        assertEquals(0, first.tick("c"))
        assertEquals(0, second.tick("b@c"))
        assertEquals(1, first.tick("c"))
        assertEquals(1, second.tick("b@c"))
    }

    @Test
    fun parseJsRequestHeadersAcceptsNullAndReturnsEmptyMap() {
        assertEquals(emptyMap<String, String>(), extensions.parseJsRequestHeaders(null))
    }

    @Test
    fun parseJsRequestHeadersAcceptsMapsAndStringifiesScalarValues() {
        assertEquals(
            mapOf("X-Count" to "3", "X-Enabled" to "true"),
            extensions.parseJsRequestHeaders(mapOf("X-Count" to 3, "X-Enabled" to true)),
        )
    }

    @Test
    fun parseJsRequestHeadersAcceptsJsonObjects() {
        assertEquals(
            mapOf("Accept" to "application/json", "X-Page" to "2"),
            extensions.parseJsRequestHeaders("""{"Accept":"application/json","X-Page":2}"""),
        )
    }

    @Test
    fun parseJsRequestHeadersBoundsCountAndValueSizes() {
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders((0..100).associate { "X-$it" to "v" })
        }
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders(mapOf("X-Large" to "v".repeat(8 * 1024 + 1)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders(" ".repeat(32 * 1024 + 1))
        }
    }

    @Test
    fun parseJsRequestHeadersRejectsInvalidJsonAndUnsupportedTypes() {
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders("[1,2]")
        }
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders("{invalid")
        }
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders("""{"X-Test":null}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            extensions.parseJsRequestHeaders(42)
        }
    }

    @Test
    fun analyzeRuleFacadePreservesSelectorAndMutationMethodsAcrossChaining() {
        var currentContent = ""
        var currentBaseUrl: String? = null
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-rule-facade",
            store = InMemorySourceScriptKeyValueStore,
            contentWriter = { currentContent = it },
            currentContentReader = { currentContent },
            baseUrlWriter = { currentBaseUrl = it },
            baseUrlReader = { currentBaseUrl },
            ruleStringReader = { rule -> if (rule == "title") "title &amp; current" else "$rule:current" },
            ruleStringReaderWithContent = { rule, content ->
                if (rule == "href") "https://cdn.example.com/item.html" else "$rule:$content"
            },
            ruleStringListReaderWithContent = { rule, content -> listOf("$rule:$content", "second:$content") },
            ruleElementReaderWithContent = { rule, content ->
                app.badcat.engine.LegadoSourceElement(
                    "<div data-rule=\"$rule\"><span>$content</span></div>",
                )
            },
            ruleElementsReaderWithContent = { rule, content ->
                app.badcat.engine.LegadoSourceElementList(
                    listOf(app.badcat.engine.LegadoSourceElement("<span>$rule:$content</span>")),
                )
            },
        )

        val facade = java.setContent("<main>first</main>", "https://example.com/first/")
        assertEquals("<main>first</main>", facade.content())
        assertEquals("title:<main>first</main>", facade.getString("title"))
        assertEquals("title & current", facade.getString("title", true))
        assertEquals("title:<aside/>", facade.getString("title", "<aside/>"))
        assertEquals(
            "https://cdn.example.com/item.html",
            facade.getString("href", "<main>first</main>", true),
        )
        assertEquals(
            listOf("links:<main>first</main>", "second:<main>first</main>"),
            com.google.gson.JsonParser.parseString(facade.getStringList("links")).asJsonArray.map { it.asString },
        )
        assertEquals(
            listOf("links:<aside/>", "second:<aside/>"),
            com.google.gson.JsonParser.parseString(facade.getStringList("links", "<aside/>")).asJsonArray.map { it.asString },
        )
        assertEquals(
            listOf("links:<aside/>", "second:<aside/>"),
            com.google.gson.JsonParser.parseString(facade.getStringList("links", "<aside/>", false)).asJsonArray.map { it.asString },
        )
        val element = facade.getElement("item")
        assertEquals("item", element.attr("data-rule"))
        assertEquals("<main>first</main>", element.selectFirst("span")?.text())
        val elements = facade.getElements("items")
        assertEquals(1, elements.size())
        assertEquals("items:<main>first</main>", elements.first()?.text())
        assertEquals("items:<main>first</main>", elements.get(0).text())
        assertEquals("[0]", elements.toArray())

        val sameFacade = facade.setBaseUrl("https://example.com/next/")
        assertEquals(true, sameFacade === facade)
        val updatedFacade = facade.setContent("<main>second</main>", "https://example.com/second/")
        assertEquals(true, updatedFacade === facade)
        assertEquals("<main>second</main>", facade.content())
        assertEquals("title:<main>second</main>", facade.getString("title"))

        java.setContent("<main>third</main>", "https://example.com/third/")
        assertEquals("<main>third</main>", facade.content())
        assertEquals("title:<main>third</main>", facade.getString("title"))

        facade.setContent("<main>fourth</main>")
        assertEquals("<main>fourth</main>", facade.content())
        assertEquals("title:<main>fourth</main>", facade.getString("title"))
    }

    @Test
    fun analyzeRuleStringListPreservesNullForNullOrEmptyRules() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-rule-null-list",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringListReaderWithContent = { rule, _ ->
                if (rule == "no-match") emptyList() else listOf("matched")
            },
        )
        val facade = java.setContent("<main/>", "https://example.com/")

        assertEquals("null", facade.getStringList(null))
        assertEquals("null", facade.getStringList(""))
        assertEquals("[]", facade.getStringList("no-match"))
        assertEquals("""["matched"]""", facade.getStringList("matches"))
    }

    @Test
    fun analyzeRuleFacadeAndNestedElementReferencesRejectCallsAfterDialogTeardown() {
        var active = true
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-rule-facade-lifecycle",
            store = InMemorySourceScriptKeyValueStore,
            ruleElementReaderWithContent = { rule, content ->
                app.badcat.engine.LegadoSourceElement("<div data-rule=\"$rule\">$content</div>")
            },
            ruleElementsReaderWithContent = { rule, content ->
                app.badcat.engine.LegadoSourceElementList(
                    listOf(app.badcat.engine.LegadoSourceElement("<span>$rule:$content</span>")),
                )
            },
        )
        val facade = java.setContent("<main>active</main>", "https://example.com/")
            .guardedBy { check(active) { "WebView bridge is closed" } }
        val element = facade.getElement("item")
        val elements = facade.getElements("items")

        active = false
        assertThrows(IllegalStateException::class.java) { facade.getString("title") }
        assertThrows(IllegalStateException::class.java) { element.text() }
        assertThrows(IllegalStateException::class.java) { elements.size() }
    }

    @Test
    fun analyzeRuleElementAndListWrappersExposeOnlyAnnotatedSafeMethods() {
        val elementMethods = RhinoSourceElementJavascriptFacade::class.java.declaredMethods
            .filter { it.name !in setOf("ensureActive", "wrap", "wrapList") }
        val listMethods = RhinoSourceElementListJavascriptFacade::class.java.declaredMethods
            .filter { it.name !in setOf("ensureActive", "wrap") }
        assertEquals(true, elementMethods.isNotEmpty())
        assertEquals(true, elementMethods.all {
            it.isAnnotationPresent(android.webkit.JavascriptInterface::class.java)
        })
        assertEquals(true, listMethods.isNotEmpty())
        assertEquals(true, listMethods.all {
            it.isAnnotationPresent(android.webkit.JavascriptInterface::class.java)
        })
    }
}
