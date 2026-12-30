package io.legado.app.model.analyzeRule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleDataInterfaceTest {

    private class TestRuleData : RuleDataInterface {
        override val variableMap = hashMapOf<String, String>()
        private val bigValues = hashMapOf<String, String>()

        override fun putBigVariable(key: String, value: String?) {
            if (value == null) bigValues.remove(key) else bigValues[key] = value
        }

        override fun getBigVariable(key: String): String? = bigValues[key]
    }

    @Test
    fun valuesBelowTenThousandCharactersStayInTheVariableMap() {
        val data = TestRuleData()
        val value = "s".repeat(9_999)

        assertTrue(data.putVariable("small", value))
        assertEquals(value, data.variableMap["small"])
        assertEquals(value, data.getVariable("small"))
    }

    @Test
    fun tenThousandCharactersAreStoredAsBigVariables() {
        val data = TestRuleData()
        val value = "b".repeat(10_000)

        assertFalse(data.putVariable("large", value))
        assertFalse(data.variableMap.containsKey("large"))
        assertEquals(value, data.getBigVariable("large"))
        assertEquals(value, data.getVariable("large"))
    }

    @Test
    fun replacingAnExistingSmallValueWithBigValueReportsExistingKey() {
        val data = TestRuleData()
        data.putVariable("value", "small")

        assertTrue(data.putVariable("value", "b".repeat(10_000)))
        assertFalse(data.variableMap.containsKey("value"))
        assertEquals("b".repeat(10_000), data.getBigVariable("value"))
    }

    @Test
    fun nullRemovesSmallAndBigValuesAndReturnsWhetherSmallKeyExisted() {
        val data = TestRuleData()
        data.putVariable("small", "value")
        assertTrue(data.putVariable("small", null))
        assertEquals("", data.getVariable("small"))

        data.putVariable("large", "b".repeat(10_000))
        assertFalse(data.putVariable("large", null))
        assertEquals("", data.getVariable("large"))
    }
}
