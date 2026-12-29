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
    fun webBookUsesOptionalRawResponseAndLegacyFallbackInOneSourceScope() {
        val webBook = File("app/src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val jsSourceBook = File("app/src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val jsSourceEngine = File("app/src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt").readText()
        val branchStart = webBook.indexOf("if (bookSource.isJsSource())", webBook.indexOf("suspend fun getContentAwait"))
        val jsBranch = webBook.substring(branchStart)
        val hookStart = jsSourceBook.indexOf("suspend fun getContentOrRawResponseAwait")
        val hookEnd = jsSourceBook.indexOf("    /**\n     * 批量正文", hookStart)
        val hook = jsSourceBook.substring(hookStart, hookEnd)
        val dispatchStart = jsSourceEngine.indexOf("internal fun callOptionalFunctionOrFallback(")
        val dispatchEnd = jsSourceEngine.indexOf("internal data class OptionalCallResult", dispatchStart)
        val dispatch = jsSourceEngine.substring(dispatchStart, dispatchEnd)

        assertTrue(hookEnd > hookStart)
        assertTrue(!jsSourceBook.contains("suspend fun getContentAwait("))
        assertTrue(!jsSourceBook.contains("import io.legado.app.help.book.BookHelp"))
        assertTrue(hook.contains("callOptionalFunctionOrFallback"))
        assertTrue(hook.contains("\"getContentResponse\""))
        assertTrue(hook.contains("\"getContent\""))
        assertTrue(hook.contains("allowRawResponse"))
        assertTrue(jsBranch.contains("getContentOrRawResponseAwait"))
        assertTrue(jsBranch.contains("ChapterContentResult.RawNovelHtml"))
        assertTrue(jsBranch.contains("ChapterContentResult.LegacyText"))
        assertTrue(!jsBranch.contains("JsSourceBook.getContentAwait("))
        assertTrue(jsBranch.indexOf("BookContent.analyzeJsRawNovelContent") < jsBranch.indexOf("BookHelp.saveContent"))
        assertTrue(webBook.substring(0, branchStart).contains("BookHelp.contentSaveToken"))
        assertTrue(dispatch.contains("val scope = buildScope(args)"))
        assertTrue(dispatch.contains("ScriptableObject.getProperty(scope, optionalName)"))
        assertTrue(dispatch.contains("ScriptableObject.getProperty(scope, selectedName)"))
        assertTrue(dispatch.indexOf("val scope = buildScope(args)") < dispatch.indexOf("compile(callExpr).eval(scope, coroutineContext)"))
    }

    @Test
    fun jsBatchCacheRemainsLegacyTextAndDoesNotImplyRawHtmlPprule() {
        val jsSourceBook = File("app/src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val jsExtensions = File("app/src/main/java/io/legado/app/help/JsExtensions.kt").readText()
        val batchContext = File("app/src/main/java/io/legado/app/model/BatchContentContext.kt").readText()
        val batchStart = jsSourceBook.indexOf("suspend fun getContentBatchAwait(")
        val batchEnd = jsSourceBook.indexOf("private inline fun logSummary", batchStart)
        val batch = jsSourceBook.substring(batchStart, batchEnd)

        assertTrue(batch.contains("callContentBatch"))
        assertTrue(jsExtensions.contains("fun cacheContent(chapter: Any?, content: String)"))
        assertTrue(jsExtensions.contains("batchContext.saveContent(identifier, content)"))
        assertTrue(batchContext.contains("fun saveContent(identifier: Any?, content: String)"))
        assertTrue(!batch.contains("getContentResponse"))
        assertTrue(!batchContext.contains("parseBadcatJsRawNovelHtmlResponse"))
    }

}
