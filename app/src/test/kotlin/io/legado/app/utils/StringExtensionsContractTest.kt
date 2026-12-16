package io.legado.app.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringExtensionsContractTest {
    @Test
    fun jsonAndXmlShapePredicatesMatchPinnedStringHelpers() {
        assertTrue("{\"key\":1}".isJson())
        assertTrue("[1,2]".isJson())
        assertTrue(" [1,2] ".isJsonArray())
        assertTrue(" {\"key\":1} ".isJsonObject())
        assertTrue(" <root/> ".isXml())
        assertFalse("not-json".isJson())
        assertFalse("{}".isJsonArray())
        assertFalse("[]".isJsonObject())
        assertTrue("yes".isTrue())
        assertFalse(" 0.0 ".isTrue())
        assertTrue("".isTrue(nullIsTrue = true))
        assertTrue("aF09".isHex())
        assertFalse("aF0g".isHex())
        assertEquals("trimmed", " trimmed ".safeTrim())
        assertEquals("a\\.b", "a.b".escapeRegex())
    }
}
