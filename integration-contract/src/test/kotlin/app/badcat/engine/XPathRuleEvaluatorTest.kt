package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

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
    fun parsesXmlDocumentsWithThePinnedLegadoXmlMode() {
        val xml = SourceDocument(
            url = "https://example.test/catalog.xml",
            body = """<?xml version="1.0" encoding="UTF-8"?>
                <catalog><book id="1"><title>Alpha</title></book><book id="2"><title>Beta</title></book></catalog>""".trimIndent(),
            contentType = "application/xml",
        )
        val result = XPathRuleEvaluator.evaluate(xml, "/book/title/text()")
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )

        val elements = XPathRuleEvaluator.evaluateElements(xml, "/book/title")
        assertEquals(
            listOf("<title>Alpha</title>", "<title>Beta</title>"),
            assertIs<EngineResult.Success<List<String>>>(elements).value,
        )
    }


    @Test
    fun typedSelectionRetainsOriginalXPathTextAndElementNodes() {
        val textNodes = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            XPathRuleEvaluator.evaluateTypedElements(document, "//p[@class='name']/text()"),
        ).value
        val textNode = assertIs<LegadoRuleElementValue.XPathNode>(textNodes.first())
        assertEquals(false, textNode.isElement)
        assertEquals(true, textNode.isText)
        assertEquals("Alpha", textNode.legacyValue())
        assertTrue(textNode.node !is String)

        val elements = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            XPathRuleEvaluator.evaluateTypedElements(document, "//p[@class='name']"),
        ).value
        val element = assertIs<LegadoRuleElementValue.XPathNode>(elements.first())
        assertEquals(true, element.isElement)
        assertEquals("""<p class="name">Alpha</p>""", element.legacyValue())
    }


    @Test
    fun typedSelectionPreservesXPathNumberAndBooleanScalars() {
        val number = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            XPathRuleEvaluator.evaluateTypedElements(document, "count(//p)"),
        ).value.single()
        val numberNode = assertIs<LegadoRuleElementValue.XPathNode>(number)
        assertEquals(true, numberNode.isNumber)
        assertEquals(2.0, (numberNode.scalarValue as Number).toDouble())

        val boolean = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            XPathRuleEvaluator.evaluateTypedElements(document, "not(//p[@class='missing'])"),
        ).value.single()
        val booleanNode = assertIs<LegadoRuleElementValue.XPathNode>(boolean)
        assertEquals(true, booleanNode.isBoolean)
        assertEquals(true, booleanNode.scalarValue)
    }

    @Test
    fun restoresTableContextForSerializedRowAndCellFragments() {
        val row = SourceDocument(
            url = "https://example.test/catalog",
            body = """<tr><td>Chapter One</td><td><a href="/c1">Read</a></td></tr>""",
        )
        val rowResult = XPathRuleEvaluator.evaluate(row, "//tr/td[1]/text()")
        assertEquals(
            listOf("Chapter One"),
            assertIs<EngineResult.Success<List<String>>>(rowResult).value,
        )

        val cell = SourceDocument(
            url = "https://example.test/catalog",
            body = "<td>Chapter Two</td>",
        )
        val cellResult = XPathRuleEvaluator.evaluate(cell, "//tr/td/text()")
        assertEquals(
            listOf("Chapter Two"),
            assertIs<EngineResult.Success<List<String>>>(cellResult).value,
        )
    }

    @Test
    fun cachedXPathDocumentReturnsIndependentClones() {
        val page = SourceDocument(
            url = "https://example.test/books.xml",
            body = """<?xml version="1.0"?><books><book>A</book><book>B</book></books>""",
        )
        val first = page.xpathDocumentClone()
        first.select("book").remove()

        val second = page.xpathDocumentClone()
        assertEquals(2, second.select("book").size)
    }

}
