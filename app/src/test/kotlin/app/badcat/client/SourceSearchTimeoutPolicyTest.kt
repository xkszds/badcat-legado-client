package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceSearchTimeoutPolicyTest {

    @Test
    fun perSourceSearchDeadlineMatchesPinnedLegadoHttpCallTimeout() {
        assertEquals(60_000L, SOURCE_SEARCH_TIMEOUT_MS)
    }
}
