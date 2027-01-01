package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.jsoup.parser.Tag
import org.jsoup.parser.TagSet
import org.seimicrawler.xpath.JXDocument
import org.seimicrawler.xpath.JXNode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.CoroutineContext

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
        if (source.trim().startsWith("<?xml", ignoreCase = true)) {
            runCatching { Jsoup.parse(source, Parser.xmlParser()) }
                .getOrNull()
                ?.let { return JXDocument.create(it) }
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
    fun evaluateNodes(
        document: SourceDocument,
        expression: String,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<JXNode>> =
        evaluateNodesFromPayload(document.body, expression, coroutineContext)

    /**
     * Consume the previous stage's native value using AnalyzeByXPath's input
     * matrix: JXNode (Element nodes remain native), Document, Element, Elements,
     * or toString()-parsed fallback for every other object.
     */
    fun evaluateNodesFromPayload(
        payload: Any?,
        expression: String,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<JXNode>> {
        coroutineContext?.ensureActive()
        val raw = expression
        if (raw.isEmpty()) return EngineResult.Success(emptyList())
        return try {
            val context = parsePayloadContext(payload ?: "null")
            coroutineContext?.ensureActive()
            val result = RuleCombinationEvaluator.evaluateNestedResult(raw, failOnOrBranchError = true) { branch ->
                coroutineContext?.ensureActive()
                val rule = branch
                if (rule.isEmpty()) {
                    EngineResult.Success(emptyList())
                } else {
                    try {
                        val nodes = selectNodes(context, rule)
                        coroutineContext?.ensureActive()
                        EngineResult.Success(nodes)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        EngineResult.Failure(
                            EngineErrorCode.PARSE,
                            "XPath collection evaluation failed for '${rule.take(160).replace('\n', ' ')}': ${error.message ?: error::class.java.simpleName}",
                            error,
                        )
                    }
                }
            }
            coroutineContext?.ensureActive()
            result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "XPath collection evaluation failed for '${raw.take(160).replace('\n', ' ')}': ${error.message ?: error::class.java.simpleName}",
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
    ): EngineResult<String?> = evaluateSourceRuleStringFromPayload(document.body, expression)

    /** Preserve AnalyzeByXPath.parse(Any) input dispatch across scalar SourceRule stages. */
    fun evaluateSourceRuleStringFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<String?> = if (expression.isEmpty()) {
        EngineResult.Success(null)
    } else try {
        val context = parsePayloadContext(payload ?: "null")
        EngineResult.Success(evaluateScalarGetString(context, expression))
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.PARSE,
            "XPath scalar string evaluation failed for '${expression.take(160).replace('\n', ' ')}': ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    /** AnalyzeByXPath.getStringList returns each selected node's asString() value. */
    fun evaluateSourceRuleListFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<List<String>> =
        when (val nodes = evaluateNodesFromPayload(payload, expression)) {
            is EngineResult.Failure -> nodes
            is EngineResult.Success -> EngineResult.Success(nodes.value.map { it.asString() })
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
    private fun splitScalarGetStringExpression(expression: String): RuleExpressionParts =
        RuleExpressionTokenizer.splitByFirstTopLevelOperator(
            expression,
            delimiters = listOf("&&", "||"),
        )

    /**
     * Compatibility adapter for existing string-only callers. It preserves
     * the historical Element outer-HTML and scalar asString() output while
     * exposing evaluateNodes() for type-preserving collection consumers.
     */
    fun evaluateElements(
        document: SourceDocument,
        expression: String,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<String>> =
        when (val nodes = evaluateNodes(document, expression, coroutineContext)) {
            is EngineResult.Failure -> nodes
            is EngineResult.Success -> EngineResult.Success(nodes.value.map { node ->
                if (node.isElement) node.asElement().outerHtml() else node.asString()
            })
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
