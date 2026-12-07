package app.badcat.client.runtime

import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.badcat.engine.BookChapter
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceRuntimeDiagnostics
import app.badcat.engine.SourceSearchDiagnosticPhase
import app.badcat.engine.SourceSearchPhaseDiagnostic
import app.badcat.engine.SourceHttpRequestDiagnostic
import app.badcat.engine.SourceScriptEvaluationDiagnostic
import app.badcat.engine.sourceIdentityHashForDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest

/**
 * Large public-source campaign through the production BadcatReadingEngineFactory graph.
 * Only statically reviewable descriptors are included; no third-party JS is executed.
 */
@RunWith(AndroidJUnit4::class)
class PublicLegadoSourcesEndToEndInstrumentedTest {


    @Test
    fun recordsRealSearchPhaseTimingsForHistoricalTimeoutCohort() = runBlocking {
        assumeTrue("Live public-source campaign is assigned to API 35", Build.VERSION.SDK_INT >= 35)

        val targetHosts = setOf(
            "www.yodu.org",
            "www.yuedsk.com",
            "www.wensang.net",
            "www.lewenge.cc",
            "www.xkushu.com",
            "wap.imayitxt.com",
            "www.wrlwx.com",
            "www.gashuw.com",
            "www.mayitxt.org",
            "www.95dushu.net",
        )
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val rawCorpus = instrumentation.context.assets.open(
            "legado-sources/public-source-campaign-20261206.json",
        ).use { it.readBytes() }
        val corpus = JSONArray(String(rawCorpus, Charsets.UTF_8))
        val selected = (0 until corpus.length()).map { corpus.getJSONObject(it) }
            .filter { source -> Uri.parse(source.optString("bookSourceUrl")).host.orEmpty() in targetHosts }
        assertEquals("The historical timeout cohort must be represented exactly once", targetHosts.size, selected.size)
        assertEquals(targetHosts, selected.map { Uri.parse(it.optString("bookSourceUrl")).host.orEmpty() }.toSet())

        val diagnostics = RecordingRuntimeDiagnostics()
        // Keep the campaign catalog, cookies and script stores out of the user's normal app data.
        val appContext = instrumentation.targetContext.applicationContext.createDeviceProtectedStorageContext()
        val factory = BadcatReadingEngineFactory(appContext, runtimeDiagnostics = diagnostics)
        val engine = factory.create()
        val report = JSONObject()
            .put("task", "R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011")
            .put("sdkInt", Build.VERSION.SDK_INT)
            .put("sourceCorpusSha256", sha256(rawCorpus))
            .put("targetSources", selected.size)
            .put("searchStageTimeoutMillis", 65_000L)
            .put("searchKeyword", "斗罗大陆")
            .put("storageIsolation", "device_protected")
        val sourceReports = JSONArray()
        var attempted = 0
        var imported = 0
        var securityBlocked = 0
        val sourcesWithUnexpectedRhino = mutableListOf<String>()
        val sourcesWithoutHttpRequests = mutableListOf<String>()

        try {
            selected.forEach { sourceObject ->
                val sourceJson = sourceObject.toString()
                val sourceId = sourceObject.optString("bookSourceUrl")
                val sourceName = sourceObject.optString("bookSourceName", "unnamed-source")
                val sourceHost = Uri.parse(sourceId).host.orEmpty()
                val entry = JSONObject()
                    .put("sourceName", sourceName)
                    .put("sourceHost", sourceHost)
                    .put("sourceDescriptorSha256", sha256(sourceJson.toByteArray(Charsets.UTF_8)))
                sourceReports.put(entry)

                val blocked = securityBlockReason(sourceObject)
                if (blocked != null) {
                    securityBlocked++
                    entry.put("status", "security_blocked")
                    entry.put("classification", blocked)
                    return@forEach
                }

                val importResult = factory.sourceCatalog().importJson(
                    JSONArray().put(sourceObject).toString(),
                )
                if (importResult !is EngineResult.Success || importResult.value != 1) {
                    entry.put("status", "import_failed")
                    if (importResult is EngineResult.Failure) {
                        entry.put("errorCode", importResult.code.name)
                        entry.put("diagnostic", sanitizeDiagnostic(importResult.message))
                    } else {
                        entry.put("errorCode", "IMPORT_COUNT_MISMATCH")
                    }
                    return@forEach
                }
                imported++
                attempted++
                val started = SystemClock.elapsedRealtime()
                var resultCount = -1
                var status = "pass"
                var errorCode: String? = null
                var classification: String? = null
                var diagnostic: String? = null
                try {
                    when (val result = withTimeout(65_000L) { engine.search(sourceId, "斗罗大陆") }) {
                        is EngineResult.Success -> {
                            resultCount = result.value.size
                            if (result.value.isEmpty()) {
                                status = "empty"
                                errorCode = "EMPTY_SEARCH_RESULTS"
                                classification = "empty_result_or_query_mismatch"
                            }
                        }
                        is EngineResult.Failure -> {
                            status = "fail"
                            errorCode = result.code.name
                            classification = classify(result)
                            diagnostic = sanitizeDiagnostic(result.message)
                        }
                    }
                } catch (timeout: TimeoutCancellationException) {
                    status = "timeout"
                    errorCode = "DIAGNOSTIC_STAGE_TIMEOUT"
                    classification = "search_exceeded_65000ms"
                    diagnostic = sanitizeDiagnostic(timeout.message ?: "Search exceeded the bounded diagnostic stage deadline")
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    status = "exception"
                    errorCode = error.javaClass.simpleName
                    classification = "runtime_exception"
                    diagnostic = sanitizeDiagnostic(error.message ?: error.javaClass.name)
                }
                val totalElapsed = SystemClock.elapsedRealtime() - started
                val sourceEvents = diagnostics.searchEvents(sourceId)
                val httpEvents = diagnostics.httpEvents(sourceId)
                val scriptEvents = diagnostics.scriptEvents(sourceId)
                if (scriptEvents.isNotEmpty()) sourcesWithUnexpectedRhino += sourceHost
                if (httpEvents.isEmpty()) sourcesWithoutHttpRequests += sourceHost
                val requestEvent = sourceEvents.firstOrNull { it.phase == SourceSearchDiagnosticPhase.REQUEST }
                val parseEvent = sourceEvents.firstOrNull { it.phase == SourceSearchDiagnosticPhase.PARSE }
                entry.put("status", status)
                    .put("totalSearchElapsedMillis", totalElapsed)
                    .put("requestPhaseElapsedMillis", requestEvent?.elapsedMillis ?: -1L)
                    .put("transportCallTimeMillis", requestEvent?.transportCallTimeMillis ?: -1L)
                    .put("httpStatusCode", requestEvent?.httpStatusCode ?: -1)
                    .put("requestErrorCode", requestEvent?.errorCode ?: JSONObject.NULL)
                    .put("parserElapsedMillis", parseEvent?.elapsedMillis ?: -1L)
                    .put("parserErrorCode", parseEvent?.errorCode ?: JSONObject.NULL)
                    .put("candidateCount", parseEvent?.candidateCount ?: resultCount)
                    .put("httpRequestCount", httpEvents.size)
                    .put("httpRequestElapsedTotalMillis", httpEvents.sumOf { it.elapsedMillis })
                    .put("httpStatusCodes", JSONArray(httpEvents.mapNotNull { it.httpStatusCode }.distinct()))
                    .put("httpFailureCodes", JSONArray(httpEvents.mapNotNull { it.errorCode }.distinct()))
                    .put("rhinoEvaluationCount", scriptEvents.size)
                    .put("rhinoEvaluationElapsedMillis", scriptEvents.sumOf { it.elapsedMillis })
                    .put("rhinoEvaluationFailureCount", scriptEvents.count { it.errorCode != null })
                if (errorCode != null) entry.put("errorCode", errorCode)
                if (classification != null) entry.put("classification", classification)
                if (diagnostic != null) entry.put("diagnostic", diagnostic)
            }
        } finally {
            report.put("finishedAtEpochMillis", System.currentTimeMillis())
                .put("sourcesImported", imported)
                .put("searchAttempts", attempted)
                .put("securityBlocked", securityBlocked)
                .put("sourcesWithUnexpectedRhinoEvaluations", JSONArray(sourcesWithUnexpectedRhino))
                .put("sourcesWithoutHttpRequests", JSONArray(sourcesWithoutHttpRequests))
                .put("sources", sourceReports)
            val encoded = Base64.encodeToString(report.toString(2).toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val chunks = encoded.chunked(2500)
            Log.i("BadcatSearchTiming", "REPORT_PARTS=" + chunks.size)
            chunks.forEachIndexed { index, chunk ->
                Log.i("BadcatSearchTiming", "REPORT_PART=" + index + "/" + chunks.size + ":" + chunk)
            }
            Log.i(
                "BadcatSearchTiming",
                "SUMMARY targets=" + selected.size +
                    " imported=" + imported +
                    " searchAttempts=" + attempted +
                    " securityBlocked=" + securityBlocked,
            )
        }

        assertEquals("Every selected descriptor must be represented in the timing report", targetHosts.size, sourceReports.length())
        assertEquals("Every selected descriptor must be imported", selected.size, imported)
        assertEquals("Every selected descriptor must be searched", selected.size, attempted)
        assertTrue(
            "The script-free historical cohort must bypass Rhino URL-template evaluation: $sourcesWithUnexpectedRhino",
            sourcesWithUnexpectedRhino.isEmpty(),
        )
        assertTrue(
            "Every attempted source must reach the observed HTTP transport: $sourcesWithoutHttpRequests",
            sourcesWithoutHttpRequests.isEmpty(),
        )
    }

    @Test
    fun importsAndExercisesLargePublicSourceCampaignThroughProductionEngine() = runBlocking {
        assumeTrue("Live public-source campaign is assigned to API 35", Build.VERSION.SDK_INT >= 35)

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val assetContext = instrumentation.context
        val appContext = instrumentation.targetContext.applicationContext
        val rawCorpus = assetContext.assets.open(
            "legado-sources/public-source-campaign-20261206.json",
        ).use { it.readBytes() }
        val corpus = JSONArray(String(rawCorpus, Charsets.UTF_8))
        val expectedSources = corpus.length()
        assertTrue("Campaign must contain a broad source set", expectedSources >= 50)

        val factory = BadcatReadingEngineFactory(appContext)
        val engine = factory.create()
        val report = JSONObject()
            .put("task", "R3-PUBLIC-SOURCE-CAMPAIGN-20261206-001")
            .put("sdkInt", Build.VERSION.SDK_INT)
            .put("sourceCorpusSha256", sha256(rawCorpus))
            .put("expectedSources", expectedSources)
            .put("startedAtEpochMillis", System.currentTimeMillis())
        val sourceReports = JSONArray()
        var importedCount = 0
        var searchAttempts = 0
        var fullE2ePasses = 0
        var securityBlocked = 0
        var exploreSourcesWithCategories = 0
        var exploreCategoryAttempts = 0
        var exploreCategoryPasses = 0
        var exploreCategoryFailures = 0

        try {
            for (index in 0 until expectedSources) {
                val sourceObject = corpus.getJSONObject(index)
                val sourceJson = sourceObject.toString()
                val sourceId = sourceObject.optString("bookSourceUrl")
                val sourceName = sourceObject.optString("bookSourceName", "unnamed-source")
                val sourceHost = Uri.parse(sourceId).host.orEmpty()
                val sourceReport = JSONObject()
                    .put("index", index + 1)
                    .put("sourceName", sourceName)
                    .put("sourceHost", sourceHost)
                    .put("sourceDescriptorSha256", sha256(sourceJson.toByteArray(Charsets.UTF_8)))
                    .put("nextTocPaginationConfigured", sourceObject.optJSONObject("ruleToc")?.optString("nextTocUrl").orEmpty().isNotBlank())
                    .put("nextContentPaginationConfigured", sourceObject.optJSONObject("ruleContent")?.optString("nextContentUrl").orEmpty().isNotBlank())
                val stages = JSONArray()
                sourceReport.put("stages", stages)
                sourceReports.put(sourceReport)

                val securityBlock = securityBlockReason(sourceObject)
                if (securityBlock != null) {
                    securityBlocked++
                    addStage(stages, "security_preflight", "blocked", 0L, securityBlock)
                    sourceReport.put("e2eStatus", "blocked_by_security_preflight")
                    continue
                }

                val importJson = JSONArray().put(sourceObject).toString()
                val importStarted = SystemClock.elapsedRealtime()
                val imported = factory.sourceCatalog().importJson(importJson)
                if (imported !is EngineResult.Success || imported.value != 1) {
                    addStage(
                        stages,
                        "import",
                        "fail",
                        SystemClock.elapsedRealtime() - importStarted,
                        if (imported is EngineResult.Failure) classify(imported) else "import_count_mismatch",
                        errorCode = if (imported is EngineResult.Failure) imported.code.name else "IMPORT_COUNT_MISMATCH",
                        diagnostic = if (imported is EngineResult.Failure) sanitizeDiagnostic(imported.message) else "Expected exactly one imported source",
                    )
                    sourceReport.put("e2eStatus", "import_failed")
                    continue
                }
                importedCount++
                addStage(stages, "import", "pass", SystemClock.elapsedRealtime() - importStarted)

                val exploreEnabled = sourceObject.optBoolean("enabledExplore", true)
                val exploreTargets = try {
                    parseExploreTargets(sourceObject)
                } catch (error: Exception) {
                    sourceReport.put("exploreConfigStatus", "invalid")
                    addStage(
                        stages,
                        "explore_config",
                        "fail",
                        0L,
                        "invalid_explore_kind_configuration",
                        errorCode = "INVALID_EXPLORE_CONFIG",
                        diagnostic = sanitizeDiagnostic(error.message ?: error.javaClass.simpleName),
                    )
                    emptyList()
                }
                // Match the pinned Legado source-check path: probe only the first valid URL category per source.
                val activeExploreTargets = if (exploreEnabled) exploreTargets.take(1) else emptyList()
                sourceReport.put(
                    "exploreConfigStatus",
                    when {
                        !exploreEnabled -> "disabled"
                        activeExploreTargets.isNotEmpty() -> "ready"
                        sourceObject.optString("exploreUrl").isBlank() -> "not_configured"
                        else -> "no_url_categories"
                    },
                )
                sourceReport.put("exploreTargetsExpected", activeExploreTargets.size)
                var sourceExploreAttempts = 0
                var sourceExplorePasses = 0
                if (activeExploreTargets.isNotEmpty()) {
                    exploreSourcesWithCategories++
                    activeExploreTargets.forEachIndexed { targetIndex, target ->
                        exploreCategoryAttempts++
                        sourceExploreAttempts++
                        val explore = runStage(stages, "explore_${targetIndex + 1}") {
                            engine.exploreAtUrl(sourceId, target.url, 1)
                        }
                        if (explore != null) {
                            exploreCategoryPasses++
                            sourceExplorePasses++
                        } else {
                            exploreCategoryFailures++
                        }
                    }
                }
                sourceReport.put("exploreTargetsAttempted", sourceExploreAttempts)
                sourceReport.put("exploreTargetsPassed", sourceExplorePasses)

                if (index > 0) delay(350L)
                searchAttempts++
                val search = runStage(stages, "search") {
                    engine.search(sourceId, "斗罗大陆")
                }
                if (search == null) {
                    sourceReport.put("e2eStatus", "search_failed")
                    continue
                }
                if (search.isEmpty()) {
                    addStage(stages, "search_result_validation", "fail", 0L, "site_no_match_or_search_rule_mismatch", errorCode = "EMPTY_SEARCH_RESULTS", diagnostic = "Search returned no book candidates for the configured keyword")
                    sourceReport.put("e2eStatus", "empty_search_results")
                    continue
                }

                if (sourceObject.optString("searchUrl").contains("{{page}}", ignoreCase = true)) {
                    val pageTwo = runStage(stages, "search_page_2") {
                        engine.searchPage(sourceId, "斗罗大陆", 2)
                    }
                    sourceReport.put("searchPage2ResultCount", pageTwo?.size ?: -1)
                }

                val candidate = search.first()
                if (candidate.bookUrl.isBlank() || candidate.name.isBlank()) {
                    addStage(stages, "search_result_validation", "fail", 0L, "invalid_book_candidate", errorCode = "INVALID_SEARCH_CANDIDATE", diagnostic = "Search candidate is missing a book URL or title")
                    sourceReport.put("e2eStatus", "invalid_search_candidate")
                    continue
                }

                val detail = runStage(stages, "detail") {
                    engine.bookDetailWithFallback(sourceId, candidate.bookUrl, candidate.name)
                }
                if (detail == null) {
                    sourceReport.put("e2eStatus", "detail_failed")
                    continue
                }
                if (detail.name.isBlank() || detail.bookUrl.isBlank()) {
                    addStage(stages, "detail_validation", "fail", 0L, "source_rule_failure", errorCode = "INVALID_DETAIL_RESULT", diagnostic = "Book detail result is missing a title or book URL")
                    sourceReport.put("e2eStatus", "invalid_detail")
                    continue
                }

                val chapters = runStage(stages, "toc") {
                    engine.chapters(sourceId, detail.bookUrl)
                }
                if (chapters == null) {
                    sourceReport.put("e2eStatus", "toc_failed")
                    continue
                }
                if (chapters.isEmpty()) {
                    addStage(stages, "toc_validation", "fail", 0L, "empty_table_of_contents", errorCode = "EMPTY_TOC", diagnostic = "TOC request succeeded but returned no chapters")
                    sourceReport.put("e2eStatus", "empty_toc")
                    continue
                }

                var contentPasses = 0
                for (chapterIndex in 0 until minOf(2, chapters.size)) {
                    val chapter: BookChapter = chapters[chapterIndex]
                    val content = runStage(stages, "content_" + (chapterIndex + 1)) {
                        engine.chapterContent(sourceId, detail.bookUrl, chapter, detail.name)
                    }
                    if (content != null && content.text.isNotBlank()) {
                        contentPasses++
                    } else if (content != null) {
                        addStage(stages, "content_validation_" + (chapterIndex + 1), "fail", 0L, "empty_chapter_body", errorCode = "EMPTY_CHAPTER_BODY", diagnostic = "Chapter request succeeded but returned an empty body")
                    }
                }
                sourceReport.put("contentBodiesPassed", contentPasses)
                if (contentPasses > 0) {
                    fullE2ePasses++
                    sourceReport.put("e2eStatus", "pass")
                } else {
                    sourceReport.put("e2eStatus", "content_incomplete")
                }
            }
        } finally {
            report.put("finishedAtEpochMillis", System.currentTimeMillis())
            report.put("sourcesImported", importedCount)
            report.put("searchAttempts", searchAttempts)
            report.put("fullE2ePasses", fullE2ePasses)
            report.put("securityBlocked", securityBlocked)
            report.put("exploreSourcesWithCategories", exploreSourcesWithCategories)
            report.put("exploreCategoryAttempts", exploreCategoryAttempts)
            report.put("exploreCategoryPasses", exploreCategoryPasses)
            report.put("exploreCategoryFailures", exploreCategoryFailures)
            report.put("sources", sourceReports)
            val encoded = Base64.encodeToString(report.toString(2).toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val chunks = encoded.chunked(2500)
            Log.i("BadcatLegadoE2E", "REPORT_PARTS=" + chunks.size)
            chunks.forEachIndexed { partIndex, chunk ->
                Log.i("BadcatLegadoE2E", "REPORT_PART=" + partIndex + "/" + chunks.size + ":" + chunk)
            }
            Log.i(
                "BadcatLegadoE2E",
                "SUMMARY sources=" + expectedSources +
                    " imported=" + importedCount +
                    " searchAttempts=" + searchAttempts +
                    " fullE2ePasses=" + fullE2ePasses +
                    " securityBlocked=" + securityBlocked,
            )
        }

        assertEquals("Every reviewed static source descriptor must import", expectedSources, importedCount)
        assertEquals("Every imported source must receive a real search attempt", expectedSources, searchAttempts)
        assertEquals("No source in the reviewed campaign may require a security bypass", 0, securityBlocked)
        assertTrue("At least one real source must complete search -> detail -> TOC -> content", fullE2ePasses > 0)
    }

    @Test
    fun parsesPinnedJsonExploreKindsAndOnlyKeepsUrlCategories() {
        val source = JSONObject().put(
            "exploreUrl",
            """[
                {"title":"榜单","url":"/top/{{page}}"},
                {"title":"标签输入","type":"text","url":"/tags"},
                {"title":"空分类","type":"url","url":" "}
            ]""".trimIndent(),
        )
        val targets = parseExploreTargets(source)
        assertEquals(listOf("榜单"), targets.map { it.title })
        assertEquals(listOf("/top/{{page}}"), targets.map { it.url })
    }

    @Test
    fun parsesPinnedLegacyTitleUrlExploreKinds() {
        val source = JSONObject().put(
            "exploreUrl",
            "热门::/top?page={{page}}&&最新::/new\n分类::/category",
        )
        val targets = parseExploreTargets(source)
        assertEquals(listOf("热门", "最新", "分类"), targets.map { it.title })
        assertEquals(listOf("/top?page={{page}}", "/new", "/category"), targets.map { it.url })
    }

    @Test
    fun doesNotTreatBareExploreUrlAsAResolvedCategory() {
        val source = JSONObject().put("exploreUrl", "https://reader.example/explore")
        assertTrue(parseExploreTargets(source).isEmpty())
    }

    @Test
    fun securityPreflightFindsCredentialsInsideJsonEncodedHeader() {
        val source = JSONObject().put(
            "header",
            """{"User-Agent":"Badcat test","Cookie":"session=private-value"}""",
        )
        assertEquals("embedded_sensitive_field_cookie", securityBlockReason(source))
    }

    @Test
    fun securityPreflightFindsSensitiveUrlQueryParameters() {
        val source = JSONObject().put(
            "searchUrl",
            "https://reader.example/search?api_key=private-value&keyword={{key}}",
        )
        assertEquals("embedded_sensitive_url_parameter_apikey", securityBlockReason(source))
    }

    @Test
    fun securityPreflightFindsRawSensitiveHeaderLines() {
        val source = JSONObject().put("header", "User-Agent: test\nAuthorization: Bearer private-value")
        assertEquals("embedded_sensitive_header_authorization", securityBlockReason(source))
    }

    @Test
    fun securityPreflightAllowsOrdinarySearchAndUserAgentFields() {
        val source = JSONObject()
            .put("header", """{"User-Agent":"Badcat test"}""")
            .put("searchUrl", "https://reader.example/search?keyword={{key}}")
        assertEquals(null, securityBlockReason(source))
    }

    @Test
    fun diagnosticsRedactUrlsAndCredentialBearingHeaders() {
        val diagnostic = sanitizeDiagnostic(
            "HTTP 403 https://reader.example/search?api_key=private-value Cookie: session=private-value",
        )
        assertTrue(diagnostic.contains("<url>"))
        assertTrue(diagnostic.contains("<redacted>"))
        assertFalse(diagnostic.contains("private-value"))
    }

    @Test
    fun campaignUsesOnlyTheFirstValidExploreUrlCategoryPerSource() {
        val source = JSONObject().put(
            "exploreUrl",
            """[
                {"title":"first","url":"/first"},
                {"title":"second","url":"/second"}
            ]""".trimIndent(),
        )
        assertEquals("/first", parseExploreTargets(source).first().url)
    }

    private data class ExploreTarget(val title: String, val url: String)

    /** Mirrors pinned BookSource.exploreKinds(): JSON ExploreKind arrays or title::url lines. */
    private fun parseExploreTargets(source: JSONObject): List<ExploreTarget> {
        val raw = source.optString("exploreUrl").trim()
        if (raw.isBlank()) return emptyList()
        require(!raw.startsWith("@js:", ignoreCase = true) && !raw.startsWith("<js>", ignoreCase = true)) {
            "Dynamic ExploreKind generation is excluded from this static campaign"
        }
        if (raw.startsWith("[")) {
            val kinds = JSONArray(raw)
            return (0 until kinds.length()).mapNotNull { index ->
                val kind = kinds.optJSONObject(index)
                    ?: throw IllegalArgumentException("ExploreKind at index $index is not an object")
                val type = kind.optString("type", "url").ifBlank { "url" }
                val url = kind.optString("url").trim()
                if (type == "url" && url.isNotBlank()) {
                    ExploreTarget(kind.optString("title").trim(), url)
                } else {
                    null
                }
            }
        }
        return raw.split(Regex("(&&|\\n)+")).mapNotNull { line ->
            val fields = line.split("::", limit = 2)
            if (fields.size != 2) null
            else fields[1].trim().takeIf { it.isNotBlank() }?.let { ExploreTarget(fields[0].trim(), it) }
        }
    }

    private fun securityBlockReason(source: JSONObject): String? {
        val sourceJson = source.toString()
        if (Regex("(?is)<\\s*js\\s*>|@js:").containsMatchIn(sourceJson)) return "executable_source_js_not_reviewed"
        val scriptFields = listOf("jsLib", "mainJs", "loginCheckJs", "coverDecodeJs")
        if (scriptFields.any { field ->
                when (val value = source.opt(field)) {
                    null, JSONObject.NULL -> false
                    is String -> value.isNotBlank()
                    is JSONArray -> value.length() > 0
                    is JSONObject -> value.length() > 0
                    else -> false
                }
            }) return "non_empty_source_script_field_not_reviewed"
        if (Regex("(?i)\\b(eval|Function|fetch|XMLHttpRequest|WebSocket)\\s*\\(").containsMatchIn(sourceJson)) {
            return "dynamic_code_or_remote_network_execution_marker"
        }
        if (Regex("(?i)https?://[^\\s\\\"']+\\.js(?:[?#][^\\s\\\"']*)?").containsMatchIn(sourceJson)) {
            return "remote_script_reference_not_reviewed"
        }
        return inspectSensitiveData(source)
    }

    private fun inspectSensitiveData(value: Any?): String? {
        fun normalizedKey(key: String): String = key.lowercase().filter(Char::isLetterOrDigit)
        fun isSensitiveKey(key: String): Boolean = normalizedKey(key) in setOf(
            "imei", "androidid", "openudid", "apikey", "xapikey", "apisecret",
            "deviceid", "uid", "token", "accesstoken", "refreshtoken",
            "cookie", "setcookie", "authorization", "proxyauthorization",
            "password", "secret", "credential",
        )
        fun inspectValue(current: Any?): String? {
            when (current) {
                is JSONObject -> {
                    val keys = current.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (isSensitiveKey(key)) return "embedded_sensitive_field_${normalizedKey(key)}"
                        inspectValue(current.opt(key))?.let { return it }
                    }
                }
                is JSONArray -> {
                    for (index in 0 until current.length()) inspectValue(current.opt(index))?.let { return it }
                }
                is String -> {
                    val header = Regex("(?im)^\\s*(cookie|set-cookie|authorization|proxy-authorization|x-api-key|api-key)\\s*:")
                        .find(current)
                    if (header != null) return "embedded_sensitive_header_${normalizedKey(header.groupValues[1])}"
                    val queryKey = Regex("(?i)(?:[?&]|%3[fF]|%26)([^=&#\\s]+)=")
                        .findAll(current)
                        .map { it.groupValues[1] }
                        .firstOrNull(::isSensitiveKey)
                    if (queryKey != null) return "embedded_sensitive_url_parameter_${normalizedKey(queryKey)}"
                    val nestedText = current.trim()
                    if (nestedText.startsWith("{") || nestedText.startsWith("[")) {
                        val nested: Any? = runCatching {
                            if (nestedText.startsWith("{")) JSONObject(nestedText) else JSONArray(nestedText)
                        }.getOrNull()
                        if (nested != null) inspectValue(nested)?.let { return it }
                    }
                }
            }
            return null
        }
        return inspectValue(value)
    }

    private fun sanitizeDiagnostic(message: String): String {
        var safe = Regex("(?i)(cookie|set-cookie|authorization|proxy-authorization|x-api-key|api[_-]?key|api[_-]?secret|access[_-]?token|refresh[_-]?token|password|secret)(\\s*[:=]\\s*)[^\\s,;]+")
            .replace(message) { "${it.groupValues[1]}${it.groupValues[2]}<redacted>" }
        safe = Regex("https?://[^\\s\\\"'<>]+").replace(safe, "<url>")
        safe = Regex("[\\r\\n\\t]+").replace(safe, " ")
        return safe.take(1_000)
    }

    private suspend fun <T> runStage(
        stages: JSONArray,
        stageName: String,
        action: suspend () -> EngineResult<T>,
    ): T? {
        val started = SystemClock.elapsedRealtime()
        val timeoutMillis = if (stageName == "search") 20_000L else 15_000L
        return try {
            when (val result = withTimeout(timeoutMillis) { action() }) {
                is EngineResult.Success -> {
                    addStage(stages, stageName, "pass", SystemClock.elapsedRealtime() - started)
                    result.value
                }
                is EngineResult.Failure -> {
                    addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, classify(result), errorCode = result.code.name, diagnostic = sanitizeDiagnostic(buildString {
                        append(result.message)
                        result.cause?.let { cause ->
                            append(" | cause=")
                            append(cause.javaClass.name)
                            cause.stackTrace.take(6).forEach { frame ->
                                append(" <- ")
                                append(frame.className)
                                append(".")
                                append(frame.methodName)
                                append(":")
                                append(frame.lineNumber)
                            }
                        }
                    }))
                    null
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "source_rule_or_parser_timeout", errorCode = "STAGE_TIMEOUT", diagnostic = "Stage exceeded ${timeoutMillis}ms; investigate rule/parser execution before external-site attribution")
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: LinkageError) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "runtime_missing_class_" + error.javaClass.simpleName, errorCode = error.javaClass.simpleName, diagnostic = sanitizeDiagnostic(error.message ?: error.javaClass.name))
            null
        } catch (error: Exception) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "runtime_exception_" + error.javaClass.simpleName, errorCode = error.javaClass.simpleName, diagnostic = sanitizeDiagnostic(error.message ?: error.javaClass.name))
            null
        }
    }

    private fun addStage(
        stages: JSONArray,
        stage: String,
        status: String,
        elapsedMillis: Long,
        classification: String? = null,
        errorCode: String? = null,
        diagnostic: String? = null,
    ) {
        val item = JSONObject()
            .put("stage", stage)
            .put("status", status)
            .put("elapsedMillis", elapsedMillis)
        if (classification != null) item.put("classification", classification)
        if (errorCode != null) item.put("errorCode", errorCode)
        if (diagnostic != null) item.put("diagnostic", diagnostic)
        stages.put(item)
    }

    private fun classify(failure: EngineResult.Failure): String {
        return when (failure.code) {
            app.badcat.engine.EngineErrorCode.NETWORK -> {
                val match = Regex("HTTP\\s+(\\d{3})", RegexOption.IGNORE_CASE).find(failure.message)
                val causeName = failure.cause?.javaClass?.simpleName.orEmpty()
                when {
                    match != null -> "http_site_response_" + match.groupValues[1]
                    causeName.contains("Timeout", ignoreCase = true) ||
                        Regex("(?i)timeout|timed out").containsMatchIn(failure.message) -> "network_transport_timeout"
                    causeName.contains("UnknownHost", ignoreCase = true) -> "dns_resolution_failure"
                    causeName.contains("SSL", ignoreCase = true) ||
                        causeName.contains("Certificate", ignoreCase = true) ||
                        Regex("(?i)TLS|SSL|certificate").containsMatchIn(failure.message) -> "tls_handshake_or_certificate"
                    else -> "network_transport_dns_tls_or_http"
                }
            }
            app.badcat.engine.EngineErrorCode.PARSE -> if (failure.message.contains("Legado CSS")) "pinned_upstream_css_parser_failure" else "source_rule_or_resource_failure"
            app.badcat.engine.EngineErrorCode.NOT_FOUND -> "source_rule_or_resource_failure"
            app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE -> "unsupported_rule_or_runtime_api"
            app.badcat.engine.EngineErrorCode.RULE_TIMEOUT -> "runtime_rule_timeout"
            app.badcat.engine.EngineErrorCode.INVALID_SOURCE -> "invalid_source_or_rule"
            app.badcat.engine.EngineErrorCode.CANCELLED -> "cancelled"
            app.badcat.engine.EngineErrorCode.UNKNOWN -> "runtime_failure"
        }
    }


    private class RecordingRuntimeDiagnostics : SourceRuntimeDiagnostics {
        private val lock = Any()
        private val searches = linkedMapOf<String, MutableList<SourceSearchPhaseDiagnostic>>()
        private val httpRequests = linkedMapOf<String, MutableList<SourceHttpRequestDiagnostic>>()
        private val scripts = linkedMapOf<String, MutableList<SourceScriptEvaluationDiagnostic>>()

        override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
            synchronized(lock) { searches.getOrPut(event.sourceIdentityHash) { mutableListOf() }.add(event) }
        }

        override fun onHttpRequest(event: SourceHttpRequestDiagnostic) {
            synchronized(lock) { httpRequests.getOrPut(event.sourceIdentityHash) { mutableListOf() }.add(event) }
        }

        override fun onScriptEvaluation(event: SourceScriptEvaluationDiagnostic) {
            synchronized(lock) { scripts.getOrPut(event.sourceIdentityHash) { mutableListOf() }.add(event) }
        }

        fun searchEvents(sourceId: String): List<SourceSearchPhaseDiagnostic> =
            synchronized(lock) { searches[sourceIdentityHashForDiagnostics(sourceId)]?.toList().orEmpty() }

        fun httpEvents(sourceId: String): List<SourceHttpRequestDiagnostic> =
            synchronized(lock) { httpRequests[sourceIdentityHashForDiagnostics(sourceId)]?.toList().orEmpty() }

        fun scriptEvents(sourceId: String): List<SourceScriptEvaluationDiagnostic> =
            synchronized(lock) { scripts[sourceIdentityHashForDiagnostics(sourceId)]?.toList().orEmpty() }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it)
        }
    }
}
