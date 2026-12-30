package io.legado.app.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectLinkUploadContractTest {

    @Test
    fun ruleDefaultsAndSummaryProjectionMatchPinnedContract() {
        val rule = DirectLinkUpload.Rule(
            uploadUrl = "https://upload.example",
            downloadUrlRule = "$.data",
            summary = "test upload"
        )
        assertFalse(rule.compress)
        assertEquals(0, rule.expiryDate)
        assertEquals("test upload", rule.toString())
    }

    @Test
    fun explicitCompressionAndExpiryArePreserved() {
        val rule = DirectLinkUpload.Rule(
            uploadUrl = "https://upload.example",
            downloadUrlRule = "$.url",
            summary = "archive",
            compress = true,
            expiryDate = 7
        )
        assertTrue(rule.compress)
        assertEquals(7, rule.expiryDate)
    }
}
