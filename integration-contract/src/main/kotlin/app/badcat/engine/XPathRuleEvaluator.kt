package app.badcat.engine

import org.seimicrawler.xpath.JXDocument

/**
 * XPath extraction through the JsoupXpath version pinned by Legado.
 * Upstream's node-type conversion and full AnalyzeRule chaining are not
 * reproduced here; this adapter returns each selected node's string form.
 */
object XPathRuleEvaluator {


    /** Typed XPath selection retaining each original JsoupXpath node instance. */
    fun evaluateTypedElements(document: SourceDocument, expression: String): EngineResult<List<LegadoRuleElementValue>> {
        val raw = expression.trim()
        val rule = if (raw.startsWith("@xpath:", ignoreCase = true)) raw.substringAfter(':').trim() else raw
        if (rule.isEmpty()) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath collection rule is blank")
        return try {
            val context = JXDocument.create(document.xpathDocumentClone())
            val nodes = context.selN(rule).orEmpty()
            EngineResult.Success(nodes.map { node ->
                // JsoupXpath represents XPath text() results as a synthetic JX_TEXT Element.
                // JXNode.isElement is therefore true for that pseudo-node; do not expose it
                // as a real DOM element or serialize it as an HTML fragment.
                val text = node.isElement && node.asElement().tagName().equals("JX_TEXT", ignoreCase = true)
                val element = node.isElement && !text
                val legacy = if (element) node.asElement().outerHtml() else node.asString()
                LegadoRuleElementValue.XPathNode(
                    node = node,
                    isElement = element,
                    isText = text,
                    isString = node.isString,
                    isNumber = node.isNumber,
                    isBoolean = node.isBoolean,
                    isDate = node.isDate,
                    // JXNode.value() casts Integer to Long through a broken asLong() path.
                    // Read each scalar through its type-specific accessor instead.
                    scalarValue = when {
                        element || text -> null
                        node.isNumber -> node.asDouble()
                        node.isBoolean -> node.asBoolean()
                        node.isDate -> node.asDate()
                        else -> node.asString()
                    },
                    legacy = legacy,
                )
            })
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "XPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}", error)
        }
    }

    /** Select independent XPath nodes for bookList/chapterList collection rules. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath collection rule is blank")
        }
        return try {
            val context = JXDocument.create(document.xpathDocumentClone())
            RuleCombinationEvaluator.evaluateNestedResult(raw) { branch ->
                val rule = branch.trim().let {
                    if (it.startsWith("@xpath:", ignoreCase = true)) it.substringAfter(':').trim() else it
                }
                if (rule.isEmpty()) {
                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath collection rule is blank")
                } else {
                    try {
                        val nodes = context.selN(rule).orEmpty()
                        EngineResult.Success(nodes.map { node ->
                            if (node.isElement) node.asElement().outerHtml() else node.asString()
                        })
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

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "XPath rule is blank")
        }

        return try {
            val context = JXDocument.create(document.xpathDocumentClone())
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
