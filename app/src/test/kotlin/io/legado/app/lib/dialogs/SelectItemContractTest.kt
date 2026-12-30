package io.legado.app.lib.dialogs

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectItemContractTest {
    @Test
    fun keepsPinnedTitleValueAndDisplayContract() {
        val item = SelectItem("Open in browser", 42)
        assertEquals("Open in browser", item.title)
        assertEquals(42, item.value)
        assertEquals("Open in browser", item.toString())
    }

    @Test
    fun supportsNullableAndStructuredValuesWithoutCoercion() {
        val nullable = SelectItem<String?>("No selection", null)
        val structured = SelectItem("Choice", listOf("a", "b"))
        assertEquals(null, nullable.value)
        assertEquals(listOf("a", "b"), structured.value)
        assertEquals("No selection", nullable.toString())
    }
}
