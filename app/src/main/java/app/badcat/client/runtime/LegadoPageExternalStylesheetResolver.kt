package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.AnalyzeUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.jsoup.parser.Parser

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

    internal enum class ScreenMediaApplicability { ACTIVE, INACTIVE, UNSUPPORTED }

    /**
     * Evaluate only media conditions whose result is deterministic for this screen reader.
     * A comma-separated query list is OR: one definitely-active branch makes the list active.
     */
    internal fun classifyScreenMedia(media: String?): ScreenMediaApplicability {
        val value = stripMediaComments(trimCssWhitespace(media.orEmpty()))
            ?: return ScreenMediaApplicability.UNSUPPORTED
        if (value.isEmpty()) return ScreenMediaApplicability.ACTIVE
        val alternatives = splitMediaAlternatives(value) ?: return ScreenMediaApplicability.UNSUPPORTED
        val normalized = alternatives.map { query ->
            trimCssWhitespace(query).lowercase().replace(Regex("[\\t\\n\\u000C\\r ]+"), " ")
        }
        val alternativesState = normalized.map { query ->
            val negated = query.startsWith("not ")
            val only = query.startsWith("only ")
            if (negated && only) {
                ScreenMediaApplicability.UNSUPPORTED
            } else {
                val mediaType = when {
                    negated -> query.removePrefix("not ")
                    only -> query.removePrefix("only ")
                    else -> query
                }
                // Simple but unknown media types are valid non-matches in this screen-only
                // reader. Compound feature expressions remain fail-closed until evaluated
                // against the actual reader viewport.
                if (!Regex("""-?[_a-z][_a-z0-9-]*""").matches(mediaType)) {
                    ScreenMediaApplicability.UNSUPPORTED
                } else {
                    val matchesScreen = mediaType == "all" || mediaType == "screen"
                    val applies = if (negated) !matchesScreen else matchesScreen
                    if (applies) ScreenMediaApplicability.ACTIVE
                    else ScreenMediaApplicability.INACTIVE
                }
            }
        }
        return when {
            alternativesState.any { it == ScreenMediaApplicability.ACTIVE } ->
                ScreenMediaApplicability.ACTIVE
            alternativesState.all { it == ScreenMediaApplicability.INACTIVE } ->
                ScreenMediaApplicability.INACTIVE
            else -> ScreenMediaApplicability.UNSUPPORTED
        }
    }

    /**
     * CSS comments are removed before media-query tokenization. Preserve quoted text and
     * escapes, and reject an unterminated comment rather than guessing at its meaning.
     */
    private fun stripMediaComments(media: String): String? {
        val result = StringBuilder(media.length)
        var quote: Char? = null
        var escaped = false
        var index = 0
        while (index < media.length) {
            val char = media[index]
            if (quote != null) {
                result.append(char)
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                index++
                continue
            }
            if (char == '"' || char == '\'') {
                quote = char
                result.append(char)
                index++
                continue
            }
            if (char == '/' && media.getOrNull(index + 1) == '*') {
                val end = media.indexOf("*/", index + 2)
                if (end < 0) return null
                index = end + 2
                continue
            }
            result.append(char)
            index++
        }
        return if (quote == null && !escaped) result.toString() else null
    }

    private fun trimCssWhitespace(value: String): String {
        var start = 0
        var end = value.length
        while (start < end && isHtmlWhitespace(value[start])) start++
        while (end > start && isHtmlWhitespace(value[end - 1])) end--
        return value.substring(start, end)
    }

    private fun splitMediaAlternatives(media: String): List<String>? {
        val alternatives = ArrayList<String>()
        var start = 0
        var parentheses = 0
        var quote: Char? = null
        var escaped = false
        for (index in media.indices) {
            val char = media[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                continue
            }
            if (escaped) {
                escaped = false
                continue
            }
            when (char) {
                '\\' -> escaped = true
                '"', '\'' -> quote = char
                '(' -> parentheses++
                ')' -> {
                    if (parentheses == 0) return null
                    parentheses--
                }
                ',' -> if (parentheses == 0) {
                    alternatives += media.substring(start, index)
                    start = index + 1
                }
            }
        }
        if (quote != null || escaped || parentheses != 0) return null
        alternatives += media.substring(start)
        if (alternatives.any { trimCssWhitespace(it).isEmpty() }) return null
        return alternatives
    }

    fun isStylesheetLink(tag: String): Boolean {
        val attributes = parseAttributes(tag)
        val rel = attributes["rel"].orEmpty().lowercase().let(::splitHtmlSpaceSeparatedTokens)
        if ("stylesheet" !in rel || "alternate" in rel) return false
        if (hasHtmlAttribute(tag, "disabled")) return false
        return classifyScreenMedia(attributes["media"]) == ScreenMediaApplicability.ACTIVE
    }

    fun stylesheetHref(tag: String): String? =
        parseAttributes(tag)["href"]?.takeIf(String::isNotBlank)

    internal fun extractDocumentBaseHref(htmlDocuments: Iterable<String>): String? {
        for (document in htmlDocuments) {
            val resources = scanHtmlResourceTags(document) ?: return null
            for (resource in resources) {
                if (resource.name != "base") continue
                val attributes = parseAttributes(resource.openingTag)
                // HTML uses the first <base> element carrying href, even when empty.
                // An empty reference resolves to the document URL; it must not expose
                // a later <base href> as the active element.
                if (attributes.containsKey("href")) {
                    return attributes["href"].orEmpty().trim { it.code <= 0x20 }
                }
            }
        }
        return null
    }

    internal fun isHttpUrl(value: String): Boolean {
        val scheme = runCatching { java.net.URI(value).scheme }.getOrNull()
        return scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)
    }

    fun extractStylesheetHrefs(htmlDocuments: Iterable<String>): List<String>? {
        val hrefs = LinkedHashSet<String>()
        for (document in htmlDocuments) {
            val resources = scanHtmlResourceTags(document) ?: return null
            for (resource in resources) {
                if (resource.name != "link") continue
                val tag = resource.openingTag
                val attributes = parseAttributes(tag)
                val rel = attributes["rel"].orEmpty().lowercase().let(::splitHtmlSpaceSeparatedTokens)
                if ("stylesheet" !in rel || "alternate" in rel ||
                    hasHtmlAttribute(tag, "disabled")
                ) continue
                when (classifyScreenMedia(attributes["media"])) {
                    ScreenMediaApplicability.ACTIVE -> Unit
                    ScreenMediaApplicability.INACTIVE -> continue
                    ScreenMediaApplicability.UNSUPPORTED -> return null
                }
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
        val documents = htmlDocuments.toList()
        if (!isRequestCurrent()) return null
        if (isLocalPageLayoutBook(models.source.bookSourceUrl, models.book)) {
            return resolveLocalInlineStylesheets(documents)
        }
        val hrefs = extractStylesheetHrefs(documents) ?: return null
        if (!isRequestCurrent()) return null
        val chapterBaseUrl = models.chapter.baseUrl.ifBlank { models.chapter.url }
        val documentBaseHref = extractDocumentBaseHref(documents)
        val baseUrl = if (documentBaseHref == null) {
            chapterBaseUrl
        } else {
            val baseRequest = try {
                AnalyzeUrl(
                    mUrl = documentBaseHref,
                    baseUrl = chapterBaseUrl,
                    source = models.source,
                    ruleData = models.book,
                    chapter = models.chapter,
                    readTimeout = REQUEST_TIMEOUT_MILLIS,
                    callTimeout = REQUEST_TIMEOUT_MILLIS,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return null
            }
            if (!isRequestCurrent()) return null
            baseRequest.url.takeIf(::isHttpUrl) ?: return null
        }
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
        for (document in documents) {
            val resources = scanHtmlResourceTags(document) ?: return null
            for (resource in resources) {
                if (resource.name != "style" || !resource.isActiveDocumentResource) continue
                if (!isRequestCurrent()) return null
                val rawCss = resource.content ?: return null
                if (rawCss.length > MAX_STYLESHEET_CHARS) return null
                budget.chars += rawCss.length
                if (budget.chars > MAX_TOTAL_STYLESHEET_CHARS) return null
                val media = parseAttributes(resource.openingTag)["media"].orEmpty().trim().lowercase()
                val key = inlineStylesheetKey(rawCss, media)
                when (classifyScreenMedia(media)) {
                    ScreenMediaApplicability.INACTIVE -> {
                        stylesheets[key] = ""
                        continue
                    }
                    ScreenMediaApplicability.UNSUPPORTED -> return null
                    ScreenMediaApplicability.ACTIVE -> Unit
                }
                val expanded = expandCssImports(
                    css = rawCss,
                    baseUrl = baseUrl,
                    models = models,
                    isRequestCurrent = isRequestCurrent,
                    depth = 0,
                    visiting = LinkedHashSet(),
                    cache = cache,
                    budget = budget,
                ) ?: return null
                stylesheets[key] = absolutizeFontFaceUrls(expanded, baseUrl)
            }
        }
        if (!isRequestCurrent()) return null
        return orderedStylesheets(documents, stylesheets)
    }


    /**
     * Local archives are not HTTP book sources. Inline CSS can be consumed by the
     * native parser, but linked stylesheets, @import and @font-face need the EPUB
     * archive-resource bridge and must not fall through to AnalyzeUrl/network access.
     */
    internal fun resolveLocalInlineStylesheets(
        htmlDocuments: Iterable<String>,
    ): Map<String, String>? {
        val resolved = LinkedHashMap<String, String>()
        for (document in htmlDocuments) {
            val resources = scanHtmlResourceTags(document) ?: return null
            for (resource in resources) {
                when (resource.name) {
                    "link" -> if (isStylesheetLink(resource.openingTag)) return null
                    "style" -> if (resource.isActiveDocumentResource) {
                        val rawCss = resource.content ?: return null
                        if (rawCss.length > MAX_STYLESHEET_CHARS) return null
                        val media = parseAttributes(resource.openingTag)["media"]
                        when (classifyScreenMedia(media)) {
                            ScreenMediaApplicability.INACTIVE -> {
                                resolved[inlineStylesheetKey(rawCss, media)] = ""
                                continue
                            }
                            ScreenMediaApplicability.UNSUPPORTED -> return null
                            ScreenMediaApplicability.ACTIVE -> Unit
                        }
                        if (findCssImports(rawCss)?.isNotEmpty() != false) return null
                        if (findFontFaceBlocks(rawCss)?.isNotEmpty() != false) return null
                        resolved[inlineStylesheetKey(rawCss, media)] = rawCss
                    }
                }
            }
        }
        return orderedStylesheets(htmlDocuments, resolved)
    }

    internal fun inlineStylesheetKey(css: String, media: String? = null): String =
        "badcat-inline-style:" + java.security.MessageDigest.getInstance("SHA-256")
            .digest(((if (classifyScreenMedia(media) == ScreenMediaApplicability.INACTIVE) "print" else "active") + "\u0000" + css).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    internal fun orderedStylesheets(
        htmlDocuments: Iterable<String>,
        resolved: Map<String, String>,
    ): Map<String, String>? {
        val ordered = LinkedHashMap<String, String>()
        for (document in htmlDocuments) {
            val resources = scanHtmlResourceTags(document) ?: return null
            for (resource in resources) {
                when (resource.name) {
                    "style" -> if (resource.isActiveDocumentResource) {
                        val rawCss = resource.content ?: return null
                        val media = parseAttributes(resource.openingTag)["media"]
                        val key = inlineStylesheetKey(rawCss, media)
                        ordered[key] = resolved[key] ?: return null
                    }
                    "link" -> if (isStylesheetLink(resource.openingTag)) {
                        val href = stylesheetHref(resource.openingTag) ?: return null
                        ordered[href] = resolved[href] ?: return null
                    }
                }
            }
        }
        return java.util.Collections.unmodifiableMap(ordered)
    }

    internal data class CssFontFaceBlock(
        val start: Int,
        val openBrace: Int,
        val closeBrace: Int,
        val body: String,
    )

    internal fun findFontFaceBlocks(css: String): List<CssFontFaceBlock>? {
        val blocks = ArrayList<CssFontFaceBlock>()
        val token = "@font-face"
        var index = 0
        var braceDepth = 0
        var quote: Char? = null
        var escaped = false
        var comment = false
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
            if (braceDepth == 0 && css.regionMatches(index, token, 0, token.length, ignoreCase = true) &&
                css.getOrNull(index + token.length)?.let { it.isLetterOrDigit() || it == '-' || it == '_' } != true
            ) {
                val start = index
                index += token.length
                while (index < css.length && css[index].isWhitespace()) index++
                if (css.getOrNull(index) != '{') return null
                val openBrace = index
                var cursor = openBrace + 1
                var bodyQuote: Char? = null
                var bodyEscaped = false
                var bodyComment = false
                var closeBrace = -1
                while (cursor < css.length) {
                    val current = css[cursor]
                    if (bodyComment) {
                        if (current == '*' && css.getOrNull(cursor + 1) == '/') {
                            bodyComment = false
                            cursor += 2
                        } else cursor++
                        continue
                    }
                    if (bodyQuote != null) {
                        if (bodyEscaped) bodyEscaped = false
                        else when (current) {
                            '\\' -> bodyEscaped = true
                            bodyQuote -> bodyQuote = null
                        }
                        cursor++
                        continue
                    }
                    if (current == '/' && css.getOrNull(cursor + 1) == '*') {
                        bodyComment = true
                        cursor += 2
                        continue
                    }
                    if (current == '"' || current == '\'') {
                        bodyQuote = current
                        cursor++
                        continue
                    }
                    if (current == '{') return null
                    if (current == '}') {
                        closeBrace = cursor
                        break
                    }
                    cursor++
                }
                if (closeBrace < 0 || bodyQuote != null || bodyComment) return null
                blocks += CssFontFaceBlock(
                    start = start,
                    openBrace = openBrace,
                    closeBrace = closeBrace,
                    body = css.substring(openBrace + 1, closeBrace),
                )
                index = closeBrace + 1
                continue
            }
            when (char) {
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth-- else return null
            }
            index++
        }
        if (quote != null || comment || braceDepth != 0) return null
        return blocks
    }

    internal fun absolutizeFontFaceUrls(css: String, baseUrl: String): String {
        if (baseUrl.isBlank()) return css
        val blocks = findFontFaceBlocks(css) ?: return css
        val urlPattern = Regex("""(?is)url\(\s*(?:"([^"]+)"|'([^']+)'|([^)]+?))\s*\)""")
        val output = StringBuilder(css.length)
        var cursor = 0
        for (block in blocks) {
            output.append(css, cursor, block.openBrace + 1)
            val rewrittenBody = urlPattern.replace(block.body) { match ->
                val raw = (1..3).firstNotNullOfOrNull { match.groups[it]?.value?.trim() }.orEmpty()
                val absolute = runCatching { java.net.URI(baseUrl).resolve(raw).toString() }.getOrDefault(raw)
                "url(\"" + absolute.replace("\\", "\\\\").replace("\"", "\\\"") + "\")"
            }
            output.append(rewrittenBody).append('}')
            cursor = block.closeBrace + 1
        }
        output.append(css.substring(cursor))
        return output.toString()
    }

    private suspend fun expandCssImports(
        css: String,
        baseUrl: String,
        models: LegadoPageLayoutModels,
        isRequestCurrent: () -> Boolean,
        depth: Int,
        visiting: MutableSet<String>,
        cache: MutableMap<String, String>,
        budget: FetchBudget,
    ): String? {
        if (!isRequestCurrent() || depth > MAX_IMPORT_DEPTH) return null
        val imports = findCssImports(css) ?: return null
        if (imports.isEmpty()) return css
        val expanded = StringBuilder(css.length)
        var cursor = 0
        for (import in imports) {
            expanded.append(css, cursor, import.start)
            if (import.href.isNotBlank()) {
                val importedCss = fetchStylesheet(
                    href = import.href,
                    baseUrl = baseUrl,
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
        return expanded.toString()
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
                val media = parsed.groups[6]?.value.orEmpty()
                when (classifyScreenMedia(media)) {
                    ScreenMediaApplicability.INACTIVE -> {
                        imports += CssImport(index, end + 1, "")
                        index = end + 1
                        continue
                    }
                    ScreenMediaApplicability.UNSUPPORTED -> return null
                    ScreenMediaApplicability.ACTIVE -> Unit
                }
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
        val request = try {
            AnalyzeUrl(
                mUrl = href,
                baseUrl = baseUrl,
                source = models.source,
                ruleData = models.book,
                chapter = models.chapter,
                readTimeout = REQUEST_TIMEOUT_MILLIS,
                callTimeout = REQUEST_TIMEOUT_MILLIS,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return null
        }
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
            } catch (_: TimeoutCancellationException) {
                return null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return null
            }
            if (!isRequestCurrent() || !response.isSuccessful()) return null
            val rawCss = response.body.orEmpty()
            if (rawCss.length > MAX_STYLESHEET_CHARS) return null
            budget.chars += rawCss.length
            if (budget.chars > MAX_TOTAL_STYLESHEET_CHARS) return null
            val css = absolutizeFontFaceUrls(rawCss, response.url)
            val result = expandCssImports(
                css = css,
                baseUrl = response.url,
                models = models,
                isRequestCurrent = isRequestCurrent,
                depth = depth,
                visiting = visiting,
                cache = cache,
                budget = budget,
            ) ?: return null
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

    internal data class HtmlResourceTag(
        val name: String,
        val openingTag: String,
        val content: String? = null,
        /** HTML-tokenized, first-duplicate-wins attributes with full character-reference decoding. */
        val attributes: Map<String, String> = emptyMap(),
        /** Raw-text content offsets in the original HTML source; populated for style/script. */
        val contentStart: Int? = null,
        val contentEnd: Int? = null,
        /** False for raw-text tags inside template or foreign-content subtrees. */
        val isActiveDocumentResource: Boolean = true,
    )

    /**
     * Collect active document resources plus raw-text source ranges needed by the
     * native HTML normalizer. Regex-only extraction sees markup-shaped text inside
     * comments and script strings, which can trigger false CSS requests or select a
     * fake document base URL.
     */
    internal fun scanHtmlResourceTags(html: String): List<HtmlResourceTag>? {
        val resources = ArrayList<HtmlResourceTag>()
        var cursor = 0
        // Keep the matching foreign roots, not just a depth counter: a stray </math>
        // inside SVG (or </svg> inside MathML) must not reactivate HTML resources.
        val foreignContentRoots = ArrayList<String>()
        var templateDepth = 0
        while (cursor < html.length) {
            val open = html.indexOf('<', cursor)
            if (open < 0) break
            if (html.startsWith("<!--", open)) {
                val close = html.indexOf("-->", open + 4)
                if (close < 0) return null
                cursor = close + 3
                continue
            }
            val next = html.getOrNull(open + 1)
            if (next == null || !(next.isLetter() || next == '/' || next == '!' || next == '?')) {
                cursor = open + 1
                continue
            }
            val tagEnd = findHtmlTagEnd(html, open) ?: return null
            val openingTag = html.substring(open, tagEnd + 1)
            if (openingTag.startsWith("</")) {
                val closingName = Regex("""^</\s*([A-Za-z][A-Za-z0-9:-]*)""")
                    .find(openingTag)?.groupValues?.get(1)?.lowercase()
                if (closingName == "template" && foreignContentRoots.isEmpty() && templateDepth > 0) {
                    templateDepth--
                }
                if (closingName == "svg" || closingName == "math") {
                    // HTML's foreign-content end-tag handling can unwind nested foreign
                    // roots, but an unmatched foreign name is ignored.
                    val matchingRoot = foreignContentRoots.indexOfLast { it == closingName }
                    if (matchingRoot >= 0) {
                        while (foreignContentRoots.size > matchingRoot) {
                            foreignContentRoots.removeAt(foreignContentRoots.lastIndex)
                        }
                    }
                }
                cursor = tagEnd + 1
                continue
            }
            if (openingTag.startsWith("<!") || openingTag.startsWith("<?")) {
                cursor = tagEnd + 1
                continue
            }
            val name = Regex("""^<\s*([A-Za-z][A-Za-z0-9:-]*)""")
                .find(openingTag)?.groupValues?.get(1)?.lowercase()
            if (name == null) {
                cursor = tagEnd + 1
                continue
            }
            // Track foreign roots so a plaintext-looking SVG/MathML child cannot truncate HTML scanning.
            if ((name == "svg" || name == "math") && !openingTag.trimEnd().endsWith("/>")) {
                foreignContentRoots += name
            }
            // Template contents are inert DOM: their base/link/style elements are not document resources.
            // Track nested HTML templates, while raw-text and comments are still skipped by this scanner.
            if (name == "template" && foreignContentRoots.isEmpty()) {
                templateDepth++
                cursor = tagEnd + 1
                continue
            }
            // HTML plaintext consumes the remainder of the document as text and has no end tag.
            // If its namespace cannot be proven to be HTML, fail closed instead of truncating.
            if (name == "plaintext") {
                if (foreignContentRoots.isNotEmpty()) return null
                break
            }
            if (name in setOf("script", "style", "textarea", "title", "xmp", "iframe", "noembed", "noframes", "noscript")) {
                val closing = findRawTextElementEnd(html, name, tagEnd + 1) ?: return null
                val attributes = parseAttributes(openingTag)
                val isActiveDocumentResource = foreignContentRoots.isEmpty() && templateDepth == 0
                if (name == "style" || name == "script" ||
                    (isActiveDocumentResource && attributes.keys.any { it == "style" || it == "class" || it == "id" })
                ) {
                    resources += HtmlResourceTag(
                        name = name,
                        openingTag = openingTag,
                        content = html.substring(tagEnd + 1, closing.first),
                        attributes = attributes,
                        contentStart = tagEnd + 1,
                        contentEnd = closing.first,
                        isActiveDocumentResource = isActiveDocumentResource,
                    )
                }
                cursor = closing.last + 1
                continue
            }
            val attributes = parseAttributes(openingTag)
            val isActiveDocumentResource = foreignContentRoots.isEmpty() && templateDepth == 0
            val isResourceTag = name == "link" || name == "base" || name == "img"
            val hasCssMarkerAttribute = attributes.keys.any { it == "style" || it == "class" || it == "id" }
            if (isActiveDocumentResource && (isResourceTag || hasCssMarkerAttribute)) {
                resources += HtmlResourceTag(
                    name = name,
                    openingTag = openingTag,
                    attributes = attributes,
                    isActiveDocumentResource = true,
                )
            }
            cursor = tagEnd + 1
        }
        return resources
    }

    /**
     * In HTML raw-text states, only an appropriate end tag (matching name plus an
     * ASCII whitespace, solidus, or greater-than boundary) closes the element.
     * End tags may carry parse-error attributes; quoted greater-than characters
     * stay inside those attributes until the actual tag delimiter.
     */
    private fun findRawTextElementEnd(html: String, name: String, from: Int): IntRange? {
        var cursor = from
        while (true) {
            val start = html.indexOf('<', cursor)
            if (start < 0) return null
            if (html.getOrNull(start + 1) == '/') {
                val nameStart = start + 2
                val nameEnd = nameStart + name.length
                val boundary = html.getOrNull(nameEnd)
                val isHtmlWhitespace = boundary == '\t' || boundary == '\n' ||
                    boundary == '\u000C' || boundary == '\r' || boundary == ' '
                if (boundary != null &&
                    (isHtmlWhitespace || boundary == '/' || boundary == '>') &&
                    html.regionMatches(nameStart, name, 0, name.length, ignoreCase = true)
                ) {
                    val end = findHtmlTagEnd(html, start) ?: return null
                    return start..end
                }
            }
            cursor = start + 1
        }
    }

    /**
     * HTML attribute quotes are not backslash-escaped. A quote always ends its
     * quoted attribute value; treating a preceding backslash as an escape can
     * consume subsequent tags and hide real document resources.
     */
    private fun findHtmlTagEnd(html: String, start: Int): Int? {
        var quote: Char? = null
        for (index in start + 1 until html.length) {
            val char = html[index]
            if (quote != null) {
                if (char == quote) quote = null
            } else {
                when (char) {
                    '"', '\'' -> quote = char
                    '>' -> return index
                }
            }
        }
        return null
    }

    /**
     * Attribute presence is token-based in HTML. A substring such as data-disabled
     * or aria-disabled must not be mistaken for the boolean disabled attribute, and
     * text inside another attribute's quoted value must never count as an attribute.
     */
    private fun hasHtmlAttribute(tag: String, expectedName: String): Boolean =
        parseAttributes(tag).containsKey(expectedName.lowercase())

    private fun isHtmlWhitespace(char: Char): Boolean =
        char == '\t' || char == '\n' || char == '\u000C' || char == '\r' || char == ' '

    /**
     * Parse HTML attributes using tokenizer boundaries, not Unicode regex \s.
     * Attribute names may contain '/', unquoted values retain NBSP and '/', and
     * duplicate attributes are ignored after their first occurrence as in HTML.
     */
    /** Shared HTML attribute semantics for reader parsing. */
    internal fun parseHtmlAttributes(tag: String): Map<String, String> = parseAttributes(tag)

    /**
     * Apply the HTML URL-input preprocessing boundary: strip only leading/trailing
     * C0 controls and U+0020. Unicode whitespace such as NBSP is part of the URL.
     */
    internal fun normalizeHtmlUrlAttribute(value: String): String {
        var start = 0
        var end = value.length
        while (start < end && value[start].code <= 0x20) start++
        while (end > start && value[end - 1].code <= 0x20) end--
        return value.substring(start, end)
    }

    internal fun splitHtmlSpaceSeparatedTokens(value: String): List<String> =
        value.split(Regex("[\\t\\n\\u000C\\r ]+")).filter(String::isNotEmpty)

    private fun parseAttributes(tag: String): Map<String, String> {
        val attributes = LinkedHashMap<String, String>()
        var cursor = 1
        while (cursor < tag.length &&
            !isHtmlWhitespace(tag[cursor]) && tag[cursor] != '/' && tag[cursor] != '>'
        ) cursor++

        while (cursor < tag.length) {
            while (cursor < tag.length && isHtmlWhitespace(tag[cursor])) cursor++
            if (cursor >= tag.length || tag[cursor] == '>') break
            if (tag[cursor] == '/' && tag.getOrNull(cursor + 1) == '>') break

            val nameStart = cursor
            while (cursor < tag.length &&
                !isHtmlWhitespace(tag[cursor]) && tag[cursor] != '=' && tag[cursor] != '>'
            ) cursor++
            if (cursor == nameStart) {
                cursor++
                continue
            }
            val name = tag.substring(nameStart, cursor).lowercase()
            while (cursor < tag.length && isHtmlWhitespace(tag[cursor])) cursor++

            var value = ""
            if (cursor < tag.length && tag[cursor] == '=') {
                cursor++
                while (cursor < tag.length && isHtmlWhitespace(tag[cursor])) cursor++
                val quote = tag.getOrNull(cursor)?.takeIf { it == '"' || it == '\'' }
                if (quote != null) {
                    cursor++
                    val valueStart = cursor
                    while (cursor < tag.length && tag[cursor] != quote) cursor++
                    value = tag.substring(valueStart, cursor)
                    if (cursor < tag.length) cursor++
                } else {
                    val valueStart = cursor
                    while (cursor < tag.length &&
                        !isHtmlWhitespace(tag[cursor]) && tag[cursor] != '>'
                    ) cursor++
                    value = tag.substring(valueStart, cursor)
                }
            }
            if (!attributes.containsKey(name)) attributes[name] = Parser.unescapeEntities(value, true)
        }
        return attributes
    }

}
