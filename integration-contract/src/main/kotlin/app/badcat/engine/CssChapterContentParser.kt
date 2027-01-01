package app.badcat.engine

import com.google.gson.JsonParser
import org.jsoup.Jsoup
import org.jsoup.nodes.TextNode
import java.net.URL

/**
 * Parses the bounded CSS subset of Legado ContentRule.
 * It deliberately does not execute webJs/callBackJs or emulate sourceRegex,
 * replaceRegex, payAction, imageDecode, or contentBatch.
 */
class CssChapterContentParser {
    /** Executes bounded JavaScript content/title/next-page fields in production reads. */
    suspend fun parseWithScripts(
        source: BookSource,
        response: SourceHttpResponse,
        chapter: BookChapter,
        scriptRuntime: SourceScriptRuntime,
        page: Int = 1,
        includeNextPage: Boolean = true,
    ): EngineResult<ChapterContent> {
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.CONTENT)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val contentRule = rules["content"]?.takeIf(String::isNotBlank)
            ?: return unsupported(source, "missing content rule")
        val unsupportedWebFields = listOf("webJs", "sourceRegex", "subContent", "imageDecode", "payAction", "callBackJs", "contentBatch")
            .filter { !rules[it].isNullOrBlank() }
        if (unsupportedWebFields.isNotEmpty()) {
            return unsupported(
                source,
                "content rule fields require unavailable WebView, image, payment or batch runtime: ${unsupportedWebFields.joinToString()}",
            )
        }
        val document = SourceDocument(response.finalUrl, response.body, response.contentType, page = page)

        suspend fun evaluateField(key: String, expression: String): EngineResult<String?> {
            val directGet = LegadoPutRule.isDirectGet(expression)
            var trimmed = when (val put = LegadoPutRule.resolve(source, expression.trim(), document, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            trimmed = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                    source = source,
                    template = trimmed,
                    result = response.body,
                    baseUrl = response.finalUrl,
                    ruleName = key,
                    scriptRuntime = scriptRuntime,
                    page = page,
                )) {
                    is EngineResult.Failure -> return expanded
                    is EngineResult.Success -> expanded.value
                }
            if (directGet) return EngineResult.Success(trimmed.trim().takeIf(String::isNotEmpty))
            if (trimmed.startsWith("@js:", true) || trimmed.startsWith("javascript:", true)) {
                val script = trimmed.substringAfter(':').trim()
                if (script.isBlank()) return unsupported(source, "empty JavaScript rule for '$key'")
                return when (val result = scriptRuntime.evaluate(
                    source,
                    script,
                    mapOf(
                        "result" to response.body,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to key,
                        "page" to page.toString(),
                    ),
                )) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(result.value.takeIf(String::isNotBlank))
                }
            }
            val normalized = when (key) {
                "nextContentUrl" -> normalizeLegadoLinkExpression(trimmed)
                else -> trimmed
            }
            return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, normalized)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    LegadoRuleExpressionDispatcher.firstScalarValue(normalized, result.value)
                        ?.trim()?.takeIf(String::isNotEmpty),
                )
            }
        }

        val directContentGet = LegadoPutRule.isDirectGet(contentRule)
        var resolvedContentRule = when (val put = LegadoPutRule.resolve(source, contentRule.trim(), document, scriptRuntime)) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> put.value
        }
        resolvedContentRule = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = resolvedContentRule,
                result = response.body,
                baseUrl = response.finalUrl,
                ruleName = "content",
                scriptRuntime = scriptRuntime,
                page = page,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
        val contentValue = when {
            directContentGet -> resolvedContentRule
            resolvedContentRule.startsWith("@js:", true) ||
                resolvedContentRule.startsWith("javascript:", true) -> when (val result = evaluateField("content", resolvedContentRule)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
            else -> when (val result = LegadoRuleExpressionDispatcher.evaluate(
                document,
                if (resolvedContentRule.contains("@", true)) resolvedContentRule else "$resolvedContentRule@html",
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.joinToString("\n")
            }
        } ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "No chapter content matched source '${source.id}' rule",
        )

        val title = rules["title"]?.takeIf(String::isNotBlank)?.let {
            when (val result = evaluateField("title", it)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
        }?.takeIf(String::isNotBlank) ?: chapter.title

        val nextUrls = if (!includeNextPage) {
            emptyList()
        } else {
            rules["nextContentUrl"]?.takeIf(String::isNotBlank)?.let { expression ->
                var trimmed = when (val put = LegadoPutRule.resolve(source, expression.trim(), document, scriptRuntime)) {
                    is EngineResult.Failure -> return put
                    is EngineResult.Success -> put.value
                }
                trimmed = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                    source = source,
                    template = trimmed,
                    result = response.body,
                    baseUrl = response.finalUrl,
                    ruleName = "nextContentUrl",
                    scriptRuntime = scriptRuntime,
                    page = page,
                )) {
                    is EngineResult.Failure -> return expanded
                    is EngineResult.Success -> expanded.value
                }
                if (trimmed.startsWith("@js:", true) || trimmed.startsWith("javascript:", true)) {
                    val script = trimmed.substringAfter(':').trim()
                    if (script.isBlank()) return unsupported(source, "empty JavaScript rule for 'nextContentUrl'")
                    val raw = when (val evaluated = scriptRuntime.evaluate(
                        source,
                        script,
                        mapOf(
                            "result" to response.body,
                            "baseUrl" to response.finalUrl,
                            "sourceUrl" to source.id,
                            "sourceId" to source.id,
                            "sourceName" to source.name,
                            "ruleName" to "nextContentUrl",
                            "page" to page.toString(),
                        ),
                    )) {
                        is EngineResult.Failure -> return evaluated
                        is EngineResult.Success -> evaluated.value
                    }
                    val json = runCatching { JsonParser.parseString(raw) }.getOrNull()
                    val values = when {
                        json?.isJsonArray == true -> json.asJsonArray.mapNotNull { value ->
                            value.takeIf { it.isJsonPrimitive }?.asString
                        }
                        json?.isJsonPrimitive == true -> json.asString.split('\n')
                        else -> raw.split('\n')
                    }
                    values.mapNotNull { value ->
                        value.trim().takeIf(String::isNotEmpty)?.let { item ->
                            runCatching { WebUrlResolver.resolve(response.finalUrl, item) }.getOrElse {
                                return unsupported(source, "nextContentUrl could not be resolved")
                            }
                        }
                    }.distinct()
                } else if (trimmed.startsWith("@regex:", true) || trimmed.startsWith("regex:", true)) {
                    val normalized = normalizeLegadoLinkExpression(trimmed)
                    val evaluated = when (val result = LegadoRuleExpressionDispatcher.evaluate(document, normalized)) {
                        is EngineResult.Failure -> return result
                        is EngineResult.Success -> result.value
                    }
                    val scalar = LegadoRuleExpressionDispatcher.firstScalarValue(normalized, evaluated)
                        ?.trim()?.takeIf(String::isNotEmpty)
                    scalar?.let {
                        listOf(runCatching { WebUrlResolver.resolve(response.finalUrl, it) }.getOrElse {
                            return unsupported(source, "nextContentUrl could not be resolved")
                        })
                    }.orEmpty()
                } else {
                    when (val evaluated = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                        document = document,
                        sourceRule = trimmed,
                        redirectUrl = URL(response.finalUrl),
                    )) {
                        is EngineResult.Failure -> return evaluated
                        is EngineResult.Success -> evaluated.value.orEmpty().distinct()
                    }
                }
            }.orEmpty()
        }

        val readableContent = htmlToReadableContent(contentValue, response.finalUrl)
        var text = readableContent?.text.orEmpty()
        var imageAnchors = readableContent?.imageAnchors.orEmpty()
        var imageAnchorsComplete = readableContent?.imageAnchorsComplete ?: false
        val replaceRule = rules["replaceRegex"]?.takeIf(String::isNotBlank)
        if (replaceRule != null) {
            val replacementDocument = SourceDocument(response.finalUrl, text, "text/plain", page = page)
            val resolvedReplacement = when (val put = LegadoPutRule.resolve(source, replaceRule, replacementDocument, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            val expandedReplacement = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = resolvedReplacement,
                result = text,
                baseUrl = response.finalUrl,
                ruleName = "replaceRegex",
                scriptRuntime = scriptRuntime,
                page = page,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
            val parsedReplacement = LegadoRuleReplacement.parse(expandedReplacement)
            val replacementValue = when {
                parsedReplacement.expression.isBlank() -> text
                parsedReplacement.expression.startsWith("@js:", true) ||
                    parsedReplacement.expression.startsWith("javascript:", true) -> {
                    val script = parsedReplacement.expression.substringAfter(':').trim()
                    when (val evaluated = scriptRuntime.evaluate(
                        source,
                        script,
                        mapOf(
                            "result" to text,
                            "baseUrl" to response.finalUrl,
                            "sourceUrl" to source.id,
                            "sourceId" to source.id,
                            "sourceName" to source.name,
                            "ruleName" to "replaceRegex",
                            "page" to page.toString(),
                        ),
                    )) {
                        is EngineResult.Failure -> return evaluated
                        is EngineResult.Success -> evaluated.value
                    }
                }
                else -> when (val evaluated = LegadoRuleExpressionDispatcher.evaluate(
                    replacementDocument.copy(body = text),
                    parsedReplacement.expression,
                )) {
                    is EngineResult.Failure -> return evaluated
                    is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(
                        parsedReplacement.expression,
                        evaluated.value,
                    ).orEmpty()
                }
            }
            val beforeReplacement = text
            text = when (val applied = parsedReplacement.apply(listOf(replacementValue))) {
                is EngineResult.Failure -> return applied
                is EngineResult.Success -> applied.value.firstOrNull().orEmpty()
            }
            if (text != beforeReplacement) {
                imageAnchors = emptyList()
                imageAnchorsComplete = false
            }
        }
        if (text.isBlank() && imageAnchors.none { !it.sourceUrl.isNullOrBlank() }) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "Chapter content is empty after HTML cleanup for source '${source.id}'",
            )
        }
        return EngineResult.Success(
            ChapterContent(
                title = title,
                text = text,
                nextPageUrl = nextUrls.firstOrNull(),
                imageAnchors = imageAnchors,
                imageAnchorsComplete = imageAnchorsComplete,
                nextPageUrls = nextUrls,
            ),
        )
    }

    fun parse(
        source: BookSource,
        response: SourceHttpResponse,
        chapter: BookChapter,
        includeNextPage: Boolean = true,
    ): EngineResult<ChapterContent> {
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.CONTENT)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val contentRule = rules["content"]?.takeIf(String::isNotBlank)
            ?: return unsupported(source, "missing content rule")

        val unsupportedFields = listOf(
            "webJs", "sourceRegex", "replaceRegex", "subContent", "imageDecode", "payAction", "callBackJs", "contentBatch",
        ).filter { !rules[it].isNullOrBlank() }
        if (unsupportedFields.isNotEmpty()) {
            return unsupported(source, "content rule fields are not supported by the synchronous parser: ${unsupportedFields.joinToString()}")
        }
        val expressions = listOf(
            contentRule,
            rules["title"],
            rules["nextContentUrl"],
        ).filterNotNull()
        if (expressions.any {
                it.contains("@js:", true) || it.contains("{{") || it.contains("}}")
            } || !rules["webJs"].isNullOrBlank() || !rules["callBackJs"].isNullOrBlank()) {
            return unsupported(source, "JavaScript or interpolation")
        }

        val document = SourceDocument(response.finalUrl, response.body, response.contentType)
        val contentValues = when (val result = LegadoRuleExpressionDispatcher.evaluate(
            document,
            if (contentRule.contains("@", ignoreCase = true)) contentRule else "$contentRule@html",
        )) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (contentValues.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "No chapter content matched source '${source.id}' rule",
            )
        }

        val title = when (val result = evaluateOptional(document, rules["title"], response.finalUrl)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value?.takeIf(String::isNotBlank) ?: chapter.title
        }
        val nextUrls = if (!includeNextPage) {
            emptyList()
        } else {
            val nextRule = rules["nextContentUrl"]?.trim().orEmpty()
            if (nextRule.isEmpty()) {
                emptyList()
            } else {
                if (nextRule.startsWith("@regex:", true) || nextRule.startsWith("regex:", true)) {
                    val normalized = normalizeLegadoLinkExpression(nextRule)
                    val evaluated = when (val result = LegadoRuleExpressionDispatcher.evaluate(document, normalized)) {
                        is EngineResult.Failure -> return result
                        is EngineResult.Success -> result.value
                    }
                    val scalar = LegadoRuleExpressionDispatcher.firstScalarValue(normalized, evaluated)
                        ?.trim()?.takeIf(String::isNotEmpty)
                    scalar?.let {
                        listOf(runCatching { WebUrlResolver.resolve(response.finalUrl, it) }.getOrElse {
                            return unsupported(source, "nextContentUrl could not be resolved")
                        })
                    }.orEmpty()
                } else {
                    when (val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                        document = document,
                        sourceRule = normalizeLegadoLinkExpression(nextRule),
                        redirectUrl = URL(response.finalUrl),
                    )) {
                        is EngineResult.Failure -> {
                            if (result.code == EngineErrorCode.PARSE) {
                                return unsupported(source, "invalid nextContentUrl selector")
                            }
                            return result
                        }
                        is EngineResult.Success -> result.value.orEmpty().distinct()
                    }
                }
            }
        }

        val readableContents = contentValues.mapNotNull {
            htmlToReadableContent(it, response.finalUrl)
        }.filter { it.text.isNotBlank() || it.imageAnchors.isNotEmpty() }
        val textBuilder = StringBuilder()
        val imageAnchors = ArrayList<ChapterImageAnchor>()
        var imageAnchorsComplete = true
        readableContents.forEachIndexed { index, readable ->
            if (readable.text.isNotBlank() && textBuilder.isNotEmpty()) textBuilder.append("\n\n")
            val textOffset = textBuilder.length
            imageAnchors += readable.imageAnchors.map { anchor ->
                anchor.copy(
                    id = "fragment:$index:${anchor.id}",
                    textOffsetUtf16 = anchor.textOffsetUtf16 + textOffset,
                )
            }
            imageAnchorsComplete = imageAnchorsComplete && readable.imageAnchorsComplete
            textBuilder.append(readable.text)
        }
        val text = textBuilder.toString()
        if (text.isBlank() && imageAnchors.none { !it.sourceUrl.isNullOrBlank() }) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "Chapter content is empty after HTML cleanup for source '${source.id}'",
            )
        }
        return EngineResult.Success(
            ChapterContent(
                title = title,
                text = text,
                nextPageUrl = nextUrls.firstOrNull(),
                imageAnchors = imageAnchors,
                imageAnchorsComplete = imageAnchorsComplete,
                nextPageUrls = nextUrls,
            ),
        )
    }

    private fun evaluateOptional(
        document: SourceDocument,
        expression: String?,
        baseUrl: String,
        defaultAttribute: String? = null,
    ): EngineResult<String?> {
        if (expression.isNullOrBlank()) return EngineResult.Success(null)
        val normalized = if (defaultAttribute != null && !expression.contains("@")) {
            "$expression@$defaultAttribute"
        } else {
            expression
        }
        return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, normalized)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(
                LegadoRuleExpressionDispatcher.firstScalarValue(normalized, result.value)
                    ?.trim()?.takeIf(String::isNotEmpty),
            )
        }
    }

    private data class ReadableChapterContent(
        val text: String,
        val imageAnchors: List<ChapterImageAnchor>,
        val imageAnchorsComplete: Boolean,
        val linkAnchors: List<ChapterLinkAnchor>,
        val linkAnchorsComplete: Boolean,
        val documentAnchors: List<ChapterDocumentAnchor>,
        val documentAnchorsComplete: Boolean,
    )

    fun parseRenderedContent(content: String, baseUrl: String, title: String): EngineResult<ChapterContent> {
        val readable = if (HTML_TAG_PATTERN.containsMatchIn(content)) {
            val fragment = Jsoup.parseBodyFragment(content)
            if (fragment.select("svg, math").isNotEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Chapter content contains SVG or MathML markup that the Canvas reader cannot represent",
                )
            }
            htmlToReadableContent(content, baseUrl)
        } else {
            plainTextToReadableContent(content)
        } ?: return EngineResult.Failure(
            EngineErrorCode.PARSE, "Pinned Legado chapter content could not be converted to readable text",
        )
        if (readable.text.isBlank() && readable.imageAnchors.none { !it.sourceUrl.isNullOrBlank() }) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND, "Pinned Legado chapter content is empty after HTML cleanup",
            )
        }
        return EngineResult.Success(ChapterContent(
            title = title, text = readable.text,
            imageAnchors = readable.imageAnchors,
            imageAnchorsComplete = readable.imageAnchorsComplete,
            linkAnchors = readable.linkAnchors,
            linkAnchorsComplete = readable.linkAnchorsComplete,
            documentAnchors = readable.documentAnchors,
            documentAnchorsComplete = readable.documentAnchorsComplete,
        ))
    }

    /**
     * PPRule's safe HTML formatter deliberately removes markup before this
     * parser receives the projection. Normalize that plain-text projection by
     * the same Unicode line-boundary rules as the HTML path; otherwise its
     * full-width paragraph indents and whitespace-only break lines leak into
     * the native chapter text.
     */
    private fun plainTextToReadableContent(content: String): ReadableChapterContent {
        val output = StringBuilder()
        var textLineCount = 0
        content.replace('\u00a0', ' ').lineSequence().forEach { line ->
            val leading = line.indexOfFirst {
                !it.isWhitespace() && !java.lang.Character.isSpaceChar(it)
            }.let { if (it < 0) line.length else it }
            val trailing = line.indexOfLast {
                !it.isWhitespace() && !java.lang.Character.isSpaceChar(it)
            } + 1
            if (trailing > leading) {
                if (textLineCount > 0) output.append('\n')
                output.append(line.substring(leading, trailing))
                textLineCount++
            }
        }
        return ReadableChapterContent(
            output.toString(), emptyList(), true, emptyList(), true, emptyList(), true,
        )
    }

    private fun htmlToReadableContent(html: String, baseUrl: String): ReadableChapterContent? = runCatching {
        val body = Jsoup.parseBodyFragment(html).body()
        body.select("script,style,noscript,iframe").remove()
        body.select("br").forEach { it.replaceWith(TextNode("\n")) }
        body.select("p,div,section,article,li,h1,h2,h3,h4,h5,h6,blockquote,pre").forEach {
            it.appendChild(TextNode("\n"))
        }
        val rawLinks = ArrayList<String?>()
        val rawDocumentAnchors = ArrayList<String>()
        val linkStartMarker = '\uE000'
        val linkEndMarker = '\uE001'
        val documentAnchorMarker = '\uE002'
        if (body.wholeText().any { it == linkStartMarker || it == linkEndMarker || it == documentAnchorMarker }) return null
        if (body.select("a a").isNotEmpty()) return null

        val seenDocumentAnchors = HashSet<String>()
        var documentAnchorsComplete = true
        body.select("[id],a[name]").toList().forEach { element ->
            val identifiers = ArrayList<String>()
            element.attr("id").trim().takeIf(String::isNotEmpty)?.let(identifiers::add)
            if (element.normalName() == "a") {
                element.attr("name").trim().takeIf(String::isNotEmpty)?.let(identifiers::add)
            }
            val newIdentifiers = identifiers.filter { id ->
                if (id.length > 4096 || rawDocumentAnchors.size >= 8192) {
                    documentAnchorsComplete = false
                    false
                } else if (seenDocumentAnchors.add(id)) {
                    rawDocumentAnchors += id
                    true
                } else {
                    false
                }
            }
            if (newIdentifiers.isNotEmpty()) {
                val markers = documentAnchorMarker.toString().repeat(newIdentifiers.size)
                if (element.normalName() == "img") {
                    element.before(TextNode(markers))
                } else {
                    val firstChild = element.childNodes().firstOrNull()
                    if (firstChild is TextNode) {
                        val raw = firstChild.getWholeText()
                        val leading = raw.indexOfFirst { !it.isWhitespace() }
                            .let { if (it < 0) raw.length else it }
                        if (leading > 0) {
                            firstChild.text(raw.substring(0, leading))
                            firstChild.after(TextNode(markers + raw.substring(leading)))
                        } else {
                            firstChild.before(TextNode(markers))
                        }
                    } else {
                        element.prependChild(TextNode(markers))
                    }
                }
            }
        }

        data class RawImage(val url: String?, val alt: String?, val expression: String?, val clickScript: String?)
        val rawImages = ArrayList<RawImage>()
        body.select("img").forEach { image ->
            val rawUrl = sequenceOf("src", "data-src", "data-original", "data-url")
                .map { image.attr(it).trim() }
                .firstOrNull(String::isNotBlank)
            val (urlWithoutOptions, clickScript) = splitImageUrlOptions(rawUrl.orEmpty())
            val resolvedUrl = urlWithoutOptions.takeIf(String::isNotBlank)?.let { value ->
                if (value.startsWith("data:", ignoreCase = true)) value
                else runCatching { WebUrlResolver.resolve(baseUrl, value) }.getOrNull()
            }
            rawImages += RawImage(resolvedUrl, image.attr("alt").takeIf(String::isNotBlank), rawUrl, clickScript)
            image.replaceWith(TextNode("\uFFFC"))
        }

        body.select("a[href]").toList().forEach { link ->
            val href = link.attr("href").trim()
            val resolved = href.takeIf(String::isNotBlank)?.let {
                runCatching { WebUrlResolver.resolve(baseUrl, it) }.getOrNull()
            }?.takeIf { isSafeHttpLink(it) }
            rawLinks += resolved
            link.replaceWith(TextNode(linkStartMarker.toString() + link.wholeText() + linkEndMarker))
        }

        val output = StringBuilder()
        val anchors = ArrayList<ChapterImageAnchor>()
        val links = ArrayList<ChapterLinkAnchor>()
        val documentAnchors = ArrayList<ChapterDocumentAnchor>()
        var imageIndex = 0
        var linkIndex = 0
        var documentAnchorIndex = 0
        val pendingDocumentAnchorIds = ArrayList<String>()
        var activeLinkStart: Int? = null
        var textLineCount = 0
        var complete = true
        var linksComplete = true
        body.wholeText().replace('\u00a0', ' ').lineSequence().forEach { line ->
            // Ideographic spaces are used as paragraph indentation by the native
            // formatter, but Char.isWhitespace() alone does not classify U+3000.
            // Treat Unicode space characters as trim whitespace too, so indentation
            // and whitespace-only paragraphs never leak into the chapter text.
            val leading = line.indexOfFirst { !it.isWhitespace() && !java.lang.Character.isSpaceChar(it) }
                .let { if (it < 0) line.length else it }
            val trailing = line.indexOfLast { !it.isWhitespace() && !java.lang.Character.isSpaceChar(it) } + 1
            if (trailing > leading) {
                val segment = line.substring(leading, trailing)
                val hasText = segment.any { it != '\uFFFC' && it != linkStartMarker && it != linkEndMarker && it != documentAnchorMarker }
                val hasImage = segment.any { it == '\uFFFC' }
                if (hasText && textLineCount > 0) output.append('\n')
                // A named anchor can occupy a line by itself immediately before
                // a block separator. Defer it until the next text/image position,
                // after that separator has been appended, so its UTF-16 offset
                // points at the actual following content rather than one unit early.
                if ((hasText || hasImage) && pendingDocumentAnchorIds.isNotEmpty()) {
                    pendingDocumentAnchorIds.forEach { id ->
                        documentAnchors += ChapterDocumentAnchor(id, output.length)
                    }
                    pendingDocumentAnchorIds.clear()
                }
                segment.forEach { character ->
                    when (character) {
                        documentAnchorMarker -> {
                            val id = rawDocumentAnchors.getOrNull(documentAnchorIndex)
                            if (id != null) {
                                if (hasText || hasImage) documentAnchors += ChapterDocumentAnchor(id, output.length)
                                else pendingDocumentAnchorIds += id
                            } else {
                                documentAnchorsComplete = false
                            }
                            documentAnchorIndex++
                        }
                        linkStartMarker -> activeLinkStart = output.length
                        linkEndMarker -> {
                            val start = activeLinkStart
                            val end = output.length
                            val url = rawLinks.getOrNull(linkIndex)
                            if (start != null && end > start) links += ChapterLinkAnchor(
                                "link:$linkIndex:$start", url, start, end,
                            ) else linksComplete = false
                            if (url.isNullOrBlank()) linksComplete = false
                            activeLinkStart = null
                            linkIndex++
                        }
                        '\uFFFC' -> {
                            val raw = rawImages.getOrNull(imageIndex)
                            val offset = output.length
                            val url = raw?.url
                            anchors += ChapterImageAnchor(
                                id = "image:$imageIndex:$offset", sourceUrl = url, altText = raw?.alt,
                                textOffsetUtf16 = offset, sourceExpression = raw?.expression,
                                imageClickScript = raw?.clickScript,
                            )
                            if (url.isNullOrBlank()) complete = false
                            imageIndex++
                        }
                        else -> output.append(character)
                    }
                }
                if (hasText) textLineCount++
            }
        }
        if (pendingDocumentAnchorIds.isNotEmpty()) {
            pendingDocumentAnchorIds.forEach { id ->
                documentAnchors += ChapterDocumentAnchor(id, output.length)
            }
            pendingDocumentAnchorIds.clear()
        }
        if (imageIndex != rawImages.size) complete = false
        if (linkIndex != rawLinks.size || activeLinkStart != null) linksComplete = false
        if (documentAnchorIndex != rawDocumentAnchors.size) documentAnchorsComplete = false
        ReadableChapterContent(
            output.toString(), anchors, complete, links, linksComplete,
            documentAnchors, documentAnchorsComplete,
        )
    }.getOrNull()

    private fun isSafeHttpLink(value: String): Boolean = runCatching {
        val uri = java.net.URI(value)
        uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }.getOrDefault(false)

    /** Matches AnalyzeUrl.paramPattern from the pinned upstream Legado commit. */
    private fun splitImageUrlOptions(rawUrl: String): Pair<String, String?> {
        val match = IMAGE_URL_OPTION_PATTERN.find(rawUrl) ?: return rawUrl to null
        val url = rawUrl.substring(0, match.range.first)
        val optionsJson = rawUrl.substring(match.range.last + 1)
        val clickScript = runCatching {
            JsonParser.parseString(optionsJson).asJsonObject
                .get("click")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString?.takeIf(String::isNotBlank)
        }.getOrNull()
        return url to clickScript
    }

    private companion object {
        val IMAGE_URL_OPTION_PATTERN = Regex("""\s*,\s*(?=\{)""")
        val HTML_TAG_PATTERN = Regex("""</?[A-Za-z][^>]*>""")
    }

    private fun unsupported(source: BookSource, reason: String) =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Source '${source.id}' content rule requires unsupported behavior: $reason",
        )
}
