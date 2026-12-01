package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderChapterRequestGateTest {
    @Test
    fun onlyTheMostRecentChapterRequestMayUpdateTheReader() {
        val gate = ReaderChapterRequestGate()
        val first = gate.beginRequest()
        val second = gate.beginRequest()

        assertFalse(gate.isCurrent(first))
        assertTrue(gate.isCurrent(second))
    }

    @Test
    fun invalidationRejectsPendingCallbacksAfterActivityDestruction() {
        val gate = ReaderChapterRequestGate()
        val pending = gate.beginRequest()

        gate.invalidate()

        assertFalse(gate.isCurrent(pending))
    }

    @Test
    fun zeroAndUnknownTokensAreNeverCurrent() {
        val gate = ReaderChapterRequestGate()
        gate.beginRequest()

        assertFalse(gate.isCurrent(0L))
        assertFalse(gate.isCurrent(Long.MAX_VALUE))
    }
}
