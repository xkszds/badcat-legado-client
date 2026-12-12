package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.jsoup.parser.Tag
import org.jsoup.parser.TagSet
import org.seimicrawler.xpath.JXDocument
import org.seimicrawler.xpath.JXNode

/**
 * XPath extraction through the JsoupXpath version pinned by Legado.
 * Upstream's node-type conversion and full AnalyzeRule chaining are not
 * reproduced here; this adapter returns each selected node's string form.
 */
object XPathRuleEvaluator {

    /**
     * Match the pinned AnalyzeByXPath string-input parser:
     * XML declarations select Jsoup's XML parser; HTML uses Legado's
     * SourceHtmlParser tag set; table fragments receive their missing
     * table/tr wrappers before parsing.
     */
    private fun parseSourceDocument(document: SourceDocument): JXDocument =
        parseSourceHtml(document.body)

    private fun parseSourceHtml(sourceText: String): JXDocument {
        var source = sourceText
        if (source.endsWith("</td>")) {
            source = "<tr>$source</tr>"
        }
        if (source.endsWith("</tr>") || source.endsWith("</tbody>")) {
            source = "<table>$source</table>"
        }
        if (source.trimStart().startsWith("<?xml", ignoreCase = true)) {
            return JXDocument.create(Jsoup.parse(source, Parser.xmlParser()))
        }
        val tags = TagSet.Html().onNewTag { tag ->
            if (tag.namespace() == Parser.NamespaceHtml) tag.set(Tag.SelfClose)
        }
        return JXDocument.create(Jsoup.parse(source, Parser.htmlParser().tagSet(tags)))
    }

    /** Build the same native context shapes accepted by pinned AnalyzeByXPath. */
    private fun parsePayloadContext(payload: Any): Any = when (payload) {
        is JXNode -> if (payload.isElement) payload else parseSourceHtml(payload.toString())
        is org.jsoup.nodes.Document -> JXDocument.create(payload)
        is org.jsoup.nodes.Element -> JXDocument.create(org.jsoup.select.Elements(payload))
        is org.jsoup.select.Elements -> JXDocument.create(payload)
        else -> parseSourceHtml(payload.toString())
    }

    private fun selectNodes(context: Any, expression: String): List<JXNode> = when (context) {
        is JXNode -> context.sel(expression).orEmpty()
        is JXDocument -> context.selN(expression).orEmpty()
        else -> emptyList()
    }

    /**
     * Return the original JsoupXpath nodes for collection consumers.
     *
     * JXNode deliberately remains intact: its value may be an Element,
     * String, Number, Boolean, or Date. Consumers that need display text
     * should call asString(); consumers that need the original typed value
     * should use value()/the corresponding typed accessors.
     */
    fun evaluateNodes(document: SourceDocument, expression: String): EngineResult<List<JXNode>> =
        evaluateNodesFromPayload(document.body, expression)

    /**
     * Consume the previous stage's native value using AnalyzeByXPath's input
     * matrix: JXNode (Element nodes remain native), Document, Element, Elements,
     * or toString()-parsed fallback for every other object.
     */
    fun evaluateNodesFromPayload(payload: Any?, expression: String): EngineResult<List<JXNode>> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath collection rule is blank")
        }
        return try {
            val context = parsePayloadContext(payload ?: "null")
            RuleCombinationEvaluator.evaluateNestedResult(raw) { branch ->
                // AnalyzeRule selects XPath mode once on the outer SourceRule.
                // Inner &&/||/%% branches are raw XPath expressions, not new
                // SourceRule declarations, so an inner @XPath: prefix is literal.
                val rule = branch.trim()
                if (rule.isEmpty()) {
                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath collection rule is blank")
                } else {
                    try {
                        EngineResult.Success(selectNodes(context, rule))
                    } catch (error: Exception) {
                        EngineResult.Failure(
                            EngineErrorCode.PARSE,
                            "XPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}",
                            error,
                        )
                    }
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "XPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /**
     * Mirror pinned AnalyzeByXPath.getString: scalar XPath splits only && and ||.
     * %% remains part of the single XPath expression; it is reserved for
     * getStringList/getElements. Empty selections become an empty string.
     */
    fun evaluateSourceRuleString(
        document: SourceDocument,
        expression: String,
    ): EngineResult<String?> = try {
        val context = parseSourceDocument(document)
        EngineResult.Success(evaluateScalarGetString(context, expression))
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.PARSE,
            "XPath scalar string evaluation failed: ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    private fun evaluateScalarGetString(context: Any, expression: String): String {
        val split = splitScalarGetStringExpression(expression)
        if (split.operator == null) {
            return selectNodes(context, expression).joinToString("\n") { it.asString() }
        }
        val values = ArrayList<String>()
        for (branch in split.rules) {
            val value = evaluateScalarGetString(context, branch)
            if (value.isNotEmpty()) {
                values += value
                if (split.operator == "||") break
            }
        }
        return values.joinToString("\n")
    }

    /** AnalyzeByXPath.getString intentionally excludes the getStringList %% operator. */
    private fun splitScalarGetStringExpression(expression: String): RuleExpressionParts {
        val andParts = RuleExpressionTokenizer.splitTopLevel(expression, "&&")
        val orParts = RuleExpressionTokenizer.splitTopLevel(expression, "||")
        val andIndex = andParts.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        val orIndex = orParts.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        return when {
            andIndex == Int.MAX_VALUE && orIndex == Int.MAX_VALUE ->
                RuleExpressionParts(null, listOf(expression.trim()))
            andIndex <= orIndex -> RuleExpressionParts("&&", andParts)
            else -> RuleExpressionParts("||", orParts)
        }
    }

    /**
     * Compatibility adapter for existing string-only callers. It preserves
     * the historical Element outer-HTML and scalar asString() output while
     * exposing evaluateNodes() for type-preserving collection consumers.
     */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> =
        when (val nodes = evaluateNodes(document, expression)) {
            is EngineResult.Failure -> nodes
            is EngineResult.Success -> EngineResult.Success(nodes.value.map { node ->
                if (node.isElement) node.asElement().outerHtml() else node.asString()
            })
        }



    /**
     * AnalyzeByXPath.getString splits only && and ||; %% is reserved for
     * getStringList/getElements. A single no-result XPath remains null, while a
     * combined expression with no non-empty branch returns an empty string.
     */
    fun evaluateSourceRuleString(document: SourceDocument, expression: String): EngineResult<String?> {
        val rule = expression.trim()
        if (rule.isEmpty()) return EngineResult.Success(null)
        val split = splitSourceRuleGetString(rule)
        if (split.operator == null) {
            return try {
                val selected = parseSourceDocument(document).selN(rule)
                if (selected == null) {
                    EngineResult.Success(null)
                } else {
                    EngineResult.Success(selected.joinToString("\n") { it.asString() })
                }
            } catch (error: Exception) {
                EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "XPath scalar evaluation failed: ${error.message ?: error::class.java.simpleName}",
                    error,
                )
            }
        }
        val values = ArrayList<String>()
        for (branch in split.rules) {
            when (val result = evaluateSourceRuleString(document, branch)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> if (!result.value.isNullOrEmpty()) {
                    values += result.value
                    if (split.operator == "||") break
                }
            }
        }
        return EngineResult.Success(values.joinToString("\n"))
    }

    private fun splitSourceRuleGetString(expression: String): RuleExpressionParts {
        val andParts = runCatching {
            RuleExpressionTokenizer.splitTopLevel(expression, "&&")
        }.getOrNull()
        val orParts = runCatching {
            RuleExpressionTokenizer.splitTopLevel(expression, "||")
        }.getOrNull()
        val andIndex = andParts?.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        val orIndex = orParts?.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        return when {
            andIndex == Int.MAX_VALUE && orIndex == Int.MAX_VALUE ->
                RuleExpressionParts(null, listOf(expression.trim()))
            andIndex <= orIndex -> RuleExpressionParts("&&", requireNotNull(andParts))
            else -> RuleExpressionParts("||", requireNotNull(orParts))
        }
    }

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath rule is blank")
        }

        return try {
            val context = parseSourceDocument(document)
            val values = RuleCombinationEvaluator.evaluateNested(rule) { part ->
                context.selN(part).orEmpty().map { it.asString() }
            }
            EngineResult.Success(values)
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "XPath evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }
}
