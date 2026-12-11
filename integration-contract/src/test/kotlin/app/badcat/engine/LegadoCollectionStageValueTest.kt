package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.select.Elements
import org.seimicrawler.xpath.JXDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class LegadoCollectionStageValueTest {

    @Test
    fun cssStageRetainsJsoupElementsAsTheNextStageInput() {
        val elements = Elements(Jsoup.parse("<main><p>A</p></main>").select("p"))
        val stage = LegadoCollectionStageValue.CssElements(elements)

        assertSame(elements, stage.valueForNextStage())
        assertEquals("A", (stage.unwrapFinalValues().single() as org.jsoup.nodes.Element).text())
    }

    @Test
    fun xpathStageRetainsJxNodeAndTypedNodeValue() {
        val nodes = JXDocument.create(Jsoup.parse("<main><p>42</p></main>")).selN("//p/text()").orEmpty()
        val stage = LegadoCollectionStageValue.XPathNodes(nodes)

        assertSame(nodes, stage.valueForNextStage())
        assertEquals("42", assertIs<org.seimicrawler.xpath.JXNode>(stage.unwrapFinalValues().single()).asString())
    }

    @Test
    fun jsonStagePreservesPrimitiveAndCompoundRuntimeTypes() {
        val objectValue = linkedMapOf("title" to "Alpha")
        val values = listOf<Any?>("text", 42L, true, objectValue, null, MissingScriptValue)
        val stage = LegadoCollectionStageValue.JsonValues(values)

        assertSame(values, stage.valueForNextStage())
        assertEquals(listOf("text", 42L, true, objectValue), stage.unwrapFinalValues())
        assertIs<Long>(stage.unwrapFinalValues()[1])
        assertIs<Map<*, *>>(stage.unwrapFinalValues()[3])
    }

    @Test
    fun regexStageKeepsNestedCaptureRowsInsteadOfFlattening() {
        val rows = listOf(listOf("Book 12", "Book", "12"), listOf("Book 34", "Book", "34"))
        val stage = LegadoCollectionStageValue.RegexCaptureRows(rows)

        assertSame(rows, stage.valueForNextStage())
        assertEquals(rows, stage.unwrapFinalValues())
        assertIs<List<*>>(stage.unwrapFinalValues().first())
    }

    @Test
    fun webJavaScriptStageRetainsObjectMapsAndScriptArrayCanBeUnwrapped() {
        val objects = listOf(mapOf("title" to "Alpha"), mapOf("title" to "Beta"))
        val web = LegadoCollectionStageValue.WebJavaScriptObjects(objects)
        assertSame(objects, web.valueForNextStage())
        assertEquals(objects, web.unwrapFinalValues())

        val nativeArray = LegadoCollectionStageValue.NativeArrayValues(listOf("A", 2, null))
        assertEquals(listOf("A", 2), nativeArray.unwrapFinalValues())
    }

    @Test
    fun javascriptFinalUnwrapAcceptsOnlyListOrArrayAndNeverStringifiesScalars() {
        val listValue = arrayListOf<Any?>("A", 2, null, MissingScriptValue)
        val listStage = LegadoCollectionStageValue.JavaScriptValue(listValue)
        assertSame(listValue, listStage.valueForNextStage())
        assertEquals(listOf("A", 2), listStage.unwrapFinalValues())

        val arrayStage = LegadoCollectionStageValue.JavaScriptValue(arrayOf("B", 3))
        assertEquals(listOf("B", 3), arrayStage.unwrapFinalValues())

        val scalarStage = LegadoCollectionStageValue.JavaScriptValue(123)
        assertEquals(emptyList(), scalarStage.unwrapFinalValues())
        assertEquals(null, LegadoCollectionStageValue.JavaScriptValue(null).valueForNextStage())
    }


    @Test
    fun modeSpecificPayloadDispatcherPreservesEachUpstreamConsumerShape() {
        val css = LegadoRuleExpressionDispatcher.evaluateCollectionPayloadStage(
            """<div class="book">Alpha</div><div class="book">Beta</div>""",
            LegadoRuleMode.DEFAULT,
            "div.book",
        )
        val cssStage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(css).value
        assertIs<LegadoCollectionStageValue.CssElements>(cssStage)

        val xpath = LegadoRuleExpressionDispatcher.evaluateCollectionPayloadStage(
            cssStage.valueForNextStage(),
            LegadoRuleMode.XPATH,
            "//div[@class='book']/text()",
        )
        val xpathStage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(xpath).value
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<LegadoCollectionStageValue.XPathNodes>(xpathStage).value.map { it.asString() },
        )

        val json = LegadoRuleExpressionDispatcher.evaluateCollectionPayloadStage(
            mapOf("books" to listOf(mapOf("title" to "One"), mapOf("title" to "Two"))),
            LegadoRuleMode.JSON,
            "$.books[*].title",
        )
        assertEquals(
            listOf("One", "Two"),
            assertIs<LegadoCollectionStageValue.JsonValues>(
                assertIs<EngineResult.Success<LegadoCollectionStageValue>>(json).value,
            ).value,
        )

        val regex = LegadoRuleExpressionDispatcher.evaluateCollectionPayloadStage(
            "<li>One</li><li>Two</li>",
            LegadoRuleMode.REGEX,
            """<li>(.*?)</li>""",
        )
        assertEquals(
            listOf(listOf("<li>One</li>", "One"), listOf("<li>Two</li>", "Two")),
            assertIs<LegadoCollectionStageValue.RegexCaptureRows>(
                assertIs<EngineResult.Success<LegadoCollectionStageValue>>(regex).value,
            ).value,
        )

        val javascript = LegadoRuleExpressionDispatcher.evaluateCollectionPayloadStage(
            listOf("A"),
            LegadoRuleMode.JS,
            "return value",
        )
        assertIs<EngineResult.Failure>(javascript)
    }
}
