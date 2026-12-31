package io.legado.app.model.jsSource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import org.htmlunit.corejs.javascript.ConsString
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.VarScope
import kotlin.coroutines.CoroutineContext
import java.io.File
import java.io.Reader
import java.io.StringReader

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
    fun rejectsOversizedSingleEnvelopeBeforeJsonParsing() {
        val prefix = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://reader.example/","padding":""" + 34.toChar()
        val padded = prefix + "x".repeat(BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS + 1) + "\"}"
        assertTrue(padded.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS)
        assertNull(parseBadcatJsRawNovelHtmlResponse(padded))

        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        val lengthGuard = parser.indexOf("json.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS")
        val singleStreamingParse = parser.indexOf("parseBadcatJson(json, coroutineContext)", lengthGuard)
        val batchLengthGuard = parser.indexOf("json.length > 64 * 1024 * 1024")
        val batchStreamingParse = parser.indexOf("return parseBadcatJson(json, coroutineContext)", batchLengthGuard)
        assertTrue(lengthGuard >= 0)
        assertTrue(singleStreamingParse > lengthGuard)
        assertTrue(batchLengthGuard >= 0)
        assertTrue(batchStreamingParse > batchLengthGuard)
        assertTrue(!parser.contains("GSON.fromJson(reader, JsonObject::class.java)"))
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
    fun rejectsOverlongFinalUrlsAndOutOfRangeHttpPortsForSingleAndBatchResponses() {
        val tooLongUrl = "https://reader.example/" +
            "a".repeat(BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS)
        val invalidUrls = listOf(
            tooLongUrl,
            "https://reader.example:0/chapter",
            "https://reader.example:65536/chapter",
        )
        invalidUrls.forEach { url ->
            val single = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson(url)}}"""
            assertNull(parseBadcatJsRawNovelHtmlResponse(single))

            val batch = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson(url)}}]}"""
            assertNull(parseBadcatJsRawNovelHtmlBatchResponse(batch))
        }
        val boundaryUrl = "https://reader.example:65535/chapter"
        val boundary = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson(boundaryUrl)}}"""
        assertEquals(boundaryUrl, parseBadcatJsRawNovelHtmlResponse(boundary)?.url)
    }

    @Test
    fun typedBatchEntryPointPairsWithMaxBatchSizeAndKeepsLegacyCompatibility() {
        JsSourceConfig.validateBatchFunctionPairing(
            maxBatchSize = 10,
            hasLegacyBatchFunction = false,
            hasTypedBatchFunction = true,
        )
        JsSourceConfig.validateBatchFunctionPairing(
            maxBatchSize = 10,
            hasLegacyBatchFunction = true,
            hasTypedBatchFunction = false,
        )
        JsSourceConfig.validateBatchFunctionPairing(
            maxBatchSize = 10,
            hasLegacyBatchFunction = true,
            hasTypedBatchFunction = true,
        )

        val configSource = File("src/main/java/io/legado/app/model/jsSource/JsSourceConfig.kt").readText()
        assertTrue(configSource.contains("getContentBatchResponse"))
        assertTrue(configSource.contains("validateBatchFunctionPairing("))
    }

    @Test
    fun typedBatchFunctionWithoutMaxBatchSizeIsRejected() {
        val failure = runCatching {
            JsSourceConfig.validateBatchFunctionPairing(
                maxBatchSize = null,
                hasLegacyBatchFunction = false,
                hasTypedBatchFunction = true,
            )
        }.exceptionOrNull()
        assertTrue(failure is io.legado.app.exception.NoStackTraceException)
        assertTrue(failure?.message.orEmpty().contains("config.maxBatchSize"))
    }

    @Test
    fun maxBatchSizeWithoutEitherBatchFunctionIsRejected() {
        val failure = runCatching {
            JsSourceConfig.validateBatchFunctionPairing(
                maxBatchSize = 10,
                hasLegacyBatchFunction = false,
                hasTypedBatchFunction = false,
            )
        }.exceptionOrNull()
        assertTrue(failure is io.legado.app.exception.NoStackTraceException)
        assertTrue(failure?.message.orEmpty().contains("getContentBatchResponse"))
    }

    @Test
    fun acceptsTypedBatchRawHtmlOnlyWithUniqueExplicitChapterIdentities() {
        val parsed = parseBadcatJsRawNovelHtmlBatchResponse(
            """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":7,"bookUrl":"book://one","html":"<article>A</article>","url":"https://reader.example/a"},{"chapterIndex":8,"bookUrl":"book://one","html":"<article>B</article>","url":"https://reader.example/b"}]}"""
        )
        assertEquals(listOf(7, 8), parsed?.map { it.chapterIndex })
        assertEquals("book://one", parsed?.first()?.bookUrl)
        assertEquals("https://reader.example/b", parsed?.last()?.response?.url)
    }

    @Test
    fun rejectsOversizedBatchItemBeforeAnySingleEnvelopeRebuild() {
        val oversizedHtml = "x".repeat(BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS + 1)
        val batch = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":${io.legado.app.utils.GSON.toJson(oversizedHtml)},"url":"https://reader.example/chapter"}]}"""
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(batch))

        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        val batchStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlBatchResponse(")
        val batchEnd = parser.indexOf("\n}\n", batchStart)
        val batchParser = parser.substring(batchStart, batchEnd)
        val itemStart = parser.indexOf("private fun readBadcatJsonBatchItem(")
        val itemEnd = parser.indexOf("\n}\n", itemStart)
        val itemParser = parser.substring(itemStart, itemEnd)
        assertTrue(batchStart >= 0)
        assertTrue(parser.contains("createBadcatJsRawNovelHtmlResponse(resolvedHtml, resolvedUrl, coroutineContext)"))
        assertTrue(!batchParser.contains("GSON.toJson(itemEnvelope)"))
        val itemSizeGuard = itemParser.indexOf("resolvedHtml.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS")
        val itemBlankScan = itemParser.indexOf("isBadcatResponseBlank(resolvedHtml, coroutineContext)", itemSizeGuard)
        assertTrue(itemSizeGuard >= 0)
        assertTrue(itemBlankScan > itemSizeGuard)
        val sharedStart = parser.indexOf("private fun createBadcatJsRawNovelHtmlResponse(")
        val sharedEnd = parser.indexOf("\n}", sharedStart)
        val shared = parser.substring(sharedStart, sharedEnd)
        assertTrue(shared.indexOf("html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS") < shared.indexOf("isBadcatResponseBlank(html, coroutineContext)"))
        assertTrue(shared.indexOf("rawUrl.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS") < shared.indexOf("isBadcatResponseBlank(rawUrl, coroutineContext)"))
        assertTrue(itemParser.indexOf("it.length <= 4096") < itemParser.indexOf("it.isNotBlank()"))
    }

    @Test
    fun batchJsonRejectsExcessEntriesBeforeMaterializingTheWholeArray() {
        val item = """{"chapterIndex":1,"bookUrl":"book://one","html":"x","url":"https://reader.example/a"}"""
        val entries = List(BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS + 1) { index ->
            item.replace("\"chapterIndex\":1", "\"chapterIndex\":$index")
        }
        val json = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[${entries.joinToString(",")}]}"""
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(json))

        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        val batchStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlBatchResponse(")
        val batchEnd = parser.indexOf("\n}\n", batchStart)
        val batch = parser.substring(batchStart, batchEnd)
        val countGuard = batch.indexOf("items.size >= BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS")
        val itemParse = batch.indexOf("readBadcatJsonBatchItem(reader, coroutineContext)")
        assertTrue(countGuard >= 0)
        assertTrue(itemParse > countGuard)
        assertTrue(!batch.contains("JsonArray"))
        assertTrue(!batch.contains("parseBadcatJsonObject"))
    }

    @Test
    fun rejectsMalformedDuplicateOrOversizedBatchResponses() {
        val duplicate = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":7,"bookUrl":"book://one","html":"a","url":"https://reader.example/a"},{"chapterIndex":7,"bookUrl":"book://one","html":"b","url":"https://reader.example/b"}]}"""
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(duplicate))
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(
            """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":7,"bookUrl":"book://other","html":"a","url":"javascript:alert(1)"}]}"""
        ))
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(
            """{"protocol":"other","chapters":[]}"""
        ))
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(
            """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":7.5,"bookUrl":"book://one","html":"a","url":"https://reader.example/a"}]}"""
        ))
        val tooLarge = "x".repeat(BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS + 1)
        val oversized = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":7,"bookUrl":"book://one","html":${io.legado.app.utils.GSON.toJson(tooLarge)},"url":"https://reader.example/a"}]}"""
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(oversized))
    }

    @Test
    fun typedBatchResponseRunsPpruleBeforeTokenOwnedSaveAndLegacyAbiRemainsString() {
        val jsSourceBook = File("src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val jsSourceEngine = File("src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt").readText()
        val batchContext = File("src/main/java/io/legado/app/model/BatchContentContext.kt").readText()
        val extensions = File("src/main/java/io/legado/app/help/JsExtensions.kt").readText()
        val bookContent = File("src/main/java/io/legado/app/model/webBook/BookContent.kt").readText()
        val webBook = File("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val start = jsSourceBook.indexOf("suspend fun getContentBatchAwait(")
        val end = jsSourceBook.indexOf("private inline fun logSummary", start)
        val batch = jsSourceBook.substring(start, end)
        assertTrue(batch.contains("getContentBatchResponse"))
        assertTrue(batch.contains("parseBadcatJsRawNovelHtmlBatchResponse"))
        val missingFunctionStart = batch.indexOf("if (!call.exists)")
        val missingFunctionEnd = batch.indexOf("else if (call.rawResponse)", missingFunctionStart)
        val missingFunctionBranch = batch.substring(missingFunctionStart, missingFunctionEnd)
        assertTrue(missingFunctionStart >= 0)
        assertTrue(missingFunctionEnd > missingFunctionStart)
        assertTrue(!missingFunctionBranch.contains("return chapters"))
        val contextCloseIndex = batch.indexOf("batchContext.close()")
        val postCloseCancellationCheck = batch.indexOf("coroutineContext.ensureActive()", contextCloseIndex)
        val missingChaptersIndex = batch.indexOf("batchContext.missingChapters()", postCloseCancellationCheck)
        assertTrue(contextCloseIndex >= 0)
        assertTrue(postCloseCancellationCheck > contextCloseIndex)
        assertTrue(missingChaptersIndex > postCloseCancellationCheck)
        assertTrue(batch.contains("resolveChapter(item.chapterIndex, item.bookUrl)"))
        assertTrue(batch.indexOf("BookContent.analyzeJsRawNovelContent") < batch.indexOf("saveTypedRawResponseContent"))
        assertTrue(batch.contains("saveTypedRawResponseContents(extracted)"))
        assertTrue(batch.indexOf("BookContent.analyzeJsRawNovelContent") < batch.indexOf("saveTypedRawResponseContents(extracted)"))
        assertTrue(batch.indexOf("saveTypedRawResponseContents(extracted)") < batch.indexOf("batchContext.close()"))
        assertTrue(!batch.contains("if (!batchContext.saveTypedRawResponseContent"))
        val batchDispatchStart = jsSourceEngine.indexOf("internal fun callContentBatch(")
        val batchDispatchEnd = jsSourceEngine.indexOf("    /** 调用顶层函数", batchDispatchStart)
        val batchDispatch = jsSourceEngine.substring(batchDispatchStart, batchDispatchEnd)
        assertTrue(batchDispatch.indexOf("val scope = buildScope(args)") < batchDispatch.indexOf("this.batchContext = batchContext"))
        assertTrue(batchDispatch.indexOf("ScriptableObject.getProperty(scope, selectedName)") < batchDispatch.indexOf("this.batchContext = batchContext"))
        assertTrue(batchDispatch.indexOf("this.batchContext = batchContext") < batchDispatch.indexOf("batchContext.enableTypedRawResponseMode()"))
        assertTrue(batchDispatch.indexOf("batchContext.enableTypedRawResponseMode()") < batchDispatch.indexOf("compile(callExpr).eval(scope, coroutineContext)"))
        assertTrue(jsSourceEngine.contains("rawResponse = typedExists"))
        assertTrue(batchContext.contains("private val batchBookUrl: String = book.bookUrl"))
        assertTrue(batchContext.contains("private val batchSourceUrl: String = bookSource.bookSourceUrl"))
        assertTrue(batchContext.contains("fun resolveChapter(chapterIndex: Int, bookUrl: String)"))
        assertTrue(batchContext.contains("fun enableTypedRawResponseMode()"))
        assertTrue(batchContext.contains("fun saveTypedRawResponseContent"))
        assertTrue(batchContext.contains("fun saveTypedRawResponseContents("))
        val typedCommitStart = batchContext.indexOf("fun saveTypedRawResponseContents(")
        val typedCommitEnd = batchContext.indexOf("    /** Legacy Legado cacheContent path", typedCommitStart)
        val typedCommit = batchContext.substring(typedCommitStart, typedCommitEnd)
        assertTrue(typedCommit.indexOf("coroutineContext.ensureActive()") < typedCommit.indexOf("prepared.forEach"))
        assertTrue(typedCommit.contains("typedContentSaver("))
        assertTrue(typedCommit.contains("savedIndexes.add(item.index)"))
        assertTrue(!typedCommit.substring(typedCommit.indexOf("prepared.forEach")).contains("ensureActive()"))
        assertTrue(extensions.contains("fun cacheContent(chapter: Any?, content: String)"))
        assertTrue(extensions.contains("batchContext.saveContent(identifier, content)"))
        val batchSaverStart = batchContext.indexOf("fun saveTypedRawResponseContents(")
        val batchSaverEnd = batchContext.indexOf("\n    /** Legacy Legado cacheContent path", batchSaverStart)
        val batchSaver = batchContext.substring(batchSaverStart, batchSaverEnd)
        assertTrue(bookContent.contains("bookSource.getContentRule().replaceRegex"))
        assertTrue(bookContent.contains("analyzeRule.setContent(response.html, response.url)"))
        assertTrue(bookContent.contains("analyzeRule.getString(replaceRegex, content)"))
        assertTrue(jsSourceBook.contains("BookContent.analyzeJsRawNovelContent(source, book, chapter, item.response)"))
        assertTrue(webBook.contains("BookContent.analyzeJsRawNovelContent(bookSource, book, bookChapter, chapterResult.response)"))
        assertTrue(!batchSaver.contains("applyContentReplace("))
        assertTrue(batchContext.contains("val replaced = applyContentReplace(chapterForSave, content)"))
    }

    @Test
    fun webBookUsesOptionalRawResponseAndLegacyFallbackInOneSourceScope() {
        val webBook = File("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val jsSourceBook = File("src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val jsSourceEngine = File("src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt").readText()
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
        assertTrue(hook.contains("callOptionalRawFunctionOrFallback"))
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
    fun legacyBatchCacheAbiRemainsStringAndTypedResponseIsSeparate() {
        val jsSourceBook = File("src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val jsExtensions = File("src/main/java/io/legado/app/help/JsExtensions.kt").readText()
        val batchContext = File("src/main/java/io/legado/app/model/BatchContentContext.kt").readText()
        val batchStart = jsSourceBook.indexOf("suspend fun getContentBatchAwait(")
        val batchEnd = jsSourceBook.indexOf("private inline fun logSummary", batchStart)
        val batch = jsSourceBook.substring(batchStart, batchEnd)

        assertTrue(batch.contains("callContentBatch"))
        assertTrue(jsExtensions.contains("fun cacheContent(chapter: Any?, content: String)"))
        assertTrue(jsExtensions.contains("batchContext.saveContent(identifier, content)"))
        assertTrue(batchContext.contains("fun saveContent(identifier: Any?, content: String)"))
        assertTrue(!batch.contains("getContentResponse"))
        assertTrue(batch.contains("getContentBatchResponse"))
        assertTrue(!batchContext.contains("parseBadcatJsRawNovelHtmlResponse"))
    }

    @Test
    fun parsesTypedSingleResponseObjectWithoutJsonRoundTrip() {
        val cx = Context.enter()
        val value = try {
            val scope = cx.initStandardObjects()
            typedSingleResponseObject(cx, scope, BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL, "<article>正文</article>", "https://reader.example/chapter/1")
        } finally {
            Context.exit()
        }
        val parsed = parseBadcatJsRawNovelHtmlResponseValue(value, null)
        assertEquals("<article>正文</article>", parsed?.html)
        assertEquals("https://reader.example/chapter/1", parsed?.url)
    }

    @Test
    fun parsesTypedBatchObjectAndRejectsOversizedFieldsBeforeSerialization() {
        val cx = Context.enter()
        val values = try {
            val scope = cx.initStandardObjects()
            val valid = typedBatchResponseObject(cx, scope, listOf(
                Triple(7, "<p>A</p>", "https://reader.example/a"),
                Triple(8, "<p>B</p>", "https://reader.example/b"),
            ))
            val oversized = typedSingleResponseObject(
                cx, scope, BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL,
                "x".repeat(BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS + 1), "https://reader.example/a",
            )
            valid to oversized
        } finally {
            Context.exit()
        }
        val parsed = parseBadcatJsRawNovelHtmlBatchResponseValue(values.first, null)
        assertEquals(listOf(7, 8), parsed?.map { it.chapterIndex })
        assertNull(parseBadcatJsRawNovelHtmlResponseValue(values.second, null))
    }

    @Test
    fun typedJsDispatchPreservesRawObjectsUntilBoundedParser() {
        val engine = File("src/main/java/io/legado/app/model/jsSource/JsSourceEngine.kt").readText()
        val book = File("src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()
        val dispatchStart = engine.indexOf("internal fun callContentBatch(")
        val dispatchEnd = engine.indexOf("    /** 调用顶层函数", dispatchStart)
        val dispatch = engine.substring(dispatchStart, dispatchEnd)
        assertTrue(dispatch.contains("if (typedExists) raw else normalizeJsResult(raw, coroutineContext)"))
        assertTrue(engine.contains("callOptionalRawFunctionOrFallback"))
        assertTrue(book.contains("parseBadcatJsRawNovelHtmlResponseValue(result.rawValue, coroutineContext)"))
        assertTrue(book.contains("parseBadcatJsRawNovelHtmlBatchResponseValue(call.value, coroutineContext)"))
    }


    @Test
    fun batchResponseParsingStopsWhenOwningCoroutineIsCancelled() {
        val json = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":"<p>A</p>","url":"https://reader.example/a"}]}"""
        val cancelledJob = Job().also { it.cancel() }

        val jsonFailure = runCatching {
            parseBadcatJsRawNovelHtmlBatchResponse(json, cancelledJob)
        }.exceptionOrNull()
        assertTrue(jsonFailure is CancellationException)

        val cx = Context.enter()
        val typedValue = try {
            val scope = cx.initStandardObjects()
            typedBatchResponseObject(cx, scope, listOf(
                Triple(1, "<p>A</p>", "https://reader.example/a"),
            ))
        } finally {
            Context.exit()
        }
        val typedFailure = runCatching {
            parseBadcatJsRawNovelHtmlBatchResponseValue(typedValue, cancelledJob)
        }.exceptionOrNull()
        assertTrue(typedFailure is CancellationException)
    }

    @Test
    fun batchParserChecksCancellationAtEachEntryBoundary() {
        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        val jsonStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlBatchResponse(")
        val jsonEnd = parser.indexOf("\n}\n", jsonStart)
        val jsonParser = parser.substring(jsonStart, jsonEnd)
        val typedStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlBatchResponseValue(")
        val typedEnd = parser.indexOf("\n}\n", typedStart)
        val typedParser = parser.substring(typedStart, typedEnd)
        val jsonLoop = jsonParser.indexOf("while (reader.hasNext())")
        val typedLoop = typedParser.indexOf("for (indexInArray in 0 until entries.length.toInt())")

        assertTrue(typedParser.indexOf("coroutineContext?.ensureActive()") < typedParser.indexOf("val unwrapped"))
        assertTrue(jsonParser.indexOf("coroutineContext?.ensureActive()") < jsonLoop)
        assertTrue(jsonParser.indexOf("coroutineContext?.ensureActive()", jsonLoop) > jsonLoop)
        assertTrue(typedParser.indexOf("coroutineContext?.ensureActive()", typedLoop) > typedLoop)
    }



    @Test
    fun singleResponseParsingStopsWhenOwningCoroutineIsCancelled() {
        val cancelledJob = Job().also { it.cancel() }
        val json = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>正文</p>","url":"https://reader.example/a"}"""
        val jsonFailure = runCatching {
            parseBadcatJsRawNovelHtmlResponse(json, cancelledJob)
        }.exceptionOrNull()
        assertTrue(jsonFailure is CancellationException)

        val cx = Context.enter()
        val typedValue = try {
            val scope = cx.initStandardObjects()
            typedSingleResponseObject(cx, scope, BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL, "<p>正文</p>", "https://reader.example/a")
        } finally {
            Context.exit()
        }
        val typedFailure = runCatching {
            parseBadcatJsRawNovelHtmlResponseValue(typedValue, cancelledJob)
        }.exceptionOrNull()
        assertTrue(typedFailure is CancellationException)
    }

    @Test
    fun gsonRawEnvelopeReaderObservesCancellationBetweenBufferReads() {
        val job = Job()
        val payload = """{"value":"xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"}"""
        val delegate = StringReader(payload)
        val cancellingReader = object : Reader() {
            private var readCount = 0

            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                val count = delegate.read(buffer, offset, length)
                readCount++
                if (readCount == 1) job.cancel()
                return count
            }

            override fun close() = delegate.close()
        }
        val failure = runCatching {
            BadcatCancellationCheckingReader(cancellingReader, job).use { reader ->
                io.legado.app.utils.GSON.fromJson(reader, com.google.gson.JsonObject::class.java)
            }
        }.exceptionOrNull()
        assertTrue(failure is CancellationException)
    }

    private class CancellingCharSequence(
        private val value: String,
        private val job: Job,
        private val cancelAt: Int,
    ) : CharSequence {
        override val length: Int get() = value.length
        override fun get(index: Int): Char {
            if (index == cancelAt) job.cancel()
            return value[index]
        }
        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
            value.subSequence(startIndex, endIndex)
    }

    @Test
    fun typedCharSequenceFlatteningObservesCancellationDuringCopy() {
        val envelopeJob = Job()
        val envelope = CancellingCharSequence("x".repeat(8192), envelopeJob, 4096)
        val envelopeFailure = runCatching {
            parseBadcatJsRawNovelHtmlResponseValue(envelope, envelopeJob)
        }.exceptionOrNull()
        assertTrue(envelopeFailure is CancellationException)

        val fieldJob = Job()
        val cx = Context.enter()
        val value = try {
            val scope = cx.initStandardObjects()
            val response = cx.newObject(scope)
            ScriptableObject.putProperty(response, "protocol", BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL)
            ScriptableObject.putProperty(
                response,
                "html",
                CancellingCharSequence("x".repeat(8192), fieldJob, 4096),
            )
            ScriptableObject.putProperty(response, "url", "https://reader.example/chapter/1")
            response
        } finally {
            Context.exit()
        }
        val fieldFailure = runCatching {
            parseBadcatJsRawNovelHtmlResponseValue(value, fieldJob)
        }.exceptionOrNull()
        assertTrue(fieldFailure is CancellationException)

        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        assertTrue(parser.contains("copyBadcatJsCharSequence(field, maxLength, coroutineContext)"))
        assertTrue(parser.contains("copyBadcatConsString(value, result, coroutineContext)"))
        assertTrue(parser.contains("badcatConsStringLeftField.get(part)"))
        assertTrue(parser.contains("badcatConsStringRightField.get(part)"))
        assertTrue(parser.contains("BADCAT_JS_RAW_NOVEL_HTML_MAX_CONSSTRING_NODES"))
        assertTrue(!parser.contains("unwrapped.toString()"))
        assertTrue(!parser.contains("return field.toString()"))
    }

    private fun consStringOf(vararg chunks: String): ConsString {
        require(chunks.size >= 2)
        var result: CharSequence = chunks.last()
        for (index in chunks.lastIndex - 1 downTo 0) {
            result = ConsString(chunks[index], result)
        }
        return result as ConsString
    }

    private fun isConsStringFlat(value: ConsString): Boolean =
        ConsString::class.java.getDeclaredField("isFlat").apply { isAccessible = true }.getBoolean(value)

    private class CancellingAfterActiveChecks(
        private val delegate: Job,
        private val cancelAtCheck: Int,
    ) : Job by delegate {
        private var activeChecks = 0
        override val isActive: Boolean
            get() {
                activeChecks++
                if (activeChecks == cancelAtCheck) delegate.cancel()
                return delegate.isActive
            }

        override fun <E : CoroutineContext.Element> get(key: CoroutineContext.Key<E>): E? {
            if (key == Job) {
                @Suppress("UNCHECKED_CAST")
                return this as E
            }
            return delegate[key]
        }
    }

    @Test
    fun rhinoConsStringRopesAreCopiedFromLeavesWithoutTriggeringFlatten() {
        val json = """{"protocol":"badcat.pprule.raw-html.v1","html":"<article>正文</article>","url":"https://reader.example/chapter/1"}"""
        val envelope = consStringOf(json.take(31), json.substring(31, 67), json.substring(67))
        assertTrue(!isConsStringFlat(envelope))
        val parsed = parseBadcatJsRawNovelHtmlResponseValue(envelope, null)
        assertEquals("<article>正文</article>", parsed?.html)
        assertTrue(!isConsStringFlat(envelope))

        val fieldHtml = consStringOf("<article>", "分块正文", "</article>")
        val cx = Context.enter()
        val response = try {
            val scope = cx.initStandardObjects()
            cx.newObject(scope).also {
                ScriptableObject.putProperty(it, "protocol", BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL)
                ScriptableObject.putProperty(it, "html", fieldHtml)
                ScriptableObject.putProperty(it, "url", "https://reader.example/chapter/2")
            }
        } finally {
            Context.exit()
        }
        val fieldParsed = parseBadcatJsRawNovelHtmlResponseValue(response, null)
        assertEquals("<article>分块正文</article>", fieldParsed?.html)
        assertTrue(!isConsStringFlat(fieldHtml))

        val batchJson = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":3,"bookUrl":"book://one","html":"<p>批量</p>","url":"https://reader.example/3"}]}"""
        val batchEnvelope = consStringOf(batchJson.take(40), batchJson.substring(40, 95), batchJson.substring(95))
        assertTrue(!isConsStringFlat(batchEnvelope))
        val batchParsed = parseBadcatJsRawNovelHtmlBatchResponseValue(batchEnvelope, null)
        assertEquals("<p>批量</p>", batchParsed?.singleOrNull()?.response?.html)
        assertTrue(!isConsStringFlat(batchEnvelope))
    }

    @Test
    fun rhinoConsStringRopeTraversalStopsWhenOwningCoroutineIsCancelled() {
        val rope = consStringOf(*List(24) { "x".repeat(4096) }.toTypedArray())
        val delegate = Job()
        val cancellingContext = CancellingAfterActiveChecks(delegate, cancelAtCheck = 5)
        val failure = runCatching {
            parseBadcatJsRawNovelHtmlResponseValue(rope, cancellingContext)
        }.exceptionOrNull()
        assertTrue(failure is CancellationException)
        assertTrue(!isConsStringFlat(rope))
    }

    @Test
    fun singleAndBatchJsonParsingUseCancellationAwareStreamingReader() {
        val parser = File("src/main/java/io/legado/app/model/jsSource/BadcatJsRawNovelHtmlResponse.kt").readText()
        val singleStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlResponse(")
        val singleEnd = parser.indexOf("\n}", singleStart)
        val batchStart = parser.indexOf("internal fun parseBadcatJsRawNovelHtmlBatchResponse(")
        val batchEnd = parser.indexOf("\n}", batchStart)
        val single = parser.substring(singleStart, singleEnd)
        val batch = parser.substring(batchStart, batchEnd)
        assertTrue(single.contains("coroutineContext?.ensureActive()"))
        assertTrue(single.contains("parseBadcatJson(json, coroutineContext)"))
        assertTrue(batch.contains("parseBadcatJson(json, coroutineContext)"))
        assertTrue(parser.contains("JsonReader(BadcatCancellationCheckingReader(StringReader(json), coroutineContext))"))
        assertTrue(parser.contains("reader.peek() != JsonToken.END_DOCUMENT"))
        assertTrue(parser.contains("if (index and 0xFFF == 0) coroutineContext?.ensureActive()"))
    }



    @Test
    fun acceptsInternationalizedFinalHostsForSingleBatchAndScriptableResponses() {
        val unicodeHost = "例子.测试"
        val asciiHost = java.net.IDN.toASCII(unicodeHost)
        val unicodeUrl = "https://$unicodeHost:8443/a/../chapter/1"
        val expectedUrl = "https://$asciiHost:8443/chapter/1"

        val singleJson = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson(unicodeUrl)}}"""
        assertEquals(expectedUrl, parseBadcatJsRawNovelHtmlResponse(singleJson)?.url)

        val batchJson = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson(unicodeUrl)}}]}"""
        assertEquals(
            expectedUrl,
            parseBadcatJsRawNovelHtmlBatchResponse(batchJson)?.singleOrNull()?.response?.url,
        )

        val cx = Context.enter()
        val typedValue = try {
            val scope = cx.initStandardObjects()
            cx.newObject(scope).also {
                ScriptableObject.putProperty(it, "protocol", BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL)
                ScriptableObject.putProperty(it, "html", "<p>x</p>")
                ScriptableObject.putProperty(it, "url", unicodeUrl)
            }
        } finally {
            Context.exit()
        }
        assertEquals(expectedUrl, parseBadcatJsRawNovelHtmlResponseValue(typedValue, null)?.url)
    }

    @Test
    fun internationalizedHostStillRejectsInvalidPortsAndCancellationPropagates() {
        val invalidPort = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://例子.测试:65536/chapter"}"""
        assertNull(parseBadcatJsRawNovelHtmlResponse(invalidPort))

        val cancelledJob = Job().also { it.cancel() }
        val failure = runCatching {
            parseBadcatJsRawNovelHtmlResponse(
                """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://例子.测试/chapter"}""",
                cancelledJob,
            )
        }.exceptionOrNull()
        assertTrue(failure is CancellationException)
    }

    @Test
    fun asciiDnsHostsUseTheSameNormalizedLengthAndStd3RulesAsOfflineCatalog() {
        fun responseUrl(host: String) =
            """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson("https://$host/chapter")}}"""

        val maxLengthHost = listOf(
            "a".repeat(63), "b".repeat(63), "c".repeat(63), "d".repeat(61),
        ).joinToString(".")
        assertEquals(253, maxLengthHost.length)
        assertEquals(
            "https://$maxLengthHost/chapter",
            parseBadcatJsRawNovelHtmlResponse(responseUrl(maxLengthHost))?.url,
        )
        assertEquals(
            "https://$maxLengthHost./chapter",
            parseBadcatJsRawNovelHtmlResponse(responseUrl("$maxLengthHost."))?.url,
        )

        val overlongHost = listOf(
            "a".repeat(63), "b".repeat(63), "c".repeat(63), "d".repeat(62),
        ).joinToString(".")
        assertEquals(254, overlongHost.length)
        assertNull(parseBadcatJsRawNovelHtmlResponse(responseUrl(overlongHost)))
        assertNull(parseBadcatJsRawNovelHtmlResponse(responseUrl("reader_badcat.example")))
        // Empty DNS labels caused by multiple terminal dots or interior dots are invalid.
        assertNull(parseBadcatJsRawNovelHtmlResponse(responseUrl("reader.example..")))
        assertNull(parseBadcatJsRawNovelHtmlResponse(responseUrl("reader..example")))

        // The batch parser shares the exact final-URL validator with single responses.
        for (malformedHost in listOf("reader.example..", "reader..example")) {
            val batch = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson("https://$malformedHost/chapter")}}]}"""
            assertNull(parseBadcatJsRawNovelHtmlBatchResponse(batch))
        }

        // IPv6 literals follow the catalog's separate literal-host path, not DNS limits.
        assertEquals(
            "https://[2001:db8::1]/chapter",
            parseBadcatJsRawNovelHtmlResponse(responseUrl("[2001:db8::1]"))?.url,
        )
        assertNull(parseBadcatJsRawNovelHtmlResponse(responseUrl("[fe80::1%25eth0]")))
    }

    @Test
    fun asciiBatchDnsHostLengthIsCheckedBeforePpruleRouting() {
        val overlongHost = listOf(
            "a".repeat(63), "b".repeat(63), "c".repeat(63), "d".repeat(62),
        ).joinToString(".")
        val batch = """{"protocol":"badcat.pprule.raw-html-batch.v1","chapters":[{"chapterIndex":1,"bookUrl":"book://one","html":"<p>x</p>","url":${io.legado.app.utils.GSON.toJson("https://$overlongHost/chapter")}}]}"""
        assertNull(parseBadcatJsRawNovelHtmlBatchResponse(batch))
    }

    @Test
    fun internationalizedHostLengthMatchesOfflineCatalogLimit() {
        val validHost = List(21) { "例子" }.joinToString(".")
        val validAsciiHost = java.net.IDN.toASCII(validHost)
        val validJson = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://$validHost/chapter"}"""
        assertEquals("https://$validAsciiHost/chapter", parseBadcatJsRawNovelHtmlResponse(validJson)?.url)

        // The root dot is preserved in the URL but excluded from the 253-char DNS limit.
        val rootDottedHost = List(21) { "例子" }.joinToString(".") + ".a."
        val rootDottedAsciiHost = java.net.IDN.toASCII(rootDottedHost)
        val rootDottedJson = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://$rootDottedHost/chapter"}"""
        assertEquals(
            "https://$rootDottedAsciiHost/chapter",
            parseBadcatJsRawNovelHtmlResponse(rootDottedJson)?.url,
        )

        val overlongHost = List(22) { "例子" }.joinToString(".")
        val overlongJson = """{"protocol":"badcat.pprule.raw-html.v1","html":"<p>x</p>","url":"https://$overlongHost/chapter"}"""
        assertNull(parseBadcatJsRawNovelHtmlResponse(overlongJson))
    }

    private fun typedSingleResponseObject(
        cx: Context,
        scope: VarScope,
        protocol: String,
        html: String,
        url: String,
    ): Scriptable = cx.newObject(scope).also {
        ScriptableObject.putProperty(it, "protocol", protocol)
        ScriptableObject.putProperty(it, "html", html)
        ScriptableObject.putProperty(it, "url", url)
    }

    private fun typedBatchResponseObject(
        cx: Context,
        scope: VarScope,
        chapters: List<Triple<Int, String, String>>,
    ): Scriptable {
        val entries = mutableListOf<Any>().apply {
            chapters.forEach { (index, html, url) ->
                add(
                    cx.newObject(scope).also {
                        ScriptableObject.putProperty(it, "chapterIndex", index)
                        ScriptableObject.putProperty(it, "bookUrl", "book://one")
                        ScriptableObject.putProperty(it, "html", html)
                        ScriptableObject.putProperty(it, "url", url)
                    },
                )
            }
        }.toTypedArray()
        return cx.newObject(scope).also {
            ScriptableObject.putProperty(it, "protocol", BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL)
            ScriptableObject.putProperty(it, "chapters", cx.newArray(scope, entries))
        }
    }

}
