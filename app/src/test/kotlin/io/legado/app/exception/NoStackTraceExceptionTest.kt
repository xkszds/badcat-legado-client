package io.legado.app.exception

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoStackTraceExceptionTest {
    @Test
    fun noStackTraceExceptionSuppressesStackFrames() {
        val error = NoStackTraceException("expected")
        assertEquals("expected", error.message)
        assertTrue(error.stackTrace.isEmpty())
        assertTrue(error.fillInStackTrace() === error)
        assertTrue(error.stackTrace.isEmpty())
    }

    @Test
    fun regexTimeoutExceptionRetainsPinnedExceptionHierarchy() {
        val error = RegexTimeoutException("timeout")
        assertTrue(error is NoStackTraceException)
        assertEquals("timeout", error.message)
        assertTrue(error.stackTrace.isEmpty())
    }
}
