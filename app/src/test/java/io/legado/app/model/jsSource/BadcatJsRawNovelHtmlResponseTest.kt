package io.legado.app.model.jsSource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BadcatJsRawNovelHtmlResponseTest {

    @Test
    fun acceptsOnlyVersionedRawHtmlWithFinalHttpUrl() {
        val parsed = parseBadcatJsRawNovelHtmlResponse(
            """{"protocol":"badcat.pprule.raw-html.v1","html":"<article>正文</article>","url":"https://reader.example/chapter/1"}"""
        )
        assertEquals("<article>正文</article>", parsed?.html)
        assertEquals("https://reader.example/chapter/1", parsed?.url)
    }

    @Test
    fun rejectsLegacyStringsUnknownProtocolAndUnsafeUrls() {
        assertNull(parseBadcatJsRawNovelHtmlResponse("普通正文"))
        assertNull(parseBadcatJsRawNovelHtmlResponse(
            """{"protocol":"other","html":"<p>x</p>","url":"https://reader.example/"}"""
        ))
        for (url in listOf("javascript:alert(1)", "file:///tmp/a", "https://user:pass@reader.example/a", "/relative/path")) {
            assertNull(parseBadcatJsRawNovelHtmlResponse(
                """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"$url"}"""
            ))
        }
    }

    @Test
    fun rejectsMissingFieldsBlankAndOversizedHtml() {
        assertNull(parseBadcatJsRawNovelHtmlResponse(
            """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>"}"""
        ))
        assertNull(parseBadcatJsRawNovelHtmlResponse(
            """{"protocol":"badcat.pprule.raw-html.v1","html":" ","url":"https://reader.example/"}"""
        ))
        val oversized = "x".repeat(BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS + 1)
        val json = """{"protocol":"badcat.pprule.raw-html.v1","html":${io.legado.app.utils.GSON.toJson(oversized)},"url":"https://reader.example/"}"""
        assertNull(parseBadcatJsRawNovelHtmlResponse(json))
    }

    @Test
    fun webBookUsesOptInResponseBeforeLegacyStringAndKeepsSingleCacheOwner() {
        val webBook = File("app/src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val jsSourceBook = File("app/src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val branchStart = webBook.indexOf("if (bookSource.isJsSource())", webBook.indexOf("suspend fun getContentAwait"))
        val jsBranch = webBook.substring(branchStart)
        val hookStart = jsSourceBook.indexOf("suspend fun getContentResponseAwait")
        val hookEnd = jsSourceBook.indexOf("suspend fun getContentAwait", hookStart)
        val hook = jsSourceBook.substring(hookStart, hookEnd)
        assertTrue(hook.contains("callOptionalFunction"))
        assertTrue(hook.contains("\"getContentResponse\""))
        assertTrue(hook.contains("if (!result.exists) return null"))
        assertTrue(jsBranch.indexOf("getContentResponseAwait") < jsBranch.indexOf("JsSourceBook.getContentAwait"))
        assertTrue(jsBranch.indexOf("BookContent.analyzeJsRawNovelContent") < jsBranch.indexOf("BookHelp.saveContent"))
        assertTrue(webBook.substring(0, branchStart).contains("BookHelp.contentSaveToken"))
    }
}
