package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonExtensionsContractTest {

    @Test
    fun typedReadersPreserveJsonScalarTypes() {
        val document = jsonPath.parse("""{"name":"Novel","enabled":true,"count":12,"stamp":99}""")
        assertEquals("Novel", document.readString("$.name"))
        assertEquals(true, document.readBool("$.enabled"))
        assertEquals(12, document.readInt("$.count"))
        assertEquals(99L, document.readLong("$.stamp"))
    }

    @Test
    fun suppressExceptionsReturnsNullForMissingPath() {
        val document = jsonPath.parse("""{"name":"Novel"}""")
        assertNull(document.readString("$.missing"))
    }
}
