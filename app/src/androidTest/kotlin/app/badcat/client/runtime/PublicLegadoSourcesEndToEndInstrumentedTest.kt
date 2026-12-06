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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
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
                    )
                    sourceReport.put("e2eStatus", "import_failed")
                    continue
                }
                importedCount++
                addStage(stages, "import", "pass", SystemClock.elapsedRealtime() - importStarted)

                val exploreRule = sourceObject.optJSONObject("ruleExplore")
                if (exploreRule != null && sourceObject.optString("exploreUrl").isNotBlank()) {
                    val explore = runStage(stages, "explore") {
                        engine.explore(sourceId, "", 1)
                    }
                    sourceReport.put("exploreResultCount", explore?.size ?: -1)
                }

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
                    addStage(stages, "search_result_validation", "fail", 0L, "site_no_match_or_search_rule_mismatch")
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
                    addStage(stages, "search_result_validation", "fail", 0L, "invalid_book_candidate")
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
                    addStage(stages, "detail_validation", "fail", 0L, "source_rule_failure")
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
                    addStage(stages, "toc_validation", "fail", 0L, "empty_table_of_contents")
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
                        addStage(stages, "content_validation_" + (chapterIndex + 1), "fail", 0L, "empty_chapter_body")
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

    private fun securityBlockReason(source: JSONObject): String? {
        val sourceJson = source.toString()
        if (Regex("(?is)<\\s*js\\s*>|@js:").containsMatchIn(sourceJson)) return "executable_source_js_not_reviewed"
        val scriptFields = listOf("jsLib", "loginCheckJs", "eventListener", "customButton")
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
        if (Regex("(?i)https?://[^\\s\"']+\\.js(?:[?#][^\\s\"']*)?").containsMatchIn(sourceJson)) {
            return "remote_script_reference_not_reviewed"
        }
        if (Regex("(?i)\"(password|authorization|accessToken|apiKey|secret|cookie)\"\\s*:").containsMatchIn(sourceJson)) {
            return "embedded_credential_or_cookie_field"
        }
        return null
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
                    addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, classify(result))
                    null
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "source_rule_or_parser_timeout")
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: LinkageError) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "runtime_missing_class_" + error.javaClass.simpleName)
            null
        } catch (error: Exception) {
            addStage(stages, stageName, "fail", SystemClock.elapsedRealtime() - started, "runtime_exception_" + error.javaClass.simpleName)
            null
        }
    }

    private fun addStage(
        stages: JSONArray,
        stage: String,
        status: String,
        elapsedMillis: Long,
        classification: String? = null,
    ) {
        val item = JSONObject()
            .put("stage", stage)
            .put("status", status)
            .put("elapsedMillis", elapsedMillis)
        if (classification != null) item.put("classification", classification)
        stages.put(item)
    }

    private fun classify(failure: EngineResult.Failure): String {
        return when (failure.code) {
            app.badcat.engine.EngineErrorCode.NETWORK -> {
                val match = Regex("HTTP\\s+(\\d{3})", RegexOption.IGNORE_CASE).find(failure.message)
                if (match != null) "http_site_response_" + match.groupValues[1]
                else if (Regex("(?i)timeout|timed out").containsMatchIn(failure.message)) "source_rule_or_parser_timeout"
                else if (Regex("(?i)TLS|SSL|certificate").containsMatchIn(failure.message)) "tls_handshake_or_certificate"
                else "network_transport_dns_tls_or_http"
            }
            app.badcat.engine.EngineErrorCode.PARSE,
            app.badcat.engine.EngineErrorCode.NOT_FOUND -> "source_rule_or_resource_failure"
            app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE -> "unsupported_rule_or_runtime_api"
            app.badcat.engine.EngineErrorCode.RULE_TIMEOUT -> "runtime_rule_timeout"
            app.badcat.engine.EngineErrorCode.INVALID_SOURCE -> "invalid_source_or_rule"
            app.badcat.engine.EngineErrorCode.CANCELLED -> "cancelled"
            app.badcat.engine.EngineErrorCode.UNKNOWN -> "runtime_failure"
        }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it)
        }
    }
}
