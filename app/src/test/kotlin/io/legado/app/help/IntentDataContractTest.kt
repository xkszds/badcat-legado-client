package io.legado.app.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntentDataContractTest {

    @Test
    fun keyedPutReturnsKeyAndGetConsumesValueOnce() {
        val key = IntentData.put("intent-data-contract-key", "payload")
        assertEquals("intent-data-contract-key", key)
        assertEquals("payload", IntentData.get<String>(key))
        assertNull(IntentData.get<String>(key))
    }

    @Test
    fun generatedKeyStoresTypedObjectWithoutCoercion() {
        val value = listOf(1, 2, 3)
        val key = IntentData.put(value)
        assertEquals(value, IntentData.get<List<Int>>(key))
    }

    @Test
    fun nullDataDoesNotCreateReadableEntry() {
        val key = IntentData.put("intent-data-null-contract-key", null)
        assertEquals("intent-data-null-contract-key", key)
        assertNull(IntentData.get<Any>(key))
        assertNull(IntentData.get<Any>(null))
    }

    @Test
    fun replacingKeyReturnsMostRecentValue() {
        IntentData.put("intent-data-replace-contract-key", "old")
        IntentData.put("intent-data-replace-contract-key", "new")
        assertEquals("new", IntentData.get<String>("intent-data-replace-contract-key"))
    }
}
