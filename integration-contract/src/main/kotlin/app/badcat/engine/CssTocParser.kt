package app.badcat.engine

import org.jsoup.Jsoup

data class ParsedTocPage(
    val chapters: List<BookChapter>,
    val nextPageUrls: List<String>,
    /** A leading '-' on chapterList requests reverse source order (Legado semantics). */
    val reverseChapterOrder: Boolean = false,
)

/**
 * Bounded parser for official Legado TocRule fields; chapterList supports CSS and regex roots.
 * Pagination links are returned to the service; script formatting, VIP/pay,
 * volume semantics and full AnalyzeRule expressions are not interpreted.
 */
class CssTocParser {
    /** Executes bounded JavaScript chapter fields for each isolated TOC row. */
    suspend fun parseWithScripts(
        source: BookSource,
        response: SourceHttpResponse,
        bookUrl: String,
        scriptRuntime: SourceScriptRuntime,
        page: Int = 1,
        fallbackChapterUrl: String = response.finalUrl,
    ): EngineResult<ParsedTocPage> {
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.TOC)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val rawListRule = rules["chapterList"]?.takeIf(String::isNotBlank)
            ?: return unsupported(source, "missing chapterList rule")
        val reverseChapterOrder = rawListRule.trimStart().startsWith("-")
        var resolvedListRule = when (val put = LegadoPutRule.resolve(
            source,
            rawListRule.trimStart().removePrefix("-").removePrefix("+").trimStart(),
            SourceDocument(response.finalUrl, response.body, response.contentType, page = page),
            scriptRuntime,
        )) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> put.value
        }
        resolvedListRule = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = resolvedListRule,
                result = response.body,
                baseUrl = response.finalUrl,
                ruleName = "chapterList",
                scriptRuntime = scriptRuntime,
                page = page,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
        resolvedListRule = resolvedListRule.trimStart().removePrefix("-").removePrefix("+").trimStart()
        if (!resolvedListRule.startsWith("@js:", true) && !resolvedListRule.startsWith("javascript:", true)) {
            resolvedListRule = normalizeJsonRule(response.body, resolvedListRule)
        }
        val legacyRegexMode = resolvedListRule.startsWith(":")
        val root = SourceDocument(response.finalUrl, response.body, response.contentType, page = page)
        val items = if (resolvedListRule.startsWith("@js:", true) ||
            resolvedListRule.startsWith("javascript:", true)
        ) {
            val script = resolvedListRule.substringAfter(':').trim()
            if (script.isBlank()) return unsupported(source, "empty JavaScript chapterList")
            val rendered = when (val result = scriptRuntime.evaluate(
                source = source,
                script = script,
                bindings = mapOf(
                    "result" to response.body,
                    "baseUrl" to response.finalUrl,
                    "sourceUrl" to source.id,
                    "sourceId" to source.id,
                    "sourceName" to source.name,
                    "ruleName" to "chapterList",
                    "page" to page.toString(),
                ),
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val trimmed = rendered.trim()
            if (trimmed.startsWith("[")) {
                runCatching {
                    com.google.gson.JsonParser.parseString(trimmed).asJsonArray.map { element ->
                        require(element.isJsonObject || element.isJsonArray)
                        element.toString()
                    }
                }.getOrElse {
                    return unsupported(source, "JavaScript chapterList must return a valid JSON array or HTML fragments")
                }
            } else {
                org.jsoup.Jsoup.parseBodyFragment(rendered).body().children().map { it.outerHtml() }
            }
        } else {
            if (resolvedListRule.contains("{{")) {
                return unsupported(source, "unresolved chapterList interpolation")
            }
            when (val result = evaluateCollectionRule(root, resolvedListRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
        }

        suspend fun extract(itemHtml: String, key: String): EngineResult<String?> {
            val expression = rules[key]?.takeIf(String::isNotBlank)
                ?: return EngineResult.Success(null)
            val directGet = LegadoPutRule.isDirectGet(expression)
            val itemDocument = SourceDocument(response.finalUrl, itemHtml, response.contentType, page = page)
            var trimmed = when (val put = LegadoPutRule.resolve(source, expression.trim(), itemDocument, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            trimmed = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                    source = source,
                    template = trimmed,
                    result = itemHtml,
                    baseUrl = response.finalUrl,
                    ruleName = key,
                    scriptRuntime = scriptRuntime,
                    page = page,
                )) {
                    is EngineResult.Failure -> return expanded
                    is EngineResult.Success -> expanded.value
                }
            if (directGet) return EngineResult.Success(trimmed.trim().takeIf(String::isNotEmpty))
            if (!trimmed.startsWith("@js:", true) && !trimmed.startsWith("javascript:", true)) {
                trimmed = normalizeJsonRule(itemHtml, trimmed)
            }
            if (key == "chapterUrl" && isLiteralUrlRule(trimmed)) {
                return runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, trimmed)) }
                    .getOrElse { unsupported(source, "chapterUrl literal must resolve to a credential-free HTTP(S) URL") }
            }
            if (trimmed.startsWith("@js:", true) || trimmed.startsWith("javascript:", true)) {
                val script = trimmed.substringAfter(':').trim()
                if (script.isBlank()) return unsupported(source, "empty JavaScript rule for '$key'")
                return when (val result = scriptRuntime.evaluate(
                    source,
                    script,
                    mapOf(
                        "result" to itemHtml,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to key,
                        "page" to page.toString(),
                    ),
                )) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(result.value.trim().takeIf(String::isNotEmpty))
                }
            }
            val normalized = if (key == "chapterUrl") LegadoRuleReplacement.transformExpression(trimmed) {
                it.replace(Regex("@href$", RegexOption.IGNORE_CASE), "@attr(href)")
                    .replace(Regex("@src$", RegexOption.IGNORE_CASE), "@attr(src)")
            } else trimmed
            if (legacyRegexMode) {
                val parsed = LegadoRuleReplacement.parse(normalized)
                val raw = when (val result = LegadoRegexElementEvaluator.evaluateScalar(itemHtml, parsed.expression)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> (result.value.getOrNull(1) ?: result.value.firstOrNull())
                        ?.trim()?.takeIf(String::isNotEmpty)
                } ?: return EngineResult.Success(null)
                return when (val replaced = parsed.apply(listOf(raw))) {
                    is EngineResult.Failure -> replaced
                    is EngineResult.Success -> EngineResult.Success(
                        replaced.value.firstOrNull()?.trim()?.takeIf(String::isNotEmpty),
                    )
                }
            }
            return when (val result = evaluateScalarRule(
                SourceDocument(response.finalUrl, itemHtml, response.contentType, page = page),
                normalized,
            )) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    LegadoRuleExpressionDispatcher.firstScalarValue(normalized, result.value)
                        ?.trim()?.takeIf(String::isNotEmpty),
                )
            }
        }

        if (items.isEmpty()) {
            return unsupported(
                source,
                "chapterList matched zero records; rule='${resolvedListRule}'; " +
                    "response=${response.statusCode} ${response.finalUrl}; " +
                    "contentType=${response.contentType}; body=${response.body.take(240)}",
            )
        }

        val chapters = ArrayList<BookChapter>()
        for ((itemIndex, item) in items.withIndex()) {
            val title = when (val result = extract(item, "chapterName")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            } ?: continue
            val rawUrl = when (val result = extract(item, "chapterUrl")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Upstream Legado retains a titled chapter when chapterUrl is absent/empty,
            // using the requested TOC page URL as its fallback.
            val isVolume = when (val result = extract(item, "isVolume")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val isVip = when (val result = extract(item, "isVip")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val isPay = when (val result = extract(item, "isPay")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val tag = when (val result = extract(item, "updateTime")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value?.takeIf(String::isNotBlank)
            }
            val url = if (rawUrl.isNullOrBlank() && isVolume) {
                "$title$itemIndex"
            } else {
                val chapterUrl = rawUrl?.takeIf(String::isNotBlank) ?: fallbackChapterUrl
                runCatching { WebUrlResolver.resolve(response.finalUrl, chapterUrl) }.getOrElse {
                    return unsupported(source, "chapterUrl must resolve to a credential-free HTTP(S) URL")
                }
            }
            chapters += BookChapter(
                index = chapters.size, title = title, url = url,
                isVolume = isVolume, isVip = isVip, isPay = isPay, tag = tag,
            )
        }

        if (chapters.isEmpty() && items.isNotEmpty()) {
            val sampleDocument = SourceDocument(response.finalUrl, items.first(), response.contentType)
            val nameProbe = rules["chapterName"]?.let { JsonPathRuleEvaluator.evaluate(sampleDocument, it) }
            val urlProbe = rules["chapterUrl"]?.let { JsonPathRuleEvaluator.evaluate(sampleDocument, it) }
            return unsupported(
                source,
                "chapterList matched ${items.size} records but chapterName/chapterUrl were empty; " +
                    "nameProbe=$nameProbe; urlProbe=$urlProbe; first record: ${items.first().take(180)}",
            )
        }
        var nextRule = rules["nextTocUrl"]?.trim().orEmpty()
        val directNextGet = LegadoPutRule.isDirectGet(nextRule)
        nextRule = when (val put = LegadoPutRule.resolve(
            source,
            nextRule,
            SourceDocument(response.finalUrl, response.body, response.contentType, page = page),
            scriptRuntime,
        )) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> put.value
        }
        nextRule = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
            source = source,
            template = nextRule,
            result = response.body,
            baseUrl = response.finalUrl,
            ruleName = "nextTocUrl",
            scriptRuntime = scriptRuntime,
            page = page,
        )) {
            is EngineResult.Failure -> return expanded
            is EngineResult.Success -> expanded.value
        }
        if (!directNextGet && nextRule.isNotBlank() && !nextRule.startsWith("@js:", true) && !nextRule.startsWith("javascript:", true)) {
            nextRule = normalizeJsonRule(response.body, nextRule)
        }
        val nextUrls = if (nextRule.isBlank()) emptyList() else {
            val raw = if (directNextGet) {
                nextRule
            } else if (nextRule.startsWith("@js:", true) || nextRule.startsWith("javascript:", true)) {
                val script = nextRule.substringAfter(':').trim()
                when (val result = scriptRuntime.evaluate(
                    source,
                    script,
                    mapOf(
                        "result" to response.body,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to "nextTocUrl",
                        "page" to page.toString(),
                    ),
                )) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.trim()
                }
            } else if (legacyRegexMode) {
                val parsed = LegadoRuleReplacement.parse(nextRule)
                val raw = when (val result = LegadoRegexElementEvaluator.evaluateScalar(response.body, parsed.expression)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> (result.value.getOrNull(1) ?: result.value.firstOrNull()).orEmpty()
                }
                when (val replaced = parsed.apply(listOf(raw))) {
                    is EngineResult.Failure -> return replaced
                    is EngineResult.Success -> replaced.value.firstOrNull().orEmpty()
                }
            } else {
                val normalized = normalizeLinkExpression(nextRule)
                when (val result = LegadoRuleExpressionDispatcher.evaluate(root, normalized)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(normalized, result.value).orEmpty()
                }
            }
            if (raw.isBlank()) emptyList() else listOf(
                runCatching { WebUrlResolver.resolve(response.finalUrl, raw) }.getOrElse {
                    return unsupported(source, "nextTocUrl must resolve to a credential-free HTTP(S) URL")
                },
            ).filter { it != response.finalUrl }
        }
        return EngineResult.Success(ParsedTocPage(chapters, nextUrls.distinct(), reverseChapterOrder))
    }

    fun parse(
        source: BookSource,
        response: SourceHttpResponse,
        bookUrl: String,
        fallbackChapterUrl: String = response.finalUrl,
    ): EngineResult<ParsedTocPage> {
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.TOC)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val rawListRule = rules["chapterList"]?.takeIf(String::isNotBlank)
            ?: return unsupported(source, "missing chapterList rule")
        val reverseChapterOrder = rawListRule.trimStart().startsWith("-")
        val listRule = rawListRule.trimStart().removePrefix("-").removePrefix("+").trimStart()
        if (rules["chapterName"].isNullOrBlank()) {
            return unsupported(source, "missing chapterName rule")
        }
        if (listOf(listRule, rules["chapterName"], rules["chapterUrl"], rules["nextTocUrl"])
                .filterNotNull().any { it.contains("@js:", true) || it.contains("{{") || it.contains("}}") }) {
            return unsupported(source, "JavaScript or interpolation")
        }

        val normalizedListRule = normalizeJsonRule(response.body, listRule)
        val legacyRegexMode = listRule.trim().startsWith(":")
        val root = SourceDocument(response.finalUrl, response.body, response.contentType)
        val items = when (val result = evaluateCollectionRule(root, normalizedListRule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }

        fun extract(itemHtml: String, expression: String?): EngineResult<String?> {
            if (expression.isNullOrBlank()) return EngineResult.Success(null)
            val normalizedExpression = normalizeJsonRule(itemHtml, expression)
            if (legacyRegexMode) {
                val parsed = LegadoRuleReplacement.parse(normalizedExpression)
                val raw = when (val result = LegadoRegexElementEvaluator.evaluateScalar(itemHtml, parsed.expression)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> (result.value.getOrNull(1) ?: result.value.firstOrNull())
                        ?.trim()?.takeIf(String::isNotEmpty)
                } ?: return EngineResult.Success(null)
                return when (val replaced = parsed.apply(listOf(raw))) {
                    is EngineResult.Failure -> replaced
                    is EngineResult.Success -> EngineResult.Success(
                        replaced.value.firstOrNull()?.trim()?.takeIf(String::isNotEmpty),
                    )
                }
            }
            return when (val result = evaluateScalarRule(
                SourceDocument(response.finalUrl, itemHtml, response.contentType),
                normalizedExpression,
            )) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    LegadoRuleExpressionDispatcher.firstScalarValue(normalizedExpression, result.value)
                        ?.trim()?.takeIf(String::isNotEmpty),
                )
            }
        }

        if (items.isEmpty()) {
            return unsupported(
                source,
                "chapterList matched zero records; rule='${normalizedListRule}'; " +
                    "response=${response.statusCode} ${response.finalUrl}; " +
                    "contentType=${response.contentType}; body=${response.body.take(240)}",
            )
        }

        val chapters = ArrayList<BookChapter>()
        for ((itemIndex, item) in items.withIndex()) {
            val title = when (val result = extract(item, rules["chapterName"])) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            } ?: continue
            val rawUrl = when (val result = extract(item, rules["chapterUrl"]?.let {
                LegadoRuleReplacement.transformExpression(it) { expression ->
                    expression.replace(Regex("@href$", RegexOption.IGNORE_CASE), "@attr(href)")
                        .replace(Regex("@src$", RegexOption.IGNORE_CASE), "@attr(src)")
                }
            })) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Match the pinned Legado behavior: retain the title and use the
            // requested TOC page URL when chapterUrl is missing or empty.
            fun field(key: String): EngineResult<String?> = extract(item, rules[key])
            val isVolume = when (val result = field("isVolume")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val isVip = when (val result = field("isVip")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val isPay = when (val result = field("isPay")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.isTruthyTocFlag()
            }
            val tag = when (val result = field("updateTime")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value?.takeIf(String::isNotBlank)
            }
            val url = if (rawUrl.isNullOrBlank() && isVolume) {
                "$title$itemIndex"
            } else {
                val chapterUrl = rawUrl?.takeIf(String::isNotBlank) ?: fallbackChapterUrl
                runCatching { WebUrlResolver.resolve(response.finalUrl, chapterUrl) }.getOrElse {
                    return unsupported(source, "chapterUrl must resolve to a credential-free HTTP(S) URL")
                }
            }
            chapters += BookChapter(
                index = chapters.size, title = title, url = url,
                isVolume = isVolume, isVip = isVip, isPay = isPay, tag = tag,
            )
        }

        if (chapters.isEmpty() && items.isNotEmpty()) {
            return unsupported(
                source,
                "chapterList matched ${items.size} records but chapterName values were empty; first record: ${items.first().take(180)}",
            )
        }
        val nextUrls = ArrayList<String>()
        val nextRule = rules["nextTocUrl"]?.takeIf(String::isNotBlank)
        if (nextRule != null) {
            val values = if (legacyRegexMode) {
                val parsed = LegadoRuleReplacement.parse(nextRule)
                val raw = when (val result = LegadoRegexElementEvaluator.evaluateScalar(response.body, parsed.expression)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.getOrNull(1) ?: result.value.firstOrNull()
                }
                if (raw == null) emptyList() else when (val replaced = parsed.apply(listOf(raw))) {
                    is EngineResult.Failure -> return replaced
                    is EngineResult.Success -> replaced.value
                }
            } else {
                when (val result = LegadoRuleExpressionDispatcher.evaluate(
                    root,
                    normalizeLinkExpression(normalizeJsonRule(response.body, nextRule)),
                )) {
                    is EngineResult.Failure -> {
                        if (result.code == EngineErrorCode.PARSE) {
                            return unsupported(source, "invalid nextTocUrl selector")
                        }
                        return result
                    }
                    is EngineResult.Success -> listOfNotNull(
                        LegadoRuleExpressionDispatcher.firstScalarValue(normalizeLinkExpression(nextRule), result.value),
                    )
                }
            }
            for (value in values.filter(String::isNotBlank)) {
                val url = runCatching { WebUrlResolver.resolve(response.finalUrl, value) }.getOrElse {
                    return unsupported(source, "nextTocUrl must resolve to a credential-free HTTP(S) URL")
                }
                if (url != response.finalUrl && url !in nextUrls) nextUrls += url
            }
        }
        return EngineResult.Success(ParsedTocPage(chapters, nextUrls, reverseChapterOrder))
    }

    private fun String?.isTruthyTocFlag(): Boolean =
        this?.trim()?.lowercase() in setOf("1", "true", "yes", "是", "vip", "付费")

    private fun isLiteralUrlRule(value: String): Boolean =
        value.startsWith("http://", true) || value.startsWith("https://", true) ||
            value.startsWith("/") || value.startsWith("./") || value.startsWith("../")

    private fun evaluateCollectionRule(document: SourceDocument, rule: String): EngineResult<List<String>> {
        val trimmed = rule.trim()
        val jsonPath = when {
            trimmed.startsWith("@jsonpath:", true) -> trimmed.substringAfter(':').trim()
            trimmed.startsWith("@json:", true) -> trimmed.substringAfter(':').trim()
            trimmed.startsWith("$") -> trimmed
            else -> null
        }
        return jsonPath?.let { JsonPathRuleEvaluator.evaluateElements(document, it) }
            ?: LegadoRuleExpressionDispatcher.evaluateElements(document, trimmed)
    }

    private fun evaluateScalarRule(document: SourceDocument, rule: String): EngineResult<List<String>> {
        val trimmed = rule.trim()
        val jsonPath = when {
            trimmed.startsWith("@jsonpath:", true) -> trimmed.substringAfter(':').trim()
            trimmed.startsWith("@json:", true) -> trimmed.substringAfter(':').trim()
            trimmed.startsWith("$") -> trimmed
            else -> null
        }
        return jsonPath?.let { JsonPathRuleEvaluator.evaluate(document, it) }
            ?: LegadoRuleExpressionDispatcher.evaluate(document, trimmed)
    }

    private fun normalizeJsonRule(body: String, rule: String): String {
        val trimmed = rule.trim()
        if (trimmed.startsWith("$") || trimmed.startsWith("@json", true)) return trimmed
        val jsonBody = body.trimStart().let { it.startsWith("{") || it.startsWith("[") }
        val barePath = trimmed.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*"))
        return if (jsonBody && barePath) "$.$trimmed" else trimmed
    }

    private fun normalizeLinkExpression(expression: String): String =
        LegadoRuleReplacement.transformExpression(expression) { raw ->
            val rule = raw.trim()
            val explicitPath = rule.startsWith("@regex:", true) || rule.startsWith("@xpath:", true) ||
                rule.startsWith("@jsonpath:", true) || rule.startsWith("@json:", true) ||
                rule.startsWith("/") || rule.startsWith("$")
            if (explicitPath) rule else {
                val normalized = rule
                    .replace(Regex("@href$", RegexOption.IGNORE_CASE), "@attr(href)")
                    .replace(Regex("@src$", RegexOption.IGNORE_CASE), "@attr(src)")
                val suffix = normalized.substringAfterLast("@", "").lowercase()
                if (suffix in setOf("text", "owntext", "html", "attr(href)", "attr(src)") ||
                    normalized.contains("@attr(", true)
                ) normalized else "$normalized@attr(href)"
            }
        }

    private fun unsupported(source: BookSource, reason: String) =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Source '${source.id}' TOC rule requires unsupported behavior: $reason",
        )
}
