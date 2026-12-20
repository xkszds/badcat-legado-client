package io.legado.app.model.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginUiV2Test {
    @Test
    fun detectsOnlyVersionTwoObjects() {
        assertTrue(LoginUiV2.isV2("""{"version":2}"""))
        assertTrue(LoginUiV2.isV2(""" { "version": 2, "rows": [] } """))
        assertFalse(LoginUiV2.isV2(null))
        assertFalse(LoginUiV2.isV2("[]"))
        assertFalse(LoginUiV2.isV2("""{"version":1}"""))
        assertFalse(LoginUiV2.isV2("""{"version":"two"}"""))
    }

    @Test
    fun parsesValidRowsAndRejectsDuplicateKeysAndInvalidRows() {
        val rows = LoginUiV2.parseRender(
            """{"rows":[{"name":"账号","type":"text","key":"username"},{"name":"登录","type":"button","action":"login"}]}"""
        )
        assertEquals(2, rows?.size)
        assertNull(LoginUiV2.parseRender("""{"rows":[{"name":"账号","type":"text"}]}"""))
        assertNull(
            LoginUiV2.parseRender(
                """{"rows":[{"name":"账号","type":"text","key":"same"},{"name":"密码","type":"password","key":"same"}]}"""
            )
        )
        assertNull(LoginUiV2.parseRender("""{"rows":[{"name":"登录","type":"button","action":" "}]}"""))
    }

    @Test
    fun parsesActionResultAndPreservesUnknownKeys() {
        val result = LoginUiV2.parseActionResult(
            """{"state":{"step":2},"error":{"username":"required"},"login":{"token":"abc"},"close":true,"future":1}"""
        )
        assertEquals("""{"step":2}""", result.stateJson)
        assertEquals("required", result.error?.get("username"))
        assertEquals("""{"token":"abc"}""", result.loginJson)
        assertTrue(result.close)
        assertEquals(listOf("future"), result.unknownKeys)
        assertFalse(result.malformed)
    }

    @Test
    fun rejectsMalformedActionShapesAndUsesRenderSessionStoredPrecedence() {
        assertTrue(LoginUiV2.parseActionResult("""{"state":[]}""").malformed)
        assertTrue(LoginUiV2.parseActionResult("""{"close":"yes"}""").malformed)
        assertEquals("render", LoginUiV2.resolveFieldValue("render", "session", "stored"))
        assertEquals("session", LoginUiV2.resolveFieldValue(null, "session", "stored"))
        assertEquals("stored", LoginUiV2.resolveFieldValue(null, null, "stored"))
    }
}
