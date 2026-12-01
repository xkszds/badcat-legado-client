package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderChapterRequestGateTest {
    @Test
    fun invalidatingPendingSelectionRejectsItsLateResponse() {
        val gate = ReaderChapterRequestGate()
        val pendingChapterRequest = gate.beginRequest()

        // Selecting the chapter already displayed cancels the pending turn.
        gate.invalidate()

        assertFalse(gate.isCurrent(pendingChapterRequest))
    }

    @Test
    fun nextChapterRequestIsCurrentAfterCancellation() {
        val gate = ReaderChapterRequestGate()
        val stale = gate.beginRequest()
        gate.invalidate()
        val current = gate.beginRequest()

        assertFalse(gate.isCurrent(stale))
        assertTrue(gate.isCurrent(current))
    }

    @Test
    fun onlyLatestChapterSelectionCanCommit() {
        val gate = ReaderChapterRequestGate()
        val first = gate.beginRequest()
        val second = gate.beginRequest()

        assertFalse(gate.isCurrent(first))
        assertTrue(gate.isCurrent(second))
    }
}
