package io.legado.app.base

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionRationaleGateTest {
    @Test
    fun rationaleIsAcquiredOnlyOncePerProcessGate() {
        val gate = PermissionRationaleGate()
        assertTrue(gate.acquire())
        assertFalse(gate.acquire())
        assertFalse(gate.acquire())
    }
}
