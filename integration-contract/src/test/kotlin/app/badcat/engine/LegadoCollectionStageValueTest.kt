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
    fun pinnedRhinoNativeArrayAdapterPreservesIdentityAndFiltersFinalValues() {
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray()
        val notFound = Any()
        val rawValues = listOf<Any?>("first", null, notFound, "last")
        var reads = 0

        val result = LegadoCollectionStageValue.fromRhinoResult(
            value = nativeArray,
            scriptableNotFound = notFound,
            readNativeArray = { actual ->
                reads++
                assertSame(nativeArray, actual)
                rawValues
            },
        )

        val stage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value
        assertEquals(1, reads)
        assertSame(nativeArray, stage.valueForNextStage())
        assertEquals(listOf("first", "last"), stage.unwrapFinalValues())
    }

    @Test
    fun scriptableNotFoundIsComparedByIdentityWithoutStringification() {
        val notFound = Any()
        val rawList = arrayListOf<Any?>("kept", notFound)
        val adapted = LegadoCollectionStageValue.fromRhinoResult(
            value = rawList,
            scriptableNotFound = notFound,
            readNativeArray = { error("ordinary List must not be read as NativeArray") },
        )
        val stage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(adapted).value

        assertSame(rawList, stage.valueForNextStage())
        assertEquals(listOf("kept"), stage.unwrapFinalValues())

        val missing = LegadoCollectionStageValue.fromRhinoResult(
            value = notFound,
            scriptableNotFound = notFound,
            readNativeArray = { error("NOT_FOUND is not a NativeArray") },
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(missing).value.unwrapFinalValues(),
        )
    }

    @Test
    fun nativeArrayLookalikeIsNotAcceptedAsPinnedRhinoType() {
        val lookalike = FakeNativeArray()
        var reads = 0
        val result = LegadoCollectionStageValue.fromRhinoResult(
            value = lookalike,
            scriptableNotFound = Any(),
            readNativeArray = {
                reads++
                emptyList()
            },
        )

        val stage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value
        assertEquals(0, reads)
        assertSame(lookalike, stage.valueForNextStage())
        assertEquals(emptyList(), stage.unwrapFinalValues())
    }

    @Test
    fun nativeArrayReaderFailureBecomesTypedFailureAndCancellationPropagates() {
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray()
        val failure = LegadoCollectionStageValue.fromRhinoResult(
            value = nativeArray,
            scriptableNotFound = Any(),
            readNativeArray = { throw IllegalStateException("array read failed") },
        )
        val typed = assertIs<EngineResult.Failure>(failure)
        assertEquals(EngineErrorCode.UNKNOWN, typed.code)
        assertEquals("array read failed", typed.cause?.message)

        kotlin.test.assertFailsWith<java.util.concurrent.CancellationException> {
            LegadoCollectionStageValue.fromRhinoResult(
                value = nativeArray,
                scriptableNotFound = Any(),
                readNativeArray = { throw java.util.concurrent.CancellationException("cancelled") },
            )
        }
    }

    private class FakeNativeArray

    @Test
    fun nativeArrayBridgePassesTheOriginalHostObjectToTheNextStage() {
        val hostNativeArray = Any()
        val values = listOf<Any?>("A", 2, null, MissingScriptValue)
        val stage = LegadoCollectionStageValue.NativeArrayValues(values, hostNativeArray)

        assertSame(hostNativeArray, stage.valueForNextStage())
        assertEquals(listOf("A", 2), stage.unwrapFinalValues())
    }

}
