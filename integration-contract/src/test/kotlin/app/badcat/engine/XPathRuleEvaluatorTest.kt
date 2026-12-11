package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class XPathRuleEvaluatorTest {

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
            "@xpath://div[@class='missing']||@xpath://div[@class='book']",
        )
        assertEquals(
            listOf("<div class=\"book\">Alpha</div>", "<div class=\"book\">Beta</div>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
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
        val result = XPathRuleEvaluator.evaluate(fragment, "//table/tr/td/text()")
        assertEquals(
            listOf("Cell"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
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
}
