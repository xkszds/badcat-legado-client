package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference
import app.badcat.client.resolveExplicitExploreSource
import app.badcat.client.explicitExploreOperations
import app.badcat.client.resolveBookSourceLoginTarget
import app.badcat.client.classifyBookSourceLoginRoute
import app.badcat.client.mergeSourceRequestCookieHeaders
import app.badcat.client.sourcePhotoRequestContext
import app.badcat.client.SourceLoginRouteKind
import app.badcat.engine.BookSource
import app.badcat.engine.SourceSearchOperationKind

class SourceBrowserApiContractTest {
    @Test
    fun readerConfigProjectionUsesOnlyPinnedReadTipFieldsBackedByBadcatSettings() {
        assertEquals(
            mapOf("tipHeaderLeft" to 2, "tipHeaderRight" to 0, "tipFooterRight" to 6),
            badcatReadBookConfigCompat(
                showTime = true,
                showBattery = false,
                showProgress = true,
                progressMode = "pages",
            ),
        )
        assertEquals(
            mapOf("tipHeaderLeft" to 0, "tipHeaderRight" to 3, "tipFooterRight" to 5),
            badcatReadBookConfigCompat(
                showTime = false,
                showBattery = true,
                showProgress = true,
                progressMode = "percent",
            ),
        )
        val supportedConfig = badcatReadBookConfigCompat(true, true, false, "pages")
        assertEquals(
            mapOf("tipHeaderLeft" to 2, "tipHeaderRight" to 3, "tipFooterRight" to 0),
            supportedConfig,
        )
        val serialized = com.google.gson.JsonParser.parseString(
            com.google.gson.Gson().toJson(supportedConfig),
        ).asJsonObject
        assertEquals(setOf("tipHeaderLeft", "tipHeaderRight", "tipFooterRight"), serialized.keySet())
    }

    @Test
    fun themeModeProjectionUsesPinnedLegadoEnumValues() {
        assertEquals("1", badcatThemeModeCompat(isDark = false))
        assertEquals("2", badcatThemeModeCompat(isDark = true))
    }

    @Test
    fun themeConfigProjectionUsesPinnedThemeConfigSchemaAndActualColors() {
        val config = badcatThemeConfigCompat(
            isNightTheme = true,
            primaryColor = 0xFF010203.toInt(),
            accentColor = 0xFF040506.toInt(),
            backgroundColor = 0xFF070809.toInt(),
            bottomBackground = 0xFF0A0B0C.toInt(),
        )
        assertEquals(
            setOf(
                "themeName", "isNightTheme", "primaryColor", "accentColor",
                "backgroundColor", "bottomBackground", "transparentNavBar",
                "backgroundImgPath", "backgroundImgBlur",
            ),
            config.keys,
        )
        assertEquals("Badcat Dark", config["themeName"])
        assertEquals("#010203", config["primaryColor"])
        assertEquals("#040506", config["accentColor"])
        assertEquals("#070809", config["backgroundColor"])
        assertEquals("#0A0B0C", config["bottomBackground"])
        assertEquals(false, config["transparentNavBar"])
        assertNull(config["backgroundImgPath"])
        assertEquals(0, config["backgroundImgBlur"])

        val serialized = com.google.gson.JsonParser.parseString(
            com.google.gson.Gson().toJson(config),
        ).asJsonObject
        assertEquals(
            setOf(
                "themeName", "isNightTheme", "primaryColor", "accentColor",
                "backgroundColor", "bottomBackground", "transparentNavBar", "backgroundImgBlur",
            ),
            serialized.keySet(),
        )
    }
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

    @Test
    fun loginRouteResolvesCurrentSourceOrExactOriginLikePinnedLegado() {
        val current = BookSource(id = "current", name = "Current", baseUrl = "https://current.example/")
        val other = BookSource(id = "other", name = "Other", baseUrl = "https://other.example/")
        val sources = listOf(current, other)

        assertEquals("current", resolveBookSourceLoginTarget(sources, "current", null)?.id)
        assertEquals("current", resolveBookSourceLoginTarget(sources, "current", "current")?.id)
        assertEquals("other", resolveBookSourceLoginTarget(sources, "current", "other")?.id)
        assertNull(resolveBookSourceLoginTarget(sources, "current", "missing"))
    }

    @Test
    fun loginRouteSelectsV2LegacyWebViewLegacyFormAndUnavailableSources() {
        assertEquals(
            SourceLoginRouteKind.LOGIN_UI_V2,
            classifyBookSourceLoginRoute(
                BookSource(
                    id = "v2",
                    name = "V2",
                    baseUrl = "https://v2.example/",
                    loginUi = """{"version":2}""",
                    loginUrl = "function login() {}",
                ),
            ),
        )
        assertEquals(
            SourceLoginRouteKind.LEGACY_WEB_VIEW,
            classifyBookSourceLoginRoute(
                BookSource(id = "web", name = "Web", baseUrl = "https://web.example/", loginUrl = "/login"),
            ),
        )
        assertEquals(
            SourceLoginRouteKind.LEGACY_FORM,
            classifyBookSourceLoginRoute(
                BookSource(id = "form", name = "Form", baseUrl = "https://form.example/", loginUi = """[{"name":"user"}]"""),
            ),
        )
        assertEquals(
            SourceLoginRouteKind.UNAVAILABLE,
            classifyBookSourceLoginRoute(
                BookSource(id = "none", name = "None", baseUrl = "https://none.example/"),
            ),
        )
    }

    @Test
    fun sourceRequestCookieHeadersMergeByNameWithLoginHeaderPrecedence() {
        assertEquals(
            "sid=login; theme=dark; token=1",
            mergeSourceRequestCookieHeaders(
                baseCookieHeader = "sid=old; theme=dark",
                overlayCookieHeader = "sid=login; token=1",
            ),
        )
    }

    @Test
    fun sourcePhotoRequestContextCarriesSourceAndLoginSession() {
        val source = BookSource(
            id = "photo-source",
            name = "Photo source",
            baseUrl = "https://reader.example/",
            header = """{"User-Agent":"source-agent","Referer":"https://reader.example/home","Cookie":"source=1"}""",
        )
        val context = sourcePhotoRequestContext(
            source = source,
            cookieJarHeader = "sid=jar; theme=dark",
            storedLoginHeader = """{"Cookie":"sid=login; auth=1","X-Login":"token"}""",
            defaultUserAgent = "default-agent",
        )

        assertEquals("source-agent", context.userAgent)
        assertEquals("sid=login; theme=dark; auth=1", context.cookieHeader)
        assertEquals("https://reader.example/home", context.headers["Referer"])
        assertEquals("token", context.headers["X-Login"])
        assertNull(context.headers["Cookie"])
        assertNull(context.headers["User-Agent"])
    }

    @Test
    fun sourcePhotoRequestContextUsesDefaultUserAgentWhenSourceHasNone() {
        val source = BookSource(id = "photo-source", name = "Photo source", baseUrl = "https://reader.example/")
        val context = sourcePhotoRequestContext(source, "", null, "default-agent")

        assertEquals("default-agent", context.userAgent)
        assertEquals("", context.cookieHeader)
    }

    @Test
    fun sourcePhotoRequestContextRejectsOversizedUserAgent() {
        val source = BookSource(
            id = "photo-source",
            name = "Photo source",
            baseUrl = "https://reader.example/",
            header = """{"User-Agent":"${"x".repeat(2_049)}"}""",
        )
        val context = sourcePhotoRequestContext(source, "", null, "default-agent")

        assertEquals("default-agent", context.userAgent)
    }
}
