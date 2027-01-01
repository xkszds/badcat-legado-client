package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class XPathRuleEvaluatorTest {
    private fun <T> assertSuccessWithFailureDetails(result: EngineResult<T>): EngineResult.Success<T> =
        assertIs(
            result,
            (result as? EngineResult.Failure)?.let { "${it.code}: ${it.message}" }
                ?: "Expected XPath evaluation to succeed",
        )



    private val document = SourceDocument(
        url = "https://example.test/books",
        body = """<html><body><p class="name">Alpha</p><p class="name">Beta</p></body></html>""",
        contentType = "text/html",
    )

    @Test
    fun evaluatesMixedNestedCombinationOperators() {
        val result = XPathRuleEvaluator.evaluate(
            document,
            "//p[@class='name']/text() && //p[@class='name']/text() || //p[@class='missing']/text()",
        )
        assertEquals(
            listOf("Alpha", "Beta", "Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun extractsXPathTextNodes() {
        val result = XPathRuleEvaluator.evaluate(document, "//p[@class='name']/text()")
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun extractsXPathElementsForBookAndChapterCollections() {
        val source = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">Alpha</div><div class="book">Beta</div>""",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            source,
            "@xpath://div[@class='missing']||//div[@class='book']",
        )
        assertEquals(
            listOf("<div class=\"book\">Alpha</div>", "<div class=\"book\">Beta</div>"),
            assertSuccessWithFailureDetails(result).value,
        )
    }

    @Test
    fun parsesXmlDeclarationWithXmlParserAndPreservesCaseSensitiveNames() {
        val xml = SourceDocument(
            url = "https://example.test/catalog.xml",
            body = """<?xml version="1.0" encoding="UTF-8"?><Catalog><Book><Title>One</Title></Book></Catalog>""",
            contentType = "application/xml",
        )
        val result = XPathRuleEvaluator.evaluate(xml, "//Catalog/Book/Title/text()")
        assertEquals(
            listOf("One"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun wrapsTableCellFragmentsBeforeXPathEvaluation() {
        val fragment = SourceDocument(
            url = "https://example.test/table",
            body = "<td>Cell</td>",
            contentType = "text/html",
        )
        val result = XPathRuleEvaluator.evaluate(fragment, "//table//tr/td/text()")
        assertEquals(
            listOf("Cell"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun sourceRuleXPathGetStringListReturnsEmptyForAnEmptyRule() {
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                XPathRuleEvaluator.evaluateSourceRuleListFromPayload(document.body, ""),
            ).value,
        )
    }

    @Test
    fun sourceRuleXPathFallbackDoesNotHideAnInvalidEarlierBranch() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleXPathNodes(
            document,
            "@xpath: //*[broken(] || //p[@class='name']",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun nonElementJxNodeIsStringifiedBeforeXPathSelection() {
        val textNode = org.seimicrawler.xpath.JXDocument.create(
            org.jsoup.Jsoup.parse("<html><body><p>Alpha</p></body></html>"),
        ).selN("//p/text()").single()

        // Pinned AnalyzeByXPath.parse(Any) stringifies non-element JXNode
        // payloads before constructing a new JXDocument; it does not pass
        // the text node to JXNode.sel().
        val scalar = XPathRuleEvaluator.evaluateSourceRuleStringFromPayload(
            textNode,
            "//p",
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<String?>>(scalar).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                XPathRuleEvaluator.evaluateSourceRuleListFromPayload(textNode, "//p"),
            ).value,
        )
    }

    @Test
    fun scalarFallbackDoesNotValidateAnUnreachedLaterBranch() {
        val result = XPathRuleEvaluator.evaluateSourceRuleString(
            document,
            "//p[@class='name'] || //*[broken(",
        )
        assertEquals(
            "<p class=\"name\">Alpha</p>\n<p class=\"name\">Beta</p>",
            assertIs<EngineResult.Success<String?>>(result).value,
        )
    }

    @Test
    fun collectionFallbackDoesNotHideAnInvalidEarlierXPathBranch() {
        val result = XPathRuleEvaluator.evaluateNodes(
            document,
            "//*[broken(] || //p[@class='name']",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun collectionPreservesBranchOrderAndDuplicatesAndPropagatesBranchErrors() {
        val duplicated = XPathRuleEvaluator.evaluateElements(
            document,
            "//p[@class='name'] && //p[@class='name']",
        )
        assertEquals(
            listOf(
                """<p class="name">Alpha</p>""",
                """<p class="name">Beta</p>""",
                """<p class="name">Alpha</p>""",
                """<p class="name">Beta</p>""",
            ),
            assertIs<EngineResult.Success<List<String>>>(duplicated).value,
        )

        val failed = XPathRuleEvaluator.evaluateElements(
            document,
            "//p[@class='name'] && //*[",
        )
        assertIs<EngineResult.Failure>(failed)
    }

    @Test
    fun collectionApiPreservesNativeXPathNumberBooleanAndStringValues() {
        val number = assertSuccessWithFailureDetails(
            XPathRuleEvaluator.evaluateNodes(document, "count(//p[@class='name'])"),
        ).value.single()
        assertEquals(true, number.isNumber())
        assertEquals(2.0, (number.value() as Number).toDouble())

        val boolean = assertSuccessWithFailureDetails(
            XPathRuleEvaluator.evaluateNodes(document, "1=1"),
        ).value.single()
        assertEquals(true, boolean.isBoolean())
        assertEquals(true, boolean.value())

        val string = assertSuccessWithFailureDetails(
            XPathRuleEvaluator.evaluateNodes(document, "'Alpha'"),
        ).value.single()
        assertEquals(true, string.isString())
        assertEquals("Alpha", string.value())
    }

    @Test
    fun typedCollectionCombinationKeepsEachNativeNodeValue() {
        val result = XPathRuleEvaluator.evaluateNodes(
            document,
            "count(//p[@class='name']) && 1=1",
        )
        val nodes = assertSuccessWithFailureDetails(result).value
        assertEquals(2, nodes.size)
        assertEquals(true, nodes[0].isNumber())
        assertEquals(true, nodes[1].isBoolean())
    }

    @Test
    fun sourceRuleXPathCollectionEntryPointRetainsNativeNodeTypes() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleXPathNodes(
            document,
            "@xpath:count(//p[@class='name']) && 1=1",
        )
        val nodes = assertSuccessWithFailureDetails(result).value
        assertEquals(2, nodes.size)
        assertEquals(true, nodes[0].isNumber())
        assertEquals(true, nodes[1].isBoolean())
    }

    @Test
    fun stringCollectionAdapterRetainsLegacyElementAndScalarConversion() {
        val result = XPathRuleEvaluator.evaluateElements(
            document,
            "//p[@class='name']",
        )
        assertEquals(
            listOf(
                """<p class="name">Alpha</p>""",
                """<p class="name">Beta</p>""",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun combinesXPathFallbackRules() {
        val result = XPathRuleEvaluator.evaluate(
            document,
            "//p[@class='missing']/text() || //p[@class='name']/text()",
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun absolutePathStartsAtHtmlDocumentChildren() {
        val source = SourceDocument(
            url = "https://example.test/read/1",
            body = """<html><head><title>Book</title></head><body><main><article>Chapter body</article></main></body></html>""",
            contentType = "text/html",
        )

        val result = XPathRuleEvaluator.evaluateNodes(
            source,
            "/body[1]/main[1]/article[1]",
        )
        val selected = assertSuccessWithFailureDetails(result).value
        assertEquals(1, selected.size)
        assertEquals("Chapter body", selected.single().asElement().text())
    }

    @Test
    fun typedPayloadAcceptsNativeDocumentElementAndElementsInputs() {
        val document = org.jsoup.Jsoup.parse(
            """<section><p>One</p><p>Two</p></section>""",
        )
        val section = document.selectFirst("section")!!
        val payloads: List<Any> = listOf(
            document,
            section,
            org.jsoup.select.Elements(section),
        )

        payloads.forEach { payload ->
            val result = XPathRuleEvaluator.evaluateNodesFromPayload(payload, "//p/text()")
            val values = assertSuccessWithFailureDetails(result).value
            assertEquals(listOf("One", "Two"), values.map { it.asString() })
        }
    }

    @Test
    fun typedPayloadKeepsElementBackedJxNodeAsNativeXPathContext() {
        val document = org.jsoup.Jsoup.parse(
            """<section><p>Native child</p></section>""",
        )
        val sectionNode = org.seimicrawler.xpath.JXDocument.create(document)
            .selN("//section")
            .single()

        val result = XPathRuleEvaluator.evaluateNodesFromPayload(sectionNode, ".//p/text()")
        val values = assertSuccessWithFailureDetails(result).value

        assertEquals(listOf("Native child"), values.map { it.asString() })
    }

    @Test
    fun typedPayloadUsesStringRepresentationForOtherObjects() {
        val payload = object {
            override fun toString(): String =
                """<?xml version="1.0"?><Catalog><Book><Title>Serialized XML</Title></Book></Catalog>"""
        }

        val result = XPathRuleEvaluator.evaluateNodesFromPayload(
            payload,
            "//Catalog/Book/Title/text()",
        )
        val values = assertSuccessWithFailureDetails(result).value

        assertEquals(listOf("Serialized XML"), values.map { it.asString() })
    }
}
