package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.net.URL

/**
 * Resolves explicit parser prefixes and unambiguous path syntax used by imported
 * Legado rule fields. Unprefixed selectors default to CSS, matching the common
 * Legado selector form. Regex and JavaScript are deliberately not guessed as
 * selectors; callers receive a typed unsupported-rule result instead.
 */
data class ResolvedLegadoRuleExpression(
    val type: SelectorRuleType,
    val expression: String,
    /** @CSS: selects direct JSoup CSS rather than the default chained rule grammar. */
    val directCss: Boolean = false,
)

object LegadoRuleExpressionDispatcher {

    /**
     * Resolves one static SourceRule leaf. Combined expressions must be evaluated
     * branch-by-branch because each branch can select a different upstream mode.
     */
    fun resolveSourceRule(
        sourceRule: String,
        contentIsJson: Boolean = false,
    ): EngineResult<ResolvedLegadoRuleExpression> {
        val segments = LegadoSourceRuleParser.splitSourceRule(sourceRule, contentIsJson = contentIsJson)
        if (segments.isEmpty()) return unsupportedSourceRule("Empty SourceRule cannot be resolved")
        if (segments.size != 1) {
            return unsupportedSourceRule("Multi-segment SourceRule requires the complete AnalyzeRule runtime")
        }
        val parsed = segments.single()
        val combined = try {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(parsed.rule)
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado SourceRule expression",
                error,
            )
        }
        if (combined.operator != null) {
            return unsupportedSourceRule("Combined SourceRule must be evaluated branch-by-branch")
        }
        return resolveStaticSourceRuleLeaf(parsed.rule, parsed.mode, contentIsJson)
    }

    /** Evaluate scalar/string-list SourceRule semantics for static selector branches. */
    fun evaluateSourceRule(
        document: SourceDocument,
        sourceRule: String,
        contentIsJson: Boolean = false,
        context: LegadoSourceRuleContext? = null,
    ): EngineResult<List<String>> {
        val segments = context?.sourceRuleParserSession?.splitSourceRuleCacheString(
            sourceRule,
            contentIsJson = contentIsJson,
        ) ?: LegadoSourceRuleParser.splitSourceRule(sourceRule, contentIsJson = contentIsJson)
        if (segments.size != 1) {
            return unsupportedSourceRule("Multi-segment SourceRule requires the complete AnalyzeRule runtime")
        }
        val root = segments.single()
        if (!isStaticSourceRule(root)) {
            return unsupportedSourceRule("Dynamic variables, scripts and replacement suffixes require the full AnalyzeRule runtime")
        }
        val (outerCss, selectorRule) = splitOuterExplicitCss(root.rule)
        return evaluateCombined(
            selectorRule,
            allowLeadingColonRegex = false,
            codeMode = root.mode == LegadoRuleMode.JSON,
        ) { branch ->
            evaluateSourceRuleScalarBranch(
                document, branch, root.mode, contentIsJson,
                allowInnerCssPrefix = false, forceCss = outerCss,
            )
        }
    }

    /**
     * Evaluate a scalar SourceRule in URL mode. With a host context, execute the
     * complete scalar SourceRule chain: nested getString keeps its own default
     * isUrl=false/unescape=true behavior, while the outer Default selector uses
     * getString0 semantics and the outer result is unescaped/resolved only once.
     * Without a context, retain the static selector-only compatibility path.
     */
    fun evaluateSourceRuleUrl(
        document: SourceDocument,
        sourceRule: String,
        baseUrl: String?,
        redirectUrl: URL?,
        contentIsJson: Boolean = false,
        context: LegadoSourceRuleContext? = null,
    ): EngineResult<String> {
        if (sourceRule.isEmpty()) return EngineResult.Success("")
        if (document.initialPayload != null) {
            return LegadoInitialPayloadEvaluator.evaluateScalar(
                document = document,
                sourceRule = sourceRule,
                context = context,
                contentIsJson = contentIsJson,
                isUrl = true,
                baseUrl = baseUrl,
                redirectUrl = redirectUrl,
            )
        }
        if (context != null) {
            return evaluateSourceRuleString(
                document = document,
                sourceRule = sourceRule,
                context = context,
                contentIsJson = contentIsJson,
                isUrl = true,
                baseUrl = baseUrl,
                redirectUrl = redirectUrl,
            )
        }
        val parsedRoot = LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            contentIsJson = contentIsJson,
        ).singleOrNull()
        if (parsedRoot?.mode == LegadoRuleMode.JSON && isStaticSourceRule(parsedRoot)) {
            return when (val scalar = JsonPathRuleEvaluator.evaluateSourceRuleString(document, parsedRoot.rule)) {
                is EngineResult.Failure -> scalar
                is EngineResult.Success -> EngineResult.Success(
                    LegadoAnalyzeRuleUrl.resolveStringResult(listOf(scalar.value), baseUrl, redirectUrl),
                )
            }
        }
        if (parsedRoot?.mode == LegadoRuleMode.XPATH && isStaticSourceRule(parsedRoot)) {
            return when (val scalar = XPathRuleEvaluator.evaluateSourceRuleString(document, parsedRoot.rule)) {
                is EngineResult.Failure -> scalar
                is EngineResult.Success -> EngineResult.Success(
                    LegadoAnalyzeRuleUrl.resolveStringResult(listOf(scalar.value.orEmpty()), baseUrl, redirectUrl),
                )
            }
        }
        val values = when (val evaluated = evaluateSourceRule(
            document = document,
            sourceRule = sourceRule,
            contentIsJson = contentIsJson,
            context = context,
        )) {
            is EngineResult.Failure -> return evaluated
            is EngineResult.Success -> evaluated.value
        }
        val mode = LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            contentIsJson = contentIsJson,
        ).singleOrNull()?.mode
        val scalarValue = if (mode == LegadoRuleMode.DEFAULT) {
            values.firstOrNull().orEmpty()
        } else {
            values.joinToString("\n")
        }
        return EngineResult.Success(
            LegadoAnalyzeRuleUrl.resolveStringResult(listOf(scalarValue), baseUrl, redirectUrl),
        )
    }

    /**
     * Evaluate SourceRule in getStringList(isUrl = true) mode.
     * With a host context, execute the complete multi-segment chain; without one,
     * retain the static selector path. Empty results stay empty (no baseUrl fallback).
     */
    fun evaluateSourceRuleUrls(
        document: SourceDocument,
        sourceRule: String,
        redirectUrl: URL?,
        contentIsJson: Boolean = false,
        context: LegadoSourceRuleContext? = null,
    ): EngineResult<List<String>?> {
        if (sourceRule.isEmpty()) return EngineResult.Success(null)
        if (document.initialPayload != null) {
            return when (val values = LegadoInitialPayloadEvaluator.evaluateList(
                document = document,
                sourceRule = sourceRule,
                context = context,
                contentIsJson = contentIsJson,
                isUrl = true,
                redirectUrl = redirectUrl,
            )) {
                is EngineResult.Failure -> values
                is EngineResult.Success -> EngineResult.Success(values.value)
            }
        }
        if (context != null) {
            return evaluateSourceRuleStringList(
                document = document,
                sourceRule = sourceRule,
                context = context,
                contentIsJson = contentIsJson,
                redirectUrl = redirectUrl,
            )
        }
        val values = when (val evaluated = evaluateSourceRule(
            document = document,
            sourceRule = sourceRule,
            contentIsJson = contentIsJson,
            context = null,
        )) {
            is EngineResult.Failure -> return evaluated
            is EngineResult.Success -> evaluated.value
        }
        return EngineResult.Success(
            LegadoAnalyzeRuleUrl.resolveListResults(values, redirectUrl),
        )
    }

    /**
     * Execute the complete getStringList SourceRule chain for URL lists.
     *
     * Unlike getString, this path keeps selector/JS list values between stages,
     * applies each stage's replacement to every list item, and performs URL
     * absolute-resolution/deduplication only after the final stage. It does not
     * HTML-unescape and never falls back to baseUrl.
     */
    fun evaluateSourceRuleStringList(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
        redirectUrl: URL? = null,
    ): EngineResult<List<String>?> {
        val segments = context.sourceRuleParserSession.splitSourceRuleCacheString(
            sourceRule,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success(null)

        val originalContent: Any? = document.initialPayload?.raw ?: document.body
        var current: Any? = originalContent
        for (segment in segments) {
            val prepared = when (val result = LegadoSourceRulePreparer.prepare(
                parsed = segment,
                content = current,
                context = context,
                putContent = originalContent,
                contentIsJson = contentIsJson,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Upstream prepares each next segment (including @put and makeUpRule)
            // before checking null, but skips selector/script and replacement work.
            if (current == null) continue

            val evaluated: EngineResult<Any?> = if (prepared.expression.isEmpty()) {
                // getStringList leaves the prior value unchanged for an empty rule.
                EngineResult.Success(current)
            } else {
                when (prepared.mode) {
                    LegadoRuleMode.JS -> context.evaluateJavaScriptResult(prepared.expression, current)
                    LegadoRuleMode.WEB_JS -> when (
                        val result = context.evaluateWebJavaScript(prepared.expression, current)
                    ) {
                        is EngineResult.Failure -> result
                        is EngineResult.Success -> EngineResult.Success(
                            decodeWebJsStringListOrRaw(result.value),
                        )
                    }
                    // getStringList's Regex fallback returns the rule text literally.
                    LegadoRuleMode.REGEX -> EngineResult.Success(prepared.expression)
                    LegadoRuleMode.DEFAULT, LegadoRuleMode.XPATH, LegadoRuleMode.JSON -> {
                        val (outerCss, selectorRule) = splitOuterExplicitCss(prepared.expression)
                        when (val selected = evaluateCombined(
                            selectorRule,
                            allowLeadingColonRegex = false,
                            codeMode = prepared.mode == LegadoRuleMode.JSON,
                        ) { branch ->
                            evaluateSourceRuleScalarBranch(
                                document.copy(body = current?.toString().orEmpty()),
                                branch,
                                prepared.mode,
                                contentIsJson,
                                allowInnerCssPrefix = false,
                                forceCss = outerCss,
                            )
                        }) {
                            is EngineResult.Failure -> selected
                            is EngineResult.Success -> EngineResult.Success(selected.value)
                        }
                    }
                }
            }
            val value = when (evaluated) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> evaluated.value
            }
            // SourceRule replacement stringifies each list item independently.
            // Without a suffix, preserve native list/object values for later JS.
            current = if (value == null) {
                null
            } else if (prepared.replacement.replaceRegex?.isNotEmpty() == true) {
                if (value is List<*>) {
                    val replacedItems = ArrayList<String>(value.size)
                    for (item in value) {
                        when (val replaced = prepared.applyReplacement(listOf(item.toString()))) {
                            is EngineResult.Failure -> return replaced
                            is EngineResult.Success -> replacedItems += replaced.value.singleOrNull().orEmpty()
                        }
                    }
                    replacedItems
                } else {
                    when (val replaced = prepared.applyReplacement(listOf(value.toString()))) {
                        is EngineResult.Failure -> return replaced
                        is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
                    }
                }
            } else {
                value
            }
        }

        // Pinned getStringList returns null for a null pipeline result. A scalar
        // string is split by newline; non-list non-string values produce an empty
        // URL list. URL resolution is deliberately the final operation.
        val values: List<Any?> = when (val result = current) {
            null -> return EngineResult.Success(null)
            is String -> result.split("\n")
            is List<*> -> result
            else -> return EngineResult.Success(emptyList())
        }
        return EngineResult.Success(
            LegadoAnalyzeRuleUrl.resolveListResults(values, redirectUrl),
        )
    }

    /**
     * Execute the scalar/string SourceRule chain with the syntax preparer and
     * caller-supplied variable/JS host. Each segment consumes the prior segment's
     * result, matching AnalyzeRule.getString's sequential pipeline. In outer URL
     * mode, only Default selectors use getString0 (first result); nested rules
     * continue to use their own default non-URL getString behavior. The outer
     * result is HTML4-unescaped once, then URL fallback/resolution is applied.
     *
     * Collection-root getElements semantics remain a separate API: upstream does
     * not call makeUpRule or apply replacement suffixes in that path.
     */
    fun evaluateSourceRuleString(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
        isUrl: Boolean = false,
        baseUrl: String? = null,
        redirectUrl: URL? = null,
    ): EngineResult<String> {
        if (document.initialPayload != null) {
            return LegadoInitialPayloadEvaluator.evaluateScalar(
                document = document,
                sourceRule = sourceRule,
                context = context,
                contentIsJson = contentIsJson,
                isUrl = isUrl,
                baseUrl = baseUrl,
                redirectUrl = redirectUrl,
            )
        }
        val segments = context.sourceRuleParserSession.splitSourceRuleCacheString(
            sourceRule,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success("")

        val originalContent: Any? = document.initialPayload?.raw ?: document.body
        var current: Any? = originalContent
        for (segment in segments) {
            val prepared = when (val result = LegadoSourceRulePreparer.prepare(
                parsed = segment,
                content = current,
                context = context,
                putContent = originalContent,
                contentIsJson = contentIsJson,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Upstream still prepares the next segment (including @put and
            // makeUpRule) before checking a null intermediate result, but it skips
            // that segment's selector/script execution and replacement.
            if (current == null) continue

            // Pinned AnalyzeRule.getString skips mode dispatch for an empty
            // expanded rule when a replacement suffix is present, then applies
            // that suffix to the previous stage value. This applies to JS/WebJS
            // and Regex too, not only selector modes.
            val evaluated = if (
                prepared.expression.isBlank() &&
                prepared.replacement.replaceRegex?.isNotEmpty() == true
            ) {
                EngineResult.Success(current)
            } else when (prepared.mode) {
                LegadoRuleMode.JS -> context.evaluateJavaScriptResult(prepared.expression, current)
                LegadoRuleMode.WEB_JS -> context.evaluateWebJavaScript(prepared.expression, current)
                // AnalyzeRule.getString treats Regex mode as a literal rule value;
                // regex extraction belongs to getElements/getElement APIs.
                LegadoRuleMode.REGEX -> EngineResult.Success(prepared.expression)
                LegadoRuleMode.DEFAULT, LegadoRuleMode.XPATH, LegadoRuleMode.JSON -> {
                    if (prepared.expression.isBlank()) {
                        // A suffix-only segment mutates the previous pipeline value;
                        // upstream skips selector execution when replacement is present.
                        EngineResult.Success(
                            when {
                                prepared.replacement.replaceRegex?.isNotEmpty() == true ->
                                    current?.toString().orEmpty()
                                prepared.mode == LegadoRuleMode.JSON -> null
                                else -> ""
                            },
                        )
                    } else {
                        val stageDocument = document.copy(body = current?.toString().orEmpty())
                        when (prepared.mode) {
                            LegadoRuleMode.JSON -> when (
                                val selected = JsonPathRuleEvaluator.evaluateSourceRuleString(
                                    stageDocument,
                                    prepared.expression,
                                )
                            ) {
                                is EngineResult.Failure -> selected
                                is EngineResult.Success -> EngineResult.Success(selected.value as Any?)
                            }
                            LegadoRuleMode.XPATH -> when (
                                val selected = XPathRuleEvaluator.evaluateSourceRuleString(
                                    stageDocument,
                                    prepared.expression,
                                )
                            ) {
                                is EngineResult.Failure -> selected
                                is EngineResult.Success -> EngineResult.Success(selected.value as Any?)
                            }
                            else -> when (val selected = evaluateCombined(
                                prepared.expression,
                                allowLeadingColonRegex = false,
                            ) { branch ->
                                evaluateSourceRuleScalarBranch(
                                    stageDocument,
                                    branch,
                                    prepared.mode,
                                    contentIsJson,
                                )
                            }) {
                                is EngineResult.Failure -> selected
                                is EngineResult.Success -> EngineResult.Success(
                                    when {
                                        isUrl && prepared.mode == LegadoRuleMode.DEFAULT ->
                                            selected.value.firstOrNull().orEmpty()
                                        prepared.mode == LegadoRuleMode.DEFAULT && selected.value.isEmpty() ->
                                            null
                                        else -> selected.value.joinToString("\n")
                                    },
                                )
                            }
                        }
                    }
                }
            }
            val value = when (evaluated) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> evaluated.value
            }
            // AnalyzeRule retains a null JS result as null between segments and
            // skips replacement for it. For non-null objects, replacement consumes
            // toString(), while the unreplaced value remains native for next JS.
            current = if (value == null) {
                null
            } else if (prepared.replacement.replaceRegex?.isNotEmpty() == true) {
                when (val replaced = prepared.applyReplacement(listOf(value.toString()))) {
                    is EngineResult.Failure -> return replaced
                    is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
                }
            } else {
                value
            }
        }
        val finalText = current?.toString().orEmpty()
        return EngineResult.Success(
            if (isUrl) {
                LegadoAnalyzeRuleUrl.resolveStringResult(listOf(finalText), baseUrl, redirectUrl)
            } else {
                LegadoAnalyzeRuleUrl.unescapeHtml4(finalText)
            },
        )
    }


    /**
     * Pinned AnalyzeRule.getElement object pipeline. Each SourceRule segment
     * prepares against the previous native result, while @put always reads the
     * original source content. Selector modes keep their native result objects;
     * replacement is the explicit point where a result becomes a String.
     */
    fun evaluateSourceRuleElement(document: SourceDocument, sourceRule: String, context: LegadoSourceRuleContext, contentIsJson: Boolean = false): EngineResult<Any?> {
        val segments = context.sourceRuleParserSession.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success(null)
        val originalContent: Any? = document.initialPayload?.raw ?: document.body
        var current: Any? = originalContent
        for (segment in segments) {
            val prepared = when (val result = LegadoSourceRulePreparer.prepare(parsed = segment, content = current, context = context, putContent = originalContent, contentIsJson = contentIsJson)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Upstream runs @put/makeUpRule before null-checking each stage.
            if (current == null) continue
            val evaluated: EngineResult<Any?> = try {
                when (prepared.mode) {
                    LegadoRuleMode.JS -> context.evaluateJavaScriptResult(prepared.expression, current)
                    LegadoRuleMode.WEB_JS -> when (val result = context.evaluateWebJavaScript(prepared.expression, current)) {
                        is EngineResult.Failure -> result
                        is EngineResult.Success -> decodeWebJsElementResult(result.value)
                    }
                    LegadoRuleMode.REGEX -> LegadoRegexElementEvaluator.evaluateSourceRuleElementRow(current, prepared.expression)
                    LegadoRuleMode.DEFAULT, LegadoRuleMode.XPATH -> {
                        val directCss = prepared.expression.trim().startsWith("@CSS:", ignoreCase = true)
                        val expression = if (directCss) prepared.expression.trim().substringAfter(':').trim() else prepared.expression
                        var branchType: SelectorRuleType? = null
                        val combined = RuleCombinationEvaluator.evaluateNestedResult(expression) { branch ->
                            when (val resolved = resolveStaticSourceRuleLeaf(
                                branch,
                                prepared.mode,
                                contentIsJson,
                                allowInnerCssPrefix = false,
                                forceCss = directCss,
                            )) {
                                is EngineResult.Failure -> resolved
                                is EngineResult.Success -> {
                                    val type = resolved.value.type
                                    if (branchType != null && branchType != type) {
                                        EngineResult.Failure(
                                            EngineErrorCode.UNSUPPORTED_RULE,
                                            "AnalyzeRule getElement cannot combine different selector result types",
                                        )
                                    } else {
                                        branchType = type
                                        when (type) {
                                            SelectorRuleType.CSS -> when (val nodes = CssRuleEvaluator.evaluateElementNodesFromPayload(
                                                current,
                                                if (directCss || resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                                            )) {
                                                is EngineResult.Failure -> nodes
                                                is EngineResult.Success -> EngineResult.Success(nodes.value.map { it as Any })
                                            }
                                            SelectorRuleType.XPATH -> when (val nodes = XPathRuleEvaluator.evaluateNodesFromPayload(current, resolved.value.expression)) {
                                                is EngineResult.Failure -> nodes
                                                is EngineResult.Success -> EngineResult.Success(nodes.value.map { it as Any })
                                            }
                                            SelectorRuleType.JSON_PATH -> EngineResult.Failure(
                                                EngineErrorCode.UNSUPPORTED_RULE,
                                                "JSONPath getElement uses getObject and cannot be combined as selector nodes",
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        when (combined) {
                            is EngineResult.Failure -> combined
                            is EngineResult.Success -> when (branchType) {
                                SelectorRuleType.CSS -> EngineResult.Success(
                                    org.jsoup.select.Elements(combined.value.map { it as org.jsoup.nodes.Element }),
                                )
                                SelectorRuleType.XPATH -> EngineResult.Success(combined.value)
                                else -> EngineResult.Failure(
                                    EngineErrorCode.UNSUPPORTED_RULE,
                                    "Unsupported AnalyzeRule getElement selector result type",
                                )
                            }
                        }
                    }
                    LegadoRuleMode.JSON -> when (val resolved = resolveStaticSourceRuleLeaf(prepared.expression, prepared.mode, contentIsJson)) {
                        is EngineResult.Failure -> resolved
                        is EngineResult.Success -> if (resolved.value.type == SelectorRuleType.JSON_PATH) {
                            LegadoJsonPathResultAdapter.getObject(current, resolved.value.expression)
                        } else {
                            unsupportedSourceRule("JSON getElement requires a JSONPath rule")
                        }
                    }
                }
            } catch (cancelled: java.util.concurrent.CancellationException) {
                throw cancelled
            } catch (error: LegadoUpstreamNullCaptureException) {
                throw error
            } catch (error: Exception) {
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "AnalyzeRule getElement stage failed: ${error.message ?: error::class.java.simpleName}", error)
            }
            val value = when (evaluated) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> evaluated.value
            }
            current = if (!prepared.replacement.replaceRegex.isNullOrEmpty()) {
                when (val replaced = prepared.applyReplacement(listOf(value.toString()))) {
                    is EngineResult.Failure -> return replaced
                    is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
                }
            } else value
        }
        return EngineResult.Success(current)
    }

    private fun decodeWebJsElementResult(result: String): EngineResult<Any?> {
        // Upstream getElement uses GSON.fromJsonObject<Map<String, Any?>>(..).getOrNull():
        // malformed JSON and non-object roots both become a null intermediate value.
        val value: Any? = runCatching {
            val json = JsonParser.parseString(result)
            if (!json.isJsonObject) {
                null
            } else {
                Gson().fromJson<Any?>(json, Any::class.java) as? Map<*, *>
            }
        }.getOrNull()
        return EngineResult.Success(value)
    }
    private fun <T> EngineResult<T>.mapElementResult(): EngineResult<Any?> = when (this) {
        is EngineResult.Failure -> this
        is EngineResult.Success -> EngineResult.Success(value)
    }

    /**
     * Type-preserving XPath collection entry point for consumers that need
     * the original JsoupXpath node values (Element/String/Number/Boolean/Date).
     * This intentionally rejects mixed CSS/JSON/Regex branches instead of
     * coercing unlike selector result types into strings.
     */
    fun evaluateSourceRuleXPathNodes(
        document: SourceDocument,
        sourceRule: String,
        contentIsJson: Boolean = false,
        context: LegadoSourceRuleContext? = null,
    ): EngineResult<List<org.seimicrawler.xpath.JXNode>> {
        val segments = context?.sourceRuleParserSession?.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        ) ?: LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success(emptyList())
        if (segments.size != 1) {
            return unsupportedSourceRule("Multi-segment XPath collection requires the full AnalyzeRule object pipeline")
        }
        val root = segments.single()
        if (!isStaticSourceRule(root)) {
            return unsupportedSourceRule("Dynamic XPath collection requires the full AnalyzeRule object pipeline")
        }
        return RuleCombinationEvaluator.evaluateNestedResult(root.rule) { branch ->
            when (val resolved = resolveStaticSourceRuleLeaf(branch, root.mode, contentIsJson)) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> if (resolved.value.type == SelectorRuleType.XPATH) {
                    XPathRuleEvaluator.evaluateNodes(document, resolved.value.expression)
                } else {
                    unsupportedSourceRule("Type-preserving collection API accepts XPath branches only")
                }
            }
        }
    }

    /**
     * Evaluate one collection-root SourceRule into its native intermediate value.
     *
     * This is the typed stage boundary for the upcoming multi-segment object pipeline.
     * It intentionally applies @put only: getElements does not call makeUpRule, so
     * dynamic tokens and replacement suffix text remain literal mode input. JS/WebJS remain fail-closed until their
     * hosts can return raw typed values instead of JSON-encoded strings.
     */
    fun evaluateSourceRuleCollectionStage(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<LegadoCollectionStageValue> {
        val segments = context.sourceRuleParserSession.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Empty SourceRule has no collection stage value",
            )
        }
        if (segments.size != 1) {
            return unsupportedSourceRule("Typed collection stage currently accepts one SourceRule segment")
        }
        val root = segments.single()
        // getElements does not call makeUpRule; retain raw SourceRule.rule for the mode.
        when (val put = LegadoSourceRulePreparer.applyPutValues(root, document.body, context, contentIsJson)) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> Unit
        }

        if (root.mode == LegadoRuleMode.REGEX) {
            return when (val rows = LegadoRegexElementEvaluator.evaluateSourceRuleRows(document.body, root.rawRule)) {
                is EngineResult.Failure -> rows
                is EngineResult.Success -> EngineResult.Success(
                    LegadoCollectionStageValue.RegexCaptureRows(rows.value),
                )
            }
        }
        if (root.mode == LegadoRuleMode.JS || root.mode == LegadoRuleMode.WEB_JS) {
            return unsupportedSourceRule(
                "Typed JS/WebJS collection requires a host callback that returns raw values, not encoded strings",
            )
        }

        val split = try {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(root.rawRule)
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid typed collection SourceRule expression",
                error,
            )
        }
        if (split.operator != null) {
            return unsupportedSourceRule(
                "Typed collection combination requires compatible native stage values across branches",
            )
        }
        return when (val resolved = resolveStaticSourceRuleLeaf(root.rawRule, root.mode, contentIsJson)) {
            is EngineResult.Failure -> resolved
            is EngineResult.Success -> when (resolved.value.type) {
                SelectorRuleType.CSS -> when (val nodes = CssRuleEvaluator.evaluateElementNodes(
                    document,
                    if (resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                )) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.CssElements(org.jsoup.select.Elements(nodes.value)),
                    )
                }
                SelectorRuleType.XPATH -> when (val nodes = XPathRuleEvaluator.evaluateNodes(
                    document,
                    resolved.value.expression,
                )) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.XPathNodes(nodes.value),
                    )
                }
                SelectorRuleType.JSON_PATH -> when (val values = JsonPathRuleEvaluator.evaluateValues(
                    document,
                    resolved.value.expression,
                )) {
                    is EngineResult.Failure -> values
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.JsonValues(values.value),
                    )
                }
            }
        }
    }

    /** Evaluate collection-root SourceRule semantics branch-by-branch. */
    fun evaluateSourceRuleElements(
        document: SourceDocument,
        sourceRule: String,
        contentIsJson: Boolean = false,
    ): EngineResult<List<String>> {
        val segments = LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success(emptyList())
        if (segments.size != 1) {
            return unsupportedSourceRule("Multi-segment SourceRule requires the complete AnalyzeRule runtime")
        }
        val root = segments.single()
        if (!isStaticSourceRule(root)) {
            return unsupportedSourceRule("Dynamic variables, scripts and replacement suffixes require the full AnalyzeRule runtime")
        }
        val (outerCss, selectorRule) = splitOuterExplicitCss(root.rawRule)
        return evaluateCombined(
            selectorRule,
            allowLeadingColonRegex = false,
            codeMode = root.mode == LegadoRuleMode.JSON,
        ) { branch ->
            when (val resolved = resolveStaticSourceRuleLeaf(
                branch, root.mode, contentIsJson,
                allowInnerCssPrefix = false, forceCss = outerCss,
            )) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> when (resolved.value.type) {
                    SelectorRuleType.CSS ->
                        CssRuleEvaluator.evaluateElements(
                            document,
                            if (resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                        )
                    SelectorRuleType.XPATH ->
                        XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                    SelectorRuleType.JSON_PATH ->
                        JsonPathRuleEvaluator.evaluateSourceRuleElements(document, resolved.value.expression)
                }
            }
        }
    }

    /**
     * Collection-root SourceRule execution follows upstream getElements:
     * @put is applied, but makeUpRule is not called; @get/{{ }}, capture tokens,
     * and replacement suffix text remain literal input to the selected mode.
     */
    fun evaluateSourceRuleElements(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<String>> {
        val segments = context.sourceRuleParserSession.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (segments.isEmpty()) return EngineResult.Success(emptyList())
        if (segments.size != 1) {
            return unsupportedSourceRule("Multi-segment collection SourceRule requires the full AnalyzeRule object pipeline")
        }
        val root = segments.single()
        // getElements does not call makeUpRule; retain raw SourceRule.rule for the mode.
        when (val put = LegadoSourceRulePreparer.applyPutValues(root, document.body, context, contentIsJson)) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> Unit
        }
        return when (root.mode) {
            LegadoRuleMode.JS -> when (val result = context.evaluateJavaScript(root.rawRule, document.body)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> decodeScriptCollection(result.value, "JavaScript")
            }
            LegadoRuleMode.WEB_JS -> when (val result = context.evaluateWebJavaScript(root.rawRule, document.body)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> decodeScriptCollection(result.value, "WebJavaScript")
            }
            LegadoRuleMode.REGEX -> unsupportedSourceRule(
                "Regex getElements returns capture-group rows; the string collection adapter cannot flatten that shape",
            )
            LegadoRuleMode.DEFAULT, LegadoRuleMode.XPATH, LegadoRuleMode.JSON ->
                val (outerCss, selectorRule) = splitOuterExplicitCss(root.rawRule)
                evaluateCombined(
                    selectorRule,
                    allowLeadingColonRegex = false,
                    codeMode = root.mode == LegadoRuleMode.JSON,
                ) { branch ->
                    when (val resolved = resolveStaticSourceRuleLeaf(
                        branch, root.mode, contentIsJson,
                        allowInnerCssPrefix = false, forceCss = outerCss,
                    )) {
                        is EngineResult.Failure -> resolved
                        is EngineResult.Success -> when (resolved.value.type) {
                            SelectorRuleType.CSS -> CssRuleEvaluator.evaluateElements(
                                document,
                                if (resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                            )
                            SelectorRuleType.XPATH -> XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                            SelectorRuleType.JSON_PATH -> JsonPathRuleEvaluator.evaluateSourceRuleElements(document, resolved.value.expression)
                        }
                    }
                }
        }
    }

    /**
     * Preserve AnalyzeByRegex.getElements' nested capture-row shape instead of
     * flattening group 0 and capture groups into a misleading string list.
     */
    fun evaluateSourceRuleRegexRows(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<List<String>>> {
        val segments = context.sourceRuleParserSession.splitSourceRule(
            sourceRule,
            allInOne = true,
        )
        if (segments.isEmpty()) return EngineResult.Success(emptyList())
        if (segments.size != 1) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Regex collection SourceRule must be a single all-in-one segment",
            )
        }
        val root = segments.single()
        if (root.mode != LegadoRuleMode.REGEX) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Regex capture rows require an all-in-one leading-colon SourceRule",
            )
        }
        when (val put = LegadoSourceRulePreparer.applyPutValues(root, document.body, context, contentIsJson)) {
            is EngineResult.Failure -> return put
            is EngineResult.Success -> Unit
        }
        return LegadoRegexElementEvaluator.evaluateSourceRuleRows(document.body, root.rawRule)
    }

    /**
     * Upstream getStringList treats a WebJS JSON string array as a list, but
     * falls back to the original string when Gson cannot decode it as List<String>.
     */
    private fun decodeWebJsStringListOrRaw(value: String): Any {
        val array = try {
            JsonParser.parseString(value).takeIf { it.isJsonArray }?.asJsonArray
        } catch (_: Exception) {
            null
        } ?: return value
        return try {
            array.map { item ->
                when {
                    item.isJsonNull -> null
                    item.isJsonPrimitive -> item.asString
                    else -> throw IllegalArgumentException("WebJS list item is not a string primitive")
                }
            }
        } catch (_: Exception) {
            value
        }
    }

    private fun decodeScriptCollection(value: String, runtimeName: String): EngineResult<List<String>> {
        val array = try {
            JsonParser.parseString(value).takeIf { it.isJsonArray }?.asJsonArray
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "$runtimeName collection result is not valid JSON",
                error,
            )
        } ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "$runtimeName collection result must be a JSON array in the bounded string adapter",
        )
        return EngineResult.Success(
            array.mapNotNull { item ->
                when {
                    item.isJsonNull -> null
                    item.isJsonPrimitive -> item.asString
                    else -> item.toString()
                }
            },
        )
    }

    private fun isStaticSourceRule(rule: ParsedLegadoSourceRule): Boolean =
        rule.putValues.isEmpty() &&
            rule.parts.all { it.kind == LegadoRulePartKind.LITERAL } &&
            rule.replaceRegex.isEmpty() &&
            rule.replacement.isEmpty() &&
            !rule.hasReplacementSuffix &&
            rule.replacementTail.isEmpty() &&
            !rule.replaceFirst &&
            rule.mode !in setOf(LegadoRuleMode.JS, LegadoRuleMode.REGEX, LegadoRuleMode.WEB_JS)

    private fun splitOuterExplicitCss(expression: String): Pair<Boolean, String> {
        val rule = expression.trim()
        return if (rule.startsWith("@CSS:", ignoreCase = true)) {
            true to rule.substring(5).trim()
        } else {
            false to rule
        }
    }

    private fun resolveStaticSourceRuleLeaf(
        expression: String,
        inheritedMode: LegadoRuleMode,
        contentIsJson: Boolean,
        allowInnerCssPrefix: Boolean = true,
        forceCss: Boolean = false,
    ): EngineResult<ResolvedLegadoRuleExpression> {
        val parsed = LegadoSourceRuleParser.parseSingle(
            expression,
            initialMode = inheritedMode,
            contentIsJson = contentIsJson,
        )
        if (!isStaticSourceRule(parsed)) {
            return unsupportedSourceRule("Dynamic or executable SourceRule branch is not supported")
        }
        val rule = expression.trim()
        if (rule.isEmpty()) return unsupportedSourceRule("Legado SourceRule selector is blank")
        if (forceCss) {
            return EngineResult.Success(
                ResolvedLegadoRuleExpression(SelectorRuleType.CSS, rule, directCss = true),
            )
        }
        // The pinned JSoup scalar and collection branch paths trim a leading
        // '@' before selector evaluation; they do not construct a new SourceRule
        // for an inner @CSS token. Only the outer SourceRule consumes @CSS.
        if (!allowInnerCssPrefix && rule.startsWith("@CSS:", ignoreCase = true)) {
            return EngineResult.Success(
                ResolvedLegadoRuleExpression(SelectorRuleType.CSS, rule.drop(1), directCss = false),
            )
        }
        return when (inheritedMode) {
            LegadoRuleMode.XPATH ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.XPATH, rule))
            LegadoRuleMode.JSON ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.JSON_PATH, rule))
            LegadoRuleMode.DEFAULT -> when (val resolved = resolve(rule)) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> if (resolved.value.type == SelectorRuleType.CSS) {
                    resolved
                } else {
                    // Default AnalyzeByJSoup mode never changes to XPath/JSONPath
                    // merely because an inner combination branch starts with / or $.
                    EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, rule))
                }
            }
            LegadoRuleMode.JS, LegadoRuleMode.REGEX, LegadoRuleMode.WEB_JS ->
                unsupportedSourceRule("Legado ${inheritedMode.name} SourceRule requires its dedicated runtime")
        }
    }

    /**
     * SourceRule extraction returns raw href/src attributes. Absolute URL
     * resolution belongs to AnalyzeRule.getString(isUrl = true)/AnalyzeUrl,
     * not the JSoup selector itself.
     */
    private fun evaluateSourceRuleScalarBranch(
        document: SourceDocument,
        branch: String,
        inheritedMode: LegadoRuleMode,
        contentIsJson: Boolean,
        allowInnerCssPrefix: Boolean = false,
        forceCss: Boolean = false,
    ): EngineResult<List<String>> =
        when (val resolved = resolveStaticSourceRuleLeaf(
            branch, inheritedMode, contentIsJson,
            allowInnerCssPrefix = allowInnerCssPrefix, forceCss = forceCss,
        )) {
            is EngineResult.Failure -> resolved
            is EngineResult.Success -> when (resolved.value.type) {
                SelectorRuleType.CSS -> CssRuleEvaluator.evaluate(
                    document,
                    if (resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                    resolveUrls = false,
                    sourceRuleSemantics = true,
                )
                SelectorRuleType.XPATH ->
                    SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
                SelectorRuleType.JSON_PATH ->
                    JsonPathRuleEvaluator.evaluateSourceRule(document, resolved.value.expression)
            }
        }

    private fun unsupportedSourceRule(message: String): EngineResult.Failure =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, message)

    /**
     * Execute the complete collection-root SourceRule stage sequence while
     * preserving native CSS/XPath/JSON/Regex/JS/WebJS values between stages.
     * Script stages require raw-value host callbacks on LegadoSourceRuleContext.
     */
    fun evaluateSourceRuleCollectionPipeline(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<Any>> = LegadoCollectionPipelineEvaluator.evaluate(
        document = document,
        sourceRule = sourceRule,
        context = context,
        contentIsJson = contentIsJson,
    )

    /** Collection-root rules support CSS/XPath/JSONPath and bounded regex branches. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val rule = parsed.expression.trim()
        val allowUnprefixedRegexFallback = rule.contains("@regex:", ignoreCase = true) || rule.startsWith(":")
        val evaluated = evaluateCollectionBranches(document, rule, allowUnprefixedRegexFallback)
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    private fun evaluateCollectionBranches(
        document: SourceDocument,
        expression: String,
        allowUnprefixedRegexFallback: Boolean,
    ): EngineResult<List<String>> {
        val normalized = expression.trim()
        if (normalized.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Legado collection rule is blank",
            )
        }
        return try {
            RuleCombinationEvaluator.evaluateNestedResult(
                expression = normalized,
                allowLeadingColonRegex = true,
            ) { rawLeaf ->
                val leaf = rawLeaf.trim()
                when {
                    leaf.startsWith("@regex:", ignoreCase = true) ->
                        LegadoRegexElementEvaluator.evaluate(document.body, leaf.substringAfter(':'))
                    leaf.startsWith(":") ->
                        LegadoRegexElementEvaluator.evaluate(document.body, leaf.substring(1))
                    else -> {
                        val selectorResult = when (val resolved = resolve(leaf)) {
                            is EngineResult.Failure -> resolved
                            is EngineResult.Success -> when (resolved.value.type) {
                                SelectorRuleType.CSS -> CssRuleEvaluator.evaluateElements(document, resolved.value.expression)
                                SelectorRuleType.XPATH -> XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                                SelectorRuleType.JSON_PATH -> JsonPathRuleEvaluator.evaluateSourceRuleElements(document, resolved.value.expression)
                            }
                        }
                        // In a mixed rule whose root explicitly opts into regex,
                        // later unprefixed branches may be legacy regex fragments.
                        // Preserve the selector-first fallback at the leaf boundary.
                        if (allowUnprefixedRegexFallback && selectorResult is EngineResult.Failure) {
                            val regexResult = LegadoRegexElementEvaluator.evaluate(document.body, leaf)
                            if (regexResult is EngineResult.Success) regexResult else selectorResult
                        } else {
                            selectorResult
                        }
                    }
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado collection rule",
                error,
            )
        }
    }

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val evaluated = evaluateCombined(parsed.expression) { branch ->
            val scalarRule = branch.trim()
            if (scalarRule.startsWith("@regex:", ignoreCase = true) || scalarRule.startsWith(":")) {
                LegadoRegexElementEvaluator.evaluateScalar(
                    document.body,
                    if (scalarRule.startsWith("@regex:", ignoreCase = true)) {
                        scalarRule.substringAfter(':')
                    } else {
                        scalarRule.substring(1)
                    },
                )
            } else {
                when (val resolved = resolve(branch)) {
                    is EngineResult.Failure -> resolved
                    is EngineResult.Success ->
                        SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
                }
            }
        }
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    /**
     * Evaluate combined selectors through the same dispatcher used by search,
     * detail, TOC and content parsing. The first non-empty || branch wins;
     * && concatenates results and %% interleaves rows.
     */
    private fun evaluateCombined(
        expression: String,
        allowLeadingColonRegex: Boolean = true,
        codeMode: Boolean = false,
        evaluateBranch: (String) -> EngineResult<List<String>>,
    ): EngineResult<List<String>> = try {
        RuleCombinationEvaluator.evaluateNestedResult(
            expression = expression,
            allowLeadingColonRegex = allowLeadingColonRegex,
            codeMode = codeMode,
            evaluateRule = evaluateBranch,
        )
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Invalid combined Legado rule expression",
            error,
        )
    }

    fun firstScalarValue(expression: String, values: List<String>): String? {
        if (values.isEmpty()) return null
        val normalized = expression.trim()
        return if (normalized.startsWith("@regex:", ignoreCase = true) || normalized.startsWith(":")) {
            values.getOrNull(1) ?: values.firstOrNull()
        } else {
            values.firstOrNull()
        }
    }

    fun resolve(expression: String): EngineResult<ResolvedLegadoRuleExpression> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado rule expression is blank")
        }
        // In upstream AnalyzeRule, a leading "@@" forces the default
        // JSoup/CSS mode and is removed before selector evaluation.
        if (raw.startsWith("@@")) {
            val body = raw.substring(2).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado forced-CSS expression is blank",
                )
            }
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, body))
        }
        val prefixes = listOf(
            "@css:" to SelectorRuleType.CSS,
            "@xpath:" to SelectorRuleType.XPATH,
            "@jsonpath:" to SelectorRuleType.JSON_PATH,
            "@json:" to SelectorRuleType.JSON_PATH,
        )
        val prefix = prefixes.firstOrNull { raw.startsWith(it.first, ignoreCase = true) }
        if (prefix != null) {
            val body = raw.substring(prefix.first.length).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado ${prefix.second.name.lowercase()} expression is blank",
                )
            }
            return EngineResult.Success(
                ResolvedLegadoRuleExpression(
                    type = prefix.second,
                    expression = body,
                    directCss = prefix.second == SelectorRuleType.CSS && prefix.first.equals("@css:", ignoreCase = true),
                ),
            )
        }
        if (raw.startsWith("@regex:", ignoreCase = true) || raw.startsWith("@js:", ignoreCase = true)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Regex and JavaScript rule expressions require their dedicated Legado runtime",
            )
        }
        // A leading @ followed only by an attribute suffix addresses the
        // current record element itself (for example @data-volume or
        // @attr(data-update)). Preserve it for CssRuleEvaluator's root-element
        // extraction path; treating it as the legacy selector marker would
        // turn the attribute name into a descendant CSS selector.
        val rootAttributeSuffix = raw.removePrefix("@").let { suffix ->
            suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) ||
                (suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")"))
        }
        if (raw.startsWith("@") && rootAttributeSuffix) {
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, raw))
        }

        // Legado's default JSoup mode uses a single leading '@' to mark a
        // selector rule (for example @.w_txt li.4@textNodes). Strip that
        // marker here, before the expression is dispatched to any evaluator;
        // it is not a Rhino/JavaScript expression.
        val legacyCss = raw.startsWith("@") && !raw.startsWith("@@")
        val normalized = if (legacyCss) raw.substring(1).trim() else raw
        if (normalized.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado CSS selector is blank")
        }
        val inferred = when {
            normalized.startsWith("$") -> SelectorRuleType.JSON_PATH
            normalized.startsWith("/") || normalized.startsWith("(") && normalized.contains("/") ->
                SelectorRuleType.XPATH
            else -> SelectorRuleType.CSS
        }
        return EngineResult.Success(ResolvedLegadoRuleExpression(inferred, normalized))
    }
}
 into XPath/JSONPath (and can mix node types).
        val rule = expression.trim()
        if (rule.isEmpty()) return unsupportedSourceRule("Legado SourceRule selector is blank")
        return when (inheritedMode) {
            LegadoRuleMode.XPATH ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.XPATH, rule))
            LegadoRuleMode.JSON ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.JSON_PATH, rule))
            LegadoRuleMode.DEFAULT -> when (val resolved = resolve(rule)) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> if (resolved.value.type == SelectorRuleType.CSS) {
                    resolved
                } else {
                    // Default AnalyzeByJSoup mode never changes to XPath/JSONPath
                    // merely because an inner combination branch starts with / or $.
                    EngineResult.Success(
                        ResolvedLegadoRuleExpression(SelectorRuleType.CSS, rule),
                    )
                }
            }
            LegadoRuleMode.JS, LegadoRuleMode.REGEX, LegadoRuleMode.WEB_JS ->
                unsupportedSourceRule("Legado ${inheritedMode.name} SourceRule requires its dedicated runtime")
        }
    }

    /**
     * SourceRule extraction returns raw href/src attributes. Absolute URL
     * resolution belongs to AnalyzeRule.getString(isUrl = true)/AnalyzeUrl,
     * not the JSoup selector itself.
     */
    private fun evaluateSourceRuleScalarBranch(
        document: SourceDocument,
        branch: String,
        inheritedMode: LegadoRuleMode,
        contentIsJson: Boolean,
    ): EngineResult<List<String>> =
        when (val resolved = resolveStaticSourceRuleLeaf(branch, inheritedMode, contentIsJson)) {
            is EngineResult.Failure -> resolved
            is EngineResult.Success -> when (resolved.value.type) {
                SelectorRuleType.CSS -> CssRuleEvaluator.evaluate(
                    document,
                    if (resolved.value.directCss) "@CSS: ${resolved.value.expression}" else resolved.value.expression,
                    resolveUrls = false,
                    sourceRuleSemantics = true,
                )
                SelectorRuleType.XPATH, SelectorRuleType.JSON_PATH ->
                    SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
            }
        }

    private fun unsupportedSourceRule(message: String): EngineResult.Failure =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, message)

    /**
     * Execute the complete collection-root SourceRule stage sequence while
     * preserving native CSS/XPath/JSON/Regex/JS/WebJS values between stages.
     * Script stages require raw-value host callbacks on LegadoSourceRuleContext.
     */
    fun evaluateSourceRuleCollectionPipeline(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<Any>> = LegadoCollectionPipelineEvaluator.evaluate(
        document = document,
        sourceRule = sourceRule,
        context = context,
        contentIsJson = contentIsJson,
    )

    /** Collection-root rules support CSS/XPath/JSONPath and bounded regex branches. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val rule = parsed.expression.trim()
        val allowUnprefixedRegexFallback = rule.contains("@regex:", ignoreCase = true) || rule.startsWith(":")
        val evaluated = evaluateCollectionBranches(document, rule, allowUnprefixedRegexFallback)
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    private fun evaluateCollectionBranches(
        document: SourceDocument,
        expression: String,
        allowUnprefixedRegexFallback: Boolean,
    ): EngineResult<List<String>> {
        val normalized = expression.trim()
        if (normalized.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Legado collection rule is blank",
            )
        }
        return try {
            RuleCombinationEvaluator.evaluateNestedResult(
                expression = normalized,
                allowLeadingColonRegex = true,
            ) { rawLeaf ->
                val leaf = rawLeaf.trim()
                when {
                    leaf.startsWith("@regex:", ignoreCase = true) ->
                        LegadoRegexElementEvaluator.evaluate(document.body, leaf.substringAfter(':'))
                    leaf.startsWith(":") ->
                        LegadoRegexElementEvaluator.evaluate(document.body, leaf.substring(1))
                    else -> {
                        val selectorResult = when (val resolved = resolve(leaf)) {
                            is EngineResult.Failure -> resolved
                            is EngineResult.Success -> when (resolved.value.type) {
                                SelectorRuleType.CSS -> CssRuleEvaluator.evaluateElements(document, resolved.value.expression)
                                SelectorRuleType.XPATH -> XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                                SelectorRuleType.JSON_PATH -> JsonPathRuleEvaluator.evaluateSourceRuleElements(document, resolved.value.expression)
                            }
                        }
                        // In a mixed rule whose root explicitly opts into regex,
                        // later unprefixed branches may be legacy regex fragments.
                        // Preserve the selector-first fallback at the leaf boundary.
                        if (allowUnprefixedRegexFallback && selectorResult is EngineResult.Failure) {
                            val regexResult = LegadoRegexElementEvaluator.evaluate(document.body, leaf)
                            if (regexResult is EngineResult.Success) regexResult else selectorResult
                        } else {
                            selectorResult
                        }
                    }
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado collection rule",
                error,
            )
        }
    }

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val evaluated = evaluateCombined(parsed.expression) { branch ->
            val scalarRule = branch.trim()
            if (scalarRule.startsWith("@regex:", ignoreCase = true) || scalarRule.startsWith(":")) {
                LegadoRegexElementEvaluator.evaluateScalar(
                    document.body,
                    if (scalarRule.startsWith("@regex:", ignoreCase = true)) {
                        scalarRule.substringAfter(':')
                    } else {
                        scalarRule.substring(1)
                    },
                )
            } else {
                when (val resolved = resolve(branch)) {
                    is EngineResult.Failure -> resolved
                    is EngineResult.Success ->
                        SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
                }
            }
        }
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    /**
     * Evaluate combined selectors through the same dispatcher used by search,
     * detail, TOC and content parsing. The first non-empty || branch wins;
     * && concatenates results and %% interleaves rows.
     */
    private fun evaluateCombined(
        expression: String,
        allowLeadingColonRegex: Boolean = true,
        evaluateBranch: (String) -> EngineResult<List<String>>,
    ): EngineResult<List<String>> = try {
        RuleCombinationEvaluator.evaluateNestedResult(
            expression = expression,
            allowLeadingColonRegex = allowLeadingColonRegex,
            evaluateRule = evaluateBranch,
        )
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Invalid combined Legado rule expression",
            error,
        )
    }

    fun firstScalarValue(expression: String, values: List<String>): String? {
        if (values.isEmpty()) return null
        val normalized = expression.trim()
        return if (normalized.startsWith("@regex:", ignoreCase = true) || normalized.startsWith(":")) {
            values.getOrNull(1) ?: values.firstOrNull()
        } else {
            values.firstOrNull()
        }
    }

    fun resolve(expression: String): EngineResult<ResolvedLegadoRuleExpression> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado rule expression is blank")
        }
        // In upstream AnalyzeRule, a leading "@@" forces the default
        // JSoup/CSS mode and is removed before selector evaluation.
        if (raw.startsWith("@@")) {
            val body = raw.substring(2).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado forced-CSS expression is blank",
                )
            }
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, body))
        }
        val prefixes = listOf(
            "@css:" to SelectorRuleType.CSS,
            "@xpath:" to SelectorRuleType.XPATH,
            "@jsonpath:" to SelectorRuleType.JSON_PATH,
            "@json:" to SelectorRuleType.JSON_PATH,
        )
        val prefix = prefixes.firstOrNull { raw.startsWith(it.first, ignoreCase = true) }
        if (prefix != null) {
            val body = raw.substring(prefix.first.length).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado ${prefix.second.name.lowercase()} expression is blank",
                )
            }
            return EngineResult.Success(
                ResolvedLegadoRuleExpression(
                    type = prefix.second,
                    expression = body,
                    directCss = prefix.second == SelectorRuleType.CSS && prefix.first.equals("@css:", ignoreCase = true),
                ),
            )
        }
        if (raw.startsWith("@regex:", ignoreCase = true) || raw.startsWith("@js:", ignoreCase = true)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Regex and JavaScript rule expressions require their dedicated Legado runtime",
            )
        }
        // A leading @ followed only by an attribute suffix addresses the
        // current record element itself (for example @data-volume or
        // @attr(data-update)). Preserve it for CssRuleEvaluator's root-element
        // extraction path; treating it as the legacy selector marker would
        // turn the attribute name into a descendant CSS selector.
        val rootAttributeSuffix = raw.removePrefix("@").let { suffix ->
            suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) ||
                (suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")"))
        }
        if (raw.startsWith("@") && rootAttributeSuffix) {
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, raw))
        }

        // Legado's default JSoup mode uses a single leading '@' to mark a
        // selector rule (for example @.w_txt li.4@textNodes). Strip that
        // marker here, before the expression is dispatched to any evaluator;
        // it is not a Rhino/JavaScript expression.
        val legacyCss = raw.startsWith("@") && !raw.startsWith("@@")
        val normalized = if (legacyCss) raw.substring(1).trim() else raw
        if (normalized.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado CSS selector is blank")
        }
        val inferred = when {
            normalized.startsWith("$") -> SelectorRuleType.JSON_PATH
            normalized.startsWith("/") || normalized.startsWith("(") && normalized.contains("/") ->
                SelectorRuleType.XPATH
            else -> SelectorRuleType.CSS
        }
        return EngineResult.Success(ResolvedLegadoRuleExpression(inferred, normalized))
    }
}
