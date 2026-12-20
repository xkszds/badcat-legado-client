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
    private const val MAX_STYLESHEET_FILES = 16
    private const val MAX_IMPORT_DEPTH = 4
    private const val MAX_STYLESHEET_CHARS = 512 * 1024
    private const val MAX_TOTAL_STYLESHEET_CHARS = 2 * 1024 * 1024
    private const val REQUEST_TIMEOUT_MILLIS = 15_000L

    internal data class CssImport(val start: Int, val end: Int, val href: String)
    private data class FetchBudget(var files: Int = 0, var chars: Int = 0)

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
        val cache = LinkedHashMap<String, String>()
        val budget = FetchBudget()
        for (href in hrefs) {
            if (!isRequestCurrent()) return null
            val css = fetchStylesheet(
                href = href,
                baseUrl = baseUrl,
                models = models,
                isRequestCurrent = isRequestCurrent,
                depth = 0,
                visiting = LinkedHashSet(),
                cache = cache,
                budget = budget,
            ) ?: return null
            stylesheets[href] = css
        }
        if (!isRequestCurrent()) return null
        return java.util.Collections.unmodifiableMap(LinkedHashMap(stylesheets))
    }

    internal fun findCssImports(css: String): List<CssImport>? {
        val imports = ArrayList<CssImport>()
        var index = 0
        var quote: Char? = null
        var escaped = false
        var comment = false
        var braceDepth = 0
        var parenDepth = 0
        while (index < css.length) {
            val char = css[index]
            if (comment) {
                if (char == '*' && css.getOrNull(index + 1) == '/') {
                    comment = false
                    index += 2
                } else index++
                continue
            }
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                index++
                continue
            }
            if (char == '/' && css.getOrNull(index + 1) == '*') {
                comment = true
                index += 2
                continue
            }
            if (char == '"' || char == '\'') {
                quote = char
                index++
                continue
            }
            when (char) {
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth-- else return null
                '(' -> parenDepth++
                ')' -> if (parenDepth > 0) parenDepth-- else return null
            }
            if (braceDepth == 0 && parenDepth == 0 &&
                css.regionMatches(index, "@import", 0, 7, ignoreCase = true) &&
                (index == 0 || css[index - 1].isWhitespace() || css[index - 1] == ';' || css[index - 1] == '}')
            ) {
                val end = findImportTerminator(css, index) ?: return null
                val statement = css.substring(index, end + 1)
                val parsed = IMPORT_PATTERN.matchEntire(statement) ?: return null
                val href = (1..5).firstNotNullOfOrNull { group ->
                    parsed.groups[group]?.value?.takeIf(String::isNotBlank)
                } ?: return null
                val media = parsed.groups[6]?.value.orEmpty().trim().lowercase()
                if (media == "print") {
                    imports += CssImport(index, end + 1, "")
                    index = end + 1
                    continue
                }
                if (media.isNotBlank() && media !in setOf("all", "screen")) return null
                if (href.startsWith("javascript:", true) || href.startsWith("data:", true)) return null
                imports += CssImport(index, end + 1, href)
                index = end + 1
                continue
            }
            index++
        }
        if (quote != null || comment || braceDepth != 0 || parenDepth != 0) return null
        return imports
    }

    private fun findImportTerminator(css: String, start: Int): Int? {
        var index = start
        var quote: Char? = null
        var escaped = false
        var comment = false
        var parenDepth = 0
        while (index < css.length) {
            val char = css[index]
            if (comment) {
                if (char == '*' && css.getOrNull(index + 1) == '/') {
                    comment = false
                    index += 2
                } else index++
                continue
            }
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                index++
                continue
            }
            if (char == '/' && css.getOrNull(index + 1) == '*') {
                comment = true
                index += 2
                continue
            }
            if (char == '"' || char == '\'') {
                quote = char
                index++
                continue
            }
            when (char) {
                '(' -> parenDepth++
                ')' -> if (parenDepth > 0) parenDepth-- else return null
                ';' -> if (parenDepth == 0) return index
            }
            index++
        }
        return null
    }

    private suspend fun fetchStylesheet(
        href: String,
        baseUrl: String,
        models: LegadoPageLayoutModels,
        isRequestCurrent: () -> Boolean,
        depth: Int,
        visiting: MutableSet<String>,
        cache: MutableMap<String, String>,
        budget: FetchBudget,
    ): String? {
        if (depth > MAX_IMPORT_DEPTH || !isRequestCurrent()) return null
        val request = AnalyzeUrl(
            mUrl = href,
            baseUrl = baseUrl,
            source = models.source,
            ruleData = models.book,
            chapter = models.chapter,
            readTimeout = REQUEST_TIMEOUT_MILLIS,
            callTimeout = REQUEST_TIMEOUT_MILLIS,
        )
        val requestUrl = request.url
        cache[requestUrl]?.let { return it }
        if (!visiting.add(requestUrl)) return null
        try {
            if (++budget.files > MAX_STYLESHEET_FILES) return null
            val response = try {
                withContext(Dispatchers.IO) {
                    withTimeout(REQUEST_TIMEOUT_MILLIS) {
                        request.getStrResponseAwait(useWebView = false)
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
            budget.chars += css.length
            if (budget.chars > MAX_TOTAL_STYLESHEET_CHARS) return null
            val imports = findCssImports(css) ?: return null
            if (imports.isEmpty()) {
                cache[requestUrl] = css
                cache[response.url] = css
                return css
            }
            val expanded = StringBuilder(css.length)
            var cursor = 0
            for (import in imports) {
                expanded.append(css, cursor, import.start)
                if (import.href.isNotBlank()) {
                    val importedCss = fetchStylesheet(
                        href = import.href,
                        baseUrl = response.url,
                        models = models,
                        isRequestCurrent = isRequestCurrent,
                        depth = depth + 1,
                        visiting = visiting,
                        cache = cache,
                        budget = budget,
                    ) ?: return null
                    expanded.append(importedCss)
                }
                cursor = import.end
            }
            expanded.append(css.substring(cursor))
            val result = expanded.toString()
            cache[requestUrl] = result
            cache[response.url] = result
            return result
        } finally {
            visiting.remove(requestUrl)
        }
    }


    private val IMPORT_PATTERN = Regex(
        """(?is)^@import\s+(?:url\(\s*(?:"([^"]+)"|'([^']+)'|([^\s)]+))\s*\)|"([^"]+)"|'([^']+)')\s*([^;]*);$""",
    )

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
