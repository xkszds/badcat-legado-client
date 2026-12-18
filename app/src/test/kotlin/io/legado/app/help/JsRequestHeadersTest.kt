package io.legado.app.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsRequestHeadersTest {
    @Test
    fun nullHeadersProduceAnEmptyMap() {
        assertTrue(parseJsRequestHeaders(null).isEmpty())
    }

    @Test
    fun jsonHeadersPreserveStringAndBooleanValuesAsStrings() {
        assertEquals(
            mapOf("User-Agent" to "Legado", "X-Enabled" to "true"),
            parseJsRequestHeaders("""{"User-Agent":"Legado","X-Enabled":true}""")
        )
    }

    @Test
    fun mapHeadersStringifyNamesAndValues() {
        assertEquals(
            mapOf("X-Count" to "3", "X-Enabled" to "false"),
            parseJsRequestHeaders(mapOf("X-Count" to 3, "X-Enabled" to false))
        )
    }

    @Test
    fun nullHeaderNamesAndValuesAreRejected() {
        val nullName: Map<Any?, Any?> = mapOf(null to "value")
        val nullValue: Map<Any?, Any?> = mapOf("name" to null)
        assertTrue(runCatching { parseJsRequestHeaders(nullName) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { parseJsRequestHeaders(nullValue) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun invalidJsonAndUnsupportedTypesAreRejected() {
        assertTrue(runCatching { parseJsRequestHeaders("{") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { parseJsRequestHeaders(listOf("not", "headers")) }.exceptionOrNull() is IllegalArgumentException)
    }
}
