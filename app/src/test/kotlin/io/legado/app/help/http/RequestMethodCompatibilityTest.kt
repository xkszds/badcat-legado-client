package io.legado.app.help.http

import org.junit.Assert.assertEquals
import org.junit.Test

class RequestMethodCompatibilityTest {
    @Test
    fun exposesThePinnedMethodNamesInUpstreamOrder() {
        assertEquals(listOf("GET", "POST", "HEAD"), RequestMethod.values().map { it.name })
    }
}
