package app.badcat.client.runtime

import android.content.Context
import app.badcat.engine.BadcatPpRule
import app.badcat.engine.BadcatWapRuleCandidateAnalyzer
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceDocument
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

/** App-private verified WAP rule overlay. Raw DOM samples are memory-only and never persisted. */
object BadcatWapGeneratedRuleStore {
    private const val PREFERENCES = "badcat_wap_verified_pprule_overlay"
    private const val VERSION = 1
    private const val MAX_PENDING_HOSTS = 4
    private const val MAX_SAMPLE_URL_CHARS = 16 * 1024
    private const val MAX_XPATH_CHARS = 16 * 1024
    private const val MAX_RECORD_CHARS = 64 * 1024
    private val lock = Any()

    private data class PendingContent(
        val document: SourceDocument,
        val candidate: BadcatWapRuleCandidateAnalyzer.ContentCandidate,
    )
    private data class PendingToc(
        val document: SourceDocument,
        val candidate: BadcatWapRuleCandidateAnalyzer.TocCandidate,
    )
    private data class PendingIdentity(
        val document: SourceDocument,
        val candidate: BadcatWapRuleCandidateAnalyzer.IdentityCandidate,
    )

    private val pendingContent = LinkedHashMap<String, PendingContent>(MAX_PENDING_HOSTS, 0.75f, true)
    private val pendingToc = LinkedHashMap<String, PendingToc>(MAX_PENDING_HOSTS, 0.75f, true)
    private val pendingIdentity = LinkedHashMap<String, PendingIdentity>(MAX_PENDING_HOSTS * 2, 0.75f, true)

    fun loadVerifiedContentRule(context: Context, url: String): EngineResult<BadcatPpRule?> =
        loadVerifiedRule(context, url, toc = false)

    fun loadVerifiedTocRule(context: Context, url: String): EngineResult<BadcatPpRule?> =
        loadVerifiedRule(context, url, toc = true)

    private fun loadVerifiedRule(context: Context, url: String, toc: Boolean): EngineResult<BadcatPpRule?> {
        val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(url)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Generated WAP rule lookup requires a safe HTTP(S) URL")
        return try {
            val raw = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(storageKey(host, toc), null) ?: return EngineResult.Success(null)
            if (raw.length > MAX_RECORD_CHARS) return EngineResult.Success(null)
            val record = JSONObject(raw)
            val samples = record.optJSONArray("sampleUrls") ?: return EngineResult.Success(null)
            val sampleUrls = (0 until samples.length()).map { samples.optString(it) }
            if (record.optInt("version") != VERSION ||
                !record.optBoolean("verified") ||
                record.optString("host") != host ||
                record.optString("xpath").isBlank() ||
                record.optString("xpath").length > MAX_XPATH_CHARS ||
                sampleUrls.size < 2 ||
                sampleUrls.distinct().size < 2 ||
                sampleUrls.any {
                    it.length > MAX_SAMPLE_URL_CHARS ||
                        BadcatWapRuleCandidateAnalyzer.normalizedHost(it) != host
                }
            ) return EngineResult.Success(null)
            EngineResult.Success(BadcatPpRule(ruleTypeValue = 1, pageRule = record.getString("xpath")))
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Verified WAP rule overlay is malformed", error)
        }
    }

    fun loadVerifiedIdentityRule(
        context: Context,
        url: String,
        field: BadcatWapRuleCandidateAnalyzer.IdentityField,
    ): EngineResult<BadcatPpRule?> {
        val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(url)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Generated WAP identity lookup requires a safe HTTP(S) URL")
        return loadVerifiedRuleByKey(context, url, identityStorageKey(host, field))
    }

    /** Two distinct detail pages must confirm each generated identity selector before activation. */
    fun observeIdentitySample(
        context: Context,
        document: SourceDocument,
        field: BadcatWapRuleCandidateAnalyzer.IdentityField,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<BadcatPpRule?> {
        coroutineContext?.ensureActive()
        val host = safeSampleHost(document)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP identity learning requires a safe HTTP(S) detail URL")
        val discovered = BadcatWapRuleCandidateAnalyzer.discoverIdentityCandidates(document, field, 1, coroutineContext)
        val candidate = (discovered as? EngineResult.Success)?.value?.firstOrNull()
        val pendingKey = identityStorageKey(host, field)
        synchronized(lock) {
            coroutineContext?.ensureActive()
            val previous = pendingIdentity[pendingKey]
            if (previous == null || previous.document.url == document.url) {
                if (candidate != null && previous?.document?.url != document.url) {
                    pendingIdentity[pendingKey] = PendingIdentity(document, candidate)
                    trimPending(pendingIdentity)
                }
                return EngineResult.Success(null)
            }
            val verified = BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(
                previous.candidate, listOf(previous.document, document), coroutineContext,
            )
            if (verified !is EngineResult.Success || !verified.value) {
                if (candidate != null) pendingIdentity[pendingKey] = PendingIdentity(document, candidate)
                else pendingIdentity.remove(pendingKey)
                return EngineResult.Success(null)
            }
            coroutineContext?.ensureActive()
            persistVerifiedRule(
                context = context,
                host = host,
                key = pendingKey,
                xpath = previous.candidate.xpath,
                confidence = previous.candidate.confidence,
                firstUrl = previous.document.url,
                secondUrl = document.url,
            )?.let { return EngineResult.Failure(EngineErrorCode.PARSE, it) }
            pendingIdentity.remove(pendingKey)
            return EngineResult.Success(previous.candidate.rule)
        }
    }

    fun invalidateVerifiedIdentityRule(
        context: Context,
        url: String,
        field: BadcatWapRuleCandidateAnalyzer.IdentityField,
    ): Boolean {
        val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(url) ?: return false
        return context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().remove(identityStorageKey(host, field)).commit()
    }

    private fun loadVerifiedRuleByKey(context: Context, url: String, key: String): EngineResult<BadcatPpRule?> {
        return try {
            val raw = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(key, null) ?: return EngineResult.Success(null)
            if (raw.length > MAX_RECORD_CHARS) return EngineResult.Success(null)
            val record = JSONObject(raw)
            val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(url) ?: return EngineResult.Success(null)
            val samples = record.optJSONArray("sampleUrls") ?: return EngineResult.Success(null)
            val sampleUrls = (0 until samples.length()).map { samples.optString(it) }
            if (record.optInt("version") != VERSION || !record.optBoolean("verified") ||
                record.optString("host") != host || record.optString("xpath").isBlank() ||
                record.optString("xpath").length > MAX_XPATH_CHARS || sampleUrls.size < 2 ||
                sampleUrls.distinct().size < 2 || sampleUrls.any {
                    it.length > MAX_SAMPLE_URL_CHARS || BadcatWapRuleCandidateAnalyzer.normalizedHost(it) != host
                }
            ) return EngineResult.Success(null)
            EngineResult.Success(BadcatPpRule(ruleTypeValue = 1, pageRule = record.getString("xpath")))
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Verified WAP identity overlay is malformed", error)
        }
    }

    /** Two distinct chapter pages on one exact Host are required before a content XPath is stored. */
    fun observeChapterSample(
        context: Context,
        document: SourceDocument,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<BadcatPpRule?> {
        coroutineContext?.ensureActive()
        val host = safeSampleHost(document)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP rule learning requires a safe HTTP(S) chapter URL")
        val discovered = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document, 1, coroutineContext)
        val candidate = (discovered as? EngineResult.Success)?.value?.firstOrNull()
        synchronized(lock) {
            coroutineContext?.ensureActive()
            val previous = pendingContent[host]
            if (previous == null || previous.document.url == document.url) {
                if (candidate != null && previous?.document?.url != document.url) {
                    pendingContent[host] = PendingContent(document, candidate)
                    trimPending(pendingContent)
                }
                return EngineResult.Success(null)
            }
            val verified = BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(
                previous.candidate, listOf(previous.document, document), coroutineContext,
            )
            if (verified !is EngineResult.Success || !verified.value) {
                if (candidate != null) pendingContent[host] = PendingContent(document, candidate)
                else pendingContent.remove(host)
                return EngineResult.Success(null)
            }
            coroutineContext?.ensureActive()
            persistVerifiedRule(
                context = context,
                host = host,
                key = storageKey(host, toc = false),
                xpath = previous.candidate.xpath,
                confidence = previous.candidate.confidence,
                firstUrl = previous.document.url,
                secondUrl = document.url,
            )?.let { return EngineResult.Failure(EngineErrorCode.PARSE, it) }
            pendingContent.remove(host)
            return EngineResult.Success(previous.candidate.rule)
        }
    }

    /** Two distinct detail pages on one exact Host must confirm the same chapter-link XPath. */
    fun observeDetailSample(
        context: Context,
        document: SourceDocument,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<BadcatPpRule?> {
        coroutineContext?.ensureActive()
        val host = safeSampleHost(document)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP rule learning requires a safe HTTP(S) detail URL")
        val discovered = BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(document, 1, coroutineContext)
        val candidate = (discovered as? EngineResult.Success)?.value?.firstOrNull()
        synchronized(lock) {
            coroutineContext?.ensureActive()
            val previous = pendingToc[host]
            if (previous == null || previous.document.url == document.url) {
                if (candidate != null && previous?.document?.url != document.url) {
                    pendingToc[host] = PendingToc(document, candidate)
                    trimPending(pendingToc)
                }
                return EngineResult.Success(null)
            }
            val verified = BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(
                previous.candidate, listOf(previous.document, document), coroutineContext,
            )
            if (verified !is EngineResult.Success || !verified.value) {
                if (candidate != null) pendingToc[host] = PendingToc(document, candidate)
                else pendingToc.remove(host)
                return EngineResult.Success(null)
            }
            coroutineContext?.ensureActive()
            persistVerifiedRule(
                context = context,
                host = host,
                key = storageKey(host, toc = true),
                xpath = previous.candidate.xpath,
                confidence = previous.candidate.confidence,
                firstUrl = previous.document.url,
                secondUrl = document.url,
            )?.let { return EngineResult.Failure(EngineErrorCode.PARSE, it) }
            pendingToc.remove(host)
            return EngineResult.Success(previous.candidate.rule)
        }
    }

    fun invalidateVerifiedContentRule(context: Context, url: String): Boolean =
        invalidateVerifiedRule(context, url, toc = false)

    fun invalidateVerifiedTocRule(context: Context, url: String): Boolean =
        invalidateVerifiedRule(context, url, toc = true)

    private fun invalidateVerifiedRule(context: Context, url: String, toc: Boolean): Boolean {
        val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(url) ?: return false
        return context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().remove(storageKey(host, toc)).commit()
    }

    private fun persistVerifiedRule(
        context: Context,
        host: String,
        key: String,
        xpath: String,
        confidence: Double,
        firstUrl: String,
        secondUrl: String,
    ): String? {
        if (firstUrl.length > MAX_SAMPLE_URL_CHARS || secondUrl.length > MAX_SAMPLE_URL_CHARS) {
            return "Verified WAP rule sample URL exceeds the configured size limit"
        }
        if (xpath.isBlank() || xpath.length > MAX_XPATH_CHARS) {
            return "Verified WAP rule XPath exceeds the configured size limit"
        }
        val record = JSONObject()
            .put("version", VERSION)
            .put("host", host)
            .put("xpath", xpath)
            .put("confidence", confidence)
            .put("sampleUrls", JSONArray().put(firstUrl).put(secondUrl))
            .put("verified", true)
            .put("verifiedAt", System.currentTimeMillis())
        val saved = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putString(key, record.toString()).commit()
        return if (saved) null else "Verified WAP rule overlay could not be persisted"
    }

    private fun safeSampleHost(document: SourceDocument): String? =
        document.url.takeIf { it.length <= MAX_SAMPLE_URL_CHARS }
            ?.let(BadcatWapRuleCandidateAnalyzer::normalizedHost)

    private fun storageKey(host: String, toc: Boolean): String = if (toc) "$host#toc" else host

    private fun identityStorageKey(host: String, field: BadcatWapRuleCandidateAnalyzer.IdentityField): String =
        "$host#identity-${if (field == BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME) "name" else "author"}"

    private fun <T> trimPending(values: LinkedHashMap<String, T>) {
        while (values.size > MAX_PENDING_HOSTS) {
            val iterator = values.entries.iterator()
            if (!iterator.hasNext()) break
            iterator.next()
            iterator.remove()
        }
    }

    internal fun clearForTests() {
        synchronized(lock) {
            pendingContent.clear()
            pendingToc.clear()
            pendingIdentity.clear()
        }
    }
}
