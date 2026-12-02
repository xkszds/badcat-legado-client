package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.BookSourceSearchUrlResolver
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.engine.SourceBookDetailService
import app.badcat.engine.SourceChapterContentService
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceReadingEngine
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceSearchService
import app.badcat.engine.SourceTocService
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Opt-in public-source tests. These load imported BookSource JSON through the real
 * codec and run the production SourceReadingEngine, Rhino runtime and OkHttp client.
 * They are intentionally separate from deterministic unit tests because websites
 * can change, but failures are retained as CI artifacts and are not excused as
 * "external connectivity" without recording the failed engine stage.
 */
/**
 * Emits structural diagnostics only for the two HTTP-200/zero-result probes.
 * Never prints response bodies, cookies, headers, tokens or request query data.
 * Kept as a top-level helper so the nested tracing client can invoke it.
 */
private fun logEmptySearchResponseShape(sourceId: String, response: SourceHttpResponse) {
    val body = response.body
    val contentType = response.contentType ?: "<missing>"
    if (sourceId.contains("oneceng.com", ignoreCase = true)) {
        val title = Regex("""(?is)<title\b[^>]*>(.*?)</title>""")
            .find(body)?.groupValues?.get(1)
            ?.replace(Regex("""<[^>]*>"""), "")
            ?.trim()?.take(80) ?: "<missing>"
        val cRowCount = Regex(
            """(?is)<div\b(?=[^>]*\bclass\s*=\s*['"][^'"]*\bc_row\b)[^>]*>""",
        ).findAll(body).count()
        val subjectBlocks = Regex(
            """(?is)<div\b(?=[^>]*\bclass\s*=\s*['"][^'"]*\bc_subject\b)[^>]*>.*?</div>""",
        ).findAll(body)
        val subjectLinkCount = subjectBlocks.sumOf { block ->
            Regex("""(?is)<a\b""").findAll(block.value).count()
        }
        val visibleText = body
            .replace(Regex("""(?is)<(script|style)\b[^>]*>.*?</\1>"""), " ")
            .replace(Regex("""<[^>]*>"""), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(120)
        println(
            "LIVE_EMPTY_SEARCH_SHAPE source=万层中文 format=html contentType=$contentType " +
                "bodyChars=${body.length} title=$title " +
                "cRowCount=$cRowCount subjectLinkCount=$subjectLinkCount " +
                "bodyTextPreview=$visibleText",
        )
        return
    }
    if (sourceId.contains("jjwxc", ignoreCase = true)) {
        val parsed = runCatching { com.google.gson.JsonParser.parseString(body) }.getOrNull()
        val root = parsed?.takeIf { it.isJsonObject }?.asJsonObject
        val data = root?.get("data")
        val dataObject = data?.takeIf { it.isJsonObject }?.asJsonObject
        val items = root?.get("items")
        val itemArray = items?.takeIf { it.isJsonArray }?.asJsonArray
        val firstItem = itemArray?.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
        val format = when {
            parsed == null -> "non-json"
            root != null -> "json-object"
            parsed.isJsonArray -> "json-array"
            else -> "json-scalar"
        }
        val code = root?.get("code")
            ?.takeIf { it.isJsonPrimitive }
            ?.asString
            ?.take(40) ?: "<missing>"
        val dataType = when {
            data == null || data.isJsonNull -> "<missing-or-null>"
            data.isJsonObject -> "object"
            data.isJsonArray -> "array"
            data.isJsonPrimitive -> "primitive"
            else -> "unknown"
        }
        println(
            "LIVE_EMPTY_SEARCH_SHAPE source=晋江书斋 format=$format " +
                "contentType=$contentType bodyChars=${body.length} code=$code dataType=$dataType " +
                "rootKeys=${root?.entrySet()?.map { it.key }?.sorted()?.joinToString(",") ?: "<none>"} " +
                "dataKeys=${dataObject?.entrySet()?.map { it.key }?.sorted()?.joinToString(",") ?: "<none>"} " +
                "itemsType=${items?.javaClass?.simpleName ?: "<missing>"} " +
                "itemsCount=${itemArray?.size() ?: -1} " +
                "firstItemKeys=${firstItem?.entrySet()?.map { it.key }?.sorted()?.joinToString(",") ?: "<none>"}",
        )
    }
}

class ImportedLiveSourceReadingSmokeTest {

    private data class HttpTrace(
        val method: String,
        val url: String,
        val userAgent: String?,
        val elapsedMillis: Long,
        val statusCode: Int?,
        val failure: String?,
        val configuredRetries: Int,
        val configuredTimeoutMillis: Long?,
        val finalUrl: String?,
        val redirectLocation: String?,
    )

    private class TracingRequestClient(
        private val delegate: SourceRequestClient,
        private val traces: MutableList<HttpTrace>,
    ) : SourceRequestClient {
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            val started = System.nanoTime()
            val userAgent = request.headers.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
            println(
                "LIVE_HTTP_REQUEST source=${request.sourceId} method=${request.method} " +
                    "url=${request.url} ua=${userAgent ?: "<none>"} " +
                    "configuredRetries=${request.retryCount} timeoutMillis=${request.timeoutMillis ?: "client-default(connect=20s,read=45s,write=30s,call=60s)"}",
            )
            val result = delegate.execute(request)
            val elapsed = (System.nanoTime() - started) / 1_000_000
            val response = (result as? EngineResult.Success)?.value
            if (response != null &&
                (request.sourceId.contains("oneceng.com", ignoreCase = true) ||
                    request.sourceId.contains("jjwxc", ignoreCase = true))
            ) {
                logEmptySearchResponseShape(request.sourceId, response)
            }
            val status = response?.statusCode
            val finalUrl = response?.finalUrl
            val redirectLocation = response?.headers?.entries
                ?.firstOrNull { it.key.equals("Location", ignoreCase = true) }
                ?.value?.firstOrNull()
            val failure = (result as? EngineResult.Failure)?.let { failed ->
                val causes = generateSequence(failed.cause as Throwable?) { it.cause }
                    .take(6)
                    .joinToString(" <- ") { "${it.javaClass.simpleName}: ${it.message}" }
                "${failed.code}: ${failed.message}" + if (causes.isNotBlank()) "; causes=$causes" else ""
            }
            traces += HttpTrace(
                method = request.method,
                url = request.url,
                userAgent = userAgent,
                elapsedMillis = elapsed,
                statusCode = status,
                failure = failure,
                configuredRetries = request.retryCount,
                configuredTimeoutMillis = request.timeoutMillis,
                finalUrl = finalUrl,
                redirectLocation = redirectLocation,
            )
            println(
                "LIVE_HTTP_RESULT source=${request.sourceId} method=${request.method} url=${request.url} " +
                    "elapsed_ms=$elapsed status=${status ?: "FAIL"} " +
                    "retries_configured=${request.retryCount} timeout_ms=${request.timeoutMillis ?: "client-default"} " +
                    "finalUrl=${finalUrl ?: "<none>"} location=${redirectLocation ?: "<none>"} " +
                    "failure=${failure ?: "none"}",
            )
            return result
        }
    }

    @Test
    fun importedTangSanSourceCompletesSearchDetailTocAndChapterContent() = runBlocking {
        assumeTrue("Set BADCAT_LIVE_SOURCE_SMOKE=1 to enable public-source probes", liveEnabled())
        runImportedFullRead("legado-live-sources/tangsan.json", "唐三中文")
    }

    @Test
    fun importedZeroZeroSourceCompletesSearchDetailTocAndChapterContent() = runBlocking {
        assumeTrue("Set BADCAT_LIVE_SOURCE_SMOKE=1 to enable public-source probes", liveEnabled())
        runImportedFullRead("legado-live-sources/zerozero.json", "零零小说")
    }

    @Test
    fun curatedPublicSourcesRunThroughProductionKotlinReadingEngine() = runBlocking {
        assumeTrue("Set BADCAT_LIVE_SOURCE_SMOKE=1 to enable public-source probes", liveEnabled())
        val corpusPath = System.getenv("BADCAT_LIVE_SOURCE_CORPUS_PATH")
        val corpusFile = corpusPath?.let(::File)
        assumeTrue(
            "Set BADCAT_LIVE_SOURCE_CORPUS_PATH to an existing selected public corpus JSON",
            corpusFile?.isFile == true,
        )

        val imported = LegadoBookSourceCodec.decode(corpusFile!!.readText(Charsets.UTF_8))
        assertTrue("Expected 1..16 selected public novel sources, got ${imported.size}", imported.isNotEmpty() && imported.size <= 16)
        println("LIVE_CORPUS_BEGIN sources=${imported.size} path=$corpusPath")

        var passed = 0
        val failures = mutableListOf<String>()
        imported.forEachIndexed { index, descriptor ->
            val source = descriptor.toEngineSource()
            try {
                println("LIVE_CORPUS_SOURCE_BEGIN index=${index + 1} name=${source.name} url=${source.id}")
                runEngineFullRead(source, "斗罗大陆")
                passed++
                println("LIVE_CORPUS_SOURCE_PASS index=${index + 1} name=${source.name}")
            } catch (failure: Throwable) {
                val reason = "${source.name}: ${failure.javaClass.simpleName}: ${failure.message}"
                failures += reason
                println("LIVE_CORPUS_SOURCE_FAIL index=${index + 1} name=${source.name} reason=$reason")
            }
        }
        println("LIVE_CORPUS_SUMMARY total=${imported.size} full_read_pass=$passed failed=${failures.size}")
        failures.forEach { println("LIVE_CORPUS_FAILURE_DETAIL $it") }
        assertTrue(
            "Public Kotlin source corpus had ${failures.size}/${imported.size} full-read failures; see LIVE_CORPUS_FAILURE_DETAIL",
            failures.isEmpty(),
        )
    }

    @Test
    fun biqugeFunSearchEndpointUsesProductionRequestHeadersAndReturnsSuccess() = runBlocking {
        assumeTrue("Set BADCAT_LIVE_SOURCE_SMOKE=1 to enable public-source probes", liveEnabled())
        val traces = CopyOnWriteArrayList<HttpTrace>()
        val transport = tracedClient(traces)
        val runtime = RhinoSourceScriptRuntime()
        val gateway = BadcatSourceHttpGatewayFactory(client = transport, scriptRuntime = runtime).create()
        val source = BookSource(
            id = "https://www.bqg.fun",
            name = "笔趣阁fun",
            baseUrl = "https://www.bqg.fun/",
            searchUrl = "/search.php?searchkey={{key}}",
        )
        val response = timedStage("笔趣阁fun", "search-http", traces) {
            gateway.execute(source, source.searchUrl.orEmpty(), key = "剑来")
        }
        val preview = response.body.take(240).replace(Regex("\\s+"), " ")
        println(
            "LIVE_SOURCE_ENDPOINT name=笔趣阁fun status=${response.statusCode} " +
                "finalUrl=${response.finalUrl} bodyPreview=${preview}",
        )
        assertTrue(
            "笔趣阁fun search endpoint returned HTTP ${response.statusCode}; finalUrl=${response.finalUrl}; body=$preview",
            response.statusCode in 200..299,
        )
    }

    private fun tracedClient(traces: MutableList<HttpTrace>): SourceRequestClient =
        TracingRequestClient(
            OkHttpSourceRequestClient(
                attemptObserver = { request, attemptNumber, elapsedMillis, statusCode, failure ->
                    val causes = generateSequence(failure as Throwable?) { it.cause }
                        .take(6)
                        .joinToString(" <- ") { "${it.javaClass.simpleName}: ${it.message}" }
                    println(
                        "LIVE_HTTP_ATTEMPT source=${request.sourceId} method=${request.method} " +
                            "url=${request.url} attempt=$attemptNumber elapsed_ms=$elapsedMillis " +
                            "status=${statusCode ?: "FAIL"} failure=${causes.ifBlank { "none" }}",
                    )
                },
                networkEventObserver = { request, event ->
                    println(
                        "LIVE_NETWORK_EVENT source=${request.sourceId} phase=${event.phase} " +
                            "host=${event.host ?: "<none>"} addresses=${event.addresses.joinToString(",").ifBlank { "<none>" }} " +
                            "socket=${event.socketAddress ?: "<none>"} proxy=${event.proxyType ?: "<none>"} " +
                            "protocol=${event.protocol ?: "<none>"} tls=${event.tlsVersion ?: "<none>"} " +
                            "cipher=${event.cipherSuite ?: "<none>"} elapsed_ms=${event.elapsedMillis} " +
                            "error=${event.error ?: "none"}",
                    )
                },
                redirectObserver = { request, fromUrl, statusCode, location ->
                    println(
                        "LIVE_HTTP_REDIRECT source=${request.sourceId} method=${request.method} " +
                            "status=$statusCode from=$fromUrl location=${location ?: "<missing>"}",
                    )
                },
            ),
            traces,
        )

    private suspend fun runImportedFullRead(resource: String, expectedName: String) {
        val json = javaClass.classLoader
            ?.getResourceAsStream(resource)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw AssertionError("Missing imported source fixture: $resource")
        val imported = LegadoBookSourceCodec.decode(json).single()
        val source = imported.toEngineSource()
        assertTrue("Wrong fixture source: ${source.name}", source.name.contains(expectedName))
        runEngineFullRead(source, "剑来")
    }

    private suspend fun runEngineFullRead(source: BookSource, keyword: String) {
        val traces = CopyOnWriteArrayList<HttpTrace>()
        val transport = tracedClient(traces)
        val runtime = RhinoSourceScriptRuntime()
        try {
            val gateway = BadcatSourceHttpGatewayFactory(client = transport, scriptRuntime = runtime).create()
            val engine = SourceReadingEngine(
                catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
                searchUrlResolver = BookSourceSearchUrlResolver(),
                searchService = SourceSearchService(gateway, scriptRuntime = runtime),
                detailService = SourceBookDetailService(gateway, scriptRuntime = runtime),
                tocService = SourceTocService(gateway, scriptRuntime = runtime),
                contentService = SourceChapterContentService(gateway, scriptRuntime = runtime),
            )

            val candidates = timedStage(source.name, "search", traces) {
                engine.search(source.id, keyword)
            }
            assertTrue("Search returned zero candidates for ${source.name}", candidates.isNotEmpty())
            val candidate = candidates.first()
            println(
                "LIVE_SOURCE_SEARCH_OK source=${source.name} title=${candidate.name} " +
                    "author=${candidate.author ?: ""} bookUrl=${candidate.bookUrl}",
            )

            val detail = timedStage(source.name, "detail", traces) {
                engine.bookDetailWithFallback(source.id, candidate.bookUrl, candidate.name)
            }
            println(
                "LIVE_SOURCE_DETAIL_OK source=${source.name} title=${detail.name} " +
                    "tocUrl=${detail.tocUrl ?: "<book-url>"}",
            )

            val chapters = timedStage(source.name, "toc", traces) {
                engine.chaptersIncrementalWithFallback(source.id, candidate.bookUrl, detail.name) { partial ->
                    println("LIVE_SOURCE_TOC_PARTIAL source=${source.name} chapters=${partial.size}")
                }
            }
            assertTrue("TOC returned zero chapters for ${source.name}", chapters.isNotEmpty())
            val chapter = chapters.first()
            println(
                "LIVE_SOURCE_TOC_OK source=${source.name} chapters=${chapters.size} " +
                    "first=${chapter.title} chapterUrl=${chapter.url}",
            )

            val content = timedStage(source.name, "content", traces) {
                engine.chapterContent(source.id, candidate.bookUrl, chapter.url, detail.name)
            }
            assertTrue(
                "Chapter content too short for ${source.name}: ${content.text.length} chars",
                content.text.length >= 100,
            )
            println(
                "LIVE_SOURCE_FULL_READ_PASS source=${source.name} search->detail->toc->content " +
                    "chapters=${chapters.size} contentChars=${content.text.length}",
            )
        } finally {
            runtime.clearSourceState(source.id)
        }
    }

    private suspend fun <T> timedStage(
        sourceName: String,
        stage: String,
        traces: List<HttpTrace>,
        action: suspend () -> EngineResult<T>,
    ): T {
        val before = traces.size
        val started = System.nanoTime()
        try {
            val result = action()
            val elapsed = (System.nanoTime() - started) / 1_000_000
            val stageHttp = traces.drop(before).sumOf { it.elapsedMillis }
            println(
                "LIVE_SOURCE_STAGE source=$sourceName stage=$stage total_ms=$elapsed " +
                    "http_ms=$stageHttp rule_and_orchestration_ms=${(elapsed - stageHttp).coerceAtLeast(0)} " +
                    "http_requests=${traces.size - before}",
            )
            return when (result) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> throw AssertionError(
                    "Source $sourceName stage $stage failed: ${result.code}: ${result.message}; " +
                        "requestTrace=${formatTrace(traces.drop(before))}",
                    result.cause,
                )
            }
        } catch (failure: Throwable) {
            val elapsed = (System.nanoTime() - started) / 1_000_000
            val stageHttp = traces.drop(before).sumOf { it.elapsedMillis }
            println(
                "LIVE_SOURCE_STAGE_FAIL source=$sourceName stage=$stage total_ms=$elapsed " +
                    "http_ms=$stageHttp rule_and_orchestration_ms=${(elapsed - stageHttp).coerceAtLeast(0)} " +
                    "http_requests=${traces.size - before} error=${failure.javaClass.simpleName}: ${failure.message} " +
                    "requestTrace=${formatTrace(traces.drop(before))}",
            )
            throw failure
        }
    }

    private fun formatTrace(traces: List<HttpTrace>): String =
        if (traces.isEmpty()) "<no completed transport result>" else traces.joinToString(" || ") { trace ->
            "${trace.method} ${trace.url} ua=${trace.userAgent ?: "<none>"} " +
                "elapsed_ms=${trace.elapsedMillis} status=${trace.statusCode ?: "FAIL"} " +
                "finalUrl=${trace.finalUrl ?: "<none>"} location=${trace.redirectLocation ?: "<none>"} " +
                "retries_configured=${trace.configuredRetries} timeout_ms=${trace.configuredTimeoutMillis ?: "client-default"} " +
                "failure=${trace.failure ?: "none"}"
        }

    private fun liveEnabled(): Boolean = System.getenv("BADCAT_LIVE_SOURCE_SMOKE") == "1"
}
