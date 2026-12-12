package app.badcat.engine

import com.jayway.jsonpath.JsonPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LegadoJsonPathResultAdapterTest {

    @Test
    fun parseReusesReadContextAndParsesJsonTextOrNativeObjects() {
        val json = """{"items":[1,2]}"""
        val context = JsonPath.parse(json)
        assertSame(context, LegadoJsonPathResultAdapter.parse(context))

        val fromText = LegadoJsonPathResultAdapter.parse(json).read<List<Any>>("$.items")
        val native = mapOf("items" to listOf(1, 2))
        val fromObject = LegadoJsonPathResultAdapter.parse(native).read<List<Any>>("$.items")

        assertEquals(listOf(1, 2), fromText)
        assertEquals(listOf(1, 2), fromObject)
    }

    @Test
    fun getStringJoinsListValuesWithNewlinesAndStringifiesScalarValues() {
        val payload = """{"items":[1,true,null,{"name":"A"}],"count":7,"empty":null}"""

        assertEquals(
            "1\ntrue\nnull\n{\"name\":\"A\"}",
            assertIs<EngineResult.Success<String>>(
                LegadoJsonPathResultAdapter.getString(payload, "$.items"),
            ).value,
        )
        assertEquals(
            "7",
            assertIs<EngineResult.Success<String>>(
                LegadoJsonPathResultAdapter.getString(payload, "$.count"),
            ).value,
        )
        assertEquals(
            "null",
            assertIs<EngineResult.Success<String>>(
                LegadoJsonPathResultAdapter.getString(payload, "$.empty"),
            ).value,
        )
    }

    @Test
    fun getStringListStringifiesEachListItemAndWrapsScalarIncludingNull() {
        val payload = """{"items":[1,true,null,{"name":"A"}],"count":7,"empty":null}"""

        assertEquals(
            listOf("1", "true", "null", "{\"name\":\"A\"}"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathResultAdapter.getStringList(payload, "$.items"),
            ).value,
        )
        assertEquals(
            listOf("7"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathResultAdapter.getStringList(payload, "$.count"),
            ).value,
        )
        assertEquals(
            listOf("null"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathResultAdapter.getStringList(payload, "$.empty"),
            ).value,
        )
    }

    @Test
    fun getListPreservesRawListItemsButDoesNotWrapScalarOrArrayValues() {
        val objectValue = linkedMapOf("name" to "A")
        val payload = mapOf(
            "items" to listOf<Any?>(objectValue, 42, null),
            "count" to 7,
            "array" to arrayOf("A", "B"),
        )

        val list = assertIs<EngineResult.Success<List<Any?>>>(
            LegadoJsonPathResultAdapter.getList(payload, "$.items"),
        ).value
        assertEquals(3, list.size)
        assertEquals(objectValue, list[0])
        assertEquals(42, list[1])
        assertEquals(null, list[2])

        assertTrue(
            assertIs<EngineResult.Success<List<Any?>>>(
                LegadoJsonPathResultAdapter.getList(payload, "$.count"),
            ).value.isEmpty(),
        )
        assertTrue(
            assertIs<EngineResult.Success<List<Any?>>>(
                LegadoJsonPathResultAdapter.getList(payload, "$.array"),
            ).value.isEmpty(),
        )
    }

    @Test
    fun rawResultKeepsMapListScalarAndNullTypesBeforeStringAdapters() {
        val map = linkedMapOf("name" to "A")
        val list = listOf(map, 2)
        val payload = mapOf("map" to map, "list" to list, "scalar" to 9, "nil" to null)

        val rawMap = assertIs<EngineResult.Success<Any?>>(
            LegadoJsonPathResultAdapter.getObject(payload, "$.map"),
        ).value
        val rawList = assertIs<EngineResult.Success<Any?>>(
            LegadoJsonPathResultAdapter.readRaw(payload, "$.list"),
        ).value
        val rawScalar = assertIs<EngineResult.Success<Any?>>(
            LegadoJsonPathResultAdapter.readRaw(payload, "$.scalar"),
        ).value
        val rawNull = assertIs<EngineResult.Success<Any?>>(
            LegadoJsonPathResultAdapter.readRaw(payload, "$.nil"),
        ).value

        assertIs<Map<*, *>>(rawMap)
        assertIs<List<*>>(rawList)
        assertEquals(map, rawMap)
        assertEquals(list, rawList)
        assertEquals(9, rawScalar)
        assertEquals(null, rawNull)
    }

    @Test
    fun stringAndListHelpersUseUpstreamEmptyDefaultsWhenPathReadFails() {
        val payload = """{"items":[1]}"""

        assertEquals(
            "",
            assertIs<EngineResult.Success<String>>(
                LegadoJsonPathResultAdapter.getString(payload, "$.missing.value"),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathResultAdapter.getStringList(payload, "$.missing.value"),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                LegadoJsonPathResultAdapter.getList(payload, "$.missing.value"),
            ).value,
        )
    }

    @Test
    fun invalidPathIsReportedAsTypedParseFailure() {
        val result = LegadoJsonPathResultAdapter.getObject(
            """{"items":[1]}""",
            "$.missing.value",
        )
        assertEquals(EngineErrorCode.PARSE, assertIs<EngineResult.Failure>(result).code)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                LegadoJsonPathResultAdapter.getList("""{"items":[1]}""", "$.missing.value"),
            ).value,
        )
    }

    @Test
    fun getStringListStringifiesObjectAndGetListRejectsNullScalarAndObject() {
        val objectValue = linkedMapOf("name" to "A")
        val payload = mapOf(
            "object" to objectValue,
            "nil" to null,
            "count" to 7,
        )

        assertEquals(
            listOf(objectValue.toString()),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathResultAdapter.getStringList(payload, "$.object"),
            ).value,
        )
        for (path in listOf("$.nil", "$.count", "$.object")) {
            assertEquals(
                emptyList(),
                assertIs<EngineResult.Success<List<Any?>>>(
                    LegadoJsonPathResultAdapter.getList(payload, path),
                ).value,
                path,
            )
        }
        assertEquals(
            null,
            assertIs<EngineResult.Success<Any?>>(
                LegadoJsonPathResultAdapter.getObject(payload, "$.nil"),
            ).value,
        )
    }

}
