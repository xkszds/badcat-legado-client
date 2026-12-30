package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.select.Elements
import org.seimicrawler.xpath.JXDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class LegadoCollectionStageValueTest {

    private fun values(stage: LegadoCollectionStageValue): List<Any> =
        assertIs<EngineResult.Success<List<Any>>>(stage.unwrapFinalValues()).value

    @Test
    fun cssStageRetainsJsoupElementsAsTheNextStageInput() {
        val elements = Elements(Jsoup.parse("<main><p>A</p></main>").select("p"))
        val stage = LegadoCollectionStageValue.CssElements(elements)

        assertSame(elements, stage.valueForNextStage())
        assertEquals("A", (values(stage).single() as org.jsoup.nodes.Element).text())
    }

    @Test
    fun xpathStageRetainsJxNodeAndTypedNodeValue() {
        val nodes = JXDocument.create(Jsoup.parse("<main><p>42</p></main>")).selN("//p/text()").orEmpty()
        val stage = LegadoCollectionStageValue.XPathNodes(nodes)

        assertSame(nodes, stage.valueForNextStage())
        assertEquals("42", assertIs<org.seimicrawler.xpath.JXNode>(values(stage).single()).asString())
    }

    @Test
    fun jsonStagePreservesPrimitiveAndCompoundRuntimeTypes() {
        val objectValue = linkedMapOf("title" to "Alpha")
        val input = listOf<Any?>("text", 42L, true, objectValue, null, MissingScriptValue)
        val stage = LegadoCollectionStageValue.JsonValues(input)

        assertSame(input, stage.valueForNextStage())
        assertEquals(listOf("text", 42L, true, objectValue), values(stage))
        assertIs<Long>(values(stage)[1])
        assertIs<Map<*, *>>(values(stage)[3])
    }

    @Test
    fun regexStageKeepsNestedCaptureRowsInsteadOfFlattening() {
        val rows = listOf(listOf("Book 12", "Book", "12"), listOf("Book 34", "Book", "34"))
        val stage = LegadoCollectionStageValue.RegexCaptureRows(rows)

        assertSame(rows, stage.valueForNextStage())
        assertEquals(rows, values(stage))
        assertIs<List<*>>(values(stage).first())
    }

    @Test
    fun webJavaScriptStageRetainsObjectMapsAndExplicitArrayValuesCanBeUnwrapped() {
        val objects = listOf(mapOf("title" to "Alpha"), mapOf("title" to "Beta"))
        val web = LegadoCollectionStageValue.WebJavaScriptObjects(objects)
        assertSame(objects, web.valueForNextStage())
        assertEquals(objects, values(web))

        val nativeArray = LegadoCollectionStageValue.NativeArrayValues(listOf("A", 2, null))
        assertEquals(listOf("A", 2), values(nativeArray))
    }

    @Test
    fun javascriptFinalUnwrapAcceptsOnlyListOrArrayAndNeverStringifiesScalars() {
        val listValue = arrayListOf<Any?>("A", 2, null, MissingScriptValue)
        val listStage = LegadoCollectionStageValue.JavaScriptValue(listValue)
        assertSame(listValue, listStage.valueForNextStage())
        assertEquals(listOf("A", 2), values(listStage))

        val arrayStage = LegadoCollectionStageValue.JavaScriptValue(arrayOf<Any?>("B", 3))
        assertEquals(listOf("B", 3), values(arrayStage))

        val scalarStage = LegadoCollectionStageValue.JavaScriptValue(123)
        assertEquals(emptyList(), values(scalarStage))
        assertEquals(null, LegadoCollectionStageValue.JavaScriptValue(null).valueForNextStage())
    }

    @Test
    fun pinnedRhinoNativeArrayAdapterRetainsIdentityAndReadsOnlyAtFinalUnwrap() {
        val notFound = Any()
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray(listOf("before", notFound))
        var reads = 0

        val adapted = LegadoCollectionStageValue.fromRhinoResult(
            value = nativeArray,
            scriptableNotFound = notFound,
            readNativeArray = { actual ->
                reads++
                assertSame(nativeArray, actual)
                (actual as org.htmlunit.corejs.javascript.NativeArray).values
            },
        )
        val stage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(adapted).value

        assertEquals(0, reads)
        assertSame(nativeArray, stage.valueForNextStage())
        // A later JS stage can mutate the NativeArray; final unwrap must see the mutation.
        nativeArray.values = listOf("after", null, notFound)
        assertEquals(listOf("after"), values(stage))
        assertEquals(1, reads)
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
        assertEquals(listOf("kept"), values(stage))

        val missing = LegadoCollectionStageValue.fromRhinoResult(
            value = notFound,
            scriptableNotFound = notFound,
            readNativeArray = { error("NOT_FOUND is not a NativeArray") },
        )
        assertEquals(
            emptyList(),
            values(assertIs<EngineResult.Success<LegadoCollectionStageValue>>(missing).value),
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
        assertEquals(emptyList(), values(stage))
    }

    @Test
    fun nativeArrayReaderFailureBecomesTypedFailureAndCancellationPropagates() {
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray()
        val failureStage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(
            LegadoCollectionStageValue.fromRhinoResult(
                value = nativeArray,
                scriptableNotFound = Any(),
                readNativeArray = { throw IllegalStateException("array read failed") },
            ),
        ).value
        val typed = assertIs<EngineResult.Failure>(failureStage.unwrapFinalValues())
        assertEquals(EngineErrorCode.UNKNOWN, typed.code)
        assertEquals("array read failed", typed.cause?.message)

        val cancelledStage = assertIs<EngineResult.Success<LegadoCollectionStageValue>>(
            LegadoCollectionStageValue.fromRhinoResult(
                value = nativeArray,
                scriptableNotFound = Any(),
                readNativeArray = { throw java.util.concurrent.CancellationException("cancelled") },
            ),
        ).value
        assertFailsWith<java.util.concurrent.CancellationException> {
            cancelledStage.unwrapFinalValues()
        }
    }

    private class FakeNativeArray

    @Test
    fun nativeArrayBridgePassesTheOriginalHostObjectToTheNextStage() {
        val hostNativeArray = Any()
        val input = listOf<Any?>("A", 2, null, MissingScriptValue)
        val stage = LegadoCollectionStageValue.NativeArrayValues(input, hostNativeArray)

        assertSame(hostNativeArray, stage.valueForNextStage())
        assertEquals(listOf("A", 2), values(stage))
    }
}
