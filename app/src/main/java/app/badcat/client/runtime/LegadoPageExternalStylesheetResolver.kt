package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.AnalyzeUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Resolves linked stylesheets through the chapter's real Legado source context.
 * It deliberately fails closed: native pagination must not publish a page whose
 * visual CSS differs because an authenticated stylesheet was skipped.
 */
internal object LegadoPageExternalStylesheetResolver {
    private const val MAX_STYLESHEETS = 8
    private const val MAX_STYLESHEET_CHARS = 512 * 1024
    private const val MAX_TOTAL_STYLESHEET_CHARS = 2 * 1024 * 1024
    private const val REQUEST_TIMEOUT_MILLIS = 15_000L

    fun isStylesheetLink(tag: String): Boolean {
        val attributes = parseAttributes(tag)
        val rel = attributes["rel"].orEmpty().lowercase().split(Regex("""\s+"""))
        if ("stylesheet" !in rel || "alternate" in rel) return false
        if (Regex("""(?i)\bdisabled(?:\s|=|/?>)""").containsMatchIn(tag)) return false
        val media = attributes["media"].orEmpty().trim().lowercase()
        return media.isBlank() || media == "all" || media == "screen"
    }

    fun stylesheetHref(tag: String): String? =
        parseAttributes(tag)["href"]?.let(::decodeHtmlAttribute)?.takeIf(String::isNotBlank)

    fun extractStylesheetHrefs(htmlDocuments: Iterable<String>): List<String>? {
        val hrefs = LinkedHashSet<String>()
        val linkPattern = Regex("""(?is)<link\b[^>]*>""")
        for (document in htmlDocuments) {
            for (match in linkPattern.findAll(document)) {
                val tag = match.value
                val attributes = parseAttributes(tag)
                val rel = attributes["rel"].orEmpty().lowercase().split(Regex("""\s+"""))
                if ("stylesheet" !in rel || "alternate" in rel ||
                    Regex("""(?i)\bdisabled(?:\s|=|/?>)""").containsMatchIn(tag)
                ) continue
                val media = attributes["media"].orEmpty().trim().lowercase()
                if (media == "print") continue
                if (media.isNotBlank() && media !in setOf("all", "screen")) return null
                val href = stylesheetHref(tag) ?: return null
                if (href.startsWith("javascript:", true) || href.startsWith("data:", true)) return null
                hrefs += href
                if (hrefs.size > MAX_STYLESHEETS) return null
            }
        }
        return hrefs.toList()
    }

    suspend fun resolve(
        models: LegadoPageLayoutModels,
        htmlDocuments: Iterable<String>,
        isRequestCurrent: () -> Boolean,
    ): Map<String, String>? {
        val hrefs = extractStylesheetHrefs(htmlDocuments) ?: return null
        if (hrefs.isEmpty()) return emptyMap()
        val baseUrl = models.chapter.baseUrl.ifBlank { models.chapter.url }
        if (baseUrl.isBlank()) return null
        val stylesheets = LinkedHashMap<String, String>()
        var totalChars = 0
        for (href in hrefs) {
            if (!isRequestCurrent()) return null
            val response = try {
                withContext(Dispatchers.IO) {
                    withTimeout(REQUEST_TIMEOUT_MILLIS) {
                        AnalyzeUrl(
                            mUrl = href,
                            baseUrl = baseUrl,
                            source = models.source,
                            ruleData = models.book,
                            chapter = models.chapter,
                            readTimeout = REQUEST_TIMEOUT_MILLIS,
                            callTimeout = REQUEST_TIMEOUT_MILLIS,
                        ).getStrResponseAwait(useWebView = false)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return null
            }
            if (!isRequestCurrent() || !response.isSuccessful()) return null
            val css = response.body.orEmpty()
            if (css.length > MAX_STYLESHEET_CHARS) return null
            totalChars += css.length
            if (totalChars > MAX_TOTAL_STYLESHEET_CHARS) return null
            stylesheets[href] = css
        }
        if (!isRequestCurrent()) return null
        return java.util.Collections.unmodifiableMap(LinkedHashMap(stylesheets))
    }

    private fun parseAttributes(tag: String): Map<String, String> {
        val pattern = Regex(
            """(?is)(?:^|\s)([A-Za-z_:][A-Za-z0-9_:.-]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        )
        return pattern.findAll(tag).associate { match ->
            val name = match.groupValues[1].lowercase()
            val value = match.groupValues[2].ifEmpty {
                match.groupValues[3].ifEmpty { match.groupValues[4] }
            }
            name to value
        }
    }

    private fun decodeHtmlAttribute(value: String): String =
        value.replace("&amp;", "&", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
}
