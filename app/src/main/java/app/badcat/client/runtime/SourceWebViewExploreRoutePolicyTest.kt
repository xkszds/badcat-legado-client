package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SourceWebViewExploreRoutePolicyTest {
    private val knownSources = setOf("current-source", "other-source")

    @Test
    fun blankOriginUsesCurrentSource() {
        assertEquals("current-source", resolveSourceExploreTargetId("current-source", null, knownSources))
        assertEquals("current-source", resolveSourceExploreTargetId("current-source", "  ", knownSources))
    }

    @Test
    fun knownOriginSelectsExactRequestedSource() {
        assertEquals(
            "other-source",
            resolveSourceExploreTargetId("current-source", " other-source ", knownSources),
        )
    }

    @Test
    fun unknownOriginFallsBackToCurrentSourceLikeUpstream() {
        assertEquals(
            "current-source",
            resolveSourceExploreTargetId("current-source", "missing-source", knownSources),
        )
    }

    @Test
    fun missingCurrentSourceCannotProduceTarget() {
        assertNull(resolveSourceExploreTargetId("current-source", null, emptySet()))
    }
}
