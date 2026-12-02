package app.badcat.engine

/**
 * Bounded search result parser for the official Legado SearchRule
 * field names. Each bookList element is evaluated independently so item
 * selectors are not accidentally applied to the whole response document.
 *
 * Bounded regex is supported for collection roots and scalar fields. Full
 * AnalyzeRule semantics (JS, variable interpolation, filters, chained per-item
 * rule modes and direct-detail detection) remain unsupported.
 */
class CssSearchResultsParser {

    fun parse(
        source: BookSource,
        response: SourceHttpResponse,
        stage: SourceRuleStage = SourceRuleStage.SEARCH,
    ): EngineResult<List<BookCandidate>> {
        require(stage == SourceRuleStage.SEARCH || stage == SourceRuleStage.EXPLORE) {
            "Search-result parser only supports search and explore stages"
        }
        val rules = when (val result = SourceRuleResolver.resolveObject(source, stage)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val listRule = rules["bookList"]?.takeIf(String::isNotBlank)
            ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Source '${source.id}' has no ${stage.name.lowercase()} bookList rule",
            )
        if (listRule.contains("@js:", ignoreCase = true) || listRule.contains("{{")) {
            return unsupported(source, "JavaScript or interpolation in bookList")
        }
        if (hasNonHtmlOutputSuffix(listRule)) {
            return unsupported(source, "bookList must return element HTML, not extracted text or attributes")
        }

        // Preserve the original response bytes/text for regex roots; Jsoup.outerHtml()
        // normalizes attribute quotes and can change the meaning of an imported regex.
        val document = SourceDocument(response.finalUrl, response.body, response.contentType)
        val normalizedListRule = normalizeJsonRule(response.body, listRule)
        val rootIsRegex = isSimpleRegexCollectionRule(normalizedListRule)
        val legacyRegexMode = rootIsRegex
        val regexItems = if (rootIsRegex) {
            when (val result = LegadoRegexElementEvaluator.evaluateGroups(
                response.body,
                normalizedListRule.trim().let { if (it.startsWith("@regex:", true)) it.substringAfter(':') else it.substring(1) },
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
        } else null
        val items = regexItems?.map { SearchCollectionItem(it.firstOrNull().orEmpty(), it) }
            ?: when (val result = LegadoRuleExpressionDispatcher.evaluateElements(document, normalizedListRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.map { SearchCollectionItem(it) }
            }

        val candidates = ArrayList<BookCandidate>()
        try {
            for (item in items) {
                val itemHtml = item.html
                // Collection roots may return either HTML fragments or JSON values.
                // Keep the selected fragment as a SourceDocument so each field is
                // evaluated by the same CSS/XPath/JSONPath dispatcher as its root.
                val itemDocument = SourceDocument(response.finalUrl, itemHtml, response.contentType)
                val name = field(source, rules, "name", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups) ?: continue
                val bookUrl = field(source, rules, "bookUrl", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups)
                    ?.takeIf(String::isNotBlank) ?: continue
                candidates += BookCandidate(
                    sourceId = source.id,
                    name = name,
                    author = field(source, rules, "author", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups),
                    bookUrl = bookUrl,
                    coverUrl = field(source, rules, "coverUrl", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups),
                    latestChapter = field(source, rules, "lastChapter", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups),
                    intro = field(source, rules, "intro", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups),
                    status = field(source, rules, "bookStatus", itemDocument, legacyRegexMode = legacyRegexMode, regexGroups = item.regexGroups),
                )
            }
        } catch (failure: SearchParseFailure) {
            return failure.failure
        } catch (failure: UnsupportedSearchRule) {
            return unsupported(source, failure.message ?: "unsupported search field")
        } catch (failure: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Could not parse search results for source '${source.id}'",
                failure,
            )
        }
        if (candidates.isEmpty() && items.isNotEmpty()) {
            val sampleDocument = SourceDocument(response.finalUrl, items.first().html, response.contentType)
            val nameProbe = rules["name"]?.let { evaluateScalarRule(sampleDocument, normalizeJsonRule(items.first().html, it)) }
            val urlProbe = rules["bookUrl"]?.let { evaluateScalarRule(sampleDocument, normalizeJsonRule(items.first().html, it)) }
            return unsupported(
                source,
                "bookList matched ${items.size} records but no name/bookUrl was extracted; " +
                    "nameProbe=$nameProbe; urlProbe=$urlProbe; first record: ${items.first().html.take(180)}",
            )
        }
        return EngineResult.Success(candidates.distinctBy { it.bookUrl })
    }

    /**
     * Asynchronous variant used by the production search/explore services.
     * It executes bounded @js field rules per isolated result card; the ordinary
     * parse() API remains synchronous and fail-closed for callers without a script host.
     */
    suspend fun parseWithScripts(
        source: BookSource,
        response: SourceHttpResponse,
        scriptRuntime: SourceScriptRuntime,
        stage: SourceRuleStage = SourceRuleStage.SEARCH,
        key: String = "",
        page: Int = 1,
    ): EngineResult<List<BookCandidate>> {
        require(stage == SourceRuleStage.SEARCH || stage == SourceRuleStage.EXPLORE) {
            "Search-result parser only supports search and explore stages"
        }
        val rules = when (val result = SourceRuleResolver.resolveObject(source, stage)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val listRule = rules["bookList"]?.takeIf(String::isNotBlank)
            ?: return unsupported(source, "missing bookList rule")
        var rootExpression = when (val put = LegadoPutRule.resolve(
            source,
            listRule.trim(),
            SourceDocument(response.finalUrl, response.body, response.contentType, key, page),
            scriptRuntime,
        )) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> put.value
        }
        rootExpression = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = rootExpression,
                result = response.body,
                baseUrl = response.finalUrl,
                ruleName = "bookList",
                scriptRuntime = scriptRuntime,
                key = key,
                page = page,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
        val rootIsRegex = isSimpleRegexCollectionRule(rootExpression)
        val legacyRegexMode = rootIsRegex
        val items = if (rootExpression.startsWith("@js:", true) ||
            rootExpression.startsWith("javascript:", true)
        ) {
            val script = rootExpression.substringAfter(':').trim()
            if (script.isBlank()) return unsupported(source, "empty JavaScript bookList")
            val rendered = when (val result = scriptRuntime.evaluate(
                source = source,
                script = script,
                bindings = mapOf(
                    "result" to response.body,
                    "baseUrl" to response.finalUrl,
                    "sourceUrl" to source.id,
                    "sourceId" to source.id,
                    "sourceName" to source.name,
                    "ruleName" to "bookList",
                    "key" to key,
                    "page" to page.toString(),
                ),
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // A script can return serialized JSON arrays or HTML fragments.
            // Preserve each JSON object as its own document for JSONPath field rules.
            val trimmed = rendered.trim()
            if (trimmed.startsWith("[")) {
                runCatching {
                    val array = com.google.gson.JsonParser.parseString(trimmed).asJsonArray
                    array.map { element ->
                        require(element.isJsonObject || element.isJsonArray)
                        SearchCollectionItem(element.toString())
                    }
                }.getOrElse {
                    return unsupported(source, "JavaScript bookList must return a valid JSON array or HTML fragments")
                }
            } else {
                val fragment = org.jsoup.Jsoup.parseBodyFragment(rendered)
                fragment.body().children().map { SearchCollectionItem(it.outerHtml()) }
            }
        } else {
            if (rootExpression.contains("{{")) {
                return unsupported(source, "unresolved bookList interpolation")
            }
            if (hasNonHtmlOutputSuffix(rootExpression)) {
                return unsupported(source, "bookList must return element HTML")
            }
            val jsonRootRule = normalizeJsonRule(response.body, rootExpression)
            if (rootIsRegex) {
                when (val result = LegadoRegexElementEvaluator.evaluateGroups(
                    response.body,
                    jsonRootRule.trim().let { if (it.startsWith("@regex:", true)) it.substringAfter(':') else it.substring(1) },
                )) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.map { SearchCollectionItem(it.firstOrNull().orEmpty(), it) }
                }
            } else {
                val rootDocument = SourceDocument(response.finalUrl, response.body, response.contentType, key, page)
                when (val result = evaluateCollectionRule(rootDocument, jsonRootRule)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.map { SearchCollectionItem(it) }
                }
            }
        }

        suspend fun fieldValue(fieldName: String, item: SearchCollectionItem): EngineResult<String?> {
            val itemHtml = item.html
            val expression = rules[fieldName]?.takeIf(String::isNotBlank) ?: return EngineResult.Success(null)
            val directGet = LegadoPutRule.isDirectGet(expression)
            val itemDocument = SourceDocument(response.finalUrl, itemHtml, response.contentType, key, page)
            val withoutPut = when (val put = LegadoPutRule.resolve(source, expression, itemDocument, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            val trimmed = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = withoutPut,
                result = itemHtml,
                baseUrl = response.finalUrl,
                ruleName = fieldName,
                scriptRuntime = scriptRuntime,
                key = key,
                page = page,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
            val captureExpanded = expandRegexCaptureReferences(trimmed, item.regexGroups)
            if (captureExpanded != null && captureExpanded.second) {
                val value = captureExpanded.first.trim().takeIf(String::isNotEmpty) ?: return EngineResult.Success(null)
                return if (fieldName == "bookUrl" || fieldName == "coverUrl") {
                    runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, value)) }
                        .getOrElse { unsupported(source, "$fieldName capture must resolve to a credential-free HTTP(S) URL") }
                } else EngineResult.Success(value)
            }
            val resolvedTrimmed = captureExpanded?.first ?: trimmed
            if (directGet) {
                val value = resolvedTrimmed.trim().takeIf(String::isNotEmpty) ?: return EngineResult.Success(null)
                if (fieldName == "bookUrl" || fieldName == "coverUrl") {
                    return runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, value)) }
                        .getOrElse { unsupported(source, "$fieldName stored value must resolve to a credential-free HTTP(S) URL") }
                }
                return EngineResult.Success(value)
            }
            if ((fieldName == "bookUrl" || fieldName == "coverUrl") && isLiteralUrlRule(resolvedTrimmed)) {
                return runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, resolvedTrimmed)) }
                    .getOrElse { unsupported(source, "$fieldName literal must resolve to a credential-free HTTP(S) URL") }
            }
            val atJsSuffixIndex = resolvedTrimmed.indexOf("@js:", ignoreCase = true)
            val jsBlockStart = resolvedTrimmed.indexOf("<js>", ignoreCase = true)
            val useJsBlock = jsBlockStart > 0 &&
                (atJsSuffixIndex < 0 || jsBlockStart < atJsSuffixIndex)
            val jsBlockEnd = if (useJsBlock) {
                resolvedTrimmed.indexOf("</js>", jsBlockStart + "<js>".length, ignoreCase = true)
            } else -1
            val scriptSuffix = atJsSuffixIndex > 0 || useJsBlock
            if (scriptSuffix) {
                val selectorExpression: String
                val script: String
                if (useJsBlock) {
                    if (jsBlockEnd < 0 || resolvedTrimmed.substring(jsBlockEnd + "</js>".length).isNotBlank()) {
                        return unsupported(source, "JavaScript block for '$fieldName' must end with </js>")
                    }
                    selectorExpression = resolvedTrimmed.substring(0, jsBlockStart).trim()
                    script = resolvedTrimmed.substring(jsBlockStart + "<js>".length, jsBlockEnd).trim()
                } else {
                    selectorExpression = resolvedTrimmed.substring(0, atJsSuffixIndex).trim()
                    script = resolvedTrimmed.substring(atJsSuffixIndex + "@js:".length).trim()
                }
                if (selectorExpression.isBlank() || script.isBlank()) {
                    return unsupported(source, "JavaScript suffix for '$fieldName' requires a selector and script")
                }
                val selected = if (withoutPut.contains("{{")) {
                    // Some imported Legado sources build the JS input directly
                    // from JSONPath template values, e.g.
                    // "{{$.category_name}},{{$.status}}@js:...".
                    // The template resolver above has already expanded these
                    // values; treating the prefix as a CSS selector loses them.
                    selectorExpression
                } else try {
                    field(
                        source,
                        rules,
                        fieldName,
                        itemDocument,
                        expressionOverride = normalizeJsonRule(itemHtml, selectorExpression),
                        legacyRegexMode = legacyRegexMode,
                        regexGroups = item.regexGroups,
                    )
                } catch (failure: SearchParseFailure) {
                    return failure.failure
                } catch (failure: UnsupportedSearchRule) {
                    return unsupported(source, failure.message ?: "unsupported selector before JavaScript suffix")
                }
                if (selected.isNullOrBlank()) return EngineResult.Success(null)
                val evaluated = when (val result = scriptRuntime.evaluate(
                    source = source,
                    script = script,
                    bindings = mapOf(
                        "result" to selected,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to fieldName,
                        "key" to key,
                        "page" to page.toString(),
                    ),
                )) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.trim().takeIf(String::isNotEmpty)
                }
                if (evaluated == null) return EngineResult.Success(null)
                if (fieldName == "bookUrl" || fieldName == "coverUrl") {
                    return runCatching { WebUrlResolver.resolve(response.finalUrl, evaluated) }.fold(
                        onSuccess = { EngineResult.Success(it) },
                        onFailure = { unsupported(source, "$fieldName script result must be a credential-free HTTP(S) URL") },
                    )
                }
                return EngineResult.Success(evaluated)
            }
            if (resolvedTrimmed.startsWith("@js:", true) || resolvedTrimmed.startsWith("javascript:", true)) {
                val script = resolvedTrimmed.substringAfter(':').trim()
                if (script.isBlank()) return unsupported(source, "empty JavaScript rule for '$fieldName'")
                val evaluated = when (val result = scriptRuntime.evaluate(
                    source = source,
                    script = script,
                    bindings = mapOf(
                        "result" to itemHtml,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to fieldName,
                        "key" to key,
                        "page" to page.toString(),
                    ),
                )) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.trim().takeIf(String::isNotEmpty)
                }
                if (evaluated == null) return EngineResult.Success(null)
                if (fieldName == "bookUrl" || fieldName == "coverUrl") {
                    return runCatching { WebUrlResolver.resolve(response.finalUrl, evaluated) }.fold(
                        onSuccess = { EngineResult.Success(it) },
                        onFailure = { unsupported(source, "$fieldName script result must be a credential-free HTTP(S) URL") },
                    )
                }
                return EngineResult.Success(evaluated)
            }
            return try {
                EngineResult.Success(field(
                    source,
                    rules,
                    fieldName,
                    SourceDocument(response.finalUrl, itemHtml, response.contentType, key, page),
                    expressionOverride = normalizeJsonRule(itemHtml, resolvedTrimmed),
                    regexGroups = item.regexGroups,
                    legacyRegexMode = legacyRegexMode,
                ))
            } catch (failure: SearchParseFailure) {
                failure.failure
            } catch (failure: UnsupportedSearchRule) {
                unsupported(source, failure.message ?: "unsupported search field")
            }
        }

        val candidates = ArrayList<BookCandidate>()
        for (item in items) {
            val name = when (val result = fieldValue("name", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            } ?: continue
            val bookUrl = when (val result = fieldValue("bookUrl", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }?.takeIf(String::isNotBlank) ?: continue
            val author = when (val result = fieldValue("author", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val cover = when (val result = fieldValue("coverUrl", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val latest = when (val result = fieldValue("lastChapter", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val intro = when (val result = fieldValue("intro", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val bookStatus = when (val result = fieldValue("bookStatus", item)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            candidates += BookCandidate(source.id, name, author, bookUrl, cover, latest, intro, bookStatus)
        }
        return EngineResult.Success(candidates.distinctBy { it.bookUrl })
    }

    private fun field(
        source: BookSource,
        rules: Map<String, String>,
        key: String,
        itemDocument: SourceDocument,
        expressionOverride: String? = null,
        legacyRegexMode: Boolean = false,
        regexGroups: List<String> = emptyList(),
    ): String? {
        val expression = expressionOverride?.takeIf(String::isNotBlank)
            ?: rules[key]?.takeIf(String::isNotBlank)
            ?: return null
        if (expression.contains("@js:", ignoreCase = true) || expression.contains("{{")) {
            throw UnsupportedSearchRule(source.id, key)
        }
        val captureExpanded = expandRegexCaptureReferences(expression, regexGroups)
        if (captureExpanded != null && captureExpanded.second) {
            val value = captureExpanded.first.trim().takeIf(String::isNotEmpty) ?: return null
            return if (key == "bookUrl" || key == "coverUrl") {
                try { WebUrlResolver.resolve(itemDocument.url, value) }
                catch (_: Exception) { throw UnsupportedSearchRule(source.id, "$key capture must resolve to an HTTP(S) URL") }
            } else value
        }
        val captureRule = captureExpanded?.first ?: expression
        val extractionRule = when (key) {
            "bookUrl" -> LegadoRuleReplacement.transformExpression(captureRule) {
                it.replace(Regex("@href$", RegexOption.IGNORE_CASE), "@attr(href)")
            }
            "coverUrl" -> LegadoRuleReplacement.transformExpression(captureRule) {
                it.replace(Regex("@src$", RegexOption.IGNORE_CASE), "@attr(src)")
            }
            else -> captureRule
        }
        val extracted = if (legacyRegexMode) {
            val parsed = LegadoRuleReplacement.parse(extractionRule)
            val raw = when (val result = LegadoRegexElementEvaluator.evaluateScalar(itemDocument.body, parsed.expression)) {
                is EngineResult.Failure -> throw SearchParseFailure(result)
                is EngineResult.Success -> (result.value.getOrNull(1) ?: result.value.firstOrNull())
                    ?.trim()?.takeIf(String::isNotEmpty)
            }
            if (raw == null) null else when (val replaced = parsed.apply(listOf(raw))) {
                is EngineResult.Failure -> throw SearchParseFailure(replaced)
                is EngineResult.Success -> replaced.value.firstOrNull()?.trim()?.takeIf(String::isNotEmpty)
            }
        } else {
            when (val result = evaluateScalarRule(itemDocument, extractionRule)) {
                is EngineResult.Failure -> throw SearchParseFailure(result)
                is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(extractionRule, result.value)
                    ?.trim()?.takeIf(String::isNotEmpty)
            }
        }
        return extracted?.let { value ->
            if (key == "bookUrl" || key == "coverUrl") {
                return try {
                    WebUrlResolver.resolve(itemDocument.url, value)
                } catch (_: Exception) {
                    throw UnsupportedSearchRule(source.id, "$key must resolve to an HTTP(S) URL")
                }
            }
            value
        }
    }

    /**
     * bookList is a collection of element nodes, not a scalar field. Apply
     * @html to every top-level branch so && / || / %% never mix serialized
     * elements with text values before each card is parsed independently.
     */
    private data class SearchCollectionItem(val html: String, val regexGroups: List<String> = emptyList())

    private fun isSimpleRegexCollectionRule(expression: String): Boolean {
        val root = LegadoRuleReplacement.parse(expression).expression.trim()
        return (root.startsWith(":") || root.startsWith("@regex:", true)) &&
            runCatching { RuleExpressionTokenizer.splitByFirstTopLevelOperator(root, allowLeadingColonRegex = true).operator == null }.getOrDefault(false)
    }

    /** Expand AnalyzeRule's $1/$2 references against the matching collection record. */
    private fun expandRegexCaptureReferences(expression: String, groups: List<String>): Pair<String, Boolean>? {
        if (groups.isEmpty()) return null
        val token = Regex("\\$(\\d+)")
        if (!token.containsMatchIn(expression)) return null
        val expanded = token.replace(expression) { match ->
            groups.getOrNull(match.groupValues[1].toIntOrNull() ?: -1).orEmpty()
        }
        val onlyCapture = Regex("^\\$(\\d+)$").matches(expression.trim())
        return expanded to onlyCapture
    }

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

    private fun isLiteralUrlRule(value: String): Boolean =
        value.startsWith("http://", true) || value.startsWith("https://", true) ||
            value.startsWith("/") || value.startsWith("./") || value.startsWith("../")

    private fun normalizeJsonRule(body: String, rule: String): String {
        val trimmed = rule.trim()
        if (trimmed.startsWith("$") || trimmed.startsWith("@json", true)) return trimmed
        val jsonBody = body.trimStart().let { it.startsWith("{") || it.startsWith("[") }
        val barePath = trimmed.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*"))
        return if (jsonBody && barePath) "$.$trimmed" else trimmed
    }

    private fun normalizeHtmlOutput(rule: String): String {
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(rule)
        if (split.operator == null) {
            return if (hasHtmlOutputSuffix(rule)) rule else "$rule@html"
        }
        return split.rules.joinToString(split.operator) { normalizeHtmlOutput(it) }
    }

    private fun hasHtmlOutputSuffix(rule: String): Boolean =
        rule.trim().endsWith("@html", ignoreCase = true)

    private fun hasNonHtmlOutputSuffix(rule: String): Boolean {
        val root = LegadoRuleReplacement.parse(rule).expression.trim()
        if (root.startsWith(":") || root.startsWith("@regex:", ignoreCase = true)) return false
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(root)
        if (split.operator != null) return split.rules.any(::hasNonHtmlOutputSuffix)
        val value = root
        return listOf("@text", "@ownText", "@href", "@src", "@tag")
            .any { value.endsWith(it, ignoreCase = true) } ||
            Regex("@attr\\([^)]*\\)$", RegexOption.IGNORE_CASE).containsMatchIn(value)
    }

    private fun unsupported(source: BookSource, detail: String) =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Source '${source.id}' search/explore rule requires unsupported feature: $detail",
        )

    private class UnsupportedSearchRule(sourceId: String, field: String) :
        RuntimeException("Source '$sourceId' search field '$field' requires JavaScript/interpolation")

    private class SearchParseFailure(val failure: EngineResult.Failure) : RuntimeException(failure.message)
}
