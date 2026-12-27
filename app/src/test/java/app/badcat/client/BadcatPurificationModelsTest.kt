package app.badcat.client

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BadcatPurificationModelsTest {
    private val mark = BadcatAdMarkItem(
        host = "reader.example",
        urlPattern = "[1,2,3]",
        markRules = listOf("data-ad-container"),
    )

    @Test
    fun adMarkUsesExactHostAndRetainsOpaqueRuleValues() {
        assertTrue(mark.isValid())
        assertTrue(mark.appliesToHost("https://reader.example/book/1"))
        assertFalse(mark.appliesToHost("https://sub.reader.example/book/1"))
        assertTrue(mark.matchesUrl("https://reader.example/1/2/3/ad"))
        assertFalse(mark.matchesUrl("https://reader.example/1/2/4/ad"))
        assertEquals(listOf(mark), BadcatPurificationUrlPolicy.marksForUrl(
            "https://reader.example/1/2/3/ad",
            listOf(mark),
        ))
        assertTrue(mark.markRules.contains("data-ad-container"))
    }

    @Test
    fun adMarkCodecImportsOriginalNestedIssuedResponseAndExportsRoundTrip() {
        val original = """{
            "version": 7,
            "markItems": [
                {
                    "host": "https://reader.example/book/1",
                    "ruleItems": [
                        {"urlPattern": [1, 2, 3], "markRules": [".ad-card", "#sponsor"]},
                        {"urlPattern": [4, 5], "markRules": ["[data-ad-slot]"]}
                    ]
                }
            ],
            "adBlockJsInject": "window.untrustedServerScript = true;"
        }""".trimIndent()

        val imported = BadcatAdMarkJsonCodec.decode(original)
        assertEquals(
            listOf(
                BadcatAdMarkItem("reader.example", "[1,2,3]", listOf(".ad-card", "#sponsor")),
                BadcatAdMarkItem("reader.example", "[4,5]", listOf("[data-ad-slot]")),
            ),
            imported,
        )

        val exported = BadcatAdMarkJsonCodec.encode(imported)
        assertEquals(imported, BadcatAdMarkJsonCodec.decode(exported))
        val root = com.google.gson.JsonParser.parseString(exported).asJsonObject
        assertTrue(root.has("markItems"))
        assertFalse(root.has("adBlockJsInject"))
    }

    @Test
    fun adMarkCodecKeepsCompatibilityWithEarlierFlatExports() {
        val legacy = """[
            {"host":"reader.example","urlPattern":"[1,2,3]","markRules":[".ad-card"]}
        ]""".trimIndent()
        assertEquals(
            listOf(BadcatAdMarkItem("reader.example", "[1,2,3]", listOf(".ad-card"))),
            BadcatAdMarkJsonCodec.decode(legacy),
        )
    }

    @Test
    fun adMarkCreatesOneItemJsonPayloadPerVerifiedWebViewDeleteRule() {
        val grouped = mark.copy(markRules = listOf(".ad-card", "#sponsor"))
        assertEquals(
            listOf("""[".ad-card"]""", """["#sponsor"]"""),
            grouped.webViewDeleteCallbackPayloads(),
        )
    }

    @Test
    fun adMarkUrlPatternRequiresExactNonNegativeIntegers() {
        assertFalse(mark.copy(urlPattern = "[1.5,2,3]").isValid())
        assertFalse(mark.copy(urlPattern = "[-1,2,3]").isValid())
        assertFalse(mark.copy(urlPattern = "[2147483648]").isValid())
        assertTrue(mark.copy(urlPattern = "[1,2,3]").isValid())
        assertTrue(mark.copy(urlPattern = "[1e2,2,3]").isValid())
    }

    @Test
    fun adMarkMatcherRejectsNonWebSchemesAndKeepsExactHostSemantics() {
        assertFalse(mark.appliesToHost("file:///reader.example/1/2/3"))
        assertFalse(mark.appliesToHost("content://reader.example/1/2/3"))
        assertFalse(mark.appliesToHost("javascript:https://reader.example/1/2/3"))
        assertTrue(mark.appliesToHost("HTTPS://READER.EXAMPLE:8443/1/2/3"))
        assertFalse(mark.appliesToHost("https://reader.example.attacker.test/1/2/3"))
        assertFalse(mark.appliesToHost("https://user:password@reader.example/1/2/3"))
        assertFalse(mark.appliesToHost("https://attacker.test/reader.example/1/2/3"))
    }

    @Test
    fun badcatInjectionRequiresOriginalToggleAndNonBlankScript() {
        val disabled = BadcatPurificationSnapshot(
            webViewAdFilterEnabled = false,
            webViewInjectionScript = "window.badcatFilter = true;",
            adMarks = listOf(mark),
        )
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(disabled))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(disabled, "https://reader.example/book"))

        val enabled = disabled.copy(webViewAdFilterEnabled = true)
        assertEquals(
            "window.badcatFilter = true;",
            BadcatPurificationUrlPolicy.injectionForPage(enabled),
        )
        assertEquals(
            "window.badcatFilter = true;",
            BadcatPurificationUrlPolicy.injectionForPage(enabled, "https://reader.example/book"),
        )
        assertNull(
            BadcatPurificationUrlPolicy.injectionForPage(
                enabled.copy(webViewInjectionScript = " "),
                "https://reader.example/book",
            ),
        )
    }

    @Test
    fun injectionIsRejectedForLocalAndNonWebDocuments() {
        val enabled = BadcatPurificationSnapshot(
            webViewAdFilterEnabled = true,
            webViewInjectionScript = "window.badcatFilter = true;",
            adMarks = emptyList(),
        )
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "file:///data/user/0/app/page.html"))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "content://provider/page"))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "data:text/html,hello"))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "about:blank"))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "javascript:alert(1)"))
    }

    @Test
    fun invalidMarkRecordsAreNotSelectedForPage() {
        val invalid = mark.copy(urlPattern = "not-json")
        assertFalse(invalid.isValid())
        assertTrue(
            BadcatPurificationUrlPolicy.marksForUrl(
                "https://reader.example/book/1",
                listOf(invalid),
            ).isEmpty(),
        )
    }

    @Test
    fun injectionRejectsOversizedScriptsAndMalformedPageUrls() {
        val enabled = BadcatPurificationSnapshot(
            webViewAdFilterEnabled = true,
            webViewInjectionScript = "x".repeat(BadcatPurificationUrlPolicy.MAX_SCRIPT_CHARS + 1),
            adMarks = emptyList(),
        )
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "not a url"))
        assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, "file:///tmp/page.html"))
    }
    @Test
    fun injectionRejectsMalformedAuthoritiesAndCredentialBearingUrls() {
        val enabled = BadcatPurificationSnapshot(
            webViewAdFilterEnabled = true,
            webViewInjectionScript = "window.badcatFilter = true;",
            adMarks = emptyList(),
        )
        listOf(
            "https:///missing-host/page",
            "https://user:password@reader.example/page",
            "http://",
            "https://reader.example:invalid/page",
        ).forEach { url ->
            assertNull(BadcatPurificationUrlPolicy.injectionForPage(enabled, url))
        }
        assertEquals(
            "window.badcatFilter = true;",
            BadcatPurificationUrlPolicy.injectionForPage(enabled, "https://reader.example/page"),
        )
    }

    @Test
    fun webViewFallbackIsRequiredOnlyWhenEnabledPageInjectionCanRun() {
        val enabled = BadcatPurificationSnapshot(
            webViewAdFilterEnabled = true,
            webViewInjectionScript = "window.badcatFilter = true;",
            adMarks = emptyList(),
        )
        assertTrue(BadcatPurificationUrlPolicy.requiresWebViewForPage(enabled, "https://reader.example/chapter"))
        assertFalse(BadcatPurificationUrlPolicy.requiresWebViewForPage(enabled, "file:///reader/chapter"))
        assertFalse(BadcatPurificationUrlPolicy.requiresWebViewForPage(enabled, "content://reader/chapter"))
        assertFalse(BadcatPurificationUrlPolicy.requiresWebViewForPage(enabled.copy(webViewAdFilterEnabled = false), "https://reader.example/chapter"))
        assertFalse(BadcatPurificationUrlPolicy.requiresWebViewForPage(enabled.copy(webViewInjectionScript = null), "https://reader.example/chapter"))
    }

    @Test
    fun nativeReaderKeepsDomPurificationOnTheWebViewFallbackPath() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val schedule = activity.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun ")
        assertTrue(schedule.indexOf("if (!::pageReaderView.isInitialized) return") < schedule.indexOf("requiresWebViewForUrl"))
        assertTrue(schedule.contains("webViewPurificationAdapter.requiresWebViewForUrl(currentChapterUrl)"))
        assertTrue(schedule.contains("restorePendingNativeFallbackViewportIfReady()"))
        assertTrue(schedule.indexOf("requiresWebViewForUrl") < schedule.indexOf("ReaderCssDocument.nativeCss"))

        val adapter = File("src/main/java/app/badcat/client/runtime/BadcatPurificationCoordinator.kt").readText()
        assertTrue(adapter.contains("fun requiresWebViewForUrl(pageUrl: String): Boolean"))
        assertTrue(adapter.contains("BadcatPurificationUrlPolicy.requiresWebViewForPage(coordinator.snapshot(), pageUrl)"))
    }


    @Test
    fun webViewPurificationUsesTheActualChapterUrlNotTheSyntheticDocumentBase() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("latestReaderSourceUrl = currentChapterUrl"))
        assertTrue(activity.contains("webViewPurificationAdapter.onPageFinished("))
        assertTrue(activity.contains("val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()"))
        assertTrue(activity.contains("restoreLegacyReaderPageFinished(view, url, documentVersion, hostDocumentGeneration)"))
        assertTrue(activity.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertFalse(activity.contains("restoreLegacyReaderPageFinished(view, url, documentVersion)"))
        assertTrue(activity.contains("legacyReaderWebViewHost.evaluateJavascript(script, callback)"))
        assertFalse(activity.contains("webViewPurificationAdapter.onPageFinished(view, url.orEmpty())"))
    }


    @Test
    fun webViewDeleteCallbackPayloadEscapesOpaqueRuleTextAsJson() {
        val mark = mark.copy(markRules = listOf("selector\"quoted\nnext"))
        assertEquals(
            listOf("[\"selector\\\"quoted\\nnext\"]"),
            mark.webViewDeleteCallbackPayloads(),
        )
    }


}
