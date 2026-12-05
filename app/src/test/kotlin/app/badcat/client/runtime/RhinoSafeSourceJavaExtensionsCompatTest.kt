package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoSafeSourceJavaExtensionsCompatTest {
    private val extensions = RhinoSafeSourceJavaExtensions(
        sourceId = "https://headers.example/",
        store = InMemorySourceScriptKeyValueStore,
    )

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
        org.junit.Assert.assertTrue(result.contains("per-URL character limit"))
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
    fun selectorUrlOverloadsRejectOversizedUrlBeforeCallingTransport() {
        var calls = 0
        val guarded = RhinoSafeSourceJavaExtensions(
            sourceId = "selector-url-limit-fixture",
            store = InMemorySourceScriptKeyValueStore,
            httpGet = { _, _ -> calls++; throw AssertionError("must not call transport") },
        )
        val oversized = "https://example.com/" + "a".repeat(16 * 1024)
        assertThrows(IllegalArgumentException::class.java) {
            guarded.getString("title", oversized, true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            guarded.getStringList("title", oversized, true)
        }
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
        org.junit.Assert.assertTrue(response.body().contains("16 KiB character limit"))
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
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-rule-facade",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringReaderWithContent = { rule, content ->
                if (rule == "href") "https://cdn.example.com/$content" else "$rule:$content"
            },
            ruleStringListReaderWithContent = { rule, content -> listOf("$rule:$content", "second:$content") },
            ruleElementReaderWithContent = { rule, content ->
                app.badcat.engine.LegadoSourceElement("<a data-rule=\"$rule\">$content</a>")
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
        assertEquals("https://cdn.example.com/<main>first</main>", facade.getString("href", true))
        assertEquals(
            listOf("links:<main>first</main>", "second:<main>first</main>"),
            facade.getStringList("links"),
        )
        assertEquals("item", facade.getElement("item").attr("data-rule"))
        assertEquals("items:<main>first</main>", facade.getElements("items").first()?.text())

        val sameFacade = facade.setBaseUrl("https://example.com/next/")
        assertEquals(true, sameFacade === facade)
        val updatedFacade = facade.setContent("<main>second</main>", "https://example.com/second/")
        assertEquals(true, updatedFacade === facade)
        assertEquals("<main>second</main>", facade.content())
        assertEquals("title:<main>second</main>", facade.getString("title"))
    }
}
