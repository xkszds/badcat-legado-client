package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference
import app.badcat.client.resolveExplicitExploreSource
import app.badcat.client.explicitExploreOperations
import app.badcat.engine.BookSource
import app.badcat.engine.SourceSearchOperationKind

class SourceBrowserApiContractTest {
    @Test
    fun showBrowserPreservesOptionalArgumentsAndSourceContext() {
        val captured = AtomicReference<SourceBrowserDialogRequest?>()
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "https://example.com/source.json",
            sourceTag = "Example source",
            sourceType = 1,
            store = InMemorySourceScriptKeyValueStore,
            browserDialogLauncher = { captured.set(it) },
        )
        bridge.showBrowser("https://example.com/login", "<html/>", "window.preloaded=true", """{"state":6}""")
        val request = captured.get()!!
        assertEquals("Example source", request.sourceName)
        assertEquals(1, request.sourceType)
        assertEquals(0, request.bookType)
        assertEquals("<html/>", request.html)
        assertEquals("window.preloaded=true", request.preloadJs)
        assertEquals(6, request.config?.state)
        assertNull(request.mimeType)
    }

    @Test
    fun openUrlRequiresExplicitConfirmationAndPreservesMimeType() {
        val captured = AtomicReference<SourceOpenUrlRequest?>()
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "https://example.com/source.json",
            sourceTag = "Example source",
            store = InMemorySourceScriptKeyValueStore,
            openUrlConfirmer = { captured.set(it) },
        )
        bridge.openUrl("https://example.com/target", "text/html")
        assertEquals("text/html", captured.get()?.mimeType)
        assertEquals("Example source", captured.get()?.sourceName)
        assertEquals("https://example.com/target", captured.get()?.uri)
    }

    @Test
    fun sourceNavigationSuppressionPreventsBrowserLaunch() {
        var called = false
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "https://example.com/source.json",
            store = InMemorySourceScriptKeyValueStore,
            browserDialogLauncher = { called = true },
            sourceUiNavigationAllowed = { false },
        )
        bridge.showBrowser("https://example.com/login")
        assertTrue(!called)
    }

    @Test
    fun loginBrowserCarriesBookTypeAndCustomButtonKey() {
        val captured = AtomicReference<SourceBrowserDialogRequest?>()
        val bridge = RhinoSourceLoginExtensions(
            sourceId = "source-1",
            store = InMemorySourceLoginSessionStore,
            sourceKey = "https://example.com/source.json",
            bookType = 1,
            customButtonKey = "login-action",
            sourceName = "Example source",
            sourceType = 2,
            browserDialogLauncher = { captured.set(it) },
        )
        bridge.showBrowser("https://example.com/login")
        assertEquals(1, captured.get()?.bookType)
        assertEquals("login-action", captured.get()?.customButtonKey)
        assertEquals("Example source", captured.get()?.sourceName)
        assertEquals(2, captured.get()?.sourceType)
    }

    @Test
    fun rssOnlyRoutesUseThePinnedMissingRssSourceFallbackInBookSourceHost() {
        assertTrue(isBookSourceRssOnlyRoute("rss"))
        assertTrue(isBookSourceRssOnlyRoute("sort"))
        assertTrue(isBookSourceRssOnlyRoute("RSS"))
        assertTrue(isBookSourceRssOnlyRoute("SORT"))
        assertTrue(!isBookSourceRssOnlyRoute("search"))
        assertTrue(!isBookSourceRssOnlyRoute("login"))
        assertTrue(!isBookSourceRssOnlyRoute("explore"))
    }

    @Test
    fun explicitExploreUsesResolvedOriginAndFallsBackToCurrentSource() {
        val origin = BookSource(id = "origin", name = "Origin", baseUrl = "https://origin.example/")
        val current = BookSource(id = "current", name = "Current", baseUrl = "https://current.example/")
        val sources = listOf(origin, current)

        assertEquals("origin", resolveExplicitExploreSource(sources, "origin", "current")?.id)
        assertEquals("current", resolveExplicitExploreSource(sources, "stale-origin", "current")?.id)
        assertNull(resolveExplicitExploreSource(sources, "stale-origin", null))
    }

    @Test
    fun explicitExploreOperationIsLimitedToEnabledNovelSources() {
        val sources = listOf(
            BookSource(id = "novel", name = "Novel", baseUrl = "https://novel.example/"),
            BookSource(id = "comic", name = "Comic", baseUrl = "https://comic.example/", sourceType = 1),
            BookSource(id = "disabled", name = "Disabled", baseUrl = "https://disabled.example/", enabled = false),
        )

        val operations = explicitExploreOperations(sources)

        assertEquals(listOf("novel"), operations.map { it.source.id })
        assertTrue(operations.all { it.kind == SourceSearchOperationKind.EXPLORE })
    }
}
