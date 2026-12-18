package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderViewportSnapshotTest {
    @Test
    fun parsesStableParagraphIdAndNegativeViewportOffset() {
        assertEquals(
            ReaderViewportSnapshot("p:120:168", -24),
            ReaderViewportSnapshot.parseEvaluationResult("""{"id":"p:120:168","offset":-24}"""),
        )
    }

    @Test
    fun rejectsMissingOrMalformedParagraphIdentity() {
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("null"))
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("""{"id":"other","offset":4}"""))
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("""{"id":"p:1:2","offset":"top"}"""))
    }
}
