package app.badcat.engine

import org.jsoup.Jsoup

private val TOC_WORD_COUNT_REGEX = Regex("(?:^|字数[：:、]?|\\s+)([0-9万千百\\.]{1,6}字)")

data class ParsedTocPage(
    val chapters: List<BookChapter>,
    val nextPageUrls: List<String>,
    /** A leading '-' on chapterList requests reverse source order (Legado semantics). */
    val reverseChapterOrder: Boolean = false,
)

/** Resolve and de-duplicate next-page URLs after rule evaluation. */
private fun resolveNextTocUrls(
    response: SourceHttpResponse,
    values: List<String>,
): EngineResult<List<String>> {
    val resolved = ArrayList<String>()
    for (raw in values) {
        val candidate = raw.trim()
        if (candidate.isEmpty()) continue
        val absolute = runCatching { WebUrlResolver.resolve(response.finalUrl, candidate) }
            .getOrElse {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "nextTocUrl must resolve using the pinned Legado URL rules",
                    it,
                )
            }
        if (absolute.isNotBlank() && absolute != response.finalUrl && absolute !in resolved) {
            resolved += absolute
        }
    }
    return EngineResult.Success(resolved)
}

/**
 * Synchronous compatibility path used by [parse]. That API intentionally remains
 * non-suspending and rejects JavaScript rules; script-capable callers use
 * [evaluateNextTocUrls] from [parseWithScripts].
 */
private fun evaluateNextTocUrlsWithoutScripts(
    response: SourceHttpResponse,
    rule: String,
    directGet: Boolean,
    legacyRegexMode: Boolean,
    page: Int,
): EngineResult<List<String>> {
    if (rule.isBlank()) return EngineResult.Success(emptyList())
    if (rule.startsWith("@js:", true) || rule.startsWith("javascript:", true)) {
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "JavaScript nextTocUrl requires the Legado script runtime",
        )
    }
    val values = when {
        directGet -> rule.split('\n')
        legacyRegexMode -> when (val result = evaluateNextTocRegexValues(response.body, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        else -> {
            val root = SourceDocument(
                response.finalUrl,
                response.body,
                response.contentType,
                page = page,
            )
            when (val result = LegadoRuleExpressionDispatcher.evaluate(
                root,
                normalizeLegadoLinkExpression(rule),
            )) {
                is EngineResult.Failure -> return unsupportedNextTocSelectorFailure(result)
                is EngineResult.Success -> result.value
            }
        }
    }
    return resolveNextTocUrls(response, values)
}

/**
 * Evaluate the local @regex:/legacy : regex pagination form with the same
 * capture-row semantics as pinned AnalyzeByRegex.getElements. URL rules need
 * capture group 1 when present, not the entire matched HTML fragment.
 */
private fun evaluateNextTocRegexValues(body: String, rule: String): EngineResult<List<String>> {
    val expression = when {
        rule.startsWith("@regex:", ignoreCase = true) -> rule.substringAfter(':').trim()
        rule.startsWith(":") -> rule.drop(1).trim()
        else -> rule
    }
    val parsed = LegadoRuleReplacement.parse(expression)
    val rows = when (val result = LegadoRegexElementEvaluator.evaluateSourceRuleRows(body, parsed.expression)) {
        is EngineResult.Failure -> return result
        is EngineResult.Success -> result.value
    }
    val captures = rows.mapNotNull { row ->
        (row.getOrNull(1) ?: row.firstOrNull())?.takeIf(String::isNotEmpty)
    }
    return parsed.apply(captures)
}

private fun unsupportedNextTocSelectorFailure(
    failure: EngineResult.Failure,
): EngineResult.Failure = if (failure.code == EngineErrorCode.PARSE) {
    failure.copy(
        code = EngineErrorCode.UNSUPPORTED_RULE,
        message = "Invalid nextTocUrl selector: ${failure.message}",
    )
} else {
    failure
}

/** Pinned AnalyzeRule.getStringList(rule, isUrl = true) semantics for TOC links. */
private suspend fun evaluateNextTocUrls(
    source: BookSource,
    response: SourceHttpResponse,
    rule: String,
    directGet: Boolean,
    legacyRegexMode: Boolean,
    scriptRuntime: SourceScriptRuntime?,
    page: Int,
): EngineResult<List<String>> {
    if (rule.isBlank()) return EngineResult.Success(emptyList())
    val values: List<String> = when {
        directGet -> rule.split('\n')
        rule.startsWith("@js:", true) || rule.startsWith("javascript:", true) -> {
            val runtime = scriptRuntime ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "JavaScript nextTocUrl requires the Legado script runtime",
            )
            when (val result = runtime.evaluate(
                source,
                rule.substringAfter(':').trim(),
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
                is EngineResult.Success -> {
                    val rendered = result.value.trim()
                    val array = runCatching {
                        com.google.gson.JsonParser.parseString(rendered)
                            .takeIf { it.isJsonArray }?.asJsonArray
                    }.getOrNull()
                    if (array != null) {
                        array.mapNotNull { item ->
                            if (item.isJsonNull) null
                            else if (item.isJsonPrimitive) item.asString
                            else item.toString()
                        }
                    } else {
                        rendered.split('\n')
                    }
                }
            }
        }
        legacyRegexMode -> when (val result = evaluateNextTocRegexValues(response.body, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        else -> {
            val root = SourceDocument(
                response.finalUrl,
                response.body,
                response.contentType,
                page = page,
            )
            when (val result = LegadoRuleExpressionDispatcher.evaluate(
                root,
                normalizeLegadoLinkExpression(rule),
            )) {
                is EngineResult.Failure -> return unsupportedNextTocSelectorFailure(result)
                is EngineResult.Success -> result.value
            }
        }
    }
    return resolveNextTocUrls(response, values)
}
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
        tocCountWords: Boolean = true,
        includeNextPage: Boolean = true,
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
                    .getOrElse { unsupported(source, "chapterUrl literal URL could not be resolved") }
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
            val normalized = trimmed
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
            val updateInfo = when (val result = extract(item, "updateTime")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value?.takeIf(String::isNotBlank)
            }
            var tag = updateInfo
            var wordCount: String? = null
            if (tocCountWords && !isVolume && !updateInfo.isNullOrEmpty()) {
                TOC_WORD_COUNT_REGEX.find(updateInfo)?.let { match ->
                    wordCount = match.groupValues[1].trim()
                    tag = updateInfo.replaceFirst(match.value, "").takeIf(String::isNotBlank)
                }
            }
            val url = if (rawUrl.isNullOrBlank() && isVolume) {
                "$title$itemIndex"
            } else {
                val chapterUrl = rawUrl?.takeIf(String::isNotBlank) ?: fallbackChapterUrl
                runCatching { WebUrlResolver.resolve(response.finalUrl, chapterUrl) }.getOrElse {
                    return unsupported(source, "chapterUrl must resolve using the pinned Legado URL rules")
                }
            }
            chapters += BookChapter(
                index = chapters.size, title = title, url = url,
                isVolume = isVolume, isVip = isVip, isPay = isPay, tag = tag,
                wordCount = wordCount, bookUrl = bookUrl, baseUrl = response.finalUrl,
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
        if (!includeNextPage) return EngineResult.Success(ParsedTocPage(chapters, emptyList(), reverseChapterOrder))
        val directNextGet = LegadoPutRule.isDirectGet(nextRule)
        nextRule = when (val put = LegadoPutRule.resolve(source, nextRule, SourceDocument(response.finalUrl, response.body, response.contentType, page = page), scriptRuntime)) { is EngineResult.Failure -> return put; is EngineResult.Success -> put.value }
        nextRule = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(source = source, template = nextRule, result = response.body, baseUrl = response.finalUrl, ruleName = "nextTocUrl", scriptRuntime = scriptRuntime, page = page)) { is EngineResult.Failure -> return expanded; is EngineResult.Success -> expanded.value }
        if (!directNextGet && nextRule.isNotBlank() && !nextRule.startsWith("@js:", true) && !nextRule.startsWith("javascript:", true)) nextRule = normalizeJsonRule(response.body, nextRule)
        val nextUrls = when (val evaluated = evaluateNextTocUrls(source, response, nextRule, directNextGet, nextRule.trimStart().startsWith(":") || nextRule.startsWith("@regex:", true), scriptRuntime, page)) { is EngineResult.Failure -> return evaluated; is EngineResult.Success -> evaluated.value }
        return EngineResult.Success(ParsedTocPage(chapters, nextUrls.distinct(), reverseChapterOrder))
    }

    fun parse(
        source: BookSource,
        response: SourceHttpResponse,
        bookUrl: String,
        fallbackChapterUrl: String = response.finalUrl,
        tocCountWords: Boolean = true,
        includeNextPage: Boolean = true,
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
        // This compatibility API has no Legado script/state runtime. Upstream
        // AnalyzeRule.getStringList applies @put and @get through RuleData and
        // runtime state; never pass those directives to a selector as plain text.
        val synchronousRules = rules.values
        val requiresRuntime = synchronousRules.any { rule ->
            rule.contains("@js:", true) ||
                rule.contains("javascript:", true) ||
                rule.contains("{{") ||
                rule.contains("}}") ||
                rule.contains("@put:", true) ||
                rule.contains("@get:", true)
        }
        if (requiresRuntime) {
            return unsupported(
                source,
                "JavaScript, interpolation, or stateful @put/@get rules require the Legado runtime",
            )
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
            val rawUrl = when (val result = extract(item, rules["chapterUrl"])) {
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
            val updateInfo = when (val result = field("updateTime")) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value?.takeIf(String::isNotBlank)
            }
            var tag = updateInfo
            var wordCount: String? = null
            if (tocCountWords && !isVolume && !updateInfo.isNullOrEmpty()) {
                TOC_WORD_COUNT_REGEX.find(updateInfo)?.let { match ->
                    wordCount = match.groupValues[1].trim()
                    tag = updateInfo.replaceFirst(match.value, "").takeIf(String::isNotBlank)
                }
            }
            val url = if (rawUrl.isNullOrBlank() && isVolume) {
                "$title$itemIndex"
            } else {
                val chapterUrl = rawUrl?.takeIf(String::isNotBlank) ?: fallbackChapterUrl
                runCatching { WebUrlResolver.resolve(response.finalUrl, chapterUrl) }.getOrElse {
                    return unsupported(source, "chapterUrl must resolve using the pinned Legado URL rules")
                }
            }
            chapters += BookChapter(
                index = chapters.size, title = title, url = url,
                isVolume = isVolume, isVip = isVip, isPay = isPay, tag = tag,
                wordCount = wordCount, bookUrl = bookUrl, baseUrl = response.finalUrl,
            )
        }

        if (chapters.isEmpty() && items.isNotEmpty()) {
            return unsupported(
                source,
                "chapterList matched ${items.size} records but chapterName values were empty; first record: ${items.first().take(180)}",
            )
        }
        val nextRule = rules["nextTocUrl"]?.trim().orEmpty()
        val nextUrls = if (!includeNextPage || nextRule.isBlank()) emptyList() else {
            when (val evaluated = evaluateNextTocUrlsWithoutScripts(response, normalizeJsonRule(response.body, nextRule), LegadoPutRule.isDirectGet(nextRule), nextRule.trimStart().startsWith(":") || nextRule.startsWith("@regex:", true), 1)) { is EngineResult.Failure -> return evaluated; is EngineResult.Success -> evaluated.value }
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

    private fun unsupported(source: BookSource, reason: String) =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Source '${source.id}' TOC rule requires unsupported behavior: $reason",
        )
}
